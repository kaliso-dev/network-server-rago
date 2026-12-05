package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RushGoalTest {

    @Test
    void theGoalChangesAtEachPoint() {
        // the plan of 5/12: the diamond, the mid, then the other base, and again
        assertEquals(Arrays.asList(RushGoal.DIAMOND, RushGoal.MID, RushGoal.BASE, RushGoal.DIAMOND, RushGoal.MID,
                RushGoal.BASE, RushGoal.DIAMOND), Arrays.asList(RushGoal.of(0, true), RushGoal.of(1, true), RushGoal.of(2, true),
                RushGoal.of(3, true), RushGoal.of(4, true), RushGoal.of(5, true), RushGoal.of(6, true)));
        // a map without diamonds: the mid and the base
        assertEquals(Arrays.asList(RushGoal.MID, RushGoal.BASE, RushGoal.MID, RushGoal.BASE),
                Arrays.asList(RushGoal.of(0, false), RushGoal.of(1, false), RushGoal.of(2, false), RushGoal.of(3, false)));
        assertThrows(IllegalArgumentException.class, () -> RushGoal.of(-1, true));
        for (RushGoal goal : RushGoal.values()) {
            assertFalse(goal.title.isEmpty());
            assertFalse(goal.what.isEmpty());
        }
    }

    @Test
    void eachTeamRacesToTheDiamondNearestItsSpawn() {
        List<double[]> diamonds = Arrays.asList(new double[] {50.5, 0.5}, new double[] {-49.5, 0.5}, new double[] {0.5, 50.5},
                new double[] {0.5, -49.5});
        assertEquals(1, RushGoal.nearest(diamonds, -72.5, 14.5), "the diamond of the yellow side");
        assertEquals(0, RushGoal.nearest(diamonds, 73.5, -13.5), "the diamond of the blue side");
        assertEquals(3, RushGoal.nearest(diamonds, -13.5, -72.5));
        // a tie: the first of the map
        assertEquals(0, RushGoal.nearest(Arrays.asList(new double[] {10, 0}, new double[] {-10, 0}), 0, 0));
        assertEquals(-1, RushGoal.nearest(Collections.<double[]>emptyList(), 0, 0), "a map without diamonds");
    }

    @Test
    void aPlayerIsInTheZoneOnItsFloorAndALittleAbove() {
        // a zone of radius 3 around (0.5, 0.5), its floor at 65 (the feet of a player standing on it)
        assertTrue(RushGoal.inZone(0.5, 65, 0.5, 0.5, 65, 0.5, 3));
        assertTrue(RushGoal.inZone(3.4, 65, 0.5, 0.5, 65, 0.5, 3), "on its edge");
        assertFalse(RushGoal.inZone(3.6, 65, 0.5, 0.5, 65, 0.5, 3), "just out of it");
        assertFalse(RushGoal.inZone(2.8, 65, 2.8, 0.5, 65, 0.5, 3), "out of the disc, in its square");
        assertTrue(RushGoal.inZone(0.5, 64, 0.5, 0.5, 65, 0.5, 3), "a block lower");
        assertFalse(RushGoal.inZone(0.5, 63.9, 0.5, 0.5, 65, 0.5, 3), "falling under it");
        assertTrue(RushGoal.inZone(0.5, 69.5, 0.5, 0.5, 65, 0.5, 3), "on blocks placed in it");
        assertFalse(RushGoal.inZone(0.5, 70, 0.5, 0.5, 65, 0.5, 3), "too high over it");
    }

    @Test
    void theClockRunsAloneInTheZoneStopsWithAnEnemyAndGoesBackToZeroOutOfIt() {
        int quarters = 0;
        for (int i = 0; i < 6; i++) {
            quarters = RushGoal.held(quarters, true, false);
        }
        assertEquals(6, quarters, "a second and a half alone in it");
        assertEquals(6, RushGoal.held(quarters, true, true), "an enemy in it too: the clock stops");
        assertEquals(7, RushGoal.held(6, true, false), "the enemy dead or gone: it goes on");
        assertEquals(0, RushGoal.held(7, false, false), "nobody of the team in it: back to 0");
        assertEquals(0, RushGoal.held(7, false, true), "only the enemy in it: back to 0");
    }

    @Test
    void theFloorOfAZoneIsTheGroundNearestUnderItsPoint() {
        // the ground at 64, nothing over it: one stands at 65
        Set<Integer> island = column(60, 61, 62, 63, 64);
        assertEquals(65, RushGoal.floor(65, 3, 10, island::contains), "the point at the feet");
        assertEquals(65, RushGoal.floor(66, 3, 10, island::contains), "the point a block above the ground");
        assertEquals(65, RushGoal.floor(60, 6, 10, island::contains), "the point in the ground: the top of it");
        // a roof at 69 over the ground at 64: the ground, not the roof
        Set<Integer> roofed = column(62, 63, 64, 69);
        assertEquals(65, RushGoal.floor(66, 3, 10, roofed::contains));
        assertEquals(70, RushGoal.floor(71, 3, 10, roofed::contains), "on top of the roof when the point is over it");
        // a block at head height over the ground at 64: one cannot stand at 65; on top of it, or the next ground down
        Set<Integer> low = column(55, 64, 66);
        assertEquals(67, RushGoal.floor(65, 3, 10, low::contains), "on top of the block, nearer than the ground under");
        assertEquals(56, RushGoal.floor(65, 1, 10, low::contains), "the ground under, when the search goes no higher");
        // the void, or ground too far: none
        assertEquals(Integer.MIN_VALUE, RushGoal.floor(65, 3, 10, y -> false));
        assertEquals(Integer.MIN_VALUE, RushGoal.floor(65, 3, 10, column(40)::contains));
        // the ground just under the bottom of the search, and over the top
        assertEquals(55, RushGoal.floor(65, 3, 10, column(54)::contains));
        assertEquals(68, RushGoal.floor(65, 3, 10, column(67)::contains));
    }

    private static Set<Integer> column(Integer... solid) {
        return new HashSet<>(Arrays.asList(solid));
    }
}
