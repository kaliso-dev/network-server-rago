package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

/**
 * How the Rago Cup splits the players of a round into games of its mode. Pure, for the tests.
 *
 * <p>As few games as hold everyone, of near the same size (a mode of fixed size: games of exactly
 * that size, the others sit the round out with a bye). The players are dealt by their place in the
 * standings as cards in a snake (1 2 3 3 2 1 1 2 3...): every game gets as strong a field, and the
 * leaders meet the others instead of each other. In a mode of teams the players of a game are dealt
 * into its teams the same way.
 */
final class CupGroups {

    private CupGroups() {
    }

    /**
     * The sizes of the games of a round of n players, each of size players at most and min at
     * least, the bigger first; exact: each of exactly size (the others get a bye). Empty when not
     * even one game can be played.
     */
    static List<Integer> sizes(int n, int size, int min, boolean exact) {
        List<Integer> sizes = new ArrayList<>();
        if (size < 1 || n < Math.max(1, min) || (exact && n < size)) {
            return sizes;
        }
        if (exact) {
            for (int i = 0; i < n / size; i++) {
                sizes.add(size);
            }
            return sizes;
        }
        int games = (n + size - 1) / size;
        // fewer games when the smallest would be too small: then a few sit out
        while (games > 1 && n / games < min) {
            games--;
        }
        int playing = Math.min(n, games * size);
        for (int i = 0; i < games; i++) {
            sizes.add(playing / games + (i < playing % games ? 1 : 0));
        }
        return sizes;
    }

    /** The players the sizes leave out: as many as are over, those with the fewest byes first, drawn among equals. */
    static <T> List<T> byes(List<T> players, List<Integer> sizes, ToIntFunction<T> byesSoFar, Random random) {
        int seats = 0;
        for (int size : sizes) {
            seats += size;
        }
        int over = Math.max(0, players.size() - seats);
        List<T> drawn = new ArrayList<>(players);
        Collections.shuffle(drawn, random);
        // stable: the draw decides among those with as many byes
        drawn.sort((a, b) -> Integer.compare(byesSoFar.applyAsInt(a), byesSoFar.applyAsInt(b)));
        return new ArrayList<>(drawn.subList(0, over));
    }

    /**
     * The players, best first, dealt into games of these sizes in a snake: the first of each game,
     * then the second back the other way, and so on; a full game is skipped.
     */
    static <T> List<List<T>> deal(List<T> seeded, List<Integer> sizes) {
        List<List<T>> games = new ArrayList<>();
        for (int i = 0; i < sizes.size(); i++) {
            games.add(new ArrayList<T>());
        }
        if (games.isEmpty()) {
            return games;
        }
        int next = 0;
        boolean forward = true;
        while (next < seeded.size()) {
            boolean placed = false;
            for (int k = 0; k < games.size() && next < seeded.size(); k++) {
                int index = forward ? k : games.size() - 1 - k;
                if (games.get(index).size() < sizes.get(index)) {
                    games.get(index).add(seeded.get(next++));
                    placed = true;
                }
            }
            forward = !forward;
            if (!placed) {
                // every game full: those left over are not dealt
                break;
            }
        }
        return games;
    }

    /** The players of one game, best first, dealt into this many teams in a snake. */
    static <T> List<List<T>> teams(List<T> seeded, int teams) {
        List<Integer> sizes = new ArrayList<>();
        for (int i = 0; i < teams; i++) {
            sizes.add(seeded.size() / teams + (i < seeded.size() % teams ? 1 : 0));
        }
        return deal(seeded, sizes);
    }

    /** The choice with the most votes (index in the choices), the first listed among equals; 0 without votes. */
    static int voted(int choices, Iterable<Integer> votes) {
        int[] count = new int[Math.max(1, choices)];
        for (Integer vote : votes) {
            if (vote != null && vote >= 0 && vote < count.length) {
                count[vote]++;
            }
        }
        int best = 0;
        for (int i = 1; i < count.length; i++) {
            if (count[i] > count[best]) {
                best = i;
            }
        }
        return best;
    }
}
