package gg.rago.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** /forcestart: the match an admin starts now with the players of a queue (Abel, 12/12). */
class ForceStartTest {

    private static final GameMode DOUBLES = new GameMode("bw-2v2", "Bedwars 2v2", 2, 2, false);
    private static final GameMode FOUR = new GameMode("fb-4", "Fireball 1v1v1v1", 4, 1, false);
    private static final GameMode DUO = new GameMode("br-duo", "Battle Royale Duo", 1, 2, false);
    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);

    private static Matchmaker matchmaker() {
        return new Matchmaker(Arrays.asList(DOUBLES, FOUR, DUO), RatingWindow.DEFAULT);
    }

    private static List<List<UUID>> players(MatchProposal match) {
        List<List<UUID>> teams = new ArrayList<>();
        for (List<QueueEntry> team : match.teams()) {
            List<UUID> ids = new ArrayList<>();
            for (QueueEntry entry : team) {
                ids.add(entry.player());
            }
            teams.add(ids);
        }
        return teams;
    }

    @Test
    void twoPlayersAloneGoInTwoTeams() {
        Matchmaker matchmaker = matchmaker();
        matchmaker.join(B, "bw-2v2", 1000, 0);
        matchmaker.join(A, "bw-2v2", 1000, 10);
        MatchProposal match = matchmaker.force(A, "bw-2v2", id -> true);
        assertTrue(match.forced());
        assertEquals(Arrays.asList(Collections.singletonList(A), Collections.singletonList(B)), players(match),
                "the admin first, then the other one against them");
        assertEquals(2, matchmaker.waiting("bw-2v2"), "the queue keeps them until the game starts");
    }

    @Test
    void aPartyStaysTogether() {
        Matchmaker matchmaker = matchmaker();
        Map<UUID, Integer> party = new LinkedHashMap<>();
        party.put(A, 1000);
        party.put(B, 1000);
        matchmaker.joinParty(A, party, "bw-2v2", 0, null);
        matchmaker.join(C, "bw-2v2", 1000, 10);
        assertEquals(Arrays.asList(Collections.singletonList(C), Arrays.asList(A, B)),
                players(matchmaker.force(C, "bw-2v2", id -> true)));
        assertEquals(Arrays.asList(Arrays.asList(A, B), Collections.singletonList(C)),
                players(matchmaker.force(B, "bw-2v2", id -> true)), "a player of the party forces it too");
    }

    @Test
    void aloneOrWithAFriendInAModeOfFour() {
        Matchmaker matchmaker = matchmaker();
        matchmaker.join(A, "fb-4", 1000, 0);
        List<UUID> none = Collections.emptyList();
        assertEquals(Arrays.asList(Collections.singletonList(A), none, none, none), players(matchmaker.force(A, "fb-4", id -> true)));
        matchmaker.join(B, "fb-4", 1000, 10);
        assertEquals(Arrays.asList(Collections.singletonList(A), Collections.singletonList(B), none, none),
                players(matchmaker.force(A, "fb-4", id -> true)));
    }

    @Test
    void oneTeamTakesWhoFits() {
        Matchmaker matchmaker = matchmaker();
        matchmaker.join(A, "br-duo", 1000, 0);
        assertEquals(Collections.singletonList(Collections.singletonList(A)), players(matchmaker.force(A, "br-duo", id -> true)));
        matchmaker.join(B, "br-duo", 1000, 10);
        matchmaker.join(C, "br-duo", 1000, 20);
        assertEquals(Collections.singletonList(Arrays.asList(A, B)), players(matchmaker.force(A, "br-duo", id -> true)),
                "the third one has no room: they keep waiting");
    }

    @Test
    void onlyThePlayersAvailable() {
        Matchmaker matchmaker = matchmaker();
        matchmaker.join(A, "bw-2v2", 1000, 0);
        matchmaker.join(B, "bw-2v2", 1000, 10);
        assertEquals(Arrays.asList(Collections.singletonList(A), Collections.<UUID>emptyList()),
                players(matchmaker.force(A, "bw-2v2", id -> !id.equals(B))), "B is in a game: not taken");
        assertNull(matchmaker.force(A, "bw-2v2", id -> !id.equals(A)), "the admin is not in the lobby");
        assertNull(matchmaker.force(C, "bw-2v2", id -> true), "not in this queue");
        assertNull(matchmaker.force(A, "nothing", id -> true));
    }

    @Test
    void aForcedMatchHasAPlayerAndTeamsNotFull() {
        List<QueueEntry> one = Collections.singletonList(new QueueEntry(A, 1000, 0));
        List<QueueEntry> none = Collections.emptyList();
        MatchProposal match = MatchProposal.forced(DOUBLES, Arrays.asList(one, none));
        assertEquals(Collections.singletonList(A), match.players());
        assertThrows(IllegalArgumentException.class, () -> MatchProposal.forced(DOUBLES, Arrays.asList(none, none)));
        assertThrows(IllegalArgumentException.class, () -> new MatchProposal(DOUBLES, Arrays.asList(one, none)),
                "a match of the queue still has its teams full");
        assertFalse(new MatchProposal(DUO, Collections.singletonList(Arrays.asList(new QueueEntry(A, 1000, 0),
                new QueueEntry(B, 1000, 0)))).forced());
    }
}
