package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MlgRushCourseTest {

    @Test
    void aNarrowBridgeBetweenTwoPlatforms() {
        assertEquals(31, 2 * MlgRushCourse.HALF_BRIDGE + 1, "a bridge of about thirty blocks");
        assertEquals(-MlgRushCourse.HALF_BRIDGE - 1, MlgRushCourse.startX(0), "the red platform right after the bridge");
        assertEquals(MlgRushCourse.HALF_BRIDGE + 1, MlgRushCourse.startX(1));
        assertEquals(-MlgRushCourse.endX(0), MlgRushCourse.endX(1));
        assertEquals(MlgRushCourse.PLATFORM_LENGTH - 1, Math.abs(MlgRushCourse.endX(1) - MlgRushCourse.startX(1)));
    }

    @Test
    void bothSidesAlike() {
        assertEquals(-MlgRushCourse.bedX(0), MlgRushCourse.bedX(1));
        double[] red = MlgRushCourse.start(0, 0);
        double[] blue = MlgRushCourse.start(1, 0);
        assertEquals(-(red[0] - 0.5), blue[0] - 0.5, 1e-9, "the starts face each other");
        assertEquals(-90.0, red[2], 1e-9, "red looks at +x, along the bridge");
        assertEquals(90.0, blue[2], 1e-9, "blue looks at -x");
        assertEquals(0, MlgRushCourse.sideAt(MlgRushCourse.bedX(0)));
        assertEquals(0, MlgRushCourse.sideAt(MlgRushCourse.bedX(0) - 1), "the head of the red bed");
        assertEquals(1, MlgRushCourse.sideAt(MlgRushCourse.bedX(1) + 1), "the head of the blue bed");
    }

    @Test
    void thePlayersStartBetweenTheBridgeAndTheirBed() {
        for (int side = 0; side < 2; side++) {
            double[] start = MlgRushCourse.start(side, 0);
            int x = (int) Math.floor(start[0]);
            assertEquals(MlgRushCourse.startX(side), x);
            assertTrue(Math.abs(x) < Math.abs(MlgRushCourse.bedX(side)), "the bed behind them");
            double[] left = MlgRushCourse.start(side, -0.5);
            double[] right = MlgRushCourse.start(side, 0.5);
            assertEquals(2, right[1] - left[1], 1e-9, "a team two blocks apart");
            assertTrue(Math.abs(Math.floor(left[1])) <= MlgRushCourse.HALF_WIDTH, "on the platform");
        }
    }

    @Test
    void theHeightLimitDropsAtEachPoint() {
        assertEquals(8, MlgRushCourse.heightLimit(8, 4, 0));
        assertEquals(5, MlgRushCourse.heightLimit(8, 4, 3));
        assertEquals(4, MlgRushCourse.heightLimit(8, 4, 9), "never under the least");
    }

    @Test
    void aLayerMoreAtEachPointScored() {
        assertEquals(0, MlgRushCourse.layers(0));
        assertEquals(1, MlgRushCourse.layers(1));
        assertEquals(3, MlgRushCourse.layers(3));
        assertEquals(3, MlgRushCourse.layers(7), "wool, wood, end stone: no more");
    }

    @Test
    void theLayersStayOnThePlatformAndUnderTheLowestLimit() {
        for (int side = 0; side < 2; side++) {
            List<List<int[]>> layers = MlgRushCourse.defense(side, MlgRushCourse.LAYERS.length);
            assertEquals(MlgRushCourse.LAYERS.length, layers.size());
            int near = Math.min(Math.abs(MlgRushCourse.startX(side)), Math.abs(MlgRushCourse.endX(side)));
            int far = Math.max(Math.abs(MlgRushCourse.startX(side)), Math.abs(MlgRushCourse.endX(side)));
            for (List<int[]> layer : layers) {
                for (int[] at : layer) {
                    assertTrue(Math.abs(at[0]) > near && Math.abs(at[0]) <= far, "over the platform, not the start: x " + at[0]);
                    assertTrue(Math.abs(at[2]) <= MlgRushCourse.HALF_WIDTH, "over the platform: z " + at[2]);
                    assertTrue(at[1] >= 1 && at[1] <= MlgRushCourse.heightLimit(8, MlgRush.DEFAULTS.leastHeight, 99),
                            "on the platform, under the lowest limit: y " + at[1]);
                    assertFalse(MlgRushCourse.keptOpen(at[0], at[1], at[2]), "never where a player starts");
                }
            }
        }
    }

    @Test
    void whereTheBlocksGo() {
        assertTrue(MlgRushCourse.placeable(0, 1, 0, 8), "on the bridge");
        assertTrue(MlgRushCourse.placeable(0, 8, 0, 8), "up to the limit");
        assertFalse(MlgRushCourse.placeable(0, 9, 0, 8), "over it");
        assertFalse(MlgRushCourse.placeable(0, 8, 0, 7), "the limit of a later round");
        assertTrue(MlgRushCourse.placeable(0, -MlgRushCourse.BELOW, 0, 8), "a clutch under the bridge");
        assertFalse(MlgRushCourse.placeable(0, -MlgRushCourse.BELOW - 1, 0, 8));
        assertFalse(MlgRushCourse.placeable(MlgRushCourse.REACH + 1, 1, 0, 8), "too far");
        assertFalse(MlgRushCourse.placeable(0, 1, MlgRushCourse.SIDE_REACH + 1, 8));
        for (int side = 0; side < 2; side++) {
            int x = MlgRushCourse.startX(side);
            assertFalse(MlgRushCourse.placeable(x, 1, 0, 8), "where a player comes back");
            assertFalse(MlgRushCourse.placeable(x, 2, 1, 8));
            assertTrue(MlgRushCourse.placeable(x, 3, 0, 8), "over their heads");
        }
    }

    @Test
    void theSettings() {
        MlgRush.Settings defaults = MlgRush.DEFAULTS;
        assertNull(MlgRush.Settings.check(defaults.points, defaults.firstHeight, defaults.leastHeight));
        assertEquals(5, defaults.points);
        assertEquals(8, defaults.firstHeight);
        assertEquals(4, defaults.leastHeight);
        assertNotNull(MlgRush.Settings.check(0, 8, 4));
        assertNotNull(MlgRush.Settings.check(5, 2, 2));
        assertNotNull(MlgRush.Settings.check(5, 8, 9), "the least over the first");
        assertNotNull(MlgRush.Settings.check(5, 8, 1));
        assertNull(MlgRush.Settings.check(10, 20, 20));
        assertEquals(32, MlgRush.WOOL, "32 wool a point (the analysis of 5/12)");
    }
}
