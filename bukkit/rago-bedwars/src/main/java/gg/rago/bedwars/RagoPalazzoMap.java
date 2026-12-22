package gg.rago.bedwars;

import java.util.Map;
import org.bukkit.Material;

/**
 * The second map of Breach ({@link BreachGame}), made by the plugin the first time a mode plays it:
 * Rago Palazzo, a Venetian palace over the void, in red brick, white Istrian stone and grey paving.
 * A map of the redo of the maps (Abel, 21/12: « Améliore toutes les maps, crée des maps de fou en
 * t'inspirant de Minemen et Hypixel »).
 * <p>Its plan is that of Rago Kasbah ({@link BreachMap}), block for block, so that Breach plays the
 * same on both maps and its players know their ways on both: the Keep and the Gatehouse, the two sites
 * and their defenses, the Mid and its fountain, the Shorts, the Longs, the Mains, the Arch and the
 * Tunnel, the gaps to bridge, the heights, the build limit, the points ({@link BreachMap#layout}); the
 * parts of the map have the same names ({@link #callout}), the Minaret being here the Campanile.
 * <p>What changes is what every block is made of: the walls in brick, banded with white stone where
 * the Kasbah has red sandstone; quartz columns, quartz trims on the edges of the floors and the tops of
 * the walls, quartz slabs for the low walls; the floors paved in polished andesite, a line of stone
 * bricks every seven blocks as on a piazza, the letters of the sites in white; wooden piles under the
 * ways and, under the wide floors, the foundations of a city on the lagoon (brick, stone, moss and
 * prismarine). The beds' defenses, the spawns' wool, the fountain and the lights stay as they are.
 */
final class RagoPalazzoMap {

    static final String WORLD = "RagoPalazzo";
    /** The name of the tower of Site A, where Rago Kasbah has its Minaret. */
    static final String TOWER = "A Campanile";

    private static final int CHISELLED = 1;
    private static final int SMOOTH = 2;
    private static final int ORANGE = 1;
    private static final int YELLOW = 4;
    private static final int BROWN = 12;
    private static final int SLAB_KIND = 7;
    private static final int SLAB_TOP = 8;
    private static final int SANDSTONE_SLAB = 1;
    private static final int QUARTZ_SLAB = 7;
    private static final int QUARTZ = 0;
    private static final int QUARTZ_CHISELLED = 1;
    private static final int QUARTZ_PILLAR = 2;
    private static final int STONE_BRICKS = 0;
    private static final int MOSSY_STONE_BRICKS = 1;
    private static final int ANDESITE = 5;
    private static final int POLISHED_ANDESITE = 6;
    private static final int DARK_OAK = 1;
    /** A line of stone bricks in the paving every so many blocks, the same on both sides of the map. */
    private static final int PAVING = 7;

    private RagoPalazzoMap() {
    }

    /** The plan of the map: that of Rago Kasbah, each block made of the Palazzo's. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan kasbah = BreachMap.plan();
        CtfMaps.Plan plan = new CtfMaps.Plan();
        for (Map.Entry<Long, CtfMaps.Piece> entry : kasbah.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            CtfMaps.Piece palazzo = venetian(piece.material, piece.data, x, y, z);
            plan.set(x, y, z, palazzo.material, palazzo.data);
        }
        return plan;
    }

    /** What the Palazzo makes a block of Rago Kasbah of, at this place. */
    static CtfMaps.Piece venetian(Material material, int data, int x, int y, int z) {
        int floor = BreachMap.FLOOR;
        switch (material) {
            case SANDSTONE:
                if (data == CHISELLED) {
                    // the edges of the floors and the tops of the walls
                    return new CtfMaps.Piece(Material.QUARTZ_BLOCK, y == floor ? QUARTZ : QUARTZ_CHISELLED);
                }
                if (data == SMOOTH) {
                    return y == floor ? paving(x, z) : new CtfMaps.Piece(Material.SMOOTH_BRICK, STONE_BRICKS);
                }
                return new CtfMaps.Piece(Material.BRICK, 0);
            case RED_SANDSTONE:
                if (y < floor) {
                    return data == CHISELLED ? new CtfMaps.Piece(Material.LOG_2, DARK_OAK)
                            : new CtfMaps.Piece(Material.SMOOTH_BRICK, MOSSY_STONE_BRICKS);
                }
                if (data == CHISELLED && y > floor) {
                    return new CtfMaps.Piece(Material.QUARTZ_BLOCK, QUARTZ_PILLAR);
                }
                // the bands on the walls, the cross of the Mid and the letters of the sites
                return new CtfMaps.Piece(Material.QUARTZ_BLOCK, QUARTZ);
            case STEP:
                if ((data & SLAB_KIND) == SANDSTONE_SLAB) {
                    return new CtfMaps.Piece(Material.STEP, QUARTZ_SLAB | (data & SLAB_TOP));
                }
                return new CtfMaps.Piece(material, data);
            case HARD_CLAY:
                return new CtfMaps.Piece(Material.BRICK, 0);
            case STAINED_CLAY:
                if (data == ORANGE) {
                    return new CtfMaps.Piece(Material.STONE, ANDESITE);
                }
                if (data == YELLOW) {
                    return new CtfMaps.Piece(Material.SMOOTH_BRICK, STONE_BRICKS);
                }
                if (data == BROWN) {
                    return new CtfMaps.Piece(Material.PRISMARINE, 0);
                }
                return new CtfMaps.Piece(Material.BRICK, 0);
            case LOG_2:
                return new CtfMaps.Piece(Material.LOG_2, DARK_OAK | (data & ~3));
            default:
                return new CtfMaps.Piece(material, data);
        }
    }

    /** The paving of the floors: polished andesite, a line of stone bricks every {@value #PAVING} blocks. */
    private static CtfMaps.Piece paving(int x, int z) {
        boolean line = Math.abs(x) % PAVING == 3 || Math.floorMod(z, PAVING) == 3;
        return line ? new CtfMaps.Piece(Material.SMOOTH_BRICK, STONE_BRICKS) : new CtfMaps.Piece(Material.STONE, POLISHED_ANDESITE);
    }

    /** The name of the part of the map this place is in: those of Rago Kasbah, the Minaret being the Campanile. */
    static String callout(double x, double y, double z) {
        String name = BreachMap.callout(x, y, z);
        return "A Minaret".equals(name) ? TOWER : name;
    }

    /** The points of the map: those of Rago Kasbah, whose plan it keeps. */
    static void layout(BedwarsMap map) {
        BreachMap.layout(map);
    }
}
