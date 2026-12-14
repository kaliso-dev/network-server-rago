package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Material;

/**
 * The map of Bridge Race (Abel, 12/12: « Bridge Race pas mal avec vie limité »; 13/12: « rajouter et
 * améliore les iles et checkpoitn en rajoutant et agrandissant les tructure pour rajouter du
 * gameplay et desp ossiblité au joueur de se boost avec les block ou d'esquiver les autres joueur,
 * prendre des raccourci »), the Rago Skyway: an original course made by the plugin the first time a
 * mode plays it (as the Rago Atlas). Six islands float over the void one after the other towards the
 * east ({@link #ISLES}), the gap between two of them wider each time ({@link #GAPS}: 10 to 26 blocks of
 * void), each island higher or lower than the one before and shifted to a side. The Gate, where the
 * players start side by side on the start slots, centred whatever their number ({@link #startSlot}),
 * the same straight 10 blocks of void before each of them; four checkpoints, each with a beacon whose
 * beam shows it from afar and the pad where the fallen come back east of it: the Grove (grass, oaks and
 * flowers), the Ruins (stone bricks and a colonnade), the Frost (snow, packed ice and its spikes) and
 * the Ember (netherrack, nether bricks and glowstone); then the Summit, of quartz around a goal of gold
 * under a beacon too, the finish. Each checkpoint has structures, each with a purpose: a high road
 * ({@link #HIGH_ROADS}) up to the height of the next island when it is higher, to bridge to it flat
 * instead of climbing with wool; a perch ({@link #PERCHES}) whose block of emerald gives an item, up its
 * steps off the way; cover (oaks, a colonnade, spikes, ramparts) to dodge between the lanes; and over
 * each gap but the first a broken span ({@link #SPANS}), stones one block wide to jump from one to the
 * next, a shortcut: fewer blocks to place, but a jump each time and nothing on its sides. The design is
 * a starting value, to confirm with Abel.
 */
final class BridgeRaceMap {

    static final String WORLD = "RagoSkyway";
    /** The kept points of the map: the pads of the checkpoints, where the fallen come back, in their order. */
    static final String CHECKPOINTS = "Checkpoints";
    /** The yaw that looks east, along the course. */
    static final float EAST = -90f;
    /** A player stands on an island up to this many blocks over its top or its tallest structure (on their own wool too). */
    static final int STANDING_ABOVE = 4;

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
        /** A player stands on it up to this many blocks over its top: its tallest structure, and {@link #STANDING_ABOVE} more. */
        final int above;

        Isle(String name, int x, int z, int floor, int halfX, int halfZ, int tallest) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.floor = floor;
            this.halfX = halfX;
            this.halfZ = halfZ;
            this.above = tallest + STANDING_ABOVE;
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

    /** The islands, west to east: the start, the four checkpoints, the finish (the last number: the height of their tallest structure). */
    static final Isle[] ISLES = {
        new Isle("the Gate", 0, 0, 64, 5, 17, 0),
        new Isle("the Grove", 25, 0, 64, 9, 17, 6),
        new Isle("the Ruins", 58, 5, 68, 9, 14, 7),
        new Isle("the Frost", 95, -6, 63, 9, 13, 8),
        new Isle("the Ember", 136, 4, 69, 9, 12, 7),
        new Isle("the Summit", 181, 0, 66, 9, 10, 0),
    };
    /** The index of the start and of the finish in {@link #ISLES}; those between are the checkpoints. */
    static final int START = 0;
    static final int FINISH = ISLES.length - 1;
    /** The blocks of void between each island and the next, along the course. */
    static final int[] GAPS = {10, 14, 18, 22, 26};
    /**
     * The least wool of the kit (bridge-race.laine): enough for the longest straight crossing, 22 blocks
     * of void and 6 up from the Frost to the Ember, with a few to spare.
     */
    static final int LEAST_WOOL = 32;

    /** The colours of the players, one each, eight at most (the order they are given in). */
    static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW, TeamColor.AQUA,
        TeamColor.WHITE, TeamColor.PINK, TeamColor.GRAY};
    /** The start slots of the Gate: on this line, all of them as far from the Grove... */
    static final int START_X = -1;
    /** ...this many blocks apart, north to south, centred on the middle of the Gate whatever their number. */
    static final int SLOT_SPACING = 4;
    /** The starting line, two rows of black and white wool along the east edge of the Gate. */
    static final int LINE_X = 4;
    /** The arch of the Gate: its two pillars this far north and south (out of the lanes of the slots)... */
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
    /** No block goes on the block of emerald of a perch either, up to this high over it: it stays free to stand on. */
    static final int BONUS_ROOM = 2;

    /** A high road: steps up from the island to a deck on its east edge, as high as the top of the next island. */
    static final class HighRoad {
        final String name;
        /** Its island, in {@link #ISLES}. */
        final int isle;
        /** Its width, north to south. */
        final int z0;
        final int z1;
        /** The deck, this long, up to the east edge of the island. */
        final int deck;
        final Material step;
        final Material stairs;
        final Material top;
        final Material post;

        HighRoad(String name, int isle, int z0, int z1, int deck, Material step, Material stairs, Material top, Material post) {
            this.name = name;
            this.isle = isle;
            this.z0 = z0;
            this.z1 = z1;
            this.deck = deck;
            this.step = step;
            this.stairs = stairs;
            this.top = top;
            this.post = post;
        }

        /** How high over the island its deck is: up to the top of the next island. */
        int rise() {
            return ISLES[isle + 1].floor - ISLES[isle].floor;
        }

        /** The first block of the deck, west to east. */
        int deckWest() {
            return ISLES[isle].east() - deck + 1;
        }

        /** The first step: one block higher each block east, up to the deck. */
        int firstStep() {
            return deckWest() - rise() + 1;
        }
    }

    /**
     * The high roads, on the two checkpoints whose next island is higher: on the Grove the Treehouse,
     * up 4 to the top of the Ruins; on the Frost the Ice Ramp, up 6 to the top of the Ember (its deck of
     * packed ice, slippery). Without them, the climb is made with wool.
     */
    static final HighRoad[] HIGH_ROADS = {
        new HighRoad("the Treehouse", 1, 4, 8, 4, Material.WOOD, Material.WOOD_STAIRS, Material.WOOD, Material.LOG),
        new HighRoad("the Ice Ramp", 3, 1, 3, 4, Material.SNOW_BLOCK, Material.QUARTZ_STAIRS, Material.PACKED_ICE,
                Material.PACKED_ICE),
    };

    /**
     * A perch: a tower of 3 by 3, a stair of single steps up its west side, and on its top a block of
     * emerald that gives its item once to each player who stands on it.
     */
    static final class Perch {
        final String name;
        final int isle;
        final int x;
        final int z;
        /** The height of its top over the island. */
        final int height;
        final Material wall;
        final Material stairs;
        /** The item of the shop it gives: a Fireball or a Bridge Egg. */
        final String item;

        Perch(String name, int isle, int x, int z, int height, Material wall, Material stairs, String item) {
            this.name = name;
            this.isle = isle;
            this.x = x;
            this.z = z;
            this.height = height;
            this.wall = wall;
            this.stairs = stairs;
            this.item = item;
        }

        /** The height of the block of emerald (the top of the tower). */
        int top() {
            return ISLES[isle].floor + height;
        }
    }

    /** The item of the shop of a Fireball (its blast: the measured knockback of the server)... */
    static final String FIREBALL = "fireball";
    /** ...and of a Bridge Egg (a line of wool under its flight). */
    static final String BRIDGE_EGG = "bridge_egg";

    /** The perches, one on each checkpoint, off the straight way: a detour for an item. */
    static final Perch[] PERCHES = {
        new Perch("the Lookout Oak", 1, 31, -10, 6, Material.LOG, Material.WOOD_STAIRS, FIREBALL),
        new Perch("the Bell Tower", 2, 63, -4, 7, Material.SMOOTH_BRICK, Material.SMOOTH_STAIRS, BRIDGE_EGG),
        new Perch("the Ice Spire", 3, 100, -15, 8, Material.PACKED_ICE, Material.QUARTZ_STAIRS, FIREBALL),
        new Perch("the Forge Tower", 4, 141, 12, 7, Material.NETHER_BRICK, Material.NETHER_BRICK_STAIRS, BRIDGE_EGG),
    };

    /**
     * A broken span over a gap: stones one block wide in a line, to jump from one to the next. A
     * shortcut: fewer blocks of wool to place than the straight bridge, but a jump over each hole
     * (two or three blocks) and nothing on its sides.
     */
    static final class Span {
        final String name;
        /** The gap it crosses: from ISLES[gap] to ISLES[gap + 1]. */
        final int gap;
        final int z;
        /** Its stones, west to east: their first and last block (counted from the first block of void of the gap) and the height of their top. */
        final int[][] stones;
        final Material top;
        final int topData;
        final Material under;

        Span(String name, int gap, int z, int[][] stones, Material top, int topData, Material under) {
            this.name = name;
            this.gap = gap;
            this.z = z;
            this.stones = stones;
            this.top = top;
            this.topData = topData;
            this.under = under;
        }

        /** The x of the first block of void of its gap. */
        int start() {
            return ISLES[gap].east() + 1;
        }
    }

    /** The spans, over each gap but the first (the start is a straight race for everyone). */
    static final Span[] SPANS = {
        new Span("the Fallen Aqueduct", 1, -6, new int[][] {{2, 3, 65}, {6, 7, 66}, {10, 11, 67}},
                Material.SMOOTH_BRICK, 1, Material.SMOOTH_BRICK),
        new Span("the Ice Floes", 2, 0, new int[][] {{2, 3, 67}, {6, 7, 66}, {10, 11, 65}, {14, 15, 64}},
                Material.PACKED_ICE, 0, Material.PACKED_ICE),
        new Span("the Cinder Steps", 3, -4, new int[][] {{2, 3, 64}, {6, 7, 65}, {10, 11, 66}, {14, 15, 67}, {18, 19, 68}},
                Material.NETHER_BRICK, 0, Material.NETHERRACK),
        new Span("the Quartz Stones", 4, 7, new int[][] {{3, 3, 68}, {7, 7, 68}, {11, 11, 67}, {15, 15, 67}, {19, 19, 66},
            {23, 23, 66}}, Material.QUARTZ_BLOCK, 1, Material.QUARTZ_BLOCK),
    };

    /** Players build up to this height: over the highest perch, enough to bridge up to it. */
    static final int BUILD_LIMIT = 84;
    /** Under this height, the void kills: well under the bodies of the islands. */
    static final int VOID_Y = 44;
    /** The spectators see the course from over its middle. */
    static final int SPECTATOR_X = 90;
    static final int SPECTATOR_Y = 104;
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
     * over its top, up to its {@link Isle#above} blocks higher (up its structures too).
     */
    static int isleAt(double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        for (int i = ISLES.length - 1; i >= 0; i--) {
            Isle isle = ISLES[i];
            if (isle.holds(bx, bz) && y >= isle.floor + 0.9 && y <= isle.floor + 1 + isle.above) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The z of a start slot, the index-th of count players: {@value #SLOT_SPACING} blocks apart, the
     * middle of them on the middle of the Gate, so that nobody starts nearer to a side than another.
     */
    static int slotZ(int index, int count) {
        int players = Math.max(1, Math.min(TEAMS.length, count));
        int at = Math.max(0, Math.min(players - 1, index));
        return SLOT_SPACING * at - SLOT_SPACING / 2 * (players - 1);
    }

    /** The start slot of the index-th of count players: on the Gate, behind the line, looking east. */
    static MapPoint startSlot(int index, int count) {
        return new MapPoint(START_X + 0.5, ISLES[START].floor + 1, slotZ(index, count) + 0.5, EAST, 0f);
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

    /** The perch whose block of emerald a player with their feet at this block stands on, or -1. */
    static int perchAt(int x, int y, int z) {
        for (int i = 0; i < PERCHES.length; i++) {
            Perch perch = PERCHES[i];
            if (x == perch.x && z == perch.z && y == perch.top() + 1) {
                return i;
            }
        }
        return -1;
    }

    /** True if (x, y, z) is just over the block of emerald of a perch: nothing goes there, it stays free. */
    static boolean overAPerch(int x, int y, int z) {
        for (Perch perch : PERCHES) {
            if (x == perch.x && z == perch.z && y > perch.top() && y <= perch.top() + BONUS_ROOM) {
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
        for (HighRoad road : HIGH_ROADS) {
            highRoad(plan, road);
        }
        for (Perch perch : PERCHES) {
            perch(plan, perch, random);
        }
        for (Span span : SPANS) {
            span(plan, span);
        }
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
     * A column of steps from the top of an island up to this height, its last block a stair that
     * goes up eastwards (stairs whose data is 0).
     */
    private static void step(CtfMaps.Plan plan, int x, int floor, int z, int height, Material step, Material stairs) {
        if (height > 1) {
            plan.fill(x, floor + 1, z, x, floor + height - 1, z, step, 0);
        }
        plan.set(x, floor + height, z, stairs, 0);
    }

    /**
     * The Gate: smooth stone bricks edged with chiselled ones, the start slots in chiselled quartz on
     * the line of the slots (for every number of players), the starting line of black and white wool
     * along its east edge, and the arch of quartz over it, glowstone at the top of its pillars.
     */
    private static void gate(CtfMaps.Plan plan, Isle isle) {
        body(plan, isle, Material.STONE, 0, Material.COBBLESTONE, 0, new Random(SEED + 1));
        top(plan, isle, Material.SMOOTH_BRICK, 0, Material.SMOOTH_BRICK, 3);
        for (int count = 1; count <= TEAMS.length; count++) {
            for (int i = 0; i < count; i++) {
                plan.set(START_X, isle.floor, slotZ(i, count), Material.QUARTZ_BLOCK, 1);
            }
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

    /**
     * The Grove: grass on dirt, tall grass and flowers; oaks on its west half, cover to dodge behind
     * (none near its west edge, where every lane of the start lands).
     */
    private static void grove(CtfMaps.Plan plan, Isle isle, Random random) {
        body(plan, isle, Material.DIRT, 0, Material.STONE, 0, random);
        top(plan, isle, Material.GRASS, 0, Material.GRASS, 0);
        for (int[] at : new int[][] {{-5, -7}, {-5, -14}, {-4, 11}, {3, 13}}) {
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
     * checkpoint and off its west edge, where everyone lands alike: on the free grass only (elsewhere, it
     * would pop off).
     */
    private static void scatter(CtfMaps.Plan plan, Isle isle, Random random, int oneIn, Material material, int data) {
        for (int dx = -isle.halfX; dx <= isle.halfX; dx++) {
            for (int dz = -isle.halfZ; dz <= isle.halfZ; dz++) {
                int x = isle.x + dx;
                int z = isle.z + dz;
                if (!isle.holds(x, z) || Math.abs(dz) <= 2 || dx < 2 - isle.halfX || random.nextInt(oneIn) != 0) {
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
     * cobblestone; the Colonnade, two rows of broken pillars along the lane of the checkpoint, some
     * joined by a lintel, cover to weave between the lanes.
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
        // the heights of the pillars of each row, every 3 blocks west to east; two of 5 side by side carry a lintel
        int[][] rows = {{3, 5, 5, 2, 4, 5}, {5, 5, 3, 5, 5, 2}};
        for (int r = 0; r < rows.length; r++) {
            int z = isle.z + (r == 0 ? -4 : 4);
            for (int p = 0; p < rows[r].length; p++) {
                int x = isle.x - 7 + 3 * p;
                int height = rows[r][p];
                plan.fill(x, isle.floor + 1, z, x, isle.floor + height, z, Material.SMOOTH_BRICK, 0);
                plan.set(x, isle.floor + height, z, Material.SMOOTH_BRICK, height > 2 ? 3 : 2);
                if (p > 0 && height == 5 && rows[r][p - 1] == 5) {
                    plan.fill(x - 3, isle.floor + 5, z, x, isle.floor + 5, z, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        scatter(plan, isle, random, 9, Material.LONG_GRASS, 1);
    }

    /**
     * The Frost: snow, packed ice here and there; the Runway, a lane of packed ice along its middle
     * (slippery: faster, and hard to stop at the edge); spikes of packed ice, cover on its sides.
     */
    private static void frost(CtfMaps.Plan plan, Isle isle, Random random) {
        body(plan, isle, Material.SNOW_BLOCK, 0, Material.PACKED_ICE, 0, random);
        for (int dx = -isle.halfX; dx <= isle.halfX; dx++) {
            for (int dz = -isle.halfZ; dz <= isle.halfZ; dz++) {
                if (!isle.holds(isle.x + dx, isle.z + dz)) {
                    continue;
                }
                boolean runway = Math.abs(dz) <= 1 && !(Math.abs(dx) <= PAD_HALF);
                plan.set(isle.x + dx, isle.floor, isle.z + dz, runway || random.nextInt(4) == 0 ? Material.PACKED_ICE
                        : Material.SNOW_BLOCK, 0);
            }
        }
        for (int[] spike : new int[][] {{-6, 9, 5}, {-5, -6, 6}, {7, -3, 4}}) {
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

    /**
     * The Ember: netherrack, a path of nether bricks along its middle, nether quartz here and there,
     * lamps of glowstone; the Cinder Pit, soul sand across the straight way east of the checkpoint
     * (slow: round it north or south); two ramparts of nether bricks, cover on its north.
     */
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
        plan.fill(isle.x + 4, isle.floor, isle.z - 2, isle.x + 7, isle.floor, isle.z + 2, Material.SOUL_SAND, 0);
        for (int[] lamp : new int[][] {{-6, -7}, {-6, 7}, {8, -8}}) {
            int x = isle.x + lamp[0];
            int z = isle.z + lamp[1];
            plan.fill(x, isle.floor + 1, z, x, isle.floor + 2, z, Material.NETHER_FENCE, 0);
            plan.set(x, isle.floor + 3, z, Material.GLOWSTONE);
        }
        plan.fill(isle.x - 4, isle.floor + 1, isle.z - 7, isle.x - 2, isle.floor + 2, isle.z - 7, Material.NETHER_BRICK, 0);
        plan.fill(isle.x + 3, isle.floor + 1, isle.z - 5, isle.x + 5, isle.floor + 2, isle.z - 5, Material.NETHER_BRICK, 0);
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

    /** A high road: its steps, one block higher each block east, then its deck up to the east edge on four posts. */
    private static void highRoad(CtfMaps.Plan plan, HighRoad road) {
        Isle isle = ISLES[road.isle];
        int rise = road.rise();
        for (int z = road.z0; z <= road.z1; z++) {
            for (int k = 1; k < rise; k++) {
                step(plan, road.firstStep() + k - 1, isle.floor, z, k, road.step, road.stairs);
            }
        }
        plan.fill(road.deckWest(), isle.floor + rise, road.z0, isle.east(), isle.floor + rise, road.z1, road.top, 0);
        for (int x : new int[] {road.deckWest(), isle.east()}) {
            for (int z : new int[] {road.z0, road.z1}) {
                plan.fill(x, isle.floor + 1, z, x, isle.floor + rise - 1, z, road.post, 0);
            }
        }
    }

    /** A perch: its tower, the steps up its west side, the block of emerald in the middle of its top. */
    private static void perch(CtfMaps.Plan plan, Perch perch, Random random) {
        Isle isle = ISLES[perch.isle];
        int top = perch.top();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = isle.floor + 1; y <= top; y++) {
                    int data = perch.wall == Material.SMOOTH_BRICK ? random.nextInt(3) : 0;
                    plan.set(perch.x + dx, y, perch.z + dz, perch.wall, data);
                }
            }
        }
        plan.set(perch.x, top, perch.z, Material.EMERALD_BLOCK);
        for (int k = 1; k < perch.height; k++) {
            step(plan, perch.x - 1 - perch.height + k, isle.floor, perch.z, k, perch.wall, perch.stairs);
        }
    }

    /** A span: each stone its top and a block under it, one block wide. */
    private static void span(CtfMaps.Plan plan, Span span) {
        for (int[] stone : span.stones) {
            plan.fill(span.start() + stone[0], stone[2], span.z, span.start() + stone[1], stone[2], span.z, span.top,
                    span.topData);
            plan.fill(span.start() + stone[0], stone[2] - 1, span.z, span.start() + stone[1], stone[2] - 1, span.z,
                    span.under, 0);
        }
    }

    // --- The points ---------------------------------------------------------------------------------

    /**
     * The points of the map: the spawn of each colour on its slot of the Gate for eight players,
     * looking east (the game puts each player on the slot of their number; its bed, forge and shop
     * points there too: not used), the pads of the checkpoints, the spectators over the middle of the
     * course.
     */
    static void layout(BedwarsMap map) {
        for (int i = 0; i < TEAMS.length; i++) {
            BedwarsMap.Team team = map.team(TEAMS[i]);
            MapPoint spawn = startSlot(i, TEAMS.length);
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
