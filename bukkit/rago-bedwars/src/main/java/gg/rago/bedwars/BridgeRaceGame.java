package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bridge Race (Abel, 12/12: « Bridge Race pas mal avec vie limité »; the vault: a race of bridges to a
 * far island, hitting each other, the first there wins, the fallen come back on the last checkpoint),
 * on the Rago Skyway ({@link BridgeRaceMap}), a map of its own. An open game of bridge-race.joueurs-min
 * to joueurs-max players (2 to 8), each for themselves: they come while it waits on the Gate, each on
 * the pad of a colour of their own; it starts bridge-race.attente-secondes once enough players are in,
 * sooner once full. Then everyone bridges east from island to island with the wool of the kit
 * (bridge-race.laine), and knocks the others into the void with bare hands (the hits of the server,
 * nothing changed). Each island reached is a checkpoint: the wool is full again there, and a player
 * who falls (or dies) comes back on the last one they reached after bridge-race.reapparition-secondes,
 * as long as they have lives left: each fall or death costs one of bridge-race.vies, and with none left
 * they are out. The first to set foot on the Summit wins; the last player with lives left too; at
 * duree-secondes, the one still in who went the farthest east, else it is a draw. No fall damage, no
 * shop. Main thread only.
 */
final class BridgeRaceGame extends BedwarsGame {

    /** The game starts once two players are in (and bridge-race.joueurs-min). */
    static final int MIN_PLAYERS = 2;
    /** The seconds before the start once an admin forced it (/forcestart). */
    static final int FORCED_WAIT_SECONDS = 5;
    /** The players the sidebar ranks, the first ones (the room of the sidebar). */
    static final int STANDINGS_SHOWN = 4;
    /** The places of the end summary. */
    static final String[] PLACES = {
        "  " + ChatColor.YELLOW + ChatColor.BOLD + "1st",
        "  " + ChatColor.GOLD + ChatColor.BOLD + "2nd",
        "  " + ChatColor.RED + ChatColor.BOLD + "3rd",
    };
    private static final String HEART = "❤";
    private static final String CROSS = "✘";

    private final BedwarsSettings.BridgeRaceRules race;
    /** The lives each player has left. */
    private final Map<UUID, Integer> lives = new HashMap<>();
    /** The last island each player reached (an index of {@link BridgeRaceMap#ISLES}, 0 the Gate): where they come back. */
    private final Map<UUID, Integer> reached = new HashMap<>();
    /** The farthest east each player stood (a block x), for the end at duree-secondes. */
    private final Map<UUID, Integer> farthest = new HashMap<>();
    private BukkitTask waiting;
    /** The seconds before the start once enough players are in; -1 while it waits for them. */
    private int waitLeft = -1;
    /** True once an admin forced the start (/forcestart): it starts with the players there, alone too. */
    private boolean forced;

    BridgeRaceGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.race = settings.bridgeRace();
        for (Team team : teams) {
            // no bed: the lives are the players'
            team.bed = false;
        }
    }

    // --- Waiting for the players ---------------------------------------------------------------------

    /** The game opens: its players wait on their pads of the Gate for the others. */
    @Override
    void begin() {
        phase = Phase.WAITING;
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null) {
                waitHere(player, gamer);
            }
        }
        waiting = repeat(20L, 20L, this::waitingSecond);
        sidebars();
    }

    /** Not kept for /replay: an open game whose players come while it waits. */
    @Override
    boolean recorded() {
        return false;
    }

    /** Open while it waits, with room for one more player. */
    @Override
    boolean joinable() {
        return phase == Phase.WAITING && waiting != null && roomForAPlayer();
    }

    /** Room for one more player: within bridge-race.joueurs-max, a pad free. */
    private boolean roomForAPlayer() {
        return present().size() < race.maxPlayers && freeColour() != null;
    }

    @Override
    void join(Player player) {
        join(Collections.singletonList(player));
    }

    /** Players join: each for themselves, each in the next free colour, on its pad. */
    @Override
    void join(List<Player> side) {
        List<String> names = new ArrayList<>();
        for (Player player : side) {
            TeamColor color = freeColour();
            if (color == null) {
                break;
            }
            UUID id = player.getUniqueId();
            forget(id);
            Team team = new Team(color, instance.map().teams().get(color));
            team.bed = false;
            teams.add(team);
            team.members.add(id);
            Gamer gamer = newGamer(player, team);
            gamers.put(id, gamer);
            host.joined(id, this);
            waitHere(player, gamer);
            names.add(gamer.coloured());
        }
        if (names.isEmpty()) {
            return;
        }
        broadcast(String.join(ChatColor.GRAY + ", ", names) + ChatColor.GRAY + " joined the Bridge Race (" + ChatColor.WHITE
                + present().size() + "/" + race.maxPlayers + ChatColor.GRAY + " players).", Sound.CLICK);
        if (!roomForAPlayer() && waitLeft > race.fullWaitSeconds) {
            waitLeft = race.fullWaitSeconds;
        }
        sidebars();
    }

    /** A player who was in the game before: what it remembered of them goes. */
    private void forget(UUID id) {
        Gamer old = gamers.remove(id);
        if (old != null) {
            old.team.members.remove(id);
            if (old.team.members.isEmpty()) {
                teams.remove(old.team);
            }
            cancel(old.respawn);
        }
        lives.remove(id);
        reached.remove(id);
        farthest.remove(id);
    }

    /** The first colour of the map no player has, or null. */
    private TeamColor freeColour() {
        for (TeamColor color : instance.map().completeTeams()) {
            boolean taken = false;
            for (Team team : teams) {
                taken |= team.color == color;
            }
            if (!taken) {
                return color;
            }
        }
        return null;
    }

    /** On their pad of the Gate, nothing in hand, nothing to place. */
    private void waitHere(Player player, Gamer gamer) {
        prepare(player);
        player.setGameMode(GameMode.ADVENTURE);
        player.teleport(spawnOf(gamer));
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Bridge Race" + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.YELLOW + ": " + race.minPlayers + " to " + race.maxPlayers
                + " players, the first on the Summit wins.");
        player.sendMessage(ChatColor.GRAY + "It starts " + race.waitSeconds + " seconds once " + race.minPlayers
                + " players are in. /spawn takes you back to the lobby.");
    }

    /**
     * /forcestart: the race starts in {@value #FORCED_WAIT_SECONDS} seconds with the players on the
     * Gate, however few (alone too). False once the game has started.
     */
    @Override
    boolean forceStart() {
        if (phase != Phase.WAITING || waiting == null) {
            return false;
        }
        forced = true;
        if (waitLeft < 0 || waitLeft > FORCED_WAIT_SECONDS) {
            waitLeft = FORCED_WAIT_SECONDS;
        }
        broadcast(ChatColor.YELLOW + "An admin started the Bridge Race with the " + present().size() + " player"
                + (present().size() > 1 ? "s" : "") + " here!", Sound.NOTE_PLING);
        sidebars();
        return true;
    }

    private void waitingSecond() {
        if (phase != Phase.WAITING) {
            return;
        }
        if (present().isEmpty()) {
            close();
            return;
        }
        if (!forced && present().size() < Math.max(MIN_PLAYERS, race.minPlayers)) {
            if (waitLeft >= 0) {
                waitLeft = -1;
                broadcast(ChatColor.YELLOW + "Not enough players any more: waiting for more.", null);
            }
            sidebars();
            return;
        }
        if (waitLeft < 0) {
            waitLeft = roomForAPlayer() ? race.waitSeconds : race.fullWaitSeconds;
        }
        if (waitLeft <= 0) {
            startGame();
            return;
        }
        if (waitLeft <= 5 || waitLeft % 10 == 0) {
            broadcast(ChatColor.YELLOW + "The Bridge Race starts in " + ChatColor.RED + waitLeft + ChatColor.YELLOW
                    + " second" + (waitLeft > 1 ? "s" : "") + "!", Sound.NOTE_STICKS);
        }
        waitLeft--;
        sidebars();
    }

    /** The players are in: whoever left goes, each one gets their lives, then the countdown on the pads. */
    private void startGame() {
        cancel(waiting);
        waiting = null;
        waitLeft = -1;
        for (Gamer gamer : new ArrayList<>(gamers.values())) {
            if (!present(gamer)) {
                gamers.remove(gamer.id);
                gamer.team.members.remove(gamer.id);
            }
        }
        for (Iterator<Team> it = teams.iterator(); it.hasNext();) {
            if (it.next().members.isEmpty()) {
                it.remove();
            }
        }
        for (Gamer gamer : gamers.values()) {
            lives.put(gamer.id, race.lives);
            reached.put(gamer.id, BridgeRaceMap.START);
            farthest.put(gamer.id, BridgeRaceMap.PAD_X);
        }
        super.begin();
    }

    /** Leaving while it waits: out of the game, and their colour free again. */
    @Override
    void left(Gamer gamer) {
        if (phase != Phase.WAITING) {
            return;
        }
        gamers.remove(gamer.id);
        gamer.team.members.remove(gamer.id);
        if (gamer.team.members.isEmpty()) {
            teams.remove(gamer.team);
        }
        lives.remove(gamer.id);
        reached.remove(gamer.id);
        farthest.remove(gamer.id);
    }

    /** Nobody is out before the start: a player who leaves while it waits is just gone. */
    @Override
    void teamOut(Team team) {
        if (phase != Phase.WAITING) {
            super.teamOut(team);
        }
    }

    /** While it waits, the game goes on as long as someone is there; then the last player with lives left wins. */
    @Override
    void checkEnd() {
        if (phase == Phase.ENDED) {
            return;
        }
        if (present().isEmpty()) {
            close();
            return;
        }
        if (phase != Phase.WAITING) {
            super.checkEnd();
        }
    }

    // --- The race --------------------------------------------------------------------------------------

    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** A race: a fall hurts nobody, only the void kills. */
    @Override
    boolean fallDamage() {
        return false;
    }

    /** A fall into the void without a hit is not a death in the stats (it costs a life here); a kill counts. */
    @Override
    boolean countsDeaths() {
        return false;
    }

    /** The armour of the player's colour and the wool of the kit: no sword, the hands push. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        wearArmor(player, gamer);
        give(player, gamer, new ItemStack(Material.WOOL, race.wool, gamer.team.color.woolData()), Category.BLOCKS);
        player.updateInventory();
    }

    /** The wool of the player up to bridge-race.laine again (at a checkpoint reached). */
    private void refill(Player player, Gamer gamer) {
        int have = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.WOOL) {
                have += item.getAmount();
            }
        }
        if (have < race.wool) {
            give(player, gamer, new ItemStack(Material.WOOL, race.wool - have, gamer.team.color.woolData()), Category.BLOCKS);
            player.updateInventory();
        }
    }

    @Override
    void started() {
        title(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.WHITE + "Bridge east to the Summit");
    }

    /**
     * Four times a second: how far east each player stands, the checkpoint they reach (their wool full
     * again), and the first on the Summit, who wins.
     */
    @Override
    void quarter() {
        for (Gamer gamer : new ArrayList<>(gamers.values())) {
            if (phase != Phase.PLAYING) {
                return;
            }
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || gamer.respawning
                    || player.getGameMode() != GameMode.SURVIVAL) {
                continue;
            }
            Location at = player.getLocation();
            if (standing(at)) {
                farthest.put(gamer.id, Math.max(farthestOf(gamer), at.getBlockX()));
            }
            int isle = BridgeRaceMap.isleAt(at.getX(), at.getY(), at.getZ());
            if (isle == BridgeRaceMap.FINISH) {
                finish(gamer);
                return;
            }
            if (isle > reachedOf(gamer)) {
                reach(player, gamer, isle);
            }
        }
    }

    /** True if something solid is under the feet at this place (under one of the corners of the player). */
    static boolean standing(Location at) {
        World world = at.getWorld();
        int y = (int) Math.floor(at.getY() - 0.01);
        for (double dx : new double[] {-0.3, 0.3}) {
            for (double dz : new double[] {-0.3, 0.3}) {
                Block under = world.getBlockAt((int) Math.floor(at.getX() + dx), y, (int) Math.floor(at.getZ() + dz));
                if (under.getType().isSolid()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A checkpoint reached: the player comes back here from now on, their wool full again. */
    private void reach(Player player, Gamer gamer, int isle) {
        reached.put(gamer.id, isle);
        refill(player, gamer);
        broadcast(gamer.coloured() + ChatColor.GRAY + " reached " + ChatColor.WHITE + BridgeRaceMap.ISLES[isle].name
                + ChatColor.GRAY + " (checkpoint " + isle + "/" + (BridgeRaceMap.FINISH - 1) + ").", null);
        player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "CHECKPOINT " + isle,
                ChatColor.WHITE + "Your wool is full again");
        player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);
        sidebars();
    }

    /** The first on the Summit wins the race. */
    private void finish(Gamer gamer) {
        reached.put(gamer.id, BridgeRaceMap.FINISH);
        broadcast(gamer.coloured() + ChatColor.GOLD + " reached the Summit first!", null);
        end(gamer.team);
    }

    /** No bed: the end of a life is a life less; the last one is the last death. */
    @Override
    boolean finalDeath(Gamer gamer) {
        int left = Math.max(0, livesOf(gamer) - 1);
        lives.put(gamer.id, left);
        return left == 0;
    }

    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        Player player = Bukkit.getPlayer(victim.id);
        if (player == null || finalKill) {
            return;
        }
        int left = livesOf(victim);
        player.sendMessage(ChatColor.YELLOW + "You lost a life: " + ChatColor.RED + hearts(left) + ChatColor.YELLOW
                + " left. Back on " + BridgeRaceMap.ISLES[reachedOf(victim)].name + ".");
    }

    @Override
    int respawnSeconds(Gamer gamer) {
        return race.respawnSeconds;
    }

    /** On the pad of the last checkpoint reached; before the first one, on the player's pad of the Gate. */
    @Override
    Location spawnOf(Gamer gamer) {
        int isle = reachedOf(gamer);
        List<MapPoint> pads = instance.map().spawnChoices().get(BridgeRaceMap.CHECKPOINTS);
        if (isle <= BridgeRaceMap.START || pads == null || pads.isEmpty()) {
            return super.spawnOf(gamer);
        }
        return pads.get(Math.min(isle, pads.size()) - 1).in(instance.world());
    }

    /** Nothing on the pad of a checkpoint, where the fallen come back, nor over its beacon. */
    @Override
    String cannotBuildAt(Block block) {
        if (BridgeRaceMap.onCheckpointPad(block.getX(), block.getY(), block.getZ())) {
            return "You can't place blocks on a checkpoint!";
        }
        return super.cannotBuildAt(block);
    }

    /** The end of the race in time: the player still in who went the farthest east wins, else a draw. */
    @Override
    void events() {
        if (seconds == race.duration - 60) {
            broadcast(ChatColor.YELLOW + "One minute left: then the player who went the farthest wins.", Sound.NOTE_PLING);
        }
        if (seconds >= race.duration) {
            Team leader = leader();
            broadcast(ChatColor.YELLOW + "Time is up: " + (leader == null ? "as far as each other, nobody wins."
                    : leader.color.coloured() + ChatColor.YELLOW + " went the farthest!"), null);
            end(leader);
        }
    }

    /** The team of the player still in who went the farthest east, or null when another one went as far. */
    private Team leader() {
        Map<Team, Integer> progress = new LinkedHashMap<>();
        for (Gamer gamer : gamers.values()) {
            if (!gamer.eliminated && present(gamer)) {
                progress.put(gamer.team, progress(reachedOf(gamer), farthestOf(gamer)));
            }
        }
        return RoundsBedFightGame.leader(progress);
    }

    /** How far a player went, as a number to compare: the blocks east of the west end of the course. */
    static int progress(int reachedIsle, int farthestX) {
        int west = BridgeRaceMap.ISLES[BridgeRaceMap.START].west();
        int checkpoint = BridgeRaceMap.ISLES[Math.max(BridgeRaceMap.START, reachedIsle)].west();
        return Math.max(0, Math.max(farthestX, checkpoint) - west);
    }

    // --- What the players see -----------------------------------------------------------------------

    private int livesOf(Gamer gamer) {
        Integer left = lives.get(gamer.id);
        return left == null ? race.lives : left;
    }

    private int reachedOf(Gamer gamer) {
        Integer isle = reached.get(gamer.id);
        return isle == null ? BridgeRaceMap.START : isle;
    }

    private int farthestOf(Gamer gamer) {
        Integer x = farthest.get(gamer.id);
        return x == null ? BridgeRaceMap.PAD_X : x;
    }

    /** The lives as hearts (as a number after one heart beyond five). */
    static String hearts(int lives) {
        if (lives <= 0) {
            return CROSS;
        }
        if (lives > 5) {
            return HEART + "x" + lives;
        }
        StringBuilder hearts = new StringBuilder();
        for (int i = 0; i < lives; i++) {
            hearts.append(HEART);
        }
        return hearts.toString();
    }

    /** The players from the first to the last: those still in first, then the farthest, then the most lives. */
    private List<Gamer> standings() {
        List<Gamer> order = new ArrayList<>(gamers.values());
        order.sort((a, b) -> {
            if (a.eliminated != b.eliminated) {
                return a.eliminated ? 1 : -1;
            }
            int far = Integer.compare(progress(reachedOf(b), farthestOf(b)), progress(reachedOf(a), farthestOf(a)));
            return far != 0 ? far : Integer.compare(livesOf(b), livesOf(a));
        });
        return order;
    }

    /** While it waits: the players in and the start; then the time left, the first players and the viewer's lives. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        if (phase == Phase.WAITING) {
            lines.add(ChatColor.WHITE + "Players: " + ChatColor.GREEN + present().size() + ChatColor.GRAY + "/" + race.maxPlayers);
            lines.add(waitLeft >= 0 ? ChatColor.WHITE + "Starts in " + ChatColor.GREEN + clock(waitLeft + 1)
                    : ChatColor.WHITE + "Waiting for players...");
            lines.add("");
            lines.add(ChatColor.WHITE + "Lives: " + ChatColor.RED + hearts(race.lives));
            lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + instance.map().world());
            return lines;
        }
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..."
                : ChatColor.WHITE + "Ends in " + ChatColor.GREEN + clock(Math.max(0, race.duration - seconds)));
        lines.add("");
        List<Gamer> order = standings();
        for (int i = 0; i < Math.min(STANDINGS_SHOWN, order.size()); i++) {
            Gamer gamer = order.get(i);
            String name = gamer.name.length() > 12 ? gamer.name.substring(0, 12) : gamer.name;
            lines.add(ChatColor.GRAY + "" + (i + 1) + ". " + gamer.team.color.chat() + name + " " + ChatColor.GRAY + "CP"
                    + Math.min(reachedOf(gamer), BridgeRaceMap.FINISH - 1) + " " + ChatColor.RED
                    + (gamer.eliminated ? CROSS : hearts(livesOf(gamer))) + (gamer == viewer ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add(" ");
        lines.add(ChatColor.WHITE + "Lives: " + ChatColor.RED + (viewer.eliminated ? CROSS : hearts(livesOf(viewer)))
                + ChatColor.WHITE + " CP: " + ChatColor.GREEN + Math.min(reachedOf(viewer), BridgeRaceMap.FINISH - 1)
                + "/" + (BridgeRaceMap.FINISH - 1));
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + modeName + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.YELLOW + ": you are " + gamer.team.color.coloured() + ChatColor.YELLOW + ".");
        player.sendMessage(ChatColor.YELLOW + "Bridge east from island to island with your wool, the first on the Summit wins. "
                + "Hit the others into the void: no sword, your hands push.");
        player.sendMessage(ChatColor.GRAY + "Each island is a checkpoint: your wool is full again there, and you come back on "
                + "the last one you reached. " + hearts(race.lives) + " " + race.lives + " lives: each fall costs one. At "
                + clock(race.duration) + ", the one who went the farthest wins.");
    }

    /** The end summary: the first three of the race, and where each got to. */
    @Override
    List<String> endBoard() {
        List<String> lines = new ArrayList<>();
        List<Gamer> order = standings();
        for (int i = 0; i < Math.min(PLACES.length, order.size()); i++) {
            Gamer gamer = order.get(i);
            lines.add(PLACES[i] + ChatColor.GRAY + " - " + gamer.coloured() + ChatColor.GRAY + " - " + ChatColor.WHITE
                    + BridgeRaceMap.ISLES[reachedOf(gamer)].name);
        }
        return lines;
    }

    @Override
    String summaryLine(Gamer gamer) {
        int left = livesOf(gamer);
        return ChatColor.GRAY + "  You: " + BridgeRaceMap.ISLES[reachedOf(gamer)].name + ", " + (gamer.kills + gamer.finalKills)
                + " kills, " + left + " " + (left == 1 ? "life" : "lives") + " left";
    }

    /** What the game remembered goes: the copy of the map serves another game. */
    @Override
    void cleanUp() {
        super.cleanUp();
        cancel(waiting);
        waiting = null;
        lives.clear();
        reached.clear();
        farthest.clear();
    }
}
