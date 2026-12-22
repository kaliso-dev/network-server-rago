package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * The Battle Royale (Abel, 12/12: « Créé un MOD BATTLE ROYALE SUR MINECRAFT comme fortnite mais en
 * mod minecraft », then « De 4 a 16 joueurs comme une partie de bedwars, non pas sur une map bedwars,
 * a toi de créé une map »; 13/12, the v3: « la map beaucoup plus grande, avec des régions », no
 * instant builds, pearls and Wind Boosts as the main items, « une shears, quelques blocs et une
 * pioche de base », « la possibilité de casser la map », balanced loot that never one-taps), on the
 * Rago Atlas ({@link BattleRoyaleMap}), a map of its own in nine named regions. An open game for
 * battle-royale.joueurs-min to joueurs-max players (4 to 16): the teams (one player in the solo, two
 * in the duo) come while it waits on a platform of glass in the sky over the Citadel, a colour each;
 * it starts battle-royale.attente-secondes once enough players are in, sooner once full. Then the
 * floor of the platform goes and everyone glides down: forward the way they look, slowly down;
 * sneaking, a dive. A player about to fall into the void, or still in the air after plane-secondes,
 * is put down on the nearest land. Each life starts with a wooden sword, the leather armour of the
 * team, shears, a wooden pickaxe, laine-depart wool of the team, perles-depart ender pearls and
 * vents-depart Wind Boosts ({@link WindBoost}). The map breaks ({@link #breaksMap}): its blocks drop
 * as in survival, so a player mines blocks to build with; the chests, the obsidian, the barriers and
 * the beds stay. No shop, no forge: loot chests stand in the buildings and on the islets (tier 1), in
 * the best places of each region (tier 2), on the spire, the temple and the shrines in the sky (tier
 * 3); supply drops (tier 4) fall in the zone at ravitaillements-secondes. The loot is of blocks, rods,
 * bridge eggs, pearls and Wind Boosts above all, the swords no better than iron and the armour no
 * better than diamond: no item kills at a blow. An armour found is worn at once and kept, as in Bed
 * Wars. The team's bed goes where a player of it puts it: a player of the team who dies while it
 * stands comes back on its place once, and it is gone; a bed broken gives its breaker loot; at the
 * last step of the zone the beds go. A death without a bed is the end, and the killer takes what the
 * victim found. The zone (the world border, only the game's own damage) starts over the whole map,
 * then closes at zone-paliers-secondes to zone-tailles and moves at each step toward one of the
 * middles of the map drawn at the start ({@link #stepCentre}), which every player is told; out of it a
 * player loses zone-degats health each second, more at each step. The last team standing wins; at
 * duree-secondes, the team still in with the most kills, else it is a draw. No ELO. Main thread only.
 */
final class BattleRoyaleGame extends BedwarsGame {

    /** The game starts once two teams are in (and battle-royale.joueurs-min players). */
    static final int MIN_TEAMS = 2;
    /** The seconds before the drop once an admin forced the start (/forcestart). */
    static final int FORCED_WAIT_SECONDS = 5;
    /** The id in the loot of the Wind Boosts ({@link WindBoost}). */
    static final String WIND_BOOST = "wind_boost";
    /** The id in the loot of a fishing rod (its pull is the server's). */
    static final String ROD = "rod";
    /**
     * What the loot chests hold, by tier (the chests of the buildings and the islets, those of the
     * best places of each region, those of the spire, the temple and the shrines, the supply drops):
     * ids of the items of the shop, each with its amount if more than one, and {@value #WIND_BOOST}
     * (Wind Boosts) and {@value #ROD} (a fishing rod); a chest gets {@link #DRAWS} of them, drawn at
     * random. The armours (chainmail, iron_boots, diamond_boots) are worn once taken. Abel, 13/12:
     * balanced, nothing that kills at a blow (no sword better than iron, no TNT), the blocks, the rod,
     * the eggs, the pearls and the Wind Boosts first (« inspire-toi du blitz d'hypixel, mais focus
     * block placement, rod et œuf »). The amounts are choices of Claude, to set in game with Abel.
     */
    static final String[][] LOOT = {
        {"stone_sword", "chainmail", "wool 24", "plank 16", "bridge_egg", ROD, WIND_BOOST + " 2", "ender_pearl",
            "golden_apple", "arrow 6"},
        {"iron_sword", "iron_boots", "bow", "arrow 10", WIND_BOOST + " 3", "ender_pearl 2", "bridge_egg 2",
            "golden_apple 2", "wool 32", "end_stone 12", ROD, "speed", "fireball"},
        {"iron_sword", "diamond_boots", "bow", "arrow 16", "ender_pearl 3", WIND_BOOST + " 4", "bridge_egg 3",
            "golden_apple 3", "jump", "fireball 2", "obsidian 4"},
        {"iron_sword", "diamond_boots", "ender_pearl 4", WIND_BOOST + " 5", "golden_apple 4", "bridge_egg 4",
            "invisibility", "fireball 3", "speed", "wool 64"},
    };
    /** How many items a loot chest of each tier holds. */
    static final int[] DRAWS = {4, 5, 6, 7};
    /** The names of the loot chests, by tier. */
    private static final String[] CHEST_NAMES = {"Island Chest", "Treasure Chest", "Royal Chest", "Supply Drop"};
    /** The tier of the loot a bed broken gives its breaker: the emeralds'. */
    static final int BED_LOOT_TIER = 3;

    /** The platform: its floor of glass this far around the middle (blocks)... */
    static final int PLATFORM_RADIUS = 6;
    /** ...and a fence of barriers around it up to this far, this high. */
    static final int FENCE_RADIUS = 8;
    static final int FENCE_HEIGHT = 3;
    /** Gliding: the speed forward and down each tick (blocks), the way the player looks. */
    static final double GLIDE_FORWARD = 0.75;
    static final double GLIDE_DOWN = 0.3;
    /** Sneaking, a dive: slower forward, much faster down. */
    static final double DIVE_FORWARD = 0.4;
    static final double DIVE_DOWN = 1.2;
    /** A glider this close above the void is put down on the nearest island. */
    static final int RESCUE_ABOVE_VOID = 6;
    /** The zone at its start holds the whole world: its farthest points, and this many blocks around them. */
    static final double ZONE_MARGIN = 16;
    /** The damage buffer of the world border: so wide that the border itself hurts nobody. */
    private static final double NO_BORDER_DAMAGE = 1_000_000;
    /** The zone closing is announced this many seconds before. */
    static final int ZONE_WARNING = 30;
    /** A supply drop lands on the ground this far around its point at most. */
    static final int LANDING_RADIUS = 6;
    /** The place of the last supply drop is in the sidebar this long. */
    static final int DROP_SHOWN_SECONDS = 45;
    /** A player is told the name of the region they come into, not twice within this many seconds. */
    static final int REGION_TOLD_SECONDS = 10;

    static final String BED_NAME = ChatColor.GREEN + "Team Bed" + ChatColor.GRAY + " (right click on a block)";
    private static final String CHECK = "✔";
    private static final String CROSS = "✘";

    private final BedwarsSettings.BattleRoyaleRules royale;
    /** The players of a team: one in the solo, two in the duo. */
    private final int teamSize;
    /** True on a world of the Battle Royale: the platform in the sky and the gliding drop; false on another map (the demo). */
    private final boolean sky;
    /** The blocks of the platform and its fence, built for the wait, gone at the drop. */
    private final List<Block> platform = new ArrayList<>();
    /** The loot chests, by the key of their block. */
    private final Map<Long, Inventory> loot = new HashMap<>();
    /** The players still gliding down, and when they jumped. */
    private final Map<UUID, Long> gliding = new HashMap<>();
    /**
     * The gliders the server has seen in the air: only then is the client's word that one stands on
     * something taken (in the first ticks after the floor goes, the client still says it stands on it).
     */
    private final Set<UUID> airborne = new HashSet<>();
    /** Where each player whose team's bed was used comes back (its place). */
    private final Map<UUID, Location> respawnAt = new HashMap<>();
    /** The teams whose bed is gone (used, broken, or taken by the zone): no bed to put any more. */
    private final Set<Team> bedsGone = new HashSet<>();
    /** The players out of the zone at the last second: told once when they go out. */
    private final Set<UUID> outside = new HashSet<>();
    private BukkitTask waiting;
    private BukkitTask glide;
    /** The seconds before the start once two teams are in; -1 while it waits for them. */
    private int waitLeft = -1;
    /** True once an admin forced the start (/forcestart): it starts with the players there, alone too. */
    private boolean forced;
    /** The middle of the zone (x, z) now, and its side at the start. */
    private double zoneX;
    private double zoneZ;
    private double zoneStart;
    /** Where the zone goes (x, z): a middle of the map drawn at the start, its last step around it. */
    private double targetX;
    private double targetZ;
    /** The zone moving: from (x, z), by (x, z), from this second, over this many; moveSeconds 0 when still. */
    private double moveFromX;
    private double moveFromZ;
    private double moveByX;
    private double moveByZ;
    private int moveFrom;
    private int moveSeconds;
    /** The region each player was last told they came into, and when. */
    private final Map<UUID, BattleRoyaleMap.Region> regionOf = new HashMap<>();
    private final Map<UUID, Integer> regionToldAt = new HashMap<>();
    /** 0 before the zone closes; then the step it closes to (1 for the first). */
    private int zoneStep;
    /** The last supply drop: where (x, z) and when, or -1. */
    private int dropX;
    private int dropZ;
    private int dropAt = -1;

    BattleRoyaleGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, int teamSize) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.royale = settings.battleRoyale();
        this.teamSize = Math.max(1, teamSize);
        this.sky = BattleRoyaleMap.isBattleRoyaleMap(instance.map().world());
        for (Team team : teams) {
            // no bed until a player of the team puts it
            team.bed = false;
        }
    }

    // --- Waiting for the teams --------------------------------------------------------------------

    /** The game opens: the platform in the sky, where its players wait for the others. */
    @Override
    void begin() {
        phase = Phase.WAITING;
        if (sky) {
            buildPlatform();
        }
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

    /** Room for one more team: its players within battle-royale.joueurs-max, a team under the most, a free colour. */
    private boolean roomForATeam() {
        return present().size() + teamSize <= royale.maxPlayers && teamsHere() < maxTeams() && freeColour() != null;
    }

    @Override
    void join(Player player) {
        join(Collections.singletonList(player));
    }

    /** A team joins: the players of a side of the lobby's match (one in the solo, two in the duo), in the next free colour. */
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
        broadcast(String.join(ChatColor.GRAY + ", ", names) + ChatColor.GRAY + " joined the Battle Royale (" + ChatColor.WHITE
                + present().size() + "/" + royale.maxPlayers + ChatColor.GRAY + " players).", Sound.CLICK);
        if (!roomForATeam() && waitLeft > royale.fullWaitSeconds) {
            waitLeft = royale.fullWaitSeconds;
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
        gliding.remove(id);
        airborne.remove(id);
        respawnAt.remove(id);
        outside.remove(id);
    }

    /** The teams at most: as many as battle-royale.joueurs-max holds, a colour of the map each. */
    private int maxTeams() {
        return Math.min(instance.map().completeTeams().size(), Math.max(1, royale.maxPlayers / teamSize));
    }

    /** The first colour of the map no team has, or null. */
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

    /** On the platform (on their island on another map), nothing in hand, nothing to break. */
    private void waitHere(Player player, Gamer gamer) {
        prepare(player);
        player.setGameMode(GameMode.ADVENTURE);
        player.teleport(spawnOf(gamer));
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Battle Royale" + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.YELLOW + ": " + royale.minPlayers + " to " + royale.maxPlayers
                + " players, the last team standing wins.");
        player.sendMessage(ChatColor.GRAY + "It starts " + royale.waitSeconds + " seconds once " + royale.minPlayers
                + " players are in. "
                + "/spawn takes you back to the lobby.");
    }

    /**
     * /forcestart: the drop comes in {@value #FORCED_WAIT_SECONDS} seconds with the players on the
     * platform, however few (alone too). False once the game has started.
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
        broadcast(ChatColor.YELLOW + "An admin started the Battle Royale with the " + present().size() + " player"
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
        if (!forced && (teamsHere() < MIN_TEAMS || present().size() < royale.minPlayers)) {
            if (waitLeft >= 0) {
                waitLeft = -1;
                broadcast(ChatColor.YELLOW + "Not enough players any more: waiting for more.", null);
            }
            sidebars();
            return;
        }
        if (waitLeft < 0) {
            waitLeft = roomForATeam() ? royale.waitSeconds : royale.fullWaitSeconds;
        }
        if (waitLeft <= 0) {
            startGame();
            return;
        }
        if (waitLeft <= 5 || waitLeft % 10 == 0) {
            broadcast(ChatColor.YELLOW + "The Battle Royale starts in " + ChatColor.RED + waitLeft + ChatColor.YELLOW
                    + " second" + (waitLeft > 1 ? "s" : "") + "!", Sound.NOTE_STICKS);
        }
        waitLeft--;
        sidebars();
    }

    /** The teams are in: whoever left goes, then the game itself (its chests, the countdown, the drop). */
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
        super.begin();
    }

    /** Leaving while it waits: out of the game, their team too if it has nobody left. */
    @Override
    void left(Gamer gamer) {
        gliding.remove(gamer.id);
        airborne.remove(gamer.id);
        respawnAt.remove(gamer.id);
        outside.remove(gamer.id);
        if (phase != Phase.WAITING) {
            return;
        }
        gamers.remove(gamer.id);
        gamer.team.members.remove(gamer.id);
        if (gamer.team.members.isEmpty()) {
            teams.remove(gamer.team);
        }
    }

    /** No team is out before the start: a team that leaves while it waits is just gone. */
    @Override
    void teamOut(Team team) {
        if (phase != Phase.WAITING) {
            super.teamOut(team);
        }
    }

    /** While it waits, the game goes on as long as someone is there; then the last team standing wins. */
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

    // --- The platform and the drop ----------------------------------------------------------------

    /** The floor of glass of the platform over the middle, and its fence of barriers. */
    private void buildPlatform() {
        MapPoint centre = platformCentre();
        if (centre == null) {
            return;
        }
        World world = instance.world();
        int cx = centre.blockX();
        int floor = centre.blockY() - 1;
        int cz = centre.blockZ();
        for (int dx = -FENCE_RADIUS; dx <= FENCE_RADIUS; dx++) {
            for (int dz = -FENCE_RADIUS; dz <= FENCE_RADIUS; dz++) {
                int part = platformPart(dx, dz);
                if (part == 1) {
                    Block block = world.getBlockAt(cx + dx, floor, cz + dz);
                    instance.build(block, Material.STAINED_GLASS, (byte) 3);
                    platform.add(block);
                } else if (part == 2) {
                    for (int up = 1; up <= FENCE_HEIGHT; up++) {
                        Block block = world.getBlockAt(cx + dx, floor + up, cz + dz);
                        instance.build(block, Material.BARRIER, (byte) 0);
                        platform.add(block);
                    }
                }
            }
        }
    }

    /** What the platform has at this offset from its middle: 1 its floor, 2 its fence, 0 nothing. */
    static int platformPart(int dx, int dz) {
        int distance = dx * dx + dz * dz;
        if (distance <= PLATFORM_RADIUS * PLATFORM_RADIUS + PLATFORM_RADIUS) {
            return 1;
        }
        return distance <= FENCE_RADIUS * FENCE_RADIUS ? 2 : 0;
    }

    /** The middle of the platform, a block over its floor: the bed point of the teams of a world of the Battle Royale. */
    private MapPoint platformCentre() {
        for (Team team : teams) {
            if (team.points != null && team.points.bed != null) {
                return team.points.bed;
            }
        }
        return null;
    }

    /** The countdown is over: the floor goes, everyone glides down. */
    @Override
    void started() {
        if (!sky) {
            title(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.WHITE + "Loot the chests, find the others.");
            return;
        }
        for (Block block : platform) {
            instance.build(block, Material.AIR, (byte) 0);
        }
        platform.clear();
        airborne.clear();
        long now = System.currentTimeMillis();
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated) {
                continue;
            }
            // nobody is put back on the platform as sinking under it (see unstuck)
            gamer.unstickUntil = 0L;
            gliding.put(gamer.id, now);
            player.sendMessage(ChatColor.AQUA + "Glide down: look where you want to land, sneak to dive.");
        }
        title(ChatColor.AQUA + "" + ChatColor.BOLD + "JUMP!", ChatColor.WHITE + "Look where you want to land, sneak to dive");
        glide = repeat(1L, 1L, this::glideTick);
    }

    /** Each tick: the gliders go on, land, or are put down on an island. */
    private void glideTick() {
        if (phase != Phase.PLAYING || gliding.isEmpty()) {
            cancel(glide);
            glide = null;
            return;
        }
        long now = System.currentTimeMillis();
        double rescue = instance.map().voidY() + RESCUE_ABOVE_VOID;
        for (Iterator<Map.Entry<UUID, Long>> it = gliding.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Long> entry = it.next();
            Gamer gamer = gamers.get(entry.getKey());
            Player player = Bukkit.getPlayer(entry.getKey());
            if (gamer == null || player == null || !present(gamer) || gamer.eliminated || gamer.respawning
                    || player.getGameMode() == GameMode.SPECTATOR) {
                it.remove();
                airborne.remove(entry.getKey());
                continue;
            }
            player.setFallDistance(0f);
            if (!isOnGround(player)) {
                airborne.add(gamer.id);
            }
            if (landed(player, airborne.contains(gamer.id))) {
                it.remove();
                airborne.remove(gamer.id);
                continue;
            }
            Location at = player.getLocation();
            boolean late = now - entry.getValue() > royale.glideSeconds * 1000L;
            if (late || at.getY() < rescue) {
                it.remove();
                airborne.remove(gamer.id);
                putDown(player, late);
                continue;
            }
            player.setVelocity(glideVelocity(at.getYaw(), player.isSneaking()));
        }
    }

    /** The speed of a glider for a tick: forward the way they look (yaw 0 is south, +z), and down; a dive when diving. */
    static Vector glideVelocity(float yaw, boolean diving) {
        double radians = Math.toRadians(yaw);
        double forward = diving ? DIVE_FORWARD : GLIDE_FORWARD;
        return new Vector(-Math.sin(radians) * forward, -(diving ? DIVE_DOWN : GLIDE_DOWN), Math.cos(radians) * forward);
    }

    /**
     * True once a glider stands on something, or is in water or lava. The client's word that it stands
     * counts only once the server has seen the glider in the air ({@link #airborne}); the blocks under
     * its feet are the server's own.
     */
    private static boolean landed(Player player, boolean seenInAir) {
        Block feet = player.getLocation().getBlock();
        return landed(isOnGround(player), seenInAir, feet.isLiquid(), feet.getRelative(BlockFace.DOWN).getType().isSolid());
    }

    /** The rule of {@link #landed(Player, boolean)}: the client's word, once seen in the air, or the server's blocks. */
    static boolean landed(boolean clientOnGround, boolean seenInAir, boolean inLiquid, boolean solidUnder) {
        return (seenInAir && clientOnGround) || inLiquid || solidUnder;
    }

    @SuppressWarnings("deprecation") // Entity#isOnGround: told by the client
    private static boolean isOnGround(Player player) {
        return player.isOnGround();
    }

    /**
     * A glider below the void (a lag carried them past the rescue height between two ticks): put down on
     * the nearest island rather than killed. False if the player does not glide.
     */
    boolean rescueGlider(Player player) {
        if (gliding.remove(player.getUniqueId()) == null) {
            return false;
        }
        airborne.remove(player.getUniqueId());
        putDown(player, false);
        return true;
    }

    /** A glider who would miss the islands (or glides too long): on the nearest landing of the map. */
    private void putDown(Player player, boolean late) {
        Location at = player.getLocation();
        MapPoint spot = nearest(points(BattleRoyaleMap.LANDINGS), at.getX(), at.getZ());
        if (spot == null) {
            return;
        }
        player.setVelocity(new Vector(0, 0, 0));
        player.setFallDistance(0f);
        Location to = spot.in(instance.world());
        to.setYaw(at.getYaw());
        to.setPitch(at.getPitch());
        player.teleport(to);
        player.sendMessage(ChatColor.YELLOW + (late ? "Still in the air: put down on the nearest island."
                : "You would have missed the islands: put down on the nearest one."));
    }

    /** The point of these nearest to (x, z), or null when there is none. */
    static MapPoint nearest(List<MapPoint> points, double x, double z) {
        MapPoint best = null;
        double bestDistance = Double.MAX_VALUE;
        for (MapPoint point : points) {
            double dx = point.x() - x;
            double dz = point.z() - z;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                best = point;
                bestDistance = distance;
            }
        }
        return best;
    }

    /**
     * The points kept in the map of the Battle Royale (Chests, Middles, Landings); on
     * another map (the demo), the like of its own: its forges, its emeralds (else the spectator point)
     * and the spawns of its teams.
     */
    private List<MapPoint> points(String name) {
        BedwarsMap map = instance.map();
        List<MapPoint> kept = map.spawnChoices().get(name);
        if (kept != null && !kept.isEmpty()) {
            return kept;
        }
        List<MapPoint> points = new ArrayList<>();
        if (BattleRoyaleMap.MIDDLES.equals(name)) {
            points.addAll(map.emeralds());
            if (points.isEmpty()) {
                points.add(map.spectatorPoint());
            }
            return points;
        }
        for (TeamColor color : map.completeTeams()) {
            BedwarsMap.Team team = map.teams().get(color);
            MapPoint point = BattleRoyaleMap.CHESTS.equals(name) ? team.generator : team.spawn;
            if (point != null) {
                points.add(point);
            }
        }
        return points;
    }

    // --- What the Battle Royale changes -------------------------------------------------------------

    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** The loot chests and the zone; on another map than those of the Battle Royale, its beds go (each team puts its own). */
    @Override
    void setUp() {
        World world = instance.world();
        world.getWorldBorder().reset();
        BedwarsMap map = instance.map();
        for (BedwarsMap.Team team : map.teams().values()) {
            if (team.bed != null) {
                for (Block half : Instance.bedOf(team.bed.blockIn(world))) {
                    half.setType(Material.AIR, false);
                }
            }
        }
        for (Team team : teams) {
            team.bed = false;
        }
        for (MapPoint point : points(BattleRoyaleMap.CHESTS)) {
            lootChest(point, 1);
        }
        for (MapPoint point : map.diamonds()) {
            lootChest(point, 2);
        }
        for (MapPoint point : map.emeralds()) {
            lootChest(point, 3);
        }
        List<MapPoint> middles = points(BattleRoyaleMap.MIDDLES);
        List<MapPoint> all = new ArrayList<>(middles);
        all.addAll(points(BattleRoyaleMap.CHESTS));
        all.addAll(points(BattleRoyaleMap.LANDINGS));
        all.addAll(map.diamonds());
        all.addAll(map.emeralds());
        // the zone starts over the whole map, then goes toward a middle drawn now
        double[] centre = boxCentre(all);
        zoneX = centre[0];
        zoneZ = centre[1];
        zoneStart = zoneSide(all, zoneX, zoneZ, ZONE_MARGIN);
        MapPoint target = middles.isEmpty() ? null : middles.get(ThreadLocalRandom.current().nextInt(middles.size()));
        targetX = target == null ? zoneX : target.x();
        targetZ = target == null ? zoneZ : target.z();
        moveSeconds = 0;
        WorldBorder border = world.getWorldBorder();
        border.setCenter(zoneX, zoneZ);
        border.setDamageAmount(0);
        border.setDamageBuffer(NO_BORDER_DAMAGE);
        border.setWarningDistance(0);
        border.setSize(zoneStart);
    }

    /** The middle (x, z) of the box around these points; (0, 0) without any. */
    static double[] boxCentre(List<MapPoint> points) {
        if (points.isEmpty()) {
            return new double[] {0, 0};
        }
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (MapPoint point : points) {
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minZ = Math.min(minZ, point.z());
            maxZ = Math.max(maxZ, point.z());
        }
        return new double[] {(minX + maxX) / 2, (minZ + maxZ) / 2};
    }

    /**
     * Where the middle of the zone goes when it closes from this side to the next: as near the target
     * (tx, tz) as it can while the smaller square stays in the one it closes from (at most half the
     * difference of the sides on each axis), so nobody inside is left out by the move alone.
     */
    static double[] stepCentre(double x, double z, double side, double next, double tx, double tz) {
        double room = Math.max(0, (side - next) / 2);
        return new double[] {x + clamp(tx - x, room), z + clamp(tz - z, room)};
    }

    private static double clamp(double value, double room) {
        return Math.max(-room, Math.min(room, value));
    }

    /** The side of the square around (x, z) that holds all these points, with this margin around them. */
    static double zoneSide(List<MapPoint> points, double x, double z, double margin) {
        double far = 0;
        for (MapPoint point : points) {
            far = Math.max(far, Math.max(Math.abs(point.x() - x), Math.abs(point.z() - z)));
        }
        return 2 * (far + margin);
    }

    /**
     * The wooden sword, the armour of the player, shears and a wooden pickaxe (Abel, 13/12: « une
     * shears, quelques blocs et une pioche de base »), the wool, the ender pearls and the Wind Boosts
     * of the start, and the bed while the team has it in hand.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        gamer.shears = true;
        gamer.pickaxe = Math.max(0, gamer.pickaxe);
        bedwarsKit(player, gamer);
        if (royale.wool > 0) {
            give(player, gamer, new ItemStack(Material.WOOL, royale.wool, gamer.team.color.woolData()), Category.BLOCKS);
        }
        if (royale.pearls > 0) {
            give(player, gamer, new ItemStack(Material.ENDER_PEARL, royale.pearls), Category.UTILITY);
        }
        if (royale.windBoosts > 0) {
            give(player, gamer, WindBoost.item(royale.windBoosts), null);
        }
        if (bedInHand(gamer.team)) {
            give(player, gamer, bedItem(), null);
        }
        player.updateInventory();
    }

    /** Four times a second: an armour taken from a chest is worn at once. */
    @Override
    void quarter() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && !gamer.eliminated && !gamer.respawning && present(gamer)) {
                FireballRoyaleGame.wearFound(this, player, gamer);
            }
        }
    }

    /** A kill: the killer takes what the victim found (not the wooden sword nor the bed), and an armour as good as theirs. */
    @Override
    void loot(Player victim, Player killer) {
        Gamer gamer = gamers.get(killer.getUniqueId());
        Gamer dead = gamers.get(victim.getUniqueId());
        if (gamer == null || dead == null || gamer.eliminated || gamer.respawning) {
            return;
        }
        int taken = 0;
        PlayerInventory from = victim.getInventory();
        ItemStack[] contents = from.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() == Material.AIR || keptOnDeath(item)) {
                continue;
            }
            from.setItem(slot, null);
            hand(killer, item);
            taken++;
        }
        if (dead.armor > 0) {
            hand(killer, FireballRoyaleGame.armourItem(dead.armor));
            taken++;
        }
        if (taken > 0) {
            killer.sendMessage(ChatColor.GOLD + "You took the loot of " + dead.coloured() + ChatColor.GOLD + ".");
            killer.updateInventory();
        }
    }

    /** A death nobody gets the kill of, out of the void: what the player found falls where they died. */
    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        Location at = victim.getLocation();
        if (at.getY() <= instance.map().voidY() + 1) {
            return;
        }
        PlayerInventory inventory = victim.getInventory();
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item != null && item.getType() != Material.AIR && !keptOnDeath(item)) {
                inventory.setItem(slot, null);
                victim.getWorld().dropItemNaturally(at, item);
            }
        }
    }

    /** What a death takes away rather than gives: the wooden sword, the shears and the wooden pickaxe of the kit, the bed. */
    static boolean keptOnDeath(ItemStack item) {
        return keptOnDeath(item.getType()) || isTeamBed(item);
    }

    /** The items of the kit that every life starts with again: nobody takes them. */
    static boolean keptOnDeath(Material type) {
        return type == Material.WOOD_SWORD || type == Material.SHEARS || type == Material.WOOD_PICKAXE;
    }

    /** Into the player's inventory, or at their feet without room. */
    private static void hand(Player player, ItemStack item) {
        for (ItemStack left : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }

    // --- The bed ----------------------------------------------------------------------------------

    /** The team's bed, to put on a block: its name tells what it is for. */
    static ItemStack bedItem() {
        ItemStack bed = new ItemStack(Material.BED);
        ItemMeta meta = bed.getItemMeta();
        meta.setDisplayName(BED_NAME);
        meta.setLore(Arrays.asList(ChatColor.GRAY + "Put it anywhere: a player of your", ChatColor.GRAY
                + "team who dies comes back on it", ChatColor.GRAY + "once. Broken, it is gone."));
        bed.setItemMeta(meta);
        return bed;
    }

    /** True if this item is the bed of a team of the Battle Royale. */
    static boolean isTeamBed(ItemStack item) {
        return named(item, Material.BED, BED_NAME);
    }

    private static boolean named(ItemStack item, Material type, String name) {
        return item != null && item.getType() == type && item.hasItemMeta() && item.getItemMeta().hasDisplayName()
                && name.equals(item.getItemMeta().getDisplayName());
    }

    /** True while the team has its bed in hand: not put yet, not gone. */
    private boolean bedInHand(Team team) {
        return !team.bed && !bedsGone.contains(team);
    }

    /**
     * A player puts the team's bed on the top of this block: its foot on the block above, its head
     * the way the player looks ({@link Bedwars2012Game#hideBed}). Refused, with a message, where a
     * block cannot go or on what is not free.
     */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to put a bed
    void putBed(Player player, Block clicked, BlockFace face) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || phase != Phase.PLAYING || gamer.eliminated || gamer.respawning) {
            return;
        }
        Team team = gamer.team;
        if (!bedInHand(team)) {
            takeBeds(player);
            player.sendMessage(ChatColor.RED + (team.bed ? "Your team's bed is already in its place." : "Your team has no bed any more."));
            return;
        }
        if (gliding.containsKey(gamer.id)) {
            player.sendMessage(ChatColor.RED + "Land first!");
            return;
        }
        if (clicked == null || face != BlockFace.UP) {
            player.sendMessage(ChatColor.RED + "Put your bed on the top of a block.");
            return;
        }
        byte direction = Bedwars2012Game.direction(player.getLocation().getYaw());
        Block foot = clicked.getRelative(BlockFace.UP);
        Block head = foot.getRelative(Bedwars2012Game.towardsHead(direction));
        for (Block half : new Block[] {foot, head}) {
            if (half.getType() != Material.AIR || !half.getRelative(BlockFace.DOWN).getType().isSolid()) {
                player.sendMessage(ChatColor.RED + "Not enough room for your bed here: two free blocks on solid ground.");
                return;
            }
            String cannot = cannotBuildAt(half);
            if (cannot != null) {
                player.sendMessage(ChatColor.RED + (cannot.isEmpty() ? "You can't put your bed here!" : cannot));
                return;
            }
        }
        instance.markPlaced(foot);
        instance.markPlaced(head);
        foot.setTypeIdAndData(Material.BED_BLOCK.getId(), direction, false);
        head.setTypeIdAndData(Material.BED_BLOCK.getId(), (byte) (direction | 8), false);
        team.hiddenBed = MapPoint.block(foot);
        team.bed = true;
        for (UUID member : team.members) {
            Player mate = Bukkit.getPlayer(member);
            if (mate == null || host.gameOf(member) != this) {
                continue;
            }
            takeBeds(mate);
            mate.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "BED PLACED! " + ChatColor.GRAY + gamer.name
                    + " put your bed down: the next of your team to die comes back on it, once.");
            mate.playSound(mate.getLocation(), Sound.ORB_PICKUP, 1f, 1f);
        }
        sidebars();
    }

    /** Only the beds the teams put count as beds: the bed points of the map are the platform. */
    @Override
    Team bedTeam(Block block) {
        for (Team team : teams) {
            if (!team.bed || team.hiddenBed == null) {
                continue;
            }
            for (Block half : Instance.bedOf(team.hiddenBed.blockIn(instance.world()))) {
                if (half.equals(block)) {
                    return team;
                }
            }
        }
        return null;
    }

    /** A bed broken: as in Bed Wars, and its breaker gets loot. */
    @Override
    void breakBed(Player breaker, Team team) {
        boolean stood = team.bed;
        super.breakBed(breaker, team);
        Gamer gamer = gamers.get(breaker.getUniqueId());
        if (!stood || team.bed || gamer == null) {
            return;
        }
        List<String> table = GameItem.loot(LOOT[BED_LOOT_TIER - 1], BED_LOOT_TIER, offeredItems());
        int count = Math.min(DRAWS[BED_LOOT_TIER - 1], table.size());
        Collections.shuffle(table, ThreadLocalRandom.current());
        for (int i = 0; i < count; i++) {
            ItemStack item = lootItem(table.get(i));
            if (item != null) {
                hand(breaker, item);
            }
        }
        breaker.updateInventory();
        breaker.sendMessage(ChatColor.GOLD + "Bed broken: its loot is yours!");
    }

    /** The bed goes, for good: the team cannot put another. */
    @Override
    void destroyBed(Team team) {
        super.destroyBed(team);
        team.hiddenBed = null;
        bedsGone.add(team);
        for (UUID member : team.members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null && host.gameOf(member) == this) {
                takeBeds(player);
            }
        }
    }

    /**
     * True if this death is the last: without a bed standing. With one, the player comes back on its
     * place, once: the bed goes now (a teammate dying next is out).
     */
    @Override
    boolean finalDeath(Gamer gamer) {
        Team team = gamer.team;
        if (!team.bed || team.hiddenBed == null) {
            return true;
        }
        MapPoint foot = team.hiddenBed;
        Player player = Bukkit.getPlayer(gamer.id);
        float yaw = player == null ? 0f : player.getLocation().getYaw();
        respawnAt.put(gamer.id, new Location(instance.world(), foot.x() + 0.5, foot.y(), foot.z() + 0.5, yaw, 0f));
        destroyBed(team);
        for (UUID member : team.members) {
            Player mate = Bukkit.getPlayer(member);
            if (mate != null && host.gameOf(member) == this) {
                mate.sendMessage(ChatColor.YELLOW + "Your bed was used: " + gamer.coloured() + ChatColor.YELLOW
                        + " comes back on its place. No bed left now!");
            }
        }
        sidebars();
        return false;
    }

    /**
     * Where the bed was, for a player coming back on it, if still free and on something; else (built
     * over, or what it stood on broken) the nearest island. Without a bed, the team's spawn.
     */
    @Override
    Location spawnOf(Gamer gamer) {
        Location bed = respawnAt.get(gamer.id);
        if (bed == null) {
            return super.spawnOf(gamer);
        }
        Block feet = bed.getBlock();
        if (!feet.getType().isSolid() && !feet.getRelative(BlockFace.UP).getType().isSolid()
                && feet.getRelative(BlockFace.DOWN).getType().isSolid()) {
            return bed.clone();
        }
        MapPoint spot = nearest(points(BattleRoyaleMap.LANDINGS), bed.getX(), bed.getZ());
        if (spot == null) {
            return bed.clone();
        }
        Location to = spot.in(instance.world());
        to.setYaw(bed.getYaw());
        to.setPitch(0f);
        return to;
    }

    @Override
    void respawn(Player player, Gamer gamer) {
        super.respawn(player, gamer);
        respawnAt.remove(gamer.id);
    }

    /** The beds lying on the ground are nobody's to take. */
    @Override
    boolean refusesPickup(Player player, Item item) {
        return isTeamBed(item.getItemStack());
    }

    /** The beds go from this player's inventory and cursor. */
    private static void takeBeds(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isTeamBed(contents[i])) {
                player.getInventory().setItem(i, null);
            }
        }
        if (isTeamBed(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
        }
    }

    // --- The map breaks, the Wind Boosts ------------------------------------------------------------

    /** True if a right click of this player on this block opens a chest (not sneaking): the bed waits. */
    static boolean opensChest(Player player, Block block) {
        if (block == null || player.isSneaking()) {
            return false;
        }
        Material type = block.getType();
        return type == Material.CHEST || type == Material.TRAPPED_CHEST || type == Material.ENDER_CHEST;
    }

    /**
     * On the map of the Battle Royale, while the game is on, any block of it breaks (Abel, 13/12: « la
     * possibilité de casser la map ») and drops as in survival, under the build limit, but those
     * that stay ({@link #staysInMap}); the rollback puts them back. On another map (the demo), as
     * any game.
     */
    @Override
    boolean breaksMap(Block block) {
        if (!sky) {
            return super.breaksMap(block);
        }
        return phase == Phase.PLAYING && block.getY() <= instance.map().buildLimit() && !staysInMap(block.getType());
    }

    /**
     * The blocks of the map nobody breaks: the loot chests, the beds, the barriers and the bedrock,
     * and the obsidian (the lining of the crater of Emberforge: its lava stays in).
     */
    static boolean staysInMap(Material type) {
        switch (type) {
            case CHEST:
            case TRAPPED_CHEST:
            case ENDER_CHEST:
            case BED_BLOCK:
            case BARRIER:
            case BEDROCK:
            case OBSIDIAN:
                return true;
            default:
                return false;
        }
    }

    /** On the map of the Battle Royale, blocks go anywhere under the build limit: its chests are no spawns. */
    @Override
    boolean protectsSpawns() {
        return !sky;
    }

    /** No Wind Boost while gliding down: the glide steers the player until they land. */
    @Override
    String cannotWindBoost(Player player, Gamer gamer) {
        return gliding.containsKey(player.getUniqueId()) ? "Land first!" : null;
    }

    // --- The loot chests --------------------------------------------------------------------------

    /**
     * A loot chest of this tier at this point, on the first free block from it up (three at most):
     * its inventory, or null where there is no room.
     */
    private Inventory lootChest(MapPoint point, int tier) {
        Block block = point.blockIn(instance.world());
        for (int up = 0; up < 3 && block.getType() != Material.AIR; up++) {
            block = block.getRelative(BlockFace.UP);
        }
        if (block.getType() != Material.AIR) {
            return null;
        }
        return chestAt(block, tier);
    }

    private Inventory chestAt(Block block, int tier) {
        instance.build(block, Material.CHEST, (byte) 0);
        Inventory chest = Bukkit.createInventory(null, 27, CHEST_NAMES[tier - 1]);
        fill(chest, tier);
        loot.put(Instance.key(block.getX(), block.getY(), block.getZ()), chest);
        return chest;
    }

    /** The chest holds a draw of the loot of its tier, in slots drawn at random. */
    private void fill(Inventory chest, int tier) {
        chest.clear();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<String> table = GameItem.loot(LOOT[tier - 1], tier, offeredItems());
        Collections.shuffle(table, random);
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < chest.getSize(); slot++) {
            slots.add(slot);
        }
        Collections.shuffle(slots, random);
        int count = Math.min(DRAWS[tier - 1], table.size());
        for (int i = 0; i < count; i++) {
            ItemStack item = lootItem(table.get(i));
            if (item != null) {
                chest.setItem(slots.get(i), item);
            }
        }
    }

    /** The item of an entry of the loot ("wind_boost 2"): Wind Boosts, a rod, an armour to wear, white wool, or the item of the shop. */
    private ItemStack lootItem(String entry) {
        String id = FireballRoyaleGame.lootId(entry);
        int amount = FireballRoyaleGame.lootAmount(entry);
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

    /** A loot chest holds its loot, for whoever gets there first. */
    @Override
    Inventory chest(Block block, Gamer gamer) {
        Inventory chest = loot.get(Instance.key(block.getX(), block.getY(), block.getZ()));
        return chest != null ? chest : super.chest(block, gamer);
    }

    /** A supply drop: a chest of the best loot on the ground at one of the middles in the zone, struck by a lightning. */
    private void supplyDrop() {
        List<MapPoint> middles = new ArrayList<>(points(BattleRoyaleMap.MIDDLES));
        double side = instance.world().getWorldBorder().getSize();
        List<MapPoint> inside = new ArrayList<>();
        for (MapPoint point : middles) {
            if (!outside(point.x(), point.z(), zoneX, zoneZ, side)) {
                inside.add(point);
            }
        }
        Collections.shuffle(inside, ThreadLocalRandom.current());
        // else the middle nearest to the zone's
        MapPoint near = nearest(middles, zoneX, zoneZ);
        if (near != null && !inside.contains(near)) {
            inside.add(near);
        }
        for (MapPoint point : inside) {
            Block block = landing(point);
            if (block == null) {
                continue;
            }
            chestAt(block, 4);
            instance.world().strikeLightningEffect(block.getLocation().add(0.5, 0, 0.5));
            dropX = block.getX();
            dropZ = block.getZ();
            dropAt = seconds;
            broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "SUPPLY DROP > " + ChatColor.YELLOW + "The best loot fell at "
                    + ChatColor.WHITE + dropX + ", " + dropZ + ChatColor.YELLOW + "!", Sound.FIREWORK_LARGE_BLAST);
            sidebars();
            return;
        }
        plugin.getLogger().warning("Battle Royale: no ground for a supply drop on " + instance.map().world());
    }

    /**
     * Where a chest lands near this point: on the top of the highest block of a column from the
     * point out, up to {@link #LANDING_RADIUS} around it, with two free blocks over it; null if none.
     */
    private Block landing(MapPoint point) {
        World world = instance.world();
        int top = Math.min(254, instance.map().buildLimit());
        int bottom = Math.max(0, instance.map().voidY());
        for (int radius = 0; radius <= LANDING_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    for (int y = top; y > bottom; y--) {
                        Block block = world.getBlockAt(point.blockX() + dx, y, point.blockZ() + dz);
                        if (block.getType() == Material.AIR) {
                            continue;
                        }
                        Block above = block.getRelative(BlockFace.UP);
                        if (block.getType().isSolid() && above.getType() == Material.AIR
                                && above.getRelative(BlockFace.UP).getType() == Material.AIR) {
                            return above;
                        }
                        break;
                    }
                }
            }
        }
        return null;
    }

    // --- The zone, the supply drops, the end ---------------------------------------------------------

    @Override
    void events() {
        int t = seconds;
        for (int step = 0; step < royale.zoneSteps.length; step++) {
            if (t == royale.zoneSteps[step] - ZONE_WARNING) {
                broadcast(ChatColor.YELLOW + "The zone closes in " + ZONE_WARNING + " seconds!", Sound.NOTE_PLING);
            }
            if (t == royale.zoneSteps[step]) {
                closeZone(step);
            }
        }
        for (int drop : royale.supplyDrops) {
            if (t == drop) {
                supplyDrop();
            }
        }
        if (t == royale.duration - 60) {
            broadcast(ChatColor.YELLOW + "One minute left: then the team still in with the most kills wins.", Sound.NOTE_PLING);
        }
        if (t >= royale.duration) {
            Team leader = RoundsBedFightGame.leader(killsOfTeamsIn());
            broadcast(ChatColor.YELLOW + "Time is up: " + (leader == null ? "as many kills, nobody wins."
                    : leader.color.coloured() + ChatColor.YELLOW + " has the most kills!"), null);
            end(leader);
        }
    }

    /**
     * A step of the zone: the border closes to its side and its middle moves toward the target
     * ({@link #stepCentre}), both over zone-fermeture-secondes; at the last one, every bed goes.
     */
    private void closeZone(int step) {
        zoneStep = step + 1;
        WorldBorder border = instance.world().getWorldBorder();
        double side = border.getSize();
        double next = Math.min(side, royale.zoneSizes[step]);
        double[] to = stepCentre(zoneX, zoneZ, side, next, targetX, targetZ);
        moveFromX = zoneX;
        moveFromZ = zoneZ;
        moveByX = to[0] - zoneX;
        moveByZ = to[1] - zoneZ;
        moveFrom = seconds;
        moveSeconds = Math.max(1, royale.zoneClosing);
        border.setSize(next, royale.zoneClosing);
        boolean last = step == royale.zoneSteps.length - 1;
        String toward = toward();
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "THE ZONE CLOSES! " + ChatColor.GRAY + "To " + (int) next + " blocks"
                + (toward == null ? "" : " toward " + ChatColor.WHITE + toward + ChatColor.GRAY) + " in " + royale.zoneClosing
                + " seconds: out of it, you lose health.", Sound.ENDERDRAGON_GROWL);
        title(ChatColor.RED + "" + ChatColor.BOLD + "THE ZONE CLOSES",
                ChatColor.WHITE + (toward == null ? "Stay inside!" : "Toward " + toward));
        if (last) {
            for (Team team : teams) {
                if (team.bed) {
                    destroyBed(team);
                } else {
                    bedsGone.add(team);
                }
            }
            for (Gamer gamer : gamers.values()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null && host.gameOf(gamer.id) == this) {
                    takeBeds(player);
                }
            }
            broadcast(ChatColor.RED + "The beds are gone: no more lives!", null);
        }
        sidebars();
    }

    /** The region the zone goes toward, on the map of the Battle Royale; null elsewhere. */
    private String toward() {
        return sky ? BattleRoyaleMap.region(targetX, targetZ).title : null;
    }

    /**
     * Each second: the middle of the zone moves on; each player who comes into a region is told its
     * name; the players out of the zone lose health, more at each step (a lethal loss is a death, by
     * the host).
     */
    @Override
    void everySecond() {
        moveZone();
        double side = instance.world().getWorldBorder().getSize();
        int damage = zoneDamage(royale.zoneDamage, zoneStep);
        for (Gamer gamer : gamers.values()) {
            if (phase != Phase.PLAYING) {
                return;
            }
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || gamer.respawning
                    || player.getGameMode() != GameMode.SURVIVAL) {
                outside.remove(gamer.id);
                continue;
            }
            tellRegion(player);
            Location at = player.getLocation();
            if (!outside(at.getX(), at.getZ(), zoneX, zoneZ, side)) {
                outside.remove(gamer.id);
                continue;
            }
            if (outside.add(gamer.id)) {
                player.sendMessage(ChatColor.RED + "You are out of the zone: get back in!");
            }
            player.damage(damage);
        }
    }

    /** The middle of the zone this second, while it moves: the border follows. */
    private void moveZone() {
        if (moveSeconds <= 0) {
            return;
        }
        int elapsed = seconds - moveFrom;
        zoneX = moved(moveFromX, moveByX, elapsed, moveSeconds);
        zoneZ = moved(moveFromZ, moveByZ, elapsed, moveSeconds);
        instance.world().getWorldBorder().setCenter(zoneX, zoneZ);
        if (elapsed >= moveSeconds) {
            moveSeconds = 0;
        }
    }

    /** A move from this place by this much over total seconds, after elapsed seconds: at the same pace, never past its end. */
    static double moved(double from, double by, int elapsed, int total) {
        if (total <= 0 || elapsed >= total) {
            return from + by;
        }
        return from + by * Math.max(0, elapsed) / total;
    }

    /** On the map of the Battle Royale, a player who comes into a region (not gliding) sees its name, not twice in a row. */
    private void tellRegion(Player player) {
        UUID id = player.getUniqueId();
        if (!sky || gliding.containsKey(id)) {
            return;
        }
        Location at = player.getLocation();
        BattleRoyaleMap.Region region = BattleRoyaleMap.region(at.getX(), at.getZ());
        if (region == regionOf.put(id, region)) {
            return;
        }
        Integer told = regionToldAt.get(id);
        if (told == null || seconds - told >= REGION_TOLD_SECONDS) {
            regionToldAt.put(id, seconds);
            player.sendTitle("", ChatColor.GOLD + region.title);
        }
    }

    /** The health lost each second out of the zone: the damage of the settings, times the step (one before it closes). */
    static int zoneDamage(int damage, int step) {
        return damage * Math.max(1, step);
    }

    /** True if this place (x, z) is out of the square zone of this side around (centreX, centreZ). */
    static boolean outside(double x, double z, double centreX, double centreZ, double side) {
        return FireballRoyaleGame.outside(x, z, centreX, centreZ, side);
    }

    /** The kills of each team still in the game. */
    private Map<Team, Integer> killsOfTeamsIn() {
        Map<Team, Integer> kills = new LinkedHashMap<>();
        for (Team team : teams) {
            if (alive(team) > 0) {
                kills.put(team, kills(team));
            }
        }
        return kills;
    }

    private int kills(Team team) {
        int kills = 0;
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            kills += gamer.kills + gamer.finalKills;
        }
        return kills;
    }

    private int alive(Team team) {
        int alive = 0;
        for (UUID member : team.members) {
            if (!gamers.get(member).eliminated) {
                alive++;
            }
        }
        return alive;
    }

    /** The world border back as it was, and what the game remembered: the copy of the map serves another game. */
    @Override
    void cleanUp() {
        super.cleanUp();
        cancel(waiting);
        waiting = null;
        cancel(glide);
        glide = null;
        loot.clear();
        gliding.clear();
        airborne.clear();
        respawnAt.clear();
        bedsGone.clear();
        outside.clear();
        platform.clear();
        regionOf.clear();
        regionToldAt.clear();
        moveSeconds = 0;
        zoneStep = 0;
        dropAt = -1;
        instance.world().getWorldBorder().reset();
    }

    // --- The sidebar ----------------------------------------------------------------------------------

    /** The next step of the game at this second: the zone closing, a supply drop, the end. */
    static String next(BedwarsSettings.BattleRoyaleRules rules, int second) {
        int zone = firstAfter(rules.zoneSteps, second);
        int drop = firstAfter(rules.supplyDrops, second);
        if (zone >= 0 && zone < rules.duration && (drop < 0 || zone <= drop)) {
            return ChatColor.WHITE + "Zone closes in " + ChatColor.GREEN + clock(zone - second);
        }
        if (drop >= 0 && drop < rules.duration) {
            return ChatColor.WHITE + "Supply drop in " + ChatColor.GREEN + clock(drop - second);
        }
        return ChatColor.WHITE + "Ends in " + ChatColor.GREEN + clock(Math.max(0, rules.duration - second));
    }

    /** The first of these times (sorted) after this second, or -1. */
    static int firstAfter(int[] times, int second) {
        for (int time : times) {
            if (time > second) {
                return time;
            }
        }
        return -1;
    }

    /** While it waits: the teams in and the start; then the next step, the teams, and with four teams or fewer the zone. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        if (phase == Phase.WAITING) {
            lines.add(ChatColor.WHITE + "Players: " + ChatColor.GREEN + present().size() + ChatColor.GRAY + "/" + royale.maxPlayers);
            lines.add(waitLeft >= 0 ? ChatColor.WHITE + "Starts in " + ChatColor.GREEN + clock(waitLeft + 1)
                    : ChatColor.WHITE + "Waiting for players...");
            lines.add("");
            lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + mapName(instance.map().world()));
            return lines;
        }
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..." : next(royale, seconds));
        boolean room = teams.size() <= 4;
        if (room) {
            lines.add("");
        }
        for (Team team : teams) {
            int alive = alive(team);
            String state = team.bed ? ChatColor.GREEN + CHECK : alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS;
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + state
                    + ChatColor.GRAY + " " + kills(team) + " kills" + (team == viewer.team ? " YOU" : ""));
        }
        if (room) {
            lines.add(" ");
            lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + (viewer.kills + viewer.finalKills));
            if (dropAt >= 0 && seconds - dropAt < DROP_SHOWN_SECONDS) {
                lines.add(ChatColor.WHITE + "Drop: " + ChatColor.GOLD + dropX + ", " + dropZ);
            } else {
                String toward = zoneStep > 0 ? toward() : null;
                lines.add(ChatColor.WHITE + "Zone: " + (zoneStep > 0 ? ChatColor.RED : ChatColor.GREEN)
                        + (int) Math.ceil(instance.world().getWorldBorder().getSize())
                        + (toward == null ? " blocks" : ChatColor.GRAY + " > " + ChatColor.YELLOW + toward));
            }
            Player player = Bukkit.getPlayer(viewer.id);
            if (sky && player != null) {
                Location at = player.getLocation();
                lines.add(ChatColor.WHITE + "Region: " + ChatColor.GREEN + BattleRoyaleMap.region(at.getX(), at.getZ()).title);
            }
        }
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + modeName + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + (sky ? "the Rago Atlas" : instance.map().world()) + ChatColor.YELLOW + ": you are in the "
                + gamer.team.color.coloured() + ChatColor.YELLOW + " team.");
        player.sendMessage(ChatColor.YELLOW + "No shop: loot chests stand in the buildings and on the islets (tier 1), in "
                + "the best places of each region (2), on the spire, the temple and the shrines in the sky (3), and supply "
                + "drops fall in the zone. An armour found is worn at once.");
        if (sky) {
            player.sendMessage(ChatColor.AQUA + "The map breaks: mine it with your pickaxe and shears for blocks. Ender "
                    + "pearls and Wind Boosts (right click: a gust throws you where you look) take you from region to region.");
        }
        player.sendMessage(ChatColor.GRAY + "Put your team's bed anywhere: the next of your team to die comes back on it, once. "
                + "The zone closes from " + clock(royale.zoneSteps.length > 0 ? royale.zoneSteps[0] : royale.duration)
                + " and moves toward a region; at its last step the beds go. The last team standing wins.");
    }
}
