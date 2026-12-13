package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Rail Rush (Abel, 12/12), without a server: its kit, its refills, the cart ahead when time is up. */
class RailRushGameTest {

    private static final BedwarsSettings.RailRushRules RULES = BedwarsSettings.RailRushRules.DEFAULT;

    @Test
    void theKitOfRailRushIsFullAtEachLife() {
        ItemStack[] kit = BedFightGame.items(RailRushGame.RAIL_KIT);
        assertEquals(5, kit.length);
        assertEquals(Material.WOOD_SWORD, kit[0].getType());
        assertEquals(Material.WOOD_PICKAXE, kit[1].getType(), "a pickaxe for the rails of the other team");
        assertEquals(Material.SHEARS, kit[2].getType(), "shears for their wool");
        assertEquals(Material.RAILS, kit[3].getType());
        assertEquals(RULES.railsMax, kit[3].getAmount(), "as many rails as the refills give up to");
        assertEquals(Material.WOOL, kit[4].getType(), "wool to lay the rails on over the void");
        assertEquals(RULES.woolMax, kit[4].getAmount());
    }

    @Test
    void aRefillGivesBackWhatWasUsedNeverPastTheMost() {
        assertEquals(8, RailRushGame.refillAmount(0, 8, 32), "none left: the whole refill");
        assertEquals(8, RailRushGame.refillAmount(24, 8, 32));
        assertEquals(2, RailRushGame.refillAmount(30, 8, 32), "up to the most");
        assertEquals(0, RailRushGame.refillAmount(32, 8, 32), "full: nothing");
        assertEquals(0, RailRushGame.refillAmount(40, 8, 32), "more than the most (picked up): nothing, nothing taken");
        assertEquals(0, RailRushGame.refillAmount(0, 0, 32), "no refill");
    }

    @Test
    void theItemsOfAKindAreCountedWhateverTheirColour() {
        ItemStack[] contents = {new ItemStack(Material.RAILS, 5), null, new ItemStack(Material.WOOL, 10, (short) 14),
            new ItemStack(Material.RAILS, 3), new ItemStack(Material.WOOL, 4, (short) 11), new ItemStack(Material.WOOD_SWORD)};
        assertEquals(8, RailRushGame.count(contents, Material.RAILS));
        assertEquals(14, RailRushGame.count(contents, Material.WOOL), "the wool of any colour");
        assertEquals(0, RailRushGame.count(contents, Material.SHEARS));
        assertEquals(0, RailRushGame.count(new ItemStack[0], Material.RAILS));
    }

    @Test
    void whenTimeIsUpTheCartCloserToItsDepotWinsElseADraw() {
        assertEquals(0, RailRushGame.closest(new int[] {10, 20}));
        assertEquals(1, RailRushGame.closest(new int[] {20, 10}));
        assertEquals(-1, RailRushGame.closest(new int[] {15, 15}), "level: a draw");
        assertEquals(-1, RailRushGame.closest(new int[] {60, 60}), "neither went: a draw");
        assertEquals(0, RailRushGame.closest(new int[] {7}));
        assertEquals(-1, RailRushGame.closest(new int[0]), "no cart");
        assertEquals(2, RailRushGame.closest(new int[] {9, 9, 3}), "a tie behind does not matter");
        assertEquals(-1, RailRushGame.closest(new int[] {3, 9, 3}), "a tie in front does");
    }

    @Test
    void theRulesLeaveTimeToLayTheWholeTrack() {
        int blocks = RailRushMap.toGo(-1, -RailRushMap.START_X);
        assertTrue(blocks * RULES.ticksPerBlock / 20 < RULES.duration / 2, "the cart rolls the whole way in less than half the time");
        int toLay = RailRushMap.BASE_FRONT + RailRushMap.DEPOT_X - RailRushMap.DEPOT_HALF;
        assertEquals(49, toLay, "the rails to lay: from x 21, past the front of its base, to x 27, the gold of the other depot");
        assertTrue(2 * RULES.railsMax >= toLay, "two players carry enough rails at the start to lay it all");
        assertTrue(RULES.rechargeSeconds > 0 && RULES.railsRecharge > 0 && RULES.woolRecharge > 0, "and the rails come back");
        assertTrue(RULES.duration > 60, "a minute warned before the end");
    }
}
