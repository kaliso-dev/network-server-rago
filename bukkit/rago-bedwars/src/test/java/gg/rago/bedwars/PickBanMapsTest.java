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
 * The two maps of Pick &amp; Ban Bed Fight, Rago Arsenal and Rago Reef, as players use them: the same
 * for both sides turned half a turn, each bed in a defense the game frees, the gaps (none a jump, the
 * flanks a Wind Charge's, the lane a bridge's), the high ground a Launch Pad reaches, the anchors of
 * the Grapple Rod, the covered ground, nothing that falls, the ways on a base.
 */
class PickBanMapsTest {

    /** The blocks of the maps: none falls (sand, gravel), pops off (a torch) or decays (leaves). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.SMOOTH_BRICK, Material.STONE, Material.COBBLESTONE,
            Material.MOSSY_COBBLESTONE, Material.COBBLE_WALL, Material.STEP, Material.SMOOTH_STAIRS, Material.SEA_LANTERN,
            Material.PRISMARINE, Material.SANDSTONE, Material.SANDSTONE_STAIRS, Material.WOOL, Material.STAINED_CLAY,
            Material.WOOD, Material.ENDER_STONE, Material.BED_BLOCK);
    /** What {@link Defense#free} frees near a bed when joined to it: the blocks a defense of a map is made of. */
    private static final Set<Material> FREED = EnumSet.of(Material.WOOL, Material.ENDER_STONE, Material.WOOD,
            Material.STAINED_GLASS, Material.GLASS, Material.STAINED_CLAY, Material.HARD_CLAY, Material.OBSIDIAN, Material.LADDER);
    private static final List<TeamColor> TWO = Arrays.asList(TeamColor.RED, TeamColor.BLUE);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** A map and its measures. */
    private static final class Case {
        final String world;
        final CtfMaps.Plan plan;
        final BedwarsMap map;
        final int floor;
        final int buildLimit;
        final int voidY;
        final int back;
        final int front;
        final int minGap;
        final int maxGap;
        final int laneGap;
        final int pieces;
        /** The spots for a Launch Pad (x, z) and the top of the high ground beside each (x, y, z). */
        final List<int[]> pads = new ArrayList<>();
        final List<int[]> highGround = new ArrayList<>();
        /** The anchors of the Grapple Rod (x, y, z), and the covered ground (x, z, the height of its roof). */
        final List<int[]> anchors = new ArrayList<>();
        final List<int[]> covered = new ArrayList<>();
        /** The gaps between named pieces: (x, z) of a block of each, the air between. */
        final List<int[]> gaps = new ArrayList<>();

        Case(String world, CtfMaps.Plan plan, int floor, int buildLimit, int voidY, int back, int front, int minGap,
                int maxGap, int laneGap, int pieces) {
            this.world = world;
            this.plan = plan;
            this.map = new BedwarsMap(world);
            this.floor = floor;
            this.buildLimit = buildLimit;
            this.voidY = voidY;
            this.back = back;
            this.front = front;
            this.minGap = minGap;
            this.maxGap = maxGap;
            this.laneGap = laneGap;
            this.pieces = pieces;
        }

        int y() {
            return floor + 1;
        }

        @Override
        public String toString() {
            return world;
        }
    }

    private static List<Case> cases() {
        List<Case> cases = new ArrayList<>();
        Case arsenal = new Case(RagoArsenalMap.WORLD, RagoArsenalMap.plan(), RagoArsenalMap.FLOOR, RagoArsenalMap.BUILD_LIMIT,
                RagoArsenalMap.VOID_Y, RagoArsenalMap.BACK, RagoArsenalMap.FRONT, RagoArsenalMap.MIN_GAP, RagoArsenalMap.MAX_GAP,
                RagoArsenalMap.LANE_GAP, 2 + 1 + 4);
        RagoArsenalMap.layout(arsenal.map);
        arsenal.pads.add(RagoArsenalMap.PAD);
        arsenal.highGround.add(new int[] {RagoArsenalMap.DECK_HALF, RagoArsenalMap.DECK, 0});
        arsenal.pads.add(new int[] {RagoArsenalMap.HALF - 3, 1 - RagoArsenalMap.BACK});
        arsenal.highGround.add(new int[] {RagoArsenalMap.HALF - 2, RagoArsenalMap.TOWER, 1 - RagoArsenalMap.BACK});
        for (int x : new int[] {-RagoArsenalMap.ROCK_X, RagoArsenalMap.ROCK_X}) {
            arsenal.anchors.add(new int[] {x, RagoArsenalMap.SPIRE, -RagoArsenalMap.ROCK_Z});
        }
        arsenal.anchors.add(new int[] {RagoArsenalMap.DECK_HALF, RagoArsenalMap.DECK, -RagoArsenalMap.DECK_HALF});
        arsenal.anchors.add(new int[] {RagoArsenalMap.HALF - 1, RagoArsenalMap.TOWER, 1 - RagoArsenalMap.BACK});
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                arsenal.covered.add(new int[] {x, z, RagoArsenalMap.DECK});
            }
        }
        int rock = RagoArsenalMap.ROCK_X;
        int rockZ = RagoArsenalMap.ROCK_Z;
        arsenal.gaps.add(new int[] {0, -RagoArsenalMap.FRONT, 0, -RagoArsenalMap.KEEP_Z, RagoArsenalMap.LANE_GAP});
        arsenal.gaps.add(new int[] {0, -RagoArsenalMap.FRONT, rock, -rockZ, RagoArsenalMap.ROCK_GAP});
        arsenal.gaps.add(new int[] {rock, -rockZ, 0, 0, RagoArsenalMap.MIN_GAP});
        arsenal.gaps.add(new int[] {rock, -rockZ, rock, rockZ, RagoArsenalMap.FLANK_GAP});
        cases.add(arsenal);

        Case reef = new Case(RagoReefMap.WORLD, RagoReefMap.plan(), RagoReefMap.FLOOR, RagoReefMap.BUILD_LIMIT,
                RagoReefMap.VOID_Y, RagoReefMap.BACK, RagoReefMap.FRONT, RagoReefMap.MIN_GAP, RagoReefMap.MAX_GAP,
                RagoReefMap.LANE_GAP, 2 + 1 + 4 + 4);
        RagoReefMap.layout(reef.map);
        reef.pads.add(RagoReefMap.PAD);
        reef.highGround.add(new int[] {2, RagoReefMap.CAP, 0});
        for (int x : new int[] {-RagoReefMap.CORAL_X, RagoReefMap.CORAL_X}) {
            reef.anchors.add(new int[] {x, RagoReefMap.CORAL, -RagoReefMap.CORAL_Z});
        }
        reef.anchors.add(new int[] {2, RagoReefMap.CAP, 2});
        for (int[] at : new int[][] {{2, 0}, {2, 1}, {0, 2}, {-1, 2}, {2, 2}}) {
            reef.covered.add(new int[] {at[0], at[1], RagoReefMap.CAP - 1});
        }
        int shoal = RagoReefMap.SHOAL_X;
        int coral = RagoReefMap.CORAL_X;
        reef.gaps.add(new int[] {0, -RagoReefMap.FRONT, 0, 0, RagoReefMap.LANE_GAP});
        reef.gaps.add(new int[] {0, -RagoReefMap.FRONT, shoal, -RagoReefMap.SHOAL_Z, RagoReefMap.MIN_GAP});
        reef.gaps.add(new int[] {shoal, -RagoReefMap.SHOAL_Z, 0, 0, RagoReefMap.MIN_GAP});
        reef.gaps.add(new int[] {shoal, -RagoReefMap.SHOAL_Z, coral, -RagoReefMap.CORAL_Z, RagoReefMap.MIN_GAP});
        reef.gaps.add(new int[] {coral, -RagoReefMap.CORAL_Z, coral, RagoReefMap.CORAL_Z, RagoReefMap.CORAL_GAP});
        cases.add(reef);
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
                if (piece.material != Material.WOOL && piece.material != Material.STAINED_CLAY) {
                    assertEquals(HalfTurn.data(piece.material, piece.data), other.data, where);
                }
            }
        }
        assertEquals(2, HalfTurn.data(Material.BED_BLOCK, 0), "a bed towards the south turned: towards the north");
        assertEquals(8 | 2, HalfTurn.data(Material.BED_BLOCK, 8), "the head stays the head");
        assertEquals(7, HalfTurn.data(Material.SMOOTH_STAIRS, 6), "stairs upside down up to the south: up to the north");
        assertEquals(1, HalfTurn.data(Material.SANDSTONE_STAIRS, 0), "east: west");
        assertEquals(2, HalfTurn.data(Material.LADDER, 3), "a ladder facing south: facing north");
        assertEquals(5, HalfTurn.data(Material.STEP, 5), "a slab: the same");
        assertEquals(Arrays.asList(-3, 5), Arrays.asList(HalfTurn.turn(3, -5)[0], HalfTurn.turn(3, -5)[1]));
    }

    @Test
    void twoBasesEachWithItsSpawnAndItsBedInItsDefense() {
        for (Case c : cases()) {
            assertTrue(MapStore.ownModesOnly(c.world), c + ": only Pick & Ban plays it, never another Bed Wars");
            assertTrue(MapStore.ownModesOnly(c.world.toLowerCase()), c + ": whatever the case of its name");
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
                assertEquals(Material.STAINED_CLAY, c.plan.at(team.bed.blockX(), c.floor, team.bed.blockZ()).material);
                assertEquals(color.woolData(), c.plan.at(team.bed.blockX(), c.floor, team.bed.blockZ()).data,
                        who + ": the bed on the team's clay");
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
    void noPieceIsAJumpFromAnotherTheFlanksAWindChargeTheLaneABridge() {
        for (Case c : cases()) {
            Pieces pieces = new Pieces(c.plan, c.floor);
            assertEquals(c.pieces, pieces.count(), c + ": its pieces");
            for (int a = 0; a < pieces.count(); a++) {
                for (int b = a + 1; b < pieces.count(); b++) {
                    assertTrue(pieces.gap(a, b) >= c.minGap, c + ": no plain jump between " + pieces.name(a) + " and "
                            + pieces.name(b) + ", " + pieces.gap(a, b));
                }
            }
            for (int[] gap : c.gaps) {
                for (int turned = 0; turned < 2; turned++) {
                    int s = turned == 0 ? 1 : -1;
                    int a = pieces.at(s * gap[0], s * gap[1]);
                    int b = pieces.at(s * gap[2], s * gap[3]);
                    assertEquals(gap[4], pieces.gap(a, b), 1e-9, c + ": " + pieces.name(a) + " to " + pieces.name(b));
                }
            }
            assertTrue(c.laneGap > c.maxGap, c + ": the lane is a bridge (or a pearl, a grapple), not a Wind Charge");
            // from the red base, every piece by gaps a Wind Charge jumps: the long way round, never the lane
            int red = pieces.at(0, -c.front);
            Set<Integer> reached = new HashSet<>();
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            reached.add(red);
            queue.add(red);
            while (!queue.isEmpty()) {
                int from = queue.poll();
                for (int to = 0; to < pieces.count(); to++) {
                    if (pieces.gap(from, to) <= c.maxGap && reached.add(to)) {
                        queue.add(to);
                    }
                }
            }
            assertEquals(pieces.count(), reached.size(), c + ": from the red base, every piece by Wind Charges");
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
    void theHighGroundIsALaunchPadAwayAndOutOfReachOfAJump() {
        double apex = LaunchPad.apex(LaunchPad.UP);
        int headroom = LaunchPad.headroom(LaunchPad.UP);
        for (Case c : cases()) {
            for (int i = 0; i < c.pads.size(); i++) {
                for (int s : new int[] {1, -1}) {
                    int x = s * c.pads.get(i)[0];
                    int z = s * c.pads.get(i)[1];
                    String where = c + ": the pad spot " + x + " " + z;
                    assertTrue(c.plan.solid(x, c.floor, z), where + " on the floor");
                    assertNull(c.plan.at(x, c.y(), z), where + ": room for the pad");
                    for (int up = 1; up <= headroom; up++) {
                        assertFalse(c.plan.solid(x, c.y() + up, z), where + ": room for the whole jump, " + up + " up");
                    }
                    int[] high = c.highGround.get(i);
                    int hx = s * high[0];
                    int hz = s * high[2];
                    assertTrue(c.plan.solid(hx, high[1], hz), where + ": the high ground");
                    assertNull(c.plan.at(hx, high[1] + 1, hz), where + ": room on the high ground");
                    assertTrue(Math.abs(hx - x) + Math.abs(hz - z) == 1, where + ": the high ground beside it");
                    double feet = c.y() + 1;
                    assertTrue(high[1] + 1 + 1 <= feet + apex, where + ": the jump of a pad carries a player over it");
                    assertTrue(high[1] + 1 - c.y() > 2, where + ": out of reach of a jump from the floor");
                }
            }
        }
    }

    @Test
    void theAnchorsOfTheGrappleRodAreWithinItsReachAndTheCoverIsCovered() {
        for (Case c : cases()) {
            for (int[] anchor : c.anchors) {
                for (int s : new int[] {1, -1}) {
                    int x = s * anchor[0];
                    int z = s * anchor[2];
                    String where = c + ": the anchor " + x + " " + anchor[1] + " " + z;
                    assertTrue(c.plan.solid(x, anchor[1], z), where);
                    assertTrue(anchor[1] - c.floor >= 6, where + ": high over the floor");
                    double nearest = Double.MAX_VALUE;
                    for (int front : new int[] {-c.front, c.front}) {
                        nearest = Math.min(nearest, Math.sqrt((x - 0.0) * (x - 0.0) + (anchor[1] - c.y()) * (anchor[1] - c.y())
                                + (z - front) * (z - front)));
                    }
                    assertTrue(nearest <= GrappleRod.REACH, where + ": within reach of the front of a base, " + nearest);
                }
            }
            for (int[] cover : c.covered) {
                for (int s : new int[] {1, -1}) {
                    int x = s * cover[0];
                    int z = s * cover[1];
                    String where = c + ": the covered ground " + x + " " + z;
                    assertTrue(c.plan.solid(x, c.floor, z), where);
                    assertNull(c.plan.at(x, c.y(), z), where + ": room");
                    assertNull(c.plan.at(x, c.y() + 1, z), where + ": room");
                    boolean roof = false;
                    for (int y = c.y() + 2; y <= cover[2] + 1; y++) {
                        roof |= c.plan.at(x, y, z) != null;
                    }
                    assertTrue(roof, where + ": under a roof");
                }
            }
        }
    }

    @Test
    void nothingFallsNorFloatsAndAllIsUnderTheBuildLimit() {
        for (Case c : cases()) {
            Set<Long> held = new HashSet<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            for (Long key : c.plan.blocks.keySet()) {
                int x = Instance.xOf(key);
                int y = Instance.yOf(key);
                int z = Instance.zOf(key);
                String where = c + ": " + x + " " + y + " " + z;
                assertTrue(BLOCKS.contains(c.plan.blocks.get(key).material), "nothing falls nor pops off: "
                        + c.plan.blocks.get(key).material + ", " + where);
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
        }
    }

    @Test
    void fromTheSpawnAPlayerWalksRoundTheDefenseToTheFront() {
        for (Case c : cases()) {
            for (TeamColor color : TWO) {
                String who = c + " " + color;
                BedwarsMap.Team team = c.map.team(color);
                Set<Long> walked = walk(c.plan, team.spawn);
                int s = team.bed.blockZ() < 0 ? 1 : -1;
                assertTrue(walked.contains(Instance.key(0, c.y(), -s * (c.front + 1))), who + ": round the defense to the front");
                for (int x : new int[] {-3, 3}) {
                    assertTrue(walked.contains(Instance.key(x, c.y(), team.bed.blockZ())), who + ": beside the defense");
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
