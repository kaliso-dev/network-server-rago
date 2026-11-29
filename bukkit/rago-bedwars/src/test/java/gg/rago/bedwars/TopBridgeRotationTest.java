package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Top Bridge Rotation 2v2 (Abel, 29/11): the teams of its first round, its settings, its top. */
class TopBridgeRotationTest {

    @Test
    void theFirstRoundIsTheFirstTwoAgainstTheLastTwo() {
        // the lobby deals a party's 2v2 in turn: A and C, B and the bot
        List<List<String>> lobby = Arrays.asList(Arrays.asList("A", "C"), Arrays.asList("B", "Bot"));
        assertEquals(Arrays.asList(Arrays.asList("A", "C"), Arrays.asList("B", "Bot")), TopBridgeRotationGame.firstRound(lobby));
        assertThrows(IllegalArgumentException.class, () -> TopBridgeRotationGame.firstRound(
                Collections.singletonList(Arrays.asList("A", "B", "C"))), "four players");
    }

    @Test
    void theRoundsAreSetInTheConfig() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("rotation-2v2:\n  manches-top-bridge: 9");
        assertEquals(9, BedwarsSettings.read(config).topBridgePairRounds());
        assertEquals(6, BedwarsSettings.read(new YamlConfiguration()).topBridgePairRounds(), "6 without it");
        YamlConfiguration wrong = new YamlConfiguration();
        wrong.loadFromString("rotation-2v2:\n  manches-top-bridge: 0");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong));
        assertEquals("rotation-2v2.manches-top-bridge: from 1 to 30", error.getMessage());
    }

    @Test
    void theTopSaysTheRoundsWon() {
        assertEquals("  1st - Alice - 2 rounds won", ChatColor.stripColor(PairTurns.topLine(0, "Alice", 2)));
        assertEquals("  3rd - RagoBot - 1 round won", ChatColor.stripColor(PairTurns.topLine(2, "RagoBot", 1)));
    }
}
