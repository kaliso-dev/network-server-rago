package gg.rago.bedwars;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The Grapple Rod (Abel's list of 14/12: « Grapple Rod : la canne tire le joueur vers le bloc
 * accroché »): a fishing rod. Its hook stuck in a block, reeling in pulls the player to it, with the
 * shape of the lobby's grappling hook (LobbyGadgets.pull: faster the farther, a little up so the
 * player arcs) but slower: its speed is capped at the leap's {@value WindBoost#FORWARD} forward
 * (LobbyGadgets.leap, the Wind Boost: grapple-rod.vitesse-max) and its up at the leap's highest,
 * {@value #MAX_UP} (1.4 + 0.5), where the lobby's goes to 3.0 and 2.5. Hooked on a player, it is a
 * plain rod: the server's own rod knockback, no pull. {@value #USES} pulls, shown by the durability
 * bar and the name; the last one breaks it. No wear otherwise (it is kept out of
 * {@link Unbreakable}). The fall after a pull hurts as any fall. Main thread only.
 */
final class GrappleRod {

    static final Material MATERIAL = Material.FISHING_ROD;
    static final int USES = 3;
    /** The durability a pull takes: a third of the rod's 64, so the bar shows the uses left. */
    static final short STEP = (short) (64 / USES);
    /** The pull's speed: capped at the leap's forward (WindBoost.FORWARD, LobbyGadgets.leap). */
    static final double MAX_SPEED = WindBoost.FORWARD;
    /** ...and its up at the leap's highest (WindBoost.UP_LOOK + UP_ADD, looking straight up). */
    static final double MAX_UP = WindBoost.UP_LOOK + WindBoost.UP_ADD;
    /** No pull from a hook farther than the lobby's hook reaches (LobbyGadgets.HOOK_REACH). */
    static final int REACH = 32;

    private GrappleRod() {
    }

    /** A Grapple Rod with this many pulls left: its bar, its name. */
    static ItemStack item(int uses) {
        int left = Math.max(1, Math.min(USES, uses));
        ItemStack rod = GameItem.named(MATERIAL, 1, durability(left), name(left),
                "Hook a block and reel in:", "you are pulled to it.", "On a player: a plain rod.",
                USES + " pulls, then it breaks.");
        return rod;
    }

    /** Its name with the pulls left. */
    static String name(int left) {
        return GameItem.GRAPPLE_ROD.displayName() + ChatColor.GRAY + " (" + left + (left == 1 ? " pull" : " pulls") + " left)";
    }

    /** The durability of a rod with this many pulls left: none used, the bar full. */
    static short durability(int left) {
        return (short) ((USES - left) * STEP);
    }

    /** The pulls left of a rod of this durability. */
    static int usesLeft(short durability) {
        int used = (durability + STEP / 2) / STEP;
        return Math.max(0, Math.min(USES, USES - used));
    }

    /** This rod after one pull: one less, or null when it was the last (it breaks). */
    static ItemStack used(ItemStack rod) {
        int left = usesLeft(rod.getDurability()) - 1;
        if (left <= 0) {
            return null;
        }
        ItemStack after = rod.clone();
        after.setDurability(durability(left));
        ItemMeta meta = after.getItemMeta();
        meta.setDisplayName(name(left));
        after.setItemMeta(meta);
        return after;
    }

    /**
     * The velocity of a pull from the feet (fx, fy, fz) to the hook (tx, ty, tz): the lobby's
     * grappling hook (LobbyGadgets.pull), its speed capped at maxSpeed and its up at {@link #MAX_UP}.
     */
    static double[] pull(double fx, double fy, double fz, double tx, double ty, double tz, double maxSpeed) {
        double dx = tx - fx;
        double dy = ty - fy;
        double dz = tz - fz;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < 1e-6) {
            return new double[] {0, 0.5, 0};
        }
        double speed = Math.min(maxSpeed, 0.5 + distance * 0.09);
        double y = dy / distance * speed + 0.35 + Math.min(0.5, distance * 0.02);
        return new double[] {dx / distance * speed, Math.min(MAX_UP, y), dz / distance * speed};
    }

    /** True if a hook this far pulls: within the lobby's hook reach. */
    static boolean reaches(double distance) {
        return distance <= REACH;
    }
}
