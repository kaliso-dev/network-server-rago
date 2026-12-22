package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The items that move a player: the Wind Charge, the Launch Pad, the Grapple Rod. */
class MovementItemsTest {

    // --- Wind Charge ------------------------------------------------------------------------------

    @Test
    void aWindChargePushesExactlyAsAFireballDoes() {
        BedwarsSettings.Fireball fireball = BedwarsSettings.read(new YamlConfiguration()).fireball();
        double[][] players = {{0.5, 0, 0}, {1.5, 0.2, -1}, {0, -1, 0}, {2.5, 1, 2.5}, {0, 0, 0}};
        for (double[] at : players) {
            double[] gust = WindCharge.gust(fireball, 0, 0, 0, at[0], at[1], at[2]);
            if (fireball.reaches(at[0], at[1], at[2])) {
                assertArrayEquals(fireball.push(0, 0, 0, at[0], at[1], at[2]), gust, 1e-12, "the fireball's push, nothing more");
            } else {
                assertNull(gust);
            }
        }
        assertNull(WindCharge.gust(fireball, 0, 0, 0, 10, 0, 0), "out of the fireball's reach: nothing");
        double[] underFeet = WindCharge.gust(fireball, 0, -0.5, 0, 0, 0, 0);
        assertTrue(underFeet[1] > 0, "at the feet: a jump");
        assertEquals(BedwarsGame.FIREBALL_COOLDOWN_MS, WindCharge.COOLDOWN_MS, "the fireball's wait");
    }

    // --- Launch Pad -------------------------------------------------------------------------------

    @Test
    void aLaunchPadNeedsTheRoomOfItsWholeJump() {
        assertEquals(1.3, LaunchPad.UP, 0.0, "the lobby's slime pad (slime.haut)");
        double apex = LaunchPad.apex(LaunchPad.UP);
        assertTrue(apex > 6 && apex < 10, "a push of 1.3 up carries a player some 7 to 8 blocks: " + apex);
        int room = LaunchPad.headroom(LaunchPad.UP);
        assertEquals((int) Math.ceil(apex + 1.8), room);
        assertFalse(LaunchPad.underCeiling(above -> false, LaunchPad.UP), "open sky");
        assertTrue(LaunchPad.underCeiling(above -> above == room, LaunchPad.UP), "a block at the head's top");
        assertFalse(LaunchPad.underCeiling(above -> above == room + 1, LaunchPad.UP), "a block just over the jump");
        assertTrue(LaunchPad.underCeiling(above -> above == 1, LaunchPad.UP), "right on it");
        assertTrue(LaunchPad.headroom(0.5) < room, "less push, less room");
    }

    @Test
    void aLaunchPadIsSteppedOnFromItsTopOnly() {
        assertTrue(LaunchPad.steppedOn(65.0, 64), "standing on it");
        assertTrue(LaunchPad.steppedOn(65.15, 64), "just above it");
        assertFalse(LaunchPad.steppedOn(65.5, 64), "jumping over it");
        assertFalse(LaunchPad.steppedOn(64.5, 64), "beside it, lower");
    }

    // --- Grapple Rod ------------------------------------------------------------------------------

    @Test
    void aGrappleRodShowsItsPullsOnItsBar() {
        for (int left = 1; left <= GrappleRod.USES; left++) {
            assertEquals(left, GrappleRod.usesLeft(GrappleRod.durability(left)));
        }
        assertEquals(0, GrappleRod.durability(GrappleRod.USES), "new: the bar full");
        assertTrue(GrappleRod.durability(1) < 64, "never broken by its wear alone (the rod's 64)");
        Set<Short> bars = new HashSet<>();
        for (int left = 1; left <= GrappleRod.USES; left++) {
            bars.add(GrappleRod.durability(left));
        }
        assertEquals(GrappleRod.USES, bars.size(), "each count of pulls its own bar");
    }

    @Test
    void aGrapplePullIsTheLobbyHookCappedAtTheLeap() {
        assertEquals(WindBoost.FORWARD, GrappleRod.MAX_SPEED, 0.0, "the leap's forward, 1.6");
        // close by: the lobby's formula as it is (0.5 + d x 0.09)
        double[] near = GrappleRod.pull(0, 0, 0, 5, 0, 0, GrappleRod.MAX_SPEED);
        assertEquals(0.5 + 5 * 0.09, near[0], 1e-9);
        assertEquals(0.35 + 5 * 0.02, near[1], 1e-9);
        assertEquals(0, near[2], 1e-9);
        // far: capped
        double[] far = GrappleRod.pull(0, 0, 0, 30, 0, 0, GrappleRod.MAX_SPEED);
        assertEquals(GrappleRod.MAX_SPEED, far[0], 1e-9);
        double[] up = GrappleRod.pull(0, 0, 0, 0, 30, 0, GrappleRod.MAX_SPEED);
        assertEquals(GrappleRod.MAX_UP, up[1], 1e-9, "straight up: the leap's highest");
        double[] slower = GrappleRod.pull(0, 0, 0, 30, 0, 0, 1.0);
        assertEquals(1.0, slower[0], 1e-9, "grapple_rod.vitesse-max");
        assertTrue(GrappleRod.reaches(32));
        assertFalse(GrappleRod.reaches(32.5));
    }
}
