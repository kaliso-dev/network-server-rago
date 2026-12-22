package gg.rago.bedwars;

import java.util.List;
import java.util.function.IntPredicate;

/**
 * The goal of Rush to Mid ({@link RushToMidGame}): the middle of the map, at every round (Abel,
 * 13/12: « chaque round ca doit se joeur au mid »), held longer at each round; with its rules, apart
 * from the server so that the tests can check them.
 */
final class RushGoal {

    /** How far under the lowest floor of the zone a player's feet are still in it... */
    static final int BELOW = 1;
    /** ...and how far above its highest floor (on blocks placed in it, or in a jump). */
    static final int ABOVE = 5;
    /**
     * The emerald generators make the middle of the map when their centre is this close to halfway
     * between the two spawns (on Aquarium, the centre of the hole between them, a block off).
     */
    static final double SNAP = 8;

    private RushGoal() {
    }

    /**
     * The seconds the mid is held to win this round (1, 2...): first in the first round, more
     * seconds more at each round after (5, 10, 15... for everyone).
     */
    static int holdSeconds(int first, int more, int round) {
        if (round < 1) {
            throw new IllegalArgumentException("round: " + round);
        }
        return first + more * (round - 1);
    }

    /**
     * The most rounds a game of teams teams, first to toWin rounds, can last: all but one team at one
     * round from winning, then the last one (2 teams first to 3: 5, a best of 5).
     */
    static int mostRounds(int toWin, int teams) {
        return teams * (toWin - 1) + 1;
    }

    /**
     * The middle of the map on the ground, {x, z}: the centre of its emerald generators (each {x, z})
     * when it is within {@value #SNAP} blocks of halfway between the two spawns, else halfway.
     */
    static double[] mid(double[] one, double[] other, List<double[]> emeralds) {
        double x = (one[0] + other[0]) / 2;
        double z = (one[1] + other[1]) / 2;
        if (emeralds.isEmpty()) {
            return new double[] {x, z};
        }
        double ex = 0;
        double ez = 0;
        for (double[] emerald : emeralds) {
            ex += emerald[0];
            ez += emerald[1];
        }
        ex /= emeralds.size();
        ez /= emeralds.size();
        double dx = ex - x;
        double dz = ez - z;
        return dx * dx + dz * dz <= SNAP * SNAP ? new double[] {ex, ez} : new double[] {x, z};
    }

    /**
     * The lowest and the highest of these floors, {low, high}, leaving out those not found
     * (Integer.MIN_VALUE: the void, a hole); null when none is found.
     */
    static int[] span(int[] floors) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int floor : floors) {
            if (floor == Integer.MIN_VALUE) {
                continue;
            }
            low = Math.min(low, floor);
            high = Math.max(high, floor);
        }
        return low == Integer.MAX_VALUE ? null : new int[] {low, high};
    }

    /**
     * True if a player whose feet are at (px, py, pz) is in the zone around (cx, cz) of this radius,
     * whose floors (the heights one stands at) go from low to high.
     */
    static boolean inZone(double px, double py, double pz, double cx, int low, int high, double cz, double radius) {
        double dx = px - cx;
        double dz = pz - cz;
        return dx * dx + dz * dz <= radius * radius && py >= low - BELOW && py < high + ABOVE;
    }

    /**
     * The quarters of a second a team has held the mid, a quarter later: one more when a player of
     * the team is in it and no enemy, the same while an enemy is in it too (the clock stops), 0 when
     * nobody of the team is in it any more.
     */
    static int held(int quarters, boolean in, boolean enemy) {
        if (!in) {
            return 0;
        }
        return enemy ? quarters : quarters + 1;
    }

    /**
     * The team ahead in rounds won (its index), or -1 when the best are level (the time is up: a
     * draw).
     */
    static int ahead(int[] points) {
        int best = -1;
        boolean level = false;
        for (int i = 0; i < points.length; i++) {
            if (best < 0 || points[i] > points[best]) {
                best = i;
                level = false;
            } else if (points[i] == points[best]) {
                level = true;
            }
        }
        return level ? -1 : best;
    }

    /**
     * The floor of a column of the map near this height (the height of a player's feet on it): the
     * block one can stand on (solid, with two free blocks above) nearest under the point, looked for
     * up to down blocks lower and up blocks higher, the lower one first at the same distance (a roof
     * is above, the ground under); Integer.MIN_VALUE when there is none (the void, a hole).
     */
    static int floor(int anchorY, int up, int down, IntPredicate solid) {
        for (int distance = 0; distance <= Math.max(up, down); distance++) {
            if (distance <= down && standable(anchorY - 1 - distance, solid)) {
                return anchorY - distance;
            }
            if (distance > 0 && distance <= up && standable(anchorY - 1 + distance, solid)) {
                return anchorY + distance;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean standable(int y, IntPredicate solid) {
        return y >= 0 && y + 2 <= 255 && solid.test(y) && !solid.test(y + 1) && !solid.test(y + 2);
    }
}
