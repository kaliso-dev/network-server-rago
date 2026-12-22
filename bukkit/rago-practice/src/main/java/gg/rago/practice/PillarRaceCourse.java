package gg.rago.practice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntPredicate;
import org.bukkit.Material;

/**
 * The arena of Pillar Race ({@link PillarRace}), in blocks from the centre of the zone, without a
 * server (for its tests): two pads of one block over the void, red at x -2 and blue at x +2, three
 * blocks of air between them (a hit reaches the other only from the edge of one's pillar), and an
 * island of gold in front of both (at -z), its top at the height limit. Each player pillars up from
 * their pad to the limit (under it, a block goes only on their own pillar), then bridges at the
 * limit to the island (there, anywhere but over the other's pillar); nothing goes above the limit.
 * The pads are at y 0, the players stand at y 1.
 */
final class PillarRaceCourse {

    /** A block of the arena: where, and what. */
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

    /** Where a block may go, and if not, why (in the words told to the player). */
    enum Placing {
        OK(null),
        PILLAR("Pillar straight up: under the height limit, a block goes only on your pillar."),
        ABOVE("That is the height limit: no block above it."),
        THEIR_PILLAR("Not on the top of the other pillar.");

        final String reason;

        Placing(String reason) {
            this.reason = reason;
        }
    }

    /** The pad of each side along x, both at z 0: red, blue. */
    static final int[] PAD_X = {-2, 2};
    /** The island: from x -HALF_WIDTH to +HALF_WIDTH, from z -NEAR to -FAR (the bridge at the top is NEAR - 1 blocks). */
    static final int HALF_WIDTH = 2;
    static final int NEAR = 7;
    static final int FAR = 9;
    /** The colour (data) of each side's clay: red, blue. */
    static final int[] COLOURS = {Shapes.RED, Shapes.BLUE};
    /** The height limit over the pads, at least and at most (pillar-race.hauteur). */
    static final int LEAST_HEIGHT = 8;
    static final int MOST_HEIGHT = 40;

    private PillarRaceCourse() {
    }

    /**
     * Where a block of this side may go, at this height limit: under the limit only on its own
     * pillar, over its pad; at the limit anywhere but on the top of the other's pillar; never above.
     */
    static Placing placing(int side, int x, int y, int z, int limit) {
        if (y > limit) {
            return Placing.ABOVE;
        }
        if (y < limit) {
            return y >= 1 && x == PAD_X[side] && z == 0 ? Placing.OK : Placing.PILLAR;
        }
        return x == PAD_X[1 - side] && z == 0 ? Placing.THEIR_PILLAR : Placing.OK;
    }

    /** Where a player of the side starts: {x, z} of the middle of its pad, and the yaw that faces the island. */
    static double[] start(int side) {
        return new double[] {PAD_X[side] + 0.5, 0.5, 180.0};
    }

    /** Where those out of a round watch from, {x, y, z}: behind the pads, far enough to see both pillars to the limit and the island. */
    static double[] view(int limit) {
        return new double[] {0.5, limit / 2.0 + 2, 8.5 + limit * 0.7};
    }

    /** True if a player's feet at this point (from the centre) are on the island, or just over it: the round won. */
    static boolean onIsland(double x, double y, double z, int limit) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        return Math.abs(bx) <= HALF_WIDTH && bz <= -NEAR && bz >= -FAR && y >= limit + 0.9 && y < limit + 2.5;
    }

    /**
     * The height of a pillar, from its pad up to the first gap, never over the limit: the number of
     * solid blocks one on the other from y 1 (solid tells whether there is a block at a height of the
     * pillar's column).
     */
    static int height(int limit, IntPredicate solid) {
        int height = 0;
        while (height < limit && solid.test(height + 1)) {
            height++;
        }
        return height;
    }

    /** The blocks of a round: each pad, clay of its side's colour, and the island of gold, its top at the limit. */
    static List<Piece> pieces(int limit) {
        List<Piece> pieces = new ArrayList<>();
        for (int side = 0; side < 2; side++) {
            pieces.add(new Piece(PAD_X[side], 0, 0, Material.STAINED_CLAY, COLOURS[side]));
        }
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = -FAR; z <= -NEAR; z++) {
                pieces.add(new Piece(x, limit, z, Material.GOLD_BLOCK, 0));
            }
        }
        return Collections.unmodifiableList(pieces);
    }
}
