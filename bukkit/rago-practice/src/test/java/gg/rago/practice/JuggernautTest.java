package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Juggernaut (Abel, 29/11, « Code Juggernaut a la toute fin »): its settings, its winners, its sword. */
class JuggernautTest {

    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CARL = new UUID(0, 3);

    private static YamlConfiguration bundled() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
    }

    @Test
    void theBundledStartingValues() {
        YamlConfiguration config = bundled();
        assertNull(RagoPractice.checkModes(config));
        assertEquals(100, config.getInt("juggernaut.objectif"), "the proposal of 29/11: first to 100");
        assertEquals(10, config.getInt("juggernaut.minutes"), "else the most points after 10 minutes");
        assertEquals(10, BlockFight.VOID_BONUS, "one of the two in the void: +10, as in the block placement");
    }

    @Test
    void wrongValuesAreRefused() {
        String[][] wrong = {
            {"juggernaut.objectif", "5"},
            {"juggernaut.objectif", "501"},
            {"juggernaut.minutes", "0"},
            {"juggernaut.minutes", "61"},
        };
        for (String[] value : wrong) {
            YamlConfiguration config = bundled();
            config.set(value[0], Integer.parseInt(value[1]));
            String problem = RagoPractice.checkModes(config);
            assertEquals(value[0], problem == null ? null : problem.substring(0, problem.indexOf(':')), value[0] + " " + value[1]);
        }
    }

    @Test
    void theMostPointsWin() {
        Map<UUID, Integer> scores = new HashMap<>();
        scores.put(ALICE, 42);
        scores.put(BOB, 10);
        scores.put(CARL, 42);
        List<UUID> three = Arrays.asList(ALICE, BOB, CARL);
        assertEquals(Arrays.asList(ALICE, CARL), JuggernautFight.winners(scores, three, false), "level at the top: both win");
        scores.put(CARL, 3);
        assertEquals(Collections.singletonList(ALICE), JuggernautFight.winners(scores, three, false));
    }

    @Test
    void allLevelIsADrawUnlessSomeoneLeft() {
        Map<UUID, Integer> scores = new HashMap<>();
        scores.put(ALICE, 20);
        scores.put(BOB, 20);
        scores.put(CARL, 20);
        assertTrue(JuggernautFight.winners(scores, Arrays.asList(ALICE, BOB, CARL), false).isEmpty(), "all level: a draw");
        // Carl left: he loses, the two others level win together
        assertEquals(Arrays.asList(ALICE, BOB), JuggernautFight.winners(scores, Arrays.asList(ALICE, BOB), true));
        assertTrue(JuggernautFight.winners(new HashMap<>(), Arrays.asList(ALICE, BOB), false).isEmpty(), "0 - 0: a draw");
    }

    @Test
    void theJuggernautFightsWithAStoneSword() {
        ItemStack[] items = {new ItemStack(Material.WOOL, 64), new ItemStack(Material.WOOD_SWORD), null,
            new ItemStack(Material.WOOD_PICKAXE)};
        JuggernautFight.swords(items, Material.WOOD_SWORD, Material.STONE_SWORD);
        assertEquals(Material.STONE_SWORD, items[1].getType(), "wherever the kit editor put it");
        assertEquals(Material.WOOL, items[0].getType());
        assertEquals(64, items[0].getAmount());
        assertEquals(Material.WOOD_PICKAXE, items[3].getType(), "the tools stay");
    }

    @Test
    void itIsPlayedByTheHostOfTheBlockPlacement() {
        assertEquals("juggernaut", JuggernautFight.MODE);
    }
}
