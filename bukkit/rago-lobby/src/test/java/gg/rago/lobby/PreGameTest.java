package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import gg.rago.game.MatchProposal;
import gg.rago.game.QueueEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PreGameTest {

    private static final GameMode ONE = new GameMode("ranked-1v1", "Ranked 1v1", 2, 1, true);
    private static final GameMode FOUR = new GameMode("ranked-4v4", "Ranked 4v4", 2, 4, true);
    private static final GameMode TWO = new GameMode("ranked-2v2", "Ranked 2v2", 2, 2, true);
    private static final List<String> MAPS = Arrays.asList("Aquarium", "Lighthouse", "Archway", "Chained", "Ashore");
    private static final long SECOND = 1000L;

    /** A match of these ratings, in teams in their order; party: the first two queue together. */
    private static MatchProposal match(GameMode mode, boolean party, int... ratings) {
        List<List<QueueEntry>> teams = new ArrayList<>();
        UUID together = UUID.randomUUID();
        for (int i = 0; i < ratings.length; i++) {
            if (i % mode.playersPerTeam() == 0) {
                teams.add(new ArrayList<>());
            }
            teams.get(teams.size() - 1).add(new QueueEntry(UUID.randomUUID(), ratings[i], i, null,
                    party && i < 2 ? together : null));
        }
        return new MatchProposal(mode, teams);
    }

    private static UUID rated(PreGame game, int rating) {
        for (QueueEntry entry : game.match().entries()) {
            if (entry.rating() == rating) {
                return entry.player();
            }
        }
        throw new AssertionError(rating);
    }

    private static List<Integer> ratings(List<QueueEntry> team) {
        List<Integer> ratings = new ArrayList<>();
        for (QueueEntry entry : team) {
            ratings.add(entry.rating());
        }
        return ratings;
    }

    @Test
    void theMostVotedMap() {
        MatchProposal match = match(ONE, false, 1000, 1100);
        PreGame game = new PreGame(match, MAPS, false, 0, 10 * SECOND, 10 * SECOND);
        assertTrue(game.voting());
        assertFalse(game.drafting());
        assertEquals(10, game.voteSecondsLeft(0));
        assertEquals(3, game.voteSecondsLeft(7001));
        UUID first = match.players().get(0);
        UUID second = match.players().get(1);
        assertTrue(game.vote(first, "chained"), "any case");
        assertEquals("Chained", game.voteOf(first));
        assertFalse(game.vote(first, "Nowhere"), "not one of the vote");
        assertFalse(game.vote(UUID.randomUUID(), "Chained"), "not a player of the match");
        assertFalse(game.over(SECOND));
        assertTrue(game.vote(second, "Ashore"));
        assertTrue(game.vote(second, "Chained"), "a player may change their vote");
        assertEquals(2, game.votesFor("Chained"));
        assertEquals(0, game.votesFor("Ashore"));
        assertTrue(game.over(SECOND), "every player voted: no need to wait");
        assertEquals("Chained", game.decide(new Random(1)));
        assertFalse(game.vote(first, "Ashore"), "the vote is over");
        MatchProposal result = game.result();
        assertEquals("Chained", result.map());
        assertEquals(match.players(), result.players(), "the same teams");
        assertEquals(1000, result.teams().get(0).get(0).rating());
        assertEquals(0L, result.teams().get(0).get(0).joinedAtMillis());
    }

    @Test
    void aDrawBetweenTheTiedMaps() {
        // two of the four players vote: the vote waits for its seconds
        MatchProposal match = match(TWO, false, 1000, 1100, 1200, 1300);
        for (int seed = 0; seed < 20; seed++) {
            PreGame game = new PreGame(match, MAPS, false, 0, 10 * SECOND, 10 * SECOND);
            game.vote(match.players().get(0), "Aquarium");
            game.vote(match.players().get(1), "Archway");
            assertFalse(game.over(9 * SECOND));
            assertTrue(game.over(10 * SECOND), "the seconds are over");
            String chosen = game.decide(new Random(seed));
            assertTrue(chosen.equals("Aquarium") || chosen.equals("Archway"), chosen);
        }
        PreGame nobody = new PreGame(match, MAPS, false, 0, 10 * SECOND, 10 * SECOND);
        assertTrue(MAPS.contains(nobody.decide(new Random(3))), "without a vote: any of them");
        PreGame one = new PreGame(match, Collections.singletonList("Aquarium"), false, 0, 10 * SECOND, 10 * SECOND);
        assertFalse(one.voting(), "a single map: no vote");
        assertTrue(one.over(0));
        assertNull(one.decide(new Random(1)));
        assertNull(one.result().map(), "the host draws the map");
    }

    @Test
    void theCaptainsPickInTurn() {
        // the two best rated are the captains; the one with the lower ELO picks first
        PreGame game = new PreGame(match(FOUR, false, 1000, 1100, 1200, 1300, 1400, 1500, 1600, 1700), MAPS, true, 0,
                10 * SECOND, 10 * SECOND);
        assertTrue(game.drafting());
        assertEquals(Arrays.asList(1600), ratings(game.teams().get(0)));
        assertEquals(Arrays.asList(1700), ratings(game.teams().get(1)));
        assertEquals(Arrays.asList(1500, 1400, 1300, 1200, 1100, 1000), ratings(game.left()));
        UUID low = rated(game, 1600);
        UUID high = rated(game, 1700);
        assertEquals(low, game.picker().player());
        assertFalse(game.pick(high, rated(game, 1500), SECOND), "not their turn");
        assertFalse(game.pick(low, high, SECOND), "not left to pick");
        assertTrue(game.pick(low, rated(game, 1000), SECOND));
        // then two by two: 1-2-2-1-1, the last one completes the team short of one
        assertEquals(high, game.picker().player());
        assertTrue(game.pick(high, rated(game, 1500), SECOND));
        assertTrue(game.pick(high, rated(game, 1400), SECOND));
        assertEquals(low, game.picker().player());
        assertTrue(game.pick(low, rated(game, 1300), SECOND));
        assertTrue(game.pick(low, rated(game, 1200), SECOND));
        assertNull(game.picker(), "the last one is in");
        assertEquals(Arrays.asList(1600, 1000, 1300, 1200), ratings(game.teams().get(0)));
        assertEquals(Arrays.asList(1700, 1500, 1400, 1100), ratings(game.teams().get(1)));
        assertEquals(low, game.captainOf(rated(game, 1300)).player());
        assertEquals(high, game.captainOf(high).player());
        assertFalse(game.over(5 * SECOND), "the vote goes on");
        assertTrue(game.over(10 * SECOND));
        game.decide(new Random(2));
        MatchProposal result = game.result();
        assertEquals(Arrays.asList(1600, 1000, 1300, 1200), ratings(result.teams().get(0)));
        assertEquals(Arrays.asList(1700, 1500, 1400, 1100), ratings(result.teams().get(1)));
        assertTrue(MAPS.contains(result.map()));
    }

    @Test
    void aCaptainOutOfTimeGetsTheBestLeft() {
        PreGame game = new PreGame(match(FOUR, false, 1000, 1100, 1200, 1300, 1400, 1500, 1600, 1700),
                Collections.<String>emptyList(), true, 0, 10 * SECOND, 10 * SECOND);
        assertFalse(game.voting());
        assertNull(game.tick(9 * SECOND));
        assertEquals(1500, game.tick(10 * SECOND).rating(), "the best rated left");
        assertEquals(Arrays.asList(1600, 1500), ratings(game.teams().get(0)));
        assertEquals(10, game.pickSecondsLeft(10 * SECOND), "the next captain has their own seconds");
        assertNull(game.tick(19 * SECOND));
        assertFalse(game.over(19 * SECOND), "the draft goes on");
        assertThrows(IllegalStateException.class, game::result);
        for (long at = 20 * SECOND; game.picker() != null; at += 10 * SECOND) {
            game.tick(at);
        }
        assertTrue(game.over(60 * SECOND));
        assertNull(game.decide(new Random(1)));
        assertEquals(8, game.result().players().size());
    }

    @Test
    void aTwoVersusTwoIsOnePick() {
        PreGame game = new PreGame(match(TWO, false, 1200, 1000, 1300, 1100), MAPS, true, 0, 10 * SECOND, 10 * SECOND);
        assertEquals(Arrays.asList(1200), ratings(game.teams().get(0)));
        assertTrue(game.pick(rated(game, 1200), rated(game, 1000), SECOND));
        assertNull(game.picker());
        assertEquals(Arrays.asList(1300, 1100), ratings(game.teams().get(1)), "the last one, by themselves");
    }

    @Test
    void whenThereIsNoDraft() {
        assertFalse(PreGame.canDraft(match(ONE, false, 1000, 1100)), "a 1v1");
        assertFalse(PreGame.canDraft(match(TWO, true, 1000, 1100, 1200, 1300)), "a party plays together");
        assertTrue(PreGame.canDraft(match(TWO, false, 1000, 1100, 1200, 1300)));
        PreGame game = new PreGame(match(TWO, true, 1000, 1100, 1200, 1300), MAPS, true, 0, 10 * SECOND, 10 * SECOND);
        assertFalse(game.drafting(), "the teams of the queue");
        assertNull(game.picker());
        assertEquals(Arrays.asList(Arrays.asList(1000, 1100), Arrays.asList(1200, 1300)),
                Arrays.asList(ratings(game.teams().get(0)), ratings(game.teams().get(1))));
    }

    @Test
    void theOrderOfThePicks() {
        List<Integer> turns = new ArrayList<>();
        for (int picks = 0; picks < 8; picks++) {
            turns.add(PreGame.turn(picks));
        }
        assertEquals(Arrays.asList(0, 1, 1, 0, 0, 1, 1, 0), turns);
    }
}
