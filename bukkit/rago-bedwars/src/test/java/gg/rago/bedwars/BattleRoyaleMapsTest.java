package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BattleRoyaleMapsTest {

    /** A map of four islands 40 blocks from its middle, its forges, generators and spawns. */
    private static BedwarsMap fourIslands(String world, int buildLimit) {
        BedwarsMap map = new BedwarsMap(world);
        int[][] sides = {{0, -40}, {40, 0}, {0, 40}, {-40, 0}};
        for (int i = 0; i < 4; i++) {
            BedwarsMap.Team team = map.team(TeamColor.values()[i]);
            int x = sides[i][0];
            int z = sides[i][1];
            team.spawn = new MapPoint(x + 0.5, 70, z + 0.5, 0f, 0f);
            team.bed = new MapPoint(x, 70, z / 2, 0f, 0f);
            team.generator = new MapPoint(x * 1.2 + 0.5, 69.5, z * 1.2 + 0.5, 0f, 0f);
            team.shop = new MapPoint(x + 3.5, 70, z + 0.5, 90f, 0f);
        }
        map.diamonds().add(new MapPoint(25.5, 68, 25.5, 0f, 0f));
        map.emeralds().add(new MapPoint(4.5, 75, 4.5, 0f, 0f));
        map.emeralds().add(new MapPoint(-3.5, 77, -3.5, 0f, 0f));
        map.setBuildLimit(buildLimit);
        map.setEnabled(true);
        return map;
    }

    private static List<String> names(int count) {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            names.add("Map" + i);
        }
        return names;
    }

    @Test
    void theNamesOfTheBattleRoyaleMaps() {
        assertEquals("BattleRoyale-2", BattleRoyaleMaps.world(2));
        assertTrue(BattleRoyaleMaps.isBattleRoyaleMap("BattleRoyale-1"));
        assertTrue(BattleRoyaleMaps.isBattleRoyaleMap("battleroyale-12"));
        assertFalse(BattleRoyaleMaps.isBattleRoyaleMap("BattleRoyale-1.part"));
        assertFalse(BattleRoyaleMaps.isBattleRoyaleMap("BattleRoyale"));
        assertFalse(BattleRoyaleMaps.isBattleRoyaleMap("Aquarium"));
        // only the modes that name them play them
        assertTrue(MapStore.ownModesOnly("BattleRoyale-3"));
    }

    @Test
    void eachMixIsOfDifferentMapsAndEachMapComesOnceBeforeAnyComesAgain() {
        for (int seed = 0; seed < 50; seed++) {
            List<List<String>> mixes = BattleRoyaleMaps.mixes(names(18), 3, 4, new Random(seed));
            assertEquals(3, mixes.size());
            Set<String> all = new HashSet<>();
            for (List<String> mix : mixes) {
                assertEquals(4, mix.size());
                assertEquals(4, new HashSet<>(mix).size());
                all.addAll(mix);
            }
            assertEquals(12, all.size());
            // five maps for three mixes of four: the first five drawn are all different, no mix has one twice
            List<List<String>> few = BattleRoyaleMaps.mixes(names(5), 3, 4, new Random(seed));
            List<String> drawn = new ArrayList<>();
            for (List<String> mix : few) {
                assertEquals(4, new HashSet<>(mix).size());
                drawn.addAll(mix);
            }
            assertEquals(5, new HashSet<>(drawn.subList(0, 5)).size());
        }
    }

    @Test
    void tooFewMapsMakeNoMix() {
        assertTrue(BattleRoyaleMaps.mixes(Arrays.asList("A", "B", "a"), 3, 4, new Random(1)).isEmpty());
        assertEquals(Collections.singletonList(Arrays.asList("A", "B")).size(),
                BattleRoyaleMaps.mixes(Arrays.asList("A", "B", "b"), 1, 2, new Random(1)).size());
        assertTrue(BattleRoyaleMaps.mixes(names(8), 0, 4, new Random(1)).isEmpty());
    }

    /** The box of chunks {minX, minZ, maxX, maxZ} once moved so. */
    private static int[] moved(int[] box, int[] move) {
        return new int[] {box[0] + move[0], box[1] + move[1], box[2] + move[0], box[3] + move[1]};
    }

    @Test
    void fourMapsGoTwoByTwoAgainstTheGap() {
        // maps of 160, 192 and 224 blocks, centred as those of Ranked Bedwars, and one off centre
        int[][] boxes = {{-5, -5, 4, 4}, {-6, -6, 5, 5}, {-7, -7, 6, 6}, {-3, -9, 8, 2}};
        for (int gap = 0; gap <= 3; gap++) {
            int[][] moves = BattleRoyaleMaps.grid(boxes, gap);
            int[][] placed = new int[4][];
            for (int i = 0; i < 4; i++) {
                placed[i] = moved(boxes[i], moves[i]);
            }
            // north-west, north-east, south-west, south-east, each against the gap
            assertEquals(-1, placed[0][2]);
            assertEquals(-1, placed[0][3]);
            assertEquals(gap, placed[1][0]);
            assertEquals(-1, placed[1][3]);
            assertEquals(-1, placed[2][2]);
            assertEquals(gap, placed[2][1]);
            assertEquals(gap, placed[3][0]);
            assertEquals(gap, placed[3][1]);
            for (int i = 0; i < 4; i++) {
                for (int j = i + 1; j < 4; j++) {
                    boolean apart = placed[i][2] < placed[j][0] || placed[j][2] < placed[i][0]
                            || placed[i][3] < placed[j][1] || placed[j][3] < placed[i][1];
                    assertTrue(apart, "maps " + i + " and " + j + " overlap with a gap of " + gap);
                }
            }
        }
        assertThrows(IllegalArgumentException.class, () -> BattleRoyaleMaps.grid(new int[5][4], 1));
    }

    @Test
    void twoMapsGoSideBySideCentredOnTheGap() {
        int[][] moves = BattleRoyaleMaps.grid(new int[][] {{-5, -5, 4, 4}, {-7, -7, 6, 6}}, 1);
        int[] west = moved(new int[] {-5, -5, 4, 4}, moves[0]);
        int[] east = moved(new int[] {-7, -7, 6, 6}, moves[1]);
        assertEquals(-1, west[2]);
        assertEquals(1, east[0]);
        // the middle of each, in blocks, within half a chunk of the middle of the gap (8)
        assertTrue(Math.abs(8 * (west[1] + west[3] + 1) - BattleRoyaleMaps.middle(1)) <= 8);
        assertTrue(Math.abs(8 * (east[1] + east[3] + 1) - BattleRoyaleMaps.middle(1)) <= 8);
    }

    @Test
    void theLayoutWaitsOnThePlatformAndMovesThePointsOfTheMaps() {
        BedwarsMap aquarium = fourIslands("Aquarium", 111);
        BedwarsMap archway = fourIslands("Archway", 87);
        archway.addRemoval(new BedwarsMap.Removal(-2, 80, -2, 2, 82, 2, Collections.singletonList(Material.WOOL)));
        int[][] moves = {{-5, -5}, {7, -6}};
        BedwarsMap map = BattleRoyaleMaps.layout("BattleRoyale-1", Arrays.asList(aquarium, archway), moves, 1);
        assertEquals("BattleRoyale-1", map.world());
        assertTrue(map.playable());
        assertEquals(8, map.sides());
        assertEquals(111, map.buildLimit());
        assertEquals(Math.min(aquarium.voidY(), archway.voidY()), map.voidY());
        int floor = 111 + BattleRoyaleMaps.SKY_ABOVE;
        for (BedwarsMap.Team team : map.teams().values()) {
            assertEquals(floor + 1, team.spawn.y());
            double dx = team.spawn.x() - 8.5;
            double dz = team.spawn.z() - 8.5;
            assertTrue(Math.hypot(dx, dz) <= BattleRoyaleMaps.SKY_RING + 1, "on the platform: " + team.spawn);
            assertEquals(new MapPoint(8.5, floor + 1, 8.5, 0f, 0f), team.bed);
        }
        assertEquals(new MapPoint(8.5, floor + BattleRoyaleMaps.SPECTATORS_ABOVE, 8.5, 0f, 90f), map.spectators());
        // the points of the maps, moved with them
        assertEquals(2, map.diamonds().size());
        assertEquals(new MapPoint(25.5 - 80, 68, 25.5 - 80, 0f, 0f), map.diamonds().get(0));
        assertEquals(new MapPoint(25.5 + 112, 68, 25.5 - 96, 0f, 0f), map.diamonds().get(1));
        assertEquals(4, map.emeralds().size());
        List<MapPoint> bases = map.spawnChoices().get(BattleRoyaleMaps.BASES);
        assertEquals(8, bases.size());
        assertEquals(new MapPoint(0.5 - 80, 69.5, -48 + 0.5 - 80, 0f, 0f), bases.get(0));
        List<MapPoint> middles = map.spawnChoices().get(BattleRoyaleMaps.MIDDLES);
        assertEquals(Arrays.asList(new MapPoint(0.5 - 80, 76, 0.5 - 80, 0f, 0f), new MapPoint(0.5 + 112, 76, 0.5 - 96, 0f, 0f)),
                middles);
        assertEquals(8, map.spawnChoices().get(BattleRoyaleMaps.SPAWNS).size());
        assertEquals(1, map.removals().size());
        BedwarsMap.Removal removal = map.removals().get(0);
        assertEquals(-2 + 112, removal.minX);
        assertEquals(-2 - 96, removal.minZ);
        assertEquals(2 + 112, removal.maxX);
        assertEquals(Collections.singletonList(Material.WOOL), removal.materials);
        // and it reads back from its file as it is
        assertEquals(map.toYaml(), map.copy().toYaml());
    }

    @Test
    void theMapsAreMovedIntoOneWorldWithoutTheirBeds(@TempDir File container) throws IOException {
        List<BedwarsMap> sources = new ArrayList<>();
        String[] names = {"North", "East", "South", "West"};
        for (int i = 0; i < 4; i++) {
            File folder = new File(container, names[i]);
            // a map of 2 by 2 chunks around its middle, and a chunk of void far away
            RegionFilesTest.world(folder, RegionFilesTest.chunk(-1, -1, true, i == 0), RegionFilesTest.chunk(0, -1, true, false),
                    RegionFilesTest.chunk(-1, 0, true, false), RegionFilesTest.chunk(0, 0, true, false),
                    RegionFilesTest.chunk(40, 40, false, false));
            sources.add(fourIslands(names[i], 90 + i));
        }
        Files.write(new File(new File(container, "North"), "level.dat").toPath(), new byte[] {42});
        File part = new File(container, "BattleRoyale-1.part");
        BattleRoyaleMaps.Made made = BattleRoyaleMaps.assemble(container, part, "BattleRoyale-1", sources, 1);
        assertEquals(16, made.chunks);
        assertEquals(2, made.beds);
        assertEquals(Arrays.asList(names), made.names);
        assertEquals(93, made.map.buildLimit());
        assertTrue(Arrays.equals(new byte[] {42}, Files.readAllBytes(new File(part, "level.dat").toPath())));
        Set<String> places = new HashSet<>();
        int beds = 0;
        for (RegionFiles.Stored stored : RegionFiles.read(part)) {
            Nbt.Compound root = stored.parse();
            places.add(stored.x + "," + stored.z);
            beds += RegionFiles.clear(root, RegionFiles.BED_ID);
            Nbt.Compound chest = (Nbt.Compound) RegionFiles.level(root).list("TileEntities").items.get(0);
            assertEquals(stored.x * 16 + 3, chest.get("x"));
            assertEquals(stored.z * 16 + 4, chest.get("z"));
        }
        assertEquals(0, beds);
        // the boxes of 2 by 2 chunks against the gap (chunk 0 on each axis)
        assertEquals(new HashSet<>(Arrays.asList("-2,-2", "-1,-2", "-2,-1", "-1,-1", "1,-2", "2,-2", "1,-1", "2,-1",
                "-2,1", "-1,1", "-2,2", "-1,2", "1,1", "2,1", "1,2", "2,2")), places);
        // a map with no block stops it
        File empty = new File(container, "Empty");
        RegionFilesTest.world(empty, RegionFilesTest.chunk(0, 0, false, false));
        List<BedwarsMap> withEmpty = new ArrayList<>(sources.subList(0, 3));
        withEmpty.add(fourIslands("Empty", 90));
        assertThrows(IOException.class, () -> BattleRoyaleMaps.assemble(container, part, "BattleRoyale-1", withEmpty, 1));
    }

    @Test
    void theSettingsOfTheBattleRoyale() {
        org.bukkit.configuration.file.YamlConfiguration config = new org.bukkit.configuration.file.YamlConfiguration();
        BedwarsSettings.BattleRoyaleRules rules = BedwarsSettings.battleRoyale(config);
        assertEquals(18, rules.maps.size());
        assertEquals(3, rules.mixes);
        assertEquals(4, rules.mapsPerMix);
        config.set("battle-royale.zone-paliers-secondes", Arrays.asList(300, 100));
        config.set("battle-royale.zone-tailles", Arrays.asList(30, 150));
        rules = BedwarsSettings.battleRoyale(config);
        assertTrue(Arrays.equals(new int[] {100, 300}, rules.zoneSteps));
        assertTrue(Arrays.equals(new int[] {150, 30}, rules.zoneSizes));
        config.set("battle-royale.zone-tailles", Arrays.asList(30));
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.battleRoyale(config));
        config.set("battle-royale.zone-tailles", Arrays.asList(30, 30));
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.battleRoyale(config));
        config.set("battle-royale.zone-tailles", "big");
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.battleRoyale(config));
        config.set("battle-royale.zone-tailles", null);
        config.set("battle-royale.zone-paliers-secondes", null);
        config.set("battle-royale.cartes-par-melange", 5);
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.battleRoyale(config));
    }
}
