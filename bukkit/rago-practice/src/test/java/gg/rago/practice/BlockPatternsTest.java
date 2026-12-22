package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Block Pattern Practice (the owner's ask of 27/11): the 34 techniques of Block Method, and RagoBot's run. */
class BlockPatternsTest {

    @Test
    void theThirtyFourTechniquesInTheOrderOfTheVideo() {
        assertEquals(34, BlockPatterns.TECHNIQUES.length, "#1 to #34 of the video; its four solo Pattern wait for the owner");
        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < BlockPatterns.TECHNIQUES.length; i++) {
            BlockPatterns.Technique t = BlockPatterns.TECHNIQUES[i];
            assertEquals("t" + (i + 1), t.id, "the order of the video");
            assertTrue(t.name.startsWith("#" + (i + 1) + " "), t.name);
            assertTrue(ids.add(t.id));
            assertTrue(names.add(t.name.substring(t.name.indexOf(' ') + 1)), t.name + ": a name of its own");
            assertTrue(t.blocks.length + t.cuts.length >= 1 && t.path.length >= 1, t.id);
            assertTrue(t.side == 1 || t.side == -1, t.id);
            assertTrue(t.wait >= 0 && t.wait <= 100, t.id + ": a few seconds at most to build");
            assertFalse(t.help.isEmpty(), t.id);
            assertEquals(t, BlockPatterns.of(t.id));
        }
        assertNull(BlockPatterns.of("t35"));
        assertEquals(BlockPatternPractice.ids().size(), BlockPatterns.TECHNIQUES.length, "a level each");
        assertTrue(BlockPatternPractice.LEVELS[0].timed, "a time on each board");
    }

    @Test
    void theSimplestFirst() {
        assertEquals(1, BlockPatterns.TECHNIQUES[0].blocks.length, "#1: one block");
        for (int i = 0; i < 10; i++) {
            BlockPatterns.Technique t = BlockPatterns.TECHNIQUES[i];
            assertEquals(0, t.voids.length + t.bridge.length + t.cuts.length, t.id + ": the ten first on the plain floor");
            assertTrue(t.blocks.length <= 9, t.id + ": nine blocks at most in the ten first");
        }
        for (BlockPatterns.Technique t : BlockPatterns.TECHNIQUES) {
            if (BlockPatterns.inBoxes(t.decor, 0, 1, 6)) {
                assertTrue(Integer.parseInt(t.id.substring(1)) > 10, t.id + ": the bed defenses after the ten first");
            }
        }
    }

    @Test
    void everyPatternCanBePlacedInItsOrder() {
        for (BlockPatterns.Technique t : BlockPatterns.TECHNIQUES) {
            assertTrue(BlockPatterns.placeable(t), t.id + ": each block on the floor or against one placed before");
            for (int[] b : t.blocks) {
                assertTrue(b[2] >= 1 && b[2] < t.path[0][1], t.id + ": between the player and RagoBot");
                assertFalse(b[0] == 0 && b[1] <= 1 && b[2] == 0, t.id + ": never where the player stands");
                assertTrue(inArena(b[0], b[2]), t.id + ": on the island of the arena");
                // the game lets the player place from 1 to 5 over the floor (canPlace): y 0 to 4 here
                assertTrue(b[1] >= 0 && b[1] <= 4, t.id + ": where the player may place");
            }
            for (int[] box : t.decor) {
                assertTrue(inArena(box[0], box[2]) && inArena(box[3], box[5]), t.id + ": its decor on the island");
                assertFalse(BlockPatterns.inBoxes(new int[][] {box}, 0, 0, 0) || BlockPatterns.inBoxes(new int[][] {box}, 0, 1, 0),
                        t.id + ": room for the player");
            }
        }
        BlockPatterns.Technique floating = new BlockPatterns.Technique("x", "#0 x", "", new int[][] {{0, 2, 2}},
                new int[0][], new double[][] {{0, 12}}, 0, false, 1);
        assertFalse(BlockPatterns.placeable(floating), "a block in the air, against nothing");
        int[][] gap = {{-6, 2, 6, 9}};
        BlockPatterns.Technique onBridge = new BlockPatterns.Technique("x", "#0 x", "", new int[][] {{0, 0, 4}, {1, 0, 4}},
                new int[0][], new double[][] {{0, 12}}, 0, false, 1, gap, new int[][] {{0, -1, 4}}, new int[0][]);
        assertTrue(BlockPatterns.placeable(onBridge), "on the bridge, then against that block over the void");
        BlockPatterns.Technique offBridge = new BlockPatterns.Technique("x", "#0 x", "", new int[][] {{2, 0, 4}},
                new int[0][], new double[][] {{0, 12}}, 0, false, 1, gap, new int[][] {{0, -1, 4}}, new int[0][]);
        assertFalse(BlockPatterns.placeable(offBridge), "over the void, against nothing");
        BlockPatterns.Technique onCut = new BlockPatterns.Technique("x", "#0 x", "", new int[][] {{0, 0, 4}},
                new int[0][], new double[][] {{0, 12}}, 0, false, 1, gap, new int[][] {{0, -1, 4}}, new int[][] {{0, -1, 4}});
        assertFalse(BlockPatterns.placeable(onCut), "not on a block of the bridge that goes");
    }

    /** True if (x, z) is on the island of the arena (BlockPatternPractice#build), in the player's frame. */
    private static boolean inArena(int x, int z) {
        return x >= -6 && x <= 6 && z >= -5 && z <= 15;
    }

    @Test
    void theBridgesGoOverTheVoidFromIslandToIsland() {
        List<String> bridges = Arrays.asList("t15", "t16", "t17", "t21", "t28", "t29");
        for (BlockPatterns.Technique t : BlockPatterns.TECHNIQUES) {
            if (!bridges.contains(t.id)) {
                assertEquals(0, t.voids.length + t.bridge.length + t.cuts.length, t.id + ": the floor of the arena");
                continue;
            }
            assertFalse(BlockPatterns.overVoid(t, 0, 0), t.id + ": the player stands on their island");
            int startX = (int) Math.floor(t.path[0][0]);
            int startZ = (int) Math.floor(t.path[0][1]);
            assertFalse(BlockPatterns.overVoid(t, startX, startZ), t.id + ": RagoBot starts on its own");
            for (int z = 0; z <= startZ; z++) {
                assertTrue(!BlockPatterns.overVoid(t, 0, z) || BlockPatterns.contains(t.bridge, 0, -1, z),
                        t.id + ": the bridge goes on at z " + z);
            }
            for (int[] b : t.bridge) {
                assertEquals(-1, b[1], t.id + ": the bridge is in the floor");
                assertTrue(BlockPatterns.overVoid(t, b[0], b[2]), t.id + ": over the void");
            }
            for (int[] c : t.cuts) {
                assertTrue(BlockPatterns.contains(t.bridge, c[0], c[1], c[2]), t.id + ": a block of the bridge to cut");
            }
            for (int[] box : t.voids) {
                assertTrue(inArena(box[0], box[1]) && inArena(box[2], box[3]), t.id + ": the void in the island");
            }
        }
        BlockPatterns.Technique cut = BlockPatterns.of("t29");
        assertEquals(0, cut.blocks.length, "#29: no block, the owner's wool count stays the same in the video");
        assertEquals(2, cut.cuts.length, "two blocks of the bridge to break");
    }

    @Test
    void theBedDefensesStandBeforeRagoBot() {
        for (String id : new String[] {"t18", "t19", "t20", "t30"}) {
            BlockPatterns.Technique t = BlockPatterns.of(id);
            assertTrue(BlockPatterns.inBoxes(t.decor, 0, 1, 6) && BlockPatterns.inBoxes(t.decor, 0, 1, 7), id + ": the bed");
            assertTrue(BlockPatterns.inBoxes(t.decor, -1, 0, 5) && BlockPatterns.inBoxes(t.decor, 1, 0, 8), id + ": its layer");
            assertFalse(t.breaks, id + ": RagoBot climbs or goes round, the defense is never broken");
        }
    }

    /** The techniques where RagoBot is stuck in the pattern (#6: "it can neither jump nor come"), in the reach of a player who comes to hit it. */
    private static final List<String> TRAPS = Arrays.asList("t6", "t27", "t32");

    @Test
    void ragoBotGetsToThePlayerThroughEveryPattern() {
        for (BlockPatterns.Technique t : BlockPatterns.TECHNIQUES) {
            double closest = run(t);
            if (t.cuts.length > 0) {
                assertEquals(-1, closest, 1e-9, t.id + ": it falls in the hole of the bridge");
                continue;
            }
            assertTrue(closest >= 0, t.id + ": it never falls off");
            double near = TRAPS.contains(t.id) ? 4.0 : 1.0;
            assertTrue(closest <= near, t.id + ": it came to " + closest + " of the player");
        }
    }

    @Test
    void inThePocketItIsStuckWithinReach() {
        for (String id : TRAPS) {
            double closest = run(BlockPatterns.of(id));
            assertTrue(closest > 1.5, id + ": it does not get out (" + closest + ")");
        }
    }

    /** RagoBot's box: as wide as a player, as tall as a zombie. */
    private static final double HALF = 0.3;
    private static final double TALL = 1.95;

    /**
     * RagoBot's try at a technique, its blocks placed and its cuts made: with the server's physics of
     * a body (gravity 0.08 and drag 0.98, then 0.546 on the ground and 0.91 in the air, as in
     * ComboAi), and its shears on the player's blocks as in the game. Returns how close it came to
     * the player's place, or -1 if it fell into the void.
     */
    private static double run(BlockPatterns.Technique t) {
        Set<String> solid = new HashSet<>();
        Set<String> decor = new HashSet<>();
        for (int[] box : t.decor) {
            for (int x = Math.min(box[0], box[3]); x <= Math.max(box[0], box[3]); x++) {
                for (int y = Math.min(box[1], box[4]); y <= Math.max(box[1], box[4]); y++) {
                    for (int z = Math.min(box[2], box[5]); z <= Math.max(box[2], box[5]); z++) {
                        decor.add(PatternBot.arenaX(x) + "," + y + "," + z);
                    }
                }
            }
        }
        solid.addAll(decor);
        for (int[] b : t.blocks) {
            solid.add(PatternBot.arenaX(b[0]) + "," + b[1] + "," + b[2]);
        }
        for (int[] b : t.bridge) {
            if (!BlockPatterns.contains(t.cuts, b[0], b[1], b[2])) {
                solid.add(PatternBot.arenaX(b[0]) + "," + b[1] + "," + b[2]);
            }
        }
        PatternBot.Ground ground = (x, y, z) -> solid.contains(x + "," + y + "," + z)
                || y == -1 && inArena(PatternBot.arenaX(x), z) && !BlockPatterns.overVoid(t, PatternBot.arenaX(x), z);
        PatternBot bot = new PatternBot(t);
        double[] start = bot.start();
        double[] at = {start[0], 0, start[1]};
        double vx = 0;
        double vy = 0;
        double vz = 0;
        boolean onGround = true;
        String breaking = null;
        int breakTicks = 0;
        double closest = Double.MAX_VALUE;
        for (int tick = 0; tick < t.wait + BlockPatternPractice.LIMIT_TICKS; tick++) {
            if (tick >= t.wait) {
                double[] v = bot.steer(at[0], at[1], at[2], vx, vy, vz, onGround, 0.5, 0.5, ground);
                vx = v[0];
                vy = v[1];
                vz = v[2];
                int[] wanted = bot.breaking();
                String key = wanted == null ? null : wanted[0] + "," + wanted[1] + "," + wanted[2];
                if (key != null && solid.contains(key) && !decor.contains(key)) {
                    if (!key.equals(breaking)) {
                        breaking = key;
                        breakTicks = 0;
                    }
                    if (++breakTicks >= BlockPatternPractice.BREAK_TICKS) {
                        solid.remove(key);
                        bot.broke();
                        breaking = null;
                    }
                } else {
                    breaking = null;
                }
            }
            double friction = onGround ? 0.6 * 0.91 : 0.91;
            double my = move(at, 1, vy, ground);
            double mx = move(at, 0, vx, ground);
            double mz = move(at, 2, vz, ground);
            onGround = vy < 0 && my > vy;
            vx = mx == vx ? vx * friction : 0;
            vz = mz == vz ? vz * friction : 0;
            vy = ((my == vy ? vy : 0) - 0.08) * 0.98;
            if (at[1] < -6) {
                return -1;
            }
            closest = Math.min(closest, Math.hypot(at[0] - 0.5, at[2] - 0.5));
        }
        return closest;
    }

    /** Moves the box standing at (x, y, z) along one axis (0 x, 1 y, 2 z) by d, up to the first solid block. */
    private static double move(double[] at, int axis, double d, PatternBot.Ground ground) {
        if (d == 0) {
            return 0;
        }
        double[] low = {at[0] - HALF, at[1], at[2] - HALF};
        double[] high = {at[0] + HALF, at[1] + TALL, at[2] + HALF};
        double moved = d;
        if (d > 0) {
            int first = (int) Math.floor(high[axis] - 1e-7) + 1;
            int last = (int) Math.floor(high[axis] + d - 1e-7);
            for (int c = first; c <= last; c++) {
                if (anySolid(low, high, axis, c, ground)) {
                    moved = Math.min(moved, c - high[axis]);
                    break;
                }
            }
        } else {
            int first = (int) Math.floor(low[axis] + 1e-7) - 1;
            int last = (int) Math.floor(low[axis] + d + 1e-7);
            for (int c = first; c >= last; c--) {
                if (anySolid(low, high, axis, c, ground)) {
                    moved = Math.max(moved, c + 1 - low[axis]);
                    break;
                }
            }
        }
        at[axis] += moved;
        return moved;
    }

    /** True if a block of the layer c of this axis touches the box on the two other axes. */
    private static boolean anySolid(double[] low, double[] high, int axis, int c, PatternBot.Ground ground) {
        int[] from = new int[3];
        int[] to = new int[3];
        for (int a = 0; a < 3; a++) {
            from[a] = a == axis ? c : (int) Math.floor(low[a] + 1e-7);
            to[a] = a == axis ? c : (int) Math.floor(high[a] - 1e-7);
        }
        for (int x = from[0]; x <= to[0]; x++) {
            for (int y = from[1]; y <= to[1]; y++) {
                for (int z = from[2]; z <= to[2]; z++) {
                    if (ground.solid(x, y, z)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Test
    void theTunnelIsThereBeforeAndNeverInTheWay() {
        BlockPatterns.Technique tunnel = BlockPatterns.of("t10");
        assertTrue(tunnel.breaks, "RagoBot breaks through the blocks closing it");
        assertTrue(BlockPatterns.inBoxes(tunnel.decor, -1, 0, 5) && BlockPatterns.inBoxes(tunnel.decor, 1, 1, 5));
        assertTrue(BlockPatterns.inBoxes(tunnel.decor, 0, 2, 0), "a roof over the player");
        assertFalse(BlockPatterns.inBoxes(tunnel.decor, 0, 0, 0) || BlockPatterns.inBoxes(tunnel.decor, 0, 1, 0),
                "room for the player");
        for (double z = 0; z <= 12; z++) {
            assertFalse(BlockPatterns.inBoxes(tunnel.decor, 0, 0, (int) z), "room for RagoBot along it");
        }
    }

    /** A flat floor with these blocks (in the arena, y 0 the first over the floor). */
    private static PatternBot.Ground ground(int[]... blocks) {
        Set<String> solid = new HashSet<>();
        for (int[] b : blocks) {
            solid.add(b[0] + "," + b[1] + "," + b[2]);
        }
        return (x, y, z) -> y < 0 || solid.contains(x + "," + y + "," + z);
    }

    @Test
    void itStartsOnItsWayAndRunsAtThePlayer() {
        PatternBot bot = new PatternBot(BlockPatterns.of("t1"));
        double[] start = bot.start();
        assertEquals(0.5, start[0], 1e-9);
        assertEquals(12.5, start[1], 1e-9);
        double[] v = bot.steer(0.5, 0, 12.5, 0, 0, 0, true, 0.5, 0.5, ground());
        assertTrue(v[2] < 0 && Math.abs(v[0]) < 1e-9, "straight at the player, towards -z");
        assertEquals(ComboAi.SPRINT_GROUND, -v[2], 1e-9, "sprinting on the ground");
        assertTrue(bot.sprinting());
        // the player's right is -x in the arena: #3 comes in their left lane
        assertEquals(1.5, new PatternBot(BlockPatterns.of("t3")).start()[0], 1e-9);
    }

    @Test
    void itJumpsABlockAndGoesRoundAWall() {
        PatternBot bot = new PatternBot(BlockPatterns.of("t1"));
        // one block in its way, room over it: it jumps
        double[] v = bot.steer(0.5, 0, 2.5, 0, 0, -0.2, true, 0.5, -3, ground(new int[] {0, 0, 1}));
        assertEquals(ComboAi.JUMP, v[1], 1e-9);
        // in the air: no jump
        v = bot.steer(0.5, 0.4, 2.5, 0, 0.3, -0.2, false, 0.5, -3, ground(new int[] {0, 0, 1}));
        assertEquals(0.3, v[1], 1e-9);
        // a pillar of two: no jump, round it on its side (#2: the player's right, -x)
        PatternBot round = new PatternBot(BlockPatterns.of("t2"));
        v = round.steer(0.5, 0, 2.5, 0, 0, -0.2, true, 0.5, -3, ground(new int[] {0, 0, 1}, new int[] {0, 1, 1}));
        assertEquals(0, v[1], 1e-9, "no jump");
        assertTrue(v[0] < 0, "aside, to the player's right");
        assertNull(round.breaking(), "it does not break in #2");
        // an arm at head height over nothing: it cannot go under it either
        v = round.steer(0.5, 0, 2.5, 0, 0, -0.2, true, 0.5, -3, ground(new int[] {0, 1, 1}));
        assertTrue(v[0] < 0 && v[1] == 0);
        // a roof over the block in its way: no jump
        v = round.steer(0.5, 0, 2.5, 0, 0, -0.2, true, 0.5, -3, ground(new int[] {0, 0, 1}, new int[] {0, 2, 1}));
        assertEquals(0, v[1], 1e-9);
    }

    @Test
    void inTheTunnelItBreaksTheHeadBlockFirst() {
        PatternBot bot = new PatternBot(BlockPatterns.of("t10"));
        int[] roof3 = {0, 2, 3};
        int[] roof4 = {0, 2, 4};
        double[] v = bot.steer(0.5, 0, 4.5, 0, 0, 0, true, 0.5, 0.5,
                ground(new int[] {0, 0, 3}, new int[] {0, 1, 3}, roof3, roof4));
        int[] breaking = bot.breaking();
        assertNotNull(breaking);
        assertEquals(1, breaking[1], "the block at its head first");
        assertEquals(3, breaking[2]);
        assertEquals(0, v[2], 1e-9, "it stands still while it breaks");
        bot.steer(0.5, 0, 4.5, 0, 0, 0, true, 0.5, 0.5, ground(new int[] {0, 0, 3}, roof3, roof4));
        assertEquals(0, bot.breaking()[1], "then the one at its feet: the roof of the tunnel, no jump");
        bot.steer(0.5, 0, 4.5, 0, 0, 0, true, 0.5, 0.5, ground(roof3, roof4));
        assertNull(bot.breaking(), "the way open");
    }

    @Test
    void itFollowsTheWayOfTheDoor() {
        // #7: it comes down the left lane of the player (x 2 in the arena) to z 4, then at the player
        PatternBot bot = new PatternBot(BlockPatterns.of("t7"));
        double[] v = bot.steer(2.5, 0, 12.5, 0, 0, 0, true, 0.5, 0.5, ground());
        assertTrue(Math.abs(v[0]) < 1e-9 && v[2] < 0, "straight down its lane first");
        v = bot.steer(2.5, 0, 4.6, 0, 0, 0, true, 0.5, 0.5, ground());
        assertTrue(v[0] < 0, "then at the player");
    }
}
