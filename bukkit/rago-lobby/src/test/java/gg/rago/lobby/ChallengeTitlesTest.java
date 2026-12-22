package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.lobby.api.Challenge;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

/** The challenges of Bed Wars Challenges (the analysis of 5/12) and their titles in the lobby. */
class ChallengeTitlesTest {

    private static final UUID ALICE = new UUID(0, 1);

    @Test
    void tenChallengesEachWithItsTitle() {
        assertEquals(10, Challenge.values().length);
        Set<String> ids = new HashSet<>();
        Set<String> titles = new HashSet<>();
        for (Challenge challenge : Challenge.values()) {
            assertTrue(challenge.id.matches("[a-z]+(-[a-z]+)*"), challenge.id);
            assertTrue(ids.add(challenge.id), "one id each: " + challenge.id);
            assertTrue(titles.add(challenge.title), "one title each: " + challenge.title);
            assertSame(challenge, Challenge.of(challenge.id));
            assertNotNull(challenge.icon, challenge.id);
            assertFalse(challenge.description.isEmpty(), challenge.id);
            for (String line : challenge.description) {
                assertTrue(line.length() <= 30, challenge.id + ", a line of the menu: " + line);
            }
        }
        assertFalse(ids.contains(Challenge.MASTER_ID), "the title of all of them is no challenge");
        assertFalse(titles.contains(Challenge.MASTER_TITLE));
        assertNull(Challenge.of(Challenge.MASTER_ID));
        assertNull(Challenge.of("nope"));
        assertNull(Challenge.of(null));
        assertEquals(600, Challenge.SPEEDRUN_SECONDS);
        assertTrue(String.join(" ", Challenge.SPEEDRUN.description).contains("10 minutes"), "what the menu says");
        assertEquals(4, Challenge.OPEN_BED_RADIUS);
        assertTrue(String.join(" ", Challenge.OPEN_BED.description).contains("4 blocks"), "what the menu says");
        assertEquals(0, Challenge.countDone(Collections.<String>emptyList()));
        assertEquals(0, Challenge.countDone(null));
        assertEquals(2, Challenge.countDone(Arrays.asList("no-armour", "speedrun", "gone")), "the challenges it knows only");
        assertFalse(Challenge.allDone(Arrays.asList("no-armour", "speedrun")));
        List<String> every = new java.util.ArrayList<>();
        for (Challenge challenge : Challenge.values()) {
            every.add(challenge.id);
        }
        assertTrue(Challenge.allDone(every));
    }

    @Test
    void aChallengeDoneGivesItsTitleToWear() {
        Titles titles = Titles.defaults();
        PlayerStats alice = new PlayerStats(ALICE, "Alice");
        assertEquals(ChatColor.GOLD + "Unarmoured", Titles.challengeText("no-armour"));
        assertEquals(ChatColor.LIGHT_PURPLE + "Challenge Master", Titles.challengeText(Challenge.MASTER_ID));
        assertNull(Titles.challengeText("nope"));
        alice.setTitleChoice(Titles.CHALLENGE + "no-armour");
        assertNull(titles.challengeTitle(alice, alice.titleChoice()), "not done yet");
        assertNull(titles.worn(alice), "no title of wins either: none");
        assertTrue(alice.completeChallenge("no-armour"));
        assertFalse(alice.completeChallenge("no-armour"), "once");
        assertFalse(alice.completeChallenge(""));
        assertFalse(alice.completeChallenge(null));
        Titles.Title worn = titles.worn(alice);
        assertEquals(ChatColor.GOLD + "Unarmoured", worn.text());
        assertEquals(ChatColor.DARK_GRAY + "[" + ChatColor.GOLD + "Unarmoured" + ChatColor.DARK_GRAY + "] ", worn.tag());
        assertNull(worn.step, "a title of a challenge, not of wins");
        assertEquals(Titles.CHALLENGE + "no-armour", worn.family.key);
        // the master's: every challenge done
        alice.setTitleChoice(Titles.CHALLENGE + Challenge.MASTER_ID);
        assertNull(titles.challengeTitle(alice, alice.titleChoice()), "one of ten");
        for (Challenge challenge : Challenge.values()) {
            alice.completeChallenge(challenge.id);
        }
        assertEquals(ChatColor.LIGHT_PURPLE + "Challenge Master", titles.worn(alice).text());
        assertNull(titles.challengeTitle(alice, Titles.CHALLENGE + "nope"));
        assertNull(titles.challengeTitle(alice, "sumo"), "a family, not a challenge");
    }

    @Test
    void theChallengesAreKeptInTheProfile() throws Exception {
        PlayerStats alice = new PlayerStats(ALICE, "Alice");
        alice.completeChallenge("wool-only");
        alice.completeChallenge("speedrun");
        String yaml = StatsFiles.toYaml(alice);
        assertTrue(yaml.contains("defis"), yaml);
        PlayerStats read = StatsFiles.fromYaml(ALICE, yaml);
        assertEquals(Arrays.asList("wool-only", "speedrun"), new java.util.ArrayList<>(read.challenges()));
        assertEquals(yaml, StatsFiles.toYaml(read));
        assertFalse(StatsFiles.toYaml(new PlayerStats(ALICE, "Alice")).contains("defis"), "none: no line");
    }

    @Test
    void theMenuCentresEachRowOfSeven() {
        assertEquals(19, ChallengesMenu.slot(0, 10), "the third row, from its second slot");
        assertEquals(25, ChallengesMenu.slot(6, 10), "seven in the first row");
        assertEquals(30, ChallengesMenu.slot(7, 10), "three in the second row, centred");
        assertEquals(32, ChallengesMenu.slot(9, 10));
        Set<Integer> slots = new HashSet<>();
        for (int i = 0; i < Challenge.values().length; i++) {
            int slot = ChallengesMenu.slot(i, Challenge.values().length);
            assertTrue(slots.add(slot), "one slot each");
            assertTrue(slot > 8 && slot < 36 && slot % 9 != 0 && slot % 9 != 8, "inside the frame: " + slot);
        }
    }
}
