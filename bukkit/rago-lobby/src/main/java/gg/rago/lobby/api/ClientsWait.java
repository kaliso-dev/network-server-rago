package gg.rago.lobby.api;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;

/**
 * The start of a game played by several waits until every player's client is at its start. A
 * client far behind on what the server sends it (a slow connection, still taking the data of the
 * maps it saw before) shows the lobby for seconds while the server already has the player at their
 * start, kept still there: a game that counted down then was played without them (on 13/12, a
 * player of a party was in the game for the others, in the lobby on their screen, and won when the
 * others left). The games count down once everyone is there (see
 * {@link LobbyService#teleportTaken}); past {@link #TIMEOUT_MS}, the game is called off, nobody
 * wins or loses. Main thread only.
 */
public final class ClientsWait {

    /** How long a game waits for the clients of its players, at most. */
    public static final long TIMEOUT_MS = 60_000L;
    /** How long the clients may take before those there are told whom they wait for. */
    public static final long FIRST_TELL_MS = 1_500L;
    /** How often each one there is told again whom they wait for. */
    public static final long TELL_EVERY_MS = 5_000L;

    private final long since;
    private final Set<UUID> there = new HashSet<>();
    /** When each player there was last told whom they wait for. */
    private final Map<UUID, Long> toldAt = new HashMap<>();

    /** A wait starting now (System.currentTimeMillis()), just after the players were placed. */
    public ClientsWait(long now) {
        since = now;
    }

    /** This player's client is at its start: no longer waited for. */
    public void there(UUID player) {
        there.add(player);
    }

    /** True once this player's client was seen at its start. */
    public boolean isThere(UUID player) {
        return there.contains(player);
    }

    /** Of these players (those still in the game), the ones whose client is not there yet, in order. */
    public List<UUID> missing(Collection<UUID> players) {
        List<UUID> missing = new ArrayList<>();
        for (UUID player : players) {
            if (!there.contains(player)) {
                missing.add(player);
            }
        }
        return missing;
    }

    /** How long the game has waited, in milliseconds. */
    public long waited(long now) {
        return now - since;
    }

    /** True once the game has waited too long: it is called off. */
    public boolean overdue(long now) {
        return now - since >= TIMEOUT_MS;
    }

    /** The whole seconds left before the game is called off (0 at the end). */
    public int secondsLeft(long now) {
        long left = TIMEOUT_MS - (now - since);
        return left <= 0 ? 0 : (int) ((left + 999) / 1000);
    }

    /**
     * True if this player, there, is to be told now whom they wait for: once a client is late
     * ({@link #FIRST_TELL_MS}), at once (or as soon as they are there), then every
     * {@link #TELL_EVERY_MS}. A client in time is never mentioned; nor is one who is not there.
     */
    public boolean tellNow(UUID player, long now) {
        if (now - since < FIRST_TELL_MS || !there.contains(player)) {
            return false;
        }
        Long told = toldAt.get(player);
        if (told != null && now - told < TELL_EVERY_MS) {
            return false;
        }
        toldAt.put(player, now);
        return true;
    }

    /** "A", "A and B", "A, B and C". */
    public static String names(List<String> names) {
        if (names.isEmpty()) {
            return "";
        }
        if (names.size() == 1) {
            return names.get(0);
        }
        return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
    }

    /** What those there read while they wait. */
    public static String waitingLine(List<String> names, int secondsLeft) {
        return ChatColor.YELLOW + "Waiting for " + ChatColor.WHITE + names(names) + ChatColor.YELLOW
                + " to load the map..." + ChatColor.GRAY + " (the game is called off in " + secondsLeft + " s)";
    }

    /** What everyone reads when the clients of these players never came. */
    public static String tooSlowLine(List<String> names) {
        return ChatColor.RED + "Game called off: " + names(names)
                + " could not load the map in time (connection too slow). Nobody wins or loses.";
    }

    /** What everyone reads when a player left while the game waited. */
    public static String leftLine(String name) {
        return ChatColor.RED + "Game called off: " + name + " left before the start. Nobody wins or loses.";
    }
}
