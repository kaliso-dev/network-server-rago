package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class SeasonBansTest {

    private static final String NEVER = "Not sold in ranked this season.";
    private static final String AFTER_BED = "Sold in ranked once your bed is broken.";

    private static SeasonBans read(String text) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return SeasonBans.read(yaml.getConfigurationSection(SeasonBans.SECTION), ShopCatalog.standard());
    }

    @Test
    void theRankedBedwarsListByDefault() {
        SeasonBans bans = SeasonBans.defaults();
        assertEquals(NEVER, bans.refused("ranked-2v2", 2, "obsidian", true));
        assertEquals(NEVER, bans.refused("ranked-4v4", 2, "bow_(power_i__punch_i)", false), "never, even without a bed");
        assertEquals(NEVER, bans.refused("ranked-1v1", 7, "stick", true), "every season");
        assertEquals(AFTER_BED, bans.refused("ranked-3v3", 2, "ender_pearl", true));
        assertNull(bans.refused("ranked-3v3", 2, "ender_pearl", false), "the bed broken: sold");
        assertNull(bans.refused("ranked-3v3", 2, "wool", true));
        assertNull(bans.refused("first-rush", 2, "obsidian", true), "not a ranked mode");
        // every id is one of the shop
        ShopCatalog shop = ShopCatalog.standard();
        for (String id : SeasonBans.DEFAULT_NEVER) {
            assertEquals(id, shop.byId(id).id());
        }
        for (String id : SeasonBans.DEFAULT_AFTER_BED) {
            assertEquals(id, shop.byId(id).id());
        }
    }

    @Test
    void eachSeasonItsOwnList() throws Exception {
        SeasonBans bans = read(SeasonBans.SECTION + ":\n  modes: [ranked-2v2]\n  saisons:\n"
                + "    toutes:\n      jamais: [obsidian]\n"
                + "    3:\n      jamais: [TOWER]\n      apres-lit: [water, tower]\n");
        assertEquals(NEVER, bans.refused("ranked-2v2", 2, "obsidian", true), "a season without its own: toutes");
        assertNull(bans.refused("ranked-2v2", 3, "obsidian", true), "season 3 has its own");
        assertEquals(NEVER, bans.refused("ranked-2v2", 3, "tower", false), "any case; never wins over after the bed");
        assertEquals(AFTER_BED, bans.refused("ranked-2v2", 3, "water", true));
        assertNull(bans.refused("ranked-1v1", 3, "tower", true), "its modes only");
        SeasonBans free = read(SeasonBans.SECTION + ":\n  saisons:\n    2:\n      jamais: [stick]\n");
        assertNull(free.refused("ranked-1v1", 1, "obsidian", true), "without toutes, the other seasons sell everything");
        assertEquals(NEVER, free.refused("ranked-1v1", 2, "stick", true));
        assertEquals(SeasonBans.DEFAULT_MODES, Arrays.asList(free.modes().toArray()));
        assertThrows(IllegalArgumentException.class, () -> read(SeasonBans.SECTION + ":\n  saisons:\n    toutes:\n"
                + "      jamais: [diamond]\n"), "not an item of the shop");
        assertThrows(IllegalArgumentException.class, () -> read(SeasonBans.SECTION + ":\n  saisons:\n    ete:\n"
                + "      jamais: [stick]\n"), "not a season");
        assertThrows(IllegalArgumentException.class, () -> read(SeasonBans.SECTION + ":\n  saisons:\n    0:\n"
                + "      jamais: [stick]\n"));
        assertThrows(IllegalArgumentException.class, () -> read(SeasonBans.SECTION + ":\n  modes: ranked-1v1\n"));
        assertThrows(IllegalArgumentException.class, () -> read(SeasonBans.SECTION + ":\n  saisons:\n    toutes:\n"
                + "      jamais: stick\n"));
    }

    @Test
    void theBundledConfigHoldsTheDefaults() throws Exception {
        YamlConfiguration yaml;
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/resources/config.yml"),
                StandardCharsets.UTF_8)) {
            yaml = YamlConfiguration.loadConfiguration(reader);
        }
        SeasonBans bundled = SeasonBans.read(yaml.getConfigurationSection(SeasonBans.SECTION), ShopCatalog.standard());
        SeasonBans defaults = SeasonBans.defaults();
        assertEquals(defaults.modes(), bundled.modes());
        assertEquals(defaults.of(1).never, bundled.of(1).never);
        assertEquals(defaults.of(1).afterBed, bundled.of(1).afterBed);
    }
}
