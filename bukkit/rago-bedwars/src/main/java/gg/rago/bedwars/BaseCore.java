package gg.rago.bedwars;

import org.bukkit.ChatColor;

/**
 * The Core of a team in Protect Our Base ({@link ProtectOurBaseGame}): its points, which each blow of
 * an enemy that breaks it takes one of, the Core Plating and the Core Mending its team bought at the
 * Architect ({@link Fortifications}), the Core Decay of the end of a game. Without a server: the game
 * tells it the time.
 */
final class BaseCore {

    /** The tiers of Core Plating a team can buy. */
    static final int MAX_PLATING = 2;
    static final String HEART = "❤";

    private int points;
    private int most;
    private int plating;
    private boolean mending;
    private boolean decaying;
    /** When an enemy last hit it, and when it last mended a point (ms); Long.MIN_VALUE: never. */
    private long lastHit = Long.MIN_VALUE;
    private long lastMend = Long.MIN_VALUE;
    /** When its team was last told it is under attack. */
    private long lastAlert = Long.MIN_VALUE;

    BaseCore(int points) {
        if (points < 1) {
            throw new IllegalArgumentException("a Core has a point at least");
        }
        this.points = points;
        this.most = points;
    }

    int points() {
        return points;
    }

    int most() {
        return most;
    }

    int plating() {
        return plating;
    }

    boolean mending() {
        return mending;
    }

    boolean decaying() {
        return decaying;
    }

    boolean standing() {
        return points > 0;
    }

    /** An enemy broke it once: a point less. The points left. */
    int hit(long now) {
        if (points > 0) {
            points--;
        }
        lastHit = now;
        return points;
    }

    /** True if a tier of Core Plating may still be bought (the Core standing). */
    boolean canPlate() {
        return standing() && plating < MAX_PLATING;
    }

    /** A tier of Core Plating: so many points more, now and at most. */
    void plate(int added) {
        if (!canPlate()) {
            throw new IllegalStateException("no more Core Plating");
        }
        plating++;
        most += added;
        points += added;
    }

    /** True if Core Mending may be bought: once, the Core standing, before the Core Decay. */
    boolean canMend() {
        return standing() && !mending && !decaying;
    }

    void startMending(long now) {
        mending = true;
        lastMend = now;
    }

    /**
     * Each second: with Core Mending, before the Core Decay, a point back (up to its most) every
     * everyMs since the last one (or since it was bought), never within quietMs of an enemy's blow.
     * True if it mended one.
     */
    boolean mend(long now, long quietMs, long everyMs) {
        if (!mending || decaying || !standing() || points >= most) {
            return false;
        }
        if (lastHit != Long.MIN_VALUE && now - lastHit < quietMs || now - lastMend < everyMs) {
            return false;
        }
        points++;
        lastMend = now;
        return true;
    }

    /** The Core Decay has started: no more mending. */
    void startDecay() {
        decaying = true;
    }

    /** A tick of the Core Decay: a point less. The points left. */
    int decay() {
        decaying = true;
        if (points > 0) {
            points--;
        }
        return points;
    }

    /** The Core is gone (broken, or every Core at the collapse). */
    void destroy() {
        points = 0;
    }

    /** True if its team is told now that it is under attack: not more often than every cooldownMs. */
    boolean alert(long now, long cooldownMs) {
        if (lastAlert != Long.MIN_VALUE && now - lastAlert < cooldownMs) {
            return false;
        }
        lastAlert = now;
        return true;
    }

    /** Its points as the sidebar shows them: "❤ 3/5", red when low. */
    String hearts() {
        ChatColor colour = points * 3 <= most ? ChatColor.RED : points * 3 <= most * 2 ? ChatColor.YELLOW : ChatColor.GREEN;
        return ChatColor.RED + HEART + " " + colour + points + ChatColor.GRAY + "/" + most;
    }
}
