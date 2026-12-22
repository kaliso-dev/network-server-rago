package gg.rago.bedwars;

import java.util.Map;
import org.bukkit.Material;

/**
 * The second map of Rail Rush ({@link RailRushGame}), made by the plugin the first time a mode plays
 * it: Rago Frontier, a railroad of the far west over the void, stations and halts of sandstone and
 * acacia on piers of canyon rock. A map of the redo of the maps (Abel, 21/12: « Améliore toutes les
 * maps, crée des maps de fou en t'inspirant de Minemen et Hypixel »).
 * <p>Its plan is that of Rago Railway ({@link RailRushMap}), block for block: Rail Rush reads the
 * measures of that map (the lines, the halts and their pads and signals, the depots, the gaps, the
 * blocks to go), so they stay; the rails, the track beds of andesite, the pads, the depots of gold in
 * coal and the teams' colours stay as they are; the points are those of {@link RailRushMap#layout}.
 * <p>What changes is what the rest is made of: the ground of the islands in red sandstone, worn, its
 * paving in sandstone; the station towers, the halts and the ramparts in red sandstone; acacia for the
 * roofs and the logs, spruce for the boardwalks, the posts of dark oak as they are; the piers and the rock under the islands in
 * the bands of a canyon (terracotta, red and plain sandstone).
 */
final class RagoFrontierMap {

    static final String WORLD = "RagoFrontier";

    private static final int PLAIN = 0;
    private static final int CHISELLED = 1;
    private static final int SMOOTH = 2;
    private static final int CRACKED = 2;
    private static final int CHISELLED_BRICK = 3;
    private static final int SLAB_KIND = 7;
    private static final int SLAB_TOP = 8;
    private static final int STONE_SLAB = 0;
    private static final int SANDSTONE_SLAB = 1;
    private static final int ACACIA = 4;
    private static final int SPRUCE = 1;
    private static final int DARK_OAK = 5;
    private static final int LOG_KIND = 3;

    private RagoFrontierMap() {
    }

    /** The plan of the map: that of Rago Railway, each block made of the Frontier's. */
    static CtfMaps.Plan plan() {
        CtfMaps.Plan railway = RailRushMap.plan();
        CtfMaps.Plan plan = new CtfMaps.Plan();
        for (Map.Entry<Long, CtfMaps.Piece> entry : railway.blocks.entrySet()) {
            long key = entry.getKey();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            CtfMaps.Piece piece = entry.getValue();
            CtfMaps.Piece frontier = western(piece.material, piece.data, y);
            plan.set(x, y, z, frontier.material, frontier.data);
        }
        return plan;
    }

    /**
     * What the Frontier makes a block of Rago Railway of, at this height: the same for both teams,
     * since it does not look at x nor z (the map is the same for each team turned half a turn).
     */
    static CtfMaps.Piece western(Material material, int data, int y) {
        int floor = RailRushMap.FLOOR;
        switch (material) {
            case COBBLESTONE:
                if (y < floor) {
                    return new CtfMaps.Piece(Material.HARD_CLAY, 0);
                }
                return new CtfMaps.Piece(Material.RED_SANDSTONE, PLAIN);
            case MOSSY_COBBLESTONE:
                return new CtfMaps.Piece(Material.RED_SANDSTONE, SMOOTH);
            case SMOOTH_BRICK:
                if (y < floor) {
                    return new CtfMaps.Piece(Material.RED_SANDSTONE, PLAIN);
                }
                Material stone = y == floor ? Material.SANDSTONE : Material.RED_SANDSTONE;
                if (data == CHISELLED_BRICK) {
                    return new CtfMaps.Piece(stone, CHISELLED);
                }
                return new CtfMaps.Piece(stone, data == PLAIN ? SMOOTH : data == CRACKED ? PLAIN : SMOOTH);
            case STONE:
                // the track beds of andesite stay: the cart's way, and what the game lays under a rail
                return y < floor && data == 0 ? new CtfMaps.Piece(Material.SANDSTONE, PLAIN) : new CtfMaps.Piece(material, data);
            case STEP:
                if ((data & SLAB_KIND) == STONE_SLAB) {
                    if (y >= RailRushMap.Y + RailRushMap.ROOF) {
                        return new CtfMaps.Piece(Material.WOOD_STEP, ACACIA | (data & SLAB_TOP));
                    }
                    return new CtfMaps.Piece(Material.STEP, SANDSTONE_SLAB | (data & SLAB_TOP));
                }
                return new CtfMaps.Piece(material, data);
            case DOUBLE_STEP:
                return new CtfMaps.Piece(Material.DOUBLE_STEP, data == STONE_SLAB ? SANDSTONE_SLAB : data);
            case WOOD:
                return new CtfMaps.Piece(Material.WOOD, data == DARK_OAK ? SPRUCE : data);
            case WOOD_STEP:
                return new CtfMaps.Piece(Material.WOOD_STEP, (data & SLAB_KIND) == DARK_OAK ? ACACIA | (data & SLAB_TOP) : data);
            case LOG_2:
                return new CtfMaps.Piece(Material.LOG_2, data & ~LOG_KIND);
            default:
                return new CtfMaps.Piece(material, data);
        }
    }

    /** The points of the map: those of Rago Railway, whose plan it keeps. */
    static void layout(BedwarsMap map) {
        RailRushMap.layout(map);
    }
}
