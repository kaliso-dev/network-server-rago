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
 * Rago Olympus, the second map made for Fireball Royale, as players would use it: the same for each
 * side turned a quarter turn, eight terraces each with its bed in a defense the game frees, the gaps
 * between its pieces (more than a jump, less than an easy fireball jump), its points where Fireball
 * Royale wants them, the ways on a terrace. Not played by any mode yet.
 */
class RagoOlympusMapTest {

    /** The blocks of the map: none falls (sand, gravel) or pops off a wall (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.GRASS, Material.DIRT, Material.STONE,
            Material.SMOOTH_BRICK, Material.QUARTZ_BLOCK, Material.QUARTZ_STAIRS, Material.STEP, Material.GLOWSTONE,
            Material.GOLD_BLOCK, Material.LOG, Material.LEAVES, Material.FENCE, Material.LONG_GRASS,
            Material.YELLOW_FLOWER, Material.RED_ROSE, Material.WOOL, Material.STAINED_CLAY, Material.WOOD,
            Material.ENDER_STONE, Material.BED_BLOCK);
    /** What {@link Defense#free} frees near a bed when joined to it. */
    private static final Set<Material> FREED = EnumSet.of(Material.WOOL, Material.ENDER_STONE, Material.WOOD,
            Material.STAINED_GLASS, Material.GLASS, Material.STAINED_CLAY, Material.HARD_CLAY, Material.OBSIDIAN, Material.LADDER);
    private static final List<TeamColor> EIGHT = Arrays.asList(TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN,
            TeamColor.YELLOW, TeamColor.AQUA, TeamColor.WHITE, TeamColor.PINK, TeamColor.GRAY);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int FLOOR = RagoOlympusMap.FLOOR;
    private static final int Y = RagoOlympusMap.Y;

    private static final CtfMaps.Plan PLAN = RagoOlympusMap.plan();

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RagoOlympusMap.WORLD);
        RagoOlympusMap.layout(map);
        return map;
    }

    @Test
    void theMapIsTheSameForEachSideTurnedAQuarterTurn() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            int[] turned = RagoBlazeMap.turn(x, z, 1);
            CtfMaps.Piece other = PLAN.at(turned[0], y, turned[1]);
            String where = x + " " + y + " " + z;
            assertNotNull(other, "the same block a quarter turn on: " + where);
            assertEquals(piece.material, other.material, where);
            if (piece.material != Material.WOOL && piece.material != Material.STAINED_CLAY) {
                assertEquals(QuarterTurn.data(piece.material, piece.data, 1), other.data, where);
            }
        }
        // what turns with its side: beds, ladders, stairs, logs and pillars lying down; the rest stays
        assertEquals(1, QuarterTurn.data(Material.BED_BLOCK, 0, 1), "a bed towards the south turned: towards the west");
        assertEquals(4, QuarterTurn.data(Material.LADDER, 3, 1), "a ladder facing south turned: facing west");
        assertEquals(2, QuarterTurn.data(Material.QUARTZ_STAIRS, 0, 1), "stairs up to the east turned: up to the south");
        assertEquals(1, QuarterTurn.data(Material.QUARTZ_STAIRS, 2, 1), "up to the south turned: up to the west");
        assertEquals(3, QuarterTurn.data(Material.QUARTZ_STAIRS, 1, 1), "up to the west turned: up to the north");
        assertEquals(4, QuarterTurn.data(Material.QUARTZ_STAIRS, 3 | 4, 1), "upside down stays upside down; north turned: east");
        assertEquals(1, QuarterTurn.data(Material.QUARTZ_STAIRS, 1, 4), "four turns: as it was");
        assertEquals(MapKit.LOG_Z | MapKit.BIRCH, QuarterTurn.data(Material.LOG, MapKit.LOG_X | MapKit.BIRCH, 1),
                "a log lying east-west turned: north-south");
        assertEquals(MapKit.LOG_X, QuarterTurn.data(Material.LOG, MapKit.LOG_X, 2), "half a turn: the same axis");
        assertEquals(MapKit.OAK, QuarterTurn.data(Material.LOG, MapKit.OAK, 1), "a log standing up stays up");
        assertEquals(3, QuarterTurn.data(Material.QUARTZ_BLOCK, 4, 1), "a pillar lying east-west turned: north-south");
        assertEquals(2, QuarterTurn.data(Material.QUARTZ_BLOCK, 2, 1), "a pillar standing up stays up");
        assertEquals(14, QuarterTurn.data(Material.WOOL, 14, 1), "the rest as it is");
    }

    @Test
    void theTwoTerracesOfASideAreMirrorsOfEachOther() {
        assertEquals(1, RagoOlympusMap.mirrored(Material.QUARTZ_STAIRS, 0), "up to the east in a mirror: up to the west");
        assertEquals(4, RagoOlympusMap.mirrored(Material.QUARTZ_STAIRS, 1 | 4));
        assertEquals(2, RagoOlympusMap.mirrored(Material.QUARTZ_STAIRS, 2), "up to the south: the same");
        assertEquals(3, RagoOlympusMap.mirrored(Material.BED_BLOCK, 1), "a bed towards the west in a mirror: the east");
        assertEquals(8 | 1, RagoOlympusMap.mirrored(Material.BED_BLOCK, 8 | 3));
        assertEquals(0, RagoOlympusMap.mirrored(Material.BED_BLOCK, 0));
        // the terraces themselves: the same blocks across the middle line of each side (but the team's colours)
        MapKit.Shape terrace = RagoOlympusMap.terraceShape();
        int[] box = terrace.box();
        for (int x = box[0]; x <= box[2]; x++) {
            for (int z = box[1]; z <= box[3]; z++) {
                for (int y = FLOOR - 12; y < RagoOlympusMap.BUILD_LIMIT; y++) {
                    CtfMaps.Piece east = PLAN.at(x, y, z);
                    CtfMaps.Piece west = PLAN.at(-x, y, z);
                    String where = x + " " + y + " " + z;
                    if (east == null) {
                        assertNull(west, where);
                        continue;
                    }
                    assertNotNull(west, where);
                    assertEquals(east.material, west.material, where);
                    if (east.material != Material.WOOL && east.material != Material.STAINED_CLAY) {
                        assertEquals(RagoOlympusMap.mirrored(east.material, east.data), west.data, where);
                    }
                }
            }
        }
    }

    @Test
    void eightTerracesEachWithItsSpawnItsBedInItsDefenseAndItsChest() {
        BedwarsMap map = map();
        assertEquals(EIGHT, map.completeTeams(), "eight terraces, the colours of Bed Wars in their order");
        Set<String> places = new HashSet<>();
        for (TeamColor color : EIGHT) {
            BedwarsMap.Team team = map.team(color);
            assertNull(team.upgrades, "no upgrade");
            assertTrue(places.add(team.spawn.blockX() + " " + team.spawn.blockZ()), color + ": a terrace of its own");
            MapPoint spawn = team.spawn;
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), FLOOR, spawn.blockZ());
            assertEquals(Material.WOOL, under.material, color + ": the spawn on wool");
            assertEquals(color.woolData(), under.data, color + ": the team's wool");
            assertNull(PLAN.at(spawn.blockX(), Y, spawn.blockZ()));
            assertNull(PLAN.at(spawn.blockX(), Y + 1, spawn.blockZ()));
            assertNotNull(PLAN.at(spawn.blockX(), FLOOR + 4, spawn.blockZ()), color + ": under the portico");
            assertTrue(team.spawn == team.shop, color + ": no shop");
            double ahead = Math.toRadians(spawn.yaw());
            double lookX = -Math.sin(ahead);
            double lookZ = Math.cos(ahead);
            assertTrue(lookX * (0.5 - spawn.x()) + lookZ * (0.5 - spawn.z()) > 40, color + ": facing the middle");
            List<int[]> halves = bed(team.bed);
            assertEquals(2, halves.size(), color + ": a whole bed");
            int[] head = halves.get(1);
            assertTrue(Math.abs(head[0] - 0.5) + Math.abs(head[1] - 0.5) < Math.abs(team.bed.blockX() - 0.5)
                    + Math.abs(team.bed.blockZ() - 0.5), color + ": the head towards the middle");
            MapPoint chest = team.generator;
            assertNull(PLAN.at(chest.blockX(), chest.blockY(), chest.blockZ()), color + ": room for the chest");
            assertTrue(PLAN.solid(chest.blockX(), chest.blockY() - 1, chest.blockZ()), color + ": the chest on the floor");
            assertTrue(Math.hypot(chest.x() - spawn.x(), chest.z() - spawn.z()) < 8, color + ": the chest by the spawn");
        }
        for (TeamColor other : TeamColor.values()) {
            if (!EIGHT.contains(other)) {
                assertFalse(map.completeTeams().contains(other));
            }
        }
    }

    /** The two halves of the bed whose foot is at this point (foot first). */
    private static List<int[]> bed(MapPoint foot) {
        List<int[]> halves = new ArrayList<>();
        CtfMaps.Piece piece = PLAN.at(foot.blockX(), foot.blockY(), foot.blockZ());
        if (piece == null || piece.material != Material.BED_BLOCK || (piece.data & 8) != 0) {
            return halves;
        }
        int[][] towards = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        int[] d = towards[piece.data & 3];
        halves.add(new int[] {foot.blockX(), foot.blockZ()});
        CtfMaps.Piece head = PLAN.at(foot.blockX() + d[0], foot.blockY(), foot.blockZ() + d[1]);
        if (head != null && head.material == Material.BED_BLOCK && head.data == ((piece.data & 3) | 8)) {
            halves.add(new int[] {foot.blockX() + d[0], foot.blockZ() + d[1]});
        }
        return halves;
    }

    @Test
    void nearTheBedsTheGameFreesTheDefenseAndNothingElse() {
        BedwarsMap map = map();
        for (TeamColor color : EIGHT) {
            List<int[]> halves = bed(map.team(color).bed);
            int y = map.team(color).bed.blockY();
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
                    CtfMaps.Piece piece = PLAN.at(nx, ny, nz);
                    if (piece != null && FREED.contains(piece.material) && near(halves, y, nx, ny, nz)
                            && freed.add(Instance.key(nx, ny, nz))) {
                        queue.add(Instance.key(nx, ny, nz));
                    }
                }
            }
            int planks = 0;
            int endStone = 0;
            for (long key : freed) {
                Material material = PLAN.blocks.get(key).material;
                planks += material == Material.WOOD ? 1 : 0;
                endStone += material == Material.ENDER_STONE ? 1 : 0;
            }
            assertEquals(22, endStone, color + ": the end stone round the bed, freed");
            assertEquals(66, planks, color + ": the planks round the end stone, freed");
            assertEquals(88, freed.size(), color + ": the defense and nothing else");
            for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
                long key = entry.getKey();
                if (FREED.contains(entry.getValue().material)
                        && near(halves, y, Instance.xOf(key), Instance.yOf(key), Instance.zOf(key))) {
                    assertTrue(freed.contains(key), color + ": only the defense near the bed, not " + entry.getValue().material
                            + " at " + Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
                }
            }
            for (int[] half : halves) {
                assertEquals(Material.ENDER_STONE, PLAN.at(half[0], y + 1, half[1]).material, color + ": end stone over the bed");
            }
        }
    }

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
    }

    @Test
    void noPieceIsAJumpFromAnotherAndEachWayIsAFireballJump() {
        Pieces pieces = new Pieces();
        assertEquals(8 + 8 * 2 + 4 + 4 + 1, pieces.count(),
                "eight terraces, a garden and a stepping stone each, four altars, four shrines, the middle");
        for (int a = 0; a < pieces.count(); a++) {
            for (int b = a + 1; b < pieces.count(); b++) {
                assertTrue(pieces.gap(a, b) >= RagoOlympusMap.MIN_GAP, "no plain jump between two pieces: " + pieces.name(a)
                        + " and " + pieces.name(b) + ", " + pieces.gap(a, b));
            }
        }
        // the ways of the red terrace, the same for each terrace turned or mirrored
        int red = pieces.at(-RagoOlympusMap.ISLAND_X, -RagoOlympusMap.BED);
        int aqua = pieces.at(RagoOlympusMap.ISLAND_X, -RagoOlympusMap.BED);
        int gray = pieces.at(-RagoOlympusMap.BED, -RagoOlympusMap.ISLAND_X);
        int garden = pieces.at(-RagoOlympusMap.STEP_X[0], -RagoOlympusMap.STEP_Z[0]);
        int stone = pieces.at(-RagoOlympusMap.STEP_X[1], -RagoOlympusMap.STEP_Z[1]);
        int middle = pieces.at(0, 0);
        int altar = pieces.at(0, -RagoOlympusMap.ALTAR);
        int shrine = pieces.at(-RagoOlympusMap.SHRINE, -RagoOlympusMap.SHRINE);
        int[][] ways = {{red, garden}, {garden, stone}, {stone, middle}, {red, altar}, {altar, aqua}, {red, shrine},
            {shrine, gray}};
        for (int[] way : ways) {
            assertTrue(pieces.gap(way[0], way[1]) <= RagoOlympusMap.MAX_GAP, "a fireball jump: " + pieces.name(way[0])
                    + " to " + pieces.name(way[1]) + ", " + pieces.gap(way[0], way[1]));
        }
        Set<Integer> reached = new HashSet<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        reached.add(red);
        queue.add(red);
        while (!queue.isEmpty()) {
            int from = queue.poll();
            for (int to = 0; to < pieces.count(); to++) {
                if (pieces.gap(from, to) <= RagoOlympusMap.MAX_GAP && reached.add(to)) {
                    queue.add(to);
                }
            }
        }
        assertEquals(pieces.count(), reached.size(), "from the red terrace, every piece by fireball jumps");
    }

    /** The pieces of the map at the height of its floor: the blocks of each, joined side by side. */
    private static final class Pieces {
        final List<List<int[]>> all = new ArrayList<>();
        final Map<Long, Integer> of = new HashMap<>();
        private final Map<Long, Double> gaps = new HashMap<>();

        Pieces() {
            for (Long key : PLAN.blocks.keySet()) {
                if (Instance.yOf(key) != FLOOR || of.containsKey(key)) {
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
                        long next = Instance.key(Instance.xOf(at) + d[0], FLOOR, Instance.zOf(at) + d[1]);
                        if (PLAN.blocks.containsKey(next) && !of.containsKey(next)) {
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
            Integer index = of.get(Instance.key(x, FLOOR, z));
            assertNotNull(index, "a piece at " + x + " " + z);
            return index;
        }

        String name(int index) {
            int[] first = all.get(index).get(0);
            return "the piece of " + first[0] + " " + first[1];
        }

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
    void theDiamondsAreOnTheShrinesInTheOpenAndTheMiddleChestsUnderTheArbors() {
        BedwarsMap map = map();
        assertEquals(4, map.diamonds().size(), "a diamond chest on each shrine");
        for (MapPoint dais : map.diamonds()) {
            assertNull(PLAN.at(dais.blockX(), dais.blockY(), dais.blockZ()), "room for the chest");
            assertEquals(Material.QUARTZ_BLOCK, PLAN.at(dais.blockX(), RagoOlympusMap.DAIS, dais.blockZ()).material,
                    "on the dais");
            for (int y = dais.blockY(); y < RagoOlympusMap.BUILD_LIMIT; y++) {
                assertNull(PLAN.at(dais.blockX(), y, dais.blockZ()), "in the open");
            }
            assertEquals(RagoOlympusMap.SHRINE, Math.abs(dais.blockX()));
            assertEquals(RagoOlympusMap.SHRINE, Math.abs(dais.blockZ()), "on a corner of the square");
            // up the two steps from the floor of the shrine, a block at a time
            assertTrue(PLAN.solid(dais.blockX(), Y, dais.blockZ() + 2) || PLAN.solid(dais.blockX() + 2, Y, dais.blockZ()));
        }
        assertEquals(4, map.emeralds().size(), "a middle chest in each arbor");
        for (MapPoint arbor : map.emeralds()) {
            assertNull(PLAN.at(arbor.blockX(), arbor.blockY(), arbor.blockZ()), "room for the chest");
            assertNull(PLAN.at(arbor.blockX(), arbor.blockY() + 1, arbor.blockZ()), "room to stand by it");
            assertTrue(PLAN.solid(arbor.blockX(), FLOOR, arbor.blockZ()));
            assertNotNull(PLAN.at(arbor.blockX(), RagoOlympusMap.ARBOR_ROOF, arbor.blockZ()), "under the arbor");
            assertTrue(RagoOlympusMap.inMiddle(arbor.blockX(), arbor.blockZ()), "in the middle");
            for (int[] d : SIDES) {
                assertNull(PLAN.at(arbor.blockX() + d[0], Y, arbor.blockZ() + d[1]), "open on each side");
            }
        }
        // the gold on the temple: the highest block of the map
        for (Long key : PLAN.blocks.keySet()) {
            assertTrue(Instance.yOf(key) <= RagoOlympusMap.TEMPLE_TOP, "the temple the highest: " + Instance.yOf(key));
        }
        assertEquals(Material.GOLD_BLOCK, PLAN.at(0, RagoOlympusMap.TEMPLE_TOP, 0).material);
    }

    @Test
    void nothingFallsNorFloatsAndAllIsUnderTheBuildLimit() {
        Set<Long> held = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        for (Long key : PLAN.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            assertTrue(BLOCKS.contains(PLAN.blocks.get(key).material), "nothing falls nor pops off: " + PLAN.blocks.get(key).material);
            assertTrue(y < RagoOlympusMap.BUILD_LIMIT - 4, "room to build over every block: " + x + " " + y + " " + z);
            assertTrue(y > RagoOlympusMap.VOID_Y + 10, "far over the void");
            assertTrue(Math.abs(x) <= RagoOlympusMap.BACK && Math.abs(z) <= RagoOlympusMap.BACK, "in the map's bounds");
            if (y == FLOOR) {
                held.add(key);
                queue.add(key);
            }
        }
        while (!queue.isEmpty()) {
            long key = queue.poll();
            for (int[] d : AROUND) {
                long next = Instance.key(Instance.xOf(key) + d[0], Instance.yOf(key) + d[1], Instance.zOf(key) + d[2]);
                if (PLAN.blocks.containsKey(next) && held.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (Long key : PLAN.blocks.keySet()) {
            assertTrue(held.contains(key), "held by a piece: " + Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
        }
        // a small map for a small host
        assertTrue(PLAN.blocks.size() < 20000, "blocks: " + PLAN.blocks.size());
    }

    @Test
    void fromTheSpawnAPlayerWalksRoundTheDefenseToTheFrontAndTheChest() {
        BedwarsMap map = map();
        for (TeamColor color : EIGHT) {
            BedwarsMap.Team team = map.team(color);
            Set<Long> walked = walk(team.spawn);
            MapPoint chest = team.generator;
            boolean byChest = false;
            for (int[] d : SIDES) {
                byChest |= walked.contains(Instance.key(chest.blockX() + d[0], Y, chest.blockZ() + d[1]));
            }
            assertTrue(byChest, color + ": to the chest");
            int[] front = front(team);
            assertTrue(walked.contains(Instance.key(front[0], Y, front[1])), color + ": round the defense to the front");
            for (int[] half : bed(team.bed)) {
                for (int[] d : SIDES) {
                    assertFalse(walked.contains(Instance.key(half[0] + d[0], Y, half[1] + d[1])),
                            color + ": the bed shut in its defense");
                }
            }
        }
    }

    /** The front of a team's terrace: from its bed foot, towards the head, to the edge. */
    private static int[] front(BedwarsMap.Team team) {
        int dx = Integer.signum(Math.round((float) (0.5 - team.bed.x())));
        int dz = Integer.signum(Math.round((float) (0.5 - team.bed.z())));
        int along = RagoOlympusMap.BED - RagoOlympusMap.FRONT;
        if (Math.abs(team.bed.x() - 0.5) > Math.abs(team.bed.z() - 0.5)) {
            return new int[] {team.bed.blockX() + dx * along, team.bed.blockZ()};
        }
        return new int[] {team.bed.blockX(), team.bed.blockZ() + dz * along};
    }

    /** Where a player goes from a place without blocks: a step, a jump up one block, a drop of three blocks at most. */
    private static Set<Long> walk(MapPoint from) {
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
                    boolean room = PLAN.at(nx, ny, nz) == null && PLAN.at(nx, ny + 1, nz) == null
                            && (ny <= y || PLAN.at(x, y + 2, z) == null);
                    if (room && PLAN.solid(nx, ny - 1, nz)) {
                        long next = Instance.key(nx, ny, nz);
                        if (seen.add(next)) {
                            queue.add(next);
                        }
                        break;
                    }
                    if (ny < y && !(PLAN.at(nx, ny, nz) == null && PLAN.at(nx, ny + 1, nz) == null)) {
                        break;
                    }
                }
            }
        }
        return seen;
    }
}
