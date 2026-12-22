package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

/** The rules of Bot Lanes that need no server: the waves, the way of a RagoBot, the siege of a Tower. */
class BotLanesGameTest {

    private static final BedwarsSettings.BotLanesRules RULES = BedwarsSettings.BotLanesRules.DEFAULT;
    /** The health of a RagoBot, a player's. */
    private static final int BOT_HEALTH = 20;

    @Test
    void theFirstWaveComesSoonThenOneEveryThirtySeconds() {
        assertEquals(30, RULES.waveSeconds, "Abel: « toutes les 30 s »");
        assertEquals(15, BotLanesGame.nextWaveIn(0, 15, 30), "the first wave fifteen seconds in");
        assertEquals(1, BotLanesGame.nextWaveIn(14, 15, 30));
        assertEquals(30, BotLanesGame.nextWaveIn(15, 15, 30), "as one sets out, the next one in thirty seconds");
        assertEquals(29, BotLanesGame.nextWaveIn(16, 15, 30));
        assertEquals(1, BotLanesGame.nextWaveIn(44, 15, 30));
        assertEquals(30, BotLanesGame.nextWaveIn(45, 15, 30));
        assertFalse(BotLanesGame.waveAt(0, 15, 30));
        assertFalse(BotLanesGame.waveAt(14, 15, 30));
        assertTrue(BotLanesGame.waveAt(15, 15, 30));
        assertFalse(BotLanesGame.waveAt(30, 15, 30));
        assertTrue(BotLanesGame.waveAt(45, 15, 30));
        assertTrue(BotLanesGame.waveAt(15 + 30 * 40, 15, 30));
        int waves = 0;
        for (int second = 0; second < 60 * 10; second++) {
            waves += BotLanesGame.waveAt(second, 15, 30) ? 1 : 0;
            if (BotLanesGame.waveAt(second, 15, 30)) {
                assertEquals(30, BotLanesGame.nextWaveIn(second, 15, 30), "the board counts down to the next one: " + second);
            }
        }
        assertEquals(20, waves, "twenty waves in the first ten minutes");
    }

    @Test
    void theRagoBotsGearUpWaveAfterWave() {
        assertEquals(0, BotLanesGame.botTier(1, false), "leather and wood");
        assertEquals(0, BotLanesGame.botTier(BotLanesGame.SECOND_TIER_WAVE - 1, false));
        assertEquals(1, BotLanesGame.botTier(BotLanesGame.SECOND_TIER_WAVE, false), "chainmail and stone");
        assertEquals(2, BotLanesGame.botTier(BotLanesGame.THIRD_TIER_WAVE, false), "iron");
        assertEquals(2, BotLanesGame.botTier(100, false), "never more than iron");
        assertEquals(1, BotLanesGame.botTier(1, true), "an elite (its Tower taken) one better");
        assertEquals(2, BotLanesGame.botTier(BotLanesGame.SECOND_TIER_WAVE, true));
        assertEquals(2, BotLanesGame.botTier(BotLanesGame.THIRD_TIER_WAVE, true), "still iron at most");
        // the tiers come as the game goes on: about three and six minutes in
        int second = RULES.firstWaveSeconds + (BotLanesGame.SECOND_TIER_WAVE - 1) * RULES.waveSeconds;
        assertTrue(second >= 150 && second <= 240, "chainmail about three minutes in: " + second);
        second = RULES.firstWaveSeconds + (BotLanesGame.THIRD_TIER_WAVE - 1) * RULES.waveSeconds;
        assertTrue(second >= 300 && second <= 420, "iron about six minutes in: " + second);
    }

    @Test
    void aRagoBotTakesTheTowerThenGoesThroughTheGatesToTheBed() {
        int north = 0;
        int mid = BotLanesMap.MID;
        assertEquals(0, BotLanesGame.nextStep(0, north, false, 0), "at the Tower while it stands");
        assertEquals(1, BotLanesGame.nextStep(0, north, true, 50), "on to the Gate once it fell");
        assertEquals(1, BotLanesGame.nextStep(1, north, true, BotLanesGame.ARRIVED + 0.1), "not there yet");
        assertEquals(2, BotLanesGame.nextStep(1, north, true, BotLanesGame.ARRIVED), "a side lane: along the Rampart to the mid Gate");
        assertEquals(3, BotLanesGame.nextStep(1, mid, true, 1), "the mid lane: straight to the bed");
        assertEquals(2, BotLanesGame.nextStep(2, north, true, 10));
        assertEquals(3, BotLanesGame.nextStep(2, north, true, 2), "at the mid Gate: to the bed");
        assertEquals(3, BotLanesGame.nextStep(3, north, true, 0), "at the bed it stays");
        assertEquals(3, BotLanesGame.nextStep(3, north, false, 0), "a step it took is never undone");
    }

    @Test
    void aTowerFallsToAnEscortedWaveNotToTheRagoBotsAlone() {
        assertEquals(0, BotLanesGame.siege(0, 3, RULES.botSiege, RULES.playerSiege), "players alone do nothing to a Tower");
        assertEquals(2 * RULES.botSiege, BotLanesGame.siege(2, 0, RULES.botSiege, RULES.playerSiege));
        assertEquals(RULES.botSiege + 2 * RULES.playerSiege, BotLanesGame.siege(1, 2, RULES.botSiege, RULES.playerSiege));
        int full = RULES.towerHealth;
        int alone = siege(RULES.botsPerLane, 0);
        assertTrue(alone > 0 && alone < full, "a wave alone hurts a Tower, its bolt slays it first: " + alone + " left");
        assertTrue(alone <= full / 2 + 5, "... about half of it: " + alone);
        assertTrue(siege(RULES.botsPerLane, 1) <= 0, "with one player at their side, it falls");
        assertTrue(siege(RULES.botsPerLane, 2) <= 0, "with two, sooner");
        assertTrue(fallsIn(RULES.botsPerLane, 2) < fallsIn(RULES.botsPerLane, 1), "sooner with more players");
        assertTrue(fallsIn(RULES.botsPerLane, 1) < RULES.waveSeconds, "before the next wave comes");
        assertTrue(siege(1, 1) > 0, "one RagoBot and one player: not enough");
    }

    /** The health a Tower keeps once these enemy RagoBots died in its ring, these players there all along. */
    private static int siege(int bots, int players) {
        return run(bots, players)[0];
    }

    /** The second the Tower falls under these, or a big number if it stands. */
    private static int fallsIn(int bots, int players) {
        return run(bots, players)[1];
    }

    /** As {@link BotLanesGame}: each second the siege of those in the ring, then the bolt on a RagoBot. */
    private static int[] run(int bots, int players) {
        int health = RULES.towerHealth;
        int[] lives = new int[bots];
        java.util.Arrays.fill(lives, BOT_HEALTH);
        int alive = bots;
        int boltIn = 0;
        for (int second = 1; second <= 120 && alive > 0; second++) {
            health -= BotLanesGame.siege(alive, players, RULES.botSiege, RULES.playerSiege);
            if (health <= 0) {
                return new int[] {health, second};
            }
            if (--boltIn <= 0) {
                for (int i = 0; i < bots; i++) {
                    if (lives[i] > 0) {
                        lives[i] -= RULES.boltDamage;
                        alive -= lives[i] <= 0 ? 1 : 0;
                        break;
                    }
                }
                boltIn = RULES.boltSeconds;
            }
        }
        return new int[] {health, Integer.MAX_VALUE};
    }

    @Test
    void theHealthOfATowerInItsColour() {
        assertEquals(ChatColor.GREEN + "❤ 100" + ChatColor.GRAY + "/100", BotLanesGame.healthText(100, 100));
        assertTrue(BotLanesGame.healthText(67, 100).startsWith(ChatColor.GREEN.toString()));
        assertTrue(BotLanesGame.healthText(66, 100).startsWith(ChatColor.YELLOW.toString()));
        assertTrue(BotLanesGame.healthText(34, 100).startsWith(ChatColor.YELLOW.toString()));
        assertTrue(BotLanesGame.healthText(33, 100).startsWith(ChatColor.RED.toString()));
        assertEquals(ChatColor.RED + "❤ 0" + ChatColor.GRAY + "/100", BotLanesGame.healthText(-7, 100), "never under nothing");
    }

    @Test
    void nobodyBuildsInTheArchOfATowerNorOverItsCrystal() {
        double[] at = BotLanesMap.tower(TeamColor.RED, BotLanesMap.MID);
        Location centre = new Location(null, at[0], at[1], at[2]);
        int x = centre.getBlockX();
        int z = centre.getBlockZ();
        assertTrue(BotLanesGame.onTower(centre, x, BotLanesMap.Y, z), "in the arch");
        assertTrue(BotLanesGame.onTower(centre, x + 1, BotLanesMap.Y + 1, z - 1));
        assertTrue(BotLanesGame.onTower(centre, x, BotLanesMap.DECK + 4, z), "over the crystal");
        assertFalse(BotLanesGame.onTower(centre, x, BotLanesMap.DECK + 5, z), "higher: the build limit's business");
        assertFalse(BotLanesGame.onTower(centre, x, BotLanesMap.FLOOR - 1, z), "under it: free, to clutch");
        assertFalse(BotLanesGame.onTower(centre, x + 3, BotLanesMap.Y, z), "on its platform off the arch");
        assertFalse(BotLanesGame.onTower(centre, x, BotLanesMap.Y, z + 3), "beside the arch");
        assertEquals(5.0, BotLanesGame.flat(new Location(null, 0, 10, 0), new Location(null, 3, 70, 4)), 1e-9, "across only");
    }

    @Test
    void theRingOfATowerHoldsItsArchAndItsDeck() {
        assertTrue(RULES.towerRadius >= BotLanesMap.PLATFORM, "the whole platform along the lane is in the ring");
        assertTrue(BotLanesMap.DECK + 1 - BotLanesMap.Y <= BotLanesGame.RING_HEIGHT, "on the deck, in the ring");
        assertTrue(RULES.towerRadius < BotLanesMap.TOWER_U - BotLanesMap.MIDDLE_RADIUS - 1, "not from the middle of the lane");
        assertTrue(RULES.towerRadius + BotLanesMap.TOWER_U < BotLanesMap.GATE_U, "nor from the Gate");
    }

    @Test
    void theServerNeverHoldsMoreThanItsCapOfRagoBots() {
        assertEquals(3 * RULES.botsPerLane, RULES.botsPerTeam(), "three lanes");
        assertEquals(6, RULES.botsPerTeam(), "two on each lane");
        assertTrue(2 * RULES.botsPerTeam() <= 24, "a game at most half the lobby's ragobot.bots-de-partie (24)");
    }
}
