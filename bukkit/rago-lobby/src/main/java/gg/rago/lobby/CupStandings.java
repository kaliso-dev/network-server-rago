package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The standings of a Rago Cup: each player's points over the rounds, and who is still in. Pure, for
 * the tests.
 *
 * <p>Ranked by points; level on points, by the rounds won (first of their game), then the kills,
 * then the better place in the last round both played, then who registered first. A player who
 * left the cup keeps their points but is out of the standings; a player eliminated by the cut before
 * the last round stays in them, out of the games.
 */
final class CupStandings {

    /** In the games; eliminated by the cut (they watch and vote); gone (left the cup or kicked). */
    enum Status { IN, ELIMINATED, GONE }

    /** One player of the cup. */
    static final class Entry {
        final UUID id;
        String name;
        /** The order of registration: the last tie-break. */
        final int order;
        Status status = Status.IN;
        int points;
        int roundWins;
        int kills;
        /** The rounds they had a game in, and those they sat out with a bye. */
        int played;
        int byes;
        /** Their place in the last round they played (1: first of their game), 0 before any. */
        int lastPlace;
        /** Their points of each round, by round (null: not in the cup yet, or absent). */
        final List<Integer> rounds = new ArrayList<>();

        Entry(UUID id, String name, int order) {
            this.id = id;
            this.name = name;
            this.order = order;
        }

        /** The round's points of this player, after the rounds before (0 for those they missed). */
        void scored(int round, int gained) {
            while (rounds.size() <= round) {
                rounds.add(null);
            }
            rounds.set(round, gained);
            points += gained;
        }
    }

    /** Best first. */
    static final Comparator<Entry> ORDER = (a, b) -> {
        if (a.points != b.points) {
            return Integer.compare(b.points, a.points);
        }
        if (a.roundWins != b.roundWins) {
            return Integer.compare(b.roundWins, a.roundWins);
        }
        if (a.kills != b.kills) {
            return Integer.compare(b.kills, a.kills);
        }
        int placeA = a.lastPlace == 0 ? Integer.MAX_VALUE : a.lastPlace;
        int placeB = b.lastPlace == 0 ? Integer.MAX_VALUE : b.lastPlace;
        if (placeA != placeB) {
            return Integer.compare(placeA, placeB);
        }
        return Integer.compare(a.order, b.order);
    };

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();
    private int registered;

    /** Registers a player (again, after leaving: their points come back); their entry. */
    Entry add(UUID id, String name) {
        Entry entry = entries.get(id);
        if (entry == null) {
            entry = new Entry(id, name, registered++);
            entries.put(id, entry);
        } else {
            entry.name = name;
            entry.status = Status.IN;
        }
        return entry;
    }

    Entry get(UUID id) {
        return entries.get(id);
    }

    /** Every player ever registered, gone ones too, in the order of registration. */
    List<Entry> all() {
        return new ArrayList<>(entries.values());
    }

    /** The players in the standings (in the games or eliminated), best first. */
    List<Entry> ranked() {
        List<Entry> ranked = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (entry.status != Status.GONE) {
                ranked.add(entry);
            }
        }
        ranked.sort(ORDER);
        return ranked;
    }

    /** The players still in the games, best first. */
    List<Entry> in() {
        List<Entry> in = new ArrayList<>();
        for (Entry entry : ranked()) {
            if (entry.status == Status.IN) {
                in.add(entry);
            }
        }
        return in;
    }

    /** The place of this player in the standings (1: the leader), 0 when out of them. */
    int rankOf(UUID id) {
        List<Entry> ranked = ranked();
        for (int i = 0; i < ranked.size(); i++) {
            if (ranked.get(i).id.equals(id)) {
                return i + 1;
            }
        }
        return 0;
    }

    /** The cut: only the {@code keep} best of those still in stay in the games; those eliminated now. */
    List<Entry> cut(int keep) {
        List<Entry> in = in();
        List<Entry> out = new ArrayList<>();
        for (int i = Math.max(0, keep); i < in.size(); i++) {
            Entry entry = in.get(i);
            entry.status = Status.ELIMINATED;
            out.add(entry);
        }
        return out;
    }

    /**
     * The points a late player starts with: those of the last of the players still in, so that they
     * come in level with them and not ahead of anyone; 0 before any round.
     */
    int lateStart() {
        List<Entry> in = in();
        int least = Integer.MAX_VALUE;
        for (Entry entry : in) {
            least = Math.min(least, entry.points);
        }
        return in.isEmpty() || least == Integer.MAX_VALUE ? 0 : least;
    }

    /** The two best of those still in who can play (on the server), best first: the finalists; fewer when there are not two. */
    List<Entry> finalists(Predicate<UUID> canPlay) {
        List<Entry> two = new ArrayList<>();
        for (Entry entry : in()) {
            if (two.size() < 2 && canPlay.test(entry.id)) {
                two.add(entry);
            }
        }
        return two;
    }

    /**
     * The podium: the winner of the final, the other finalist, then the best of the standings
     * after them; without a final (null), the three best of the standings.
     */
    List<Entry> podium(UUID winner, UUID runnerUp) {
        List<Entry> podium = new ArrayList<>();
        if (winner != null && entries.containsKey(winner)) {
            podium.add(entries.get(winner));
        }
        if (runnerUp != null && entries.containsKey(runnerUp) && !runnerUp.equals(winner)) {
            podium.add(entries.get(runnerUp));
        }
        for (Entry entry : ranked()) {
            if (podium.size() >= 3) {
                break;
            }
            if (!podium.contains(entry)) {
                podium.add(entry);
            }
        }
        return podium;
    }
}
