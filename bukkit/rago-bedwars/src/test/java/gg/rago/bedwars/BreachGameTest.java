package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The rules of Breach that need no server: the sides of each round, the end, the pay, the charge. */
class BreachGameTest {

    private static final BedwarsSettings.BreachRules RULES = BedwarsSettings.BreachRules.DEFAULT;

    @Test
    void theSecondSideAttacksTheFirstHalfThenTheSidesSwapAndTakeTurnsInOvertime() {
        int half = RULES.roundsToWin - 1;
        assertEquals(4, half, "first to 5: halves of 4 rounds");
        for (int round = 1; round <= half; round++) {
            assertEquals(1, BreachGame.attackingSide(round, half), "round " + round + ": the second side attacks");
            assertFalse(BreachGame.overtime(round, half));
        }
        for (int round = half + 1; round <= 2 * half; round++) {
            assertEquals(0, BreachGame.attackingSide(round, half), "round " + round + ": the sides swapped at half time");
            assertFalse(BreachGame.overtime(round, half));
        }
        assertTrue(BreachGame.overtime(9, half), "4-4 after 8 rounds: overtime");
        assertEquals(1, BreachGame.attackingSide(9, half), "overtime: the second side first");
        assertEquals(0, BreachGame.attackingSide(10, half), "then each in turn");
        assertEquals(1, BreachGame.attackingSide(11, half));
        assertEquals(0, BreachGame.attackingSide(12, half));
    }

    @Test
    void theFirstToFiveWinsAndOvertimeIsWonByTwo() {
        assertEquals(-1, BreachGame.decided(0, 0, 5, 6));
        assertEquals(-1, BreachGame.decided(4, 3, 5, 6));
        assertEquals(0, BreachGame.decided(5, 3, 5, 6), "5-3: the first side wins");
        assertEquals(1, BreachGame.decided(0, 5, 5, 6), "0-5: the second side wins");
        assertEquals(-1, BreachGame.decided(4, 4, 5, 6), "4-4: overtime");
        assertEquals(-1, BreachGame.decided(5, 4, 5, 6), "5-4 in overtime: not by two yet");
        assertEquals(0, BreachGame.decided(6, 4, 5, 6), "6-4: by two");
        assertEquals(-1, BreachGame.decided(7, 7, 5, 6), "6 rounds of overtime played, a draw: on");
        assertEquals(1, BreachGame.decided(7, 8, 5, 6), "after 6 rounds of overtime, the next round won wins");
        assertEquals(0, BreachGame.decided(5, 4, 5, 0), "no overtime: the first to 5");
        assertEquals(0, BreachGame.decided(3, 1, 3, 6), "first to 3");
        // a game always ends: from 4-4, whoever wins each round
        for (int mask = 0; mask < 1 << 12; mask++) {
            int a = 4;
            int b = 4;
            int decided = -1;
            for (int round = 0; round < 12 && decided < 0; round++) {
                if ((mask >> round & 1) == 1) {
                    a++;
                } else {
                    b++;
                }
                decided = BreachGame.decided(a, b, 5, 6);
            }
            assertTrue(decided >= 0, "ended after 4-4 and at most 7 rounds of overtime: " + a + "-" + b);
            assertEquals(a > b ? 0 : 1, decided, "the side ahead wins");
        }
    }

    @Test
    void theBankFillsWithTheRoundsAndNeverPassesItsCeiling() {
        assertEquals("[40, 4, 0]", Arrays.toString(BreachGame.income(RULES, true, 0)), "a round won");
        assertEquals("[24, 2, 0]", Arrays.toString(BreachGame.income(RULES, false, 1)), "a first round lost");
        assertEquals("[32, 3, 0]", Arrays.toString(BreachGame.income(RULES, false, 2)), "two in a row: a bonus");
        assertEquals("[48, 5, 0]", Arrays.toString(BreachGame.income(RULES, false, 4)), "four in a row: three bonuses");
        assertEquals("[48, 5, 0]", Arrays.toString(BreachGame.income(RULES, false, 9)), "no more than defaites-max of them");
        assertEquals("[24, 2, 0]", Arrays.toString(RULES.loss), "the rules themselves unchanged");
        int[] bank = {200, 20, 3};
        BreachGame.cap(bank, RULES.cap);
        assertEquals("[128, 16, 0]", Arrays.toString(bank), "the ceiling, coin by coin");
        int[] poor = {10, 9, 0};
        BreachGame.atLeast(poor, RULES.overtimeBank);
        assertEquals("[48, 9, 0]", Arrays.toString(poor), "overtime: each bank at least this, coin by coin");
        assertEquals("[32, 2, 0]", Arrays.toString(RULES.start), "the bank to start: a sword or armour, not both");
    }

    @Test
    void theChargeIsANetherStarOfItsNameAndTheBarsFill() {
        assertTrue(BreachGame.isCharge(Material.NETHER_STAR, BreachGame.CHARGE_NAME));
        assertFalse(BreachGame.isCharge(Material.NETHER_STAR, "Nether Star"), "any other star is not the charge");
        assertFalse(BreachGame.isCharge(Material.NETHER_STAR, null));
        assertFalse(BreachGame.isCharge(Material.STICK, BreachGame.CHARGE_NAME));
        assertEquals(8, BreachGame.CHARGE_SLOT, "the last slot of the hotbar");
        String empty = ChatColor.stripColor(BreachGame.progressBar(0, 20));
        assertEquals("||||||||||", empty, "ten marks");
        assertEquals(ChatColor.GREEN + "|||||" + ChatColor.DARK_GRAY + "|||||", BreachGame.progressBar(10, 20), "half");
        assertEquals(ChatColor.GREEN + "||||||||||", BreachGame.progressBar(20, 20), "done");
        assertEquals(ChatColor.GREEN + "||||||||||", BreachGame.progressBar(30, 20), "never more than full");
        assertEquals(ChatColor.GREEN + "" + ChatColor.DARK_GRAY + "||||||||||", BreachGame.progressBar(-1, 20), "never less");
    }

    @Test
    void theTeamStandsSideBySideOnItsSpawn() {
        assertEquals(0.0, BreachGame.spread(0), 1e-9);
        assertEquals(-2.0, BreachGame.spread(1), 1e-9);
        assertEquals(2.0, BreachGame.spread(2), 1e-9);
        assertEquals(-4.0, BreachGame.spread(3), 1e-9, "four a side: two blocks apart");
        assertEquals(0.0, BreachGame.spread(-1), 1e-9, "not in the team: the spawn");
    }

    @Test
    void thePlantAndTheDefuseFitInTheTimes() {
        assertTrue(RULES.plantSeconds < RULES.defuseSeconds, "a plant is quicker than a defuse");
        assertTrue(RULES.defuseSeconds * 2 < RULES.fuseSeconds, "a defense retaking a site has time for a defuse");
        assertTrue(RULES.roundSeconds > 60, "the attackers have time to cross the map and break a defense");
        assertTrue(RULES.shop.contains("wool") && RULES.shop.contains("end_stone") && RULES.shop.contains("ladder"),
                "blocks to bridge the gaps, to wall a site in again, to climb");
        assertEquals(Arrays.asList(GameItem.DECOY, GameItem.SMOKE_BOMB, GameItem.SONAR),
                BedwarsSettings.SpecialItems.DEFAULT.offered(BedwarsSettings.Kind.BREACH));
    }
}
