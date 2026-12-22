package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

/**
 * The Wind Boost (Abel, 13/12: « des Tornades De vent comme au lobby qui vont boost le joueur »), an
 * item of any mode that gives it (Rising Void, the Battle Royale): a right click raises a small
 * tornado of cloud at the player's feet and throws them the way they look, with the very push of the
 * leap feather of the lobby (LobbyGadgets.leap: {@value #FORWARD} forward on the ground, and up
 * {@value #UP_LOOK} times the height of the look plus {@value #UP_ADD}, never under {@value #UP_MIN}).
 * It moves only its holder: it pushes nobody else, so no knockback of its own. One is used at each
 * throw, the fall that follows does not hurt (within {@value #CUSHION_MS} ms, the first fall), and
 * the lobby's wait between two leaps ({@value #COOLDOWN_MS} ms) stops a double click from using two.
 * A Wind Boost is a piece of prismarine crystal of that name (not the feather: the glide of the
 * Battle Royale's drop). One per game; main thread only.
 */
final class WindBoost {

    /** The push of the lobby's leap feather (LobbyGadgets.leap): forward on the ground, blocks per tick... */
    static final double FORWARD = 1.6;
    /** ...and up: UP_LOOK times the height of the look, plus UP_ADD, at least UP_MIN. */
    static final double UP_LOOK = 1.4;
    static final double UP_ADD = 0.5;
    static final double UP_MIN = 0.7;
    /** The lobby's wait between two leaps (LobbyGadgets.LEAP_COOLDOWN_MS). */
    static final long COOLDOWN_MS = 800L;
    /** The first fall this soon after a throw does not hurt: the longest throw lands well within it. */
    static final long CUSHION_MS = 8000L;
    static final Material MATERIAL = Material.PRISMARINE_CRYSTALS;
    static final String NAME = ChatColor.AQUA + "Wind Boost" + ChatColor.GRAY + " (right click)";
    /** The tornado: this many puffs of cloud, on a spiral this high, widening up to this radius. */
    static final int PUFFS = 24;
    static final double TORNADO_HEIGHT = 2.6;
    static final double TORNADO_RADIUS = 0.9;

    /** When each player threw their last Wind Boost. */
    private final Map<UUID, Long> lastThrow = new HashMap<>();
    /** The players whose next fall does not hurt, and when they were thrown. */
    private final Map<UUID, Long> cushioned = new HashMap<>();

    /** This many Wind Boosts: their name and what they do. */
    static ItemStack item(int amount) {
        ItemStack item = new ItemStack(MATERIAL, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(NAME);
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "A gust of wind throws you");
        lore.add(ChatColor.GRAY + "where you look. Your fall");
        lore.add(ChatColor.GRAY + "after it does not hurt.");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /** True if this item is a Wind Boost. */
    static boolean is(ItemStack item) {
        if (item == null || item.getType() != MATERIAL || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.hasDisplayName() && NAME.equals(meta.getDisplayName());
    }

    /**
     * The push of a throw for a player looking along (x, y, z): {@link #FORWARD} on the ground the
     * way they look (nothing forward looking straight up or down), and up as the leap of the lobby.
     */
    static double[] push(double x, double y, double z) {
        double flat = Math.sqrt(x * x + z * z);
        double forwardX = flat > 1e-6 ? x / flat * FORWARD : 0;
        double forwardZ = flat > 1e-6 ? z / flat * FORWARD : 0;
        return new double[] {forwardX, Math.max(UP_MIN, y * UP_LOOK + UP_ADD), forwardZ};
    }

    /** The puffs of the tornado, from the feet up: {x, y, z} around the player, a spiral that widens. */
    static List<double[]> tornado() {
        List<double[]> puffs = new ArrayList<>();
        for (int i = 0; i < PUFFS; i++) {
            double part = i / (double) (PUFFS - 1);
            double angle = i * 0.9;
            double radius = 0.25 + (TORNADO_RADIUS - 0.25) * part;
            puffs.add(new double[] {Math.cos(angle) * radius, part * TORNADO_HEIGHT, Math.sin(angle) * radius});
        }
        return Collections.unmodifiableList(puffs);
    }

    /** True if this player may throw one now: the wait since their last throw is over. */
    boolean ready(UUID player, long now) {
        Long last = lastThrow.get(player);
        return last == null || now - last >= COOLDOWN_MS;
    }

    /** The throw: the tornado at the feet, the push, the fall that follows cushioned. The item is used up by the caller. */
    void launch(Player player, long now) {
        thrown(player.getUniqueId(), now);
        Location feet = player.getLocation();
        Vector look = player.getEyeLocation().getDirection();
        double[] push = push(look.getX(), look.getY(), look.getZ());
        player.setVelocity(new Vector(push[0], push[1], push[2]));
        player.setFallDistance(0f);
        World world = feet.getWorld();
        for (double[] puff : tornado()) {
            world.spigot().playEffect(feet.clone().add(puff[0], puff[1], puff[2]), Effect.CLOUD, 0, 0, 0.05f, 0.05f, 0.05f,
                    0.01f, 2, 64);
        }
        world.playSound(feet, Sound.BAT_TAKEOFF, 1f, 1f);
        world.playSound(feet, Sound.ENDERDRAGON_WINGS, 0.6f, 1.6f);
    }

    /** This player threw one now: the wait starts, their next fall is cushioned. */
    void thrown(UUID player, long now) {
        lastThrow.put(player, now);
        cushioned.put(player, now);
    }

    /** True if this fall of the player does not hurt: the first one after a throw, soon enough. Asked once per fall. */
    boolean cushions(UUID player, long now) {
        Long thrown = cushioned.remove(player);
        return thrown != null && now - thrown <= CUSHION_MS;
    }

    /** This player is gone from the game. */
    void forget(UUID player) {
        lastThrow.remove(player);
        cushioned.remove(player);
    }

    /** The end of the game. */
    void clear() {
        lastThrow.clear();
        cushioned.clear();
    }
}
