package gg.rago.bedwars;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The numbers of the drafts of Pick &amp; Ban Bed Fight, mode by mode, for the balance of the items:
 * the games, and for each item how many times it was banned, picked, picked first, and the wins, the
 * losses and the draws of the sides that picked it. Only the games of the queues: a private game or
 * one started with /forcestart counts in no stats, a draft left before the fight neither. Kept in
 * pick-ban.yml of the plugin's folder, written away from the main thread; a file that cannot be read
 * is first kept as it was (pick-ban.yml.kept-&lt;time&gt;), and if that copy cannot be made nothing is
 * written over it until a restart (as the records of RBW Scenarios). /pickban shows them (the staff).
 * Main thread only.
 */
final class PickBanStats {

    /** The numbers of one item in one mode. */
    static final class Counts {
        int bans;
        int picks;
        int firstPicks;
        int wins;
        int losses;
        int draws;

        boolean isEmpty() {
            return bans + picks + firstPicks + wins + losses + draws == 0;
        }
    }

    /** The keys of an item's numbers in the file. */
    static final String[] KEYS = {"bans", "picks", "first-picks", "wins", "losses", "draws"};

    private final File file;
    private final Executor io;
    private final Logger logger;
    /** By mode id: its games. */
    private final Map<String, Integer> games = new TreeMap<>();
    /** By mode id: the numbers of each item. */
    private final Map<String, Map<PickBanItem, Counts>> items = new TreeMap<>();
    private boolean frozen;

    PickBanStats(File file, Executor io, Logger logger) {
        this.file = file;
        this.io = io;
        this.logger = logger;
    }

    /** Reads the file, at the start of the plugin. Nothing if there is none yet. */
    void load() {
        if (file == null || !file.isFile()) {
            return;
        }
        int leftOut;
        try {
            leftOut = read(Disk.read(file));
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            games.clear();
            items.clear();
            logger.log(Level.WARNING, "Cannot read " + file + ": the Pick & Ban numbers start again from nothing", e);
            keepAside("it cannot be read");
            return;
        }
        if (leftOut > 0) {
            logger.warning(leftOut + " line(s) of " + file + " cannot be read: left out");
            keepAside(leftOut + " line(s) left out");
        }
    }

    private void keepAside(String why) {
        File copy = new File(file.getPath() + ".kept-" + System.currentTimeMillis());
        try {
            Files.copy(file.toPath(), copy.toPath());
            logger.warning(file.getName() + " is kept as it was in " + copy.getName() + " (" + why + ")");
        } catch (IOException e) {
            frozen = true;
            logger.log(Level.SEVERE, "Cannot keep " + file + " as it was (" + why
                    + "): the Pick & Ban numbers are not written until a restart", e);
        }
    }

    boolean frozen() {
        return frozen;
    }

    /** Reads these numbers: the number of lines left out (an unknown item, a number that is not one). */
    int read(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        int leftOut = 0;
        ConfigurationSection modes = yaml.getConfigurationSection("modes");
        if (modes == null) {
            return 0;
        }
        for (String mode : modes.getKeys(false)) {
            ConfigurationSection section = modes.getConfigurationSection(mode);
            if (section == null) {
                leftOut++;
                continue;
            }
            if (section.isInt("games") && section.getInt("games") >= 0) {
                games.put(mode, section.getInt("games"));
            } else if (section.contains("games")) {
                leftOut++;
            }
            ConfigurationSection list = section.getConfigurationSection("items");
            if (list == null) {
                continue;
            }
            for (String id : list.getKeys(false)) {
                PickBanItem item = PickBanItem.byId(id);
                ConfigurationSection numbers = list.getConfigurationSection(id);
                if (item == null || numbers == null) {
                    leftOut++;
                    continue;
                }
                Counts counts = counts(mode, item);
                for (String key : KEYS) {
                    if (!numbers.contains(key)) {
                        continue;
                    }
                    if (!numbers.isInt(key) || numbers.getInt(key) < 0) {
                        leftOut++;
                        continue;
                    }
                    set(counts, key, numbers.getInt(key));
                }
            }
        }
        return leftOut;
    }

    private static void set(Counts counts, String key, int value) {
        switch (key) {
            case "bans":
                counts.bans = value;
                break;
            case "picks":
                counts.picks = value;
                break;
            case "first-picks":
                counts.firstPicks = value;
                break;
            case "wins":
                counts.wins = value;
                break;
            case "losses":
                counts.losses = value;
                break;
            default:
                counts.draws = value;
                break;
        }
    }

    private static int get(Counts counts, String key) {
        switch (key) {
            case "bans":
                return counts.bans;
            case "picks":
                return counts.picks;
            case "first-picks":
                return counts.firstPicks;
            case "wins":
                return counts.wins;
            case "losses":
                return counts.losses;
            default:
                return counts.draws;
        }
    }

    String toYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, Integer> mode : games.entrySet()) {
            yaml.set("modes." + mode.getKey() + ".games", mode.getValue());
        }
        for (Map.Entry<String, Map<PickBanItem, Counts>> mode : items.entrySet()) {
            for (Map.Entry<PickBanItem, Counts> item : mode.getValue().entrySet()) {
                if (item.getValue().isEmpty()) {
                    continue;
                }
                for (String key : KEYS) {
                    yaml.set("modes." + mode.getKey() + ".items." + item.getKey().id + "." + key, get(item.getValue(), key));
                }
            }
        }
        return yaml.saveToString();
    }

    /** The numbers of this item in this mode (made empty if there are none yet). */
    Counts counts(String mode, PickBanItem item) {
        return items.computeIfAbsent(mode, key -> new EnumMap<>(PickBanItem.class)).computeIfAbsent(item, key -> new Counts());
    }

    /** The games of this mode counted. */
    int games(String mode) {
        return games.getOrDefault(mode, 0);
    }

    /** The modes with numbers. */
    List<String> modes() {
        return new ArrayList<>(games.keySet());
    }

    /**
     * A game played to its end after its draft of two sides: its bans and picks, the first pick,
     * and the side that won (-1: a draw). Written to the file.
     */
    void record(String mode, PickBanDraft draft, int winner) {
        add(mode, draft, winner);
        save();
    }

    /** The same, without the file (the tests). */
    void add(String mode, PickBanDraft draft, int winner) {
        games.merge(mode, 1, Integer::sum);
        for (int side = 0; side < draft.sides(); side++) {
            for (PickBanItem item : draft.bans(side)) {
                counts(mode, item).bans++;
            }
            for (PickBanItem item : draft.picks(side)) {
                Counts counts = counts(mode, item);
                counts.picks++;
                if (winner < 0) {
                    counts.draws++;
                } else if (winner == side) {
                    counts.wins++;
                } else {
                    counts.losses++;
                }
            }
        }
        if (draft.firstPick() != null) {
            counts(mode, draft.firstPick()).firstPicks++;
        }
    }

    /** A share in whole per cent ("43%"), or "-" of nothing. */
    static String percent(int part, int whole) {
        return whole <= 0 ? "-" : Math.round(100.0 * part / whole) + "%";
    }

    /**
     * The numbers of a mode as /pickban shows them: the games, then each item, the most picked
     * first: its pick rate and ban rate (of the games), its win rate (of its wins and losses: the
     * draws apart) and its first picks.
     */
    List<String> report(String mode) {
        List<String> lines = new ArrayList<>();
        int played = games(mode);
        lines.add(ChatColor.GOLD + "Pick & Ban - " + mode + ChatColor.GRAY + ": " + played + " game" + (played == 1 ? "" : "s"));
        if (played == 0) {
            lines.add(ChatColor.GRAY + "No game counted yet (the private and forced games count in none).");
            return lines;
        }
        List<PickBanItem> order = new ArrayList<>();
        for (PickBanItem item : PickBanItem.values()) {
            order.add(item);
        }
        order.sort((one, other) -> {
            Counts a = counts(mode, one);
            Counts b = counts(mode, other);
            return a.picks != b.picks ? Integer.compare(b.picks, a.picks) : Integer.compare(b.bans, a.bans);
        });
        for (PickBanItem item : order) {
            Counts counts = counts(mode, item);
            lines.add(ChatColor.WHITE + item.label + ChatColor.GRAY + ": pick " + ChatColor.WHITE + percent(counts.picks, played)
                    + ChatColor.GRAY + ", ban " + ChatColor.WHITE + percent(counts.bans, played) + ChatColor.GRAY + ", win "
                    + ChatColor.WHITE + percent(counts.wins, counts.wins + counts.losses) + ChatColor.GRAY + " ("
                    + counts.wins + "-" + counts.losses + "-" + counts.draws + "), first pick " + counts.firstPicks);
        }
        return lines;
    }

    /** The mode a /pickban names: the one given (any case), else null. */
    static String modeNamed(List<String> modes, String name) {
        for (String mode : modes) {
            if (mode.equalsIgnoreCase(name.trim().toLowerCase(Locale.ROOT))) {
                return mode;
            }
        }
        return null;
    }

    private void save() {
        if (io == null || frozen || file == null) {
            return;
        }
        final String text = toYaml();
        io.execute(() -> {
            try {
                Disk.write(file, text);
            } catch (IOException e) {
                logger.log(Level.WARNING, "Cannot write " + file, e);
            }
        });
    }
}
