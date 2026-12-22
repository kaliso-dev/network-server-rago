package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The timed bridge on a real map (Abel, 4/12): Bed Fight and Archway, up to the build limit over the middle. */
class MapBridgeTrainingTest {

    private static YamlConfiguration bundled() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
    }

    private static MapBridgeTraining.Course course(String modeId) {
        YamlConfiguration config = bundled();
        List<Map<?, ?>> maps = config.getMapList(modeId + ".cartes");
        assertEquals(1, maps.size(), modeId);
        Map<?, ?> map = maps.get(0);
        assertNull(RagoPractice.checkZoneMap(map, MapBridgeTraining.SPACING), String.valueOf(map));
        assertNull(MapBridgeTraining.check(map), String.valueOf(map));
        return MapBridgeTraining.courseOf(map, config.getInt(modeId + ".rayon-arrivee"), config.getInt(modeId + ".chute"),
                1000L * config.getInt(modeId + ".limite-secondes"));
    }

    @Test
    void bedFightFromTheRedBaseToTheBuildLimitOverTheMiddle() {
        MapBridgeTraining.Course course = course("bridge-chrono-bed-fight");
        assertEquals("BedFight", course.map);
        assertEquals(98, course.limit + course.originY, "the build limit of its bedwars.yml (hauteur-max)");
        assertEquals(92 - 6, course.fall + course.originY, "six blocks under the spawn of the red base");
        assertTrue(course.canPlace(0, 98 - 91, 0), "a block at the build limit");
        assertFalse(course.canPlace(0, 99 - 91, 0), "none above it, as in a game");
        assertFalse(course.canPlace(0, 0, 908470 - 908427), "none out of the copy");
        assertTrue(course.finish(1, 7, -2), "on a block at the build limit, two from the middle");
        assertTrue(course.finish(0, 6, 0), "or one under it");
        assertFalse(course.finish(0, 5, 0), "lower: not at the top");
        assertFalse(course.finish(3, 7, 0), "too far from the middle");
        assertEquals(60_000L, course.limitMs);
    }

    @Test
    void archwayFromTheRedBaseToTheBuildLimitOverTheMiddle() {
        MapBridgeTraining.Course course = course("bridge-chrono-rbw");
        assertEquals("Archway", course.map);
        assertEquals(87, course.limit + course.originY, "the build limit of its bedwars.yml (hauteur-max)");
        assertTrue(course.canPlace(-4, 86 - 64, -25), "the top of the owner's stairs of the Bed Break Simulator");
        assertFalse(course.canPlace(0, 88 - 64, 0));
        assertTrue(course.finish(0, 87 - 64, 0));
        assertEquals(120_000L, course.limitMs);
    }

    @Test
    void aMapWithoutSpawnOrBuildLimitIsLeftOut() {
        Map<String, Object> map = new HashMap<>();
        map.put("monde", "BedFight");
        map.put("centre", Arrays.asList(0, 64, 0));
        map.put("zone", Arrays.asList(-10, 60, -10, 10, 80, 10));
        assertNotNull(MapBridgeTraining.check(map), "no departs");
        map.put("departs", Arrays.asList(Arrays.asList(0, 65, -8, 0)));
        assertNotNull(MapBridgeTraining.check(map), "no hauteur-max");
        map.put("hauteur-max", 65);
        assertNotNull(MapBridgeTraining.check(map), "the build limit at the spawn: nothing to climb");
        map.put("hauteur-max", 75);
        assertNull(MapBridgeTraining.check(map));
    }

    @Test
    void eachPlayerAloneOutOfSightOfTheOthers() {
        // Abel, 4/12: « Le timed birdhe ca ne doit pas etre partager les lobby »: farther than the view distance
        // (10 chunks, 160 blocks) plus the courses or the map
        assertTrue(BridgeTraining.SPACING - 2 * 64 > 160);
        assertTrue(MapBridgeTraining.SPACING - 2 * 90 > 160);
        assertEquals(Arrays.asList("bridge-chrono-bed-fight.top"), Arrays.asList(
                new DailyChallenge.Board("bridge-chrono-bed-fight", "", MapBridgeTraining.TOP).id()));
    }
}
