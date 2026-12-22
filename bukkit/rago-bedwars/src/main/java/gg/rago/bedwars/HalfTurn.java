package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The plan of a map of two sides, the south side the north one turned half a turn round the middle
 * block ((x, z) to (-x, -z)), as the maps of Pick &amp; Ban Bed Fight ({@link RagoArsenalMap},
 * {@link RagoReefMap}): each block set is set on the other side too, a bed, a ladder or stairs turned
 * with it; the blocks of a team's colour take each side's own. Whatever the order of the blocks set,
 * the two sides stay the same (each block and its turn are set together). At the middle block itself
 * (x = z = 0) only blocks that do not turn.
 */
final class HalfTurn {

    final CtfMaps.Plan plan;

    HalfTurn(CtfMaps.Plan plan) {
        this.plan = plan;
    }

    /** (x, z) turned half a turn round the middle block. */
    static int[] turn(int x, int z) {
        return new int[] {-x, -z};
    }

    /**
     * The data of a block turned half a turn: a bed's direction and a ladder's facing turn, stairs
     * go up the other way (east and west, south and north: the two lowest bits, the upside-down bit
     * kept); the rest is the same.
     */
    static int data(Material material, int data) {
        if (material == Material.BED_BLOCK) {
            return RagoBlazeMap.bedData(data, 2);
        }
        if (material == Material.LADDER) {
            return RagoBlazeMap.ladderData(data, 2);
        }
        if (material.name().endsWith("_STAIRS")) {
            return (data & 4) | ((data & 3) ^ 1);
        }
        return data;
    }

    void set(int x, int y, int z, Material material, int data) {
        plan.set(x, y, z, material, data);
        plan.set(-x, y, -z, material, data(material, data));
    }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material material, int data) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, material, data);
                }
            }
        }
    }

    /** Blocks of a team's colour: the north team's on the north side, the south team's turned to the south. */
    void teamFill(int x1, int y1, int z1, int x2, int y2, int z2, Material material, int north, int south) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    plan.set(x, y, z, material, north);
                    plan.set(-x, y, -z, material, south);
                }
            }
        }
    }

    /**
     * The defense of Bed Fight round a bed, on the north side (the south one turned): its head (z
     * {@code foot + 1}) towards the middle, end stone round the bed and over it, planks round the end
     * stone and over it, a step lower at each ring out: a pyramid two rings wide, its top three blocks
     * over the floor, the planks of this kind of wood. All of it the blocks a game frees at the start
     * ({@link Defense#free}): the planks a fireball blows away, the end stone it never breaks.
     */
    void defense(int foot, int y, int wood) {
        for (int x = -2; x <= 2; x++) {
            for (int z = foot - 2; z <= foot + 3; z++) {
                int out = z < foot ? foot - z : z > foot + 1 ? z - foot - 1 : 0;
                int ring = Math.max(Math.abs(x), out);
                if (ring == 2) {
                    set(x, y, z, Material.WOOD, wood);
                } else if (ring == 1) {
                    set(x, y, z, Material.ENDER_STONE, 0);
                    set(x, y + 1, z, Material.WOOD, wood);
                } else {
                    set(x, y + 1, z, Material.ENDER_STONE, 0);
                    set(x, y + 2, z, Material.WOOD, wood);
                }
            }
        }
        set(0, y, foot, Material.BED_BLOCK, 0);
        set(0, y, foot + 1, Material.BED_BLOCK, 8);
    }

    /** The middle of the block (x, z) of the north side, turned to the south one if it is that side's, at this height. */
    static MapPoint point(int x, int y, int z, boolean south, float yaw) {
        int[] at = south ? turn(x, z) : new int[] {x, z};
        return new MapPoint(at[0] + 0.5, y, at[1] + 0.5, yaw, 0f);
    }

    /**
     * The teams of a map of two sides turned half a turn: red north, blue south. Each spawn on the
     * middle line this far from the middle, facing it; each bed point on the foot of its bed (the
     * head one block nearer the middle); each generator point on the middle line (Bed Fight has none),
     * the shop point on the spawn (no shop), no upgrades; no diamond nor emerald point.
     */
    static void teams(BedwarsMap map, int bed, int spawn, int generator, int y) {
        for (int side = 0; side < 2; side++) {
            boolean south = side == 1;
            BedwarsMap.Team team = map.team(south ? TeamColor.BLUE : TeamColor.RED);
            MapPoint at = point(0, y, -spawn, south, south ? 180f : 0f);
            int[] foot = south ? turn(0, -bed) : new int[] {0, -bed};
            team.spawn = at;
            team.bed = new MapPoint(foot[0], y, foot[1], 0f, 0f);
            team.generator = point(0, y, -generator, south, 0f);
            team.shop = at;
            team.upgrades = null;
        }
        map.diamonds().clear();
        map.emeralds().clear();
    }
}
