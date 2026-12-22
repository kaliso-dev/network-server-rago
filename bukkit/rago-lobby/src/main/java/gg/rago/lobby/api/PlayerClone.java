package gg.rago.lobby.api;

import org.bukkit.Location;

/**
 * A clone of a player that only the clients see, made by the lobby ({@link LobbyService#spawnClone}):
 * no entity on the server, nothing to hurt or to push. The Decoy of the Bed Wars modes. Main thread only.
 */
public interface PlayerClone {

    /** Moves it there, turned to the place's yaw. */
    void moveTo(Location at);

    /** Takes it away from every client; nothing more once done. */
    void remove();

    /** True once removed (by {@link #remove}, or the lobby stopping). */
    boolean removed();
}
