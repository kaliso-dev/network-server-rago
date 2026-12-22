package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Bot Lanes, Rago Lanes (Abel, 15/12: « créé de nouvelle map optimizé puor le game sens, le
 * block placement, les possiblité de jouer et de faire des moove mais faut aussi qu'elle soit belle »):
 * an original two-team map made by the plugin the first time a mode plays it, for Bot Lanes alone (in
 * {@link MapStore#ownModesOnly}). Its metrics are those of the known Bed Wars maps: fifteen blocks of
 * void from a team's ground to the middle of a lane (as from a base to its diamonds), a lane about
 * ninety blocks from one gate to the other, a build limit twenty blocks over the floor; the layout is
 * its own, made for the RagoBots that walk and bridge along its lanes.
 *
 * <p>Red in the west, blue in the east, the map the same for both seen in a mirror (x to -x): each
 * lane is the same for both teams. Three lanes go along x, at z -{@value #LANE_Z} (north), 0 (mid) and
 * {@value #LANE_Z} (south), every one at the height of the floor, nothing on their line: the RagoBots
 * go straight along them. From the middle out, on each lane: its middle (the Forum on the mid lane,
 * with the two emerald generators; a Shrine on each side lane, with pillars to hide behind), fifteen
 * blocks of void to bridge, then the team's Tower of that lane (an arch over the lane on its platform,
 * a deck on its top up a ladder: the high ground, its crystal on it), a causeway to the Gate of that
 * lane in the Rampart, the long wall of the team that joins its three lanes, and behind it the Keep:
 * the bed in front (the RagoBots come at it from the lanes), the spawn on its wool, the forge, the shop
 * and the upgrades, two corner towers to shoot from, the banner wall at the back. Between the mid tower
 * and each side tower lies the team's Grove, a green island with a diamond generator three blocks of
 * void away from each tower: the way from one lane to another. Under each lane, between its middle and
 * each Tower, a Ruin four blocks under the floor: ground to land on. Under the islands hangs their rock.
 * The design is a starting value, to confirm with Abel.
 */
final class BotLanesMap {

    static final String WORLD = "RagoLanes";
    /** The top of the ground: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;

    // On a team's half, u = side * x is the distance from the middle (the block x 0 is the middle,
    // its own mirror), and v = z: both halves are the same seen in a mirror.

    /** The three lanes, along x: lane i at z (i - 1) * LANE_Z, the north lane first. */
    static final int LANES = 3;
    static final int LANE_Z = 24;
    /** The middle lane (index), whose middle is the Forum. */
    static final int MID = 1;
    static final String[] LANE_NAMES = {"North", "Mid", "South"};

    /** The middle of each lane, at u 0: a disc of this radius. */
    static final int MIDDLE_RADIUS = 6;
    /** The emerald generators of the Forum, at (0, ±EMERALD_Z). */
    static final int EMERALD_Z = 4;

    /** The Tower of each lane of a team: its arch at u TOWER_U, its platform PLATFORM blocks around it. */
    static final int TOWER_U = 26;
    static final int PLATFORM = 4;
    /** The arch: pillars from Y to the deck, the deck at DECK (stand on it one block over), its crystal on it. */
    static final int DECK = Y + 3;
    /** The ladder up to the deck, at u LADDER_U on the side of the pillar at v -LADDER_V of the lane. */
    static final int LADDER_U = TOWER_U + 2;
    static final int LADDER_V = 3;

    /** The causeway from the Tower to the Gate, three blocks wide. */
    static final int CAUSEWAY_FROM = TOWER_U + PLATFORM + 1;
    /** The Rampart, from u RAMPART_FRONT to RAMPART_BACK, v -RAMPART_HALF to RAMPART_HALF. */
    static final int RAMPART_FRONT = 40;
    static final int RAMPART_BACK = 44;
    static final int RAMPART_HALF = LANE_Z + 4;
    /** The Gate of each lane in the Rampart: where its RagoBots set out from, on the walk of the Rampart. */
    static final int GATE_U = 42;

    /** The Keep, from u KEEP_FRONT to KEEP_BACK, v -KEEP_HALF to KEEP_HALF, its back corners cut. */
    static final int KEEP_FRONT = 45;
    static final int KEEP_BACK = 62;
    static final int KEEP_HALF = 11;
    private static final int KEEP_CUT = 3;
    /** The bed, its foot at u BED_U, its head towards the middle. */
    static final int BED_U = 50;
    /** The spawn on its wool, the forge behind it, the shop on (SHOP_U, SHOP_V) and the upgrades on (SHOP_U, -SHOP_V). */
    static final int SPAWN_U = 56;
    static final int FORGE_U = 59;
    static final int SHOP_U = 55;
    static final int SHOP_V = 6;
    /** The towers at the back corners of the Keep: u CORNER_U to CORNER_U + 3, |v| CORNER_V to CORNER_V + 3. */
    static final int CORNER_U = 57;
    static final int CORNER_V = 8;
    static final int CORNER_TOP = Y + 4;

    /** The Grove of a team between its mid Tower and each side Tower, its diamond generator in its middle. */
    static final int GROVE_U = TOWER_U - 2;
    static final int GROVE_V = 12;
    static final int GROVE_RADIUS = 4;

    /** The Ruin under each lane between its middle and each Tower: its top RUIN_Y, at (RUIN_U, lane ± RUIN_V). */
    static final int RUIN_U = 13;
    static final int RUIN_V = 4;
    static final int RUIN_Y = FLOOR - 4;

    /** No block higher than this. */
    static final int BUILD_LIMIT = FLOOR + 20;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 24;

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};
    private static final int[] SIGNS = {-1, 1};

    private BotLanesMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The z of the line of this lane (0 to 2). */
    static int laneZ(int lane) {
        return (lane - MID) * LANE_Z;
    }

    /** The lane whose line is nearest this z. */
    static int laneAt(double z) {
        int lane = (int) Math.round(z / LANE_Z) + MID;
        return Math.max(0, Math.min(LANES - 1, lane));
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        for (int lane = 0; lane < LANES; lane++) {
            if (lane == MID) {
                forum(plan);
            } else {
                shrine(plan, laneZ(lane));
            }
        }
        for (TeamColor color : TEAMS) {
            Half half = new Half(plan, side(color));
            int colour = color.woolData();
            keep(half, colour);
            rampart(half, colour);
            for (int lane = 0; lane < LANES; lane++) {
                int z = laneZ(lane);
                causeway(half, z);
                tower(half, z, colour);
                ruin(half, z);
            }
            for (int sign : SIGNS) {
                grove(half, sign * GROVE_V);
            }
        }
        return plan;
    }

    // --- Helpers ----------------------------------------------------------------------------------

    /** True if (a, b) is in the disc of this radius around (0, 0). */
    static boolean within(int a, int b, int radius) {
        return a * a + b * b <= radius * radius + radius;
    }

    /** True if (a, b) is on the rim of the disc of this radius. */
    private static boolean rim(int a, int b, int radius) {
        return !within(a + 1, b, radius) || !within(a - 1, b, radius) || !within(a, b + 1, radius) || !within(a, b - 1, radius);
    }

    /** A number from 0 to 99, always the same for the same place and the same kind of island. */
    static int noise(int a, int b, int c, int salt) {
        int h = a * 73856093 ^ b * 19349663 ^ c * 83492791 ^ salt * 0x632BE5AB;
        h ^= h >>> 13;
        h *= 0x5BD1E995;
        h ^= h >>> 15;
        return Math.floorMod(h, 100);
    }

    /** The data of a ladder on the block next to it at (dx, dz) of the world. */
    static int ladderData(int dx, int dz) {
        if (dz != 0) {
            return dz > 0 ? 2 : 3;
        }
        return dx > 0 ? 4 : 5;
    }

    /** The data of stairs going up towards (dx, dz) of the world. */
    static int stairsData(int dx, int dz) {
        if (dx != 0) {
            return dx > 0 ? 0 : 1;
        }
        return dz > 0 ? 2 : 3;
    }

    /** The data of the foot of a bed whose head is towards (dx, dz) of the world. */
    static int bedData(int dx, int dz) {
        if (dx != 0) {
            return dx > 0 ? 3 : 1;
        }
        return dz > 0 ? 0 : 2;
    }

    /**
     * The data of a block of this material seen in the mirror x to -x: a bed, a ladder or stairs
     * towards the east then towards the west (and back), anything else the same.
     */
    static int mirrored(Material material, int data) {
        if (material == Material.BED_BLOCK) {
            int way = data & 3;
            return way == 1 || way == 3 ? (data & ~3) | (4 - way) : data;
        }
        if (material == Material.LADDER) {
            return data == 4 ? 5 : data == 5 ? 4 : data;
        }
        if (material.name().endsWith("_STAIRS")) {
            int way = data & 3;
            return way <= 1 ? (data & ~3) | (1 - way) : data;
        }
        return data;
    }

    /** How deep the rock hangs under an island at a column: deeper towards its middle (e: 0 there, 1 at its edge). */
    private static int hanging(double e, int most, int roll) {
        return 1 + (int) Math.round(most * Math.max(0, 1 - e)) + (roll < 35 ? 1 : 0);
    }

    /** The rock under the islands: stone, andesite, cobblestone, moss, a little coal. */
    private static void rock(CtfMaps.Plan plan, int x, int y, int z, int roll) {
        if (roll < 4) {
            plan.set(x, y, z, Material.COAL_ORE);
        } else if (roll < 22) {
            plan.set(x, y, z, Material.STONE, 5);
        } else if (roll < 34) {
            plan.set(x, y, z, Material.COBBLESTONE);
        } else if (roll < 42) {
            plan.set(x, y, z, Material.MOSSY_COBBLESTONE);
        } else {
            plan.set(x, y, z, Material.STONE);
        }
    }

    /** The half of a team: u turned into x of the world, v the same z. */
    private static final class Half {
        final CtfMaps.Plan plan;
        final int side;

        Half(CtfMaps.Plan plan, int side) {
            this.plan = plan;
            this.side = side;
        }

        void set(int u, int y, int v, Material material, int data) {
            plan.set(side * u, y, v, material, data);
        }

        void set(int u, int y, int v, Material material) {
            set(u, y, v, material, 0);
        }

        void fill(int u1, int y1, int v1, int u2, int y2, int v2, Material material, int data) {
            plan.fill(side * u1, y1, v1, side * u2, y2, v2, material, data);
        }

        CtfMaps.Piece at(int u, int y, int v) {
            return plan.at(side * u, y, v);
        }

        /** A ladder on the block at (u + du, v + dv). */
        void ladder(int u, int y, int v, int du, int dv) {
            set(u, y, v, Material.LADDER, ladderData(side * du, dv));
        }

        /** Stairs of this material going up towards (du, dv); upside down if asked. */
        void stairs(int u, int y, int v, Material material, int du, int dv, boolean upsideDown) {
            set(u, y, v, material, stairsData(side * du, dv) | (upsideDown ? 4 : 0));
        }

        /** A lamp post of spruce this many blocks high on the ground at (u, v), glowstone on its top. */
        void lamp(int u, int v, int ground, int height) {
            fill(u, ground + 1, v, u, ground + height, v, Material.SPRUCE_FENCE, 0);
            set(u, ground + height + 1, v, Material.GLOWSTONE);
        }

        /** An oak on the ground at (u, v): its trunk this high, its leaves (which never decay) around its top. */
        void tree(int u, int v, int ground, int height) {
            int top = ground + height;
            fill(u, ground + 1, v, u, top, v, Material.LOG, 0);
            for (int du = -2; du <= 2; du++) {
                for (int dv = -2; dv <= 2; dv++) {
                    if (Math.abs(du) == 2 && Math.abs(dv) == 2) {
                        continue;
                    }
                    leaf(u + du, top - 1, v + dv);
                    if (Math.abs(du) <= 1 && Math.abs(dv) <= 1) {
                        leaf(u + du, top, v + dv);
                    }
                    if (Math.abs(du) + Math.abs(dv) <= 1) {
                        leaf(u + du, top + 1, v + dv);
                    }
                }
            }
        }

        private void leaf(int u, int y, int v) {
            if (at(u, y, v) == null) {
                set(u, y, v, Material.LEAVES, 4);
            }
        }

        /** Its rock under a disc of an island, from the floor down. */
        void hang(int u0, int v0, int radius, int floor, int most, int salt) {
            for (int a = -radius; a <= radius; a++) {
                for (int b = -radius; b <= radius; b++) {
                    if (!within(a, b, radius)) {
                        continue;
                    }
                    double e = (a * a + b * b) / (double) (radius * radius + radius);
                    int bottom = floor - hanging(e, most, noise(u0 + a, 0, v0 + b, salt)) - 1;
                    for (int y = floor - 1; y >= bottom; y--) {
                        rock(plan, side * (u0 + a), y, v0 + b, noise(u0 + a, y, v0 + b, salt));
                    }
                }
            }
        }

        /** Its rock under a strip of ground from (u1, v1) to (u2, v2), deeper towards its middle. */
        void hangStrip(int u1, int v1, int u2, int v2, int most, int salt) {
            for (int u = u1; u <= u2; u++) {
                for (int v = v1; v <= v2; v++) {
                    if (at(u, FLOOR, v) == null) {
                        continue;
                    }
                    int edge = Math.min(Math.min(u - u1, u2 - u), Math.min(v - v1, v2 - v));
                    int depth = 1 + Math.min(most, edge) + (noise(u, 0, v, salt) < 35 ? 1 : 0);
                    for (int y = FLOOR - 1; y >= FLOOR - depth; y--) {
                        rock(plan, side * u, y, v, noise(u, y, v, salt));
                    }
                }
            }
        }
    }

    // --- The middles of the lanes -------------------------------------------------------------------

    /** The noise of a middle: the same at x and -x, the map being the same for both teams in a mirror. */
    private static int middleNoise(int x, int y, int z, int salt) {
        return noise(Math.abs(x), y, z, salt);
    }

    /** The rock under a middle, deep under its centre. */
    private static void middleRock(CtfMaps.Plan plan, int z0, int most, int salt) {
        for (int x = -MIDDLE_RADIUS; x <= MIDDLE_RADIUS; x++) {
            for (int b = -MIDDLE_RADIUS; b <= MIDDLE_RADIUS; b++) {
                if (!within(x, b, MIDDLE_RADIUS)) {
                    continue;
                }
                double e = (x * x + b * b) / (double) (MIDDLE_RADIUS * MIDDLE_RADIUS + MIDDLE_RADIUS);
                int bottom = FLOOR - hanging(e, most, middleNoise(x, 0, z0 + b, salt)) - 1;
                for (int y = FLOOR - 1; y >= bottom; y--) {
                    rock(plan, x, y, z0 + b, middleNoise(x, y, z0 + b, salt));
                }
            }
        }
    }

    /**
     * The Forum, the middle of the mid lane: a disc of quartz and stone bricks, the line of the lane
     * in polished andesite with a sea lantern in its middle, an emerald generator on each side of it
     * on its emerald block, four quartz pillars to hide behind (off the line of the lane), its rock
     * hanging deep under it.
     */
    private static void forum(CtfMaps.Plan plan) {
        for (int x = -MIDDLE_RADIUS; x <= MIDDLE_RADIUS; x++) {
            for (int z = -MIDDLE_RADIUS; z <= MIDDLE_RADIUS; z++) {
                if (!within(x, z, MIDDLE_RADIUS)) {
                    continue;
                }
                int roll = middleNoise(x, FLOOR, z, 2);
                boolean pad = Math.abs(x) <= 1 && Math.abs(Math.abs(z) - EMERALD_Z) <= 1;
                if (pad && x == 0 && Math.abs(z) == EMERALD_Z) {
                    plan.set(x, FLOOR, z, Material.EMERALD_BLOCK);
                } else if (pad) {
                    plan.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 1);
                } else if (x == 0 && z == 0) {
                    plan.set(x, FLOOR, z, Material.SEA_LANTERN);
                } else if (Math.abs(z) <= 1) {
                    plan.set(x, FLOOR, z, Material.STONE, 6);
                } else if (rim(x, z, MIDDLE_RADIUS)) {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, roll < 30 ? 1 : 0);
                } else if (within(x, z, 3)) {
                    plan.set(x, FLOOR, z, Material.QUARTZ_BLOCK);
                } else {
                    plan.set(x, FLOOR, z, roll < 20 ? Material.SMOOTH_BRICK : Material.QUARTZ_BLOCK, 0);
                }
            }
        }
        for (int sx : SIGNS) {
            for (int sz : SIGNS) {
                int x = sx * 4;
                int z = sz * 3;
                plan.fill(x, Y, z, x, Y + 1, z, Material.QUARTZ_BLOCK, 2);
                plan.set(x, Y + 2, z, Material.STEP, 7);
            }
        }
        middleRock(plan, 0, 7, 2);
    }

    /**
     * A Shrine, the middle of a side lane: a disc of stone bricks round a cross of quartz, the line of
     * the lane in polished andesite, a sea lantern in its middle; four broken pillars to hide behind,
     * off the line; its rock under it.
     */
    private static void shrine(CtfMaps.Plan plan, int z0) {
        for (int x = -MIDDLE_RADIUS; x <= MIDDLE_RADIUS; x++) {
            for (int b = -MIDDLE_RADIUS; b <= MIDDLE_RADIUS; b++) {
                if (!within(x, b, MIDDLE_RADIUS)) {
                    continue;
                }
                int z = z0 + b;
                int roll = middleNoise(x, FLOOR, z, 3);
                if (x == 0 && b == 0) {
                    plan.set(x, FLOOR, z, Material.SEA_LANTERN);
                } else if (Math.abs(b) <= 1) {
                    plan.set(x, FLOOR, z, Material.STONE, 6);
                } else if (x == 0) {
                    plan.set(x, FLOOR, z, Material.QUARTZ_BLOCK, 1);
                } else if (rim(x, b, MIDDLE_RADIUS)) {
                    plan.set(x, FLOOR, z, roll < 35 ? Material.MOSSY_COBBLESTONE : Material.SMOOTH_BRICK, 0);
                } else if (roll < 18) {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, 2);
                } else if (roll < 30) {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, 1);
                } else {
                    plan.set(x, FLOOR, z, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        // the broken pillars: the outer one (away from the mid lane) higher
        int out = z0 > 0 ? 1 : -1;
        for (int sx : SIGNS) {
            for (int sb : SIGNS) {
                int x = sx * 3;
                int z = z0 + sb * 3;
                int high = sb == out ? 3 : 2;
                plan.fill(x, Y, z, x, Y + high - 1, z, Material.SMOOTH_BRICK, high == 3 ? 0 : 2);
                plan.set(x, Y + high, z, Material.STEP, 5);
            }
        }
        middleRock(plan, z0, 6, 3);
    }

    // --- A team's half ------------------------------------------------------------------------------

    /** True if (u, v) is in the Keep. */
    static boolean inKeep(int u, int v) {
        int cut = Math.max(0, u - (KEEP_BACK - KEEP_CUT));
        return u >= KEEP_FRONT && u <= KEEP_BACK && Math.abs(v) <= KEEP_HALF - cut;
    }

    /**
     * The Keep: its floor of stone bricks and andesite, a way of polished andesite from its front to
     * the spawn, the team's wool under the spawn and its clay round it, an iron block under the
     * forge; the bed in front on its wool, open to the lanes; the towers at its back corners (a
     * ladder up the inner side of each, crenels on their top); the banner wall at the back, the
     * team's wool in it; four lamps; its rock under it.
     */
    private static void keep(Half half, int colour) {
        for (int u = KEEP_FRONT; u <= KEEP_BACK; u++) {
            for (int v = -KEEP_HALF; v <= KEEP_HALF; v++) {
                if (!inKeep(u, v)) {
                    continue;
                }
                int roll = noise(u, FLOOR, v, 5);
                boolean edge = !inKeep(u + 1, v) || !inKeep(u, v + 1) || !inKeep(u, v - 1);
                if (u == SPAWN_U && v == 0) {
                    half.set(u, FLOOR, v, Material.WOOL, colour);
                } else if (Math.abs(u - SPAWN_U) <= 1 && Math.abs(v) <= 1) {
                    half.set(u, FLOOR, v, Material.STAINED_CLAY, colour);
                } else if (u == FORGE_U && v == 0) {
                    half.set(u, FLOOR, v, Material.IRON_BLOCK);
                } else if (Math.abs(u - BED_U) <= 2 && Math.abs(v) <= 1) {
                    half.set(u, FLOOR, v, Material.WOOL, colour);
                } else if (edge) {
                    half.set(u, FLOOR, v, Material.SMOOTH_BRICK, 0);
                } else if (Math.abs(v) <= 1 || u <= KEEP_FRONT + 2) {
                    half.set(u, FLOOR, v, Material.STONE, 6);
                } else if (Math.abs(v) == 4 && u >= BED_U + 2 && u <= FORGE_U) {
                    half.set(u, FLOOR, v, Material.STAINED_CLAY, colour);
                } else if (roll < 15) {
                    half.set(u, FLOOR, v, Material.SMOOTH_BRICK, 1);
                } else if (roll < 28) {
                    half.set(u, FLOOR, v, Material.STONE, 5);
                } else {
                    half.set(u, FLOOR, v, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        // the bed, its head towards the middle
        int foot = bedData(-half.side, 0);
        half.set(BED_U, Y, 0, Material.BED_BLOCK, foot);
        half.set(BED_U - 1, Y, 0, Material.BED_BLOCK, foot | 8);
        // the corner towers, a ladder up their inner side, crenels on their outer rim
        for (int sign : SIGNS) {
            int v1 = sign * CORNER_V;
            int v2 = sign * (CORNER_V + 3);
            for (int u = CORNER_U; u <= CORNER_U + 3; u++) {
                for (int v = Math.min(v1, v2); v <= Math.max(v1, v2); v++) {
                    if (!inKeep(u, v)) {
                        continue;
                    }
                    boolean corner = (u == CORNER_U || u == CORNER_U + 3) && (v == v1 || v == v2);
                    for (int y = Y; y < CORNER_TOP; y++) {
                        half.set(u, y, v, corner ? Material.LOG : Material.SMOOTH_BRICK, corner ? 0 : (y == Y + 1 ? 3 : 0));
                    }
                    half.set(u, CORNER_TOP, v, Material.SMOOTH_BRICK, 0);
                    boolean outer = v == v2 || u == CORNER_U + 3 || !inKeep(u + 1, v) || !inKeep(u, v + sign);
                    if (outer && (u + v) % 2 == 0) {
                        half.set(u, CORNER_TOP + 1, v, Material.COBBLE_WALL, 0);
                    }
                }
            }
            half.set(CORNER_U + 1, CORNER_TOP + 1, sign * (CORNER_V + 1), Material.GLOWSTONE);
            for (int y = Y; y <= CORNER_TOP; y++) {
                half.ladder(CORNER_U + 1, y, sign * (CORNER_V - 1), 0, sign);
            }
        }
        // the banner wall at the back, the team's wool in it
        int wall = KEEP_BACK;
        int reach = KEEP_HALF - KEEP_CUT;
        for (int v = -reach; v <= reach; v++) {
            for (int y = Y; y <= Y + 5; y++) {
                boolean banner = Math.abs(v) <= 2 && y >= Y + 1 && y <= Y + 4 && !(y == Y + 1 && Math.abs(v) == 1);
                half.set(wall, y, v, banner ? Material.WOOL : Material.SMOOTH_BRICK, banner ? colour : 0);
            }
            if (Math.abs(v) % 2 == 0) {
                half.set(wall, Y + 6, v, Material.COBBLE_WALL, 0);
            }
        }
        half.set(wall, Y + 6, 0, Material.SEA_LANTERN);
        // the lamps
        for (int sign : SIGNS) {
            half.lamp(KEEP_FRONT + 1, sign * (KEEP_HALF - 1), FLOOR, 2);
            half.lamp(SHOP_U - 3, sign * (KEEP_HALF - 1), FLOOR, 2);
        }
        half.hangStrip(KEEP_FRONT, -KEEP_HALF, KEEP_BACK, KEEP_HALF, 6, 5);
    }

    /**
     * The Rampart, the long wall of the team from one side lane to the other: its walk of stone bricks
     * with a line of polished andesite, a parapet of walls on its front but at the Gates, two turrets
     * at each Gate (a sea lantern on each, the team's clay in them), a parapet on its back where the
     * Keep is not; its rock under it.
     */
    private static void rampart(Half half, int colour) {
        for (int u = RAMPART_FRONT; u <= RAMPART_BACK; u++) {
            for (int v = -RAMPART_HALF; v <= RAMPART_HALF; v++) {
                int roll = noise(u, FLOOR, v, 7);
                if (u == GATE_U) {
                    half.set(u, FLOOR, v, Material.STONE, 6);
                } else {
                    half.set(u, FLOOR, v, Material.SMOOTH_BRICK, roll < 14 ? 2 : roll < 26 ? 1 : 0);
                }
            }
        }
        for (int v = -RAMPART_HALF; v <= RAMPART_HALF; v++) {
            int gate = gateOffset(v);
            if (Math.abs(gate) > 4) {
                half.set(RAMPART_FRONT, Y, v, Material.COBBLE_WALL, 0);
            }
            if (Math.abs(v) > KEEP_HALF) {
                half.set(RAMPART_BACK, Y, v, Material.COBBLE_WALL, 0);
            }
        }
        for (int sign : SIGNS) {
            for (int u = RAMPART_FRONT + 1; u < RAMPART_BACK; u++) {
                half.set(u, Y, sign * RAMPART_HALF, Material.COBBLE_WALL, 0);
            }
        }
        for (int lane = 0; lane < LANES; lane++) {
            int z = laneZ(lane);
            for (int sign : SIGNS) {
                for (int u = RAMPART_FRONT; u <= RAMPART_FRONT + 1; u++) {
                    for (int dv = 3; dv <= 4; dv++) {
                        int v = z + sign * dv;
                        for (int y = Y; y <= Y + 2; y++) {
                            boolean band = y == Y + 1 && dv == 3;
                            half.set(u, y, v, band ? Material.STAINED_CLAY : Material.SMOOTH_BRICK, band ? colour : 0);
                        }
                        half.set(u, Y + 3, v, Material.STEP, 5);
                    }
                }
                half.set(RAMPART_FRONT, Y + 3, z + sign * 3, Material.SEA_LANTERN);
            }
        }
        half.hangStrip(RAMPART_FRONT, -RAMPART_HALF, RAMPART_BACK, RAMPART_HALF, 2, 7);
    }

    /** How far this z is from the line of the nearest lane. */
    static int gateOffset(int v) {
        return v - laneZ(laneAt(v));
    }

    /**
     * The causeway of a lane from its Tower to its Gate: three blocks wide, polished andesite down its
     * middle, a lamp on each side halfway on its own block; a beam of stone bricks under it.
     */
    private static void causeway(Half half, int z) {
        for (int u = CAUSEWAY_FROM; u < RAMPART_FRONT; u++) {
            for (int dv = -1; dv <= 1; dv++) {
                half.set(u, FLOOR, z + dv, dv == 0 ? Material.STONE : Material.SMOOTH_BRICK, dv == 0 ? 6 : 0);
            }
            half.set(u, FLOOR - 1, z, Material.SMOOTH_BRICK, 0);
            if (u % 2 == 0) {
                for (int sign : SIGNS) {
                    half.stairs(u, FLOOR - 1, z + sign, Material.SMOOTH_STAIRS, 0, -sign, true);
                }
            }
        }
        int middle = (CAUSEWAY_FROM + RAMPART_FRONT - 1) / 2;
        for (int sign : SIGNS) {
            half.set(middle, FLOOR, z + 2 * sign, Material.SMOOTH_BRICK, 3);
            half.lamp(middle, z + 2 * sign, FLOOR, 1);
        }
    }

    /** True if (u, v) is on the platform of the Tower of the lane at z. */
    static boolean onPlatform(int u, int v, int z) {
        int du = Math.abs(u - TOWER_U);
        int dv = Math.abs(v - z);
        return du <= PLATFORM && dv <= PLATFORM && du + dv < 2 * PLATFORM;
    }

    /**
     * The Tower of a lane: on its platform (the team's clay on its rim, polished andesite down the
     * line of the lane), two pillars of stone bricks either side of the line, three blocks apart, the
     * team's clay in them; over them the deck, five blocks by seven, crenels on its rim; on it the
     * crystal (a beacon in the team's glass, a sea lantern over it); a ladder up the back of a pillar;
     * its rock under the platform.
     */
    private static void tower(Half half, int z, int colour) {
        for (int u = TOWER_U - PLATFORM; u <= TOWER_U + PLATFORM; u++) {
            for (int v = z - PLATFORM; v <= z + PLATFORM; v++) {
                if (!onPlatform(u, v, z)) {
                    continue;
                }
                boolean edge = !onPlatform(u + 1, v, z) || !onPlatform(u - 1, v, z) || !onPlatform(u, v + 1, z)
                        || !onPlatform(u, v - 1, z);
                int roll = noise(u, FLOOR, v, 11);
                if (edge) {
                    half.set(u, FLOOR, v, Material.STAINED_CLAY, colour);
                } else if (Math.abs(v - z) <= 1) {
                    half.set(u, FLOOR, v, Material.STONE, 6);
                } else {
                    half.set(u, FLOOR, v, Material.SMOOTH_BRICK, roll < 20 ? 2 : 0);
                }
            }
        }
        // the pillars, three blocks thick along the lane, two across it
        for (int sign : SIGNS) {
            for (int u = TOWER_U - 1; u <= TOWER_U + 1; u++) {
                for (int dv = 2; dv <= 3; dv++) {
                    for (int y = Y; y < DECK; y++) {
                        boolean band = y == Y + 1 && u == TOWER_U;
                        half.set(u, y, z + sign * dv, band ? Material.STAINED_CLAY : Material.SMOOTH_BRICK,
                                band ? colour : (y == Y ? 3 : 0));
                    }
                }
            }
        }
        // the deck over the lane
        for (int u = TOWER_U - 2; u <= TOWER_U + 2; u++) {
            for (int v = z - 3; v <= z + 3; v++) {
                boolean edge = Math.abs(u - TOWER_U) == 2 || Math.abs(v - z) == 3;
                half.set(u, DECK, v, edge ? Material.SMOOTH_BRICK : Material.STONE, edge ? 0 : 6);
                boolean byLadder = Math.abs(u - LADDER_U) + Math.abs(v - (z - LADDER_V)) <= 1;
                if (edge && (u + v) % 2 == 0 && !byLadder) {
                    half.set(u, DECK + 1, v, Material.COBBLE_WALL, 0);
                }
            }
        }
        // the crystal
        half.set(TOWER_U, DECK + 1, z, Material.BEACON);
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            half.set(TOWER_U + d[0], DECK + 1, z + d[1], Material.STAINED_GLASS, colour);
        }
        half.set(TOWER_U, DECK + 2, z, Material.STAINED_GLASS, colour);
        half.set(TOWER_U, DECK + 3, z, Material.SEA_LANTERN);
        // the ladder up the back of a pillar, to the deck
        for (int y = Y; y <= DECK; y++) {
            half.ladder(LADDER_U, y, z - LADDER_V, -1, 0);
        }
        half.hangStrip(TOWER_U - PLATFORM, z - PLATFORM, TOWER_U + PLATFORM, z + PLATFORM, 4, 11);
    }

    /**
     * A Ruin under a lane, between its middle and the Tower: the top of an old column, three by three,
     * four blocks under the floor on each side of the line, its column hanging under it.
     */
    private static void ruin(Half half, int z) {
        for (int sign : SIGNS) {
            int v0 = z + sign * RUIN_V;
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    int roll = noise(RUIN_U + du, RUIN_Y, v0 + dv, 13);
                    half.set(RUIN_U + du, RUIN_Y, v0 + dv, roll < 40 ? Material.MOSSY_COBBLESTONE : Material.SMOOTH_BRICK,
                            roll < 40 ? 0 : 2);
                    int depth = 2 + (du == 0 && dv == 0 ? 3 : roll % 3);
                    for (int y = RUIN_Y - 1; y >= RUIN_Y - depth; y--) {
                        half.set(RUIN_U + du, y, v0 + dv, Material.SMOOTH_BRICK, noise(RUIN_U + du, y, v0 + dv, 13) < 30 ? 2 : 0);
                    }
                }
            }
        }
    }

    /**
     * A Grove of the team: a green island between two of its Towers, its diamond generator on a block
     * of diamond in its middle on a ring of andesite, an oak at its edge away from the lanes' middles,
     * its rock under it.
     */
    private static void grove(Half half, int v0) {
        for (int a = -GROVE_RADIUS; a <= GROVE_RADIUS; a++) {
            for (int b = -GROVE_RADIUS; b <= GROVE_RADIUS; b++) {
                if (!within(a, b, GROVE_RADIUS)) {
                    continue;
                }
                int u = GROVE_U + a;
                int v = v0 + b;
                int roll = noise(u, FLOOR, v, 17);
                if (a == 0 && b == 0) {
                    half.set(u, FLOOR, v, Material.DIAMOND_BLOCK);
                } else if (Math.abs(a) <= 1 && Math.abs(b) <= 1) {
                    half.set(u, FLOOR, v, Material.STONE, 6);
                } else if (rim(a, b, GROVE_RADIUS) && roll < 30) {
                    half.set(u, FLOOR, v, Material.MOSSY_COBBLESTONE);
                } else {
                    half.set(u, FLOOR, v, Material.GRASS);
                }
            }
        }
        half.tree(GROVE_U + 2, v0 + (v0 > 0 ? 2 : -2), FLOOR, 4);
        half.hang(GROVE_U, v0, GROVE_RADIUS, FLOOR, 5, 17);
    }

    /** Where the teams play and what the map gives them, in the map's config. */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
            BedwarsMap.Team team = map.team(color);
            team.spawn = new MapPoint(side * SPAWN_U + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            team.bed = new MapPoint(side * BED_U, Y, 0, 0f, 0f);
            team.generator = new MapPoint(side * FORGE_U + 0.5, Y, 0.5, 0f, 0f);
            team.shop = new MapPoint(side * SHOP_U + 0.5, Y, SHOP_V + 0.5, 0f, 0f);
            team.upgrades = new MapPoint(side * SHOP_U + 0.5, Y, -SHOP_V + 0.5, 0f, 0f);
        }
        map.emeralds().clear();
        for (int sign : SIGNS) {
            map.emeralds().add(new MapPoint(0.5, Y, sign * EMERALD_Z + 0.5, 0f, 0f));
        }
        map.diamonds().clear();
        for (TeamColor color : TEAMS) {
            int side = side(color);
            for (int sign : SIGNS) {
                map.diamonds().add(new MapPoint(side * GROVE_U + 0.5, Y, sign * GROVE_V + 0.5, 0f, 0f));
            }
        }
        map.setSpectators(new MapPoint(0.5, FLOOR + 30, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }

    // --- The places of the game ---------------------------------------------------------------------

    /** The middle of the arch of this team's Tower of this lane, at the height of the players: {x, y, z}. */
    static double[] tower(TeamColor color, int lane) {
        return new double[] {side(color) * TOWER_U + 0.5, Y, laneZ(lane) + 0.5};
    }

    /** The Gate of this team's lane, on the walk of the Rampart, where its RagoBots set out from: {x, y, z}. */
    static double[] gate(TeamColor color, int lane) {
        return new double[] {side(color) * GATE_U + 0.5, Y, laneZ(lane) + 0.5};
    }
}
