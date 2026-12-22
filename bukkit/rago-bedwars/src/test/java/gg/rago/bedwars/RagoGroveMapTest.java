package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Grove, the second map made for Rising Void, as the game and its players would use it: the frame
 * of the first map that {@link RisingVoidGame} reads, the same from each start, each structure in play
 * a while before the void takes it, nothing that floats but the mushrooms, nothing over the spawns.
 * Not played by any mode yet.
 */
class RagoGroveMapTest {

    private static final BedwarsSettings.RisingVoidRules RULES = BedwarsSettings.RisingVoidRules.DEFAULT;
    /** The blocks of the map: none falls (sand, gravel), grows (vines) or pops off a wall (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.GRASS, Material.DIRT, Material.STONE,
            Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.SMOOTH_BRICK, Material.LOG, Material.LEAVES,
            Material.WOOD, Material.SPRUCE_FENCE, Material.LADDER, Material.GLOWSTONE, Material.GOLD_BLOCK,
            Material.HUGE_MUSHROOM_1, Material.LONG_GRASS, Material.YELLOW_FLOWER, Material.RED_ROSE,
            Material.STAINED_CLAY);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int FLOOR = RagoGroveMap.FLOOR;
    private static final CtfMaps.Plan PLAN = RagoGroveMap.plan();

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RagoGroveMap.WORLD);
        RagoGroveMap.layout(map);
        return map;
    }

    @Test
    void theFrameOfTheFirstMapThatTheGameReads() {
        BedwarsMap map = map();
        BedwarsMap first = new BedwarsMap(RisingVoidMap.WORLD);
        RisingVoidMap.layout(first);
        assertTrue(map.playable());
        assertEquals(4, map.sides(), "1v1, 2v2 and 1v1v1v1");
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no generator");
        assertTrue(map.voidY() < RagoGroveMap.BOTTOM, "the void of the map under the island");
        assertEquals(RisingVoidMap.BUILD_LIMIT, map.buildLimit());
        for (TeamColor color : RisingVoidMap.COLORS) {
            MapPoint spawn = map.team(color).spawn;
            MapPoint same = first.team(color).spawn;
            assertEquals(same.x(), spawn.x(), 1e-9, color + ": the spawn of the first map");
            assertEquals(same.z(), spawn.z(), 1e-9);
            assertEquals(same.yaw(), spawn.yaw(), 1e-6);
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertEquals(Material.STAINED_CLAY, under.material, color + " on a square of its colour");
            assertEquals(color.woolData(), under.data);
            // nothing over a start: room to jump and to build up
            for (int y = RagoGroveMap.Y; y < RagoGroveMap.CROWN + 2; y++) {
                assertNull(PLAN.at(spawn.blockX(), y, spawn.blockZ()), color + " at " + y);
            }
        }
        // the island: its edge at the radius of the first, thinner below, nothing under its bottom
        assertNotNull(PLAN.at(RagoGroveMap.RADIUS, FLOOR, 0), "the edge of the top");
        assertNull(PLAN.at(RagoGroveMap.RADIUS, RagoGroveMap.BOTTOM, 0), "thinner below");
        assertNotNull(PLAN.at(0, RagoGroveMap.BOTTOM, 0), "the bottom under the middle");
        for (long key : PLAN.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            assertTrue(y >= RagoGroveMap.BOTTOM, "nothing under the bottom the void eats first: " + x + " " + y + " " + z);
            assertTrue(RisingVoidMap.inArena(x, z), "in the arena, where the void and the edge eat it: " + x + " " + y + " " + z);
        }
    }

    @Test
    void theMapIsTheSameFromEachStart() {
        for (Map.Entry<Long, CtfMaps.Piece> block : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(block.getKey());
            int y = Instance.yOf(block.getKey());
            int z = Instance.zOf(block.getKey());
            CtfMaps.Piece piece = block.getValue();
            int[] at = RisingVoidMap.turned(x, z, 1);
            CtfMaps.Piece turned = PLAN.at(at[0], y, at[1]);
            String where = x + " " + y + " " + z;
            assertNotNull(turned, "a quarter turn of " + where);
            assertEquals(piece.material, turned.material, where);
            if (piece.material != Material.STAINED_CLAY) {
                assertEquals(QuarterTurn.data(piece.material, piece.data, 1), turned.data, where);
            }
        }
    }

    /** As the first map: each structure in reach a while before the void eats it, and always some ground in reach. */
    @Test
    void eachStructureComesIntoPlayBeforeTheVoidTakesIt() {
        for (int top : new int[] {FLOOR, RagoGroveMap.BOUGH, RagoGroveMap.BRANCH, RagoGroveMap.CANOPY, RagoGroveMap.CROWN}) {
            int reached = Math.max(RagoGroveMap.BOTTOM - 1, top - 1 - RULES.height);
            assertTrue(top - reached >= 4, "height " + top + ": " + (top - reached) + " rises of the void in play");
        }
        int highest = 0;
        for (long key : PLAN.blocks.keySet()) {
            highest = Math.max(highest, Instance.yOf(key));
        }
        assertEquals(RagoGroveMap.CROWN + 1, highest, "the golden apples the highest");
        for (int voidTop = RagoGroveMap.BOTTOM - 1; voidTop < highest; voidTop++) {
            boolean ground = false;
            for (long key : PLAN.blocks.keySet()) {
                int y = Instance.yOf(key);
                if (y > voidTop && y <= voidTop + RULES.height + 1) {
                    ground = true;
                    break;
                }
            }
            assertTrue(ground, "some ground of the map within reach when the void is at " + voidTop);
        }
    }

    @Test
    void theStructuresStandWhereTheyShould() {
        int bough = RagoGroveMap.BOUGH;
        int near = RagoGroveMap.HOUSE_NEAR;
        int far = RagoGroveMap.HOUSE_FAR;
        // the trunk up to the crown, the crown and its golden apples
        assertEquals(Material.LOG, PLAN.at(0, RagoGroveMap.CROWN - 1, 0).material, "the trunk");
        assertNotNull(PLAN.at(2, RagoGroveMap.CROWN, 0), "the crown");
        assertEquals(Material.GOLD_BLOCK, PLAN.at(2, RagoGroveMap.CROWN + 1, 0).material, "a golden apple");
        // a bough from the trunk to its treehouse, joined side by side all along
        int[][] blocks = RagoGroveMap.bough();
        assertTrue(PLAN.solid(blocks[0][0] - 1, bough, -blocks[0][1]), "from the trunk");
        for (int i = 0; i < blocks.length; i++) {
            assertEquals(Material.LOG, PLAN.at(blocks[i][0], bough, -blocks[i][1]).material);
            if (i > 0) {
                assertEquals(1, Math.abs(blocks[i][0] - blocks[i - 1][0]) + Math.abs(blocks[i][1] - blocks[i - 1][1]),
                        "side by side");
            }
            assertFalse(PLAN.solid(blocks[i][0], bough + 1, -blocks[i][1]), "room to stand on the bough");
            assertFalse(PLAN.solid(blocks[i][0], bough + 2, -blocks[i][1]));
        }
        int[] last = blocks[blocks.length - 1];
        assertTrue(Math.abs(last[0] - near) + Math.abs(last[1] - near) == 1, "to the treehouse");
        // the treehouse: its floor, the rail on the outer sides, open inside and towards the middle, the roof at the back
        assertEquals(Material.WOOD, PLAN.at(near, bough, -near).material);
        assertEquals(Material.SPRUCE_FENCE, PLAN.at(far, bough + 1, -near).material, "the rail");
        assertNull(PLAN.at(near, bough + 1, -near), "open inside");
        assertNull(PLAN.at(near, bough + 1, -(near + 1)));
        assertNotNull(PLAN.at(far, bough + 3, -far), "the roof");
        // the branch and its pad
        assertEquals(Material.LOG, PLAN.at(2, RagoGroveMap.BRANCH, 0).material);
        assertEquals(MapKit.LOG_X, PLAN.at(2, RagoGroveMap.BRANCH, 0).data & 12, "lying out east");
        assertEquals(MapKit.LOG_Z, PLAN.at(0, RagoGroveMap.BRANCH, 2).data & 12, "and south, turned with it");
        assertNotNull(PLAN.at(RagoGroveMap.BRANCH_OUT + 1, RagoGroveMap.BRANCH, 1), "the pad");
        assertNull(PLAN.at(RagoGroveMap.BRANCH_OUT + 1, RagoGroveMap.BRANCH + 1, 1), "room to stand on the pad");
        // the canopy: a dome on each diagonal, a gap of three blocks over each axis
        assertNotNull(PLAN.at(RagoGroveMap.DOME, RagoGroveMap.CANOPY, -RagoGroveMap.DOME));
        for (int z = -2; z >= -10; z--) {
            for (int x = -1; x <= 1; x++) {
                assertNull(PLAN.at(x, RagoGroveMap.CANOPY, z), "the gap over the axis: " + x + " " + z);
            }
        }
        assertNotNull(PLAN.at(3, RagoGroveMap.CANOPY, -RagoGroveMap.DOME), "the domes either side of it");
        assertNotNull(PLAN.at(-3, RagoGroveMap.CANOPY, -RagoGroveMap.DOME));
        // the ladders on the trunk: a block behind each, up to under the branch
        int ladders = 0;
        for (Map.Entry<Long, CtfMaps.Piece> block : PLAN.blocks.entrySet()) {
            if (block.getValue().material != Material.LADDER) {
                continue;
            }
            ladders++;
            int[][] facing = {{0, 0}, {0, 0}, {0, -1}, {0, 1}, {-1, 0}, {1, 0}};
            int[] f = facing[block.getValue().data];
            int x = Instance.xOf(block.getKey());
            int y = Instance.yOf(block.getKey());
            int z = Instance.zOf(block.getKey());
            assertEquals(Material.LOG, PLAN.at(x - f[0], y, z - f[1]).material, "the trunk behind the ladder at " + x + " " + y + " " + z);
        }
        assertEquals(4 * ((RagoGroveMap.BRANCH - RagoGroveMap.Y - 2) + (RagoGroveMap.BRANCH - bough - 1)), ladders);
        assertEquals(Material.LADDER, PLAN.at(2, RagoGroveMap.BRANCH - 1, 1).material, "up to under the branch");
    }

    @Test
    void nothingFallsGrowsNorFloatsButTwelveMushroomsInTheVoid() {
        for (Map.Entry<Long, CtfMaps.Piece> block : PLAN.blocks.entrySet()) {
            assertTrue(BLOCKS.contains(block.getValue().material), "nothing falls, grows nor pops off: " + block.getValue().material);
            if (block.getValue().material == Material.LEAVES) {
                assertTrue((block.getValue().data & MapKit.NO_DECAY) != 0, "leaves that never decay");
            }
        }
        // the pieces of the map, joined face to face: the island with its tree, and the twelve mushrooms
        Set<Long> seen = new HashSet<>();
        List<Set<Long>> pieces = new ArrayList<>();
        for (long start : PLAN.blocks.keySet()) {
            if (seen.contains(start)) {
                continue;
            }
            Set<Long> piece = new HashSet<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            queue.add(start);
            seen.add(start);
            while (!queue.isEmpty()) {
                long key = queue.poll();
                piece.add(key);
                for (int[] d : AROUND) {
                    long next = Instance.key(Instance.xOf(key) + d[0], Instance.yOf(key) + d[1], Instance.zOf(key) + d[2]);
                    if (PLAN.blocks.containsKey(next) && seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
            pieces.add(piece);
        }
        assertEquals(13, pieces.size(), "the island and twelve mushrooms");
        Set<String> mushrooms = new HashSet<>();
        for (Set<Long> piece : pieces) {
            if (piece.contains(Instance.key(0, FLOOR, 0))) {
                assertTrue(piece.contains(Instance.key(2, RagoGroveMap.CROWN + 1, 0)), "the tree on the island, its crown too");
                continue;
            }
            for (long key : piece) {
                CtfMaps.Piece block = PLAN.blocks.get(key);
                assertEquals(Material.HUGE_MUSHROOM_1, block.material, "a mushroom, nothing else, in the void");
                if (Instance.yOf(key) == RagoGroveMap.STEM_BOTTOM) {
                    int x = Instance.xOf(key);
                    int z = Instance.zOf(key);
                    assertFalse(RisingVoidMap.inDisc(x, z, RagoGroveMap.RADIUS + 1), "off the island");
                    mushrooms.add(x + " " + z);
                }
            }
        }
        assertEquals(12, mushrooms.size(), "twelve stems down to the bottom of the island");
        assertTrue(PLAN.blocks.size() < 6000, "a small map: " + PLAN.blocks.size());
    }
}
