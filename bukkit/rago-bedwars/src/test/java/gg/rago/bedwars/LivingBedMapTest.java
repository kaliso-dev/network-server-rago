package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The Rago Haven, the map of Living Bed, without a server. */
class LivingBedMapTest {

    private static final CtfMaps.Plan PLAN = LivingBedMap.plan();
    private static final int FLOOR = LivingBedMap.FLOOR;
    private static final int Y = LivingBedMap.Y;
    private static final int[] SIDES = {-1, 1};
    /** The data of a ladder turned half a turn: north and south swapped, west and east. */
    private static final int[] TURNED = {0, 1, 3, 2, 5, 4};
    /** The data of stairs turned half a turn (upside down or not). */
    private static final int[] STAIRS_TURNED = {1, 0, 3, 2, 5, 4, 7, 6};
    /** The block a ladder of each data hangs on, from it (x, z). */
    private static final int[][] LADDER_BACK = {null, null, {0, 1}, {0, -1}, {1, 0}, {-1, 0}};
    /** What a player walks through: nothing, a carpet, a flower, tall grass, a ladder. */
    private static final List<Material> THROUGH = Arrays.asList(Material.CARPET, Material.RED_ROSE, Material.YELLOW_FLOWER,
            Material.LONG_GRASS, Material.LADDER);

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(LivingBedMap.WORLD);
        LivingBedMap.layout(map);
        return map;
    }

    @Test
    void theMapIsPlayableByTwoTeamsAndOnlyByItsModes() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "3v3 and 4v4: two teams");
        assertEquals(2, map.completeTeams().size());
        assertEquals(2, map.emeralds().size(), "two in the Heart, as on the known maps of 3v3 and 4v4");
        assertEquals(2, map.diamonds().size(), "one in the Grove of each team");
        assertTrue(MapStore.ownModesOnly(LivingBedMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragohaven"), "whatever the case of its name");
        assertEquals(LivingBedMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(LivingBedMap.VOID_Y, map.voidY());
        BedwarsMap back = BedwarsMap.fromYaml(LivingBedMap.WORLD, map.toYaml());
        assertEquals(2, back.completeTeams().size(), "kept in bedwars.yml");
        assertEquals(2, back.emeralds().size());
        assertEquals(2, back.diamonds().size());
    }

    @Test
    void eachTeamSpawnsOnItsWoolFacingTheMiddleBetweenItsShopAndItsUpgrades() {
        BedwarsMap map = map();
        assertEquals(-1, LivingBedMap.side(TeamColor.RED), "red in the west");
        assertEquals(1, LivingBedMap.side(TeamColor.BLUE), "blue in the east");
        for (TeamColor color : LivingBedMap.TEAMS) {
            int side = LivingBedMap.side(color);
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertNotNull(under, color + ": ground under the spawn");
            assertEquals(Material.WOOL, under.material, color + ": on its wool");
            assertEquals((int) color.woolData(), under.data, color.name());
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY(), spawn.blockZ()), color + ": room to stand");
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY() + 1, spawn.blockZ()), color + ": room for the head");
            double yaw = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(yaw) * -side > 0.99, color + ": facing the middle");
            // the forge behind the spawn on a gold block, room over it
            MapPoint forge = team.generator;
            assertEquals(Material.GOLD_BLOCK, PLAN.at(forge.blockX(), FLOOR, forge.blockZ()).material, color + ": the forge");
            assertTrue(side * forge.blockX() > side * spawn.blockX(), color + ": behind the spawn");
            for (int y = Y; y <= Y + 2; y++) {
                assertNull(PLAN.at(forge.blockX(), y, forge.blockZ()), color + ": nothing over the forge at " + y);
            }
            // the shop on the left (as the team faces the middle), the upgrades on the right, each on its stall
            assertTrue(side * team.shop.blockZ() > 0, color + ": the shop on the left");
            assertTrue(side * team.upgrades.blockZ() < 0, color + ": the upgrades on the right");
            for (MapPoint npc : new MapPoint[] {team.shop, team.upgrades}) {
                CtfMaps.Piece stall = PLAN.at(npc.blockX(), FLOOR, npc.blockZ());
                assertNotNull(stall, color + ": a stall");
                assertEquals(Material.WOOD, stall.material, color.name());
                assertNull(PLAN.at(npc.blockX(), Y, npc.blockZ()), color + ": room for the NPC");
                assertNull(PLAN.at(npc.blockX(), Y + 1, npc.blockZ()), color.name());
            }
        }
    }

    /** True if a player's feet or head may be in this place. */
    private static boolean through(int x, int y, int z) {
        CtfMaps.Piece piece = PLAN.at(x, y, z);
        return piece == null || THROUGH.contains(piece.material);
    }

    /** True if a player may stand with their feet in this block. */
    private static boolean stands(int x, int y, int z) {
        CtfMaps.Piece under = PLAN.at(x, y - 1, z);
        return under != null && under.material.isSolid() && !THROUGH.contains(under.material) && through(x, y, z)
                && through(x, y + 1, z);
    }

    /** Every place a player walks to from this one on the Haven of a side, a block up or down at most each step, no building. */
    private static Set<Long> walk(int side, int x, int y, int z) {
        Set<Long> seen = new HashSet<>();
        Deque<int[]> next = new ArrayDeque<>();
        seen.add(Instance.key(x, y, z));
        next.add(new int[] {x, y, z});
        while (!next.isEmpty()) {
            int[] at = next.poll();
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = at[0] + step[0];
                    int ny = at[1] + dy;
                    int nz = at[2] + step[1];
                    if (side * nx < LivingBedMap.HAVEN_FRONT || side * nx > LivingBedMap.HAVEN_BACK
                            || Math.abs(nz) > LivingBedMap.HAVEN_HALF || !stands(nx, ny, nz)
                            || dy > 0 && !through(at[0], at[1] + 2, at[2])
                            || dy < 0 && !through(nx, at[1] + 1, nz)) {
                        continue;
                    }
                    if (seen.add(Instance.key(nx, ny, nz))) {
                        next.add(new int[] {nx, ny, nz});
                    }
                }
            }
        }
        return seen;
    }

    @Test
    void theThroneOfEachKeepIsTheBedPointAndIsReachedOnFootByBothDoors() {
        BedwarsMap map = map();
        for (TeamColor color : LivingBedMap.TEAMS) {
            int side = LivingBedMap.side(color);
            MapPoint bed = map.team(color).bed;
            assertEquals(side * LivingBedMap.THRONE_U, bed.blockX(), color + ": the bed point on the throne");
            assertEquals(Y, bed.blockY());
            assertEquals(0, bed.blockZ());
            CtfMaps.Piece throne = PLAN.at(bed.blockX(), Y, 0);
            assertEquals(Material.SPRUCE_WOOD_STAIRS, throne.material, color + ": no bed, a throne");
            assertEquals(LivingBedMap.stairsData(side, 0), throne.data, color + ": its back to the back wall");
            assertTrue(LivingBedMap.inKeep(LivingBedMap.THRONE_U, 0));
            Set<Long> walked = walk(side, team(map, color).blockX(), Y, team(map, color).blockZ());
            assertTrue(walked.contains(Instance.key(side * (LivingBedMap.THRONE_U - 1), Y, 0)),
                    color + ": from the spawn to the throne on foot");
            assertTrue(walked.contains(Instance.key(side * (LivingBedMap.KEEP_BACK + 1), Y, 0)),
                    color + ": and round the Keep to its back door");
            for (int u : new int[] {LivingBedMap.KEEP_FRONT, LivingBedMap.KEEP_BACK}) {
                for (int v = -1; v <= 1; v++) {
                    for (int y = Y; y <= Y + 2; y++) {
                        assertNull(PLAN.at(side * u, y, side * v), color + ": a door at " + u + " " + y + " " + v);
                    }
                }
            }
            // walls all round but for the doors and the windows of bars, the roof over all but the hatch
            for (int u = LivingBedMap.KEEP_FRONT; u <= LivingBedMap.KEEP_BACK; u++) {
                for (int v = -LivingBedMap.KEEP_HALF; v <= LivingBedMap.KEEP_HALF; v++) {
                    boolean wall = u == LivingBedMap.KEEP_FRONT || u == LivingBedMap.KEEP_BACK
                            || Math.abs(v) == LivingBedMap.KEEP_HALF;
                    CtfMaps.Piece roof = PLAN.at(side * u, LivingBedMap.KEEP_ROOF, side * v);
                    assertNotNull(roof, color + ": the roof at " + u + " " + v);
                    if (u == LivingBedMap.HATCH_U && v == LivingBedMap.HATCH_V) {
                        assertEquals(Material.LADDER, roof.material, color + ": the hatch");
                        continue;
                    }
                    assertTrue(roof.material.isSolid(), color + ": the roof at " + u + " " + v);
                    if (!wall || Math.abs(v) <= 1 && (u == LivingBedMap.KEEP_FRONT || u == LivingBedMap.KEEP_BACK)) {
                        continue;
                    }
                    for (int y = Y; y < LivingBedMap.KEEP_ROOF; y++) {
                        assertTrue(PLAN.solid(side * u, y, side * v), color + ": the wall at " + u + " " + y + " " + v);
                    }
                }
            }
        }
    }

    private static MapPoint team(BedwarsMap map, TeamColor color) {
        return map.team(color).spawn;
    }

    /** The ladder from the floor of its place up to this top, out at its top. */
    private static void climbs(int x, int z, int from, int top, String what) {
        assertTrue(PLAN.solid(x, from - 1, z), what + ": a floor under the ladder");
        for (int y = from; y <= top; y++) {
            CtfMaps.Piece piece = PLAN.at(x, y, z);
            assertNotNull(piece, what + ": the ladder at " + y);
            assertEquals(Material.LADDER, piece.material, what + ": the ladder at " + y);
        }
        assertNull(PLAN.at(x, top + 1, z), what + ": out at its top");
        assertNull(PLAN.at(x, top + 2, z), what + ": room for the head");
    }

    @Test
    void theTowersTheKeepRoofAndTheWatchpostsAreClimbedByLadders() {
        for (int side : SIDES) {
            for (int sign : SIDES) {
                int x = side * (LivingBedMap.TOWER_U + 1);
                int z = side * sign * (LivingBedMap.TOWER_V - 1);
                climbs(x, z, Y, LivingBedMap.TOWER_TOP, "a tower at " + x + " " + z);
                int topZ = side * sign * LivingBedMap.TOWER_V;
                assertTrue(PLAN.solid(x, LivingBedMap.TOWER_TOP, topZ), "the top of the tower");
                assertNull(PLAN.at(x, LivingBedMap.TOWER_TOP + 1, topZ), "room on the tower");
                assertNull(PLAN.at(x, LivingBedMap.TOWER_TOP + 2, topZ), "room for the head on the tower");
            }
            climbs(side * LivingBedMap.HATCH_U, side * LivingBedMap.HATCH_V, Y, LivingBedMap.KEEP_ROOF, "the hatch of the Keep");
            int tu = LivingBedMap.WATCH_U + 1;
            int tv = LivingBedMap.WATCH_V + 1;
            climbs(side * tu, side * tv, Y, LivingBedMap.WATCH_TOP, "the Watchpost");
            // its door towards the Haven
            assertNull(PLAN.at(side * (tu + 1), Y, side * tv), "the door of the Watchpost");
            assertNull(PLAN.at(side * (tu + 1), Y + 1, side * tv), "the door of the Watchpost");
            assertTrue(LivingBedMap.WATCH_TOP + 2 <= LivingBedMap.BUILD_LIMIT, "room on the top of the Watchpost");
        }
    }

    @Test
    void theHeartIsHigherWithAnEmeraldGeneratorOnEachSideOfItsMonument() {
        BedwarsMap map = map();
        assertEquals(FLOOR + 2, LivingBedMap.HEART_FLOOR, "two blocks over the Havens: the high ground of the middle");
        for (MapPoint emerald : map.emeralds()) {
            int x = emerald.blockX();
            int z = emerald.blockZ();
            assertEquals(0, x);
            assertEquals(LivingBedMap.EMERALD_Z, Math.abs(z));
            assertEquals(LivingBedMap.HEART_Y, emerald.blockY());
            assertEquals(Material.EMERALD_BLOCK, PLAN.at(x, LivingBedMap.HEART_FLOOR, z).material, "an emerald block under it");
            for (int y = LivingBedMap.HEART_Y; y <= LivingBedMap.HEART_Y + 2; y++) {
                assertNull(PLAN.at(x, y, z), "nothing over the generator at " + y);
            }
        }
        assertEquals(Material.SEA_LANTERN, PLAN.at(0, LivingBedMap.HEART_Y + 4, 0).material, "the top of the monument");
        assertTrue(LivingBedMap.inHeart(LivingBedMap.HEART_RADIUS, 0));
        assertTrue(!LivingBedMap.inHeart(LivingBedMap.HEART_RADIUS + 1, 0));
    }

    private static double distance(MapPoint a, MapPoint b) {
        return Math.hypot(a.blockX() - b.blockX(), a.blockZ() - b.blockZ());
    }

    @Test
    void eachTeamHasItsGroveOfDiamondsOnItsRight() {
        BedwarsMap map = map();
        for (TeamColor color : LivingBedMap.TEAMS) {
            int side = LivingBedMap.side(color);
            MapPoint generator = null;
            for (MapPoint point : map.diamonds()) {
                if (point.blockX() * side > 0) {
                    assertNull(generator, color + ": a Grove a team");
                    generator = point;
                }
            }
            assertNotNull(generator, color + ": its Grove");
            assertTrue(side * generator.blockZ() < 0, color + ": on its right, as it faces the middle");
            TeamColor enemy = color == TeamColor.RED ? TeamColor.BLUE : TeamColor.RED;
            assertTrue(distance(generator, map.team(color).spawn) * 2.5 < distance(generator, map.team(enemy).spawn),
                    color + ": far nearer its own spawn than the enemy's");
            assertEquals(Material.DIAMOND_BLOCK, PLAN.at(generator.blockX(), FLOOR, generator.blockZ()).material);
            for (int y = Y; y <= Y + 2; y++) {
                assertNull(PLAN.at(generator.blockX(), y, generator.blockZ()), color + ": nothing over the generator at " + y);
            }
        }
    }

    @Test
    void theGapsBetweenTheIslandsAreVoidToBridge() {
        int lane = LivingBedMap.HAVEN_FRONT - LivingBedMap.HEART_RADIUS - 1;
        assertEquals(29, lane, "from a Haven to the Heart: about thirty blocks, as on the known maps of 3v3 and 4v4");
        for (int side : SIDES) {
            for (int u = LivingBedMap.HEART_RADIUS + 1; u < LivingBedMap.HAVEN_FRONT; u++) {
                for (int y = LivingBedMap.VOID_Y; y <= LivingBedMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(side * u, y, 0), "the void between a Haven and the Heart at " + side * u + " " + y);
                }
            }
            // the Lantern isles off the sides of the Heart
            for (int v = LivingBedMap.HEART_RADIUS + 1; v < LivingBedMap.LANTERN_V - LivingBedMap.LANTERN_RADIUS; v++) {
                for (int y = LivingBedMap.VOID_Y; y <= LivingBedMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(0, y, side * v), "the void between the Heart and a Lantern isle at " + side * v);
                }
            }
        }
    }

    @Test
    void theIslandsStandApart() {
        // the blocks that touch, face to face, make an island: every way from one to another is bridged
        Set<Long> seen = new HashSet<>();
        int islands = 0;
        for (Long start : PLAN.blocks.keySet()) {
            if (!seen.add(start)) {
                continue;
            }
            islands++;
            Deque<Long> next = new ArrayDeque<>();
            next.add(start);
            while (!next.isEmpty()) {
                long key = next.poll();
                int x = Instance.xOf(key);
                int y = Instance.yOf(key);
                int z = Instance.zOf(key);
                for (int[] face : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    long touching = Instance.key(x + face[0], y + face[1], z + face[2]);
                    if (PLAN.blocks.containsKey(touching) && seen.add(touching)) {
                        next.add(touching);
                    }
                }
            }
        }
        assertEquals(11, islands, "the Heart, two Havens, two Lantern isles, two Watchposts, two Stepstones, two Groves");
    }

    @Test
    void everyBlockIsOverTheVoidAndUnderTheBuildLimit() {
        for (Long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            String at = Instance.xOf(key) + " " + y + " " + Instance.zOf(key);
            assertTrue(y > LivingBedMap.VOID_Y, "over the void that kills: " + at);
            assertTrue(y <= LivingBedMap.BUILD_LIMIT, "under the build limit: " + at);
        }
        assertEquals(FLOOR + 20, LivingBedMap.BUILD_LIMIT, "twenty blocks over the floor, as on the known maps");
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
            if (piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY || piece.material == Material.CARPET) {
                assertEquals(piece.material, other.material, at);
                assertTrue(Math.abs(x) >= LivingBedMap.HAVEN_FRONT, "a colour only on a Haven: " + at);
                TeamColor owner = x < 0 ? TeamColor.RED : TeamColor.BLUE;
                assertEquals((int) owner.woolData(), piece.data, "the colour of the Haven: " + at);
            } else if (piece.material == Material.LADDER) {
                assertEquals(Material.LADDER, other.material, at);
                assertEquals(TURNED[piece.data], other.data, "the ladder turned half a turn: " + at);
            } else if (piece.material == Material.SPRUCE_WOOD_STAIRS) {
                assertEquals(Material.SPRUCE_WOOD_STAIRS, other.material, at);
                assertEquals(STAIRS_TURNED[piece.data], other.data, "the stairs turned half a turn: " + at);
            } else {
                assertEquals(piece.material + ":" + piece.data, other.material + ":" + other.data, at);
            }
        }
    }

    @Test
    void nothingFallsFlowsDecaysOrPops() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            String at = piece.material + " at " + x + " " + y + " " + z;
            CtfMaps.Piece under = PLAN.at(x, y - 1, z);
            switch (piece.material) {
                case LADDER: {
                    assertTrue(piece.data >= 2 && piece.data <= 5, "a ladder turned to a side: " + at);
                    int[] back = LADDER_BACK[piece.data];
                    CtfMaps.Piece on = PLAN.at(x + back[0], y, z + back[1]);
                    assertTrue(on != null && on.material.isOccluding(), "a ladder on a whole block: " + at);
                    break;
                }
                case RED_ROSE:
                case YELLOW_FLOWER:
                case LONG_GRASS:
                    assertTrue(under != null && (under.material == Material.GRASS || under.material == Material.DIRT),
                            "a plant on grass or dirt: " + at);
                    break;
                case CARPET:
                    assertTrue(under != null && under.material.isSolid(), "a carpet on a block: " + at);
                    break;
                case LEAVES:
                    assertEquals(4, piece.data & 4, "leaves that never decay: " + at);
                    break;
                case SAND:
                case GRAVEL:
                case WATER:
                case STATIONARY_WATER:
                case LAVA:
                case STATIONARY_LAVA:
                case TORCH:
                case FIRE:
                    throw new AssertionError(at + ": nothing that falls, flows or pops");
                default:
                    break;
            }
        }
    }
}
