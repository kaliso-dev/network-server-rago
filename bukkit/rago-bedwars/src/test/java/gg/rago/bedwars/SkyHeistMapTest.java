package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Bullion, the map of Sky Heist, as players use it: the same in each quarter turned a quarter
 * turn, sixteen pods as far from the middle each, chests free on solid ground, the Grand Vault shut
 * by iron bars only, eight pads with an iron base and clear sky for a beacon, void to bridge between
 * the parts, nothing that falls, decays or pops off.
 */
class SkyHeistMapTest {

    private static final SkyHeistMap.Design DESIGN = SkyHeistMap.design();
    private static final CtfMaps.Plan PLAN = DESIGN.plan;
    /** The blocks of the map: none falls (sand, gravel), decays (leaves that can) or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.STONE, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE,
            Material.GOLD_BLOCK, Material.QUARTZ_BLOCK, Material.OBSIDIAN, Material.GLOWSTONE, Material.IRON_FENCE, Material.STEP,
            Material.SMOOTH_BRICK, Material.COBBLE_WALL, Material.FENCE, Material.THIN_GLASS, Material.SMOOTH_STAIRS, Material.WOOD,
            Material.LOG, Material.LOG_2, Material.WOOD_STEP, Material.GLASS, Material.LADDER, Material.HAY_BLOCK,
            Material.IRON_BLOCK, Material.STAINED_CLAY, Material.SEA_LANTERN, Material.DIRT, Material.GRASS, Material.LEAVES,
            Material.PRISMARINE);
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(SkyHeistMap.WORLD);
        SkyHeistMap.layout(map);
        return map;
    }

    @Test
    void itsNameIsItsOwnAndOnlySkyHeistPlaysIt() throws Exception {
        assertTrue(MapStore.ownModesOnly(SkyHeistMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragobullion"), "whatever the case of its name");
        for (String other : Arrays.asList(RagoBlazeMap.WORLD, RailRushMap.WORLD, BridgeRaceMap.WORLD, EmeraldRushMap.WORLD,
                BedHuntMap.WORLD, BattleRoyaleMap.WORLD, TowerFastMap.WORLD, RisingVoidMap.WORLD, DemoMap.WORLD, ChainedMap.WORLD,
                LivingBedMap.WORLD, SkyClaimMap.WORLD, BreachMap.WORLD)) {
            assertFalse(SkyHeistMap.WORLD.equalsIgnoreCase(other), "a name of its own, not " + other);
        }
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(SkyHeistMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(SkyHeistMap.VOID_Y, map.voidY());
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no forge: the loot is in the chests");
        // its points come back the same from its bedwars.yml
        BedwarsMap back = BedwarsMap.fromYaml(SkyHeistMap.WORLD, map.toYaml());
        assertEquals(map.spawnChoices().keySet(), back.spawnChoices().keySet());
        for (Map.Entry<String, List<MapPoint>> choice : map.spawnChoices().entrySet()) {
            assertEquals(choice.getValue().size(), back.spawnChoices().get(choice.getKey()).size(), choice.getKey());
        }
    }

    @Test
    void theMapIsTheSameInEachQuarterTurnedAQuarterTurn() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            int[] at = SkyHeistMap.turn(x, z, 1);
            CtfMaps.Piece other = PLAN.at(at[0], y, at[1]);
            String where = x + " " + y + " " + z;
            assertNotNull(other, "the same block a quarter turn on: " + where);
            assertEquals(piece.material, other.material, where);
            assertEquals(SkyHeistMap.turned(piece.material, piece.data, 1), other.data, "turned with its quarter: " + where);
        }
        assertEquals(-5, SkyHeistMap.turn(3, 5, 1)[0]);
        assertEquals(3, SkyHeistMap.turn(3, 5, 1)[1], "east turned a quarter: south");
        assertEquals(1 | 8, SkyHeistMap.turned(Material.LOG, 1 | 4, 1), "a log along x turned a quarter: along z");
        assertEquals(1, SkyHeistMap.turned(Material.LOG, 1, 1), "a standing log stays");
    }

    @Test
    void sixteenPodsAsFarFromTheMiddleEachFacingIt() {
        BedwarsMap map = map();
        assertEquals(16, map.completeTeams().size(), "Abel: 8 to 16 players, a colour each in the solo");
        assertEquals(SkyHeistMap.POD_COUNT, DESIGN.pods.size());
        assertEquals(BedwarsSettings.SkyHeistRules.MOST_PLAYERS, map.completeTeams().size());
        List<MapPoint> spawns = new ArrayList<>();
        for (TeamColor color : map.completeTeams()) {
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            spawns.add(spawn);
            assertNull(team.upgrades, "no upgrade");
            assertEquals(SkyHeistMap.Y, spawn.blockY());
            assertEquals(Material.SEA_LANTERN, PLAN.at(spawn.blockX(), SkyHeistMap.FLOOR, spawn.blockZ()).material, color
                    + ": the light of its pod under it");
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                assertTrue(PLAN.solid(spawn.blockX() + d[0], SkyHeistMap.FLOOR, spawn.blockZ() + d[1]), color + ": ground");
                for (int up = 0; up <= 2; up++) {
                    assertNull(PLAN.at(spawn.blockX() + d[0], SkyHeistMap.Y + up, spawn.blockZ() + d[1]), color + ": room");
                }
            }
            double far = Math.hypot(spawn.x() - 0.5, spawn.z() - 0.5);
            assertTrue(far > 90 && far < 95, color + ": the pods on one ring, as far from the Mint each: " + far);
            double ahead = Math.toRadians(spawn.yaw());
            double toMiddle = -Math.sin(ahead) * (0.5 - spawn.x()) + Math.cos(ahead) * (0.5 - spawn.z());
            assertTrue(toMiddle > far * 0.99, color + ": facing the Mint");
        }
        for (int i = 0; i < spawns.size(); i++) {
            for (int j = i + 1; j < spawns.size(); j++) {
                double apart = Math.hypot(spawns.get(i).x() - spawns.get(j).x(), spawns.get(i).z() - spawns.get(j).z());
                assertTrue(apart > 30, "two pods a fight apart, not next to each other: " + apart);
            }
        }
        // in the order of their angle: neighbours in the list are neighbours on the ring, as even as can be
        List<int[]> inOrder = DESIGN.podsInOrder();
        for (int i = 0; i < inOrder.size(); i++) {
            int[] a = inOrder.get(i);
            int[] b = inOrder.get((i + 1) % inOrder.size());
            double gap = SkyHeistMap.angle(b[0], b[1]) - SkyHeistMap.angle(a[0], a[1]);
            gap = gap < 0 ? gap + 2 * Math.PI : gap;
            assertEquals(Math.PI / 8, gap, Math.toRadians(1.5), "an even ring: pod " + i);
        }
    }

    @Test
    void eachPodWalksToItsIsletButTheRestIsToBridge() {
        for (int i = 0; i < SkyHeistMap.PODS.length; i++) {
            int[] pod = SkyHeistMap.PODS[i];
            Set<Long> walk = walk(pod[0], pod[1]);
            int[] islet = SkyHeistMap.ISLETS[i < 2 ? 0 : 1];
            assertTrue(walk.contains(Instance.key(islet[0], 0, islet[1])), "pod " + i + ": its gangway to its islet");
            assertFalse(walk.contains(Instance.key(0, 0, 0)), "pod " + i + ": the Mint to bridge to");
            assertFalse(walk.contains(Instance.key(SkyHeistMap.PAD_AXIS, 0, 0)), "pod " + i + ": no pad on foot");
            assertFalse(walk.contains(Instance.key(SkyHeistMap.PAD_DIAGONAL, 0, SkyHeistMap.PAD_DIAGONAL)), "pod " + i);
        }
        Set<Long> mint = walk(0, 0);
        for (int turns = 0; turns < 4; turns++) {
            int[] bank = SkyHeistMap.turn(SkyHeistMap.DISTRICT, 0, turns);
            assertTrue(mint.contains(Instance.key(bank[0], 0, bank[1])), "a bridge from the Mint to each Bank Quarter");
            int[] depot = SkyHeistMap.turn(SkyHeistMap.DEPOT, SkyHeistMap.DEPOT, turns);
            assertFalse(mint.contains(Instance.key(depot[0], 0, depot[1])), "the depots to bridge to");
            int[] pad = SkyHeistMap.turn(SkyHeistMap.PAD_AXIS, 0, turns);
            assertFalse(mint.contains(Instance.key(pad[0], 0, pad[1])), "the pads to bridge to");
        }
        // the half-bridge from a Bank Quarter toward its pad: four blocks of void to fill, never more
        int gap = 0;
        for (int x = SkyHeistMap.DISTRICT_FAR; x < SkyHeistMap.PAD_AXIS; x++) {
            gap += PLAN.solid(x, SkyHeistMap.FLOOR, 0) ? 0 : 1;
        }
        assertEquals(4, gap, "the gap between a Bank Quarter and its pad");
    }

    /** The places of the floor joined to this one on foot, without a block placed (keys with y 0). */
    private static Set<Long> walk(int x, int z) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] {x, z});
        seen.add(Instance.key(x, 0, z));
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int[] side : SIDES) {
                int nx = at[0] + side[0];
                int nz = at[1] + side[1];
                if (Math.abs(nx) <= 120 && Math.abs(nz) <= 120 && PLAN.solid(nx, SkyHeistMap.FLOOR, nz)
                        && seen.add(Instance.key(nx, 0, nz))) {
                    queue.add(new int[] {nx, nz});
                }
            }
        }
        return seen;
    }

    @Test
    void theChestsStandFreeOnSolidGroundEachInItsOwnPlace() {
        BedwarsMap map = map();
        Set<Long> places = new HashSet<>();
        String[] tiers = {SkyHeistMap.CACHES, SkyHeistMap.STRONGBOXES, SkyHeistMap.MINT_CHESTS, SkyHeistMap.VAULT_CHESTS,
                SkyHeistMap.CORE};
        int[] counts = {36, 16, 8, 4, 1};
        for (int t = 0; t < tiers.length; t++) {
            List<MapPoint> chests = map.spawnChoices().get(tiers[t]);
            assertNotNull(chests, tiers[t]);
            assertEquals(counts[t], chests.size(), tiers[t] + ": the same in each quarter");
            for (MapPoint chest : chests) {
                int x = chest.blockX();
                int y = chest.blockY();
                int z = chest.blockZ();
                assertNull(PLAN.at(x, y, z), tiers[t] + ": free at " + chest);
                assertTrue(PLAN.solid(x, y - 1, z), tiers[t] + ": on solid ground at " + chest);
                assertTrue(places.add(Instance.key(x, y, z)), "one chest a place: " + chest);
            }
        }
        for (MapPoint chest : map.spawnChoices().get(SkyHeistMap.VAULT_CHESTS)) {
            assertTrue(Math.max(Math.abs(chest.blockX()), Math.abs(chest.blockZ())) < SkyHeistMap.VAULT_HALF, "in the vault");
        }
        MapPoint core = map.spawnChoices().get(SkyHeistMap.CORE).get(0);
        assertEquals(0, core.blockX());
        assertEquals(0, core.blockZ(), "the Sky Core in the middle of the vault");
        assertTrue(map.spawnChoices().get(SkyHeistMap.CACHES).size() >= SkyHeistMap.POD_COUNT, "a cache by each pod at least");
    }

    @Test
    void theGrandVaultIsShutByIronBarsOnlyThreeWideAndThreeHigh() {
        BedwarsMap map = map();
        List<MapPoint> doors = map.spawnChoices().get(SkyHeistMap.VAULT_DOORS);
        assertEquals(4 * 3 * SkyHeistMap.DOOR_HEIGHT, doors.size(), "four doors, three wide, three high");
        Set<Long> bars = new HashSet<>();
        for (MapPoint door : doors) {
            CtfMaps.Piece piece = PLAN.at(door.blockX(), door.blockY(), door.blockZ());
            assertNotNull(piece, "a door at " + door);
            assertEquals(Material.IRON_FENCE, piece.material, "iron bars the game opens: " + door);
            assertTrue(bars.add(Instance.key(door.blockX(), door.blockY(), door.blockZ())));
        }
        int half = SkyHeistMap.VAULT_HALF;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                boolean wall = Math.max(Math.abs(x), Math.abs(z)) == half;
                assertTrue(PLAN.solid(x, SkyHeistMap.FLOOR, z), "the floor of the vault");
                assertTrue(PLAN.solid(x, SkyHeistMap.VAULT_ROOF, z), "the roof of the vault");
                for (int y = SkyHeistMap.Y; y < SkyHeistMap.VAULT_ROOF; y++) {
                    CtfMaps.Piece piece = PLAN.at(x, y, z);
                    if (!wall) {
                        assertNull(piece, "room in the vault at " + x + " " + y + " " + z);
                    } else if (bars.contains(Instance.key(x, y, z))) {
                        assertEquals(Material.IRON_FENCE, piece.material);
                    } else {
                        assertNotNull(piece, "shut at " + x + " " + y + " " + z);
                        assertTrue(piece.material == Material.OBSIDIAN || piece.material == Material.GOLD_BLOCK,
                                "a wall that is not broken in a raid: " + piece.material);
                    }
                }
            }
        }
    }

    @Test
    void eightPadsEachWithAnIronBaseAndClearSkyForItsBeacon() {
        BedwarsMap map = map();
        List<MapPoint> beacons = map.spawnChoices().get(SkyHeistMap.BEACONS);
        assertEquals(8, beacons.size(), "on the axes and the diagonals");
        for (int i = 0; i < beacons.size(); i++) {
            MapPoint beacon = beacons.get(i);
            int x = beacon.blockX();
            int z = beacon.blockZ();
            assertEquals(SkyHeistMap.Y, beacon.blockY());
            double far = Math.hypot(x, z);
            assertTrue(far > 74 && far < 76, "each pad as far from the Mint: " + far);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    assertEquals(Material.IRON_BLOCK, PLAN.at(x + dx, SkyHeistMap.FLOOR, z + dz).material, "the base of " + beacon);
                }
            }
            for (int y = SkyHeistMap.Y; y <= SkyHeistMap.BUILD_LIMIT + 40; y++) {
                assertNull(PLAN.at(x, y, z), "clear sky over " + beacon + " at y " + y);
            }
            // the circle where one extracts: ground all over it, nothing standing in it but the beacon
            int reach = (int) SkyHeistMap.EXTRACT_RADIUS;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (SkyHeistGame.inCircle(dx, 0, dz)) {
                        assertTrue(PLAN.solid(x + dx, SkyHeistMap.FLOOR, z + dz), "ground in the circle of " + beacon);
                        for (int up = 0; up <= 2; up++) {
                            assertNull(PLAN.at(x + dx, SkyHeistMap.Y + up, z + dz), "open circle of " + beacon);
                        }
                    }
                }
            }
            for (MapPoint pod : spawns(map)) {
                assertTrue(Math.hypot(pod.x() - x, pod.z() - z) > SkyHeistMap.PAD_RADIUS + 10, "no pod by a pad");
            }
        }
    }

    private static List<MapPoint> spawns(BedwarsMap map) {
        List<MapPoint> spawns = new ArrayList<>();
        for (TeamColor color : map.completeTeams()) {
            spawns.add(map.team(color).spawn);
        }
        return spawns;
    }

    @Test
    void everyBlockStandsBetweenTheVoidAndTheBuildLimit() {
        for (long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            assertTrue(y > SkyHeistMap.VOID_Y && y <= SkyHeistMap.BUILD_LIMIT, "y " + y);
            assertTrue(Math.abs(Instance.xOf(key)) <= 100 && Math.abs(Instance.zOf(key)) <= 100, "within 100 blocks");
        }
        assertTrue(SkyHeistMap.SPECTATORS_Y > SkyHeistMap.BUILD_LIMIT, "the spectators over the map");
    }

    @Test
    void nothingFallsDecaysOrPopsOff() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            String where = piece.material + " at " + x + " " + y + " " + z;
            assertTrue(BLOCKS.contains(piece.material), "a block that stays: " + where);
            if (piece.material == Material.LEAVES) {
                assertTrue((piece.data & 4) != 0, "leaves that never decay: " + where);
            } else if (piece.material == Material.LADDER) {
                int[][] support = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
                int[] on = support[piece.data - 2];
                assertTrue(PLAN.solid(x + on[0], y, z + on[1]), "a ladder on a wall: " + where);
            } else if (piece.material == Material.SMOOTH_STAIRS) {
                assertTrue(PLAN.solid(x, y - 1, z), "stairs on something: " + where);
            }
        }
    }
}
