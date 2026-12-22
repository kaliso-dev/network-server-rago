package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RushGoalTest {

    /** The spawns of the two teams of Aquarium in a 1v1 or a 2v2 (red and green), and its two emerald generators. */
    private static final double[] RED = {0.5, -54.5};
    private static final double[] GREEN = {0.5, 55.5};
    private static final List<double[]> EMERALDS = Arrays.asList(new double[] {-9.5, -10.5}, new double[] {8.5, 11.5});

    @Test
    void everyRoundIsPlayedAtTheMidOfAquariumAsFarFromBothBases() {
        // Abel, 13/12: « enleve l'ile au diamnt chaque round ca doit se joeur au mid »
        double[] mid = RushGoal.mid(RED, GREEN, EMERALDS);
        assertArrayEquals(new double[] {-0.5, 0.5}, mid, 1e-9, "the centre of the hole between the emerald generators");
        assertEquals(distance(RED, mid), distance(GREEN, mid), 1e-9, "as far from both bases");
        assertArrayEquals(mid, RushGoal.mid(GREEN, RED, EMERALDS), 1e-9, "the same whichever team comes first");
        // a map without emeralds, or whose emeralds are not between the spawns: halfway
        assertArrayEquals(new double[] {0.5, 0.5}, RushGoal.mid(RED, GREEN, Collections.<double[]>emptyList()), 1e-9);
        assertArrayEquals(new double[] {0.5, 0.5}, RushGoal.mid(RED, GREEN, Arrays.asList(new double[] {40, 40},
                new double[] {30, 40})), 1e-9);
    }

    @Test
    void theMidIsHeldFiveSecondsMoreAtEachRound() {
        // Abel, 13/12: « une zone de 5 seconde puis 10 puis 15 », « chaque manche +5 secondes »
        BedwarsSettings.RushToMidRules rules = BedwarsSettings.RushToMidRules.DEFAULT;
        int[] holds = new int[5];
        for (int round = 1; round <= holds.length; round++) {
            holds[round - 1] = RushGoal.holdSeconds(rules.holdSeconds, rules.moreSeconds, round);
        }
        assertArrayEquals(new int[] {5, 10, 15, 20, 25}, holds);
        assertEquals(3, RushGoal.holdSeconds(3, 0, 7), "nothing more: the same at each round");
        assertThrows(IllegalArgumentException.class, () -> RushGoal.holdSeconds(5, 5, 0));
    }

    @Test
    void theMostRoundsWinFirstToThreeIsABestOfFive() {
        assertEquals(3, BedwarsSettings.RushToMidRules.DEFAULT.pointsToWin, "first to 3 rounds");
        assertEquals(5, RushGoal.mostRounds(3, 2), "a best of 5");
        assertEquals(1, RushGoal.mostRounds(1, 2));
        // the time is up: the team ahead in rounds wins, else a draw
        assertEquals(1, RushGoal.ahead(new int[] {1, 2}));
        assertEquals(0, RushGoal.ahead(new int[] {2, 0}));
        assertEquals(-1, RushGoal.ahead(new int[] {2, 2}), "level: a draw");
        assertEquals(-1, RushGoal.ahead(new int[] {0, 0}));
    }

    @Test
    void theZoneGoesFromItsLowestFloorToALittleOverItsHighest() {
        assertArrayEquals(new int[] {87, 93}, RushGoal.span(new int[] {88, Integer.MIN_VALUE, 87, 93, 91}),
                "the hole of Aquarium: its edges at 87 to 93, nothing in its middle");
        assertArrayEquals(new int[] {65, 65}, RushGoal.span(new int[] {65}));
        assertNull(RushGoal.span(new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE}), "the void only");
        assertNull(RushGoal.span(new int[0]));
    }

    @Test
    void aPlayerIsInTheZoneOnItsFloorsAndALittleAbove() {
        // a zone of radius 5 around (-0.5, 0.5), its floors from 87 to 93
        assertTrue(RushGoal.inZone(-0.5, 87, 0.5, -0.5, 87, 93, 0.5, 5));
        assertTrue(RushGoal.inZone(4.4, 90, 0.5, -0.5, 87, 93, 0.5, 5), "on its edge");
        assertFalse(RushGoal.inZone(4.6, 90, 0.5, -0.5, 87, 93, 0.5, 5), "just out of it");
        assertFalse(RushGoal.inZone(3.5, 90, 4.5, -0.5, 87, 93, 0.5, 5), "out of the disc, in its square");
        assertTrue(RushGoal.inZone(-0.5, 86, 0.5, -0.5, 87, 93, 0.5, 5), "a block under its lowest floor");
        assertFalse(RushGoal.inZone(-0.5, 85.9, 0.5, -0.5, 87, 93, 0.5, 5), "falling in the hole");
        assertTrue(RushGoal.inZone(-0.5, 97.5, 0.5, -0.5, 87, 93, 0.5, 5), "on blocks placed over its highest floor");
        assertFalse(RushGoal.inZone(-0.5, 98, 0.5, -0.5, 87, 93, 0.5, 5), "too high over it");
        // one floor: as a disc on the ground
        assertTrue(RushGoal.inZone(0.5, 64, 0.5, 0.5, 65, 65, 0.5, 3));
        assertFalse(RushGoal.inZone(0.5, 70, 0.5, 0.5, 65, 65, 0.5, 3));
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
    void theFloorOfAColumnIsTheGroundNearestUnderItsPoint() {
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

    private static double distance(double[] from, double[] to) {
        return Math.hypot(from[0] - to[0], from[1] - to[1]);
    }

    private static Set<Integer> column(Integer... solid) {
        return new HashSet<>(Arrays.asList(solid));
    }
}
