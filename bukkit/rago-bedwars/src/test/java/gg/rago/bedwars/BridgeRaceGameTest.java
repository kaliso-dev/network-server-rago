package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BridgeRaceGameTest {

    private static final BedwarsSettings.BridgeRaceRules DEFAULT = BedwarsSettings.BridgeRaceRules.DEFAULT;

    @Test
    void theLivesShowAsHearts() {
        assertEquals("❤❤❤", BridgeRaceGame.hearts(3), "three lives: three hearts");
        assertEquals("❤", BridgeRaceGame.hearts(1));
        assertEquals("✘", BridgeRaceGame.hearts(0), "none left: out");
        assertEquals("❤❤❤❤❤", BridgeRaceGame.hearts(5));
        assertEquals("❤x7", BridgeRaceGame.hearts(7), "more than five: a number, the sidebar is narrow");
    }

    @Test
    void theFarthestEastLeadsAndACheckpointCountsAsFarAsItsIsland() {
        BridgeRaceMap.Isle gate = BridgeRaceMap.ISLES[BridgeRaceMap.START];
        int start = BridgeRaceGame.progress(BridgeRaceMap.START, BridgeRaceMap.START_X);
        assertEquals(BridgeRaceMap.START_X - gate.west(), start, "on a start slot: the blocks from the west end of the Gate");
        assertTrue(BridgeRaceGame.progress(BridgeRaceMap.START, gate.east() + 6) > start, "out on the first bridge: farther");
        for (int i = BridgeRaceMap.START + 1; i <= BridgeRaceMap.FINISH; i++) {
            BridgeRaceMap.Isle isle = BridgeRaceMap.ISLES[i];
            BridgeRaceMap.Isle before = BridgeRaceMap.ISLES[i - 1];
            assertEquals(isle.west() - gate.west(), BridgeRaceGame.progress(i, before.east()),
                    isle.name + ": reached, as far as its west edge, even back on the bridge before it");
            assertTrue(BridgeRaceGame.progress(i, isle.east()) > BridgeRaceGame.progress(i - 1, isle.west() - 1),
                    isle.name + ": across it, farther than on the last block before it");
        }
        assertEquals(0, BridgeRaceGame.progress(BridgeRaceMap.START, gate.west() - 10), "never less than nothing");
    }

    @Test
    void theRulesHoldASlotForEachPlayer() {
        assertTrue(DEFAULT.maxPlayers <= BridgeRaceMap.TEAMS.length);
        assertTrue(BedwarsSettings.BridgeRaceRules.MOST_PLAYERS <= BridgeRaceMap.TEAMS.length, "a slot and a colour each");
        assertTrue(DEFAULT.minPlayers >= BridgeRaceGame.MIN_PLAYERS);
        assertTrue(BridgeRaceGame.FORCED_WAIT_SECONDS < DEFAULT.fullWaitSeconds, "/forcestart: sooner than a full game");
    }

    /** Abel, 13/12: « une zone qui arrive derriere pour forcer les joueur a avancé ». */
    @Test
    void theStormRisesBehindTheStartComesEastAndStopsBehindTheLastCheckpointBeforeTheEnd() {
        assertEquals(Double.NEGATIVE_INFINITY, BridgeRaceGame.stormFront(0, DEFAULT), "not at the start");
        assertEquals(Double.NEGATIVE_INFINITY, BridgeRaceGame.stormFront(DEFAULT.stormStart - 1, DEFAULT));
        assertEquals(BridgeRaceGame.STORM_FROM, BridgeRaceGame.stormFront(DEFAULT.stormStart, DEFAULT), 1e-9);
        assertTrue(BridgeRaceGame.STORM_FROM < BridgeRaceMap.START_X, "it rises behind the start slots, off the Gate");
        BridgeRaceMap.Isle last = BridgeRaceMap.ISLES[BridgeRaceMap.FINISH - 1];
        assertTrue(BridgeRaceGame.STORM_TO < last.west(), "it stops behind " + last.name);
        double before = Double.NEGATIVE_INFINITY;
        for (int s = 0; s <= 3600; s++) {
            double front = BridgeRaceGame.stormFront(s, DEFAULT);
            assertTrue(front >= before, "never back west, at " + s);
            assertTrue(front <= BridgeRaceGame.STORM_TO, "never past " + BridgeRaceGame.STORM_TO + ", at " + s);
            before = front;
        }
        assertEquals(BridgeRaceGame.STORM_TO, BridgeRaceGame.stormFront(DEFAULT.duration - 60, DEFAULT), 1e-9,
                "behind the last checkpoint a minute before the end at the latest: the race ends in time");
        assertTrue(BridgeRaceGame.stormFront(90, DEFAULT) < BridgeRaceMap.ISLES[BridgeRaceMap.START + 1].west(),
                "a minute and a half after the start, still behind the Grove: time to cross the first bridge");
        assertTrue(BedwarsSettings.BridgeRaceRules.FASTEST_STORM <= 60, "never faster than a block a second");
    }

    /** The Storm never kills someone with no way out: they come back ahead of it, with time to bridge on. */
    @Test
    void theStormAlwaysLeavesAWayForward() {
        int[] starts = {0, 1, 60, 600};
        int[] speeds = {6, 7, 30, 45, BedwarsSettings.BridgeRaceRules.FASTEST_STORM};
        for (int start : starts) {
            for (int speed : speeds) {
                BedwarsSettings.BridgeRaceRules race = new BedwarsSettings.BridgeRaceRules(2, 8, 30, 10, 3, 64, 3, 480,
                        start, speed, 2, true);
                for (int s = 0; s <= start + 60 * 200 / speed + 2; s++) {
                    double front = BridgeRaceGame.stormFront(s, race);
                    for (int reached = BridgeRaceMap.START; reached <= BridgeRaceMap.FINISH; reached++) {
                        String at = "reached " + reached + ", front at " + front + " (" + speed + " blocks a minute)";
                        int isle = BridgeRaceGame.comeBackIsle(reached, front);
                        int asFar = Math.min(reached, BridgeRaceMap.FINISH - 1);
                        assertFalse(BridgeRaceGame.swallowed(isle, front), "never back in the Storm: " + at);
                        assertTrue(isle >= asFar && isle < BridgeRaceMap.FINISH, "never sent back west: " + at);
                        if (!BridgeRaceGame.swallowed(asFar, front)) {
                            assertEquals(asFar, isle, "on their own checkpoint while the Storm is behind it: " + at);
                        }
                        double x = isle == BridgeRaceMap.START ? BridgeRaceMap.startSlot(0, 1).x()
                                : BridgeRaceMap.checkpoint(isle).x();
                        assertTrue(x > front, "ahead of it: " + at);
                        if (isle > BridgeRaceMap.START) {
                            assertTrue(x - front >= BridgeRaceMap.ISLES[isle].halfX, "half an island ahead of it at least: " + at);
                        }
                    }
                }
            }
        }
        // the worst case: back just as the Storm reaches their checkpoint's island, at its fastest
        double perSecond = BedwarsSettings.BridgeRaceRules.FASTEST_STORM / 60.0;
        for (int i = BridgeRaceMap.START; i + 1 < BridgeRaceMap.FINISH; i++) {
            BridgeRaceMap.Isle next = BridgeRaceMap.ISLES[i + 1];
            int from = i == BridgeRaceMap.START ? BridgeRaceMap.START_X : BridgeRaceMap.ISLES[i].west();
            double seconds = (next.west() - from) / perSecond;
            assertTrue(seconds >= 1.5 * BridgeRaceMap.GAPS[i], BridgeRaceMap.ISLES[i].name + " to " + next.name
                    + ": a second and a half for each block of the bridge before the Storm, its seconds of grace aside ("
                    + seconds + " s for " + BridgeRaceMap.GAPS[i] + ")");
        }
    }
}
