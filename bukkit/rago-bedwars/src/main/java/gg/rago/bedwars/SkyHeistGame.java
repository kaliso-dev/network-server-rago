package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import gg.rago.lobby.api.EndOfGame;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

/**
 * Sky Heist (Abel's advanced list of modes, its fourth: « on pille, puis on sort par l'une de 3
 * balises tirées au hasard (10 s dedans, disputées) ; seul le butin sorti compte, la mort fait tout
 * perdre ; classement de saison »): an extraction game for sky-heist.joueurs-min to joueurs-max
 * players (8 to 16 meant; solo or duo), on Rago Bullion ({@link SkyHeistMap}), a treasury city in the
 * sky. An open game: the teams come while it waits, each on an insertion pod of its own; it starts
 * attente-secondes once enough players are in, sooner once full, each team then put on pods spread
 * evenly round the city. Each player starts with a wooden sword, the leather armour of the team,
 * shears, a wooden pickaxe and laine-depart wool. The map does not break: only placed blocks do. The
 * chests hold gear (as the Battle Royale's, never better than an iron sword and diamond boots) and
 * treasure ({@link Treasure}): the caches of the pods, islets, banks and depots, the strongboxes of the
 * banks and depots, the chests of the Mint's counting houses, and in the Grand Vault in the middle
 * four vault chests and the Sky Core, behind doors of iron bars that open at coffre-fort-secondes.
 * At each of balises-secondes one more of the eight extraction pads lights its beacon, drawn at
 * random, never next to another one lit. A player who stays extraction-secondes in the circle of a
 * lit beacon, with no enemy in it and without being hit, gets out with all they carry: their haul is
 * banked and they watch the end. One life: a death loses everything carried, to the killer (who takes
 * it all), else on the ground where the player died (lost in the void). At dernier-appel-secondes
 * only one beacon stays lit; at duree-secondes whoever is still in the city is lost with their loot.
 * Once only one team is left in the city, it has {@value #LAST_TEAM_SECONDS} seconds to get out. The
 * team with the biggest haul banked wins; none banked, or level, a draw. Each player's haul goes to
 * the season's board ({@link SkyHeistRecords}). No shop, no forge, no bed, no ELO. Main thread only.
 */
final class SkyHeistGame extends BedwarsGame {

    /** The game starts once two teams are in (and sky-heist.joueurs-min players). */
    static final int MIN_TEAMS = 2;
    /** The seconds before the start once an admin forced it (/forcestart). */
    static final int FORCED_WAIT_SECONDS = 5;
    /** The last team in the city has this long to get out (a beacon lights at once if none is). */
    static final int LAST_TEAM_SECONDS = 90;
    /** The doors of the vault and the final call are told this many seconds before. */
    static final int WARNING_SECONDS = 30;
    /** The circle of a beacon reaches this far up and down from the floor of its pad. */
    static final int CIRCLE_HEIGHT = 3;
    /** Updates of an extraction a second (it is counted four times a second, as {@link #quarter}). */
    static final int QUARTERS = 4;
    /** A Sky Core nobody holds, in no chest and on no ground this many seconds running is back in the vault. */
    static final int CORE_LOST_SECONDS = 3;
    /** The id in the loot of the Wind Boosts ({@link WindBoost}). */
    static final String WIND_BOOST = BattleRoyaleGame.WIND_BOOST;
    /** The id in the loot of a fishing rod (its pull is the server's). */
    static final String ROD = BattleRoyaleGame.ROD;
    /**
     * The gear of the chests, by tier (caches, strongboxes, chests of the Mint, chests of the vault):
     * the Battle Royale's kinds of items (ids of the shop, each with its amount if more than one), no
     * end stone nor obsidian (no bunker on a pad); a chest gets {@link #DRAWS} of them. The armours
     * (chainmail, iron_boots, diamond_boots) are worn once taken. The amounts are choices of Claude,
     * to set in game with Abel.
     */
    static final String[][] GEAR = {
        {"stone_sword", "chainmail", "wool 16", "plank 16", "golden_apple", ROD, "bridge_egg", "arrow 6"},
        {"iron_sword", "iron_boots", "bow", "arrow 10", "ender_pearl", WIND_BOOST + " 2", "golden_apple 2", "wool 32",
            "bridge_egg 2", ROD, "speed"},
        {"iron_sword", "diamond_boots", "bow", "arrow 16", "ender_pearl 2", WIND_BOOST + " 3", "golden_apple 3",
            "fireball", "jump", "bridge_egg 2"},
        {"iron_sword", "diamond_boots", "ender_pearl 2", WIND_BOOST + " 3", "golden_apple 3", "invisibility",
            "fireball 2", "speed"},
    };
    /** How many items of gear a chest of each tier holds. */
    static final int[] DRAWS = {3, 4, 4, 4};
    /**
     * The treasure of the chests, by tier ({@link Treasure} ids, each with its amount if more than
     * one); a chest gets {@link #TREASURE_DRAWS} of them. About 1,400 gold on the whole map, a third
     * of it in the vault. Choices of Claude, to set in game with Abel.
     */
    static final String[][] TREASURE = {
        {"coin 3", "coin 4", "coin 6", "bar", "coin 5"},
        {"bar 2", "bar 3", "coin 8", "emerald", "bar"},
        {"emerald", "emerald 2", "bar 4", "diamond", "bar 3"},
        {"diamond", "diamond 2", "emerald 2", "bar 5"},
    };
    /** How many treasures a chest of each tier holds. */
    static final int[] TREASURE_DRAWS = {2, 2, 2, 3};
    /** The names of the chests, by tier, then the Sky Core's. */
    static final String[] CHEST_NAMES = {"Cache", "Strongbox", "Mint Chest", "Vault Chest", "Sky Core"};
    /** The tier of the chest of the Sky Core (it holds the Core alone). */
    static final int CORE_TIER = 5;
    /** The names of the pads, by their angle round the middle from the east, turning to the south (+z). */
    static final String[] COMPASS = {"East", "South-East", "South", "South-West", "West", "North-West", "North",
        "North-East"};
    /** The arrows toward a place, by its angle from where the player looks, turning to their right. */
    static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    /** The order the teams that come take the pods in while it waits: the farthest from those taken first. */
    static final int[] SPREAD = {0, 8, 4, 12, 2, 10, 6, 14, 1, 9, 5, 13, 3, 11, 7, 15};
    /** The places of the end summary. */
    static final String[] HAUL_PLACES = {
        "  " + ChatColor.YELLOW + ChatColor.BOLD + "1st Haul",
        "  " + ChatColor.GOLD + ChatColor.BOLD + "2nd Haul",
        "  " + ChatColor.RED + ChatColor.BOLD + "3rd Haul",
    };

    /**
     * The treasures: what each is worth, in gold. Worth goes by the material (nothing else of the game
     * gives these: no forge, no crafting in a game). Choices of Claude, to set in game with Abel.
     */
    enum Treasure {
        COIN("coin", Material.GOLD_NUGGET, "Gold Coin", 1),
        BAR("bar", Material.GOLD_INGOT, "Gold Bar", 5),
        EMERALD("emerald", Material.EMERALD, "Emerald", 12),
        DIAMOND("diamond", Material.DIAMOND, "Diamond", 25),
        CORE("core", Material.NETHER_STAR, "Sky Core", 100);

        final String id;
        final Material material;
        final String label;
        final int value;

        Treasure(String id, Material material, String label, int value) {
            this.id = id;
            this.material = material;
            this.label = label;
            this.value = value;
        }

        /** The treasure of this id of the loot, or null. */
        static Treasure byId(String id) {
            for (Treasure treasure : values()) {
                if (treasure.id.equals(id)) {
                    return treasure;
                }
            }
            return null;
        }

        /** The treasure this material is, or null. */
        static Treasure of(Material material) {
            for (Treasure treasure : values()) {
                if (treasure.material == material) {
                    return treasure;
                }
            }
            return null;
        }

        /** So many of it, named, with its worth. */
        ItemStack item(int amount) {
            ItemStack item = new ItemStack(material, amount);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName((this == CORE ? ChatColor.AQUA + "" + ChatColor.BOLD : ChatColor.GOLD) + label);
                meta.setLore(Arrays.asList(ChatColor.GRAY + "Worth " + ChatColor.GOLD + value + " gold" + ChatColor.GRAY
                        + " each.", ChatColor.GRAY + "Only what you extract counts."));
                item.setItemMeta(meta);
            }
            return item;
        }
    }

    /** An extraction pad: its centre, its name, and whether its beacon is lit. */
    static final class Pad {
        final MapPoint point;
        final String name;
        boolean lit;

        Pad(MapPoint point, String name) {
            this.point = point;
            this.name = name;
        }

        double centreX() {
            return point.x() + 0.5;
        }

        double centreZ() {
            return point.z() + 0.5;
        }
    }

    private final BedwarsSettings.SkyHeistRules heist;
    /** The players of a team: one in the solo, two in the duo. */
    private final int teamSize;
    /** The eight pads in the order of their angle (the ring): next to each other in it, side by side on the map. */
    private final List<Pad> pads = new ArrayList<>();
    /** The pads that light, in the order they light (one at each of balises-secondes). */
    private final List<Pad> lighting = new ArrayList<>();
    /** The chests of the game, by the key of their block, and their tiers. */
    private final Map<Long, Inventory> loot = new HashMap<>();
    private final Map<Long, Integer> tiers = new HashMap<>();
    /** The chest of the Sky Core, once placed. */
    private Inventory coreChest;
    /** The pod each team starts on. */
    private final Map<Team, MapPoint> pods = new HashMap<>();
    /** What each player got out with (gold), and those who got out. */
    private final Map<UUID, Integer> banked = new HashMap<>();
    private final Set<UUID> extracted = new HashSet<>();
    /** Each player's extraction: the quarters spent in the circle, and the pad. */
    private final Map<UUID, Integer> progress = new HashMap<>();
    private final Map<UUID, Pad> extractingAt = new HashMap<>();
    private BukkitTask waiting;
    /** The seconds before the start once enough players are in; -1 while it waits for them. */
    private int waitLeft = -1;
    /** True once an admin forced the start (/forcestart): it starts with the players there, alone too. */
    private boolean forced;
    /** The beacons lit so far. */
    private int litCount;
    private boolean vaultOpen;
    private boolean finalCalled;
    /** The teams at the start. */
    private int startTeams;
    /** The second the raid ends at: duree-secondes, or sooner once one team is left. */
    private int endAt;
    private boolean lastTeamCalled;
    /** The Sky Core: who holds it (null: nobody), where it is said to be, and whether it got out. */
    private UUID coreHolder;
    private String coreWhere = "In the Vault";
    private boolean coreOut;
    private int coreMissing;
    /** The quarters of a second since the start: the action bar out of a circle is sent once a second. */
    private int quarterCount;

    SkyHeistGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, int teamSize) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.heist = settings.skyHeist();
        this.teamSize = Math.max(1, teamSize);
        this.endAt = heist.duration;
        for (Team team : teams) {
            // no bed: one life
            team.bed = false;
        }
        List<MapPoint> points = new ArrayList<>(points(SkyHeistMap.BEACONS));
        points.sort((a, b) -> Double.compare(SkyHeistMap.angle(a.x() + 0.5, a.z() + 0.5),
                SkyHeistMap.angle(b.x() + 0.5, b.z() + 0.5)));
        for (MapPoint point : points) {
            pads.add(new Pad(point, compass(SkyHeistMap.angle(point.x() + 0.5, point.z() + 0.5))));
        }
    }

    // --- Waiting for the teams --------------------------------------------------------------------

    /** The game opens: each team on its pod, where it waits for the others. */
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

    /** Open while it waits, with room for one more team. */
    @Override
    boolean joinable() {
        return phase == Phase.WAITING && waiting != null && roomForATeam();
    }

    /** Room for one more team: its players within sky-heist.joueurs-max, a team under the most, a free pod. */
    private boolean roomForATeam() {
        return present().size() + teamSize <= heist.maxPlayers && teamsHere() < maxTeams() && freeColour() != null;
    }

    @Override
    void join(Player player) {
        join(Collections.singletonList(player));
    }

    /** A team joins: the players of a side of the lobby's match (one in the solo, two in the duo), on the next free pod. */
    @Override
    void join(List<Player> side) {
        TeamColor color = freeColour();
        if (side.isEmpty() || color == null) {
            return;
        }
        Team team = new Team(color, instance.map().teams().get(color));
        team.bed = false;
        teams.add(team);
        List<String> names = new ArrayList<>();
        for (Player player : side) {
            UUID id = player.getUniqueId();
            forget(id);
            team.members.add(id);
            Gamer gamer = newGamer(player, team);
            gamers.put(id, gamer);
            host.joined(id, this);
            waitHere(player, gamer);
            names.add(gamer.coloured());
        }
        broadcast(String.join(ChatColor.GRAY + ", ", names) + ChatColor.GRAY + " joined the heist (" + ChatColor.WHITE
                + present().size() + "/" + heist.maxPlayers + ChatColor.GRAY + " players).", Sound.CLICK);
        if (!roomForATeam() && waitLeft > heist.fullWaitSeconds) {
            waitLeft = heist.fullWaitSeconds;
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
        progress.remove(id);
        extractingAt.remove(id);
    }

    /** The teams at most: as many as sky-heist.joueurs-max holds, a pod each. */
    private int maxTeams() {
        return Math.min(instance.map().completeTeams().size(), Math.max(1, heist.maxPlayers / teamSize));
    }

    /**
     * The colour (and so the pod) of the next team: of the map's, the first no team has in the order
     * of {@link #SPREAD}, so that those who wait stand far apart; null if none is free.
     */
    private TeamColor freeColour() {
        List<TeamColor> complete = instance.map().completeTeams();
        TeamColor[] all = TeamColor.values();
        for (int index : SPREAD) {
            if (index >= all.length || !complete.contains(all[index])) {
                continue;
            }
            boolean taken = false;
            for (Team team : teams) {
                taken |= team.color == all[index];
            }
            if (!taken) {
                return all[index];
            }
        }
        for (TeamColor color : complete) {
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

    /** The teams with a player still here. */
    private int teamsHere() {
        int count = 0;
        for (Team team : teams) {
            for (UUID member : team.members) {
                Gamer gamer = gamers.get(member);
                if (gamer != null && present(gamer)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    /** On their pod, nothing in hand, nothing to break. */
    private void waitHere(Player player, Gamer gamer) {
        prepare(player);
        player.setGameMode(GameMode.ADVENTURE);
        player.teleport(spawnOf(gamer));
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Sky Heist" + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + "Rago Bullion" + ChatColor.YELLOW + ": " + heist.minPlayers + " to " + heist.maxPlayers
                + " players. Loot the city, then get out through a beacon: only what you extract counts.");
        player.sendMessage(ChatColor.GRAY + "It starts " + heist.waitSeconds + " seconds once " + heist.minPlayers
                + " players are in. /spawn takes you back to the lobby.");
    }

    /**
     * /forcestart: the raid starts in {@value #FORCED_WAIT_SECONDS} seconds with the players on the
     * pods, however few (alone too). False once the game has started.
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
        broadcast(ChatColor.YELLOW + "An admin started the heist with the " + present().size() + " player"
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
        if (!forced && (teamsHere() < MIN_TEAMS || present().size() < heist.minPlayers)) {
            if (waitLeft >= 0) {
                waitLeft = -1;
                broadcast(ChatColor.YELLOW + "Not enough players any more: waiting for more.", null);
            }
            sidebars();
            return;
        }
        if (waitLeft < 0) {
            waitLeft = roomForATeam() ? heist.waitSeconds : heist.fullWaitSeconds;
        }
        if (waitLeft <= 0) {
            startGame();
            return;
        }
        if (waitLeft <= 5 || waitLeft % 10 == 0) {
            broadcast(ChatColor.YELLOW + "The heist starts in " + ChatColor.RED + waitLeft + ChatColor.YELLOW + " second"
                    + (waitLeft > 1 ? "s" : "") + "!", Sound.NOTE_STICKS);
        }
        waitLeft--;
        sidebars();
    }

    /** The teams are in: whoever left goes, each team gets its pod, then the game itself. */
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
        startTeams = teams.size();
        placeOnPods();
        super.begin();
    }

    /** Each team on a pod, the pods spread evenly round the city from one drawn at random. */
    private void placeOnPods() {
        pods.clear();
        List<MapPoint> all = new ArrayList<>();
        for (TeamColor color : TeamColor.values()) {
            BedwarsMap.Team points = instance.map().teams().get(color);
            if (points != null && points.spawn != null) {
                all.add(points.spawn);
            }
        }
        if (all.size() < teams.size()) {
            return;
        }
        Random random = ThreadLocalRandom.current();
        int[] chosen = spreadPods(teams.size(), all.size(), random.nextInt(all.size()));
        List<Team> order = new ArrayList<>(teams);
        Collections.shuffle(order, random);
        for (int i = 0; i < order.size(); i++) {
            pods.put(order.get(i), all.get(chosen[i]));
        }
    }

    /**
     * The pods of so many teams out of so many pods (ring order), as evenly spread as they go, from
     * this one: no two the same.
     */
    static int[] spreadPods(int teams, int podCount, int offset) {
        int[] chosen = new int[teams];
        for (int i = 0; i < teams; i++) {
            chosen[i] = (offset + (int) Math.round((double) i * podCount / teams)) % podCount;
        }
        return chosen;
    }

    /** Leaving while it waits: out of the game, their team too if it has nobody left; during the raid, their loot falls. */
    @Override
    void left(Gamer gamer) {
        progress.remove(gamer.id);
        extractingAt.remove(gamer.id);
        if (phase != Phase.WAITING) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && (phase == Phase.PLAYING || phase == Phase.STARTING) && !extracted.contains(gamer.id)) {
                spill(player);
            }
            return;
        }
        gamers.remove(gamer.id);
        gamer.team.members.remove(gamer.id);
        if (gamer.team.members.isEmpty()) {
            teams.remove(gamer.team);
        }
    }

    /** No "TEAM ELIMINATED" before the start, nor for a team one of which got out. */
    @Override
    void teamOut(Team team) {
        if (phase == Phase.WAITING) {
            return;
        }
        for (UUID member : team.members) {
            if (extracted.contains(member)) {
                return;
            }
        }
        super.teamOut(team);
    }

    /**
     * While it waits, the game goes on as long as someone is there. Then the raid ends once nobody is
     * left in the city (dead, out, or gone); with one team left of two or more, it has
     * {@value #LAST_TEAM_SECONDS} seconds to get out.
     */
    @Override
    void checkEnd() {
        if (phase == Phase.ENDED) {
            return;
        }
        if (phase == Phase.WAITING) {
            if (present().isEmpty()) {
                close();
            }
            return;
        }
        if (raiders() == 0) {
            raidOver(false);
            return;
        }
        if (phase == Phase.PLAYING && !lastTeamCalled && startTeams >= MIN_TEAMS && teamsInRaid() == 1) {
            lastTeam();
        }
    }

    /** The players still in the city: not dead, not out, not gone. */
    private int raiders() {
        int count = 0;
        for (Gamer gamer : gamers.values()) {
            if (!gamer.eliminated) {
                count++;
            }
        }
        return count;
    }

    private int teamsInRaid() {
        int count = 0;
        for (Team team : teams) {
            for (UUID member : team.members) {
                if (!gamers.get(member).eliminated) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    /** One team left in the city: it has so long to get out, and a beacon lights now if none is. */
    private void lastTeam() {
        lastTeamCalled = true;
        endAt = Math.min(heist.duration, seconds + LAST_TEAM_SECONDS);
        if (litPads().isEmpty() && litCount < lighting.size()) {
            light(lighting.get(litCount++));
        }
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "Last team in the city! " + ChatColor.YELLOW + "It has "
                + ChatColor.WHITE + clock(endAt - seconds) + ChatColor.YELLOW + " to get out with its loot.", Sound.NOTE_PLING);
        sidebars();
    }

    // --- The kit, the pods, the map ---------------------------------------------------------------

    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** The pod of the team: while it waits, the one of its colour; from the start, the one it was given. */
    @Override
    Location spawnOf(Gamer gamer) {
        MapPoint pod = pods.get(gamer.team);
        return pod != null ? pod.in(instance.world()) : super.spawnOf(gamer);
    }

    /** While it waits, each player stays on their pod. */
    @Override
    Location keepIn(Player player, Location from, Location to) {
        if (phase != Phase.WAITING) {
            return null;
        }
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null) {
            return null;
        }
        Location pod = spawnOf(gamer);
        if (onPod(pod, to)) {
            return null;
        }
        Location back = onPod(pod, from) ? from.clone() : pod;
        back.setYaw(to.getYaw());
        back.setPitch(to.getPitch());
        return back;
    }

    private static boolean onPod(Location pod, Location at) {
        double dx = at.getX() - pod.getX();
        double dz = at.getZ() - pod.getZ();
        return dx * dx + dz * dz <= SkyHeistMap.POD_RADIUS * SkyHeistMap.POD_RADIUS && at.getY() >= pod.getY() - 2;
    }

    /** The kit of each player: wooden sword, armour of the team, shears, wooden pickaxe, wool, pearls. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        gamer.shears = true;
        gamer.pickaxe = Math.max(0, gamer.pickaxe);
        bedwarsKit(player, gamer);
        if (heist.wool > 0) {
            give(player, gamer, new ItemStack(Material.WOOL, heist.wool, gamer.team.color.woolData()), Category.BLOCKS);
        }
        if (heist.pearls > 0) {
            give(player, gamer, new ItemStack(Material.ENDER_PEARL, heist.pearls), Category.UTILITY);
        }
        player.updateInventory();
    }

    /** One life. */
    @Override
    boolean finalDeath(Gamer gamer) {
        return true;
    }

    /** No block on an extraction pad (nobody walls a beacon in), at any height; else as any game. */
    @Override
    String cannotBuildAt(Block block) {
        for (Pad pad : pads) {
            double dx = block.getX() + 0.5 - pad.centreX();
            double dz = block.getZ() + 0.5 - pad.centreZ();
            if (dx * dx + dz * dz <= SkyHeistMap.PAD_RADIUS * SkyHeistMap.PAD_RADIUS) {
                return "You can't place blocks on an extraction pad!";
            }
        }
        return super.cannotBuildAt(block);
    }

    /**
     * A right click on a beacon (its menu is not for the game), or on the chests of the vault before
     * its doors open: nothing more.
     */
    @Override
    boolean clickedBlock(Player player, Block block) {
        if (block == null) {
            return false;
        }
        if (block.getType() == Material.BEACON) {
            return true;
        }
        Integer tier = tiers.get(Instance.key(block.getX(), block.getY(), block.getZ()));
        if (tier != null && tier >= 4 && !vaultOpen) {
            player.sendMessage(ChatColor.RED + "The Grand Vault opens at " + clock(heist.vaultSeconds) + ".");
            return true;
        }
        return false;
    }

    /** No deposit: a chest hit with gold keeps nothing for anyone (only what is extracted counts). */
    @Override
    void deposit(Player player, Block block) {
    }

    // --- The start --------------------------------------------------------------------------------

    /** The chests, the beacons to light and the doors of the vault. */
    @Override
    void setUp() {
        loot.clear();
        tiers.clear();
        coreChest = null;
        for (MapPoint point : points(SkyHeistMap.CACHES)) {
            lootChest(point, 1);
        }
        for (MapPoint point : points(SkyHeistMap.STRONGBOXES)) {
            lootChest(point, 2);
        }
        for (MapPoint point : points(SkyHeistMap.MINT_CHESTS)) {
            lootChest(point, 3);
        }
        for (MapPoint point : points(SkyHeistMap.VAULT_CHESTS)) {
            lootChest(point, 4);
        }
        for (MapPoint point : points(SkyHeistMap.CORE)) {
            coreChest = lootChest(point, CORE_TIER);
        }
        lighting.clear();
        for (int index : drawBeacons(pads.size(), heist.beacons.length, ThreadLocalRandom.current())) {
            lighting.add(pads.get(index));
        }
        if (heist.vaultSeconds <= 0) {
            openVault(false);
        }
    }

    /** The points kept in the map under this name; none on another map. */
    private List<MapPoint> points(String name) {
        List<MapPoint> kept = instance.map().spawnChoices().get(name);
        return kept == null ? Collections.<MapPoint>emptyList() : kept;
    }

    @Override
    void started() {
        title(ChatColor.GOLD + "" + ChatColor.BOLD + "RAID ON!", ChatColor.WHITE + "Loot the city, then extract at a beacon");
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + modeName + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + "Rago Bullion" + ChatColor.YELLOW + ": you are " + gamer.team.color.coloured() + ChatColor.YELLOW + ".");
        player.sendMessage(ChatColor.YELLOW + "Loot gear and treasure from the chests: caches everywhere, strongboxes in the"
                + " banks and depots, Mint chests in the counting houses. The Grand Vault in the middle opens at "
                + ChatColor.WHITE + clock(heist.vaultSeconds) + ChatColor.YELLOW + ": four vault chests and the Sky Core ("
                + Treasure.CORE.value + " gold).");
        player.sendMessage(ChatColor.AQUA + "Beacons light on the extraction pads from " + clock(heist.beacons[0])
                + ". Stay " + heist.extractSeconds + " s in a lit beacon's circle, with no enemy in it, to get out with"
                + " what you carry.");
        player.sendMessage(ChatColor.GRAY + "Only what you extract counts: die and you lose it all, to your killer."
                + " Whoever is still in at " + clock(heist.duration) + " is lost. The biggest haul wins.");
    }

    // --- The chests -------------------------------------------------------------------------------

    /** A chest of this tier at this point, on the first free block from it up (three at most); null without room. */
    private Inventory lootChest(MapPoint point, int tier) {
        Block block = point.blockIn(instance.world());
        for (int up = 0; up < 3 && block.getType() != Material.AIR; up++) {
            block = block.getRelative(BlockFace.UP);
        }
        if (block.getType() != Material.AIR) {
            return null;
        }
        instance.build(block, Material.CHEST, (byte) 0);
        Inventory chest = Bukkit.createInventory(null, 27, CHEST_NAMES[tier - 1]);
        fill(chest, tier);
        long key = Instance.key(block.getX(), block.getY(), block.getZ());
        loot.put(key, chest);
        tiers.put(key, tier);
        return chest;
    }

    /** The gear and treasure of its tier, in slots drawn at random; the Sky Core alone in its chest. */
    private void fill(Inventory chest, int tier) {
        chest.clear();
        if (tier == CORE_TIER) {
            chest.setItem(chest.getSize() / 2, Treasure.CORE.item(1));
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < chest.getSize(); slot++) {
            slots.add(slot);
        }
        Collections.shuffle(slots, random);
        List<String> gear = GameItem.loot(GEAR[tier - 1], tier, offeredItems());
        Collections.shuffle(gear, random);
        List<String> treasure = new ArrayList<>(Arrays.asList(TREASURE[tier - 1]));
        Collections.shuffle(treasure, random);
        List<String> entries = new ArrayList<>(gear.subList(0, Math.min(DRAWS[tier - 1], gear.size())));
        entries.addAll(treasure.subList(0, Math.min(TREASURE_DRAWS[tier - 1], treasure.size())));
        for (int i = 0; i < entries.size() && i < slots.size(); i++) {
            ItemStack item = lootItem(entries.get(i));
            if (item != null) {
                chest.setItem(slots.get(i), item);
            }
        }
    }

    /** The item of an entry of the loot ("coin 4", "wind_boost 2"): a treasure, a new item, Wind Boosts, a rod, an armour, wool, or the shop's. */
    private ItemStack lootItem(String entry) {
        String id = FireballRoyaleGame.lootId(entry);
        int amount = FireballRoyaleGame.lootAmount(entry);
        Treasure treasure = Treasure.byId(id);
        if (treasure != null) {
            return treasure.item(amount);
        }
        GameItem special = GameItem.byId(id);
        if (special != null) {
            // one of the new items of this mode (objets-speciaux.<item>.jeux)
            return special.create(amount);
        }
        if (WIND_BOOST.equals(id)) {
            return WindBoost.item(amount);
        }
        if (ROD.equals(id)) {
            return new ItemStack(Material.FISHING_ROD);
        }
        int armour = FireballRoyaleGame.armourOfLoot(id);
        if (armour > 0) {
            return FireballRoyaleGame.armourItem(armour);
        }
        if ("wool".equals(id)) {
            return new ItemStack(Material.WOOL, amount);
        }
        ShopItem item = catalog.byId(id);
        if (item == null || gamers.isEmpty()) {
            return null;
        }
        ItemStack stack = stack(item, gamers.values().iterator().next());
        stack.setAmount(amount);
        return stack;
    }

    /** A chest of the game holds its loot, for whoever gets there first. */
    @Override
    Inventory chest(Block block, Gamer gamer) {
        Inventory chest = loot.get(Instance.key(block.getX(), block.getY(), block.getZ()));
        return chest != null ? chest : super.chest(block, gamer);
    }

    // --- The timeline -----------------------------------------------------------------------------

    /** The beacons light, the vault opens, the final call, the end. */
    @Override
    void events() {
        while (litCount < lighting.size() && litCount < heist.beacons.length && seconds >= heist.beacons[litCount]) {
            light(lighting.get(litCount++));
        }
        if (!vaultOpen && heist.vaultSeconds - seconds == WARNING_SECONDS) {
            broadcast(ChatColor.GOLD + "The Grand Vault opens in " + WARNING_SECONDS + " seconds!", Sound.NOTE_PLING);
        }
        if (!vaultOpen && seconds >= heist.vaultSeconds) {
            openVault(true);
        }
        if (heist.finalCall > 0 && !finalCalled && heist.finalCall - seconds == WARNING_SECONDS && litPads().size() > 1) {
            broadcast(ChatColor.RED + "Final call in " + WARNING_SECONDS + " seconds: then only one beacon stays lit!",
                    Sound.NOTE_PLING);
        }
        if (heist.finalCall > 0 && !finalCalled && seconds >= heist.finalCall) {
            finalCall();
        }
        if (!lastTeamCalled && startTeams >= MIN_TEAMS && teamsInRaid() == 1) {
            lastTeam();
        }
        if (endAt - seconds == 60 || endAt - seconds == 10) {
            broadcast(ChatColor.RED + "" + ChatColor.BOLD + (endAt - seconds) + " seconds left! " + ChatColor.GRAY
                    + "Whoever is still in the city then loses everything.", Sound.NOTE_BASS);
        }
        if (seconds >= endAt) {
            raidOver(true);
        }
    }

    /** A beacon lights on its pad, with a lightning; everyone is told where. */
    private void light(Pad pad) {
        pad.lit = true;
        World world = instance.world();
        Block block = pad.point.blockIn(world);
        instance.build(block, Material.BEACON, (byte) 0);
        world.strikeLightningEffect(block.getLocation().add(0.5, 0, 0.5));
        int left = Math.max(0, lighting.size() - litCount);
        broadcast(ChatColor.AQUA + "" + ChatColor.BOLD + "BEACON LIT " + ChatColor.WHITE + pad.name + ChatColor.AQUA
                + " pad: stand " + heist.extractSeconds + " s in its circle to extract!"
                + (left > 0 ? ChatColor.GRAY + " (" + left + " more to come)" : ""), Sound.LEVEL_UP);
        title("", ChatColor.AQUA + "Beacon lit: " + ChatColor.WHITE + pad.name);
        sidebars();
    }

    /** The doors of iron bars of the Grand Vault go. */
    private void openVault(boolean announce) {
        vaultOpen = true;
        World world = instance.world();
        for (MapPoint door : points(SkyHeistMap.VAULT_DOORS)) {
            instance.build(door.blockIn(world), Material.AIR, (byte) 0);
        }
        if (announce) {
            broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "THE GRAND VAULT IS OPEN! " + ChatColor.YELLOW
                    + "Four vault chests and the Sky Core, in the middle of the Mint.", Sound.ENDERDRAGON_GROWL);
            title(ChatColor.GOLD + "" + ChatColor.BOLD + "VAULT OPEN", ChatColor.YELLOW + "The Sky Core is up for grabs");
        }
    }

    /** Final call: of the beacons lit, one stays, drawn at random; the others go out. */
    private void finalCall() {
        finalCalled = true;
        List<Pad> lit = litPads();
        if (lit.size() <= 1) {
            return;
        }
        Pad kept = lit.get(ThreadLocalRandom.current().nextInt(lit.size()));
        World world = instance.world();
        for (Pad pad : lit) {
            if (pad != kept) {
                pad.lit = false;
                instance.build(pad.point.blockIn(world), Material.AIR, (byte) 0);
            }
        }
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "FINAL CALL! " + ChatColor.YELLOW + "Only the " + ChatColor.WHITE
                + kept.name + ChatColor.YELLOW + " beacon stays lit.", Sound.ENDERDRAGON_GROWL);
        title(ChatColor.RED + "" + ChatColor.BOLD + "FINAL CALL", ChatColor.YELLOW + "Extract at the " + kept.name + " beacon");
        sidebars();
    }

    private List<Pad> litPads() {
        List<Pad> lit = new ArrayList<>();
        for (Pad pad : pads) {
            if (pad.lit) {
                lit.add(pad);
            }
        }
        return lit;
    }

    /**
     * The pads (ring order, from 0) that light, so many of this many, in the order they light: no two
     * next to each other on the ring, drawn at random among all the ways to choose them. Fewer when
     * the ring cannot hold so many apart.
     */
    static int[] drawBeacons(int ring, int count, Random random) {
        List<Integer> ways = new ArrayList<>();
        for (int size = Math.min(count, ring / 2); size > 0 && ways.isEmpty(); size--) {
            for (int mask = 0; mask < (1 << ring); mask++) {
                if (Integer.bitCount(mask) == size && apart(mask, ring)) {
                    ways.add(mask);
                }
            }
        }
        if (ways.isEmpty()) {
            return new int[0];
        }
        int mask = ways.get(random.nextInt(ways.size()));
        List<Integer> chosen = new ArrayList<>();
        for (int i = 0; i < ring; i++) {
            if ((mask & (1 << i)) != 0) {
                chosen.add(i);
            }
        }
        Collections.shuffle(chosen, random);
        int[] order = new int[chosen.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = chosen.get(i);
        }
        return order;
    }

    /** True if no two pads of this set (a bit each) are next to each other on a ring of this many. */
    static boolean apart(int mask, int ring) {
        for (int i = 0; i < ring; i++) {
            if ((mask & (1 << i)) != 0 && (mask & (1 << ((i + 1) % ring))) != 0) {
                return false;
            }
        }
        return true;
    }

    /** The name of a pad at this angle round the middle (radians from the east, turning to the south). */
    static String compass(double angle) {
        int index = (int) Math.round(angle / (Math.PI / 4)) % COMPASS.length;
        return COMPASS[(index + COMPASS.length) % COMPASS.length];
    }

    /** The time is up, or nobody is left in the city: those still in are lost, the biggest haul wins. */
    private void raidOver(boolean timeUp) {
        if (phase == Phase.ENDED) {
            return;
        }
        if (timeUp) {
            for (Gamer gamer : gamers.values()) {
                if (gamer.eliminated) {
                    continue;
                }
                gamer.eliminated = true;
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null && present(gamer)) {
                    player.closeInventory();
                    player.getInventory().clear();
                    player.getInventory().setArmorContents(null);
                    player.setGameMode(GameMode.SPECTATOR);
                    player.teleport(watchPoint());
                    player.sendMessage(ChatColor.RED + "Time is up: you are lost in the sky with all you carried.");
                }
            }
            broadcast(ChatColor.YELLOW + "Time is up: whoever was still in the city is lost.", Sound.NOTE_BASS);
        }
        recordHauls();
        int[] hauls = new int[teams.size()];
        for (int i = 0; i < teams.size(); i++) {
            hauls[i] = teamHaul(teams.get(i));
        }
        int winner = winner(hauls);
        end(winner < 0 ? null : teams.get(winner));
    }

    /** The team with the biggest haul (its index), if more than nothing and no other has as much; else -1. */
    static int winner(int[] hauls) {
        int best = -1;
        boolean level = false;
        for (int i = 0; i < hauls.length; i++) {
            if (best < 0 || hauls[i] > hauls[best]) {
                best = i;
                level = false;
            } else if (hauls[i] == hauls[best]) {
                level = true;
            }
        }
        return best < 0 || level || hauls[best] <= 0 ? -1 : best;
    }

    private int teamHaul(Team team) {
        int haul = 0;
        for (UUID member : team.members) {
            Integer got = banked.get(member);
            haul += got == null ? 0 : got;
        }
        return haul;
    }

    /** Each player's haul goes to the board of the season (the players of the start). */
    private void recordHauls() {
        SkyHeistRecords records = plugin.skyHeistRecords();
        if (records == null) {
            return;
        }
        List<SkyHeistRecords.Raid> raids = new ArrayList<>();
        for (Gamer gamer : gamers.values()) {
            Integer haul = banked.get(gamer.id);
            raids.add(new SkyHeistRecords.Raid(gamer.id, ChatColor.stripColor(gamer.name), haul == null ? 0 : haul,
                    extracted.contains(gamer.id)));
        }
        records.record(plugin.lobby().season(), raids);
    }

    // --- Extraction -------------------------------------------------------------------------------

    /**
     * Four times a second: an armour taken is worn at once; each player in the circle of a lit beacon
     * gets nearer out, unless an enemy is in it too; the action bar tells how it goes; the Sky Core
     * shines over whoever holds it.
     */
    @Override
    void quarter() {
        quarterCount++;
        Map<UUID, Location> raiders = new LinkedHashMap<>();
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && !gamer.eliminated && present(gamer)) {
                FireballRoyaleGame.wearFound(this, player, gamer);
                raiders.put(gamer.id, player.getLocation());
            }
        }
        List<Pad> lit = litPads();
        for (Map.Entry<UUID, Location> entry : raiders.entrySet()) {
            if (phase != Phase.PLAYING) {
                return;
            }
            Gamer gamer = gamers.get(entry.getKey());
            Player player = Bukkit.getPlayer(gamer.id);
            if (gamer.eliminated || player == null) {
                continue;
            }
            Location at = entry.getValue();
            Pad pad = circleOf(lit, at);
            boolean contested = pad != null && contested(pad, gamer, raiders);
            int before = pad != null && pad == extractingAt.get(gamer.id) && progress.containsKey(gamer.id)
                    ? progress.get(gamer.id) : 0;
            int now = nextProgress(before, pad != null, contested);
            if (pad == null) {
                if (before > 0) {
                    plugin.lobby().actionBar(player, ChatColor.RED + "You left the circle: extraction cancelled.");
                }
                progress.remove(gamer.id);
                extractingAt.remove(gamer.id);
            } else {
                progress.put(gamer.id, now);
                extractingAt.put(gamer.id, pad);
                if (now >= heist.extractSeconds * QUARTERS) {
                    extract(player, gamer, pad);
                    continue;
                }
                plugin.lobby().actionBar(player, contested
                        ? ChatColor.RED + "" + ChatColor.BOLD + "CONTESTED " + ChatColor.GRAY + "- an enemy is in the circle "
                                + bar(now, heist.extractSeconds * QUARTERS)
                        : ChatColor.GREEN + "" + ChatColor.BOLD + "EXTRACTING " + bar(now, heist.extractSeconds * QUARTERS)
                                + ChatColor.WHITE + " " + tenths(heist.extractSeconds * QUARTERS - now) + " s");
                if (now % QUARTERS == 0 && !contested) {
                    player.playSound(player.getLocation(), Sound.NOTE_STICKS, 1f, 0.8f + now / (float) (heist.extractSeconds * QUARTERS));
                }
                continue;
            }
            if (quarterCount % QUARTERS == 0) {
                plugin.lobby().actionBar(player, guide(player, lit));
            }
        }
        if (quarterCount % 2 == 0) {
            shineCore();
        }
    }

    /** The lit pad whose circle this place is in, or null. */
    private static Pad circleOf(List<Pad> lit, Location at) {
        for (Pad pad : lit) {
            if (inCircle(at.getX() - pad.centreX(), at.getY() - SkyHeistMap.Y, at.getZ() - pad.centreZ())) {
                return pad;
            }
        }
        return null;
    }

    /** True if a place this far from the middle of a pad (on its floor) is in the circle of its beacon. */
    static boolean inCircle(double dx, double dy, double dz) {
        return dx * dx + dz * dz <= SkyHeistMap.EXTRACT_RADIUS * SkyHeistMap.EXTRACT_RADIUS && dy >= -1 && dy <= CIRCLE_HEIGHT;
    }

    /** True if a player of another team, still in the city, stands in the circle of this pad. */
    private boolean contested(Pad pad, Gamer gamer, Map<UUID, Location> raiders) {
        for (Map.Entry<UUID, Location> other : raiders.entrySet()) {
            Gamer them = gamers.get(other.getKey());
            Location at = other.getValue();
            if (them != null && them.team != gamer.team && !them.eliminated
                    && inCircle(at.getX() - pad.centreX(), at.getY() - SkyHeistMap.Y, at.getZ() - pad.centreZ())) {
                return true;
            }
        }
        return false;
    }

    /**
     * An extraction a quarter of a second later, in quarters: on in the circle, held while an enemy
     * is in it too, back to nothing out of it.
     */
    static int nextProgress(int progress, boolean inCircle, boolean contested) {
        if (!inCircle) {
            return 0;
        }
        return contested ? progress : progress + 1;
    }

    /** A bar of ten marks, so many of them full. */
    static String bar(int done, int total) {
        int full = total <= 0 ? 10 : Math.min(10, done * 10 / total);
        StringBuilder bar = new StringBuilder(ChatColor.GREEN.toString());
        for (int i = 0; i < 10; i++) {
            if (i == full) {
                bar.append(ChatColor.DARK_GRAY);
            }
            bar.append('|');
        }
        return bar.toString();
    }

    private static String tenths(int quarters) {
        int tenths = Math.max(0, quarters) * 10 / QUARTERS;
        return (tenths / 10) + "." + (tenths % 10);
    }

    /**
     * The action bar of a player in the city, out of every circle: what they carry, and the nearest
     * beacon lit (its name, an arrow toward it, how far), else when the first lights.
     */
    private String guide(Player player, List<Pad> lit) {
        String carrying = ChatColor.GOLD + "Carrying " + number(carried(player)) + " gold";
        Location at = player.getLocation();
        Pad nearest = null;
        double best = Double.MAX_VALUE;
        for (Pad pad : lit) {
            double dx = pad.centreX() - at.getX();
            double dz = pad.centreZ() - at.getZ();
            double distance = dx * dx + dz * dz;
            if (distance < best) {
                best = distance;
                nearest = pad;
            }
        }
        if (nearest == null) {
            int next = litCount < heist.beacons.length ? heist.beacons[litCount] : -1;
            return carrying + ChatColor.GRAY + "  |  " + (next > seconds ? ChatColor.WHITE + "First beacon in "
                    + ChatColor.AQUA + clock(next - seconds) : ChatColor.RED + "No beacon lit");
        }
        double dx = nearest.centreX() - at.getX();
        double dz = nearest.centreZ() - at.getZ();
        return carrying + ChatColor.GRAY + "  |  " + ChatColor.AQUA + nearest.name + " beacon " + ChatColor.WHITE
                + arrow(at.getYaw(), dx, dz) + " " + (int) Math.round(Math.sqrt(best)) + " m";
    }

    /**
     * The arrow toward a place this far (x, z) from a player looking this way (yaw: 0 south, 90 west):
     * straight up when ahead, turning right as the place is more to their right.
     */
    static String arrow(float yaw, double dx, double dz) {
        double toward = Math.toDegrees(Math.atan2(-dx, dz));
        double turn = ((toward - yaw) % 360 + 360) % 360;
        return ARROWS[(int) Math.round(turn / 45) % ARROWS.length];
    }

    /** A hit by an enemy puts the victim's extraction back to nothing. */
    @Override
    void hit(Gamer victim, Gamer attacker) {
        super.hit(victim, attacker);
        Integer was = progress.get(victim.id);
        if (was != null && was > 0 && attacker.team != victim.team) {
            progress.put(victim.id, 0);
            Player player = Bukkit.getPlayer(victim.id);
            if (player != null) {
                plugin.lobby().actionBar(player, ChatColor.RED + "Hit! Your extraction starts again.");
            }
        }
    }

    /** Out: what the player carries is banked; they watch the end, with Play again and Leave. */
    private void extract(Player player, Gamer gamer, Pad pad) {
        emptyCraftingGrid(player);
        int haul = carried(player);
        boolean core = holdsCore(player);
        banked.put(gamer.id, (banked.containsKey(gamer.id) ? banked.get(gamer.id) : 0) + haul);
        extracted.add(gamer.id);
        progress.remove(gamer.id);
        extractingAt.remove(gamer.id);
        if (core) {
            coreOut = true;
            coreHolder = null;
            coreWhere = "Extracted";
        }
        items.died(gamer.id);
        player.closeInventory();
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        heal(player);
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(watchPoint());
        gamer.eliminated = true;
        player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "EXTRACTED!", ChatColor.GOLD + number(haul) + " gold banked");
        player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);
        ding(player);
        broadcast(gamer.coloured() + ChatColor.GREEN + " extracted at the " + ChatColor.WHITE + pad.name + ChatColor.GREEN
                + " beacon with " + ChatColor.GOLD + number(haul) + " gold" + ChatColor.GREEN + "!"
                + (core ? ChatColor.AQUA + "" + ChatColor.BOLD + " The Sky Core is out!" : ""), null);
        player.sendMessage(ChatColor.GRAY + "You are out: play again now, or watch the end of the heist.");
        EndOfGame.buttons(player);
        sidebars();
        checkEnd();
    }

    /** What this player carries is worth, in gold: their inventory and the item on their cursor. */
    static int carried(Player player) {
        int worth = value(player.getInventory().getContents());
        ItemStack cursor = player.getItemOnCursor();
        return worth + (cursor == null ? 0 : value(cursor.getType(), cursor.getAmount()));
    }

    /** What these items are worth, in gold. */
    static int value(ItemStack[] items) {
        int worth = 0;
        for (ItemStack item : items) {
            if (item != null) {
                worth += value(item.getType(), item.getAmount());
            }
        }
        return worth;
    }

    /** What so many of this material are worth, in gold: 0 for what is no treasure. */
    static int value(Material material, int amount) {
        Treasure treasure = Treasure.of(material);
        return treasure == null ? 0 : treasure.value * amount;
    }

    /** True if this player has the Sky Core: in their inventory, on their cursor, or in their crafting grid. */
    private static boolean holdsCore(Player player) {
        if (holds(player, Material.NETHER_STAR)) {
            return true;
        }
        Inventory top = player.getOpenInventory().getTopInventory();
        return top != null && top.getType() == InventoryType.CRAFTING && top.contains(Material.NETHER_STAR);
    }

    /**
     * What the player put in the crafting grid of their inventory goes back into it (at their feet
     * without room): else it is counted nowhere, and the server drops it where they stand once their
     * inventory closes (the Sky Core left on a pad by whoever got out with it).
     */
    private static void emptyCraftingGrid(Player player) {
        Inventory top = player.getOpenInventory().getTopInventory();
        if (top == null || top.getType() != InventoryType.CRAFTING) {
            return;
        }
        // slot 0 is the result, 1 to 4 the grid
        for (int slot = 1; slot < top.getSize(); slot++) {
            ItemStack item = top.getItem(slot);
            if (item != null && item.getType() != Material.AIR) {
                top.setItem(slot, null);
                hand(player, item);
            }
        }
    }

    private static boolean holds(Player player, Material material) {
        ItemStack cursor = player.getItemOnCursor();
        return player.getInventory().contains(material) || cursor != null && cursor.getType() == material;
    }

    static String number(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    // --- Deaths and the Sky Core ------------------------------------------------------------------

    /** A kill: the killer takes all the victim carried (gear and treasure, not the kit), and an armour as good as theirs. */
    @Override
    void loot(Player victim, Player killer) {
        Gamer gamer = gamers.get(killer.getUniqueId());
        Gamer dead = gamers.get(victim.getUniqueId());
        if (gamer == null || dead == null || gamer.eliminated) {
            return;
        }
        emptyCraftingGrid(victim);
        int worth = carried(victim);
        int taken = 0;
        PlayerInventory from = victim.getInventory();
        ItemStack[] contents = from.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() == Material.AIR || BattleRoyaleGame.keptOnDeath(item)) {
                continue;
            }
            from.setItem(slot, null);
            hand(killer, item);
            taken++;
        }
        ItemStack cursor = victim.getItemOnCursor();
        if (cursor != null && cursor.getType() != Material.AIR && !BattleRoyaleGame.keptOnDeath(cursor)) {
            victim.setItemOnCursor(null);
            hand(killer, cursor);
            taken++;
        }
        if (dead.armor > 0) {
            hand(killer, FireballRoyaleGame.armourItem(dead.armor));
            taken++;
        }
        if (taken > 0) {
            killer.sendMessage(ChatColor.GOLD + "You took the loot of " + dead.coloured() + ChatColor.GOLD
                    + (worth > 0 ? ": +" + number(worth) + " gold" : "") + ".");
            killer.updateInventory();
        }
    }

    /** Into the player's inventory, or at their feet without room. */
    private static void hand(Player player, ItemStack item) {
        for (ItemStack left : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }

    /**
     * A death nobody gets the kill of: what the player carried falls where they died; in the void,
     * it is lost (the Sky Core goes back to the vault).
     */
    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        progress.remove(gamer.id);
        extractingAt.remove(gamer.id);
        spill(victim);
    }

    /** What this player carries (not the kit) falls where they stand, or is lost in the void (the Sky Core back in the vault). */
    private void spill(Player player) {
        emptyCraftingGrid(player);
        Location at = player.getLocation();
        boolean inVoid = at.getY() <= instance.map().voidY() + 1;
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        boolean core = false;
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() == Material.AIR || BattleRoyaleGame.keptOnDeath(item)) {
                continue;
            }
            inventory.setItem(slot, null);
            if (item.getType() == Material.NETHER_STAR) {
                core = true;
            }
            if (!inVoid && item.getType() != Material.NETHER_STAR) {
                player.getWorld().dropItemNaturally(at, item);
            }
        }
        ItemStack cursor = player.getItemOnCursor();
        if (cursor != null && cursor.getType() == Material.NETHER_STAR) {
            core = true;
            player.setItemOnCursor(null);
        }
        if (core) {
            if (inVoid) {
                returnCore(ChatColor.AQUA + "The Sky Core fell into the void: it is back in the Grand Vault.");
            } else {
                player.getWorld().dropItemNaturally(at, Treasure.CORE.item(1));
                coreHolder = null;
                coreWhere = "Loose";
                broadcast(ChatColor.AQUA + "The Sky Core is loose where " + ChatColor.stripColor(player.getDisplayName())
                        + " fell!", Sound.NOTE_PLING);
            }
        }
    }

    /** The Sky Core back in its chest of the vault. */
    private void returnCore(String why) {
        coreHolder = null;
        coreMissing = 0;
        coreWhere = "In the Vault";
        if (coreChest != null) {
            coreChest.addItem(Treasure.CORE.item(1));
        }
        broadcast(why, Sound.NOTE_PLING);
    }

    @Override
    void outOfGame(Player victim, Gamer gamer) {
        victim.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "YOU DIED!", ChatColor.GRAY + "Your loot is lost.");
        victim.sendMessage(ChatColor.GRAY + "You are out of the heist: play again now, or watch the end.");
        EndOfGame.buttons(victim);
    }

    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        progress.remove(victim.id);
        extractingAt.remove(victim.id);
    }

    /**
     * Each second: who holds the Sky Core (everyone is told when it changes hands); nobody holding it,
     * in no chest and on no ground for {@value #CORE_LOST_SECONDS} seconds (thrown into the void, gone
     * from the ground), it is back in the vault.
     */
    @Override
    void everySecond() {
        if (coreOut || coreChest == null) {
            return;
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && !gamer.eliminated && present(gamer) && holdsCore(player)) {
                coreMissing = 0;
                if (!gamer.id.equals(coreHolder)) {
                    coreHolder = gamer.id;
                    coreWhere = gamer.coloured();
                    broadcast(gamer.coloured() + ChatColor.AQUA + " has the Sky Core! " + ChatColor.GRAY
                            + "It shines over them: take it from them.", Sound.WITHER_SPAWN);
                    player.sendMessage(ChatColor.AQUA + "You carry the Sky Core (" + Treasure.CORE.value
                            + " gold): everyone sees where you are. Get it out!");
                }
                return;
            }
        }
        coreHolder = null;
        if (coreChest.contains(Material.NETHER_STAR)) {
            coreMissing = 0;
            coreWhere = "In the Vault";
            return;
        }
        for (Inventory chest : loot.values()) {
            if (chest.contains(Material.NETHER_STAR)) {
                coreMissing = 0;
                coreWhere = "In a chest";
                return;
            }
        }
        for (Item item : instance.world().getEntitiesByClass(Item.class)) {
            if (item.isValid() && item.getItemStack().getType() == Material.NETHER_STAR) {
                coreMissing = 0;
                coreWhere = "Loose";
                return;
            }
        }
        if (++coreMissing >= CORE_LOST_SECONDS) {
            returnCore(ChatColor.AQUA + "The Sky Core was lost: it is back in the Grand Vault.");
        }
    }

    /** Sparks over whoever holds the Sky Core, seen from afar. */
    private void shineCore() {
        if (coreHolder == null) {
            return;
        }
        Player holder = Bukkit.getPlayer(coreHolder);
        Gamer gamer = gamers.get(coreHolder);
        if (holder == null || gamer == null || gamer.eliminated) {
            return;
        }
        Location above = holder.getLocation().add(0, 2.4, 0);
        holder.getWorld().spigot().playEffect(above, Effect.FIREWORKS_SPARK, 0, 0, 0.15f, 0.6f, 0.15f, 0.02f, 8, 128);
    }

    // --- The end ----------------------------------------------------------------------------------

    /** The three biggest hauls of the teams (none without a haul), and how many got out. */
    @Override
    List<String> endBoard() {
        List<String> lines = new ArrayList<>();
        List<Team> ranked = new ArrayList<>(teams);
        ranked.removeIf(team -> teamHaul(team) <= 0);
        ranked.sort((a, b) -> Integer.compare(teamHaul(b), teamHaul(a)));
        for (int i = 0; i < ranked.size() && i < HAUL_PLACES.length; i++) {
            Team team = ranked.get(i);
            List<String> names = new ArrayList<>();
            for (UUID member : team.members) {
                names.add(gamers.get(member).coloured());
            }
            lines.add(HAUL_PLACES[i] + ChatColor.GRAY + " - " + String.join(ChatColor.GRAY + ", ", names) + ChatColor.GRAY
                    + " - " + ChatColor.GOLD + number(teamHaul(team)) + " gold");
        }
        lines.add(ChatColor.GRAY + "  Extracted: " + ChatColor.WHITE + extracted.size() + ChatColor.GRAY + " of "
                + gamers.size() + " raiders");
        return lines;
    }

    /** The player's own line: their haul, their kills, and their haul of the season with its place. */
    @Override
    String summaryLine(Gamer gamer) {
        Integer haul = banked.get(gamer.id);
        String line = ChatColor.GRAY + "  You: " + (extracted.contains(gamer.id) ? number(haul == null ? 0 : haul)
                + " gold extracted" : "nothing extracted") + ", " + (gamer.kills + gamer.finalKills) + " kills";
        SkyHeistRecords records = plugin.skyHeistRecords();
        if (records != null) {
            int season = plugin.lobby().season();
            int total = records.total(season, gamer.id);
            if (total > 0) {
                line += ChatColor.GRAY + ". Season " + season + ": " + ChatColor.GOLD + number(total) + " gold"
                        + ChatColor.GRAY + " (#" + records.rank(season, gamer.id) + ")";
            }
        }
        return line;
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        cancel(waiting);
        waiting = null;
        loot.clear();
        tiers.clear();
        coreChest = null;
        pods.clear();
        progress.clear();
        extractingAt.clear();
        lighting.clear();
        for (Pad pad : pads) {
            pad.lit = false;
        }
    }

    // --- The sidebar ------------------------------------------------------------------------------

    /**
     * The next step of the raid at this second: the next beacon (when it lights, -1 for none more),
     * the vault, the final call, the end (at endAt).
     */
    static String next(BedwarsSettings.SkyHeistRules rules, int second, int beacon, int endAt) {
        String what = null;
        int when = endAt;
        if (beacon > second && beacon < when) {
            what = "Beacon";
            when = beacon;
        }
        if (rules.vaultSeconds > second && rules.vaultSeconds < when) {
            what = "Vault opens";
            when = rules.vaultSeconds;
        }
        if (rules.finalCall > second && rules.finalCall < when) {
            what = "Final call";
            when = rules.finalCall;
        }
        if (what == null) {
            what = "Raid ends";
        }
        return ChatColor.WHITE + what + " in " + ChatColor.GREEN + clock(Math.max(0, when - second));
    }

    /** While it waits: the players in and the start; then the next step, the loot, the beacons, the raiders, the Core. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        if (phase == Phase.WAITING) {
            lines.add(ChatColor.WHITE + "Players: " + ChatColor.GREEN + present().size() + ChatColor.GRAY + "/" + heist.maxPlayers);
            lines.add(waitLeft >= 0 ? ChatColor.WHITE + "Starts in " + ChatColor.GREEN + clock(waitLeft + 1)
                    : ChatColor.WHITE + "Waiting for players...");
            lines.add("");
            lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + "Rago Bullion");
            return lines;
        }
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..."
                : next(heist, seconds, litCount < heist.beacons.length ? heist.beacons[litCount] : -1, endAt));
        lines.add("");
        Player player = Bukkit.getPlayer(viewer.id);
        if (extracted.contains(viewer.id)) {
            Integer haul = banked.get(viewer.id);
            lines.add(ChatColor.WHITE + "Extracted: " + ChatColor.GOLD + number(haul == null ? 0 : haul) + " gold");
        } else if (viewer.eliminated) {
            lines.add(ChatColor.WHITE + "Carrying: " + ChatColor.RED + "lost");
        } else {
            lines.add(ChatColor.WHITE + "Carrying: " + ChatColor.GOLD + number(player == null ? 0 : carried(player)) + " gold");
        }
        lines.add(ChatColor.WHITE + (teamSize > 1 ? "Team banked: " : "Banked: ") + ChatColor.GOLD
                + number(teamHaul(viewer.team)) + " gold");
        lines.add(ChatColor.WHITE + "Beacons lit: " + ChatColor.AQUA + litPads().size());
        lines.add(ChatColor.WHITE + "Raiders left: " + ChatColor.GREEN + raiders());
        lines.add(ChatColor.WHITE + "Core: " + (coreOut ? ChatColor.GRAY + "Extracted" : ChatColor.AQUA + coreWhere));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + (viewer.kills + viewer.finalKills));
        return lines;
    }
}
