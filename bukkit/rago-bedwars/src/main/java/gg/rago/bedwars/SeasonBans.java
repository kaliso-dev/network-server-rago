package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The items a ranked game does not sell (objets-interdits-classe: of config.yml), as on the Ranked
 * Bedwars servers, whose list changes with the season: never (jamais), or only once the player's
 * bed is broken (apres-lit). By the number of the ranked season of the lobby (saison.numero of
 * RagoLobby), "toutes" for the seasons without a list of their own; in the games of the modes of
 * {@code modes} only. Immutable.
 */
final class SeasonBans {

    /** The section of config.yml. */
    static final String SECTION = "objets-interdits-classe";
    /** The list of the seasons without one of their own. */
    static final String EVERY_SEASON = "toutes";
    /** The Ranked Bedwars modes, and Bed Wars Challenges played on its rules, when left out. */
    static final List<String> DEFAULT_MODES = Collections.unmodifiableList(
            Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4", "bedwars-challenges-1v1",
                    "bedwars-challenges-2v2"));
    /**
     * Never sold, when left out: as the Ranked Bedwars communities play (the analysis of 5/12):
     * obsidian, the Punch bow, the pop-up tower, the knockback stick, water.
     */
    static final List<String> DEFAULT_NEVER = Collections.unmodifiableList(
            Arrays.asList("obsidian", "bow_(power_i__punch_i)", "tower", "stick", "water"));
    /** Sold once the bed is broken, when left out: the pearls, the bridge eggs, the diamond armor. */
    static final List<String> DEFAULT_AFTER_BED = Collections.unmodifiableList(
            Arrays.asList("ender_pearl", "bridge_egg", "diamond_boots"));

    /** What one season does not sell. */
    static final class Rules {
        final Set<String> never;
        final Set<String> afterBed;

        Rules(Collection<String> never, Collection<String> afterBed) {
            this.never = Collections.unmodifiableSet(new LinkedHashSet<>(never));
            Set<String> after = new LinkedHashSet<>(afterBed);
            after.removeAll(this.never);
            this.afterBed = Collections.unmodifiableSet(after);
        }
    }

    private final Set<String> modes;
    private final Map<Integer, Rules> seasons;
    private final Rules everySeason;

    SeasonBans(Collection<String> modes, Map<Integer, Rules> seasons, Rules everySeason) {
        this.modes = Collections.unmodifiableSet(new LinkedHashSet<>(modes));
        this.seasons = Collections.unmodifiableMap(new HashMap<>(seasons));
        this.everySeason = everySeason;
    }

    static SeasonBans defaults() {
        return new SeasonBans(DEFAULT_MODES, Collections.<Integer, Rules>emptyMap(), new Rules(DEFAULT_NEVER, DEFAULT_AFTER_BED));
    }

    /**
     * objets-interdits-classe: modes (the modes whose games it holds for), saisons (by number, or
     * toutes): jamais and apres-lit, lists of ids of the shop. Left out: {@link #defaults()}; a
     * season without toutes leaves the others free.
     */
    static SeasonBans read(ConfigurationSection section, ShopCatalog catalog) {
        if (section == null) {
            return defaults();
        }
        List<String> modes = DEFAULT_MODES;
        if (section.isSet("modes")) {
            if (!section.isList("modes")) {
                throw new IllegalArgumentException(SECTION + ".modes: a list of modes, as [ranked-1v1, ranked-2v2]");
            }
            modes = new ArrayList<>();
            for (Object mode : section.getList("modes")) {
                if (!(mode instanceof String) || ((String) mode).trim().isEmpty()) {
                    throw new IllegalArgumentException(SECTION + ".modes: \"" + mode + "\" is not a mode");
                }
                modes.add(((String) mode).trim());
            }
        }
        if (!section.isSet("saisons")) {
            return new SeasonBans(modes, Collections.<Integer, Rules>emptyMap(), new Rules(DEFAULT_NEVER, DEFAULT_AFTER_BED));
        }
        ConfigurationSection list = section.getConfigurationSection("saisons");
        if (list == null) {
            throw new IllegalArgumentException(SECTION + ".saisons: a section, by number of season or toutes");
        }
        Map<Integer, Rules> seasons = new HashMap<>();
        Rules every = new Rules(Collections.<String>emptyList(), Collections.<String>emptyList());
        for (String key : list.getKeys(false)) {
            String where = SECTION + ".saisons." + key;
            ConfigurationSection one = list.getConfigurationSection(key);
            if (one == null) {
                throw new IllegalArgumentException(where + ": a section (jamais, apres-lit)");
            }
            Rules rules = new Rules(ids(one, "jamais", where, catalog), ids(one, "apres-lit", where, catalog));
            if (key.equals(EVERY_SEASON)) {
                every = rules;
            } else {
                try {
                    int number = Integer.parseInt(key);
                    if (number < 1) {
                        throw new NumberFormatException();
                    }
                    seasons.put(number, rules);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(where + ": a number of season (1, 2...) or " + EVERY_SEASON);
                }
            }
        }
        return new SeasonBans(modes, seasons, every);
    }

    private static List<String> ids(ConfigurationSection section, String key, String where, ShopCatalog catalog) {
        List<String> ids = new ArrayList<>();
        if (!section.isSet(key)) {
            return ids;
        }
        if (!section.isList(key)) {
            throw new IllegalArgumentException(where + "." + key + ": a list of items of the shop, as [obsidian, stick]");
        }
        for (Object each : section.getList(key)) {
            String id = String.valueOf(each).trim().toLowerCase(Locale.ROOT);
            if (catalog.byId(id) == null) {
                throw new IllegalArgumentException(where + "." + key + ": \"" + each + "\" is not an item of the shop (its"
                        + " ids: obsidian, stick, tower, water, ender_pearl, bridge_egg, diamond_boots...)");
            }
            ids.add(id);
        }
        return ids;
    }

    /** The modes whose games it holds for. */
    Set<String> modes() {
        return modes;
    }

    /** What this season does not sell: its own list, else that of every season. */
    Rules of(int season) {
        Rules own = seasons.get(season);
        return own != null ? own : everySeason;
    }

    /**
     * Why this item is not sold in a game of this mode in this season, to a player whose bed stands
     * or not; null if it is sold.
     */
    String refused(String modeId, int season, String itemId, boolean bedStands) {
        if (!modes.contains(modeId) || itemId == null) {
            return null;
        }
        Rules rules = of(season);
        if (rules.never.contains(itemId)) {
            return "Not sold in ranked this season.";
        }
        if (bedStands && rules.afterBed.contains(itemId)) {
            return "Sold in ranked once your bed is broken.";
        }
        return null;
    }
}
