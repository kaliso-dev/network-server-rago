package gg.rago.bedwars;

import java.util.List;
import java.util.function.IntPredicate;

/**
 * The goals of Rush to Mid ({@link RushToMidGame}), one after the other at each point: the diamond
 * generator of the team's side, the middle of the map, then the base of the other team, and again;
 * with the rules of a goal held, apart from the server so that the tests can check them.
 */
enum RushGoal {
    /** The diamond generator nearest the team's spawn: each team its own, a race of bridges. */
    DIAMOND("Diamond", "your diamond generator"),
    /** The middle of the map, halfway between the two islands: one zone for both teams, fought for. */
    MID("Mid", "the middle of the map"),
    /** Where the bed of the other team was: each team rushes the other's base, whose players defend it. */
    BASE("Enemy base", "the other team's base");

    /** How far under the floor of a zone a player's feet are still in it... */
    static final int BELOW = 1;
    /** ...and how far above it (on blocks placed in it, or in a jump). */
    static final int ABOVE = 5;

    /** The goal on the sidebar and on the titles. */
    final String title;
    /** The goal in a sentence: "hold your diamond generator". */
    final String what;

    RushGoal(String title, String what) {
        this.title = title;
        this.what = what;
    }

    /**
     * The goal of the point after this many points scored in the game: the diamond, the mid, the
     * enemy base, and again; on a map without diamonds, the mid and the base.
     */
    static RushGoal of(int scored, boolean diamonds) {
        if (scored < 0) {
            throw new IllegalArgumentException("points scored: " + scored);
        }
        if (!diamonds) {
            return scored % 2 == 0 ? MID : BASE;
        }
        return values()[scored % values().length];
    }

    /**
     * The index of the point nearest (x, z) on the ground (each point as {x, z}), the first one of a
     * tie; -1 when there is none.
     */
    static int nearest(List<double[]> points, double x, double z) {
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < points.size(); i++) {
            double dx = points.get(i)[0] - x;
            double dz = points.get(i)[1] - z;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance - 1e-9) {
                best = i;
                bestDistance = distance;
            }
        }
        return best;
    }

    /**
     * True if a player whose feet are at (px, py, pz) is in the zone around (cx, cz) of this radius,
     * whose floor (the height one stands at) is floorY.
     */
    static boolean inZone(double px, double py, double pz, double cx, int floorY, double cz, double radius) {
        double dx = px - cx;
        double dz = pz - cz;
        return dx * dx + dz * dz <= radius * radius && py >= floorY - BELOW && py < floorY + ABOVE;
    }

    /**
     * The quarters of a second a team has held its goal, a quarter later: one more when a player of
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
     * The floor of a zone around a point of the map at this height (the height of a player's feet
     * on it): the block one can stand on (solid, with two free blocks above) nearest under the
     * point, looked for up to down blocks lower and up blocks higher, the lower one first at the
     * same distance (a roof is above, the ground under); Integer.MIN_VALUE when there is none (the
     * void, or a hole).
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
