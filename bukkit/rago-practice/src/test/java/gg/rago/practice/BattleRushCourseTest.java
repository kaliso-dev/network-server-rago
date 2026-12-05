package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.BattleRushCourse.Layout;
import gg.rago.practice.BattleRushCourse.Piece;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class BattleRushCourseTest {

    @Test
    void theGoalsMoveAtEachRound() {
        assertEquals(Layout.STRAIGHT, BattleRushCourse.layout(1));
        assertEquals(Layout.DIAGONAL, BattleRushCourse.layout(2));
        assertEquals(Layout.UPHILL, BattleRushCourse.layout(3));
        assertEquals(Layout.STRAIGHT, BattleRushCourse.layout(4), "and again");
        assertEquals(Layout.UPHILL, BattleRushCourse.layout(9));
    }

    @Test
    void bothSidesHaveTheSameWay() {
        for (Layout layout : Layout.values()) {
            int[] red = BattleRushCourse.goal(0, layout);
            int[] blue = BattleRushCourse.goal(1, layout);
            assertEquals(-red[0], blue[0], layout + ": the goals face each other");
            assertEquals(-red[2], blue[2], layout + ": turned around the centre");
            assertEquals(red[1], blue[1], layout + ": at the same height");
            double[] redStart = BattleRushCourse.start(0, layout, 0);
            double[] blueStart = BattleRushCourse.start(1, layout, 0);
            double redWay = Math.hypot(blue[0] + 0.5 - redStart[0], blue[2] + 0.5 - redStart[1]);
            double blueWay = Math.hypot(red[0] + 0.5 - blueStart[0], red[2] + 0.5 - blueStart[1]);
            assertEquals(redWay, blueWay, 1e-9, layout + ": as far to go for both");
        }
        assertEquals(0, BattleRushCourse.goal(0, Layout.STRAIGHT)[2], "straight across");
        assertEquals(-BattleRushCourse.SHIFT, BattleRushCourse.goal(0, Layout.DIAGONAL)[2], "the islands apart");
        assertEquals(BattleRushCourse.RISE, BattleRushCourse.goal(0, Layout.UPHILL)[1], "the goal up");
    }

    @Test
    void thePlayersFaceTheOtherGoal() {
        assertEquals(-90.0, BattleRushCourse.start(0, Layout.STRAIGHT, 0)[2], 1e-9, "red looks at +x");
        assertEquals(90.0, BattleRushCourse.start(1, Layout.STRAIGHT, 0)[2], 1e-9, "blue looks at -x");
        double yaw = BattleRushCourse.start(0, Layout.DIAGONAL, 0)[2];
        assertTrue(yaw > -90 && yaw < 0, "red looks at +x and +z: " + yaw);
        double[] left = BattleRushCourse.start(1, Layout.STRAIGHT, -0.5);
        double[] right = BattleRushCourse.start(1, Layout.STRAIGHT, 0.5);
        assertEquals(2, right[1] - left[1], 1e-9, "a team two blocks apart");
    }

    @Test
    void onTheGoal() {
        int[] blue = BattleRushCourse.goal(1, Layout.STRAIGHT);
        assertTrue(BattleRushCourse.onGoal(1, Layout.STRAIGHT, blue[0] + 0.5, 1, blue[2] + 0.5), "standing on its middle");
        assertTrue(BattleRushCourse.onGoal(1, Layout.STRAIGHT, blue[0] - 0.7, 1, blue[2] + 1.9), "on its corner");
        assertTrue(BattleRushCourse.onGoal(1, Layout.STRAIGHT, blue[0] + 0.5, 2.2, blue[2] + 0.5), "jumping onto it");
        assertFalse(BattleRushCourse.onGoal(1, Layout.STRAIGHT, blue[0] + 2.5, 1, blue[2] + 0.5), "next to it");
        assertFalse(BattleRushCourse.onGoal(1, Layout.STRAIGHT, blue[0] + 0.5, 4, blue[2] + 0.5), "high over it");
        assertFalse(BattleRushCourse.onGoal(0, Layout.STRAIGHT, blue[0] + 0.5, 1, blue[2] + 0.5), "not the red goal");
        int[] up = BattleRushCourse.goal(1, Layout.UPHILL);
        assertFalse(BattleRushCourse.onGoal(1, Layout.UPHILL, up[0] + 0.5, 1, up[2] + 0.5), "at the foot of the pillar");
        assertTrue(BattleRushCourse.onGoal(1, Layout.UPHILL, up[0] + 0.5, up[1] + 1, up[2] + 0.5), "on top of it");
    }

    @Test
    void theGoalsAndTheStartsStayOpen() {
        int[] red = BattleRushCourse.goal(0, Layout.DIAGONAL);
        assertTrue(BattleRushCourse.keptOpen(Layout.DIAGONAL, red[0] + 1, 1, red[2] - 1), "over the pad");
        assertTrue(BattleRushCourse.keptOpen(Layout.DIAGONAL, red[0], BattleRushCourse.OPEN_ABOVE, red[2]));
        assertFalse(BattleRushCourse.keptOpen(Layout.DIAGONAL, red[0], BattleRushCourse.OPEN_ABOVE + 1, red[2]), "high enough");
        assertFalse(BattleRushCourse.keptOpen(Layout.DIAGONAL, red[0] + 2, 1, red[2]), "next to it: a wall is fair");
        assertFalse(BattleRushCourse.keptOpen(Layout.STRAIGHT, red[0], 1, red[2]), "the goal of another round");
        double[] start = BattleRushCourse.start(1, Layout.STRAIGHT, 0.5);
        int x = (int) Math.floor(start[0]);
        int z = (int) Math.floor(start[1]);
        assertTrue(BattleRushCourse.keptOpen(Layout.STRAIGHT, x, 1, z), "where a player comes back");
        assertTrue(BattleRushCourse.keptOpen(Layout.STRAIGHT, x, 2, z));
        assertFalse(BattleRushCourse.keptOpen(Layout.STRAIGHT, x, 3, z));
        assertFalse(BattleRushCourse.keptOpen(Layout.STRAIGHT, 0, 0, 0), "the void between the islands");
    }

    @Test
    void theBlocksGoSoonerAtEachPoint() {
        assertEquals(10, BattleRushCourse.blockSeconds(10, 1, 4, 0));
        assertEquals(7, BattleRushCourse.blockSeconds(10, 1, 4, 3));
        assertEquals(4, BattleRushCourse.blockSeconds(10, 1, 4, 9), "never under the least");
        assertEquals(10, BattleRushCourse.blockSeconds(10, 0, 4, 9), "0: always the same");
    }

    @Test
    void theIslands() {
        for (Layout layout : Layout.values()) {
            Map<String, Piece> blocks = new HashMap<>();
            for (Piece piece : BattleRushCourse.islands(layout)) {
                assertNull(blocks.put(piece.x + " " + piece.y + " " + piece.z, piece), layout + ": one block at each place");
            }
            for (int side = 0; side < 2; side++) {
                int[] goal = BattleRushCourse.goal(side, layout);
                Piece pad = blocks.get(goal[0] + " " + goal[1] + " " + goal[2]);
                assertNotNull(pad, layout + ": the goal of side " + side);
                assertEquals(Material.STAINED_GLASS, pad.type);
                assertEquals(BattleRushCourse.COLOURS[side], pad.data, "of the side's colour");
                assertEquals(Material.SEA_LANTERN, blocks.get(goal[0] + " " + (goal[1] - 1) + " " + goal[2]).type, "lit");
                double[] start = BattleRushCourse.start(side, layout, 0);
                Piece under = blocks.get((int) Math.floor(start[0]) + " 0 " + (int) Math.floor(start[1]));
                assertNotNull(under, layout + ": the start is on the island");
                assertEquals(Material.QUARTZ_BLOCK, under.type);
            }
            assertNull(blocks.get("0 0 0"), "the void between them");
            for (int x = -BattleRushCourse.HALF_GAP + 1; x < BattleRushCourse.HALF_GAP; x++) {
                assertNull(blocks.get(x + " 0 " + BattleRushCourse.islandZ(0, layout)), layout + ": 19 blocks of void");
            }
        }
    }

    @Test
    void theSettings() {
        BattleRush.Settings defaults = BattleRush.DEFAULTS;
        assertNull(BattleRush.Settings.check(defaults.points, defaults.firstSeconds, defaults.lessPerPoint, defaults.leastSeconds));
        assertEquals(Arrays.asList(5, 10, 1, 4),
                Arrays.asList(defaults.points, defaults.firstSeconds, defaults.lessPerPoint, defaults.leastSeconds));
        assertNotNull(BattleRush.Settings.check(0, 10, 1, 4));
        assertNotNull(BattleRush.Settings.check(5, 2, 1, 1));
        assertNotNull(BattleRush.Settings.check(5, 10, 6, 4));
        assertNotNull(BattleRush.Settings.check(5, 10, 1, 11), "the least over the first");
        assertNull(BattleRush.Settings.check(10, 30, 0, 30));
    }
}
