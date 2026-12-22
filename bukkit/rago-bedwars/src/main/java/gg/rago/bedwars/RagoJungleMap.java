package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A map of Bed Fight in the style of Minemen and Hypixel, made by the plugin (the plan of 21/12): Rago
 * Jungle, two clearings of a jungle over the void across a stepped temple, the south side the north one
 * turned half a turn round the middle block ({@link HalfTurn}). The measures of the bases are those of
 * {@link RagoSakuraMap} (the beds {@value #BEDS_APART} blocks apart, a bridge of {@value #LANE_GAP}
 * blocks of air to the middle); the middle is a temple to climb by its sides, the flanks two long ruins.
 *
 * <ul>
 * <li>each clearing: grass and podzol on a deep underside of stone and mossy cobblestone; the spawn at
 * the back on the team's wool, facing the middle; the bed in front of it on the team's clay, in a
 * defense of jungle planks and end stone the game frees ({@link Defense#free}); a path of mossy stone
 * bricks each side of the defense to the front; a gateway of stone bricks at the front; tall jungle
 * trees at the back corners, smaller ones on the sides, bushes, ferns, broken columns and lamps;</li>
 * <li>the middle, the Temple: {@value #LANE_GAP} blocks of air from each clearing; a pyramid of mossy
 * stone bricks in steps of one block on its east and west sides (they climb), walls of two blocks
 * facing the bases (cover), a shrine on its top under a roof of slabs, a block of gold over it;</li>
 * <li>the flanks, a long island of ruins each side of the middle: a way round, by a bridge of five
 * blocks from the middle.</li>
 * </ul>
 * No piece is a jump from another. Near the beds, from their height up, no block a game frees but the
 * defense itself. The design is a choice of Claude, to set in game with Abel.
 */
final class RagoJungleMap {

    static final String WORLD = "RagoJungle";
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    static final int HALF = 11;
    static final int BACK = 36;
    static final int FRONT = 15;
    static final int SPAWN = 30;
    static final int BED = 23;
    static final int BEDS_APART = 2 * BED;
    static final int GENERATOR = 32;
    /** The middle: this many blocks out across the map, and along it. */
    static final int MID_X = 8;
    static final int MID_Z = 4;
    /** The ruins each side: from this x out to that one, this far along the map each way. */
    static final int RUIN_X1 = 14;
    static final int RUIN_X2 = 19;
    static final int RUIN_Z = 6;
    /** The block of gold on the temple's roof. */
    static final int TEMPLE_TOP = FLOOR + 9;
    static final int MIN_GAP = 5;
    static final int LANE_GAP = 10;
    /** The pieces at the height of the floor: two clearings, the middle, two ruins. */
    static final int PIECES = 2 + 1 + 2;
    static final int BUILD_ABOVE = 17;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    static final int VOID_Y = FLOOR - 24;

    private static final long SEED = 0x1A6E7E3L;
    private static final int COARSE = 1;
    private static final int PODZOL = 2;
    private static final int MOSSY = 1;
    private static final int CRACKED = 2;
    private static final int CHISELED = 3;
    private static final int STONE_BRICK_SLAB = 5;

    static final MapKit.Palette TOP = MapKit.Palette.of(Material.GRASS, 0, 10).and(Material.DIRT, PODZOL, 2)
            .and(Material.DIRT, COARSE, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.GRASS, 0, 4).and(Material.MOSSY_COBBLESTONE, 0, 2)
            .and(Material.COBBLESTONE, 0, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.DIRT, 0, 3).and(Material.DIRT, COARSE, 1);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, 0, 4).and(Material.MOSSY_COBBLESTONE, 0, 2)
            .and(Material.COBBLESTONE, 0, 2);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.MOSSY_COBBLESTONE, 0, 2).and(Material.STONE, 0, 1);
    /** The paths: mossy, plain and cracked stone bricks. */
    static final MapKit.Palette PATH = MapKit.Palette.of(Material.SMOOTH_BRICK, MOSSY, 4).and(Material.SMOOTH_BRICK, 0, 2)
            .and(Material.SMOOTH_BRICK, CRACKED, 2);
    /** The temple and the ruins: more moss. */
    static final MapKit.Palette RUIN = MapKit.Palette.of(Material.SMOOTH_BRICK, MOSSY, 5).and(Material.SMOOTH_BRICK, 0, 3)
            .and(Material.SMOOTH_BRICK, CRACKED, 2);
    /** The plants of the jungle floor: ferns and grass, a few flowers (no red, no blue: the teams). */
    static final MapKit.Palette UNDERGROWTH = MapKit.Palette.of(Material.LONG_GRASS, 2, 7).and(Material.LONG_GRASS, 1, 6)
            .and(Material.YELLOW_FLOWER, 0, 1).and(Material.RED_ROSE, 3, 1).and(Material.RED_ROSE, 8, 1);

    private RagoJungleMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        clearing(map, c);
        middle(c);
        ruins(c);
        return plan;
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(TOP).edge(RIM).soil(SOIL, 2).rock(ROCK).tip(TIP);
    }

    /** The clearing's ways (the north one), kept clear of decor: the lanes, the front, round the defense and the spawn. */
    static boolean way(int x, int z) {
        boolean lanes = Math.abs(x) >= 3 && Math.abs(x) <= 5 && z <= -FRONT && z >= -SPAWN - 2;
        boolean front = Math.abs(x) <= 5 && z <= -FRONT && z >= -BED + 3;
        boolean round = Math.abs(x) <= 5 && z <= -BED + 4 && z >= -SPAWN - 3;
        return lanes || front || round;
    }

    /** Off limits for the plants: the ways, and round the bed. */
    private static boolean wayOrNearBed(int x, int z) {
        return way(x, z) || (Math.abs(x) <= 6 && Math.abs(z + BED) <= 6);
    }

    /** The north clearing's footprint: a rectangle with round corners, a round back. */
    static MapKit.Shape clearingShape() {
        return MapKit.union(MapKit.rect(-HALF, -BACK + 4, HALF, -FRONT, 4), MapKit.ellipse(0, -BACK + 4, 8, 3, 0.6, SEED + 21));
    }

    /**
     * A clearing (the north one, the south one the same turned): the island; the paths; the team's
     * wool under the spawn, its clay under the defense; the gateway; the trees, bushes, columns, lamps
     * and ferns.
     */
    private static void clearing(HalfTurn map, MapKit.Canvas c) {
        MapKit.Shape shape = clearingShape();
        island(1).depth(12, 1.35).build(c, shape, FLOOR);
        int[] box = shape.box();
        for (int x = box[0]; x <= box[2]; x++) {
            for (int z = box[1]; z <= box[3]; z++) {
                if (way(x, z) && shape.inside(x, z) > 0) {
                    PATH.put(c, x, FLOOR, z, SEED + 31);
                }
            }
        }
        map.teamFill(-1, FLOOR, 1 - SPAWN, 1, FLOOR, -1 - SPAWN, Material.WOOL, TeamColor.RED.woolData(),
                TeamColor.BLUE.woolData());
        map.teamFill(-2, FLOOR, -BED - 2, 2, FLOOR, 3 - BED, Material.STAINED_CLAY, TeamColor.RED.woolData(),
                TeamColor.BLUE.woolData());
        map.defense(-BED, Y, MapKit.JUNGLE);
        gateway(c, -FRONT - 1);
        for (int side : new int[] {-1, 1}) {
            MapKit.tree(c, side * 9, Y, -SPAWN, 8, 3.4, Material.LOG, MapKit.JUNGLE, Material.LEAVES, MapKit.JUNGLE, null, 0,
                    SEED + 40 + side);
            MapKit.tree(c, side * 10, Y, -BED + 2, 6, 2.4, Material.LOG, MapKit.JUNGLE, Material.LEAVES, MapKit.JUNGLE, null, 0,
                    SEED + 42 + side);
            jungleBush(c, side * 8, -FRONT - 3, SEED + 44 + side);
            jungleBush(c, side * 10, -BED - 4, SEED + 46 + side);
            column(c, side * 6, -BACK + 3, 4);
            column(c, side * 8, -BED - 1, 2);
            lamp(c, side * 6, -FRONT - 1);
            lamp(c, side * 4, -BACK + 2);
            c.set(side * 7, Y, -SPAWN + 3, Material.MELON_BLOCK, 0);
        }
        MapKit.plants(c, shape, Y, 0.3, UNDERGROWTH, RagoJungleMap::wayOrNearBed, SEED + 60, Material.GRASS, Material.DIRT);
    }

    /**
     * A gateway of stone bricks over the front at this z: two posts, chiseled at their foot, a lintel
     * across them with a chiseled block in its middle, a roof of slabs a block wider each side, a tuft of
     * leaves at each end. Players walk under it.
     */
    private static void gateway(MapKit.Canvas c, int z) {
        for (int x : new int[] {-3, 3}) {
            c.set(x, Y, z, Material.SMOOTH_BRICK, CHISELED);
            MapKit.fill(c, x, Y + 1, z, x, Y + 2, z, Material.SMOOTH_BRICK, MOSSY);
        }
        MapKit.fill(c, -3, Y + 3, z, 3, Y + 3, z, Material.SMOOTH_BRICK, 0);
        c.set(0, Y + 3, z, Material.SMOOTH_BRICK, CHISELED);
        MapKit.fill(c, -4, Y + 4, z, 4, Y + 4, z, Material.STEP, STONE_BRICK_SLAB);
        for (int x : new int[] {-4, 4}) {
            c.set(x, Y + 3, z, Material.LEAVES, MapKit.JUNGLE | MapKit.NO_DECAY);
        }
    }

    /** A bush of the jungle at (x, z): a stump of jungle log, oak leaves round it. */
    private static void jungleBush(MapKit.Canvas c, int x, int z, long seed) {
        c.set(x, Y, z, Material.LOG, MapKit.JUNGLE);
        MapKit.bush(c, x, Y, z, 1.7, Material.LEAVES, MapKit.OAK, seed);
    }

    /** A broken column of the old temple at (x, z), this many blocks high: chiseled at its foot, cracked at its top. */
    private static void column(MapKit.Canvas c, int x, int z, int height) {
        c.set(x, Y, z, Material.SMOOTH_BRICK, CHISELED);
        for (int h = 1; h < height; h++) {
            c.set(x, Y + h, z, Material.SMOOTH_BRICK, h == height - 1 ? CRACKED : MOSSY);
        }
    }

    /** A lamp standing on the floor at (x, z): a post of mossy wall, the light, a slab over it. */
    private static void lamp(MapKit.Canvas c, int x, int z) {
        c.set(x, Y, z, Material.COBBLE_WALL, 1);
        c.set(x, Y + 1, z, Material.COBBLE_WALL, 1);
        c.set(x, Y + 2, z, Material.GLOWSTONE, 0);
        c.set(x, Y + 3, z, Material.STEP, STONE_BRICK_SLAB);
    }

    /**
     * The Temple in the middle: its island; a pyramid of mossy stone bricks, each layer a block higher
     * and a block narrower east and west (steps to climb), two layers the same along the map (walls
     * facing the bases); glyphs of chiseled bricks and lights in the walls; on its top a shrine of four
     * posts under a roof of slabs, a light under the roof, a block of gold over it; two jungle trees.
     */
    private static void middle(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.rect(-MID_X, -MID_Z, MID_X, MID_Z, 2);
        island(2).depth(11, 1.6).build(c, shape, FLOOR);
        for (int x = -MID_X + 1; x <= MID_X - 1; x++) {
            for (int z = -MID_Z + 1; z <= MID_Z - 1; z++) {
                PATH.put(c, x, FLOOR, z, SEED + 61);
            }
        }
        int[][] layers = {{6, 3}, {5, 3}, {4, 2}, {3, 2}, {2, 1}};
        for (int i = 0; i < layers.length; i++) {
            int y = Y + i;
            for (int x = -layers[i][0]; x <= layers[i][0]; x++) {
                for (int z = -layers[i][1]; z <= layers[i][1]; z++) {
                    RUIN.put(c, x, y, z, SEED + 62 + i);
                }
            }
        }
        for (int x : new int[] {-3, 0, 3}) {
            c.set(x, Y + 1, -3, Material.SMOOTH_BRICK, CHISELED);
        }
        c.set(-1, Y + 3, -2, Material.GLOWSTONE, 0);
        c.set(1, Y + 3, -2, Material.GLOWSTONE, 0);
        int top = Y + layers.length;
        for (int x : new int[] {-2, 2}) {
            for (int z : new int[] {-1, 1}) {
                MapKit.fill(c, x, top, z, x, top + 1, z, Material.SMOOTH_BRICK, CHISELED);
            }
        }
        MapKit.fill(c, -2, top + 2, -1, 2, top + 2, 1, Material.STEP, STONE_BRICK_SLAB);
        c.set(0, top + 1, 0, Material.GLOWSTONE, 0);
        c.set(0, top + 2, 0, Material.SMOOTH_BRICK, CHISELED);
        c.set(0, TEMPLE_TOP, 0, Material.GOLD_BLOCK, 0);
        MapKit.tree(c, 7, Y, -3, 5, 2.2, Material.LOG, MapKit.JUNGLE, Material.LEAVES, MapKit.JUNGLE, null, 0, SEED + 70);
        MapKit.plants(c, shape, Y, 0.25, UNDERGROWTH, (x, z) -> Math.abs(z) <= 1, SEED + 72);
    }

    /**
     * The ruins east of the middle (the west ones the same turned): a long island, a fallen column
     * along it, two broken columns standing, a bush of the jungle, ferns.
     */
    private static void ruins(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.rect(RUIN_X1, -RUIN_Z, RUIN_X2, RUIN_Z, 2);
        island(3).depth(9, 1.8).build(c, shape, FLOOR);
        for (int z = -2; z <= 1; z++) {
            c.set(17, Y, z, Material.SMOOTH_BRICK, z == -2 ? CHISELED : MOSSY);
        }
        column(c, 16, -4, 4);
        column(c, 18, 4, 3);
        jungleBush(c, 15, 3, SEED + 80);
        MapKit.tree(c, 18, Y, -4, 5, 2.2, Material.LOG, MapKit.JUNGLE, Material.LEAVES, MapKit.JUNGLE, null, 0, SEED + 82);
        MapKit.plants(c, shape, Y, 0.3, UNDERGROWTH, null, SEED + 84, Material.GRASS, Material.DIRT);
    }

    /**
     * The points of the map: red in the north clearing, blue in the south one; each spawn at the back,
     * facing the middle; each bed point on the foot of its bed; each generator point behind the spawn
     * (Bed Fight has none: the shop point on the spawn, no shop).
     */
    static void layout(BedwarsMap map) {
        HalfTurn.teams(map, BED, SPAWN, GENERATOR, Y);
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
