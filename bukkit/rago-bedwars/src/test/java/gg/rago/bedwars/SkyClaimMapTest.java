package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * RagoClaim, the map of Sky Claim (Abel's list of new modes, item 2; 15/12: « créé de nouvelle map
 * optimizé pour le game sens, le block placement ... faut aussi qu'elle soit belle »), without a server.
 */
class SkyClaimMapTest {

    private static final CtfMaps.Plan PLAN = SkyClaimMap.plan();
    private static final int FLOOR = SkyClaimMap.FLOOR;
    private static final int Y = SkyClaimMap.Y;

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(SkyClaimMap.WORLD);
        SkyClaimMap.layout(map);
        return map;
    }

    @Test
    void theMapIsPlayableByTwoTeamsAndOnlyByItsModes() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "2v2 and 4v4: two teams");
        assertEquals(2, map.completeTeams().size());
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no forge");
        assertTrue(MapStore.ownModesOnly(SkyClaimMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragoclaim"), "whatever the case of its name");
        assertEquals(SkyClaimMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(SkyClaimMap.VOID_Y, map.voidY());
        BedwarsMap back = BedwarsMap.fromYaml(SkyClaimMap.WORLD, map.toYaml());
        assertEquals(2, back.completeTeams().size(), "kept in bedwars.yml");
    }

    @Test
    void eachTeamSpawnsOnItsPadBeforeItsGateFacingTheMiddle() {
        BedwarsMap map = map();
        assertEquals(-1, SkyClaimMap.side(TeamColor.RED), "red in the west");
        assertEquals(1, SkyClaimMap.side(TeamColor.BLUE), "blue in the east");
        for (TeamColor color : SkyClaimMap.TEAMS) {
            int side = SkyClaimMap.side(color);
            MapPoint spawn = map.team(color).spawn;
            assertEquals(side * SkyClaimMap.SPAWN_A, spawn.blockX(), color.name());
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertNotNull(under, color + ": ground under the spawn");
            assertEquals(Material.QUARTZ_BLOCK, under.material, color + ": chiseled quartz in the middle of its pad");
            for (int dz = -1; dz <= 1; dz++) {
                CtfMaps.Piece pad = PLAN.at(spawn.blockX() - side, FLOOR, dz);
                assertEquals(Material.STAINED_CLAY, pad.material, color + ": a pad of its clay");
                assertEquals((int) color.woolData(), pad.data, color.name());
            }
            for (int up = 0; up <= 2; up++) {
                assertNull(PLAN.at(spawn.blockX(), Y + up, spawn.blockZ()), color + ": room to stand at " + up);
                assertTrue(SkyClaimMap.onSpawn(spawn.blockX(), Y + up, spawn.blockZ()), color + ": nothing goes on it");
            }
            double yaw = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(yaw) * -side > 0.99, color + ": facing the middle");
            assertNull(map.team(color).upgrades, color + ": no upgrade");
            assertNull(PLAN.at(map.team(color).bed.blockX(), Y, map.team(color).bed.blockZ()), color + ": no bed");
            CtfMaps.Piece banner = PLAN.at(side * SkyClaimMap.GATE_A, FLOOR + 5, 0);
            assertEquals(Material.WOOL, banner.material, color + ": its wool hung in its gate");
            assertEquals((int) color.woolData(), banner.data, color.name());
            assertFalse(SkyClaimMap.inField(spawn.blockX(), spawn.blockZ()), color + ": the bases are out of the Field");
        }
        assertFalse(SkyClaimMap.onSpawn(SkyClaimMap.SPAWN_A + 2, Y, 0), "next to the pad, a block may go");
        assertFalse(SkyClaimMap.onSpawn(SkyClaimMap.SPAWN_A, Y + 3, 0), "and over the heads");
    }

    @Test
    void theMapIsTheSameForBothTeamsInAMirrorTheirColoursSwapped() {
        int red = TeamColor.RED.woolData();
        int blue = TeamColor.BLUE.woolData();
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            String at = entry.getValue().material + " at " + x + " " + y + " " + z;
            CtfMaps.Piece piece = entry.getValue();
            CtfMaps.Piece other = PLAN.at(-x, y, z);
            assertNotNull(other, "the same on the other side: " + at);
            assertEquals(piece.material, other.material, at);
            boolean coloured = piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY
                    || piece.material == Material.STAINED_GLASS_PANE;
            if (coloured && x != 0) {
                assertTrue(piece.data == red || piece.data == blue, "a team's colour: " + at);
                assertEquals(piece.data == red ? blue : red, other.data, "the other team's colour on the other side: " + at);
                assertEquals(x < 0 ? red : blue, piece.data, "the colour of the side: " + at);
            } else {
                assertEquals(piece.data, other.data, at);
            }
        }
    }

    /** True if the column (x, z) is that of an anchor of the Field. */
    private static boolean anchor(int x, int z) {
        int ax = Math.abs(x);
        boolean cairn = Math.abs(ax - SkyClaimMap.CAIRN_A) <= 1 && Math.abs(z) <= 1;
        boolean lanes = Math.abs(ax - SkyClaimMap.LANE_A) <= 1 && Math.abs(Math.abs(z) - SkyClaimMap.LANE_Z) <= 1;
        boolean obelisk = ax == SkyClaimMap.OBELISK && Math.abs(z) == SkyClaimMap.OBELISK;
        boolean spire = ax <= 1 && Math.abs(z + SkyClaimMap.SPIRE_Z) <= 1;
        return cairn || lanes || obelisk || spire || SkyClaimMap.inHollow(x, z);
    }

    @Test
    void theFieldIsVoidButItsAnchorsAndTheZonesAreVoidButTheirs() {
        int inField = 0;
        for (Long key : PLAN.blocks.keySet()) {
            int x = Instance.xOf(key);
            int z = Instance.zOf(key);
            if (!SkyClaimMap.inField(x, z)) {
                continue;
            }
            inField++;
            String at = PLAN.at(x, Instance.yOf(key), z).material + " at " + x + " " + Instance.yOf(key) + " " + z;
            assertTrue(anchor(x, z), "in the Field, only the anchors: " + at);
            assertTrue(SkyClaimMap.zoneOf(x, z) != SkyClaimMap.CROWN, "the Crown is void: " + at);
            if (SkyClaimMap.zoneOf(x, z) == SkyClaimMap.EYRIE) {
                assertTrue(Math.abs(x) <= 1 && Math.abs(z + SkyClaimMap.SPIRE_Z) <= 1, "the Eyrie: its spire alone: " + at);
            }
            if (SkyClaimMap.zoneOf(x, z) == SkyClaimMap.HOLLOW) {
                assertTrue(SkyClaimMap.inHollow(x, z), "the Hollow: its islet alone: " + at);
            }
        }
        assertTrue(inField > 0, "anchors there are");
        // everything of the map in its bounds
        for (Long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            assertTrue(y > SkyClaimMap.VOID_Y && y <= SkyClaimMap.BUILD_LIMIT, "between the void and the limit: " + y);
            assertFalse(SkyClaimMap.outOfArena(Instance.xOf(key), Instance.zOf(key)), "in the arena");
        }
    }

    @Test
    void theAnchorsStandWhereEachLaneNeedsThem() {
        for (int side : new int[] {-1, 1}) {
            // the middle lane: the deck, 16 blocks of void, the Cairn at floor level
            assertVoid(side, SkyClaimMap.CAIRN_A + 2, SkyClaimMap.BASE_FRONT - 1, FLOOR, 0, 16);
            assertTrue(PLAN.solid(side * (SkyClaimMap.CAIRN_A + 1), FLOOR, 0), "the Cairn");
            assertTrue(PLAN.solid(side * SkyClaimMap.BASE_FRONT, FLOOR, 0), "the front of the deck");
            // the high lane: the Balcony, 17 blocks, the Perch as high, 16 blocks, the Eyrie as high
            int north = -SkyClaimMap.LANE_Z;
            assertVoid(side, SkyClaimMap.LANE_A + 2, SkyClaimMap.WING_FRONT - 1, SkyClaimMap.HIGH, north, 17);
            assertTrue(PLAN.solid(side * SkyClaimMap.WING_FRONT, SkyClaimMap.HIGH, north), "the front of the Balcony");
            assertTrue(PLAN.solid(side * (SkyClaimMap.LANE_A + 1), SkyClaimMap.HIGH, north), "the Perch");
            assertVoid(side, 2, SkyClaimMap.LANE_A - 2, SkyClaimMap.HIGH, north, 16);
            assertTrue(PLAN.solid(side, SkyClaimMap.HIGH, north), "the Eyrie");
            // the low lane: the Dock, 17 blocks, the Buoy as low, 15 blocks, the Hollow as low
            int south = SkyClaimMap.LANE_Z;
            assertVoid(side, SkyClaimMap.LANE_A + 2, SkyClaimMap.WING_FRONT - 1, SkyClaimMap.LOW, south, 17);
            assertTrue(PLAN.solid(side * SkyClaimMap.WING_FRONT, SkyClaimMap.LOW, south), "the front of the Dock");
            assertTrue(PLAN.solid(side * (SkyClaimMap.LANE_A + 1), SkyClaimMap.LOW, south), "the Buoy");
            assertVoid(side, 3, SkyClaimMap.LANE_A - 2, SkyClaimMap.LOW, south, 15);
            assertTrue(PLAN.solid(side * 2, SkyClaimMap.LOW, south), "the Hollow");
        }
        // three heights, the high lane over the build limit's reach of the low one
        assertEquals(10, SkyClaimMap.HIGH - SkyClaimMap.LOW, "ten blocks between the lanes");
        assertTrue(SkyClaimMap.BUILD_LIMIT - SkyClaimMap.HIGH >= 6, "room to build and fight over the high lane");
        assertTrue(SkyClaimMap.LOW - SkyClaimMap.FLOOR_LIMIT >= 3, "room to clutch under the low lane");
    }

    /** The columns from a1 to a2 (in a team's frame) at this height and z are void, length of them. */
    private static void assertVoid(int side, int a1, int a2, int y, int z, int length) {
        assertEquals(length, a2 - a1 + 1, "the gap");
        for (int a = a1; a <= a2; a++) {
            for (int dy = -1; dy <= 2; dy++) {
                assertNull(PLAN.at(side * a, y + dy, z), "void at " + side * a + " " + (y + dy) + " " + z);
            }
        }
    }

    @Test
    void noLedgeUnderTheLowestPlaceABlockCanGo() {
        for (Long key : PLAN.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            if (!PLAN.solid(x, y + 1, z)) {
                assertTrue(y >= SkyClaimMap.FLOOR_LIMIT, "a top open to the sky at " + x + " " + y + " " + z
                        + ": whoever falls there must be able to build back");
            }
        }
    }

    @Test
    void nothingFallsFlowsOrPops() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            CtfMaps.Piece piece = entry.getValue();
            switch (piece.material) {
                case SAND:
                case GRAVEL:
                case WATER:
                case STATIONARY_WATER:
                case LAVA:
                case STATIONARY_LAVA:
                case TORCH:
                case LADDER:
                case BED_BLOCK:
                case TNT:
                    throw new AssertionError(piece.material + " at " + Instance.xOf(entry.getKey()) + " "
                            + Instance.yOf(entry.getKey()) + " " + Instance.zOf(entry.getKey()) + ": nothing that falls, flows or pops");
                default:
                    break;
            }
        }
    }

    // --- Walking the map --------------------------------------------------------------------------

    private static boolean standable(int x, int y, int z) {
        return PLAN.solid(x, y - 1, z) && !PLAN.solid(x, y, z) && !PLAN.solid(x, y + 1, z);
    }

    private static boolean free(int x, int y, int z) {
        return !PLAN.solid(x, y, z);
    }

    /** Every place a player reaches on foot from there on the map's blocks alone: a step up of a block, down as far as they like. */
    private static Set<Long> walk(int x0, int y0, int z0) {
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
                if (SkyClaimMap.outOfArena(nx, nz)) {
                    continue;
                }
                if (standable(nx, y + 1, nz) && free(x, y + 2, z)) {
                    visit(seen, queue, nx, y + 1, nz);
                } else if (free(nx, y, nz) && free(nx, y + 1, nz)) {
                    for (int down = y; down > SkyClaimMap.VOID_Y; down--) {
                        if (!free(nx, down - 1, nz)) {
                            if (standable(nx, down, nz)) {
                                visit(seen, queue, nx, down, nz);
                            }
                            break;
                        }
                    }
                }
            }
        }
        return seen;
    }

    private static void visit(Set<Long> seen, ArrayDeque<int[]> queue, int x, int y, int z) {
        if (seen.add(Instance.key(x, y, z))) {
            queue.add(new int[] {x, y, z});
        }
    }

    @Test
    void fromEachSpawnTheStairsLeadToTheBalconyAndTheDockAndOnlyBridgesLeadFurther() {
        for (TeamColor color : SkyClaimMap.TEAMS) {
            int side = SkyClaimMap.side(color);
            Set<Long> reached = walk(side * SkyClaimMap.SPAWN_A, Y, 0);
            assertTrue(reached.contains(Instance.key(side * SkyClaimMap.WING_FRONT, SkyClaimMap.HIGH + 1, -SkyClaimMap.LANE_Z)),
                    color + ": up the stairs, at the front of the Balcony");
            assertTrue(reached.contains(Instance.key(side * SkyClaimMap.WING_FRONT, SkyClaimMap.LOW + 1, SkyClaimMap.LANE_Z)),
                    color + ": down the stairs, at the front of the Dock");
            assertTrue(reached.contains(Instance.key(side * SkyClaimMap.BASE_FRONT, Y, 0)), color + ": the front of the deck");
            for (long key : reached) {
                assertFalse(SkyClaimMap.inField(Instance.xOf(key), Instance.zOf(key)),
                        color + ": the Field is crossed on bridges only, not at " + Instance.xOf(key) + " " + Instance.zOf(key));
            }
        }
    }

    // --- The rules of the map ---------------------------------------------------------------------

    @Test
    void theZonesAndWhatASquareOfEachIsWorth() {
        assertEquals(SkyClaimMap.CROWN, SkyClaimMap.zoneOf(0, 0));
        assertEquals(SkyClaimMap.CROWN, SkyClaimMap.zoneOf(-4, 4));
        assertEquals(SkyClaimMap.NONE, SkyClaimMap.zoneOf(5, 0), "the obelisks frame the Crown");
        assertEquals(SkyClaimMap.EYRIE, SkyClaimMap.zoneOf(0, -10), "north");
        assertEquals(SkyClaimMap.EYRIE, SkyClaimMap.zoneOf(6, -22));
        assertEquals(SkyClaimMap.HOLLOW, SkyClaimMap.zoneOf(0, 16), "south");
        assertEquals(SkyClaimMap.HOLLOW, SkyClaimMap.zoneOf(-6, 10));
        assertEquals(SkyClaimMap.NONE, SkyClaimMap.zoneOf(7, 16));
        assertEquals(SkyClaimMap.NONE, SkyClaimMap.zoneOf(0, 9));
        assertEquals(SkyClaimMap.NONE, SkyClaimMap.zoneOf(0, 23), "out of the Field");
        assertEquals(3, SkyClaimMap.weight(0, 0, 3, 2), "the Crown");
        assertEquals(2, SkyClaimMap.weight(0, -16, 3, 2), "the Eyrie");
        assertEquals(2, SkyClaimMap.weight(3, 20, 3, 2), "the Hollow");
        assertEquals(1, SkyClaimMap.weight(-25, 0, 3, 2), "the rest of the Field");
        assertEquals(1, SkyClaimMap.weight(SkyClaimMap.FIELD_X, SkyClaimMap.FIELD_Z, 3, 2), "its corner");
        assertEquals(0, SkyClaimMap.weight(SkyClaimMap.FIELD_X + 1, 0, 3, 2), "the bases are worth nothing");
        assertEquals(0, SkyClaimMap.weight(0, SkyClaimMap.FIELD_Z + 1, 3, 2), "nor the void out of the Field");
        assertEquals(4, SkyClaimMap.ZONE_NAMES.length);
        // symmetric: the same for both teams
        for (int x = -SkyClaimMap.FIELD_X; x <= SkyClaimMap.FIELD_X; x++) {
            for (int z = -SkyClaimMap.FIELD_Z; z <= SkyClaimMap.FIELD_Z; z++) {
                assertEquals(SkyClaimMap.weight(x, z, 3, 2), SkyClaimMap.weight(-x, z, 3, 2), x + " " + z);
            }
        }
    }

    @Test
    void aBlockCountsOverTheVoidOfTheFieldOnly() {
        assertTrue(SkyClaimMap.counts(0, FLOOR, 0), "in the Crown");
        assertTrue(SkyClaimMap.counts(0, SkyClaimMap.BUILD_LIMIT, 0), "however high");
        assertTrue(SkyClaimMap.counts(SkyClaimMap.CAIRN_A + 2, FLOOR, 0), "next to the Cairn");
        assertFalse(SkyClaimMap.counts(SkyClaimMap.CAIRN_A, FLOOR + 1, 0), "on the Cairn: ground, not void");
        assertFalse(SkyClaimMap.counts(-SkyClaimMap.CAIRN_A, FLOOR + 5, 1), "over it, however high");
        assertTrue(SkyClaimMap.counts(SkyClaimMap.CAIRN_A, FLOOR - 14, 0), "under all of it: over the void");
        assertFalse(SkyClaimMap.counts(SkyClaimMap.OBELISK, FLOOR + 4, -SkyClaimMap.OBELISK), "on an obelisk");
        assertFalse(SkyClaimMap.counts(0, SkyClaimMap.HIGH + 1, -SkyClaimMap.SPIRE_Z), "on the Eyrie's spire");
        assertFalse(SkyClaimMap.counts(2, SkyClaimMap.LOW + 1, SkyClaimMap.SPIRE_Z - 1), "on the Hollow's islet");
        assertTrue(SkyClaimMap.counts(3, SkyClaimMap.LOW + 1, SkyClaimMap.SPIRE_Z), "next to it");
        assertFalse(SkyClaimMap.counts(SkyClaimMap.BASE_FRONT, FLOOR + 1, 0), "on a deck");
        assertFalse(SkyClaimMap.counts(SkyClaimMap.FIELD_X + 1, FLOOR, 0), "out of the Field");
        assertTrue(SkyClaimMap.overVoid(SkyClaimMap.FIELD_X + 2, FLOOR, 30), "void, but out of the Field");
        assertFalse(SkyClaimMap.counts(SkyClaimMap.FIELD_X + 2, FLOOR, 30));
        // the map's own blocks never count
        for (Long key : PLAN.blocks.keySet()) {
            assertFalse(SkyClaimMap.counts(Instance.xOf(key), Instance.yOf(key), Instance.zOf(key)), "a block of the map");
        }
        SkyClaimMap.survey();
    }

    @Test
    void theArenaHasItsEdges() {
        assertFalse(SkyClaimMap.outOfArena(SkyClaimMap.ARENA_X, SkyClaimMap.ARENA_Z));
        assertTrue(SkyClaimMap.outOfArena(SkyClaimMap.ARENA_X + 1, 0));
        assertTrue(SkyClaimMap.outOfArena(0, -SkyClaimMap.ARENA_Z - 1));
        assertTrue(SkyClaimMap.ARENA_X > SkyClaimMap.BASE_BACK && SkyClaimMap.ARENA_Z > SkyClaimMap.WING_FAR,
                "the whole map in it");
    }
}
