package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

/** What keeps a player from being lost: /help, the line above the hotbar, the idle queue, /report. */
class GuidanceTest {

    @Test
    void aChatLineIsAJsonArrayOfPartsToClickOrToFinish() {
        String json = new ChatLine().text("Lost? ", "gray").link("/help", "white", "/help", "What you can do")
                .suggest("/duel <player>", "white", "/duel ", "Challenge").button("[GO]", "green", "/play", "Play").json();
        assertTrue(json.startsWith("[\"\",{\"text\":\"Lost? \",\"color\":\"gray\"}"), json);
        assertTrue(json.contains("{\"action\":\"run_command\",\"value\":\"/help\"}"), json);
        assertTrue(json.contains("{\"action\":\"suggest_command\",\"value\":\"/duel \"}"), json);
        assertTrue(json.contains("\"text\":\"[GO]\",\"color\":\"green\",\"bold\":true"), json);
        assertFalse(json.contains("\"text\":\"/help\",\"color\":\"white\",\"bold\""), "a link is not bold: " + json);
        assertTrue(json.endsWith("}]"), json);
        assertEquals(json.chars().filter(c -> c == '{').count(), json.chars().filter(c -> c == '}').count(), json);
    }

    @Test
    void helpAndTheQuestionMarkAreCaughtWithTheirPage() {
        assertTrue(HelpMenu.isHelp("/help"));
        assertTrue(HelpMenu.isHelp("/HELP 2"));
        assertTrue(HelpMenu.isHelp("/?"));
        assertTrue(HelpMenu.isHelp("/bukkit:help"));
        assertFalse(HelpMenu.isHelp("/helpop hi"), "another command");
        assertFalse(HelpMenu.isHelp("/party help"), "a word of another command");
        assertFalse(HelpMenu.isHelp("help"));
        assertEquals(1, HelpMenu.page("/help"));
        assertEquals(2, HelpMenu.page("/help 2"));
        assertEquals(1, HelpMenu.page("/help commands"));
    }

    @Test
    void theEssentialsTellHowToPlayLeaveComeBackAndReport() {
        StringBuilder all = new StringBuilder();
        for (ChatLine line : HelpMenu.essentials()) {
            all.append(line.json());
        }
        String help = all.toString();
        assertTrue(help.contains("\"value\":\"/play\""), help);
        assertTrue(help.contains("{\"action\":\"suggest_command\",\"value\":\"/l\"}"), "/l is not run on a click: it loses a duel");
        assertTrue(help.contains("\"value\":\"/rejoin\""), help);
        assertTrue(help.contains("{\"action\":\"suggest_command\",\"value\":\"/party invite \"}"), help);
        assertTrue(help.contains("\"value\":\"/report\""), help);
    }

    @Test
    void theLineAboveTheHotbarSaysWhereThePlayerStands() {
        assertTrue(ChatColor.stripColor(StatusBar.watching()).contains("/l to leave"));
        List<String> none = Collections.emptyList();
        // a game left with /l, unless the player queued for another one
        assertTrue(ChatColor.stripColor(StatusBar.inLobby(true, none, -1L, null, true)).contains("/rejoin"));
        assertTrue(ChatColor.stripColor(StatusBar.inLobby(true, Arrays.asList("Sumo"), 5_000L, null, false)).contains("Queue: Sumo"));
        String queue = ChatColor.stripColor(StatusBar.inLobby(false, Arrays.asList("Ranked Bedwars 1v1", "Sumo"), 42_000L,
                new int[] {1100, 1300}, false));
        assertTrue(queue.contains("Queue: Ranked Bedwars 1v1 +1"), queue);
        assertTrue(queue.contains("0:42"), queue);
        assertTrue(queue.contains("ELO 1100-1300"), queue);
        String unranked = ChatColor.stripColor(StatusBar.inLobby(false, Arrays.asList("Sumo"), 3_000L, null, false));
        assertFalse(unranked.contains("ELO"), unranked);
        assertTrue(ChatColor.stripColor(StatusBar.inLobby(false, none, -1L, null, true)).contains("compass"),
                "before the first game: how to play");
        assertNull(StatusBar.inLobby(false, none, -1L, null, false), "nothing to say");
    }

    @Test
    void theRangeIsTheEloGiveOrTakeTheGapAcceptedNeverBelowZero() {
        assertArrayEquals(new int[] {1100, 1300}, QueueController.range(1200, 100));
        assertArrayEquals(new int[] {0, 350}, QueueController.range(150, 200));
        assertEquals("Waiting: 0:42 (1100-1300)", ChatColor.stripColor(LobbyScoreboard.waitingLine(42_000L, new int[] {1100, 1300})));
        assertEquals("Waiting: 0:42", ChatColor.stripColor(LobbyScoreboard.waitingLine(42_000L, null)));
    }

    @Test
    void aPlayerLeavesTheQueueAfterFiveMinutesWithoutAMove() {
        assertFalse(QueueIdle.idle(0L, QueueIdle.IDLE_MILLIS - 1));
        assertTrue(QueueIdle.idle(0L, QueueIdle.IDLE_MILLIS));
        assertEquals(5 * 60_000L, QueueIdle.IDLE_MILLIS);
    }

    @Test
    void aReportLineOffersEachReasonAndOneToWrite() {
        String json = NetworkCommands.reportLine("Bob").json();
        assertTrue(json.contains("\"value\":\"/report Bob Cheating\""), json);
        assertTrue(json.contains("\"value\":\"/report Bob Teaming\""), json);
        assertTrue(json.contains("\"value\":\"/report Bob Chat\""), json);
        assertTrue(json.contains("{\"action\":\"suggest_command\",\"value\":\"/report Bob \"}"), json);
    }
}
