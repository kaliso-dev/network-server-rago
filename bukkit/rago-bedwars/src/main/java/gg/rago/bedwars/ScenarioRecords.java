package gg.rago.bedwars;

import gg.rago.lobby.api.ModeRecord;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The best times of RBW Scenarios, situation by situation (the id of a {@link ScenarioGame.Situation}):
 * each player's best, and the name they had then, kept in rbw-scenarios.yml of the plugin's folder,
 * written away from the main thread. Nothing is lost: a file that cannot be read, or one with lines
 * left out, is first kept as it was (rbw-scenarios.yml.kept-&lt;time&gt;); if that copy cannot be
 * made, nothing is written over the file until a restart. Main thread only.
 */
final class ScenarioRecords {

    /** The best time of a situation: who, and in how many milliseconds. */
    static final class Best {
        final UUID player;
        final String name;
        final long millis;

        Best(UUID player, String name, long millis) {
            this.player = player;
            this.name = name;
            this.millis = millis;
        }
    }

    private final File file;
    private final Executor io;
    private final Logger logger;
    /** By situation id: each player's best time, in milliseconds. */
    private final Map<String, Map<UUID, Long>> times = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    /** True if the file could not be kept as it was: then it is never written over. */
    private boolean frozen;

    ScenarioRecords(File file, Executor io, Logger logger) {
        this.file = file;
        this.io = io;
        this.logger = logger;
    }

    /** Reads the file, at the start of the plugin. Nothing if there is none yet. */
    void load() {
        if (!file.isFile()) {
            return;
        }
        int leftOut;
        try {
            leftOut = read(Disk.read(file));
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            times.clear();
            names.clear();
            logger.log(Level.WARNING, "Cannot read " + file + ": the RBW Scenarios records start again from nothing", e);
            keepAside("it cannot be read");
            return;
        }
        if (leftOut > 0) {
            logger.warning(leftOut + " line(s) of " + file + " cannot be read: left out");
            keepAside(leftOut + " line(s) left out");
        }
    }

    /** The file copied as it is, before anything is written over it; frozen if the copy fails. */
    private void keepAside(String why) {
        File copy = new File(file.getPath() + ".kept-" + System.currentTimeMillis());
        try {
            Files.copy(file.toPath(), copy.toPath());
            logger.warning(file.getName() + " is kept as it was in " + copy.getName() + " (" + why + ")");
        } catch (IOException e) {
            frozen = true;
            logger.log(Level.SEVERE, "Cannot keep " + file + " as it was (" + why
                    + "): the RBW Scenarios records are not written until a restart", e);
        }
    }

    /** True if nothing is written: the file could not be kept as it was. */
    boolean frozen() {
        return frozen;
    }

    /**
     * Reads these records: the number of lines left out (an id that is not a player's, a time that
     * is not one).
     */
    int read(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        int leftOut = 0;
        ConfigurationSection records = yaml.getConfigurationSection("records");
        if (records != null) {
            for (String situation : records.getKeys(false)) {
                ConfigurationSection players = records.getConfigurationSection(situation);
                if (players == null) {
                    leftOut++;
                    continue;
                }
                Map<UUID, Long> best = times.computeIfAbsent(situation, key -> new HashMap<>());
                for (String id : players.getKeys(false)) {
                    UUID player = uuid(id);
                    if (player == null || !players.isInt(id) && !players.isLong(id) || players.getLong(id) <= 0) {
                        leftOut++;
                        continue;
                    }
                    best.put(player, players.getLong(id));
                }
            }
        }
        ConfigurationSection known = yaml.getConfigurationSection("noms");
        if (known != null) {
            for (String id : known.getKeys(false)) {
                UUID player = uuid(id);
                if (player == null || !known.isString(id)) {
                    leftOut++;
                    continue;
                }
                names.put(player, known.getString(id));
            }
        }
        return leftOut;
    }

    private static UUID uuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    String toYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, Map<UUID, Long>> situation : times.entrySet()) {
            for (Map.Entry<UUID, Long> time : situation.getValue().entrySet()) {
                yaml.set("records." + situation.getKey() + "." + time.getKey(), time.getValue());
            }
        }
        for (Map.Entry<UUID, String> name : names.entrySet()) {
            yaml.set("noms." + name.getKey(), name.getValue());
        }
        return yaml.saveToString();
    }

    /** A situation done in this time. True if it is the player's best (written to the file then). */
    boolean record(String situation, UUID player, String name, long millis) {
        Map<UUID, Long> best = times.computeIfAbsent(situation, key -> new HashMap<>());
        Long before = best.get(player);
        if (millis <= 0 || before != null && before <= millis) {
            return false;
        }
        best.put(player, millis);
        names.put(player, name);
        save();
        return true;
    }

    /** The player's best time in this situation, or null. */
    Long best(String situation, UUID player) {
        Map<UUID, Long> best = times.get(situation);
        return best == null ? null : best.get(player);
    }

    /** The best time of everyone in this situation, or null. */
    Best top(String situation) {
        List<Best> ranked = ranked(situation);
        return ranked.isEmpty() ? null : ranked.get(0);
    }

    /** Everyone's best time in this situation, the fastest first; at equal times, by name. */
    List<Best> ranked(String situation) {
        List<Best> ranked = new ArrayList<>();
        Map<UUID, Long> best = times.get(situation);
        if (best != null) {
            for (Map.Entry<UUID, Long> time : best.entrySet()) {
                String name = names.get(time.getKey());
                ranked.add(new Best(time.getKey(), name == null ? "?" : name, time.getValue()));
            }
        }
        ranked.sort(Comparator.comparingLong((Best time) -> time.millis)
                .thenComparing(time -> time.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(time -> time.player));
        return ranked;
    }

    /** The player's place in this situation, from 1; 0 without a time. */
    int rank(String situation, UUID player) {
        List<Best> ranked = ranked(situation);
        for (int i = 0; i < ranked.size(); i++) {
            if (ranked.get(i).player.equals(player)) {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * The record of this situation as the menus of the lobby show it under RBW Scenarios (as Fast
     * Shop's): its name, its best times (this many at most), and the viewer's best and place
     * (viewer: null for none). Times as the game shows them: "7.85 s".
     */
    ModeRecord modeRecord(String situation, String name, UUID viewer, int size) {
        List<Map.Entry<String, String>> top = new ArrayList<>();
        for (Best best : ranked(situation)) {
            if (top.size() == size) {
                break;
            }
            top.add(new AbstractMap.SimpleImmutableEntry<>(best.name, FastShopGame.seconds(best.millis) + " s"));
        }
        Long mine = viewer == null ? null : best(situation, viewer);
        return new ModeRecord(name, top, mine == null ? null : FastShopGame.seconds(mine) + " s",
                mine == null ? 0 : rank(situation, viewer));
    }

    private void save() {
        if (io == null || frozen) {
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
