package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Protect Our Base, the Rago Bastion (Abel, 21/12: « comme Bed Wars, mais le but est de
 * protéger sa base »): an original two-team map made by the plugin the first time a mode plays it,
 * for Protect Our Base alone (in {@link MapStore#ownModesOnly}). Red in the west, blue in the east,
 * the map the same for both after a half turn round the middle.
 *
 * <p>Each team has its Bastion, a walled castle on its island: two-block thick ramparts three blocks
 * high (a walkway on their top, crenels on their outer edge, arrow slits of iron bars in the front),
 * a tower at each corner with a ladder up its inner side and the team's flag on its top, a gate in
 * the front, one in each side and one at the back, each two blocks high, for the team to wall up or
 * to hold. In its courtyard the spawn on the team's wool, the forge behind it, the item shop on its
 * left and the upgrades on its right, the Architect (the fortifications) further back, and at the back
 * the Sanctum: a round dais of quartz, the team's Core on it (a beacon on its three by three of iron,
 * its beam in the team's colour through the glass of the canopy over it, on four quartz pillars).
 *
 * <p>Off each Bastion's right, in its own territory, its Mine: an island with its diamond generator.
 * Between the two territories the no man's land, where the Veils stand during the fortification (a
 * curtain of glass at {@value #VEIL_U} blocks from the middle on each side, set up by the game, not
 * part of the plan): the Forum in the middle (a round island one block higher, an obelisk of quartz
 * and sea lanterns in its centre, an emerald generator on each side of it), and for each team a Ruin
 * on its left (a broken watchtower, the high ground over the way to the enemy's Mine). Under each
 * island hangs its rock. The design is a starting value, to confirm with Abel.
 */
final class BastionMap {

    static final String WORLD = "RagoBastion";
    /** The floor of a Bastion: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;

    // On a team's half, u = side * x is the distance from the middle and v = side * z (left of the
    // team, as it faces the middle, when positive): both halves are the same, one turned half a turn.

    /** Each Bastion's island, from u BASE_FRONT to BASE_BACK, v -BASE_HALF to BASE_HALF, its corners cut. */
    static final int BASE_FRONT = 45;
    static final int BASE_BACK = 77;
    static final int BASE_HALF = 18;
    private static final int BASE_CUT = 3;

    /** The ramparts, two blocks thick: the front one at u FRONT_WALL and the next, the back one at BACK_WALL and the next... */
    static final int FRONT_WALL = 48;
    static final int BACK_WALL = 72;
    /** ...the sides at |v| SIDE_WALL and the next. */
    static final int SIDE_WALL = 14;
    /** Their top, a walkway (crenels on its outer edge one block over it). */
    static final int WALL_TOP = Y + 2;
    /** The gates, three blocks wide (|v| or |u - SIDE_GATE_U| up to GATE_HALF), two blocks high. */
    static final int GATE_HALF = 1;
    static final int SIDE_GATE_U = 59;
    /** The arrow slits in the front rampart, at |v| SLIT_V, a block over the floor. */
    static final int SLIT_V = 8;
    /** The ladders up the front and back ramparts, at |v| WALL_LADDER_V. */
    static final int WALL_LADDER_V = 5;

    /** A tower at each corner, five blocks square: u TOWER_FRONT (or TOWER_BACK) and the four next, |v| TOWER_SIDE and the four next. */
    static final int TOWER_FRONT = 47;
    static final int TOWER_BACK = 70;
    static final int TOWER_SIDE = 12;
    static final int TOWER_SIZE = 5;
    /** The top of a tower (stand one block over it). */
    static final int TOWER_TOP = Y + 6;
    /** The ladder up each tower, in the courtyard at |v| TOWER_LADDER_V, against its inner side. */
    static final int TOWER_LADDER_V = 13;

    /** The spawn of the team, on its wool, on the line of its Bastion (v 0). */
    static final int SPAWN_U = 53;
    /** The forge, behind the spawn on the same line. */
    static final int FORGE_U = 57;
    /** The item shop on the left of the spawn (v SHOP_V), the upgrades on its right (v -SHOP_V). */
    static final int SHOP_U = 54;
    static final int SHOP_V = 6;
    /** The Architect, who sells the fortifications, on the left further back. */
    static final int ARCHITECT_U = 61;
    static final int ARCHITECT_V = 8;

    /** The Sanctum at the back of the courtyard: a disc of this radius around (CORE_U, 0). */
    static final int CORE_U = 66;
    static final int SANCTUM_RADIUS = 4;
    /** The Core, a beacon on the iron of its dais: the bed point of the team. */
    static final int CORE_Y = Y + 1;
    /** The canopy over the Core, the glass of the team's colour in its middle (the colour of the beam). */
    static final int CANOPY_Y = Y + 5;

    /** The Mine of each team, on its right, its diamond generator in its middle. */
    static final int MINE_U = 34;
    static final int MINE_V = -26;
    static final int MINE_RADIUS = 5;

    /** The Ruin of each team, on its left, in the no man's land: a broken watchtower. */
    static final int RUIN_U = 16;
    static final int RUIN_V = 24;
    static final int RUIN_RADIUS = 4;
    /** The top of the watchtower (stand one block over it). */
    static final int RUIN_TOP = Y + 5;

    /** The Forum in the middle, a disc of this radius, one block higher than the Bastions. */
    static final int FORUM_RADIUS = 13;
    static final int FORUM_FLOOR = FLOOR + 1;
    static final int FORUM_Y = FORUM_FLOOR + 1;
    /** Its emerald generators, at (0, ±EMERALD_Z). */
    static final int EMERALD_Z = 7;

    /** No block higher than this. */
    static final int BUILD_LIMIT = FLOOR + 22;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 24;

    /**
     * The Veils of the fortification, built by the game ({@link ProtectOurBaseGame}): a curtain of
     * glass panes at u VEIL_U on each side, v from -VEIL_HALF to VEIL_HALF, from VEIL_BOTTOM to
     * VEIL_TOP. Between them, nobody builds until the Assault.
     */
    static final int VEIL_U = 25;
    static final int VEIL_HALF = 36;
    static final int VEIL_BOTTOM = FLOOR - 12;
    static final int VEIL_TOP = BUILD_LIMIT + 3;

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};
    private static final int[] SIGNS = {-1, 1};

    private BastionMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        forum(plan);
        for (TeamColor color : TEAMS) {
            Half half = new Half(plan, side(color));
            int colour = color.woolData();
            bastion(half, colour);
            ramparts(half, colour);
            sanctum(half, colour);
            mine(half);
            ruin(half);
        }
        return plan;
    }

    /** True if (a, b) is in the disc of this radius around (0, 0). */
    static boolean within(int a, int b, int radius) {
        return a * a + b * b <= radius * radius + radius;
    }

    /** A number from 0 to 99, always the same for the same place and the same kind of island. */
    static int noise(int a, int b, int c, int salt) {
        int h = a * 73856093 ^ b * 19349663 ^ c * 83492791 ^ salt * 0x632BE5AB;
        h ^= h >>> 13;
        h *= 0x5BD1E995;
        h ^= h >>> 15;
        return Math.floorMod(h, 100);
    }

    /** How deep the rock hangs under an island at a column: deeper towards its middle (e: 0 there, 1 at its edge). */
    private static int hanging(double e, int most, int roll) {
        return 2 + (int) Math.round(most * Math.max(0, 1 - e)) + (roll < 35 ? 1 : 0);
    }

    /** The data of a ladder on the block next to it at (dx, dz) of the world. */
    static int ladderData(int dx, int dz) {
        if (dz != 0) {
            return dz > 0 ? 2 : 3;
        }
        return dx > 0 ? 4 : 5;
    }

    /** True if (a, b) is on the rim of the disc of this radius. */
    private static boolean rim(int a, int b, int radius) {
        return !within(a + 1, b, radius) || !within(a - 1, b, radius) || !within(a, b + 1, radius) || !within(a, b - 1, radius);
    }

    /** True if (u, v) is in the 3 by 3 square around (u0, v0). */
    private static boolean square(int u, int v, int u0, int v0) {
        return Math.abs(u - u0) <= 1 && Math.abs(v - v0) <= 1;
    }

    /** The half of a team: (u, v) turned into (x, z) of the world. */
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

        void set(int u, int y, int v, Material material) {
            set(u, y, v, material, 0);
        }

        void fill(int u1, int y1, int v1, int u2, int y2, int v2, Material material, int data) {
            plan.fill(side * u1, y1, side * v1, side * u2, y2, side * v2, material, data);
        }

        void clear(int u1, int y1, int v1, int u2, int y2, int v2) {
            plan.clear(side * u1, y1, side * v1, side * u2, y2, side * v2);
        }

        /** A ladder on the block at (u + du, v + dv). */
        void ladder(int u, int y, int v, int du, int dv) {
            set(u, y, v, Material.LADDER, ladderData(side * du, side * dv));
        }

        /** The rock of an island at (u, y, v). */
        void rock(int u, int y, int v, int roll) {
            BastionMap.rock(plan, side * u, y, side * v, roll);
        }

        /** A lamp post of spruce this many blocks high, glowstone on its top. */
        void lamp(int u, int v, int ground, int height) {
            fill(u, ground + 1, v, u, ground + height, v, Material.SPRUCE_FENCE, 0);
            set(u, ground + height + 1, v, Material.GLOWSTONE);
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
                        rock(u0 + a, y, v0 + b, noise(u0 + a, y, v0 + b, salt));
                    }
                }
            }
        }
    }

    /** The rock under the islands: stone, andesite, cobblestone, moss, coarse dirt, a little iron. */
    private static void rock(CtfMaps.Plan plan, int x, int y, int z, int roll) {
        if (roll < 3) {
            plan.set(x, y, z, Material.IRON_ORE);
        } else if (roll < 20) {
            plan.set(x, y, z, Material.STONE, 5);
        } else if (roll < 31) {
            plan.set(x, y, z, Material.COBBLESTONE);
        } else if (roll < 38) {
            plan.set(x, y, z, Material.MOSSY_COBBLESTONE);
        } else if (roll < 44) {
            plan.set(x, y, z, Material.DIRT, 1);
        } else {
            plan.set(x, y, z, Material.STONE);
        }
    }

    // --- The Forum ----------------------------------------------------------------------------------

    /** True if the column (x, z) is in the Forum. */
    static boolean inForum(int x, int z) {
        return within(x, z, FORUM_RADIUS);
    }

    /** The noise of the Forum: the same at (x, z) and at (-x, -z), the map being the same for both teams. */
    private static int forumNoise(int x, int y, int z) {
        return x < 0 || x == 0 && z < 0 ? noise(-x, y, -z, 1) : noise(x, y, z, 1);
    }

    /**
     * The Forum: its floor of stone bricks round a ring of dark prismarine and sea lanterns, paths of
     * polished andesite to the Bastions, quartz round its obelisk (a column of quartz on a step of
     * chiseled quartz, sea lanterns on it and on its top); an emerald generator on each side of the
     * obelisk on an emerald block between four posts of quartz; four planters of leaves to hide
     * behind; four lamps; its rock hanging deep under it.
     */
    private static void forum(CtfMaps.Plan plan) {
        for (int x = -FORUM_RADIUS; x <= FORUM_RADIUS; x++) {
            for (int z = -FORUM_RADIUS; z <= FORUM_RADIUS; z++) {
                if (!inForum(x, z)) {
                    continue;
                }
                int roll = forumNoise(x, FORUM_FLOOR, z);
                int ring = x * x + z * z;
                boolean pad = Math.abs(x) <= 1 && Math.abs(Math.abs(z) - EMERALD_Z) <= 1;
                if (pad && x == 0 && Math.abs(z) == EMERALD_Z) {
                    plan.set(x, FORUM_FLOOR, z, Material.EMERALD_BLOCK);
                } else if (pad) {
                    plan.set(x, FORUM_FLOOR, z, Material.QUARTZ_BLOCK, 1);
                } else if (rim(x, z, FORUM_RADIUS)) {
                    plan.set(x, FORUM_FLOOR, z, Material.PRISMARINE, 2);
                } else if (within(x, z, 2)) {
                    plan.set(x, FORUM_FLOOR, z, Material.QUARTZ_BLOCK);
                } else if (within(x, z, 10) && !within(x, z, 9)) {
                    // the ring: dark prismarine, a sea lantern on each path and each diagonal
                    boolean light = x == 0 || z == 0 || Math.abs(Math.abs(x) - Math.abs(z)) <= 0;
                    plan.set(x, FORUM_FLOOR, z, light ? Material.SEA_LANTERN : Material.PRISMARINE, light ? 0 : 2);
                } else if (Math.abs(z) <= 1 || within(x, z, 4)) {
                    plan.set(x, FORUM_FLOOR, z, Material.STONE, 6);
                } else if (roll < 15) {
                    plan.set(x, FORUM_FLOOR, z, Material.SMOOTH_BRICK, 1);
                } else if (roll < 25) {
                    plan.set(x, FORUM_FLOOR, z, Material.SMOOTH_BRICK, 2);
                } else if (roll < 33) {
                    plan.set(x, FORUM_FLOOR, z, Material.STONE, 5);
                } else {
                    plan.set(x, FORUM_FLOOR, z, Material.SMOOTH_BRICK);
                }
                double e = ring / (double) (FORUM_RADIUS * FORUM_RADIUS);
                int bottom = FORUM_FLOOR - hanging(e, 14, forumNoise(x, 0, z)) - 1;
                for (int y = FORUM_FLOOR - 1; y >= bottom; y--) {
                    rock(plan, x, y, z, forumNoise(x, y, z));
                }
            }
        }
        // the obelisk
        plan.fill(-1, FORUM_Y, -1, 1, FORUM_Y, 1, Material.QUARTZ_BLOCK, 1);
        plan.fill(0, FORUM_Y + 1, 0, 0, FORUM_Y + 5, 0, Material.QUARTZ_BLOCK, 2);
        plan.set(0, FORUM_Y + 3, 0, Material.SEA_LANTERN);
        plan.set(0, FORUM_Y + 6, 0, Material.SEA_LANTERN);
        plan.set(0, FORUM_Y + 7, 0, Material.QUARTZ_BLOCK, 1);
        for (int sx : SIGNS) {
            for (int sz : SIGNS) {
                plan.set(sx, FORUM_Y + 1, sz, Material.STEP, 7);
                // the posts round the emerald generators
                for (int dx : SIGNS) {
                    plan.fill(dx * 2, FORUM_Y, sz * EMERALD_Z + sx * 2, dx * 2, FORUM_Y + 1, sz * EMERALD_Z + sx * 2,
                            Material.QUARTZ_BLOCK, 2);
                    plan.set(dx * 2, FORUM_Y + 2, sz * EMERALD_Z + sx * 2, Material.STEP, 7);
                }
                // a planter: a box of stone bricks, leaves on it
                for (int a = 5; a <= 7; a++) {
                    for (int b = 4; b <= 5; b++) {
                        plan.set(sx * a, FORUM_Y, sz * b, Material.SMOOTH_BRICK, a == 6 ? 0 : 3);
                        plan.set(sx * a, FORUM_Y + 1, sz * b, Material.LEAVES, 4);
                    }
                }
                // a lamp
                plan.fill(sx * 8, FORUM_Y, sz * 8, sx * 8, FORUM_Y + 2, sz * 8, Material.SPRUCE_FENCE, 0);
                plan.set(sx * 8, FORUM_Y + 3, sz * 8, Material.GLOWSTONE);
            }
        }
    }

    // --- The Bastions -------------------------------------------------------------------------------

    /** True if (u, v) is on a Bastion's island: its rectangle, its corners cut. */
    static boolean inBastion(int u, int v) {
        if (u < BASE_FRONT || u > BASE_BACK || Math.abs(v) > BASE_HALF) {
            return false;
        }
        return Math.min(u - BASE_FRONT, BASE_BACK - u) + BASE_HALF - Math.abs(v) >= BASE_CUT;
    }

    /** True if (u, v) is in a corner tower. */
    static boolean inTower(int u, int v) {
        int a = Math.abs(v);
        boolean front = u >= TOWER_FRONT && u < TOWER_FRONT + TOWER_SIZE;
        boolean back = u >= TOWER_BACK && u < TOWER_BACK + TOWER_SIZE;
        return (front || back) && a >= TOWER_SIDE && a < TOWER_SIDE + TOWER_SIZE;
    }

    /** True if (u, v) is under a rampart (or a tower), the gates included. */
    static boolean inRampart(int u, int v) {
        int a = Math.abs(v);
        boolean frontOrBack = (u == FRONT_WALL || u == FRONT_WALL + 1 || u == BACK_WALL || u == BACK_WALL + 1)
                && a <= SIDE_WALL + 1;
        boolean sides = (a == SIDE_WALL || a == SIDE_WALL + 1) && u >= FRONT_WALL && u <= BACK_WALL + 1;
        return frontOrBack || sides || inTower(u, v);
    }

    /** True if (u, v) is in a gate: the front one, the back one, a side one. */
    static boolean inGate(int u, int v) {
        int a = Math.abs(v);
        if ((u == FRONT_WALL || u == FRONT_WALL + 1 || u == BACK_WALL || u == BACK_WALL + 1) && a <= GATE_HALF) {
            return true;
        }
        return (a == SIDE_WALL || a == SIDE_WALL + 1) && Math.abs(u - SIDE_GATE_U) <= GATE_HALF;
    }

    /** True if (u, v) is in the courtyard, inside the ramparts. */
    static boolean inCourtyard(int u, int v) {
        return u > FRONT_WALL + 1 && u < BACK_WALL && Math.abs(v) < SIDE_WALL && !inTower(u, v);
    }

    /** True if (u, v) is on the outer edge of a rampart (where its crenels are). */
    private static boolean outerEdge(int u, int v) {
        int a = Math.abs(v);
        return u == FRONT_WALL && a <= SIDE_WALL + 1 || u == BACK_WALL + 1 && a <= SIDE_WALL + 1
                || a == SIDE_WALL + 1 && u >= FRONT_WALL && u <= BACK_WALL + 1;
    }

    /**
     * The island of a Bastion: its floor of stone bricks edged with the team's clay, the paths of
     * polished andesite from the gates, the spawn on its wool, the forge on its gold block, the stalls
     * of the shop, the upgrades and the Architect, gardens of flowers in the back corners of the
     * courtyard, lamps; its rock under it.
     */
    private static void bastion(Half h, int colour) {
        for (int u = BASE_FRONT; u <= BASE_BACK; u++) {
            for (int v = -BASE_HALF; v <= BASE_HALF; v++) {
                if (!inBastion(u, v)) {
                    continue;
                }
                int roll = noise(u, FLOOR, v, 3);
                boolean edge = !inBastion(u + 1, v) || !inBastion(u - 1, v) || !inBastion(u, v + 1) || !inBastion(u, v - 1);
                if (edge) {
                    h.set(u, FLOOR, v, Material.STAINED_CLAY, colour);
                } else if (square(u, v, SPAWN_U, 0)) {
                    h.set(u, FLOOR, v, Material.WOOL, colour);
                } else if (u == FORGE_U && v == 0) {
                    h.set(u, FLOOR, v, Material.GOLD_BLOCK);
                } else if (square(u, v, FORGE_U, 0)) {
                    h.set(u, FLOOR, v, Material.STONE, 4);
                } else if (square(u, v, SHOP_U, SHOP_V) || square(u, v, SHOP_U, -SHOP_V)
                        || square(u, v, ARCHITECT_U, ARCHITECT_V)) {
                    h.set(u, FLOOR, v, Material.WOOD, 1);
                } else if (Math.abs(v) <= 1 || Math.abs(u - SIDE_GATE_U) <= 1 && inCourtyard(u, v)) {
                    h.set(u, FLOOR, v, Material.STONE, 6);
                } else if (garden(u, v)) {
                    h.set(u, FLOOR, v, Material.GRASS);
                    int bloom = noise(u, Y, v, 4);
                    if (bloom < 25) {
                        h.set(u, Y, v, Material.RED_ROSE);
                    } else if (bloom < 45) {
                        h.set(u, Y, v, Material.YELLOW_FLOWER);
                    } else if (bloom < 60) {
                        h.set(u, Y, v, Material.RED_ROSE, 3);
                    } else if (bloom < 75) {
                        h.set(u, Y, v, Material.LONG_GRASS, 1);
                    }
                } else if (roll < 15) {
                    h.set(u, FLOOR, v, Material.SMOOTH_BRICK, 1);
                } else if (roll < 25) {
                    h.set(u, FLOOR, v, Material.SMOOTH_BRICK, 2);
                } else if (roll < 33) {
                    h.set(u, FLOOR, v, Material.COBBLESTONE);
                } else {
                    h.set(u, FLOOR, v, Material.SMOOTH_BRICK);
                }
                double du = (u - (BASE_FRONT + BASE_BACK) / 2.0) / ((BASE_BACK - BASE_FRONT) / 2.0 + 1);
                double dv = v / (BASE_HALF + 1.0);
                int bottom = FLOOR - hanging(du * du + dv * dv, 13, noise(u, 0, v, 3)) - 1;
                for (int y = FLOOR - 1; y >= bottom; y--) {
                    h.rock(u, y, v, noise(u, y, v, 3));
                }
            }
        }
        for (int sign : SIGNS) {
            h.lamp(FORGE_U + 1, sign * 3, FLOOR, 3);
            h.lamp(FRONT_WALL + 2, sign * 3, FLOOR, 2);
            h.lamp(BASE_FRONT + 1, sign * 4, FLOOR, 1);
        }
    }

    /** True if (u, v) is in a garden, in the back corners of the courtyard. */
    static boolean garden(int u, int v) {
        return u >= 67 && u <= 70 && Math.abs(v) >= 8 && Math.abs(v) <= 11;
    }

    /**
     * The ramparts of a Bastion: stone bricks three blocks high and two thick, cracked or mossy here
     * and there, a walkway on their top with crenels on its outer edge; the gates two blocks high
     * under a lintel of spruce, the team's crest (its wool) over the front gate; arrow slits of iron
     * bars in the front, with a niche behind each; a ladder up the inner side of the front and back
     * ramparts on each side of the line; the four towers, solid, seven blocks high, crenels on their
     * outer sides, a ladder up their inner side, the team's flag (its wool on a spruce pole) on the
     * front ones.
     */
    private static void ramparts(Half h, int colour) {
        for (int u = TOWER_FRONT; u <= BACK_WALL + 2; u++) {
            for (int v = -(TOWER_SIDE + TOWER_SIZE); v <= TOWER_SIDE + TOWER_SIZE; v++) {
                if (!inRampart(u, v)) {
                    continue;
                }
                boolean tower = inTower(u, v);
                int top = tower ? TOWER_TOP : WALL_TOP;
                for (int y = Y; y <= top; y++) {
                    int roll = noise(u, y, v, 7);
                    h.set(u, y, v, Material.SMOOTH_BRICK, roll < 12 ? 2 : roll < 22 ? 1 : 0);
                }
                if (tower) {
                    // crenels on the outer sides of the towers only: their inner sides stay open to the ladders
                    int a = Math.abs(v);
                    boolean outer = a == TOWER_SIDE + TOWER_SIZE - 1 || u == TOWER_FRONT || u == TOWER_BACK + TOWER_SIZE - 1;
                    if (outer && (u + a) % 2 == 0) {
                        h.set(u, TOWER_TOP + 1, v, Material.SMOOTH_BRICK, 0);
                    }
                    if (u == TOWER_FRONT + 2 && a == TOWER_SIDE + 2 || u == TOWER_BACK + 2 && a == TOWER_SIDE + 2) {
                        // a glowstone in the middle of the top
                        h.set(u, TOWER_TOP, v, Material.GLOWSTONE);
                    }
                } else if (outerEdge(u, v) && (u + Math.abs(v)) % 2 == 0) {
                    h.set(u, WALL_TOP + 1, v, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        // the gates, two blocks high, a lintel of spruce over them
        for (int u = FRONT_WALL; u <= BACK_WALL + 1; u++) {
            for (int v = -(SIDE_WALL + 1); v <= SIDE_WALL + 1; v++) {
                if (inRampart(u, v) && inGate(u, v)) {
                    h.clear(u, Y, v, u, Y + 1, v);
                    // a spruce log lying across the gate: along z for the front and back ones, along x for the sides
                    h.set(u, WALL_TOP, v, Material.LOG, Math.abs(v) >= SIDE_WALL ? 1 | 4 : 1 | 8);
                    h.clear(u, WALL_TOP + 1, v, u, WALL_TOP + 1, v);
                }
            }
        }
        // the crest over the front gate
        h.set(FRONT_WALL, WALL_TOP + 1, 0, Material.WOOL, colour);
        h.set(FRONT_WALL, WALL_TOP + 1, 1, Material.SMOOTH_BRICK, 3);
        h.set(FRONT_WALL, WALL_TOP + 1, -1, Material.SMOOTH_BRICK, 3);
        for (int sign : SIGNS) {
            // the arrow slits: iron bars in the outer layer, a niche in the inner one
            h.set(FRONT_WALL, Y + 1, sign * SLIT_V, Material.IRON_FENCE);
            h.clear(FRONT_WALL + 1, Y, sign * SLIT_V, FRONT_WALL + 1, Y + 1, sign * SLIT_V);
            // the ladders up the front and back ramparts
            for (int y = Y; y <= WALL_TOP; y++) {
                h.ladder(FRONT_WALL + 2, y, sign * WALL_LADDER_V, -1, 0);
                h.ladder(BACK_WALL - 1, y, sign * WALL_LADDER_V, 1, 0);
                // the ladders up the towers, on their inner side
                h.ladder(TOWER_FRONT + TOWER_SIZE, y, sign * TOWER_LADDER_V, -1, 0);
                h.ladder(TOWER_BACK - 1, y, sign * TOWER_LADDER_V, 1, 0);
            }
            for (int y = WALL_TOP + 1; y <= TOWER_TOP; y++) {
                h.ladder(TOWER_FRONT + TOWER_SIZE, y, sign * TOWER_LADDER_V, -1, 0);
                h.ladder(TOWER_BACK - 1, y, sign * TOWER_LADDER_V, 1, 0);
            }
            // the flags on the front towers: a spruce pole on the outer corner, the team's wool on it
            int poleU = TOWER_FRONT;
            int poleV = sign * (TOWER_SIDE + TOWER_SIZE - 1);
            h.clear(poleU, TOWER_TOP + 1, poleV, poleU, TOWER_TOP + 1, poleV);
            h.fill(poleU, TOWER_TOP + 1, poleV, poleU, TOWER_TOP + 4, poleV, Material.SPRUCE_FENCE, 0);
            h.fill(poleU, TOWER_TOP + 3, poleV - sign, poleU, TOWER_TOP + 4, poleV - 2 * sign, Material.WOOL, colour);
        }
    }

    /**
     * The Sanctum of a Bastion: a disc of polished andesite edged with quartz, a dais of chiseled
     * quartz one block over it, the three by three of iron in its middle and the Core on it (a beacon:
     * its beam, through the glass of the canopy, in the team's colour); four pillars of quartz round
     * the dais holding the canopy (quartz slabs on its edge and across, the glass in the middle).
     */
    private static void sanctum(Half h, int colour) {
        for (int a = -SANCTUM_RADIUS; a <= SANCTUM_RADIUS; a++) {
            for (int b = -SANCTUM_RADIUS; b <= SANCTUM_RADIUS; b++) {
                if (!within(a, b, SANCTUM_RADIUS)) {
                    continue;
                }
                int u = CORE_U + a;
                h.set(u, FLOOR, b, rim(a, b, SANCTUM_RADIUS) ? Material.QUARTZ_BLOCK : Material.STONE,
                        rim(a, b, SANCTUM_RADIUS) ? 0 : 6);
                if (Math.abs(a) <= 1 && Math.abs(b) <= 1) {
                    h.set(u, Y, b, Material.IRON_BLOCK);
                } else if (within(a, b, 2)) {
                    h.set(u, Y, b, Material.QUARTZ_BLOCK, 1);
                }
            }
        }
        h.set(CORE_U, CORE_Y, 0, Material.BEACON);
        for (int sa : SIGNS) {
            for (int sb : SIGNS) {
                h.fill(CORE_U + sa * 3, Y, sb * 3, CORE_U + sa * 3, CANOPY_Y - 1, sb * 3, Material.QUARTZ_BLOCK, 2);
            }
        }
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                boolean edge = Math.abs(a) == 3 || Math.abs(b) == 3;
                boolean across = a == 0 || b == 0;
                if (a == 0 && b == 0) {
                    h.set(CORE_U, CANOPY_Y, 0, Material.STAINED_GLASS, colour);
                } else if (edge && Math.abs(a) == 3 && Math.abs(b) == 3) {
                    h.set(CORE_U + a, CANOPY_Y, b, Material.QUARTZ_BLOCK, 1);
                } else if (edge || across) {
                    h.set(CORE_U + a, CANOPY_Y, b, Material.STEP, 7);
                }
            }
        }
    }

    // --- The Mines and the Ruins --------------------------------------------------------------------

    /**
     * The Mine of a team: a grassy island, a quarry of stone in its middle with veins of diamond ore,
     * its diamond generator on a diamond block, a low wall of mossy cobblestone round it with four
     * ways in, two lamps; its rock under it.
     */
    private static void mine(Half h) {
        for (int a = -MINE_RADIUS; a <= MINE_RADIUS; a++) {
            for (int b = -MINE_RADIUS; b <= MINE_RADIUS; b++) {
                if (!within(a, b, MINE_RADIUS)) {
                    continue;
                }
                int u = MINE_U + a;
                int v = MINE_V + b;
                int roll = noise(u, FLOOR, v, 5);
                if (a == 0 && b == 0) {
                    h.set(u, FLOOR, v, Material.DIAMOND_BLOCK);
                } else if (within(a, b, 2)) {
                    h.set(u, FLOOR, v, roll < 20 ? Material.DIAMOND_ORE : Material.STONE, 0);
                } else {
                    h.set(u, FLOOR, v, roll < 15 ? Material.DIRT : Material.GRASS, roll < 15 ? 1 : 0);
                }
                // the low wall round the quarry, a way in on each side
                if (within(a, b, 3) && !within(a, b, 2) && a != 0 && b != 0) {
                    h.set(u, Y, v, Material.MOSSY_COBBLESTONE);
                }
            }
        }
        h.hang(MINE_U, MINE_V, MINE_RADIUS, FLOOR, 7, 5);
        h.lamp(MINE_U + 3, MINE_V + 3, FLOOR, 2);
        h.lamp(MINE_U - 3, MINE_V - 3, FLOOR, 2);
    }

    /**
     * The Ruin of a team: a rocky island in the no man's land with a broken watchtower, three blocks
     * square, of cracked and mossy stone bricks, a door towards the middle, a ladder up inside it to
     * its top open but for two crenels left on its corners.
     */
    private static void ruin(Half h) {
        for (int a = -RUIN_RADIUS; a <= RUIN_RADIUS; a++) {
            for (int b = -RUIN_RADIUS; b <= RUIN_RADIUS; b++) {
                if (!within(a, b, RUIN_RADIUS)) {
                    continue;
                }
                int u = RUIN_U + a;
                int v = RUIN_V + b;
                int roll = noise(u, FLOOR, v, 6);
                h.set(u, FLOOR, v, roll < 30 ? Material.COBBLESTONE : roll < 45 ? Material.MOSSY_COBBLESTONE
                        : roll < 60 ? Material.STONE : Material.GRASS, 0);
            }
        }
        h.hang(RUIN_U, RUIN_V, RUIN_RADIUS, FLOOR, 8, 6);
        // the tower, its walls round (RUIN_U, RUIN_V), one block thick
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) {
                    continue;
                }
                for (int y = Y; y <= RUIN_TOP; y++) {
                    int roll = noise(RUIN_U + a, y, RUIN_V + b, 8);
                    h.set(RUIN_U + a, y, RUIN_V + b, Material.SMOOTH_BRICK, roll < 40 ? 2 : roll < 70 ? 1 : 0);
                }
            }
        }
        // the door towards the middle (lower u), the ladder inside on the back wall, open to the top
        h.clear(RUIN_U - 1, Y, RUIN_V, RUIN_U - 1, Y + 1, RUIN_V);
        for (int y = Y; y <= RUIN_TOP; y++) {
            h.ladder(RUIN_U, y, RUIN_V, 1, 0);
        }
        // its top: a floor over the walls, the hatch over the ladder, crenels on two corners, one broken
        h.set(RUIN_U - 1, RUIN_TOP + 1, RUIN_V - 1, Material.SMOOTH_BRICK, 2);
        h.set(RUIN_U + 1, RUIN_TOP + 1, RUIN_V + 1, Material.SMOOTH_BRICK, 1);
        h.set(RUIN_U - 2, Y, RUIN_V + 2, Material.SMOOTH_BRICK, 2);
        h.set(RUIN_U + 2, Y, RUIN_V - 2, Material.STEP, 5);
    }

    /**
     * The places of a mode on the map: for each team its spawn (facing the middle), its Core (the bed
     * point), its forge, its shop and its upgrades; the emeralds of the Forum, the diamonds of the
     * Mines; the spectators over the middle; the build limit and the void.
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
            BedwarsMap.Team team = map.team(color);
            team.spawn = new MapPoint(side * SPAWN_U + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            team.bed = new MapPoint(side * CORE_U, CORE_Y, 0, 0f, 0f);
            team.generator = new MapPoint(side * FORGE_U + 0.5, Y, 0.5, 0f, 0f);
            team.shop = new MapPoint(side * SHOP_U + 0.5, Y, side * SHOP_V + 0.5, 0f, 0f);
            team.upgrades = new MapPoint(side * SHOP_U + 0.5, Y, -side * SHOP_V + 0.5, 0f, 0f);
        }
        map.emeralds().clear();
        for (int sign : SIGNS) {
            map.emeralds().add(new MapPoint(0.5, FORUM_Y, sign * EMERALD_Z + 0.5, 0f, 0f));
        }
        map.diamonds().clear();
        for (TeamColor color : TEAMS) {
            int side = side(color);
            map.diamonds().add(new MapPoint(side * MINE_U + 0.5, Y, side * MINE_V + 0.5, 0f, 0f));
        }
        map.setSpectators(new MapPoint(0.5, FLOOR + 30, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }

    /** Where the Architect of a team stands. */
    static MapPoint architect(TeamColor color) {
        int side = side(color);
        return new MapPoint(side * ARCHITECT_U + 0.5, Y, side * ARCHITECT_V + 0.5, 0f, 0f);
    }
}
