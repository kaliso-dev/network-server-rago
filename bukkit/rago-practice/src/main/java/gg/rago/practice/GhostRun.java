package gg.rago.practice;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import org.bukkit.Material;

/**
 * A run of a course of Ghost Ranked, tick by tick, as the server saw it (Abel's list of new modes,
 * item 5): where the racer was each tick (in the coordinates of the racer's lane, see
 * {@link GhostCourse}), where they looked, crouched or sprinting, the swings, the falls (back on an
 * island) and the knocks of the gates; the item in their hand and each block they placed; the tick
 * each island was first reached. Played back, it is the ghost another player races. Without Bukkit
 * (but its materials), for the tests. Immutable.
 *
 * <p>Kept as a short text ({@link #encode}): deltas of 1/{@value #UNIT} of a block, deflated, in
 * Base64. {@link #problem} says why a run is no legit run (a ghost must be a real one).
 */
final class GhostRun {

    /** The format of {@link #encode}. */
    static final int FORMAT = 1;
    /** Positions are kept in 1/32 of a block. */
    static final int UNIT = 32;
    /** The longest run kept: five minutes. */
    static final int MAX_TICKS = 20 * 60 * 5;

    /** The flags of a tick. */
    static final int SNEAKING = 1;
    static final int SPRINTING = 2;
    static final int SWING = 4;
    /** Fallen, the racer is back on the last island reached this tick (a teleport). */
    static final int RESPAWN = 8;
    /** A gate knocked the racer outward this tick. */
    static final int KNOCKED = 16;

    // --- The checks of a legit run (see problem) ------------------------------------------------

    /** The longest step in one tick, across: more is a teleport (a lag spike that big is no run either). */
    static final double MAX_STEP = 3.0;
    /** The ticks of the window of the speed check. */
    static final int WINDOW = 20;
    /**
     * The most blocks across in {@value #WINDOW} ticks: a sprint jump goes about 7.1, sprinting about
     * 5.6; some room for a lag spike that comes back in one go.
     */
    static final double MAX_WINDOW = 9.5;
    /** What a knock of a gate adds to the window (the throw of Course Maker's hit, about 2.5 blocks). */
    static final double KNOCK_ALLOWANCE = 3.0;
    /** Off the ground (no block within this under the feet) this long, the racer must be coming down. */
    static final double GROUND_BELOW = 1.5;
    static final int AIR_TICKS = 22;
    /** ... at least this much under where they left the ground. */
    static final double AIR_DROP = 1.0;
    /** Off the ground, never higher than this over where they left it (a jump: 1.25). */
    static final double AIR_RISE = 1.4;
    /**
     * After a knock, the racer must have gone this far outward within {@value #KNOCK_TICKS} ticks (a
     * second: the knock reaches a client of a high ping late).
     */
    static final double KNOCK_MOVE = 0.5;
    static final int KNOCK_TICKS = 20;
    /** The farthest a block is placed from the eyes (the reach of a 1.8 player is 4.5, with lag). */
    static final double MAX_REACH = 6.0;
    /** A respawn puts the racer this close to the spawn of the last island reached. */
    static final double RESPAWN_NEAR = 1.0;
    static final double EYES = 1.62;

    /** One tick of the run. */
    static final class Frame {
        final int x;
        final int y;
        final int z;
        /** The yaw and the pitch, on a byte each. */
        final int yaw;
        final int pitch;
        final int flags;

        Frame(int x, int y, int z, int yaw, int pitch, int flags) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw & 0xFF;
            this.pitch = pitch & 0xFF;
            this.flags = flags;
        }

        double x() {
            return x / (double) UNIT;
        }

        double y() {
            return y / (double) UNIT;
        }

        double z() {
            return z / (double) UNIT;
        }

        float yaw() {
            return yaw * 360f / 256f;
        }

        float pitch() {
            return pitch * 180f / 255f - 90f;
        }

        boolean has(int flag) {
            return (flags & flag) != 0;
        }
    }

    /** What happened at a tick: an item in hand, or a block placed (lane coordinates of the block). */
    static final class Event {
        final int tick;
        final boolean place;
        final int x;
        final int y;
        final int z;
        final Material type;
        final int data;

        Event(int tick, boolean place, int x, int y, int z, Material type, int data) {
            this.tick = tick;
            this.place = place;
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            this.data = data;
        }
    }

    final List<Frame> frames;
    final List<Event> events;
    /** The tick each island was first reached, in the order of the course: the start at 0, the finish last. */
    final int[] checkpoints;

    GhostRun(List<Frame> frames, List<Event> events, int[] checkpoints) {
        this.frames = Collections.unmodifiableList(new ArrayList<>(frames));
        this.events = Collections.unmodifiableList(new ArrayList<>(events));
        this.checkpoints = checkpoints.clone();
    }

    /** The ticks from the start to the finish (the last frame). */
    int ticks() {
        return frames.size() - 1;
    }

    /** The frame of this tick (the last one after the end). */
    Frame frame(int tick) {
        return frames.get(Math.max(0, Math.min(frames.size() - 1, tick)));
    }

    /** The blocks placed during the run. */
    int blocksPlaced() {
        int placed = 0;
        for (Event event : events) {
            if (event.place) {
                placed++;
            }
        }
        return placed;
    }

    /** The tick this island was first reached, or -1. */
    int checkpoint(int island) {
        return island >= 0 && island < checkpoints.length ? checkpoints[island] : -1;
    }

    // --- Recording ------------------------------------------------------------------------------

    static int units(double value) {
        return (int) Math.round(value * UNIT);
    }

    static int yawByte(float yaw) {
        float turned = ((yaw % 360f) + 360f) % 360f;
        return Math.round(turned * 256f / 360f) & 0xFF;
    }

    static int pitchByte(float pitch) {
        float clamped = Math.max(-90f, Math.min(90f, pitch));
        return Math.round((clamped + 90f) * 255f / 180f);
    }

    /** A run being recorded, tick by tick. Not thread-safe. */
    static final class Recorder {
        private final List<Frame> frames = new ArrayList<>();
        private final List<Event> events = new ArrayList<>();
        private final int[] checkpoints;
        private int pendingFlags;
        private Material held = Material.AIR;
        private int heldData;

        Recorder(int islands) {
            checkpoints = new int[islands];
            java.util.Arrays.fill(checkpoints, -1);
            checkpoints[0] = 0;
        }

        /** The next tick (the first is tick 0, at the start): where the racer is, lane coordinates. */
        void tick(double x, double y, double z, float yaw, float pitch, boolean sneaking, boolean sprinting) {
            int flags = pendingFlags | (sneaking ? SNEAKING : 0) | (sprinting ? SPRINTING : 0);
            pendingFlags = 0;
            frames.add(new Frame(units(x), units(y), units(z), yawByte(yaw), pitchByte(pitch), flags));
        }

        /** The tick of the next frame. */
        int now() {
            return frames.size();
        }

        /** A flag for the next frame (a swing, a respawn, a knock). */
        void flag(int flag) {
            pendingFlags |= flag;
        }

        /** The item in hand now (recorded when it changes). */
        @SuppressWarnings("deprecation") // the data of a 1.8 item
        void hold(Material type, int data) {
            Material now = type == null ? Material.AIR : type;
            if (now == held && data == heldData) {
                return;
            }
            held = now;
            heldData = data;
            events.add(new Event(Math.max(0, frames.size() - 1), false, 0, 0, 0, now, data));
        }

        /** A block placed, lane coordinates, at the tick of the last frame. */
        void placed(int x, int y, int z, Material type, int data) {
            events.add(new Event(Math.max(0, frames.size() - 1), true, x, y, z, type, data));
        }

        /** The island of this index was reached, at the tick of the last frame (once: the first time). */
        void reached(int island) {
            if (island > 0 && island < checkpoints.length && checkpoints[island] < 0) {
                checkpoints[island] = Math.max(0, frames.size() - 1);
            }
        }

        /** The run so far (the finish: its last frame). */
        GhostRun run() {
            return new GhostRun(frames, events, checkpoints);
        }
    }

    // --- Is it a legit run? ---------------------------------------------------------------------

    /**
     * Why this run is no legit run of the course, or null when it is one: it starts on the start
     * island and ends on the finish, reaches each island in order, is no faster than the course
     * allows ({@link GhostCourse#floorTicks}); no step is a teleport (but the falls, back on the
     * island they reached last), the speed over each second is that of a player; off the ground,
     * nobody rises over a jump or floats (no fly); each gate knocked the racer outward (no anti
     * knockback); each block placed within reach. A ghost must be a real run.
     */
    String problem(GhostCourse course) {
        int ticks = ticks();
        if (ticks < 1 || ticks > MAX_TICKS) {
            return "a run of " + ticks + " ticks";
        }
        if (checkpoints.length != course.islands.size()) {
            return "the checkpoints of another course";
        }
        if (ticks < course.floorTicks()) {
            return "faster than the course allows (" + ticks + " ticks, " + course.floorTicks() + " at least)";
        }
        Frame first = frames.get(0);
        if (!course.start().holds(first.x(), first.y(), first.z())) {
            return "not started on the start island";
        }
        Frame last = frames.get(ticks);
        if (!course.finished(last.x(), last.y(), last.z())) {
            return "not finished on the finish island";
        }
        for (int i = 1; i < checkpoints.length; i++) {
            if (checkpoints[i] <= checkpoints[i - 1] || checkpoints[i] > ticks) {
                return "island " + i + " not reached in order";
            }
            Frame at = frames.get(checkpoints[i]);
            if (!course.islands.get(i).holds(at.x(), at.y(), at.z())) {
                return "island " + i + " not reached where it is";
            }
        }
        if (checkpoints[checkpoints.length - 1] != ticks) {
            return "the finish is not its last tick";
        }
        Set<Long> solid = new HashSet<>();
        for (GhostCourse.Piece piece : course.pieces) {
            solid.add(key(piece.x, piece.y, piece.z));
        }
        int knocks = 0;
        double[] steps = new double[ticks + 1];
        boolean[] knockWindow = new boolean[ticks + 1];
        int nextEvent = 0;
        int island = 0;
        // off the ground: since when, from which height
        int airSince = -1;
        double airFrom = 0;
        for (int t = 0; t <= ticks; t++) {
            // the blocks placed up to this tick hold the racer from now on
            while (nextEvent < events.size() && events.get(nextEvent).tick <= t) {
                Event event = events.get(nextEvent++);
                if (event.tick < 0 || event.tick > ticks) {
                    return "an event out of the run";
                }
                if (!event.place) {
                    continue;
                }
                Frame by = frames.get(event.tick);
                double dx = event.x + 0.5 - by.x();
                double dy = event.y + 0.5 - (by.y() + EYES);
                double dz = event.z + 0.5 - by.z();
                if (dx * dx + dy * dy + dz * dz > MAX_REACH * MAX_REACH) {
                    return "a block placed out of reach at tick " + event.tick;
                }
                if (!course.mayBuild(event.x, event.y, event.z)) {
                    return "a block placed out of the lane at tick " + event.tick;
                }
                solid.add(key(event.x, event.y, event.z));
            }
            while (island + 1 < checkpoints.length && checkpoints[island + 1] <= t) {
                island++;
            }
            Frame now = frames.get(t);
            if (t == 0) {
                continue;
            }
            Frame before = frames.get(t - 1);
            if (now.has(RESPAWN)) {
                double[] spawn = course.spawnOf(island);
                if (Math.abs(now.x() - spawn[0]) > RESPAWN_NEAR || Math.abs(now.y() - spawn[1]) > RESPAWN_NEAR
                        || Math.abs(now.z() - spawn[2]) > RESPAWN_NEAR) {
                    return "a respawn away from the last island at tick " + t;
                }
                airSince = -1;
                continue;
            }
            double across = Math.hypot(now.x() - before.x(), now.z() - before.z());
            if (across > MAX_STEP) {
                return "a step of " + String.format(java.util.Locale.ROOT, "%.1f", across) + " blocks at tick " + t;
            }
            steps[t] = across;
            if (now.has(KNOCKED)) {
                knocks++;
                for (int k = t; k <= Math.min(ticks, t + WINDOW); k++) {
                    knockWindow[k] = true;
                }
                String knock = knocked(t);
                if (knock != null) {
                    return knock;
                }
            }
            double window = 0;
            for (int k = Math.max(1, t - WINDOW + 1); k <= t; k++) {
                window += steps[k];
            }
            if (window > MAX_WINDOW + (knockWindow[t] ? KNOCK_ALLOWANCE : 0)) {
                return "faster than a player at tick " + t + " (" + String.format(java.util.Locale.ROOT, "%.1f", window)
                        + " blocks in a second)";
            }
            if (grounded(solid, now)) {
                airSince = -1;
                continue;
            }
            if (airSince < 0) {
                airSince = t;
                airFrom = before.y();
            }
            if (now.y() > airFrom + AIR_RISE) {
                return "higher than a jump at tick " + t;
            }
            if (t - airSince >= AIR_TICKS && now.y() > airFrom - AIR_DROP) {
                return "floating in the air at tick " + t;
            }
        }
        if (knocks < course.gates.size()) {
            return "a gate crossed without its knock";
        }
        return null;
    }

    /** Why the knock of this tick did not move the racer outward (-z), or null. */
    private String knocked(int tick) {
        double from = frames.get(tick - 1).z();
        for (int k = tick; k <= Math.min(ticks(), tick + KNOCK_TICKS); k++) {
            Frame frame = frames.get(k);
            if (k > tick && frame.has(RESPAWN)) {
                return null;
            }
            if (from - frame.z() >= KNOCK_MOVE) {
                return null;
            }
        }
        return "the knock of a gate did not move the racer at tick " + tick;
    }

    /** True if a block is under these feet, within {@link #GROUND_BELOW}, the width of a player across. */
    private static boolean grounded(Set<Long> solid, Frame frame) {
        double x = frame.x();
        double y = frame.y();
        double z = frame.z();
        int top = (int) Math.floor(y - 0.01);
        int bottom = (int) Math.floor(y - GROUND_BELOW);
        for (double dx = -0.3; dx <= 0.31; dx += 0.6) {
            for (double dz = -0.3; dz <= 0.31; dz += 0.6) {
                int bx = (int) Math.floor(x + dx);
                int bz = (int) Math.floor(z + dz);
                for (int by = bottom; by <= top; by++) {
                    if (solid.contains(key(bx, by, bz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 4096) << 32) | ((long) (y + 2048) << 16) | (z + 32768);
    }

    // --- The ghost of the server ----------------------------------------------------------------

    /**
     * A run of the server along the route of the course at this speed (blocks a second across): it
     * walks the islands and the planks, places a block under its feet over each block of void,
     * looking back as a bridger does, and at each gate is knocked outward, clutches on a block and
     * comes back. The ghost when no player's run is near the racer's ELO.
     */
    @SuppressWarnings("deprecation") // the 1.8 ids of the blocks
    static GhostRun house(GhostCourse course, double blocksPerSecond) {
        double perTick = Math.max(0.5, blocksPerSecond) / 20.0;
        Recorder recorder = new Recorder(course.islands.size());
        Set<Long> laid = new HashSet<>();
        Set<Long> solid = new HashSet<>();
        for (GhostCourse.Piece piece : course.pieces) {
            solid.add(key(piece.x, piece.y, piece.z));
        }
        List<GhostCourse.Step> route = course.route;
        GhostCourse.Step start = route.get(0);
        recorder.tick(start.x, start.y, start.z, -90f, 10f, false, false);
        recorder.hold(Material.WOOL, 0);
        double x = start.x;
        double y = start.y;
        double z = start.z;
        int island = 0;
        List<GhostCourse.Gate> gates = new ArrayList<>(course.gates);
        int finish = course.islands.size() - 1;
        route:
        for (int i = 1; i < route.size(); i++) {
            GhostCourse.Step to = route.get(i);
            double fromX = x;
            double fromY = y;
            double fromZ = z;
            double length = Math.hypot(to.x - fromX, to.z - fromZ);
            int count = Math.max(1, (int) Math.ceil(length / perTick));
            for (int n = 1; n <= count; n++) {
                double f = n / (double) count;
                double nx = fromX + (to.x - fromX) * f;
                double nz = fromZ + (to.z - fromZ) * f;
                // up a rise as a bridger goes: a block higher at a time
                double ny = to.bridged ? fromY + Math.floor((to.y - fromY) * f + 0.5) : fromY + (to.y - fromY) * f;
                if (to.y < fromY && !to.bridged) {
                    ny = fromY + (to.y - fromY) * f;
                }
                for (int g = 0; g < gates.size(); g++) {
                    GhostCourse.Gate gate = gates.get(g);
                    if (gate.crossed(x, nx)) {
                        gates.remove(g--);
                        clutch(recorder, solid, gate, nx, ny, nz);
                    }
                }
                boolean bridging = to.bridged;
                if (bridging) {
                    int bx = (int) Math.floor(nx);
                    int by = (int) Math.floor(ny) - 1;
                    int bz = (int) Math.floor(nz);
                    long under = key(bx, by, bz);
                    if (!solid.contains(under) && laid.add(under)) {
                        solid.add(under);
                        recorder.tick(nx, ny, nz, 90f, 78f, false, false);
                        recorder.flag(SWING);
                        recorder.placed(bx, by, bz, Material.WOOL, 0);
                        x = nx;
                        y = ny;
                        z = nz;
                        island = reach(recorder, course, island, x, y, z);
                        if (island == finish) {
                            break route;
                        }
                        continue;
                    }
                }
                recorder.tick(nx, ny, nz, bridging ? 90f : -90f, bridging ? 78f : 10f, false, !bridging);
                x = nx;
                y = ny;
                z = nz;
                island = reach(recorder, course, island, x, y, z);
                if (island == finish) {
                    break route;
                }
            }
        }
        return recorder.run();
    }

    /** The next island, reached by the ghost of the server standing here. */
    private static int reach(Recorder recorder, GhostCourse course, int island, double x, double y, double z) {
        int next = island + 1;
        if (next < course.islands.size() && course.islands.get(next).holds(x, y, z)) {
            recorder.reached(next);
            return next;
        }
        return island;
    }

    /**
     * The ghost of the server at a gate: knocked outward, a little over the plank, it places a block
     * beside the plank and lands on it, then steps back onto the plank where it was.
     */
    private static void clutch(Recorder recorder, Set<Long> solid, GhostCourse.Gate gate, double x, double y, double z) {
        double outward = z - 0.9;
        recorder.flag(KNOCKED);
        recorder.tick(x, y + 0.36, z - 0.42, -90f, 30f, false, false);
        recorder.tick(x, y + 0.6, z - 0.72, 0f, 80f, false, false);
        recorder.flag(SWING);
        recorder.tick(x, y + 0.3, outward, 0f, 85f, true, false);
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(outward);
        recorder.placed(bx, gate.y, bz, Material.WOOL, 0);
        solid.add(key(bx, gate.y, bz));
        recorder.tick(x, y, outward, 0f, 85f, true, false);
        for (int n = 1; n <= 6; n++) {
            recorder.tick(x, y, outward + (z - outward) * n / 6.0, -90f, 20f, n < 3, false);
        }
    }

    // --- The text kept --------------------------------------------------------------------------

    /** The run as a short text (deflated, Base64). */
    @SuppressWarnings("deprecation") // the 1.8 ids of the items and blocks
    String encode() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        varint(out, FORMAT);
        varint(out, frames.size());
        varint(out, checkpoints.length);
        for (int checkpoint : checkpoints) {
            varint(out, checkpoint + 1);
        }
        Frame before = null;
        for (Frame frame : frames) {
            varint(out, zigzag(before == null ? frame.x : frame.x - before.x));
            varint(out, zigzag(before == null ? frame.y : frame.y - before.y));
            varint(out, zigzag(before == null ? frame.z : frame.z - before.z));
            out.write(frame.yaw);
            out.write(frame.pitch);
            varint(out, frame.flags);
            before = frame;
        }
        varint(out, events.size());
        int tick = 0;
        for (Event event : events) {
            varint(out, event.tick - tick);
            tick = event.tick;
            out.write(event.place ? 1 : 0);
            if (event.place) {
                varint(out, zigzag(event.x));
                varint(out, zigzag(event.y));
                varint(out, zigzag(event.z));
            }
            varint(out, event.type.getId());
            varint(out, event.data);
        }
        return Base64.getEncoder().encodeToString(deflate(out.toByteArray()));
    }

    /** A run from its text; IllegalArgumentException if it is no run. */
    @SuppressWarnings("deprecation") // the 1.8 ids of the items and blocks
    static GhostRun decode(String text) {
        byte[] bytes;
        try {
            bytes = inflate(Base64.getDecoder().decode(text));
        } catch (IllegalArgumentException | DataFormatException e) {
            throw new IllegalArgumentException("not a run: " + e.getMessage(), e);
        }
        int[] at = {0};
        int format = readVarint(bytes, at);
        if (format != FORMAT) {
            throw new IllegalArgumentException("a run of format " + format);
        }
        int count = readVarint(bytes, at);
        if (count < 1 || count > MAX_TICKS + 1) {
            throw new IllegalArgumentException("a run of " + count + " frames");
        }
        int islands = readVarint(bytes, at);
        if (islands < 2 || islands > 64) {
            throw new IllegalArgumentException("a run of " + islands + " islands");
        }
        int[] checkpoints = new int[islands];
        for (int i = 0; i < islands; i++) {
            checkpoints[i] = readVarint(bytes, at) - 1;
        }
        List<Frame> frames = new ArrayList<>(count);
        int x = 0;
        int y = 0;
        int z = 0;
        for (int i = 0; i < count; i++) {
            x += unzigzag(readVarint(bytes, at));
            y += unzigzag(readVarint(bytes, at));
            z += unzigzag(readVarint(bytes, at));
            int yaw = readByte(bytes, at);
            int pitch = readByte(bytes, at);
            int flags = readVarint(bytes, at);
            frames.add(new Frame(x, y, z, yaw, pitch, flags));
        }
        int eventCount = readVarint(bytes, at);
        if (eventCount < 0 || eventCount > 100_000) {
            throw new IllegalArgumentException("a run of " + eventCount + " events");
        }
        List<Event> events = new ArrayList<>(eventCount);
        int tick = 0;
        for (int i = 0; i < eventCount; i++) {
            tick += readVarint(bytes, at);
            boolean place = readByte(bytes, at) == 1;
            int ex = place ? unzigzag(readVarint(bytes, at)) : 0;
            int ey = place ? unzigzag(readVarint(bytes, at)) : 0;
            int ez = place ? unzigzag(readVarint(bytes, at)) : 0;
            Material type = Material.getMaterial(readVarint(bytes, at));
            int data = readVarint(bytes, at);
            events.add(new Event(tick, place, ex, ey, ez, type == null ? Material.AIR : type, data));
        }
        if (at[0] != bytes.length) {
            throw new IllegalArgumentException("a run with bytes left over");
        }
        return new GhostRun(frames, events, checkpoints);
    }

    private static byte[] deflate(byte[] bytes) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        deflater.setInput(bytes);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        while (!deflater.finished()) {
            out.write(buffer, 0, deflater.deflate(buffer));
        }
        deflater.end();
        return out.toByteArray();
    }

    private static byte[] inflate(byte[] bytes) throws DataFormatException {
        Inflater inflater = new Inflater();
        inflater.setInput(bytes);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        try {
            while (!inflater.finished()) {
                int read = inflater.inflate(buffer);
                if (read == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new DataFormatException("cut short");
                }
                out.write(buffer, 0, read);
                if (out.size() > 4_000_000) {
                    throw new DataFormatException("too long");
                }
            }
        } finally {
            inflater.end();
        }
        return out.toByteArray();
    }

    private static void varint(ByteArrayOutputStream out, int value) {
        int left = value;
        while ((left & ~0x7F) != 0) {
            out.write((left & 0x7F) | 0x80);
            left >>>= 7;
        }
        out.write(left);
    }

    private static int readVarint(byte[] bytes, int[] at) {
        int value = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            int b = readByte(bytes, at);
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalArgumentException("a number too long");
    }

    private static int readByte(byte[] bytes, int[] at) {
        if (at[0] >= bytes.length) {
            throw new IllegalArgumentException("cut short");
        }
        return bytes[at[0]++] & 0xFF;
    }

    private static int zigzag(int value) {
        return (value << 1) ^ (value >> 31);
    }

    private static int unzigzag(int value) {
        return (value >>> 1) ^ -(value & 1);
    }
}
