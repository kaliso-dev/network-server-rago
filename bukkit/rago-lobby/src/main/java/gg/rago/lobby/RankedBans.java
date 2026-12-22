package gg.rago.lobby;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * The ranked queues closed for a while to a player who left a ranked game they still played (a
 * forfeit: /spawn, Play again, leaving the server; in Bed Wars, not coming back in time to the game
 * that waited for them), as on the ranked servers: the game counts as
 * lost, and the queues of the ranked modes stay closed to them for file.abandon-classe-minutes
 * (5 by default, 0 for never). Only a game that moved the ELO: not a /duel, nor a party's private
 * game. In memory: a restart opens them again. Main thread only.
 */
final class RankedBans {

    /** The longest it can be set to. */
    static final int MAX_MINUTES = 60;
    /** How long a ranked game left while it waits for the player is remembered: longer than any game. */
    static final long AWAY_MILLIS = 2 * 60 * 60_000L;

    private final long millis;
    /** When the ranked queues open again for each player. */
    private final Map<UUID, Long> until = new HashMap<>();
    /**
     * The ranked game each player left while it plays on and may wait for them (off the server, or
     * /spawn in a game of Bed Wars): the lobby forgets that game at once, but their forfeit there, if
     * they do not come back in time, closes the ranked queues all the same.
     */
    private final Map<UUID, Away> away = new HashMap<>();

    RankedBans(int minutes) {
        this.millis = Math.max(0, Math.min(MAX_MINUTES, minutes)) * 60_000L;
    }

    /** The minutes without the ranked queues after a forfeit; 0: never closed. */
    int minutes() {
        return (int) (millis / 60_000L);
    }

    /** The player forfeited a ranked game now: the ranked queues are closed to them for the minutes. */
    void forfeited(UUID player, long now) {
        if (millis <= 0) {
            return;
        }
        until.put(player, now + millis);
        // the ones over go, so that the map never grows with players who left long ago
        Iterator<Long> ends = until.values().iterator();
        while (ends.hasNext()) {
            if (ends.next() <= now) {
                ends.remove();
            }
        }
    }

    /** The milliseconds before the player may join a ranked queue again; 0 if they may now. */
    long left(UUID player, long now) {
        Long end = until.get(player);
        if (end == null) {
            return 0;
        }
        if (end <= now) {
            until.remove(player);
            return 0;
        }
        return end - now;
    }

    /**
     * The player left a ranked game of this mode they still played, which goes on and may wait for
     * them: if they forfeit it later ({@link #forfeitedAway}), it counts as when one leaves a game.
     */
    void awayFrom(UUID player, String modeId, long now) {
        if (millis <= 0) {
            return;
        }
        away.put(player, new Away(modeId, now));
        // the old ones go, so that the map never grows with games over long ago
        Iterator<Away> all = away.values().iterator();
        while (all.hasNext()) {
            if (now - all.next().since >= AWAY_MILLIS) {
                all.remove();
            }
        }
    }

    /**
     * True, once, if the player left a ranked game of this mode that waited for them ({@link #awayFrom})
     * and now puts them out of it: their forfeit counts, though the lobby forgot the game.
     */
    boolean forfeitedAway(UUID player, String modeId, long now) {
        Away left = away.get(player);
        if (left == null || !left.modeId.equals(modeId)) {
            return false;
        }
        away.remove(player);
        return now - left.since < AWAY_MILLIS;
    }

    /** In a game of this mode again (the one they left, or a new one): none of it waits for them any more. */
    void cameBack(UUID player, String modeId) {
        Away left = away.get(player);
        if (left != null && left.modeId.equals(modeId)) {
            away.remove(player);
        }
    }

    /** "4:32", rounded up: the time before the ranked queues open again. */
    static String clock(long millis) {
        long seconds = (Math.max(0, millis) + 999) / 1000;
        return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** A ranked game left while it waits for the player: its mode, and since when. */
    private static final class Away {
        final String modeId;
        final long since;

        Away(String modeId, long since) {
            this.modeId = modeId;
            this.since = since;
        }
    }
}
