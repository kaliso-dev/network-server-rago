package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.BiPredicate;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The 1v2 in turn (Abel, 29/11, « des mods 2v2 a 3 »): who plays alone, the results, the settings. */
class LoneTurnsTest {

    private static final BiPredicate<String, String> STRANGERS = (a, b) -> false;
    private static final BiPredicate<String, String> ALL_FRIENDS = (a, b) -> true;
    private static final BiPredicate<String, String> TWO_FRIENDS =
            (a, b) -> a.startsWith("friend") && b.startsWith("friend");

    @Test
    void aPartyOfThreeTakesTurnsAlone() {
        List<List<String>> lobby = Collections.singletonList(Arrays.asList("a", "b", "c"));
        for (int seed = 0; seed < 20; seed++) {
            LoneTurns.Draw<String> draw = LoneTurns.draw(lobby, ALL_FRIENDS, new Random(seed));
            assertEquals(new HashSet<>(Arrays.asList("a", "b", "c")), new HashSet<>(draw.turns), "each one alone in turn");
            assertEquals(Collections.singletonList(draw.turns.get(0)), draw.sides.get(0), "the first one alone starts alone");
            assertEquals(2, draw.sides.get(1).size(), "the two others together");
            assertTrue(!draw.sides.get(1).contains(draw.turns.get(0)));
        }
    }

    @Test
    void threeStrangersTakeTurnsAloneToo() {
        LoneTurns.Draw<String> draw = LoneTurns.draw(Collections.singletonList(Arrays.asList("a", "b", "c")), STRANGERS,
                new Random(1));
        assertEquals(3, draw.turns.size());
    }

    @Test
    void withAPartyOfTwoTheStrangerPlaysAloneEachRound() {
        List<List<String>> lobby = Collections.singletonList(Arrays.asList("friend1", "stranger", "friend2"));
        Set<String> alone = new HashSet<>();
        for (int seed = 0; seed < 20; seed++) {
            LoneTurns.Draw<String> draw = LoneTurns.draw(lobby, TWO_FRIENDS, new Random(seed));
            assertEquals(Collections.singletonList("stranger"), draw.turns, "friends play together");
            alone.add(draw.sides.get(0).get(0));
        }
        assertEquals(Collections.singleton("stranger"), alone);
    }

    @Test
    void aGameOfTwoSidesIsNoOneVersusTwo() {
        List<List<String>> oneVersusOne = Arrays.asList(Collections.singletonList("a"), Collections.singletonList("b"));
        LoneTurns.Draw<String> draw = LoneTurns.draw(oneVersusOne, STRANGERS, new Random(1));
        assertSame(oneVersusOne, draw.sides, "as the lobby made it");
        assertTrue(draw.turns.isEmpty(), "no rounds in turn");
    }

    @Test
    void theOneAloneStartsInTheMiddleOfTheBridge() {
        assertArrayEquals(new double[] {3.5, 70.0, 27.5}, TopBedFightLoneGame.middle(3.5, 70, 22.5, 3.5, 70, 31.5), 1e-9,
                "the owner's map: the ends at z 22.5 and 31.5");
        assertArrayEquals(new double[] {10.5, 72.0, 0.5}, TopBedFightLoneGame.middle(0.5, 71, 0.5, 20.5, 72, 0.5), 1e-9,
                "the centre of a block, at the higher end");
    }

    @Test
    void theTopSaysThePointsAndTheRoundsWonAlone() {
        assertEquals("  1st - Alice - 4 points, 1 round won alone", ChatColor.stripColor(LoneTurns.topLine(0, "Alice", 4, 1)));
        assertEquals("  3rd - Bob - 1 point, 0 rounds won alone", ChatColor.stripColor(LoneTurns.topLine(2, "Bob", 1, 0)));
    }

    @Test
    void theRoundsAndPointsAreSetInTheConfig() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("rotation-1v2:\n  manches-bed-fight: 6\n  manches-top-bed-fight: 9\n  points-seul: 3\n"
                + "  points-duo: 0");
        BedwarsSettings.Rotation rotation = BedwarsSettings.read(config).rotation();
        assertEquals(6, rotation.bedFight().rounds);
        assertEquals(9, rotation.topBedFight().rounds);
        assertEquals(3, rotation.topBedFight().pointsAlone);
        assertEquals(0, rotation.bedFight().pointsDuo);
        BedwarsSettings.Rotation missing = BedwarsSettings.read(new YamlConfiguration()).rotation();
        assertEquals(3, missing.bedFightRounds, "without rotation-1v2: the starting values");
        assertEquals(6, missing.topBedFightRounds);
        for (String wrong : Arrays.asList("manches-bed-fight: 0", "manches-top-bed-fight: 31", "points-seul: -1",
                "points-duo: 11")) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("rotation-1v2:\n  " + wrong);
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(bad));
            assertTrue(error.getMessage().startsWith("rotation-1v2." + wrong.substring(0, wrong.indexOf(':'))),
                    error.getMessage());
        }
    }
}
