package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.inventory.ItemStack;

/**
 * The Wind Charge (Abel's list of 14/12: « Wind Charge (le Wind Boost lancé) »): a ball of wind
 * thrown as a snowball, with the vanilla throw (no speed of its own), that leaves a trail of cloud.
 * Where it lands, its gust pushes everyone near, its thrower too: at one's feet it is a jump, falling
 * it is a brake (the fall so far is forgotten). The push is the fireball's, measured and set in
 * boule-de-feu: ({@link BedwarsSettings.Fireball#push}, within its {@link BedwarsSettings.Fireball#reaches});
 * nothing else scales it. No damage, no block broken; an enemy pushed counts as hit by the thrower
 * (the kill if they fall). The wait between two throws is the fireball's ({@value #COOLDOWN_MS} ms).
 * One per game; main thread only.
 */
final class WindCharge {

    static final Material MATERIAL = Material.FIREWORK_CHARGE;
    /** The wait between two throws: the fireball's (BedwarsGame.FIREBALL_COOLDOWN_MS). */
    static final long COOLDOWN_MS = BedwarsGame.FIREBALL_COOLDOWN_MS;

    /** The balls in the air: the ball, and who threw it. */
    private final Map<UUID, Projectile> balls = new HashMap<>();
    private final Map<UUID, UUID> throwers = new HashMap<>();

    static ItemStack item(int amount) {
        return GameItem.star(amount, Color.WHITE, GameItem.WIND_CHARGE.displayName() + org.bukkit.ChatColor.GRAY + " (right click)",
                "Throw it: where it lands, its", "gust pushes everyone near,", "you too. No damage.",
                "At your feet: a jump.", "Falling: a brake.");
    }

    /**
     * The push of a gust at (bx, by, bz) on a player at (px, py, pz): the fireball's, or null when
     * the player is out of its reach.
     */
    static double[] gust(BedwarsSettings.Fireball rules, double bx, double by, double bz, double px, double py, double pz) {
        if (!rules.reaches(px - bx, py - by, pz - bz)) {
            return null;
        }
        return rules.push(bx, by, bz, px, py, pz);
    }

    /** This ball was thrown by this player. */
    void thrown(Projectile ball, UUID thrower) {
        balls.put(ball.getUniqueId(), ball);
        throwers.put(ball.getUniqueId(), thrower);
    }

    /** True if this entity is a Wind Charge in the air. */
    boolean is(Entity entity) {
        return entity != null && balls.containsKey(entity.getUniqueId());
    }

    /** This ball has landed: no longer followed. Its thrower, or null if it was not one. */
    UUID landed(Entity ball) {
        balls.remove(ball.getUniqueId());
        return throwers.remove(ball.getUniqueId());
    }

    /** The trail of the balls in the air; the ones gone (out of the world) are forgotten. */
    void trail() {
        Iterator<Map.Entry<UUID, Projectile>> it = balls.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Projectile> entry = it.next();
            Projectile ball = entry.getValue();
            if (!ball.isValid()) {
                throwers.remove(entry.getKey());
                it.remove();
                continue;
            }
            ball.getWorld().spigot().playEffect(ball.getLocation(), Effect.CLOUD, 0, 0, 0.05f, 0.05f, 0.05f, 0.01f, 2, 64);
        }
    }

    /** The burst where a ball lands: seen and heard by all around. */
    static void burst(Location at) {
        World world = at.getWorld();
        world.spigot().playEffect(at, Effect.CLOUD, 0, 0, 0.8f, 0.5f, 0.8f, 0.08f, 40, 64);
        world.spigot().playEffect(at, Effect.EXPLOSION, 0, 0, 0.3f, 0.3f, 0.3f, 0.02f, 6, 64);
        world.playSound(at, Sound.ENDERDRAGON_WINGS, 1f, 1.8f);
        world.playSound(at, Sound.BAT_TAKEOFF, 1f, 0.8f);
    }

    /** True while a ball is in the air. */
    boolean active() {
        return !balls.isEmpty();
    }

    /** This player is gone from the game: their balls still in the air fall harmless. */
    void forget(UUID player) {
        List<UUID> theirs = new ArrayList<>();
        for (Map.Entry<UUID, UUID> entry : throwers.entrySet()) {
            if (entry.getValue().equals(player)) {
                theirs.add(entry.getKey());
            }
        }
        for (UUID ball : theirs) {
            Projectile projectile = balls.remove(ball);
            throwers.remove(ball);
            if (projectile != null) {
                projectile.remove();
            }
        }
    }

    /** The end of the game: the balls in the air go. */
    void clear() {
        for (Projectile ball : balls.values()) {
            ball.remove();
        }
        balls.clear();
        throwers.clear();
    }
}
