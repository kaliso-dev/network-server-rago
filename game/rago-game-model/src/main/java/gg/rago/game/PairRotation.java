package gg.rago.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The 2v2 where each plays with each (Abel, 29/11: « des mods 2v2 a 3 », the Rotation 2v2 of a
 * party of three with RagoBot): four players, the teams change at each round so that each one
 * plays with each of the three others in turn. With the players A, B, C, D: A and B against C and
 * D, then A and C against B and D, then A and D against B and C, and again. A round won gives a
 * point to each of its winners; after the last round, the most rounds won win. No Bukkit here.
 */
public final class PairRotation<T> implements TeamRounds<T> {

    public static final int PLAYERS = 4;
    /** The ways to split four players in two teams of two. */
    public static final int PAIRINGS = 3;
    public static final int MAX_ROUNDS = 30;

    private final List<T> players;
    private final int rounds;
    private final Map<T, Integer> wins = new LinkedHashMap<>();
    private int round = 1;

    public PairRotation(List<T> players, int rounds) {
        if (players.size() != PLAYERS || players.contains(null) || new java.util.HashSet<>(players).size() != PLAYERS) {
            throw new IllegalArgumentException("a 2v2 in turn needs four players");
        }
        String problem = check(rounds);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        this.players = Collections.unmodifiableList(new ArrayList<>(players));
        this.rounds = rounds;
        for (T player : players) {
            wins.put(player, 0);
        }
    }

    /** What is wrong with these rounds, or null. */
    public static String check(int rounds) {
        return rounds < 1 || rounds > MAX_ROUNDS ? "rounds: from 1 to " + MAX_ROUNDS : null;
    }

    @Override
    public List<T> players() {
        return players;
    }

    @Override
    public int round() {
        return Math.min(round, rounds);
    }

    @Override
    public int rounds() {
        return rounds;
    }

    @Override
    public boolean over() {
        return round > rounds;
    }

    /** The teams of this round: the first player with the second, the third, the fourth in turn, against the two others. */
    @Override
    public List<List<T>> teams() {
        T partner = players.get(1 + (round() - 1) % PAIRINGS);
        List<T> others = new ArrayList<>(players);
        others.remove(players.get(0));
        others.remove(partner);
        return Arrays.asList(Arrays.asList(players.get(0), partner), others);
    }

    @Override
    public boolean wonBy(Integer team) {
        if (over()) {
            throw new IllegalStateException("the game is over");
        }
        if (team != null) {
            for (T player : teams().get(team)) {
                wins.put(player, wins.get(player) + 1);
            }
        }
        round++;
        return over();
    }

    /** The rounds this player won. */
    @Override
    public int points(T player) {
        Integer count = wins.get(player);
        return count == null ? 0 : count;
    }

    @Override
    public List<T> top() {
        List<T> top = new ArrayList<>(players);
        top.sort((a, b) -> Integer.compare(points(b), points(a)));
        return top;
    }

    @Override
    public List<T> winners(List<T> among) {
        int best = -1;
        for (T player : players) {
            if (among.contains(player)) {
                best = Math.max(best, points(player));
            }
        }
        List<T> winners = new ArrayList<>();
        for (T player : players) {
            if (among.contains(player) && points(player) == best) {
                winners.add(player);
            }
        }
        return winners;
    }

    @Override
    public boolean draw(List<T> among) {
        return among.size() > 1 && winners(among).size() == among.size();
    }
}
