package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * Rago Atlantis, a second map for Tower Fast (the plan of 21/12: a second map for each mode that has
 * one), an original map made by the plugin: a drowned city of prismarine and white marble risen into
 * the sky, red in the west and blue in the east, the same for both teams turned half a turn (x, z to
 * -x, -z).
 *
 * <p>{@link TowerFastGame} reads three things of its map, kept here as on the {@link TowerFastMap}: each
 * pool a pit of {@link TowerFastMap#POOL_SIZE} by {@link TowerFastMap#POOL_SIZE} blocks,
 * {@link TowerFastMap#POOL_DEPTH} deep, under the bed point, nothing in it or over it
 * ({@link TowerFastMap#overPool}); the cobwebs only where {@link TowerFastMap#wallWeb} says, the walls
 * in front of the pools (a cut one grows back); the golden apples of the middle half-way between the two
 * pools. The game plays this map as it is.
 *
 * <p>From each base to the other, four ways and their crossings:
 * <ul>
 * <li>the causeway, three blocks wide, its middle line of the team's clay, from the Agora (the middle) to
 * the gate of each base: the quick way, under an arch of marble halfway (its columns a block to place
 * against when knocked off) and under the Ring;</li>
 * <li>the Ring, a colonnade {@value #HIGH} blocks up round the Agora, two blocks wide, white on its outer
 * edge: the high ground of the middle, over the causeways, reached by marble stairs north and south of
 * the Agora, a column with a sea lantern at each of its four corners;</li>
 * <li>two aqueducts on each side, north and south, at the height of the Ring, from it to the rampart of
 * each base and on along the sides of the base: the long way, a gap of {@value #GAP} blocks on each half
 * (a jump, or bricks), on piers and arches;</li>
 * <li>a ramp each side of the causeway, just before each base, up to the aqueducts.</li>
 * </ul>
 * North and south of the Ring, over the void, an islet with a golden trident standing on it; by each
 * base, two islets of ruins (a broken column, a fallen one, coral). Under every island, rock of
 * prismarine, sea lanterns and coral of clay and sponge.
 *
 * <p>Each base, edged with the team's clay: the gate wall in front, its windows of the team's glass, the
 * rampart over it joining the aqueducts; behind the gate the wall of cobwebs with a door each side; the
 * pool behind it among four marble columns, its rim of the team's clay and sea lanterns, its bottom of
 * the team's glass on sea lanterns; the spawn on the team's wool behind the pool, a low wall at the back,
 * an obelisk at each back corner. To the pool: through the cobwebs, through a door, or down from an
 * aqueduct behind the wall (three blocks: no fall damage). Players build up to {@link #BUILD_LIMIT}, the
 * anti-tower of Tower Fast, never in a pool or over it. The design is a choice of Claude, to confirm with
 * Abel.
 */
final class RagoAtlantisMap {

    static final String WORLD = "RagoAtlantis";

    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** How much higher the Ring, the aqueducts and the ramparts are than the floor: a drop with no fall damage. */
    static final int HIGH = 3;
    static final int TOP = FLOOR + HIGH;
    /** The pools, the walls of cobwebs and their doors: where {@link TowerFastGame} looks for them. */
    static final int POOL_X = TowerFastMap.POOL_X;
    static final int WEB_X = TowerFastMap.WEB_X;
    static final int DOOR_Z = TowerFastMap.DOOR_Z;
    static final int BASE_HALF = TowerFastMap.BASE_HALF;
    static final int SPAWN_X = 37;
    static final int GATE_X = 20;
    static final int BACK_X = 40;
    /** The Agora, the middle island. */
    static final int MID_RADIUS = 7;
    static final int BRIDGE_HALF = 1;
    /** The arch over each causeway. */
    static final int ARCH_X = 10;
    /** The Ring: the blocks this far from the middle (from the first, up to the second). */
    static final double RING_IN = 12.5;
    static final double RING_OUT = 14.5;
    /** The aqueducts: two blocks wide from this many blocks off the middle line. */
    static final int WALK_Z = BASE_HALF + 1;
    static final int WALK_FROM = 12;
    static final int WALK_TO = 34;
    static final int GAP_X = 14;
    static final int GAP = 3;
    static final int RAMP_X = 18;
    /** The tridents: on an islet this far north and south of the middle. */
    static final int ISLE_Z = 20;
    static final double ISLE_RADIUS = 3;
    /** The ruins: an islet each side of each base. */
    static final int RUIN_X = 25;
    static final int RUIN_Z = 15;
    static final int BUILD_ABOVE = 10;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    static final int VOID_Y = FLOOR - 20;

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private static final long SEED = 0x41746c61L;
    private static final int ROUGH = 0;
    private static final int BRICKS = 1;
    private static final int DARK = 2;
    private static final int CHISELLED = 1;
    private static final int PILLAR = 2;
    private static final int PILLAR_EAST_WEST = 4;
    private static final int QUARTZ_SLAB = 7;
    private static final int CYAN = 9;
    private static final int LIGHT_BLUE = 3;
    private static final int UP_SOUTH = 2;
    private static final int UP_NORTH = 3;
    private static final int UP_WEST = 1;

    static final MapKit.Palette PAVING = MapKit.Palette.of(Material.PRISMARINE, BRICKS, 6).and(Material.PRISMARINE, ROUGH, 2)
            .and(Material.PRISMARINE, DARK, 1);
    static final MapKit.Palette RIM = MapKit.Palette.of(Material.PRISMARINE, DARK, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.PRISMARINE, ROUGH, 1);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.PRISMARINE, ROUGH, 4).and(Material.PRISMARINE, DARK, 2)
            .and(Material.STAINED_CLAY, CYAN, 2).and(Material.SEA_LANTERN, 0, 1).and(Material.SPONGE, 0, 1);
    /** Coral: pink, orange, magenta and yellow clay, sponge. */
    static final MapKit.Palette CORAL = MapKit.Palette.of(Material.STAINED_CLAY, 6, 3).and(Material.STAINED_CLAY, 1, 2)
            .and(Material.STAINED_CLAY, 2, 1).and(Material.STAINED_CLAY, 4, 1).and(Material.SPONGE, 0, 1);

    private RagoAtlantisMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        agora(map, c);
        ring(map);
        tridents(map, c);
        // each side written once, in the frame of the blue team (the east): the red side is the same turned
        causeway(map);
        aqueducts(map);
        base(map, c);
        webWall(map);
        pool(map);
        ruins(map, c);
        return plan;
    }

    private static MapKit.Island island(long seed) {
        return new MapKit.Island(SEED + seed).top(PAVING).edge(RIM).soil(SOIL, 1).rock(ROCK).tip(CORAL);
    }

    /** This block on the blue side of the team's colour, and turned half a turn on the red side of the red. */
    private static void team(HalfTurn map, int x, int y, int z, Material material) {
        map.plan.set(x, y, z, material, TeamColor.BLUE.woolData());
        map.plan.set(-x, y, -z, material, TeamColor.RED.woolData());
    }

    private static void teamFill(HalfTurn map, int x1, int y1, int z1, int x2, int y2, int z2, Material material) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    team(map, x, y, z, material);
                }
            }
        }
    }

    /** Nothing in this box, nor in the box turned half a turn. */
    private static void clear(HalfTurn map, int x1, int y1, int z1, int x2, int y2, int z2) {
        map.plan.clear(x1, y1, z1, x2, y2, z2);
        map.plan.clear(-x1, y1, -z1, -x2, y2, -z2);
    }

    static double fromMiddle(int x, int z) {
        return Math.sqrt(x * x + z * z);
    }

    /** True if (x, z) is on the Ring. */
    static boolean inRing(int x, int z) {
        double d = fromMiddle(x, z);
        return d >= RING_IN && d < RING_OUT;
    }

    /**
     * The Agora: a round island of prismarine; the block of gold in its centre, where the golden apples
     * appear, chiselled marble round it, a ring of light blue glass on sea lanterns, a ring of marble near
     * its edge; four marble columns round the gold (cover, and blocks to place against); north and south,
     * marble stairs up to the walks to the Ring.
     */
    private static void agora(HalfTurn map, MapKit.Canvas c) {
        island(1).depth(9, 1.0).build(c, MapKit.ellipse(0, 0, MID_RADIUS, MID_RADIUS, 0, SEED + 2), FLOOR);
        CtfMaps.Plan plan = map.plan;
        for (int x = -MID_RADIUS; x <= MID_RADIUS; x++) {
            for (int z = -MID_RADIUS; z <= MID_RADIUS; z++) {
                double d = fromMiddle(x, z);
                if (d < 1.5 && d > 0) {
                    plan.set(x, FLOOR, z, Material.QUARTZ_BLOCK, CHISELLED);
                } else if (d >= 1.5 && d < 2.5) {
                    plan.set(x, FLOOR, z, Material.STAINED_GLASS, LIGHT_BLUE);
                    plan.set(x, FLOOR - 1, z, Material.SEA_LANTERN, 0);
                } else if (d >= 5.5 && d < 6.5) {
                    plan.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 0);
                }
            }
        }
        plan.set(0, FLOOR, 0, Material.GOLD_BLOCK, 0);
        for (int z : new int[] {-4, 4}) {
            map.fill(4, Y, z, 4, Y + 1, z, Material.QUARTZ_BLOCK, PILLAR);
            map.set(4, Y + 2, z, Material.STEP, QUARTZ_SLAB);
        }
        // the stairs up to the walk south (the north ones the same turned), three wide
        for (int x = -1; x <= 1; x++) {
            map.set(x, Y, 4, Material.QUARTZ_STAIRS, UP_SOUTH);
            map.set(x, Y, 5, Material.QUARTZ_BLOCK, 0);
            map.set(x, Y + 1, 5, Material.QUARTZ_STAIRS, UP_SOUTH);
            map.fill(x, Y, 6, x, Y + 1, 6, Material.QUARTZ_BLOCK, 0);
            map.set(x, Y + 2, 6, Material.QUARTZ_STAIRS, UP_SOUTH);
            // the walk, from the top of the stairs to the Ring
            for (int z = 7; z <= 12; z++) {
                map.set(x, TOP, z, Material.PRISMARINE, x == 0 ? BRICKS : DARK);
            }
        }
        map.fill(-1, TOP - 1, 7, 1, TOP - 1, 9, Material.PRISMARINE, ROUGH);
        map.fill(-1, Y, 7, 1, Y, 8, Material.PRISMARINE, ROUGH);
        map.fill(0, FLOOR - 3, 11, 0, TOP - 1, 11, Material.PRISMARINE, DARK);
        map.set(0, FLOOR - 4, 11, Material.STAINED_CLAY, 6);
    }

    /**
     * The Ring: two blocks wide at the height of the aqueducts, dark prismarine on its inner edge and
     * white marble on its outer one, a beam under its inner edge except over the causeways; four piers
     * under it, and a marble column with a sea lantern at each of its corners.
     */
    private static void ring(HalfTurn map) {
        CtfMaps.Plan plan = map.plan;
        int r = (int) Math.ceil(RING_OUT);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!inRing(x, z)) {
                    continue;
                }
                boolean inner = fromMiddle(x, z) < (RING_IN + RING_OUT) / 2;
                plan.set(x, TOP, z, inner ? Material.PRISMARINE : Material.QUARTZ_BLOCK, inner ? DARK : 0);
                if (inner && Math.abs(z) > BRIDGE_HALF + 1) {
                    plan.set(x, TOP - 1, z, Material.PRISMARINE, ROUGH);
                }
            }
        }
        for (int[] p : new int[][] {{12, 5}, {12, -5}, {5, 12}, {5, -12}}) {
            map.fill(p[0], FLOOR - 5, p[1], p[0], TOP - 1, p[1], Material.PRISMARINE, DARK);
            map.set(p[0], FLOOR - 6, p[1], Material.STAINED_CLAY, 1);
        }
        for (int z : new int[] {-10, 10}) {
            map.fill(10, TOP + 1, z, 10, TOP + 3, z, Material.QUARTZ_BLOCK, PILLAR);
            map.set(10, TOP + 4, z, Material.SEA_LANTERN, 0);
        }
    }

    /** North and south of the Ring, a little island with a golden trident standing on a plinth of marble. */
    private static void tridents(HalfTurn map, MapKit.Canvas c) {
        island(10).depth(7, 1.0).build(c, MapKit.ellipse(0, ISLE_Z, ISLE_RADIUS, ISLE_RADIUS, 0.4, SEED + 11), FLOOR);
        map.fill(-1, Y, ISLE_Z - 1, 1, Y, ISLE_Z + 1, Material.QUARTZ_BLOCK, CHISELLED);
        map.fill(0, Y + 1, ISLE_Z, 0, Y + 2, ISLE_Z, Material.PRISMARINE, DARK);
        map.fill(-2, Y + 3, ISLE_Z, 2, Y + 3, ISLE_Z, Material.GOLD_BLOCK, 0);
        for (int x : new int[] {-2, 2}) {
            map.fill(x, Y + 4, ISLE_Z, x, Y + 5, ISLE_Z, Material.GOLD_BLOCK, 0);
        }
        map.fill(0, Y + 4, ISLE_Z, 0, Y + 6, ISLE_Z, Material.GOLD_BLOCK, 0);
        MapKit.boulder(c, 2, Y, ISLE_Z + 1, 1.2, 0.9, 1.2, CORAL, SEED + 12);
        MapKit.boulder(c, -2, Y, ISLE_Z - 2, 1.0, 0.8, 1.0, CORAL, SEED + 13);
    }

    /**
     * The causeway of the blue side, from the Agora to the gate: prismarine bricks, its middle line of the
     * team's clay, a keel under it; the arch of marble over it halfway, its columns on ledges; just before
     * the base, a ramp each side up to the aqueducts.
     */
    private static void causeway(HalfTurn map) {
        for (int x = MID_RADIUS + 1; x < GATE_X; x++) {
            team(map, x, FLOOR, 0, Material.STAINED_CLAY);
            map.set(x, FLOOR, -1, Material.PRISMARINE, BRICKS);
            map.set(x, FLOOR, 1, Material.PRISMARINE, BRICKS);
            map.set(x, FLOOR - 1, 0, Material.PRISMARINE, DARK);
        }
        for (int x : new int[] {ARCH_X, 15}) {
            map.fill(x, FLOOR - 4, 0, x, FLOOR - 2, 0, Material.PRISMARINE, DARK);
            map.set(x, FLOOR - 5, 0, Material.STAINED_CLAY, 6);
        }
        for (int w : new int[] {-1, 1}) {
            map.set(ARCH_X, FLOOR, 2 * w, Material.PRISMARINE, DARK);
            map.fill(ARCH_X, Y, 2 * w, ARCH_X, Y + 1, 2 * w, Material.QUARTZ_BLOCK, PILLAR);
            int up = w > 0 ? UP_SOUTH : UP_NORTH;
            for (int x = RAMP_X; x <= RAMP_X + 1; x++) {
                map.set(x, FLOOR, 2 * w, Material.PRISMARINE, BRICKS);
                map.set(x, Y, 2 * w, Material.QUARTZ_STAIRS, up);
                map.fill(x, FLOOR, 3 * w, x, Y, 3 * w, Material.PRISMARINE, BRICKS);
                map.set(x, Y + 1, 3 * w, Material.QUARTZ_STAIRS, up);
                map.fill(x, FLOOR, 4 * w, x, Y + 1, 4 * w, Material.PRISMARINE, BRICKS);
                map.set(x, Y + 2, 4 * w, Material.QUARTZ_STAIRS, up);
                map.fill(x, TOP, 5 * w, x, TOP, (WALK_Z - 1) * w, Material.PRISMARINE, BRICKS);
            }
        }
        map.fill(ARCH_X, TOP, -2, ARCH_X, TOP, 2, Material.PRISMARINE, BRICKS);
        map.set(ARCH_X, TOP, 0, Material.QUARTZ_BLOCK, CHISELLED);
    }

    /**
     * The two aqueducts of the blue side, from the Ring along the sides of its base to its back stairs:
     * prismarine bricks, white marble on the outer edge; a gap of {@value #GAP} blocks before the ramps;
     * piers under them, arches between the piers.
     */
    private static void aqueducts(HalfTurn map) {
        for (int w : new int[] {-1, 1}) {
            for (int x = WALK_FROM; x <= WALK_TO; x++) {
                if (x >= GAP_X && x < GAP_X + GAP) {
                    continue;
                }
                map.set(x, TOP, WALK_Z * w, Material.PRISMARINE, BRICKS);
                map.set(x, TOP, (WALK_Z + 1) * w, Material.QUARTZ_BLOCK, 0);
            }
            for (int x : new int[] {GAP_X - 1, GAP_X + GAP, 23, 29, WALK_TO}) {
                map.fill(x, FLOOR - 3, WALK_Z * w, x, TOP - 1, (WALK_Z + 1) * w, Material.PRISMARINE, DARK);
                map.fill(x, FLOOR - 4, WALK_Z * w, x, FLOOR - 4, (WALK_Z + 1) * w, Material.STAINED_CLAY, 6);
            }
            // the arches between the piers along the base
            for (int x : new int[] {22, 24, 28, 30, 33}) {
                map.fill(x, TOP - 1, WALK_Z * w, x, TOP - 1, (WALK_Z + 1) * w, Material.PRISMARINE, ROUGH);
            }
        }
    }

    /**
     * The blue base: its island, its floor edged with the team's clay, its gate wall with the rampart over
     * it, its back stairs up to the aqueducts, four marble columns round its pool, its spawn on the team's
     * wool, a low wall at its back and an obelisk at each back corner.
     */
    private static void base(HalfTurn map, MapKit.Canvas c) {
        island(20).depth(10, 1.0).build(c, MapKit.rect(GATE_X, -BASE_HALF, BACK_X, BASE_HALF, 0), FLOOR);
        for (int x = GATE_X; x <= BACK_X; x++) {
            for (int z = -BASE_HALF; z <= BASE_HALF; z++) {
                boolean edge = x == GATE_X || x == BACK_X || Math.abs(z) == BASE_HALF;
                if (edge) {
                    team(map, x, FLOOR, z, Material.STAINED_CLAY);
                } else {
                    map.set(x, FLOOR, z, Material.PRISMARINE, (x + z) % 5 == 0 ? ROUGH : BRICKS);
                }
            }
        }
        for (int x = GATE_X + 2; x < WEB_X; x++) {
            map.set(x, FLOOR, 0, Material.QUARTZ_BLOCK, 0);
        }
        for (int x = POOL_X + 3; x <= SPAWN_X - 2; x++) {
            map.set(x, FLOOR, 0, Material.QUARTZ_BLOCK, 0);
        }
        for (int w : new int[] {-1, 1}) {
            // the gate wall, two high, its gate in front of the causeway, marble posts each side of it,
            // windows of the team's glass
            map.fill(GATE_X, Y, 2 * w, GATE_X + 1, Y + 1, BASE_HALF * w, Material.PRISMARINE, DARK);
            map.fill(GATE_X, Y, 2 * w, GATE_X + 1, Y + 1, 2 * w, Material.QUARTZ_BLOCK, CHISELLED);
            teamFill(map, GATE_X, Y + 1, 4 * w, GATE_X, Y + 1, 5 * w, Material.STAINED_GLASS);
            map.set(GATE_X, TOP + 1, 3 * w, Material.QUARTZ_BLOCK, CHISELLED);
            map.set(GATE_X, TOP + 1, 6 * w, Material.QUARTZ_BLOCK, CHISELLED);
            // the back stairs, two wide, up to the aqueducts
            for (int z = BASE_HALF - 1; z <= BASE_HALF; z++) {
                map.set(WALK_TO + 1, Y, z * w, Material.QUARTZ_STAIRS, UP_WEST);
                map.set(WALK_TO, Y, z * w, Material.QUARTZ_BLOCK, 0);
                map.set(WALK_TO, Y + 1, z * w, Material.QUARTZ_STAIRS, UP_WEST);
                map.fill(WALK_TO - 1, Y, z * w, WALK_TO - 1, Y + 1, z * w, Material.QUARTZ_BLOCK, 0);
                map.set(WALK_TO - 1, Y + 2, z * w, Material.QUARTZ_STAIRS, UP_WEST);
            }
            // four columns round the pool, out of it
            for (int x : new int[] {POOL_X - 3, POOL_X + 3}) {
                map.fill(x, Y, 3 * w, x, Y + 2, 3 * w, Material.QUARTZ_BLOCK, PILLAR);
                map.set(x, Y + 3, 3 * w, Material.QUARTZ_BLOCK, CHISELLED);
            }
            // a sea lantern in the floor where a drop from an aqueduct lands
            map.set(POOL_X - 3, FLOOR, (BASE_HALF - 1) * w, Material.SEA_LANTERN, 0);
            // an obelisk at each back corner, banded with the team's clay, a sea lantern at its top
            map.fill(BACK_X - 1, Y, (BASE_HALF - 1) * w, BACK_X, FLOOR + 5, BASE_HALF * w, Material.PRISMARINE, DARK);
            teamFill(map, BACK_X - 1, Y + 2, (BASE_HALF - 1) * w, BACK_X, Y + 2, BASE_HALF * w, Material.STAINED_CLAY);
            map.fill(BACK_X - 1, FLOOR + 6, (BASE_HALF - 1) * w, BACK_X, FLOOR + 6, BASE_HALF * w, Material.SEA_LANTERN, 0);
            map.fill(BACK_X - 1, FLOOR + 7, (BASE_HALF - 1) * w, BACK_X, FLOOR + 7, BASE_HALF * w, Material.STEP, QUARTZ_SLAB);
        }
        // the rampart over the gate wall, its keystone of the team's clay
        map.fill(GATE_X, TOP, -BASE_HALF, GATE_X + 1, TOP, BASE_HALF, Material.PRISMARINE, BRICKS);
        team(map, GATE_X, TOP, 0, Material.STAINED_CLAY);
        // a low wall at the back, against a knockback off the spawn
        map.fill(BACK_X, Y, 2 - BASE_HALF, BACK_X, Y, BASE_HALF - 2, Material.QUARTZ_BLOCK, CHISELLED);
        teamFill(map, SPAWN_X - 1, FLOOR, -1, SPAWN_X + 1, FLOOR, 1, Material.WOOL);
    }

    /**
     * The wall of cobwebs in front of the blue pool, two blocks high across the base, where
     * {@link TowerFastMap#wallWeb} says; a door each side, one block wide between two posts of dark
     * prismarine, a marble slab over them.
     */
    private static void webWall(HalfTurn map) {
        for (int z = -BASE_HALF; z <= BASE_HALF; z++) {
            int across = Math.abs(z);
            if (across == DOOR_Z) {
                map.set(WEB_X, Y + 2, z, Material.STEP, QUARTZ_SLAB);
            } else if (Math.abs(across - DOOR_Z) == 1) {
                map.fill(WEB_X, Y, z, WEB_X, Y + 1, z, Material.PRISMARINE, DARK);
                map.set(WEB_X, Y + 2, z, Material.STEP, QUARTZ_SLAB);
            } else {
                map.fill(WEB_X, Y, z, WEB_X, Y + 1, z, Material.WEB, 0);
            }
        }
    }

    /**
     * The blue pool: a block of the team's clay, sea lanterns at the corners of its rim, the pit dug in
     * it, {@link TowerFastMap#POOL_SIZE} by {@link TowerFastMap#POOL_SIZE} and {@link TowerFastMap#POOL_DEPTH}
     * deep, its bottom of the team's glass on sea lanterns.
     */
    private static void pool(HalfTurn map) {
        int half = TowerFastMap.POOL_HALF;
        int depth = TowerFastMap.POOL_DEPTH;
        int rim = half + 1;
        teamFill(map, POOL_X - rim, FLOOR - depth, -rim, POOL_X + rim, FLOOR, rim, Material.STAINED_CLAY);
        for (int dx : new int[] {-rim, rim}) {
            for (int dz : new int[] {-rim, rim}) {
                map.set(POOL_X + dx, FLOOR, dz, Material.SEA_LANTERN, 0);
            }
        }
        clear(map, POOL_X - half, FLOOR - depth + 1, -half, POOL_X + half, FLOOR, half);
        teamFill(map, POOL_X - half, FLOOR - depth, -half, POOL_X + half, FLOOR - depth, half, Material.STAINED_GLASS);
        map.fill(POOL_X - half, FLOOR - depth - 1, -half, POOL_X + half, FLOOR - depth - 1, half, Material.SEA_LANTERN, 0);
    }

    /** By each side of the blue base, an islet of ruins: a broken column, a fallen one, coral. */
    private static void ruins(HalfTurn map, MapKit.Canvas c) {
        for (int w : new int[] {-1, 1}) {
            int z = RUIN_Z * w;
            island(30 + w).depth(6, 1.0).build(c, MapKit.ellipse(RUIN_X, z, 2.5, 2.5, 0.4, SEED + 31 + w), FLOOR);
            map.fill(RUIN_X - 1, Y, z, RUIN_X - 1, Y + 1, z, Material.QUARTZ_BLOCK, PILLAR);
            map.set(RUIN_X - 1, Y + 2, z, Material.QUARTZ_BLOCK, CHISELLED);
            map.fill(RUIN_X, Y, z + w, RUIN_X + 2, Y, z + w, Material.QUARTZ_BLOCK, PILLAR_EAST_WEST);
            MapKit.boulder(c, RUIN_X + 1, Y, z - w, 1.0, 0.9, 1.0, CORAL, SEED + 35 + w);
        }
    }

    /**
     * The points of the map, as on the {@link TowerFastMap}: each spawn at the back of its base, facing the
     * middle, the bed point on the pool (the forge and shop points on the spawn: not used).
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = TowerFastMap.side(color);
            MapPoint spawn = new MapPoint(side * SPAWN_X + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            BedwarsMap.Team team = map.team(color);
            team.spawn = spawn;
            team.bed = new MapPoint(side * POOL_X, Y, 0, 0f, 0f);
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        map.setSpectators(new MapPoint(0.5, FLOOR + 20, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
