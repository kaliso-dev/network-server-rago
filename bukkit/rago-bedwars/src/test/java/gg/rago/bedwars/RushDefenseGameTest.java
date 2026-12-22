package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Rush Defense (Abel, 2/12), without a server: the platform, the waves, the digging times, the settings. */
class RushDefenseGameTest {

    private static boolean[] line(int island, int length) {
        boolean[] empty = new boolean[length + 1];
        for (int d = island + 1; d <= length; d++) {
            empty[d] = true;
        }
        return empty;
    }

    @Test
    void thePlatformIsPastTheEdgeOfTheIsland() {
        // the island up to 12 blocks from the bed: 10 blocks of void, then the platform (its middle 2 further)
        assertEquals(12 + 10 + 2, RushDefenseGame.platformDistance(line(12, 80), 10));
        assertEquals(12 + 4 + 2, RushDefenseGame.platformDistance(line(12, 80), 4));
        boolean[] hole = line(20, 80);
        hole[5] = true;
        hole[6] = true;
        assertEquals(20 + 10 + 2, RushDefenseGame.platformDistance(hole, 10), "a hole of two blocks in the island is not its edge");
        assertEquals(RushDefenseGame.NO_EDGE, RushDefenseGame.platformDistance(new boolean[81], 10), "no edge: a fixed distance");
    }

    @Test
    void aTechniqueMoreEachWave() {
        Random random = new Random(7);
        assertEquals(EnumSet.of(RushDefenseGame.Technique.BRIDGE), RushDefenseGame.techniques(1, random), "a bridge rush first");
        assertEquals(EnumSet.of(RushDefenseGame.Technique.BRIDGE, RushDefenseGame.Technique.INVISIBLE),
                RushDefenseGame.techniques(2, random));
        assertEquals(EnumSet.of(RushDefenseGame.Technique.BRIDGE, RushDefenseGame.Technique.JUMP), RushDefenseGame.techniques(3, random));
        assertEquals(EnumSet.of(RushDefenseGame.Technique.BRIDGE, RushDefenseGame.Technique.BLOCK_IN),
                RushDefenseGame.techniques(4, random));
        assertEquals(EnumSet.of(RushDefenseGame.Technique.BRIDGE, RushDefenseGame.Technique.FIREBALL),
                RushDefenseGame.techniques(5, random));
        assertEquals(EnumSet.of(RushDefenseGame.Technique.BRIDGE, RushDefenseGame.Technique.TNT), RushDefenseGame.techniques(6, random));
        for (int wave = 7; wave < 30; wave++) {
            Set<RushDefenseGame.Technique> later = RushDefenseGame.techniques(wave, random);
            assertEquals(4, later.size(), "the bridge, two at random and Speed: " + later);
            assertTrue(later.contains(RushDefenseGame.Technique.BRIDGE) && later.contains(RushDefenseGame.Technique.SPEED));
        }
        assertEquals("Bridge rush, Jump Boost", RushDefenseGame.labels(RushDefenseGame.techniques(3, random)));
    }

    @Test
    void itDigsAtTheSpeedOfMinecraft() {
        assertEquals(5, RushDefenseGame.digTicks(Material.WOOL, Material.SHEARS, 0), "wool with shears: a quarter of a second");
        assertEquals(24, RushDefenseGame.digTicks(Material.WOOL, null, 0), "by hand");
        assertEquals(6, RushDefenseGame.digTicks(Material.BED_BLOCK, null, 0));
        assertEquals(45, RushDefenseGame.digTicks(Material.ENDER_STONE, Material.WOOD_PICKAXE, 0));
        assertEquals(15, RushDefenseGame.digTicks(Material.ENDER_STONE, Material.IRON_PICKAXE, 0));
        assertEquals(300, RushDefenseGame.digTicks(Material.ENDER_STONE, null, 0), "end stone by hand: 15 seconds");
        assertEquals(5, RushDefenseGame.digTicks(Material.ENDER_STONE, Material.GOLD_PICKAXE, 3), "the golden pickaxe of the shop");
        assertEquals(30, RushDefenseGame.digTicks(Material.WOOD, Material.WOOD_AXE, 0));
        assertEquals(60, RushDefenseGame.digTicks(Material.WOOD, Material.SHEARS, 0), "shears do nothing to wood");
        assertEquals(9, RushDefenseGame.digTicks(Material.STAINED_GLASS, null, 0), "the blast-proof glass breaks by hand");
        assertEquals(188, RushDefenseGame.digTicks(Material.OBSIDIAN, Material.DIAMOND_PICKAXE, 0));
        org.bukkit.inventory.ItemStack[] kit = {null, new org.bukkit.inventory.ItemStack(Material.WOOD_SWORD),
            new org.bukkit.inventory.ItemStack(Material.SHEARS), new org.bukkit.inventory.ItemStack(Material.WOOD_PICKAXE)};
        assertEquals(5, RushDefenseGame.bestDigTicks(Material.WOOL, kit), "the shears for the wool");
        assertEquals(45, RushDefenseGame.bestDigTicks(Material.ENDER_STONE, kit), "the pickaxe for the end stone");
        assertTrue(RushDefenseGame.stops(Material.LADDER) && RushDefenseGame.stops(Material.WOOL));
        assertFalse(RushDefenseGame.stops(Material.AIR));
    }

    @Test
    void theBlocksAreOfTheShopAndTheSettingsHaveBounds() {
        ShopCatalog standard = ShopCatalog.standard();
        for (String id : BedwarsSettings.RushDefenseRules.DEFAULT_BLOCKS.keySet()) {
            assertNotNull(standard.byId(id), id + ": a block of the shop");
        }
        BedwarsSettings.RushDefenseRules read = BedwarsSettings.read(new YamlConfiguration()).rushDefense();
        assertEquals(30, read.build);
        assertEquals(90, read.wave);
        assertEquals(10, read.pause);
        assertEquals(BedwarsSettings.RushDefenseRules.DEFAULT_BLOCKS, read.blocks);
        YamlConfiguration config = new YamlConfiguration();
        config.set("rush-defense.defense-secondes", 45);
        config.set("rush-defense.blocs.wool", 64);
        config.set("rush-defense.blocs.end_stone", 12);
        BedwarsSettings.RushDefenseRules changed = BedwarsSettings.read(config).rushDefense();
        assertEquals(45, changed.build);
        assertEquals(Arrays.asList("wool", "end_stone"), Arrays.asList(changed.blocks.keySet().toArray()), "the blocks of the config");
        for (Object[] bad : new Object[][] {{"defense-secondes", 4}, {"vague-secondes", 19}, {"pause-secondes", 2},
                {"vide-blocs", 1}, {"fireball-secondes", 61}, {"blocs.wool", 65}, {"blocs.glass", 0}}) {
            YamlConfiguration wrong = new YamlConfiguration();
            wrong.set("rush-defense." + bad[0], bad[1]);
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong), bad[0] + ": " + bad[1]);
        }
    }
}
