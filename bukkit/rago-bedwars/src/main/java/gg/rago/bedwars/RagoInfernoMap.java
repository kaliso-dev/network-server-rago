package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A map of Bed Fight in the style of Minemen and Hypixel, made by the plugin (the plan of 21/12): Rago
 * Inferno, two outposts of the Nether over the void across a fortress tower, the south side the north
 * one turned half a turn round the middle block ({@link HalfTurn}). The measures of the bases are those
 * of {@link RagoSakuraMap} (the beds {@value #BEDS_APART} blocks apart, a bridge of {@value #LANE_GAP}
 * blocks of air to the middle); the flanks are two islands of basalt on the middle line.
 *
 * <ul>
 * <li>each outpost: netherrack on a deep underside of netherrack, quartz ore and soul sand, drips of
 * glowstone under it; the spawn at the back on the team's wool, facing the middle; the bed in front of
 * it on the team's clay, in a defense of dark oak planks and end stone the game frees
 * ({@link Defense#free}); a path of nether bricks each side of the defense to the front; a gate of
 * quartz pillars at the front; columns of basalt (coal and andesite) at the back corners, spikes of
 * netherrack tipped with glowstone on the sides, lamps of nether brick fence;</li>
 * <li>the middle, the Fortress: {@value #LANE_GAP} blocks of air from each outpost; a tower of nether
 * bricks banded with quartz, eleven blocks high, glowstone on its top, stairs round its foot; four low
 * pillars round it (cover); no room inside;</li>
 * <li>the flanks, an island of basalt each end of the middle line: a way round, by shorter bridges.</li>
 * </ul>
 * No fire, no lava, no block that falls. No piece is a jump from another. Near the beds, from their
 * height up, no block a game frees but the defense itself. The design is a choice of Claude, to set in
 * game with Abel.
 */
final class RagoInfernoMap {

    static final String WORLD = "RagoInferno";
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
    static final int MID_X = 7;
    static final int MID_Z = 4;
    /** The islands of basalt: their middles this far out on the middle line. */
    static final int FLANK_X = 18;
    /** The glowstone on the top of the tower. */
    static final int TOWER_TOP = FLOOR + 11;
    static final int MIN_GAP = 5;
    static final int LANE_GAP = 10;
    /** The pieces at the height of the floor: two outposts, the middle, two islands of basalt. */
    static final int PIECES = 2 + 1 + 2;
    static final int BUILD_ABOVE = 17;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    static final int VOID_Y = FLOOR - 24;

    private static final long SEED = 0x1F3E2A0L;
    private static final int ANDESITE = 5;
    private static final int CHISELED_QUARTZ = 1;
    private static final int QUARTZ_PILLAR = 2;
    private static final int NETHER_BRICK_SLAB = 6;

    static final MapKit.Palette TOP = MapKit.Palette.of(Material.NETHERRACK, 0, 12).and(Material.QUARTZ_ORE, 0, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.NETHERRACK, 0, 3).and(Material.NETHER_BRICK, 0, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.NETHERRACK, 0);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.NETHERRACK, 0, 6).and(Material.QUARTZ_ORE, 0, 1)
            .and(Material.SOUL_SAND, 0, 1).and(Material.COAL_BLOCK, 0, 1);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.GLOWSTONE, 0, 2).and(Material.NETHERRACK, 0, 1);
    /** The paths: nether bricks, a few blocks of basalt. */
    static final MapKit.Palette PATH = MapKit.Palette.of(Material.NETHER_BRICK, 0, 6).and(Material.COAL_BLOCK, 0, 1);
    /** Basalt: coal and andesite. */
    static final MapKit.Palette BASALT = MapKit.Palette.of(Material.COAL_BLOCK, 0, 3).and(Material.STONE, ANDESITE, 1);
    static final MapKit.Palette NETHERRACK = MapKit.Palette.of(Material.NETHERRACK, 0);

    private RagoInfernoMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        outpost(map, c);
        middle(map, c);
        flank(c);
        return plan;
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(TOP).edge(RIM).soil(SOIL, 1).rock(ROCK).tip(TIP);
    }

    /** The outpost's ways (the north one), kept clear of decor: the lanes, the front, round the defense and the spawn. */
    static boolean way(int x, int z) {
        boolean lanes = Math.abs(x) >= 3 && Math.abs(x) <= 5 && z <= -FRONT && z >= -SPAWN - 2;
        boolean front = Math.abs(x) <= 5 && z <= -FRONT && z >= -BED + 3;
        boolean round = Math.abs(x) <= 5 && z <= -BED + 4 && z >= -SPAWN - 3;
        return lanes || front || round;
    }

    /** The north outpost's footprint: a rectangle with round corners, a round back. */
    static MapKit.Shape outpostShape() {
        return MapKit.union(MapKit.rect(-HALF, -BACK + 4, HALF, -FRONT, 4), MapKit.ellipse(0, -BACK + 4, 7, 3, 0.6, SEED + 21));
    }

    /**
     * An outpost (the north one, the south one the same turned): the island; the paths; the team's
     * wool under the spawn, its clay under the defense; the gate; the basalt, the spikes, the lamps.
     */
    private static void outpost(HalfTurn map, MapKit.Canvas c) {
        MapKit.Shape shape = outpostShape();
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
        gate(c, -FRONT - 1);
        for (int side : new int[] {-1, 1}) {
            basalt(c, side * 9, -SPAWN, 6, SEED + 40 + side);
            spire(c, side * 10, -BED + 2, 6, 1.5, SEED + 45 + side);
            spire(c, side * 9, -BED - 3, 3, 1.0, SEED + 47 + side);
            lamp(c, side * 7, -FRONT - 3);
            lamp(c, side * 4, -BACK + 2);
            MapKit.boulder(c, side * 6, FLOOR, -SPAWN + 2, 1.5, 1.1, 1.3, BASALT, SEED + 49 + side);
        }
    }

    /**
     * A gate over the front at this z: two pillars of quartz, a lintel of nether bricks across them with
     * a block of chiseled quartz in its middle, a roof of nether brick slabs a block wider each side.
     * Players walk under it.
     */
    private static void gate(MapKit.Canvas c, int z) {
        for (int x : new int[] {-3, 3}) {
            MapKit.fill(c, x, Y, z, x, Y + 2, z, Material.QUARTZ_BLOCK, QUARTZ_PILLAR);
        }
        MapKit.fill(c, -3, Y + 3, z, 3, Y + 3, z, Material.NETHER_BRICK, 0);
        c.set(0, Y + 3, z, Material.QUARTZ_BLOCK, CHISELED_QUARTZ);
        MapKit.fill(c, -4, Y + 4, z, 4, Y + 4, z, Material.STEP, NETHER_BRICK_SLAB);
    }

    /**
     * A cluster of basalt columns round (x, z): nine columns, the middle one {@code tallest} blocks
     * high, the others lower, each its own height.
     */
    private static void basalt(MapKit.Canvas c, int x, int z, int tallest, long seed) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int h = dx == 0 && dz == 0 ? tallest : 1 + MapKit.hash(x + dx, 0, z + dz, seed) % (tallest - 1);
                for (int k = 0; k < h; k++) {
                    BASALT.put(c, x + dx, Y + k, z + dz, seed + k);
                }
            }
        }
    }

    /** A spike of netherrack at (x, z), this high and this wide at its foot, a block of glowstone on its point. */
    private static void spire(MapKit.Canvas c, int x, int z, int height, double radius, long seed) {
        MapKit.spike(c, x, Y, z, height, radius, seed, NETHERRACK);
        c.set(x, Y + height, z, Material.GLOWSTONE, 0);
    }

    /** A lamp standing on the floor at (x, z): two nether brick fences, the light, a nether brick slab over it. */
    private static void lamp(MapKit.Canvas c, int x, int z) {
        c.set(x, Y, z, Material.NETHER_FENCE, 0);
        c.set(x, Y + 1, z, Material.NETHER_FENCE, 0);
        c.set(x, Y + 2, z, Material.GLOWSTONE, 0);
        c.set(x, Y + 3, z, Material.STEP, NETHER_BRICK_SLAB);
    }

    /**
     * The Fortress in the middle: its island, a floor of nether bricks; the tower, three blocks wide,
     * of nether bricks with two bands of chiseled quartz and windows of glowstone, stairs of nether brick
     * round its foot, fences on its corners and glowstone on its top; four low pillars round it.
     */
    private static void middle(HalfTurn map, MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.rect(-MID_X, -MID_Z, MID_X, MID_Z, 2);
        island(2).depth(11, 1.6).build(c, shape, FLOOR);
        for (int x = -MID_X + 1; x <= MID_X - 1; x++) {
            for (int z = -MID_Z + 1; z <= MID_Z - 1; z++) {
                PATH.put(c, x, FLOOR, z, SEED + 61);
            }
        }
        for (int y = Y; y < TOWER_TOP; y++) {
            boolean band = y == Y + 4 || y == Y + 8;
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    boolean outer = x != 0 || z != 0;
                    c.set(x, y, z, band && outer ? Material.QUARTZ_BLOCK : Material.NETHER_BRICK,
                            band && outer ? CHISELED_QUARTZ : 0);
                }
            }
        }
        for (int[] d : new int[][] {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
            c.set(d[0], Y + 6, d[1], Material.GLOWSTONE, 0);
        }
        // the stairs round the foot of the tower, going up to it; nether bricks at the corners
        map.set(-2, Y, 0, Material.NETHER_BRICK_STAIRS, 0);
        map.set(0, Y, -2, Material.NETHER_BRICK_STAIRS, 2);
        for (int d = -1; d <= 1; d += 2) {
            map.set(-2, Y, d, Material.NETHER_BRICK_STAIRS, 0);
            map.set(d, Y, -2, Material.NETHER_BRICK_STAIRS, 2);
        }
        for (int x : new int[] {-2, 2}) {
            for (int z : new int[] {-2, 2}) {
                c.set(x, Y, z, Material.NETHER_BRICK, 0);
            }
        }
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {-1, 1}) {
                c.set(x, TOWER_TOP, z, Material.NETHER_FENCE, 0);
            }
        }
        c.set(0, TOWER_TOP, 0, Material.GLOWSTONE, 0);
        for (int x : new int[] {-5, 5}) {
            for (int z : new int[] {-2, 2}) {
                MapKit.fill(c, x, Y, z, x, Y + 1, z, Material.NETHER_BRICK, 0);
                c.set(x, Y + 2, z, Material.NETHER_FENCE, 0);
                c.set(x, Y + 3, z, Material.GLOWSTONE, 0);
            }
        }
    }

    /** The island of basalt east of the middle (the west one the same turned): columns of basalt, a spike of netherrack. */
    private static void flank(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.ellipse(FLANK_X, 0, 3.0, 4.0, 0.3, SEED + 90);
        island(3).depth(9, 1.9).build(c, shape, FLOOR);
        basalt(c, FLANK_X, -1, 7, SEED + 91);
        c.set(FLANK_X, Y + 7, -1, Material.GLOWSTONE, 0);
        spire(c, FLANK_X - 1, 3, 3, 1.0, SEED + 93);
    }

    /**
     * The points of the map: red in the north outpost, blue in the south one; each spawn at the back,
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
