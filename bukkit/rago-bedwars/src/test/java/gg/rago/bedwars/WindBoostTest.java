package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The Wind Boost (Abel, 13/12), without a server: the push of the lobby's leap, the wait, the cushioned fall, the tornado. */
class WindBoostTest {

    private static final double EPSILON = 1e-9;

    @Test
    void thePushIsTheLeapOfTheLobby() {
        // looking straight ahead along +z: 1.6 forward, max(0.7, 0 * 1.4 + 0.5) = 0.7 up
        double[] ahead = WindBoost.push(0, 0, 1);
        assertEquals(0, ahead[0], EPSILON);
        assertEquals(0.7, ahead[1], EPSILON, "never under 0.7 up, as the leap feather");
        assertEquals(1.6, ahead[2], EPSILON);
        // looking up at 45 degrees along -x: the same 1.6 on the ground, up 1.4 * 0.707 + 0.5
        double s = Math.sqrt(0.5);
        double[] up = WindBoost.push(-s, s, 0);
        assertEquals(-1.6, up[0], EPSILON);
        assertEquals(s * 1.4 + 0.5, up[1], EPSILON);
        assertEquals(0, up[2], EPSILON);
        // looking down: still thrown forward and a little up
        double[] down = WindBoost.push(s, -s, 0);
        assertEquals(1.6, down[0], EPSILON);
        assertEquals(0.7, down[1], EPSILON);
        // straight up: no way forward, only up
        double[] sky = WindBoost.push(0, 1, 0);
        assertEquals(0, sky[0], EPSILON);
        assertEquals(1.9, sky[1], EPSILON);
        assertEquals(0, sky[2], EPSILON);
    }

    @Test
    void theValuesAreTheLobbysAndTheItemIsNotTheGlideFeather() {
        assertEquals(1.6, WindBoost.FORWARD, EPSILON);
        assertEquals(1.4, WindBoost.UP_LOOK, EPSILON);
        assertEquals(0.5, WindBoost.UP_ADD, EPSILON);
        assertEquals(0.7, WindBoost.UP_MIN, EPSILON);
        assertEquals(800L, WindBoost.COOLDOWN_MS, "the lobby's wait between two leaps");
        assertNotEquals(Material.FEATHER, WindBoost.MATERIAL, "the feather is the Battle Royale's glide");
        assertFalse(WindBoost.MATERIAL.isBlock(), "never placed by a right click");
    }

    @Test
    void aWaitBetweenTwoThrowsAndOneCushionedFall() {
        WindBoost wind = new WindBoost();
        UUID player = UUID.randomUUID();
        assertTrue(wind.ready(player, 1000));
        assertFalse(wind.cushions(player, 1000), "no throw yet: the fall hurts");
        wind.thrown(player, 1000);
        assertFalse(wind.ready(player, 1000 + WindBoost.COOLDOWN_MS - 1), "a double click uses one only");
        assertTrue(wind.ready(player, 1000 + WindBoost.COOLDOWN_MS));
        assertTrue(wind.cushions(player, 3000), "the fall after the throw does not hurt");
        assertFalse(wind.cushions(player, 3100), "only that one");
        wind.thrown(player, 5000);
        assertFalse(wind.cushions(player, 5000 + WindBoost.CUSHION_MS + 1), "a fall long after hurts");
        wind.thrown(player, 20000);
        wind.forget(player);
        assertTrue(wind.ready(player, 20000), "gone from the game: forgotten");
        assertFalse(wind.cushions(player, 20000));
        UUID other = UUID.randomUUID();
        wind.thrown(other, 0);
        wind.clear();
        assertTrue(wind.ready(other, 1));
    }

    @Test
    void theTornadoWidensAsItRises() {
        List<double[]> puffs = WindBoost.tornado();
        assertEquals(WindBoost.PUFFS, puffs.size());
        double lastY = -1;
        double lastRadius = 0;
        for (double[] puff : puffs) {
            double radius = Math.sqrt(puff[0] * puff[0] + puff[2] * puff[2]);
            assertTrue(puff[1] > lastY, "each puff higher");
            assertTrue(radius >= lastRadius - EPSILON, "each puff wider");
            lastY = puff[1];
            lastRadius = radius;
        }
        assertEquals(WindBoost.TORNADO_HEIGHT, lastY, EPSILON);
        assertEquals(WindBoost.TORNADO_RADIUS, lastRadius, EPSILON);
    }
}
