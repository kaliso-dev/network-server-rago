package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.AscentRun.Boon;
import gg.rago.practice.AscentRun.Floor;
import gg.rago.practice.AscentRun.Kind;
import gg.rago.practice.AscentRun.Plan;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Ascent (the advanced list of modes, item 9): its seeds, its plans, its boons, its score, its boards. */
class AscentRunTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 22);
    private static final int SEEDS_TRIED = 400;

    private static List<Boon> picks(Boon... boons) {
        return Arrays.asList(boons);
    }

    @Test
    void aSeedReadsAsFiveCharactersAndBack() {
        assertEquals("00000", AscentRun.code(0));
        assertEquals("ZZZZZ", AscentRun.code(AscentRun.SEEDS - 1), "the last seed: 36^5 - 1");
        assertEquals(AscentRun.SEEDS, 36 * 36 * 36 * 36 * 36);
        Random random = new Random(7);
        for (int i = 0; i < 1000; i++) {
            int seed = AscentRun.randomSeed(random);
            assertTrue(seed >= 0 && seed < AscentRun.SEEDS);
            String code = AscentRun.code(seed);
            assertEquals(AscentRun.SEED_LENGTH, code.length(), code);
            assertEquals(seed, AscentRun.parse(code));
            assertEquals(seed, AscentRun.parse(code.toLowerCase(java.util.Locale.ROOT)), "typed in lower case too");
        }
        assertEquals(36, AscentRun.parse("10"), "a short code is a seed too");
        for (String wrong : new String[] {null, "", "K3J9QX", "K3J!Q", "K 3J9", "-1"}) {
            assertEquals(-1, AscentRun.parse(wrong), String.valueOf(wrong));
        }
    }

    @Test
    void theTowerOfADayIsTheSameForEveryoneAndChangesEachDay() {
        Plan one = AscentRun.daily(DAY);
        Plan two = AscentRun.daily(LocalDate.of(2026, 12, 22));
        assertEquals(one.seed, two.seed);
        assertEquals(DAY, one.day);
        assertTrue(one.ranked(), "on the board of the day");
        for (int n = 1; n <= AscentRun.FLOORS; n++) {
            assertEquals(one.floor(n).kind, two.floor(n).kind);
            assertEquals(one.floor(n).detail(), two.floor(n).detail());
        }
        for (int n = 1; n < AscentRun.FLOORS; n++) {
            assertEquals(one.offersAfter(n), two.offersAfter(n));
        }
        Set<Integer> seeds = new HashSet<>();
        Set<List<Kind>> towers = new HashSet<>();
        for (int day = 0; day < 60; day++) {
            Plan plan = AscentRun.daily(DAY.plusDays(day));
            seeds.add(plan.seed);
            towers.add(kinds(plan));
        }
        assertEquals(60, seeds.size(), "a new seed each day");
        assertTrue(towers.size() > 40, "and nearly always a new order of floors: " + towers.size());
        Plan practice = AscentRun.plan(one.seed, null);
        assertFalse(practice.ranked(), "a practice seed: off the boards");
        assertEquals(kinds(one), kinds(practice), "the tower of the day, as a practice seed");
    }

    private static List<Kind> kinds(Plan plan) {
        List<Kind> kinds = new ArrayList<>();
        for (Floor floor : plan.floors) {
            kinds.add(floor.kind);
        }
        return kinds;
    }

    @Test
    void tenFloorsEveryDrillAnOpenerFirstABossLastNeverTwiceInARow() {
        List<Kind> openers = Arrays.asList(Kind.BRIDGE, Kind.EXTEND, Kind.CLUTCH);
        List<Kind> bosses = Arrays.asList(Kind.DUEL, Kind.BED_DEFENSE);
        Map<Kind, Integer> firsts = new EnumMap<>(Kind.class);
        Map<Kind, Integer> lasts = new EnumMap<>(Kind.class);
        for (int seed = 0; seed < SEEDS_TRIED; seed++) {
            Plan plan = AscentRun.plan(seed * 7919, null);
            assertEquals(AscentRun.FLOORS, plan.floors.size());
            List<Kind> kinds = kinds(plan);
            assertTrue(openers.contains(kinds.get(0)), seed + ": an opener first, " + kinds);
            assertTrue(bosses.contains(kinds.get(AscentRun.FLOORS - 1)), seed + ": a boss last, " + kinds);
            assertEquals(EnumSet.allOf(Kind.class), EnumSet.copyOf(kinds), seed + ": every drill once at least, " + kinds);
            assertTrue(AscentRun.noRepeat(kinds), seed + ": never the same twice in a row, " + kinds);
            for (int n = 1; n <= AscentRun.FLOORS; n++) {
                Floor floor = plan.floor(n);
                assertEquals(n, floor.number);
                assertEquals(n - 1, floor.tier, "the tier: 0 the first floor, 9 the last");
                assertTrue(floor.seconds > 0, floor.title());
                assertTrue(floor.title().startsWith("Floor " + n + ": "), floor.title());
                assertFalse(floor.detail().isEmpty(), floor.title());
            }
            firsts.merge(kinds.get(0), 1, Integer::sum);
            lasts.merge(kinds.get(AscentRun.FLOORS - 1), 1, Integer::sum);
        }
        assertEquals(3, firsts.size(), "each opener comes first some days: " + firsts);
        assertEquals(2, lasts.size(), "each boss comes last some days: " + lasts);
        assertFalse(AscentRun.noRepeat(Arrays.asList(Kind.BRIDGE, Kind.CLUTCH, Kind.CLUTCH)));
    }

    @Test
    void theFloorsGetHarderAndStayInTheTrainingsRanges() {
        Random random = new Random(3);
        for (int round = 0; round < 50; round++) {
            for (int tier = 0; tier < AscentRun.FLOORS; tier++) {
                Floor bridge = AscentRun.floor(tier + 1, Kind.BRIDGE, tier, random);
                assertTrue(bridge.gaps[0] >= 12 && bridge.gaps[0] <= 32, "the lengths of the timed bridge: " + bridge.gaps[0]);
                assertTrue(bridge.rises[0] == 0 || tier >= 4, "uphill from floor 5 only");
                Floor clutch = AscentRun.floor(tier + 1, Kind.CLUTCH, tier, random);
                assertTrue(clutch.knockback >= 3 && clutch.knockback <= 5, "the clutch training's knockback");
                assertTrue(clutch.hits >= 1 && clutch.hits <= 3);
                assertEquals(clutch.clutches, clutch.turns.length);
                for (double turn : clutch.turns) {
                    assertTrue(Math.abs(turn) <= AscentRun.TURN);
                }
                Floor extend = AscentRun.floor(tier + 1, Kind.EXTEND, tier, random);
                for (int jump : extend.gaps) {
                    assertTrue(jump >= 0 && jump < ExtendTraining.JUMPS.length && jump < AscentRun.EXTEND_JUMPS, "a jump of Extend practice");
                }
                Floor method = AscentRun.floor(tier + 1, Kind.BLOCK_METHOD, tier, random);
                assertTrue(method.technique >= 0 && method.technique < AscentRun.TECHNIQUES);
                assertTrue(method.technique < BlockPatterns.TECHNIQUES.length, "a technique of Block Pattern Practice");
                Floor duel = AscentRun.floor(tier + 1, Kind.DUEL, tier, random);
                assertTrue(duel.level >= 0 && duel.level < ComboAi.LEVELS.length);
                assertTrue(duel.radius >= 4 && duel.radius <= 6);
                Floor fireball = AscentRun.floor(tier + 1, Kind.FIREBALL, tier, random);
                for (int i = 0; i < fireball.gaps.length; i++) {
                    assertTrue(fireball.gaps[i] == 0 ? fireball.rises[i] >= 3 && fireball.rises[i] <= 4
                            : fireball.gaps[i] + 1 >= MapFinder.HOLES[0] && fireball.gaps[i] + 1 <= MapFinder.HOLES[MapFinder.HOLES.length - 1],
                            "the jumps of the fireball practice");
                }
                Floor defense = AscentRun.floor(tier + 1, Kind.BED_DEFENSE, tier, random);
                assertTrue(defense.survival(), "a bed is held until the clock runs out");
                assertTrue(defense.bridges >= 2 && defense.bridges <= 3 && defense.rushers >= 1 && defense.rushers <= 2);
            }
        }
        Floor first = AscentRun.floor(1, Kind.CLUTCH, 0, new Random(1));
        Floor last = AscentRun.floor(10, Kind.CLUTCH, 9, new Random(1));
        assertTrue(last.knockback > first.knockback && last.hits > first.hits && last.clutches > first.clutches && last.stick && !first.stick,
                "the last clutch drop is harder: " + first.detail() + " / " + last.detail());
        assertTrue(AscentRun.floor(10, Kind.BRIDGE, 9, new Random(1)).gaps[0] > AscentRun.floor(1, Kind.BRIDGE, 0, new Random(1)).gaps[0]);
        assertTrue(AscentRun.floor(10, Kind.DUEL, 9, new Random(1)).level > AscentRun.floor(1, Kind.DUEL, 0, new Random(1)).level);
        assertTrue(AscentRun.floor(10, Kind.DUEL, 9, new Random(1)).radius < AscentRun.floor(1, Kind.DUEL, 0, new Random(1)).radius,
                "a smaller platform");
        Floor easy = AscentRun.floor(1, Kind.BED_DEFENSE, 0, new Random(1));
        Floor hard = AscentRun.floor(10, Kind.BED_DEFENSE, 9, new Random(1));
        assertTrue(hard.rushers > easy.rushers && hard.bridges > easy.bridges && hard.hitsBack && !easy.hitsBack);
        assertTrue(AscentRun.floor(10, Kind.FIREBALL, 9, new Random(1)).gaps.length > AscentRun.floor(1, Kind.FIREBALL, 0, new Random(1)).gaps.length);
    }

    @Test
    void theOffersTwoBlessingsAndAThirdOftenACurse() {
        int curses = 0;
        for (int seed = 0; seed < SEEDS_TRIED; seed++) {
            Plan plan = AscentRun.plan(seed * 104729, null);
            assertEquals(AscentRun.FLOORS - 1, plan.offers.size(), "between each two floors");
            Map<Boon, Integer> offered = new EnumMap<>(Boon.class);
            for (int n = 1; n < AscentRun.FLOORS; n++) {
                List<Boon> offer = plan.offersAfter(n);
                assertEquals(AscentRun.OFFERS, offer.size());
                assertEquals(AscentRun.OFFERS, new HashSet<>(offer).size(), "three different offers");
                assertFalse(offer.get(0).curse);
                assertFalse(offer.get(1).curse);
                for (Boon boon : offer) {
                    offered.merge(boon, 1, Integer::sum);
                }
                curses += offer.get(2).curse ? 1 : 0;
            }
            for (Map.Entry<Boon, Integer> times : offered.entrySet()) {
                Boon boon = times.getKey();
                if (boon == Boon.EXTRA_LIFE) {
                    assertTrue(times.getValue() <= AscentRun.MOST_EXTRA_LIVES, "Extra Life three times at most");
                } else if (!boon.stacks) {
                    assertEquals(1, (int) times.getValue(), boon + ": once in a climb");
                }
            }
        }
        double share = curses / (double) (SEEDS_TRIED * (AscentRun.FLOORS - 1));
        assertTrue(share > 0.3 && share < 0.6, "a curse more often than not while there are some left: " + share);
        assertEquals(7, Boon.blessings().size());
        assertEquals(4, Boon.curses().size());
        for (Boon boon : Boon.values()) {
            assertTrue(boon.curse ? boon.multiplier > 0 : boon.multiplier < 0, boon + ": a curse raises the score, a blessing lowers it");
            assertNotEquals(Material.PAPER, Ascent.icon(boon), boon + ": its own icon");
        }
        for (Kind kind : Kind.values()) {
            assertNotEquals(Material.PAPER, Ascent.icon(kind), kind + ": its own icon");
        }
    }

    @Test
    void whatThePicksDo() {
        Floor bridge = AscentRun.floor(5, Kind.BRIDGE, 4, new Random(2));
        int seconds = bridge.seconds;
        assertEquals(seconds, AscentRun.seconds(bridge, picks()));
        assertEquals(seconds + 2 * AscentRun.OVERTIME_SECONDS, AscentRun.seconds(bridge, picks(Boon.OVERTIME, Boon.OVERTIME)));
        assertEquals((seconds * AscentRun.TIGHT_PERCENT + 99) / 100, AscentRun.seconds(bridge, picks(Boon.TIGHT_CLOCK)));
        Floor defense = AscentRun.floor(6, Kind.BED_DEFENSE, 5, new Random(2));
        assertEquals(defense.seconds, AscentRun.seconds(defense, picks(Boon.OVERTIME, Boon.TIGHT_CLOCK)), "a bed is held its own time");
        for (int tier = 0; tier < AscentRun.FLOORS; tier++) {
            Floor f = AscentRun.floor(tier + 1, Kind.BRIDGE, tier, new Random(tier));
            int needed = f.gaps[0] + f.rises[0];
            assertTrue(AscentRun.wool(f, picks(Boon.SCARCE_WOOL)) >= needed, "Scarce Wool still leaves the bridge's blocks");
            Floor e = AscentRun.floor(tier + 1, Kind.EXTEND, tier, new Random(tier));
            int allowed = 0;
            for (int jump : e.gaps) {
                allowed += ExtendTraining.JUMPS[jump].blocks;
            }
            assertTrue(AscentRun.wool(e, picks(Boon.SCARCE_WOOL)) >= allowed, "and those the extend jumps allow");
            Floor fireball = AscentRun.floor(tier + 1, Kind.FIREBALL, tier, new Random(tier));
            assertTrue(Ascent.fireballs(fireball) >= 2 * fireball.gaps.length + 2, "fireballs to spare");
        }
        assertEquals(64, AscentRun.wool(AscentRun.floor(1, Kind.CLUTCH, 0, new Random(1)), picks()));
        assertEquals(48, AscentRun.wool(AscentRun.floor(1, Kind.CLUTCH, 0, new Random(1)), picks(Boon.SCARCE_WOOL)));
        assertEquals(64 + 2 * AscentRun.CACHE_WOOL, AscentRun.wool(AscentRun.floor(1, Kind.CLUTCH, 0, new Random(1)),
                picks(Boon.WOOL_CACHE, Boon.WOOL_CACHE)));
        assertEquals(0, AscentRun.wool(AscentRun.floor(1, Kind.DUEL, 0, new Random(1)), picks(Boon.WOOL_CACHE)), "no wool on a sumo");
        assertEquals(0, AscentRun.wool(AscentRun.floor(1, Kind.FIREBALL, 0, new Random(1)), picks()), "nor on a fireball leap");
        Floor clutch = AscentRun.floor(10, Kind.CLUTCH, 9, new Random(1));
        assertEquals(5, AscentRun.knockback(clutch, picks(Boon.HEAVY_HITS)), "never over the clutch training's 5");
        Floor soft = AscentRun.floor(1, Kind.CLUTCH, 0, new Random(1));
        assertEquals(soft.knockback + 1, AscentRun.knockback(soft, picks(Boon.HEAVY_HITS)));
        Floor duel = AscentRun.floor(10, Kind.DUEL, 9, new Random(1));
        assertEquals(ComboAi.LEVELS.length - 1, AscentRun.level(duel, picks(Boon.HEAVY_HITS)), "expert at most");
        assertTrue(AscentRun.hitsBack(AscentRun.floor(1, Kind.BED_DEFENSE, 0, new Random(1)), picks(Boon.HEAVY_HITS)));
        assertFalse(AscentRun.hitsBack(AscentRun.floor(1, Kind.BED_DEFENSE, 0, new Random(1)), picks()));
        assertEquals(4, AscentRun.livesAfter(3, Boon.EXTRA_LIFE));
        assertEquals(2, AscentRun.livesAfter(3, Boon.GLASS_CANNON));
        assertEquals(1, AscentRun.livesAfter(1, Boon.GLASS_CANNON), "never the last life");
        assertEquals(3, AscentRun.livesAfter(3, Boon.SWIFT));
        assertEquals(2, AscentRun.count(picks(Boon.PEARL, Boon.SWIFT, Boon.PEARL), Boon.PEARL));
    }

    @Test
    void theScore() {
        assertEquals(100, AscentRun.multiplier(picks()));
        assertEquals(100 + 50 + 30 - 10, AscentRun.multiplier(picks(Boon.GLASS_CANNON, Boon.SCARCE_WOOL, Boon.SWIFT)));
        List<Boon> many = new ArrayList<>(Collections.nCopies(9, Boon.EXTRA_LIFE));
        assertEquals(AscentRun.LEAST_MULTIPLIER, AscentRun.multiplier(many), "never under x0.50");
        assertEquals(AscentRun.FLOOR_POINTS + 10 * AscentRun.SECOND_POINTS, AscentRun.floorPoints(10));
        assertEquals(AscentRun.FLOOR_POINTS, AscentRun.floorPoints(-3));
        assertEquals(AscentRun.FLOOR_POINTS + 3 * AscentRun.KNOCK_POINTS, AscentRun.defensePoints(3));
        assertEquals(5000, AscentRun.score(5000, false, 2, 100), "no summit: the floors only");
        assertEquals((10000 + AscentRun.SUMMIT_POINTS + 2 * AscentRun.LIFE_POINTS) * 150 / 100, AscentRun.score(10000, true, 2, 150));
        assertEquals(2500, AscentRun.score(5000, false, 0, 10), "x0.50 at least");
        assertEquals("x1.25", AscentRun.multiplierText(125));
        assertEquals("x1.05", AscentRun.multiplierText(105));
        assertEquals("x0.50", AscentRun.multiplierText(50));
        assertEquals("x2.00", AscentRun.multiplierText(200));
        assertEquals("12,345", AscentRun.points(12345));
        assertEquals("0", AscentRun.points(0));
    }

    @Test
    void theBoards() {
        assertEquals("ascent.score", AscentRun.board(false));
        assertEquals("ascent.duo-score", AscentRun.board(true));
        assertEquals("ascent.summit", AscentRun.summitBoard(false));
        assertEquals("ascent.duo-summit", AscentRun.summitBoard(true));
        for (String board : Arrays.asList(AscentRun.board(false), AscentRun.board(true), AscentRun.summitBoard(false),
                AscentRun.summitBoard(true))) {
            assertTrue(RecordCatalog.isRecord(board), board + ": a board of records, in /records");
        }
        String today = AscentRun.dailyBoard(DAY, false);
        assertEquals("ascent-day.2026-12-22.solo", today);
        assertEquals("ascent-day.2026-12-22.duo", AscentRun.dailyBoard(DAY, true));
        assertFalse(today.contains("_"), "records.yml writes the dots as _");
        assertEquals(today, Records.fromKey(Records.toKey(today)), "the file gives it back");
        assertFalse(RecordCatalog.isRecord(today), "a board of a day: not one of records (no week of its own)");
        assertNull(RecordBook.weekOf(today), "nor one of the weeks");
        assertFalse(today.startsWith(AscentRun.SOLO + "."), "apart from the records of the mode");
        RecordBook book = new RecordBook();
        RecordCatalog.define(book);
        UUID alice = new UUID(0, 1);
        UUID bob = new UUID(0, 2);
        book.load(AscentRun.summitBoard(false), alice, "Alice", 300000);
        book.load(AscentRun.summitBoard(false), bob, "Bob", 250000);
        assertEquals(bob, book.ranked(AscentRun.summitBoard(false)).get(0).player, "the fastest summit first");
        book.load(AscentRun.board(false), alice, "Alice", 9000);
        book.load(AscentRun.board(false), bob, "Bob", 12000);
        assertEquals(bob, book.ranked(AscentRun.board(false)).get(0).player, "the best score first");
        book.load(today, alice, "Alice", 9000);
        book.load(today, bob, "Bob", 4000);
        assertEquals(alice, book.ranked(today).get(0).player, "the board of the day: the best score first");
        String old = AscentRun.dailyBoard(DAY.minusDays(400), false);
        book.load(old, alice, "Alice", 1);
        assertEquals(1, book.count(old), "a board of a day long gone stays: stats are never deleted");
        assertEquals(alice, book.ranked(old).get(0).player);
        assertEquals(2, book.count(today));
        assertEquals(2, book.count(AscentRun.board(false)), "the records stay");
    }

    @Test
    void aRushersWayIsItsRoute() {
        double[][] route = {{39.5, -2.5}, {22.5, -2.5}, {20.5, -2.5}};
        BlockPatterns.Technique way = Ascent.rushWay(route);
        assertTrue(way.breaks, "it breaks what is in its way");
        PatternBot bot = new PatternBot(way);
        assertEquals(39.5, bot.start()[0], 1e-9);
        assertEquals(-2.5, bot.start()[1], 1e-9);
        // on the bridge, heading west: its next point is the start of the bridge
        double[] speed = bot.steer(30.5, 0, -2.5, 0, 0, 0, true, 18.5, 0.5, (x, y, z) -> y < 0);
        assertTrue(speed[0] < 0, "west, along its route");
        assertEquals(0, speed[2], 1e-9, "straight along the bridge");
    }

    @Test
    void theBoxesAndTheGaps() {
        int[] box = {0, 0, 0, 2, 3, 4};
        assertTrue(Ascent.inBox(box, 0, 0, 0));
        assertTrue(Ascent.inBox(box, 2, 3, 4));
        assertFalse(Ascent.inBox(box, 3, 0, 0));
        assertFalse(Ascent.inBox(box, 0, -1, 0));
        assertFalse(Ascent.inBox(null, 0, 0, 0));
        Floor extend = AscentRun.floor(6, Kind.EXTEND, 5, new Random(4));
        AscentTower.Lane lane = AscentTower.stage(extend, 1).lanes.get(0);
        assertEquals(extend.gaps.length, lane.limits.size());
        for (int i = 0; i < lane.limits.size(); i++) {
            int[] limit = lane.limits.get(i);
            assertEquals(i, Ascent.gapOf(lane, limit[0]));
            assertEquals(i, Ascent.gapOf(lane, limit[1]));
            assertEquals(ExtendTraining.JUMPS[extend.gaps[i]].blocks, limit[2]);
        }
        assertEquals(-1, Ascent.gapOf(lane, AscentTower.STAGE_X), "the first pad: no gap");
    }

    @Test
    void theSettings() {
        Ascent.Settings defaults = Ascent.DEFAULTS;
        assertEquals(3, defaults.lives, "the three lives of the list");
        assertEquals(20, defaults.chooseSeconds);
        assertNull(Ascent.Settings.check(defaults.lives, defaults.chooseSeconds));
        assertNull(Ascent.Settings.check(1, 5));
        assertNull(Ascent.Settings.check(5, 60));
        assertNotNull(Ascent.Settings.check(0, 20));
        assertNotNull(Ascent.Settings.check(6, 20));
        assertNotNull(Ascent.Settings.check(3, 4));
        assertNotNull(Ascent.Settings.check(3, 61));
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
        assertEquals(defaults.lives, config.getInt("ascent.vies"));
        assertEquals(defaults.chooseSeconds, config.getInt("ascent.secondes-choix"));
        YamlConfiguration plugin = YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/plugin.yml"), StandardCharsets.UTF_8));
        assertNotNull(plugin.getConfigurationSection("commands.ascent"), "the command /ascent");
    }
}
