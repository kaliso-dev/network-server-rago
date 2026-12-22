package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * Rago Moonbase, a second map for Capture the Flag on the bridge (the plan of 21/12: a second map for
 * each mode that has one; CtfBridge was the poorest of the maps on its renders), an original map made
 * by the plugin: two bases on the Moon joined by the bridge of clay, the Earth far under the void, red
 * in the west and blue in the east, the same for both teams turned half a turn (x, z to -x, -z).
 *
 * <p>{@link CaptureTheFlagGame} reads the points of its map, and on the bridge it breaks the clay of
 * the map (its bridge, {@link CaptureTheFlagGame#breaksMap}): so this map keeps the measures of
 * {@link CtfMaps#bridgePlan} (the bridge of clay, one block wide and {@value CtfMaps#BRIDGE_HALF} each
 * side of the middle; the bases from {@value CtfMaps#BASE_FRONT} to {@value CtfMaps#BASE_BACK}; the flags
 * and the spawns where they are there; the nine blocks of height where players build) and has no other
 * clay. The game plays it as it is.
 *
 * <p>Each base, a crater-marked island of grey rock (stone, andesite, diorite, a little end stone) on
 * an underside of rock, coal and obsidian, edged with the team's wool:
 * <ul>
 * <li>the landing strip from the bridge to the flag, of the team's wool, lights each side of it; the
 * spawn on it, facing the bridge; the flag on gold at its end, a ring of chiselled quartz and a ring of
 * iron round it;</li>
 * <li>on one side the habitat at the front (white walls, windows, a band of the team's wool) and the
 * rocket at the back, white, banded with the team's wool, its fins and its nose of the team's wool,
 * portholes;</li>
 * <li>on the other side a crater at the front and the dish at the back, on its post, its antenna lit;</li>
 * <li>a lamp at each front corner, a low wall behind the flag, windows of the team's glass in it.</li>
 * </ul>
 * Away from the lane, asteroids float at three heights, and a satellite north and south, its panels
 * spread. Far under the void, where nobody falls alive, the Earth: blue oceans, green lands, white poles
 * and clouds. The design is a choice of Claude, to confirm with Abel.
 */
final class RagoMoonbaseMap {

    static final String WORLD = "RagoMoonbase";

    static final int FLOOR = CtfMaps.FLOOR;
    static final int Y = FLOOR + 1;
    static final int BRIDGE_HALF = CtfMaps.BRIDGE_HALF;
    static final int BASE_FRONT = CtfMaps.BASE_FRONT;
    static final int BASE_BACK = CtfMaps.BASE_BACK;
    static final int BASE_HALF_Z = CtfMaps.BASE_HALF_Z;
    static final int FLAG_X = CtfMaps.BRIDGE_FLAG_X;
    static final int SPAWN_X = CtfMaps.BRIDGE_SPAWN_X;
    /** Players build from this many blocks under the bridge to as many over it. */
    static final int BUILD = CtfMaps.BRIDGE_BUILD;
    static final int VOID_Y = FLOOR - 15;
    /** The habitat, the rocket, the crater and the dish of the blue base (the red one turned). */
    static final int HABITAT_FROM = 26;
    static final int HABITAT_TO = 30;
    static final int ROCKET_X = 35;
    static final int ROCKET_Z = 6;
    static final int ROCKET_TOP = FLOOR + 16;
    static final int CRATER_X = 25;
    static final int CRATER_Z = -6;
    static final int DISH_X = 35;
    static final int DISH_Z = -6;
    /** The satellites, north and south of the middle. */
    static final int SATELLITE_Y = FLOOR + 11;
    static final int SATELLITE_Z = 17;
    /** The Earth, round this point under the void. */
    static final int EARTH_Y = 22;
    static final double EARTH_RADIUS = 13;

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private static final long SEED = 0x4d6f6f6eL;
    private static final int ANDESITE = 5;
    private static final int POLISHED_ANDESITE = 6;
    private static final int DIORITE = 3;
    private static final int CHISELLED = 1;
    private static final int PILLAR = 2;
    private static final int QUARTZ_SLAB = 7;
    private static final int STONE_SLAB = 0;
    private static final int WHITE = 0;
    private static final int ORANGE = 1;
    private static final int LIGHT_BLUE = 3;
    private static final int YELLOW = 4;
    private static final int LIME = 5;
    private static final int CYAN = 9;
    private static final int GREEN = 13;
    private static final int BLACK = 15;

    static final MapKit.Palette REGOLITH = MapKit.Palette.of(Material.STONE, 0, 4).and(Material.STONE, ANDESITE, 3)
            .and(Material.STONE, DIORITE, 2).and(Material.ENDER_STONE, 0, 2).and(Material.STONE, POLISHED_ANDESITE, 1);
    static final MapKit.Palette SOIL = MapKit.Palette.of(Material.STONE, ANDESITE, 2).and(Material.STONE, 0, 1);
    static final MapKit.Palette ROCK = MapKit.Palette.of(Material.STONE, 0, 4).and(Material.STONE, ANDESITE, 2)
            .and(Material.COBBLESTONE, 0, 1).and(Material.COAL_ORE, 0, 1).and(Material.ENDER_STONE, 0, 1);
    static final MapKit.Palette TIP = MapKit.Palette.of(Material.OBSIDIAN, 0, 2).and(Material.COAL_BLOCK, 0, 1);
    static final MapKit.Palette ASTEROID = MapKit.Palette.of(Material.STONE, 0, 3).and(Material.STONE, ANDESITE, 2)
            .and(Material.COAL_ORE, 0, 2).and(Material.OBSIDIAN, 0, 1).and(Material.ENDER_STONE, 0, 1);

    private RagoMoonbaseMap() {
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        HalfTurn map = new HalfTurn(plan);
        MapKit.Canvas c = MapKit.of(map);
        for (int x = -BRIDGE_HALF; x <= BRIDGE_HALF; x++) {
            int colour = x < 0 ? TeamColor.RED.woolData() : x > 0 ? TeamColor.BLUE.woolData() : 0;
            plan.set(x, FLOOR, 0, Material.STAINED_CLAY, colour);
        }
        // the blue base, written once: the red one is the same turned half a turn
        base(map, c);
        habitat(map);
        rocket(map);
        crater(map);
        dish(map);
        asteroids(c);
        satellite(map);
        earth(map);
        return plan;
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

    /**
     * The blue base: its island, its edge of the team's wool, the landing strip from the bridge to the
     * flag with its lights, the flag on gold in its rings, the lamps at the front corners, the low wall
     * behind the flag.
     */
    private static void base(HalfTurn map, MapKit.Canvas c) {
        new MapKit.Island(SEED + 1).top(REGOLITH).soil(SOIL, 1).rock(ROCK).tip(TIP).depth(9, 1.0)
                .build(c, MapKit.rect(BASE_FRONT, -BASE_HALF_Z, BASE_BACK, BASE_HALF_Z, 2), FLOOR);
        for (int x = BASE_FRONT; x <= BASE_BACK; x++) {
            for (int z = -BASE_HALF_Z; z <= BASE_HALF_Z; z++) {
                boolean on = map.plan.at(x, FLOOR, z) != null;
                boolean edge = on && (map.plan.at(x + 1, FLOOR, z) == null || map.plan.at(x - 1, FLOOR, z) == null
                        || map.plan.at(x, FLOOR, z + 1) == null || map.plan.at(x, FLOOR, z - 1) == null);
                if (edge && !(x == BASE_FRONT && z == 0)) {
                    team(map, x, FLOOR, z, Material.WOOL);
                }
            }
        }
        teamFill(map, BASE_FRONT, FLOOR, -1, FLAG_X - 2, FLOOR, 1, Material.WOOL);
        for (int x = BASE_FRONT + 1; x <= FLAG_X - 3; x += 3) {
            map.set(x, FLOOR, -2, Material.SEA_LANTERN, 0);
            map.set(x, FLOOR, 2, Material.SEA_LANTERN, 0);
        }
        // the flag on gold, a ring of chiselled quartz round it, a ring of iron round that
        for (int x = FLAG_X - 2; x <= FLAG_X + 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean outer = Math.abs(x - FLAG_X) == 2 || Math.abs(z) == 2;
                if (outer && !(x == FLAG_X - 2 && Math.abs(z) <= 1)) {
                    map.set(x, FLOOR, z, Material.IRON_BLOCK, 0);
                } else if (!outer) {
                    map.set(x, FLOOR, z, Material.QUARTZ_BLOCK, CHISELLED);
                }
            }
        }
        map.set(FLAG_X, FLOOR, 0, Material.GOLD_BLOCK, 0);
        // a lamp at each front corner
        for (int z : new int[] {2 - BASE_HALF_Z, BASE_HALF_Z - 2}) {
            map.fill(BASE_FRONT + 1, Y, z, BASE_FRONT + 1, Y + 2, z, Material.QUARTZ_BLOCK, PILLAR);
            map.set(BASE_FRONT + 1, Y + 3, z, Material.SEA_LANTERN, 0);
        }
        // the low wall behind the flag, windows of the team's glass
        map.fill(BASE_BACK, Y, -3, BASE_BACK, Y + 1, 3, Material.QUARTZ_BLOCK, 0);
        teamFill(map, BASE_BACK, Y + 1, -2, BASE_BACK, Y + 1, 2, Material.STAINED_GLASS);
        map.fill(BASE_BACK, Y + 2, -3, BASE_BACK, Y + 2, 3, Material.STEP, QUARTZ_SLAB);
    }

    /** The habitat at the front of the blue base, on its south side: white walls, windows, a band of the team's wool. */
    private static void habitat(HalfTurn map) {
        int z1 = BASE_HALF_Z - 3;
        int z2 = BASE_HALF_Z - 1;
        map.fill(HABITAT_FROM, Y + 1, z1, HABITAT_TO, Y + 1, z2, Material.QUARTZ_BLOCK, 0);
        teamFill(map, HABITAT_FROM, Y, z1, HABITAT_TO, Y, z2, Material.WOOL);
        for (int x = HABITAT_FROM + 1; x < HABITAT_TO; x++) {
            map.set(x, Y + 1, z1, Material.STAINED_GLASS, LIGHT_BLUE);
        }
        map.set(HABITAT_FROM, Y + 1, z1 + 1, Material.STAINED_GLASS, LIGHT_BLUE);
        map.fill(HABITAT_FROM, Y + 2, z1, HABITAT_TO, Y + 2, z2, Material.STEP, QUARTZ_SLAB);
        map.set((HABITAT_FROM + HABITAT_TO) / 2, Y + 2, z1 + 1, Material.SEA_LANTERN, 0);
    }

    /**
     * The rocket at the back of the blue base, on its south side: a white body, three by three, banded
     * with the team's wool, portholes, four fins of the team's wool, its nose of the team's wool.
     */
    private static void rocket(HalfTurn map) {
        int x = ROCKET_X;
        int z = ROCKET_Z;
        map.fill(x - 1, Y, z - 1, x + 1, ROCKET_TOP - 3, z + 1, Material.QUARTZ_BLOCK, 0);
        for (int band : new int[] {Y + 3, Y + 9}) {
            teamFill(map, x - 1, band, z - 1, x + 1, band, z + 1, Material.WOOL);
        }
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            map.set(x + d[0], Y + 6, z + d[1], Material.STAINED_GLASS, LIGHT_BLUE);
            map.set(x + d[0], Y + 12, z + d[1], Material.STAINED_GLASS, LIGHT_BLUE);
            teamFill(map, x + 2 * d[0], Y, z + 2 * d[1], x + 2 * d[0], Y + 2, z + 2 * d[1], Material.WOOL);
            team(map, x + 2 * d[0], Y + 3, z + 2 * d[1], Material.WOOL);
        }
        // the nose
        team(map, x, ROCKET_TOP - 2, z, Material.WOOL);
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            team(map, x + d[0], ROCKET_TOP - 2, z + d[1], Material.WOOL);
        }
        team(map, x, ROCKET_TOP - 1, z, Material.WOOL);
        map.set(x, ROCKET_TOP, z, Material.IRON_FENCE, 0);
    }

    /** A crater at the front of the blue base, on its north side: a dip in the floor, a rim of slabs. */
    private static void crater(HalfTurn map) {
        for (int x = CRATER_X - 2; x <= CRATER_X + 2; x++) {
            for (int z = CRATER_Z - 2; z <= CRATER_Z + 2; z++) {
                double d = Math.sqrt((x - CRATER_X) * (x - CRATER_X) + (z - CRATER_Z) * (z - CRATER_Z));
                if (d < 1.5) {
                    map.plan.clear(x, FLOOR, z, x, FLOOR, z);
                    map.plan.clear(-x, FLOOR, -z, -x, FLOOR, -z);
                    map.set(x, FLOOR - 1, z, Material.STONE, ANDESITE);
                } else if (d < 2.5) {
                    map.set(x, Y, z, Material.STEP, STONE_SLAB);
                }
            }
        }
    }

    /** The dish at the back of the blue base, on its north side: its post, the dish, its antenna lit. */
    private static void dish(HalfTurn map) {
        int x = DISH_X;
        int z = DISH_Z;
        map.fill(x, Y, z, x, Y + 2, z, Material.IRON_BLOCK, 0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < 1.5) {
                    map.set(x + dx, Y + 3, z + dz, Material.STEP, QUARTZ_SLAB);
                } else if (d < 2.5) {
                    map.set(x + dx, Y + 4, z + dz, Material.QUARTZ_BLOCK, 0);
                    map.set(x + dx, Y + 3, z + dz, Material.STEP, QUARTZ_SLAB | 8);
                }
            }
        }
        map.set(x, Y + 3, z, Material.IRON_BLOCK, 0);
        map.fill(x, Y + 4, z, x, Y + 5, z, Material.IRON_FENCE, 0);
        map.set(x, Y + 6, z, Material.GLOWSTONE, 0);
    }

    /** Asteroids away from the lane, at three heights. */
    private static void asteroids(MapKit.Canvas c) {
        MapKit.boulder(c, 9, FLOOR + 5, 13, 2.2, 1.8, 2.0, ASTEROID, SEED + 20);
        MapKit.boulder(c, -5, FLOOR - 7, 15, 1.6, 1.4, 1.6, ASTEROID, SEED + 21);
        MapKit.boulder(c, 15, FLOOR + 9, -16, 1.8, 1.5, 1.8, ASTEROID, SEED + 22);
    }

    /** A satellite south of the middle (the north one turned): its body of iron, its panels spread, its antenna. */
    private static void satellite(HalfTurn map) {
        int y = SATELLITE_Y;
        int z = SATELLITE_Z;
        map.fill(-1, y - 1, z - 1, 1, y + 1, z + 1, Material.IRON_BLOCK, 0);
        map.set(0, y, z - 2, Material.GLOWSTONE, 0);
        for (int side = -1; side <= 1; side += 2) {
            map.set(2 * side, y, z, Material.IRON_FENCE, 0);
            map.fill(3 * side, y, z - 1, 7 * side, y, z + 1, Material.STAINED_GLASS, BLACK);
        }
        map.set(0, y + 2, z, Material.IRON_FENCE, 0);
        map.set(0, y + 3, z, Material.SEA_LANTERN, 0);
    }

    /** True if (x, y, z) is in the ball of the Earth. */
    static boolean inEarth(int x, int y, int z) {
        double dy = y - EARTH_Y;
        return Math.sqrt(x * x + dy * dy + z * z) < EARTH_RADIUS + 0.5;
    }

    /**
     * The Earth, far under the void: its shell only (the blocks of the ball with a block out of it all
     * round), oceans of light blue and cyan wool, lands of lime and green, yellow deserts, white poles and
     * clouds.
     */
    private static void earth(HalfTurn map) {
        int r = (int) Math.ceil(EARTH_RADIUS) + 1;
        for (int x = -r; x <= r; x++) {
            for (int y = EARTH_Y - r; y <= EARTH_Y + r; y++) {
                for (int z = 0; z <= r; z++) {
                    if (!inEarth(x, y, z) || !onShell(x, y, z)) {
                        continue;
                    }
                    map.set(x, y, z, Material.WOOL, earthColour(x, y, z));
                }
            }
        }
    }

    private static boolean onShell(int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!inEarth(x + dx, y + dy, z + dz)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static int earthColour(int x, int y, int z) {
        double lat = (y - EARTH_Y) / EARTH_RADIUS;
        if (Math.abs(lat) > 0.93 || MapKit.unit(x, y, z, SEED + 30) < 0.07) {
            return WHITE;
        }
        double land = MapKit.noise(x + y * 0.6, z - y * 0.4, 6.0, SEED + 31);
        if (land > 0.56) {
            double kind = MapKit.noise(x - y * 0.5, z + y * 0.7, 4.0, SEED + 32);
            return kind > 0.7 && Math.abs(lat) < 0.5 ? YELLOW : kind > 0.4 ? LIME : GREEN;
        }
        return land < 0.3 ? CYAN : LIGHT_BLUE;
    }

    /**
     * The points of the map, as on CtfBridge: each spawn on its landing strip facing the bridge, each
     * flag (the bed point) on its gold; the build height of The Bridge, nine blocks round the bridge.
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = color == TeamColor.RED ? -1 : 1;
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = new MapPoint(side * SPAWN_X + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            team.spawn = spawn;
            team.bed = new MapPoint(side * FLAG_X, Y, 0, 0f, 0f);
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        map.setSpectators(new MapPoint(0.5, FLOOR + 16, 0.5, 0f, 60f));
        map.setBuildLimit(FLOOR + BUILD);
        map.setFloorY(FLOOR - BUILD);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
