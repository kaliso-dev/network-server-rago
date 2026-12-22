package gg.rago.bedwars;

import org.bukkit.Material;

/**
 * The plan of a map of four sides, each the one before turned a quarter turn round the middle block
 * ((x, z) to (-z, x), as {@link RagoBlazeMap#turn}): each block set on the north side is set on the
 * three others too, turned with it: a bed's direction, a ladder's facing, the way stairs go up, the
 * axis of a log or of a pillar of quartz. For the maps of four or eight teams (Fireball Royale's), as
 * {@link HalfTurn} is for the maps of two.
 */
final class QuarterTurn {

    /** The axis bits of a log: along x, along z. */
    private static final int LOG_X = 4;
    private static final int LOG_Z = 8;
    /** A pillar of quartz lying north-south (along z), east-west (along x). */
    private static final int PILLAR_Z = 3;
    private static final int PILLAR_X = 4;
    /** The way stairs go up (0 east, 1 west, 2 south, 3 north), in the order of a quarter turn. */
    private static final int[] STAIRS = {0, 2, 1, 3};

    final CtfMaps.Plan plan;

    QuarterTurn(CtfMaps.Plan plan) {
        this.plan = plan;
    }

    /** The data of a block turned this many quarter turns. */
    static int data(Material material, int data, int turns) {
        int t = Math.floorMod(turns, 4);
        if (t == 0) {
            return data;
        }
        if (material == Material.BED_BLOCK) {
            return RagoBlazeMap.bedData(data, t);
        }
        if (material == Material.LADDER) {
            return RagoBlazeMap.ladderData(data, t);
        }
        if (material.name().endsWith("_STAIRS")) {
            int at = 0;
            for (int i = 0; i < STAIRS.length; i++) {
                if (STAIRS[i] == (data & 3)) {
                    at = i;
                }
            }
            return (data & 4) | STAIRS[(at + t) % 4];
        }
        if (t % 2 == 1 && (material == Material.LOG || material == Material.LOG_2)) {
            int axis = data & (LOG_X | LOG_Z);
            int turned = axis == LOG_X ? LOG_Z : axis == LOG_Z ? LOG_X : axis;
            return (data & ~(LOG_X | LOG_Z)) | turned;
        }
        if (t % 2 == 1 && material == Material.QUARTZ_BLOCK && (data == PILLAR_X || data == PILLAR_Z)) {
            return data == PILLAR_X ? PILLAR_Z : PILLAR_X;
        }
        return data;
    }

    /** Sets the block here and on the three other sides, turned. */
    void set(int x, int y, int z, Material material, int data) {
        for (int t = 0; t < 4; t++) {
            int[] at = RagoBlazeMap.turn(x, z, t);
            plan.set(at[0], y, at[1], material, data(material, data, t));
        }
    }

    /** This plan to draw on with {@link MapKit}: what is set on the north side is set on each side. */
    MapKit.Canvas canvas() {
        return new MapKit.Canvas() {
            @Override
            public void set(int x, int y, int z, Material material, int data) {
                QuarterTurn.this.set(x, y, z, material, data);
            }

            @Override
            public CtfMaps.Piece at(int x, int y, int z) {
                return plan.at(x, y, z);
            }
        };
    }
}
