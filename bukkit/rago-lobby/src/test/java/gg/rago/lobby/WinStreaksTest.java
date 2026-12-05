package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The win streaks told live: to the player after each game, to everyone at a step or at a big streak's end. */
class WinStreaksTest {

    private static WinStreaks read(String text) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return WinStreaks.read(yaml.getConfigurationSection("series"));
    }

    @Test
    void theStepsAndTheEndsTheServerHearsOf() throws Exception {
        WinStreaks defaults = WinStreaks.read(null);
        assertEquals(WinStreaks.DEFAULT_STEPS, defaults.steps(), "left out: the plugin's own");
        assertTrue(defaults.heard(10));
        assertFalse(defaults.heard(5), "5 in a row: the player alone reads it");
        assertFalse(defaults.heard(11));
        assertTrue(defaults.endHeard(10));
        assertTrue(defaults.endHeard(37));
        assertFalse(defaults.endHeard(9));

        WinStreaks own = read("series:\n  annonces: [50, 5, 25, 5]\n  fin-annoncee: 0\n");
        assertEquals(Arrays.asList(5, 25, 50), own.steps(), "in order, once each");
        assertFalse(own.endHeard(1000), "0: never");
        assertEquals(Collections.emptyList(), read("series:\n  annonces: []\n").steps());
        assertEquals(WinStreaks.DEFAULT_ENDED, read("series:\n  annonces: []\n").ended());

        assertThrows(IllegalArgumentException.class, () -> read("series:\n  annonces: [1]\n"), "one win is no streak");
        assertThrows(IllegalArgumentException.class, () -> read("series:\n  annonces: [ten]\n"));
        assertThrows(IllegalArgumentException.class, () -> read("series:\n  annonces: 10\n"), "a list");
        assertThrows(IllegalArgumentException.class, () -> read("series:\n  fin-annoncee: 1\n"));
        assertThrows(IllegalArgumentException.class, () -> read("series:\n  fin-annoncee: 20000\n"));
    }

    @Test
    void whatThePlayersRead() {
        assertEquals("Win streak: 5 in Sumo (best: 8)", ChatColor.stripColor(WinStreaks.won(5, 8, "Sumo")));
        assertEquals("Win streak: 9 in Sumo (new best!)", ChatColor.stripColor(WinStreaks.won(9, 8, "Sumo")));
        assertEquals("Win streak: 8 in Sumo (best: 8)", ChatColor.stripColor(WinStreaks.won(8, 8, "Sumo")), "a tie is no record");
        assertEquals("Win streak: 1 in Sumo (best: 1)", ChatColor.stripColor(WinStreaks.won(1, 0, "Sumo")), "a first win is no record");
        assertEquals("Your win streak of 5 in Sumo ended.", ChatColor.stripColor(WinStreaks.lost(5, "Sumo")));
        assertEquals("STREAK! [VIP] Alice is on a 10 win streak in Sumo!",
                ChatColor.stripColor(WinStreaks.reached("§a[VIP] Alice", 10, "Sumo")));
        assertEquals("STREAK ENDED! Bob ended Alice's 12 win streak in Sumo!",
                ChatColor.stripColor(WinStreaks.endedBy("§7Alice", 12, "Sumo", "§7Bob")));
        assertEquals("STREAK ENDED! Alice's 12 win streak in Bed Fight 2v2 ended!",
                ChatColor.stripColor(WinStreaks.endedBy("§7Alice", 12, "Bed Fight 2v2", null)), "a team game: no name");
    }
}
