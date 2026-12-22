package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The draft of a game of Pick &amp; Ban Bed Fight, without Bukkit: the sides take their turns in the
 * order of an esports draft ({@link #order}): the bans one each in turn (A, B, A, B), then the picks
 * in a snake (A, B, B, A, A, B): the side that bans first picks first, the other has the last pick,
 * a counter to everything it saw. A ban or a pick takes the item out of the pool for both sides: the
 * picks are exclusive (each item in play belongs to one side only), so the draft is about denying
 * and countering, and every item not banned is in the game, on one side. Side 0 is side A (drawn by
 * the game). With one side (an admin's /forcestart alone), its bans then its picks.
 */
final class PickBanDraft {

    /** One turn of the draft: whose, a ban or a pick, and the how-manieth of its side's turns (from 0). */
    static final class Step {
        final int side;
        final boolean ban;
        /** Among the turns of its side: 0 for its first, a ban or a pick. */
        final int ofSide;

        Step(int side, boolean ban, int ofSide) {
            this.side = side;
            this.ban = ban;
            this.ofSide = ofSide;
        }

        @Override
        public String toString() {
            return (side == 0 ? "A" : "B") + (ban ? " ban" : " pick");
        }
    }

    private final List<PickBanItem> pool;
    private final int sides;
    private final List<Step> order;
    private int done;
    private final Map<PickBanItem, Integer> bannedBy = new EnumMap<>(PickBanItem.class);
    private final Map<PickBanItem, Integer> pickedBy = new EnumMap<>(PickBanItem.class);
    private final List<List<PickBanItem>> bans = new ArrayList<>();
    private final List<List<PickBanItem>> picks = new ArrayList<>();
    private PickBanItem firstPick;

    PickBanDraft(List<PickBanItem> pool, int sides, int bansEach, int picksEach) {
        if (sides < 1 || sides > 2) {
            throw new IllegalArgumentException("a draft of one or two sides");
        }
        if (pool.size() < sides * (bansEach + picksEach)) {
            throw new IllegalArgumentException("a pool of " + pool.size() + " items for " + sides * (bansEach + picksEach)
                    + " turns");
        }
        this.pool = Collections.unmodifiableList(new ArrayList<>(pool));
        this.sides = sides;
        this.order = order(sides, bansEach, picksEach);
        for (int side = 0; side < sides; side++) {
            bans.add(new ArrayList<>());
            picks.add(new ArrayList<>());
        }
    }

    /**
     * The turns of a draft: the bans one each in turn, side A first; then the picks in a snake, A
     * first (A, B, B, A, A, B...). One side: its bans, then its picks.
     */
    static List<Step> order(int sides, int bansEach, int picksEach) {
        List<Step> order = new ArrayList<>();
        int[] count = new int[sides];
        for (int round = 0; round < bansEach; round++) {
            for (int side = 0; side < sides; side++) {
                order.add(new Step(side, true, count[side]++));
            }
        }
        for (int round = 0; round < picksEach; round++) {
            for (int i = 0; i < sides; i++) {
                int side = round % 2 == 0 ? i : sides - 1 - i;
                order.add(new Step(side, false, count[side]++));
            }
        }
        return Collections.unmodifiableList(order);
    }

    List<PickBanItem> pool() {
        return pool;
    }

    int sides() {
        return sides;
    }

    List<Step> order() {
        return order;
    }

    /** The turns taken so far. */
    int stepsDone() {
        return done;
    }

    /** The turn now, or null once the draft is done. */
    Step current() {
        return done < order.size() ? order.get(done) : null;
    }

    boolean isDone() {
        return done >= order.size();
    }

    /** True if this item may still be banned or picked: in the pool, neither banned nor picked. */
    boolean available(PickBanItem item) {
        return pool.contains(item) && !bannedBy.containsKey(item) && !pickedBy.containsKey(item);
    }

    /** The items still to ban or pick, in the order of the pool. */
    List<PickBanItem> available() {
        List<PickBanItem> left = new ArrayList<>();
        for (PickBanItem item : pool) {
            if (available(item)) {
                left.add(item);
            }
        }
        return left;
    }

    /** Why this side may not take this item now, or null if it may. */
    String refused(int side, PickBanItem item) {
        Step step = current();
        if (step == null) {
            return "The draft is over.";
        }
        if (step.side != side) {
            return "It is not your turn.";
        }
        if (!pool.contains(item)) {
            return item.label + " is not in this draft.";
        }
        if (bannedBy.containsKey(item)) {
            return item.label + " is banned.";
        }
        if (pickedBy.containsKey(item)) {
            return item.label + " is picked already.";
        }
        return null;
    }

    /** The side takes this item for its turn now (a ban or a pick): the step it was. */
    Step choose(int side, PickBanItem item) {
        String refused = refused(side, item);
        if (refused != null) {
            throw new IllegalStateException(refused);
        }
        Step step = current();
        if (step.ban) {
            bannedBy.put(item, side);
            bans.get(side).add(item);
        } else {
            pickedBy.put(item, side);
            picks.get(side).add(item);
            if (firstPick == null) {
                firstPick = item;
            }
        }
        done++;
        return step;
    }

    /**
     * The item a turn run out of time takes: the suggestion of a teammate if it is still there, else
     * one drawn among those left.
     */
    PickBanItem fallback(PickBanItem suggestion, Random random) {
        if (suggestion != null && available(suggestion)) {
            return suggestion;
        }
        List<PickBanItem> left = available();
        return left.get(random.nextInt(left.size()));
    }

    /** The items this side banned, in their order. */
    List<PickBanItem> bans(int side) {
        return Collections.unmodifiableList(bans.get(side));
    }

    /** The items this side picked, in their order. */
    List<PickBanItem> picks(int side) {
        return Collections.unmodifiableList(picks.get(side));
    }

    /** The side that banned this item, or null. */
    Integer bannedBy(PickBanItem item) {
        return bannedBy.get(item);
    }

    /** The side that picked this item, or null. */
    Integer pickedBy(PickBanItem item) {
        return pickedBy.get(item);
    }

    /** The first item picked in the draft, or null before. */
    PickBanItem firstPick() {
        return firstPick;
    }

    /** How many turns of this side are left, bans and picks. */
    int turnsLeft(int side) {
        int left = 0;
        for (int i = done; i < order.size(); i++) {
            if (order.get(i).side == side) {
                left++;
            }
        }
        return left;
    }
}
