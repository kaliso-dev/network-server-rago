package gg.rago.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.practice.GhostRun.Event;
import gg.rago.practice.GhostRun.Frame;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.zip.Deflater;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** Ghost Ranked: the runs, recorded, kept as text, played by the server, and checked (a ghost is a real run). */
class GhostRunTest {

    private static final GhostCourse SAKURA = GhostCourse.of("sakura");

    private static Frame moved(Frame frame, double dx, double dy, double dz, int flags) {
        return new Frame(frame.x + GhostRun.units(dx), frame.y + GhostRun.units(dy), frame.z + GhostRun.units(dz), frame.yaw,
                frame.pitch, flags);
    }

    private static Frame at(double x, double y, double z, int flags) {
        return new Frame(GhostRun.units(x), GhostRun.units(y), GhostRun.units(z), GhostRun.yawByte(-90f), GhostRun.pitchByte(10f),
                flags);
    }

    private static List<Event> sorted(List<Event> events) {
        List<Event> sorted = new ArrayList<>(events);
        sorted.sort(Comparator.comparingInt(event -> event.tick));
        return sorted;
    }

    /** The run with the frames from..to played twice as fast (every other one dropped): a speed hack. */
    private static GhostRun compress(GhostRun run, int from, int to) {
        int[] newTick = new int[run.frames.size()];
        List<Frame> frames = new ArrayList<>();
        for (int t = 0; t < run.frames.size(); t++) {
            if (t < from || t > to || (t - from) % 2 == 0) {
                frames.add(run.frames.get(t));
            }
            newTick[t] = frames.size() - 1;
        }
        List<Event> events = new ArrayList<>();
        for (Event event : run.events) {
            events.add(new Event(newTick[event.tick], event.place, event.x, event.y, event.z, event.type, event.data));
        }
        int[] checkpoints = run.checkpoints.clone();
        for (int i = 0; i < checkpoints.length; i++) {
            checkpoints[i] = newTick[checkpoints[i]];
        }
        return new GhostRun(frames, events, checkpoints);
    }

    /** The run with these frames put in after the tick, the ticks after them moved on. */
    private static GhostRun inserted(GhostRun run, int after, List<Frame> added) {
        List<Frame> frames = new ArrayList<>(run.frames.subList(0, after + 1));
        frames.addAll(added);
        frames.addAll(run.frames.subList(after + 1, run.frames.size()));
        List<Event> events = new ArrayList<>();
        for (Event event : run.events) {
            int tick = event.tick > after ? event.tick + added.size() : event.tick;
            events.add(new Event(tick, event.place, event.x, event.y, event.z, event.type, event.data));
        }
        int[] checkpoints = run.checkpoints.clone();
        for (int i = 0; i < checkpoints.length; i++) {
            if (checkpoints[i] > after) {
                checkpoints[i] += added.size();
            }
        }
        return new GhostRun(frames, events, checkpoints);
    }

    @Test
    void theServersGhostRunsEveryCourseLegitAtEveryPace() {
        for (GhostCourse course : GhostCourse.ALL) {
            int before = Integer.MAX_VALUE;
            for (double speed : new double[] {1.0, GhostStore.DEFAULTS.slowest, 5.0, GhostStore.DEFAULTS.fastest, 8.0}) {
                GhostRun run = GhostRun.house(course, speed);
                assertNull(run.problem(course), course.id + " at " + speed);
                assertTrue(run.ticks() < before, course.id + ": faster at " + speed);
                before = run.ticks();
                assertEquals(course.islands.size(), run.checkpoints.length);
                assertEquals(run.ticks(), run.checkpoint(course.islands.size() - 1), "the finish is its last tick");
                Frame last = run.frame(run.ticks());
                assertTrue(course.finished(last.x(), last.y(), last.z()));
                int knocks = 0;
                for (Frame frame : run.frames) {
                    knocks += frame.has(GhostRun.KNOCKED) ? 1 : 0;
                    assertFalse(frame.has(GhostRun.RESPAWN), "the server's ghost never falls");
                }
                assertEquals(course.gates.size(), knocks, course.id);
                assertTrue(run.blocksPlaced() > 20, course.id + ": it bridges");
                for (Event event : run.events) {
                    if (event.place) {
                        assertTrue(course.mayBuild(event.x, event.y, event.z), course.id);
                        assertEquals(Material.WOOL, event.type);
                    }
                }
            }
        }
    }

    @Test
    void theServersGhostAtTheDefaultsIsAFairRaceForTheLevels() {
        for (GhostCourse course : GhostCourse.ALL) {
            double slow = GhostRun.house(course, GhostStore.DEFAULTS.houseSpeed(0)).ticks() / 20.0;
            double fast = GhostRun.house(course, GhostStore.DEFAULTS.houseSpeed(1000)).ticks() / 20.0;
            assertTrue(slow > 20 && slow < 45, course.id + ": " + slow + " s at 0 ELO");
            assertTrue(fast > 10 && fast < 25, course.id + ": " + fast + " s at 1000 ELO");
            assertTrue(fast * 20 > course.floorTicks(), course.id + ": never faster than a run may be");
        }
    }

    @Test
    void aRunKeptAsTextComesBackTheSame() {
        for (GhostCourse course : GhostCourse.ALL) {
            GhostRun run = GhostRun.house(course, 4.4);
            String text = run.encode();
            assertTrue(text.length() < 12_000, course.id + ": " + text.length() + " characters");
            GhostRun back = GhostRun.decode(text);
            assertEquals(run.frames.size(), back.frames.size());
            for (int t = 0; t < run.frames.size(); t++) {
                Frame a = run.frames.get(t);
                Frame b = back.frames.get(t);
                assertEquals(a.x, b.x);
                assertEquals(a.y, b.y);
                assertEquals(a.z, b.z);
                assertEquals(a.yaw, b.yaw);
                assertEquals(a.pitch, b.pitch);
                assertEquals(a.flags, b.flags);
            }
            assertEquals(run.events.size(), back.events.size());
            for (int i = 0; i < run.events.size(); i++) {
                Event a = run.events.get(i);
                Event b = back.events.get(i);
                assertEquals(a.tick, b.tick);
                assertEquals(a.place, b.place);
                assertEquals(a.x, b.x);
                assertEquals(a.y, b.y);
                assertEquals(a.z, b.z);
                assertEquals(a.type, b.type);
                assertEquals(a.data, b.data);
            }
            assertEquals(java.util.Arrays.toString(run.checkpoints), java.util.Arrays.toString(back.checkpoints));
            assertNull(back.problem(course));
            assertEquals(text, back.encode());
        }
    }

    @Test
    void aTextThatIsNoRunIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> GhostRun.decode("not a run!"));
        assertThrows(IllegalArgumentException.class, () -> GhostRun.decode(""));
        assertThrows(IllegalArgumentException.class,
                () -> GhostRun.decode(Base64.getEncoder().encodeToString("plain text".getBytes(StandardCharsets.UTF_8))));
        String text = GhostRun.house(SAKURA, 4).encode();
        assertThrows(IllegalArgumentException.class, () -> GhostRun.decode(text.substring(0, text.length() / 2)));
        IllegalArgumentException format = assertThrows(IllegalArgumentException.class,
                () -> GhostRun.decode(deflated(new byte[] {2, 1, 2, 1, 1})));
        assertTrue(format.getMessage().contains("format 2"), format.getMessage());
        assertThrows(IllegalArgumentException.class, () -> GhostRun.decode(deflated(new byte[] {1, 0, 2, 1, 1})), "no frame");
        assertThrows(IllegalArgumentException.class, () -> GhostRun.decode(deflated(new byte[] {1, 1, 1, 1})), "one island");
        assertThrows(IllegalArgumentException.class, () -> GhostRun.decode(deflated(new byte[] {1, 1, 2, 1, 1, 0, 0, 0, 0, 0, 0, 0, 9})),
                "bytes left over");
    }

    private static String deflated(byte[] bytes) {
        Deflater deflater = new Deflater();
        deflater.setInput(bytes);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[256];
        while (!deflater.finished()) {
            out.write(buffer, 0, deflater.deflate(buffer));
        }
        deflater.end();
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    @Test
    void theRecorderKeepsTheHandOnItsChangesTheFlagsOnTheNextTickTheIslandsOnce() {
        GhostRun.Recorder recorder = new GhostRun.Recorder(3);
        recorder.tick(1, 2, 3, -90f, 0f, false, true);
        recorder.hold(Material.WOOL, 0);
        recorder.hold(Material.WOOL, 0);
        recorder.flag(GhostRun.SWING);
        assertEquals(1, recorder.now());
        recorder.tick(1.5, 2, 3, 90f, 80f, true, false);
        recorder.placed(1, 1, 3, Material.WOOL, 0);
        recorder.reached(1);
        recorder.tick(2, 2, 3, 90f, 80f, false, false);
        recorder.reached(1);
        recorder.hold(Material.SANDSTONE, 0);
        recorder.reached(2);
        GhostRun run = recorder.run();
        assertEquals(2, run.ticks());
        assertTrue(run.frame(0).has(GhostRun.SPRINTING));
        assertFalse(run.frame(0).has(GhostRun.SWING));
        assertTrue(run.frame(1).has(GhostRun.SWING) && run.frame(1).has(GhostRun.SNEAKING));
        assertFalse(run.frame(2).has(GhostRun.SWING));
        assertEquals(1.5, run.frame(1).x(), 1e-9);
        assertEquals(90f, run.frame(1).yaw(), 1.5f);
        assertEquals(80f, run.frame(1).pitch(), 1f);
        assertEquals(270f, run.frame(0).yaw(), 1.5f, "-90 is 270");
        assertEquals(3, run.events.size(), "wool once, a block, sandstone");
        assertEquals(1, run.blocksPlaced());
        assertEquals(1, run.events.get(1).tick);
        assertEquals(0, run.checkpoint(0));
        assertEquals(1, run.checkpoint(1), "the first time");
        assertEquals(2, run.checkpoint(2));
        assertEquals(-1, run.checkpoint(5));
        assertEquals(run.frame(2).x, run.frame(99).x, "the last frame after the end");
    }

    // --- The checks: a ghost is a real run --------------------------------------------------------

    private static GhostRun legit() {
        GhostRun run = GhostRun.house(SAKURA, 6.6);
        assertNull(run.problem(SAKURA));
        return run;
    }

    @Test
    void aRunWithAFallBackOnTheLastIslandIsLegit() {
        GhostRun run = legit();
        int c1 = run.checkpoint(1);
        GhostCourse.Island island = SAKURA.islands.get(1);
        Frame from = run.frame(c1);
        List<Frame> fall = new ArrayList<>();
        double x = from.x();
        double y = from.y();
        double z = from.z();
        double vy = 0;
        while (y > island.top - GhostCourse.FALL_BELOW) {
            z -= 0.25;
            if (z < island.minZ - 0.3) {
                vy = (vy - 0.08) * 0.98;
                y += vy;
            }
            fall.add(at(x, y, z, 0));
        }
        double[] spawn = SAKURA.spawnOf(1);
        fall.add(at(spawn[0], spawn[1], spawn[2], GhostRun.RESPAWN));
        GhostRun fell = inserted(run, c1, fall);
        assertNull(fell.problem(SAKURA));
        assertEquals(run.ticks() + fall.size(), fell.ticks());
    }

    @Test
    void aTeleportIsNoRun() {
        GhostRun run = legit();
        List<Frame> frames = new ArrayList<>(run.frames);
        int t = run.checkpoint(1) + 3;
        frames.set(t, moved(frames.get(t), 4, 0, 0, frames.get(t).flags));
        String problem = new GhostRun(frames, run.events, run.checkpoints).problem(SAKURA);
        assertNotNull(problem);
        assertTrue(problem.startsWith("a step of 4.") && problem.endsWith(" blocks at tick " + t), problem);
    }

    @Test
    void aSpeedHackIsNoRun() {
        GhostRun run = legit();
        GhostRun fast = compress(run, 2, run.checkpoint(1) - 2);
        assertTrue(fast.ticks() >= SAKURA.floorTicks(), "only the stretch is too fast");
        String problem = fast.problem(SAKURA);
        assertNotNull(problem);
        assertTrue(problem.startsWith("faster than a player"), problem);
    }

    @Test
    void aRunFasterThanTheCourseAllowsIsNoRun() {
        GhostRun run = legit();
        String problem = compress(run, 1, run.ticks() - 1).problem(SAKURA);
        assertNotNull(problem);
        assertTrue(problem.startsWith("faster than the course allows"), problem);
    }

    @Test
    void walkingOnTheVoidIsNoRun() {
        GhostRun run = GhostRun.house(SAKURA, 3.2);
        List<Event> events = new ArrayList<>();
        for (Event event : run.events) {
            if (!event.place) {
                events.add(event);
            }
        }
        String problem = new GhostRun(run.frames, events, run.checkpoints).problem(SAKURA);
        assertNotNull(problem);
        assertTrue(problem.startsWith("floating in the air"), problem);
    }

    @Test
    void risingOverAJumpIsNoRun() {
        GhostRun run = legit();
        List<Frame> frames = new ArrayList<>(run.frames);
        for (int t = 5; t <= 8; t++) {
            frames.set(t, moved(frames.get(t), 0, 2, 0, frames.get(t).flags));
        }
        String problem = new GhostRun(frames, run.events, run.checkpoints).problem(SAKURA);
        assertNotNull(problem);
        assertTrue(problem.startsWith("higher than a jump at tick 5"), problem);
    }

    @Test
    void aGateWithoutItsKnockIsNoRun() {
        GhostRun run = legit();
        int knock = -1;
        List<Frame> stripped = new ArrayList<>();
        for (int t = 0; t < run.frames.size(); t++) {
            Frame frame = run.frames.get(t);
            if (frame.has(GhostRun.KNOCKED)) {
                knock = t;
            }
            stripped.add(new Frame(frame.x, frame.y, frame.z, frame.yaw, frame.pitch, frame.flags & ~GhostRun.KNOCKED));
        }
        assertTrue(knock > 0);
        String problem = new GhostRun(stripped, run.events, run.checkpoints).problem(SAKURA);
        assertEquals("a gate crossed without its knock", problem);

        // knocked, and not moved by it: anti-knockback
        List<Frame> still = new ArrayList<>(run.frames);
        int before = still.get(knock - 1).z;
        for (int t = knock; t <= knock + GhostRun.KNOCK_TICKS + 2; t++) {
            Frame frame = still.get(t);
            still.set(t, new Frame(frame.x, frame.y, before, frame.yaw, frame.pitch, frame.flags));
        }
        problem = new GhostRun(still, run.events, run.checkpoints).problem(SAKURA);
        assertNotNull(problem);
        assertTrue(problem.startsWith("the knock of a gate did not move the racer at tick " + knock), problem);
    }

    @Test
    void theIslandsCountInOrderWhereTheyAre() {
        GhostRun run = legit();
        int[] skipped = run.checkpoints.clone();
        skipped[2] = skipped[1];
        assertEquals("island 2 not reached in order", new GhostRun(run.frames, run.events, skipped).problem(SAKURA));
        int[] elsewhere = run.checkpoints.clone();
        elsewhere[1] -= 15;
        assertEquals("island 1 not reached where it is", new GhostRun(run.frames, run.events, elsewhere).problem(SAKURA));
        int[] early = run.checkpoints.clone();
        early[early.length - 1] -= 1;
        assertNotNull(new GhostRun(run.frames, run.events, early).problem(SAKURA));
        assertEquals("the checkpoints of another course",
                new GhostRun(run.frames, run.events, java.util.Arrays.copyOf(run.checkpoints, 3)).problem(SAKURA));
        List<Frame> frames = new ArrayList<>(run.frames);
        frames.set(0, moved(frames.get(0), 0, 10, 0, 0));
        assertEquals("not started on the start island", new GhostRun(frames, run.events, run.checkpoints).problem(SAKURA));
        GhostRun other = GhostRun.house(GhostCourse.of("frost"), 6.6);
        assertNotNull(other.problem(SAKURA), "the run of another course");
    }

    @Test
    void blocksGoWithinReachAndInTheLane() {
        GhostRun run = legit();
        List<Event> far = new ArrayList<>();
        int changed = -1;
        for (Event event : run.events) {
            if (event.place && changed < 0) {
                changed = event.tick;
                far.add(new Event(event.tick, true, event.x, event.y - 8, event.z, event.type, event.data));
            } else {
                far.add(event);
            }
        }
        String problem = new GhostRun(run.frames, far, run.checkpoints).problem(SAKURA);
        assertEquals("a block placed out of reach at tick " + changed, problem);

        GhostCourse.Island start = SAKURA.start();
        List<Event> out = new ArrayList<>(run.events);
        out.add(new Event(3, true, start.minX - 3, start.top, start.centreZ(), Material.WOOL, 0));
        problem = new GhostRun(run.frames, sorted(out), run.checkpoints).problem(SAKURA);
        assertEquals("a block placed out of the lane at tick 3", problem);
    }

    @Test
    void aRespawnIsOnTheLastIslandReached() {
        GhostRun run = legit();
        List<Frame> frames = new ArrayList<>(run.frames);
        int t = run.checkpoint(2) + 10;
        frames.set(t, new Frame(frames.get(t).x, frames.get(t).y, frames.get(t).z, 0, 0, GhostRun.RESPAWN));
        String problem = new GhostRun(frames, run.events, run.checkpoints).problem(SAKURA);
        assertEquals("a respawn away from the last island at tick " + t, problem);
    }

    @Test
    void aRunTooShortOrTooLongIsNoRun() {
        List<Frame> one = new ArrayList<>();
        one.add(at(0, 1, 0, 0));
        assertNotNull(new GhostRun(one, new ArrayList<Event>(), new int[] {0, 0}).problem(SAKURA));
        List<Frame> many = new ArrayList<>();
        for (int t = 0; t <= GhostRun.MAX_TICKS + 1; t++) {
            many.add(at(0, 1, 0, 0));
        }
        assertTrue(new GhostRun(many, new ArrayList<Event>(), new int[SAKURA.islands.size()]).problem(SAKURA).startsWith("a run of"));
    }
}
