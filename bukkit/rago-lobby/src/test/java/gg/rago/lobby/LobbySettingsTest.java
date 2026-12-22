package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class LobbySettingsTest {

    static YamlConfiguration bundledConfig() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        try (Reader reader = new InputStreamReader(LobbySettingsTest.class.getResourceAsStream("/config.yml"),
                StandardCharsets.UTF_8)) {
            yaml.load(reader);
        }
        return yaml;
    }

    /**
     * The bundled config with the NPCs of modes it leaves in comments (the centre shows only the
     * four ways to play), on points of their own.
     */
    static YamlConfiguration withModeNpcs() throws Exception {
        YamlConfiguration yaml = bundledConfig();
        modeNpc(yaml, "ranked", "ranked", "ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4");
        modeNpc(yaml, "partieprivee", "prive", "bedwars-normal");
        modeNpc(yaml, "ffa", "ffa", "ffa", "top-bridge-1v1", "top-bridge-2v2", "top-bridge-ffa");
        modeNpc(yaml, "clutchscenario", "clutch", "clutch-scenario-1v1", "clutch-scenario-1v2", "clutch-scenario-1v3",
                "clutch-scenario-1v4");
        modeNpc(yaml, "attackanddefense", "attaque", "attack-defense-1v1", "attack-defense-2v2");
        return yaml;
    }

    private static void modeNpc(YamlConfiguration yaml, String point, String skin, String... modes) {
        yaml.set("pnj." + point + ".nom", "&6" + point);
        yaml.set("pnj." + point + ".skin", skin);
        yaml.set("pnj." + point + ".modes", Arrays.asList(modes));
    }

    private static YamlConfiguration yaml(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return yaml;
    }

    @Test
    void readsTheBundledConfig() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        assertEquals("lobby", settings.world());
        assertEquals(0, settings.voidHeight());
        assertEquals(0, settings.defaultRating(), "a ranked ELO starts at 0, in Coal");
        assertEquals(177, settings.modes().size(), "Protect Our Base 1v1 to 4v4 (Abel, 21/12), Ascent and Ascent Duo (the advanced list of modes, item 9), Bot Lanes 2v2 and 3v3 (Abel's list of modes, 8), the seven modes of the Rago Cup (Abel's list of new modes, item 6), Ghost Ranked (Abel's list of new modes, item 5), Sky Heist Solo and Duo (Abel's list of new modes, item 4), Chained 2v2 and 3v3, Living Bed 3v3 and 4v4 (Abel's list of new modes), Sky Claim 2v2 and 4v4 (Abel's list of new modes, item 2), Pick & Ban Bed Fight 1v1 and 2v2, Breach 2v2, 3v3 and 4v4 (16/12), Rail Rush 2v2 and 4v4 (Abel, 12/12), Bridge Race (Abel, 12/12), Bed Hunt 1v1 and 2v2 (Abel, 12/12), Battle Royale Solo and Duo (Abel, 12/12), Fireball Royale 1v1, 2v2, 1v1v1v1 and 8 Players (Abel, 12/12), Tower Fast 1v1 and 2v2 (Abel, 12/12),Bed Rush (6/12), RBW Scenarios (6/12), Course Maker (5/12), Pillar Race 1v1 (5/12), Rush to Mid 1v1 and 2v2 (5/12), Bed Wars Challenges 1v1 and 2v2 (5/12), RBW Roles 2v2 and 4v4 (5/12), MLG Rush+ 1v1 and 2v2 (5/12), Battle Rush+ 1v1 and 2v2 (5/12), the timed bridge on Bed Fight and on Archway (Abel, 4/12), Swap Bed fight 2v2 and 3v3 left (Abel, 2/12: in 1v3 only), Rush Defense against RagoBot, Emerald Rush+ 1v1, 2v2 and 3v3, Rising Void 1v1, 2v2 and 1v1v1v1, Eco Rounds 1v1, 2v2 and Fixed Budget 1v1, Bed fight Handicap 1v1, 2v2 and Draft 1v1 (Abel, 2/12), Swap Bed fight in 1v3 (Abel, 2/12), Juggernaut and Chase (Abel, 29/11), Top BedFight 1v2, Red Rover Top BedFight, Block placement 1v2, the Rotation 2v2 of Block placement and Top Bridge (Abel, 29/11), five ranked duels (plan 3.7; the Ranked Bridge Fight left on 29/11), Low Mid FFA Artemis (29/11), the invis practice and the Bed Break Simulator in 1v1 to 1v4 (and"
                + " their kits), with Bedwars Normal (its 4s and 2s) and FFA Archway (its game), the clutch scenario, the bed fight (1v1, 2v2, 1v2), Top"
                + " BedFight, the bridge fight 2v2, the full map first rush, Sky Rise Resources, the timed bridge, Lobby"
                + " Fight (1v1, FFA), the Bed Break Simulator, the four modes of FUN PRACTICE (CTF The Bridge 1v1 and"
                + " 2v2, CTF Castle 2v2 and 4v4 with them, 2012 Bedwars in 1v1, 2v2, 4v4 and its Classic, 2017 Bedwars 1v1 and 2v2 hidden, Hypixel Bow Practice, Block Pattern Practice,"
                + " the Fireball Fight in 1v1, 1v1v1v1, 2v2 and 3v3 too), Red Rover (sumo, block edit, block placement, top bridge),"
                + " Block Method 1v1 against RagoBot (in the Practice) and Parkour Duel, without the top fight, Block aim and Bow training (the owner, 28/11), the ranked scenarios, the Combo bot, Find Your Sensitivity,"
                + " KB displace (1v1 and against a bot), Pearl practice or Fireball practice (the owner, 23/11), nor the bridge fight"
                + " FFA (the owner, 27/11), nor Fireball Lab (Abel, 6/12: « Fireball lab : enleve le mod »)");
        assertNull(settings.display("fireball-lab"), "Fireball Lab left the menus (Abel, 6/12)");
        assertNull(settings.display("bridge-fight"), "the bridge fight FFA left the Arenas (the owner, 27/11)");
        assertNull(settings.display("find-your-sensitivity"), "no Find Your Sensitivity in the menus (the owner, 22/11, 19h51)");
        assertNull(settings.display("block-aim"), "no Block aim in the menus (the owner, 28/11): Block Method 1v1 in its place");
        assertNull(settings.display("bow-training"), "no Bow training in the menus (the owner, 28/11)");
        assertEquals("entrainement", settings.display("block-method-1v1").category(), "Block Method 1v1 in the Practice, out of the Duels");
        for (String id : Arrays.asList("red-rover-sumo", "red-rover-block-edit", "red-rover-block-placement",
                "red-rover-top-bridge", "red-rover-top-bed-fight")) {
            GameMode rover = settings.catalog().get(id);
            assertEquals(1, rover.teams(), id + ": one team of three, a party of three joins it together");
            assertEquals(3, rover.playersPerTeam(), id);
            assertEquals("1v1v1", settings.display(id).format(), id + ", as the menus show it");
            assertFalse(rover.ranked(), id);
            assertEquals("duels", settings.display(id).category(), id);
            assertEquals("red-rover", settings.display(id).group(), id + ": the Red Rovers in one item of the Duels");
        }
        assertEquals("block-fight-1v1", settings.kitMode("red-rover-block-placement"),
                "the kit of the block placement, as each player arranged it");
        assertEquals("block-edit-duel", settings.kitMode("red-rover-block-edit"), "the kit of the block edit");
        assertEquals("red-rover-sumo", settings.kitMode("red-rover-sumo"), "the sumo's own (none: the hand)");
        assertEquals("top-bridge-1v1", settings.kitMode("red-rover-top-bridge"), "the kit of Top Bridge 1v1");
        assertEquals("top-bed-fight-1v1", settings.kitMode("red-rover-top-bed-fight"), "the kit of Top BedFight 1v1");
        GameMode lone = settings.catalog().get("top-bed-fight-1v2");
        assertEquals(1, lone.teams(), "Top BedFight 1v2: one team of three, split by the game (Abel, 29/11)");
        assertEquals(3, lone.playersPerTeam());
        assertEquals("1v2", settings.display("top-bed-fight-1v2").format());
        assertEquals("top-bed-fight-1v1", settings.kitMode("top-bed-fight-1v2"), "the kit of Top BedFight 1v1");
        GameMode blocks = settings.catalog().get("block-fight-1v2");
        assertEquals(1, blocks.teams(), "Block placement 1v2: one team of three, split by RagoPractice (Abel, 29/11)");
        assertEquals(3, blocks.playersPerTeam());
        assertEquals("1v2", settings.display("block-fight-1v2").format());
        assertEquals("block-fight-1v1", settings.kitMode("block-fight-1v2"), "the kit of the block placement 1v1");
        GameMode juggernaut = settings.catalog().get("juggernaut");
        assertEquals(1, juggernaut.teams(), "Juggernaut: one team of three, split by RagoPractice (Abel, 29/11)");
        assertEquals(3, juggernaut.playersPerTeam());
        assertEquals("block-placement", settings.display("juggernaut").group());
        assertEquals("block-fight-1v1", settings.kitMode("juggernaut"), "the kit of the block placement 1v1");
        assertEquals("fun", settings.display("fireball-knockback").category(), "the Fireball Fight of FUN PRACTICE");
        GameMode fireball = settings.catalog().get("fireball-knockback");
        assertEquals(1, fireball.teams(), "the Fireball Fight: three players each for themselves (the owner, 22/11, 19h55)");
        assertEquals(3, fireball.playersPerTeam());
        assertEquals("1v1v1", settings.display("fireball-knockback").format(), "as the menus show it");
        assertFalse(fireball.ranked());
        assertEquals("fun", settings.display("snowball-spleef").category());
        assertEquals(Material.SNOW_BALL, settings.display("snowball-spleef").icon());
        assertEquals("fun", settings.display("parkour-duel").category(), "the Parkour Duel of FUN PRACTICE");
        assertEquals(Material.FEATHER, settings.display("parkour-duel").icon());
        assertFalse(settings.catalog().get("parkour-duel").ranked());
        assertNull(settings.display("parkour-duel").kit(), "no kit: the empty hand");
        for (String id : Arrays.asList("ctf-bridge-1v1", "ctf-bridge-2v2")) {
            assertEquals("fun", settings.display(id).category(), id + ": Capture the Flag in FUN PRACTICE");
            assertEquals("ctf-bridge", settings.display(id).group(), id + ": its two sizes in one item");
            assertFalse(settings.catalog().get(id).ranked(), id);
            assertEquals("ctf-bridge-1v1", settings.kitMode(id), id + ": one kit, the one of The Bridge");
        }
        assertEquals(2, settings.catalog().get("ctf-bridge-2v2").playersPerTeam());
        for (String id : Arrays.asList("ctf-castle-2v2", "ctf-castle-4v4")) {
            assertEquals("fun", settings.display(id).category(), id + ": the castles in FUN PRACTICE too");
            assertEquals("ctf-castle", settings.display(id).group(), id + ": its two sizes in one item");
            assertFalse(settings.catalog().get(id).ranked(), id);
            assertEquals(2, settings.catalog().get(id).teams(), id + ": castle against castle");
        }
        assertEquals(2, settings.catalog().get("ctf-castle-2v2").playersPerTeam());
        assertEquals(4, settings.catalog().get("ctf-castle-4v4").playersPerTeam());
        // 2012 Bedwars in the place of 2017 Bedwars (the owner, 27/11): 4v4, with or without the diamonds and emeralds
        for (String id : Arrays.asList("fast-bedwars-1v1", "fast-bedwars-2v2")) {
            assertTrue(settings.display(id).hidden(), id + ": 2017 Bedwars left the menus, kept hidden for the bots of the CI");
        }
        // and in 1v1 and 2v2 too (the owner, 28/11, evening)
        String[] versions = {"bedwars-2012-1v1", "bedwars-2012-2v2", "bedwars-2012", "bedwars-2012-classique"};
        int[] sizes = {1, 2, 4, 4};
        for (int i = 0; i < versions.length; i++) {
            String id = versions[i];
            assertEquals("fun", settings.display(id).category(), id + ": in FUN PRACTICE");
            assertEquals("bedwars-2012", settings.display(id).group(), id + ": its versions in one item");
            assertFalse(settings.catalog().get(id).ranked(), id);
            assertEquals(2, settings.catalog().get(id).teams(), id + ": two great bases");
            assertEquals(sizes[i], settings.catalog().get(id).playersPerTeam(), id);
        }
        assertEquals(Arrays.asList(versions), displayIds(settings.modesOfGroup("bedwars-2012")));
        assertEquals("skyrise", settings.display("skyrise-resources-1v1").group(), "beside Sky Rise");
        assertFalse(settings.catalog().get("top-bridge-1v1").ranked(), "Top Bridge: no ELO");
        assertEquals("2v2", settings.catalog().get("top-bridge-2v2").format());
        assertTrue(LobbySettings.load(withModeNpcs()).npc("ffa").modeIds().contains("top-bridge-1v1"));

        GameMode ranked = settings.catalog().get("ranked-1v1");
        assertTrue(ranked.ranked());
        assertEquals("1v1", ranked.format());
        assertTrue(settings.catalog().get("ranked-2v2").ranked());
        assertEquals("2v2", settings.catalog().get("ranked-2v2").format());
        assertEquals("solo", settings.catalog().get("clutch").format());
        assertEquals("2v2", settings.catalog().get("block-fight-2v2").format());
        assertFalse(settings.catalog().get("sumo").ranked());
        assertEquals(Material.BED, settings.display("ranked-1v1").icon());
        assertEquals(Material.FIREBALL, settings.display("fireball").icon());
        assertEquals("ranked-1v1", settings.modes().get(0).mode().id(), "the order of config.yml");
        assertTrue(settings.title().length() <= 32);
        assertEquals(500, settings.window().width(3_600_000));
    }

    @Test
    void oneGameKeepsOneItemInAllItsModes() throws Exception {
        // the owner's ask of 22/11: a game played in several modes (FFA, duel, practice, ranked,
        // Red Rover) shows the same item everywhere, so that players find it again
        LobbySettings settings = LobbySettings.load(bundledConfig());
        String[][] games = {
            {"ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4"},
            {"bed-fight-1v1", "bed-fight-2v2", "bed-fight-1v2", "ranked-bed-fight-1v1"},
            {"top-bridge-1v1", "top-bridge-2v2", "top-bridge-ffa", "ranked-top-bridge-1v1", "red-rover-top-bridge",
                "top-bridge-rotation-2v2"},
            {"bridge-fight-1v1", "bridge-fight-2v2"},
            {"block-fight-1v1", "block-fight-2v2", "block-fight-1v2", "block-fight-rotation-2v2", "block-fight-arena",
                "ranked-block-fight-1v1", "red-rover-block-placement"},
            {"lobby-fight-ffa", "lobby-fight-1v1"},
            {"sumo", "ranked-sumo", "red-rover-sumo", "event-sumo"},
            {"boxing", "ranked-boxing"},
            {"block-edit", "block-edit-duel", "red-rover-block-edit"},
            {"fireball", "fireball-knockback", "fireball-knockback-1v1", "fireball-knockback-1v1v1v1", "fireball-knockback-2v2",
                "fireball-knockback-3v3"},
            // not Block clutch and its top fight any more: the top fight is a red wool again (the owner, 1/12)
            {"bow-duel", "bow-practice"},
        };
        for (String[] game : games) {
            Material first = settings.display(game[0]).icon();
            short data = settings.display(game[0]).iconData();
            for (String id : game) {
                assertEquals(first, settings.display(id).icon(), id + ": the item of " + game[0]);
                assertEquals(data, settings.display(id).iconData(), id + ": the colour of the item of " + game[0]);
            }
        }
        assertEquals(Material.BED, settings.group("ranked").icon(), "the group of Ranked Bedwars too");
        assertEquals(Material.ENDER_PEARL, settings.display("lobby-fight-ffa").icon(), "Lobby Fight: the pearl of its kit");
        assertEquals(Material.BOW, settings.display("bow-duel").icon());
        // the owner's list of 29/11 (« Changer les item des menu pour les mods »): the aim trainer leaves the bow
        assertEquals(Material.DIAMOND_SWORD, settings.display("aim-trainer").icon(), "Aim trainer: a diamond sword");
        assertEquals(Material.DIAMOND_SWORD, settings.display("ffa").icon(), "FFA Ranked Bedwars: a diamond sword");
        assertEquals(Material.GOLD_PICKAXE, settings.display("block-in").icon(), "Block in: a golden pickaxe...");
        assertTrue(settings.display("block-in").shining(), "...enchanted");
        assertFalse(settings.display("fast-defense").shining(), "the others do not shine");
        assertEquals(Material.STAINED_GLASS, settings.display("fast-defense").icon(), "Fast defense: red stained glass");
        assertEquals(14, settings.display("fast-defense").iconData());
        assertEquals(Material.PISTON_BASE, settings.display("extend-practice").icon(), "Extend practice: a piston");
        assertEquals(Material.REDSTONE, settings.display("block-pattern-practice").icon(), "Block Pattern Practice: redstone");
        assertEquals(Material.WATCH, settings.display("bridge-chrono").icon(), "Timed bridge: a clock");
        assertEquals(Material.BRICK, settings.display("block-method-1v1").icon(), "Block Method 1v1: bricks");
    }

    @Test
    void groupsTheBundledModesByCategory() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        assertEquals(9, settings.categories().size());
        assertEquals("entrainement", settings.categories().get(0).id(), "left to right: the practice on the left");
        assertEquals("ranked", settings.categories().get(1).id());
        assertEquals("duels", settings.categories().get(2).id(), "the duels");
        assertEquals(Material.IRON_SWORD, settings.categories().get(2).icon());
        assertEquals("arenes", settings.categories().get(3).id(), "the arenas on the right");
        assertEquals("§c§lArenas", settings.categories().get(3).name());
        assertEquals(Material.WOOL, settings.categories().get(3).icon(), "a red wool (the owner, 27/11)");
        assertEquals(14, settings.categories().get(3).iconData());
        assertEquals("fun", settings.categories().get(4).id(), "FUN PRACTICE (plan 6.1), after the arenas");
        assertEquals("§d§lFun Practice", settings.categories().get(4).name());
        assertEquals("trois-joueurs", settings.categories().get(5).id(), "3 Players (plan 6.6): in the compass only");
        assertEquals("un-contre-trois", settings.categories().get(6).id(), "1v3 next to it (Abel, 8/12)");
        assertEquals("§3§l1v3", settings.categories().get(6).name());
        // plan 3.7: the Solo categories, then Double (in place of Party: Abel, 29/11) and Ranked, in the top row
        assertEquals("double", settings.categories().get(7).id(), "Double, after the Solo categories");
        assertEquals("§9§lDouble", settings.categories().get(7).name());
        assertFalse(settings.categories().get(7).party(), "no more category of the parties: a party queues from any menu");
        assertFalse(settings.categories().get(4).stats(), "FUN PRACTICE out of the stats (Abel, 29/11)");
        assertTrue(settings.categories().get(2).stats(), "the Duels in the stats");
        assertEquals("classe", settings.categories().get(8).id(), "Ranked, last");
        assertEquals("§6§lRanked", settings.categories().get(8).name());
        assertFalse(settings.categories().get(8).party());
        // Four ways to play: train alone, the RBW modes (not all ranked: no bed on it), duel, the arenas.
        assertEquals("§6§lBedwars Modes", settings.categories().get(1).name(), "RBW Modes before (the owner, 23/11)");
        assertEquals(Material.BED, settings.categories().get(1).icon());
        for (ModeCategory category : settings.categories()) {
            assertTrue(category.slogan() != null && category.slogan().startsWith(category.name().substring(0, 2)),
                    category.id() + " has its slogan, in the colour of its name");
            assertTrue(category.slogan().contains("§7"), "the rest in grey");
        }
        assertTrue(settings.welcome(), "the welcome is on by default");
        assertEquals("bed-fight-1v1", settings.modesIn("duels").get(0).mode().id(), "the bed fight first");
        for (String duel : Arrays.asList("bed-fight-1v1", "bed-fight-2v2", "top-bridge-1v1", "top-bridge-2v2", "bridge-fight-1v1",
                "bridge-fight-2v2", "block-fight-1v1", "block-fight-2v2", "sumo")) {
            assertEquals("duels", settings.display(duel).category(), duel + ": in the Duels NPC and compass");
        }
        for (String arena : Arrays.asList("top-bridge-ffa", "ffa", "ffa-low-mid-artemis", "lobby-fight-ffa", "free-ffa", "block-fight-arena")) {
            assertEquals("arenes", settings.display(arena).category(), arena + ": no queue, in the Arenas");
            assertNull(settings.display(arena).group(), arena + ": one item each, side by side");
        }
        assertEquals(Arrays.asList("top-bridge-ffa", "ffa", "ffa-low-mid-artemis", "lobby-fight-ffa", "free-ffa", "block-fight-arena"),
                displayIds(settings.modesIn("arenes")), "the six arenas, nothing else: no bridge fight FFA (the owner, 27/11), Low Mid FFA"
                + " Artemis after the FFA (the owner, 29/11)");
        assertNull(settings.display("ffa-low-mid-artemis").kit(), "Low Mid FFA Artemis: no kit of its own...");
        assertEquals("ffa", settings.kitMode("ffa-low-mid-artemis"), "...the FFA's, as each player arranged it");
        assertEquals("§6Bedwars FFA: Artemis", settings.display("ffa-low-mid-artemis").mode().name(), "Low Mid FFA Artemis"
                + " before 8/12 (Abel: clearer names, a colour for each mode)");
        // Abel, 8/12: « Arena Free et Arena Blockplacement c'est la meme arena mais classique sans block et avec block »
        assertEquals("§aWarm-up Arena: Classic", settings.display("free-ffa").mode().name());
        assertEquals("§bWarm-up Arena: Blocks", settings.display("block-fight-arena").mode().name());
        assertEquals("§cBedwars FFA: Archway", settings.display("ffa").mode().name());
        assertEquals(Arrays.asList("top-bridge-ffa", "ffa", "ffa-low-mid-artemis", "lobby-fight-ffa", "free-ffa",
                "block-fight-arena"), idsOf(settings.entriesIn("arenes")), "the two maps of the Bedwars FFA side by side,"
                + " the Warm-up Arena classic and with blocks side by side (Abel, 8/12)");
        java.util.Set<String> colours = new java.util.HashSet<>();
        for (LobbySettings.Entry arena : settings.entriesIn("arenes")) {
            colours.add(arena.mode.mode().name().substring(0, 2));
        }
        assertEquals(6, colours.size(), "a colour for each mode of the Arenas (Abel, 8/12)");
        assertEquals("duels", settings.display("lobby-fight-1v1").category(), "Lobby Fight 1v1: a duel");
        assertNull(settings.display("lobby-fight-1v1").kit(), "no kit of its own: Lobby Fight FFA's");
        assertEquals("lobby-fight-ffa", settings.kitMode("lobby-fight-1v1"), "one kit for both Lobby Fights (kit-de:)");
        Kit lobbyFfa = settings.display("lobby-fight-ffa").kit();
        assertEquals(Material.STONE_SWORD, lobbyFfa.item(0).material(), "Lobby Fight: a sword");
        assertEquals(KitItem.parse("GOLDEN_APPLE 5"), lobbyFfa.item(1), "5 golden apples");
        assertEquals(KitItem.parse("FIREBALL 3"), lobbyFfa.item(2), "fireballs");
        assertEquals(KitItem.parse("ENDER_STONE 12"), lobbyFfa.item(3), "12 end stone");
        assertEquals(Material.WOOD_PICKAXE, lobbyFfa.item(4).material(), "a wooden pickaxe");
        assertEquals(Material.ENDER_PEARL, lobbyFfa.item(5).material(), "the pearl of the 1v1 of before");
        assertEquals(KitItem.parse("WOOL 64"), lobbyFfa.item(6), "its wool");
        assertEquals(KitItem.parse("WOOL 64"), lobbyFfa.item(7), "2 stacks");
        assertEquals(Material.SHEARS, lobbyFfa.item(8).material(), "and its shears");
        assertNull(lobbyFfa.item(9), "nothing more");
        for (String gone : Arrays.asList("kb-displace", "kb-displace-bot", "pearl-practice", "fireball-practice")) {
            assertNull(settings.display(gone), gone + ": out of the menus (the owner, 23/11)");
        }
        int total = 0;
        for (ModeCategory category : settings.categories()) {
            int count = settings.modesIn(category.id()).size();
            int items = settings.entriesIn(category.id()).size();
            if (category.party()) {
                assertEquals(0, count, "Party has no modes of its own: those of the viewer's party, at its size");
                continue;
            }
            assertTrue(count > 0 && items <= LobbySettings.MAX_MODES_PER_CATEGORY, category.id() + ": " + items);
            for (ModeDisplay display : settings.modes()) {
                // its own modes: those it shows too (aussi:) are of another category
                total += category.id().equals(display.category()) ? 1 : 0;
            }
        }
        assertEquals("ranked", settings.display("attack-defense-1v1").category(), "Attack and Defense: in the RBW modes");
        assertEquals("ranked", settings.display("clutch-scenario-1v2").category());
        for (int against = 1; against <= 4; against++) {
            // as Invis Practice and the Bed Break Simulator: 1v1 to 1v4 (the owner's choice, 22/11)
            GameMode clutch = settings.display("clutch-scenario-1v" + against).mode();
            assertEquals(against + 1, clutch.playersPerMatch(), clutch.id());
            assertEquals("clutch-scenario", settings.display(clutch.id()).group());
        }
        for (String gone : Arrays.asList("clutch-scenario-2v2", "clutch-scenario-3v3", "clutch-scenario-4v4")) {
            assertNull(settings.display(gone), gone + ": now 1v2 to 1v4");
        }
        assertEquals("ranked", settings.display("bed-break-simulator-1v3").category(), "the Bed Break Simulator: an RBW situation");
        assertEquals("bed-break", settings.display("bed-break-simulator-1v3").group(),
                "its sizes as one item, beside Attack and Defense");
        assertEquals("invis", settings.display("invis-practice-1v1").group());
        LobbySettings modeNpcs = LobbySettings.load(withModeNpcs());
        assertEquals(Arrays.asList("clutch-scenario-1v1", "clutch-scenario-1v2", "clutch-scenario-1v3",
                "clutch-scenario-1v4"), modeNpcs.npc("clutchscenario").modeIds(), "one NPC for Clutch Scenario");
        assertEquals(4, modeNpcs.entriesOf(modeNpcs.npc("clutchscenario").modeIds()).size(),
                "its only group: each size is an item of its menu");
        assertEquals(Arrays.asList("attack-defense-1v1", "attack-defense-2v2"), modeNpcs.npc("attackanddefense").modeIds(),
                "and one for Attack and Defense");
        assertEquals("clutch", modeNpcs.npc("clutchscenario").skin());
        assertEquals("attaque", modeNpcs.npc("attackanddefense").skin());
        assertEquals(settings.modes().size(), total, "every mode is in a category");
    }

    @Test
    void theSizesOfOneGameAreOneItemOfTheirCategory() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        List<LobbySettings.Entry> ranked = settings.entriesIn("classe");
        assertEquals("ranked", ranked.get(0).group.id(), "Ranked Bedwars first, in Ranked (plan 3.7)");
        assertEquals(Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4"),
                displayIds(settings.modesOfGroup("ranked")));
        assertEquals("1v1", settings.display("ranked-1v1").format(), "one Ranked Bedwars 1v1 (Abel, 3/12: the 1v1 RBW left)");
        assertEquals(Arrays.asList("top-bridge-1v1", "top-bridge-2v2", "top-bridge-rotation-2v2"),
                displayIds(settings.modesOfGroup("top-bridge")));
        assertEquals(Arrays.asList("block-fight-1v1", "block-fight-2v2", "block-fight-1v2", "juggernaut",
                "block-fight-rotation-2v2"), displayIds(settings.modesOfGroup("block-placement")),
                "the Rotation 2v2 with RagoBot last (Abel, 6/12: « Tout les mods avec Rago Bot met les a la fin »)");
        assertEquals(Collections.emptyList(), displayIds(settings.modesOfGroup("bridge-fight")),
                "the Bridge fight left the Duels (the owner, 29/11: \"Supprimer LE MOD BRIDGE FIGHT dans Duel\")");
        for (String hidden : Arrays.asList("bridge-fight-1v1", "bridge-fight-2v2")) {
            assertTrue(settings.display(hidden).hidden(), hidden + ": hidden from the selector, /duel and the NPCs");
        }
        assertNull(settings.display("ranked-bridge-fight-1v1"), "the ranked one left too (the owner, 29/11: \"Oui enleve le aussi\")");
        assertEquals(Arrays.asList(false, false), Arrays.asList(
                displayIds(KitEditor.withKits(settings.modes())).contains("bridge-fight-1v1"),
                displayIds(KitEditor.withKits(settings.modes())).contains("bridge-fight-2v2")),
                "no Bridge fight kit in the kit editor: nobody plays it");
        assertTrue(displayIds(KitEditor.withKits(settings.modes())).contains("invis-practice"), "hidden, but its kit played by others");
        assertEquals(Arrays.asList("bed-fight-1v1", "bed-fight-2v2", "bed-fight-1v2"),
                displayIds(settings.modesOfGroup("bed-fight")), "the 1v2 with them, its player alone with a better stuff");
        assertEquals(Arrays.asList("red-rover-sumo", "red-rover-block-edit", "red-rover-block-placement",
                "red-rover-top-bridge", "red-rover-top-bed-fight"), displayIds(settings.modesOfGroup("red-rover")),
                "the Red Rovers as one item of the Duels");
        assertEquals(Arrays.asList("top-bed-fight-1v1", "top-bed-fight-1v2"), displayIds(settings.modesOfGroup("top-bed-fight")),
                "Top BedFight in 1v1 or 1v2 (Abel, 29/11)");
        List<LobbySettings.Entry> duels = settings.entriesIn("duels");
        assertEquals("top-bridge", duels.get(0).group.id(), "the duels: 1v1 or 2v2 in one item each; the most played first"
                + " (Abel, 4/12: « en premier tu mes les plus populaire les plus joueur et les mods type top bridhe top bedfght »)");
        assertEquals("top-bed-fight", duels.get(1).group.id(), "Top BedFight next, in 1v1 or 1v2");
        assertEquals("bed-fight", duels.get(2).group.id());
        assertEquals(Arrays.asList("rising-void", "emerald-rush"), idsOf(duels.subList(duels.size() - 17, duels.size() - 15)),
                "the modes of 2/12 last (Abel, 4/12), then those of 5/12, then Tower Fast, Fireball Royale, the Battle"
                + " Royale, Bed Hunt, Bridge Race and Rail Rush (12/12), then Breach (16/12), then Pick & Ban Bed Fight,"
                + " then Sky Claim, then Living Bed, then Chained, then Sky Heist, then Bot Lanes");
        // Swap Bed fight 1v3 in the category 1v3 (Abel, 8/12: « Décaler dans la catégorie 1v3 »), one item: in 1v3
        // only (Abel, 2/12: "met le en mod 1v3 uniquement")
        assertEquals("un-contre-trois", settings.display("swap-bed-fight-1v3").category());
        assertNull(settings.group("swap-bed-fight"), "no group for one mode");
        assertNull(settings.display("swap-bed-fight-2v2"));
        assertNull(settings.display("swap-bed-fight-3v3"));
        assertEquals(Material.WATCH, settings.display("swap-bed-fight-1v3").icon(), "a clock: the swap every 20 seconds");
        assertEquals("1v3", settings.display("swap-bed-fight-1v3").format(), "one team of 4, split by the game");
        assertEquals("bed-fight-1v1", settings.kitMode("swap-bed-fight-1v3"), "the kit of the bed fight");
        // out of the menus (Abel, 8/12): Bed fight Handicap, Eco Rounds, Battle Rush+, MLG Rush+, Pillar Race, Bed Wars
        // Challenges, RBW Scenarios; their modes stay, hidden, for their stats and records
        for (String gone : RETIRED_8_12) {
            assertTrue(settings.display(gone).hidden(), gone + " out of the menus (Abel, 8/12)");
        }
        for (String group : Arrays.asList("handicap-bed-fight", "eco-rounds", "battle-rush", "mlg-rush", "bedwars-challenges")) {
            assertTrue(settings.modesOfGroup(group).isEmpty(), group + ": no mode left in its item");
        }
        for (String handicap : Arrays.asList("handicap-bed-fight-1v1", "handicap-bed-fight-2v2", "handicap-draft-bed-fight-1v1")) {
            assertEquals("bed-fight-1v1", settings.kitMode(handicap), handicap + ": the kit of the bed fight");
        }
        assertEquals("bed-fight-1v1", settings.kitMode("block-method-1v1"), "the kit of the bed fight");
        assertEquals("rising-void", duels.get(11).group.id(), "Rising Void after them (Abel, 2/12)");
        assertEquals(Arrays.asList("rising-void-1v1", "rising-void-2v2", "rising-void-1v1v1v1"),
                displayIds(settings.modesOfGroup("rising-void")), "Rising Void in 1v1, 2v2 and 1v1v1v1");
        assertEquals(Material.EYE_OF_ENDER, settings.group("rising-void").icon(), "an eye of ender: the void");
        assertEquals("1v1v1v1", settings.display("rising-void-1v1v1v1").format(), "four teams of one");
        assertEquals("emerald-rush", duels.get(12).group.id(), "Emerald Rush+ after them (Abel, 2/12)");
        assertEquals(Arrays.asList("emerald-rush-1v1", "emerald-rush-2v2", "emerald-rush-3v3"),
                displayIds(settings.modesOfGroup("emerald-rush")), "Emerald Rush+ in 1v1, 2v2 and 3v3");
        assertEquals(Material.EMERALD, settings.group("emerald-rush").icon(), "an emerald");
        assertEquals("battle-rush-1v1", settings.kitMode("battle-rush-2v2"), "one kit for both sizes");
        assertEquals("mlg-rush-1v1", settings.kitMode("mlg-rush-2v2"), "one kit for both sizes");
        assertEquals("rbw-roles", duels.get(13).group.id(), "RBW Roles after it (the analysis of 5/12)");
        assertEquals(Arrays.asList("rbw-roles-2v2", "rbw-roles-4v4"), displayIds(settings.modesOfGroup("rbw-roles")),
                "RBW Roles in 2v2 and 4v4");
        assertEquals(Material.NAME_TAG, settings.group("rbw-roles").icon(), "a name tag: the role of each player");
        for (String roles : Arrays.asList("rbw-roles-2v2", "rbw-roles-4v4")) {
            assertEquals("bed-fight-1v1", settings.kitMode(roles), roles + ": the kit of the bed fight");
            assertEquals(2, settings.display(roles).mode().teams(), roles);
        }
        assertEquals(4, settings.display("rbw-roles-4v4").mode().playersPerTeam(), "a role for each of the four");
        assertEquals("rush-to-mid", duels.get(14).group.id(), "Rush to Mid last (the analysis of 5/12)");
        assertEquals(Arrays.asList("rush-to-mid-1v1", "rush-to-mid-2v2"), displayIds(settings.modesOfGroup("rush-to-mid")),
                "Rush to Mid in 1v1 and 2v2");
        assertEquals(Material.DIAMOND_BLOCK, settings.group("rush-to-mid").icon(), "a block of diamond: its icon kept");
        for (String size : Arrays.asList("1v1", "2v2")) {
            String rush = "rush-to-mid-" + size;
            assertEquals("bed-fight-1v1", settings.kitMode(rush), rush + ": the kit of the bed fight");
            GameMode mode = settings.display(rush).mode();
            assertFalse(mode.ranked(), rush + ": no ELO");
            assertEquals(2, mode.teams(), rush);
            assertEquals(size.equals("1v1") ? 1 : 2, mode.playersPerTeam(), rush);
        }
        assertEquals("tower-fast", duels.get(15).group.id(), "Tower Fast last (Abel, 12/12)");
        assertEquals(Arrays.asList("tower-fast-1v1", "tower-fast-2v2"), displayIds(settings.modesOfGroup("tower-fast")),
                "Tower Fast in 1v1 and 2v2 (Abel: « jouable en 1v1 et double »)");
        assertEquals(Material.BRICK, settings.group("tower-fast").icon(), "a block of bricks: the blocks of the kit");
        Kit tower = settings.display("tower-fast-1v1").kit();
        assertEquals(KitItem.parse("STONE_SWORD"), tower.item(0), "the kit of TowerFast: a stone sword");
        assertEquals(KitItem.parse("GOLDEN_APPLE 4"), tower.item(1), "4 golden apples");
        assertEquals(KitItem.parse("BRICK 64"), tower.item(2), "64 bricks");
        assertEquals(KitItem.parse("IRON_PICKAXE"), tower.item(3), "an iron pickaxe");
        assertNull(tower.item(4), "nothing more");
        for (String size : Arrays.asList("1v1", "2v2")) {
            String fast = "tower-fast-" + size;
            assertEquals("tower-fast-1v1", settings.kitMode(fast), fast + ": one kit for both sizes");
            GameMode mode = settings.display(fast).mode();
            assertFalse(mode.ranked(), fast + ": no ELO for now");
            assertEquals(2, mode.teams(), fast);
            assertEquals(size.equals("1v1") ? 1 : 2, mode.playersPerTeam(), fast);
        }
        assertEquals("fireball-royale", duels.get(16).group.id(), "Fireball Royale after it (Abel, 12/12)");
        assertEquals(Arrays.asList("fireball-royale-1v1", "fireball-royale-2v2", "fireball-royale-1v1v1v1", "fireball-royale-8"),
                displayIds(settings.modesOfGroup("fireball-royale")), "Fireball Royale in 1v1, 2v2, 1v1v1v1 and with 8 players");
        assertEquals(Material.BLAZE_POWDER, settings.group("fireball-royale").icon(), "blaze powder: not the fireball of the"
                + " Fireball fight");
        int[][] royales = {{2, 1}, {2, 2}, {4, 1}, {8, 1}};
        String[] royaleIds = {"fireball-royale-1v1", "fireball-royale-2v2", "fireball-royale-1v1v1v1", "fireball-royale-8"};
        for (int i = 0; i < royaleIds.length; i++) {
            GameMode mode = settings.display(royaleIds[i]).mode();
            assertFalse(mode.ranked(), royaleIds[i] + ": no ELO for now");
            assertEquals(royales[i][0], mode.teams(), royaleIds[i]);
            assertEquals(royales[i][1], mode.playersPerTeam(), royaleIds[i]);
            assertNull(settings.display(royaleIds[i]).kit(), royaleIds[i] + ": no kit of its own");
            assertEquals("bed-fight-1v1", settings.display(royaleIds[i]).kitFrom(), royaleIds[i] + ": the kit of Bed Fight (14/12)");
            assertEquals("bed-fight-1v1", settings.kitMode(royaleIds[i]), royaleIds[i] + ": as each player arranged it");
        }
        assertEquals("1v1v1v1", settings.display("fireball-royale-1v1v1v1").format(), "four players each for themselves");
        assertEquals("8 players", settings.display("fireball-royale-8").format(), "eight players each for themselves");
        assertEquals("battle-royale", duels.get(17).group.id(), "the Battle Royale after it (Abel, 12/12)");
        assertEquals(Arrays.asList("battle-royale-solo", "battle-royale-duo"), displayIds(settings.modesOfGroup("battle-royale")),
                "the Battle Royale alone or two by two");
        assertEquals(Material.FEATHER, settings.group("battle-royale").icon(), "a feather: the glide down from the sky");
        String[] battleIds = {"battle-royale-solo", "battle-royale-duo"};
        for (int i = 0; i < battleIds.length; i++) {
            GameMode mode = settings.display(battleIds[i]).mode();
            assertFalse(mode.ranked(), battleIds[i] + ": no ELO");
            assertEquals(1, mode.teams(), battleIds[i] + ": one team here, the game puts each in a colour of its own");
            assertEquals(i + 1, mode.playersPerTeam(), battleIds[i]);
            assertNull(settings.display(battleIds[i]).kit(), battleIds[i] + ": the game gives its kit");
        }
        assertEquals("Solo", settings.display("battle-royale-solo").format());
        assertEquals("Duo", settings.display("battle-royale-duo").format());
        // Bed Hunt (Abel, 12/12: « on doit cache notre lit dans la map »), last: in 1v1 and 2v2, the game gives its kit
        assertEquals("bed-hunt", duels.get(18).group.id(), "Bed Hunt after it (Abel, 12/12)");
        assertEquals(Arrays.asList("bed-hunt-1v1", "bed-hunt-2v2"), displayIds(settings.modesOfGroup("bed-hunt")));
        assertEquals(Material.SAPLING, settings.group("bed-hunt").icon(), "a sapling: the wild valley the beds hide in");
        for (String size : Arrays.asList("1v1", "2v2")) {
            String hunt = "bed-hunt-" + size;
            GameMode mode = settings.display(hunt).mode();
            assertFalse(mode.ranked(), hunt + ": no ELO for now");
            assertEquals(2, mode.teams(), hunt);
            assertEquals(size.equals("1v1") ? 1 : 2, mode.playersPerTeam(), hunt);
            assertNull(settings.display(hunt).kit(), hunt + ": the game gives its kit");
        }
        // Bridge Race (Abel, 12/12: « Bridge Race pas mal avec vie limité »), last: one mode, so no group
        assertNull(duels.get(19).group, "Bridge Race after it (Abel, 12/12), one mode on its own");
        ModeDisplay race = duels.get(19).mode;
        assertEquals("bridge-race", race.mode().id());
        assertEquals(Material.GOLD_BLOCK, race.icon(), "a gold block: the Summit the race ends on");
        assertFalse(race.mode().ranked(), "no ELO");
        assertEquals(1, race.mode().teams(), "one team here, the game puts each in a colour of its own");
        assertEquals(1, race.mode().playersPerTeam(), "each for themselves");
        assertEquals("Solo", race.format());
        assertNull(race.kit(), "the game gives its kit");
        // Rail Rush (Abel, 12/12: « Rail Rush pas mal : a condition de créé une map unique »), last: in 2v2 and 4v4
        assertEquals("rail-rush", duels.get(20).group.id(), "Rail Rush after it (Abel, 12/12)");
        assertEquals(Arrays.asList("rail-rush-2v2", "rail-rush-4v4"), displayIds(settings.modesOfGroup("rail-rush")));
        assertEquals(Material.RAILS, settings.group("rail-rush").icon(), "rails: the track each team lays");
        Kit rails = settings.display("rail-rush-2v2").kit();
        assertEquals(KitItem.parse("WOOD_SWORD"), rails.item(0), "the kit of Rail Rush: a wooden sword");
        assertEquals(KitItem.parse("WOOD_PICKAXE"), rails.item(1), "a wooden pickaxe to break the enemy rails");
        assertEquals(KitItem.parse("SHEARS"), rails.item(2), "shears for the wool");
        assertEquals(KitItem.parse("RAILS 32"), rails.item(3), "32 rails");
        assertEquals(KitItem.parse("WOOL 64"), rails.item(4), "64 wool");
        assertNull(rails.item(5), "nothing more");
        for (String size : Arrays.asList("2v2", "4v4")) {
            String rush = "rail-rush-" + size;
            assertEquals("rail-rush-2v2", settings.kitMode(rush), rush + ": one kit for both sizes");
            GameMode mode = settings.display(rush).mode();
            assertFalse(mode.ranked(), rush + ": no ELO for now");
            assertEquals(2, mode.teams(), rush);
            assertEquals(size.equals("2v2") ? 2 : 4, mode.playersPerTeam(), rush);
            assertEquals(Material.RAILS, settings.display(rush).icon(), rush);
        }
        // Breach (Abel, 16/12: « Pousse les mods loins »), after Rail Rush: in 2v2, 3v3 and 4v4, the kit of Bed Fight
        assertEquals("breach", duels.get(21).group.id(), "Breach after Rail Rush (16/12)");
        assertEquals(Arrays.asList("breach-2v2", "breach-3v3", "breach-4v4"), displayIds(settings.modesOfGroup("breach")));
        assertEquals(Material.NETHER_STAR, settings.group("breach").icon(), "a Nether Star: the charge the attackers carry");
        for (String size : Arrays.asList("2v2", "3v3", "4v4")) {
            String breach = "breach-" + size;
            assertEquals("bed-fight-1v1", settings.kitMode(breach), breach + ": the kit of Bed Fight, as each arranged it");
            GameMode mode = settings.display(breach).mode();
            assertFalse(mode.ranked(), breach + ": no ELO for now");
            assertEquals(2, mode.teams(), breach + ": the attackers and the defenders");
            assertEquals(size.charAt(0) - '0', mode.playersPerTeam(), breach);
            assertEquals("duels", settings.display(breach).category(), breach);
            assertEquals(Material.NETHER_STAR, settings.display(breach).icon(), breach);
        }
        // Pick & Ban Bed Fight (the vault's list of modes, item 7), after Breach: in 1v1 and 2v2, the kit of Bed Fight
        assertEquals("pick-ban", duels.get(22).group.id(), "Pick & Ban Bed Fight after Breach");
        assertEquals(Arrays.asList("pick-ban-bed-fight-1v1", "pick-ban-bed-fight-2v2"), displayIds(settings.modesOfGroup("pick-ban")));
        assertEquals(Material.BOOK_AND_QUILL, settings.group("pick-ban").icon(), "a book and quill: the draft");
        for (String size : Arrays.asList("1v1", "2v2")) {
            String pick = "pick-ban-bed-fight-" + size;
            GameMode mode = settings.display(pick).mode();
            assertFalse(mode.ranked(), pick + ": no ELO for now");
            assertEquals(2, mode.teams(), pick);
            assertEquals(size.equals("1v1") ? 1 : 2, mode.playersPerTeam(), pick);
            assertNull(settings.display(pick).kit(), pick + ": no kit of its own");
            assertEquals("bed-fight-1v1", settings.display(pick).kitFrom(), pick + ": the kit of Bed Fight");
            assertEquals("bed-fight-1v1", settings.kitMode(pick), pick + ": as each player arranged it");
            assertEquals("duels", settings.display(pick).category(), pick);
        }
        // Sky Claim (Abel's list of new modes, item 2: « le pont, c'est le score »), after Pick & Ban Bed Fight: in 2v2 and 4v4
        assertEquals("sky-claim", duels.get(23).group.id(), "Sky Claim after Pick & Ban Bed Fight");
        assertEquals(Arrays.asList("sky-claim-2v2", "sky-claim-4v4"), displayIds(settings.modesOfGroup("sky-claim")));
        assertEquals(Material.WOOL, settings.group("sky-claim").icon(), "wool: what the teams cover the void with");
        Kit claim = settings.display("sky-claim-2v2").kit();
        assertEquals(KitItem.parse("WOOD_SWORD"), claim.item(0), "the kit of Sky Claim: a wooden sword");
        assertEquals(KitItem.parse("SHEARS"), claim.item(1), "shears to erase the enemy wool");
        assertEquals(KitItem.parse("WOOL 64"), claim.item(2), "64 wool");
        assertEquals(KitItem.parse("FIREBALL 2"), claim.item(3), "two fireballs");
        assertEquals(KitItem.parse("TNT"), claim.item(4), "a TNT");
        assertNull(claim.item(5), "nothing more");
        for (String size : Arrays.asList("2v2", "4v4")) {
            String sky = "sky-claim-" + size;
            assertEquals("sky-claim-2v2", settings.kitMode(sky), sky + ": one kit for both sizes");
            GameMode mode = settings.display(sky).mode();
            assertFalse(mode.ranked(), sky + ": no ELO for now");
            assertEquals(2, mode.teams(), sky);
            assertEquals(size.equals("2v2") ? 2 : 4, mode.playersPerTeam(), sky);
            assertEquals(Material.WOOL, settings.display(sky).icon(), sky);
            assertEquals(3, settings.display(sky).iconData(), sky + ": light blue wool, the sky");
        }
        // Living Bed (the third of Abel's list of new modes), after Sky Claim: in 3v3 and 4v4, the game gives the kit of Bed Wars
        assertEquals("living-bed", duels.get(24).group.id(), "Living Bed after Sky Claim");
        assertEquals(Arrays.asList("living-bed-3v3", "living-bed-4v4"), displayIds(settings.modesOfGroup("living-bed")));
        assertEquals(Material.GOLD_HELMET, settings.group("living-bed").icon(), "a gold helmet: the Captain's crown");
        for (String size : Arrays.asList("3v3", "4v4")) {
            String living = "living-bed-" + size;
            GameMode mode = settings.display(living).mode();
            assertFalse(mode.ranked(), living + ": no ELO for now");
            assertEquals(2, mode.teams(), living);
            assertEquals(size.equals("3v3") ? 3 : 4, mode.playersPerTeam(), living);
            assertNull(settings.display(living).kit(), living + ": the game gives its kit");
            assertEquals("duels", settings.display(living).category(), living);
        }
        // Chained (Abel's list of modes, 10: Bed fight with each team tied together), last: in 2v2 and 3v3
        assertEquals("chained", duels.get(25).group.id(), "Chained after Living Bed");
        assertEquals(Arrays.asList("chained-2v2", "chained-3v3"), displayIds(settings.modesOfGroup("chained")));
        assertEquals(Material.LEASH, settings.group("chained").icon(), "a lead: the chain that ties each team");
        for (String size : Arrays.asList("2v2", "3v3")) {
            String chained = "chained-" + size;
            assertNull(settings.display(chained).kit(), chained + ": no kit of its own");
            assertEquals("bed-fight-1v1", settings.display(chained).kitFrom(), chained + ": the kit of Bed fight");
            GameMode mode = settings.display(chained).mode();
            assertFalse(mode.ranked(), chained + ": no ELO for now");
            assertEquals(2, mode.teams(), chained);
            assertEquals(size.equals("2v2") ? 2 : 3, mode.playersPerTeam(), chained);
            assertEquals(Material.LEASH, settings.display(chained).icon(), chained);
        }
        // Sky Heist (Abel's list of modes, 4: an extraction raid, 8 to 16 players, solo or duo), last
        assertEquals("sky-heist", duels.get(26).group.id(), "Sky Heist after Chained");
        assertEquals(Arrays.asList("sky-heist-solo", "sky-heist-duo"), displayIds(settings.modesOfGroup("sky-heist")),
                "alone or two by two");
        assertEquals(Material.BEACON, settings.group("sky-heist").icon(), "a beacon: the way out of the raid");
        String[] heistIds = {"sky-heist-solo", "sky-heist-duo"};
        for (int i = 0; i < heistIds.length; i++) {
            GameMode mode = settings.display(heistIds[i]).mode();
            assertFalse(mode.ranked(), heistIds[i] + ": no ELO, a board of the season's hauls");
            assertEquals(1, mode.teams(), heistIds[i] + ": one team here, the game puts each in a colour of its own");
            assertEquals(i + 1, mode.playersPerTeam(), heistIds[i]);
            assertNull(settings.display(heistIds[i]).kit(), heistIds[i] + ": the game gives its kit");
            assertEquals("duels", settings.display(heistIds[i]).category(), heistIds[i]);
            assertEquals(Material.BEACON, settings.display(heistIds[i]).icon(), heistIds[i]);
        }
        assertEquals("Solo", settings.display("sky-heist-solo").format());
        assertEquals("Duo", settings.display("sky-heist-duo").format());
        // Protect Our Base (Abel, 21/12: Bed Wars where each team defends a Core): in the Bedwars Modes, the Duels
        // being full (28 items), 1v1 to 4v4, the game gives the kit of Bed Wars
        assertTrue(idsOf(settings.entriesIn("ranked")).contains("protect-our-base"), "a game of Bed Wars: the Bedwars Modes");
        assertFalse(idsOf(duels).contains("protect-our-base"), "not in the Duels, full");
        assertEquals(Arrays.asList("protect-our-base-1v1", "protect-our-base-2v2", "protect-our-base-3v3",
                "protect-our-base-4v4"), displayIds(settings.modesOfGroup("protect-our-base")));
        assertEquals(Material.IRON_BLOCK, settings.group("protect-our-base").icon(), "a block of iron: the fortifications");
        for (int size = 1; size <= 4; size++) {
            String base = "protect-our-base-" + size + "v" + size;
            GameMode mode = settings.display(base).mode();
            assertFalse(mode.ranked(), base + ": no ELO for now");
            assertEquals(2, mode.teams(), base);
            assertEquals(size, mode.playersPerTeam(), base);
            assertNull(settings.display(base).kit(), base + ": the game gives its kit");
            assertNull(settings.display(base).kitFrom(), base + ": the game gives its kit");
            assertEquals("ranked", settings.display(base).category(), base);
            assertEquals(Material.IRON_BLOCK, settings.display(base).icon(), base);
        }
        // Bot Lanes (Abel's list of modes, 8: Bed Wars as a MOBA), a RagoBot mode, last: in 2v2 and 3v3, the game
        // gives the kit of Bed Wars
        assertEquals("bot-lanes", duels.get(27).group.id(), "Bot Lanes after Sky Heist, last as each RagoBot mode");
        assertEquals(duels.size() - 1, 27);
        assertEquals(Arrays.asList("bot-lanes-2v2", "bot-lanes-3v3"), displayIds(settings.modesOfGroup("bot-lanes")));
        assertEquals(Material.SKULL_ITEM, settings.group("bot-lanes").icon(), "a head: the RagoBots of each team");
        assertEquals(3, settings.group("bot-lanes").iconData(), "a player's head: a RagoBot is a player");
        for (String size : Arrays.asList("2v2", "3v3")) {
            String lanes = "bot-lanes-" + size;
            GameMode mode = settings.display(lanes).mode();
            assertFalse(mode.ranked(), lanes + ": no ELO for now");
            assertEquals(2, mode.teams(), lanes);
            assertEquals(size.equals("2v2") ? 2 : 3, mode.playersPerTeam(), lanes);
            assertNull(settings.display(lanes).kit(), lanes + ": the game gives its kit");
            assertNull(settings.display(lanes).kitFrom(), lanes + ": the game gives its kit");
            assertEquals("duels", settings.display(lanes).category(), lanes);
            assertEquals(Material.SKULL_ITEM, settings.display(lanes).icon(), lanes);
        }
        // Bed Wars Challenges (the analysis of 5/12) left the Bedwars Modes (Abel, 8/12)
        List<LobbySettings.Entry> bedwarsModes = settings.entriesIn("ranked");
        assertFalse(idsOf(bedwarsModes).contains("bedwars-challenges"));
        // the order of Abel (4/12): the most played first, the modes of 27/11 and after last (ordre: of the category)
        assertEquals(Arrays.asList("top-bridge", "top-bed-fight", "bed-fight", "block-placement", "sumo", "boxing", "red-rover",
                "lobby-fight-1v1", "block-edit-duel", "fireball", "bow-duel", "rising-void", "emerald-rush", "rbw-roles",
                "rush-to-mid", "tower-fast", "fireball-royale", "battle-royale", "bed-hunt", "bridge-race", "rail-rush",
                "breach", "pick-ban", "sky-claim", "living-bed", "chained", "sky-heist",
                "bot-lanes"), idsOf(duels), "no Bridge fight any more (the owner, 29/11); Abel, 8/12: Swap Bed fight 1v3"
                + " in the category 1v3, five modes out of the menus; Tower Fast, then Fireball Royale, then the Battle Royale,"
                + " then Bed Hunt, then Bridge Race, then Rail Rush (Abel, 12/12), then Breach (16/12), then Pick & Ban Bed"
                + " Fight, then Sky Claim, then Living Bed, then Chained, then Sky Heist, then Bot Lanes last");
        List<LobbySettings.Entry> practice = settings.entriesIn("entrainement");
        assertEquals("clutch", practice.get(0).group.id(), "Block clutch first in the Practice (the owner, 27/11)");
        assertEquals(Material.SANDSTONE, settings.group("clutch").icon(), "Block clutch: a sandstone (the owner, 27/11)");
        assertEquals(Material.WOOL, settings.display("clutch-top-fight").icon(), "the top fight: a red wool again (the owner, 1/12)");
        assertEquals(14, settings.display("clutch-top-fight").iconData());
        assertEquals("timed-bridge", practice.get(1).group.id(), "the timed bridge next, its courses and on Bed Fight and Archway"
                + " (Abel, 4/12)");
        assertEquals(Arrays.asList("bridge-chrono", "bridge-chrono-bed-fight", "bridge-chrono-rbw", "bridge-chrono-bed-rush"),
                displayIds(settings.modesOfGroup("timed-bridge")), "Bed Rush last (Abel, 6/12)");
        assertEquals(Material.WOOL, settings.display("bridge-chrono-bed-rush").icon(), "Bed Rush: the red wool of the red base");
        assertEquals(14, settings.display("bridge-chrono-bed-rush").iconData());
        // the modes with RagoBot last (Abel, 6/12: « Tout les mods avec Rago Bot met les a la fin car c'est les moins
        // bien car rago bot est pas encore assez intéliggent »), Course Maker apart, in the corner of the compass
        assertEquals(Arrays.asList("clutch", "timed-bridge", "block-in", "fast-defense", "extend-practice", "block-edit",
                "ladder-practice", "shop-practice", "aim-trainer", "bow-practice", "block-extend", "block-method-1v1",
                "block-pattern-practice", "ascent"), idsOf(practice), "Block Method 1v1 in the place of Block aim (the owner, 28/11); the"
                        + " modes of 27/11 and after last (Abel, 4/12), those with RagoBot after them; RBW Scenarios out of the"
                        + " menus for now (Abel, 8/12: « RBW Scenario : Enlever pour le moment »); Ascent last, as each new mode");
        assertEquals(Arrays.asList("ascent", "ascent-duo"), displayIds(settings.modesOfGroup("ascent")), "Ascent alone, then two by two");
        assertEquals(Material.BEACON, settings.group("ascent").icon(), "Ascent: the beacon of the crown of the RagoSpire");
        assertEquals(2, settings.display("ascent-duo").mode().playersPerTeam(), "the duo: one team of two");
        assertEquals(1, settings.display("ascent-duo").mode().teams());
        assertEquals(Material.BOOK, settings.display("course-maker").icon(), "Course Maker: a book, as its editor");
        assertEquals(Collections.singletonList("course-maker"), settings.compassCorner(), "Course Maker in the bottom right"
                + " corner of the compass (Abel, 6/12: « c'est pas un mod practice mais un mod a par »)");
        assertEquals("entrainement", settings.display("course-maker").category(), "its category kept, for its stats");
        assertFalse(displayIds(settings.modesIn("entrainement")).contains("course-maker"), "out of the counts of the Practice");
        assertTrue(settings.display("rush-defense-solo").hidden(), "Rush Defense (Abel, 2/12) out of the menus for now (Abel, 4/12:"
                + " « Deja supprime le mod Rush Defense pour l'instant »)");
        assertEquals(Material.ENDER_STONE, settings.display("rush-defense-solo").icon(), "the end stone of a bed defense");
        assertEquals(Material.WOOL, settings.group("block-placement").icon(), "a yellow wool (the owner, 27/11)");
        assertEquals(4, settings.group("block-placement").iconData());
        assertEquals(Material.LEASH, settings.display("sumo").icon(), "a leash, as on Minemen");
        assertEquals(Material.IRON_BLOCK, settings.display("top-bed-fight-1v1").icon());
        assertTrue(ranked.size() <= 14, "two rows at most: " + ranked.size());
        assertNull(settings.display("top-fight-1v1"), "no top fight: there are bridge fight and top bridge");
        assertNull(settings.display("combo-bot"), "no Combo bot in the menus (the owner, 22/11)");
        assertNull(settings.privateRoutes().get("top-fight-prive"));
        assertEquals(Arrays.asList("attack-defense-1v1", "attack-defense-2v2"),
                displayIds(settings.modesOfGroup("attack-defense")));
        assertNull(settings.privateRoutes().get("top-bridge-prive"), "replaced by Bedwars Normal (the owner, 22/11)");
        assertTrue(LobbySettings.load(withModeNpcs()).npc("partieprivee").modeIds().contains("bedwars-normal"));
        assertTrue(settings.display("top-bridge-1v1").kit() != null, "the kit of the rounds, arranged in the kit editor");
        assertEquals(Material.STONE_SWORD, settings.display("top-bridge-ffa").kit().item(0).material(), "the fight kit");
        // Abel, 12/12: « Dans les mods top fight rajoute des block, 10 block pour pouvoir laisser le joeur clutch »
        for (String topBridge : Arrays.asList("top-bridge-1v1", "top-bridge-2v2", "top-bridge-ffa")) {
            assertEquals(KitItem.parse("WOOL 10"), settings.display(topBridge).kit().item(2), topBridge + ": 10 wool to clutch");
            assertNull(settings.display(topBridge).kit().item(3), topBridge + ": nothing more");
        }
        assertEquals("top-bridge-1v1", settings.kitMode("ranked-top-bridge-1v1"), "the wool of Top Bridge 1v1 too");
        assertEquals("top-bridge-2v2", settings.kitMode("top-bridge-rotation-2v2"), "the wool of Top Bridge 2v2 too");
        int shown = 0;
        for (ModeCategory category : settings.categories()) {
            List<LobbySettings.Entry> entries = settings.entriesIn(category.id());
            // its own items: those it shows too (aussi:, one each, last) are counted in their categories
            for (LobbySettings.Entry entry : entries.subList(0, entries.size() - category.also().size())) {
                shown += entry.group != null ? settings.modesOfGroup(entry.group.id()).size() : 1;
            }
        }
        // and those of the corner of the compass (Course Maker, Abel, 6/12)
        shown += settings.compassCorner().size();
        for (String event : Arrays.asList("event-sumo", "event-brackets", "event-lms")) {
            assertTrue(settings.display(event).hidden(), "the events of /host are not in the selector: " + event);
        }
        for (String holder : Arrays.asList("invis-practice", "bed-break-simulator")) {
            assertTrue(settings.display(holder).hidden(), "a kit of the sizes of a game, not in the selector: " + holder);
        }
        for (String size : Arrays.asList("bedwars-normal-4s", "bedwars-normal-2s")) {
            assertTrue(settings.display(size).hidden(), "played only from Bedwars Normal, not in the selector: " + size);
        }
        assertTrue(settings.display("ffa-archway-partie").hidden(), "played only from FFA Archway, not in the selector");
        // the Rago Cup's copies of our modes (cup-...), played only in the cup
        int cup = 0;
        for (ModeDisplay display : settings.modes()) {
            if (CupSettings.cupMode(display.mode().id())) {
                assertTrue(display.hidden(), "played only in the Rago Cup, not in the selector: " + display.mode().id());
                cup++;
            }
        }
        assertEquals(7, cup, "the seven modes of the Rago Cup");
        assertEquals(settings.modes().size() - 13 - cup - RETIRED_8_12.size(), shown,
                "every mode but the hidden ones (the 3 events, the 2 kits of sizes, the 4s and 2s of Bedwars Normal, the game"
                        + " of FFA Archway, 2017 Bedwars 1v1 and 2v2 kept for the bots of the CI, the Bridge fight 1v1 and 2v2"
                        + " out of the Duels, Rush Defense for now: Abel, 4/12; the 14 modes out of the menus: Abel, 8/12) is"
                        + " in the selector, once");
        assertInvalid("groupes:\n  g: {}\nmodes:\n  sumo:\n    groupe: autre\n", "modes.sumo.groupe");
    }

    @Test
    void anNpcShowsTheModesOfOneGroupAsOneItem() throws Exception {
        LobbySettings settings = LobbySettings.load(withModeNpcs());
        List<LobbySettings.Entry> ffa = settings.entriesOf(settings.npc("ffa").modeIds());
        assertEquals(3, ffa.size(), "the FFA, the Top Bridge 1v1 and 2v2 as one item, the Top Bridge FFA");
        assertEquals("ffa", ffa.get(0).mode.mode().id());
        assertEquals("top-bridge", ffa.get(1).group.id());
        assertEquals(Material.LADDER, ffa.get(1).group.icon(), "a ladder, which opens 1v1 and 2v2");
        assertEquals("top-bridge-ffa", ffa.get(2).mode.mode().id());
        List<LobbySettings.Entry> ranked = settings.entriesOf(settings.npc("ranked").modeIds());
        assertEquals(4, ranked.size(), "one group only: its modes, one by one, as before");
        assertEquals("ranked-1v1", ranked.get(0).mode.mode().id());
        List<LobbySettings.Entry> privateGames = settings.entriesOf(settings.npc("partieprivee").modeIds());
        assertEquals(1, privateGames.size(), "Bedwars Normal alone, its 4s and 2s hidden");
        assertEquals("bedwars-normal", privateGames.get(0).mode.mode().id(), "a group of one: the mode itself");
    }

    @Test
    void theCompassPutsRankedDoubleRedRoverAndThreePlayersOnTop() throws Exception {
        // the owner's ask of 22/11 (19h51): Ranked, Party, Red Rover (a group) and 3 Players on top; Double in
        // place of Party (Abel, 29/11), Fun Practice apart on the right of the middle row
        LobbySettings settings = LobbySettings.load(bundledConfig());
        assertEquals(Arrays.asList("classe", "double", "red-rover", "trois-joueurs", "un-contre-trois"), settings.compassTop(),
                "1v3 after 3 Players (Abel, 8/12)");
        assertEquals(Collections.singletonList("fun"), settings.compassRight());
        assertNotNull(settings.group("red-rover"), "Red Rover is a group, which the top row opens");
        assertNull(settings.category("red-rover"));
        List<String> middle = new ArrayList<>();
        for (ModeCategory category : settings.categories()) {
            if (!settings.compassTop().contains(category.id())) {
                middle.add(category.id());
            }
        }
        assertEquals(Arrays.asList("entrainement", "ranked", "duels", "arenes", "fun"), middle,
                "Practice, RBW Modes, Duels, Arenas and Fun Practice in the centre, in their order");
        YamlConfiguration without = bundledConfig();
        without.set("boussole", null);
        assertEquals(Collections.emptyList(), LobbySettings.load(without).compassTop(), "without boussole: the compass as before");
        YamlConfiguration other = bundledConfig();
        other.set("boussole.haut", Arrays.asList("red-rover", "fun"));
        other.set("boussole.a-droite", null);
        assertEquals(Arrays.asList("red-rover", "fun"), LobbySettings.load(other).compassTop(), "a group, then a category");
        for (Object[] wrong : new Object[][] {{Arrays.asList("nope"), "boussole.haut: \"nope\" is neither"},
                {Arrays.asList("double", "double"), "boussole.haut: \"double\" twice"}}) {
            YamlConfiguration yaml = bundledConfig();
            yaml.set("boussole.haut", wrong[0]);
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LobbySettings.load(yaml));
            assertTrue(error.getMessage().startsWith((String) wrong[1]), error.getMessage());
        }
        for (Object[] wrong : new Object[][] {{Arrays.asList("classe"), "boussole.a-droite: \"classe\" is in the top row"},
                {Arrays.asList("red-rover"), "boussole.a-droite: \"red-rover\" is in the top row"},
                {Arrays.asList("nope"), "boussole.a-droite: \"nope\" is not a category"},
                {Arrays.asList("fun", "fun"), "boussole.a-droite: \"fun\" twice"}}) {
            YamlConfiguration yaml = bundledConfig();
            yaml.set("boussole.a-droite", wrong[0]);
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LobbySettings.load(yaml));
            assertTrue(error.getMessage().startsWith((String) wrong[1]), error.getMessage());
        }
        YamlConfiguration none = bundledConfig();
        none.set("boussole.a-droite", null);
        assertEquals(Collections.emptyList(), LobbySettings.load(none).compassRight(), "without a-droite: none apart");
    }

    @Test
    void courseMakerHasItsOwnPlaceInTheCornerOfTheCompass() throws Exception {
        // Abel, 6/12: « deplace le mod en bas a droite, car c'est pas un mod practice mais un mod a par »
        LobbySettings settings = LobbySettings.load(bundledConfig());
        assertEquals(Collections.singletonList("course-maker"), settings.compassCorner());
        assertFalse(idsOf(settings.entriesIn("entrainement")).contains("course-maker"), "out of the menu of the Practice");
        assertTrue(idsOf(settings.entriesIn(null)).contains("course-maker"), "among every mode");
        YamlConfiguration none = bundledConfig();
        none.set("boussole.en-bas-a-droite", null);
        LobbySettings without = LobbySettings.load(none);
        assertEquals(Collections.emptyList(), without.compassCorner());
        List<String> practice = idsOf(without.entriesIn("entrainement"));
        assertEquals("course-maker", practice.get(practice.size() - 1), "without the corner: back in the Practice, after its ordre:");
        assertTrue(displayIds(without.modesIn("entrainement")).contains("course-maker"));
        for (Object[] wrong : new Object[][] {{Arrays.asList("nope"), "boussole.en-bas-a-droite: \"nope\" is not a mode"},
                {Arrays.asList("rush-defense-solo"), "boussole.en-bas-a-droite: \"rush-defense-solo\" is hidden"},
                {Arrays.asList("top-bridge-1v1"), "boussole.en-bas-a-droite: \"top-bridge-1v1\" is a mode of the group"},
                {Arrays.asList("chase-1v2"), "boussole.en-bas-a-droite: \"chase-1v2\" is in categories.trois-joueurs.aussi"},
                {Arrays.asList("course-maker", "course-maker"), "boussole.en-bas-a-droite: \"course-maker\" twice"},
                {Arrays.asList("course-maker", "block-pattern-practice", "aim-trainer"), "boussole.en-bas-a-droite: 2 at most"}}) {
            YamlConfiguration yaml = bundledConfig();
            yaml.set("boussole.en-bas-a-droite", wrong[0]);
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LobbySettings.load(yaml));
            assertTrue(error.getMessage().startsWith((String) wrong[1]), error.getMessage());
        }
        YamlConfiguration ordered = bundledConfig();
        ordered.set("categories.entrainement.ordre", Arrays.asList("clutch", "course-maker"));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LobbySettings.load(ordered));
        assertTrue(error.getMessage().startsWith("categories.entrainement.ordre: \"course-maker\" is not an item"),
                error.getMessage());
    }

    @Test
    void aNewPlayerStartsWithTheBlockClutch() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        List<String> start = new java.util.ArrayList<>();
        for (ModeDisplay display : settings.modes()) {
            if (display.startHere()) {
                start.add(display.mode().id());
            }
        }
        assertEquals(Collections.singletonList("clutch"), start, "\"Start here\" on the block clutch only");
        assertEquals("clutch", settings.display("clutch").group(), "in its group: the group shines too");
        assertFalse(LobbySettings.load(yaml("modes:\n  sumo: {}\n")).display("sumo").startHere(), "not by default");
        assertTrue(LobbySettings.load(yaml("modes:\n  sumo:\n    commencer-ici: true\n")).display("sumo").startHere());
    }

    @Test
    void ordreShowsTheseItemsFirst() throws Exception {
        // Abel, 4/12: « en premier tu mes les plus populaire [...] » and the new modes at the end
        YamlConfiguration yaml = bundledConfig();
        yaml.set("categories.arenes.ordre", Arrays.asList("free-ffa", "ffa"));
        assertEquals(Arrays.asList("free-ffa", "ffa", "top-bridge-ffa", "ffa-low-mid-artemis", "lobby-fight-ffa", "block-fight-arena"),
                idsOf(LobbySettings.load(yaml).entriesIn("arenes")), "these first, in this order, the others after them as before");
        for (Object[] wrong : new Object[][] {{"arenes", Arrays.asList("nope"), "categories.arenes.ordre: \"nope\" is not an item"},
                {"arenes", Arrays.asList("sumo"), "categories.arenes.ordre: \"sumo\" is not an item"},
                {"duels", Arrays.asList("top-bridge-1v1"), "categories.duels.ordre: \"top-bridge-1v1\" is not an item"},
                {"arenes", Arrays.asList("ffa", "ffa"), "categories.arenes.ordre: \"ffa\" twice"}}) {
            YamlConfiguration other = bundledConfig();
            other.set("categories." + wrong[0] + ".ordre", wrong[1]);
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LobbySettings.load(other));
            assertTrue(error.getMessage().startsWith((String) wrong[2]), error.getMessage());
        }
    }

    /** The ids of the items of a menu: a mode's, or a group's. */
    private static List<String> idsOf(List<LobbySettings.Entry> entries) {
        List<String> ids = new java.util.ArrayList<>();
        for (LobbySettings.Entry entry : entries) {
            ids.add(LobbySettings.idOf(entry));
        }
        return ids;
    }

    private static List<String> displayIds(List<ModeDisplay> displays) {
        List<String> ids = new java.util.ArrayList<>();
        for (ModeDisplay display : displays) {
            ids.add(display.mode().id());
        }
        return ids;
    }

    @Test
    void readsTheBundledNpcs() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        assertEquals(22, settings.npcs().size(), "six NPCs of modes, one per way to play (Ranked on the point of the"
                + " Fun Practice NPC before, the Fun Practice on a point of its own, 23/11); the shop, the stats, the leaderboard selector, the boards and the wall"
                + " of the week; qRago and kaliso_dev; Rago Client and Rago Optimizer (the moderators jncl and nativ out"
                + " since 22/11, 17h56); the three of the links wall and its stats NPC (Abel, 2/12)");
        for (String gone : Arrays.asList("ranked", "ffa", "clutchscenario", "attackanddefense", "rbwsolo1v1ou2v2skyrise",
                "firstrushnebucgelatosoloduo", "invispracticearwhayinvasion", "realisticplat",
                "blockplacementarena", "attackdefenseversionrbw", "blockinpractice", "partieprivee", "funmod2", "jncl", "nativ")) {
            assertNull(settings.npc(gone), gone + ": its modes stay in the compass");
        }
        List<String> categories = new java.util.ArrayList<>();
        for (LobbyNpc npc : settings.npcs()) {
            if (npc.kind() == LobbyNpc.Kind.MODES) {
                assertNotNull(npc.category(), npc.point() + ": only the NPCs of the six categories");
                categories.add(npc.category());
            }
        }
        assertEquals(Arrays.asList("entrainement", "ranked", "duels", "arenes", "classe", "fun"), categories,
                "Practice, Bedwars Modes, Duels, Arenas, Ranked, Fun Practice");
        // the owner's ask of 23/11: the Ranked NPC in the place of the Fun Practice NPC, on its point,
        // its name tag in the colours and the layout of the Arenas NPC
        LobbyNpc rankedNpc = settings.npc("prive");
        assertEquals("§c§lRanked", rankedNpc.name());
        assertEquals("classe", rankedNpc.category(), "it opens the Ranked menu of the compass, as /ranked");
        assertEquals(LobbyCommands.RANKED_CATEGORY, rankedNpc.category());
        assertEquals("§cYour ELO §7in every game", rankedNpc.subtitle(), "the slogan of Ranked, in red and grey as the Arenas");
        assertEquals(displayIds(settings.modesIn("classe")), rankedNpc.modeIds(), "it holds the ranked modes");
        // the Fun Practice NPC on a point of its own (/lobby point funpractice)
        LobbyNpc fun = settings.npc("funpractice");
        assertEquals("§d§lFun Practice", fun.name());
        assertEquals("fun", fun.category());
        assertEquals("fun", fun.skin(), "the skin of the Fun Practice (22/11)");
        assertEquals(displayIds(settings.modesIn("fun")), fun.modeIds(), "it holds the modes of FUN PRACTICE");
        assertEquals(Arrays.asList("bedwars-normal", "ffa-archway"), displayIds(settings.modesOfGroup("prive")),
                "the private games stay in the RBW Modes, one item: Bedwars Normal in the place of the two of before, and FFA"
                        + " Archway (23/11)");
        assertTrue(settings.entriesIn("ranked").stream().anyMatch(entry -> entry.group != null && "prive".equals(entry.group.id())));
        LobbyNpc arenas = settings.npc("arenas");
        assertEquals("§c§lArenas", arenas.name());
        assertEquals("arena", arenas.skin());
        assertEquals(displayIds(settings.modesIn("arenes")), arenas.modeIds(), "the Arenas NPC holds the six arenas");
        LobbyNpc duels = settings.npc("duels");
        assertEquals("duels", duels.category());
        assertEquals("§a§lDuels", duels.name());
        assertEquals("§aDuel your friends §7or §aanyone", duels.subtitle(), "under a category NPC, the slogan of its category,"
                + " in the colours of its category");
        assertEquals("§bTrain alone§7, at your §bown pace", settings.npc("practice").subtitle());
        assertEquals("entrainement", settings.npc("practice").category());
        assertEquals(settings.modesIn("duels").size(), duels.modeIds().size(), "a category NPC holds its modes");
        assertTrue(duels.modeIds().contains("boxing"));
        LobbyNpc ranked = settings.npc("rbw");
        assertEquals("§6§lBedwars Modes", ranked.name(), "RBW Modes before (the owner, 23/11)");
        assertEquals("§6RBW situations §7to practice", ranked.subtitle());
        assertEquals("ranked", ranked.category());
        assertTrue(ranked.modeIds().containsAll(Arrays.asList("skyrise-1v1", "clutch-scenario-1v1", "attack-defense-1v1",
                "bed-break-simulator-1v1")), "every RBW mode");
        assertFalse(ranked.modeIds().contains("ranked-1v1"), "Ranked Bedwars is in Ranked (plan 3.7), a tab of the compass"
                + " the NPC opens");
        assertEquals(settings.modesIn("ranked").size(), ranked.modeIds().size());
        assertTrue(settings.npc("top").leaderboard());
        assertEquals(Collections.singletonList(Arrays.asList(BoardStat.LEVEL, BoardStat.ELO, BoardStat.FKDR, BoardStat.KILLS, BoardStat.GAMES)),
                settings.npc("top").boards(), "one board, the Network level first (the podium too), a right"
                + " click goes to the next stat");
        assertEquals(Arrays.asList(Collections.singletonList(BoardStat.WINS), Collections.singletonList(BoardStat.STREAK),
                Collections.singletonList(BoardStat.GAMES)), settings.npc("leaderboards").boards());
        assertEquals(Arrays.asList(Collections.singletonList(BoardStat.STREAK), Collections.singletonList(BoardStat.KILLS),
                Collections.singletonList(BoardStat.LEVEL)), settings.npc("joueurs").boards(),
                "the kills in the middle, on the point");
        assertNull(settings.npc("joueurs").period(), "each player chooses the period");
        LobbyNpc week = settings.npc("semaine");
        assertEquals(StatsPeriod.WEEK, week.period(), "the wall of the week stays on the week");
        assertEquals(Arrays.asList(Collections.singletonList(BoardStat.WINS), Collections.singletonList(BoardStat.STREAK),
                Arrays.asList(BoardStat.KILLS, BoardStat.GAMES)), week.boards());
        assertFalse(ranked.leaderboard());
        assertNull(LobbySettings.load(withModeNpcs()).npc("ranked").subtitle(), "an NPC of modes: its name and its queue");
        assertEquals(LobbyNpc.Kind.STATS, settings.npc("profil").kind());
        assertEquals(LobbyNpc.Kind.STATS, settings.npc("profil2").kind());
        assertTrue(settings.npc("profil").hasBody());
        assertEquals(LobbyNpc.Kind.MODES, ranked.kind());
        LobbyNpc shop = settings.npc("shop");
        assertEquals(LobbyNpc.Kind.SHOP, shop.kind(), "the centre NPC is the Shop");
        assertEquals("§a§lSHOP", shop.name());
        assertEquals("Starter Pack · VIP", org.bukkit.ChatColor.stripColor(shop.subtitle()), "the pack and VIP: no PREMIUM+ there");
        assertTrue(shop.modeIds().isEmpty());
        assertInvalid("pnj:\n  boutique:\n    type: shop\n    modes: [sumo]\nmodes:\n  sumo: {}\n", "pnj.boutique");
    }

    @Test
    void aWallFixesThePeriodOfItsBoards() throws Exception {
        assertEquals(StatsPeriod.DAY, LobbySettings.load(yaml("classements:\n  mur: {tableaux: [kills], periode: jour}\n"
                + "modes:\n  sumo: {}\n")).npc("mur").period());
        assertEquals(StatsPeriod.ALL, LobbySettings.load(yaml("classements:\n  mur: {tableaux: [kills], periode: toujours}\n"
                + "modes:\n  sumo: {}\n")).npc("mur").period());
        assertEquals(StatsPeriod.MONTH, LobbySettings.load(yaml("classements:\n  mur: {tableaux: [kills], periode: mois}\n"
                + "modes:\n  sumo: {}\n")).npc("mur").period());
        assertInvalid("classements:\n  mur: {tableaux: [kills], periode: annee}\nmodes:\n  sumo: {}\n", "classements.mur.periode");
    }

    @Test
    void readsTheShortLeaderboardForm() throws Exception {
        LobbySettings settings = LobbySettings.load(yaml("classements:\n  mur: '&eTitre'\nmodes:\n  sumo: {}\n"));
        assertEquals(Collections.singletonList(Collections.singletonList(BoardStat.WINS)), settings.npc("mur").boards());
        assertEquals("§eTitre", settings.npc("mur").name());
    }

    @Test
    void checksNpcs() {
        assertInvalid("pnj:\n  pnj-sumo:\n    modes: [autre]\nmodes:\n  sumo: {}\n", "pnj.pnj-sumo.modes");
        assertInvalid("pnj:\n  pnj-sumo: {}\nmodes:\n  sumo: {}\n", "pnj.pnj-sumo");
        assertInvalid("pnj:\n  pnj-duels:\n    categorie: autre\nmodes:\n  sumo: {}\n", "pnj.pnj-duels.categorie");
        assertInvalid("pnj:\n  a:\n    modes: [sumo]\nclassements:\n  a: Titre\nmodes:\n  sumo: {}\n", "classements.a");
        assertInvalid("pnj:\n  a:\n    type: stats\n    modes: [sumo]\nmodes:\n  sumo: {}\n", "pnj.a");
        assertInvalid("pnj:\n  a:\n    type: autre\nmodes:\n  sumo: {}\n", "pnj.a.type");
        assertInvalid("classements:\n  a:\n    tableaux: [morts]\nmodes:\n  sumo: {}\n", "classements.a.tableaux");
        assertInvalid("classements:\n  a:\n    tableaux: [[elo, morts]]\nmodes:\n  sumo: {}\n", "classements.a.tableaux");
        assertInvalid("classements:\n  a:\n    tableaux: [[]]\nmodes:\n  sumo: {}\n", "classements.a.tableaux");
        assertInvalid("classements:\n  a:\n    nom: Mur\nmodes:\n  sumo: {}\n", "classements.a.tableaux");
    }

    @Test
    void readsBoardsOfSeveralStats() throws Exception {
        LobbySettings settings = LobbySettings.load(yaml(
                "classements:\n  mur:\n    tableaux: [[kills, niveau, kills], victoires]\nmodes:\n  sumo: {}\n"));
        assertEquals(Arrays.asList(Arrays.asList(BoardStat.KILLS, BoardStat.LEVEL), Collections.singletonList(BoardStat.WINS)),
                settings.npc("mur").boards(), "a stat twice on a board counts once");
    }

    @Test
    void readsTheNetworkLevel() throws Exception {
        NetworkLevel bundled = LobbySettings.load(bundledConfig()).levels();
        assertEquals(50, bundled.winXp());
        assertEquals(15, bundled.lossXp());
        assertEquals(5, bundled.killXp());
        assertEquals(100, bundled.xpToNext(1));
        assertEquals(150, bundled.xpToNext(2));
        assertEquals(NetworkLevel.DEFAULT.colours(), bundled.colours());

        NetworkLevel levels = LobbySettings.load(yaml("niveau:\n  xp-victoire: 10\n  xp-niveau-2: 20\n"
                + "  xp-en-plus-par-niveau: 0\n  couleurs:\n    3: '&a'\nmodes:\n  sumo: {}\n")).levels();
        assertEquals(10, levels.winXp());
        assertEquals(15, levels.lossXp(), "the default when missing");
        assertEquals(20, levels.xpToNext(7));
        assertEquals(Collections.singletonMap(3, "§a"), levels.colours().headMap(NetworkLevel.PRESTIGE + 1));
        assertEquals(NetworkLevel.DEFAULT.colours().tailMap(NetworkLevel.PRESTIGE + 1), levels.colours().tailMap(
                NetworkLevel.PRESTIGE + 1), "the prestiges of the plugin when left out");
        assertEquals("§a[5" + NetworkLevel.STAR + "]", levels.tag(5));
        assertEquals(NetworkLevel.DEFAULT.colours(), LobbySettings.load(yaml("modes:\n  sumo: {}\n")).levels().colours());
        assertEquals(NetworkLevel.DEFAULT.colours(), LobbySettings.load(yaml(
                "niveau:\n  rangs:\n    5: '&f[Iron]'\nmodes:\n  sumo: {}\n")).levels().colours(),
                "the level ranks of the first version are ignored");

        assertInvalid("niveau:\n  xp-niveau-2: 0\nmodes:\n  sumo: {}\n", "niveau.xp-niveau-2");
        assertInvalid("niveau:\n  xp-kill: -1\nmodes:\n  sumo: {}\n", "niveau.xp-kill");
        assertInvalid("niveau:\n  couleurs:\n    un: '&a'\nmodes:\n  sumo: {}\n", "niveau.couleurs.un");
        assertInvalid("niveau:\n  couleurs:\n    0: '&a'\nmodes:\n  sumo: {}\n", "niveau.couleurs.0");
        assertInvalid("niveau:\n  couleurs:\n    5: '&a[VIP]'\nmodes:\n  sumo: {}\n", "niveau.couleurs.5");
        assertInvalid("niveau:\n  couleurs:\n    5: '&l&o&n'\nmodes:\n  sumo: {}\n", "niveau.couleurs.5");
        assertEquals("§c§6§e", LobbySettings.load(yaml("niveau:\n  couleurs:\n    100: '&c&6&e'\nmodes:\n  sumo: {}\n"))
                .levels().colours().get(100), "a rainbow of three colours");
        NetworkLevel none = LobbySettings.load(yaml("niveau:\n  prestiges: {}\nmodes:\n  sumo: {}\n")).levels();
        assertEquals(NetworkLevel.DEFAULT.colours().headMap(NetworkLevel.PRESTIGE + 1), none.colours(), "{}: no prestige");
        NetworkLevel mine = LobbySettings.load(yaml("niveau:\n  prestiges:\n    300: {couleur: '&a&b', points: 5}\n"
                + "    500: {points: 5}\nmodes:\n  sumo: {}\n")).levels();
        assertEquals("§a§b", mine.colours().get(300));
        assertNull(mine.colours().get(500), "a prestige without a couleur keeps the look");
        assertEquals("§a[§b345§a" + NetworkLevel.STAR + "]", mine.tag(345));
        assertInvalid("niveau:\n  couleurs:\n    200: '&a'\nmodes:\n  sumo: {}\n", "niveau.couleurs.200");
        assertInvalid("niveau:\n  prestiges:\n    250: {couleur: '&a'}\nmodes:\n  sumo: {}\n", "niveau.prestiges.250");
        assertInvalid("niveau:\n  prestiges:\n    200: {couleur: '&a[x]'}\nmodes:\n  sumo: {}\n", "niveau.prestiges.200.couleur");
        assertInvalid("niveau:\n  prestiges: false\nmodes:\n  sumo: {}\n", "niveau.prestiges");
    }

    @Test
    void readsTheKits() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        assertNull(settings.display("sumo").kit(), "a sumo is fought bare-handed");
        assertEquals(Material.DIAMOND_SWORD, settings.display("boxing").kit().item(0).material());
        assertEquals(KitItem.parse("FIREBALL 6"), settings.display("fireball").kit().item(3), "the kit of the fireball maps");
        assertEquals(KitItem.parse("LADDER 16"), settings.display("block-fight-1v1").kit().item(7), "the kit of the block placement maps");
        assertEquals(Material.STONE_SWORD, settings.display("ffa").kit().item(0).material(), "the fight kit, fireballs and a pearl");
        assertEquals(Material.SHEARS, settings.display("ffa").kit().item(6).material(), "and shears for the wool");
        assertEquals(Material.GOLD_PICKAXE, settings.display("invis-practice").kit().item(4).material(),
                "the attacker's pickaxe, for the end stone of the defense");
        assertEquals(KitItem.parse("POTION:8206"), settings.display("invis-practice").kit().item(9), "the invisibility");
        assertEquals(KitItem.parse("EGG 2"), settings.display("invis-practice").kit().item(8), "two Bridge Eggs");
        assertEquals(Material.GOLD_PICKAXE, settings.display("bed-break-simulator").kit().item(1).material(),
                "the Bed Break Simulator: the slots of the items of its three attack kits");
        assertEquals(KitItem.parse("LADDER 8"), settings.display("bed-break-simulator").kit().item(6));
        assertEquals(Material.STICK, settings.display("bed-break-simulator").kit().item(7).material());
        assertEquals(Material.IRON_AXE, settings.display("bed-break-simulator").kit().item(8).material(),
                "the axe and the shears of the three kits, last: the layouts saved before them stay as they were");
        assertEquals(Material.SHEARS, settings.display("bed-break-simulator").kit().item(9).material());

        Kit bySlot = LobbySettings.load(yaml("modes:\n  sumo:\n    kit:\n      3: STICK\n      9: 'WOOL:14 64'\n"))
                .display("sumo").kit();
        assertNull(bySlot.item(0));
        assertEquals(Material.STICK, bySlot.item(3).material());
        assertEquals(KitItem.parse("WOOL:14 64"), bySlot.item(9), "slot 9: the top left of the inventory");
        Kit withGaps = LobbySettings.load(yaml("modes:\n  sumo:\n    kit: [STICK, '', AIR, ENDER_PEARL]\n"))
                .display("sumo").kit();
        assertNull(withGaps.item(1));
        assertNull(withGaps.item(2));
        assertEquals(Material.ENDER_PEARL, withGaps.item(3).material());
        assertNull(LobbySettings.load(yaml("modes:\n  sumo:\n    kit: []\n")).display("sumo").kit(), "no items: no kit");

        assertInvalid("modes:\n  sumo:\n    kit: [BATON]\n", "modes.sumo.kit[0]");
        assertInvalid("modes:\n  sumo:\n    kit: [STICK, 'WOOL 100']\n", "modes.sumo.kit[1]");
        assertInvalid("modes:\n  sumo:\n    kit:\n      36: STICK\n", "modes.sumo.kit.36");
        assertInvalid("modes:\n  sumo:\n    kit: STICK\n", "modes.sumo.kit");
    }

    @Test
    void readsTheHypixelKey() throws Exception {
        assertEquals("", LobbySettings.load(bundledConfig()).hypixelKey(), "never commit a key: the import is off");
        String key = "0f2e1c4a-1b2c-4d3e-8f90-a1b2c3d4e5f6";
        assertEquals(key, LobbySettings.load(yaml("hypixel:\n  cle-api: ' " + key + " '\nmodes:\n  sumo: {}\n"))
                .hypixelKey());
        assertEquals("", LobbySettings.load(yaml("modes:\n  sumo: {}\n")).hypixelKey());
        assertInvalid("hypixel:\n  cle-api: my-key\nmodes:\n  sumo: {}\n", "hypixel.cle-api");
    }

    @Test
    void theThreePlayersCategoryShowsModesOfOtherCategories() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        ModeCategory three = settings.category("trois-joueurs");
        assertEquals("§e§l3 Players", three.name());
        assertEquals(Material.SKULL_ITEM, three.icon());
        List<LobbySettings.Entry> entries = settings.entriesIn("trois-joueurs");
        assertEquals(11, entries.size(),
                "Red Rover as one item, the three 1v2 in turn, Chase, Juggernaut, the two Rotation 2v2, three 1v2");
        // the modes played before 29/11 first, the modes of 29/11 last (Abel, 4/12), the two with RagoBot at the very
        // end (Abel, 6/12: « Tout les mods avec Rago Bot met les a la fin »)
        assertEquals(Arrays.asList("red-rover", "bed-fight-1v2", "clutch-scenario-1v2", "invis-practice-1v2",
                "bed-break-simulator-1v2", "top-bed-fight-1v2", "block-fight-1v2", "chase-1v2", "juggernaut",
                "top-bridge-rotation-2v2", "block-fight-rotation-2v2"), idsOf(entries));
        assertEquals(Arrays.asList("red-rover-sumo", "red-rover-block-edit", "red-rover-block-placement", "red-rover-top-bridge",
                "red-rover-top-bed-fight", "bed-fight-1v2", "clutch-scenario-1v2", "invis-practice-1v2", "bed-break-simulator-1v2",
                "top-bed-fight-1v2", "block-fight-1v2", "chase-1v2", "juggernaut", "top-bridge-rotation-2v2",
                "block-fight-rotation-2v2"), displayIds(settings.modesIn("trois-joueurs")));
        // the same modes and queues: they stay in their categories
        assertEquals("duels", settings.display("red-rover-sumo").category());
        assertEquals("ranked", settings.display("bed-break-simulator-1v2").category());
        GameMode chase = settings.display("chase-1v2").mode();
        assertEquals("ranked", settings.display("chase-1v2").category(), "Chase: in the RBW modes, one item");
        assertNull(settings.display("chase-1v2").group());
        assertEquals(1, chase.teams(), "one team of 3, split by the game");
        assertEquals(3, chase.playersPerTeam());
        assertEquals(3, chase.playersPerMatch());
        assertFalse(chase.ranked());
        assertEquals("invis", settings.display("invis-practice-1v2").group());
        assertTrue(displayIds(settings.modesIn("duels")).contains("red-rover-top-bridge"));
        for (LobbyNpc npc : settings.npcs()) {
            assertFalse("trois-joueurs".equals(npc.category()), "in the compass only, no NPC: " + npc.name());
        }

        String config = "categories:\n  duels:\n    nom: Duels\n  trois:\n    nom: Trois\n    aussi: [%s]\n"
                + "groupes:\n  rover: {}\nmodes:\n  sumo:\n    categorie: duels\n    groupe: rover\n"
                + "  boxing:\n    categorie: duels\n    groupe: rover\n  bot:\n    categorie: trois\n"
                + "  hid:\n    categorie: duels\n    cache: true\n";
        LobbySettings small = LobbySettings.load(yaml(String.format(config, "rover")));
        assertEquals("bot", small.entriesIn("trois").get(0).mode.mode().id(), "its own first");
        assertEquals("rover", small.entriesIn("trois").get(1).group.id(), "then the group, as one item");
        assertEquals(Arrays.asList("bot", "sumo", "boxing"), displayIds(small.modesIn("trois")));
        assertEquals(Arrays.asList("sumo", "boxing", "hid"), displayIds(small.modesIn("duels")), "the duels as before");
        assertEquals("sumo", LobbySettings.load(yaml(String.format(config, "Sumo"))).entriesIn("trois").get(1).mode.mode().id(),
                "a mode alone");
        assertInvalid(String.format(config, "nothing"), "categories.trois.aussi");
        assertInvalid(String.format(config, "sumo, sumo"), "categories.trois.aussi");
        assertInvalid(String.format(config, "bot"), "categories.trois.aussi");
        assertInvalid(String.format(config, "hid"), "categories.trois.aussi");
    }

    @Test
    void rankedHoldsEveryRankedModeWithItsOwnElo() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        List<LobbySettings.Entry> entries = settings.entriesIn("classe");
        assertEquals(7, entries.size(), "Ranked Bedwars as one item, then the great duels in 1v1 (the owner's choice, 22/11), five"
                + " since the Ranked Bridge Fight left (29/11), then Ghost Ranked (Abel's list of new modes, item 5), last");
        assertEquals("ranked", entries.get(0).group.id());
        String[][] twins = {{"ranked-bed-fight-1v1", "bed-fight-1v1"}, {"ranked-top-bridge-1v1", "top-bridge-1v1"},
            {"ranked-block-fight-1v1", "block-fight-1v1"},
            {"ranked-sumo", "sumo"}, {"ranked-boxing", "boxing"}};
        for (int i = 0; i < twins.length; i++) {
            String id = twins[i][0];
            String solo = twins[i][1];
            assertEquals(id, entries.get(i + 1).mode.mode().id());
            GameMode mode = settings.catalog().get(id);
            assertTrue(mode.ranked(), id + ": its own ELO");
            assertEquals(2, mode.teams(), id);
            assertEquals(1, mode.playersPerTeam(), id + ": in 1v1");
            assertFalse(settings.catalog().get(solo).ranked(), solo + ": the mode of Solo stays unranked");
            assertEquals("duels", settings.display(solo).category(), solo + ": still in Duels");
            assertNull(settings.display(id).kit(), id + ": no kit of its own");
            if (settings.display(solo).kit() != null) {
                assertEquals(solo, settings.kitMode(id), id + ": the kit of its mode of Solo, as each player arranged it");
            } else {
                assertEquals("sumo", solo, "the sumo, the only one without a kit");
            }
        }
        for (ModeDisplay display : settings.modes()) {
            if (display.mode().ranked()) {
                assertEquals("classe", display.category(), display.mode().id() + ": every ranked mode in Ranked");
            }
        }
        assertEquals("ranked", settings.display("skyrise-1v1").category(), "the RBW situations stay in RBW Modes");
    }

    @Test
    void ghostRankedIsARankedModePlayedAloneLastInRanked() throws Exception {
        // Abel's list of new modes, item 5: a ranked 1v1 played alone against the ghost of another player's run
        LobbySettings settings = LobbySettings.load(bundledConfig());
        List<LobbySettings.Entry> entries = settings.entriesIn("classe");
        assertEquals("ghost-ranked", entries.get(entries.size() - 1).mode.mode().id(), "last in Ranked");
        GameMode ghost = settings.catalog().get("ghost-ranked");
        assertTrue(ghost.ranked(), "its own ELO, a new stat key: no ELO of another mode moves");
        assertTrue(ghost.asynchronous());
        assertEquals(1, ghost.teams());
        assertEquals(1, ghost.playersPerTeam());
        assertEquals("classe", settings.display("ghost-ranked").category());
        assertEquals(Material.GHAST_TEAR, settings.display("ghost-ranked").icon());
        for (GameMode mode : settings.catalog().all()) {
            if (!mode.id().equals("ghost-ranked")) {
                assertFalse(mode.asynchronous(), mode.id() + ": played against others");
            }
        }
    }

    @Test
    void doubleShowsEveryGameIn2v2() throws Exception {
        // Abel, 29/11: « cree la categorie Double et tu mes tout les mod de jeux mais en double »
        LobbySettings settings = LobbySettings.load(bundledConfig());
        ModeCategory doubles = settings.category("double");
        assertEquals(doubles.also().size(), settings.modesIn("double").size(), "no modes of its own: those of the other"
                + " categories (aussi:)");
        for (ModeDisplay display : settings.modesIn("double")) {
            assertFalse("double".equals(display.category()), display.mode().id() + ": still in its own category");
        }
        assertEquals(Arrays.asList("ranked-2v2", "top-bridge-2v2", "bed-fight-2v2", "block-fight-2v2", "skyrise-2v2",
                "skyrise-resources-2v2", "first-rush-duo", "first-rush-full-duo", "attack-defense-2v2", "rising-void-2v2",
                "emerald-rush-2v2", "rbw-roles-2v2", "rush-to-mid-2v2", "tower-fast-2v2", "fireball-royale-2v2",
                "battle-royale-duo", "bed-hunt-2v2", "rail-rush-2v2", "breach-2v2", "pick-ban-bed-fight-2v2",
                "sky-claim-2v2", "chained-2v2", "sky-heist-duo", "protect-our-base-2v2", "bot-lanes-2v2"), doubles.also(),
                "no mode of FUN PRACTICE, a category apart (Abel, 29/11); Rising Void 2v2 and Emerald Rush+ 2v2 (Abel, 2/12),"
                + " last (Abel, 4/12), then RBW Roles 2v2 and Rush to Mid 2v2 (5/12); the 2v2 of the modes out of the menus"
                + " left (Abel, 8/12); Tower Fast 2v2 (Abel, 12/12: « en 1v1 et double »), then Fireball Royale 2v2 (12/12),"
                + " then the Battle Royale Duo (12/12), then Bed Hunt 2v2 (Abel, 12/12), then Rail Rush 2v2 (Abel, 12/12),"
                + " then Breach 2v2 (16/12), then Pick & Ban Bed Fight 2v2, then Sky Claim 2v2, then Chained 2v2, then Sky Heist Duo,"
                + " then Protect Our Base 2v2 (21/12), then Bot Lanes 2v2 last");
        for (ModeDisplay display : settings.modes()) {
            String id = display.mode().id();
            boolean twoByTwo = display.mode().teams() == 2 && display.mode().playersPerTeam() == 2;
            if (twoByTwo && !display.hidden() && !id.contains("rotation") && !"fun".equals(display.category())) {
                assertTrue(doubles.also().contains(id), id + ": a 2v2 of the selector, in Double");
            }
            if (doubles.also().contains(id)) {
                // the Battle Royale Duo and the Sky Heist Duo: teams of two too, as many as come (one team in its match)
                boolean openDuo = display.mode().teams() == 1 && display.mode().playersPerTeam() == 2
                        && (id.startsWith("battle-royale") || id.startsWith("sky-heist"));
                assertTrue((twoByTwo || openDuo) && !display.hidden(), id + ": teams of two, shown");
                assertFalse("fun".equals(display.category()), id + ": not of FUN PRACTICE");
            }
        }
        for (ModeCategory category : settings.categories()) {
            assertFalse(category.party(), category.id() + ": no more category of the parties");
        }
    }

    @Test
    void partyShowsWhatAPartyPlaysAgainstItself() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        GameMode bedFight = settings.catalog().get("bed-fight-1v1");
        assertTrue(ModeMenu.fitsParty(bedFight, 2), "two players fill a 1v1: a private game");
        assertFalse(ModeMenu.fitsParty(bedFight, 3));
        assertFalse(ModeMenu.fitsParty(bedFight, 1), "alone: no party");
        GameMode bedFight2v2 = settings.catalog().get("bed-fight-2v2");
        assertFalse(ModeMenu.fitsParty(bedFight2v2, 2), "two players are one team of a 2v2: they queue, from Duels");
        assertTrue(ModeMenu.fitsParty(bedFight2v2, 4));
        assertTrue(ModeMenu.fitsParty(settings.catalog().get("bed-fight-1v2"), 3), "three players: the 1v2s");
        assertFalse(ModeMenu.fitsParty(settings.catalog().get("ranked-sumo"), 2), "a private game is never ranked");
        assertFalse(ModeMenu.fitsParty(settings.catalog().get("ranked-1v1"), 2), "Ranked Bedwars: through the private game");

        String config = "categories:\n  duels:\n    nom: Duels\n  party:\n    nom: Party\n    party: true\n%s"
                + "modes:\n  sumo:\n    categorie: %s\n";
        assertTrue(LobbySettings.load(yaml(String.format(config, "", "duels"))).category("party").party());
        assertFalse(LobbySettings.load(yaml(String.format(config, "", "duels"))).category("duels").party(), "false by default");
        assertInvalid(String.format(config, "", "party"), "modes.sumo.categorie");
        assertInvalid(String.format(config.replace("    party: true\n", "    party: true\n    aussi: [sumo]\n"), "", "duels"),
                "categories.party.aussi");
        assertInvalid(String.format(config, "  other:\n    party: true\n", "duels"), "categories.other.party");
    }

    @Test
    void checksCategories() {
        String categories = "categories:\n  duels:\n    nom: Duels\n";
        assertInvalid(categories + "modes:\n  sumo: {}\n", "modes.sumo.categorie");
        assertInvalid(categories + "modes:\n  sumo:\n    categorie: autre\n", "modes.sumo.categorie");
        assertInvalid("categories:\n  Duels: {}\nmodes:\n  sumo: {}\n", "categories.Duels");
        assertInvalid("categories:\n  duels:\n    slogan: '&fA slogan far too long to fit above an NPC head'\nmodes:\n"
                + "  sumo:\n    categorie: duels\n", "categories.duels.slogan");
    }

    @Test
    void aCategoryNpcShowsItsSloganUnlessItHasItsOwnLine() throws Exception {
        String config = "categories:\n  duels:\n    nom: '&a&lDuels'\n    slogan: '&fDuel anyone'\n  solo:\n    nom: Solo\n"
                + "modes:\n  sumo:\n    categorie: duels\n  bot:\n    categorie: solo\n"
                + "pnj:\n  a:\n    categorie: duels\n  b:\n    categorie: duels\n    sous-titre: '&eNew modes!'\n"
                + "  c:\n    categorie: solo\n  d:\n    modes: [sumo]\n  e:\n    modes: [sumo]\n    sous-titre: '&7Classic'\n"
                + "accueil: false\n";
        LobbySettings settings = LobbySettings.load(yaml(config));
        assertEquals("§fDuel anyone", settings.npc("a").subtitle());
        assertEquals("§eNew modes!", settings.npc("b").subtitle(), "its own line first");
        assertNull(settings.npc("c").subtitle(), "a category without slogan");
        assertNull(settings.category("solo").slogan());
        assertNull(settings.npc("d").subtitle());
        assertEquals("§7Classic", settings.npc("e").subtitle());
        assertFalse(settings.welcome());
    }

    @Test
    void privateGamesFollowThePartySizeFromTheSmallestMode() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        // the owner's answers of 22/11: the Private game and the Private top bridge replaced
        assertNull(settings.privateRoutes().get("partie-privee"));
        assertNull(settings.display("partie-privee"));
        assertNull(settings.display("top-bridge-prive"));
        assertNull(settings.privateRoutes().get("ranked-1v1"));

        LobbySettings unordered = LobbySettings.load(yaml("parties-privees:\n  prive: [duo, solo]\nmodes:\n  prive: {}\n"
                + "  solo: {equipes: 2, joueurs-par-equipe: 1}\n  duo: {equipes: 2, joueurs-par-equipe: 2}\n"));
        assertEquals(Arrays.asList("solo", "duo"), ids(unordered.privateRoutes().get("prive")));
    }

    @Test
    void bedwarsNormalHasItsPlayersChooseTheirTeams() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        // the owner's answers of 22/11: the maps of 4s and of 2s; 30 seconds to choose the teams (23/11, 20 before)
        assertEquals(Integer.valueOf(30), settings.teamRooms().get("bedwars-normal"));
        assertEquals(Arrays.asList("bedwars-normal-4s", "bedwars-normal-2s"), ids(settings.privateRoutes().get("bedwars-normal")),
                "a row of maps for each, the 4s first");
        GameMode fours = settings.catalog().get("bedwars-normal-4s");
        GameMode twos = settings.catalog().get("bedwars-normal-2s");
        assertEquals(Arrays.asList(4, 4, 8, 2), Arrays.asList(fours.teams(), fours.playersPerTeam(), twos.teams(), twos.playersPerTeam()));
        assertEquals(16, fours.playersPerMatch(), "4 x 4");
        assertEquals(16, twos.playersPerMatch(), "2 x 8");
        assertFalse(fours.ranked() || twos.ranked(), "in no stats");
        assertTrue(settings.display("bedwars-normal-4s").hidden() && settings.display("bedwars-normal-2s").hidden(),
                "not in the selector: their maps after the click");
        assertEquals("4s", settings.display("bedwars-normal-4s").format());
        assertEquals("2s", settings.display("bedwars-normal-2s").format());
        assertNull(settings.teamRooms().get("ranked-1v1"));

        LobbySettings short_ = LobbySettings.load(yaml("parties-privees-equipes:\n  prive: {cartes: [duo]}\nmodes:\n"
                + "  prive: {}\n  duo: {equipes: 2, joueurs-par-equipe: 2}\n"));
        assertEquals(Integer.valueOf(30), short_.teamRooms().get("prive"), "30 seconds by default");
    }

    @Test
    void ffaArchwayIsTheFfaOfAPartyAlone() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        // the owner's choice of 23/11: the FFA of Archway with the party alone, each for themselves
        assertEquals(Arrays.asList("ffa-archway-partie"), ids(settings.privateRoutes().get("ffa-archway")));
        assertNull(settings.teamRooms().get("ffa-archway"), "no team to choose: each for themselves");
        assertEquals("§6FFA Archway", settings.display("ffa-archway").mode().name());
        GameMode game = settings.catalog().get("ffa-archway-partie");
        assertEquals(Arrays.asList(16, 1), Arrays.asList(game.teams(), game.playersPerTeam()), "16 teams of one");
        assertEquals(PartyBook.MAX_SIZE, game.playersPerMatch(), "a full party fills it");
        assertFalse(game.ranked(), "in no stats");
        assertEquals("ffa", settings.kitMode("ffa-archway-partie"), "the kit of the FFA, as each player arranged it");
        assertTrue(QueueController.eachForThemselves(game));
        assertFalse(QueueController.takesParty(game, 1), "alone: no party");
        assertTrue(QueueController.takesParty(game, 2));
        assertTrue(QueueController.takesParty(game, 7), "any size, one player in each team");
        assertTrue(QueueController.takesParty(game, 16));
        assertFalse(QueueController.takesParty(game, 17));
        GameMode duel = settings.catalog().get("ranked-1v1");
        assertFalse(QueueController.eachForThemselves(duel), "a 1v1 is played at its size");
        assertTrue(QueueController.takesParty(duel, 2));
        assertFalse(QueueController.takesParty(duel, 3));
        assertFalse(QueueController.eachForThemselves(settings.catalog().get("bedwars-normal-4s")), "4 teams of 4");
        assertFalse(QueueController.eachForThemselves(settings.catalog().get("ffa")), "the open FFA: one team, joined one by one");
        // FUN PRACTICE with the party (the owner, 28/11, evening): alone, at once, the mode clicked if it takes it
        List<GameMode> castle = Arrays.asList(settings.catalog().get("ctf-castle-2v2"), settings.catalog().get("ctf-castle-4v4"));
        assertEquals("ctf-castle-2v2", QueueController.funTogether(castle, 2).id(), "2 in a 2v2: one against one");
        assertEquals("ctf-castle-2v2", QueueController.funTogether(castle, 3).id(), "3 in a 2v2: two against one");
        assertEquals("ctf-castle-4v4", QueueController.funTogether(castle, 5).id(), "too many for the 2v2: the 4v4");
        List<GameMode> bridge = Arrays.asList(settings.catalog().get("ctf-bridge-1v1"), settings.catalog().get("ctf-bridge-2v2"));
        assertEquals("ctf-bridge-2v2", QueueController.funTogether(bridge, 3).id());
        assertEquals("ctf-bridge-2v2", QueueController.funTogether(bridge, 4).id());
        assertNull(QueueController.funTogether(bridge, 5), "none of its item for 5: too many, as elsewhere");
        assertNull(QueueController.funTogether(bridge, 1), "alone: no party");
        assertNull(QueueController.funTogether(Collections.singletonList(settings.catalog().get("fireball-knockback")), 2),
                "the fireball fight 1v1v1 alone, one team of three: never a party of two (its team must be full)");
        List<GameMode> rush = Arrays.asList(settings.catalog().get("bedwars-2012"), settings.catalog().get("bedwars-2012-1v1"),
                settings.catalog().get("bedwars-2012-2v2"));
        assertEquals("bedwars-2012", QueueController.funTogether(rush, 4).id(), "the 4v4 clicked: two against two in it");
    }

    /** The modes a party that clicked this one of its group may play, as QueueController gives them: the one clicked first. */
    private static List<GameMode> clickedInGroup(LobbySettings settings, String clicked) {
        List<GameMode> choices = new ArrayList<>();
        choices.add(settings.catalog().get(clicked));
        for (ModeDisplay sibling : settings.modesOfGroup(settings.display(clicked).group())) {
            if (!sibling.hidden() && !sibling.mode().id().equals(clicked)) {
                choices.add(sibling.mode());
            }
        }
        return choices;
    }

    @Test
    void theFireballFightInEverySizeInOneItem() throws Exception {
        // the owner, 28/11: "Oui 1v1 1v1v1 ou meme 1v1v1v1 et meme par team quand les joueurs lance en party"
        LobbySettings settings = LobbySettings.load(bundledConfig());
        List<String> sizes = Arrays.asList("fireball-knockback-1v1", "fireball-knockback", "fireball-knockback-1v1v1v1",
                "fireball-knockback-2v2", "fireball-knockback-3v3");
        List<String> grouped = new ArrayList<>();
        for (ModeDisplay display : settings.modesOfGroup("fireball-knockback")) {
            grouped.add(display.mode().id());
        }
        assertEquals(sizes, grouped, "one item of FUN PRACTICE, the sizes in this order");
        assertEquals(Material.FIREBALL, settings.group("fireball-knockback").icon());
        assertEquals(Arrays.asList("1v1", "1v1v1", "1v1v1v1", "2v2", "3v3"), Arrays.asList(
                settings.display("fireball-knockback-1v1").format(), settings.display("fireball-knockback").format(),
                settings.display("fireball-knockback-1v1v1v1").format(), settings.display("fireball-knockback-2v2").format(),
                settings.display("fireball-knockback-3v3").format()), "as the menus show them");
        for (String id : sizes) {
            assertEquals("fun", settings.display(id).category(), id);
            assertFalse(settings.display(id).hidden(), id);
            assertFalse(settings.catalog().get(id).ranked(), id);
            assertEquals("fireball-knockback", settings.kitMode(id), id + ": one kit for every size, arranged once");
        }
        GameMode four = settings.catalog().get("fireball-knockback-1v1v1v1");
        assertEquals(Arrays.asList(1, 4), Arrays.asList(four.teams(), four.playersPerTeam()),
                "one team of four that the game plays each for themselves, as the 1v1v1");
        GameMode duo = settings.catalog().get("fireball-knockback-2v2");
        assertEquals(Arrays.asList(2, 2), Arrays.asList(duo.teams(), duo.playersPerTeam()), "in teams");
        GameMode trio = settings.catalog().get("fireball-knockback-3v3");
        assertEquals(Arrays.asList(2, 3), Arrays.asList(trio.teams(), trio.playersPerTeam()), "in teams");
        Titles.Family family = Titles.defaults().family("fireball-knockback");
        assertEquals(sizes, family.modes, "the wins of every size count for the title");
        Titles bundled = ServerSettings.readTitles(bundledConfig().getConfigurationSection("titres"));
        assertEquals(sizes, bundled.family("fireball-knockback").modes, "the config as the plugin");

        // with a party: the size clicked if it takes the party, else the smallest of the item that does
        assertTrue(QueueController.takesFunParty(settings.catalog().get("fireball-knockback"), 3));
        assertFalse(QueueController.takesFunParty(settings.catalog().get("fireball-knockback"), 2), "its one team full, or no game");
        assertFalse(QueueController.takesFunParty(four, 3));
        assertTrue(QueueController.takesFunParty(four, 4));
        for (String clicked : sizes) {
            List<GameMode> choices = clickedInGroup(settings, clicked);
            assertNull(QueueController.funTogether(choices, 1), clicked + ": alone, no party");
            assertEquals(clicked.equals("fireball-knockback-2v2") || clicked.equals("fireball-knockback-3v3") ? clicked
                    : "fireball-knockback-1v1", QueueController.funTogether(choices, 2).id(),
                    clicked + ": a party of 2 plays the 1v1, or one against one in the teams clicked");
            assertNull(QueueController.funTogether(choices, 7), clicked + ": too many for every size");
        }
        assertEquals("fireball-knockback", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-1v1"), 3).id(),
                "3 from the 1v1: the 1v1v1");
        assertEquals("fireball-knockback", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-1v1v1v1"), 3)
                .id(), "3 from the 1v1v1v1: the 1v1v1, the four of it cannot start with three");
        assertEquals("fireball-knockback-1v1v1v1",
                QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-1v1v1v1"), 4).id());
        assertEquals("fireball-knockback-2v2", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-2v2"), 4).id(),
                "4 from the 2v2: two against two");
        assertEquals("fireball-knockback-1v1v1v1", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback"), 4).id(),
                "4 from the 1v1v1: the 1v1v1v1, the first of the two sizes of four");
        assertEquals("fireball-knockback-1v1v1v1", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-1v1"), 4)
                .id());
        assertEquals("fireball-knockback-3v3", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-1v1"), 5).id(),
                "5: three against two in the 3v3");
        assertEquals("fireball-knockback-3v3", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-2v2"), 6).id());
        // 3 from the teams: the 1v1v1, not two against one (the owner, 28/11, night)
        assertEquals("fireball-knockback", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-2v2"), 3).id());
        assertEquals("fireball-knockback", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-3v3"), 3).id());
        assertEquals("fireball-knockback-3v3", QueueController.funTogether(clickedInGroup(settings, "fireball-knockback-3v3"), 4).id(),
                "4 from the 3v3: two against two in it, even");
    }

    @Test
    void refusesWrongPrivateGamesWithTeamsChosen() {
        String modes = "modes:\n  prive: {}\n  duo: {equipes: 2, joueurs-par-equipe: 2}\n  solo: {equipes: 1}\n";
        assertInvalid("parties-privees-equipes:\n  prive: {cartes: [autre]}\n" + modes, "parties-privees-equipes.prive.cartes");
        assertInvalid("parties-privees-equipes:\n  prive: {cartes: [solo]}\n" + modes, "parties-privees-equipes.prive.cartes");
        assertInvalid("parties-privees-equipes:\n  prive: {cartes: []}\n" + modes, "parties-privees-equipes.prive.cartes");
        assertInvalid("parties-privees-equipes:\n  prive: {cartes: [duo], compte-a-rebours: 0}\n" + modes,
                "parties-privees-equipes.prive.compte-a-rebours");
        assertInvalid("parties-privees-equipes:\n  autre: {cartes: [duo]}\n" + modes, "parties-privees-equipes.autre");
        assertInvalid("parties-privees-equipes:\n  prive: [duo]\n" + modes, "parties-privees-equipes.prive");
        assertInvalid("parties-privees:\n  prive: [duo]\nparties-privees-equipes:\n  prive: {cartes: [duo]}\n" + modes,
                "parties-privees-equipes.prive");
    }

    @Test
    void refusesPrivateGamesOfUnknownOrOneTeamModes() {
        assertInvalid("parties-privees:\n  prive: [solo]\nmodes:\n  prive: {}\n", "parties-privees.prive");
        assertInvalid("parties-privees:\n  prive: [solo]\nmodes:\n  prive: {}\n  solo: {equipes: 1}\n",
                "parties-privees.prive");
        assertInvalid("parties-privees:\n  autre: [solo]\nmodes:\n  solo: {}\n", "parties-privees.autre");
        assertInvalid("parties-privees:\n  prive: []\nmodes:\n  prive: {}\n", "parties-privees.prive");
    }

    private static java.util.List<String> ids(java.util.List<GameMode> modes) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (GameMode mode : modes) {
            ids.add(mode.id());
        }
        return ids;
    }

    @Test
    void translatesColours() throws Exception {
        LobbySettings settings = LobbySettings.load(yaml("modes:\n  sumo:\n    nom: '&aSumo'\n    description: [Ligne]\n"));
        assertEquals("§aSumo", settings.catalog().get("sumo").name());
        assertEquals("§7Ligne", settings.display("sumo").description().get(0));
        assertEquals(Material.PAPER, settings.display("sumo").icon(), "default icon");
    }

    @Test
    void refusesInvalidConfigs() {
        assertInvalid("monde: lobby\n", "modes");
        assertInvalid("modes:\n  Sumo:\n    nom: Sumo\n", "modes.Sumo");
        assertInvalid("modes:\n  sumo:\n    icone: PAS_UN_OBJET\n", "modes.sumo.icone");
        assertInvalid("modes:\n  sumo:\n    equipes: 1\n    classe: true\n", "modes.sumo");
        // asynchrone (Ghost Ranked): played alone only
        assertInvalid("modes:\n  sumo:\n    equipes: 2\n    classe: true\n    asynchrone: true\n", "modes.sumo");
        assertInvalid("monde: 'mon lobby'\nmodes:\n  sumo: {}\n", "monde");
        assertInvalid("file:\n  ecart-elo-secondes: 0\nmodes:\n  sumo: {}\n", "file");
        assertInvalid("titre: '&b&lUN TITRE BEAUCOUP TROP LONG POUR 1.8'\nmodes:\n  sumo: {}\n", "titre");
    }

    @Test
    void theSizesOfAGamePlayTheKitOfOneHiddenMode() throws Exception {
        LobbySettings settings = LobbySettings.load(bundledConfig());
        for (String game : Arrays.asList("invis-practice", "bed-break-simulator")) {
            assertTrue(settings.display(game).hidden(), "the kit holder is not in the selector: " + game);
            assertNotNull(settings.display(game).kit(), "it holds the kit: " + game);
            for (int defenders = 1; defenders <= 4; defenders++) {
                String size = game + "-1v" + defenders;
                ModeDisplay display = settings.display(size);
                assertEquals(game, display.kitFrom(), size);
                assertNull(display.kit(), "no kit of its own: " + size);
                assertEquals("1v" + defenders, display.format(), "1 attacker against " + defenders);
                assertEquals(defenders + 1, display.mode().playersPerTeam(), "one team of " + (defenders + 1));
                assertEquals(1, display.mode().teams());
                assertEquals(game, settings.kitMode(size), "its kit, arranged once for the four sizes");
                assertEquals(game + "/defense", settings.kitMode(size + "/defense"), "and the kit of a role");
            }
        }
        assertEquals("sumo", settings.kitMode("sumo"), "a mode without kit-de: its own kit");
        assertEquals("sumo/x", settings.kitMode("sumo/x"));
        assertNull(settings.kitMode(null));

        List<LobbySettings.Entry> ranked = settings.entriesIn("ranked");
        for (LobbySettings.Entry entry : ranked) {
            if (entry.mode != null) {
                assertFalse(entry.mode.hidden(), "no hidden mode in the selector: " + entry.mode.mode().id());
            }
        }
        List<String> groups = new ArrayList<>();
        for (LobbySettings.Entry entry : ranked) {
            if (entry.group != null) {
                groups.add(entry.group.id());
            }
        }
        assertTrue(groups.containsAll(Arrays.asList("invis", "bed-break")), "each game an item opening its sizes: " + groups);
        assertEquals(Arrays.asList("invis-practice-1v1", "invis-practice-1v2", "invis-practice-1v3", "invis-practice-1v4"),
                displayIds(settings.modesOfGroup("invis")));
        assertTrue(settings.entriesOf(Arrays.asList("invis-practice", "sumo")).size() == 1,
                "an NPC naming the holder does not show it");

        LobbySettings small = LobbySettings.load(yaml("modes:\n  base:\n    cache: true\n    kit: [STICK]\n"
                + "  base-1v2:\n    equipes: 1\n    joueurs-par-equipe: 3\n    format: 1v2\n    kit-de: base\n"));
        assertEquals("1v2", small.display("base-1v2").format());
        assertEquals("base", small.kitMode("base-1v2"));
        assertInvalid("modes:\n  base:\n    kit: [STICK]\n  autre:\n    kit: [STICK]\n    kit-de: base\n",
                "modes.autre: kit or kit-de");
        assertInvalid("modes:\n  base: {}\n  autre:\n    kit-de: base\n", "modes.autre.kit-de");
        assertInvalid("modes:\n  autre:\n    kit-de: personne\n", "modes.autre.kit-de");
        assertInvalid("modes:\n  autre:\n    format: ''\n", "modes.autre.format");
        assertInvalid("modes:\n  autre:\n    format: 1v1-to-1v4-forever\n", "modes.autre.format");
    }

    /** The one mode a config needs. */
    private static final String SUMO = "modes:\n  sumo: {}\n";
    /** The modes out of the menus on 8/12 (Abel): hidden, their code, records and stats kept. */
    static final List<String> RETIRED_8_12 = Arrays.asList("handicap-bed-fight-1v1", "handicap-bed-fight-2v2",
            "handicap-draft-bed-fight-1v1", "eco-rounds-1v1", "eco-rounds-2v2", "eco-fixed-budget-1v1", "battle-rush-1v1",
            "battle-rush-2v2", "mlg-rush-1v1", "mlg-rush-2v2", "pillar-race-1v1", "bedwars-challenges-1v1",
            "bedwars-challenges-2v2", "rbw-scenarios");

    @Test
    void aWallOfTheSelectorFollowsASelectorOnItsOwnPeriod() throws Exception {
        LobbySettings settings = LobbySettings.load(yaml("pnj:\n  choix:\n    type: selecteur\n    stats: [kills, wlr, kills]\n"
                + "    minimum-parties: {jour: 3}\nclassements:\n  mur:\n    selecteur: choix\n    periode: semaine\n" + SUMO));
        LobbyNpc wall = settings.npc("mur");
        assertEquals("choix", wall.selector());
        assertEquals(StatsPeriod.WEEK, wall.period());
        assertEquals(Collections.singletonList(Arrays.asList(BoardStat.KILLS, BoardStat.WLR)), wall.boards(), "once each");
        assertEquals(3, wall.minimumGames(StatsPeriod.DAY));
        assertEquals(LobbySettings.DEFAULT_MINIMUM_WEEK, wall.minimumGames(StatsPeriod.WEEK), "left out: the default");
        assertEquals(0, wall.minimumGames(StatsPeriod.ALL));
        assertEquals("§b§lLEADERBOARDS", settings.npc("choix").name());
        assertNull(settings.npc("choix").subtitle());
        assertInvalid("pnj:\n  choix:\n    type: selecteur\n    stats: [nope]\n" + SUMO, "pnj.choix.stats");
        assertInvalid("pnj:\n  choix:\n    type: selecteur\n    minimum-parties: {jour: -1}\n" + SUMO, "pnj.choix.minimum-parties.jour");
        assertInvalid("classements:\n  mur:\n    selecteur: personne\n    periode: jour\n" + SUMO, "classements.mur.selecteur");
        assertInvalid("pnj:\n  choix:\n    type: selecteur\nclassements:\n  mur:\n    selecteur: choix\n" + SUMO, "classements.mur:");
        assertInvalid("pnj:\n  choix:\n    type: selecteur\nclassements:\n  mur:\n    selecteur: choix\n    periode: jour\n"
                + "    tableaux: [kills]\n" + SUMO, "classements.mur:");
    }

    private static void assertInvalid(String text, String expectedStart) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> LobbySettings.load(yaml(text)));
        assertTrue(error.getMessage().startsWith(expectedStart), error.getMessage());
    }
}
