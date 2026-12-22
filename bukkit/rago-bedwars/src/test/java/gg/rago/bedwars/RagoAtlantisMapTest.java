package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * Rago Atlantis, a second map for Tower Fast, as {@link TowerFastGame} reads it and as players use it,
 * without a server: the pools and the walls of cobwebs where the game looks for them, the golden apples
 * of the middle on the gold; the ways from each spawn to the other pool (walked, climbed, dropped and
 * jumped as a player does, with the walk of {@link TowerFastMapTest}); each side the other turned half a
 * turn; nothing loose, nothing that falls.
 */
class RagoAtlantisMapTest {

    private static final CtfMaps.Plan PLAN = RagoAtlantisMap.plan();
    private static final int FLOOR = RagoAtlantisMap.FLOOR;
    private static final int Y = RagoAtlantisMap.Y;
    private static final int TOP = RagoAtlantisMap.TOP;
    private static final TeamColor[] TEAMS = RagoAtlantisMap.TEAMS;
    private static final int RED = TeamColor.RED.woolData();
    private static final int BLUE = TeamColor.BLUE.woolData();
    /** The blocks of the map: none falls (sand, gravel), flows, grows or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.PRISMARINE, Material.SEA_LANTERN, Material.QUARTZ_BLOCK,
            Material.QUARTZ_STAIRS, Material.STEP, Material.STAINED_CLAY, Material.STAINED_GLASS, Material.SPONGE,
            Material.GOLD_BLOCK, Material.WEB, Material.WOOL);

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RagoAtlantisMap.WORLD);
        RagoAtlantisMap.layout(map);
        return map;
    }

    private static CtfMaps.Plan copy() {
        CtfMaps.Plan copy = new CtfMaps.Plan();
        copy.blocks.putAll(PLAN.blocks);
        return copy;
    }

    @Test
    void thePointsAreThoseOfTowerFastEachSpawnOnItsWoolFacingTheMiddle() {
        BedwarsMap map = map();
        assertEquals(2, map.sides());
        assertEquals(2, map.completeTeams().size());
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no generator in Tower Fast");
        assertEquals(RagoAtlantisMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(TowerFastMap.BUILD_LIMIT, map.buildLimit(), "the anti-tower of Tower Fast");
        assertEquals(RagoAtlantisMap.VOID_Y, map.voidY());
        for (TeamColor color : TEAMS) {
            int side = TowerFastMap.side(color);
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            assertEquals(side * RagoAtlantisMap.SPAWN_X, spawn.blockX(), color + ": red in the west, blue in the east");
            assertEquals(0, spawn.blockZ());
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), FLOOR, 0);
            assertEquals(Material.WOOL, under.material, color + ": on its wool");
            assertEquals((int) color.woolData(), under.data, color.name());
            assertNull(PLAN.at(spawn.blockX(), Y, 0), color + ": room to stand");
            assertNull(PLAN.at(spawn.blockX(), Y + 1, 0), color + ": room for the head");
            assertTrue(-Math.sin(Math.toRadians(spawn.yaw())) * -side > 0.99, color + ": facing the middle");
            assertEquals(side * RagoAtlantisMap.POOL_X, team.bed.blockX(), color + ": the bed point on its pool");
            assertEquals(Y, team.bed.blockY());
            assertTrue(Math.abs(spawn.blockX()) > Math.abs(team.bed.blockX()), color + ": the spawn behind its pool");
        }
    }

    @Test
    void eachPoolIsAPitWhereTheGameLooksForItNothingInItOrOverIt() {
        BedwarsMap map = map();
        int half = TowerFastMap.POOL_HALF;
        for (TeamColor color : TEAMS) {
            MapPoint pool = map.team(color).bed;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    int x = pool.blockX() + dx;
                    int z = pool.blockZ() + dz;
                    CtfMaps.Piece bottom = PLAN.at(x, FLOOR - TowerFastMap.POOL_DEPTH, z);
                    assertEquals(Material.STAINED_GLASS, bottom.material, color + ": the bottom of the pit at " + x + " " + z);
                    assertEquals((int) color.woolData(), bottom.data, color + ": of the team's glass");
                    assertTrue(TowerFastMap.inPool(x + 0.5, FLOOR - 2, z + 0.5, pool), color + ": a player down in it is in it");
                }
            }
            for (int dx = -half - 1; dx <= half + 1; dx++) {
                for (int dz = -half - 1; dz <= half + 1; dz++) {
                    if (Math.abs(dx) <= half && Math.abs(dz) <= half) {
                        continue;
                    }
                    assertTrue(PLAN.solid(pool.blockX() + dx, FLOOR, dz), color + ": the rim of the pool");
                }
            }
        }
        for (long key : PLAN.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            for (TeamColor color : TEAMS) {
                assertFalse(TowerFastMap.overPool(x, y, z, map.team(color).bed), "nothing in the pool of " + color + " or over it at "
                        + x + " " + y + " " + z);
            }
        }
    }

    @Test
    void theCobwebsAreTheWallsTheGameLetsGrowBackWithTwoDoors() {
        int webs = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            long key = entry.getKey();
            boolean web = entry.getValue().material == Material.WEB;
            assertEquals(web, TowerFastMap.wallWeb(Instance.xOf(key), Instance.yOf(key), Instance.zOf(key)),
                    "the cobwebs of the map are those of the walls, and only them: " + Instance.xOf(key) + " "
                            + Instance.yOf(key) + " " + Instance.zOf(key));
            webs += web ? 1 : 0;
        }
        assertEquals(2 * 2 * 9, webs, "two walls, two blocks high, 9 columns of cobwebs");
        for (int side = -1; side <= 1; side += 2) {
            int x = side * RagoAtlantisMap.WEB_X;
            for (int z : new int[] {-RagoAtlantisMap.DOOR_Z, RagoAtlantisMap.DOOR_Z}) {
                assertNull(PLAN.at(x, Y, z), "a door");
                assertNull(PLAN.at(x, Y + 1, z));
                assertNotNull(PLAN.at(x, Y + 2, z), "a slab over the door");
                assertTrue(PLAN.solid(x, Y, z - 1) && PLAN.solid(x, Y + 1, z + 1), "a post each side of it");
            }
            assertTrue(Math.abs(x) < RagoAtlantisMap.POOL_X - TowerFastMap.POOL_HALF - 1, "in front of the pool");
            assertTrue(Math.abs(x) > RagoAtlantisMap.GATE_X + 1, "behind the gate");
        }
    }

    @Test
    void theGoldenApplesAppearOnTheGoldInTheOpen() {
        BedwarsMap map = map();
        MapPoint one = map.team(TeamColor.RED).bed;
        MapPoint other = map.team(TeamColor.BLUE).bed;
        int x = (int) Math.floor((one.blockX() + other.blockX()) / 2.0);
        int z = (int) Math.floor((one.blockZ() + other.blockZ()) / 2.0);
        assertEquals(0, x, "where TowerFastGame drops them: half-way between the pools");
        assertEquals(0, z);
        assertEquals(Material.GOLD_BLOCK, PLAN.at(x, FLOOR, z).material);
        for (int y = Y; y <= RagoAtlantisMap.BUILD_LIMIT + 4; y++) {
            assertNull(PLAN.at(x, y, z), "nothing over the gold at " + y);
        }
    }

    @Test
    void fromEachSpawnSeveralWaysLeadToTheOtherPool() {
        BedwarsMap map = map();
        for (TeamColor color : TEAMS) {
            TeamColor other = color == TeamColor.RED ? TeamColor.BLUE : TeamColor.RED;
            MapPoint spawn = map.team(color).spawn;
            MapPoint pool = map.team(other).bed;
            int enemy = TowerFastMap.side(other);
            assertTrue(new TowerFastMapTest.Walk(PLAN, true, 3).reaches(spawn, pool), color + ": through the cobwebs");
            assertTrue(new TowerFastMapTest.Walk(PLAN, false, 3).reaches(spawn, pool), color + ": through a door");

            CtfMaps.Plan doorsShut = copy();
            for (int z : new int[] {-RagoAtlantisMap.DOOR_Z, RagoAtlantisMap.DOOR_Z}) {
                doorsShut.fill(enemy * RagoAtlantisMap.WEB_X, Y, z, enemy * RagoAtlantisMap.WEB_X, Y + 1, z, Material.BRICK, 0);
            }
            assertTrue(new TowerFastMapTest.Walk(doorsShut, false, 3).reaches(spawn, pool),
                    color + ": the doors shut with bricks, down from an aqueduct behind the wall");

            CtfMaps.Plan noCauseways = copy();
            // the causeways, their keels and the middle line of the Agora
            noCauseways.clear(1 - RagoAtlantisMap.GATE_X, FLOOR - 1, -RagoAtlantisMap.BRIDGE_HALF, RagoAtlantisMap.GATE_X - 1, FLOOR,
                    RagoAtlantisMap.BRIDGE_HALF);
            assertTrue(new TowerFastMapTest.Walk(noCauseways, true, 3).reaches(spawn, pool),
                    color + ": by the Ring and the aqueducts alone, jumping their gaps");
            assertFalse(new TowerFastMapTest.Walk(noCauseways, true, 2).reaches(spawn, pool),
                    color + ": a gap of " + RagoAtlantisMap.GAP + " blocks: a real jump (or bricks)");

            CtfMaps.Plan noAqueducts = copy();
            for (int w = -1; w <= 1; w += 2) {
                noAqueducts.clear(-RagoAtlantisMap.WALK_TO, TOP, w * RagoAtlantisMap.WALK_Z, RagoAtlantisMap.WALK_TO, TOP,
                        w * (RagoAtlantisMap.WALK_Z + 1));
            }
            assertTrue(new TowerFastMapTest.Walk(noAqueducts, true, 3).reaches(spawn, pool), color + ": by the causeways alone");
        }
    }

    @Test
    void theWaysUpAndDownAreThoseOfAPlayer() {
        for (int side = -1; side <= 1; side += 2) {
            for (int w = -1; w <= 1; w += 2) {
                int z = w * RagoAtlantisMap.WALK_Z;
                assertNotNull(PLAN.at(side * (RagoAtlantisMap.GAP_X - 1), TOP, z), "the edge before the gap");
                for (int i = 0; i < RagoAtlantisMap.GAP; i++) {
                    assertNull(PLAN.at(side * (RagoAtlantisMap.GAP_X + i), TOP, z), "the gap");
                    assertNull(PLAN.at(side * (RagoAtlantisMap.GAP_X + i), TOP, z + w), "the gap");
                }
                assertNotNull(PLAN.at(side * (RagoAtlantisMap.GAP_X + RagoAtlantisMap.GAP), TOP, z), "the edge after the gap");
                // from an aqueduct, behind the wall of cobwebs, down onto the floor of the base: no fall damage
                int x = side * (RagoAtlantisMap.WEB_X + 2);
                assertNotNull(PLAN.at(x, TOP, z), "the aqueduct beside the base");
                assertTrue(PLAN.solid(x, FLOOR, w * RagoAtlantisMap.BASE_HALF), "the floor of the base under it");
                assertNull(PLAN.at(x, Y, w * RagoAtlantisMap.BASE_HALF), "room to land");
                assertEquals(3, TOP - FLOOR, "a drop of 3 blocks: no fall damage");
            }
            // the gate: three wide, two high under the rampart
            for (int z = -RagoAtlantisMap.BRIDGE_HALF; z <= RagoAtlantisMap.BRIDGE_HALF; z++) {
                for (int dx = 0; dx <= 1; dx++) {
                    int x = side * (RagoAtlantisMap.GATE_X + dx);
                    assertNull(PLAN.at(x, Y, z), "the gate");
                    assertNull(PLAN.at(x, Y + 1, z));
                    assertNotNull(PLAN.at(x, TOP, z), "the rampart over it");
                }
            }
            // the causeway under the Ring and the arch: room for a player
            for (int u = RagoAtlantisMap.MID_RADIUS + 1; u < RagoAtlantisMap.GATE_X; u++) {
                for (int z = -RagoAtlantisMap.BRIDGE_HALF; z <= RagoAtlantisMap.BRIDGE_HALF; z++) {
                    assertTrue(PLAN.solid(side * u, FLOOR, z), "the causeway at " + side * u + " " + z);
                    assertNull(PLAN.at(side * u, Y, z), "nothing on it");
                    assertNull(PLAN.at(side * u, Y + 1, z), "nothing over a player's head");
                }
            }
            assertNotNull(PLAN.at(side * 13, TOP, 0), "the Ring over the causeway");
            assertNotNull(PLAN.at(side * RagoAtlantisMap.ARCH_X, TOP, 0), "the arch over it");
        }
    }

    @Test
    void theRingGoesRoundTheMiddleAndTheIsletsStandApart() {
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                if (RagoAtlantisMap.inRing(x, z)) {
                    assertTrue(PLAN.solid(x, TOP, z), "the Ring at " + x + " " + z);
                }
            }
        }
        // the Agora, the main island, the two tridents, the four ruins
        assertEquals(7, pieces(), "nothing loose");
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
    void everyBlockLeavesRoomToBuildOverItNothingFallsAndTheMapIsSmall() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int y = Instance.yOf(entry.getKey());
            String at = entry.getValue().material + " at " + Instance.xOf(entry.getKey()) + " " + y + " "
                    + Instance.zOf(entry.getKey());
            assertTrue(y < RagoAtlantisMap.BUILD_LIMIT - 2, "room to build over every block: " + at);
            assertTrue(y > RagoAtlantisMap.VOID_Y + 3, "over the void that kills: " + at);
            assertTrue(BLOCKS.contains(entry.getValue().material), "nothing falls, flows, grows or pops off: " + at);
        }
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
}
