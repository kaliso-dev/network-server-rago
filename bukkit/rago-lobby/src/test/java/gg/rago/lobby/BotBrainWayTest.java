package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * RagoBot as a real player (Abel, 29/11): its walk apart from its look, its own way round the
 * blocks, unstuck; its reach of 3 at most, fewer hits the further; its ping.
 */
class BotBrainWayTest {

    /** It stands at (0.5, 1, 0.5), the other at (x, 1, z), on this ground. */
    private static BotBrain.Sight at(double x, double z, BotBrain.Ground ground) {
        BotBrain.Sight sight = new BotBrain.Sight();
        sight.x = 0.5;
        sight.y = 1;
        sight.z = 0.5;
        sight.onGround = true;
        sight.health = 20;
        sight.fighting = true;
        sight.tx = x;
        sight.ty = 1;
        sight.tz = z;
        sight.yaw = BotBrain.yawTo(x - sight.x, z - sight.z);
        sight.ground = ground;
        return sight;
    }

    private static BotBrain.Skill skill(double cps, double accuracy, double reach, int ping) {
        BotBrain.Skill b = BotBrain.Skill.BUNDLED;
        return new BotBrain.Skill(cps, accuracy, reach, b.strafe, b.wTap, b.jumpReset, 0, b.turn, b.healAt,
                b.blocksPerSecond, ping);
    }

    /** A floor at y 0; a wall two blocks high at x 3 from z -6 to 6, but for a gap at z 4. */
    private static boolean wallWithAGap(int x, int y, int z) {
        return y == 0 || x == 3 && (y == 1 || y == 2) && Math.abs(z) <= 6 && z != 4;
    }

    // --- Reach -----------------------------------------------------------------------------------

    @Test
    void itsHitsLandFewerTheFurtherAndNeverBeyondThree() {
        assertEquals(1, BotBrain.lands(1.0), 0);
        assertEquals(1, BotBrain.lands(2.5), 0);
        assertEquals(0.36, BotBrain.lands(2.9), 1e-9);
        assertEquals(0, BotBrain.lands(3.0), 0);
        assertEquals(0, BotBrain.lands(3.4), 0);
        assertEquals(3.0, new BotBrain(skill(10, 1, 4.0, 0), new Random(1)).reachCap(), 0, "never beyond vanilla");
        assertEquals(2.9, new BotBrain(skill(10, 1, 2.9, 0), new Random(1)).reachCap(), 0);

        // 2.9 from its eyes to the box: about a third of its clicks on them land (the real fights:
        // 0.5 against 0.85 from 2.75 to 2.9, 0.1 from 2.9 to 3)
        int[] shares = new int[2];
        for (int run = 0; run < 2; run++) {
            double x = 0.5 + (run == 0 ? 2.9 : 3.02) + 0.4;
            BotBrain brain = new BotBrain(skill(20, 1, 3.0, 0), new Random(2 + run));
            int swings = 0;
            int hits = 0;
            for (int tick = 0; tick < 2000; tick++) {
                BotBrain.Sight sight = at(x, 0.5, (bx, by, bz) -> by == 0);
                sight.x = 0.5;
                BotBrain.Controls controls = brain.think(sight);
                swings += controls.swings > 0 ? 1 : 0;
                hits += controls.hit ? 1 : 0;
            }
            assertTrue(swings > 1500, "it clicks: " + swings);
            shares[run] = 100 * hits / swings;
        }
        assertTrue(shares[0] >= 28 && shares[0] <= 44, "at 2.9: " + shares[0] + " %");
        assertEquals(0, shares[1], "at 3.02: never");
    }

    @Test
    void farAwayItDoesNotClick() {
        BotBrain brain = new BotBrain(skill(20, 1, 3.0, 0), new Random(3));
        for (int tick = 0; tick < 40; tick++) {
            assertEquals(0, brain.think(at(10.5, 0.5, (bx, by, bz) -> by == 0)).swings, "10 blocks away");
        }
    }

    // --- Ping ------------------------------------------------------------------------------------

    @Test
    void itsClicksReachTheServerItsHalfPingLater() {
        // 200 ms: its clicks arrive 2 ticks after it made them
        BotBrain brain = new BotBrain(skill(10, 1, 3.0, 200), new Random(4));
        BotBrain.Sight close = at(2.5, 0.5, (bx, by, bz) -> by == 0);
        BotBrain.Controls click = new BotBrain.Controls();
        click.swings = 1;
        click.hit = true;
        brain.send(close, click);
        assertEquals(0, click.swings, "on its way");
        assertFalse(click.hit);
        BotBrain.Controls next = new BotBrain.Controls();
        brain.send(close, next);
        assertEquals(0, next.swings);
        BotBrain.Controls there = new BotBrain.Controls();
        brain.send(close, there);
        assertEquals(1, there.swings, "2 ticks later");
        assertTrue(there.hit, "the other still in its reach where the server has them");

        // the other ran out of its reach meanwhile: its swing arrives, its hit does not land
        click = new BotBrain.Controls();
        click.swings = 1;
        click.hit = true;
        brain.send(close, click);
        BotBrain.Sight gone = at(0.5 + 3.5, 0.5, (bx, by, bz) -> by == 0);
        brain.send(gone, new BotBrain.Controls());
        BotBrain.Controls late = new BotBrain.Controls();
        brain.send(gone, late);
        assertEquals(1, late.swings);
        assertFalse(late.hit, "3.1 from its eyes to their box now: no hit beyond 3");
    }

    @Test
    void itsPingInTheTabListIsNeverZero() {
        BotBrain brain = new BotBrain(BotBrain.Skill.BUNDLED, new Random(5));
        for (int i = 0; i < 200; i++) {
            int ping = brain.tabPing();
            assertTrue(ping >= 36 && ping <= 44, "40 ms, a few up or down: " + ping);
        }
        BotBrain none = new BotBrain(skill(10, 1, 3, 0), new Random(5));
        for (int i = 0; i < 200; i++) {
            assertTrue(none.tabPing() >= 1, "never 0 ms");
        }
    }

    // --- Look ------------------------------------------------------------------------------------

    @Test
    void itsHeadTurnsSmoothly() {
        assertEquals(30, BotBrain.ease(0, 90, 30), 1e-4, "half the way, at most its turn");
        assertEquals(5, BotBrain.ease(0, 10, 30), 1e-4);
        assertEquals(1.5, BotBrain.ease(0, 1.5f, 30), 1e-4, "the last degrees at once");
        assertEquals(180, BotBrain.ease(170, -170, 30), 1e-4, "the short way round");
    }

    // --- Its way ---------------------------------------------------------------------------------

    @Test
    void itsWayGoesThroughTheGapOfAWall() {
        List<int[]> path = BotBrain.findPath(BotBrainWayTest::wallWithAGap, 0, 1, 0, 6, 1, 0);
        assertFalse(path.isEmpty());
        boolean gap = false;
        int[] before = {0, 1, 0};
        for (int[] cell : path) {
            assertTrue(Math.abs(cell[0] - before[0]) <= 1 && Math.abs(cell[2] - before[2]) <= 1, "cell by cell");
            assertTrue(BotBrain.standable(BotBrainWayTest::wallWithAGap, cell[0], cell[1], cell[2]), "never in the wall");
            gap |= cell[0] == 3 && cell[2] == 4;
            before = cell;
        }
        assertTrue(gap, "through the gap");
        int[] end = path.get(path.size() - 1);
        assertTrue(Math.abs(end[0] - 6) <= 1 && Math.abs(end[2]) <= 1, "by the other");
    }

    @Test
    void itsWayClimbsAStepAndDropsTwoBlocksAtMost() {
        // a step of one block at x 2 and further
        List<int[]> up = BotBrain.findPath((x, y, z) -> y == 0 || y == 1 && x >= 2, 0, 1, 0, 6, 2, 0);
        assertFalse(up.isEmpty());
        assertEquals(2, up.get(up.size() - 1)[1], "up there");
        // a drop of two blocks from x 2 on: down it goes; three: it does not
        List<int[]> two = BotBrain.findPath((x, y, z) -> x < 2 ? y <= 2 : y == 0, 0, 3, 0, 6, 1, 0);
        assertEquals(1, two.get(two.size() - 1)[1], "two blocks down");
        List<int[]> three = BotBrain.findPath((x, y, z) -> x < 2 ? y <= 3 : y == 0, 0, 4, 0, 6, 1, 0);
        for (int[] cell : three) {
            assertEquals(4, cell[1], "never down three blocks");
        }
        // the other across the void: no way nearer
        assertTrue(BotBrain.findPath((x, y, z) -> y == 0 && x <= 0, 0, 1, 0, 8, 1, 0).isEmpty());
    }

    @Test
    void itWalksStraightOnlyWhereItCan() {
        assertTrue(BotBrain.walkable((x, y, z) -> y == 0, 0.5, 0.5, 1, 6.5, 2.5));
        assertFalse(BotBrain.walkable(BotBrainWayTest::wallWithAGap, 0.5, 0.5, 1, 6.5, 0.5), "a wall");
        assertFalse(BotBrain.walkable((x, y, z) -> y == 0 && x != 3, 0.5, 0.5, 1, 6.5, 0.5), "a hole");
        assertFalse(BotBrain.walkable((x, y, z) -> y == 0 || y == 1 && x == 3, 0.5, 0.5, 1, 6.5, 0.5), "a step up");
    }

    @Test
    void behindAWallItWalksRoundItLookingWhereItGoes() {
        // the other behind the wall: it goes through the gap, its look on its way, not on them; it
        // never walks into the wall (Abel, 29/11: it walked where it looked, at the other, into the blocks)
        BotBrain brain = new BotBrain(BotBrain.Skill.BUNDLED, new Random(6));
        BotBrain.Sight sight = at(6.5, 0.5, BotBrainWayTest::wallWithAGap);
        boolean lookedAway = false;
        boolean through = false;
        for (int tick = 0; tick < 120 && !through; tick++) {
            BotBrain.Controls controls = brain.think(sight);
            double atThem = BotBrain.yawTo(sight.tx - sight.x, sight.tz - sight.z);
            lookedAway |= Math.abs(BotBrain.wrap(controls.yaw - atThem)) > 30;
            assertTrue(Math.abs(controls.forward) == 1 || controls.forward == 0, "a key: " + controls.forward);
            assertTrue(Math.abs(controls.strafe) == 1 || controls.strafe == 0, "a key: " + controls.strafe);
            double[] way = BotBrain.way(controls.yaw, controls.forward, controls.strafe);
            double nx = sight.x + way[0] * 0.2;
            double nz = sight.z + way[1] * 0.2;
            for (int s = -1; s <= 1; s += 2) {
                assertFalse(wallWithAGap((int) Math.floor(nx + s * 0.3), 1, (int) Math.floor(nz))
                        || wallWithAGap((int) Math.floor(nx), 1, (int) Math.floor(nz + s * 0.3)),
                        "into the wall at tick " + tick + ": " + nx + ", " + nz);
            }
            sight.x = nx;
            sight.z = nz;
            sight.yaw = controls.yaw;
            sight.pitch = controls.pitch;
            through = sight.x > 4;
        }
        assertTrue(through, "through the gap: at " + sight.x + ", " + sight.z);
        assertTrue(lookedAway, "its look on its way round, not only on the other");
    }

    @Test
    void closeItLooksAtTheOtherAndWalksRoundThem() {
        BotBrain brain = new BotBrain(BotBrain.Skill.BUNDLED, new Random(7));
        int apart = 0;
        double x = 0.5;
        double z = 0.5;
        for (int tick = 0; tick < 100; tick++) {
            // the other 2.5 away along x, moving as it moves (a rough walk of 0.2 a tick)
            BotBrain.Sight sight = at(x + 2.5, z, (bx, by, bz) -> by == 0);
            sight.x = x;
            sight.z = z;
            sight.yaw = -90;
            BotBrain.Controls controls = brain.think(sight);
            assertEquals(-90, controls.yaw, 15, "its look on the other (where it believes they are)");
            double[] way = BotBrain.way(controls.yaw, controls.forward, controls.strafe);
            if (controls.strafe != 0 && Math.abs(BotBrain.wrap(BotBrain.yawTo(way[0], way[1]) - controls.yaw)) >= 45) {
                apart++;
            }
            x += way[0] * 0.2;
            z += way[1] * 0.2;
        }
        assertTrue(apart > 30, "its walk round them, apart from its look: " + apart + " ticks");
    }

    @Test
    void stuckItJumpsThenWalksOutToASide() {
        // its keys pressed at the other, it does not move (something it cannot see holds it)
        BotBrain brain = new BotBrain(BotBrain.Skill.BUNDLED, new Random(8));
        BotBrain.Sight sight = at(12.5, 0.5, (bx, by, bz) -> by == 0);
        int jumpAt = -1;
        int outAt = -1;
        for (int tick = 0; tick < 40 && outAt < 0; tick++) {
            BotBrain.Controls controls = brain.think(sight);
            if (controls.jump && jumpAt < 0) {
                jumpAt = tick;
            }
            if (jumpAt >= 0) {
                double[] way = BotBrain.way(controls.yaw, controls.forward, controls.strafe);
                double atThem = BotBrain.yawTo(sight.tx - sight.x, sight.tz - sight.z);
                if ((controls.forward != 0 || controls.strafe != 0)
                        && Math.abs(BotBrain.wrap(BotBrain.yawTo(way[0], way[1]) - atThem)) >= 60) {
                    outAt = tick;
                }
            }
            sight.yaw = controls.yaw;
            sight.pitch = controls.pitch;
        }
        assertEquals(BotBrain.STUCK_TICKS, jumpAt, "a jump once stuck (its first keys at tick 0)");
        assertTrue(outAt > jumpAt && outAt <= jumpAt + BotBrain.STUCK_TICKS + 2, "then out to a side: " + outAt);
    }

    @Test
    void theOtherAboveItPillarsUpAfterThem() {
        // the other on a tower 3 blocks up, right there: its blocks in hand, it looks down, jumps,
        // and at the top of its jump places a block on the one it stood on
        BotBrain brain = new BotBrain(BotBrain.Skill.BUNDLED, new Random(9));
        BotBrain.Ground tower = (x, y, z) -> y == 0 || x == 1 && z == 0 && y <= 3;
        BotBrain.Sight sight = at(1.5, 0.5, tower);
        sight.ty = 4;
        sight.blocks = true;
        sight.block = 4;
        sight.held = 4;
        BotBrain.Controls controls = null;
        for (int tick = 0; tick < 10 && (controls == null || !controls.jump); tick++) {
            controls = brain.think(sight);
            assertTrue(controls.place == null, "no block before its jump");
            assertEquals(0, controls.forward, 0);
            sight.yaw = controls.yaw;
            sight.pitch = controls.pitch;
        }
        assertTrue(controls.jump, "it jumps, looking down");
        assertTrue(sight.pitch >= BotBrain.PILLAR_PITCH);
        sight.onGround = false;
        sight.y = 1.6;
        assertTrue(brain.think(sight).place == null, "not yet a block up");
        sight.y = 2.0;
        assertArrayEquals(new int[] {0, 0, 0, BotBrain.UP}, brain.think(sight).place, "a block on the one it stood on");
        sight.y = 4;
        sight.onGround = true;
        sight.ty = 4;
        assertTrue(brain.think(sight).place == null && !brain.think(sight).jump, "up with them: no more");
    }
}
