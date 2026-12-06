package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class ScenarioGameTest {

    /** A bridge of three blocks going to +x. */
    private static final List<int[]> BRIDGE = Arrays.asList(new int[] {10, 64, 5}, new int[] {11, 64, 5}, new int[] {12, 64, 5});

    @Test
    void oneStandsOnTheBridgeFacingItsEnd() {
        double[] start = ScenarioGame.startOn(BRIDGE, 1, false);
        assertArrayEquals(new double[] {11.5, 65, 5.5}, Arrays.copyOf(start, 3), 1e-9, "on its block, one higher");
        assertEquals(InvisGame.yawTowards(1, 0), start[3], 1e-6, "facing the way it goes");
        double[] back = ScenarioGame.startOn(BRIDGE, 1, true);
        assertEquals(InvisGame.yawTowards(-1, 0), back[3], 1e-6, "facing the way back");
    }

    @Test
    void theIndexStaysWithinTheBridge() {
        assertEquals(10.5, ScenarioGame.startOn(BRIDGE, -4, false)[0], 1e-9, "before it: its first block");
        double[] last = ScenarioGame.startOn(BRIDGE, 99, false);
        assertEquals(12.5, last[0], 1e-9, "after it: its last block");
        assertEquals(InvisGame.yawTowards(1, 0), last[3], 1e-6, "the last block faces the way the bridge came");
        double[] alone = ScenarioGame.startOn(Collections.singletonList(new int[] {0, 70, 0}), 0, false);
        assertEquals(InvisGame.yawTowards(0, 1), alone[3], 1e-6, "a single block: a way all the same");
        assertNull(ScenarioGame.startOn(Collections.<int[]>emptyList(), 3, false), "no bridge: the spawn");
    }

    @Test
    void theSituationsHaveTheirOwnRecords() {
        Set<String> ids = new HashSet<>();
        for (ScenarioGame.Situation situation : ScenarioGame.Situation.values()) {
            assertTrue(ids.add(situation.id), "one record each: " + situation.id);
            assertEquals(2, situation.lines.size(), situation.label + ": what happens, what to do");
            assertTrue(!situation.away || situation.rush, situation.label + ": away from the bed while RagoBot rushes it");
        }
        assertEquals(ScenarioGame.Situation.STOP_RUSH, ScenarioGame.Situation.values()[0], "a game starts on Stop the Rush");
        assertFalse(ScenarioGame.Situation.BEAT_RESPAWN.rush, "Beat the Respawn: the player breaks RagoBot's bed");
    }

    @Test
    void onlyItsTwoItemsStayInTheHotbar() {
        assertTrue(ScenarioGame.isTool(Material.BLAZE_ROD));
        assertTrue(ScenarioGame.isTool(Material.BOOK));
        assertFalse(ScenarioGame.isTool(Material.WOOL));
        assertFalse(ScenarioGame.isTool(Material.STONE_SWORD));
    }
}
