package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.GhostCourse.Gate;
import gg.rago.practice.GhostCourse.Island;
import gg.rago.practice.GhostCourse.Piece;
import gg.rago.practice.GhostCourse.Step;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** Ghost Ranked: the courses of the plugin, their two lanes, fair and playable. */
class GhostCourseTest {

    /** Blocks that fall, melt, burn, decay or break by themselves: none in a course. */
    private static final Set<Material> UNSTABLE = EnumSet.of(Material.SAND, Material.GRAVEL, Material.ICE, Material.SNOW,
            Material.LEAVES, Material.LEAVES_2, Material.TORCH, Material.WATER, Material.STATIONARY_WATER, Material.LAVA,
            Material.STATIONARY_LAVA, Material.VINE, Material.FIRE, Material.ANVIL, Material.CACTUS, Material.SUGAR_CANE_BLOCK,
            Material.DRAGON_EGG, Material.REDSTONE_TORCH_ON, Material.REDSTONE_TORCH_OFF, Material.CARPET);

    private static Map<Long, Piece> solid(GhostCourse course) {
        Map<Long, Piece> solid = new HashMap<>();
        for (Piece piece : course.pieces) {
            solid.put(key(piece.x, piece.y, piece.z), piece);
        }
        return solid;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 4096) << 32) | ((long) (y + 2048) << 16) | (z + 32768);
    }

    @Test
    void fourCoursesOfTheirOwnWithTheirOwnShapes() {
        assertEquals(4, GhostCourse.ALL.size());
        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        Set<Integer> versions = new HashSet<>();
        for (GhostCourse course : GhostCourse.ALL) {
            assertTrue(ids.add(course.id), course.id);
            assertTrue(names.add(course.name), course.name);
            assertTrue(versions.add(course.version), course.id + ": a version of its own");
            assertSame(course, GhostCourse.of(course.id));
            assertTrue(course.id.matches("[a-z]+"), "a board key: " + course.id);
        }
        assertNull(GhostCourse.of("nope"));
        for (int slot = 0; slot < 10; slot++) {
            assertSame(GhostCourse.ALL.get(slot % 4), GhostCourse.ofSlot(slot));
        }
    }

    @Test
    void theLanesAreMirrorsOfEachOtherAcrossTheMiddle() {
        for (int z = -20; z <= 20; z++) {
            assertEquals(-1, GhostCourse.blockZ(0, z) + GhostCourse.blockZ(1, z), "block " + z);
            assertEquals(0, GhostCourse.pointZ(0, z + 0.25) + GhostCourse.pointZ(1, z + 0.25), 1e-9, "point " + z);
            assertEquals(z + 0.25, GhostCourse.laneZ(GhostCourse.pointZ(0, z + 0.25)), 1e-9);
        }
        assertEquals(-GhostCourse.LANE, GhostCourse.blockZ(0, 0));
        // along the course stays along the course, toward one side turns to the other
        assertEquals(-90f, GhostCourse.yaw(0, -90f), 1e-4);
        assertEquals(270f, GhostCourse.yaw(1, -90f), 1e-4);
        assertEquals(180f, GhostCourse.yaw(1, 0f), 1e-4);
        assertEquals(0f, GhostCourse.yaw(1, 180f), 1e-4);
        assertEquals(3, GhostCourse.data(1, Material.QUARTZ_STAIRS, 2));
        assertEquals(6, GhostCourse.data(1, Material.QUARTZ_STAIRS, 7));
        assertEquals(1, GhostCourse.data(1, Material.QUARTZ_STAIRS, 1));
        assertEquals(2, GhostCourse.data(0, Material.QUARTZ_STAIRS, 2));
        assertEquals(2, GhostCourse.data(1, Material.STAINED_CLAY, 2), "only stairs turn");
    }

    @Test
    void theLanesStayApartAndTheRacerNeverBuildsTowardTheGhost() {
        for (GhostCourse course : GhostCourse.ALL) {
            for (Piece piece : course.pieces) {
                assertTrue(piece.z >= GhostCourse.OUTSIDE && piece.z <= GhostCourse.INSIDE,
                        course.id + ": a block out of its lane at z " + piece.z);
            }
        }
        // the racer's last block toward the middle, and the ghost's course or blocks: void between
        int racerInside = GhostCourse.blockZ(0, GhostCourse.BUILD_IN);
        int ghostInside = GhostCourse.blockZ(1, GhostCourse.BUILD_IN);
        assertTrue(ghostInside - racerInside >= 10, "the racer's blocks and the ghost's: " + racerInside + ", " + ghostInside);
        assertTrue(GhostCourse.INSIDE < GhostCourse.BUILD_IN);
        for (GhostCourse course : GhostCourse.ALL) {
            // the ghost's lane, in the coordinates of the racer's
            for (int z = GhostCourse.OUTSIDE; z <= GhostCourse.INSIDE; z++) {
                int seen = (int) Math.floor(GhostCourse.laneZ(GhostCourse.blockZ(1, z)));
                for (int x = course.minX; x <= course.maxX; x += 7) {
                    assertFalse(course.mayBuild(x, course.start().top, seen), course.id + ": a block in the ghost's lane");
                }
            }
        }
    }

    @Test
    void aZoneHoldsItsCourseWithVoidAroundAndRoomUnderAndAbove() {
        for (GhostCourse course : GhostCourse.ALL) {
            int length = course.maxX - course.minX + 1;
            assertTrue(length <= GhostCourse.MAX_LENGTH, course.id + ": " + length + " blocks long");
            assertTrue(GhostCourse.SPACING - length >= 50, course.id + ": void between two zones");
            assertTrue(Math.abs(course.minX + course.maxX) <= 1, course.id + ": centred on its zone");
            int lowest = Integer.MAX_VALUE;
            int highest = Integer.MIN_VALUE;
            for (Piece piece : course.pieces) {
                lowest = Math.min(lowest, piece.y);
                highest = Math.max(highest, piece.y);
                assertFalse(UNSTABLE.contains(piece.type), course.id + ": " + piece.type + " falls or decays");
                assertTrue(piece.type.isBlock() && piece.type != Material.AIR, course.id + ": " + piece.type);
            }
            int floor = RagoPractice.ARENA_Y;
            assertTrue(floor + course.lowTop - GhostCourse.BUILD_BELOW - GhostCourse.FALL_BELOW > 5,
                    course.id + ": the falls and the lowest blocks above the void of the world");
            assertTrue(floor + lowest > 5, course.id);
            assertTrue(floor + Math.max(highest, course.highTop + GhostCourse.BUILD_ABOVE) + 3 < 256,
                    course.id + ": under the build limit");
            assertTrue(course.lowTop >= 0 && course.highTop - course.lowTop <= 12, course.id);
        }
    }

    @Test
    void islandsFollowEachOtherOverTheVoidAndEveryGapIsABridgeOfThePracticeMaps() {
        for (GhostCourse course : GhostCourse.ALL) {
            List<Island> islands = course.islands;
            assertTrue(islands.size() >= 5 && islands.size() <= 9, course.id + ": " + islands.size() + " islands");
            for (int i = 0; i < islands.size(); i++) {
                assertEquals(i, islands.get(i).index);
                if (i > 0) {
                    assertTrue(islands.get(i).minX > islands.get(i - 1).maxX + 4, course.id + ": island " + i + " after the one before");
                }
            }
            int bridges = 0;
            List<Step> route = course.route;
            for (int i = 1; i < route.size(); i++) {
                Step a = route.get(i - 1);
                Step b = route.get(i);
                assertTrue(b.x > a.x, course.id + ": the route goes along the course");
                if (!b.bridged) {
                    assertEquals(a.y, b.y, 1e-9, course.id + ": no climb without blocks");
                    assertEquals(a.z, b.z, 1e-9, course.id + ": straight on the islands and the planks");
                    continue;
                }
                bridges++;
                double voidBlocks = b.x - a.x - 1;
                assertTrue(voidBlocks >= 5 && voidBlocks <= 14, course.id + ": a gap of " + voidBlocks);
                assertTrue(b.y - a.y >= 0 && b.y - a.y <= 3, course.id + ": a rise of " + (b.y - a.y));
                assertTrue(Math.abs(b.z - a.z) <= 5, course.id + ": across " + (b.z - a.z));
            }
            assertEquals(islands.size() - 1, bridges, course.id + ": one bridge to each island");
            assertTrue(course.start().holds(route.get(0).x, route.get(0).y, route.get(0).z));
            Step end = route.get(route.size() - 1);
            assertTrue(course.finished(end.x, end.y, end.z), course.id + ": the route ends on the finish");
            assertTrue(course.floorTicks() > 100, course.id + ": " + course.floorTicks());
        }
    }

    @Test
    void theStartAndTheFinishAreSquaresOfSevenTheIslandsOfFive() {
        for (GhostCourse course : GhostCourse.ALL) {
            Island start = course.start();
            Island finish = course.finish();
            assertEquals(6, start.maxX - start.minX);
            assertEquals(6, start.maxZ - start.minZ);
            assertEquals(6, finish.maxX - finish.minX);
            assertEquals(6, finish.maxZ - finish.minZ);
            for (int i = 1; i < course.islands.size() - 1; i++) {
                Island island = course.islands.get(i);
                assertEquals(4, island.maxX - island.minX, course.id + " " + i);
                assertEquals(4, island.maxZ - island.minZ, course.id + " " + i);
            }
        }
    }

    @Test
    void everySpawnIsOnItsIslandWithRoomAboveAndAFloorUnder() {
        for (GhostCourse course : GhostCourse.ALL) {
            Map<Long, Piece> solid = solid(course);
            for (Island island : course.islands) {
                double[] spawn = course.spawnOf(island.index);
                assertEquals(-90, spawn[3], 1e-9, "looking along the course");
                assertTrue(island.holds(spawn[0], spawn[1], spawn[2]), course.id + " " + island.index);
                assertEquals(island.index, course.islandAt(spawn[0], spawn[1], spawn[2]));
                int bx = (int) Math.floor(spawn[0]);
                int by = (int) Math.floor(spawn[1]);
                int bz = (int) Math.floor(spawn[2]);
                assertNotNull(solid.get(key(bx, by - 1, bz)), course.id + " " + island.index + ": a floor under the spawn");
                for (int dy = 0; dy <= 2; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            assertNull(solid.get(key(bx + dx, by + dy, bz + dz)), course.id + " " + island.index + ": room at the spawn");
                        }
                    }
                }
                assertTrue(course.fallY(island.index) <= island.top - GhostCourse.FALL_BELOW);
                assertTrue(course.mayBuild(bx + 3, island.top, bz), "blocks go on from the island");
            }
            assertEquals(-1, course.islandAt(course.start().minX - 3, course.start().top + 1, course.start().centreZ()));
            assertEquals(course.spawnOf(0)[0], course.spawnOf(-5)[0], 1e-9);
            assertEquals(course.spawnOf(course.islands.size() - 1)[0], course.spawnOf(99)[0], 1e-9);
        }
    }

    @Test
    void theRouteGoesThroughNoBlockOfTheCourse() {
        for (GhostCourse course : GhostCourse.ALL) {
            Map<Long, Piece> solid = solid(course);
            List<Step> route = course.route;
            for (int i = 1; i < route.size(); i++) {
                Step a = route.get(i - 1);
                Step b = route.get(i);
                for (double f = 0; f <= 1; f += 0.02) {
                    double x = a.x + (b.x - a.x) * f;
                    double y = b.bridged ? a.y + Math.floor((b.y - a.y) * f + 0.5) : a.y;
                    double z = a.z + (b.z - a.z) * f;
                    for (int dy = 0; dy <= 1; dy++) {
                        Piece piece = solid.get(key((int) Math.floor(x), (int) Math.floor(y) + dy, (int) Math.floor(z)));
                        assertNull(piece, course.id + ": the way blocked at " + x + " " + (y + dy) + " " + z);
                    }
                }
            }
        }
    }

    @Test
    void gatesAreRedBlocksOfAPlankWithAnEmptyClutchZoneOutward() {
        int clutches = 0;
        for (GhostCourse course : GhostCourse.ALL) {
            Map<Long, Piece> solid = solid(course);
            assertTrue(course.gates.size() >= 1 && course.gates.size() <= 2, course.id);
            for (Gate gate : course.gates) {
                clutches++;
                Piece red = solid.get(key(gate.x, gate.y, gate.z));
                assertNotNull(red, course.id + ": the gate is on its plank");
                assertEquals(Material.STAINED_CLAY, red.type);
                assertEquals(Shapes.RED, red.data);
                assertNotNull(solid.get(key(gate.x - 1, gate.y, gate.z)), "the plank before it");
                assertNotNull(solid.get(key(gate.x + 1, gate.y, gate.z)), "the plank after it");
                // the clutch zone: void, the racer's to build in, but only after the knock
                for (int x = gate.x - 1; x <= gate.x + Gate.CLUTCH_AFTER; x++) {
                    for (int z = gate.z - Gate.CLUTCH_WIDE; z < gate.z; z++) {
                        for (int y = gate.y - Gate.CLUTCH_BELOW; y <= gate.y + Gate.CLUTCH_ABOVE; y++) {
                            assertNull(solid.get(key(x, y, z)), course.id + ": a block in the clutch zone");
                            assertTrue(course.mayBuild(x, y, z), course.id + ": the clutch zone in the lane");
                            assertSame(gate, course.clutchZoneOf(x, y, z));
                        }
                    }
                }
                assertNull(course.clutchZoneOf(gate.x - 2, gate.y, gate.z - 1), "before the zone");
                assertNull(course.clutchZoneOf(gate.x + 1, gate.y, gate.z + 1), "inward: not the zone");
                assertNull(course.clutchZoneOf(gate.x + 1, gate.y, gate.z), "the plank itself");
                assertTrue(gate.crossed(gate.x + 0.4, gate.x + 0.6));
                assertFalse(gate.crossed(gate.x + 0.6, gate.x + 0.9), "once");
                assertFalse(gate.crossed(gate.x + 0.6, gate.x + 0.4), "going back");
                // nothing outward over the plank to stop the knock
                for (int z = gate.z - 4; z < gate.z; z++) {
                    for (int y = gate.y + 1; y <= gate.y + 3; y++) {
                        for (int x = gate.x; x <= gate.x + 3; x++) {
                            assertNull(solid.get(key(x, y, z)), course.id + ": in the way of the knock");
                        }
                    }
                }
            }
        }
        assertEquals(5, clutches, "the clutches of the four courses");
    }

    @Test
    void theCoursesAreNotAllAlike() {
        Set<String> legs = new HashSet<>();
        for (GhostCourse course : GhostCourse.ALL) {
            StringBuilder shape = new StringBuilder();
            for (int i = 1; i < course.route.size(); i++) {
                Step a = course.route.get(i - 1);
                Step b = course.route.get(i);
                if (b.bridged) {
                    shape.append((int) (b.x - a.x)).append('/').append((int) (b.y - a.y)).append('/').append((int) (b.z - a.z)).append(' ');
                }
            }
            assertTrue(legs.add(shape.toString()), course.id + ": legs of its own");
        }
        // a straight, a diagonal and a climb somewhere among them
        String all = Arrays.toString(legs.toArray());
        assertTrue(all.contains("/0/0"), all);
        assertTrue(all.matches(".*/0/-?[1-9].*"), all);
        assertTrue(all.matches(".*/[1-3]/.*"), all);
    }
}
