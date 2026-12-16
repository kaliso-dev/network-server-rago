package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Chained ({@link ChainedGame}), an original Bed Fight map made by the plugin the first
 * time a mode plays it: Rago Moorings, two harbour docks moored over the void face to face, the same
 * for each team turned half a turn round the middle block (x, z to -x, -z). One map for the 2v2 and
 * the 3v3.
 *
 * <p>The metrics are those of the known Bed Fight maps (islands about twenty blocks deep, spawns about
 * forty blocks apart, the bed in the middle of its island under a defense of end stone and planks, a
 * build limit seven blocks over the floor), the layout is Rago's own, made for two or three players
 * tied by a chain of six blocks:
 * <ul>
 * <li>{@value #GAP} blocks of void between the two fronts, nothing on the way at the height of the
 * floor: each team bridges, two players side by side or one behind the other;</li>
 * <li>each front nineteen blocks wide and each lane round the defense nine: room for two tied players
 * to walk side by side, for one to anchor while the other fights at the edge;</li>
 * <li>under each front a quay wall with two catwalks four blocks down, a ladder up from each: a
 * player knocked off their own front lands there, or their partner lowers them there;</li>
 * <li>two buoys in the middle of the void, one block under the floor, {@value #BUOY_Z} blocks each
 * side of the middle line: a place to anchor halfway, to place blocks against, to land on; under the
 * middle line the Mooring, four blocks under the floor, to land on from a bridge and pillar back;</li>
 * <li>behind each bed a raised quay with a lighthouse in the team's colour at one corner and a crane at
 * the other, crates on the lanes for cover.</li>
 * </ul>
 * Near the beds, from their height up, the map has no block a game frees but the defense itself (the
 * planks and the clay of the floor are under the bed's height). Stone bricks, spruce and dark oak decks,
 * a rock of stone, andesite and cobblestone under each dock, sea lanterns and glowstone: nothing that
 * falls or pops off. Nothing over the build limit but behind the beds. The design is a choice of Claude,
 * to set in game with Abel.
 */
final class ChainedMap {

    static final String WORLD = "RagoMoorings";
    /** The top of the docks: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** Each dock goes from this far from the middle of the map (its front) to {@link #BACK}, on the x axis. */
    static final int FRONT = 15;
    static final int BACK = 34;
    /** Each dock goes this many blocks each side of the middle line (z). */
    static final int HALF = 12;
    /** The corners of the docks are cut this many blocks. */
    static final int CHAMFER = 3;
    /** The spawn of red at x = -SPAWN_X, z = -SPAWN_Z (blue's half a turn away). */
    static final int SPAWN_X = 20;
    static final int SPAWN_Z = 6;
    /** The foot of red's bed at x = -BED on the middle line, its head one block nearer the middle. */
    static final int BED = 24;
    /** The air between the two fronts. */
    static final int GAP = 2 * FRONT - 1;
    /** The raised quay at the back of each dock: this many blocks deep. */
    static final int RAISED = 3;
    /** The quay wall under each front goes down this many blocks under the floor. */
    static final int QUAY_DEPTH = 5;
    /** The catwalks under each front: at this height, two blocks out, from z = CATWALK_FROM to CATWALK_TO each side; a ladder up at LADDER_Z. */
    static final int CATWALK_Y = FLOOR - 4;
    static final int CATWALK_FROM = 5;
    static final int CATWALK_TO = 8;
    static final int LADDER_Z = 6;
    /** The buoys of the middle: their tops one block under the floor, this far each side of the middle line. */
    static final int BUOY_Y = FLOOR - 1;
    static final int BUOY_Z = 7;
    /** The Mooring, under the middle of the map. */
    static final int MOORING_Y = FLOOR - 4;
    /** The lighthouse and the crane of red's dock: (x, z) of the lighthouse's middle and of the crane's mast. */
    static final int[] LIGHTHOUSE = {-32, -9};
    static final int[] MAST = {-32, 9};
    /** Players build up to this height (the owner's Bed Fight: seven blocks over the floor). */
    static final int BUILD_LIMIT = FLOOR + 7;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;
    /** Nothing of the map over the build limit nearer the middle than this (on x): only behind the beds. */
    static final int HIGH_BEHIND = 28;
    /** The teams: red's dock on the side of negative x, blue's half a turn away. */
    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private static final int SPRUCE = 1;
    private static final int DARK_OAK = 5;
    private static final int MOSSY = 1;
    private static final int CRACKED = 2;
    private static final int CHISELLED = 3;
    private static final int ANDESITE = 5;
    private static final int WHITE = 0;
    private static final int STONE_BRICK_SLAB = 5;
    /** A log lying along x (1.8: 4 along x, 8 along z). */
    private static final int ALONG_X = 4;
    private static final int ALONG_Z = 8;
    /** A bed towards the east, its head on the east (1.8: 0 south, 1 west, 2 north, 3 east). */
    private static final int BED_EAST = 3;
    /** A ladder facing east, on the block west of it (1.8: 2 north, 3 south, 4 west, 5 east). */
    private static final int LADDER_EAST = 5;
    /** Stairs going up towards the west (1.8: 0 east, 1 west, 2 south, 3 north; +4 upside down). */
    private static final int STAIRS_WEST = 1;

    private ChainedMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        for (int side = 0; side < TEAMS.length; side++) {
            Half half = new Half(plan, side);
            dock(half);
            rock(half);
            quay(half);
            raisedQuay(half);
            lighthouse(half);
            crane(half);
            crates(half);
            defense(half);
            buoy(half);
        }
        mooring(plan);
        return plan;
    }

    /** A team's half of the map in the frame of red's: (x, z) of red's half turned half a turn for blue. */
    private static final class Half {
        final CtfMaps.Plan plan;
        final int turns;
        /** The wool and clay data of the team. */
        final int colour;

        Half(CtfMaps.Plan plan, int side) {
            this.plan = plan;
            this.turns = 2 * side;
            this.colour = TEAMS[side].woolData();
        }

        void set(int x, int y, int z, Material material, int data) {
            int[] at = RagoBlazeMap.turn(x, z, turns);
            plan.set(at[0], y, at[1], material, turned(material, data, turns));
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material material, int data) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                    for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                        set(x, y, z, material, data);
                    }
                }
            }
        }
    }

    /** The data of a block turned this many quarter turns: a bed, a ladder, stairs and a log turn with it. */
    static int turned(Material material, int data, int turns) {
        if (material == Material.BED_BLOCK) {
            return RagoBlazeMap.bedData(data, turns);
        }
        if (material == Material.LADDER) {
            return RagoBlazeMap.ladderData(data, turns);
        }
        if (material == Material.SMOOTH_STAIRS || material == Material.SPRUCE_WOOD_STAIRS
                || material == Material.COBBLESTONE_STAIRS) {
            return stairsData(data, turns);
        }
        if ((material == Material.LOG || material == Material.HAY_BLOCK) && turns % 2 == 1 && (data & 12) != 12) {
            int axis = data & 12;
            return (data & 3) | (axis == ALONG_X ? ALONG_Z : axis == ALONG_Z ? ALONG_X : 0);
        }
        return data;
    }

    /** The data of stairs turned this many quarter turns: east, south, west, north in the order of a turn; upside down stays. */
    static int stairsData(int data, int turns) {
        int[] order = {0, 2, 1, 3};
        for (int i = 0; i < order.length; i++) {
            if (order[i] == (data & 3)) {
                return (data & 4) | order[(i + turns) % 4];
            }
        }
        return data;
    }

    /** True if (x, z) of red's half is on its dock: between its back and its front, its corners cut. */
    static boolean onDock(int x, int z) {
        if (x < -BACK || x > -FRONT || Math.abs(z) > HALF) {
            return false;
        }
        int fromEnd = Math.min(x + BACK, -FRONT - x);
        return fromEnd + HALF - Math.abs(z) >= CHAMFER;
    }

    /** True if (x, z) of red's half is on the edge of its dock. */
    static boolean edge(int x, int z) {
        return onDock(x, z) && (!onDock(x + 1, z) || !onDock(x - 1, z) || !onDock(x, z + 1) || !onDock(x, z - 1));
    }

    /** A number from (x, y, z) that looks random and is the same for both halves (taken in red's frame). */
    private static int mix(int x, int y, int z, int range) {
        int h = x * 73856093 ^ y * 83492791 ^ z * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return Math.floorMod(h, range);
    }

    /** Stone bricks, some mossy, some cracked. */
    private static int brick(int x, int y, int z) {
        int roll = mix(x, y, z, 9);
        return roll == 0 ? MOSSY : roll == 1 ? CRACKED : 0;
    }

    /**
     * The deck: stone bricks on the edges, spruce boards inside with a dark oak board every five; the
     * team's clay under the defense and round it, the team's wool under the spawn, sea lanterns.
     */
    private static void dock(Half half) {
        for (int x = -BACK; x <= -FRONT; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                if (!onDock(x, z)) {
                    continue;
                }
                if (edge(x, z)) {
                    half.set(x, FLOOR, z, Material.SMOOTH_BRICK, brick(x, FLOOR, z));
                } else {
                    half.set(x, FLOOR, z, Material.WOOD, Math.floorMod(z, 5) == 0 ? DARK_OAK : SPRUCE);
                }
            }
        }
        half.fill(-BED - 3, FLOOR, -3, -BED + 4, FLOOR, 3, Material.STAINED_CLAY, half.colour);
        half.fill(-SPAWN_X - 1, FLOOR, -SPAWN_Z - 1, -SPAWN_X + 1, FLOOR, -SPAWN_Z + 1, Material.WOOL, half.colour);
        for (int[] light : new int[][] {{-17, 0}, {-29, 0}, {-23, -9}, {-23, 9}}) {
            half.set(light[0], FLOOR, light[1], Material.SEA_LANTERN, 0);
        }
        // a bollard at each front corner
        for (int z : new int[] {-HALF + 2, HALF - 2}) {
            half.set(-FRONT - 1, Y, z, Material.COBBLE_WALL, 0);
        }
    }

    /** How far in from the edges of the dock its rock goes, this many blocks under the floor. */
    static int inset(int below) {
        return below <= 3 ? below : 2 * below - 3;
    }

    /**
     * The rock under the dock, narrower at each layer: stone bricks under the deck, then stone,
     * andesite, cobblestone and mossy cobblestone; the front goes straight down {@value #QUAY_DEPTH}
     * blocks, a quay wall of stone bricks; glowstone here and there under the edges.
     */
    private static void rock(Half half) {
        for (int below = 1; below <= 6; below++) {
            int y = FLOOR - below;
            int in = inset(below);
            for (int x = -BACK; x <= -FRONT; x++) {
                for (int z = -HALF; z <= HALF; z++) {
                    if (!underDock(x, z, below)) {
                        continue;
                    }
                    int fromFront = -FRONT - x;
                    if (fromFront == 0) {
                        half.set(x, y, z, Material.SMOOTH_BRICK, brick(x, y, z));
                    } else if (below == 1) {
                        boolean rim = !underDock(x + 1, z, 1) || !underDock(x - 1, z, 1) || !underDock(x, z + 1, 1)
                                || !underDock(x, z - 1, 1);
                        if (rim && Math.floorMod(x + z, 6) == 0) {
                            half.set(x, y, z, Material.GLOWSTONE, 0);
                        } else {
                            half.set(x, y, z, Material.SMOOTH_BRICK, 0);
                        }
                    } else {
                        int roll = mix(x, y, z, 20);
                        if (roll < 8) {
                            half.set(x, y, z, Material.STONE, 0);
                        } else if (roll < 13) {
                            half.set(x, y, z, Material.STONE, ANDESITE);
                        } else if (roll < 17) {
                            half.set(x, y, z, Material.COBBLESTONE, 0);
                        } else {
                            half.set(x, y, z, Material.MOSSY_COBBLESTONE, 0);
                        }
                    }
                }
            }
        }
    }

    /** True if the rock under red's dock has a block at (x, z), this many blocks under the floor. */
    static boolean underDock(int x, int z, int below) {
        if (!onDock(x, z)) {
            return false;
        }
        int in = inset(below);
        int fromBack = x + BACK;
        int fromFront = -FRONT - x;
        return fromBack >= in && HALF - Math.abs(z) >= in && fromFront >= (below <= QUAY_DEPTH ? 0 : in);
    }

    /** The two catwalks under the front, of spruce, against the quay wall; a ladder up from each to the deck. */
    private static void quay(Half half) {
        for (int sign : new int[] {-1, 1}) {
            half.fill(-FRONT + 1, CATWALK_Y, sign * CATWALK_FROM, -FRONT + 2, CATWALK_Y, sign * CATWALK_TO, Material.WOOD, SPRUCE);
            half.fill(-FRONT + 1, CATWALK_Y + 1, sign * LADDER_Z, -FRONT + 1, FLOOR, sign * LADDER_Z, Material.LADDER, LADDER_EAST);
        }
    }

    /** The raised quay at the back, a block high, stairs up to it in its middle, a low wall along the back edge. */
    private static void raisedQuay(Half half) {
        for (int x = -BACK; x < -BACK + RAISED; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                if (onDock(x, z)) {
                    half.set(x, Y, z, Material.SMOOTH_BRICK, edge(x, z) ? brick(x, Y, z) : 0);
                }
            }
        }
        for (int z = -6; z <= 6; z++) {
            half.set(-BACK + RAISED, Y, z, Material.SMOOTH_STAIRS, STAIRS_WEST);
        }
        for (int z = -HALF; z <= HALF; z++) {
            if (onDock(-BACK, z)) {
                half.set(-BACK, Y + 1, z, Material.COBBLE_WALL, mix(-BACK, Y + 1, z, 4) == 0 ? MOSSY : 0);
            }
        }
    }

    /**
     * The lighthouse at a back corner: a tower of three by three in bands of the team's wool and white,
     * a gallery of stone brick slabs, a lantern room of glass panes round sea lanterns, a roof of slabs.
     */
    private static void lighthouse(Half half) {
        int x = LIGHTHOUSE[0];
        int z = LIGHTHOUSE[1];
        half.fill(x - 1, Y, z - 1, x + 1, Y, z + 1, Material.SMOOTH_BRICK, CHISELLED);
        for (int y = Y + 1; y <= Y + 8; y++) {
            boolean team = ((y - Y - 1) / 2) % 2 == 0;
            half.fill(x - 1, y, z - 1, x + 1, y, z + 1, Material.WOOL, team ? half.colour : WHITE);
        }
        half.fill(x - 2, Y + 9, z - 2, x + 2, Y + 9, z + 2, Material.STEP, STONE_BRICK_SLAB);
        half.fill(x - 1, Y + 9, z - 1, x + 1, Y + 9, z + 1, Material.SMOOTH_BRICK, 0);
        half.fill(x - 1, Y + 10, z - 1, x + 1, Y + 11, z + 1, Material.THIN_GLASS, 0);
        half.fill(x, Y + 10, z, x, Y + 11, z, Material.SEA_LANTERN, 0);
        half.fill(x - 1, Y + 12, z - 1, x + 1, Y + 12, z + 1, Material.STEP, STONE_BRICK_SLAB);
    }

    /** The crane at the other back corner: a spruce mast, a jib of fences, a chain of iron bars and a hay crate hanging from it. */
    private static void crane(Half half) {
        int x = MAST[0];
        int z = MAST[1];
        half.fill(x, Y, z, x, Y + 8, z, Material.LOG, SPRUCE);
        half.fill(x + 1, Y + 8, z, x + 4, Y + 8, z, Material.FENCE, 0);
        half.fill(x + 4, Y + 5, z, x + 4, Y + 7, z, Material.IRON_FENCE, 0);
        half.set(x + 4, Y + 4, z, Material.HAY_BLOCK, 0);
    }

    /** Crates on the outer lanes, cover for a tied pair: spruce logs lying down, a hay bale on them. */
    private static void crates(Half half) {
        half.fill(-SPAWN_X + 1, Y, -HALF + 1, -SPAWN_X + 2, Y, -HALF + 1, Material.LOG, SPRUCE | ALONG_X);
        half.set(-SPAWN_X + 1, Y + 1, -HALF + 1, Material.HAY_BLOCK, 0);
        half.fill(-29, Y, HALF - 2, -29, Y, HALF - 1, Material.LOG, SPRUCE | ALONG_Z);
        half.set(-29, Y + 1, HALF - 2, Material.HAY_BLOCK, 0);
    }

    /**
     * The bed, its head towards the middle of the map, in a defense of Bed Fight: end stone round it
     * (over it too), oak planks round the end stone (over it too).
     */
    private static void defense(Half half) {
        half.fill(-BED - 2, Y, -2, -BED + 3, Y + 2, 2, Material.WOOD, 0);
        half.fill(-BED - 1, Y, -1, -BED + 2, Y + 1, 1, Material.ENDER_STONE, 0);
        half.set(-BED, Y, 0, Material.BED_BLOCK, BED_EAST);
        half.set(-BED + 1, Y, 0, Material.BED_BLOCK, BED_EAST | 8);
    }

    /**
     * A buoy of the middle (red's half builds one, blue's the other): three by three of stone bricks, a
     * sea lantern in its middle, a small rock under it, a chain of iron bars down to its weight.
     */
    private static void buoy(Half half) {
        int z = -BUOY_Z;
        half.fill(-1, BUOY_Y, z - 1, 1, BUOY_Y, z + 1, Material.SMOOTH_BRICK, 0);
        for (int[] corner : new int[][] {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}}) {
            half.set(corner[0], BUOY_Y, z + corner[1], Material.SMOOTH_BRICK, CHISELLED);
        }
        half.set(0, BUOY_Y, z, Material.SEA_LANTERN, 0);
        half.fill(-1, BUOY_Y - 1, z, 1, BUOY_Y - 1, z, Material.COBBLESTONE, 0);
        half.fill(0, BUOY_Y - 1, z - 1, 0, BUOY_Y - 1, z + 1, Material.COBBLESTONE, 0);
        half.set(0, BUOY_Y - 2, z, Material.STONE, ANDESITE);
        half.fill(0, BUOY_Y - 5, z, 0, BUOY_Y - 3, z, Material.IRON_FENCE, 0);
        half.set(0, BUOY_Y - 6, z, Material.COAL_BLOCK, 0);
    }

    /** The Mooring under the middle: three by three of mossy stone bricks round a sea lantern, a small rock under it. */
    private static void mooring(CtfMaps.Plan plan) {
        plan.fill(-1, MOORING_Y, -1, 1, MOORING_Y, 1, Material.SMOOTH_BRICK, MOSSY);
        for (int[] corner : new int[][] {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}}) {
            plan.set(corner[0], MOORING_Y, corner[1], Material.SMOOTH_BRICK, CHISELLED);
        }
        plan.set(0, MOORING_Y, 0, Material.SEA_LANTERN, 0);
        plan.fill(-1, MOORING_Y - 1, 0, 1, MOORING_Y - 1, 0, Material.COBBLESTONE, 0);
        plan.fill(0, MOORING_Y - 1, -1, 0, MOORING_Y - 1, 1, Material.COBBLESTONE, 0);
        plan.set(0, MOORING_Y - 2, 0, Material.STONE, ANDESITE);
    }

    /** The middle of the block of red's half (x, z) turned to this side, at this height. */
    private static MapPoint point(int x, int y, int z, int side, float yaw) {
        int[] at = RagoBlazeMap.turn(x, z, 2 * side);
        return new MapPoint(at[0] + 0.5, y, at[1] + 0.5, yaw, 0f);
    }

    /**
     * The points of the map: each spawn beside the front of its dock, facing the other dock; each bed
     * point on the foot of its bed; the generator and shop points on the spawn (no forge, no shop in
     * Bed Fight); no diamond nor emerald.
     */
    static void layout(BedwarsMap map) {
        for (int side = 0; side < TEAMS.length; side++) {
            BedwarsMap.Team team = map.team(TEAMS[side]);
            // red faces the east (towards positive x: yaw -90), blue the west (yaw 90)
            MapPoint spawn = point(-SPAWN_X, Y, -SPAWN_Z, side, side == 0 ? -90f : 90f);
            int[] bed = RagoBlazeMap.turn(-BED, 0, 2 * side);
            team.spawn = spawn;
            team.bed = new MapPoint(bed[0], Y, bed[1], 0f, 0f);
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
