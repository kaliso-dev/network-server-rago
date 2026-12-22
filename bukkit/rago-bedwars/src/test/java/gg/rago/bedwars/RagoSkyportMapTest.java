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
 * Rago Skyport, a second map for Emerald Rush+ (the plan of 21/12: a second map for the modes that
 * have one), without a server: the points the game reads, as on the Rago Quarry; each side the other
 * turned half a turn; the islands apart over the void; nothing loose, nothing that falls.
 */
class RagoSkyportMapTest {

    private static final CtfMaps.Plan PLAN = RagoSkyportMap.plan();
    private static final int FLOOR = RagoSkyportMap.FLOOR;
    private static final int Y = RagoSkyportMap.Y;
    private static final int RED = TeamColor.RED.woolData();
    private static final int BLUE = TeamColor.BLUE.woolData();
    /** The block a ladder of each data hangs on, from it (x, z). */
    private static final int[][] LADDER_BACK = {null, null, {0, 1}, {0, -1}, {1, 0}, {-1, 0}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(RagoSkyportMap.WORLD);
        RagoSkyportMap.layout(map);
        return map;
    }

    @Test
    void theMapHasThePointsOfEmeraldRushAsTheQuarry() {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "1v1, 2v2 and 3v3: two teams");
        assertEquals(2, map.completeTeams().size());
        assertEquals(1, map.emeralds().size(), "the generator of the Skyport, the fast one");
        assertEquals(2, map.diamonds().size(), "that of each team's barge, the slower ones");
        assertEquals(RagoSkyportMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(RagoSkyportMap.VOID_Y, map.voidY());
        assertEquals(EmeraldRushMap.BLOCK_U, RagoSkyportMap.BLOCK, "the emerald blocks as far from the middle as on the Quarry");
        assertTrue(Math.abs(EmeraldRushMap.SPAWN_U - RagoSkyportMap.SPAWN) <= 1, "the spawns about as far");
        assertEquals(EmeraldRushMap.BUILD_ABOVE, RagoSkyportMap.BUILD_ABOVE);
    }

    @Test
    void eachTeamSpawnsOnItsWoolFacingTheMiddleItsShopOnItsLeft() {
        BedwarsMap map = map();
        for (TeamColor color : RagoSkyportMap.TEAMS) {
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            int toMiddle = spawn.blockZ() < 0 ? 1 : -1;
            assertEquals(color == TeamColor.RED ? -RagoSkyportMap.SPAWN : RagoSkyportMap.SPAWN, spawn.blockZ(),
                    color + ": red north, blue south");
            assertEquals(0, spawn.blockX(), color + ": on the middle line");
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), FLOOR, spawn.blockZ());
            assertEquals(Material.WOOL, under.material, color + ": on its wool");
            assertEquals((int) color.woolData(), under.data, color.name());
            assertNull(PLAN.at(spawn.blockX(), Y, spawn.blockZ()), color + ": room to stand");
            assertNull(PLAN.at(spawn.blockX(), Y + 1, spawn.blockZ()), color + ": room for the head");
            double yaw = Math.toRadians(spawn.yaw());
            assertTrue(Math.cos(yaw) * toMiddle > 0.99, color + ": facing the middle");
            assertEquals(spawn, team.generator, color + ": no forge, the point on the spawn");
            assertNull(team.upgrades, color + ": no upgrade, everything is bought with lives");
            MapPoint shop = team.shop;
            // facing the middle, the left is east on the north ship (+x), west on the south one
            assertEquals(toMiddle * RagoSkyportMap.SHOP_X, shop.blockX(), color + ": on the left of the spawn");
            CtfMaps.Piece stall = PLAN.at(shop.blockX(), FLOOR, shop.blockZ());
            assertEquals(Material.WOOD, stall.material, color + ": the stall");
            assertEquals(MapKit.DARK_OAK, stall.data, color.name());
            assertNull(PLAN.at(shop.blockX(), Y, shop.blockZ()), color + ": room for the shop");
            assertNull(PLAN.at(shop.blockX(), Y + 1, shop.blockZ()), color.name());
            CtfMaps.Piece awning = PLAN.at(shop.blockX(), Y + 2, shop.blockZ());
            assertEquals(Material.WOOL, awning.material, color + ": an awning of its wool");
            assertEquals((int) color.woolData(), awning.data, color.name());
            int faces = (int) Math.round(-Math.sin(Math.toRadians(shop.yaw())));
            assertEquals(-Integer.signum(shop.blockX()), faces, color + ": the shop faces the deck");
        }
    }

    @Test
    void eachEmeraldBlockStandsOnItsHatchWithRoomForADefenceOfThreeLayers() {
        BedwarsMap map = map();
        for (TeamColor color : RagoSkyportMap.TEAMS) {
            BedwarsMap.Team team = map.team(color);
            int x = team.bed.blockX();
            int z = team.bed.blockZ();
            assertEquals(0, x, color + ": on the middle line");
            assertEquals(RagoSkyportMap.BLOCK, Math.abs(z), color.name());
            assertTrue(Math.abs(z) < Math.abs(team.spawn.blockZ()), color + ": in front of the spawn");
            assertEquals(Y, team.bed.blockY(), color + ": on the floor");
            assertNull(PLAN.at(x, Y, z), color + ": the game puts the emerald block there");
            assertEquals(Material.PRISMARINE, PLAN.at(x, FLOOR, z).material, color + ": on its hatch");
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int bx = x + dx;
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
    }

    @Test
    void theGeneratorOfTheSkyportIsOnThePadTwoStepsUpInTheOpen() {
        MapPoint generator = map().emeralds().get(0);
        assertEquals(0, generator.blockX());
        assertEquals(0, generator.blockZ());
        assertEquals(RagoSkyportMap.PAD_TOP + 1, generator.blockY());
        assertEquals(Material.SEA_LANTERN, PLAN.at(0, RagoSkyportMap.PAD_TOP, 0).material, "a sea lantern under it");
        for (int y = generator.blockY(); y <= FLOOR + 40; y++) {
            assertNull(PLAN.at(0, y, 0), "nothing over the generator at " + y);
        }
        Set<Long> reach = walk(new int[] {0, Y, -RagoSkyportMap.PORT_RADIUS});
        assertTrue(reach.contains(Instance.key(0, generator.blockY(), 0)), "from the end of the lane up to the generator");
        assertTrue(reach.contains(Instance.key(0, Y, RagoSkyportMap.PORT_RADIUS)), "and across to the other lane");
        int masts = 0;
        for (int x = -RagoSkyportMap.MAST; x <= RagoSkyportMap.MAST; x += 2 * RagoSkyportMap.MAST) {
            for (int z = -RagoSkyportMap.MAST; z <= RagoSkyportMap.MAST; z += 2 * RagoSkyportMap.MAST) {
                assertEquals(Material.GLOWSTONE, PLAN.at(x, Y + RagoSkyportMap.MAST_HEIGHT, z).material, "a mast at " + x + " " + z);
                masts++;
            }
        }
        assertEquals(4, masts);
    }

    @Test
    void eachTeamHasItsBargeOnTheRightOfItsShip() {
        BedwarsMap map = map();
        for (MapPoint generator : map.diamonds()) {
            boolean north = generator.blockZ() < 0;
            TeamColor color = north ? TeamColor.RED : TeamColor.BLUE;
            TeamColor enemy = north ? TeamColor.BLUE : TeamColor.RED;
            int x = generator.blockX();
            int z = generator.blockZ();
            // facing the middle, the right is west on the north ship (-x), east on the south one
            assertEquals(north ? -RagoSkyportMap.BARGE_X : RagoSkyportMap.BARGE_X, x, color + ": on the right of its ship");
            assertEquals(north ? -RagoSkyportMap.BARGE_U : RagoSkyportMap.BARGE_U, z, color.name());
            assertEquals(Y, generator.blockY());
            assertEquals(Material.SEA_LANTERN, PLAN.at(x, FLOOR, z).material, color + ": a sea lantern under it");
            assertTrue(distance(generator, map.team(color).spawn) * 3 < distance(generator, map.team(enemy).spawn),
                    color + ": its own, by its ship");
            for (int y = Y; y <= RagoSkyportMap.BUILD_LIMIT + 1; y++) {
                assertNull(PLAN.at(x, y, z), color + ": nothing over the generator at " + y);
            }
            int ropes = 0;
            int r = RagoSkyportMap.BARGE_ROPE;
            for (int dx = -r; dx <= r; dx += 2 * r) {
                for (int dz = -r; dz <= r; dz += 2 * r) {
                    int top = Y + 1;
                    while (PLAN.at(x + dx, top, z + dz) != null && PLAN.at(x + dx, top, z + dz).material == Material.FENCE) {
                        top++;
                    }
                    assertTrue(top > Y + 5, color + ": a rope up from the crate at " + dx + " " + dz);
                    assertEquals(Material.WOOL, PLAN.at(x + dx, top, z + dz).material, color + ": up to the balloon");
                    assertTrue(top > RagoSkyportMap.BUILD_LIMIT + 2, color + ": the balloon over the build limit");
                    ropes++;
                }
            }
            assertEquals(4, ropes);
        }
    }

    @Test
    void theIslandsStandApartOverTheVoid() {
        // the lane: from the bow to the rim of the Skyport, all void to bridge
        for (int u = RagoSkyportMap.PORT_RADIUS + 1; u < RagoSkyportMap.BOW; u++) {
            for (int y = FLOOR - 10; y <= FLOOR + 6; y++) {
                for (int x = -1; x <= 1; x++) {
                    assertNull(PLAN.at(x, y, -u), "the void of the north lane at " + x + " " + y + " " + -u);
                }
            }
        }
        assertTrue(RagoSkyportMap.BOW - RagoSkyportMap.PORT_RADIUS - 1 >= 12, "a long bridge from each ship to the middle");
        // from the ship to its barge
        int edge = RagoSkyportMap.BARGE_X - RagoSkyportMap.BARGE_HALF;
        for (int x = -edge + 1; x < -RagoSkyportMap.BEAM; x++) {
            for (int y = FLOOR - 8; y <= RagoSkyportMap.BUILD_LIMIT; y++) {
                assertNull(PLAN.at(x, y, -RagoSkyportMap.BARGE_U), "the void between the ship and its barge at " + x + " " + y);
            }
        }
        // the gangway: its end short of the ship
        int gap = RagoSkyportMap.GANGWAY_GAP;
        assertTrue(gap >= 5, "the gangway is no way onto the ship without blocks");
        for (int x = RagoSkyportMap.GANGWAY_X - 2; x <= RagoSkyportMap.GANGWAY_X + 2; x++) {
            assertNotNull(PLAN.at(x, RagoSkyportMap.GANGWAY_Y, -RagoSkyportMap.GANGWAY_TO), "the end of the gangway at " + x);
            for (int u = RagoSkyportMap.GANGWAY_TO + 1; u <= RagoSkyportMap.GANGWAY_TO + gap; u++) {
                for (int y = FLOOR - 8; y <= RagoSkyportMap.GANGWAY_Y + 3; y++) {
                    assertNull(PLAN.at(x, y, -u), "the air after the gangway at " + x + " " + y + " " + -u);
                }
            }
        }
        assertTrue(PLAN.solid(RagoSkyportMap.GANGWAY_X - 2, FLOOR, -(RagoSkyportMap.GANGWAY_TO + gap + 1)),
                "the deck right after the air, at the nearest");
        // the pieces: the Skyport with its gangways, two ships, two barges, two buoys
        assertEquals(7, pieces(), "nothing loose");
    }

    @Test
    void theLadderGoesUpToTheGangway() {
        int x = RagoSkyportMap.GANGWAY_X;
        int z = 1 - RagoSkyportMap.GANGWAY_FROM;
        assertTrue(PLAN.solid(x, FLOOR, z), "the ladder stands on the plaza");
        for (int y = Y; y <= RagoSkyportMap.GANGWAY_Y; y++) {
            assertEquals(Material.LADDER, PLAN.at(x, y, z).material, "the ladder at " + y);
        }
        assertTrue(PLAN.solid(x, RagoSkyportMap.GANGWAY_Y, z - 1), "the gangway at the top of the ladder");
        assertNull(PLAN.at(x, RagoSkyportMap.GANGWAY_Y + 1, z - 1), "room to step on it");
        assertNull(PLAN.at(x, RagoSkyportMap.GANGWAY_Y + 2, z - 1), "room for the head");
        for (int y = Y; y <= Y + 1; y++) {
            assertNull(PLAN.at(0, y, -RagoSkyportMap.PORT_RADIUS + 1), "the end of the lane open at " + y);
        }
    }

    @Test
    void theWaysOnEachShipAreClearAndWalked() {
        Set<Long> reach = walk(new int[] {0, Y, -RagoSkyportMap.SPAWN});
        for (int u = RagoSkyportMap.BOW; u <= RagoSkyportMap.STERN; u++) {
            int beam = RagoSkyportMap.beam(u);
            for (int x = -beam; x <= beam; x++) {
                if (!RagoSkyportMap.way(x, u)) {
                    continue;
                }
                String at = x + " " + -u;
                assertTrue(PLAN.solid(x, FLOOR, -u), "the deck at " + at);
                for (int y = Y; y <= Y + 2; y++) {
                    if (y == Y + 2 && Math.abs(x - RagoSkyportMap.SHOP_X) <= 1 && u == RagoSkyportMap.SHOP_U) {
                        continue; // the awning over the shop
                    }
                    assertNull(PLAN.at(x, y, -u), "nothing on the way at " + at + " " + y);
                }
                assertTrue(reach.contains(Instance.key(x, Y, -u)), "walked from the spawn to " + at);
            }
        }
        assertTrue(reach.contains(Instance.key(-RagoSkyportMap.BEAM, Y, -RagoSkyportMap.BARGE_U)), "the right edge, towards the barge");
        int back = RagoSkyportMap.CABIN_BACK;
        assertTrue(reach.contains(Instance.key(RagoSkyportMap.beam(back), Y, -back)), "round the cabin");
    }

    @Test
    void theBalloonsAreHighOverTheBuildLimitAndHeldByTheirRopes() {
        int lowest = Integer.MAX_VALUE;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int y = Instance.yOf(entry.getKey());
            Material material = entry.getValue().material;
            if (y > RagoSkyportMap.BUILD_LIMIT) {
                assertTrue(material == Material.WOOL || material == Material.FENCE,
                        "over the build limit only the balloons and their ropes: " + material + " at " + y);
            }
            if (material == Material.WOOL && y > Y + 2) {
                lowest = Math.min(lowest, y);
            }
        }
        assertTrue(lowest >= RagoSkyportMap.BUILD_LIMIT + 3, "room for a player on a block at the build limit: " + lowest);
        for (int u : RagoSkyportMap.ROPES_U) {
            for (int side = -1; side <= 1; side += 2) {
                int x = side * RagoSkyportMap.ROPE_X;
                int y = Y;
                while (PLAN.at(x, y, -u) != null && PLAN.at(x, y, -u).material == Material.FENCE) {
                    y++;
                }
                assertTrue(y > RagoSkyportMap.BUILD_LIMIT, "the rope at " + x + " " + -u + " goes up to " + y);
                assertEquals(Material.WOOL, PLAN.at(x, y, -u).material, "the rope at " + x + " " + -u + " holds the balloon");
                assertTrue(RagoSkyportMap.inBalloon(x, y, u), "its shell");
            }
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
    void everyBlockIsOverTheVoidAndTheMapIsSmall() {
        for (long key : PLAN.blocks.keySet()) {
            assertTrue(Instance.yOf(key) > RagoSkyportMap.VOID_Y + 3, "over the void that kills at " + Instance.yOf(key));
        }
        assertTrue(PLAN.blocks.size() < 12000, "a small map for a small host: " + PLAN.blocks.size());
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
                    throw new AssertionError(at + ": nothing that falls, flows, grows or pops");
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
        for (long start : PLAN.blocks.keySet()) {
            if (!seen.add(start)) {
                continue;
            }
            pieces++;
            ArrayDeque<Long> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                long key = queue.poll();
                int x = Instance.xOf(key);
                int y = Instance.yOf(key);
                int z = Instance.zOf(key);
                int[][] near = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
                for (int[] d : near) {
                    long next = Instance.key(x + d[0], y + d[1], z + d[2]);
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
                    if (room && PLAN.solid(nx, ny - 1, nz) && PLAN.at(nx, ny - 1, nz).material != Material.FENCE) {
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
