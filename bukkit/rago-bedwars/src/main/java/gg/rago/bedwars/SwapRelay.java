package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * The relay of one team of Swap Bed Fight ({@link SwapBedFightGame}): its players in the order of
 * their turns, the one on the map now, and who takes over next: the next one in the order who may
 * play, back to the first after the last. Main thread only.
 */
final class SwapRelay<T> {

    private final List<T> order;
    private int active;

    /** The team in the order of its turns; the first one plays first. */
    SwapRelay(List<T> order) {
        if (order.isEmpty()) {
            throw new IllegalArgumentException("a relay of nobody");
        }
        this.order = new ArrayList<>(order);
    }

    /** The one on the map now. */
    T active() {
        return order.get(active);
    }

    /** True if this one is on the map now. */
    boolean isActive(T player) {
        return active().equals(player);
    }

    /**
     * Who takes over from the one on the map: the next one in the order who may play, back to the
     * first after the last; null when nobody else may (the one on the map plays on).
     */
    T next(Predicate<T> mayPlay) {
        for (int step = 1; step < order.size(); step++) {
            T candidate = order.get((active + step) % order.size());
            if (mayPlay.test(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /** This one of the team is on the map now. */
    void handTo(T player) {
        int index = order.indexOf(player);
        if (index < 0) {
            throw new IllegalArgumentException(player + " is not of this team");
        }
        active = index;
    }

    /** The team in the order of its turns. */
    List<T> order() {
        return Collections.unmodifiableList(order);
    }
}
