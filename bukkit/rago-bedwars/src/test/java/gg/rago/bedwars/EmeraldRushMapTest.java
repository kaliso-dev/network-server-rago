package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * The Rago Quarry, the map of Emerald Rush+ (Abel, 13/12: « Integre la nouvelle map Emerald Rush
 * aussi »), without a server.
 */
class EmeraldRushMapTest {

    private static final CtfMaps.Plan PLAN = EmeraldRushMap.plan();
    private static final int FLOOR = EmeraldRushMap.FLOOR;
    private static final int Y = EmeraldRushMap.Y;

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
        assertEquals(2, map.diamonds().size(), "those of the two Geodes, the slower ones");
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
    void eachGeodeHasItsGeneratorOpenTowardsTheMiddleAndTheCamps() {
        BedwarsMap map = map();
        for (MapPoint generator : map.diamonds()) {
            int x = generator.blockX();
            int z = generator.blockZ();
            int side = z < 0 ? -1 : 1;
            assertEquals(0, x, "on the line north to south");
            assertEquals(side * EmeraldRushMap.GEODE_Z, z, "in the middle of its Geode");
            assertEquals(Y, generator.blockY());
            assertEquals(Material.SEA_LANTERN, PLAN.at(x, FLOOR, z).material, "a sea lantern under it");
            for (int y = Y; y <= Y + 2; y++) {
                assertNull(PLAN.at(x, y, z), "nothing over the generator at " + y);
            }
            for (int r = 1; r <= EmeraldRushMap.GEODE_RADIUS; r++) {
                for (int y = Y; y <= Y + 1; y++) {
                    assertNull(PLAN.at(x, y, z - side * r), "no crystal on the way to the middle at " + r);
                    assertNull(PLAN.at(x + r, y, z), "nor to the camp in the east at " + r);
                    assertNull(PLAN.at(x - r, y, z), "nor to the camp in the west at " + r);
                }
            }
            int crystals = 0;
            for (int a = -EmeraldRushMap.GEODE_RADIUS; a <= EmeraldRushMap.GEODE_RADIUS; a++) {
                for (int b = -EmeraldRushMap.GEODE_RADIUS; b <= EmeraldRushMap.GEODE_RADIUS; b++) {
                    CtfMaps.Piece piece = PLAN.at(a, Y, z + b);
                    if (piece != null) {
                        assertEquals(Material.PRISMARINE, piece.material, "the foot of a crystal");
                        crystals++;
                    }
                }
            }
            assertEquals(7, crystals, "seven crystals around the generator");
        }
    }

    @Test
    void theGapsBetweenTheIslandsAreVoidToBridge() {
        int campGap = EmeraldRushMap.CAMP_FRONT - EmeraldRushMap.QUARRY_RADIUS - 1;
        int geodeGap = EmeraldRushMap.GEODE_Z - EmeraldRushMap.GEODE_RADIUS - EmeraldRushMap.QUARRY_RADIUS - 1;
        assertEquals(14, campGap, "from a camp to the Quarry");
        assertEquals(10, geodeGap, "from the Quarry to a Geode");
        for (int side : new int[] {-1, 1}) {
            for (int d = EmeraldRushMap.QUARRY_RADIUS + 1; d < EmeraldRushMap.CAMP_FRONT; d++) {
                for (int y = EmeraldRushMap.VOID_Y; y <= EmeraldRushMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(side * d, y, 0), "the void between a camp and the Quarry at " + side * d + " " + y);
                }
            }
            for (int d = EmeraldRushMap.QUARRY_RADIUS + 1; d < EmeraldRushMap.GEODE_Z - EmeraldRushMap.GEODE_RADIUS; d++) {
                for (int y = EmeraldRushMap.VOID_Y; y <= EmeraldRushMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(0, y, side * d), "the void between the Quarry and a Geode at " + side * d + " " + y);
                }
            }
        }
        assertTrue(BedwarsSettings.EmeraldRushRules.DEFAULT.startWool > campGap,
                "the wool of the start bridges a camp to the Quarry");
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
