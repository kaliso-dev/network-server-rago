package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.PillarRaceCourse.Piece;
import gg.rago.practice.PillarRaceCourse.Placing;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Pillar Race (the analysis of 5/12): its arena, where blocks go, the island, the settings. */
class PillarRaceCourseTest {

    private static final int LIMIT = 20;

    @Test
    void underTheLimitABlockGoesOnlyOnOnesOwnPillar() {
        assertEquals(Placing.OK, PillarRaceCourse.placing(0, -2, 1, 0, LIMIT), "red: the first block on its pad");
        assertEquals(Placing.OK, PillarRaceCourse.placing(0, -2, LIMIT - 1, 0, LIMIT));
        assertEquals(Placing.OK, PillarRaceCourse.placing(1, 2, 7, 0, LIMIT), "blue on its own pillar");
        assertEquals(Placing.PILLAR, PillarRaceCourse.placing(0, 2, 5, 0, LIMIT), "not on the other's pillar");
        assertEquals(Placing.PILLAR, PillarRaceCourse.placing(1, -2, 5, 0, LIMIT));
        assertEquals(Placing.PILLAR, PillarRaceCourse.placing(0, -1, 5, 0, LIMIT), "no bridge toward the other");
        assertEquals(Placing.PILLAR, PillarRaceCourse.placing(0, -2, 5, -1, LIMIT), "no bridge toward the island");
        assertEquals(Placing.PILLAR, PillarRaceCourse.placing(0, -2, 0, 0, LIMIT), "nothing at the height of the pads");
        assertEquals(Placing.PILLAR, PillarRaceCourse.placing(0, -2, -1, 0, LIMIT), "nothing under them");
    }

    @Test
    void atTheLimitAnywhereButOnTheOthersPillar() {
        assertEquals(Placing.OK, PillarRaceCourse.placing(0, -2, LIMIT, 0, LIMIT), "the top of one's own pillar");
        assertEquals(Placing.OK, PillarRaceCourse.placing(0, -2, LIMIT, -3, LIMIT), "the bridge to the island");
        assertEquals(Placing.OK, PillarRaceCourse.placing(0, 1, LIMIT, 0, LIMIT), "next to the other's pillar");
        assertEquals(Placing.OK, PillarRaceCourse.placing(1, 2, LIMIT, -6, LIMIT));
        assertEquals(Placing.THEIR_PILLAR, PillarRaceCourse.placing(0, 2, LIMIT, 0, LIMIT), "its top stays the other's");
        assertEquals(Placing.THEIR_PILLAR, PillarRaceCourse.placing(1, -2, LIMIT, 0, LIMIT));
    }

    @Test
    void nothingAboveTheLimit() {
        assertEquals(Placing.ABOVE, PillarRaceCourse.placing(0, -2, LIMIT + 1, 0, LIMIT), "not even on one's own pillar");
        assertEquals(Placing.ABOVE, PillarRaceCourse.placing(1, 0, LIMIT + 1, -8, LIMIT), "nor on the island");
        assertEquals(Placing.ABOVE, PillarRaceCourse.placing(0, 2, LIMIT + 5, 0, LIMIT));
    }

    @Test
    void eachRefusalSaysWhy() {
        for (Placing placing : Placing.values()) {
            if (placing == Placing.OK) {
                assertNull(placing.reason);
            } else {
                assertNotNull(placing.reason, placing + " tells the player why");
            }
        }
    }

    @Test
    void thePadsAndTheIsland() {
        List<Piece> pieces = PillarRaceCourse.pieces(LIMIT);
        Map<String, Piece> at = new HashMap<>();
        for (Piece piece : pieces) {
            assertNull(at.put(piece.x + " " + piece.y + " " + piece.z, piece), "one block a place");
            assertTrue(Math.abs(piece.x) <= PillarRace.REACH && Math.abs(piece.z) <= PillarRace.REACH, "in the reach of the blocks");
        }
        assertEquals(2 + 5 * 3, pieces.size(), "two pads and an island of 5 by 3");
        Piece red = at.get("-2 0 0");
        Piece blue = at.get("2 0 0");
        assertEquals(Material.STAINED_CLAY, red.type);
        assertEquals(Shapes.RED, red.data);
        assertEquals(Material.STAINED_CLAY, blue.type);
        assertEquals(Shapes.BLUE, blue.data);
        for (int x = -1; x <= 1; x++) {
            assertNull(at.get(x + " 0 0"), "three blocks of void between the pads");
        }
        int island = 0;
        for (Piece piece : pieces) {
            if (piece.type == Material.GOLD_BLOCK) {
                island++;
                assertEquals(LIMIT, piece.y, "the top of the island at the limit");
                assertTrue(piece.z <= -PillarRaceCourse.NEAR && piece.z >= -PillarRaceCourse.FAR);
                assertTrue(Math.abs(piece.x) <= PillarRaceCourse.HALF_WIDTH);
            }
        }
        assertEquals(15, island);
        assertEquals(PillarRaceCourse.MOST_HEIGHT, PillarRaceCourse.pieces(PillarRaceCourse.MOST_HEIGHT).get(2).y);
    }

    @Test
    void bothStartOnTheirPadFacingTheIsland() {
        for (int side = 0; side < 2; side++) {
            double[] start = PillarRaceCourse.start(side);
            assertEquals(PillarRaceCourse.PAD_X[side], (int) Math.floor(start[0]), "on its pad");
            assertEquals(0, (int) Math.floor(start[1]));
            assertEquals(180.0, start[2], 1e-9, "facing -z, the island");
        }
        assertEquals(4.0, PillarRaceCourse.start(1)[0] - PillarRaceCourse.start(0)[0], 1e-9, "four blocks apart");
    }

    @Test
    void onTheIsland() {
        assertTrue(PillarRaceCourse.onIsland(0.5, LIMIT + 1, -8.5, LIMIT), "standing on it");
        assertTrue(PillarRaceCourse.onIsland(-2.5 + 0.9, LIMIT + 1, -6.9, LIMIT), "on its near edge");
        assertTrue(PillarRaceCourse.onIsland(2.9, LIMIT + 2, -8.9, LIMIT), "jumping over it");
        assertFalse(PillarRaceCourse.onIsland(0.5, LIMIT + 1, -5.5, LIMIT), "on the bridge before it");
        assertFalse(PillarRaceCourse.onIsland(-2.5, LIMIT + 1, -8.5, LIMIT), "beside it");
        assertFalse(PillarRaceCourse.onIsland(0.5, LIMIT + 1, -9.5 - 1, LIMIT), "behind it");
        assertFalse(PillarRaceCourse.onIsland(0.5, LIMIT - 3, -8.5, LIMIT), "under it");
        assertFalse(PillarRaceCourse.onIsland(0.5, LIMIT + 3, -8.5, LIMIT), "high over it");
    }

    @Test
    void theHeightOfAPillar() {
        assertEquals(0, PillarRaceCourse.height(LIMIT, y -> false), "nothing on the pad");
        assertEquals(5, PillarRaceCourse.height(LIMIT, y -> y <= 5));
        assertEquals(2, PillarRaceCourse.height(LIMIT, y -> y != 3), "up to the first gap");
        assertEquals(LIMIT, PillarRaceCourse.height(LIMIT, y -> true), "never over the limit");
    }

    @Test
    void theViewSeesBothPillarsToTheLimit() {
        // the default field of view of the game (70 degrees, so 35 up and down) and the pitch of PillarRace#viewPoint (5 down)
        double up = 35 - 5;
        double down = -35 - 5;
        for (int limit = PillarRaceCourse.LEAST_HEIGHT; limit <= PillarRaceCourse.MOST_HEIGHT; limit++) {
            double[] eye = PillarRaceCourse.view(limit);
            assertTrue(eye[2] > 0 && eye[2] < PracticeGames.SPECTATOR_RANGE, limit + ": behind the pads, in the range of those who watch");
            double top = Math.toDegrees(Math.atan2(limit + 2 - eye[1], eye[2]));
            double islandTop = Math.toDegrees(Math.atan2(limit + 2 - eye[1], eye[2] + PillarRaceCourse.NEAR));
            double pads = Math.toDegrees(Math.atan2(-eye[1], eye[2]));
            assertTrue(top <= up && islandTop <= up, limit + ": the players on top in sight");
            assertTrue(pads >= down, limit + ": the pads in sight");
        }
    }

    @Test
    void theSettings() {
        PillarRace.Settings defaults = PillarRace.DEFAULTS;
        assertNull(PillarRace.Settings.check(defaults.points, defaults.height));
        assertEquals(5, defaults.points);
        assertEquals(20, defaults.height);
        assertNotNull(PillarRace.Settings.check(0, 20));
        assertNotNull(PillarRace.Settings.check(11, 20));
        assertNotNull(PillarRace.Settings.check(5, PillarRaceCourse.LEAST_HEIGHT - 1));
        assertNotNull(PillarRace.Settings.check(5, PillarRaceCourse.MOST_HEIGHT + 1));
        assertNull(PillarRace.Settings.check(1, PillarRaceCourse.LEAST_HEIGHT));
        assertNull(PillarRace.Settings.check(10, PillarRaceCourse.MOST_HEIGHT));
    }

    @Test
    void theBundledSettingsAreTheDefaults() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
        assertEquals(PillarRace.DEFAULTS.points, config.getInt("pillar-race.points-pour-gagner"));
        assertEquals(PillarRace.DEFAULTS.height, config.getInt("pillar-race.hauteur"));
    }
}
