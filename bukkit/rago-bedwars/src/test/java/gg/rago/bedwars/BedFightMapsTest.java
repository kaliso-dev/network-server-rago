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
 * The maps of Bed Fight in the style of Hypixel and Minemen the plugin makes (Rago Sakura and the
 * next ones), as players use them: the same for both sides turned half a turn, each bed in a defense
 * the game frees and nothing else near it, the gaps (none a jump, the lane a bridge's), the ways of a
 * base clear of decor, nothing that falls nor floats, a small map the same at each build.
 */
class BedFightMapsTest {

    /** The blocks of the maps: none falls (sand, gravel) nor pops off its own (a torch, a vine). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.GRASS, Material.DIRT, Material.STONE,
            Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.SMOOTH_BRICK, Material.COBBLE_WALL, Material.STEP,
            Material.LOG, Material.LOG_2, Material.LEAVES, Material.LEAVES_2, Material.WOOD, Material.DARK_OAK_STAIRS,
            Material.SPRUCE_WOOD_STAIRS, Material.COAL_BLOCK, Material.QUARTZ_BLOCK, Material.GLOWSTONE, Material.NETHER_FENCE,
            Material.GOLD_BLOCK, Material.LONG_GRASS, Material.YELLOW_FLOWER, Material.RED_ROSE, Material.DEAD_BUSH,
            Material.SNOW, Material.SNOW_BLOCK, Material.PACKED_ICE, Material.SANDSTONE, Material.RED_SANDSTONE,
            Material.HARD_CLAY, Material.STAINED_CLAY, Material.WOOL, Material.ENDER_STONE, Material.BED_BLOCK,
            Material.SEA_LANTERN, Material.PRISMARINE, Material.QUARTZ_STAIRS, Material.SMOOTH_STAIRS, Material.FENCE,
            Material.SPRUCE_FENCE, Material.DARK_OAK_FENCE, Material.STONE_SLAB2, Material.WOOD_STEP, Material.MELON_BLOCK,
            Material.NETHERRACK, Material.NETHER_BRICK, Material.NETHER_BRICK_STAIRS, Material.QUARTZ_ORE, Material.SOUL_SAND);
    /** The plants and snow: no block to a player, nor to a block placed into them. */
    private static final Set<Material> PASSABLE = EnumSet.of(Material.LONG_GRASS, Material.YELLOW_FLOWER, Material.RED_ROSE,
            Material.DEAD_BUSH, Material.SNOW, Material.DOUBLE_PLANT);
    /** What {@link Defense#free} frees near a bed when joined to it: the blocks a defense of a map is made of. */
    private static final Set<Material> FREED = EnumSet.of(Material.WOOL, Material.ENDER_STONE, Material.WOOD,
            Material.STAINED_GLASS, Material.GLASS, Material.STAINED_CLAY, Material.HARD_CLAY, Material.OBSIDIAN, Material.LADDER);
    private static final List<TeamColor> TWO = Arrays.asList(TeamColor.RED, TeamColor.BLUE);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** A map and its measures. */
    private static final class Case {
        final String world;
        final java.util.function.Supplier<CtfMaps.Plan> build;
        final CtfMaps.Plan plan;
        final BedwarsMap map;
        final int floor;
        final int buildLimit;
        final int voidY;
        final int back;
        final int front;
        final int minGap;
        final int laneGap;
        final int pieces;
        /** The x of the lanes each side of the defense (the north base; the south one turned). */
        final int[] lanes;
        /** A block of the landmark in the middle, seen from both bases. */
        final int[] landmark;

        Case(String world, java.util.function.Supplier<CtfMaps.Plan> build, java.util.function.Consumer<BedwarsMap> layout,
                int floor, int buildLimit, int voidY, int back, int front, int minGap, int laneGap, int pieces, int[] lanes,
                int[] landmark) {
            this.world = world;
            this.build = build;
            this.plan = build.get();
            this.map = new BedwarsMap(world);
            layout.accept(map);
            this.floor = floor;
            this.buildLimit = buildLimit;
            this.voidY = voidY;
            this.back = back;
            this.front = front;
            this.minGap = minGap;
            this.laneGap = laneGap;
            this.pieces = pieces;
            this.lanes = lanes;
            this.landmark = landmark;
        }

        int y() {
            return floor + 1;
        }

        boolean passable(int x, int y, int z) {
            CtfMaps.Piece piece = plan.at(x, y, z);
            return piece == null || PASSABLE.contains(piece.material);
        }

        @Override
        public String toString() {
            return world;
        }
    }

    private static List<Case> cases() {
        List<Case> cases = new ArrayList<>();
        cases.add(new Case(RagoSakuraMap.WORLD, RagoSakuraMap::plan, RagoSakuraMap::layout, RagoSakuraMap.FLOOR,
                RagoSakuraMap.BUILD_LIMIT, RagoSakuraMap.VOID_Y, RagoSakuraMap.BACK, RagoSakuraMap.FRONT, RagoSakuraMap.MIN_GAP,
                RagoSakuraMap.LANE_GAP, RagoSakuraMap.PIECES, new int[] {-4, 4},
                new int[] {0, RagoSakuraMap.SPIRE, 0}));
        cases.add(new Case(RagoMesaMap.WORLD, RagoMesaMap::plan, RagoMesaMap::layout, RagoMesaMap.FLOOR,
                RagoMesaMap.BUILD_LIMIT, RagoMesaMap.VOID_Y, RagoMesaMap.BACK, RagoMesaMap.FRONT, RagoMesaMap.MIN_GAP,
                RagoMesaMap.LANE_GAP, RagoMesaMap.PIECES, new int[] {-4, 4}, new int[] {0, RagoMesaMap.ARCH_TOP, 0}));
        cases.add(new Case(RagoTundraMap.WORLD, RagoTundraMap::plan, RagoTundraMap::layout, RagoTundraMap.FLOOR,
                RagoTundraMap.BUILD_LIMIT, RagoTundraMap.VOID_Y, RagoTundraMap.BACK, RagoTundraMap.FRONT,
                RagoTundraMap.MIN_GAP, RagoTundraMap.LANE_GAP, RagoTundraMap.PIECES, new int[] {-4, 4},
                new int[] {0, RagoTundraMap.SPIRE - 1, 0}));
        cases.add(new Case(RagoJungleMap.WORLD, RagoJungleMap::plan, RagoJungleMap::layout, RagoJungleMap.FLOOR,
                RagoJungleMap.BUILD_LIMIT, RagoJungleMap.VOID_Y, RagoJungleMap.BACK, RagoJungleMap.FRONT,
                RagoJungleMap.MIN_GAP, RagoJungleMap.LANE_GAP, RagoJungleMap.PIECES, new int[] {-4, 4},
                new int[] {0, RagoJungleMap.TEMPLE_TOP, 0}));
        cases.add(new Case(RagoInfernoMap.WORLD, RagoInfernoMap::plan, RagoInfernoMap::layout, RagoInfernoMap.FLOOR,
                RagoInfernoMap.BUILD_LIMIT, RagoInfernoMap.VOID_Y, RagoInfernoMap.BACK, RagoInfernoMap.FRONT,
                RagoInfernoMap.MIN_GAP, RagoInfernoMap.LANE_GAP, RagoInfernoMap.PIECES, new int[] {-4, 4},
                new int[] {0, RagoInfernoMap.TOWER_TOP, 0}));
        return cases;
    }

    @Test
    void eachMapIsTheSameForBothSidesTurnedHalfATurn() {
        for (Case c : cases()) {
            for (Map.Entry<Long, CtfMaps.Piece> entry : c.plan.blocks.entrySet()) {
                long key = entry.getKey();
                int x = Instance.xOf(key);
                int y = Instance.yOf(key);
                int z = Instance.zOf(key);
                CtfMaps.Piece piece = entry.getValue();
                CtfMaps.Piece other = c.plan.at(-x, y, -z);
                String where = c + ": " + x + " " + y + " " + z;
                assertNotNull(other, "the same block half a turn on: " + where);
                assertEquals(piece.material, other.material, where);
                boolean team = (piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY) && y == c.floor;
                if (!team) {
                    assertEquals(HalfTurn.data(piece.material, piece.data), other.data, where);
                }
            }
        }
    }

    @Test
    void eachMapIsTheSameAtEachBuildAndSmall() {
        for (Case c : cases()) {
            CtfMaps.Plan again = c.build.get();
            assertEquals(c.plan.blocks.keySet(), again.blocks.keySet(), c + ": the same blocks at each build");
            for (Map.Entry<Long, CtfMaps.Piece> entry : c.plan.blocks.entrySet()) {
                CtfMaps.Piece other = again.blocks.get(entry.getKey());
                assertEquals(entry.getValue().material, other.material, c + ": the same block at each build");
                assertEquals(entry.getValue().data, other.data, c + ": the same data at each build");
            }
            assertTrue(c.plan.blocks.size() < 30000, c + ": small, quick to build on a small host: " + c.plan.blocks.size());
        }
    }

    @Test
    void twoBasesEachWithItsSpawnAndItsBedInItsDefense() {
        for (Case c : cases()) {
            assertEquals(TWO, c.map.completeTeams(), c + ": red and blue");
            assertEquals(TWO, c.map.playingTeams(2));
            assertTrue(c.map.enabled());
            assertEquals(c.buildLimit, c.map.buildLimit());
            assertEquals(c.voidY, c.map.voidY());
            assertTrue(c.map.diamonds().isEmpty() && c.map.emeralds().isEmpty(), c + ": no generator");
            MapPoint red = c.map.team(TeamColor.RED).spawn;
            MapPoint blue = c.map.team(TeamColor.BLUE).spawn;
            assertEquals(1.0, red.x() + blue.x(), 1e-9, c + ": the same place turned half a turn");
            assertEquals(1.0, red.z() + blue.z(), 1e-9);
            for (TeamColor color : TWO) {
                BedwarsMap.Team team = c.map.team(color);
                String who = c + " " + color;
                assertNull(team.upgrades, who + ": no upgrade");
                assertTrue(team.shop == team.spawn, who + ": no shop");
                MapPoint spawn = team.spawn;
                CtfMaps.Piece under = c.plan.at(spawn.blockX(), c.floor, spawn.blockZ());
                assertEquals(Material.WOOL, under.material, who + ": the spawn on wool");
                assertEquals(color.woolData(), under.data, who + ": the team's wool");
                assertNull(c.plan.at(spawn.blockX(), c.y(), spawn.blockZ()), who + ": room at the spawn");
                assertNull(c.plan.at(spawn.blockX(), c.y() + 1, spawn.blockZ()));
                assertEquals(c.y(), (int) spawn.y());
                double ahead = Math.toRadians(spawn.yaw());
                double lookX = -Math.sin(ahead);
                double lookZ = Math.cos(ahead);
                assertTrue(lookX * (0.5 - spawn.x()) + lookZ * (0.5 - spawn.z()) > 25, who + ": facing the middle");
                List<int[]> halves = bed(c.plan, team.bed);
                assertEquals(2, halves.size(), who + ": a whole bed");
                int[] head = halves.get(1);
                assertTrue(Math.abs(head[1]) < Math.abs(team.bed.blockZ()), who + ": the head towards the middle");
                assertTrue(Math.abs(spawn.z()) > Math.abs(team.bed.z()) + 3, who + ": the spawn behind the bed");
                CtfMaps.Piece clay = c.plan.at(team.bed.blockX(), c.floor, team.bed.blockZ());
                assertEquals(Material.STAINED_CLAY, clay.material);
                assertEquals(color.woolData(), clay.data, who + ": the bed on the team's clay");
                MapPoint generator = team.generator;
                assertNull(c.plan.at(generator.blockX(), generator.blockY(), generator.blockZ()), who + ": room at the generator");
                assertTrue(c.plan.solid(generator.blockX(), generator.blockY() - 1, generator.blockZ()));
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
        for (Case c : cases()) {
            for (TeamColor color : TWO) {
                String who = c + " " + color;
                MapPoint foot = c.map.team(color).bed;
                List<int[]> halves = bed(c.plan, foot);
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
                        CtfMaps.Piece piece = c.plan.at(nx, ny, nz);
                        if (piece != null && FREED.contains(piece.material) && near(halves, y, nx, ny, nz)
                                && freed.add(Instance.key(nx, ny, nz))) {
                            queue.add(Instance.key(nx, ny, nz));
                        }
                    }
                }
                int planks = 0;
                int endStone = 0;
                for (long key : freed) {
                    Material material = c.plan.blocks.get(key).material;
                    planks += material == Material.WOOD ? 1 : 0;
                    endStone += material == Material.ENDER_STONE ? 1 : 0;
                }
                assertEquals(12, endStone, who + ": the end stone round the bed and over it, freed");
                assertEquals(30, planks, who + ": the planks round the end stone and over it, freed");
                assertEquals(42, freed.size(), who + ": the defense and nothing else");
                for (Map.Entry<Long, CtfMaps.Piece> entry : c.plan.blocks.entrySet()) {
                    long key = entry.getKey();
                    if (FREED.contains(entry.getValue().material)
                            && near(halves, y, Instance.xOf(key), Instance.yOf(key), Instance.zOf(key))) {
                        assertTrue(freed.contains(key), who + ": only the defense near the bed, not " + entry.getValue().material
                                + " at " + Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
                    }
                }
                for (int[] half : halves) {
                    assertEquals(Material.ENDER_STONE, c.plan.at(half[0], y + 1, half[1]).material, who + ": end stone over the bed");
                    assertEquals(Material.WOOD, c.plan.at(half[0], y + 2, half[1]).material, who + ": planks over it");
                    assertNull(c.plan.at(half[0], y + 3, half[1]), who + ": three layers to break from the top");
                    for (int[] d : SIDES) {
                        CtfMaps.Piece side = c.plan.at(half[0] + d[0], y, half[1] + d[1]);
                        assertTrue(side.material == Material.BED_BLOCK || side.material == Material.ENDER_STONE,
                                who + ": end stone all round the bed");
                    }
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
    void noPieceIsAJumpFromAnotherAndTheLaneIsABridge() {
        for (Case c : cases()) {
            Pieces pieces = new Pieces(c.plan, c.floor);
            assertEquals(c.pieces, pieces.count(), c + ": its pieces " + pieces.names());
            for (int a = 0; a < pieces.count(); a++) {
                for (int b = a + 1; b < pieces.count(); b++) {
                    assertTrue(pieces.gap(a, b) >= c.minGap, c + ": no plain jump between " + pieces.name(a) + " and "
                            + pieces.name(b) + ", " + pieces.gap(a, b));
                }
            }
            for (int s : new int[] {1, -1}) {
                int base = pieces.at(0, -s * c.front);
                int middle = pieces.at(0, 0);
                assertEquals(c.laneGap, pieces.gap(base, middle), 1e-9, c + ": the lane, a bridge from the front to the middle");
                for (int z = c.front - 1; z > c.front - 1 - c.laneGap; z--) {
                    for (int y = c.floor; y <= c.y() + 2; y++) {
                        assertNull(c.plan.at(0, y, -s * z), c + ": room for the bridge at " + -s * z);
                    }
                }
            }
            // from the red base, every piece by bridges no longer than the lane
            int red = pieces.at(0, -c.front);
            Set<Integer> reached = new HashSet<>();
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            reached.add(red);
            queue.add(red);
            while (!queue.isEmpty()) {
                int from = queue.poll();
                for (int to = 0; to < pieces.count(); to++) {
                    if (pieces.gap(from, to) <= c.laneGap && reached.add(to)) {
                        queue.add(to);
                    }
                }
            }
            assertEquals(pieces.count(), reached.size(), c + ": from the red base, every piece by bridges");
        }
    }

    /** The pieces of a map at the height of its floor: the blocks of each, joined side by side. */
    private static final class Pieces {
        final List<List<int[]>> all = new ArrayList<>();
        final Map<Long, Integer> of = new HashMap<>();
        private final Map<Long, Double> gaps = new HashMap<>();

        Pieces(CtfMaps.Plan plan, int floor) {
            for (Long key : plan.blocks.keySet()) {
                if (Instance.yOf(key) != floor || of.containsKey(key)) {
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
                        long next = Instance.key(Instance.xOf(at) + d[0], floor, Instance.zOf(at) + d[1]);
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
            for (Map.Entry<Long, Integer> entry : of.entrySet()) {
                if (Instance.xOf(entry.getKey()) == x && Instance.zOf(entry.getKey()) == z) {
                    return entry.getValue();
                }
            }
            throw new AssertionError("no piece at " + x + " " + z);
        }

        String name(int index) {
            int[] first = all.get(index).get(0);
            return "the piece of " + first[0] + " " + first[1] + " (" + all.get(index).size() + " blocks)";
        }

        List<String> names() {
            List<String> names = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) {
                names.add(name(i));
            }
            return names;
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
    void nothingFallsNorFloatsAndAllIsUnderTheBuildLimit() {
        for (Case c : cases()) {
            Set<Long> held = new HashSet<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            for (Map.Entry<Long, CtfMaps.Piece> entry : c.plan.blocks.entrySet()) {
                long key = entry.getKey();
                int x = Instance.xOf(key);
                int y = Instance.yOf(key);
                int z = Instance.zOf(key);
                String where = c + ": " + x + " " + y + " " + z;
                Material material = entry.getValue().material;
                assertTrue(BLOCKS.contains(material), "nothing falls nor pops off: " + material + ", " + where);
                if (material == Material.LEAVES || material == Material.LEAVES_2) {
                    assertEquals(MapKit.NO_DECAY, entry.getValue().data & MapKit.NO_DECAY, "leaves that never decay: " + where);
                }
                assertTrue(y < c.buildLimit - 4, "room to build over every block: " + where);
                assertTrue(y > c.voidY + 10, "far over the void: " + where);
                assertTrue(Math.abs(x) <= c.back && Math.abs(z) <= c.back, "in the map's bounds: " + where);
                if (y == c.floor) {
                    held.add(key);
                    queue.add(key);
                }
            }
            while (!queue.isEmpty()) {
                long key = queue.poll();
                for (int[] d : AROUND) {
                    long next = Instance.key(Instance.xOf(key) + d[0], Instance.yOf(key) + d[1], Instance.zOf(key) + d[2]);
                    if (c.plan.blocks.containsKey(next) && held.add(next)) {
                        queue.add(next);
                    }
                }
            }
            for (Long key : c.plan.blocks.keySet()) {
                assertTrue(held.contains(key), c + ": held by a piece, " + Instance.xOf(key) + " " + Instance.yOf(key) + " "
                        + Instance.zOf(key));
            }
            for (Map.Entry<Long, CtfMaps.Piece> entry : c.plan.blocks.entrySet()) {
                if (PASSABLE.contains(entry.getValue().material)) {
                    long key = entry.getKey();
                    assertTrue(c.plan.solid(Instance.xOf(key), Instance.yOf(key) - 1, Instance.zOf(key)),
                            c + ": a plant on a block, " + Instance.xOf(key) + " " + Instance.yOf(key) + " " + Instance.zOf(key));
                }
            }
            int[] landmark = c.landmark;
            assertTrue(c.plan.solid(landmark[0], landmark[1], landmark[2]), c + ": the landmark in the middle");
            assertTrue(landmark[1] - c.floor >= 8, c + ": high, seen from both bases");
        }
    }

    @Test
    void fromTheSpawnAPlayerWalksTheLanesRoundTheDefenseToTheFront() {
        for (Case c : cases()) {
            for (TeamColor color : TWO) {
                String who = c + " " + color;
                BedwarsMap.Team team = c.map.team(color);
                Set<Long> walked = walk(c, team.spawn);
                int s = team.bed.blockZ() < 0 ? 1 : -1;
                assertTrue(walked.contains(Instance.key(0, c.y(), -s * c.front)), who + ": round the defense to the front");
                for (int x : new int[] {-3, 3}) {
                    assertTrue(walked.contains(Instance.key(s * x, c.y(), team.bed.blockZ())), who + ": beside the defense");
                }
                for (int lane : c.lanes) {
                    for (int z = c.front; z <= Math.abs(team.bed.blockZ()) + 2; z++) {
                        String where = who + ": the lane " + s * lane + " " + -s * z;
                        assertTrue(c.plan.solid(s * lane, c.floor, -s * z), where + " on the floor");
                        assertTrue(c.passable(s * lane, c.y(), -s * z) && c.passable(s * lane, c.y() + 1, -s * z),
                                where + ", clear of decor");
                        assertTrue(walked.contains(Instance.key(s * lane, c.y(), -s * z)), where + ", walked");
                    }
                }
                MapPoint generator = team.generator;
                boolean byGenerator = false;
                for (int[] d : SIDES) {
                    byGenerator |= walked.contains(Instance.key(generator.blockX() + d[0], c.y(), generator.blockZ() + d[1]));
                }
                assertTrue(byGenerator, who + ": to the generator point");
                for (int[] half : bed(c.plan, team.bed)) {
                    for (int[] d : SIDES) {
                        assertFalse(walked.contains(Instance.key(half[0] + d[0], c.y(), half[1] + d[1])), who + ": the bed shut in");
                    }
                }
            }
        }
    }

    /** Where a player goes from a place: a step, a jump up one block, a drop of three blocks at most; plants are no block. */
    private static Set<Long> walk(Case c, MapPoint from) {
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
                    boolean room = c.passable(nx, ny, nz) && c.passable(nx, ny + 1, nz) && (ny <= y || c.passable(x, y + 2, z));
                    if (room && c.plan.solid(nx, ny - 1, nz)) {
                        long next = Instance.key(nx, ny, nz);
                        if (seen.add(next)) {
                            queue.add(next);
                        }
                        break;
                    }
                    if (ny < y && !(c.passable(nx, ny, nz) && c.passable(nx, ny + 1, nz))) {
                        break;
                    }
                }
            }
        }
        return seen;
    }
}
