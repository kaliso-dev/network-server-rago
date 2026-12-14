package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.bukkit.enchantments.Enchantment;
import org.junit.jupiter.api.Test;

/** Rush to Mid (Abel, 13/12): its coins and its shop, without a server. */
class RushToMidGameTest {

    private static final BedwarsSettings.RushToMidRules RULES = BedwarsSettings.RushToMidRules.DEFAULT;

    private static String text(int[] coins) {
        return Arrays.toString(coins);
    }

    @Test
    void aRoundPaysEveryoneAndMoreToWhoLostIt() {
        assertEquals(text(new int[] {32, 4, 1}), text(RushToMidGame.income(RULES, true)), "24/3/1 and 8/1 for the win");
        assertEquals(text(new int[] {40, 5, 2}), text(RushToMidGame.income(RULES, false)), "24/3/1 and 16/2/1 for the loss");
        assertTrue(RushToMidGame.income(RULES, false)[0] > RushToMidGame.income(RULES, true)[0],
                "who lost gets more than who won: the holds get longer, they can come back");
        assertEquals(text(new int[] {24, 3, 1}), text(RULES.perRound), "the settings are not changed by a round");
        assertEquals(text(new int[] {8, 0, 0}), text(RULES.kill), "a kill pays its author");
    }

    @Test
    void theShopSellsWhatMakesAFightForTheMid() {
        ShopCatalog standard = ShopCatalog.standard();
        for (String id : RULES.shop) {
            assertNotNull(standard.byId(id), id + ": an item of the shop of Bed Wars");
        }
        ShopCatalog shop = standard.only(RULES.shop);
        assertTrue(shop.reduced());
        assertEquals(RULES.shop.size(), shop.all().size(), "every item listed, once");
        for (String id : Arrays.asList("fireball", "tnt", "ender_pearl", "golden_apple", "wool", "iron_sword", "chainmail")) {
            assertNotNull(shop.byId(id), id);
        }
        // no knockback but the server's own (its fireball and TNT): no stick, no Punch bow
        List<Enchantment> knockback = Arrays.asList(Enchantment.KNOCKBACK, Enchantment.ARROW_KNOCKBACK);
        for (ShopItem item : shop.all()) {
            assertTrue(!knockback.contains(item.enchantment()) && !knockback.contains(item.second()), item.id());
        }
        assertNull(shop.byId("stick"));
        assertNull(shop.byId("bow"));
    }

    @Test
    void theFirstBankBuysSomethingAndTheBankGrowsToThePearl() {
        int[] bank = RULES.start.clone();
        ShopItem chainmail = ShopCatalog.standard().byId("chainmail");
        ShopItem apple = ShopCatalog.standard().byId("golden_apple");
        assertTrue(bank[0] >= chainmail.price() && bank[1] >= apple.price(), "the first round: armour, or an apple and blocks");
        ShopItem pearl = ShopCatalog.standard().byId("ender_pearl");
        assertEquals(ShopItem.Currency.EMERALD, pearl.currency());
        // two rounds lost, nothing spent: the pearl
        EcoRoundsGame.add(bank, RushToMidGame.income(RULES, false), 2);
        assertTrue(bank[2] >= pearl.price(), "two rounds lost: " + text(bank));
    }
}
