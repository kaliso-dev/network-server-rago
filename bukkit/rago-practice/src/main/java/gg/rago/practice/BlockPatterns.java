package gg.rago.practice;

/**
 * The techniques of Block Pattern Practice (the owner's ask of 27/11): the 34 of his video Block
 * Method (#1 to #34), in its order, simplest first; the four "Pattern" of the end of the video, played
 * alone, are not here (they wait for the owner). Each is the blocks to place while RagoBot runs at
 * the player, and the way it comes; some stand on a bridge over the void or before a bed defense.
 * Read from the video, to set with the owner in game. Bukkit-free.
 *
 * <p>The places are in the frame of the player: they stand on (0, 0, 0), the block of their feet,
 * x to their right, y up, z forward, towards RagoBot. The floor is y -1.
 */
final class BlockPatterns {

    private BlockPatterns() {
    }

    /** One technique: one level of the training. Immutable. */
    static final class Technique {
        /** The id of its level and of its board of records ("t1"). */
        final String id;
        /** Its name in the game ("#1 Block in front"). */
        final String name;
        /** What to do, in one sentence. */
        final String help;
        /** The blocks to place, x, y, z each, in an order a player can place them. */
        final int[][] blocks;
        /** Boxes of blocks there before the start, x1, y1, z1, x2, y2, z2 each (a tunnel): never broken. */
        final int[][] decor;
        /** The points RagoBot runs through, x, z each, from its start (the first); then at the player. */
        final double[][] path;
        /** Ticks it waits at its start before it runs: the time to place the blocks. */
        final int wait;
        /** True if it breaks the blocks of the player in its way (shears on wool). */
        final boolean breaks;
        /** The side it walks round a wall it can neither jump nor break: 1 the player's right, -1 their left. */
        final int side;
        /** Boxes of the floor gone for the round, x1, z1, x2, z2 each: the void under a bridge. */
        final int[][] voids;
        /** The player's light blue wool there at the start, x, y, z each: a bridge over the void, theirs to break. */
        final int[][] bridge;
        /** Blocks of the bridge to take away, x, y, z each: the technique is built once they are gone. */
        final int[][] cuts;

        Technique(String id, String name, String help, int[][] blocks, int[][] decor, double[][] path, int wait,
                boolean breaks, int side) {
            this(id, name, help, blocks, decor, path, wait, breaks, side, NONE, NONE, NONE);
        }

        Technique(String id, String name, String help, int[][] blocks, int[][] decor, double[][] path, int wait,
                boolean breaks, int side, int[][] voids, int[][] bridge, int[][] cuts) {
            this.id = id;
            this.name = name;
            this.help = help;
            this.blocks = blocks;
            this.decor = decor;
            this.path = path;
            this.wait = wait;
            this.breaks = breaks;
            this.side = side;
            this.voids = voids;
            this.bridge = bridge;
            this.cuts = cuts;
        }
    }

    private static final int[][] NONE = new int[0][];
    /** RagoBot's way for most: straight at the player from 12 blocks out. */
    private static final double[][] AHEAD = {{0, 12}};
    /**
     * A bed defense as in the video (purple there, light gray here, no bed): a layer of three by
     * four, and over its middle the two blocks of the bed.
     */
    private static final int[][] DEFENSE = {{-1, 0, 5, 1, 0, 8}, {0, 1, 6, 0, 1, 7}};
    /** The void between the player's island (z 1 and less) and RagoBot's (z 10 and more). */
    private static final int[][] GAP = {{-6, 2, 6, 9}};
    /** The bridge of light blue wool over it, one block wide, in front of the player. */
    private static final int[][] BRIDGE = bridge(0, 0);
    /** The same, three wide. */
    private static final int[][] WIDE_BRIDGE = bridge(-1, 1);

    /** The blocks of a bridge over {@link #GAP}, from x1 to x2, in the floor (y -1). */
    private static int[][] bridge(int x1, int x2) {
        int[][] blocks = new int[(x2 - x1 + 1) * 8][];
        int i = 0;
        for (int z = 2; z <= 9; z++) {
            for (int x = x1; x <= x2; x++) {
                blocks[i++] = new int[] {x, -1, z};
            }
        }
        return blocks;
    }

    /** The 34 techniques, #1 to #34 of the video, in its order. */
    static final Technique[] TECHNIQUES = {
        new Technique("t1", "#1 Block in front",
                "place a block in front of you: RagoBot has to jump it. Hit it first.",
                new int[][] {{0, 0, 2}}, NONE, new double[][] {{0, 12}}, 20, false, 1),
        new Technique("t2", "#2 Pillar",
                "a pillar of two blocks in its way: it cannot jump it and goes round. Hit it as it comes out.",
                new int[][] {{0, 0, 2}, {0, 1, 2}}, NONE, new double[][] {{0, 12}}, 25, false, 1),
        new Technique("t3", "#3 Hook",
                "a pillar with an arm at head height: under the arm its eyes are blocked, its legs are not. Hit it there.",
                new int[][] {{0, 0, 2}, {0, 1, 2}, {-1, 1, 2}}, NONE, new double[][] {{-1, 12}}, 30, false, -1),
        new Technique("t4", "#4 T",
                "a pillar with an arm on each side: wherever it comes, hit it under an arm.",
                new int[][] {{0, 0, 2}, {0, 1, 2}, {-1, 1, 2}, {1, 1, 2}}, NONE, new double[][] {{1, 12}}, 35, false, 1),
        new Technique("t5", "#5 Arch",
                "an arch in front of you: RagoBot has to come through it and cannot jump in it. Hit it in the arch.",
                new int[][] {{-1, 0, 2}, {-1, 1, 2}, {-1, 2, 2}, {0, 2, 2}, {1, 2, 2}, {1, 1, 2}, {1, 0, 2}}, NONE,
                new double[][] {{0, 12}}, 50, false, 1),
        new Technique("t6", "#6 Roof",
                "a block in front, then a roof over the place it jumps from: it can neither jump nor come. Hit it.",
                new int[][] {{0, 0, 2}, {1, 0, 3}, {1, 1, 3}, {1, 2, 3}, {0, 2, 3}}, NONE, new double[][] {{0, 12}}, 45,
                false, -1),
        new Technique("t7", "#7 Door",
                "a wall with a door: RagoBot runs into the wall and has to find the door. Wait for it there.",
                new int[][] {{-2, 0, 2}, {-2, 1, 2}, {-1, 0, 2}, {-1, 1, 2}, {-1, 2, 2}, {0, 2, 2}, {1, 2, 2}, {1, 1, 2},
                    {1, 0, 2}}, NONE, new double[][] {{-2, 12}, {-2, 4}}, 60, false, 1),
        new Technique("t8", "#8 Far hook",
                "a hook three blocks out: RagoBot runs into the pillar, then into the arm. Hit it while it goes round.",
                new int[][] {{0, 0, 3}, {0, 1, 3}, {1, 1, 3}}, NONE, new double[][] {{0, 12}}, 30, false, 1),
        new Technique("t9", "#9 Window",
                "a wall of three by three with a window at head height: hit RagoBot through it before it hits you.",
                new int[][] {{-1, 0, 2}, {-1, 1, 2}, {-1, 2, 2}, {0, 0, 2}, {0, 2, 2}, {1, 0, 2}, {1, 1, 2}, {1, 2, 2}},
                NONE, new double[][] {{0, 12}}, 60, false, 1),
        new Technique("t10", "#10 Tunnel",
                "in a tunnel: close it with two blocks. RagoBot breaks through: hit it first in the hole.",
                new int[][] {{0, 0, 3}, {0, 1, 3}}, new int[][] {{-1, 0, -1, -1, 1, 13}, {1, 0, -1, 1, 1, 13},
                    {-1, 2, -1, 1, 2, 13}}, new double[][] {{0, 12}}, 25, true, 1),
        new Technique("t11", "#11 Hook and step",
                "a hook, and a block on the floor where it goes round: RagoBot has to jump it. Hit it in the air.",
                new int[][] {{0, 0, 2}, {0, 1, 2}, {-1, 1, 2}, {-2, 0, 2}}, NONE, new double[][] {{-1, 12}}, 30, false,
                -1),
        new Technique("t12", "#12 Overhang",
                "a bar of two on the floor beside an arm at head height: RagoBot jumps onto the bar. Hit it up there.",
                new int[][] {{0, 0, 2}, {0, 0, 3}, {1, 0, 3}, {1, 1, 3}, {1, 1, 2}}, NONE, AHEAD, 35, false, -1),
        new Technique("t13", "#13 Zigzag",
                "a pillar with a step over its left: RagoBot can only jump the block on the right. Hit it in the air.",
                new int[][] {{0, 0, 2}, {0, 1, 2}, {-1, 1, 2}, {-1, 2, 2}, {1, 0, 2}}, NONE, AHEAD, 35, false, 1),
        new Technique("t14", "#14 Short arch",
                "an arch with a short left leg: the door in its middle is the only way. Hit RagoBot in the door.",
                new int[][] {{1, 0, 3}, {1, 1, 3}, {1, 2, 3}, {0, 2, 3}, {-1, 2, 3}, {-1, 1, 3}}, NONE, AHEAD, 45, false,
                1),
        new Technique("t15", "#15 Bridge block",
                "on a bridge over the void: one block where it meets your island. RagoBot has to jump it: hit it off.",
                new int[][] {{0, 0, 2}}, NONE, AHEAD, 15, false, 1, GAP, BRIDGE, NONE),
        new Technique("t16", "#16 Bridge rail",
                "a wall of four on the right of the bridge, where it meets your island: hit RagoBot off on the left.",
                new int[][] {{1, 0, 1}, {1, 1, 1}, {1, 0, 2}, {1, 1, 2}}, NONE, AHEAD, 30, false, -1, GAP, BRIDGE, NONE),
        new Technique("t17", "#17 Bridge pillar",
                "a pillar of two in the middle of a bridge three wide: RagoBot goes round it. Hit it as it comes by.",
                new int[][] {{0, 0, 5}, {0, 1, 5}}, NONE, AHEAD, 25, false, 1, GAP, WIDE_BRIDGE, NONE),
        new Technique("t18", "#18 Bed roof",
                "a roof over your bed defense and a block before it: RagoBot cannot climb it and goes round. Hit it.",
                new int[][] {{0, 2, 6}, {0, 2, 7}, {0, 2, 5}, {0, 2, 8}, {-1, 2, 5}, {-1, 2, 6}, {-1, 2, 7}, {-1, 2, 8},
                    {1, 2, 5}, {1, 2, 6}, {1, 2, 7}, {1, 2, 8}, {0, 0, 4}}, DEFENSE, AHEAD, 80, false, 1),
        new Technique("t19", "#19 Bed arch",
                "an arch over your bed defense: RagoBot climbs the defense and the arch. Hit it while it climbs.",
                new int[][] {{2, 0, 6}, {2, 1, 6}, {2, 2, 6}, {1, 2, 6}, {0, 2, 6}, {-1, 2, 6}, {-1, 1, 6}}, DEFENSE,
                AHEAD, 50, false, 1),
        new Technique("t20", "#20 Bed hook",
                "a hook before your bed defense and a block under its arm: RagoBot comes down and goes round. Hit it.",
                new int[][] {{0, 0, 3}, {0, 1, 3}, {1, 1, 3}, {1, 0, 2}}, DEFENSE, AHEAD, 30, false, 1),
        new Technique("t21", "#21 Bridge wall",
                "a wall of two across the bridge: RagoBot can neither jump nor go round, it breaks it. Hit it first.",
                new int[][] {{0, 0, 4}, {0, 1, 4}}, NONE, AHEAD, 25, true, 1, GAP, BRIDGE, NONE),
        new Technique("t22", "#22 Wall door",
                "a wall of five with a door in its middle, a block before it: RagoBot comes through the door. Hit it.",
                new int[][] {{-2, 0, 3}, {-2, 1, 3}, {-1, 0, 3}, {-1, 1, 3}, {1, 0, 3}, {1, 1, 3}, {2, 0, 3}, {2, 1, 3},
                    {-2, 2, 3}, {-1, 2, 3}, {0, 2, 3}, {1, 2, 3}, {2, 2, 3}, {0, 0, 6}}, NONE, AHEAD, 85, false, 1),
        new Technique("t23", "#23 Hanging bar",
                "a bar at head height between two pillars: RagoBot cannot pass under it and goes round. Hit it there.",
                new int[][] {{-2, 0, 3}, {-2, 1, 3}, {-2, 2, 3}, {-3, 2, 3}, {-1, 1, 3}, {0, 1, 3}, {1, 1, 3}, {1, 2, 3},
                    {1, 0, 2}}, NONE, AHEAD, 55, false, 1),
        new Technique("t24", "#24 Tunnel door",
                "a door, and a tunnel from it to you: RagoBot comes in through the door. Hit it first in the tunnel.",
                new int[][] {{-1, 0, 4}, {-1, 1, 4}, {1, 0, 4}, {1, 1, 4}, {-1, 2, 4}, {0, 2, 4}, {1, 2, 4}, {-1, 0, 3},
                    {-1, 1, 3}, {1, 0, 3}, {1, 1, 3}, {-1, 0, 2}, {-1, 1, 2}, {1, 0, 2}, {1, 1, 2}, {0, 2, 3}, {0, 2, 2},
                    {0, 2, 1}}, NONE, AHEAD, 100, false, 1),
        new Technique("t25", "#25 T and roof",
                "a T, then a block with a roof over it: RagoBot goes round the T and cannot jump the block. Hit it.",
                new int[][] {{0, 0, 5}, {0, 1, 5}, {-1, 1, 5}, {1, 1, 5}, {0, 0, 2}, {1, 0, 2}, {1, 1, 2}, {1, 2, 2},
                    {0, 2, 2}, {-1, 2, 2}}, NONE, AHEAD, 60, false, 1),
        new Technique("t26", "#26 Hanging wall",
                "a wall hanging from a pillar, open under its left end: RagoBot jumps the block and comes under. Hit it.",
                new int[][] {{1, 0, 3}, {1, 1, 3}, {1, 2, 3}, {0, 2, 3}, {-1, 2, 3}, {-2, 2, 3}, {0, 1, 3}, {-1, 1, 3},
                    {0, 0, 6}}, NONE, AHEAD, 50, false, -1),
        new Technique("t27", "#27 Pocket",
                "a pocket with a roof and a hole at head height: RagoBot runs into it and is stuck. Hit it through.",
                new int[][] {{-1, 0, 3}, {-1, 1, 3}, {1, 0, 3}, {1, 1, 3}, {0, 0, 2}, {-1, 2, 3}, {0, 2, 3}, {1, 2, 3},
                    {0, 2, 2}}, NONE, AHEAD, 50, false, 1),
        new Technique("t28", "#28 Bridge door",
                "a door over you where the bridge ends, a block on the bridge: RagoBot jumps it. Hit it in the door.",
                new int[][] {{1, 0, 1}, {1, 1, 1}, {1, 2, 1}, {0, 2, 1}, {-1, 2, 1}, {-1, 1, 1}, {-1, 0, 1},
                    {0, 0, 4}}, NONE, AHEAD, 55, false, 1, GAP, BRIDGE, NONE),
        new Technique("t29", "#29 Bridge cut",
                "no block: break two blocks of the bridge with your shears (red dust). RagoBot falls in the hole.",
                NONE, NONE, AHEAD, 30, false, 1, GAP, BRIDGE, new int[][] {{0, -1, 4}, {0, -1, 5}}),
        new Technique("t30", "#30 Bed overhang",
                "a roof over your bed, out towards you: RagoBot cannot climb on the bed and walks under it. Hit it.",
                new int[][] {{0, 2, 6}, {0, 3, 6}, {0, 3, 7}, {0, 3, 5}, {0, 3, 4}, {0, 3, 3}, {1, 3, 5}, {1, 3, 4},
                    {1, 3, 3}, {-1, 3, 5}, {-1, 3, 4}, {-1, 3, 3}}, DEFENSE, AHEAD, 75, false, 1),
        new Technique("t31", "#31 T and step",
                "a T, and a block on the floor before it on the left: RagoBot goes round and jumps it. Hit it in the air.",
                new int[][] {{-1, 0, 2}, {0, 0, 4}, {0, 1, 4}, {-1, 1, 4}, {1, 1, 4}}, NONE, AHEAD, 35, false, -1),
        new Technique("t32", "#32 Face booth",
                "a booth open at the back, a hole at head height: RagoBot walks in and is stuck. Hit its face.",
                new int[][] {{-1, 0, 4}, {-1, 1, 4}, {-1, 2, 4}, {1, 0, 4}, {1, 1, 4}, {0, 2, 4}, {0, 2, 3}, {0, 0, 3},
                    {1, 0, 2}}, NONE, AHEAD, 55, false, 1),
        new Technique("t33", "#33 Wall hole",
                "a wall with a hole at the floor, a block before it: RagoBot jumps the block and goes round. Hit it.",
                new int[][] {{-1, 0, 3}, {-1, 1, 3}, {0, 1, 3}, {1, 0, 3}, {1, 1, 3}, {-1, 2, 3}, {0, 2, 3}, {1, 2, 3},
                    {0, 0, 6}}, NONE, AHEAD, 50, false, 1),
        new Technique("t34", "#34 Slot",
                "a block on the floor, then two pillars with a block between: RagoBot climbs into the slot. Hit it.",
                new int[][] {{0, 0, 2}, {-1, 0, 4}, {-1, 1, 4}, {1, 0, 4}, {1, 1, 4}, {0, 0, 4}, {0, 0, 5}}, NONE, AHEAD,
                40, false, 1),
    };

    /** The technique of this id, or null. */
    static Technique of(String id) {
        for (Technique technique : TECHNIQUES) {
            if (technique.id.equals(id)) {
                return technique;
            }
        }
        return null;
    }

    /** True if (x, y, z) is in one of these boxes. */
    static boolean inBoxes(int[][] boxes, int x, int y, int z) {
        for (int[] box : boxes) {
            if (x >= Math.min(box[0], box[3]) && x <= Math.max(box[0], box[3]) && y >= Math.min(box[1], box[4])
                    && y <= Math.max(box[1], box[4]) && z >= Math.min(box[2], box[5]) && z <= Math.max(box[2], box[5])) {
                return true;
            }
        }
        return false;
    }

    /** True if the floor under (x, z) is gone for the technique (the void under its bridge). */
    static boolean overVoid(Technique technique, int x, int z) {
        for (int[] box : technique.voids) {
            if (x >= Math.min(box[0], box[2]) && x <= Math.max(box[0], box[2]) && z >= Math.min(box[1], box[3])
                    && z <= Math.max(box[1], box[3])) {
                return true;
            }
        }
        return false;
    }

    /** True if (x, y, z) is one of these places. */
    static boolean contains(int[][] places, int x, int y, int z) {
        for (int[] p : places) {
            if (p[0] == x && p[1] == y && p[2] == z) {
                return true;
            }
        }
        return false;
    }

    /**
     * True if each block of the technique can be placed in its order: on the floor (y 0, where it is
     * not void) or against a block placed before it, its decor or its bridge (not where it is cut).
     */
    static boolean placeable(Technique technique) {
        for (int i = 0; i < technique.blocks.length; i++) {
            int[] b = technique.blocks[i];
            if (b[1] < 0 || inBoxes(technique.decor, b[0], b[1], b[2]) || contains(technique.bridge, b[0], b[1], b[2])) {
                return false;
            }
            boolean held = b[1] == 0 && !overVoid(technique, b[0], b[2]);
            for (int j = 0; j < i && !held; j++) {
                int[] o = technique.blocks[j];
                held = Math.abs(o[0] - b[0]) + Math.abs(o[1] - b[1]) + Math.abs(o[2] - b[2]) == 1;
            }
            for (int[] side : SIDES) {
                int x = b[0] + side[0];
                int y = b[1] + side[1];
                int z = b[2] + side[2];
                held |= inBoxes(technique.decor, x, y, z)
                        || contains(technique.bridge, x, y, z) && !contains(technique.cuts, x, y, z);
            }
            if (!held) {
                return false;
            }
        }
        return true;
    }

    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
}
