package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The Rago Railway, the map of Rail Rush (Abel, 12/12: « a condition de créé une map unique »), without a server. */
class RailRushMapTest {

    private static final CtfMaps.Plan PLAN = RailRushMap.plan();
    private static final int FLOOR = RailRushMap.FLOOR;
    private static final int Y = RailRushMap.Y;

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RailRushMap.WORLD);
        RailRushMap.layout(map);
        return map;
    }

    /** The rails of the map as the cart sees them, and those a test lays. */
    private static final class Track implements RailRushTrack.Rails {
        final Map<Long, Integer> laid = new HashMap<>();

        Track lay(int x, int y, int z, int shape) {
            laid.put(Instance.key(x, y, z), shape);
            return this;
        }

        @Override
        public int shape(int x, int y, int z) {
            Integer shape = laid.get(Instance.key(x, y, z));
            if (shape != null) {
                return shape;
            }
            CtfMaps.Piece piece = PLAN.at(x, y, z);
            return piece != null && piece.material == Material.RAILS ? piece.data : -1;
        }
    }

    @Test
    void theMapIsPlayableByTwoTeamsAndOnlyByItsModes() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "2v2 and 4v4: two teams");
        assertEquals(2, map.completeTeams().size());
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no forge");
        assertTrue(MapStore.ownModesOnly(RailRushMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragorailway"), "whatever the case of its name");
        assertEquals(RailRushMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(RailRushMap.VOID_Y, map.voidY());
        BedwarsMap back = BedwarsMap.fromYaml(RailRushMap.WORLD, map.toYaml());
        assertEquals(2, back.completeTeams().size(), "kept in bedwars.yml");
    }

    @Test
    void eachTeamSpawnsOnItsWoolAtTheBackOfItsBaseFacingTheMiddle() {
        BedwarsMap map = map();
        assertEquals(-1, RailRushMap.side(TeamColor.RED), "red in the west");
        assertEquals(1, RailRushMap.side(TeamColor.BLUE), "blue in the east");
        for (TeamColor color : RailRushMap.TEAMS) {
            int side = RailRushMap.side(color);
            MapPoint spawn = map.team(color).spawn;
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertNotNull(under, color + ": ground under the spawn");
            assertEquals(Material.WOOL, under.material, color + ": on its wool");
            assertEquals((int) color.woolData(), under.data, color.name());
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY(), spawn.blockZ()), color + ": room to stand");
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY() + 1, spawn.blockZ()), color + ": room for the head");
            assertEquals(side * RailRushMap.SPAWN_X, spawn.blockX(), color + ": at the back of its base");
            double yaw = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(yaw) * -side > 0.99, color + ": facing the middle");
            assertNull(map.team(color).upgrades, color + ": no upgrade");
        }
    }

    @Test
    void eachCartStartsOnTheRailsOfItsStationAgainstABufferStop() {
        for (TeamColor color : RailRushMap.TEAMS) {
            int side = RailRushMap.side(color);
            int lane = RailRushMap.lane(side);
            for (int distance = RailRushMap.BASE_FRONT; distance <= RailRushMap.START_X; distance++) {
                int x = side * distance;
                CtfMaps.Piece rail = PLAN.at(x, Y, lane);
                assertNotNull(rail, color + ": a rail of the station at " + x);
                assertEquals(Material.RAILS, rail.material, color + " at " + x);
                assertEquals(1, rail.data, color + ": along x, from the buffer stop to the middle, at " + x);
                assertTrue(PLAN.solid(x, FLOOR, lane), color + ": a rail stands on a block at " + x);
                assertNull(PLAN.at(x, Y + 1, lane), color + ": room for the cart at " + x);
                assertNull(PLAN.at(x, Y + 2, lane), color + ": and over it at " + x);
            }
            CtfMaps.Piece buffer = PLAN.at(side * RailRushMap.BUFFER_X, Y, lane);
            assertNotNull(buffer, color + ": a buffer stop behind the cart");
            assertTrue(buffer.material.isSolid(), color + ": a buffer stop that stops");
            int past = side * (RailRushMap.BASE_FRONT - 1);
            assertNull(PLAN.at(past, Y, lane), color + ": the void after the station");
            assertNull(PLAN.at(past, FLOOR, lane), color + ": the team lays the rest, on its wool");
            // without a rail laid, the cart waits at the front of its base
            RailRushTrack.Spot at = new RailRushTrack.Spot(side * RailRushMap.START_X, Y, lane);
            RailRushTrack.Spot from = new RailRushTrack.Spot(side * RailRushMap.BUFFER_X, Y, lane);
            Track track = new Track();
            for (RailRushTrack.Spot next; (next = RailRushTrack.next(track, at, from, -side)) != null; ) {
                assertEquals(at.x - side, next.x, color + ": towards the middle");
                from = at;
                at = next;
            }
            assertEquals(side * RailRushMap.BASE_FRONT, at.x, color + ": the end of the rails of the map");
        }
        assertEquals(-RailRushMap.lane(-1), RailRushMap.lane(1), "a line for each team, face to face");
        assertTrue(RailRushMap.lane(1) != 0, "not through the signal box");
    }

    @Test
    void aStraightTrackLaidOverTheVoidTakesEachCartToTheOtherDepotInAMinute() {
        for (TeamColor color : RailRushMap.TEAMS) {
            int side = RailRushMap.side(color);
            int lane = RailRushMap.lane(side);
            int heading = -side;
            Track track = new Track();
            int laid = 0;
            for (int x = side * (RailRushMap.BASE_FRONT - 1); x != -side * RailRushMap.DEPOT_X + heading; x += heading) {
                assertNull(PLAN.at(x, Y, lane), color + ": room to lay a rail at " + x);
                assertNull(PLAN.at(x, Y + 1, lane), color + ": room for the cart at " + x);
                track.lay(x, Y, lane, 1);
                laid++;
            }
            assertEquals(50, laid, color + ": the rails to lay, the void and the middle included");
            RailRushTrack.Spot at = new RailRushTrack.Spot(side * RailRushMap.START_X, Y, lane);
            RailRushTrack.Spot from = new RailRushTrack.Spot(side * RailRushMap.BUFFER_X, Y, lane);
            int toGo = RailRushMap.toGo(side, at.x);
            assertEquals(60, toGo, color + ": 60 blocks to go at the start");
            int steps = 0;
            while (!RailRushMap.inDepot(-side, at.x, at.z)) {
                RailRushTrack.Spot next = RailRushTrack.next(track, at, from, heading);
                assertNotNull(next, color + ": the track goes on after " + at);
                assertEquals(at.x + heading, next.x, color + ": straight on");
                from = at;
                at = next;
                steps++;
                assertEquals(--toGo, RailRushMap.toGo(side, at.x), color + ": a block less to go at " + at);
                assertFalse(RailRushMap.inDepot(side, at.x, at.z), color + ": never through its own depot");
                assertTrue(steps <= 100, color + ": it gets there");
            }
            assertEquals(60, steps, color + ": a minute at a block a second");
            assertEquals(0, RailRushMap.toGo(side, at.x), color + ": nothing more to go in the depot");
            assertEquals(-side * (RailRushMap.DEPOT_X - RailRushMap.DEPOT_HALF), at.x, color + ": its first block");
            assertEquals(Material.GOLD_BLOCK, PLAN.at(at.x, FLOOR, at.z).material, color + ": on the gold of the depot");
        }
    }

    @Test
    void eachDepotIsASquareOfGoldInARingOfCoalOnTheOtherTeamsLine() {
        BedwarsMap map = map();
        for (TeamColor color : RailRushMap.TEAMS) {
            int side = RailRushMap.side(color);
            int lane = RailRushMap.lane(-side);
            int middle = side * RailRushMap.DEPOT_X;
            int ring = RailRushMap.DEPOT_HALF + 1;
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    int x = middle + dx;
                    int z = lane + dz;
                    String at = color + " at " + x + " " + z;
                    boolean in = Math.abs(dx) <= RailRushMap.DEPOT_HALF && Math.abs(dz) <= RailRushMap.DEPOT_HALF;
                    assertEquals(in ? Material.GOLD_BLOCK : Material.COAL_BLOCK, PLAN.at(x, FLOOR, z).material, at);
                    assertEquals(in, RailRushMap.inDepot(side, x, z), at + ": the depot, its gold");
                    assertFalse(RailRushMap.inDepot(-side, x, z), at + ": not the depot of the other base");
                    assertNull(PLAN.at(x, Y, z), at + ": nothing on the depot");
                }
            }
            for (int x = side * RailRushMap.BASE_FRONT; x != middle - side * ring; x += side) {
                CtfMaps.Piece bed = PLAN.at(x, FLOOR, lane);
                assertEquals(Material.STONE, bed.material, color + ": the track bed to the depot at " + x);
                assertEquals(5, bed.data, color + ": andesite at " + x);
            }
            MapPoint goal = map.team(color).bed;
            assertEquals(middle, goal.blockX(), color + ": the depot it defends");
            assertEquals(Y, goal.blockY(), color.name());
            assertEquals(lane, goal.blockZ(), color.name());
            assertFalse(RailRushMap.inDepot(side, middle, RailRushMap.lane(side)), color + ": not on its own line");
        }
    }

    @Test
    void bothLinesCrossTheSignalBoxClear() {
        for (int side : new int[] {-1, 1}) {
            int lane = RailRushMap.lane(side);
            for (int x = -RailRushMap.MID_HALF_X; x <= RailRushMap.MID_HALF_X; x++) {
                assertTrue(RailRushMap.inMiddle(x, lane), "the line on the island at " + x);
                CtfMaps.Piece bed = PLAN.at(x, FLOOR, lane);
                assertEquals(Material.STONE, bed.material, "a bed of andesite under the line at " + x);
                assertEquals(5, bed.data, "andesite at " + x);
                for (int y = Y; y <= Y + 3; y++) {
                    assertNull(PLAN.at(x, y, lane), "nothing in the way at " + x + " " + y);
                }
            }
        }
        assertFalse(RailRushMap.inMiddle(RailRushMap.MID_HALF_X + 1, 0), "the void after it");
        assertFalse(RailRushMap.inMiddle(RailRushMap.MID_HALF_X, RailRushMap.MID_HALF_Z), "its corners cut");
        assertTrue(RailRushMap.inMiddle(0, RailRushMap.MID_HALF_Z));
        for (int x : new int[] {-RailRushMap.BOX_HALF, RailRushMap.BOX_HALF}) {
            assertNull(PLAN.at(x, Y, 0), "a doorway into the signal box on each side facing a base");
            assertNull(PLAN.at(x, Y + 1, 0));
            assertNotNull(PLAN.at(x, Y + 2, 0), "under its lintel");
        }
    }

    @Test
    void onlyTheBrokenViaductStandsInTheGapsFarUnderTheKillingVoid() {
        int viaduct = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            String at = entry.getValue().material + " at " + x + " " + y + " " + z;
            assertTrue(Math.abs(x) <= RailRushMap.BASE_BACK && Math.abs(z) <= RailRushMap.BASE_HALF_Z, "in the map: " + at);
            assertTrue(y < RailRushMap.BUILD_LIMIT, "under the build limit: " + at);
            boolean gap = Math.abs(x) > RailRushMap.MID_HALF_X && Math.abs(x) < RailRushMap.BASE_FRONT;
            if (gap || y < RailRushMap.VOID_Y) {
                assertTrue(gap && y <= RailRushMap.PIER_TOP, "nothing to stand on in the gaps: " + at);
                viaduct++;
            } else {
                assertTrue(y > FLOOR - 8, "the islands: " + at);
            }
        }
        assertTrue(RailRushMap.PIER_TOP < RailRushMap.VOID_Y, "a fall kills before the piers");
        assertTrue(viaduct > 0, "the old viaduct under the lines");
        for (int side : new int[] {-1, 1}) {
            for (int line : new int[] {-1, 1}) {
                assertNotNull(PLAN.at(side * RailRushMap.PIER_X, RailRushMap.PIER_TOP, RailRushMap.lane(line)),
                        "a pier under each line in each gap");
            }
        }
    }

    @Test
    void theMapIsTheSameForBothTeams() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            String at = piece.material + ":" + piece.data + " at " + x + " " + y + " " + z;
            CtfMaps.Piece other = PLAN.at(-x, y, -z);
            assertNotNull(other, "the same on the other side: " + at);
            assertEquals(kind(piece), kind(other), at);
            if (piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY) {
                TeamColor owner = x < 0 ? TeamColor.RED : TeamColor.BLUE;
                assertEquals((int) owner.woolData(), piece.data, "the colour of the base: " + at);
            }
        }
    }

    /** A block as it matters to the players: worn bricks as bricks, the colour of a base as the colour of a base. */
    private static String kind(CtfMaps.Piece piece) {
        switch (piece.material) {
            case SMOOTH_BRICK:
                return "SMOOTH_BRICK";
            case MOSSY_COBBLESTONE:
                return "COBBLESTONE:0";
            case WOOL:
            case STAINED_CLAY:
                return piece.material + " of a base";
            default:
                return piece.material + ":" + piece.data;
        }
    }

    @Test
    void theBlocksToGoCountDownToTheDepot() {
        assertEquals(60, RailRushMap.toGo(-1, -RailRushMap.START_X), "red at the start");
        assertEquals(60, RailRushMap.toGo(1, RailRushMap.START_X), "blue at the start");
        assertEquals(61, RailRushMap.toGo(-1, -RailRushMap.BUFFER_X), "further back: more to go");
        assertEquals(27, RailRushMap.toGo(-1, 0), "in the middle");
        assertEquals(27, RailRushMap.toGo(1, 0));
        assertEquals(1, RailRushMap.toGo(-1, 26));
        assertEquals(0, RailRushMap.toGo(-1, 27), "in the depot");
        assertEquals(0, RailRushMap.toGo(1, -27));
        assertEquals(0, RailRushMap.toGo(-1, 35), "never less than nothing");
    }

    @Test
    void nothingFallsFlowsOrPops() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            String at = piece.material + " at " + x + " " + y + " " + z;
            switch (piece.material) {
                case RAILS:
                    assertTrue(PLAN.solid(x, y - 1, z), "a rail on a block: " + at);
                    break;
                case SAND:
                case GRAVEL:
                case WATER:
                case STATIONARY_WATER:
                case LAVA:
                case STATIONARY_LAVA:
                case TORCH:
                    throw new AssertionError(at + ": nothing that falls, flows or pops");
                default:
                    break;
            }
        }
    }
}
