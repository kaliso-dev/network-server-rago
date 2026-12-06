package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.lobby.api.ModeRecord;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScenarioRecordsTest {

    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID CID = UUID.fromString("00000000-0000-0000-0000-00000000000c");

    @TempDir
    File folder;

    private static Logger quiet() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    private File file() {
        return new File(folder, "rbw-scenarios.yml");
    }

    private int keptCopies() {
        File[] kept = folder.listFiles((dir, name) -> name.startsWith("rbw-scenarios.yml.kept-"));
        return kept == null ? 0 : kept.length;
    }

    @Test
    void eachSituationKeepsEachPlayersBest() {
        ScenarioRecords records = new ScenarioRecords(file(), null, quiet());
        assertTrue(records.record("stop-rush", ANA, "Ana", 9_000L), "a first time");
        assertFalse(records.record("stop-rush", ANA, "Ana", 9_500L), "slower: not kept");
        assertFalse(records.record("stop-rush", ANA, "Ana", 9_000L), "as fast: not kept");
        assertTrue(records.record("stop-rush", ANA, "Ana", 8_000L), "faster: kept");
        assertFalse(records.record("stop-rush", BOB, "Bob", 0L), "no time");
        assertEquals(Long.valueOf(8_000L), records.best("stop-rush", ANA));
        assertNull(records.best("beat-respawn", ANA), "each situation its own");
        assertNull(records.best("stop-rush", BOB));
        records.record("stop-rush", BOB, "Bob", 7_000L);
        records.record("stop-rush", CID, "cid", 8_000L);
        assertEquals(BOB, records.top("stop-rush").player);
        assertEquals(7_000L, records.top("stop-rush").millis);
        assertEquals(ANA, records.ranked("stop-rush").get(1).player, "at equal times, by name");
        assertEquals(CID, records.ranked("stop-rush").get(2).player);
        assertEquals(1, records.rank("stop-rush", BOB));
        assertEquals(3, records.rank("stop-rush", CID));
        assertEquals(0, records.rank("save-bed", BOB), "no time");
        assertNull(records.top("save-bed"));
    }

    @Test
    void theRecordsComeBackFromTheirFile() throws Exception {
        ScenarioRecords records = new ScenarioRecords(file(), Runnable::run, quiet());
        records.record("stop-rush", ANA, "Ana", 8_250L);
        records.record("save-bed", BOB, "Bob", 12_000L);
        assertTrue(file().isFile(), "written at once by this executor");
        ScenarioRecords again = new ScenarioRecords(file(), null, quiet());
        again.load();
        assertEquals(Long.valueOf(8_250L), again.best("stop-rush", ANA));
        assertEquals(Long.valueOf(12_000L), again.best("save-bed", BOB));
        assertEquals("Bob", again.top("save-bed").name);
        assertEquals(0, keptCopies(), "nothing to keep aside");
        assertEquals(0, again.read(records.toYaml()), "no line left out");
    }

    @Test
    void linesLeftOutAreKeptAsTheyWere() throws Exception {
        String text = "records:\n  stop-rush:\n    " + ANA + ": 8000\n    not-a-player: 5000\n    " + BOB + ": -3\n"
                + "    " + CID + ": soon\n  save-bed: 12\nnoms:\n  " + ANA + ": Ana\n  " + BOB + ": [1, 2]\n";
        Files.write(file().toPath(), text.getBytes(StandardCharsets.UTF_8));
        ScenarioRecords records = new ScenarioRecords(file(), Runnable::run, quiet());
        assertEquals(5, new ScenarioRecords(file(), null, quiet()).read(text), "a bad id, a time below 0, a word, a"
                + " situation that is not one, a name that is not one");
        records.load();
        assertEquals(Long.valueOf(8_000L), records.best("stop-rush", ANA), "the good lines stay");
        assertEquals("Ana", records.top("stop-rush").name);
        assertEquals(1, keptCopies(), "the file kept as it was before anything is written over it");
        assertFalse(records.frozen());
    }

    @Test
    void aFileThatCannotBeReadIsKeptAndTheRecordsStartAgain() throws Exception {
        Files.write(file().toPath(), "records: [\n  : :\n".getBytes(StandardCharsets.UTF_8));
        ScenarioRecords records = new ScenarioRecords(file(), Runnable::run, quiet());
        records.load();
        assertNull(records.top("stop-rush"));
        assertEquals(1, keptCopies());
        assertTrue(records.record("stop-rush", ANA, "Ana", 9_000L));
        ScenarioRecords again = new ScenarioRecords(file(), null, quiet());
        again.load();
        assertEquals(Long.valueOf(9_000L), again.best("stop-rush", ANA), "written again once kept");
    }

    @Test
    void theLobbyShowsTheFirstSituationsTop() {
        ScenarioRecords records = new ScenarioRecords(file(), null, quiet());
        records.record("stop-rush", ANA, "Ana", 8_254L);
        records.record("stop-rush", BOB, "Bob", 7_000L);
        records.record("stop-rush", CID, "Cid", 9_999L);
        ModeRecord record = records.modeRecord("stop-rush", "Stop the Rush", ANA, 2);
        assertEquals("Stop the Rush", record.name);
        assertEquals(2, record.top.size(), "this many at most");
        assertEquals("Bob", record.top.get(0).getKey());
        assertEquals("7.00 s", record.top.get(0).getValue());
        assertEquals("8.25 s", record.best);
        assertEquals(2, record.place);
        ModeRecord none = records.modeRecord("stop-rush", "Stop the Rush", null, 3);
        assertNull(none.best, "no viewer");
        assertEquals(0, none.place);
        assertEquals(3, none.top.size());
    }
}
