package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The block placement on the owner's maps, and the block extend on Double Block Ladder. */
class BlockMapsTest {

    private static YamlConfiguration bundled() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
    }

    @Test
    void theBundledBlockPlacementMapsAreCheckedAndHaveTwoStarts() {
        YamlConfiguration config = bundled();
        List<Map<?, ?>> maps = config.getMapList("block-fight.cartes");
        assertEquals(3, maps.size());
        Set<String> names = new HashSet<>();
        for (Map<?, ?> map : maps) {
            assertNull(RagoPractice.checkZoneMap(map, config.getInt("espacement")), String.valueOf(map));
            assertTrue(names.add(String.valueOf(map.get("monde"))));
            assertEquals(2, ((List<?>) map.get("departs")).size(), String.valueOf(map.get("monde")));
        }
        // as on Minemen: the hits are the points, first to 100
        assertEquals(100, config.getInt("points-pour-gagner.block-fight"));
    }

    @Test
    void theBundledBlockExtendIsChecked() {
        YamlConfiguration config = bundled();
        ConfigurationSection section = config.getConfigurationSection("block-extend");
        assertNotNull(section);
        assertNull(RagoPractice.checkBlockExtend(section, config.getInt("espacement")));
        // the owner's map Double Block Ladder (28/11, evening): its /tp and its zombie's /summon
        assertEquals("Double Block Ladder", section.getString("monde"));
        assertEquals(java.util.Arrays.asList(0.5, 100, 0.5, 180, 0), section.getList("joueur"));
        assertEquals(java.util.Arrays.asList(0.5, 100, -1.5, 0), section.getList("bot"));
        assertEquals(87, section.getInt("sol"));
    }

    @Test
    void aWrongBlockExtendIsToldWhy() throws Exception {
        YamlConfiguration config = bundled();
        int spacing = config.getInt("espacement");
        ConfigurationSection section = config.getConfigurationSection("block-extend");
        section.set("joueur", java.util.Arrays.asList(0.5, 100, 0.5));
        assertTrue(RagoPractice.checkBlockExtend(section, spacing).startsWith("joueur"));
        section.set("joueur", java.util.Arrays.asList(0.5, 100, 0.5, 180, 0));
        section.set("bot", java.util.Arrays.asList(0.5, 100, -9.5, 0));
        assertTrue(RagoPractice.checkBlockExtend(section, spacing).startsWith("bot"), "out of reach");
        section.set("bot", java.util.Arrays.asList(0.5, 100, -1.5, 0));
        section.set("sol", 99);
        assertTrue(RagoPractice.checkBlockExtend(section, spacing).startsWith("sol"), "the floor under the start");
        section.set("sol", 87);
        assertNull(RagoPractice.checkBlockExtend(section, spacing));
    }

    @Test
    void ragoBotHitsAsTheZombieOfTheMap() {
        // the sword of Knockback II of the map's zombie, RagoBot facing south (yaw 0) at the player
        assertEquals(2, BlockExtendTraining.KNOCKBACK);
        double[] push = BlockExtendTraining.hitBy(0, -0.0784, 0, 0.5, -1.5, 0.5, 0.5, 0f, BlockExtendTraining.KNOCKBACK);
        assertEquals(0.0, push[0], 1e-9, "straight back: no side");
        assertEquals(0.4 + 2 * 0.5, push[2], 1e-9, "0.4 of any hit, 0.5 for each level of Knockback");
        assertEquals(-0.0392 + 0.4 + 0.1, push[1], 1e-9, "0.4 up at most, then 0.1 of the Knockback");
        double[] plain = BlockExtendTraining.hitBy(0, -0.0784, 0, 0.5, -1.5, 0.5, 0.5, 0f, 0);
        assertEquals(0.4, plain[2], 1e-9, "without Knockback: a hit of a fight");
        // a second before the hit (the owner: "attend 1 seconde avant de le frapper")
        assertEquals(20, BlockExtendTraining.WAIT_TICKS);
        // the map's own leftovers (white wool, ladders) are left out; its coloured wool stays
        MapCopy copy = MapCopy.of(0, 0, 0, 35, 0, 1, 0, 0, 35, 5, 2, 0, 0, 65, 3, 3, 0, 0, 1, 0);
        List<int[]> out = BlockExtendTraining.leftovers(copy);
        assertEquals(2, out.size());
        assertArrayEquals(new int[] {0, 0, 0}, out.get(0));
        assertArrayEquals(new int[] {2, 0, 0}, out.get(1));
        assertEquals(1, BlockExtendTraining.variants().length, "one level: the map");
        // the start of a frozen player: a step or a turn is not still
        org.bukkit.Location start = new org.bukkit.Location(null, 10.5, 64, 10.5, 179.4f, 1.4f);
        assertTrue(BlockExtendTraining.still(new org.bukkit.Location(null, 10.5, 64, 10.5, -180.6f, 1.4f), start));
        assertTrue(!BlockExtendTraining.still(new org.bukkit.Location(null, 10.5, 64, 10.6, 179.4f, 1.4f), start));
    }

    @Test
    void aBedOfAFireballMapIsTheSideOfTheNearerStart() {
        double[] west = {-80.5, 1, 0.5, -90};
        double[] east = {80.5, 1, 0.5, 90};
        assertEquals(0, FireballFight.nearer(west, east, -70, 3));
        assertEquals(1, FireballFight.nearer(west, east, 75, -3));
        assertEquals(0, FireballFight.nearer(west, east, 0, 0), "in the very middle: the first side");
        assertTrue(bundled().isList("fireball.cartes"));
    }

    @Test
    void theCopyFindsItsBeds() {
        MapCopy copy = MapCopy.of(1, 0, 0, 26, 1, 2, 0, 0, 26, 9, 5, 0, 0, 35, 0);
        assertEquals(2, copy.find(26).size());
        assertArrayEquals(new int[] {2, 0, 0}, copy.find(26).get(1));
        assertTrue(copy.find(41).isEmpty());
    }

    @Test
    void theMarkersOfTheMapBecomeTheWoolNextToThem() {
        MapCopy copy = MapCopy.of(
                0, 0, 0, 41, 0, // gold, next to blue wool
                1, 0, 0, 35, 11,
                5, 0, 5, 57, 0, // diamond, alone
                9, 0, 9, 133, 0, // emerald, on red wool
                9, -1, 9, 35, 14,
                3, 0, 3, 1, 0); // stone stays
        MapCopy played = copy.markersAsWool(41, 57, 133);
        assertEquals(35 << 4 | 11, played.blockAt(0, 0, 0));
        assertEquals(35 << 4, played.blockAt(5, 0, 5));
        assertEquals(35 << 4 | 14, played.blockAt(9, 0, 9));
        assertEquals(1 << 4, played.blockAt(3, 0, 3));
        assertEquals(41 << 4, copy.blockAt(0, 0, 0), "the copy itself is left as it was");
        assertEquals(0, played.blockAt(7, 7, 7));
    }

    @Test
    void theBundledArenaIsTheGreenOneInItsWalls() {
        YamlConfiguration config = bundled();
        List<Map<?, ?>> maps = config.getMapList("block-fight-arena.cartes");
        assertEquals(1, maps.size());
        assertNull(RagoPractice.checkZoneMap(maps.get(0), config.getInt("espacement")));
        assertEquals("Arena", maps.get(0).get("monde"));
    }

    @Test
    void theSlimeThrowsWhoeverStandsOnIt() {
        int[] pad = {36, -2, -37};
        // on its top, in the middle, at an edge, a bit above it
        assertTrue(BlockArena.onPad(36.5, -1, -36.5, pad));
        assertTrue(BlockArena.onPad(35.8, -1, -36.5, pad));
        assertTrue(BlockArena.onPad(36.5, -0.6, -36.5, pad));
        // beside it on the floor of the pit, off it, high above it, on the grass
        assertTrue(!BlockArena.onPad(35.6, -2, -36.5, pad));
        assertTrue(!BlockArena.onPad(38.0, -1, -36.5, pad));
        assertTrue(!BlockArena.onPad(36.5, 0.2, -36.5, pad));
        assertTrue(!BlockArena.onPad(36.5, 1, -36.5, pad));
    }

    @Test
    void theSlimeThrowsUpAndTheWayThePlayerLooks() {
        // yaw 0: south, +z; 90: west, -x
        double[] south = BlockArena.launch(0f);
        assertEquals(0, south[0], 1e-9);
        assertEquals(BlockArena.LAUNCH_FORWARD, south[2], 1e-9);
        double[] west = BlockArena.launch(90f);
        assertEquals(-BlockArena.LAUNCH_FORWARD, west[0], 1e-9);
        assertEquals(0, west[2], 1e-9);
        assertEquals(BlockArena.LAUNCH_UP, west[1], 1e-9);
        // the client's own physics: three blocks up, about two forward when back on a floor two above
        double y = 0;
        double x = 0;
        double vy = BlockArena.LAUNCH_UP;
        double vx = BlockArena.LAUNCH_FORWARD;
        double top = 0;
        do {
            y += vy;
            x += vx;
            vy = (vy - 0.08) * 0.98;
            vx *= 0.91;
            top = Math.max(top, y);
        } while (vy > 0 || y > 2);
        assertTrue(top > 3 && top < 3.3, "up " + top);
        assertTrue(x > 1.8 && x < 2.4, "forward " + x);
    }

    @Test
    void theGoldMarkerOfTheArenaGoes() {
        MapCopy copy = MapCopy.of(0, 0, 0, 2, 0, 0, 1, 0, 41, 0, 36, -2, -37, 165, 0);
        List<MapZones.ZoneMap> maps = RagoPractice.withoutBlocks(
                java.util.Collections.singletonList(new MapZones.ZoneMap("Arena", copy)), RagoPractice.GOLD_ID);
        MapCopy kept = maps.get(0).copy;
        assertEquals(2, kept.size());
        assertEquals(0, kept.blockAt(0, 1, 0));
        assertEquals(1, kept.find(BlockArena.SLIME_ID).size());
    }
}
