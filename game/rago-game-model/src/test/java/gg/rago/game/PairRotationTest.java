package gg.rago.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Rotation 2v2 (Abel, 29/11): each plays with each, the rounds won. */
class PairRotationTest {

    private static final List<String> FOUR = Arrays.asList("A", "B", "C", "Bot");

    @Test
    void eachPlaysWithEachOfTheThreeOthersInTurn() {
        PairRotation<String> game = new PairRotation<>(FOUR, 6);
        Set<String> partnersOfA = new HashSet<>();
        Set<String> pairs = new HashSet<>();
        for (int round = 1; round <= 3; round++) {
            List<List<String>> teams = game.teams();
            assertEquals(2, teams.get(0).size());
            assertEquals(2, teams.get(1).size());
            assertEquals("A", teams.get(0).get(0), "the first player leads the first team");
            partnersOfA.add(teams.get(0).get(1));
            pairs.add(String.join("+", teams.get(1)));
            assertFalse(game.wonBy(0));
        }
        assertEquals(new HashSet<>(Arrays.asList("B", "C", "Bot")), partnersOfA, "A with each of the three others");
        assertEquals(new HashSet<>(Arrays.asList("C+Bot", "B+Bot", "B+C")), pairs, "and so B, C and the bot with each other");
        assertEquals(Arrays.asList(Arrays.asList("A", "B"), Arrays.asList("C", "Bot")), game.teams(), "then again");
    }

    @Test
    void aRoundWonIsAPointForEachOfItsTwoWinners() {
        PairRotation<String> game = new PairRotation<>(FOUR, 3);
        game.wonBy(1);
        // A and B lost to C and the bot
        assertEquals(0, game.points("A"));
        assertEquals(1, game.points("C"));
        assertEquals(1, game.points("Bot"));
        game.wonBy(null);
        assertEquals(1, game.points("Bot"), "nobody won the second round: no point");
        assertTrue(game.wonBy(0), "the third and last round: A and the bot win it");
        assertTrue(game.over());
        assertEquals(Arrays.asList("Bot"), game.winners(FOUR));
        assertEquals(Arrays.asList("A", "C"), game.winners(Arrays.asList("A", "B", "C")), "among the players still there");
        assertTrue(game.draw(Arrays.asList("A", "C")));
        assertFalse(game.draw(Arrays.asList("A", "B")));
        assertEquals("Bot", game.top().get(0));
        assertThrows(IllegalStateException.class, () -> game.wonBy(0));
    }

    @Test
    void fourDifferentPlayersAndSomeRounds() {
        assertThrows(IllegalArgumentException.class, () -> new PairRotation<>(Arrays.asList("A", "B", "C"), 3));
        assertThrows(IllegalArgumentException.class, () -> new PairRotation<>(Arrays.asList("A", "B", "C", "A"), 3));
        assertThrows(IllegalArgumentException.class, () -> new PairRotation<>(FOUR, 0));
        assertNull(PairRotation.check(30));
        assertEquals("rounds: from 1 to 30", PairRotation.check(31));
    }

    @Test
    void theOneVersusTwoIsPlayedAsTwoTeamsToo() {
        LoneRotation<String> lone = new LoneRotation<>(Arrays.asList("A", "B", "C"), Arrays.asList("B", "C", "A"),
                new LoneRotation.Settings(3, 2, 1));
        TeamRounds<String> rounds = lone;
        assertEquals(Arrays.asList(Arrays.asList("B"), Arrays.asList("A", "C")), rounds.teams(), "the one alone first");
        rounds.wonBy(0);
        assertEquals(2, rounds.points("B"), "won alone");
        rounds.wonBy(1);
        assertEquals(3, rounds.points("B"), "won together, against C");
        assertEquals(1, rounds.points("A"));
    }
}
