package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.AscentRun.Floor;
import gg.rago.practice.AscentRun.Kind;
import gg.rago.practice.AscentTower.Lane;
import gg.rago.practice.AscentTower.Piece;
import gg.rago.practice.AscentTower.Stage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * The RagoSpire of Ascent: in the world, nothing that falls, decays or pops; the stages of every
 * floor beside the spire, never in it; the lanes of a duo the same; every start on solid ground,
 * every goal there; those who watch in range.
 */
class AscentTowerTest {

    /** What falls, decays, flows, burns or needs a block beside it to stay. */
    private static final Set<Material> FORBIDDEN = EnumSet.of(Material.SAND, Material.GRAVEL, Material.ANVIL, Material.DRAGON_EGG,
            Material.LEAVES, Material.LEAVES_2, Material.VINE, Material.ICE, Material.SNOW, Material.FIRE, Material.WATER,
            Material.STATIONARY_WATER, Material.LAVA, Material.STATIONARY_LAVA, Material.TORCH, Material.REDSTONE_TORCH_ON,
            Material.LADDER, Material.SAPLING, Material.LONG_GRASS, Material.RED_ROSE, Material.YELLOW_FLOWER, Material.CACTUS,
            Material.SUGAR_CANE_BLOCK);

    private static Map<String, Piece> byPlace(List<Piece> pieces) {
        Map<String, Piece> at = new HashMap<>();
        for (Piece piece : pieces) {
            assertNull(at.put(key(piece.x, piece.y, piece.z), piece), "one block a place: " + key(piece.x, piece.y, piece.z));
        }
        return at;
    }

    private static String key(int x, int y, int z) {
        return x + " " + y + " " + z;
    }

    /** Every stage there can be: each drill at each tier, a few draws each, alone and two by two. */
    private static List<Object[]> stages() {
        List<Object[]> stages = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            for (int tier = 0; tier < AscentRun.FLOORS; tier++) {
                for (int draw = 0; draw < 3; draw++) {
                    Floor floor = AscentRun.floor(tier + 1, kind, tier, new Random(tier * 31 + draw));
                    for (int players = 1; players <= 2; players++) {
                        stages.add(new Object[] {floor, players, AscentTower.stage(floor, players)});
                    }
                }
            }
        }
        return stages;
    }

    @Test
    void theSpireIsInTheWorldAndNothingFallsOrPops() {
        List<Piece> spire = AscentTower.spire();
        Map<String, Piece> at = byPlace(spire);
        int top = Integer.MIN_VALUE;
        int bottom = Integer.MAX_VALUE;
        for (Piece piece : spire) {
            assertFalse(FORBIDDEN.contains(piece.type), piece.type + " at " + key(piece.x, piece.y, piece.z));
            int worldY = RagoPractice.ARENA_Y + 1 + piece.y;
            assertTrue(worldY >= 1 && worldY <= 255, "between the void and the build limit: " + worldY);
            assertTrue(Math.abs(piece.x) <= AscentTower.ISLAND && Math.abs(piece.z) <= AscentTower.ISLAND, "on the island's footprint");
            top = Math.max(top, piece.y);
            bottom = Math.min(bottom, piece.y);
        }
        assertEquals(AscentTower.crownY() + 4, top, "the lights of the pinnacles at the top");
        assertEquals(-(AscentTower.ISLAND + 1), bottom, "the tip of the island at the bottom");
        // the beacon: on three by three gold, its beam free to the sky
        int crown = AscentTower.crownY();
        assertEquals(Material.BEACON, at.get(key(0, crown + 1, 0)).type);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                assertEquals(Material.GOLD_BLOCK, at.get(key(x, crown, z)).type);
            }
        }
        for (int y = crown + 2; y < crown + 40; y++) {
            assertNull(at.get(key(0, y, 0)), "nothing over the beacon");
        }
        // a balcony at each floor from the second, none on the first (the island), the crown at the summit
        for (int floor = 2; floor <= AscentRun.FLOORS; floor++) {
            int h = AscentTower.height(floor);
            assertNotNull(at.get(key(AscentTower.BALCONY_END, h - 1, 0)), "the balcony of floor " + floor);
            assertEquals(Material.NETHER_FENCE, at.get(key(AscentTower.BALCONY_END, h, 0)).type, "its rail");
        }
        assertNull(at.get(key(AscentTower.BALCONY_END, AscentTower.height(1), 0)), "floor 1: the island");
        assertEquals(AscentTower.height(AscentTower.SUMMIT) - 1, crown);
    }

    @Test
    void everyClimberWaitsOnSolidGroundWithRoomOverTheirHead() {
        Map<String, Piece> at = byPlace(AscentTower.spire());
        for (int floor = 1; floor <= AscentRun.FLOORS; floor++) {
            for (int players = 1; players <= 2; players++) {
                for (int index = 0; index < players; index++) {
                    standsOn(at, AscentTower.landing(floor, index, players), "landing of floor " + floor);
                }
            }
        }
        for (int index = 0; index < 2; index++) {
            standsOn(at, AscentTower.summit(index), "the crown");
        }
        assertFalse(sameBlock(AscentTower.landing(4, 0, 2), AscentTower.landing(4, 1, 2)), "two places on a balcony");
        assertFalse(sameBlock(AscentTower.summit(0), AscentTower.summit(1)), "two places on the crown");
    }

    private static boolean sameBlock(double[] a, double[] b) {
        return Math.floor(a[0]) == Math.floor(b[0]) && Math.floor(a[2]) == Math.floor(b[2]);
    }

    private static void standsOn(Map<String, Piece> at, double[] place, String what) {
        int x = (int) Math.floor(place[0]);
        int y = (int) Math.floor(place[1]);
        int z = (int) Math.floor(place[2]);
        Piece under = at.get(key(x, y - 1, z));
        assertNotNull(under, what + ": ground under " + key(x, y, z));
        assertTrue(under.type.isSolid(), what + ": solid ground");
        assertNull(at.get(key(x, y, z)), what + ": room for the feet");
        assertNull(at.get(key(x, y + 1, z)), what + ": room for the head");
    }

    @Test
    void theStagesFloatBesideTheSpireNeverInIt() {
        Map<String, Piece> spire = byPlace(AscentTower.spire());
        for (Object[] each : stages()) {
            Floor floor = (Floor) each[0];
            Stage stage = (Stage) each[2];
            String what = floor.title() + " (" + floor.detail() + "), " + each[1] + " players";
            List<Piece> pieces = new ArrayList<>(stage.marks);
            pieces.addAll(stage.puts);
            byPlace(pieces);
            int h = AscentTower.height(floor.number);
            assertEquals(h, stage.height);
            for (Piece piece : pieces) {
                String place = what + ": " + key(piece.x, piece.y, piece.z);
                assertNull(spire.get(key(piece.x, piece.y, piece.z)), place + " is in the spire");
                assertFalse(FORBIDDEN.contains(piece.type), place + ": " + piece.type);
                assertTrue(piece.x >= AscentTower.STAGE_X, place + ": east of the balconies");
                assertTrue(piece.y >= stage.lowest && piece.y < h + AscentTower.STOREY - 1, place + ": under the next balcony");
                assertTrue(Math.hypot(piece.x, piece.z) < PracticeGames.SPECTATOR_RANGE, place + ": in the zone, in sight");
                int worldY = RagoPractice.ARENA_Y + 1 + piece.y;
                assertTrue(worldY >= 1 && worldY <= 255, place);
            }
            assertTrue(stage.fall < stage.lowest, what + ": a fall is under the whole stage");
            assertTrue(stage.fall >= stage.height - 2 * AscentTower.STOREY, what + ": a fall is caught within two storeys");
            assertEquals(Math.min(2, (int) each[1]), stage.lanes.size());
        }
    }

    @Test
    void theTwoLanesOfADuoAreTheSame() {
        for (Object[] each : stages()) {
            if ((int) each[1] != 2) {
                continue;
            }
            Floor floor = (Floor) each[0];
            Stage stage = (Stage) each[2];
            List<Piece> pieces = new ArrayList<>(stage.marks);
            pieces.addAll(stage.puts);
            Map<String, Piece> north = new HashMap<>();
            Map<String, Piece> south = new HashMap<>();
            for (Piece piece : pieces) {
                assertTrue(piece.z != 0, floor.title() + ": nothing between the lanes");
                if (piece.z < 0) {
                    north.put(key(piece.x, piece.y, piece.z + 2 * AscentTower.LANE), piece);
                } else {
                    south.put(key(piece.x, piece.y, piece.z), piece);
                }
            }
            assertEquals(north.keySet(), south.keySet(), floor.title() + " (" + floor.detail() + "): the same blocks");
            for (Map.Entry<String, Piece> entry : north.entrySet()) {
                Piece other = south.get(entry.getKey());
                assertEquals(entry.getValue().type, other.type, floor.title() + " " + entry.getKey());
                assertEquals(entry.getValue().data, other.data, floor.title() + " " + entry.getKey());
            }
            Lane a = stage.lanes.get(0);
            Lane b = stage.lanes.get(1);
            assertEquals(a.start[0], b.start[0], 1e-9, "side by side");
            assertEquals(a.start[1], b.start[1], 1e-9);
            assertEquals(2 * AscentTower.LANE, b.start[2] - a.start[2], 1e-9);
            assertEquals(a.start[3], b.start[3], 1e-9, "looking the same way");
        }
    }

    @Test
    void everyStartIsOnSolidGroundAndEveryGoalIsThere() {
        for (Object[] each : stages()) {
            Floor floor = (Floor) each[0];
            Stage stage = (Stage) each[2];
            List<Piece> pieces = new ArrayList<>(stage.marks);
            pieces.addAll(stage.puts);
            Map<String, Piece> at = byPlace(pieces);
            String what = floor.title() + " (" + floor.detail() + ")";
            for (Lane lane : stage.lanes) {
                standsOn(at, lane.start, what + ": the start");
                assertEquals(stage.height, lane.start[1], 1e-9, what + ": the start at the height of the floor");
                if (lane.goal != null) {
                    int gold = 0;
                    for (int x = lane.goal[0]; x <= lane.goal[3]; x++) {
                        for (int z = lane.goal[2]; z <= lane.goal[5]; z++) {
                            Piece under = at.get(key(x, lane.goal[1] - 1, z));
                            assertNotNull(under, what + ": the goal's pad under " + key(x, lane.goal[1], z));
                            gold += under.type == Material.GOLD_BLOCK ? 1 : 0;
                        }
                    }
                    assertTrue(gold > 0, what + ": a gold pad to reach");
                    assertFalse(Ascent.inBox(lane.goal, (int) Math.floor(lane.start[0]), (int) lane.start[1],
                            (int) Math.floor(lane.start[2])), what + ": not done at the start");
                }
                switch (floor.kind) {
                    case BRIDGE:
                    case EXTEND:
                    case FIREBALL:
                        assertNotNull(lane.goal, what + ": a gold pad at the end");
                        break;
                    case CLUTCH:
                        assertNull(lane.goal);
                        assertEquals(90.0, lane.start[3], 1e-9, "looking back at the spire, thrown east (its back)");
                        break;
                    case DUEL:
                        assertNull(lane.place, "no block on a sumo");
                        int bx = (int) Math.floor(lane.botStart[0]);
                        int bz = (int) Math.floor(lane.botStart[1]);
                        assertNotNull(at.get(key(bx, stage.height - 1, bz)), what + ": RagoBot on the platform");
                        assertTrue(Math.hypot(lane.botStart[0] - lane.start[0], lane.botStart[1] - lane.start[2]) >= 4,
                                "apart at the start");
                        break;
                    case BLOCK_IN:
                    case BED_DEFENSE:
                        Piece foot = at.get(key(lane.bed[0], lane.bed[1], lane.bed[2]));
                        Piece head = at.get(key(lane.bed[0] + lane.bed[3], lane.bed[1], lane.bed[2] + lane.bed[4]));
                        assertEquals(Material.BED_BLOCK, foot.type, what + ": the bed's foot");
                        assertEquals(Material.BED_BLOCK, head.type, what + ": its head");
                        assertEquals(foot.data | 8, head.data, "the two halves of one bed");
                        assertTrue(stage.puts.contains(foot) && stage.puts.contains(head), "a bed that can be broken");
                        assertNotNull(at.get(key(lane.bed[0], lane.bed[1] - 1, lane.bed[2])), "on the island");
                        break;
                    case BLOCK_METHOD:
                        int[] o = lane.frame;
                        assertEquals(stage.height, o[1]);
                        assertNotNull(at.get(key(o[0], o[1] - 1, o[2])), what + ": the climber on the island");
                        double[] botStart = new PatternBot(BlockPatterns.TECHNIQUES[floor.technique]).start();
                        assertNotNull(at.get(key(o[0] + (int) Math.floor(botStart[0]), o[1] - 1, o[2] + (int) Math.floor(botStart[1]))),
                                what + ": RagoBot on the island");
                        for (int[] b : BlockPatterns.TECHNIQUES[floor.technique].blocks) {
                            assertTrue(Ascent.inBox(lane.place, o[0] + PatternBot.arenaX(b[0]), o[1] + b[1], o[2] + b[2]),
                                    what + ": each block of the technique can be placed");
                        }
                        break;
                    default:
                        break;
                }
                if (floor.kind == Kind.BED_DEFENSE) {
                    assertEquals(floor.bridges, lane.rushes.size(), what + ": a route on each bridge");
                    for (double[][] route : lane.rushes) {
                        for (double[] point : route) {
                            assertNotNull(at.get(key((int) Math.floor(point[0]), stage.height - 1, (int) Math.floor(point[1]))),
                                    what + ": RagoBot's route on solid ground");
                        }
                    }
                }
                if (floor.kind == Kind.EXTEND) {
                    assertEquals(floor.gaps.length, lane.limits.size());
                }
            }
        }
    }

    @Test
    void thoseWhoWatchSeeTheFloorFromInRange() {
        for (int floor = 1; floor <= AscentRun.FLOORS; floor++) {
            double[] view = AscentTower.view(AscentTower.height(floor));
            assertTrue(Math.hypot(view[0], view[2]) < PracticeGames.SPECTATOR_RANGE, "in the range of those who watch");
            assertTrue(view[2] < -2 * AscentTower.LANE, "north of both lanes");
            assertEquals(0.0, view[3], 1e-9, "looking south");
            int worldY = RagoPractice.ARENA_Y + 1 + (int) view[1];
            assertTrue(worldY < 255);
        }
        assertEquals("RagoSpire", AscentTower.NAME, "Rago's own map");
        assertTrue(Arrays.asList(AscentTower.laneZ(0, 2), AscentTower.laneZ(1, 2)).containsAll(Arrays.asList(-AscentTower.LANE,
                AscentTower.LANE)));
        assertEquals(0, AscentTower.laneZ(0, 1));
    }
}
