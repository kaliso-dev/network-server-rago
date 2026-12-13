package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Tower Fast (Abel, 12/12), without a server: its map, its pools, its kit, its rewards, its settings. */
class TowerFastGameTest {

    private static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(TowerFastMap.WORLD);
        TowerFastMap.layout(map);
        return map;
    }

    @Test
    void theMapIsPlayableByTwoTeamsAndOnlyByItsModes() {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "1v1 and 2v2");
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no generator");
        assertTrue(MapStore.ownModesOnly(TowerFastMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("towerfast"));
        assertEquals(TowerFastMap.BUILD_LIMIT, map.buildLimit(), "the anti-tower");
        assertEquals(TowerFastMap.FLOOR + 10, TowerFastMap.BUILD_LIMIT, "10 blocks over the bases (a choice of Claude)");
        assertTrue(map.voidY() < TowerFastMap.FLOOR - TowerFastMap.POOL_DEPTH - 3, "the void under the islands");
    }

    @Test
    void eachTeamStandsOnItsWoolAtTheBackOfItsBaseAndFacesTheMiddle() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = TowerFastMap.plan();
        for (TeamColor color : TEAMS) {
            MapPoint spawn = map.team(color).spawn;
            CtfMaps.Piece under = plan.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertNotNull(under, "ground under " + color);
            assertEquals(Material.WOOL, under.material, color + " on its wool");
            assertEquals(color.woolData(), under.data);
            assertNull(plan.at(spawn.blockX(), spawn.blockY(), spawn.blockZ()), "room to stand");
            assertNull(plan.at(spawn.blockX(), spawn.blockY() + 1, spawn.blockZ()));
            double yaw = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(yaw) * -spawn.x() > 0, color + " faces the middle");
            MapPoint pool = map.team(color).bed;
            assertTrue(Math.abs(spawn.x()) > Math.abs(pool.x()), color + ": the spawn behind the pool");
            assertEquals(Math.signum(spawn.x()), Math.signum(pool.x()), color + ": in its own base");
        }
        assertEquals(-90f, map.team(TeamColor.RED).spawn.yaw(), 0.01, "red in the west looks east");
        assertEquals(90f, map.team(TeamColor.BLUE).spawn.yaw(), 0.01, "blue in the east looks west");
    }

    @Test
    void eachPoolIsADryPitOfItsColourWithASolidRim() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = TowerFastMap.plan();
        for (TeamColor color : TEAMS) {
            MapPoint pool = map.team(color).bed;
            assertEquals(TowerFastMap.Y, pool.blockY(), "the pool's point at the height where the players stand");
            int bottom = pool.blockY() - TowerFastMap.POOL_DEPTH - 1;
            for (int dx = -TowerFastMap.POOL_HALF; dx <= TowerFastMap.POOL_HALF; dx++) {
                for (int dz = -TowerFastMap.POOL_HALF; dz <= TowerFastMap.POOL_HALF; dz++) {
                    int x = pool.blockX() + dx;
                    int z = pool.blockZ() + dz;
                    for (int y = bottom + 1; y < pool.blockY(); y++) {
                        assertNull(plan.at(x, y, z), color + ": the pit is dry and empty at " + x + " " + y + " " + z);
                    }
                    CtfMaps.Piece floor = plan.at(x, bottom, z);
                    assertNotNull(floor, color + ": a bottom");
                    assertEquals(Material.STAINED_GLASS, floor.material);
                    assertEquals(color.woolData(), floor.data, color + ": the bottom in its colour");
                    assertEquals(Material.SEA_LANTERN, plan.at(x, bottom - 1, z).material, "lit from under");
                }
            }
            int rim = TowerFastMap.POOL_HALF + 1;
            for (int d = -rim; d <= rim; d++) {
                for (int[] at : new int[][] {{d, -rim}, {d, rim}, {-rim, d}, {rim, d}}) {
                    for (int y = bottom; y < pool.blockY(); y++) {
                        assertTrue(plan.solid(pool.blockX() + at[0], y, pool.blockZ() + at[1]), color + ": walls all round");
                    }
                }
            }
            assertEquals(Material.STAINED_CLAY, plan.at(pool.blockX() + rim, TowerFastMap.FLOOR, pool.blockZ()).material,
                    "the rim of the team's clay");
            assertEquals(Material.GLOWSTONE, plan.at(pool.blockX() + rim, TowerFastMap.FLOOR, pool.blockZ() + rim).material,
                    "glowstone at its corners");
        }
    }

    @Test
    void theBridgesJoinTheBasesThroughTheMiddle() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = TowerFastMap.plan();
        int from = map.team(TeamColor.RED).spawn.blockX();
        int to = map.team(TeamColor.BLUE).spawn.blockX();
        for (int x = from; x <= to; x++) {
            boolean pool = Math.abs(Math.abs(x) - TowerFastMap.POOL_X) <= TowerFastMap.POOL_HALF;
            // along z 0, but over the pools (walked round, z 2 is their rim)
            int z = pool ? TowerFastMap.POOL_HALF + 1 : 0;
            assertTrue(plan.solid(x, TowerFastMap.FLOOR, z), "a way from spawn to spawn at x " + x);
            for (int y = TowerFastMap.Y; y <= TowerFastMap.Y + 1; y++) {
                CtfMaps.Piece piece = plan.at(x, y, z);
                assertTrue(piece == null || piece.material == Material.WEB && Math.abs(x) == TowerFastMap.WEB_X,
                        "nothing to climb on the way at x " + x + ", but the cobwebs in front of the pools");
            }
        }
        assertEquals(Material.GOLD_BLOCK, plan.at(0, TowerFastMap.FLOOR, 0).material, "the gold of the middle");
        assertNull(plan.at(TowerFastMap.MID_RADIUS + 1, TowerFastMap.FLOOR, TowerFastMap.BRIDGE_HALF + 1), "a bridge of 3");
        CtfMaps.Piece line = plan.at(-10, TowerFastMap.FLOOR, 0);
        assertEquals(Material.STAINED_CLAY, line.material, "the middle line of the bridge in the team's clay");
        assertEquals(TeamColor.RED.woolData(), line.data);
        assertEquals(TeamColor.BLUE.woolData(), plan.at(10, TowerFastMap.FLOOR, 0).data);
    }

    @Test
    void theMapIsTheSameOnBothSides() {
        CtfMaps.Plan plan = TowerFastMap.plan();
        int red = TeamColor.RED.woolData();
        int blue = TeamColor.BLUE.woolData();
        for (java.util.Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            // turned half a turn: the same block, stairs turned, the colour of the other team
            CtfMaps.Piece turned = plan.at(-x, y, -z);
            assertNotNull(turned, "half a turn at " + x + " " + y + " " + z);
            assertEquals(piece.material, turned.material, "the same block half a turn away from " + x + " " + y + " " + z);
            int data = piece.data;
            if (piece.material == Material.SANDSTONE_STAIRS) {
                data = data & 4 | (data & 3) ^ 1;
            } else if (piece.data == red || piece.data == blue) {
                boolean coloured = piece.material == Material.STAINED_CLAY || piece.material == Material.WOOL
                        || piece.material == Material.STAINED_GLASS;
                data = coloured ? piece.data == red ? blue : red : data;
            }
            assertEquals(data, turned.data, "turned at " + x + " " + y + " " + z);
            // and its mirror: the same block, the lanes the same each side of z 0
            CtfMaps.Piece mirror = plan.at(-x, y, z);
            assertNotNull(mirror, "a mirror at " + x + " " + y + " " + z);
            assertEquals(piece.material, mirror.material, "the same block in the mirror at " + x + " " + y + " " + z);
        }
    }

    @Test
    void aPlayerScoresOnceDownInAPoolAndNobodyBuildsOverOne() {
        MapPoint pool = map().team(TeamColor.BLUE).bed;
        double x = pool.blockX() + 0.5;
        double z = pool.blockZ() + 0.5;
        int top = pool.blockY();
        assertFalse(TowerFastMap.inPool(x, top, z, pool), "standing at the height of the floor: not yet");
        assertFalse(TowerFastMap.inPool(x, top - 0.4, z, pool), "just starting to drop");
        assertTrue(TowerFastMap.inPool(x, top - 0.6, z, pool), "down in it");
        assertTrue(TowerFastMap.inPool(x, top - TowerFastMap.POOL_DEPTH, z, pool), "on its bottom");
        assertTrue(TowerFastMap.inPool(pool.blockX() + 1.9, top - 2, pool.blockZ() - 0.9, pool), "in a corner of the pit");
        assertFalse(TowerFastMap.inPool(pool.blockX() + 2.1, top - 2, z, pool), "beside it");
        assertFalse(TowerFastMap.inPool(x, top - TowerFastMap.POOL_DEPTH - 6, z, pool), "under the island, not in the pool");
        assertTrue(TowerFastMap.overPool(pool.blockX(), top + 5, pool.blockZ(), pool), "over it: no block");
        assertTrue(TowerFastMap.overPool(pool.blockX() + 1, top - 1, pool.blockZ() + 1, pool), "in the pit: no block");
        assertTrue(TowerFastMap.overPool(pool.blockX(), TowerFastMap.BUILD_LIMIT, pool.blockZ(), pool), "up to the limit");
        assertFalse(TowerFastMap.overPool(pool.blockX() + 2, top, pool.blockZ(), pool), "on the rim: blocks go");
        assertFalse(TowerFastMap.overPool(pool.blockX(), top - TowerFastMap.POOL_DEPTH - 1, pool.blockZ(), pool),
                "the bottom is the map's");
    }

    @Test
    void theCobwebsOfTheWallsGrowBackWhereNobodyStands() {
        assertEquals(8, TowerFastGame.WEB_REGROW_SECONDS, "8 seconds (a choice of Claude)");
        assertFalse(TowerFastGame.regrows(100, 100), "just cut");
        assertFalse(TowerFastGame.regrows(100, 107));
        assertTrue(TowerFastGame.regrows(100, 108), "8 seconds later");
        assertTrue(TowerFastGame.regrows(100, 130), "later, once its place is free");
        // a player whose feet are at (x, y, z) in the place of the cobweb at (25, 65, 0)
        assertTrue(TowerFastGame.inBlock(25.5, 65, 0.5, 25, 65, 0), "standing in it");
        assertTrue(TowerFastGame.inBlock(25.5, 64.5, 0.5, 25, 66, 0), "the head in the upper one");
        assertTrue(TowerFastGame.inBlock(24.8, 65, 0.5, 25, 65, 0), "half in it");
        assertFalse(TowerFastGame.inBlock(24.6, 65, 0.5, 25, 65, 0), "just in front of it");
        assertFalse(TowerFastGame.inBlock(25.5, 66, 0.5, 25, 65, 0), "over it");
        assertFalse(TowerFastGame.inBlock(25.5, 63.1, 0.5, 25, 65, 0), "under it");
        assertFalse(TowerFastGame.inBlock(25.5, 65, 1.4, 25, 65, 0), "beside it");
    }

    @Test
    void theKitOfTowerFastAndTheRewardOfAKill() {
        ItemStack[] kit = BedFightGame.items(TowerFastGame.TOWER_KIT);
        assertEquals(4, kit.length);
        assertEquals(Material.STONE_SWORD, kit[0].getType());
        assertEquals(Material.GOLDEN_APPLE, kit[1].getType());
        assertEquals(4, kit[1].getAmount(), "4 golden apples");
        assertEquals(Material.BRICK, kit[2].getType(), "bricks, the block");
        assertEquals(64, kit[2].getAmount());
        assertEquals(Material.IRON_PICKAXE, kit[3].getType());
        assertEquals(3, TowerFastGame.applesOf(new ItemStack[] {new ItemStack(Material.GOLDEN_APPLE, 2), null,
            new ItemStack(Material.BRICK, 30), new ItemStack(Material.GOLDEN_APPLE, 1)}), "the victim's golden apples");
        assertEquals(1, TowerFastGame.applesOf(new ItemStack[] {new ItemStack(Material.STONE_SWORD), null}),
                "one at least");
        assertEquals(1, TowerFastGame.applesOf(new ItemStack[] {new ItemStack(Material.GOLDEN_APPLE, 1, (short) 1)}),
                "not the enchanted ones");
    }

    @Test
    void theGoldenApplesOfTheMiddleAndTheTeamAhead() {
        assertFalse(TowerFastGame.applesDueAt(30, 0), "not at the start");
        assertTrue(TowerFastGame.applesDueAt(30, 30));
        assertFalse(TowerFastGame.applesDueAt(30, 31));
        assertTrue(TowerFastGame.applesDueAt(30, 90));
        assertFalse(TowerFastGame.applesDueAt(0, 30), "0: never");
        assertEquals(1, TowerFastGame.ahead(new int[] {2, 3}));
        assertEquals(0, TowerFastGame.ahead(new int[] {4, 3}));
        assertEquals(-1, TowerFastGame.ahead(new int[] {3, 3}), "level: a draw");
        assertEquals(-1, TowerFastGame.ahead(new int[] {0, 0}));
    }

    @Test
    void theSettingsAndTheirBounds() {
        BedwarsSettings.TowerFastRules rules = BedwarsSettings.towerFast(new YamlConfiguration());
        assertEquals(5, rules.pointsToWin(1), "first to 5 in 1v1 (a choice of Claude)");
        assertEquals(7, rules.pointsToWin(2), "first to 7 in 2v2 (a choice of Claude)");
        assertEquals(10, rules.maxMinutes);
        assertEquals(16, rules.bricksPerKill, "16 bricks a kill, as the TowerFast of Seaven");
        assertEquals(30, rules.midAppleSeconds);
        YamlConfiguration config = new YamlConfiguration();
        config.set("tower-fast.points-victoire-1v1", 10);
        config.set("tower-fast.pomme-milieu-secondes", 0);
        rules = BedwarsSettings.towerFast(config);
        assertEquals(10, rules.pointsToWin(1));
        assertEquals(0, rules.midAppleSeconds, "no golden apple in the middle");
        String[][] wrong = {{"points-victoire-1v1", "0"}, {"points-victoire-1v1", "21"}, {"points-victoire-equipes", "0"},
            {"minutes-max", "2"}, {"minutes-max", "31"}, {"briques-par-kill", "-1"}, {"briques-par-kill", "65"},
            {"pomme-milieu-secondes", "-1"}, {"pomme-milieu-secondes", "301"}};
        for (String[] value : wrong) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.set("tower-fast." + value[0], Integer.parseInt(value[1]));
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.towerFast(bad),
                    value[0] + " " + value[1]);
            assertTrue(error.getMessage().startsWith("tower-fast." + value[0]), error.getMessage());
        }
    }
}
