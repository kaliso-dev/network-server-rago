package gg.rago.lobby;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.bukkit.Material;

/**
 * The achievements (/achievements): each has five tiers, reached with what the stats already count
 * (wins, games, kills, final kills, beds, the best win streak, the Network level, the daily reward
 * streak, the modes played, the ranked wins, the highest ELO, friends, cosmetics). A tier reached
 * stays reached, even after a reset of the stats. Tier n gives 5 x n achievement points (75 for the
 * five), and, reached while playing, ten Rago Points per achievement point; the tiers a player had
 * already reached the first time achievements looked at their stats give their achievement points
 * only, so as not to pour Rago Points on everyone at once (choice of Claude, 5/12).
 */
final class Achievements {

    /** The tiers of every achievement. */
    static final int TIERS = 5;
    /** Achievement points of tier n: n times this. */
    static final int POINTS_PER_TIER = 5;
    /** Rago Points of a tier reached while playing, per achievement point. */
    static final int RAGO_POINTS_PER_POINT = 10;

    private Achievements() {
    }

    /** What the stats alone do not tell: the Network level, and which modes are ranked. */
    static final class Context {
        final int level;
        final Predicate<String> ranked;

        Context(int level, Predicate<String> ranked) {
            this.level = level;
            this.ranked = ranked;
        }
    }

    /** What an achievement counts, from a player's stats. */
    interface Counter {
        int count(PlayerStats stats, Context context);
    }

    /** The achievements, in the order of the menu. Their ids are in the players' files: never change one. */
    enum Achievement {
        WINNER("winner", "Winner", Material.GOLD_SWORD, "Win %s games", new int[] {10, 50, 250, 1000, 5000},
                (stats, context) -> stats.wins(StatsPeriod.ALL, null, "", "")),
        REGULAR("regular", "Regular", Material.PAPER, "Play %s games", new int[] {25, 100, 500, 2500, 10000},
                (stats, context) -> stats.games()),
        FIGHTER("fighter", "Fighter", Material.IRON_SWORD, "Get %s kills", new int[] {50, 250, 1000, 5000, 20000},
                (stats, context) -> stats.kills(StatsPeriod.ALL, null, "", "")),
        FINISHER("finisher", "Finisher", Material.DIAMOND_SWORD, "Get %s final kills", new int[] {10, 50, 250, 1000, 5000},
                (stats, context) -> stats.finalKills()),
        BED_BREAKER("beds", "Bed Breaker", Material.BED, "Break %s beds", new int[] {5, 25, 100, 500, 2000},
                (stats, context) -> stats.beds()),
        ON_FIRE("streak", "On Fire", Material.BLAZE_POWDER, "Win %s games in a row in a mode", new int[] {5, 10, 20, 35, 50},
                (stats, context) -> stats.best(StatsPeriod.ALL, null, "", "")),
        RANKED("ranked", "Contender", Material.DIAMOND, "Win %s ranked games", new int[] {5, 25, 100, 500, 2000},
                Achievements::rankedWins),
        CLIMBER("elo", "Climber", Material.EMERALD, "Reach %s ELO in a ranked mode", new int[] {100, 200, 300, 500, 700},
                Achievements::highestElo),
        EXPLORER("modes", "Explorer", Material.COMPASS, "Play %s different modes", new int[] {3, 6, 10, 15, 20},
                Achievements::modesPlayed),
        VETERAN("level", "Veteran", Material.EXP_BOTTLE, "Reach Network level %s", new int[] {5, 10, 25, 50, 100},
                (stats, context) -> context.level),
        FAITHFUL("daily", "Faithful", Material.CHEST, "Claim the daily reward %s days in a row", new int[] {3, 7, 14, 30, 60},
                (stats, context) -> stats.dailyStreak()),
        FRIENDLY("friends", "Friendly", Material.CAKE, "Have %s friends", new int[] {1, 5, 10, 25, 50},
                (stats, context) -> stats.friends().size()),
        COLLECTOR("cosmetics", "Collector", Material.NAME_TAG, "Own %s cosmetics", new int[] {1, 5, 10, 25, 50},
                (stats, context) -> stats.cosmetics().size());

        private final String id;
        private final String title;
        private final Material icon;
        private final String goal;
        private final int[] steps;
        private final Counter counter;

        Achievement(String id, String title, Material icon, String goal, int[] steps, Counter counter) {
            this.id = id;
            this.title = title;
            this.icon = icon;
            this.goal = goal;
            this.steps = steps;
            this.counter = counter;
        }

        String id() {
            return id;
        }

        String title() {
            return title;
        }

        Material icon() {
            return icon;
        }

        /** What tier n (1 to 5) asks: "Win 250 games". */
        String goal(int tier) {
            return String.format(java.util.Locale.US, goal, String.format(java.util.Locale.US, "%,d", step(tier)));
        }

        /** The count tier n (1 to 5) asks. */
        int step(int tier) {
            return steps[tier - 1];
        }

        int count(PlayerStats stats, Context context) {
            return counter.count(stats, context);
        }

        /** The tier this count reaches: 0 to 5. */
        int tierOf(int count) {
            int tier = 0;
            while (tier < TIERS && count >= steps[tier]) {
                tier++;
            }
            return tier;
        }

        static Achievement of(String id) {
            for (Achievement achievement : values()) {
                if (achievement.id.equals(id)) {
                    return achievement;
                }
            }
            return null;
        }
    }

    /** A tier newly reached: the achievement, the tier before and the tier now. */
    static final class Reached {
        final Achievement achievement;
        final int from;
        final int to;

        Reached(Achievement achievement, int from, int to) {
            this.achievement = achievement;
            this.from = from;
            this.to = to;
        }

        /** The achievement points of the tiers reached: from + 1 to {@code to}. */
        int points() {
            return pointsUpTo(to) - pointsUpTo(from);
        }
    }

    /** The achievement points of the tiers 1 to n of an achievement: 5, 15, 30, 50, 75. */
    static int pointsUpTo(int tier) {
        return POINTS_PER_TIER * tier * (tier + 1) / 2;
    }

    /** The achievement points of these tiers reached (by achievement id; an id no longer known: none). */
    static int points(Map<String, Integer> reached) {
        int total = 0;
        for (Map.Entry<String, Integer> entry : reached.entrySet()) {
            if (Achievement.of(entry.getKey()) != null) {
                total += pointsUpTo(Math.max(0, Math.min(TIERS, entry.getValue())));
            }
        }
        return total;
    }

    /** The achievement points of every tier of every achievement. */
    static int maxPoints() {
        return Achievement.values().length * pointsUpTo(TIERS);
    }

    /** The tiers of these achievements reached (by id), out of every tier of every achievement. */
    static int tiers(Map<String, Integer> reached) {
        int total = 0;
        for (Map.Entry<String, Integer> entry : reached.entrySet()) {
            if (Achievement.of(entry.getKey()) != null) {
                total += Math.max(0, Math.min(TIERS, entry.getValue()));
            }
        }
        return total;
    }

    /** The tiers the player's stats reach now beyond the ones they had reached, in the order of the menu. */
    static List<Reached> reached(PlayerStats stats, Context context) {
        List<Reached> reached = new ArrayList<>();
        for (Achievement achievement : Achievement.values()) {
            int before = stats.achievement(achievement.id());
            int now = achievement.tierOf(achievement.count(stats, context));
            if (now > before) {
                reached.add(new Reached(achievement, before, now));
            }
        }
        return reached;
    }

    /** I, II, III, IV or V. */
    static String roman(int tier) {
        String[] all = {"", "I", "II", "III", "IV", "V"};
        return tier >= 0 && tier < all.length ? all[tier] : String.valueOf(tier);
    }

    private static int rankedWins(PlayerStats stats, Context context) {
        int total = 0;
        for (Map.Entry<String, ModeStats> entry : stats.modes().entrySet()) {
            if (context.ranked.test(entry.getKey())) {
                total += entry.getValue().wins(StatsPeriod.ALL, "", "");
            }
        }
        return total;
    }

    private static int highestElo(PlayerStats stats, Context context) {
        int best = 0;
        for (Map.Entry<String, ModeStats> entry : stats.modes().entrySet()) {
            if (context.ranked.test(entry.getKey())) {
                // the best of the season, even if it went down since
                best = Math.max(best, Math.max(entry.getValue().elo, entry.getValue().peakElo));
            }
        }
        return best;
    }

    private static int modesPlayed(PlayerStats stats, Context context) {
        int played = 0;
        for (ModeStats mode : stats.modes().values()) {
            if (mode.games() > 0) {
                played++;
            }
        }
        return played;
    }
}
