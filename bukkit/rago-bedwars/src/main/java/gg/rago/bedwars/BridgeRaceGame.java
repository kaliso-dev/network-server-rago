package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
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
 * to joueurs-max players (2 to 8), each for themselves, each in a colour of their own: they come while
 * it waits on the Gate; it starts bridge-race.attente-secondes once enough players are in, sooner once
 * full. They start side by side on the slots of the Gate, centred whatever their number, each as far
 * from the Grove (Abel, 13/12: « selon le nombre de joueur il faut que les joerus spawn a coté pour
 * pas avoir d'advantage »). Then everyone bridges east from island to island with the wool of the kit
 * (bridge-race.laine), and knocks the others into the void with bare hands (the hits of the server,
 * nothing changed). Each island reached is a checkpoint: the wool is full again there, and a player
 * who falls (or dies) comes back on the last one they reached after bridge-race.reapparition-secondes,
 * as long as they have lives left: each fall or death costs one of bridge-race.vies, and with none left
 * they are out. The Storm (Abel, 13/12: « une zone qui arrive derriere pour forcer les joueur a
 * avancé ») rises behind the Gate at zone-debut-secondes and comes east at zone-blocs-par-minute (a
 * block a second at most), a curtain of purple sparks, up to the west
 * edge of the last checkpoint: a player behind it zone-secondes in a row loses a life, and a checkpoint
 * it reached is gone, the fallen come back on the first one ahead of it. The block of emerald of each
 * perch gives its item once a life, a Fireball or a Bridge Egg (objets; « pourquoi pas rajouter des
 * item a voir »), the items of the server as they are. The first to set foot on the Summit wins; the last
 * player with lives left too; at duree-secondes, the one still in who went the farthest east, else it
 * is a draw. No fall damage, no shop. Main thread only.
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
    /** The Storm rises here, just behind the west edge of the Gate... */
    static final int STORM_FROM = BridgeRaceMap.ISLES[BridgeRaceMap.START].west() - 1;
    /** ...and stops here, just behind the west edge of the last checkpoint: there is always one ahead of it. */
    static final int STORM_TO = BridgeRaceMap.ISLES[BridgeRaceMap.FINISH - 1].west() - 1;
    /** The curtain of the Storm shows to a player this near to it (in blocks east or west)... */
    private static final int STORM_SEEN = 40;
    /** ...in puffs of sparks this far apart north to south, and up and down around the player. */
    private static final int[] STORM_PUFFS_Z = {-14, -7, 0, 7, 14};
    private static final int[] STORM_PUFFS_Y = {-3, 3};

    private final BedwarsSettings.BridgeRaceRules race;
    /** The lives each player has left. */
    private final Map<UUID, Integer> lives = new HashMap<>();
    /** The last island each player reached (an index of {@link BridgeRaceMap#ISLES}, 0 the Gate): where they come back. */
    private final Map<UUID, Integer> reached = new HashMap<>();
    /** The farthest east each player stood (a block x), for the end at duree-secondes. */
    private final Map<UUID, Integer> farthest = new HashMap<>();
    /** The start slot of each player (their order), set at the start: always the same one on the Gate. */
    private final Map<UUID, Integer> slots = new HashMap<>();
    /** The players at the start, whose slots those are (the same even when some leave). */
    private int startCount;
    /** The seconds in a row each player has been in the Storm. */
    private final Map<UUID, Integer> inStorm = new HashMap<>();
    /** The perches whose item each player took in this life (indexes of {@link BridgeRaceMap#PERCHES}). */
    private final Map<UUID, Set<Integer>> perched = new HashMap<>();
    /** The player the Storm is taking (for the line of their death), else null. */
    private UUID caught;
    /** The quarters of a second of the race: the curtain of the Storm every other one. */
    private int quarters;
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

    /** The game opens: its players wait on the Gate for the others. */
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

    /** Room for one more player: within bridge-race.joueurs-max, a colour free. */
    private boolean roomForAPlayer() {
        return present().size() < race.maxPlayers && freeColour() != null;
    }

    @Override
    void join(Player player) {
        join(Collections.singletonList(player));
    }

    /** Players join: each for themselves, each in the next free colour, on the Gate. */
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
        slots.remove(id);
        inStorm.remove(id);
        perched.remove(id);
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

    /** On the Gate, nothing in hand, nothing to place. */
    private void waitHere(Player player, Gamer gamer) {
        prepare(player);
        player.setGameMode(GameMode.ADVENTURE);
        player.teleport(spawnOf(gamer));
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Bridge Race" + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.YELLOW + ": " + race.minPlayers + " to " + race.maxPlayers
                + " players, the first on the Summit wins.");
        player.sendMessage(ChatColor.GRAY + "It starts " + race.waitSeconds + " seconds once " + race.minPlayers
                + " players are in, everyone side by side on the start line. /spawn takes you back to the lobby.");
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

    /**
     * The players are in: whoever left goes, each one gets their lives and their slot on the Gate, side
     * by side in the order they came, centred; then the countdown there.
     */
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
        slots.clear();
        startCount = gamers.size();
        for (Gamer gamer : gamers.values()) {
            lives.put(gamer.id, race.lives);
            reached.put(gamer.id, BridgeRaceMap.START);
            farthest.put(gamer.id, BridgeRaceMap.START_X);
            slots.put(gamer.id, slots.size());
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
        slots.remove(gamer.id);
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
     * again), the perch they stand on (its item), and the first on the Summit, who wins; twice a second,
     * the curtain of the Storm.
     */
    @Override
    void quarter() {
        if (phase == Phase.PLAYING && (++quarters & 1) == 0) {
            drawStorm(front());
        }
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
            perch(player, gamer, at);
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

    /**
     * On the block of emerald of a perch: its item, once a life (bridge-race.objets), a Fireball or a
     * Bridge Egg of the shop, as the server has them (the blast of the Fireball: the measured knockback).
     */
    private void perch(Player player, Gamer gamer, Location at) {
        if (!race.items) {
            return;
        }
        int index = BridgeRaceMap.perchAt(at.getBlockX(), at.getBlockY(), at.getBlockZ());
        if (index < 0) {
            return;
        }
        BridgeRaceMap.Perch perch = BridgeRaceMap.PERCHES[index];
        ShopItem item = catalog.byId(perch.item);
        Set<Integer> taken = perched.get(gamer.id);
        if (taken == null) {
            taken = new HashSet<>();
            perched.put(gamer.id, taken);
        }
        if (item == null || !taken.add(index)) {
            return;
        }
        give(player, gamer, stack(item, gamer), Category.UTILITY);
        player.updateInventory();
        player.sendMessage(ChatColor.GREEN + "You took the " + ChatColor.WHITE + item.name() + ChatColor.GREEN + " of "
                + perch.name + "!");
        player.playSound(player.getLocation(), Sound.ORB_PICKUP, 1f, 1f);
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
        inStorm.remove(victim.id);
        perched.remove(victim.id);
        Player player = Bukkit.getPlayer(victim.id);
        if (player == null || finalKill) {
            return;
        }
        int left = livesOf(victim);
        int back = comeBackIsle(reachedOf(victim), front());
        player.sendMessage(ChatColor.YELLOW + "You lost a life: " + ChatColor.RED + hearts(left) + ChatColor.YELLOW
                + " left. Back on " + BridgeRaceMap.ISLES[back].name + (back > reachedOf(victim)
                        ? ", the first checkpoint ahead of the Storm." : "."));
    }

    /** The Storm tells its own deaths. */
    @Override
    String how(Gamer victim, Gamer author, boolean voidDeath) {
        if (victim.id.equals(caught)) {
            return " was caught by the Storm.";
        }
        return super.how(victim, author, voidDeath);
    }

    @Override
    int respawnSeconds(Gamer gamer) {
        return race.respawnSeconds;
    }

    /**
     * On the pad of the last checkpoint reached, or of the first one ahead of the Storm if it reached
     * that one; before the first one, on the player's slot of the Gate.
     */
    @Override
    Location spawnOf(Gamer gamer) {
        int isle = comeBackIsle(reachedOf(gamer), front());
        List<MapPoint> pads = instance.map().spawnChoices().get(BridgeRaceMap.CHECKPOINTS);
        if (isle <= BridgeRaceMap.START || pads == null || pads.isEmpty()) {
            return startOf(gamer);
        }
        return pads.get(Math.min(isle, pads.size()) - 1).in(instance.world());
    }

    /**
     * The slot of the player on the Gate: theirs since the start; while it waits, the one of their order
     * among those there.
     */
    private Location startOf(Gamer gamer) {
        Integer slot = slots.get(gamer.id);
        int index;
        int count;
        if (slot != null) {
            index = slot;
            count = startCount;
        } else {
            List<UUID> order = new ArrayList<>(gamers.keySet());
            index = Math.max(0, order.indexOf(gamer.id));
            count = order.size();
        }
        return BridgeRaceMap.startSlot(index, count).in(instance.world());
    }

    /**
     * Nothing on the pad of a checkpoint, where the fallen come back, nor over its beacon, nor on the
     * block of emerald of a perch.
     */
    @Override
    String cannotBuildAt(Block block) {
        if (BridgeRaceMap.onCheckpointPad(block.getX(), block.getY(), block.getZ())) {
            return "You can't place blocks on a checkpoint!";
        }
        if (BridgeRaceMap.overAPerch(block.getX(), block.getY(), block.getZ())) {
            return "You can't place blocks on a perch!";
        }
        return super.cannotBuildAt(block);
    }

    // --- The Storm -------------------------------------------------------------------------------------

    /**
     * Where the Storm is (a block x: everything west of it is in it) this many seconds after the start,
     * or minus infinity before it rises: from {@link #STORM_FROM} at zone-debut-secondes, east at
     * zone-blocs-par-minute, up to {@link #STORM_TO}.
     */
    static double stormFront(int seconds, BedwarsSettings.BridgeRaceRules race) {
        if (seconds < race.stormStart) {
            return Double.NEGATIVE_INFINITY;
        }
        return Math.min(STORM_TO, STORM_FROM + (seconds - race.stormStart) * race.stormSpeed / 60.0);
    }

    private double front() {
        return phase == Phase.PLAYING ? stormFront(seconds, race) : Double.NEGATIVE_INFINITY;
    }

    /**
     * True if the Storm swallowed this place to come back to: the start slots once it reaches their
     * line, a checkpoint once it reaches the west edge of its island.
     */
    static boolean swallowed(int isle, double front) {
        return front >= (isle <= BridgeRaceMap.START ? BridgeRaceMap.START_X : BridgeRaceMap.ISLES[isle].west());
    }

    /**
     * Where a player who reached this island comes back with the Storm there: on it, or on the first
     * checkpoint ahead of the Storm (the last one always is: the Storm stops behind it).
     */
    static int comeBackIsle(int reachedIsle, double front) {
        int isle = Math.max(BridgeRaceMap.START, Math.min(reachedIsle, BridgeRaceMap.FINISH - 1));
        while (isle < BridgeRaceMap.FINISH - 1 && swallowed(isle, front)) {
            isle++;
        }
        return isle;
    }

    /**
     * Once a second: the warning before the Storm rises, then each player in it, their seconds left
     * before it takes a life.
     */
    private void storm() {
        if (seconds == race.stormStart - 10) {
            broadcast(ChatColor.LIGHT_PURPLE + "The Storm rises behind the Gate in 10 seconds: keep ahead of it!",
                    Sound.NOTE_PLING);
        }
        if (seconds == Math.max(1, race.stormStart)) {
            broadcast(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "The Storm rises!" + ChatColor.LIGHT_PURPLE
                    + " It comes east behind you: " + race.stormSeconds + " seconds in it cost a life.", Sound.AMBIENCE_THUNDER);
        }
        double front = front();
        if (front == Double.NEGATIVE_INFINITY) {
            return;
        }
        if (front >= STORM_TO && stormFront(seconds - 1, race) < STORM_TO) {
            broadcast(ChatColor.LIGHT_PURPLE + "The Storm stops behind " + BridgeRaceMap.ISLES[BridgeRaceMap.FINISH - 1].name
                    + ".", null);
        }
        for (Gamer gamer : new ArrayList<>(gamers.values())) {
            if (phase != Phase.PLAYING) {
                return;
            }
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || gamer.respawning
                    || player.getGameMode() != GameMode.SURVIVAL) {
                continue;
            }
            if (player.getLocation().getX() >= front) {
                inStorm.remove(gamer.id);
                continue;
            }
            Integer before = inStorm.get(gamer.id);
            int in = before == null ? 1 : before + 1;
            int left = race.stormSeconds - in;
            if (left <= 0) {
                caughtByTheStorm(player, gamer);
                continue;
            }
            inStorm.put(gamer.id, in);
            player.sendTitle(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "STORM", ChatColor.LIGHT_PURPLE
                    + "Get ahead of it: " + ChatColor.WHITE + left + ChatColor.LIGHT_PURPLE + (left > 1 ? " seconds" : " second"));
            player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 0.5f);
        }
    }

    /** The Storm takes a life: nobody gets the kill. */
    private void caughtByTheStorm(Player player, Gamer gamer) {
        inStorm.remove(gamer.id);
        gamer.lastDamager = null;
        caught = gamer.id;
        try {
            kill(player, null, false);
        } finally {
            caught = null;
        }
    }

    /**
     * The curtain of the Storm: puffs of purple sparks on its line, around each one in the world near
     * it (players and spectators), sent to them alone.
     */
    private void drawStorm(double front) {
        if (front == Double.NEGATIVE_INFINITY) {
            return;
        }
        World world = instance.world();
        for (Player player : world.getPlayers()) {
            Location at = player.getLocation();
            if (Math.abs(at.getX() - front) > STORM_SEEN) {
                continue;
            }
            for (int dz : STORM_PUFFS_Z) {
                for (int dy : STORM_PUFFS_Y) {
                    Location puff = new Location(world, front, at.getY() + dy, at.getZ() + dz);
                    player.spigot().playEffect(puff, Effect.WITCH_MAGIC, 0, 0, 0.1f, 2.5f, 3.5f, 0f, 14, STORM_SEEN);
                }
            }
        }
    }

    /** Where the Storm is, for the sidebar: how far behind the viewer, or on which island. */
    private String stormLine(Gamer viewer) {
        if (seconds < race.stormStart) {
            return ChatColor.WHITE + "Storm in " + ChatColor.LIGHT_PURPLE + clock(race.stormStart - seconds);
        }
        double front = front();
        Player player = Bukkit.getPlayer(viewer.id);
        if (player != null && !viewer.eliminated && !viewer.respawning && player.getGameMode() == GameMode.SURVIVAL) {
            int behind = (int) Math.floor(player.getLocation().getX() - front);
            return behind < 0 ? ChatColor.WHITE + "Storm: " + ChatColor.RED + ChatColor.BOLD + "IN IT!"
                    : ChatColor.WHITE + "Storm: " + ChatColor.LIGHT_PURPLE + behind + ChatColor.WHITE + " behind";
        }
        String on = BridgeRaceMap.ISLES[BridgeRaceMap.START].name;
        for (BridgeRaceMap.Isle isle : BridgeRaceMap.ISLES) {
            if (front >= isle.west()) {
                on = isle.name;
            }
        }
        return ChatColor.WHITE + "Storm: " + ChatColor.LIGHT_PURPLE + "past " + on;
    }

    /** Each second the Storm; the end of the race in time: the player still in who went the farthest east wins, else a draw. */
    @Override
    void events() {
        storm();
        if (phase != Phase.PLAYING) {
            return;
        }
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
        return x == null ? BridgeRaceMap.START_X : x;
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

    /**
     * The places for the Rago Cup: the winner, then the others as the race stood (still in, the
     * farthest, the most lives), those level on all three together.
     */
    @Override
    List<List<UUID>> places(Team winner) {
        List<List<UUID>> places = new ArrayList<>();
        if (winner != null) {
            places.add(new ArrayList<>(winner.members));
        }
        Gamer previous = null;
        for (Gamer gamer : standings()) {
            if (winner != null && gamer.team == winner) {
                continue;
            }
            boolean level = previous != null && previous.eliminated == gamer.eliminated
                    && progress(reachedOf(previous), farthestOf(previous)) == progress(reachedOf(gamer), farthestOf(gamer))
                    && livesOf(previous) == livesOf(gamer);
            if (level && !places.isEmpty()) {
                places.get(places.size() - 1).add(gamer.id);
            } else {
                places.add(new ArrayList<>(Collections.singletonList(gamer.id)));
            }
            previous = gamer;
        }
        return places;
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

    /**
     * While it waits: the players in and the start; then the time left, the Storm, the first players
     * and the viewer's lives.
     */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        if (phase == Phase.WAITING) {
            lines.add(ChatColor.WHITE + "Players: " + ChatColor.GREEN + present().size() + ChatColor.GRAY + "/" + race.maxPlayers);
            lines.add(waitLeft >= 0 ? ChatColor.WHITE + "Starts in " + ChatColor.GREEN + clock(waitLeft + 1)
                    : ChatColor.WHITE + "Waiting for players...");
            lines.add("");
            lines.add(ChatColor.WHITE + "Lives: " + ChatColor.RED + hearts(race.lives));
            lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + mapName(instance.map().world()));
            return lines;
        }
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..."
                : ChatColor.WHITE + "Ends in " + ChatColor.GREEN + clock(Math.max(0, race.duration - seconds)));
        lines.add(stormLine(viewer));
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
        player.sendMessage(ChatColor.LIGHT_PURPLE + "At " + clock(race.stormStart) + " the Storm rises behind you: "
                + race.stormSeconds + " seconds in it cost a life. " + ChatColor.GRAY + "Climb the high roads to bridge flat"
                + (race.items ? ", and stand on the emerald of a perch for a Fireball "
                        + "or a Bridge Egg." : "."));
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
        slots.clear();
        inStorm.clear();
        perched.clear();
    }
}
