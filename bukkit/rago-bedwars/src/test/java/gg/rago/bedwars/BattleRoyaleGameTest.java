package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** The Battle Royale (Abel, 12/12), without a server: its loot, its glide, its platform, its quick builds, its zone, its sidebar. */
class BattleRoyaleGameTest {

    private static final BedwarsSettings.BattleRoyaleRules RULES = BedwarsSettings.BattleRoyaleRules.DEFAULT;

    @Test
    void theLootIsMadeOfTheItemsOfTheShopAndTheQuickBuilds() {
        ShopCatalog catalog = ShopCatalog.standard();
        assertEquals(4, BattleRoyaleGame.LOOT.length, "the forges, the diamonds, the emeralds, the supply drops");
        assertEquals(4, BattleRoyaleGame.DRAWS.length);
        int[] armours = new int[BattleRoyaleGame.LOOT.length];
        for (int tier = 0; tier < BattleRoyaleGame.LOOT.length; tier++) {
            Set<String> ids = new HashSet<>();
            for (String entry : BattleRoyaleGame.LOOT[tier]) {
                String id = FireballRoyaleGame.lootId(entry);
                boolean ours = "wall".equals(id) || "ramp".equals(id) || FireballRoyaleGame.armourOfLoot(id) > 0;
                assertTrue(ours || catalog.byId(id) != null, entry + ": a quick build, an armour or an item of the shop");
                assertTrue(ids.add(id), entry + ": once in its tier");
                assertTrue(FireballRoyaleGame.lootAmount(entry) >= 1, entry);
                armours[tier] = Math.max(armours[tier], FireballRoyaleGame.armourOfLoot(id));
            }
            assertTrue(BattleRoyaleGame.DRAWS[tier] <= BattleRoyaleGame.LOOT[tier].length,
                    "a chest of tier " + (tier + 1) + " never holds the same item twice");
            assertTrue(BattleRoyaleGame.DRAWS[tier] <= 27, "a chest holds them all");
            if (tier > 0) {
                assertTrue(BattleRoyaleGame.DRAWS[tier - 1] < BattleRoyaleGame.DRAWS[tier], "the better the place, the more loot");
            }
        }
        assertEquals(Arrays.asList(1, 2, 3, 3), Arrays.asList(armours[0], armours[1], armours[2], armours[3]),
                "chainmail at the forges, iron at the diamonds, diamond at the emeralds and in the supply drops");
        assertTrue(BattleRoyaleGame.BED_LOOT_TIER >= 1 && BattleRoyaleGame.BED_LOOT_TIER <= BattleRoyaleGame.LOOT.length);
    }

    @Test
    void aGliderLandsOnlyOnceSeenInTheAir() {
        // the first tick after the floor goes: the client still says it stands on the platform
        assertFalse(BattleRoyaleGame.landed(true, false, false, false), "not on the floor just gone");
        assertFalse(BattleRoyaleGame.landed(false, true, false, false), "in the air");
        assertTrue(BattleRoyaleGame.landed(true, true, false, false), "on the ground, once seen in the air");
        assertTrue(BattleRoyaleGame.landed(true, false, false, true), "the server sees a block under the feet");
        assertTrue(BattleRoyaleGame.landed(false, false, true, false), "in water or lava");
    }

    @Test
    void theGlideGoesTheWayThePlayerLooksAndDivesWhenSneaking() {
        Vector south = BattleRoyaleGame.glideVelocity(0f, false);
        assertEquals(0, south.getX(), 1e-9);
        assertEquals(-BattleRoyaleGame.GLIDE_DOWN, south.getY(), 1e-9, "slowly down");
        assertEquals(BattleRoyaleGame.GLIDE_FORWARD, south.getZ(), 1e-9, "yaw 0 looks south (+z)");
        Vector west = BattleRoyaleGame.glideVelocity(90f, false);
        assertEquals(-BattleRoyaleGame.GLIDE_FORWARD, west.getX(), 1e-9, "yaw 90 looks west (-x)");
        assertEquals(0, west.getZ(), 1e-9);
        Vector north = BattleRoyaleGame.glideVelocity(180f, false);
        assertEquals(-BattleRoyaleGame.GLIDE_FORWARD, north.getZ(), 1e-9);
        Vector east = BattleRoyaleGame.glideVelocity(-90f, false);
        assertEquals(BattleRoyaleGame.GLIDE_FORWARD, east.getX(), 1e-9);
        Vector dive = BattleRoyaleGame.glideVelocity(45f, true);
        assertEquals(-BattleRoyaleGame.DIVE_DOWN, dive.getY(), 1e-9, "a dive goes down fast");
        assertEquals(BattleRoyaleGame.DIVE_FORWARD, Math.hypot(dive.getX(), dive.getZ()), 1e-9, "and forward slower");
        assertTrue(BattleRoyaleGame.DIVE_DOWN > BattleRoyaleGame.GLIDE_DOWN && BattleRoyaleGame.DIVE_FORWARD < BattleRoyaleGame.GLIDE_FORWARD);
    }

    @Test
    void thePlatformHoldsEverySpawnAndItsFenceHasNoGap() {
        assertEquals(1, BattleRoyaleGame.platformPart(0, 0), "the floor under the middle");
        assertEquals(1, BattleRoyaleGame.platformPart(BattleRoyaleGame.PLATFORM_RADIUS, 0));
        assertEquals(2, BattleRoyaleGame.platformPart(BattleRoyaleGame.FENCE_RADIUS, 0), "the fence around it");
        assertEquals(0, BattleRoyaleGame.platformPart(BattleRoyaleGame.FENCE_RADIUS + 1, 0), "nothing out of it");
        // every spawn of the sky (sixteen on a ring around the middle, see BattleRoyaleMapTest) stands on the floor
        for (int i = 0; i < 16; i++) {
            double radians = 2 * Math.PI * i / 16;
            int dx = (int) Math.floor(0.5 + BattleRoyaleMap.SKY_RING * Math.cos(radians));
            int dz = (int) Math.floor(0.5 + BattleRoyaleMap.SKY_RING * Math.sin(radians));
            assertEquals(1, BattleRoyaleGame.platformPart(dx, dz), "the spawn at " + dx + ", " + dz);
        }
        // nobody walks off the floor: each of its blocks has only floor or fence around it
        int reach = BattleRoyaleGame.FENCE_RADIUS + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (BattleRoyaleGame.platformPart(dx, dz) != 1) {
                    continue;
                }
                for (int ox = -1; ox <= 1; ox++) {
                    for (int oz = -1; oz <= 1; oz++) {
                        assertTrue(BattleRoyaleGame.platformPart(dx + ox, dz + oz) > 0, "a gap next to " + dx + ", " + dz);
                    }
                }
            }
        }
        assertTrue(BattleRoyaleGame.FENCE_HEIGHT >= 2, "too high to jump over");
    }

    @Test
    void theQuickBuildsGoInFrontOfThePlayer() {
        List<int[]> wall = BattleRoyaleGame.wallPieces();
        assertEquals(9, wall.size(), "a wall of 3 by 3");
        Set<String> seen = new HashSet<>();
        for (int[] piece : wall) {
            assertEquals(BattleRoyaleGame.WALL_AHEAD, piece[2], "all at the same distance in front");
            assertTrue(piece[0] >= -1 && piece[0] <= 1 && piece[1] >= 0 && piece[1] <= 2);
            assertTrue(seen.add(piece[0] + "," + piece[1]), "each block once");
        }
        List<int[]> ramp = BattleRoyaleGame.rampPieces();
        assertEquals(3 * BattleRoyaleGame.RAMP_STEPS, ramp.size(), "three wide");
        for (int[] piece : ramp) {
            assertEquals(piece[2] - 1, piece[1], "a step up for each block forward, from the feet");
            assertTrue(piece[0] >= -1 && piece[0] <= 1);
        }
        // the stairs climb the way the player looks
        assertEquals(0, BattleRoyaleGame.stairsData(1, 0), "east");
        assertEquals(1, BattleRoyaleGame.stairsData(-1, 0), "west");
        assertEquals(2, BattleRoyaleGame.stairsData(0, 1), "south");
        assertEquals(3, BattleRoyaleGame.stairsData(0, -1), "north");
        int[] south = Utilities.forward(0f);
        assertEquals(2, BattleRoyaleGame.stairsData(south[0], south[1]), "looking south (yaw 0)");
        int[] west = Utilities.forward(90f);
        assertEquals(1, BattleRoyaleGame.stairsData(west[0], west[1]), "looking west (yaw 90)");
    }

    @Test
    void theZoneHoldsEveryPointThenHurtsMoreAtEachStep() {
        List<MapPoint> points = Arrays.asList(new MapPoint(-95.5, 74, -178.5, 0f, 0f), new MapPoint(164.5, 66, -82.5, 0f, 0f),
                new MapPoint(-127.5, 93, 144.5, 0f, 0f), new MapPoint(112.5, 71, 183.5, 0f, 0f));
        double x = 112.5;
        double z = 112.5;
        double side = BattleRoyaleGame.zoneSide(points, x, z, BattleRoyaleGame.ZONE_MARGIN);
        assertEquals(2 * (291 + BattleRoyaleGame.ZONE_MARGIN), side, 1e-9, "the farthest point (291 blocks across), and the margin");
        for (MapPoint point : points) {
            assertFalse(BattleRoyaleGame.outside(point.x(), point.z(), x, z, side), "everyone inside at first: " + point);
        }
        assertTrue(BattleRoyaleGame.outside(x + 11, z, x, z, 20), "out of a zone of 20");
        assertFalse(BattleRoyaleGame.outside(x + 9.9, z - 9.9, x, z, 20), "in a corner, still in");
        assertEquals(2 * BattleRoyaleGame.ZONE_MARGIN, BattleRoyaleGame.zoneSide(Collections.<MapPoint>emptyList(), 0, 0,
                BattleRoyaleGame.ZONE_MARGIN), 1e-9, "no point: the margin alone");
        assertEquals(1, BattleRoyaleGame.zoneDamage(1, 0), "before it closes: the damage of the settings");
        assertEquals(1, BattleRoyaleGame.zoneDamage(1, 1));
        assertEquals(3, BattleRoyaleGame.zoneDamage(1, 3), "more at each step");
        assertEquals(4, BattleRoyaleGame.zoneDamage(2, 2));
        assertTrue(RULES.zoneSteps[RULES.zoneSteps.length - 1] + RULES.zoneClosing < RULES.duration,
                "the zone closed before the end");
        for (int i = 1; i < RULES.zoneSizes.length; i++) {
            assertTrue(RULES.zoneSizes[i] < RULES.zoneSizes[i - 1], "smaller at each step");
        }
    }

    @Test
    void theSidebarShowsTheNextStep() {
        assertTrue(BattleRoyaleGame.next(RULES, 0).contains("Zone closes in"), "first the zone");
        assertTrue(BattleRoyaleGame.next(RULES, 0).endsWith("2:00"));
        assertTrue(BattleRoyaleGame.next(RULES, 130).contains("Supply drop in"), "then the first supply drop");
        assertTrue(BattleRoyaleGame.next(RULES, 130).endsWith("0:20"));
        assertTrue(BattleRoyaleGame.next(RULES, 150).contains("Zone closes in"));
        assertTrue(BattleRoyaleGame.next(RULES, 365).contains("Supply drop in"), "the zone closed: the last drop");
        assertTrue(BattleRoyaleGame.next(RULES, 365).endsWith("0:25"));
        assertTrue(BattleRoyaleGame.next(RULES, 400).contains("Ends in"), "then the end");
        assertTrue(BattleRoyaleGame.next(RULES, 400).endsWith("3:20"));
        assertTrue(BattleRoyaleGame.next(RULES, 700).endsWith("0:00"), "never under 0");
        assertEquals(240, BattleRoyaleGame.firstAfter(new int[] {120, 240}, 120), "after, not at");
        assertEquals(-1, BattleRoyaleGame.firstAfter(new int[] {120, 240}, 240));
        assertEquals(-1, BattleRoyaleGame.firstAfter(new int[0], 0));
    }

    @Test
    void aGliderWhoWouldMissTheIslandsGoesToTheNearestSpawn() {
        MapPoint west = new MapPoint(-100, 70, 0, 0f, 0f);
        MapPoint east = new MapPoint(100, 70, 0, 0f, 0f);
        List<MapPoint> spawns = Arrays.asList(west, east);
        assertSame(east, BattleRoyaleGame.nearest(spawns, 30, 90));
        assertSame(west, BattleRoyaleGame.nearest(spawns, -1, -500));
        assertNull(BattleRoyaleGame.nearest(Collections.<MapPoint>emptyList(), 0, 0), "no spawn: nowhere");
        assertTrue(BattleRoyaleGame.RESCUE_ABOVE_VOID > 0, "before the void kills");
    }

    @Test
    void theMapOfTheBattleRoyaleIsPlayedWithTheSkyByFourToSixteenPlayers() {
        assertTrue(BattleRoyaleMap.isBattleRoyaleMap(BattleRoyaleMap.WORLD));
        assertFalse(BattleRoyaleMap.isBattleRoyaleMap("Aquarium"), "another map: no platform, no glide");
        assertEquals(4, RULES.minPlayers, "Abel, 12/12: « De 4 a 16 joueurs »");
        assertEquals(16, RULES.maxPlayers);
        assertEquals(16, BedwarsSettings.BattleRoyaleRules.MOST_PLAYERS, "a colour each in the solo");
        assertEquals(2, BattleRoyaleGame.MIN_TEAMS);
        // sixteen colours, a wool each; Bed Wars and the FFA keep their eight
        java.util.Set<Short> wools = new java.util.HashSet<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (TeamColor color : TeamColor.values()) {
            assertTrue(wools.add(color.woolData()), color + ": a wool of its own");
            assertTrue(ids.add(color.id()), color + ": an id of its own");
            assertSame(color, TeamColor.byId(color.id()));
        }
        assertEquals(16, wools.size());
        assertEquals(8, TeamColor.CLASSIC.length);
        for (int i = 0; i < TeamColor.CLASSIC.length; i++) {
            assertSame(TeamColor.values()[i], TeamColor.CLASSIC[i], "the eight of Bed Wars first");
        }
    }
}
