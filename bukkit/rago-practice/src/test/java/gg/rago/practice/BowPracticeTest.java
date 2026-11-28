package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Hypixel Bow Practice (the owner's ask of 27/11): its three levels on the owner's map, and the rules. */
class BowPracticeTest {

    private static YamlConfiguration bundled() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
    }

    @Test
    void theBundledLevelsAreTheMarkersOfTheMap() {
        YamlConfiguration config = bundled();
        ConfigurationSection section = config.getConfigurationSection("bow-practice");
        assertNotNull(section);
        assertNull(RagoPractice.checkBowPractice(section, config.getInt("espacement")));
        assertEquals("BowPractice", section.getString("monde"));
        List<Map<?, ?>> levels = section.getMapList("niveaux");
        assertEquals(3, levels.size(), "gold, diamond, emerald");
        // the player stands on the two marker blocks, as the owner's F3 gave it (36.7 66 62.8, 31.5 66 62.6, 22.2 65 33.7)
        assertEquals(Arrays.asList(36.5, 66, 62.5, 153.5, 0), levels.get(0).get("joueur"));
        assertEquals(Arrays.asList(31.5, 66, 62.5, 114.8, 3.4), levels.get(1).get("joueur"));
        assertEquals(Arrays.asList(22.5, 65, 33.5, -46.4, -7.9), levels.get(2).get("joueur"));
        // the zombie starts on the marker block, the first of its bridge
        assertEquals(Arrays.asList(31, 66, 51, 31, 59), levels.get(0).get("pont"), "straight, to the south");
        assertEquals(Arrays.asList(15, 65, 52, 26, 62), levels.get(1).get("pont"), "diagonal");
        assertEquals(Arrays.asList(31, 67, 49, 31, 36), levels.get(2).get("pont"), "high, to the north");
    }

    @Test
    void aLevelIsReadFromTheOrigin() {
        BowPractice.Level[] levels = BowPractice.levels(
                Collections.singletonList(new double[] {36.5, 66, 62.5, 153.5, 0}),
                Collections.singletonList(new int[] {31, 66, 51, 31, 59}), new int[] {26, 66, 50});
        assertEquals(1, levels.length);
        BowPractice.Level level = levels[0];
        assertArrayEquals(new double[] {10.5, 0, 12.5, 153.5, 0}, level.player, 1e-9);
        assertArrayEquals(new int[] {5, 0, 1}, level.first);
        assertArrayEquals(new int[] {5, 9}, level.last);
        assertArrayEquals(new double[] {0, 1}, level.way(), 1e-9, "straight along +z");
        assertEquals(8.0, level.length(), 1e-9);
        assertEquals(0.0, level.along(5.5, 1.5), 1e-9, "the middle of its first block");
        assertEquals(8.0, level.along(5.5, 9.5), 1e-9, "the middle of its last block");
        assertEquals(0.0, level.aside(5.5, 4.5), 1e-9, "on the bridge");
        assertTrue(level.aside(6.5, 4.5) < 0 || level.aside(6.5, 4.5) > 0, "off the bridge, to a side");
    }

    @Test
    void theDiagonalBridgeGoesStraightFromItsFirstBlockToItsLast() {
        BowPractice.Level level = BowPractice.levels(
                Collections.singletonList(new double[] {31.5, 66, 62.5, 114.8, 3.4}),
                Collections.singletonList(new int[] {15, 65, 52, 26, 62}), new int[] {0, 0, 0})[0];
        double[] way = level.way();
        assertEquals(1.0, Math.hypot(way[0], way[1]), 1e-9);
        assertTrue(way[0] > 0.6 && way[1] > 0.6, "to the south-east, as on the map");
        assertEquals(Math.hypot(11, 10), level.length(), 1e-9);
    }

    @Test
    void theRulesOfTheOwner() {
        assertEquals(2, BowPractice.AIR_HITS, "two hits in the air after the first arrow (the owner, 27/11)");
        assertEquals(5, BowPractice.ZONE, "the plain platform of a start");
        assertEquals(50.0, BowPractice.VOID, 1e-9, "about three seconds of fall to hit it in the air");
        assertEquals(1.5, BowPractice.PUSH, 1e-9, "more knockback than a zombie's own");
        assertEquals(0.13, BowPractice.STEP, 1e-9, "a little faster than a zombie (the owner, 28/11, night)");
        assertEquals(3, BowPractice.LEVELS.length, "three levels, the dyes of every training");
        assertEquals(3, BowPractice.plainCourse().levels.length, "the plain course has them too");
        assertEquals(2.0, BowPractice.clamp(5.0, -2.0, 2.0), 1e-9);
        assertEquals(-2.0, BowPractice.clamp(-5.0, -2.0, 2.0), 1e-9);
        assertEquals(1.0, BowPractice.clamp(1.0, -2.0, 2.0), 1e-9);
    }

    @Test
    void aZombieThatLandsOffItsBridgeIsSeen() {
        // the bridges of the owner's map: level 1 at 66 along x 31, level 3 at 67 over its first block
        BowPractice.Level[] levels = BowPractice.levels(
                java.util.Arrays.asList(new double[] {36.5, 66, 62.5, 153.5, 0}, new double[] {22.5, 65, 33.5, -46.4, -7.9}),
                java.util.Arrays.asList(new int[] {31, 66, 51, 31, 59}, new int[] {31, 67, 49, 31, 36}), new int[] {0, 0, 0});
        BowPractice.Level one = levels[0];
        BowPractice.Level three = levels[1];
        assertTrue(!BowPractice.offItsBridge(one, 31.5, 67, 55.5), "on its bridge");
        assertTrue(!BowPractice.offItsBridge(one, 31.5, 68, 50.5), "on the end of level 3, over its own: it walks back");
        assertTrue(BowPractice.offItsBridge(one, 33.5, 66, 60.5), "on the island, under its bridge");
        assertTrue(BowPractice.offItsBridge(three, 31.5, 67, 52.5), "knocked onto the bridge of level 1, under its own");
        assertTrue(BowPractice.offItsBridge(one, 27.5, 67, 55.5), "far to its side");
        assertTrue(!BowPractice.offItsBridge(one, 32.2, 67, 55.5), "a little to its side, still on it");
    }

    @Test
    void aWrongSectionIsSaid() {
        YamlConfiguration config = bundled();
        int spacing = config.getInt("espacement");
        ConfigurationSection section = config.getConfigurationSection("bow-practice");
        section.set("niveaux", Collections.emptyList());
        assertTrue(RagoPractice.checkBowPractice(section, spacing).startsWith("niveaux"));
    }
    @Test
    void thePlayerGoesAnywhereButOnTheBridges() {
        BowPractice.Level[] levels = BowPractice.levels(
                java.util.Arrays.asList(new double[] {36.5, 66, 62.5, 153.5, 0}, new double[] {31.5, 66, 62.5, 114.8, 3.4}),
                java.util.Arrays.asList(new int[] {31, 66, 51, 31, 59}, new int[] {15, 65, 52, 26, 62}), new int[] {26, 66, 50});
        assertTrue(BowPractice.onABridge(levels, 5.5, 1, 4.5), "on the straight bridge");
        assertTrue(BowPractice.onABridge(levels, 5.5, 2.2, 9.6), "just over its last block");
        assertFalse(BowPractice.onABridge(levels, 5.5, -3, 4.5), "under it, falling");
        assertFalse(BowPractice.onABridge(levels, 10.5, 0, 12.5), "on the start");
        assertFalse(BowPractice.onABridge(levels, 7.5, 1, 4.5), "two blocks aside");
        assertTrue(BowPractice.onABridge(levels, -5.5, 0, 7.5), "on the diagonal bridge");
    }

    @Test
    void theKnockbackOfTheZombieIsRead() {
        YamlConfiguration config = bundled();
        int spacing = config.getInt("espacement");
        ConfigurationSection section = config.getConfigurationSection("bow-practice");
        assertEquals(1.5, section.getDouble("recul"), 1e-9);
        assertNull(RagoPractice.checkBowPractice(section, spacing));
        section.set("recul", 9);
        assertTrue(RagoPractice.checkBowPractice(section, spacing).startsWith("recul"));
    }
}
