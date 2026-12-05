package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Fireball Lab (the analysis of 5/12): its jumps on the islands of a map, the gold block, the points. */
class FireballLabTest {

    /** The plugin's own islands: a base, two diamond islands and a middle. */
    private static final MapParts.Part PLAIN = MapParts.plain();
    private static final MapParts.Grid GRID = MapParts.Grid.of(PLAIN.copy);

    /** The blocks of a situation's bridge, as keys "x y z". */
    private static Set<String> bridge(MapParts.Situation s) {
        Set<String> blocks = new HashSet<>();
        for (int i = 0; i + 2 < s.bridge.length; i += 3) {
            blocks.add(s.bridge[i] + " " + s.bridge[i + 1] + " " + s.bridge[i + 2]);
        }
        return blocks;
    }

    /** True if a player can land on this block once the bridge of the jump is put: a floor, and room over it. */
    private static boolean landable(MapParts.Situation s, int[] t) {
        boolean floor = bridge(s).contains(t[0] + " " + t[1] + " " + t[2]) || MapParts.floor(GRID.id(t[0], t[1], t[2]));
        return floor && MapParts.passable(GRID.id(t[0], t[1] + 1, t[2])) && MapParts.passable(GRID.id(t[0], t[1] + 2, t[2]));
    }

    @Test
    void theScoreIsFiftyOnTheFarSideAndUpToFiftyMoreOnTheGoldBlock() {
        assertEquals(0, FireballLab.points(false, 0), "short of the far side: nothing");
        assertEquals(0, FireballLab.points(false, -1));
        assertEquals(100, FireballLab.points(true, 0), "right in the middle of the gold block");
        assertEquals(75, FireballLab.points(true, 1.5));
        assertEquals(50, FireballLab.points(true, FireballLab.PRECISION_RANGE), "landed, but far from the gold block");
        assertEquals(50, FireballLab.points(true, 7));
        assertEquals(75, FireballLab.points(true, -1), "no gold block on this jump: half of the precision");
        for (double off = 0; off < 4; off += 0.1) {
            assertTrue(FireballLab.points(true, off) >= FireballLab.points(true, off + 0.1), "the nearer, the more: " + off);
        }
        assertEquals(1000, FireballLab.SERIES * (FireballLab.MADE_IT + FireballLab.PRECISION), "a series of ten jumps is out of 1000");
    }

    @Test
    void offTargetIsHowFarFromTheMiddleOfTheGoldBlock() {
        int[] gold = {4, 60, 7};
        assertEquals(0, FireballLab.offTarget(gold, 4.5, 7.5), 1e-9);
        assertEquals(5, FireballLab.offTarget(gold, 7.5, 11.5), 1e-9);
        assertEquals(0.5, FireballLab.offTarget(gold, 4.0, 7.5), 1e-9, "on its edge");
        assertEquals("8.4", FireballLab.one(8.42));
        assertEquals("3.0", FireballLab.one(2.96));
    }

    @Test
    void alongIsTheDistanceOnTheWayOfTheJump() {
        MapParts.Situation s = PLAIN.of(MapParts.Kind.JUMP).get(0);
        double yaw = Math.toRadians(s.start[3]);
        double wx = -Math.sin(yaw);
        double wz = Math.cos(yaw);
        assertEquals(0, FireballLab.along(s, s.start[0], s.start[2]), 1e-9);
        for (double t = -2; t <= 12; t += 0.5) {
            assertEquals(t, FireballLab.along(s, s.start[0] + wx * t, s.start[2] + wz * t), 1e-9);
            // a step aside does not count
            assertEquals(t, FireballLab.along(s, s.start[0] + wx * t + wz * 2, s.start[2] + wz * t - wx * 2), 1e-9);
        }
    }

    @Test
    void theJumpsAlternateOverAGapAndUpOntoAnIsland() {
        assertEquals(MapParts.Kind.JUMP, FireballLab.kind(0));
        assertEquals(MapParts.Kind.CLIMB, FireballLab.kind(1));
        assertEquals(MapParts.Kind.JUMP, FireballLab.kind(2));
        assertEquals(MapParts.Kind.CLIMB, FireballLab.kind(-1));
        for (MapParts.Kind kind : FireballLab.KINDS) {
            assertTrue(kind.fireball && !kind.enemyBridge(), kind.name() + ": a jump, no enemy");
            assertFalse(PLAIN.of(kind).isEmpty(), kind.name() + " on the plugin's own islands");
        }
        Training.Variant[] variants = FireballLab.variants();
        assertEquals(2, variants.length);
        assertEquals("fireball", variants[0].id);
        assertEquals("tnt", variants[1].id);
        assertFalse(variants[0].timed || variants[1].timed, "points: the most is the best");
        assertEquals("points", variants[1].unit);
    }

    @Test
    void overAGapTheGoldBlockIsOnTheFarSideOfTheBridge() {
        for (MapParts.Situation s : PLAIN.of(MapParts.Kind.JUMP)) {
            List<int[]> targets = FireballLab.targets(s, PLAIN);
            assertFalse(targets.isEmpty(), s.what);
            boolean any = false;
            for (int[] t : targets) {
                assertTrue(bridge(s).contains(t[0] + " " + t[1] + " " + t[2]), s.what + ": a block of the bridge");
                double along = FireballLab.along(s, t[0] + 0.5, t[2] + 0.5);
                assertTrue(along >= s.reach - FireballLab.FAR_SIDE_SLACK, s.what + ": past the gap, " + along);
                assertTrue(along <= s.reach + FireballLab.TARGET_FAR + 1.5, s.what + ": not far beyond, " + along);
                assertTrue(FireballTraining.landed(s, PLAIN, new double[] {t[0] + 0.5, t[1] + 1, t[2] + 0.5}),
                        s.what + ": on the gold block, the jump is made");
                any |= landable(s, t);
            }
            assertTrue(any, s.what + ": a gold block to land on");
        }
    }

    @Test
    void upOntoAnIslandTheGoldBlockIsInItsFloorAhead() {
        for (MapParts.Situation s : PLAIN.of(MapParts.Kind.CLIMB)) {
            List<int[]> targets = FireballLab.targets(s, PLAIN);
            assertFalse(targets.isEmpty(), s.what);
            Set<String> columns = new HashSet<>();
            boolean any = false;
            for (int[] t : targets) {
                assertEquals(s.target, PLAIN.island(t[0], t[2]), s.what + ": on the island of the jump");
                assertEquals(s.targetFloor - 1, t[1], s.what + ": in its floor, under the feet");
                assertTrue(columns.add(t[0] + " " + t[2]), s.what + ": each column once");
                double along = FireballLab.along(s, t[0] + 0.5, t[2] + 0.5);
                assertTrue(along > FireballLab.TARGET_NEAR - 1 && along < FireballLab.TARGET_FAR + 1, s.what + ": ahead, " + along);
                if (landable(s, t)) {
                    any = true;
                    assertTrue(FireballTraining.landed(s, PLAIN, new double[] {t[0] + 0.5, s.targetFloor, t[2] + 0.5}),
                            s.what + ": on the gold block, the jump is made");
                }
            }
            assertTrue(any, s.what + ": a gold block to land on");
        }
    }

    @Test
    void theBundledConfigListsTheMapsOfTheLab() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new InputStreamReader(
                RagoPractice.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
        List<String> maps = config.getStringList("fireball-lab.cartes");
        assertEquals(config.getStringList("pearl.cartes"), maps, "the Bed Wars maps of the loop");
        assertTrue(maps.contains("SkyRise") && maps.contains("Archway"));
    }
}
