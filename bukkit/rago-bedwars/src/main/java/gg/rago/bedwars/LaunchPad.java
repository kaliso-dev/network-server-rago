package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

/**
 * The Launch Pad (Abel's list of 14/12: « Launch Pad : un bloc de slime posé, à usage unique »): a
 * slime block placed as any block; the first player to step on it, of any team, is launched straight
 * up and the pad is gone. The push is the lobby's slime pad's up (RagoLobby config slime.haut, 1.3,
 * LobbyGadgets.launch; launch-pad.haut here), with nothing forward: the player steers in the air.
 * The fall that follows does not hurt. It cannot be placed under a ceiling it would launch into:
 * the room above must hold the whole jump ({@link #headroom}). An enemy may use it or break it
 * (a placed block). One per game; main thread only.
 */
final class LaunchPad {

    static final Material MATERIAL = Material.SLIME_BLOCK;
    /** The push up of the lobby's slime pad (RagoLobby config.yml slime.haut). */
    static final double UP = 1.3;
    /** A player's height, blocks: the room the head needs above the top of the jump. */
    static final double PLAYER_HEIGHT = 1.8;
    /** The vanilla physics of a player in the air, each tick: gravity, then drag. */
    static final double GRAVITY = 0.08;
    static final double DRAG = 0.98;
    /** A pad's top is stepped on when the feet are this close above it (the lobby's slime pad: 0.2). */
    static final double STEP = 0.2;

    /** The pads standing, by place: who placed them. */
    private final Map<Long, UUID> pads = new LinkedHashMap<>();
    private final Map<Long, Block> blocks = new LinkedHashMap<>();

    static ItemStack item(int amount) {
        return GameItem.named(MATERIAL, amount, (short) 0, GameItem.LAUNCH_PAD.displayName() + ChatColor.GRAY + " (place it)",
                "The first player to step on", "it is launched up, then it", "is gone. Their fall does not",
                "hurt. Never under a ceiling.");
    }

    /** How high a push of this much up carries a player, blocks: the vanilla physics of a jump. */
    static double apex(double up) {
        double height = 0;
        double speed = up;
        while (speed > 0) {
            height += speed;
            speed = (speed - GRAVITY) * DRAG;
        }
        return height;
    }

    /** The blocks above a pad that must be free (not solid) for this push: the whole jump, and the head. */
    static int headroom(double up) {
        return (int) Math.ceil(apex(up) + PLAYER_HEIGHT);
    }

    /** Is the block at this height above the pad solid. */
    interface Column {
        boolean solid(int above);
    }

    /** True if a pad there would launch into a ceiling: a solid block within the headroom above. */
    static boolean underCeiling(Column column, double up) {
        int room = headroom(up);
        for (int above = 1; above <= room; above++) {
            if (column.solid(above)) {
                return true;
            }
        }
        return false;
    }

    /** True if feet at this height stand on a block whose top is at this one: within {@link #STEP}. */
    static boolean steppedOn(double feetY, int blockY) {
        double top = blockY + 1;
        return feetY >= top - 0.01 && feetY - top <= STEP;
    }

    /** A pad placed there by this player. */
    void placed(Block block, UUID owner) {
        long key = Instance.key(block.getX(), block.getY(), block.getZ());
        pads.put(key, owner);
        blocks.put(key, block);
    }

    /** The pad of this block, if it is one still standing (a slime block): else null. */
    Block pad(Block block) {
        long key = Instance.key(block.getX(), block.getY(), block.getZ());
        Block pad = blocks.get(key);
        if (pad == null) {
            return null;
        }
        if (pad.getType() != MATERIAL) {
            // broken, blown up: no longer a pad
            pads.remove(key);
            blocks.remove(key);
            return null;
        }
        return pad;
    }

    /** This pad is used or broken: no longer a pad. */
    void gone(Block block) {
        long key = Instance.key(block.getX(), block.getY(), block.getZ());
        pads.remove(key);
        blocks.remove(key);
    }

    /** True while a pad stands. */
    boolean active() {
        return !pads.isEmpty();
    }

    /** The pads this player placed, still standing (they left the game: they go). */
    List<Block> of(UUID owner) {
        List<Block> theirs = new ArrayList<>();
        for (Map.Entry<Long, UUID> entry : pads.entrySet()) {
            if (entry.getValue().equals(owner)) {
                theirs.add(blocks.get(entry.getKey()));
            }
        }
        return theirs;
    }

    /** Every pad standing. */
    List<Block> all() {
        return new ArrayList<>(blocks.values());
    }

    void clear() {
        pads.clear();
        blocks.clear();
    }
}
