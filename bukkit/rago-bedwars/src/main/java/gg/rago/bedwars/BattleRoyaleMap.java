package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;

/**
 * The map of the Battle Royale (Abel, 12/12: « a toi de créé une map »; 13/12: « la map beaucoup plus
 * grande, avec des régions etc. »): the Rago Atlas, an original map made by the plugin the first time a
 * mode plays it, for 4 to 16 players. Nine regions over the void, each its own ground, relief, buildings
 * and loot, their ground at {@link #FLOOR}:
 *
 * <ul>
 *   <li><b>the Citadel</b>, in the middle: its walls, four towers and a spire with the best chest at its
 *       top, right under the platform of the wait; a bridge from each gate to the islet in front of it;</li>
 *   <li>around it ({@link #RING} out on the axes, {@link #DIAGONAL} on each axis on the diagonals):
 *       <b>Frostpeak</b> (north: a snowy mountain, an ice cave under its peak, a frozen lake),
 *       <b>Emberforge</b> (a volcano and its crater of lava, a forge, spikes of obsidian),
 *       <b>Willowmere</b> (east: ponds, willows, huts on stilts, a mill on a hill), <b>the Amber
 *       Dunes</b> (a pyramid, an oasis, ruins), <b>Old Harbor</b> (south: a quay, warehouses, a
 *       lighthouse, a ship at anchor), <b>Thornwood</b> (a forest, a giant tree with a tree house and
 *       rope bridges), <b>Quarry Hollow</b> (west: an open pit in steps, a crane, a mine) and
 *       <b>Skyreach Gardens</b> (a garden, and islets floating up to a temple);</li>
 *   <li>islets between them as stepping stones; over two of the outer ones, a shrine in the sky that a
 *       Wind Boost straight up reaches.</li>
 * </ul>
 *
 * <p>The game puts the loot chests: {@link #CHESTS} (tier 1) in the buildings and on the islets, the
 * diamonds of the map (tier 2) in the best places of each region, its emeralds (tier 3) on the spire,
 * the temple and the two shrines. The zone closes toward one of the {@link #MIDDLES} (one a region,
 * open to the sky), where the supply drops fall; a glider about to miss the land is put down on the
 * nearest of the {@link #LANDINGS}. The platform of the wait hangs {@value #SKY_ABOVE} blocks over the
 * build limit, over the Citadel, sixteen spawns around its middle (a colour each). Made with a fixed
 * seed: the same map each time. The design is a starting value, to confirm with Abel.
 */
final class BattleRoyaleMap {

    static final String WORLD = "RagoAtlas";
    /** The points of the map kept besides those of Bed Wars (apparitions: in its bedwars.yml). */
    static final String CHESTS = "Chests";
    static final String MIDDLES = "Middles";
    static final String LANDINGS = "Landings";
    /** The ground of the regions: players stand one block over it. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /** The eight regions around the Citadel: their middles this far out on the axes, this far on each axis on the diagonals. */
    static final int RING = 140;
    static final int DIAGONAL = 100;
    /**
     * The islets: on the axes at INNER (a bridge from the Citadel) and at OUTPOST, on the diagonals at
     * STEP and STEP_FAR on each axis, and between the regions at OUTER from the middle.
     */
    static final int INNER = 62;
    static final int OUTPOST = 90;
    static final int STEP = 40;
    static final int STEP_FAR = 66;
    static final int OUTER = 150;
    /** The shrines in the sky: their floor this high over the islets under them (a Wind Boost straight up rises about 15). */
    static final int SHRINE_ABOVE = 14;
    /** The top of the spire of the Citadel, its chest one higher. */
    static final int SPIRE_TOP = FLOOR + 38;
    /** No block over this height (the anti-tower)... */
    static final int BUILD_LIMIT = FLOOR + 48;
    /** ...and the void kills under this one. */
    static final int VOID_Y = FLOOR - 40;
    /** The floor of the platform of the wait, this high over the build limit... */
    static final int SKY_ABOVE = 48;
    static final int SKY = BUILD_LIMIT + SKY_ABOVE;
    /** ...its spawns on a ring of this radius around its middle. */
    static final int SKY_RING = 5;
    static final int SPECTATORS_ABOVE = 12;
    /** The seed of the Design of any map (kept: Bed Hunt's map is made with it too)... */
    private static final long SEED = 1212L;
    /** ...and that of the Atlas (the day of Abel's word for it): the same map each time it is made. */
    private static final long ATLAS_SEED = 1312L;
    /** How fast the body of an island thins toward its edge: the higher, the more pointed under it. */
    private static final double TAPER = 1.4;
    /** The flowers of the grass (poppy, azure bluet, red tulip, white tulip, oxeye daisy). */
    private static final int[] FLOWERS = {0, 3, 4, 6, 8};
    /** The four ways along the axes, and the four diagonals. */
    private static final int[][] AXES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    private static final int[][] DIAGONALS = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};

    // Frostpeak: its peak from the middle of the region, how high and how wide
    private static final int PEAK_X = -8;
    private static final int PEAK_Z = -4;
    private static final int PEAK = 24;
    private static final double PEAK_RADIUS = 20;
    // Emberforge: its volcano
    private static final int VOLCANO_X = 6;
    private static final int VOLCANO_Z = -6;
    private static final int VOLCANO = 22;
    private static final double VOLCANO_RADIUS = 17;
    private static final double CRATER = 4;
    private static final int CRATER_DEPTH = 3;
    // Thornwood: its giant tree and the floor of the tree house
    private static final int GIANT_X = -2;
    private static final int GIANT_Z = -4;
    private static final int TREE_HOUSE = FLOOR + 14;
    // Quarry Hollow: its pit (four steps of three down) and the hill of its mine
    private static final int PIT_X = 4;
    private static final int PIT_Z = -4;
    private static final double PIT_RADIUS = 13;
    private static final int PIT_STEPS = 4;
    private static final int PIT_STEP = 3;
    private static final int MINE_X = -16;
    private static final int MINE_Z = 8;
    // Willowmere: the hill of its mill
    private static final int MILL_X = 16;
    private static final int MILL_Z = -12;

    /** The ground of an island: its top and what is under it. */
    enum Ground {
        GRASS, SAND, SNOW, STONE, EMBER
    }

    /** The regions of the map, by the middle of their land: the sidebar names where a player is. */
    enum Region {
        CITADEL("The Citadel", 0, 0),
        FROSTPEAK("Frostpeak", 0, -RING),
        EMBERFORGE("Emberforge", DIAGONAL, -DIAGONAL),
        WILLOWMERE("Willowmere", RING, 0),
        AMBER_DUNES("Amber Dunes", DIAGONAL, DIAGONAL),
        OLD_HARBOR("Old Harbor", 0, RING),
        THORNWOOD("Thornwood", -DIAGONAL, DIAGONAL),
        QUARRY_HOLLOW("Quarry Hollow", -RING, 0),
        SKYREACH_GARDENS("Skyreach Gardens", -DIAGONAL, -DIAGONAL);

        final String title;
        final int x;
        final int z;

        Region(String title, int x, int z) {
            this.title = title;
            this.x = x;
            this.z = z;
        }
    }

    /** The height of a region's land over its ground at (dx, dz) from its middle, t its part of the way to the edge (0 to 1). */
    interface Relief {
        double height(int dx, int dz, double t);
    }

    private static final Relief FLAT = (dx, dz, t) -> 0;

    /** Something put on the ground of a region at (x, z), the top block there at ground. */
    private interface Planter {
        void plant(int x, int ground, int z);
    }

    /** The look of a house: its walls, corners, roof, floor and windows. */
    private static final class Style {
        final Material wall;
        final int wallData;
        final Material corner;
        final int cornerData;
        final Material roof;
        final int roofData;
        final Material floor;
        final int floorData;
        final Material window;

        Style(Material wall, int wallData, Material corner, int cornerData, Material roof, int roofData, Material floor,
                int floorData, Material window) {
            this.wall = wall;
            this.wallData = wallData;
            this.corner = corner;
            this.cornerData = cornerData;
            this.roof = roof;
            this.roofData = roofData;
            this.floor = floor;
            this.floorData = floorData;
            this.window = window;
        }
    }

    private static final Style STONE_HOUSE = new Style(Material.COBBLESTONE, 0, Material.LOG, 0, Material.WOOD, 1,
            Material.WOOD, 0, Material.THIN_GLASS);
    private static final Style SPRUCE_HOUSE = new Style(Material.WOOD, 1, Material.LOG, 1, Material.WOOD, 5,
            Material.WOOD, 1, Material.THIN_GLASS);
    private static final Style FORGE = new Style(Material.NETHER_BRICK, 0, Material.NETHER_BRICK, 0, Material.NETHER_BRICK, 0,
            Material.NETHER_BRICK, 0, Material.NETHER_FENCE);

    private BattleRoyaleMap() {
    }

    /** True for the map of the Battle Royale: only its modes play on it, from the platform in the sky. */
    static boolean isBattleRoyaleMap(String world) {
        return WORLD.equalsIgnoreCase(world);
    }

    /** The region nearest to (x, z): its name on the sidebar. */
    static Region region(double x, double z) {
        Region nearest = Region.CITADEL;
        double best = Double.MAX_VALUE;
        for (Region region : Region.values()) {
            double distance = (x - region.x) * (x - region.x) + (z - region.z) * (z - region.z);
            if (distance < best) {
                best = distance;
                nearest = region;
            }
        }
        return nearest;
    }

    /** The blocks of the map. */
    static CtfMaps.Plan plan() {
        return design().plan;
    }

    /**
     * The points of the map: sixteen teams (a colour each) waiting on the platform in the sky, their
     * bed point its middle; the chests, middles and landings of the regions.
     */
    static void layout(BedwarsMap map) {
        Design design = design();
        MapPoint platform = new MapPoint(0.5, SKY + 1, 0.5, 0f, 0f);
        TeamColor[] colours = TeamColor.values();
        for (int i = 0; i < colours.length; i++) {
            double angle = 2 * Math.PI * i / colours.length;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            BedwarsMap.Team team = map.team(colours[i]);
            // looking out, at the regions
            float yaw = (float) ((Math.toDegrees(Math.atan2(-dx, dz)) + 360) % 360);
            team.spawn = new MapPoint(Math.floor(0.5 + SKY_RING * dx) + 0.5, SKY + 1, Math.floor(0.5 + SKY_RING * dz) + 0.5,
                    Math.round(yaw), 0f);
            team.bed = platform;
            team.generator = platform;
            team.shop = platform;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.diamonds().addAll(design.diamonds);
        map.emeralds().clear();
        map.emeralds().addAll(design.emeralds);
        map.putSpawnChoice(CHESTS, design.chests);
        map.putSpawnChoice(MIDDLES, design.middles);
        map.putSpawnChoice(LANDINGS, design.landings);
        map.setSpectators(new MapPoint(0.5, SKY + SPECTATORS_ABOVE, 0.5, 0f, 90f));
        map.setBuildLimit(BUILD_LIMIT);
        map.setVoidY(VOID_Y);
        map.setEnabled(true);
    }

    /** The map: its blocks and its points, the same each time. */
    static Design design() {
        Design d = new Design();
        d.random.setSeed(ATLAS_SEED);
        citadel(d);
        frostpeak(d);
        emberforge(d);
        willowmere(d);
        amberDunes(d);
        oldHarbor(d);
        thornwood(d);
        quarryHollow(d);
        skyreachGardens(d);
        islets(d);
        // a bridge from each gate of the Citadel to the islet in front of it; the rest is to bridge
        for (int[] way : AXES) {
            bridge(d, 0, 0, way[0] * INNER, way[1] * INNER);
        }
        settle(d);
        decorate(d);
        return d;
    }

    /** The blocks of the map, its points, and the places kept free (chests, landings, middles). */
    static final class Design {
        final CtfMaps.Plan plan = new CtfMaps.Plan();
        final List<MapPoint> chests = new ArrayList<>();
        final List<MapPoint> diamonds = new ArrayList<>();
        final List<MapPoint> emeralds = new ArrayList<>();
        final List<MapPoint> middles = new ArrayList<>();
        final List<MapPoint> landings = new ArrayList<>();
        final Set<Long> reserved = new HashSet<>();
        final Random random = new Random(SEED);
        /** Circles {x, z, radius} where no tree grows: the places kept free and the buildings. */
        final List<int[]> open = new ArrayList<>();

        void set(int x, int y, int z, Material material, int data) {
            plan.set(x, y, z, material, data);
        }

        void set(int x, int y, int z, Material material) {
            plan.set(x, y, z, material, 0);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material material, int data) {
            plan.fill(x1, y1, z1, x2, y2, z2, material, data);
        }

        void clear(int x1, int y1, int z1, int x2, int y2, int z2) {
            plan.clear(x1, y1, z1, x2, y2, z2);
        }

        /** This block, only where there is none. */
        void add(int x, int y, int z, Material material, int data) {
            if (plan.at(x, y, z) == null) {
                plan.set(x, y, z, material, data);
            }
        }

        /** The top of the island at (x, z) becomes this, where there is an island. */
        void pave(int x, int z, Material material, int data) {
            if (plan.at(x, FLOOR, z) != null) {
                plan.set(x, FLOOR, z, material, data);
            }
        }

        /** A loot chest of this tier (1 to 3) on the block (x, y, z): the game puts it there. */
        void chest(int x, int y, int z, int tier) {
            clear(x, y, z, x, y, z);
            reserved.add(Instance.key(x, y, z));
            keepClear(x, z, 2);
            MapPoint point = new MapPoint(x + 0.5, y, z + 0.5, 0f, 0f);
            (tier == 1 ? chests : tier == 2 ? diamonds : emeralds).add(point);
        }

        /** A middle of the zone at (x, z), where a supply drop falls: on the ground, open to the sky. */
        void middle(int x, int z) {
            reserved.add(Instance.key(x, Y, z));
            keepClear(x, z, 4);
            middles.add(new MapPoint(x + 0.5, Y, z + 0.5, 0f, 0f));
        }

        /** A place where a glider is put down: the feet at (x, y, z). */
        void landing(int x, int y, int z) {
            reserved.add(Instance.key(x, y, z));
            reserved.add(Instance.key(x, y + 1, z));
            keepClear(x, z, 2);
            landings.add(new MapPoint(x + 0.5, y, z + 0.5, 0f, 0f));
        }

        /** No tree within radius of (x, z). */
        void keepClear(int x, int z, int radius) {
            open.add(new int[] {x, z, radius});
        }

        /** True if a tree may grow at (x, z): this far at least out of each circle kept free. */
        boolean clearOf(int x, int z, int margin) {
            for (int[] circle : open) {
                long dx = x - circle[0];
                long dz = z - circle[1];
                long reach = circle[2] + margin;
                if (dx * dx + dz * dz <= reach * reach) {
                    return false;
                }
            }
            return true;
        }
    }

    // --- Land ---------------------------------------------------------------------------------------

    /**
     * An island around (cx, cz): its top at top, its edge this far from its middle (wavier the rougher
     * it is), its body down to depth blocks under its middle and thinner toward its edge, a few tips
     * hanging under it.
     */
    static void island(Design d, int cx, int cz, int radius, int top, int depth, Ground ground, double rough) {
        land(d, cx, cz, radius, top, depth, ground, rough, FLAT);
    }

    /**
     * The land of a region around (cx, cz): an island of ground at base (as {@link #island}), raised or
     * dug by its relief (a pit keeps three blocks under its floor at least).
     */
    static void land(Design d, int cx, int cz, int radius, int base, int depth, Ground ground, double rough, Relief relief) {
        Random random = d.random;
        double p1 = random.nextDouble() * 2 * Math.PI;
        double p2 = random.nextDouble() * 2 * Math.PI;
        double p3 = random.nextDouble() * 2 * Math.PI;
        int reach = (int) Math.ceil(radius * (1 + rough)) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double angle = Math.atan2(dz, dx);
                double edge = radius * (1 + rough * (0.5 * Math.sin(2 * angle + p1) + 0.3 * Math.sin(3 * angle + p2)
                        + 0.2 * Math.sin(5 * angle + p3)));
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > edge) {
                    continue;
                }
                double t = distance / edge;
                int length = 1 + (int) Math.round((depth - 1) * Math.pow(1 - t * t, TAPER)) + random.nextInt(2);
                if (t < 0.7 && random.nextInt(12) == 0) {
                    length += 2 + random.nextInt(4);
                }
                int rise = (int) Math.round(relief.height(dx, dz, t));
                int top = base + rise;
                // two blocks at least: sand and gravel never stand on the void
                int bottom = Math.min(base - Math.max(2, length) + 1, top - (rise < 0 ? 3 : 1));
                column(d, cx + dx, cz + dz, top, top - bottom + 1, ground, rise);
            }
        }
    }

    /** A column of land, from its top down: the top of its ground, three blocks under it, then rock with a few ores. */
    private static void column(Design d, int x, int z, int top, int length, Ground ground, int rise) {
        Random random = d.random;
        for (int i = 0; i < length; i++) {
            int y = top - i;
            if (i == 0) {
                switch (ground) {
                    case SAND:
                        d.set(x, y, z, Material.SAND);
                        break;
                    case SNOW:
                        d.set(x, y, z, random.nextInt(8) == 0 ? Material.PACKED_ICE : Material.SNOW_BLOCK);
                        break;
                    case STONE:
                        int roll = random.nextInt(10);
                        d.set(x, y, z, roll < 5 ? Material.STONE : roll < 7 ? Material.COBBLESTONE : roll < 9 ? Material.GRAVEL
                                : Material.STONE, roll == 9 ? 5 : 0);
                        break;
                    case EMBER:
                        d.set(x, y, z, random.nextInt(12) == 0 ? Material.COAL_BLOCK : Material.NETHERRACK);
                        break;
                    default:
                        d.set(x, y, z, Material.GRASS);
                }
            } else if (i <= 3) {
                switch (ground) {
                    case SAND:
                        d.set(x, y, z, Material.SANDSTONE);
                        break;
                    case STONE:
                        d.set(x, y, z, Material.STONE);
                        break;
                    case SNOW:
                        d.set(x, y, z, rise >= 3 ? Material.STONE : Material.DIRT);
                        break;
                    case EMBER:
                        // the strata of the volcano: black, red and orange clay
                        d.set(x, y, z, Material.STAINED_CLAY, new int[] {15, 14, 1}[(y / 2) % 3]);
                        break;
                    default:
                        d.set(x, y, z, Material.DIRT);
                }
            } else {
                int roll = random.nextInt(200);
                if (ground == Ground.EMBER) {
                    d.set(x, y, z, roll < 100 ? Material.NETHERRACK : roll < 160 ? Material.STONE : roll < 185
                            ? Material.STAINED_CLAY : Material.COAL_ORE, roll >= 160 && roll < 185 ? 15 : 0);
                } else if (roll < 6) {
                    d.set(x, y, z, Material.COAL_ORE);
                } else if (roll < 9) {
                    d.set(x, y, z, Material.IRON_ORE);
                } else if (roll < 10) {
                    d.set(x, y, z, Material.GOLD_ORE);
                } else if (roll < 40) {
                    d.set(x, y, z, Material.STONE, 5);
                } else if (roll < 55) {
                    d.set(x, y, z, Material.COBBLESTONE);
                } else {
                    d.set(x, y, z, Material.STONE);
                }
            }
        }
    }

    /** An islet: a small island at the ground of the regions, wavy. */
    private static void islet(Design d, int x, int z, int radius, Ground ground) {
        island(d, x, z, radius, FLOOR, radius + 3, ground, 0.2);
    }

    /** A hill of this height around (hx, hz) (from the middle of its region), flat on its top, this wide. */
    private static double hill(int dx, int dz, int hx, int hz, double radius, double height) {
        double distance = Math.hypot(dx - hx, dz - hz);
        return distance >= radius ? 0 : Math.min(height, height * 1.8 * (1 - distance / radius));
    }

    /** 0 within r of one of these points {x, z, r} (from the middle of the region), 1 from 5 blocks further, smooth between. */
    private static double flatness(int dx, int dz, int[][] flats) {
        double flatness = 1;
        for (int[] flat : flats) {
            double distance = Math.hypot(dx - flat[0], dz - flat[1]);
            flatness = Math.min(flatness, Math.max(0, Math.min(1, (distance - flat[2]) / 5)));
        }
        return flatness;
    }

    /** The highest block at (x, z), or {@link #VOID_Y} if none. */
    static int top(Design d, int x, int z) {
        for (int y = BUILD_LIMIT; y > VOID_Y; y--) {
            if (d.plan.at(x, y, z) != null) {
                return y;
            }
        }
        return VOID_Y;
    }

    /** A loot chest on the ground at (x, z). */
    private static void chestOnTop(Design d, int x, int z, int tier) {
        d.chest(x, top(d, x, z) + 1, z, tier);
    }

    /** A landing on the ground at (x, z). */
    private static void landingOnTop(Design d, int x, int z) {
        d.landing(x, top(d, x, z) + 1, z);
    }

    /**
     * A bridge of spruce planks over the void, three wide, from (x1, z1) to (x2, z2), along x or z: set
     * only where there is no block (it starts at the edge of each island), a fence post on each side
     * every three blocks.
     */
    static void bridge(Design d, int x1, int z1, int x2, int z2) {
        boolean alongX = z1 == z2;
        int length = Math.abs(alongX ? x2 - x1 : z2 - z1);
        int step = Integer.signum(alongX ? x2 - x1 : z2 - z1);
        for (int s = 0; s <= length; s++) {
            for (int w = -1; w <= 1; w++) {
                int x = alongX ? x1 + step * s : x1 + w;
                int z = alongX ? z1 + w : z1 + step * s;
                if (d.plan.at(x, FLOOR, z) != null) {
                    continue;
                }
                d.set(x, FLOOR, z, Material.WOOD, 1);
                if (w != 0 && s % 3 == 0) {
                    d.set(x, Y, z, Material.SPRUCE_FENCE);
                }
            }
        }
    }

    /**
     * Plants on the ground of a region: tries this many places within radius of (cx, cz), where the
     * top block is on (or anything if null) and each circle kept free is margin blocks away at least.
     */
    private static void scatter(Design d, int cx, int cz, int radius, int tries, Material on, int margin, Planter planter) {
        for (int i = 0; i < tries; i++) {
            int x = cx + d.random.nextInt(2 * radius + 1) - radius;
            int z = cz + d.random.nextInt(2 * radius + 1) - radius;
            if ((x - cx) * (x - cx) + (z - cz) * (z - cz) > radius * radius || !d.clearOf(x, z, margin)) {
                continue;
            }
            int ground = top(d, x, z);
            CtfMaps.Piece piece = d.plan.at(x, ground, z);
            if (piece == null || (on != null && piece.material != on)) {
                continue;
            }
            planter.plant(x, ground, z);
            d.keepClear(x, z, 1);
        }
    }

    /**
     * A house over (x1..x2, z1..z2): the ground made flat and its floor at FLOOR, its walls from Y up
     * height blocks, a door two high in the middle of the side door faces (0 east, 1 south, 2 west, 3
     * north), a window in the middle of each other side, a roof over its walls and a light in it.
     */
    private static void house(Design d, int x1, int z1, int x2, int z2, int height, Style style, int door) {
        int top = Y + height - 1;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                d.clear(x, Y, z, x, top + 3, z);
                d.set(x, FLOOR, z, style.floor, style.floorData);
                for (int y = FLOOR - 1; y >= FLOOR - 3 && d.plan.at(x, y, z) == null; y--) {
                    d.set(x, y, z, Material.COBBLESTONE);
                }
                boolean wallX = x == x1 || x == x2;
                boolean wallZ = z == z1 || z == z2;
                if (!wallX && !wallZ) {
                    continue;
                }
                for (int y = Y; y <= top; y++) {
                    if (wallX && wallZ) {
                        d.set(x, y, z, style.corner, style.cornerData);
                    } else {
                        d.set(x, y, z, style.wall, style.wallData);
                    }
                }
            }
        }
        int mx = (x1 + x2) / 2;
        int mz = (z1 + z2) / 2;
        int[][] sides = {{x2, mz}, {mx, z2}, {x1, mz}, {mx, z1}};
        for (int side = 0; side < 4; side++) {
            int x = sides[side][0];
            int z = sides[side][1];
            if (side == door) {
                d.clear(x, Y, z, x, Y + 1, z);
            } else {
                d.set(x, Y + 1, z, style.window, 0);
            }
        }
        for (int x = x1 - 1; x <= x2 + 1; x++) {
            for (int z = z1 - 1; z <= z2 + 1; z++) {
                d.set(x, top + 1, z, style.roof, style.roofData);
                if (x > x1 && x < x2 && z > z1 && z < z2) {
                    d.set(x, top + 2, z, style.roof, style.roofData);
                }
            }
        }
        d.set(mx, top + 1, mz, Material.GLOWSTONE);
        d.keepClear(mx, mz, Math.max(x2 - x1, z2 - z1) / 2 + 2);
    }

    /** A pond around (x, z): water two deep on clay, a ring of sand; never where the island is too thin. */
    private static void pond(Design d, int x, int z, int radius, boolean lilies) {
        int ring = radius + 1;
        for (int dx = -ring; dx <= ring; dx++) {
            for (int dz = -ring; dz <= ring; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 <= radius * radius && d.plan.at(x + dx, FLOOR - 2, z + dz) != null) {
                    d.set(x + dx, FLOOR, z + dz, Material.STATIONARY_WATER);
                    d.set(x + dx, FLOOR - 1, z + dz, Material.STATIONARY_WATER);
                    d.set(x + dx, FLOOR - 2, z + dz, Material.CLAY);
                    if (lilies && d.random.nextInt(7) == 0) {
                        d.set(x + dx, Y, z + dz, Material.WATER_LILY);
                    }
                } else if (r2 <= ring * ring && d.random.nextInt(3) > 0) {
                    d.pave(x + dx, z + dz, Material.SAND, 0);
                }
            }
        }
        d.keepClear(x, z, radius + 1);
    }

    // --- The Citadel --------------------------------------------------------------------------------

    /** The top of the walls of the Citadel and of its towers. */
    private static final int WALL_TOP = Y + 4;
    private static final int TOWER_TOP = Y + 8;

    /** The Citadel: walls with four gates and four towers, its spire, a well and the barracks. */
    private static void citadel(Design d) {
        Random random = d.random;
        land(d, 0, 0, 28, FLOOR, 11, Ground.GRASS, 0.08, FLAT);
        // the roads, from the spire out through the gates to the edge
        for (int i = 5; i <= 28; i++) {
            for (int w = -1; w <= 1; w++) {
                for (int[] way : AXES) {
                    d.pave(way[0] * i - way[1] * w, way[1] * i + way[0] * w,
                            random.nextInt(4) == 0 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE, 0);
                }
            }
        }
        // the walls, two thick, a gate in the middle of each, a breach in each
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z));
                if (ring < 12) {
                    continue;
                }
                int along = Math.abs(x) >= 12 ? z : x;
                boolean breach = (Math.abs(along) == 6 || Math.abs(along) == 7) && (along > 0) == (x + z > 0);
                boolean gate = Math.min(Math.abs(x), Math.abs(z)) <= 1;
                int height = breach ? WALL_TOP - 2 : WALL_TOP;
                for (int y = Y; y <= height; y++) {
                    if (!gate || y > Y + 2) {
                        d.set(x, y, z, Material.SMOOTH_BRICK, oldBrick(random));
                    }
                }
                if (ring == 13 && !breach && Math.floorMod(along, 2) == 0) {
                    d.set(x, height + 1, z, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        // a ladder up each wall, on its inner side
        for (int y = Y; y <= WALL_TOP; y++) {
            d.set(11, y, 5, Material.LADDER, 4);
            d.set(-11, y, -5, Material.LADDER, 5);
            d.set(-5, y, 11, Material.LADDER, 2);
            d.set(5, y, -11, Material.LADDER, 3);
        }
        // the four towers, a room in each, its door on the courtyard
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int tx = 12 * sx;
                int tz = 12 * sz;
                for (int y = Y; y <= TOWER_TOP; y++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            d.set(tx + dx, y, tz + dz, Material.SMOOTH_BRICK, oldBrick(random));
                        }
                    }
                }
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && Math.floorMod(dx + dz, 2) == 0) {
                            d.set(tx + dx, TOWER_TOP + 1, tz + dz, Material.SMOOTH_BRICK, 0);
                        }
                        d.pave(tx + dx, tz + dz, Material.SMOOTH_BRICK, 0);
                    }
                }
                d.clear(tx - 1, Y, tz - 1, tx + 1, Y + 3, tz + 1);
                d.set(tx, Y + 4, tz, Material.GLOWSTONE);
                d.clear(tx - 2 * sx, Y, tz - sz, tx - 2 * sx, Y + 1, tz - sz);
                d.clear(tx - sx, Y, tz - 2 * sz, tx - sx, Y + 1, tz - 2 * sz);
                if (sx == sz) {
                    d.chest(tx, Y, tz, 1);
                }
                d.keepClear(tx, tz, 4);
            }
        }
        spire(d);
        // the barracks (tier 2) and the well
        house(d, -9, -9, -4, -5, 4, STONE_HOUSE, 0);
        d.chest(-7, Y, -7, 2);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    d.set(6, FLOOR, -7, Material.STATIONARY_WATER);
                    d.set(6, FLOOR - 1, -7, Material.STATIONARY_WATER);
                    continue;
                }
                d.set(6 + dx, FLOOR, -7 + dz, Material.COBBLESTONE);
                d.set(6 + dx, Y, -7 + dz, Material.COBBLESTONE);
                if (dx != 0 && dz != 0) {
                    d.fill(6 + dx, Y + 1, -7 + dz, 6 + dx, Y + 2, -7 + dz, Material.FENCE, 0);
                }
                d.set(6 + dx, Y + 3, -7 + dz, Material.WOOD_STEP, 1);
            }
        }
        d.set(6, Y + 3, -7, Material.WOOD_STEP, 1);
        d.keepClear(6, -7, 3);
        d.middle(7, 7);
        d.landing(-6, Y, 6);
        d.landing(20, Y, 6);
        d.landing(-6, Y, 20);
        for (int[] spot : new int[][] {{17, -16}, {-16, 15}, {-15, -17}, {17, 15}}) {
            tree(d, spot[0], FLOOR, spot[1], 5, spot[0] < 0);
        }
    }

    /** A stone brick of old walls: mostly plain, some mossy, some cracked. */
    private static int oldBrick(Random random) {
        int roll = random.nextInt(10);
        return roll < 6 ? 0 : roll < 8 ? 1 : 2;
    }

    /**
     * The spire in the middle of the Citadel: a round tower up to {@link #SPIRE_TOP}, a ladder inside
     * on its north wall, windows; on its top a floor wider than it, battlements, and the best chest of
     * the map (tier 3) on an emerald block.
     */
    private static void spire(Design d) {
        Random random = d.random;
        for (int y = Y; y <= SPIRE_TOP; y++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    int r2 = x * x + z * z;
                    if (r2 > 8 && r2 <= 18) {
                        d.set(x, y, z, Material.SMOOTH_BRICK, (y - Y) % 8 == 7 ? 3 : random.nextInt(12) == 0 ? 2 : 0);
                    } else if (r2 <= 8 && y == Y) {
                        d.set(x, FLOOR, z, Material.SMOOTH_BRICK, 0);
                    }
                }
            }
        }
        d.clear(0, Y, 3, 0, Y + 1, 4);
        for (int y = Y + 6; y + 1 < SPIRE_TOP - 1; y += 7) {
            d.clear(3, y, 0, 4, y + 1, 0);
            d.clear(-4, y, 0, -3, y + 1, 0);
            d.clear(0, y, 3, 0, y + 1, 4);
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int r2 = x * x + z * z;
                if (r2 > 30) {
                    continue;
                }
                d.set(x, SPIRE_TOP, z, Material.SMOOTH_BRICK, 0);
                if (r2 > 20 && Math.floorMod(x + z, 2) == 0) {
                    d.set(x, SPIRE_TOP + 1, z, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        for (int y = Y; y <= SPIRE_TOP; y++) {
            d.set(0, y, -2, Material.LADDER, 3);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                d.set(3 * sx, SPIRE_TOP + 1, 3 * sz, Material.SEA_LANTERN);
            }
        }
        d.set(0, SPIRE_TOP, 0, Material.EMERALD_BLOCK);
        d.chest(0, SPIRE_TOP + 1, 0, 3);
        d.keepClear(0, 0, 6);
    }

    // --- Frostpeak ----------------------------------------------------------------------------------

    /** Frostpeak: a snowy mountain, the ice cave under its peak, the frozen lake, a cabin, a camp, spruces. */
    private static void frostpeak(Design d) {
        final int cx = 0;
        final int cz = -RING;
        land(d, cx, cz, 30, FLOOR, 11, Ground.SNOW, 0.12, (dx, dz, t) -> {
            double s = Math.hypot(dx - PEAK_X, dz - PEAK_Z) / PEAK_RADIUS;
            if (s >= 1) {
                return 0;
            }
            return Math.max(0, PEAK * Math.pow(1 - s, 1.2) + 1.5 * Math.sin(dx * 0.6) * Math.cos(dz * 0.5) * (1 - s));
        });
        int px = cx + PEAK_X;
        int pz = cz + PEAK_Z;
        // the frozen lake: packed ice (never water when broken), the middle of the region on it
        int lx = cx + 14;
        int lz = cz + 12;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (dx * dx + dz * dz <= 36 && top(d, lx + dx, lz + dz) == FLOOR) {
                    d.set(lx + dx, FLOOR, lz + dz, Material.PACKED_ICE);
                }
            }
        }
        d.middle(lx, lz);
        d.keepClear(lx, lz, 7);
        // the ice cave: a tunnel from the south into the mountain, a chamber under the peak, walls of packed ice
        Set<Long> cave = new HashSet<>();
        for (int z = pz + 2; z <= pz + 19; z++) {
            for (int x = px - 1; x <= px + 1; x++) {
                for (int y = Y; y <= Y + 2; y++) {
                    cave.add(Instance.key(x, y, z));
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx * dx + dz * dz <= 20) {
                    for (int y = Y; y <= Y + 3; y++) {
                        cave.add(Instance.key(px + dx, y, pz + dz));
                    }
                }
            }
        }
        for (long key : cave) {
            d.plan.blocks.remove(key);
        }
        int[][] sides = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (long key : cave) {
            for (int[] side : sides) {
                int x = Instance.xOf(key) + side[0];
                int y = Instance.yOf(key) + side[1];
                int z = Instance.zOf(key) + side[2];
                if (!cave.contains(Instance.key(x, y, z)) && d.plan.at(x, y, z) != null) {
                    d.set(x, y, z, Material.PACKED_ICE);
                }
            }
        }
        for (int[] lamp : new int[][] {{2, 2}, {-2, 2}, {2, -2}, {-2, -2}}) {
            d.set(px + lamp[0], Y + 4, pz + lamp[1], Material.GLOWSTONE);
        }
        for (int z = pz + 7; z <= pz + 12; z += 5) {
            if (d.plan.at(px, Y + 3, z) != null) {
                d.set(px, Y + 3, z, Material.GLOWSTONE);
            }
        }
        d.chest(px, Y, pz - 3, 2);
        d.keepClear(px, pz + 17, 3);
        // the summit: a chest (tier 2) and a flag
        int summit = top(d, px, pz);
        d.chest(px, summit + 1, pz, 2);
        int pole = top(d, px + 1, pz);
        d.fill(px + 1, pole + 1, pz, px + 1, pole + 3, pz, Material.FENCE, 0);
        d.set(px + 1, pole + 3, pz + 1, Material.WOOL, 14);
        d.set(px + 1, pole + 2, pz + 1, Material.WOOL, 14);
        // the cabin by the lake (tier 1) and a camp with a tent (tier 1)
        house(d, cx + 10, cz - 18, cx + 16, cz - 13, 4, SPRUCE_HOUSE, 1);
        d.chest(cx + 12, Y, cz - 16, 1);
        int tx = cx + 20;
        int tz = cz + 2;
        for (int z = tz; z <= tz + 2; z++) {
            d.set(tx - 1, Y, z, Material.WOOL, 0);
            d.set(tx + 1, Y, z, Material.WOOL, 0);
            d.set(tx, Y + 1, z, Material.WOOL, 0);
        }
        d.chest(tx, Y, tz + 1, 1);
        d.keepClear(tx, tz + 1, 3);
        landingOnTop(d, cx + 4, cz + 18);
        landingOnTop(d, cx + 22, cz - 4);
        landingOnTop(d, cx - 18, cz + 12);
        scatter(d, cx, cz, 27, 50, Material.SNOW_BLOCK, 2, (x, g, z) -> spruce(d, x, g, z, 5 + d.random.nextInt(3)));
    }

    // --- Emberforge ---------------------------------------------------------------------------------

    /** The height of the volcano this far from its middle (its crater dug into it). */
    private static double volcano(double distance) {
        return VOLCANO * Math.pow(1 - distance / VOLCANO_RADIUS, 1.1);
    }

    /** Emberforge: a volcano with a crater of lava, the forge, spikes of obsidian. */
    private static void emberforge(Design d) {
        final int cx = DIAGONAL;
        final int cz = -DIAGONAL;
        land(d, cx, cz, 28, FLOOR, 11, Ground.EMBER, 0.15, (dx, dz, t) -> {
            double r = Math.hypot(dx - VOLCANO_X, dz - VOLCANO_Z);
            if (r >= VOLCANO_RADIUS) {
                return 0;
            }
            return r < CRATER ? volcano(CRATER) - CRATER_DEPTH : volcano(r);
        });
        int vx = cx + VOLCANO_X;
        int vz = cz + VOLCANO_Z;
        // the crater: a pool of lava on obsidian, a ring of obsidian around it (the map keeps its obsidian)
        int crater = FLOOR + (int) Math.round(volcano(CRATER) - CRATER_DEPTH);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double r = Math.hypot(dx, dz);
                if (r >= CRATER) {
                    continue;
                }
                if (r <= 2.2) {
                    d.set(vx + dx, crater, vz + dz, Material.STATIONARY_LAVA);
                    d.set(vx + dx, crater - 1, vz + dz, Material.OBSIDIAN);
                } else {
                    d.set(vx + dx, crater, vz + dz, Material.OBSIDIAN);
                }
            }
        }
        chestOnTop(d, vx, vz - 5, 2);
        d.keepClear(vx, vz, 8);
        // the forge (tier 2): an anvil, furnaces, a chimney
        house(d, cx - 20, cz - 3, cx - 12, cz + 3, 4, FORGE, 0);
        d.set(cx - 18, Y, cz - 2, Material.ANVIL);
        d.set(cx - 19, Y, cz - 2, Material.FURNACE, 5);
        d.set(cx - 19, Y, cz - 1, Material.FURNACE, 5);
        d.fill(cx - 19, Y + 5, cz + 2, cx - 19, Y + 8, cz + 2, Material.NETHER_BRICK, 0);
        d.chest(cx - 18, Y, cz + 2, 2);
        for (int[] spike : new int[][] {{-16, -12, 7}, {18, 8, 6}, {-8, 18, 5}}) {
            spike(d, cx + spike[0], cz + spike[1], spike[2]);
            d.keepClear(cx + spike[0], cz + spike[1], 2);
        }
        chestOnTop(d, cx - 14, cz - 10, 1);
        chestOnTop(d, cx + 12, cz + 18, 1);
        d.middle(cx + 2, cz + 16);
        landingOnTop(d, cx - 6, cz + 10);
        landingOnTop(d, cx + 18, cz + 12);
        landingOnTop(d, cx - 12, cz - 16);
    }

    /** A spike of obsidian on the ground at (x, z), this high, thicker at its foot. */
    private static void spike(Design d, int x, int z, int height) {
        int ground = top(d, x, z);
        for (int i = 1; i <= height; i++) {
            d.set(x, ground + i, z, Material.OBSIDIAN);
        }
        for (int[] side : AXES) {
            int g = top(d, x + side[0], z + side[1]);
            for (int i = 1; i <= height / 2; i++) {
                d.set(x + side[0], g + i, z + side[1], Material.OBSIDIAN);
            }
        }
    }

    // --- Willowmere ---------------------------------------------------------------------------------

    /** Willowmere: two ponds, willows, two huts on stilts, a mill on its hill, the village green. */
    private static void willowmere(Design d) {
        final int cx = RING;
        final int cz = 0;
        land(d, cx, cz, 30, FLOOR, 11, Ground.GRASS, 0.12, (dx, dz, t) -> hill(dx, dz, MILL_X, MILL_Z, 9, 3));
        pond(d, cx - 6, cz - 8, 5, true);
        pond(d, cx + 8, cz + 8, 4, true);
        // a jetty into the big pond (tier 1 at its end)
        for (int z = cz - 3; z >= cz - 6; z--) {
            d.set(cx - 6, FLOOR, z, Material.WOOD, 0);
            d.clear(cx - 6, Y, z, cx - 6, Y, z);
        }
        d.chest(cx - 6, Y, cz - 6, 1);
        hut(d, cx - 17, cz + 4);
        hut(d, cx + 2, cz - 21);
        windmill(d, cx + MILL_X, cz + MILL_Z);
        d.middle(cx - 8, cz + 12);
        for (int[] hay : new int[][] {{-13, 17}, {-12, 17}, {-13, 18}}) {
            d.set(cx + hay[0], Y, cz + hay[1], Material.HAY_BLOCK);
        }
        d.set(cx - 13, Y + 1, cz + 17, Material.HAY_BLOCK);
        landingOnTop(d, cx + 2, cz + 2);
        landingOnTop(d, cx - 20, cz - 8);
        landingOnTop(d, cx + 20, cz + 12);
        for (int[] spot : new int[][] {{-13, -6}, {-2, -15}, {2, 12}, {15, 4}}) {
            willow(d, cx + spot[0], cz + spot[1]);
        }
        scatter(d, cx, cz, 26, 14, Material.GRASS, 3, (x, g, z) -> tree(d, x, g, z, 4 + d.random.nextInt(2), false));
    }

    /** A willow on the ground at (x, z): a flat crown, leaves hanging from its edge. */
    private static void willow(Design d, int x, int z) {
        int g = top(d, x, z);
        for (int i = 1; i <= 5; i++) {
            d.set(x, g + i, z, Material.LOG, 0);
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > 10) {
                    continue;
                }
                d.add(x + dx, g + 5, z + dz, Material.LEAVES, 4);
                d.add(x + dx, g + 6, z + dz, Material.LEAVES, 4);
                if (r2 <= 4) {
                    d.add(x + dx, g + 7, z + dz, Material.LEAVES, 4);
                }
                if (r2 >= 7 && d.random.nextBoolean()) {
                    int low = g + 4 - d.random.nextInt(3);
                    for (int y = g + 4; y >= low; y--) {
                        d.add(x + dx, y, z + dz, Material.LEAVES, 4);
                    }
                }
            }
        }
        d.keepClear(x, z, 4);
    }

    /** A hut on stilts over (x, z): its floor 3 over the ground, a ladder up to its door, a chest (tier 1) inside. */
    private static void hut(Design d, int x, int z) {
        int floor = Y + 3;
        for (int[] stilt : new int[][] {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}, {0, 2}}) {
            d.fill(x + stilt[0], Y, z + stilt[1], x + stilt[0], floor - 1, z + stilt[1], Material.LOG, 0);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                d.set(x + dx, floor, z + dz, Material.WOOD, 0);
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    for (int y = floor + 1; y <= floor + 3; y++) {
                        d.set(x + dx, y, z + dz, corner ? Material.LOG : Material.WOOD, 0);
                    }
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                d.set(x + dx, floor + 4, z + dz, Material.WOOD_STEP, 0);
            }
        }
        d.set(x, floor, z, Material.GLOWSTONE);
        d.clear(x, floor + 1, z + 2, x, floor + 2, z + 2);
        d.set(x - 2, floor + 2, z, Material.THIN_GLASS);
        d.set(x + 2, floor + 2, z, Material.THIN_GLASS);
        d.set(x, floor + 2, z - 2, Material.THIN_GLASS);
        for (int y = Y; y <= floor; y++) {
            d.set(x, y, z + 3, Material.LADDER, 3);
        }
        d.chest(x, floor + 1, z - 1, 1);
        d.keepClear(x, z, 5);
    }

    /** The mill on the top of its hill at (x, z): a tower of stone and wood, its sails on the north side, a chest (tier 2) inside. */
    private static void windmill(Design d, int x, int z) {
        int base = top(d, x, z);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                d.clear(x + dx, base + 1, z + dz, x + dx, base + 12, z + dz);
                d.set(x + dx, base, z + dz, Material.COBBLESTONE);
                for (int y = base - 1; y > FLOOR - 3 && d.plan.at(x + dx, y, z + dz) == null; y--) {
                    d.set(x + dx, y, z + dz, Material.DIRT);
                }
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                for (int y = base + 1; y <= base + 8 && edge; y++) {
                    if (y <= base + 4) {
                        d.set(x + dx, y, z + dz, corner ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                    } else {
                        d.set(x + dx, y, z + dz, corner ? Material.LOG : Material.WOOD, 0);
                    }
                }
                d.set(x + dx, base + 9, z + dz, Material.WOOD, 1);
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    d.set(x + dx, base + 10, z + dz, Material.WOOD, 1);
                }
            }
        }
        d.set(x, base + 11, z, Material.WOOD, 1);
        d.set(x, base + 9, z, Material.GLOWSTONE);
        d.clear(x - 2, base + 1, z, x - 2, base + 2, z);
        d.set(x + 2, base + 6, z, Material.THIN_GLASS);
        d.set(x, base + 6, z + 2, Material.THIN_GLASS);
        // the sails
        int sail = z - 3;
        int hub = base + 6;
        d.set(x, hub, sail, Material.LOG, 0);
        for (int i = 1; i <= 4; i++) {
            d.set(x, hub + i, sail, Material.FENCE);
            d.set(x, hub - i, sail, Material.FENCE);
            d.set(x - i, hub, sail, Material.FENCE);
            d.set(x + i, hub, sail, Material.FENCE);
        }
        for (int i = 2; i <= 4; i++) {
            d.set(x + 1, hub + i, sail, Material.WOOL, 0);
            d.set(x - 1, hub - i, sail, Material.WOOL, 0);
            d.set(x - i, hub + 1, sail, Material.WOOL, 0);
            d.set(x + i, hub - 1, sail, Material.WOOL, 0);
        }
        d.chest(x + 1, base + 1, z + 1, 2);
        d.keepClear(x, z, 6);
    }

    // --- The Amber Dunes ----------------------------------------------------------------------------

    /** The Amber Dunes: dunes, the pyramid, the oasis, the ruins, cacti. */
    private static void amberDunes(Design d) {
        final int cx = DIAGONAL;
        final int cz = DIAGONAL;
        final int[][] flats = {{8, -12, 5}, {-8, -8, 9}, {12, 6, 8}, {-6, 14, 6}};
        land(d, cx, cz, 30, FLOOR, 11, Ground.SAND, 0.14, (dx, dz, t) -> {
            double wave = Math.sin(dx * 0.22 + 1.4 * Math.sin(dz * 0.12));
            return 3.6 * Math.max(0, wave) * (1 - t * t) * flatness(dx, dz, flats);
        });
        pyramid(d, cx - 8, cz - 8);
        // the oasis: a pond, grass and palms around it, a chest (tier 1)
        int ox = cx + 12;
        int oz = cz + 6;
        pond(d, ox, oz, 3, false);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > 16 && r2 <= 36) {
                    d.pave(ox + dx, oz + dz, Material.GRASS, 0);
                }
            }
        }
        palm(d, ox + 5, FLOOR, oz + 2, 6);
        palm(d, ox - 4, FLOOR, oz + 4, 5);
        palm(d, ox + 1, FLOOR, oz - 5, 5);
        d.chest(ox + 5, Y, oz - 3, 1);
        d.keepClear(ox, oz, 7);
        // the ruins: pillars standing and fallen around a chest (tier 1)
        int rx = cx - 6;
        int rz = cz + 14;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (dx * dx + dz * dz <= 25 && top(d, rx + dx, rz + dz) == FLOOR) {
                    d.set(rx + dx, FLOOR, rz + dz, Material.SANDSTONE, 2);
                }
            }
        }
        int[][] pillars = {{4, 0, 4}, {2, 3, 2}, {-2, 3, 5}, {-4, 0, 1}, {-2, -3, 3}, {2, -3, 4}};
        for (int[] pillar : pillars) {
            for (int i = 0; i < pillar[2]; i++) {
                d.set(rx + pillar[0], Y + i, rz + pillar[1], Material.SANDSTONE, i == pillar[2] - 1 && i >= 2 ? 1 : 2);
            }
        }
        d.fill(rx + 1, Y, rz - 5, rx + 3, Y, rz - 5, Material.SANDSTONE, 2);
        d.chest(rx, Y, rz, 1);
        d.keepClear(rx, rz, 6);
        d.middle(cx + 8, cz - 12);
        landingOnTop(d, cx + 18, cz - 4);
        landingOnTop(d, cx - 18, cz + 6);
        landingOnTop(d, cx + 2, cz + 20);
        scatter(d, cx, cz, 26, 40, Material.SAND, 2, (x, g, z) -> cactus(d, x, g, z, 1 + d.random.nextInt(3)));
    }

    /** The pyramid around (x, z): seven steps of sandstone, a chamber inside (tier 2), its way in from the south. */
    private static void pyramid(Design d, int x, int z) {
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                d.clear(x + dx, Y, z + dz, x + dx, Y + 4, z + dz);
                d.set(x + dx, FLOOR, z + dz, Material.SANDSTONE, 2);
            }
        }
        for (int k = 0; k <= 6; k++) {
            int half = 7 - k;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == half;
                    d.set(x + dx, Y + k, z + dz, Material.SANDSTONE, k == 6 ? 1 : edge ? 2 : 0);
                }
            }
        }
        d.set(x, Y + 7, z, Material.GLOWSTONE);
        d.clear(x - 2, Y, z - 2, x + 2, Y + 2, z + 2);
        d.clear(x, Y, z + 3, x, Y + 1, z + 7);
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                d.set(x + sx, Y + 3, z + sz, Material.GLOWSTONE);
            }
        }
        d.chest(x, Y, z - 1, 2);
        d.keepClear(x, z, 9);
    }

    /** A cactus on the sand at (x, ground, z), this high, only with room around it (it hurts what it touches). */
    private static void cactus(Design d, int x, int ground, int z, int height) {
        for (int i = 1; i <= height + 1; i++) {
            if (d.plan.at(x, ground + i, z) != null) {
                return;
            }
            for (int[] side : AXES) {
                if (d.plan.at(x + side[0], ground + i, z + side[1]) != null) {
                    return;
                }
            }
        }
        for (int i = 1; i <= height; i++) {
            d.set(x, ground + i, z, Material.CACTUS);
        }
    }

    // --- Old Harbor ---------------------------------------------------------------------------------

    /** Old Harbor: the quay, two warehouses, the lighthouse, the market and a ship at anchor. */
    private static void oldHarbor(Design d) {
        final int cx = 0;
        final int cz = RING;
        land(d, cx, cz - 4, 26, FLOOR, 11, Ground.GRASS, 0.12, FLAT);
        // the shore made straight: nothing south of the quay
        d.clear(cx - 40, VOID_Y + 1, cz + 15, cx + 40, BUILD_LIMIT, cz + 40);
        for (int x = cx - 20; x <= cx + 20; x++) {
            for (int z = cz + 10; z <= cz + 14; z++) {
                d.fill(x, FLOOR - 2, z, x, FLOOR, z, Material.SMOOTH_BRICK, 0);
                d.clear(x, Y, z, x, Y + 2, z);
            }
            if (Math.floorMod(x, 5) == 0) {
                d.fill(x, FLOOR - 8, cz + 14, x, FLOOR - 3, cz + 14, Material.SMOOTH_BRICK, 0);
            }
        }
        for (int x : new int[] {-18, -12, -6, 6, 12, 18}) {
            d.set(cx + x, Y, cz + 14, Material.FENCE);
        }
        for (int x : new int[] {-10, 10}) {
            d.fill(cx + x, Y, cz + 10, cx + x, Y + 1, cz + 10, Material.FENCE, 0);
            d.set(cx + x, Y + 2, cz + 10, Material.GLOWSTONE);
        }
        d.set(cx + 15, Y, cz + 12, Material.HAY_BLOCK);
        d.set(cx + 16, Y, cz + 12, Material.HAY_BLOCK);
        d.set(cx + 15, Y + 1, cz + 12, Material.HAY_BLOCK);
        d.set(cx - 15, Y, cz + 12, Material.LOG, 4);
        d.set(cx - 15, Y, cz + 11, Material.LOG, 4);
        // the warehouses (tier 1 each)
        house(d, cx - 17, cz - 1, cx - 9, cz + 6, 5, SPRUCE_HOUSE, 1);
        house(d, cx + 9, cz - 1, cx + 17, cz + 6, 5, SPRUCE_HOUSE, 1);
        d.chest(cx - 13, Y, cz + 1, 1);
        d.chest(cx + 13, Y, cz + 1, 1);
        d.set(cx - 16, Y, cz, Material.LOG, 4);
        d.set(cx + 16, Y, cz, Material.HAY_BLOCK);
        lighthouse(d, cx - 16, cz - 12);
        // the market square, a stall at each corner, the middle of the region in it
        int mx = cx + 4;
        int mz = cz - 10;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                d.pave(mx + dx, mz + dz, Math.floorMod(dx + dz, 2) == 0 ? Material.COBBLESTONE : Material.SMOOTH_BRICK, 0);
            }
        }
        int[] colours = {14, 11, 4, 5};
        int stall = 0;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = mx + 4 * sx;
                int z = mz + 4 * sz;
                for (int px = -1; px <= 1; px += 2) {
                    for (int pz = -1; pz <= 1; pz += 2) {
                        d.fill(x + px, Y, z + pz, x + px, Y + 1, z + pz, Material.FENCE, 0);
                    }
                }
                d.fill(x - 1, Y + 2, z - 1, x + 1, Y + 2, z + 1, Material.WOOL, colours[stall++]);
            }
        }
        d.middle(mx, mz);
        d.keepClear(mx, mz, 7);
        ship(d, cx - 12, cz + 20);
        // the gangway from the quay to the ship
        d.fill(cx, FLOOR, cz + 15, cx + 1, FLOOR, cz + 16, Material.WOOD, 1);
        landingOnTop(d, cx - 6, cz + 12);
        landingOnTop(d, cx + 10, cz - 20);
        landingOnTop(d, cx + 3, cz + 20);
        scatter(d, cx, cz - 10, 18, 12, Material.GRASS, 3, (x, g, z) -> tree(d, x, g, z, 5, d.random.nextBoolean()));
    }

    /**
     * The lighthouse at (x, z): a round tower in bands of white and red, a ladder inside on its north
     * wall, its gallery {@code 22} over the ground with a chest (tier 2), its lamp over it.
     */
    private static void lighthouse(Design d, int x, int z) {
        int gallery = FLOOR + 22;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz <= 12) {
                    d.pave(x + dx, z + dz, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        for (int y = Y; y < gallery; y++) {
            int band = ((y - Y) / 3) % 2 == 0 ? 0 : 14;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int r2 = dx * dx + dz * dz;
                    if (r2 > 2 && r2 <= 8) {
                        d.set(x + dx, y, z + dz, Material.STAINED_CLAY, band);
                    }
                }
            }
        }
        d.clear(x, Y, z + 2, x, Y + 1, z + 2);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > 13) {
                    continue;
                }
                d.set(x + dx, gallery, z + dz, Material.SMOOTH_BRICK, 0);
                if (r2 > 8) {
                    d.set(x + dx, gallery + 1, z + dz, Material.FENCE);
                }
                if (r2 <= 8) {
                    d.set(x + dx, gallery + 3, z + dz, Material.STAINED_CLAY, 14);
                }
            }
        }
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                d.fill(x + sx, gallery + 1, z + sz, x + sx, gallery + 2, z + sz, Material.FENCE, 0);
            }
        }
        d.set(x, gallery + 3, z, Material.GLOWSTONE);
        d.set(x, gallery + 4, z, Material.GLOWSTONE);
        for (int y = Y; y <= gallery; y++) {
            d.set(x, y, z - 1, Material.LADDER, 3);
        }
        d.chest(x + 1, gallery + 1, z + 1, 2);
        d.keepClear(x, z, 4);
    }

    /**
     * A ship at anchor along x from its stern at x0, its keel at zc: a hull of dark oak, a deck of
     * spruce, two masts with their sails, the captain's cabin at the stern (tier 2), a crow's nest.
     */
    private static void ship(Design d, int x0, int zc) {
        for (int i = 0; i <= 26; i++) {
            int x = x0 + i;
            int half = i <= 20 ? 3 : i <= 23 ? 2 : i <= 25 ? 1 : 0;
            for (int dz = -half; dz <= half; dz++) {
                int z = zc + dz;
                if (Math.abs(dz) == half || i == 0) {
                    d.fill(x, FLOOR - 2, z, x, Y, z, Material.WOOD, 5);
                } else {
                    d.set(x, FLOOR, z, Material.WOOD, 1);
                    d.set(x, FLOOR - 1, z, Material.WOOD, 5);
                    if (Math.abs(dz) <= half - 2) {
                        d.set(x, FLOOR - 2, z, Material.WOOD, 5);
                    }
                    if (dz == 0) {
                        d.set(x, FLOOR - 3, z, Material.WOOD, 5);
                    }
                }
            }
        }
        // the way on board, from the gangway
        d.clear(x0 + 12, Y, zc - 3, x0 + 13, Y, zc - 3);
        // the masts, their sails and yards; a crow's nest on the first
        for (int mast : new int[] {x0 + 10, x0 + 19}) {
            d.fill(mast, Y, zc, mast, FLOOR + 16, zc, Material.LOG, 1);
            for (int dz = -3; dz <= 3; dz++) {
                if (dz == 0) {
                    continue;
                }
                d.fill(mast, Y + 5, zc + dz, mast, Y + 11, zc + dz, Material.WOOL, 0);
                d.set(mast, Y + 4, zc + dz, Material.FENCE);
                d.set(mast, Y + 12, zc + dz, Material.FENCE);
            }
        }
        int nest = FLOOR + 14;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    d.set(x0 + 10 + dx, nest, zc + dz, Material.WOOD, 1);
                    d.set(x0 + 10 + dx, nest + 1, zc + dz, Material.FENCE);
                }
            }
        }
        // the captain's cabin, the poop deck on it
        for (int x = x0 + 1; x <= x0 + 6; x++) {
            for (int z = zc - 2; z <= zc + 2; z++) {
                if (x == x0 + 1 || x == x0 + 6 || Math.abs(z - zc) == 2) {
                    d.fill(x, Y, z, x, Y + 2, z, Material.WOOD, 5);
                }
            }
        }
        for (int x = x0; x <= x0 + 7; x++) {
            for (int z = zc - 3; z <= zc + 3; z++) {
                d.set(x, Y + 3, z, Material.WOOD, 1);
                if (x == x0 || x == x0 + 7 && Math.abs(z - zc) >= 2 || Math.abs(z - zc) == 3) {
                    d.set(x, Y + 4, z, Material.FENCE);
                }
            }
        }
        d.set(x0 + 3, Y + 3, zc, Material.GLOWSTONE);
        d.clear(x0 + 6, Y, zc, x0 + 6, Y + 1, zc);
        d.set(x0 + 3, Y + 1, zc - 2, Material.THIN_GLASS);
        d.set(x0 + 3, Y + 1, zc + 2, Material.THIN_GLASS);
        d.chest(x0 + 2, Y, zc, 2);
        // a lantern on the bow
        d.set(x0 + 24, Y, zc, Material.FENCE);
        d.set(x0 + 24, Y + 1, zc, Material.GLOWSTONE);
    }

    // --- Thornwood ----------------------------------------------------------------------------------

    /** Thornwood: rolling ground, a dense forest, the giant tree, its tree house and rope bridges, a clearing. */
    private static void thornwood(Design d) {
        final int cx = -DIAGONAL;
        final int cz = DIAGONAL;
        final int[][] flats = {{GIANT_X, GIANT_Z, 7}, {12, 14, 7}, {GIANT_X + 14, GIANT_Z, 3}, {GIANT_X, GIANT_Z - 14, 3}};
        land(d, cx, cz, 30, FLOOR, 11, Ground.GRASS, 0.12, (dx, dz, t) ->
                Math.max(0, 1.3 * (Math.sin(dx * 0.31) + Math.cos(dz * 0.27)) - 0.2) * flatness(dx, dz, flats));
        int gx = cx + GIANT_X;
        int gz = cz + GIANT_Z;
        giantTree(d, gx, gz);
        // two trees with a platform each (tier 1), rope bridges to the tree house
        platformTree(d, gx + 14, gz, true);
        platformTree(d, gx, gz - 14, false);
        for (int x = gx + 5; x <= gx + 11; x++) {
            d.set(x, TREE_HOUSE, gz, Material.WOOD_STEP, 1);
            d.set(x, TREE_HOUSE, gz - 1, Material.FENCE);
            d.set(x, TREE_HOUSE, gz + 1, Material.FENCE);
        }
        for (int z = gz - 5; z >= gz - 11; z--) {
            d.set(gx, TREE_HOUSE, z, Material.WOOD_STEP, 1);
            d.set(gx - 1, TREE_HOUSE, z, Material.FENCE);
            d.set(gx + 1, TREE_HOUSE, z, Material.FENCE);
        }
        d.middle(cx + 12, cz + 14);
        d.keepClear(cx + 12, cz + 14, 7);
        landingOnTop(d, cx + 16, cz + 4);
        landingOnTop(d, cx - 18, cz + 8);
        landingOnTop(d, cx + 4, cz + 22);
        scatter(d, cx, cz, 27, 90, Material.GRASS, 1, (x, g, z) -> {
            int kind = d.random.nextInt(20);
            if (kind < 9) {
                tree(d, x, g, z, 4 + d.random.nextInt(3), false);
            } else if (kind < 15) {
                tree(d, x, g, z, 5 + d.random.nextInt(2), true);
            } else if (kind < 18) {
                spruce(d, x, g, z, 6 + d.random.nextInt(3));
            } else {
                d.set(x, g + 1, z, Material.LOG, 0);
                for (int[] side : AXES) {
                    d.add(x + side[0], g + 1, z + side[1], Material.LEAVES, 4);
                }
                d.add(x, g + 2, z, Material.LEAVES, 4);
            }
        });
    }

    /**
     * The giant tree at (x, z): a trunk of dark oak three wide, a wide crown, and the tree house around
     * the trunk at {@link #TREE_HOUSE}: a deck with a rail, a ladder up the trunk, a chest (tier 2).
     */
    private static void giantTree(Design d, int x, int z) {
        for (int y = Y; y <= FLOOR + 20; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    d.set(x + dx, y, z + dz, Material.LOG_2, 1);
                }
            }
        }
        for (int[] root : new int[][] {{2, 0}, {-2, 0}, {0, -2}, {2, 2}, {-2, -2}, {2, -2}, {-2, 2}}) {
            d.set(x + root[0], Y, z + root[1], Material.LOG_2, 13);
        }
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                for (int dy = -3; dy <= 3; dy++) {
                    double inside = (dx * dx + dz * dz) / 56.0 + dy * dy / 9.0;
                    if (inside <= 1 && (inside < 0.8 || d.random.nextInt(4) > 0)) {
                        d.add(x + dx, FLOOR + 21 + dy, z + dz, Material.LEAVES_2, 1 | 4);
                    }
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    continue;
                }
                d.set(x + dx, TREE_HOUSE, z + dz, Material.WOOD, 1);
                boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                boolean exit = dx == 4 && dz == 0 || dx == 0 && dz == -4;
                if (edge && !exit) {
                    d.set(x + dx, TREE_HOUSE + 1, z + dz, Material.FENCE);
                }
            }
        }
        d.set(x + 3, TREE_HOUSE, z + 3, Material.GLOWSTONE);
        d.set(x - 3, TREE_HOUSE, z + 3, Material.GLOWSTONE);
        for (int y = Y; y <= TREE_HOUSE; y++) {
            d.set(x, y, z + 2, Material.LADDER, 3);
        }
        d.chest(x - 3, TREE_HOUSE + 1, z - 3, 2);
        d.keepClear(x, z, 7);
    }

    /**
     * An oak with a platform at {@link #TREE_HOUSE} around its trunk at (x, z): a ladder up its trunk
     * (south, or north), a rail with a way out to the west (or the south) for the rope bridge, a chest (tier 1).
     */
    private static void platformTree(Design d, int x, int z, boolean east) {
        int t = TREE_HOUSE;
        for (int y = Y; y <= t + 4; y++) {
            d.set(x, y, z, Material.LOG, 0);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                d.set(x + dx, t, z + dz, Material.WOOD, 1);
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean exit = east ? dx == -2 && dz == 0 : dx == 0 && dz == 2;
                if (edge && !exit) {
                    d.set(x + dx, t + 1, z + dz, Material.FENCE);
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int y = t + 3; y <= t + 6; y++) {
                    int r = y >= t + 5 ? 2 : 3;
                    if (dx * dx + dz * dz <= r * r) {
                        d.add(x + dx, y, z + dz, Material.LEAVES, 4);
                    }
                }
            }
        }
        int ladder = east ? z + 1 : z - 1;
        for (int y = Y; y <= t; y++) {
            d.set(x, y, ladder, Material.LADDER, east ? 3 : 2);
        }
        d.chest(x + 1, t + 1, east ? z - 1 : z + 1, 1);
        d.keepClear(x, z, 4);
    }

    // --- Quarry Hollow ------------------------------------------------------------------------------

    /** Quarry Hollow: the open pit in steps (tier 2 at its bottom), ladders up its steps, the crane, the mine in its hill. */
    private static void quarryHollow(Design d) {
        final int cx = -RING;
        final int cz = 0;
        land(d, cx, cz, 28, FLOOR, 16, Ground.STONE, 0.12, (dx, dz, t) -> {
            double p = Math.hypot(dx - PIT_X, dz - PIT_Z);
            if (p < PIT_RADIUS) {
                return -PIT_STEP * (PIT_STEPS - (int) (p / (PIT_RADIUS / PIT_STEPS)));
            }
            double m = Math.hypot(dx - MINE_X, dz - MINE_Z);
            return m < 9 ? 9 * Math.pow(1 - m / 9, 0.9) : 0;
        });
        int px = cx + PIT_X;
        int pz = cz + PIT_Z;
        int bottom = FLOOR - PIT_STEP * PIT_STEPS;
        // a ladder up each step, on the east side
        for (int step = 1; step <= PIT_STEPS; step++) {
            int at = px + 3 * step;
            int floor = bottom + PIT_STEP * (step - 1);
            for (int y = floor + 1; y <= floor + PIT_STEP; y++) {
                d.set(at, y, pz, Material.LADDER, 4);
            }
        }
        for (int[] lamp : new int[][] {{2, 2}, {-2, -2}}) {
            d.set(px + lamp[0], bottom, pz + lamp[1], Material.GLOWSTONE);
        }
        d.chest(px, bottom + 1, pz, 2);
        d.keepClear(px, pz, 14);
        // the crane: its post, its boom over the pit, a pallet hanging from it (tier 1)
        d.fill(px + 15, Y, pz, px + 15, Y + 10, pz, Material.LOG, 0);
        d.fill(px + 4, Y + 10, pz, px + 16, Y + 10, pz, Material.LOG, 4);
        d.fill(px + 16, Y + 8, pz, px + 16, Y + 9, pz, Material.COBBLESTONE, 0);
        d.fill(px + 4, Y + 5, pz, px + 4, Y + 9, pz, Material.FENCE, 0);
        d.fill(px + 3, Y + 4, pz - 1, px + 5, Y + 4, pz + 1, Material.WOOD, 0);
        d.chest(px + 3, Y + 5, pz + 1, 1);
        // the mine: a tunnel into the hill, its frame and beams, rails, a chest (tier 1) at its end
        int mx = cx + MINE_X;
        int mz = cz + MINE_Z;
        d.clear(mx - 4, Y, mz - 1, mx + 9, Y + 2, mz + 1);
        d.clear(mx + 7, Y + 3, mz - 1, mx + 9, Y + 5, mz + 1);
        d.fill(mx + 6, Y, mz - 2, mx + 6, Y + 2, mz - 2, Material.LOG, 0);
        d.fill(mx + 6, Y, mz + 2, mx + 6, Y + 2, mz + 2, Material.LOG, 0);
        d.fill(mx + 6, Y + 3, mz - 2, mx + 6, Y + 3, mz + 2, Material.WOOD, 0);
        for (int beam : new int[] {mx + 2, mx - 2}) {
            d.fill(beam, Y, mz - 1, beam, Y + 1, mz - 1, Material.FENCE, 0);
            d.fill(beam, Y, mz + 1, beam, Y + 1, mz + 1, Material.FENCE, 0);
            d.fill(beam, Y + 2, mz - 1, beam, Y + 2, mz + 1, Material.WOOD, 0);
        }
        for (int lamp : new int[] {mx, mx + 4}) {
            if (d.plan.at(lamp, Y + 3, mz) != null) {
                d.set(lamp, Y + 3, mz, Material.GLOWSTONE);
            }
        }
        for (int x = mx - 3; x <= cx - 2; x++) {
            if (x <= mx + 9 || top(d, x, mz) == FLOOR) {
                d.set(x, Y, mz, Material.RAILS, 1);
            }
        }
        d.chest(mx - 4, Y, mz - 1, 1);
        d.keepClear(mx, mz, 9);
        d.middle(cx + 14, cz + 16);
        landingOnTop(d, cx - 4, cz + 18);
        landingOnTop(d, cx + 18, cz - 10);
        landingOnTop(d, cx - 14, cz - 14);
        for (int[] spot : new int[][] {{-6, -18}, {10, 20}, {-22, -4}}) {
            boulder(d, cx + spot[0], top(d, cx + spot[0], cz + spot[1]), cz + spot[1]);
        }
    }

    // --- Skyreach Gardens ---------------------------------------------------------------------------

    /** Skyreach Gardens: a garden with its fountain and flower beds, four islets floating up to the temple (tier 3). */
    private static void skyreachGardens(Design d) {
        final int cx = -DIAGONAL;
        final int cz = -DIAGONAL;
        land(d, cx, cz, 22, FLOOR, 10, Ground.GRASS, 0.1, FLAT);
        // the paths of quartz and the fountain
        for (int i = 5; i <= 22; i++) {
            for (int w = -1; w <= 1; w++) {
                for (int[] way : AXES) {
                    d.pave(cx + way[0] * i - way[1] * w, cz + way[1] * i + way[0] * w, Material.QUARTZ_BLOCK, 0);
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 <= 9) {
                    d.set(cx + dx, FLOOR, cz + dz, Material.STATIONARY_WATER);
                    d.set(cx + dx, FLOOR - 1, cz + dz, Material.STATIONARY_WATER);
                    d.set(cx + dx, FLOOR - 2, cz + dz, Material.QUARTZ_BLOCK);
                } else if (r2 <= 16) {
                    d.set(cx + dx, FLOOR, cz + dz, Material.QUARTZ_BLOCK);
                    d.set(cx + dx, Y, cz + dz, Material.QUARTZ_BLOCK, 1);
                }
            }
        }
        d.fill(cx, FLOOR - 1, cz, cx, Y + 2, cz, Material.QUARTZ_BLOCK, 2);
        d.set(cx, Y + 3, cz, Material.SEA_LANTERN);
        d.keepClear(cx, cz, 6);
        // four flower beds in their hedges
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int bx = cx + 10 * sx;
                int bz = cz + 10 * sz;
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        boolean hedge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                        if (hedge && !(dx == -3 * sx && dz == 0)) {
                            d.set(bx + dx, Y, bz + dz, Material.LEAVES, 4);
                        } else if (!hedge) {
                            int roll = d.random.nextInt(3);
                            if (roll == 0) {
                                d.set(bx + dx, Y, bz + dz, Material.YELLOW_FLOWER);
                            } else {
                                d.set(bx + dx, Y, bz + dz, Material.RED_ROSE, FLOWERS[d.random.nextInt(FLOWERS.length)]);
                            }
                        }
                    }
                }
                d.keepClear(bx, bz, 4);
            }
        }
        d.chest(cx - 12, Y, cz + 3, 1);
        d.middle(cx + 6, cz + 6);
        landingOnTop(d, cx + 14, cz - 6);
        landingOnTop(d, cx - 6, cz + 16);
        landingOnTop(d, cx + 4, cz - 16);
        scatter(d, cx, cz, 20, 14, Material.GRASS, 3, (x, g, z) -> tree(d, x, g, z, 5, true));
        // the islets floating up, each six higher, to the temple
        int[][] steps = {{-32, -16, 6, 4}, {-42, -32, 12, 4}, {-28, -46, 18, 4}, {-44, -58, 24, 6}};
        for (int[] step : steps) {
            island(d, cx + step[0], cz + step[1], step[3], FLOOR + step[2], step[3] + 3, Ground.GRASS, 0.2);
        }
        chestOnTop(d, cx - 31, cz - 15, 1);
        landingOnTop(d, cx - 33, cz - 17);
        chestOnTop(d, cx - 41, cz - 31, 1);
        tree(d, cx - 43, top(d, cx - 43, cz - 33), cz - 33, 4, true);
        chestOnTop(d, cx - 27, cz - 45, 2);
        landingOnTop(d, cx - 29, cz - 47);
        temple(d, cx - 44, cz - 58);
    }

    /** The temple on the highest islet at (x, z): a floor of quartz, four pillars, a roof of slabs, a chest (tier 3) on an emerald block. */
    private static void temple(Design d, int x, int z) {
        int g = top(d, x, z);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 <= 20 && d.plan.at(x + dx, g, z + dz) != null) {
                    d.set(x + dx, g, z + dz, Material.QUARTZ_BLOCK, r2 > 12 ? 1 : 0);
                    d.clear(x + dx, g + 1, z + dz, x + dx, g + 1, z + dz);
                }
                if (r2 <= 18) {
                    d.set(x + dx, g + 5, z + dz, Material.STEP, 7);
                }
            }
        }
        for (int sx = -3; sx <= 3; sx += 6) {
            for (int sz = -3; sz <= 3; sz += 6) {
                d.fill(x + sx, g + 1, z + sz, x + sx, g + 4, z + sz, Material.QUARTZ_BLOCK, 2);
            }
        }
        d.set(x, g + 5, z, Material.SEA_LANTERN);
        d.set(x, g, z, Material.EMERALD_BLOCK);
        d.chest(x, g + 1, z, 3);
        d.keepClear(x, z, 6);
    }

    // --- Islets -------------------------------------------------------------------------------------

    /**
     * The islets: four around the Citadel (bridged, tier 1), four outposts on the way to the regions of
     * the axes (two watch towers with a chest of tier 2), eight on the diagonals (tier 1 on four), eight
     * between the regions (two under a shrine in the sky, tier 3).
     */
    private static void islets(Design d) {
        Ground[] outposts = {Ground.GRASS, Ground.GRASS, Ground.STONE, Ground.SNOW};
        for (int k = 0; k < 4; k++) {
            int ax = AXES[k][0];
            int az = AXES[k][1];
            int sx = -az;
            int sz = ax;
            int x = ax * INNER;
            int z = az * INNER;
            islet(d, x, z, 6, Ground.GRASS);
            d.landing(x, Y, z);
            d.chest(x + 3 * sx, Y, z + 3 * sz, 1);
            tree(d, x - 3 * sx, FLOOR, z - 3 * sz, 5, k % 2 == 1);
            x = ax * OUTPOST;
            z = az * OUTPOST;
            islet(d, x, z, 5, outposts[k]);
            if (k % 2 == 1) {
                watchTower(d, x, z);
            } else {
                d.chest(x + 2 * sx, Y, z + 2 * sz, 1);
            }
            d.landing(x - 2 * sx, Y, z - 2 * sz);
        }
        Ground[] diagonals = {Ground.SAND, Ground.GRASS, Ground.GRASS, Ground.EMBER};
        for (int k = 0; k < 4; k++) {
            for (int far = 0; far <= 1; far++) {
                int reach = far == 0 ? STEP : STEP_FAR;
                int x = DIAGONALS[k][0] * reach;
                int z = DIAGONALS[k][1] * reach;
                islet(d, x, z, 5, diagonals[k]);
                d.landing(x, Y, z);
                if ((k + far) % 2 == 0) {
                    d.chest(x + 2, Y, z - 1, 1);
                }
                decor(d, x - 2, z + 2, diagonals[k]);
            }
        }
        Ground[] outers = {Ground.GRASS, Ground.SAND, Ground.GRASS, Ground.STONE, Ground.STONE, Ground.SNOW, Ground.SNOW,
                Ground.EMBER};
        int[] tiers = {1, 3, 2, 1, 1, 3, 2, 1};
        for (int k = 0; k < 8; k++) {
            double angle = Math.toRadians(22.5 + 45 * k);
            int x = (int) Math.round(OUTER * Math.cos(angle));
            int z = (int) Math.round(OUTER * Math.sin(angle));
            islet(d, x, z, 6, outers[k]);
            d.landing(x, Y, z);
            if (tiers[k] == 3) {
                shrine(d, x, z);
            } else {
                d.chest(x + 2, Y, z + 2, tiers[k]);
            }
            decor(d, x - 3, z - 2, outers[k]);
        }
    }

    /** Something on an islet at (x, z), by its ground: a palm, a spruce, a boulder, a spike or a tree. */
    private static void decor(Design d, int x, int z, Ground ground) {
        int g = top(d, x, z);
        switch (ground) {
            case SAND:
                palm(d, x, g, z, 5);
                break;
            case SNOW:
                spruce(d, x, g, z, 5);
                break;
            case STONE:
                boulder(d, x, g, z);
                break;
            case EMBER:
                spike(d, x, z, 3);
                break;
            default:
                tree(d, x, g, z, 5, d.random.nextBoolean());
        }
    }

    /** A watch tower on an islet at (x, z): four posts, a deck with a rail, a ladder on its south side, a chest (tier 2) on the deck. */
    private static void watchTower(Design d, int x, int z) {
        int deck = Y + 5;
        for (int[] post : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}, {0, 1}}) {
            d.fill(x + post[0], Y, z + post[1], x + post[0], deck - 1, z + post[1], Material.LOG, 1);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                d.set(x + dx, deck, z + dz, Material.WOOD, 1);
                if ((dx != 0 || dz != 0) && !(dx == 0 && dz == 1)) {
                    d.set(x + dx, deck + 1, z + dz, Material.FENCE);
                }
            }
        }
        for (int y = Y; y <= deck; y++) {
            d.set(x, y, z + 2, Material.LADDER, 3);
        }
        d.chest(x, deck + 1, z, 2);
    }

    /** A shrine in the sky over (x, z): a disc of quartz, an emerald block under its chest (tier 3), four pillars lit on top. */
    private static void shrine(Design d, int x, int z) {
        int floor = FLOOR + SHRINE_ABOVE;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > 10) {
                    continue;
                }
                d.set(x + dx, floor, z + dz, Material.QUARTZ_BLOCK, r2 >= 5 ? 1 : 0);
                if (r2 <= 5) {
                    d.set(x + dx, floor - 1, z + dz, Material.QUARTZ_BLOCK, 0);
                }
                if (r2 <= 2) {
                    d.set(x + dx, floor - 2, z + dz, Material.GLOWSTONE);
                }
            }
        }
        d.set(x, floor - 3, z, Material.QUARTZ_BLOCK, 2);
        d.set(x, floor, z, Material.EMERALD_BLOCK);
        for (int[] pillar : new int[][] {{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
            d.fill(x + pillar[0], floor + 1, z + pillar[1], x + pillar[0], floor + 2, z + pillar[1], Material.QUARTZ_BLOCK, 2);
            d.set(x + pillar[0], floor + 3, z + pillar[1], Material.SEA_LANTERN);
        }
        d.chest(x, floor + 1, z, 3);
    }

    // --- Trees, rocks, flowers ----------------------------------------------------------------------

    /** An oak (or a birch) on the ground at (x, y, z): its trunk over it, a round crown of leaves that never fall. */
    static void tree(Design d, int x, int y, int z, int height, boolean birch) {
        int crown = y + height;
        for (int ly = crown - 2; ly <= crown + 1; ly++) {
            int radius = ly >= crown ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                    if (corner && (radius == 1 || d.random.nextBoolean())) {
                        continue;
                    }
                    d.add(x + dx, ly, z + dz, Material.LEAVES, (birch ? 2 : 0) | 4);
                }
            }
        }
        for (int i = 1; i <= height; i++) {
            d.set(x, y + i, z, Material.LOG, birch ? 2 : 0);
        }
    }

    /** A spruce on the ground at (x, y, z): rings of leaves, wider down its trunk. */
    static void spruce(Design d, int x, int y, int z, int height) {
        int top = y + height;
        d.add(x, top + 1, z, Material.LEAVES, 1 | 4);
        for (int i = 0; i <= height - 3; i++) {
            int radius = i == 0 ? 1 : 1 + (i % 2) + i / 3;
            radius = Math.min(radius, 3);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= radius) {
                        d.add(x + dx, top - i, z + dz, Material.LEAVES, 1 | 4);
                    }
                }
            }
        }
        for (int i = 1; i <= height; i++) {
            d.set(x, y + i, z, Material.LOG, 1);
        }
    }

    /** A palm on the ground at (x, y, z): a trunk of jungle wood, its fronds falling at their ends. */
    static void palm(Design d, int x, int y, int z, int height) {
        int top = y + height;
        for (int i = 1; i <= height; i++) {
            d.set(x, y + i, z, Material.LOG, 3);
        }
        d.add(x, top + 1, z, Material.LEAVES, 3 | 4);
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] way : ways) {
            for (int i = 1; i <= 3; i++) {
                d.add(x + way[0] * i, i == 3 ? top - 1 : top, z + way[1] * i, Material.LEAVES, 3 | 4);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                d.add(x + sx, top, z + sz, Material.LEAVES, 3 | 4);
            }
        }
    }

    /** A boulder of mossy stone on the ground at (x, ground, z). */
    private static void boulder(Design d, int x, int ground, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 2; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + dy <= 3) {
                        d.add(x + dx, ground + dy, z + dz, d.random.nextBoolean() ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE,
                                0);
                    }
                }
            }
        }
    }

    /** Sand and gravel left over nothing (a cave, a tunnel dug under them) become stone that holds. */
    private static void settle(Design d) {
        List<Long> keys = new ArrayList<>(d.plan.blocks.keySet());
        for (long key : keys) {
            CtfMaps.Piece piece = d.plan.blocks.get(key);
            if (piece.material != Material.SAND && piece.material != Material.GRAVEL) {
                continue;
            }
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            if (d.plan.at(x, y - 1, z) == null) {
                d.set(x, y, z, piece.material == Material.SAND ? Material.SANDSTONE : Material.COBBLESTONE);
            }
        }
    }

    /** Grass, flowers and dead bushes where the ground is free, never on the places kept free. */
    private static void decorate(Design d) {
        List<Long> keys = new ArrayList<>(d.plan.blocks.keySet());
        for (long key : keys) {
            CtfMaps.Piece piece = d.plan.blocks.get(key);
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            if (d.plan.at(x, y + 1, z) != null || d.reserved.contains(Instance.key(x, y + 1, z)) || y + 1 > BUILD_LIMIT) {
                continue;
            }
            int roll = d.random.nextInt(100);
            if (piece.material == Material.GRASS) {
                if (roll < 9) {
                    d.set(x, y + 1, z, Material.LONG_GRASS, 1);
                } else if (roll < 11) {
                    d.set(x, y + 1, z, Material.YELLOW_FLOWER);
                } else if (roll < 13) {
                    d.set(x, y + 1, z, Material.RED_ROSE, FLOWERS[d.random.nextInt(FLOWERS.length)]);
                }
            } else if (piece.material == Material.SAND && roll < 2) {
                d.set(x, y + 1, z, Material.DEAD_BUSH);
            }
        }
    }
}
