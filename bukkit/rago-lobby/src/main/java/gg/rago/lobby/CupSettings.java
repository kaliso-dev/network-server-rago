package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * coupe-rago: of config.yml, the Rago Cup: an evening event of our own modes, hosted with /cup host.
 * Bad values stop the cup alone (the lobby says why), not the lobby.
 */
final class CupSettings {

    /** One round: the modes it may be played in (two or more: a vote), and its weight (x2: counts double). */
    static final class Round {
        final List<String> choices;
        final int factor;

        Round(List<String> choices, int factor) {
            this.choices = Collections.unmodifiableList(new ArrayList<>(choices));
            this.factor = factor;
        }

        boolean vote() {
            return choices.size() > 1;
        }
    }

    final boolean enabled;
    final int minPlayers;
    final int maxPlayers;
    final int registrationSeconds;
    final int breakSeconds;
    final int roundMinutes;
    /** The games of a round played at once at most; the others start as these end (the game worlds are counted). */
    final int maxGames;
    /** A player may still register until this many rounds have started (0: only during the registration). */
    final int lateRounds;
    /** Before the last round, only this many of the best stay in the games: the others are eliminated. */
    final int qualifiers;
    final CupPoints points;
    final int xpWinner;
    final int xpSecond;
    final int xpThird;
    final int xpPlayed;
    final List<Round> rounds;
    final String finalMode;

    CupSettings(boolean enabled, int minPlayers, int maxPlayers, int registrationSeconds, int breakSeconds, int roundMinutes,
            int maxGames, int lateRounds, int qualifiers, CupPoints points, int xpWinner, int xpSecond, int xpThird, int xpPlayed,
            List<Round> rounds, String finalMode) {
        this.enabled = enabled;
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
        this.registrationSeconds = registrationSeconds;
        this.breakSeconds = breakSeconds;
        this.roundMinutes = roundMinutes;
        this.maxGames = maxGames;
        this.lateRounds = lateRounds;
        this.qualifiers = qualifiers;
        this.points = points;
        this.xpWinner = xpWinner;
        this.xpSecond = xpSecond;
        this.xpThird = xpThird;
        this.xpPlayed = xpPlayed;
        this.rounds = Collections.unmodifiableList(new ArrayList<>(rounds));
        this.finalMode = finalMode;
    }

    /** The rounds and the final: 5 by default. */
    int totalRounds() {
        return rounds.size() + 1;
    }

    /** Every mode the cup may play, its rounds' and its final's. */
    Set<String> modes() {
        Set<String> modes = new LinkedHashSet<>();
        for (Round round : rounds) {
            modes.addAll(round.choices);
        }
        modes.add(finalMode);
        return modes;
    }

    /**
     * The id of every mode the cup plays starts with it: the cup's own copies of our modes (cache:
     * true in config.yml), whose games are closed to the queues and whose stats are their own.
     */
    static final String PREFIX = "cup-";

    /** True for the id of a mode only the cup plays. */
    static boolean cupMode(String modeId) {
        return modeId != null && modeId.startsWith(PREFIX) && modeId.length() > PREFIX.length();
    }

    /**
     * The rounds of a cup without coupe-rago: in config.yml: the four modes of Abel's list (Bridge
     * Race, Rising Void, Top Bridge FFA, Fireball Royale), then the last round, after the cut, voted
     * by the eliminated players and counted double. The final comes after them (finale).
     */
    static final List<String> DEFAULT_ROUNDS = Collections.unmodifiableList(Arrays.asList(
            "cup-bridge-race",
            "cup-rising-void",
            "cup-top-bridge-ffa",
            "x2 cup-fireball-royale cup-battle-royale cup-sky-claim"));

    static CupSettings read(ConfigurationSection section) {
        String at = "coupe-rago.";
        boolean enabled = section == null || section.getBoolean("actif", true);
        int min = bounded(section, at, "joueurs-min", 4, 2, 100);
        int max = bounded(section, at, "joueurs-max", 32, min, 100);
        int registration = bounded(section, at, "inscription-secondes", 180, 10, 1800);
        int pause = bounded(section, at, "pause-secondes", 45, 10, 600);
        int minutes = bounded(section, at, "manche-minutes-max", 15, 2, 60);
        int games = bounded(section, at, "parties-max", 6, 1, 32);
        int late = bounded(section, at, "arrivee-tardive-manches", 1, 0, 10);
        int qualifiers = bounded(section, at, "qualifies", 16, 2, 100);
        int first = bounded(section, at, "points-premier", 15, 1, 1000);
        int last = bounded(section, at, "points-dernier", 3, 0, first);
        int perKill = bounded(section, at, "points-kill", 1, 0, 100);
        int maxKills = bounded(section, at, "kills-max", 5, 0, 100);
        int xpWinner = bounded(section, at, "xp-gagnant", 1000, 0, 100000);
        int xpSecond = bounded(section, at, "xp-deuxieme", 600, 0, 100000);
        int xpThird = bounded(section, at, "xp-troisieme", 400, 0, 100000);
        int xpPlayed = bounded(section, at, "xp-participation", 100, 0, 100000);
        List<String> lines = section == null || !section.isList("manches") ? DEFAULT_ROUNDS : section.getStringList("manches");
        List<Round> rounds = new ArrayList<>();
        for (String line : lines) {
            rounds.add(round(line));
        }
        if (rounds.isEmpty() || rounds.size() > 9) {
            throw new IllegalArgumentException(at + "manches: 1 to 9 rounds before the final");
        }
        String finalMode = section == null ? "cup-top-bed-fight" : section.getString("finale", "cup-top-bed-fight").trim();
        if (!finalMode.matches("[a-z0-9-]+") || !cupMode(finalMode)) {
            throw new IllegalArgumentException(at + "finale: the id of a cup mode of 2 teams of 1, as cup-top-bed-fight");
        }
        return new CupSettings(enabled, min, max, registration, pause, minutes, games, late, qualifiers,
                new CupPoints(first, last, perKill, maxKills), xpWinner, xpSecond, xpThird, xpPlayed, rounds, finalMode);
    }

    /** "x2 cup-battle-royale cup-fireball-royale": a vote between the two, the round counted double. */
    static Round round(String line) {
        List<String> choices = new ArrayList<>();
        int factor = 1;
        for (String word : line == null ? new String[0] : line.trim().split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (word.matches("x[1-3]")) {
                factor = word.charAt(1) - '0';
            } else if (word.matches("[a-z0-9-]+") && cupMode(word)) {
                // a mode twice in a vote: once
                if (!choices.contains(word)) {
                    choices.add(word);
                }
            } else {
                throw new IllegalArgumentException("coupe-rago.manches: \"" + line + "\": the ids of 1 to 5 cup modes"
                        + " (cup-...), x2 first for a round that counts double");
            }
        }
        if (choices.isEmpty() || choices.size() > 5) {
            throw new IllegalArgumentException("coupe-rago.manches: \"" + line + "\": the ids of 1 to 5 modes");
        }
        return new Round(choices, factor);
    }

    private static int bounded(ConfigurationSection section, String at, String key, int fallback, int min, int max) {
        if (section == null || !section.contains(key)) {
            return fallback;
        }
        if (!section.isInt(key)) {
            throw new IllegalArgumentException(at + key + ": a whole number from " + min + " to " + max);
        }
        int value = section.getInt(key);
        if (value < min || value > max) {
            throw new IllegalArgumentException(at + key + ": from " + min + " to " + max + " (not " + value + ")");
        }
        return value;
    }
}
