package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class BedwarsSettingsTest {
    /**
     * The maps of every mode of Bed Fight: the owner's BedFight, and the five the plugin makes since the
     * redo of 21/12 in the style of Hypixel and Minemen.
     */
    private static final List<String> BED_FIGHT_MAPS = Arrays.asList("BedFight", RagoSakuraMap.WORLD, RagoMesaMap.WORLD,
            RagoTundraMap.WORLD, RagoJungleMap.WORLD, RagoInfernoMap.WORLD);

    @Test
    void teammatesAtTheForgeGetWhatOnePicksUpThere() throws Exception {
        assertEquals(2.5, BedwarsSettings.read(bundled()).forgeShare(), 0.0, "the 5 x 5 blocks around the forge");
        YamlConfiguration config = new YamlConfiguration();
        assertEquals(2.5, BedwarsSettings.read(config).forgeShare(), 0.0, "the same without the setting");
        config.set("forge.partage-rayon", 0);
        assertEquals(0.0, BedwarsSettings.read(config).forgeShare(), 0.0, "0: each keeps what they pick up");
        config.set("forge.partage-rayon", 9);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(config));
        assertTrue(error.getMessage().startsWith("forge.partage-rayon: "), error.getMessage());
        Location forge = new Location(null, 10.5, 64.5, 10.5);
        assertTrue(BedwarsGame.atForge(forge, new Location(null, 11.9, 64.5, 10.5), 2.5), "standing on it");
        assertTrue(BedwarsGame.atForge(forge, new Location(null, 12.5, 63.5, 10.5), 2.5), "next to it, a step lower");
        assertTrue(BedwarsGame.atForge(forge, new Location(null, 8.1, 64.5, 12.9), 2.5), "in a corner of its 5 x 5 blocks");
        assertFalse(BedwarsGame.atForge(forge, new Location(null, 13.6, 64.5, 10.5), 2.5), "a block too far");
        assertFalse(BedwarsGame.atForge(forge, new Location(null, 10.5, 67, 10.5), 2.5), "above it, on a bridge");
        assertFalse(BedwarsGame.atForge(forge, new Location(null, 11.5, 64.5, 10.5), 0), "0: nobody");
    }

    /**
     * The split of Hypixel: a teammate waits next to the forge, just out of reach of its items,
     * while another walks onto it. A 1.8 player picks up an item less than 1.425 blocks away on each
     * side (half their width, 0.3, a block more, and half the item's, 0.125): a square. Wherever they
     * wait around it, on a side or at a corner, up to a block out of reach, they get the split.
     */
    @Test
    void aTeammateWaitingNextToTheForgeGetsTheSplit() {
        Location forge = new Location(null, -13.5, 64.5, -78.5);
        double reach = 1.425;
        for (double out = 0.01; out <= 1; out += 0.07) {
            for (int angle = 0; angle < 360; angle += 3) {
                double cos = Math.cos(Math.toRadians(angle));
                double sin = Math.sin(Math.toRadians(angle));
                // on the square the items reach, this much out of it
                double scale = (reach + out) / Math.max(Math.abs(cos), Math.abs(sin));
                Location waiting = new Location(null, forge.getX() + cos * scale, 65, forge.getZ() + sin * scale);
                assertTrue(BedwarsGame.atForge(forge, waiting, 2.5), out + " out of reach at " + angle + "°");
            }
        }
        assertTrue(BedwarsGame.splits(Material.IRON_INGOT));
        assertTrue(BedwarsGame.splits(Material.GOLD_INGOT));
        assertFalse(BedwarsGame.splits(Material.EMERALD), "the Emerald Forge's emeralds: whoever picks them up");
        assertFalse(BedwarsGame.splits(Material.DIAMOND));
    }

    /** The config.yml of the plugin (the tests run in the module's folder). */
    private static YamlConfiguration bundled() throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/resources/config.yml"),
                StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    @Test
    void rushToMidKeepsItsSettingsInBounds() {
        YamlConfiguration config = new YamlConfiguration();
        BedwarsSettings.RushToMidRules rules = BedwarsSettings.rushToMid(config);
        assertEquals(3, rules.pointsToWin, "the defaults without the section");
        assertEquals(5, rules.holdSeconds);
        assertEquals(5, rules.moreSeconds);
        config.set("rush-to-mid.secondes-tenir", 8);
        config.set("rush-to-mid.secondes-en-plus", 0);
        config.set("rush-to-mid.laine-en-plus", 0);
        config.set("rush-to-mid.depart", Arrays.asList(48, 6, 1));
        config.set("rush-to-mid.boutique", Arrays.asList("wool", "fireball"));
        rules = BedwarsSettings.rushToMid(config);
        assertEquals(8, rules.holdSeconds);
        assertEquals(0, rules.moreSeconds, "the same hold at each round");
        assertEquals(0, rules.extraWool, "no wool more: the kit of the bed fight alone");
        assertEquals("[48, 6, 1]", Arrays.toString(rules.start));
        assertEquals(Arrays.asList("wool", "fireball"), rules.shop);
        String[][] wrong = {{"points-victoire", "0"}, {"points-victoire", "16"}, {"secondes-tenir", "0"}, {"secondes-tenir", "31"},
            {"secondes-en-plus", "-1"}, {"secondes-en-plus", "31"}, {"rayon", "1"}, {"rayon", "9"}, {"minutes-max", "4"},
            {"minutes-max", "31"}, {"laine-en-plus", "-1"}, {"laine-en-plus", "193"}, {"secondes-achat", "2"},
            {"secondes-achat", "31"}};
        for (String[] value : wrong) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.set("rush-to-mid." + value[0], Integer.parseInt(value[1]));
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.rushToMid(bad),
                    value[0] + " " + value[1]);
            assertTrue(error.getMessage().startsWith("rush-to-mid." + value[0]), error.getMessage());
        }
        for (Object[] value : new Object[][] {{"depart", Arrays.asList(1, 2)}, {"kill", Arrays.asList(1, -1, 0)},
            {"boutique", Arrays.asList()}}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.set("rush-to-mid." + value[0], value[1]);
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.rushToMid(bad),
                    String.valueOf(value[0]));
            assertTrue(error.getMessage().startsWith("rush-to-mid." + value[0]), error.getMessage());
        }
    }

    @Test
    void scenariosKeepTheirSettingsInBounds() {
        YamlConfiguration config = new YamlConfiguration();
        BedwarsSettings.ScenarioRules rules = BedwarsSettings.scenarios(config);
        assertEquals(60, rules.maxSeconds, "the defaults without the section");
        assertEquals(12, rules.botVoid);
        assertEquals(8, rules.back);
        config.set("rbw-scenarios.secondes-max", 20);
        config.set("rbw-scenarios.vide-blocs", 30);
        config.set("rbw-scenarios.retour-blocs", 3);
        rules = BedwarsSettings.scenarios(config);
        assertEquals(20, rules.maxSeconds);
        assertEquals(30, rules.botVoid);
        assertEquals(3, rules.back);
        String[][] wrong = {{"secondes-max", "19"}, {"secondes-max", "181"}, {"vide-blocs", "2"}, {"vide-blocs", "31"},
            {"retour-blocs", "2"}, {"retour-blocs", "31"}};
        for (String[] value : wrong) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.set("rbw-scenarios." + value[0], Integer.parseInt(value[1]));
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.scenarios(bad),
                    value[0] + " " + value[1]);
            assertTrue(error.getMessage().startsWith("rbw-scenarios." + value[0]), error.getMessage());
        }
    }

    @Test
    void readsTheBundledConfig() throws Exception {
        BedwarsSettings settings = BedwarsSettings.read(bundled());
        assertEquals(Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4", "top-bridge-1v1",
                "top-bridge-2v2", "top-bridge-rotation-2v2", "skyrise-1v1", "skyrise-2v2", "skyrise-resources-1v1", "skyrise-resources-2v2",
                "first-rush", "first-rush-duo", "first-rush-full", "first-rush-full-duo", "top-bridge-ffa", "ffa",
                "ffa-low-mid-artemis", "invis-practice-1v1", "invis-practice-1v2", "invis-practice-1v3", "invis-practice-1v4", "shop-practice",
                "attack-defense-1v1", "attack-defense-2v2", "clutch-scenario-1v1", "clutch-scenario-1v2",
                "clutch-scenario-1v3", "clutch-scenario-1v4", "bed-fight-1v1", "bed-fight-2v2", "bed-fight-1v2",
                "swap-bed-fight-1v3", "handicap-bed-fight-1v1", "handicap-bed-fight-2v2",
                "handicap-draft-bed-fight-1v1", "eco-rounds-1v1", "eco-rounds-2v2", "eco-fixed-budget-1v1",
                "rbw-roles-2v2", "rbw-roles-4v4", "bedwars-challenges-1v1", "bedwars-challenges-2v2", "rush-to-mid-1v1",
                "rush-to-mid-2v2",
                "rising-void-1v1", "rising-void-2v2", "rising-void-1v1v1v1", "tower-fast-1v1", "tower-fast-2v2",
                "fireball-royale-1v1", "fireball-royale-2v2", "fireball-royale-1v1v1v1", "fireball-royale-8",
                "pick-ban-bed-fight-1v1", "pick-ban-bed-fight-2v2", "battle-royale-solo", "battle-royale-duo", "bed-hunt-1v1", "bed-hunt-2v2", "bridge-race", "rail-rush-2v2",
                "rail-rush-4v4", "breach-2v2", "breach-3v3", "breach-4v4", "sky-claim-2v2", "sky-claim-4v4",
                "living-bed-3v3", "living-bed-4v4", "chained-2v2", "chained-3v3", "sky-heist-solo", "sky-heist-duo",
                "bot-lanes-2v2", "bot-lanes-3v3", "protect-our-base-1v1", "protect-our-base-2v2",
                "protect-our-base-3v3", "protect-our-base-4v4",
                "emerald-rush-1v1", "emerald-rush-2v2", "emerald-rush-3v3", "rush-defense-solo", "block-method-1v1",
                "rbw-scenarios", "top-bed-fight-1v1",
                "top-bed-fight-1v2", "chase-1v2", "lobby-fight-1v1", "lobby-fight-ffa", "bed-break-simulator-1v1", "bed-break-simulator-1v2",
                "bed-break-simulator-1v3", "bed-break-simulator-1v4", "red-rover-top-bed-fight", "red-rover-top-bridge", "ctf-bridge-1v1",
                "ctf-bridge-2v2", "ctf-castle-2v2", "ctf-castle-4v4", "bedwars-2012-1v1", "bedwars-2012-2v2", "bedwars-2012", "bedwars-2012-classique",
                "fast-bedwars-1v1", "fast-bedwars-2v2",
                "ranked-bed-fight-1v1", "ranked-top-bridge-1v1", "bedwars-normal-4s", "bedwars-normal-2s",
                "ffa-archway-partie", "cup-bridge-race", "cup-rising-void", "cup-top-bridge-ffa", "cup-fireball-royale",
                "cup-battle-royale", "cup-sky-claim", "cup-top-bed-fight"), settings.modes());
        // Bedwars Normal (the owner's answers of 22/11): a classic game on every map, of 4 teams
        // for the 4s and of 8 for the 2s
        for (String size : Arrays.asList("bedwars-normal-4s", "bedwars-normal-2s")) {
            assertEquals(BedwarsSettings.Kind.CLASSIC, settings.kind(size), size);
            assertEquals(Collections.emptyList(), settings.mapsOf(size), size + ": every map (toutes)");
            assertTrue(settings.exactTeams(size), size + ": only the maps of its number of teams");
            assertTrue(settings.privateRules(size), size + ": the party leader sets its private games");
        }
        assertFalse(settings.exactTeams("first-rush-full"), "First Rush on any map of 4 teams or more");
        assertFalse(settings.privateRules("bedwars-2012"), "only Bedwars Normal has the settings of the leader");
        // the ranked duels (plan 3.7): the game and the maps of their mode of Solo, top bridge included
        assertEquals(BedwarsSettings.Kind.BED_FIGHT, settings.kind("ranked-bed-fight-1v1"));
        assertEquals(settings.mapsOf("bed-fight-1v1"), settings.mapsOf("ranked-bed-fight-1v1"));
        assertEquals(BedwarsSettings.Kind.TOP_BRIDGE, settings.kind("ranked-top-bridge-1v1"));
        assertEquals(settings.mapsOf("top-bridge-1v1"), settings.mapsOf("ranked-top-bridge-1v1"));
        assertTrue(settings.topBridge("ranked-top-bridge-1v1"), "the platform of Top Bridge");
        assertFalse(settings.topBridge("ranked-bed-fight-1v1"));
        for (String size : Arrays.asList("ctf-bridge-1v1", "ctf-bridge-2v2")) {
            assertEquals(BedwarsSettings.Kind.CTF_BRIDGE, settings.kind(size), size);
            assertEquals(Arrays.asList(CtfMaps.BRIDGE, RagoMoonbaseMap.WORLD), settings.mapsOf(size),
                    size + ": the two maps the plugin makes (Rago Moonbase: the redo of 21/12)");
            assertFalse(settings.topBridge(size), size);
        }
        for (String size : Arrays.asList("ctf-castle-2v2", "ctf-castle-4v4")) {
            assertEquals(BedwarsSettings.Kind.CTF_CASTLE, settings.kind(size), size);
            assertEquals(Collections.singletonList(CtfMaps.CASTLE), settings.mapsOf(size), size + ": the map the plugin makes");
            assertFalse(settings.topBridge(size), size);
        }
        assertTrue(settings.playsMap("ctfbridge"), "the map is made: a mode lists it");
        assertTrue(settings.playsMap(CtfMaps.CASTLE));
        assertFalse(settings.playsMap("Nowhere"));
        BedwarsSettings.Ctf ctf = settings.ctf();
        assertEquals(3, ctf.captures, "first to 3 captures, to start");
        assertEquals(15, ctf.bridgeMinutes, "15 minutes, as a game of The Bridge 1v1 or 2v2 on Hypixel");
        assertEquals(20, ctf.castleMinutes, "20 minutes in the castles, a bigger map");
        assertEquals(30, ctf.returnSeconds);
        assertEquals(BedwarsSettings.Kind.RED_ROVER_TOP_BRIDGE, settings.kind("red-rover-top-bridge"));
        assertEquals(settings.mapsOf("top-bridge-1v1"), settings.mapsOf("red-rover-top-bridge"),
                "Red Rover Top Bridge on the maps of Top Bridge");
        for (int defenders = 1; defenders <= 4; defenders++) {
            String size = "bed-break-simulator-1v" + defenders;
            assertEquals(BedwarsSettings.Kind.BED_BREAK, settings.kind(size), size);
            assertEquals(Arrays.asList("Archway", "Invasion"), settings.mapsOf(size), size);
            assertFalse(settings.topBridge(size), "its top bridge is its own, not the Top Bridge modes'");
            assertEquals(BedwarsSettings.Kind.INVIS, settings.kind("invis-practice-1v" + defenders));
            assertEquals(settings.mapsOf("ranked-1v1"), settings.mapsOf("invis-practice-1v" + defenders),
                    "the invis practice on the 20 maps");
        }
        assertEquals(Arrays.asList("Classic", "Fireball", "Fighter"), kitNames(settings.bedBreakKits()), "the config's kits");
        for (int i = 0; i < RoundKit.BED_BREAK.size(); i++) {
            assertEquals(RoundKit.BED_BREAK.get(i).items, settings.bedBreakKits().get(i).items, "the config gives the defaults");
        }
        assertEquals(2, settings.bedBreakProtection(), "Protection II on everyone's armour");
        assertEquals(BedwarsSettings.Kind.LOBBY_FIGHT, settings.kind("lobby-fight-1v1"));
        assertEquals(BedwarsSettings.Kind.LOBBY_FIGHT_FFA, settings.kind("lobby-fight-ffa"));
        assertTrue(settings.kind("lobby-fight-1v1").inWaitingLobby() && settings.kind("lobby-fight-ffa").inWaitingLobby());
        assertFalse(settings.kind("ffa").inWaitingLobby() || settings.kind("top-bridge-1v1").inWaitingLobby());
        assertEquals(Collections.singletonList("ArchwayFFA"), settings.mapsOf("lobby-fight-1v1"),
                "the waiting lobby of Archway FFA");
        assertEquals(settings.mapsOf("lobby-fight-1v1"), settings.mapsOf("lobby-fight-ffa"));
        assertFalse(settings.topBridge("lobby-fight-1v1"), "no platform: the map has its lobby");
        assertEquals(BedwarsSettings.Kind.CLASSIC, settings.kind("ranked-1v1"));
        assertEquals(BedwarsSettings.Kind.TOP_BED_FIGHT, settings.kind("top-bed-fight-1v1"));
        assertFalse(settings.topBridge("top-bed-fight-1v1"), "no platform: the map has its bridge");
        assertEquals(BedwarsSettings.Kind.TOP_BED_FIGHT_1V2, settings.kind("top-bed-fight-1v2"));
        assertEquals(BedwarsSettings.Kind.RED_ROVER_TOP_BED_FIGHT, settings.kind("red-rover-top-bed-fight"));
        assertEquals(settings.mapsOf("top-bed-fight-1v1"), settings.mapsOf("top-bed-fight-1v2"), "the bridge of Top BedFight");
        assertEquals(settings.mapsOf("top-bed-fight-1v1"), settings.mapsOf("red-rover-top-bed-fight"));
        BedwarsSettings.Rotation rotation = settings.rotation();
        assertEquals(3, rotation.bedFightRounds, "Bed Fight 1v2 in turn: each one alone once (starting value)");
        assertEquals(6, rotation.topBedFightRounds, "Top BedFight 1v2: each one alone twice (starting value)");
        assertEquals(2, rotation.pointsAlone);
        assertEquals(1, rotation.pointsDuo);
        assertEquals(BedwarsSettings.Kind.TOP_BRIDGE_ROTATION, settings.kind("top-bridge-rotation-2v2"));
        assertEquals(settings.mapsOf("top-bridge-2v2"), settings.mapsOf("top-bridge-rotation-2v2"), "the maps of Top Bridge");
        assertTrue(settings.topBridge("top-bridge-rotation-2v2"), "on the top bridge of Top Bridge");
        assertEquals(6, settings.topBridgePairRounds(), "Top Bridge Rotation 2v2: each pairing twice (starting value)");
        assertEquals(BedwarsSettings.Kind.CHASE, settings.kind("chase-1v2"));
        assertEquals(settings.mapsOf("first-rush"), settings.mapsOf("chase-1v2"), "the Bed Wars maps of eight teams");
        assertFalse(settings.topBridge("chase-1v2"));
        BedwarsSettings.Chase chase = settings.chase();
        assertEquals(3, chase.rounds.rounds, "Chase: each one alone once (starting value)");
        assertEquals(180, chase.seconds, "Abel: 3 minutes, then the one alone wins");
        assertEquals(5, chase.lead, "Abel: the one alone 5 blocks ahead");
        assertEquals(1, chase.lockSeconds, "Abel: no item in the first second");
        assertEquals(3, chase.armourAlone, "Abel: diamond armour alone");
        assertEquals(2, chase.armourDuo, "iron for the two");
        assertEquals(4, chase.protection, "Abel: P4");
        assertEquals(1, chase.sharpness, "Abel: sharp 1");
        assertEquals(BedwarsSettings.Chase.DEFAULT_ITEMS, chase.items, "the config gives the defaults");
        assertEquals(BedwarsSettings.Kind.FFA, settings.kind("ffa"));
        assertEquals(BedwarsSettings.Kind.ARENA, BedwarsSettings.Kind.of(" Arene "), "the kind stays for a mode that wants it");
        assertFalse(settings.modes().contains("free-ffa"), "Arena Free is on the owner's Arena, in the practice plugin");
        assertEquals(BedwarsSettings.Kind.CLASSIC, settings.kind("invis-practice"),
                "not a mode of its own any more: its sizes are (it holds their kit in the lobby)");
        assertEquals(BedwarsSettings.Kind.FAST_SHOP, settings.kind("shop-practice"));
        assertEquals(Arrays.asList("ArchwayFFA"), settings.mapsOf("ffa"), "the owner's Archway FFA only: no map to choose");
        // Low Mid FFA Artemis (the owner's ask of 29/11): the same FFA on the owner's Artemis for it
        assertEquals(BedwarsSettings.Kind.FFA, settings.kind("ffa-low-mid-artemis"));
        assertEquals(Arrays.asList("LowMidArtemisFFA"), settings.mapsOf("ffa-low-mid-artemis"), "its map only");
        assertFalse(settings.topBridge("ffa-low-mid-artemis"), "no top bridge");
        // FFA Archway (the owner's choice of 23/11): the FFA of a party alone, on the FFA's map, 30 minutes
        assertEquals(BedwarsSettings.Kind.FFA, settings.kind("ffa-archway-partie"));
        assertEquals(settings.mapsOf("ffa"), settings.mapsOf("ffa-archway-partie"), "the map of the FFA");
        assertFalse(settings.privateRules("ffa-archway-partie"), "no settings of the leader: the FFA's rules");
        assertEquals(30, settings.privateFfaMinutes(), "30 minutes, then the kills leaderboard");
        assertEquals(180_000L, settings.returnMillis(), "3 minutes to come back into a game of Bed Wars");
        assertEquals(BedwarsSettings.Kind.FFA, settings.kind("top-bridge-ffa"), "a free for all...");
        assertTrue(settings.topBridge("top-bridge-ffa"), "...with the top bridge");
        assertEquals(java.util.Collections.singletonList("Invasion"), settings.mapsOf("top-bridge-ffa"),
                "the free for all on the top bridge of Invasion only");
        assertEquals(settings.mapsOf("ranked-1v1"), settings.mapsOf("top-bridge-1v1"), "the top bridge on the 20 maps");
        assertEquals(settings.mapsOf("ranked-1v1"), settings.mapsOf("invis-practice-1v4"), "the invis practice too");
        assertEquals(BedwarsSettings.Kind.TOP_BRIDGE, settings.kind("top-bridge-1v1"));
        assertEquals(BedwarsSettings.Kind.TOP_BRIDGE, settings.kind("top-bridge-2v2"));
        assertTrue(settings.mapsOf("top-fight-1v1").isEmpty(), "no top fight: there are bridge fight and top bridge");
        assertEquals(BedwarsSettings.Kind.ATTACK_DEFENSE, settings.kind("attack-defense-1v1"));
        assertEquals(BedwarsSettings.Kind.ATTACK_DEFENSE, settings.kind("attack-defense-2v2"));
        assertEquals(Collections.singletonList("BioHazard"), settings.mapsOf("attack-defense-2v2"), "the owner's Bio Hazard");
        assertEquals(BedwarsSettings.Kind.CLUTCH_SCENARIO, settings.kind("clutch-scenario-1v3"));
        assertEquals(Arrays.asList("Rusher", "Breaker", "Ninja"), kitNames(settings.roundKits(true)), "the config's kits");
        assertEquals(Arrays.asList("Guardian", "Archer", "Builder"), kitNames(settings.roundKits(false)));
        assertEquals(RoundKit.ATTACK.get(1).items, settings.roundKits(true).get(1).items, "the config gives the defaults");
        assertEquals(RoundKit.DEFENSE.get(2).items, settings.roundKits(false).get(2).items);
        assertEquals(2, settings.attackDefenseProtection(), "Protection II on both sides' armour");
        assertEquals(BedwarsSettings.Kind.BED_FIGHT, settings.kind("bed-fight-1v1"));
        assertEquals(BedwarsSettings.Kind.BED_FIGHT, settings.kind("bed-fight-2v2"));
        assertEquals(BED_FIGHT_MAPS, settings.mapsOf("bed-fight-2v2"), "the owner's Bed Fight map and the five of the redo");
        assertEquals(BedwarsSettings.Kind.BED_FIGHT, settings.kind("bed-fight-1v2"));
        assertEquals(BED_FIGHT_MAPS, settings.mapsOf("bed-fight-1v2"), "the 1v2 on the same maps");
        assertEquals(BedwarsSettings.Kind.SWAP_BED_FIGHT, settings.kind("swap-bed-fight-1v3"));
        assertEquals(BED_FIGHT_MAPS, settings.mapsOf("swap-bed-fight-1v3"), "the maps of the bed fight");
        for (String gone : Arrays.asList("swap-bed-fight-2v2", "swap-bed-fight-3v3")) {
            assertTrue(settings.mapsOf(gone).isEmpty(), gone + ": Swap Bed Fight in 1v3 only (Abel, 2/12)");
        }
        assertEquals(20, settings.swapSeconds(), "Swap Bed Fight: a swap every 20 seconds (Abel, 2/12)");
        for (String roles : Arrays.asList("rbw-roles-2v2", "rbw-roles-4v4")) {
            assertEquals(BedwarsSettings.Kind.RBW_ROLES, settings.kind(roles), roles);
            assertEquals(BED_FIGHT_MAPS, settings.mapsOf(roles), roles + ": the maps of the bed fight");
        }
        assertEquals(15, settings.rolesChoiceSeconds(), "RBW Roles: 15 seconds to choose the roles");
        // Bed Wars Challenges (the analysis of 5/12): a game of Ranked Bedwars without ELO, each with a challenge
        for (String size : Arrays.asList("1v1", "2v2")) {
            String challenges = "bedwars-challenges-" + size;
            assertEquals(BedwarsSettings.Kind.CHALLENGES, settings.kind(challenges), challenges);
            assertEquals(settings.mapsOf("ranked-" + size), settings.mapsOf(challenges), challenges + ": the maps of the RBW queue");
            assertEquals(20, settings.mapsOf(challenges).size(), challenges);
            assertTrue(settings.allForges(challenges) && settings.allShops(challenges),
                    challenges + ": every forge and every shop of the map, as Ranked Bedwars");
        }
        assertEquals(15, settings.challengesChoiceSeconds(), "Bed Wars Challenges: 15 seconds to choose the challenges");
        // Rush to Mid (Abel, 13/12: « 1 seule map : Aquarium »): no forge nor shopkeeper, its shop before each round
        for (String size : Arrays.asList("1v1", "2v2")) {
            String rush = "rush-to-mid-" + size;
            assertEquals(BedwarsSettings.Kind.RUSH_TO_MID, settings.kind(rush), rush);
            assertEquals(Collections.singletonList("Aquarium"), settings.mapsOf(rush), rush + ": Aquarium only");
            assertFalse(settings.allForges(rush) || settings.allShops(rush), rush + ": no forge, no shopkeeper");
        }
        BedwarsSettings.RushToMidRules toMid = settings.rushToMid();
        assertEquals(3, toMid.pointsToWin, "Rush to Mid: first to 3 rounds, a best of 5");
        assertEquals(5, toMid.holdSeconds, "the mid held 5 seconds in the first round (Abel, 13/12)...");
        assertEquals(5, toMid.moreSeconds, "...and 5 more at each round: 10, 15...");
        assertEquals(5, toMid.radius, "the hole of Aquarium and its edges");
        assertEquals(15, toMid.maxMinutes);
        assertEquals(64, toMid.extraWool, "a stack of wool more than the bed fight");
        assertEquals(8, toMid.buySeconds, "8 seconds of shop before each round");
        assertEquals(BedwarsSettings.RushToMidRules.DEFAULT_SHOP, toMid.shop);
        for (String handicap : Arrays.asList("handicap-bed-fight-1v1", "handicap-bed-fight-2v2")) {
            assertEquals(BedwarsSettings.Kind.HANDICAP_BED_FIGHT, settings.kind(handicap), handicap);
            assertEquals(BED_FIGHT_MAPS, settings.mapsOf(handicap), handicap + ": the maps of the bed fight");
        }
        assertEquals(BedwarsSettings.Kind.HANDICAP_DRAFT, settings.kind("handicap-draft-bed-fight-1v1"));
        assertEquals(BED_FIGHT_MAPS, settings.mapsOf("handicap-draft-bed-fight-1v1"));
        BedwarsSettings.HandicapRules handicap = settings.handicap();
        assertEquals(180, handicap.rounds.bedsGone, "Bed Fight Handicap: sudden death at 3:00 in a round");
        assertEquals(300, handicap.rounds.end);
        assertEquals(12, handicap.rounds.max);
        assertEquals(3, handicap.toWin, "a round won with 3 handicaps wins the game");
        assertEquals(10, handicap.choiceSeconds);
        for (String eco : Arrays.asList("eco-rounds-1v1", "eco-rounds-2v2")) {
            assertEquals(BedwarsSettings.Kind.ECO_ROUNDS, settings.kind(eco), eco);
            assertEquals(BED_FIGHT_MAPS, settings.mapsOf(eco), eco + ": the maps of the bed fight");
        }
        assertEquals(BedwarsSettings.Kind.ECO_FIXED, settings.kind("eco-fixed-budget-1v1"));
        assertEquals(BED_FIGHT_MAPS, settings.mapsOf("eco-fixed-budget-1v1"));
        BedwarsSettings.EcoRules eco = settings.eco();
        assertEquals(90, eco.rounds.bedsGone, "Eco Rounds: sudden death at 1:30 in a round (the vault, 2/12)");
        assertEquals(4, eco.toWin, "first to 4 rounds");
        assertEquals(10, eco.buySeconds, "10 seconds in the shop");
        assertEquals(Arrays.asList(32, 4, 0), Arrays.asList(eco.start[0], eco.start[1], eco.start[2]));
        assertEquals(BedwarsSettings.EcoRules.DEFAULT_SHOP, eco.shop);
        for (String rising : Arrays.asList("rising-void-1v1", "rising-void-2v2", "rising-void-1v1v1v1")) {
            assertEquals(BedwarsSettings.Kind.RISING_VOID, settings.kind(rising), rising);
            assertEquals(Arrays.asList(RisingVoidMap.WORLD, RagoGroveMap.WORLD), settings.mapsOf(rising),
                    rising + ": its own island, and Rago Grove (the redo of 21/12)");
        }
        // Tower Fast (Abel, 12/12): its own map, made by the plugin
        for (String tower : Arrays.asList("tower-fast-1v1", "tower-fast-2v2")) {
            assertEquals(BedwarsSettings.Kind.TOWER_FAST, settings.kind(tower), tower);
            assertEquals(Arrays.asList(TowerFastMap.WORLD, RagoAtlantisMap.WORLD), settings.mapsOf(tower),
                    tower + ": its own map, and Rago Atlantis (the redo of 21/12)");
            assertFalse(settings.allForges(tower) || settings.allShops(tower), tower + ": no economy");
        }
        assertTrue(settings.playsMap(TowerFastMap.WORLD), "the map is made the first time it is played");
        BedwarsSettings.TowerFastRules tower = settings.towerFast();
        assertEquals(5, tower.pointsToWin(1), "Tower Fast 1v1: first to 5");
        assertEquals(7, tower.pointsToWin(2), "Tower Fast 2v2: first to 7");
        assertEquals(10, tower.maxMinutes);
        assertEquals(16, tower.bricksPerKill, "16 bricks a kill, as the TowerFast of Seaven");
        assertEquals(30, tower.midAppleSeconds);
        // Fireball Royale (Abel, 12/12; 14/12: its own map): Rago Blaze, made by the plugin, for the four modes
        for (String royale : Arrays.asList("fireball-royale-1v1", "fireball-royale-2v2", "fireball-royale-1v1v1v1",
                "fireball-royale-8")) {
            assertEquals(BedwarsSettings.Kind.FIREBALL_ROYALE, settings.kind(royale), royale);
            assertEquals(Arrays.asList(RagoBlazeMap.WORLD, RagoOlympusMap.WORLD), settings.mapsOf(royale),
                    royale + ": Rago Blaze, and Rago Olympus (the redo of 21/12)");
            assertFalse(settings.allForges(royale) || settings.allShops(royale), royale + ": no economy");
            assertFalse(settings.neighbours(royale), royale + ": the islands across from each other");
        }
        assertTrue(settings.playsMap(RagoBlazeMap.WORLD), "the map is made the first time it is played");
        BedwarsSettings.FireballRoyaleRules royale = settings.fireballRoyale();
        assertEquals(3, royale.fireballsStart, "3 fireballs a life (a choice of Claude)");
        assertEquals(0, royale.woolStart, "the 64 wool of the kit of Bed Fight, nothing more");
        assertEquals(120, royale.middleChests, "the middle chests at 2:00");
        assertEquals(300, royale.suddenDeath, "the sudden death at 5:00");
        assertEquals(600, royale.duration);
        // Battle Royale (Abel, 12/12): its own map made by the plugin, one game kind for the solo and the duo
        BedwarsSettings.BattleRoyaleRules battle = settings.battleRoyale();
        for (String royal : Arrays.asList("battle-royale-solo", "battle-royale-duo")) {
            assertEquals(BedwarsSettings.Kind.BATTLE_ROYALE, settings.kind(royal), royal);
            assertEquals(Arrays.asList(BattleRoyaleMap.WORLD), settings.mapsOf(royal), royal + ": the Rago Atlas");
            assertFalse(settings.allForges(royal) || settings.allShops(royal), royal + ": no economy");
        }
        assertEquals(4, battle.minPlayers, "Abel, 12/12: « De 4 a 16 joueurs »");
        assertEquals(16, battle.maxPlayers);
        assertEquals(30, battle.waitSeconds, "a choice of Claude, to set with Abel");
        assertEquals(25, battle.glideSeconds);
        assertEquals(32, battle.wool);
        assertEquals(1, battle.pearls, "Abel, 13/12: pearls and Wind Boosts, the main items");
        assertEquals(2, battle.windBoosts);
        assertArrayEquals(new int[] {150, 300, 420, 540}, battle.zoneSteps);
        assertArrayEquals(new int[] {260, 150, 70, 24}, battle.zoneSizes);
        assertArrayEquals(new int[] {120, 270, 390, 510}, battle.supplyDrops);
        assertEquals(720, battle.duration);
        // Bed Hunt (Abel, 12/12): its own map made by the plugin, one game kind for the 1v1 and the 2v2
        for (String hunt : Arrays.asList("bed-hunt-1v1", "bed-hunt-2v2")) {
            assertEquals(BedwarsSettings.Kind.BED_HUNT, settings.kind(hunt), hunt);
            assertEquals(Arrays.asList(BedHuntMap.WORLD), settings.mapsOf(hunt), hunt + ": the Rago Wilds");
            assertFalse(settings.allForges(hunt) || settings.allShops(hunt), hunt + ": no economy");
        }
        BedwarsSettings.BedHuntRules hunting = settings.bedHunt();
        assertEquals(60, hunting.hideSeconds, "a minute to hide the beds (a choice of Claude, to set with Abel)");
        assertEquals(20, hunting.heartbeatSeconds);
        assertEquals(15, hunting.killRevealSeconds);
        assertEquals(360, hunting.revealSeconds, "every bed shown at 6:00");
        assertEquals(540, hunting.suddenDeath, "the beds go at 9:00");
        assertEquals(720, hunting.duration, "the end at 12:00");
        // Bridge Race (Abel, 12/12: « Bridge Race pas mal avec vie limité »): its own map made by the plugin
        assertEquals(BedwarsSettings.Kind.BRIDGE_RACE, settings.kind("bridge-race"));
        assertEquals(Arrays.asList(BridgeRaceMap.WORLD), settings.mapsOf("bridge-race"), "the Rago Skyway");
        assertFalse(settings.allForges("bridge-race") || settings.allShops("bridge-race"), "no economy");
        BedwarsSettings.BridgeRaceRules race = settings.bridgeRace();
        assertEquals(2, race.minPlayers, "two players, to race (a choice of Claude, to set with Abel)");
        assertEquals(8, race.maxPlayers, "eight: the vault's Bridge Race Royale");
        assertEquals(30, race.waitSeconds);
        assertEquals(10, race.fullWaitSeconds);
        assertEquals(3, race.lives, "Abel, 12/12: limited lives; three, a choice of Claude");
        assertEquals(64, race.wool);
        assertEquals(3, race.respawnSeconds);
        assertEquals(480, race.duration, "the end at 8:00");
        assertEquals(60, race.stormStart, "Abel, 13/12: a zone from behind; the Storm rises at 1:00");
        assertEquals(30, race.stormSpeed, "half a block a second: behind the last checkpoint at 5:24");
        assertEquals(5, race.stormSeconds);
        assertTrue(race.items, "Abel, 13/12: « pourquoi pas rajouter des items »");
        // Rail Rush (Abel, 12/12: « Rail Rush pas mal : a condition de créé une map unique »): its own map made by the plugin
        for (String rush : Arrays.asList("rail-rush-2v2", "rail-rush-4v4")) {
            assertEquals(BedwarsSettings.Kind.RAIL_RUSH, settings.kind(rush), rush);
            assertEquals(Arrays.asList(RailRushMap.WORLD, RagoFrontierMap.WORLD), settings.mapsOf(rush),
                    "the Rago Railway, then the Rago Frontier");
            assertFalse(settings.allForges(rush) || settings.allShops(rush), "no economy");
        }
        BedwarsSettings.RailRushRules rails = settings.railRush();
        assertEquals(32, rails.railsMax, "a choice of Claude, to set with Abel");
        assertEquals(64, rails.woolMax);
        assertEquals(10, rails.rechargeSeconds);
        assertEquals(8, rails.railsRecharge);
        assertEquals(16, rails.woolRecharge);
        assertEquals(20, rails.ticksPerBlock, "a block a second");
        assertEquals(600, rails.duration, "the end at 10:00");
        // Breach (Abel, 16/12: « créé de nouvelle map optimizé puor le game sens »): its own map made by the plugin
        for (String breach : Arrays.asList("breach-2v2", "breach-3v3", "breach-4v4")) {
            assertEquals(BedwarsSettings.Kind.BREACH, settings.kind(breach), breach);
            assertEquals(Arrays.asList(BreachMap.WORLD), settings.mapsOf(breach), "the Rago Kasbah");
            assertFalse(settings.allForges(breach) || settings.allShops(breach), "no forge: a bank, the shop between rounds");
        }
        BedwarsSettings.BreachRules breach = settings.breach();
        BedwarsSettings.BreachRules defaults = BedwarsSettings.BreachRules.DEFAULT;
        assertEquals(5, breach.roundsToWin, "first to 5: a half of 4 rounds");
        assertEquals(defaults.overtimeMax, breach.overtimeMax, "the bundled config says the defaults");
        assertEquals(defaults.buySeconds, breach.buySeconds);
        assertEquals(defaults.roundSeconds, breach.roundSeconds);
        assertEquals(defaults.plantSeconds, breach.plantSeconds);
        assertEquals(defaults.fuseSeconds, breach.fuseSeconds);
        assertEquals(defaults.defuseSeconds, breach.defuseSeconds);
        assertEquals(defaults.lossStreakMax, breach.lossStreakMax);
        for (int[][] pair : new int[][][] {{defaults.start, breach.start}, {defaults.win, breach.win},
                {defaults.loss, breach.loss}, {defaults.lossBonus, breach.lossBonus}, {defaults.kill, breach.kill},
                {defaults.plant, breach.plant}, {defaults.defuse, breach.defuse}, {defaults.cap, breach.cap},
                {defaults.overtimeBank, breach.overtimeBank}}) {
            assertEquals(Arrays.toString(pair[0]), Arrays.toString(pair[1]), "the bundled coins are the defaults");
        }
        assertEquals(defaults.shop, breach.shop);
        assertFalse(breach.shop.contains("ender_pearl"), "no pearl to skip the ways of the map");
        for (String id : breach.shop) {
            assertTrue(ShopCatalog.standard().byId(id) != null, id + ": an id of the shop");
        }
        // Sky Claim (Abel's list of new modes, item 2): its own map made by the plugin
        for (String sky : Arrays.asList("sky-claim-2v2", "sky-claim-4v4")) {
            assertEquals(BedwarsSettings.Kind.SKY_CLAIM, settings.kind(sky), sky);
            assertEquals(Arrays.asList(SkyClaimMap.WORLD), settings.mapsOf(sky), "RagoClaim");
            assertFalse(settings.allForges(sky) || settings.allShops(sky), "no economy");
        }
        BedwarsSettings.SkyClaimRules claim = settings.skyClaim();
        assertEquals(240, claim.duration, "about 4 minutes (the vault's list, item 2)");
        assertEquals(5, claim.pulseSeconds, "a choice of Claude, to set with Abel");
        assertEquals(60, claim.finalSeconds, "points doubled in the last minute (the vault's list, item 2)");
        assertEquals(2, claim.finalMultiplier);
        assertEquals(3, claim.crownWeight);
        assertEquals(2, claim.sideWeight);
        assertEquals(600, claim.mercyPerPlayer);
        assertEquals(64, claim.woolMax);
        assertEquals(10, claim.woolSeconds);
        assertEquals(16, claim.woolRefill);
        assertEquals(3, claim.fireballsMax);
        assertEquals(20, claim.fireballSeconds);
        assertEquals(1, claim.tntMax);
        assertEquals(45, claim.tntSeconds);
        assertEquals(16, claim.woolPerKill);
        assertEquals(1, claim.fireballsPerKill);
        assertEquals(15, claim.underdogPercent);
        for (java.lang.reflect.Field field : BedwarsSettings.SkyClaimRules.class.getDeclaredFields()) {
            if (field.getType() == int.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                assertEquals(field.get(BedwarsSettings.SkyClaimRules.DEFAULT), field.get(claim),
                        "sky-claim: of the config.yml is the default: " + field.getName());
            }
        }
        // Living Bed (the third of Abel's list of new modes): a game of Bed Wars with no bed on its own map
        for (String living : Arrays.asList("living-bed-3v3", "living-bed-4v4")) {
            assertEquals(BedwarsSettings.Kind.LIVING_BED, settings.kind(living), living);
            assertEquals(Arrays.asList(LivingBedMap.WORLD, RagoFoundryMap.WORLD), settings.mapsOf(living),
                    "the Rago Haven, and Rago Foundry (the redo of 21/12)");
        }
        BedwarsSettings.LivingBedRules living = settings.livingBed();
        assertEquals(15, living.voteSeconds, "the countdown is the vote");
        assertEquals(3, living.combatSeconds, "the first design: no respawn at a Captain hit in the last 3 s");
        assertEquals(4, living.maxWaitSeconds);
        assertEquals(4, living.maxDistance);
        assertArrayEquals(new int[] {300, 600, 900, 1200, 1500, 2100}, living.events(), "every Captain falls at 25:00");
        // Chained (Abel's list of modes, 10): Bed Fight tied in a chain, on its own map made by the plugin
        for (String chained : Arrays.asList("chained-2v2", "chained-3v3")) {
            assertEquals(BedwarsSettings.Kind.CHAINED, settings.kind(chained), chained);
            assertEquals(Arrays.asList(ChainedMap.WORLD), settings.mapsOf(chained), "Rago Moorings");
            assertFalse(settings.allForges(chained) || settings.allShops(chained), "no economy: Bed Fight");
        }
        BedwarsSettings.ChainedRules chain = settings.chained();
        assertEquals(6, chain.rope, "Abel: at most 6 blocks between two tied players");
        assertEquals(3, chain.gripSeconds, "a choice of Claude, to set with Abel");
        assertEquals(10, chain.refillSeconds);
        assertEquals(2, chain.slipSeconds);
        assertEquals(Tether.LEASH_PULL, chain.pull, 0, "the pull of the vanilla leash, no value of our own");
        // Sky Heist (Abel's list of modes, 4): an extraction raid of 8 to 16 players, solo or duo, on its own map
        for (String heist : Arrays.asList("sky-heist-solo", "sky-heist-duo")) {
            assertEquals(BedwarsSettings.Kind.SKY_HEIST, settings.kind(heist), heist);
            assertEquals(Arrays.asList(SkyHeistMap.WORLD), settings.mapsOf(heist), "Rago Bullion");
            assertFalse(settings.allForges(heist) || settings.allShops(heist), "no economy: the loot is in the chests");
        }
        BedwarsSettings.SkyHeistRules heist = settings.skyHeist();
        assertEquals(8, heist.minPlayers, "Abel: 8 to 16 players");
        assertEquals(16, heist.maxPlayers);
        assertArrayEquals(new int[] {120, 210, 300}, heist.beacons, "Abel: 3 beacons drawn at random");
        assertEquals(10, heist.extractSeconds, "Abel: 10 s in a beacon");
        assertEquals(240, heist.vaultSeconds);
        assertEquals(480, heist.finalCall);
        assertEquals(600, heist.duration);
        assertEquals(0, heist.pearls, "the pearls are found in the chests");
        assertEquals(Arrays.asList(GameItem.GRAPPLE_ROD, GameItem.DECOY, GameItem.RECALL, GameItem.SMOKE_BOMB,
                GameItem.SONAR), settings.specialItems().offered(BedwarsSettings.Kind.SKY_HEIST), "found in its chests");
        // Bot Lanes (Abel's advanced list of new modes, 8): Bed Wars with RagoBots on three lanes, on its own map
        for (String lanes : Arrays.asList("bot-lanes-2v2", "bot-lanes-3v3")) {
            assertEquals(BedwarsSettings.Kind.BOT_LANES, settings.kind(lanes), lanes);
            assertEquals(Arrays.asList(BotLanesMap.WORLD), settings.mapsOf(lanes), "Rago Lanes");
        }
        BedwarsSettings.BotLanesRules lanes = settings.botLanes();
        assertEquals(30, lanes.waveSeconds, "Abel: a wave every 30 s");
        for (java.lang.reflect.Field field : BedwarsSettings.BotLanesRules.class.getDeclaredFields()) {
            if (field.getType() == int.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                assertEquals(field.get(BedwarsSettings.BotLanesRules.DEFAULT), field.get(lanes),
                        "bot-lanes: of the config.yml is the default: " + field.getName());
            }
        }
        assertArrayEquals(BedwarsSettings.BotLanesRules.DEFAULT.events(), lanes.events());
        assertEquals(6, lanes.botsPerTeam(), "two on each of the three lanes");
        // Protect Our Base (Abel, 21/12): Bed Wars with a Core instead of a bed, 1v1 to 4v4, on its own map
        for (String base : Arrays.asList("protect-our-base-1v1", "protect-our-base-2v2", "protect-our-base-3v3",
                "protect-our-base-4v4")) {
            assertEquals(BedwarsSettings.Kind.PROTECT_OUR_BASE, settings.kind(base), base);
            assertEquals(Arrays.asList(BastionMap.WORLD), settings.mapsOf(base), "the Rago Bastion");
            assertTrue(BedwarsHost.FORCIBLE.contains(settings.kind(base)), base + ": /forcestart takes it");
        }
        ProtectOurBaseRules pob = settings.protectOurBase();
        for (java.lang.reflect.Field field : ProtectOurBaseRules.class.getDeclaredFields()) {
            if (field.getType() == int.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                assertEquals(field.get(ProtectOurBaseRules.DEFAULT), field.get(pob),
                        "protect-our-base: of the config.yml is the default: " + field.getName());
            }
        }
        assertArrayEquals(ProtectOurBaseRules.DEFAULT.events(), pob.events());
        assertTrue(settings.specialItems().offered(BedwarsSettings.Kind.PROTECT_OUR_BASE).isEmpty(),
                "no special item: the Architect sells the tools of the mode");
        BedwarsSettings.RisingVoidRules rising = settings.risingVoid();
        assertEquals(30, rising.calm, "Rising Void: 30 seconds of calm (the vault, 2/12)");
        assertEquals(8, rising.rise, "then a layer every 8 seconds");
        assertEquals(64, rising.wool, "64 wool, never running out (Abel, 13/12)");
        assertEquals(12, rising.height, "built at most 12 blocks above the void");
        for (String rush : Arrays.asList("emerald-rush-1v1", "emerald-rush-2v2", "emerald-rush-3v3")) {
            assertEquals(BedwarsSettings.Kind.EMERALD_RUSH, settings.kind(rush), rush);
            // its own map made by the plugin (Abel, 13/12: « Integre la nouvelle map Emerald Rush aussi »)
            assertEquals(Arrays.asList(EmeraldRushMap.WORLD, RagoSkyportMap.WORLD), settings.mapsOf(rush),
                    rush + ": the Rago Quarry, and Rago Skyport (the redo of 21/12)");
        }
        BedwarsSettings.EmeraldRushRules rush = settings.emeraldRush();
        assertEquals(5, rush.startLives, "Emerald Rush+: 5 lives a team to start (to set with Abel)");
        assertEquals(BedwarsSettings.EmeraldRushRules.DEFAULT_SHOP, rush.shop);
        assertEquals(600, rush.overtime, "overtime at 10 minutes (the vault, 2/12)");
        assertEquals(64, rush.startWool, "64 wool in the kit of each life (Abel, 13/12)");
        assertEquals(BedwarsSettings.Kind.RUSH_DEFENSE, settings.kind("rush-defense-solo"));
        assertEquals(settings.mapsOf("ranked-2v2"), settings.mapsOf("rush-defense-solo"), "Rush Defense: the islands of Ranked Bed Wars");
        BedwarsSettings.RushDefenseRules defense = settings.rushDefense();
        assertEquals(30, defense.build, "Rush Defense: 30 seconds to defend the bed (the vault, 2/12)");
        assertEquals(BedwarsSettings.RushDefenseRules.DEFAULT_BLOCKS, defense.blocks);
        assertEquals(BedwarsSettings.Kind.RBW_SCENARIOS, settings.kind("rbw-scenarios"));
        assertEquals(settings.mapsOf("ranked-2v2"), settings.mapsOf("rbw-scenarios"), "RBW Scenarios: the islands of Ranked Bed Wars");
        BedwarsSettings.ScenarioRules scenarios = settings.scenarios();
        assertEquals(60, scenarios.maxSeconds, "RBW Scenarios: a try of 60 seconds at most (to set with Abel)");
        assertEquals(12, scenarios.botVoid);
        assertEquals(8, scenarios.back);
        assertEquals(BedwarsSettings.Kind.BLOCK_METHOD, settings.kind("block-method-1v1"));
        assertEquals(Arrays.asList("GodMethod1", "GodMethod2", "MapV2", "MinemenBedFight"), settings.mapsOf("block-method-1v1"),
                "the four maps of the owner (28/11), the player chooses among them");
        BedwarsSettings.Stuff stuff = settings.strongStuff();
        assertEquals(2, stuff.armour, "the player alone of the 1v2: iron leggings and boots to start");
        assertEquals(org.bukkit.Material.STONE_SWORD, stuff.sword);
        assertEquals(0, stuff.protection);
        for (String size : Arrays.asList("1v1", "1v2", "1v3", "1v4")) {
            assertEquals(Arrays.asList("SkyRise", "Archway"), settings.mapsOf("clutch-scenario-" + size),
                    "the owner's two maps for it");
        }
        assertEquals(Arrays.asList("Antenna", "Aquarium", "Archway", "Artemis", "Boletum", "Carapace", "Catalyst",
                "Chained", "Eastwood", "Extinction", "Invasion", "Katsu", "Lectus", "Obelisk", "Paladin", "Planet98", "Rise",
                "Stonekeep", "Swashbuckle", "Treenan"), settings.mapsOf("ranked-2v2"), "the maps of the RBW queue");
        assertEquals(settings.mapsOf("ranked-2v2"), settings.mapsOf("ranked-4v4"));
        assertEquals(Collections.singletonList("SkyRise"), settings.mapsOf("skyrise-1v1"));
        assertEquals(10, settings.mapsOf("first-rush").size());
        assertEquals(settings.mapsOf("first-rush"), settings.mapsOf("first-rush-duo"));
        assertTrue(settings.mapsOf("sumo").isEmpty());
        assertTrue(settings.neighbours("first-rush"));
        assertTrue(settings.neighbours("first-rush-duo"));
        assertTrue(settings.neighbours("first-rush-full") && settings.neighbours("first-rush-full-duo"));
        assertEquals(settings.mapsOf("first-rush"), settings.mapsOf("first-rush-full-duo"));
        assertTrue(settings.allForges("first-rush-full") && settings.allForges("first-rush-full-duo"),
                "the full map First Rush: every forge of the map");
        assertTrue(!settings.allForges("first-rush"));
        assertTrue(settings.allShops("first-rush-full") && settings.allShops("first-rush-full-duo"),
                "the full map First Rush: an item shop on every island");
        assertTrue(!settings.allShops("first-rush"));
        assertTrue(settings.allShops("clutch-scenario-1v1") && settings.allShops("clutch-scenario-1v4"),
                "Clutch Scenario: the shop and upgrades of the islands whose forge runs");
        for (String size : new String[] {"1v1", "2v2", "3v3", "4v4"}) {
            assertTrue(settings.allForges("ranked-" + size) && settings.allShops("ranked-" + size),
                    "Ranked Bedwars: the forges and the item shops of the side islands too");
        }
        for (String size : new String[] {"1v1", "1v2", "1v3", "1v4"}) {
            assertTrue(settings.allForges("clutch-scenario-" + size), "Clutch Scenario: every forge of the map too");
        }
        assertTrue(!settings.neighbours("skyrise-1v1"));
        for (String size : new String[] {"1v1", "2v2"}) {
            String mode = "skyrise-resources-" + size;
            assertEquals(Collections.singletonList("SkyRise"), settings.mapsOf(mode));
            assertTrue(settings.allForges(mode) && settings.allShops(mode), mode + ": every island's forge and shop");
            assertFalse(settings.neighbours(mode), mode + ": the teams opposite, as in Sky Rise");
        }
        assertFalse(settings.allForges("skyrise-1v1") || settings.allShops("skyrise-1v1"), "Sky Rise keeps its own island");
        assertEquals(settings.mapsOf("ranked-1v1"), settings.mapsOf("top-bridge-1v1"), "Top Bridge on the 20 maps");
        assertEquals(settings.mapsOf("ranked-1v1"), settings.mapsOf("top-bridge-2v2"));
        assertTrue(settings.topBridge("top-bridge-1v1") && settings.topBridge("top-bridge-2v2"));
        assertTrue(!settings.topBridge("ranked-1v1"), "the ranked games stay as on Hypixel");
        assertEquals(8, settings.maxGames());
        assertTrue(settings.demo());
        assertEquals(5, settings.respawnSeconds());
        BedwarsSettings.Forge forge = settings.forge();
        // as counted on Hypixel: Sky Rise, 8 islands, fast: 3 nodes of an ingot every 2 s, 90 a minute
        assertEquals(1200 / 90, forge.iron("SkyRise", 1, 8).ticks);
        assertEquals(48, forge.iron("SkyRise", 1, 8).max);
        // Lotus: slow in solo (30 a minute), medium in doubles (60)
        assertEquals(40, forge.iron("Lotus", 1, 8).ticks);
        assertEquals(20, forge.iron("lotus", 2, 8).ticks);
        // a ranked map of 4 islands, not listed: fast, and a node more: 120 a minute
        assertEquals(10, forge.iron("Archway", 2, 4).ticks);
        assertArrayEquals(new int[] {2}, forge.iron("Archway", 2, 4).batches, "2 ingots at once");
        // gold: 8 a minute, 12 on the maps of four teams or fewer
        assertEquals(150, forge.gold(8).ticks);
        assertEquals(100, forge.gold(4).ticks);
        assertEquals(100, forge.gold(2).ticks);
        assertEquals(16, forge.gold(8).max);
        assertArrayEquals(new int[] {1}, forge.gold(4).batches);
        // the RBW queue, slower than a 4v4: 90 iron and 12 gold a minute; the 1v1 too, the forge of the
        // 2v2 to 4v4 it shares its ELO with (Abel, 3/12: the 1v1 RBW and its slower forge left); Bed Wars
        // Challenges, on its rules (the analysis of 5/12)
        for (String teams : new String[] {"ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4", "bedwars-challenges-1v1",
                "bedwars-challenges-2v2"}) {
            assertEquals(1200 / 90, forge.forMode(teams).iron("Archway", 2, 4).ticks, teams);
            assertEquals(100, forge.forMode(teams).gold(4).ticks, teams);
        }
        // Sky Rise Resources: slow forges on every island, 40 iron and 5 gold a minute each
        BedwarsSettings.Forge resources = forge.forMode("skyrise-resources-2v2");
        assertEquals(1200 / 40, resources.iron("SkyRise", 2, 8).ticks);
        assertArrayEquals(new int[] {2}, resources.iron("SkyRise", 2, 8).batches);
        assertEquals(240, resources.gold(8).ticks);
        assertEquals(1200 / 90, forge.forMode("skyrise-2v2").iron("SkyRise", 2, 8).ticks, "Sky Rise keeps its fast forge");
        assertEquals(30, forge.fastStartSeconds);
        assertEquals(600, settings.diamond().get(0).ticks);
        assertEquals(240, settings.diamond().get(2).ticks);
        assertEquals(4, settings.diamond().get(1).max);
        assertEquals(1300, settings.emerald().get(0).ticks);
        assertEquals(6 * 60, settings.diamondII());
        assertEquals(30 * 60, settings.bedsGone());
        assertEquals(45 * 60, settings.gameEnd());
        // Fast Bedwars (plan 6.1), hidden in the lobby since 27/11: on the maps of the ranked modes, twice the forge
        // of a Hypixel map of four teams or fewer (240 iron and 24 gold a minute), the events twice as early
        for (String size : Arrays.asList("fast-bedwars-1v1", "fast-bedwars-2v2")) {
            assertEquals(BedwarsSettings.Kind.FAST_BEDWARS, settings.kind(size), size);
            assertEquals(settings.mapsOf("ranked-1v1"), settings.mapsOf(size), size + ": the 20 maps of the RBW queue");
            assertFalse(settings.topBridge(size), size);
            assertEquals(1200 / 240, forge.forMode(size).iron("Archway", 1, 4).ticks, size);
            assertEquals(1200 / 24, forge.forMode(size).gold(4).ticks, size);
        }
        // 2012 Bedwars (the owner, 27/11), in the place of 2017 Bedwars: on its own map, the forges of a game
        assertEquals(BedwarsSettings.Kind.BEDWARS_2012, settings.kind("bedwars-2012"));
        assertEquals(BedwarsSettings.Kind.BEDWARS_2012_CLASSIC, settings.kind("bedwars-2012-classique"));
        assertEquals(BedwarsSettings.Kind.BEDWARS_2012, settings.kind("bedwars-2012-1v1"), "1v1 and 2v2 too (the owner, 28/11)");
        assertEquals(BedwarsSettings.Kind.BEDWARS_2012, settings.kind("bedwars-2012-2v2"));
        for (String version : Arrays.asList("bedwars-2012-1v1", "bedwars-2012-2v2", "bedwars-2012", "bedwars-2012-classique")) {
            assertEquals(Collections.singletonList("Bedwars2012"), settings.mapsOf(version), version + ": its own map");
            assertFalse(settings.topBridge(version), version);
            assertEquals(forge.iron("Archway", 1, 4).ticks, forge.forMode(version).iron("Archway", 1, 4).ticks,
                    version + ": the forge of a game");
        }
        assertEquals(1200 / 120, forge.iron("Archway", 1, 4).ticks, "a Hypixel map of four teams: 120 iron a minute");
        assertEquals(1200 / 12, forge.gold(4).ticks, "and 12 gold");
        BedwarsSettings.Fast fast = settings.fast();
        assertArrayEquals(new int[] {3 * 60, 6 * 60, 9 * 60, 12 * 60, 15 * 60, 22 * 60 + 30}, fast.events);
        assertEquals(20, fast.shop.size(), "the 20 items of the default quick buy");
        assertTrue(fast.shop.containsAll(ShopCatalog.DEFAULT_QUICK_BUY.subList(0, 20)), fast.shop.toString());
        assertFalse(fast.upgrades, "no team upgrades, to start");
        BedwarsSettings.Fireball fireball = settings.fireball();
        assertEquals(1.0, fireball.speed);
        assertEquals(2.0, fireball.self);
        assertEquals(2.0, fireball.enemies);
        assertEquals(0.0, fireball.teammates);
    }

    @Test
    void theFireballPushesAsOnHypixel() {
        BedwarsSettings.Fireball fireball = BedwarsSettings.read(new YamlConfiguration()).fireball();
        // under the feet: straight up, 0.65 x 1.5
        assertPush(0, 0.975, 0, fireball.push(0, 0, 0, 0, 0, 0));
        assertPush(0, 0.975, 0, fireball.push(0, -0.5, 0, 0, 0, 0));
        // level with the player, in front: thrown back, and up
        assertPush(-1.0, 0.975, 0, fireball.push(1, 0, 0, 0, 0, 0));
        // above and in front: back, and up as much as the blast is above
        double[] push = fireball.push(0.5, 1, 0, 0, 0, 0);
        assertPush(-0.5 / Math.sqrt(1.25), 0.975 / Math.sqrt(1.25), 0, push);
        assertTrue(fireball.reaches(3, -3, 3));
        assertTrue(!fireball.reaches(3.1, 0, 0));
    }

    @Test
    void theBattleRoyaleHoldsFromTwoToSixteenPlayers() throws Exception {
        YamlConfiguration few = new YamlConfiguration();
        few.loadFromString("battle-royale:\n  joueurs-max: 3\n");
        BedwarsSettings.BattleRoyaleRules three = BedwarsSettings.battleRoyale(few);
        assertEquals(3, three.maxPlayers);
        assertEquals(3, three.minPlayers, "never more players to start than it holds");
        YamlConfiguration test = new YamlConfiguration();
        test.loadFromString("battle-royale:\n  joueurs-min: 2\n  perles-depart: 0\n  vents-depart: 16\n");
        BedwarsSettings.BattleRoyaleRules tried = BedwarsSettings.battleRoyale(test);
        assertEquals(2, tried.minPlayers, "two players, to try it");
        assertEquals(0, tried.pearls, "no pearl at the start");
        assertEquals(16, tried.windBoosts);
        YamlConfiguration many = new YamlConfiguration();
        many.loadFromString("battle-royale:\n  vents-depart: 17\n");
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.battleRoyale(many), "16 Wind Boosts at most");
        for (String wrong : new String[] {"joueurs-max: 17", "joueurs-min: 1", "joueurs-min: 9\n  joueurs-max: 8"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("battle-royale:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.battleRoyale(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("battle-royale.joueurs-m"), error.getMessage());
        }
    }

    @Test
    void theBridgeRaceHoldsFromTwoToEightPlayers() throws Exception {
        BedwarsSettings.BridgeRaceRules defaults = BedwarsSettings.bridgeRace(new YamlConfiguration());
        assertEquals(BedwarsSettings.BridgeRaceRules.DEFAULT.lives, defaults.lives, "the defaults when bridge-race: is missing");
        assertEquals(BridgeRaceMap.TEAMS.length, BedwarsSettings.BridgeRaceRules.MOST_PLAYERS, "one colour each");
        YamlConfiguration few = new YamlConfiguration();
        few.loadFromString("bridge-race:\n  joueurs-max: 3\n  vies: 1\n  laine: 32\n  reapparition-secondes: 0\n"
                + "  zone-debut-secondes: 0\n  zone-blocs-par-minute: 60\n  zone-secondes: 2\n  objets: false\n");
        BedwarsSettings.BridgeRaceRules small = BedwarsSettings.bridgeRace(few);
        assertEquals(3, small.maxPlayers);
        assertEquals(2, small.minPlayers);
        assertEquals(1, small.lives, "one life: the first fall is the last");
        assertEquals(BridgeRaceMap.LEAST_WOOL, small.wool, "the least: enough for the longest crossing");
        assertEquals(0, small.respawnSeconds, "back at once");
        assertEquals(0, small.stormStart, "the Storm from the start");
        assertEquals(BedwarsSettings.BridgeRaceRules.FASTEST_STORM, small.stormSpeed, "a block a second, the fastest");
        assertEquals(2, small.stormSeconds);
        assertFalse(small.items, "no item on the perches");
        for (String wrong : new String[] {"joueurs-max: 9", "joueurs-min: 1", "joueurs-min: 5\n  joueurs-max: 4", "vies: 0",
                "laine: 65", "laine: 31", "reapparition-secondes: 11", "duree-secondes: 60", "zone-debut-secondes: -1",
                "zone-blocs-par-minute: 61", "zone-blocs-par-minute: 5", "zone-secondes: 1", "zone-secondes: 31"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("bridge-race:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.bridgeRace(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("bridge-race."), error.getMessage());
        }
    }

    @Test
    void theRulesOfRailRushStayInTheirBounds() throws Exception {
        BedwarsSettings.RailRushRules defaults = BedwarsSettings.railRush(new YamlConfiguration());
        assertEquals(BedwarsSettings.RailRushRules.DEFAULT.ticksPerBlock, defaults.ticksPerBlock,
                "the defaults when rail-rush: is missing");
        assertEquals(BedwarsSettings.RailRushRules.DEFAULT.duration, defaults.duration);
        YamlConfiguration set = new YamlConfiguration();
        set.loadFromString("rail-rush:\n  recharge-secondes: 0\n  chariot-ticks-par-bloc: 10\n  rails-max: 64\n");
        BedwarsSettings.RailRushRules faster = BedwarsSettings.railRush(set);
        assertEquals(0, faster.rechargeSeconds, "no refill");
        assertEquals(10, faster.ticksPerBlock, "two blocks a second");
        assertEquals(64, faster.railsMax);
        for (String wrong : new String[] {"rails-max: 0", "laine-max: 257", "recharge-secondes: 121", "rails-recharge: 65",
                "laine-recharge: -1", "chariot-ticks-par-bloc: 1", "duree-secondes: 60"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("rail-rush:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.railRush(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("rail-rush."), error.getMessage());
        }
    }

    @Test
    void theRulesOfBreachStayInTheirBounds() throws Exception {
        BedwarsSettings.BreachRules defaults = BedwarsSettings.breach(new YamlConfiguration());
        assertEquals(BedwarsSettings.BreachRules.DEFAULT.roundsToWin, defaults.roundsToWin, "the defaults when breach: is missing");
        assertEquals(BedwarsSettings.BreachRules.DEFAULT.shop, defaults.shop);
        assertTrue(defaults.plantSeconds < defaults.fuseSeconds && defaults.defuseSeconds < defaults.fuseSeconds,
                "a charge planted can be defused, and a plant takes less than the fuse");
        YamlConfiguration set = new YamlConfiguration();
        set.loadFromString("breach:\n  manches-victoire: 7\n  prolongation-max: 0\n  depart: [64, 8, 1]\n"
                + "  boutique: [wool, fireball]\n");
        BedwarsSettings.BreachRules longer = BedwarsSettings.breach(set);
        assertEquals(7, longer.roundsToWin);
        assertEquals(0, longer.overtimeMax, "no overtime");
        assertEquals("[64, 8, 1]", Arrays.toString(longer.start));
        assertEquals(Arrays.asList("wool", "fireball"), longer.shop);
        assertEquals(BedwarsSettings.BreachRules.DEFAULT.fuseSeconds, longer.fuseSeconds, "the others as by default");
        for (String wrong : new String[] {"manches-victoire: 1", "manches-victoire: 11", "prolongation-max: 21",
                "secondes-achat: 2", "secondes-manche: 29", "secondes-pose: 0", "secondes-charge: 9", "secondes-charge: 121",
                "secondes-desamorcage: 21", "defaites-max: 6", "depart: [1, 2]", "kill: [1000, 0, 0]", "plafond: [-1, 0, 0]",
                "boutique: []"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("breach:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.breach(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("breach."), error.getMessage());
        }
    }

    @Test
    void theRulesOfSkyClaimStayInTheirBounds() throws Exception {
        BedwarsSettings.SkyClaimRules defaults = BedwarsSettings.skyClaim(new YamlConfiguration());
        assertEquals(BedwarsSettings.SkyClaimRules.DEFAULT.duration, defaults.duration, "the defaults when sky-claim: is missing");
        assertEquals(BedwarsSettings.SkyClaimRules.DEFAULT.pulseSeconds, defaults.pulseSeconds);
        YamlConfiguration set = new YamlConfiguration();
        set.loadFromString("sky-claim:\n  duree-secondes: 300\n  minute-finale-secondes: 0\n  ecart-victoire-par-joueur: 0\n"
                + "  retard-pourcent: 0\n  tnt-max: 0\n");
        BedwarsSettings.SkyClaimRules calm = BedwarsSettings.skyClaim(set);
        assertEquals(300, calm.duration, "5 minutes");
        assertEquals(0, calm.finalSeconds, "no final minute");
        assertEquals(0, calm.mercyPerPlayer, "no mercy rule");
        assertEquals(0, calm.underdogPercent, "no help for the team behind");
        assertEquals(0, calm.tntMax, "no TNT");
        for (String wrong : new String[] {"duree-secondes: 59", "duree-secondes: 1801", "pulsation-secondes: 0",
                "pulsation-secondes: 31", "minute-finale-secondes: 241", "multiplicateur-final: 0", "multiplicateur-final: 6",
                "poids-couronne: 0", "poids-eyrie-hollow: 11", "ecart-victoire-par-joueur: -1", "laine-max: 0", "laine-max: 257",
                "laine-recharge-secondes: 121", "laine-recharge: 65", "boules-de-feu-max: 17",
                "boules-de-feu-recharge-secondes: 301", "tnt-max: 9", "tnt-recharge-secondes: 601", "laine-par-kill: 65",
                "boules-de-feu-par-kill: 5", "retard-pourcent: 101"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("sky-claim:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.skyClaim(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("sky-claim."), error.getMessage());
        }
    }

    @Test
    void theRulesOfLivingBedStayInTheirBounds() throws Exception {
        BedwarsSettings.LivingBedRules defaults = BedwarsSettings.livingBed(new YamlConfiguration());
        assertEquals(BedwarsSettings.LivingBedRules.DEFAULT.voteSeconds, defaults.voteSeconds,
                "the defaults when living-bed: is missing");
        assertArrayEquals(BedwarsSettings.LivingBedRules.DEFAULT.events(), defaults.events());
        YamlConfiguration set = new YamlConfiguration();
        set.loadFromString("living-bed:\n  combat-secondes: 0\n  attente-max-secondes: 0\n  distance-max: 8\n"
                + "  evenements:\n    fin-des-lits: 30\n    fin-de-partie: 40\n");
        BedwarsSettings.LivingBedRules open = BedwarsSettings.livingBed(set);
        assertEquals(0, open.combatSeconds, "never in a fight");
        assertEquals(0, open.maxWaitSeconds, "at the base at once");
        assertEquals(8, open.maxDistance);
        assertEquals(1800, open.events()[4]);
        assertEquals(2400, open.events()[5]);
        for (String wrong : new String[] {"vote-secondes: 4", "vote-secondes: 61", "combat-secondes: 11", "attente-max-secondes: -1",
                "attente-max-secondes: 16", "distance-max: 2", "distance-max: 9"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("living-bed:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.livingBed(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("living-bed."), error.getMessage());
        }
        YamlConfiguration backwards = new YamlConfiguration();
        backwards.loadFromString("living-bed:\n  evenements:\n    fin-des-lits: 40\n");
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.livingBed(backwards), "the beds go after the end");
    }

    @Test
    void theRulesOfSkyHeistStayInTheirBounds() throws Exception {
        BedwarsSettings.SkyHeistRules defaults = BedwarsSettings.skyHeist(new YamlConfiguration());
        assertEquals(BedwarsSettings.SkyHeistRules.DEFAULT.duration, defaults.duration, "the defaults when sky-heist: is missing");
        assertEquals(8, defaults.minPlayers);
        assertEquals(32, defaults.wool);
        YamlConfiguration set = new YamlConfiguration();
        set.loadFromString("sky-heist:\n  joueurs-max: 6\n  balises-secondes: [200, 100]\n  dernier-appel-secondes: 0\n");
        BedwarsSettings.SkyHeistRules small = BedwarsSettings.skyHeist(set);
        assertEquals(6, small.maxPlayers);
        assertEquals(6, small.minPlayers, "never more needed than a game holds");
        assertArrayEquals(new int[] {100, 200}, small.beacons, "sorted");
        assertEquals(0, small.finalCall, "no final call");
        assertEquals(BedwarsSettings.SkyHeistRules.DEFAULT.extractSeconds, small.extractSeconds, "the rest by default");
        for (String wrong : new String[] {"joueurs-max: 1", "joueurs-max: 17", "joueurs-min: 1", "joueurs-min: 17",
                "duree-secondes: 179", "duree-secondes: 3601", "balises-secondes: []", "balises-secondes: [1, 2, 3, 4, 5]",
                "balises-secondes: [100, 100]", "balises-secondes: [600]", "dernier-appel-secondes: 300",
                "dernier-appel-secondes: 600", "coffre-fort-secondes: 600", "extraction-secondes: 2",
                "extraction-secondes: 61", "laine-depart: 65", "perles-depart: 17", "attente-secondes: 4",
                "attente-pleine-secondes: 61"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("sky-heist:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.skyHeist(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("sky-heist."), error.getMessage());
        }
    }

    @Test
    void theRulesOfBotLanesStayInTheirBounds() throws Exception {
        BedwarsSettings.BotLanesRules defaults = BedwarsSettings.botLanes(new YamlConfiguration());
        assertEquals(BedwarsSettings.BotLanesRules.DEFAULT.waveSeconds, defaults.waveSeconds, "the defaults when bot-lanes: is missing");
        assertEquals(12 * 60, defaults.shieldsDown, "the shields fall at 12:00");
        assertArrayEquals(BedwarsSettings.BotLanesRules.DEFAULT.events(), defaults.events());
        YamlConfiguration set = new YamlConfiguration();
        set.loadFromString("bot-lanes:\n  vague-secondes: 45\n  bots-par-voie: 1\n  siege-bot: 0\n  fin-des-boucliers: 2.5\n"
                + "  evenements:\n    fin-des-lits: 30\n    fin-de-partie: 40\n");
        BedwarsSettings.BotLanesRules open = BedwarsSettings.botLanes(set);
        assertEquals(45, open.waveSeconds);
        assertEquals(1, open.botsPerLane);
        assertEquals(3, open.botsPerTeam(), "one on each lane");
        assertEquals(0, open.botSiege, "RagoBots that never hurt a Tower");
        assertEquals(150, open.shieldsDown, "minutes and a half");
        assertEquals(1800, open.events()[4]);
        assertEquals(2400, open.events()[5]);
        assertEquals(BedwarsSettings.BotLanesRules.DEFAULT.towerHealth, open.towerHealth, "the rest by default");
        for (String wrong : new String[] {"vague-secondes: 9", "vague-secondes: 121", "premiere-vague-secondes: 2",
                "bots-par-voie: 0", "bots-par-voie: 4", "vie-tour: 9", "vie-tour: 1001", "siege-bot: -1", "siege-joueur: 51",
                "rayon-tour: 2", "rayon-tour: 9", "tir-secondes: 0", "tir-degats: 21", "or-par-bot: 17", "or-par-tour: 65",
                "fin-des-boucliers: 0.5", "fin-des-boucliers: 26"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("bot-lanes:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.botLanes(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("bot-lanes."), error.getMessage());
        }
        YamlConfiguration backwards = new YamlConfiguration();
        backwards.loadFromString("bot-lanes:\n  evenements:\n    fin-des-lits: 40\n");
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.botLanes(backwards), "the beds go after the end");
    }

    @Test
    void theRulesOfChainedStayInTheirBounds() throws Exception {
        BedwarsSettings.ChainedRules defaults = BedwarsSettings.chained(new YamlConfiguration());
        assertEquals(BedwarsSettings.ChainedRules.DEFAULT.rope, defaults.rope, "the defaults when chained: is missing");
        assertEquals(6, defaults.rope);
        assertEquals(Tether.LEASH_PULL, defaults.pull, 0);
        YamlConfiguration set = new YamlConfiguration();
        set.loadFromString("chained:\n  corde-blocs: 4\n  prise-secondes: 5\n  traction: 0\n");
        BedwarsSettings.ChainedRules shorter = BedwarsSettings.chained(set);
        assertEquals(4, shorter.rope);
        assertEquals(5, shorter.gripSeconds);
        assertEquals(0, shorter.pull, 0, "no pull: the chain only stops them");
        assertEquals(BedwarsSettings.ChainedRules.DEFAULT.refillSeconds, shorter.refillSeconds, "the rest by default");
        for (String wrong : new String[] {"corde-blocs: 2", "corde-blocs: 11", "prise-secondes: 0", "prise-secondes: 11",
                "recharge-prise-secondes: 0", "recharge-prise-secondes: 121", "lacher-secondes: 0", "lacher-secondes: 11",
                "traction: -0.1", "traction: 1.5"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("chained:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.chained(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("chained."), error.getMessage());
        }
    }

    @Test
    void theTimesOfBedHuntComeOneAfterTheOther() throws Exception {
        YamlConfiguration none = new YamlConfiguration();
        BedwarsSettings.BedHuntRules defaults = BedwarsSettings.bedHunt(none);
        assertEquals(BedwarsSettings.BedHuntRules.DEFAULT.hideSeconds, defaults.hideSeconds, "the defaults when bed-hunt: is missing");
        assertEquals(BedwarsSettings.BedHuntRules.DEFAULT.duration, defaults.duration);
        YamlConfiguration quick = new YamlConfiguration();
        quick.loadFromString("bed-hunt:\n  cache-secondes: 20\n  revele-kill-secondes: 0\n  lits-reveles-secondes: 60\n"
                + "  mort-subite-secondes: 90\n  duree-secondes: 150\n");
        BedwarsSettings.BedHuntRules fast = BedwarsSettings.bedHunt(quick);
        assertEquals(20, fast.hideSeconds);
        assertEquals(0, fast.killRevealSeconds, "0: a kill shows no bed");
        assertEquals(60, fast.revealSeconds);
        assertEquals(90, fast.suddenDeath);
        assertEquals(150, fast.duration);
        for (String wrong : new String[] {"lits-reveles-secondes: 30", "mort-subite-secondes: 300", "duree-secondes: 500"}) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("bed-hunt:\n  " + wrong + "\n");
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.bedHunt(bad),
                    wrong);
            assertTrue(error.getMessage().startsWith("bed-hunt"), error.getMessage());
        }
    }

    private static void assertPush(double x, double y, double z, double[] push) {
        assertEquals(x, push[0], 1e-9, "x");
        assertEquals(y, push[1], 1e-9, "y");
        assertEquals(z, push[2], 1e-9, "z");
    }

    @Test
    void eachModeHasItsKindOfGame() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("modes:\n  ffa: [Invasion]\n  invis-practice: toutes\njeux:\n  ffa: FFA\n  invis-practice: invis");
        BedwarsSettings settings = BedwarsSettings.read(config);
        assertEquals(BedwarsSettings.Kind.FFA, settings.kind("ffa"));
        assertEquals(BedwarsSettings.Kind.INVIS, settings.kind("invis-practice"));
        assertEquals(BedwarsSettings.Kind.CLASSIC, settings.kind("ranked-1v1"), "not listed: a classic game");
        YamlConfiguration wrong = new YamlConfiguration();
        wrong.loadFromString("jeux:\n  ffa: hide-and-seek");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong));
        assertTrue(error.getMessage().startsWith("jeux.ffa: "), error.getMessage());
        YamlConfiguration list = new YamlConfiguration();
        list.loadFromString("jeux: [ffa]");
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(list));
    }

    /**
     * The Rago Cup (Abel's list of new modes, item 6): its cup-... modes are copies of ours, each the
     * game and the maps of the mode it copies; its free for all a timed one.
     */
    @Test
    void theRagoCupPlaysCopiesOfOurModes() throws Exception {
        BedwarsSettings settings = BedwarsSettings.read(bundled());
        String[][] copies = {
            {"cup-bridge-race", "bridge-race"},
            {"cup-rising-void", "rising-void-1v1v1v1"},
            {"cup-top-bridge-ffa", "top-bridge-ffa"},
            {"cup-fireball-royale", "fireball-royale-8"},
            {"cup-battle-royale", "battle-royale-solo"},
            {"cup-sky-claim", "sky-claim-4v4"},
            {"cup-top-bed-fight", "top-bed-fight-1v1"},
        };
        for (String[] copy : copies) {
            assertEquals(settings.kind(copy[1]), settings.kind(copy[0]), copy[0] + ": the game of " + copy[1]);
            assertEquals(settings.mapsOf(copy[1]), settings.mapsOf(copy[0]), copy[0] + ": the maps of " + copy[1]);
            assertEquals(settings.topBridge(copy[1]), settings.topBridge(copy[0]), copy[0] + ": the top bridge of " + copy[1]);
        }
        assertEquals(BedwarsSettings.Kind.FFA, settings.kind("cup-top-bridge-ffa"));
        assertEquals(5, settings.cupFfaMinutes(), "5 minutes, then the kills leaderboard");
        YamlConfiguration config = new YamlConfiguration();
        config.set("ffa-coupe-minutes", 12);
        assertEquals(12, BedwarsSettings.read(config).cupFfaMinutes());
        for (int wrong : new int[] {0, 61}) {
            config.set("ffa-coupe-minutes", wrong);
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(config));
            assertTrue(error.getMessage().startsWith("ffa-coupe-minutes: "), error.getMessage());
        }
    }

    /** The places of a game's end for the Rago Cup: the winner, those still in by the game's order, then the last out first. */
    @Test
    void theCupPlacesAreTheWinnerThenThoseInThenTheLastOutFirst() {
        java.util.Comparator<String> byLength = (a, b) -> Integer.compare(b.length(), a.length());
        List<List<String>> out = Arrays.asList(Arrays.asList("first-out"), Arrays.asList("x", "y"), Arrays.asList("w"));
        assertEquals(Arrays.asList(Arrays.asList("w"), Arrays.asList("ccc"), Arrays.asList("aa", "bb"),
                Arrays.asList("x", "y"), Arrays.asList("first-out")),
                BedwarsGame.placings("w", Arrays.asList("aa", "ccc", "bb"), byLength, out),
                "the winner once, though out at the end too; level ones together; the last out before the first");
        assertEquals(Arrays.asList(Arrays.asList("aa", "bb"), Arrays.asList("x")),
                BedwarsGame.placings(null, Arrays.asList("aa", "bb"), (a, b) -> 0, Collections.singletonList(Arrays.asList("x"))),
                "no winner (time up, level): those still in share the first place");
        assertEquals(Collections.emptyList(),
                BedwarsGame.placings(null, Collections.<String>emptyList(), (a, b) -> 0, Collections.<List<String>>emptyList()));
    }

    @Test
    void anEmptyConfigGivesTheDefaults() {
        BedwarsSettings settings = BedwarsSettings.read(new YamlConfiguration());
        assertTrue(settings.modes().isEmpty());
        assertEquals(30, settings.privateFfaMinutes(), "FFA Archway: 30 minutes");
        assertEquals(5, settings.cupFfaMinutes(), "the free for all of the Rago Cup: 5 minutes");
        assertEquals(180_000L, settings.returnMillis(), "3 minutes to come back");
        assertEquals(13, settings.forge().iron("Gelato", 1, 8).ticks, "90 a minute");
        assertEquals(40, settings.forge().iron("Lighthouse", 1, 8).ticks, "30 a minute");
        assertArrayEquals(new int[] {2}, settings.forge().iron("Gelato", 1, 8).batches);
        assertEquals(3, settings.emerald().size());
        assertEquals(24 * 60, settings.emeraldIII());
        assertEquals(2.0, settings.fireball().self);
        assertTrue(settings.neighbours("first-rush"));
        assertEquals(RoundKit.BED_BREAK, settings.bedBreakKits(), "the owner's three attack kits");
        assertEquals(2, settings.bedBreakProtection());
        assertEquals(2, settings.strongStuff().armour, "without stuff-ameliore: the same as the bundled config");
        assertEquals(org.bukkit.Material.STONE_SWORD, settings.strongStuff().sword);
        assertEquals(0, settings.strongStuff().protection);
        assertEquals(3, settings.ctf().captures, "without ctf: the same as the bundled config");
        assertEquals(15, settings.ctf().bridgeMinutes);
        assertEquals(20, settings.ctf().castleMinutes);
        assertEquals(30, settings.ctf().returnSeconds);
        BedwarsSettings.Fast fast = settings.fast();
        assertArrayEquals(new int[] {180, 360, 540, 720, 900, 1350}, fast.events, "without fast-bedwars: as the bundled config");
        assertEquals(new java.util.ArrayList<>(ShopCatalog.DEFAULT_QUICK_BUY.subList(0, 20)), fast.shop,
                "the items of the default quick buy, in its order");
        assertFalse(fast.upgrades);
    }

    @Test
    void fastBedwarsIsSetInTheConfig() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("fast-bedwars:\n  evenements:\n    diamant-2: 2\n    emeraude-2: 4\n    diamant-3: 6\n"
                + "    emeraude-3: 8\n    fin-des-lits: 10\n    fin-de-partie: 15\n  shop: [WOOL, tnt, wool, \" pickaxe\"]\n"
                + "  ameliorations: true");
        BedwarsSettings.Fast fast = BedwarsSettings.read(config).fast();
        assertArrayEquals(new int[] {120, 240, 360, 480, 600, 900}, fast.events);
        assertEquals(Arrays.asList("wool", "tnt", "pickaxe"), fast.shop, "the case does not matter, each item once");
        assertTrue(fast.upgrades);
        YamlConfiguration some = new YamlConfiguration();
        some.loadFromString("fast-bedwars:\n  evenements:\n    fin-de-partie: 30");
        assertArrayEquals(new int[] {180, 360, 540, 720, 900, 1800}, BedwarsSettings.read(some).fast().events,
                "the events not given: those of Fast Bedwars by default");
    }

    @Test
    void theCaptureTheFlagIsSetInTheConfig() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("ctf:\n  captures: 5\n  minutes-bridge: 10\n  minutes-chateau: 30\n  retour-drapeau-secondes: 15");
        BedwarsSettings.Ctf ctf = BedwarsSettings.read(config).ctf();
        assertEquals(5, ctf.captures);
        assertEquals(10, ctf.bridgeMinutes);
        assertEquals(30, ctf.castleMinutes);
        assertEquals(15, ctf.returnSeconds);
    }

    @Test
    void theBetterStuffOfTheBedFight1v2IsSetInTheConfig() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("stuff-ameliore:\n  armure: 3\n  epee: iron_sword\n  protection: 1");
        BedwarsSettings.Stuff stuff = BedwarsSettings.read(config).strongStuff();
        assertEquals(3, stuff.armour);
        assertEquals(org.bukkit.Material.IRON_SWORD, stuff.sword, "the case does not matter");
        assertEquals(1, stuff.protection);
    }

    @Test
    void chaseIsSetInTheConfig() throws Exception {
        BedwarsSettings.Chase byDefault = BedwarsSettings.read(new YamlConfiguration()).chase();
        assertEquals(BedwarsSettings.Chase.DEFAULT.seconds, byDefault.seconds);
        assertEquals(BedwarsSettings.Chase.DEFAULT_ITEMS, byDefault.items);
        List<RoundKit.Entry> kit = byDefault.kit(ShopCatalog.standard());
        assertEquals(BedwarsSettings.Chase.DEFAULT_ITEMS.size(), kit.size());
        assertEquals(64, kit.get(2).amount, "wool 64");
        for (RoundKit.Entry entry : kit) {
            assertFalse(entry.item.material().name().endsWith("_PICKAXE") || entry.item.material().name().endsWith("_AXE"),
                    "Abel: shears, no pickaxe nor axe");
        }
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("chase:\n  manches: 6\n  points-seul: 3\n  points-duo: 0\n  secondes: 120\n  avance: 8\n"
                + "  objets-bloques-secondes: 2\n  armure-seul: 2\n  armure-duo: 1\n  protection: 2\n  tranchant: 0\n"
                + "  objets: [stone_sword, \"wool 32\"]");
        BedwarsSettings.Chase chase = BedwarsSettings.read(config).chase();
        assertEquals(6, chase.rounds.rounds);
        assertEquals(3, chase.rounds.pointsAlone);
        assertEquals(0, chase.rounds.pointsDuo);
        assertEquals(120, chase.seconds);
        assertEquals(8, chase.lead);
        assertEquals(2, chase.lockSeconds);
        assertEquals(2, chase.armourAlone);
        assertEquals(1, chase.armourDuo);
        assertEquals(2, chase.protection);
        assertEquals(0, chase.sharpness);
        assertEquals(Arrays.asList("stone_sword", "wool 32"), chase.items);
    }

    @Test
    void modesTakeTheirMaps() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("modes:\n  ranked-1v1: toutes\n  first-rush: [Gelato, Nebuc]\n"
                + "iles-voisines: [first-rush]\nforge:\n  vitesse-par-defaut: lente\n  vitesses:\n    Gelato: moyenne\n"
                + "    Nebuc: {solo: rapide, equipes: lente}");
        BedwarsSettings settings = BedwarsSettings.read(config);
        assertEquals(Arrays.asList("ranked-1v1", "first-rush"), settings.modes());
        assertTrue(settings.mapsOf("ranked-1v1").isEmpty(), "toutes: every map");
        assertEquals(Arrays.asList("Gelato", "Nebuc"), settings.mapsOf("first-rush"));
        assertTrue(settings.neighbours("first-rush"));
        assertTrue(!settings.neighbours("first-rush-duo"));
        BedwarsSettings.Forge forge = settings.forge();
        assertEquals(BedwarsSettings.Speed.MEDIUM, forge.speed("Gelato", 1));
        assertEquals(BedwarsSettings.Speed.FAST, forge.speed("Nebuc", 1));
        assertEquals(BedwarsSettings.Speed.SLOW, forge.speed("Nebuc", 4));
        assertEquals(BedwarsSettings.Speed.SLOW, forge.speed("Lotus", 2), "not listed: the default");
        // the list of the first version: each mode on every map
        config = new YamlConfiguration();
        config.loadFromString("modes:\n  - ranked-1v1\n  - ranked-2v2\niles-voisines: []");
        settings = BedwarsSettings.read(config);
        assertEquals(Arrays.asList("ranked-1v1", "ranked-2v2"), settings.modes());
        assertTrue(settings.mapsOf("ranked-2v2").isEmpty());
        assertTrue(!settings.neighbours("first-rush"), "none on neighbouring islands");
    }

    @Test
    void wrongValuesNameTheSetting() {
        assertProblem("modes: [\"Ranked 1v1\"]", "modes");
        assertProblem("parties-max: 0", "parties-max");
        assertProblem("reapparition-secondes: 60", "reapparition-secondes");
        assertProblem("ffa-privee-minutes: 0", "ffa-privee-minutes");
        assertProblem("ffa-privee-minutes: 121", "ffa-privee-minutes");
        assertProblem("retour-secondes: 5", "retour-secondes");
        assertProblem("retour-secondes: 601", "retour-secondes");
        assertProblem("forge:\n  fer-secondes-par-noeud: 0", "forge.fer-secondes-par-noeud");
        assertProblem("forge:\n  vitesses:\n    Lotus: vite", "forge.vitesses.Lotus");
        assertProblem("forge:\n  vitesses:\n    Lotus: {solo: lente}", "forge.vitesses.Lotus.equipes");
        assertProblem("forge:\n  vitesses: [Lotus]", "forge.vitesses");
        assertProblem("forge:\n  vitesse-par-defaut: vite", "forge.vitesse-par-defaut");
        assertProblem("forge:\n  fer-par-lot: [2, 0]", "forge.fer-par-lot");
        assertProblem("forge:\n  fer-par-lot: []", "forge.fer-par-lot");
        assertProblem("generateurs:\n  diamant:\n    secondes: [30, 20]", "generateurs.diamant.secondes");
        assertProblem("evenements:\n  diamant-2: 20", "evenements.emeraude-2");
        assertProblem("boule-de-feu:\n  degats-sur-soi: -1", "boule-de-feu.degats-sur-soi");
        assertProblem("boule-de-feu:\n  rayon: 20", "boule-de-feu.rayon");
        assertProblem("iles-voisines: [\"First Rush\"]", "iles-voisines");
        assertProblem("modes:\n  first-rush: Gelato", "modes.first-rush");
        assertProblem("modes:\n  first-rush: []", "modes.first-rush");
        assertProblem("modes:\n  first-rush: [\"Gel ato\"]", "modes.first-rush");
        assertProblem("modes:\n  First Rush: [Gelato]", "modes");
        assertProblem("bed-break:\n  protection: 5", "bed-break.protection");
        assertProblem("stuff-ameliore:\n  armure: 4", "stuff-ameliore.armure");
        assertProblem("stuff-ameliore:\n  epee: IRON_AXE", "stuff-ameliore.epee");
        assertProblem("stuff-ameliore:\n  epee: Excalibur", "stuff-ameliore.epee");
        assertProblem("stuff-ameliore:\n  protection: -1", "stuff-ameliore.protection");
        assertProblem("ctf:\n  captures: 0", "ctf.captures");
        assertProblem("ctf:\n  minutes-bridge: 61", "ctf.minutes-bridge");
        assertProblem("ctf:\n  minutes-chateau: 0", "ctf.minutes-chateau");
        assertProblem("ctf:\n  retour-drapeau-secondes: 2", "ctf.retour-drapeau-secondes");
        assertProblem("fast-bedwars:\n  shop: [wool, excalibur]", "fast-bedwars.shop");
        assertProblem("fast-bedwars:\n  shop: []", "fast-bedwars.shop");
        assertProblem("fast-bedwars:\n  shop: wool", "fast-bedwars.shop");
        assertProblem("fast-bedwars:\n  evenements:\n    fin-des-lits: 1", "fast-bedwars.evenements.fin-des-lits");
        assertProblem("bed-break:\n  kits:\n    - {nom: X, icone: TNT, objets: [\"tnt 99\"]}", "bed-break.kits[1].objets");
        assertProblem("chase:\n  manches: 0", "chase.manches");
        assertProblem("chase:\n  points-seul: 11", "chase.points-seul");
        assertProblem("chase:\n  secondes: 10", "chase.secondes");
        assertProblem("chase:\n  avance: 21", "chase.avance");
        assertProblem("chase:\n  objets-bloques-secondes: 11", "chase.objets-bloques-secondes");
        assertProblem("chase:\n  armure-seul: 4", "chase.armure-seul");
        assertProblem("chase:\n  protection: 5", "chase.protection");
        assertProblem("chase:\n  tranchant: 6", "chase.tranchant");
        assertProblem("chase:\n  objets: []", "chase.objets");
        assertProblem("chase:\n  objets: [nothing_here]", "chase.objets");
        assertProblem("chase:\n  objets: [\"wool 99\"]", "chase.objets");
    }

    private static void assertProblem(String yaml, String setting) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(yaml);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        IllegalArgumentException problem = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(config));
        assertTrue(problem.getMessage().startsWith(setting), problem.getMessage());
    }

    private static List<String> kitNames(List<RoundKit> kits) {
        List<String> names = new java.util.ArrayList<>();
        for (RoundKit kit : kits) {
            names.add(kit.name);
        }
        return names;
    }
}
