package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Block Placement 1v2 (Abel, 29/11, « des mods 2v2 a 3 »): its settings and its top. */
class BlockFightLoneTest {

    private static YamlConfiguration bundled() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
    }

    @Test
    void theBundledStartingValues() {
        YamlConfiguration config = bundled();
        assertNull(RagoPractice.checkModes(config));
        assertEquals(50, config.getInt("block-fight-1v2.objectif-seul"), "the one alone: half the target of the two others");
        assertEquals(100, config.getInt("points-pour-gagner.block-fight"), "the two others: one score to 100");
        assertEquals(3, config.getInt("block-fight-1v2.manches"), "each one alone once");
        assertEquals(2, config.getInt("block-fight-1v2.points-seul"));
        assertEquals(1, config.getInt("block-fight-1v2.points-duo"));
        assertEquals(3, config.getInt("block-fight-rotation-2v2.manches"), "the Rotation 2v2: each pairing once");
    }

    @Test
    void wrongValuesAreRefused() {
        String[][] wrong = {
            {"block-fight-1v2.objectif-seul", "5"},
            {"block-fight-1v2.manches", "0"},
            {"block-fight-1v2.manches", "31"},
            {"block-fight-1v2.points-seul", "11"},
            {"block-fight-1v2.points-duo", "-1"},
            {"block-fight-rotation-2v2.manches", "0"},
        };
        for (String[] value : wrong) {
            YamlConfiguration config = bundled();
            config.set(value[0], Integer.parseInt(value[1]));
            String problem = RagoPractice.checkModes(config);
            assertEquals(value[0], problem == null ? null : problem.substring(0, problem.indexOf(':')), value[0] + " " + value[1]);
        }
    }

    @Test
    void theTopSaysThePointsAndTheRoundsWonAlone() {
        assertEquals("  1st - Alice - 4 points, 1 round won alone",
                ChatColor.stripColor(BlockFightTurns.topLine(0, "Alice", 4, 1)));
        assertEquals("  2nd - Bob - 1 point, 0 rounds won alone", ChatColor.stripColor(BlockFightTurns.topLine(1, "Bob", 1, 0)));
        assertEquals("  1st - RagoBot - 2 rounds won", ChatColor.stripColor(BlockFightTurns.pairsLine(0, "RagoBot", 2)));
    }
}
