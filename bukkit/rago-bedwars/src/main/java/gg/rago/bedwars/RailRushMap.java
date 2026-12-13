package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Rail Rush (Abel, 12/12: « Rail Rush pas mal : a condition de créé une map unique »), the
 * Rago Railway: an original map made by the plugin the first time a mode plays it (as the Rago Isles),
 * for this mode alone. Two stations face to face over the void, red in the west and blue in the east,
 * the Signal Box island between them. Each team's track runs straight along its line ({@link #lane}:
 * red's at z -4, blue's at z 4): its cart of TNT waits at the back of its station, against a buffer
 * stop, under a canopy of dark oak over a platform; the rails of the map go from there to the front
 * of its base. The team lays the rest over the void, across the Signal Box and into the other base, up
 * to the depot at the end of its line there: a square of gold in a ring of coal, lamp posts beside it,
 * the goal of its cart. Each base is of stone bricks edged with its colour, on a body of stone thinner
 * at each layer down, its spawn at the back on a square of its wool, a tower at each back corner; a
 * bed of andesite under each line shows where the tracks run. The Signal Box is of stone bricks,
 * mossy and cracked here and there, edged with cobblestone, the two track beds across it clear; a
 * little signal box of stone bricks and dark oak in its middle, a lamp post at each corner. Far under
 * the gaps, under the height where the void kills, stand the broken piers of an old viaduct. The
 * design is a starting value, to confirm with Abel.
 */
final class RailRushMap {

    static final String WORLD = "RagoRailway";
    /** The top of the islands: players stand one block above, where the rails go. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The track of each team runs along z = side * LANE. */
    static final int LANE = 4;
    /** Each base, from x BASE_FRONT (towards the middle) to BASE_BACK on its side, z -BASE_HALF_Z to BASE_HALF_Z. */
    static final int BASE_FRONT = 22;
    static final int BASE_BACK = 36;
    static final int BASE_HALF_Z = 9;
    /** The spawn of each team, at the back of its base. */
    static final int SPAWN_X = 34;
    /** The cart of a team starts here on its line, the rails of its station from there to the front of its base. */
    static final int START_X = 33;
    /** The buffer stop behind the cart. */
    static final int BUFFER_X = START_X + 1;
    /**
     * The depot of each base, the goal of the other team's cart, on that team's line: a square of
     * gold {@value #DEPOT_HALF} blocks each way from its middle, this far from the middle of the map.
     */
    static final int DEPOT_X = 28;
    static final int DEPOT_HALF = 1;
    /** The Signal Box, the middle island: x -MID_HALF_X to MID_HALF_X, z -MID_HALF_Z to MID_HALF_Z, its corners cut. */
    static final int MID_HALF_X = 6;
    static final int MID_HALF_Z = 9;
    /** The signal box in its middle, this far from the middle each way. */
    static final int BOX_HALF = 2;
    /** The towers at the back corners of the bases: their top, over the floor. */
    static final int TOWER_HEIGHT = 5;
    /** No block higher than this many blocks over the floor. */
    static final int BUILD_ABOVE = 8;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;
    /** The piers of the old viaduct, under each line in the middle of each gap: their top, out of reach. */
    static final int PIER_X = (MID_HALF_X + BASE_FRONT) / 2;
    static final int PIER_TOP = VOID_Y - 3;
    static final int PIER_HEIGHT = 14;

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private RailRushMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The line of the track of this side's team: z -4 for red, 4 for blue. */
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

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        piers(plan);
        middle(plan);
        for (TeamColor color : TEAMS) {
            int side = side(color);
            base(plan, side, color.woolData());
            station(plan, side, color.woolData());
            depot(plan, side);
        }
        return plan;
    }

    /** A stone brick, mossy or cracked now and then, always the same at the same place. */
    private static int worn(int x, int z) {
        int mix = Math.floorMod(x * 7 + z * 13 + x * z, 11);
        return mix == 0 ? 1 : mix == 5 ? 2 : 0;
    }

    // --- The Signal Box -----------------------------------------------------------------------------

    /** True if the column (x, z) is in the top of the Signal Box: its rectangle, the corners cut. */
    static boolean inMiddle(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (ax > MID_HALF_X || az > MID_HALF_Z) {
            return false;
        }
        return !(ax == MID_HALF_X && az >= MID_HALF_Z - 2) && !(ax == MID_HALF_X - 1 && az == MID_HALF_Z);
    }

    /** The Signal Box: its top, its track beds, its body, the signal box and the lamp posts. */
    private static void middle(CtfMaps.Plan plan) {
        for (int x = -MID_HALF_X; x <= MID_HALF_X; x++) {
            for (int z = -MID_HALF_Z; z <= MID_HALF_Z; z++) {
                if (!inMiddle(x, z)) {
                    continue;
                }
                boolean edge = !inMiddle(x + 1, z) || !inMiddle(x - 1, z) || !inMiddle(x, z + 1) || !inMiddle(x, z - 1);
                if (edge) {
                    plan.set(x, FLOOR, z, worn(x, z) == 0 ? Material.COBBLESTONE : Material.MOSSY_COBBLESTONE);
                } else {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, worn(x, z));
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            trackBed(plan, -MID_HALF_X, MID_HALF_X, lane(side));
        }
        // the body, thinner at each layer down
        int[] insets = {1, 2, 3, 4, 5};
        for (int layer = 0; layer < insets.length; layer++) {
            int inset = insets[layer];
            Material material = layer < 2 ? Material.STONE : layer < 3 ? Material.SMOOTH_BRICK : Material.COBBLESTONE;
            for (int x = -MID_HALF_X + inset; x <= MID_HALF_X - inset; x++) {
                for (int z = -MID_HALF_Z + inset; z <= MID_HALF_Z - inset; z++) {
                    plan.set(x, FLOOR - 1 - layer, z, material, material == Material.SMOOTH_BRICK ? worn(x, z) : 0);
                }
            }
        }
        signalBox(plan);
        for (int x : new int[] {-(MID_HALF_X - 1), MID_HALF_X - 1}) {
            for (int z : new int[] {-(MID_HALF_Z - 1), MID_HALF_Z - 1}) {
                lamp(plan, x, z, 3);
            }
        }
    }

    /**
     * The bed of a track along the line z from x1 to x2: andesite under the rails, polished andesite
     * each side of it.
     */
    private static void trackBed(CtfMaps.Plan plan, int x1, int x2, int z) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            plan.set(x, FLOOR, z, Material.STONE, 5);
            plan.set(x, FLOOR, z - 1, Material.STONE, 6);
            plan.set(x, FLOOR, z + 1, Material.STONE, 6);
        }
    }

    /**
     * The signal box in the middle: walls of stone bricks three blocks high, posts of dark oak at the
     * corners, a doorway on each side facing a base, a window of iron bars on each side facing a line,
     * a roof of stone slabs a block wider, glowstone in its middle.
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
        plan.fill(-BOX_HALF - 1, Y + 3, -BOX_HALF - 1, BOX_HALF + 1, Y + 3, BOX_HALF + 1, Material.STEP, 0);
        plan.fill(-BOX_HALF, Y + 3, -BOX_HALF, BOX_HALF, Y + 3, BOX_HALF, Material.DOUBLE_STEP, 0);
        plan.set(0, Y + 3, 0, Material.GLOWSTONE);
    }

    /** A lamp post of dark oak this many blocks high, glowstone on its top. */
    private static void lamp(CtfMaps.Plan plan, int x, int z, int height) {
        plan.fill(x, Y, z, x, Y + height - 1, z, Material.DARK_OAK_FENCE, 0);
        plan.set(x, Y + height, z, Material.GLOWSTONE);
    }

    // --- The bases ----------------------------------------------------------------------------------

    /** A base: its body, its edge of the team's clay, its spawn and its two towers. */
    private static void base(CtfMaps.Plan plan, int side, int colour) {
        int front = side * BASE_FRONT;
        int back = side * BASE_BACK;
        int[] insets = {0, 1, 2, 3, 5, 6};
        for (int layer = 0; layer < insets.length; layer++) {
            int inset = insets[layer];
            Material material = layer == 0 ? Material.SMOOTH_BRICK : layer < 4 ? Material.STONE : Material.COBBLESTONE;
            plan.fill(front + side * inset, FLOOR - layer, -BASE_HALF_Z + inset, back - side * inset, FLOOR - layer,
                    BASE_HALF_Z - inset, material, 0);
        }
        for (int x = Math.min(front, back); x <= Math.max(front, back); x++) {
            for (int z = -BASE_HALF_Z; z <= BASE_HALF_Z; z++) {
                boolean edge = x == front || x == back || Math.abs(z) == BASE_HALF_Z;
                if (edge) {
                    plan.set(x, FLOOR, z, Material.STAINED_CLAY, colour);
                } else if (worn(x, z) == 2) {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, 2);
                }
            }
        }
        int spawn = side * SPAWN_X;
        plan.fill(spawn - 1, FLOOR, -1, spawn + 1, FLOOR, 1, Material.WOOL, colour);
        // a tower at each back corner, its top of the team's clay
        int towerX = side * (BASE_BACK - 1);
        for (int z : new int[] {-(BASE_HALF_Z - 1), BASE_HALF_Z - 1}) {
            plan.fill(towerX - 1, Y, z - 1, towerX + 1, FLOOR + TOWER_HEIGHT - 1, z + 1, Material.SMOOTH_BRICK, 0);
            plan.fill(towerX - 1, FLOOR + TOWER_HEIGHT, z - 1, towerX + 1, FLOOR + TOWER_HEIGHT, z + 1, Material.STAINED_CLAY,
                    colour);
            plan.set(towerX, FLOOR + TOWER_HEIGHT, z, Material.GLOWSTONE);
        }
    }

    /**
     * The station of a base, on its team's line: the track bed and the rails of the map from the
     * start of the cart to the front of the base, the buffer stop behind the cart, a platform of slabs
     * on the outer side of the line, under a canopy of dark oak on posts, glowstone in it.
     */
    private static void station(CtfMaps.Plan plan, int side, int colour) {
        int lane = lane(side);
        int out = side; // the outer side of the line, away from the spawn
        trackBed(plan, side * BASE_FRONT, side * BUFFER_X, lane);
        for (int distance = BASE_FRONT; distance <= START_X; distance++) {
            plan.set(side * distance, Y, lane, Material.RAILS, 1);
        }
        int buffer = side * BUFFER_X;
        plan.set(buffer, Y, lane, Material.STAINED_CLAY, colour);
        plan.set(buffer, Y, lane - 1, Material.DARK_OAK_FENCE);
        plan.set(buffer, Y, lane + 1, Material.DARK_OAK_FENCE);
        plan.fill(buffer, Y + 1, lane - 1, buffer, Y + 1, lane + 1, Material.WOOD_STEP, 5);
        int near = side * (START_X - 7);
        int far = side * START_X;
        plan.fill(near, Y, lane + 2 * out, far, Y, lane + 2 * out, Material.STEP, 0);
        plan.fill(near, Y, lane + 3 * out, far, Y, lane + 3 * out, Material.STEP, 0);
        for (int distance : new int[] {START_X - 6, START_X - 3, START_X}) {
            plan.fill(side * distance, Y, lane + 3 * out, side * distance, Y + 2, lane + 3 * out, Material.DARK_OAK_FENCE, 0);
        }
        plan.fill(near, Y + 3, lane - out, far, Y + 3, lane + 4 * out, Material.WOOD_STEP, 5);
        for (int distance : new int[] {START_X - 5, START_X - 1}) {
            plan.set(side * distance, Y + 3, lane, Material.GLOWSTONE);
        }
    }

    /**
     * The depot of a base, at the end of the other team's line: the track bed leading to it from the
     * front of the base, a square of gold in a ring of coal, two lamp posts on its outer side.
     */
    private static void depot(CtfMaps.Plan plan, int side) {
        int lane = lane(-side);
        int middle = side * DEPOT_X;
        int ring = DEPOT_HALF + 1;
        trackBed(plan, side * BASE_FRONT, middle - side * (ring + 1), lane);
        plan.fill(middle - ring, FLOOR, lane - ring, middle + ring, FLOOR, lane + ring, Material.COAL_BLOCK, 0);
        plan.fill(middle - DEPOT_HALF, FLOOR, lane - DEPOT_HALF, middle + DEPOT_HALF, FLOOR, lane + DEPOT_HALF,
                Material.GOLD_BLOCK, 0);
        int outer = lane - side * (ring + 1);
        for (int x : new int[] {middle - ring, middle + ring}) {
            lamp(plan, x, outer, 2);
        }
    }

    // --- The old viaduct ----------------------------------------------------------------------------

    /**
     * Under each line in the middle of each gap, far down: a pier of stone bricks, cracked and mossy,
     * its top broken, out of reach (under the height where the void kills); a beam between the two
     * piers of a gap, broken in its middle.
     */
    private static void piers(CtfMaps.Plan plan) {
        for (int side : new int[] {-1, 1}) {
            int x = side * PIER_X;
            for (int line : new int[] {-1, 1}) {
                int z = lane(line);
                for (int y = PIER_TOP - PIER_HEIGHT; y <= PIER_TOP; y++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            // its top broken at its outer corner, the same on both sides of the map
                            boolean broken = y >= PIER_TOP - 1 && dx == side && dz == line;
                            if (!broken) {
                                plan.set(x + dx, y, z + dz, Material.SMOOTH_BRICK, worn(x + dx, z + dz + y));
                            }
                        }
                    }
                }
            }
            for (int z = -LANE + 2; z <= LANE - 2; z++) {
                if (z != 0) {
                    plan.fill(x - 1, PIER_TOP - 1, z, x + 1, PIER_TOP, z, Material.SMOOTH_BRICK, worn(x, z));
                }
            }
        }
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
