package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class EloRefundsTest {

    private static final UUID ALICE = new UUID(0, 1);
    /** The player banned for cheating. */
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CAROL = new UUID(0, 3);
    private static final long NOW = 1_780_000_000_000L;
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final StatsBook.Names NAMES = id -> id.equals(ALICE) ? "Alice" : id.equals(BOB) ? "Bob" : "Carol";

    private static EloRefunds read(String text) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return EloRefunds.read(yaml.getConfigurationSection("classe.remboursement"));
    }

    private static PlayerStats.RankedGame game(long when, String mode, int season, int change, List<UUID> opponents,
            boolean refunded) {
        return new PlayerStats.RankedGame(when, mode, season, change, opponents, refunded);
    }

    @Test
    void theReasonsOfCheating() throws Exception {
        EloRefunds refunds = EloRefunds.read(null);
        assertEquals(EloRefunds.DEFAULT_DAYS, refunds.days(), "left out: the plugin's own");
        assertTrue(refunds.forCheating("Cheating"), "the reason of the staff menu");
        assertTrue(refunds.forCheating("killaura, HACKS"));
        assertTrue(refunds.forCheating("Triche (reach)"));
        assertFalse(refunds.forCheating("Breaking the rules"));
        assertFalse(refunds.forCheating(null));
        EloRefunds never = read("classe:\n  remboursement:\n    jours: 0\n");
        assertFalse(never.forCheating("Cheating"), "0 days: never");
        assertEquals(Long.MAX_VALUE, never.oldest(NOW), "and no game kept");
        EloRefunds own = read("classe:\n  remboursement:\n    raisons: [Reach, autoclick]\n");
        assertTrue(own.forCheating("reach 3.4"));
        assertFalse(own.forCheating("Cheating"), "its own words only");
        assertEquals(Arrays.asList("reach", "autoclick"), own.words());
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  remboursement:\n    jours: 31\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  remboursement:\n    jours: -1\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  remboursement:\n    raisons: cheat\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  remboursement:\n    raisons: ['  ']\n"));
    }

    @Test
    void theGamesLostAgainstTheBannedPlayer() {
        EloRefunds refunds = EloRefunds.defaults();
        PlayerStats alice = new PlayerStats(ALICE, "Alice");
        alice.addRankedGame(game(NOW - DAY, "ranked-2v2", 2, -15, Arrays.asList(BOB, CAROL), false), Long.MIN_VALUE);
        alice.addRankedGame(game(NOW - 2 * DAY, "ranked-1v1", 2, -10, Collections.singletonList(BOB), false), Long.MIN_VALUE);
        // a win, a game of more than 7 days, of the last season, already given back, against another
        alice.addRankedGame(game(NOW - DAY, "ranked-1v1", 2, 30, Collections.singletonList(BOB), false), Long.MIN_VALUE);
        alice.addRankedGame(game(NOW - 8 * DAY, "ranked-1v1", 2, -10, Collections.singletonList(BOB), false), Long.MIN_VALUE);
        alice.addRankedGame(game(NOW - DAY, "ranked-1v1", 1, -10, Collections.singletonList(BOB), false), Long.MIN_VALUE);
        alice.addRankedGame(game(NOW - DAY, "ranked-1v1", 2, -10, Collections.singletonList(BOB), true), Long.MIN_VALUE);
        alice.addRankedGame(game(NOW - DAY, "ranked-1v1", 2, -10, Collections.singletonList(CAROL), false), Long.MIN_VALUE);
        // Carol lost with Bob in her team: not against him
        PlayerStats carol = new PlayerStats(CAROL, "Carol");
        carol.addRankedGame(game(NOW - DAY, "ranked-2v2", 2, -15, Collections.singletonList(ALICE), false), Long.MIN_VALUE);
        PlayerStats bob = new PlayerStats(BOB, "Bob");
        bob.addRankedGame(game(NOW - DAY, "ranked-1v1", 2, -10, Collections.singletonList(ALICE), false), Long.MIN_VALUE);
        List<EloRefunds.Due> due = refunds.due(Arrays.asList(alice, bob, carol), BOB, NOW, 2);
        assertEquals(1, due.size());
        assertSame(alice, due.get(0).stats);
        assertEquals(25, due.get(0).elo);
        assertEquals(2, due.get(0).games.size());
        assertFalse(due.get(0).games.get(0).refunded, "due changes nothing");
        assertTrue(refunds.due(Collections.singletonList(alice), BOB, NOW, 3).isEmpty(), "another season: nothing");
        assertTrue(new EloRefunds(0, EloRefunds.DEFAULT_WORDS).due(Collections.singletonList(alice), BOB, NOW, 2).isEmpty());
        String told = ChatColor.stripColor(EloRefunds.told(25, 2));
        assertTrue(told.startsWith("+25 ELO given back: 2 ranked games"), told);
        assertEquals("ELO given back to 1 player (+25 in all) for the ranked games they lost against Bob.",
                EloRefunds.staffLine(1, 25, "Bob"));
    }

    @Test
    void theEloComesBackInEveryModeSharingIt() {
        EloLadder ladder = EloLadder.DEFAULT.withSharing(Collections.singletonList(Arrays.asList("ranked-1v1", "ranked-2v2")));
        StatsBook book = new StatsBook(100, NetworkLevel.DEFAULT, ladder);
        GameMode duo = new GameMode("ranked-2v2", "Ranked 2v2", 2, 2, true);
        book.record(duo, Collections.singletonList(BOB), Collections.singletonList(ALICE), NAMES, NOW);
        int lost = 100 - book.elo(ALICE, "ranked-2v2");
        assertTrue(lost > 0, "a loss takes ELO");
        PlayerStats alice = book.get(ALICE);
        assertTrue(book.giveBack(alice, "ranked-2v2", lost, NOW));
        assertEquals(100, book.elo(ALICE, "ranked-2v2"));
        assertEquals(100, book.elo(ALICE, "ranked-1v1"), "the ELO it shares");
        assertEquals(1, alice.mode("ranked-2v2").losses(StatsPeriod.ALL, StatsPeriod.dayKey(NOW), StatsPeriod.weekKey(NOW)),
                "the loss stays in the stats");
        assertFalse(book.giveBack(alice, "ranked-sumo", 10, NOW), "a mode never played");
        assertFalse(book.giveBack(alice, "ranked-2v2", 0, NOW));
    }

    @Test
    void theGamesAreKeptInTheFile() throws Exception {
        PlayerStats alice = new PlayerStats(ALICE, "Alice");
        alice.addRankedGame(game(NOW, "ranked-2v2", 2, -15, Arrays.asList(BOB, CAROL), false), Long.MIN_VALUE);
        alice.addRankedGame(game(NOW + 1, "ranked-1v1", 2, 30, Collections.singletonList(BOB), true), Long.MIN_VALUE);
        alice.addRefundToTell(25, 2);
        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(alice));
        assertEquals(2, read.rankedGames().size());
        PlayerStats.RankedGame first = read.rankedGames().get(0);
        assertEquals(NOW, first.when);
        assertEquals("ranked-2v2", first.mode);
        assertEquals(2, first.season);
        assertEquals(-15, first.change);
        assertEquals(Arrays.asList(BOB, CAROL), first.opponents);
        assertFalse(first.refunded);
        assertTrue(read.rankedGames().get(1).refunded);
        assertEquals(25, read.refundToTell());
        assertEquals(2, read.refundGamesToTell());
        read.clearRefundToTell();
        assertFalse(StatsFiles.toYaml(read).contains("elo-rendu"), "told: gone from the file");
        assertTrue(StatsFiles.fromYaml(ALICE, "nom: Alice\n").rankedGames().isEmpty(), "a file of before");
        assertTrue(StatsFiles.fromYaml(ALICE, "nom: Alice\nprofil:\n  classees:\n  - quand: x\n    mode: ranked-1v1\n")
                .rankedGames().isEmpty(), "an unreadable game is left out");
    }

    @Test
    void aProfileKeepsTheLastDaysAndAHundredGames() {
        PlayerStats alice = new PlayerStats(ALICE, "Alice");
        for (int i = 0; i < 120; i++) {
            alice.addRankedGame(game(NOW + i, "ranked-1v1", 2, -10, Collections.singletonList(BOB), false), Long.MIN_VALUE);
        }
        assertEquals(PlayerStats.MAX_RANKED_GAMES, alice.rankedGames().size());
        assertEquals(NOW + 20, alice.rankedGames().get(0).when, "the oldest go first");
        alice.forgetRankedGames(NOW + 110);
        assertEquals(10, alice.rankedGames().size());
        assertEquals(NOW - 7 * DAY, EloRefunds.defaults().oldest(NOW));
        alice.addRankedGame(game(NOW + 200, "ranked-1v1", 2, -10, Collections.singletonList(BOB), false), Long.MAX_VALUE);
        assertTrue(alice.rankedGames().isEmpty(), "0 days: none kept");
    }
}
