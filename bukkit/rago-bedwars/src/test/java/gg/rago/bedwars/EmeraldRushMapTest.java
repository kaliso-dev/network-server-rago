package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * The Rago Quarry, the map of Emerald Rush+ (Abel, 13/12: « Integre la nouvelle map Emerald Rush
 * aussi »; his second look the same day: a Geode by each camp, structures for the gameplay),
 * without a server.
 */
class EmeraldRushMapTest {

    private static final CtfMaps.Plan PLAN = EmeraldRushMap.plan();
    private static final int FLOOR = EmeraldRushMap.FLOOR;
    private static final int Y = EmeraldRushMap.Y;
    private static final int[] SIDES = {-1, 1};
    /** The data of a ladder turned half a turn: north and south swapped, west and east. */
    private static final int[] TURNED = {0, 1, 3, 2, 5, 4};
    /**
     * The block a ladder of each data hangs on, from it (x, z): 2 (facing north) on the one south of
     * it, 3 (facing south) north, 4 (facing west) east, 5 (facing east) west.
     */
    private static final int[][] LADDER_BACK = {null, null, {0, 1}, {0, -1}, {1, 0}, {-1, 0}};

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(EmeraldRushMap.WORLD);
        EmeraldRushMap.layout(map);
        return map;
    }

    @Test
    void theMapIsPlayableByTwoTeamsAndOnlyByItsModes() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "1v1, 2v2 and 3v3: two teams");
        assertEquals(2, map.completeTeams().size());
        assertEquals(1, map.emeralds().size(), "the generator of the Quarry, the fast one");
        assertEquals(2, map.diamonds().size(), "that of the Geode of each team, the slower ones");
        assertTrue(MapStore.ownModesOnly(EmeraldRushMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragoquarry"), "whatever the case of its name");
        assertEquals(EmeraldRushMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(EmeraldRushMap.VOID_Y, map.voidY());
        BedwarsMap back = BedwarsMap.fromYaml(EmeraldRushMap.WORLD, map.toYaml());
        assertEquals(2, back.completeTeams().size(), "kept in bedwars.yml");
        assertEquals(1, back.emeralds().size());
        assertEquals(2, back.diamonds().size());
    }

    @Test
    void eachTeamSpawnsOnItsWoolFacingTheMiddleOutOfTheMine() {
        BedwarsMap map = map();
        assertEquals(-1, EmeraldRushMap.side(TeamColor.RED), "red in the west");
        assertEquals(1, EmeraldRushMap.side(TeamColor.BLUE), "blue in the east");
        for (TeamColor color : EmeraldRushMap.TEAMS) {
            int side = EmeraldRushMap.side(color);
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertNotNull(under, color + ": ground under the spawn");
            assertEquals(Material.WOOL, under.material, color + ": on its wool");
            assertEquals((int) color.woolData(), under.data, color.name());
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY(), spawn.blockZ()), color + ": room to stand");
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY() + 1, spawn.blockZ()), color + ": room for the head");
            assertEquals(side * EmeraldRushMap.SPAWN_U, spawn.blockX(), color + ": behind its emerald block");
            double yaw = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(yaw) * -side > 0.99, color + ": facing the middle");
            assertNull(team.upgrades, color + ": no upgrade, everything is bought with lives");
            // the shop on its stall of dark oak, room to stand
            CtfMaps.Piece stall = PLAN.at(team.shop.blockX(), FLOOR, team.shop.blockZ());
            assertNotNull(stall, color + ": the stall of the shop");
            assertEquals(Material.WOOD, stall.material, color.name());
            assertNull(PLAN.at(team.shop.blockX(), Y, team.shop.blockZ()), color + ": room for the shop");
            assertNull(PLAN.at(team.shop.blockX(), Y + 1, team.shop.blockZ()), color.name());
            // behind the spawn, the mouth of the mine in the cliff: rails out of it, framed with dark oak
            int mouth = side * (EmeraldRushMap.PLATEAU_BACK + 1);
            CtfMaps.Piece rail = PLAN.at(mouth, Y, 0);
            assertNotNull(rail, color + ": rails out of the mine");
            assertEquals(Material.RAILS, rail.material, color.name());
            for (int y = Y + 1; y < Y + EmeraldRushMap.MINE_HEIGHT; y++) {
                assertNull(PLAN.at(mouth, y, 0), color + ": the mouth of the mine is open at " + y);
            }
            for (int v : new int[] {-2, 2}) {
                assertEquals(Material.LOG_2, PLAN.at(mouth, Y, side * v).material, color + ": a post of the frame");
            }
            assertTrue(PLAN.solid(mouth, Y + EmeraldRushMap.MINE_HEIGHT, 0), color + ": the lintel");
            assertTrue(PLAN.solid(side * EmeraldRushMap.CLIFF_BACK, Y + 1, 0), color + ": the end of the mine");
        }
    }

    @Test
    void eachEmeraldBlockStandsOnPrismarineWithRoomForADefenceOfThreeLayers() {
        BedwarsMap map = map();
        for (TeamColor color : EmeraldRushMap.TEAMS) {
            int side = EmeraldRushMap.side(color);
            BedwarsMap.Team team = map.team(color);
            int x = team.bed.blockX();
            int z = team.bed.blockZ();
            assertEquals(side * EmeraldRushMap.BLOCK_U, x, color.name());
            assertEquals(0, z, color + ": on the line of the camp");
            assertEquals(Y, team.bed.blockY(), color + ": on the floor");
            assertNull(PLAN.at(x, Y, z), color + ": the game puts the emerald block there");
            assertEquals(Material.PRISMARINE, PLAN.at(x, FLOOR, z).material, color + ": on its platform");
            for (int du = -3; du <= 3; du++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int bx = x + du;
                    int bz = z + dz;
                    String at = color + " at " + bx + " " + bz;
                    assertTrue(PLAN.solid(bx, FLOOR, bz), at + ": floor to build the defence on");
                    for (int y = Y; y <= Y + 3; y++) {
                        assertNull(PLAN.at(bx, y, bz), at + ": room for the defence at " + y);
                        assertFalse(BedwarsGame.near(team.spawn, bx, y, bz, BedwarsGame.SPAWN_PROTECTION, 3),
                                at + ": no block of the defence refused by the protection of the spawn");
                        assertFalse(BedwarsGame.near(team.generator, bx, y, bz, BedwarsGame.GENERATOR_PROTECTION, 2),
                                at + ": nor by that of the forge point");
                    }
                }
            }
        }
        assertTrue(EmeraldRushGame.DEPOSIT >= 3, "emeralds brought back from outside a defence of two layers");
    }

    /** The highest block at the column (x, z), from a block over the floor down to the bottom of the pit. */
    private static int top(int x, int z) {
        for (int y = Y; y >= EmeraldRushMap.PIT; y--) {
            if (PLAN.solid(x, y, z)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    @Test
    void theQuarryGoesDownInTerracesAJumpEachToItsGenerator() {
        BedwarsMap map = map();
        MapPoint generator = map.emeralds().get(0);
        assertEquals(0, generator.blockX());
        assertEquals(0, generator.blockZ());
        assertEquals(EmeraldRushMap.PIT + 1, generator.blockY(), "at the bottom of the pit");
        assertEquals(FLOOR - 3, EmeraldRushMap.PIT, "three terraces down");
        assertEquals(Material.SEA_LANTERN, PLAN.at(0, EmeraldRushMap.PIT, 0).material, "a sea lantern under it");
        for (int y = EmeraldRushMap.PIT + 1; y <= Y + 2; y++) {
            assertNull(PLAN.at(0, y, 0), "nothing over the generator at " + y);
        }
        // from the rim down to the generator, along each line: a block down at most each step, room to walk
        for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int previous = top(way[0] * EmeraldRushMap.QUARRY_RADIUS, way[1] * EmeraldRushMap.QUARRY_RADIUS);
            assertEquals(FLOOR, previous, "the rim");
            for (int r = EmeraldRushMap.QUARRY_RADIUS - 1; r >= 0; r--) {
                int x = way[0] * r;
                int z = way[1] * r;
                int here = top(x, z);
                assertTrue(here <= previous && previous - here <= 1, "a block down at most at " + x + " " + z);
                assertNull(PLAN.at(x, here + 1, z), "room to walk at " + x + " " + z);
                assertNull(PLAN.at(x, here + 2, z), "room for the head at " + x + " " + z);
                previous = here;
            }
            assertEquals(EmeraldRushMap.PIT, previous, "the bottom of the pit");
        }
    }

    @Test
    void theSludgeSlowsOnTheSecondTerraceOffTheWaysDown() {
        int sludge = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            if (entry.getValue().material != Material.SOUL_SAND) {
                continue;
            }
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            String at = x + " " + y + " " + z;
            sludge++;
            assertEquals(2, EmeraldRushMap.terrace(x, z), "on the second terrace: " + at);
            assertEquals(FLOOR - 2, y, "its floor: " + at);
            assertTrue(Math.abs(x) >= 3 && Math.abs(z) >= 3, "off the ways down to the generator: " + at);
            assertNull(PLAN.at(x, y + 1, z), "walked in: " + at);
            assertNull(PLAN.at(x, y + 2, z), "room for the head: " + at);
        }
        assertEquals(4 * EmeraldRushMap.SLUDGE.length, sludge, "a patch at each corner of the Quarry");
    }

    private static double distance(MapPoint a, MapPoint b) {
        return Math.hypot(a.blockX() - b.blockX(), a.blockZ() - b.blockZ());
    }

    @Test
    void eachTeamHasItsOwnGeodeOnTheRightOfItsCamp() {
        // « je verras plus l'ile des diamants pres de la base du joueurs, comme ca chaque joueur a son
        // iles de diamant attitré » (Abel, 13/12)
        BedwarsMap map = map();
        MapPoint first = map.diamonds().get(0);
        MapPoint second = map.diamonds().get(1);
        assertEquals(-first.blockX(), second.blockX(), "the same for both teams");
        assertEquals(-first.blockZ(), second.blockZ(), "the same for both teams");
        int radius = EmeraldRushMap.GEODE_RADIUS;
        for (TeamColor color : EmeraldRushMap.TEAMS) {
            int side = EmeraldRushMap.side(color);
            MapPoint generator = null;
            for (MapPoint point : map.diamonds()) {
                if (point.blockX() * side > 0) {
                    assertNull(generator, color + ": a Geode a team");
                    generator = point;
                }
            }
            assertNotNull(generator, color + ": its Geode");
            int x = generator.blockX();
            int z = generator.blockZ();
            assertEquals(side * EmeraldRushMap.GEODE_U, x, color + ": beside its camp");
            assertEquals(side * EmeraldRushMap.GEODE_V, z, color.name());
            assertTrue(side * z < 0, color + ": on the right of the camp, as one faces the middle");
            TeamColor enemy = color == TeamColor.RED ? TeamColor.BLUE : TeamColor.RED;
            assertTrue(distance(generator, map.team(color).spawn) * 3 < distance(generator, map.team(enemy).spawn),
                    color + ": far nearer its own spawn than the enemy's");
            assertEquals(Y, generator.blockY());
            assertEquals(Material.SEA_LANTERN, PLAN.at(x, FLOOR, z).material, color + ": a sea lantern under it");
            for (int y = Y; y <= Y + 2; y++) {
                assertNull(PLAN.at(x, y, z), color + ": nothing over the generator at " + y);
            }
            // open towards its camp and towards the middle, the crystals on its other sides
            for (int r = 1; r <= radius; r++) {
                for (int y = Y; y <= Y + 1; y++) {
                    assertNull(PLAN.at(x, y, z + side * r), color + ": no crystal on the way to the camp at " + r);
                    assertNull(PLAN.at(x - side * r, y, z), color + ": nor on the way to the middle at " + r);
                }
            }
            int crystals = 0;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    CtfMaps.Piece piece = PLAN.at(x + dx, Y, z + dz);
                    if (piece != null) {
                        assertEquals(Material.PRISMARINE, piece.material, color + ": the foot of a crystal");
                        crystals++;
                    }
                }
            }
            assertEquals(7, crystals, color + ": seven crystals around the generator");
        }
    }

    @Test
    void theGapsBetweenTheIslandsAreVoidToBridge() {
        int campGap = EmeraldRushMap.CAMP_FRONT - EmeraldRushMap.QUARRY_RADIUS - 1;
        int geodeGap = -EmeraldRushMap.GEODE_V - EmeraldRushMap.GEODE_RADIUS - EmeraldRushMap.CAMP_HALF - 1;
        assertEquals(14, campGap, "from a camp to the Quarry");
        assertEquals(5, geodeGap, "from a camp to its Geode: near, to bridge all the same");
        for (int side : SIDES) {
            for (int d = EmeraldRushMap.QUARRY_RADIUS + 1; d < EmeraldRushMap.CAMP_FRONT; d++) {
                for (int y = EmeraldRushMap.VOID_Y; y <= EmeraldRushMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(side * d, y, 0), "the void between a camp and the Quarry at " + side * d + " " + y);
                }
            }
            for (int v = -EmeraldRushMap.CAMP_HALF - 1; v >= -EmeraldRushMap.CAMP_HALF - geodeGap; v--) {
                for (int y = EmeraldRushMap.VOID_Y; y <= EmeraldRushMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(side * EmeraldRushMap.GEODE_U, y, side * v),
                            "the void between a camp and its Geode at " + side * v + " " + y);
                }
            }
        }
        assertTrue(BedwarsSettings.EmeraldRushRules.DEFAULT.startWool > campGap,
                "the wool of each life bridges a camp to the Quarry");
    }

    @Test
    void theIslandsStandApartAndTheGantriesAreBroken() {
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
        assertEquals(9, islands, "the Quarry, two camps, two Geodes, two Outcrops, two Boulders");
    }

    @Test
    void eachGantryIsAWayOverTheVoidBrokenInTheMiddle() {
        int deck = EmeraldRushMap.GANTRY_Y;
        assertEquals(Y + 4, deck, "over the floor: a ladder, a fireball jump or a pillar up to it");
        assertTrue(deck + 3 <= EmeraldRushMap.BUILD_LIMIT, "room to stand on the deck and to bridge over the break");
        assertEquals(5, EmeraldRushMap.BREAK_TO - EmeraldRushMap.BREAK_FROM + 1, "broken for five blocks: too long to jump");
        assertTrue(EmeraldRushMap.inQuarry(EmeraldRushMap.QUARRY_TOWER_U + 1, EmeraldRushMap.GANTRY_V + 1),
                "the tower of the Quarry on its rim");
        assertTrue(EmeraldRushMap.inCamp(EmeraldRushMap.CAMP_TOWER_U, EmeraldRushMap.GANTRY_V + 1), "that of the camp in it");
        for (int side : SIDES) {
            for (int u = EmeraldRushMap.QUARRY_TOWER_U; u <= EmeraldRushMap.CAMP_TOWER_U + 1; u++) {
                boolean broken = u >= EmeraldRushMap.BREAK_FROM && u <= EmeraldRushMap.BREAK_TO;
                for (int v = EmeraldRushMap.GANTRY_V; v <= EmeraldRushMap.GANTRY_V + 1; v++) {
                    int x = side * u;
                    int z = side * v;
                    String at = x + " " + deck + " " + z;
                    if (broken) {
                        for (int y = EmeraldRushMap.VOID_Y; y <= EmeraldRushMap.BUILD_LIMIT; y++) {
                            assertNull(PLAN.at(x, y, z), "the break, void at " + x + " " + y + " " + z);
                        }
                    } else {
                        assertEquals(Material.WOOD, PLAN.at(x, deck, z).material, "the deck at " + at);
                        assertNull(PLAN.at(x, deck + 1, z), "room to walk on the deck at " + at);
                        assertNull(PLAN.at(x, deck + 2, z), "room for the head at " + at);
                    }
                }
            }
            // a ladder up each tower, from the floor to the deck, out at its top
            for (int u : new int[] {EmeraldRushMap.QUARRY_TOWER_U - 1, EmeraldRushMap.CAMP_TOWER_U + 2}) {
                int x = side * u;
                int z = side * EmeraldRushMap.GANTRY_V;
                assertTrue(PLAN.solid(x, FLOOR, z), "a floor under the ladder at " + x + " " + z);
                for (int y = Y; y <= deck; y++) {
                    CtfMaps.Piece piece = PLAN.at(x, y, z);
                    assertNotNull(piece, "the ladder at " + x + " " + y + " " + z);
                    assertEquals(Material.LADDER, piece.material, "the ladder at " + x + " " + y + " " + z);
                }
                assertNull(PLAN.at(x, deck + 1, z), "out at the top of the ladder at " + x + " " + z);
                assertNull(PLAN.at(x, deck + 2, z), "room for the head at " + x + " " + z);
            }
            // the trestles, their legs hanging into the void under the deck: to build against, to clutch on
            for (int u : EmeraldRushMap.TRESTLES) {
                assertTrue(u > EmeraldRushMap.QUARRY_TOWER_U + 1 && u < EmeraldRushMap.CAMP_TOWER_U, "between the towers: " + u);
                assertFalse(u >= EmeraldRushMap.BREAK_FROM && u <= EmeraldRushMap.BREAK_TO, "under the deck: " + u);
                for (int v = EmeraldRushMap.GANTRY_V; v <= EmeraldRushMap.GANTRY_V + 1; v++) {
                    assertFalse(EmeraldRushMap.inQuarry(u, v) || EmeraldRushMap.inCamp(u, v), "over the void: " + u + " " + v);
                    for (int y = FLOOR - 5; y < deck; y++) {
                        assertTrue(PLAN.solid(side * u, y, side * v), "a leg at " + side * u + " " + y + " " + side * v);
                    }
                    assertNull(PLAN.at(side * u, FLOOR - 6, side * v), "hanging at " + side * u + " " + side * v);
                }
            }
        }
    }

    @Test
    void theOutcropsAndTheBouldersAreFootholdsOffTheLanes() {
        int stackTop = Y + EmeraldRushMap.STACK_HEIGHT;
        assertTrue(stackTop + 1 <= EmeraldRushMap.BUILD_LIMIT, "room on the top of a stack");
        assertEquals(FLOOR - 3, EmeraldRushMap.BOULDER_TOP,
                "three blocks under the bridges: a box on a Boulder has its roof at the height of the bridges");
        assertEquals(3, -(EmeraldRushMap.BOULDER_V + 1) - 1, "three blocks of void between the line of the lane and it");
        assertTrue(EmeraldRushMap.BOULDER_U > EmeraldRushMap.QUARRY_RADIUS && EmeraldRushMap.BOULDER_U + 1 < EmeraldRushMap.CAMP_FRONT,
                "beside the lane, between the Quarry and the camp");
        for (int side : SIDES) {
            int ox = side * EmeraldRushMap.OUTCROP_U;
            int oz = side * EmeraldRushMap.OUTCROP_V;
            assertTrue(PLAN.solid(ox, FLOOR, oz), "the Outcrop at " + ox + " " + oz);
            assertNull(PLAN.at(ox, Y, oz), "room to stand on it at " + ox + " " + oz);
            assertTrue(side * oz < 0, "on the side of the Geode, the right of the camp");
            for (int u = EmeraldRushMap.STACK_U; u <= EmeraldRushMap.STACK_U + 1; u++) {
                for (int v = EmeraldRushMap.STACK_V; v <= EmeraldRushMap.STACK_V + 1; v++) {
                    String at = side * u + " " + side * v;
                    assertTrue(EmeraldRushMap.within(u - EmeraldRushMap.OUTCROP_U, v - EmeraldRushMap.OUTCROP_V,
                            EmeraldRushMap.OUTCROP_RADIUS), "the stack on the Outcrop at " + at);
                    for (int y = Y; y < stackTop; y++) {
                        assertTrue(PLAN.solid(side * u, y, side * v), "the stack at " + at + " " + y);
                    }
                    assertNull(PLAN.at(side * u, stackTop, side * v), "room on the stack at " + at);
                    assertNull(PLAN.at(side * u, stackTop + 1, side * v), "room for the head at " + at);
                }
            }
            for (int u = EmeraldRushMap.BOULDER_U; u <= EmeraldRushMap.BOULDER_U + 1; u++) {
                for (int v = EmeraldRushMap.BOULDER_V; v <= EmeraldRushMap.BOULDER_V + 1; v++) {
                    int x = side * u;
                    int z = side * v;
                    assertTrue(PLAN.solid(x, EmeraldRushMap.BOULDER_TOP, z), "the Boulder at " + x + " " + z);
                    for (int y = EmeraldRushMap.BOULDER_TOP + 1; y <= EmeraldRushMap.BUILD_LIMIT; y++) {
                        assertNull(PLAN.at(x, y, z), "room over the Boulder at " + x + " " + y + " " + z);
                    }
                }
            }
        }
    }

    @Test
    void everyBlockIsOverTheVoidAndUnderTheBuildLimit() {
        for (Long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            String at = Instance.xOf(key) + " " + y + " " + Instance.zOf(key);
            assertTrue(y > EmeraldRushMap.VOID_Y, "over the void that kills: " + at);
            assertTrue(y <= EmeraldRushMap.BUILD_LIMIT, "under the build limit: " + at);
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
            if (piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY) {
                assertEquals(piece.material, other.material, at);
                assertTrue(Math.abs(x) >= EmeraldRushMap.CAMP_FRONT, "a colour only in a camp: " + at);
                TeamColor owner = x < 0 ? TeamColor.RED : TeamColor.BLUE;
                assertEquals((int) owner.woolData(), piece.data, "the colour of the camp: " + at);
            } else if (piece.material == Material.LADDER) {
                assertEquals(Material.LADDER, other.material, at);
                assertEquals(TURNED[piece.data], other.data, "the ladder turned half a turn: " + at);
            } else {
                assertEquals(piece.material + ":" + piece.data, other.material + ":" + other.data, at);
            }
        }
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
                case LADDER: {
                    assertTrue(piece.data >= 2 && piece.data <= 5, "a ladder turned to a side: " + at);
                    int[] back = LADDER_BACK[piece.data];
                    CtfMaps.Piece on = PLAN.at(x + back[0], y, z + back[1]);
                    assertTrue(on != null && on.material.isOccluding(), "a ladder on a whole block: " + at);
                    break;
                }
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
