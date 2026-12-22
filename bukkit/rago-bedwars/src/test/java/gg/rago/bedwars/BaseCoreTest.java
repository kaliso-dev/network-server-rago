package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

/** The Core of a team in Protect Our Base: its points, its plating, its mending, its decay. */
class BaseCoreTest {

    @Test
    void eachBlowTakesAPointUntilNoneIsLeft() {
        BaseCore core = new BaseCore(3);
        assertTrue(core.standing());
        assertEquals(2, core.hit(1_000L));
        assertEquals(1, core.hit(2_000L));
        assertEquals(0, core.hit(3_000L));
        assertFalse(core.standing());
        assertEquals(0, core.hit(4_000L), "never under 0");
        assertEquals(3, core.most());
        assertThrows(IllegalArgumentException.class, () -> new BaseCore(0));
    }

    @Test
    void corePlatingAddsPointsTwiceAtMost() {
        BaseCore core = new BaseCore(4);
        core.hit(0L);
        assertTrue(core.canPlate());
        core.plate(2);
        assertEquals(5, core.points(), "two points more now");
        assertEquals(6, core.most(), "and at most");
        core.plate(2);
        assertEquals(2, core.plating());
        assertFalse(core.canPlate(), "two tiers");
        assertThrows(IllegalStateException.class, () -> core.plate(2));
        BaseCore gone = new BaseCore(1);
        gone.hit(0L);
        assertFalse(gone.canPlate(), "nothing for a Core gone");
        assertFalse(gone.canMend());
    }

    @Test
    void mendingGivesAPointBackWhileNobodyHitsTheCore() {
        BaseCore core = new BaseCore(5);
        core.hit(0L);
        core.hit(1_000L);
        assertFalse(core.mend(60_000L, 20_000L, 45_000L), "not bought");
        core.startMending(10_000L);
        assertFalse(core.mend(30_000L, 20_000L, 45_000L), "45 s since it was bought: not yet");
        assertTrue(core.mend(55_000L, 20_000L, 45_000L), "45 s: a point back");
        assertEquals(4, core.points());
        core.hit(70_000L);
        assertFalse(core.mend(80_000L, 20_000L, 45_000L), "hit 10 s ago: no point back in a fight");
        assertFalse(core.mend(95_000L, 20_000L, 45_000L), "calm again, but 40 s since the last point");
        assertTrue(core.mend(100_000L, 20_000L, 45_000L), "45 s since the last point, 30 s of calm");
        assertEquals(4, core.points());
        BaseCore calm = new BaseCore(5);
        calm.startMending(0L);
        calm.hit(50_000L);
        assertFalse(calm.mend(60_000L, 20_000L, 45_000L), "hit 10 s ago");
        assertTrue(calm.mend(70_000L, 20_000L, 45_000L), "20 s of calm, 70 s since it was bought");
        assertFalse(calm.mend(200_000L, 20_000L, 45_000L), "full: nothing more");
        assertEquals(5, calm.points());
    }

    @Test
    void theDecayTakesPointsAndStopsTheMending() {
        BaseCore core = new BaseCore(2);
        core.startMending(0L);
        core.hit(0L);
        core.startDecay();
        assertTrue(core.decaying());
        assertFalse(core.mend(1_000_000L, 20_000L, 45_000L), "no mending in the decay");
        assertFalse(core.canMend(), "nor to buy");
        assertEquals(0, core.decay());
        assertFalse(core.standing());
    }

    @Test
    void itsTeamIsToldOfAnAttackAtMostOnceEveryFewSeconds() {
        BaseCore core = new BaseCore(5);
        assertTrue(core.alert(0L, 4_000L));
        assertFalse(core.alert(3_999L, 4_000L));
        assertTrue(core.alert(4_000L, 4_000L));
    }

    @Test
    void theHeartsTurnYellowThenRed() {
        BaseCore core = new BaseCore(6);
        assertEquals(ChatColor.RED + "❤ " + ChatColor.GREEN + "6" + ChatColor.GRAY + "/6", core.hearts());
        core.hit(0L);
        core.hit(0L);
        assertTrue(core.hearts().contains(ChatColor.YELLOW + "4"), core.hearts());
        core.hit(0L);
        core.hit(0L);
        assertTrue(core.hearts().contains(ChatColor.RED + "2"), core.hearts());
        core.destroy();
        assertEquals(0, core.points());
    }
}
