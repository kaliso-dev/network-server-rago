package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Rising Void (Abel, 2/12), without a server: its island, the void's clock, the wool, the settings. */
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
        BedwarsSettings.RisingVoidRules noWarning = new BedwarsSettings.RisingVoidRules(0, 5, 0, 30, 10, 16, 32, 64, 15, 360);
        for (int second = 0; second < 30; second++) {
            assertFalse(RisingVoidGame.warnsAt(noWarning, second), "no red glass when alerte-secondes is 0");
        }
    }

    @Test
    void theWoolComesALittleAtATimeUpToTheMost() {
        assertEquals(RULES.woolGiven, RisingVoidGame.woolToGive(RULES, 0));
        assertEquals(RULES.woolMax - 60, RisingVoidGame.woolToGive(RULES, 60), "up to the most");
        assertEquals(0, RisingVoidGame.woolToGive(RULES, RULES.woolMax));
        assertEquals(0, RisingVoidGame.woolToGive(RULES, RULES.woolMax + 20), "never less than nothing");
        assertTrue(RULES.woolStart <= RULES.woolMax);
    }

    @Test
    void theSettingsAndTheirBounds() {
        BedwarsSettings.RisingVoidRules read = BedwarsSettings.read(new YamlConfiguration()).risingVoid();
        assertEquals(30, read.calm, "30 seconds of calm (the vault, 2/12)");
        assertEquals(8, read.rise);
        assertEquals(3, read.warning);
        assertEquals(30, read.chest);
        assertEquals(64, read.woolMax);
        assertEquals(360, read.duration);
        YamlConfiguration config = new YamlConfiguration();
        config.set("rising-void.calme-secondes", 0);
        config.set("rising-void.montee-secondes", 2);
        config.set("rising-void.alerte-secondes", 1);
        config.set("rising-void.laine-max", 10);
        config.set("rising-void.laine-depart", 10);
        BedwarsSettings.RisingVoidRules changed = BedwarsSettings.read(config).risingVoid();
        assertEquals(0, changed.calm, "no calm: the void rises at once");
        assertEquals(2, changed.rise, "2 seconds a layer at the fastest");
        assertEquals(1, changed.warning);
        assertEquals(10, changed.woolStart);
        for (Object[] bad : new Object[][] {{"montee-secondes", 1}, {"calme-secondes", -1}, {"alerte-secondes", 8},
                {"laine-depart", 65}, {"laine-max", 0}, {"duree-secondes", 59}, {"coffre-secondes", 4}, {"point-secondes", 0}}) {
            YamlConfiguration wrong = new YamlConfiguration();
            wrong.set("rising-void." + bad[0], bad[1]);
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wrong), bad[0] + ": " + bad[1]);
        }
    }
}
