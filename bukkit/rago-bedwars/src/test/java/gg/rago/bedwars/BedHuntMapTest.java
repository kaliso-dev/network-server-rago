package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class BedHuntMapTest {

    private static final BedHuntMap.Wilds WILDS = BedHuntMap.design();
    private static final CtfMaps.Plan PLAN = WILDS.d.plan;
    /** The blocks a player walks through. */
    private static final Set<Material> THROUGH = EnumSet.of(Material.LONG_GRASS, Material.YELLOW_FLOWER, Material.RED_ROSE,
            Material.BROWN_MUSHROOM, Material.RED_MUSHROOM, Material.SUGAR_CANE_BLOCK, Material.TORCH, Material.RAILS,
            Material.LADDER, Material.WEB, Material.STATIONARY_WATER, Material.WATER_LILY);
    /** The blocks a player can stand on only by coming from above them (a fence is a block and a half high). */
    private static final Set<Material> TALL = EnumSet.of(Material.FENCE, Material.DARK_OAK_FENCE, Material.COBBLE_WALL);
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final Walk WALK = new Walk();

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(BedHuntMap.WORLD);
        BedHuntMap.layout(map);
        return map;
    }

    private static List<MapPoint> chests() {
        List<MapPoint> chests = new ArrayList<>(WILDS.d.chests);
        chests.addAll(WILDS.d.diamonds);
        return chests;
    }

    @Test
    void theMapHoldsTwoTeamsAndOnlyItsModesPlayOnIt() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.completeTeams().size(), "red in the west, blue in the east");
        assertTrue(MapStore.ownModesOnly(BedHuntMap.WORLD), "never a game of Bed Wars on it");
        assertEquals(BedHuntMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(BedHuntMap.VOID_Y, map.voidY());
        assertEquals(9, map.spawnChoices().get(BedHuntMap.CHESTS).size(), "the chests of tier 1");
        assertEquals(6, map.diamonds().size(), "the chests of tier 2");
        assertTrue(map.emeralds().isEmpty());
        BedwarsMap back = BedwarsMap.fromYaml(BedHuntMap.WORLD, map.toYaml());
        assertEquals(9, back.spawnChoices().get(BedHuntMap.CHESTS).size());
        assertEquals(6, back.diamonds().size());
    }

    @Test
    void eachTeamStartsInFrontOfItsTentWhereItsBedFits() {
        BedwarsMap map = map();
        for (TeamColor color : map.completeTeams()) {
            BedwarsMap.Team team = map.teams().get(color);
            int side = BedHuntMap.side(color);
            assertTrue(WALK.valid(team.spawn.blockX(), team.spawn.blockY(), team.spawn.blockZ()), color + ": on the ground, room over it");
            assertEquals(side < 0, team.spawn.blockX() < 0, color + ": red in the west");
            MapPoint bed = team.bed;
            byte direction = Bedwars2012Game.direction(bed.yaw());
            org.bukkit.block.BlockFace head = Bedwars2012Game.towardsHead(direction);
            int[][] halves = {{bed.blockX(), bed.blockZ()}, {bed.blockX() + head.getModX(), bed.blockZ() + head.getModZ()}};
            for (int[] half : halves) {
                assertNull(PLAN.at(half[0], bed.blockY(), half[1]), color + ": room for the bed at " + half[0] + " " + half[1]);
                assertTrue(PLAN.solid(half[0], bed.blockY() - 1, half[1]), color + ": the bed on the ground");
                assertTrue(PLAN.solid(half[0], bed.blockY() + 2, half[1]), color + ": under the tent");
            }
            assertTrue(BedHuntMap.inValley(bed.x(), bed.z()));
            assertNotNull(team.generator);
            assertNull(team.upgrades, "no upgrade");
        }
    }

    @Test
    void theChestsStandEachInItsOwnPlaceOnSomething() {
        Set<Long> places = new HashSet<>();
        for (MapPoint chest : chests()) {
            int x = chest.blockX();
            int y = chest.blockY();
            int z = chest.blockZ();
            assertTrue(places.add(Instance.key(x, y, z)), "one chest at " + x + " " + y + " " + z);
            assertNull(PLAN.at(x, y, z), "the game puts the chest at " + x + " " + y + " " + z);
            assertTrue(PLAN.solid(x, y - 1, z), "a chest on something at " + x + " " + y + " " + z);
            assertTrue(BedHuntMap.inValley(x, z));
        }
    }

    @Test
    void everyChestAndTheOtherCampAreReachedOnFoot() {
        for (MapPoint chest : chests()) {
            int x = chest.blockX();
            int y = chest.blockY();
            int z = chest.blockZ();
            boolean reached = false;
            for (int dx = -1; dx <= 1 && !reached; dx++) {
                for (int dz = -1; dz <= 1 && !reached; dz++) {
                    for (int dy = -1; dy <= 1 && !reached; dy++) {
                        reached = (dx != 0 || dz != 0 || dy == 1) && WALK.reached.containsKey(Instance.key(x + dx, y + dy, z + dz));
                    }
                }
            }
            assertTrue(reached, "a chest reached on foot at " + x + " " + y + " " + z);
        }
        MapPoint blue = BedHuntMap.spawn(1);
        assertTrue(WALK.reached.containsKey(Instance.key(blue.blockX(), blue.blockY(), blue.blockZ())), "the camps reach each other");
    }

    @Test
    void nobodyLeavesTheValley() {
        int closest = Integer.MAX_VALUE;
        for (long key : WALK.reached.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            assertFalse(WILDS.rim(x, z), "on the mountains at " + x + " " + y + " " + z);
            assertTrue(Math.hypot(x, z) <= BedHuntMap.VALLEY + 6, "in the valley at " + x + " " + y + " " + z);
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (dx * dx + dz * dz <= 25 && WILDS.rim(x + dx, z + dz)) {
                        closest = Math.min(closest, WILDS.top(x + dx, z + dz) - y);
                    }
                }
            }
        }
        assertTrue(closest >= 3, "the mountains always 3 blocks over the feet at least within a jump, " + closest);
    }

    @Test
    void nobodyIsTrapped() {
        MapPoint red = BedHuntMap.spawn(-1);
        Set<Long> back = WALK.reaching(Instance.key(red.blockX(), red.blockY(), red.blockZ()));
        List<String> trapped = new ArrayList<>();
        for (long key : WALK.reached.keySet()) {
            if (!back.contains(key) && trapped.size() < 10) {
                trapped.add(Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
            }
        }
        assertTrue(trapped.isEmpty(), "places with no way back: " + trapped);
    }

    @Test
    void theBedsHideAllOverTheValley() {
        int[] quarters = new int[4];
        for (long key : WALK.reached.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece under = PLAN.at(x, y - 1, z);
            if (under == null || !under.material.isSolid() || TALL.contains(under.material) || !BedHuntMap.inValley(x, z)
                    || PLAN.at(x, y, z) != null) {
                continue;
            }
            quarters[(x < 0 ? 0 : 1) + (z < 0 ? 0 : 2)]++;
        }
        for (int quarter : quarters) {
            assertTrue(quarter > 500, "places to hide a bed in each quarter of the valley: " + quarter);
        }
    }

    @Test
    void theWaterStaysInTheLakeTheRiverAndTheWell() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            if (entry.getValue().material != Material.STATIONARY_WATER) {
                continue;
            }
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            assertNotNull(PLAN.at(x, y - 1, z), "water on something at " + x + " " + y + " " + z);
            for (int[] side : SIDES) {
                assertNotNull(PLAN.at(x + side[0], y, z + side[1]), "water held on its sides at " + x + " " + y + " " + z);
            }
        }
    }

    @Test
    void nothingFallsDecaysPopsOrGrows() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            String at = " at " + x + " " + y + " " + z;
            CtfMaps.Piece piece = entry.getValue();
            Material material = piece.material;
            CtfMaps.Piece under = PLAN.at(x, y - 1, z);
            switch (material) {
                case LEAVES:
                    assertTrue((piece.data & 4) != 0, "leaves that never decay" + at);
                    break;
                case LADDER: {
                    int[][] support = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
                    int[] on = support[piece.data - 2];
                    assertTrue(PLAN.solid(x + on[0], y, z + on[1]), "a ladder on a wall" + at);
                    break;
                }
                case TORCH: {
                    int[][] support = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                    if (piece.data == 5) {
                        assertTrue(PLAN.solid(x, y - 1, z), "a torch on something" + at);
                    } else {
                        int[] on = support[piece.data - 1];
                        assertTrue(PLAN.solid(x + on[0], y, z + on[1]), "a torch on a wall" + at);
                    }
                    break;
                }
                case SAND:
                case GRAVEL:
                    assertNotNull(under, "sand and gravel on something" + at);
                    break;
                case LONG_GRASS:
                case YELLOW_FLOWER:
                case RED_ROSE:
                    assertTrue(under != null && (under.material == Material.GRASS || under.material == Material.DIRT), "a plant on earth" + at);
                    break;
                case BROWN_MUSHROOM:
                case RED_MUSHROOM:
                    assertTrue(under != null && (under.material == Material.DIRT && under.data == 2 || under.material == Material.STONE),
                            "a mushroom on podzol or in the dark of the grotto" + at);
                    break;
                case SUGAR_CANE_BLOCK: {
                    int y0 = y;
                    while (PLAN.at(x, y0 - 1, z) != null && PLAN.at(x, y0 - 1, z).material == Material.SUGAR_CANE_BLOCK) {
                        y0--;
                    }
                    assertEquals(Material.SAND, PLAN.at(x, y0 - 1, z).material, "sugar cane on sand" + at);
                    boolean water = false;
                    for (int[] side : SIDES) {
                        CtfMaps.Piece next = PLAN.at(x + side[0], y0 - 1, z + side[1]);
                        water |= next != null && next.material == Material.STATIONARY_WATER;
                    }
                    assertTrue(water, "sugar cane by the water" + at);
                    int height = 0;
                    for (int cy = y0; PLAN.at(x, cy, z) != null && PLAN.at(x, cy, z).material == Material.SUGAR_CANE_BLOCK; cy++) {
                        height++;
                    }
                    assertEquals(3, height, "sugar cane full grown" + at);
                    break;
                }
                case WATER_LILY:
                    assertTrue(under != null && under.material == Material.STATIONARY_WATER, "a lily pad on the water" + at);
                    break;
                case DOUBLE_PLANT:
                case SOIL:
                case BED_BLOCK:
                case WATER:
                case LAVA:
                case STATIONARY_LAVA:
                case WOODEN_DOOR:
                case SPRUCE_DOOR:
                case VINE:
                case REDSTONE_ORE:
                case BURNING_FURNACE:
                case SAPLING:
                case CROPS:
                case FIRE:
                case CACTUS:
                case SNOW:
                case ICE:
                    throw new AssertionError(material + " changes by itself" + at);
                default:
                    break;
            }
        }
    }

    @Test
    void everyBlockStandsBetweenTheVoidAndTheBuildLimit() {
        for (long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            assertTrue(y > BedHuntMap.VOID_Y && y <= BedHuntMap.BUILD_LIMIT, "y " + y);
            assertTrue(Math.abs(Instance.xOf(key)) <= 80 && Math.abs(Instance.zOf(key)) <= 80, "within 80 blocks");
        }
        assertTrue(BedHuntMap.SPECTATORS_Y < BedHuntMap.BUILD_LIMIT);
    }

    /**
     * The blocks of the map are those of the world the test server has (made with them): the game
     * puts its outcrops, its chests and its workbenches for one game, the world stays where it is.
     */
    @Test
    @SuppressWarnings("deprecation") // Material#getId: a print of the plan that does not hang on the order of the enum
    void thePlanIsTheOneOfTheWorldMadeAlready() {
        long print = 17;
        for (Map.Entry<Long, CtfMaps.Piece> entry : new TreeMap<>(PLAN.blocks).entrySet()) {
            print = print * 1_000_003L + (entry.getKey() ^ ((long) entry.getValue().material.getId() << 4 | entry.getValue().data));
        }
        assertEquals(71458, PLAN.blocks.size());
        assertEquals(308448439307531076L, print);
    }

    @Test
    void theBuildingsAndTheCampsAreKeptWhole() {
        BedHuntMap.Survey survey = BedHuntMap.survey();
        for (int side = -1; side <= 1; side += 2) {
            MapPoint spawn = BedHuntMap.spawn(side);
            assertTrue(survey.kept(spawn.blockX(), spawn.blockZ()), "the camp");
            MapPoint tent = BedHuntMap.campBed(side);
            assertTrue(survey.kept(tent.blockX(), tent.blockZ()), "the tent");
        }
        int[][] buildings = {{0, 0}, {BedHuntMap.VILLAGE_X, BedHuntMap.VILLAGE_Z}, {BedHuntMap.CABIN_X, BedHuntMap.CABIN_Z},
            {BedHuntMap.TOWER_X, BedHuntMap.TOWER_Z}, {BedHuntMap.FARM_X, BedHuntMap.FARM_Z}};
        for (int[] building : buildings) {
            assertTrue(survey.kept(building[0], building[1]), building[0] + " " + building[1]);
        }
        assertFalse(survey.kept(BedHuntMap.MINE_X1 + 2, BedHuntMap.MINE_Z1 + 2), "the mine is dug as any rock");
        assertTrue(survey.kept(1000, 0), "out of the map");
        for (MapPoint chest : WILDS.d.chests) {
            boolean grotto = Math.hypot(chest.blockX() - BedHuntMap.GROTTO_X, chest.blockZ() - BedHuntMap.GROTTO_Z) < 4;
            assertTrue(grotto || survey.kept(chest.blockX(), chest.blockZ()), "a chest of a building or a camp");
        }
    }

    /**
     * Dig out every block the game lets go, all at once: no hole opens onto the void, nor onto the air
     * under the ground of another column; what is under or beside a hole is a block or another hole,
     * the cave, or the open air over the ground.
     */
    @Test
    void nobodyDigsThroughToTheVoid() {
        BedHuntMap.Survey survey = BedHuntMap.survey();
        Map<Long, Integer> bottom = new HashMap<>();
        Map<Long, Integer> top = new HashMap<>();
        for (long key : PLAN.blocks.keySet()) {
            long column = Instance.key(Instance.xOf(key), 0, Instance.zOf(key));
            bottom.merge(column, Instance.yOf(key), Math::min);
            top.merge(column, Instance.yOf(key), Math::max);
        }
        int dug = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            if (!BedHuntGame.NATURAL.contains(entry.getValue().material) || !BedHuntMap.inValley(x + 0.5, z + 0.5)
                    || survey.kept(x, z) || !survey.holds(x, y, z)) {
                continue;
            }
            dug++;
            String at = " at " + x + " " + y + " " + z;
            for (int[] next : new int[][] {{x, y - 1, z}, {x + 1, y, z}, {x - 1, y, z}, {x, y, z + 1}, {x, y, z - 1}}) {
                Integer low = bottom.get(Instance.key(next[0], 0, next[2]));
                assertNotNull(low, "a column of the map beside" + at);
                assertTrue(next[1] >= low, "the ground stays under and beside the hole" + at);
            }
            assertTrue(y > bottom.get(Instance.key(x, 0, z)), "never the lowest block of a column" + at);
        }
        assertTrue(dug > 20_000, "most of the valley is dug: " + dug);
        int[] spot = survey.ground.get(0);
        assertTrue(survey.holds(spot[0], spot[1], spot[2]), "the top of the open ground goes");
    }

    @Test
    void theOpenGroundHoldsTheOutcropsTheBuriedChestsAndTheWorkbenches() {
        BedHuntMap.Survey survey = BedHuntMap.survey();
        assertTrue(survey.ground.size() > 1000, "open ground: " + survey.ground.size());
        for (int[] spot : survey.ground) {
            String at = " at " + spot[0] + " " + spot[1] + " " + spot[2];
            assertTrue(BedHuntMap.inValley(spot[0], spot[2]), "in the valley" + at);
            assertFalse(survey.kept(spot[0], spot[2]), "off the buildings and the camps" + at);
            assertTrue(PLAN.solid(spot[0], spot[1], spot[2]), "on the ground" + at);
            CtfMaps.Piece over = PLAN.at(spot[0], spot[1] + 1, spot[2]);
            assertTrue(over == null || BedHuntMap.Survey.PLANTS.contains(over.material), "nothing on it but plants" + at);
            assertFalse(WILDS.water(spot[0], spot[2]), "dry" + at);
        }
        int heights = 0;
        int middle = 0;
        for (int[] spot : survey.outcrops) {
            assertTrue(survey.sides(spot[0], spot[1], spot[2]).size() >= 3);
            heights += BedHuntMap.onHeights(spot[0], spot[1], spot[2]) ? 1 : 0;
            middle += BedHuntMap.inMiddle(spot[0], spot[2]) ? 1 : 0;
        }
        System.out.println("Bed Hunt open ground " + survey.ground.size() + ", outcrops " + survey.outcrops.size()
                + " (heights " + heights + ", middle " + middle + ")");
        assertTrue(survey.outcrops.size() >= 6 * (BedHuntGame.IRON_OUTCROPS + BedHuntGame.GOLD_OUTCROPS), "room for the outcrops");
        assertTrue(heights >= 3, "the diamonds high on the Crag: " + heights);
        assertTrue(middle >= 6, "the diamonds round the Great Oak: " + middle);
        int exposed = BedHuntGame.only(survey.ground, spot -> BedHuntMap.exposed(spot[0], spot[1], spot[2])).size();
        assertTrue(exposed >= 30, "the buried treasures of the exposed places: " + exposed);
        assertEquals(BedHuntMap.Survey.LANDMARKS.length, survey.benches.size(), "a workbench by each landmark");
        for (int i = 0; i < survey.benches.size(); i++) {
            int[] bench = survey.benches.get(i);
            int[] landmark = BedHuntMap.Survey.LANDMARKS[i];
            assertTrue(Math.hypot(bench[0] - landmark[0], bench[2] - landmark[1]) <= 16, "by its landmark " + i);
            assertTrue(PLAN.solid(bench[0], bench[1] - 1, bench[2]), "on the ground " + i);
            assertTrue(WALK.reached.containsKey(Instance.key(bench[0], bench[1] + 1, bench[2]))
                    || WALK.reached.containsKey(Instance.key(bench[0] + 1, bench[1], bench[2]))
                    || WALK.reached.containsKey(Instance.key(bench[0] - 1, bench[1], bench[2]))
                    || WALK.reached.containsKey(Instance.key(bench[0], bench[1], bench[2] + 1))
                    || WALK.reached.containsKey(Instance.key(bench[0], bench[1], bench[2] - 1)), "reached on foot " + i);
        }
        // the plants of the open ground make no difference to the plan
        assertEquals(survey.ground.size(), new BedHuntMap.Survey(WILDS).ground.size());
    }

    @Test
    void theMapIsTheSameEachTime() {
        CtfMaps.Plan again = BedHuntMap.plan();
        assertEquals(PLAN.blocks.size(), again.blocks.size());
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            CtfMaps.Piece other = again.blocks.get(entry.getKey());
            assertNotNull(other);
            assertEquals(entry.getValue().material, other.material);
            assertEquals(entry.getValue().data, other.data);
        }
    }

    /**
     * Where a player goes on foot from the red camp, with no block of his own: the block of his
     * feet, walking, stepping up one block, falling, climbing the ladders, swimming. The chests of
     * the game are blocks.
     */
    static final class Walk {
        /** Each place reached, with the places it leads to. */
        final Map<Long, List<Long>> reached = new HashMap<>();
        private final Set<Long> chests = new HashSet<>();

        Walk() {
            for (MapPoint chest : chests()) {
                chests.add(Instance.key(chest.blockX(), chest.blockY(), chest.blockZ()));
            }
            MapPoint red = BedHuntMap.spawn(-1);
            long start = Instance.key(red.blockX(), red.blockY(), red.blockZ());
            ArrayDeque<Long> queue = new ArrayDeque<>();
            reached.put(start, new ArrayList<>());
            queue.add(start);
            while (!queue.isEmpty()) {
                long key = queue.poll();
                List<Long> next = moves(Instance.xOf(key), Instance.yOf(key), Instance.zOf(key));
                reached.get(key).addAll(next);
                for (long to : next) {
                    if (!reached.containsKey(to)) {
                        reached.put(to, new ArrayList<>());
                        queue.add(to);
                    }
                }
            }
        }

        /** The places from which this one is reached. */
        Set<Long> reaching(long goal) {
            Map<Long, List<Long>> from = new HashMap<>();
            for (Map.Entry<Long, List<Long>> entry : reached.entrySet()) {
                for (long to : entry.getValue()) {
                    from.computeIfAbsent(to, k -> new ArrayList<>()).add(entry.getKey());
                }
            }
            Set<Long> seen = new HashSet<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            seen.add(goal);
            queue.add(goal);
            while (!queue.isEmpty()) {
                for (long before : from.getOrDefault(queue.poll(), new ArrayList<>())) {
                    if (seen.add(before)) {
                        queue.add(before);
                    }
                }
            }
            return seen;
        }

        private boolean chest(int x, int y, int z) {
            return chests.contains(Instance.key(x, y, z));
        }

        private boolean through(int x, int y, int z) {
            CtfMaps.Piece piece = PLAN.at(x, y, z);
            return !chest(x, y, z) && (piece == null || THROUGH.contains(piece.material));
        }

        private boolean is(int x, int y, int z, Material material) {
            CtfMaps.Piece piece = PLAN.at(x, y, z);
            return piece != null && piece.material == material;
        }

        /** Something to stand on at this block (the feet over it): a block, the water where one swims. */
        private boolean floor(int x, int y, int z) {
            if (chest(x, y, z)) {
                return true;
            }
            CtfMaps.Piece piece = PLAN.at(x, y, z);
            return piece != null && (piece.material == Material.STATIONARY_WATER
                    || !THROUGH.contains(piece.material) && !TALL.contains(piece.material));
        }

        private boolean held(int x, int y, int z) {
            return is(x, y, z, Material.LADDER) || is(x, y, z, Material.STATIONARY_WATER);
        }

        /** True if a player can be with his feet in this block. */
        boolean valid(int x, int y, int z) {
            return through(x, y, z) && through(x, y + 1, z) && (floor(x, y - 1, z) || held(x, y, z));
        }

        private List<Long> moves(int x, int y, int z) {
            List<Long> moves = new ArrayList<>();
            boolean jump = through(x, y + 2, z);
            for (int[] side : SIDES) {
                int nx = x + side[0];
                int nz = z + side[1];
                if (valid(nx, y, nz)) {
                    moves.add(Instance.key(nx, y, nz));
                } else if (through(nx, y, nz) && through(nx, y + 1, nz)) {
                    for (int fy = y - 1; fy > BedHuntMap.VOID_Y; fy--) {
                        if (valid(nx, fy, nz)) {
                            moves.add(Instance.key(nx, fy, nz));
                            break;
                        }
                        if (!through(nx, fy, nz)) {
                            break;
                        }
                    }
                }
                if (jump && valid(nx, y + 1, nz) && floor(nx, y, nz)) {
                    moves.add(Instance.key(nx, y + 1, nz));
                }
            }
            if (held(x, y, z) && jump && valid(x, y + 1, z)) {
                moves.add(Instance.key(x, y + 1, z));
            }
            if ((held(x, y, z) || held(x, y - 1, z)) && valid(x, y - 1, z)) {
                moves.add(Instance.key(x, y - 1, z));
            }
            return moves;
        }
    }
}
