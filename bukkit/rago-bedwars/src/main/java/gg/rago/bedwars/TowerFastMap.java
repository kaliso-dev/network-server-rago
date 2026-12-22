package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Tower Fast (Abel, 12/12; redone after his words of 13/12: « il faut rajouter du gameplay
 * et des possibilités [...] des structures pour bloquer les adversaires, pour se boost, pour esquiver
 * [...] un mur de toile d'araignée devant le trou adverse [...] plusieurs chemins »), an original map
 * made by the plugin the first time a mode plays it: a fort of sandstone and clay over the void, red
 * in the west and blue in the east, the same for both teams turned half a turn (x, z to -x, -z).
 *
 * <p>From each base to the other, three ways and their crossings:
 * <ul>
 * <li>the bridge, three blocks wide, its middle line of the team's clay, from the middle island to
 * the gate of each base: the quick way, in the open, with a fence post each side halfway (a block
 * to place against when knocked off) and two short columns under it;</li>
 * <li>two walkways, north and south, {@value #HIGH} blocks higher, from the terraces of the middle to
 * the ramparts of each base: the high way, longer, a gap of {@value #GAP} blocks to jump (or to
 * bridge) on each half, on pillars to clutch on;</li>
 * <li>a ramp each side of the bridge, just before each base, up to the walkways: to change ways
 * under the eyes of the defenders, or to come down from the ramparts onto the bridge.</li>
 * </ul>
 * The middle island is a disc of sandstone, a block of gold in its centre where the golden apples
 * appear, four pillars around it (cover, and blocks to place against), stairs north and south up to
 * two terraces, the high ground of the middle, where the walkways start.
 *
 * <p>Each base: a gate wall in front, two blocks thick, its gate in front of the bridge, a rampart
 * over it joining the two walkways (they go on along the sides of the base up to stairs at its
 * back); behind the gate, the wall of cobwebs ({@link #wallWeb}), two blocks high across the base,
 * a door in it each side (one block wide, between two posts); behind it the pool, a dry pit of
 * {@value #POOL_SIZE} by {@value #POOL_SIZE} blocks, {@value #POOL_DEPTH} deep, its rim and walls of the
 * team's clay, glowstone at the corners of the rim, its bottom of the team's stained glass on sea
 * lanterns; behind the pool the spawn on a square of the team's wool, a low wall at the back, a spire
 * at each back corner. To the pool: through the cobwebs (a sword cuts one at once, it grows back),
 * through a door (a defender closes it with two bricks), over the wall (bricks), or down from a
 * rampart behind the wall (three blocks: no fall damage).
 *
 * <p>The point of a pool is the team's bed point ({@link BedwarsMap.Team#bed}): the middle of the top
 * of its pit, the height where the players stand. Players build up to {@link #BUILD_LIMIT},
 * {@value #BUILD_ABOVE} blocks over the bases (the anti-tower), never in a pool or over it
 * ({@link #overPool}). The design is a choice of Claude, to confirm with Abel.
 */
final class TowerFastMap {

    static final String WORLD = "TowerFast";
    /** The top of the middle island, the bridges and the bases: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The middle of each pool, this far from the middle of the map, along x. */
    static final int POOL_X = 30;
    /** A pool: a pit this many blocks a side, its middle on the pool's point. */
    static final int POOL_SIZE = 3;
    static final int POOL_HALF = POOL_SIZE / 2;
    /** How deep a pool goes, in blocks of air under the floor of its base. */
    static final int POOL_DEPTH = 3;
    /** A player is down in a pool once their feet are this far under the floor of its base. */
    static final double IN_POOL = 0.5;
    /** The spawn of each team, this far from the middle of the map, behind its pool. */
    static final int SPAWN_X = 37;
    /** The middle island, a disc of this radius. */
    static final int MID_RADIUS = 7;
    /** The bridges go this many blocks each side of z 0, from the middle island to the gates. */
    static final int BRIDGE_HALF = 1;
    /** The gate wall of each base, two blocks thick from this far from the middle: the front of the base. */
    static final int GATE_X = 20;
    /** The back of each base. */
    static final int BACK_X = 40;
    /** Each base goes this many blocks each side of z 0. */
    static final int BASE_HALF = 7;
    /** The walkways, the ramparts and the terraces of the middle: their floor this many blocks over the floor. */
    static final int HIGH = 3;
    /** The walkways: two blocks wide, on z ±8 and ±9. */
    static final int WALK_Z = 8;
    /** The walkways start at the terraces of the middle and end over the back stairs of the bases. */
    static final int WALK_FROM = 5;
    static final int WALK_TO = 34;
    /** The gap of each walkway between the middle and each base: this many blocks of air from GAP_X. */
    static final int GAP_X = 11;
    static final int GAP = 3;
    /** The ramps from the bridges up to the walkways, two blocks wide from this far from the middle. */
    static final int RAMP_X = 16;
    /** The wall of cobwebs of each base, this far from the middle, two blocks high, across the base. */
    static final int WEB_X = 25;
    /** The doors in the wall of cobwebs, on z ±DOOR_Z, between two posts. */
    static final int DOOR_Z = 5;
    /** The spires at the back corners of the bases: their top, over the floor. */
    static final int SPIRE_HEIGHT = 6;
    /** The anti-tower: no block higher than this many blocks over the floor of the bases. */
    static final int BUILD_ABOVE = 10;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;
    /** How deep the rock under the middle and the bases goes, the floor counted. */
    static final int UNDER = 12;

    /** The data of smooth and chiselled sandstone, of orange stained clay and of a sandstone slab. */
    private static final int SMOOTH = 2;
    private static final int CHISELLED = 1;
    private static final int ORANGE = 1;
    private static final int SANDSTONE_SLAB = 1;

    private static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private TowerFastMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        undersides(plan);
        middle(plan);
        for (TeamColor color : TEAMS) {
            int side = side(color);
            Half half = new Half(plan, side);
            bridge(half, color.woolData());
            walkways(half);
            base(half, color.woolData());
            webWall(half);
            pool(half, color.woolData());
        }
        return plan;
    }

    /**
     * The half of a side, in its own frame: u blocks from the middle of the map towards the back of
     * its base, v across. x = side * u and z = side * v: the halves are the same turned half a turn.
     */
    private static final class Half {
        final CtfMaps.Plan plan;
        final int side;

        Half(CtfMaps.Plan plan, int side) {
            this.plan = plan;
            this.side = side;
        }

        void set(int u, int y, int v, Material material, int data) {
            plan.set(side * u, y, side * v, material, data);
        }

        void fill(int u1, int y1, int v1, int u2, int y2, int v2, Material material, int data) {
            plan.fill(side * u1, y1, side * v1, side * u2, y2, side * v2, material, data);
        }

        void clear(int u1, int y1, int v1, int u2, int y2, int v2) {
            plan.clear(side * u1, y1, side * v1, side * u2, y2, side * v2);
        }

        /** Sandstone stairs climbing towards (du, dv) of this half: the data of stairs in 1.8. */
        void stairs(int u, int y, int v, int du, int dv) {
            set(u, y, v, Material.SANDSTONE_STAIRS, stairsData(side, du, dv));
        }
    }

    /** The data of stairs climbing towards (du, dv) in the half of this side: 0 east, 1 west, 2 south, 3 north. */
    static int stairsData(int side, int du, int dv) {
        if (du != 0) {
            return du * side > 0 ? 0 : 1;
        }
        return dv * side > 0 ? 2 : 3;
    }

    /**
     * The middle island: a disc of smooth sandstone edged with chiselled, on layers of sandstone and
     * clay; orange clay round the block of gold in its centre; four pillars around it; north and south,
     * stairs up to the two terraces where the walkways start.
     */
    private static void middle(CtfMaps.Plan plan) {
        // the floor of the disc (the rock under it: undersides)
        for (int x = -MID_RADIUS; x <= MID_RADIUS; x++) {
            for (int z = -MID_RADIUS; z <= MID_RADIUS; z++) {
                if (inDisc(x, z, MID_RADIUS)) {
                    plan.set(x, FLOOR, z, Material.SANDSTONE, inDisc(x, z, MID_RADIUS - 1) ? SMOOTH : CHISELLED);
                }
            }
        }
        plan.fill(-1, FLOOR, -1, 1, FLOOR, 1, Material.STAINED_CLAY, ORANGE);
        plan.set(0, FLOOR, 0, Material.GOLD_BLOCK);
        // four pillars round the gold: cover, and blocks to place against
        for (int x : new int[] {-4, 4}) {
            for (int z : new int[] {-4, 4}) {
                plan.fill(x, Y, z, x, Y + 1, z, Material.SANDSTONE, CHISELLED);
                plan.set(x, Y + 2, z, Material.STEP, SANDSTONE_SLAB);
            }
        }
        int top = FLOOR + HIGH;
        for (int w : new int[] {-1, 1}) {
            // the terrace: its floor, its body under it, a fence post at its outer corners
            plan.fill(-4, top, w * 7, 4, top, w * 9, Material.SANDSTONE, SMOOTH);
            plan.fill(-4, top, w * 10, 4, top, w * 10, Material.SANDSTONE, CHISELLED);
            plan.fill(-3, top - 1, w * 7, 3, top - 1, w * 10, Material.SANDSTONE, 0);
            plan.fill(-2, top - 2, w * 7, 2, top - 2, w * 9, Material.SANDSTONE, 0);
            plan.fill(-1, FLOOR, w * 8, 1, FLOOR, w * 9, Material.HARD_CLAY, 0);
            plan.fill(0, FLOOR - 1, w * 8, 0, FLOOR - 1, w * 9, Material.HARD_CLAY, 0);
            plan.set(-4, top + 1, w * 10, Material.ACACIA_FENCE, 0);
            plan.set(4, top + 1, w * 10, Material.ACACIA_FENCE, 0);
            // stairs up from the disc, three wide
            int data = w > 0 ? 2 : 3;
            for (int x = -1; x <= 1; x++) {
                plan.set(x, Y, w * 4, Material.SANDSTONE_STAIRS, data);
                plan.set(x, Y, w * 5, Material.SANDSTONE, 0);
                plan.set(x, Y + 1, w * 5, Material.SANDSTONE_STAIRS, data);
                plan.fill(x, Y, w * 6, x, Y + 1, w * 6, Material.SANDSTONE, 0);
                plan.set(x, Y + 2, w * 6, Material.SANDSTONE_STAIRS, data);
            }
        }
    }

    /**
     * The bridge of a side, from the middle island to the gate of its base: smooth sandstone, its middle
     * line of the team's clay; two short columns under it, a fence post on a ledge each side halfway;
     * just before the base, a ramp each side up to the walkways.
     */
    /**
     * The rock under the middle disc and under each base: a cone of sandstone in the layers of a
     * desert canyon (sandstone, hardened clay, orange, yellow and white clay), the same height for
     * the same layer everywhere, deep under the middle of each piece and thin at its rim. It stays
     * under the floor of its piece (the floors over it: middle, base and pool), so that whoever
     * falls off a bridge or a walkway finds nothing new to land on.
     */
    private static void undersides(CtfMaps.Plan plan) {
        // the same each side of z 0 and turned half a turn, as the rest of the map
        MapKit.Canvas both = MapKit.mirrors(plan);
        MapKit.Palette sand = MapKit.Palette.of(Material.SANDSTONE, 0);
        MapKit.Palette clay = MapKit.Palette.of(Material.HARD_CLAY, 0, 4).and(Material.STAINED_CLAY, ORANGE, 1);
        MapKit.Palette orange = MapKit.Palette.of(Material.STAINED_CLAY, ORANGE, 4).and(Material.HARD_CLAY, 0, 1);
        MapKit.Palette yellow = MapKit.Palette.of(Material.STAINED_CLAY, 4, 3).and(Material.SANDSTONE, 0, 1);
        MapKit.Palette white = MapKit.Palette.of(Material.STAINED_CLAY, 0, 4).and(Material.HARD_CLAY, 0, 1);
        MapKit.Palette tip = MapKit.Palette.of(Material.HARD_CLAY, 0, 3).and(Material.STAINED_CLAY, 12, 1);
        MapKit.Palette[] canyon = {sand, sand, clay, orange, orange, yellow, sand, white, clay, clay};
        new MapKit.Island(81).smooth().top(sand).soil(sand, 1).strata(canyon).tip(tip).depth(UNDER, 1.6)
                .build(both, MapKit.footprint(new int[] {-MID_RADIUS, -MID_RADIUS, MID_RADIUS, MID_RADIUS}, MID_RADIUS,
                        (x, z) -> inDisc(x, z, MID_RADIUS)), FLOOR);
        new MapKit.Island(82).smooth().top(sand).soil(sand, 1).strata(canyon).tip(tip).depth(UNDER, 1.3)
                .build(both, MapKit.rect(GATE_X, -BASE_HALF, BACK_X, BASE_HALF, 1.5), FLOOR);
    }

    private static void bridge(Half half, int colour) {
        for (int u = MID_RADIUS + 1; u < GATE_X; u++) {
            half.set(u, FLOOR, 0, Material.STAINED_CLAY, colour);
            half.set(u, FLOOR, -1, Material.SANDSTONE, SMOOTH);
            half.set(u, FLOOR, 1, Material.SANDSTONE, SMOOTH);
        }
        for (int u : new int[] {10, 15}) {
            half.fill(u, FLOOR - 3, 0, u, FLOOR - 1, 0, Material.HARD_CLAY, 0);
        }
        int post = GAP_X + GAP / 2;
        for (int w : new int[] {-1, 1}) {
            half.set(post, FLOOR, 2 * w, Material.SANDSTONE, CHISELLED);
            half.set(post, Y, 2 * w, Material.ACACIA_FENCE, 0);
            for (int u = RAMP_X; u <= RAMP_X + 1; u++) {
                half.set(u, FLOOR, 2 * w, Material.SANDSTONE, 0);
                half.stairs(u, Y, 2 * w, 0, w);
                half.fill(u, FLOOR, 3 * w, u, Y, 3 * w, Material.SANDSTONE, 0);
                half.stairs(u, Y + 1, 3 * w, 0, w);
                half.fill(u, FLOOR, 4 * w, u, Y + 1, 4 * w, Material.SANDSTONE, 0);
                half.stairs(u, Y + 2, 4 * w, 0, w);
                half.fill(u, FLOOR + HIGH, 5 * w, u, FLOOR + HIGH, (WALK_Z - 1) * w, Material.SANDSTONE, SMOOTH);
            }
        }
    }

    /**
     * The two walkways of a side, from the terraces of the middle along the sides of its base to its
     * back stairs, two blocks wide: a gap of {@value #GAP} blocks between the middle and the base, pillars
     * under them at each end of the gap and along the base.
     */
    private static void walkways(Half half) {
        int top = FLOOR + HIGH;
        for (int w : new int[] {-1, 1}) {
            for (int u = WALK_FROM; u <= WALK_TO; u++) {
                if (u >= GAP_X && u < GAP_X + GAP) {
                    continue;
                }
                half.fill(u, top, WALK_Z * w, u, top, (WALK_Z + 1) * w, Material.SANDSTONE, SMOOTH);
            }
            for (int u : new int[] {GAP_X - 1, GAP_X + GAP, 23, 29}) {
                half.fill(u, FLOOR - 1, WALK_Z * w, u, top - 1, (WALK_Z + 1) * w, Material.SANDSTONE, 0);
                half.fill(u, FLOOR - 2, WALK_Z * w, u, FLOOR - 2, (WALK_Z + 1) * w, Material.HARD_CLAY, 0);
            }
        }
    }

    /**
     * A base: its floor on layers of sandstone and clay, its gate wall with the rampart over it, its
     * back stairs up to the walkways, its spawn on the team's wool, a low wall at its back and a
     * spire at each back corner.
     */
    private static void base(Half half, int colour) {
        for (int u = GATE_X; u <= BACK_X; u++) {
            for (int v = -BASE_HALF; v <= BASE_HALF; v++) {
                boolean edge = u == GATE_X || u == BACK_X || Math.abs(v) == BASE_HALF;
                half.set(u, FLOOR, v, Material.SANDSTONE, edge ? CHISELLED : SMOOTH);
            }
        }
        int top = FLOOR + HIGH;
        for (int w : new int[] {-1, 1}) {
            // the gate wall, two high, its gate in front of the bridge, chiselled posts each side of it
            half.fill(GATE_X, Y, 2 * w, GATE_X + 1, Y + 1, BASE_HALF * w, Material.SANDSTONE, 0);
            half.fill(GATE_X, Y, 2 * w, GATE_X + 1, Y + 1, 2 * w, Material.SANDSTONE, CHISELLED);
            // two merlons on the front of the rampart
            half.set(GATE_X, top + 1, 3 * w, Material.SANDSTONE, CHISELLED);
            half.set(GATE_X, top + 1, 6 * w, Material.SANDSTONE, CHISELLED);
            // the back stairs, two wide, up to the walkways
            for (int v = BASE_HALF - 1; v <= BASE_HALF; v++) {
                half.stairs(WALK_TO + 1, Y, v * w, -1, 0);
                half.set(WALK_TO, Y, v * w, Material.SANDSTONE, 0);
                half.stairs(WALK_TO, Y + 1, v * w, -1, 0);
                half.fill(WALK_TO - 1, Y, v * w, WALK_TO - 1, Y + 1, v * w, Material.SANDSTONE, 0);
                half.stairs(WALK_TO - 1, Y + 2, v * w, -1, 0);
            }
            // a spire at each back corner, its top of the team's clay
            half.fill(BACK_X - 1, Y, (BASE_HALF - 1) * w, BACK_X, FLOOR + SPIRE_HEIGHT - 1, BASE_HALF * w, Material.SANDSTONE, 0);
            half.fill(BACK_X - 1, Y + 2, (BASE_HALF - 1) * w, BACK_X, Y + 2, BASE_HALF * w, Material.SANDSTONE, CHISELLED);
            half.fill(BACK_X - 1, FLOOR + SPIRE_HEIGHT, (BASE_HALF - 1) * w, BACK_X, FLOOR + SPIRE_HEIGHT, BASE_HALF * w,
                    Material.STAINED_CLAY, colour);
        }
        // the rampart over the gate wall, its keystone of the team's clay
        half.fill(GATE_X, top, -BASE_HALF, GATE_X + 1, top, BASE_HALF, Material.SANDSTONE, SMOOTH);
        half.set(GATE_X, top, 0, Material.STAINED_CLAY, colour);
        // a low wall at the back, against a knockback off the spawn
        half.fill(BACK_X, Y, 2 - BASE_HALF, BACK_X, Y, BASE_HALF - 2, Material.SANDSTONE, CHISELLED);
        half.fill(SPAWN_X - 1, FLOOR, -1, SPAWN_X + 1, FLOOR, 1, Material.WOOL, colour);
    }

    /**
     * The wall of cobwebs in front of the pool, two blocks high across the base; a door each side,
     * one block wide between two posts of chiselled sandstone, a slab over them.
     */
    private static void webWall(Half half) {
        for (int v = -BASE_HALF; v <= BASE_HALF; v++) {
            int across = Math.abs(v);
            if (across == DOOR_Z) {
                half.set(WEB_X, Y + 2, v, Material.STEP, SANDSTONE_SLAB);
            } else if (Math.abs(across - DOOR_Z) == 1) {
                half.fill(WEB_X, Y, v, WEB_X, Y + 1, v, Material.SANDSTONE, CHISELLED);
                half.set(WEB_X, Y + 2, v, Material.STEP, SANDSTONE_SLAB);
            } else {
                half.fill(WEB_X, Y, v, WEB_X, Y + 1, v, Material.WEB, 0);
            }
        }
    }

    /**
     * The pool: a column of the team's clay, its corners of glowstone at the top, the pit dug in it,
     * its bottom of stained glass on sea lanterns.
     */
    private static void pool(Half half, int colour) {
        int rim = POOL_HALF + 1;
        half.fill(POOL_X - rim, FLOOR - POOL_DEPTH, -rim, POOL_X + rim, FLOOR, rim, Material.STAINED_CLAY, colour);
        for (int du : new int[] {-rim, rim}) {
            for (int dv : new int[] {-rim, rim}) {
                half.set(POOL_X + du, FLOOR, dv, Material.GLOWSTONE, 0);
            }
        }
        half.clear(POOL_X - POOL_HALF, FLOOR - POOL_DEPTH + 1, -POOL_HALF, POOL_X + POOL_HALF, FLOOR, POOL_HALF);
        half.fill(POOL_X - POOL_HALF, FLOOR - POOL_DEPTH, -POOL_HALF, POOL_X + POOL_HALF, FLOOR - POOL_DEPTH, POOL_HALF,
                Material.STAINED_GLASS, colour);
        half.fill(POOL_X - POOL_HALF, FLOOR - POOL_DEPTH - 1, -POOL_HALF, POOL_X + POOL_HALF, FLOOR - POOL_DEPTH - 1, POOL_HALF,
                Material.SEA_LANTERN, 0);
    }

    /** True if (x, z) is in the disc of this radius around the middle. */
    static boolean inDisc(int x, int z, int radius) {
        return x * x + z * z <= radius * radius + radius;
    }

    /**
     * True if the block at (x, y, z) is in a wall of cobwebs: where the map has a cobweb in front of a
     * pool (the game lets a player cut it, and it grows back).
     */
    static boolean wallWeb(int x, int y, int z) {
        int across = Math.abs(z);
        return Math.abs(x) == WEB_X && (y == Y || y == Y + 1) && across <= BASE_HALF && Math.abs(across - DOOR_Z) > 1;
    }

    /**
     * True if a player whose feet are at (x, y, z) is down in the pool of this point (the middle of
     * the top of its pit): over its blocks, at least {@value #IN_POOL} under the floor, not under its bottom.
     */
    static boolean inPool(double x, double y, double z, MapPoint pool) {
        return overPool((int) Math.floor(x), pool.blockY() - 1, (int) Math.floor(z), pool)
                && y < pool.blockY() - IN_POOL && y >= pool.blockY() - POOL_DEPTH;
    }

    /** True if this block is in the pool of this point or over it: from the first block of its pit up. */
    static boolean overPool(int x, int y, int z, MapPoint pool) {
        return Math.abs(x - pool.blockX()) <= POOL_HALF && Math.abs(z - pool.blockZ()) <= POOL_HALF
                && y >= pool.blockY() - POOL_DEPTH;
    }

    /**
     * The points of the map: each spawn at the back of its base, facing the middle, the bed point on
     * the pool (the forge and shop points on the spawn: not used).
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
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
