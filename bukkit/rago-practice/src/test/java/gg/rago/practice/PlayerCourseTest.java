package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.PlayerCourse.Piece;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** Course Maker (the analysis of 5/12): a course of the players, its blocks, its checks, its lines of courses.yml. */
class PlayerCourseTest {

    @Test
    void onlyTheBlocksOfTheCoursesInTheBoxUnderTheMost() {
        PlayerCourse course = new PlayerCourse();
        assertNull(course.check(new Piece(0, 0, 0, Material.WOOL, 14)));
        assertNull(course.check(new Piece(0, 0, 0, Material.SLIME_BLOCK, 0)));
        assertNull(course.check(new Piece(0, 0, 0, PlayerCourse.HIT, 0)));
        assertNotNull(course.check(new Piece(0, 0, 0, Material.STONE, 0)), "not a block of the courses");
        assertNotNull(course.check(new Piece(0, 0, 0, Material.TNT, 0)));
        assertNull(course.check(new Piece(PlayerCourse.RADIUS, -PlayerCourse.BELOW, -PlayerCourse.RADIUS, Material.WOOL, 0)), "its edge");
        assertNotNull(course.check(new Piece(PlayerCourse.RADIUS + 1, 0, 0, Material.WOOL, 0)), "out of the box");
        assertNotNull(course.check(new Piece(0, PlayerCourse.ABOVE + 1, 0, Material.WOOL, 0)));
        assertNotNull(course.check(new Piece(0, -PlayerCourse.BELOW - 1, 0, Material.WOOL, 0)));
        int put = 0;
        for (int x = -PlayerCourse.RADIUS; x <= PlayerCourse.RADIUS && put < PlayerCourse.MOST_PIECES; x++) {
            for (int z = -PlayerCourse.RADIUS; z <= PlayerCourse.RADIUS && put < PlayerCourse.MOST_PIECES; z++) {
                course.put(new Piece(x, 0, z, Material.WOOL, 0));
                put++;
            }
        }
        assertEquals(PlayerCourse.MOST_PIECES, course.size());
        assertNotNull(course.check(new Piece(0, 5, 0, Material.WOOL, 0)), "no more than the most");
    }

    @Test
    void aNewStartTakesThePlaceOfTheOldOne() {
        PlayerCourse course = PlayerCourse.starter();
        Piece first = course.start();
        assertEquals(0, first.x);
        assertEquals(PlayerCourse.NORTH, first.data);
        Piece old = course.put(new Piece(5, 2, 5, PlayerCourse.START, 2));
        assertSame(first, old, "the old start comes back, to be taken off the arena");
        assertNull(course.at(0, 0, 0));
        assertEquals(5, course.start().x);
        assertNull(course.put(new Piece(5, 2, 5, PlayerCourse.START, 6)), "the same place: nothing to take away");
        assertEquals(6, course.start().data);
        assertEquals(9, course.size(), "eight wool and the start");
    }

    @Test
    void aSecondStartIsRefusedTheOldOneIsTakenAwayFirst() {
        PlayerCourse course = PlayerCourse.starter();
        assertNotNull(course.check(new Piece(5, 2, 5, PlayerCourse.START, 0)), "one start only (Abel, 6/12)");
        assertNull(course.check(new Piece(0, 0, 0, PlayerCourse.START, 0)), "the same place");
        assertNull(course.check(new Piece(5, 2, 5, Material.WOOL, 0)), "the other blocks as before");
        course.remove(0, 0, 0);
        assertNull(course.check(new Piece(5, 2, 5, PlayerCourse.START, 0)), "the start taken away: a new one");
    }

    @Test
    void theEditorPutsTheMakerOverTheCentreWhereverTheStartIs() {
        PlayerCourse course = PlayerCourse.starter();
        assertArrayEquals(new double[] {0.5, 1, 0.5, 180}, course.editorSpawn(), 1e-9, "on the start of a new draft");
        assertTrue(course.editorFloor());
        course.remove(0, 0, 0);
        course.put(new Piece(5, 0, 5, PlayerCourse.START, 2));
        assertArrayEquals(new double[] {0.5, 1, 0.5, 180}, course.editorSpawn(), 1e-9, "the start moved, not the editor");
        assertFalse(course.editorFloor(), "nothing under it: flying");
        course.put(new Piece(0, 1, 0, Material.WOOL, 0));
        assertArrayEquals(new double[] {0.5, 2, 0.5, 180}, course.editorSpawn(), 1e-9, "over the blocks of the centre");
        assertTrue(course.editorFloor());
    }

    @Test
    void aCourseNeedsAStartWithRoomOverItAndAFinish() {
        PlayerCourse course = PlayerCourse.starter();
        assertEquals(1, course.problems().size(), "no finish yet");
        assertTrue(course.problems().get(0).startsWith("No finish"));
        course.put(new Piece(0, 0, -10, PlayerCourse.FINISH, 0));
        assertTrue(course.problems().isEmpty());
        course.put(new Piece(0, 2, 0, Material.WOOL, 0));
        assertTrue(course.problems().get(0).startsWith("The start is covered"), "a block two over the start");
        course.remove(0, 2, 0);
        course.remove(0, 0, 0);
        assertTrue(course.problems().get(0).startsWith("No start"));
        assertNull(course.spawn());
    }

    @Test
    void theNamesOfTheCourses() {
        assertEquals("Sky steps", PlayerCourse.cleanName("  Sky   steps "));
        assertNull(PlayerCourse.nameProblem("Sky steps"));
        assertNull(PlayerCourse.nameProblem("Clutch it! v2_hard-ish?"));
        assertNotNull(PlayerCourse.nameProblem("ab"), "too short");
        assertNotNull(PlayerCourse.nameProblem("abcdefghijklmnopqrstuvwxy"), "too long: 25 letters");
        assertNotNull(PlayerCourse.nameProblem("&cRed"), "no colour codes");
        assertNotNull(PlayerCourse.nameProblem("Ciao été"), "letters of the 26 only");
        assertNotNull(PlayerCourse.nameProblem(null));
    }

    @Test
    void theWaysOfAStartAndOfAHit() {
        assertEquals(0, PlayerCourse.wayOf(0f));
        assertEquals(0, PlayerCourse.wayOf(359f));
        assertEquals(PlayerCourse.NORTH, PlayerCourse.wayOf(180f));
        assertEquals(PlayerCourse.NORTH, PlayerCourse.wayOf(-180f));
        assertEquals(6, PlayerCourse.wayOf(-90f), "the east");
        assertEquals(1, PlayerCourse.wayOf(40f));
        assertEquals(180f, PlayerCourse.yawOf(PlayerCourse.NORTH));
        assertArrayEquals(new double[] {0, 1}, PlayerCourse.direction(0), 1e-9, "the south: +z");
        assertArrayEquals(new double[] {0, -1}, PlayerCourse.direction(PlayerCourse.NORTH), 1e-9, "the north: -z");
        assertArrayEquals(new double[] {-1, 0}, PlayerCourse.direction(2), 1e-9, "the west: -x");
        assertArrayEquals(new double[] {1, 0}, PlayerCourse.direction(6), 1e-9, "the east: +x");
        double[] diagonal = PlayerCourse.direction(1);
        assertEquals(1, diagonal[0] * diagonal[0] + diagonal[1] * diagonal[1], 1e-9, "of length 1");
    }

    @Test
    void theStartIsOnTheEmeraldBlockFacingItsWay() {
        PlayerCourse course = PlayerCourse.starter();
        course.put(new Piece(3, 4, -2, PlayerCourse.START, 6));
        assertArrayEquals(new double[] {3.5, 5, -1.5, 270}, course.spawn(), 1e-9);
        assertEquals(-PlayerCourse.FALL_DEPTH, course.fallY(), "under the lowest block (the floor at 0)");
    }

    @Test
    void theLinesOfCoursesYmlComeBackAsTheBlocks() {
        PlayerCourse course = PlayerCourse.firstBridge();
        course.put(new Piece(1, 3, -5, Material.WOOD_STEP, 8));
        course.put(new Piece(0, 1, -6, PlayerCourse.HIT, 3));
        PlayerCourse read = new PlayerCourse();
        assertEquals(0, read.decodeAll(course.encoded()));
        assertEquals(course.size(), read.size());
        assertEquals(course.encoded(), read.encoded());
        assertEquals(8, read.at(1, 3, -5).data, "the upper slab");
        assertEquals(0, read.at(0, 1, -6).worldData(), "a hit is a plain redstone block in the world");
        assertEquals(3, read.at(0, 1, -6).data, "its way kept");
        assertEquals("1 3 -5 WOOD_STEP 8", PlayerCourse.encode(read.at(1, 3, -5)));
        List<String> wrong = Arrays.asList("1 2 3 STONE 0", "99 0 0 WOOL 0", "0 0 0 WOOL 16", "0 0 WOOL 0", "a b c WOOL 0", "");
        for (String line : wrong) {
            assertNull(PlayerCourse.decode(line), line);
        }
        PlayerCourse some = new PlayerCourse();
        assertEquals(wrong.size(), some.decodeAll(wrong));
        assertEquals(0, some.size());
    }

    @Test
    void aCopyHasItsOwnBlocks() {
        PlayerCourse draft = PlayerCourse.starter();
        draft.name = "Draft";
        PlayerCourse copy = draft.copy();
        draft.put(new Piece(0, 0, -5, PlayerCourse.FINISH, 0));
        assertEquals(9, copy.size());
        assertEquals(10, draft.size());
        assertEquals("Draft", copy.name);
    }

    @Test
    void theCoursesOfThePluginCanBePlayed() {
        for (PlayerCourse course : new PlayerCourse[] {PlayerCourse.firstBridge(), PlayerCourse.gapClutch()}) {
            assertTrue(course.problems().isEmpty(), course.name);
            assertNull(PlayerCourse.nameProblem(course.name), course.name);
            assertEquals(PlayerCourse.NORTH, course.start().data, "the run goes north, toward the gold");
            assertTrue(course.isFinish(0, 0, -16), course.name);
            assertFalse(course.isFinish(0, 0, 0));
        }
        PlayerCourse bridge = PlayerCourse.firstBridge();
        assertEquals(PlayerCourse.Kind.BRIDGE, bridge.kind);
        for (int z = -14; z <= -2; z++) {
            assertNull(bridge.at(0, 0, z), "13 blocks of void between the floors");
        }
        PlayerCourse clutch = PlayerCourse.gapClutch();
        assertEquals(PlayerCourse.Kind.CLUTCH, clutch.kind);
        assertEquals(4, clutch.blocks);
        assertNotNull(clutch.at(0, 0, -8), "the floor between the two gaps");
    }

    @Test
    void theKindsByTheirKey() {
        assertEquals(PlayerCourse.Kind.CLUTCH, PlayerCourse.Kind.of("Clutch"));
        assertEquals(PlayerCourse.Kind.BRIDGE, PlayerCourse.Kind.of("bridge"));
        assertNull(PlayerCourse.Kind.of("parkour"));
    }
}
