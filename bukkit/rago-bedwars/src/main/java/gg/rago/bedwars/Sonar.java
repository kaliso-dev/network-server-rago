package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * The Sonar (Abel's list of 14/12: « Sonar : 3 s de particules au-dessus des ennemis dans un
 * rayon »): its user's team sees, {@value #SECONDS} s long (sonar.secondes), a column of particles
 * above each enemy who was within {@value #RADIUS} blocks of the user when it pinged (sonar.rayon),
 * wherever they go meanwhile; only that team sees them. The enemies found hear a ping and see a
 * warning, so they know to move. Never in a mode where the players are invisible
 * ({@link BedwarsGame#hidesPlayers}), nor while the teams cannot fight. One per game; main thread only.
 */
final class Sonar {

    static final Material MATERIAL = Material.EYE_OF_ENDER;
    static final int SECONDS = 3;
    static final double RADIUS = 24.0;

    /** The pings going on. */
    private final List<Ping> pings = new ArrayList<>();

    static ItemStack item(int amount) {
        return GameItem.named(MATERIAL, amount, (short) 0, GameItem.SONAR.displayName() + ChatColor.GRAY + " (right click)",
                "Your team sees the enemies", "within 24 blocks of you", "for 3 s. They hear the ping.");
    }

    /** True if an enemy this far from the user (each way, blocks) is found. */
    static boolean finds(double dx, double dy, double dz, double radius) {
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    /** A ping of this team (its object, from the game), showing these enemies, until then. */
    void ping(Object team, List<UUID> found, long until) {
        pings.add(new Ping(team, found, until));
    }

    /** The pings going on now: {team, the enemies found}; the ones over are forgotten. */
    List<Object[]> going(long now) {
        List<Object[]> going = new ArrayList<>();
        Iterator<Ping> it = pings.iterator();
        while (it.hasNext()) {
            Ping ping = it.next();
            if (now >= ping.until) {
                it.remove();
            } else {
                going.add(new Object[] {ping.team, ping.found});
            }
        }
        return going;
    }

    boolean active() {
        return !pings.isEmpty();
    }

    /** This player is gone or dead: no longer shown. */
    void forget(UUID player) {
        for (Ping ping : pings) {
            ping.found.remove(player);
        }
    }

    void clear() {
        pings.clear();
    }

    private static final class Ping {
        final Object team;
        final List<UUID> found;
        final long until;

        Ping(Object team, List<UUID> found, long until) {
            this.team = team;
            this.found = new ArrayList<>(found);
            this.until = until;
        }
    }
}
