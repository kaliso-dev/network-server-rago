package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BridgeRaceGameTest {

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
        int start = BridgeRaceGame.progress(BridgeRaceMap.START, BridgeRaceMap.PAD_X);
        assertEquals(BridgeRaceMap.PAD_X - gate.west(), start, "on the pad: the blocks from the west end of the Gate");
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
    void theRulesHoldAPadForEachPlayer() {
        assertTrue(BedwarsSettings.BridgeRaceRules.DEFAULT.maxPlayers <= BridgeRaceMap.TEAMS.length);
        assertTrue(BedwarsSettings.BridgeRaceRules.DEFAULT.minPlayers >= BridgeRaceGame.MIN_PLAYERS);
        assertTrue(BridgeRaceGame.FORCED_WAIT_SECONDS < BedwarsSettings.BridgeRaceRules.DEFAULT.fullWaitSeconds,
                "/forcestart: sooner than a full game");
    }
}
