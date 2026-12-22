package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A second map for Living Bed in the style of Minemen and Hypixel, made by the plugin (Abel, 21/12:
 * « Améliore toutes les maps, crée des maps de fou en t'inspirant de Minemen et Hypixel »): Rago
 * Foundry, two brick works face to face over the void across a great engine, the south side the north
 * one turned half a turn round the middle block ({@link HalfTurn}). Living Bed is a game of Bed Wars
 * with no bed ({@link LivingBedGame}): it plays any map of two teams with a forge, a shop, upgrades,
 * diamonds and emeralds. The measures are those of the Rago Haven ({@link LivingBedMap}), the known
 * 3v3 and 4v4 maps: an island of 25 by 24 for each team, {@value #LANE_GAP} blocks of void from it to the
 * middle, its own diamond island off its side, two emerald generators in the middle, a build limit
 * twenty blocks over the floor.
 *
 * <ul>
 * <li>each Works, red north and blue south: a yard of stone bricks, cobblestone and bricks edged with
 * the team's clay, on a deep underside of rock (coal and iron ore, terracotta in it); a road to the front; the spawn on the team's wool, the forge
 * behind it on iron; the shop on its left and the upgrades on its right, each under an awning of the
 * team's wool; a brick tower at each front corner (a ladder up it, a view down the bridges, a chimney
 * on its back corner); at the back the Boiler House, a hall of bricks with a door at its front and at
 * its back, the throne in it (the bed point, where a Captain may sit), a hatch to its roof;</li>
 * <li>the Engine, in the middle, two blocks higher: a round island, a ring of bricks, the boiler in its middle (a tower
 * of bricks banded with iron, gold at its top), an arm out from it towards each emerald generator, a
 * piston rod under it; each generator between two posts of iron bars; crates for cover;</li>
 * <li>for each team: on its left the Crane (a lattice tower, the high ground, a ladder up inside, its
 * jib out over the void with a hook); on its right its Mine (the diamond generator, a hill of rock
 * with the mouth of a mine and its rails) and, on the way from the Mine to the middle line, the Slag
 * Heap, a low island; at each end of the middle line a Gasholder, a round island in the frame of a gas
 * tank, to stand in. Each side of the map is a chain of islands from one team's Crane to the other's
 * Mine, the flank route.</li>
 * </ul>
 * No block that falls, flows, grows or pops. The design is a choice of Claude, to set in game with
 * Abel. Played by the two modes of Living Bed, beside Rago Haven (config.yml).
 */
final class RagoFoundryMap {

    static final String WORLD = "RagoFoundry";
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;

    // --- The Works (the north one; the south one the same turned) --------------------------------------

    /** The front and the back of each team's island, this far from the middle; half its width. */
    static final int BASE_FRONT = 44;
    static final int BASE_BACK = 67;
    static final int BASE_HALF = 12;
    private static final int BASE_CORNER = 4;
    static final int SPAWN = 52;
    static final int FORGE = 56;
    /** The shop on the left (x = +STALL_X on the north side), the upgrades on the right, this far from the middle. */
    static final int STALL_U = 51;
    static final int STALL_X = 6;
    /** The Boiler House: its front and back walls, half its width, its roof; the throne; the hatch. */
    static final int HOUSE_FRONT = 59;
    static final int HOUSE_BACK = 65;
    static final int HOUSE_HALF = 5;
    static final int HOUSE_ROOF = Y + 4;
    static final int THRONE = 63;
    static final int HATCH_X = -4;
    /** The towers at the front corners: their middles, the top one stands on; the chimney on each. */
    static final int TOWER_U = 46;
    static final int TOWER_X = 9;
    static final int TOWER_TOP = Y + 4;
    static final int STACK_TOP = TOWER_TOP + 6;

    // --- The Engine ------------------------------------------------------------------------------------

    static final int ENGINE_RADIUS = 14;
    static final int ENGINE_FLOOR = FLOOR + 2;
    static final int ENGINE_Y = ENGINE_FLOOR + 1;
    /** The emerald generators on the middle line, this far each way. */
    static final int EMERALD_X = 8;
    static final double BOILER_RADIUS = 2.5;
    static final int BOILER_TOP = ENGINE_Y + 7;
    /** The arms from the boiler: their height, how far out they reach (the piston rod under the end). */
    static final int ARM_Y = ENGINE_Y + 4;
    static final int ARM_TO = 5;
    /** The crates on the Engine (the north half; the south one turned): x, z, height. */
    static final int[][] CRATES = {{-5, -9, 2}, {5, -9, 1}, {-11, -5, 1}, {11, -5, 2}};
    static final int LANE_GAP = BASE_FRONT - ENGINE_RADIUS - 1;

    // --- The islands round it ----------------------------------------------------------------------------

    /** The Gasholders at the ends of the middle line. */
    static final int GAS_X = 24;
    static final int GAS_RADIUS = 4;
    static final int GAS_FLOOR = FLOOR + 1;
    static final int GAS_TOP = GAS_FLOOR + 6;
    /** Each team's Crane, on its left (x = +CRANE_X on the north side). */
    static final int CRANE_X = 19;
    static final int CRANE_U = 26;
    static final int CRANE_RADIUS = 4;
    static final int CRANE_TOP = Y + 6;
    static final int JIB = 6;
    /** Each team's Slag Heap, on its right (x = -SLAG_X on the north side), lower than the floor. */
    static final int SLAG_X = 25;
    static final int SLAG_U = 19;
    static final int SLAG_RADIUS = 3;
    static final int SLAG_FLOOR = FLOOR - 2;
    /** Each team's Mine and its diamond generator, on its right (x = -MINE_X on the north side). */
    static final int MINE_X = 28;
    static final int MINE_U = 38;
    static final int MINE_RADIUS = 6;

    static final int BUILD_LIMIT = FLOOR + 20;
    static final int VOID_Y = FLOOR - 24;
    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private static final long SEED = 0xF0D7E5L;
    private static final int ANDESITE = 5;
    private static final int POLISHED_ANDESITE = 6;
    private static final int CRACKED_BRICKS = 2;
    private static final int CHISELED_BRICKS = 3;
    private static final int STONE_BRICK_SLAB = 5;
    private static final int DARK_OAK_LOG = 1;
    private static final int BARK = 12;
    /** Ladders: facing south (on the block north of it), west (on the block east), east (on the block west). */
    private static final int LADDER_SOUTH = 3;
    private static final int LADDER_WEST = 4;
    private static final int LADDER_EAST = 5;
    /** Stairs ascending to the north: a seat looking south. */
    private static final int STAIRS_NORTH = 3;
    private static final int RAILS_EAST_WEST = 1;
    private static final int BROWN = 12;
    private static final int RED = TeamColor.RED.woolData();
    private static final int BLUE = TeamColor.BLUE.woolData();

    static final MapKit.Palette YARD = MapKit.Palette.of(Material.SMOOTH_BRICK, 0, 6).and(Material.COBBLESTONE, 0, 2)
            .and(Material.STONE, ANDESITE, 2).and(Material.SMOOTH_BRICK, CRACKED_BRICKS, 1).and(Material.BRICK, 0, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.STONE, POLISHED_ANDESITE, 3).and(Material.SMOOTH_BRICK, 0, 1);
    static final MapKit.Palette ROAD = MapKit.Palette.of(Material.STONE, POLISHED_ANDESITE, 3).and(Material.SMOOTH_BRICK, 0, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.STONE, 0, 3).and(Material.COBBLESTONE, 0, 1);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, 0, 4).and(Material.STONE, ANDESITE, 2)
            .and(Material.COBBLESTONE, 0, 2).and(Material.COAL_ORE, 0, 2).and(Material.IRON_ORE, 0, 1)
            .and(Material.HARD_CLAY, 0, 2).and(Material.STAINED_CLAY, BROWN, 1);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.COBBLESTONE, 0, 2).and(Material.COAL_BLOCK, 0, 1);
    /** Slag: coal and cobblestone. */
    static final MapKit.Palette SLAG = MapKit.Palette.of(Material.COAL_BLOCK, 0, 2).and(Material.COBBLESTONE, 0, 2)
            .and(Material.STONE, ANDESITE, 1);
    /** Bricks, a few of them nether bricks: soot. */
    static final MapKit.Palette BRICKS = MapKit.Palette.of(Material.BRICK, 0, 9).and(Material.NETHER_BRICK, 0, 1);

    private RagoFoundryMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        works(map, c);
        engine(c);
        gasholder(c);
        crane(c);
        slagHeap(c);
        mine(map, c);
        return plan;
    }

    /** Air in this box of the north side and in the same box turned to the south. */
    private static void clear(HalfTurn map, int x1, int y1, int z1, int x2, int y2, int z2) {
        map.plan.clear(x1, y1, z1, x2, y2, z2);
        map.plan.clear(-x1, y1, -z1, -x2, y2, -z2);
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(YARD).edge(RIM).soil(SOIL, 1).rock(ROCK).tip(TIP);
    }

    // --- The Works -----------------------------------------------------------------------------------------

    /** The north team's island: a rectangle with round corners. */
    static MapKit.Shape baseShape() {
        return MapKit.rect(-BASE_HALF, -BASE_BACK, BASE_HALF, -BASE_FRONT, BASE_CORNER);
    }

    /**
     * The Works' ways (the north one), kept clear of decor: the road from the front to the spawn and the
     * forge; the row of the stalls; the way through the Boiler House, past the throne, out its back.
     */
    static boolean way(int x, int u) {
        boolean road = Math.abs(x) <= 2 && u >= BASE_FRONT && u <= FORGE + 1;
        boolean stalls = Math.abs(x) <= STALL_X && u == STALL_U;
        boolean house = x == 0 && u > FORGE && u <= HOUSE_BACK && u != THRONE;
        return road || stalls || house;
    }

    /**
     * A team's Works (the north one): the island; the road; the spawn on the team's wool, the forge on
     * iron; the stalls; the towers; the Boiler House; barrels, coal and lamps.
     */
    private static void works(HalfTurn map, MapKit.Canvas c) {
        MapKit.Shape shape = baseShape();
        island(1).depth(10, 1.0).build(c, shape, FLOOR);
        int[] box = shape.box();
        for (int x = box[0]; x <= box[2]; x++) {
            for (int z = box[1]; z <= box[3]; z++) {
                boolean in = shape.inside(x, z) > 0;
                boolean rim = in && (shape.inside(x + 1, z) <= 0 || shape.inside(x - 1, z) <= 0 || shape.inside(x, z + 1) <= 0
                        || shape.inside(x, z - 1) <= 0);
                if (rim) {
                    map.teamFill(x, FLOOR, z, x, FLOOR, z, Material.STAINED_CLAY, RED, BLUE);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int u = BASE_FRONT + 1; u < SPAWN - 1; u++) {
                ROAD.put(c, x, FLOOR, -u, SEED + 3);
            }
        }
        map.teamFill(-1, FLOOR, -SPAWN - 1, 1, FLOOR, 1 - SPAWN, Material.WOOL, RED, BLUE);
        MapKit.fill(c, -1, FLOOR, -FORGE - 1, 1, FLOOR, 1 - FORGE, Material.IRON_BLOCK, 0);
        for (int side = -1; side <= 1; side += 2) {
            stall(map, c, side * STALL_X);
            tower(c, side);
            MapKit.lamp(c, side * 4, Y, -BASE_FRONT - 1, 3, Material.IRON_FENCE, 0, Material.GLOWSTONE, 0);
            MapKit.boulder(c, side * 9, Y, -BASE_BACK + 3, 1.6, 1.2, 1.6, SLAG, SEED + 10 + side);
            c.set(side * 10, Y, 1 - HOUSE_FRONT, Material.LOG, MapKit.SPRUCE);
            c.set(side * 10, Y, -HOUSE_FRONT, Material.LOG, MapKit.SPRUCE);
            c.set(side * 10, Y + 1, -HOUSE_FRONT, Material.LOG, MapKit.SPRUCE);
            c.set(side * 11, Y, 1 - HOUSE_FRONT, Material.LOG, MapKit.OAK | BARK);
        }
        house(map, c);
    }

    /** A stall at (x, -STALL_U): dark oak boards, a post at each corner, an awning of the team's wool. */
    private static void stall(HalfTurn map, MapKit.Canvas c, int x) {
        int z = -STALL_U;
        MapKit.fill(c, x - 1, FLOOR, z - 1, x + 1, FLOOR, z + 1, Material.WOOD, MapKit.DARK_OAK);
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                MapKit.fill(c, x + dx, Y, z + dz, x + dx, Y + 1, z + dz, Material.FENCE, 0);
            }
        }
        map.teamFill(x - 1, Y + 2, z - 1, x + 1, Y + 2, z + 1, Material.WOOL, RED, BLUE);
    }

    /**
     * The tower at a front corner (side -1: west, 1: east): three by three of bricks up to the top one
     * stands on, a band of stone bricks, a ladder up its inner face, a chimney on its back outer corner.
     */
    private static void tower(MapKit.Canvas c, int side) {
        int x = side * TOWER_X;
        int z = -TOWER_U;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = Y; y <= TOWER_TOP; y++) {
                    if (y == Y + 2) {
                        c.set(x + dx, y, z + dz, Material.SMOOTH_BRICK, CHISELED_BRICKS);
                    } else {
                        BRICKS.put(c, x + dx, y, z + dz, SEED + 20);
                    }
                }
            }
        }
        for (int y = Y; y <= TOWER_TOP; y++) {
            c.set(x - side * 2, y, z, Material.LADDER, side > 0 ? LADDER_WEST : LADDER_EAST);
        }
        for (int y = TOWER_TOP + 1; y < STACK_TOP; y++) {
            BRICKS.put(c, x + side, y, z - 1, SEED + 21);
        }
        c.set(x + side, STACK_TOP, z - 1, Material.COAL_BLOCK, 0);
        c.set(x + side, TOWER_TOP + 1, z + 1, Material.GLOWSTONE, 0);
    }

    /**
     * The Boiler House: walls of bricks, pillars of chiseled stone bricks at its corners, windows of iron
     * bars, a door at its front and at its back (on the middle line), a roof of stone bricks with a
     * parapet, the throne (stairs between two posts) at the bed point, a boiler of iron behind it, a
     * ladder up the back wall to the hatch in the roof.
     */
    private static void house(HalfTurn map, MapKit.Canvas c) {
        int h = HOUSE_HALF;
        for (int u = HOUSE_FRONT; u <= HOUSE_BACK; u++) {
            for (int x = -h; x <= h; x++) {
                boolean end = u == HOUSE_FRONT || u == HOUSE_BACK;
                boolean side = Math.abs(x) == h;
                if (end || side) {
                    for (int y = Y; y < HOUSE_ROOF; y++) {
                        boolean window = y == Y + 1 && (end ? Math.abs(x) == 3 : u == HOUSE_FRONT + 2 || u == HOUSE_BACK - 2);
                        if (end && side) {
                            c.set(x, y, -u, Material.SMOOTH_BRICK, CHISELED_BRICKS);
                        } else if (window) {
                            c.set(x, y, -u, Material.IRON_FENCE, 0);
                        } else {
                            BRICKS.put(c, x, y, -u, SEED + 30);
                        }
                    }
                }
                c.set(x, HOUSE_ROOF, -u, Material.SMOOTH_BRICK, 0);
                if ((end || side) && Math.floorMod(x + u, 2) == 0) {
                    c.set(x, HOUSE_ROOF + 1, -u, Material.STEP, STONE_BRICK_SLAB);
                }
            }
        }
        for (int u : new int[] {HOUSE_FRONT, HOUSE_BACK}) {
            clear(map, 0, Y, -u, 0, Y + 1, -u);
        }
        c.set(0, HOUSE_ROOF - 1, -HOUSE_FRONT, Material.GLOWSTONE, 0);
        c.set(0, Y, -THRONE, Material.QUARTZ_STAIRS, STAIRS_NORTH);
        c.set(-1, Y, -THRONE, Material.FENCE, 0);
        c.set(1, Y, -THRONE, Material.FENCE, 0);
        MapKit.fill(c, -2, Y, -HOUSE_BACK + 1, -1, Y + 2, -HOUSE_BACK + 1, Material.IRON_BLOCK, 0);
        c.set(2, Y, -HOUSE_BACK + 1, Material.IRON_BLOCK, 0);
        c.set(2, Y + 1, -HOUSE_BACK + 1, Material.IRON_BLOCK, 0);
        for (int y = Y; y <= HOUSE_ROOF; y++) {
            c.set(HATCH_X, y, 1 - HOUSE_BACK, Material.LADDER, LADDER_SOUTH);
        }
    }

    // --- The Engine ----------------------------------------------------------------------------------------

    /** The distance of the block (x, z) from the middle one. */
    static double fromMiddle(int x, int z) {
        return Math.sqrt(x * x + z * z);
    }

    /**
     * The Engine: the round island two blocks up; a ring of polished andesite; the boiler; an arm and a
     * piston rod towards each emerald generator; the posts of each generator; crates; lamps.
     */
    private static void engine(MapKit.Canvas c) {
        island(2).depth(11, 1.0).build(c, MapKit.ellipse(0, 0, ENGINE_RADIUS, ENGINE_RADIUS, 0.6, SEED + 40), ENGINE_FLOOR);
        int r = ENGINE_RADIUS + 1;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = fromMiddle(x, z);
                if (d >= 5.5 && d < 6.5 && c.at(x, ENGINE_FLOOR, z) != null) {
                    c.set(x, ENGINE_FLOOR, z, Material.BRICK, 0);
                } else if (d >= 11.5 && d < 12.5 && c.at(x, ENGINE_FLOOR, z) != null) {
                    c.set(x, ENGINE_FLOOR, z, Material.STONE, POLISHED_ANDESITE);
                }
                if (d <= BOILER_RADIUS) {
                    for (int y = ENGINE_Y; y <= BOILER_TOP; y++) {
                        boolean band = y == ENGINE_Y + 2 || y == ENGINE_Y + 5;
                        if (y == BOILER_TOP) {
                            c.set(x, y, z, d <= 1 ? Material.COAL_BLOCK : Material.GOLD_BLOCK, 0);
                        } else if (band) {
                            c.set(x, y, z, Material.IRON_BLOCK, 0);
                        } else {
                            BRICKS.put(c, x, y, z, SEED + 41);
                        }
                    }
                }
            }
        }
        for (int x = 3; x <= ARM_TO; x++) {
            c.set(x, ARM_Y, 0, Material.IRON_BLOCK, 0);
        }
        for (int y = ENGINE_Y; y < ARM_Y; y++) {
            c.set(ARM_TO, y, 0, Material.FENCE, 0);
        }
        for (int z = -2; z <= 2; z += 4) {
            MapKit.lamp(c, EMERALD_X, ENGINE_Y, z, 3, Material.IRON_FENCE, 0, Material.GLOWSTONE, 0);
        }
        c.set(EMERALD_X, ENGINE_FLOOR, 0, Material.SEA_LANTERN, 0);
        for (int[] crate : CRATES) {
            c.set(crate[0], ENGINE_Y, crate[1], Material.WOOD, MapKit.JUNGLE);
            if (crate[2] > 1) {
                c.set(crate[0], ENGINE_Y + 1, crate[1], Material.LOG, MapKit.OAK | BARK);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            MapKit.lamp(c, side * 9, ENGINE_Y, -9, 3, Material.IRON_FENCE, 0, Material.GLOWSTONE, 0);
        }
    }

    // --- The islands round it --------------------------------------------------------------------------------

    /**
     * The Gasholder at the east end of the middle line (the west one turned): a round island, the frame
     * of a gas tank on it (eight posts of iron bars, a ring of iron at their top), room inside.
     */
    private static void gasholder(MapKit.Canvas c) {
        island(50).depth(7, 1.0).build(c, MapKit.ellipse(GAS_X, 0, GAS_RADIUS, GAS_RADIUS, 0.4, SEED + 51), GAS_FLOOR);
        int[][] posts = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {2, 2}, {2, -2}, {-2, 2}, {-2, -2}};
        for (int[] p : posts) {
            for (int y = GAS_FLOOR + 1; y < GAS_TOP; y++) {
                c.set(GAS_X + p[0], y, p[1], Material.IRON_FENCE, 0);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d >= 2.5 && d < 3.5) {
                    c.set(GAS_X + dx, GAS_TOP, dz, Material.IRON_BLOCK, 0);
                }
            }
        }
        c.set(GAS_X, GAS_FLOOR, 0, Material.SEA_LANTERN, 0);
    }

    /**
     * The Crane on the left of the north team: a round island; a lattice tower of three by three (iron at
     * its corners, iron bars between, a brick face for the ladder inside, a door towards the middle); a
     * platform of dark oak on its top, a rail round it; its jib out over the void towards the middle, a
     * hook on a chain at its end.
     */
    private static void crane(MapKit.Canvas c) {
        int cx = CRANE_X;
        int cz = -CRANE_U;
        island(60).depth(8, 1.0).build(c, MapKit.ellipse(cx, cz, CRANE_RADIUS, CRANE_RADIUS, 0.4, SEED + 61), FLOOR);
        for (int y = Y; y < CRANE_TOP; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    boolean corner = dx != 0 && dz != 0;
                    if (corner) {
                        c.set(cx + dx, y, cz + dz, Material.IRON_BLOCK, 0);
                    } else if (dz == -1) {
                        BRICKS.put(c, cx, y, cz - 1, SEED + 62);
                    } else if (dz == 1 && y <= Y + 1) {
                        continue; // the door, towards the middle
                    } else {
                        c.set(cx + dx, y, cz + dz, Material.IRON_FENCE, 0);
                    }
                }
            }
            c.set(cx, y, cz, Material.LADDER, LADDER_SOUTH);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) {
                    continue; // the hatch, the top of the ladder
                }
                c.set(cx + dx, CRANE_TOP, cz + dz, Material.WOOD, MapKit.DARK_OAK);
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (edge && !(dz == 2 && dx == 0)) {
                    c.set(cx + dx, CRANE_TOP + 1, cz + dz, Material.FENCE, 0);
                }
            }
        }
        c.set(cx, CRANE_TOP, cz, Material.LADDER, LADDER_SOUTH);
        for (int dz = 3; dz < 3 + JIB; dz++) {
            c.set(cx, CRANE_TOP, cz + dz, Material.IRON_BLOCK, 0);
        }
        int end = cz + 2 + JIB;
        for (int y = CRANE_TOP - 1; y > CRANE_TOP - 5; y--) {
            c.set(cx, y, end, Material.FENCE, 0);
        }
        c.set(cx, CRANE_TOP - 5, end, Material.IRON_BLOCK, 0);
    }

    /** The Slag Heap on the right of the north team: a low round island, a heap of coal and cobblestone on it. */
    private static void slagHeap(MapKit.Canvas c) {
        int cx = -SLAG_X;
        int cz = -SLAG_U;
        island(70).top(SLAG).edge(SLAG).depth(5, 1.0)
                .build(c, MapKit.ellipse(cx, cz, SLAG_RADIUS, SLAG_RADIUS, 0.3, SEED + 71), SLAG_FLOOR);
        MapKit.boulder(c, cx - 1, SLAG_FLOOR + 1, cz - 1, 1.5, 1.6, 1.5, SLAG, SEED + 72);
    }

    /**
     * The Mine of the north team, on its right: a round island; the diamond generator on a sea lantern in
     * its middle; a hill of rock on its outer side, the mouth of a mine in it framed with logs, rails out
     * of it; a pile of ore.
     */
    private static void mine(HalfTurn map, MapKit.Canvas c) {
        int cx = -MINE_X;
        int cz = -MINE_U;
        island(80).depth(9, 1.0).build(c, MapKit.ellipse(cx, cz, MINE_RADIUS, MINE_RADIUS, 0.5, SEED + 81), FLOOR);
        c.set(cx, FLOOR, cz, Material.SEA_LANTERN, 0);
        MapKit.boulder(c, cx - 5, Y + 1, cz, 2.5, 3.0, 3.5, ROCK, SEED + 82);
        for (int y = FLOOR; y >= FLOOR - 1; y--) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dx = -7; dx <= -3; dx++) {
                    if (c.at(cx + dx, y, cz + dz) == null && c.at(cx + dx, y + 2, cz + dz) != null) {
                        ROCK.put(c, cx + dx, y, cz + dz, SEED + 83);
                    }
                }
            }
        }
        int mouth = cx - 3;
        for (int dx = -4; dx <= 0; dx++) {
            clear(map, mouth + dx, Y, cz, mouth + dx, Y + 1, cz);
            c.set(mouth + dx, FLOOR, cz, Material.COBBLESTONE, 0);
        }
        for (int dz = -1; dz <= 1; dz += 2) {
            MapKit.fill(c, mouth, Y, cz + dz, mouth, Y + 1, cz + dz, Material.LOG, MapKit.SPRUCE);
        }
        MapKit.fill(c, mouth, Y + 2, cz - 1, mouth, Y + 2, cz + 1, Material.LOG, MapKit.SPRUCE | MapKit.LOG_Z);
        for (int dx = -2; dx <= 1; dx++) {
            c.set(mouth + dx, Y, cz, Material.RAILS, RAILS_EAST_WEST);
        }
        MapKit.boulder(c, cx + 3, Y, cz + 3, 1.2, 1.0, 1.2, MapKit.Palette.of(Material.COAL_ORE, 0, 2)
                .and(Material.IRON_ORE, 0, 1), SEED + 84);
    }

    // --- The points --------------------------------------------------------------------------------------

    /**
     * The points of a map of Bed Wars for two teams: each team's spawn on its wool facing the middle, its
     * bed point on the throne, its forge behind the spawn, its shop on its left and its upgrades on its
     * right, facing the road; the two emerald generators of the Engine; each team's Mine.
     */
    static void layout(BedwarsMap map) {
        map.diamonds().clear();
        for (int side = 0; side < TEAMS.length; side++) {
            boolean south = side == 1;
            BedwarsMap.Team team = map.team(TEAMS[side]);
            team.spawn = HalfTurn.point(0, Y, -SPAWN, south, south ? 180f : 0f);
            int[] throne = south ? HalfTurn.turn(0, -THRONE) : new int[] {0, -THRONE};
            team.bed = new MapPoint(throne[0], Y, throne[1], 0f, 0f);
            team.generator = HalfTurn.point(0, Y, -FORGE, south, 0f);
            team.shop = HalfTurn.point(STALL_X, Y, -STALL_U, south, south ? -90f : 90f);
            team.upgrades = HalfTurn.point(-STALL_X, Y, -STALL_U, south, south ? 90f : -90f);
            map.diamonds().add(HalfTurn.point(-MINE_X, Y, -MINE_U, south, 0f));
        }
        map.emeralds().clear();
        map.emeralds().add(new MapPoint(EMERALD_X + 0.5, ENGINE_Y, 0.5, 0f, 0f));
        map.emeralds().add(new MapPoint(-EMERALD_X + 0.5, ENGINE_Y, 0.5, 0f, 0f));
        map.setSpectators(new MapPoint(0.5, FLOOR + 28, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
