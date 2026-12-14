package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/**
 * Rising Void (Abel, 2/12; 13/12), without a server: its island and its structures, the void's
 * clock, the edge, the wool that never runs out, the supply chests, the end, the settings.
 */
class RisingVoidGameTest {

    private static final BedwarsSettings.RisingVoidRules RULES = BedwarsSettings.RisingVoidRules.DEFAULT;

    private static BedwarsMap island() {
        BedwarsMap map = new BedwarsMap(RisingVoidMap.WORLD);
        RisingVoidMap.layout(map);
        return map;
    }

    @Test
    void theIslandIsPlayableByFourTeams() {
        BedwarsMap map = island();
        assertTrue(map.playable());
        assertEquals(4, map.sides(), "1v1, 2v2 and 1v1v1v1");
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no generator");
        assertTrue(MapStore.ownModesOnly(RisingVoidMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("risingvoid"));
        assertFalse(MapStore.ownModesOnly(DemoMap.WORLD));
        assertTrue(map.voidY() < RisingVoidMap.BOTTOM, "the void of the map under the island");
        assertEquals(RisingVoidMap.BUILD_LIMIT, map.buildLimit());
    }

    @Test
    void eachTeamStandsOnItsColourAndFacesTheMiddle() {
        BedwarsMap map = island();
        CtfMaps.Plan plan = RisingVoidMap.plan();
        for (TeamColor color : new TeamColor[] {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW}) {
            MapPoint spawn = map.team(color).spawn;
            CtfMaps.Piece under = plan.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertNotNull(under, "ground under " + color);
            assertEquals(Material.STAINED_CLAY, under.material, color + " on a square of its colour");
            assertEquals(color.woolData(), under.data);
            assertNull(plan.at(spawn.blockX(), spawn.blockY(), spawn.blockZ()), "room to stand");
            assertNull(plan.at(spawn.blockX(), spawn.blockY() + 1, spawn.blockZ()));
            // looking along the yaw goes towards the middle
            double yaw = Math.toRadians(spawn.yaw());
            double lookX = -Math.sin(yaw);
            double lookZ = Math.cos(yaw);
            assertTrue(lookX * -spawn.x() + lookZ * -spawn.z() > 0, color + " faces the middle");
        }
        assertEquals(-90f, map.team(TeamColor.RED).spawn.yaw(), 0.01, "red in the west looks east");
    }

    @Test
    void theIslandThinsDownToItsBottom() {
        CtfMaps.Plan plan = RisingVoidMap.plan();
        assertNotNull(plan.at(RisingVoidMap.RADIUS, RisingVoidMap.FLOOR, 0), "the edge of the top");
        assertNull(plan.at(RisingVoidMap.RADIUS, RisingVoidMap.BOTTOM, 0), "thinner below");
        assertNotNull(plan.at(0, RisingVoidMap.BOTTOM, 0), "the bottom under the middle");
        assertNull(plan.at(0, RisingVoidMap.BOTTOM - 1, 0), "nothing under the bottom");
        assertTrue(RisingVoidMap.inArena(RisingVoidMap.RADIUS, -RisingVoidMap.RADIUS), "the whole island in the arena");
        assertFalse(RisingVoidMap.inArena(RisingVoidMap.ARENA + 1, 0));
        assertTrue(RisingVoidMap.inDisc(RisingVoidMap.SPAWN + 1, 0, RisingVoidMap.RADIUS), "the square of a spawn on the island");
        assertFalse(RisingVoidMap.inDisc(RisingVoidMap.RADIUS, RisingVoidMap.RADIUS, RisingVoidMap.RADIUS));
    }

    @Test
    void theVoidRisesAfterTheCalmThenAtItsPace() {
        assertFalse(RisingVoidGame.risesAt(RULES, RULES.calm - 1), "calm");
        assertTrue(RisingVoidGame.risesAt(RULES, RULES.calm), "the first layer at the end of the calm");
        assertFalse(RisingVoidGame.risesAt(RULES, RULES.calm + 1));
        assertTrue(RisingVoidGame.risesAt(RULES, RULES.calm + RULES.rise));
        assertTrue(RisingVoidGame.risesAt(RULES, RULES.calm + 10 * RULES.rise));
        assertTrue(RisingVoidGame.warnsAt(RULES, RULES.calm - RULES.warning), "red glass before the first");
        assertTrue(RisingVoidGame.warnsAt(RULES, RULES.calm + RULES.rise - RULES.warning));
        assertFalse(RisingVoidGame.warnsAt(RULES, RULES.calm));
        assertEquals(RULES.calm, RisingVoidGame.secondsToRise(RULES, 0));
        assertEquals(0, RisingVoidGame.secondsToRise(RULES, RULES.calm));
        assertEquals(RULES.rise - 1, RisingVoidGame.secondsToRise(RULES, RULES.calm + 1));
        assertEquals(1, RisingVoidGame.secondsToRise(RULES, RULES.calm + RULES.rise - 1));
        BedwarsSettings.RisingVoidRules noWarning = new BedwarsSettings.RisingVoidRules(0, 5, 0, 30, 64, 12, 40, 8, 360, 1, 2);
        for (int second = 0; second < 30; second++) {
            assertFalse(RisingVoidGame.warnsAt(noWarning, second), "no red glass when alerte-secondes is 0");
        }
    }

    @Test
    void theWoolNeverRunsOut() {
        assertEquals(64, RULES.wool, "a full stack (Abel, 13/12: « rajoute infini de blocks »)");
        assertEquals(RULES.wool, RisingVoidGame.woolToGive(RULES, 0), "the last block placed: a full stack again");
        assertEquals(1, RisingVoidGame.woolToGive(RULES, RULES.wool - 1), "each block placed comes back");
        assertEquals(0, RisingVoidGame.woolToGive(RULES, RULES.wool));
        assertEquals(0, RisingVoidGame.woolToGive(RULES, RULES.wool + 20), "never less than nothing");
    }

    @Test
    void nobodyBuildsHigherThanAFewBlocksAboveTheVoid() {
        int start = RisingVoidMap.BOTTOM - 1;
        assertFalse(RisingVoidGame.tooHigh(RULES, start, start + RULES.height), "up to hauteur-max above the void");
        assertTrue(RisingVoidGame.tooHigh(RULES, start, start + RULES.height + 1), "no endless tower");
        assertFalse(RisingVoidGame.tooHigh(RULES, start, RisingVoidMap.FLOOR + 4), "room to fight on the island at the start");
        assertTrue(RisingVoidGame.tooHigh(RULES, start, RisingVoidMap.SPIRE_TOP - 1),
                "the top of the Spire is out of reach at the start: it opens as the void rises");
        assertFalse(RisingVoidGame.tooHigh(RULES, start + 10, RisingVoidMap.SPIRE_TOP - 1));
    }

    /**
     * Each structure comes within reach (a block placed under its top, at most hauteur-max above the
     * void) a while before the void eats it, and from the island to the Crown there is always some
     * ground of the map in reach: the map is never bare until its last piece goes.
     */
    @Test
    void eachStructureComesIntoPlayBeforeTheVoidTakesIt() {
        CtfMaps.Plan plan = RisingVoidMap.plan();
        for (int top : new int[] {RisingVoidMap.FLOOR, RisingVoidMap.OUTPOST, RisingVoidMap.SPIRE_TOP, RisingVoidMap.RING,
                RisingVoidMap.CROWN}) {
            int reached = Math.max(RisingVoidMap.BOTTOM - 1, top - 1 - RULES.height);
            int rises = top - reached;
            assertTrue(rises >= 4, "height " + top + ": " + rises + " rises of the void in play");
        }
        int highest = 0;
        for (long key : plan.blocks.keySet()) {
            highest = Math.max(highest, Instance.yOf(key));
        }
        for (int voidTop = RisingVoidMap.BOTTOM - 1; voidTop < highest; voidTop++) {
            boolean ground = false;
            for (long key : plan.blocks.keySet()) {
                int y = Instance.yOf(key);
                if (y > voidTop && y <= voidTop + RULES.height + 1) {
                    ground = true;
                    break;
                }
            }
            assertTrue(ground, "some ground of the map within reach when the void is at " + voidTop);
        }
        assertTrue(highest < RisingVoidMap.BUILD_LIMIT);
    }

    @Test
    void theMapIsTheSameFromEachStart() {
        CtfMaps.Plan plan = RisingVoidMap.plan();
        for (Map.Entry<Long, CtfMaps.Piece> block : plan.blocks.entrySet()) {
            int x = Instance.xOf(block.getKey());
            int y = Instance.yOf(block.getKey());
            int z = Instance.zOf(block.getKey());
            assertTrue(RisingVoidMap.inArena(x, z), "in the arena: " + x + " " + y + " " + z);
            CtfMaps.Piece turned = plan.at(-z, y, x);
            assertNotNull(turned, "a quarter turn of " + x + " " + y + " " + z);
            assertEquals(block.getValue().material, turned.material, x + " " + y + " " + z);
            if (block.getValue().material != Material.STAINED_CLAY) {
                assertEquals(block.getValue().data, turned.data, x + " " + y + " " + z);
            }
        }
    }

    @Test
    void theStructuresStandWhereTheyShould() {
        CtfMaps.Plan plan = RisingVoidMap.plan();
        // the Spire: its column, a ledge on each face, a bracket at each corner, its platform jutting out
        assertNotNull(plan.at(0, RisingVoidMap.SPIRE_TOP - 1, 0), "the column");
        assertNotNull(plan.at(2, RisingVoidMap.LEDGE, 0), "a ledge");
        assertNull(plan.at(2, RisingVoidMap.LEDGE + 1, 0), "room to stand on the ledge");
        assertNotNull(plan.at(2, RisingVoidMap.BRACKET, 2), "a bracket at a corner");
        assertNotNull(plan.at(RisingVoidMap.SPIRE_HALF, RisingVoidMap.SPIRE_TOP, 0), "the platform juts out");
        assertNull(plan.at(RisingVoidMap.SPIRE_HALF, RisingVoidMap.SPIRE_TOP, RisingVoidMap.SPIRE_HALF), "without its corners");
        // the outposts: a floor, the outer wall, the roof at the back, open towards the middle
        assertNotNull(plan.at(RisingVoidMap.OUTPOST_NEAR, RisingVoidMap.OUTPOST, RisingVoidMap.OUTPOST_NEAR));
        assertNotNull(plan.at(RisingVoidMap.OUTPOST_FAR, RisingVoidMap.OUTPOST + 2, RisingVoidMap.OUTPOST_NEAR), "outer wall");
        assertNull(plan.at(RisingVoidMap.OUTPOST_NEAR, RisingVoidMap.OUTPOST + 1, RisingVoidMap.OUTPOST_NEAR), "open inside");
        assertNotNull(plan.at(RisingVoidMap.OUTPOST_FAR, RisingVoidMap.OUTPOST + 3, RisingVoidMap.OUTPOST_FAR), "the roof");
        // twelve posts in the void, off the island, each lit on top
        Set<String> posts = new HashSet<>();
        for (int[] post : RisingVoidMap.POSTS) {
            assertFalse(RisingVoidMap.inDisc(post[0], post[1], RisingVoidMap.RADIUS), "a post off the island");
            for (int quarters = 0; quarters < 4; quarters++) {
                int[] at = RisingVoidMap.turned(post[0], post[1], quarters);
                assertEquals(Material.SEA_LANTERN, plan.at(at[0], RisingVoidMap.POST_TOP, at[1]).material);
                assertNotNull(plan.at(at[0], RisingVoidMap.POST_BOTTOM, at[1]));
                posts.add(at[0] + " " + at[1]);
            }
        }
        assertEquals(12, posts.size());
        // the Ring, cut on the diagonals; the Crown over the middle, with its points of gold
        assertNotNull(plan.at(10, RisingVoidMap.RING, 0));
        assertNull(plan.at(7, RisingVoidMap.RING, 7), "a gap on the diagonal");
        assertFalse(RisingVoidMap.inRing(7, 7));
        assertNotNull(plan.at(0, RisingVoidMap.CROWN, 0));
        assertEquals(Material.GOLD_BLOCK, plan.at(2, RisingVoidMap.CROWN + 1, 0).material);
        // nothing over a start: room to jump and to build up
        for (TeamColor color : RisingVoidMap.COLORS) {
            int[] at = RisingVoidMap.spawnOf(color);
            for (int y = RisingVoidMap.Y; y < RisingVoidMap.CROWN + 2; y++) {
                assertNull(plan.at(at[0], y, at[1]), color + " at " + y);
            }
        }
    }

    @Test
    void theEdgeClosesInStepByStep() {
        assertEquals(RisingVoidMap.ARENA, RisingVoidGame.edgeAt(RULES, 0), "the whole arena at the start");
        assertEquals(RisingVoidMap.ARENA, RisingVoidGame.edgeAt(RULES, RULES.calm + RULES.edgeEvery - 1));
        assertEquals(RisingVoidMap.ARENA - 2, RisingVoidGame.edgeAt(RULES, RULES.calm + RULES.edgeEvery), "2 blocks in");
        assertEquals(RisingVoidMap.ARENA - 4, RisingVoidGame.edgeAt(RULES, RULES.calm + 2 * RULES.edgeEvery));
        assertEquals(RULES.edgeMin, RisingVoidGame.edgeAt(RULES, 100_000), "never under bord-min");
        assertEquals(RULES.edgeMin, RisingVoidGame.edgeAt(RULES, RULES.duration), "at its least before the end");
        for (int second = 1; second < RULES.duration; second++) {
            int before = RisingVoidGame.edgeAt(RULES, second - 1);
            int now = RisingVoidGame.edgeAt(RULES, second);
            assertTrue(now == before || now == before - 2, "one step at a time, at " + second);
        }
        BedwarsSettings.RisingVoidRules never = new BedwarsSettings.RisingVoidRules(30, 8, 3, 30, 64, 12, 0, 8, 360, 1, 2);
        assertEquals(RisingVoidMap.ARENA, RisingVoidGame.edgeAt(never, 100_000), "bord-secondes 0: it never closes");
        // the least edge still holds the Spire's platform and the Crown
        assertTrue(RisingVoidGame.inEdge(RULES.edgeMin, RisingVoidMap.SPIRE_HALF, -RisingVoidMap.SPIRE_HALF));
        assertTrue(RisingVoidGame.inEdge(RULES.edgeMin, -2, 2));
        assertFalse(RisingVoidGame.inEdge(RULES.edgeMin, RULES.edgeMin + 1, 0));
        assertEquals(45.0 + 2 * 2, RisingVoidGame.side(RisingVoidMap.ARENA), 0.0,
                "the border: from -22 to 22, and 2 blocks of void beyond, so it never props a player up");
        assertTrue(RisingVoidGame.BORDER_GAP >= 2);
    }

    @Test
    void theSupplyChestsAreTheSameForEachTeam() {
        assertEquals(0, RisingVoidMap.quarters(TeamColor.RED));
        assertEquals(2, RisingVoidMap.quarters(TeamColor.BLUE), "in 1v1 and 2v2, the chests face each other");
        int[] red = RisingVoidMap.spawnOf(TeamColor.RED);
        for (TeamColor color : RisingVoidMap.COLORS) {
            int[] own = RisingVoidMap.spawnOf(color);
            int[] turnedSpawn = RisingVoidMap.turned(red[0], red[1], RisingVoidMap.quarters(color));
            assertEquals(own[0], turnedSpawn[0], color.name());
            assertEquals(own[1], turnedSpawn[1], color.name());
            for (int x = -RisingVoidMap.RADIUS; x <= RisingVoidMap.RADIUS; x += 5) {
                for (int z = -RisingVoidMap.RADIUS; z <= RisingVoidMap.RADIUS; z += 3) {
                    int[] chest = RisingVoidMap.turned(x, z, RisingVoidMap.quarters(color));
                    int fromRed = (x - red[0]) * (x - red[0]) + (z - red[1]) * (z - red[1]);
                    int fromOwn = (chest[0] - own[0]) * (chest[0] - own[0]) + (chest[1] - own[1]) * (chest[1] - own[1]);
                    assertEquals(fromRed, fromOwn, color + ": as far from its start as red's from red's");
                    assertTrue(Math.abs(chest[0]) <= RisingVoidMap.RADIUS && Math.abs(chest[1]) <= RisingVoidMap.RADIUS);
                }
            }
        }
        ShopCatalog catalog = ShopCatalog.standard();
        Set<String> seen = new HashSet<>();
        for (int first = 0; first < RisingVoidGame.LOOT.length; first++) {
            for (int second = 0; second < RisingVoidGame.LOOT.length - 1; second++) {
                String[] items = RisingVoidGame.twoItems(first, second);
                assertFalse(items[0].equals(items[1]), "two different items");
                seen.add(items[0]);
                seen.add(items[1]);
            }
        }
        assertEquals(RisingVoidGame.LOOT.length, seen.size(), "every item can come");
        for (String id : RisingVoidGame.LOOT) {
            if (!RisingVoidGame.WIND_BOOST.equals(id)) {
                assertNotNull(catalog.byId(id), id + " in the shop's catalog");
            }
        }
        assertTrue(java.util.Arrays.asList(RisingVoidGame.LOOT).contains(RisingVoidGame.WIND_BOOST),
                "the chests bring Wind Boosts too (Abel, 13/12)");
        assertNull(catalog.byId(RisingVoidGame.WIND_BOOST), "a Wind Boost is never sold in the shop of Bed Wars");
    }

    @Test
    void atTheEndTheMostPlayersStillInThenTheMostPoints() {
        Map<String, Integer> alive = new LinkedHashMap<>();
        Map<String, Integer> points = new LinkedHashMap<>();
        alive.put("red", 2);
        alive.put("blue", 1);
        points.put("red", 0);
        points.put("blue", 3);
        assertEquals("red", RisingVoidGame.winnerAtTheEnd(alive, points), "more players above the void first");
        alive.put("blue", 2);
        assertEquals("blue", RisingVoidGame.winnerAtTheEnd(alive, points), "then the most knock-offs");
        points.put("red", 3);
        assertNull(RisingVoidGame.winnerAtTheEnd(alive, points), "level: nobody");
        alive.put("green", 0);
        points.put("green", 9);
        assertNull(RisingVoidGame.winnerAtTheEnd(alive, points), "a team that is out never wins");
        alive.put("red", 0);
        alive.put("blue", 0);
        assertNull(RisingVoidGame.winnerAtTheEnd(alive, points));
    }

    @Test
    void theSettingsAndTheirBounds() {
        BedwarsSettings.RisingVoidRules read = BedwarsSettings.read(new YamlConfiguration()).risingVoid();
        assertEquals(30, read.calm, "30 seconds of calm (the vault, 2/12)");
        assertEquals(8, read.rise);
        assertEquals(3, read.warning);
        assertEquals(30, read.chest);
        assertEquals(64, read.wool);
        assertEquals(12, read.height);
        assertEquals(40, read.edgeEvery);
        assertEquals(8, read.edgeMin);
        assertEquals(360, read.duration);
        assertEquals(1, read.pearls, "« rajoute une perle » (Abel, 13/12)");
        assertEquals(2, read.windBoosts, "« et des boosts de vent »");
        YamlConfiguration config = new YamlConfiguration();
        config.set("rising-void.calme-secondes", 0);
        config.set("rising-void.montee-secondes", 2);
        config.set("rising-void.alerte-secondes", 1);
        config.set("rising-void.laine", 16);
        config.set("rising-void.hauteur-max", 4);
        config.set("rising-void.bord-secondes", 0);
        config.set("rising-void.bord-min", RisingVoidMap.ARENA);
        config.set("rising-void.perles", 0);
        config.set("rising-void.vents", 16);
        BedwarsSettings.RisingVoidRules changed = BedwarsSettings.read(config).risingVoid();
        assertEquals(0, changed.pearls, "0: no pearl");
        assertEquals(16, changed.windBoosts);
        assertEquals(0, changed.calm, "no calm: the void rises at once");
        assertEquals(2, changed.rise, "2 seconds a layer at the fastest");
        assertEquals(1, changed.warning);
        assertEquals(16, changed.wool);
        assertEquals(4, changed.height);
        assertEquals(0, changed.edgeEvery, "0: the edge never closes");
        assertEquals(RisingVoidMap.ARENA, changed.edgeMin);
        for (Object[] bad : new Object[][] {{"montee-secondes", 1}, {"calme-secondes", -1}, {"alerte-secondes", 8},
                {"laine", 15}, {"laine", 65}, {"hauteur-max", 3}, {"bord-secondes", -1}, {"bord-min", 2},
                {"bord-min", RisingVoidMap.ARENA + 1}, {"duree-secondes", 59}, {"coffre-secondes", 4}, {"perles", -1},
                {"perles", 17}, {"vents", -1}, {"vents", 17}}) {
            YamlConfiguration wrong = new YamlConfiguration();
            wrong.set("rising-void." + bad[0], bad[1]);
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong), bad[0] + ": " + bad[1]);
        }
    }
}
