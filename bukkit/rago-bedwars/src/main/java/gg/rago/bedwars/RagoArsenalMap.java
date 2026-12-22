package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A map of Pick &amp; Ban Bed Fight (Abel, 15/12: « créé de nouvelle map optimizé pour le game sens, le
 * block placement, les possiblité de jouer et de faire des moove mais faut aussi qu'elle soit belle »),
 * an original map made by the plugin the first time a mode plays it: Rago Arsenal, two stone bastions
 * over the void across a keep, the south side the north one turned half a turn round the middle block
 * ({@link HalfTurn}). The measures are those of the Bed Fight maps players know (a bastion of about
 * twenty blocks a side, the beds some forty-five blocks apart, a bridge of about ten blocks to the
 * middle, a low build limit), the map itself Claude's.
 *
 * <p>Made so that each item of the draft has its use:
 * <ul>
 * <li>the middle lane, a bridge of {@value #LANE_GAP} blocks of air from each bastion to the keep: too
 * far for a Wind Charge, the way of the blocks, the pearls and the Grapple Rod;</li>
 * <li>the flanks, a rock each side of each bastion, {@value #ROCK_GAP} blocks of air from the bastion,
 * {@value #MIN_GAP} from the keep and {@value #FLANK_GAP} from the rock of the other side: gaps wider
 * than a jump, a Wind Charge's way round, open to the void (a charge there throws a player off);</li>
 * <li>high ground the Launch Pad reaches and a jump does not: the deck of the keep and the two towers
 * at the back of each bastion, with open floor beside each, room for the whole jump of a pad;</li>
 * <li>anchors for the Grapple Rod: the spire of each rock, the pillars of the deck, the towers, each
 * within its reach of the front of the bastions;</li>
 * <li>cover for the Smoke Bomb and the Decoy: the low ground under the deck of the keep, the cover
 * walls of the keep and of the bastions, the spires;</li>
 * <li>a defense where the Bed Lock matters: a pyramid of planks and end stone round the bed (the game
 * frees it, {@link Defense#free}), short to break, so the seconds the lock holds count.</li>
 * </ul>
 * Each bastion: the spawn at the back on the team's wool, facing the middle; the bed in front of it
 * with its head towards the middle, on the team's clay; lanes of andesite each side of the defense to
 * the front; a parapet of cobblestone walls at the front, open in its middle; cover walls beside the
 * defense. Near the beds, from their height up, no block a game frees but the defense itself. The
 * design is a choice of Claude, to set in game with Abel.
 */
final class RagoArsenalMap {

    static final String WORLD = "RagoArsenal";
    /** The top of the bastions, the keep and the rocks: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** Each bastion goes this many blocks each side of the middle line, from its back to its front (from the middle of the map). */
    static final int HALF = 10;
    static final int BACK = 33;
    static final int FRONT = 15;
    /** The spawn of each bastion, this far from the middle of the map. */
    static final int SPAWN = 29;
    /** The foot of each bed, this far from the middle of the map; its head one block nearer. */
    static final int BED = 23;
    /** The point of each team's generator (none in Bed Fight): behind the spawn. */
    static final int GENERATOR = 31;
    /** The keep in the middle: this many blocks each side of the middle across the map, and along it. */
    static final int KEEP_X = 5;
    static final int KEEP_Z = 4;
    /** The deck over the keep, five by five on four pillars: its top this many blocks over the floor. */
    static final int DECK_HALF = 2;
    static final int DECK_ABOVE = 6;
    static final int DECK = FLOOR + DECK_ABOVE;
    /** The spots for a Launch Pad on the keep, each side of the deck: (x, z), the other the same turned. */
    static final int[] PAD = {3, 0};
    /** The towers at the back corners of each bastion, three by three: their top this many blocks over the floor. */
    static final int TOWER_ABOVE = 7;
    static final int TOWER = FLOOR + TOWER_ABOVE;
    /** The rocks of the flanks: their middles this far each side of the middle line, this far from the middle. */
    static final int ROCK_X = 12;
    static final int ROCK_Z = 6;
    /** The spire of each rock: its top this many blocks over the floor. */
    static final int SPIRE_ABOVE = 7;
    static final int SPIRE = FLOOR + SPIRE_ABOVE;
    /** The gaps of the map, in blocks of air: none a plain jump, the flanks a Wind Charge's, the lane a bridge's. */
    static final int MIN_GAP = 5;
    static final int ROCK_GAP = 7;
    static final int FLANK_GAP = 9;
    static final int LANE_GAP = 10;
    /** The longest gap a Wind Charge jumps (as the fireball's of Rago Blaze), to set in game. */
    static final int MAX_GAP = 9;
    /** No block higher than this many blocks over the floor. */
    static final int BUILD_ABOVE = 14;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;

    /** The data of stone bricks (mossy, cracked, chiselled), of polished andesite, of a stone brick slab. */
    private static final int MOSSY = 1;
    private static final int CRACKED = 2;
    private static final int CHISELLED = 3;
    private static final int ANDESITE = 6;
    /** Rough andesite, in the rock under the pieces. */
    private static final int ROUGH_ANDESITE = 5;
    /** The rock under each piece goes down at most this many blocks under the floor, the floor counted. */
    static final int UNDER = 10;
    private static final int BRICK_SLAB = 5;
    /** Spruce planks: the defense. */
    private static final int SPRUCE = 1;
    /** Stairs upside down, going up towards the south and the east (the corbels under the deck). */
    private static final int UNDER_SOUTH = 4 | 2;
    private static final int UNDER_EAST = 4;

    private RagoArsenalMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        undersides(map);
        bastion(map);
        keep(map);
        rock(map, ROCK_X);
        rock(map, -ROCK_X);
        return plan;
    }

    /**
     * The rock under each piece, deep under its middle and thin at its rim, as under the islands of
     * Hypixel and Minemen (Abel, 21/12: « Améliore toutes les maps »): a course of stone bricks under the
     * floor, then stone, cobblestone and andesite, mossy at the tips. Built first, under the floor the
     * pieces lay over it: nothing of it is where a player walks.
     */
    private static void undersides(HalfTurn map) {
        MapKit.Canvas c = MapKit.of(map);
        MapKit.Palette brick = MapKit.Palette.of(Material.SMOOTH_BRICK, 0, 4).and(Material.SMOOTH_BRICK, CRACKED, 1)
                .and(Material.SMOOTH_BRICK, MOSSY, 1);
        MapKit.Palette rock = MapKit.Palette.of(Material.STONE, 0, 4).and(Material.COBBLESTONE, 0, 3)
                .and(Material.STONE, ROUGH_ANDESITE, 2).and(Material.MOSSY_COBBLESTONE, 0, 1);
        MapKit.Palette tip = MapKit.Palette.of(Material.MOSSY_COBBLESTONE, 0, 2).and(Material.COBBLESTONE, 0, 1);
        new MapKit.Island(41).smooth().top(brick).soil(brick, 1).rock(rock).tip(tip).depth(UNDER, 1.5)
                .build(c, MapKit.rect(-HALF, -BACK, HALF, -FRONT, 0), FLOOR);
        new MapKit.Island(42).smooth().top(brick).soil(brick, 1).rock(rock).tip(tip).depth(UNDER, 1.8)
                .build(c, MapKit.rect(-KEEP_X, -KEEP_Z, KEEP_X, KEEP_Z, 0), FLOOR);
        for (int x : new int[] {-ROCK_X, ROCK_X}) {
            new MapKit.Island(43 + x).smooth().top(brick).rock(rock).tip(tip).depth(UNDER, 2.0)
                    .build(c, MapKit.rect(x - 1, -ROCK_Z - 1, x + 1, 1 - ROCK_Z, 0), FLOOR);
        }
    }

    /** Stone bricks worn here and there (cracked, mossy), the same at each build. */
    private static int wear(int x, int z) {
        double u = MapKit.unit(x, FLOOR, z, 44);
        return u < 0.1 ? CRACKED : u < 0.2 ? MOSSY : 0;
    }

    /**
     * A bastion (the north one, the south one the same turned): a floor of stone bricks, worn here and
     * there, edged with chiselled ones, over its rock ({@link #undersides}); the team's wool under the spawn, the
     * team's clay under the defense; the lanes; the parapet, the posts, the cover walls, the back wall
     * and the towers.
     */
    private static void bastion(HalfTurn map) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -BACK; z <= -FRONT; z++) {
                boolean edge = Math.abs(x) == HALF || z == -BACK || z == -FRONT;
                int data = edge ? CHISELLED : wear(x, z);
                map.set(x, FLOOR, z, Material.SMOOTH_BRICK, data);
            }
        }
        // the lanes each side of the defense, the path to the front, lights in the floor
        for (int x : new int[] {-4, 4}) {
            map.fill(x, FLOOR, 1 - BACK, x, FLOOR, -1 - FRONT, Material.STONE, ANDESITE);
        }
        map.fill(-1, FLOOR, -19, 1, FLOOR, -1 - FRONT, Material.STONE, ANDESITE);
        for (int x : new int[] {-6, 6}) {
            map.set(x, FLOOR, -17, Material.SEA_LANTERN, 0);
            map.set(x, FLOOR, -30, Material.SEA_LANTERN, 0);
        }
        map.set(-8, FLOOR, -24, Material.SEA_LANTERN, 0);
        map.set(8, FLOOR, -24, Material.SEA_LANTERN, 0);
        // the team's wool under the spawn, the team's clay under the defense
        map.teamFill(-1, FLOOR, 1 - SPAWN, 1, FLOOR, -1 - SPAWN, Material.WOOL, TeamColor.RED.woolData(),
                TeamColor.BLUE.woolData());
        map.teamFill(-2, FLOOR, -BED - 2, 2, FLOOR, 3 - BED, Material.STAINED_CLAY, TeamColor.RED.woolData(),
                TeamColor.BLUE.woolData());
        map.defense(-BED, Y, SPRUCE);
        // the parapet at the front, cobblestone walls, open in its middle; a post at each front corner
        map.fill(5, Y, -FRONT, HALF - 1, Y, -FRONT, Material.COBBLE_WALL, 0);
        map.fill(1 - HALF, Y, -FRONT, -5, Y, -FRONT, Material.COBBLE_WALL, 0);
        for (int x : new int[] {-HALF, HALF}) {
            map.fill(x, Y, -FRONT, x, Y + 1, -FRONT, Material.SMOOTH_BRICK, CHISELLED);
            map.set(x, Y + 2, -FRONT, Material.SEA_LANTERN, 0);
        }
        // the cover walls beside the defense, out of the reach of its freeing
        for (int x : new int[] {-7, 7}) {
            map.fill(x, Y, -21, x, Y, -19, Material.SMOOTH_BRICK, 0);
            map.fill(x, Y + 1, -21, x, Y + 1, -19, Material.COBBLE_WALL, 0);
        }
        // the wall at the back, between the towers
        map.fill(-7, Y, -BACK, 7, Y, -BACK, Material.COBBLE_WALL, 0);
        tower(map, HALF - 1);
        tower(map, 1 - HALF);
    }

    /**
     * A tower at a back corner of the bastion, three by three, its middle at (x, {@code 1 - BACK}):
     * stone bricks, chiselled at the corners, mossy at the foot, a light in its top, a slab on each corner of the top.
     * Up with a Launch Pad, a Grapple Rod or blocks.
     */
    private static void tower(HalfTurn map, int x) {
        int z = 1 - BACK;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = dx != 0 && dz != 0;
                for (int y = Y; y <= TOWER; y++) {
                    int data = corner ? CHISELLED : y == FLOOR + 3 ? CRACKED : y == Y ? MOSSY : 0;
                    map.set(x + dx, y, z + dz, Material.SMOOTH_BRICK, data);
                }
                if (corner) {
                    map.set(x + dx, TOWER + 1, z + dz, Material.STEP, BRICK_SLAB);
                }
            }
        }
        map.set(x, TOWER, z, Material.SEA_LANTERN, 0);
    }

    /**
     * The keep in the middle: a floor of stone bricks, worn here and there, edged with chiselled ones,
     * andesite across it, over its rock; the deck over its middle on four pillars, corbels under its edges, a light in it, a
     * slab on each corner; under the deck the covered low ground; a cover wall at each end; low walls
     * at its corners facing the bastions; the spots of the pads (chiselled) each side of the deck.
     */
    private static void keep(HalfTurn map) {
        for (int x = -KEEP_X; x <= KEEP_X; x++) {
            for (int z = -KEEP_Z; z <= KEEP_Z; z++) {
                boolean edge = Math.abs(x) == KEEP_X || Math.abs(z) == KEEP_Z;
                Material material = Material.SMOOTH_BRICK;
                int data = edge ? CHISELLED : wear(x, z);
                if (!edge && (x == 0 || z == 0)) {
                    material = Material.STONE;
                    data = ANDESITE;
                }
                map.set(x, FLOOR, z, material, data);
            }
        }
        map.set(PAD[0], FLOOR, PAD[1], Material.SMOOTH_BRICK, CHISELLED);
        // the deck on its pillars
        int h = DECK_HALF;
        for (int x : new int[] {-h, h}) {
            map.fill(x, Y, -h, x, DECK - 1, -h, Material.SMOOTH_BRICK, CHISELLED);
        }
        map.fill(-h, DECK, -h, h, DECK, h, Material.SMOOTH_BRICK, 0);
        map.set(0, DECK, 0, Material.SEA_LANTERN, 0);
        for (int x : new int[] {-h, h}) {
            map.set(x, DECK + 1, -h, Material.STEP, BRICK_SLAB);
        }
        // the corbels under the edges of the deck, between the pillars
        for (int i = 1 - h; i <= h - 1; i++) {
            map.set(i, DECK - 1, -h, Material.SMOOTH_STAIRS, UNDER_SOUTH);
            map.set(-h, DECK - 1, i, Material.SMOOTH_STAIRS, UNDER_EAST);
        }
        // a cover wall at each end, low walls at the corners facing the bastions
        map.fill(KEEP_X - 1, Y, -1, KEEP_X - 1, Y, 1, Material.SMOOTH_BRICK, 0);
        map.fill(KEEP_X - 1, Y + 1, -1, KEEP_X - 1, Y + 1, 1, Material.COBBLE_WALL, 0);
        for (int x : new int[] {-KEEP_X, KEEP_X}) {
            int inner = x < 0 ? x + 2 : x - 2;
            map.fill(x, Y, -KEEP_Z, inner, Y, -KEEP_Z, Material.COBBLE_WALL, 0);
        }
    }

    /**
     * A rock of a flank, three by three, its middle at (x, {@code -ROCK_Z}): mossy stone bricks, a
     * spire of stone bricks in its middle (an anchor for the Grapple Rod, cover), a light on top; its
     * rock under it ({@link #undersides}).
     */
    private static void rock(HalfTurn map, int x) {
        int z = -ROCK_Z;
        map.fill(x - 1, FLOOR, z - 1, x + 1, FLOOR, z + 1, Material.SMOOTH_BRICK, MOSSY);
        for (int y = Y; y < SPIRE; y++) {
            map.set(x, y, z, Material.SMOOTH_BRICK, y == FLOOR + 3 ? CHISELLED : 0);
        }
        map.set(x, SPIRE, z, Material.SEA_LANTERN, 0);
    }

    /**
     * The points of the map: red on the north bastion, blue on the south one; each spawn at the back
     * of its bastion, facing the middle; each bed point on the foot of its bed; each generator point
     * behind the spawn (Bed Fight has none: the shop point on the spawn, no shop).
     */
    static void layout(BedwarsMap map) {
        HalfTurn.teams(map, BED, SPAWN, GENERATOR, Y);
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
