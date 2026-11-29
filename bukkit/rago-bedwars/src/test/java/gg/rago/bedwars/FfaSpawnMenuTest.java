package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class FfaSpawnMenuTest {

    @Test
    void theSpawnsOfArchwayFfaKeepTheirIcons() {
        assertEquals(Material.LADDER, FfaSpawnMenu.iconOf("Top bridge", 0));
        assertEquals(Material.GRASS, FfaSpawnMenu.iconOf("Low", 1));
        assertEquals(Material.EMERALD, FfaSpawnMenu.iconOf("Mid", 2));
    }

    @Test
    void withoutTheTopBridgeLowAndMidKeepTheirsToo() {
        // Low Mid FFA Artemis (the owner's ask of 29/11): Low first, without the ladder of the top bridge
        assertEquals(Material.GRASS, FfaSpawnMenu.iconOf("Low", 0));
        assertEquals(Material.EMERALD, FfaSpawnMenu.iconOf("Mid", 1));
    }

    @Test
    void theDiamondsAndTheBasesHaveTheirsWhereverTheyAre() {
        // Abel's spawns of 29/11: on the diamonds and in the bases
        assertEquals(Material.DIAMOND, FfaSpawnMenu.iconOf("Diamond", 3));
        assertEquals(Material.BED, FfaSpawnMenu.iconOf("Base", 1));
    }

    @Test
    void anotherSpawnHasTheIconOfItsPlace() {
        assertEquals(Material.QUARTZ_BLOCK, FfaSpawnMenu.iconOf("North", 3));
        assertEquals(Material.OBSIDIAN, FfaSpawnMenu.iconOf("Far", 12), "the last icon past the end");
    }
}
