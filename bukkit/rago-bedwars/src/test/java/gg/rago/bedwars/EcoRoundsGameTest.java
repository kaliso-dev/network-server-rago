package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Eco Rounds (Abel, 2/12: Bed Fight Economy reworked), without a server. */
class EcoRoundsGameTest {

    private static final BedwarsSettings.EcoRules ECO = BedwarsSettings.EcoRules.DEFAULT;

    private static String text(int[] coins) {
        return Arrays.toString(coins);
    }

    @Test
    void aRoundPaysMoreToWhoLostItAndMoreForEachOneLostInARow() {
        assertEquals(text(new int[] {32, 4, 0}), text(EcoRoundsGame.income(ECO, EcoRoundsGame.WON, 0)), "24/3 and 8/1 for the win");
        assertEquals(text(new int[] {24, 3, 0}), text(EcoRoundsGame.income(ECO, EcoRoundsGame.NOBODY, 2)), "nobody won: the round alone");
        assertEquals(text(new int[] {40, 5, 0}), text(EcoRoundsGame.income(ECO, EcoRoundsGame.LOST, 1)));
        assertEquals(text(new int[] {56, 7, 0}), text(EcoRoundsGame.income(ECO, EcoRoundsGame.LOST, 2)));
        assertEquals(text(new int[] {72, 9, 0}), text(EcoRoundsGame.income(ECO, EcoRoundsGame.LOST, 3)));
        assertEquals(text(new int[] {72, 9, 0}), text(EcoRoundsGame.income(ECO, EcoRoundsGame.LOST, 7)), "3 rounds lost counted at most");
        assertTrue(EcoRoundsGame.income(ECO, EcoRoundsGame.LOST, 1)[0] > EcoRoundsGame.income(ECO, EcoRoundsGame.WON, 0)[0],
                "who lost gets more than who won: to come back");
        assertEquals(text(new int[] {24, 3, 0}), text(ECO.perRound), "the settings are not changed by a round");
    }

    @Test
    void coinsAddUpAndRead() {
        int[] bank = {1, 2, 3};
        EcoRoundsGame.add(bank, new int[] {4, 0, 1}, 2);
        assertEquals(text(new int[] {9, 2, 5}), text(bank));
        assertTrue(EcoRoundsGame.empty(new int[3]));
        assertFalse(EcoRoundsGame.empty(new int[] {0, 0, 1}));
        assertEquals("nothing", EcoRoundsGame.describe(new int[3]));
        String described = ChatColor.stripColor(EcoRoundsGame.describe(new int[] {24, 0, 1}));
        assertTrue(described.contains("24") && described.contains("Iron") && described.contains("1 Emerald")
                && !described.contains("Gold"), described);
        String line = ChatColor.stripColor(EcoRoundsGame.shortCoins(new int[] {32, 4, 0}));
        assertEquals("32 iron 4 gold", line, "no emerald: not shown");
        assertEquals("0 iron", ChatColor.stripColor(EcoRoundsGame.shortCoins(new int[3])));
        assertTrue(("Bank: " + EcoRoundsGame.shortCoins(new int[] {999, 999, 999})).length() <= 36,
                "the line of the bank fits in the sidebar");
    }

    @Test
    void theShopOfAFirstRushIsInTheShop() {
        ShopCatalog standard = ShopCatalog.standard();
        for (String id : ECO.shop) {
            assertNotNull(standard.byId(id), id + ": an item of the shop");
        }
        ShopCatalog eco = standard.only(ECO.shop);
        assertTrue(eco.reduced());
        assertEquals(null, eco.byId("bow"), "no bow in a first rush");
        assertNotNull(eco.byId("fireball"));
        assertFalse(eco.pickaxes().isEmpty(), "the pickaxe tier after tier");
    }

    @Test
    void theSettingsAndTheirBounds() {
        BedwarsSettings.EcoRules read = BedwarsSettings.read(new YamlConfiguration()).eco();
        assertEquals(4, read.toWin);
        assertEquals(text(new int[] {64, 8, 1}), text(read.fixed));
        YamlConfiguration config = new YamlConfiguration();
        config.set("eco-rounds.depart", Arrays.asList(48, 6, 1));
        config.set("eco-rounds.boutique", Arrays.asList("wool", "stone_sword"));
        config.set("eco-rounds.manches-pour-gagner", 3);
        BedwarsSettings.EcoRules changed = BedwarsSettings.read(config).eco();
        assertEquals(text(new int[] {48, 6, 1}), text(changed.start));
        assertEquals(Arrays.asList("wool", "stone_sword"), changed.shop);
        assertEquals(3, changed.toWin);
        for (Object[] bad : new Object[][] {{"depart", Arrays.asList(1, 2)}, {"kill", Arrays.asList(1, -1, 0)},
                {"lit", Arrays.asList(1000, 0, 0)}, {"manches-pour-gagner", 10}, {"manches-pour-gagner", 0},
                {"secondes-achat", 2}, {"boutique", Arrays.asList()}, {"defaites-max", 0}, {"fin-manche", 60}}) {
            YamlConfiguration wrong = new YamlConfiguration();
            wrong.set("eco-rounds." + bad[0], bad[1]);
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong), bad[0] + ": " + bad[1]);
        }
    }
}
