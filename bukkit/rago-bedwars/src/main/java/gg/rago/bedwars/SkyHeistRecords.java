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
 * The hauls of Sky Heist, season by season (the ranked season of the lobby): for each player, the
 * gold they got out in all their raids of the season, their best raid, their extractions and their
 * raids, and the name they had last; kept in sky-heist.yml of the plugin's folder, written away
 * from the main thread. A season never wipes another: each has its own keys. Nothing is lost: a
 * file that cannot be read, or one with lines left out, is first kept as it was
 * (sky-heist.yml.kept-&lt;time&gt;); if that copy cannot be made, nothing is written over the file
 * until a restart. Main thread only.
 */
final class SkyHeistRecords {

    /** A player's raid: what they got out (0 when they did not). */
    static final class Raid {
        final UUID player;
        final String name;
        final int haul;
        final boolean extracted;

        Raid(UUID player, String name, int haul, boolean extracted) {
            this.player = player;
            this.name = name;
            this.haul = haul;
            this.extracted = extracted;
        }
    }

    /** A player's season: the gold got out, the best raid, the extractions, the raids. */
    static final class Season {
        int total;
        int best;
        int extractions;
        int raids;
    }

    /** A line of the board: who, and their season. */
    static final class Line {
        final UUID player;
        final String name;
        final Season season;

        Line(UUID player, String name, Season season) {
            this.player = player;
            this.name = name;
            this.season = season;
        }
    }

    private final File file;
    private final Executor io;
    private final Logger logger;
    /** By season: each player's season. */
    private final Map<Integer, Map<UUID, Season>> seasons = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    /** True if the file could not be kept as it was: then it is never written over. */
    private boolean frozen;

    SkyHeistRecords(File file, Executor io, Logger logger) {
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
            seasons.clear();
            names.clear();
            logger.log(Level.WARNING, "Cannot read " + file + ": the Sky Heist hauls start again from nothing", e);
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
                    + "): the Sky Heist hauls are not written until a restart", e);
        }
    }

    /** True if nothing is written: the file could not be kept as it was. */
    boolean frozen() {
        return frozen;
    }

    /**
     * Reads these hauls: the number of lines left out (a season that is not a number, an id that is
     * not a player's, a count that is not one).
     */
    int read(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        int leftOut = 0;
        ConfigurationSection all = yaml.getConfigurationSection("saisons");
        if (all != null) {
            for (String number : all.getKeys(false)) {
                Integer season = season(number);
                ConfigurationSection players = all.getConfigurationSection(number);
                if (season == null || players == null) {
                    leftOut++;
                    continue;
                }
                Map<UUID, Season> board = seasons.computeIfAbsent(season, key -> new HashMap<>());
                for (String id : players.getKeys(false)) {
                    UUID player = uuid(id);
                    ConfigurationSection counts = players.getConfigurationSection(id);
                    if (player == null || counts == null || !count(counts, "butin") || !count(counts, "meilleur")
                            || !count(counts, "extractions") || !count(counts, "raids")) {
                        leftOut++;
                        continue;
                    }
                    Season line = new Season();
                    line.total = counts.getInt("butin");
                    line.best = counts.getInt("meilleur");
                    line.extractions = counts.getInt("extractions");
                    line.raids = counts.getInt("raids");
                    board.put(player, line);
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

    /** True if this key holds a count: a whole number, zero or more. */
    private static boolean count(ConfigurationSection section, String key) {
        return section.isInt(key) && section.getInt(key) >= 0;
    }

    private static Integer season(String number) {
        try {
            int season = Integer.parseInt(number);
            return season > 0 ? season : null;
        } catch (NumberFormatException e) {
            return null;
        }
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
        for (Map.Entry<Integer, Map<UUID, Season>> season : seasons.entrySet()) {
            for (Map.Entry<UUID, Season> line : season.getValue().entrySet()) {
                String at = "saisons." + season.getKey() + "." + line.getKey() + ".";
                yaml.set(at + "butin", line.getValue().total);
                yaml.set(at + "meilleur", line.getValue().best);
                yaml.set(at + "extractions", line.getValue().extractions);
                yaml.set(at + "raids", line.getValue().raids);
            }
        }
        for (Map.Entry<UUID, String> name : names.entrySet()) {
            yaml.set("noms." + name.getKey(), name.getValue());
        }
        return yaml.saveToString();
    }

    /** The raids of a game, in this season: each player's haul is added to theirs; written once. */
    void record(int season, List<Raid> raids) {
        if (raids.isEmpty()) {
            return;
        }
        Map<UUID, Season> board = seasons.computeIfAbsent(Math.max(1, season), key -> new HashMap<>());
        for (Raid raid : raids) {
            Season line = board.computeIfAbsent(raid.player, key -> new Season());
            int haul = Math.max(0, raid.haul);
            line.total += haul;
            line.best = Math.max(line.best, haul);
            line.raids++;
            if (raid.extracted) {
                line.extractions++;
            }
            if (raid.name != null) {
                names.put(raid.player, raid.name);
            }
        }
        save();
    }

    /** The player's season, or null without a raid in it. */
    Season of(int season, UUID player) {
        Map<UUID, Season> board = seasons.get(season);
        return board == null ? null : board.get(player);
    }

    /** The gold the player got out this season (0 without a raid). */
    int total(int season, UUID player) {
        Season line = of(season, player);
        return line == null ? 0 : line.total;
    }

    /** The players of this season with some gold got out, the most first; level, the best raid, then by name. */
    List<Line> ranked(int season) {
        List<Line> ranked = new ArrayList<>();
        Map<UUID, Season> board = seasons.get(season);
        if (board != null) {
            for (Map.Entry<UUID, Season> line : board.entrySet()) {
                if (line.getValue().total > 0) {
                    String name = names.get(line.getKey());
                    ranked.add(new Line(line.getKey(), name == null ? "?" : name, line.getValue()));
                }
            }
        }
        ranked.sort(Comparator.comparingInt((Line line) -> -line.season.total)
                .thenComparingInt(line -> -line.season.best)
                .thenComparing(line -> line.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(line -> line.player));
        return ranked;
    }

    /** The player's place this season, from 1; 0 without gold got out. */
    int rank(int season, UUID player) {
        List<Line> ranked = ranked(season);
        for (int i = 0; i < ranked.size(); i++) {
            if (ranked.get(i).player.equals(player)) {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * The board of this season as the menus of the lobby show it under Sky Heist (in the place of the
     * Daily Streak): its name, its first hauls (this many at most), and the viewer's haul and place
     * (viewer: null for none).
     */
    ModeRecord modeRecord(int season, UUID viewer, int size) {
        List<Map.Entry<String, String>> top = new ArrayList<>();
        for (Line line : ranked(season)) {
            if (top.size() == size) {
                break;
            }
            top.add(new AbstractMap.SimpleImmutableEntry<>(line.name, SkyHeistGame.number(line.season.total) + " gold"));
        }
        int mine = viewer == null ? 0 : total(season, viewer);
        return new ModeRecord("Season " + season + " haul", top, mine > 0 ? SkyHeistGame.number(mine) + " gold" : null,
                mine > 0 ? rank(season, viewer) : 0);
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
