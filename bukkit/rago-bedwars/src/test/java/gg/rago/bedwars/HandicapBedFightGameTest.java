package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Bed Fight Handicap (Abel, 2/12) and the Bed Fight in rounds under it, without a server. */
class HandicapBedFightGameTest {

    private static ItemStack[] kit() {
        return new ItemStack[] {new ItemStack(Material.WOOD_SWORD), new ItemStack(Material.WOOD_PICKAXE),
            new ItemStack(Material.WOOD_AXE), new ItemStack(Material.SHEARS), new ItemStack(Material.WOOL, 64), null,
            new ItemStack(Material.WOOL, 7)};
    }

    @Test
    void noHandicapKeepsTheKit() {
        ItemStack[] out = Handicap.kitWith(kit(), EnumSet.noneOf(Handicap.class));
        ItemStack[] kit = kit();
        for (int slot = 0; slot < kit.length; slot++) {
            // the type and amount (ItemStack#equals needs a server)
            assertEquals(kit[slot] == null ? null : kit[slot].getType() + " " + kit[slot].getAmount(),
                    out[slot] == null ? null : out[slot].getType() + " " + out[slot].getAmount(), "slot " + slot);
        }
    }

    @Test
    void theToolsGoAndTheWoolIsCutInHalf() {
        ItemStack[] out = Handicap.kitWith(kit(), EnumSet.of(Handicap.NO_PICKAXE, Handicap.NO_SHEARS, Handicap.HALF_WOOL));
        assertEquals(Material.WOOD_SWORD, out[0].getType(), "the sword stays");
        assertNull(out[1], "no pickaxe");
        assertEquals(Material.WOOD_AXE, out[2].getType(), "the axe stays: NO_AXE is not taken");
        assertNull(out[3], "no shears");
        assertEquals(32, out[4].getAmount(), "64 wool: 32");
        assertEquals(4, out[6].getAmount(), "7 wool: 4, rounded up");
        ItemStack[] noAxe = Handicap.kitWith(kit(), EnumSet.of(Handicap.NO_AXE));
        assertNull(noAxe[2], "no axe");
        assertEquals(Material.WOOD_PICKAXE, noAxe[1].getType(), "the pickaxe is not an axe");
    }

    @Test
    void eachHandicapOnceAndOneDrawnAmongTheOthers() {
        List<Handicap> left = Handicap.left(EnumSet.of(Handicap.NO_AXE, Handicap.THIN_DEFENSE));
        assertEquals(Handicap.values().length - 2, left.size());
        assertTrue(!left.contains(Handicap.NO_AXE) && !left.contains(Handicap.THIN_DEFENSE));
        for (int i = 0; i < 50; i++) {
            assertTrue(left.contains(Handicap.draw(left, new Random(i))));
        }
        assertNull(Handicap.draw(Collections.emptyList(), new Random(1)), "none left: none drawn");
        assertTrue(Handicap.values().length >= 3, "enough handicaps to win with 3");
    }

    @Test
    void theOuterLayerOfADefenseGoesOnlyWhenThereAreTwo() {
        assertEquals(2, Defense.outerLayer(new int[] {1, 1, 2, 2, 1}));
        assertEquals(3, Defense.outerLayer(new int[] {1, 2, 3}));
        assertEquals(0, Defense.outerLayer(new int[] {1, 1, 1}), "one layer: it stays");
        assertEquals(0, Defense.outerLayer(new int[0]));
        assertEquals(2, Defense.layerOf(1, 0, -1), "a corner of the first ring is in the second layer, as players count");
        assertEquals(1, Defense.layerOf(0, 1, 0), "on top of the bed: the first layer");
    }

    @Test
    void theLeaderHasTheMostRoundsWon() {
        Map<String, Integer> wins = new LinkedHashMap<>();
        wins.put("red", 2);
        wins.put("blue", 3);
        assertEquals("blue", RoundsBedFightGame.leader(wins));
        wins.put("blue", 2);
        assertNull(RoundsBedFightGame.leader(wins), "as many: nobody");
    }

    @Test
    void theClockOfARound() {
        assertTrue(RoundsBedFightGame.roundClock(0, 180, 300).endsWith("3:00"));
        assertTrue(RoundsBedFightGame.roundClock(0, 180, 300).contains("Sudden Death in"));
        assertTrue(RoundsBedFightGame.roundClock(200, 180, 300).contains("Round End in"));
        assertTrue(RoundsBedFightGame.roundClock(200, 180, 300).endsWith("1:40"));
    }

    @Test
    void theMenuCentresItsOptions() {
        assertEquals(27, ChoiceMenu.sizeFor(7));
        assertEquals(36, ChoiceMenu.sizeFor(8));
        assertEquals(Arrays.asList(10, 11, 12, 13, 14, 15, 16), slots(7));
        assertEquals(Arrays.asList(11, 13, 15), slots(3));
        assertEquals(Arrays.asList(10, 11, 12, 13, 14, 15, 16, 20, 22, 24), slots(10));
        for (int i = 0; i < 10; i++) {
            assertEquals(i, ChoiceMenu.indexAt(ChoiceMenu.slotOf(i, 10), 10));
        }
        assertEquals(-1, ChoiceMenu.indexAt(0, 10), "the top row holds nothing");
    }

    private static List<Integer> slots(int count) {
        Integer[] slots = new Integer[count];
        for (int i = 0; i < count; i++) {
            slots[i] = ChoiceMenu.slotOf(i, count);
        }
        return Arrays.asList(slots);
    }

    @Test
    void theSettingsAndTheirBounds() {
        BedwarsSettings.HandicapRules rules = BedwarsSettings.read(new YamlConfiguration()).handicap();
        assertEquals(3, rules.toWin);
        assertEquals(180, rules.rounds.bedsGone);
        YamlConfiguration config = new YamlConfiguration();
        config.set("handicap-bed-fight.handicaps-pour-gagner", 2);
        config.set("handicap-bed-fight.lits-detruits", 120);
        assertEquals(2, BedwarsSettings.read(config).handicap().toWin);
        assertEquals(120, BedwarsSettings.read(config).handicap().rounds.bedsGone);
        for (Object[] bad : new Object[][] {{"handicaps-pour-gagner", 0}, {"handicaps-pour-gagner", 8},
                {"secondes-choix", 2}, {"fin-manche", 100}, {"manches-max", 0}}) {
            YamlConfiguration wrong = new YamlConfiguration();
            wrong.set("handicap-bed-fight." + bad[0], bad[1]);
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong), bad[0] + ": " + bad[1]);
        }
    }
}
