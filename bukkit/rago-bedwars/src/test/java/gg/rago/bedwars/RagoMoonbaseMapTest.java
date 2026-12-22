package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Moonbase, a second map for Capture the Flag on the bridge, as {@link CaptureTheFlagGame} reads it
 * and as players use it, without a server: the measures of CtfBridge; the clay of the bridge the only
 * clay of the map (the clay breaks); the lane of the bridge clear; the way from each spawn to its flag;
 * each side the other turned half a turn; the Earth under the void; nothing loose, nothing that falls.
 */
class RagoMoonbaseMapTest {

    private static final CtfMaps.Plan PLAN = RagoMoonbaseMap.plan();
    private static final int FLOOR = RagoMoonbaseMap.FLOOR;
    private static final int Y = RagoMoonbaseMap.Y;
    private static final int RED = TeamColor.RED.woolData();
    private static final int BLUE = TeamColor.BLUE.woolData();
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** The blocks of the map: none falls (sand, gravel), flows, grows or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.STONE, Material.ENDER_STONE, Material.COBBLESTONE,
            Material.COAL_ORE, Material.COAL_BLOCK, Material.OBSIDIAN, Material.WOOL, Material.STAINED_CLAY,
            Material.STAINED_GLASS, Material.SEA_LANTERN, Material.GLOWSTONE, Material.QUARTZ_BLOCK, Material.STEP,
            Material.IRON_BLOCK, Material.IRON_FENCE, Material.GOLD_BLOCK);

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RagoMoonbaseMap.WORLD);
        RagoMoonbaseMap.layout(map);
        return map;
    }

    /** The block a player stands on at this point. */
    private static CtfMaps.Piece under(MapPoint point) {
        return PLAN.at(point.blockX(), point.blockY() - 1, point.blockZ());
    }

    @Test
    void thePointsAndTheBuildHeightAreThoseOfCtfBridge() {
        BedwarsMap map = map();
        BedwarsMap bridge = new BedwarsMap(CtfMaps.BRIDGE);
        CtfMaps.bridgeLayout(bridge);
        assertTrue(map.playable());
        assertEquals(2, map.sides());
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no generator");
        assertEquals(bridge.buildLimit(), map.buildLimit(), "the nine blocks of height of The Bridge");
        assertEquals(bridge.floorY(), map.floorY());
        assertEquals(bridge.voidY(), map.voidY());
        for (TeamColor color : RagoMoonbaseMap.TEAMS) {
            BedwarsMap.Team team = map.team(color);
            BedwarsMap.Team old = bridge.team(color);
            assertEquals(old.spawn.blockX(), team.spawn.blockX(), color + ": the spawn where it is on CtfBridge");
            assertEquals(old.spawn.yaw(), team.spawn.yaw(), color + ": facing the bridge");
            assertEquals(old.bed.blockX(), team.bed.blockX(), color + ": the flag where it is on CtfBridge");
            assertEquals(old.bed.blockY(), team.bed.blockY());
            CtfMaps.Piece strip = under(team.spawn);
            assertEquals(Material.WOOL, strip.material, color + ": the spawn on its landing strip");
            assertEquals((int) color.woolData(), strip.data);
            assertNull(PLAN.at(team.spawn.blockX(), Y, 0), color + ": room to stand");
            assertNull(PLAN.at(team.spawn.blockX(), Y + 1, 0));
            MapPoint flag = team.bed;
            assertEquals(Material.GOLD_BLOCK, under(flag).material, color + ": the flag on gold");
            for (int y = Y; y <= map.buildLimit() + 4; y++) {
                assertNull(PLAN.at(flag.blockX(), y, flag.blockZ()), color + ": nothing over the flag at " + y);
            }
        }
    }

    @Test
    void theBridgeIsTheOnlyClayOfTheMap() {
        for (int x = -RagoMoonbaseMap.BRIDGE_HALF; x <= RagoMoonbaseMap.BRIDGE_HALF; x++) {
            CtfMaps.Piece piece = PLAN.at(x, FLOOR, 0);
            assertNotNull(piece, "the bridge at x " + x);
            assertEquals(Material.STAINED_CLAY, piece.material, "clay at x " + x);
            assertEquals(x < 0 ? RED : x > 0 ? BLUE : 0, piece.data);
        }
        int clay = 0;
        for (CtfMaps.Piece piece : PLAN.blocks.values()) {
            clay += piece.material == Material.STAINED_CLAY ? 1 : 0;
        }
        assertEquals(2 * RagoMoonbaseMap.BRIDGE_HALF + 1, clay, "the clay breaks in the game: nothing else of clay");
        assertNotNull(PLAN.at(RagoMoonbaseMap.BASE_FRONT, FLOOR, 0), "the blue base right after the bridge");
        assertNotNull(PLAN.at(-RagoMoonbaseMap.BASE_FRONT, FLOOR, 0), "the red one");
    }

    @Test
    void theLaneOfTheBridgeIsClear() {
        int low = FLOOR - RagoMoonbaseMap.BUILD;
        int high = FLOOR + RagoMoonbaseMap.BUILD;
        for (int x = -RagoMoonbaseMap.BRIDGE_HALF; x <= RagoMoonbaseMap.BRIDGE_HALF; x++) {
            for (int z = -8; z <= 8; z++) {
                for (int y = low - 2; y <= high + 2; y++) {
                    if (z == 0 && y == FLOOR) {
                        continue;
                    }
                    assertNull(PLAN.at(x, y, z), "nothing but the bridge round it at " + x + " " + y + " " + z);
                }
            }
        }
    }

    @Test
    void fromEachSpawnTheWayToItsFlagIsOpen() {
        BedwarsMap map = map();
        for (TeamColor color : RagoMoonbaseMap.TEAMS) {
            BedwarsMap.Team team = map.team(color);
            Set<Long> reach = walk(team.spawn);
            int side = color == TeamColor.RED ? -1 : 1;
            assertTrue(reach.contains(Instance.key(team.bed.blockX(), Y, 0)), color + ": onto the flag");
            assertTrue(reach.contains(Instance.key(side * RagoMoonbaseMap.BASE_FRONT, Y, 0)), color + ": to the bridge");
            for (int x = RagoMoonbaseMap.BASE_FRONT; x <= RagoMoonbaseMap.FLAG_X; x++) {
                for (int z = -1; z <= 1; z++) {
                    assertTrue(reach.contains(Instance.key(side * x, Y, side * z)), color + ": the landing strip at " + x + " " + z);
                }
            }
            // the corners behind the habitat and the dish: round the decor
            assertTrue(reach.contains(Instance.key(side * (RagoMoonbaseMap.BASE_BACK - 1), Y, side * -3)), color + ": behind the flag");
        }
    }

    @Test
    void theEarthIsFarUnderTheVoidAndEverythingElseOverIt() {
        int earth = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            if (RagoMoonbaseMap.inEarth(x, y, z)) {
                earth++;
                assertEquals(Material.WOOL, entry.getValue().material);
                assertTrue(y < RagoMoonbaseMap.VOID_Y - 10, "where nobody falls alive: " + y);
            } else {
                assertTrue(y > RagoMoonbaseMap.VOID_Y + 3, "over the void that kills: " + entry.getValue().material + " at " + x
                        + " " + y + " " + z);
            }
        }
        assertTrue(earth > 1500, "a round shell: " + earth);
        assertTrue(y0(), "the Earth over the bottom of the world");
    }

    private static boolean y0() {
        return RagoMoonbaseMap.EARTH_Y - RagoMoonbaseMap.EARTH_RADIUS > 1;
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
            boolean team = piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY
                    || piece.material == Material.STAINED_GLASS;
            if (team && (piece.data == RED || piece.data == BLUE)) {
                assertEquals(piece.data == RED ? BLUE : RED, other.data, "the other team's colour: " + at);
                assertEquals(x < 0 ? RED : BLUE, piece.data, "red in the west, blue in the east: " + at);
            } else {
                assertEquals(HalfTurn.data(piece.material, piece.data), other.data, at);
            }
        }
    }

    @Test
    void nothingIsLooseNothingFallsAndTheMapIsSmall() {
        for (CtfMaps.Piece piece : PLAN.blocks.values()) {
            assertTrue(BLOCKS.contains(piece.material), "nothing falls, flows, grows or pops off: " + piece.material);
        }
        // the bases and their bridge, six asteroids, two satellites, the Earth
        assertEquals(10, pieces(), "nothing loose");
        assertTrue(PLAN.blocks.size() < 15000, "a map for a small host: " + PLAN.blocks.size());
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

    /** Where a player walks from a point on a base: a step, a jump up one block, a drop of three at most. */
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
                    boolean room = !PLAN.solid(nx, ny, nz) && !PLAN.solid(nx, ny + 1, nz) && (ny <= y || !PLAN.solid(x, y + 2, z));
                    CtfMaps.Piece floor = PLAN.at(nx, ny - 1, nz);
                    boolean stand = floor != null && floor.material.isSolid() && floor.material != Material.IRON_FENCE;
                    if (room && stand) {
                        if (seen.add(Instance.key(nx, ny, nz))) {
                            queue.add(Instance.key(nx, ny, nz));
                        }
                        break;
                    }
                    if (ny < y && (PLAN.solid(nx, ny, nz) || PLAN.solid(nx, ny + 1, nz))) {
                        break;
                    }
                }
            }
        }
        return seen;
    }
}
