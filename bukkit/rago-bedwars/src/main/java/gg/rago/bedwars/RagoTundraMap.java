package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A map of Bed Fight in the style of Minemen and Hypixel, made by the plugin (the plan of 21/12): Rago
 * Tundra, two snowy camps over the void across a spire of ice, the south side the north one turned
 * half a turn round the middle block ({@link HalfTurn}). The measures of the bases are those of
 * {@link RagoSakuraMap} (the beds {@value #BEDS_APART} blocks apart, a bridge of {@value #LANE_GAP}
 * blocks of air to the middle); the middle is round, the flanks are ice floes nearer the middle.
 *
 * <ul>
 * <li>each camp: snow on a deep underside of stone veined with ice, icicles of packed ice under it
 * (ice only where nobody walks); the spawn at the back on the team's wool, facing the middle; the bed
 * in front of it on the team's clay, in a defense of spruce planks and end stone the game frees
 * ({@link Defense#free}); a lane of stone each side of the defense to the front; a gate of spruce at
 * the front; snowy spruces at the back corners; spikes of ice on the sides; lamps;</li>
 * <li>the middle, Frost Spire: {@value #LANE_GAP} blocks of air from each camp; a spire of packed ice
 * eleven blocks high, two small ones beside it (cover), lights of sea lantern in the floor;</li>
 * <li>the flanks, an ice floe with its spruce each side of each camp: a way round, by shorter
 * bridges.</li>
 * </ul>
 * No piece is a jump from another. Near the beds, from their height up, no block a game frees but the
 * defense itself. The design is a choice of Claude, to set in game with Abel.
 */
final class RagoTundraMap {

    static final String WORLD = "RagoTundra";
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    static final int HALF = 11;
    static final int BACK = 36;
    static final int FRONT = 15;
    static final int SPAWN = 30;
    static final int BED = 23;
    static final int BEDS_APART = 2 * BED;
    static final int GENERATOR = 32;
    /** The middle: an ellipse this many blocks out across the map, and along it. */
    static final double MID_RX = 7.5;
    static final double MID_RZ = 4.2;
    /** The flanks: their middles this far each side of the middle line, this far from the middle. */
    static final int FLANK_X = 15;
    static final int FLANK_Z = 8;
    /** The top of the spire. */
    static final int SPIRE = FLOOR + 11;
    static final int MIN_GAP = 5;
    static final int LANE_GAP = 10;
    /** The pieces at the height of the floor: two camps, the middle, four floes. */
    static final int PIECES = 2 + 1 + 4;
    static final int BUILD_ABOVE = 17;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    static final int VOID_Y = FLOOR - 24;

    private static final long SEED = 0x7D0A1CEL;
    private static final int ANDESITE = 5;
    private static final int POLISHED_ANDESITE = 6;

    static final MapKit.Palette TOP = MapKit.Palette.of(Material.SNOW_BLOCK, 0, 12).and(Material.STONE, ANDESITE, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.SNOW_BLOCK, 0, 4).and(Material.STONE, 0, 2)
            .and(Material.COBBLESTONE, 0, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.DIRT, 0, 2).and(Material.STONE, 0, 1);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, 0, 5).and(Material.STONE, ANDESITE, 3)
            .and(Material.COBBLESTONE, 0, 1).and(Material.PACKED_ICE, 0, 1);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.PACKED_ICE, 0, 3).and(Material.STONE, ANDESITE, 1);
    /** The paths: cobblestone, polished andesite and stone bricks. */
    static final MapKit.Palette PATH = MapKit.Palette.of(Material.COBBLESTONE, 0, 3).and(Material.STONE, POLISHED_ANDESITE, 3)
            .and(Material.SMOOTH_BRICK, 0, 2);
    static final MapKit.Palette ICE = MapKit.Palette.of(Material.PACKED_ICE, 0);

    private RagoTundraMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        camp(map, c);
        middle(c);
        floe(c, FLANK_X);
        floe(c, -FLANK_X);
        return plan;
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(TOP).edge(RIM).soil(SOIL, 1).rock(ROCK).tip(TIP);
    }

    /** The camp's ways (the north one), kept clear of decor: the lanes, the front, round the defense and the spawn. */
    static boolean way(int x, int z) {
        boolean lanes = Math.abs(x) >= 3 && Math.abs(x) <= 5 && z <= -FRONT && z >= -SPAWN - 2;
        boolean front = Math.abs(x) <= 5 && z <= -FRONT && z >= -BED + 3;
        boolean round = Math.abs(x) <= 5 && z <= -BED + 4 && z >= -SPAWN - 3;
        return lanes || front || round;
    }

    /** The north camp's footprint: a rectangle with round corners, a round back. */
    static MapKit.Shape campShape() {
        return MapKit.union(MapKit.rect(-HALF, -BACK + 4, HALF, -FRONT, 4), MapKit.ellipse(0, -BACK + 4, 7, 3, 0.6, SEED + 21));
    }

    /**
     * A camp (the north one, the south one the same turned): the island; the paths; the team's wool
     * under the spawn, its clay under the defense; the gate; the spruces, the spikes of ice, the lamps.
     */
    private static void camp(HalfTurn map, MapKit.Canvas c) {
        MapKit.Shape shape = campShape();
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
        map.defense(-BED, Y, MapKit.SPRUCE);
        gate(c, -FRONT - 1);
        for (int side : new int[] {-1, 1}) {
            MapKit.spruce(c, side * 9, Y, -SPAWN, 7, true, SEED + 40 + side);
            MapKit.spike(c, side * 10, Y, -BED + 2, 6, 1.4, SEED + 45 + side, ICE);
            MapKit.spike(c, side * 9, Y, -BED - 3, 3, 1.0, SEED + 47 + side, ICE);
            lamp(c, side * 7, -FRONT - 3);
            lamp(c, side * 4, -BACK + 2);
            MapKit.boulder(c, side * 6, FLOOR, -SPAWN + 2, 1.5, 1.1, 1.3, ROCK, SEED + 49 + side);
        }
    }

    /** A gate of spruce over the front at this z: two posts, a beam of planks across them, a slab roof wider. */
    private static void gate(MapKit.Canvas c, int z) {
        for (int x : new int[] {-3, 3}) {
            MapKit.fill(c, x, Y, z, x, Y + 3, z, Material.LOG, MapKit.SPRUCE);
        }
        MapKit.fill(c, -2, Y + 3, z, 2, Y + 3, z, Material.WOOD, MapKit.SPRUCE);
        MapKit.fill(c, -4, Y + 4, z, 4, Y + 4, z, Material.WOOD_STEP, MapKit.SPRUCE);
        c.set(0, Y + 3, z, Material.GLOWSTONE, 0);
    }

    /** A lamp standing on the floor at (x, z): two spruce fences, the light, a spruce slab over it. */
    private static void lamp(MapKit.Canvas c, int x, int z) {
        c.set(x, Y, z, Material.SPRUCE_FENCE, 0);
        c.set(x, Y + 1, z, Material.SPRUCE_FENCE, 0);
        c.set(x, Y + 2, z, Material.GLOWSTONE, 0);
        c.set(x, Y + 3, z, Material.WOOD_STEP, MapKit.SPRUCE);
    }

    /**
     * Frost Spire in the middle: its island; a ring of sea lanterns in the floor; the spire of packed ice,
     * two small ones beside it (cover).
     */
    private static void middle(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.ellipse(0, 0, MID_RX, MID_RZ, 0, SEED + 60);
        island(2).depth(11, 1.6).build(c, shape, FLOOR);
        for (int x = -4; x <= 4; x++) {
            for (int z = -3; z <= 3; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far >= 2.6 && far < 3.6) {
                    c.set(x, FLOOR, z, Material.SEA_LANTERN, 0);
                } else if (far < 2.6) {
                    PATH.put(c, x, FLOOR, z, SEED + 61);
                }
            }
        }
        MapKit.spike(c, 0, Y, 0, SPIRE - FLOOR, 2.2, SEED + 62, ICE);
        MapKit.spike(c, 5, Y, 2, 4, 1.1, SEED + 63, ICE);
    }

    /** An ice floe at (x, {@code -FLANK_Z}): snow on rock and ice, a small snowy spruce. */
    private static void floe(MapKit.Canvas c, int x) {
        MapKit.Shape shape = MapKit.ellipse(x, -FLANK_Z, 2.4, 2.4, 0, SEED + 90 + x);
        island(3 + x).depth(8, 1.9).build(c, shape, FLOOR);
        MapKit.spruce(c, x, Y, -FLANK_Z, 5, true, SEED + 95 + x);
    }

    /**
     * The points of the map: red in the north camp, blue in the south one; each spawn at the back,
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
