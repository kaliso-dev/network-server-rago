package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PreGameSettingsTest {

    private static PreGameSettings read(String text) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return PreGameSettings.read(yaml.getConfigurationSection("classe"));
    }

    @Test
    void theRankedBedwarsModesByDefault() throws Exception {
        PreGameSettings defaults = read("adresse: rago.gg\n");
        assertTrue(defaults.votes("ranked-1v1"));
        assertFalse(defaults.drafts("ranked-1v1"), "no team to pick in a 1v1");
        assertTrue(defaults.drafts("ranked-4v4"));
        assertFalse(defaults.votes("sumo"));
        assertEquals(5, defaults.maps());
        assertEquals(10, defaults.voteSeconds());
        assertEquals(10, defaults.pickSeconds());
        PreGameSettings empty = read("classe:\n  remboursement:\n    jours: 7\n");
        assertEquals(defaults.voteModes(), empty.voteModes());
        assertEquals(defaults.draftModes(), empty.draftModes());
    }

    @Test
    void asWritten() throws Exception {
        PreGameSettings own = read("classe:\n  vote-maps:\n    modes: [ranked-2v2]\n    maps: 3\n    secondes: 15\n"
                + "  draft:\n    modes: []\n    secondes: 20\n");
        assertTrue(own.votes("ranked-2v2"));
        assertFalse(own.votes("ranked-1v1"));
        assertEquals(new ArrayList<String>(), new ArrayList<>(own.draftModes()), "[] turns it off");
        assertEquals(3, own.maps());
        assertEquals(15, own.voteSeconds());
        assertEquals(20, own.pickSeconds());
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  vote-maps:\n    maps: 1\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  vote-maps:\n    maps: 8\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  draft:\n    secondes: 2\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  draft:\n    secondes: dix\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  draft:\n    modes: ranked-2v2\n"));
        assertThrows(IllegalArgumentException.class, () -> read("classe:\n  vote-maps: oui\n"));
    }

    @Test
    void theBundledConfigHoldsTheDefaults() throws Exception {
        YamlConfiguration bundled;
        try (Reader reader = new InputStreamReader(PreGameSettingsTest.class.getResourceAsStream("/config.yml"),
                StandardCharsets.UTF_8)) {
            bundled = YamlConfiguration.loadConfiguration(reader);
        }
        assertTrue(bundled.isConfigurationSection("classe.vote-maps"));
        assertTrue(bundled.isConfigurationSection("classe.draft"));
        PreGameSettings written = PreGameSettings.read(bundled.getConfigurationSection("classe"));
        PreGameSettings defaults = PreGameSettings.defaults();
        assertEquals(defaults.voteModes(), written.voteModes());
        assertEquals(defaults.draftModes(), written.draftModes());
        assertEquals(defaults.maps(), written.maps());
        assertEquals(defaults.voteSeconds(), written.voteSeconds());
        assertEquals(defaults.pickSeconds(), written.pickSeconds());
    }
}
