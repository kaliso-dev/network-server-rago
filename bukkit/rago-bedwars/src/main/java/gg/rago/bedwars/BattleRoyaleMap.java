package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;

/**
 * The map of the Battle Royale (Abel, 12/12: « De 4 a 16 joueurs comme une partie de bedwars, non
 * pas sur une map bedwars, a toi de créé une map »): the Rago Isles, an original map made by the
 * plugin the first time a mode plays it (as the map of Tower Fast), for 4 to 16 players. Islands
 * over the void, their tops all at {@link #FLOOR}:
 *
 * <ul>
 *   <li>in the middle, <b>the Crown</b>: a ruined castle, its walls, its four towers and its keep,
 *       the best chest of the map on the roof of the keep, right under the platform of the wait;</li>
 *   <li>around it, eight islands of their own, each a place to land: the Frost Spires (east, ice
 *       crystals and a grotto), the Village (four houses around a well), the Mine (south, a shaft down
 *       to a chamber), the Sun Temple (a pyramid of sandstone), the Ruins (west), the Sky Docks (an
 *       airship at its pier), the Lighthouse (north) and the Farm (a barn and a windmill);</li>
 *   <li>sixteen islets between them, as stepping stones: a bridge from the Crown to four of them,
 *       the rest to bridge; over two islets of the ring, a shrine in the sky with a chest of the best
 *       loot, to tower up to.</li>
 * </ul>
 *
 * <p>The game puts the loot chests: {@link #CHESTS} (tier 1) in the buildings and on islets, the
 * diamonds of the map (tier 2) at the tops and in the depths, its emeralds (tier 3) on the keep and
 * the two shrines. The zone closes on one of the {@link #MIDDLES} (the Crown and the eight islands),
 * where the supply drops fall; a glider about to miss the islands is put down on the nearest of the
 * {@link #LANDINGS}. The platform of the wait hangs {@value #SKY_ABOVE} blocks over the build limit,
 * over the Crown, sixteen spawns around its middle (a colour each). Made with a fixed seed: the same
 * map each time. The design is a starting value, to confirm with Abel.
 */
final class BattleRoyaleMap {

    static final String WORLD = "RagoIsles";
    /** The points of the map kept besides those of Bed Wars (apparitions: in its bedwars.yml). */
    static final String CHESTS = "Chests";
    static final String MIDDLES = "Middles";
    static final String LANDINGS = "Landings";
    /** The top of the islands: players stand one block over it. */
    static final int FLOOR = 64;
    static final int Y = FLOOR + 1;
    /**
     * The eight islands around the Crown: their middles this far from the middle of the map (those on
     * the diagonals at {@link #DIAGONAL} on each axis). Four blocks of void at least between an island
     * and an islet: to bridge, or to tower.
     */
    static final int RING = 62;
    static final int DIAGONAL = 44;
    /** The islets between the Crown and the eight islands, and those between the eight islands. */
    static final int INNER = 37;
    static final int OUTER = 66;
    /** The shrines in the sky: their floor this high over the islets under them. */
    static final int SHRINE_ABOVE = 14;
    /** No block over this height (the anti-tower)... */
    static final int BUILD_LIMIT = FLOOR + 40;
    /** ...and the void kills under this one. */
    static final int VOID_Y = FLOOR - 40;
    /** The floor of the platform of the wait, this high over the build limit... */
    static final int SKY_ABOVE = 30;
    static final int SKY = BUILD_LIMIT + SKY_ABOVE;
    /** ...its spawns on a ring of this radius around its middle. */
    static final int SKY_RING = 5;
    static final int SPECTATORS_ABOVE = 12;
    /** The seed of the map (the day of Abel's word): the same map each time it is made. */
    private static final long SEED = 1212L;
    /** The flowers of the grass (poppy, azure bluet, red tulip, white tulip, oxeye daisy). */
    private static final int[] FLOWERS = {0, 3, 4, 6, 8};

    /** The ground of an island: its top and what is under it. */
    enum Ground {
        GRASS, SAND, SNOW, STONE
    }

    private BattleRoyaleMap() {
    }

    /** True for the map of the Battle Royale: only its modes play on it, from the platform in the sky. */
    static boolean isBattleRoyaleMap(String world) {
        return WORLD.equalsIgnoreCase(world);
    }

    /** The blocks of the map. */
    static CtfMaps.Plan plan() {
        return design().plan;
    }

    /**
     * The points of the map: sixteen teams (a colour each) waiting on the platform in the sky, their
     * bed point its middle; the chests, middles and landings of the islands.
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
            // looking out, at the islands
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
        crown(d);
        frost(d, RING, 0);
        village(d, DIAGONAL, DIAGONAL);
        mine(d, 0, RING);
        temple(d, -DIAGONAL, DIAGONAL);
        ruins(d, -RING, 0);
        docks(d, -DIAGONAL, -DIAGONAL);
        lighthouse(d, 0, -RING);
        farm(d, DIAGONAL, -DIAGONAL);
        innerIslets(d);
        outerIslets(d);
        // a bridge from each gate of the Crown to the islet in front of it; the rest is to bridge
        bridge(d, 0, 0, INNER, 0);
        bridge(d, 0, 0, 0, INNER);
        bridge(d, 0, 0, -INNER, 0);
        bridge(d, 0, 0, 0, -INNER);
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
            MapPoint point = new MapPoint(x + 0.5, y, z + 0.5, 0f, 0f);
            (tier == 1 ? chests : tier == 2 ? diamonds : emeralds).add(point);
        }

        /** A middle of the zone at (x, z), where a supply drop falls: on the ground, open to the sky. */
        void middle(int x, int z) {
            reserved.add(Instance.key(x, Y, z));
            middles.add(new MapPoint(x + 0.5, Y, z + 0.5, 0f, 0f));
        }

        /** A place where a glider is put down: the feet at (x, y, z). */
        void landing(int x, int y, int z) {
            reserved.add(Instance.key(x, y, z));
            reserved.add(Instance.key(x, y + 1, z));
            landings.add(new MapPoint(x + 0.5, y, z + 0.5, 0f, 0f));
        }
    }

    // --- Islands --------------------------------------------------------------------------------------

    /**
     * An island around (cx, cz): its top at top, its edge this far from its middle (wavier the rougher
     * it is), its body down to depth blocks under its middle and thinner toward its edge, a few tips
     * hanging under it.
     */
    static void island(Design d, int cx, int cz, int radius, int top, int depth, Ground ground, double rough) {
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
                int length = 1 + (int) Math.round((depth - 1) * Math.pow(1 - t * t, 0.8)) + random.nextInt(2);
                if (t < 0.7 && random.nextInt(12) == 0) {
                    length += 2 + random.nextInt(4);
                }
                // two blocks at least: sand and gravel never stand on the void
                column(d, cx + dx, cz + dz, top, Math.max(2, length), ground);
            }
        }
    }

    /** A column of an island: its top, three blocks under it, then rock with a few ores. */
    private static void column(Design d, int x, int z, int top, int length, Ground ground) {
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
                    default:
                        d.set(x, y, z, Material.GRASS);
                }
            } else if (i <= 3) {
                d.set(x, y, z, ground == Ground.SAND ? Material.SANDSTONE : ground == Ground.STONE ? Material.STONE : Material.DIRT);
            } else {
                int roll = random.nextInt(200);
                if (roll < 6) {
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

    /** An islet: a small island, wavy. */
    private static void islet(Design d, int x, int z, int radius, Ground ground) {
        island(d, x, z, radius, FLOOR, radius + 3, ground, 0.2);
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

    // --- The Crown --------------------------------------------------------------------------------

    /** The Crown: the island in the middle, its ruined castle and its keep. */
    private static void crown(Design d) {
        island(d, 0, 0, 22, FLOOR, 26, Ground.GRASS, 0.1);
        // the paths: old stone bricks from the edge of the island through the gates to the keep, three wide
        for (int i = -26; i <= 26; i++) {
            for (int w = -1; w <= 1; w++) {
                d.pave(i, w, Material.SMOOTH_BRICK, oldBrick(d.random));
                d.pave(w, i, Material.SMOOTH_BRICK, oldBrick(d.random));
            }
        }
        int wall = 13;
        // the curtain wall: six high with its battlements, a gate four high in the middle of each side, two breaches
        for (int a = -wall; a <= wall; a++) {
            int[][] sides = {{a, -wall}, {wall, a}, {-a, wall}, {-wall, -a}};
            for (int s = 0; s < sides.length; s++) {
                int x = sides[s][0];
                int z = sides[s][1];
                boolean breach = (s == 0 && a >= 5 && a <= 8) || (s == 2 && a >= 4 && a <= 6);
                int height = breach ? 2 + Math.abs(a) % 2 : 6;
                boolean gate = Math.abs(a) <= 1;
                for (int y = Y; y < Y + height; y++) {
                    if (!(gate && y < Y + 4)) {
                        d.set(x, y, z, Material.SMOOTH_BRICK, oldBrick(d.random));
                    }
                }
                if (!breach && (a & 1) == 0) {
                    d.set(x, Y + height, z, Material.SMOOTH_BRICK, oldBrick(d.random));
                }
            }
        }
        // the four towers at its corners: the north-west and south-east ones open on top, the others under a red roof
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                cornerTower(d, sx * wall, sz * wall, sx, sz, sx == sz);
            }
        }
        keep(d);
        // the courtyard: two oaks, a chest
        tree(d, 8, FLOOR, -8, 5, false);
        tree(d, -8, FLOOR, -8, 5, false);
        d.chest(-9, Y, 9, 1);
        d.middle(0, 9);
        d.landing(0, Y, -9);
        d.landing(9, Y, 0);
    }

    /** Stone bricks as an old castle has them: some mossy, some cracked. */
    private static int oldBrick(Random random) {
        int roll = random.nextInt(10);
        return roll < 7 ? 0 : roll < 9 ? 1 : 2;
    }

    /**
     * A round tower at a corner of the castle, ten high, on a footing under the edge of the island.
     * Open: a door from the courtyard, a ladder up to its top, a chest of tier 2 there between its
     * battlements. Else a red roof.
     */
    private static void cornerTower(Design d, int tx, int tz, int sx, int sz, boolean open) {
        int top = Y + 9;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > 10) {
                    continue;
                }
                for (int y = FLOOR; y >= FLOOR - 4; y--) {
                    d.add(tx + dx, y, tz + dz, Material.STONE, 0);
                }
                d.set(tx + dx, FLOOR, tz + dz, Material.SMOOTH_BRICK, 0);
                for (int y = Y; y <= top; y++) {
                    if (r2 <= 2 && y < top) {
                        d.clear(tx + dx, y, tz + dz, tx + dx, y, tz + dz);
                    } else {
                        d.set(tx + dx, y, tz + dz, Material.SMOOTH_BRICK, oldBrick(d.random));
                    }
                }
                if (open && r2 >= 7 && ((dx + dz) & 1) == 0) {
                    d.set(tx + dx, top + 1, tz + dz, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        if (open) {
            // the door, from the courtyard
            d.clear(tx - 3 * sx, Y, tz - sz, tx - 2 * sx, Y + 1, tz - sz);
            for (int y = Y; y <= top; y++) {
                d.set(tx + sx, y, tz, Material.LADDER, sx > 0 ? 4 : 5);
            }
            d.chest(tx - sx, top + 1, tz - sz, 2);
        } else {
            for (int layer = 0; layer < 4; layer++) {
                int radius = 3 - layer;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx * dx + dz * dz <= radius * radius + radius) {
                            d.set(tx + dx, top + 1 + layer, tz + dz, Material.STAINED_CLAY, 14);
                        }
                    }
                }
            }
        }
    }

    /**
     * The keep: 11 by 11, sixteen high, two floors and a roof with battlements, a door in each side,
     * windows of iron bars, a ladder up its west wall. A chest of tier 1 on its ground floor, one of
     * tier 2 on its second floor, the best of the map (tier 3) on its roof.
     */
    private static void keep(Design d) {
        int k = 5;
        int roof = Y + 16;
        for (int y = FLOOR; y <= roof; y++) {
            for (int x = -k; x <= k; x++) {
                for (int z = -k; z <= k; z++) {
                    boolean edge = Math.abs(x) == k || Math.abs(z) == k;
                    if (y == FLOOR) {
                        d.set(x, y, z, Material.SMOOTH_BRICK, edge ? 0 : 3);
                    } else if (edge) {
                        boolean corner = Math.abs(x) == k && Math.abs(z) == k;
                        d.set(x, y, z, Material.SMOOTH_BRICK, corner ? 3 : oldBrick(d.random));
                    } else if (y == Y + 5 || y == Y + 10) {
                        d.set(x, y, z, Material.WOOD, 1);
                    } else if (y == roof) {
                        d.set(x, y, z, Material.SMOOTH_BRICK, 0);
                    } else {
                        d.clear(x, y, z, x, y, z);
                    }
                }
            }
        }
        for (int x = -k; x <= k; x++) {
            for (int z = -k; z <= k; z++) {
                if ((Math.abs(x) == k || Math.abs(z) == k) && ((x + z) & 1) == 0) {
                    d.set(x, roof + 1, z, Material.SMOOTH_BRICK, 0);
                }
            }
        }
        int[][] sides = {{0, -k}, {k, 0}, {0, k}, {-k, 0}};
        for (int[] side : sides) {
            d.clear(side[0], Y, side[1], side[0], Y + 1, side[1]);
            d.set(side[0], Y + 7, side[1], Material.IRON_FENCE);
            d.set(side[0], Y + 12, side[1], Material.IRON_FENCE);
        }
        for (int y : new int[] {Y + 5, Y + 10}) {
            d.set(2, y, -2, Material.GLOWSTONE);
            d.set(-2, y, -2, Material.GLOWSTONE);
            d.set(2, y, 2, Material.GLOWSTONE);
        }
        for (int y = Y; y <= roof; y++) {
            d.set(-k + 1, y, 2, Material.LADDER, 5);
        }
        d.chest(3, Y, -3, 1);
        d.chest(3, Y + 11, 3, 2);
        d.chest(0, roof + 1, 0, 3);
    }

    // --- The eight islands ------------------------------------------------------------------------

    /** The Frost Spires: snow, crystals of ice, a grotto open to the west with a chest of tier 2 at its back. */
    private static void frost(Design d, int cx, int cz) {
        island(d, cx, cz, 12, FLOOR, 18, Ground.SNOW, 0.15);
        int gx = cx + 3;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = 0; dy <= 6; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double r = Math.sqrt(dx * dx + dy * dy * 1.4 + dz * dz);
                    if (r > 5.5) {
                        continue;
                    }
                    if (r > 4) {
                        d.set(gx + dx, Y + dy, cz + dz, d.random.nextInt(3) == 0 ? Material.PACKED_ICE : Material.SNOW_BLOCK);
                    } else {
                        d.clear(gx + dx, Y + dy, cz + dz, gx + dx, Y + dy, cz + dz);
                    }
                }
            }
        }
        d.clear(gx - 6, Y, cz, gx - 4, Y + 1, cz);
        d.set(gx, Y + 4, cz, Material.SEA_LANTERN);
        d.chest(gx + 2, Y, cz, 2);
        spike(d, cx - 4, cz - 7, 11);
        spike(d, cx + 5, cz + 7, 13);
        spike(d, cx - 7, cz + 5, 8);
        spike(d, cx + 7, cz - 5, 9);
        spruce(d, cx - 1, FLOOR, cz + 9, 6);
        spruce(d, cx + 1, FLOOR, cz - 9, 5);
        d.chest(cx - 5, Y, cz - 3, 1);
        d.middle(cx - 8, cz);
        d.landing(cx - 6, Y, cz + 2);
    }

    /** A crystal of ice: a spike this high, wide at its foot, light blue glass at its heart and its tip. */
    private static void spike(Design d, int x, int z, int height) {
        for (int i = 0; i < height; i++) {
            int radius = i < height / 3 ? 2 : i < 2 * height / 3 ? 1 : 0;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > radius) {
                        continue;
                    }
                    boolean glass = (dx == 0 && dz == 0 && i > 1) || i >= height - 2;
                    d.set(x + dx, Y + i, z + dz, glass ? Material.STAINED_GLASS : Material.PACKED_ICE, glass ? 3 : 0);
                }
            }
        }
    }

    /** The Village: four houses around a well, gravel paths, lamps; a chest of tier 1 in each house. */
    private static void village(Design d, int cx, int cz) {
        island(d, cx, cz, 13, FLOOR, 16, Ground.GRASS, 0.1);
        for (int i = -12; i <= 12; i++) {
            d.pave(cx + i, cz, Material.GRAVEL, 0);
            d.pave(cx, cz + i, Material.GRAVEL, 0);
        }
        // the well: water three deep in a ring of cobblestone, four posts and a roof of oak slabs
        d.fill(cx - 1, Y, cz - 1, cx + 1, Y, cz + 1, Material.COBBLESTONE, 0);
        d.fill(cx, FLOOR - 1, cz, cx, Y, cz, Material.STATIONARY_WATER, 0);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                d.fill(cx + sx, Y + 1, cz + sz, cx + sx, Y + 2, cz + sz, Material.FENCE, 0);
            }
        }
        d.fill(cx - 1, Y + 3, cz - 1, cx + 1, Y + 3, cz + 1, Material.WOOD_STEP, 0);
        house(d, cx - 8, cz - 8, true, Material.WOOD, 0, Material.STAINED_CLAY, 14);
        house(d, cx + 4, cz - 8, true, Material.WOOD, 2, Material.WOOD, 5);
        house(d, cx - 8, cz + 4, false, Material.WOOD, 2, Material.WOOD, 5);
        house(d, cx + 4, cz + 4, false, Material.WOOD, 0, Material.STAINED_CLAY, 14);
        lamp(d, cx - 3, cz - 3);
        lamp(d, cx + 3, cz + 3);
        tree(d, cx + 11, FLOOR, cz - 2, 5, false);
        tree(d, cx - 2, FLOOR, cz + 11, 6, true);
        d.middle(cx - 3, cz + 1);
        d.landing(cx + 3, Y, cz - 2);
    }

    /**
     * A house of 5 by 5 from (x0, z0): a row of cobblestone, walls of planks between logs, a window
     * on each side, a pyramid roof, its door to the south (or the north), a chest of tier 1 at its back.
     */
    private static void house(Design d, int x0, int z0, boolean doorSouth, Material walls, int wallData, Material roof,
            int roofData) {
        for (int y = Y; y <= Y + 3; y++) {
            for (int x = x0; x <= x0 + 4; x++) {
                for (int z = z0; z <= z0 + 4; z++) {
                    boolean edgeX = x == x0 || x == x0 + 4;
                    boolean edgeZ = z == z0 || z == z0 + 4;
                    if (!edgeX && !edgeZ) {
                        d.clear(x, y, z, x, y, z);
                    } else if (edgeX && edgeZ) {
                        d.set(x, y, z, Material.LOG, 0);
                    } else {
                        d.set(x, y, z, y == Y ? Material.COBBLESTONE : walls, y == Y ? 0 : wallData);
                    }
                }
            }
        }
        d.fill(x0 + 1, FLOOR, z0 + 1, x0 + 3, FLOOR, z0 + 3, Material.WOOD, 0);
        for (int layer = 0; layer < 4; layer++) {
            int inset = layer - 1;
            d.fill(x0 + inset, Y + 4 + layer, z0 + inset, x0 + 4 - inset, Y + 4 + layer, z0 + 4 - inset, roof, roofData);
        }
        d.set(x0 + 2, Y + 4, z0 + 2, Material.GLOWSTONE);
        int door = doorSouth ? z0 + 4 : z0;
        int back = doorSouth ? z0 + 1 : z0 + 3;
        d.clear(x0 + 2, Y, door, x0 + 2, Y + 1, door);
        d.set(x0, Y + 1, z0 + 2, Material.THIN_GLASS);
        d.set(x0 + 4, Y + 1, z0 + 2, Material.THIN_GLASS);
        d.set(x0 + 2, Y + 1, doorSouth ? z0 : z0 + 4, Material.THIN_GLASS);
        d.chest(x0 + 2, Y, back, 1);
    }

    /** A lamp post: a fence, glowstone on it. */
    private static void lamp(Design d, int x, int z) {
        d.fill(x, Y, z, x, Y + 1, z, Material.FENCE, 0);
        d.set(x, Y + 2, z, Material.GLOWSTONE);
    }

    /**
     * The Mine: a rocky hill, a smithy (a chest of tier 1), and a shaft with a ladder down to a
     * chamber of ores deep in the island, a chest of tier 2 there.
     */
    private static void mine(Design d, int cx, int cz) {
        island(d, cx, cz, 13, FLOOR, 22, Ground.STONE, 0.12);
        // the hill, to the south
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz) / 6.5;
                int height = (int) Math.round(5 * (1 - r * r));
                for (int y = 1; y <= height; y++) {
                    if (d.plan.at(cx + 2 + dx, FLOOR, cz + 7 + dz) == null) {
                        break;
                    }
                    int roll = d.random.nextInt(10);
                    Material rock = y == height && roll < 3 ? Material.GRAVEL : roll < 6 ? Material.STONE : Material.COBBLESTONE;
                    d.set(cx + 2 + dx, FLOOR + y, cz + 7 + dz, rock, rock == Material.STONE && roll == 5 ? 5 : 0);
                }
            }
        }
        // the chamber: 9 by 9, four high, its walls of ores, glowstone in its ceiling, beams, rails
        int floor = FLOOR - 10;
        Material[] ores = {Material.IRON_ORE, Material.GOLD_ORE, Material.DIAMOND_ORE, Material.REDSTONE_ORE,
            Material.LAPIS_ORE, Material.COAL_ORE};
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int z = cz - 4; z <= cz + 6; z++) {
                for (int y = floor; y <= floor + 5; y++) {
                    boolean inside = x > cx - 5 && x < cx + 5 && z > cz - 4 && z < cz + 6 && y > floor && y < floor + 5;
                    if (inside) {
                        d.clear(x, y, z, x, y, z);
                    } else if (d.random.nextInt(4) == 0) {
                        d.set(x, y, z, ores[d.random.nextInt(ores.length)]);
                    } else {
                        d.set(x, y, z, Material.STONE, d.random.nextInt(3) == 0 ? 5 : 0);
                    }
                }
            }
        }
        for (int[] spot : new int[][] {{cx - 2, cz}, {cx + 2, cz + 3}, {cx, cz + 4}}) {
            d.set(spot[0], floor + 5, spot[1], Material.GLOWSTONE);
        }
        for (int z : new int[] {cz - 1, cz + 3}) {
            d.fill(cx - 4, floor + 1, z, cx - 4, floor + 3, z, Material.FENCE, 0);
            d.fill(cx + 4, floor + 1, z, cx + 4, floor + 3, z, Material.FENCE, 0);
            d.fill(cx - 4, floor + 4, z, cx + 4, floor + 4, z, Material.WOOD, 0);
        }
        d.fill(cx - 3, floor + 1, cz + 1, cx + 3, floor + 1, cz + 1, Material.RAILS, 1);
        d.chest(cx + 3, floor + 1, cz + 5, 2);
        // the shaft: 3 by 3 from the top down to the chamber, its ladder on its north side, a frame of logs over it
        d.clear(cx - 1, floor + 5, cz - 3, cx + 1, FLOOR, cz - 1);
        for (int y = floor + 1; y <= FLOOR; y++) {
            d.set(cx, y, cz - 3, Material.LADDER, 3);
        }
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -4; sz <= 0; sz += 4) {
                d.fill(cx + sx, Y, cz + sz, cx + sx, Y + 2, cz + sz, Material.LOG, 0);
            }
        }
        d.fill(cx - 2, Y + 3, cz - 4, cx + 2, Y + 3, cz - 4, Material.LOG, 4);
        d.fill(cx - 2, Y + 3, cz, cx + 2, Y + 3, cz, Material.LOG, 4);
        // the smithy: four posts and a roof of slabs over an anvil, a furnace, a table, a cauldron
        int sx0 = cx + 4;
        int sz0 = cz - 7;
        for (int x : new int[] {sx0, sx0 + 4}) {
            for (int z : new int[] {sz0, sz0 + 4}) {
                d.fill(x, Y, z, x, Y + 2, z, Material.LOG, 0);
            }
        }
        d.fill(sx0, Y + 3, sz0, sx0 + 4, Y + 3, sz0 + 4, Material.STEP, 3);
        d.fill(sx0 + 1, FLOOR, sz0 + 1, sx0 + 3, FLOOR, sz0 + 3, Material.COBBLESTONE, 0);
        d.set(sx0 + 1, Y, sz0 + 1, Material.ANVIL, 0);
        d.set(sx0 + 3, Y, sz0 + 1, Material.FURNACE, 3);
        d.set(sx0 + 3, Y, sz0 + 3, Material.WORKBENCH);
        d.set(sx0 + 1, Y, sz0 + 3, Material.CAULDRON);
        d.chest(sx0 + 2, Y, sz0 + 1, 1);
        d.middle(cx - 6, cz - 5);
        d.landing(cx - 5, Y, cz - 1);
    }

    /**
     * The Sun Temple: sand, cacti and palms around a pyramid of sandstone, its stairs on the north
     * side up to a shrine on its top (a chest of tier 2 on gold), a room in its heart (a chest of tier
     * 1), its way in from the east.
     */
    private static void temple(Design d, int cx, int cz) {
        island(d, cx, cz, 13, FLOOR, 16, Ground.SAND, 0.12);
        int px = cx + 1;
        int pz = cz + 1;
        for (int tier = 0; tier < 4; tier++) {
            int half = 5 - tier;
            int y = Y + tier * 2;
            d.fill(px - half, y, pz - half, px + half, y, pz + half, Material.SANDSTONE, 2);
            d.fill(px - half, y + 1, pz - half, px + half, y + 1, pz + half, Material.SANDSTONE, 1);
            d.fill(px - half + 1, y + 1, pz - half + 1, px + half - 1, y + 1, pz + half - 1, Material.SANDSTONE, 0);
        }
        int top = Y + 7;
        // the stairs, up the north side
        for (int i = 0; i < 8; i++) {
            int z = pz - 9 + i;
            for (int x = px - 1; x <= px + 1; x++) {
                if (i > 0) {
                    d.fill(x, Y, z, x, Y + i - 1, z, Material.SANDSTONE, 0);
                }
                d.set(x, Y + i, z, Material.SANDSTONE_STAIRS, 2);
                d.clear(x, Y + i + 1, z, x, Y + i + 2, z);
            }
        }
        // the shrine on the top
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                d.fill(px + sx, top + 1, pz + sz, px + sx, top + 3, pz + sz, Material.SANDSTONE, 1);
            }
        }
        d.fill(px - 2, top + 4, pz - 2, px + 2, top + 4, pz + 2, Material.STEP, 1);
        d.set(px, top, pz, Material.GOLD_BLOCK);
        d.chest(px, top + 1, pz, 2);
        // the room in its heart, its way in from the east
        d.clear(px - 1, Y, pz - 1, px + 1, Y + 2, pz + 1);
        d.clear(px + 2, Y, pz, px + 5, Y + 1, pz);
        d.fill(px - 1, FLOOR, pz - 1, px + 5, FLOOR, pz + 1, Material.SANDSTONE, 2);
        d.set(px, Y + 3, pz, Material.GLOWSTONE);
        d.chest(px - 1, Y, pz, 1);
        cactus(d, cx - 8, cz + 3, 3);
        cactus(d, cx - 5, cz - 8, 2);
        cactus(d, cx + 8, cz - 3, 3);
        palm(d, cx - 7, FLOOR, cz - 4, 6);
        palm(d, cx + 7, FLOOR, cz + 8, 5);
        d.middle(cx - 7, cz + 6);
        d.landing(cx - 7, Y, cz + 2);
    }

    /** A cactus this high, on the sand. */
    private static void cactus(Design d, int x, int z, int height) {
        d.fill(x, Y, z, x, Y + height - 1, z, Material.CACTUS, 0);
    }

    /**
     * The Ruins: the broken walls of an old hall, its columns, an arch to the east, cobwebs in two
     * corners, a dead tree; two chests of tier 1.
     */
    private static void ruins(Design d, int cx, int cz) {
        island(d, cx, cz, 13, FLOOR, 16, Ground.GRASS, 0.15);
        int x1 = cx - 5;
        int x2 = cx + 5;
        int z1 = cz - 4;
        int z2 = cz + 4;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                if (!edge) {
                    int roll = d.random.nextInt(10);
                    d.set(x, FLOOR, z, roll < 4 ? Material.SMOOTH_BRICK : roll < 7 ? Material.MOSSY_COBBLESTONE
                            : roll < 9 ? Material.GRAVEL : Material.GRASS, roll < 2 ? 1 : roll < 4 ? 2 : 0);
                    continue;
                }
                // the doorways, in the middle of each side; elsewhere from one to four high
                if ((z == cz && (x == x1 || x == x2)) || (x == cx && (z == z1 || z == z2))) {
                    continue;
                }
                int height = 1 + d.random.nextInt(4);
                for (int y = Y; y < Y + height; y++) {
                    boolean moss = d.random.nextInt(3) == 0;
                    d.set(x, y, z, moss ? Material.MOSSY_COBBLESTONE : Material.SMOOTH_BRICK, moss ? 0 : 1 + d.random.nextInt(2));
                }
            }
        }
        int[][] columns = {{cx - 2, cz - 2, 5}, {cx + 2, cz - 2, 2}, {cx - 2, cz + 2, 4}, {cx + 2, cz + 2, 5}};
        for (int[] column : columns) {
            d.fill(column[0], Y, column[1], column[0], Y + column[2] - 1, column[1], Material.QUARTZ_BLOCK, 2);
        }
        // the arch, east of the hall
        d.fill(x2 + 3, Y, cz - 2, x2 + 3, Y + 3, cz - 2, Material.SMOOTH_BRICK, 3);
        d.fill(x2 + 3, Y, cz + 2, x2 + 3, Y + 3, cz + 2, Material.SMOOTH_BRICK, 3);
        d.fill(x2 + 3, Y + 4, cz - 2, x2 + 3, Y + 4, cz + 2, Material.SMOOTH_BRICK, 1);
        d.set(x1 + 1, Y, z1 + 1, Material.WEB);
        d.set(x2 - 1, Y, z2 - 1, Material.WEB);
        // a dead oak
        d.fill(cx - 8, Y, cz - 6, cx - 8, Y + 4, cz - 6, Material.LOG, 0);
        d.set(cx - 9, Y + 3, cz - 6, Material.LOG, 4);
        d.set(cx - 7, Y + 4, cz - 6, Material.LOG, 4);
        d.set(cx - 8, Y + 4, cz - 7, Material.LOG, 8);
        boulder(d, cx + 7, cz + 7);
        d.chest(cx - 3, Y, cz + 3, 1);
        d.chest(cx + 3, Y, cz - 3, 1);
        d.middle(cx, cz);
        d.landing(cx + 1, Y, cz + 1);
    }

    /**
     * The Sky Docks: a pier of oak planks out over the void to the west, an airship moored north of
     * it (a chest of tier 2 on its deck, a gangway to it), a hut (a chest of tier 1).
     */
    private static void docks(Design d, int cx, int cz) {
        island(d, cx, cz, 12, FLOOR, 16, Ground.GRASS, 0.12);
        // the airship: its hull of spruce, pointed at both ends, its deck level with the pier
        int x1 = cx - 28;
        int x2 = cx - 14;
        int mid = cx - 21;
        int hz = cz - 7;
        // the pier, five wide, a rail on each side but at the gangway, lamps at its end
        for (int x = cx - 26; x <= cx - 6; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                if (d.plan.at(x, FLOOR, z) != null) {
                    continue;
                }
                d.set(x, FLOOR, z, Material.WOOD, 0);
                boolean gangway = z == cz - 2 && (x == mid || x == mid + 1);
                if (Math.abs(z - cz) == 2 && !gangway) {
                    d.set(x, Y, z, Material.FENCE);
                }
                if (Math.abs(z - cz) == 2 && (x - cx) % 4 == 0) {
                    d.fill(x, FLOOR - 4, z, x, FLOOR - 1, z, Material.LOG, 0);
                }
            }
        }
        lamp(d, cx - 26, cz - 2);
        lamp(d, cx - 26, cz + 2);
        for (int x = x1; x <= x2; x++) {
            int fromEnd = Math.min(x - x1, x2 - x);
            int half = fromEnd == 0 ? 0 : fromEnd == 1 ? 1 : 2;
            for (int z = hz - half; z <= hz + half; z++) {
                d.set(x, FLOOR, z, Material.WOOD, 1);
                boolean rim = Math.abs(z - hz) == half;
                if (rim && !(z == hz + half && (x == mid || x == mid + 1))) {
                    d.set(x, Y, z, Material.WOOD, 1);
                }
                if (half >= 1 && Math.abs(z - hz) < half) {
                    d.set(x, FLOOR - 1, z, Material.WOOD, 1);
                }
            }
        }
        d.fill(mid, FLOOR, hz + 3, mid + 1, FLOOR, cz - 3, Material.WOOD, 1);
        d.fill(mid, Y, hz, mid, Y + 9, hz, Material.LOG, 1);
        // the balloon over it: white wool, a red band, four ropes down to the rim
        int by = Y + 13;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double e = dx * dx / 64.0 + dy * dy / 9.0 + dz * dz / 9.0;
                    if (e <= 1) {
                        d.set(mid + dx, by + dy, hz + dz, Material.WOOL, dy == 0 ? 14 : 0);
                    }
                }
            }
        }
        for (int x : new int[] {mid - 4, mid + 4}) {
            for (int z : new int[] {hz - 2, hz + 2}) {
                d.fill(x, Y + 1, z, x, by - 2, z, Material.SPRUCE_FENCE, 0);
            }
        }
        d.chest(mid + 4, Y, hz, 2);
        // the hut
        house(d, cx + 1, cz - 4, false, Material.WOOD, 1, Material.WOOD, 5);
        tree(d, cx + 6, FLOOR, cz + 6, 5, false);
        d.middle(cx + 2, cz + 6);
        d.landing(cx - 3, Y, cz + 3);
    }

    /**
     * The Lighthouse: a round tower twenty-two high in bands of white and red, a ladder inside up to
     * its gallery (a chest of tier 2 there), its lamp under a red cap; a chest of tier 1 by its door.
     */
    private static void lighthouse(Design d, int cx, int cz) {
        island(d, cx, cz, 13, FLOOR, 18, Ground.GRASS, 0.12);
        int tx = cx;
        int tz = cz - 4;
        int height = 22;
        int gallery = Y + height;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > 10) {
                    continue;
                }
                d.set(tx + dx, FLOOR, tz + dz, Material.SMOOTH_BRICK, 0);
                for (int y = Y; y < gallery; y++) {
                    if (r2 <= 2) {
                        d.clear(tx + dx, y, tz + dz, tx + dx, y, tz + dz);
                    } else {
                        boolean red = ((y - Y) / 3) % 2 == 1;
                        d.set(tx + dx, y, tz + dz, red ? Material.STAINED_CLAY : Material.QUARTZ_BLOCK, red ? 14 : 0);
                    }
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > 17) {
                    continue;
                }
                d.set(tx + dx, gallery, tz + dz, Material.SMOOTH_BRICK, 0);
                if (r2 >= 10) {
                    d.set(tx + dx, gallery + 1, tz + dz, Material.FENCE);
                }
            }
        }
        // the lamp: two sea lanterns under a red cap on four posts
        d.fill(tx, gallery + 1, tz, tx, gallery + 2, tz, Material.SEA_LANTERN, 0);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                d.fill(tx + sx, gallery + 1, tz + sz, tx + sx, gallery + 2, tz + sz, Material.FENCE, 0);
            }
        }
        d.fill(tx - 1, gallery + 3, tz - 1, tx + 1, gallery + 3, tz + 1, Material.STAINED_CLAY, 14);
        d.set(tx, gallery + 4, tz, Material.STAINED_CLAY, 14);
        // its door to the south, its ladder on the north side
        d.clear(tx, Y, tz + 2, tx, Y + 1, tz + 3);
        for (int y = Y; y <= gallery; y++) {
            d.set(tx, y, tz - 1, Material.LADDER, 3);
        }
        d.chest(tx + 2, gallery + 1, tz + 1, 2);
        d.chest(tx + 3, Y, tz + 4, 1);
        tree(d, cx - 7, FLOOR, cz - 2, 5, false);
        tree(d, cx + 7, FLOOR, cz + 1, 6, true);
        boulder(d, cx - 3, cz + 9);
        boulder(d, cx + 8, cz + 6);
        d.middle(cx, cz + 6);
        d.landing(cx - 5, Y, cz + 4);
    }

    /**
     * The Farm: a red barn (two chests of tier 1 among its hay), a windmill with its sails and a
     * ladder up to its top (a chest of tier 2 there), fields of pumpkins, melons and hay.
     */
    private static void farm(Design d, int cx, int cz) {
        island(d, cx, cz, 13, FLOOR, 16, Ground.GRASS, 0.12);
        // the barn: 9 by 7, red clay on cobblestone between logs, a roof of dark oak, open to the west
        int x1 = cx - 5;
        int x2 = cx + 3;
        int z1 = cz - 6;
        int z2 = cz;
        for (int y = Y; y <= Y + 4; y++) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edgeX = x == x1 || x == x2;
                    boolean edgeZ = z == z1 || z == z2;
                    if (!edgeX && !edgeZ) {
                        d.clear(x, y, z, x, y, z);
                    } else if (edgeX && edgeZ) {
                        d.set(x, y, z, Material.LOG, 0);
                    } else {
                        d.set(x, y, z, y == Y ? Material.COBBLESTONE : Material.STAINED_CLAY, y == Y ? 0 : 14);
                    }
                }
            }
        }
        d.fill(x1 + 1, FLOOR, z1 + 1, x2 - 1, FLOOR, z2 - 1, Material.WOOD, 0);
        for (int i = 0; i <= 3; i++) {
            d.fill(x1 - 1, Y + 5 + i, z1 - 1 + i, x2 + 1, Y + 5 + i, z2 + 1 - i, Material.WOOD, 5);
        }
        d.clear(x1, Y, cz - 4, x1, Y + 2, cz - 2);
        d.set(cx - 4, Y, cz - 5, Material.HAY_BLOCK);
        d.set(cx - 3, Y, cz - 5, Material.HAY_BLOCK);
        d.set(cx - 4, Y + 1, cz - 5, Material.HAY_BLOCK);
        d.set(cx - 4, Y, cz - 1, Material.HAY_BLOCK);
        d.chest(cx + 2, Y, cz - 5, 1);
        d.chest(cx + 2, Y, cz - 1, 1);
        // the windmill: 5 by 5, twelve high, cobblestone then planks, its sails to the south
        int mx = cx + 5;
        int mz = cz + 4;
        int top = Y + 12;
        for (int y = Y; y < top; y++) {
            for (int x = mx - 2; x <= mx + 2; x++) {
                for (int z = mz - 2; z <= mz + 2; z++) {
                    boolean edgeX = Math.abs(x - mx) == 2;
                    boolean edgeZ = Math.abs(z - mz) == 2;
                    if (!edgeX && !edgeZ) {
                        d.clear(x, y, z, x, y, z);
                    } else if (edgeX && edgeZ) {
                        d.set(x, y, z, Material.LOG, 0);
                    } else {
                        d.set(x, y, z, y < Y + 4 ? Material.COBBLESTONE : Material.WOOD, 0);
                    }
                }
            }
        }
        d.fill(mx - 2, top, mz - 2, mx + 2, top, mz + 2, Material.WOOD, 0);
        for (int x = mx - 2; x <= mx + 2; x++) {
            for (int z = mz - 2; z <= mz + 2; z++) {
                if ((Math.abs(x - mx) == 2 || Math.abs(z - mz) == 2) && !(x == mx + 1 && z == mz)) {
                    d.set(x, top + 1, z, Material.FENCE);
                }
            }
        }
        d.clear(mx - 2, Y, mz, mx - 2, Y + 1, mz);
        for (int y = Y; y <= top; y++) {
            d.set(mx + 1, y, mz, Material.LADDER, 4);
        }
        d.chest(mx - 1, top + 1, mz - 1, 2);
        int hub = Y + 9;
        int face = mz + 3;
        d.set(mx, hub, face, Material.LOG, 8);
        for (int i = 1; i <= 5; i++) {
            d.set(mx, hub + i, face, Material.FENCE);
            d.set(mx, hub - i, face, Material.FENCE);
            d.set(mx + i, hub, face, Material.FENCE);
            d.set(mx - i, hub, face, Material.FENCE);
            if (i >= 2) {
                d.set(mx + 1, hub + i, face, Material.WOOL);
                d.set(mx - 1, hub - i, face, Material.WOOL);
                d.set(mx + i, hub - 1, face, Material.WOOL);
                d.set(mx - i, hub + 1, face, Material.WOOL);
            }
        }
        // the fields
        for (int x = cx - 9; x <= cx - 1; x++) {
            for (int z = cz + 2; z <= cz + 8; z++) {
                if (d.plan.at(x, FLOOR, z) == null) {
                    continue;
                }
                boolean edge = x == cx - 9 || x == cx - 1 || z == cz + 2 || z == cz + 8;
                if (edge) {
                    if (!(x == cx - 1 && z == cz + 5)) {
                        d.set(x, Y, z, Material.FENCE);
                    }
                } else if ((z - cz) % 2 == 1) {
                    int roll = d.random.nextInt(3);
                    d.set(x, Y, z, roll == 0 ? Material.PUMPKIN : roll == 1 ? Material.MELON_BLOCK : Material.HAY_BLOCK,
                            roll == 0 ? d.random.nextInt(4) : 0);
                } else {
                    d.set(x, FLOOR, z, Material.DIRT, 0);
                }
            }
        }
        tree(d, cx + 8, FLOOR, cz - 7, 5, false);
        d.middle(cx - 8, cz - 2);
        d.landing(cx - 7, Y, cz);
    }

    // --- Islets and shrines -------------------------------------------------------------------------

    /** The eight islets between the Crown and the islands: four with a chest of tier 1. */
    private static void innerIslets(Design d) {
        int diagonal = (int) Math.round(INNER / Math.sqrt(2));
        islet(d, INNER, 0, 5, Ground.GRASS);
        tree(d, INNER - 1, FLOOR, -3, 5, false);
        d.chest(INNER + 1, Y, 2, 1);
        d.landing(INNER, Y, 0);
        islet(d, diagonal, diagonal, 5, Ground.GRASS);
        boulder(d, diagonal + 1, diagonal - 1);
        d.landing(diagonal - 1, Y, diagonal + 1);
        islet(d, 0, INNER, 5, Ground.GRASS);
        tree(d, 3, FLOOR, INNER - 1, 6, true);
        d.chest(-2, Y, INNER + 1, 1);
        d.landing(0, Y, INNER);
        islet(d, -diagonal, diagonal, 5, Ground.SAND);
        palm(d, -diagonal - 1, FLOOR, diagonal + 1, 5);
        d.landing(-diagonal + 1, Y, diagonal - 1);
        islet(d, -INNER, 0, 5, Ground.GRASS);
        d.fill(-INNER + 1, Y, 3, -INNER + 1, Y + 2, 3, Material.QUARTZ_BLOCK, 2);
        d.chest(-INNER - 1, Y, -2, 1);
        d.landing(-INNER, Y, 0);
        islet(d, -diagonal, -diagonal, 5, Ground.GRASS);
        tree(d, -diagonal - 1, FLOOR, -diagonal + 1, 5, false);
        d.landing(-diagonal + 1, Y, -diagonal - 1);
        islet(d, 0, -INNER, 5, Ground.GRASS);
        lamp(d, -3, -INNER + 1);
        d.chest(2, Y, -INNER - 1, 1);
        d.landing(0, Y, -INNER);
        islet(d, diagonal, -diagonal, 5, Ground.GRASS);
        d.set(diagonal + 1, Y, -diagonal - 1, Material.HAY_BLOCK);
        d.set(diagonal + 2, Y, -diagonal - 1, Material.HAY_BLOCK);
        d.set(diagonal + 1, Y, -diagonal, Material.HAY_BLOCK);
        d.set(diagonal + 1, Y + 1, -diagonal - 1, Material.HAY_BLOCK);
        d.landing(diagonal - 1, Y, -diagonal + 1);
    }

    /**
     * The eight islets between the islands of the ring: two with a chest of tier 1, two under a
     * shrine in the sky (a chest of tier 3 on an emerald block, to tower up to).
     */
    private static void outerIslets(Design d) {
        for (int k = 0; k < 8; k++) {
            double angle = Math.toRadians(22.5 + 45 * k);
            int x = (int) Math.round(OUTER * Math.cos(angle));
            int z = (int) Math.round(OUTER * Math.sin(angle));
            islet(d, x, z, 4, k == 7 ? Ground.SNOW : Ground.GRASS);
            switch (k) {
                case 0:
                case 4:
                    shrine(d, x, z);
                    break;
                case 1:
                    tree(d, x + 1, FLOOR, z + 1, 5, true);
                    break;
                case 2:
                case 6:
                    d.chest(x + 1, Y, z + 1, 1);
                    break;
                case 3:
                    tree(d, x - 1, FLOOR, z - 1, 5, false);
                    break;
                case 5:
                    boulder(d, x + 1, z - 2);
                    break;
                default:
                    spruce(d, x + 1, FLOOR, z - 1, 5);
            }
            d.landing(x, Y, z);
        }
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

    /** A boulder of mossy stone on the ground at (x, z). */
    private static void boulder(Design d, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + dy <= 2) {
                        d.add(x + dx, Y + dy, z + dz, d.random.nextBoolean() ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE, 0);
                    }
                }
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
            if (d.plan.at(x, y + 1, z) != null || d.reserved.contains(Instance.key(x, y + 1, z))) {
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
