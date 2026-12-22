package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;

/**
 * The map of Breach (Abel, 16/12: « créé de nouvelle map optimizé puor le game sens, le block
 * placement, les possiblité de jouer et de faire des moove mais faut aussi qu'elle soit belle, et se
 * base sur les maps connue de hypixel et minemen »), an original map made by the plugin the first time
 * a mode plays it: Rago Kasbah, a desert fortress of sandstone over the void, built as a map of attack
 * and defense with two bomb sites. North the defenders' Keep, south the attackers' Gatehouse, west Site
 * A, east Site B, the Mid between them. The floor of the map is the same on both sides (x to -x, the
 * block of x 0 on the middle line), so the ways to each site are as long; what stands on it is not:
 * each site has its own shape.
 *
 * <ul>
 * <li>The Keep (the defenders' spawn, on blue wool) opens on two Ramparts, one to each site: the
 * defenders reach a site in about 30 blocks, the attackers in 75 to 85 (on Hypixel and Minemen a rush
 * across the middle is 40 to 60 blocks; here the defenders set up first, as in every game of bomb
 * sites).</li>
 * <li>The Gatehouse (the attackers' spawn, on red wool) opens on three ways: A Long and B Long, along
 * the south edge to A Main and B Main, then A Arch (an open bridge, the long sight line of the map) or
 * B Tunnel (covered, three blocks high, close quarters, windows to peek); and the Mid Lane, which stops
 * {@value #LANE_GAP} blocks short of the Mid: the quick way, if one bridges it under the eyes of the
 * Mid.</li>
 * <li>The Mid: a raised fountain in its middle (the high ground, two blocks up, an obelisk to hide
 * behind), low cover walls; A Short and B Short, two catwalks of two blocks over the void, to each
 * site's side (no wall: a hit there throws a player off).</li>
 * <li>Site A: the bed in an alcove of the A Hall, under its roof (open at the front, the sides of
 * what sticks out and its top), in a defense of Bed Fight (end stone round the bed, oak planks round
 * it); a colonnade on its void side; the Minaret in its corner, {@value #MINARET_ABOVE} blocks up by a
 * ladder, from where one sees the Arch and the Short.</li>
 * <li>Site B: the bed in the open, under a ring of beams on four pillars (it can be dropped on from
 * above), in end stone round wool; the B Terrace in its corner, five steps up.</li>
 * </ul>
 *
 * Elsewhere, void gaps to bridge: the Keep is {@value #KEEP_GAP} blocks from the Mid, the Mains far
 * from the Mid. Players build up to {@link #BUILD_LIMIT}. Near the beds, from their height up, no
 * block a game frees but the defense (sandstone, red sandstone and prismarine around them). Nothing
 * falls nor decays (no sand, gravel, leaves or torch). {@link #callout} names each part of the map, as
 * the players call them. The design is a choice of Claude, to set in game with Abel.
 */
final class BreachMap {

    static final String WORLD = "RagoKasbah";
    /** The top of the floor: players stand one block above. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** No block higher than this many blocks over the floor (as on RagoBlaze). */
    static final int BUILD_ABOVE = 16;
    static final int BUILD_LIMIT = FLOOR + BUILD_ABOVE;
    /** Under this height, the void kills. */
    static final int VOID_Y = FLOOR - 20;
    /** How deep the rock under a wide floor goes, the floor counted: over VOID_Y + 10. */
    static final int UNDER = 10;

    /** The defenders and the attackers: the map's teams, their beds Site A and Site B. */
    static final TeamColor DEFENDERS = TeamColor.BLUE;
    static final TeamColor ATTACKERS = TeamColor.RED;
    /** The names of the two sites: the bed of the defenders' team is A, the attackers' team's B. */
    static final String[] SITES = {"Site A", "Site B"};

    // The pieces of the west half, {x1, z1, x2, z2}: the east half is the same, x to -x.
    static final int[] KEEP = {-6, -44, 6, -34};
    static final int[] RAMPART = {-19, -37, -7, -34};
    static final int[] SITE = {-36, -38, -20, -20};
    static final int[] SHORT = {-19, -22, -8, -21};
    static final int[] MID = {-7, -22, 7, -6};
    static final int[] LANE_NORTH = {-1, -5, 1, 8};
    static final int[] LANE_SOUTH = {-1, 14, 1, 23};
    static final int[] GATEHOUSE = {-8, 24, 8, 34};
    static final int[] LONG = {-29, 26, -9, 28};
    static final int[] MAIN = {-34, 4, -24, 25};
    /** A Arch; B Tunnel has the same floor, x to -x. */
    static final int[] ARCH = {-31, -19, -27, 3};
    /** The blocks of air between the two halves of the Mid Lane: bridged in a few seconds. */
    static final int LANE_GAP = LANE_SOUTH[1] - LANE_NORTH[3] - 1;
    /** The blocks of air between the Keep and the Mid. */
    static final int KEEP_GAP = MID[1] - KEEP[3] - 1;

    /** The foot of each bed: Site A at -BED_X, Site B at BED_X; the head one block north. */
    static final int BED_X = 28;
    static final int BED_Z = -32;
    /** The spawns: the Keep's facing south, the Gatehouse's facing north. */
    static final int[] KEEP_SPAWN = {0, -40};
    static final int[] GATE_SPAWN = {0, 30};
    /** The Minaret of Site A: its platform this many blocks over the floor, its ladder. */
    static final int MINARET_ABOVE = 9;
    static final int MINARET_TOP = FLOOR + MINARET_ABOVE;
    static final int[] MINARET_LADDER = {-33, -36};
    /** The B Terrace: its top this many blocks over the floor. */
    static final int TERRACE_TOP = FLOOR + 5;

    private static final int CHISELLED = 1;
    private static final int SMOOTH = 2;
    /** A slab of sandstone, at the bottom of its block. */
    private static final int SANDSTONE_SLAB = 1;
    private static final int ORANGE = 1;
    private static final int YELLOW = 4;
    private static final int BROWN = 12;
    private static final int PRISMARINE_BRICKS = 1;
    private static final int DARK_PRISMARINE = 2;
    /** The data of a bed half whose head is to the north: foot 2, head 2 | 8. */
    private static final int BED_NORTH = 2;
    /** A ladder facing east, on the block west of it. */
    private static final int LADDER_EAST = 5;

    private BreachMap() {
    }

    // --- The plan -----------------------------------------------------------------------------------

    /** The plan of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        Mirror both = new Mirror(plan);
        // the rock under the wide floors first, then the floors
        undersides(plan);
        floor(plan, KEEP, true);
        floor(plan, MID, true);
        floor(plan, GATEHOUSE, true);
        floor(plan, LANE_NORTH, false);
        floor(plan, LANE_SOUTH, false);
        for (int side : new int[] {-1, 1}) {
            floor(plan, flip(SITE, side), true);
            floor(plan, flip(MAIN, side), true);
            floor(plan, flip(RAMPART, side), false);
            floor(plan, flip(SHORT, side), false);
            floor(plan, flip(LONG, side), false);
            floor(plan, flip(ARCH, side), false);
            floor(plan, flip(new int[] {-20, 25, -18, 29}, side), false);
        }
        keep(plan, both);
        gatehouse(plan, both);
        mid(plan, both);
        lanes(plan);
        ramparts(both);
        shorts(both);
        longs(both);
        mains(both);
        sites(plan, both);
        siteA(plan);
        siteB(plan);
        arch(plan);
        tunnel(plan);
        return plan;
    }

    /** These {x1, z1, x2, z2} of the west half on this side: -1 as they are, 1 turned to the east (x to -x). */
    static int[] flip(int[] box, int side) {
        return side < 0 ? box.clone() : new int[] {-box[2], box[1], -box[0], box[3]};
    }

    /** Sets the same block on both sides of the middle line: at x and at -x. */
    private static final class Mirror {
        final CtfMaps.Plan plan;

        Mirror(CtfMaps.Plan plan) {
            this.plan = plan;
        }

        void set(int x, int y, int z, Material material, int data) {
            plan.set(x, y, z, material, data);
            plan.set(-x, y, z, material, data);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material material, int data) {
            plan.fill(x1, y1, z1, x2, y2, z2, material, data);
            plan.fill(-x1, y1, z1, -x2, y2, z2, material, data);
        }

        /** Air at x and at -x. */
        void clear(int x, int y, int z) {
            plan.clear(x, y, z, x, y, z);
            plan.clear(-x, y, z, -x, y, z);
        }
    }

    /**
     * The rock under the wide floors (the Keep, the Mid, the Gatehouse, the sites and the mains): cones
     * of desert strata, sandstone, red sandstone, hardened clay and orange, yellow and brown clay in
     * bands by height like a canyon, deep under the middle of each floor and thin at its rim, the same
     * on both sides; it stays under its floor (it catches no fall) and over VOID_Y + 10.
     */
    private static void undersides(CtfMaps.Plan plan) {
        MapKit.Canvas both = west(plan);
        MapKit.Palette sand = MapKit.Palette.of(Material.SANDSTONE, 0);
        MapKit.Palette red = MapKit.Palette.of(Material.RED_SANDSTONE, 0, 4).and(Material.RED_SANDSTONE, CHISELLED, 1);
        MapKit.Palette clay = MapKit.Palette.of(Material.HARD_CLAY, 0, 4).and(Material.STAINED_CLAY, ORANGE, 1);
        MapKit.Palette orange = MapKit.Palette.of(Material.STAINED_CLAY, ORANGE, 4).and(Material.HARD_CLAY, 0, 1);
        MapKit.Palette yellow = MapKit.Palette.of(Material.STAINED_CLAY, YELLOW, 3).and(Material.SANDSTONE, 0, 1);
        MapKit.Palette brown = MapKit.Palette.of(Material.STAINED_CLAY, BROWN, 3).and(Material.HARD_CLAY, 0, 1);
        MapKit.Palette tip = MapKit.Palette.of(Material.RED_SANDSTONE, 0, 2).and(Material.STAINED_CLAY, BROWN, 1);
        MapKit.Palette[] canyon = {sand, red, clay, orange, orange, yellow, sand, brown, clay, red};
        int seed = 111;
        for (int[] box : new int[][] {KEEP, MID, GATEHOUSE, SITE, MAIN}) {
            new MapKit.Island(seed++).smooth().top(sand).soil(sand, 1).strata(canyon).tip(tip).depth(UNDER, 1.4)
                    .build(both, MapKit.rect(box[0], box[1], box[2], box[3], 1.5), FLOOR);
        }
    }

    /** A canvas that keeps the west half (x <= 0) and writes each of its blocks at x and at -x. */
    private static MapKit.Canvas west(final CtfMaps.Plan plan) {
        return new MapKit.Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                if (x <= 0) {
                    plan.set(x, y, z, material, data);
                    plan.set(-x, y, z, material, data);
                }
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return plan.at(x, y, z);
            }
        };
    }

    /**
     * A floor of smooth sandstone edged with chiselled sandstone (under a wide one, its rock:
     * undersides); under a narrow one a beam and, now and then, an arch hanging under it.
     */
    private static void floor(CtfMaps.Plan plan, int[] box, boolean wide) {
        for (int x = box[0]; x <= box[2]; x++) {
            for (int z = box[1]; z <= box[3]; z++) {
                boolean edge = x == box[0] || x == box[2] || z == box[1] || z == box[3];
                plan.set(x, FLOOR, z, Material.SANDSTONE, edge ? CHISELLED : SMOOTH);
            }
        }
        if (wide) {
            return;
        }
        boolean alongX = box[2] - box[0] >= box[3] - box[1];
        int length = alongX ? box[2] - box[0] : box[3] - box[1];
        for (int i = 0; i <= length; i++) {
            int x = alongX ? box[0] + i : (box[0] + box[2]) / 2;
            int z = alongX ? (box[1] + box[3]) / 2 : box[1] + i;
            plan.set(x, FLOOR - 1, z, Material.SANDSTONE, 0);
            if (i > 1 && i < length - 1 && i % 6 == 3) {
                // an arch under the beam: red sandstone hanging three blocks down
                plan.fill(x, FLOOR - 3, z, x, FLOOR - 2, z, Material.RED_SANDSTONE, CHISELLED);
                plan.set(x, FLOOR - 4, z, Material.SEA_LANTERN, 0);
            }
        }
    }

    /**
     * The Keep: its back wall crenellated, a tower at each back corner, low walls on its sides, the
     * gate to the south under an arch, the spawn on blue wool.
     */
    private static void keep(CtfMaps.Plan plan, Mirror both) {
        plan.fill(-2, FLOOR, KEEP_SPAWN[1] - 1, 2, FLOOR, KEEP_SPAWN[1] + 1, Material.WOOL, DEFENDERS.woolData());
        both.fill(-6, Y, -44, 0, Y + 3, -44, Material.SANDSTONE, 0);
        both.fill(-6, Y + 2, -44, 0, Y + 2, -44, Material.RED_SANDSTONE, 0);
        for (int x = -6; x <= 0; x += 2) {
            both.set(x, Y + 4, -44, Material.SANDSTONE, CHISELLED);
        }
        tower(both, -6, -44);
        both.fill(-6, Y, -41, -6, Y + 1, -38, Material.SANDSTONE, SMOOTH);
        both.set(-6, Y + 2, -41, Material.SEA_LANTERN, 0);
        both.fill(-6, Y, -34, -4, Y, -34, Material.STEP, SANDSTONE_SLAB);
        gate(plan, -34);
        plan.set(0, FLOOR, -36, Material.GLOWSTONE, 0);
    }

    /** A tower of three by three at this corner (x, z: its corner, the tower towards +x and +z of it), mirrored. */
    private static void tower(Mirror both, int x, int z) {
        int dz = z < 0 ? 1 : -1;
        int z2 = z + 2 * dz;
        both.fill(x, Y, z, x + 2, Y + 5, z2, Material.SANDSTONE, 0);
        both.fill(x, Y + 3, z, x + 2, Y + 3, z2, Material.RED_SANDSTONE, CHISELLED);
        both.fill(x, Y + 6, z, x + 2, Y + 6, z2, Material.SANDSTONE, CHISELLED);
        both.set(x + 1, Y + 6, z + dz, Material.SEA_LANTERN, 0);
        for (int cx : new int[] {x, x + 2}) {
            for (int cz : new int[] {z, z2}) {
                both.set(cx, Y + 7, cz, Material.STEP, SANDSTONE_SLAB);
            }
        }
    }

    /** A gate of five blocks across x 0 at this z: two pillars of chiselled red sandstone, an arch over them. */
    private static void gate(CtfMaps.Plan plan, int z) {
        for (int x : new int[] {-3, 3}) {
            plan.fill(x, Y, z, x, Y + 3, z, Material.RED_SANDSTONE, CHISELLED);
        }
        plan.fill(-3, Y + 4, z, 3, Y + 4, z, Material.SANDSTONE, CHISELLED);
        plan.fill(-1, Y + 5, z, 1, Y + 5, z, Material.SANDSTONE, SMOOTH);
        plan.set(0, Y + 4, z, Material.SEA_LANTERN, 0);
    }

    /** The Gatehouse: the attackers' spawn on red wool, its back wall and towers, the gate to the Mid Lane. */
    private static void gatehouse(CtfMaps.Plan plan, Mirror both) {
        plan.fill(-2, FLOOR, GATE_SPAWN[1] - 1, 2, FLOOR, GATE_SPAWN[1] + 1, Material.WOOL, ATTACKERS.woolData());
        both.fill(-8, Y, 34, 0, Y + 3, 34, Material.SANDSTONE, 0);
        both.fill(-8, Y + 2, 34, 0, Y + 2, 34, Material.RED_SANDSTONE, 0);
        for (int x = -8; x <= 0; x += 2) {
            both.set(x, Y + 4, 34, Material.SANDSTONE, CHISELLED);
        }
        tower(both, -8, 34);
        both.fill(-8, Y, 29, -8, Y + 1, 31, Material.SANDSTONE, SMOOTH);
        both.set(-8, Y + 2, 29, Material.SEA_LANTERN, 0);
        both.fill(-8, Y, 24, -4, Y, 24, Material.STEP, SANDSTONE_SLAB);
        gate(plan, 24);
        plan.set(0, FLOOR, 26, Material.GLOWSTONE, 0);
    }

    /**
     * The Mid: a compass of red sandstone in its floor, the fountain in its middle (a step, then the
     * high ground two blocks up round an obelisk of prismarine), low walls of cover, the arch of the
     * Mid Lane.
     */
    private static void mid(CtfMaps.Plan plan, Mirror both) {
        plan.fill(0, FLOOR, -21, 0, FLOOR, -7, Material.RED_SANDSTONE, SMOOTH);
        plan.fill(-6, FLOOR, -14, 6, FLOOR, -14, Material.RED_SANDSTONE, SMOOTH);
        // the fountain: a step of five by five round three by three, two blocks up
        plan.fill(-3, Y, -17, 3, Y, -11, Material.SANDSTONE, CHISELLED);
        plan.fill(-2, Y, -16, 2, Y + 1, -12, Material.SANDSTONE, SMOOTH);
        plan.fill(-1, Y + 1, -15, 1, Y + 1, -13, Material.PRISMARINE, DARK_PRISMARINE);
        plan.fill(0, Y + 2, -14, 0, Y + 4, -14, Material.PRISMARINE, PRISMARINE_BRICKS);
        plan.set(0, Y + 5, -14, Material.SEA_LANTERN, 0);
        both.set(-2, Y + 2, -16, Material.STEP, SANDSTONE_SLAB);
        both.set(-2, Y + 2, -12, Material.STEP, SANDSTONE_SLAB);
        // cover: two walls on each side, two blocks high
        for (int z : new int[] {-19, -9}) {
            both.fill(-6, Y, z, -4, Y + 1, z, Material.SANDSTONE, 0);
            both.set(-5, Y + 1, z, Material.RED_SANDSTONE, CHISELLED);
        }
        for (int x : new int[] {-2, 2}) {
            plan.fill(x, Y, -6, x, Y + 3, -6, Material.RED_SANDSTONE, CHISELLED);
        }
        plan.fill(-2, Y + 4, -6, 2, Y + 4, -6, Material.SANDSTONE, CHISELLED);
        plan.set(0, Y + 4, -6, Material.SEA_LANTERN, 0);
        both.set(-4, FLOOR, -20, Material.GLOWSTONE, 0);
        both.set(-4, FLOOR, -8, Material.GLOWSTONE, 0);
    }

    /** The two halves of the Mid Lane: a lantern at the end of each, before the gap. */
    private static void lanes(CtfMaps.Plan plan) {
        plan.set(0, FLOOR, LANE_NORTH[3], Material.SEA_LANTERN, 0);
        plan.set(0, FLOOR, LANE_SOUTH[1], Material.SEA_LANTERN, 0);
    }

    /** The Ramparts, from the Keep to each site: crenellated on their north side, open to the south. */
    private static void ramparts(Mirror both) {
        both.fill(RAMPART[0], Y, RAMPART[1], RAMPART[2], Y, RAMPART[1], Material.SANDSTONE, 0);
        for (int x = RAMPART[0]; x <= RAMPART[2]; x += 2) {
            both.set(x, Y + 1, RAMPART[1], Material.STEP, SANDSTONE_SLAB);
        }
        both.set(-13, FLOOR, -35, Material.GLOWSTONE, 0);
    }

    /** A Short and B Short: two blocks wide over the void, a lantern in the middle. */
    private static void shorts(Mirror both) {
        both.set(-14, FLOOR, SHORT[1], Material.SEA_LANTERN, 0);
    }

    /** A Long and B Long, along the south edge: a gate over each, halfway. */
    private static void longs(Mirror both) {
        for (int x : new int[] {-20, -18}) {
            for (int z : new int[] {25, 29}) {
                both.fill(x, Y, z, x, Y + 3, z, Material.RED_SANDSTONE, CHISELLED);
            }
        }
        both.fill(-20, Y + 4, 25, -18, Y + 4, 29, Material.SANDSTONE, SMOOTH);
        both.set(-19, Y + 4, 27, Material.SEA_LANTERN, 0);
        both.set(-24, FLOOR, 27, Material.GLOWSTONE, 0);
    }

    /**
     * A Main and B Main, the market squares before the sites: two houses to hide behind, crates of
     * acacia, a dry well, a low wall of slabs on the side of the Mid.
     */
    private static void mains(Mirror both) {
        // the houses: solid, a roof of slabs, a doorway of chiselled red sandstone
        both.fill(-34, Y, 8, -31, Y + 2, 12, Material.SANDSTONE, 0);
        both.fill(-34, Y + 3, 8, -31, Y + 3, 12, Material.STEP, SANDSTONE_SLAB);
        both.fill(-31, Y, 10, -31, Y + 1, 10, Material.RED_SANDSTONE, CHISELLED);
        both.fill(-27, Y, 13, -25, Y + 2, 16, Material.SANDSTONE, 0);
        both.fill(-27, Y + 3, 13, -25, Y + 3, 16, Material.STEP, SANDSTONE_SLAB);
        both.set(-27, Y + 1, 14, Material.RED_SANDSTONE, CHISELLED);
        // crates and a dry well
        both.fill(-33, Y, 18, -32, Y, 19, Material.LOG_2, 0);
        both.set(-33, Y + 1, 18, Material.LOG_2, 0);
        both.fill(-31, Y, 21, -29, Y, 23, Material.SANDSTONE, CHISELLED);
        both.clear(-30, Y, 22);
        both.set(-30, FLOOR, 22, Material.PRISMARINE, DARK_PRISMARINE);
        // the low wall on the side of the void towards the Mid, and at the north edge round the way to the site
        both.fill(-24, Y, 6, -24, Y, 22, Material.STEP, SANDSTONE_SLAB);
        both.fill(-34, Y, 4, -32, Y, 4, Material.STEP, SANDSTONE_SLAB);
        both.fill(-26, Y, 4, -24, Y, 4, Material.STEP, SANDSTONE_SLAB);
        both.set(-29, FLOOR, 7, Material.GLOWSTONE, 0);
        both.set(-29, FLOOR, 17, Material.GLOWSTONE, 0);
    }

    /**
     * What both sites share: the back wall of the hall, crenellated; low walls of slabs on their
     * edges but where a way comes in (the Rampart, the Short, the Arch or the Tunnel); the letter of
     * the site in red sandstone in the floor, read from the way in.
     */
    private static void sites(CtfMaps.Plan plan, Mirror both) {
        both.fill(SITE[0], Y, SITE[1], SITE[2], Y + 4, SITE[1], Material.SANDSTONE, 0);
        both.fill(SITE[0], Y + 3, SITE[1], SITE[2], Y + 3, SITE[1], Material.RED_SANDSTONE, 0);
        for (int x = SITE[0]; x <= SITE[2]; x += 2) {
            both.set(x, Y + 5, SITE[1], Material.SANDSTONE, CHISELLED);
        }
        both.fill(SITE[0], Y, -33, SITE[0], Y, -21, Material.STEP, SANDSTONE_SLAB);
        both.fill(SITE[0], Y, SITE[3], -32, Y, SITE[3], Material.STEP, SANDSTONE_SLAB);
        both.fill(-26, Y, SITE[3], SITE[2], Y, SITE[3], Material.STEP, SANDSTONE_SLAB);
        both.fill(SITE[2], Y, -33, SITE[2], Y, -23, Material.STEP, SANDSTONE_SLAB);
        String[] a = {".###.", "#...#", "#####", "#...#", "#...#"};
        String[] b = {"####.", "#...#", "####.", "#...#", "####."};
        letter(plan, a, -30, -26);
        letter(plan, b, 26, -26);
        for (int[] at : new int[][] {{-34, -36}, {-22, -36}, {-34, -22}, {-22, -22}}) {
            both.set(at[0], FLOOR, at[1], Material.GLOWSTONE, 0);
        }
    }

    /** A letter of five by five in the floor, its top row at z (the north), its left column at x (the west). */
    private static void letter(CtfMaps.Plan plan, String[] rows, int x, int z) {
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                if (rows[row].charAt(col) == '#') {
                    plan.set(x + col, FLOOR, z + row, Material.RED_SANDSTONE, CHISELLED);
                }
            }
        }
    }

    /**
     * Site A: the bed in an alcove of the A Hall, its head to the north, in a defense of Bed Fight (end
     * stone round the bed, over it too, oak planks round the end stone); the alcove's roof over the
     * back half of the defense; a colonnade on the void side; the Minaret in the north-west corner,
     * its ladder on its east face, its platform open, a low wall of slabs round it.
     */
    private static void siteA(CtfMaps.Plan plan) {
        int x = -BED_X;
        // the alcove: the hall's mass behind the defense, a wing each side, its roof
        plan.fill(x - 3, Y, BED_Z - 6, x + 3, Y + 4, BED_Z - 4, Material.SANDSTONE, 0);
        plan.fill(x - 3, Y, BED_Z - 3, x - 3, Y + 3, BED_Z - 1, Material.SANDSTONE, SMOOTH);
        plan.fill(x + 3, Y, BED_Z - 3, x + 3, Y + 3, BED_Z - 1, Material.SANDSTONE, SMOOTH);
        plan.fill(x - 3, Y + 4, BED_Z - 3, x + 3, Y + 4, BED_Z - 1, Material.SANDSTONE, CHISELLED);
        plan.fill(x - 3, Y + 3, BED_Z - 1, x - 3, Y + 3, BED_Z - 1, Material.RED_SANDSTONE, CHISELLED);
        plan.fill(x + 3, Y + 3, BED_Z - 1, x + 3, Y + 3, BED_Z - 1, Material.RED_SANDSTONE, CHISELLED);
        plan.set(x, Y + 5, BED_Z - 2, Material.SEA_LANTERN, 0);
        defense(plan, x, Material.WOOD, Material.ENDER_STONE, 0);
        // the colonnade
        for (int z : new int[] {-31, -27, -23}) {
            plan.fill(-35, Y, z, -35, Y + 2, z, Material.SANDSTONE, CHISELLED);
            plan.set(-35, Y + 3, z, Material.SEA_LANTERN, 0);
        }
        // the Minaret: its core, red bands, its platform with the hatch of the ladder, a low wall round it
        plan.fill(-36, Y, -37, -34, MINARET_TOP - 1, -35, Material.SANDSTONE, 0);
        for (int y = Y + 2; y < MINARET_TOP - 1; y += 3) {
            plan.fill(-36, y, -37, -34, y, -35, Material.RED_SANDSTONE, 0);
        }
        plan.fill(-37, MINARET_TOP, -38, -33, MINARET_TOP, -34, Material.SANDSTONE, SMOOTH);
        plan.fill(-37, MINARET_TOP + 1, -38, -37, MINARET_TOP + 1, -34, Material.STEP, SANDSTONE_SLAB);
        plan.fill(-36, MINARET_TOP + 1, -38, -33, MINARET_TOP + 1, -38, Material.STEP, SANDSTONE_SLAB);
        plan.set(-35, MINARET_TOP, -36, Material.SEA_LANTERN, 0);
        plan.fill(MINARET_LADDER[0], Y, MINARET_LADDER[1], MINARET_LADDER[0], MINARET_TOP, MINARET_LADDER[1], Material.LADDER,
                LADDER_EAST);
    }

    /**
     * Site B: the bed in the open, its head to the north, end stone round wool round it (over it too);
     * a ring of beams on four pillars of red sandstone over it, open in the middle; the B Terrace in
     * the north-east corner, five steps up from the south.
     */
    private static void siteB(CtfMaps.Plan plan) {
        int x = BED_X;
        defense(plan, x, Material.ENDER_STONE, Material.WOOL, 0);
        int ring = Y + 5;
        for (int px : new int[] {x - 4, x + 4}) {
            for (int pz : new int[] {BED_Z - 5, BED_Z + 4}) {
                plan.fill(px, Y, pz, px, ring - 1, pz, Material.RED_SANDSTONE, CHISELLED);
                plan.set(px, ring, pz, Material.SEA_LANTERN, 0);
                plan.set(px, ring + 1, pz, Material.STEP, SANDSTONE_SLAB);
            }
        }
        plan.fill(x - 3, ring, BED_Z - 5, x + 3, ring, BED_Z - 5, Material.SANDSTONE, CHISELLED);
        plan.fill(x - 3, ring, BED_Z + 4, x + 3, ring, BED_Z + 4, Material.SANDSTONE, CHISELLED);
        plan.fill(x - 4, ring, BED_Z - 4, x - 4, ring, BED_Z + 3, Material.SANDSTONE, CHISELLED);
        plan.fill(x + 4, ring, BED_Z - 4, x + 4, ring, BED_Z + 3, Material.SANDSTONE, CHISELLED);
        // the B Terrace: solid, its top five blocks up, a low wall on its west and north edges
        plan.fill(33, Y, -38, 36, TERRACE_TOP - 1, -34, Material.SANDSTONE, 0);
        plan.fill(33, Y + 1, -38, 36, Y + 1, -34, Material.RED_SANDSTONE, 0);
        plan.fill(33, TERRACE_TOP, -38, 36, TERRACE_TOP, -34, Material.SANDSTONE, SMOOTH);
        plan.fill(33, TERRACE_TOP + 1, -38, 33, TERRACE_TOP + 1, -34, Material.STEP, SANDSTONE_SLAB);
        plan.fill(34, TERRACE_TOP + 1, -38, 36, TERRACE_TOP + 1, -38, Material.STEP, SANDSTONE_SLAB);
        plan.set(35, TERRACE_TOP, -36, Material.SEA_LANTERN, 0);
        // its steps, from the south: a block higher at each
        for (int step = 0; step < 5; step++) {
            plan.fill(35, Y, -29 - step, 36, Y + step, -29 - step, Material.SANDSTONE, SMOOTH);
        }
    }

    /**
     * A bed at (x, BED_Z), its head to the north, in a defense of two layers: the inner one round the
     * bed and over it, the outer one round the inner one and over it.
     */
    private static void defense(CtfMaps.Plan plan, int x, Material outer, Material inner, int innerData) {
        plan.fill(x - 2, Y, BED_Z - 3, x + 2, Y + 2, BED_Z + 2, outer, 0);
        plan.fill(x - 1, Y, BED_Z - 2, x + 1, Y + 1, BED_Z + 1, inner, innerData);
        plan.set(x, Y, BED_Z, Material.BED_BLOCK, BED_NORTH);
        plan.set(x, Y, BED_Z - 1, Material.BED_BLOCK, BED_NORTH | 8);
    }

    /**
     * A Arch: the open bridge from A Main to Site A, the long sight line of the map; a parapet of slabs
     * each side, a gateway at each end, arches hanging under it.
     */
    private static void arch(CtfMaps.Plan plan) {
        int west = ARCH[0];
        int east = ARCH[2];
        plan.fill(west, Y, ARCH[1], west, Y, ARCH[3], Material.STEP, SANDSTONE_SLAB);
        plan.fill(east, Y, ARCH[1], east, Y, ARCH[3], Material.STEP, SANDSTONE_SLAB);
        for (int z : new int[] {ARCH[1] + 2, ARCH[3] - 2}) {
            plan.fill(west, Y, z, west, Y + 3, z, Material.RED_SANDSTONE, CHISELLED);
            plan.fill(east, Y, z, east, Y + 3, z, Material.RED_SANDSTONE, CHISELLED);
            plan.fill(west, Y + 4, z, east, Y + 4, z, Material.SANDSTONE, CHISELLED);
            plan.set((west + east) / 2, Y + 4, z, Material.SEA_LANTERN, 0);
        }
        underArches(plan, west, east);
    }

    /**
     * B Tunnel: the covered way from B Main to Site B, three blocks high inside, three across; windows
     * to peek out, lights in its roof, its mouths framed in red sandstone; arches hanging under it.
     */
    private static void tunnel(CtfMaps.Plan plan) {
        int west = -ARCH[2];
        int east = -ARCH[0];
        plan.fill(west, Y, ARCH[1], west, Y + 2, ARCH[3], Material.SANDSTONE, 0);
        plan.fill(east, Y, ARCH[1], east, Y + 2, ARCH[3], Material.SANDSTONE, 0);
        plan.fill(west, Y + 3, ARCH[1], east, Y + 3, ARCH[3], Material.SANDSTONE, SMOOTH);
        // a window each side every six blocks, at eye height; a light in the roof over it
        for (int z = ARCH[1] + 3; z < ARCH[3]; z += 6) {
            plan.clear(west, Y + 1, z, west, Y + 1, z);
            plan.clear(east, Y + 1, z, east, Y + 1, z);
            plan.set((west + east) / 2, Y + 3, z, Material.GLOWSTONE, 0);
        }
        for (int z : new int[] {ARCH[1], ARCH[3]}) {
            plan.fill(west, Y, z, west, Y + 2, z, Material.RED_SANDSTONE, CHISELLED);
            plan.fill(east, Y, z, east, Y + 2, z, Material.RED_SANDSTONE, CHISELLED);
            plan.fill(west, Y + 3, z, east, Y + 3, z, Material.RED_SANDSTONE, 0);
            plan.fill(west + 1, Y + 4, z, east - 1, Y + 4, z, Material.STEP, SANDSTONE_SLAB);
        }
        underArches(plan, west, east);
    }

    /** Arches hanging under a bridge from x1 to x2 along the Arch's z: a beam and two legs, a lantern under. */
    private static void underArches(CtfMaps.Plan plan, int x1, int x2) {
        for (int z = ARCH[1] + 4; z < ARCH[3] - 2; z += 6) {
            plan.fill(x1, FLOOR - 1, z, x2, FLOOR - 1, z, Material.SANDSTONE, CHISELLED);
            plan.fill(x1, FLOOR - 3, z, x1, FLOOR - 2, z, Material.RED_SANDSTONE, 0);
            plan.fill(x2, FLOOR - 3, z, x2, FLOOR - 2, z, Material.RED_SANDSTONE, 0);
            plan.set((x1 + x2) / 2, FLOOR - 2, z, Material.SEA_LANTERN, 0);
        }
    }

    // --- The points -----------------------------------------------------------------------------------

    /**
     * The points of the map: the defenders' team (blue) on the Keep, its bed Site A's; the attackers'
     * team (red) on the Gatehouse, its bed Site B's; each generator and shop point on the spawn (no
     * forge, no shop NPC: the shop opens before each round).
     */
    static void layout(BedwarsMap map) {
        MapPoint keep = new MapPoint(KEEP_SPAWN[0] + 0.5, Y, KEEP_SPAWN[1] + 0.5, 0f, 0f);
        MapPoint gate = new MapPoint(GATE_SPAWN[0] + 0.5, Y, GATE_SPAWN[1] + 0.5, 180f, 0f);
        BedwarsMap.Team defenders = map.team(DEFENDERS);
        defenders.spawn = keep;
        defenders.bed = new MapPoint(-BED_X, Y, BED_Z, 0f, 0f);
        defenders.generator = keep;
        defenders.shop = keep;
        defenders.upgrades = null;
        BedwarsMap.Team attackers = map.team(ATTACKERS);
        attackers.spawn = gate;
        attackers.bed = new MapPoint(BED_X, Y, BED_Z, 0f, 0f);
        attackers.generator = gate;
        attackers.shop = gate;
        attackers.upgrades = null;
        map.diamonds().clear();
        map.emeralds().clear();
        map.setSpectators(new MapPoint(0.5, FLOOR + 28, -4.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }

    // --- The callouts ---------------------------------------------------------------------------------

    /** A named part of the map: a box of x and z, from a height of the feet up. */
    static final class Zone {
        final String name;
        final int x1;
        final int z1;
        final int x2;
        final int z2;
        final int fromY;

        Zone(String name, int[] box, int fromY) {
            this.name = name;
            this.x1 = box[0];
            this.z1 = box[1];
            this.x2 = box[2];
            this.z2 = box[3];
            this.fromY = fromY;
        }

        boolean contains(double x, double y, double z) {
            return x >= x1 && x < x2 + 1 && z >= z1 && z < z2 + 1 && y >= fromY;
        }

        /** How far this place is from the box, flat. */
        double distance(double x, double z) {
            double dx = x < x1 ? x1 - x : x > x2 + 1 ? x - x2 - 1 : 0;
            double dz = z < z1 ? z1 - z : z > z2 + 1 ? z - z2 - 1 : 0;
            return Math.sqrt(dx * dx + dz * dz);
        }
    }

    /** The parts of the map, the high places first (a place takes the name of the first part holding it). */
    static final List<Zone> ZONES;
    /** Farther than this from every part: over the void. */
    static final double NEAR = 10;

    static {
        List<Zone> zones = new ArrayList<>();
        zones.add(new Zone("A Minaret", new int[] {-37, -38, -33, -34}, MINARET_TOP - 3));
        zones.add(new Zone("B Terrace", new int[] {33, -38, 36, -29}, FLOOR + 3));
        zones.add(new Zone("Mid Fountain", new int[] {-3, -17, 3, -11}, Y + 1));
        zones.add(new Zone("Site A", SITE, Integer.MIN_VALUE));
        zones.add(new Zone("Site B", flip(SITE, 1), Integer.MIN_VALUE));
        zones.add(new Zone("Keep", KEEP, Integer.MIN_VALUE));
        zones.add(new Zone("A Rampart", RAMPART, Integer.MIN_VALUE));
        zones.add(new Zone("B Rampart", flip(RAMPART, 1), Integer.MIN_VALUE));
        zones.add(new Zone("Mid", MID, Integer.MIN_VALUE));
        zones.add(new Zone("A Short", SHORT, Integer.MIN_VALUE));
        zones.add(new Zone("B Short", flip(SHORT, 1), Integer.MIN_VALUE));
        zones.add(new Zone("Mid Lane", new int[] {LANE_NORTH[0], LANE_NORTH[1], LANE_SOUTH[2], LANE_SOUTH[3]},
                Integer.MIN_VALUE));
        zones.add(new Zone("Gatehouse", GATEHOUSE, Integer.MIN_VALUE));
        zones.add(new Zone("A Long", new int[] {LONG[0], 25, LONG[2], 29}, Integer.MIN_VALUE));
        zones.add(new Zone("B Long", flip(new int[] {LONG[0], 25, LONG[2], 29}, 1), Integer.MIN_VALUE));
        zones.add(new Zone("A Main", MAIN, Integer.MIN_VALUE));
        zones.add(new Zone("B Main", flip(MAIN, 1), Integer.MIN_VALUE));
        zones.add(new Zone("A Arch", ARCH, Integer.MIN_VALUE));
        zones.add(new Zone("B Tunnel", flip(ARCH, 1), Integer.MIN_VALUE));
        ZONES = Collections.unmodifiableList(zones);
    }

    /**
     * The name of the part of the map a player stands in (feet at x, y, z), as the players call it:
     * "Site A", "B Tunnel", "Mid Lane"...; over the void, the part nearest within {@value #NEAR}
     * blocks (a bridge on its way); farther, "Void".
     */
    static String callout(double x, double y, double z) {
        for (Zone zone : ZONES) {
            if (zone.contains(x, y, z)) {
                return zone.name;
            }
        }
        Zone nearest = null;
        double best = NEAR;
        for (Zone zone : ZONES) {
            double distance = zone.distance(x, z);
            if (distance <= best && zone.fromY == Integer.MIN_VALUE) {
                best = distance;
                nearest = zone;
            }
        }
        return nearest == null ? "Void" : nearest.name;
    }
}
