package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Foundry, a second map for Living Bed (the plan of 21/12: a second map for the modes that have
 * one), without a server: the points of a map of Bed Wars for two teams, with the measures of the Rago
 * Haven; each side the other turned half a turn; the islands apart over the void; the ladders; nothing
 * loose, nothing that falls.
 */
class RagoFoundryMapTest {

    private static final CtfMaps.Plan PLAN = RagoFoundryMap.plan();
    private static final int FLOOR = RagoFoundryMap.FLOOR;
    private static final int Y = RagoFoundryMap.Y;
    private static final int RED = TeamColor.RED.woolData();
    private static final int BLUE = TeamColor.BLUE.woolData();
    /** The block a ladder of each data hangs on, from it (x, z). */
    private static final int[][] LADDER_BACK = {null, null, {0, 1}, {0, -1}, {1, 0}, {-1, 0}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RagoFoundryMap.WORLD);
        RagoFoundryMap.layout(map);
        return map;
    }

    @Test
    void theMapHasThePointsOfBedWarsForTwoTeamsWithTheMeasuresOfTheHaven() {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "3v3 and 4v4: two teams");
        assertEquals(2, map.completeTeams().size());
        assertEquals(2, map.emeralds().size(), "two on the Engine, as on the known maps of 3v3 and 4v4");
        assertEquals(2, map.diamonds().size(), "one in each team's Mine");
        assertEquals(LivingBedMap.BUILD_LIMIT, map.buildLimit(), "the build limit of the Haven");
        assertEquals(RagoFoundryMap.VOID_Y, map.voidY());
        assertEquals(LivingBedMap.HAVEN_FRONT, RagoFoundryMap.BASE_FRONT, "as far from the middle as on the Haven");
        assertEquals(LivingBedMap.HEART_RADIUS, RagoFoundryMap.ENGINE_RADIUS, "a middle as wide");
        assertEquals(LivingBedMap.HEART_FLOOR, RagoFoundryMap.ENGINE_FLOOR, "and as high");
        assertTrue(RagoFoundryMap.LANE_GAP >= 25, "about thirty blocks of void from each team to the middle");
        for (TeamColor color : RagoFoundryMap.TEAMS) {
            assertNotNull(map.team(color).upgrades, "a game of Bed Wars: the upgrades");
        }
    }

    @Test
    void eachTeamSpawnsOnItsWoolFacingTheMiddleItsForgeBehindItsShopLeftItsUpgradesRight() {
        BedwarsMap map = map();
        for (TeamColor color : RagoFoundryMap.TEAMS) {
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            int toMiddle = spawn.blockZ() < 0 ? 1 : -1;
            assertEquals(color == TeamColor.RED ? -RagoFoundryMap.SPAWN : RagoFoundryMap.SPAWN, spawn.blockZ(),
                    color + ": red north, blue south");
            assertEquals(0, spawn.blockX());
            CtfMaps.Piece under = PLAN.at(0, FLOOR, spawn.blockZ());
            assertEquals(Material.WOOL, under.material, color + ": on its wool");
            assertEquals((int) color.woolData(), under.data, color.name());
            assertNull(PLAN.at(0, Y, spawn.blockZ()), color + ": room to stand");
            assertNull(PLAN.at(0, Y + 1, spawn.blockZ()), color + ": room for the head");
            assertTrue(Math.cos(Math.toRadians(spawn.yaw())) * toMiddle > 0.99, color + ": facing the middle");
            MapPoint forge = team.generator;
            assertEquals(Material.IRON_BLOCK, PLAN.at(forge.blockX(), FLOOR, forge.blockZ()).material, color + ": the forge on iron");
            assertTrue(-toMiddle * forge.blockZ() > -toMiddle * spawn.blockZ(), color + ": behind the spawn");
            for (int y = Y; y <= RagoFoundryMap.BUILD_LIMIT; y++) {
                assertNull(PLAN.at(forge.blockX(), y, forge.blockZ()), color + ": nothing over the forge at " + y);
            }
            // facing the middle, the left is east on the north side (+x), west on the south one
            assertEquals(toMiddle * RagoFoundryMap.STALL_X, team.shop.blockX(), color + ": the shop on the left");
            assertEquals(-toMiddle * RagoFoundryMap.STALL_X, team.upgrades.blockX(), color + ": the upgrades on the right");
            for (MapPoint npc : new MapPoint[] {team.shop, team.upgrades}) {
                String who = color + " at " + npc.blockX() + " " + npc.blockZ();
                CtfMaps.Piece stall = PLAN.at(npc.blockX(), FLOOR, npc.blockZ());
                assertEquals(Material.WOOD, stall.material, who + ": on a stall");
                assertNull(PLAN.at(npc.blockX(), Y, npc.blockZ()), who + ": room for the villager");
                assertNull(PLAN.at(npc.blockX(), Y + 1, npc.blockZ()), who);
                CtfMaps.Piece awning = PLAN.at(npc.blockX(), Y + 2, npc.blockZ());
                assertEquals(Material.WOOL, awning.material, who + ": under an awning of its wool");
                assertEquals((int) color.woolData(), awning.data, who);
                int faces = (int) Math.round(-Math.sin(Math.toRadians(npc.yaw())));
                assertEquals(-Integer.signum(npc.blockX()), faces, who + ": facing the road");
            }
        }
    }

    @Test
    void eachBedPointIsTheThroneInTheBoilerHouseReachedFromTheSpawn() {
        BedwarsMap map = map();
        for (TeamColor color : RagoFoundryMap.TEAMS) {
            BedwarsMap.Team team = map.team(color);
            int z = team.bed.blockZ();
            int toMiddle = z < 0 ? 1 : -1;
            assertEquals(0, team.bed.blockX());
            assertEquals(-toMiddle * RagoFoundryMap.THRONE, z, color.name());
            CtfMaps.Piece throne = PLAN.at(0, Y, z);
            assertEquals(Material.QUARTZ_STAIRS, throne.material, color + ": the throne");
            assertEquals(Material.SMOOTH_BRICK, PLAN.at(0, RagoFoundryMap.HOUSE_ROOF, z).material, color + ": under the roof");
            for (int u : new int[] {RagoFoundryMap.HOUSE_FRONT, RagoFoundryMap.HOUSE_BACK}) {
                for (int y = Y; y <= Y + 1; y++) {
                    assertNull(PLAN.at(0, y, -toMiddle * u), color + ": the door at " + u + " " + y);
                }
            }
        }
        Set<Long> reach = walk(new int[] {0, Y, -RagoFoundryMap.SPAWN});
        assertTrue(reach.contains(Instance.key(0, Y + 1, -RagoFoundryMap.THRONE)), "up on the throne");
        assertTrue(reach.contains(Instance.key(0, Y, -RagoFoundryMap.HOUSE_BACK)), "out through the back door");
        assertTrue(reach.contains(Instance.key(RagoFoundryMap.HATCH_X + 1, Y, 1 - RagoFoundryMap.HOUSE_BACK)), "to the hatch");
    }

    @Test
    void theEmeraldsAreOnTheEngineInTheOpenReachedFromEachLane() {
        BedwarsMap map = map();
        Set<Long> reach = walk(new int[] {0, RagoFoundryMap.ENGINE_Y, -RagoFoundryMap.ENGINE_RADIUS + 1});
        for (MapPoint generator : map.emeralds()) {
            int x = generator.blockX();
            int z = generator.blockZ();
            assertEquals(RagoFoundryMap.EMERALD_X, Math.abs(x));
            assertEquals(0, z, "on the middle line");
            assertEquals(RagoFoundryMap.ENGINE_Y, generator.blockY());
            assertEquals(Material.SEA_LANTERN, PLAN.at(x, RagoFoundryMap.ENGINE_FLOOR, z).material, "a sea lantern under it");
            for (int y = generator.blockY(); y <= RagoFoundryMap.BUILD_LIMIT + 4; y++) {
                assertNull(PLAN.at(x, y, z), "nothing over the emeralds at " + y);
            }
            assertTrue(reach.contains(Instance.key(x, generator.blockY(), z)), "walked to from the end of the lane: " + x);
            for (int side = -1; side <= 1; side += 2) {
                assertEquals(Material.GLOWSTONE, PLAN.at(x, generator.blockY() + 3, side * 2).material, "a post each side");
            }
        }
        assertTrue(reach.contains(Instance.key(0, RagoFoundryMap.ENGINE_Y, RagoFoundryMap.ENGINE_RADIUS - 1)), "across to the other lane");
    }

    @Test
    void eachTeamHasItsMineOnItsRight() {
        BedwarsMap map = map();
        for (MapPoint generator : map.diamonds()) {
            boolean north = generator.blockZ() < 0;
            TeamColor color = north ? TeamColor.RED : TeamColor.BLUE;
            TeamColor enemy = north ? TeamColor.BLUE : TeamColor.RED;
            int x = generator.blockX();
            int z = generator.blockZ();
            // facing the middle, the right is west on the north side (-x), east on the south one
            assertEquals(north ? -RagoFoundryMap.MINE_X : RagoFoundryMap.MINE_X, x, color + ": on its right");
            assertEquals(north ? -RagoFoundryMap.MINE_U : RagoFoundryMap.MINE_U, z, color.name());
            assertEquals(Material.SEA_LANTERN, PLAN.at(x, FLOOR, z).material, color + ": a sea lantern under it");
            for (int y = Y; y <= RagoFoundryMap.BUILD_LIMIT + 4; y++) {
                assertNull(PLAN.at(x, y, z), color + ": nothing over the diamonds at " + y);
            }
            assertTrue(distance(generator, map.team(color).spawn) * 2.5 < distance(generator, map.team(enemy).spawn),
                    color + ": its own, by its Works");
            Set<Long> reach = walk(new int[] {x, Y, z});
            int mouth = north ? x - 3 : x + 3;
            assertTrue(reach.contains(Instance.key(mouth - (north ? 2 : -2), Y, z)), color + ": into the mouth of the mine");
        }
    }

    @Test
    void theIslandsStandApartOverTheVoid() {
        for (int u = RagoFoundryMap.ENGINE_RADIUS + 2; u < RagoFoundryMap.BASE_FRONT; u++) {
            for (int y = FLOOR - 12; y <= RagoFoundryMap.BUILD_LIMIT; y++) {
                for (int x = -2; x <= 2; x++) {
                    assertNull(PLAN.at(x, y, -u), "the void of the north lane at " + x + " " + y + " " + -u);
                }
            }
        }
        // between each Works and its Mine, in front of its corner
        int from = RagoFoundryMap.BASE_HALF + 1;
        int to = RagoFoundryMap.MINE_X - RagoFoundryMap.MINE_RADIUS - 2;
        for (int x = from; x <= to; x++) {
            for (int u = RagoFoundryMap.MINE_U - RagoFoundryMap.MINE_RADIUS; u <= RagoFoundryMap.BASE_FRONT; u++) {
                for (int y = FLOOR - 12; y <= RagoFoundryMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(-x, y, -u), "the void between the Works and its Mine at " + -x + " " + y + " " + -u);
                }
            }
        }
        assertTrue(to - from + 1 >= 7, "a bridge to the Mine");
        // the Works, the Engine, two Gasholders, two Cranes, two Slag Heaps, two Mines
        assertEquals(11, pieces(), "nothing loose");
    }

    @Test
    void theLaddersGoUpTheTowersTheCraneAndToTheHatch() {
        for (int side = -1; side <= 1; side += 2) {
            int x = side * (RagoFoundryMap.TOWER_X - 2);
            int z = -RagoFoundryMap.TOWER_U;
            for (int y = Y; y <= RagoFoundryMap.TOWER_TOP; y++) {
                assertEquals(Material.LADDER, PLAN.at(x, y, z).material, "the ladder of the tower at " + x + " " + y);
            }
            assertTrue(PLAN.solid(x + side, RagoFoundryMap.TOWER_TOP, z), "the top of the tower by it");
            assertNull(PLAN.at(x + side, RagoFoundryMap.TOWER_TOP + 1, z), "room to stand on it");
        }
        int cx = RagoFoundryMap.CRANE_X;
        int cz = -RagoFoundryMap.CRANE_U;
        for (int y = Y; y <= RagoFoundryMap.CRANE_TOP; y++) {
            assertEquals(Material.LADDER, PLAN.at(cx, y, cz).material, "the ladder of the crane at " + y);
        }
        for (int y = Y; y <= Y + 1; y++) {
            assertNull(PLAN.at(cx, y, cz + 1), "the door of the crane at " + y);
        }
        assertTrue(PLAN.solid(cx, RagoFoundryMap.CRANE_TOP, cz + 1), "the platform by the hatch");
        for (int dz = 3; dz < 3 + RagoFoundryMap.JIB; dz++) {
            assertEquals(Material.IRON_BLOCK, PLAN.at(cx, RagoFoundryMap.CRANE_TOP, cz + dz).material, "the jib at " + dz);
        }
        int hx = RagoFoundryMap.HATCH_X;
        int hz = 1 - RagoFoundryMap.HOUSE_BACK;
        for (int y = Y; y <= RagoFoundryMap.HOUSE_ROOF; y++) {
            assertEquals(Material.LADDER, PLAN.at(hx, y, hz).material, "the ladder to the hatch at " + y);
        }
    }

    @Test
    void theWaysOfEachWorksAreClearAndWalked() {
        Set<Long> reach = walk(new int[] {0, Y, -RagoFoundryMap.SPAWN});
        for (int u = RagoFoundryMap.BASE_FRONT; u <= RagoFoundryMap.BASE_BACK; u++) {
            for (int x = -RagoFoundryMap.BASE_HALF; x <= RagoFoundryMap.BASE_HALF; x++) {
                if (!RagoFoundryMap.way(x, u)) {
                    continue;
                }
                String at = x + " " + -u;
                assertTrue(PLAN.solid(x, FLOOR, -u), "the floor at " + at);
                for (int y = Y; y <= Y + 1; y++) {
                    assertNull(PLAN.at(x, y, -u), "nothing on the way at " + at + " " + y);
                }
                assertTrue(reach.contains(Instance.key(x, Y, -u)), "walked from the spawn to " + at);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            int corner = side * (RagoFoundryMap.BASE_HALF - 1);
            assertTrue(reach.contains(Instance.key(corner, Y, -RagoFoundryMap.BASE_FRONT - 1)), "the front corner " + side);
        }
    }

    @Test
    void theMapIsTheSameForBothTeamsTurnedHalfATurn() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            CtfMaps.Piece other = PLAN.at(-x, y, -z);
            String at = piece.material + " at " + x + " " + y + " " + z;
            assertNotNull(other, "the same half a turn on: " + at);
            assertEquals(piece.material, other.material, at);
            boolean team = piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY;
            if (team && (piece.data == RED || piece.data == BLUE)) {
                assertEquals(piece.data == RED ? BLUE : RED, other.data, "the other team's colour: " + at);
                assertEquals(z < 0 ? RED : BLUE, piece.data, "red in the north, blue in the south: " + at);
            } else {
                assertEquals(HalfTurn.data(piece.material, piece.data), other.data, at);
            }
        }
    }

    @Test
    void everyBlockIsBetweenTheVoidAndTheBuildLimitAndTheMapIsSmall() {
        for (long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            assertTrue(y > RagoFoundryMap.VOID_Y + 3, "over the void that kills at " + y);
            assertTrue(y < RagoFoundryMap.BUILD_LIMIT, "under the build limit at " + y);
        }
        assertTrue(PLAN.blocks.size() < 25000, "a map for a small host: " + PLAN.blocks.size());
    }

    @Test
    void nothingFallsFlowsGrowsOrPops() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            String at = piece.material + " at " + x + " " + y + " " + z;
            switch (piece.material) {
                case LADDER: {
                    assertTrue(piece.data >= 2 && piece.data <= 5, "a ladder turned to a side: " + at);
                    int[] back = LADDER_BACK[piece.data];
                    CtfMaps.Piece on = PLAN.at(x + back[0], y, z + back[1]);
                    assertTrue(on != null && on.material.isOccluding(), "a ladder on a whole block: " + at);
                    break;
                }
                case RAILS:
                    assertTrue(PLAN.solid(x, y - 1, z), "a rail on a block: " + at);
                    break;
                case AIR:
                case SAND:
                case GRAVEL:
                case WATER:
                case STATIONARY_WATER:
                case LAVA:
                case STATIONARY_LAVA:
                case TORCH:
                case VINE:
                case GRASS:
                case LEAVES:
                case LEAVES_2:
                    throw new AssertionError(at + ": nothing that falls, flows, grows or pops, no air in the plan");
                default:
                    break;
            }
        }
    }

    private static double distance(MapPoint a, MapPoint b) {
        double dx = a.x() - b.x();
        double dz = a.z() - b.z();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** The pieces of the map: blocks joined by a face. */
    private static int pieces() {
        Set<Long> seen = new HashSet<>();
        int pieces = 0;
        int[][] near = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (long start : PLAN.blocks.keySet()) {
            if (!seen.add(start)) {
                continue;
            }
            pieces++;
            ArrayDeque<Long> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                long key = queue.poll();
                for (int[] d : near) {
                    long next = Instance.key(Instance.xOf(key) + d[0], Instance.yOf(key) + d[1], Instance.zOf(key) + d[2]);
                    if (PLAN.blocks.containsKey(next) && seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
        }
        return pieces;
    }

    private static boolean passable(int x, int y, int z) {
        return !PLAN.solid(x, y, z);
    }

    /** Where a player goes from a place: a step, a jump up one block, a drop of three at most. */
    private static Set<Long> walk(int[] from) {
        long start = Instance.key(from[0], from[1], from[2]);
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
                    boolean room = passable(nx, ny, nz) && passable(nx, ny + 1, nz) && (ny <= y || passable(x, y + 2, z));
                    CtfMaps.Piece floor = PLAN.at(nx, ny - 1, nz);
                    boolean stand = floor != null && floor.material.isSolid() && floor.material != Material.FENCE
                            && floor.material != Material.IRON_FENCE;
                    if (room && stand) {
                        long next = Instance.key(nx, ny, nz);
                        if (seen.add(next)) {
                            queue.add(next);
                        }
                        break;
                    }
                    if (ny < y && !(passable(nx, ny, nz) && passable(nx, ny + 1, nz))) {
                        break;
                    }
                }
            }
        }
        return seen;
    }
}
