package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/**
 * Bed Hunt (Abel, 12/12), without a server: its loot, the beats of the beds, the fireworks, the end,
 * its times; the survival of the Rago Wilds (13/12): what the map drops, what the workbenches craft,
 * where the game puts its outcrops and its buried chests.
 */
class BedHuntGameTest {

    private static final BedwarsSettings.BedHuntRules RULES = BedwarsSettings.BedHuntRules.DEFAULT;

    @Test
    void theLootIsMadeOfTheItemsOfTheShopOrOfResourcesAndNeverOfABlock() {
        ShopCatalog catalog = ShopCatalog.standard();
        assertEquals(2, BedHuntGame.LOOT.length, "the chests of the buildings, those of the tops and the depths");
        assertEquals(2, BedHuntGame.DRAWS.length);
        List<String> never = Arrays.asList("wool", "ender_pearl", "tnt", "fireball", "bridge_egg", "wood", "end_stone",
                "obsidian", "ladder", "glass", "clay", "popup_tower", "wall", "ramp");
        int[] armours = new int[BedHuntGame.LOOT.length];
        for (int tier = 0; tier < BedHuntGame.LOOT.length; tier++) {
            Set<String> ids = new HashSet<>();
            for (String entry : BedHuntGame.LOOT[tier]) {
                String id = FireballRoyaleGame.lootId(entry);
                boolean armour = FireballRoyaleGame.armourOfLoot(id) > 0;
                Material resource = BedHuntGame.resourceOfLoot(id);
                assertTrue(armour || resource != null || catalog.byId(id) != null,
                        entry + ": an armour, a resource of the workbenches or an item of the shop");
                assertTrue(resource == null || BedHuntGame.resource(resource) >= 0, entry + ": a resource the workbenches take");
                assertFalse(never.contains(id), entry + ": no block, nothing to leave the valley with, nothing that blows up");
                assertTrue(ids.add(id), entry + ": once in its tier");
                assertTrue(FireballRoyaleGame.lootAmount(entry) >= 1, entry);
                armours[tier] = Math.max(armours[tier], FireballRoyaleGame.armourOfLoot(id));
            }
            assertTrue(BedHuntGame.DRAWS[tier] <= BedHuntGame.LOOT[tier].length,
                    "a chest of tier " + (tier + 1) + " never holds the same item twice");
            assertTrue(BedHuntGame.DRAWS[tier] * 2 <= 27, "a chest has room for a second draw (the reveal)");
        }
        assertTrue(BedHuntGame.DRAWS[0] < BedHuntGame.DRAWS[1], "more loot at the tops and in the depths");
        assertEquals(1, armours[0], "chainmail in the buildings");
        assertEquals(2, armours[1], "iron at the tops and in the depths");
        assertFalse(Arrays.asList(BedHuntGame.LOOT[0]).toString().contains("diamond"), "no diamond in the buildings");
        assertTrue(Arrays.asList(BedHuntGame.LOOT[1]).toString().contains("diamond"), "diamonds at the tops and in the depths");
    }

    @Test
    void theOresGiveTheIngotAtOnceWithThePickaxeTheyNeed() {
        assertEquals(Material.IRON_INGOT, BedHuntGame.drop(Material.IRON_ORE, 2).getType(), "no furnace");
        assertEquals(Material.GOLD_INGOT, BedHuntGame.drop(Material.GOLD_ORE, 3).getType());
        assertEquals(Material.DIAMOND, BedHuntGame.drop(Material.DIAMOND_ORE, 3).getType());
        assertEquals(1, BedHuntGame.drop(Material.DIAMOND_ORE, 3).getAmount());
        assertNull(BedHuntGame.tooWeak(Material.IRON_ORE, 2));
        assertTrue(BedHuntGame.tooWeak(Material.IRON_ORE, 1).contains("Stone Pickaxe"), "iron: a stone pickaxe");
        assertTrue(BedHuntGame.tooWeak(Material.GOLD_ORE, 2).contains("Iron Pickaxe"), "gold: an iron pickaxe");
        assertTrue(BedHuntGame.tooWeak(Material.DIAMOND_ORE, 2).contains("Iron Pickaxe"), "diamonds: an iron pickaxe");
        assertNull(BedHuntGame.drop(Material.IRON_ORE, 1));
        for (Material rock : new Material[] {Material.STONE, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.COAL_ORE}) {
            assertNull(BedHuntGame.tooWeak(rock, 0), rock + ": broken by hand");
            assertNull(BedHuntGame.drop(rock, 0), rock + ": nothing by hand");
            assertEquals(Material.COBBLESTONE, BedHuntGame.drop(rock, 1).getType(), rock + ": cobblestone with a pickaxe");
        }
        assertEquals(Material.LOG, BedHuntGame.drop(Material.LOG, 0).getType(), "wood by hand");
        assertEquals(Material.LOG, BedHuntGame.drop(Material.LOG_2, 0).getType(), "the same wood, whatever the tree");
        for (Material nothing : new Material[] {Material.GRASS, Material.DIRT, Material.SAND, Material.GRAVEL, Material.LEAVES,
                Material.LONG_GRASS, Material.CLAY, Material.SANDSTONE}) {
            assertNull(BedHuntGame.drop(nothing, 3), nothing + ": nothing to craft with");
        }
        for (Material kept : new Material[] {Material.WOOD, Material.CHEST, Material.WORKBENCH, Material.BED_BLOCK,
                Material.WOOL, Material.LADDER, Material.FENCE, Material.HAY_BLOCK, Material.GLASS, Material.SNOW_BLOCK}) {
            assertFalse(BedHuntGame.NATURAL.contains(kept), kept + ": not of the ground, the rock or the trees");
        }
        assertEquals(1, BedHuntGame.pickaxeTier(new ItemStack(Material.WOOD_PICKAXE)));
        assertEquals(2, BedHuntGame.pickaxeTier(new ItemStack(Material.STONE_PICKAXE)));
        assertEquals(3, BedHuntGame.pickaxeTier(new ItemStack(Material.IRON_PICKAXE)));
        assertEquals(0, BedHuntGame.pickaxeTier(new ItemStack(Material.IRON_SWORD)));
        assertEquals(0, BedHuntGame.pickaxeTier(null));
    }

    @Test
    void whatStandsOnABlockGoesWithIt() {
        for (Material loose : new Material[] {Material.LONG_GRASS, Material.RED_ROSE, Material.TORCH, Material.RAILS,
                Material.DOUBLE_PLANT, Material.BROWN_MUSHROOM}) {
            assertTrue(BedHuntGame.loose(loose), loose.name());
        }
        for (Material stays : new Material[] {Material.AIR, Material.STONE, Material.BED_BLOCK, Material.WATER,
                Material.STATIONARY_WATER, Material.CHEST, Material.FENCE, Material.LOG}) {
            assertFalse(BedHuntGame.loose(stays), stays.name());
        }
    }

    @Test
    void theWorkbenchCraftsWhatTheResourcesPayAndNothingAsGoodTwice() {
        Set<BedHuntGame.Recipe.Kind> kinds = new HashSet<>();
        for (BedHuntGame.Recipe recipe : BedHuntGame.Recipe.values()) {
            assertEquals(BedHuntGame.RESOURCES.length, recipe.cost.length, recipe.name());
            int total = 0;
            for (int amount : recipe.cost) {
                assertTrue(amount >= 0, recipe.name());
                total += amount;
            }
            assertTrue(total > 0, recipe + " costs something");
            kinds.add(recipe.kind);
        }
        assertEquals(4, kinds.size(), "pickaxes, swords, armours, golden apples");
        // the better, the dearer: iron after stone, diamonds for the best
        assertTrue(BedHuntGame.Recipe.IRON_PICKAXE.cost[2] > 0 && BedHuntGame.Recipe.STONE_PICKAXE.cost[1] > 0);
        assertTrue(BedHuntGame.Recipe.DIAMOND_SWORD.cost[4] > 0 && BedHuntGame.Recipe.DIAMOND_ARMOR.cost[4] > 0);
        assertTrue(BedHuntGame.Recipe.IRON_ARMOR.cost[2] > BedHuntGame.Recipe.CHAINMAIL_ARMOR.cost[2]);
        assertTrue(BedHuntGame.Recipe.GOLDEN_APPLE.cost[3] > 0, "the gold makes the golden apples");

        ItemStack[] inventory = {new ItemStack(Material.LOG, 1), new ItemStack(Material.LOG_2, 1),
            new ItemStack(Material.COBBLESTONE, 3), new ItemStack(Material.IRON_INGOT, 2), null,
            new ItemStack(Material.WOOD_SWORD)};
        int[] have = BedHuntGame.count(inventory);
        assertEquals(2, have[0], "every log is wood");
        assertEquals(3, have[1]);
        assertEquals(2, have[2]);
        assertTrue(BedHuntGame.pays(have, BedHuntGame.Recipe.STONE_PICKAXE.cost));
        assertTrue(BedHuntGame.pays(have, BedHuntGame.Recipe.WOODEN_PICKAXE.cost));
        assertFalse(BedHuntGame.pays(have, BedHuntGame.Recipe.IRON_PICKAXE.cost));
        assertEquals("1 Iron", BedHuntGame.missing(have, BedHuntGame.Recipe.IRON_PICKAXE.cost));
        assertEquals("4 Diamond", BedHuntGame.missing(have, BedHuntGame.Recipe.DIAMOND_ARMOR.cost));

        assertEquals(0, BedHuntGame.bestSword(inventory), "the wooden sword of the kit");
        inventory[4] = new ItemStack(Material.IRON_SWORD);
        assertEquals(2, BedHuntGame.bestSword(inventory));
        assertTrue(BedHuntGame.already(BedHuntGame.Recipe.STONE_SWORD, 0, 2, 0) != null, "not a stone sword over an iron one");
        assertNull(BedHuntGame.already(BedHuntGame.Recipe.DIAMOND_SWORD, 0, 2, 0));
        assertTrue(BedHuntGame.already(BedHuntGame.Recipe.STONE_PICKAXE, 2, 0, 0) != null);
        assertNull(BedHuntGame.already(BedHuntGame.Recipe.IRON_PICKAXE, 2, 0, 0));
        assertTrue(BedHuntGame.already(BedHuntGame.Recipe.CHAINMAIL_ARMOR, 0, 0, 2) != null, "no chainmail over iron");
        assertNull(BedHuntGame.already(BedHuntGame.Recipe.DIAMOND_ARMOR, 0, 0, 2));
        assertNull(BedHuntGame.already(BedHuntGame.Recipe.GOLDEN_APPLE, 3, 3, 3), "golden apples, again and again");
        assertTrue(BedHuntGame.Recipe.values().length <= 2 * ChoiceMenu.ROW, "the workbench's menu holds them in two rows");
    }

    @Test
    void theThingsTheGamePutsStandApart() {
        List<int[]> spots = new ArrayList<>();
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                spots.add(new int[] {x, 66, z});
            }
        }
        List<int[]> used = new ArrayList<>();
        used.add(new int[] {0, 66, 0});
        List<int[]> drawn = BedHuntGame.draw(spots, 8, BedHuntGame.APART, used, new Random(5));
        assertEquals(8, drawn.size());
        assertEquals(9, used.size(), "the spots drawn are used");
        for (int i = 0; i < used.size(); i++) {
            for (int j = i + 1; j < used.size(); j++) {
                int dx = used.get(i)[0] - used.get(j)[0];
                int dz = used.get(i)[2] - used.get(j)[2];
                assertTrue(dx * dx + dz * dz >= BedHuntGame.APART * BedHuntGame.APART, "apart");
            }
        }
        assertTrue(BedHuntGame.draw(spots, 3, 100, used, new Random(5)).isEmpty(), "none where there is no room");
        assertEquals(2, BedHuntGame.only(spots, spot -> spot[0] == 20 && spot[2] >= 19).size());
    }

    @Test
    void theBedsBeatEveryFewSecondsOfTheHuntUntilTheSuddenDeath() {
        int from = 45;
        assertFalse(BedHuntGame.beats(from, from, 20, 540), "not as the hunt begins");
        assertFalse(BedHuntGame.beats(from + 19, from, 20, 540));
        assertTrue(BedHuntGame.beats(from + 20, from, 20, 540), "20 s into the hunt");
        assertTrue(BedHuntGame.beats(from + 40, from, 20, 540));
        assertFalse(BedHuntGame.beats(from + 41, from, 20, 540));
        assertFalse(BedHuntGame.beats(30, from, 20, 540), "never while the beds are hidden");
        assertFalse(BedHuntGame.beats(565, from, 20, 540), "no bed beats once they are gone");
        assertFalse(BedHuntGame.beats(540, 0, 20, 540), "nor at the second they go");
    }

    @Test
    void aFireworkRisesOverTheBedsFromTheRevealToTheSuddenDeath() {
        assertFalse(BedHuntGame.fireworkDue(RULES.revealSeconds - 1, RULES.revealSeconds, RULES.suddenDeath));
        assertTrue(BedHuntGame.fireworkDue(RULES.revealSeconds, RULES.revealSeconds, RULES.suddenDeath), "at the reveal");
        assertFalse(BedHuntGame.fireworkDue(RULES.revealSeconds + 1, RULES.revealSeconds, RULES.suddenDeath));
        assertTrue(BedHuntGame.fireworkDue(RULES.revealSeconds + BedHuntGame.FIREWORK_SECONDS, RULES.revealSeconds,
                RULES.suddenDeath), "every " + BedHuntGame.FIREWORK_SECONDS + " s");
        assertFalse(BedHuntGame.fireworkDue(RULES.suddenDeath, RULES.revealSeconds, RULES.suddenDeath), "none once the beds go");
        assertEquals(0, (RULES.suddenDeath - RULES.revealSeconds) % BedHuntGame.FIREWORK_SECONDS,
                "the last firework 10 s before the beds go");
    }

    @Test
    void atTheEndTheTeamWithTheMostPlayersLeftWinsThenTheOneWithTheMostKills() {
        Map<String, Integer> left = new LinkedHashMap<>();
        Map<String, Integer> kills = new LinkedHashMap<>();
        assertNull(BedHuntGame.ahead(left, kills), "no team");
        left.put("red", 2);
        left.put("blue", 1);
        kills.put("red", 0);
        kills.put("blue", 5);
        assertEquals("red", BedHuntGame.ahead(left, kills), "two players left against one, kills or not");
        left.put("blue", 2);
        assertEquals("blue", BedHuntGame.ahead(left, kills), "as many players left: the most kills");
        kills.put("red", 5);
        assertNull(BedHuntGame.ahead(left, kills), "as many players and as many kills: a draw");
        kills.remove("red");
        assertEquals("blue", BedHuntGame.ahead(left, kills), "no kill counted: none");
    }

    @Test
    void aBedTakesThePlaceOfAirAndOfThePlantsOfTheGroundOnly() {
        for (Material free : new Material[] {Material.AIR, Material.LONG_GRASS, Material.YELLOW_FLOWER, Material.RED_ROSE,
                Material.DEAD_BUSH}) {
            assertTrue(BedHuntGame.replaceable(free), free.name());
        }
        for (Material full : new Material[] {Material.STONE, Material.GRASS, Material.WATER, Material.STATIONARY_WATER,
                Material.LEAVES, Material.CHEST, Material.BED_BLOCK, Material.SNOW, Material.LOG}) {
            assertFalse(BedHuntGame.replaceable(full), full.name());
        }
    }

    @Test
    void theTimesComeOneAfterTheOther() {
        assertTrue(RULES.hideSeconds < RULES.revealSeconds && RULES.revealSeconds < RULES.suddenDeath
                && RULES.suddenDeath < RULES.duration);
        assertTrue(RULES.duration - 60 > RULES.suddenDeath, "the minute left is told after the sudden death");
        assertTrue(RULES.heartbeatSeconds < RULES.revealSeconds - RULES.hideSeconds, "the beds beat before they are shown");
        assertTrue(RULES.killRevealSeconds > 0, "a kill shows the victim's bed a while");
    }
}
