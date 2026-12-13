package gg.rago.lobby.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

/**
 * The start of a game waits for the clients of its players: the countdown once all are there, the
 * game called off without a result past the time, those there told whom they wait for.
 */
class ClientsWaitTest {

    private static final UUID LEADER = new UUID(0, 1);
    private static final UUID MEMBER = new UUID(0, 2);

    @Test
    void theGameWaitsUntilEveryClientIsThere() {
        ClientsWait wait = new ClientsWait(1_000L);
        List<UUID> players = Arrays.asList(LEADER, MEMBER);
        assertEquals(players, wait.missing(players));
        wait.there(LEADER);
        assertTrue(wait.isThere(LEADER));
        assertFalse(wait.isThere(MEMBER));
        assertEquals(Collections.singletonList(MEMBER), wait.missing(players), "the slow client still waited for");
        wait.there(MEMBER);
        assertTrue(wait.missing(players).isEmpty(), "everyone there: the countdown");
        // one who left the game is no longer among the players: not waited for
        ClientsWait other = new ClientsWait(0L);
        other.there(LEADER);
        assertTrue(other.missing(Collections.singletonList(LEADER)).isEmpty());
    }

    @Test
    void aClientInTimeIsNeverMentionedThenEveryFewSeconds() {
        long start = 10_000L;
        long late = start + ClientsWait.FIRST_TELL_MS;
        ClientsWait wait = new ClientsWait(start);
        wait.there(LEADER);
        assertFalse(wait.tellNow(LEADER, start));
        assertFalse(wait.tellNow(LEADER, late - 1), "a client in time: nothing said");
        assertTrue(wait.tellNow(LEADER, late), "a client late: the one there is told");
        assertFalse(wait.tellNow(MEMBER, late), "the one not there is not told");
        assertFalse(wait.tellNow(LEADER, late + 1));
        assertFalse(wait.tellNow(LEADER, late + ClientsWait.TELL_EVERY_MS - 1));
        assertTrue(wait.tellNow(LEADER, late + ClientsWait.TELL_EVERY_MS), "told again");
        // one who comes after the first time is told at once, then on their own clock
        wait.there(MEMBER);
        assertTrue(wait.tellNow(MEMBER, late + 2_000L), "told as soon as there");
        assertFalse(wait.tellNow(MEMBER, late + ClientsWait.TELL_EVERY_MS + 1));
        assertTrue(wait.tellNow(MEMBER, late + 2_000L + ClientsWait.TELL_EVERY_MS));
    }

    @Test
    void pastTheTimeTheGameIsCalledOff() {
        ClientsWait wait = new ClientsWait(5_000L);
        assertEquals(60_000L, ClientsWait.TIMEOUT_MS);
        assertFalse(wait.overdue(5_000L));
        assertFalse(wait.overdue(5_000L + ClientsWait.TIMEOUT_MS - 1));
        assertTrue(wait.overdue(5_000L + ClientsWait.TIMEOUT_MS));
        assertEquals(60, wait.secondsLeft(5_000L));
        assertEquals(59, wait.secondsLeft(6_000L));
        assertEquals(1, wait.secondsLeft(5_000L + ClientsWait.TIMEOUT_MS - 1));
        assertEquals(0, wait.secondsLeft(5_000L + ClientsWait.TIMEOUT_MS));
        assertEquals(0, wait.secondsLeft(5_000L + ClientsWait.TIMEOUT_MS + 5_000L));
        assertEquals(2_500L, wait.waited(7_500L));
    }

    @Test
    void theLinesNameThePlayers() {
        assertEquals("", ClientsWait.names(Collections.<String>emptyList()));
        assertEquals("Alex", ClientsWait.names(Collections.singletonList("Alex")));
        assertEquals("Alex and Steve", ClientsWait.names(Arrays.asList("Alex", "Steve")));
        assertEquals("Alex, Steve and Sam", ClientsWait.names(Arrays.asList("Alex", "Steve", "Sam")));
        assertEquals("Waiting for Alex to load the map... (the game is called off in 42 s)",
                ChatColor.stripColor(ClientsWait.waitingLine(Collections.singletonList("Alex"), 42)));
        assertEquals("Game called off: Alex and Steve could not load the map in time (connection too slow)."
                + " Nobody wins or loses.", ChatColor.stripColor(ClientsWait.tooSlowLine(Arrays.asList("Alex", "Steve"))));
        assertEquals("Game called off: Sam left before the start. Nobody wins or loses.",
                ChatColor.stripColor(ClientsWait.leftLine("Sam")));
    }
}
