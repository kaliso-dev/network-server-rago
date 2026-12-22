package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CupPointsTest {

    private final CupPoints points = new CupPoints(15, 3, 1, 5);

    private static List<UUID> players(int n) {
        List<UUID> players = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            players.add(new UUID(0, i + 1));
        }
        return players;
    }

    @Test
    void theSameTableForEverySizeOfGame() {
        int[] eight = {15, 13, 12, 10, 8, 6, 5, 3};
        for (int place = 1; place <= 8; place++) {
            assertEquals(eight[place - 1], points.ofPlace(place, 8), "a game of 8, place " + place);
        }
        int[] four = {15, 11, 7, 3};
        for (int place = 1; place <= 4; place++) {
            assertEquals(four[place - 1], points.ofPlace(place, 4), "a game of 4, place " + place);
        }
        assertEquals(15, points.ofPlace(1, 2));
        assertEquals(3, points.ofPlace(2, 2));
        assertEquals(15, points.ofPlace(1, 1), "alone in a game: the first");
        assertEquals(15, points.ofPlace(0, 8), "a place out of the game is brought back into it");
        assertEquals(3, points.ofPlace(12, 8));
    }

    @Test
    void theFirstAlwaysGetsTheMostAndTheLastTheLeast() {
        for (int n = 2; n <= 32; n++) {
            assertEquals(15, points.ofPlace(1, n));
            assertEquals(3, points.ofPlace(n, n));
            for (int place = 2; place <= n; place++) {
                assertEquals(true, points.ofPlace(place, n) <= points.ofPlace(place - 1, n), "n " + n + ", place " + place);
            }
        }
    }

    @Test
    void playersLevelShareTheMeanOfTheirPlaces() {
        // places 2 and 3 of 8: (13 + 12) / 2 = 12.5, rounded up
        assertEquals(13, points.ofPlaces(2, 3, 8));
        assertEquals(points.ofPlace(5, 8), points.ofPlaces(5, 5, 8));
        assertEquals(0, points.ofPlaces(3, 2, 8), "no place");
    }

    @Test
    void killsAddUpToTheCap() {
        assertEquals(0, points.ofKills(0));
        assertEquals(3, points.ofKills(3));
        assertEquals(5, points.ofKills(9), "5 kills a round at most");
        assertEquals(0, points.ofKills(-2));
        assertEquals(0, new CupPoints(15, 3, 0, 5).ofKills(4), "no points for kills");
    }

    @Test
    void aByeIsTheMiddleOfTheTable() {
        assertEquals(9, points.bye());
        assertEquals(8, new CupPoints(12, 3, 1, 5).bye(), "7.5 rounded up");
    }

    @Test
    void theFirstGetsAtLeastAsMuchAsTheLast() {
        assertThrows(IllegalArgumentException.class, () -> new CupPoints(3, 15, 1, 5));
        assertThrows(IllegalArgumentException.class, () -> new CupPoints(15, -1, 1, 5));
    }

    @Test
    void aGameGivesPointsByPlaceKillsAndFactor() {
        List<UUID> p = players(4);
        List<List<UUID>> places = Arrays.asList(
                Collections.singletonList(p.get(2)),
                Arrays.asList(p.get(0), p.get(3)),
                Collections.singletonList(p.get(1)));
        Map<UUID, Integer> kills = new HashMap<>();
        kills.put(p.get(2), 2);
        kills.put(p.get(1), 7);
        Map<UUID, Integer> got = points.ofGame(p, places, Collections.<UUID>emptySet(), kills, 1);
        assertEquals(15 + 2, (int) got.get(p.get(2)), "first, 2 kills");
        assertEquals(9, (int) got.get(p.get(0)), "second and third level: (11 + 7) / 2");
        assertEquals(9, (int) got.get(p.get(3)));
        assertEquals(3 + 5, (int) got.get(p.get(1)), "last, the kills capped at 5");
        assertEquals(p, new ArrayList<>(got.keySet()), "in the order of the game's players");

        Map<UUID, Integer> doubled = points.ofGame(p, places, Collections.<UUID>emptySet(), kills, 2);
        assertEquals(34, (int) doubled.get(p.get(2)), "a round that counts double");
    }

    @Test
    void aPlayerWhoLeftScoresNothingAndOneNotPlacedIsLast() {
        List<UUID> p = players(4);
        List<List<UUID>> places = Arrays.asList(
                Collections.singletonList(p.get(0)),
                Collections.singletonList(p.get(1)),
                // not a player of this game: ignored
                Collections.singletonList(new UUID(9, 9)));
        Map<UUID, Integer> kills = new HashMap<>();
        kills.put(p.get(3), 3);
        Map<UUID, Integer> got = points.ofGame(p, places, new HashSet<>(Collections.singletonList(p.get(3))), kills, 2);
        assertEquals(30, (int) got.get(p.get(0)));
        assertEquals(22, (int) got.get(p.get(1)));
        assertEquals(10, (int) got.get(p.get(2)), "not in the places: with the last, (7 + 3) / 2, doubled");
        assertEquals(0, (int) got.get(p.get(3)), "left the game: nothing, kills neither");
        assertEquals(4, got.size());
    }

    @Test
    void placesCountThePlayersBeforeThem() {
        List<UUID> p = players(5);
        Map<UUID, Integer> place = CupPoints.places(Arrays.asList(
                Collections.singletonList(p.get(4)),
                Arrays.asList(p.get(1), p.get(2)),
                Arrays.asList(p.get(0), p.get(4)),
                Collections.singletonList(p.get(3))));
        assertEquals(1, (int) place.get(p.get(4)), "the first place a player is in counts");
        assertEquals(2, (int) place.get(p.get(1)));
        assertEquals(2, (int) place.get(p.get(2)));
        assertEquals(4, (int) place.get(p.get(0)));
        assertEquals(5, (int) place.get(p.get(3)));
    }
}
