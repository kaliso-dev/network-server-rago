package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The ELO given back after a ban for cheating (classe.remboursement: of config.yml), as the ranked
 * communities do: a ban whose reason holds one of the words of {@code raisons} gives back, to each
 * player who lost a ranked game against the banned player in the last {@code jours} days of this
 * season, the ELO that game took from them. Every ranked mode, Bed Wars or not; once per game (an
 * unban takes nothing back); the loss itself stays in the stats. The games are kept in each profile
 * ({@link PlayerStats.RankedGame}); 0 days keeps none and gives nothing back.
 */
final class EloRefunds {

    /** The days of games a ban looks back on, when left out. */
    static final int DEFAULT_DAYS = 7;
    /** The most days that can be set. */
    static final int MAX_DAYS = 30;
    /** The words of a reason of ban for cheating, when left out (the staff menu's reason is "Cheating"). */
    static final List<String> DEFAULT_WORDS = Collections.unmodifiableList(Arrays.asList("cheat", "hack", "triche"));

    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    private final int days;
    private final List<String> words;

    EloRefunds(int days, List<String> words) {
        this.days = Math.max(0, Math.min(MAX_DAYS, days));
        List<String> lower = new ArrayList<>();
        for (String word : words) {
            String one = word == null ? "" : word.trim().toLowerCase(Locale.ROOT);
            if (!one.isEmpty() && !lower.contains(one)) {
                lower.add(one);
            }
        }
        this.words = Collections.unmodifiableList(lower);
    }

    static EloRefunds defaults() {
        return new EloRefunds(DEFAULT_DAYS, DEFAULT_WORDS);
    }

    /** classe.remboursement: jours (0 to 30, 0: never), raisons (the words of a reason of ban for cheating). */
    static EloRefunds read(ConfigurationSection section) {
        if (section == null) {
            return defaults();
        }
        int days = DEFAULT_DAYS;
        if (section.isSet("jours")) {
            if (!section.isInt("jours") || section.getInt("jours") < 0 || section.getInt("jours") > MAX_DAYS) {
                throw new IllegalArgumentException("classe.remboursement.jours: the days of games a ban for cheating looks back"
                        + " on, from 0 (never) to " + MAX_DAYS);
            }
            days = section.getInt("jours");
        }
        List<String> words = DEFAULT_WORDS;
        if (section.isSet("raisons")) {
            if (!section.isList("raisons")) {
                throw new IllegalArgumentException("classe.remboursement.raisons: a list of words, as [cheat, hack]");
            }
            words = new ArrayList<>();
            for (Object each : section.getList("raisons")) {
                if (!(each instanceof String) || ((String) each).trim().isEmpty()) {
                    throw new IllegalArgumentException("classe.remboursement.raisons: \"" + each + "\" is not a word");
                }
                words.add((String) each);
            }
        }
        return new EloRefunds(days, words);
    }

    /** The days of games a ban for cheating looks back on: 0, never. */
    int days() {
        return days;
    }

    /** The words of a reason of ban for cheating, in lower case. */
    List<String> words() {
        return words;
    }

    /** The oldest game a profile keeps at this time: none at 0 days. */
    long oldest(long now) {
        return days <= 0 ? Long.MAX_VALUE : now - days * DAY_MILLIS;
    }

    /** True for a reason of ban for cheating: it holds one of the words, whatever the case. */
    boolean forCheating(String reason) {
        if (days <= 0 || reason == null) {
            return false;
        }
        String lower = reason.toLowerCase(Locale.ROOT);
        for (String word : words) {
            if (lower.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** What a ban gives back to one player: the games and the ELO they took. */
    static final class Due {
        final PlayerStats stats;
        final List<PlayerStats.RankedGame> games = new ArrayList<>();
        int elo;

        Due(PlayerStats stats) {
            this.stats = stats;
        }
    }

    /**
     * The ranked games each player lost against the banned player, in this season and in the days
     * looked back on, whose ELO was not given back yet. Changes nothing.
     */
    List<Due> due(Collection<PlayerStats> everyone, UUID banned, long now, int season) {
        List<Due> result = new ArrayList<>();
        if (days <= 0 || banned == null) {
            return result;
        }
        long oldest = oldest(now);
        for (PlayerStats stats : everyone) {
            if (banned.equals(stats.id())) {
                continue;
            }
            Due due = null;
            for (PlayerStats.RankedGame game : stats.rankedGames()) {
                if (game.refunded || game.change >= 0 || game.season != season || game.when < oldest
                        || !game.opponents.contains(banned)) {
                    continue;
                }
                if (due == null) {
                    due = new Due(stats);
                    result.add(due);
                }
                due.games.add(game);
                due.elo -= game.change;
            }
        }
        return result;
    }

    /** What the player reads of the ELO given back to them. */
    static String told(int elo, int games) {
        return ChatColor.GREEN + "+" + elo + " ELO given back" + ChatColor.GRAY + ": " + games + " ranked game"
                + (games == 1 ? "" : "s") + " you lost against a player since banned for cheating.";
    }

    /** What the staff reads after a ban for cheating that gave ELO back. */
    static String staffLine(int players, int elo, String banned) {
        return "ELO given back to " + players + " player" + (players == 1 ? "" : "s") + " (+" + elo + " in all) for the ranked"
                + " games they lost against " + banned + ".";
    }
}
