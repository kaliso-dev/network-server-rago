package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class GameItemTest {

    @Test
    void eachItemHasItsOwnIdReadBackAsTheConfigAndTheCommandWriteIt() {
        Set<String> ids = new HashSet<>(GameItem.ids());
        assertEquals(GameItem.values().length, ids.size(), "no two items share an id");
        for (GameItem item : GameItem.values()) {
            assertSame(item, GameItem.byId(item.id));
            assertSame(item, GameItem.byId(item.id.toUpperCase().replace('_', '-')), "Wind-Charge too");
        }
        assertNull(GameItem.byId("wind_boost"), "the Wind Boost is not one of them");
        assertNull(GameItem.byId(null));
    }

    @Test
    void anItemIsKnownByItsMaterialAndItsName() {
        for (GameItem item : GameItem.values()) {
            Material material = GameItem.materialOf(item);
            assertSame(item, GameItem.named(material, item.displayName()));
            assertSame(item, GameItem.named(material, item.displayName() + ChatColor.GRAY + " (right click)"));
            assertNull(GameItem.named(material, ChatColor.stripColor(item.displayName())), "its colour too");
            assertNull(GameItem.named(Material.STONE, item.displayName()), "its material too");
        }
        // the Wind Charge and the Smoke Bomb share their material: their names tell them apart
        assertEquals(GameItem.materialOf(GameItem.WIND_CHARGE), GameItem.materialOf(GameItem.SMOKE_BOMB));
        assertNull(GameItem.named(GameItem.materialOf(GameItem.WIND_CHARGE), GameItem.WIND_CHARGE.displayName() + "s"));
        assertNull(GameItem.named(Material.FISHING_ROD, null));
        assertNull(GameItem.named(Material.FISHING_ROD, "Fishing Rod"), "a plain rod is no Grapple Rod");
    }

    @Test
    void theLootGetsTheOfferedItemsFromTheirFirstTier() {
        String[] table = {"stone_sword", "wool 24"};
        List<GameItem> offered = Arrays.asList(GameItem.WIND_CHARGE, GameItem.DECOY, GameItem.BED_LOCK);
        assertEquals(Arrays.asList("stone_sword", "wool 24", "wind_charge 2"), GameItem.loot(table, 1, offered));
        assertEquals(Arrays.asList("stone_sword", "wool 24", "wind_charge 2", "decoy"), GameItem.loot(table, 2, offered));
        assertEquals(Arrays.asList("stone_sword", "wool 24"), GameItem.loot(table, 4, EnumSet.noneOf(GameItem.class)));
        assertEquals(Arrays.asList("stone_sword", "wool 24"), Arrays.asList(table), "the mode's own table stays as it was");
        for (int tier = 1; tier <= 4; tier++) {
            assertFalse(GameItem.loot(table, tier, Arrays.asList(GameItem.values())).contains("bed_lock"),
                    "the Bed Lock is a kit's, never loot");
        }
    }

    @Test
    void theShopsSellAllButTheBedLock() {
        List<GameItem> sold = GameItem.sold(Arrays.asList(GameItem.values()));
        assertEquals(GameItem.values().length - 1, sold.size());
        assertFalse(sold.contains(GameItem.BED_LOCK));
        assertTrue(GameItem.BED_LOCK.kitOnly());
        for (GameItem item : sold) {
            ShopItem shop = item.shopItem();
            assertEquals(item.id, shop.id());
            assertEquals(ShopItem.Category.UTILITY, shop.category());
            assertTrue(shop.price() > 0);
        }
    }

    @Test
    void onlyTheSmokeBombAndTheSonarAreKeptOutOfTheInvisibleModes() {
        Set<GameItem> notWhenInvisible = EnumSet.noneOf(GameItem.class);
        for (GameItem item : GameItem.values()) {
            if (item.notWhenInvisible()) {
                notWhenInvisible.add(item);
            }
        }
        assertEquals(EnumSet.of(GameItem.SMOKE_BOMB, GameItem.SONAR), notWhenInvisible);
    }

    @Test
    void itemsCommandAmounts() {
        assertEquals(Integer.valueOf(1), ItemsCommand.amount(null));
        assertEquals(Integer.valueOf(16), ItemsCommand.amount("16"));
        assertNull(ItemsCommand.amount("0"));
        assertNull(ItemsCommand.amount("65"));
        assertNull(ItemsCommand.amount("lots"));
    }

    @Test
    void numbersInMessages() {
        assertEquals("5", GameItems.number(5.0));
        assertEquals("2.5", GameItems.number(2.5));
    }
}
