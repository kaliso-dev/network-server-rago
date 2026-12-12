package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Tower Fast (Abel, 12/12), an original map made by the plugin the first time a mode
 * plays it (as the island of Rising Void): two bases face to face over the void, red in the west and
 * blue in the east, joined to a middle island by bridges already built, as the maps of TowerFast.
 * Each base is a square of stone bricks edged with its colour, on a body of stone thinner at each
 * layer down, with its spawn at the back on a square of its wool, a tower of stone bricks at each back
 * corner, and its pool in its middle: a dry pit of {@value #POOL_SIZE} by {@value #POOL_SIZE} blocks,
 * {@value #POOL_DEPTH} deep, its rim and walls of the team's clay, glowstone at the corners of the
 * rim, its bottom of the team's stained glass lit from under by sea lanterns. The middle is a disc of
 * stone bricks edged with chiselled ones, quartz in its centre around a block of gold, where the
 * golden apples appear. The bridges are three blocks wide, their middle line of the team's clay.
 *
 * <p>The point of a pool is the team's bed point ({@link BedwarsMap.Team#bed}): the middle of the
 * top of its pit, the height where the players stand. Players build up to {@link #BUILD_LIMIT},
 * {@value #BUILD_ABOVE} blocks over the bases (the anti-tower), never in a pool or over it
 * ({@link #overPool}). The design is a starting value, to confirm with Abel.
 */
final class TowerFastMap {

    static final String WORLD = "TowerFast";
    /** The top of the islands: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The middle of each base and of its pool, this far from the middle of the map, along x. */
    static final int POOL_X = 27;
    /** A pool: a pit this many blocks a side, its middle on the pool's point. */
    static final int POOL_SIZE = 3;
    static final int POOL_HALF = POOL_SIZE / 2;
    /** How deep a pool goes, in blocks of air under the floor of its base. */
    static final int POOL_DEPTH = 3;
    /** A player is down in a pool once their feet are this far under the floor of its base. */
    static final double IN_POOL = 0.5;
    /** Each base, a square this far from its middle each way. */
    static final int BASE_HALF = 8;
    /** The spawn of each team, this far from the middle of the map, behind its pool. */
    static final int SPAWN_X = 33;
    /** The middle island, a disc of this radius. */
    static final int MID_RADIUS = 6;
    /** The bridges from the middle to the bases go this many blocks each side of z 0. */
    static final int BRIDGE_HALF = 1;
    /** The towers at the back corners of the bases: their top, over the floor. */
    static final int TOWER_HEIGHT = 6;
    /** The anti-tower: no block higher than this many blocks over the floor of the bases. */
    static final int BUILD_ABOVE = 10;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;

    private static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private TowerFastMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        middle(plan);
        for (TeamColor color : TEAMS) {
            int side = side(color);
            bridge(plan, side, color);
            base(plan, side, color);
        }
        return plan;
    }

    /** The middle island: stone bricks edged with chiselled ones, quartz around a block of gold in its centre. */
    private static void middle(CtfMaps.Plan plan) {
        int[] layers = {MID_RADIUS, MID_RADIUS - 1, MID_RADIUS - 2, MID_RADIUS - 4};
        for (int layer = 0; layer < layers.length; layer++) {
            int radius = layers[layer];
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (!inDisc(x, z, radius)) {
                        continue;
                    }
                    if (layer == 0) {
                        boolean edge = !inDisc(x, z, radius - 1);
                        plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, edge ? 3 : 0);
                    } else {
                        plan.set(x, FLOOR - layer, z, Material.STONE, layer == layers.length - 1 ? 5 : 0);
                    }
                }
            }
        }
        plan.fill(-1, FLOOR, -1, 1, FLOOR, 1, Material.QUARTZ_BLOCK, 0);
        plan.set(0, FLOOR, 0, Material.GOLD_BLOCK);
    }

    /** The bridge of a side, from the middle island to its base: stone bricks, its middle line of the team's clay. */
    private static void bridge(CtfMaps.Plan plan, int side, TeamColor color) {
        for (int distance = MID_RADIUS + 1; distance < POOL_X - BASE_HALF; distance++) {
            int x = side * distance;
            for (int z = -BRIDGE_HALF; z <= BRIDGE_HALF; z++) {
                if (z == 0) {
                    plan.set(x, FLOOR, z, Material.STAINED_CLAY, color.woolData());
                } else {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, 0);
                }
            }
        }
    }

    /** A base: its body, its edge of the team's clay, its spawn, its two towers and its pool. */
    private static void base(CtfMaps.Plan plan, int side, TeamColor color) {
        int centre = side * POOL_X;
        int colour = color.woolData();
        int[] layers = {BASE_HALF, BASE_HALF - 1, BASE_HALF - 2, BASE_HALF - 3, BASE_HALF - 5, BASE_HALF - 6};
        for (int layer = 0; layer < layers.length; layer++) {
            int half = layers[layer];
            Material material = layer == 0 ? Material.SMOOTH_BRICK : layer < 4 ? Material.STONE : Material.COBBLESTONE;
            plan.fill(centre - half, FLOOR - layer, -half, centre + half, FLOOR - layer, half, material, 0);
        }
        for (int x = centre - BASE_HALF; x <= centre + BASE_HALF; x++) {
            for (int z = -BASE_HALF; z <= BASE_HALF; z++) {
                if (Math.max(Math.abs(x - centre), Math.abs(z)) == BASE_HALF) {
                    plan.set(x, FLOOR, z, Material.STAINED_CLAY, colour);
                }
            }
        }
        int spawn = side * SPAWN_X;
        plan.fill(spawn - 1, FLOOR, -1, spawn + 1, FLOOR, 1, Material.WOOL, colour);
        // a tower at each back corner, its top of the team's clay
        int back = centre + side * (BASE_HALF - 1);
        for (int z : new int[] {-(BASE_HALF - 1), BASE_HALF - 1}) {
            plan.fill(back - 1, Y, z - 1, back + 1, FLOOR + TOWER_HEIGHT - 1, z + 1, Material.SMOOTH_BRICK, 0);
            plan.fill(back - 1, FLOOR + TOWER_HEIGHT, z - 1, back + 1, FLOOR + TOWER_HEIGHT, z + 1, Material.STAINED_CLAY, colour);
            plan.set(back, FLOOR + TOWER_HEIGHT, z, Material.GLOWSTONE);
        }
        // the pool: a column of the team's clay, its corners of glowstone at the top, the pit dug in it,
        // its bottom of stained glass on sea lanterns
        int rim = POOL_HALF + 1;
        plan.fill(centre - rim, FLOOR - POOL_DEPTH, -rim, centre + rim, FLOOR, rim, Material.STAINED_CLAY, colour);
        for (int dx : new int[] {-rim, rim}) {
            for (int dz : new int[] {-rim, rim}) {
                plan.set(centre + dx, FLOOR, dz, Material.GLOWSTONE);
            }
        }
        plan.clear(centre - POOL_HALF, FLOOR - POOL_DEPTH + 1, -POOL_HALF, centre + POOL_HALF, FLOOR, POOL_HALF);
        plan.fill(centre - POOL_HALF, FLOOR - POOL_DEPTH, -POOL_HALF, centre + POOL_HALF, FLOOR - POOL_DEPTH, POOL_HALF,
                Material.STAINED_GLASS, colour);
        plan.fill(centre - POOL_HALF, FLOOR - POOL_DEPTH - 1, -POOL_HALF, centre + POOL_HALF, FLOOR - POOL_DEPTH - 1, POOL_HALF,
                Material.SEA_LANTERN, 0);
    }

    /** True if (x, z) is in the disc of this radius around the middle. */
    static boolean inDisc(int x, int z, int radius) {
        return x * x + z * z <= radius * radius + radius;
    }

    /**
     * True if a player whose feet are at (x, y, z) is down in the pool of this point (the middle of
     * the top of its pit): over its blocks, at least {@value #IN_POOL} under the floor, not under its bottom.
     */
    static boolean inPool(double x, double y, double z, MapPoint pool) {
        return overPool((int) Math.floor(x), pool.blockY() - 1, (int) Math.floor(z), pool)
                && y < pool.blockY() - IN_POOL && y >= pool.blockY() - POOL_DEPTH;
    }

    /** True if this block is in the pool of this point or over it: from the first block of its pit up. */
    static boolean overPool(int x, int y, int z, MapPoint pool) {
        return Math.abs(x - pool.blockX()) <= POOL_HALF && Math.abs(z - pool.blockZ()) <= POOL_HALF
                && y >= pool.blockY() - POOL_DEPTH;
    }

    /**
     * The points of the map: each spawn at the back of its base, facing the middle, the bed point on
     * the pool (the forge and shop points on the spawn: not used).
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
            MapPoint spawn = new MapPoint(side * SPAWN_X + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            BedwarsMap.Team team = map.team(color);
            team.spawn = spawn;
            team.bed = new MapPoint(side * POOL_X, Y, 0, 0f, 0f);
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
