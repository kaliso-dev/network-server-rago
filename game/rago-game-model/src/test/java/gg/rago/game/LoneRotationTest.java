package gg.rago.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The 1v2 in turn (Abel, 29/11): who plays alone, the points, who wins. */
class LoneRotationTest {

    private static final LoneRotation.Settings THREE = new LoneRotation.Settings(3, 2, 1);

    @Test
    void eachPlaysAloneInTurnInTheOrderDrawn() {
        LoneRotation<String> game = new LoneRotation<>(Arrays.asList("A", "B", "C"), Arrays.asList("B", "C", "A"), THREE);
        assertTrue(game.rotates());
        assertEquals("B", game.alone());
        assertEquals(Arrays.asList("A", "C"), game.duo());
        assertEquals("C", game.next());
        assertFalse(game.won(true));
        assertEquals("C", game.alone());
        assertEquals(Arrays.asList("A", "B"), game.duo());
        assertFalse(game.won(false));
        assertEquals("A", game.alone());
        assertEquals(3, game.round());
        assertTrue(game.won(null), "the third round was the last");
        assertTrue(game.over());
        assertThrows(IllegalStateException.class, () -> game.won(true));
    }

    @Test
    void aRoundWonAloneIsWorthMoreThanInTheDuo() {
        LoneRotation<String> game = new LoneRotation<>(Arrays.asList("A", "B", "C"), Arrays.asList("A", "B", "C"), THREE);
        game.won(true);   // A alone wins: A 2
        game.won(false);  // B alone loses: A 3, C 1
        game.won(false);  // C alone loses: A 4, B 1
        assertEquals(4, game.points("A"));
        assertEquals(1, game.points("B"));
        assertEquals(1, game.points("C"));
        assertEquals(1, game.winsAlone("A"));
        assertEquals(Arrays.asList("A", "B", "C"), game.top());
        assertEquals(Collections.singletonList("A"), game.winners(game.players()));
        assertFalse(game.draw(game.players()));
    }

    @Test
    void levelOnPointsTheRoundsWonAloneDecideElseADraw() {
        LoneRotation<String> game = new LoneRotation<>(Arrays.asList("A", "B", "C"), Arrays.asList("A", "B", "C"),
                new LoneRotation.Settings(3, 2, 2));
        game.won(true);   // A 2 (alone)
        game.won(false);  // A 4, C 2
        game.won(true);   // C 4 (alone once), A 4 (alone once)
        assertEquals(Arrays.asList("A", "C"), game.winners(game.players()), "level on points and rounds won alone");
        assertFalse(game.draw(game.players()), "B is behind");
        LoneRotation<String> level = new LoneRotation<>(Arrays.asList("A", "B", "C"), Arrays.asList("A", "B", "C"), THREE);
        level.won(null);
        level.won(null);
        level.won(null);
        assertTrue(level.draw(level.players()), "nobody won a round");
    }

    @Test
    void theStrangerOfAPartyOfTwoPlaysAloneEachRound() {
        LoneRotation<String> game = new LoneRotation<>(Arrays.asList("A", "B", "C"), Collections.singletonList("C"), THREE);
        assertFalse(game.rotates());
        game.won(false);
        assertEquals("C", game.alone());
        assertEquals(Arrays.asList("A", "B"), game.duo());
    }

    @Test
    void whoIsLeftWinsWhenTheOthersAreGone() {
        LoneRotation<String> game = new LoneRotation<>(Arrays.asList("A", "B", "C"), Arrays.asList("A", "B", "C"), THREE);
        game.won(false);
        assertEquals(Collections.singletonList("C"), game.winners(Collections.singletonList("C")));
        assertFalse(game.draw(Collections.singletonList("C")));
        assertEquals(Collections.singletonList("B"), game.winners(Arrays.asList("A", "B")), "B 1, A 0");
    }

    @Test
    void settingsInRange() {
        assertNull(LoneRotation.Settings.check(3, 2, 1));
        assertNotNull(LoneRotation.Settings.check(0, 2, 1));
        assertNotNull(LoneRotation.Settings.check(31, 2, 1));
        assertNotNull(LoneRotation.Settings.check(3, -1, 1));
        assertNotNull(LoneRotation.Settings.check(3, 2, 11));
        assertThrows(IllegalArgumentException.class, () -> new LoneRotation<>(Collections.singletonList("A"),
                Collections.singletonList("A"), THREE));
        assertThrows(IllegalArgumentException.class, () -> new LoneRotation<>(Arrays.asList("A", "B"),
                Collections.singletonList("Z"), THREE));
    }

    @Test
    void whoMayPlayAloneIsDrawnWithoutSplittingAParty() {
        List<String> three = Arrays.asList("friend1", "stranger", "friend2");
        for (int seed = 0; seed < 20; seed++) {
            assertEquals(Collections.singletonList("stranger"), LoneRotation.order(three,
                    (a, b) -> a.startsWith("friend") && b.startsWith("friend"), new Random(seed)), "friends play together");
        }
        Set<String> first = new HashSet<>();
        for (int seed = 0; seed < 40; seed++) {
            List<String> all = LoneRotation.order(three, (a, b) -> true, new Random(seed));
            assertEquals(new HashSet<>(three), new HashSet<>(all), "a party of 3: each one alone in turn");
            first.add(all.get(0));
            assertEquals(3, LoneRotation.order(three, (a, b) -> false, new Random(seed)).size(), "three strangers too");
        }
        assertEquals(new HashSet<>(three), first, "anyone may start alone");
    }
}
