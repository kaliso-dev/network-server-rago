package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.lobby.api.ModeRecord;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SkyHeistRecordsTest {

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
        return new File(folder, "sky-heist.yml");
    }

    private int keptCopies() {
        File[] kept = folder.listFiles((dir, name) -> name.startsWith("sky-heist.yml.kept-"));
        return kept == null ? 0 : kept.length;
    }

    @Test
    void eachRaidAddsItsHaulToThePlayersSeason() {
        SkyHeistRecords records = new SkyHeistRecords(file(), null, quiet());
        records.record(3, Arrays.asList(new SkyHeistRecords.Raid(ANA, "Ana", 120, true),
                new SkyHeistRecords.Raid(BOB, "Bob", 0, false)));
        records.record(3, Collections.singletonList(new SkyHeistRecords.Raid(ANA, "Ana", 45, true)));
        SkyHeistRecords.Season ana = records.of(3, ANA);
        assertEquals(165, ana.total, "all the gold got out this season");
        assertEquals(120, ana.best, "the best raid");
        assertEquals(2, ana.extractions);
        assertEquals(2, ana.raids);
        SkyHeistRecords.Season bob = records.of(3, BOB);
        assertEquals(0, bob.total, "a death loses it all");
        assertEquals(1, bob.raids, "a raid all the same");
        assertEquals(0, bob.extractions);
        assertNull(records.of(2, ANA), "each season its own");
        assertEquals(0, records.total(4, ANA));
        records.record(3, Collections.singletonList(new SkyHeistRecords.Raid(CID, "Cid", -5, true)));
        assertEquals(0, records.total(3, CID), "never below nothing");
    }

    @Test
    void theBoardRanksTheMostGoldFirst() {
        SkyHeistRecords records = new SkyHeistRecords(file(), null, quiet());
        records.record(1, Arrays.asList(new SkyHeistRecords.Raid(ANA, "Ana", 100, true),
                new SkyHeistRecords.Raid(BOB, "Bob", 100, true), new SkyHeistRecords.Raid(CID, "Cid", 0, false)));
        records.record(1, Collections.singletonList(new SkyHeistRecords.Raid(BOB, "Bob", 20, true)));
        records.record(1, Collections.singletonList(new SkyHeistRecords.Raid(ANA, "Ana", 20, true)));
        // level at 120: the best raid, then the name
        assertEquals(2, records.ranked(1).size(), "nobody without gold got out");
        assertEquals(ANA, records.ranked(1).get(0).player, "level, the same best raid: by name");
        assertEquals(1, records.rank(1, ANA));
        assertEquals(2, records.rank(1, BOB));
        assertEquals(0, records.rank(1, CID), "no gold: no place");
        records.record(1, Collections.singletonList(new SkyHeistRecords.Raid(CID, "Cid", 120, true)));
        assertEquals(CID, records.ranked(1).get(0).player, "level at 120, the best raid of 120 first");
    }

    @Test
    void theHaulsComeBackFromTheirFile() throws Exception {
        SkyHeistRecords records = new SkyHeistRecords(file(), Runnable::run, quiet());
        records.record(2, Arrays.asList(new SkyHeistRecords.Raid(ANA, "Ana", 250, true),
                new SkyHeistRecords.Raid(BOB, "Bob", 0, false)));
        records.record(3, Collections.singletonList(new SkyHeistRecords.Raid(ANA, "Ana", 40, true)));
        assertTrue(file().isFile(), "written at once by this executor");
        SkyHeistRecords again = new SkyHeistRecords(file(), null, quiet());
        again.load();
        assertEquals(250, again.total(2, ANA));
        assertEquals(40, again.total(3, ANA), "a season never wipes another");
        assertEquals(1, again.of(2, BOB).raids);
        assertEquals("Ana", again.ranked(2).get(0).name);
        assertEquals(0, keptCopies(), "nothing to keep aside");
        assertEquals(0, again.read(records.toYaml()), "no line left out");
    }

    @Test
    void linesLeftOutAreKeptAsTheyWere() throws Exception {
        String good = "      butin: 30\n      meilleur: 30\n      extractions: 1\n      raids: 2\n";
        String text = "saisons:\n  '1':\n    " + ANA + ":\n" + good + "    not-a-player:\n" + good + "    " + BOB + ":\n"
                + "      butin: -4\n      meilleur: 0\n      extractions: 0\n      raids: 1\n  zero:\n    " + CID + ":\n" + good
                + "noms:\n  " + ANA + ": Ana\n  " + BOB + ": [1, 2]\n";
        Files.write(file().toPath(), text.getBytes(StandardCharsets.UTF_8));
        assertEquals(4, new SkyHeistRecords(file(), null, quiet()).read(text), "a bad id, a count below 0, a season that"
                + " is not one, a name that is not one");
        SkyHeistRecords records = new SkyHeistRecords(file(), Runnable::run, quiet());
        records.load();
        assertEquals(30, records.total(1, ANA), "the good lines stay");
        assertEquals("Ana", records.ranked(1).get(0).name);
        assertEquals(1, keptCopies(), "the file kept as it was before anything is written over it");
        assertFalse(records.frozen());
    }

    @Test
    void aFileThatCannotBeReadIsKeptAndTheHaulsStartAgain() throws Exception {
        Files.write(file().toPath(), "saisons: [\n  : :\n".getBytes(StandardCharsets.UTF_8));
        SkyHeistRecords records = new SkyHeistRecords(file(), Runnable::run, quiet());
        records.load();
        assertTrue(records.ranked(1).isEmpty());
        assertEquals(1, keptCopies());
        records.record(1, Collections.singletonList(new SkyHeistRecords.Raid(ANA, "Ana", 12, true)));
        SkyHeistRecords again = new SkyHeistRecords(file(), null, quiet());
        again.load();
        assertEquals(12, again.total(1, ANA), "written again once kept");
    }

    @Test
    void theLobbyShowsTheSeasonsFirstHauls() {
        SkyHeistRecords records = new SkyHeistRecords(file(), null, quiet());
        records.record(5, Arrays.asList(new SkyHeistRecords.Raid(ANA, "Ana", 1250, true),
                new SkyHeistRecords.Raid(BOB, "Bob", 300, true), new SkyHeistRecords.Raid(CID, "Cid", 75, true)));
        ModeRecord record = records.modeRecord(5, CID, 2);
        assertEquals("Season 5 haul", record.name);
        assertEquals(2, record.top.size(), "this many at most");
        assertEquals("Ana", record.top.get(0).getKey());
        assertEquals("1,250 gold", record.top.get(0).getValue());
        assertEquals("75 gold", record.best);
        assertEquals(3, record.place);
        ModeRecord none = records.modeRecord(5, null, 3);
        assertNull(none.best, "no viewer");
        assertEquals(0, none.place);
        assertEquals(3, none.top.size());
        ModeRecord empty = records.modeRecord(6, ANA, 3);
        assertTrue(empty.top.isEmpty(), "a new season starts from nothing");
        assertNull(empty.best);
    }
}
