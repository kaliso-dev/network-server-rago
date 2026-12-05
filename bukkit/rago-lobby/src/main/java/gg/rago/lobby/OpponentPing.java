package gg.rago.lobby;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The highest ping of an opponent a player allows in the queues not ranked (/settings), as the
 * ping range of other practice servers: two players meet only if each one's ping is within what
 * the other allows (teammates too). Never in a ranked queue: a setting does not pick the opponents
 * there. A ping not known (-1) is allowed.
 */
final class OpponentPing {

    /** Any ping: the setting off. */
    static final int ANY = 0;
    /** The values of the setting, in the order a left click goes through them. */
    static final List<Integer> STEPS = Collections.unmodifiableList(Arrays.asList(ANY, 50, 75, 100, 125, 150, 200, 250, 300));

    private OpponentPing() {
    }

    /** The value saved, or {@link #ANY} for a value not on the steps (a file edited by hand). */
    static int of(int saved) {
        return STEPS.contains(saved) ? saved : ANY;
    }

    /** The step after this one (a left click), back to {@link #ANY} after the last. */
    static int next(int maxPing) {
        return STEPS.get((STEPS.indexOf(of(maxPing)) + 1) % STEPS.size());
    }

    /** The step before this one (a right click), to the last from {@link #ANY}. */
    static int previous(int maxPing) {
        return STEPS.get((STEPS.indexOf(of(maxPing)) + STEPS.size() - 1) % STEPS.size());
    }

    /** "Any", or "Up to 100 ms". */
    static String label(int maxPing) {
        return maxPing <= ANY ? "Any" : "Up to " + maxPing + " ms";
    }

    /** True if a player who allows up to {@code maxPing} plays with an opponent of this ping (-1: not known). */
    static boolean allows(int maxPing, int ping) {
        return maxPing <= ANY || ping < 0 || ping <= maxPing;
    }
}
