package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.PlayerCourses.Entry;
import gg.rago.practice.PlayerCourses.Finish;
import gg.rago.practice.PlayerCourses.Voted;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Course Maker (the analysis of 5/12): the courses published, the votes (a finish first, not on
 * one's own), the best times, the rotation of the week, and courses.yml.
 */
class PlayerCoursesTest {

    private static final Logger LOG = Logger.getLogger("courses-test");
    private static final String WEEK_BEFORE = "2026w48";
    private static final String WEEK = "2026w49";

    @TempDir
    File folder;

    private static UUID player(int n) {
        return UUID.fromString(String.format("00000000-0000-0000-0000-%012d", n));
    }

    private PlayerCourses store() {
        return new PlayerCourses(LOG, new File(folder, "courses.yml"));
    }

    private static PlayerCourse course(String name) {
        PlayerCourse course = PlayerCourse.firstBridge();
        course.name = name;
        return course;
    }

    private static List<Integer> ids(List<Entry> entries) {
        List<Integer> ids = new ArrayList<>();
        for (Entry entry : entries) {
            ids.add(entry.id);
        }
        return ids;
    }

    /** The copies of courses.yml kept as they were. */
    private File[] kept() {
        File[] kept = folder.listFiles((dir, name) -> name.startsWith("courses.yml.kept-"));
        return kept == null ? new File[0] : kept;
    }

    /** Votes of these players on a course (each finishes it first), likes then dislikes, in this week. */
    private static void votes(PlayerCourses store, int id, int likes, int dislikes, String week, int firstVoter) {
        for (int i = 0; i < likes + dislikes; i++) {
            UUID voter = player(firstVoter + i);
            store.finished(id, voter, "V" + (firstVoter + i), 5000 + i);
            assertEquals(Voted.DONE, store.vote(id, voter, i < likes, week));
        }
    }

    @Test
    void theRotationTakesTheMostLikedOfTheWeekBeforeThenStaysAllWeek() {
        PlayerCourses store = store();
        int[] id = new int[8];
        for (int i = 1; i <= 7; i++) {
            id[i] = store.publish(player(i), "Maker" + i, course("Course " + (char) ('A' + i - 1)), 4000, 1000L * i).id;
        }
        votes(store, id[1], 2, 0, WEEK_BEFORE, 100);
        votes(store, id[2], 3, 0, WEEK_BEFORE, 200);
        votes(store, id[3], 1, 0, WEEK_BEFORE, 300);
        votes(store, id[4], 1, 1, WEEK_BEFORE, 400);
        votes(store, id[5], 0, 1, WEEK_BEFORE, 500);
        votes(store, id[7], 1, 0, "2026w47", 700);
        // B (+3), A (+2), C (+1) on the week before; then G (+1 of all), D (0, finished twice) before F (0, never
        // finished); E is disliked more than liked: never in it
        assertEquals(Arrays.asList(id[2], id[1], id[3], id[7], id[4]), ids(store.rotation(WEEK, WEEK_BEFORE)));
        // the votes of the week change next week's rotation, not this one
        votes(store, id[6], 5, 0, WEEK, 600);
        assertEquals(Arrays.asList(id[2], id[1], id[3], id[7], id[4]), ids(store.rotation(WEEK, WEEK_BEFORE)));
        assertEquals(id[6], (int) PlayerCourses.choose(Arrays.asList(store.get(id[6]), store.get(id[2])), WEEK, 5).get(0),
                "next week: F first");
        // a course taken away: its place goes to the best one since
        assertTrue(store.remove(id[3], "Staff", 9000L));
        assertEquals(Arrays.asList(id[2], id[1], id[7], id[4], id[6]), ids(store.rotation(WEEK, WEEK_BEFORE)));
        assertNull(store.get(id[3]));
        assertEquals(1, store.removed().size(), "kept aside");
        assertFalse(store.remove(id[3], "Staff", 9000L));
    }

    @Test
    void withNoCourseOfThePlayersTheRotationIsThePlugins() {
        PlayerCourses store = store();
        assertEquals(Arrays.asList(-1, -2), ids(store.rotation(WEEK, WEEK_BEFORE)));
        assertEquals("First Bridge", store.get(-1).name());
        assertTrue(store.get(-2).example());
        int disliked = store.publish(player(1), "One", course("Too hard"), 4000, 1L).id;
        votes(store, disliked, 0, 2, WEEK_BEFORE, 10);
        assertEquals(Arrays.asList(-1, -2), ids(store.rotation(WEEK, WEEK_BEFORE)), "a disliked course stays out");
        assertTrue(store.newest().size() == 1 && store.best().size() == 1, "but it is in the other lists");
    }

    @Test
    void aVoteNeedsAFinishAndNotOnOnesOwnCourse() {
        PlayerCourses store = store();
        UUID maker = player(1);
        UUID other = player(2);
        int id = store.publish(maker, "Maker", course("Sky"), 4000, 1L).id;
        assertEquals(Voted.NOT_FINISHED, store.vote(id, other, true, WEEK));
        assertEquals(Voted.OWN, store.vote(id, maker, true, WEEK));
        assertEquals(Voted.NO_COURSE, store.vote(99, other, true, WEEK));
        store.finished(-1, other, "Other", 3000);
        assertEquals(Voted.EXAMPLE, store.vote(-1, other, true, WEEK), "the plugin's courses take no votes");
        store.finished(id, other, "Other", 6000);
        assertEquals(Voted.DONE, store.vote(id, other, true, WEEK));
        assertEquals(Voted.SAME, store.vote(id, other, true, WEEK));
        assertEquals(Voted.CHANGED, store.vote(id, other, false, WEEK));
        Entry entry = store.get(id);
        assertEquals(0, entry.likes());
        assertEquals(1, entry.dislikes());
        assertEquals(-1, entry.net());
        assertEquals(-1, entry.netIn(WEEK));
        assertEquals(0, entry.netIn(WEEK_BEFORE));
    }

    @Test
    void theBestTimeOfEachPlayerAndTheirPlace() {
        PlayerCourses store = store();
        int id = store.publish(player(1), "Maker", course("Fast"), 4000, 1L).id;
        Finish first = store.finished(id, player(2), "Two", 8000);
        assertTrue(first.first && first.best);
        assertEquals(1, first.rank);
        Finish slower = store.finished(id, player(2), "TwoRenamed", 9000);
        assertFalse(slower.first || slower.best);
        assertEquals(8000, slower.before);
        assertEquals("TwoRenamed", store.get(id).bests.get(player(2)).name, "the name of now");
        assertEquals(8000, store.get(id).bests.get(player(2)).ms, "the best kept");
        Finish other = store.finished(id, player(3), "Three", 7000);
        assertEquals(1, other.rank);
        assertEquals(2, store.get(id).rankOf(player(2)));
        Finish faster = store.finished(id, player(2), "Two", 6500);
        assertTrue(faster.best);
        assertEquals(8000, faster.before);
        assertEquals(1, faster.rank);
        assertEquals(0, store.get(id).rankOf(player(9)));
        assertNull(store.finished(42, player(2), "Two", 1000), "no such course");
        assertNotNull(store.finished(-2, player(2), "Two", 9000), "the plugin's courses keep times too");
    }

    @Test
    void theListsAndTheDrafts() {
        PlayerCourses store = store();
        UUID maker = player(1);
        assertNull(store.draft(maker));
        PlayerCourse draft = store.newDraft(maker);
        assertSame(draft, store.draft(maker));
        draft.name = "Mine";
        int a = store.publish(maker, "Maker", draft, 4000, 100L).id;
        assertNull(store.draft(maker), "published: no draft anymore");
        int b = store.publish(player(2), "Two", course("Theirs"), 4000, 200L).id;
        int c = store.publish(maker, "Maker", course("Mine again"), 4000, 300L).id;
        assertEquals(Arrays.asList(c, b, a), ids(store.newest()));
        assertEquals(Arrays.asList(c, a), ids(store.of(maker)));
        assertEquals(2, store.countOf(maker));
        votes(store, b, 1, 0, WEEK, 50);
        votes(store, a, 1, 1, WEEK, 60);
        assertEquals(Arrays.asList(b, a, c), ids(store.best()), "b liked; a and c even, a liked once");
        draft.put(new PlayerCourse.Piece(0, 3, 0, org.bukkit.Material.WOOL, 0));
        assertEquals(10, draft.size());
        assertEquals(9, store.get(a).course.size(), "what is published is a copy");
    }

    @Test
    void aCourseAskedForWaitsForTheNextGame() {
        PlayerCourses store = store();
        assertNull(store.takeWanted(player(1)));
        store.want(player(1), 7);
        assertEquals(Integer.valueOf(7), store.takeWanted(player(1)));
        assertNull(store.takeWanted(player(1)), "once");
    }

    @Test
    void everythingComesBackFromCoursesYml() throws Exception {
        PlayerCourses store = store();
        PlayerCourse clutch = PlayerCourse.gapClutch();
        clutch.name = "Clutch Lane";
        clutch.blocks = 6;
        int a = store.publish(player(1), "Maker", clutch, 4321, 1000L).id;
        int b = store.publish(player(2), "Two", course("Gone"), 5000, 2000L).id;
        votes(store, a, 2, 1, WEEK_BEFORE, 10);
        store.finished(-1, player(5), "Five", 3333);
        PlayerCourse draft = store.newDraft(player(3));
        draft.name = "Work in progress";
        draft.kind = PlayerCourse.Kind.CLUTCH;
        store.rotation(WEEK, WEEK_BEFORE);
        store.remove(b, "Two", 3000L);
        store.saveNow();
        assertFalse(new File(folder, "courses.yml.tmp").exists(), "written whole, then moved");
        assertEquals(0, kept().length, "nothing left out: no copy of the file");

        PlayerCourses read = store();
        read.load();
        Entry entry = read.get(a);
        assertEquals("Clutch Lane", entry.name());
        assertEquals(PlayerCourse.Kind.CLUTCH, entry.course.kind);
        assertEquals(6, entry.course.blocks);
        assertEquals(clutch.encoded(), entry.course.encoded());
        assertEquals(player(1), entry.author);
        assertEquals("Maker", entry.authorName);
        assertEquals(1000L, entry.created);
        assertEquals(4321L, entry.madeIn);
        assertEquals(2, entry.likes());
        assertEquals(1, entry.dislikes());
        assertEquals(1, entry.netIn(WEEK_BEFORE));
        assertEquals(3, entry.bests.size());
        assertEquals(5000L, entry.bests.get(player(10)).ms);
        assertEquals("V10", entry.bests.get(player(10)).name);
        assertEquals(3333L, read.get(-1).bests.get(player(5)).ms, "the times on the plugin's courses");
        assertEquals("Work in progress", read.draft(player(3)).name);
        assertEquals(PlayerCourse.Kind.CLUTCH, read.draft(player(3)).kind);
        assertNull(read.get(b), "taken away");
        assertEquals("Two", read.removed().iterator().next().removedBy);
        assertEquals(Arrays.asList(a), ids(read.rotation(WEEK, WEEK_BEFORE)), "the rotation of the week, as made");
        int next = read.publish(player(4), "Four", course("Next one"), 4000, 4000L).id;
        assertTrue(next > b, "a number never given twice, even after a course taken away");
    }

    @Test
    void aWrongCourseInTheFileIsLeftOut() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("next-id: 3\n"
                + "courses:\n"
                + "  '1':\n"
                + "    name: No finish\n"
                + "    kind: bridge\n"
                + "    blocks: 4\n"
                + "    pieces: ['0 0 0 EMERALD_BLOCK 4', '1 0 0 WOOL 0']\n"
                + "    author: " + player(1) + "\n"
                + "  '2':\n"
                + "    name: Fine\n"
                + "    kind: clutch\n"
                + "    blocks: 99\n"
                + "    pieces: ['0 0 0 EMERALD_BLOCK 4', '0 0 -5 GOLD_BLOCK 0', '0 0 -6 STONE 0']\n"
                + "    author: " + player(2) + "\n"
                + "    votes:\n"
                + "      " + player(3) + ": 1 2026w48\n"
                + "      " + player(4) + ": 7 2026w48\n"
                + "  '7':\n"
                + "    name: Bad maker\n"
                + "    pieces: ['0 0 0 EMERALD_BLOCK 4', '0 0 -5 GOLD_BLOCK 0']\n"
                + "    author: nobody\n");
        PlayerCourses store = store();
        store.read(yaml);
        assertNull(store.get(1), "no finish: can't be played");
        assertEquals(PlayerCourses.CANT_BE_PLAYED, store.removed().iterator().next().removedBy, "but kept aside, in the file");
        assertEquals(1, store.removed().iterator().next().id);
        assertNull(store.get(7), "no maker");
        Entry fine = store.get(2);
        assertNotNull(fine);
        assertEquals(2, fine.course.size(), "the stone left out");
        assertEquals(PlayerCourse.MOST_BLOCKS, fine.course.blocks, "the blocks within the most");
        assertEquals(1, fine.votes.size(), "the wrong vote left out");
        assertEquals(3, store.publish(player(5), "Five", course("Third"), 4000, 1L).id);
    }

    @Test
    void aFileWithLinesLeftOutIsKeptAsItWas() throws Exception {
        File file = new File(folder, "courses.yml");
        String text = "next-id: 2\n"
                + "courses:\n"
                + "  '1':\n"
                + "    name: Kept\n"
                + "    pieces: ['0 0 0 EMERALD_BLOCK 4', '0 0 -5 GOLD_BLOCK 0', '0 0 -6 BEDROCK 0']\n"
                + "    author: " + player(1) + "\n";
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        PlayerCourses store = store();
        store.load();
        assertEquals(2, store.get(1).course.size(), "the bedrock left out");
        assertEquals(1, kept().length);
        assertEquals(text, new String(Files.readAllBytes(kept()[0].toPath()), StandardCharsets.UTF_8), "the file as it was");
    }

    @Test
    void aFileThatCantBeReadIsKeptBeforeAnythingIsWritten() throws Exception {
        File file = new File(folder, "courses.yml");
        String text = "courses: [this is: not: yaml\n";
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        PlayerCourses store = store();
        store.load();
        assertTrue(store.newest().isEmpty());
        assertEquals(1, kept().length);
        assertEquals(text, new String(Files.readAllBytes(kept()[0].toPath()), StandardCharsets.UTF_8));
        store.publish(player(1), "One", course("After"), 4000, 1L);
        store.saveNow();
        PlayerCourses read = store();
        read.load();
        assertEquals("After", read.get(1).name(), "the new file is written; the old one stays kept");
        assertEquals(1, kept().length);
    }
}
