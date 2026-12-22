package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The map of Emerald Rush+, the Rago Quarry (Abel, 13/12: « Integre la nouvelle map Emerald Rush
 * aussi »; the one he had was the copy of another server's map, so this one is the plugin's own): an
 * original map made by the plugin the first time a mode plays it (as the Rago Railway), for this mode
 * alone. Two mining camps face to face over the void, red in the west and blue in the east; in the
 * middle the Quarry, a round island dug in terraces down to its emerald generator, a crane over it,
 * sludge on its second terrace. Each camp is a plateau of stone edged with its colour: the team's
 * emerald block on a platform of prismarine in front, with room around it for a defence; the spawn on
 * its wool behind, the shop on its left, a pile of ore on its right; at the back a cliff of rock, the
 * mouth of a mine in it. Abel's second look (13/12: « je verras plus l'ile des diamants pres de la
 * base du joueurs [...] essay de rajuter des structure pense au gameplay »): each team has its own
 * Geode, a small island with a slower generator in a ring of crystals, five blocks of void off the
 * right of its camp (the enemy may raid it); on the left of each camp a Gantry, an old conveyor on
 * trestles from a tower of the camp to a tower on the Quarry's rim, a ladder up each, broken in the
 * middle; on the way from the Quarry to each Geode an Outcrop, a rock with a stack on it; beside
 * each lane from a camp to the Quarry, a Boulder lower than the bridges. Under each island hangs its
 * rock, ores in it. The design is a starting value, to confirm with Abel.
 */
final class EmeraldRushMap {

    static final String WORLD = "RagoQuarry";
    /** The top of the islands: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;

    // The camps, along x. In a camp, u = side * x is the distance from the middle and v = side * z:
    // both camps are the same, the one turned half a turn around the middle from the other. What
    // stands by a camp (its Geode, Gantry, Outcrop and Boulder) is placed in the same way.

    /** Each camp, from u CAMP_FRONT (towards the middle) to CLIFF_BACK, v -CAMP_HALF to CAMP_HALF, its corners cut. */
    static final int CAMP_FRONT = 26;
    static final int CAMP_HALF = 9;
    /** The plateau, up to u PLATEAU_BACK; behind it the cliff, up to u CLIFF_BACK. */
    static final int PLATEAU_BACK = 39;
    static final int CLIFF_BACK = 43;
    /** How high the cliff stands over the floor, from its front to its back (lower at its ends, jagged on its top). */
    private static final int[] CLIFF = {4, 5, 6, 6};
    /** The emerald block of the team, on its line (v 0), on a platform of prismarine. */
    static final int BLOCK_U = 30;
    /** The spawn of the team, behind it, on its wool. */
    static final int SPAWN_U = 37;
    /** The shop, on the left of the spawn as one faces the middle. */
    static final int SHOP_U = 36;
    static final int SHOP_V = 6;
    /** The mouth of the mine in the middle of the cliff: three blocks wide, as high, as deep. */
    static final int MINE_HALF = 1;
    static final int MINE_HEIGHT = 3;

    /** The Quarry, a disc of this radius around the middle. */
    static final int QUARRY_RADIUS = 11;
    /** Its terraces: the radius of each, a block lower than the one around it. */
    static final int[] TERRACES = {7, 5, 2};
    /** The bottom of the pit, the generator of the middle on it. */
    static final int PIT = FLOOR - TERRACES.length;
    /** The sludge (soul sand) of the Quarry: patches on its second terrace, at its four corners (x, z, both signs). */
    static final int[][] SLUDGE = {{3, 3}, {4, 3}, {3, 4}};

    /** The Geode of a team, a disc of this radius on the right of its camp (v negative), its generator in its middle. */
    static final int GEODE_U = 31;
    static final int GEODE_V = -20;
    static final int GEODE_RADIUS = 5;
    /**
     * The crystals of a Geode, around its generator but on the side away from its camp: a (along u,
     * towards the back of the camp), b (away from the camp), height.
     */
    private static final int[][] CRYSTALS = {{0, 4, 5}, {2, 4, 3}, {-2, 4, 3}, {4, 2, 3}, {-4, 2, 3}, {4, -2, 1}, {-4, -2, 1}};

    /** The deck of a Gantry, two blocks wide (v GANTRY_V and the next), at this height: a fireball jump over the floor. */
    static final int GANTRY_Y = Y + 4;
    static final int GANTRY_V = 6;
    /** Its towers, two blocks square: one in the front left corner of the camp, one on the rim of the Quarry. */
    static final int CAMP_TOWER_U = 27;
    static final int QUARRY_TOWER_U = 8;
    /** The deck broken from u BREAK_FROM to BREAK_TO: too long to jump, to bridge or to cross with a fireball. */
    static final int BREAK_FROM = 15;
    static final int BREAK_TO = 19;
    /** The trestles under the deck, legs hanging into the void. */
    static final int[] TRESTLES = {12, 22};

    /** The Outcrop on the way from the Quarry to the Geode of a team: a disc of rock, a stack of rock on it. */
    static final int OUTCROP_U = 18;
    static final int OUTCROP_V = -14;
    static final int OUTCROP_RADIUS = 3;
    /** The stack, two blocks square, on the side of the Outcrop away from the lane, this high. */
    static final int STACK_U = OUTCROP_U;
    static final int STACK_V = OUTCROP_V - 2;
    static final int STACK_HEIGHT = 4;

    /** The Boulder beside the lane of a team, two blocks square, its top under the bridges. */
    static final int BOULDER_U = 18;
    static final int BOULDER_V = -5;
    static final int BOULDER_TOP = FLOOR - 3;

    /** No block higher than this many blocks over the floor. */
    static final int BUILD_ABOVE = 10;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;

    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};
    private static final int[] SIDES = {-1, 1};

    private EmeraldRushMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        quarry(plan);
        for (TeamColor color : TEAMS) {
            int side = side(color);
            camp(plan, side, color.woolData());
            geode(plan, side);
            gantry(plan, side);
            outcrop(plan, side);
            boulder(plan, side);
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

    /** The rock of an island: stone, andesite and cobblestone, emerald and coal ore in it. */
    private static void rock(CtfMaps.Plan plan, int x, int y, int z, int roll) {
        if (roll < 3) {
            plan.set(x, y, z, Material.EMERALD_ORE);
        } else if (roll < 9) {
            plan.set(x, y, z, Material.COAL_ORE);
        } else if (roll < 29) {
            plan.set(x, y, z, Material.STONE, 5);
        } else if (roll < 42) {
            plan.set(x, y, z, Material.COBBLESTONE);
        } else {
            plan.set(x, y, z, Material.STONE);
        }
    }

    /** How deep the rock hangs under an island at a column: deeper towards its middle (e: 0 there, 1 at its edge). */
    private static int hanging(double e, int most, int roll) {
        return 2 + (int) Math.round(most * Math.max(0, 1 - e)) + (roll < 35 ? 1 : 0);
    }

    /** The data of a ladder on the block next to it, towards u (1) or away from it (-1), on this side. */
    static int ladder(int side, int towards) {
        // 4: facing west, on the block in the east of it; 5: facing east, on the block in the west of it
        return side * towards > 0 ? 4 : 5;
    }

    // --- The Quarry ---------------------------------------------------------------------------------

    /** True if the column (x, z) is in the Quarry. */
    static boolean inQuarry(int x, int z) {
        return within(x, z, QUARRY_RADIUS);
    }

    /** How many terraces down the Quarry is at (x, z): 0 on its rim, as many as it has at the bottom of the pit. */
    static int terrace(int x, int z) {
        int down = 0;
        for (int radius : TERRACES) {
            if (within(x, z, radius)) {
                down++;
            }
        }
        return down;
    }

    /** The noise of the Quarry: the same at (x, z) and at (-x, -z), the map being the same for both teams. */
    private static int quarryNoise(int x, int y, int z) {
        return x < 0 || x == 0 && z < 0 ? noise(-x, y, -z, 1) : noise(x, y, z, 1);
    }

    /**
     * The Quarry: its rim of stone, its terraces of andesite and polished andesite, a vein of emerald
     * ore here and there on the step of each, the bottom of the pit of prismarine, emerald ore around
     * a sea lantern under the generator; its rock under it; a crane on its rim; patches of sludge on
     * its second terrace, at its corners, off the ways to the camps: who walks in them is slowed, to
     * be pushed in or kept out of.
     */
    private static void quarry(CtfMaps.Plan plan) {
        for (int x = -QUARRY_RADIUS; x <= QUARRY_RADIUS; x++) {
            for (int z = -QUARRY_RADIUS; z <= QUARRY_RADIUS; z++) {
                if (!inQuarry(x, z)) {
                    continue;
                }
                int down = terrace(x, z);
                int top = FLOOR - down;
                int roll = quarryNoise(x, top, z);
                boolean edge = !inQuarry(x + 1, z) || !inQuarry(x - 1, z) || !inQuarry(x, z + 1) || !inQuarry(x, z - 1);
                boolean step = terrace(x + 1, z) > down || terrace(x - 1, z) > down || terrace(x, z + 1) > down
                        || terrace(x, z - 1) > down;
                if (down == TERRACES.length) {
                    if (x == 0 && z == 0) {
                        plan.set(x, top, z, Material.SEA_LANTERN);
                    } else if (Math.abs(x) + Math.abs(z) == 1) {
                        plan.set(x, top, z, Material.EMERALD_ORE);
                    } else {
                        plan.set(x, top, z, Material.PRISMARINE, 1);
                    }
                } else if (edge) {
                    plan.set(x, top, z, roll < 30 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                } else if (step && roll < 22) {
                    plan.set(x, top, z, Material.EMERALD_ORE);
                } else if (down == 0) {
                    plan.set(x, top, z, Material.STONE, roll < 20 ? 5 : 0);
                } else {
                    plan.set(x, top, z, Material.STONE, down == 1 ? 5 : 6);
                }
                double e = (x * x + z * z) / (double) (QUARRY_RADIUS * QUARRY_RADIUS);
                int bottom = FLOOR - hanging(e, 11, quarryNoise(x, 0, z)) - 1;
                for (int y = top - 1; y >= bottom; y--) {
                    rock(plan, x, y, z, quarryNoise(x, y, z));
                }
            }
        }
        for (int sx : SIDES) {
            for (int sz : SIDES) {
                for (int[] patch : SLUDGE) {
                    plan.set(sx * patch[0], FLOOR - 2, sz * patch[1], Material.SOUL_SAND);
                }
            }
        }
        for (int side : SIDES) {
            crane(plan, side);
        }
    }

    /**
     * The crane of the Quarry on its rim, on this side: a mast of dark oak, a jib of fences over the
     * pit, a rope and a bucket hanging from its end, a counterweight of cobblestone behind the mast.
     */
    private static void crane(CtfMaps.Plan plan, int side) {
        int mast = 8;
        int line = -8;
        int top = Y + 6;
        plan.fill(side * mast, Y, side * line, side * mast, top, side * line, Material.LOG_2, 1);
        for (int a = 3; a <= mast + 1; a++) {
            if (a != mast) {
                plan.set(side * a, top, side * line, Material.DARK_OAK_FENCE);
            }
        }
        plan.fill(side * (mast + 2), top - 1, side * line, side * (mast + 2), top, side * line, Material.COBBLESTONE, 0);
        plan.fill(side * 3, top - 2, side * line, side * 3, top - 1, side * line, Material.DARK_OAK_FENCE, 0);
        plan.set(side * 3, top - 3, side * line, Material.CAULDRON);
    }

    /** A lamp post of dark oak this many blocks high, glowstone on its top. */
    private static void lamp(CtfMaps.Plan plan, int x, int z, int height) {
        plan.fill(x, Y, z, x, Y + height - 1, z, Material.DARK_OAK_FENCE, 0);
        plan.set(x, Y + height, z, Material.GLOWSTONE);
    }

    // --- The Geodes ---------------------------------------------------------------------------------

    /** True if (a, b) is in a Geode, from its middle. */
    static boolean inGeode(int a, int b) {
        return within(a, b, GEODE_RADIUS);
    }

    /**
     * The Geode of the team of this side, on the right of its camp, five blocks of void from it (a
     * along u from its middle, b away from the camp): a rim of cobblestone, a ring of polished diorite,
     * the inside of prismarine, a sea lantern under the generator; crystals of dark prismarine and
     * green glass around it on the side away from the camp, cover and something to build against;
     * its rock under it, a crystal hanging at its bottom.
     */
    private static void geode(CtfMaps.Plan plan, int side) {
        for (int a = -GEODE_RADIUS; a <= GEODE_RADIUS; a++) {
            for (int b = -GEODE_RADIUS; b <= GEODE_RADIUS; b++) {
                if (!inGeode(a, b)) {
                    continue;
                }
                int x = side * (GEODE_U + a);
                int z = side * (GEODE_V - b);
                int ring = a * a + b * b;
                int roll = noise(a, FLOOR, b, 2);
                boolean edge = !inGeode(a + 1, b) || !inGeode(a - 1, b) || !inGeode(a, b + 1) || !inGeode(a, b - 1);
                if (a == 0 && b == 0) {
                    plan.set(x, FLOOR, z, Material.SEA_LANTERN);
                } else if (edge) {
                    plan.set(x, FLOOR, z, roll < 30 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                } else if (ring >= 10) {
                    plan.set(x, FLOOR, z, Material.STONE, 4);
                } else {
                    plan.set(x, FLOOR, z, Material.PRISMARINE);
                }
                int bottom = FLOOR - hanging(ring / 30.0, 6, noise(a, 0, b, 2)) - 1;
                for (int y = FLOOR - 1; y >= bottom; y--) {
                    rock(plan, x, y, z, noise(a, y, b, 2));
                }
                if (a == 0 && b == 0) {
                    plan.set(x, bottom - 1, z, Material.STAINED_GLASS, 13);
                    plan.set(x, bottom - 2, z, Material.STAINED_GLASS, 5);
                }
            }
        }
        for (int[] crystal : CRYSTALS) {
            int x = side * (GEODE_U + crystal[0]);
            int z = side * (GEODE_V - crystal[1]);
            int height = crystal[2];
            plan.set(x, Y, z, Material.PRISMARINE, 2);
            for (int y = Y + 1; y < Y + height; y++) {
                plan.set(x, y, z, Material.STAINED_GLASS, y == Y + height - 1 ? 5 : 13);
            }
        }
    }

    // --- The Gantries -------------------------------------------------------------------------------

    /**
     * The Gantry of this side, on the left of the lane of its camp: a deck of dark oak, two blocks
     * wide, from the top of a tower in the front left corner of the camp to the top of a tower on the
     * rim of the Quarry, a fireball jump over the floor; a ladder up each tower; the deck broken over
     * the middle of the void, its broken ends hanging; trestles under it, their legs hanging into the
     * void, to build against or clutch on. The way over the void, a loop with the bridges under it.
     */
    private static void gantry(CtfMaps.Plan plan, int side) {
        for (int u = QUARRY_TOWER_U; u <= CAMP_TOWER_U + 1; u++) {
            if (u >= BREAK_FROM && u <= BREAK_TO) {
                continue;
            }
            for (int v = GANTRY_V; v <= GANTRY_V + 1; v++) {
                plan.set(side * u, GANTRY_Y, side * v, Material.WOOD, 5);
            }
        }
        // the towers, a lamp in the corner of each facing the void
        for (int tower : new int[] {QUARRY_TOWER_U, CAMP_TOWER_U}) {
            plan.fill(side * tower, Y, side * GANTRY_V, side * (tower + 1), GANTRY_Y - 1, side * (GANTRY_V + 1),
                    Material.LOG_2, 1);
        }
        plan.set(side * (QUARRY_TOWER_U + 1), Y + 2, side * (GANTRY_V + 1), Material.GLOWSTONE);
        plan.set(side * CAMP_TOWER_U, Y + 2, side * (GANTRY_V + 1), Material.GLOWSTONE);
        // the ladders: up the back of the tower of the camp, up the inside of that of the Quarry
        for (int y = Y; y <= GANTRY_Y; y++) {
            plan.set(side * (CAMP_TOWER_U + 2), y, side * GANTRY_V, Material.LADDER, ladder(side, -1));
            plan.set(side * (QUARRY_TOWER_U - 1), y, side * GANTRY_V, Material.LADDER, ladder(side, 1));
        }
        // the trestles: two legs each, fences under the deck on both sides
        for (int u : TRESTLES) {
            for (int v = GANTRY_V; v <= GANTRY_V + 1; v++) {
                plan.fill(side * u, FLOOR - 5, side * v, side * u, GANTRY_Y - 1, side * v, Material.LOG_2, 1);
                plan.set(side * (u - 1), GANTRY_Y - 1, side * v, Material.DARK_OAK_FENCE);
                plan.set(side * (u + 1), GANTRY_Y - 1, side * v, Material.DARK_OAK_FENCE);
            }
        }
        // the broken ends hang
        plan.fill(side * (BREAK_FROM - 1), GANTRY_Y - 2, side * (GANTRY_V + 1), side * (BREAK_FROM - 1), GANTRY_Y - 1,
                side * (GANTRY_V + 1), Material.DARK_OAK_FENCE, 0);
        plan.fill(side * (BREAK_TO + 1), GANTRY_Y - 2, side * GANTRY_V, side * (BREAK_TO + 1), GANTRY_Y - 1,
                side * GANTRY_V, Material.DARK_OAK_FENCE, 0);
    }

    // --- The Outcrops and the Boulders --------------------------------------------------------------

    /**
     * The Outcrop of this side, on the way from the Quarry to the Geode of its team: a disc of rock
     * edged with cobblestone, a stack of rock on its side away from the lane (cover, something to
     * build against, a fireball jump to its top); its rock under it.
     */
    private static void outcrop(CtfMaps.Plan plan, int side) {
        for (int a = -OUTCROP_RADIUS; a <= OUTCROP_RADIUS; a++) {
            for (int b = -OUTCROP_RADIUS; b <= OUTCROP_RADIUS; b++) {
                if (!within(a, b, OUTCROP_RADIUS)) {
                    continue;
                }
                int u = OUTCROP_U + a;
                int v = OUTCROP_V + b;
                int roll = noise(u, FLOOR, v, 5);
                boolean edge = !within(a + 1, b, OUTCROP_RADIUS) || !within(a - 1, b, OUTCROP_RADIUS)
                        || !within(a, b + 1, OUTCROP_RADIUS) || !within(a, b - 1, OUTCROP_RADIUS);
                if (edge) {
                    plan.set(side * u, FLOOR, side * v, roll < 30 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                } else {
                    plan.set(side * u, FLOOR, side * v, Material.STONE, roll < 30 ? 5 : 0);
                }
                double e = (a * a + b * b) / (double) (OUTCROP_RADIUS * OUTCROP_RADIUS + OUTCROP_RADIUS);
                int bottom = FLOOR - hanging(e, 5, noise(u, 0, v, 5)) - 1;
                for (int y = FLOOR - 1; y >= bottom; y--) {
                    rock(plan, side * u, y, side * v, noise(u, y, v, 5));
                }
            }
        }
        for (int u = STACK_U; u <= STACK_U + 1; u++) {
            for (int v = STACK_V; v <= STACK_V + 1; v++) {
                for (int y = Y; y < Y + STACK_HEIGHT; y++) {
                    rock(plan, side * u, y, side * v, noise(u, y, v, 6));
                }
            }
        }
    }

    /**
     * The Boulder beside the lane of this side, on its right, three blocks under the bridges: who is
     * knocked off may land on it rather than in the void, and is stuck there, to be boxed in.
     */
    private static void boulder(CtfMaps.Plan plan, int side) {
        for (int u = BOULDER_U; u <= BOULDER_U + 1; u++) {
            for (int v = BOULDER_V; v <= BOULDER_V + 1; v++) {
                plan.set(side * u, BOULDER_TOP, side * v, Material.MOSSY_COBBLESTONE);
                int bottom = BOULDER_TOP - 3 - noise(u, 0, v, 7) % 3;
                for (int y = BOULDER_TOP - 1; y >= bottom; y--) {
                    rock(plan, side * u, y, side * v, noise(u, y, v, 7));
                }
            }
        }
    }

    // --- The camps ----------------------------------------------------------------------------------

    /** True if (u, v) is in a camp: its rectangle, its corners cut. */
    static boolean inCamp(int u, int v) {
        if (u < CAMP_FRONT || u > CLIFF_BACK || Math.abs(v) > CAMP_HALF) {
            return false;
        }
        return Math.min(u - CAMP_FRONT, CLIFF_BACK - u) + CAMP_HALF - Math.abs(v) >= 2;
    }

    /** How high the cliff stands over the floor at (u, v) of a camp: 0 on the plateau. */
    static int cliffHeight(int u, int v) {
        if (u <= PLATEAU_BACK || !inCamp(u, v)) {
            return 0;
        }
        int height = CLIFF[u - PLATEAU_BACK - 1];
        int end = Math.abs(v) - (CAMP_HALF - 3);
        if (end > 0) {
            height -= end;
        }
        if (u > PLATEAU_BACK + 1 && noise(u, 1, v, 3) < 30) {
            height++;
        }
        return Math.max(1, height);
    }

    /** True if (u, v) is in the 3 by 3 square around (u0, v0). */
    private static boolean square(int u, int v, int u0, int v0) {
        return Math.abs(u - u0) <= 1 && Math.abs(v - v0) <= 1;
    }

    /**
     * The camp of this side: its plateau edged with the team's clay, the path of polished andesite
     * down its line, the platform of the emerald block, the spawn, the shop, a lamp post in its front
     * right corner (the tower of the Gantry in the left one), the pile of ore; the cliff at its back
     * with the mouth of the mine; its rock under it.
     */
    private static void camp(CtfMaps.Plan plan, int side, int colour) {
        for (int u = CAMP_FRONT; u <= CLIFF_BACK; u++) {
            for (int v = -CAMP_HALF; v <= CAMP_HALF; v++) {
                if (!inCamp(u, v)) {
                    continue;
                }
                int x = side * u;
                int z = side * v;
                int roll = noise(u, FLOOR, v, 3);
                boolean edge = !inCamp(u + 1, v) || !inCamp(u - 1, v) || !inCamp(u, v + 1) || !inCamp(u, v - 1);
                if (u > PLATEAU_BACK) {
                    rock(plan, x, FLOOR, z, roll);
                } else if (edge) {
                    plan.set(x, FLOOR, z, Material.STAINED_CLAY, colour);
                } else if (u == BLOCK_U && v == 0) {
                    plan.set(x, FLOOR, z, Material.PRISMARINE, 2);
                } else if (square(u, v, BLOCK_U, 0)) {
                    plan.set(x, FLOOR, z, Material.PRISMARINE, 1);
                } else if (square(u, v, SPAWN_U, 0)) {
                    plan.set(x, FLOOR, z, Material.WOOL, colour);
                } else if (square(u, v, SHOP_U, SHOP_V)) {
                    plan.set(x, FLOOR, z, Material.WOOD, 5);
                } else if (Math.abs(v) <= 1) {
                    plan.set(x, FLOOR, z, Material.STONE, 6);
                } else if (roll < 15) {
                    plan.set(x, FLOOR, z, Material.STONE, 5);
                } else if (roll < 24) {
                    plan.set(x, FLOOR, z, Material.COBBLESTONE);
                } else {
                    plan.set(x, FLOOR, z, Material.STONE);
                }
                double du = (u - (CAMP_FRONT + CLIFF_BACK) / 2.0) / ((CLIFF_BACK - CAMP_FRONT) / 2.0 + 1);
                double dv = v / (CAMP_HALF + 1.0);
                int bottom = FLOOR - hanging(du * du + dv * dv, 10, noise(u, 0, v, 3)) - 1;
                for (int y = FLOOR - 1; y >= bottom; y--) {
                    rock(plan, x, y, z, noise(u, y, v, 3));
                }
                int cliff = cliffHeight(u, v);
                for (int y = Y; y <= FLOOR + cliff; y++) {
                    rock(plan, x, y, z, noise(u, y, v, 4));
                }
            }
        }
        mine(plan, side);
        lamp(plan, side * (CAMP_FRONT + 2), side * -7, 2);
        lamp(plan, side * (SHOP_U + 1), side * (SHOP_V + 2), 3);
        // the pile of ore on the right of the spawn
        plan.set(side * (SPAWN_U - 1), Y, side * -6, Material.COAL_ORE);
        plan.set(side * SPAWN_U, Y, side * -6, Material.EMERALD_ORE);
        plan.set(side * (SPAWN_U - 1), Y, side * -7, Material.STONE, 5);
        plan.set(side * SPAWN_U, Y, side * -7, Material.COAL_ORE);
        plan.set(side * SPAWN_U, Y + 1, side * -7, Material.EMERALD_ORE);
    }

    /**
     * The mouth of the mine in the middle of the cliff of a camp: three blocks wide, high and deep,
     * framed with dark oak, rails on its floor, glowstone in its ceiling, emerald ore in its end.
     */
    private static void mine(CtfMaps.Plan plan, int side) {
        int front = PLATEAU_BACK + 1;
        for (int u = front; u < CLIFF_BACK; u++) {
            for (int v = -MINE_HALF; v <= MINE_HALF; v++) {
                plan.clear(side * u, Y, side * v, side * u, Y + MINE_HEIGHT - 1, side * v);
            }
            plan.set(side * u, Y, 0, Material.RAILS, 1);
        }
        for (int v : new int[] {-(MINE_HALF + 1), MINE_HALF + 1}) {
            plan.fill(side * front, Y, side * v, side * front, Y + MINE_HEIGHT - 1, side * v, Material.LOG_2, 1);
        }
        // the lintel, a log lying along z
        plan.fill(side * front, Y + MINE_HEIGHT, side * -(MINE_HALF + 1), side * front, Y + MINE_HEIGHT,
                side * (MINE_HALF + 1), Material.LOG_2, 1 | 8);
        plan.set(side * (CLIFF_BACK - 1), Y + MINE_HEIGHT, 0, Material.GLOWSTONE);
        plan.set(side * CLIFF_BACK, Y + 1, 0, Material.EMERALD_ORE);
        for (int v : new int[] {-1, 1}) {
            plan.set(side * CLIFF_BACK, Y, side * v, Material.EMERALD_ORE);
        }
    }

    // --- The points ---------------------------------------------------------------------------------

    /**
     * The points of the map: each spawn on its wool, facing the middle; the bed point where the
     * emerald block of the team stands (on its platform); the shop at its stall; the forge point on
     * the spawn (no forge in Emerald Rush+); the generator of the Quarry (map's emeralds, the fast one)
     * at the bottom of its pit, that of the Geode of each team (map's diamonds, the slower ones) in its
     * middle.
     */
    static void layout(BedwarsMap map) {
        for (TeamColor color : TEAMS) {
            int side = side(color);
            MapPoint spawn = new MapPoint(side * SPAWN_U + 0.5, Y, 0.5, side < 0 ? -90f : 90f, 0f);
            BedwarsMap.Team team = map.team(color);
            team.spawn = spawn;
            team.bed = new MapPoint(side * BLOCK_U, Y, 0, 0f, 0f);
            team.generator = spawn;
            team.shop = new MapPoint(side * SHOP_U + 0.5, Y, side * SHOP_V + 0.5, 0f, 0f);
            team.upgrades = null;
        }
        map.emeralds().clear();
        map.emeralds().add(new MapPoint(0.5, PIT + 1, 0.5, 0f, 0f));
        map.diamonds().clear();
        for (TeamColor color : TEAMS) {
            int side = side(color);
            map.diamonds().add(new MapPoint(side * GEODE_U + 0.5, Y, side * GEODE_V + 0.5, 0f, 0f));
        }
        map.setSpectators(new MapPoint(0.5, FLOOR + 25, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
