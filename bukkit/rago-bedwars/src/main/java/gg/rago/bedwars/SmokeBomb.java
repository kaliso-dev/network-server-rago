package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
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
 * The Smoke Bomb (Abel's list of 14/12: « Smoke Bomb : un nuage de ~6 s, Blindness 1 s renouvelée »):
 * thrown as a snowball, with the vanilla throw; where it lands, a cloud of smoke of
 * {@value #RADIUS} blocks around stays {@value #SECONDS} s (smoke-bomb.secondes, .rayon). Whoever is
 * in it, of any team, the thrower too, is blinded {@value #BLIND_TICKS} ticks, given again each
 * second: the particles alone would not do, a player may turn them off. Never in a mode where the
 * players are invisible ({@link BedwarsGame#hidesPlayers}). One per game; main thread only.
 */
final class SmokeBomb {

    static final Material MATERIAL = Material.FIREWORK_CHARGE;
    static final int SECONDS = 6;
    static final double RADIUS = 3.0;
    /** Blindness 1 s, given again each second; a little more, so that it never flickers off between two. */
    static final int BLIND_TICKS = 25;
    /** The cloud reaches this far under its middle and above it (blocks). */
    static final double BELOW = 1.0;
    static final double ABOVE = 3.0;

    /** The bombs in the air: the bomb, and who threw it. */
    private final Map<UUID, Projectile> bombs = new HashMap<>();
    private final Map<UUID, UUID> throwers = new HashMap<>();
    /** The clouds: their middle, and when they clear. */
    private final List<Cloud> clouds = new ArrayList<>();

    static ItemStack item(int amount) {
        return GameItem.star(amount, Color.GRAY, GameItem.SMOKE_BOMB.displayName() + ChatColor.GRAY + " (right click)",
                "Throw it: a cloud of smoke", "for 6 s. Whoever is in it", "is blinded, you too.");
    }

    /** True if a player at (px, py, pz) is in the cloud of middle (cx, cy, cz) and this radius. */
    static boolean inside(double cx, double cy, double cz, double px, double py, double pz, double radius) {
        double dx = px - cx;
        double dz = pz - cz;
        double dy = py - cy;
        return dx * dx + dz * dz <= radius * radius && dy >= -BELOW && dy <= ABOVE;
    }

    void thrown(Projectile bomb, UUID thrower) {
        bombs.put(bomb.getUniqueId(), bomb);
        throwers.put(bomb.getUniqueId(), thrower);
    }

    boolean is(Entity entity) {
        return entity != null && bombs.containsKey(entity.getUniqueId());
    }

    /** This bomb landed: its thrower, or null if it was not one. */
    UUID landed(Entity bomb) {
        bombs.remove(bomb.getUniqueId());
        return throwers.remove(bomb.getUniqueId());
    }

    /** A cloud there until then. */
    void cloud(Location at, long until) {
        clouds.add(new Cloud(at.clone(), until));
        World world = at.getWorld();
        world.playSound(at, Sound.FIZZ, 1f, 0.6f);
        world.playSound(at, Sound.FIREWORK_BLAST, 1f, 0.5f);
    }

    /** The middles of the clouds still there now; the ones gone are forgotten. */
    List<Location> clouds(long now) {
        List<Location> there = new ArrayList<>();
        Iterator<Cloud> it = clouds.iterator();
        while (it.hasNext()) {
            Cloud cloud = it.next();
            if (now >= cloud.until) {
                it.remove();
            } else {
                there.add(cloud.at.clone());
            }
        }
        return there;
    }

    /** The smoke of a cloud, for everyone around: thick, over all its radius. */
    static void smoke(Location at, double radius) {
        World world = at.getWorld();
        float spread = (float) (radius * 0.6);
        world.spigot().playEffect(at.clone().add(0, 1, 0), Effect.LARGE_SMOKE, 0, 0, spread, 1.0f, spread, 0.01f, 60, 64);
        world.spigot().playEffect(at.clone().add(0, 0.5, 0), Effect.CLOUD, 0, 0, spread, 0.6f, spread, 0.005f, 25, 64);
    }

    /** The trail of the bombs in the air. */
    void trail() {
        Iterator<Map.Entry<UUID, Projectile>> it = bombs.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Projectile> entry = it.next();
            Projectile bomb = entry.getValue();
            if (!bomb.isValid()) {
                throwers.remove(entry.getKey());
                it.remove();
                continue;
            }
            bomb.getWorld().spigot().playEffect(bomb.getLocation(), Effect.PARTICLE_SMOKE, 0, 0, 0.05f, 0.05f, 0.05f, 0.01f, 3, 64);
        }
    }

    boolean active() {
        return !bombs.isEmpty() || !clouds.isEmpty();
    }

    /** This player left: their bombs in the air go (their clouds stay their time). */
    void forget(UUID player) {
        List<UUID> theirs = new ArrayList<>();
        for (Map.Entry<UUID, UUID> entry : throwers.entrySet()) {
            if (entry.getValue().equals(player)) {
                theirs.add(entry.getKey());
            }
        }
        for (UUID bomb : theirs) {
            Projectile projectile = bombs.remove(bomb);
            throwers.remove(bomb);
            if (projectile != null) {
                projectile.remove();
            }
        }
    }

    void clear() {
        for (Projectile bomb : bombs.values()) {
            bomb.remove();
        }
        bombs.clear();
        throwers.clear();
        clouds.clear();
    }

    private static final class Cloud {
        final Location at;
        final long until;

        Cloud(Location at, long until) {
            this.at = at;
            this.until = until;
        }
    }
}
