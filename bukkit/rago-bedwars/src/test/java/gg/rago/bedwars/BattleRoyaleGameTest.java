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
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** The Battle Royale (Abel, 12/12; v3 13/12), without a server: its loot, its glide, its platform, its map that breaks, its zone, its sidebar. */
class BattleRoyaleGameTest {

    private static final BedwarsSettings.BattleRoyaleRules RULES = BedwarsSettings.BattleRoyaleRules.DEFAULT;

    @Test
    void theLootIsMadeOfTheItemsOfTheShopWindBoostsAndRodsAndNeverKillsAtABlow() {
        ShopCatalog catalog = ShopCatalog.standard();
        assertEquals(4, BattleRoyaleGame.LOOT.length, "the buildings and islets, the best places, the sky, the supply drops");
        assertEquals(4, BattleRoyaleGame.DRAWS.length);
        int[] armours = new int[BattleRoyaleGame.LOOT.length];
        for (int tier = 0; tier < BattleRoyaleGame.LOOT.length; tier++) {
            Set<String> ids = new HashSet<>();
            boolean windBoosts = false;
            boolean blocks = false;
            for (String entry : BattleRoyaleGame.LOOT[tier]) {
                String id = FireballRoyaleGame.lootId(entry);
                boolean ours = BattleRoyaleGame.WIND_BOOST.equals(id) || BattleRoyaleGame.ROD.equals(id)
                        || FireballRoyaleGame.armourOfLoot(id) > 0;
                assertTrue(ours || catalog.byId(id) != null, entry + ": Wind Boosts, a rod, an armour or an item of the shop");
                assertTrue(ids.add(id), entry + ": once in its tier");
                assertTrue(FireballRoyaleGame.lootAmount(entry) >= 1, entry);
                armours[tier] = Math.max(armours[tier], FireballRoyaleGame.armourOfLoot(id));
                windBoosts |= BattleRoyaleGame.WIND_BOOST.equals(id);
                blocks |= Arrays.asList("wool", "plank", "end_stone", "obsidian").contains(id);
                // Abel, 13/12: « des stuffs équilibrés et qui vont pas one tap les joueurs »; the instant builds are gone
                assertFalse(Arrays.asList("diamond_sword", "tnt", "tower", "wall", "ramp").contains(id), entry + ": not in the v3");
            }
            assertTrue(windBoosts && ids.contains("ender_pearl") && ids.contains("bridge_egg") && ids.contains("golden_apple"),
                    "tier " + (tier + 1) + ": Wind Boosts, pearls, eggs in every tier");
            assertTrue(blocks, "tier " + (tier + 1) + ": blocks in every tier");
            assertTrue(BattleRoyaleGame.DRAWS[tier] <= BattleRoyaleGame.LOOT[tier].length,
                    "a chest of tier " + (tier + 1) + " never holds the same item twice");
            assertTrue(BattleRoyaleGame.DRAWS[tier] <= 27, "a chest holds them all");
            if (tier > 0) {
                assertTrue(BattleRoyaleGame.DRAWS[tier - 1] < BattleRoyaleGame.DRAWS[tier], "the better the place, the more loot");
            }
        }
        assertEquals(Arrays.asList(1, 2, 3, 3), Arrays.asList(armours[0], armours[1], armours[2], armours[3]),
                "chainmail in the buildings, iron in the best places, diamond in the sky and in the supply drops");
        assertTrue(Arrays.asList(BattleRoyaleGame.LOOT[0]).contains(BattleRoyaleGame.ROD), "a rod from the first chests");
        assertTrue(BattleRoyaleGame.BED_LOOT_TIER >= 1 && BattleRoyaleGame.BED_LOOT_TIER <= BattleRoyaleGame.LOOT.length);
    }

    @Test
    void theKitStaysWithItsOwnerAndTheMapBreaksButItsChestsAndItsObsidian() {
        // the kit comes back with each life: nobody takes it
        assertTrue(BattleRoyaleGame.keptOnDeath(Material.WOOD_SWORD));
        assertTrue(BattleRoyaleGame.keptOnDeath(Material.SHEARS));
        assertTrue(BattleRoyaleGame.keptOnDeath(Material.WOOD_PICKAXE));
        assertFalse(BattleRoyaleGame.keptOnDeath(Material.IRON_SWORD), "what was found goes to the killer");
        assertFalse(BattleRoyaleGame.keptOnDeath(Material.ENDER_PEARL));
        assertFalse(BattleRoyaleGame.keptOnDeath(WindBoost.MATERIAL));
        for (Material kept : new Material[] {Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST, Material.BED_BLOCK,
            Material.BARRIER, Material.BEDROCK, Material.OBSIDIAN}) {
            assertTrue(BattleRoyaleGame.staysInMap(kept), kept + " stays");
        }
        for (Material broken : new Material[] {Material.GRASS, Material.DIRT, Material.STONE, Material.SAND, Material.LOG,
            Material.LEAVES, Material.WOOD, Material.SNOW_BLOCK, Material.PACKED_ICE, Material.NETHERRACK, Material.EMERALD_BLOCK}) {
            assertFalse(BattleRoyaleGame.staysInMap(broken), broken + " breaks");
        }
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
        double[] centre = BattleRoyaleGame.boxCentre(points);
        assertEquals((-127.5 + 164.5) / 2, centre[0], 1e-9, "the middle of the box around the points");
        assertEquals((-178.5 + 183.5) / 2, centre[1], 1e-9);
        assertEquals(0, BattleRoyaleGame.boxCentre(Collections.<MapPoint>emptyList())[0], 1e-9);
        for (int i = 1; i < RULES.zoneSizes.length; i++) {
            assertTrue(RULES.zoneSizes[i] < RULES.zoneSizes[i - 1], "smaller at each step");
        }
    }

    @Test
    void theZoneMovesTowardItsTargetWithoutLeavingAnyoneOutByTheMoveAlone() {
        // the target in reach: the zone goes right over it
        double[] near = BattleRoyaleGame.stepCentre(0, 0, 300, 200, 30, -20);
        assertEquals(30, near[0], 1e-9);
        assertEquals(-20, near[1], 1e-9);
        // too far for one step: as far as the smaller square stays in the larger one
        double[] far = BattleRoyaleGame.stepCentre(0, 0, 300, 200, 140, -90);
        assertEquals(50, far[0], 1e-9, "half the difference of the sides at most");
        assertEquals(-50, far[1], 1e-9);
        assertEquals(10, BattleRoyaleGame.stepCentre(10, 0, 24, 24, 100, 0)[0], 1e-9, "the same side: no move");
        // from the start over the whole map, step by step, the last square holds the target
        double x = 0;
        double z = 0;
        double side = 372;
        double tx = -144.5;
        double tz = 139.5;
        for (int size : RULES.zoneSizes) {
            double[] next = BattleRoyaleGame.stepCentre(x, z, side, size, tx, tz);
            // every corner of the new square was in the old one
            assertTrue(Math.abs(next[0] - x) + size / 2.0 <= side / 2.0 + 1e-9);
            assertTrue(Math.abs(next[1] - z) + size / 2.0 <= side / 2.0 + 1e-9);
            // and so is each square on the way, the middle and the side going at the same pace
            for (int second = 0; second <= RULES.zoneClosing; second += 5) {
                double cx = BattleRoyaleGame.moved(x, next[0] - x, second, RULES.zoneClosing);
                double cz = BattleRoyaleGame.moved(z, next[1] - z, second, RULES.zoneClosing);
                double s = side + (size - side) * second / RULES.zoneClosing;
                assertTrue(Math.abs(cx - x) + s / 2 <= side / 2 + 1e-9, "on the way, at " + second + " s");
                assertTrue(Math.abs(cz - z) + s / 2 <= side / 2 + 1e-9);
            }
            x = next[0];
            z = next[1];
            side = size;
        }
        assertFalse(BattleRoyaleGame.outside(tx, tz, x, z, side), "the last zone holds its target");
        assertEquals(15, BattleRoyaleGame.moved(10, 10, 30, 60), 1e-9, "half way at half the time");
        assertEquals(20, BattleRoyaleGame.moved(10, 10, 90, 60), 1e-9, "never past its end");
        assertEquals(10, BattleRoyaleGame.moved(10, 10, -5, 60), 1e-9, "not before it starts");
        assertEquals(20, BattleRoyaleGame.moved(10, 10, 0, 0), 1e-9, "no time: at once");
    }

    @Test
    void theSidebarShowsTheNextStep() {
        assertTrue(BattleRoyaleGame.next(RULES, 0).contains("Supply drop in"), "first a supply drop (2:00)");
        assertTrue(BattleRoyaleGame.next(RULES, 0).endsWith("2:00"));
        assertTrue(BattleRoyaleGame.next(RULES, 130).contains("Zone closes in"), "then the zone (2:30)");
        assertTrue(BattleRoyaleGame.next(RULES, 130).endsWith("0:20"));
        assertTrue(BattleRoyaleGame.next(RULES, 150).contains("Supply drop in"));
        assertTrue(BattleRoyaleGame.next(RULES, 500).contains("Supply drop in"), "the last drop before the last step");
        assertTrue(BattleRoyaleGame.next(RULES, 500).endsWith("0:10"));
        assertTrue(BattleRoyaleGame.next(RULES, 520).contains("Zone closes in"), "the last step");
        assertTrue(BattleRoyaleGame.next(RULES, 520).endsWith("0:20"));
        assertTrue(BattleRoyaleGame.next(RULES, 600).contains("Ends in"), "then the end");
        assertTrue(BattleRoyaleGame.next(RULES, 600).endsWith("2:00"));
        assertTrue(BattleRoyaleGame.next(RULES, 800).endsWith("0:00"), "never under 0");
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
