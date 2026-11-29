package gg.rago.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiPredicate;

/**
 * A 1v2 in turn (Abel, 29/11: « des mods 2v2 a 3 »): rounds where one player plays alone against
 * the others, as in a 2v2 when the teammate has just died. Each player who may play alone does so
 * in turn, in the order drawn at the start (a party of 3, or three strangers: all three; a party of
 * two with a stranger: the stranger only, the friends play together). A round won alone gives
 * {@link Settings#pointsAlone} points to that player, won by the others {@link Settings#pointsDuo}
 * to each of them; after the last round, the most points win (then the rounds won alone). No
 * Bukkit here: the players are whatever T is (their UUID in the game). Shared by the 1v2 of
 * RagoBedwars (Bed Fight, Top BedFight) and of RagoPractice (Block Placement).
 */
public final class LoneRotation<T> implements TeamRounds<T> {

    /**
     * The points of a round, and how many rounds: starting values, to set in game with Abel. The
     * rounds are a multiple of the players who may play alone, so that each plays alone as often.
     */
    public static final class Settings {
        public final int rounds;
        public final int pointsAlone;
        public final int pointsDuo;

        public Settings(int rounds, int pointsAlone, int pointsDuo) {
            this.rounds = rounds;
            this.pointsAlone = pointsAlone;
            this.pointsDuo = pointsDuo;
        }

        /** What is wrong with these numbers of config.yml (the key of each in the message), or null. */
        public static String check(int rounds, int pointsAlone, int pointsDuo) {
            if (rounds < 1 || rounds > MAX_ROUNDS) {
                return "rounds: from 1 to " + MAX_ROUNDS;
            }
            if (pointsAlone < 0 || pointsAlone > MAX_POINTS) {
                return "points alone: from 0 to " + MAX_POINTS;
            }
            if (pointsDuo < 0 || pointsDuo > MAX_POINTS) {
                return "points of the duo: from 0 to " + MAX_POINTS;
            }
            return null;
        }
    }

    /** At most this many rounds in a game. */
    public static final int MAX_ROUNDS = 30;
    /** At most this many points for a round. */
    public static final int MAX_POINTS = 10;

    private final List<T> players;
    private final List<T> turns;
    private final Settings settings;
    private final Map<T, Integer> points = new LinkedHashMap<>();
    private final Map<T, Integer> winsAlone = new LinkedHashMap<>();
    /** The round being played, from 1; past the last once the game is over. */
    private int round = 1;

    /**
     * Who may play alone, in the order they do: those without a friend of their party among the
     * players, all of them when each has one (a party of 3: friends play together, as in Clutch
     * Scenario, the owner's choice of 22/11), in an order drawn at random.
     */
    public static <T> List<T> order(List<T> players, BiPredicate<T, T> sameParty, Random random) {
        List<T> free = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            boolean friend = false;
            for (int j = 0; j < players.size() && !friend; j++) {
                friend = i != j && sameParty.test(players.get(i), players.get(j));
            }
            if (!friend) {
                free.add(players.get(i));
            }
        }
        if (free.isEmpty()) {
            free.addAll(players);
        }
        Collections.shuffle(free, random);
        return free;
    }

    /**
     * The players of the game, in their order; who may play alone, in the order they do (each one
     * of the players: the first plays alone in the first round).
     */
    public LoneRotation(List<T> players, List<T> turns, Settings settings) {
        if (players.size() < 2) {
            throw new IllegalArgumentException("a 1v2 needs two players at least");
        }
        if (turns.isEmpty() || !players.containsAll(turns)) {
            throw new IllegalArgumentException("who plays alone must be among the players");
        }
        this.players = Collections.unmodifiableList(new ArrayList<>(players));
        this.turns = Collections.unmodifiableList(new ArrayList<>(turns));
        this.settings = settings;
        for (T player : players) {
            points.put(player, 0);
            winsAlone.put(player, 0);
        }
    }

    /** The players, in their order. */
    public List<T> players() {
        return players;
    }

    /** True if more than one player plays alone in turn (else the same one plays alone each round). */
    public boolean rotates() {
        return turns.size() > 1;
    }

    /** The round being played, from 1. */
    public int round() {
        return Math.min(round, settings.rounds);
    }

    public int rounds() {
        return settings.rounds;
    }

    public Settings settings() {
        return settings;
    }

    /** True once the last round has been played. */
    public boolean over() {
        return round > settings.rounds;
    }

    /** Who plays alone this round. */
    public T alone() {
        return turns.get((round() - 1) % turns.size());
    }

    /** The one alone (team 0), the others together (team 1). */
    @Override
    public List<List<T>> teams() {
        return Arrays.asList(Collections.singletonList(alone()), duo());
    }

    /** Won by the one alone (team 0) or by the others (team 1); null: nobody. */
    @Override
    public boolean wonBy(Integer team) {
        return won(team == null ? null : team == 0);
    }

    /** Who plays alone in the round after this one (the same one when nobody else may). */
    public T next() {
        return turns.get(round() % turns.size());
    }

    /** The others, together this round, in the players' order. */
    public List<T> duo() {
        List<T> duo = new ArrayList<>(players);
        duo.remove(alone());
        return duo;
    }

    /**
     * This round is over: won by the player alone (true) or by the others (false); null: nobody won
     * it (a draw, no point). Returns true if it was the last round.
     */
    public boolean won(Boolean byAlone) {
        if (over()) {
            throw new IllegalStateException("the game is over");
        }
        if (byAlone != null) {
            if (byAlone) {
                T alone = alone();
                points.put(alone, points.get(alone) + settings.pointsAlone);
                winsAlone.put(alone, winsAlone.get(alone) + 1);
            } else {
                for (T player : duo()) {
                    points.put(player, points.get(player) + settings.pointsDuo);
                }
            }
        }
        round++;
        return over();
    }

    public int points(T player) {
        Integer count = points.get(player);
        return count == null ? 0 : count;
    }

    /** The rounds this player won alone. */
    public int winsAlone(T player) {
        Integer count = winsAlone.get(player);
        return count == null ? 0 : count;
    }

    /** The points of each player, in the players' order. */
    public Map<T, Integer> scores() {
        return Collections.unmodifiableMap(points);
    }

    /** The players from the best: the most points, then the most rounds won alone, then their order. */
    public List<T> top() {
        List<T> top = new ArrayList<>(players);
        top.sort((a, b) -> {
            int byPoints = Integer.compare(points(b), points(a));
            return byPoints != 0 ? byPoints : Integer.compare(winsAlone(b), winsAlone(a));
        });
        return top;
    }

    /**
     * Who wins the game, among these players still in it (in the players' order): the most points,
     * then the most rounds won alone; all of them if they are level (then nobody beat anyone: see
     * {@link #draw}).
     */
    public List<T> winners(List<T> among) {
        List<T> best = new ArrayList<>();
        for (T player : players) {
            if (!among.contains(player)) {
                continue;
            }
            if (best.isEmpty()) {
                best.add(player);
                continue;
            }
            T first = best.get(0);
            int byPoints = Integer.compare(points(player), points(first));
            int compared = byPoints != 0 ? byPoints : Integer.compare(winsAlone(player), winsAlone(first));
            if (compared > 0) {
                best.clear();
                best.add(player);
            } else if (compared == 0) {
                best.add(player);
            }
        }
        return best;
    }

    /** True if these players still in the game (two or more) are all level: a draw. */
    public boolean draw(List<T> among) {
        return among.size() > 1 && winners(among).size() == among.size();
    }
}
