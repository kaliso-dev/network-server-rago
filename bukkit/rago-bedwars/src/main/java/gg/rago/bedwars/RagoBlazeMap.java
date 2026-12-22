package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Fireball Royale (Abel, 14/12: « créé notre propre map fireball royale optimisée pour les
 * fireball, un bedwars mais avec des fireball et le kit bedfight [...] tu dois penser aux possibilités
 * et au gameplay block placement pvp fireball »), an original map made by the plugin the first time a
 * mode plays it: Rago Blaze, eight islands of nether brick and quartz over the void, two on each side
 * of a square, the same for each side turned a quarter turn round the middle block (x, z to -z, x). One
 * map for the four modes: the 1v1 and the 2v2 play two islands across the middle from each other, the
 * 1v1v1v1 four islands turned a quarter turn from each other, the 8 every island.
 *
 * <p>The gaps are made for the fireballs (their push is the server's, fireball: in config.yml): wider
 * than a sprint jump ({@value #MIN_GAP} blocks of air at least), short enough for an easy fireball jump
 * ({@value #MAX_GAP} at most), and short enough to bridge in a few seconds. From each island:
 * <ul>
 * <li>to the middle, two stepping rocks, three blocks a side, open to the void (a fireball there throws
 * a player off);</li>
 * <li>to the other island of its side, the cinder rock between them, a pillar in its middle to hide
 * behind and to place blocks against;</li>
 * <li>to the island of the next side, a watchtower at the corner of the square: its roof the high ground
 * where the diamond chest stands, in the open; under the roof the low ground, covered (a fireball jump
 * there hits the roof), a ladder up through a hatch.</li>
 * </ul>
 * Each island: the spawn at the back, on the team's wool under a porch; the loot chest of the island
 * beside it; the bed in the middle with the head towards the middle of the map, in a defense of Bed
 * Fight (end stone round the bed, which a fireball never breaks, oak planks round it, which a fireball
 * blows away: the game frees them at the start, {@link Defense#free}); lanes each side of the defense,
 * a low parapet at the front, its sides open to the void.
 *
 * <p>The middle, the Crucible: a disc of {@value #MID_RADIUS} blocks round the Spire, a column of quartz,
 * its cap {@value #SPIRE_ABOVE} blocks over the floor (up with blocks, or a strong fireball jump from the
 * top of a cover wall); a low cover wall on each axis; at each diagonal a forge under a canopy, where
 * the middle chests come. Each pair of stepping rocks leads to a forge.
 *
 * <p>Near the beds, from their height up, the map has no block a game frees but the defense itself
 * (no wool, clay, glass nor wood). Players build up to {@link #BUILD_LIMIT}. The design is a choice of
 * Claude, to set in game with Abel.
 */
final class RagoBlazeMap {

    static final String WORLD = "RagoBlaze";
    /** The top of the islands, the rocks and the middle: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The two islands of a side: their middles this far each side of the middle line of the side. */
    static final int ISLAND_X = 16;
    /** Each island goes this many blocks each side of its middle, across the side. */
    static final int ISLAND_HALF = 6;
    /** Each island goes from this far from the middle of the map (its back) to {@link #FRONT}. */
    static final int BACK = 53;
    static final int FRONT = 38;
    /** The spawn of each island, this far from the middle of the map. */
    static final int SPAWN = 51;
    /** The foot of each bed, this far from the middle of the map; its head one block nearer. */
    static final int BED = 45;
    /** The loot chest of each island: this far out from the middle of the island, this far from the middle of the map. */
    static final int CHEST_OUT = 5;
    static final int CHEST = 52;
    /** The stepping rocks of each island: this far in from the middle of the island, this far from the middle of the map. */
    static final int[] ROCK_IN = {5, 9};
    static final int[] ROCK = {30, 19};
    /** The cinder rock of each side, between its two islands: this far from the middle of the map. */
    static final int CINDER = 45;
    /** The watchtowers, their middles on the diagonals this far from the middle of the map on each axis. */
    static final int TOWER = 29;
    static final int TOWER_HALF = 3;
    /** The roof of each watchtower: the chest stands on it; under it the low ground. */
    static final int TOWER_ROOF = FLOOR + 4;
    /** The middle, a disc of this radius. */
    static final int MID_RADIUS = 11;
    /** The forges of the middle, on the diagonals this far from the middle on each axis, under a canopy. */
    static final int FORGE = 6;
    static final int CANOPY = FLOOR + 4;
    /** The cover walls of the middle, on the axes this far from the middle, two blocks high. */
    static final int COVER = 8;
    static final int COVER_HALF = 2;
    /** The cap of the Spire: this many blocks over the floor. */
    static final int SPIRE_ABOVE = 7;
    static final int SPIRE_TOP = FLOOR + SPIRE_ABOVE;
    /** The gaps between the pieces of the map, in blocks of air: more than a sprint jump, less than an easy fireball jump. */
    static final int MIN_GAP = 5;
    static final int MAX_GAP = 9;
    /** No block higher than this many blocks over the floor. */
    static final int BUILD_ABOVE = 16;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;
    /** How deep the rock under an island or the Crucible goes, the floor counted: over VOID_Y + 10. */
    static final int UNDER = 10;

    /** The data of chiselled quartz, of a pillar of quartz and of stained clay. */
    private static final int CHISELLED = 1;
    private static final int PILLAR = 2;
    private static final int ORANGE = 1;
    private static final int RED = 14;
    private static final int BLACK = 15;
    /** A ladder facing south, on the block north of it (in 1.8: 2 north, 3 south, 4 west, 5 east). */
    private static final int LADDER_SOUTH = 3;

    /**
     * The teams by side (north, east, south, west: each side the one before turned a quarter turn) and
     * by island (the one of the side that the quarter turn brings to the next side's first, then the other).
     */
    private static final TeamColor[][] TEAMS = {
        {TeamColor.RED, TeamColor.AQUA},
        {TeamColor.GREEN, TeamColor.WHITE},
        {TeamColor.BLUE, TeamColor.PINK},
        {TeamColor.YELLOW, TeamColor.GRAY},
    };

    private RagoBlazeMap() {
    }

    /** The team of an island: its side (0 north to 3 west) and its island (0 west of the north side's middle, 1 east). */
    static TeamColor team(int turns, int island) {
        return TEAMS[turns][island];
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        undersides(plan);
        crucible(plan);
        for (int turns = 0; turns < 4; turns++) {
            Side side = new Side(plan, turns);
            for (int island = 0; island < 2; island++) {
                Isle isle = new Isle(side, island == 0 ? -1 : 1);
                island(isle, team(turns, island).woolData());
                rocks(isle);
            }
            cinderRock(side);
            watchtower(side);
            forge(side);
        }
        spire(plan);
        return plan;
    }

    /** (x, z) turned this many quarter turns round the middle block: (x, z) to (-z, x) each. */
    static int[] turn(int x, int z, int turns) {
        int tx = x;
        int tz = z;
        for (int i = 0; i < turns; i++) {
            int was = tx;
            tx = -tz;
            tz = was;
        }
        return new int[] {tx, tz};
    }

    /** The data of a bed half turned this many quarter turns: its direction (0 south, 1 west, 2 north, 3 east) turns with it. */
    static int bedData(int data, int turns) {
        return (data & 8) | ((data & 3) + turns) % 4;
    }

    /** The data of a ladder turned this many quarter turns: 2 north, 5 east, 3 south, 4 west, in the order of a turn. */
    static int ladderData(int data, int turns) {
        int[] order = {2, 5, 3, 4};
        for (int i = 0; i < order.length; i++) {
            if (order[i] == data) {
                return order[(i + turns) % 4];
            }
        }
        return data;
    }

    /** A side of the map in the frame of the north one: (x, z) of the north side turned to this side. */
    private static final class Side {
        final CtfMaps.Plan plan;
        final int turns;

        Side(CtfMaps.Plan plan, int turns) {
            this.plan = plan;
            this.turns = turns;
        }

        void set(int x, int y, int z, Material material, int data) {
            int[] at = turn(x, z, turns);
            int turned = data;
            if (material == Material.BED_BLOCK) {
                turned = bedData(data, turns);
            } else if (material == Material.LADDER) {
                turned = ladderData(data, turns);
            }
            plan.set(at[0], y, at[1], material, turned);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material material, int data) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                    for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                        set(x, y, z, material, data);
                    }
                }
            }
        }
    }

    /**
     * An island of a side in its own frame: u blocks out from its middle (away from the middle line of
     * its side), z as the side's (negative: the north side). The two islands of a side are mirrors of
     * each other, each with its chest and its watchtower on the outer side.
     */
    private static final class Isle {
        final Side side;
        final int out;

        Isle(Side side, int out) {
            this.side = side;
            this.out = out;
        }

        int x(int u) {
            return out * ISLAND_X + out * u;
        }

        void set(int u, int y, int z, Material material, int data) {
            side.set(x(u), y, z, material, data);
        }

        void fill(int u1, int y1, int z1, int u2, int y2, int z2, Material material, int data) {
            side.fill(x(u1), y1, z1, x(u2), y2, z2, material, data);
        }
    }

    /**
     * An island: a floor of nether brick edged with chiselled quartz (the rock under it: undersides);
     * at the back the spawn on the team's wool under a porch, the loot chest beside it and a low wall
     * behind; in the middle the bed in its defense, on the team's clay; a low parapet at the front, a
     * gap in its middle; a post at each corner.
     */
    private static void island(Isle isle, int colour) {
        int h = ISLAND_HALF;
        for (int u = -h; u <= h; u++) {
            for (int z = -BACK; z <= -FRONT; z++) {
                boolean edge = Math.abs(u) == h || z == -BACK || z == -FRONT;
                isle.set(u, FLOOR, z, edge ? Material.QUARTZ_BLOCK : Material.NETHER_BRICK, edge ? CHISELLED : 0);
            }
        }
        // the floor of the island: the team's clay under the defense, orange clay on the way to the front, lights
        isle.fill(-2, FLOOR, -47, 2, FLOOR, -42, Material.STAINED_CLAY, colour);
        isle.fill(-1, FLOOR, -41, 1, FLOOR, -1 - FRONT, Material.STAINED_CLAY, ORANGE);
        for (int u : new int[] {-4, 4}) {
            isle.set(u, FLOOR, -40, Material.GLOWSTONE, 0);
            isle.set(u, FLOOR, -49, Material.GLOWSTONE, 0);
        }
        // the spawn on the team's wool, under a porch on four pillars, a low wall behind it
        isle.fill(-1, FLOOR, 1 - SPAWN, 1, FLOOR, -1 - SPAWN, Material.WOOL, colour);
        isle.fill(1 - h, Y, -BACK, h - 1, Y, -BACK, Material.NETHER_BRICK, 0);
        for (int u : new int[] {-3, 3}) {
            isle.fill(u, Y, -BACK, u, Y + 2, -BACK, Material.QUARTZ_BLOCK, PILLAR);
            isle.fill(u, Y, 1 - SPAWN, u, Y + 2, 1 - SPAWN, Material.QUARTZ_BLOCK, PILLAR);
        }
        isle.fill(-3, FLOOR + 4, -BACK, 3, FLOOR + 4, 1 - SPAWN, Material.NETHER_BRICK, 0);
        isle.set(0, FLOOR + 4, -SPAWN, Material.GLOWSTONE, 0);
        // a post at each corner, a light on it
        for (int u : new int[] {-h, h}) {
            for (int z : new int[] {-BACK, -FRONT}) {
                isle.fill(u, Y, z, u, Y + 1, z, Material.QUARTZ_BLOCK, PILLAR);
                isle.set(u, Y + 2, z, Material.GLOWSTONE, 0);
            }
        }
        // the parapet at the front, a block high, a gap of three in its middle
        isle.fill(2, Y, -FRONT, h - 1, Y, -FRONT, Material.NETHER_BRICK, 0);
        isle.fill(1 - h, Y, -FRONT, -2, Y, -FRONT, Material.NETHER_BRICK, 0);
        defense(isle);
    }

    /**
     * The bed, its head towards the middle of the map, in a defense of Bed Fight: end stone round it
     * (over it too), oak planks round the end stone (over it too).
     */
    private static void defense(Isle isle) {
        isle.fill(-2, Y, -BED - 2, 2, Y + 2, 3 - BED, Material.WOOD, 0);
        isle.fill(-1, Y, -BED - 1, 1, Y + 1, 2 - BED, Material.ENDER_STONE, 0);
        isle.set(0, Y, -BED, Material.BED_BLOCK, 0);
        isle.set(0, Y, 1 - BED, Material.BED_BLOCK, 8);
    }

    /** The two stepping rocks of an island towards the middle: three blocks a side, open to the void. */
    private static void rocks(Isle isle) {
        for (int i = 0; i < ROCK.length; i++) {
            rock(isle.side, isle.x(-ROCK_IN[i]), -ROCK[i]);
        }
    }

    /** A rock of three blocks a side, its middle at (x, z) of its side: nether brick round orange clay, a small cone under it. */
    private static void rock(Side side, int x, int z) {
        side.fill(x - 1, FLOOR, z - 1, x + 1, FLOOR, z + 1, Material.NETHER_BRICK, 0);
        side.set(x, FLOOR, z, Material.STAINED_CLAY, ORANGE);
        side.fill(x, FLOOR - 1, z - 1, x, FLOOR - 1, z + 1, Material.NETHERRACK, 0);
        side.fill(x - 1, FLOOR - 1, z, x + 1, FLOOR - 1, z, Material.NETHERRACK, 0);
        side.set(x, FLOOR - 2, z, Material.COAL_BLOCK, 0);
    }

    /** The cinder rock between the two islands of a side: a rock, a pillar of quartz in its middle, a light on it. */
    private static void cinderRock(Side side) {
        rock(side, 0, -CINDER);
        side.fill(0, Y, -CINDER, 0, Y + 1, -CINDER, Material.QUARTZ_BLOCK, PILLAR);
        side.set(0, Y + 2, -CINDER, Material.GLOWSTONE, 0);
    }

    /**
     * The watchtower at the corner of the side and the next one: a platform of seven by seven, a
     * pillar at each corner holding the roof, a wall of three by two at the back of the ladder, the
     * ladder up through a hatch in the roof; the roof open (the chest stands in its middle).
     */
    private static void watchtower(Side side) {
        int h = TOWER_HALF;
        for (int x = TOWER - h; x <= TOWER + h; x++) {
            for (int z = -TOWER - h; z <= -TOWER + h; z++) {
                boolean edge = Math.abs(x - TOWER) == h || Math.abs(z + TOWER) == h;
                side.set(x, FLOOR, z, edge ? Material.QUARTZ_BLOCK : Material.NETHER_BRICK, edge ? CHISELLED : 0);
            }
        }
        side.set(TOWER, FLOOR, -TOWER, Material.STAINED_CLAY, BLACK);
        for (int x : new int[] {TOWER - h, TOWER + h}) {
            for (int z : new int[] {-TOWER - h, -TOWER + h}) {
                side.fill(x, Y, z, x, TOWER_ROOF - 1, z, Material.QUARTZ_BLOCK, PILLAR);
            }
        }
        side.fill(TOWER - h, TOWER_ROOF, -TOWER - h, TOWER + h, TOWER_ROOF, -TOWER + h, Material.NETHER_BRICK, 0);
        for (int x : new int[] {TOWER - h, TOWER + h}) {
            for (int z : new int[] {-TOWER - h, -TOWER + h}) {
                side.set(x, TOWER_ROOF, z, Material.GLOWSTONE, 0);
            }
        }
        // the ladder, its wall behind it, the hatch over it
        int[] ladder = ladder();
        side.fill(ladder[0], Y, ladder[1] - 1, ladder[0] + 1, TOWER_ROOF - 1, ladder[1] - 1, Material.NETHER_BRICK, 0);
        side.fill(ladder[0], Y, ladder[1], ladder[0], TOWER_ROOF, ladder[1], Material.LADDER, LADDER_SOUTH);
    }

    /** The (x, z) of the ladder of the north side's watchtower: inside its north-west corner, up through the hatch. */
    static int[] ladder() {
        return new int[] {TOWER - TOWER_HALF + 1, -TOWER - TOWER_HALF + 1};
    }

    /**
     * The forge of a quarter of the middle (where its middle chest comes), under a canopy of three by
     * three on four pillars, on orange clay; and the cover wall of the side, two blocks high.
     */
    private static void forge(Side side) {
        side.fill(FORGE - 1, FLOOR, -FORGE - 1, FORGE + 1, FLOOR, -FORGE + 1, Material.STAINED_CLAY, ORANGE);
        for (int x : new int[] {FORGE - 1, FORGE + 1}) {
            for (int z : new int[] {-FORGE - 1, -FORGE + 1}) {
                side.fill(x, Y, z, x, CANOPY - 1, z, Material.QUARTZ_BLOCK, PILLAR);
            }
        }
        side.fill(FORGE - 1, CANOPY, -FORGE - 1, FORGE + 1, CANOPY, -FORGE + 1, Material.NETHER_BRICK, 0);
        side.set(FORGE, CANOPY, -FORGE, Material.GLOWSTONE, 0);
        side.fill(-COVER_HALF, Y, -COVER, COVER_HALF, Y + 1, -COVER, Material.NETHER_BRICK, 0);
        side.fill(-COVER_HALF, Y, -COVER, -COVER_HALF, Y + 1, -COVER, Material.QUARTZ_BLOCK, PILLAR);
        side.fill(COVER_HALF, Y, -COVER, COVER_HALF, Y + 1, -COVER, Material.QUARTZ_BLOCK, PILLAR);
    }

    /** The Crucible: a disc of nether brick edged with chiselled quartz, a ring of red clay (the rock under it: undersides). */
    private static void crucible(CtfMaps.Plan plan) {
        int r = MID_RADIUS;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!inDisc(x, z, r)) {
                    continue;
                }
                if (!inDisc(x, z, r - 1)) {
                    plan.set(x, FLOOR, z, Material.QUARTZ_BLOCK, CHISELLED);
                } else if (inDisc(x, z, 4) && !inDisc(x, z, 3)) {
                    plan.set(x, FLOOR, z, Material.STAINED_CLAY, RED);
                } else {
                    plan.set(x, FLOOR, z, Material.NETHER_BRICK, 0);
                }
            }
        }
    }

    /**
     * The rock under the islands, the watchtowers and the Crucible, the same for the eight teams:
     * netherrack veined with nether quartz ore, soul sand and nether brick, under a course of nether
     * brick; coal and now and then glowstone at the tips, lights over the void as in the Nether. Deep under
     * the middle of each piece, thin at its rim, it stays under its floor (it catches no fall) and
     * {@value #UNDER} blocks deep at most, the floor counted.
     */
    private static void undersides(CtfMaps.Plan plan) {
        MapKit.Palette brick = MapKit.Palette.of(Material.NETHER_BRICK, 0);
        MapKit.Palette rock = MapKit.Palette.of(Material.NETHERRACK, 0, 9).and(Material.QUARTZ_ORE, 0, 2)
                .and(Material.SOUL_SAND, 0, 2).and(Material.NETHER_BRICK, 0, 1).and(Material.COAL_BLOCK, 0, 1);
        MapKit.Palette tip = MapKit.Palette.of(Material.NETHERRACK, 0, 3).and(Material.COAL_BLOCK, 0, 2)
                .and(Material.GLOWSTONE, 0, 1);
        int h = ISLAND_HALF;
        new MapKit.Island(101).smooth().top(brick).soil(brick, 1).rock(rock).tip(tip).depth(UNDER, 1.6)
                .build(isles(plan), MapKit.rect(-h, -BACK, h, -FRONT, 1.5), FLOOR);
        int t = TOWER_HALF;
        new MapKit.Island(102).smooth().top(brick).soil(brick, 1).rock(rock).tip(tip).depth(UNDER - 2, 1.8)
                .build(sides(plan), MapKit.rect(TOWER - t, -TOWER - t, TOWER + t, -TOWER + t, 1), FLOOR);
        int r = MID_RADIUS;
        new MapKit.Island(103).smooth().top(brick).soil(brick, 1).rock(rock).tip(tip).depth(UNDER, 1.0)
                .build(quarters(plan), MapKit.footprint(new int[] {-r, -r, r, r}, r, (x, z) -> inDisc(x, z, r)), FLOOR);
    }

    /** A canvas in the frame of the north side: each block written on the four sides. */
    private static MapKit.Canvas sides(final CtfMaps.Plan plan) {
        return new MapKit.Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                for (int turns = 0; turns < 4; turns++) {
                    new Side(plan, turns).set(x, y, z, material, data);
                }
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return plan.at(x, y, z);
            }
        };
    }

    /** A canvas in the frame of an island ({@link Isle}): each block written on the two islands of the four sides. */
    private static MapKit.Canvas isles(final CtfMaps.Plan plan) {
        return new MapKit.Canvas() {
            @Override
            public void set(int u, int y, int z, Material material, int data) {
                for (int turns = 0; turns < 4; turns++) {
                    for (int out : new int[] {-1, 1}) {
                        new Isle(new Side(plan, turns), out).set(u, y, z, material, data);
                    }
                }
            }

            @Override
            public CtfMaps.Piece at(int u, int y, int z) {
                return plan.at(ISLAND_X + u, y, z);
            }
        };
    }

    /**
     * A canvas of the whole map that keeps the blocks of one quarter (x > 0 and z >= 0, and the middle
     * block) and writes each on the four quarters: a piece across the middle comes out the same for
     * each side turned, whatever its noise.
     */
    private static MapKit.Canvas quarters(final CtfMaps.Plan plan) {
        return new MapKit.Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                if ((x > 0 && z >= 0) || (x == 0 && z == 0)) {
                    for (int turns = 0; turns < 4; turns++) {
                        new Side(plan, turns).set(x, y, z, material, data);
                    }
                }
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return plan.at(x, y, z);
            }
        };
    }

    /** The Spire: a column of quartz, lights in it, its cap of five by five edged with chiselled quartz. */
    private static void spire(CtfMaps.Plan plan) {
        plan.fill(-1, Y, -1, 1, SPIRE_TOP - 1, 1, Material.QUARTZ_BLOCK, PILLAR);
        for (int[] d : new int[][] {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) {
            plan.set(d[0], Y + 3, d[1], Material.GLOWSTONE, 0);
        }
        plan.fill(-2, SPIRE_TOP, -2, 2, SPIRE_TOP, 2, Material.QUARTZ_BLOCK, CHISELLED);
        plan.fill(-1, SPIRE_TOP, -1, 1, SPIRE_TOP, 1, Material.NETHER_BRICK, 0);
        plan.set(0, SPIRE_TOP, 0, Material.GLOWSTONE, 0);
    }

    /** True if (x, z) is in the disc of this radius round the middle block. */
    static boolean inDisc(int x, int z, int radius) {
        return x * x + z * z <= radius * radius + radius;
    }

    /** The middle of the block of the north side (x, z) turned to its side, at this height. */
    private static MapPoint point(int x, int y, int z, int turns, float yaw) {
        int[] at = turn(x, z, turns);
        return new MapPoint(at[0] + 0.5, y, at[1] + 0.5, yaw, 0f);
    }

    /**
     * The points of the map: each spawn at the back of its island, facing the middle; each bed point
     * on the foot of its bed; each generator point on the loot chest of its island (the shop point on
     * the spawn: no shop); the diamond points on the roofs of the watchtowers, the emerald points in
     * the forges of the middle.
     */
    static void layout(BedwarsMap map) {
        for (int turns = 0; turns < 4; turns++) {
            float yaw = 90f * turns;
            for (int island = 0; island < 2; island++) {
                int out = island == 0 ? -1 : 1;
                BedwarsMap.Team team = map.team(team(turns, island));
                MapPoint spawn = point(out * ISLAND_X, Y, -SPAWN, turns, yaw);
                int[] bed = turn(out * ISLAND_X, -BED, turns);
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
            map.diamonds().add(point(TOWER, TOWER_ROOF + 1, -TOWER, turns, 0f));
            map.emeralds().add(point(FORGE, Y, -FORGE, turns, 0f));
        }
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
