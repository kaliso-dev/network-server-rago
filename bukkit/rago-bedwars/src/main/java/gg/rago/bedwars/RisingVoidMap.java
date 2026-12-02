package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Rising Void (Abel, 2/12), made by the plugin the first time a mode plays it (as the
 * maps of Capture the Flag, {@link CtfMaps}): one round island over the void, a disc of
 * {@value #RADIUS} blocks, thinner at each layer down, with four spawns on it, red in the west,
 * blue in the east, green in the north, yellow in the south, each on a square of its colour, and a
 * few pillars of quartz in the middle to climb from. The players build up from it with their wool
 * while the void eats the map layer after layer, from {@link #BOTTOM} up. They build in the square
 * of {@value #ARENA} blocks around the middle, up to {@link #BUILD_LIMIT}. The design is a starting
 * value, to confirm with Abel.
 */
final class RisingVoidMap {

    static final String WORLD = "RisingVoid";
    /** The top of the island: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The island, a disc of this radius at its top. */
    static final int RADIUS = 12;
    /** The radius of each layer of the island, from its top down. */
    static final int[] LAYERS = {RADIUS, RADIUS - 1, RADIUS - 3, RADIUS - 6};
    /** The lowest layer of the island: the first the void eats. */
    static final int BOTTOM = FLOOR - LAYERS.length + 1;
    /** The spawns, this far from the middle. */
    static final int SPAWN = 8;
    /** Where the players build: from -ARENA to ARENA in x and z. */
    static final int ARENA = 22;
    /** The highest block a player places. */
    static final int BUILD_LIMIT = FLOOR + 64;

    private RisingVoidMap() {
    }

    /** The plan of the island. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        Material[] materials = {Material.QUARTZ_BLOCK, Material.STONE, Material.COBBLESTONE, Material.STONE};
        int[] data = {0, 0, 0, 5};
        for (int layer = 0; layer < LAYERS.length; layer++) {
            int radius = LAYERS[layer];
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (inDisc(x, z, radius)) {
                        plan.set(x, FLOOR - layer, z, materials[layer], data[layer]);
                    }
                }
            }
        }
        // a ring of chiselled quartz at the edge of the top
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (inDisc(x, z, RADIUS) && !inDisc(x, z, RADIUS - 1)) {
                    plan.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 1);
                }
            }
        }
        // each spawn on a square of its colour
        for (TeamColor color : new TeamColor[] {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW}) {
            int[] at = spawnOf(color);
            plan.fill(at[0] - 1, FLOOR, at[1] - 1, at[0] + 1, FLOOR, at[1] + 1, Material.STAINED_CLAY, color.woolData());
        }
        // pillars of quartz in the middle, of 1 to 4 blocks, to climb from
        int[][] pillars = {{0, 0, 4}, {2, -3, 2}, {-3, 2, 3}, {3, 3, 1}, {-2, -2, 1}};
        for (int[] pillar : pillars) {
            plan.fill(pillar[0], Y, pillar[1], pillar[0], FLOOR + pillar[2], pillar[1], Material.QUARTZ_BLOCK, 2);
        }
        plan.set(0, FLOOR + 5, 0, Material.SEA_LANTERN);
        return plan;
    }

    /** True if (x, z) is in the disc of this radius around the middle. */
    static boolean inDisc(int x, int z, int radius) {
        return x * x + z * z <= radius * radius + radius;
    }

    /** The block (x, z) of the spawn of this colour. */
    static int[] spawnOf(TeamColor color) {
        switch (color) {
            case RED:
                return new int[] {-SPAWN, 0};
            case BLUE:
                return new int[] {SPAWN, 0};
            case GREEN:
                return new int[] {0, -SPAWN};
            default:
                return new int[] {0, SPAWN};
        }
    }

    /** True if a block at (x, z) is in the square where the players build. */
    static boolean inArena(int x, int z) {
        return Math.abs(x) <= ARENA && Math.abs(z) <= ARENA;
    }

    /** The points of the map: each spawn, facing the middle (the bed, forge and shop points on it: not used). */
    static void layout(BedwarsMap map) {
        for (TeamColor color : new TeamColor[] {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW}) {
            int[] at = spawnOf(color);
            float yaw = (float) Math.toDegrees(Math.atan2(at[0], -at[1]));
            MapPoint spawn = new MapPoint(at[0] + 0.5, Y, at[1] + 0.5, yaw, 0f);
            BedwarsMap.Team team = map.team(color);
            team.spawn = spawn;
            team.bed = spawn;
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        map.setSpectators(new MapPoint(0.5, FLOOR + 20, 0.5, 0f, 60f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(FLOOR - 30);
        map.setEnabled(true);
    }
}
