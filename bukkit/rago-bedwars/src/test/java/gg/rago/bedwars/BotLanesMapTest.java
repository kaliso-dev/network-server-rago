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
 * Rago Lanes, the map of Bot Lanes, as players and RagoBots use it: the same for both teams in a
 * mirror, three lanes with nothing on their line, fifteen blocks of void to bridge on each side of
 * their middles, a Tower on each lane of each team with its crystal and its ladder, the Rampart and
 * its Gates, the Keep and its bed open to the lanes, nothing that falls nor floats.
 */
class BotLanesMapTest {

    /** The blocks of the map: none falls (sand, gravel), decays (leaves that may) or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.SMOOTH_BRICK, Material.STONE, Material.STAINED_CLAY,
            Material.WOOL, Material.SEA_LANTERN, Material.COBBLE_WALL, Material.GLOWSTONE, Material.SPRUCE_FENCE,
            Material.LADDER, Material.SMOOTH_STAIRS, Material.STEP, Material.QUARTZ_BLOCK, Material.EMERALD_BLOCK,
            Material.IRON_BLOCK, Material.DIAMOND_BLOCK, Material.GRASS, Material.LOG, Material.LEAVES, Material.BEACON,
            Material.STAINED_GLASS, Material.COAL_ORE, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.BED_BLOCK);
    /** The blocks of a team's colour. */
    private static final Set<Material> COLOURED = EnumSet.of(Material.WOOL, Material.STAINED_CLAY, Material.STAINED_GLASS);
    private static final List<TeamColor> TWO = Arrays.asList(TeamColor.RED, TeamColor.BLUE);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int Y = BotLanesMap.Y;
    private static final int FLOOR = BotLanesMap.FLOOR;

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(BotLanesMap.WORLD);
        BotLanesMap.layout(map);
        return map;
    }

    @Test
    void itsNameIsItsOwnAndOnlyBotLanesPlaysIt() {
        assertTrue(MapStore.ownModesOnly(BotLanesMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragolanes"), "whatever the case of its name");
        assertFalse(MapStore.ownModesOnly("Lanes"), "nor any other map");
        for (String other : Arrays.asList(RagoBlazeMap.WORLD, RailRushMap.WORLD, BridgeRaceMap.WORLD, EmeraldRushMap.WORLD,
                BedHuntMap.WORLD, BattleRoyaleMap.WORLD, TowerFastMap.WORLD, RisingVoidMap.WORLD, DemoMap.WORLD, BreachMap.WORLD,
                RagoArsenalMap.WORLD, RagoReefMap.WORLD, SkyClaimMap.WORLD, LivingBedMap.WORLD, ChainedMap.WORLD)) {
            assertFalse(BotLanesMap.WORLD.equalsIgnoreCase(other), "a name of its own, not " + other);
        }
        assertFalse(CtfMaps.isCtfMap(BotLanesMap.WORLD));
    }

    @Test
    void theMapIsTheSameForBothTeamsInAMirror() {
        CtfMaps.Plan plan = BotLanesMap.plan();
        for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            CtfMaps.Piece other = plan.at(-x, y, z);
            String where = x + " " + y + " " + z;
            assertNotNull(other, "the same block in the mirror: " + where);
            assertEquals(piece.material, other.material, where);
            if (COLOURED.contains(piece.material)) {
                assertTrue(x != 0, "no team's colour in the middle: " + where);
                TeamColor team = x < 0 ? TeamColor.RED : TeamColor.BLUE;
                assertEquals(team.woolData(), piece.data, "the colour of the team of its half: " + where);
            } else {
                assertEquals(BotLanesMap.mirrored(piece.material, piece.data), other.data, "turned in the mirror: " + where);
            }
            if (piece.material == Material.LEAVES) {
                assertEquals(4, piece.data & 4, "leaves that never decay: " + where);
            }
        }
        assertEquals(1, BotLanesMap.mirrored(Material.BED_BLOCK, 3), "a bed towards the east in the mirror: towards the west");
        assertEquals(3 | 8, BotLanesMap.mirrored(Material.BED_BLOCK, 1 | 8), "its head too");
        assertEquals(2, BotLanesMap.mirrored(Material.BED_BLOCK, 2), "towards the north: the same");
        assertEquals(4, BotLanesMap.mirrored(Material.LADDER, 5), "a ladder facing east: facing west");
        assertEquals(3, BotLanesMap.mirrored(Material.LADDER, 3));
        assertEquals(1 | 4, BotLanesMap.mirrored(Material.SMOOTH_STAIRS, 4), "upside down stairs up to the east: to the west");
        assertEquals(2, BotLanesMap.mirrored(Material.SMOOTH_STAIRS, 2));
        assertEquals(5, BotLanesMap.mirrored(Material.STONE, 5));
    }

    @Test
    void twoKeepsEachWithItsSpawnItsShopsAndItsBedOpenToTheLanes() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = BotLanesMap.plan();
        assertEquals(TWO, map.completeTeams(), "red and blue");
        assertEquals(TWO, map.playingTeams(2));
        assertEquals(BotLanesMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(BotLanesMap.VOID_Y, map.voidY());
        MapPoint red = map.team(TeamColor.RED).spawn;
        MapPoint blue = map.team(TeamColor.BLUE).spawn;
        assertEquals(1.0, red.x() + blue.x(), 1e-9, "the same place in the mirror of the middle block");
        assertEquals(red.z(), blue.z(), 1e-9);
        for (TeamColor color : TWO) {
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            CtfMaps.Piece under = plan.at(spawn.blockX(), FLOOR, spawn.blockZ());
            assertEquals(Material.WOOL, under.material, color + ": the spawn on wool");
            assertEquals(color.woolData(), under.data, color + ": the team's wool");
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                assertNull(plan.at(spawn.blockX() + d[0], Y, spawn.blockZ() + d[1]), color + ": room round the spawn");
                assertNull(plan.at(spawn.blockX() + d[0], Y + 1, spawn.blockZ() + d[1]));
            }
            double ahead = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(ahead) * (0.5 - spawn.x()) + Math.cos(ahead) * (0.5 - spawn.z()) > 40, color + ": facing the middle");
            for (MapPoint point : Arrays.asList(team.shop, team.upgrades, team.generator)) {
                assertNotNull(point, color + ": a shop, upgrades and a forge");
                assertTrue(plan.solid(point.blockX(), FLOOR, point.blockZ()), color + ": on the ground");
                assertNull(plan.at(point.blockX(), Y, point.blockZ()), color + ": room for it");
                assertNull(plan.at(point.blockX(), Y + 1, point.blockZ()));
            }
            assertEquals(Material.IRON_BLOCK, plan.at(team.generator.blockX(), FLOOR, team.generator.blockZ()).material,
                    color + ": the forge on its iron");
            List<int[]> halves = bed(plan, team.bed);
            assertEquals(2, halves.size(), color + ": a whole bed");
            assertTrue(Math.abs(halves.get(1)[0]) < Math.abs(halves.get(0)[0]), color + ": its head towards the middle");
            for (int[] half : halves) {
                CtfMaps.Piece wool = plan.at(half[0], FLOOR, half[1]);
                assertEquals(Material.WOOL, wool.material, color + ": on its wool");
                assertEquals(color.woolData(), wool.data);
                for (int y = Y + 1; y <= BotLanesMap.BUILD_LIMIT; y++) {
                    assertNull(plan.at(half[0], y, half[1]), color + ": no defense, open to the sky: the players build it");
                }
            }
            // the bed between the spawn and the lanes
            assertTrue(Math.abs(halves.get(1)[0]) < Math.abs(spawn.x()) && Math.abs(halves.get(1)[0]) > BotLanesMap.GATE_U);
        }
        assertEquals(2, map.emeralds().size(), "two emerald generators, in the Forum");
        for (MapPoint emerald : map.emeralds()) {
            assertEquals(Material.EMERALD_BLOCK, plan.at(emerald.blockX(), FLOOR, emerald.blockZ()).material);
            assertEquals(0, emerald.blockX(), "on the middle block, as far from both teams");
            assertNull(plan.at(emerald.blockX(), Y, emerald.blockZ()));
        }
        assertEquals(4, map.diamonds().size(), "a diamond generator in each Grove");
        for (MapPoint diamond : map.diamonds()) {
            assertEquals(Material.DIAMOND_BLOCK, plan.at(diamond.blockX(), FLOOR, diamond.blockZ()).material);
            assertNull(plan.at(diamond.blockX(), Y, diamond.blockZ()));
        }
        MapPoint spectators = map.spectators();
        assertNull(plan.at(spectators.blockX(), spectators.blockY(), spectators.blockZ()), "the spectators in the air");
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
    void eachLaneGoesStraightFromGateToGateWithNothingOnItsLine() {
        CtfMaps.Plan plan = BotLanesMap.plan();
        for (int lane = 0; lane < BotLanesMap.LANES; lane++) {
            int z = BotLanesMap.laneZ(lane);
            assertEquals(lane, BotLanesMap.laneAt(z + 0.5), "the lane of its line");
            for (int x = -BotLanesMap.GATE_U; x <= BotLanesMap.GATE_U; x++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int y = Y; y <= Y + 2; y++) {
                        assertNull(plan.at(x, y, z + dz), "nothing on the way of the RagoBots: " + x + " " + y + " " + (z + dz));
                    }
                }
                int u = Math.abs(x);
                boolean ground = u <= BotLanesMap.MIDDLE_RADIUS || u >= BotLanesMap.TOWER_U - BotLanesMap.PLATFORM;
                assertEquals(ground, plan.solid(x, FLOOR, z), "ground, or the void to bridge: " + x + " " + z);
                if (!ground) {
                    for (int y = BotLanesMap.VOID_Y; y <= BotLanesMap.BUILD_LIMIT; y++) {
                        assertNull(plan.at(x, y, z), "nothing under the line to bridge: " + x + " " + y + " " + z);
                    }
                }
            }
        }
        int gap = BotLanesMap.TOWER_U - BotLanesMap.PLATFORM - BotLanesMap.MIDDLE_RADIUS - 1;
        assertEquals(15, gap, "fifteen blocks of void, as from a base to its diamonds on the known maps");
        // the walk of the Rampart, from the side Gates to the mid one, and from the mid Gate to the bed
        for (int side : new int[] {-1, 1}) {
            for (int z = BotLanesMap.laneZ(0); z <= BotLanesMap.laneZ(2); z++) {
                assertTrue(plan.solid(side * BotLanesMap.GATE_U, FLOOR, z));
                assertNull(plan.at(side * BotLanesMap.GATE_U, Y, z), "along the Rampart: " + z);
                assertNull(plan.at(side * BotLanesMap.GATE_U, Y + 1, z));
            }
            for (int u = BotLanesMap.GATE_U; u < BotLanesMap.BED_U - 1; u++) {
                assertTrue(plan.solid(side * u, FLOOR, 0));
                assertNull(plan.at(side * u, Y, 0), "from the mid Gate to the bed: " + u);
                assertNull(plan.at(side * u, Y + 1, 0));
            }
        }
    }

    @Test
    void eachTowerHasItsArchItsCrystalAndALadderToItsDeck() {
        CtfMaps.Plan plan = BotLanesMap.plan();
        for (TeamColor color : TWO) {
            int side = BotLanesMap.side(color);
            for (int lane = 0; lane < BotLanesMap.LANES; lane++) {
                int z = BotLanesMap.laneZ(lane);
                double[] at = BotLanesMap.tower(color, lane);
                int x = (int) Math.floor(at[0]);
                assertEquals(side * BotLanesMap.TOWER_U, x);
                assertEquals(z, (int) Math.floor(at[2]));
                assertEquals(Material.BEACON, plan.at(x, BotLanesMap.DECK + 1, z).material, color + " " + lane + ": its crystal");
                for (int[] d : SIDES) {
                    CtfMaps.Piece glass = plan.at(x + d[0], BotLanesMap.DECK + 1, z + d[1]);
                    assertEquals(Material.STAINED_GLASS, glass.material, "in its team's glass");
                }
                assertEquals(Material.STAINED_GLASS, plan.at(x, BotLanesMap.DECK + 2, z).material);
                for (int y = Y; y < BotLanesMap.DECK; y++) {
                    assertNull(plan.at(x, y, z), "the arch over the lane");
                    assertTrue(plan.solid(x, y, z + 2) && plan.solid(x, y, z - 2), "its pillars");
                }
                assertTrue(plan.solid(x, BotLanesMap.DECK, z), "its deck");
                // the ladder up the back of a pillar, a block behind it all the way, out on the deck
                int lx = side * BotLanesMap.LADDER_U;
                int lz = z - BotLanesMap.LADDER_V;
                for (int y = Y; y <= BotLanesMap.DECK; y++) {
                    CtfMaps.Piece ladder = plan.at(lx, y, lz);
                    assertEquals(Material.LADDER, ladder.material, color + " " + lane + ": up to the deck " + y);
                    assertEquals(BotLanesMap.ladderData(-side, 0), ladder.data, "facing away from the pillar");
                    assertTrue(plan.solid(lx - side, y, lz), "a block behind the ladder");
                }
                assertNull(plan.at(lx, BotLanesMap.DECK + 1, lz), "out at the top");
                assertNull(plan.at(lx - side, BotLanesMap.DECK + 1, lz), "onto the deck");
                assertNull(plan.at(lx - side, BotLanesMap.DECK + 2, lz));
                assertTrue(plan.solid(lx, FLOOR, lz), "the ladder from the platform");
                double[] gate = BotLanesMap.gate(color, lane);
                assertEquals(side * BotLanesMap.GATE_U, (int) Math.floor(gate[0]));
                assertTrue(plan.solid((int) Math.floor(gate[0]), FLOOR, z), "the Gate on the walk of the Rampart");
            }
        }
    }

    @Test
    void theGrovesAndTheRuinsAreBetweenTheLanes() {
        CtfMaps.Plan plan = BotLanesMap.plan();
        for (int side : new int[] {-1, 1}) {
            for (int sign : new int[] {-1, 1}) {
                int x = side * BotLanesMap.GROVE_U;
                int v = sign * BotLanesMap.GROVE_V;
                assertEquals(Material.DIAMOND_BLOCK, plan.at(x, FLOOR, v).material);
                // three blocks of void from each Tower's platform, to bridge from one lane to the next
                int toMid = sign * (BotLanesMap.GROVE_V - BotLanesMap.GROVE_RADIUS);
                int toSide = sign * (BotLanesMap.GROVE_V + BotLanesMap.GROVE_RADIUS);
                assertTrue(plan.solid(x, FLOOR, toMid) && plan.solid(x, FLOOR, toSide), "the Grove");
                assertTrue(plan.solid(x, FLOOR, sign * BotLanesMap.PLATFORM), "the mid Tower");
                assertTrue(plan.solid(x, FLOOR, sign * (BotLanesMap.LANE_Z - BotLanesMap.PLATFORM)), "the side Tower");
                for (int k = 1; k <= 3; k++) {
                    assertNull(plan.at(x, FLOOR, toMid - sign * k), "void towards the mid Tower");
                    assertNull(plan.at(x, FLOOR, toSide + sign * k), "void towards the side Tower");
                }
            }
            for (int lane = 0; lane < BotLanesMap.LANES; lane++) {
                for (int sign : new int[] {-1, 1}) {
                    int x = side * BotLanesMap.RUIN_U;
                    int z = BotLanesMap.laneZ(lane) + sign * BotLanesMap.RUIN_V;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            assertTrue(plan.solid(x + dx, BotLanesMap.RUIN_Y, z + dz), "a Ruin to land on");
                            for (int y = BotLanesMap.RUIN_Y + 1; y <= BotLanesMap.BUILD_LIMIT; y++) {
                                assertNull(plan.at(x + dx, y, z + dz), "open over it");
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void nothingFallsNorFloatsAndAllIsOverTheVoid() {
        CtfMaps.Plan plan = BotLanesMap.plan();
        Set<Long> held = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        int farX = BotLanesMap.KEEP_BACK;
        int farZ = BotLanesMap.LANE_Z + BotLanesMap.MIDDLE_RADIUS;
        for (Long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            String where = x + " " + y + " " + z;
            assertTrue(BLOCKS.contains(plan.blocks.get(key).material), "nothing falls nor pops off: " + plan.blocks.get(key).material);
            assertTrue(y > BotLanesMap.VOID_Y + 10, "far over the void: " + where);
            assertTrue(y <= BotLanesMap.BUILD_LIMIT, "under the build limit: " + where);
            assertTrue(Math.abs(x) <= farX && Math.abs(z) <= farZ, "in the map's bounds: " + where);
            if (y == FLOOR || y == BotLanesMap.RUIN_Y) {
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
    void fromTheSpawnAPlayerWalksToItsGatesItsTowersAndItsBedButNotAcrossTheVoid() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = BotLanesMap.plan();
        for (TeamColor color : TWO) {
            BedwarsMap.Team team = map.team(color);
            int side = BotLanesMap.side(color);
            Set<Long> walked = walk(plan, team.spawn);
            for (int lane = 0; lane < BotLanesMap.LANES; lane++) {
                assertTrue(walked.contains(at(BotLanesMap.gate(color, lane))), color + ": to the Gate of lane " + lane);
                assertTrue(walked.contains(at(BotLanesMap.tower(color, lane))), color + ": to the Tower of lane " + lane);
                assertTrue(walked.contains(Instance.key(side * (BotLanesMap.TOWER_U - BotLanesMap.PLATFORM), Y,
                        BotLanesMap.laneZ(lane))), color + ": to the front of its platform");
                assertFalse(walked.contains(Instance.key(side * BotLanesMap.MIDDLE_RADIUS, Y, BotLanesMap.laneZ(lane))),
                        color + ": the middle of a lane is over the void, to bridge");
            }
            for (MapPoint point : Arrays.asList(team.shop, team.upgrades, team.generator)) {
                assertTrue(walked.contains(Instance.key(point.blockX(), point.blockY(), point.blockZ())), color + ": to its shops");
            }
            for (int[] half : bed(plan, team.bed)) {
                boolean beside = false;
                for (int[] d : SIDES) {
                    beside |= walked.contains(Instance.key(half[0] + d[0], Y, half[1] + d[1]));
                }
                assertTrue(beside, color + ": to its bed, open on every side");
            }
            for (Long key : walked) {
                assertTrue(side * Instance.xOf(key) > BotLanesMap.MIDDLE_RADIUS, color + ": never to the other half on foot");
            }
        }
    }

    private static long at(double[] point) {
        return Instance.key((int) Math.floor(point[0]), (int) Math.floor(point[1]), (int) Math.floor(point[2]));
    }

    /**
     * Where a player goes from a place without placing a block or climbing: a step, a jump up one
     * block (not onto a wall or a fence), a drop of three blocks at most.
     */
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
                    if (room && ground(plan, nx, ny - 1, nz)) {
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

    /** A block to stand on: not a wall nor a fence (a block and a half high), nor leaves. */
    private static boolean ground(CtfMaps.Plan plan, int x, int y, int z) {
        CtfMaps.Piece piece = plan.at(x, y, z);
        return piece != null && piece.material.isSolid() && piece.material != Material.COBBLE_WALL
                && piece.material != Material.SPRUCE_FENCE && piece.material != Material.LEAVES;
    }
}
