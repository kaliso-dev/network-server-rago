package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class ChaseGameTest {

    @Test
    void theOneAloneStartsInFrontOfTheSpawn() {
        // Acropolis red: yaw 180, facing the bed at a smaller z
        assertArrayEquals(new double[] {-42.5, 78.5}, ChaseGame.ahead(-42.5, 83.5, 180f, 5), 1e-9, "yaw 180: towards -z");
        assertArrayEquals(new double[] {0.5, 5.5}, ChaseGame.ahead(0.5, 0.5, 0f, 5), 1e-9, "yaw 0: towards +z");
        assertArrayEquals(new double[] {-4.5, 0.5}, ChaseGame.ahead(0.5, 0.5, 90f, 5), 1e-9, "yaw 90: towards -x");
        assertArrayEquals(new double[] {5.5, 0.5}, ChaseGame.ahead(0.5, 0.5, -90f, 5), 1e-9, "yaw -90: towards +x");
    }

    @Test
    void nothingIsThrownEatenNorDrunkInTheFirstSecond() {
        for (Material locked : new Material[] {Material.FIREBALL, Material.ENDER_PEARL, Material.GOLDEN_APPLE, Material.POTION}) {
            assertTrue(ChaseGame.lockedAtStart(locked), locked.name());
        }
        for (Material free : new Material[] {Material.WOOL, Material.IRON_SWORD, Material.SHEARS}) {
            assertFalse(ChaseGame.lockedAtStart(free), free.name() + ": the blocks and the sword do");
        }
    }
}
