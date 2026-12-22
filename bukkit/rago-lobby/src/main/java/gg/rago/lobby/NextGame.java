package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * What comes after a game, as on Hypixel and Minemen: back in the lobby, [PLAY AGAIN] and the
 * Play again paper of the hotbar queue the same mode again, and after a 1v1 that is not ranked,
 * [REMATCH] challenges the same opponent to a
 * duel, and [REPLAY] shows the game again when it was recorded (/replay). A player with "Play
 * again" on in /settings is put back in the queue at once (not after leaving with /spawn). Two
 * players back from such a 1v1, both with "Auto rematch" on, play the rematch at once. Nothing
 * for a mode hidden from the selector (the events) or closed; in a party, only its leader queues.
 * Main thread only.
 */
final class NextGame {

    /** How long the first player back from a 1v1 waits for the other, both with Auto rematch on. */
    static final long REMATCH_WAIT_TICKS = 100L;
    /** Two players back within this long from a 1v1 between them: the same game (the wait, and a little more). */
    static final long SAME_GAME_MILLIS = 6_000L;

    private final RagoLobby lobby;
    /** The way back of the players from a 1v1 not ranked, for the auto rematch: kept {@link #SAME_GAME_MILLIS}. */
    private final Map<UUID, Back> back = new HashMap<>();

    NextGame(RagoLobby lobby) {
        this.lobby = lobby;
    }

    /** A player's way back from a 1v1: against whom, in which mode, left themselves or not, when, waiting for the rematch. */
    static final class Back {
        final UUID opponent;
        final String modeId;
        final boolean left;
        final long at;
        boolean waiting;

        Back(UUID opponent, String modeId, boolean left, long at) {
            this.opponent = opponent;
            this.modeId = modeId;
            this.left = left;
            this.at = at;
        }

        /** True if this is the way back of {@code player}'s opponent from the same 1v1 of this mode. */
        boolean sameGame(UUID player, String modeId, long now) {
            return opponent.equals(player) && this.modeId.equals(modeId) && now - at <= SAME_GAME_MILLIS;
        }
    }

    /**
     * The player is back in the lobby from a game of this mode, against these players (none in a
     * training); {@code left}: they left it themselves (/spawn), no queue on their own then.
     */
    void offer(Player player, String modeId, List<UUID> opponents, boolean left) {
        offer(player, modeId, opponents, left, true);
    }

    /** As {@link #offer(Player, String, List, boolean)}; {@code mayWait}: the player may wait for an auto rematch. */
    private void offer(Player player, String modeId, List<UUID> opponents, boolean left, boolean mayWait) {
        if (left && player.isOnline() && lobby.state().isInLobby(player) && lobby.queues().rejoinable(player)) {
            // a game of Bed Wars left with /l waits for them: back into it rather than another one
            offerRejoin(player);
            return;
        }
        ModeDisplay display = lobby.settings().display(modeId);
        if (display == null || display.hidden() || !player.isOnline() || !lobby.state().isInLobby(player)
                || !lobby.queues().isPlayable(modeId) || lobby.queues().queueOf(player) != null) {
            return;
        }
        GameMode mode = display.mode();
        PartyBook.Party party = lobby.parties().book().together(player.getUniqueId());
        boolean queues = party == null || party.isLeader(player.getUniqueId());
        String rematch = null;
        PlayerStats profile = lobby.profiles().of(player);
        if (!mode.ranked() && DuelRequests.isDuelMode(mode) && opponents.size() == 1) {
            Player opponent = Bukkit.getPlayer(opponents.get(0));
            if (opponent != null && opponent.isOnline()) {
                rematch = opponent.getName();
                if (autoRematch(player, profile, opponent, mode, left, party, mayWait)) {
                    return;
                }
            }
        }
        if (queues) {
            // the Play again paper in the hotbar, as the [PLAY AGAIN] line
            lobby.offerPlayAgain(player, mode.id());
        }
        if (queues && !left && profile != null && profile.autoRequeue()) {
            lobby.queues().join(player, mode);
            queues = false;
        }
        ReplayService replays = lobby.replayService();
        String replay = replays == null ? null : replays.recentOf(player.getUniqueId(), mode.id());
        String json = json(mode.id(), queues, ChatColor.stripColor(mode.name()), rematch, replay);
        if (json != null) {
            // clickable through the vanilla /tellraw, as the duel buttons: names are letters, digits and _
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + player.getName() + " " + json);
        }
    }

    /**
     * Auto rematch (/settings), both players with it on, neither in a party nor gone with /spawn:
     * the first one back from the 1v1 waits for the other (no line, no queue of their own) for
     * {@link #REMATCH_WAIT_TICKS}; the second one back starts the rematch. True if the player has
     * nothing more to be offered now: the rematch started, or they wait for it.
     */
    private boolean autoRematch(Player player, PlayerStats profile, Player opponent, GameMode mode, boolean left,
            PartyBook.Party party, boolean mayWait) {
        long now = System.currentTimeMillis();
        for (Iterator<Back> it = back.values().iterator(); it.hasNext(); ) {
            Back old = it.next();
            if (!old.waiting && now - old.at > SAME_GAME_MILLIS) {
                it.remove();
            }
        }
        UUID id = player.getUniqueId();
        Back theirs = back.get(opponent.getUniqueId());
        Back mine = new Back(opponent.getUniqueId(), mode.id(), left, now);
        back.put(id, mine);
        PlayerStats other = lobby.profiles().of(opponent);
        if (left || party != null || profile == null || !profile.autoRematch() || other == null || !other.autoRematch()
                || lobby.parties().book().together(opponent.getUniqueId()) != null) {
            return false;
        }
        if (theirs != null && theirs.sameGame(id, mode.id(), now)) {
            // back second: the rematch, if the first one waits for it and is still free
            if (theirs.waiting && lobby.queues().queueOf(opponent) == null && lobby.duels().rematch(opponent, player, mode)) {
                theirs.waiting = false;
                back.remove(id);
                back.remove(opponent.getUniqueId());
                return true;
            }
            return false;
        }
        if (!mayWait) {
            return false;
        }
        mine.waiting = true;
        player.sendMessage(ChatColor.GRAY + "Auto rematch: waiting for " + opponent.getName() + "...");
        lobby.getServer().getScheduler().runTaskLater(lobby, () -> {
            if (mine.waiting) {
                // no rematch (the other one is not back, or busy): what comes after a game, as usual
                mine.waiting = false;
                offer(player, mode.id(), java.util.Collections.singletonList(opponent.getUniqueId()), false, false);
            }
        }, REMATCH_WAIT_TICKS);
        return true;
    }

    /** The line of a player whose game goes on without them: [REJOIN], back into it (/rejoin). */
    void offerRejoin(Player player) {
        new ChatLine().text("Your game goes on without you. ", "gray")
                .button("[REJOIN]", "green", "/rejoin", "Back into your game").send(player);
    }

    /**
     * The JSON of the line for a game of the mode {@code modeId}: [PLAY AGAIN] when {@code playAgain},
     * [REMATCH] in the same mode when {@code rematch} (the opponent's name) is set; null with neither.
     */
    static String json(String modeId, boolean playAgain, String modeName, String rematch) {
        return json(modeId, playAgain, modeName, rematch, null);
    }

    /** The same, with [REPLAY] last when the game was recorded ({@code replay}: its code). */
    static String json(String modeId, boolean playAgain, String modeName, String rematch, String replay) {
        if (!playAgain && rematch == null && replay == null) {
            return null;
        }
        StringBuilder json = new StringBuilder("[\"\"");
        boolean first = true;
        if (playAgain) {
            json.append(',').append(button("[PLAY AGAIN]", "green", "/queue " + modeId, "Queue " + modeName + " again"));
            first = false;
        }
        if (rematch != null) {
            if (!first) {
                json.append(",{\"text\":\"   \"}");
            }
            json.append(',').append(button("[REMATCH]", "gold", "/duel " + rematch + " " + modeId,
                    "Challenge " + rematch + " to another " + modeName));
            first = false;
        }
        if (replay != null) {
            if (!first) {
                json.append(",{\"text\":\"   \"}");
            }
            json.append(',').append(button("[REPLAY]", "aqua", "/replay " + replay, "Watch this game again"));
        }
        return json.append(']').toString();
    }

    private static String button(String text, String colour, String command, String hover) {
        return "{\"text\":\"" + text + "\",\"color\":\"" + colour + "\",\"bold\":true,"
                + "\"clickEvent\":{\"action\":\"run_command\",\"value\":\"" + escape(command) + "\"},"
                + "\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"" + escape(hover) + "\"}}";
    }

    /** A JSON string's inside: quotes and backslashes escaped, control characters dropped. */
    static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c >= ' ') {
                out.append(c);
            }
        }
        return out.toString();
    }
}
