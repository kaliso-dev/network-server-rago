package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Living Bed, the Rago Haven (Abel, 15/12: « créé de nouvelle map optimizé puor le game
 * sens, le block placement [...] mais faut aussi qu'elle soit belle »): an original two-team map made
 * by the plugin the first time a mode plays it, for Living Bed alone (in {@link MapStore#ownModesOnly}).
 * The metrics are those of the known 3v3 and 4v4 maps (an island of 25 by 23 for each team, about
 * thirty blocks of void from it to the middle, its own diamond island fourteen blocks off its side,
 * the emeralds in the middle, a build limit twenty blocks over the floor), the layout its own.
 *
 * <p>Two Havens face to face over the void, red in the west and blue in the east: on each, the spawn on
 * its wool, the forge, the shop on its left and the upgrades on its right, two towers at its front
 * corners (a ladder up each, a view down the bridges) and at its back the Keep, a hall of stone with
 * doors at its front and back, a throne in it and a hatch to its roof: where a Captain may hide, to be
 * dug out. In the middle the Heart, a round island two blocks higher than the Havens, its quartz
 * monument in the centre, an emerald generator on each side of it between quartz posts, planters to
 * hide behind. Around it, for each team: on its left a Watchpost (a tower over the way to the enemy's
 * diamonds, the high ground, a ladder up inside) and a Lantern isle off the Heart (a roofed pavilion);
 * on its right its Grove, a green island with its diamond generator, and a Stepstone, a low rock with
 * a tree, on the way from the Grove to the other Lantern isle: so each side of the map is a chain of
 * islands from one team's Watchpost to the other's diamonds, the flank route. Under each island hangs
 * its rock. The design is a starting value, to confirm with Abel.
 */
final class LivingBedMap {

    static final String WORLD = "RagoHaven";
    /** The top of a Haven: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;

    // The Havens, along x. On a team's half, u = side * x is the distance from the middle and
    // v = side * z (left of the team, as it faces the middle, when positive): both halves are the
    // same, the one turned half a turn around the middle from the other.

    /** Each Haven, from u HAVEN_FRONT to HAVEN_BACK, v -HAVEN_HALF to HAVEN_HALF, its corners cut. */
    static final int HAVEN_FRONT = 44;
    static final int HAVEN_BACK = 68;
    static final int HAVEN_HALF = 11;
    private static final int HAVEN_CUT = 4;
    /** The spawn of the team, on its wool, on the line of its Haven (v 0). */
    static final int SPAWN_U = 53;
    /** The forge, behind the spawn on the same line. */
    static final int FORGE_U = 57;
    /** The shop on the left of the spawn (v SHOP_V), the upgrades on its right (v -SHOP_V). */
    static final int SHOP_U = 52;
    static final int SHOP_V = 6;
    /** The Keep at the back: walls from u KEEP_FRONT to KEEP_BACK, v -KEEP_HALF to KEEP_HALF. */
    static final int KEEP_FRONT = 60;
    static final int KEEP_BACK = 66;
    static final int KEEP_HALF = 5;
    /** Its roof (its walls under it, four blocks high), crenels on its edge. */
    static final int KEEP_ROOF = Y + 4;
    /** The throne in the Keep, facing its front door: the bed point of the team (no bed in Living Bed). */
    static final int THRONE_U = 64;
    /** The hatch to the roof, a ladder up the back wall. */
    static final int HATCH_U = KEEP_BACK - 1;
    static final int HATCH_V = -(KEEP_HALF - 1);
    /** A tower at each front corner, three blocks square: u TOWER_U to TOWER_U + 2, |v| TOWER_V to TOWER_V + 2. */
    static final int TOWER_U = 46;
    static final int TOWER_V = 7;
    static final int TOWER_TOP = Y + 4;

    /** The Heart in the middle, a disc of this radius, two blocks higher than the Havens. */
    static final int HEART_RADIUS = 14;
    static final int HEART_FLOOR = FLOOR + 2;
    static final int HEART_Y = HEART_FLOOR + 1;
    /** Its emerald generators, at (0, ±EMERALD_Z). */
    static final int EMERALD_Z = 8;

    /** The Lantern isle on the left of each team, off the side of the Heart (u 0). */
    static final int LANTERN_V = 24;
    static final int LANTERN_RADIUS = 4;
    static final int LANTERN_FLOOR = FLOOR + 1;

    /** The Watchpost on the left of each team, its tower one block towards the Haven from its middle. */
    static final int WATCH_U = 26;
    static final int WATCH_V = 19;
    static final int WATCH_RADIUS = 4;
    /** The cap of the tower (stand one block over it, among its crenels). */
    static final int WATCH_TOP = Y + 6;

    /** The Stepstone on the right of each team, two blocks under the Havens. */
    static final int STEP_U = 19;
    static final int STEP_V = -25;
    static final int STEP_RADIUS = 3;
    static final int STEP_FLOOR = FLOOR - 2;

    /** The Grove of each team, on its right, its diamond generator in its middle. */
    static final int GROVE_U = 38;
    static final int GROVE_V = -28;
    static final int GROVE_RADIUS = 6;

    /** No block higher than this. */
    static final int BUILD_LIMIT = FLOOR + 20;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 24;

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};
    private static final int[] SIGNS = {-1, 1};

    private LivingBedMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        heart(plan);
        for (TeamColor color : TEAMS) {
            Half half = new Half(plan, side(color));
            int colour = color.woolData();
            haven(half, colour);
            keep(half, colour);
            towers(half);
            lantern(half);
            watchpost(half);
            stepstone(half);
            grove(half);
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

    /** The data of stairs going up towards (dx, dz) of the world. */
    static int stairsData(int dx, int dz) {
        if (dx != 0) {
            return dx > 0 ? 0 : 1;
        }
        return dz > 0 ? 2 : 3;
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

        CtfMaps.Piece at(int u, int y, int v) {
            return plan.at(side * u, y, side * v);
        }

        /** A ladder on the block at (u + du, v + dv). */
        void ladder(int u, int y, int v, int du, int dv) {
            set(u, y, v, Material.LADDER, ladderData(side * du, side * dv));
        }

        /** Spruce stairs going up towards (du, dv). */
        void stairs(int u, int y, int v, int du, int dv) {
            set(u, y, v, Material.SPRUCE_WOOD_STAIRS, stairsData(side * du, side * dv));
        }

        /** The rock of an island at (u, y, v). */
        void rock(int u, int y, int v, int roll) {
            LivingBedMap.rock(plan, side * u, y, side * v, roll);
        }

        /** A lamp post of spruce this many blocks high, glowstone on its top. */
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
                        rock(u0 + a, y, v0 + b, noise(u0 + a, y, v0 + b, salt));
                    }
                }
            }
        }
    }

    /** The rock under the islands: stone, andesite, cobblestone, moss, coarse dirt, a little coal. */
    private static void rock(CtfMaps.Plan plan, int x, int y, int z, int roll) {
        if (roll < 4) {
            plan.set(x, y, z, Material.COAL_ORE);
        } else if (roll < 20) {
            plan.set(x, y, z, Material.STONE, 5);
        } else if (roll < 31) {
            plan.set(x, y, z, Material.COBBLESTONE);
        } else if (roll < 39) {
            plan.set(x, y, z, Material.MOSSY_COBBLESTONE);
        } else if (roll < 45) {
            plan.set(x, y, z, Material.DIRT, 1);
        } else {
            plan.set(x, y, z, Material.STONE);
        }
    }

    /** True if (a, b) is on the rim of the disc of this radius. */
    private static boolean rim(int a, int b, int radius) {
        return !within(a + 1, b, radius) || !within(a - 1, b, radius) || !within(a, b + 1, radius) || !within(a, b - 1, radius);
    }

    /** True if (u, v) is in the 3 by 3 square around (u0, v0). */
    private static boolean square(int u, int v, int u0, int v0) {
        return Math.abs(u - u0) <= 1 && Math.abs(v - v0) <= 1;
    }

    // --- The Heart ----------------------------------------------------------------------------------

    /** True if the column (x, z) is in the Heart. */
    static boolean inHeart(int x, int z) {
        return within(x, z, HEART_RADIUS);
    }

    /** The noise of the Heart: the same at (x, z) and at (-x, -z), the map being the same for both teams. */
    private static int heartNoise(int x, int y, int z) {
        return x < 0 || x == 0 && z < 0 ? noise(-x, y, -z, 1) : noise(x, y, z, 1);
    }

    /**
     * The Heart: its floor of stone bricks, paths of polished andesite to the Havens, quartz around
     * its monument (a pillar on a step of chiseled quartz, a sea lantern on its top), a ring of
     * polished andesite; an emerald generator on each side of the monument, on an emerald block,
     * between four posts of quartz (cover, something to build against); four planters of leaves to
     * hide behind; four lamps; its rock hanging deep under it.
     */
    private static void heart(CtfMaps.Plan plan) {
        for (int x = -HEART_RADIUS; x <= HEART_RADIUS; x++) {
            for (int z = -HEART_RADIUS; z <= HEART_RADIUS; z++) {
                if (!inHeart(x, z)) {
                    continue;
                }
                int roll = heartNoise(x, HEART_FLOOR, z);
                int ring = x * x + z * z;
                boolean pad = Math.abs(x) <= 1 && Math.abs(Math.abs(z) - EMERALD_Z) <= 1;
                if (pad && x == 0 && Math.abs(z) == EMERALD_Z) {
                    plan.set(x, HEART_FLOOR, z, Material.EMERALD_BLOCK);
                } else if (pad) {
                    plan.set(x, HEART_FLOOR, z, Material.STONE, 4);
                } else if (rim(x, z, HEART_RADIUS)) {
                    plan.set(x, HEART_FLOOR, z, Material.SMOOTH_BRICK, roll < 40 ? 1 : 0);
                } else if (within(x, z, 2)) {
                    plan.set(x, HEART_FLOOR, z, Material.QUARTZ_BLOCK);
                } else if (within(x, z, 4) && !within(x, z, 3)) {
                    plan.set(x, HEART_FLOOR, z, Material.STONE, 4);
                } else if (within(x, z, 6) || within(x, z, 11) && !within(x, z, 10) || Math.abs(z) <= 1) {
                    plan.set(x, HEART_FLOOR, z, Material.STONE, 6);
                } else if (roll < 15) {
                    plan.set(x, HEART_FLOOR, z, Material.SMOOTH_BRICK, 1);
                } else if (roll < 25) {
                    plan.set(x, HEART_FLOOR, z, Material.SMOOTH_BRICK, 2);
                } else if (roll < 32) {
                    plan.set(x, HEART_FLOOR, z, Material.STONE, 5);
                } else {
                    plan.set(x, HEART_FLOOR, z, Material.SMOOTH_BRICK);
                }
                double e = ring / (double) (HEART_RADIUS * HEART_RADIUS);
                int bottom = HEART_FLOOR - hanging(e, 14, heartNoise(x, 0, z)) - 1;
                for (int y = HEART_FLOOR - 1; y >= bottom; y--) {
                    rock(plan, x, y, z, heartNoise(x, y, z));
                }
            }
        }
        // the monument
        plan.fill(-1, HEART_Y, -1, 1, HEART_Y, 1, Material.QUARTZ_BLOCK, 1);
        plan.fill(0, HEART_Y + 1, 0, 0, HEART_Y + 3, 0, Material.QUARTZ_BLOCK, 2);
        plan.set(0, HEART_Y + 4, 0, Material.SEA_LANTERN);
        for (int sx : SIGNS) {
            for (int sz : SIGNS) {
                plan.set(sx, HEART_Y + 1, sz, Material.STEP, 7);
                // the posts around the emerald generators
                for (int dz : SIGNS) {
                    plan.fill(sx * 2, HEART_Y, sz * EMERALD_Z + dz * 2, sx * 2, HEART_Y + 1, sz * EMERALD_Z + dz * 2,
                            Material.QUARTZ_BLOCK, 2);
                    plan.set(sx * 2, HEART_Y + 2, sz * EMERALD_Z + dz * 2, Material.STEP, 7);
                }
                // a planter: a box of stone bricks, leaves on it
                for (int a = 6; a <= 8; a++) {
                    for (int b = 4; b <= 5; b++) {
                        plan.set(sx * a, HEART_Y, sz * b, Material.SMOOTH_BRICK, a == 7 ? 0 : 3);
                        plan.set(sx * a, HEART_Y + 1, sz * b, Material.LEAVES, 4);
                    }
                }
                // a lamp
                plan.fill(sx * 9, HEART_Y, sz * 9, sx * 9, HEART_Y + 1, sz * 9, Material.SPRUCE_FENCE, 0);
                plan.set(sx * 9, HEART_Y + 2, sz * 9, Material.GLOWSTONE);
            }
        }
    }

    // --- The Havens ---------------------------------------------------------------------------------

    /** True if (u, v) is in a Haven: its rectangle, its corners cut. */
    static boolean inHaven(int u, int v) {
        if (u < HAVEN_FRONT || u > HAVEN_BACK || Math.abs(v) > HAVEN_HALF) {
            return false;
        }
        return Math.min(u - HAVEN_FRONT, HAVEN_BACK - u) + HAVEN_HALF - Math.abs(v) >= HAVEN_CUT;
    }

    /** True if (u, v) is under the walls of the Keep or in it. */
    static boolean inKeep(int u, int v) {
        return u >= KEEP_FRONT && u <= KEEP_BACK && Math.abs(v) <= KEEP_HALF;
    }

    /**
     * The Haven of a team: its floor of stone bricks edged with the team's clay, the path of polished
     * andesite down its line, the spawn on its wool, the forge (a gold block under it), the stalls of
     * the shop and the upgrades, a garden of flowers on each side of the forge, hedges and lamps at its
     * front, a hedge behind the Keep (a gap in it on the line, to go out the back); its rock under it.
     */
    private static void haven(Half h, int colour) {
        for (int u = HAVEN_FRONT; u <= HAVEN_BACK; u++) {
            for (int v = -HAVEN_HALF; v <= HAVEN_HALF; v++) {
                if (!inHaven(u, v)) {
                    continue;
                }
                int roll = noise(u, FLOOR, v, 3);
                boolean edge = !inHaven(u + 1, v) || !inHaven(u - 1, v) || !inHaven(u, v + 1) || !inHaven(u, v - 1);
                if (edge) {
                    h.set(u, FLOOR, v, Material.STAINED_CLAY, colour);
                } else if (square(u, v, SPAWN_U, 0)) {
                    h.set(u, FLOOR, v, Material.WOOL, colour);
                } else if (u == FORGE_U && v == 0) {
                    h.set(u, FLOOR, v, Material.GOLD_BLOCK);
                } else if (square(u, v, FORGE_U, 0)) {
                    h.set(u, FLOOR, v, Material.STONE, 4);
                } else if (square(u, v, SHOP_U, SHOP_V) || square(u, v, SHOP_U, -SHOP_V)) {
                    h.set(u, FLOOR, v, Material.WOOD, 1);
                } else if (u > KEEP_FRONT && u < KEEP_BACK && Math.abs(v) < KEEP_HALF) {
                    h.set(u, FLOOR, v, Material.WOOD, 5);
                } else if (inKeep(u, v)) {
                    h.set(u, FLOOR, v, Material.SMOOTH_BRICK);
                } else if (Math.abs(v) <= 1) {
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
                double du = (u - (HAVEN_FRONT + HAVEN_BACK) / 2.0) / ((HAVEN_BACK - HAVEN_FRONT) / 2.0 + 1);
                double dv = v / (HAVEN_HALF + 1.0);
                int bottom = FLOOR - hanging(du * du + dv * dv, 12, noise(u, 0, v, 3)) - 1;
                for (int y = FLOOR - 1; y >= bottom; y--) {
                    h.rock(u, y, v, noise(u, y, v, 3));
                }
            }
        }
        for (int sign : SIGNS) {
            h.lamp(HAVEN_FRONT + 1, sign * 3, FLOOR, 2);
            h.lamp(FORGE_U + 1, sign * 3, FLOOR, 3);
            for (int v = 4; v <= 6; v++) {
                h.set(HAVEN_FRONT + 1, Y, sign * v, Material.LEAVES, 4);
            }
            for (int v = 2; v <= 3; v++) {
                h.set(HAVEN_BACK, Y, sign * v, Material.LEAVES, 4);
            }
        }
    }

    /** True if (u, v) is in a garden, on each side of the forge. */
    static boolean garden(int u, int v) {
        return u >= FORGE_U - 2 && u <= FORGE_U + 1 && Math.abs(v) >= 8 && Math.abs(v) <= 9;
    }

    /**
     * The Keep of a team: walls of stone bricks four blocks high, spruce at its corners, a door three
     * blocks wide at its front and at its back under a lintel of spruce, windows of iron bars on its
     * sides; its roof with glowstone in it and crenels on its edge, a hatch to it up a ladder on the
     * back wall; in it, the throne of spruce facing the front door, a carpet of the team's colour to
     * it.
     */
    private static void keep(Half h, int colour) {
        for (int u = KEEP_FRONT; u <= KEEP_BACK; u++) {
            for (int v = -KEEP_HALF; v <= KEEP_HALF; v++) {
                boolean wall = u == KEEP_FRONT || u == KEEP_BACK || Math.abs(v) == KEEP_HALF;
                boolean corner = (u == KEEP_FRONT || u == KEEP_BACK) && Math.abs(v) == KEEP_HALF;
                if (wall) {
                    for (int y = Y; y < KEEP_ROOF; y++) {
                        if (corner) {
                            h.set(u, y, v, Material.LOG, 1);
                        } else {
                            h.set(u, y, v, Material.SMOOTH_BRICK, noise(u, y, v, 9) < 20 ? 1 : 0);
                        }
                    }
                    if ((u + Math.abs(v)) % 2 == 1) {
                        h.set(u, KEEP_ROOF + 1, v, Material.SMOOTH_BRICK, corner ? 3 : 0);
                    }
                }
                boolean light = (u == KEEP_FRONT + 2 || u == KEEP_FRONT + 4) && Math.abs(v) == 2;
                h.set(u, KEEP_ROOF, v, light ? Material.GLOWSTONE : Material.SMOOTH_BRICK, 0);
            }
        }
        for (int u : new int[] {KEEP_FRONT, KEEP_BACK}) {
            h.clear(u, Y, -1, u, Y + 2, 1);
            h.fill(u, Y + 3, -2, u, Y + 3, 2, Material.LOG, 1 | 8);
        }
        for (int u : new int[] {KEEP_FRONT + 2, KEEP_FRONT + 4}) {
            for (int sign : SIGNS) {
                h.fill(u, Y + 1, sign * KEEP_HALF, u, Y + 2, sign * KEEP_HALF, Material.IRON_FENCE, 0);
            }
        }
        h.stairs(THRONE_U, Y, 0, 1, 0);
        for (int sign : SIGNS) {
            h.set(THRONE_U, Y, sign, Material.SPRUCE_FENCE);
        }
        for (int u = KEEP_FRONT + 1; u < THRONE_U; u++) {
            h.set(u, Y, 0, Material.CARPET, colour);
        }
        for (int y = Y; y <= KEEP_ROOF; y++) {
            h.ladder(HATCH_U, y, HATCH_V, 1, 0);
        }
    }

    /**
     * The towers at the front corners of a Haven: solid stone bricks, glowstone in their top,
     * crenels at their corners, a ladder up their inner side; the view down the bridges.
     */
    private static void towers(Half h) {
        for (int sign : SIGNS) {
            for (int a = 0; a <= 2; a++) {
                for (int b = 0; b <= 2; b++) {
                    int u = TOWER_U + a;
                    int v = sign * (TOWER_V + b);
                    for (int y = Y; y <= TOWER_TOP; y++) {
                        int roll = noise(u, y, v, 10);
                        h.set(u, y, v, Material.SMOOTH_BRICK, roll < 18 ? 1 : roll < 26 ? 2 : 0);
                    }
                    if (a != 1 && b != 1) {
                        h.set(u, TOWER_TOP + 1, v, Material.SMOOTH_BRICK, 3);
                    }
                }
            }
            h.set(TOWER_U + 1, TOWER_TOP, sign * (TOWER_V + 1), Material.GLOWSTONE);
            for (int y = Y; y <= TOWER_TOP; y++) {
                h.ladder(TOWER_U + 1, y, sign * (TOWER_V - 1), 0, sign);
            }
        }
    }

    // --- The islands around the Heart ---------------------------------------------------------------

    /**
     * The Lantern isle on the left of a team, off the side of the Heart: polished stone, chiseled
     * quartz in its middle, a pavilion of spruce over it (posts at its corners, a roof of slabs,
     * glowstone in its middle): cover from arrows, a place to wait near the middle.
     */
    private static void lantern(Half h) {
        for (int a = -LANTERN_RADIUS; a <= LANTERN_RADIUS; a++) {
            for (int b = -LANTERN_RADIUS; b <= LANTERN_RADIUS; b++) {
                if (!within(a, b, LANTERN_RADIUS)) {
                    continue;
                }
                int roll = noise(a, LANTERN_FLOOR, b, 5);
                int v = LANTERN_V + b;
                if (a == 0 && b == 0) {
                    h.set(a, LANTERN_FLOOR, v, Material.QUARTZ_BLOCK, 1);
                } else if (rim(a, b, LANTERN_RADIUS)) {
                    h.set(a, LANTERN_FLOOR, v, Material.SMOOTH_BRICK, roll < 35 ? 1 : 0);
                } else if (Math.abs(a) <= 1 && Math.abs(b) <= 1) {
                    h.set(a, LANTERN_FLOOR, v, Material.STONE, 4);
                } else {
                    h.set(a, LANTERN_FLOOR, v, Material.STONE, 6);
                }
            }
        }
        h.hang(0, LANTERN_V, LANTERN_RADIUS, LANTERN_FLOOR, 5, 5);
        for (int sa : SIGNS) {
            for (int sb : SIGNS) {
                h.fill(sa * 2, LANTERN_FLOOR + 1, LANTERN_V + sb * 2, sa * 2, LANTERN_FLOOR + 3, LANTERN_V + sb * 2,
                        Material.LOG, 1);
            }
        }
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                if (a == 0 && b == 0) {
                    h.set(a, LANTERN_FLOOR + 4, LANTERN_V + b, Material.GLOWSTONE);
                } else {
                    h.set(a, LANTERN_FLOOR + 4, LANTERN_V + b, Material.WOOD_STEP, 1);
                }
            }
        }
    }

    /**
     * The Watchpost on the left of a team: a disc of stone, a tower of stone bricks on it (spruce at
     * its corners), hollow, a door towards the Haven, a ladder up inside to its cap, two arrow slits;
     * crenels at the corners of its cap, one fallen. The highest place a player reaches without
     * building: it looks over the way to the enemy's diamonds.
     */
    private static void watchpost(Half h) {
        for (int a = -WATCH_RADIUS; a <= WATCH_RADIUS; a++) {
            for (int b = -WATCH_RADIUS; b <= WATCH_RADIUS; b++) {
                if (!within(a, b, WATCH_RADIUS)) {
                    continue;
                }
                int u = WATCH_U + a;
                int v = WATCH_V + b;
                int roll = noise(u, FLOOR, v, 6);
                if (rim(a, b, WATCH_RADIUS)) {
                    h.set(u, FLOOR, v, roll < 35 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                } else {
                    h.set(u, FLOOR, v, roll < 30 ? Material.SMOOTH_BRICK : Material.STONE, roll < 30 ? 0 : 6);
                }
            }
        }
        h.hang(WATCH_U, WATCH_V, WATCH_RADIUS, FLOOR, 6, 6);
        int tu = WATCH_U + 1;
        int tv = WATCH_V + 1;
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                boolean corner = a != 0 && b != 0;
                for (int y = Y; y < WATCH_TOP; y++) {
                    if (a == 0 && b == 0) {
                        continue;
                    }
                    h.set(tu + a, y, tv + b, corner ? Material.LOG : Material.SMOOTH_BRICK, corner ? 1 : 0);
                }
                h.set(tu + a, WATCH_TOP, tv + b, Material.SMOOTH_BRICK);
                if (corner && !(a == 1 && b == -1)) {
                    h.set(tu + a, WATCH_TOP + 1, tv + b, Material.SMOOTH_BRICK, 3);
                }
            }
        }
        h.clear(tu + 1, Y, tv, tu + 1, Y + 1, tv);
        h.clear(tu, Y + 3, tv + 1, tu, Y + 3, tv + 1);
        h.clear(tu, Y + 3, tv - 1, tu, Y + 3, tv - 1);
        for (int y = Y; y <= WATCH_TOP; y++) {
            h.ladder(tu, y, tv, -1, 0);
        }
    }

    /**
     * The Stepstone on the right of a team, two blocks lower than the Havens: grass edged with mossy
     * stone, an oak, a broken pillar, a fallen log: low ground to land or clutch on, between the Grove
     * of the team and the Lantern isle of the other.
     */
    private static void stepstone(Half h) {
        for (int a = -STEP_RADIUS; a <= STEP_RADIUS; a++) {
            for (int b = -STEP_RADIUS; b <= STEP_RADIUS; b++) {
                if (!within(a, b, STEP_RADIUS)) {
                    continue;
                }
                int u = STEP_U + a;
                int v = STEP_V + b;
                int roll = noise(u, STEP_FLOOR, v, 7);
                if (rim(a, b, STEP_RADIUS)) {
                    h.set(u, STEP_FLOOR, v, roll < 45 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                } else {
                    h.set(u, STEP_FLOOR, v, Material.GRASS);
                }
            }
        }
        h.hang(STEP_U, STEP_V, STEP_RADIUS, STEP_FLOOR, 4, 7);
        h.tree(STEP_U + 1, STEP_V - 1, STEP_FLOOR, 3);
        h.set(STEP_U - 1, STEP_FLOOR + 1, STEP_V + 1, Material.SMOOTH_BRICK, 1);
        h.set(STEP_U - 1, STEP_FLOOR + 2, STEP_V + 1, Material.SMOOTH_BRICK, 2);
        h.fill(STEP_U - 1, STEP_FLOOR + 1, STEP_V - 2, STEP_U, STEP_FLOOR + 1, STEP_V - 2, Material.LOG, 1 | 4);
    }

    /**
     * The Grove of a team, on its right: grass edged with mossy stone bricks, the diamond generator in
     * its middle on a diamond block in polished andesite, two oaks on its far side, flowers, a lamp.
     */
    private static void grove(Half h) {
        for (int a = -GROVE_RADIUS; a <= GROVE_RADIUS; a++) {
            for (int b = -GROVE_RADIUS; b <= GROVE_RADIUS; b++) {
                if (!within(a, b, GROVE_RADIUS)) {
                    continue;
                }
                int u = GROVE_U + a;
                int v = GROVE_V + b;
                int roll = noise(u, FLOOR, v, 8);
                if (a == 0 && b == 0) {
                    h.set(u, FLOOR, v, Material.DIAMOND_BLOCK);
                } else if (Math.abs(a) <= 1 && Math.abs(b) <= 1) {
                    h.set(u, FLOOR, v, Material.STONE, 6);
                } else if (rim(a, b, GROVE_RADIUS)) {
                    h.set(u, FLOOR, v, Material.SMOOTH_BRICK, roll < 50 ? 1 : 0);
                } else {
                    h.set(u, FLOOR, v, roll < 85 ? Material.GRASS : Material.DIRT, roll < 85 ? 0 : 1);
                }
            }
        }
        h.hang(GROVE_U, GROVE_V, GROVE_RADIUS, FLOOR, 7, 8);
        h.tree(GROVE_U - 3, GROVE_V - 2, FLOOR, 4);
        h.tree(GROVE_U + 2, GROVE_V - 3, FLOOR, 3);
        h.lamp(GROVE_U - 3, GROVE_V + 3, FLOOR, 2);
        for (int a = -GROVE_RADIUS; a <= GROVE_RADIUS; a++) {
            for (int b = -GROVE_RADIUS; b <= GROVE_RADIUS; b++) {
                int u = GROVE_U + a;
                int v = GROVE_V + b;
                CtfMaps.Piece ground = h.at(u, FLOOR, v);
                if (ground == null || ground.material != Material.GRASS || h.at(u, Y, v) != null) {
                    continue;
                }
                int bloom = noise(u, Y, v, 8);
                if (bloom < 8) {
                    h.set(u, Y, v, Material.RED_ROSE);
                } else if (bloom < 14) {
                    h.set(u, Y, v, Material.YELLOW_FLOWER);
                } else if (bloom < 22) {
                    h.set(u, Y, v, Material.LONG_GRASS, 1);
                }
            }
        }
    }

    // --- The points ---------------------------------------------------------------------------------

    /**
     * The points of the map: each spawn on its wool, facing the middle; the bed point on the throne of
     * the Keep (Living Bed has no bed: its Captains are its beds); the forge behind the spawn; the shop
     * on its stall on the left, the upgrades on the right; the emerald generators of the Heart, the
     * diamond one of each Grove.
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
            BedwarsMap.Team team = map.team(color);
            team.spawn = new MapPoint(side * SPAWN_U + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            team.bed = new MapPoint(side * THRONE_U, Y, 0, 0f, 0f);
            team.generator = new MapPoint(side * FORGE_U + 0.5, Y, 0.5, 0f, 0f);
            team.shop = new MapPoint(side * SHOP_U + 0.5, Y, side * SHOP_V + 0.5, 0f, 0f);
            team.upgrades = new MapPoint(side * SHOP_U + 0.5, Y, -side * SHOP_V + 0.5, 0f, 0f);
        }
        map.emeralds().clear();
        for (int sign : SIGNS) {
            map.emeralds().add(new MapPoint(0.5, HEART_Y, sign * EMERALD_Z + 0.5, 0f, 0f));
        }
        map.diamonds().clear();
        for (TeamColor color : TEAMS) {
            int side = side(color);
            map.diamonds().add(new MapPoint(side * GROVE_U + 0.5, Y, side * GROVE_V + 0.5, 0f, 0f));
        }
        map.setSpectators(new MapPoint(0.5, FLOOR + 28, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
