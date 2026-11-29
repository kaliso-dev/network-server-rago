package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** The Fireball Fight of FUN PRACTICE: its stronger push, its double jump, its sides (two to four, in teams too) and its settings. */
class FireballKnockbackTest {

    @Test
    void theOthersArePushedHarderAcrossAndUp() {
        double[] push = Fireballs.push(0, 0, 0, 2, 0, 0);
        double[] harder = FireballKnockback.scaled(push, 1.5, 1.2);
        assertEquals(push[0] * 1.5, harder[0], 1e-9);
        assertEquals(push[1] * 1.2, harder[1], 1e-9);
        assertEquals(push[2] * 1.5, harder[2], 1e-9);
        assertTrue(harder[0] > push[0] && push[0] > 0, "still away from the blast, farther");
        assertArrayEquals(push, FireballKnockback.scaled(push, 1, 1), 1e-9, "times 1: the push of Bed Wars");
    }

    @Test
    void theDoubleJumpIsTheLeapOfTheLobbyFeather() {
        // looking straight ahead: 1.6 forward, 0.7 up at least
        double[] ahead = FireballKnockback.leap(new Vector(0, 0, 1));
        assertArrayEquals(new double[] {0, 0.7, 1.6}, ahead, 1e-9);
        // looking up, more up; the same 1.6 across, whatever the pitch
        Vector up = new Vector(1, 1, 0).normalize();
        double[] higher = FireballKnockback.leap(up);
        assertEquals(1.6, higher[0], 1e-9);
        assertEquals(up.getY() * 1.4 + 0.5, higher[1], 1e-9);
        assertEquals(0, higher[2], 1e-9);
        // straight up: no way across
        double[] vertical = FireballKnockback.leap(new Vector(0, 1, 0));
        assertEquals(0, vertical[0], 1e-9);
        assertEquals(1.9, vertical[1], 1e-9);
        assertEquals(0, vertical[2], 1e-9);
    }

    @Test
    void theBarFillsUpUntilTheDoubleJumpIsReady() {
        assertEquals(1f, FireballKnockback.gustBar(0, 3), 1e-6, "ready: a full bar");
        assertEquals(1f, FireballKnockback.gustBar(-500, 3), 1e-6);
        assertEquals(0f, FireballKnockback.gustBar(3000, 3), 1e-6, "just used: empty");
        assertEquals(0.5f, FireballKnockback.gustBar(1500, 3), 1e-6);
        assertEquals(1f, FireballKnockback.gustBar(1500, 0), 1e-6, "no wait between two double jumps");
    }

    @Test
    void withoutALimitAFullStackOfFireballs() {
        assertEquals(64, FireballKnockback.fireballsOf(0));
        assertEquals(64, FireballKnockback.fireballsOf(-1));
        assertEquals(8, FireballKnockback.fireballsOf(8));
    }

    @Test
    void theSidesStartApartOnThePlatform() {
        assertEquals(5, FireballKnockback.startDistance(10), 1e-9);
        assertEquals(10, FireballKnockback.startDistance(20), 1e-9);
        assertEquals(3, FireballKnockback.startDistance(5), 1e-9, "never closer than 3 blocks from the middle");
        assertTrue(FireballKnockback.startDistance(30) < 30, "on the platform");
    }

    @Test
    void threeSidesStartAroundThePlatformFacingTheMiddle() {
        double distance = 10;
        for (int side = 0; side < 3; side++) {
            double[] start = FireballKnockback.start(side, 3, distance);
            assertEquals(distance, Math.hypot(start[0], start[1]), 1e-9, "side " + side + ", as far from the middle as the others");
            // the way a yaw looks in Minecraft: x -sin(yaw), z cos(yaw); towards the middle
            double yaw = Math.toRadians(start[2]);
            assertEquals(-start[0] / distance, -Math.sin(yaw), 1e-9, "side " + side + " looks at the middle");
            assertEquals(-start[1] / distance, Math.cos(yaw), 1e-9, "side " + side + " looks at the middle");
            double[] next = FireballKnockback.start((side + 1) % 3, 3, distance);
            assertEquals(distance * Math.sqrt(3), Math.hypot(next[0] - start[0], next[1] - start[1]), 1e-9,
                    "a third of the way round from the next one");
        }
        double[] first = FireballKnockback.start(0, 3, distance);
        assertEquals(-distance, first[0], 1e-9, "the first side west of the middle");
        assertEquals(0, first[1], 1e-9);
        assertEquals(-90, first[2], 1e-9, "looking east");
        // with two sides: west and east, as the duels
        double[] east = FireballKnockback.start(1, 2, distance);
        assertEquals(distance, east[0], 1e-9);
        assertEquals(0, east[1], 1e-9);
        assertEquals(90, east[2], 1e-6, "looking west");
    }

    @Test
    void theScoreLineShowsTheWinnerFirst() {
        int[] scores = {0, 2, 1};
        assertEquals("(0 - 2 - 1)", FireballKnockback.scoreLine(scores, -1), "in the order of the sides");
        assertEquals("(2 - 0 - 1)", FireballKnockback.scoreLine(scores, 1), "the winner's first, then the others in order");
        assertEquals("(1 - 0 - 2)", FireballKnockback.scoreLine(scores, 2));
    }

    @Test
    void theOthersAreNamedInOneLine() {
        assertEquals("A", FireballKnockback.joined(Arrays.asList("A")));
        assertEquals("A and B", FireballKnockback.joined(Arrays.asList("A", "B")));
        assertEquals("A, B and C", FireballKnockback.joined(Arrays.asList("A", "B", "C")));
    }

    @Test
    void theFourSidesHaveTheirColours() {
        assertEquals("Red", FireballKnockback.nameOfSide(0));
        assertEquals("Blue", FireballKnockback.nameOfSide(1));
        assertEquals("Green", FireballKnockback.nameOfSide(2));
        assertEquals("Yellow", FireballKnockback.nameOfSide(3), "the fourth side of the 1v1v1v1");
        assertEquals(ChatColor.GREEN, FireballKnockback.chatOf(2));
        assertEquals(ChatColor.YELLOW, FireballKnockback.chatOf(3));
        assertEquals(Shapes.YELLOW, FireballKnockback.SIDE_WOOL[3]);
        assertEquals(4, FireballKnockback.SIDE_WOOL.length, "a colour of wool for each side");
        assertEquals(4, FireballKnockback.SIDE_CHAT.length);
        assertEquals(4, FireballKnockback.SIDE_NAMES.length);
        assertEquals(4, new HashSet<>(Arrays.asList(FireballKnockback.SIDE_NAMES)).size(), "four colours apart");
    }

    @Test
    void twoAndFourSidesStartAroundThePlatformFacingTheMiddle() {
        double distance = 10;
        for (int count : new int[] {2, 4}) {
            for (int side = 0; side < count; side++) {
                double[] start = FireballKnockback.start(side, count, distance);
                assertEquals(distance, Math.hypot(start[0], start[1]), 1e-9, count + " sides, side " + side);
                double yaw = Math.toRadians(start[2]);
                assertEquals(-start[0] / distance, -Math.sin(yaw), 1e-9, count + " sides, side " + side + " looks at the middle");
                assertEquals(-start[1] / distance, Math.cos(yaw), 1e-9, count + " sides, side " + side + " looks at the middle");
                double[] next = FireballKnockback.start((side + 1) % count, count, distance);
                assertEquals(2 * distance * Math.sin(Math.PI / count), Math.hypot(next[0] - start[0], next[1] - start[1]), 1e-9,
                        count + " sides: the same way round from the next one");
            }
        }
        // four: west, north, east and south of the middle, a quarter of the way round each
        assertArrayEquals(new double[] {-distance, 0}, Arrays.copyOf(FireballKnockback.start(0, 4, distance), 2), 1e-9);
        assertArrayEquals(new double[] {0, -distance}, Arrays.copyOf(FireballKnockback.start(1, 4, distance), 2), 1e-9);
        assertArrayEquals(new double[] {distance, 0}, Arrays.copyOf(FireballKnockback.start(2, 4, distance), 2), 1e-9);
        assertArrayEquals(new double[] {0, distance}, Arrays.copyOf(FireballKnockback.start(3, 4, distance), 2), 1e-9);
    }

    @Test
    void theTeamsStartSideBySide() {
        double[] west = FireballKnockback.start(0, 2, 10);
        // a 2v2: one block on either side of the start, across the way they look (north and south)
        double[] left = FireballKnockback.beside(west, -0.5 * FireballKnockback.TEAMMATE_GAP);
        double[] right = FireballKnockback.beside(west, 0.5 * FireballKnockback.TEAMMATE_GAP);
        assertEquals(-10, left[0], 1e-9, "as far west as the start");
        assertEquals(-10, right[0], 1e-9);
        assertEquals(FireballKnockback.TEAMMATE_GAP, Math.abs(right[1] - left[1]), 1e-9, "two blocks apart");
        assertEquals(0, left[1] + right[1], 1e-9, "either side of the start");
        assertEquals(west[2], left[2], 1e-9, "looking the same way");
        assertEquals(west[2], right[2], 1e-9);
        // a 3v3 on the east: the middle one on the start
        double[] east = FireballKnockback.start(1, 2, 10);
        assertArrayEquals(east, FireballKnockback.beside(east, 0), 1e-9);
        double[] far = FireballKnockback.beside(east, 2);
        assertEquals(10, far[0], 1e-9);
        assertEquals(2, Math.abs(far[1]), 1e-9);
    }

    @Test
    void theTeamsAreKeptOnlyForTheSizesInTeams() {
        assertTrue(FireballKnockback.inTeams(new GameMode("fireball-knockback-2v2", "2v2", 2, 2, false)));
        assertTrue(FireballKnockback.inTeams(new GameMode("fireball-knockback-3v3", "3v3", 2, 3, false)));
        assertFalse(FireballKnockback.inTeams(new GameMode("fireball-knockback-1v1", "1v1", 2, 1, false)), "a player a side");
        assertFalse(FireballKnockback.inTeams(new GameMode("fireball-knockback", "1v1v1", 1, 3, false)),
                "one team of three from the lobby, each for themselves");
        assertFalse(FireballKnockback.inTeams(new GameMode("fireball-knockback-1v1v1v1", "1v1v1v1", 1, 4, false)));
    }

    @Test
    void aBlockPlacedLastsItsSeconds() {
        assertEquals(60, FireballKnockback.lifeTicks(3));
        assertEquals(20, FireballKnockback.lifeTicks(1));
    }

    @Test
    void checksItsSettings() {
        assertNull(FireballKnockback.Settings.check(20, 1.5, 1.2, 0, 3, 3));
        assertTrue(FireballKnockback.Settings.check(4, 1.5, 1.2, 0, 3, 3).startsWith("rayon"));
        assertTrue(FireballKnockback.Settings.check(31, 1.5, 1.2, 0, 3, 3).startsWith("rayon"));
        assertTrue(FireballKnockback.Settings.check(10, 0.4, 1.2, 0, 3, 3).startsWith("recul"));
        assertTrue(FireballKnockback.Settings.check(10, 1.5, 5.5, 0, 3, 3).startsWith("recul"));
        assertTrue(FireballKnockback.Settings.check(10, 1.5, 1.2, 65, 3, 3).startsWith("fireballs"));
        assertTrue(FireballKnockback.Settings.check(10, 1.5, 1.2, -1, 3, 3).startsWith("fireballs"));
        assertTrue(FireballKnockback.Settings.check(10, 1.5, 1.2, 0, 61, 3).startsWith("souffle"));
        assertTrue(FireballKnockback.Settings.check(10, 1.5, 1.2, 0, 3, 0).startsWith("blocs"));
        assertTrue(FireballKnockback.Settings.check(10, 1.5, 1.2, 0, 3, 31).startsWith("blocs"));
    }

    @Test
    void theBundledSettingsAreAccepted() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
        assertNotNull(config.getConfigurationSection("fireball-knockback"));
        assertNull(FireballKnockback.Settings.check(config.getInt("fireball-knockback.rayon"),
                config.getDouble("fireball-knockback.recul-horizontal"), config.getDouble("fireball-knockback.recul-vertical"),
                config.getInt("fireball-knockback.fireballs"), config.getInt("fireball-knockback.souffle-secondes"),
                config.getInt("fireball-knockback.blocs-secondes")));
        assertEquals(20, config.getInt("fireball-knockback.rayon"), "a much bigger platform (the owner, 22/11): 10 before");
        assertEquals(3, config.getInt("fireball-knockback.blocs-secondes"), "the blocks go fast (to confirm)");
        int points = config.getInt("fireball-knockback.points-pour-gagner");
        assertTrue(points >= 1 && points <= 10);
        assertTrue(config.getList("fireball-knockback.cartes").isEmpty(), "no map yet: the plugin's platform");
    }
}
