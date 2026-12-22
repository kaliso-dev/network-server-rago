package gg.rago.practice;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The courses of Course Maker ({@link CourseMaker}) in plugins/RagoPractice/courses.yml: those the
 * players published, each with its votes (a like or a dislike from each player who finished it, and
 * the week it was given in) and its best times; the draft of each maker; and the rotation of each
 * week: the {@value #ROTATION} best courses, chosen once a week (from Monday, Paris time) on the votes
 * of the week before, then the same all week (a place left free takes the best course since). While
 * no course of the players is in it, the rotation is the two courses of the plugin. A course taken away
 * (by its maker, by the staff) is kept aside in the file with its votes and times, out of every list. Read once when
 * the plugin starts; written off the main thread at most every ten seconds (the text made on the main
 * thread, the last text written last), and at once when the plugin stops. Nothing of the file is lost: a
 * course that can't be played anymore is kept aside too, and a file with lines left out (or one that
 * can't be read) is first kept as it was, in courses.yml.kept-(its time). Main thread.
 */
final class PlayerCourses {

    /** The courses of a week's rotation, at most. */
    static final int ROTATION = 5;
    /** The courses a player may have published at once. */
    static final int MOST_PER_PLAYER = 5;
    /** The rotations kept, the last weeks. */
    static final int WEEKS_KEPT = 8;
    /** Who took away a course of the file that can't be played anymore. */
    static final String CANT_BE_PLAYED = "RagoPractice (can't be played)";
    /** How long a course asked for (/course play) waits for the player's next game of Course Maker. */
    static final long WANTED_MS = 60_000L;

    /** A like (1) or a dislike (-1), and the week it was given in ("2026w49"). */
    static final class Vote {
        final int value;
        final String week;

        Vote(int value, String week) {
            this.value = value;
            this.week = week;
        }
    }

    /** A player's best time on a course, with their name then. */
    static final class Best {
        final String name;
        final long ms;

        Best(String name, long ms) {
            this.name = name;
            this.ms = ms;
        }
    }

    /** A course published (or one of the plugin's, its id under 0), with its votes and best times. */
    static final class Entry {
        final int id;
        final PlayerCourse course;
        /** Its maker; null for a course of the plugin. */
        final UUID author;
        final String authorName;
        /** When it was published (epoch ms). */
        final long created;
        /** The time of its maker's run that proved it could be finished. */
        final long madeIn;
        final Map<UUID, Vote> votes = new HashMap<>();
        final Map<UUID, Best> bests = new HashMap<>();
        /** Who took it away (a name), and when (epoch ms); null while it is played. */
        String removedBy;
        long removedAt;

        Entry(int id, PlayerCourse course, UUID author, String authorName, long created, long madeIn) {
            this.id = id;
            this.course = course;
            this.author = author;
            this.authorName = authorName;
            this.created = created;
            this.madeIn = madeIn;
        }

        boolean example() {
            return id < 0;
        }

        String name() {
            return course.name;
        }

        int likes() {
            int likes = 0;
            for (Vote vote : votes.values()) {
                likes += vote.value > 0 ? 1 : 0;
            }
            return likes;
        }

        int dislikes() {
            return votes.size() - likes();
        }

        int net() {
            return likes() - dislikes();
        }

        /** The likes less the dislikes given in this week. */
        int netIn(String week) {
            int net = 0;
            for (Vote vote : votes.values()) {
                if (vote.week.equals(week)) {
                    net += vote.value;
                }
            }
            return net;
        }

        /** The best times, the fastest first. */
        List<Map.Entry<UUID, Best>> ranked() {
            List<Map.Entry<UUID, Best>> ranked = new ArrayList<>(bests.entrySet());
            ranked.sort(Comparator.comparingLong((Map.Entry<UUID, Best> e) -> e.getValue().ms)
                    .thenComparing(e -> e.getValue().name, String.CASE_INSENSITIVE_ORDER));
            return ranked;
        }

        /** The place of the player's best time (1 the fastest), 0 without one. */
        int rankOf(UUID player) {
            List<Map.Entry<UUID, Best>> ranked = ranked();
            for (int i = 0; i < ranked.size(); i++) {
                if (ranked.get(i).getKey().equals(player)) {
                    return i + 1;
                }
            }
            return 0;
        }
    }

    /** What came of a vote. */
    enum Voted {
        DONE, CHANGED, SAME, NO_COURSE, EXAMPLE, OWN, NOT_FINISHED
    }

    /** What came of a run finished: the player's first finish, a new best, the best before (0 without), their place now. */
    static final class Finish {
        final boolean first;
        final boolean best;
        final long before;
        final int rank;

        Finish(boolean first, boolean best, long before, int rank) {
            this.first = first;
            this.best = best;
            this.before = before;
            this.rank = rank;
        }
    }

    /** The plugin, whose tasks write the file; null in the tests (the file is then written at once). */
    private final RagoPractice plugin;
    private final Logger logger;
    private final File file;
    private final Object writing = new Object();
    /** The last text made for the file, and the last one written (a write left waiting when the plugin stops is done then). */
    private long version;
    private long written;
    private boolean changed;
    private int nextId = 1;
    private final Map<Integer, Entry> courses = new LinkedHashMap<>();
    /** The courses taken away, kept aside: in the file, in no list. */
    private final Map<Integer, Entry> removed = new LinkedHashMap<>();
    private final Map<UUID, PlayerCourse> drafts = new HashMap<>();
    /** The ids of each week's rotation, the weeks in the order they came. */
    private final Map<String, List<Integer>> rotations = new LinkedHashMap<>();
    private final List<Entry> examples = new ArrayList<>();
    private final Map<UUID, long[]> wanted = new HashMap<>();
    /** Lines of the file were left out when it was read (the file as it was is then kept). */
    private boolean leftOut;
    /** The file could be neither read nor kept: it is never written over. */
    private boolean frozen;

    PlayerCourses(RagoPractice plugin, File file) {
        this(plugin, plugin.getLogger(), file);
    }

    /** Courses written at once, with no plugin (the tests). */
    PlayerCourses(Logger logger, File file) {
        this(null, logger, file);
    }

    private PlayerCourses(RagoPractice plugin, Logger logger, File file) {
        this.plugin = plugin;
        this.logger = logger;
        this.file = file;
        examples.add(new Entry(-1, PlayerCourse.firstBridge(), null, "Rago", 0L, 0L));
        examples.add(new Entry(-2, PlayerCourse.gapClutch(), null, "Rago", 0L, 0L));
    }

    // --- The courses ------------------------------------------------------------------------------

    /** The course of this id (one of the plugin's under 0), or null. */
    Entry get(int id) {
        if (id < 0) {
            for (Entry example : examples) {
                if (example.id == id) {
                    return example;
                }
            }
            return null;
        }
        return courses.get(id);
    }

    List<Entry> examples() {
        return Collections.unmodifiableList(examples);
    }

    /**
     * The rotation of this week: made once, the best courses on the votes of the week before, then
     * the same all week; a place left free (fewer courses than {@value #ROTATION}, one taken away)
     * takes the best course since. The courses of the plugin while none of the players' is in it.
     */
    List<Entry> rotation(String week, String weekBefore) {
        boolean known = rotations.containsKey(week);
        List<Integer> ids = rotations.computeIfAbsent(week, w -> new ArrayList<>());
        int size = ids.size();
        ids.removeIf(id -> !courses.containsKey(id));
        if (ids.size() < ROTATION) {
            for (int id : choose(courses.values(), weekBefore, ROTATION)) {
                if (ids.size() >= ROTATION) {
                    break;
                }
                if (!ids.contains(id)) {
                    ids.add(id);
                }
            }
        }
        if (!known || ids.size() != size) {
            changed = true;
            while (rotations.size() > WEEKS_KEPT) {
                Iterator<String> oldest = rotations.keySet().iterator();
                oldest.next();
                oldest.remove();
            }
        }
        List<Entry> rotation = new ArrayList<>();
        for (int id : ids) {
            rotation.add(courses.get(id));
        }
        return rotation.isEmpty() ? examples() : rotation;
    }

    /**
     * The ids of the best courses for a rotation: none disliked more than liked, the most liked in the
     * week before first, then the most liked of all, the most finished, the oldest.
     */
    static List<Integer> choose(Collection<Entry> entries, String weekBefore, int size) {
        List<Entry> eligible = new ArrayList<>();
        for (Entry entry : entries) {
            if (!entry.example() && entry.net() >= 0) {
                eligible.add(entry);
            }
        }
        eligible.sort(Comparator.comparingInt((Entry e) -> -e.netIn(weekBefore)).thenComparingInt(e -> -e.net())
                .thenComparingInt(e -> -e.bests.size()).thenComparingInt(e -> e.id));
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < size && i < eligible.size(); i++) {
            ids.add(eligible.get(i).id);
        }
        return ids;
    }

    /** The courses of the players, the last published first. */
    List<Entry> newest() {
        List<Entry> newest = new ArrayList<>(courses.values());
        newest.sort(Comparator.comparingLong((Entry e) -> -e.created).thenComparingInt(e -> -e.id));
        return newest;
    }

    /** The courses of the players, the most liked first (likes less dislikes, then likes, then the oldest). */
    List<Entry> best() {
        List<Entry> best = new ArrayList<>(courses.values());
        best.sort(Comparator.comparingInt((Entry e) -> -e.net()).thenComparingInt(e -> -e.likes()).thenComparingInt(e -> e.id));
        return best;
    }

    /** The courses this player published, the last first. */
    List<Entry> of(UUID author) {
        List<Entry> mine = new ArrayList<>();
        for (Entry entry : newest()) {
            if (author.equals(entry.author)) {
                mine.add(entry);
            }
        }
        return mine;
    }

    int countOf(UUID author) {
        return of(author).size();
    }

    /** Publishes a draft checked by its game (its name, a start and a finish, finished by its maker): the course. */
    Entry publish(UUID author, String authorName, PlayerCourse course, long madeIn, long now) {
        Entry entry = new Entry(nextId++, course.copy(), author, authorName, now, madeIn);
        courses.put(entry.id, entry);
        drafts.remove(author);
        changed = true;
        return entry;
    }

    /** Takes a published course away (its maker, the staff), kept aside with its votes and times: true if it was there. */
    boolean remove(int id, String by, long now) {
        Entry entry = courses.remove(id);
        if (entry == null) {
            return false;
        }
        entry.removedBy = by;
        entry.removedAt = now;
        removed.put(id, entry);
        changed = true;
        return true;
    }

    /** The courses taken away (the tests). */
    Collection<Entry> removed() {
        return Collections.unmodifiableCollection(removed.values());
    }

    /** A like or a dislike of a player who finished the course (not its maker), counted in this week. */
    Voted vote(int id, UUID voter, boolean like, String week) {
        Entry entry = get(id);
        if (entry == null) {
            return Voted.NO_COURSE;
        }
        if (entry.example()) {
            return Voted.EXAMPLE;
        }
        if (voter.equals(entry.author)) {
            return Voted.OWN;
        }
        if (!entry.bests.containsKey(voter)) {
            return Voted.NOT_FINISHED;
        }
        int value = like ? 1 : -1;
        Vote before = entry.votes.get(voter);
        if (before != null && before.value == value) {
            return Voted.SAME;
        }
        entry.votes.put(voter, new Vote(value, week));
        changed = true;
        return before == null ? Voted.DONE : Voted.CHANGED;
    }

    /** A run of this player finished on the course in this time: their best kept (with their name now); null if no such course. */
    Finish finished(int id, UUID player, String name, long ms) {
        Entry entry = get(id);
        if (entry == null) {
            return null;
        }
        Best before = entry.bests.get(player);
        boolean best = before == null || ms < before.ms;
        if (best) {
            entry.bests.put(player, new Best(name, ms));
            changed = true;
        } else if (!before.name.equals(name)) {
            entry.bests.put(player, new Best(name, before.ms));
            changed = true;
        }
        return new Finish(before == null, best, before == null ? 0L : before.ms, entry.rankOf(player));
    }

    // --- Drafts -----------------------------------------------------------------------------------

    /** The draft of this maker, or null. */
    PlayerCourse draft(UUID author) {
        return drafts.get(author);
    }

    /** A new draft for this maker (a floor and the start), in the place of the one they had. */
    PlayerCourse newDraft(UUID author) {
        PlayerCourse draft = PlayerCourse.starter();
        drafts.put(author, draft);
        changed = true;
        return draft;
    }

    /** A draft changed: written with the next save. */
    void changed() {
        changed = true;
    }

    // --- A course asked for -------------------------------------------------------------------------

    /** The course this player asked for (/course play), for their next game of Course Maker. */
    void want(UUID player, int id) {
        wanted.put(player, new long[] {id, System.currentTimeMillis()});
    }

    /** The course this player asked for in the last minute, now taken; or null. */
    Integer takeWanted(UUID player) {
        long[] asked = wanted.remove(player);
        return asked == null || System.currentTimeMillis() - asked[1] > WANTED_MS ? null : (int) asked[0];
    }

    // --- courses.yml ---------------------------------------------------------------------------------

    /** Reads the file, if there is one; if it can't be read, or lines of it are left out, it is first kept as it was. */
    void load() {
        if (!file.isFile()) {
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        boolean read = true;
        try {
            yaml.loadFromString(Utf8Config.text(Files.readAllBytes(file.toPath()), Charset.defaultCharset()));
        } catch (IOException | InvalidConfigurationException e) {
            logger.log(Level.SEVERE, "courses.yml can't be read: it is kept as it was, the courses start empty", e);
            read = false;
        }
        if (read) {
            read(yaml);
        }
        if (!read || leftOut) {
            File kept = new File(file.getPath() + ".kept-" + System.currentTimeMillis());
            try {
                Files.copy(file.toPath(), kept.toPath());
                logger.warning("courses.yml: the file as it was is kept in " + kept.getName());
            } catch (IOException e) {
                logger.log(Level.SEVERE, "courses.yml could not be kept as it was: it won't be written over", e);
                frozen = true;
            }
        }
    }

    /** Reads the courses of this text of courses.yml (the tests), in the place of none. */
    void read(ConfigurationSection root) {
        int highest = 0;
        for (String part : new String[] {"courses", "removed"}) {
            ConfigurationSection published = root.getConfigurationSection(part);
            for (String key : published == null ? Collections.<String>emptySet() : published.getKeys(false)) {
                Entry entry = readEntry(published.getConfigurationSection(key), key, part + "." + key);
                if (entry == null) {
                    continue;
                }
                highest = Math.max(highest, entry.id);
                if (part.equals("removed")) {
                    entry.removedBy = published.getString(key + ".removed-by", "?");
                    entry.removedAt = published.getLong(key + ".removed-at");
                    removed.put(entry.id, entry);
                } else if (!entry.course.problems().isEmpty() || PlayerCourse.nameProblem(entry.course.name) != null) {
                    // kept aside, as one taken away: its votes and times stay in the file
                    logger.warning("courses.yml: the course " + key + " can't be played (no start, no finish, no name...): kept aside");
                    entry.removedBy = CANT_BE_PLAYED;
                    entry.removedAt = System.currentTimeMillis();
                    removed.put(entry.id, entry);
                    changed = true;
                } else {
                    courses.put(entry.id, entry);
                }
            }
        }
        nextId = Math.max(root.getInt("next-id", 1), highest + 1);
        ConfigurationSection drafted = root.getConfigurationSection("drafts");
        for (String key : drafted == null ? Collections.<String>emptySet() : drafted.getKeys(false)) {
            try {
                PlayerCourse course = course(drafted.getConfigurationSection(key), "drafts." + key);
                if (course != null) {
                    drafts.put(UUID.fromString(key), course);
                }
            } catch (IllegalArgumentException e) {
                logger.warning("courses.yml: drafts." + key + " is not a player: skipped");
                leftOut = true;
            }
        }
        ConfigurationSection examplesRead = root.getConfigurationSection("examples");
        for (Entry example : examples) {
            ConfigurationSection section = examplesRead == null ? null : examplesRead.getConfigurationSection(String.valueOf(example.id));
            if (section != null) {
                readMarks(section, example, "examples." + example.id);
            }
        }
        ConfigurationSection weeks = root.getConfigurationSection("rotations");
        for (String week : weeks == null ? Collections.<String>emptySet() : weeks.getKeys(false)) {
            rotations.put(week, new ArrayList<>(weeks.getIntegerList(week)));
        }
    }

    /** A course published as the file has it (with its votes and times), or null (said in the log) if it is not one. */
    private Entry readEntry(ConfigurationSection section, String key, String path) {
        try {
            int id = Integer.parseInt(key);
            UUID author = UUID.fromString(section.getString("author", ""));
            PlayerCourse course = course(section, path);
            if (id <= 0 || course == null) {
                logger.warning("courses.yml: " + path + " has no blocks or a wrong number: skipped");
                leftOut = true;
                return null;
            }
            Entry entry = new Entry(id, course, author, section.getString("author-name", "?"), section.getLong("created"),
                    section.getLong("made-in"));
            readMarks(section, entry, path);
            return entry;
        } catch (IllegalArgumentException | NullPointerException e) {
            logger.warning("courses.yml: " + path + " is not a course (its number, its maker): skipped");
            leftOut = true;
            return null;
        }
    }

    /** The course of a section (its name, kind, blocks given, blocks), or null if it has none of its blocks. */
    private PlayerCourse course(ConfigurationSection section, String path) {
        if (section == null) {
            return null;
        }
        PlayerCourse course = new PlayerCourse();
        course.name = section.getString("name");
        PlayerCourse.Kind kind = PlayerCourse.Kind.of(section.getString("kind", "bridge"));
        course.kind = kind == null ? PlayerCourse.Kind.BRIDGE : kind;
        course.blocks = Math.max(PlayerCourse.LEAST_BLOCKS, Math.min(PlayerCourse.MOST_BLOCKS,
                section.getInt("blocks", PlayerCourse.DEFAULT_BLOCKS)));
        int wrong = course.decodeAll(section.getStringList("pieces"));
        if (wrong > 0) {
            logger.warning("courses.yml: " + path + ": " + wrong + " lines are not blocks of a course (or too many): left out");
            leftOut = true;
        }
        return course.size() == 0 ? null : course;
    }

    /** The votes ("1 2026w49") and the best times ("12345 Name") of a course, a wrong line left out. */
    private void readMarks(ConfigurationSection section, Entry entry, String path) {
        ConfigurationSection votes = section.getConfigurationSection("votes");
        for (String key : votes == null ? Collections.<String>emptySet() : votes.getKeys(false)) {
            String[] parts = votes.getString(key, "").split(" ", 2);
            try {
                int value = Integer.parseInt(parts[0]);
                if (parts.length == 2 && (value == 1 || value == -1)) {
                    entry.votes.put(UUID.fromString(key), new Vote(value, parts[1]));
                    continue;
                }
            } catch (IllegalArgumentException e) {
                // said below
            }
            logger.warning("courses.yml: " + path + ".votes." + key + " is not a vote: left out");
            leftOut = true;
        }
        ConfigurationSection bests = section.getConfigurationSection("bests");
        for (String key : bests == null ? Collections.<String>emptySet() : bests.getKeys(false)) {
            String[] parts = bests.getString(key, "").split(" ", 2);
            try {
                long ms = Long.parseLong(parts[0]);
                if (parts.length == 2 && ms > 0) {
                    entry.bests.put(UUID.fromString(key), new Best(parts[1], ms));
                    continue;
                }
            } catch (IllegalArgumentException e) {
                // said below
            }
            logger.warning("courses.yml: " + path + ".bests." + key + " is not a time: left out");
            leftOut = true;
        }
    }

    /** All of it as the text of courses.yml. */
    String text() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("next-id", nextId);
        for (Entry entry : courses.values()) {
            writeEntry(yaml, "courses." + entry.id, entry);
        }
        for (Entry entry : removed.values()) {
            String path = "removed." + entry.id;
            writeEntry(yaml, path, entry);
            yaml.set(path + ".removed-by", entry.removedBy);
            yaml.set(path + ".removed-at", entry.removedAt);
        }
        for (Map.Entry<UUID, PlayerCourse> draft : drafts.entrySet()) {
            writeCourse(yaml, "drafts." + draft.getKey(), draft.getValue());
        }
        for (Entry example : examples) {
            writeMarks(yaml, "examples." + example.id, example);
        }
        for (Map.Entry<String, List<Integer>> week : rotations.entrySet()) {
            yaml.set("rotations." + week.getKey(), new ArrayList<>(week.getValue()));
        }
        return "# The courses of Course Maker: published, taken away, drafts, votes, best times, rotations (written by RagoPractice).\n"
                + yaml.saveToString();
    }

    private static void writeEntry(YamlConfiguration yaml, String path, Entry entry) {
        writeCourse(yaml, path, entry.course);
        yaml.set(path + ".author", entry.author.toString());
        yaml.set(path + ".author-name", entry.authorName);
        yaml.set(path + ".created", entry.created);
        yaml.set(path + ".made-in", entry.madeIn);
        writeMarks(yaml, path, entry);
    }

    private static void writeCourse(YamlConfiguration yaml, String path, PlayerCourse course) {
        if (course.name != null) {
            yaml.set(path + ".name", course.name);
        }
        yaml.set(path + ".kind", course.kind.key);
        yaml.set(path + ".blocks", course.blocks);
        yaml.set(path + ".pieces", course.encoded());
    }

    private static void writeMarks(YamlConfiguration yaml, String path, Entry entry) {
        for (Map.Entry<UUID, Vote> vote : entry.votes.entrySet()) {
            yaml.set(path + ".votes." + vote.getKey(), vote.getValue().value + " " + vote.getValue().week);
        }
        for (Map.Entry<UUID, Best> best : entry.bests.entrySet()) {
            yaml.set(path + ".bests." + best.getKey(), best.getValue().ms + " " + best.getValue().name);
        }
    }

    /** Writes the file if something changed since the last time, off the main thread (every ten seconds). */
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

    /** Writes this text to courses.yml; false (and said in the log) if it could not be written. */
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
            logger.log(Level.WARNING, "courses.yml could not be written", e);
            return false;
        }
    }
}
