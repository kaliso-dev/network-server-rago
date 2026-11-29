package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The spawns of the FFA of Abel's ask of 29/11: on the generators, in the bases and on the top bridge. */
class FfaSpawnsTest {

    private static final MapPoint TOP = new MapPoint(1.5, 86, -6.5, 0f, 0f);
    private static final MapPoint LOW = new MapPoint(0.5, 65, 0.5, 0f, 0f);
    private static final MapPoint DIAMOND = new MapPoint(-48.5, 66, -33.5, 0f, 0f);
    private static final MapPoint BASE = new MapPoint(-13.5, 65, -72.5, 0f, 0f);

    private static Map<String, List<MapPoint>> archway() {
        Map<String, List<MapPoint>> choices = new LinkedHashMap<>();
        choices.put("Top bridge", Arrays.asList(TOP));
        choices.put("Low", Arrays.asList(LOW));
        choices.put("Diamond", Arrays.asList(DIAMOND));
        choices.put("Base", Arrays.asList(BASE));
        return choices;
    }

    @Test
    void randomDrawsAmongTheSpawnsOfTheMapOnly() {
        assertEquals(Arrays.asList(TOP, LOW, DIAMOND, BASE), FfaGame.pointsOf(archway(), null),
                "the spawns the map names, not every island nor every diamond");
        assertEquals(Arrays.asList(TOP, LOW, DIAMOND, BASE), FfaGame.pointsOf(archway(), "Gone"), "a name the map no longer has");
        assertEquals(Arrays.asList(DIAMOND), FfaGame.pointsOf(archway(), "Diamond"));
    }

    @Test
    void noBlockOnASpawnAsBesideAGenerator() {
        assertTrue(FfaGame.onASpawn(archway(), 0, 65, 0), "on the low emerald");
        assertTrue(FfaGame.onASpawn(archway(), 1, 66, 0), "beside it, at the head");
        assertTrue(FfaGame.onASpawn(archway(), 1, 86, -7), "on the top bridge spawn");
        assertFalse(FfaGame.onASpawn(archway(), 3, 65, 0), "3 blocks away: free, as in a game");
        assertFalse(FfaGame.onASpawn(archway(), 0, 68, 0), "over the head");
        assertFalse(FfaGame.onASpawn(archway(), 0, 66, -4), "where the old Low spawn stood: free now");
    }

    @Test
    void twoSecondsOfProtectionAfterASpawn() {
        assertEquals(2_000L, FfaGame.CHOSEN_SPAWN_PROTECTION_MILLIS, "Abel, 29/11: « 2s de spawn prot »");
        SpawnProtection protection = new SpawnProtection();
        protection.start(10_000L, FfaGame.CHOSEN_SPAWN_PROTECTION_MILLIS);
        assertTrue(protection.on(11_900L));
        assertFalse(protection.on(12_000L), "over after 2 s");
        protection.start(20_000L, FfaGame.CHOSEN_SPAWN_PROTECTION_MILLIS);
        protection.engaged();
        assertFalse(protection.on(20_100L), "lost at the first hit given");
    }
}
