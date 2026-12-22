package gg.rago.bedwars;

import gg.rago.lobby.api.PlayerClone;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

/**
 * The Decoy (Abel's list of 14/12: « Leurre : un clone (infrastructure RagoBot/PNJ) »): a clone of
 * its user, with their name, skin, armour and item in hand, that only the clients see (the lobby's
 * {@link PlayerClone}, no entity on the server). It runs {@value #RUN_TICKS} ticks (decoy.secondes)
 * the way its user looked, at a sprinting player's pace, climbing a block as a player would, falling
 * where the ground ends, stopping at a wall; it vanishes in a puff at its first hit (a hit, or a
 * projectile through it), or at the end of its run. Its user gets nothing else: no invisibility.
 * The one who hit it is told it was a decoy; its user, who fell for it. One running per player.
 * One per game; main thread only.
 */
final class Decoy {

    static final Material MATERIAL = Material.SKULL_ITEM;
    /** A player's head (the skull item's data 3). */
    static final short HEAD = 3;
    /** Whether this is a sword: what the decoy holds (Material.*_SWORD). */
    static boolean isSword(Material material) {
        return material != null && material.name().endsWith("_SWORD");
    }

    /** Its run by default: 3 s (Abel's list). */
    static final int RUN_TICKS = 60;
    /** A sprinting player on flat ground: 5.612 blocks a second, the vanilla pace, a tick. */
    static final double SPRINT = 0.2806;
    /** The vanilla physics of a body in the air, each tick: gravity, then drag. */
    static final double GRAVITY = 0.08;
    static final double DRAG = 0.98;
    /** A projectile this close to its middle hits it. */
    static final double HIT_RADIUS = 0.8;

    /** The decoys running: their owner, and where they are. */
    private final Map<UUID, Running> running = new LinkedHashMap<>();

    static ItemStack item(int amount) {
        return GameItem.named(MATERIAL, amount, HEAD, GameItem.DECOY.displayName() + ChatColor.GRAY + " (right click)",
                "A clone of you runs 3 s", "the way you look. One hit", "and it is gone in a puff.");
    }

    /** Is the block there solid (the ground, a wall). */
    interface Ground {
        boolean solid(int x, int y, int z);
    }

    /**
     * Its next place from (x, y, z), falling at vy, running along yaw: {x, y, z, vy}. Forward at a
     * sprint; a block in the way is climbed if the two above it are free and it stands on the
     * ground, else it stops there; where the ground ends, it falls with the vanilla gravity.
     */
    static double[] step(double x, double y, double z, double vy, float yaw, Ground ground) {
        double radians = Math.toRadians(yaw);
        double nx = x - Math.sin(radians) * SPRINT;
        double nz = z + Math.cos(radians) * SPRINT;
        int feet = (int) Math.floor(y + 1e-6);
        boolean onGround = vy <= 0 && ground.solid(floor(x), feet - 1, floor(z)) && y - feet < 1e-3;
        if (ground.solid(floor(nx), feet, floor(nz)) || ground.solid(floor(nx), feet + 1, floor(nz))) {
            boolean climbs = onGround && ground.solid(floor(nx), feet, floor(nz))
                    && !ground.solid(floor(nx), feet + 1, floor(nz)) && !ground.solid(floor(nx), feet + 2, floor(nz))
                    && !ground.solid(floor(x), feet + 2, floor(z));
            if (climbs) {
                return new double[] {nx, feet + 1, nz, 0};
            }
            nx = x;
            nz = z;
        }
        if (onGround && ground.solid(floor(nx), feet - 1, floor(nz))) {
            return new double[] {nx, feet, nz, 0};
        }
        double speed = (vy - GRAVITY) * DRAG;
        double ny = y + speed;
        int below = (int) Math.floor(ny);
        for (int level = feet - 1; level >= below; level--) {
            if (ground.solid(floor(nx), level, floor(nz))) {
                return new double[] {nx, level + 1, nz, 0};
            }
        }
        return new double[] {nx, ny, nz, speed};
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }

    /** A decoy of this player starts: their clone, from there, for this many ticks. */
    void start(UUID owner, PlayerClone clone, Location from, int ticks) {
        Running old = running.remove(owner);
        if (old != null) {
            old.clone.remove();
        }
        running.put(owner, new Running(clone, from.clone(), ticks));
    }

    /** True if this player's decoy runs. */
    boolean runs(UUID owner) {
        return running.containsKey(owner);
    }

    /**
     * A tick: each decoy runs a step; those whose run is over, or fell into the void (under voidY),
     * vanish in a puff. The owners of those that vanished.
     */
    List<UUID> tick(Ground ground, double voidY) {
        List<UUID> over = new ArrayList<>();
        for (Map.Entry<UUID, Running> entry : running.entrySet()) {
            Running decoy = entry.getValue();
            if (decoy.clone.removed()) {
                over.add(entry.getKey());
                continue;
            }
            double[] next = step(decoy.at.getX(), decoy.at.getY(), decoy.at.getZ(), decoy.vy, decoy.at.getYaw(), ground);
            decoy.at.setX(next[0]);
            decoy.at.setY(next[1]);
            decoy.at.setZ(next[2]);
            decoy.vy = next[3];
            decoy.clone.moveTo(decoy.at);
            decoy.ticks--;
            if (decoy.ticks <= 0 || decoy.at.getY() < voidY) {
                over.add(entry.getKey());
            }
        }
        for (UUID owner : over) {
            pop(owner);
        }
        return over;
    }

    /** Where this player's decoy is, or null. */
    Location at(UUID owner) {
        Running decoy = running.get(owner);
        return decoy == null ? null : decoy.at.clone();
    }

    /** The owners of the decoys running. */
    List<UUID> owners() {
        return new ArrayList<>(running.keySet());
    }

    /** This player's decoy vanishes in a puff (seen and heard by all around). True if there was one. */
    boolean pop(UUID owner) {
        Running decoy = running.remove(owner);
        if (decoy == null) {
            return false;
        }
        decoy.clone.remove();
        Location at = decoy.at.clone().add(0, 1, 0);
        World world = at.getWorld();
        world.spigot().playEffect(at, Effect.CLOUD, 0, 0, 0.3f, 0.6f, 0.3f, 0.02f, 25, 64);
        world.playSound(at, Sound.FIZZ, 0.8f, 1.4f);
        return true;
    }

    /** True if a decoy runs. */
    boolean active() {
        return !running.isEmpty();
    }

    /** This player's decoy goes, without a puff (they left, died). */
    void forget(UUID owner) {
        Running decoy = running.remove(owner);
        if (decoy != null) {
            decoy.clone.remove();
        }
    }

    void clear() {
        for (Running decoy : running.values()) {
            decoy.clone.remove();
        }
        running.clear();
    }

    private static final class Running {
        final PlayerClone clone;
        final Location at;
        double vy;
        int ticks;

        Running(PlayerClone clone, Location at, int ticks) {
            this.clone = clone;
            this.at = at;
            this.ticks = ticks;
        }
    }
}
