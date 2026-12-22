package gg.rago.lobby.api;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * A player figure that only some clients see, made by the lobby ({@link LobbyService#spawnFigure}): a
 * name and a skin of its own, no entity on the server, nothing to hit, to push or to stand on. The
 * ghost of Ghost Ranked, playing back the recorded run of a player who may be offline. Main thread only.
 */
public interface GhostFigure {

    /** This player sees it too from now on (one who comes to watch the race), where it is now. */
    void show(Player viewer);

    /** Moves it there (turned to the place's yaw and pitch), crouched or not, sprinting or not. */
    void moveTo(Location at, boolean sneaking, boolean sprinting);

    /** The item in its hand (null or air: nothing). */
    void hold(ItemStack item);

    /** Swings its arm (a block placed, a hit). */
    void swing();

    /** Takes it away from every client; nothing more once done. */
    void remove();

    /** True once removed (by {@link #remove}, or the lobby stopping). */
    boolean removed();
}
