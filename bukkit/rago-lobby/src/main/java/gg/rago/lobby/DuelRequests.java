package gg.rago.lobby;

import gg.rago.game.GameMode;
import gg.rago.game.MatchProposal;
import gg.rago.game.QueueEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * /duel: a player challenges a friend in the lobby to a 1v1 mode, without the queue. The friend has
 * a minute to accept with /duel accepter. Main thread only.
 */
final class DuelRequests {

    static final long EXPIRY_MS = 60_000;

    private static final class Request {
        final String modeId;
        final long expiresAt;

        Request(String modeId, long expiresAt) {
            this.modeId = modeId;
            this.expiresAt = expiresAt;
        }
    }

    /** The id of a ranked twin: ranked- and the id of its mode of Solo. */
    private static final String RANKED_PREFIX = "ranked-";

    private final LobbySettings settings;
    private final LobbyState state;
    private final QueueController queues;
    /** Target, then challenger, then the request. */
    private final Map<UUID, Map<UUID, Request>> pending = new HashMap<>();
    /** Whether a player may challenge another (their settings): yes to everyone by default. */
    private java.util.function.BiPredicate<Player, Player> gate = (from, to) -> true;

    private java.util.function.Predicate<UUID> frozen = id -> false;

    /** Who may challenge whom: the gate tells the challenger why not. */
    void setGate(java.util.function.BiPredicate<Player, Player> gate) {
        this.gate = gate;
    }

    /** The players frozen by the staff: no duel for them, sent or accepted. */
    void setFrozen(java.util.function.Predicate<UUID> frozen) {
        this.frozen = frozen;
    }

    DuelRequests(LobbySettings settings, LobbyState state, QueueController queues) {
        this.settings = settings;
        this.state = state;
        this.queues = queues;
    }

    /** The modes one can duel in: two teams of one, in the order of config.yml. */
    List<ModeDisplay> duelModes() {
        List<ModeDisplay> modes = new ArrayList<>();
        for (ModeDisplay display : settings.modes()) {
            if (isDuelMode(display.mode()) && !display.hidden() && !isRankedTwin(display.mode())) {
                modes.add(display);
            }
        }
        return modes;
    }

    /**
     * A ranked duel that is a mode of Solo played for ELO (plan 3.7: ranked-sumo for the sumo,
     * ranked-boxing for the boxing...). A /duel is never ranked, so it would be the same duel as
     * its mode of Solo, which the list already has: it is left out. Ranked Bedwars 1v1 has no such
     * mode of Solo and stays.
     */
    private boolean isRankedTwin(GameMode mode) {
        if (!mode.ranked() || !mode.id().startsWith(RANKED_PREFIX)) {
            return false;
        }
        GameMode solo = settings.catalog().get(mode.id().substring(RANKED_PREFIX.length()));
        return solo != null && !solo.ranked() && isDuelMode(solo);
    }

    static boolean isDuelMode(GameMode mode) {
        return mode.teams() == 2 && mode.playersPerTeam() == 1;
    }

    /** Checks both players can duel; tells the challenger why not. */
    boolean canChallenge(Player challenger, Player target) {
        return canPlay(challenger, target) && gate.test(challenger, target);
    }

    /** Checks both players can play a duel now; tells the first why not. */
    private boolean canPlay(Player challenger, Player target) {
        if (target == null) {
            challenger.sendMessage(ChatColor.RED + "That player is not online.");
            return false;
        }
        if (target.equals(challenger)) {
            challenger.sendMessage(ChatColor.RED + "You cannot duel yourself.");
            return false;
        }
        if (RagoBots.isBot(target)) {
            // it plays in a party only, never by a duel request
            challenger.sendMessage(ChatColor.GRAY + BotSettings.NAME + " plays with your party: " + ChatColor.WHITE
                    + "/p invite " + BotSettings.NAME + ChatColor.GRAY + ", then pick its mode as the leader.");
            return false;
        }
        if (!state.isInLobby(challenger) || state.isInGame(challenger)) {
            challenger.sendMessage(ChatColor.RED + "Go back to the lobby (/spawn) to start a duel.");
            return false;
        }
        if (!state.isInLobby(target) || state.isInGame(target)) {
            challenger.sendMessage(ChatColor.RED + target.getName() + " is already in a game.");
            return false;
        }
        if (frozen.test(challenger.getUniqueId()) || frozen.test(target.getUniqueId())) {
            challenger.sendMessage(ChatColor.RED + "No duel with a player frozen by the staff.");
            return false;
        }
        return true;
    }

    void challenge(Player challenger, Player target, GameMode mode) {
        if (!canChallenge(challenger, target)) {
            return;
        }
        if (!isDuelMode(mode)) {
            challenger.sendMessage(ChatColor.RED + "Duels are 1v1 only.");
            return;
        }
        if (!queues.isPlayable(mode.id())) {
            challenger.sendMessage(ChatColor.GRAY + mode.name() + ChatColor.GRAY + " is coming soon.");
            return;
        }
        Map<UUID, Request> forTarget = pending.get(target.getUniqueId());
        if (forTarget == null) {
            forTarget = new HashMap<>();
            pending.put(target.getUniqueId(), forTarget);
        }
        forTarget.put(challenger.getUniqueId(), new Request(mode.id(), System.currentTimeMillis() + EXPIRY_MS));
        challenger.sendMessage(ChatColor.GREEN + "Duel request sent to " + target.getName() + " in " + mode.name()
                + ChatColor.GREEN + ". They have one minute to accept." + (mode.ranked()
                ? ChatColor.GRAY + " A duel never changes the ranked ELO." : ""));
        target.sendMessage(Brand.ACCENT + challenger.getName() + " challenges you to " + mode.name() + Brand.ACCENT
                + "! Click to answer (or /duel accept " + challenger.getName() + "):");
        // Clickable buttons through the vanilla /tellraw: the chat component API (bungeecord-chat)
        // is not on our compile classpath. Player names are letters, digits and _ only.
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + target.getName() + " " + buttons(challenger.getName()));
    }

    /** The JSON of the [Accept] [Deny] line for a challenge from this player. */
    static String buttons(String challenger) {
        return "[\"\","
                + button("[Accept]", "green", "/duel accept " + challenger, "Start the duel")
                + ",{\"text\":\"   \"},"
                + button("[Deny]", "red", "/duel deny " + challenger, "Deny the duel")
                + "]";
    }

    private static String button(String text, String colour, String command, String hover) {
        return "{\"text\":\"" + text + "\",\"color\":\"" + colour + "\",\"bold\":true,"
                + "\"clickEvent\":{\"action\":\"run_command\",\"value\":\"" + command + "\"},"
                + "\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"" + hover + "\"}}";
    }

    void accept(Player target, String challengerName) {
        Player challenger = Bukkit.getPlayerExact(challengerName);
        Request request = take(target, challenger);
        if (request == null) {
            target.sendMessage(ChatColor.RED + "No pending duel request from " + challengerName + ".");
            return;
        }
        if (!canPlay(target, challenger)) {
            return;
        }
        GameMode mode = settings.catalog().get(request.modeId);
        if (mode == null || !queues.isPlayable(mode.id())) {
            target.sendMessage(ChatColor.GRAY + "This mode is not open any more.");
            return;
        }
        long now = System.currentTimeMillis();
        List<List<QueueEntry>> teams = Arrays.asList(
                Collections.singletonList(new QueueEntry(challenger.getUniqueId(), settings.defaultRating(), now)),
                Collections.singletonList(new QueueEntry(target.getUniqueId(), settings.defaultRating(), now)));
        if (queues.startDirect(new MatchProposal(mode, teams), false)) {
            pending.remove(challenger.getUniqueId());
        }
    }

    /**
     * The rematch of two players back from a 1v1 not ranked, both with Auto rematch on (/settings):
     * it starts at once, as a duel accepted. False, and nothing said, if one of them cannot play it
     * now (not in the lobby, frozen) or the mode is not open any more.
     */
    boolean rematch(Player first, Player second, GameMode mode) {
        if (mode == null || mode.ranked() || !isDuelMode(mode) || !queues.isPlayable(mode.id())
                || !free(first) || !free(second) || first.equals(second)) {
            return false;
        }
        long now = System.currentTimeMillis();
        List<List<QueueEntry>> teams = Arrays.asList(
                Collections.singletonList(new QueueEntry(first.getUniqueId(), settings.defaultRating(), now)),
                Collections.singletonList(new QueueEntry(second.getUniqueId(), settings.defaultRating(), now)));
        if (!queues.startDirect(new MatchProposal(mode, teams), false)) {
            return false;
        }
        String text = Brand.ACCENT + "Auto rematch! " + ChatColor.GRAY + "You both have it on (/settings).";
        first.sendMessage(text);
        second.sendMessage(text);
        return true;
    }

    /** Online, in the lobby, not in a game and not frozen: free for a rematch. */
    private boolean free(Player player) {
        return player != null && player.isOnline() && state.isInLobby(player) && !state.isInGame(player)
                && !frozen.test(player.getUniqueId());
    }

    void refuse(Player target, String challengerName) {
        Player challenger = Bukkit.getPlayerExact(challengerName);
        if (take(target, challenger) == null) {
            target.sendMessage(ChatColor.RED + "No pending duel request from " + challengerName + ".");
            return;
        }
        target.sendMessage(ChatColor.GRAY + "Duel request denied.");
        challenger.sendMessage(ChatColor.RED + target.getName() + " denied your duel request.");
    }

    /** Removes and returns a live request of challenger to target, or null. */
    private Request take(Player target, Player challenger) {
        if (challenger == null) {
            return null;
        }
        Map<UUID, Request> forTarget = pending.get(target.getUniqueId());
        Request request = forTarget == null ? null : forTarget.remove(challenger.getUniqueId());
        if (forTarget != null && forTarget.isEmpty()) {
            pending.remove(target.getUniqueId());
        }
        return request == null || request.expiresAt < System.currentTimeMillis() ? null : request;
    }

    /** A player left: their requests go. */
    void forget(UUID player) {
        pending.remove(player);
        for (Map<UUID, Request> forTarget : pending.values()) {
            forTarget.remove(player);
        }
    }
}
