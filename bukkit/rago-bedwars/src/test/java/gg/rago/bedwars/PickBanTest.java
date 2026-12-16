package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/**
 * Pick &amp; Ban Bed Fight without a server: the order of the draft, its exclusive picks, the item a turn
 * run out of time takes, the settings, the numbers of the items for the balance, the slots of the
 * menu, who of a side chooses.
 */
class PickBanTest {

    private static final List<PickBanItem> ALL = Arrays.asList(PickBanItem.values());
    private static final String MODE = "pick-ban-bed-fight-1v1";

    @Test
    void theSidesBanInTurnThenPickInASnake() {
        assertEquals("[A ban, B ban, A ban, B ban, A pick, B pick, B pick, A pick, A pick, B pick]",
                PickBanDraft.order(2, 2, 3).toString(), "as an esports draft: B answers A's first pick twice");
        List<Integer> ofSide = new ArrayList<>();
        for (PickBanDraft.Step step : PickBanDraft.order(2, 2, 3)) {
            ofSide.add(step.ofSide);
        }
        assertEquals(Arrays.asList(0, 0, 1, 1, 2, 2, 3, 3, 4, 4), ofSide, "each side's turns counted from 0");
        assertEquals("[A ban, B ban, A pick, B pick, B pick, A pick, A pick, B pick, B pick, A pick]",
                PickBanDraft.order(2, 1, 4).toString());
        assertEquals("[A pick, B pick]", PickBanDraft.order(2, 0, 1).toString(), "no ban");
        assertEquals("[A ban, A ban, A pick, A pick, A pick]", PickBanDraft.order(1, 2, 3).toString(),
                "one side (a /forcestart alone): its bans, then its picks");
        assertThrows(IllegalArgumentException.class, () -> new PickBanDraft(ALL, 3, 2, 3), "two sides at most");
        assertThrows(IllegalArgumentException.class, () -> new PickBanDraft(ALL.subList(0, 9), 2, 2, 3),
                "a pool for every turn");
    }

    /** A whole draft of the default rules: A bans Recall and TNT, B Sonar and Decoy; A picks the pearl first. */
    private static PickBanDraft played() {
        PickBanDraft draft = new PickBanDraft(ALL, 2, 2, 3);
        draft.choose(0, PickBanItem.RECALL);
        draft.choose(1, PickBanItem.SONAR);
        draft.choose(0, PickBanItem.TNT);
        draft.choose(1, PickBanItem.DECOY);
        draft.choose(0, PickBanItem.ENDER_PEARL);
        draft.choose(1, PickBanItem.FIREBALL);
        draft.choose(1, PickBanItem.WIND_CHARGE);
        draft.choose(0, PickBanItem.BED_LOCK);
        draft.choose(0, PickBanItem.GRAPPLE_ROD);
        draft.choose(1, PickBanItem.SMOKE_BOMB);
        return draft;
    }

    @Test
    void aBanOrAPickTakesTheItemOutForBothSides() {
        PickBanDraft draft = new PickBanDraft(ALL, 2, 2, 3);
        assertEquals(ALL, draft.available(), "the whole pool to start");
        assertEquals("It is not your turn.", draft.refused(1, PickBanItem.TNT), "A bans first");
        assertTrue(draft.choose(0, PickBanItem.RECALL).ban);
        assertEquals(Integer.valueOf(0), draft.bannedBy(PickBanItem.RECALL));
        assertEquals("Recall is banned.", draft.refused(1, PickBanItem.RECALL), "a ban is out for the other side too");
        draft.choose(1, PickBanItem.SONAR);
        draft.choose(0, PickBanItem.TNT);
        draft.choose(1, PickBanItem.DECOY);
        assertNull(draft.firstPick());
        PickBanDraft.Step pick = draft.current();
        assertFalse(pick.ban);
        assertEquals(0, pick.side, "the side that banned first picks first");
        draft.choose(0, PickBanItem.ENDER_PEARL);
        assertEquals(PickBanItem.ENDER_PEARL, draft.firstPick());
        assertEquals("Ender Pearl is picked already.", draft.refused(1, PickBanItem.ENDER_PEARL),
                "exclusive: each item in play is one side's");
        assertThrows(IllegalStateException.class, () -> draft.choose(1, PickBanItem.ENDER_PEARL));
        draft.choose(1, PickBanItem.FIREBALL);
        draft.choose(1, PickBanItem.WIND_CHARGE);
        draft.choose(0, PickBanItem.BED_LOCK);
        draft.choose(0, PickBanItem.GRAPPLE_ROD);
        assertEquals(0, draft.turnsLeft(0));
        assertEquals(1, draft.turnsLeft(1), "B has the last pick, an answer to all it saw");
        draft.choose(1, PickBanItem.SMOKE_BOMB);
        assertTrue(draft.isDone());
        assertNull(draft.current());
        assertEquals("The draft is over.", draft.refused(0, PickBanItem.LAUNCH_PAD));
        assertEquals(Arrays.asList(PickBanItem.ENDER_PEARL, PickBanItem.BED_LOCK, PickBanItem.GRAPPLE_ROD), draft.picks(0));
        assertEquals(Arrays.asList(PickBanItem.FIREBALL, PickBanItem.WIND_CHARGE, PickBanItem.SMOKE_BOMB), draft.picks(1));
        assertEquals(Arrays.asList(PickBanItem.RECALL, PickBanItem.TNT), draft.bans(0));
        assertEquals(Arrays.asList(PickBanItem.SONAR, PickBanItem.DECOY), draft.bans(1));
        assertEquals(Collections.singletonList(PickBanItem.LAUNCH_PAD), draft.available(), "eleven items, ten turns");
        assertEquals(10, draft.stepsDone());
        PickBanDraft small = new PickBanDraft(Arrays.asList(PickBanItem.FIREBALL, PickBanItem.ENDER_PEARL), 1, 0, 1);
        assertEquals("TNT is not in this draft.", small.refused(0, PickBanItem.TNT));
    }

    @Test
    void aTurnOutOfTimeTakesTheSuggestionElseAnItemLeft() {
        PickBanDraft draft = new PickBanDraft(Arrays.asList(PickBanItem.ENDER_PEARL, PickBanItem.WIND_CHARGE,
                PickBanItem.LAUNCH_PAD, PickBanItem.GRAPPLE_ROD), 2, 0, 2);
        assertEquals(PickBanItem.WIND_CHARGE, draft.fallback(PickBanItem.WIND_CHARGE, new Random(1)), "the teammate's suggestion");
        draft.choose(0, PickBanItem.WIND_CHARGE);
        Set<PickBanItem> drawn = new HashSet<>();
        for (int seed = 0; seed < 60; seed++) {
            PickBanItem item = draft.fallback(PickBanItem.WIND_CHARGE, new Random(seed));
            assertNotEquals(PickBanItem.WIND_CHARGE, item, "a suggestion taken meanwhile: drawn among those left");
            assertTrue(draft.available(item));
            drawn.add(item);
        }
        assertEquals(3, drawn.size(), "any of those left");
        assertTrue(draft.available(draft.fallback(null, new Random(2))));
    }

    @Test
    void ofASideTheTurnsGoToEachPlayerInTurn() {
        List<String> two = Arrays.asList("first", "second");
        List<String> choosers = new ArrayList<>();
        for (PickBanDraft.Step step : PickBanDraft.order(2, 2, 3)) {
            if (step.side == 0) {
                choosers.add(PickBanGame.chooserOf(two, step));
            }
        }
        assertEquals(Arrays.asList("first", "second", "first", "second", "first"), choosers, "2v2: each in turn");
        for (PickBanDraft.Step step : PickBanDraft.order(2, 2, 3)) {
            assertEquals("alone", PickBanGame.chooserOf(Collections.singletonList("alone"), step), "1v1: all of them");
        }
    }

    private static YamlConfiguration bundled() throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/resources/config.yml"),
                StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    private static YamlConfiguration yaml(String text) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(text);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        return config;
    }

    @Test
    void theBundledConfigPlaysTheDefaultDraftOnItsOwnMaps() throws Exception {
        BedwarsSettings settings = BedwarsSettings.read(bundled());
        for (String mode : Arrays.asList("pick-ban-bed-fight-1v1", "pick-ban-bed-fight-2v2")) {
            assertEquals(BedwarsSettings.Kind.PICK_BAN, settings.kind(mode), mode);
            assertEquals(Arrays.asList(RagoArsenalMap.WORLD, RagoReefMap.WORLD), settings.mapsOf(mode), mode);
            assertFalse(settings.allForges(mode) || settings.allShops(mode), mode + ": no economy");
        }
        assertTrue(settings.playsMap(RagoArsenalMap.WORLD) && settings.playsMap(RagoReefMap.WORLD),
                "the maps are made the first time they are played");
        BedwarsSettings.PickBanRules rules = settings.pickBan();
        BedwarsSettings.PickBanRules base = BedwarsSettings.PickBanRules.DEFAULT;
        assertEquals(base.pool, rules.pool, "the eleven items");
        assertEquals(ALL, rules.pool);
        assertEquals(2, rules.bans);
        assertEquals(3, rules.picks);
        assertEquals(7, rules.turnSeconds);
        assertEquals(3, rules.awaySeconds);
        assertEquals(2, rules.missedTurns);
        for (PickBanItem item : PickBanItem.values()) {
            assertEquals(item.defaultAmount, rules.amount(item), item + ": the bundled amounts are the defaults");
            assertEquals(base.amount(item), BedwarsSettings.pickBan(yaml("")).amount(item), item.id);
        }
        assertEquals(2, rules.amount(PickBanItem.FIREBALL), "fireballs by two");
        assertEquals(1, rules.amount(PickBanItem.RECALL), "one Recall");
        assertEquals(1, BedwarsSettings.PickBanRules.most(PickBanItem.BED_LOCK), "one Bed Lock a life at most");
        assertEquals(2, BedwarsSettings.PickBanRules.most(PickBanItem.GRAPPLE_ROD));
        assertEquals(16, BedwarsSettings.PickBanRules.most(PickBanItem.FIREBALL));
        assertEquals(2 * (rules.bans + rules.picks), PickBanDraft.order(2, rules.bans, rules.picks).size());
    }

    @Test
    void theDraftSettingsStayInBounds() {
        BedwarsSettings.PickBanRules custom = BedwarsSettings.pickBan(yaml("pick-ban:\n"
                + "  objets: [ender_pearl, Fireball, tnt, wind-charge]\n  bans: 0\n  choix: 2\n  secondes-tour: 10\n"
                + "  secondes-absent: 10\n  quantites:\n    fireball: 4\n    grapple_rod: 2\n"));
        assertEquals(Arrays.asList(PickBanItem.ENDER_PEARL, PickBanItem.FIREBALL, PickBanItem.TNT, PickBanItem.WIND_CHARGE),
                custom.pool, "ids in any case, - for _");
        assertEquals(0, custom.bans);
        assertEquals(2, custom.picks);
        assertEquals(10, custom.awaySeconds);
        assertEquals(4, custom.amount(PickBanItem.FIREBALL));
        assertEquals(2, custom.amount(PickBanItem.GRAPPLE_ROD));
        assertEquals(1, custom.amount(PickBanItem.TNT), "not given: its default");
        assertProblem("pick-ban:\n  objets: [tnt, nothing, fireball, ender_pearl]\n  bans: 0\n  choix: 1\n", "pick-ban.objets");
        assertProblem("pick-ban:\n  objets: [tnt, tnt, fireball, ender_pearl]\n  bans: 0\n  choix: 1\n", "pick-ban.objets");
        assertProblem("pick-ban:\n  objets: [tnt, fireball, ender_pearl]\n", "pick-ban.objets");
        assertProblem("pick-ban:\n  bans: 4\n", "pick-ban.bans");
        assertProblem("pick-ban:\n  choix: 0\n", "pick-ban.choix");
        assertProblem("pick-ban:\n  bans: 3\n  choix: 3\n", "pick-ban.objets");
        assertProblem("pick-ban:\n  secondes-tour: 2\n", "pick-ban.secondes-tour");
        assertProblem("pick-ban:\n  secondes-tour: 5\n  secondes-absent: 6\n", "pick-ban.secondes-absent");
        assertProblem("pick-ban:\n  tours-manques: 0\n", "pick-ban.tours-manques");
        assertProblem("pick-ban:\n  quantites:\n    bed_lock: 2\n", "pick-ban.quantites.bed_lock");
        assertProblem("pick-ban:\n  quantites:\n    grapple_rod: 3\n", "pick-ban.quantites.grapple_rod");
        assertProblem("pick-ban:\n  quantites:\n    tnt: 17\n", "pick-ban.quantites.tnt");
        assertProblem("pick-ban:\n  quantites:\n    sonar: 0\n", "pick-ban.quantites.sonar");
        assertProblem("pick-ban:\n  quantites:\n    nothing: 1\n", "pick-ban.quantites");
    }

    private static void assertProblem(String text, String setting) {
        YamlConfiguration config = yaml(text);
        IllegalArgumentException problem = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.pickBan(config),
                text);
        assertTrue(problem.getMessage().startsWith(setting), problem.getMessage());
    }

    @Test
    void theNumbersOfEachItemForTheBalance() throws Exception {
        PickBanStats stats = new PickBanStats(null, null, null);
        stats.add(MODE, played(), 0);
        assertEquals(1, stats.games(MODE));
        PickBanStats.Counts pearl = stats.counts(MODE, PickBanItem.ENDER_PEARL);
        assertEquals(1, pearl.picks);
        assertEquals(1, pearl.firstPicks, "the first pick of the draft");
        assertEquals(1, pearl.wins, "picked by the side that won");
        assertEquals(1, stats.counts(MODE, PickBanItem.FIREBALL).losses, "picked by the side that lost");
        assertEquals(1, stats.counts(MODE, PickBanItem.RECALL).bans);
        assertTrue(stats.counts(MODE, PickBanItem.LAUNCH_PAD).isEmpty(), "neither banned nor picked");
        stats.add(MODE, played(), -1);
        assertEquals(2, stats.games(MODE));
        assertEquals(1, stats.counts(MODE, PickBanItem.ENDER_PEARL).draws, "a draw");
        assertEquals(1, stats.counts(MODE, PickBanItem.FIREBALL).draws);
        assertEquals(Collections.singletonList(MODE), stats.modes());
        // written and read back the same
        String text = stats.toYaml();
        assertTrue(text.contains("first-picks: 2"), text);
        PickBanStats again = new PickBanStats(null, null, null);
        assertEquals(0, again.read(text));
        assertEquals(text, again.toYaml());
        assertEquals(2, again.counts(MODE, PickBanItem.RECALL).bans);
        // a file with lines it cannot read: those left out, the rest kept
        PickBanStats damaged = new PickBanStats(null, null, null);
        assertEquals(3, damaged.read("modes:\n  " + MODE + ":\n    games: many\n    items:\n      nothing:\n        bans: 1\n"
                + "      tnt:\n        bans: -1\n        picks: 2\n"));
        assertEquals(2, damaged.counts(MODE, PickBanItem.TNT).picks);
        assertEquals(0, damaged.counts(MODE, PickBanItem.TNT).bans);
        assertEquals(0, new PickBanStats(null, null, null).read(""), "an empty file");
        // as /pickban shows them: the most picked first
        List<String> report = stats.report(MODE);
        assertEquals(1 + ALL.size(), report.size());
        assertTrue(ChatColor.stripColor(report.get(0)).endsWith(": 2 games"), report.get(0));
        String first = ChatColor.stripColor(report.get(1));
        assertTrue(first.startsWith("Ender Pearl: pick 100%, ban 0%, win 100% (1-0-1), first pick 2")
                || first.startsWith("Bed Lock: pick 100%"), first);
        assertTrue(ChatColor.stripColor(report.get(report.size() - 1)).startsWith("Launch Pad: pick 0%, ban 0%, win -"),
                "never picked nor banned: last, no win rate");
        assertEquals(2, new PickBanStats(null, null, null).report("nothing").size(), "no game yet");
        assertEquals("33%", PickBanStats.percent(1, 3));
        assertEquals("-", PickBanStats.percent(0, 0));
        assertEquals(MODE, PickBanStats.modeNamed(stats.modes(), " Pick-Ban-Bed-Fight-1V1 "));
        assertNull(PickBanStats.modeNamed(stats.modes(), "bed-fight-1v1"));
    }

    @Test
    void theMenuShowsEachFamilyOnItsRowAndThePicksAndBansAtTheTop() {
        Map<Integer, PickBanItem> slots = PickBanMenu.poolSlots(ALL);
        assertEquals(ALL.size(), slots.size(), "every item of the pool");
        assertEquals(new HashSet<>(ALL), new HashSet<>(slots.values()));
        for (Map.Entry<Integer, PickBanItem> entry : slots.entrySet()) {
            int slot = entry.getKey();
            PickBanItem item = entry.getValue();
            assertEquals(PickBanMenu.familySlot(item.family) / 9, slot / 9, item + ": on the row of its family");
            assertTrue(slot % 9 >= 1, item + ": after the label of its family");
            assertTrue(slot >= 18 && slot < PickBanMenu.OWN_TEAM, item + ": between the drafts and the bottom row");
        }
        assertEquals(Arrays.asList(20, 22, 24, 26), slotsOf(slots, PickBanItem.Family.MOVEMENT), "four: columns 2, 4, 6, 8");
        assertEquals(Arrays.asList(30, 32, 34), slotsOf(slots, PickBanItem.Family.SIEGE), "three: columns 3, 5, 7");
        assertEquals(Collections.singletonList(23),
                slotsOf(PickBanMenu.poolSlots(Collections.singletonList(PickBanItem.ENDER_PEARL)), PickBanItem.Family.MOVEMENT),
                "one: in the middle");
        Set<Integer> top = new HashSet<>(Arrays.asList(PickBanMenu.CLOCK, PickBanMenu.ORDER));
        for (int i = 0; i < PickBanMenu.MOST_PICKS; i++) {
            assertTrue(top.add(PickBanMenu.pickSlot(true, i)), "the picks of the viewer's side, from the left");
            assertTrue(top.add(PickBanMenu.pickSlot(false, i)), "the other side's, from the right");
        }
        for (int i = 0; i < PickBanMenu.MOST_BANS; i++) {
            assertTrue(top.add(PickBanMenu.banSlot(true, i)));
            assertTrue(top.add(PickBanMenu.banSlot(false, i)));
        }
        for (int slot : top) {
            assertTrue(slot < 18, "the two top rows: " + slot);
        }
        assertEquals(PickBanMenu.SIZE - 9, PickBanMenu.OWN_TEAM);
        assertEquals(PickBanMenu.SIZE - 1, PickBanMenu.ENEMY_TEAM);
    }

    private static List<Integer> slotsOf(Map<Integer, PickBanItem> slots, PickBanItem.Family family) {
        List<Integer> of = new ArrayList<>();
        for (Map.Entry<Integer, PickBanItem> entry : slots.entrySet()) {
            if (entry.getValue().family == family) {
                of.add(entry.getKey());
            }
        }
        Collections.sort(of);
        return of;
    }

    @Test
    void theItemsHaveTheirIdsNamesAndFamilies() {
        assertEquals(11, ALL.size(), "the eight new items, the pearl, the fireball and TNT");
        Set<String> ids = new HashSet<>(PickBanItem.ids());
        assertEquals(ALL.size(), ids.size(), "an id each");
        for (PickBanItem item : ALL) {
            assertEquals(item, PickBanItem.byId(item.id.toUpperCase().replace('_', '-')), item + ": any case, - for _");
            assertTrue(item.defaultAmount >= 1 && item.defaultAmount <= BedwarsSettings.PickBanRules.most(item), item.id);
            assertTrue(item.shortName.length() <= 8, item + ": short enough for the sidebar");
        }
        assertNull(PickBanItem.byId("diamond_sword"));
        assertNull(PickBanItem.byId(null));
        assertEquals("-", PickBanItem.shortNames(Collections.<PickBanItem>emptyList()));
        assertEquals("Pearl, TNT", PickBanItem.shortNames(Arrays.asList(PickBanItem.ENDER_PEARL, PickBanItem.TNT)));
        assertEquals("none", PickBanItem.labels(Collections.<PickBanItem>emptyList()));
        for (PickBanItem.Family family : PickBanItem.Family.values()) {
            boolean some = false;
            for (PickBanItem item : ALL) {
                some |= item.family == family;
            }
            assertTrue(some, family + ": not empty");
        }
    }
}
