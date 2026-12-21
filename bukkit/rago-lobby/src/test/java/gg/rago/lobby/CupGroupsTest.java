package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CupGroupsTest {

    private static List<Integer> seeded(int n) {
        List<Integer> players = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            players.add(i);
        }
        return players;
    }

    @Test
    void asFewGamesAsHoldEveryoneOfNearTheSameSize() {
        assertEquals(Arrays.asList(7, 7, 6), CupGroups.sizes(20, 8, 2, false));
        assertEquals(Arrays.asList(8, 8, 8, 8), CupGroups.sizes(32, 8, 2, false));
        assertEquals(Arrays.asList(9, 8), CupGroups.sizes(17, 16, 2, false));
        assertEquals(Collections.singletonList(9), CupGroups.sizes(9, 16, 2, false));
        assertEquals(Collections.emptyList(), CupGroups.sizes(1, 8, 2, false), "not even one game");
        // 9 players in games of 8 with 5 at least: one game of 8, one sits out
        assertEquals(Collections.singletonList(8), CupGroups.sizes(9, 8, 5, false));
    }

    @Test
    void aModeOfFixedSizeGivesGamesOfExactlyThatSize() {
        assertEquals(Arrays.asList(4, 4, 4, 4), CupGroups.sizes(18, 4, 4, true));
        assertEquals(Collections.singletonList(4), CupGroups.sizes(7, 4, 4, true));
        assertEquals(Collections.emptyList(), CupGroups.sizes(3, 4, 4, true));
    }

    @Test
    void theByesGoToThoseWithTheFewest() {
        List<String> players = Arrays.asList("a", "b", "c", "d", "e", "f");
        Map<String, Integer> byes = new HashMap<>();
        byes.put("a", 1);
        byes.put("b", 1);
        byes.put("d", 1);
        byes.put("e", 1);
        byes.put("f", 1);
        List<String> out = CupGroups.byes(players, Collections.singletonList(4),
                p -> byes.getOrDefault(p, 0), new Random(7));
        assertEquals(2, out.size(), "6 players, one game of 4");
        assertTrue(out.contains("c"), "c had no bye yet: " + out);
        assertEquals(Collections.emptyList(), CupGroups.byes(players, Arrays.asList(3, 3), p -> 0, new Random(7)));
    }

    @Test
    void theByesAmongEqualsAreDrawn() {
        List<String> players = Arrays.asList("a", "b", "c", "d", "e");
        boolean[] seen = new boolean[5];
        for (int seed = 0; seed < 200; seed++) {
            List<String> out = CupGroups.byes(players, Collections.singletonList(4), p -> 0, new Random(seed));
            assertEquals(1, out.size());
            seen[out.get(0).charAt(0) - 'a'] = true;
        }
        for (boolean drawn : seen) {
            assertTrue(drawn, "every player may get the bye");
        }
    }

    @Test
    void theBestAreDealtInASnake() {
        assertEquals(Arrays.asList(Arrays.asList(1, 4, 5), Arrays.asList(2, 3, 6)),
                CupGroups.deal(seeded(6), Arrays.asList(3, 3)));
        assertEquals(Arrays.asList(Arrays.asList(1, 6, 7), Arrays.asList(2, 5, 8), Arrays.asList(3, 4)),
                CupGroups.deal(seeded(8), Arrays.asList(3, 3, 2)));
        // a full game is skipped
        assertEquals(Arrays.asList(Arrays.asList(1, 4, 5), Arrays.asList(2, 3)),
                CupGroups.deal(seeded(5), Arrays.asList(3, 2)));
        // more players than seats: those over are not dealt
        assertEquals(Arrays.asList(Arrays.asList(1, 4), Arrays.asList(2, 3)),
                CupGroups.deal(seeded(7), Arrays.asList(2, 2)));
        assertEquals(Collections.emptyList(), CupGroups.deal(seeded(3), Collections.<Integer>emptyList()));
    }

    @Test
    void theTeamsOfAGameAreDealtTheSameWay() {
        assertEquals(Arrays.asList(Arrays.asList(1, 4, 5, 8), Arrays.asList(2, 3, 6, 7)), CupGroups.teams(seeded(8), 2));
        assertEquals(Arrays.asList(Arrays.asList(1, 4, 5), Arrays.asList(2, 3)), CupGroups.teams(seeded(5), 2));
    }

    @Test
    void theVoteGoesToTheMostVotesTheFirstAmongEquals() {
        assertEquals(2, CupGroups.voted(3, Arrays.asList(1, 2, 2)));
        assertEquals(1, CupGroups.voted(3, Arrays.asList(2, 1)), "level: the first listed");
        assertEquals(0, CupGroups.voted(3, Collections.<Integer>emptyList()), "no vote: the first");
        assertEquals(1, CupGroups.voted(3, Arrays.asList(1, 7, -1, null)), "votes out of the choices are not counted");
    }
}
