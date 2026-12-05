package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The Hall of Fame: the best ELO of each mode kept when a season ends, the ten best of each ELO, the menu, the last days. */
class HallOfFameTest {

    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CAROL = new UUID(0, 3);
    private static final List<String> RBW = Arrays.asList("ranked-1v1", "ranked-2v2");

    @Test
    void theBestOfEachModeIsKeptWhenTheSeasonEnds() throws Exception {
        PlayerStats alice = new PlayerStats(ALICE, "Alice");
        ModeStats rbw = alice.modeOrNew("ranked-2v2");
        rbw.elo = 180;
        rbw.peakElo = 240;
        ModeStats sumo = alice.modeOrNew("ranked-sumo");
        sumo.elo = 90;
        sumo.peakElo = 90;
        alice.modeOrNew("sumo");
        PlayerStats read = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(alice, 2), 3, EloLadder.DEFAULT);
        PlayerStats.SeasonResult ended = read.seasons().get(2);
        assertNotNull(ended, "season 2 ended");
        assertEquals(240, ended.elo, "the best of the season");
        assertEquals(Integer.valueOf(240), ended.peaks.get("ranked-2v2"));
        assertEquals(Integer.valueOf(90), ended.peaks.get("ranked-sumo"));
        assertFalse(ended.peaks.containsKey("sumo"), "no ELO: not kept");
        assertEquals(0, read.mode("ranked-2v2").elo, "the new season starts from 0");

        // written and read again in the new season: the same
        PlayerStats again = StatsFiles.fromYaml(ALICE, StatsFiles.toYaml(read, 3), 3, EloLadder.DEFAULT);
        assertEquals(ended.peaks, again.seasons().get(2).peaks);
        assertEquals(240, again.seasons().get(2).peak(RBW), "the modes sharing an ELO: the best of them");
        assertEquals(0, again.seasons().get(2).peak(Collections.singletonList("ranked-boxing")));
        assertTrue(new PlayerStats.SeasonResult(100, "Gold", true).peaks.isEmpty(), "a season kept before the Hall of Fame");
    }

    @Test
    void theTenBestOfAnEloTheBestFirst() {
        PlayerStats alice = player(ALICE, "Alice", "ranked-1v1", 150, 300);
        PlayerStats bob = player(BOB, "bob", "ranked-2v2", 300, 300);
        PlayerStats carol = player(CAROL, "Carol", "ranked-sumo", 500, 500);
        List<StatsBook.Row> rows = HallOfFame.ranking(Arrays.asList(carol, bob, alice), p -> HallOfFame.bestNow(p, RBW));
        assertEquals(2, rows.size(), "Carol has no RBW ELO");
        assertEquals("Alice", rows.get(0).name(), "a tie: in the order of the names");
        assertEquals(300, rows.get(0).value(), "the best of the season, not the ELO now");
        assertEquals(2, HallOfFame.placeOf(rows, BOB));
        assertEquals(0, HallOfFame.placeOf(rows, CAROL));

        // the seasons that ended, the last first; one kept before the Hall of Fame is not in it
        alice.seasons().put(2, new PlayerStats.SeasonResult(300, "Gold", true, Collections.singletonMap("ranked-1v1", 300)));
        bob.seasons().put(3, new PlayerStats.SeasonResult(200, "Silver", true, Collections.singletonMap("ranked-2v2", 200)));
        carol.seasons().put(1, new PlayerStats.SeasonResult(900, "Diamond", true));
        List<PlayerStats> all = Arrays.asList(alice, bob, carol);
        assertEquals(Arrays.asList(3, 2), HallOfFame.ended(all, 4));
        assertEquals(Collections.singletonList(2), HallOfFame.ended(all, 3), "the season now has not ended");
        assertEquals(300, HallOfFame.bestIn(alice, 2, RBW));
        assertEquals(0, HallOfFame.bestIn(alice, 3, RBW));
        HallOfFame.Ladder ladder = new HallOfFame.Ladder("RBW", org.bukkit.Material.BED, (short) 0, RBW);
        assertEquals(Collections.singletonList("RBW: Alice"), plain(HallOfFame.champions(all, Collections.singletonList(ladder), 2)));
    }

    @Test
    void theRankedEloOfTheBundledConfigEachOnce() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        try (Reader reader = new InputStreamReader(HallOfFameTest.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            yaml.load(reader);
        }
        LobbySettings settings = LobbySettings.load(yaml);
        List<HallOfFame.Ladder> ladders = HallOfFame.ladders(settings, ServerSettings.load(yaml).elo());
        Set<String> modes = new HashSet<>();
        HallOfFame.Ladder rbw = null;
        for (HallOfFame.Ladder ladder : ladders) {
            for (String mode : ladder.modes) {
                assertTrue(modes.add(mode), "in one ELO only: " + mode);
            }
            rbw = ladder.name.equals("RBW") ? ladder : rbw;
        }
        assertNotNull(rbw, "the Ranked Bedwars share the RBW ELO");
        assertTrue(rbw.modes.containsAll(Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4")));
        assertEquals(StatsMenu.rankedModes(settings).size() - 3, ladders.size(), "the four Ranked Bedwars once");
        assertTrue(ladders.size() <= HallOfFame.PER_ROW * (HallOfFame.SEASONS_ROW - 1), "they fit above the seasons");
    }

    @Test
    void theMenuLaidOutAndRead() {
        assertEquals(Collections.singletonList(4), columns(1));
        assertEquals(Arrays.asList(3, 5), columns(2), "an even count: the middle left free");
        assertEquals(Arrays.asList(1, 2, 3, 5, 6, 7), columns(6));
        assertEquals(Arrays.asList(1, 2, 3, 4, 5, 6, 7), columns(7));
        assertEquals(10, HallOfFame.slotOf(0, 6, 1));
        assertEquals(16, HallOfFame.slotOf(5, 6, 1));
        assertEquals(22, HallOfFame.slotOf(7, 8, 1), "the eighth alone in the middle of the next row");
        assertTrue(HallOfFame.slotOf(13, 14, 1) < HallOfFame.SEASONS_ROW * 9, "the ELO above the seasons");
        assertTrue(HallOfFame.SEASONS_ROW * 9 + 8 < HallOfFame.BACK_SLOT - 9, "a free row above Go back");
        assertTrue((HallOfFame.TITLE + " - Season 100").length() <= 32, "the title of a 1.8 chest");

        List<StatsBook.Row> rows = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            rows.add(new StatsBook.Row(new UUID(1, i), "Player" + i, 500 - i * 10));
        }
        EloLadder elo = EloLadder.DEFAULT;
        List<String> live = plain(HallOfFame.ladderLore(rows, new UUID(1, 11), 0, elo));
        assertEquals("Best ELO this season", live.get(0));
        assertEquals("1. Player0 - " + ChatColor.stripColor(elo.format(500)), live.get(2));
        assertEquals(2 + HallOfFame.PLACES + 2, live.size(), "ten places, then the viewer");
        assertEquals("You: #12 - " + ChatColor.stripColor(elo.format(390)), live.get(live.size() - 1));
        List<String> ended = plain(HallOfFame.ladderLore(Collections.<StatsBook.Row>emptyList(), ALICE, 2, elo));
        assertEquals(Arrays.asList("Best ELO of Season 2", "", "Nobody", "", "You: not ranked"), ended);
        assertEquals("The best players of Season 2 stay in the Hall of Fame: /halloffame", ChatColor.stripColor(HallOfFame.endedLine(2)));
    }

    @Test
    void theLastDaysOfTheSeasonAreTold() {
        Season season = new Season(2, null, LocalDate.of(2026, 12, 12), Collections.<String, Integer>emptyMap());
        assertFalse(season.endsSoon(noon(LocalDate.of(2026, 12, 4))), "8 days left");
        assertTrue(season.endsSoon(noon(LocalDate.of(2026, 12, 5))), "7 days left");
        assertTrue(season.endsSoon(noon(LocalDate.of(2026, 12, 12))), "the last day");
        assertFalse(season.endsSoon(noon(LocalDate.of(2026, 12, 13))), "ended");
        assertFalse(Season.DEFAULT.endsSoon(noon(LocalDate.of(2026, 12, 5))), "no end");
    }

    private static long noon(LocalDate day) {
        return day.atTime(12, 0).atZone(StatsPeriod.ZONE).toInstant().toEpochMilli();
    }

    private static PlayerStats player(UUID id, String name, String mode, int elo, int peak) {
        PlayerStats player = new PlayerStats(id, name);
        ModeStats stats = player.modeOrNew(mode);
        stats.elo = elo;
        stats.peakElo = peak;
        return player;
    }

    private static List<Integer> columns(int count) {
        List<Integer> columns = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            columns.add(HallOfFame.column(i, count));
        }
        return columns;
    }

    private static List<String> plain(List<String> lines) {
        List<String> plain = new ArrayList<>();
        for (String line : lines) {
            plain.add(ChatColor.stripColor(line));
        }
        return plain;
    }
}
