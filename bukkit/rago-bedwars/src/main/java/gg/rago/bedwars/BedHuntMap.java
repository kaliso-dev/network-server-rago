package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;

/**
 * The map of Bed Hunt (Abel, 12/12: « Un mod dans une map type survie, on doit cache notre lit dans
 * la map et tuer l'adversaire et casserr son lit sauf qu'il n'y a pas de bridhe ou de bloc et peu
 * cacher notre lit dans tout la map »): the Rago Wilds, an original valley of a survival world, made
 * by the plugin the first time a mode plays it (as the maps of Tower Fast and the Battle Royale). No
 * void to fall into and no block to place: every place is reached on foot, by the slopes, the
 * ladders and the stairs (the slope of the ground is one block at most between two columns), and
 * mountains close the valley all around, their cliff too high to climb ({@link #CLIFF}), nothing
 * high enough to jump onto it within {@link #TALL_WITHIN} blocks of the middle.
 *
 * <ul>
 *   <li>in the middle, <b>the Great Oak</b>: its trunk hollow, a ladder in it up to a treehouse in
 *       its leaves;</li>
 *   <li>the camps of the teams, a tent of their colour by a fire: red in the west, blue in the east;</li>
 *   <li>north, <b>the Crag</b>, a hill of rock: a cave from its south foot down to an old mine under it,
 *       a grotto in the dark beside the mine, a way out on its east side;</li>
 *   <li>south, <b>the Village</b>: three houses and a bell tower round a well;</li>
 *   <li>south-west, <b>the Lake</b>, its islet and its dock, fed by <b>the River</b> from the north
 *       mountains, a bridge where the trail of the red camp crosses it;</li>
 *   <li>north-west, a birch wood round <b>the Hunter's Cabin</b> and its attic; north-east, a wood of
 *       spruces round <b>the Old Watchtower</b>; south-east, <b>the Farm</b>: a red barn and its loft,
 *       a windmill, a field of pumpkins and melons.</li>
 * </ul>
 *
 * <p>The game puts the loot chests: {@link #CHESTS} (tier 1) in the tents, the houses, the barn, the
 * windmill, by the lake and in the grotto; the diamonds of the map (tier 2) at the tops and in the
 * depths: the treehouse, the summit of the Crag, the mine, the watchtower, the bell tower, the
 * attic. Made with a fixed seed: the same map each time. The design is a starting value, to confirm
 * with Abel.
 *
 * <p>In a game, the players break the ground, the rock and the trees of the valley, not its buildings
 * nor its camps; the game puts ore outcrops, buried chests and more workbenches on its open ground,
 * for that game only ({@link Survey}): the blocks of the map stay the same.
 */
final class BedHuntMap {

    static final String WORLD = "RagoWilds";
    /** The points of the loot chests of tier 1 (those of tier 2 are the diamonds of the map). */
    static final String CHESTS = "Chests";
    /** The level of the lake and the river: the top of their water. The ground of the valley is over it. */
    static final int FLOOR = 64;
    static final int WATER = FLOOR + 1;
    /** The flat ground of the camps, the village and the farm. */
    static final int FLAT = FLOOR + 2;
    /** The beds go within this distance of the middle: in the valley, never on its mountains. */
    static final int VALLEY = 48;
    /** The middle of the valley, round the Great Oak, from this far to this far from its middle: exposed. */
    static final int MIDDLE_FROM = 10;
    static final int MIDDLE_TO = 18;
    /** The foot of the mountains is about this far from the middle (a little more or less with the angle)... */
    static final int RIM = 51;
    /** ...their cliff this high there at least (the valley is never higher than FLOOR + 4 near them)... */
    static final int CLIFF = FLOOR + 12;
    /** ...and they go this far out. */
    static final int RIM_WIDTH = 10;
    /** Nothing a player can climb (a tree, a building) farther than this from the middle: no way up the cliff. */
    static final int TALL_WITHIN = 42;
    /** The camps of the teams: red in the west, blue in the east, this far from the middle. */
    static final int CAMP_X = 40;
    /** Nobody places a block in Bed Hunt; the limit only keeps the spectators' world tidy. */
    static final int BUILD_LIMIT = FLOOR + 40;
    /** Under this height, the void kills (nobody gets there: the ground is whole). */
    static final int VOID_Y = FLOOR - 30;
    static final int SPECTATORS_Y = FLOOR + 36;

    /** The Great Oak, in the middle: its trunk this high, its treehouse over it. */
    static final int TRUNK = 11;
    /** The Crag: a hill of rock this far round its middle, its summit this high over the valley. */
    static final int CRAG_X = 4;
    static final int CRAG_Z = -29;
    static final int CRAG_RADIUS = 17;
    static final int CRAG_HEIGHT = 13;
    /** The heights of the Crag: its ground this high at least, seen from all over the valley. */
    static final int HEIGHTS_Y = FLOOR + 10;
    static final int VILLAGE_X = 2;
    static final int VILLAGE_Z = 33;
    static final int VILLAGE_RADIUS = 14;
    static final int LAKE_X = -22;
    static final int LAKE_Z = 18;
    static final int LAKE_RX = 11;
    static final int LAKE_RZ = 8;
    static final int ISLET_X = -25;
    static final int ISLET_Z = 19;
    static final double ISLET_RADIUS = 2.6;
    static final int DOCK_Z = 18;
    static final int CABIN_X = -30;
    static final int CABIN_Z = -26;
    static final int TOWER_X = 32;
    static final int TOWER_Z = -14;
    static final int FARM_X = 26;
    static final int FARM_Z = 20;
    static final int FARM_RADIUS = 14;
    /** The river, from the north mountains to the lake. */
    static final int[][] RIVER = {{-14, -52}, {-19, -38}, {-15, -24}, {-17, -11}, {-20, 0}, {-21, 11}};
    /** The cave of the Crag, as {x, floor, z}: from the mine south to the foot of the hill, east to its side, west to the grotto. */
    static final int[][] CAVE_SOUTH = {{5, FLOOR, -28}, {4, FLOOR + 1, -24}, {4, FLOOR + 2, -21}, {3, FLOOR + 3, -18},
        {3, FLOOR + 4, -15}, {3, FLOOR + 4, -10}};
    static final int[][] CAVE_EAST = {{9, FLOOR, -30}, {12, FLOOR + 1, -29}, {15, FLOOR + 2, -27}, {18, FLOOR + 3, -25},
        {21, FLOOR + 4, -23}, {25, FLOOR + 4, -20}};
    static final int[][] CAVE_WEST = {{1, FLOOR, -32}, {-1, FLOOR, -34}, {-3, FLOOR, -36}};
    /** The old mine under the Crag: its room (floor FLOOR), and the grotto beside it. */
    static final int MINE_X1 = 1;
    static final int MINE_X2 = 9;
    static final int MINE_Z1 = -33;
    static final int MINE_Z2 = -27;
    static final int GROTTO_X = -3;
    static final int GROTTO_Z = -37;
    static final double GROTTO_RADIUS = 2.6;

    /** The seed of the map: the same map each time it is made. */
    private static final long SEED = 1213L;
    private static final int EDGE = RIM + RIM_WIDTH + 4;
    private static final int SIZE = 2 * EDGE + 1;
    private static final int NONE = Integer.MIN_VALUE;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** The flowers of the grass (poppy, azure bluet, red tulip, white tulip, oxeye daisy). */
    private static final int[] FLOWERS = {0, 3, 4, 6, 8};
    private static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private BedHuntMap() {
    }

    /** -1 for the red team, in the west; 1 for the blue one, in the east. */
    static int side(TeamColor color) {
        return color == TeamColor.RED ? -1 : 1;
    }

    /** Where a team starts: in front of its tent, looking at the middle. */
    static MapPoint spawn(int side) {
        return new MapPoint(side * (CAMP_X - 2) + 0.5, FLAT + 1, 0.5, side < 0 ? -90f : 90f, 0f);
    }

    /** The bed of a team that did not hide it in time: in its tent, its foot on this block, its head the way of the yaw (out). */
    static MapPoint campBed(int side) {
        return new MapPoint(side * (CAMP_X + 2), FLAT + 1, 0, side < 0 ? 90f : -90f, 0f);
    }

    /** True within the valley, where a bed may go and a block be broken: not on the mountains around it. */
    static boolean inValley(double x, double z) {
        return x * x + z * z <= VALLEY * VALLEY;
    }

    /** The blocks of the map. */
    static CtfMaps.Plan plan() {
        return design().d.plan;
    }

    /** The points of the map: the camps of the two teams (their spawn and the bed of a team that did not hide it), the chests. */
    static void layout(BedwarsMap map) {
        Wilds wilds = design();
        survey = new Survey(wilds);
        for (TeamColor color : TEAMS) {
            int side = side(color);
            BedwarsMap.Team team = map.team(color);
            team.spawn = spawn(side);
            team.bed = campBed(side);
            team.generator = team.spawn;
            team.shop = team.spawn;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.diamonds().addAll(wilds.d.diamonds);
        map.emeralds().clear();
        map.putSpawnChoice(CHESTS, wilds.d.chests);
        map.setSpectators(new MapPoint(0.5, SPECTATORS_Y, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }

    /** The map, the same each time: its ground, then its blocks and the points of its chests. */
    static Wilds design() {
        Wilds wilds = new Wilds();
        wilds.build();
        return wilds;
    }

    /** What a game needs of the map: worked out at the layout of the map, else at the start of the server (away from its thread). */
    private static volatile Survey survey;

    /** What a game needs of the map: worked out at the layout of the map, else now. */
    static Survey survey() {
        Survey known = survey;
        if (known == null) {
            known = new Survey(design());
            survey = known;
        }
        return known;
    }

    /** True round the Great Oak, in the middle of the valley, where every trail meets: exposed. */
    static boolean inMiddle(int x, int z) {
        int square = x * x + z * z;
        return square >= MIDDLE_FROM * MIDDLE_FROM && square <= MIDDLE_TO * MIDDLE_TO;
    }

    /** True high on the Crag, seen from all over the valley: exposed. */
    static boolean onHeights(int x, int y, int z) {
        return Math.hypot(x - CRAG_X, z - CRAG_Z) < CRAG_RADIUS && y >= HEIGHTS_Y;
    }

    /** True for an exposed place, where the best of the ore and the loot lies: the middle, the heights of the Crag. */
    static boolean exposed(int x, int y, int z) {
        return inMiddle(x, z) || onHeights(x, y, z);
    }

    /**
     * What a game of Bed Hunt needs of the map, worked out once from its plan: the columns nobody
     * breaks (the buildings and the camps, and round them), how deep each column goes (nobody digs
     * through to the void, nor under the ground of the next column), the open ground where the game
     * puts its ore outcrops, its buried chests and its workbenches for one game.
     */
    static final class Survey {
        /** The farthest from the middle a spot of the open ground is: well inside the valley. */
        static final int REACH = VALLEY - 4;
        /** The tops of the ground a spot of the open ground may have. */
        private static final Set<Material> GROUND = EnumSet.of(Material.GRASS, Material.DIRT, Material.STONE,
                Material.COBBLESTONE, Material.MOSSY_COBBLESTONE);
        /** What may grow on a spot of the open ground: it goes where the game puts something. */
        static final Set<Material> PLANTS = EnumSet.of(Material.LONG_GRASS, Material.YELLOW_FLOWER, Material.RED_ROSE,
                Material.DOUBLE_PLANT, Material.DEAD_BUSH, Material.BROWN_MUSHROOM, Material.RED_MUSHROOM);
        /**
         * The landmarks a workbench of the game goes by (x, z): the Great Oak, the mouth of the cave,
         * the farm, the lake, the watchtower (the camps, the village and the cabin have theirs).
         */
        static final int[][] LANDMARKS = {{0, 0}, {CAVE_SOUTH[CAVE_SOUTH.length - 1][0], CAVE_SOUTH[CAVE_SOUTH.length - 1][2]},
            {FARM_X, FARM_Z}, {LAKE_X, LAKE_Z}, {TOWER_X, TOWER_Z}};

        private final boolean[][] kept = new boolean[SIZE][SIZE];
        /** The lowest block of each column (NONE: no block). */
        private final int[][] bottom = new int[SIZE][SIZE];
        /** The top of the ground of each column of the open ground, NONE for the others. */
        private final int[][] open = new int[SIZE][SIZE];
        /**
         * The open ground, {x, top, z}: in the valley, off the buildings, the camps, the trails and
         * the water, grass, earth or rock with nothing on it but plants, three blocks of room over
         * it, a step of one block at most to its neighbours.
         */
        final List<int[]> ground = new ArrayList<>();
        /** The middles of the outcrops that fit, {x, top, z}: open, three of its sides at least open, a block higher or lower at most. */
        final List<int[]> outcrops = new ArrayList<>();
        /** The blocks of the workbenches of the game, {x, y, z}: on the open ground nearest to each landmark. */
        final List<int[]> benches = new ArrayList<>();

        Survey(Wilds wilds) {
            for (int[] row : bottom) {
                Arrays.fill(row, NONE);
            }
            for (int[] row : open) {
                Arrays.fill(row, NONE);
            }
            for (long key : wilds.d.plan.blocks.keySet()) {
                int x = Instance.xOf(key);
                int z = Instance.zOf(key);
                if (Wilds.in(x, z)) {
                    int y = Instance.yOf(key);
                    int was = bottom[x + EDGE][z + EDGE];
                    bottom[x + EDGE][z + EDGE] = was == NONE ? y : Math.min(was, y);
                }
            }
            for (int x = -EDGE; x <= EDGE; x++) {
                for (int z = -EDGE; z <= EDGE; z++) {
                    kept[x + EDGE][z + EDGE] = wilds.kept(x, z);
                    if (isOpen(wilds, x, z)) {
                        open[x + EDGE][z + EDGE] = wilds.top(x, z);
                        ground.add(new int[] {x, wilds.top(x, z), z});
                    }
                }
            }
            for (int[] spot : ground) {
                if (sides(spot[0], spot[1], spot[2]).size() >= 3) {
                    outcrops.add(spot);
                }
            }
            for (int[] landmark : LANDMARKS) {
                int[] best = null;
                double nearest = Double.MAX_VALUE;
                for (int[] spot : ground) {
                    double distance = Math.hypot(spot[0] - landmark[0], spot[2] - landmark[1]);
                    if (distance < nearest) {
                        nearest = distance;
                        best = spot;
                    }
                }
                if (best != null) {
                    benches.add(new int[] {best[0], best[1] + 1, best[2]});
                }
            }
        }

        private static boolean isOpen(Wilds wilds, int x, int z) {
            if (x * x + z * z > REACH * REACH || !wilds.valley(x, z) || wilds.taken(x, z) || wilds.water(x, z)
                    || wilds.nearWater(x, z, 2) || wilds.steepness(x, z) > 1) {
                return false;
            }
            int top = wilds.top(x, z);
            CtfMaps.Piece surface = wilds.d.plan.at(x, top, z);
            if (surface == null || !GROUND.contains(surface.material)) {
                return false;
            }
            for (int y = top + 1; y <= top + 3; y++) {
                CtfMaps.Piece over = wilds.d.plan.at(x, y, z);
                if (over != null && !PLANTS.contains(over.material)) {
                    return false;
                }
            }
            return true;
        }

        /** The open sides of an outcrop's middle (x, top, z), each {x, its top, z}: a block higher or lower at most. */
        List<int[]> sides(int x, int top, int z) {
            List<int[]> sides = new ArrayList<>();
            for (int[] side : SIDES) {
                int other = open(x + side[0], z + side[1]);
                if (other != NONE && Math.abs(other - top) <= 1) {
                    sides.add(new int[] {x + side[0], other, z + side[1]});
                }
            }
            return sides;
        }

        /** The top of the open ground at (x, z), NONE where it is not open. */
        int open(int x, int z) {
            return Wilds.in(x, z) ? open[x + EDGE][z + EDGE] : NONE;
        }

        /** True for a column of a building or a camp, or round one, or out of the map: nobody breaks anything there. */
        boolean kept(int x, int z) {
            return !Wilds.in(x, z) || kept[x + EDGE][z + EDGE];
        }

        /**
         * True if the block at (x, y, z) may go and leave the valley whole: a block of its column
         * stays under it, and the next columns go as deep, so that no hole opens onto the void, nor
         * under the ground of a next column (the air under the map).
         */
        boolean holds(int x, int y, int z) {
            if (!Wilds.in(x, z) || bottom[x + EDGE][z + EDGE] == NONE || y <= bottom[x + EDGE][z + EDGE]) {
                return false;
            }
            for (int[] side : SIDES) {
                int sx = x + side[0];
                int sz = z + side[1];
                if (!Wilds.in(sx, sz) || bottom[sx + EDGE][sz + EDGE] == NONE || y < bottom[sx + EDGE][sz + EDGE]) {
                    return false;
                }
            }
            return true;
        }
    }

    /** The making of the map: the heights of its ground first, then its blocks. */
    static final class Wilds {
        final BattleRoyaleMap.Design d = new BattleRoyaleMap.Design();
        /** The top of the ground of each column (under the water in the lake and the river); NONE out of the map. */
        private final int[][] top = new int[SIZE][SIZE];
        /** The columns of the mountains round the valley. */
        private final boolean[][] rim = new boolean[SIZE][SIZE];
        /** The columns of the lake and the river: water from over their ground up to WATER. */
        private final boolean[][] water = new boolean[SIZE][SIZE];
        private final boolean[][] lake = new boolean[SIZE][SIZE];
        /** The columns of a building, a camp, a trail or a cave's mouth, and round them: no tree there. */
        private final boolean[][] taken = new boolean[SIZE][SIZE];
        /**
         * The columns of a building or a camp, and round them: nobody breaks a block there in a game
         * (not the trails, not the cave). Kept apart from the blocks: the map stays as it is.
         */
        private final boolean[][] kept = new boolean[SIZE][SIZE];
        /** The trails (1, of beaten earth) and the paths of the village (2, of gravel). */
        private final byte[][] path = new byte[SIZE][SIZE];
        private final List<int[]> trunks = new ArrayList<>();
        private final Random random = new Random(SEED);
        private final double[] phase = new double[12];

        Wilds() {
            for (int i = 0; i < phase.length; i++) {
                phase[i] = random.nextDouble() * 2 * Math.PI;
            }
            for (int[] row : top) {
                Arrays.fill(row, NONE);
            }
        }

        static boolean in(int x, int z) {
            return Math.abs(x) <= EDGE && Math.abs(z) <= EDGE;
        }

        /** The top of the ground at (x, z), NONE out of the map. */
        int top(int x, int z) {
            return in(x, z) ? top[x + EDGE][z + EDGE] : NONE;
        }

        private void setTop(int x, int z, int height) {
            top[x + EDGE][z + EDGE] = height;
        }

        boolean rim(int x, int z) {
            return in(x, z) && rim[x + EDGE][z + EDGE];
        }

        boolean water(int x, int z) {
            return in(x, z) && water[x + EDGE][z + EDGE];
        }

        private boolean lake(int x, int z) {
            return in(x, z) && lake[x + EDGE][z + EDGE];
        }

        /** True for a column of the valley: in the map, not of the mountains. */
        boolean valley(int x, int z) {
            return top(x, z) != NONE && !rim(x, z);
        }

        private boolean taken(int x, int z) {
            return !in(x, z) || taken[x + EDGE][z + EDGE];
        }

        private int path(int x, int z) {
            return in(x, z) ? path[x + EDGE][z + EDGE] : 0;
        }

        /** The columns of a building, a camp, and round them: no tree there, nothing broken there in a game. */
        private void take(int x1, int z1, int x2, int z2) {
            take(x1, z1, x2, z2, true);
        }

        private void take(int x1, int z1, int x2, int z2, boolean keep) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    if (in(x, z)) {
                        taken[x + EDGE][z + EDGE] = true;
                        kept[x + EDGE][z + EDGE] |= keep;
                    }
                }
            }
        }

        /** True for a column of a building or a camp, or round one: nothing of it is broken in a game. */
        boolean kept(int x, int z) {
            return !in(x, z) || kept[x + EDGE][z + EDGE];
        }

        /** The height where a player walks at (x, z): on the ground, or swimming at the top of the water. */
        int walk(int x, int z) {
            return water(x, z) ? WATER : top(x, z);
        }

        void build() {
            heights();
            crag();
            flatten(0, 0, 3, 6, FLOOR + 4);
            for (int side = -1; side <= 1; side += 2) {
                flatten(side * CAMP_X, 0, 7, 4, FLAT);
            }
            flatten(VILLAGE_X, VILLAGE_Z, VILLAGE_RADIUS, 6, FLAT);
            flatten(FARM_X, FARM_Z, FARM_RADIUS, 5, FLAT);
            flatten(CABIN_X, CABIN_Z, 5, 4, top(CABIN_X, CABIN_Z));
            flatten(TOWER_X, TOWER_Z, 4, 3, top(TOWER_X, TOWER_Z));
            lake();
            river();
            erode();
            trails();
            columns();
            caves();
            summit();
            camps();
            greatOak();
            village();
            cabin();
            watchtower();
            farm();
            lakeside();
            bridge();
            woods();
            rocks();
            plants();
            settle();
        }

        // --- The ground ------------------------------------------------------------------------------

        /** The rolling ground of the valley, the mountains round it. */
        private void heights() {
            for (int x = -EDGE; x <= EDGE; x++) {
                for (int z = -EDGE; z <= EDGE; z++) {
                    double r = Math.sqrt(x * x + z * z);
                    double foot = rimFoot(x, z);
                    if (r < foot) {
                        int height = FLOOR + 3 + (int) Math.round(rolling(x, z));
                        if (r > foot - 6) {
                            // low near the mountains: their cliff stays high over it
                            height = Math.min(height, FLOOR + 4);
                        }
                        setTop(x, z, Math.max(FLOOR + 1, Math.min(FLOOR + 7, height)));
                    } else if (r <= foot + RIM_WIDTH) {
                        rim[x + EDGE][z + EDGE] = true;
                        setTop(x, z, mountain(x, z, r - foot));
                    }
                }
            }
        }

        /** How far from the middle the mountains start at this angle. */
        private double rimFoot(int x, int z) {
            double a = Math.atan2(z, x);
            return RIM + 1.2 * Math.sin(3 * a + phase[4]) + 0.8 * Math.sin(7 * a + phase[5]);
        }

        /** The height of the mountains this far out of their foot: a cliff, up to a crest, down outside. */
        private int mountain(int x, int z, double out) {
            double a = Math.atan2(z, x);
            double crest = 5 + 1.5 * Math.sin(4 * a + phase[6]);
            double peak = FLOOR + 20 + 3 * Math.sin(5 * a + phase[7]) + 2 * Math.sin(11 * a + phase[8])
                    + 1.2 * Math.sin(x / 3.0 + phase[9]) * Math.cos(z / 3.4 + phase[10]);
            double height = out <= crest ? CLIFF + (peak - CLIFF) * Math.pow(out / crest, 0.6) : peak - (out - crest) * 2.2;
            return (int) Math.round(Math.max(height, out <= crest ? CLIFF : FLOOR + 4));
        }

        private double rolling(int x, int z) {
            return 1.4 * Math.sin(x / 9.0 + phase[0]) * Math.cos(z / 11.0 + phase[1]) + Math.sin((x + z) / 7.5 + phase[2])
                    + 0.7 * Math.sin((x - 2 * z) / 13.0 + phase[3]);
        }

        /** The Crag: a hill, rougher toward its summit. */
        private void crag() {
            for (int x = CRAG_X - CRAG_RADIUS; x <= CRAG_X + CRAG_RADIUS; x++) {
                for (int z = CRAG_Z - CRAG_RADIUS; z <= CRAG_Z + CRAG_RADIUS; z++) {
                    double d = Math.hypot(x - CRAG_X, z - CRAG_Z);
                    if (d >= CRAG_RADIUS || !valley(x, z)) {
                        continue;
                    }
                    double t = 1 - d / CRAG_RADIUS;
                    double rock = 1.2 * Math.sin(x / 3.1 + phase[9]) * Math.cos(z / 2.7 + phase[10]);
                    int height = FLOOR + 3 + (int) Math.round(CRAG_HEIGHT * Math.pow(t, 1.1) + rock * t);
                    setTop(x, z, Math.max(top(x, z), height));
                }
            }
        }

        /** The ground at this height round (cx, cz), blending back into the land around over the fade. */
        private void flatten(int cx, int cz, int radius, int fade, int height) {
            int reach = radius + fade;
            for (int x = cx - reach; x <= cx + reach; x++) {
                for (int z = cz - reach; z <= cz + reach; z++) {
                    if (!valley(x, z)) {
                        continue;
                    }
                    double d = Math.hypot(x - cx, z - cz);
                    double weight = d <= radius ? 1 : d >= reach ? 0 : 1 - (d - radius) / fade;
                    if (weight > 0) {
                        setTop(x, z, (int) Math.round(top(x, z) + (height - top(x, z)) * weight));
                    }
                }
            }
        }

        /** The lake: one to three blocks of water, a shore level with it, the islet. */
        private void lake() {
            for (int x = LAKE_X - 2 * LAKE_RX; x <= LAKE_X + 2 * LAKE_RX; x++) {
                for (int z = LAKE_Z - 2 * LAKE_RZ; z <= LAKE_Z + 2 * LAKE_RZ; z++) {
                    if (!valley(x, z)) {
                        continue;
                    }
                    double e = lakeDistance(x, z);
                    double islet = Math.hypot(x - ISLET_X, z - ISLET_Z);
                    if (islet <= ISLET_RADIUS) {
                        setTop(x, z, islet <= ISLET_RADIUS - 1 ? WATER + 1 : WATER);
                    } else if (e < 1) {
                        water[x + EDGE][z + EDGE] = true;
                        lake[x + EDGE][z + EDGE] = true;
                        setTop(x, z, WATER - 1 - (int) Math.round(2.2 * (1 - e)));
                    } else if (e < 1.4) {
                        setTop(x, z, WATER);
                    } else if (e < 2) {
                        double weight = (2 - e) / 0.6;
                        setTop(x, z, (int) Math.round(top(x, z) + (WATER + 1 - top(x, z)) * weight));
                    }
                }
            }
        }

        /** How far (x, z) is from the middle of the lake, 1 on its edge. */
        private double lakeDistance(int x, int z) {
            double a = Math.atan2(z - LAKE_Z, x - LAKE_X);
            double wobble = 1 + 0.12 * Math.sin(3 * a + phase[11]) + 0.08 * Math.sin(5 * a + phase[2]);
            double dx = (x - LAKE_X) / (LAKE_RX * wobble);
            double dz = (z - LAKE_Z) / (LAKE_RZ * wobble);
            return Math.sqrt(dx * dx + dz * dz);
        }

        /** The river: two blocks of water, three wide, its banks level with it. */
        private void river() {
            for (int x = -EDGE; x <= EDGE; x++) {
                for (int z = -EDGE; z <= EDGE; z++) {
                    if (!valley(x, z) || lake(x, z) || Math.hypot(x - ISLET_X, z - ISLET_Z) <= ISLET_RADIUS) {
                        continue;
                    }
                    double s = riverDistance(x, z);
                    if (s <= 1.3) {
                        water[x + EDGE][z + EDGE] = true;
                        setTop(x, z, WATER - 2);
                    } else if (s <= 2.6) {
                        setTop(x, z, Math.min(top(x, z), WATER));
                    } else if (s <= 5.5) {
                        double weight = (5.5 - s) / 2.9;
                        setTop(x, z, (int) Math.round(top(x, z) + (WATER + 1 - top(x, z)) * weight));
                    }
                }
            }
        }

        static double riverDistance(int x, int z) {
            double best = Double.MAX_VALUE;
            for (int i = 0; i + 1 < RIVER.length; i++) {
                best = Math.min(best, segmentDistance(x, z, RIVER[i][0], RIVER[i][1], RIVER[i + 1][0], RIVER[i + 1][1]));
            }
            return best;
        }

        static double segmentDistance(double px, double pz, double ax, double az, double bx, double bz) {
            double dx = bx - ax;
            double dz = bz - az;
            double t = ((px - ax) * dx + (pz - az) * dz) / (dx * dx + dz * dz);
            t = Math.max(0, Math.min(1, t));
            return Math.hypot(px - (ax + t * dx), pz - (az + t * dz));
        }

        /**
         * No step of more than one block between two columns of the valley: a column higher than
         * that over a neighbour comes down (the water counts as its top, where one swims out).
         */
        private void erode() {
            boolean changed = true;
            for (int pass = 0; changed && pass < 60; pass++) {
                changed = false;
                for (int x = -EDGE; x <= EDGE; x++) {
                    for (int z = -EDGE; z <= EDGE; z++) {
                        if (!valley(x, z) || water(x, z)) {
                            continue;
                        }
                        int low = Integer.MAX_VALUE;
                        for (int[] side : SIDES) {
                            if (valley(x + side[0], z + side[1])) {
                                low = Math.min(low, walk(x + side[0], z + side[1]));
                            }
                        }
                        if (low != Integer.MAX_VALUE && top(x, z) > low + 1) {
                            setTop(x, z, low + 1);
                            changed = true;
                        }
                    }
                }
            }
        }

        /** The trails of beaten earth from the camps and the Great Oak, the paths of gravel of the village. */
        private void trails() {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 4; i <= CAMP_X - 3; i++) {
                    int x = side * i;
                    int z = (int) Math.round(1.5 * Math.sin(x / 7.0));
                    mark(x, z, 1);
                    mark(x, z + 1, 1);
                }
            }
            for (int z = 4; z <= VILLAGE_Z - 13; z++) {
                int x = (int) Math.round(1 + Math.sin(z / 5.0));
                mark(x, z, 1);
                mark(x + 1, z, 1);
            }
            for (int z = -4; z >= -13; z--) {
                int x = 2 + (int) Math.round(Math.sin(z / 4.0));
                mark(x, z, 1);
                mark(x + 1, z, 1);
            }
            for (int i = -13; i <= 13; i++) {
                for (int w = -1; w <= 1; w++) {
                    mark(VILLAGE_X + i, VILLAGE_Z + w, 2);
                    if (i <= 10) {
                        mark(VILLAGE_X + w, VILLAGE_Z + i, 2);
                    }
                }
            }
        }

        private void mark(int x, int z, int kind) {
            if (valley(x, z) && !water(x, z) && Math.max(Math.abs(x), Math.abs(z)) > 2) {
                path[x + EDGE][z + EDGE] = (byte) kind;
                taken[x + EDGE][z + EDGE] = true;
            }
        }

        // --- The blocks of the ground ------------------------------------------------------------

        /** Each column: its top, three blocks under it, then rock down to under its lowest neighbour; the water of the lake, the river. */
        private void columns() {
            for (int x = -EDGE; x <= EDGE; x++) {
                for (int z = -EDGE; z <= EDGE; z++) {
                    int height = top(x, z);
                    if (height == NONE) {
                        continue;
                    }
                    int low = height;
                    for (int[] side : SIDES) {
                        int other = top(x + side[0], z + side[1]);
                        low = Math.min(low, other == NONE ? FLOOR - 4 : other);
                    }
                    column(x, z, height, Math.max(FLOOR - 8, low - 3));
                    if (water(x, z)) {
                        for (int y = height + 1; y <= WATER; y++) {
                            d.set(x, y, z, Material.STATIONARY_WATER);
                        }
                    }
                }
            }
        }

        private void column(int x, int z, int height, int bottom) {
            Material surface = Material.GRASS;
            int data = 0;
            Material under = Material.DIRT;
            int steep = steepness(x, z);
            double roll = random.nextDouble();
            if (water(x, z)) {
                boolean deep = WATER - height > 1;
                if (!deep) {
                    surface = Material.SAND;
                } else if (lake(x, z)) {
                    surface = roll < 0.2 ? Material.CLAY : roll < 0.5 ? Material.GRAVEL : Material.DIRT;
                } else {
                    surface = roll < 0.6 ? Material.GRAVEL : Material.SAND;
                }
                under = surface == Material.SAND ? Material.SANDSTONE : Material.DIRT;
            } else if (rim(x, z)) {
                if (height >= FLOOR + 23) {
                    surface = Material.SNOW_BLOCK;
                    under = Material.STONE;
                } else if (steep >= 2) {
                    surface = Material.STONE;
                    data = roll < 0.25 ? 5 : 0;
                    under = Material.STONE;
                }
            } else if (height <= WATER && nearWater(x, z, 2)) {
                boolean byLake = nearLake(x, z, 3);
                surface = byLake || roll < 0.4 ? Material.SAND : Material.GRAVEL;
                under = surface == Material.SAND ? Material.SANDSTONE : Material.STONE;
            } else if (path(x, z) == 2) {
                surface = Material.GRAVEL;
                under = Material.STONE;
            } else if (path(x, z) == 1) {
                surface = roll < 0.25 ? Material.GRAVEL : Material.DIRT;
                data = surface == Material.DIRT ? 1 : 0;
            } else if (Math.hypot(x - CRAG_X, z - CRAG_Z) < CRAG_RADIUS
                    && (height >= FLOOR + 11 || steep >= 2 || (height >= FLOOR + 7 && roll < 0.35))) {
                surface = rock(roll);
                data = surface == Material.STONE && roll < 0.1 ? 5 : 0;
                under = Material.STONE;
            } else if (inSpruceWood(x, z)) {
                if (roll < 0.3) {
                    surface = Material.DIRT;
                    data = 2;
                } else if (roll < 0.4) {
                    surface = Material.DIRT;
                    data = 1;
                }
            }
            for (int y = bottom; y <= height; y++) {
                int depth = height - y;
                if (depth == 0) {
                    d.set(x, y, z, surface, data);
                } else if (depth <= 3 && under != Material.STONE) {
                    d.set(x, y, z, under, 0);
                } else {
                    deepRock(x, y, z);
                }
            }
        }

        /** The rock of the hill and the cliffs at their surface: stone, cobblestone, mossy, gravel. */
        private Material rock(double roll) {
            return roll < 0.55 ? Material.STONE : roll < 0.75 ? Material.COBBLESTONE : roll < 0.9 ? Material.MOSSY_COBBLESTONE
                    : Material.GRAVEL;
        }

        /** Rock under the ground, seen in the cliffs and the cave: stone with andesite, cobblestone and a few ores. */
        private void deepRock(int x, int y, int z) {
            int roll = random.nextInt(100);
            if (roll < 18) {
                d.set(x, y, z, Material.STONE, 5);
            } else if (roll < 24) {
                d.set(x, y, z, Material.COBBLESTONE);
            } else if (roll < 27) {
                d.set(x, y, z, Material.COAL_ORE);
            } else if (roll < 28) {
                d.set(x, y, z, Material.IRON_ORE);
            } else {
                d.set(x, y, z, Material.STONE);
            }
        }

        /** The greatest step between this column and its neighbours. */
        private int steepness(int x, int z) {
            int steep = 0;
            for (int[] side : SIDES) {
                int other = top(x + side[0], z + side[1]);
                if (other != NONE) {
                    steep = Math.max(steep, Math.abs(other - top(x, z)));
                }
            }
            return steep;
        }

        private boolean nearWater(int x, int z, int reach) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (water(x + dx, z + dz)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean nearLake(int x, int z, int reach) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (lake(x + dx, z + dz)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static boolean inSpruceWood(int x, int z) {
            return x >= 15 && z <= -4 && z >= -42;
        }

        private static boolean inBirchWood(int x, int z) {
            return Math.hypot(x - CABIN_X, z - CABIN_Z) <= 15;
        }

        /** Tall grass grows thick there: the meadow east of the Great Oak, the one between the lake and the village. */
        private static boolean inMeadow(int x, int z) {
            return Math.hypot(x - 16, z - 6) <= 8 || Math.hypot(x + 9, z - 28) <= 6;
        }

        // --- The cave of the Crag -----------------------------------------------------------------------

        /**
         * The cave: the rock round its tunnels made whole first (even under the thin ground of the
         * valley), then the tunnels dug, three wide and three high, each until it comes out of the
         * ground; the old mine and the grotto.
         */
        private void caves() {
            List<int[]> samples = new ArrayList<>();
            for (int[][] tunnel : new int[][][] {CAVE_SOUTH, CAVE_EAST, CAVE_WEST}) {
                samples.addAll(samples(tunnel));
            }
            for (int[] at : samples) {
                solidify(at[0] - 3, at[1] - 2, at[2] - 3, at[0] + 3, at[1] + 5, at[2] + 3);
            }
            solidify(MINE_X1 - 2, FLOOR - 2, MINE_Z1 - 2, MINE_X2 + 2, FLOOR + 6, MINE_Z2 + 2);
            int reach = (int) Math.ceil(GROTTO_RADIUS) + 2;
            solidify(GROTTO_X - reach, FLOOR - 2, GROTTO_Z - reach, GROTTO_X + reach, FLOOR + 6, GROTTO_Z + reach);
            for (int[][] tunnel : new int[][][] {CAVE_SOUTH, CAVE_EAST, CAVE_WEST}) {
                for (int[] at : samples(tunnel)) {
                    boolean mouth = top(at[0], at[2]) <= at[1] + 1;
                    dig(at[0], at[1], at[2]);
                    // no tree at the cave's mouth; its rock is broken as any
                    take(at[0] - 2, at[2] - 2, at[0] + 2, at[2] + 2, false);
                    if (mouth) {
                        break;
                    }
                }
            }
            mine();
            grotto();
            // a torch here and there along the way down to the mine
            d.set(5, FLOOR + 2, -24, Material.TORCH, 5);
            d.set(4, FLOOR + 4, -18, Material.TORCH, 5);
            d.set(13, FLOOR + 2, -28, Material.TORCH, 5);
        }

        /** The points of a tunnel every half block, {x, floor, z}, from its first point. */
        private List<int[]> samples(int[][] tunnel) {
            List<int[]> samples = new ArrayList<>();
            for (int i = 0; i + 1 < tunnel.length; i++) {
                int[] a = tunnel[i];
                int[] b = tunnel[i + 1];
                double length = Math.hypot(b[0] - a[0], b[2] - a[2]);
                int steps = (int) Math.ceil(length * 2);
                for (int s = 0; s < steps; s++) {
                    double t = (double) s / steps;
                    samples.add(new int[] {(int) Math.round(a[0] + (b[0] - a[0]) * t), (int) Math.round(a[1] + (b[1] - a[1]) * t),
                        (int) Math.round(a[2] + (b[2] - a[2]) * t)});
                }
            }
            int[] last = tunnel[tunnel.length - 1];
            samples.add(new int[] {last[0], last[1], last[2]});
            return samples;
        }

        /** Rock wherever this box has none under the ground. */
        private void solidify(int x1, int y1, int z1, int x2, int y2, int z2) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    int height = top(x, z);
                    if (height == NONE) {
                        continue;
                    }
                    for (int y = y1; y <= Math.min(y2, height); y++) {
                        if (d.plan.at(x, y, z) == null) {
                            deepRock(x, y, z);
                        }
                    }
                }
            }
        }

        /** A piece of tunnel: its floor of rock under three blocks of air, three wide, the corners of its roof rounded. */
        private void dig(int x, int floor, int z) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (d.plan.at(x + dx, floor, z + dz) == null && top(x + dx, z + dz) >= floor) {
                        d.set(x + dx, floor, z + dz, Material.STONE);
                    }
                    int roof = Math.abs(dx) + Math.abs(dz) == 2 ? floor + 2 : floor + 3;
                    d.clear(x + dx, floor + 1, z + dz, x + dx, roof, z + dz);
                }
            }
        }

        /** The old mine: two frames of wood, rails, cobwebs in its corners, ores in its walls, a chest of tier 2. */
        private void mine() {
            for (int x = MINE_X1 - 1; x <= MINE_X2 + 1; x++) {
                for (int z = MINE_Z1 - 1; z <= MINE_Z2 + 1; z++) {
                    boolean wall = x < MINE_X1 || x > MINE_X2 || z < MINE_Z1 || z > MINE_Z2;
                    for (int y = FLOOR + 1; y <= FLOOR + 4; y++) {
                        if (!wall) {
                            d.clear(x, y, z, x, y, z);
                        } else if (d.plan.at(x, y, z) != null && random.nextInt(100) < 22) {
                            int roll = random.nextInt(100);
                            d.set(x, y, z, roll < 55 ? Material.COAL_ORE : roll < 85 ? Material.IRON_ORE : Material.GOLD_ORE);
                        }
                    }
                    if (!wall) {
                        d.set(x, FLOOR, z, random.nextInt(5) == 0 ? Material.GRAVEL : Material.STONE);
                    }
                }
            }
            d.set(6, FLOOR + 2, MINE_Z1 - 1, Material.DIAMOND_ORE);
            for (int z : new int[] {MINE_Z1 + 1, MINE_Z2 - 1}) {
                for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
                    d.set(MINE_X1, y, z, Material.FENCE);
                    d.set(MINE_X2, y, z, Material.FENCE);
                }
                for (int x = MINE_X1; x <= MINE_X2; x++) {
                    d.set(x, FLOOR + 4, z, Material.WOOD, 0);
                }
            }
            for (int x = MINE_X1 + 1; x <= MINE_X2 - 1; x++) {
                d.set(x, FLOOR + 1, -30, Material.RAILS, 1);
            }
            d.set(MINE_X1, FLOOR + 4, MINE_Z1, Material.WEB);
            d.set(MINE_X2, FLOOR + 4, MINE_Z2, Material.WEB);
            d.set(MINE_X2, FLOOR + 1, MINE_Z1, Material.WEB);
            d.set(MINE_X1 + 1, FLOOR + 1, MINE_Z2, Material.TORCH, 5);
            d.set(MINE_X2 - 1, FLOOR + 1, MINE_Z1 + 2, Material.TORCH, 5);
            d.chest(5, FLOOR + 1, MINE_Z1, 2);
        }

        /** The grotto beside the mine: round, in the dark, a pool, mushrooms, a chest of tier 1. */
        private void grotto() {
            int reach = (int) Math.ceil(GROTTO_RADIUS);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    for (int dy = -1; dy <= reach; dy++) {
                        if (Math.sqrt(dx * dx + dz * dz + (dy - 1) * (dy - 1)) <= GROTTO_RADIUS && dy >= 0) {
                            d.clear(GROTTO_X + dx, FLOOR + 1 + dy, GROTTO_Z + dz, GROTTO_X + dx, FLOOR + 1 + dy, GROTTO_Z + dz);
                        }
                    }
                    if (dx * dx + dz * dz <= GROTTO_RADIUS * GROTTO_RADIUS) {
                        d.set(GROTTO_X + dx, FLOOR, GROTTO_Z + dz, Material.STONE);
                    }
                }
            }
            d.set(GROTTO_X - 1, FLOOR, GROTTO_Z + 1, Material.STATIONARY_WATER);
            d.set(GROTTO_X, FLOOR, GROTTO_Z + 1, Material.STATIONARY_WATER);
            d.set(GROTTO_X + 1, FLOOR + 1, GROTTO_Z - 1, Material.BROWN_MUSHROOM);
            d.set(GROTTO_X - 2, FLOOR + 1, GROTTO_Z - 1, Material.RED_MUSHROOM);
            d.chest(GROTTO_X + 1, FLOOR + 1, GROTTO_Z + 1, 1);
        }

        /** The summit of the Crag: its highest ground near its middle, a cairn of stones there and a chest of tier 2 by it. */
        private void summit() {
            int bx = CRAG_X;
            int bz = CRAG_Z;
            for (int x = CRAG_X - 4; x <= CRAG_X + 4; x++) {
                for (int z = CRAG_Z - 4; z <= CRAG_Z + 4; z++) {
                    if (top(x, z) > top(bx, bz)) {
                        bx = x;
                        bz = z;
                    }
                }
            }
            int g = top(bx, bz);
            d.chest(bx, g + 1, bz, 2);
            int east = top(bx + 1, bz);
            d.set(bx + 1, east + 1, bz, Material.COBBLESTONE);
            d.set(bx + 1, east + 2, bz, Material.MOSSY_COBBLESTONE);
            d.set(bx + 1, east + 3, bz, Material.COBBLE_WALL);
            d.set(bx + 1, east + 4, bz, Material.TORCH, 5);
            d.set(bx + 1, top(bx + 1, bz + 1) + 1, bz + 1, Material.MOSSY_COBBLESTONE);
            d.set(bx + 2, top(bx + 2, bz) + 1, bz, Material.STEP, 3);
            // no tree by the cairn; the rock of the summit, over the mine, is dug as any
            take(bx - 2, bz - 2, bx + 3, bz + 2, false);
        }

        // --- The camps ---------------------------------------------------------------------------------

        /** Each team's camp: a tent of its wool (its bed goes there if it hides none), a fire, a workbench, a chest of tier 1. */
        private void camps() {
            for (TeamColor color : TEAMS) {
                int s = side(color);
                int wool = color.woolData();
                int g = FLAT;
                for (int i = 1; i <= 4; i++) {
                    int x = s * (CAMP_X + i);
                    d.set(x, g + 1, -2, Material.WOOL, wool);
                    d.set(x, g + 1, 2, Material.WOOL, wool);
                    d.set(x, g + 2, -1, Material.WOOL, wool);
                    d.set(x, g + 2, 1, Material.WOOL, wool);
                    d.set(x, g + 3, 0, Material.WOOL, wool);
                }
                int back = s * (CAMP_X + 4);
                for (int z = -1; z <= 1; z++) {
                    d.set(back, g + 1, z, Material.WOOL, wool);
                }
                d.set(back, g + 2, 0, Material.WOOL, wool);
                d.chest(s * (CAMP_X + 3), g + 1, -1, 1);
                // the fire: embers in a ring of cobblestone, two logs to sit on
                int fire = s * (CAMP_X - 3);
                d.set(fire, g, 4, Material.NETHERRACK);
                for (int[] side : SIDES) {
                    d.set(fire + side[0], g + 1, 4 + side[1], Material.STEP, 3);
                }
                d.set(s * (CAMP_X - 1), g + 1, 6, Material.LOG, 4);
                d.set(s * CAMP_X, g + 1, 6, Material.LOG, 4);
                d.set(s * (CAMP_X + 2), g + 1, -4, Material.WORKBENCH);
                d.set(s * (CAMP_X + 3), g + 1, -4, Material.FURNACE, 3);
                for (int z : new int[] {-3, 3}) {
                    d.set(s * CAMP_X, g + 1, z, Material.FENCE);
                    d.set(s * CAMP_X, g + 2, z, Material.TORCH, 5);
                }
                take(s * (CAMP_X - 6), -6, s * (CAMP_X + 6), 7);
            }
        }

        // --- The Great Oak -----------------------------------------------------------------------------

        /**
         * The Great Oak: a trunk of three by three, hollow, its door to the south, a ladder inside up
         * to the treehouse, a floor of planks in a room of leaves, a chest of tier 2 there.
         */
        private void greatOak() {
            int g = top(0, 0);
            d.set(-2, g + 1, 0, Material.LOG, 4);
            d.set(2, g + 1, 0, Material.LOG, 4);
            d.set(0, g + 1, -2, Material.LOG, 8);
            for (int y = g + 1; y <= g + TRUNK; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx != 0 || dz != 0) {
                            d.set(dx, y, dz, Material.LOG, 12);
                        }
                    }
                }
                d.set(0, y, 0, Material.LADDER, 3);
            }
            d.clear(0, g + 1, 1, 0, g + 2, 1);
            int floor = g + TRUNK + 1;
            // the leaves: a dome round the treehouse, holes here and there, a window to the south
            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    for (int y = floor - 2; y <= floor + 8; y++) {
                        double dy = y - (floor + 3);
                        double shape = (dx * dx + dz * dz) / 64.0 + dy * dy / 20.0;
                        boolean room = Math.abs(dx) <= 4 && Math.abs(dz) <= 4 && y >= floor && y <= floor + 3;
                        boolean window = Math.abs(dx) <= 1 && dz >= 5 && y >= floor + 1 && y <= floor + 2;
                        if (shape > 1 || room || window || (shape > 0.75 && random.nextInt(9) == 0)) {
                            continue;
                        }
                        d.add(dx, y, dz, Material.LEAVES, 4);
                    }
                }
            }
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                        continue;
                    }
                    d.set(dx, floor, dz, Material.WOOD, 5);
                    boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    if (edge && !(dx == 0 && dz == 4)) {
                        d.set(dx, floor + 1, dz, Material.DARK_OAK_FENCE);
                    }
                }
            }
            d.set(0, floor, 0, Material.LADDER, 3);
            for (int sx = -3; sx <= 3; sx += 6) {
                for (int sz = -3; sz <= 3; sz += 6) {
                    for (int y = floor + 1; y <= floor + 3; y++) {
                        d.set(sx, y, sz, Material.LOG, 12);
                    }
                }
            }
            d.set(0, floor + 4, 0, Material.GLOWSTONE);
            d.chest(2, floor + 1, -2, 2);
            take(-9, -9, 9, 9);
        }

        // --- The Village -------------------------------------------------------------------------------

        /** Three houses and a bell tower round a well, on the crossing of its paths; lamps, hay, a garden. */
        private void village() {
            int g = FLAT;
            int vx = VILLAGE_X;
            int vz = VILLAGE_Z;
            // the well
            for (int x = vx - 1; x <= vx + 2; x++) {
                for (int z = vz - 1; z <= vz + 2; z++) {
                    boolean ring = x == vx - 1 || x == vx + 2 || z == vz - 1 || z == vz + 2;
                    if (ring) {
                        d.set(x, g + 1, z, Material.COBBLESTONE);
                    } else {
                        for (int y = g - 2; y <= g; y++) {
                            d.set(x, y, z, Material.STATIONARY_WATER);
                        }
                        d.set(x, g - 3, z, Material.STONE);
                    }
                    d.set(x, g + 4, z, Material.STEP, 3);
                }
            }
            for (int x = vx - 1; x <= vx + 2; x += 3) {
                for (int z = vz - 1; z <= vz + 2; z += 3) {
                    d.set(x, g + 2, z, Material.FENCE);
                    d.set(x, g + 3, z, Material.FENCE);
                }
            }
            house(vx - 11, vz - 9, vx - 6, vz - 4, vx - 9, vz - 4, Material.WOOD, 0, Material.LOG, 0, Material.WOOD_STAIRS, 3);
            d.chest(vx - 10, g + 1, vz - 8, 1);
            d.set(vx - 7, g + 1, vz - 8, Material.WORKBENCH);
            house(vx + 5, vz - 9, vx + 10, vz - 4, vx + 7, vz - 4, Material.WOOD, 1, Material.LOG, 1, Material.SPRUCE_WOOD_STAIRS,
                    3);
            d.set(vx + 9, g + 1, vz - 8, Material.BOOKSHELF);
            d.set(vx + 9, g + 2, vz - 8, Material.BOOKSHELF);
            d.set(vx + 6, g + 1, vz - 8, Material.FURNACE, 3);
            house(vx - 11, vz + 4, vx - 6, vz + 9, vx - 9, vz + 4, Material.COBBLESTONE, 0, Material.LOG, 0,
                    Material.DARK_OAK_STAIRS, 3);
            d.chest(vx - 7, g + 1, vz + 8, 1);
            d.set(vx - 10, g + 1, vz + 8, Material.CAULDRON, 3);
            bellTower(vx + 5, vz + 4);
            // lamps at the corners of the crossing, hay by the third house, a garden of pumpkins by the second
            for (int sx = -3; sx <= 4; sx += 7) {
                for (int sz = -3; sz <= 4; sz += 7) {
                    d.set(vx + sx, g + 1, vz + sz, Material.FENCE);
                    d.set(vx + sx, g + 2, vz + sz, Material.TORCH, 5);
                }
            }
            d.set(vx - 4, g + 1, vz + 6, Material.HAY_BLOCK);
            d.set(vx - 4, g + 1, vz + 7, Material.HAY_BLOCK);
            d.set(vx - 4, g + 2, vz + 6, Material.HAY_BLOCK);
            take(vx - 13, vz - 12, vx + 15, vz + 11);
        }

        /**
         * A house on the flat ground, from (x1, z1) to (x2, z2): a floor of planks, walls three high
         * with corner posts, windows, a doorway at (doorX, doorZ), a roof of stairs along x.
         */
        private void house(int x1, int z1, int x2, int z2, int doorX, int doorZ, Material wall, int wallData, Material corner,
                int cornerData, Material stairs, int height) {
            int g = FLAT;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    d.set(x, g, z, Material.WOOD, wall == Material.WOOD ? wallData : 0);
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    if (!edge) {
                        continue;
                    }
                    boolean post = (x == x1 || x == x2) && (z == z1 || z == z2);
                    for (int y = g + 1; y <= g + height; y++) {
                        d.set(x, y, z, post ? corner : wall, post ? cornerData : wallData);
                    }
                }
            }
            d.clear(doorX, g + 1, doorZ, doorX, g + 2, doorZ);
            for (int x : new int[] {x1 + 2, x2 - 2}) {
                for (int z : new int[] {z1, z2}) {
                    if (x != doorX || z != doorZ) {
                        d.set(x, g + 2, z, Material.THIN_GLASS);
                    }
                }
            }
            for (int x : new int[] {x1, x2}) {
                d.set(x, g + 2, (z1 + z2) / 2, Material.THIN_GLASS);
            }
            // the gables of planks: those of the walls, dark oak over the house of cobblestone
            roof(x1 - 1, z1 - 1, x2 + 1, z2 + 1, g + height, stairs, Material.WOOD, wall == Material.WOOD ? wallData : 5);
            d.set((x1 + x2) / 2, g + height, z1 + 1, Material.TORCH, 3);
        }

        /** A roof of stairs from (x1, z1) to (x2, z2), its ridge along x, its first row at this height, its gables filled. */
        private void roof(int x1, int z1, int x2, int z2, int y, Material stairs, Material gable, int gableData) {
            for (int k = 0; z1 + k <= z2 - k; k++) {
                int north = z1 + k;
                int south = z2 - k;
                for (int x = x1; x <= x2; x++) {
                    if (north == south) {
                        d.set(x, y + k, north, gable, gableData);
                    } else {
                        d.set(x, y + k, north, stairs, 2);
                        d.set(x, y + k, south, stairs, 3);
                    }
                }
                for (int z = north + 1; z < south; z++) {
                    d.set(x1 + 1, y + k, z, gable, gableData);
                    d.set(x2 - 1, y + k, z, gable, gableData);
                }
            }
        }

        /** The bell tower: five by five of cobblestone, a ladder up to the belfry, open on its four sides, a chest of tier 2. */
        private void bellTower(int x1, int z1) {
            int g = FLAT;
            int x2 = x1 + 4;
            int z2 = z1 + 4;
            int cx = x1 + 2;
            int cz = z1 + 2;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    d.set(x, g, z, Material.WOOD, 1);
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    boolean post = (x == x1 || x == x2) && (z == z1 || z == z2);
                    for (int y = g + 1; y <= g + 10; y++) {
                        if (edge) {
                            d.set(x, y, z, post ? Material.SMOOTH_BRICK : random.nextInt(6) == 0 ? Material.MOSSY_COBBLESTONE
                                    : Material.COBBLESTONE, 0);
                        }
                    }
                    d.set(x, g + 10, z, Material.COBBLESTONE);
                    if (!edge) {
                        d.set(x, g + 7, z, Material.WOOD, 1);
                        d.set(x, g + 11, z, Material.COBBLESTONE);
                    }
                }
            }
            d.set(cx, g + 12, cz, Material.COBBLE_WALL);
            d.set(cx, g + 13, cz, Material.COBBLE_WALL);
            d.clear(cx, g + 1, z1, cx, g + 2, z1);
            for (int y = g + 1; y <= g + 7; y++) {
                d.set(cx, y, z2 - 1, Material.LADDER, 2);
            }
            for (int y = g + 8; y <= g + 9; y++) {
                d.clear(cx, y, z1, cx, y, z1);
                d.clear(cx, y, z2, cx, y, z2);
                d.clear(x1, y, cz, x1, y, cz);
                d.clear(x2, y, cz, x2, y, cz);
            }
            d.set(cx, g + 9, cz, Material.GOLD_BLOCK);
            d.chest(x1 + 1, g + 8, z1 + 1, 2);
        }

        // --- The Hunter's Cabin, the Old Watchtower ----------------------------------------------------

        /** The Hunter's Cabin: walls of spruce logs, a ladder up to its attic and a chest of tier 2 there, a woodpile. */
        private void cabin() {
            int g = top(CABIN_X, CABIN_Z);
            int x1 = CABIN_X - 3;
            int x2 = CABIN_X + 3;
            int z1 = CABIN_Z - 2;
            int z2 = CABIN_Z + 2;
            ground(x1 - 2, z1 - 2, x2 + 2, z2 + 2, g);
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    d.set(x, g, z, Material.WOOD, 1);
                    boolean alongX = z == z1 || z == z2;
                    boolean alongZ = x == x1 || x == x2;
                    if (!alongX && !alongZ) {
                        continue;
                    }
                    for (int y = g + 1; y <= g + 4; y++) {
                        d.set(x, y, z, Material.LOG, alongX && alongZ ? 1 : alongX ? 1 | 4 : 1 | 8);
                    }
                }
            }
            d.clear(x2, g + 1, CABIN_Z, x2, g + 2, CABIN_Z);
            d.set(CABIN_X - 1, g + 2, z1, Material.THIN_GLASS);
            d.set(CABIN_X - 1, g + 2, z2, Material.THIN_GLASS);
            d.set(x1, g + 2, CABIN_Z, Material.THIN_GLASS);
            for (int x = x1 + 1; x <= CABIN_X; x++) {
                for (int z = z1 + 1; z <= z2 - 1; z++) {
                    d.set(x, g + 3, z, Material.WOOD, 1);
                }
            }
            for (int y = g + 1; y <= g + 3; y++) {
                d.set(CABIN_X + 1, y, z2 - 1, Material.LADDER, 2);
            }
            roof(x1 - 1, z1 - 1, x2 + 1, z2 + 1, g + 4, Material.SPRUCE_WOOD_STAIRS, Material.WOOD, 1);
            d.set(CABIN_X + 2, g + 1, z1 + 1, Material.WORKBENCH);
            d.set(CABIN_X + 2, g + 1, z2 - 1, Material.FURNACE, 4);
            d.chest(x1 + 1, g + 4, z1 + 1, 2);
            for (int x = CABIN_X - 1; x <= CABIN_X + 1; x++) {
                d.set(x, g + 1, z1 - 1, Material.LOG, 1 | 4);
            }
            d.set(CABIN_X, g + 2, z1 - 1, Material.LOG, 1 | 4);
            take(x1 - 3, z1 - 3, x2 + 3, z2 + 3);
        }

        /** The ground at exactly this height in this box (dirt under, grass on top), for a building. */
        private void ground(int x1, int z1, int x2, int z2, int height) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    int was = top(x, z);
                    if (was == NONE || water(x, z)) {
                        continue;
                    }
                    for (int y = was + 1; y <= height + 3; y++) {
                        d.clear(x, y, z, x, y, z);
                    }
                    for (int y = Math.min(was, height) - 3; y < height; y++) {
                        d.set(x, y, z, Material.DIRT);
                    }
                    d.set(x, height, z, Material.GRASS);
                    setTop(x, z, height);
                }
            }
        }

        /** The Old Watchtower: five by five of mossy cobblestone, two floors and a ladder, its top crumbled, a chest of tier 2 on it. */
        private void watchtower() {
            int g = top(TOWER_X, TOWER_Z);
            int x1 = TOWER_X - 2;
            int x2 = TOWER_X + 2;
            int z1 = TOWER_Z - 2;
            int z2 = TOWER_Z + 2;
            ground(x1 - 1, z1 - 1, x2 + 1, z2 + 1, g);
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    d.set(x, g, z, Material.COBBLESTONE);
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    boolean post = (x == x1 || x == x2) && (z == z1 || z == z2);
                    if (!edge) {
                        d.set(x, g + 5, z, Material.WOOD, 1);
                        if (random.nextInt(5) > 0 || x == TOWER_X + 1) {
                            d.set(x, g + 10, z, Material.WOOD, 1);
                        }
                        continue;
                    }
                    for (int y = g + 1; y <= g + 10; y++) {
                        if (y < g + 8 || post || random.nextInt(10) < 8) {
                            d.set(x, y, z, random.nextInt(3) == 0 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                        }
                    }
                    boolean merlon = post || (x + z) % 2 == 0;
                    if (merlon && random.nextInt(4) > 0) {
                        d.set(x, g + 11, z, Material.COBBLESTONE);
                    }
                }
            }
            d.clear(x1, g + 1, TOWER_Z, x1, g + 2, TOWER_Z);
            d.clear(TOWER_X, g + 3, z1, TOWER_X, g + 3, z1);
            d.clear(TOWER_X, g + 7, z2, TOWER_X, g + 7, z2);
            d.clear(x2, g + 7, TOWER_Z - 1, x2, g + 7, TOWER_Z - 1);
            for (int y = g + 1; y <= g + 10; y++) {
                d.set(x2, y, TOWER_Z, Material.COBBLESTONE);
                d.set(TOWER_X + 1, y, TOWER_Z, Material.LADDER, 4);
            }
            d.set(x1 + 1, g + 10, z2 - 1, Material.WOOD, 1);
            d.chest(x1 + 1, g + 11, z2 - 1, 2);
            take(x1 - 3, z1 - 3, x2 + 3, z2 + 3);
        }

        // --- The Farm --------------------------------------------------------------------------------

        /** The Farm: a red barn and its loft (a chest of tier 1), a windmill (a chest of tier 1), a field of pumpkins and melons. */
        private void farm() {
            int g = FLAT;
            // the barn, its ridge along x, its big door to the west
            int x1 = 27;
            int x2 = 35;
            int z1 = 15;
            int z2 = 21;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    d.set(x, g, z, Material.WOOD, 1);
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    boolean post = (x == x1 || x == x2) && (z == z1 || z == z2);
                    for (int y = g + 1; y <= g + 5 && edge; y++) {
                        d.set(x, y, z, Material.STAINED_CLAY, post || y == g + 5 ? 0 : 14);
                    }
                }
            }
            d.clear(x1, g + 1, 17, x1, g + 3, 19);
            for (int x = 31; x <= 34; x++) {
                for (int z = 16; z <= 20; z++) {
                    d.set(x, g + 3, z, Material.WOOD, 1);
                }
            }
            for (int y = g + 1; y <= g + 3; y++) {
                d.set(30, y, 16, Material.LADDER, 3);
            }
            roof(x1 - 1, z1 - 1, x2 + 1, z2 + 1, g + 5, Material.DARK_OAK_STAIRS, Material.STAINED_CLAY, 14);
            for (int[] hay : new int[][] {{32, 1, 20}, {33, 1, 20}, {34, 1, 20}, {34, 2, 20}, {28, 1, 16}, {33, 4, 20},
                {34, 4, 20}, {34, 4, 19}, {26, 1, 22}, {26, 1, 23}, {26, 2, 22}}) {
                d.set(hay[0], g + hay[1], hay[2], Material.HAY_BLOCK);
            }
            d.chest(34, g + 4, 17, 1);
            take(x1 - 2, z1 - 3, x2 + 2, z2 + 3);
            windmill(17, 26);
            // the field: rows of pumpkins and melons in a fence, a scarecrow
            int x1f = 14;
            int x2f = 24;
            int z1f = 13;
            int z2f = 24;
            for (int x = x1f; x <= x2f; x++) {
                for (int z = z1f; z <= z2f; z++) {
                    int y = top(x, z) + 1;
                    boolean edge = x == x1f || x == x2f || z == z1f || z == z2f;
                    boolean gap = (x == 19 || x == 20) && (z == z1f || z == z2f) || (z == 18 && (x == x1f || x == x2f));
                    if (edge) {
                        if (!gap) {
                            d.set(x, y, z, Material.FENCE);
                        }
                    } else if (z % 2 == 1 && random.nextInt(10) < 6) {
                        if (random.nextBoolean()) {
                            d.set(x, y, z, Material.PUMPKIN, random.nextInt(4));
                        } else {
                            d.set(x, y, z, Material.MELON_BLOCK);
                        }
                    }
                }
            }
            int scarecrow = top(20, 20);
            d.set(20, scarecrow + 1, 20, Material.FENCE);
            d.set(20, scarecrow + 2, 20, Material.FENCE);
            d.set(19, scarecrow + 2, 20, Material.FENCE);
            d.set(21, scarecrow + 2, 20, Material.FENCE);
            d.set(20, scarecrow + 3, 20, Material.PUMPKIN, 1);
            take(x1f - 1, z1f - 1, x2f + 1, z2f + 1);
        }

        /** The windmill: five by five of cobblestone, a ladder to its top room, a roof of spruce, four sails on its east side. */
        private void windmill(int x1, int z1) {
            int g = FLAT;
            int x2 = x1 + 4;
            int z2 = z1 + 4;
            int cx = x1 + 2;
            int cz = z1 + 2;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    d.set(x, g, z, Material.COBBLESTONE);
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    for (int y = g + 1; y <= g + 8 && edge; y++) {
                        d.set(x, y, z, Material.COBBLESTONE);
                    }
                    if (!edge) {
                        d.set(x, g + 6, z, Material.WOOD, 1);
                        d.set(x, g + 10, z, Material.WOOD, 1);
                    }
                    d.set(x, g + 9, z, Material.WOOD, 1);
                }
            }
            d.set(cx, g + 11, cz, Material.WOOD, 1);
            d.clear(cx, g + 1, z1, cx, g + 2, z1);
            d.clear(x1, g + 7, cz, x1, g + 7, cz);
            d.set(x1, g + 4, cz, Material.THIN_GLASS);
            for (int y = g + 1; y <= g + 6; y++) {
                d.set(cx, y, z2 - 1, Material.LADDER, 2);
            }
            // the sails, in the plane x2 + 2, round their hub
            int sx = x2 + 2;
            d.set(x2 + 1, g + 7, cz, Material.LOG, 4);
            d.set(sx, g + 7, cz, Material.LOG, 4);
            for (int i = 1; i <= 5; i++) {
                d.set(sx, g + 7 + i, cz, Material.FENCE);
                d.set(sx, g + 7 - i, cz, Material.FENCE);
                d.set(sx, g + 7, cz - i, Material.FENCE);
                d.set(sx, g + 7, cz + i, Material.FENCE);
                if (i >= 2) {
                    d.set(sx, g + 7 + i, cz + 1, Material.WOOL, 0);
                    d.set(sx, g + 7 - i, cz - 1, Material.WOOL, 0);
                    d.set(sx, g + 8, cz - i, Material.WOOL, 0);
                    d.set(sx, g + 6, cz + i, Material.WOOL, 0);
                }
            }
            d.chest(x1 + 1, g + 7, z1 + 1, 1);
            take(x1 - 2, z1 - 6, x2 + 3, z2 + 6);
        }

        // --- The lake, the bridge ----------------------------------------------------------------------

        /** The dock out from the east shore (a chest of tier 1 at its end), the tree and the chest of the islet. */
        private void lakeside() {
            int start = LAKE_X + 2 * LAKE_RX;
            while (start > LAKE_X && !water(start - 1, DOCK_Z)) {
                start--;
            }
            int end = start - 7;
            for (int x = start; x >= end; x--) {
                for (int z = DOCK_Z; z <= DOCK_Z + 1; z++) {
                    d.set(x, WATER + 1, z, Material.WOOD, 0);
                    if ((x == end || (start - x) % 3 == 0) && water(x, z)) {
                        for (int y = top(x, z) + 1; y <= WATER; y++) {
                            d.set(x, y, z, Material.FENCE);
                        }
                    }
                }
            }
            d.chest(end, WATER + 2, DOCK_Z, 1);
            take(end - 1, DOCK_Z - 2, start + 2, DOCK_Z + 3);
            // a trunk of 5, its leaves over the heads of the players on the islet
            BattleRoyaleMap.tree(d, ISLET_X, WATER + 1, ISLET_Z, 5, false);
            d.chest(ISLET_X + 1, WATER + 2, ISLET_Z + 1, 1);
            take(ISLET_X - 3, ISLET_Z - 3, ISLET_X + 3, ISLET_Z + 3);
        }

        /** A bridge of planks where the trail of the red camp crosses the river, with its rails. */
        private void bridge() {
            for (int x = -CAMP_X; x <= 0; x++) {
                int z = (int) Math.round(1.5 * Math.sin(x / 7.0));
                boolean over = false;
                for (int w = -1; w <= 2; w++) {
                    over |= water(x, z + w) || (top(x, z + w) <= WATER && riverDistance(x, z + w) <= 2.6);
                }
                if (!over) {
                    continue;
                }
                for (int w = -1; w <= 2; w++) {
                    d.set(x, WATER + 1, z + w, Material.WOOD, 0);
                    if (w == -1 || w == 2) {
                        d.set(x, WATER + 2, z + w, Material.FENCE);
                    }
                }
                take(x - 2, z - 3, x + 2, z + 4);
            }
        }

        // --- The woods, the rocks, the plants --------------------------------------------------------

        /** The trees: birches round the cabin, spruces in the north-east, oaks in the west and here and there, none on a trail. */
        private void woods() {
            for (int x = -TALL_WITHIN; x <= TALL_WITHIN; x++) {
                for (int z = -TALL_WITHIN; z <= TALL_WITHIN; z++) {
                    double r = Math.hypot(x, z);
                    if (r > TALL_WITHIN - 3 || Math.hypot(x, z) < 11 || !valley(x, z)) {
                        continue;
                    }
                    double chance;
                    int kind;
                    if (inBirchWood(x, z)) {
                        chance = 0.07;
                        kind = 1;
                    } else if (inSpruceWood(x, z)) {
                        chance = 0.08;
                        kind = 2;
                    } else if (x >= -38 && x <= -6 && z >= -16 && z <= 8) {
                        chance = 0.05;
                        kind = random.nextInt(5) == 0 ? 1 : 0;
                    } else if (Math.hypot(x - CRAG_X, z - CRAG_Z) < CRAG_RADIUS) {
                        chance = top(x, z) <= FLOOR + 9 ? 0.03 : 0;
                        kind = 2;
                    } else {
                        chance = lakeDistance(x, z) < 2.2 ? 0.02 : 0.008;
                        kind = 0;
                    }
                    if (random.nextDouble() >= chance || !roomForTree(x, z, kind == 0 ? 4 : 3)) {
                        continue;
                    }
                    int g = top(x, z);
                    if (kind == 2) {
                        BattleRoyaleMap.spruce(d, x, g, z, 6 + random.nextInt(4));
                    } else {
                        BattleRoyaleMap.tree(d, x, g, z, (kind == 1 ? 5 : 4) + random.nextInt(3), kind == 1);
                    }
                    trunks.add(new int[] {x, z});
                }
            }
        }

        /** True if a tree can grow at (x, z): free, on grass not by the water, the ground level round it, no trunk this near. */
        private boolean roomForTree(int x, int z, int apart) {
            if (taken(x, z) || nearWater(x, z, 2)) {
                return false;
            }
            int g = top(x, z);
            CtfMaps.Piece ground = d.plan.at(x, g, z);
            if (ground == null || (ground.material != Material.GRASS && ground.material != Material.DIRT)
                    || d.plan.at(x, g + 1, z) != null) {
                return false;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(top(x + dx, z + dz) - g) > 1 || taken(x + dx, z + dz)) {
                        return false;
                    }
                }
            }
            for (int[] trunk : trunks) {
                if (Math.abs(trunk[0] - x) < apart && Math.abs(trunk[1] - z) < apart) {
                    return false;
                }
            }
            return true;
        }

        /** Bushes of leaves and boulders here and there in the valley. */
        private void rocks() {
            for (int x = -VALLEY; x <= VALLEY; x++) {
                for (int z = -VALLEY; z <= VALLEY; z++) {
                    if (!valley(x, z) || taken(x, z) || nearWater(x, z, 1)) {
                        continue;
                    }
                    int g = top(x, z);
                    CtfMaps.Piece ground = d.plan.at(x, g, z);
                    if (ground == null || ground.material != Material.GRASS || !free(x, g + 1, z)) {
                        continue;
                    }
                    int roll = random.nextInt(1000);
                    if (roll < 12) {
                        d.set(x, g + 1, z, Material.LEAVES, 4);
                        if (random.nextBoolean()) {
                            int[] side = SIDES[random.nextInt(4)];
                            if (top(x + side[0], z + side[1]) == g && !taken(x + side[0], z + side[1])
                                    && free(x + side[0], g + 1, z + side[1])) {
                                d.add(x + side[0], g + 1, z + side[1], Material.LEAVES, 4);
                            }
                        }
                        if (random.nextInt(4) == 0 && free(x, g + 2, z)) {
                            d.set(x, g + 2, z, Material.LEAVES, 4);
                        }
                    } else if (roll < 15 && Math.hypot(x, z) < VALLEY - 2) {
                        boulder(x, g, z);
                    }
                }
            }
        }

        /** A boulder of mossy stone on the ground at (x, z): three by three, two high in its middle. */
        private void boulder(int x, int g, int z) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (top(x + dx, z + dz) != g || taken(x + dx, z + dz)) {
                        continue;
                    }
                    for (int dy = 1; dy <= 2; dy++) {
                        if (Math.abs(dx) + Math.abs(dz) + dy <= 2 && free(x + dx, g + dy, z + dz)) {
                            d.add(x + dx, g + dy, z + dz, random.nextBoolean() ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE, 0);
                        }
                    }
                }
            }
        }

        /** Grass and flowers (thick in the meadows), ferns and mushrooms in the spruce wood, sugar cane by the lake, lily pads on it. */
        private void plants() {
            for (int x = -EDGE; x <= EDGE; x++) {
                for (int z = -EDGE; z <= EDGE; z++) {
                    if (!valley(x, z)) {
                        continue;
                    }
                    int g = top(x, z);
                    if (lake(x, z)) {
                        if (random.nextInt(100) < 5 && d.plan.at(x, WATER + 1, z) == null) {
                            d.set(x, WATER + 1, z, Material.WATER_LILY);
                        }
                        continue;
                    }
                    CtfMaps.Piece ground = d.plan.at(x, g, z);
                    if (water(x, z) || ground == null || d.plan.at(x, g + 1, z) != null
                            || d.reserved.contains(Instance.key(x, g + 1, z)) || path(x, z) != 0) {
                        continue;
                    }
                    double roll = random.nextDouble();
                    boolean meadow = inMeadow(x, z);
                    if (ground.material == Material.GRASS) {
                        if (roll < (meadow ? 0.5 : 0.13)) {
                            d.set(x, g + 1, z, Material.LONG_GRASS, 1);
                        } else if (roll < (meadow ? 0.53 : 0.15)) {
                            d.set(x, g + 1, z, Material.LONG_GRASS, 2);
                        } else if (roll < (meadow ? 0.56 : 0.165)) {
                            d.set(x, g + 1, z, Material.YELLOW_FLOWER);
                        } else if (roll < (meadow ? 0.6 : 0.18)) {
                            d.set(x, g + 1, z, Material.RED_ROSE, FLOWERS[random.nextInt(FLOWERS.length)]);
                        }
                    } else if (ground.material == Material.DIRT && ground.data == 2) {
                        if (roll < 0.15) {
                            d.set(x, g + 1, z, Material.LONG_GRASS, 2);
                        } else if (roll < 0.17) {
                            d.set(x, g + 1, z, random.nextBoolean() ? Material.BROWN_MUSHROOM : Material.RED_MUSHROOM);
                        }
                    } else if (ground.material == Material.SAND && g == WATER && besideWater(x, z) && roll < 0.2) {
                        // sugar cane grows to three blocks: it is made full grown, never growing in a game
                        for (int y = g + 1; y <= g + 3; y++) {
                            d.set(x, y, z, Material.SUGAR_CANE_BLOCK);
                        }
                    }
                }
            }
        }

        /** True if the water of the lake or the river touches this column on a side, at its top (where sugar cane needs it). */
        private boolean besideWater(int x, int z) {
            for (int[] side : SIDES) {
                CtfMaps.Piece piece = d.plan.at(x + side[0], WATER, z + side[1]);
                if (piece != null && piece.material == Material.STATIONARY_WATER) {
                    return true;
                }
            }
            return false;
        }

        /** True if nothing is at this block and no chest is put there. */
        private boolean free(int x, int y, int z) {
            return d.plan.at(x, y, z) == null && !d.reserved.contains(Instance.key(x, y, z));
        }

        /** Sand and gravel never hang over the air (the caves dug under them): rock instead. */
        private void settle() {
            List<Long> loose = new ArrayList<>();
            for (Map.Entry<Long, CtfMaps.Piece> entry : d.plan.blocks.entrySet()) {
                Material material = entry.getValue().material;
                long key = entry.getKey();
                if ((material == Material.SAND || material == Material.GRAVEL)
                        && d.plan.at(Instance.xOf(key), Instance.yOf(key) - 1, Instance.zOf(key)) == null) {
                    loose.add(key);
                }
            }
            for (long key : loose) {
                Material material = d.plan.blocks.get(key).material;
                d.set(Instance.xOf(key), Instance.yOf(key), Instance.zOf(key),
                        material == Material.SAND ? Material.SANDSTONE : Material.STONE);
            }
        }
    }
}
