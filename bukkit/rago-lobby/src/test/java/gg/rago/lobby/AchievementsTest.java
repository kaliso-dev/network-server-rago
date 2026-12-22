package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

/** The achievements: five tiers each, from what the stats count; points, files, the menu. */
class AchievementsTest {

    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final StatsBook.Names NAMES = id -> id.equals(ALICE) ? "Alice" : "Bob";
    private static final GameMode SUMO = new GameMode("sumo", "Sumo", 2, 1, false);
    private static final GameMode RANKED = new GameMode("ranked-1v1", "Ranked 1v1", 2, 1, true);
    private static final Achievements.Context LEVEL_1 = new Achievements.Context(1, id -> id.startsWith("ranked-"));

    @Test
    void everyAchievementHasFiveTiersGoingUpAndItsOwnId() {
        Set<String> ids = new HashSet<>();
        for (Achievements.Achievement achievement : Achievements.Achievement.values()) {
            assertTrue(ids.add(achievement.id()), "one id each: " + achievement.id());
            assertTrue(achievement.id().matches("[a-z]+"), "a word for the files: " + achievement.id());
            for (int tier = 2; tier <= Achievements.TIERS; tier++) {
                assertTrue(achievement.step(tier) > achievement.step(tier - 1), achievement.id() + " goes up");
            }
            assertEquals(0, achievement.tierOf(achievement.step(1) - 1));
            assertEquals(1, achievement.tierOf(achievement.step(1)));
            assertEquals(Achievements.TIERS, achievement.tierOf(Integer.MAX_VALUE));
            assertNotNull(Achievements.Achievement.of(achievement.id()));
        }
        assertEquals("Win 1,000 games", Achievements.Achievement.WINNER.goal(4));
        assertEquals(5, Achievements.pointsUpTo(1));
        assertEquals(75, Achievements.pointsUpTo(5), "5 + 10 + 15 + 20 + 25");
        assertEquals(Achievements.Achievement.values().length * 75, Achievements.maxPoints());
        assertEquals("IV", Achievements.roman(4));
        assertTrue(PlayerAchievements.slotOf(Achievements.Achievement.values().length - 1, Achievements.Achievement.values().length)
                < PlayerAchievements.BACK_SLOT - 9, "a free row above Go back");
        assertEquals(10, PlayerAchievements.slotOf(0, 13), "seven in the second row");
        assertEquals(19, PlayerAchievements.slotOf(7, 13), "six in the third, centred");
        assertEquals(24, PlayerAchievements.slotOf(12, 13));
    }

    @Test
    void theTiersReachedComeFromTheStatsAndStay() throws Exception {
        StatsBook book = new StatsBook(0, NetworkLevel.DEFAULT);
        for (int i = 0; i < 12; i++) {
            book.record(i % 2 == 0 ? SUMO : RANKED, Collections.singletonList(ALICE), Collections.singletonList(BOB), NAMES,
                    1_780_000_000_000L + i * 60_000L);
        }
        PlayerStats alice = book.get(ALICE);
        alice.friends().add(BOB);
        List<Achievements.Reached> reached = Achievements.reached(alice, LEVEL_1);
        assertEquals(Achievements.Achievement.WINNER, reached.get(0).achievement, "in the order of the menu");
        assertEquals(1, reached.get(0).to, "12 wins: Winner I");
        assertEquals(5, reached.get(0).points());
        assertTrue(contains(reached, Achievements.Achievement.ON_FIRE, 1), "6 in a row in each mode: On Fire I");
        assertTrue(contains(reached, Achievements.Achievement.RANKED, 1), "6 ranked wins");
        assertTrue(contains(reached, Achievements.Achievement.FRIENDLY, 1));
        assertFalse(contains(reached, Achievements.Achievement.VETERAN, 1), "level 1");

        for (Achievements.Reached each : reached) {
            alice.setAchievement(each.achievement.id(), each.to);
        }
        assertTrue(Achievements.reached(alice, LEVEL_1).isEmpty(), "reached once");
        Achievements.Reached veteran = Achievements.reached(alice, new Achievements.Context(10, LEVEL_1.ranked)).get(0);
        assertEquals(Achievements.Achievement.VETERAN, veteran.achievement);
        assertEquals(2, veteran.to, "level 10: tiers I and II at once");
        assertEquals(15, veteran.points());

        alice.resetStats();
        assertTrue(Achievements.reached(alice, LEVEL_1).isEmpty(), "a reset of the stats takes no tier back");
        assertTrue(alice.achievement("winner") > 0);

        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(alice));
        assertEquals(alice.achievements(), read.achievements());
        assertEquals("", read.achievementsSince(), "never looked at yet");
        alice.setAchievementsSince("2026-12-05");
        assertEquals("2026-12-05", StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(alice)).achievementsSince());
        alice.setAchievement("winner", 9);
        assertEquals(Achievements.TIERS, alice.achievement("winner"), "five tiers at most");
        alice.setAchievement("gone", 3);
        assertEquals(Achievements.points(read.achievements()) - Achievements.pointsUpTo(1) + Achievements.pointsUpTo(5),
                Achievements.points(alice.achievements()), "an id no longer known counts nothing");
    }

    @Test
    void whatThePlayerReads() {
        Achievements.Reached reached = new Achievements.Reached(Achievements.Achievement.WINNER, 1, 2);
        assertEquals("ACHIEVEMENT! Winner II: Win 50 games (+10 achievement points, +100 Rago Points)",
                ChatColor.stripColor(PlayerAchievements.unlocked(reached, 100)));
        List<String> lore = PlayerAchievements.lore(Achievements.Achievement.WINNER, 1, 20);
        assertEquals("✔ I: Win 10 games", ChatColor.stripColor(lore.get(0)));
        assertEquals("✖ II: Win 50 games", ChatColor.stripColor(lore.get(1)));
        assertTrue(ChatColor.stripColor(String.join("\n", lore)).contains("20/50"));
        assertTrue(ChatColor.stripColor(String.join("\n", lore)).contains("+10 achievement points, +100 Rago Points"));
    }

    private static boolean contains(List<Achievements.Reached> reached, Achievements.Achievement achievement, int atMost) {
        for (Achievements.Reached each : reached) {
            if (each.achievement == achievement && each.to >= 1 && each.to <= atMost) {
                return true;
            }
        }
        return false;
    }
}
