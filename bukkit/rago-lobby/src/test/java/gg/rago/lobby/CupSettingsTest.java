package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import java.util.Arrays;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class CupSettingsTest {

    private static ConfigurationSection section(String yaml) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("coupe-rago:\n" + yaml);
        return config.getConfigurationSection("coupe-rago");
    }

    private static void assertInvalid(String yaml, String message) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> CupSettings.read(section(yaml)));
        assertTrue(e.getMessage().contains(message), e.getMessage());
    }

    @Test
    void withoutTheSectionTheDefaults() {
        CupSettings settings = CupSettings.read(null);
        assertTrue(settings.enabled);
        assertEquals(4, settings.minPlayers);
        assertEquals(32, settings.maxPlayers);
        assertEquals(180, settings.registrationSeconds);
        assertEquals(45, settings.breakSeconds);
        assertEquals(15, settings.roundMinutes);
        assertEquals(6, settings.maxGames);
        assertEquals(1, settings.lateRounds);
        assertEquals(16, settings.qualifiers);
        assertEquals(15, settings.points.first);
        assertEquals(3, settings.points.last);
        assertEquals(1, settings.points.perKill);
        assertEquals(5, settings.points.maxKills);
        assertEquals(1000, settings.xpWinner);
        assertEquals(600, settings.xpSecond);
        assertEquals(400, settings.xpThird);
        assertEquals(100, settings.xpPlayed);
        assertEquals("cup-top-bed-fight", settings.finalMode);
        // Abel's list: Bridge Race, Rising Void, Top Bridge FFA, Fireball Royale, a final in Top BedFight: 5 rounds
        assertEquals(5, settings.totalRounds());
        assertEquals(Arrays.asList("cup-bridge-race"), settings.rounds.get(0).choices);
        assertEquals(Arrays.asList("cup-rising-void"), settings.rounds.get(1).choices);
        assertEquals(Arrays.asList("cup-top-bridge-ffa"), settings.rounds.get(2).choices);
        CupSettings.Round last = settings.rounds.get(3);
        assertTrue(last.vote(), "the eliminated vote the last round");
        assertEquals(2, last.factor, "the last round counts double");
        assertEquals("cup-fireball-royale", last.choices.get(0), "Fireball Royale first: chosen without a vote");
        assertEquals(7, settings.modes().size(), "the seven cup modes, the final's too");
    }

    @Test
    void theBundledConfigIsTheDefaultsOnModesOfTheCatalog() throws Exception {
        YamlConfiguration bundled = LobbySettingsTest.bundledConfig();
        CupSettings settings = CupSettings.read(bundled.getConfigurationSection("coupe-rago"));
        CupSettings defaults = CupSettings.read(null);
        assertEquals(defaults.modes(), settings.modes());
        assertEquals(defaults.maxGames, settings.maxGames);
        assertEquals(defaults.qualifiers, settings.qualifiers);
        LobbySettings lobby = LobbySettings.load(bundled);
        for (String mode : settings.modes()) {
            assertTrue(CupSettings.cupMode(mode), mode);
            assertNotNull(lobby.catalog().get(mode), "a mode of the catalog: " + mode);
            assertTrue(lobby.display(mode).hidden(), "played only in the cup: " + mode);
        }
        GameMode last = lobby.catalog().get(settings.finalMode);
        assertEquals(2, last.teams(), "the final: a duel");
        assertEquals(1, last.playersPerTeam());
    }

    @Test
    void aRoundIsOneModeOrAVoteAndMayCountDouble() {
        CupSettings.Round one = CupSettings.round("cup-bridge-race");
        assertFalse(one.vote());
        assertEquals(1, one.factor);
        CupSettings.Round vote = CupSettings.round("  x3 cup-a  cup-b cup-a ");
        assertEquals(Arrays.asList("cup-a", "cup-b"), vote.choices, "each once");
        assertEquals(3, vote.factor);
        assertThrows(IllegalArgumentException.class, () -> CupSettings.round("bridge-race"), "only the cup's modes");
        assertThrows(IllegalArgumentException.class, () -> CupSettings.round("cup-"));
        assertThrows(IllegalArgumentException.class, () -> CupSettings.round("x4 cup-a"));
        assertThrows(IllegalArgumentException.class, () -> CupSettings.round("x2"));
        assertThrows(IllegalArgumentException.class, () -> CupSettings.round("cup-a cup-b cup-c cup-d cup-e cup-f"));
        assertThrows(IllegalArgumentException.class, () -> CupSettings.round("Cup-A"));
    }

    @Test
    void theCupModesStartWithCup() {
        assertTrue(CupSettings.cupMode("cup-top-bed-fight"));
        assertFalse(CupSettings.cupMode("top-bed-fight-1v1"));
        assertFalse(CupSettings.cupMode("cup-"));
        assertFalse(CupSettings.cupMode(null));
    }

    @Test
    void badValuesAreRefusedWithTheirKey() throws Exception {
        CupSettings settings = CupSettings.read(section("  actif: false\n  parties-max: 2\n  manches: [\"cup-x\"]\n"));
        assertFalse(settings.enabled);
        assertEquals(2, settings.maxGames);
        assertEquals(2, settings.totalRounds());
        assertInvalid("  parties-max: 0\n", "parties-max");
        assertInvalid("  parties-max: 33\n", "parties-max");
        assertInvalid("  joueurs-min: 1\n", "joueurs-min");
        assertInvalid("  joueurs-min: 10\n  joueurs-max: 8\n", "joueurs-max");
        assertInvalid("  points-premier: 5\n  points-dernier: 6\n", "points-dernier");
        assertInvalid("  qualifies: lots\n", "qualifies");
        assertInvalid("  manches: []\n", "manches");
        assertInvalid("  manches: [cup-a, cup-b, cup-c, cup-d, cup-e, cup-f, cup-g, cup-h, cup-i, cup-j]\n", "manches");
        assertInvalid("  manches: [\"top-bridge-ffa\"]\n", "manches");
        assertInvalid("  finale: top-bed-fight-1v1\n", "finale");
    }
}
