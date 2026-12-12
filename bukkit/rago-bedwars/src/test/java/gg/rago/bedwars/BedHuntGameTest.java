package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** Bed Hunt (Abel, 12/12), without a server: its loot, the beats of the beds, the fireworks, the end, its times. */
class BedHuntGameTest {

    private static final BedwarsSettings.BedHuntRules RULES = BedwarsSettings.BedHuntRules.DEFAULT;

    @Test
    void theLootIsMadeOfTheItemsOfTheShopAndNeverOfABlock() {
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
                assertTrue(armour || catalog.byId(id) != null, entry + ": an armour or an item of the shop");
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
