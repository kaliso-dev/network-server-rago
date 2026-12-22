package gg.rago.bedwars;

/**
 * The rails of Rail Rush as the cart follows them, without the server (tested alone): the shape of a
 * rail is its data in 1.8, 0 to 9 ({@link #ends}). Two rails are joined when an end of each points at
 * the other at the same height, as in vanilla: a slope goes up one block towards its high end. The
 * cart rolls from the middle of a rail to the middle of the next, never across a corner: a curve
 * turns it in its middle.
 */
final class RailRushTrack {

    /** The rails of a world: the shape of the rail at a place, or -1 when there is none. */
    interface Rails {
        int shape(int x, int y, int z);
    }

    /** The place of a block. */
    static final class Spot {
        final int x;
        final int y;
        final int z;

        Spot(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Spot)) {
                return false;
            }
            Spot spot = (Spot) other;
            return x == spot.x && y == spot.y && z == spot.z;
        }

        @Override
        public int hashCode() {
            return (x * 31 + y) * 31 + z;
        }

        @Override
        public String toString() {
            return x + " " + y + " " + z;
        }
    }

    /**
     * The two ends of each shape: {dx, dy, dz}, dy 1 for the high end of a slope. North is -z, east
     * +x. 0 north-south, 1 east-west, 2 up to the east, 3 up to the west, 4 up to the north, 5 up to
     * the south, 6 south-east, 7 south-west, 8 north-west, 9 north-east.
     */
    private static final int[][][] ENDS = {
        {{0, 0, -1}, {0, 0, 1}},
        {{1, 0, 0}, {-1, 0, 0}},
        {{1, 1, 0}, {-1, 0, 0}},
        {{-1, 1, 0}, {1, 0, 0}},
        {{0, 1, -1}, {0, 0, 1}},
        {{0, 1, 1}, {0, 0, -1}},
        {{0, 0, 1}, {1, 0, 0}},
        {{0, 0, 1}, {-1, 0, 0}},
        {{0, 0, -1}, {-1, 0, 0}},
        {{0, 0, -1}, {1, 0, 0}},
    };

    private RailRushTrack() {
    }

    /** The two ends of a rail of this shape, or null for a shape that is not one. */
    static int[][] ends(int shape) {
        return shape >= 0 && shape < ENDS.length ? ENDS[shape] : null;
    }

    /** True if the rails at a and b are joined: an end of each points at the other, at the same height. */
    static boolean joined(Rails rails, Spot a, Spot b) {
        int[][] fromA = ends(rails.shape(a.x, a.y, a.z));
        int[][] fromB = ends(rails.shape(b.x, b.y, b.z));
        if (fromA == null || fromB == null) {
            return false;
        }
        for (int[] endA : fromA) {
            if (a.x + endA[0] != b.x || a.z + endA[2] != b.z) {
                continue;
            }
            for (int[] endB : fromB) {
                if (b.x + endB[0] == a.x && b.z + endB[2] == a.z && a.y + endA[1] == b.y + endB[1]) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The rail after the one at {@code at} for a cart that came from {@code from}: the one joined to
     * its other end, or null while there is none (the track stops there). When neither end points
     * back to {@code from} (the rail turned since, or the cart has just started), the end the cart
     * goes on by is the one towards {@code heading} along x (1 east, -1 west), else the first joined.
     */
    static Spot next(Rails rails, Spot at, Spot from, int heading) {
        int[][] ends = ends(rails.shape(at.x, at.y, at.z));
        if (ends == null) {
            return null;
        }
        int back = -1;
        for (int i = 0; i < ends.length; i++) {
            if (from != null && at.x + ends[i][0] == from.x && at.z + ends[i][2] == from.z) {
                back = i;
            }
        }
        if (back >= 0) {
            return beyond(rails, at, ends[1 - back]);
        }
        int first = ends[0][0] * heading >= ends[1][0] * heading ? 0 : 1;
        Spot ahead = beyond(rails, at, ends[first]);
        return ahead != null ? ahead : beyond(rails, at, ends[1 - first]);
    }

    /** The rail joined to the one at {@code at} by this end of it, or null: level with that end, or one under. */
    private static Spot beyond(Rails rails, Spot at, int[] end) {
        for (int dy = end[1]; dy >= end[1] - 1; dy--) {
            Spot spot = new Spot(at.x + end[0], at.y + dy, at.z + end[2]);
            if (joined(rails, at, spot)) {
                return spot;
            }
        }
        return null;
    }

    /**
     * Where the cart is when it went this far (0 to 1) from the middle of the rail at a to the middle
     * of the one at b (b null: it stands in the middle of a): {x, y, z}, y on the top of the rail it
     * is over, the slope's height there.
     */
    static double[] position(Rails rails, Spot a, Spot b, double progress) {
        double x = a.x + 0.5;
        double z = a.z + 0.5;
        Spot over = a;
        if (b != null) {
            x += (b.x - a.x) * progress;
            z += (b.z - a.z) * progress;
            over = progress < 0.5 ? a : b;
        }
        return new double[] {x, height(rails.shape(over.x, over.y, over.z), over.y, x - over.x, z - over.z), z};
    }

    /** The height of the top of a rail of this shape in the block at height y, at (fx, fz) across it (0 to 1). */
    static double height(int shape, int y, double fx, double fz) {
        double across = Math.max(0, Math.min(1, fx));
        double along = Math.max(0, Math.min(1, fz));
        switch (shape) {
            case 2:
                return y + across;
            case 3:
                return y + 1 - across;
            case 4:
                return y + 1 - along;
            case 5:
                return y + along;
            default:
                return y;
        }
    }
}
