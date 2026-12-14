package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Fireball Royale (Abel, 12/12), without a server: its loot, its rewards, its recharge, its zone, its settings. */
class FireballRoyaleGameTest {

    private static final BedwarsSettings.FireballRoyaleRules RULES = BedwarsSettings.FireballRoyaleRules.DEFAULT;

    @Test
    void theLootIsMadeOfTheItemsOfTheShop() {
        ShopCatalog catalog = ShopCatalog.standard();
        assertEquals(3, FireballRoyaleGame.LOOT.length, "the islands, the diamonds, the middle");
        assertEquals(3, FireballRoyaleGame.DRAWS.length);
        for (int tier = 0; tier < FireballRoyaleGame.LOOT.length; tier++) {
            Set<String> ids = new HashSet<>();
            for (String entry : FireballRoyaleGame.LOOT[tier]) {
                String id = FireballRoyaleGame.lootId(entry);
                assertNotNull(catalog.byId(id), entry + ": an item of the shop");
                assertTrue(ids.add(id), entry + ": once in its tier");
                assertTrue(FireballRoyaleGame.lootAmount(entry) >= 1, entry);
            }
            assertTrue(FireballRoyaleGame.DRAWS[tier] <= FireballRoyaleGame.LOOT[tier].length,
                    "a chest of tier " + (tier + 1) + " never holds the same item twice");
            assertTrue(FireballRoyaleGame.DRAWS[tier] <= 27, "a chest holds them all");
        }
        assertTrue(FireballRoyaleGame.DRAWS[0] < FireballRoyaleGame.DRAWS[1] && FireballRoyaleGame.DRAWS[1] < FireballRoyaleGame.DRAWS[2],
                "the farther, the more loot");
        assertEquals("fireball", FireballRoyaleGame.lootId("fireball 2"));
        assertEquals(2, FireballRoyaleGame.lootAmount("fireball 2"));
        assertEquals("golden_apple", FireballRoyaleGame.lootId("golden_apple"));
        assertEquals(1, FireballRoyaleGame.lootAmount("golden_apple"), "one when none is written");
    }

    @Test
    void theLootGivesWhatTheKitOfBedFightHasNot() {
        Set<String> kit = new HashSet<>();
        for (String item : BedFightGame.KIT) {
            kit.add(item.split(" ")[0]);
        }
        assertTrue(kit.containsAll(Arrays.asList("WOOD_SWORD", "WOOD_PICKAXE", "WOOD_AXE", "SHEARS", "WOOL")),
                "each life: the kit of Bed Fight");
        Set<String> island = new HashSet<>();
        for (String entry : FireballRoyaleGame.LOOT[0]) {
            island.add(FireballRoyaleGame.lootId(entry));
        }
        assertFalse(island.contains("shears"), "the shears are in the kit");
        assertTrue(island.contains("end_stone"), "end stone on the islands: a fireball never breaks it");
        Set<String> tower = new HashSet<>();
        for (String entry : FireballRoyaleGame.LOOT[1]) {
            tower.add(FireballRoyaleGame.lootId(entry));
        }
        assertTrue(tower.contains("glass"), "blast-proof glass on the watchtowers");
    }

    @Test
    void eachTierHasItsArmourWornOnceTakenAndABedGivesABetterOne() {
        int[] armours = new int[FireballRoyaleGame.LOOT.length];
        for (int tier = 0; tier < FireballRoyaleGame.LOOT.length; tier++) {
            for (String entry : FireballRoyaleGame.LOOT[tier]) {
                armours[tier] = Math.max(armours[tier], FireballRoyaleGame.armourOfLoot(FireballRoyaleGame.lootId(entry)));
            }
        }
        assertEquals(Arrays.asList(1, 2, 3), Arrays.asList(armours[0], armours[1], armours[2]),
                "chainmail on the islands, iron at the diamonds, diamond in the middle");
        assertEquals(1, FireballRoyaleGame.armourTier(Material.CHAINMAIL_BOOTS));
        assertEquals(2, FireballRoyaleGame.armourTier(Material.IRON_BOOTS));
        assertEquals(3, FireballRoyaleGame.armourTier(Material.DIAMOND_BOOTS));
        assertEquals(0, FireballRoyaleGame.armourTier(Material.LEATHER_BOOTS), "the leather of the kit is no loot");
        assertEquals(0, FireballRoyaleGame.armourTier(Material.FIREBALL));
        assertEquals(0, FireballRoyaleGame.armourOfLoot("fireball"));
        assertEquals(1, FireballRoyaleGame.armourAfterBed(0), "leather, then chainmail");
        assertEquals(3, FireballRoyaleGame.armourAfterBed(2));
        assertEquals(FireballRoyaleGame.TOP_ARMOUR, FireballRoyaleGame.armourAfterBed(3), "diamond at most");
    }

    @Test
    void theFireballsAndTheWoolComeBackUpToTheirMost() {
        assertEquals(1, FireballRoyaleGame.toGive(1, RULES.fireballsMax, 0));
        assertEquals(1, FireballRoyaleGame.toGive(1, RULES.fireballsMax, RULES.fireballsMax - 1));
        assertEquals(0, FireballRoyaleGame.toGive(1, RULES.fireballsMax, RULES.fireballsMax), "full: nothing");
        assertEquals(0, FireballRoyaleGame.toGive(1, RULES.fireballsMax, RULES.fireballsMax + 5), "more from kills: kept, nothing more");
        assertEquals(8, FireballRoyaleGame.toGive(RULES.woolGiven, RULES.woolMax, 10));
        assertEquals(4, FireballRoyaleGame.toGive(RULES.woolGiven, RULES.woolMax, RULES.woolMax - 4), "up to the most");
        assertEquals(0, FireballRoyaleGame.toGive(0, RULES.woolMax, 0), "0 given: none");
    }

    @Test
    void theZoneHoldsTheWholeMapThenClosesOnItsMiddle() {
        List<MapPoint> points = Arrays.asList(new MapPoint(-60.5, 65, 0.5, 0f, 0f), new MapPoint(60.5, 65, 0.5, 0f, 0f),
                new MapPoint(0.5, 65, -40.5, 0f, 0f), new MapPoint(0.5, 65, 40.5, 0f, 0f), new MapPoint(20, 70, 20, 0f, 0f));
        double[] zone = FireballRoyaleGame.zone(points, FireballRoyaleGame.ZONE_MARGIN);
        assertEquals(0, zone[0], 1e-9, "the middle between the farthest points");
        assertEquals(0, zone[1], 1e-9);
        assertEquals(121 + 2 * FireballRoyaleGame.ZONE_MARGIN, zone[2], 1e-9, "the widest side, and the margin around");
        for (MapPoint point : points) {
            assertFalse(FireballRoyaleGame.outside(point.x(), point.z(), zone[0], zone[1], zone[2]), "everyone inside at first");
        }
        assertTrue(FireballRoyaleGame.outside(11, 0, 0, 0, 20), "out of a zone of 20");
        assertTrue(FireballRoyaleGame.outside(0, -10.5, 0, 0, 20));
        assertFalse(FireballRoyaleGame.outside(9.9, -9.9, 0, 0, 20), "in a corner, still in");
        assertFalse(FireballRoyaleGame.outside(105, 95, 100, 100, 20), "around its own middle");
        double[] empty = FireballRoyaleGame.zone(Collections.<MapPoint>emptyList(), 12);
        assertEquals(24, empty[2], 1e-9, "a map with no point: the margin alone");
    }

    @Test
    void theSidebarShowsTheNextStep() {
        assertTrue(FireballRoyaleGame.next(RULES, 0).contains("Middle chests in"), "first the middle chests");
        assertTrue(FireballRoyaleGame.next(RULES, 0).endsWith("2:00"));
        assertTrue(FireballRoyaleGame.next(RULES, 120).contains("Sudden death in"), "then the sudden death");
        assertTrue(FireballRoyaleGame.next(RULES, 120).endsWith("3:00"));
        assertTrue(FireballRoyaleGame.next(RULES, 300).contains("Ends in"), "then the end");
        assertTrue(FireballRoyaleGame.next(RULES, 300).endsWith("5:00"));
        assertTrue(FireballRoyaleGame.next(RULES, 700).endsWith("0:00"), "never under 0");
    }

    @Test
    void theSettingsAndTheirBounds() {
        BedwarsSettings.FireballRoyaleRules rules = BedwarsSettings.fireballRoyale(new YamlConfiguration());
        assertEquals(3, rules.fireballsStart, "a choice of Claude");
        assertEquals(6, rules.fireballsMax);
        assertEquals(8, rules.rechargeSeconds);
        assertEquals(0, rules.woolStart, "the kit of Bed Fight brings its 64 wool (14/12)");
        assertEquals(8, rules.woolGiven);
        assertEquals(64, rules.woolMax);
        assertEquals(3, rules.fireballsPerKill);
        assertEquals(120, rules.middleChests, "the middle chests at 2:00");
        assertEquals(300, rules.suddenDeath, "the sudden death at 5:00");
        assertEquals(180, rules.zoneClosing);
        assertEquals(20, rules.zoneFinal);
        assertEquals(2, rules.zoneDamage, "a heart a second out of the zone");
        assertEquals(600, rules.duration, "10 minutes at most");
        assertTrue(rules.middleChests < rules.suddenDeath && rules.suddenDeath + rules.zoneClosing < rules.duration,
                "the middle chests, the sudden death and the zone closed before the end");
        YamlConfiguration config = new YamlConfiguration();
        config.set("fireball-royale.boules-depart", 0);
        config.set("fireball-royale.coffres-milieu-secondes", 0);
        rules = BedwarsSettings.fireballRoyale(config);
        assertEquals(0, rules.fireballsStart);
        assertEquals(0, rules.middleChests, "the middle chests from the start");
        String[][] wrong = {{"boules-depart", "-1"}, {"boules-depart", "17"}, {"boules-max", "0"}, {"boules-max", "33"},
            {"recharge-secondes", "1"}, {"recharge-secondes", "61"}, {"laine-depart", "65"}, {"laine-recharge", "-1"},
            {"laine-max", "257"}, {"boules-par-kill", "17"}, {"coffres-milieu-secondes", "-1"},
            {"coffres-milieu-secondes", "1801"}, {"mort-subite-secondes", "29"}, {"mort-subite-secondes", "3601"},
            {"zone-fermeture-secondes", "9"}, {"zone-fermeture-secondes", "601"}, {"zone-taille-finale", "3"},
            {"zone-taille-finale", "201"}, {"zone-degats", "0"}, {"zone-degats", "21"}, {"duree-secondes", "119"},
            {"duree-secondes", "3601"}};
        for (String[] value : wrong) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.set("fireball-royale." + value[0], Integer.parseInt(value[1]));
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> BedwarsSettings.fireballRoyale(bad), value[0] + " " + value[1]);
            assertTrue(error.getMessage().startsWith("fireball-royale." + value[0]), error.getMessage());
        }
    }
}
