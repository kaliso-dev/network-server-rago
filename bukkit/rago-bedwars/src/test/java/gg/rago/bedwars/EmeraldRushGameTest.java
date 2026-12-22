package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Emerald Rush+ (Abel, 2/12), without a server: lives for emeralds, the shop in lives, the kit, the settings. */
class EmeraldRushGameTest {

    private static final BedwarsSettings.EmeraldRushRules RUSH = BedwarsSettings.EmeraldRushRules.DEFAULT;

    @Test
    void emeraldsBroughtBackMakeLivesAndTheRestWaits() {
        assertEquals("[1, 0]", Arrays.toString(EmeraldRushGame.livesFor(0, 2, 2)), "2 emeralds: a life");
        assertEquals("[0, 1]", Arrays.toString(EmeraldRushGame.livesFor(0, 1, 2)), "1 emerald waits for the next");
        assertEquals("[1, 0]", Arrays.toString(EmeraldRushGame.livesFor(1, 1, 2)), "with the one waiting: a life");
        assertEquals("[3, 1]", Arrays.toString(EmeraldRushGame.livesFor(1, 6, 2)));
        assertEquals("[5, 0]", Arrays.toString(EmeraldRushGame.livesFor(0, 5, 1)));
    }

    @Test
    void theShopIsInTheShopAndCostsLives() {
        ShopCatalog standard = ShopCatalog.standard();
        for (String id : RUSH.shop.keySet()) {
            assertNotNull(standard.byId(id), id + ": an item of the shop");
            assertTrue(RUSH.shop.get(id) >= 1, id + ": at least a life");
        }
        ShopCatalog rush = standard.only(RUSH.shop.keySet());
        assertTrue(rush.reduced());
        assertNull(rush.byId("bow"), "no bow");
        assertNotNull(rush.byId("jump"), "the jump boost of the vault");
        assertNotNull(rush.byId("tnt"));
        assertNotNull(rush.byId("fireball"), "fireballs and TNT for the structures of the map (Abel, 13/12)");
    }

    @Test
    void eachLifeStartsWithTheKitOfAbel() {
        // « il faut un quit de base, 64 block Pioche en Bois et épée en bois » (Abel, 13/12)
        assertEquals(64, RUSH.startWool, "64 wool of the team");
        assertEquals(0, EmeraldRushGame.kitPickaxe(-1), "no pickaxe bought: the wooden one");
        assertEquals(0, EmeraldRushGame.kitPickaxe(0), "the wooden one kept after a death");
        assertEquals(2, EmeraldRushGame.kitPickaxe(2), "one bought kept, a tier lost at each death as in Bed Wars");
        ShopCatalog rush = ShopCatalog.standard().only(RUSH.shop.keySet());
        assertEquals(Material.WOOD_PICKAXE, rush.pickaxes().get(0).material(), "tier 0: the wooden pickaxe");
        assertEquals(Material.IRON_PICKAXE, rush.pickaxes().get(1).material(), "the first one the shop sells then");
        assertEquals(0, rush.pickaxes().get(0).tier());
    }

    @Test
    void theSettingsAndTheirBounds() {
        BedwarsSettings.EmeraldRushRules read = BedwarsSettings.read(new YamlConfiguration()).emeraldRush();
        assertEquals(5, read.startLives);
        assertEquals(2, read.emeraldsPerLife);
        assertEquals(600, read.overtime);
        assertEquals(900, read.end);
        assertEquals(64, read.startWool, "64 wool in the kit of each life (Abel, 13/12)");
        assertEquals(RUSH.shop, read.shop);
        YamlConfiguration config = new YamlConfiguration();
        config.set("emerald-rush.vies-depart", 3);
        config.set("emerald-rush.boutique.wool", 2);
        config.set("emerald-rush.boutique.tnt", 4);
        BedwarsSettings.EmeraldRushRules changed = BedwarsSettings.read(config).emeraldRush();
        assertEquals(3, changed.startLives);
        assertEquals(Arrays.asList("wool", "tnt"), Arrays.asList(changed.shop.keySet().toArray()), "the shop of the config, in its order");
        assertEquals(4, (int) changed.shop.get("tnt"));
        for (Object[] bad : new Object[][] {{"vies-depart", 0}, {"emeraudes-par-vie", 0}, {"milieu-secondes", 0},
                {"retour-bloc-secondes", 4}, {"overtime-secondes", 59}, {"fin-secondes", 599}, {"laine-depart", 65},
                {"boutique.wool", 51}}) {
            YamlConfiguration wrong = new YamlConfiguration();
            wrong.set("emerald-rush." + bad[0], bad[1]);
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong), bad[0] + ": " + bad[1]);
        }
    }
}
