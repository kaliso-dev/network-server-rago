package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class SwapBedFightGameTest {

    @Test
    void theTeamTakesTurnsInItsOrderBackToTheFirst() {
        SwapRelay<String> relay = new SwapRelay<>(Arrays.asList("Alice", "Bob", "Carl"));
        assertEquals("Alice", relay.active(), "the first one plays first");
        assertEquals("Bob", relay.next(name -> true));
        relay.handTo("Bob");
        assertEquals("Carl", relay.next(name -> true));
        relay.handTo("Carl");
        assertEquals("Alice", relay.next(name -> true), "after the last, the first again");
    }

    @Test
    void oneWhoCannotPlayIsSkipped() {
        SwapRelay<String> relay = new SwapRelay<>(Arrays.asList("Alice", "Bob", "Carl"));
        Set<String> gone = new HashSet<>(Collections.singletonList("Bob"));
        assertEquals("Carl", relay.next(name -> !gone.contains(name)), "Bob left: Carl takes over");
        gone.add("Carl");
        assertNull(relay.next(name -> !gone.contains(name)), "nobody else: Alice plays on");
    }

    @Test
    void aTeamOfOneNeverSwaps() {
        SwapRelay<String> relay = new SwapRelay<>(Collections.singletonList("Alone"));
        assertNull(relay.next(name -> true), "the one of a 1v3 plays all the game");
        assertTrue(relay.isActive("Alone"));
        assertThrows(IllegalArgumentException.class, () -> new SwapRelay<String>(Collections.<String>emptyList()));
        assertThrows(IllegalArgumentException.class, () -> relay.handTo("Someone else"));
    }

    @Test
    void theNewcomerHasTheItemsInThePlacesOfTheirOwnHotbar() {
        // the one going out: the wool in slot 0, the sword in 1, 20 wool left
        ItemStack[] theirs = new ItemStack[36];
        theirs[0] = new ItemStack(Material.WOOL, 20);
        theirs[1] = new ItemStack(Material.WOOD_SWORD);
        theirs[2] = new ItemStack(Material.WOOD_PICKAXE);
        theirs[3] = new ItemStack(Material.SHEARS);
        theirs[9] = new ItemStack(Material.ENDER_STONE, 3);
        // the newcomer's kit: the sword first, then the wool
        ItemStack[] kit = new ItemStack[36];
        kit[0] = new ItemStack(Material.WOOD_SWORD);
        kit[1] = new ItemStack(Material.WOOL, 64);
        kit[2] = new ItemStack(Material.WOOD_PICKAXE);
        kit[3] = new ItemStack(Material.SHEARS);
        ItemStack[] mine = SwapBedFightGame.handedOver(theirs, BedFightGame.layoutOf(kit, null));
        assertEquals(36, mine.length);
        assertEquals(Material.WOOD_SWORD, mine[0].getType(), "the sword where the newcomer has it");
        assertEquals(Material.WOOL, mine[1].getType());
        assertEquals(20, mine[1].getAmount(), "the wool left, not a new stack");
        assertEquals(Material.ENDER_STONE, mine[9].getType(), "what they picked up stays");
        assertEquals(3, mine[9].getAmount());
        assertEquals(0, SwapBedFightGame.slotOf(mine, Material.WOOD_SWORD, 5), "the sword in hand, as before");
        assertEquals(1, SwapBedFightGame.slotOf(mine, Material.WOOL, 5), "the wool in hand, as before");
        assertEquals(5, SwapBedFightGame.slotOf(mine, null, 5), "an empty hand: the same slot");
    }

    @Test
    void aFullInventoryLosesNothing() {
        ItemStack[] full = new ItemStack[36];
        for (int slot = 0; slot < full.length; slot++) {
            full[slot] = new ItemStack(slot % 2 == 0 ? Material.WOOL : Material.ENDER_STONE, 1 + slot);
        }
        Material[] layout = new Material[36];
        layout[35] = Material.WOOL;
        ItemStack[] mine = SwapBedFightGame.handedOver(full, layout);
        int total = 0;
        for (ItemStack item : mine) {
            total += item.getAmount();
        }
        assertEquals(36 * 37 / 2, total, "every item handed over");
        assertEquals(Material.WOOL, mine[35].getType(), "the wool where the newcomer has it");
    }

    @Test
    void aTurnIsTwentySecondsByDefault() throws Exception {
        BedwarsSettings settings = BedwarsSettings.read(new YamlConfiguration());
        assertEquals(20, settings.swapSeconds(), "Abel's 20 seconds (2/12)");
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("swap-bed-fight:\n  secondes-tour: 30\n");
        assertEquals(30, BedwarsSettings.read(config).swapSeconds());
        for (String wrong : Arrays.asList("4", "121")) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("swap-bed-fight:\n  secondes-tour: " + wrong + "\n");
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(bad), wrong);
        }
    }
}
