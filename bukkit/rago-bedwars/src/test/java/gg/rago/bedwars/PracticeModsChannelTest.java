package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PracticeModsChannelTest {

    /** The message the Rago Practice mods read: four fields, UTF-8, separated by NUL. */
    @Test
    void anObsidianPurchaseIsFourFields() {
        String buyer = "§cAbel";
        byte[] message = PracticeModsChannel.bought("obsidian", buyer, 4);
        assertArrayEquals(new String[] {"buy", "obsidian", buyer, "4"},
                new String(message, StandardCharsets.UTF_8).split("\0", -1));
    }

    /** A plugin channel name of Minecraft 1.8 is 20 characters at most. */
    @Test
    void theChannelNameFits() {
        assertTrue(PracticeModsChannel.CHANNEL.length() <= 20);
        assertEquals("rago.practice.mods", PracticeModsChannel.PERMISSION);
    }

    @Test
    void nobodyListensWithoutAPlayer() {
        assertFalse(PracticeModsChannel.listens(null));
    }

    /** The shop's obsidian, the item the message names. */
    @Test
    void theShopSellsObsidianUnderItsId() {
        boolean found = false;
        for (ShopItem item : ShopCatalog.standard().all()) {
            if (item.material() == org.bukkit.Material.OBSIDIAN) {
                assertEquals("obsidian", item.id());
                found = true;
            }
        }
        assertTrue(found);
    }
}
