package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The chain of Chained without a server: slack within its length, an anchor that holds, a fall shared
 * between two free players, the vanilla leash's pull and never more, the chain over an edge, and two
 * players tied over the void, tick after tick, as the client moves them.
 */
class TetherTest {

    private static final double ROPE = 6;

    private static Tether.End free(double x, double y, double z, double vx, double vy, double vz, boolean grounded) {
        return new Tether.End(x, y, z, vx, vy, vz, false, grounded);
    }

    private static Tether.End anchor(double x, double y, double z, double vx, double vy, double vz) {
        return new Tether.End(x, y, z, vx, vy, vz, true, true);
    }

    @Test
    void theValuesAreThoseOfTheVanillaLeash() {
        assertEquals(6.0, Tether.LEASH_FROM, "EntityCreature, 1.8.8: pulls past 6 blocks");
        assertEquals(0.4, Tether.LEASH_PULL, "dir * |dir| * 0.4 a tick");
        assertEquals(10.0, Tether.LEASH_SNAP, "breaks past 10 blocks");
        assertEquals(4.0, Tether.STRETCH, 0);
        assertTrue(new Tether.End(0, 0, 0, 0, 0, 0, true, false).grounded, "an anchor stands on a block");
    }

    @Test
    void aSlackChainDoesNothing() {
        Tether.End a = free(0, 65, 0, 0, 0, 0, true);
        Tether.End b = free(3, 65, 4, 0.5, 0, 0.5, true);
        assertFalse(Tether.hold(a, b, ROPE, Tether.LEASH_PULL), "5 blocks apart, a chain of 6: slack");
        assertFalse(a.moved() || b.moved(), "no packet");
        Tether.End c = free(0, 65, 6, 0, 0, 0.3, false);
        assertFalse(Tether.hold(a, c, ROPE, Tether.LEASH_PULL), "6 blocks apart: at its length, not past it");
        assertFalse(c.moved());
    }

    @Test
    void anAnchorHoldsTheOneWhoFallsAndIsNotMoved() {
        Tether.End a = anchor(0, 65, 0, 0, 0, 0);
        Tether.End b = free(0, 58.9, 0, 0, -0.5, 0, false);
        assertTrue(Tether.holds(a, b, ROPE), "an anchor, the other in the air at the chain's length");
        assertTrue(Tether.hold(a, b, ROPE, Tether.LEASH_PULL));
        assertFalse(a.moved(), "the anchor does not move");
        double[] v = b.velocity();
        assertEquals(0, v[0], 1e-12);
        assertEquals(0.1, v[1], 1e-12, "the fall stopped, then pulled back to the chain's length in a tick, no more");
        assertEquals(0, v[2], 1e-12);
        // an anchor who walks back reels the other in at their own speed, with the leash's pull
        Tether.End walker = anchor(0, 65, 0, -0.2, 0, 0);
        Tether.End reeled = free(6.5, 65, 0, 0, 0, 0, true);
        Tether.hold(walker, reeled, ROPE, Tether.LEASH_PULL);
        assertFalse(walker.moved());
        assertEquals(-0.2 - Tether.LEASH_PULL, reeled.velocity()[0], 1e-12, "the anchor's speed, then the leash's pull");
    }

    @Test
    void twoFreePlayersShareTheFallAndItsMomentum() {
        Tether.End a = free(0, 65, 0, 0, 0, 0, false);
        Tether.End b = free(0, 58, 0, 0, -1, 0, false);
        Tether.hold(a, b, ROPE, Tether.LEASH_PULL);
        double va = a.velocity()[1];
        double vb = b.velocity()[1];
        assertEquals(-1, va + vb, 1e-12, "the momentum of two bodies of the same weight: kept");
        assertEquals(-0.5 - Tether.LEASH_PULL / 2, va, 1e-12, "half the fall, then half the leash's pull");
        assertEquals(-0.5 + Tether.LEASH_PULL / 2, vb, 1e-12);
    }

    @Test
    void thePullIsTheLeashsAndNeverThrowsPastTheChain() {
        for (int i = 0; i < 64; i++) {
            double angle = i * Math.PI / 32;
            double pitch = (i % 7 - 3) * 0.4;
            double ux = Math.cos(pitch) * Math.cos(angle);
            double uy = Math.sin(pitch);
            double uz = Math.cos(pitch) * Math.sin(angle);
            Tether.End a = free(0, 65, 0, 0, 0, 0, false);
            Tether.End b = free(8 * ux, 65 + 8 * uy, 8 * uz, 0, 0, 0, false);
            Tether.pull(a, b, ROPE, Tether.LEASH_PULL);
            double[] va = a.velocity();
            double[] vb = b.velocity();
            for (int axis = 0; axis < 3; axis++) {
                assertTrue(Math.abs(vb[axis]) <= Tether.LEASH_PULL / 2 + 1e-12, "half the leash's pull at most on each axis");
                assertEquals(0, va[axis] + vb[axis], 1e-12, "as much on each end");
            }
            // just past the chain: no more than back to its length
            Tether.End c = free(0, 65, 0, 0, 0, 0, false);
            Tether.End d = free(6.05 * ux, 65 + 6.05 * uy, 6.05 * uz, 0, 0, 0, false);
            Tether.pull(c, d, ROPE, Tether.LEASH_PULL);
            double closing = (d.velocity()[0] - c.velocity()[0]) * ux + (d.velocity()[1] - c.velocity()[1]) * uy
                    + (d.velocity()[2] - c.velocity()[2]) * uz;
            assertTrue(closing >= -0.05 - 1e-9, "back to 6 blocks, never closer: " + closing);
        }
        Tether.End a = free(0, 65, 0, 0, 0, 0, false);
        Tether.End b = free(8, 65, 0, 0, 0, 0, false);
        Tether.pull(a, b, ROPE, 0);
        assertFalse(a.moved() || b.moved(), "traction 0: the chain only stops them");
    }

    @Test
    void aFreePlayerOnTheGroundIsDraggedToTheEdgeNotHeld() {
        Tether.End a = free(0, 65, 0, 0, 0, 0, true);
        Tether.End b = free(2, 59, 0, 0, -0.5, 0, false);
        Tether.hold(a, b, ROPE, Tether.LEASH_PULL);
        double[] va = a.velocity();
        assertEquals(0, va[1], 1e-12, "along the ground");
        assertEquals(0, va[2], 1e-12);
        assertTrue(va[0] > 0.2, "towards the edge the other hangs from: " + va[0]);
        assertFalse(Tether.holds(a, b, ROPE), "only an anchor holds");
        assertTrue(b.velocity()[1] > -0.5 && b.velocity()[1] < 0, "the fall slowed, not stopped");
        // straight under them: the block holds them, the other keeps half the chain
        Tether.End over = free(0, 65, 0, 0, 0, 0, true);
        Tether.End under = free(0, 58, 0, 0, -0.5, 0, false);
        Tether.stop(over, under, ROPE);
        assertFalse(over.moved());
        assertEquals(-0.25, under.velocity()[1], 1e-12);
    }

    @Test
    void aLinkFarPastItsLengthIsTiedAgainThenShortens() {
        assertEquals(6, Tether.length(6, 5, 6), 0, "never shorter than the chain");
        assertEquals(7, Tether.length(9, 7, 6), 0, "shorter as they come together");
        assertEquals(6, Tether.length(6, 9, 6), 0, "within the leash's stretch: pulled, not tied again");
        assertEquals(10.5, Tether.length(6, 10.5, 6), 0, "past it (a respawn, a teleport): tied again where they are");
        assertEquals(10.5, Tether.length(10.5, 12, 6), 0);
    }

    @Test
    void theSharesOfAnAnchorAndAFreeEnd() {
        Tether.End a = anchor(0, 65, 0, 0, 0, 0);
        Tether.End b = free(0, 65, 7, 0, 0, 0, true);
        Tether.End c = anchor(0, 65, 7, 0, 0, 0);
        assertEquals(0, Tether.share(a, b), 0, "an anchor is not moved by a free end");
        assertEquals(1, Tether.share(b, a), 0, "a free end takes all of it");
        assertEquals(0.5, Tether.share(a, c), 0, "two anchors: half each");
        assertEquals(0.5, Tether.share(b, free(0, 0, 0, 0, 0, 0, false)), 0);
        assertFalse(Tether.holds(a, b, ROPE), "on the ground: not held");
        assertFalse(Tether.holds(a, free(0, 65, 5, 0, 0, 0, false), ROPE), "slack: not held");
        assertTrue(Tether.holds(a, free(0, 65, 5.6, 0, 0, 0, false), ROPE), "within half a block of taut: held");
        assertFalse(Tether.holds(b, free(0, 65, 14, 0, 0, 0, false), ROPE), "only an anchor holds");
    }

    @Test
    void theGripRunsOutWhileItHoldsAndComesBack() {
        assertEquals(59, Tether.grip(60, 1, 60, 0.3), 1e-12, "a tick of grip a tick");
        assertEquals(58, Tether.grip(60, 2, 60, 0.3), 1e-12, "two held (the middle of three): twice as fast");
        assertEquals(0, Tether.grip(0.5, 1, 60, 0.3), 1e-12);
        assertEquals(59.3, Tether.grip(59, 0, 60, 0.3), 1e-12, "back a little each tick");
        assertEquals(60, Tether.grip(59.9, 0, 60, 0.3), 1e-12, "up to whole");
    }

    /**
     * An anchor on the edge, their partner stepping off over the void: the client moves the partner
     * (its own motion, gravity and air), the server measures where they are and sends what the chain
     * gives as the game does (the partner taken a round trip on, a speed once per round trip, the pull
     * over the round trip), its packets late by the round trip. The partner ends hanging at the
     * chain's length, never thrown; with a round trip a tick off from the one the server reckons, the
     * chain still holds them close to its length.
     */
    @Test
    void aPartnerHeldOverTheVoidHangsAtTheChainsLengthEvenWithLag() {
        for (int lag = 0; lag <= 4; lag++) {
            double[] end = hang(lag, lag);
            assertTrue(Math.abs(end[0] - ROPE) < 0.5, "lag " + lag + ": hanging at the chain's length, " + end[0]);
            assertTrue(end[1] < 65 - 4, "lag " + lag + ": under the anchor, " + end[1]);
            assertTrue(end[2] < ROPE + 2, "lag " + lag + ": never far past it, " + end[2]);
            assertTrue(end[3] > ROPE - 0.5, "lag " + lag + ": no bounce, " + end[3]);
            assertTrue(end[4] < 1.5, "lag " + lag + ": never thrown, " + end[4]);
        }
        for (int lag = 1; lag <= 3; lag++) {
            for (int reckoned : new int[] {lag - 1, lag + 1}) {
                double[] end = hang(lag, reckoned);
                String what = "lag " + lag + " reckoned " + reckoned;
                assertTrue(end[2] < ROPE + 1.5, what + ": never far past it, " + end[2]);
                assertTrue(end[3] > ROPE - 1.5, what + ": a small bounce at most, " + end[3]);
                assertTrue(end[4] < 1.5, what + ": never thrown, " + end[4]);
            }
        }
        assertEquals(0, ChainedGame.ahead(-1), "no ping known: none");
        assertEquals(2, ChainedGame.ahead(90));
        assertEquals(ChainedGame.MOST_AHEAD, ChainedGame.ahead(5000));
    }

    /**
     * 300 ticks of a partner held over the void, the server's packets landing lag ticks late, the
     * server reckoning a round trip of reckoned ticks: the distance at the end, the height at the end,
     * the farthest after the first catch, the nearest once settled, the fastest the partner went.
     */
    private static double[] hang(int lag, int reckoned) {
        double[] pos = {0.5, 65, 0.5};
        double[] v = {0.3, 0.42, 0};
        double[][] sent = new double[lag + 1][];
        ChainedGame.Track track = new ChainedGame.Track();
        double farthest = 0;
        double nearest = Double.MAX_VALUE;
        double fastest = 0;
        for (int tick = 0; tick < 300; tick++) {
            // the client: a velocity the server sent lag ticks ago, then its move, then air and gravity
            double[] packet = sent[lag];
            System.arraycopy(sent, 0, sent, 1, lag);
            sent[0] = null;
            if (packet != null) {
                v = packet.clone();
            }
            for (int axis = 0; axis < 3; axis++) {
                pos[axis] += v[axis];
            }
            v[0] *= ChainedGame.AIR;
            v[1] = (v[1] - ChainedGame.GRAVITY) * ChainedGame.DRAG;
            v[2] *= ChainedGame.AIR;
            // the server: where they are, how they move, where they will be, the chain
            track.measure(null, pos[0], pos[1], pos[2]);
            double[] motion = ChainedGame.motion(track.moved, false);
            double[] place = pos.clone();
            ChainedGame.project(place, motion, reckoned);
            Tether.End held = new Tether.End(place[0], place[1], place[2], motion[0], motion[1], motion[2], false, false);
            Tether.End anchor = anchor(-5.5, 65, 0.5, 0, 0, 0);
            Tether.stop(anchor, held, ROPE);
            Tether.stop(anchor, held, ROPE);
            Tether.pull(anchor, held, ROPE, Tether.LEASH_PULL, 1 + reckoned);
            if (held.moved() && ChainedGame.mayCorrect(tick, track.sentTick, reckoned)) {
                sent[0] = held.velocity();
                track.sentTick = tick;
            }
            double d = distanceToAnchor(pos);
            if (tick > 40) {
                farthest = Math.max(farthest, d);
            }
            if (tick > 100) {
                nearest = Math.min(nearest, d);
            }
            fastest = Math.max(fastest, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]));
        }
        return new double[] {distanceToAnchor(pos), pos[1], farthest, nearest, fastest};
    }

    private static double distanceToAnchor(double[] pos) {
        double x = pos[0] + 5.5;
        double y = pos[1] - 65;
        double z = pos[2] - 0.5;
        return Math.sqrt(x * x + y * y + z * z);
    }
}
