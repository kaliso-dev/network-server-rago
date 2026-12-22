package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.GhostStore.Choice;
import gg.rago.practice.GhostStore.Ghost;
import gg.rago.practice.GhostStore.Look;
import gg.rago.practice.GhostStore.Settings;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Ghost Ranked: the ghosts kept, the one a racer meets, the rating of a ghost, ghosts.yml, the settings. */
class GhostStoreTest {

    private static final Logger LOG = Logger.getLogger("GhostStoreTest");
    private static final GhostCourse SAKURA = GhostCourse.of("sakura");
    private static final GhostCourse FROST = GhostCourse.of("frost");
    private static final GhostCourse EMBER = GhostCourse.of("ember");
    private static final Predicate<UUID> NOBODY = owner -> false;
    private static final UUID RACER = id(99);

    @TempDir
    File folder;

    private GhostStore store() {
        return new GhostStore(LOG, new File(folder, "ghosts.yml"));
    }

    private static UUID id(int n) {
        return new UUID(0x6A05L, n);
    }

    private static Look look(String name) {
        return new Look(name, "skin-" + name, "signature-" + name);
    }

    /** A ghost of this owner on this course, at this rating (its run: the server's at this pace). */
    private static Ghost ghost(GhostStore store, GhostCourse course, UUID owner, int rating, double pace) {
        assertTrue(store.offer(course, owner, look("p" + owner.getLeastSignificantBits()), GhostRun.house(course, pace), rating, 1000L));
        return store.ghostOf(course.id, owner);
    }

    @Test
    void aPlayersBestRunIsTheirGhostOnACourse() {
        GhostStore store = store();
        UUID a = id(1);
        GhostRun medium = GhostRun.house(SAKURA, 5.0);
        assertTrue(store.offer(SAKURA, a, look("Abel"), medium, 500, 1000L));
        Ghost ghost = store.ghostOf("sakura", a);
        assertNotNull(ghost);
        assertEquals(medium.ticks(), ghost.ticks);
        assertEquals(SAKURA.version, ghost.version);
        assertEquals(500, ghost.rating());
        assertEquals(medium.ticks(), ghost.run().ticks());
        assertNull(store.ghostOf("frost", a));

        assertFalse(store.offer(SAKURA, a, look("Abel2"), GhostRun.house(SAKURA, 3.2), 700, 2000L), "slower: not kept");
        assertSame(ghost, store.ghostOf("sakura", a));
        assertEquals("Abel2", store.lookOf(a).name, "the look is the last one");

        store.raced(ghost, 500, -1);
        assertEquals(510, ghost.rating());
        GhostRun fast = GhostRun.house(SAKURA, 6.6);
        assertTrue(store.offer(SAKURA, a, look("Abel"), fast, 480, 3000L));
        Ghost faster = store.ghostOf("sakura", a);
        assertEquals(fast.ticks(), faster.ticks);
        assertEquals(510, faster.rating(), "a faster run is no weaker ghost");
        assertEquals(0, faster.races);
        assertEquals(3000L, faster.at);
        assertEquals(1, store.ghostsOf("sakura").size());
    }

    @Test
    void pastTheGhostsKeptForACourseTheOldestGoes() {
        GhostStore store = store();
        store.settings(new Settings(new int[] {50}, 5, 2, 20, 15, 3.2, 6.6));
        GhostRun run = GhostRun.house(SAKURA, 4);
        store.offer(SAKURA, id(1), look("a"), run, 500, 1L);
        store.offer(SAKURA, id(2), look("b"), run, 500, 2L);
        store.offer(SAKURA, id(3), look("c"), run, 500, 3L);
        assertNull(store.ghostOf("sakura", id(1)));
        assertNotNull(store.ghostOf("sakura", id(2)));
        assertNotNull(store.ghostOf("sakura", id(3)));
        // a better run of one kept never pushes itself out
        store.offer(SAKURA, id(2), look("b"), GhostRun.house(SAKURA, 6), 500, 4L);
        assertNotNull(store.ghostOf("sakura", id(2)));
        assertNotNull(store.ghostOf("sakura", id(3)));
        assertEquals(2, store.ghostsOf("sakura").size());
    }

    @Test
    void aRacerMeetsAGhostInTheNarrowestWidthOfEloThatHasOne() {
        GhostStore store = store();
        Ghost near = ghost(store, SAKURA, id(1), 480, 5);
        Ghost further = ghost(store, FROST, id(2), 620, 5);
        ghost(store, EMBER, id(3), 900, 5);
        for (int seed = 0; seed < 20; seed++) {
            Choice choice = store.pick(GhostCourse.ALL, RACER, 500, NOBODY, new Random(seed));
            assertSame(near, choice.ghost);
            assertSame(SAKURA, choice.course);
        }
        Set<UUID> out = new HashSet<>(Arrays.asList(id(1)));
        Choice second = store.pick(GhostCourse.ALL, RACER, 500, out::contains, new Random(1));
        assertSame(further, second.ghost, "120 away: in the width of 200");
        assertSame(FROST, second.course);
        out.add(id(2));
        Choice none = store.pick(GhostCourse.ALL, RACER, 500, out::contains, new Random(1));
        assertNull(none.ghost, "400 away: the server's own");
        assertNotNull(none.course);
        // never one's own ghost
        Choice own = store.pick(GhostCourse.ALL, id(1), 480, NOBODY, new Random(1));
        assertNotEquals(id(1), own.ghost == null ? null : own.ghost.owner);
    }

    @Test
    void aGhostRacedLatelyIsMetAgainOnlyWhenNoOtherIsNear() {
        GhostStore store = store();
        Ghost a = ghost(store, FROST, id(1), 500, 5);
        Ghost b = ghost(store, FROST, id(2), 510, 5);
        store.met(RACER, "frost", a);
        for (int seed = 0; seed < 20; seed++) {
            assertSame(b, store.pick(GhostCourse.ALL, RACER, 500, NOBODY, new Random(seed)).ghost);
        }
        store.met(RACER, "frost", b);
        for (int seed = 0; seed < 20; seed++) {
            Ghost met = store.pick(GhostCourse.ALL, RACER, 500, NOBODY, new Random(seed)).ghost;
            assertTrue(met == a || met == b, "both raced lately: one of them all the same");
        }
        // the racers remembered: the last five
        GhostStore alone = store();
        Ghost only = ghost(alone, FROST, id(1), 500, 5);
        alone.met(RACER, "frost", only);
        assertSame(only, alone.pick(GhostCourse.ALL, RACER, 500, NOBODY, new Random(3)).ghost);
    }

    @Test
    void theCourseOfTheLastRaceComesLast() {
        GhostStore store = store();
        ghost(store, SAKURA, id(1), 500, 5);
        Ghost onFrost = ghost(store, FROST, id(2), 500, 5);
        store.met(RACER, "sakura", null);
        for (int seed = 0; seed < 30; seed++) {
            assertSame(onFrost, store.pick(GhostCourse.ALL, RACER, 500, NOBODY, new Random(seed)).ghost);
        }
        GhostStore empty = store();
        empty.met(RACER, "sakura", null);
        Set<String> courses = new HashSet<>();
        Random random = new Random(7);
        for (int race = 0; race < 40; race++) {
            Choice choice = empty.pick(GhostCourse.ALL, RACER, 500, NOBODY, random);
            assertNull(choice.ghost);
            assertNotEquals("sakura", choice.course.id, "the server's ghost: on another course");
            courses.add(choice.course.id);
        }
        assertEquals(3, courses.size(), "the others, at random");
    }

    @Test
    void aGhostOfAnotherShapeOfTheCourseOrUnreadableIsNotMet() {
        GhostStore store = store();
        YamlConfiguration yaml = new YamlConfiguration();
        String text = GhostRun.house(SAKURA, 5).encode();
        yaml.set("fantomes.sakura." + id(1) + ".version", SAKURA.version + 1);
        yaml.set("fantomes.sakura." + id(1) + ".ticks", 300);
        yaml.set("fantomes.sakura." + id(1) + ".cote", 500.0);
        yaml.set("fantomes.sakura." + id(1) + ".trajet", text);
        yaml.set("fantomes.sakura." + id(2) + ".version", SAKURA.version);
        yaml.set("fantomes.sakura." + id(2) + ".cote", 500.0);
        yaml.set("fantomes.sakura." + id(2) + ".trajet", "not a run");
        yaml.set("fantomes.sakura." + id(3) + ".version", SAKURA.version);
        yaml.set("fantomes.sakura.not-a-uuid.trajet", text);
        store.read(yaml);
        assertEquals(2, store.ghostsOf("sakura").size(), "no run, no ghost; no player, no ghost");
        assertNull(store.ghostOf("sakura", id(3)));
        for (int seed = 0; seed < 10; seed++) {
            assertNull(store.pick(GhostCourse.ALL, RACER, 500, NOBODY, new Random(seed)).ghost);
        }
        assertEquals("?", store.lookOf(id(1)).name);
    }

    @Test
    void aGhostsRatingMovesAsAnEloAgainstTheRacersItMeets() {
        GhostStore store = store();
        Ghost ghost = ghost(store, SAKURA, id(1), 500, 5);
        store.raced(ghost, 500, -1);
        assertEquals(510.0, ghost.rating, 1e-9, "it won against its level: +k/2");
        store.raced(ghost, 510, 0);
        assertEquals(510.0, ghost.rating, 1e-9, "a draw against its level: no change");
        store.raced(ghost, 510, 1);
        assertEquals(500.0, ghost.rating, 1e-9);
        assertEquals(3, ghost.races);
        assertEquals(1, ghost.defended);

        // a strong player's ghost recorded at a low ELO (sandbagging) soon climbs to its level
        Ghost sandbag = ghost(store, FROST, id(2), 300, 6.6);
        for (int race = 0; race < 40; race++) {
            store.raced(sandbag, 700, -1);
        }
        assertTrue(sandbag.rating > 600, "after 40 wins against 700: " + sandbag.rating);
        // and one that loses to everyone sinks, never under 0
        Ghost weak = ghost(store, EMBER, id(3), 30, 1.0);
        for (int race = 0; race < 40; race++) {
            store.raced(weak, 0, 1);
        }
        assertTrue(weak.rating >= 0 && weak.rating < 30);
        assertArrayEquals(new int[] {3, 1}, store.tally(id(1)));
        assertArrayEquals(new int[] {0, 0}, store.tally(RACER));

        GhostStore frozen = store();
        frozen.settings(new Settings(new int[] {50}, 5, 100, 0, 15, 3.2, 6.6));
        Ghost still = ghost(frozen, SAKURA, id(1), 500, 5);
        frozen.raced(still, 900, -1);
        assertEquals(500.0, still.rating, 1e-9, "k 0: ratings never move");
    }

    @Test
    void theGhostsAreKeptInGhostsYml() throws Exception {
        GhostStore store = store();
        Ghost a = ghost(store, SAKURA, id(1), 512, 5);
        ghost(store, FROST, id(2), 700, 6);
        store.raced(a, 600, -1);
        store.saveNow();
        File file = new File(folder, "ghosts.yml");
        assertTrue(file.isFile());
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains("fantomes:") && text.contains("joueurs:"), text.substring(0, Math.min(200, text.length())));

        GhostStore back = store();
        back.load();
        Ghost again = back.ghostOf("sakura", id(1));
        assertNotNull(again);
        assertEquals(a.ticks, again.ticks);
        assertEquals(a.version, again.version);
        assertEquals(a.at, again.at);
        assertEquals(Math.round(a.rating * 10) / 10.0, again.rating, 1e-9);
        assertEquals(1, again.races);
        assertEquals(1, again.defended);
        assertNull(again.run().problem(SAKURA));
        assertEquals("p1", back.lookOf(id(1)).name);
        assertEquals("skin-p1", back.lookOf(id(1)).skin);
        assertEquals("signature-p1", back.lookOf(id(1)).signature);
        assertNotNull(back.ghostOf("frost", id(2)));

        // nothing changed: nothing written
        assertTrue(file.delete());
        back.saveIfChanged();
        assertFalse(file.exists());
        back.raced(again, 500, 1);
        back.saveIfChanged();
        assertTrue(file.isFile());
    }

    @Test
    void aFileThatCantBeReadIsKeptAside() throws Exception {
        File file = new File(folder, "ghosts.yml");
        Files.write(file.toPath(), "fantomes: [not: closed".getBytes(StandardCharsets.UTF_8));
        GhostStore store = store();
        store.load();
        assertTrue(store.ghostsOf("sakura").isEmpty());
        File[] kept = folder.listFiles((dir, name) -> name.startsWith("ghosts.yml.kept-"));
        assertNotNull(kept);
        assertEquals(1, kept.length);
        assertEquals("fantomes: [not: closed", new String(Files.readAllBytes(kept[0].toPath()), StandardCharsets.UTF_8));
    }

    @Test
    void theSettingsAreCheckedAndTheServersGhostGetsFasterWithTheElo() {
        Settings d = GhostStore.DEFAULTS;
        assertNull(Settings.check(d.windows, d.recent, d.perCourse, d.k, d.graceSeconds, d.slowest, d.fastest));
        assertNotNull(Settings.check(new int[0], 5, 100, 20, 15, 3.2, 6.6));
        assertNotNull(Settings.check(new int[] {100, 50}, 5, 100, 20, 15, 3.2, 6.6));
        assertNotNull(Settings.check(new int[] {0, 50}, 5, 100, 20, 15, 3.2, 6.6));
        assertNotNull(Settings.check(new int[] {50, 3000}, 5, 100, 20, 15, 3.2, 6.6));
        assertNotNull(Settings.check(d.windows, -1, 100, 20, 15, 3.2, 6.6));
        assertNotNull(Settings.check(d.windows, 5, 0, 20, 15, 3.2, 6.6));
        assertNotNull(Settings.check(d.windows, 5, 100, 101, 15, 3.2, 6.6));
        assertNotNull(Settings.check(d.windows, 5, 100, 20, 121, 3.2, 6.6));
        assertNotNull(Settings.check(d.windows, 5, 100, 20, 15, 0.5, 6.6));
        assertNotNull(Settings.check(d.windows, 5, 100, 20, 15, 3.2, 9.5), "faster than a run may be");
        assertNotNull(Settings.check(d.windows, 5, 100, 20, 15, 7, 6));
        assertEquals(d.slowest, d.houseSpeed(0), 1e-9);
        assertEquals(d.slowest, d.houseSpeed(-50), 1e-9);
        assertEquals((d.slowest + d.fastest) / 2, d.houseSpeed(500), 1e-9);
        assertEquals(d.fastest, d.houseSpeed(1000), 1e-9);
        assertEquals(d.fastest, d.houseSpeed(2400), 1e-9);
    }

    @Test
    void theBundledConfigSaysTheDefaults() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        try (InputStreamReader in = new InputStreamReader(RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            config.load(in);
        }
        Settings d = GhostStore.DEFAULTS;
        List<Integer> widths = config.getIntegerList("ghost-ranked.ecarts-elo");
        assertEquals(d.windows.length, widths.size());
        for (int i = 0; i < widths.size(); i++) {
            assertEquals(d.windows[i], (int) widths.get(i));
        }
        assertEquals(d.recent, config.getInt("ghost-ranked.recents"));
        assertEquals(d.perCourse, config.getInt("ghost-ranked.fantomes-par-parcours"));
        assertEquals(d.k, config.getDouble("ghost-ranked.k-fantome"), 1e-9);
        assertEquals(d.graceSeconds, config.getInt("ghost-ranked.apres-le-fantome-secondes"));
        assertEquals(d.slowest, config.getDouble("ghost-ranked.fantome-du-serveur.vitesse-min"), 1e-9);
        assertEquals(d.fastest, config.getDouble("ghost-ranked.fantome-du-serveur.vitesse-max"), 1e-9);
    }
}
