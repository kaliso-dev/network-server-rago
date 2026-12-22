package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A map of Bed Fight in the style of Minemen and Hypixel, made by the plugin (the plan of 21/12): Rago
 * Mesa, two plateaus of a desert canyon over the void across a rock arch, the south side the north
 * one turned half a turn round the middle block ({@link HalfTurn}). The measures of the bases are those
 * of {@link RagoSakuraMap} (the beds {@value #BEDS_APART} blocks apart, a bridge of {@value #LANE_GAP}
 * blocks of air to the middle); the middle is another: long across the map, a rock island at each end.
 *
 * <ul>
 * <li>each plateau: coarse dirt and clay on a deep underside in the stripes of a canyon (orange,
 * yellow, white, brown clay); the spawn at the back on the team's wool, facing the middle; the bed in
 * front of it on the team's clay, in a defense of acacia planks and end stone the game frees
 * ({@link Defense#free}); a lane of sandstone each side of the defense to the front; two pillars of
 * sandstone at the front; an acacia at each back corner; rock spires (hoodoos) on the sides; dead
 * bushes;</li>
 * <li>the middle, Arch Rock: {@value #LANE_GAP} blocks of air from each plateau; a rock arch across the
 * map over the lane (a way under it, high ground on it);</li>
 * <li>the ends of the middle line, a rock island each with its spire, {@value #MIN_GAP} blocks of air
 * from the middle: a way round, out of the lane.</li>
 * </ul>
 * No piece is a jump from another. Near the beds, from their height up, no block a game frees but the
 * defense itself. The design is a choice of Claude, to set in game with Abel.
 */
final class RagoMesaMap {

    static final String WORLD = "RagoMesa";
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    static final int HALF = 11;
    static final int BACK = 36;
    static final int FRONT = 15;
    static final int SPAWN = 30;
    static final int BED = 23;
    static final int BEDS_APART = 2 * BED;
    static final int GENERATOR = 32;
    /** The middle: this many blocks each side of the middle across the map, and along it. */
    static final int MID_X = 9;
    static final int MID_Z = 4;
    /** The rock islands at the ends of the middle line: their middles this far from the middle of the map. */
    static final int END_X = 18;
    /** The arch: its legs this far each side of the middle, its top this high. */
    static final int LEG_X = 6;
    static final int ARCH_TOP = FLOOR + 10;
    static final int MIN_GAP = 5;
    static final int LANE_GAP = 10;
    /** The pieces at the height of the floor: two plateaus, the middle, the two rock islands. */
    static final int PIECES = 2 + 1 + 2;
    static final int BUILD_ABOVE = 17;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    static final int VOID_Y = FLOOR - 24;

    private static final long SEED = 0x3E5A0C1L;
    /** The data of a few blocks: coarse dirt; the clay of the stripes; sandstone (chiseled, smooth); acacia. */
    private static final int COARSE = 1;
    private static final int WHITE = 0;
    private static final int ORANGE = 1;
    private static final int YELLOW = 4;
    private static final int LIGHT_GRAY = 8;
    private static final int BROWN = 12;
    private static final int CHISELED = 1;
    private static final int SMOOTH = 2;
    private static final int ACACIA = 0;

    static final MapKit.Palette TOP = MapKit.Palette.of(Material.DIRT, COARSE, 6).and(Material.HARD_CLAY, 0, 2)
            .and(Material.STAINED_CLAY, ORANGE, 2).and(Material.RED_SANDSTONE, 0, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.HARD_CLAY, 0, 3).and(Material.STAINED_CLAY, ORANGE, 2)
            .and(Material.DIRT, COARSE, 2);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.STAINED_CLAY, ORANGE, 3).and(Material.HARD_CLAY, 0, 2);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.STAINED_CLAY, BROWN, 2).and(Material.HARD_CLAY, 0, 1);
    /** The stripes of the canyon, by height. */
    static final MapKit.Palette[] STRATA = {MapKit.Palette.of(Material.STAINED_CLAY, ORANGE),
        MapKit.Palette.of(Material.HARD_CLAY, 0), MapKit.Palette.of(Material.STAINED_CLAY, YELLOW),
        MapKit.Palette.of(Material.HARD_CLAY, 0), MapKit.Palette.of(Material.STAINED_CLAY, WHITE),
        MapKit.Palette.of(Material.STAINED_CLAY, ORANGE), MapKit.Palette.of(Material.STAINED_CLAY, BROWN),
        MapKit.Palette.of(Material.STAINED_CLAY, LIGHT_GRAY), MapKit.Palette.of(Material.STAINED_CLAY, ORANGE)};
    /** The paths: smooth sandstone with plain and chiseled. */
    static final MapKit.Palette PATH = MapKit.Palette.of(Material.SANDSTONE, SMOOTH, 6).and(Material.SANDSTONE, 0, 2)
            .and(Material.SANDSTONE, CHISELED, 1);
    static final MapKit.Palette DESERT = MapKit.Palette.of(Material.DEAD_BUSH, 0);

    private RagoMesaMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        plateau(map, c);
        middle(c);
        end(c);
        return plan;
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(TOP).edge(RIM).soil(SOIL, 1).strata(STRATA).tip(TIP);
    }

    /** The plateau's ways (the north one), kept clear of decor: the lanes, the front, round the defense and the spawn. */
    static boolean way(int x, int z) {
        boolean lanes = Math.abs(x) >= 3 && Math.abs(x) <= 5 && z <= -FRONT && z >= -SPAWN - 2;
        boolean front = Math.abs(x) <= 5 && z <= -FRONT && z >= -BED + 3;
        boolean round = Math.abs(x) <= 5 && z <= -BED + 4 && z >= -SPAWN - 3;
        return lanes || front || round;
    }

    /** The north plateau's footprint: a rectangle with cut corners, ragged by the noise, a round back. */
    static MapKit.Shape plateauShape() {
        return MapKit.union(MapKit.rect(-HALF, -BACK + 4, HALF, -FRONT, 3), MapKit.ellipse(0, -BACK + 4, 9, 3, 0.6, SEED + 21));
    }

    /**
     * A plateau (the north one, the south one the same turned): the island; the paths; the team's wool
     * under the spawn, its clay under the defense; the pillars at the front; the acacias, the spires,
     * the dead bushes.
     */
    private static void plateau(HalfTurn map, MapKit.Canvas c) {
        MapKit.Shape shape = plateauShape();
        island(1).depth(12, 1.3).build(c, shape, FLOOR);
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
        map.defense(-BED, Y, MapKit.ACACIA);
        for (int side : new int[] {-1, 1}) {
            pillar(c, side * 7, -FRONT - 1);
            acacia(c, side * 8, -SPAWN + 1, side, SEED + 40 + side);
            MapKit.spike(c, side * 9, Y, -BED + 1, 7, 1.7, SEED + 45 + side, STRATA);
            MapKit.spike(c, side * 10, Y, -BED - 4, 4, 1.2, SEED + 47 + side, STRATA);
            MapKit.boulder(c, side * 3, FLOOR, -BACK + 2, 1.4, 1.0, 1.2, TIP, SEED + 49 + side);
        }
        MapKit.plants(c, shape, Y, 0.12, DESERT, RagoMesaMap::wayOrNearBed, SEED + 60, Material.DIRT, Material.HARD_CLAY,
                Material.STAINED_CLAY);
    }

    /** Off limits for the plants: the ways, and round the bed. */
    private static boolean wayOrNearBed(int x, int z) {
        return way(x, z) || (Math.abs(x) <= 6 && Math.abs(z + BED) <= 6);
    }

    /** A pillar of sandstone standing on the floor at (x, z): chiseled at its foot, a light on top under a slab. */
    private static void pillar(MapKit.Canvas c, int x, int z) {
        c.set(x, Y, z, Material.SANDSTONE, CHISELED);
        c.set(x, Y + 1, z, Material.SANDSTONE, SMOOTH);
        c.set(x, Y + 2, z, Material.SANDSTONE, SMOOTH);
        c.set(x, Y + 3, z, Material.GLOWSTONE, 0);
        c.set(x, Y + 4, z, Material.STONE_SLAB2, 0);
    }

    /**
     * An acacia from the floor at (x, z): a trunk that leans out once (towards {@code side}, away from
     * the lanes), a flat canopy over it and a smaller one on top.
     */
    private static void acacia(MapKit.Canvas c, int x, int z, int side, long seed) {
        MapKit.fill(c, x, Y, z, x, Y + 2, z, Material.LOG_2, ACACIA);
        c.set(x + side, Y + 2, z, Material.LOG_2, ACACIA | MapKit.LOG_X);
        MapKit.fill(c, x + side, Y + 3, z, x + side, Y + 4, z, Material.LOG_2, ACACIA);
        int cx = x + side;
        canopy(c, cx, Y + 5, z, 2.8, seed);
        canopy(c, cx, Y + 6, z, 1.6, seed + 1);
    }

    private static void canopy(MapKit.Canvas c, int x, int y, int z, double radius, long seed) {
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz <= radius * radius - MapKit.unit(x + dx, y, z + dz, seed) * 1.2
                        && MapKit.empty(c, x + dx, y, z + dz)) {
                    c.set(x + dx, y, z + dz, Material.LEAVES_2, ACACIA | MapKit.NO_DECAY);
                }
            }
        }
        c.set(x, y - 1, z, Material.LOG_2, ACACIA);
    }

    /**
     * Arch Rock in the middle: its island; a path across; the arch (two legs of the canyon's stripes
     * and the span over them, across the map, the lane under it); dead bushes.
     */
    private static void middle(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.rect(-MID_X, -MID_Z, MID_X, MID_Z, 3);
        island(2).depth(11, 1.6).build(c, shape, FLOOR);
        for (int i = -MID_Z + 1; i <= MID_Z - 1; i++) {
            for (int x = -2; x <= 2; x++) {
                PATH.put(c, x, FLOOR, i, SEED + 70);
            }
        }
        for (int x = LEG_X; x <= LEG_X + 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = Y; y <= ARCH_TOP; y++) {
                    STRATA[Math.floorMod(y, STRATA.length)].put(c, x, y, z, SEED + 72);
                }
            }
        }
        for (int x = -LEG_X + 1; x < LEG_X; x++) {
            int under = Math.abs(x) >= LEG_X - 1 ? ARCH_TOP - 3 : Math.abs(x) >= LEG_X - 3 ? ARCH_TOP - 2 : ARCH_TOP - 1;
            for (int z = -1; z <= 1; z++) {
                for (int y = under; y <= ARCH_TOP; y++) {
                    STRATA[Math.floorMod(y, STRATA.length)].put(c, x, y, z, SEED + 73);
                }
            }
        }
        MapKit.plants(c, shape, Y, 0.12, DESERT, (x, z) -> Math.abs(x) <= 5, SEED + 82, Material.DIRT, Material.HARD_CLAY,
                Material.STAINED_CLAY);
    }

    /** The rock island at the east end of the middle line (the west one the same turned), its spire. */
    private static void end(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.ellipse(END_X, 0, 2.8, 2.8, 0, SEED + 90);
        island(3).depth(9, 1.8).build(c, shape, FLOOR);
        MapKit.spike(c, END_X, Y, 0, 8, 2.0, SEED + 91, STRATA);
        MapKit.plants(c, shape, Y, 0.25, DESERT, null, SEED + 92, Material.DIRT, Material.HARD_CLAY, Material.STAINED_CLAY);
    }

    /**
     * The points of the map: red on the north plateau, blue on the south one; each spawn at the back,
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
