package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Rail Rush (Abel, 12/12: « Rail Rush pas mal : a condition de créé une map unique »;
 * 13/12: « il faut des checkpoint ... agrandi la map ... assure toi que c'est jouable »), the Rago
 * Railway: an original map made by the plugin the first time a mode plays it, for this mode alone.
 * Five islands in a row over the void, west to east: the red base, the West Halt, the Junction in
 * the middle, the East Halt, the blue base; a gap of {@value #GAP} blocks between each two. Each
 * team's track runs straight along its line ({@link #lane}: red's at z -5, blue's at z 5), from its
 * station at the back of its base, across the three islands between (its three checkpoints, their
 * rails already there), to the depot of gold at the front of the other base. The teams lay the
 * rails over the gaps.
 *
 * <p>Everything is built for each team in its own frame, (a, b) = (x, z) times its {@link #side}:
 * a grows towards its base, b towards its line. So the map is the same for both teams turned half
 * a turn, and each structure has a purpose:
 * <ul>
 * <li>the station: the start of the cart against a buffer stop, under a canopy (high ground over the
 * start), the spawn on the team's wool behind it, a lookout tower at each back corner;</li>
 * <li>the depot, on the other team's line at the front of the base: the goal; the rampart beside it,
 * two blocks high, where the defenders stand over the last rails;</li>
 * <li>at each checkpoint, a spawn pad of each team's wool under a shelter, steps up to its roof; a
 * signal at the entrance of each line that takes the colour of the team whose cart gets there;</li>
 * <li>the gantry across each halt and the two short ones of the Junction, joined to the shelters'
 * roofs and the roof of the signal box: high ground over both tracks, one slab wide;</li>
 * <li>three permanent ways over each gap, of the map's own blocks (nobody breaks them): the catwalk,
 * two planks wide, on the side of the team's own line; the girder, one log wide with two one-block
 * gaps, on the other side; the stepping stones, straight between the two tracks, two blocks of void
 * between each two (sprint jumps);</li>
 * <li>the piers of an old viaduct under each line in the middle of each gap, three blocks under it:
 * somewhere to land when knocked off a track, and to break the wool of a track from under it.</li>
 * </ul>
 * The design is a starting value, to confirm with Abel.
 */
final class RailRushMap {

    static final String WORLD = "RagoRailway";
    /** The top of the islands: players stand one block above, where the rails go. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The track of each team runs along z = side * LANE. */
    static final int LANE = 5;
    /** Every island goes from z -HALF_Z to HALF_Z, its four corner blocks cut. */
    static final int HALF_Z = 12;
    /** The Junction, the middle island: x -JUNCTION_HALF to JUNCTION_HALF. */
    static final int JUNCTION_HALF = 7;
    /** Each halt, from HALT_IN to HALT_OUT blocks from the middle, its middle at HALT_X. */
    static final int HALT_IN = 19;
    static final int HALT_OUT = 29;
    static final int HALT_X = (HALT_IN + HALT_OUT) / 2;
    /** Each base, from x BASE_FRONT (towards the middle) to BASE_BACK on its side. */
    static final int BASE_FRONT = 41;
    static final int BASE_BACK = 55;
    /** The void between two islands, along x. */
    static final int GAP = HALT_IN - JUNCTION_HALF - 1;
    /** The spawn of each team, at the back of its base. */
    static final int SPAWN_X = 52;
    /** The cart of a team starts here on its line, the rails of its station from there to the front of its base. */
    static final int START_X = 52;
    /** The buffer stop behind the cart. */
    static final int BUFFER_X = START_X + 1;
    /**
     * The depot of each base, the goal of the other team's cart, on that team's line: a square of
     * gold {@value #DEPOT_HALF} blocks each way from its middle, this far from the middle of the map.
     */
    static final int DEPOT_X = BASE_FRONT + 3;
    static final int DEPOT_HALF = 1;
    /**
     * The checkpoints of a team, in its frame (a = x * side): where its cart gets onto the rails of
     * its own halt, of the Junction, then of the other halt. The track behind is locked anyway; there
     * the team respawns, gets its rails and wool back, and its signal takes its colour.
     */
    static final int[] CHECKPOINTS = {HALT_OUT, JUNCTION_HALF, -HALT_IN};
    /** The middle of the island of each checkpoint, in the team's frame: where its spawn pad is. */
    static final int[] CHECKPOINT_MIDDLES = {HALT_X, 0, -HALT_X};
    /** The spawn pads of a team on the checkpoints, this far from the middle on the side of its line. */
    static final int PAD_Z = LANE + 3;
    /** The signal of a team at each checkpoint, beside its line, on the outer side. */
    static final int SIGNAL_Z = LANE + 2;
    /** The towers at the back corners of the bases: their top, over the floor. */
    static final int TOWER_HEIGHT = 5;
    /** The roofs of the shelters and the gantries, over the floor; players walk on them. */
    static final int ROOF = 3;
    /** No block higher than this many blocks over the floor. */
    static final int BUILD_ABOVE = 8;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;
    /** The piers of the old viaduct: the top a player lands on, three blocks under a track, and their foot. */
    static final int PIER_TOP = FLOOR - 3;
    static final int PIER_FOOT = VOID_Y + 2;
    /** The permanent ways over each gap, in the team's frame: the catwalk, the girder, the stepping stones. */
    static final int CATWALK_Z = HALF_Z - 2;
    static final int GIRDER_Z = -(HALF_Z - 1);

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private RailRushMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The line of the track of this side's team: z -5 for red, 5 for blue. */
    static int lane(int side) {
        return side * LANE;
    }

    /** True if the column (x, z) is in the depot of the base of this side: the goal of the other team's cart. */
    static boolean inDepot(int side, int x, int z) {
        return Math.abs(x - side * DEPOT_X) <= DEPOT_HALF && Math.abs(z - lane(-side)) <= DEPOT_HALF;
    }

    /**
     * How many blocks along x the cart of this side's team still has to go at x before it is in the
     * depot of the other base (0 once there).
     */
    static int toGo(int side, int x) {
        int goal = -side * (DEPOT_X - DEPOT_HALF);
        return Math.max(0, (goal - x) * -side);
    }

    /** How many of its checkpoints the cart of this side's team has reached at x (0 to 3). */
    static int checkpointsPassed(int side, int x) {
        int passed = 0;
        for (int checkpoint : CHECKPOINTS) {
            if (side * x <= checkpoint) {
                passed++;
            }
        }
        return passed;
    }

    /** The name of the island of this checkpoint of this side's team. */
    static String checkpointName(int side, int index) {
        int x = side * CHECKPOINT_MIDDLES[index];
        return x < 0 ? "West Halt" : x > 0 ? "East Halt" : "Junction";
    }

    /** The column {x, z} of the spawn pad of this side's team at this checkpoint. */
    static int[] pad(int side, int index) {
        return new int[] {side * CHECKPOINT_MIDDLES[index], side * PAD_Z};
    }

    /** The block {x, y, z} of the signal of this side's team at this checkpoint. */
    static int[] signal(int side, int index) {
        return new int[] {side * CHECKPOINTS[index], Y + 2, side * SIGNAL_Z};
    }

    /** True if a block there would be on a spawn: a pad of the checkpoints or the wool of a base, and the room over it. */
    static boolean onSpawn(int x, int y, int z) {
        if (y < Y || y > Y + 2) {
            return false;
        }
        for (int side : new int[] {-1, 1}) {
            if (Math.abs(x - side * SPAWN_X) <= 1 && Math.abs(z) <= 1) {
                return true;
            }
            for (int index = 0; index < CHECKPOINTS.length; index++) {
                int[] pad = pad(side, index);
                if (Math.abs(x - pad[0]) <= 1 && Math.abs(z - pad[1]) <= 1) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Why this side's team may not lay a rail there (null when it may): on its own line only, at the
     * height of the track. So a track is always straight, and nobody turns the rails of another.
     */
    static String refusedRail(int side, int y, int z) {
        return y == Y && z == lane(side) ? null : "Rails go on your team's line only.";
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        junction(plan);
        for (TeamColor color : TEAMS) {
            int side = side(color);
            base(plan, side, color.woolData());
            station(plan, side, color.woolData());
            depot(plan, side);
            halt(plan, side);
        }
        // then what stands on the islands of both sides
        for (TeamColor color : TEAMS) {
            int side = side(color);
            int colour = color.woolData();
            for (int index = 0; index < CHECKPOINTS.length; index++) {
                shelter(plan, side, index, colour);
                signalPost(plan, side, index);
            }
            junctionGantry(plan, side);
            ways(plan, side, HALT_OUT + 1, BASE_FRONT - 1);
            ways(plan, side, JUNCTION_HALF + 1, HALT_IN - 1);
        }
        return plan;
    }

    /** Sets a block given in the frame of this side's team. */
    private static void put(CtfMaps.Plan plan, int side, int a, int y, int b, Material material, int data) {
        plan.set(side * a, y, side * b, material, data);
    }

    /** Fills a box given in the frame of this side's team. */
    private static void box(CtfMaps.Plan plan, int side, int a1, int y1, int b1, int a2, int y2, int b2, Material material,
            int data) {
        plan.fill(side * a1, y1, side * b1, side * a2, y2, side * b2, material, data);
    }

    /** A stone brick, mossy or cracked now and then, always the same at the same place. */
    private static int worn(int x, int z) {
        int mix = Math.floorMod(x * 7 + z * 13 + x * z, 11);
        return mix == 0 ? 1 : mix == 5 ? 2 : 0;
    }

    /**
     * The top and body of an island from a1 to a2 in this side's frame, z -HALF_Z to HALF_Z: worn
     * stone bricks edged with cobblestone, its four corners cut, a body of stone thinner at each
     * layer down; the bed of andesite of both tracks across it, and their rails.
     */
    private static void island(CtfMaps.Plan plan, int side, int a1, int a2) {
        for (int a = a1; a <= a2; a++) {
            for (int b = -HALF_Z; b <= HALF_Z; b++) {
                boolean corner = (a == a1 || a == a2) && Math.abs(b) == HALF_Z;
                if (corner) {
                    continue;
                }
                boolean edge = a == a1 || a == a2 || Math.abs(b) == HALF_Z;
                int x = side * a;
                int z = side * b;
                if (edge) {
                    plan.set(x, FLOOR, z, worn(x, z) == 0 ? Material.COBBLESTONE : Material.MOSSY_COBBLESTONE);
                } else {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, worn(x, z));
                }
            }
        }
        for (int layer = 0; layer < 5; layer++) {
            int inset = layer + 1;
            Material material = layer < 2 ? Material.STONE : layer < 3 ? Material.SMOOTH_BRICK : Material.COBBLESTONE;
            for (int a = a1 + inset; a <= a2 - inset; a++) {
                for (int b = -HALF_Z + inset; b <= HALF_Z - inset; b++) {
                    plan.set(side * a, FLOOR - 1 - layer, side * b, material,
                            material == Material.SMOOTH_BRICK ? worn(side * a, side * b) : 0);
                }
            }
        }
        for (int line : new int[] {-1, 1}) {
            trackBed(plan, side, a1, a2, line * LANE);
            for (int a = a1; a <= a2; a++) {
                put(plan, side, a, Y, line * LANE, Material.RAILS, 1);
            }
        }
    }

    /**
     * The bed of a track along the line b of this side's frame from a1 to a2: andesite under the
     * rails, polished andesite each side of it.
     */
    private static void trackBed(CtfMaps.Plan plan, int side, int a1, int a2, int b) {
        for (int a = Math.min(a1, a2); a <= Math.max(a1, a2); a++) {
            put(plan, side, a, FLOOR, b, Material.STONE, 5);
            put(plan, side, a, FLOOR, b - 1, Material.STONE, 6);
            put(plan, side, a, FLOOR, b + 1, Material.STONE, 6);
        }
    }

    /** A lamp post of dark oak this many blocks high from y, glowstone on its top. */
    private static void lamp(CtfMaps.Plan plan, int x, int y, int z, int height) {
        plan.fill(x, y, z, x, y + height - 1, z, Material.DARK_OAK_FENCE, 0);
        plan.set(x, y + height, z, Material.GLOWSTONE);
    }

    // --- The Junction -------------------------------------------------------------------------------

    /** True if the column (x, z) is in the top of the Junction: its rectangle, the corners cut. */
    static boolean inJunction(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        return ax <= JUNCTION_HALF && az <= HALF_Z && !(ax == JUNCTION_HALF && az == HALF_Z);
    }

    /** The Junction: the island (the same from both sides), the signal box in its middle, a lamp post at each corner. */
    private static void junction(CtfMaps.Plan plan) {
        island(plan, 1, -JUNCTION_HALF, JUNCTION_HALF);
        signalBox(plan);
        // on the edge, beside the cut corners: out of the way of the catwalks and girders landing there
        for (int x : new int[] {-(JUNCTION_HALF - 1), JUNCTION_HALF - 1}) {
            for (int z : new int[] {-HALF_Z, HALF_Z}) {
                lamp(plan, x, Y, z, 3);
            }
        }
    }

    /** The signal box in the middle of the Junction, this far from the middle each way. */
    static final int BOX_HALF = 2;

    /**
     * The signal box: walls of stone bricks three blocks high, posts of dark oak at the corners, a
     * doorway on each side facing a base (the stepping stones go through), a window of iron bars on
     * each side facing a line, a roof of stone slabs a block wider (high ground: blocks get you up,
     * or the Junction's gantries from the shelters), glowstone in its middle.
     */
    private static void signalBox(CtfMaps.Plan plan) {
        for (int x = -BOX_HALF; x <= BOX_HALF; x++) {
            for (int z = -BOX_HALF; z <= BOX_HALF; z++) {
                boolean wall = Math.abs(x) == BOX_HALF || Math.abs(z) == BOX_HALF;
                if (!wall) {
                    plan.set(x, FLOOR, z, Material.WOOD, 5);
                    continue;
                }
                boolean corner = Math.abs(x) == BOX_HALF && Math.abs(z) == BOX_HALF;
                for (int y = Y; y <= Y + 2; y++) {
                    if (corner) {
                        plan.set(x, y, z, Material.LOG_2, 1);
                    } else {
                        plan.set(x, y, z, Material.SMOOTH_BRICK, y == Y ? 0 : worn(x, z + y));
                    }
                }
            }
        }
        for (int x : new int[] {-BOX_HALF, BOX_HALF}) {
            plan.clear(x, Y, 0, x, Y + 1, 0);
        }
        for (int z : new int[] {-BOX_HALF, BOX_HALF}) {
            plan.set(0, Y + 1, z, Material.IRON_FENCE);
        }
        plan.fill(-BOX_HALF - 1, Y + ROOF, -BOX_HALF - 1, BOX_HALF + 1, Y + ROOF, BOX_HALF + 1, Material.STEP, 0);
        plan.fill(-BOX_HALF, Y + ROOF, -BOX_HALF, BOX_HALF, Y + ROOF, BOX_HALF, Material.DOUBLE_STEP, 0);
        plan.set(0, Y + ROOF, 0, Material.GLOWSTONE);
    }

    /**
     * The gantry of the Junction on this side: a line of slabs over the team's track from the roof of
     * the signal box to the roof of the team's shelter there.
     */
    private static void junctionGantry(CtfMaps.Plan plan, int side) {
        box(plan, side, 0, Y + ROOF, BOX_HALF + 2, 0, Y + ROOF, PAD_Z - 2, Material.STEP, 0);
    }

    // --- The halts ----------------------------------------------------------------------------------

    /**
     * The halt on this side, the first checkpoint of the team of this side and the last of the other:
     * the island, its gantry across both tracks from shelter to shelter, a pillar of stone bricks
     * under the gantry between the tracks, a lamp post at each corner.
     */
    private static void halt(CtfMaps.Plan plan, int side) {
        island(plan, side, HALT_IN, HALT_OUT);
        box(plan, side, HALT_X, Y + ROOF, -(PAD_Z - 2), HALT_X, Y + ROOF, PAD_Z - 2, Material.STEP, 0);
        box(plan, side, HALT_X, Y, 0, HALT_X, Y + ROOF - 1, 0, Material.SMOOTH_BRICK, 0);
        for (int a : new int[] {HALT_IN + 1, HALT_OUT - 1}) {
            for (int b : new int[] {-HALF_Z, HALF_Z}) {
                lamp(plan, side * a, Y, side * b, 3);
            }
        }
    }

    /**
     * The spawn pad of this side's team at this checkpoint: a square of its wool, a shelter over it
     * (dark oak posts on its outer side, a roof of slabs that the gantry joins), and steps of slabs
     * up to the roof on the side of the team's base.
     */
    private static void shelter(CtfMaps.Plan plan, int side, int index, int colour) {
        int a = CHECKPOINT_MIDDLES[index];
        box(plan, side, a - 1, FLOOR, PAD_Z - 1, a + 1, FLOOR, PAD_Z + 1, Material.WOOL, colour);
        for (int post : new int[] {a - 1, a + 1}) {
            box(plan, side, post, Y, PAD_Z + 2, post, Y + ROOF - 1, PAD_Z + 2, Material.DARK_OAK_FENCE, 0);
        }
        box(plan, side, a - 1, Y + ROOF, PAD_Z - 1, a + 1, Y + ROOF, PAD_Z + 2, Material.STEP, 0);
        // the steps: half a block each, the last one a jump onto the roof
        put(plan, side, a + 4, Y, PAD_Z, Material.STEP, 0);
        put(plan, side, a + 3, Y, PAD_Z, Material.DOUBLE_STEP, 0);
        put(plan, side, a + 3, Y + 1, PAD_Z, Material.STEP, 0);
        box(plan, side, a + 2, Y, PAD_Z, a + 2, Y + 1, PAD_Z, Material.DOUBLE_STEP, 0);
        put(plan, side, a + 2, Y + 2, PAD_Z, Material.STEP, 0);
    }

    /**
     * The signal of this side's team at this checkpoint, where its cart gets onto the rails of the
     * island, beside its line: a post of dark oak, white wool on top, that the game turns to the colour
     * of the team once its cart is there.
     */
    private static void signalPost(CtfMaps.Plan plan, int side, int index) {
        int[] signal = signal(side, index);
        plan.fill(signal[0], Y, signal[2], signal[0], signal[1] - 1, signal[2], Material.DARK_OAK_FENCE, 0);
        plan.set(signal[0], signal[1], signal[2], Material.WOOL, 0);
    }

    // --- The ways over the gaps ---------------------------------------------------------------------

    /**
     * The permanent ways over the gap from a1 to a2 of this side's frame, and the piers under it: the
     * catwalk on the side of the team's line, the girder on the other side with two one-block gaps,
     * the stepping stones in the middle, the piers of the old viaduct under both lines.
     */
    private static void ways(CtfMaps.Plan plan, int side, int a1, int a2) {
        box(plan, side, a1, FLOOR, CATWALK_Z, a2, FLOOR, CATWALK_Z + 1, Material.WOOD, 5);
        int third = (a2 - a1 + 1) / 3;
        for (int a = a1; a <= a2; a++) {
            if (a != a1 + third && a != a2 - third) {
                // a spruce log along x
                put(plan, side, a, FLOOR, GIRDER_Z, Material.LOG, 1 | 4);
            }
        }
        for (int a = a1 + 2; a <= a2 - 2; a += 3) {
            put(plan, side, a, FLOOR, 0, Material.SMOOTH_BRICK, 3);
        }
        int middle = (a1 + a2) / 2;
        for (int line : new int[] {-1, 1}) {
            pier(plan, side, middle, line * LANE);
        }
    }

    /**
     * A pier of the old viaduct under the line b, its middle at a: stone bricks, cracked and mossy,
     * three blocks under the track, its corner towards the team's base broken a block lower.
     */
    private static void pier(CtfMaps.Plan plan, int side, int a, int b) {
        for (int y = PIER_FOOT; y <= PIER_TOP; y++) {
            for (int da = -1; da <= 1; da++) {
                for (int db = -1; db <= 1; db++) {
                    boolean broken = y == PIER_TOP && da == 1 && db == (b > 0 ? 1 : -1);
                    if (!broken) {
                        int x = side * (a + da);
                        int z = side * (b + db);
                        plan.set(x, y, z, Material.SMOOTH_BRICK, worn(x, z + y));
                    }
                }
            }
        }
    }

    // --- The bases ----------------------------------------------------------------------------------

    /** A base: its body, its edge of the team's clay, its spawn and its two lookout towers. */
    private static void base(CtfMaps.Plan plan, int side, int colour) {
        int[] insets = {0, 1, 2, 3, 5, 6};
        for (int layer = 0; layer < insets.length; layer++) {
            int inset = insets[layer];
            Material material = layer == 0 ? Material.SMOOTH_BRICK : layer < 4 ? Material.STONE : Material.COBBLESTONE;
            box(plan, side, BASE_FRONT + inset, FLOOR - layer, -HALF_Z + inset, BASE_BACK - inset, FLOOR - layer,
                    HALF_Z - inset, material, 0);
        }
        for (int a = BASE_FRONT; a <= BASE_BACK; a++) {
            for (int b = -HALF_Z; b <= HALF_Z; b++) {
                boolean edge = a == BASE_FRONT || a == BASE_BACK || Math.abs(b) == HALF_Z;
                if (edge) {
                    put(plan, side, a, FLOOR, b, Material.STAINED_CLAY, colour);
                } else if (worn(side * a, side * b) == 2) {
                    put(plan, side, a, FLOOR, b, Material.SMOOTH_BRICK, 2);
                }
            }
        }
        box(plan, side, SPAWN_X - 1, FLOOR, -1, SPAWN_X + 1, FLOOR, 1, Material.WOOL, colour);
        // a lookout tower at each back corner, its top of the team's clay
        int tower = BASE_BACK - 1;
        for (int b : new int[] {-(HALF_Z - 1), HALF_Z - 1}) {
            box(plan, side, tower - 1, Y, b - 1, tower + 1, FLOOR + TOWER_HEIGHT - 1, b + 1, Material.SMOOTH_BRICK, 0);
            box(plan, side, tower - 1, FLOOR + TOWER_HEIGHT, b - 1, tower + 1, FLOOR + TOWER_HEIGHT, b + 1,
                    Material.STAINED_CLAY, colour);
            put(plan, side, tower, FLOOR + TOWER_HEIGHT, b, Material.GLOWSTONE, 0);
        }
    }

    /**
     * The station of a base, on its team's line: the track bed and the rails of the map from the
     * start of the cart to the front of the base, the buffer stop behind the cart, a platform of slabs
     * on the outer side of the line, under a canopy of dark oak on posts, glowstone in it.
     */
    private static void station(CtfMaps.Plan plan, int side, int colour) {
        trackBed(plan, side, BASE_FRONT, BUFFER_X, LANE);
        for (int a = BASE_FRONT; a <= START_X; a++) {
            put(plan, side, a, Y, LANE, Material.RAILS, 1);
        }
        put(plan, side, BUFFER_X, Y, LANE, Material.STAINED_CLAY, colour);
        put(plan, side, BUFFER_X, Y, LANE - 1, Material.DARK_OAK_FENCE, 0);
        put(plan, side, BUFFER_X, Y, LANE + 1, Material.DARK_OAK_FENCE, 0);
        box(plan, side, BUFFER_X, Y + 1, LANE - 1, BUFFER_X, Y + 1, LANE + 1, Material.WOOD_STEP, 5);
        int near = START_X - 7;
        box(plan, side, near, Y, LANE + 2, START_X, Y, LANE + 3, Material.STEP, 0);
        for (int a : new int[] {START_X - 6, START_X - 3, START_X}) {
            box(plan, side, a, Y, LANE + 3, a, Y + 2, LANE + 3, Material.DARK_OAK_FENCE, 0);
        }
        box(plan, side, near, Y + 3, LANE - 1, START_X, Y + 3, LANE + 4, Material.WOOD_STEP, 5);
        for (int a : new int[] {START_X - 5, START_X - 1}) {
            put(plan, side, a, Y + 3, LANE, Material.GLOWSTONE, 0);
        }
    }

    /**
     * The depot of a base, at the end of the other team's line: the track bed leading to it from the
     * front of the base, a square of gold in a ring of coal; beside it on the outer side, the rampart,
     * two blocks of stone bricks high with glowstone at its ends and steps of slabs up at its back.
     */
    private static void depot(CtfMaps.Plan plan, int side) {
        int lane = -LANE;
        int ring = DEPOT_HALF + 1;
        trackBed(plan, side, BASE_FRONT, DEPOT_X - ring - 1, lane);
        box(plan, side, DEPOT_X - ring, FLOOR, lane - ring, DEPOT_X + ring, FLOOR, lane + ring, Material.COAL_BLOCK, 0);
        box(plan, side, DEPOT_X - DEPOT_HALF, FLOOR, lane - DEPOT_HALF, DEPOT_X + DEPOT_HALF, FLOOR, lane + DEPOT_HALF,
                Material.GOLD_BLOCK, 0);
        int inner = lane - ring - 2;
        box(plan, side, DEPOT_X - ring, Y, inner - 1, DEPOT_X + ring, Y + 1, inner, Material.SMOOTH_BRICK, 0);
        for (int a : new int[] {DEPOT_X - ring, DEPOT_X + ring}) {
            put(plan, side, a, Y + 1, inner, Material.GLOWSTONE, 0);
        }
        box(plan, side, DEPOT_X + ring + 1, Y, inner - 1, DEPOT_X + ring + 1, Y, inner, Material.DOUBLE_STEP, 0);
        box(plan, side, DEPOT_X + ring + 1, Y + 1, inner - 1, DEPOT_X + ring + 1, Y + 1, inner, Material.STEP, 0);
        box(plan, side, DEPOT_X + ring + 2, Y, inner - 1, DEPOT_X + ring + 2, Y, inner, Material.STEP, 0);
    }

    // --- The points ---------------------------------------------------------------------------------

    /**
     * The points of the map: each spawn at the back of its base, facing the middle, the bed point on
     * the depot of the base (what the team defends; the forge and shop points on the spawn: not used).
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
            MapPoint spawn = new MapPoint(side * SPAWN_X + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            BedwarsMap.Team team = map.team(color);
            team.spawn = spawn;
            team.bed = new MapPoint(side * DEPOT_X, Y, lane(-side), 0f, 0f);
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        map.setSpectators(new MapPoint(0.5, FLOOR + 20, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
