package gg.rago.practice;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The ghosts of Ghost Ranked (Abel's list of new modes, item 5), in ghosts.yml: for each course, the
 * best legit run of each player, recorded in a rated race; how each player's ghost looks (their
 * name, their skin), and each ghost's rating. A racer meets a ghost whose rating is near their ELO,
 * never one of their own, of a friend, of their party or of a banned player, not one they raced
 * lately when another one is there.
 *
 * <p>The ELO is asynchronous: the racer's own moves as in every ranked mode (the lobby's ladder), the
 * owner's never moves while they are away. The ghost has a rating of its own, from the owner's ELO
 * when the run was made: it goes up each time it beats a racer, down each time it is beaten (an Elo
 * of factor {@link Settings#k}), so that a ghost is soon met by the racers of its real level, even
 * one recorded by a strong player who let their ELO fall (sandbagging).
 *
 * <p>Written as PlayerCourses writes courses.yml: the text made on the main thread, written off it,
 * through a temporary file; a file that can't be read is kept aside. Main thread.
 */
final class GhostStore {

    /** The settings of the mode (section ghost-ranked of config.yml). */
    static final class Settings {
        /** The widths of ELO around the racer's in which a ghost is looked for, the narrowest first. */
        final int[] windows;
        /** A ghost raced lately (in the last this many races of the racer) is met again only when no other one is there. */
        final int recent;
        /** The ghosts kept for each course: past it, the oldest goes. */
        final int perCourse;
        /** How fast the rating of a ghost moves (Elo's factor K). */
        final double k;
        /** Once the ghost finished first, the racer may still finish this long after it, for a time. */
        final int graceSeconds;
        /**
         * The speed of the server's ghost along the route, in blocks a second, at 0 ELO and at 1000
         * and more: 9 at most, the pace no run may beat (GhostCourse#floorTicks).
         */
        final double slowest;
        final double fastest;

        Settings(int[] windows, int recent, int perCourse, double k, int graceSeconds, double slowest, double fastest) {
            this.windows = windows.clone();
            this.recent = recent;
            this.perCourse = perCourse;
            this.k = k;
            this.graceSeconds = graceSeconds;
            this.slowest = slowest;
            this.fastest = fastest;
        }

        /** What is wrong with these settings, or null. */
        static String check(int[] windows, int recent, int perCourse, double k, int graceSeconds, double slowest,
                double fastest) {
            if (windows.length < 1 || windows.length > 6) {
                return "ecarts-elo: from 1 to 6 widths";
            }
            int before = 0;
            for (int window : windows) {
                if (window <= before || window > 2000) {
                    return "ecarts-elo: widths growing, from 1 to 2000";
                }
                before = window;
            }
            if (recent < 0 || recent > 50) {
                return "recents: from 0 to 50";
            }
            if (perCourse < 1 || perCourse > 1000) {
                return "fantomes-par-parcours: from 1 to 1000";
            }
            if (k < 0 || k > 100) {
                return "k-fantome: from 0 to 100";
            }
            if (graceSeconds < 0 || graceSeconds > 120) {
                return "apres-le-fantome-secondes: from 0 to 120";
            }
            if (slowest < 1 || fastest > GhostCourse.FASTEST_BLOCKS_A_SECOND || slowest > fastest) {
                return "fantome-du-serveur: vitesse-min from 1, vitesse-max up to 9, min under max";
            }
            return null;
        }

        /** The speed of the server's ghost against this ELO: from the slowest at 0 to the fastest at 1000. */
        double houseSpeed(int elo) {
            double f = Math.max(0, Math.min(1000, elo)) / 1000.0;
            return slowest + (fastest - slowest) * f;
        }
    }

    /** The settings by default (the config.yml of the plugin says the same). */
    static final Settings DEFAULTS = new Settings(new int[] {50, 100, 200}, 5, 100, 20, 15, 3.2, 6.6);

    /** How a player's ghosts look: their name then, their skin ("" for Steve). */
    static final class Look {
        final String name;
        final String skin;
        final String signature;

        Look(String name, String skin, String signature) {
            this.name = name == null ? "?" : name;
            this.skin = skin == null ? "" : skin;
            this.signature = signature == null ? "" : signature;
        }
    }

    /** The best legit run of a player on a course. */
    static final class Ghost {
        final UUID owner;
        final String course;
        /** The version of the course it was run on: on another one, it is met no more. */
        final int version;
        final int ticks;
        /** When it was run (System.currentTimeMillis). */
        final long at;
        final String text;
        double rating;
        /** The races against it, and those it won. */
        int races;
        int defended;
        private GhostRun run;

        Ghost(UUID owner, String course, int version, int ticks, long at, String text, double rating, int races,
                int defended) {
            this.owner = owner;
            this.course = course;
            this.version = version;
            this.ticks = ticks;
            this.at = at;
            this.text = text;
            this.rating = rating;
            this.races = races;
            this.defended = defended;
        }

        /** The run, read once; null if its text is no run. */
        GhostRun run() {
            if (run == null) {
                try {
                    run = GhostRun.decode(text);
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
            return run;
        }

        int rating() {
            return (int) Math.round(rating);
        }
    }

    /** The ghost a racer meets: its course, and a player's ghost, or null for the server's own. */
    static final class Choice {
        final GhostCourse course;
        final Ghost ghost;

        Choice(GhostCourse course, Ghost ghost) {
            this.course = course;
            this.ghost = ghost;
        }
    }

    private final RagoPractice plugin;
    private final Logger logger;
    private final File file;
    private final Object writing = new Object();
    private long version;
    private long written;
    private boolean changed;
    private boolean frozen;
    private Settings settings = DEFAULTS;
    /** For each course, the ghost of each owner. */
    private final Map<String, Map<UUID, Ghost>> ghosts = new LinkedHashMap<>();
    private final Map<UUID, Look> looks = new HashMap<>();
    /** The owners of the ghosts each racer met lately ("course owner"), the last last; and the course of their last race. */
    private final Map<UUID, Deque<String>> recentOf = new HashMap<>();
    private final Map<UUID, String> lastCourse = new HashMap<>();

    GhostStore(RagoPractice plugin, File file) {
        this(plugin, plugin.getLogger(), file);
    }

    /** Ghosts written at once, with no plugin (the tests). */
    GhostStore(Logger logger, File file) {
        this(null, logger, file);
    }

    private GhostStore(RagoPractice plugin, Logger logger, File file) {
        this.plugin = plugin;
        this.logger = logger;
        this.file = file;
    }

    void settings(Settings settings) {
        this.settings = settings;
    }

    Settings settings() {
        return settings;
    }

    // --- The ghosts -----------------------------------------------------------------------------

    /** The ghost of this owner on this course, or null. */
    Ghost ghostOf(String course, UUID owner) {
        Map<UUID, Ghost> of = ghosts.get(course);
        return of == null ? null : of.get(owner);
    }

    /** The ghosts of this course, in no order. */
    List<Ghost> ghostsOf(String course) {
        Map<UUID, Ghost> of = ghosts.get(course);
        return of == null ? Collections.<Ghost>emptyList() : new ArrayList<>(of.values());
    }

    Look lookOf(UUID owner) {
        return looks.get(owner);
    }

    /**
     * A legit run of a rated race (its problem checked before): it becomes the owner's ghost on the
     * course if it is their first there, faster than the one before, or the one before was on
     * another version of the course. Its rating: the owner's ELO, or the rating of their ghost
     * before if higher (a faster run is no weaker). Past the ghosts kept for a course, the oldest
     * goes. True if kept.
     */
    boolean offer(GhostCourse course, UUID owner, Look look, GhostRun run, int elo, long now) {
        Map<UUID, Ghost> of = ghosts.computeIfAbsent(course.id, c -> new LinkedHashMap<>());
        Ghost before = of.get(owner);
        looks.put(owner, look);
        changed = true;
        if (before != null && before.version == course.version && before.ticks <= run.ticks()) {
            return false;
        }
        double rating = before != null && before.version == course.version ? Math.max(elo, before.rating) : elo;
        of.put(owner, new Ghost(owner, course.id, course.version, run.ticks(), now, run.encode(), rating, 0, 0));
        while (of.size() > settings.perCourse) {
            Ghost oldest = null;
            for (Ghost ghost : of.values()) {
                if (!ghost.owner.equals(owner) && (oldest == null || ghost.at < oldest.at)) {
                    oldest = ghost;
                }
            }
            if (oldest == null) {
                break;
            }
            of.remove(oldest.owner);
        }
        return true;
    }

    /**
     * The ghost a racer of this ELO meets, and its course: among the courses (the one of their last
     * race last), a ghost whose rating is in the narrowest width of ELO around theirs that has one,
     * drawn at random; first among those they did not meet lately, then among all. None of their
     * own nor of those left out (a friend, their party, a banned player). No ghost near enough:
     * the server's own, on a course drawn at random (another than the last one).
     */
    Choice pick(List<GhostCourse> courses, UUID racer, int elo, Predicate<UUID> leftOut, Random random) {
        List<GhostCourse> order = new ArrayList<>(courses);
        Collections.shuffle(order, random);
        String last = lastCourse.get(racer);
        if (last != null && order.size() > 1) {
            for (int i = 0; i < order.size(); i++) {
                if (order.get(i).id.equals(last)) {
                    order.add(order.remove(i));
                    break;
                }
            }
        }
        Deque<String> recent = recentOf.get(racer);
        for (boolean fresh : new boolean[] {true, false}) {
            for (int window : settings.windows) {
                List<Choice> near = new ArrayList<>();
                for (GhostCourse course : order) {
                    if (!near.isEmpty() && course.id.equals(last)) {
                        // the course of the last race only when no other has a ghost near enough
                        break;
                    }
                    for (Ghost ghost : ghostsOf(course.id)) {
                        if (ghost.version != course.version || ghost.owner.equals(racer)
                                || Math.abs(ghost.rating - elo) > window
                                || fresh && recent != null && recent.contains(course.id + " " + ghost.owner)
                                || leftOut.test(ghost.owner) || ghost.run() == null) {
                            continue;
                        }
                        near.add(new Choice(course, ghost));
                    }
                }
                if (!near.isEmpty()) {
                    return near.get(random.nextInt(near.size()));
                }
            }
        }
        return new Choice(order.get(0), null);
    }

    /** The racer started a race against this ghost (null: the server's own) on this course. */
    void met(UUID racer, String course, Ghost ghost) {
        lastCourse.put(racer, course);
        if (ghost == null || settings.recent <= 0) {
            return;
        }
        Deque<String> recent = recentOf.computeIfAbsent(racer, r -> new ArrayDeque<>());
        recent.remove(course + " " + ghost.owner);
        recent.addLast(course + " " + ghost.owner);
        while (recent.size() > settings.recent) {
            recent.removeFirst();
        }
    }

    /**
     * A race against this ghost is over: outcome for the racer (1 won, -1 lost, 0 a draw). Its
     * rating moves as an Elo against the racer's ELO; it counts the race, and the win if it won.
     */
    void raced(Ghost ghost, int racerElo, int outcome) {
        double expected = 1.0 / (1.0 + Math.pow(10, (racerElo - ghost.rating) / 400.0));
        double score = outcome < 0 ? 1 : outcome == 0 ? 0.5 : 0;
        ghost.rating = Math.max(0, ghost.rating + settings.k * (score - expected));
        ghost.races++;
        if (outcome < 0) {
            ghost.defended++;
        }
        changed = true;
    }

    /** The ghosts of this owner, every course: {races, defended}. */
    int[] tally(UUID owner) {
        int[] tally = new int[2];
        for (Map<UUID, Ghost> of : ghosts.values()) {
            Ghost ghost = of.get(owner);
            if (ghost != null) {
                tally[0] += ghost.races;
                tally[1] += ghost.defended;
            }
        }
        return tally;
    }

    // --- ghosts.yml -----------------------------------------------------------------------------

    /** Reads the file, if there is one; if it can't be read, it is first kept as it was. */
    void load() {
        if (!file.isFile()) {
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(Utf8Config.text(Files.readAllBytes(file.toPath()), Charset.defaultCharset()));
        } catch (IOException | InvalidConfigurationException e) {
            logger.log(Level.SEVERE, "ghosts.yml can't be read: it is kept as it was, the ghosts start empty", e);
            File kept = new File(file.getPath() + ".kept-" + System.currentTimeMillis());
            try {
                Files.copy(file.toPath(), kept.toPath());
                logger.warning("ghosts.yml: the file as it was is kept in " + kept.getName());
            } catch (IOException copy) {
                logger.log(Level.SEVERE, "ghosts.yml could not be kept as it was: it won't be written over", copy);
                frozen = true;
            }
            return;
        }
        read(yaml);
    }

    /** Reads the ghosts of this text of ghosts.yml, in the place of none. */
    void read(ConfigurationSection root) {
        ConfigurationSection players = root.getConfigurationSection("joueurs");
        for (String key : players == null ? Collections.<String>emptySet() : players.getKeys(false)) {
            UUID owner = uuid(key);
            ConfigurationSection player = players.getConfigurationSection(key);
            if (owner != null && player != null) {
                looks.put(owner, new Look(player.getString("nom", "?"), player.getString("skin", ""),
                        player.getString("signature", "")));
            }
        }
        ConfigurationSection courses = root.getConfigurationSection("fantomes");
        for (String course : courses == null ? Collections.<String>emptySet() : courses.getKeys(false)) {
            ConfigurationSection of = courses.getConfigurationSection(course);
            for (String key : of == null ? Collections.<String>emptySet() : of.getKeys(false)) {
                UUID owner = uuid(key);
                ConfigurationSection entry = of.getConfigurationSection(key);
                if (owner == null || entry == null || !entry.isString("trajet")) {
                    logger.warning("ghosts.yml: the ghost " + course + "." + key + " is left out");
                    continue;
                }
                Ghost ghost = new Ghost(owner, course, entry.getInt("version"), entry.getInt("ticks"), entry.getLong("le"),
                        entry.getString("trajet"), entry.getDouble("cote"), entry.getInt("courses"), entry.getInt("defendues"));
                ghosts.computeIfAbsent(course, c -> new LinkedHashMap<>()).put(owner, ghost);
                if (!looks.containsKey(owner)) {
                    looks.put(owner, new Look("?", "", ""));
                }
            }
        }
    }

    private static UUID uuid(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** The text of ghosts.yml now. */
    String text() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, Map<UUID, Ghost>> course : ghosts.entrySet()) {
            for (Ghost ghost : course.getValue().values()) {
                String path = "fantomes." + course.getKey() + "." + ghost.owner;
                yaml.set(path + ".version", ghost.version);
                yaml.set(path + ".ticks", ghost.ticks);
                yaml.set(path + ".le", ghost.at);
                yaml.set(path + ".cote", Math.round(ghost.rating * 10) / 10.0);
                yaml.set(path + ".courses", ghost.races);
                yaml.set(path + ".defendues", ghost.defended);
                yaml.set(path + ".trajet", ghost.text);
                Look look = looks.get(ghost.owner);
                if (look != null && !yaml.isConfigurationSection("joueurs." + ghost.owner)) {
                    yaml.set("joueurs." + ghost.owner + ".nom", look.name);
                    yaml.set("joueurs." + ghost.owner + ".skin", look.skin);
                    yaml.set("joueurs." + ghost.owner + ".signature", look.signature);
                }
            }
        }
        return yaml.saveToString();
    }

    /** Writes the file if something changed since the last time, off the main thread. */
    void saveIfChanged() {
        if (!changed) {
            return;
        }
        changed = false;
        final String text = text();
        final long mine;
        synchronized (writing) {
            mine = ++version;
        }
        Runnable write = () -> {
            synchronized (writing) {
                if (mine == version && write(text)) {
                    written = mine;
                }
            }
        };
        if (plugin != null && plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
        } else {
            write.run();
        }
    }

    /** Writes the file now, on this thread, if something changed or a write still waits (the plugin stops). */
    void saveNow() {
        boolean waiting;
        synchronized (writing) {
            waiting = written != version;
        }
        if (!changed && !waiting) {
            return;
        }
        changed = false;
        String text = text();
        synchronized (writing) {
            long mine = ++version;
            if (write(text)) {
                written = mine;
            }
        }
    }

    private boolean write(String text) {
        if (frozen) {
            return false;
        }
        try {
            File folder = file.getParentFile();
            if (folder != null && !folder.isDirectory() && !folder.mkdirs()) {
                throw new IOException("cannot create " + folder);
            }
            File temporary = new File(file.getPath() + ".tmp");
            try (Writer out = new OutputStreamWriter(Files.newOutputStream(temporary.toPath()), StandardCharsets.UTF_8)) {
                out.write(text);
            }
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            logger.log(Level.WARNING, "ghosts.yml could not be written", e);
            return false;
        }
    }
}
