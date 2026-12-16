package gg.rago.bedwars;

/**
 * The chain between two teammates of Chained ({@link ChainedGame}), without a server: where the two
 * ends are, how they move, and what the chain adds to their motion this tick. No push value of its own:
 * every speed it gives comes from the players' own motion or from the vanilla leash of 1.8.
 *
 * <p>The vanilla leash (net.minecraft.server.v1_8_R3.EntityCreature, read in the server jar of
 * PandaSpigot 1.8.8): past {@value #LEASH_FROM} blocks from its holder, a leashed mob gets, each tick,
 * {@code dir * |dir| * }{@value #LEASH_PULL} on each axis towards the holder (dir: the unit vector to
 * the holder); past {@value #LEASH_SNAP} blocks the leash breaks. Abel's chain is 6 blocks too
 * (chained.corde-blocs).
 *
 * <p>Each tick a taut link (its two ends farther apart than its length):
 * <ol>
 * <li>{@link #stop}: loses the speed at which its ends move apart, as a chain that does not stretch:
 * shared between the two (each keeps the mean of their speeds along the chain, the momentum of two
 * bodies of the same weight: the one who falls gives half of their fall to the other, and is slowed by
 * as much), or all on the free end when the other is an anchor (it moves along the chain at the
 * anchor's own speed: an anchor who walks back reels the other in);</li>
 * <li>{@link #pull}: pulls its ends back together as the vanilla leash does, shared the same way, never
 * faster than it takes to get back to its length in one tick (no throw past it).</li>
 * </ol>
 * A free player standing on the ground whose partner hangs below them is pulled as by a chain over an
 * edge: along the ground towards the partner, with what the chain gives them (else the ground would
 * hold a partner forever, as only an anchor may). A link stretched more than the leash stretches before
 * it breaks ({@value #STRETCH} blocks) does not yank: it is tied again at that length and shortens as
 * the ends come closer, down to the length of the chain ({@link #length}): after a respawn, a teleport,
 * a lag. Main thread or tests.
 */
final class Tether {

    /** The vanilla leash pulls past this many blocks (EntityCreature, 1.8.8). */
    static final double LEASH_FROM = 6.0;
    /** The vanilla leash's pull, each tick, on each axis: {@code dir * |dir| * LEASH_PULL} (EntityCreature, 1.8.8). */
    static final double LEASH_PULL = 0.4;
    /** The vanilla leash breaks past this many blocks (EntityCreature, 1.8.8). */
    static final double LEASH_SNAP = 10.0;
    /** How far past its length a link may be before it is tied again where its ends are: the vanilla leash's stretch. */
    static final double STRETCH = LEASH_SNAP - LEASH_FROM;
    /** A link is taut when its ends are within this many blocks of its length (the grip, the drawing). */
    static final double TAUT = 0.5;
    /** Less than this added to a speed (blocks a tick, squared) is nothing: no packet. */
    static final double NOTHING = 1e-6;
    /** An end this far under the other (in blocks) hangs from it. */
    static final double UNDER = 0.5;

    private Tether() {
    }

    /** An end of a link this tick: a player, where they are and how they move. */
    static final class End {
        /** The feet, in blocks. */
        final double x;
        final double y;
        final double z;
        /** The speed the player moved at, measured from their last places, in blocks a tick. */
        final double vx;
        final double vy;
        final double vz;
        /** Sneaking on a block, with grip left: the chain does not move them. */
        final boolean anchored;
        /** On the ground. */
        final boolean grounded;
        /** What the chain adds to their speed this tick, in blocks a tick. */
        double dx;
        double dy;
        double dz;

        End(double x, double y, double z, double vx, double vy, double vz, boolean anchored, boolean grounded) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            this.anchored = anchored;
            this.grounded = grounded || anchored;
        }

        /** True if the chain changed their speed this tick. */
        boolean moved() {
            return dx * dx + dy * dy + dz * dz > NOTHING;
        }

        /** Their speed with what the chain adds: what the server sends them. */
        double[] velocity() {
            return new double[] {vx + dx, vy + dy, vz + dz};
        }

        /** True if this end is in the air: neither on the ground nor anchored. */
        boolean aloft() {
            return !grounded;
        }

        private void add(double x, double y, double z) {
            dx += x;
            dy += y;
            dz += z;
        }
    }

    /** How far apart two ends are. */
    static double distance(End a, End b) {
        double x = b.x - a.x;
        double y = b.y - a.y;
        double z = b.z - a.z;
        return Math.sqrt(x * x + y * y + z * z);
    }

    /**
     * The length of a link this tick, from its length the tick before and how far apart its ends are
     * now: tied again where they are when they went more than {@value #STRETCH} blocks past it (a
     * respawn, a teleport, a lag), else as short as they came, never shorter than the chain (rope).
     */
    static double length(double before, double distance, double rope) {
        if (distance > before + STRETCH) {
            return distance;
        }
        return Math.max(rope, Math.min(before, distance));
    }

    /** The share of a taut link's pull that goes to this end: none for an anchor held against a free end, all for a free end held by one, else half. */
    static double share(End self, End other) {
        if (self.anchored && !other.anchored) {
            return 0;
        }
        if (other.anchored && !self.anchored) {
            return 1;
        }
        return 0.5;
    }

    /** True if a link between these two is taut and holds b in the air from an anchor a: what costs a's grip. */
    static boolean holds(End a, End b, double length) {
        return a.anchored && !b.anchored && b.aloft() && distance(a, b) >= length - TAUT;
    }

    /**
     * The link between a and b, of this length, pulled tight if they are farther apart (see the
     * class): {@link #stop} then {@link #pull}. True if the link was taut.
     */
    static boolean hold(End a, End b, double length, double pull) {
        boolean taut = stop(a, b, length);
        if (taut) {
            pull(a, b, length, pull);
        }
        return taut;
    }

    /**
     * Step 1 of a taut link: what its ends move apart at, taken off their speeds (shared, or all on
     * the free end), on top of what other links of the same chain added this tick (a chain of three
     * runs it twice over its links). True if the link was taut.
     */
    static boolean stop(End a, End b, double length) {
        double d = distance(a, b);
        if (d <= length || d == 0) {
            return false;
        }
        double ux = (b.x - a.x) / d;
        double uy = (b.y - a.y) / d;
        double uz = (b.z - a.z) / d;
        double apart = apart(a, b, ux, uy, uz);
        if (apart > 0) {
            give(a, b, share(a, b) * apart, ux, uy, uz);
            give(b, a, -share(b, a) * apart, ux, uy, uz);
        }
        return true;
    }

    /**
     * Step 2 of a taut link, once a tick: the vanilla leash's pull back together, shared as step 1,
     * no more than it takes to be back at its length in this tick.
     */
    static void pull(End a, End b, double length, double pull) {
        pull(a, b, length, pull, 1);
    }

    /**
     * The same, no faster than it takes to be back at its length in this many ticks: the server
     * speaks to a player once per round trip (see {@link ChainedGame}), and the speed it sends lasts
     * until the next time, so it closes the gap over the whole round trip, not in its first tick.
     */
    static void pull(End a, End b, double length, double pull, int ticks) {
        double d = distance(a, b);
        if (d <= length || d == 0) {
            return;
        }
        double ux = (b.x - a.x) / d;
        double uy = (b.y - a.y) / d;
        double uz = (b.z - a.z) / d;
        double px = ux * Math.abs(ux) * pull;
        double py = uy * Math.abs(uy) * pull;
        double pz = uz * Math.abs(uz) * pull;
        double gain = px * ux + py * uy + pz * uz;
        double room = Math.max(0, (d - length) / Math.max(1, ticks) + apart(a, b, ux, uy, uz));
        double scale = gain <= room || gain <= 0 ? 1 : room / gain;
        double wa = share(a, b) * scale;
        double wb = share(b, a) * scale;
        give(a, b, wa * px, wa * py, wa * pz);
        give(b, a, -wb * px, -wb * py, -wb * pz);
    }

    /** How fast the two ends move apart along the chain (u: the unit vector from a to b), with what the chain added. */
    private static double apart(End a, End b, double ux, double uy, double uz) {
        return ((b.vx + b.dx) - (a.vx + a.dx)) * ux + ((b.vy + b.dy) - (a.vy + a.dy)) * uy
                + ((b.vz + b.dz) - (a.vz + a.dz)) * uz;
    }

    private static void give(End self, End other, double amount, double ux, double uy, double uz) {
        give(self, other, amount * ux, amount * uy, amount * uz);
    }

    /**
     * Adds this speed to an end; a free end on the ground whose other end hangs under it gets it along
     * the ground towards the other, as much of it (a chain over an edge).
     */
    private static void give(End self, End other, double x, double y, double z) {
        if (self.grounded && !self.anchored && other.aloft() && other.y < self.y - UNDER) {
            double hx = other.x - self.x;
            double hz = other.z - self.z;
            double flat = Math.sqrt(hx * hx + hz * hz);
            double amount = Math.sqrt(x * x + y * y + z * z);
            if (flat < 1e-9) {
                // straight down: the ground holds them
                return;
            }
            self.add(amount * hx / flat, 0, amount * hz / flat);
            return;
        }
        self.add(x, y, z);
    }

    /**
     * The grip of an anchor after a tick, in ticks: loads, the partners it holds in the air (each
     * takes a tick of grip); none: it comes back by refill a tick, up to most.
     */
    static double grip(double grip, int loads, double most, double refill) {
        if (loads > 0) {
            return Math.max(0, grip - loads);
        }
        return Math.min(most, grip + refill);
    }
}
