package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

/** The Decoy, the Recall, the Smoke Bomb, the Bed Lock and the Sonar: their rules without a server. */
class TacticalItemsTest {

    private static final UUID ONE = UUID.randomUUID();
    private static final UUID TWO = UUID.randomUUID();

    // --- Decoy ------------------------------------------------------------------------------------

    /** A floor at y 63, and these blocks. */
    private static Decoy.Ground floor(final int[]... blocks) {
        return (x, y, z) -> {
            if (y == 63) {
                return true;
            }
            for (int[] block : blocks) {
                if (block[0] == x && block[1] == y && block[2] == z) {
                    return true;
                }
            }
            return false;
        };
    }

    @Test
    void aDecoyRunsAtASprintTheWayItLooks() {
        // yaw 0: towards +z
        double[] next = Decoy.step(0.5, 64, 0.5, 0, 0f, floor());
        assertEquals(0.5, next[0], 1e-9);
        assertEquals(64, next[1], 1e-9);
        assertEquals(0.5 + Decoy.SPRINT, next[2], 1e-9);
        // yaw 90: towards -x
        next = Decoy.step(0.5, 64, 0.5, 0, 90f, floor());
        assertEquals(0.5 - Decoy.SPRINT, next[0], 1e-9);
        assertEquals(0.5, next[2], 1e-9);
        assertEquals(60, Decoy.RUN_TICKS, "3 s");
        // it holds a sword, never the Decoy head that made it
        assertTrue(Decoy.isSword(org.bukkit.Material.STONE_SWORD));
        assertTrue(Decoy.isSword(org.bukkit.Material.WOOD_SWORD));
        assertFalse(Decoy.isSword(Decoy.MATERIAL));
        assertFalse(Decoy.isSword(null));
    }

    @Test
    void aDecoyClimbsOneBlockAndStopsAtAWall() {
        double[] step = Decoy.step(0.5, 64, 0.9, 0, 0f, floor(new int[] {0, 64, 1}));
        assertEquals(65, step[1], 1e-9, "one block: climbed");
        double[] wall = Decoy.step(0.5, 64, 0.9, 0, 0f, floor(new int[] {0, 64, 1}, new int[] {0, 65, 1}));
        assertEquals(0.9, wall[2], 1e-9, "two blocks: it stops");
        assertEquals(64, wall[1], 1e-9);
    }

    @Test
    void aDecoyFallsOffAnEdgeAndLands() {
        // the floor ends: only under x 0, z 0
        Decoy.Ground ledge = (x, y, z) -> y == 63 && x == 0 && z == 0 || y == 59;
        double[] at = {0.5, 64, 0.9, 0};
        boolean fell = false;
        for (int tick = 0; tick < 40; tick++) {
            at = Decoy.step(at[0], at[1], at[2], at[3], 0f, ledge);
            fell |= at[1] < 64;
        }
        assertTrue(fell, "it fell");
        assertEquals(60, at[1], 1e-9, "on the ground below");
        assertEquals(0, at[3], 1e-9);
    }

    // --- Recall -----------------------------------------------------------------------------------

    @Test
    void aRecallSetsThenBringsBackWithinItsWindow() {
        assertSame(Recall.Click.SET, Recall.click((Long) null, 1000, Recall.WINDOW_MS));
        assertNull(Recall.click(1000L, 1200, Recall.WINDOW_MS), "the same click twice");
        assertSame(Recall.Click.BACK, Recall.click(1000L, 1000 + Recall.DOUBLE_CLICK_MS, Recall.WINDOW_MS));
        assertSame(Recall.Click.BACK, Recall.click(1000L, 1000 + Recall.WINDOW_MS, Recall.WINDOW_MS));
        assertSame(Recall.Click.SET, Recall.click(1000L, 1001 + Recall.WINDOW_MS, Recall.WINDOW_MS), "faded: a new beacon");
    }

    @Test
    void damagePutsTheBeaconOutAndANewOneWaits() {
        Recall recall = new Recall();
        recall.set(ONE, new Location(null, 1, 64, 1), 0);
        assertTrue(recall.active());
        assertEquals(64, recall.beacon(ONE).getY(), 0.0);
        assertTrue(recall.hurt(ONE, 2000));
        assertNull(recall.beacon(ONE));
        assertFalse(recall.hurt(ONE, 2100), "no beacon: nothing to put out");
        assertFalse(recall.maySet(ONE, 2000 + Recall.AFTER_HIT_MS - 1, Recall.AFTER_HIT_MS));
        assertTrue(recall.maySet(ONE, 2000 + Recall.AFTER_HIT_MS, Recall.AFTER_HIT_MS));
        assertTrue(recall.maySet(TWO, 2000, Recall.AFTER_HIT_MS));
        recall.set(TWO, new Location(null, 0, 70, 0), 5000);
        assertEquals(Collections.emptyList(), recall.faded(5000 + Recall.WINDOW_MS, Recall.WINDOW_MS));
        assertEquals(Collections.singletonList(TWO), recall.faded(5001 + Recall.WINDOW_MS, Recall.WINDOW_MS));
        assertFalse(recall.active(), "nothing left: the ticker may stop");
    }

    // --- Smoke Bomb -------------------------------------------------------------------------------

    @Test
    void aSmokeCloudIsACylinderAroundWhereItLanded() {
        assertTrue(SmokeBomb.inside(0, 64, 0, 0, 64, 0, SmokeBomb.RADIUS));
        assertTrue(SmokeBomb.inside(0, 64, 0, 2.9, 66, 0, SmokeBomb.RADIUS));
        assertFalse(SmokeBomb.inside(0, 64, 0, 3.1, 64, 0, SmokeBomb.RADIUS), "out of its radius");
        assertFalse(SmokeBomb.inside(0, 64, 0, 0, 62.5, 0, SmokeBomb.RADIUS), "under it");
        assertFalse(SmokeBomb.inside(0, 64, 0, 0, 67.5, 0, SmokeBomb.RADIUS), "over it");
        assertTrue(SmokeBomb.BLIND_TICKS > 20, "1 s of Blindness, given again each second without a gap");
    }

    // --- Bed Lock ---------------------------------------------------------------------------------

    @Test
    void aBedLockHoldsItsTimeOnceALife() {
        assertTrue(BedLock.near(3, 1, 3, BedLock.DISTANCE));
        assertFalse(BedLock.near(4, 0, 4, BedLock.DISTANCE), "5.7 blocks away");
        BedLock lock = new BedLock();
        Object red = "red";
        Object blue = "blue";
        assertEquals(0, lock.left(red, 0));
        lock.lock(red, ONE, 4000);
        assertEquals(4000, lock.left(red, 0));
        assertEquals(1500, lock.left(red, 2500));
        assertEquals(0, lock.left(blue, 2500), "only that team's bed");
        assertTrue(lock.usedThisLife(ONE));
        assertFalse(lock.usedThisLife(TWO));
        assertEquals(Collections.singletonList(red), lock.locked(3999));
        assertEquals(Collections.emptyList(), lock.locked(4000), "over");
        assertFalse(lock.active());
        assertTrue(lock.usedThisLife(ONE), "the lock over, still once a life");
        lock.forget(ONE);
        assertFalse(lock.usedThisLife(ONE), "a new life");
    }

    // --- Sonar ------------------------------------------------------------------------------------

    @Test
    void aSonarShowsTheEnemiesFoundForItsTime() {
        assertTrue(Sonar.finds(20, 5, 10, Sonar.RADIUS));
        assertFalse(Sonar.finds(20, 5, 15, Sonar.RADIUS));
        Sonar sonar = new Sonar();
        Object red = "red";
        sonar.ping(red, new ArrayList<>(Arrays.asList(ONE, TWO)), 3000);
        List<Object[]> going = sonar.going(1000);
        assertEquals(1, going.size());
        assertSame(red, going.get(0)[0]);
        sonar.forget(ONE);
        assertEquals(Collections.singletonList(TWO), going.get(0)[1], "dead: no longer shown");
        assertEquals(Collections.emptyList(), sonar.going(3000));
        assertFalse(sonar.active());
    }
}
