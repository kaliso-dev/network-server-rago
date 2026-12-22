package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A second map for Emerald Rush+ in the style of Minemen and Hypixel, made by the plugin (Abel, 21/12:
 * « Améliore toutes les maps, crée des maps de fou en t'inspirant de Minemen et Hypixel »): Rago
 * Skyport, two airships face to face across a port floating in the sky, the south side the north one
 * turned half a turn round the middle block ({@link HalfTurn}). It has the points {@link EmeraldRushGame}
 * reads from a map, as the Rago Quarry ({@link EmeraldRushMap}): two teams, red north and blue south,
 * each with an emerald block at its bed point, its spawn behind it, its shop, no upgrades; the fast
 * generator in the middle (the map's emerald), a slower one of each team beside its ship (the map's
 * diamonds); the measures of the Quarry (the emerald blocks {@value #BLOCK} blocks from the middle, the
 * spawns {@value #SPAWN}).
 *
 * <ul>
 * <li>each airship: a hull of dark oak planks under its deck, the team's clay in a stripe along it,
 * tapering to a bow that points at the middle; the emerald block on a hatch of dark prismarine on the
 * foredeck, room round it for a defence; the spawn on the team's wool behind it, facing the middle;
 * the shop on its left under an awning of the team's wool; a cabin at the stern, a chimney and a rail
 * on its roof, a propeller behind; four ropes up to the balloon, the team's colour banded with white,
 * fins at its back, high over the build limit;</li>
 * <li>the Skyport, in the middle: a round plaza of stone bricks on a deep underside of rock (emerald ore
 * in it), the fast generator on a pad of quartz two steps up, a mast with a lamp at each corner, crates
 * for cover; from it a gangway on the left of each ship's lane, three blocks up, reaching out over the
 * void towards the ship ({@value #GANGWAY_GAP} blocks of air short of it), a ladder up to it;</li>
 * <li>each team's barge, on the right of its ship: a raft with its own small balloon, the slower
 * generator in its middle in a ring of four ropes;</li>
 * <li>a buoy on the right of each lane, lower than the bridges: a foothold.</li>
 * </ul>
 * No block that falls, flows or pops, nothing that grows. The design is a choice of Claude, to set in
 * game with Abel. Played by the three modes of Emerald Rush+, beside Rago Quarry (config.yml).
 */
final class RagoSkyportMap {

    static final String WORLD = "RagoSkyport";
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;

    // --- The airships (the north one; the south one the same turned) --------------------------------

    /** The tip of the bow, nearest the middle, and the back of the stern: this far from the middle. */
    static final int BOW = 24;
    static final int STERN = 46;
    /** Half the width of the deck amidships. */
    static final int BEAM = 7;
    /** The emerald block point, on the foredeck. */
    static final int BLOCK = 30;
    static final int SPAWN = 38;
    /** The shop: on the left of the spawn as one faces the middle (east on the north ship). */
    static final int SHOP_U = 36;
    static final int SHOP_X = 5;
    /** The cabin: its front wall, its back, half its width, its roof. */
    static final int CABIN_FRONT = 42;
    static final int CABIN_BACK = 45;
    static final int CABIN_HALF = 4;
    static final int CABIN_ROOF = FLOOR + 4;
    /** How much narrower than the deck the hull is at each depth under it (the last: the keel). */
    private static final int[] DROP = {0, 0, 1, 2, 3, 5, 7};
    static final int HULL_DEPTH = DROP.length - 1;
    /** The ropes up to the balloon: this far from the middle, this far out. */
    static final int[] ROPES_U = {33, 40};
    static final int ROPE_X = 5;
    /** The balloon: its middle over the ship, its half sizes. */
    static final int BALLOON_U = 35;
    static final int BALLOON_Y = FLOOR + 18;
    static final double BALLOON_RX = 6.5;
    static final double BALLOON_RY = 5;
    static final double BALLOON_RZ = 12.5;
    /** The fins at the back of the balloon: from this far from the middle, this high at most over its middle. */
    static final int FINS_FROM = 44;
    static final int FIN_TOP = 7;
    /** The propeller: its axle this far from the middle, this deep under the deck. */
    static final int PROPELLER_U = STERN + 2;
    static final int PROPELLER_Y = FLOOR - 2;

    // --- The Skyport -----------------------------------------------------------------------------------

    static final int PORT_RADIUS = 11;
    /** The pad: its first step this wide round the middle, its top (3 by 3) two blocks over the floor. */
    static final int PAD = 4;
    static final int PAD_TOP = FLOOR + 2;
    /** The masts, at the corners of the plaza. */
    static final int MAST = 7;
    static final int MAST_HEIGHT = 4;
    /** The crates on the plaza (the north half; the south one turned): x, z, height. */
    static final int[][] CRATES = {{-4, -9, 2}, {-5, -9, 1}, {-4, -8, 1}, {9, -3, 1}, {9, -2, 2}};
    /** The gangway on the left of each lane: its middle line, its height, from over the rim to its end. */
    static final int GANGWAY_X = 5;
    static final int GANGWAY_Y = FLOOR + 3;
    static final int GANGWAY_FROM = 9;
    static final int GANGWAY_TO = 19;
    /** Blocks of air from the end of the gangway to the deck of the ship, at the nearest. */
    static final int GANGWAY_GAP = BOW + GANGWAY_X - 2 - 1 - GANGWAY_TO - 1;

    // --- The barges, the buoys ------------------------------------------------------------------------------

    /** Each team's barge: on the right of its ship (x = -BARGE_X on the north one), its half width. */
    static final int BARGE_U = 31;
    static final int BARGE_X = 20;
    static final int BARGE_HALF = 4;
    /** Its ropes, this far from its middle each way; its balloon. */
    static final int BARGE_ROPE = 2;
    static final int BARGE_BALLOON_Y = FLOOR + 15;
    static final double BARGE_BALLOON_R = 3.5;
    static final double BARGE_BALLOON_RY = 2.5;
    /** The buoy on the right of each lane (x = -BUOY_X on the north one), lower than the bridges. */
    static final int BUOY_U = 18;
    static final int BUOY_X = 5;
    static final int BUOY_TOP = FLOOR - 2;

    static final int BUILD_ABOVE = 10;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    static final int VOID_Y = FLOOR - 20;
    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private static final long SEED = 0x5C7A0A7L;
    private static final int ANDESITE = 5;
    private static final int POLISHED_ANDESITE = 6;
    private static final int MOSSY_BRICKS = 1;
    private static final int CRACKED_BRICKS = 2;
    private static final int DARK_PRISMARINE = 2;
    private static final int CHISELED_QUARTZ = 1;
    private static final int DARK_OAK_LOG = 1;
    /** A log with bark on all sides. */
    private static final int BARK = 12;
    /** A ladder facing south (on the block north of it). */
    private static final int LADDER_SOUTH = 3;
    private static final int RED = TeamColor.RED.woolData();
    private static final int BLUE = TeamColor.BLUE.woolData();

    static final MapKit.Palette PLAZA = MapKit.Palette.of(Material.SMOOTH_BRICK, 0, 8).and(Material.SMOOTH_BRICK, MOSSY_BRICKS, 1)
            .and(Material.SMOOTH_BRICK, CRACKED_BRICKS, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.STONE, POLISHED_ANDESITE, 3).and(Material.SMOOTH_BRICK, 0, 1);
    static final MapKit.Palette STONE = MapKit.Palette.of(Material.STONE, 0);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, 0, 5).and(Material.STONE, ANDESITE, 2)
            .and(Material.COBBLESTONE, 0, 2).and(Material.COAL_ORE, 0, 1).and(Material.EMERALD_ORE, 0, 1);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.COBBLESTONE, 0, 2).and(Material.MOSSY_COBBLESTONE, 0, 1);
    /** The deck: spruce boards, a few of oak. */
    static final MapKit.Palette DECK = MapKit.Palette.of(Material.WOOD, MapKit.SPRUCE, 5).and(Material.WOOD, MapKit.OAK, 1);

    private RagoSkyportMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        port(c);
        gangway(c);
        ship(map, c);
        barge(map, c);
        buoy(c);
        return plan;
    }

    // --- The airship -------------------------------------------------------------------------------------

    /** Half the width of the deck this far from the middle (less than 0: no deck there). */
    static int beam(int u) {
        if (u < BOW || u > STERN) {
            return -1;
        }
        if (u < BOW + BEAM) {
            return u - BOW + 1;
        }
        return u > STERN - 2 ? BEAM - (u - STERN + 2) : BEAM;
    }

    /** True if the block {@code x} across, {@code k} under the deck, this far from the middle, is in the hull. */
    static boolean hull(int u, int k, int x) {
        if (k < 1 || k > HULL_DEPTH) {
            return false;
        }
        int b = beam(u);
        return b >= 0 && Math.abs(x) <= b - DROP[k];
    }

    /**
     * True if that block of the hull is on its outside, by an edge or a corner (the hull is hollow, its
     * shell joined face to face). The deck closes it on the top.
     */
    private static boolean shell(int u, int k, int x) {
        if (!hull(u, k, x)) {
            return false;
        }
        for (int du = -1; du <= 1; du++) {
            for (int dk = 0; dk <= 1; dk++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (!hull(u + du, k + dk, x + dx)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** A solid with a test of its inside. */
    private interface Solid {
        boolean in(int x, int y, int z);
    }

    /** True if (x, y, z) is in the solid and one of its 26 neighbours is not: a shell joined face to face. */
    private static boolean shell(Solid solid, int x, int y, int z) {
        if (!solid.in(x, y, z)) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!solid.in(x + dx, y + dy, z + dz)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * The ship's ways (the north one), kept clear of decor: from the spawn to the bow; round the emerald
     * block, room for its defence; from it to the right edge, towards the barge; from the spawn to the shop.
     */
    static boolean way(int x, int u) {
        boolean lane = Math.abs(x) <= 1 && u >= BOW && u <= SPAWN + 1;
        boolean defence = Math.abs(x) <= 3 && Math.abs(u - BLOCK) <= 3;
        boolean toBarge = x < 0 && Math.abs(u - BARGE_U) <= 1;
        boolean shop = x >= 0 && x <= SHOP_X && u == SHOP_U;
        return lane || defence || toBarge || shop;
    }

    /**
     * The airship (the north one): the deck, its edge a beam of dark oak; the hull under it, hollow, the
     * team's clay in a stripe; the hatch, the spawn's wool, the shop's stall; the cabin; the balloon and
     * its ropes; the propeller.
     */
    private static void ship(HalfTurn map, MapKit.Canvas c) {
        for (int u = BOW; u <= STERN; u++) {
            int b = beam(u);
            int z = -u;
            for (int x = -b; x <= b; x++) {
                if (Math.abs(x) == b || u == BOW || u == STERN) {
                    c.set(x, FLOOR, z, Material.LOG_2, DARK_OAK_LOG | MapKit.LOG_Z);
                } else {
                    DECK.put(c, x, FLOOR, z, SEED + 5);
                }
                for (int k = 1; k <= HULL_DEPTH; k++) {
                    if (!shell(u, k, x)) {
                        continue;
                    }
                    int y = FLOOR - k;
                    if (k == 1) {
                        map.teamFill(x, y, z, x, y, z, Material.STAINED_CLAY, RED, BLUE);
                    } else if (k == HULL_DEPTH) {
                        c.set(x, y, z, Material.LOG_2, DARK_OAK_LOG | MapKit.LOG_Z);
                    } else if (Math.floorMod(u, 4) == 2) {
                        c.set(x, y, z, Material.LOG, MapKit.SPRUCE);
                    } else {
                        c.set(x, y, z, Material.WOOD, MapKit.DARK_OAK);
                    }
                }
            }
        }
        MapKit.fill(c, -1, FLOOR, -BLOCK - 1, 1, FLOOR, 1 - BLOCK, Material.PRISMARINE, DARK_PRISMARINE);
        map.teamFill(-1, FLOOR, -SPAWN - 1, 1, FLOOR, 1 - SPAWN, Material.WOOL, RED, BLUE);
        stall(map, c);
        cabin(c);
        balloon(map, c);
        for (int u : ROPES_U) {
            for (int side = -1; side <= 1; side += 2) {
                rope(c, side * ROPE_X, Y, -u);
            }
        }
        propeller(c);
    }

    /** The shop's stall: dark oak boards, a post at each corner, an awning of the team's wool. */
    private static void stall(HalfTurn map, MapKit.Canvas c) {
        int z = -SHOP_U;
        MapKit.fill(c, SHOP_X - 1, FLOOR, z - 1, SHOP_X + 1, FLOOR, z + 1, Material.WOOD, MapKit.DARK_OAK);
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                MapKit.fill(c, SHOP_X + dx, Y, z + dz, SHOP_X + dx, Y + 1, z + dz, Material.FENCE, 0);
            }
        }
        map.teamFill(SHOP_X - 1, Y + 2, z - 1, SHOP_X + 1, Y + 2, z + 1, Material.WOOL, RED, BLUE);
    }

    /** The cabin at the stern: spruce walls, logs at the corners, windows; on its roof a rail, lamps, a chimney. */
    private static void cabin(MapKit.Canvas c) {
        int h = CABIN_HALF;
        for (int u = CABIN_FRONT; u <= CABIN_BACK; u++) {
            for (int x = -h; x <= h; x++) {
                boolean front = u == CABIN_FRONT || u == CABIN_BACK;
                boolean side = Math.abs(x) == h;
                if (!front && !side) {
                    continue;
                }
                for (int y = Y; y < CABIN_ROOF; y++) {
                    boolean corner = front && side;
                    boolean window = y == Y + 1 && (front ? Math.abs(x) == 2 : u == CABIN_FRONT + 1 || u == CABIN_BACK - 1);
                    if (corner) {
                        c.set(x, y, -u, Material.LOG_2, DARK_OAK_LOG);
                    } else if (window) {
                        c.set(x, y, -u, Material.THIN_GLASS, 0);
                    } else {
                        c.set(x, y, -u, Material.WOOD, MapKit.SPRUCE);
                    }
                }
            }
        }
        for (int u = CABIN_FRONT - 1; u <= CABIN_BACK + 1; u++) {
            for (int x = -h - 1; x <= h + 1; x++) {
                c.set(x, CABIN_ROOF, -u, Material.WOOD, MapKit.DARK_OAK);
                boolean edge = Math.abs(x) == h + 1 || u == CABIN_FRONT - 1 || u == CABIN_BACK + 1;
                boolean corner = Math.abs(x) == h + 1 && (u == CABIN_FRONT - 1 || u == CABIN_BACK + 1);
                if (corner) {
                    c.set(x, CABIN_ROOF + 1, -u, Material.GLOWSTONE, 0);
                } else if (edge) {
                    c.set(x, CABIN_ROOF + 1, -u, Material.FENCE, 0);
                }
            }
        }
        MapKit.fill(c, -2, CABIN_ROOF + 1, -CABIN_BACK + 1, -2, CABIN_ROOF + 3, -CABIN_BACK + 1, Material.BRICK, 0);
    }

    /** True if (x, y, u) is in the balloon of the ship. */
    static boolean inBalloon(int x, int y, int u) {
        double a = x / BALLOON_RX;
        double b = (y - BALLOON_Y) / BALLOON_RY;
        double d = (u - BALLOON_U) / BALLOON_RZ;
        return a * a + b * b + d * d <= 1;
    }

    /** The balloon: a shell of the team's wool banded with white; white fins at its back, up and to the sides. */
    private static void balloon(HalfTurn map, MapKit.Canvas c) {
        int rx = (int) Math.ceil(BALLOON_RX);
        int ry = (int) Math.ceil(BALLOON_RY);
        int rz = (int) Math.ceil(BALLOON_RZ);
        for (int u = BALLOON_U - rz; u <= BALLOON_U + rz; u++) {
            for (int y = BALLOON_Y - ry; y <= BALLOON_Y + ry; y++) {
                for (int x = -rx; x <= rx; x++) {
                    if (!shell(RagoSkyportMap::inBalloon, x, y, u)) {
                        continue;
                    }
                    if (Math.floorMod(u - BALLOON_U, 6) == 3) {
                        c.set(x, y, -u, Material.WOOL, 0);
                    } else {
                        map.teamFill(x, y, -u, x, y, -u, Material.WOOL, RED, BLUE);
                    }
                }
            }
        }
        for (int u = FINS_FROM; u <= BALLOON_U + rz + 1; u++) {
            int reach = Math.min(FIN_TOP, u - FINS_FROM + 3);
            for (int d = 1; d <= reach; d++) {
                if (!inBalloon(0, BALLOON_Y + d, u)) {
                    c.set(0, BALLOON_Y + d, -u, Material.WOOL, 0);
                }
                for (int side = -1; side <= 1; side += 2) {
                    if (!inBalloon(side * d, BALLOON_Y, u)) {
                        c.set(side * d, BALLOON_Y, -u, Material.WOOL, 0);
                    }
                }
            }
        }
    }

    /** A rope of fences from (x, y, z) up to the first block over it. */
    private static void rope(MapKit.Canvas c, int x, int y, int z) {
        for (int at = y; at < BALLOON_Y && c.at(x, at, z) == null; at++) {
            c.set(x, at, z, Material.FENCE, 0);
        }
    }

    /** The propeller behind the stern: an axle of spruce, four blades of dark oak. */
    private static void propeller(MapKit.Canvas c) {
        int z = -PROPELLER_U;
        c.set(0, PROPELLER_Y, z + 1, Material.LOG, MapKit.SPRUCE | MapKit.LOG_Z);
        for (int d = -2; d <= 2; d++) {
            c.set(d, PROPELLER_Y, z, Material.WOOD, MapKit.DARK_OAK);
            c.set(0, PROPELLER_Y + d, z, Material.WOOD, MapKit.DARK_OAK);
        }
        c.set(0, PROPELLER_Y, z, Material.LOG, MapKit.SPRUCE | BARK);
    }

    // --- The Skyport ---------------------------------------------------------------------------------------

    /** The plaza's footprint: a circle round the middle block. */
    static MapKit.Shape portShape() {
        return MapKit.ellipse(0, 0, PORT_RADIUS, PORT_RADIUS, 0, SEED + 1);
    }

    /** The distance of the block (x, z) from the middle one. */
    static double fromMiddle(int x, int z) {
        return Math.sqrt(x * x + z * z);
    }

    /**
     * The Skyport: the plaza on its rock; a ring of polished andesite; the pad, two steps of quartz, a sea
     * lantern under the generator; the masts; the crates.
     */
    private static void port(MapKit.Canvas c) {
        MapKit.Shape shape = portShape();
        new MapKit.Island(SEED + 2).top(PLAZA).edge(RIM).soil(STONE, 1).rock(ROCK).tip(TIP).depth(11, 1.0)
                .build(c, shape, FLOOR);
        int r = PORT_RADIUS;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = fromMiddle(x, z);
                if (d >= MAST + 0.5 && d < MAST + 1.5) {
                    c.set(x, FLOOR, z, Material.STONE, POLISHED_ANDESITE);
                }
                if (d <= PAD + 0.5) {
                    boolean mark = d >= PAD - 0.5 && (x == 0 || z == 0 || Math.abs(x) == Math.abs(z));
                    c.set(x, FLOOR + 1, z, Material.QUARTZ_BLOCK, mark ? CHISELED_QUARTZ : 0);
                }
            }
        }
        MapKit.fill(c, -1, PAD_TOP, -1, 1, PAD_TOP, 1, Material.QUARTZ_BLOCK, 0);
        c.set(0, PAD_TOP, 0, Material.SEA_LANTERN, 0);
        for (int side = -1; side <= 1; side += 2) {
            MapKit.lamp(c, side * MAST, Y, -MAST, MAST_HEIGHT, Material.LOG, MapKit.SPRUCE, Material.GLOWSTONE, 0);
            c.set(side * MAST, Y + MAST_HEIGHT - 1, -MAST - 1, Material.FENCE, 0);
            c.set(side * MAST, Y + MAST_HEIGHT - 1, -MAST + 1, Material.FENCE, 0);
        }
        for (int[] crate : CRATES) {
            crate(c, crate[0], crate[1], crate[2]);
        }
    }

    /** A crate of jungle planks; a second one on it of oak with bark all round. */
    private static void crate(MapKit.Canvas c, int x, int z, int height) {
        c.set(x, Y, z, Material.WOOD, MapKit.JUNGLE);
        if (height > 1) {
            c.set(x, Y + 1, z, Material.LOG, MapKit.OAK | BARK);
        }
    }

    /**
     * The gangway on the left of the north lane (the south one turned): a mast of spruce on the rim, a
     * ladder up its side, the gangway three blocks wide out over the void towards the ship, a rail each side.
     */
    private static void gangway(MapKit.Canvas c) {
        int x = GANGWAY_X;
        for (int y = Y; y < GANGWAY_Y; y++) {
            c.set(x, y, -GANGWAY_FROM, Material.LOG, MapKit.SPRUCE);
        }
        for (int y = Y; y <= GANGWAY_Y; y++) {
            c.set(x, y, 1 - GANGWAY_FROM, Material.LADDER, LADDER_SOUTH);
        }
        for (int z = -GANGWAY_FROM; z >= -GANGWAY_TO; z--) {
            for (int dx = -2; dx <= 2; dx++) {
                boolean rail = Math.abs(dx) == 2;
                c.set(x + dx, GANGWAY_Y, z, Material.WOOD, rail ? MapKit.DARK_OAK : MapKit.SPRUCE);
                if (rail) {
                    c.set(x + dx, GANGWAY_Y + 1, z, Material.FENCE, 0);
                }
            }
        }
    }

    // --- The barge, the buoy --------------------------------------------------------------------------------

    /**
     * The barge of the north team, on the right of its ship: a raft of spruce, a beam of dark oak round
     * it, a small hull under it; the generator on a sea lantern in its middle; four crates round it, a
     * rope on each up to the barge's balloon, white with a band of the team's wool.
     */
    private static void barge(HalfTurn map, MapKit.Canvas c) {
        int cx = -BARGE_X;
        int cz = -BARGE_U;
        int h = BARGE_HALF;
        MapKit.Shape raft = MapKit.rect(cx - h, cz - h, cx + h, cz + h, 3);
        for (int x = cx - h; x <= cx + h; x++) {
            for (int z = cz - h; z <= cz + h; z++) {
                double in = raft.inside(x, z);
                if (in <= 0) {
                    continue;
                }
                if (in <= 1) {
                    c.set(x, FLOOR, z, Material.LOG_2, DARK_OAK_LOG | BARK);
                } else {
                    c.set(x, FLOOR, z, Material.WOOD, MapKit.SPRUCE);
                    c.set(x, FLOOR - 1, z, Material.WOOD, MapKit.DARK_OAK);
                }
                if (in > 2) {
                    map.teamFill(x, FLOOR - 2, z, x, FLOOR - 2, z, Material.STAINED_CLAY, RED, BLUE);
                }
                if (in > 3) {
                    c.set(x, FLOOR - 3, z, Material.LOG_2, DARK_OAK_LOG | BARK);
                }
            }
        }
        c.set(cx, FLOOR, cz, Material.SEA_LANTERN, 0);
        int r = (int) Math.ceil(BARGE_BALLOON_R);
        int ry = (int) Math.ceil(BARGE_BALLOON_RY);
        for (int x = -r; x <= r; x++) {
            for (int y = -ry; y <= ry; y++) {
                for (int z = -r; z <= r; z++) {
                    if (!shell(RagoSkyportMap::inBargeBalloon, x, y, z)) {
                        continue;
                    }
                    if (y == 0) {
                        map.teamFill(cx + x, BARGE_BALLOON_Y, cz + z, cx + x, BARGE_BALLOON_Y, cz + z, Material.WOOL, RED, BLUE);
                    } else {
                        c.set(cx + x, BARGE_BALLOON_Y + y, cz + z, Material.WOOL, 0);
                    }
                }
            }
        }
        for (int dx = -BARGE_ROPE; dx <= BARGE_ROPE; dx += 2 * BARGE_ROPE) {
            for (int dz = -BARGE_ROPE; dz <= BARGE_ROPE; dz += 2 * BARGE_ROPE) {
                crate(c, cx + dx, cz + dz, 1);
                for (int y = Y + 1; y < BARGE_BALLOON_Y && c.at(cx + dx, y, cz + dz) == null; y++) {
                    c.set(cx + dx, y, cz + dz, Material.FENCE, 0);
                }
            }
        }
    }

    /** True if (x, y, z), from the middle of the barge's balloon, is in it. */
    static boolean inBargeBalloon(int x, int y, int z) {
        double a = x / BARGE_BALLOON_R;
        double b = y / BARGE_BALLOON_RY;
        double d = z / BARGE_BALLOON_R;
        return a * a + b * b + d * d <= 1;
    }

    /** The buoy on the right of the north lane: a raft of logs, a white float under it, a lamp on a post. */
    private static void buoy(MapKit.Canvas c) {
        int x = -BUOY_X;
        int z = -BUOY_U;
        MapKit.fill(c, x - 1, BUOY_TOP, z - 1, x + 1, BUOY_TOP, z + 1, Material.LOG, MapKit.OAK | BARK);
        c.set(x, BUOY_TOP - 1, z, Material.WOOL, 0);
        MapKit.lamp(c, x, BUOY_TOP + 1, z, 2, Material.FENCE, 0, Material.GLOWSTONE, 0);
    }

    // --- The points --------------------------------------------------------------------------------------

    /**
     * The points {@link EmeraldRushGame} reads: each team's spawn on its wool facing the middle, its
     * emerald block on the hatch, its forge point on the spawn (no forge), its shop on the stall facing
     * the deck, no upgrades; the generator of the Skyport on the pad; each team's barge.
     */
    static void layout(BedwarsMap map) {
        map.diamonds().clear();
        for (int side = 0; side < TEAMS.length; side++) {
            boolean south = side == 1;
            BedwarsMap.Team team = map.team(TEAMS[side]);
            MapPoint spawn = HalfTurn.point(0, Y, -SPAWN, south, south ? 180f : 0f);
            int[] block = south ? HalfTurn.turn(0, -BLOCK) : new int[] {0, -BLOCK};
            team.spawn = spawn;
            team.bed = new MapPoint(block[0], Y, block[1], 0f, 0f);
            team.generator = spawn;
            team.shop = HalfTurn.point(SHOP_X, Y, -SHOP_U, south, south ? -90f : 90f);
            team.upgrades = null;
            map.diamonds().add(HalfTurn.point(-BARGE_X, Y, -BARGE_U, south, 0f));
        }
        map.emeralds().clear();
        map.emeralds().add(new MapPoint(0.5, PAD_TOP + 1, 0.5, 0f, 0f));
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
