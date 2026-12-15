package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * The Recall (Abel's list of 14/12: « Recall : un premier clic pose une balise, un second dans les
 * 8 s ramène »): a first right click sets a beacon where the player stands, which everyone sees
 * (particles, not only the user's); a second within {@value #WINDOW_MS} ms (recall.secondes) brings
 * them back to it, and only then is the item used. Any damage taken in between puts the beacon out:
 * the item stays, a new beacon waits {@value #AFTER_HIT_MS} ms (recall.attente-ms). A beacon whose
 * place got blocked (a block placed in it) cannot be gone back to. A death, leaving the game and the
 * end of the game put it out. One per game; main thread only.
 */
final class Recall {

    static final Material MATERIAL = Material.WATCH;
    static final long WINDOW_MS = 8_000L;
    /** After a beacon put out by a hit, before a new one. */
    static final long AFTER_HIT_MS = 3_000L;
    /** A second click this soon after the beacon is the same click (the 1.8 client may send two): nothing. */
    static final long DOUBLE_CLICK_MS = 500L;

    /** What a right click does. */
    enum Click {
        /** A beacon here: none was set, or it faded. */
        SET,
        /** Back to the beacon. */
        BACK
    }

    /** The beacons: their place, and when they were set. */
    private final Map<UUID, Location> beacons = new LinkedHashMap<>();
    private final Map<UUID, Long> setAt = new LinkedHashMap<>();
    /** When each player's beacon was put out by a hit. */
    private final Map<UUID, Long> hitAt = new LinkedHashMap<>();

    static ItemStack item(int amount) {
        return GameItem.named(MATERIAL, amount, (short) 0, GameItem.RECALL.displayName() + ChatColor.GRAY + " (right click)",
                "Right click: a beacon here.", "Again within 8 s: back to it.", "Taking damage puts it out.",
                "Everyone sees the beacon.");
    }

    /** What a right click does for a player whose beacon was set at setAt (null: none), now; null: nothing (the same click twice). */
    static Click click(Long setAt, long now, long window) {
        if (setAt != null && now - setAt < DOUBLE_CLICK_MS) {
            return null;
        }
        return setAt == null || now - setAt > window ? Click.SET : Click.BACK;
    }

    /** True if this player may set a beacon now: no hit put one out within the wait. */
    boolean maySet(UUID player, long now, long wait) {
        Long hit = hitAt.get(player);
        return hit == null || now - hit >= wait;
    }

    /** What this player's right click does now. */
    Click click(UUID player, long now, long window) {
        return click(setAt.get(player), now, window);
    }

    void set(UUID player, Location at, long now) {
        beacons.put(player, at.clone());
        setAt.put(player, now);
    }

    /** This player's beacon, or null. */
    Location beacon(UUID player) {
        Location at = beacons.get(player);
        return at == null ? null : at.clone();
    }

    /** The player went back to their beacon, or it went out: no beacon. */
    void used(UUID player) {
        beacons.remove(player);
        setAt.remove(player);
    }

    /** The player was hurt: their beacon goes out. True if they had one. */
    boolean hurt(UUID player, long now) {
        if (beacons.remove(player) == null) {
            return false;
        }
        setAt.remove(player);
        hitAt.put(player, now);
        return true;
    }

    /** The beacons that faded by now: put out, their owners returned. */
    List<UUID> faded(long now, long window) {
        List<UUID> faded = new ArrayList<>();
        for (Map.Entry<UUID, Long> entry : setAt.entrySet()) {
            if (now - entry.getValue() > window) {
                faded.add(entry.getKey());
            }
        }
        for (UUID player : faded) {
            used(player);
        }
        return faded;
    }

    /** The beacons glow: seen by everyone around (the world's particles, not one player's). */
    void glow(long tick) {
        for (Location at : beacons.values()) {
            double angle = tick * 0.35;
            for (int arm = 0; arm < 2; arm++) {
                double a = angle + arm * Math.PI;
                Location puff = at.clone().add(Math.cos(a) * 0.6, 0.15 + (tick % 20) * 0.1, Math.sin(a) * 0.6);
                at.getWorld().spigot().playEffect(puff, Effect.WITCH_MAGIC, 0, 0, 0f, 0f, 0f, 0f, 1, 64);
            }
            at.getWorld().spigot().playEffect(at.clone().add(0, 0.1, 0), Effect.PORTAL, 0, 0, 0.3f, 0f, 0.3f, 0.2f, 4, 64);
        }
    }

    /** True while a beacon is set. */
    boolean active() {
        return !beacons.isEmpty();
    }

    void forget(UUID player) {
        used(player);
        hitAt.remove(player);
    }

    void clear() {
        beacons.clear();
        setAt.clear();
        hitAt.clear();
    }
}
