package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * A second map for Fireball Royale in the style of Minemen and Hypixel (Abel, 21/12: « crée des maps
 * de fou en t'inspirant de Minemen et Hypixel »; Minemen added eleven maps of Fireball Royale in one
 * season), made by the plugin: Rago Olympus, eight terraces of a temple in the sky over the void, two on
 * each side of a square, the same for each side turned a quarter turn round the middle block
 * ({@link QuarterTurn}), the two terraces of a side mirrors of each other. It has the points of
 * {@link RagoBlazeMap} (eight teams in the same colours and order, a loot chest by each spawn, a diamond
 * chest at each corner, a middle chest in each quarter of the middle), so Fireball Royale plays it as it
 * is; only its shapes and its looks are its own.
 *
 * <p>Open, as Minemen's maps of the season: no room inside anything, bigger platforms. The gaps are
 * those of Rago Blaze, for the fireballs: wider than a sprint jump ({@value #MIN_GAP} blocks of air at
 * least), short enough for an easy fireball jump ({@value #MAX_GAP} at most). From each terrace:
 * <ul>
 * <li>to the middle, a garden platform, then a stepping stone, open to the void;</li>
 * <li>to the other terrace of its side, the altar between them, a statue on it to hide behind;</li>
 * <li>to the terrace of the next side, a shrine at the corner of the square: a dais of two steps in the
 * open, the diamond chest on its top, four columns round it.</li>
 * </ul>
 * Each terrace: grass and paths of stone bricks on an underside of stone and diorite (marble); the spawn
 * at the back on the team's wool under a portico of quartz; the loot chest beside it; the bed in the
 * middle with its head towards the middle of the map, in the defense of Rago Blaze (end stone round the
 * bed, birch planks round it, which the game frees, {@link Defense#free}); olive trees at the front
 * corners, lamps, flowers.
 *
 * <p>The middle, the Acropolis: a disc of {@value #MID_RADIUS} blocks; a temple on two steps, a
 * colonnade of quartz on its top under a roof, gold over it; a middle chest in each quarter under an
 * arbor of olive leaves; broken columns on the axes (cover); olive trees.
 *
 * <p>Near the beds, from their height up, no block a game frees but the defense itself. The design is
 * a choice of Claude, to set in game with Abel. Played by the four modes of Fireball Royale and its cup, beside Rago Blaze (config.yml).
 */
final class RagoOlympusMap {

    static final String WORLD = "RagoOlympus";
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The two terraces of a side: their middles this far each side of the middle line of the side. */
    static final int ISLAND_X = 16;
    static final int ISLAND_HALF = 6;
    /** Each terrace goes from this far from the middle of the map (its back) to {@link #FRONT}. */
    static final int BACK = 54;
    static final int FRONT = 38;
    static final int SPAWN = 52;
    /** The foot of each bed, this far from the middle of the map; its head one block nearer. */
    static final int BED = 45;
    /** The loot chest of each terrace: this far out from the middle of the terrace, this far from the middle of the map. */
    static final int CHEST_OUT = 5;
    static final int CHEST = 52;
    /** The altar between the two terraces of a side: this far from the middle of the map. */
    static final int ALTAR = 46;
    /** The shrines: their middles on the diagonals, this far from the middle on each axis. */
    static final int SHRINE = 30;
    /** The top of the dais of a shrine: the diamond chest stands on it. */
    static final int DAIS = FLOOR + 2;
    /** The garden platform and the stepping stone of each terrace: this far out from the middle line of the side, this far from the middle. */
    static final int[] STEP_X = {10, 5};
    static final int[] STEP_Z = {29, 19};
    /** The middle, a disc of this radius (as {@link RagoBlazeMap#inDisc} counts it). */
    static final int MID_RADIUS = 11;
    /** The arbors of the middle chests, on the diagonals this far from the middle on each axis, their roof at this height. */
    static final int ARBOR = 6;
    static final int ARBOR_ROOF = FLOOR + 4;
    /** The gold on the roof of the temple. */
    static final int TEMPLE_TOP = FLOOR + 8;
    static final int MIN_GAP = 5;
    static final int MAX_GAP = 9;
    static final int BUILD_ABOVE = 16;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    static final int VOID_Y = FLOOR - 20;

    private static final long SEED = 0x0E1A3B5L;
    private static final int DIORITE = 3;
    private static final int ANDESITE = 5;
    private static final int MOSSY = 1;
    private static final int CRACKED = 2;
    private static final int CHISELED_QUARTZ = 1;
    private static final int PILLAR = 2;
    /** A pillar of quartz lying east-west. */
    private static final int PILLAR_X = 4;
    private static final int QUARTZ_SLAB = 7;

    static final MapKit.Palette TOP = MapKit.Palette.of(Material.GRASS, 0, 12).and(Material.STONE, DIORITE, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.GRASS, 0, 4).and(Material.STONE, DIORITE, 2)
            .and(Material.SMOOTH_BRICK, MOSSY, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.DIRT, 0);
    /** Marble: stone and diorite, a little andesite. */
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, DIORITE, 4).and(Material.STONE, 0, 3)
            .and(Material.STONE, ANDESITE, 1);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.STONE, DIORITE, 2).and(Material.QUARTZ_BLOCK, 0, 1);
    /** The paths: stone bricks, some mossy or cracked, quartz here and there. */
    static final MapKit.Palette PATH = MapKit.Palette.of(Material.SMOOTH_BRICK, 0, 5).and(Material.SMOOTH_BRICK, MOSSY, 2)
            .and(Material.SMOOTH_BRICK, CRACKED, 1).and(Material.QUARTZ_BLOCK, 0, 1);

    /** The teams by side (north, east, south, west) and by terrace (west of the side's middle line, east): those of Rago Blaze. */
    private static final TeamColor[][] TEAMS = {
        {TeamColor.RED, TeamColor.AQUA},
        {TeamColor.GREEN, TeamColor.WHITE},
        {TeamColor.BLUE, TeamColor.PINK},
        {TeamColor.YELLOW, TeamColor.GRAY},
    };

    private RagoOlympusMap() {
    }

    /** The team of a terrace: its side (0 north to 3 west) and its terrace (0 west of the north side's middle, 1 east). */
    static TeamColor team(int turns, int island) {
        return TEAMS[turns][island];
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        QuarterTurn map = new QuarterTurn(plan);
        MapKit.Canvas east = map.canvas();
        MapKit.Canvas west = mirror(east);
        acropolis(east);
        for (MapKit.Canvas c : new MapKit.Canvas[] {east, west}) {
            terrace(c);
            steps(c);
        }
        teamBlocks(plan);
        altar(east);
        shrine(east);
        return plan;
    }

    /**
     * What is drawn on this canvas drawn mirrored across the middle line of the north side (x to -x):
     * the west terrace of a side is the east one in a mirror; stairs going up east go up west, a bed
     * towards the east lies towards the west.
     */
    static MapKit.Canvas mirror(final MapKit.Canvas c) {
        return new MapKit.Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                c.set(-x, y, z, material, mirrored(material, data));
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return c.at(-x, y, z);
            }
        };
    }

    /** The data of a block seen in a mirror across the plane x = 0. */
    static int mirrored(Material material, int data) {
        if (material.name().endsWith("_STAIRS") && (data & 3) <= 1) {
            return (data & 4) | ((data & 3) ^ 1);
        }
        if (material == Material.BED_BLOCK && (data & 1) == 1) {
            return (data & 8) | ((data & 3) ^ 2);
        }
        return data;
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(TOP).edge(RIM).soil(SOIL, 2).rock(ROCK).tip(TIP);
    }

    /** The ways of the east terrace of the north side, kept clear of decor: round the defense, the spawn, the chest, the front. */
    static boolean way(int x, int z) {
        int u = x - ISLAND_X;
        boolean lanes = (Math.abs(u) == 3 || Math.abs(u) == 4) && z >= -SPAWN + 2 && z <= -FRONT;
        boolean back = Math.abs(u) <= 4 && z >= -SPAWN + 2 && z <= -SPAWN + 4;
        boolean front = Math.abs(u) <= 4 && z >= -FRONT - 3;
        boolean spawn = Math.abs(u) <= 3 && z <= -SPAWN + 2;
        boolean chest = Math.abs(u) <= CHEST_OUT + 1 && Math.abs(z + CHEST) <= 1;
        return lanes || back || front || spawn || chest;
    }

    /** The footprint of the east terrace of the north side. */
    static MapKit.Shape terraceShape() {
        return MapKit.rect(ISLAND_X - ISLAND_HALF, -BACK, ISLAND_X + ISLAND_HALF, -FRONT, 3);
    }

    /**
     * A terrace (the east one of the north side; the others the same turned or mirrored): the island,
     * the paths, the defense with its bed, the portico over the spawn, the olive trees, the lamps, the
     * flowers.
     */
    private static void terrace(MapKit.Canvas c) {
        MapKit.Shape shape = terraceShape();
        island(1).depth(9, 1.4).build(c, shape, FLOOR);
        int[] box = shape.box();
        for (int x = box[0]; x <= box[2]; x++) {
            for (int z = box[1]; z <= box[3]; z++) {
                if (way(x, z) && shape.inside(x, z) > 0) {
                    PATH.put(c, x, FLOOR, z, SEED + 2);
                }
            }
        }
        int x0 = ISLAND_X;
        // the defense of Rago Blaze: birch planks round end stone round the bed, its head towards the middle
        MapKit.fill(c, x0 - 2, Y, -BED - 2, x0 + 2, Y + 2, 3 - BED, Material.WOOD, MapKit.BIRCH);
        MapKit.fill(c, x0 - 1, Y, -BED - 1, x0 + 1, Y + 1, 2 - BED, Material.ENDER_STONE, 0);
        c.set(x0, Y, -BED, Material.BED_BLOCK, 0);
        c.set(x0, Y, 1 - BED, Material.BED_BLOCK, 8);
        // the portico over the spawn: four pillars of quartz, a roof of slabs, gold on its ridge
        for (int u : new int[] {-3, 3}) {
            for (int z : new int[] {-BACK, -SPAWN + 2}) {
                MapKit.fill(c, x0 + u, Y, z, x0 + u, Y + 2, z, Material.QUARTZ_BLOCK, PILLAR);
            }
        }
        MapKit.fill(c, x0 - 3, FLOOR + 4, -BACK, x0 + 3, FLOOR + 4, -SPAWN + 2, Material.STEP, QUARTZ_SLAB);
        MapKit.fill(c, x0 - 3, FLOOR + 4, -SPAWN + 2, x0 + 3, FLOOR + 4, -SPAWN + 2, Material.QUARTZ_BLOCK, CHISELED_QUARTZ);
        c.set(x0, FLOOR + 4, -SPAWN, Material.GLOWSTONE, 0);
        c.set(x0, FLOOR + 5, -SPAWN, Material.GOLD_BLOCK, 0);
        // olive trees at the front corners, lamps by the sides of the defense
        for (int u : new int[] {-5, 5}) {
            MapKit.tree(c, x0 + u, Y, -FRONT - 2, 4, 2.4, Material.LOG, MapKit.OAK, Material.LEAVES, MapKit.OAK, null, 0,
                    SEED + 10 + u);
            MapKit.fill(c, x0 + u, Y, -BED - 1, x0 + u, Y + 1, -BED - 1, Material.QUARTZ_BLOCK, PILLAR);
            c.set(x0 + u, Y + 2, -BED - 1, Material.GLOWSTONE, 0);
        }
        MapKit.plants(c, shape, Y, 0.25, MapKit.MEADOW, RagoOlympusMap::way, SEED + 20);
    }

    /**
     * The garden platform and the stepping stone of the east terrace of the north side, towards the
     * middle: the platform with a bush and flowers, the stone with a broken column at its edge.
     */
    private static void steps(MapKit.Canvas c) {
        MapKit.Shape garden = MapKit.ellipse(STEP_X[0], -STEP_Z[0], 3.0, 2.5, 0, SEED + 30);
        island(31).depth(6, 1.5).build(c, garden, FLOOR);
        MapKit.bush(c, STEP_X[0] + 1, Y, -STEP_Z[0] - 1, 1.3, Material.LEAVES, MapKit.OAK, SEED + 32);
        MapKit.plants(c, garden, Y, 0.3, MapKit.MEADOW, null, SEED + 33);
        MapKit.Shape stone = MapKit.ellipse(STEP_X[1], -STEP_Z[1], 2.0, 2.0, 0, SEED + 34);
        island(35).depth(5, 1.5).build(c, stone, FLOOR);
        MapKit.fill(c, STEP_X[1] + 1, Y, -STEP_Z[1] - 1, STEP_X[1] + 1, Y + 1, -STEP_Z[1] - 1, Material.QUARTZ_BLOCK, PILLAR);
    }

    /** The team's wool under each spawn and its clay under each defense, on each terrace in its own colour. */
    private static void teamBlocks(CtfMaps.Plan plan) {
        for (int turns = 0; turns < 4; turns++) {
            for (int island = 0; island < 2; island++) {
                int out = island == 0 ? -1 : 1;
                int colour = team(turns, island).woolData();
                fill(plan, turns, out * ISLAND_X - 1, -SPAWN - 1, out * ISLAND_X + 1, 1 - SPAWN, Material.WOOL, colour);
                fill(plan, turns, out * ISLAND_X - 2, -BED - 2, out * ISLAND_X + 2, 3 - BED, Material.STAINED_CLAY, colour);
            }
        }
    }

    /** Fills the floor from (x1, z1) to (x2, z2) of the north side, turned to its side. */
    private static void fill(CtfMaps.Plan plan, int turns, int x1, int z1, int x2, int z2, Material material, int data) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                int[] at = RagoBlazeMap.turn(x, z, turns);
                plan.set(at[0], FLOOR, at[1], material, data);
            }
        }
    }

    /** The altar between the two terraces of the north side: a round rock, a statue on it (a column, gold on its top). */
    private static void altar(MapKit.Canvas c) {
        MapKit.Shape shape = MapKit.ellipse(0, -ALTAR, 2.6, 2.6, 0, SEED + 40);
        island(41).depth(7, 1.6).build(c, shape, FLOOR);
        c.set(0, Y, -ALTAR, Material.QUARTZ_BLOCK, CHISELED_QUARTZ);
        MapKit.fill(c, 0, Y + 1, -ALTAR, 0, Y + 2, -ALTAR, Material.QUARTZ_BLOCK, PILLAR);
        c.set(0, Y + 3, -ALTAR, Material.GOLD_BLOCK, 0);
        MapKit.plants(c, shape, Y, 0.3, MapKit.MEADOW, null, SEED + 42);
    }

    /**
     * The shrine at the corner of the north side and the east one: a round rock; a dais of two steps,
     * five blocks and three; the diamond chest on its top, in the open; a column of quartz at each corner
     * of the dais, a light on it.
     */
    private static void shrine(MapKit.Canvas c) {
        int sx = SHRINE;
        int sz = -SHRINE;
        MapKit.Shape shape = MapKit.ellipse(sx, sz, 3.5, 3.5, 0, SEED + 50);
        island(51).depth(7, 1.6).build(c, shape, FLOOR);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (corner) {
                    MapKit.fill(c, sx + dx, Y, sz + dz, sx + dx, Y + 3, sz + dz, Material.QUARTZ_BLOCK, PILLAR);
                    c.set(sx + dx, Y + 4, sz + dz, Material.GLOWSTONE, 0);
                } else {
                    PATH.put(c, sx + dx, Y, sz + dz, SEED + 52);
                }
            }
        }
        MapKit.fill(c, sx - 1, DAIS, sz - 1, sx + 1, DAIS, sz + 1, Material.QUARTZ_BLOCK, 0);
        c.set(sx, DAIS, sz, Material.QUARTZ_BLOCK, CHISELED_QUARTZ);
    }

    /** True if (x, z) is in the disc of the middle. */
    static boolean inMiddle(int x, int z) {
        return RagoBlazeMap.inDisc(x, z, MID_RADIUS);
    }

    /**
     * The Acropolis (its north quarter; the others the same turned): the disc, paths across it and
     * round the temple; the temple on two steps with stairs of quartz up each, a colonnade on its top
     * under a roof of slabs, gold over it; the arbor of the middle chest; broken columns on the axis; an
     * olive tree.
     */
    private static void acropolis(MapKit.Canvas c) {
        MapKit.Shape disc = new MapKit.Shape() {
            @Override
            public double inside(int x, int z) {
                return inMiddle(x, z) ? Math.max(0.5, MID_RADIUS + 0.5 - Math.sqrt(x * x + z * z)) : -1;
            }

            @Override
            public int[] box() {
                return new int[] {-MID_RADIUS, -MID_RADIUS, MID_RADIUS, MID_RADIUS};
            }
        };
        island(60).depth(9, 1.0).build(c, disc, FLOOR);
        for (int x = -MID_RADIUS; x <= MID_RADIUS; x++) {
            for (int z = -MID_RADIUS; z <= 0; z++) {
                double far = Math.sqrt(x * x + z * z);
                boolean cross = Math.abs(x) <= 1 && far > 4;
                boolean ring = far >= 5.5 && far < 6.6;
                if (inMiddle(x, z) && (cross || ring)) {
                    PATH.put(c, x, FLOOR, z, SEED + 61);
                }
            }
        }
        // the temple: the lower step, the upper step, stairs of quartz up each on the axis
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                boolean edge = Math.abs(x) == 4 || Math.abs(z) == 4;
                c.set(x, Y, z, edge ? Material.QUARTZ_BLOCK : Material.SMOOTH_BRICK, edge ? CHISELED_QUARTZ : 0);
            }
        }
        MapKit.fill(c, -2, Y + 1, -2, 2, Y + 1, 2, Material.QUARTZ_BLOCK, 0);
        c.set(0, Y, -5, Material.QUARTZ_STAIRS, 2);
        c.set(0, Y + 1, -3, Material.QUARTZ_STAIRS, 2);
        // the colonnade: a pillar at each corner of the upper step, the roof, a light under it, gold on it
        for (int x : new int[] {-2, 2}) {
            for (int z : new int[] {-2, 2}) {
                MapKit.fill(c, x, Y + 2, z, x, Y + 5, z, Material.QUARTZ_BLOCK, PILLAR);
            }
        }
        MapKit.fill(c, -2, Y + 6, -2, 2, Y + 6, 2, Material.STEP, QUARTZ_SLAB);
        c.set(0, Y + 6, 0, Material.QUARTZ_BLOCK, CHISELED_QUARTZ);
        c.set(0, Y + 5, 0, Material.GLOWSTONE, 0);
        c.set(0, TEMPLE_TOP, 0, Material.GOLD_BLOCK, 0);
        // the arbor of the middle chest: four fence posts, a roof of leaves
        for (int x : new int[] {ARBOR - 1, ARBOR + 1}) {
            for (int z : new int[] {-ARBOR - 1, -ARBOR + 1}) {
                MapKit.fill(c, x, Y, z, x, ARBOR_ROOF - 1, z, Material.FENCE, 0);
            }
        }
        MapKit.fill(c, ARBOR - 1, ARBOR_ROOF, -ARBOR - 1, ARBOR + 1, ARBOR_ROOF, -ARBOR + 1, Material.LEAVES,
                MapKit.OAK | MapKit.NO_DECAY);
        c.set(ARBOR, ARBOR_ROOF, -ARBOR, Material.GLOWSTONE, 0);
        // broken columns on the axis (cover), one fallen
        MapKit.fill(c, -2, Y, -8, -2, Y + 2, -8, Material.QUARTZ_BLOCK, PILLAR);
        MapKit.fill(c, 2, Y, -8, 2, Y + 1, -8, Material.QUARTZ_BLOCK, PILLAR);
        MapKit.fill(c, -1, Y, -9, 1, Y, -9, Material.QUARTZ_BLOCK, PILLAR_X);
        MapKit.tree(c, 8, Y, -4, 4, 2.0, Material.LOG, MapKit.OAK, Material.LEAVES, MapKit.OAK, null, 0, SEED + 70);
        MapKit.plants(c, disc, Y, 0.18, MapKit.MEADOW, (x, z) -> Math.abs(x) <= 1 || Math.abs(z) <= 1
                || (Math.abs(Math.abs(x) - ARBOR) <= 1 && Math.abs(Math.abs(z) - ARBOR) <= 1), SEED + 71);
    }

    /** The middle of the block of the north side (x, z) turned to its side, at this height. */
    private static MapPoint point(int x, int y, int z, int turns, float yaw) {
        int[] at = RagoBlazeMap.turn(x, z, turns);
        return new MapPoint(at[0] + 0.5, y, at[1] + 0.5, yaw, 0f);
    }

    /**
     * The points of the map, as Rago Blaze's: each spawn at the back of its terrace, facing the middle;
     * each bed point on the foot of its bed; each generator point on the loot chest of its terrace (the
     * shop point on the spawn: no shop); the diamond points on the daises of the shrines, the emerald
     * points under the arbors of the middle.
     */
    static void layout(BedwarsMap map) {
        for (int turns = 0; turns < 4; turns++) {
            float yaw = 90f * turns;
            for (int island = 0; island < 2; island++) {
                int out = island == 0 ? -1 : 1;
                BedwarsMap.Team team = map.team(team(turns, island));
                MapPoint spawn = point(out * ISLAND_X, Y, -SPAWN, turns, yaw);
                int[] bed = RagoBlazeMap.turn(out * ISLAND_X, -BED, turns);
                team.spawn = spawn;
                team.bed = new MapPoint(bed[0], Y, bed[1], 0f, 0f);
                team.generator = point(out * (ISLAND_X + CHEST_OUT), Y, -CHEST, turns, 0f);
                team.shop = spawn;
                team.upgrades = null;
            }
        }
        map.diamonds().clear();
        map.emeralds().clear();
        for (int turns = 0; turns < 4; turns++) {
            map.diamonds().add(point(SHRINE, DAIS + 1, -SHRINE, turns, 0f));
            map.emeralds().add(point(ARBOR, Y, -ARBOR, turns, 0f));
        }
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
