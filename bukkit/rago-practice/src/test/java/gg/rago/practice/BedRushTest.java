package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.ArenaGrid;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Bed Rush (Abel, 6/12 and 8/12): the bed of the base across broken as fast as possible, on Bed Wars maps of four teams. */
class BedRushTest {

    private static List<Map<?, ?>> bundledMaps() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
        return config.getMapList(BedRush.MODE_ID + ".cartes");
    }

    @Test
    void eachMapOfTheCatalogueIsInTheConfigAndWorks() {
        List<Map<?, ?>> maps = bundledMaps();
        List<String> names = new ArrayList<>();
        for (Map<?, ?> map : maps) {
            names.add(String.valueOf(map.get("monde")));
            assertNull(RagoPractice.checkZoneMap(map, BedRush.SPACING), String.valueOf(map));
            assertNull(BedRush.check(map), String.valueOf(map));
            BedRush.Course course = BedRush.courseOf(map, 6, 120_000L);
            MapBridgeTraining.Course area = course.area;
            String name = area.map;
            assertTrue(area.minX <= course.bedX && course.bedX <= area.maxX && area.minZ <= course.bedZ
                    && course.bedZ <= area.maxZ, name + ": the bed in the copy");
            assertTrue(course.bedY > area.fall, name + ": a player at the bed has not fallen");
            assertTrue(course.bedY <= area.limit, name + ": the bed under the build limit");
            // the player starts looking at the bed to break, as the spawn of the base looks at the middle
            List<?> start = (List<?>) ((List<?>) map.get("departs")).get(0);
            double sx = ((Number) start.get(0)).intValue() + 0.5;
            double sz = ((Number) start.get(2)).intValue() + 0.5;
            double yaw = Math.toRadians(((Number) start.get(3)).intValue());
            double dx = course.bedX + 0.5 - sx;
            double dz = course.bedZ + 0.5 - sz;
            double length = Math.sqrt(dx * dx + dz * dz);
            double cos = (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / length;
            assertTrue(cos > Math.cos(Math.toRadians(2)), name + ": the start looks at the bed (" + cos + ")");
            assertTrue(length > 80, name + ": the base across the map, over the middle (" + length + ")");
        }
        assertEquals(Arrays.asList(BedRush.MAPS), names, "a board of records for each map of the config, in its order");
    }

    @Test
    void aquariumFromTheRedBaseToTheGreenBedAcross() {
        Map<?, ?> aquarium = bundledMaps().get(0);
        BedRush.Course course = BedRush.courseOf(aquarium, 6, 120_000L);
        assertEquals("Aquarium", course.area.map);
        assertEquals(111, course.area.limit + course.area.originY, "the build limit of its bedwars.yml");
        assertEquals(87 - 6, course.area.fall + course.area.originY, "six blocks under the floor of the bases");
        assertEquals(0, course.bedX, "the bed of the green team, across the map from the red one (Abel, 8/12)");
        assertEquals(87 - 86, course.bedY);
        assertEquals(49, course.bedZ);
        assertEquals(120_000L, course.area.limitMs);
    }

    @Test
    void aMapWithoutTheBedToBreakIsLeftOut() {
        Map<String, Object> map = new HashMap<>();
        map.put("monde", "Aquarium");
        map.put("centre", Arrays.asList(0, 86, 0));
        map.put("zone", Arrays.asList(-81, 66, -81, 81, 111, 81));
        map.put("departs", Arrays.asList(Arrays.asList(0, 87, -55, 318)));
        map.put("hauteur-max", 111);
        assertNotNull(BedRush.check(map), "no lit-cible");
        map.put("lit-cible", Arrays.asList(49, 87, 90));
        assertNotNull(BedRush.check(map), "the bed out of the copy");
        map.put("lit-cible", Arrays.asList(49, 87, 0));
        assertNull(BedRush.check(map));
    }

    @Test
    void aBoardIsAMap() {
        List<RecordCatalog.Board> boards = RecordCatalog.of(BedRush.MODE_ID).boards;
        assertEquals(1, boards.size(), "Aquarium only until the server has DreamGroove (Abel, 8/12)");
        RecordCatalog.Board aquarium = boards.get(0);
        assertEquals("bridge-chrono-bed-rush.aquarium", aquarium.id, "the board of 6/12: its records stay");
        assertEquals("Aquarium", BedRush.mapOf(aquarium), "/records asks the lobby for that map");
        assertNull(BedRush.mapOf(RecordCatalog.of("bridge-chrono-rbw").boards.get(0)), "a board of another mode: no map");
        assertEquals("planet98", BedRush.variantOf("Planet98").id);
        assertEquals("Planet98", BedRush.variantOf("Planet98").label, "the sidebar shows the map");
        assertTrue(RecordCatalog.isRecord("bridge-chrono-bed-rush.aquarium"));
        assertFalse(RecordCatalog.isRecord("bridge-chrono-bed-rush.planet98"), "the maps of 6/12 left /records");
    }

    @Test
    void aGameTakesACopyOfTheMapChosenWhenOneIsFree() {
        MapCopy empty = MapCopy.of();
        List<MapZones.ZoneMap> maps = Arrays.asList(new MapZones.ZoneMap("Aquarium", empty), new MapZones.ZoneMap("Rise", empty));
        MapZones zones = new MapZones(null, new ArenaGrid(4, BedRush.SPACING), RagoPractice.ARENA_Y, 0, maps);
        assertEquals(Arrays.asList("Aquarium", "Rise"), zones.names(), "the menu of the maps");
        assertEquals(1, zones.take("Rise"), "zone n holds map n modulo 2");
        assertEquals(3, zones.take("rise"), "any case");
        int other = zones.take("Rise");
        assertEquals("Aquarium", zones.mapOf(other).name, "every copy of Rise in use: another map");
        assertEquals("Aquarium", zones.mapOf(zones.take(null)).name, "any map");
        assertEquals(-1, zones.take("Aquarium"), "every zone in use");
    }
}
