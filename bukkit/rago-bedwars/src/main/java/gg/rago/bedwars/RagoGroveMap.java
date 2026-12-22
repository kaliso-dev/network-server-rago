package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A second map for Rising Void in the style of Minemen and Hypixel (Abel, 21/12: « crée des maps de
 * fou en t'inspirant de Minemen et Hypixel »), made by the plugin: Rago Grove, a giant tree on an
 * island over the void. It keeps the frame of {@link RisingVoidMap} that {@link RisingVoidGame} reads
 * (the floor at {@value #FLOOR}, the bottom layer at {@link RisingVoidMap#BOTTOM}, every block in the
 * arena, the four spawns on the axes at {@link RisingVoidMap#SPAWN} blocks, the same for each start
 * turned a quarter turn), so Rising Void can play it as it is; its structures are its own, stacked in
 * height so that each comes into play, then goes, as the void rises:
 * <ul>
 *   <li>The island: grass, ferns and flowers, a path of stone bricks round the trunk, thinner at each
 *       layer down, an underside of dirt, stone and moss. The roots of the tree run out on the
 *       diagonals, a step up to fight from (the plinths of the first map).</li>
 *   <li>The trunk in the middle, 3 by 3, buttresses at its foot, ladders on its faces to climb, glowing
 *       knots.</li>
 *   <li>Four boughs at {@value #BOUGH_ABOVE} blocks over the floor, out on the diagonals, a zigzag
 *       two blocks wide where a push sends you off, each to a treehouse in a corner (the outposts of
 *       the first map): a floor of spruce, a rail on its two outer sides, a roof of leaves at the back.</li>
 *   <li>Four branches at {@link #BRANCH}, out on the axes, a pad of leaves at their end.</li>
 *   <li>The canopy at {@link #CANOPY}: four domes of leaves on the diagonals, gaps of 3 blocks over the
 *       axes to bridge (the Ring of the first map).</li>
 *   <li>The crown at {@link #CROWN}, over the top of the trunk, with its four golden apples: the last of
 *       the map to go, and the highest.</li>
 *   <li>Twelve giant brown mushrooms in the void round the island, at three heights: knocked off, you
 *       place a block against one.</li>
 * </ul>
 * Nothing over the spawns: room to jump and to build up. The design is a choice of Claude, to set in
 * game with Abel. Played by the three modes of Rising Void and its cup, beside the first island (config.yml).
 */
final class RagoGroveMap {

    static final String WORLD = "RagoGrove";
    static final int FLOOR = RisingVoidMap.FLOOR;
    static final int Y = FLOOR + 1;
    static final int RADIUS = RisingVoidMap.RADIUS;
    /** The radius of each layer of the island, from its top down, the lower ones give or take the noise. */
    static final int[] LAYERS = RisingVoidMap.LAYERS;
    static final int BOTTOM = RisingVoidMap.BOTTOM;
    static final int ARENA = RisingVoidMap.ARENA;
    static final int BUILD_LIMIT = RisingVoidMap.BUILD_LIMIT;

    /** The boughs and the floors of the treehouses: this many blocks over the floor. */
    static final int BOUGH_ABOVE = 5;
    static final int BOUGH = FLOOR + BOUGH_ABOVE;
    /** The treehouses, from NEAR to FAR in x and z (and their quarter turns). */
    static final int HOUSE_NEAR = 11;
    static final int HOUSE_FAR = 15;
    /** The branches on the axes, from the trunk out to {@link #BRANCH_OUT}, their pad of leaves at the end. */
    static final int BRANCH = FLOOR + 10;
    static final int BRANCH_OUT = 6;
    /** The canopy: four domes of leaves, their middles on the diagonals this far out on each axis. */
    static final int CANOPY = FLOOR + 16;
    static final int DOME = 6;
    static final double DOME_RADIUS = 4.2;
    /** The trunk goes up to under the crown. */
    static final int CROWN = FLOOR + 22;
    /** The mushrooms in the void, (x, z, the height of the cap) in one quarter. */
    static final int[][] MUSHROOMS = {{16, 0, FLOOR + 2}, {15, 8, FLOOR + 4}, {8, 15, FLOOR}};
    /** The stems of the mushrooms go down to the bottom of the island: the void eats them with it. */
    static final int STEM_BOTTOM = BOTTOM;

    private static final long SEED = 0x6A0FE11L;
    private static final int PODZOL = 2;
    private static final int COARSE = 1;
    private static final int ANDESITE = 5;
    private static final int MOSSY = 1;
    private static final int CRACKED = 2;
    /** Logs with bark on all sides (the trunk, the roots, the boughs): spruce. */
    private static final int BARK = MapKit.SPRUCE | 12;
    /** The stem of a giant mushroom, its cap (cap on all sides). */
    private static final int STEM = 10;
    private static final int CAP = 14;
    /**
     * A ladder facing east (the trunk to the west of it). Ladders, not vines: vines grow on the random
     * ticks of the server, and a copy of the map is used again game after game.
     */
    static final int LADDER_EAST = 5;

    static final MapKit.Palette TOP = MapKit.Palette.of(Material.GRASS, 0, 10).and(Material.DIRT, PODZOL, 2);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.GRASS, 0, 3).and(Material.MOSSY_COBBLESTONE, 0, 2)
            .and(Material.COBBLESTONE, 0, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.DIRT, 0, 3).and(Material.DIRT, COARSE, 1);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, 0, 3).and(Material.MOSSY_COBBLESTONE, 0, 2)
            .and(Material.STONE, ANDESITE, 1);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.MOSSY_COBBLESTONE, 0, 2).and(Material.STONE, 0, 1);
    static final MapKit.Palette PATH = MapKit.Palette.of(Material.SMOOTH_BRICK, 0, 3).and(Material.SMOOTH_BRICK, MOSSY, 3)
            .and(Material.SMOOTH_BRICK, CRACKED, 1);
    /** The plants of the island: ferns and grass more than flowers (no red ones: red is a team). */
    static final MapKit.Palette UNDERGROWTH = MapKit.Palette.of(Material.LONG_GRASS, 2, 6).and(Material.LONG_GRASS, 1, 6)
            .and(Material.YELLOW_FLOWER, 0, 1).and(Material.RED_ROSE, 3, 1).and(Material.RED_ROSE, 8, 1);

    private RagoGroveMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        MapKit.Canvas c = new QuarterTurn(plan).canvas();
        island(c);
        trunk(c);
        boughs(c);
        ladders(c);
        branches(c);
        canopy(c);
        crown(c);
        mushrooms(c);
        undergrowth(c);
        for (TeamColor color : RisingVoidMap.COLORS) {
            int[] at = RisingVoidMap.spawnOf(color);
            plan.fill(at[0] - 1, FLOOR, at[1] - 1, at[0] + 1, FLOOR, at[1] + 1, Material.STAINED_CLAY, color.woolData());
        }
        return plan;
    }

    /** True if (x, z) is on the island's layer of this radius: the top a disc, the layers under it ragged. */
    static boolean onLayer(int x, int z, int layer) {
        int radius = LAYERS[layer];
        if (layer == 0) {
            return RisingVoidMap.inDisc(x, z, radius);
        }
        double ragged = radius + (MapKit.noise(x, z, 3.0, SEED + layer) * 2 - 1) * 1.2;
        return x * x + z * z <= ragged * ragged + ragged;
    }

    /** The island: its layers, its rim, its path round the trunk. */
    private static void island(MapKit.Canvas c) {
        for (int layer = 0; layer < LAYERS.length; layer++) {
            MapKit.Palette palette = layer == 0 ? TOP : layer == 1 ? SOIL : layer == 2 ? ROCK : TIP;
            int r = LAYERS[layer] + 2;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    // under each block of a layer, the layer under it: nothing overhangs the void below the top
                    if (onLayer(x, z, layer) && (layer == 0 || onLayer(x, z, layer - 1))) {
                        palette.put(c, x, FLOOR - layer, z, SEED + layer);
                    }
                }
            }
        }
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int far = x * x + z * z;
                if (onLayer(x, z, 0) && !RisingVoidMap.inDisc(x, z, RADIUS - 1)) {
                    RIM.put(c, x, FLOOR, z, SEED + 5);
                } else if (far >= 20 && far <= 30) {
                    PATH.put(c, x, FLOOR, z, SEED + 6);
                }
            }
        }
    }

    /**
     * The trunk (its north quarter; the rest the same turned): 3 by 3 from the floor up to under the
     * crown, glowing knots, a buttress on each face, vines on each face either side of it, the roots
     * out on the diagonals.
     */
    private static void trunk(MapKit.Canvas c) {
        MapKit.fill(c, -1, Y, -1, 1, CROWN - 1, 1, Material.LOG, BARK);
        for (int y : new int[] {Y + 3, BRANCH - 2, CANOPY - 1}) {
            c.set(1, y, 0, Material.GLOWSTONE, 0);
        }
        MapKit.fill(c, 2, Y, 0, 2, Y + 1, 0, Material.LOG, BARK);
        c.set(3, Y, 0, Material.LOG, BARK);
        // a root: from the trunk out on the diagonal, a block higher by the trunk
        int[][] root = {{2, 1}, {2, 2}, {3, 2}, {3, 3}, {4, 3}, {4, 4}, {5, 4}, {5, 5}, {6, 5}};
        for (int i = 0; i < root.length; i++) {
            c.set(root[i][0], Y, root[i][1], Material.LOG, BARK);
            if (i < 3) {
                c.set(root[i][0], Y + 1, root[i][1], Material.LOG, BARK);
            }
        }
    }

    /** The bough of the north-east (the others the same turned): a zigzag out on the diagonal to the treehouse. */
    static int[][] bough() {
        int[][] blocks = new int[2 * (HOUSE_NEAR - 2) + 1][];
        blocks[0] = new int[] {2, 1};
        int i = 1;
        for (int k = 2; k < HOUSE_NEAR; k++) {
            blocks[i++] = new int[] {k, k};
            blocks[i++] = new int[] {k + 1, k};
        }
        return blocks;
    }

    /** The boughs and their treehouses: the floor, the rail on the outer sides, the posts, the roof at the back. */
    private static void boughs(MapKit.Canvas c) {
        for (int[] at : bough()) {
            c.set(at[0], BOUGH, -at[1], Material.LOG, BARK);
        }
        for (int x = HOUSE_NEAR; x <= HOUSE_FAR; x++) {
            for (int z = HOUSE_NEAR; z <= HOUSE_FAR; z++) {
                c.set(x, BOUGH, -z, Material.WOOD, MapKit.SPRUCE);
                boolean outer = x == HOUSE_FAR || z == HOUSE_FAR;
                boolean post = (x == HOUSE_FAR || x == HOUSE_FAR - 2) && (z == HOUSE_FAR || z == HOUSE_FAR - 2) && outer;
                if (post) {
                    MapKit.fill(c, x, BOUGH + 1, -z, x, BOUGH + 2, -z, Material.LOG, MapKit.SPRUCE);
                } else if (outer) {
                    c.set(x, BOUGH + 1, -z, Material.SPRUCE_FENCE, 0);
                }
                if (x >= HOUSE_FAR - 2 && z >= HOUSE_FAR - 2) {
                    c.set(x, BOUGH + 3, -z, Material.LEAVES, MapKit.OAK | MapKit.NO_DECAY);
                }
            }
        }
        c.set(HOUSE_FAR - 1, BOUGH, -(HOUSE_FAR - 1), Material.GLOWSTONE, 0);
        c.set(HOUSE_FAR - 1, BOUGH + 4, -(HOUSE_FAR - 1), Material.LEAVES, MapKit.OAK | MapKit.NO_DECAY);
    }

    /**
     * The ladders on the trunk, either side of the buttress of each face: from the island up to the
     * branch on one side, from the bough that passes it up to the branch on the other.
     */
    private static void ladders(MapKit.Canvas c) {
        for (int y = Y + 2; y < BRANCH; y++) {
            c.set(2, y, 1, Material.LADDER, LADDER_EAST);
            if (y > BOUGH) {
                c.set(2, y, -1, Material.LADDER, LADDER_EAST);
            }
        }
    }

    /** The branch of the east (the others the same turned): logs lying out on the axis, a pad of leaves at the end. */
    private static void branches(MapKit.Canvas c) {
        for (int x = 2; x <= BRANCH_OUT; x++) {
            c.set(x, BRANCH, 0, Material.LOG, MapKit.SPRUCE | MapKit.LOG_X);
        }
        for (int x = BRANCH_OUT - 1; x <= BRANCH_OUT + 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (MapKit.empty(c, x, BRANCH, z)) {
                    c.set(x, BRANCH, z, Material.LEAVES, MapKit.SPRUCE | MapKit.NO_DECAY);
                }
            }
        }
        c.set(BRANCH_OUT, BRANCH + 1, 0, Material.LEAVES, MapKit.SPRUCE | MapKit.NO_DECAY);
    }

    /** True if (x, z) is under the dome of the north-east at this many blocks over the canopy's floor. */
    static boolean inDome(int x, int z, int up) {
        double r = up == 0 ? DOME_RADIUS : up == 1 ? 3.1 : 1.6;
        int dx = x - DOME;
        int dz = z + DOME;
        return dx * dx + dz * dz <= r * r;
    }

    /** The canopy: four domes of leaves on the diagonals, each held by a limb from the trunk, a light in each. */
    private static void canopy(MapKit.Canvas c) {
        int[][] limb = {{2, -1, 0}, {2, -2, 0}, {3, -2, 0}, {3, -3, 0}, {3, -3, 1}, {4, -3, 1}, {4, -4, 1}, {4, -4, 2},
            {5, -4, 2}, {5, -5, 2}, {5, -5, 3}};
        for (int[] at : limb) {
            c.set(at[0], CANOPY - 4 + at[2], at[1], Material.LOG, BARK);
        }
        for (int up = 0; up <= 2; up++) {
            for (int x = DOME - 5; x <= DOME + 5; x++) {
                for (int z = -DOME - 5; z <= -DOME + 5; z++) {
                    boolean hole = up == 0 && !inDome(x, z, 1) && MapKit.unit(x, CANOPY, z, SEED + 30) < 0.12;
                    if (inDome(x, z, up) && !hole) {
                        c.set(x, CANOPY + up, z, Material.LEAVES, MapKit.OAK | MapKit.NO_DECAY);
                    }
                }
            }
        }
        c.set(DOME, CANOPY, -DOME, Material.GLOWSTONE, 0);
        c.set(DOME - 1, CANOPY - 1, -DOME, Material.LOG, BARK);
        c.set(DOME, CANOPY - 1, -DOME + 1, Material.LEAVES, MapKit.OAK | MapKit.NO_DECAY);
    }

    /** The crown: leaves round the top of the trunk, a platform over it, a light in its middle, four golden apples. */
    private static void crown(MapKit.Canvas c) {
        for (int y = CROWN - 3; y < CROWN; y++) {
            double r = y == CROWN - 3 ? 3.2 : y == CROWN - 2 ? 2.6 : 2.0;
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    if (x * x + z * z <= r * r && MapKit.empty(c, x, y, z)) {
                        c.set(x, y, z, Material.LEAVES, MapKit.OAK | MapKit.NO_DECAY);
                    }
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) < 2 || Math.abs(z) < 2) {
                    c.set(x, CROWN, z, Material.LEAVES, MapKit.OAK | MapKit.NO_DECAY);
                }
            }
        }
        c.set(0, CROWN, 0, Material.GLOWSTONE, 0);
        c.set(2, CROWN + 1, 0, Material.GOLD_BLOCK, 0);
    }

    /** The giant mushrooms in the void: a stem from the bottom of the island up, a cap of five blocks on it, its middle higher. */
    private static void mushrooms(MapKit.Canvas c) {
        for (int[] m : MUSHROOMS) {
            MapKit.fill(c, m[0], STEM_BOTTOM, m[1], m[0], m[2] - 1, m[1], Material.HUGE_MUSHROOM_1, STEM);
            c.set(m[0], m[2], m[1], Material.HUGE_MUSHROOM_1, CAP);
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                c.set(m[0] + d[0], m[2], m[1] + d[1], Material.HUGE_MUSHROOM_1, CAP);
            }
            c.set(m[0], m[2] + 1, m[1], Material.HUGE_MUSHROOM_1, CAP);
        }
    }

    /** Where the plants keep off: the spawns and round them, the path, the roots. */
    static boolean clear(int x, int z) {
        for (TeamColor color : RisingVoidMap.COLORS) {
            int[] at = RisingVoidMap.spawnOf(color);
            if (Math.abs(x - at[0]) <= 2 && Math.abs(z - at[1]) <= 2) {
                return true;
            }
        }
        return Math.abs(x) <= 3 && Math.abs(z) <= 3;
    }

    /** Ferns, grass, flowers and a few bushes on the island. */
    private static void undergrowth(MapKit.Canvas c) {
        MapKit.bush(c, 10, Y, -4, 1.3, Material.LEAVES, MapKit.OAK, SEED + 40);
        MapKit.bush(c, 4, Y, -10, 1.1, Material.LEAVES, MapKit.SPRUCE, SEED + 41);
        MapKit.Shape top = new MapKit.Shape() {
            @Override
            public double inside(int x, int z) {
                return RisingVoidMap.inDisc(x, z, RADIUS - 1) ? RADIUS + 0.5 - Math.sqrt(x * x + z * z) : -1;
            }

            @Override
            public int[] box() {
                return new int[] {-RADIUS, -RADIUS, RADIUS, RADIUS};
            }
        };
        MapKit.plants(c, top, Y, 0.3, UNDERGROWTH, RagoGroveMap::clear, SEED + 42, Material.GRASS, Material.DIRT);
    }

    /** The points of the map: those of {@link RisingVoidMap}, the same spawns on the same axes. */
    static void layout(BedwarsMap map) {
        RisingVoidMap.layout(map);
    }
}
