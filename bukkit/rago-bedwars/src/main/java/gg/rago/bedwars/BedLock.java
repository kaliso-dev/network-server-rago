package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * The Bed Lock (Abel's list of 14/12: « Bed Lock : le lit (ou le bloc objectif) incassable 4 s »):
 * used within {@value #DISTANCE} blocks of one's own bed standing (bed-lock.distance), or of the
 * block that stands for it (Emerald Rush+'s emerald block: whatever {@link BedwarsGame#bedTeam}
 * says), it cannot be broken for {@value #SECONDS} s (bed-lock.secondes). Once a life: a second one
 * waits for the next life. It shows: sparks around the bed while it holds, every enemy told when it
 * locks, and an attacker who hits it told how long is left. One per game; main thread only.
 */
final class BedLock {

    static final Material MATERIAL = Material.TRIPWIRE_HOOK;
    static final int SECONDS = 4;
    static final double DISTANCE = 5.0;

    /** Until when each team's bed holds. */
    private final Map<Object, Long> lockedUntil = new LinkedHashMap<>();
    /** The players who locked their bed in this life. */
    private final Set<UUID> usedThisLife = new HashSet<>();

    static ItemStack item(int amount) {
        return GameItem.named(MATERIAL, amount, (short) 0, GameItem.BED_LOCK.displayName() + ChatColor.GRAY + " (right click)",
                "Near your bed: nobody can", "break it for 4 s.", "Once a life. Your enemies", "are told.");
    }

    /** True if a player this far from their bed (each way, blocks) is near enough to lock it. */
    static boolean near(double dx, double dy, double dz, double distance) {
        return dx * dx + dy * dy + dz * dz <= distance * distance;
    }

    /** The milliseconds left of a lock until then, now; 0 when it is over. */
    static long left(Long until, long now) {
        return until == null ? 0 : Math.max(0, until - now);
    }

    /** True if this player already locked their bed in this life. */
    boolean usedThisLife(UUID player) {
        return usedThisLife.contains(player);
    }

    /** This player locks their team's bed until then. */
    void lock(Object team, UUID player, long until) {
        lockedUntil.put(team, until);
        usedThisLife.add(player);
    }

    /** The milliseconds this team's bed still holds now; 0 when it does not. */
    long left(Object team, long now) {
        return left(lockedUntil.get(team), now);
    }

    /** The teams whose bed holds now; the locks over are forgotten. */
    List<Object> locked(long now) {
        List<Object> locked = new ArrayList<>();
        List<Object> over = new ArrayList<>();
        for (Map.Entry<Object, Long> entry : lockedUntil.entrySet()) {
            if (entry.getValue() > now) {
                locked.add(entry.getKey());
            } else {
                over.add(entry.getKey());
            }
        }
        for (Object team : over) {
            lockedUntil.remove(team);
        }
        return locked;
    }

    boolean active() {
        return !lockedUntil.isEmpty();
    }

    /** A new life for this player (or they left): they may lock again. */
    void forget(UUID player) {
        usedThisLife.remove(player);
    }

    void clear() {
        lockedUntil.clear();
        usedThisLife.clear();
    }
}
