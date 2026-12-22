package gg.rago.practice;

import java.util.List;
import org.bukkit.Material;

/**
 * The arena of MLG Rush+ ({@link MlgRush}), in blocks from the centre of the zone, without a server
 * (for its tests): a bridge of sandstone one block wide across the void, from red at -x to blue at
 * +x, and at each end a platform of the side's colour with its bed. The bridge is at y 0, the
 * players stand at y 1. The height limit drops at each point, and each point a side scores puts one
 * more layer on its bed: wool, then wood, then end stone.
 */
final class MlgRushCourse {

    /** The bridge, from -HALF_BRIDGE to HALF_BRIDGE along x, at z 0: 31 blocks. */
    static final int HALF_BRIDGE = 15;
    /** Each platform, from the end of the bridge: this long along x, from -HALF_WIDTH to HALF_WIDTH along z. */
    static final int PLATFORM_LENGTH = 9;
    static final int HALF_WIDTH = 3;
    /** The foot of a bed is this far from the end of the bridge, its head one block further. */
    static final int BED_IN = 5;
    /** The colour (the data of wool and stained clay) of each side. */
    static final int[] SIDE_DATA = {Shapes.RED, Shapes.BLUE};
    /** The layers a bed gets, one per point its side scored, from the bed out. */
    static final Material[] LAYERS = {Material.WOOL, Material.WOOD, Material.ENDER_STONE};
    /** How far from the centre (along x, then z) and how far under the bridge blocks may be placed. */
    static final int REACH = 28;
    static final int SIDE_REACH = 8;
    static final int BELOW = 6;

    private MlgRushCourse() {
    }

    /** -1 for red (side 0, at -x), +1 for blue. */
    static int sign(int side) {
        return side == 0 ? -1 : 1;
    }

    /** The x of the foot of this side's bed; its head is one block further from the middle. */
    static int bedX(int side) {
        return sign(side) * (HALF_BRIDGE + BED_IN);
    }

    /** The x of the first block of this side's platform, by the bridge: where its players start. */
    static int startX(int side) {
        return sign(side) * (HALF_BRIDGE + 1);
    }

    /** The x of the last block of this side's platform. */
    static int endX(int side) {
        return sign(side) * (HALF_BRIDGE + PLATFORM_LENGTH);
    }

    /**
     * Where a player of this side starts: {x, z, yaw}, at the end of the bridge, looking along it;
     * across from -0.5 to 0.5 puts teammates side by side.
     */
    static double[] start(int side, double across) {
        return new double[] {startX(side) + 0.5, across * 2 + 0.5, side == 0 ? -90.0 : 90.0};
    }

    /** The side of a place, from its x: red at -x. */
    static int sideAt(int x) {
        return x < 0 ? 0 : 1;
    }

    /** The height limit of a round, above the bridge: lower by a block at each point scored, never under the least. */
    static int heightLimit(int first, int least, int pointsScored) {
        return Math.max(least, first - pointsScored);
    }

    /** The layers on the bed of a side: one per point it scored, as many as {@link #LAYERS} at most. */
    static int layers(int points) {
        return Math.min(Math.max(0, points), LAYERS.length);
    }

    /** True if a player may place a block here (from the centre, y from the bridge) under this height limit. */
    static boolean placeable(int x, int y, int z, int limit) {
        return Math.abs(x) <= REACH && Math.abs(z) <= SIDE_REACH && y >= -BELOW && y <= limit && !keptOpen(x, y, z);
    }

    /** Where the players start, two blocks high: no block there, so that nobody comes back in a wall. */
    static boolean keptOpen(int x, int y, int z) {
        return (x == startX(0) || x == startX(1)) && Math.abs(z) <= 1 && (y == 1 || y == 2);
    }

    /** The places of each layer of the defense of this side's bed, with so many layers ({@link Shapes#defense}). */
    static List<List<int[]>> defense(int side, int layers) {
        return Shapes.defense(bedX(side), 1, 0, sign(side), 0, layers);
    }
}
