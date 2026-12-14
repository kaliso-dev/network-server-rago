package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class BattleRoyaleMapTest {

    private static final BattleRoyaleMap.Design DESIGN = BattleRoyaleMap.design();
    private static final CtfMaps.Plan PLAN = DESIGN.plan;

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(BattleRoyaleMap.WORLD);
        BattleRoyaleMap.layout(map);
        return map;
    }

    @Test
    void theMapHoldsSixteenTeamsAndOnlyItsModesPlayOnIt() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(16, map.completeTeams().size(), "Abel, 12/12: « De 4 a 16 joueurs », a colour each in the solo");
        assertTrue(MapStore.ownModesOnly(BattleRoyaleMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(BattleRoyaleMap.isBattleRoyaleMap("ragoatlas"));
        assertFalse(BattleRoyaleMap.isBattleRoyaleMap("Aquarium"));
        assertFalse(BattleRoyaleMap.isBattleRoyaleMap("RagoIsles"), "the map of the v2, no more played");
        assertEquals(BattleRoyaleMap.BUILD_LIMIT, map.buildLimit(), "the anti-tower");
        assertEquals(BattleRoyaleMap.VOID_Y, map.voidY());
        // its points come back the same from its bedwars.yml
        BedwarsMap back = BedwarsMap.fromYaml(BattleRoyaleMap.WORLD, map.toYaml());
        for (String name : new String[] {BattleRoyaleMap.CHESTS, BattleRoyaleMap.MIDDLES, BattleRoyaleMap.LANDINGS}) {
            assertEquals(map.spawnChoices().get(name).size(), back.spawnChoices().get(name).size(), name);
        }
        assertEquals(map.diamonds().size(), back.diamonds().size());
        assertEquals(map.emeralds().size(), back.emeralds().size());
    }

    @Test
    void everyTeamWaitsOnThePlatformInTheSkyOverTheBuildLimit() {
        BedwarsMap map = map();
        Set<Long> spots = new HashSet<>();
        for (TeamColor color : map.completeTeams()) {
            BedwarsMap.Team team = map.teams().get(color);
            assertEquals(BattleRoyaleMap.SKY + 1, team.spawn.blockY(), color + ": on the floor of the platform");
            int dx = team.spawn.blockX() - team.bed.blockX();
            int dz = team.spawn.blockZ() - team.bed.blockZ();
            assertEquals(1, BattleRoyaleGame.platformPart(dx, dz), color + ": inside the fence, at " + dx + ", " + dz);
            assertTrue(spots.add(Instance.key(dx, 0, dz)), color + ": a spot of its own");
            assertNull(team.upgrades, "no upgrade");
        }
        assertTrue(BattleRoyaleMap.SKY > BattleRoyaleMap.BUILD_LIMIT + 10, "nobody builds up to it");
    }

    @Test
    void theChestsStandFreeOnTheGroundEachInItsOwnPlace() {
        List<MapPoint> all = new ArrayList<>(DESIGN.chests);
        all.addAll(DESIGN.diamonds);
        all.addAll(DESIGN.emeralds);
        Set<Long> places = new HashSet<>();
        for (MapPoint chest : all) {
            int x = chest.blockX();
            int y = chest.blockY();
            int z = chest.blockZ();
            assertNull(PLAN.at(x, y, z), "free: " + chest);
            assertTrue(PLAN.solid(x, y - 1, z), "on something solid: " + chest);
            assertTrue(places.add(Instance.key(x, y, z)), "one chest a place: " + chest);
        }
        assertTrue(DESIGN.chests.size() >= 16, "a chest of tier 1 for each player at least: " + DESIGN.chests.size());
        assertTrue(DESIGN.diamonds.size() >= 8, "tier 2: " + DESIGN.diamonds.size());
        assertEquals(4, DESIGN.emeralds.size(), "tier 3: the spire, the temple and the two shrines");
    }

    @Test
    void aGliderPutDownStandsFree() {
        assertTrue(DESIGN.landings.size() >= 40, "the regions and the islets: " + DESIGN.landings.size());
        for (MapPoint landing : DESIGN.landings) {
            int x = landing.blockX();
            int y = landing.blockY();
            int z = landing.blockZ();
            assertNull(PLAN.at(x, y, z), "the feet: " + landing);
            assertNull(PLAN.at(x, y + 1, z), "the head: " + landing);
            assertTrue(PLAN.solid(x, y - 1, z), "the ground: " + landing);
        }
    }

    @Test
    void theSupplyDropsFallOnTheMiddlesOpenToTheSky() {
        assertEquals(BattleRoyaleMap.Region.values().length, DESIGN.middles.size(), "one a region");
        Set<BattleRoyaleMap.Region> regions = new HashSet<>();
        for (MapPoint middle : DESIGN.middles) {
            regions.add(BattleRoyaleMap.region(middle.x(), middle.z()));
        }
        assertEquals(BattleRoyaleMap.Region.values().length, regions.size(), "each in its own region");
        for (MapPoint middle : DESIGN.middles) {
            int x = middle.blockX();
            int z = middle.blockZ();
            assertEquals(BattleRoyaleMap.Y, middle.blockY());
            assertTrue(PLAN.solid(x, BattleRoyaleMap.FLOOR, z), "the ground: " + middle);
            for (int y = BattleRoyaleMap.Y; y <= BattleRoyaleMap.BUILD_LIMIT; y++) {
                assertNull(PLAN.at(x, y, z), "nothing over it: " + middle + " at y " + y);
            }
        }
    }

    @Test
    void theRegionsHaveANameEachThatFitsTheSidebar() {
        assertEquals(9, BattleRoyaleMap.Region.values().length, "the Citadel and eight around it");
        Set<String> titles = new HashSet<>();
        for (BattleRoyaleMap.Region region : BattleRoyaleMap.Region.values()) {
            assertTrue(titles.add(region.title), region + ": a name of its own");
            assertTrue(region.title.length() <= 16, region + ": short enough for the sidebar");
            assertEquals(region, BattleRoyaleMap.region(region.x, region.z), region + ": its middle is in it");
        }
        assertEquals(BattleRoyaleMap.Region.CITADEL, BattleRoyaleMap.region(3, -4));
        assertEquals(BattleRoyaleMap.Region.FROSTPEAK, BattleRoyaleMap.region(0, -BattleRoyaleMap.RING - 30), "north");
        assertEquals(BattleRoyaleMap.Region.OLD_HARBOR, BattleRoyaleMap.region(5, BattleRoyaleMap.RING), "south");
        assertEquals(BattleRoyaleMap.Region.WILLOWMERE, BattleRoyaleMap.region(BattleRoyaleMap.RING, 4), "east");
        assertEquals(BattleRoyaleMap.Region.QUARRY_HOLLOW, BattleRoyaleMap.region(-BattleRoyaleMap.RING, 0), "west");
    }

    @Test
    void theLavaOfTheCraterStaysInItsObsidianWhenTheMapBreaks() {
        int lava = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            if (entry.getValue().material != Material.STATIONARY_LAVA) {
                continue;
            }
            lava++;
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            for (int[] side : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                CtfMaps.Piece next = PLAN.at(x + side[0], y + side[1], z + side[2]);
                assertNotNull(next, "lava held at " + x + " " + y + " " + z);
                assertTrue(next.material == Material.STATIONARY_LAVA || BattleRoyaleGame.staysInMap(next.material),
                        "held by what stays: " + next.material + " by " + x + " " + y + " " + z);
            }
        }
        assertTrue(lava > 0, "the crater of Emberforge");
    }

    @Test
    void theBridgesLeadFromTheCitadelToTheFourIsletsAroundIt() {
        for (int i = 0; i <= BattleRoyaleMap.INNER; i++) {
            assertTrue(PLAN.solid(i, BattleRoyaleMap.FLOOR, 0), "east at " + i);
            assertTrue(PLAN.solid(-i, BattleRoyaleMap.FLOOR, 0), "west at " + i);
            assertTrue(PLAN.solid(0, BattleRoyaleMap.FLOOR, i), "south at " + i);
            assertTrue(PLAN.solid(0, BattleRoyaleMap.FLOOR, -i), "north at " + i);
        }
        // the gates of the walls stand open on them, three wide
        for (int y = BattleRoyaleMap.Y; y < BattleRoyaleMap.Y + 3; y++) {
            for (int wall = 12; wall <= 13; wall++) {
                for (int a = -1; a <= 1; a++) {
                    assertNull(PLAN.at(wall, y, a), "the east gate");
                    assertNull(PLAN.at(-wall, y, a), "the west gate");
                    assertNull(PLAN.at(a, y, wall), "the south gate");
                    assertNull(PLAN.at(a, y, -wall), "the north gate");
                }
            }
        }
    }

    @Test
    void everyBlockStandsBetweenTheVoidAndTheBuildLimit() {
        for (long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            assertTrue(y > BattleRoyaleMap.VOID_Y && y <= BattleRoyaleMap.BUILD_LIMIT, "y " + y);
            assertTrue(Math.abs(Instance.xOf(key)) <= 200 && Math.abs(Instance.zOf(key)) <= 200, "within 200 blocks");
        }
    }

    @Test
    void theLeavesNeverFallTheLaddersHangAndTheSandNeverDrops() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            if (piece.material == Material.LEAVES || piece.material == Material.LEAVES_2) {
                assertTrue((piece.data & 4) != 0, "leaves that never decay at " + x + " " + y + " " + z);
            } else if (piece.material == Material.LADDER) {
                int[][] support = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
                int[] on = support[piece.data - 2];
                assertTrue(PLAN.solid(x + on[0], y, z + on[1]), "a ladder on a wall at " + x + " " + y + " " + z);
            } else if (piece.material == Material.SAND || piece.material == Material.GRAVEL) {
                assertNotNull(PLAN.at(x, y - 1, z), "sand and gravel on something at " + x + " " + y + " " + z);
            } else if (piece.material == Material.CACTUS) {
                for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    assertFalse(PLAN.solid(x + side[0], y, z + side[1]), "a cactus with room around it at " + x + " " + z);
                }
            }
        }
    }

    @Test
    void theMapIsTheSameEachTime() {
        CtfMaps.Plan again = BattleRoyaleMap.plan();
        assertEquals(PLAN.blocks.size(), again.blocks.size());
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            CtfMaps.Piece other = again.blocks.get(entry.getKey());
            assertNotNull(other);
            assertEquals(entry.getValue().material, other.material);
            assertEquals(entry.getValue().data, other.data);
        }
    }
}
