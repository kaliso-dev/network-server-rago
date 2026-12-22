package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The second map of Pick &amp; Ban Bed Fight, an original map made by the plugin the first time a mode
 * plays it: Rago Reef, two atolls of sandstone and prismarine over the void across a lighthouse, the
 * south side the north one turned half a turn round the middle block ({@link HalfTurn}). The atolls
 * have the measures of {@link RagoArsenalMap}'s bastions (the beds as far apart, the spawns, the
 * defense), the rest plays otherwise: a narrow middle with the highest ground of the map, and a
 * ring of rocks round it, the long way round.
 *
 * <p>Made so that each item of the draft has its use:
 * <ul>
 * <li>the middle lane, a bridge of {@value #LANE_GAP} blocks of air from each atoll to the lighthouse's
 * disc: the way of the blocks, the pearls and the Grapple Rod;</li>
 * <li>the ring of the flanks: from each atoll a shoal ({@value #MIN_GAP} blocks of air), from the shoal
 * the disc ({@value #MIN_GAP}) or a coral spire ({@value #MIN_GAP}), from the spire the spire of the
 * other side ({@value #CORAL_GAP}): gaps wider than a jump, a Wind Charge each, open to the void;</li>
 * <li>the highest ground: the cap of the lighthouse, {@value #CAP_ABOVE} blocks over the disc, up with a
 * Launch Pad from the open floor each side of it, a Grapple Rod or blocks; under its edge a ring of
 * covered ground round the column;</li>
 * <li>anchors for the Grapple Rod: the coral spires, the tallest of the map, and the lighthouse, each
 * within its reach of the front of the atolls;</li>
 * <li>cover for the Smoke Bomb and the Decoy: the column of the lighthouse, the coral heads on the
 * shoals and the disc, the cover walls beside the defense;</li>
 * <li>the defense of {@link RagoArsenalMap} in birch: the Bed Lock's seconds count.</li>
 * </ul>
 * Near the beds, from their height up, no block a game frees but the defense itself. The design is a
 * choice of Claude, to set in game with Abel.
 */
final class RagoReefMap {

    static final String WORLD = "RagoReef";
    /** The top of the atolls, the disc and the rocks: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** Each atoll goes this many blocks each side of the middle line, from its back to its front (from the middle of the map), its corners rounded. */
    static final int HALF = 10;
    static final int BACK = 33;
    static final int FRONT = 15;
    /** The spawn, the foot of the bed (its head one block nearer the middle) and the generator point of each atoll, as {@link RagoArsenalMap}'s. */
    static final int SPAWN = RagoArsenalMap.SPAWN;
    static final int BED = RagoArsenalMap.BED;
    static final int GENERATOR = RagoArsenalMap.GENERATOR;
    /** The disc of the middle, of this radius ({@link RagoBlazeMap#inDisc}). */
    static final int DISC = 4;
    /** The lighthouse: a column of three by three, its cap of five by five this many blocks over the floor. */
    static final int CAP_ABOVE = 8;
    static final int CAP = FLOOR + CAP_ABOVE;
    /** The spots for a Launch Pad on the disc, each side of the lighthouse: (x, z), the other the same turned. */
    static final int[] PAD = {3, 0};
    /** The shoals: their middles this far each side of the middle line, this far from the middle. */
    static final int SHOAL_X = 9;
    static final int SHOAL_Z = 8;
    /** The coral spires: their rocks' middles this far each side of the middle line, this far from the middle; their top this many blocks over the floor. */
    static final int CORAL_X = 17;
    static final int CORAL_Z = 5;
    static final int CORAL_ABOVE = 9;
    static final int CORAL = FLOOR + CORAL_ABOVE;
    /** The gaps of the map, in blocks of air: none a plain jump, the ring a Wind Charge's, the lane a bridge's. */
    static final int MIN_GAP = 5;
    static final int CORAL_GAP = 7;
    static final int LANE_GAP = 10;
    /** The longest gap a Wind Charge jumps (as the fireball's of Rago Blaze), to set in game. */
    static final int MAX_GAP = 9;
    /** No block higher than this many blocks over the floor. */
    static final int BUILD_ABOVE = 14;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;

    /** The data of prismarine (bricks, dark), of sandstone (chiselled, smooth) and of a sandstone slab. */
    private static final int BRICKS = 1;
    private static final int DARK = 2;
    private static final int CHISELLED = 1;
    private static final int SMOOTH = 2;
    private static final int SANDSTONE_SLAB = 1;
    /** The rock under each piece goes down at most this many blocks under the floor, the floor counted. */
    static final int UNDER = 10;
    /** Birch planks: the defense. */
    private static final int BIRCH = 2;
    /** Stairs upside down, going up towards the south and the east (the corbels under the cap). */
    private static final int UNDER_SOUTH = 4 | 2;
    private static final int UNDER_EAST = 4;

    private RagoReefMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        undersides(map);
        atoll(map);
        disc(map);
        lighthouse(map);
        for (int x : new int[] {-1, 1}) {
            shoal(map, x * SHOAL_X);
            coral(map, x * CORAL_X);
        }
        return plan;
    }

    /** True if (x, z) is on the north atoll: its rectangle, the corners rounded. */
    static boolean onAtoll(int x, int z) {
        if (Math.abs(x) > HALF || z < -BACK || z > -FRONT) {
            return false;
        }
        int out = Math.abs(x) - (HALF - 3);
        int end = Math.max(-(BACK - 2) - z, z + FRONT + 2);
        return out <= 0 || end <= 0 || out + end <= 3;
    }

    /**
     * The reef under each piece, deep under its middle and thin at its rim, as under the islands of
     * Hypixel and Minemen (Abel, 21/12: « Améliore toutes les maps »): prismarine, dark prismarine and
     * sandstone, sea lanterns glowing in it and at its tips. Built first, under the floor the pieces lay
     * over it: nothing of it is where a player walks.
     */
    private static void undersides(HalfTurn map) {
        MapKit.Canvas c = MapKit.of(map);
        MapKit.Palette top = MapKit.Palette.of(Material.SANDSTONE, SMOOTH);
        MapKit.Palette soil = MapKit.Palette.of(Material.PRISMARINE, 0, 3).and(Material.PRISMARINE, BRICKS, 1);
        MapKit.Palette reef = MapKit.Palette.of(Material.PRISMARINE, 0, 5).and(Material.PRISMARINE, DARK, 3)
                .and(Material.SANDSTONE, 0, 2).and(Material.SEA_LANTERN, 0, 1);
        MapKit.Palette tip = MapKit.Palette.of(Material.PRISMARINE, DARK, 2).and(Material.SEA_LANTERN, 0, 1);
        MapKit.Shape atoll = MapKit.footprint(new int[] {-HALF, -BACK, HALF, -FRONT}, 12, RagoReefMap::onAtoll);
        new MapKit.Island(51).smooth().top(top).soil(soil, 1).rock(reef).tip(tip).depth(UNDER, 1.5).build(c, atoll, FLOOR);
        MapKit.Shape disc = MapKit.footprint(new int[] {-DISC, -DISC, DISC, DISC}, DISC + 1,
                (x, z) -> RagoBlazeMap.inDisc(x, z, DISC));
        new MapKit.Island(52).smooth().top(top).soil(soil, 1).rock(reef).tip(tip).depth(UNDER, 1.8).build(c, disc, FLOOR);
        for (int x : new int[] {-1, 1}) {
            new MapKit.Island(53 + x).smooth().top(top).rock(reef).tip(tip).depth(UNDER, 2.0)
                    .build(c, MapKit.rect(x * SHOAL_X - 1, -SHOAL_Z - 1, x * SHOAL_X + 1, 1 - SHOAL_Z, 0), FLOOR);
            new MapKit.Island(56 + x).smooth().top(top).rock(reef).tip(tip).depth(UNDER, 2.0)
                    .build(c, MapKit.rect(x * CORAL_X - 1, -CORAL_Z - 1, x * CORAL_X + 1, 1 - CORAL_Z, 0), FLOOR);
        }
    }

    /**
     * An atoll (the north one, the south one the same turned): smooth sandstone, rippled with plain
     * sandstone here and there, edged with prismarine bricks, over its reef ({@link #undersides}); lanes of dark prismarine each side of the
     * defense and a path to the front; the team's wool under the spawn and its clay under the defense;
     * posts with lights at the front and the back, a rim of slabs; the cover walls beside the defense.
     */
    private static void atoll(HalfTurn map) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -BACK; z <= -FRONT; z++) {
                if (!onAtoll(x, z)) {
                    continue;
                }
                boolean edge = !onAtoll(x + 1, z) || !onAtoll(x - 1, z) || !onAtoll(x, z + 1) || !onAtoll(x, z - 1);
                if (edge) {
                    map.set(x, FLOOR, z, Material.PRISMARINE, BRICKS);
                } else {
                    // ripples of plain sandstone in the smooth
                    boolean ripple = MapKit.noise(x, z, 3.0, 58) > 0.68;
                    map.set(x, FLOOR, z, Material.SANDSTONE, ripple ? 0 : SMOOTH);
                }
            }
        }
        // the lanes, the path to the front, lights in the floor
        for (int x : new int[] {-4, 4}) {
            map.fill(x, FLOOR, 2 - BACK, x, FLOOR, -2 - FRONT, Material.PRISMARINE, DARK);
        }
        map.fill(-1, FLOOR, -19, 1, FLOOR, -1 - FRONT, Material.PRISMARINE, DARK);
        for (int x : new int[] {-6, 6}) {
            map.set(x, FLOOR, -17, Material.SEA_LANTERN, 0);
            map.set(x, FLOOR, -30, Material.SEA_LANTERN, 0);
        }
        map.set(-8, FLOOR, -24, Material.SEA_LANTERN, 0);
        map.set(8, FLOOR, -24, Material.SEA_LANTERN, 0);
        // the team's wool under the spawn, the team's clay under the defense, the defense
        map.teamFill(-1, FLOOR, 1 - SPAWN, 1, FLOOR, -1 - SPAWN, Material.WOOL, TeamColor.RED.woolData(),
                TeamColor.BLUE.woolData());
        map.teamFill(-2, FLOOR, -BED - 2, 2, FLOOR, 3 - BED, Material.STAINED_CLAY, TeamColor.RED.woolData(),
                TeamColor.BLUE.woolData());
        map.defense(-BED, Y, BIRCH);
        // posts with lights at the corners of the front and of the back, a rim of slabs between them
        for (int x : new int[] {-8, 8}) {
            for (int z : new int[] {-BACK, -FRONT}) {
                map.fill(x, Y, z, x, Y + 1, z, Material.SANDSTONE, CHISELLED);
                map.set(x, Y + 2, z, Material.SEA_LANTERN, 0);
            }
        }
        map.fill(-7, Y, -BACK, 7, Y, -BACK, Material.STEP, SANDSTONE_SLAB);
        map.fill(3, Y, -FRONT, 7, Y, -FRONT, Material.STEP, SANDSTONE_SLAB);
        map.fill(-7, Y, -FRONT, -3, Y, -FRONT, Material.STEP, SANDSTONE_SLAB);
        // the cover walls beside the defense, out of the reach of its freeing
        for (int x : new int[] {-6, 6}) {
            map.fill(x, Y, -22, x, Y, -20, Material.PRISMARINE, DARK);
            map.fill(x, Y + 1, -22, x, Y + 1, -20, Material.PRISMARINE, BRICKS);
        }
    }

    /**
     * The disc of the middle: prismarine bricks edged with dark prismarine, over its reef
     * ({@link #undersides}); four coral heads (blocks of prismarine) round the lighthouse, low cover; the
     * spots of the pads (sea lanterns in the floor) each side of the lighthouse.
     */
    private static void disc(HalfTurn map) {
        for (int x = -DISC; x <= DISC; x++) {
            for (int z = -DISC; z <= DISC; z++) {
                if (!RagoBlazeMap.inDisc(x, z, DISC)) {
                    continue;
                }
                map.set(x, FLOOR, z, Material.PRISMARINE, RagoBlazeMap.inDisc(x, z, DISC - 1) ? BRICKS : DARK);
            }
        }
        map.set(PAD[0], FLOOR, PAD[1], Material.SEA_LANTERN, 0);
        map.set(3, Y, -2, Material.PRISMARINE, 0);
        map.set(-3, Y, -2, Material.PRISMARINE, 0);
    }

    /**
     * The lighthouse: a column of smooth sandstone, a band of lights in it; its cap of five by five
     * edged with dark prismarine, a light in its middle, corbels under its edges; under the edges, all
     * round the column, the covered ground.
     */
    private static void lighthouse(HalfTurn map) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = Y; y < CAP; y++) {
                    boolean band = y == FLOOR + 4 && (x == 0) != (z == 0);
                    if (band) {
                        map.set(x, y, z, Material.SEA_LANTERN, 0);
                    } else {
                        map.set(x, y, z, Material.SANDSTONE, y == FLOOR + 4 ? CHISELLED : SMOOTH);
                    }
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                map.set(x, CAP, z, edge ? Material.PRISMARINE : Material.SANDSTONE, edge ? DARK : SMOOTH);
            }
        }
        map.set(0, CAP, 0, Material.SEA_LANTERN, 0);
        for (int i = -1; i <= 1; i++) {
            map.set(i, CAP - 1, -2, Material.SANDSTONE_STAIRS, UNDER_SOUTH);
            map.set(-2, CAP - 1, i, Material.SANDSTONE_STAIRS, UNDER_EAST);
        }
    }

    /** A shoal, three by three, its middle at (x, {@code -SHOAL_Z}): prismarine bricks, a coral head in its middle, over its reef. */
    private static void shoal(HalfTurn map, int x) {
        int z = -SHOAL_Z;
        map.fill(x - 1, FLOOR, z - 1, x + 1, FLOOR, z + 1, Material.PRISMARINE, BRICKS);
        map.set(x, FLOOR, z, Material.PRISMARINE, DARK);
        map.set(x, Y, z, Material.PRISMARINE, 0);
    }

    /**
     * A coral spire on its rock, three by three, its middle at (x, {@code -CORAL_Z}): the rock of
     * smooth sandstone edged with prismarine, the spire of prismarine banded dark up to a light, the
     * highest anchor of the map for the Grapple Rod.
     */
    private static void coral(HalfTurn map, int x) {
        int z = -CORAL_Z;
        map.fill(x - 1, FLOOR, z - 1, x + 1, FLOOR, z + 1, Material.PRISMARINE, BRICKS);
        map.set(x, FLOOR, z, Material.SANDSTONE, SMOOTH);
        for (int y = Y; y < CORAL; y++) {
            map.set(x, y, z, Material.PRISMARINE, (y - FLOOR) % 3 == 0 ? DARK : 0);
        }
        map.set(x, CORAL, z, Material.SEA_LANTERN, 0);
    }

    /**
     * The points of the map: red on the north atoll, blue on the south one; each spawn at the back of
     * its atoll, facing the middle; each bed point on the foot of its bed; each generator point behind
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
