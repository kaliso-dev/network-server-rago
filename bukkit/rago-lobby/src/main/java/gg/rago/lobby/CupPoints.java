package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The points of the Rago Cup (coupe-rago: in config.yml): from the place in each game of a round,
 * the same table for every mode and every size of game, so that a round of Bridge Race and a round
 * of Rising Void weigh the same. Pure, for the tests.
 *
 * <p>The first of a game gets {@link #first}, the last {@link #last}, the others in even steps
 * between them (rounded): with 15 and 3, a game of 8 gives 15 13 12 10 8 6 5 3, a game of 4 gives
 * 15 11 7 3, a duel 15 and 3. Players placed together (a draw, a team) share the mean of the places
 * they cover. Each kill adds {@link #perKill}, up to {@link #maxKills} kills a round: fighting pays,
 * but a round is won by placing. A player who left their game scores nothing; a player who had no
 * game (a bye: no room for them in a mode of fixed size, or no arena) gets the middle of the table.
 */
final class CupPoints {

    final int first;
    final int last;
    final int perKill;
    final int maxKills;

    CupPoints(int first, int last, int perKill, int maxKills) {
        if (last < 0 || first < last) {
            throw new IllegalArgumentException("points: the first gets at least as many as the last, 0 or more");
        }
        this.first = first;
        this.last = last;
        this.perKill = Math.max(0, perKill);
        this.maxKills = Math.max(0, maxKills);
    }

    /** The points of this place (1: the first) in a game of n players. */
    int ofPlace(int place, int n) {
        if (n <= 1) {
            return first;
        }
        int p = Math.max(1, Math.min(n, place));
        // rounded half up, in whole numbers: last + (first - last) * (n - p) / (n - 1)
        return last + ((first - last) * (n - p) * 2 + (n - 1)) / (2 * (n - 1));
    }

    /** The points of each player placed together over the places from to to (a tie): their mean, rounded. */
    int ofPlaces(int from, int to, int n) {
        int sum = 0;
        int count = 0;
        for (int place = from; place <= to; place++) {
            sum += ofPlace(place, n);
            count++;
        }
        return count == 0 ? 0 : (sum * 2 + count) / (2 * count);
    }

    /** The points of these kills in one round: {@link #perKill} each, {@link #maxKills} kills at most. */
    int ofKills(int kills) {
        return perKill * Math.min(Math.max(0, kills), maxKills);
    }

    /** The points of a bye: the middle of the table, as an average round. */
    int bye() {
        return (first + last + 1) / 2;
    }

    /**
     * The points of each player of a game of a round, from its places (first to last, each the
     * players level with each other), in the order of the game's players: a player the places do
     * not hold is placed with the last; one who left scores 0; the kills add; the whole times
     * {@code factor} (2: a round that counts double).
     */
    Map<UUID, Integer> ofGame(Collection<UUID> players, List<List<UUID>> places, Set<UUID> left,
            Map<UUID, Integer> kills, int factor) {
        List<List<UUID>> groups = new ArrayList<>();
        Set<UUID> placed = new LinkedHashSet<>();
        for (List<UUID> place : places) {
            List<UUID> group = new ArrayList<>();
            for (UUID id : place) {
                if (players.contains(id) && placed.add(id)) {
                    group.add(id);
                }
            }
            if (!group.isEmpty()) {
                groups.add(group);
            }
        }
        List<UUID> rest = new ArrayList<>();
        for (UUID id : players) {
            if (!placed.contains(id)) {
                rest.add(id);
            }
        }
        if (!rest.isEmpty()) {
            groups.add(rest);
        }
        int n = players.size();
        Map<UUID, Integer> points = new LinkedHashMap<>();
        int from = 1;
        for (List<UUID> group : groups) {
            int to = from + group.size() - 1;
            int share = ofPlaces(from, to, n);
            for (UUID id : group) {
                Integer killed = kills.get(id);
                int total = left.contains(id) ? 0 : share + ofKills(killed == null ? 0 : killed);
                points.put(id, total * Math.max(1, factor));
            }
            from = to + 1;
        }
        Map<UUID, Integer> ordered = new LinkedHashMap<>();
        for (UUID id : players) {
            ordered.put(id, points.get(id));
        }
        return ordered;
    }

    /** The place (1: the first) of each player of these places, the first of their group for a tie. */
    static Map<UUID, Integer> places(List<List<UUID>> places) {
        Map<UUID, Integer> place = new LinkedHashMap<>();
        int at = 1;
        for (List<UUID> group : places) {
            int counted = 0;
            for (UUID id : group) {
                if (!place.containsKey(id)) {
                    place.put(id, at);
                    counted++;
                }
            }
            at += counted;
        }
        return place;
    }
}
