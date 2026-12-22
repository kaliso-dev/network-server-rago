package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A map of Bed Fight in the style of Minemen and Hypixel (Abel, 21/12: « crée des maps de fou en
 * t'inspirant de Minemen et Hypixel »), made by the plugin: Rago Sakura, two Japanese gardens over the
 * void across a pagoda, the south side the north one turned half a turn round the middle block
 * ({@link HalfTurn}). The measures are those of the Bed Fight maps players know, as on Rago Arsenal:
 * a base of about twenty blocks a side, the beds {@value #BEDS_APART} blocks apart, a bridge of
 * {@value #LANE_GAP} blocks of air to the middle.
 *
 * <p>What makes it a map of Hypixel's style rather than slabs over the void: each island has a deep
 * underside of soil and rock tapering to drips ({@link MapKit.Island}); the floors are textured (grass
 * with a little coarse dirt, paths of three stones); a palette of a few blocks with its accents (dark
 * oak, white quartz, pink blossoms); a landmark in the middle seen from both bases (the pagoda); the
 * decor round the edges and off the ways (cherry trees, stone lanterns, bushes, flowers), never on the
 * lanes nor near the beds.
 *
 * <ul>
 * <li>each garden: the spawn at the back on the team's wool, facing the middle; the bed in front of it
 * on the team's clay, in a defense of dark oak planks and end stone the game frees ({@link Defense#free});
 * a lane of stone each side of the defense to the front; a torii over the front; a cherry tree at each
 * back corner; stone lanterns; bushes beside the defense (cover);</li>
 * <li>the middle, Pagoda Isle: {@value #LANE_GAP} blocks of air from each garden; a pagoda of two roofs
 * on four posts, open underneath (a way through, cover from above);</li>
 * <li>the flanks, a little island with its cherry tree each side of each garden: a way round, by
 * shorter bridges.</li>
 * </ul>
 * No piece is a jump from another ({@value #MIN_GAP} blocks of air at least). Near the beds, from their
 * height up, no block a game frees but the defense itself. The design is a choice of Claude, to set in
 * game with Abel.
 */
final class RagoSakuraMap {

    static final String WORLD = "RagoSakura";
    /** The top of the islands: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** Each garden goes this many blocks each side of the middle line. */
    static final int HALF = 11;
    /** The furthest block of the map from the middle, on each axis; the front of each garden. */
    static final int BACK = 36;
    static final int FRONT = 15;
    /** The spawn of each garden, this far from the middle of the map. */
    static final int SPAWN = 30;
    /** The foot of each bed, this far from the middle of the map; its head one block nearer. */
    static final int BED = 23;
    static final int BEDS_APART = 2 * BED;
    /** The point of each team's generator (none in Bed Fight): behind the spawn. */
    static final int GENERATOR = 32;
    /** The middle island: this many blocks each side of the middle across the map, and along it. */
    static final int MID_X = 7;
    static final int MID_Z = 4;
    /** The flank islands: their middles this far each side of the middle line, this far from the middle. */
    static final int FLANK_X = 16;
    static final int FLANK_Z = 6;
    /** The pagoda: its two roofs this high, the top of its spire. */
    static final int ROOF_1 = FLOOR + 5;
    static final int ROOF_2 = FLOOR + 9;
    static final int SPIRE = FLOOR + 12;
    /** The gaps of the map, in blocks of air: none a plain jump, the lane a bridge's. */
    static final int MIN_GAP = 5;
    static final int LANE_GAP = 10;
    /** The pieces at the height of the floor: two gardens, the middle, four flanks. */
    static final int PIECES = 2 + 1 + 4;
    /** No block higher than this many blocks over the floor. */
    static final int BUILD_ABOVE = 17;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 24;

    private static final long SEED = 0x5A4B0A1L;
    /** The data of a few blocks: andesite (polished), stone bricks (mossy, cracked, chiseled), coarse dirt, slabs. */
    private static final int ANDESITE = 5;
    private static final int POLISHED_ANDESITE = 6;
    private static final int MOSSY = 1;
    private static final int CRACKED = 2;
    private static final int CHISELED = 3;
    private static final int COARSE = 1;
    private static final int BRICK_SLAB = 5;
    private static final int CHISELED_QUARTZ = 1;
    /** Wool and clay: the blossoms (pink, magenta, white). */
    private static final int PINK = 6;
    private static final int MAGENTA = 2;
    private static final int WHITE = 0;

    static final MapKit.Palette GRASS = MapKit.Palette.of(Material.GRASS, 0, 14).and(Material.DIRT, COARSE, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.GRASS, 0, 6).and(Material.DIRT, COARSE, 2)
            .and(Material.MOSSY_COBBLESTONE, 0, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.DIRT, 0, 6).and(Material.DIRT, COARSE, 2);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, 0, 6).and(Material.STONE, ANDESITE, 3)
            .and(Material.COBBLESTONE, 0, 2);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.COBBLESTONE, 0, 3).and(Material.MOSSY_COBBLESTONE, 0, 2)
            .and(Material.STONE, ANDESITE, 1);
    /** The paths: polished andesite with a few stone bricks, mossy and cracked. */
    static final MapKit.Palette PATH = MapKit.Palette.of(Material.STONE, POLISHED_ANDESITE, 6).and(Material.SMOOTH_BRICK, 0, 2)
            .and(Material.SMOOTH_BRICK, MOSSY, 1).and(Material.SMOOTH_BRICK, CRACKED, 1);
    static final MapKit.Palette BLOSSOM = MapKit.Palette.of(Material.WOOL, PINK, 5).and(Material.STAINED_CLAY, PINK, 1)
            .and(Material.WOOL, MAGENTA, 1).and(Material.WOOL, WHITE, 1);
    /** The share of a cherry tree's canopy in blossom. */
    static final double BLOOM = 0.62;

    private RagoSakuraMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        garden(map, c);
        middle(c);
        flank(c, FLANK_X);
        flank(c, -FLANK_X);
        return plan;
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(GRASS).edge(RIM).soil(SOIL, 2).rock(ROCK).tip(TIP);
    }

    /** The garden's ways (the north one), kept clear of decor: the lanes, the front, round the defense and the spawn. */
    static boolean way(int x, int z) {
        boolean lanes = Math.abs(x) >= 3 && Math.abs(x) <= 5 && z <= -FRONT && z >= -SPAWN - 2;
        boolean front = Math.abs(x) <= 5 && z <= -FRONT && z >= -BED + 3;
        boolean round = Math.abs(x) <= 5 && z <= -BED + 4 && z >= -SPAWN - 3;
        return lanes || front || round;
    }

    /** The north garden's footprint: a rectangle with round corners, a round back behind the spawn. */
    static MapKit.Shape gardenShape() {
        return MapKit.union(MapKit.rect(-HALF, -BACK + 4, HALF, -FRONT, 4), MapKit.ellipse(0, -BACK + 4, 8, 3, 0.6, SEED + 21));
    }

    /**
     * A garden (the north one, the south one the same turned): the island; the paths; the team's wool
     * under the spawn, its clay under the defense; the torii; the trees, lanterns, bushes and flowers.
     */
    private static void garden(HalfTurn map, MapKit.Canvas c) {
        MapKit.Shape shape = gardenShape();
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
        map.defense(-BED, Y, MapKit.DARK_OAK);
        torii(c, -FRONT - 1);
        for (int side : new int[] {-1, 1}) {
            MapKit.tree(c, side * 8, Y, -SPAWN, 5, 3.3, Material.LOG_2, 1, Material.LEAVES, MapKit.OAK, BLOSSOM, BLOOM,
                    SEED + 40 + side);
            lantern(c, side * 7, -FRONT - 3);
            lantern(c, side * 8, -BED - 2);
            lantern(c, side * 4, -BACK + 2);
            MapKit.bush(c, side * 7, Y, -BED + 2, 1.6, Material.LEAVES, MapKit.OAK, SEED + 50 + side);
            MapKit.bush(c, side * 10, Y, -BED - 5, 1.4, Material.LEAVES, MapKit.BIRCH, SEED + 52 + side);
        }
        MapKit.plants(c, shape, Y, 0.22, MapKit.MEADOW, RagoSakuraMap::wayOrNearBed, SEED + 60);
    }

    /** Off limits for the plants: the ways, and round the bed. */
    private static boolean wayOrNearBed(int x, int z) {
        return way(x, z) || (Math.abs(x) <= 6 && Math.abs(z + BED) <= 6);
    }

    /**
     * A torii over the front at this z: two posts of dark oak, a beam of dark oak planks across them,
     * the black top beam (coal) over it a block wider each side, a plaque of quartz. Players walk under it.
     */
    private static void torii(MapKit.Canvas c, int z) {
        for (int x : new int[] {-3, 3}) {
            MapKit.fill(c, x, Y, z, x, Y + 3, z, Material.LOG_2, 1);
        }
        MapKit.fill(c, -2, Y + 3, z, 2, Y + 3, z, Material.WOOD, MapKit.DARK_OAK);
        MapKit.fill(c, -4, Y + 4, z, 4, Y + 4, z, Material.COAL_BLOCK, 0);
        c.set(0, Y + 3, z, Material.QUARTZ_BLOCK, CHISELED_QUARTZ);
    }

    /** A stone lantern standing on the floor at (x, z): stone bricks, a wall post, the light, a slab over it. */
    private static void lantern(MapKit.Canvas c, int x, int z) {
        c.set(x, Y, z, Material.SMOOTH_BRICK, 0);
        c.set(x, Y + 1, z, Material.COBBLE_WALL, 0);
        c.set(x, Y + 2, z, Material.GLOWSTONE, 0);
        c.set(x, Y + 3, z, Material.STEP, BRICK_SLAB);
    }

    /**
     * Pagoda Isle in the middle: its island; a cross of paths; the pagoda (four posts of dark oak on a
     * floor of stone bricks, open underneath; a roof of dark oak; an upper floor of white walls; a
     * second roof; a spire); lanterns and a bush round it.
     */
    private static void middle(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.rect(-MID_X, -MID_Z, MID_X, MID_Z, 3);
        island(2).depth(11, 1.6).build(c, shape, FLOOR);
        for (int i = -MID_X + 1; i <= MID_X - 1; i++) {
            PATH.put(c, i, FLOOR, 0, SEED + 70);
        }
        for (int i = -MID_Z + 1; i <= MID_Z - 1; i++) {
            PATH.put(c, 0, FLOOR, i, SEED + 71);
        }
        MapKit.fill(c, -2, FLOOR, -2, 2, FLOOR, 2, Material.SMOOTH_BRICK, 0);
        c.set(0, FLOOR, 0, Material.SMOOTH_BRICK, CHISELED);
        for (int x : new int[] {-2, 2}) {
            for (int z : new int[] {-2, 2}) {
                MapKit.fill(c, x, Y, z, x, ROOF_1 - 1, z, Material.LOG_2, 1);
            }
        }
        roof(c, ROOF_1, 2);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = ROOF_1 + 2; y < ROOF_2; y++) {
                    if (x != 0 && z != 0) {
                        c.set(x, y, z, Material.LOG_2, 1);
                    } else if (x != 0 || z != 0) {
                        c.set(x, y, z, Material.QUARTZ_BLOCK, 0);
                    } else {
                        c.set(x, y, z, Material.GLOWSTONE, 0);
                    }
                }
            }
        }
        roof(c, ROOF_2, 1);
        c.set(0, SPIRE - 1, 0, Material.NETHER_FENCE, 0);
        c.set(0, SPIRE, 0, Material.GOLD_BLOCK, 0);
        lantern(c, MID_X - 1, 2);
        lantern(c, -MID_X + 1, 2);
        MapKit.bush(c, MID_X - 2, Y, -2, 1.3, Material.LEAVES, MapKit.OAK, SEED + 80);
        MapKit.plants(c, shape, Y, 0.18, MapKit.MEADOW, (x, z) -> Math.abs(x) <= 5 || Math.abs(z) <= 1, SEED + 82);
    }

    /**
     * A roof at this height over {@code r} blocks each side of the middle: planks, and dark oak stairs
     * round them a block out going up to the middle (the eaves); on them a block up, planks a block in
     * and a ring of stairs.
     */
    private static void roof(MapKit.Canvas c, int y, int r) {
        MapKit.fill(c, -r, y, -r, r, y, r, Material.WOOD, MapKit.DARK_OAK);
        ring(c, y, r + 1);
        if (r > 1) {
            MapKit.fill(c, 1 - r, y + 1, 1 - r, r - 1, y + 1, r - 1, Material.WOOD, MapKit.DARK_OAK);
        } else {
            c.set(0, y + 1, 0, Material.WOOD, MapKit.DARK_OAK);
        }
        ring(c, y + 1, r);
    }

    /** A ring of dark oak stairs {@code e} blocks out from the middle at this height, each going up to the middle. */
    private static void ring(MapKit.Canvas c, int y, int e) {
        for (int i = -e; i <= e; i++) {
            c.set(i, y, -e, Material.DARK_OAK_STAIRS, 2);
            c.set(i, y, e, Material.DARK_OAK_STAIRS, 3);
            if (Math.abs(i) < e) {
                c.set(-e, y, i, Material.DARK_OAK_STAIRS, 0);
                c.set(e, y, i, Material.DARK_OAK_STAIRS, 1);
            }
        }
    }

    /** A flank island at (x, {@code -FLANK_Z}): grass on soil and rock, a small cherry tree, flowers. */
    private static void flank(MapKit.Canvas c, int x) {
        MapKit.Shape shape = MapKit.ellipse(x, -FLANK_Z, 2.6, 2.6, 0, SEED + 90 + x);
        island(3 + x).depth(8, 1.9).build(c, shape, FLOOR);
        MapKit.tree(c, x, Y, -FLANK_Z, 4, 2.2, Material.LOG_2, 1, Material.LEAVES, MapKit.OAK, BLOSSOM, BLOOM,
                SEED + 95 + x);
        MapKit.plants(c, shape, Y, 0.3, MapKit.MEADOW, null, SEED + 99 + x);
    }

    /**
     * The points of the map: red in the north garden, blue in the south one; each spawn at the back of
     * its garden, facing the middle; each bed point on the foot of its bed; each generator point behind
     * the spawn (Bed Fight has none: the shop point on the spawn, no shop).
     */
    static void layout(BedwarsMap map) {
        HalfTurn.teams(map, BED, SPAWN, GENERATOR, Y);
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
