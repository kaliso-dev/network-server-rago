package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CupHistoryTest {

    private static UUID id(int n) {
        return new UUID(0, n);
    }

    /** Three players: the first two in the final, the third without a single round (registered only). */
    private static List<CupStandings.Entry> players() {
        CupStandings standings = new CupStandings();
        CupStandings.Entry a = standings.add(id(1), "Alpha");
        a.points = 70;
        a.roundWins = 2;
        a.played = 4;
        CupStandings.Entry b = standings.add(id(2), "Bravo");
        b.points = 55;
        b.played = 3;
        b.byes = 1;
        standings.add(id(3), "Charlie");
        return standings.all();
    }

    @Test
    void aCupMovesEachRecordOnAndIsWrittenThenReadBack() throws Exception {
        List<String> written = new ArrayList<>();
        CupHistory history = new CupHistory(new File("unused.yml"), (file, text) -> written.add(text));
        List<CupStandings.Entry> players = players();
        history.finished(new CupHistory.Cup("2026-12-21", "Host", 3, Arrays.asList("Bravo", "Alpha")), players,
                Arrays.asList(players.get(1), players.get(0)));
        assertEquals(1, written.size(), "written once");

        CupHistory.Record bravo = history.of(id(2));
        assertEquals(1, bravo.cups);
        assertEquals(1, bravo.wins, "won the final");
        assertEquals(1, bravo.podiums);
        assertEquals(55, bravo.bestTotal);
        CupHistory.Record alpha = history.of(id(1));
        assertEquals(0, alpha.wins);
        assertEquals(1, alpha.podiums);
        assertEquals(2, alpha.roundWins);
        assertNull(history.of(id(3)), "registered without playing a round: not a cup played");

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(written.get(0));
        CupHistory read = new CupHistory(new File("unused.yml"), (file, text) -> { });
        read.read(yaml);
        assertEquals(1, read.of(id(2)).wins);
        assertEquals("Alpha", read.of(id(1)).name);
        assertEquals(70, read.of(id(1)).bestTotal);
        assertEquals(id(1), read.named("alpha").getKey(), "by name, any case");
        assertNull(read.named("Charlie"));
        assertEquals(1, read.cups().size());
        CupHistory.Cup cup = read.cups().get(0);
        assertEquals("2026-12-21", cup.date);
        assertEquals("Host", cup.host);
        assertEquals(3, cup.players);
        assertEquals(Arrays.asList("Bravo", "Alpha"), cup.podium);
    }

    @Test
    void theRecordsAddUpAndOnlyTheLastCupsAreKept() {
        CupHistory history = new CupHistory(new File("unused.yml"), (file, text) -> { });
        for (int i = 0; i < CupHistory.KEPT + 5; i++) {
            List<CupStandings.Entry> players = players();
            players.get(0).points = i;
            history.finished(new CupHistory.Cup("day " + i, "Host", 3, Collections.singletonList("Alpha")), players,
                    Collections.singletonList(players.get(0)));
        }
        assertEquals(CupHistory.KEPT, history.cups().size());
        assertEquals("day " + (CupHistory.KEPT + 4), history.cups().get(0).date, "the last first");
        CupHistory.Record alpha = history.of(id(1));
        assertEquals(CupHistory.KEPT + 5, alpha.cups);
        assertEquals(CupHistory.KEPT + 5, alpha.wins);
        assertEquals(CupHistory.KEPT + 4, alpha.bestTotal, "the best total, not the last");
        assertEquals(0, history.of(id(2)).wins);
    }

    @Test
    void aFileThatDoesNotParseIsNeverWrittenOver(@TempDir File folder) throws Exception {
        File file = new File(folder, CupHistory.FILE_NAME);
        java.nio.file.Files.write(file.toPath(), "joueurs: [unclosed\n  : :".getBytes("UTF-8"));
        List<String> written = new ArrayList<>();
        CupHistory history = new CupHistory(file, (to, text) -> written.add(text));
        boolean thrown = false;
        try {
            history.load();
        } catch (InvalidConfigurationException e) {
            thrown = true;
        }
        assertTrue(thrown);
        assertTrue(history.broken());
        List<CupStandings.Entry> players = players();
        history.finished(new CupHistory.Cup("today", "Host", 3, Collections.singletonList("Alpha")), players,
                Collections.singletonList(players.get(0)));
        assertTrue(written.isEmpty(), "the records in the file would be lost");
        assertNotNull(history.of(id(1)), "kept for this run");
    }

    @Test
    void noFileYetIsAnEmptyHistory(@TempDir File folder) throws Exception {
        CupHistory history = new CupHistory(new File(folder, CupHistory.FILE_NAME), (file, text) -> { });
        history.load();
        assertFalse(history.broken());
        assertTrue(history.cups().isEmpty());
    }
}
