package gg.rago.bedwars;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;

/**
 * RagoClaim, the map of Sky Claim (Abel's list of new modes, item 2: « chaque laine de sa couleur
 * posée au-dessus du vide rapporte »; 15/12: « créé de nouvelle map optimizé pour le game sens, le
 * block placement ... mais faut aussi qu'elle soit belle »): an original map made by the plugin the
 * first time a mode plays it, for this mode alone. Two sky citadels face each other over a big void,
 * red in the west, blue in the east; between them, the Field: the void the teams cover with their
 * wool, its only map blocks the anchors a bridge starts from.
 *
 * <p>The map is the same for both teams seen in a mirror (x to -x, z kept): each team has the high
 * lane on its north and the low one on its south, the same distances everywhere. In a team's frame
 * (a, b) = (x times its {@link #side}, z), a grows towards its base:
 * <ul>
 * <li>the citadel: a deck of quartz edged with dark prismarine, {@value #BASE_FRONT} to
 * {@value #BASE_BACK} blocks from the middle, its spawn on a pad of the team's clay before a gate
 * hung with its wool, two low walls of cover near the front, sea lanterns on posts;</li>
 * <li>the Balcony, its high wing: stairs up from the north side of the deck to a terrace
 * {@value #LANE_RISE} blocks over the floor, the start of the high lane;</li>
 * <li>the Dock, its low wing: stairs down from the south side to a quay {@value #LANE_RISE} blocks
 * under the floor, the start of the low lane;</li>
 * <li>three anchors of the team's half of the Field: the Cairn of the middle lane (a 3x3 of andesite
 * at floor level), the Perch of the high lane (a slender tower of prismarine, as high as the
 * Balcony) and the Buoy of the low lane (as low as the Dock);</li>
 * <li>in the middle, shared: the Crown, a 9x9 of void framed by four obelisks of quartz, worth the
 * most; the Eyrie, a white spire as high as the high lane, north; the Hollow, an islet as low as the
 * low lane, south; the void around each is worth more ({@link #zoneOf}).</li>
 * </ul>
 * The metrics follow those of the known Bed Wars maps without copying any: 16 blocks of void from a
 * base to its Cairn and 11 from the Cairn to the obelisks of the Crown (base to diamond island, then to
 * the middle, on the Hypixel maps of 4 teams: 15 to 25), 17 then 16 on the high lane, 17 then 15 on the
 * low one, a build limit {@value #BUILD_ABOVE} blocks over the floor (Hypixel's maps: 16 to 26 over
 * the beds; the duels of Minemen: about 7), the void 20 under the floor. No body of an island ever gets wider going down:
 * whoever falls past an edge falls to the void, never onto a ledge under the lowest place a block
 * can go. The design is a starting value, to confirm with Abel.
 */
final class SkyClaimMap {

    static final String WORLD = "RagoClaim";
    /** The top of the decks: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The Balcony, the Perches and the Eyrie are this much over the floor; the Dock, the Buoys and the Hollow this much under. */
    static final int LANE_RISE = 5;
    static final int HIGH = FLOOR + LANE_RISE;
    static final int LOW = FLOOR - LANE_RISE;
    /** No block higher than this many blocks over the floor... */
    static final int BUILD_ABOVE = 12;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** ...nor lower than this (hauteur-min): room to clutch under the low lane, no bridge far under it. */
    static final int FLOOR_LIMIT = FLOOR - 8;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;

    /** Each deck, from BASE_FRONT (towards the middle) to BASE_BACK on its side, z -BASE_HALF_Z to BASE_HALF_Z. */
    static final int BASE_FRONT = 36;
    static final int BASE_BACK = 54;
    static final int BASE_HALF_Z = 10;
    /** The spawn of each team, in the middle of its pad: SPAWN_A from the middle, z 0. */
    static final int SPAWN_A = 50;
    /** The gate behind the spawn. */
    static final int GATE_A = 53;
    /** The Balcony and the Dock: from WING_FRONT to WING_BACK, |z| from WING_NEAR to WING_FAR. */
    static final int WING_FRONT = 38;
    static final int WING_BACK = 46;
    static final int WING_NEAR = 16;
    static final int WING_FAR = 21;
    /** The stairs to each wing, three wide. */
    static final int STAIRS_A1 = 40;
    static final int STAIRS_A2 = 42;
    /** The Cairn of the middle lane: a 3x3 around (CAIRN_A, 0), its top at the floor. */
    static final int CAIRN_A = 18;
    /** The Perch (high lane) and the Buoy (low lane): 3x3 around (LANE_A, -LANE_Z) and (LANE_A, LANE_Z). */
    static final int LANE_A = 19;
    static final int LANE_Z = 16;
    /** The four obelisks of the Crown, at (±OBELISK, ±OBELISK), their sea lantern at OBELISK_TOP. */
    static final int OBELISK = 5;
    static final int OBELISK_TOP = FLOOR + 3;
    /** The Eyrie, a 3x3 spire around (0, -SPIRE_Z), and the Hollow, a 5x5 islet around (0, SPIRE_Z). */
    static final int SPIRE_Z = 16;

    /** The Field, where the wool scores: |x| up to FIELD_X (to the front of the decks), |z| up to FIELD_Z. */
    static final int FIELD_X = 35;
    static final int FIELD_Z = 22;
    /** The Crown: |x| and |z| up to CROWN_HALF. */
    static final int CROWN_HALF = 4;
    /** The Eyrie (north) and the Hollow (south): |x| up to SIDE_HALF_X, |z| from SIDE_NEAR to FIELD_Z. */
    static final int SIDE_HALF_X = 6;
    static final int SIDE_NEAR = 10;
    /** No block placed farther out than this: nobody builds a world of their own away from the fight. */
    static final int ARENA_X = 60;
    static final int ARENA_Z = 28;

    /** The zones of the Field ({@link #zoneOf}). */
    static final int NONE = 0;
    static final int CROWN = 1;
    static final int EYRIE = 2;
    static final int HOLLOW = 3;
    static final String[] ZONE_NAMES = {"", "Crown", "Eyrie", "Hollow"};

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private SkyClaimMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    // --- The rules of the map -----------------------------------------------------------------------

    /** True if the column (x, z) is in the Field: wool there may score. */
    static boolean inField(int x, int z) {
        return Math.abs(x) <= FIELD_X && Math.abs(z) <= FIELD_Z;
    }

    /** The zone of the column (x, z): {@link #CROWN}, {@link #EYRIE}, {@link #HOLLOW}, else {@link #NONE}. */
    static int zoneOf(int x, int z) {
        if (Math.abs(x) <= CROWN_HALF && Math.abs(z) <= CROWN_HALF) {
            return CROWN;
        }
        if (Math.abs(x) <= SIDE_HALF_X && Math.abs(z) >= SIDE_NEAR && Math.abs(z) <= FIELD_Z) {
            return z < 0 ? EYRIE : HOLLOW;
        }
        return NONE;
    }

    /** What a square of the column (x, z) is worth at a pulse: 0 out of the Field, the zone's weight in one, else 1. */
    static int weight(int x, int z, int crownWeight, int sideWeight) {
        if (!inField(x, z)) {
            return 0;
        }
        switch (zoneOf(x, z)) {
            case CROWN:
                return crownWeight;
            case EYRIE:
            case HOLLOW:
                return sideWeight;
            default:
                return 1;
        }
    }

    /** True if nothing of the map is in the column (x, z) at y or under: a block there is over the void. */
    static boolean overVoid(int x, int y, int z) {
        Integer lowest = Footprint.LOWEST.get(Instance.key(x, 0, z));
        return lowest == null || lowest > y;
    }

    /** True if a block of a team's wool at this place covers a square of the Field: over the void, in the Field. */
    static boolean counts(int x, int y, int z) {
        return inField(x, z) && overVoid(x, y, z);
    }

    /** True if this place is on a spawn pad or just over it: no block goes there. */
    static boolean onSpawn(int x, int y, int z) {
        return Math.abs(Math.abs(x) - SPAWN_A) <= 1 && Math.abs(z) <= 1 && y >= Y && y <= Y + 2;
    }

    /** True if this place is too far out of the map for a block. */
    static boolean outOfArena(int x, int z) {
        return Math.abs(x) > ARENA_X || Math.abs(z) > ARENA_Z;
    }

    /**
     * Works out where the map is in each column, away from the server's thread before the first
     * game (nothing of Bukkit, only the plan), so that no pulse waits for it.
     */
    static void survey() {
        Footprint.LOWEST.size();
    }

    /** The lowest block of the map in each column (x, 0, z) that has one: computed once from the plan. */
    private static final class Footprint {
        static final Map<Long, Integer> LOWEST = lowest(plan());

        private static Map<Long, Integer> lowest(CtfMaps.Plan plan) {
            Map<Long, Integer> lowest = new HashMap<>();
            for (Long key : plan.blocks.keySet()) {
                long column = Instance.key(Instance.xOf(key), 0, Instance.zOf(key));
                int y = Instance.yOf(key);
                Integer before = lowest.get(column);
                if (before == null || y < before) {
                    lowest.put(column, y);
                }
            }
            return Collections.unmodifiableMap(lowest);
        }
    }

    // --- The plan -------------------------------------------------------------------------------------

    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        for (TeamColor color : TEAMS) {
            int side = side(color);
            int colour = color.woolData();
            citadel(plan, side, colour);
            balcony(plan, side, colour);
            dock(plan, side, colour);
            cairn(plan, side);
            perch(plan, side);
            buoy(plan, side);
        }
        crown(plan);
        eyrie(plan);
        hollow(plan);
        return plan;
    }

    /** Sets a block given in the frame of this side's team. */
    private static void put(CtfMaps.Plan plan, int side, int a, int y, int b, Material material, int data) {
        plan.set(side * a, y, b, material, data);
    }

    /** Andesite, polished now and then, always the same at the same place. */
    private static int worn(int x, int z) {
        return Math.floorMod(Math.abs(x) * 7 + z * 13 + Math.abs(x) * z, 5) == 0 ? 6 : 5;
    }

    /** A post of cobblestone wall this many blocks high from y, a sea lantern on its top. */
    private static void lamp(CtfMaps.Plan plan, int x, int y, int z, int height) {
        plan.fill(x, y, z, x, y + height - 1, z, Material.COBBLE_WALL, 0);
        plan.set(x, y + height, z, Material.SEA_LANTERN);
    }

    /** A lantern hung under a block at y: two blocks of wall, then the sea lantern. */
    private static void hanging(CtfMaps.Plan plan, int x, int y, int z) {
        plan.fill(x, y - 2, z, x, y - 1, z, Material.COBBLE_WALL, 0);
        plan.set(x, y - 3, z, Material.SEA_LANTERN);
    }

    // --- The citadels ---------------------------------------------------------------------------------

    /** True if (a, b) is in the deck shrunk by inset on every side, its corners cut two blocks deep. */
    static boolean inDeck(int a, int b, int inset) {
        int front = BASE_FRONT + inset;
        int back = BASE_BACK - inset;
        int half = BASE_HALF_Z - inset;
        if (a < front || a > back || Math.abs(b) > half) {
            return false;
        }
        return Math.min(a - front, back - a) + half - Math.abs(b) >= 2;
    }

    private static boolean deckEdge(int a, int b) {
        return inDeck(a, b, 0) && (!inDeck(a - 1, b, 0) || !inDeck(a + 1, b, 0) || !inDeck(a, b - 1, 0)
                || !inDeck(a, b + 1, 0));
    }

    private static boolean besideEdge(int a, int b) {
        return deckEdge(a - 1, b) || deckEdge(a + 1, b) || deckEdge(a, b - 1) || deckEdge(a, b + 1);
    }

    /**
     * The deck of a team: quartz edged with dark prismarine, a ring of the team's clay inside the
     * edge, a runway of prismarine bricks from the pad to the front; its body under it, narrower at
     * each layer down; the spawn pad, the gate, the cover, the posts and the rails at the back.
     */
    private static void citadel(CtfMaps.Plan plan, int side, int colour) {
        for (int a = BASE_FRONT; a <= BASE_BACK; a++) {
            for (int b = -BASE_HALF_Z; b <= BASE_HALF_Z; b++) {
                if (!inDeck(a, b, 0)) {
                    continue;
                }
                if (deckEdge(a, b)) {
                    put(plan, side, a, FLOOR, b, Material.PRISMARINE, 2);
                } else if (besideEdge(a, b)) {
                    put(plan, side, a, FLOOR, b, Material.STAINED_CLAY, colour);
                } else if (b == 0 && a < SPAWN_A - 1) {
                    put(plan, side, a, FLOOR, b, Material.PRISMARINE, 1);
                } else {
                    put(plan, side, a, FLOOR, b, Material.QUARTZ_BLOCK, 0);
                }
            }
        }
        // the body, narrower at each layer down: nobody lands on it
        for (int inset = 1; inset <= 8; inset++) {
            for (int a = BASE_FRONT; a <= BASE_BACK; a++) {
                for (int b = -BASE_HALF_Z; b <= BASE_HALF_Z; b++) {
                    if (!inDeck(a, b, inset)) {
                        continue;
                    }
                    int x = side * a;
                    if (inset == 1) {
                        put(plan, side, a, FLOOR - inset, b, Material.QUARTZ_BLOCK, 0);
                    } else if (inset <= 3) {
                        put(plan, side, a, FLOOR - inset, b, Material.STONE, worn(x, b));
                    } else if (inset <= 6) {
                        put(plan, side, a, FLOOR - inset, b, worn(x, b) == 6 ? Material.COBBLESTONE : Material.STONE, 0);
                    } else {
                        put(plan, side, a, FLOOR - inset, b, Material.PRISMARINE, 0);
                    }
                }
            }
        }
        // the spawn pad: chiseled quartz in a ring of the team's clay
        for (int a = SPAWN_A - 1; a <= SPAWN_A + 1; a++) {
            for (int b = -1; b <= 1; b++) {
                put(plan, side, a, FLOOR, b, Material.STAINED_CLAY, colour);
            }
        }
        put(plan, side, SPAWN_A, FLOOR, 0, Material.QUARTZ_BLOCK, 1);
        // the gate behind the spawn: two pillars, a lintel with a lantern, the team's wool hung under it
        for (int b : new int[] {-3, 3}) {
            for (int y = Y; y <= FLOOR + 5; y++) {
                put(plan, side, GATE_A, y, b, Material.QUARTZ_BLOCK, 2);
            }
        }
        for (int b = -3; b <= 3; b++) {
            put(plan, side, GATE_A, FLOOR + 6, b, Math.abs(b) == 3 ? Material.QUARTZ_BLOCK : Material.PRISMARINE,
                    Math.abs(b) == 3 ? 1 : 2);
            put(plan, side, GATE_A, FLOOR + 7, b, Material.STEP, 7);
        }
        put(plan, side, GATE_A, FLOOR + 6, 0, Material.SEA_LANTERN, 0);
        for (int b = -2; b <= 2; b++) {
            put(plan, side, GATE_A, FLOOR + 5, b, Material.WOOL, colour);
        }
        for (int b = -1; b <= 1; b++) {
            put(plan, side, GATE_A, FLOOR + 4, b, Material.WOOL, colour);
        }
        // cover near the front: a block and a slab of quartz, three wide, each side of the runway
        for (int b = 4; b <= 6; b++) {
            for (int sign : new int[] {-1, 1}) {
                put(plan, side, 40, Y, sign * b, Material.QUARTZ_BLOCK, 0);
                put(plan, side, 40, Y + 1, sign * b, Material.STEP, 7);
            }
        }
        // posts at the four corners of the deck, lanterns hung under them
        for (int a : new int[] {38, 52}) {
            for (int b : new int[] {-8, 8}) {
                lamp(plan, side * a, Y, b, 2);
            }
        }
        for (int a : new int[] {37, 53}) {
            for (int b : new int[] {-8, 8}) {
                hanging(plan, side * a, FLOOR, b);
            }
        }
        // iron rails round the back half; the front and the stairs open
        for (int a = 47; a <= BASE_BACK; a++) {
            for (int b = -BASE_HALF_Z; b <= BASE_HALF_Z; b++) {
                if (deckEdge(a, b)) {
                    put(plan, side, a, Y, b, Material.IRON_FENCE, 0);
                }
            }
        }
    }

    /** True if (a, b) is on the Balcony (south: false) or the Dock (true): the wing of that side. */
    static boolean inWing(int a, int b, boolean south) {
        int z = south ? b : -b;
        return a >= WING_FRONT && a <= WING_BACK && z >= WING_NEAR && z <= WING_FAR;
    }

    /**
     * The stairs from the side of the deck to a wing (north: up to the Balcony; south: down to the
     * Dock), quartz stairs on quartz, three wide.
     */
    private static void stairs(CtfMaps.Plan plan, int side, boolean south) {
        int sign = south ? 1 : -1;
        for (int step = 1; step <= LANE_RISE; step++) {
            int b = sign * (BASE_HALF_Z + step);
            int y = south ? FLOOR + 1 - step : FLOOR + step;
            for (int a = STAIRS_A1; a <= STAIRS_A2; a++) {
                // their high side to the north: up towards the Balcony, down towards the Dock
                put(plan, side, a, y, b, Material.QUARTZ_STAIRS, 3);
                for (int under = y - 2; under < y; under++) {
                    put(plan, side, a, under, b, Material.QUARTZ_BLOCK, 0);
                }
            }
        }
    }

    /**
     * A wing at height top: its floor (a border of dark prismarine, the inside of the given block,
     * two sea lanterns), its body narrower each layer down, a rail of the team's glass on its far
     * and back sides, a post at each back corner. The front is open: the lane starts there.
     */
    private static void wing(CtfMaps.Plan plan, int side, int colour, boolean south, int top, Material inside, int data) {
        int sign = south ? 1 : -1;
        for (int a = WING_FRONT; a <= WING_BACK; a++) {
            for (int z = WING_NEAR; z <= WING_FAR; z++) {
                boolean edge = a == WING_FRONT || a == WING_BACK || z == WING_NEAR || z == WING_FAR;
                put(plan, side, a, top, sign * z, edge ? Material.PRISMARINE : inside, edge ? 2 : data);
            }
        }
        int middleA = (WING_FRONT + WING_BACK) / 2;
        int middleZ = (WING_NEAR + WING_FAR) / 2;
        put(plan, side, middleA, top, sign * middleZ, Material.SEA_LANTERN, 0);
        put(plan, side, middleA, top, sign * (middleZ + 1), Material.SEA_LANTERN, 0);
        for (int inset = 1; inset <= 2; inset++) {
            for (int a = WING_FRONT + inset; a <= WING_BACK - inset; a++) {
                for (int z = WING_NEAR + inset; z <= WING_FAR - inset; z++) {
                    put(plan, side, a, top - inset, sign * z, inset == 1 ? Material.QUARTZ_BLOCK : Material.PRISMARINE,
                            inset == 1 ? 0 : 1);
                }
            }
        }
        for (int y = top - 4; y <= top - 3; y++) {
            for (int z = middleZ; z <= middleZ + 1; z++) {
                put(plan, side, middleA, y, sign * z, Material.PRISMARINE, 2);
            }
        }
        for (int a = WING_FRONT + 1; a < WING_BACK; a++) {
            put(plan, side, a, top + 1, sign * WING_FAR, Material.STAINED_GLASS_PANE, colour);
        }
        for (int z = WING_NEAR + 1; z < WING_FAR; z++) {
            put(plan, side, WING_BACK, top + 1, sign * z, Material.STAINED_GLASS_PANE, colour);
        }
        lamp(plan, side * WING_BACK, top + 1, sign * WING_FAR, 2);
        lamp(plan, side * WING_BACK, top + 1, sign * WING_NEAR, 2);
    }

    /** The Balcony: up the stairs on the north side, the start of the high lane. */
    private static void balcony(CtfMaps.Plan plan, int side, int colour) {
        stairs(plan, side, false);
        wing(plan, side, colour, false, HIGH, Material.PRISMARINE, 1);
    }

    /** The Dock: down the stairs on the south side, the start of the low lane. */
    private static void dock(CtfMaps.Plan plan, int side, int colour) {
        stairs(plan, side, true);
        wing(plan, side, colour, true, LOW, Material.PRISMARINE, 0);
    }

    // --- The anchors of the Field ---------------------------------------------------------------------

    /**
     * A 3x3 anchor around (x, z), its top at top (a ring of the given block round a sea lantern), its
     * body 3x3 down to wideFoot, then its core alone down to foot.
     */
    private static void anchor(CtfMaps.Plan plan, int x, int z, int top, Material ring, int ringData, Material body,
            int bodyData, int wideFoot, int foot) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                plan.set(x + dx, top, z + dz, ring, ringData);
                for (int y = wideFoot; y < top; y++) {
                    plan.set(x + dx, y, z + dz, body, body == Material.STONE ? worn(x + dx, z + dz) : bodyData);
                }
            }
        }
        plan.set(x, top, z, Material.SEA_LANTERN);
        for (int y = foot; y < wideFoot; y++) {
            plan.set(x, y, z, Material.PRISMARINE, 2);
        }
    }

    /** The Cairn of the middle lane: andesite at floor level, 16 blocks of void from the deck, 11 from the Crown. */
    private static void cairn(CtfMaps.Plan plan, int side) {
        anchor(plan, side * CAIRN_A, 0, FLOOR, Material.STONE, 6, Material.STONE, 5, FLOOR - 5, FLOOR - 13);
    }

    /** The Perch of the high lane: a slender tower of prismarine as high as the Balcony. */
    private static void perch(CtfMaps.Plan plan, int side) {
        anchor(plan, side * LANE_A, -LANE_Z, HIGH, Material.PRISMARINE, 1, Material.PRISMARINE, 0, FLOOR - 1, FLOOR - 10);
    }

    /** The Buoy of the low lane: as low as the Dock. */
    private static void buoy(CtfMaps.Plan plan, int side) {
        anchor(plan, side * LANE_A, LANE_Z, LOW, Material.PRISMARINE, 2, Material.PRISMARINE, 0, LOW - 3, LOW - 9);
    }

    /** The four obelisks round the Crown: pillars of quartz from far under the floor, a sea lantern on each. */
    private static void crown(CtfMaps.Plan plan) {
        for (int x : new int[] {-OBELISK, OBELISK}) {
            for (int z : new int[] {-OBELISK, OBELISK}) {
                plan.fill(x, FLOOR - 12, z, x, OBELISK_TOP - 1, z, Material.QUARTZ_BLOCK, 2);
                plan.set(x, OBELISK_TOP, z, Material.SEA_LANTERN);
            }
        }
    }

    /** The Eyrie: a white spire as high as the high lane, north of the Crown. */
    private static void eyrie(CtfMaps.Plan plan) {
        anchor(plan, 0, -SPIRE_Z, HIGH, Material.QUARTZ_BLOCK, 1, Material.QUARTZ_BLOCK, 2, FLOOR - 2, FLOOR - 12);
    }

    /** True if (x, z) is on the Hollow: a 5x5 round (0, SPIRE_Z), its corners cut. */
    static boolean inHollow(int x, int z) {
        int dx = Math.abs(x);
        int dz = Math.abs(z - SPIRE_Z);
        return dx <= 2 && dz <= 2 && !(dx == 2 && dz == 2);
    }

    /** The Hollow: an islet of prismarine as low as the low lane, south of the Crown. */
    private static void hollow(CtfMaps.Plan plan) {
        for (int x = -2; x <= 2; x++) {
            for (int z = SPIRE_Z - 2; z <= SPIRE_Z + 2; z++) {
                if (!inHollow(x, z)) {
                    continue;
                }
                boolean edge = Math.abs(x) == 2 || Math.abs(z - SPIRE_Z) == 2;
                plan.set(x, LOW, z, Material.PRISMARINE, edge ? 2 : 1);
            }
        }
        anchor(plan, 0, SPIRE_Z, LOW - 1, Material.PRISMARINE, 0, Material.PRISMARINE, 0, LOW - 2, LOW - 8);
        plan.set(0, LOW - 1, SPIRE_Z, Material.PRISMARINE, 0);
        plan.set(0, LOW, SPIRE_Z, Material.SEA_LANTERN);
    }

    // --- The points of the map ------------------------------------------------------------------------

    /** Where each team spawns, its bed point (none stands there: no bed in Sky Claim), the spectators, the limits. */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
            MapPoint spawn = new MapPoint(side * SPAWN_A + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            BedwarsMap.Team team = map.team(color);
            team.spawn = spawn;
            team.bed = new MapPoint(side * (SPAWN_A + 2), Y, 0, 0f, 0f);
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        map.setSpectators(new MapPoint(0.5, FLOOR + 22, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setFloorY(FLOOR_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
