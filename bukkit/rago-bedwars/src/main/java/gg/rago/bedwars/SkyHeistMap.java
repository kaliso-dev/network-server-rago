package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Material;

/**
 * Rago Bullion, the map of Sky Heist, made by the plugin: a treasury city in the sky, the same in
 * each quarter turned a quarter turn round the middle (fair for every pod). In the middle the Mint,
 * a quartz plaza round the Grand Vault (obsidian, four doors of iron bars the game opens), with a
 * counting house on each diagonal; on each axis a Bank Quarter (a street between two banks, their
 * roofs up outer stairs), joined to the Mint by a bridge; on each diagonal a Customs Depot (a shed
 * of spruce, a ladder to its roof). Out on the ring, eight extraction pads (the game lights three of
 * them with a beacon), eight islets with a shrine, and the sixteen insertion pods, each on a gangway
 * to its islet. The rest is void to bridge: about fifteen blocks between neighbours, the gaps of the
 * known Bed Wars maps, with half-bridges toward the pads. Nothing falls, decays or pops off.
 */
final class SkyHeistMap {

    static final String WORLD = "RagoBullion";
    /** The floor of the map: everything stands on it or hangs under it. */
    static final int FLOOR = 64;
    /** Where the players stand. */
    static final int Y = FLOOR + 1;
    /** Under this, a player is dead. */
    static final int VOID_Y = FLOOR - 32;
    /** No block over this. */
    static final int BUILD_LIMIT = FLOOR + 26;
    /** The spectators' point, over the Mint. */
    static final int SPECTATORS_Y = FLOOR + 34;

    /** The spawn choices of the map (its points the game uses). The loot chests by tier: tier 1, the caches... */
    static final String CACHES = "Caches";
    /** ...tier 2, the strongboxes of the banks and the depots... */
    static final String STRONGBOXES = "Strongboxes";
    /** ...tier 3, the counting houses of the Mint... */
    static final String MINT_CHESTS = "MintChests";
    /** ...tier 4, the chests of the Grand Vault, shut until it opens... */
    static final String VAULT_CHESTS = "VaultChests";
    /** ...and the chest of the Sky Core in its middle. */
    static final String CORE = "Core";
    /** The extraction points: where a beacon is lit (its block), with clear sky over it. */
    static final String BEACONS = "Beacons";
    /** The iron bars of the doors of the Grand Vault, each block. */
    static final String VAULT_DOORS = "VaultDoors";

    /** The Mint: a disc of this radius round the middle. */
    static final double MINT_RADIUS = 17.5;
    /** The walls of the Grand Vault: where max(|x|, |z|) is this. */
    static final int VAULT_HALF = 3;
    /** The roof of the Grand Vault. */
    static final int VAULT_ROOF = FLOOR + 6;
    /** The height of a door of the Grand Vault, from the floor. */
    static final int DOOR_HEIGHT = 3;
    /** The counting house of the Mint on the diagonal of the east quarter: its middle at (this, this). */
    static final int COUNTING_HOUSE = 10;
    /** The Bank Quarter of the east: from x = near to far, |z| up to half, its corners cut. */
    static final int DISTRICT = 46;
    static final int DISTRICT_NEAR = 35;
    static final int DISTRICT_FAR = 57;
    static final int DISTRICT_HALF = 11;
    /** The banks: from x = 40 to 52, |z| from 4 (the street) to 9; their roof. */
    static final int BANK_NEAR = 40;
    static final int BANK_FAR = 52;
    static final int BANK_STREET = 4;
    static final int BANK_BACK = 9;
    static final int BANK_ROOF = FLOOR + 6;
    /** The Customs Depot of the south-east: its middle at (this, this), half a side, its shed. */
    static final int DEPOT = 33;
    static final int DEPOT_HALF = 8;
    static final int SHED_HALF = 5;
    static final int SHED_ROOF = FLOOR + 5;
    /** The extraction pads: on the axis at this x, on the diagonal at (this, this); their radius. */
    static final int PAD_AXIS = 75;
    static final int PAD_DIAGONAL = 53;
    static final double PAD_RADIUS = 6.5;
    /** The circle round the beacon where one extracts, marked in cyan clay. */
    static final double EXTRACT_RADIUS = 4;
    /** The islets of the east quarter (the second is the first mirrored over the diagonal). */
    static final int[][] ISLETS = {{64, 27}, {27, 64}};
    static final double ISLET_RADIUS = 5.5;
    /** The insertion pods of the east quarter, each with the islet its gangway goes to. */
    static final int[][] PODS = {{91, 18}, {77, 52}, {52, 77}, {18, 91}};
    private static final int[] POD_ISLET = {0, 0, 1, 1};
    static final double POD_RADIUS = 3.3;
    /** The pods: sixteen, one for each colour of team. */
    static final int POD_COUNT = 16;

    private SkyHeistMap() {
    }

    /** The blocks of the map. */
    static CtfMaps.Plan plan() {
        return design().plan;
    }

    /** The teams (a pod each, its spawn facing the Mint), the chests, the beacons and the doors of the vault. */
    static void layout(BedwarsMap map) {
        Design design = design();
        TeamColor[] colours = TeamColor.values();
        List<int[]> pods = design.podsInOrder();
        for (int i = 0; i < colours.length && i < pods.size(); i++) {
            int[] pod = pods.get(i);
            MapPoint spawn = new MapPoint(pod[0] + 0.5, Y, pod[1] + 0.5, facingMiddle(pod[0], pod[1]), 0f);
            BedwarsMap.Team team = map.team(colours[i]);
            team.spawn = spawn;
            // no bed, no forge, no shop: the pod is all a team has
            team.bed = spawn;
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        map.putSpawnChoice(CACHES, design.caches);
        map.putSpawnChoice(STRONGBOXES, design.strongboxes);
        map.putSpawnChoice(MINT_CHESTS, design.mint);
        map.putSpawnChoice(VAULT_CHESTS, design.vault);
        map.putSpawnChoice(CORE, design.core);
        map.putSpawnChoice(BEACONS, design.beacons);
        map.putSpawnChoice(VAULT_DOORS, design.doors);
        map.setSpectators(new MapPoint(0.5, SPECTATORS_Y, 0.5, 0f, 60f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }

    /** The yaw of a player at this block looking at the middle of the map. */
    static float facingMiddle(int x, int z) {
        double dx = -(x + 0.5);
        double dz = -(z + 0.5);
        return (float) Math.round((Math.toDegrees(Math.atan2(-dx, dz)) + 360) % 360);
    }

    /** The map: the east quarter built four times, a quarter turn each, then the middle column of the vault. */
    static Design design() {
        Design d = new Design();
        for (int turns = 0; turns < 4; turns++) {
            d.turns = turns;
            mintQuarter(d);
            for (int i = 0; i < PODS.length; i++) {
                gangway(d, PODS[i], ISLETS[POD_ISLET[i]]);
            }
            bridges(d);
            district(d);
            depot(d);
            pad(d, PAD_AXIS, 0);
            pad(d, PAD_DIAGONAL, PAD_DIAGONAL);
            for (int i = 0; i < ISLETS.length; i++) {
                islet(d, ISLETS[i][0], ISLETS[i][1], i == 1);
            }
            for (int[] pod : PODS) {
                pod(d, pod[0], pod[1]);
            }
        }
        d.turns = 0;
        mintMiddle(d);
        return d;
    }

    /** The blocks and the points of the map, written in the frame of the east quarter and turned. */
    static final class Design {
        final CtfMaps.Plan plan = new CtfMaps.Plan();
        final List<MapPoint> caches = new ArrayList<>();
        final List<MapPoint> strongboxes = new ArrayList<>();
        final List<MapPoint> mint = new ArrayList<>();
        final List<MapPoint> vault = new ArrayList<>();
        final List<MapPoint> core = new ArrayList<>();
        final List<MapPoint> beacons = new ArrayList<>();
        final List<MapPoint> doors = new ArrayList<>();
        final List<int[]> pods = new ArrayList<>();
        /** The quarter turns of what is written now. */
        int turns;

        void set(int x, int y, int z, Material material, int data) {
            int[] at = turn(x, z, turns);
            plan.set(at[0], y, at[1], material, turned(material, data, turns));
        }

        void set(int x, int y, int z, Material material) {
            set(x, y, z, material, 0);
        }

        void column(int x, int z, int from, int to, Material material, int data) {
            for (int y = from; y <= to; y++) {
                set(x, y, z, material, data);
            }
        }

        /** A point at this block (its corner: the block itself for a chest, a beacon, a door). */
        void point(List<MapPoint> list, int x, int y, int z) {
            int[] at = turn(x, z, turns);
            list.add(new MapPoint(at[0], y, at[1], 0f, 0f));
        }

        /** The pods in the order of their angle round the middle, from the east turning to the south. */
        List<int[]> podsInOrder() {
            List<int[]> sorted = new ArrayList<>(pods);
            sorted.sort(Comparator.comparingDouble(pod -> angle(pod[0], pod[1])));
            return sorted;
        }
    }

    /** The angle of (x, z) round the middle, from 0 (east) to 2 pi, turning toward the south (+z). */
    static double angle(double x, double z) {
        double angle = Math.atan2(z, x);
        return angle < 0 ? angle + 2 * Math.PI : angle;
    }

    /** (x, z) turned this many quarter turns round the middle: east to south to west to north. */
    static int[] turn(int x, int z, int turns) {
        for (int i = 0; i < ((turns % 4) + 4) % 4; i++) {
            int was = x;
            x = -z;
            z = was;
        }
        return new int[] {x, z};
    }

    /** The data of a block turned this many quarter turns: stairs, ladders and lying logs turn with it. */
    static int turned(Material material, int data, int turns) {
        if (material.name().endsWith("_STAIRS")) {
            return ChainedMap.stairsData(data, turns);
        }
        if (material == Material.LADDER) {
            return RagoBlazeMap.ladderData(data, turns);
        }
        if ((material == Material.LOG || material == Material.LOG_2) && turns % 2 == 1 && (data & 12) != 12
                && (data & 12) != 0) {
            return (data & 3) | ((data & 12) == 4 ? 8 : 4);
        }
        return data;
    }

    /** A number from (a, b, c) that looks random, from 0 to range - 1 (taken in the frame of the quarter). */
    private static int mix(int a, int b, int c, int range) {
        int h = a * 73856093 ^ b * 19349663 ^ c * 83492791;
        return Math.floorMod(h, range);
    }

    // --- The Mint -------------------------------------------------------------------------------------

    /**
     * The quarter of the Mint where x &gt; 0 and z &gt;= 0 (each block once in the four turns): what
     * stands at (x, z) depends only on its distance from the middle and on max(|x|, |z|) and
     * min(|x|, |z|), so the Mint is the same seen from each bridge.
     */
    private static void mintQuarter(Design d) {
        for (int x = 1; x <= 18; x++) {
            for (int z = 0; z <= 18; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r <= MINT_RADIUS) {
                    mintColumn(d, x, z, r, Math.max(x, z), Math.min(x, z));
                }
            }
        }
    }

    /** The column of the vault in the middle: the core's gold, the roof, its crown. */
    private static void mintMiddle(Design d) {
        mintColumn(d, 0, 0, 0, 0, 0);
        d.point(d.core, 0, Y, 0);
    }

    private static void mintColumn(Design d, int x, int z, double r, int far, int near) {
        // under the plaza, a cone of stone
        int depth = 1 + (int) Math.round((MINT_RADIUS - r) * 0.7);
        for (int y = FLOOR - depth; y < FLOOR; y++) {
            d.set(x, y, z, Material.STONE, (y + far) % 4 == 0 ? 5 : 0);
        }
        if (far < VAULT_HALF) {
            // the floor of the vault, gold and chiseled quartz; lights in its ceiling
            d.set(x, FLOOR, z, (x + z) % 2 == 0 ? Material.GOLD_BLOCK : Material.QUARTZ_BLOCK, (x + z) % 2 == 0 ? 0 : 1);
            d.set(x, VAULT_ROOF, z, far == 1 && near == 1 ? Material.GLOWSTONE : Material.OBSIDIAN, 0);
            // the treasures of the vault: a chest in each corner, the Sky Core in the middle (mintMiddle)
            if (far == VAULT_HALF - 1 && near == VAULT_HALF - 1) {
                d.point(d.vault, x, Y, z);
            }
            return;
        }
        if (far == VAULT_HALF) {
            d.set(x, FLOOR, z, Material.OBSIDIAN, 0);
            for (int y = FLOOR + 1; y < VAULT_ROOF; y++) {
                boolean door = near <= 1 && y <= FLOOR + DOOR_HEIGHT;
                if (door) {
                    d.set(x, y, z, Material.IRON_FENCE, 0);
                    d.point(d.doors, x, y, z);
                } else if (near == VAULT_HALF) {
                    d.set(x, y, z, Material.GOLD_BLOCK, 0);
                } else {
                    d.set(x, y, z, near == 0 && y == FLOOR + DOOR_HEIGHT + 1 ? Material.GOLD_BLOCK : Material.OBSIDIAN, 0);
                }
            }
            d.set(x, VAULT_ROOF, z, Material.OBSIDIAN, 0);
            if (near == VAULT_HALF) {
                d.set(x, VAULT_ROOF + 1, z, Material.GOLD_BLOCK, 0);
            }
            return;
        }
        // the plaza: chiseled quartz at its edge and on a ring, lights on the ring, andesite paths to the bridges
        int ring = (int) r;
        if (r >= MINT_RADIUS - 1) {
            d.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 1);
        } else if (ring == 9 && (near == 0 || near == far)) {
            d.set(x, FLOOR, z, Material.GLOWSTONE, 0);
        } else if (near <= 1) {
            d.set(x, FLOOR, z, Material.STONE, 6);
        } else if (ring == 9) {
            d.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 1);
        } else {
            d.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 0);
        }
        // a low rail of quartz slabs round the edge, open at the four gates
        if (r >= MINT_RADIUS - 1 && near >= 4) {
            d.set(x, FLOOR + 1, z, Material.STEP, 7);
        }
        // the gates: two pillars and a lintel over each bridge
        if (far == 16 && near == 3) {
            d.column(x, z, FLOOR + 1, FLOOR + 4, Material.QUARTZ_BLOCK, 2);
        }
        if (far == 16 && near <= 3) {
            d.set(x, FLOOR + 5, z, Material.QUARTZ_BLOCK, 1);
            if (near == 0) {
                d.set(x, FLOOR + 6, z, Material.GOLD_BLOCK, 0);
            }
        }
        // the counting houses on the diagonals: four quartz pillars under a roof, two chests of the Mint
        int u = x - COUNTING_HOUSE;
        int v = z - COUNTING_HOUSE;
        if (Math.abs(u) <= 2 && Math.abs(v) <= 2) {
            if (Math.abs(u) == 2 && Math.abs(v) == 2) {
                d.column(x, z, FLOOR + 1, FLOOR + 4, Material.QUARTZ_BLOCK, 2);
            }
            d.set(x, FLOOR + 5, z, u == 0 && v == 0 ? Material.GLOWSTONE : Material.QUARTZ_BLOCK, 0);
            if (Math.abs(u) <= 1 && Math.abs(v) <= 1 && Math.abs(u) + Math.abs(v) == 2 && u != v) {
                d.point(d.mint, x, Y, z);
            }
        }
    }

    // --- The Bank Quarters -----------------------------------------------------------------------------

    /** True if (x, z) of the east quarter is on its Bank Quarter: its corners cut by three. */
    static boolean onDistrict(int x, int z) {
        if (x < DISTRICT_NEAR || x > DISTRICT_FAR || Math.abs(z) > DISTRICT_HALF) {
            return false;
        }
        return Math.min(x - DISTRICT_NEAR, DISTRICT_FAR - x) + DISTRICT_HALF - Math.abs(z) >= 3;
    }

    /**
     * The Bank Quarter of the east: a street of stone bricks along the axis between two banks, a
     * statue of gold in its middle, lamps; each bank with a strongbox at its end toward the Mint and
     * a cache at the other, glass windows, a roof up stairs on its outer end.
     */
    private static void district(Design d) {
        for (int x = DISTRICT_NEAR; x <= DISTRICT_FAR; x++) {
            for (int z = -DISTRICT_HALF; z <= DISTRICT_HALF; z++) {
                if (!onDistrict(x, z)) {
                    continue;
                }
                int edge = Math.min(Math.min(x - DISTRICT_NEAR, DISTRICT_FAR - x), DISTRICT_HALF - Math.abs(z));
                int depth = Math.min(10, 1 + edge);
                for (int y = FLOOR - depth; y < FLOOR; y++) {
                    int pick = mix(x, y, Math.abs(z), 6);
                    d.set(x, y, z, pick == 0 ? Material.COBBLESTONE : Material.STONE, pick == 1 ? 5 : 0);
                }
                boolean border = !onDistrict(x + 1, z) || !onDistrict(x - 1, z) || !onDistrict(x, z + 1)
                        || !onDistrict(x, z - 1);
                if (Math.abs(z) <= 2) {
                    d.set(x, FLOOR, z, Material.SMOOTH_BRICK, z == 0 && x % 4 == 2 ? 3 : 0);
                } else if (border) {
                    d.set(x, FLOOR, z, Material.SMOOTH_BRICK, 1);
                    d.set(x, FLOOR + 1, z, Material.STEP, 5);
                } else {
                    d.set(x, FLOOR, z, Material.STONE, 6);
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            bank(d, side);
            // lamps along the street
            for (int x : new int[] {38, 54}) {
                d.column(x, side * 3, FLOOR + 1, FLOOR + 2, Material.FENCE, 0);
                d.set(x, FLOOR + 3, side * 3, Material.GLOWSTONE, 0);
            }
        }
        // the statue in the middle of the street: cover
        d.column(DISTRICT, 0, FLOOR + 1, FLOOR + 2, Material.QUARTZ_BLOCK, 2);
        d.set(DISTRICT, FLOOR + 3, 0, Material.GOLD_BLOCK, 0);
    }

    /** A bank on this side of the street (-1 north, 1 south). */
    private static void bank(Design d, int side) {
        for (int x = BANK_NEAR; x <= BANK_FAR; x++) {
            for (int a = BANK_STREET; a <= BANK_BACK; a++) {
                int z = side * a;
                boolean wall = x == BANK_NEAR || x == BANK_FAR || a == BANK_STREET || a == BANK_BACK;
                if (wall) {
                    for (int y = FLOOR + 1; y < BANK_ROOF; y++) {
                        boolean pillar = (x - BANK_NEAR) % 4 == 0 && (a == BANK_STREET || a == BANK_BACK);
                        boolean door = a == BANK_STREET && x >= DISTRICT - 1 && x <= DISTRICT + 1 && y <= FLOOR + 3;
                        boolean window = !pillar && (y == FLOOR + 2 || y == FLOOR + 3)
                                && ((a == BANK_STREET || a == BANK_BACK) || (a >= 6 && a <= 7));
                        if (door) {
                            continue;
                        }
                        if (pillar || ((x == BANK_NEAR || x == BANK_FAR) && (a == BANK_STREET || a == BANK_BACK))) {
                            d.set(x, y, z, Material.QUARTZ_BLOCK, 2);
                        } else if (window) {
                            d.set(x, y, z, Material.THIN_GLASS, 0);
                        } else {
                            d.set(x, y, z, Material.SMOOTH_BRICK, y == FLOOR + 1 ? 2 : 0);
                        }
                    }
                }
                boolean light = (x == 43 || x == 49) && a == 6;
                d.set(x, BANK_ROOF, z, light ? Material.GLOWSTONE : Material.SMOOTH_BRICK, 0);
                // the parapet, open over the stairs
                boolean arrival = x == BANK_FAR && a >= 7;
                if (wall && !arrival) {
                    d.set(x, BANK_ROOF + 1, z, Material.STEP, 5);
                }
            }
        }
        // gold on the corners of the roof
        d.set(BANK_NEAR, BANK_ROOF + 1, side * BANK_STREET, Material.GOLD_BLOCK, 0);
        d.set(BANK_NEAR, BANK_ROOF + 1, side * BANK_BACK, Material.GOLD_BLOCK, 0);
        d.set(BANK_FAR, BANK_ROOF + 1, side * BANK_STREET, Material.GOLD_BLOCK, 0);
        // the stairs up the outer end, from the street to the roof: solid under each step
        int up = side > 0 ? 2 : 3;
        for (int i = 0; i <= 4; i++) {
            int z = side * (BANK_STREET + i);
            for (int y = FLOOR + 1; y < FLOOR + 1 + i; y++) {
                d.set(BANK_FAR + 1, y, z, Material.SMOOTH_BRICK, 0);
            }
            d.set(BANK_FAR + 1, FLOOR + 1 + i, z, Material.SMOOTH_STAIRS, up);
        }
        d.point(d.strongboxes, BANK_NEAR + 2, Y, side * 7);
        d.point(d.caches, BANK_FAR - 2, Y, side * 7);
    }

    /** The bridge from the Mint to the Bank Quarter, and the half-bridges toward the pads. */
    private static void bridges(Design d) {
        for (int x = 18; x < DISTRICT_NEAR; x++) {
            for (int z = -1; z <= 1; z++) {
                d.set(x, FLOOR, z, Material.SMOOTH_BRICK, z == 0 ? 0 : 2);
            }
            d.set(x, FLOOR - 1, 0, Material.SMOOTH_BRICK, 0);
            if (x % 4 == 2) {
                for (int z : new int[] {-2, 2}) {
                    d.set(x, FLOOR, z, Material.SMOOTH_BRICK, 0);
                    d.set(x, FLOOR + 1, z, Material.COBBLE_WALL, 0);
                    if (x % 8 == 2) {
                        d.set(x, FLOOR + 2, z, Material.GLOWSTONE, 0);
                    }
                }
            }
        }
        // from the Bank Quarter toward its pad, and from the pad back: four blocks of void between
        for (int x = DISTRICT_FAR + 1; x <= DISTRICT_FAR + 4; x++) {
            stub(d, x, 0, x == DISTRICT_FAR + 4);
        }
        int padNear = PAD_AXIS - (int) PAD_RADIUS;
        for (int x = padNear - 3; x < padNear; x++) {
            stub(d, x, 0, x == padNear - 3);
        }
        // the same on the diagonal, from the depot toward its pad
        for (int t = DEPOT + 8; t <= DEPOT + 9; t++) {
            diagonalStub(d, t, t == DEPOT + 9);
        }
        for (int t = PAD_DIAGONAL - 6; t <= PAD_DIAGONAL - 5; t++) {
            diagonalStub(d, t, t == PAD_DIAGONAL - 6);
        }
    }

    /** A block across a half-bridge along x, three wide; broken (cracked) at its end. */
    private static void stub(Design d, int x, int z, boolean end) {
        for (int dz = -1; dz <= 1; dz++) {
            d.set(x, FLOOR, z + dz, Material.SMOOTH_BRICK, end ? 2 : (dz == 0 ? 0 : 1));
        }
        d.set(x, FLOOR - 1, z, Material.SMOOTH_BRICK, 0);
    }

    /** A step of a half-bridge along the diagonal, at (t, t), three wide. */
    private static void diagonalStub(Design d, int t, boolean end) {
        for (int[] at : new int[][] {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
            d.set(t + at[0], FLOOR, t + at[1], Material.SMOOTH_BRICK, end ? 2 : 1);
        }
        d.set(t, FLOOR - 1, t, Material.SMOOTH_BRICK, 0);
    }

    // --- The Customs Depots ------------------------------------------------------------------------------

    /** True if (u, v) from the middle of a depot is on it: a square, its corners cut by two. */
    static boolean onDepot(int u, int v) {
        return Math.abs(u) <= DEPOT_HALF && Math.abs(v) <= DEPOT_HALF
                && (DEPOT_HALF - Math.abs(u)) + (DEPOT_HALF - Math.abs(v)) >= 2;
    }

    /**
     * The Customs Depot of the south-east: a yard of andesite, a shed of spruce and dark oak with a
     * door on each side, hay crates and two strongboxes inside, a ladder to its roof and a cache on
     * it, stacks of logs in the yard.
     */
    private static void depot(Design d) {
        for (int u = -DEPOT_HALF; u <= DEPOT_HALF; u++) {
            for (int v = -DEPOT_HALF; v <= DEPOT_HALF; v++) {
                if (!onDepot(u, v)) {
                    continue;
                }
                int x = DEPOT + u;
                int z = DEPOT + v;
                int edge = Math.min(DEPOT_HALF - Math.abs(u), DEPOT_HALF - Math.abs(v));
                for (int y = FLOOR - 1 - edge; y < FLOOR; y++) {
                    d.set(x, y, z, mix(u, y, v, 5) == 0 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE, 0);
                }
                boolean border = !onDepot(u + 1, v) || !onDepot(u - 1, v) || !onDepot(u, v + 1) || !onDepot(u, v - 1);
                int far = Math.max(Math.abs(u), Math.abs(v));
                int near = Math.min(Math.abs(u), Math.abs(v));
                if (border) {
                    d.set(x, FLOOR, z, Material.COBBLESTONE, 0);
                } else if (far <= SHED_HALF) {
                    d.set(x, FLOOR, z, Material.WOOD, 1);
                } else {
                    d.set(x, FLOOR, z, Material.STONE, 5);
                }
                if (far == SHED_HALF) {
                    for (int y = FLOOR + 1; y < SHED_ROOF; y++) {
                        if (near <= 1 && y <= FLOOR + 3) {
                            continue;
                        }
                        if (near == SHED_HALF) {
                            d.set(x, y, z, Material.LOG_2, 1);
                        } else if (y == SHED_ROOF - 1) {
                            d.set(x, y, z, Material.WOOD, 5);
                        } else if (near == 3 && (y == FLOOR + 2 || y == FLOOR + 3)) {
                            d.set(x, y, z, Material.THIN_GLASS, 0);
                        } else {
                            d.set(x, y, z, Material.WOOD, 1);
                        }
                    }
                    d.set(x, SHED_ROOF + 1, z, Material.WOOD_STEP, 1);
                }
                if (far <= SHED_HALF) {
                    boolean skylight = far <= 1 && !(u == 0 && v == 0);
                    boolean light = Math.abs(u) == 3 && Math.abs(v) == 3;
                    d.set(x, SHED_ROOF, z, skylight ? Material.GLASS : light ? Material.GLOWSTONE : Material.WOOD, light || skylight ? 0 : 5);
                }
            }
        }
        // the ladder inside the east wall, up through the roof
        for (int y = FLOOR + 1; y <= SHED_ROOF; y++) {
            d.set(DEPOT + 4, y, DEPOT - 2, Material.LADDER, 4);
        }
        // hay crates inside, cover between the doors
        for (int[] crate : new int[][] {{-3, -3}, {-3, -2}, {-2, -3}, {3, 2}, {2, 3}, {3, 3}}) {
            d.set(DEPOT + crate[0], FLOOR + 1, DEPOT + crate[1], Material.HAY_BLOCK, 0);
        }
        d.set(DEPOT - 3, FLOOR + 2, DEPOT - 3, Material.HAY_BLOCK, 0);
        d.set(DEPOT + 3, FLOOR + 2, DEPOT + 3, Material.HAY_BLOCK, 0);
        // stacks of spruce logs in the yard
        for (int[] stack : new int[][] {{6, -6}, {6, -5}, {-6, 6}, {-5, 6}}) {
            d.column(DEPOT + stack[0], DEPOT + stack[1], FLOOR + 1, FLOOR + 2, Material.LOG, 1);
        }
        d.point(d.strongboxes, DEPOT - 4, Y, DEPOT + 4);
        d.point(d.strongboxes, DEPOT + 4, Y, DEPOT - 4);
        d.point(d.caches, DEPOT, SHED_ROOF + 1, DEPOT);
    }

    // --- The pads, the islets, the pods -------------------------------------------------------------------

    /**
     * An extraction pad round (cx, cz): polished diorite, the iron base of the beacon in its middle
     * (the game lights the beacon on it), the circle where one extracts in cyan clay, four quartz
     * pillars with sea lanterns just out of it for cover.
     */
    private static void pad(Design d, int cx, int cz) {
        int reach = (int) Math.ceil(PAD_RADIUS);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > PAD_RADIUS) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                int depth = 1 + (int) ((PAD_RADIUS - r) * 1.2);
                for (int y = FLOOR - depth; y < FLOOR; y++) {
                    d.set(x, y, z, Material.STONE, mix(dx, y, dz, 3) == 0 ? 3 : 0);
                }
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    d.set(x, FLOOR, z, Material.IRON_BLOCK, 0);
                } else if (r >= EXTRACT_RADIUS - 0.5 && r < EXTRACT_RADIUS + 0.5) {
                    d.set(x, FLOOR, z, Material.STAINED_CLAY, 9);
                } else if (r >= PAD_RADIUS - 1) {
                    d.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 1);
                } else {
                    d.set(x, FLOOR, z, Material.STONE, 4);
                }
                if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                    d.column(x, z, FLOOR + 1, FLOOR + 3, Material.QUARTZ_BLOCK, 2);
                    d.set(x, FLOOR + 4, z, Material.SEA_LANTERN, 0);
                }
            }
        }
        d.point(d.beacons, cx, Y, cz);
    }

    /**
     * An islet: grass over dirt and stone, a shrine of cobblestone walls under a slab roof over its
     * cache, an oak (leaves that never decay) on the side away from the pods.
     */
    private static void islet(Design d, int cx, int cz, boolean mirrored) {
        int reach = (int) Math.ceil(ISLET_RADIUS);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > ISLET_RADIUS) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                int depth = 2 + (int) ((ISLET_RADIUS - r) * 1.5);
                for (int y = FLOOR - depth; y < FLOOR; y++) {
                    Material rock = y == FLOOR - 1 ? Material.DIRT
                            : mix(mirrored ? dz : dx, y, mirrored ? dx : dz, 4) == 0 ? Material.MOSSY_COBBLESTONE : Material.STONE;
                    d.set(x, y, z, rock, 0);
                }
                d.set(x, FLOOR, z, Material.GRASS, 0);
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        d.column(x, z, FLOOR + 1, FLOOR + 2, Material.COBBLE_WALL, 0);
                    }
                    d.set(x, FLOOR + 3, z, Material.STEP, 3);
                }
            }
        }
        // the oak on the side away from the gangways, clear of the shrine
        int tx = cx + (mirrored ? 0 : -5);
        int tz = cz + (mirrored ? -5 : 0);
        d.column(tx, tz, FLOOR + 1, FLOOR + 4, Material.LOG, 0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int y = FLOOR + 3; y <= FLOOR + 5; y++) {
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    boolean trunk = dx == 0 && dz == 0 && y <= FLOOR + 4;
                    if (!corner && !trunk && (y < FLOOR + 5 || Math.abs(dx) + Math.abs(dz) <= 2)) {
                        d.set(tx + dx, y, tz + dz, Material.LEAVES, 4);
                    }
                }
            }
        }
        d.set(tx, FLOOR + 6, tz, Material.LEAVES, 4);
        d.point(d.caches, cx, Y, cz);
    }

    /**
     * An insertion pod: a disc of prismarine, a sea lantern under its spawn, a cache two blocks
     * behind it (away from the Mint).
     */
    private static void pod(Design d, int cx, int cz) {
        int reach = (int) Math.ceil(POD_RADIUS);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > POD_RADIUS) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                if (r < 0.5) {
                    d.set(x, FLOOR, z, Material.SEA_LANTERN, 0);
                } else {
                    d.set(x, FLOOR, z, Material.PRISMARINE, r >= 2.5 ? 1 : 2);
                }
                if (r <= 2.5) {
                    d.set(x, FLOOR - 1, z, Material.PRISMARINE, 0);
                }
                if (r <= 1.5) {
                    d.set(x, FLOOR - 2, z, Material.STONE, 0);
                }
            }
        }
        d.set(cx, FLOOR - 3, cz, Material.SEA_LANTERN, 0);
        int[] back = behind(cx, cz);
        d.point(d.caches, cx + back[0], Y, cz + back[1]);
        int[] at = turn(cx, cz, d.turns);
        d.pods.add(at);
    }

    /** Two blocks from a pod away from the middle, rounded: where its cache stands. */
    static int[] behind(int cx, int cz) {
        double length = Math.sqrt((double) cx * cx + (double) cz * cz);
        return new int[] {(int) Math.round(2 * cx / length), (int) Math.round(2 * cz / length)};
    }

    /** The gangway of spruce from a pod to its islet, three wide. */
    private static void gangway(Design d, int[] from, int[] to) {
        double dx = to[0] - from[0];
        double dz = to[1] - from[1];
        int steps = (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) * 4);
        for (int i = 0; i <= steps; i++) {
            double x = from[0] + dx * i / steps;
            double z = from[1] + dz * i / steps;
            int bx = (int) Math.round(x);
            int bz = (int) Math.round(z);
            for (int[] at : new int[][] {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
                d.set(bx + at[0], FLOOR, bz + at[1], Material.WOOD, 1);
            }
            if (i % 12 == 0) {
                d.set(bx, FLOOR - 1, bz, Material.LOG, 1);
            }
        }
    }
}
