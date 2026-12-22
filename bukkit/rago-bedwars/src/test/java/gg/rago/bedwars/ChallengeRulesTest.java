package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.lobby.api.Challenge;
import java.util.Arrays;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ChallengeRulesTest {

    private final ShopCatalog catalog = ShopCatalog.standard();
    private final ChallengeRules rules = new ChallengeRules(catalog);

    @Test
    void theShopSellsEachChallengeWhatItAllows() {
        assertEquals("Challenge No Armour: no armour for you!", rules.shopRefusal(Challenge.NO_ARMOUR, catalog.byId("chainmail")));
        assertNotNull(rules.shopRefusal(Challenge.NO_ARMOUR, catalog.byId("diamond_boots")));
        assertNull(rules.shopRefusal(Challenge.NO_ARMOUR, catalog.byId("stone_sword")));
        assertNull(rules.shopRefusal(Challenge.WOOL_ONLY, catalog.byId("wool")), "wool, its only block");
        for (String block : Arrays.asList("clay", "glass", "end_stone", "ladder", "plank", "obsidian")) {
            assertEquals("Challenge Wool Only: wool is your only block!", rules.shopRefusal(Challenge.WOOL_ONLY,
                    catalog.byId(block)), block);
        }
        for (String sword : Arrays.asList("stone_sword", "iron_sword", "diamond_sword")) {
            assertNotNull(rules.shopRefusal(Challenge.WOODEN_SWORD, catalog.byId(sword)), sword);
        }
        assertNull(rules.shopRefusal(Challenge.WOODEN_SWORD, catalog.byId("stick")), "the knockback stick is no sword");
        for (String utility : Arrays.asList("golden_apple", "fireball", "tnt", "ender_pearl", "water", "sponge", "bedbug",
                "bridge_egg", "milk", "tower")) {
            assertNotNull(rules.shopRefusal(Challenge.NO_UTILITY, catalog.byId(utility)), utility);
        }
        assertNull(rules.shopRefusal(Challenge.NO_UTILITY, catalog.byId("bow")), "a bow is no utility");
        assertNull(rules.shopRefusal(Challenge.NO_UTILITY, catalog.byId("speed")), "nor a potion");
        assertNotNull(rules.shopRefusal(Challenge.NO_TOOLS, catalog.byId("shears")));
        for (ShopItem tool : catalog.pickaxes()) {
            assertNotNull(rules.shopRefusal(Challenge.NO_TOOLS, tool), tool.id());
        }
        for (ShopItem tool : catalog.axes()) {
            assertNotNull(rules.shopRefusal(Challenge.NO_TOOLS, tool), tool.id());
        }
        assertNotNull(rules.shopRefusal(Challenge.IRON_AND_GOLD, catalog.byId("obsidian")), "paid in emeralds");
        assertNotNull(rules.shopRefusal(Challenge.IRON_AND_GOLD, catalog.byId("diamond_sword")));
        assertNull(rules.shopRefusal(Challenge.IRON_AND_GOLD, catalog.byId("iron_sword")), "paid in gold");
        for (Challenge free : Arrays.asList(Challenge.OPEN_BED, Challenge.NO_UPGRADES, Challenge.ONE_LIFE, Challenge.SPEEDRUN)) {
            for (ShopItem item : catalog.all()) {
                assertNull(rules.shopRefusal(free, item), free + ": the whole shop, " + item.id());
            }
        }
        assertNull(rules.shopRefusal(null, catalog.byId("obsidian")), "no challenge, the whole shop");
    }

    @Test
    void whatEachChallengeDoesNotLetThePlayerHold() {
        for (Material block : Arrays.asList(Material.STAINED_CLAY, Material.STAINED_GLASS, Material.ENDER_STONE, Material.LADDER,
                Material.WOOD, Material.OBSIDIAN)) {
            assertTrue(rules.forbids(Challenge.WOOL_ONLY, block), block.name());
        }
        assertFalse(rules.forbids(Challenge.WOOL_ONLY, Material.WOOL));
        assertFalse(rules.blocks().contains(Material.WOOL));
        assertTrue(rules.forbids(Challenge.WOODEN_SWORD, Material.STONE_SWORD));
        assertTrue(rules.forbids(Challenge.WOODEN_SWORD, Material.DIAMOND_SWORD));
        assertFalse(rules.forbids(Challenge.WOODEN_SWORD, Material.WOOD_SWORD));
        assertFalse(rules.forbids(Challenge.WOODEN_SWORD, Material.STICK));
        for (Material utility : Arrays.asList(Material.FIREBALL, Material.TNT, Material.ENDER_PEARL, Material.GOLDEN_APPLE,
                Material.EGG, Material.CHEST, Material.WATER_BUCKET)) {
            assertTrue(rules.forbids(Challenge.NO_UTILITY, utility), utility.name());
        }
        assertFalse(rules.forbids(Challenge.NO_UTILITY, Material.BOW));
        for (Material tool : Arrays.asList(Material.SHEARS, Material.WOOD_PICKAXE, Material.DIAMOND_PICKAXE, Material.STONE_AXE,
                Material.DIAMOND_AXE)) {
            assertTrue(rules.forbids(Challenge.NO_TOOLS, tool), tool.name());
        }
        assertTrue(rules.forbids(Challenge.IRON_AND_GOLD, Material.DIAMOND));
        assertTrue(rules.forbids(Challenge.IRON_AND_GOLD, Material.EMERALD));
        assertFalse(rules.forbids(Challenge.IRON_AND_GOLD, Material.GOLD_INGOT));
        assertFalse(rules.forbids(Challenge.IRON_AND_GOLD, Material.IRON_INGOT));
        assertFalse(rules.forbids(Challenge.NO_ARMOUR, Material.DIAMOND_BOOTS), "worn, not held: the game takes it off");
        for (Challenge free : Arrays.asList(Challenge.OPEN_BED, Challenge.NO_UPGRADES, Challenge.ONE_LIFE, Challenge.SPEEDRUN)) {
            assertFalse(rules.forbids(free, Material.TNT), free.name());
        }
        assertFalse(rules.forbids(null, Material.TNT));
        assertFalse(rules.forbids(Challenge.NO_UTILITY, null));
    }

    @Test
    void theUpgradesTheBedAndWhatKeepsAChallenge() {
        assertTrue(ChallengeRules.refusesUpgrades(Challenge.NO_UPGRADES));
        assertTrue(ChallengeRules.refusesUpgrades(Challenge.IRON_AND_GOLD), "upgrades and traps are paid in diamonds");
        assertFalse(ChallengeRules.refusesUpgrades(Challenge.NO_ARMOUR));
        assertFalse(ChallengeRules.refusesUpgrades(null));
        assertEquals("Challenge No Upgrades: no team upgrade or trap for you!", ChallengeRules.refusal(Challenge.NO_UPGRADES));
        assertEquals("Challenge Open Bed: no blocks near your own bed!", ChallengeRules.refusal(Challenge.OPEN_BED));
        // the open bed: 4 blocks every way from the block of the bed
        MapPoint bed = new MapPoint(10.5, 64, -3.5, 0f, 0f);
        assertTrue(ChallengeRules.nearBed(bed, 14, 68, -8), "4 blocks every way");
        assertTrue(ChallengeRules.nearBed(bed, 6, 60, 0));
        assertFalse(ChallengeRules.nearBed(bed, 15, 64, -4), "5 blocks aside");
        assertFalse(ChallengeRules.nearBed(bed, 10, 69, -4), "5 blocks up");
        assertFalse(ChallengeRules.nearBed(bed, 10, 64, 1));
        assertFalse(ChallengeRules.nearBed(null, 10, 64, -4));
        // kept: won against teams beaten in play, standing and here; the speedrun within 10 minutes
        assertTrue(ChallengeRules.kept(Challenge.NO_ARMOUR, true, true, true, true, 3_000));
        assertFalse(ChallengeRules.kept(Challenge.NO_ARMOUR, false, true, true, true, 60), "lost");
        assertFalse(ChallengeRules.kept(Challenge.NO_ARMOUR, true, false, true, true, 60), "out of the game");
        assertFalse(ChallengeRules.kept(Challenge.NO_ARMOUR, true, true, false, true, 60), "gone from the game");
        assertFalse(ChallengeRules.kept(Challenge.NO_ARMOUR, true, true, true, false, 60), "not beaten in play: they left");
        assertTrue(ChallengeRules.kept(Challenge.SPEEDRUN, true, true, true, true, 600));
        assertFalse(ChallengeRules.kept(Challenge.SPEEDRUN, true, true, true, true, 601));
        assertFalse(ChallengeRules.kept(null, true, true, true, true, 60));
    }

    @Test
    void fifteenSecondsToChooseByDefault() throws Exception {
        assertEquals(3, ChallengesGame.READY_COUNTDOWN, "3 seconds once everyone has chosen");
        assertEquals(15, BedwarsSettings.read(new YamlConfiguration()).challengesChoiceSeconds());
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("challenges:\n  secondes-choix: 30\n");
        assertEquals(30, BedwarsSettings.read(config).challengesChoiceSeconds());
        for (String wrong : Arrays.asList("4", "61")) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("challenges:\n  secondes-choix: " + wrong + "\n");
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(bad), wrong);
        }
    }
}
