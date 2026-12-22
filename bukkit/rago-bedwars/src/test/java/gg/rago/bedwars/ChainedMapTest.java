package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Moorings, the map of Chained, as players use it: the same for each team turned half a turn,
 * two docks each with its bed in a defense the game frees, a gap of void to bridge with nothing on the
 * way, the quays, buoys and Mooring under the floor to land on, nothing that falls nor floats.
 */
class ChainedMapTest {

    /** The blocks of the map: none falls (sand, gravel), decays (leaves) or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.SMOOTH_BRICK, Material.WOOD, Material.STAINED_CLAY,
            Material.WOOL, Material.SEA_LANTERN, Material.COBBLE_WALL, Material.GLOWSTONE, Material.STONE, Material.COBBLESTONE,
            Material.MOSSY_COBBLESTONE, Material.LADDER, Material.SMOOTH_STAIRS, Material.STEP, Material.THIN_GLASS, Material.LOG,
            Material.FENCE, Material.IRON_FENCE, Material.HAY_BLOCK, Material.ENDER_STONE, Material.BED_BLOCK, Material.COAL_BLOCK);
    /** What {@link Defense#free} frees near a bed when joined to it: the blocks a defense of a map is made of. */
    private static final Set<Material> FREED = EnumSet.of(Material.WOOL, Material.ENDER_STONE, Material.WOOD,
            Material.STAINED_GLASS, Material.GLASS, Material.STAINED_CLAY, Material.HARD_CLAY, Material.OBSIDIAN, Material.LADDER);
    private static final List<TeamColor> TWO = Arrays.asList(TeamColor.RED, TeamColor.BLUE);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** The map under test: Rago Moorings here, its other maps in the tests that extend this one. */
    CtfMaps.Plan plan() {
        return ChainedMap.plan();
    }

    String world() {
        return ChainedMap.WORLD;
    }

    /** The blocks the map may be made of. */
    Set<Material> blocks() {
        return BLOCKS;
    }

    BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(world());
        ChainedMap.layout(map);
        return map;
    }

    @Test
    void itsNameIsItsOwnAndOnlyChainedPlaysIt() {
        assertTrue(MapStore.ownModesOnly(world()), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly(world().toLowerCase(java.util.Locale.ROOT)), "whatever the case of its name");
        assertFalse(MapStore.ownModesOnly("Chained"), "the ranked map Chained stays a map of Bed Wars");
        for (String other : Arrays.asList(RagoBlazeMap.WORLD, RailRushMap.WORLD, BridgeRaceMap.WORLD, EmeraldRushMap.WORLD,
                BedHuntMap.WORLD, BattleRoyaleMap.WORLD, TowerFastMap.WORLD, RisingVoidMap.WORLD, DemoMap.WORLD, "Chained",
                "Lighthouse", ChainedMap.WORLD.equals(world()) ? RagoGalleonsMap.WORLD : ChainedMap.WORLD)) {
            assertFalse(world().equalsIgnoreCase(other), "a name of its own, not " + other);
        }
    }

    @Test
    void theMapIsTheSameForEachTeamTurnedHalfATurn() {
        CtfMaps.Plan plan = plan();
        for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            CtfMaps.Piece other = plan.at(-x, y, -z);
            String where = x + " " + y + " " + z;
            assertNotNull(other, "the same block half a turn on: " + where);
            assertEquals(piece.material, other.material, where);
            if (piece.material != Material.WOOL && piece.material != Material.STAINED_CLAY) {
                assertEquals(ChainedMap.turned(piece.material, piece.data, 2), other.data, "turned with its team: " + where);
            }
        }
        assertEquals(1, ChainedMap.turned(Material.BED_BLOCK, 3, 2), "a bed towards the east turned: towards the west");
        assertEquals(4, ChainedMap.turned(Material.LADDER, 5, 2), "a ladder facing east turned: facing west");
        assertEquals(0, ChainedMap.turned(Material.SMOOTH_STAIRS, 1, 2), "stairs up to the west turned: up to the east");
        assertEquals(2, ChainedMap.stairsData(0, 1), "east turned a quarter: south");
        assertEquals(4 | 3, ChainedMap.stairsData(4 | 2, 2), "upside down stays");
        assertEquals(1 | 8, ChainedMap.turned(Material.LOG, 1 | 4, 1), "a log along x turned a quarter: along z");
        assertEquals(1 | 4, ChainedMap.turned(Material.LOG, 1 | 4, 2));
    }

    @Test
    void twoDocksEachWithItsSpawnItsBedAndItsDefense() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = plan();
        assertEquals(TWO, map.completeTeams(), "red and blue");
        assertEquals(TWO, map.playingTeams(2));
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "Bed Fight: no forge");
        assertEquals(ChainedMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(ChainedMap.VOID_Y, map.voidY());
        MapPoint red = map.team(TeamColor.RED).spawn;
        MapPoint blue = map.team(TeamColor.BLUE).spawn;
        assertEquals(1.0, red.x() + blue.x(), 1e-9, "the same place turned half a turn round the middle block");
        assertEquals(1.0, red.z() + blue.z(), 1e-9);
        double apart = Math.hypot(red.x() - blue.x(), red.z() - blue.z());
        assertTrue(apart > 38 && apart < 46, "spawns about forty blocks apart, as on the known Bed Fight maps: " + apart);
        for (TeamColor color : TWO) {
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            assertNull(team.upgrades, "no upgrade");
            CtfMaps.Piece under = plan.at(spawn.blockX(), ChainedMap.FLOOR, spawn.blockZ());
            assertEquals(Material.WOOL, under.material, color + ": the spawn on wool");
            assertEquals(color.woolData(), under.data, color + ": the team's wool");
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                assertNull(plan.at(spawn.blockX() + d[0], ChainedMap.Y, spawn.blockZ() + d[1]), color + ": room round the spawn");
                assertNull(plan.at(spawn.blockX() + d[0], ChainedMap.Y + 1, spawn.blockZ() + d[1]));
            }
            assertTrue(team.spawn == team.shop && team.spawn == team.generator, color + ": no shop, no forge");
            // facing the other dock
            double ahead = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(ahead) * (0.5 - spawn.x()) + Math.cos(ahead) * (0.5 - spawn.z()) > 15, color + ": facing the middle");
            List<int[]> halves = bed(plan, team.bed);
            assertEquals(2, halves.size(), color + ": a whole bed");
            assertTrue(Math.abs(halves.get(1)[0]) < Math.abs(halves.get(0)[0]), color + ": its head towards the middle");
            for (int[] half : halves) {
                assertEquals(Material.ENDER_STONE, plan.at(half[0], ChainedMap.Y + 1, half[1]).material, color + ": end stone over it");
            }
        }
    }

    /** The two halves of the bed whose foot is at this point (foot first), from the plan. */
    private static List<int[]> bed(CtfMaps.Plan plan, MapPoint foot) {
        List<int[]> halves = new ArrayList<>();
        CtfMaps.Piece piece = plan.at(foot.blockX(), foot.blockY(), foot.blockZ());
        if (piece == null || piece.material != Material.BED_BLOCK || (piece.data & 8) != 0) {
            return halves;
        }
        int[][] towards = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        int[] d = towards[piece.data & 3];
        halves.add(new int[] {foot.blockX(), foot.blockZ()});
        CtfMaps.Piece head = plan.at(foot.blockX() + d[0], foot.blockY(), foot.blockZ() + d[1]);
        if (head != null && head.material == Material.BED_BLOCK && head.data == ((piece.data & 3) | 8)) {
            halves.add(new int[] {foot.blockX() + d[0], foot.blockZ() + d[1]});
        }
        return halves;
    }

    @Test
    void nearTheBedsTheGameFreesTheDefenseAndNothingElse() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = plan();
        for (TeamColor color : TWO) {
            MapPoint foot = map.team(color).bed;
            List<int[]> halves = bed(plan, foot);
            int y = foot.blockY();
            Set<Long> freed = new HashSet<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            for (int[] half : halves) {
                queue.add(Instance.key(half[0], y, half[1]));
            }
            while (!queue.isEmpty()) {
                long key = queue.poll();
                for (int[] d : AROUND) {
                    int nx = Instance.xOf(key) + d[0];
                    int ny = Instance.yOf(key) + d[1];
                    int nz = Instance.zOf(key) + d[2];
                    CtfMaps.Piece piece = plan.at(nx, ny, nz);
                    if (piece != null && FREED.contains(piece.material) && near(halves, y, nx, ny, nz)
                            && freed.add(Instance.key(nx, ny, nz))) {
                        queue.add(Instance.key(nx, ny, nz));
                    }
                }
            }
            int planks = 0;
            int endStone = 0;
            for (long key : freed) {
                Material material = plan.blocks.get(key).material;
                planks += material == Material.WOOD ? 1 : 0;
                endStone += material == Material.ENDER_STONE ? 1 : 0;
            }
            assertEquals(22, endStone, color + ": the end stone round the bed, freed");
            assertEquals(66, planks, color + ": the planks round the end stone, freed");
            assertEquals(88, freed.size(), color + ": the defense and nothing else");
            for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
                long key = entry.getKey();
                if (FREED.contains(entry.getValue().material)
                        && near(halves, y, Instance.xOf(key), Instance.yOf(key), Instance.zOf(key))) {
                    assertTrue(freed.contains(key), color + ": only the defense near the bed, not " + entry.getValue().material
                            + " at " + Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
                }
            }
        }
    }

    /** Near a half of the bed as {@link Defense} counts it: from its height up, within its reach on each axis. */
    private static boolean near(List<int[]> halves, int y, int x, int by, int z) {
        for (int[] half : halves) {
            if (by >= y && by - y <= Defense.REACH && Math.abs(x - half[0]) <= Defense.REACH
                    && Math.abs(z - half[1]) <= Defense.REACH) {
                return true;
            }
        }
        return false;
    }

    @Test
    void theVoidBetweenTheFrontsIsToBridgeWithPlacesToLandUnderIt() {
        CtfMaps.Plan plan = plan();
        assertEquals(29, ChainedMap.GAP, "the gap of the known Bed Fight maps, about thirty blocks");
        for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            if (Math.abs(x) < ChainedMap.FRONT && y >= ChainedMap.FLOOR) {
                assertEquals(Material.LADDER, entry.getValue().material, "nothing on the way at the floor's height but the top"
                        + " of a ladder against its front: " + x + " " + y + " " + Instance.zOf(entry.getKey()));
                assertEquals(ChainedMap.FRONT - 1, Math.abs(x));
            }
        }
        // each front nineteen blocks wide, wider than two players tied side by side
        int wide = 0;
        for (int z = -ChainedMap.HALF; z <= ChainedMap.HALF; z++) {
            wide += plan.solid(-ChainedMap.FRONT, ChainedMap.FLOOR, z) ? 1 : 0;
        }
        assertEquals(19, wide);
        // the buoys and the Mooring: ground to land on, a block or four under the floor
        for (int z : new int[] {-ChainedMap.BUOY_Z, ChainedMap.BUOY_Z}) {
            assertEquals(Material.SEA_LANTERN, plan.at(0, ChainedMap.BUOY_Y, z).material);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    assertTrue(plan.solid(dx, ChainedMap.BUOY_Y, z + dz), "a buoy of three by three");
                    assertNull(plan.at(dx, ChainedMap.BUOY_Y + 1, z + dz), "the floor's height free over it");
                }
            }
        }
        assertEquals(Material.SEA_LANTERN, plan.at(0, ChainedMap.MOORING_Y, 0).material);
        for (int y = ChainedMap.MOORING_Y + 1; y <= ChainedMap.BUILD_LIMIT; y++) {
            assertNull(plan.at(0, y, 0), "open over the Mooring");
        }
        // under each front: two catwalks four blocks down, a ladder up from each, a block behind it all the way
        for (int side : new int[] {-1, 1}) {
            for (int sign : new int[] {-1, 1}) {
                int x = side * (ChainedMap.FRONT - 1);
                int z = side * sign * ChainedMap.LADDER_Z;
                assertTrue(plan.solid(x, ChainedMap.CATWALK_Y, z), "the catwalk under the ladder");
                for (int y = ChainedMap.CATWALK_Y + 1; y <= ChainedMap.FLOOR; y++) {
                    assertEquals(Material.LADDER, plan.at(x, y, z).material, "up to the deck");
                    assertTrue(plan.solid(side * ChainedMap.FRONT, y, z), "a block behind the ladder");
                }
                assertNull(plan.at(x, ChainedMap.Y, z), "out at the top");
            }
        }
    }

    @Test
    void nothingFallsNorFloatsAndAllIsOverTheVoid() {
        CtfMaps.Plan plan = plan();
        Set<Long> held = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        for (Long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            String where = x + " " + y + " " + z;
            assertTrue(blocks().contains(plan.blocks.get(key).material), "nothing falls nor pops off: " + plan.blocks.get(key).material);
            assertTrue(y > ChainedMap.VOID_Y + 10, "far over the void: " + where);
            assertTrue(y < 256, "under the top of the world");
            assertTrue(y <= ChainedMap.BUILD_LIMIT || Math.abs(x) >= ChainedMap.HIGH_BEHIND,
                    "over the build limit only behind the beds: " + where);
            assertTrue(Math.abs(x) <= ChainedMap.BACK && Math.abs(z) <= ChainedMap.HALF, "in the map's bounds: " + where);
            boolean top = y == ChainedMap.FLOOR || (y == ChainedMap.BUOY_Y && Math.abs(x) <= 1)
                    || (y == ChainedMap.MOORING_Y && Math.abs(x) <= 1 && Math.abs(z) <= 1);
            if (top) {
                held.add(key);
                queue.add(key);
            }
        }
        while (!queue.isEmpty()) {
            long key = queue.poll();
            for (int[] d : AROUND) {
                long next = Instance.key(Instance.xOf(key) + d[0], Instance.yOf(key) + d[1], Instance.zOf(key) + d[2]);
                if (plan.blocks.containsKey(next) && held.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (Long key : plan.blocks.keySet()) {
            assertTrue(held.contains(key), "held by a piece: " + Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
        }
    }

    @Test
    void fromTheSpawnAPlayerWalksRoundTheDefenseToTheFrontAndTheBack() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = plan();
        for (TeamColor color : TWO) {
            BedwarsMap.Team team = map.team(color);
            int side = team.spawn.x() < 0 ? -1 : 1;
            Set<Long> walked = walk(plan, team.spawn);
            for (int z = -9; z <= 9; z++) {
                assertTrue(walked.contains(Instance.key(side * ChainedMap.FRONT, ChainedMap.Y, z)),
                        color + ": to the whole front, " + z);
            }
            // behind the defense, on the raised quay up its stairs
            assertTrue(walked.contains(Instance.key(side * (ChainedMap.BED + 4), ChainedMap.Y, 0)), color + ": round the defense");
            assertTrue(walked.contains(Instance.key(side * (ChainedMap.BACK - 1), ChainedMap.Y + 1, 0)), color + ": up on the quay");
            for (int[] half : bed(plan, team.bed)) {
                for (int[] d : SIDES) {
                    assertFalse(walked.contains(Instance.key(half[0] + d[0], ChainedMap.Y, half[1] + d[1])),
                            color + ": the bed shut in its defense");
                }
            }
        }
    }

    /** Where a player goes from a place without blocks: a step, a jump up one block, a drop of three blocks at most. */
    private static Set<Long> walk(CtfMaps.Plan plan, MapPoint from) {
        long start = Instance.key(from.blockX(), from.blockY(), from.blockZ());
        Set<Long> seen = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            long key = queue.poll();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            for (int[] d : SIDES) {
                int nx = x + d[0];
                int nz = z + d[1];
                for (int ny = y + 1; ny >= y - 3; ny--) {
                    boolean room = passable(plan, nx, ny, nz) && passable(plan, nx, ny + 1, nz)
                            && (ny <= y || passable(plan, x, y + 2, z));
                    if (room && plan.solid(nx, ny - 1, nz)) {
                        long next = Instance.key(nx, ny, nz);
                        if (seen.add(next)) {
                            queue.add(next);
                        }
                        break;
                    }
                    if (ny < y && !(passable(plan, nx, ny, nz) && passable(plan, nx, ny + 1, nz))) {
                        break;
                    }
                }
            }
        }
        return seen;
    }

    private static boolean passable(CtfMaps.Plan plan, int x, int y, int z) {
        return plan.at(x, y, z) == null;
    }
}
