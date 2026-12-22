package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The settings of the games not ranked (/settings): the opponent's ping, the auto rematch, the modes played recently. */
class DuelSettingsTest {

    @Test
    void theHighestPingOfAnOpponent() {
        assertEquals(OpponentPing.ANY, OpponentPing.STEPS.get(0), "any ping first: the setting off");
        assertEquals(50, OpponentPing.next(OpponentPing.ANY));
        assertEquals(75, OpponentPing.next(50));
        assertEquals(OpponentPing.ANY, OpponentPing.next(300), "after the last, any again");
        assertEquals(300, OpponentPing.previous(OpponentPing.ANY));
        assertEquals(50, OpponentPing.previous(75));
        assertEquals(OpponentPing.ANY, OpponentPing.of(90), "not a step: any");
        assertEquals(50, OpponentPing.next(90), "from a value off the steps: as from any");
        assertEquals("Any", OpponentPing.label(OpponentPing.ANY));
        assertEquals("Up to 100 ms", OpponentPing.label(100));

        assertTrue(OpponentPing.allows(OpponentPing.ANY, 900));
        assertTrue(OpponentPing.allows(100, 100));
        assertFalse(OpponentPing.allows(100, 101));
        assertTrue(OpponentPing.allows(100, -1), "a ping not known is allowed");

        PlayerStats profile = new PlayerStats(new UUID(0, 1), "Alice");
        profile.setMaxPing(125);
        assertEquals(125, profile.maxPing());
        profile.setMaxPing(-5);
        assertEquals(OpponentPing.ANY, profile.maxPing());
    }

    @Test
    void theModesPlayedRecentlyTheLastFirst() {
        PlayerStats profile = new PlayerStats(new UUID(0, 1), "Alice");
        profile.played("sumo");
        profile.played("boxing");
        profile.played("sumo");
        assertEquals(Arrays.asList("sumo", "boxing"), profile.recentModes(), "each once, the last first");
        for (String mode : Arrays.asList("a", "b", "c", "d", "e")) {
            profile.played(mode);
        }
        assertEquals(Arrays.asList("e", "d", "c", "b", "a"), profile.recentModes(), "five kept at most");
        profile.played(null);
        profile.played("");
        assertEquals(PlayerStats.MAX_RECENT, profile.recentModes().size());
        profile.setRecentModes(Arrays.asList("sumo", "sumo", "", "boxing", "a", "b", "c", "d"));
        assertEquals(Arrays.asList("sumo", "boxing", "a", "b", "c"), profile.recentModes());

        // the compass shows the first two still open
        assertEquals(Arrays.asList("boxing", "a"),
                ModeMenu.recent(profile.recentModes(), Arrays.asList("a", "boxing", "bridge"), ModeMenu.MAX_RECENT_SHOWN),
                "sumo closed since: the next ones");
        assertEquals(Collections.emptyList(), ModeMenu.recent(Collections.<String>emptyList(), Arrays.asList("a"), 2));
    }

    @Test
    void theOtherPlayerBackFromTheSame1v1() {
        UUID alice = new UUID(0, 1);
        UUID bob = new UUID(0, 2);
        NextGame.Back bobsWay = new NextGame.Back(alice, "sumo", false, 1_000L);
        assertTrue(bobsWay.sameGame(alice, "sumo", 1_000L + NextGame.SAME_GAME_MILLIS));
        assertFalse(bobsWay.sameGame(alice, "sumo", 1_001L + NextGame.SAME_GAME_MILLIS), "too long after: another game");
        assertFalse(bobsWay.sameGame(alice, "boxing", 2_000L));
        assertFalse(bobsWay.sameGame(bob, "sumo", 2_000L));
        assertTrue(NextGame.SAME_GAME_MILLIS > NextGame.REMATCH_WAIT_TICKS * 50L,
                "the first one back waits less than the second one may come back");
    }
}
