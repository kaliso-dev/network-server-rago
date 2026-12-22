package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * The Rago Railway, the map of Rail Rush (Abel, 12/12: « a condition de créé une map unique »; 13/12:
 * checkpoints, structures, « assure toi que c'est jouable »), without a server.
 */
class RailRushMapTest {

    private final CtfMaps.Plan PLAN = plan();
    private static final int FLOOR = RailRushMap.FLOOR;
    private static final int Y = RailRushMap.Y;

    /** The map under test: Rago Railway here, its other maps in the tests that extend this one. */
    CtfMaps.Plan plan() {
        return RailRushMap.plan();
    }

    String world() {
        return RailRushMap.WORLD;
    }

    BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(world());
        RailRushMap.layout(map);
        return map;
    }

    /** The rails of the map as the cart sees them, and those a test lays. */
    private final class Track implements RailRushTrack.Rails {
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

    /** True if the column x is over the void between two islands. */
    private static boolean inGap(int x) {
        int ax = Math.abs(x);
        return ax > RailRushMap.JUNCTION_HALF && ax < RailRushMap.HALT_IN
                || ax > RailRushMap.HALT_OUT && ax < RailRushMap.BASE_FRONT;
    }

    @Test
    void theMapIsPlayableByTwoTeamsAndOnlyByItsModes() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "2v2 and 4v4: two teams");
        assertEquals(2, map.completeTeams().size());
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no forge");
        assertTrue(MapStore.ownModesOnly(world()), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragorailway"), "whatever the case of its name");
        assertEquals(RailRushMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(RailRushMap.VOID_Y, map.voidY());
        BedwarsMap back = BedwarsMap.fromYaml(world(), map.toYaml());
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
            assertTrue(RailRushMap.onSpawn(spawn.blockX(), Y, spawn.blockZ()), color + ": nothing goes on it");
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
    void aTrackLaidOverTheFourGapsTakesEachCartThroughItsThreeCheckpointsToTheOtherDepot() {
        for (TeamColor color : RailRushMap.TEAMS) {
            int side = RailRushMap.side(color);
            int lane = RailRushMap.lane(side);
            int heading = -side;
            Track track = new Track();
            int laid = 0;
            int gapsLaid = 0;
            int first = -side * (RailRushMap.DEPOT_X - RailRushMap.DEPOT_HALF);
            for (int x = side * (RailRushMap.BASE_FRONT - 1); x != first + heading; x += heading) {
                CtfMaps.Piece there = PLAN.at(x, Y, lane);
                if (there != null) {
                    assertEquals(Material.RAILS, there.material, color + ": only rails of the map on the line at " + x);
                    assertFalse(inGap(x), color + ": rails of the map on the islands only, at " + x);
                    continue;
                }
                assertNull(PLAN.at(x, Y + 1, lane), color + ": room for the cart at " + x);
                assertNull(PLAN.at(x, Y + 2, lane), color + ": and for a player on the track at " + x);
                if (inGap(x)) {
                    assertNull(PLAN.at(x, FLOOR, lane), color + ": the void, for the team's wool, at " + x);
                    gapsLaid++;
                } else {
                    assertTrue(PLAN.solid(x, FLOOR, lane), color + ": in the other base, on its floor, at " + x);
                }
                track.lay(x, Y, lane, 1);
                laid++;
            }
            assertEquals(4 * RailRushMap.GAP, gapsLaid, color + ": four gaps to lay");
            assertEquals(47, laid, color + ": and three rails in the other base, up to the gold");
            RailRushTrack.Spot at = new RailRushTrack.Spot(side * RailRushMap.START_X, Y, lane);
            RailRushTrack.Spot from = new RailRushTrack.Spot(side * RailRushMap.BUFFER_X, Y, lane);
            int toGo = RailRushMap.toGo(side, at.x);
            assertEquals(95, toGo, color + ": 95 blocks to go at the start");
            assertEquals(0, RailRushMap.checkpointsPassed(side, at.x), color + ": no checkpoint at the start");
            int steps = 0;
            int checkpoints = 0;
            while (!RailRushMap.inDepot(-side, at.x, at.z)) {
                RailRushTrack.Spot next = RailRushTrack.next(track, at, from, heading);
                assertNotNull(next, color + ": the track goes on after " + at);
                assertEquals(at.x + heading, next.x, color + ": straight on");
                from = at;
                at = next;
                steps++;
                assertEquals(--toGo, RailRushMap.toGo(side, at.x), color + ": a block less to go at " + at);
                assertFalse(RailRushMap.inDepot(side, at.x, at.z), color + ": never through its own depot");
                int passed = RailRushMap.checkpointsPassed(side, at.x);
                if (passed != checkpoints) {
                    assertEquals(checkpoints + 1, passed, color + ": one checkpoint at a time, at " + at);
                    assertEquals(side * RailRushMap.CHECKPOINTS[checkpoints], at.x, color + ": checkpoint " + passed);
                    assertNotNull(PLAN.at(at.x, Y, at.z), color + ": on the first rail of the map of the island at " + at);
                    assertTrue(inGap(from.x), color + ": coming from a laid gap, at " + at);
                    checkpoints = passed;
                }
                assertTrue(steps <= 200, color + ": it gets there");
            }
            assertEquals(3, checkpoints, color + ": the three checkpoints on the way");
            assertEquals(95, steps, color + ": a minute and a half at a block a second");
            assertEquals(0, RailRushMap.toGo(side, at.x), color + ": nothing more to go in the depot");
            assertEquals(-side * (RailRushMap.DEPOT_X - RailRushMap.DEPOT_HALF), at.x, color + ": its first block");
            assertEquals(Material.GOLD_BLOCK, PLAN.at(at.x, FLOOR, at.z).material, color + ": on the gold of the depot");
        }
    }

    @Test
    void theCheckpointsAreTheThreeIslandsOnTheWayEachWithAPadAndASignalForEachTeam() {
        assertEquals(1, RailRushMap.checkpointsPassed(-1, -RailRushMap.HALT_OUT), "red on its halt");
        assertEquals(0, RailRushMap.checkpointsPassed(-1, -RailRushMap.HALT_OUT - 1), "red just before");
        assertEquals(2, RailRushMap.checkpointsPassed(-1, -RailRushMap.JUNCTION_HALF), "red on the Junction");
        assertEquals(3, RailRushMap.checkpointsPassed(-1, RailRushMap.HALT_IN), "red on the other halt");
        assertEquals(3, RailRushMap.checkpointsPassed(1, -RailRushMap.HALT_IN), "blue, the other way");
        assertEquals(1, RailRushMap.checkpointsPassed(1, RailRushMap.HALT_X), "blue on its halt");
        assertEquals("West Halt", RailRushMap.checkpointName(-1, 0));
        assertEquals("Junction", RailRushMap.checkpointName(-1, 1));
        assertEquals("East Halt", RailRushMap.checkpointName(-1, 2));
        assertEquals("East Halt", RailRushMap.checkpointName(1, 0));
        assertEquals("West Halt", RailRushMap.checkpointName(1, 2));
        for (TeamColor color : RailRushMap.TEAMS) {
            int side = RailRushMap.side(color);
            for (int index = 0; index < RailRushMap.CHECKPOINTS.length; index++) {
                String what = color + " checkpoint " + index;
                int[] pad = RailRushMap.pad(side, index);
                CtfMaps.Piece under = PLAN.at(pad[0], FLOOR, pad[1]);
                assertEquals(Material.WOOL, under.material, what + ": a pad of its wool");
                assertEquals((int) color.woolData(), under.data, what);
                assertNull(PLAN.at(pad[0], Y, pad[1]), what + ": room to stand");
                assertNull(PLAN.at(pad[0], Y + 1, pad[1]), what + ": and for the head");
                assertNull(PLAN.at(pad[0], Y + 2, pad[1]), what + ": under the roof of its shelter");
                assertTrue(PLAN.solid(pad[0], Y + RailRushMap.ROOF, pad[1]), what + ": its shelter");
                assertTrue(pad[1] * side > RailRushMap.LANE, what + ": on the side of its line, past it");
                assertTrue(RailRushMap.onSpawn(pad[0], Y, pad[1]), what + ": nothing goes on it");
                assertTrue(RailRushMap.onSpawn(pad[0] + 1, Y + 1, pad[1] - 1), what + ": nor beside");
                int[] signal = RailRushMap.signal(side, index);
                CtfMaps.Piece lamp = PLAN.at(signal[0], signal[1], signal[2]);
                assertEquals(Material.WOOL, lamp.material, what + ": its signal");
                assertEquals(0, lamp.data, what + ": white until the cart is there");
                assertEquals(Material.DARK_OAK_FENCE, PLAN.at(signal[0], signal[1] - 1, signal[2]).material, what + ": on a post");
                assertEquals(side * RailRushMap.CHECKPOINTS[index], signal[0], what + ": where the cart gets on the island");
                assertEquals(RailRushMap.lane(side) + side * 2, signal[2], what + ": beside the line, on its outer side");
            }
        }
        assertFalse(RailRushMap.onSpawn(-RailRushMap.HALT_X, Y, RailRushMap.lane(-1)), "the lines are free");
        assertFalse(RailRushMap.onSpawn(-RailRushMap.HALT_X, Y + RailRushMap.ROOF + 1, RailRushMap.PAD_Z), "the roofs too");
    }

    @Test
    void railsGoOnTheTeamsOwnLineAtTheHeightOfTheTrackOnly() {
        assertNull(RailRushMap.refusedRail(-1, Y, -RailRushMap.LANE), "red on its line");
        assertNull(RailRushMap.refusedRail(1, Y, RailRushMap.LANE), "blue on its line");
        assertNotNull(RailRushMap.refusedRail(-1, Y, RailRushMap.LANE), "not on the line of the others");
        assertNotNull(RailRushMap.refusedRail(-1, Y, -RailRushMap.LANE + 1), "not beside a line: it would turn its end");
        assertNotNull(RailRushMap.refusedRail(-1, Y, -RailRushMap.LANE - 1));
        assertNotNull(RailRushMap.refusedRail(-1, Y + 1, -RailRushMap.LANE), "no slope");
        assertNotNull(RailRushMap.refusedRail(-1, Y - 1, -RailRushMap.LANE));
    }

    @Test
    void eachDepotIsASquareOfGoldInARingOfCoalOnTheOtherTeamsLineBesideARampart() {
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
            int rampart = lane - side * (ring + 2);
            for (int dx = -ring; dx <= ring; dx++) {
                assertTrue(PLAN.solid(middle + dx, Y + 1, rampart), color + ": the rampart beside the depot, two high");
                assertNull(PLAN.at(middle + dx, Y + 2, rampart), color + ": to stand on");
            }
        }
    }

    @Test
    void bothLinesCrossEveryIslandOnTheRailsOfTheMapUnderTheGantries() {
        int[][] islands = {{-RailRushMap.JUNCTION_HALF, RailRushMap.JUNCTION_HALF},
            {-RailRushMap.HALT_OUT, -RailRushMap.HALT_IN}, {RailRushMap.HALT_IN, RailRushMap.HALT_OUT}};
        for (int[] island : islands) {
            for (int side : new int[] {-1, 1}) {
                int lane = RailRushMap.lane(side);
                for (int x = island[0]; x <= island[1]; x++) {
                    String at = "line " + lane + " at " + x;
                    CtfMaps.Piece rail = PLAN.at(x, Y, lane);
                    assertEquals(Material.RAILS, rail.material, at + ": a rail of the map");
                    assertEquals(1, rail.data, at + ": along x");
                    CtfMaps.Piece bed = PLAN.at(x, FLOOR, lane);
                    assertEquals(Material.STONE, bed.material, at + ": a bed of andesite");
                    assertEquals(5, bed.data, at);
                    assertNull(PLAN.at(x, Y + 1, lane), at + ": room for the cart");
                    assertNull(PLAN.at(x, Y + 2, lane), at + ": and a player");
                }
            }
        }
        for (int x : new int[] {-RailRushMap.HALT_X, 0, RailRushMap.HALT_X}) {
            for (int side : new int[] {-1, 1}) {
                assertTrue(PLAN.solid(x, Y + RailRushMap.ROOF, RailRushMap.lane(side)), "a gantry over the line at " + x);
            }
        }
        assertFalse(RailRushMap.inJunction(RailRushMap.JUNCTION_HALF + 1, 0), "the void after it");
        assertFalse(RailRushMap.inJunction(RailRushMap.JUNCTION_HALF, RailRushMap.HALF_Z), "its corners cut");
        assertTrue(RailRushMap.inJunction(0, RailRushMap.HALF_Z));
        for (int x : new int[] {-RailRushMap.BOX_HALF, RailRushMap.BOX_HALF}) {
            assertNull(PLAN.at(x, Y, 0), "a doorway into the signal box on each side facing a base");
            assertNull(PLAN.at(x, Y + 1, 0));
            assertNotNull(PLAN.at(x, Y + 2, 0), "under its lintel");
        }
    }

    @Test
    void inTheGapsOnlyThePermanentWaysAwayFromTheLinesAndThePiersUnderThem() {
        int piers = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            String at = entry.getValue().material + " at " + x + " " + y + " " + z;
            assertTrue(Math.abs(x) <= RailRushMap.BASE_BACK && Math.abs(z) <= RailRushMap.HALF_Z, "in the map: " + at);
            assertTrue(y < RailRushMap.BUILD_LIMIT, "under the build limit: " + at);
            assertTrue(y > RailRushMap.VOID_Y, "nothing to stand on where the void kills: " + at);
            int fromLine = Math.min(Math.abs(z - RailRushMap.LANE), Math.abs(z + RailRushMap.LANE));
            if (inGap(x)) {
                if (y == FLOOR) {
                    assertTrue(fromLine >= 4, "a way, away from the lines: " + at);
                } else {
                    assertTrue(y <= RailRushMap.PIER_TOP && fromLine <= 1, "a pier under a line: " + at);
                    piers++;
                }
            } else {
                assertTrue(y > FLOOR - 8, "the islands: " + at);
            }
        }
        assertTrue(piers > 0, "the old viaduct under the lines");
        for (int x = -RailRushMap.BASE_BACK; x <= RailRushMap.BASE_BACK; x++) {
            if (!inGap(x)) {
                continue;
            }
            for (int side : new int[] {-1, 1}) {
                for (int y = RailRushMap.PIER_TOP + 1; y <= Y + 2; y++) {
                    assertNull(PLAN.at(x, y, RailRushMap.lane(side)), "the lines over the gaps are the players' at " + x + " " + y);
                }
            }
        }
        int[] middles = {(RailRushMap.JUNCTION_HALF + RailRushMap.HALT_IN) / 2, (RailRushMap.HALT_OUT + RailRushMap.BASE_FRONT) / 2};
        for (int middle : middles) {
            for (int side : new int[] {-1, 1}) {
                for (int line : new int[] {-1, 1}) {
                    int x = side * middle;
                    int z = RailRushMap.lane(line);
                    assertTrue(PLAN.solid(x, RailRushMap.PIER_TOP, z), "a pier under each line in each gap at " + x + " " + z);
                    assertEquals(FLOOR - 3, RailRushMap.PIER_TOP, "three blocks under the wool of a track: room to stand under it");
                }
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
            if ((piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY) && piece.data != 0) {
                int red = TeamColor.RED.woolData();
                int blue = TeamColor.BLUE.woolData();
                assertTrue(piece.data == red || piece.data == blue, "a team's colour: " + at);
                assertEquals(piece.data == red ? blue : red, other.data, "the other team's colour on the other side: " + at);
                if (Math.abs(x) >= RailRushMap.BASE_FRONT) {
                    TeamColor owner = x < 0 ? TeamColor.RED : TeamColor.BLUE;
                    assertEquals((int) owner.woolData(), piece.data, "the colour of the base: " + at);
                }
            }
        }
    }

    /** A block as it matters to the players: worn bricks as bricks, a team's colour as a team's colour. */
    private static String kind(CtfMaps.Piece piece) {
        switch (piece.material) {
            case SMOOTH_BRICK:
                return "SMOOTH_BRICK";
            case SANDSTONE:
            case RED_SANDSTONE:
                return piece.material.name();
            case MOSSY_COBBLESTONE:
                return "COBBLESTONE:0";
            case WOOL:
            case STAINED_CLAY:
                return piece.material + (piece.data == 0 ? ":0" : " of a team");
            default:
                return piece.material + ":" + piece.data;
        }
    }

    @Test
    void theBlocksToGoCountDownToTheDepot() {
        assertEquals(95, RailRushMap.toGo(-1, -RailRushMap.START_X), "red at the start");
        assertEquals(95, RailRushMap.toGo(1, RailRushMap.START_X), "blue at the start");
        assertEquals(96, RailRushMap.toGo(-1, -RailRushMap.BUFFER_X), "further back: more to go");
        assertEquals(43, RailRushMap.toGo(-1, 0), "in the middle");
        assertEquals(43, RailRushMap.toGo(1, 0));
        assertEquals(1, RailRushMap.toGo(-1, 42));
        assertEquals(0, RailRushMap.toGo(-1, 43), "in the depot");
        assertEquals(0, RailRushMap.toGo(1, -43));
        assertEquals(0, RailRushMap.toGo(-1, 50), "never less than nothing");
    }

    // --- Walking the map: the ways nobody breaks ------------------------------------------------

    /** Where a player stands: a block under the feet (a slab as a block), room for the body (a rail lets through). */
    private boolean standable(int x, int y, int z) {
        return PLAN.solid(x, y - 1, z) && !PLAN.solid(x, y, z) && !PLAN.solid(x, y + 1, z);
    }

    private boolean free(int x, int y, int z) {
        return !PLAN.solid(x, y, z);
    }

    /** Which columns over the gaps a walk may use. */
    private interface Way {
        boolean allows(int x, int z);
    }

    /**
     * Every place a player reaches on foot from there on the map's own blocks alone: a step up of a
     * block (a jump), down as far as they like, a jump over one or two blocks of void.
     */
    private Set<Long> walk(int x0, int y0, int z0, Way way) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        assertTrue(standable(x0, y0, z0), "a player stands at " + x0 + " " + y0 + " " + z0);
        seen.add(Instance.key(x0, y0, z0));
        queue.add(new int[] {x0, y0, z0});
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            int x = at[0];
            int y = at[1];
            int z = at[2];
            for (int[] d : directions) {
                int nx = x + d[0];
                int nz = z + d[1];
                if (Math.abs(nx) > RailRushMap.BASE_BACK + 2 || Math.abs(nz) > RailRushMap.HALF_Z + 2) {
                    continue;
                }
                if (inGap(nx) && !way.allows(nx, nz)) {
                    continue;
                }
                if (standable(nx, y + 1, nz) && free(x, y + 2, z)) {
                    visit(seen, queue, nx, y + 1, nz);
                } else if (free(nx, y, nz) && free(nx, y + 1, nz)) {
                    for (int down = y; down > RailRushMap.VOID_Y; down--) {
                        if (!free(nx, down - 1, nz)) {
                            if (standable(nx, down, nz)) {
                                visit(seen, queue, nx, down, nz);
                            }
                            break;
                        }
                    }
                    // a jump over one or two blocks of void, landing as high or a block lower
                    for (int over = 1; over <= 2; over++) {
                        int cx = x + d[0] * over;
                        int cz = z + d[1] * over;
                        if (!free(cx, y - 1, cz) || !free(cx, y, cz) || !free(cx, y + 1, cz) || !free(cx, y + 2, cz)) {
                            break;
                        }
                        int lx = cx + d[0];
                        int lz = cz + d[1];
                        if (inGap(lx) && !way.allows(lx, lz)) {
                            break;
                        }
                        for (int land = y; land >= y - 1; land--) {
                            if (standable(lx, land, lz)) {
                                visit(seen, queue, lx, land, lz);
                                break;
                            }
                        }
                    }
                }
            }
        }
        return seen;
    }

    private void visit(Set<Long> seen, ArrayDeque<int[]> queue, int x, int y, int z) {
        if (seen.add(Instance.key(x, y, z))) {
            queue.add(new int[] {x, y, z});
        }
    }

    @Test
    void fromEachSpawnTheMapsOwnWaysLeadToTheOtherBaseEveryPadAndTheHighGround() {
        for (TeamColor color : RailRushMap.TEAMS) {
            int side = RailRushMap.side(color);
            Set<Long> reached = walk(side * RailRushMap.SPAWN_X, Y, 0, (x, z) -> true);
            assertTrue(reached.contains(Instance.key(-side * RailRushMap.SPAWN_X, Y, 0)), color + ": the other spawn");
            assertTrue(reached.contains(Instance.key(-side * RailRushMap.DEPOT_X, Y, RailRushMap.lane(side))),
                    color + ": the depot its cart goes to");
            for (int team : new int[] {-1, 1}) {
                for (int index = 0; index < RailRushMap.CHECKPOINTS.length; index++) {
                    int[] pad = RailRushMap.pad(team, index);
                    assertTrue(reached.contains(Instance.key(pad[0], Y, pad[1])), color + ": the pad " + index + " of " + team);
                }
            }
            for (int x : new int[] {-RailRushMap.HALT_X, RailRushMap.HALT_X}) {
                for (int line : new int[] {-1, 1}) {
                    assertTrue(reached.contains(Instance.key(x, Y + RailRushMap.ROOF + 1, RailRushMap.lane(line))),
                            color + ": up the steps, on the gantry of the halt over the line " + line + " at " + x);
                }
            }
            for (int line : new int[] {-1, 1}) {
                assertTrue(reached.contains(Instance.key(0, Y + RailRushMap.ROOF + 1, RailRushMap.lane(line))),
                        color + ": on the gantry of the Junction over the line " + line);
            }
            assertTrue(reached.contains(Instance.key(0, Y + RailRushMap.ROOF + 1, 0)), color + ": on the roof of the signal box");
            int depot = side * RailRushMap.DEPOT_X;
            int rampart = RailRushMap.lane(-side) - side * (RailRushMap.DEPOT_HALF + 3);
            assertTrue(reached.contains(Instance.key(depot, Y + 2, rampart)), color + ": up on its rampart");
        }
    }

    @Test
    void eachOfTheThreeWaysAloneCrossesEveryGap() {
        Way[] ways = {(x, z) -> z <= -(RailRushMap.HALF_Z - 3), (x, z) -> Math.abs(z) <= 1,
            (x, z) -> z >= RailRushMap.HALF_Z - 3};
        String[] names = {"the north flank (a catwalk, then a girder)", "the stepping stones", "the south flank"};
        for (int i = 0; i < ways.length; i++) {
            for (TeamColor color : RailRushMap.TEAMS) {
                int side = RailRushMap.side(color);
                Set<Long> reached = walk(side * RailRushMap.SPAWN_X, Y, 0, ways[i]);
                assertTrue(reached.contains(Instance.key(-side * RailRushMap.SPAWN_X, Y, 0)), color + " by " + names[i]);
            }
        }
        Set<Long> without = walk(-RailRushMap.SPAWN_X, Y, 0, (x, z) -> false);
        assertFalse(without.contains(Instance.key(RailRushMap.SPAWN_X, Y, 0)), "without them, the void: the walk is no cheat");
        assertFalse(without.contains(Instance.key(-RailRushMap.HALT_X, Y, 0)), "not even the first halt");
        // the girder has its gaps, the catwalk none
        int a = RailRushMap.HALT_OUT + 1 + RailRushMap.GAP / 3;
        assertNull(PLAN.at(-a, FLOOR, -RailRushMap.GIRDER_Z), "a gap in the girder of red's side");
        assertNotNull(PLAN.at(-a, FLOOR, -RailRushMap.CATWALK_Z), "the catwalk goes on");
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
                case LADDER:
                    throw new AssertionError(at + ": nothing that falls, flows or pops");
                default:
                    break;
            }
        }
    }
}
