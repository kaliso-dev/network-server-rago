package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * What a ranked match found does before its game starts (classe: of config.yml), as on the Ranked
 * Bedwars servers (the analysis of 5/12, point 14): its players vote for the map among a few of the
 * mode's (vote-maps:), and in a game of two teams of players alone, two captains pick their team
 * mates in turn (draft:). See {@link PreGame}. Immutable.
 */
final class PreGameSettings {

    /** The modes whose ranked games start with a vote for the map, when left out. */
    static final List<String> DEFAULT_VOTE_MODES = Collections.unmodifiableList(
            Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4"));
    /** The modes whose ranked games start with the captains' draft, when left out. */
    static final List<String> DEFAULT_DRAFT_MODES = Collections.unmodifiableList(
            Arrays.asList("ranked-2v2", "ranked-3v3", "ranked-4v4"));
    /** The maps a vote offers, when left out. */
    static final int DEFAULT_MAPS = 5;
    /** The maps of a vote: one row of the menu at most. */
    static final int MAX_MAPS = 7;
    /** The seconds of the vote, and of each pick of the draft, when left out. */
    static final int DEFAULT_SECONDS = 10;
    static final int MIN_SECONDS = 3;
    static final int MAX_SECONDS = 60;

    private final Set<String> voteModes;
    private final int maps;
    private final int voteSeconds;
    private final Set<String> draftModes;
    private final int pickSeconds;

    PreGameSettings(Collection<String> voteModes, int maps, int voteSeconds, Collection<String> draftModes, int pickSeconds) {
        this.voteModes = Collections.unmodifiableSet(new LinkedHashSet<>(voteModes));
        this.maps = maps;
        this.voteSeconds = voteSeconds;
        this.draftModes = Collections.unmodifiableSet(new LinkedHashSet<>(draftModes));
        this.pickSeconds = pickSeconds;
    }

    static PreGameSettings defaults() {
        return new PreGameSettings(DEFAULT_VOTE_MODES, DEFAULT_MAPS, DEFAULT_SECONDS, DEFAULT_DRAFT_MODES, DEFAULT_SECONDS);
    }

    /**
     * classe: of config.yml (null: {@link #defaults()}): vote-maps (modes, maps 2 to 7, secondes)
     * and draft (modes, secondes: of each pick), seconds from 3 to 60. modes: [] turns it off.
     */
    static PreGameSettings read(ConfigurationSection classe) {
        ConfigurationSection vote = section(classe, "vote-maps", "modes, maps, secondes");
        ConfigurationSection draft = section(classe, "draft", "modes, secondes");
        return new PreGameSettings(modes(vote, "vote-maps", DEFAULT_VOTE_MODES),
                number(vote, "vote-maps", "maps", DEFAULT_MAPS, 2, MAX_MAPS),
                number(vote, "vote-maps", "secondes", DEFAULT_SECONDS, MIN_SECONDS, MAX_SECONDS),
                modes(draft, "draft", DEFAULT_DRAFT_MODES),
                number(draft, "draft", "secondes", DEFAULT_SECONDS, MIN_SECONDS, MAX_SECONDS));
    }

    private static ConfigurationSection section(ConfigurationSection classe, String key, String keys) {
        if (classe == null || !classe.isSet(key)) {
            return null;
        }
        if (!classe.isConfigurationSection(key)) {
            throw new IllegalArgumentException("classe." + key + ": a section (" + keys + ")");
        }
        return classe.getConfigurationSection(key);
    }

    private static List<String> modes(ConfigurationSection section, String where, List<String> otherwise) {
        if (section == null || !section.isSet("modes")) {
            return otherwise;
        }
        if (!section.isList("modes")) {
            throw new IllegalArgumentException("classe." + where + ".modes: a list of modes, as [ranked-2v2, ranked-3v3]"
                    + " ([] for none)");
        }
        List<String> modes = new ArrayList<>();
        for (Object mode : section.getList("modes")) {
            if (!(mode instanceof String) || ((String) mode).trim().isEmpty()) {
                throw new IllegalArgumentException("classe." + where + ".modes: \"" + mode + "\" is not a mode");
            }
            modes.add(((String) mode).trim());
        }
        return modes;
    }

    private static int number(ConfigurationSection section, String where, String key, int otherwise, int min, int max) {
        if (section == null || !section.isSet(key)) {
            return otherwise;
        }
        if (!section.isInt(key) || section.getInt(key) < min || section.getInt(key) > max) {
            throw new IllegalArgumentException("classe." + where + "." + key + ": a whole number from " + min + " to " + max);
        }
        return section.getInt(key);
    }

    /** True if the ranked games of this mode start with a vote for the map. */
    boolean votes(String modeId) {
        return voteModes.contains(modeId);
    }

    /** True if the ranked games of this mode, of two teams of players alone, start with the captains' draft. */
    boolean drafts(String modeId) {
        return draftModes.contains(modeId);
    }

    /** The maps a vote offers at most. */
    int maps() {
        return maps;
    }

    int voteSeconds() {
        return voteSeconds;
    }

    /** The seconds a captain has for each pick. */
    int pickSeconds() {
        return pickSeconds;
    }

    Set<String> voteModes() {
        return voteModes;
    }

    Set<String> draftModes() {
        return draftModes;
    }
}
