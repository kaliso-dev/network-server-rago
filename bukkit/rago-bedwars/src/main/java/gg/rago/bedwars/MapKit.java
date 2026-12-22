package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

/**
 * Tools to make maps in the style of Hypixel and Minemen (Abel, 21/12: « Améliore toutes les maps,
 * crée des maps de fou en t'inspirant de Minemen et Hypixel »), for the maps the plugin makes: islands
 * with a deep underside of layered soil and rock tapering to a tip, rather than a slab over the void;
 * floors textured with a few blocks mixed by weight, rather than one; and the decor of a theme (trees,
 * bushes, boulders, lamps, plants), kept off the ways players fight on.
 *
 * <p>Each build is the same: the noise is a hash of the place and a seed, never a {@code Random}. No
 * Bukkit here but {@link Material}, so that the tests read the plans without a server.
 */
final class MapKit {

    /** The data of a few blocks of 1.8. */
    static final int OAK = 0;
    static final int SPRUCE = 1;
    static final int BIRCH = 2;
    static final int JUNGLE = 3;
    static final int ACACIA = 4;
    static final int DARK_OAK = 5;
    /** Leaves that never decay (the bit of the leaves a player placed). */
    static final int NO_DECAY = 4;
    /** Logs lying along x, along z (a log standing up has neither bit). */
    static final int LOG_X = 4;
    static final int LOG_Z = 8;

    private MapKit() {
    }

    // --- Where a map writes ----------------------------------------------------------------------------

    /** Where a map writes its blocks: a plan as it is, or both sides of a map turned half a turn. */
    interface Canvas {
        void set(int x, int y, int z, Material material, int data);

        CtfMaps.Piece at(int x, int y, int z);
    }

    static Canvas of(final CtfMaps.Plan plan) {
        return new Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                plan.set(x, y, z, material, data);
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return plan.at(x, y, z);
            }
        };
    }

    /** Each block written at (x, z) and at (-x, z): the two sides mirrored across x 0 (the maps of Capture the Flag). */
    static Canvas mirror(final CtfMaps.Plan plan) {
        return new Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                plan.set(x, y, z, material, data);
                plan.set(-x, y, z, material, data);
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return plan.at(x, y, z);
            }
        };
    }

    /**
     * Each block written at (x, z), (-x, z), (x, -z) and (-x, -z): mirrored across both axes, so the same
     * turned half a turn too (Tower Fast, whose lanes are the same each side of z 0).
     */
    static Canvas mirrors(final CtfMaps.Plan plan) {
        return new Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                plan.set(x, y, z, material, data);
                plan.set(-x, y, z, material, data);
                plan.set(x, y, -z, material, data);
                plan.set(-x, y, -z, material, data);
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return plan.at(x, y, z);
            }
        };
    }

    /** Each block written on one side, and on the other side turned half a turn round the middle block. */
    static Canvas of(final HalfTurn map) {
        return new Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                map.set(x, y, z, material, data);
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return map.plan.at(x, y, z);
            }
        };
    }

    static void fill(Canvas c, int x1, int y1, int z1, int x2, int y2, int z2, Material material, int data) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    c.set(x, y, z, material, data);
                }
            }
        }
    }

    static boolean empty(Canvas c, int x, int y, int z) {
        return c.at(x, y, z) == null;
    }

    // --- Noise -------------------------------------------------------------------------------------------

    /** A number from 0 to 2^31 - 1 for this place and seed, always the same. */
    static int hash(int x, int y, int z, long seed) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0x632BE59BD9B4E019L + y * 0x85157AF5L + z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 32;
        return (int) (h >>> 33);
    }

    /** A number in [0, 1) for this place and seed. */
    static double unit(int x, int y, int z, long seed) {
        return hash(x, y, z, seed) / 2147483648.0;
    }

    /** Smooth noise in [0, 1) over the plane, changing over about this many blocks. */
    static double noise(double x, double z, double cell, long seed) {
        double fx = x / cell;
        double fz = z / cell;
        int ix = (int) Math.floor(fx);
        int iz = (int) Math.floor(fz);
        double tx = smooth(fx - ix);
        double tz = smooth(fz - iz);
        double a = unit(ix, 0, iz, seed);
        double b = unit(ix + 1, 0, iz, seed);
        double c = unit(ix, 0, iz + 1, seed);
        double d = unit(ix + 1, 0, iz + 1, seed);
        return lerp(lerp(a, b, tx), lerp(c, d, tx), tz);
    }

    /** Two octaves of {@link #noise}: big shapes with a little roughness on them. */
    static double rough(double x, double z, double cell, long seed) {
        return noise(x, z, cell, seed) * 0.7 + noise(x, z, cell / 2.5, seed + 1) * 0.3;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    // --- Palettes ----------------------------------------------------------------------------------------

    /**
     * Blocks mixed by weight (the texture of a floor, a wall, the underside of an island), each place
     * taking the same one at each build.
     */
    static final class Palette {
        private final List<Material> materials = new ArrayList<>();
        private final List<Integer> data = new ArrayList<>();
        private final List<Integer> weights = new ArrayList<>();
        private int total;

        static Palette of(Material material, int data) {
            return new Palette().and(material, data, 1);
        }

        static Palette of(Material material, int data, int weight) {
            return new Palette().and(material, data, weight);
        }

        Palette and(Material material, int data, int weight) {
            materials.add(material);
            this.data.add(data);
            weights.add(weight);
            total += weight;
            return this;
        }

        private int pick(int x, int y, int z, long seed) {
            if (materials.size() == 1) {
                return 0;
            }
            int roll = hash(x, y, z, seed) % total;
            for (int i = 0; i < weights.size(); i++) {
                roll -= weights.get(i);
                if (roll < 0) {
                    return i;
                }
            }
            return materials.size() - 1;
        }

        void put(Canvas c, int x, int y, int z, long seed) {
            int i = pick(x, y, z, seed);
            c.set(x, y, z, materials.get(i), data.get(i));
        }

        /** Every block this palette may put. */
        List<Material> materials() {
            return materials;
        }
    }

    // --- Shapes ------------------------------------------------------------------------------------------

    /** A footprint on the plane: how far each column is inside it, in blocks from its edge (0 or less: outside). */
    interface Shape {
        double inside(int x, int z);

        /** The box the shape is in: min x, min z, max x, max z. */
        int[] box();
    }

    /** An ellipse round (cx, cz), its edge moved in or out by up to {@code wobble} blocks by the noise. */
    static Shape ellipse(final int cx, final int cz, final double rx, final double rz, final double wobble, final long seed) {
        return new Shape() {
            @Override
            public double inside(int x, int z) {
                double u = (x - cx) / rx;
                double v = (z - cz) / rz;
                double edge = (1 - Math.sqrt(u * u + v * v)) * Math.min(rx, rz);
                return wobble == 0 ? edge + 0.5 : edge + 0.5 + wobble * (noise(x, z, 3.5, seed) * 2 - 1);
            }

            @Override
            public int[] box() {
                int w = (int) Math.ceil(wobble) + 1;
                return new int[] {(int) Math.floor(cx - rx) - w, (int) Math.floor(cz - rz) - w, (int) Math.ceil(cx + rx) + w,
                    (int) Math.ceil(cz + rz) + w};
            }
        };
    }

    /** A rectangle from (x1, z1) to (x2, z2), its corners cut round by {@code corner} blocks. */
    static Shape rect(final int x1, final int z1, final int x2, final int z2, final double corner) {
        final int ax = Math.min(x1, x2);
        final int bx = Math.max(x1, x2);
        final int az = Math.min(z1, z2);
        final int bz = Math.max(z1, z2);
        return new Shape() {
            @Override
            public double inside(int x, int z) {
                double dx = Math.min(x - ax, bx - x);
                double dz = Math.min(z - az, bz - z);
                if (dx < 0 || dz < 0) {
                    return Math.min(dx, dz);
                }
                if (corner > 0 && dx < corner && dz < corner) {
                    double ox = corner - dx;
                    double oz = corner - dz;
                    return corner - Math.sqrt(ox * ox + oz * oz) + 1;
                }
                return Math.min(dx, dz) + 1;
            }

            @Override
            public int[] box() {
                return new int[] {ax, az, bx, bz};
            }
        };
    }

    /** Which columns a footprint of a map covers (a shape drawn by its own rule). */
    interface Footprint {
        boolean on(int x, int z);
    }

    /**
     * The shape of a footprint in this box (min x, min z, max x, max z): each column of it as far inside
     * as the nearest column off it (an edge column 1, as {@link #rect}), up to {@code reach} blocks.
     */
    static Shape footprint(final int[] box, final int reach, final Footprint footprint) {
        final java.util.Map<Long, Double> known = new java.util.HashMap<>();
        return new Shape() {
            @Override
            public double inside(int x, int z) {
                if (!footprint.on(x, z)) {
                    return -1;
                }
                long key = ((long) x << 32) ^ (z & 0xffffffffL);
                Double cached = known.get(key);
                if (cached != null) {
                    return cached;
                }
                double nearest = reach;
                for (int dx = -reach; dx <= reach; dx++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (d < nearest && !footprint.on(x + dx, z + dz)) {
                            nearest = d;
                        }
                    }
                }
                known.put(key, nearest);
                return nearest;
            }

            @Override
            public int[] box() {
                return box.clone();
            }
        };
    }

    /** Where either shape is. */
    static Shape union(final Shape a, final Shape b) {
        return new Shape() {
            @Override
            public double inside(int x, int z) {
                return Math.max(a.inside(x, z), b.inside(x, z));
            }

            @Override
            public int[] box() {
                int[] p = a.box();
                int[] q = b.box();
                return new int[] {Math.min(p[0], q[0]), Math.min(p[1], q[1]), Math.max(p[2], q[2]), Math.max(p[3], q[3])};
            }
        };
    }

    // --- Islands -----------------------------------------------------------------------------------------

    /**
     * An island over the void: its floor at a height over the columns of a shape (the top palette, the
     * edge palette on its rim), and under it each column going down as far as it is inside the shape
     * times the slope, give or take the noise: soil first, then rock, and the lowest block of each deep
     * column from the tip palette; here and there a column hangs lower (the drips under Hypixel's
     * islands).
     */
    static final class Island {
        Palette top;
        Palette edge;
        Palette soil;
        Palette rock;
        Palette tip;
        int soilDepth = 2;
        int depth = 14;
        double slope = 1.5;
        double roughness = 1.6;
        double drips = 0.07;
        long seed;

        Island(long seed) {
            this.seed = seed;
        }

        Island top(Palette top) {
            this.top = top;
            return this;
        }

        Island edge(Palette edge) {
            this.edge = edge;
            return this;
        }

        Island soil(Palette soil, int depth) {
            this.soil = soil;
            this.soilDepth = depth;
            return this;
        }

        Island rock(Palette rock) {
            this.rock = rock;
            return this;
        }

        Island tip(Palette tip) {
            this.tip = tip;
            return this;
        }

        Island depth(int depth, double slope) {
            this.depth = depth;
            this.slope = slope;
            return this;
        }

        /**
         * A smooth cone: no drips and less roughness, for the rock under a flat, square piece (a base, a
         * keep), where drips and a rough rim show as stilts.
         */
        Island smooth() {
            this.drips = 0;
            this.roughness = 1.0;
            return this;
        }

        /** Rock in layers by height, the same across the islands (the stripes of a canyon), in place of the rock palette. */
        Island strata(Palette... bands) {
            this.bands = bands;
            return this;
        }

        Palette[] bands;

        /** How deep the column (x, z) goes under the floor, the floor counted (0: not on the island). */
        int column(Shape shape, int x, int z) {
            double in = shape.inside(x, z);
            if (in <= 0) {
                return 0;
            }
            double d = 1 + in * slope + roughness * (rough(x, z, 4.0, seed + 7) * 2 - 1);
            if (in > 1.5 && unit(x, 3, z, seed + 11) < drips) {
                d += 2 + hash(x, 5, z, seed + 13) % 4;
            }
            return Math.max(1, Math.min(depth, (int) Math.round(d)));
        }

        /** Builds the island with its floor at this height. */
        void build(Canvas c, Shape shape, int floor) {
            int[] box = shape.box();
            for (int x = box[0]; x <= box[2]; x++) {
                for (int z = box[1]; z <= box[3]; z++) {
                    int d = column(shape, x, z);
                    if (d == 0) {
                        continue;
                    }
                    boolean rim = shape.inside(x + 1, z) <= 0 || shape.inside(x - 1, z) <= 0 || shape.inside(x, z + 1) <= 0
                            || shape.inside(x, z - 1) <= 0;
                    (rim && edge != null ? edge : top).put(c, x, floor, z, seed);
                    for (int k = 1; k < d; k++) {
                        Palette deep = bands == null ? rock : bands[Math.floorMod(floor - k, bands.length)];
                        Palette layer = k <= soilDepth && soil != null ? soil : deep;
                        if (k == d - 1 && d >= 4 && tip != null) {
                            layer = tip;
                        }
                        layer.put(c, x, floor - k, z, seed + k);
                    }
                }
            }
        }
    }

    // --- Decor -------------------------------------------------------------------------------------------

    /**
     * A broadleaf tree: a trunk of {@code height} blocks from (x, y, z) up, a round canopy at its top
     * (leaves that never decay), about this share of it blossoms (null: none).
     */
    static void tree(Canvas c, int x, int y, int z, int height, double radius, Material log, int logData, Material leaves,
            int leafData, Palette blossom, double bloom, long seed) {
        int top = y + height - 1;
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -r; dy <= r; dy++) {
                    double ry = radius * 0.72;
                    double dist = (dx * dx + dz * dz) / (radius * radius) + (dy - 0.6) * (dy - 0.6) / (ry * ry);
                    double wobble = unit(x + dx, top + dy, z + dz, seed) * 0.35;
                    if (dist > 1.0 - wobble + 0.15 || top + dy < y + 1) {
                        continue;
                    }
                    if (!empty(c, x + dx, top + dy, z + dz)) {
                        continue;
                    }
                    if (blossom != null && unit(x + dx, top + dy, z + dz, seed + 3) < bloom) {
                        blossom.put(c, x + dx, top + dy, z + dz, seed + 5);
                    } else {
                        c.set(x + dx, top + dy, z + dz, leaves, leafData | NO_DECAY);
                    }
                }
            }
        }
        for (int h = 0; h < height; h++) {
            c.set(x, y + h, z, log, logData);
        }
    }

    /**
     * A spruce: a trunk of {@code height} blocks from (x, y, z) up, bare at its foot, and rings of
     * leaves round it, a wide one and a narrow one in turn, wider down to three blocks out, to a point
     * over its top; snow on the point when asked.
     */
    static void spruce(Canvas c, int x, int y, int z, int height, boolean snowy, long seed) {
        int top = y + height - 1;
        for (int h = 2; h < height; h++) {
            int ring = spruceRing(top - (y + h));
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    int far = dx * dx + dz * dz;
                    if ((dx == 0 && dz == 0) || far > ring * ring + (ring > 1 ? 1 : 0)) {
                        continue;
                    }
                    if (far >= ring * ring && ring > 1 && unit(x + dx, y + h, z + dz, seed) < 0.3) {
                        continue;
                    }
                    if (empty(c, x + dx, y + h, z + dz)) {
                        c.set(x + dx, y + h, z + dz, Material.LEAVES, SPRUCE | NO_DECAY);
                    }
                }
            }
        }
        c.set(x, top + 1, z, Material.LEAVES, SPRUCE | NO_DECAY);
        if (snowy) {
            c.set(x, top + 2, z, Material.SNOW, 0);
        }
        for (int h = 0; h < height; h++) {
            c.set(x, y + h, z, Material.LOG, SPRUCE);
        }
    }

    /** How far out the ring of a spruce goes this many blocks under the top of its trunk. */
    static int spruceRing(int fromTop) {
        if (fromTop < 4) {
            return fromTop % 2 == 0 ? 1 : 2;
        }
        return fromTop % 2 == 0 ? 3 : 2;
    }

    /** A bush: a small mound of leaves on the floor. */
    static void bush(Canvas c, int x, int y, int z, double radius, Material leaves, int leafData, long seed) {
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = 0; dy <= r; dy++) {
                    double dist = (dx * dx + dz * dz) / (radius * radius) + dy * dy / (radius * radius * 0.5);
                    if (dist <= 1.0 - unit(x + dx, y + dy, z + dz, seed) * 0.3 && empty(c, x + dx, y + dy, z + dz)) {
                        c.set(x + dx, y + dy, z + dz, leaves, leafData | NO_DECAY);
                    }
                }
            }
        }
    }

    /** A boulder: a lump of rock, its middle at (x, y, z), half under the floor. */
    static void boulder(Canvas c, int x, int y, int z, double rx, double ry, double rz, Palette rock, long seed) {
        int ax = (int) Math.ceil(rx);
        int ay = (int) Math.ceil(ry);
        int az = (int) Math.ceil(rz);
        for (int dx = -ax; dx <= ax; dx++) {
            for (int dy = -ay; dy <= ay; dy++) {
                for (int dz = -az; dz <= az; dz++) {
                    double dist = dx * dx / (rx * rx) + dy * dy / (ry * ry) + dz * dz / (rz * rz);
                    if (dist <= 1.0 - unit(x + dx, y + dy, z + dz, seed) * 0.25) {
                        rock.put(c, x + dx, y + dy, z + dz, seed);
                    }
                }
            }
        }
    }

    /**
     * A spike: a column from (x, y, z) up, {@code radius} blocks round at its foot narrowing to a point
     * at {@code height} blocks, each height from the band of that height (ice: one band; a rock of a
     * canyon: its layers).
     */
    static void spike(Canvas c, int x, int y, int z, int height, double radius, long seed, Palette... bands) {
        int r = (int) Math.ceil(radius);
        for (int h = 0; h < height; h++) {
            double at = radius * (1.0 - (double) h / height);
            Palette band = bands[Math.floorMod(y + h, bands.length)];
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    boolean middle = dx == 0 && dz == 0;
                    if (middle || dx * dx + dz * dz <= at * at - unit(x + dx, y + h, z + dz, seed) * 0.6) {
                        band.put(c, x + dx, y + h, z + dz, seed);
                    }
                }
            }
        }
    }

    /** A lamp: a post of {@code height} blocks from (x, y, z) up, a light on top. */
    static void lamp(Canvas c, int x, int y, int z, int height, Material post, int postData, Material light, int lightData) {
        for (int h = 0; h < height; h++) {
            c.set(x, y + h, z, post, postData);
        }
        c.set(x, y + height, z, light, lightData);
    }

    /** The plants that grow on grass: tall grass, ferns, and the flowers of 1.8 (no red ones: red is a team). */
    static final Palette MEADOW = Palette.of(Material.LONG_GRASS, 1, 10).and(Material.LONG_GRASS, 2, 3)
            .and(Material.YELLOW_FLOWER, 0, 2).and(Material.RED_ROSE, 3, 2).and(Material.RED_ROSE, 8, 2)
            .and(Material.RED_ROSE, 2, 1).and(Material.RED_ROSE, 6, 1).and(Material.RED_ROSE, 7, 1);

    /**
     * Plants on the ground of a shape at this height (the floor under it: grass, unless other blocks
     * are named), on about this share of the free places, except where {@code keepClear} says players
     * walk.
     */
    static void plants(Canvas c, Shape shape, int y, double share, Palette plants, Area keepClear, long seed,
            Material... ground) {
        List<Material> on = ground.length == 0 ? java.util.Collections.singletonList(Material.GRASS)
                : java.util.Arrays.asList(ground);
        int[] box = shape.box();
        for (int x = box[0]; x <= box[2]; x++) {
            for (int z = box[1]; z <= box[3]; z++) {
                if (shape.inside(x, z) <= 1 || (keepClear != null && keepClear.in(x, z))) {
                    continue;
                }
                CtfMaps.Piece under = c.at(x, y - 1, z);
                if (under == null || !on.contains(under.material) || !empty(c, x, y, z)) {
                    continue;
                }
                if (unit(x, y, z, seed) < share) {
                    plants.put(c, x, y, z, seed + 1);
                }
            }
        }
    }

    /** Columns of the plane (the ways players walk, kept clear of decor). */
    interface Area {
        boolean in(int x, int z);
    }
}
