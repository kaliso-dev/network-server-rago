package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CupStandingsTest {

    private static UUID id(int n) {
        return new UUID(0, n);
    }

    private static List<String> names(List<CupStandings.Entry> entries) {
        List<String> names = new ArrayList<>();
        for (CupStandings.Entry entry : entries) {
            names.add(entry.name);
        }
        return names;
    }

    @Test
    void rankedByPointsThenRoundsWonKillsLastPlaceAndRegistration() {
        CupStandings standings = new CupStandings();
        CupStandings.Entry a = standings.add(id(1), "a");
        CupStandings.Entry b = standings.add(id(2), "b");
        CupStandings.Entry c = standings.add(id(3), "c");
        CupStandings.Entry d = standings.add(id(4), "d");
        CupStandings.Entry e = standings.add(id(5), "e");
        CupStandings.Entry f = standings.add(id(6), "f");
        a.points = 30;
        b.points = 40;
        c.points = 30;
        c.roundWins = 1;
        d.points = 30;
        d.kills = 4;
        e.points = 30;
        e.kills = 4;
        e.lastPlace = 2;
        f.points = 30;
        f.kills = 4;
        f.lastPlace = 5;
        d.lastPlace = 0;
        assertEquals(Arrays.asList("b", "c", "e", "f", "d", "a"), names(standings.ranked()),
                "points; rounds won; kills; the better last place (none: the worst); registration");
        assertEquals(1, standings.rankOf(id(2)));
        assertEquals(6, standings.rankOf(id(1)));
        assertEquals(0, standings.rankOf(id(9)));
    }

    @Test
    void levelOnEverythingTheFirstRegisteredIsAhead() {
        CupStandings standings = new CupStandings();
        standings.add(id(2), "second");
        standings.add(id(1), "first");
        assertEquals(Arrays.asList("second", "first"), names(standings.ranked()));
    }

    @Test
    void scoringARoundKeepsTheRoundsMissed() {
        CupStandings.Entry entry = new CupStandings().add(id(1), "a");
        entry.scored(0, 12);
        entry.scored(2, 30);
        assertEquals(42, entry.points);
        assertEquals(Arrays.asList(12, null, 30), entry.rounds);
    }

    @Test
    void aPlayerWhoLeavesIsOutOfTheStandingsAndComesBackWithTheirPoints() {
        CupStandings standings = new CupStandings();
        CupStandings.Entry a = standings.add(id(1), "a");
        standings.add(id(2), "b");
        a.points = 20;
        a.status = CupStandings.Status.GONE;
        assertEquals(Arrays.asList("b"), names(standings.ranked()));
        assertEquals(0, standings.rankOf(id(1)));
        assertEquals(2, standings.all().size(), "kept, with their points");
        CupStandings.Entry back = standings.add(id(1), "a2");
        assertSame(a, back);
        assertEquals(CupStandings.Status.IN, back.status);
        assertEquals(20, back.points);
        assertEquals("a2", back.name);
        assertEquals(0, back.order, "their place in the registration too");
    }

    @Test
    void theCutKeepsTheBestOfThoseStillIn() {
        CupStandings standings = new CupStandings();
        for (int i = 1; i <= 5; i++) {
            standings.add(id(i), "p" + i).points = i * 10;
        }
        standings.get(id(5)).status = CupStandings.Status.GONE;
        List<CupStandings.Entry> out = standings.cut(2);
        assertEquals(Arrays.asList("p2", "p1"), names(out));
        assertEquals(Arrays.asList("p4", "p3"), names(standings.in()));
        assertEquals(Arrays.asList("p4", "p3", "p2", "p1"), names(standings.ranked()), "the eliminated stay in the standings");
        assertEquals(CupStandings.Status.ELIMINATED, standings.get(id(1)).status);
        assertEquals(0, standings.cut(5).size(), "fewer in than kept: nobody out");
    }

    @Test
    void aLatePlayerStartsLevelWithTheLastStillIn() {
        CupStandings standings = new CupStandings();
        assertEquals(0, standings.lateStart(), "nobody yet");
        standings.add(id(1), "a").points = 25;
        standings.add(id(2), "b").points = 11;
        CupStandings.Entry gone = standings.add(id(3), "c");
        gone.points = 2;
        gone.status = CupStandings.Status.GONE;
        assertEquals(11, standings.lateStart(), "those gone do not count");
    }

    @Test
    void theFinalistsAreTheTwoBestWhoCanPlay() {
        CupStandings standings = new CupStandings();
        for (int i = 1; i <= 4; i++) {
            standings.add(id(i), "p" + i).points = i * 10;
        }
        assertEquals(Arrays.asList("p4", "p3"), names(standings.finalists(player -> true)));
        assertEquals(Arrays.asList("p4", "p2"), names(standings.finalists(player -> !player.equals(id(3)))),
                "the third steps in for one off the server");
        standings.get(id(4)).status = CupStandings.Status.ELIMINATED;
        assertEquals(Arrays.asList("p3", "p2"), names(standings.finalists(player -> true)));
        assertEquals(Arrays.asList("p1"), names(standings.finalists(player -> player.equals(id(1)))));
    }

    @Test
    void thePodiumIsTheFinalThenTheStandings() {
        CupStandings standings = new CupStandings();
        for (int i = 1; i <= 4; i++) {
            standings.add(id(i), "p" + i).points = i * 10;
        }
        assertEquals(Arrays.asList("p3", "p4", "p2"), names(standings.podium(id(3), id(4))), "the final won by the second");
        assertEquals(Arrays.asList("p4", "p3", "p2"), names(standings.podium(null, null)), "no final: the three best");
        assertEquals(Arrays.asList("p1", "p4", "p3"), names(standings.podium(id(1), id(1))), "the runner-up once");
        assertNull(new CupStandings().get(id(1)));
        assertEquals(0, new CupStandings().podium(null, null).size());
    }
}
