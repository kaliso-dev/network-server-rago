package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Rising Void (Abel, 2/12; its structures, 13/12: « améliore la map pour créer de
 * nouvelles possibilités, ... des structures pour aider au block placement et créer de la
 * stratégie »), made by the plugin the first time a mode plays it (as the maps of Capture the Flag,
 * {@link CtfMaps}). The void eats it layer after layer from {@link #BOTTOM} up, so its structures
 * are stacked in height: each comes into play, then goes.
 * <ul>
 *   <li>The island: a disc of {@value #RADIUS} blocks, thinner at each layer down, with the four
 *       spawns on it, red in the west, blue in the east, green in the north, yellow in the south,
 *       each on a square of its colour, and a plinth between each two of them, a step up to fight
 *       from.</li>
 *   <li>The Spire in the middle: a column of quartz, a ledge on each face at {@link #LEDGE} and a
 *       bracket at each corner at {@link #BRACKET}, narrow perches where a push sends you off; on
 *       top, at {@link #SPIRE_TOP}, a platform jutting out 2 blocks all around the column: to climb
 *       it, you build out and around it.</li>
 *   <li>Four outposts in the corners, each between two spawns, at {@link #OUTPOST}: walled on their
 *       two outer sides and roofed at the back, a nook where nobody pushes you off from behind.</li>
 *   <li>Twelve posts in the void around the island: knocked off, you place a block against one.</li>
 *   <li>The Ring at {@link #RING}, cut on the diagonals (gaps of 3 blocks to bridge), and the Crown
 *       at {@link #CROWN} over the middle, with its four points of gold: the last of the map to go,
 *       and the highest.</li>
 * </ul>
 * One theme per height, so that a player reads at a glance how high they are as the void comes: a
 * garden at the bottom (grass, mossy stone, posts of oak), stone in the middle (the outposts, the
 * brackets and the platform of the Spire: stone bricks and polished andesite), the Nether at the top
 * (the Ring and the Crown: nether bricks, netherrack and glowstone). Only the blocks changed with the
 * themes (22/12), not their places.
 * <p>The players build in the square of {@value #ARENA} blocks around the middle, never higher than
 * rising-void.hauteur-max blocks above the void ({@link RisingVoidGame}). The same for the four
 * starts: each structure is set four times, a quarter turn apart. A starting value, to set in game
 * with Abel.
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
    /** The highest block a player ever places (the game keeps them lower: rising-void.hauteur-max). */
    static final int BUILD_LIMIT = FLOOR + 64;

    /** The Spire: its column, 3 by 3, up to under its platform, 7 by 7 without corners, at SPIRE_TOP. */
    static final int SPIRE_TOP = FLOOR + 12;
    /** Half the side of the platform of the Spire. */
    static final int SPIRE_HALF = 3;
    /** A ledge on each face of the Spire, 3 wide and 1 deep. */
    static final int LEDGE = FLOOR + 4;
    /** A bracket at each corner of the Spire, an L of 3 blocks. */
    static final int BRACKET = FLOOR + 8;
    /** The floor of the outposts, from OUTPOST_NEAR to OUTPOST_FAR in x and z (and its quarter turns). */
    static final int OUTPOST = FLOOR + 5;
    static final int OUTPOST_NEAR = 11;
    static final int OUTPOST_FAR = 15;
    /** The posts in the void, (x, z) in one quarter: from POST_BOTTOM up, a sea lantern at POST_TOP. */
    static final int[][] POSTS = {{15, 0}, {14, 6}, {6, 14}};
    static final int POST_BOTTOM = FLOOR - 3;
    static final int POST_TOP = FLOOR + 2;
    /** The Ring: the blocks between these squared distances from the middle, but on the diagonals. */
    static final int RING = FLOOR + 18;
    static final int RING_IN = 81;
    static final int RING_OUT = 110;
    /** The Crown: 5 by 5 without corners over the middle, a point of gold on the middle of each side. */
    static final int CROWN = FLOOR + 22;
    /** The four starts. */
    static final TeamColor[] COLORS = {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW};

    private RisingVoidMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        island(plan);
        spire(plan);
        outposts(plan);
        for (int[] post : POSTS) {
            for (int y = POST_BOTTOM; y < POST_TOP; y++) {
                four(plan, post[0], y, post[1], Material.LOG, 0);
            }
            four(plan, post[0], POST_TOP, post[1], Material.SEA_LANTERN, 0);
        }
        for (int x = -ARENA; x <= ARENA; x++) {
            for (int z = -ARENA; z <= ARENA; z++) {
                if (inRing(x, z)) {
                    boolean light = x * x + z * z == 100 && (x == 0 || z == 0);
                    plan.set(x, RING, z, light ? Material.GLOWSTONE : Material.NETHER_BRICK, 0);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) < 2 || Math.abs(z) < 2) {
                    plan.set(x, CROWN, z, Math.abs(x) == 2 || Math.abs(z) == 2 ? Material.NETHERRACK : Material.NETHER_BRICK, 0);
                }
            }
        }
        plan.set(0, CROWN, 0, Material.GLOWSTONE);
        four(plan, 2, CROWN + 1, 0, Material.GOLD_BLOCK, 0);
        return plan;
    }

    /** The island, its spawns and its plinths: the garden, grass over dirt and stone. */
    private static void island(CtfMaps.Plan plan) {
        Material[] materials = {Material.GRASS, Material.DIRT, Material.COBBLESTONE, Material.STONE};
        int[] data = {0, 0, 0, 5};
        for (int layer = 0; layer < LAYERS.length; layer++) {
            int radius = LAYERS[layer];
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (inDisc(x, z, radius)) {
                        // a few patches of coarse dirt in the grass, the same for the four starts
                        boolean coarse = layer == 0 && MapKit.unit(orbit(x, z)[0], FLOOR, orbit(x, z)[1], 91) < 0.12;
                        plan.set(x, FLOOR - layer, z, coarse ? Material.DIRT : materials[layer], coarse ? 1 : data[layer]);
                    }
                }
            }
        }
        // a ring of mossy stone bricks at the edge of the top
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (inDisc(x, z, RADIUS) && !inDisc(x, z, RADIUS - 1)) {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, 1);
                }
            }
        }
        // each spawn on a square of its colour
        for (TeamColor color : COLORS) {
            int[] at = spawnOf(color);
            plan.fill(at[0] - 1, FLOOR, at[1] - 1, at[0] + 1, FLOOR, at[1] + 1, Material.STAINED_CLAY, color.woolData());
        }
        // a plinth between each two spawns, 2 by 2, a block higher at its outer corner: a step to fight from
        for (int x = 4; x <= 5; x++) {
            for (int z = 4; z <= 5; z++) {
                four(plan, x, Y, z, Material.SMOOTH_BRICK, 1);
            }
        }
        four(plan, 5, Y + 1, 5, Material.MOSSY_COBBLESTONE, 0);
    }

    /**
     * The Spire: its column (mossy stone bricks in the garden, stone bricks over it, chiselled at the
     * height of each perch), its ledges and brackets, its platform jutting out.
     */
    private static void spire(CtfMaps.Plan plan) {
        for (int y = Y; y < SPIRE_TOP; y++) {
            plan.fill(-1, y, -1, 1, y, 1, Material.SMOOTH_BRICK, y == LEDGE || y == BRACKET ? 3 : y < OUTPOST ? 1 : 0);
        }
        for (int z = -1; z <= 1; z++) {
            four(plan, 2, LEDGE, z, Material.MOSSY_COBBLESTONE, 0);
        }
        four(plan, 2, BRACKET, 1, Material.STONE, 6);
        four(plan, 2, BRACKET, 2, Material.STONE, 6);
        four(plan, 1, BRACKET, 2, Material.STONE, 6);
        for (int x = -SPIRE_HALF; x <= SPIRE_HALF; x++) {
            for (int z = -SPIRE_HALF; z <= SPIRE_HALF; z++) {
                boolean edge = Math.abs(x) == SPIRE_HALF || Math.abs(z) == SPIRE_HALF;
                if (Math.abs(x) < SPIRE_HALF || Math.abs(z) < SPIRE_HALF) {
                    plan.set(x, SPIRE_TOP, z, edge ? Material.SMOOTH_BRICK : Material.STONE, edge ? 3 : 6);
                }
            }
        }
        plan.set(0, SPIRE_TOP, 0, Material.SEA_LANTERN);
    }

    /** The four outposts: a floor, two walls on the outer sides, a roof over the back corner. */
    private static void outposts(CtfMaps.Plan plan) {
        for (int x = OUTPOST_NEAR; x <= OUTPOST_FAR; x++) {
            for (int z = OUTPOST_NEAR; z <= OUTPOST_FAR; z++) {
                // stone bricks, a few cracked or mossy
                int data = (x + 2 * z) % 5 == 0 ? 2 : (x * z) % 7 == 0 ? 1 : 0;
                four(plan, x, OUTPOST, z, Material.SMOOTH_BRICK, data);
                if (x == OUTPOST_FAR || z == OUTPOST_FAR) {
                    four(plan, x, OUTPOST + 1, z, Material.SMOOTH_BRICK, 0);
                    four(plan, x, OUTPOST + 2, z, Material.SMOOTH_BRICK, 0);
                }
                if (x >= OUTPOST_FAR - 2 && z >= OUTPOST_FAR - 2) {
                    four(plan, x, OUTPOST + 3, z, Material.SMOOTH_BRICK, 3);
                }
            }
        }
        four(plan, OUTPOST_FAR - 1, OUTPOST, OUTPOST_FAR - 1, Material.SEA_LANTERN, 0);
    }

    /**
     * Sets this block and its three quarter turns around the middle ((x, z) to (-z, x)): the same for
     * the four starts.
     */
    static void four(CtfMaps.Plan plan, int x, int y, int z, Material material, int data) {
        plan.set(x, y, z, material, data);
        plan.set(-z, y, x, material, data);
        plan.set(-x, y, -z, material, data);
        plan.set(z, y, -x, material, data);
    }

    /** (x, z) turned onto the quarter of x > 0 and z >= 0 (the middle as it is): the same for its four turns. */
    static int[] orbit(int x, int z) {
        int[] at = {x, z};
        for (int i = 0; i < 4 && !(at[0] > 0 && at[1] >= 0) && !(at[0] == 0 && at[1] == 0); i++) {
            at = new int[] {-at[1], at[0]};
        }
        return at;
    }

    /** True if (x, z) is in the disc of this radius around the middle. */
    static boolean inDisc(int x, int z, int radius) {
        return x * x + z * z <= radius * radius + radius;
    }

    /** True if the Ring has a block at (x, z): between its two circles, but on the diagonals (its gaps). */
    static boolean inRing(int x, int z) {
        int distance = x * x + z * z;
        return distance >= RING_IN && distance <= RING_OUT && Math.abs(x - z) > 1 && Math.abs(x + z) > 1;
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

    /** The block (x, z) turned this many quarter turns around the middle, as {@link #four} turns them. */
    static int[] turned(int x, int z, int quarters) {
        int[] at = {x, z};
        for (int i = 0; i < ((quarters % 4) + 4) % 4; i++) {
            at = new int[] {-at[1], at[0]};
        }
        return at;
    }

    /** The quarter turns that take the red start onto the start of this colour (0 for red). */
    static int quarters(TeamColor color) {
        int[] red = spawnOf(TeamColor.RED);
        int[] want = spawnOf(color);
        for (int quarters = 0; quarters < 4; quarters++) {
            int[] at = turned(red[0], red[1], quarters);
            if (at[0] == want[0] && at[1] == want[1]) {
                return quarters;
            }
        }
        return 0;
    }

    /** True if a block at (x, z) is in the square where the players build. */
    static boolean inArena(int x, int z) {
        return Math.abs(x) <= ARENA && Math.abs(z) <= ARENA;
    }

    /** The points of the map: each spawn, facing the middle (the bed, forge and shop points on it: not used). */
    static void layout(BedwarsMap map) {
        for (TeamColor color : COLORS) {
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
        map.setSpectators(new MapPoint(0.5, CROWN + 10, 0.5, 0f, 70f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(FLOOR - 30);
        map.setEnabled(true);
    }
}
