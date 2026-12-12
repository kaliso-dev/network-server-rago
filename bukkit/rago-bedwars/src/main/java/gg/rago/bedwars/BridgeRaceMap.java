package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Material;

/**
 * The map of Bridge Race (Abel, 12/12: « Bridge Race pas mal avec vie limité »), the Rago Skyway: an
 * original course made by the plugin the first time a mode plays it (as the Rago Isles). Six islands
 * float over the void one after the other towards the east ({@link #ISLES}), the gap between two of
 * them wider each time ({@link #GAPS}: 10 to 26 blocks of void), each island higher or lower than the
 * one before and shifted to a side: every gap is bridged with the wool of the kit. The Gate, where up
 * to eight players start on a pad of their colour behind a starting line, under a great arch of quartz;
 * four checkpoints, the Grove (grass, oaks and flowers), the Ruins (mossy stone bricks and broken
 * pillars), the Frost (snow, packed ice and its spikes) and the Ember (netherrack, nether bricks and
 * glowstone), each with a beacon whose beam shows it from afar and the pad where the fallen come back
 * east of it; then the Summit, of quartz around a goal of gold under a beacon too, the finish. Each
 * island is the body of a floating island under its top, thinner at each layer down. The design is a
 * starting value, to confirm with Abel.
 */
final class BridgeRaceMap {

    static final String WORLD = "RagoSkyway";
    /** The kept points of the map: the pads of the checkpoints, where the fallen come back, in their order. */
    static final String CHECKPOINTS = "Checkpoints";
    /** The yaw that looks east, along the course. */
    static final float EAST = -90f;

    /** An island of the course: its middle, the height of its top, and how far it goes each way from its middle. */
    static final class Isle {
        final String name;
        final int x;
        final int z;
        /** The height of its top: players stand one block above. */
        final int floor;
        /** How far it goes east and west of its middle... */
        final int halfX;
        /** ...and north and south. */
        final int halfZ;

        Isle(String name, int x, int z, int floor, int halfX, int halfZ) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.floor = floor;
            this.halfX = halfX;
            this.halfZ = halfZ;
        }

        int west() {
            return x - halfX;
        }

        int east() {
            return x + halfX;
        }

        /** True if the column (x, z) is in its top. */
        boolean holds(int bx, int bz) {
            return footprint(bx - x, bz - z, halfX, halfZ);
        }
    }

    /** The islands, west to east: the start, the four checkpoints, the finish. */
    static final Isle[] ISLES = {
        new Isle("the Gate", 0, 0, 64, 5, 17),
        new Isle("the Grove", 21, 0, 64, 5, 13),
        new Isle("the Ruins", 46, 5, 68, 5, 11),
        new Isle("the Frost", 75, -6, 63, 5, 10),
        new Isle("the Ember", 108, 4, 69, 5, 9),
        new Isle("the Summit", 147, 0, 66, 7, 9),
    };
    /** The index of the start and of the finish in {@link #ISLES}; those between are the checkpoints. */
    static final int START = 0;
    static final int FINISH = ISLES.length - 1;
    /** The blocks of void between each island and the next, along the course. */
    static final int[] GAPS = {10, 14, 18, 22, 26};
    /** A player stands on an island up to this many blocks over its top (on their own wool too). */
    static final int STANDING_ABOVE = 4;

    /** The colours of the pads of the Gate, north to south: one per player, eight at most. */
    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW, TeamColor.AQUA,
        TeamColor.WHITE, TeamColor.PINK, TeamColor.GRAY};
    /** The pads of the Gate: 3 by 3, their middles on this line... */
    static final int PAD_X = -1;
    /** ...and four blocks apart, north to south. */
    static final int[] PAD_Z = {-14, -10, -6, -2, 2, 6, 10, 14};
    /** The starting line, two rows of black and white wool along the east edge of the Gate. */
    static final int LINE_X = 4;
    /** The arch of the Gate: its two pillars this far north and south... */
    static final int ARCH_Z = 15;
    /** ...this far east, and its top this high over the Gate. */
    static final int ARCH_X = 2;
    static final int ARCH_HEIGHT = 8;
    /** The beacon of a checkpoint, this far west of the pad where the fallen come back. */
    static final int BEACON_BACK = 3;
    /** No block goes on a checkpoint's pad (3 by 3 around its point)... */
    static final int PAD_HALF = 1;
    /** ...up to this high over the island (over it, a bridge may pass), nor over its beacon (all the way up). */
    static final int PAD_ROOM = 3;

    /** Players build up to this height: over the highest island, enough to bridge up to it. */
    static final int BUILD_LIMIT = 84;
    /** Under this height, the void kills: well under the bodies of the islands. */
    static final int VOID_Y = 44;
    /** The spectators see the course from over its middle. */
    static final int SPECTATOR_X = 75;
    static final int SPECTATOR_Y = 96;
    /** The same islands each time. */
    private static final long SEED = 12_12_2026L;

    private BridgeRaceMap() {
    }

    /** True for the map of Bridge Race. */
    static boolean isBridgeRaceMap(String world) {
        return WORLD.equalsIgnoreCase(world);
    }

    /**
     * True if (dx, dz) from the middle of an island this big each way is in its top: a rectangle
     * whose corners are rounded (a radius of 3 at most).
     */
    static boolean footprint(int dx, int dz, int halfX, int halfZ) {
        int ax = Math.abs(dx);
        int az = Math.abs(dz);
        if (ax > halfX || az > halfZ) {
            return false;
        }
        int round = Math.min(3, Math.min(halfX, halfZ));
        int cx = ax - (halfX - round);
        int cz = az - (halfZ - round);
        return cx <= 0 || cz <= 0 || cx * cx + cz * cz <= round * round;
    }

    /**
     * The island a player whose feet are at (x, y, z) stands on (its index in {@link #ISLES}), or -1:
     * over its top, up to {@value #STANDING_ABOVE} blocks higher.
     */
    static int isleAt(double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        for (int i = ISLES.length - 1; i >= 0; i--) {
            Isle isle = ISLES[i];
            if (isle.holds(bx, bz) && y >= isle.floor + 0.9 && y <= isle.floor + 1 + STANDING_ABOVE) {
                return i;
            }
        }
        return -1;
    }

    /** The pad of a checkpoint (1 to 4): where the fallen come back, looking east. */
    static MapPoint checkpoint(int index) {
        Isle isle = ISLES[index];
        return new MapPoint(isle.x + 0.5, isle.floor + 1, isle.z + 0.5, EAST, 0f);
    }

    /**
     * True if no block may be placed at (x, y, z): on the pad of a checkpoint (where the fallen come
     * back), up to {@value #PAD_ROOM} blocks over it, or over its beacon, whose beam shows it.
     */
    static boolean onCheckpointPad(int x, int y, int z) {
        for (int i = START + 1; i < FINISH; i++) {
            Isle isle = ISLES[i];
            if (y <= isle.floor) {
                continue;
            }
            boolean pad = Math.abs(x - isle.x) <= PAD_HALF && Math.abs(z - isle.z) <= PAD_HALF && y <= isle.floor + PAD_ROOM;
            boolean beam = x == isle.x - BEACON_BACK && z == isle.z;
            if (pad || beam) {
                return true;
            }
        }
        return false;
    }

    // --- The plan ---------------------------------------------------------------------------------

    /** The blocks of the map. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan plan = new CtfMaps.Plan();
        Random random = new Random(SEED);
        gate(plan, ISLES[0]);
        grove(plan, ISLES[1], random);
        ruins(plan, ISLES[2], random);
        frost(plan, ISLES[3], random);
        ember(plan, ISLES[4], random);
        summit(plan, ISLES[5]);
        for (int i = START + 1; i < FINISH; i++) {
            beacon(plan, ISLES[i].x - BEACON_BACK, ISLES[i].floor, ISLES[i].z, Material.IRON_BLOCK);
        }
        return plan;
    }

    /**
     * The body of an island under its top: its layers thinner and thinner down to a point, the
     * soil under the top, the rock under the soil, a few blocks of the edges missing under the top.
     */
    private static void body(CtfMaps.Plan plan, Isle isle, Material soil, int soilData, Material rock, int rockData,
            Random random) {
        int depth = Math.max(4, Math.min(isle.halfX, isle.halfZ) + 2);
        for (int layer = 1; layer <= depth; layer++) {
            double scale = 1.0 - (double) layer / (depth + 1);
            int halfX = (int) Math.round(isle.halfX * scale);
            int halfZ = (int) Math.round(isle.halfZ * scale);
            for (int dx = -halfX; dx <= halfX; dx++) {
                for (int dz = -halfZ; dz <= halfZ; dz++) {
                    if (!footprint(dx, dz, halfX, halfZ)) {
                        continue;
                    }
                    boolean edge = !footprint(dx, dz, halfX - 1, halfZ - 1);
                    if (edge && layer > 1 && random.nextInt(4) == 0) {
                        continue;
                    }
                    if (layer <= 2) {
                        plan.set(isle.x + dx, isle.floor - layer, isle.z + dz, soil, soilData);
                    } else {
                        plan.set(isle.x + dx, isle.floor - layer, isle.z + dz, rock, rockData);
                    }
                }
            }
        }
        // the point under it
        plan.set(isle.x, isle.floor - depth - 1, isle.z, rock, rockData);
        plan.set(isle.x, isle.floor - depth - 2, isle.z, rock, rockData);
    }

    /** The top of an island: this block everywhere, or the edge's on its edge. */
    private static void top(CtfMaps.Plan plan, Isle isle, Material material, int data, Material edge, int edgeData) {
        for (int dx = -isle.halfX; dx <= isle.halfX; dx++) {
            for (int dz = -isle.halfZ; dz <= isle.halfZ; dz++) {
                if (!isle.holds(isle.x + dx, isle.z + dz)) {
                    continue;
                }
                boolean rim = !footprint(dx, dz, isle.halfX - 1, isle.halfZ - 1);
                plan.set(isle.x + dx, isle.floor, isle.z + dz, rim ? edge : material, rim ? edgeData : data);
            }
        }
    }

    /** A beacon in the top at (x, floor, z) on a 3 by 3 of this block under it: its beam shows the place from afar. */
    private static void beacon(CtfMaps.Plan plan, int x, int floor, int z, Material base) {
        plan.fill(x - 1, floor - 1, z - 1, x + 1, floor - 1, z + 1, base, 0);
        plan.set(x, floor, z, Material.BEACON);
    }

    /**
     * The Gate: smooth stone bricks edged with chiselled ones, the eight pads of wool of the players'
     * colours, the starting line of black and white wool along its east edge, and the arch of quartz
     * over it, glowstone at the top of its pillars.
     */
    private static void gate(CtfMaps.Plan plan, Isle isle) {
        body(plan, isle, Material.STONE, 0, Material.COBBLESTONE, 0, new Random(SEED + 1));
        top(plan, isle, Material.SMOOTH_BRICK, 0, Material.SMOOTH_BRICK, 3);
        for (int i = 0; i < TEAMS.length; i++) {
            plan.fill(PAD_X - 1, isle.floor, PAD_Z[i] - 1, PAD_X + 1, isle.floor, PAD_Z[i] + 1, Material.WOOL,
                    TEAMS[i].woolData());
        }
        for (int x = LINE_X; x <= LINE_X + 1; x++) {
            for (int z = -isle.halfZ; z <= isle.halfZ; z++) {
                if (isle.holds(x, z)) {
                    plan.set(x, isle.floor, z, Material.WOOL, ((x + z) & 1) == 0 ? 15 : 0);
                }
            }
        }
        int y = isle.floor;
        for (int z : new int[] {-ARCH_Z, ARCH_Z}) {
            plan.fill(ARCH_X, y + 1, z, ARCH_X, y + ARCH_HEIGHT - 1, z, Material.QUARTZ_BLOCK, 2);
            plan.set(ARCH_X, y + ARCH_HEIGHT - 2, z, Material.GLOWSTONE);
        }
        plan.fill(ARCH_X, y + ARCH_HEIGHT, -ARCH_Z, ARCH_X, y + ARCH_HEIGHT, ARCH_Z, Material.QUARTZ_BLOCK, 0);
        for (int z = -ARCH_Z; z <= ARCH_Z; z += 5) {
            plan.set(ARCH_X, y + ARCH_HEIGHT, z, Material.QUARTZ_BLOCK, 1);
        }
        plan.set(ARCH_X, y + ARCH_HEIGHT + 1, 0, Material.GLOWSTONE);
    }

    /** The Grove: grass on dirt, a few oaks on its sides, tall grass and flowers. */
    private static void grove(CtfMaps.Plan plan, Isle isle, Random random) {
        body(plan, isle, Material.DIRT, 0, Material.STONE, 0, random);
        top(plan, isle, Material.GRASS, 0, Material.GRASS, 0);
        for (int[] at : new int[][] {{-3, -9}, {2, -7}, {-2, 8}, {3, 10}}) {
            oak(plan, isle.x + at[0], isle.floor + 1, isle.z + at[1]);
        }
        scatter(plan, isle, random, 5, Material.LONG_GRASS, 1);
        scatter(plan, isle, random, 14, Material.RED_ROSE, 0);
        scatter(plan, isle, random, 14, Material.YELLOW_FLOWER, 0);
    }

    /** An oak: its trunk, then its leaves (which never fall) around the top of it. */
    private static void oak(CtfMaps.Plan plan, int x, int y, int z) {
        for (int dy = 2; dy <= 5; dy++) {
            int radius = dy >= 4 ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (radius == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        continue;
                    }
                    plan.set(x + dx, y + dy, z + dz, Material.LEAVES, 4);
                }
            }
        }
        plan.fill(x, y, z, x, y + 3, z, Material.LOG, 0);
    }

    /**
     * This plant on about one top block in this many of the island, away from the line of its
     * checkpoint and from the trees: on the free grass only (elsewhere, it would pop off).
     */
    private static void scatter(CtfMaps.Plan plan, Isle isle, Random random, int oneIn, Material material, int data) {
        for (int dx = -isle.halfX; dx <= isle.halfX; dx++) {
            for (int dz = -isle.halfZ; dz <= isle.halfZ; dz++) {
                int x = isle.x + dx;
                int z = isle.z + dz;
                if (!isle.holds(x, z) || Math.abs(dz) <= 2 || random.nextInt(oneIn) != 0) {
                    continue;
                }
                CtfMaps.Piece under = plan.at(x, isle.floor, z);
                if (plan.at(x, isle.floor + 1, z) == null && under != null && under.material == Material.GRASS) {
                    plan.set(x, isle.floor + 1, z, material, data);
                }
            }
        }
    }

    /**
     * The Ruins: stone bricks, mossy or cracked here and there, grass coming through them, on mossy
     * cobblestone; broken pillars on their sides.
     */
    private static void ruins(CtfMaps.Plan plan, Isle isle, Random random) {
        body(plan, isle, Material.MOSSY_COBBLESTONE, 0, Material.STONE, 0, random);
        for (int dx = -isle.halfX; dx <= isle.halfX; dx++) {
            for (int dz = -isle.halfZ; dz <= isle.halfZ; dz++) {
                if (!isle.holds(isle.x + dx, isle.z + dz)) {
                    continue;
                }
                if (Math.abs(dz) > 2 && random.nextInt(5) == 0) {
                    plan.set(isle.x + dx, isle.floor, isle.z + dz, Material.GRASS, 0);
                } else {
                    plan.set(isle.x + dx, isle.floor, isle.z + dz, Material.SMOOTH_BRICK, random.nextInt(3));
                }
            }
        }
        int[][] pillars = {{-3, -8, 4}, {2, -6, 2}, {-2, 7, 5}, {3, 9, 3}, {0, -9, 1}};
        for (int[] pillar : pillars) {
            int x = isle.x + pillar[0];
            int z = isle.z + pillar[1];
            plan.fill(x, isle.floor + 1, z, x, isle.floor + pillar[2], z, Material.SMOOTH_BRICK, 0);
            plan.set(x, isle.floor + pillar[2], z, Material.SMOOTH_BRICK, pillar[2] > 2 ? 3 : 2);
        }
        scatter(plan, isle, random, 9, Material.LONG_GRASS, 1);
    }

    /** The Frost: snow, packed ice here and there, and spikes of packed ice on its sides. */
    private static void frost(CtfMaps.Plan plan, Isle isle, Random random) {
        body(plan, isle, Material.SNOW_BLOCK, 0, Material.PACKED_ICE, 0, random);
        for (int dx = -isle.halfX; dx <= isle.halfX; dx++) {
            for (int dz = -isle.halfZ; dz <= isle.halfZ; dz++) {
                if (isle.holds(isle.x + dx, isle.z + dz)) {
                    plan.set(isle.x + dx, isle.floor, isle.z + dz, random.nextInt(4) == 0 ? Material.PACKED_ICE
                            : Material.SNOW_BLOCK, 0);
                }
            }
        }
        for (int[] spike : new int[][] {{-2, -7, 6}, {3, -5, 4}, {-3, 6, 5}, {2, 8, 7}}) {
            int x = isle.x + spike[0];
            int z = isle.z + spike[1];
            int height = spike[2];
            plan.fill(x, isle.floor + 1, z, x, isle.floor + height, z, Material.PACKED_ICE, 0);
            for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                plan.fill(x + side[0], isle.floor + 1, z + side[1], x + side[0], isle.floor + height / 2, z + side[1],
                        Material.PACKED_ICE, 0);
            }
        }
    }

    /** The Ember: netherrack, a path of nether bricks along its middle, nether quartz here and there, and lamps of glowstone. */
    private static void ember(CtfMaps.Plan plan, Isle isle, Random random) {
        body(plan, isle, Material.NETHERRACK, 0, Material.NETHER_BRICK, 0, random);
        for (int dx = -isle.halfX; dx <= isle.halfX; dx++) {
            for (int dz = -isle.halfZ; dz <= isle.halfZ; dz++) {
                if (!isle.holds(isle.x + dx, isle.z + dz)) {
                    continue;
                }
                Material material = Math.abs(dz) <= 1 ? Material.NETHER_BRICK
                        : random.nextInt(7) == 0 ? Material.QUARTZ_ORE : Material.NETHERRACK;
                plan.set(isle.x + dx, isle.floor, isle.z + dz, material, 0);
            }
        }
        for (int[] lamp : new int[][] {{-3, -6}, {3, -6}, {-3, 6}, {3, 6}}) {
            int x = isle.x + lamp[0];
            int z = isle.z + lamp[1];
            plan.fill(x, isle.floor + 1, z, x, isle.floor + 2, z, Material.NETHER_FENCE, 0);
            plan.set(x, isle.floor + 3, z, Material.GLOWSTONE);
        }
    }

    /**
     * The Summit, the finish: quartz edged with chiselled quartz, a goal of gold around a beacon in its
     * middle, four pillars of quartz around it lit with glowstone.
     */
    private static void summit(CtfMaps.Plan plan, Isle isle) {
        body(plan, isle, Material.QUARTZ_BLOCK, 0, Material.SANDSTONE, 0, new Random(SEED + 5));
        top(plan, isle, Material.QUARTZ_BLOCK, 0, Material.QUARTZ_BLOCK, 1);
        plan.fill(isle.x - 2, isle.floor, isle.z - 2, isle.x + 2, isle.floor, isle.z + 2, Material.GOLD_BLOCK, 0);
        beacon(plan, isle.x, isle.floor, isle.z, Material.GOLD_BLOCK);
        for (int dx : new int[] {-(isle.halfX - 2), isle.halfX - 2}) {
            for (int dz : new int[] {-(isle.halfZ - 3), isle.halfZ - 3}) {
                int x = isle.x + dx;
                int z = isle.z + dz;
                plan.fill(x, isle.floor + 1, z, x, isle.floor + 4, z, Material.QUARTZ_BLOCK, 2);
                plan.set(x, isle.floor + 5, z, Material.GLOWSTONE);
            }
        }
    }

    // --- The points ---------------------------------------------------------------------------------

    /**
     * The points of the map: the spawn of each colour on its pad of the Gate, looking east (its bed,
     * forge and shop points there too: not used), the pads of the checkpoints, the spectators over the
     * middle of the course.
     */
    static void layout(BedwarsMap map) {
        Isle gate = ISLES[START];
        for (int i = 0; i < TEAMS.length; i++) {
            BedwarsMap.Team team = map.team(TEAMS[i]);
            MapPoint spawn = new MapPoint(PAD_X + 0.5, gate.floor + 1, PAD_Z[i] + 0.5, EAST, 0f);
            team.spawn = spawn;
            team.bed = spawn;
            team.generator = spawn;
            team.shop = spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
        List<MapPoint> checkpoints = new ArrayList<>();
        for (int i = START + 1; i < FINISH; i++) {
            checkpoints.add(checkpoint(i));
        }
        map.putSpawnChoice(CHECKPOINTS, checkpoints);
        map.setSpectators(new MapPoint(SPECTATOR_X + 0.5, SPECTATOR_Y, 0.5, EAST, 35f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }
}
