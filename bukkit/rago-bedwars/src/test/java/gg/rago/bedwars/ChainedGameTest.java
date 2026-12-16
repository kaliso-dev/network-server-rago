package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

/** The pieces of Chained that need no server: its sides, how a player moved, the grip, the drawing, the sidebar, the credit. */
class ChainedGameTest {

    @Test
    void aSideAloneStaysOneTeam() {
        List<List<String>> party = Collections.singletonList(Arrays.asList("a", "b"));
        List<List<String>> sides = ChainedGame.twoSides(party);
        assertEquals(2, sides.size(), "a party alone (/forcestart): its team, and an empty one, never the 1v2 of Bed Fight");
        assertEquals(Arrays.asList("a", "b"), sides.get(0));
        assertTrue(sides.get(1).isEmpty());
        List<List<String>> two = Arrays.asList(Arrays.asList("a", "b"), Arrays.asList("c", "d"));
        assertSame(two, ChainedGame.twoSides(two), "two sides: as they are");
    }

    @Test
    void howAPlayerMovedComesFromTheirLastPlaces() {
        double[][] places = {{0, 65, 0}, {0.2, 64.9, 0}, {0.4, 64.6, 0.1}};
        assertArrayEquals(new double[] {0.2, -0.2, 0.05}, ChainedGame.moved(places, 3), 1e-12, "over two ticks");
        assertArrayEquals(new double[] {0.2, -0.3, 0.1}, ChainedGame.moved(places, 2), 1e-12, "over the last tick");
        assertArrayEquals(new double[] {0, 0, 0}, ChainedGame.moved(places, 1), 0, "one place: not moving");
        ChainedGame.Track track = new ChainedGame.Track();
        track.measure(null, 0, 65, 0);
        track.measure(null, 0.3, 65, 0);
        assertArrayEquals(new double[] {0.3, 0, 0}, track.moved, 1e-12);
        track.measure(null, 0.6, 65, 0);
        assertArrayEquals(new double[] {0.3, 0, 0}, track.moved, 1e-12);
        track.measure(null, 40, 70, 0);
        assertEquals(1, track.known, "more than " + ChainedGame.TELEPORT + " blocks in a tick: a teleport, not a move");
        assertArrayEquals(new double[] {0, 0, 0}, track.moved, 0);
        assertTrue(ChainedGame.TELEPORT > 3.92, "faster than the fastest fall of 1.8");
        track.forget();
        assertEquals(0, track.known);
    }

    @Test
    void theMotionAPlayerHasIsTheClientsOwn() {
        assertArrayEquals(new double[] {0.2 * 0.91, (-0.5 - 0.08) * 0.98, 0.1 * 0.91},
                ChainedGame.motion(new double[] {0.2, -0.5, 0.1}, false), 1e-12, "in the air: air, gravity, drag");
        assertArrayEquals(new double[] {0.2 * 0.6 * 0.91, 0, 0.1 * 0.6 * 0.91},
                ChainedGame.motion(new double[] {0.2, 0, 0.1}, true), 1e-12, "on a block: the block's slipperiness");
    }

    @Test
    void theGripLastsItsSecondsButNeverUntilTheKickOfOneWhoFloats() {
        assertEquals(60, ChainedGame.mostGrip(3, false), 0, "3 s");
        assertEquals(ChainedGame.FLOAT_SAFE_TICKS, ChainedGame.mostGrip(4, false), 0, "flying off: less than the kick at 80 ticks");
        assertTrue(ChainedGame.FLOAT_SAFE_TICKS < 80);
        assertEquals(80, ChainedGame.mostGrip(4, true), 0, "flying on: no kick");
        assertEquals(0.3, ChainedGame.refill(60, 10), 1e-12, "whole again in 10 s");
        // the default: 3 s of grip, back in 10 s
        double grip = ChainedGame.mostGrip(3, false);
        int held = 0;
        while (grip > 0) {
            grip = Tether.grip(grip, 1, 60, 0.3);
            held++;
        }
        assertEquals(60, held, "one held: 3 s");
        grip = 60;
        held = 0;
        while (grip > 0) {
            grip = Tether.grip(grip, 2, 60, 0.3);
            held++;
        }
        assertEquals(30, held, "the middle of three holding both: half as long");
    }

    @Test
    void aSlackChainSags() {
        assertEquals(0, ChainedGame.sag(6, 6), 0, "taut: straight");
        assertEquals(0, ChainedGame.sag(6, 7), 0);
        assertEquals(3, ChainedGame.sag(6, 0), 0, "three blocks at most");
        assertEquals(Math.sqrt(20) / 2, ChainedGame.sag(6, 4), 1e-12);
        assertTrue(ChainedGame.sag(6, 5) < ChainedGame.sag(6, 4), "the closer, the deeper");
    }

    @Test
    void inAChainOfThreeTheMiddleIsTiedToBoth() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        List<UUID> chain = Arrays.asList(a, b, c);
        assertEquals(Collections.singletonList(b), ChainedGame.neighbours(chain, a));
        assertEquals(Arrays.asList(a, c), ChainedGame.neighbours(chain, b));
        assertEquals(Collections.singletonList(b), ChainedGame.neighbours(chain, c));
        assertTrue(ChainedGame.neighbours(chain, UUID.randomUUID()).isEmpty());
        assertTrue(ChainedGame.neighbours(Collections.singletonList(a), a).isEmpty(), "the last of a team: no chain");
        assertEquals(Collections.singletonList(c), ChainedGame.neighbours(new ArrayList<>(Arrays.asList(a, c)), a),
                "the middle respawning: the ends tied to each other");
    }

    @Test
    void theSidebarShowsEachLinkAndHowTautItIs() {
        assertEquals("3/6", ChatColor.stripColor(ChainedGame.linkText(3.2, 6, false)));
        assertTrue(ChainedGame.linkText(3.2, 6, false).startsWith(ChatColor.GREEN.toString()), "slack: green");
        assertTrue(ChainedGame.linkText(5.7, 6, false).startsWith(ChatColor.YELLOW.toString()), "taut: yellow");
        assertTrue(ChainedGame.linkText(3, 6, true).startsWith(ChatColor.RED.toString()), "loose: red");
        assertEquals("9/9", ChatColor.stripColor(ChainedGame.linkText(8.6, 9.2, false)), "tied again far: its own length");
    }

    @Test
    void aVoidDeathReadsAsDraggedOnlyAfterTheChainPulledAndNoHitSince() {
        long now = 1_000_000L;
        assertFalse(ChainedGame.dragged(0, 0, now), "never pulled");
        assertTrue(ChainedGame.dragged(now - 1000, now - 5000, now), "pulled after the last hit");
        assertFalse(ChainedGame.dragged(now - 1000, now - 500, now), "hit after: the hit's");
        assertFalse(ChainedGame.dragged(now - BedwarsGame.CREDIT_MS - 1, 0, now), "too long ago");
    }

    @Test
    void theChainNeverTakesTheKnockbackOfAHit() {
        assertEquals(3, ChainedGame.quiet(0), "no ping: the hit lands next tick, then two ticks of places");
        assertEquals(6, ChainedGame.quiet(3), "150 ms: three ticks more for the knockback to come back");
        assertTrue(ChainedGame.mayCorrect(10, 7, 2) && !ChainedGame.mayCorrect(10, 8, 2), "a speed once per round trip");
        assertTrue(ChainedGame.mayCorrect(10, 9, 0), "no ping: each tick");
        // a player in the air seen a round trip on: their own fall
        double[] at = {0, 65, 0};
        double[] motion = {0.1, 0, 0};
        ChainedGame.project(at, motion, 2);
        assertArrayEquals(new double[] {0.1 + 0.1 * 0.91, 65 - 0.08 * 0.98, 0}, at, 1e-12);
        assertArrayEquals(new double[] {0.1 * 0.91 * 0.91, ((-0.08 * 0.98) - 0.08) * 0.98, 0}, motion, 1e-12);
        assertTrue(ChainedGame.SAVE_TICKS < ChainedGame.mostGrip(1, false), "a save is possible with the least grip");
    }
}
