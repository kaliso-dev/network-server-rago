package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The timed bridge on a real map (Abel, 4/12): from the spawn of a base, up to the build limit of
 * the map and over its middle, as fast as possible, as in a real game. On the owner's Bed Fight
 * map (« met une base bedfight comme spawn avec la bonne height limit [...] le joueur doit build
 * jusqu'au top et centre de la map le plus rapide comme si il était en vrai game ») and on his
 * Archway of the RBW queue (« le joueur est sur archway et la meme chose il doit build au top 2
 * block par 2 block le plus rapide avec la bonne height limit »: the stairs one block up every two,
 * as his own stairway of the Bed Break Simulator). Each player plays alone on a copy of the map of
 * his own (« Le timed birdhe ca ne doit pas etre partager les lobby »), copied into the zones of
 * the mode from the start of the server. No block goes above the build limit of the map, the one
 * of its bedwars.yml. The time runs from the first block to the first step on a block at the top
 * (the build limit or one under it) over the middle of the map.
 */
final class MapBridgeTraining extends Training {

    /** One board of records a mode: up to the top of the middle. */
    static final Variant TOP = new Variant("top", "To the top of the middle", true, "");
    static final Variant[] VARIANTS = {TOP};
    /** Ticks from the finish back to the spawn. */
    static final long AFTER_FINISH = 30L;
    /**
     * The zones of the players are this far apart: more than the view distance (10 chunks) plus a
     * whole map (Archway is 167 blocks wide), so that no one sees another copy or player.
     */
    static final int SPACING = 400;

    /** What is wrong with a map of the mode (its start, its build limit), or null; the rest as any map of a list. */
    static String check(Map<?, ?> entry) {
        Object departs = entry.get("departs");
        int[] start = departs instanceof List && !((List<?>) departs).isEmpty()
                ? RagoPractice.numbers(((List<?>) departs).get(0), 4) : null;
        if (start == null) {
            return "departs: the spawn of the player, x, y, z, yaw";
        }
        int[] centre = RagoPractice.numbers(entry.get("centre"), 3);
        if (centre == null || RagoPractice.numbers(entry.get("zone"), 6) == null) {
            return "centre and zone: as any map of a list";
        }
        Object limit = entry.get("hauteur-max");
        if (!(limit instanceof Number) || ((Number) limit).intValue() <= start[1]) {
            return "hauteur-max: the build limit of the map (its bedwars.yml), above the spawn";
        }
        return null;
    }

    /** The course on a map of the mode, checked by {@link #check}: its heights and its box from the centre. */
    static Course courseOf(Map<?, ?> entry, int radius, int below, long limitMs) {
        int[] centre = RagoPractice.numbers(entry.get("centre"), 3);
        int[] zone = RagoPractice.numbers(entry.get("zone"), 6);
        int[] start = RagoPractice.numbers(((List<?>) entry.get("departs")).get(0), 4);
        int limit = ((Number) entry.get("hauteur-max")).intValue() - centre[1];
        int[] box = {Math.min(zone[0], zone[3]) - centre[0], Math.max(zone[0], zone[3]) - centre[0],
            Math.min(zone[2], zone[5]) - centre[2], Math.max(zone[2], zone[5]) - centre[2]};
        return new Course(String.valueOf(entry.get("monde")), limit, start[1] - centre[1] - below, radius, centre[1], box,
                limitMs);
    }

    /**
     * A course on one map, its heights from the centre of the copy (the middle of the map, at the
     * floor of the bases).
     */
    static final class Course {
        final String map;
        /** The y (from the centre) of the highest block a player may place: the build limit. */
        final int limit;
        /** Under this y (from the centre) the player has fallen. */
        final int fall;
        /** How far from the middle, on x and on z, the finish goes. */
        final int radius;
        /** The y of the centre on the map, to show the heights of the map. */
        final int originY;
        /** The box of the copy, from the centre: the blocks go in it only. */
        final int minX;
        final int maxX;
        final int minZ;
        final int maxZ;
        /** The ms an attempt may take. */
        final long limitMs;

        Course(String map, int limit, int fall, int radius, int originY, int[] box, long limitMs) {
            this.map = map;
            this.limit = limit;
            this.fall = fall;
            this.radius = radius;
            this.originY = originY;
            this.minX = box[0];
            this.maxX = box[1];
            this.minZ = box[2];
            this.maxZ = box[3];
            this.limitMs = limitMs;
        }

        /** True if a block may go at (x, y, z) from the centre: in the box, not above the build limit. */
        boolean canPlace(int x, int y, int z) {
            return y <= limit && x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }

        /** True if the block (x, y, z) from the centre is at the top over the middle: the finish. */
        boolean finish(int x, int y, int z) {
            return y >= limit - 1 && y <= limit && Math.abs(x) <= radius && Math.abs(z) <= radius;
        }
    }

    /** The courses of the mode, by the name of their map. */
    private final Map<String, Course> courses;
    private long started;
    /** The time of the attempt, once at the top. */
    private long finishedIn;
    private int blocks;
    private boolean done;

    MapBridgeTraining(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Map<String, Course> courses) {
        super(host, mode, arena, teams, VARIANTS);
        this.courses = courses;
    }

    /** The course of the map of this zone; null without one (the mode then has no zone to play in). */
    private Course course() {
        MapZones.ZoneMap map = arena.map();
        return map == null ? null : courses.get(map.name);
    }

    @Override
    String describe() {
        Course course = course();
        String limit = course == null ? "" : " (y " + (course.limit + course.originY) + ")";
        return "from your base, build up to the build limit" + limit + " and over the middle of the map, as fast as"
                + " you can, as in a real game. The time runs from your first block.";
    }

    /** The zone holds the map already: nothing to build. */
    @Override
    void build() {
    }

    @Override
    Location spawnOf(UUID player) {
        Location start = arena.mapStart(0);
        return start != null ? start : arena.at(0.5, 1, 0.5, 0f);
    }

    @Override
    double fallY() {
        Course course = course();
        return arena.floorY() + (course == null ? -8 : course.fall);
    }

    /** Red wool, the wool of the red base, as in a game. */
    @Override
    ItemStack[] kit() {
        return new ItemStack[] {stack(Material.WOOL, 14)};
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    void roundReset() {
        started = 0;
        finishedIn = 0;
        blocks = 0;
        done = false;
    }

    /** In the box of the map, never above its build limit, as in a game. */
    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        Course course = course();
        if (done || course == null) {
            return false;
        }
        int y = block.getY() - arena.floorY();
        if (y > course.limit) {
            player.sendMessage(ChatColor.RED + "Build limit: no block above y " + (course.limit + course.originY) + ".");
            return false;
        }
        return course.canPlace(block.getX() - arena.centreX(), y, block.getZ() - arena.centreZ());
    }

    /** The first block starts the time. */
    @Override
    void placed(Player player, Block block) {
        if (started == 0) {
            started = now();
        }
        blocks++;
    }

    @Override
    void tick() {
        Player player = player();
        Course course = course();
        if (player == null || course == null || done) {
            return;
        }
        if (tickCount % 10 == 0) {
            showFinish(player, course);
        }
        if (started == 0) {
            return;
        }
        long elapsed = now() - started;
        if (onGround(player) && atTop(player, course)) {
            finished(player, elapsed);
            return;
        }
        if (elapsed > course.limitMs) {
            failed("More than " + course.limitMs / 1000 + " s: start again.");
            return;
        }
        refresh();
    }

    /** Sparks at the corners of the finish, at the top over the middle, for this player alone. */
    private void showFinish(Player player, Course course) {
        int r = course.radius;
        for (int[] corner : new int[][] {{-r, -r}, {-r, r + 1}, {r + 1, -r}, {r + 1, r + 1}}) {
            Location at = arena.at(corner[0], course.limit + 1, corner[1], 0f);
            player.playEffect(at, Effect.HAPPY_VILLAGER, 0);
        }
    }

    /** True if the player stands on a block at the top over the middle. */
    private boolean atTop(Player player, Course course) {
        Block under = player.getLocation().subtract(0, 0.1, 0).getBlock();
        return under.getType() != Material.AIR && course.finish(under.getX() - arena.centreX(), under.getY() - arena.floorY(),
                under.getZ() - arena.centreZ());
    }

    private void finished(Player player, long elapsed) {
        done = true;
        finishedIn = elapsed;
        player.sendMessage(ChatColor.YELLOW + "To the top of the middle in " + ChatColor.AQUA + time(elapsed) + " s"
                + ChatColor.YELLOW + ": " + ChatColor.AQUA + blocks + ChatColor.YELLOW + (blocks == 1 ? " block, " : " blocks, ")
                + ChatColor.AQUA + BridgeTraining.perSecond(blocks, elapsed) + ChatColor.YELLOW + " a second.");
        title(player, ChatColor.GREEN + "" + ChatColor.BOLD + "FINISH!", ChatColor.GRAY + time(elapsed) + " s");
        sound(player, Sound.FIREWORK_LAUNCH, 1f);
        score(elapsed);
        again(AFTER_FINISH);
    }

    @Override
    void trainingLines(List<String> lines) {
        long elapsed = done ? finishedIn : started == 0 ? 0 : now() - started;
        Course course = course();
        Player player = player();
        lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + (course == null ? "-" : course.map));
        lines.add(ChatColor.WHITE + "Time: " + ChatColor.GREEN + time(elapsed) + " s");
        lines.add(ChatColor.WHITE + "Blocks: " + ChatColor.GREEN + blocks);
        if (course != null && player != null) {
            int height = player.getLocation().getBlockY() - 1 - arena.floorY() + course.originY;
            lines.add(ChatColor.WHITE + "Height: " + ChatColor.GREEN + height + ChatColor.GRAY + "/"
                    + (course.limit + course.originY));
        }
    }
}
