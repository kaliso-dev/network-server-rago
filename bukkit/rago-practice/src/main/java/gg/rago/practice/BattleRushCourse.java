package gg.rago.practice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;

/**
 * The arena of Battle Rush+ ({@link BattleRush}), in blocks from the centre of the zone, without a
 * server (for its tests): two islands across the void, red at -x and blue at +x, each with its goal
 * at the back, a pad of three by three of glass of its colour. The goal moves at each round, the
 * same way for both sides (one is the other turned around the centre): straight across, then the
 * islands apart along z (a diagonal bridge), then the goals up on a pillar (a bridge that climbs),
 * and again. The island tops are at y 0, the players stand at y 1.
 */
final class BattleRushCourse {

    /** Where the goals are, in the order of the rounds. */
    enum Layout {
        STRAIGHT("Straight across"),
        DIAGONAL("Diagonal"),
        UPHILL("Uphill");

        final String title;

        Layout(String title) {
            this.title = title;
        }
    }

    /** A block of an island: where, and what. */
    static final class Piece {
        final int x;
        final int y;
        final int z;
        final Material type;
        final int data;

        Piece(int x, int y, int z, Material type, int data) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            this.data = data;
        }
    }

    /** The inner edges of the islands at x -HALF_GAP and +HALF_GAP: the void between them is 19 blocks. */
    static final int HALF_GAP = 10;
    /** Each island is this deep along x and twice this plus one wide along z. */
    static final int DEPTH = 7;
    static final int HALF_WIDTH = 3;
    /** In the diagonal layout, the middle of each island is this far from the centre along z (red at -z). */
    static final int SHIFT = 8;
    /** In the uphill layout, the pad of the goal is this high above the island, on a pillar. */
    static final int RISE = 4;
    /** From the inner edge of the island: where the players start, and the middle of the goal. */
    static final int START_IN = 2;
    static final int GOAL_IN = 5;
    /** Nobody may place a block in this many blocks over a pad: a goal stays open. */
    static final int OPEN_ABOVE = 3;
    /** The colour (data) of each side's clay and glass: red, blue. */
    static final int[] COLOURS = {Shapes.RED, Shapes.BLUE};

    private BattleRushCourse() {
    }

    /** The layout of this round (1 for the first). */
    static Layout layout(int round) {
        Layout[] all = Layout.values();
        return all[Math.floorMod(round - 1, all.length)];
    }

    /** The way of a side along x: red -1, blue +1. */
    static int sign(int side) {
        return side == 0 ? -1 : 1;
    }

    /** The middle of the side's island along z. */
    static int islandZ(int side, Layout layout) {
        return layout == Layout.DIAGONAL ? sign(side) * SHIFT : 0;
    }

    /** The middle of the side's goal: {x, y of the pad, z}. */
    static int[] goal(int side, Layout layout) {
        return new int[] {sign(side) * (HALF_GAP + GOAL_IN), layout == Layout.UPHILL ? RISE : 0, islandZ(side, layout)};
    }

    /**
     * Where a player of the side starts: {x, z} of the middle of the block they stand on, and the
     * yaw that faces the other side's goal. Across: their place in the row of their side, in
     * blocks from its middle ({@link Duel#across}), two blocks apart.
     */
    static double[] start(int side, Layout layout, double across) {
        double x = sign(side) * (HALF_GAP + START_IN) + 0.5;
        double z = islandZ(side, layout) + across * 2 + 0.5;
        int[] target = goal(1 - side, layout);
        double dx = target[0] + 0.5 - x;
        double dz = target[2] + 0.5 - z;
        return new double[] {x, z, Math.toDegrees(Math.atan2(-dx, dz))};
    }

    /** True if a player's feet at this point (from the centre) are on the side's goal, or just over it. */
    static boolean onGoal(int side, Layout layout, double x, double y, double z) {
        int[] goal = goal(side, layout);
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        return Math.abs(bx - goal[0]) <= 1 && Math.abs(bz - goal[2]) <= 1 && y >= goal[1] + 0.9 && y < goal[1] + 2.5;
    }

    /**
     * True if no block may go there: over a pad, less than {@value #OPEN_ABOVE} up (a goal stays
     * open), or where a player starts, two blocks up (nobody comes back into a wall).
     */
    static boolean keptOpen(Layout layout, int x, int y, int z) {
        for (int side = 0; side < 2; side++) {
            int[] goal = goal(side, layout);
            if (Math.abs(x - goal[0]) <= 1 && Math.abs(z - goal[2]) <= 1 && y > goal[1] && y <= goal[1] + OPEN_ABOVE) {
                return true;
            }
            if (x == sign(side) * (HALF_GAP + START_IN) && Math.abs(z - islandZ(side, layout)) <= 1 && (y == 1 || y == 2)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The seconds a block placed stays in a round after this many points (both sides): the first
     * seconds, less at each point, never under the least.
     */
    static int blockSeconds(int first, int lessPerPoint, int least, int pointsScored) {
        return Math.max(least, first - lessPerPoint * pointsScored);
    }

    /**
     * The blocks of both islands in this layout: a top of quartz with a rim of the side's clay, a
     * layer of its clay under it, and the goal, glass of the side's colour over sea lanterns; in the
     * uphill layout the goal is up on a pillar of quartz.
     */
    static List<Piece> islands(Layout layout) {
        List<Piece> pieces = new ArrayList<>();
        for (int side = 0; side < 2; side++) {
            int colour = COLOURS[side];
            int inner = sign(side) * HALF_GAP;
            int outer = sign(side) * (HALF_GAP + DEPTH - 1);
            int middle = islandZ(side, layout);
            int[] goal = goal(side, layout);
            for (int x = Math.min(inner, outer); x <= Math.max(inner, outer); x++) {
                for (int z = middle - HALF_WIDTH; z <= middle + HALF_WIDTH; z++) {
                    boolean pad = Math.abs(x - goal[0]) <= 1 && Math.abs(z - goal[2]) <= 1;
                    if (pad && layout != Layout.UPHILL) {
                        // the goal in the island: glass over a light
                        pieces.add(new Piece(x, -1, z, Material.SEA_LANTERN, 0));
                        pieces.add(new Piece(x, 0, z, Material.STAINED_GLASS, colour));
                        continue;
                    }
                    pieces.add(new Piece(x, -1, z, Material.STAINED_CLAY, colour));
                    boolean rim = x == inner || x == outer || Math.abs(z - middle) == HALF_WIDTH;
                    pieces.add(rim ? new Piece(x, 0, z, Material.STAINED_CLAY, colour) : new Piece(x, 0, z, Material.QUARTZ_BLOCK, 0));
                    if (pad) {
                        // the uphill goal: a pillar up to the light under the glass
                        for (int y = 1; y < goal[1] - 1; y++) {
                            pieces.add(new Piece(x, y, z, Material.QUARTZ_BLOCK, 2));
                        }
                        pieces.add(new Piece(x, goal[1] - 1, z, Material.SEA_LANTERN, 0));
                        pieces.add(new Piece(x, goal[1], z, Material.STAINED_GLASS, colour));
                    }
                }
            }
        }
        return Collections.unmodifiableList(pieces);
    }
}
