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
