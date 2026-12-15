package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/**
 * Sky Claim (Abel's list of new modes, item 2: « chaque laine de sa couleur posée au-dessus du vide
 * rapporte ... le pont, c'est le score »), without a server: the kit, what a player comes back with,
 * the territory and its pulses, the winner, the mercy rule, the team helped.
 */
class SkyClaimGameTest {

    private static final BedwarsSettings.SkyClaimRules RULES = BedwarsSettings.SkyClaimRules.DEFAULT;
    private static final int FLOOR = SkyClaimMap.FLOOR;
    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CAROL = new UUID(0, 3);

    // --- The kit ----------------------------------------------------------------------------------

    @Test
    void theKitOfSkyClaimBridgesErasesAndBlowsUp() {
        ItemStack[] kit = BedFightGame.items(SkyClaimGame.CLAIM_KIT);
        assertEquals(5, kit.length);
        assertEquals(Material.WOOD_SWORD, kit[0].getType(), "a sword, as in Bed Fight");
        assertEquals(Material.SHEARS, kit[1].getType(), "shears to erase their wool");
        assertEquals(Material.WOOL, kit[2].getType());
        assertEquals(RULES.woolMax, kit[2].getAmount(), "as much wool as the refills give up to");
        assertEquals(Material.FIREBALL, kit[3].getType());
        assertEquals(2, kit[3].getAmount(), "two fireballs to start, the refills up to three");
        assertTrue(kit[3].getAmount() <= RULES.fireballsMax);
        assertEquals(Material.TNT, kit[4].getType());
        assertEquals(RULES.tntMax, kit[4].getAmount());
        for (Material carried : SkyClaimGame.CARRIED) {
            boolean inKit = false;
            for (ItemStack item : kit) {
                inKit |= item.getType() == carried;
            }
            assertTrue(inKit, carried + ": what is carried over a death is in the kit");
        }
    }

    @Test
    void aPlayerComesBackWithTheWoolFireballsAndTntTheyHadNoMore() {
        ItemStack[] kit = BedFightGame.items(SkyClaimGame.CLAIM_KIT);
        Map<Material, Integer> had = new EnumMap<>(Material.class);
        had.put(Material.WOOL, 23);
        had.put(Material.FIREBALL, 0);
        had.put(Material.TNT, 1);
        ItemStack[] back = SkyClaimGame.carried(kit, had);
        assertEquals(kit.length, back.length, "each item where it was");
        assertEquals(Material.WOOD_SWORD, back[0].getType(), "the sword, always");
        assertEquals(Material.SHEARS, back[1].getType(), "the shears, always");
        assertEquals(23, back[2].getAmount(), "the wool they had");
        assertNull(back[3], "no fireball left: none given");
        assertEquals(1, back[4].getAmount());
        assertEquals(64, kit[2].getAmount(), "the kit itself is not changed");
        // a kit arranged with two stacks of wool: the first full, then the rest
        ItemStack[] two = {new ItemStack(Material.WOOL, 32), new ItemStack(Material.WOOD_SWORD), new ItemStack(Material.WOOL, 32)};
        Map<Material, Integer> lots = new EnumMap<>(Material.class);
        lots.put(Material.WOOL, 70);
        ItemStack[] given = SkyClaimGame.carried(two, lots);
        assertEquals(64, given[0].getAmount(), "a stack at most");
        assertEquals(6, given[2].getAmount(), "then what is left");
        lots.put(Material.WOOL, 10);
        given = SkyClaimGame.carried(two, lots);
        assertEquals(10, given[0].getAmount());
        assertNull(given[2], "nothing left for the second stack");
        assertEquals(Material.WOOD_SWORD, given[1].getType());
        // nothing known of a material: the kit's own
        ItemStack[] same = SkyClaimGame.carried(kit, new EnumMap<Material, Integer>(Material.class));
        assertEquals(64, same[2].getAmount());
        assertEquals(2, same[3].getAmount());
    }

    @Test
    void theRefillsAndKillsKeepTheGameGoing() {
        assertTrue(RULES.woolRefill > 0 && RULES.woolSeconds > 0, "wool comes back");
        assertTrue(RULES.woolMax >= SkyClaimMap.BASE_FRONT - SkyClaimMap.CAIRN_A - 1,
                "a player carries the wool of a whole gap, base to Cairn");
        assertTrue(RULES.fireballSeconds > 0 && RULES.tntSeconds > 0, "fireballs and TNT come back");
        assertTrue(RULES.woolPerKill > 0 && RULES.fireballsPerKill > 0, "a kill pays");
        assertTrue(RULES.duration % RULES.pulseSeconds == 0, "a pulse on the last second");
        assertTrue(RULES.finalSeconds % RULES.pulseSeconds == 0, "the final minute starts on a pulse");
        assertTrue(RULES.finalSeconds < RULES.duration);
    }

    // --- The territory ----------------------------------------------------------------------------

    @Test
    void eachSquareOfVoidCoveredPaysItsTeamOnceAPulseWhateverTheBlocksInIt() {
        SkyClaimTerritory territory = new SkyClaimTerritory();
        // a bridge of red from the Cairn: four squares of the Field, weight 1
        for (int x = -15; x <= -12; x++) {
            territory.claim(x, FLOOR, 0, 0, ALICE);
        }
        // a pillar: one square, however high
        for (int y = FLOOR; y <= FLOOR + 6; y++) {
            territory.claim(-25, y, 3, 0, BOB);
        }
        SkyClaimTerritory.Pulse pulse = territory.pulse(2, 3, 2, 1);
        assertEquals(5, pulse.squares[0], "four squares of bridge and one of pillar");
        assertEquals(5, pulse.income[0]);
        assertEquals(0, pulse.squares[1], "blue has nothing");
        assertEquals(Long.valueOf(4), pulse.earned.get(ALICE));
        assertEquals(Long.valueOf(1), pulse.earned.get(BOB), "a pillar is one square");
        // the final minute: everything times two
        SkyClaimTerritory.Pulse last = territory.pulse(2, 3, 2, 2);
        assertEquals(10, last.income[0]);
        assertEquals(5, last.squares[0], "as many squares");
    }

    @Test
    void theCrownTheEyrieAndTheHollowPayMore() {
        SkyClaimTerritory territory = new SkyClaimTerritory();
        territory.claim(0, FLOOR, 0, 1, CAROL);
        territory.claim(1, FLOOR, 0, 1, CAROL);
        territory.claim(3, SkyClaimMap.HIGH, -12, 1, CAROL);
        territory.claim(-3, SkyClaimMap.LOW, 12, 0, ALICE);
        SkyClaimTerritory.Pulse pulse = territory.pulse(2, 3, 2, 1);
        assertEquals(3 + 3 + 2, pulse.income[1], "two squares of the Crown and one of the Eyrie");
        assertEquals(2, pulse.income[0], "one of the Hollow");
        assertEquals(2, pulse.zones[SkyClaimMap.CROWN - 1][1]);
        assertEquals(1, pulse.zones[SkyClaimMap.EYRIE - 1][1]);
        assertEquals(1, pulse.zones[SkyClaimMap.HOLLOW - 1][0]);
        assertEquals(0, pulse.zones[SkyClaimMap.CROWN - 1][0]);
        assertEquals(1, SkyClaimTerritory.holder(pulse.zones[SkyClaimMap.CROWN - 1]), "blue holds the Crown");
        assertEquals(0, SkyClaimTerritory.holder(pulse.zones[SkyClaimMap.HOLLOW - 1]), "red the Hollow");
        assertEquals(8 * 2, territory.pulse(2, 3, 2, 2).income[1], "doubled in the final minute");
    }

    @Test
    void bothTeamsMayCoverASquareOnlyErasingTakesItBack() {
        SkyClaimTerritory territory = new SkyClaimTerritory();
        territory.claim(0, FLOOR, 2, 0, ALICE);
        territory.claim(0, FLOOR + 3, 2, 1, BOB);
        SkyClaimTerritory.Pulse pulse = territory.pulse(2, 3, 2, 1);
        assertEquals(3, pulse.income[0], "red under");
        assertEquals(3, pulse.income[1], "blue over: both cover it");
        assertEquals(-1, SkyClaimTerritory.holder(pulse.zones[0]), "level in the Crown: nobody holds it");
        SkyClaimTerritory.Claim gone = territory.remove(0, FLOOR, 2);
        assertNotNull(gone);
        assertEquals(0, gone.team);
        assertEquals(ALICE, gone.placer);
        assertNull(territory.remove(0, FLOOR, 2), "once");
        pulse = territory.pulse(2, 3, 2, 1);
        assertEquals(0, pulse.income[0], "erased: red's square is gone");
        assertEquals(1, SkyClaimTerritory.holder(pulse.zones[0]), "blue holds the Crown now");
    }

    @Test
    void aSecondLayerKeepsTheSquareWhenTheFirstIsBlownUp() {
        SkyClaimTerritory territory = new SkyClaimTerritory();
        territory.claim(-20, FLOOR, 0, 0, ALICE);
        territory.claim(-20, FLOOR - 1, 0, 0, BOB);
        SkyClaimTerritory.Pulse pulse = territory.pulse(2, 3, 2, 1);
        assertEquals(1, pulse.squares[0], "two blocks, one square");
        assertEquals(Long.valueOf(1), pulse.earned.get(ALICE), "the square goes to its first block's player");
        assertNull(pulse.earned.get(BOB));
        territory.remove(-20, FLOOR, 0);
        pulse = territory.pulse(2, 3, 2, 1);
        assertEquals(1, pulse.squares[0], "the layer under it holds the square");
        assertEquals(Long.valueOf(1), pulse.earned.get(BOB));
    }

    @Test
    void wherePlacingPaysNothing() {
        SkyClaimTerritory territory = new SkyClaimTerritory();
        territory.claim(SkyClaimMap.CAIRN_A, FLOOR + 1, 0, 0, ALICE);
        territory.claim(SkyClaimMap.BASE_FRONT + 2, FLOOR + 1, 0, 0, ALICE);
        territory.claim(0, FLOOR, SkyClaimMap.FIELD_Z + 1, 0, ALICE);
        territory.claim(0, SkyClaimMap.HIGH + 1, -SkyClaimMap.SPIRE_Z, 0, ALICE);
        territory.claim(5, FLOOR, 0, 7, ALICE);
        SkyClaimTerritory.Pulse pulse = territory.pulse(2, 3, 2, 1);
        assertEquals(0, pulse.income[0], "on the Cairn, on a deck, out of the Field, on the spire: nothing");
        assertEquals(0, pulse.income[1], "a team that is not there: nothing");
        assertTrue(pulse.earned.isEmpty());
        assertEquals(5, territory.size(), "kept as claims until their block goes: they only never pay");
    }

    @Test
    void theClaimsWhoseWoolWentAreForgottenAtThePulse() {
        SkyClaimTerritory territory = new SkyClaimTerritory();
        territory.claim(-20, FLOOR, 0, 0, ALICE);
        territory.claim(-21, FLOOR, 0, 0, ALICE);
        territory.claim(20, FLOOR, 0, 1, BOB);
        // the wool at -21 went (a block the host did not see go), the one at 20 was replaced by red wool
        territory.check((x, y, z, team) -> x == -20 || x == 20 && team == 0);
        assertEquals(1, territory.size());
        assertNotNull(territory.at(-20, FLOOR, 0));
        assertNull(territory.at(-21, FLOOR, 0));
        assertNull(territory.at(20, FLOOR, 0), "not blue's any more");
    }

    @Test
    void aZoneIsHeldByTheTeamWithTheMostSquaresInIt() {
        assertEquals(-1, SkyClaimTerritory.holder(new int[] {0, 0}), "nobody there");
        assertEquals(0, SkyClaimTerritory.holder(new int[] {1, 0}));
        assertEquals(1, SkyClaimTerritory.holder(new int[] {3, 7}));
        assertEquals(-1, SkyClaimTerritory.holder(new int[] {4, 4}), "level: nobody");
        assertEquals(2, SkyClaimTerritory.holder(new int[] {2, 2, 5}));
        assertEquals(-1, SkyClaimTerritory.holder(new int[0]));
    }

    // --- The end ----------------------------------------------------------------------------------

    @Test
    void whenTimeIsUpTheMostPointsWinThenTheMostSquaresElseADraw() {
        assertEquals(0, SkyClaimGame.winner(new long[] {120, 80}, new int[] {1, 30}), "points first");
        assertEquals(1, SkyClaimGame.winner(new long[] {80, 120}, new int[] {30, 1}));
        assertEquals(1, SkyClaimGame.winner(new long[] {100, 100}, new int[] {12, 15}), "level: the squares held at the end");
        assertEquals(-1, SkyClaimGame.winner(new long[] {100, 100}, new int[] {12, 12}), "level again: a draw");
        assertEquals(-1, SkyClaimGame.winner(new long[] {0, 0}, new int[] {0, 0}), "nobody claimed anything: a draw");
        assertEquals(0, SkyClaimGame.winner(new long[] {5}, new int[] {0}), "a forced game of one team");
        assertEquals(-1, SkyClaimGame.winner(new long[0], new int[0]));
    }

    @Test
    void theLeaderAndTheLead() {
        assertEquals(1, SkyClaimGame.leaderOf(new long[] {10, 30}));
        assertEquals(-1, SkyClaimGame.leaderOf(new long[] {30, 30}), "level: no leader");
        assertEquals(-1, SkyClaimGame.leaderOf(new long[] {0, 0}));
        assertEquals(0, SkyClaimGame.leaderOf(new long[] {9}));
        assertEquals(20, SkyClaimGame.lead(new long[] {10, 30}, 1));
        assertEquals(-20, SkyClaimGame.lead(new long[] {10, 30}, 0), "behind");
        assertEquals(0, SkyClaimGame.lead(new long[] {9}, 0), "nobody to lead");
        assertEquals("12,480", SkyClaimGame.number(12480));
        assertEquals("7", SkyClaimGame.number(7));
    }

    @Test
    void aLeadOfTheMercyRuleEndsTheGameAtOnce() {
        assertTrue(SkyClaimGame.mercy(1200, 600, 2), "600 points a player in 2v2");
        assertFalse(SkyClaimGame.mercy(1199, 600, 2));
        assertFalse(SkyClaimGame.mercy(2000, 600, 4), "more in 4v4: more squares to cover");
        assertTrue(SkyClaimGame.mercy(2400, 600, 4));
        assertFalse(SkyClaimGame.mercy(1_000_000, 0, 2), "0: never");
        assertTrue(SkyClaimGame.mercy(600, 600, 0), "a team of nobody counts as one");
        // a team holding the whole Crown alone for half the game does not end it by itself
        long crown = 81L * RULES.crownWeight * (RULES.duration / 2 / RULES.pulseSeconds);
        assertTrue(crown > 2L * RULES.mercyPerPlayer, "a team that holds the Crown long enough wins early: " + crown);
        long bridge = 17L * (RULES.duration / RULES.pulseSeconds);
        assertFalse(SkyClaimGame.mercy(bridge, RULES.mercyPerPlayer, 2), "a single bridge held all game is no mercy: " + bridge);
    }

    @Test
    void theTeamBehindOrShortOfPlayersGetsMoreFireballs() {
        assertTrue(SkyClaimGame.underdog(0, 0, 1, 2, 15), "a player short");
        assertFalse(SkyClaimGame.underdog(0, 0, 2, 2, 15), "level at the start");
        assertFalse(SkyClaimGame.underdog(0, 99, 2, 2, 15), "the leader has too little for it to matter");
        assertTrue(SkyClaimGame.underdog(0, 100, 2, 2, 15));
        assertTrue(SkyClaimGame.underdog(85, 100, 2, 2, 15), "15% behind");
        assertFalse(SkyClaimGame.underdog(86, 100, 2, 2, 15), "less");
        assertFalse(SkyClaimGame.underdog(100, 100, 2, 2, 15), "the leader itself");
        assertFalse(SkyClaimGame.underdog(0, 1000, 1, 2, 0), "0: never");
    }
}
