package gg.rago.practice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;

/**
 * The courses of Ghost Ranked (Abel's list of new modes, item 5), made by the plugin: two lanes side
 * by side in the zone of a race, the racer's and the ghost's, the same course in both, each the
 * mirror of the other across the middle of the zone, with eleven blocks of void between them. A
 * course runs along +x from a start island to a finish island, over floating islands (the
 * checkpoints) with void to bridge between them: straight, diagonal, uphill, and clutch planks, a
 * narrow plank under an arch where a red block knocks the racer off sideways, outward, as a hit
 * would. Fallen, the racer is back on the last island reached; the clock runs on.
 *
 * <p>The metrics are those of the bridge practice maps everyone knows (gaps of 5 to 14 blocks, a
 * rise of 3 at most over a gap, diagonals of 3 to 5 across, a clutch on a single block line) but
 * the courses are our own: four themes, each with its own palette and its own order of legs.
 *
 * <p>Everything is in the coordinates of a lane: x along the course, y above the floor of the zone,
 * z across, z growing toward the other lane (inward). The racer's lane is lane 0, at z = -{@link #LANE}
 * from the centre of the zone; the ghost's is lane 1, its mirror at +{@link #LANE}. Immutable.
 */
final class GhostCourse {

    /** How far each lane's axis is from the middle of the zone. */
    static final int LANE = 10;
    /** The course's blocks are within these z of the lane (inward, outward): the lanes stay apart. */
    static final int INSIDE = 3;
    static final int OUTSIDE = -7;
    /** The racer places blocks within these z of their lane: never toward the ghost's lane past this. */
    static final int BUILD_IN = 4;
    static final int BUILD_OUT = -13;
    /** Blocks are placed up to this much above the highest island, and down to this much under the lowest. */
    static final int BUILD_ABOVE = 6;
    static final int BUILD_BELOW = 10;
    /** Fallen this far under the lower of the last island reached and the next one: back on the last one. */
    static final int FALL_BELOW = 8;
    /** The blocks between the centres of two zones of the mode, along x: 50 blocks of void at least between two courses. */
    static final int SPACING = 200;
    /** The longest a course may be along x, its decorations included. */
    static final int MAX_LENGTH = 150;

    /** A block of a course. */
    static final class Piece {
        final int x;
        final int y;
        final int z;
        final Material type;
        final int data;

        Piece(int x, int y, int z, Material type, int data) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            this.data = data;
        }
    }

    /** A block type with its data. */
    static final class Look {
        final Material type;
        final int data;

        Look(Material type, int data) {
            this.type = type;
            this.data = data;
        }
    }

    /** The blocks of a theme. */
    static final class Palette {
        final Look top;
        final Look top2;
        final Look border;
        final Look under;
        final Look deep;
        final Look accent;
        final Look light;
        final Look plank;
        final Look post;

        Palette(Look top, Look top2, Look border, Look under, Look deep, Look accent, Look light, Look plank, Look post) {
            this.top = top;
            this.top2 = top2;
            this.border = border;
            this.under = under;
            this.deep = deep;
            this.accent = accent;
            this.light = light;
            this.plank = plank;
            this.post = post;
        }
    }

    /** An island: the start (the first), a checkpoint, or the finish (the last). */
    static final class Island {
        final int index;
        final int minX;
        final int maxX;
        final int minZ;
        final int maxZ;
        /** The y of its top blocks: the racer stands on top + 1. */
        final int top;

        Island(int index, int minX, int maxX, int minZ, int maxZ, int top) {
            this.index = index;
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.top = top;
        }

        /** True if one standing here (feet) is on this island: over its blocks, at most 3 blocks above them. */
        boolean holds(double x, double y, double z) {
            return x >= minX && x < maxX + 1 && z >= minZ && z < maxZ + 1 && y >= top + 0.5 && y <= top + 4;
        }

        int centreZ() {
            return (minZ + maxZ) / 2;
        }

        /** Where one starts again on it: on its back part, its middle, looking along the course. */
        double[] spawn() {
            return new double[] {minX + 1.5, top + 1, centreZ() + 0.5, -90};
        }

        Island moved(int dx) {
            return new Island(index, minX + dx, maxX + dx, minZ, maxZ, top);
        }
    }

    /**
     * A clutch gate: crossing its x, at any height and anywhere across the lane (no way around it,
     * over or under), the racer is knocked outward, as by a hit; they clutch, or fall.
     */
    static final class Gate {
        final int x;
        /** The y of the plank's top. */
        final int y;
        /** The z of the plank. */
        final int z;

        Gate(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        /** True if this step, from x0 to x1 (feet), crosses the gate. */
        boolean crossed(double x0, double x1) {
            return x0 < x + 0.5 && x1 >= x + 0.5;
        }

        /**
         * True for a block in the clutch zone of the gate: on its outer side, from a block before it
         * to {@value #CLUTCH_AFTER} after it. A block there only goes once the gate has knocked the
         * racer: no platform laid beforehand to land on, no wall to stop the knock.
         */
        boolean inClutchZone(int bx, int by, int bz) {
            return bx >= x - 1 && bx <= x + CLUTCH_AFTER && bz < z && bz >= z - CLUTCH_WIDE && by >= y - CLUTCH_BELOW
                    && by <= y + CLUTCH_ABOVE;
        }

        static final int CLUTCH_AFTER = 4;
        static final int CLUTCH_WIDE = 4;
        static final int CLUTCH_BELOW = 4;
        static final int CLUTCH_ABOVE = 3;
    }

    /** A point of the route a ghost of the server follows (feet), and whether it bridges to get there. */
    static final class Step {
        final double x;
        final double y;
        final double z;
        /** True if the way from the step before is over the void: blocks are placed along it. */
        final boolean bridged;

        Step(double x, double y, double z, boolean bridged) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.bridged = bridged;
        }
    }

    final String id;
    final String name;
    final List<Piece> pieces;
    /** The start, the checkpoints, the finish, in their order along the course. */
    final List<Island> islands;
    final List<Gate> gates;
    final List<Step> route;
    /** A number of the shape of the course: a run on another shape of it is no ghost for it. */
    final int version;
    final int minX;
    final int maxX;
    final int lowTop;
    final int highTop;

    private GhostCourse(String id, String name, List<Piece> pieces, List<Island> islands, List<Gate> gates, List<Step> route) {
        this.id = id;
        this.name = name;
        this.pieces = Collections.unmodifiableList(pieces);
        this.islands = Collections.unmodifiableList(islands);
        this.gates = Collections.unmodifiableList(gates);
        this.route = Collections.unmodifiableList(route);
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (Island island : islands) {
            low = Math.min(low, island.top);
            high = Math.max(high, island.top);
        }
        int hash = id.hashCode();
        for (Piece piece : pieces) {
            min = Math.min(min, piece.x);
            max = Math.max(max, piece.x);
            hash = 31 * hash + ((piece.x * 73 + piece.y) * 131 + piece.z) * 257 + piece.type.ordinal() * 16 + piece.data;
        }
        for (Island island : islands) {
            hash = 31 * hash + island.minX * 7 + island.maxX * 11 + island.minZ * 13 + island.maxZ * 17 + island.top * 19;
        }
        for (Gate gate : gates) {
            hash = 31 * hash + gate.x * 23 + gate.y * 29 + gate.z;
        }
        this.lowTop = low;
        this.highTop = high;
        this.minX = min;
        this.maxX = max;
        this.version = hash;
    }

    Island start() {
        return islands.get(0);
    }

    Island finish() {
        return islands.get(islands.size() - 1);
    }

    /** True if feet here are on the finish island. */
    boolean finished(double x, double y, double z) {
        return finish().holds(x, y, z);
    }

    /** The island one standing here is on, or -1. */
    int islandAt(double x, double y, double z) {
        for (Island island : islands) {
            if (island.holds(x, y, z)) {
                return island.index;
            }
        }
        return -1;
    }

    /** Under this y the racer who last reached this island has fallen: under it and under the next one. */
    double fallY(int island) {
        int at = Math.max(0, Math.min(islands.size() - 1, island));
        int next = Math.min(islands.size() - 1, at + 1);
        return Math.min(islands.get(at).top, islands.get(next).top) - FALL_BELOW;
    }

    /** True if the racer may place a block here (lane coordinates): in their lane, near the course. */
    boolean mayBuild(int x, int y, int z) {
        return x >= minX - 2 && x <= maxX + 2 && z >= BUILD_OUT && z <= BUILD_IN && y >= lowTop - BUILD_BELOW
                && y <= highTop + BUILD_ABOVE;
    }

    /**
     * The fastest a run of this course can be, in ticks: its route at {@value #FASTEST_BLOCKS_A_SECOND}
     * blocks a second, more than a sprint jump (about 7) over every block, bridges included. A run
     * faster than this is no run (see GhostRun#problem).
     */
    int floorTicks() {
        return (int) Math.floor(length() / FASTEST_BLOCKS_A_SECOND * 20);
    }

    static final double FASTEST_BLOCKS_A_SECOND = 9.0;

    /** The gate whose clutch zone holds this block (lane coordinates), or null. */
    Gate clutchZoneOf(int x, int y, int z) {
        for (Gate gate : gates) {
            if (gate.inClutchZone(x, y, z)) {
                return gate;
            }
        }
        return null;
    }

    /** The island of this index's spawn, {x, y, z, yaw} in lane coordinates. */
    double[] spawnOf(int island) {
        return islands.get(Math.max(0, Math.min(islands.size() - 1, island))).spawn();
    }

    /** The length of the route, in blocks. */
    double length() {
        double length = 0;
        for (int i = 1; i < route.size(); i++) {
            Step a = route.get(i - 1);
            Step b = route.get(i);
            length += Math.sqrt((b.x - a.x) * (b.x - a.x) + (b.y - a.y) * (b.y - a.y) + (b.z - a.z) * (b.z - a.z));
        }
        return length;
    }

    /** How far along the course a point is, 0 at the start, for the gap to the ghost: its x. */
    static double progress(double x) {
        return x;
    }

    // --- The lanes ------------------------------------------------------------------------------

    /** The z from the centre of the zone of a block at this z of a lane (0: the racer's, 1: the ghost's). */
    static int blockZ(int lane, int z) {
        return lane == 0 ? -LANE + z : LANE - 1 - z;
    }

    /** The z from the centre of the zone of a point at this z of a lane. */
    static double pointZ(int lane, double z) {
        return lane == 0 ? -LANE + z : LANE - z;
    }

    /** The z in the racer's lane of a point at this z from the centre of the zone. */
    static double laneZ(double dz) {
        return dz + LANE;
    }

    /** The yaw in a lane of a look recorded in the racer's lane: the ghost's lane is its mirror. */
    static float yaw(int lane, float yaw) {
        return lane == 0 ? yaw : 180f - yaw;
    }

    /** The data of a block in a lane: the stairs facing south face north in the mirror, and back. */
    static int data(int lane, Material type, int data) {
        if (lane == 0 || !isStairs(type)) {
            return data;
        }
        int facing = data & 3;
        return (data & ~3) | (facing == 2 ? 3 : facing == 3 ? 2 : facing);
    }

    private static boolean isStairs(Material type) {
        return type.name().endsWith("_STAIRS");
    }

    // --- The four courses -----------------------------------------------------------------------

    private static Look look(Material type, int data) {
        return new Look(type, data);
    }

    /** Cherry blossom over white stone: the straights and a climb, the warm-up. */
    static final Palette SAKURA = new Palette(look(Material.QUARTZ_BLOCK, 0), look(Material.STAINED_CLAY, Shapes.WHITE),
            look(Material.STAINED_CLAY, 6), look(Material.WOOD, 2), look(Material.LOG, 2), look(Material.STAINED_CLAY, 6),
            look(Material.GLOWSTONE, 0), look(Material.WOOD, 2), look(Material.BIRCH_FENCE, 0));
    /** Snow and ice that never melts nor slips (the ice is only under the islands): the diagonals. */
    static final Palette FROST = new Palette(look(Material.SNOW_BLOCK, 0), look(Material.QUARTZ_BLOCK, 0),
            look(Material.STAINED_CLAY, Shapes.LIGHT_BLUE), look(Material.PACKED_ICE, 0), look(Material.STAINED_CLAY, Shapes.CYAN),
            look(Material.PRISMARINE, 2), look(Material.SEA_LANTERN, 0), look(Material.STAINED_CLAY, Shapes.LIGHT_BLUE),
            look(Material.IRON_FENCE, 0));
    /** Red sandstone and nether brick: the climbs and two clutches. */
    static final Palette EMBER = new Palette(look(Material.RED_SANDSTONE, 2), look(Material.STAINED_CLAY, Shapes.ORANGE),
            look(Material.NETHER_BRICK, 0), look(Material.STAINED_CLAY, Shapes.RED), look(Material.NETHERRACK, 0),
            look(Material.NETHER_BRICK, 0), look(Material.GLOWSTONE, 0), look(Material.RED_SANDSTONE, 2),
            look(Material.NETHER_FENCE, 0));
    /** Stone bricks, moss and green clay: the long straight, then a bit of everything. */
    static final Palette JADE = new Palette(look(Material.SMOOTH_BRICK, 0), look(Material.STONE, 6),
            look(Material.STAINED_CLAY, Shapes.GREEN), look(Material.SMOOTH_BRICK, 1), look(Material.MOSSY_COBBLESTONE, 0),
            look(Material.QUARTZ_BLOCK, 2), look(Material.SEA_LANTERN, 0), look(Material.SMOOTH_BRICK, 0),
            look(Material.COBBLE_WALL, 1));

    /** The courses, in the order of the zones: zone n plays course n modulo their number. */
    static final List<GhostCourse> ALL;

    static {
        List<GhostCourse> all = new ArrayList<>();
        all.add(new Builder("sakura", "Sakura Isles", SAKURA, 0)
                .gap(8, 0, 0)
                .island(5).gap(10, 0, 0)
                .island(5).gap(6, 3, 0)
                .island(5).plank(9)
                .gap(5, 0, 0).island(5).gap(12, 0, 0)
                .finish().build());
        all.add(new Builder("frost", "Frostline", FROST, -2)
                .gap(7, 0, 3)
                .island(5).gap(7, 0, -5)
                .island(5).plank(9)
                .gap(6, 0, 4).island(5).gap(9, 0, 0)
                .island(5).gap(8, 2, -3)
                .finish().build());
        all.add(new Builder("ember", "Ember Ridge", EMBER, -2)
                .gap(6, 2, 0)
                .island(5).gap(7, 3, 0)
                .island(5).plank(9)
                .gap(6, 0, 2).island(5).gap(8, 2, -3)
                .island(5).plank(9)
                .gap(6, 1, 1)
                .finish().build());
        all.add(new Builder("jade", "Jade Temple", JADE, 0)
                .gap(14, 0, 0)
                .island(5).gap(7, 2, -3)
                .island(5).plank(9)
                .gap(6, 0, 4).island(5).gap(10, 3, 0)
                .island(5).gap(7, 0, -1)
                .finish().build());
        ALL = Collections.unmodifiableList(all);
    }

    /** The course of this id, or null. */
    static GhostCourse of(String id) {
        for (GhostCourse course : ALL) {
            if (course.id.equals(id)) {
                return course;
            }
        }
        return null;
    }

    /** The course of a zone of the mode. */
    static GhostCourse ofSlot(int slot) {
        return ALL.get(Math.floorMod(slot, ALL.size()));
    }

    /**
     * Lays a course out: a start island, then islands, gaps and planks, then the finish island; the
     * whole course centred on x = 0 at the end. The cursor is at the last block one walks on: its x,
     * its y (the top of the blocks), its z (the axis of the way).
     */
    private static final class Builder {
        private final String id;
        private final String name;
        private final Palette palette;
        private final Map<Long, Piece> pieces = new LinkedHashMap<>();
        private final List<Island> islands = new ArrayList<>();
        private final List<Gate> gates = new ArrayList<>();
        private final List<Step> route = new ArrayList<>();
        private int x;
        private int y;
        private int z;
        /** True right after a gap: the next part is reached over the void. */
        private boolean overVoid;

        Builder(String id, String name, Palette palette, int startZ) {
            this.id = id;
            this.name = name;
            this.palette = palette;
            this.z = startZ;
            this.x = -1;
            start();
        }

        private void put(int px, int py, int pz, Look look) {
            put(px, py, pz, look.type, look.data);
        }

        private void put(int px, int py, int pz, Material type, int data) {
            pieces.put(key(px, py, pz), new Piece(px, py, pz, type, data));
        }

        private static long key(int px, int py, int pz) {
            return ((long) (px + 4096) << 32) | ((long) (py + 2048) << 16) | (pz + 32768);
        }

        /**
         * A floating island, length blocks along x, from the cursor: a rim, a floor of two blocks in
         * a checker, its centre a light flush with the floor, and under it layers that shrink.
         */
        private Island platform(int length, int half, Look floor, Look floor2, Look rim) {
            int x0 = x + 1;
            int x1 = x0 + length - 1;
            for (int px = x0; px <= x1; px++) {
                for (int pz = z - half; pz <= z + half; pz++) {
                    boolean edge = px == x0 || px == x1 || pz == z - half || pz == z + half;
                    put(px, y, pz, edge ? rim : (px + pz) % 2 == 0 ? floor : floor2);
                }
            }
            for (int depth = 1; depth <= 4; depth++) {
                int ax = x0 + depth;
                int bx = x1 - depth;
                int az = z - half + depth;
                int bz = z + half - depth;
                if (ax > bx || az > bz) {
                    // the tip under the island: a light hanging from it
                    put((x0 + x1) / 2, y - depth, z, palette.light);
                    break;
                }
                for (int px = ax; px <= bx; px++) {
                    for (int pz = az; pz <= bz; pz++) {
                        put(px, y - depth, pz, depth == 1 ? palette.under : palette.deep);
                    }
                }
            }
            Island island = new Island(islands.size(), x0, x1, z - half, z + half, y);
            islands.add(island);
            if (overVoid) {
                route.add(new Step(x0 + 0.5, y + 1, z + 0.5, true));
            }
            route.add(new Step(x1 + 0.5, y + 1, z + 0.5, false));
            overVoid = false;
            x = x1;
            return island;
        }

        /** A lamp on a ledge out of the island's outer side, in its middle: out of the way of the bridges. */
        private void lamp(Island island) {
            int px = (island.minX + island.maxX) / 2;
            int pz = island.minZ - 1;
            put(px, y, pz, palette.border);
            put(px, y + 1, pz, palette.post);
            put(px, y + 2, pz, palette.post);
            put(px, y + 3, pz, palette.light);
        }

        /** The start: 7 by 7, a line of white and light grey clay at its front, an arch at its back. */
        private void start() {
            Island island = platform(7, 3, palette.top, palette.top2, palette.border);
            route.add(0, new Step(island.minX + 1.5, y + 1, z + 0.5, false));
            for (int pz = island.minZ; pz <= island.maxZ; pz++) {
                put(island.maxX, y, pz, Material.STAINED_CLAY, (pz & 1) == 0 ? Shapes.WHITE : Shapes.LIGHT_GRAY);
            }
            arch(island.minX, island.minZ, island.maxZ, palette.accent, palette.accent);
            lamp(island);
        }

        /** Two pillars and a beam over them, across the course at this x. */
        private void arch(int px, int fromZ, int toZ, Look pillar, Look beam) {
            for (int dy = 1; dy <= 4; dy++) {
                put(px, y + dy, fromZ, pillar);
                put(px, y + dy, toZ, pillar);
            }
            for (int pz = fromZ; pz <= toZ; pz++) {
                put(px, y + 5, pz, beam);
            }
            put(px, y + 5, (fromZ + toZ) / 2, palette.light);
        }

        Builder island(int length) {
            lamp(platform(length, 2, palette.top, palette.top2, palette.border));
            return this;
        }

        /** Void to bridge: the next part starts length blocks further, rise higher, side across. */
        Builder gap(int length, int rise, int side) {
            x += length;
            y += rise;
            z += side;
            overVoid = true;
            return this;
        }

        /**
         * A clutch plank: a line of single blocks from the island, an arch over it, and two blocks
         * after the arch a red block: crossing it, the racer is knocked off sideways, outward.
         */
        Builder plank(int length) {
            int x0 = x + 1;
            for (int px = x0; px < x0 + length; px++) {
                put(px, y, z, palette.plank);
            }
            int archX = x0 + 2;
            int gateX = archX + 2;
            for (int dy = 1; dy <= 3; dy++) {
                put(archX, y + dy, z - 2, palette.accent);
                put(archX, y + dy, z + 2, palette.accent);
            }
            for (int pz = z - 2; pz <= z + 2; pz++) {
                put(archX, y + 4, pz, Material.STAINED_CLAY, Shapes.RED);
            }
            put(archX, y + 4, z, palette.light);
            put(gateX, y, z, Material.STAINED_CLAY, Shapes.RED);
            gates.add(new Gate(gateX, y, z));
            x = x0 + length - 1;
            route.add(new Step(x + 0.5, y + 1, z + 0.5, false));
            return this;
        }

        /** The finish: 7 by 7 of lime and green clay, a line of gold at its entry, an arch of gold at its end. */
        Builder finish() {
            Island island = platform(7, 3, look(Material.STAINED_CLAY, Shapes.LIME), look(Material.STAINED_CLAY, Shapes.LIME),
                    look(Material.STAINED_CLAY, Shapes.GREEN));
            for (int pz = island.minZ; pz <= island.maxZ; pz++) {
                put(island.minX, y, pz, Material.GOLD_BLOCK, 0);
            }
            arch(island.maxX, island.minZ, island.maxZ, palette.accent, look(Material.GOLD_BLOCK, 0));
            lamp(island);
            // the ghost of the server stops on the gold line, inside the finish
            route.set(route.size() - 1, new Step(island.minX + 1.5, y + 1, island.centreZ() + 0.5, false));
            return this;
        }

        GhostCourse build() {
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            for (Piece piece : pieces.values()) {
                min = Math.min(min, piece.x);
                max = Math.max(max, piece.x);
            }
            int shift = -(min + max) / 2;
            List<Piece> moved = new ArrayList<>();
            for (Piece piece : pieces.values()) {
                moved.add(new Piece(piece.x + shift, piece.y, piece.z, piece.type, piece.data));
            }
            List<Island> movedIslands = new ArrayList<>();
            for (Island island : islands) {
                movedIslands.add(island.moved(shift));
            }
            List<Gate> movedGates = new ArrayList<>();
            for (Gate gate : gates) {
                movedGates.add(new Gate(gate.x + shift, gate.y, gate.z));
            }
            List<Step> movedRoute = new ArrayList<>();
            for (Step step : route) {
                movedRoute.add(new Step(step.x + shift, step.y, step.z, step.bridged));
            }
            return new GhostCourse(id, name, moved, movedIslands, movedGates, movedRoute);
        }
    }
}
