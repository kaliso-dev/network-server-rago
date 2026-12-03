package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The modes of the stats menu: those played first, on pages of a chest. */
class StatsMenuTest {

    private static List<String> ids(List<ModeDisplay> modes) {
        List<String> ids = new ArrayList<>();
        for (ModeDisplay display : modes) {
            ids.add(display.mode().id());
        }
        return ids;
    }

    @Test
    void theFkdrAlwaysHasTwoDecimals() {
        assertEquals("6.42", StatsMenu.fkdr(642, 100), "the plan's example");
        assertEquals("2.50", StatsMenu.fkdr(5, 2));
        assertEquals("3.00", StatsMenu.fkdr(3, 1), "a whole number shows its decimals too");
        assertEquals("0.33", StatsMenu.fkdr(1, 3));
        assertEquals("0.67", StatsMenu.fkdr(2, 3), "rounded");
        assertEquals("0.07", StatsMenu.fkdr(1, 15));
        assertEquals("5.00", StatsMenu.fkdr(5, 0), "the final kills alone without a final death");
        assertEquals("0.00", StatsMenu.fkdr(0, 0));
        assertEquals("12.05", BoardStat.hundredths(1205), "the boards' values, in hundredths");
    }

    @Test
    void theModesPlayedComeFirstAndTheHiddenOnlyOncePlayed() throws Exception {
        List<ModeDisplay> all = LobbySettings.load(LobbySettingsTest.bundledConfig()).modes();
        int hidden = 0;
        for (ModeDisplay display : all) {
            hidden += display.hidden() ? 1 : 0;
        }
        assertTrue(hidden > 0, "the bundled config has hidden modes (the events, the kits of the sizes)");

        // nothing played: every mode shown, in the order of config.yml, none hidden
        List<String> none = ids(StatsMenu.ordered(all, id -> false));
        assertEquals(all.size() - hidden, none.size());
        assertEquals(all.get(0).mode().id(), none.get(0));
        assertFalse(none.contains("invis-practice"), "the kit of the invis practice sizes is hidden");
        assertTrue(none.contains("invis-practice-1v3"));

        // the sumo and an event played: first, in the order of config.yml, then the others
        Set<String> played = new HashSet<>(Arrays.asList("event-sumo", "sumo"));
        List<String> ordered = ids(StatsMenu.ordered(all, played::contains));
        assertEquals(Arrays.asList("sumo", "event-sumo"), ordered.subList(0, 2));
        assertEquals(all.size() - hidden + 1, ordered.size());
        assertEquals(1, Collections.frequency(ordered, "sumo"));
        assertEquals(none.get(0), ordered.get(2));
    }

    @Test
    void moreModesThanAChestHoldsGoOnPages() {
        assertEquals(1, StatsMenu.pages(0));
        assertEquals(1, StatsMenu.pages(StatsMenu.PAGE_SIZE));
        assertEquals(2, StatsMenu.pages(StatsMenu.PAGE_SIZE + 1));
        assertEquals(2, StatsMenu.pages(66));
        List<Integer> modes = new ArrayList<>();
        for (int i = 0; i < 66; i++) {
            modes.add(i);
        }
        assertEquals(StatsMenu.PAGE_SIZE, StatsMenu.page(modes, 0).size());
        assertEquals(0, (int) StatsMenu.page(modes, 0).get(0));
        assertEquals(66 - StatsMenu.PAGE_SIZE, StatsMenu.page(modes, 1).size());
        assertEquals(StatsMenu.PAGE_SIZE, (int) StatsMenu.page(modes, 1).get(0));
        assertTrue(StatsMenu.page(modes, 2).isEmpty());
    }

    @Test
    void theCategoriesStandOneSlotApartInTheMiddle() {
        assertEquals(Arrays.asList(19, 21, 23, 25), list(StatsMenu.categorySlots(4)), "as the selector");
        assertEquals(Collections.singletonList(22), list(StatsMenu.categorySlots(1)));
        assertEquals(Arrays.asList(20, 22, 24), list(StatsMenu.categorySlots(3)));
        assertEquals(Arrays.asList(18, 20, 22, 24, 26), list(StatsMenu.categorySlots(5)));
        assertEquals(Arrays.asList(19, 20, 21, 23, 24, 25), list(StatsMenu.categorySlots(6)),
                "side by side above five, the middle free when even");
        assertEquals(Arrays.asList(19, 20, 21, 22, 23, 24, 25), list(StatsMenu.categorySlots(7)));
        assertEquals(Arrays.asList(18, 19, 20, 21, 23, 24, 25, 26), list(StatsMenu.categorySlots(8)));
        assertEquals(Arrays.asList(18, 19, 20, 21, 22, 23, 24, 25, 26, 31), list(StatsMenu.categorySlots(10)),
                "more than a row: the next row, centred");
    }

    @Test
    void aRowOfSpaceUnderTheCategories() {
        assertEquals(4, StatsMenu.categoryRows(StatsMenu.categorySlots(6)), "head, space, categories, space");
        assertEquals(4, StatsMenu.categoryRows(StatsMenu.categorySlots(1)));
        assertEquals(5, StatsMenu.categoryRows(StatsMenu.categorySlots(10)));
    }

    @Test
    void theModesSharingAnEloShowItOnce() {
        // Abel, 3/12: two Ranked Bedwars ELOs, the Classique 1v1/2v2/3v3/4v4 one, the 1v1 RBW's
        gg.rago.game.GameMode one = new gg.rago.game.GameMode("ranked-classic-1v1", "Ranked Bedwars 1v1", 2, 1, true);
        gg.rago.game.GameMode two = new gg.rago.game.GameMode("ranked-2v2", "Ranked Bedwars 2v2", 2, 2, true);
        gg.rago.game.GameMode three = new gg.rago.game.GameMode("ranked-3v3", "Ranked Bedwars 3v3", 2, 3, true);
        gg.rago.game.GameMode four = new gg.rago.game.GameMode("ranked-4v4", "Ranked Bedwars 4v4", 2, 4, true);
        gg.rago.game.GameMode rbw = new gg.rago.game.GameMode("ranked-1v1", "Ranked Bedwars 1v1 RBW", 2, 1, true);
        gg.rago.game.GameMode sumo = new gg.rago.game.GameMode("ranked-sumo", "Ranked Sumo", 2, 1, true);
        List<gg.rago.game.GameMode> ranked = Arrays.asList(one, two, three, four, rbw, sumo);
        EloLadder ladder = EloLadder.DEFAULT.withSharing(Collections.singletonList(
                Arrays.asList("ranked-classic-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4")));
        assertEquals(Arrays.asList(one, rbw, sumo), StatsMenu.rankedRatings(ranked, ladder));
        assertEquals("1v1/2v2/3v3/4v4", StatsMenu.ratingShortName(three, ranked, ladder));
        assertEquals("1v1 RBW", StatsMenu.ratingShortName(rbw, ranked, ladder));
        assertEquals("Sumo", StatsMenu.ratingShortName(sumo, ranked, ladder));
        assertEquals("Ranked Bedwars 1v1/2v2/3v3/4v4", StatsMenu.ratingName(four, ranked, ladder));
        assertEquals("Ranked Bedwars 1v1 RBW", StatsMenu.ratingName(rbw, ranked, ladder));
        assertEquals("Ranked Sumo", StatsMenu.ratingName(sumo, ranked, ladder));
        assertTrue(StatsMenu.sharesElo(one, ranked, ladder));
        assertFalse(StatsMenu.sharesElo(rbw, ranked, ladder));
        assertFalse(StatsMenu.sharesElo(sumo, ranked, ladder));
        assertEquals(ranked, StatsMenu.rankedRatings(ranked, EloLadder.DEFAULT), "without elo.partage: each its own");
        // Abel, 3/12: "Renomme 1v1/2v2/3v3/4v4 RBW ELO en just RBW ELO" (elo.noms-partage)
        EloLadder named = EloLadder.DEFAULT.withSharing(Collections.singletonList(
                Arrays.asList("ranked-classic-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4")),
                Collections.singletonMap("ranked-classic-1v1", "RBW"));
        assertEquals("RBW", StatsMenu.ratingShortName(three, ranked, named));
        assertEquals("RBW", StatsMenu.ratingName(one, ranked, named));
        assertEquals("1v1 RBW", StatsMenu.ratingShortName(rbw, ranked, named));
        assertEquals("Ranked Bedwars 1v1 RBW", StatsMenu.ratingName(rbw, ranked, named));
        assertEquals("Sumo", StatsMenu.ratingShortName(sumo, ranked, named));
        assertEquals(Arrays.asList(one, rbw, sumo), StatsMenu.rankedRatings(ranked, named));
    }

    private static List<Integer> list(int[] slots) {
        List<Integer> list = new ArrayList<>();
        for (int slot : slots) {
            list.add(slot);
        }
        return list;
    }

    @Test
    void eachModeIsInItsCategory() throws Exception {
        LobbySettings settings = LobbySettings.load(LobbySettingsTest.bundledConfig());
        List<String> categories = new ArrayList<>();
        for (ModeCategory category : settings.categories()) {
            categories.add(category.id());
        }
        assertEquals(Arrays.asList("entrainement", "ranked", "duels", "arenes", "fun", "trois-joueurs", "double", "classe"),
                categories);
        assertTrue(StatsMenu.modesOf(settings.modes(), "trois-joueurs", categories).isEmpty(),
                "3 Players shows modes of the Duels and the RBW modes (aussi:), none of its own");
        List<String> buttons = new ArrayList<>();
        for (ModeCategory category : StatsMenu.withModes(settings.categories(), settings.modes())) {
            buttons.add(category.id());
        }
        assertEquals(Arrays.asList("entrainement", "ranked", "duels", "arenes", "classe"), buttons,
                "no button for 3 Players nor Double: the stats of their modes are in their categories; Ranked (plan 3.7)"
                + " holds the ranked modes; none for FUN PRACTICE, out of the stats (Abel, 29/11)");
        assertTrue(StatsMenu.modesOf(settings.modes(), "double", categories).isEmpty(), "Double has no modes of its own");
        assertTrue(StatsMenu.modesOf(settings.modes(), StatsMenu.OTHER, categories).stream()
                .noneMatch(display -> "fun".equals(display.category())), "nor are its modes in Other modes");
        java.util.Set<String> out = settings.outOfStats();
        assertTrue(out.contains("fireball-knockback") && out.contains("ctf-bridge-2v2") && out.contains("parkour-duel"), out.toString());
        assertFalse(out.contains("sumo") || out.contains("bed-fight-2v2"), out.toString());
        List<String> ranked = ids(StatsMenu.modesOf(settings.modes(), "classe", categories));
        assertTrue(ranked.containsAll(Arrays.asList("ranked-1v1", "ranked-sumo", "ranked-bed-fight-1v1")), ranked.toString());
        assertFalse(ids(StatsMenu.modesOf(settings.modes(), "ranked", categories)).contains("ranked-1v1"),
                "Ranked Bedwars left RBW Modes for Ranked");
        List<String> fun = ids(StatsMenu.modesOf(settings.modes(), "fun", categories));
        assertTrue(fun.contains("fireball-knockback") && fun.contains("snowball-spleef") && fun.contains("parkour-duel"),
                fun.toString());
        List<String> duels = ids(StatsMenu.modesOf(settings.modes(), "duels", categories));
        assertTrue(duels.contains("sumo"));
        assertFalse(duels.contains("ffa"));
        assertTrue(ids(StatsMenu.modesOf(settings.modes(), "arenes", categories)).contains("ffa"));
        int each = 0;
        for (String category : categories) {
            each += StatsMenu.modesOf(settings.modes(), category, categories).size();
        }
        assertEquals(settings.modes().size(), each, "every mode in one category");
        assertTrue(StatsMenu.modesOf(settings.modes(), StatsMenu.OTHER, categories).isEmpty(),
                "the bundled modes all have a category of the selector");
    }

    @Test
    void aCategorySumsItsModes() {
        ModeStats sumo = new ModeStats();
        sumo.wins = 3;
        sumo.losses = 1;
        sumo.kills = 9;
        sumo.deaths = 4;
        sumo.bestStreak = 3;
        ModeStats bedFight = new ModeStats();
        bedFight.wins = 2;
        bedFight.losses = 2;
        bedFight.draws = 1;
        bedFight.finalKills = 5;
        bedFight.finalDeaths = 2;
        bedFight.beds = 4;
        bedFight.bestStreak = 2;
        ModeStats untouched = new ModeStats();
        StatsMenu.Totals totals = StatsMenu.totals(Arrays.asList(sumo, null, bedFight, untouched), "2026-11-21", "2026-W47");
        assertEquals(5, totals.wins);
        assertEquals(3, totals.losses);
        assertEquals(9, totals.games(), "the draws are played too");
        assertEquals(9, totals.kills);
        assertEquals(4, totals.deaths);
        assertEquals(5, totals.finalKills);
        assertEquals(2, totals.finalDeaths);
        assertEquals(4, totals.beds);
        assertEquals(3, totals.bestStreak, "the best of the modes, not their sum");
        assertEquals(2, totals.played, "a mode without a game is not played");
    }
}
