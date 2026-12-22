package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The rules of Sky Heist that need no server: pods, beacons, extraction, worth, winner, sidebar. */
class SkyHeistGameTest {

    @Test
    void theTeamsArePutOnPodsAsEvenlySpreadAsTheyGo() {
        for (int teams = 2; teams <= SkyHeistMap.POD_COUNT; teams++) {
            for (int offset = 0; offset < SkyHeistMap.POD_COUNT; offset++) {
                int[] pods = SkyHeistGame.spreadPods(teams, SkyHeistMap.POD_COUNT, offset);
                assertEquals(teams, pods.length);
                Set<Integer> seen = new HashSet<>();
                for (int pod : pods) {
                    assertTrue(pod >= 0 && pod < SkyHeistMap.POD_COUNT, "a pod of the map: " + pod);
                    assertTrue(seen.add(pod), teams + " teams: a pod each");
                }
                int[] sorted = pods.clone();
                Arrays.sort(sorted);
                int even = SkyHeistMap.POD_COUNT / teams;
                for (int i = 0; i < sorted.length; i++) {
                    int gap = (i + 1 < sorted.length ? sorted[i + 1] : sorted[0] + SkyHeistMap.POD_COUNT) - sorted[i];
                    assertTrue(gap >= even && gap <= even + 1, teams + " teams: the gaps even, not " + gap);
                }
            }
        }
        assertArrayEquals(new int[] {3, 11}, SkyHeistGame.spreadPods(2, 16, 3), "two teams face to face");
        assertArrayEquals(new int[] {0, 2, 4, 6, 8, 10, 12, 14}, SkyHeistGame.spreadPods(8, 16, 0), "eight: one pod in two");
    }

    @Test
    void theTeamsThatComeWhileItWaitsTakeThePodsFarthestFromThoseTaken() {
        Set<Integer> all = new HashSet<>();
        for (int pod : SkyHeistGame.SPREAD) {
            assertTrue(all.add(pod), "each pod once");
        }
        assertEquals(SkyHeistMap.POD_COUNT, all.size());
        assertEquals(8, SkyHeistGame.SPREAD[1], "the second team across the ring from the first");
    }

    @Test
    void theBeaconsAreNeverNextToEachOther() {
        Random random = new Random(7);
        Set<String> drawn = new HashSet<>();
        for (int round = 0; round < 400; round++) {
            int[] order = SkyHeistGame.drawBeacons(8, 3, random);
            assertEquals(3, order.length, "Abel: 3 beacons");
            int mask = 0;
            for (int pad : order) {
                assertTrue(pad >= 0 && pad < 8);
                assertEquals(0, mask & (1 << pad), "each pad once");
                mask |= 1 << pad;
            }
            assertTrue(SkyHeistGame.apart(mask, 8), "never two next to each other: " + Arrays.toString(order));
            drawn.add(Arrays.toString(order));
        }
        assertTrue(drawn.size() > 50, "drawn at random, in a random order: " + drawn.size());
        assertEquals(4, SkyHeistGame.drawBeacons(8, 4, random).length, "four apart fit on eight");
        assertEquals(4, SkyHeistGame.drawBeacons(8, 6, random).length, "never more than four apart on eight");
        assertEquals(1, SkyHeistGame.drawBeacons(8, 1, random).length);
        assertTrue(SkyHeistGame.apart(0b01010101, 8));
        assertFalse(SkyHeistGame.apart(0b10000001, 8), "the first and the last are neighbours on the ring");
        assertFalse(SkyHeistGame.apart(0b00000110, 8));
        assertTrue(SkyHeistGame.apart(0, 8));
    }

    @Test
    void eachPadIsNamedByWhereItStands() {
        assertEquals("East", SkyHeistGame.compass(SkyHeistMap.angle(SkyHeistMap.PAD_AXIS, 0)));
        assertEquals("South-East", SkyHeistGame.compass(SkyHeistMap.angle(SkyHeistMap.PAD_DIAGONAL, SkyHeistMap.PAD_DIAGONAL)),
                "+z is the south");
        assertEquals("South", SkyHeistGame.compass(SkyHeistMap.angle(0, SkyHeistMap.PAD_AXIS)));
        assertEquals("West", SkyHeistGame.compass(SkyHeistMap.angle(-SkyHeistMap.PAD_AXIS, 0)));
        assertEquals("North", SkyHeistGame.compass(SkyHeistMap.angle(0, -SkyHeistMap.PAD_AXIS)));
        assertEquals("North-East", SkyHeistGame.compass(SkyHeistMap.angle(SkyHeistMap.PAD_DIAGONAL, -SkyHeistMap.PAD_DIAGONAL)));
        assertEquals("East", SkyHeistGame.compass(2 * Math.PI - 0.01), "round the ring back to the east");
        Set<String> names = new HashSet<>();
        for (MapPoint beacon : SkyHeistMap.design().beacons) {
            assertTrue(names.add(SkyHeistGame.compass(SkyHeistMap.angle(beacon.x(), beacon.z()))), "a name each");
        }
        assertEquals(8, names.size());
    }

    @Test
    void theArrowPointsTheWayFromWhereThePlayerLooks() {
        assertEquals("↑", SkyHeistGame.arrow(0f, 0, 10), "looking south, the place south: ahead");
        assertEquals("→", SkyHeistGame.arrow(0f, -10, 0), "looking south, the west is on the right");
        assertEquals("←", SkyHeistGame.arrow(0f, 10, 0), "and the east on the left");
        assertEquals("↓", SkyHeistGame.arrow(0f, 0, -10), "behind");
        assertEquals("↑", SkyHeistGame.arrow(90f, -10, 0), "looking west, the place west: ahead");
        assertEquals("↖", SkyHeistGame.arrow(180f, -10, -10), "looking north, the north-west: ahead on the left");
        assertEquals("↑", SkyHeistGame.arrow(-90f, 10, 0), "a yaw below zero, looking east");
        assertEquals("↑", SkyHeistGame.arrow(720f, 0, 10), "a yaw past a whole turn");
    }

    @Test
    void theCircleOfABeaconIsFourBlocksRoundAndALittleHigh() {
        assertTrue(SkyHeistGame.inCircle(0, 0, 0));
        assertTrue(SkyHeistGame.inCircle(4, 0, 0), "its edge");
        assertTrue(SkyHeistGame.inCircle(2.8, 0, 2.8));
        assertFalse(SkyHeistGame.inCircle(3, 0, 3), "out of the round");
        assertFalse(SkyHeistGame.inCircle(4.1, 0, 0));
        assertTrue(SkyHeistGame.inCircle(0, SkyHeistGame.CIRCLE_HEIGHT, 0), "a jump or a block up still counts");
        assertFalse(SkyHeistGame.inCircle(0, SkyHeistGame.CIRCLE_HEIGHT + 0.5, 0), "not a tower over it");
        assertTrue(SkyHeistGame.inCircle(0, -1, 0));
        assertFalse(SkyHeistGame.inCircle(0, -1.5, 0), "not under the pad");
    }

    @Test
    void anExtractionGoesOnHoldsWhenContestedAndStartsAgainOutOfTheCircle() {
        int progress = 0;
        for (int quarter = 0; quarter < 20; quarter++) {
            progress = SkyHeistGame.nextProgress(progress, true, false);
        }
        assertEquals(20, progress, "five seconds in");
        assertEquals(20, SkyHeistGame.nextProgress(progress, true, true), "an enemy in the circle: held");
        assertEquals(0, SkyHeistGame.nextProgress(progress, false, false), "out of it: from nothing again");
        assertEquals(0, SkyHeistGame.nextProgress(progress, false, true));
        assertEquals(10 * SkyHeistGame.QUARTERS, BedwarsSettings.SkyHeistRules.DEFAULT.extractSeconds * SkyHeistGame.QUARTERS,
                "Abel: 10 s in a beacon");
    }

    @Test
    void theBarShowsHowFarAnExtractionIs() {
        assertEquals(0, fullMarks(SkyHeistGame.bar(0, 40)));
        assertEquals(5, fullMarks(SkyHeistGame.bar(20, 40)));
        assertEquals(10, fullMarks(SkyHeistGame.bar(40, 40)));
        assertEquals(10, fullMarks(SkyHeistGame.bar(50, 40)), "never more than ten");
        assertEquals(10, ChatColor.stripColor(SkyHeistGame.bar(3, 40)).length(), "ten marks");
    }

    /** The marks before the dark grey: those full. */
    private static int fullMarks(String bar) {
        String grey = ChatColor.DARK_GRAY.toString();
        int at = bar.indexOf(grey);
        String full = at < 0 ? bar : bar.substring(0, at);
        return ChatColor.stripColor(full).length();
    }

    @Test
    void theTreasureIsWorthItsGoldAndNothingElseIs() {
        assertEquals(1, SkyHeistGame.value(Material.GOLD_NUGGET, 1));
        assertEquals(15, SkyHeistGame.value(Material.GOLD_INGOT, 3));
        assertEquals(24, SkyHeistGame.value(Material.EMERALD, 2));
        assertEquals(25, SkyHeistGame.value(Material.DIAMOND, 1));
        assertEquals(100, SkyHeistGame.value(Material.NETHER_STAR, 1), "the Sky Core");
        assertEquals(0, SkyHeistGame.value(Material.WOOL, 64), "gear is no treasure");
        assertEquals(0, SkyHeistGame.value(Material.IRON_SWORD, 1));
        assertEquals(SkyHeistGame.Treasure.BAR, SkyHeistGame.Treasure.byId("bar"));
        assertNull(SkyHeistGame.Treasure.byId("ruby"));
        assertEquals(SkyHeistGame.Treasure.CORE, SkyHeistGame.Treasure.of(Material.NETHER_STAR));
        assertEquals("1,400", SkyHeistGame.number(1400), "the same on every server, whatever its language");
        assertEquals("25", SkyHeistGame.number(25));
    }

    @Test
    void theChestsHoldOnlyWhatTheShopAndTheTreasureKnow() {
        assertEquals(4, SkyHeistGame.GEAR.length, "caches, strongboxes, the Mint, the vault");
        assertEquals(SkyHeistGame.GEAR.length, SkyHeistGame.DRAWS.length);
        assertEquals(SkyHeistGame.GEAR.length, SkyHeistGame.TREASURE.length);
        assertEquals(SkyHeistGame.GEAR.length, SkyHeistGame.TREASURE_DRAWS.length);
        assertEquals(SkyHeistGame.CORE_TIER, SkyHeistGame.CHEST_NAMES.length);
        for (int tier = 0; tier < SkyHeistGame.GEAR.length; tier++) {
            assertTrue(SkyHeistGame.DRAWS[tier] <= SkyHeistGame.GEAR[tier].length, "tier " + tier + ": enough to draw");
            assertTrue(SkyHeistGame.TREASURE_DRAWS[tier] <= SkyHeistGame.TREASURE[tier].length);
            assertTrue(SkyHeistGame.DRAWS[tier] + SkyHeistGame.TREASURE_DRAWS[tier] <= 27, "fits a chest");
            for (String entry : SkyHeistGame.GEAR[tier]) {
                String id = entry.split(" ")[0];
                assertFalse(id.equals("end_stone") || id.equals("obsidian"), "no bunker on a pad: " + id);
                assertFalse(id.startsWith("diamond_sword"), "never better than an iron sword");
            }
            for (String entry : SkyHeistGame.TREASURE[tier]) {
                String[] parts = entry.split(" ");
                assertNotNull(SkyHeistGame.Treasure.byId(parts[0]), "a treasure: " + entry);
                assertTrue(parts.length == 1 || Integer.parseInt(parts[1]) > 0, entry);
                assertFalse(parts[0].equals("core"), "the Sky Core only in its own chest");
            }
        }
    }

    @Test
    void theBiggestHaulWinsAndALevelOrEmptyOneIsADraw() {
        assertEquals(1, SkyHeistGame.winner(new int[] {30, 120, 45}));
        assertEquals(-1, SkyHeistGame.winner(new int[] {120, 30, 120}), "level at the top: a draw");
        assertEquals(0, SkyHeistGame.winner(new int[] {120, 30, 30}), "level below the top: no matter");
        assertEquals(-1, SkyHeistGame.winner(new int[] {0, 0}), "nobody got anything out: a draw");
        assertEquals(-1, SkyHeistGame.winner(new int[0]));
        assertEquals(0, SkyHeistGame.winner(new int[] {5}));
    }

    @Test
    void theSidebarTellsTheNextStepOfTheRaid() {
        BedwarsSettings.SkyHeistRules rules = BedwarsSettings.SkyHeistRules.DEFAULT;
        assertEquals("Beacon in 2:00", plain(SkyHeistGame.next(rules, 0, 120, rules.duration)));
        assertEquals("Beacon in 0:30", plain(SkyHeistGame.next(rules, 180, 210, rules.duration)));
        assertEquals("Vault opens in 0:30", plain(SkyHeistGame.next(rules, 210, 300, rules.duration)), "before the third beacon");
        assertEquals("Beacon in 1:00", plain(SkyHeistGame.next(rules, 240, 300, rules.duration)));
        assertEquals("Final call in 3:00", plain(SkyHeistGame.next(rules, 300, -1, rules.duration)), "no beacon more");
        assertEquals("Raid ends in 2:00", plain(SkyHeistGame.next(rules, 480, -1, rules.duration)));
        assertEquals("Raid ends in 0:30", plain(SkyHeistGame.next(rules, 250, 300, 280)), "the last team's time up first");
    }

    private static String plain(String line) {
        return ChatColor.stripColor(line);
    }
}
