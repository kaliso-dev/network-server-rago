package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StatsBookTest {

    private static final GameMode SUMO = new GameMode("sumo", "Sumo", 2, 1, false);
    private static final GameMode RANKED = new GameMode("ranked-1v1", "Ranked 1v1", 2, 1, true);
    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CARL = new UUID(0, 3);
    private static final UUID DAVE = new UUID(0, 4);
    private static final GameMode DUO = new GameMode("block-fight-2v2", "Block fight 2v2", 2, 2, false);
    /** Saturday 7 November 2026, 22:00 in Paris. */
    private static final long SATURDAY = at(2026, 11, 7, 22, 0);
    private static final long SUNDAY = at(2026, 11, 8, 10, 0);
    private static final long MONDAY = at(2026, 11, 9, 10, 0);

    private static long at(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0, StatsPeriod.ZONE).toInstant().toEpochMilli();
    }

    private static final StatsBook.Names NAMES = id -> id.equals(ALICE) ? "Alice" : id.equals(BOB) ? "Bob"
            : id.equals(CARL) ? "Carl" : "Dave";

    private static void win(StatsBook book, GameMode mode, UUID winner, UUID loser, long millis) {
        book.record(mode, Collections.singletonList(winner), Collections.singletonList(loser), NAMES, millis);
    }

    @Test
    void countsWinsLossesAndStreaks() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, SATURDAY);
        win(book, SUMO, ALICE, BOB, SATURDAY);
        win(book, SUMO, BOB, ALICE, SATURDAY);
        win(book, SUMO, ALICE, BOB, SATURDAY);
        ModeStats alice = book.get(ALICE).mode("sumo");
        assertEquals(3, alice.wins);
        assertEquals(1, alice.losses);
        assertEquals(1, alice.streak);
        assertEquals(2, alice.bestStreak);
        assertEquals("Bob", book.get(BOB).name());
        assertEquals(1, book.get(BOB).wins(StatsPeriod.ALL, null, "", ""));
        assertEquals(3, book.get(BOB).losses());
        assertNull(book.get(CARL));
    }

    @Test
    void dayAndWeekCountersStartAgain() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, SATURDAY);
        win(book, SUMO, ALICE, BOB, SUNDAY);
        PlayerStats alice = book.get(ALICE);
        String sunday = StatsPeriod.dayKey(SUNDAY);
        String week45 = StatsPeriod.weekKey(SUNDAY);
        assertEquals(1, alice.wins(StatsPeriod.DAY, null, sunday, week45));
        assertEquals(2, alice.wins(StatsPeriod.WEEK, null, sunday, week45));
        // Monday is in a new week: nothing yet, until the next game.
        String monday = StatsPeriod.dayKey(MONDAY);
        String week46 = StatsPeriod.weekKey(MONDAY);
        assertEquals(0, alice.wins(StatsPeriod.DAY, null, monday, week46));
        assertEquals(0, alice.wins(StatsPeriod.WEEK, null, monday, week46));
        assertEquals(2, alice.wins(StatsPeriod.ALL, null, monday, week46));
        assertEquals(0, book.ranking(BoardStat.WINS, StatsPeriod.DAY, null, MONDAY).rows().size());
        win(book, SUMO, ALICE, BOB, MONDAY);
        assertEquals(1, alice.wins(StatsPeriod.WEEK, null, monday, week46));
        assertEquals(3, alice.mode("sumo").streak, "a streak goes on from one day to the next");
        assertEquals(3, alice.best(StatsPeriod.DAY, null, monday, week46));
    }

    @Test
    void theModesOutOfTheStatsCountInNoTotal() {
        // FUN PRACTICE out of the stats NPC and the leaderboards (Abel, 29/11); its games stay recorded
        GameMode fun = new GameMode("fireball-knockback", "Fireball Fight", 2, 1, false);
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, fun, ALICE, BOB, SUNDAY);
        win(book, fun, ALICE, BOB, SUNDAY);
        win(book, SUMO, BOB, ALICE, SUNDAY);
        assertEquals(Arrays.asList("Alice", "Bob"), names(book.ranking(BoardStat.WINS, StatsPeriod.ALL, null, SUNDAY).rows()));
        book.setInTotals(mode -> !mode.equals("fireball-knockback"));
        assertEquals(Collections.singletonList("Bob"), names(book.ranking(BoardStat.WINS, StatsPeriod.ALL, null, SUNDAY).rows()),
                "the rankings are made again without it");
        assertEquals(0, book.get(ALICE).wins(StatsPeriod.ALL, null, "", ""));
        assertEquals(1, book.get(ALICE).games(StatsPeriod.ALL, null, "", ""), "the sumo only");
        assertEquals(2, book.get(ALICE).wins(StatsPeriod.ALL, "fireball-knockback", "", ""), "recorded, mode by mode");
        assertEquals(2, book.get(ALICE).mode("fireball-knockback").wins);
        // a player who comes later has the same totals
        win(book, fun, CARL, DAVE, SUNDAY);
        assertEquals(0, book.get(CARL).wins(StatsPeriod.ALL, null, "", ""));
        assertEquals(0, book.get(CARL).games(StatsPeriod.ALL, null, "", ""));
    }

    @Test
    void ranksBestFirstAndLeavesZerosOut() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, BOB, CARL, SUNDAY);
        win(book, SUMO, ALICE, CARL, SUNDAY);
        win(book, SUMO, ALICE, CARL, SUNDAY);
        StatsBook.Ranking wins = book.ranking(BoardStat.WINS, StatsPeriod.DAY, null, SUNDAY);
        assertEquals(Arrays.asList("Alice", "Bob"), names(wins.rows()));
        assertEquals(2, wins.rows().get(0).value());
        assertEquals(1, wins.position(ALICE));
        assertEquals(0, wins.position(CARL), "no win, not on the board");
        StatsBook.Ranking games = book.ranking(BoardStat.GAMES, StatsPeriod.ALL, null, SUNDAY);
        assertEquals(Arrays.asList("Carl", "Alice", "Bob"), names(games.rows()));
        // A new game is counted at once.
        win(book, SUMO, BOB, ALICE, SUNDAY);
        win(book, SUMO, BOB, ALICE, SUNDAY);
        assertEquals(Arrays.asList("Bob", "Alice"), names(book.ranking(BoardStat.WINS, StatsPeriod.DAY, null, SUNDAY).rows()));
        assertEquals(Arrays.asList("Bob", "Alice"), names(book.ranking(BoardStat.STREAK, StatsPeriod.DAY, null, SUNDAY).rows()));
    }

    @Test
    void tiesKeepTheAlphabeticalOrder() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, CARL, BOB, SUNDAY);
        win(book, SUMO, ALICE, BOB, SUNDAY);
        assertEquals(Arrays.asList("Alice", "Carl"), names(book.ranking(BoardStat.WINS, StatsPeriod.ALL, null, SUNDAY).rows()));
    }

    @Test
    void rankedGamesMoveTheElo() {
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT);
        assertEquals(0, book.elo(ALICE, "ranked-1v1"));
        win(book, RANKED, ALICE, BOB, SUNDAY);
        assertEquals(35, book.elo(ALICE, "ranked-1v1"), "a win in Coal");
        assertEquals(0, book.elo(BOB, "ranked-1v1"), "never below 0");
        win(book, RANKED, ALICE, BOB, SUNDAY);
        assertEquals(70, book.elo(ALICE, "ranked-1v1"));
        book.record(RANKED, Collections.singletonList(BOB), Collections.singletonList(ALICE), NAMES, SUNDAY,
                Collections.singletonList(ALICE));
        assertEquals(70, book.elo(ALICE, "ranked-1v1"), "a loss in Coal (-5) for the MVP (+5)");
        assertEquals(35, book.elo(BOB, "ranked-1v1"));
        StatsBook.Ranking elo = book.ranking(BoardStat.ELO, StatsPeriod.DAY, "ranked-1v1", SUNDAY);
        assertEquals(Arrays.asList("Alice", "Bob"), names(elo.rows()));
        assertTrue(new StatsBook(0, NetworkLevel.DEFAULT).ranking(BoardStat.ELO, StatsPeriod.DAY, "ranked-1v1", SUNDAY)
                .rows().isEmpty(), "nobody before the first game");
        // An unranked mode does not touch the ELO.
        win(book, SUMO, BOB, ALICE, SUNDAY);
        assertEquals(0, book.get(BOB).mode("sumo").elo);
    }

    @Test
    void aRaceAgainstAGhostMovesOnlyTheRacersOwnElo() {
        // Ghost Ranked (Abel's list of new modes, item 5): alone against the recorded run of another player
        GameMode ghost = new GameMode("ghost-ranked", "Ghost Ranked", 1, 1, true, true);
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT);
        win(book, RANKED, ALICE, BOB, SUNDAY);
        assertEquals(1, book.raced(ghost, ALICE, true, NAMES, SUNDAY, true).size());
        assertEquals(35, book.elo(ALICE, "ghost-ranked"), "a win in Coal, in its own ELO");
        assertEquals(35, book.elo(ALICE, "ranked-1v1"), "no other ELO moves");
        assertNull(book.get(BOB).mode("ghost-ranked"), "the owner of the ghost did not play");
        book.raced(ghost, ALICE, true, NAMES, SUNDAY, true);
        book.raced(ghost, ALICE, false, NAMES, SUNDAY, true);
        ModeStats alice = book.get(ALICE).mode("ghost-ranked");
        assertEquals(65, alice.elo, "two wins in Coal, then a loss (-5)");
        assertEquals(2, alice.wins);
        assertEquals(1, alice.losses);
        assertEquals(0, alice.streak);
        assertEquals(2, alice.bestStreak);
        // not rated (a party's race): a game, a win, no ELO, no streak
        book.raced(ghost, ALICE, true, NAMES, SUNDAY, false);
        assertEquals(65, book.elo(ALICE, "ghost-ranked"));
        assertEquals(3, book.get(ALICE).mode("ghost-ranked").wins);
        assertEquals(0, book.get(ALICE).mode("ghost-ranked").streak);
        StatsBook.Ranking elo = book.ranking(BoardStat.ELO, StatsPeriod.DAY, "ghost-ranked", SUNDAY);
        assertEquals(Collections.singletonList("Alice"), names(elo.rows()), "its own leaderboard");
    }

    @Test
    void rankedBedwarsSharesOneElo() {
        // Abel, 3/12: one Ranked Bedwars ELO, RBW, for the 1v1, 2v2, 3v3 and 4v4 (the 1v1 RBW left)
        EloLadder ladder = EloLadder.DEFAULT.withSharing(Collections.singletonList(
                Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4")));
        GameMode duo = new GameMode("ranked-2v2", "Ranked 2v2", 2, 2, true);
        GameMode trio = new GameMode("ranked-3v3", "Ranked 3v3", 2, 3, true);
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT, ladder);
        win(book, duo, ALICE, BOB, SUNDAY);
        assertEquals(35, book.elo(ALICE, "ranked-2v2"));
        assertEquals(35, book.elo(ALICE, "ranked-4v4"), "the 4v4 has the ELO of the 2v2");
        assertEquals(35, book.elo(ALICE, "ranked-1v1"), "the 1v1 too");
        assertEquals(0, book.elo(ALICE, "ranked-sumo"), "a ranked duel has its own");
        win(book, trio, ALICE, BOB, SUNDAY);
        assertEquals(70, book.elo(ALICE, "ranked-3v3"), "a 3v3 game goes on from the 2v2 ELO");
        assertEquals(70, book.elo(ALICE, "ranked-2v2"));
        assertEquals(70, book.get(ALICE).mode("ranked-2v2").elo, "written in both");
        win(book, RANKED, ALICE, BOB, SUNDAY);
        assertEquals(105, book.elo(ALICE, "ranked-1v1"), "a 1v1 game goes on from the same ELO");
        assertEquals(105, book.elo(ALICE, "ranked-4v4"));
        // the boards of the 1v1, 2v2, 3v3 and 4v4 are one: the same players, the change of their games
        assertEquals(Arrays.asList("Alice", "Bob"), names(book.ranking(BoardStat.ELO, StatsPeriod.ALL, "ranked-4v4", SUNDAY).rows()));
        assertEquals(105, book.ranking(BoardStat.ELO, StatsPeriod.ALL, "ranked-2v2", SUNDAY).rows().get(0).value());
        assertEquals(105, book.ranking(BoardStat.ELO, StatsPeriod.DAY, "ranked-3v3", SUNDAY).rows().get(0).value());
        assertEquals(Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4"), ladder.sharing("ranked-1v1"));
        assertEquals(Collections.singletonList("ranked-sumo"), ladder.sharing("ranked-sumo"));
    }

    @Test
    void eloFromBeforeTheSharingTakesTheHighest() {
        EloLadder ladder = EloLadder.DEFAULT.withSharing(Collections.singletonList(Arrays.asList("ranked-1v1", "ranked-2v2")));
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT, ladder);
        win(book, RANKED, ALICE, BOB, SUNDAY);
        PlayerStats alice = book.get(ALICE);
        ModeStats duo = alice.modeOrNew("ranked-2v2");
        duo.record(true, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY), true);
        duo.elo = 120;
        assertEquals(120, book.elo(ALICE, "ranked-1v1"));
        assertThrows(IllegalArgumentException.class, () -> EloLadder.DEFAULT.withSharing(
                Arrays.asList(Arrays.asList("ranked-1v1", "ranked-2v2"), Arrays.asList("ranked-2v2", "ranked-3v3"))));
        assertThrows(IllegalArgumentException.class, () -> EloLadder.DEFAULT.withSharing(
                Collections.singletonList(Collections.singletonList("ranked-1v1"))));
        // elo.noms-partage: a name for a shared ELO only, one per ELO, not blank
        java.util.List<java.util.List<String>> pool = Collections.singletonList(Arrays.asList("ranked-1v1", "ranked-2v2"));
        assertEquals("RBW", EloLadder.DEFAULT.withSharing(pool, Collections.singletonMap("ranked-2v2", "RBW")).sharedName("ranked-1v1"));
        assertEquals(null, EloLadder.DEFAULT.withSharing(pool).sharedName("ranked-1v1"));
        assertThrows(IllegalArgumentException.class, () -> EloLadder.DEFAULT.withSharing(
                pool, Collections.singletonMap("ranked-3v3", "RBW")));
        assertThrows(IllegalArgumentException.class, () -> EloLadder.DEFAULT.withSharing(
                pool, Collections.singletonMap("ranked-1v1", " ")));
        java.util.Map<String, String> twice = new java.util.HashMap<>();
        twice.put("ranked-1v1", "RBW");
        twice.put("ranked-2v2", "Classique");
        assertThrows(IllegalArgumentException.class, () -> EloLadder.DEFAULT.withSharing(pool, twice));
    }

    @Test
    void aDuelCountsButMovesNeitherTheEloNorTheStreaks() {
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT);
        win(book, RANKED, ALICE, BOB, SUNDAY);
        assertEquals(35, book.elo(ALICE, "ranked-1v1"));
        assertEquals(1, book.get(ALICE).mode("ranked-1v1").streak);
        // two friends farming a ranked 1v1 with /duel: the games count, nothing else moves
        for (int i = 0; i < 5; i++) {
            book.record(RANKED, Collections.singletonList(ALICE), Collections.singletonList(BOB), NAMES, SUNDAY,
                    Collections.<UUID>emptyList(), false);
        }
        ModeStats alice = book.get(ALICE).mode("ranked-1v1");
        assertEquals(35, book.elo(ALICE, "ranked-1v1"), "no ELO from a duel");
        assertEquals(0, book.elo(BOB, "ranked-1v1"));
        assertEquals(6, alice.wins, "the wins count");
        assertEquals(1, alice.streak, "the streak stays where the queue left it");
        assertEquals(1, alice.bestStreak);
        assertEquals(6, book.get(BOB).mode("ranked-1v1").losses, "one in the queue, five in duels");
        for (TeamStreak team : book.teams("ranked-1v1")) {
            assertTrue(team.streak <= 1, "no team streak either");
        }
        // a duel loss does not end a streak won in the queue
        book.record(RANKED, Collections.singletonList(BOB), Collections.singletonList(ALICE), NAMES, SUNDAY,
                Collections.<UUID>emptyList(), false);
        assertEquals(1, book.get(ALICE).mode("ranked-1v1").streak);
        assertTrue(book.get(ALICE).xp() > 0, "the XP of the games is still given");
    }

    @Test
    void gamesAndKillsGiveNetworkXp() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        assertEquals(1, book.level(ALICE), "everyone starts at level 1");
        win(book, SUMO, ALICE, BOB, SUNDAY);
        assertEquals(50, book.get(ALICE).xp(), "a win");
        assertEquals(15, book.get(BOB).xp(), "a game played");
        assertEquals(2, book.kill("sumo", ALICE, BOB, NAMES, SUNDAY).size());
        assertEquals(55, book.get(ALICE).xp(), "a kill");
        assertEquals(15, book.get(BOB).xp(), "dying gives nothing");
        win(book, SUMO, ALICE, BOB, SUNDAY);
        assertEquals(2, book.level(ALICE), "105 XP: level 2 from 100");
        StatsBook.Ranking level = book.ranking(BoardStat.LEVEL, StatsPeriod.DAY, "sumo", SUNDAY);
        assertEquals(Arrays.asList("Alice", "Bob"), names(level.rows()));
        assertEquals(105, level.rows().get(0).value(), "ranked by XP");
        assertEquals(1, book.kill("sumo", ALICE, ALICE, NAMES, SUNDAY).size(), "no kill of oneself: a death");
        assertEquals(105, book.get(ALICE).xp(), "no XP for it");
        assertEquals(1, book.get(ALICE).mode("sumo").kills);
        assertEquals(1, book.get(ALICE).mode("sumo").deaths);
        assertEquals(1, book.kill("sumo", CARL, null, NAMES, SUNDAY).size(), "a kill without a known victim");
        assertEquals(5, book.get(CARL).xp());
    }

    @Test
    void aTrainingGivesTheXpItEarned() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        assertEquals(37, book.giveXp(ALICE, 37, NAMES).xp());
        assertEquals("Alice", book.get(ALICE).name());
        assertNull(book.giveXp(ALICE, 0, NAMES), "nothing for nothing");
        assertNull(book.giveXp(BOB, -5, NAMES));
        assertNull(book.get(BOB));
        book.giveXp(ALICE, 63, NAMES);
        assertEquals(2, book.level(ALICE), "100 XP: level 2");
    }

    @Test
    void killsHaveTheirDayWeekAndLifetime() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        book.kill("sumo", ALICE, BOB, NAMES, SATURDAY);
        book.kill("sumo", ALICE, BOB, NAMES, SUNDAY);
        book.kill("ranked-1v1", BOB, ALICE, NAMES, SUNDAY);
        book.kill("sumo", BOB, ALICE, NAMES, MONDAY);
        PlayerStats alice = book.get(ALICE);
        assertEquals(1, alice.kills(StatsPeriod.DAY, null, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertEquals(2, alice.kills(StatsPeriod.WEEK, null, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertEquals(0, alice.kills(StatsPeriod.WEEK, null, StatsPeriod.dayKey(MONDAY), StatsPeriod.weekKey(MONDAY)),
                "a new week");
        assertEquals(2, alice.kills(StatsPeriod.ALL, "sumo", "", ""));
        assertEquals(2, alice.deaths());
        assertEquals(1, alice.mode("ranked-1v1").deaths);
        assertEquals(Arrays.asList("Bob"), names(book.ranking(BoardStat.KILLS, StatsPeriod.DAY, null, MONDAY).rows()));
        assertEquals(Arrays.asList("Bob"), names(book.ranking(BoardStat.KILLS, StatsPeriod.WEEK, null, MONDAY).rows()));
        StatsBook.Ranking ever = book.ranking(BoardStat.KILLS, StatsPeriod.ALL, null, MONDAY);
        assertEquals(Arrays.asList("Alice", "Bob"), names(ever.rows()), "a tie: alphabetical");
        assertEquals(2, ever.rows().get(1).value());
        assertEquals(Arrays.asList("Alice", "Bob"),
                names(book.ranking(BoardStat.KILLS, StatsPeriod.ALL, "sumo", MONDAY).rows()), "one mode");
        assertEquals(1, book.ranking(BoardStat.KILLS, StatsPeriod.ALL, "sumo", MONDAY).rows().get(1).value());
    }

    @Test
    void filesKeepTheKillsAndTheXp() throws Exception {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, SUNDAY);
        book.kill("sumo", ALICE, BOB, NAMES, SUNDAY);
        book.kill("sumo", BOB, ALICE, NAMES, SUNDAY);
        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(book.get(ALICE)));
        assertEquals(55, read.xp());
        assertEquals(1, read.mode("sumo").kills);
        assertEquals(1, read.mode("sumo").deaths);
        assertEquals(1, read.kills(StatsPeriod.DAY, null, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertEquals(1, read.kills(StatsPeriod.WEEK, null, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
    }

    private static void duo(StatsBook book, UUID winner1, UUID winner2, UUID loser1, UUID loser2, long millis) {
        book.record(DUO, Arrays.asList(winner1, winner2), Arrays.asList(loser1, loser2), NAMES, millis);
    }

    private static List<String> teamNames(List<StatsBook.TeamRow> rows) {
        List<String> names = new java.util.ArrayList<>();
        for (StatsBook.TeamRow row : rows) {
            names.add(row.names() + " - " + row.value());
        }
        return names;
    }

    @Test
    void teamsHaveTheirOwnWinStreaks() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        duo(book, BOB, ALICE, CARL, DAVE, SUNDAY);
        duo(book, ALICE, BOB, CARL, DAVE, SUNDAY);
        duo(book, ALICE, CARL, BOB, DAVE, SUNDAY);
        assertEquals(Arrays.asList("Alice, Bob - 2", "Alice, Carl - 1"),
                teamNames(book.topStreaks("block-fight-2v2", StatsPeriod.DAY, SUNDAY)),
                "the names of the whole team; Alice and Bob keep their streak when they play apart");
        duo(book, CARL, DAVE, ALICE, BOB, SUNDAY);
        assertEquals(Arrays.asList("Alice, Bob - 2", "Alice, Carl - 1", "Carl, Dave - 1"),
                teamNames(book.topStreaks("block-fight-2v2", StatsPeriod.DAY, SUNDAY)), "a lost game ends the streak, not the best");
        duo(book, ALICE, BOB, CARL, DAVE, SUNDAY);
        assertEquals("Alice, Bob - 2", teamNames(book.topStreaks("block-fight-2v2", StatsPeriod.DAY, SUNDAY)).get(0));
        assertEquals(1, book.teams("block-fight-2v2").stream().filter(t -> t.players().contains(BOB)
                && t.players().contains(ALICE)).findFirst().get().streak, "starting again from one");
        assertTrue(book.topStreaks("block-fight-2v2", StatsPeriod.DAY, MONDAY).isEmpty(), "a new day");
        assertEquals("Alice, Bob - 2", teamNames(book.topStreaks("block-fight-2v2", StatsPeriod.ALL, MONDAY)).get(0));
        assertTrue(book.topStreaks("sumo", StatsPeriod.DAY, SUNDAY).isEmpty());
        win(book, SUMO, CARL, ALICE, SUNDAY);
        assertEquals(Arrays.asList("Carl - 1"), teamNames(book.topStreaks("sumo", StatsPeriod.DAY, SUNDAY)), "a 1v1: one name");
    }

    @Test
    void theLosersOfAGameOfSeveralTeamsAllLoseTheirStreak() {
        GameMode ffa = new GameMode("ffa", "FFA", 4, 1, false);
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        book.record(ffa, Collections.singletonList(ALICE), Arrays.asList(BOB, CARL, DAVE), NAMES, SUNDAY);
        book.record(ffa, Collections.singletonList(BOB), Arrays.asList(ALICE, CARL, DAVE), NAMES, SUNDAY);
        book.record(ffa, Collections.singletonList(BOB), Arrays.asList(ALICE, CARL, DAVE), NAMES, SUNDAY);
        for (TeamStreak team : book.teams("ffa")) {
            assertEquals(team.players().contains(BOB) ? 2 : 0, team.streak);
        }
    }

    @Test
    void filesKeepTheTeamStreaks() throws Exception {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        duo(book, ALICE, BOB, CARL, DAVE, SATURDAY);
        duo(book, ALICE, BOB, CARL, DAVE, SUNDAY);
        String yaml = StatsFiles.teamsToYaml("block-fight-2v2", book.teams("block-fight-2v2"));
        List<TeamStreak> read = StatsFiles.teamsFromYaml(yaml);
        assertEquals(1, read.size());
        TeamStreak team = read.get(0);
        assertEquals(TeamStreak.key(Arrays.asList(BOB, ALICE)), team.key());
        assertEquals(2, team.streak);
        assertEquals(2, team.best);
        assertEquals(2, team.best(StatsPeriod.DAY, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)),
                "a streak that goes on past midnight counts whole on the new day");
        assertEquals(0, team.best(StatsPeriod.DAY, StatsPeriod.dayKey(MONDAY), StatsPeriod.weekKey(MONDAY)));
        assertEquals(2, team.best(StatsPeriod.WEEK, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertEquals(yaml, StatsFiles.teamsToYaml("block-fight-2v2", read));
        StatsBook loaded = new StatsBook(1000, NetworkLevel.DEFAULT);
        assertTrue(loaded.loadTeam("block-fight-2v2", team));
        assertEquals(1, loaded.topStreaks("block-fight-2v2", StatsPeriod.ALL, SUNDAY).size());
        assertEquals("?, ?", loaded.topStreaks("block-fight-2v2", StatsPeriod.ALL, SUNDAY).get(0).names(),
                "no player stats loaded: no names");
    }

    @Test
    void keepsTheNameUpToDate() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, SUNDAY);
        assertNull(book.seen(ALICE, "Alice"));
        assertEquals("Alicia", book.seen(ALICE, "Alicia").name());
        assertEquals("Alicia", book.ranking(BoardStat.WINS, StatsPeriod.ALL, null, SUNDAY).rows().get(0).name());
        assertNull(book.seen(CARL, "Carl"), "no stats, nothing to rename");
    }

    @Test
    void filesKeepEverything() throws Exception {
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, SATURDAY);
        win(book, RANKED, ALICE, BOB, SUNDAY);
        PlayerStats alice = book.get(ALICE);
        alice.addPoints(1234);
        alice.setRank("admin");
        alice.boughtRanks().add("premium");
        alice.cosmetics().add("trail-flames");
        alice.cosmetics().add("couleur-feu");
        alice.choose(NameStyle.Kind.COLOUR, "feu");
        alice.choose(NameStyle.Kind.BADGE, "");
        alice.choose(NameStyle.Kind.PLUS, "noir");
        alice.setBoosters(2);
        alice.setBoosterLeftMs(754_000L);
        alice.setBoosterDay("2026-11-10");
        alice.equip(Cosmetic.Type.TRAIL, "trail-flames");
        alice.friends().add(BOB);
        alice.setMessages(PlayerStats.MessageSetting.FRIENDS);
        alice.setPartyInvites(false);
        alice.setDaily("2026-11-08", 3);
        alice.setAutoRequeue(true);
        alice.setLobbyFly(true);
        alice.setTimeOfDay(PlayerStats.TimeOfDay.NIGHT);
        alice.setMaxPing(125);
        alice.setAutoRematch(true);
        alice.played("sumo");
        alice.played("boxing");
        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(alice));
        assertEquals("Alice", read.name());
        assertEquals(StatsFiles.toYaml(alice), StatsFiles.toYaml(read));
        assertEquals(35, read.mode("ranked-1v1").elo);
        assertEquals(0, read.mode("sumo").elo);
        assertEquals(1234, read.points());
        assertEquals("admin", read.rank());
        assertTrue(read.boughtRanks().contains("premium"));
        assertEquals("feu", read.colourChoice());
        assertEquals("", read.badgeChoice(), "no badge, by choice");
        assertEquals("noir", read.plusChoice());
        assertEquals(2, read.boosters());
        assertEquals(754_000L, read.boosterLeftMs());
        assertEquals("2026-11-10", read.boosterDay());
        assertEquals("12:34", XpBoosters.clock(754_000L));
        assertEquals("30:00", XpBoosters.clock(XpBoosters.DURATION_MS));
        assertEquals("trail-flames", read.equipped(Cosmetic.Type.TRAIL));
        assertTrue(read.friends().contains(BOB));
        assertEquals(PlayerStats.MessageSetting.FRIENDS, read.messages());
        assertTrue(!read.partyInvites());
        assertEquals(3, read.dailyStreak());
        assertTrue(read.autoRequeue());
        assertTrue(read.lobbyFly(), "/fly is kept for the next time");
        assertEquals(PlayerStats.TimeOfDay.NIGHT, read.timeOfDay());
        assertEquals(PlayerStats.TimeOfDay.DAY, StatsFiles.fromYaml(BOB, StatsFiles.toYaml(book.get(BOB))).timeOfDay(),
                "the server's own sky by default");
        assertEquals(125, read.maxPing());
        assertTrue(read.autoRematch());
        assertEquals(java.util.Arrays.asList("boxing", "sumo"), read.recentModes(), "the last first");
        PlayerStats bob = StatsFiles.fromYaml(BOB, StatsFiles.toYaml(book.get(BOB)));
        assertEquals(OpponentPing.ANY, bob.maxPing(), "any ping by default");
        assertFalse(bob.autoRematch());
        assertTrue(bob.recentModes().isEmpty());
        assertFalse(StatsFiles.toYaml(book.get(BOB)).contains("recents"), "no list for a player who played nothing");
        assertEquals(OpponentPing.ANY, StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(alice).replace("ping-max: 125", "ping-max: 90"))
                .maxPing(), "a value edited by hand, not on the steps: any");
        StatsBook loaded = new StatsBook(0, NetworkLevel.DEFAULT);
        assertFalse(loaded.load(read), "an empty book: no profile made before the files to replace");
        assertEquals(35, loaded.elo(ALICE, "ranked-1v1"));
        // a file of the first season (ELO from 1000) starts the divisions again from 0
        String old = StatsFiles.toYaml(alice).replace("elo-saison: " + StatsFiles.ELO_SEASON, "elo-saison: 1");
        assertEquals(0, StatsFiles.fromYaml(ALICE, old).mode("ranked-1v1").elo);
        assertEquals(1234, StatsFiles.fromYaml(ALICE, old).points(), "the rest of the file stays");
    }

    private static List<String> names(List<StatsBook.Row> rows) {
        List<String> names = new java.util.ArrayList<>();
        for (StatsBook.Row row : rows) {
            names.add(row.name());
        }
        return names;
    }

    @Test
    void theFinalKillsAndTheBedsAreCountedEveryModeTogetherAndKeptInTheFile() throws Exception {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        book.finalKill("ranked-1v1", ALICE, NAMES);
        book.finalKill("ranked-1v1", ALICE, NAMES);
        PlayerStats alice = book.finalKill("ranked-2v2", ALICE, NAMES);
        assertEquals(3, alice.finalKills());
        assertEquals(1, book.bedBroken("ranked-2v2", ALICE, NAMES).beds());
        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(book.get(ALICE)));
        assertEquals(3, read.finalKills());
        assertEquals(1, read.beds());
        assertEquals(2, read.modes().get("ranked-1v1").finalKills);
    }

    @Test
    void theLeaderboardsOfTheSelectorHaveADayAWeekAndAnEver() throws Exception {
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT);
        // Saturday: Alice beats Bob twice in ranked (+35, +35); Sunday, the same week: Bob beats her (+35, -5)
        win(book, RANKED, ALICE, BOB, SATURDAY);
        win(book, RANKED, ALICE, BOB, SATURDAY);
        win(book, RANKED, BOB, ALICE, SUNDAY);
        book.finalKill("ranked-1v1", ALICE, NAMES, SUNDAY);
        book.finalKill("ranked-1v1", ALICE, NAMES, SUNDAY);
        book.finalDeath("ranked-1v1", ALICE, NAMES, SUNDAY);
        book.finalKill("ranked-1v1", BOB, NAMES, SUNDAY);

        // the ELO won over the period, under 0 when lost; ever: the ELO itself
        StatsBook.Ranking eloToday = book.ranking(BoardStat.ELO, StatsPeriod.DAY, "ranked-1v1", SUNDAY, 0);
        assertEquals(Arrays.asList("Bob", "Alice"), names(eloToday.rows()));
        assertEquals(35, eloToday.rows().get(0).value());
        assertEquals(-5, eloToday.rows().get(1).value(), "a player who lost Elo today is on it too");
        StatsBook.Ranking eloWeek = book.ranking(BoardStat.ELO, StatsPeriod.WEEK, "ranked-1v1", SUNDAY, 0);
        assertEquals(Arrays.asList("Alice", "Bob"), names(eloWeek.rows()));
        assertEquals(65, eloWeek.rows().get(0).value());
        assertEquals(65, book.ranking(BoardStat.ELO, StatsPeriod.ALL, "ranked-1v1", SUNDAY, 0).rows().get(0).value());
        assertTrue(book.ranking(BoardStat.ELO, StatsPeriod.DAY, "ranked-1v1", MONDAY, 0).rows().isEmpty(), "nobody played Monday");

        // the Network level: the XP earned over the period (50 a win, 15 a loss)
        StatsBook.Ranking xpToday = book.ranking(BoardStat.LEVEL, StatsPeriod.DAY, null, SUNDAY, 0);
        assertEquals(Arrays.asList("Bob", "Alice"), names(xpToday.rows()));
        assertEquals(Arrays.asList(50, 15), values(xpToday.rows()));
        assertEquals(Arrays.asList(115, 80), values(book.ranking(BoardStat.LEVEL, StatsPeriod.WEEK, null, SUNDAY, 0).rows()));

        // the FKDR of the day: Alice 2 / 1, Bob 1 / 0; each played one game today
        StatsBook.Ranking fkdr = book.ranking(BoardStat.FKDR, StatsPeriod.DAY, null, SUNDAY, 1);
        assertEquals(Arrays.asList("Alice", "Bob"), names(fkdr.rows()));
        assertEquals(Arrays.asList(200, 100), values(fkdr.rows()));
        assertTrue(book.ranking(BoardStat.FKDR, StatsPeriod.DAY, null, SUNDAY, 2).rows().isEmpty(), "two games needed: nobody");
        assertEquals(2, book.ranking(BoardStat.FKDR, StatsPeriod.WEEK, null, SUNDAY, 3).rows().size(), "three games each this week");
        win(book, SUMO, ALICE, BOB, SUNDAY);
        assertTrue(book.ranking(BoardStat.FKDR, StatsPeriod.DAY, null, SUNDAY, 2).rows().isEmpty(),
                "a sumo is not a game of the FKDR");

        // the WLR: wins / losses of the period; ever, the wins alone without a loss
        StatsBook.Ranking wlrWeek = book.ranking(BoardStat.WLR, StatsPeriod.WEEK, null, SUNDAY, 4);
        assertEquals(Arrays.asList("Alice", "Bob"), names(wlrWeek.rows()));
        assertEquals(Arrays.asList(300, 33), values(wlrWeek.rows()), "Alice 3 wins / 1 loss, Bob 1 / 3");
        assertTrue(book.ranking(BoardStat.WLR, StatsPeriod.WEEK, null, SUNDAY, 5).rows().isEmpty(), "four games each");
        assertEquals(Arrays.asList(300, 33), values(book.ranking(BoardStat.WLR, StatsPeriod.ALL, null, SUNDAY).rows()));
        assertEquals(Arrays.asList(300, 33), values(book.ranking(BoardStat.WLR, StatsPeriod.ALL, null, SUNDAY, 99).rows()),
                "Lifetime has no minimum");

        // the counters that have periods already: the same leaderboards as before
        assertEquals(names(book.ranking(BoardStat.WINS, StatsPeriod.DAY, null, SUNDAY).rows()),
                names(book.ranking(BoardStat.WINS, StatsPeriod.DAY, null, SUNDAY, 5).rows()));

        // all of it in the file
        String sunday = StatsPeriod.dayKey(SUNDAY);
        String week = StatsPeriod.weekKey(SUNDAY);
        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(book.get(ALICE)));
        assertEquals(StatsFiles.toYaml(book.get(ALICE)), StatsFiles.toYaml(read));
        assertEquals(-5, read.mode("ranked-1v1").elo(StatsPeriod.DAY, sunday, week));
        assertEquals(65, read.mode("ranked-1v1").elo(StatsPeriod.WEEK, sunday, week));
        assertEquals(65, read.xp(StatsPeriod.DAY, sunday, week), "a loss and a win today");
        assertEquals(165, read.xp(StatsPeriod.WEEK, sunday, week));
        assertEquals(2, read.finalKills(StatsPeriod.DAY, sunday, week));
        assertEquals(1, read.finalDeaths(StatsPeriod.WEEK, sunday, week));
        assertEquals(1, read.losses(StatsPeriod.DAY, sunday, week));
        assertEquals(0, read.xp(StatsPeriod.DAY, StatsPeriod.dayKey(MONDAY), StatsPeriod.weekKey(MONDAY)), "a new day");
    }

    @Test
    void theMonthStartsOnItsFirstDayAndIsInTheFile() throws Exception {
        // Saturday 31 October and Sunday 1 November 2026: the same ISO week (44), two months
        long october = at(2026, 10, 31, 22, 0);
        long november = at(2026, 11, 1, 10, 0);
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, october);
        duo(book, ALICE, BOB, CARL, DAVE, october);
        win(book, SUMO, ALICE, BOB, november);
        duo(book, ALICE, BOB, CARL, DAVE, november);
        String day = StatsPeriod.dayKey(november);
        String week = StatsPeriod.weekKey(november);
        assertEquals(StatsPeriod.weekKey(october), week);
        PlayerStats alice = book.get(ALICE);
        ModeStats sumo = alice.mode("sumo");
        assertEquals(2, sumo.wins(StatsPeriod.WEEK, day, week));
        assertEquals(1, sumo.wins(StatsPeriod.MONTH, day, week), "October is over");
        assertEquals(1, sumo.games(StatsPeriod.MONTH, day, week));
        assertEquals(2, sumo.best(StatsPeriod.MONTH, day, week), "a streak that goes on into the month counts whole");
        assertEquals(1, book.get(BOB).losses(StatsPeriod.MONTH, day, week));
        long december = at(2026, 12, 1, 10, 0);
        assertEquals(0, sumo.wins(StatsPeriod.MONTH, StatsPeriod.dayKey(december), StatsPeriod.weekKey(december)), "December");
        assertEquals(alice.xp(StatsPeriod.DAY, day, week), alice.xp(StatsPeriod.MONTH, day, week), "all of November on the 1st");
        assertTrue(alice.xp(StatsPeriod.WEEK, day, week) > alice.xp(StatsPeriod.MONTH, day, week));

        StatsBook.Ranking wins = book.ranking(BoardStat.WINS, StatsPeriod.MONTH, "sumo", november);
        assertEquals(Collections.singletonList("Alice"), names(wins.rows()));
        assertEquals(1, wins.rows().get(0).value());
        assertEquals("Alice, Bob - 2", teamNames(book.topStreaks("block-fight-2v2", StatsPeriod.MONTH, november)).get(0));
        assertTrue(book.topStreaks("block-fight-2v2", StatsPeriod.MONTH, december).isEmpty(), "a new month");

        // all of it in the files
        String yaml = StatsFiles.toYaml(alice);
        assertTrue(yaml.contains("mois:"), yaml);
        PlayerStats read = StatsFiles.fromYaml(ALICE, yaml);
        assertEquals(yaml, StatsFiles.toYaml(read));
        assertEquals(1, read.mode("sumo").wins(StatsPeriod.MONTH, day, week));
        assertEquals(2, read.mode("sumo").best(StatsPeriod.MONTH, day, week));
        assertEquals(alice.xp(StatsPeriod.MONTH, day, week), read.xp(StatsPeriod.MONTH, day, week));
        List<TeamStreak> teams = StatsFiles.teamsFromYaml(StatsFiles.teamsToYaml("block-fight-2v2", book.teams("block-fight-2v2")));
        assertEquals(2, teams.get(0).best(StatsPeriod.MONTH, day, week));

        // a file of before the month: nothing this month, the rest as it was
        PlayerStats older = StatsFiles.fromYaml(ALICE, "nom: Alice\nxp: 10\nmodes:\n  sumo:\n    victoires: 3\n");
        assertEquals(0, older.wins(StatsPeriod.MONTH, null, day, week));
        assertEquals(3, older.wins(StatsPeriod.ALL, null, day, week));
        assertEquals(0, older.xp(StatsPeriod.MONTH, day, week));
    }

    private static List<Integer> values(List<StatsBook.Row> rows) {
        List<Integer> values = new java.util.ArrayList<>();
        for (StatsBook.Row row : rows) {
            values.add(row.value());
        }
        return values;
    }

    @Test
    void aDeathNobodyGetsTheKillOfIsADeathAllTheSame() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        List<PlayerStats> changed = book.kill("sumo", null, BOB, NAMES, SUNDAY);
        assertEquals(1, changed.size(), "the victim only");
        assertEquals(1, book.get(BOB).mode("sumo").deaths, "fell into the void");
        assertEquals(0, book.get(BOB).mode("sumo").kills);
        assertEquals(0, book.get(BOB).xp());
        assertTrue(book.kill("sumo", null, null, NAMES, SUNDAY).isEmpty(), "nobody");
    }

    @Test
    void aFinalKillIsCountedInTheFinalKillsOnlyNotAgainInTheKills() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        // a kill, then a final kill, as BedwarsGame tells them
        book.kill("bedwars-solo", ALICE, BOB, false, NAMES, SUNDAY);
        book.kill("bedwars-solo", ALICE, BOB, true, NAMES, SUNDAY);
        // at the same moment (the final kills have their day and week now: another day would roll them)
        book.finalKill("bedwars-solo", ALICE, NAMES, SUNDAY);
        book.finalDeath("bedwars-solo", BOB, NAMES, SUNDAY);
        ModeStats alice = book.get(ALICE).mode("bedwars-solo");
        ModeStats bob = book.get(BOB).mode("bedwars-solo");
        assertEquals(1, alice.kills, "the final kill is not a kill too");
        assertEquals(1, alice.finalKills);
        assertEquals(1, bob.deaths, "the final death is not a death too");
        assertEquals(1, bob.finalDeaths);
        assertEquals(1, book.get(ALICE).kills(StatsPeriod.DAY, null, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertEquals(10, book.get(ALICE).xp(), "the XP of a kill for each");
        // a final death nobody gets the kill of: the final death only (BedwarsGame tells nothing else)
        assertTrue(book.kill("bedwars-solo", null, BOB, true, NAMES, SUNDAY).isEmpty());
    }

    @Test
    void theFileOfAPlayerTakesThePlaceOfAProfileMadeBeforeItWasRead() throws Exception {
        StatsBook before = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(before, SUMO, ALICE, BOB, SUNDAY);
        win(before, SUMO, ALICE, BOB, SUNDAY);
        String file = StatsFiles.toYaml(before.get(ALICE));
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        // a /reload: Alice is online, her profile is made before the files are read
        PlayerStats early = book.profile(ALICE, "Alice");
        assertEquals(0, early.games());
        assertTrue(book.load(StatsFiles.fromYaml(ALICE, file)), "it took the place of the empty profile");
        assertEquals(2, book.get(ALICE).games(), "her stats, not the empty profile");
        assertEquals(2, book.get(ALICE).mode("sumo").wins);
        assertFalse(book.load(StatsFiles.fromYaml(BOB, StatsFiles.toYaml(before.get(BOB)))), "Bob was not there yet");
        assertEquals(2, book.get(BOB).losses());
    }

    @Test
    void aDrawIsAGamePlayedNeitherWonNorLost() throws Exception {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, SUNDAY);
        assertEquals(2, book.draw(SUMO, Arrays.asList(ALICE, BOB, ALICE), NAMES, SUNDAY).size(), "each player once");
        ModeStats alice = book.get(ALICE).mode("sumo");
        assertEquals(1, alice.wins);
        assertEquals(0, alice.losses);
        assertEquals(1, alice.draws);
        assertEquals(2, alice.games(), "every game counts");
        assertEquals(1, alice.streak, "the streak stays as it was");
        assertEquals(2, book.get(BOB).games());
        assertEquals(65, book.get(ALICE).xp(), "a win, then the XP of a game played");
        assertEquals(30, book.get(BOB).xp());
        String sunday = StatsPeriod.dayKey(SUNDAY);
        String week = StatsPeriod.weekKey(SUNDAY);
        assertEquals(2, book.get(ALICE).games(StatsPeriod.DAY, null, sunday, week));
        assertEquals(2, book.get(ALICE).games(StatsPeriod.WEEK, null, sunday, week));
        assertEquals(2, book.ranking(BoardStat.GAMES, StatsPeriod.ALL, "sumo", SUNDAY).rows().get(0).value());
        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(book.get(ALICE)));
        assertEquals(1, read.mode("sumo").draws, "kept in the file");
        assertEquals(2, read.games());
    }

    @Test
    void aRankedDrawDoesNotGiveTheEloOfTheFloor() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        book.draw(RANKED, Arrays.asList(ALICE, BOB), NAMES, SUNDAY);
        assertEquals(1000, book.elo(ALICE, "ranked-1v1"), "still the starting ELO: no game won or lost yet");
        assertEquals(0, book.get(ALICE).mode("ranked-1v1").elo, "the ELO did not move");
    }

    @Test
    void theKillsAndDeathsOfSomeModesGoBackToZeroAndTheRestStays() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        book.kill("bedwars-solo", ALICE, BOB, NAMES, SUNDAY);
        book.kill("bedwars-solo", BOB, ALICE, NAMES, SUNDAY);
        book.finalKill("bedwars-solo", ALICE, NAMES);
        book.kill("sumo", ALICE, CARL, NAMES, SUNDAY);
        win(book, SUMO, ALICE, CARL, SUNDAY);
        assertEquals(2, book.resetKills(Arrays.asList("bedwars-solo", "bedwars-duo")).size(), "Alice and Bob");
        ModeStats bedwars = book.get(ALICE).mode("bedwars-solo");
        assertEquals(0, bedwars.kills);
        assertEquals(0, bedwars.deaths);
        assertEquals(0, book.get(ALICE).kills(StatsPeriod.DAY, "bedwars-solo", StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertEquals(1, bedwars.finalKills, "the final kills stay");
        assertEquals(1, book.get(ALICE).mode("sumo").kills, "another mode stays");
        assertEquals(1, book.get(CARL).mode("sumo").deaths);
        assertEquals(1, book.get(ALICE).mode("sumo").wins);
        assertTrue(book.resetKills(Arrays.asList("bedwars-solo")).isEmpty(), "nothing left to reset");
    }

    /** The owner's reset of 23/11/2026: the stats start again from nothing, the rest of the profile stays. */
    @Test
    void resetStatsEmptiesTheStatsAndKeepsTheProfile() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        win(book, SUMO, ALICE, BOB, SUNDAY);
        win(book, RANKED, ALICE, BOB, SUNDAY);
        book.kill("sumo", ALICE, BOB, NAMES, SUNDAY);
        duo(book, ALICE, BOB, CARL, DAVE, SUNDAY);
        PlayerStats alice = book.get(ALICE);
        alice.addPoints(1234);
        alice.setRank("admin");
        alice.cosmetics().add("trail-flames");
        alice.friends().add(BOB);
        assertTrue(alice.xp() > 0);
        assertFalse(book.teams("block-fight-2v2").isEmpty());
        assertEquals(new java.util.HashSet<>(Arrays.asList("sumo", "ranked-1v1", "block-fight-2v2")), book.teamModes(),
                "a streak for each team that won, a team of one too");
        assertEquals(4, book.resetStats().size(), "Alice, Bob, Carl and Dave");
        assertEquals(0, alice.xp(), "the XP, so the level");
        assertEquals(0, alice.xp(StatsPeriod.DAY, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertEquals(0, alice.xp(StatsPeriod.WEEK, StatsPeriod.dayKey(SUNDAY), StatsPeriod.weekKey(SUNDAY)));
        assertTrue(alice.modes().isEmpty(), "the wins, the kills, the ELO of every mode");
        assertEquals(1000, book.elo(ALICE, "ranked-1v1"), "the ELO of a new player");
        assertTrue(book.teams("block-fight-2v2").isEmpty(), "the streaks of the teams");
        assertTrue(book.teamModes().isEmpty());
        assertEquals(0, book.ranking(BoardStat.WINS, StatsPeriod.ALL, null, SUNDAY).rows().size(), "the leaderboards");
        assertEquals(1234, alice.points(), "the Rago Points stay");
        assertEquals("admin", alice.rank());
        assertTrue(alice.cosmetics().contains("trail-flames"));
        assertTrue(alice.friends().contains(BOB));
        assertTrue(book.resetStats().isEmpty(), "nothing left to reset");
    }

    /** RagoBot (here Carl): its games, kills and deaths count for the players against it, never for itself. */
    @Test
    void aPlayerWithoutStatsCountsForTheOthersOnly() {
        StatsBook book = new StatsBook(1000, NetworkLevel.DEFAULT);
        book.setCounted(id -> !id.equals(CARL));
        win(book, SUMO, CARL, ALICE, SATURDAY);
        win(book, SUMO, ALICE, CARL, SATURDAY);
        book.kill("sumo", CARL, ALICE, NAMES, SATURDAY);
        book.kill("sumo", ALICE, CARL, NAMES, SATURDAY);
        book.draw(SUMO, Arrays.asList(ALICE, CARL), NAMES, SATURDAY);
        assertNull(book.get(CARL), "no stats of its own");
        ModeStats alice = book.get(ALICE).mode("sumo");
        assertEquals(1, alice.wins);
        assertEquals(1, alice.losses);
        assertEquals(1, alice.draws);
        assertEquals(1, alice.kills);
        assertEquals(1, alice.deaths);
        assertTrue(book.get(ALICE).xp() > 0, "the XP of her games");
    }
}
