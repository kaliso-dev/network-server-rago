package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * The line above the hotbar (the action bar), each second, so that a player always knows where they
 * stand: watching a game, how to leave it; in the lobby, their queue (its time, and the ELO they may
 * meet in a ranked one), else the game they left that waits for them (/rejoin), else, before their
 * first game, how to play. Nothing anywhere else: the games have their own lines.
 */
final class StatusBar {

    private static final String BAR = ChatColor.DARK_GRAY + "  |  ";

    private final RagoLobby lobby;
    /** The players shown a line last second: cleared at once when there is none any more. */
    private Set<UUID> showing = new HashSet<>();

    StatusBar(RagoLobby lobby) {
        this.lobby = lobby;
    }

    void tick() {
        long now = System.currentTimeMillis();
        Set<UUID> shown = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            String line = line(player, now);
            if (line != null) {
                ActionBar.send(player, line);
                shown.add(player.getUniqueId());
            } else if (showing.contains(player.getUniqueId())) {
                ActionBar.send(player, "");
            }
        }
        showing = shown;
    }

    private String line(Player player, long now) {
        LobbyState state = lobby.state();
        if (state.isWatching(player.getUniqueId())) {
            return watching();
        }
        if (!state.isInLobby(player)) {
            return null;
        }
        QueueController queues = lobby.queues();
        List<GameMode> waiting = queues.queuesOf(player);
        List<String> names = new ArrayList<>();
        for (GameMode mode : waiting) {
            names.add(ChatColor.stripColor(mode.name()));
        }
        PlayerStats profile = lobby.profiles().of(player);
        return inLobby(queues.rejoinable(player), names, queues.waited(player, now), queues.range(player, now),
                profile != null && profile.games() == 0);
    }

    /** The line of a player watching a game (/spectate). */
    static String watching() {
        return ChatColor.GRAY + "Spectating" + BAR + ChatColor.WHITE + "/l" + ChatColor.GRAY + " to leave";
    }

    /**
     * The line of a player in the lobby: their queues (names, the first one's waiting time and ELO
     * range, null out of a ranked queue), else a game that waits for them ({@code rejoinable}), else,
     * for a player who never played ({@code firstGame}), how to play; null for none.
     */
    static String inLobby(boolean rejoinable, List<String> queues, long waitedMillis, int[] range, boolean firstGame) {
        if (queues.isEmpty() && rejoinable) {
            return ChatColor.GREEN + "Your game goes on without you" + BAR + ChatColor.WHITE + "/rejoin"
                    + ChatColor.GREEN + " to go back";
        }
        if (!queues.isEmpty()) {
            String line = ChatColor.WHITE + "Queue: " + ChatColor.GREEN + queues.get(0)
                    + (queues.size() > 1 ? ChatColor.GRAY + " +" + (queues.size() - 1) : "")
                    + BAR + ChatColor.WHITE + LobbyScoreboard.clock(Math.max(0L, waitedMillis));
            if (range != null) {
                line += BAR + ChatColor.GRAY + "ELO " + ChatColor.WHITE + range[0] + "-" + range[1];
            }
            return line;
        }
        if (firstGame) {
            return ChatColor.YELLOW + "Right click the " + ChatColor.GREEN + "compass" + ChatColor.YELLOW + " to play"
                    + BAR + ChatColor.YELLOW + "Lost? " + ChatColor.WHITE + "/help";
        }
        return null;
    }
}
