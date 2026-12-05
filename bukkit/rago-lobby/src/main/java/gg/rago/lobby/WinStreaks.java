package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The win streaks told live (series: of config.yml), for the games that move them (from the queue:
 * not a /duel, not a game with RagoBot). After a win, the winner reads their streak in the mode and
 * their best; after a loss, the streak they lost (from 2). At each step of {@code annonces} the whole
 * server hears of the streak, and of a streak of at least {@code fin-annoncee} that a loss ended,
 * with who ended it in a 1v1.
 */
final class WinStreaks {

    /** The steps the whole server hears of, when left out. */
    static final List<Integer> DEFAULT_STEPS = Collections.unmodifiableList(Arrays.asList(10, 15, 20, 25, 30, 40, 50, 75, 100));
    /** The streaks whose end the whole server hears of, from this many, when left out. */
    static final int DEFAULT_ENDED = 10;
    /** The highest step or end that can be set: more than anyone wins in a row. */
    static final int MAX = 10_000;
    /** The streak a loss tells the player they lost, from this many. */
    static final int TOLD_LOST = 2;

    private final List<Integer> steps;
    private final int ended;

    WinStreaks(List<Integer> steps, int ended) {
        this.steps = Collections.unmodifiableList(new ArrayList<>(new TreeSet<>(steps)));
        this.ended = ended;
    }

    static WinStreaks defaults() {
        return new WinStreaks(DEFAULT_STEPS, DEFAULT_ENDED);
    }

    /** series: annonces (the steps, from 2 to 10000), fin-annoncee (0: never; else from 2 to 10000). */
    static WinStreaks read(ConfigurationSection section) {
        if (section == null) {
            return defaults();
        }
        List<Integer> steps = DEFAULT_STEPS;
        if (section.isSet("annonces")) {
            if (!section.isList("annonces")) {
                throw new IllegalArgumentException("series.annonces: a list of win streaks, as [10, 25, 50]");
            }
            steps = new ArrayList<>();
            for (Object each : section.getList("annonces")) {
                if (!(each instanceof Integer) || (Integer) each < 2 || (Integer) each > MAX) {
                    throw new IllegalArgumentException("series.annonces: \"" + each + "\" is not a win streak from 2 to " + MAX);
                }
                steps.add((Integer) each);
            }
        }
        int ended = DEFAULT_ENDED;
        if (section.isSet("fin-annoncee")) {
            if (!section.isInt("fin-annoncee")) {
                throw new IllegalArgumentException("series.fin-annoncee: a number, 0 (never) or from 2 to " + MAX);
            }
            ended = section.getInt("fin-annoncee");
            if (ended != 0 && (ended < 2 || ended > MAX)) {
                throw new IllegalArgumentException("series.fin-annoncee: 0 (never) or from 2 to " + MAX);
            }
        }
        return new WinStreaks(steps, ended);
    }

    List<Integer> steps() {
        return steps;
    }

    int ended() {
        return ended;
    }

    /** True if the whole server hears of a streak that reached this. */
    boolean heard(int streak) {
        return steps.contains(streak);
    }

    /** True if the whole server hears that a streak this long ended. */
    boolean endHeard(int streak) {
        return ended > 0 && streak >= ended;
    }

    /**
     * To the winner: "Win streak: 5 in Sumo (best: 8)", or "(new best!)" when it beats {@code bestBefore},
     * their best before this game (a first win is no record).
     */
    static String won(int streak, int bestBefore, String mode) {
        return Brand.ACCENT + "Win streak: " + ChatColor.WHITE + ChatColor.BOLD + streak + ChatColor.GRAY + " in " + mode
                + (streak > bestBefore && streak > 1 ? ChatColor.GREEN + " (new best!)"
                        : ChatColor.GRAY + " (best: " + Math.max(streak, bestBefore) + ")");
    }

    /** To the loser of a streak of {@link #TOLD_LOST} or more: "Your win streak of 5 in Sumo ended." */
    static String lost(int streak, String mode) {
        return ChatColor.GRAY + "Your win streak of " + ChatColor.WHITE + streak + ChatColor.GRAY + " in " + mode + " ended.";
    }

    /** To everyone: "STREAK! [VIP] Alice is on a 10 win streak in Sumo!" ({@code who} as the chat shows them). */
    static String reached(String who, int streak, String mode) {
        return Brand.ACCENT + "" + ChatColor.BOLD + "STREAK! " + who + ChatColor.GRAY + " is on a " + ChatColor.GOLD
                + ChatColor.BOLD + streak + ChatColor.GRAY + " win streak in " + ChatColor.WHITE + mode + ChatColor.GRAY + "!";
    }

    /** To everyone: "STREAK ENDED! Bob ended Alice's 12 win streak in Sumo!"; without {@code by}: "Alice's 12 win streak in Sumo ended!". */
    static String endedBy(String who, int streak, String mode, String by) {
        String streakText = ChatColor.GRAY + "'s " + ChatColor.GOLD + ChatColor.BOLD + streak + ChatColor.GRAY + " win streak in "
                + ChatColor.WHITE + mode;
        return Brand.ACCENT + "" + ChatColor.BOLD + "STREAK ENDED! " + (by == null
                ? who + streakText + ChatColor.GRAY + " ended!"
                : by + ChatColor.GRAY + " ended " + who + streakText + ChatColor.GRAY + "!");
    }
}
