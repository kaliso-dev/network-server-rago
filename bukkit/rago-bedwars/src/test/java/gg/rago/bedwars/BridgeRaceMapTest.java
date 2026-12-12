package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class BridgeRaceMapTest {

    private static final CtfMaps.Plan PLAN = BridgeRaceMap.plan();
    private static final BridgeRaceMap.Isle[] ISLES = BridgeRaceMap.ISLES;

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(BridgeRaceMap.WORLD);
        BridgeRaceMap.layout(map);
        return map;
    }

    @Test
    void theMapHoldsEightPlayersAndOnlyItsModesPlayOnIt() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(8, map.completeTeams().size(), "a pad of the Gate for each of eight players");
        assertEquals(BridgeRaceMap.TEAMS.length, BridgeRaceMap.PAD_Z.length);
        assertTrue(MapStore.ownModesOnly(BridgeRaceMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragoskyway"), "whatever the case of its name");
        assertEquals(BridgeRaceMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(BridgeRaceMap.VOID_Y, map.voidY());
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no forge");
        List<MapPoint> checkpoints = map.spawnChoices().get(BridgeRaceMap.CHECKPOINTS);
        assertEquals(BridgeRaceMap.FINISH - 1, checkpoints.size(), "a checkpoint on each island between the Gate and the Summit");
        BedwarsMap back = BedwarsMap.fromYaml(BridgeRaceMap.WORLD, map.toYaml());
        assertEquals(checkpoints.size(), back.spawnChoices().get(BridgeRaceMap.CHECKPOINTS).size(), "kept in bedwars.yml");
        assertEquals(8, back.completeTeams().size());
    }

    @Test
    void theIslandsGoEastWithMoreAndMoreVoidBetweenThem() {
        assertEquals(ISLES.length - 1, BridgeRaceMap.GAPS.length);
        for (int i = 0; i + 1 < ISLES.length; i++) {
            BridgeRaceMap.Isle from = ISLES[i];
            BridgeRaceMap.Isle to = ISLES[i + 1];
            assertEquals(BridgeRaceMap.GAPS[i], to.west() - from.east() - 1, from.name + " to " + to.name);
            if (i > 0) {
                assertTrue(BridgeRaceMap.GAPS[i] > BridgeRaceMap.GAPS[i - 1], "a longer bridge each time");
            }
        }
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            String at = entry.getValue().material + " at " + x + " " + y + " " + z;
            boolean onAnIsland = false;
            for (BridgeRaceMap.Isle isle : ISLES) {
                onAnIsland |= x >= isle.west() && x <= isle.east();
            }
            assertTrue(onAnIsland, "nothing in the void between the islands: " + at);
            assertTrue(y > BridgeRaceMap.VOID_Y && y < BridgeRaceMap.BUILD_LIMIT, "between the void and the build limit: " + at);
        }
    }

    @Test
    void eachPlayerStartsOnTheirOwnPadOfTheGateLookingEast() {
        BedwarsMap map = map();
        BridgeRaceMap.Isle gate = ISLES[BridgeRaceMap.START];
        Set<Long> pads = new HashSet<>();
        for (TeamColor color : BridgeRaceMap.TEAMS) {
            MapPoint spawn = map.teams().get(color).spawn;
            int x = spawn.blockX();
            int y = spawn.blockY();
            int z = spawn.blockZ();
            assertEquals(gate.floor + 1, y, color + ": on the Gate");
            assertEquals(BridgeRaceMap.EAST, spawn.yaw(), color + ": looking east, to the course");
            assertEquals(BridgeRaceMap.START, BridgeRaceMap.isleAt(spawn.x(), spawn.y(), spawn.z()), color + ": on the Gate");
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    CtfMaps.Piece pad = PLAN.at(x + dx, gate.floor, z + dz);
                    assertNotNull(pad, color + ": a pad under the player");
                    assertEquals(Material.WOOL, pad.material, color + ": a pad of wool");
                    assertEquals((int) color.woolData(), pad.data, color + ": the pad of the player's colour");
                    assertTrue(pads.add(Instance.key(x + dx, gate.floor, z + dz)), color + ": a pad of its own");
                }
            }
            assertNull(PLAN.at(x, y, z), color + ": room to stand");
            assertNull(PLAN.at(x, y + 1, z), color + ": room for the head");
            assertTrue(x < BridgeRaceMap.LINE_X, color + ": behind the starting line");
            assertNull(map.teams().get(color).upgrades, "no upgrade");
        }
        for (int z = -gate.halfZ; z <= gate.halfZ; z++) {
            for (int x = BridgeRaceMap.LINE_X; x <= gate.east(); x++) {
                if (gate.holds(x, z)) {
                    assertNull(PLAN.at(x, gate.floor + 1, z), "nothing in the way to the east edge at " + x + " " + z);
                }
            }
        }
    }

    @Test
    void eachCheckpointHasRoomAndABeaconThatSeesTheSky() {
        BedwarsMap map = map();
        List<MapPoint> checkpoints = map.spawnChoices().get(BridgeRaceMap.CHECKPOINTS);
        for (int i = BridgeRaceMap.START + 1; i < BridgeRaceMap.FINISH; i++) {
            BridgeRaceMap.Isle isle = ISLES[i];
            MapPoint point = checkpoints.get(i - 1);
            assertEquals(BridgeRaceMap.checkpoint(i).x(), point.x(), isle.name);
            assertEquals(i, BridgeRaceMap.isleAt(point.x(), point.y(), point.z()), isle.name + ": on its island");
            for (int dx = -BridgeRaceMap.PAD_HALF; dx <= BridgeRaceMap.PAD_HALF; dx++) {
                for (int dz = -BridgeRaceMap.PAD_HALF; dz <= BridgeRaceMap.PAD_HALF; dz++) {
                    int x = point.blockX() + dx;
                    int z = point.blockZ() + dz;
                    assertTrue(PLAN.solid(x, isle.floor, z), isle.name + ": ground under the pad");
                    for (int y = isle.floor + 1; y <= isle.floor + BridgeRaceMap.PAD_ROOM; y++) {
                        assertNull(PLAN.at(x, y, z), isle.name + ": room on the pad at " + x + " " + y + " " + z);
                        assertTrue(BridgeRaceMap.onCheckpointPad(x, y, z), isle.name + ": no block on the pad");
                    }
                    assertFalse(BridgeRaceMap.onCheckpointPad(x, isle.floor + BridgeRaceMap.PAD_ROOM + 1, z),
                            isle.name + ": a bridge may pass over it");
                }
            }
            int bx = isle.x - BridgeRaceMap.BEACON_BACK;
            CtfMaps.Piece beacon = PLAN.at(bx, isle.floor, isle.z);
            assertNotNull(beacon, isle.name);
            assertEquals(Material.BEACON, beacon.material, isle.name + ": a beacon shows the checkpoint from afar");
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    assertEquals(Material.IRON_BLOCK, PLAN.at(bx + dx, isle.floor - 1, isle.z + dz).material, isle.name);
                }
            }
            for (int y = isle.floor + 1; y < 256; y++) {
                assertNull(PLAN.at(bx, y, isle.z), isle.name + ": its beam sees the sky");
                assertTrue(BridgeRaceMap.onCheckpointPad(bx, y, isle.z), isle.name + ": no block over the beacon");
            }
        }
        assertFalse(BridgeRaceMap.onCheckpointPad(ISLES[1].x + 2, ISLES[1].floor + 1, ISLES[1].z), "beside the pad: free");
        assertFalse(BridgeRaceMap.onCheckpointPad(ISLES[BridgeRaceMap.FINISH].x, ISLES[BridgeRaceMap.FINISH].floor + 1,
                ISLES[BridgeRaceMap.FINISH].z), "no checkpoint on the Summit");
    }

    @Test
    void theSummitIsTheFinishItsBeaconOnGold() {
        BridgeRaceMap.Isle summit = ISLES[BridgeRaceMap.FINISH];
        assertEquals(BridgeRaceMap.FINISH, BridgeRaceMap.isleAt(summit.x + 0.5, summit.floor + 1, summit.z + 0.5));
        assertEquals(BridgeRaceMap.FINISH, BridgeRaceMap.isleAt(summit.west() + 0.5, summit.floor + 1, summit.z + 0.5),
                "its west edge counts: the first foot on it");
        assertEquals(Material.BEACON, PLAN.at(summit.x, summit.floor, summit.z).material);
        assertEquals(Material.GOLD_BLOCK, PLAN.at(summit.x, summit.floor - 1, summit.z).material);
        for (int y = summit.floor + 1; y < 256; y++) {
            assertNull(PLAN.at(summit.x, y, summit.z), "its beam sees the sky");
        }
    }

    @Test
    void aPlayerIsOnAnIslandOnlyOverItsTop() {
        BridgeRaceMap.Isle grove = ISLES[1];
        double x = grove.x + 0.5;
        double z = grove.z + 0.5;
        assertEquals(1, BridgeRaceMap.isleAt(x, grove.floor + 1, z));
        assertEquals(1, BridgeRaceMap.isleAt(x, grove.floor + 1 + BridgeRaceMap.STANDING_ABOVE, z), "on their own wool over it");
        assertEquals(-1, BridgeRaceMap.isleAt(x, grove.floor + 2 + BridgeRaceMap.STANDING_ABOVE, z), "too high: over it");
        assertEquals(-1, BridgeRaceMap.isleAt(x, grove.floor - 2, z), "under its top: falling");
        assertEquals(-1, BridgeRaceMap.isleAt(grove.west() - 1.5, grove.floor + 1, z), "on the bridge before it");
        assertEquals(-1, BridgeRaceMap.isleAt(grove.x + 0.5, grove.floor + 1, grove.z + grove.halfZ + 1.5), "beside it");
        assertFalse(BridgeRaceMap.footprint(grove.halfX, grove.halfZ, grove.halfX, grove.halfZ), "its corners are round");
        assertTrue(BridgeRaceMap.footprint(grove.halfX, 0, grove.halfX, grove.halfZ));
    }

    @Test
    void nothingFallsDecaysOrPops() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            String at = " at " + x + " " + y + " " + z;
            CtfMaps.Piece piece = entry.getValue();
            CtfMaps.Piece under = PLAN.at(x, y - 1, z);
            switch (piece.material) {
                case LEAVES:
                    assertTrue((piece.data & 4) != 0, "leaves that never decay" + at);
                    break;
                case LONG_GRASS:
                case RED_ROSE:
                case YELLOW_FLOWER:
                    assertNotNull(under, "a plant on something" + at);
                    assertEquals(Material.GRASS, under.material, "a plant on grass" + at);
                    break;
                case SAND:
                case GRAVEL:
                case WATER:
                case STATIONARY_WATER:
                case LAVA:
                case STATIONARY_LAVA:
                    throw new AssertionError(piece.material + at + ": nothing that falls or flows");
                default:
                    break;
            }
        }
    }
}
