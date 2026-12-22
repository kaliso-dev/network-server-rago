package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/**
 * The eleven maps of the redo of 21/12 (in the style of Hypixel and Minemen), as the server plays them:
 * each listed by the modes it was made for in the config.yml of the plugin, after the map those modes
 * had, made by the plugin the first time it is played, a map of its own modes only, with as many
 * complete teams as the biggest of its modes (their teams in the lobby's config.yml).
 */
class RedoMapsWiringTest {
    /** A map of the redo: its layout, its modes and the most teams one of them has. */
    private static final class Redo {
        final String world;
        final Consumer<BedwarsMap> layout;
        final String first;
        final List<String> modes;
        final int teams;

        Redo(String world, Consumer<BedwarsMap> layout, String first, int teams, String... modes) {
            this.world = world;
            this.layout = layout;
            this.first = first;
            this.teams = teams;
            this.modes = Arrays.asList(modes);
        }
    }

    private static final String[] BED_FIGHT = {"bed-fight-1v1", "bed-fight-2v2", "bed-fight-1v2", "swap-bed-fight-1v3",
        "handicap-bed-fight-1v1", "handicap-bed-fight-2v2", "handicap-draft-bed-fight-1v1", "eco-rounds-1v1",
        "eco-rounds-2v2", "eco-fixed-budget-1v1", "rbw-roles-2v2", "rbw-roles-4v4", "ranked-bed-fight-1v1"};

    private static List<Redo> redo() {
        List<Redo> maps = new ArrayList<>();
        maps.add(new Redo(RagoSakuraMap.WORLD, RagoSakuraMap::layout, "BedFight", 2, BED_FIGHT));
        maps.add(new Redo(RagoMesaMap.WORLD, RagoMesaMap::layout, "BedFight", 2, BED_FIGHT));
        maps.add(new Redo(RagoTundraMap.WORLD, RagoTundraMap::layout, "BedFight", 2, BED_FIGHT));
        maps.add(new Redo(RagoJungleMap.WORLD, RagoJungleMap::layout, "BedFight", 2, BED_FIGHT));
        maps.add(new Redo(RagoInfernoMap.WORLD, RagoInfernoMap::layout, "BedFight", 2, BED_FIGHT));
        maps.add(new Redo(RagoOlympusMap.WORLD, RagoOlympusMap::layout, RagoBlazeMap.WORLD, 8, "fireball-royale-1v1",
                "fireball-royale-2v2", "fireball-royale-1v1v1v1", "fireball-royale-8", "cup-fireball-royale"));
        maps.add(new Redo(RagoGroveMap.WORLD, RagoGroveMap::layout, RisingVoidMap.WORLD, 4, "rising-void-1v1",
                "rising-void-2v2", "rising-void-1v1v1v1", "cup-rising-void"));
        maps.add(new Redo(RagoSkyportMap.WORLD, RagoSkyportMap::layout, EmeraldRushMap.WORLD, 2, "emerald-rush-1v1",
                "emerald-rush-2v2", "emerald-rush-3v3"));
        maps.add(new Redo(RagoFoundryMap.WORLD, RagoFoundryMap::layout, LivingBedMap.WORLD, 2, "living-bed-3v3",
                "living-bed-4v4"));
        maps.add(new Redo(RagoAtlantisMap.WORLD, RagoAtlantisMap::layout, TowerFastMap.WORLD, 2, "tower-fast-1v1",
                "tower-fast-2v2"));
        maps.add(new Redo(RagoMoonbaseMap.WORLD, RagoMoonbaseMap::layout, CtfMaps.BRIDGE, 2, "ctf-bridge-1v1",
                "ctf-bridge-2v2"));
        maps.add(new Redo(RagoPalazzoMap.WORLD, RagoPalazzoMap::layout, BreachMap.WORLD, 2, "breach-2v2", "breach-3v3",
                "breach-4v4"));
        return maps;
    }

    private static BedwarsSettings bundled() throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/resources/config.yml"),
                StandardCharsets.UTF_8)) {
            return BedwarsSettings.read(YamlConfiguration.loadConfiguration(reader));
        }
    }

    @Test
    void eachMapIsListedByItsModesAfterTheMapTheyHadAndByNoOther() throws Exception {
        BedwarsSettings settings = bundled();
        Map<String, Set<String>> listedBy = new LinkedHashMap<>();
        for (String mode : settings.modes()) {
            for (String map : settings.mapsOf(mode)) {
                listedBy.computeIfAbsent(map.toLowerCase(Locale.ROOT), name -> new HashSet<>()).add(mode);
            }
        }
        for (Redo map : redo()) {
            assertTrue(settings.playsMap(map.world), map.world + ": made the first time it is played");
            assertEquals(new HashSet<>(map.modes), listedBy.get(map.world.toLowerCase(Locale.ROOT)),
                    map.world + ": the modes it was made for, and no other");
            for (String mode : map.modes) {
                List<String> maps = settings.mapsOf(mode);
                assertEquals(map.first, maps.get(0), mode + ": the map it had first");
                assertTrue(maps.contains(map.world), mode + ": " + map.world);
            }
        }
    }

    @Test
    void eachMapIsOfItsOwnModesOnlyWithANameOfItsOwn() {
        Set<String> names = new HashSet<>();
        for (String other : Arrays.asList(CtfMaps.BRIDGE, CtfMaps.CASTLE, RisingVoidMap.WORLD, TowerFastMap.WORLD,
                BattleRoyaleMap.WORLD, BedHuntMap.WORLD, BridgeRaceMap.WORLD, RailRushMap.WORLD, EmeraldRushMap.WORLD,
                RagoBlazeMap.WORLD, BreachMap.WORLD, RagoArsenalMap.WORLD, RagoReefMap.WORLD, SkyClaimMap.WORLD,
                LivingBedMap.WORLD, ChainedMap.WORLD, SkyHeistMap.WORLD, BotLanesMap.WORLD, BastionMap.WORLD, DemoMap.WORLD, "BedFight")) {
            names.add(other.toLowerCase(Locale.ROOT));
        }
        for (Redo map : redo()) {
            assertTrue(names.add(map.world.toLowerCase(Locale.ROOT)), map.world + ": a name of its own");
            assertTrue(MapStore.ownModesOnly(map.world), map.world + ": never a game of Bed Wars on it");
            assertTrue(MapStore.ownModesOnly(map.world.toUpperCase(Locale.ROOT)), map.world + ": whatever the case");
            assertFalse(CtfMaps.isCtfMap(map.world), map.world + ": the log line of the other maps the plugin makes");
        }
        assertFalse(MapStore.ownModesOnly("BedFight"), "the owner's map stays a map of Bed Wars");
    }

    @Test
    void eachMapHasTheTeamsOfTheBiggestOfItsModes() {
        for (Redo map : redo()) {
            BedwarsMap made = new BedwarsMap(map.world);
            map.layout.accept(made);
            assertTrue(made.playable(), map.world + ": ready to play once made");
            assertTrue(made.completeTeams().size() >= map.teams,
                    map.world + ": " + made.completeTeams().size() + " complete teams for " + map.teams);
        }
    }
}
