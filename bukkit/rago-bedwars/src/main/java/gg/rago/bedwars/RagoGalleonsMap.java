package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The second map of Chained ({@link ChainedGame}), made by the plugin the first time a mode plays it:
 * Rago Galleons, two galleons moored bow to bow over the void, the same for each team turned half a
 * turn round the middle block (x, z to -x, -z). A map of the redo of the maps (Abel, 21/12: « Améliore
 * toutes les maps, crée des maps de fou en t'inspirant de Minemen et Hypixel »).
 * <p>Every measure the game and its players use is that of Rago Moorings ({@link ChainedMap}), so that
 * Chained plays the same on both maps: the deck where the dock was (its outline, the spawns, the bed
 * in its defense, the raised quarterdeck at the back with its stairs), the gap of void between the
 * bows with nothing on the way, the gun deck under each bow (two catwalks four blocks down, a ladder up
 * from each), two floating rafts in the middle of the void a block under the floor, the rowboat four
 * blocks under the middle, the build limit seven blocks over the deck. The points are those of
 * {@link ChainedMap#layout}.
 * <p>What changes is the look: a deck of birch boards edged with dark oak, the hull under it in dark
 * oak with spruce ribs and a stripe of the team's wool at the waterline, cannon ports in the bow, a
 * keel; behind the bed a main mast with its sail (the team's colours across it and a flag on top) and
 * two smaller masts at the back corners; cannons on the deck for cover. Nothing that falls or pops off;
 * nothing over the build limit but the masts, behind the beds.
 */
final class RagoGalleonsMap {

    static final String WORLD = "RagoGalleons";
    /** The main mast of red's ship, at the middle of its back edge, and its top. */
    static final int[] MAIN_MAST = {-ChainedMap.BACK, 0};
    static final int MAIN_TOP = ChainedMap.Y + 17;
    /** The two smaller masts of red's ship, at its back corners (where Rago Moorings has its lighthouse and crane), and their top. */
    static final int[] CORNER_MAST = {-32, 9};
    static final int CORNER_TOP = ChainedMap.Y + 11;
    /** How deep the hull goes under the deck, the keel counted. */
    static final int HULL_DEPTH = 7;

    private static final int SPRUCE = 1;
    private static final int BIRCH = 2;
    private static final int DARK_OAK = 5;
    private static final int WHITE = 0;
    /** A log upright, lying along x, lying along z (1.8: 0, 4, 8). */
    private static final int UPRIGHT = 0;
    private static final int ALONG_X = 4;
    private static final int ALONG_Z = 8;
    /** Stairs going up towards the west (1.8: 0 east, 1 west, 2 south, 3 north). */
    private static final int STAIRS_WEST = 1;

    private RagoGalleonsMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        for (int side = 0; side < ChainedMap.TEAMS.length; side++) {
            Half half = new Half(plan, side);
            deck(half);
            hull(half);
            gunDeck(half);
            quarterdeck(half);
            masts(half);
            cannons(half);
            defense(half);
            raft(half);
        }
        rowboat(plan);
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
            this.colour = ChainedMap.TEAMS[side].woolData();
        }

        void set(int x, int y, int z, Material material, int data) {
            int[] at = RagoBlazeMap.turn(x, z, turns);
            plan.set(at[0], y, at[1], material, ChainedMap.turned(material, data, turns));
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

    /**
     * The deck, on the outline of the dock of Rago Moorings: dark oak on the edges, birch boards
     * inside with a spruce board every five; the team's clay under the defense and round it, the
     * team's wool under the spawn, glowstone set in the boards; a post at each corner of the bow.
     */
    private static void deck(Half half) {
        int floor = ChainedMap.FLOOR;
        for (int x = -ChainedMap.BACK; x <= -ChainedMap.FRONT; x++) {
            for (int z = -ChainedMap.HALF; z <= ChainedMap.HALF; z++) {
                if (!ChainedMap.onDock(x, z)) {
                    continue;
                }
                boolean edge = ChainedMap.edge(x, z);
                half.set(x, floor, z, Material.WOOD, edge ? DARK_OAK : Math.floorMod(z, 5) == 0 ? SPRUCE : BIRCH);
            }
        }
        int bed = ChainedMap.BED;
        half.fill(-bed - 3, floor, -3, -bed + 4, floor, 3, Material.STAINED_CLAY, half.colour);
        int sx = ChainedMap.SPAWN_X;
        int sz = ChainedMap.SPAWN_Z;
        half.fill(-sx - 1, floor, -sz - 1, -sx + 1, floor, -sz + 1, Material.WOOL, half.colour);
        for (int[] light : new int[][] {{-17, 0}, {-29, 0}, {-23, -9}, {-23, 9}}) {
            half.set(light[0], floor, light[1], Material.GLOWSTONE, 0);
        }
        for (int z : new int[] {-ChainedMap.HALF + 2, ChainedMap.HALF - 2}) {
            half.set(-ChainedMap.FRONT - 1, ChainedMap.Y, z, Material.FENCE, 0);
        }
    }

    /**
     * The hull under the deck, in the steps of the rock of Rago Moorings ({@link ChainedMap#underDock}):
     * the bow straight down, a wall the gun deck stands against; on the outside spruce boards with
     * glowstone portholes under the deck, a stripe of the team's wool at the waterline, then dark oak
     * with ribs of spruce, coal for the cannon ports of the bow; a keel of spruce under the middle.
     */
    private static void hull(Half half) {
        for (int below = 1; below < HULL_DEPTH; below++) {
            int y = ChainedMap.FLOOR - below;
            for (int x = -ChainedMap.BACK; x <= -ChainedMap.FRONT; x++) {
                for (int z = -ChainedMap.HALF; z <= ChainedMap.HALF; z++) {
                    if (!ChainedMap.underDock(x, z, below)) {
                        continue;
                    }
                    boolean outside = !ChainedMap.underDock(x + 1, z, below) || !ChainedMap.underDock(x - 1, z, below)
                            || !ChainedMap.underDock(x, z + 1, below) || !ChainedMap.underDock(x, z - 1, below)
                            || !ChainedMap.underDock(x, z, below + 1);
                    boolean bow = x == -ChainedMap.FRONT;
                    if (!outside) {
                        half.set(x, y, z, Material.WOOD, DARK_OAK);
                    } else if (below == 1) {
                        boolean porthole = !bow && Math.floorMod(x + z, 6) == 0;
                        half.set(x, y, z, porthole ? Material.GLOWSTONE : Material.WOOD, porthole ? 0 : SPRUCE);
                    } else if (below == 2) {
                        half.set(x, y, z, Material.WOOL, half.colour);
                    } else if (bow && below == 3 && Math.abs(z) % 7 == 3) {
                        half.set(x, y, z, Material.COAL_BLOCK, 0);
                    } else if (!bow && Math.floorMod(x, 4) == 0) {
                        half.set(x, y, z, Material.LOG, SPRUCE | UPRIGHT);
                    } else {
                        half.set(x, y, z, Material.WOOD, DARK_OAK);
                    }
                }
            }
        }
        for (int x = -ChainedMap.BACK; x <= -ChainedMap.FRONT; x++) {
            if (ChainedMap.underDock(x, 0, ChainedMap.QUAY_DEPTH)) {
                half.set(x, ChainedMap.FLOOR - HULL_DEPTH, 0, Material.LOG, SPRUCE | ALONG_X);
            }
        }
    }

    /** The gun deck under the bow: the two catwalks of spruce against it, a ladder up from each to the deck. */
    private static void gunDeck(Half half) {
        int front = ChainedMap.FRONT;
        for (int sign : new int[] {-1, 1}) {
            half.fill(-front + 1, ChainedMap.CATWALK_Y, sign * ChainedMap.CATWALK_FROM, -front + 2, ChainedMap.CATWALK_Y,
                    sign * ChainedMap.CATWALK_TO, Material.WOOD, SPRUCE);
            half.fill(-front + 1, ChainedMap.CATWALK_Y + 1, sign * ChainedMap.LADDER_Z, -front + 1, ChainedMap.FLOOR,
                    sign * ChainedMap.LADDER_Z, Material.LADDER, 5);
        }
    }

    /** The quarterdeck at the back, a block high, stairs up to it in its middle, a rail along the stern. */
    private static void quarterdeck(Half half) {
        int back = ChainedMap.BACK;
        int y = ChainedMap.Y;
        for (int x = -back; x < -back + ChainedMap.RAISED; x++) {
            for (int z = -ChainedMap.HALF; z <= ChainedMap.HALF; z++) {
                if (ChainedMap.onDock(x, z)) {
                    half.set(x, y, z, Material.WOOD, ChainedMap.edge(x, z) ? DARK_OAK : SPRUCE);
                }
            }
        }
        for (int z = -6; z <= 6; z++) {
            half.set(-back + ChainedMap.RAISED, y, z, Material.SPRUCE_WOOD_STAIRS, STAIRS_WEST);
        }
        for (int z = -ChainedMap.HALF; z <= ChainedMap.HALF; z++) {
            if (ChainedMap.onDock(-back, z) && z != MAIN_MAST[1]) {
                half.set(-back, y + 1, z, Material.FENCE, 0);
            }
        }
    }

    /**
     * The masts, behind the bed: the main mast on the stern, two yards, a sail of white wool with the
     * team's colours across it, a flag of the team on top; a smaller mast at each back corner, its sail
     * between two yards.
     */
    private static void masts(Half half) {
        int y = ChainedMap.Y;
        int mx = MAIN_MAST[0];
        int mz = MAIN_MAST[1];
        half.fill(mx, y + 1, mz, mx, MAIN_TOP, mz, Material.LOG, SPRUCE | UPRIGHT);
        for (int z = -6; z <= 6; z++) {
            if (z != mz) {
                half.set(mx, y + 7, z, Material.LOG, SPRUCE | ALONG_Z);
                half.set(mx, y + 14, z, Material.LOG, SPRUCE | ALONG_Z);
            }
        }
        for (int sy = y + 8; sy <= y + 13; sy++) {
            boolean colours = sy == y + 10 || sy == y + 11;
            half.fill(mx + 1, sy, -5, mx + 1, sy, 5, Material.WOOL, colours ? half.colour : WHITE);
        }
        half.fill(mx, MAIN_TOP - 1, mz + 1, mx, MAIN_TOP, mz + 2, Material.WOOL, half.colour);
        for (int sign : new int[] {-1, 1}) {
            int cx = CORNER_MAST[0];
            int cz = sign * CORNER_MAST[1];
            half.fill(cx, y, cz, cx, CORNER_TOP, cz, Material.LOG, SPRUCE | UPRIGHT);
            for (int z = cz - 2; z <= cz + 2; z++) {
                if (z != cz) {
                    half.set(cx, y + 5, z, Material.LOG, SPRUCE | ALONG_Z);
                    half.set(cx, y + 10, z, Material.LOG, SPRUCE | ALONG_Z);
                }
            }
            for (int sy = y + 6; sy <= y + 9; sy++) {
                half.fill(cx + 1, sy, cz - 2, cx + 1, sy, cz + 2, Material.WOOL, WHITE);
            }
        }
    }

    /** Two cannons on the outer lanes, cover for a tied pair, where Rago Moorings has its crates: a barrel and a stack of balls of coal. */
    private static void cannons(Half half) {
        int y = ChainedMap.Y;
        int sx = ChainedMap.SPAWN_X;
        half.fill(-sx + 1, y, -ChainedMap.HALF + 1, -sx + 2, y, -ChainedMap.HALF + 1, Material.COAL_BLOCK, 0);
        half.set(-sx + 1, y + 1, -ChainedMap.HALF + 1, Material.COAL_BLOCK, 0);
        half.fill(-29, y, ChainedMap.HALF - 2, -29, y, ChainedMap.HALF - 1, Material.COAL_BLOCK, 0);
        half.set(-29, y + 1, ChainedMap.HALF - 2, Material.COAL_BLOCK, 0);
    }

    /**
     * The bed, its head towards the middle of the map, in a defense of Bed Fight: end stone round it
     * (over it too), oak planks round the end stone (over it too); the same as on Rago Moorings.
     */
    private static void defense(Half half) {
        int bed = ChainedMap.BED;
        int y = ChainedMap.Y;
        half.fill(-bed - 2, y, -2, -bed + 3, y + 2, 2, Material.WOOD, 0);
        half.fill(-bed - 1, y, -1, -bed + 2, y + 1, 1, Material.ENDER_STONE, 0);
        half.set(-bed, y, 0, Material.BED_BLOCK, 3);
        half.set(-bed + 1, y, 0, Material.BED_BLOCK, 3 | 8);
    }

    /**
     * A raft of the middle (red's half builds one, blue's the other), where Rago Moorings has its buoys:
     * three by three of spruce boards, a barrel at each corner, a lantern in its middle; under it a cross
     * of dark oak, a rope of iron bars down to its anchor of coal.
     */
    private static void raft(Half half) {
        int z = -ChainedMap.BUOY_Z;
        int y = ChainedMap.BUOY_Y;
        half.fill(-1, y, z - 1, 1, y, z + 1, Material.WOOD, SPRUCE);
        for (int[] corner : new int[][] {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}}) {
            half.set(corner[0], y, z + corner[1], Material.LOG, SPRUCE | UPRIGHT);
        }
        half.set(0, y, z, Material.SEA_LANTERN, 0);
        half.fill(-1, y - 1, z, 1, y - 1, z, Material.WOOD, DARK_OAK);
        half.fill(0, y - 1, z - 1, 0, y - 1, z + 1, Material.WOOD, DARK_OAK);
        half.set(0, y - 2, z, Material.LOG, SPRUCE | UPRIGHT);
        half.fill(0, y - 5, z, 0, y - 3, z, Material.IRON_FENCE, 0);
        half.set(0, y - 6, z, Material.COAL_BLOCK, 0);
    }

    /** The rowboat under the middle, where Rago Moorings has its Mooring: spruce boards, dark oak at the ends, a lantern in its middle. */
    private static void rowboat(CtfMaps.Plan plan) {
        int y = ChainedMap.MOORING_Y;
        plan.fill(-1, y, -1, 1, y, 1, Material.WOOD, SPRUCE);
        for (int[] corner : new int[][] {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}}) {
            plan.set(corner[0], y, corner[1], Material.WOOD, DARK_OAK);
        }
        plan.set(0, y, 0, Material.SEA_LANTERN, 0);
        plan.fill(-1, y - 1, 0, 1, y - 1, 0, Material.WOOD, DARK_OAK);
        plan.fill(0, y - 1, -1, 0, y - 1, 1, Material.WOOD, DARK_OAK);
        plan.set(0, y - 2, 0, Material.LOG, SPRUCE | UPRIGHT);
    }

    /** The points of the map: those of Rago Moorings, whose measures it keeps. */
    static void layout(BedwarsMap map) {
        ChainedMap.layout(map);
    }
}
