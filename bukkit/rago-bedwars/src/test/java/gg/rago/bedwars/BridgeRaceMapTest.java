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

    private static boolean stairs(CtfMaps.Piece piece) {
        return piece != null && piece.material.name().endsWith("_STAIRS");
    }

    @Test
    void theMapHoldsEightPlayersAndOnlyItsModesPlayOnIt() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(8, map.completeTeams().size(), "a colour for each of eight players");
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
        for (int i = 0; i < BridgeRaceMap.TEAMS.length; i++) {
            MapPoint spawn = map.teams().get(BridgeRaceMap.TEAMS[i]).spawn;
            assertEquals(BridgeRaceMap.startSlot(i, BridgeRaceMap.TEAMS.length).z(), spawn.z(), "the slots of eight players");
            assertNull(map.teams().get(BridgeRaceMap.TEAMS[i]).upgrades, "no upgrade");
        }
    }

    @Test
    void theIslandsGoEastWithMoreAndMoreVoidBetweenThemAndOnlyTheSpansInIt() {
        assertEquals(ISLES.length - 1, BridgeRaceMap.GAPS.length);
        for (int i = 0; i + 1 < ISLES.length; i++) {
            BridgeRaceMap.Isle from = ISLES[i];
            BridgeRaceMap.Isle to = ISLES[i + 1];
            assertEquals(BridgeRaceMap.GAPS[i], to.west() - from.east() - 1, from.name + " to " + to.name);
            if (i > 0) {
                assertTrue(BridgeRaceMap.GAPS[i] > BridgeRaceMap.GAPS[i - 1], "a longer bridge each time");
            }
        }
        Set<Long> stones = new HashSet<>();
        for (BridgeRaceMap.Span span : BridgeRaceMap.SPANS) {
            for (int[] stone : span.stones) {
                for (int x = span.start() + stone[0]; x <= span.start() + stone[1]; x++) {
                    stones.add(Instance.key(x, stone[2], span.z));
                    stones.add(Instance.key(x, stone[2] - 1, span.z));
                }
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
            assertTrue(onAnIsland || stones.contains(entry.getKey()), "nothing in the void but the stones of the spans: " + at);
            assertFalse(x > ISLES[BridgeRaceMap.START].east() && x < ISLES[BridgeRaceMap.START + 1].west(),
                    "nothing at all over the first gap: the start is a straight race for everyone: " + at);
            assertTrue(y > BridgeRaceMap.VOID_Y && y < BridgeRaceMap.BUILD_LIMIT, "between the void and the build limit: " + at);
        }
    }

    /** Abel, 13/12: « selon le nombre de joueur il faut que les joerus spawn a coté pour pas avoir d'advantage ». */
    @Test
    void everyNumberOfPlayersStartsSideBySideCentredAndAsFarFromTheGrove() {
        BridgeRaceMap.Isle gate = ISLES[BridgeRaceMap.START];
        BridgeRaceMap.Isle grove = ISLES[BridgeRaceMap.START + 1];
        assertEquals(gate.floor, grove.floor, "the Grove as high as the Gate: no climb for anyone");
        for (int count = 1; count <= BridgeRaceMap.TEAMS.length; count++) {
            Set<Integer> taken = new HashSet<>();
            int sum = 0;
            for (int i = 0; i < count; i++) {
                String who = "player " + (i + 1) + " of " + count;
                MapPoint slot = BridgeRaceMap.startSlot(i, count);
                int x = slot.blockX();
                int y = slot.blockY();
                int z = slot.blockZ();
                assertTrue(taken.add(z), who + ": a slot of their own");
                sum += z;
                if (i > 0) {
                    assertEquals(BridgeRaceMap.SLOT_SPACING, z - BridgeRaceMap.startSlot(i - 1, count).blockZ(),
                            who + ": right beside the one before, no gap between them");
                }
                assertEquals(BridgeRaceMap.START_X, x, who + ": on the line of the slots, as far back as the others");
                assertEquals(gate.floor + 1, y, who + ": on the Gate");
                assertEquals(BridgeRaceMap.EAST, slot.yaw(), who + ": looking east, to the course");
                assertEquals(BridgeRaceMap.START, BridgeRaceMap.isleAt(slot.x(), slot.y(), slot.z()), who + ": on the Gate");
                assertEquals(Material.QUARTZ_BLOCK, PLAN.at(x, gate.floor, z).material, who + ": on the mark of a slot");
                assertTrue(x < BridgeRaceMap.LINE_X, who + ": behind the starting line");
                // the same straight lane for everyone: over the Gate, 10 blocks of void, onto the Grove, nothing in the way
                for (int lane = x; lane <= gate.east(); lane++) {
                    assertTrue(gate.holds(lane, z), who + ": the Gate under their lane at " + lane);
                    assertNull(PLAN.at(lane, y, z), who + ": nothing in the way at " + lane);
                    assertNull(PLAN.at(lane, y + 1, z), who + ": nothing in the way at " + lane);
                }
                assertTrue(grove.holds(grove.west(), z), who + ": the Grove straight ahead of them");
                assertNull(PLAN.at(grove.west(), y, z), who + ": room to land on the Grove");
                assertNull(PLAN.at(grove.west(), y + 1, z), who + ": room to land on the Grove");
                assertEquals(BridgeRaceMap.GAPS[0], grove.west() - gate.east() - 1, who + ": the same void to bridge");
            }
            assertEquals(0, sum, count + " players: centred on the middle of the Gate, as many on each side");
        }
        assertEquals(BridgeRaceMap.slotZ(0, 2), -BridgeRaceMap.slotZ(1, 2), "two players: side by side in the middle");
        assertEquals(0, BridgeRaceMap.slotZ(0, 1), "one (forced): in the middle");
    }

    @Test
    void everyIslandIsReachableWithTheWoolOfTheKit() {
        assertTrue(BridgeRaceMap.LEAST_WOOL <= BedwarsSettings.BridgeRaceRules.DEFAULT.wool);
        for (int i = 0; i + 1 < ISLES.length; i++) {
            BridgeRaceMap.Isle from = ISLES[i];
            BridgeRaceMap.Isle to = ISLES[i + 1];
            int straight = BridgeRaceMap.GAPS[i] + Math.max(0, to.floor - from.floor);
            assertTrue(straight <= BridgeRaceMap.LEAST_WOOL, from.name + " to " + to.name + ": " + straight
                    + " blocks of wool at most, the least of the kit is " + BridgeRaceMap.LEAST_WOOL);
            int lanes = 0;
            for (int z = -40; z <= 40; z++) {
                if (from.holds(from.east(), z) && to.holds(to.west(), z)) {
                    lanes++;
                }
            }
            assertTrue(lanes >= 10, from.name + " to " + to.name + ": many straight lanes east, room to dodge (" + lanes + ")");
        }
    }

    /** Abel, 13/12: « desp ossiblité au joueur de se boost avec les block ». */
    @Test
    void theHighRoadsClimbToTheTopOfTheNextIslandStepByStep() {
        int climbs = 0;
        for (int i = BridgeRaceMap.START + 1; i + 1 < ISLES.length; i++) {
            if (ISLES[i + 1].floor > ISLES[i].floor) {
                climbs++;
            }
        }
        assertEquals(climbs, BridgeRaceMap.HIGH_ROADS.length, "a high road on each checkpoint whose next island is higher");
        for (BridgeRaceMap.HighRoad road : BridgeRaceMap.HIGH_ROADS) {
            BridgeRaceMap.Isle isle = ISLES[road.isle];
            BridgeRaceMap.Isle next = ISLES[road.isle + 1];
            assertTrue(road.rise() > 0, road.name + ": the next island is higher");
            assertFalse(road.name.isEmpty());
            for (int z = road.z0; z <= road.z1; z++) {
                for (int k = 1; k < road.rise(); k++) {
                    int x = road.firstStep() + k - 1;
                    assertTrue(isle.holds(x, z), road.name + ": its steps on the island");
                    assertTrue(stairs(PLAN.at(x, isle.floor + k, z)), road.name + ": a stair a block higher each block east at "
                            + x + " " + (isle.floor + k) + " " + z);
                    assertNull(PLAN.at(x, isle.floor + k + 1, z), road.name + ": room to walk up");
                    assertNull(PLAN.at(x, isle.floor + k + 2, z), road.name + ": room to walk up");
                }
                for (int x = road.deckWest(); x <= isle.east(); x++) {
                    assertEquals(road.top, PLAN.at(x, next.floor, z).material, road.name + ": its deck as high as " + next.name);
                    assertNull(PLAN.at(x, next.floor + 1, z), road.name + ": room on the deck");
                    assertNull(PLAN.at(x, next.floor + 2, z), road.name + ": room on the deck");
                }
                assertTrue(next.holds(next.west(), z), road.name + ": " + next.name + " straight ahead of its deck");
                for (int x = isle.east() + 1; x < next.west(); x++) {
                    assertNull(PLAN.at(x, next.floor, z), road.name + ": a flat bridge from its deck, nothing in the way");
                    assertNull(PLAN.at(x, next.floor + 1, z), road.name + ": a flat bridge from its deck, nothing in the way");
                }
                for (int y = isle.floor + 1; y <= isle.floor + 2; y++) {
                    assertFalse(PLAN.solid(isle.east() - 1, y, z), road.name + ": the lane under its deck stays open");
                }
            }
        }
    }

    /** Abel, 13/12: « prendre des raccourci » (and « esquiver les autres joueur »: off the straight way). */
    @Test
    void theSpansAreShortcutsShorterAndRiskierThanTheStraightBridge() {
        assertEquals(BridgeRaceMap.GAPS.length - 1, BridgeRaceMap.SPANS.length, "a span over each gap but the first");
        for (BridgeRaceMap.Span span : BridgeRaceMap.SPANS) {
            BridgeRaceMap.Isle from = ISLES[span.gap];
            BridgeRaceMap.Isle to = ISLES[span.gap + 1];
            assertTrue(span.gap > BridgeRaceMap.START, span.name + ": not over the first gap");
            assertTrue(from.holds(from.east(), span.z) && to.holds(to.west(), span.z), span.name + ": from edge to edge");
            int height = from.floor;
            int end = -1;
            int wool = 0;
            for (int[] stone : span.stones) {
                int hole = stone[0] - end - 1;
                assertTrue(hole >= 2 && hole <= 3, span.name + ": a hole of 2 or 3 blocks before each stone, a jump (" + hole + ")");
                assertTrue(stone[2] - height <= 1, span.name + ": never more than a block up at a jump");
                assertTrue(stone[1] >= stone[0] && stone[1] - stone[0] <= 1, span.name + ": stones of 1 or 2 blocks");
                wool += hole;
                height = stone[2];
                end = stone[1];
                for (int x = span.start() + stone[0]; x <= span.start() + stone[1]; x++) {
                    assertTrue(PLAN.solid(x, stone[2], span.z), span.name + ": a stone at " + x);
                    assertNull(PLAN.at(x, stone[2] + 1, span.z), span.name + ": room to land");
                    assertNull(PLAN.at(x, stone[2] + 2, span.z), span.name + ": room to land");
                    for (int y = stone[2] - 1; y <= stone[2]; y++) {
                        assertNull(PLAN.at(x, y, span.z - 1), span.name + ": one block wide, nothing on its sides");
                        assertNull(PLAN.at(x, y, span.z + 1), span.name + ": one block wide, nothing on its sides");
                    }
                }
            }
            int last = BridgeRaceMap.GAPS[span.gap] - end - 1;
            assertTrue(last >= 2 && last <= 3, span.name + ": a jump onto " + to.name);
            assertTrue(to.floor - height <= 1, span.name + ": onto " + to.name + " a block up at most");
            wool += last;
            int straight = BridgeRaceMap.GAPS[span.gap] + Math.max(0, to.floor - from.floor);
            assertTrue(wool < straight, span.name + ": shorter, " + wool + " blocks to fill its holes against " + straight);
        }
    }

    /** Abel, 13/12: « pourquoi pas rajouter des item a voir ». */
    @Test
    void thePerchesGiveAnItemUpTheirStepsOffTheStraightWay() {
        assertEquals(BridgeRaceMap.FINISH - 1, BridgeRaceMap.PERCHES.length, "a perch on each checkpoint");
        for (int index = 0; index < BridgeRaceMap.PERCHES.length; index++) {
            BridgeRaceMap.Perch perch = BridgeRaceMap.PERCHES[index];
            BridgeRaceMap.Isle isle = ISLES[perch.isle];
            int top = perch.top();
            assertEquals(index + 1, perch.isle, perch.name + ": on its checkpoint");
            assertTrue(BridgeRaceMap.FIREBALL.equals(perch.item) || BridgeRaceMap.BRIDGE_EGG.equals(perch.item),
                    perch.name + ": an item of the server as it is (a Fireball, a Bridge Egg)");
            assertEquals(Material.EMERALD_BLOCK, PLAN.at(perch.x, top, perch.z).material, perch.name + ": its block of emerald");
            for (int y = top + 1; y <= top + BridgeRaceMap.BONUS_ROOM; y++) {
                assertNull(PLAN.at(perch.x, y, perch.z), perch.name + ": room to stand on it");
                assertTrue(BridgeRaceMap.overAPerch(perch.x, y, perch.z), perch.name + ": no block on it");
            }
            assertFalse(BridgeRaceMap.overAPerch(perch.x, top + BridgeRaceMap.BONUS_ROOM + 1, perch.z), perch.name);
            assertFalse(BridgeRaceMap.overAPerch(perch.x + 1, top + 1, perch.z), perch.name + ": beside it, free");
            assertEquals(index, BridgeRaceMap.perchAt(perch.x, top + 1, perch.z), perch.name + ": standing on it");
            assertEquals(-1, BridgeRaceMap.perchAt(perch.x + 1, top + 1, perch.z), perch.name + ": beside it, nothing");
            assertEquals(perch.isle, BridgeRaceMap.isleAt(perch.x + 0.5, top + 1, perch.z + 0.5), perch.name
                    + ": up there, still on " + isle.name);
            assertTrue(Math.abs(perch.z - isle.z) >= 5, perch.name + ": off the straight way of the checkpoint, a detour");
            assertFalse(BridgeRaceMap.onCheckpointPad(perch.x, top + 1, perch.z));
            for (int k = 1; k < perch.height; k++) {
                int x = perch.x - 1 - perch.height + k;
                assertTrue(isle.holds(x, perch.z), perch.name + ": its steps on the island");
                assertTrue(stairs(PLAN.at(x, isle.floor + k, perch.z)), perch.name + ": a step a block higher each block east");
                assertNull(PLAN.at(x, isle.floor + k + 1, perch.z), perch.name + ": room to walk up");
                assertNull(PLAN.at(x, isle.floor + k + 2, perch.z), perch.name + ": room to walk up");
            }
            assertEquals(top, isle.floor + perch.height);
            assertTrue(PLAN.solid(perch.x - 1, top, perch.z), perch.name + ": its top a block over its last step");
            assertTrue(top + BridgeRaceMap.BONUS_ROOM < BridgeRaceMap.BUILD_LIMIT, perch.name + ": under the build limit");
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
        assertEquals(1, BridgeRaceMap.isleAt(x, grove.floor + 1 + grove.above, z), "on their own wool over its perch");
        assertEquals(-1, BridgeRaceMap.isleAt(x, grove.floor + 2 + grove.above, z), "too high: over it");
        assertEquals(-1, BridgeRaceMap.isleAt(x, grove.floor - 2, z), "under its top: falling");
        assertEquals(-1, BridgeRaceMap.isleAt(grove.west() - 1.5, grove.floor + 1, z), "on the bridge before it");
        assertEquals(-1, BridgeRaceMap.isleAt(grove.x + 0.5, grove.floor + 1, grove.z + grove.halfZ + 1.5), "beside it");
        assertFalse(BridgeRaceMap.footprint(grove.halfX, grove.halfZ, grove.halfX, grove.halfZ), "its corners are round");
        assertTrue(BridgeRaceMap.footprint(grove.halfX, 0, grove.halfX, grove.halfZ));
        for (BridgeRaceMap.Span span : BridgeRaceMap.SPANS) {
            int[] stone = span.stones[0];
            assertEquals(-1, BridgeRaceMap.isleAt(span.start() + stone[0] + 0.5, stone[2] + 1, span.z + 0.5),
                    span.name + ": over the void, on no island");
        }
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
