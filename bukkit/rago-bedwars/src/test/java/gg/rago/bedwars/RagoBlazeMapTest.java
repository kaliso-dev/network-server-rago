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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * The map of Fireball Royale as players use it: the same for each side turned a quarter turn, eight
 * islands each with its bed in a defense the game frees, the gaps between its pieces (more than a
 * jump, less than an easy fireball jump), its high and covered ground, the ways on an island.
 */
class RagoBlazeMapTest {

    /** The blocks of the map: none falls (sand, gravel) or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.NETHER_BRICK, Material.QUARTZ_BLOCK, Material.NETHERRACK,
            Material.COAL_BLOCK, Material.GLOWSTONE, Material.STAINED_CLAY, Material.WOOL, Material.WOOD, Material.ENDER_STONE,
            Material.BED_BLOCK, Material.LADDER, Material.QUARTZ_ORE, Material.SOUL_SAND);
    /** What {@link Defense#free} frees near a bed when joined to it: the blocks a defense of a map is made of. */
    private static final Set<Material> FREED = EnumSet.of(Material.WOOL, Material.ENDER_STONE, Material.WOOD,
            Material.STAINED_GLASS, Material.GLASS, Material.STAINED_CLAY, Material.HARD_CLAY, Material.OBSIDIAN, Material.LADDER);
    private static final List<TeamColor> EIGHT = Arrays.asList(TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN,
            TeamColor.YELLOW, TeamColor.AQUA, TeamColor.WHITE, TeamColor.PINK, TeamColor.GRAY);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RagoBlazeMap.WORLD);
        RagoBlazeMap.layout(map);
        return map;
    }

    @Test
    void theMapIsTheSameForEachSideTurnedAQuarterTurn() {
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            int[] turned = RagoBlazeMap.turn(x, z, 1);
            CtfMaps.Piece other = plan.at(turned[0], y, turned[1]);
            String where = x + " " + y + " " + z;
            assertNotNull(other, "the same block a quarter turn on: " + where);
            assertEquals(piece.material, other.material, where);
            if (piece.material == Material.BED_BLOCK) {
                assertEquals(RagoBlazeMap.bedData(piece.data, 1), other.data, "a bed turns with its side: " + where);
            } else if (piece.material == Material.LADDER) {
                assertEquals(RagoBlazeMap.ladderData(piece.data, 1), other.data, "a ladder turns with its side: " + where);
            } else if (piece.material != Material.WOOL && piece.material != Material.STAINED_CLAY) {
                assertEquals(piece.data, other.data, where);
            }
        }
        assertEquals(Arrays.asList(-5, 3), toList(RagoBlazeMap.turn(3, 5, 1)), "(x, z) to (-z, x)");
        assertEquals(Arrays.asList(3, 5), toList(RagoBlazeMap.turn(3, 5, 4)), "four turns: back where it was");
        assertEquals(1, RagoBlazeMap.bedData(0, 1), "a bed towards the south turned: towards the west");
        assertEquals(8 | 0, RagoBlazeMap.bedData(8 | 3, 1), "the head stays the head; east turned: south");
        assertEquals(4, RagoBlazeMap.ladderData(3, 1), "a ladder facing south turned: facing west");
        assertEquals(2, RagoBlazeMap.ladderData(4, 1));
        assertEquals(3, RagoBlazeMap.ladderData(3, 4));
    }

    private static List<Integer> toList(int[] values) {
        return Arrays.asList(values[0], values[1]);
    }

    @Test
    void eightIslandsEachWithItsSpawnItsBedInItsDefenseAndItsChest() {
        assertTrue(MapStore.ownModesOnly(RagoBlazeMap.WORLD), "only Fireball Royale plays it, never another Bed Wars");
        assertTrue(MapStore.ownModesOnly("ragoblaze"), "whatever the case of its name");
        BedwarsMap map = map();
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        assertEquals(EIGHT, map.completeTeams(), "eight islands, the colours of Bed Wars in their order");
        Set<String> places = new HashSet<>();
        for (TeamColor color : EIGHT) {
            BedwarsMap.Team team = map.team(color);
            assertNull(team.upgrades, "no upgrade");
            assertTrue(places.add(team.spawn.blockX() + " " + team.spawn.blockZ()), color + ": an island of its own");
            // the spawn: on the team's wool, under the porch, two blocks of room
            MapPoint spawn = team.spawn;
            CtfMaps.Piece under = plan.at(spawn.blockX(), RagoBlazeMap.FLOOR, spawn.blockZ());
            assertEquals(Material.WOOL, under.material, color + ": the spawn on wool");
            assertEquals(color.woolData(), under.data, color + ": the team's wool");
            assertNull(plan.at(spawn.blockX(), RagoBlazeMap.Y, spawn.blockZ()));
            assertNull(plan.at(spawn.blockX(), RagoBlazeMap.Y + 1, spawn.blockZ()));
            assertNotNull(plan.at(spawn.blockX(), RagoBlazeMap.FLOOR + 4, spawn.blockZ()), color + ": under the porch");
            assertSame(team.spawn, team.shop, color + ": no shop");
            // the spawn faces the middle
            double ahead = Math.toRadians(spawn.yaw());
            double lookX = -Math.sin(ahead);
            double lookZ = Math.cos(ahead);
            assertTrue(lookX * (0.5 - spawn.x()) + lookZ * (0.5 - spawn.z()) > 40, color + ": facing the middle");
            // the bed, its head towards the middle
            List<int[]> halves = bed(plan, team.bed);
            assertEquals(2, halves.size(), color + ": a whole bed");
            int[] head = halves.get(1);
            assertTrue(Math.abs(head[0] - 0.5) + Math.abs(head[1] - 0.5) < Math.abs(team.bed.blockX() - 0.5)
                    + Math.abs(team.bed.blockZ() - 0.5), color + ": the head towards the middle");
            // the chest of the island: room for it on the floor of the island, near the spawn
            MapPoint chest = team.generator;
            assertNull(plan.at(chest.blockX(), chest.blockY(), chest.blockZ()), color + ": room for the chest");
            assertTrue(plan.solid(chest.blockX(), chest.blockY() - 1, chest.blockZ()), color + ": the chest on the floor");
            assertTrue(flat(chest, spawn) < 8, color + ": the chest by the spawn");
        }
        for (TeamColor other : TeamColor.values()) {
            if (!EIGHT.contains(other)) {
                assertFalse(map.completeTeams().contains(other));
            }
        }
    }

    private static void assertSame(MapPoint expected, MapPoint actual, String message) {
        assertTrue(expected == actual, message);
    }

    private static double flat(MapPoint a, MapPoint b) {
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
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
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        for (TeamColor color : EIGHT) {
            MapPoint foot = map.team(color).bed;
            List<int[]> halves = bed(plan, foot);
            int y = foot.blockY();
            // as Defense.free does: from the bed, the blocks of a defense joined to it, near it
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
            // and nothing else near the bed a game could free, even apart from it
            for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
                long key = entry.getKey();
                if (FREED.contains(entry.getValue().material)
                        && near(halves, y, Instance.xOf(key), Instance.yOf(key), Instance.zOf(key))) {
                    assertTrue(freed.contains(key), color + ": only the defense near the bed, not " + entry.getValue().material
                            + " at " + Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
                }
            }
            // the bed is shut in: end stone all round it and over it
            for (int[] half : halves) {
                assertEquals(Material.ENDER_STONE, plan.at(half[0], y + 1, half[1]).material, color + ": end stone over the bed");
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
    void theTeamsPlayAcrossTheMiddleOrAQuarterTurnApart() {
        BedwarsMap map = map();
        assertEquals(Arrays.asList(TeamColor.RED, TeamColor.BLUE), map.playingTeams(2), "1v1 and 2v2: across the middle");
        assertEquals(Arrays.asList(TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW), map.playingTeams(4),
                "1v1v1v1: a quarter turn apart");
        assertEquals(EIGHT, map.playingTeams(8));
        MapPoint red = map.team(TeamColor.RED).spawn;
        MapPoint blue = map.team(TeamColor.BLUE).spawn;
        assertEquals(1.0, red.x() + blue.x(), 1e-9, "the same place turned half a turn round the middle block");
        assertEquals(1.0, red.z() + blue.z(), 1e-9);
        for (TeamColor color : Arrays.asList(TeamColor.RED, TeamColor.GREEN, TeamColor.BLUE, TeamColor.YELLOW)) {
            MapPoint spawn = map.team(color).spawn;
            assertEquals(Math.hypot(red.x() - 0.5, red.z() - 0.5), Math.hypot(spawn.x() - 0.5, spawn.z() - 0.5), 1e-9,
                    color + ": as far from the middle as the others");
        }
    }

    @Test
    void noPieceIsAJumpFromAnotherAndEachWayIsAFireballJump() {
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        Pieces pieces = new Pieces(plan);
        assertEquals(8 + 8 * 2 + 4 + 4 + 1, pieces.count(), "eight islands, two rocks each, four cinder rocks, four towers, the middle");
        for (int a = 0; a < pieces.count(); a++) {
            for (int b = a + 1; b < pieces.count(); b++) {
                assertTrue(pieces.gap(a, b) >= RagoBlazeMap.MIN_GAP, "no plain jump between two pieces: " + pieces.name(a)
                        + " and " + pieces.name(b) + ", " + pieces.gap(a, b));
            }
        }
        // the ways of the red island, the same for each island turned or mirrored
        int red = pieces.at(-RagoBlazeMap.ISLAND_X, -RagoBlazeMap.BED);
        int rock = pieces.at(-RagoBlazeMap.ISLAND_X + RagoBlazeMap.ROCK_IN[0], -RagoBlazeMap.ROCK[0]);
        int step = pieces.at(-RagoBlazeMap.ISLAND_X + RagoBlazeMap.ROCK_IN[1], -RagoBlazeMap.ROCK[1]);
        int middle = pieces.at(0, 0);
        int cinder = pieces.at(1, -RagoBlazeMap.CINDER);
        int aqua = pieces.at(RagoBlazeMap.ISLAND_X, -RagoBlazeMap.BED);
        int tower = pieces.at(-RagoBlazeMap.TOWER, -RagoBlazeMap.TOWER);
        int gray = pieces.at(-RagoBlazeMap.BED, -RagoBlazeMap.ISLAND_X);
        assertEquals(6, pieces.gap(red, rock), 1e-9, "the island to its first rock");
        assertEquals(Math.sqrt(65), pieces.gap(rock, step), 1e-9, "the first rock to the second");
        assertTrue(pieces.gap(step, middle) <= RagoBlazeMap.MAX_GAP, "the second rock to the middle");
        assertEquals(8, pieces.gap(red, cinder), 1e-9, "the island to the cinder rock");
        assertEquals(8, pieces.gap(cinder, aqua), 1e-9, "the cinder rock to the other island of the side");
        assertEquals(Math.sqrt(34), pieces.gap(red, tower), 1e-9, "the island to its watchtower");
        assertEquals(Math.sqrt(34), pieces.gap(tower, gray), 1e-9, "the watchtower to the island of the next side");
        // every piece a fireball jump (or a short bridge) from another, all in one map
        Set<Integer> reached = new HashSet<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        reached.add(red);
        queue.add(red);
        while (!queue.isEmpty()) {
            int from = queue.poll();
            for (int to = 0; to < pieces.count(); to++) {
                if (pieces.gap(from, to) <= RagoBlazeMap.MAX_GAP && reached.add(to)) {
                    queue.add(to);
                }
            }
        }
        assertEquals(pieces.count(), reached.size(), "from the red island, every piece by fireball jumps");
    }

    /** The pieces of the map at the height of its floor: the blocks of each, joined side by side. */
    private static final class Pieces {
        final List<List<int[]>> all = new ArrayList<>();
        final Map<Long, Integer> of = new HashMap<>();
        private final Map<Long, Double> gaps = new HashMap<>();

        Pieces(CtfMaps.Plan plan) {
            for (Long key : plan.blocks.keySet()) {
                if (Instance.yOf(key) != RagoBlazeMap.FLOOR || of.containsKey(key)) {
                    continue;
                }
                int index = all.size();
                List<int[]> blocks = new ArrayList<>();
                ArrayDeque<Long> queue = new ArrayDeque<>();
                of.put(key, index);
                queue.add(key);
                while (!queue.isEmpty()) {
                    long at = queue.poll();
                    blocks.add(new int[] {Instance.xOf(at), Instance.zOf(at)});
                    for (int[] d : SIDES) {
                        long next = Instance.key(Instance.xOf(at) + d[0], RagoBlazeMap.FLOOR, Instance.zOf(at) + d[1]);
                        if (plan.blocks.containsKey(next) && !of.containsKey(next)) {
                            of.put(next, index);
                            queue.add(next);
                        }
                    }
                }
                all.add(blocks);
            }
        }

        int count() {
            return all.size();
        }

        int at(int x, int z) {
            Integer index = of.get(Instance.key(x, RagoBlazeMap.FLOOR, z));
            assertNotNull(index, "a piece at " + x + " " + z);
            return index;
        }

        String name(int index) {
            int[] first = all.get(index).get(0);
            return "the piece of " + first[0] + " " + first[1];
        }

        /** The air between two pieces: the shortest way from the side of a block of one to the side of a block of the other. */
        double gap(int a, int b) {
            if (a == b) {
                return 0;
            }
            long key = (long) Math.min(a, b) * 1000 + Math.max(a, b);
            Double known = gaps.get(key);
            if (known != null) {
                return known;
            }
            double best = Double.MAX_VALUE;
            for (int[] p : all.get(a)) {
                for (int[] q : all.get(b)) {
                    int dx = Math.max(0, Math.abs(p[0] - q[0]) - 1);
                    int dz = Math.max(0, Math.abs(p[1] - q[1]) - 1);
                    best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
                }
            }
            gaps.put(key, best);
            return best;
        }
    }

    @Test
    void theHighGroundIsOpenAndTheLowGroundCovered() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        assertEquals(4, map.diamonds().size(), "a diamond chest on each watchtower");
        for (MapPoint roof : map.diamonds()) {
            assertNull(plan.at(roof.blockX(), roof.blockY(), roof.blockZ()), "room for the chest");
            assertEquals(Material.NETHER_BRICK, plan.at(roof.blockX(), RagoBlazeMap.TOWER_ROOF, roof.blockZ()).material,
                    "on the roof");
            for (int y = roof.blockY(); y < RagoBlazeMap.BUILD_LIMIT; y++) {
                assertNull(plan.at(roof.blockX(), y, roof.blockZ()), "in the open");
            }
            // under the roof: covered, three blocks of room
            assertNull(plan.at(roof.blockX(), RagoBlazeMap.Y, roof.blockZ()));
            assertNull(plan.at(roof.blockX(), RagoBlazeMap.Y + 2, roof.blockZ()));
            assertEquals(RagoBlazeMap.Y + 3, RagoBlazeMap.TOWER_ROOF, "a fireball jump under the roof hits it");
        }
        // the ladder of each watchtower, up through its hatch, a block behind it all the way
        for (int turns = 0; turns < 4; turns++) {
            int[] ladder = RagoBlazeMap.ladder();
            int[] at = RagoBlazeMap.turn(ladder[0], ladder[1], turns);
            int[] behind = RagoBlazeMap.turn(ladder[0], ladder[1] - 1, turns);
            for (int y = RagoBlazeMap.Y; y <= RagoBlazeMap.TOWER_ROOF; y++) {
                assertEquals(Material.LADDER, plan.at(at[0], y, at[1]).material, "the ladder up to the hatch");
                assertTrue(plan.solid(behind[0], y, behind[1]), "a block behind the ladder");
            }
            assertNull(plan.at(at[0], RagoBlazeMap.TOWER_ROOF + 1, at[1]), "out through the hatch");
        }
        assertEquals(4, map.emeralds().size(), "a middle chest in each forge");
        for (MapPoint forge : map.emeralds()) {
            assertNull(plan.at(forge.blockX(), forge.blockY(), forge.blockZ()), "room for the chest");
            assertTrue(plan.solid(forge.blockX(), RagoBlazeMap.FLOOR, forge.blockZ()));
            assertNotNull(plan.at(forge.blockX(), RagoBlazeMap.CANOPY, forge.blockZ()), "under the canopy");
            assertTrue(RagoBlazeMap.inDisc(forge.blockX(), forge.blockZ(), RagoBlazeMap.MID_RADIUS - 3), "in the middle");
        }
        // the Spire: its cap the highest ground of the map, out of reach of a jump from the floor
        for (Long key : plan.blocks.keySet()) {
            assertTrue(Instance.yOf(key) <= RagoBlazeMap.SPIRE_TOP, "the cap of the Spire the highest");
        }
        assertTrue(plan.solid(0, RagoBlazeMap.SPIRE_TOP, 0) && plan.solid(2, RagoBlazeMap.SPIRE_TOP, 2));
        assertNull(plan.at(2, RagoBlazeMap.SPIRE_TOP - 1, 2), "the cap over the column");
        assertTrue(RagoBlazeMap.SPIRE_ABOVE > 2, "out of reach of a jump");
    }

    /** The rock under each piece stays under its floor (it catches no fall) and goes deep under the islands and the Crucible. */
    @Test
    void theRockUnderThePiecesStaysUnderTheirFloors() {
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        int under = 0;
        int lowest = RagoBlazeMap.FLOOR;
        for (Long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            if (y >= RagoBlazeMap.FLOOR) {
                continue;
            }
            assertNotNull(plan.at(x, RagoBlazeMap.FLOOR, z), "under the floor of its piece: " + x + " " + y + " " + z);
            lowest = Math.min(lowest, y);
            under++;
        }
        assertTrue(under > 4000, under + " blocks of rock");
        assertTrue(lowest > RagoBlazeMap.FLOOR - RagoBlazeMap.UNDER, "no deeper than UNDER: " + lowest);
        assertTrue(lowest <= RagoBlazeMap.FLOOR - 7, "deep under the middle of the islands: " + lowest);
    }

    @Test
    void nothingFallsNorFloatsAndAllIsUnderTheBuildLimit() {
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        Set<Long> held = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        for (Long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            assertTrue(BLOCKS.contains(plan.blocks.get(key).material), "nothing falls nor pops off: " + plan.blocks.get(key).material);
            assertTrue(y < RagoBlazeMap.BUILD_LIMIT - 4, "room to build over every block: " + x + " " + y + " " + z);
            assertTrue(y > RagoBlazeMap.VOID_Y + 10, "far over the void");
            assertTrue(Math.abs(x) <= RagoBlazeMap.BACK && Math.abs(z) <= RagoBlazeMap.BACK, "in the map's bounds");
            if (y == RagoBlazeMap.FLOOR) {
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
    void fromTheSpawnAPlayerWalksRoundTheDefenseToTheFrontAndTheChest() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = RagoBlazeMap.plan();
        for (TeamColor color : EIGHT) {
            BedwarsMap.Team team = map.team(color);
            Set<Long> walked = walk(plan, team.spawn);
            MapPoint chest = team.generator;
            boolean byChest = false;
            for (int[] d : SIDES) {
                byChest |= walked.contains(Instance.key(chest.blockX() + d[0], RagoBlazeMap.Y, chest.blockZ() + d[1]));
            }
            assertTrue(byChest, color + ": to the chest");
            // the gap in the parapet, in front of the bed: the front of the island
            int[] front = front(team);
            assertTrue(walked.contains(Instance.key(front[0], RagoBlazeMap.Y, front[1])), color + ": round the defense to the front");
            for (int[] half : bed(plan, team.bed)) {
                for (int[] d : SIDES) {
                    assertFalse(walked.contains(Instance.key(half[0] + d[0], RagoBlazeMap.Y, half[1] + d[1])),
                            color + ": the bed shut in its defense");
                }
            }
        }
    }

    /** The block of the gap in the parapet of a team's island: from its bed foot, towards the head, to the front. */
    private static int[] front(BedwarsMap.Team team) {
        int dx = Integer.signum(Math.round((float) (0.5 - team.bed.x())));
        int dz = Integer.signum(Math.round((float) (0.5 - team.bed.z())));
        int along = RagoBlazeMap.BED - RagoBlazeMap.FRONT;
        if (Math.abs(team.bed.x() - 0.5) > Math.abs(team.bed.z() - 0.5)) {
            return new int[] {team.bed.blockX() + dx * along, team.bed.blockZ()};
        }
        return new int[] {team.bed.blockX(), team.bed.blockZ() + dz * along};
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
                    boolean room = plan.at(nx, ny, nz) == null && plan.at(nx, ny + 1, nz) == null
                            && (ny <= y || plan.at(x, y + 2, z) == null);
                    if (room && plan.solid(nx, ny - 1, nz)) {
                        long next = Instance.key(nx, ny, nz);
                        if (seen.add(next)) {
                            queue.add(next);
                        }
                        break;
                    }
                    if (ny < y && !(plan.at(nx, ny, nz) == null && plan.at(nx, ny + 1, nz) == null)) {
                        break;
                    }
                }
            }
        }
        return seen;
    }
}
