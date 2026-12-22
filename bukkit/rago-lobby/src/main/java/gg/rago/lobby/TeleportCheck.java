package gg.rago.lobby;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Whether a player's client has taken their last teleport: from a teleport until the client
 * answers it from the place it was sent to, the server's PlayerConnection.checkMovement is false
 * and the server takes none of its moves (the 1.8 server's own rule). A client far behind on what
 * the server sends it (a slow connection) answers seconds later. Read by reflection, on this
 * server's classes only; if they are not as expected, every client counts as there (the games then
 * start as before), said once in the log. Main thread only.
 */
final class TeleportCheck {

    private final Logger log;
    private boolean looked;
    private boolean warned;
    private Method handle;
    private Field connection;
    private Field checkMovement;

    TeleportCheck(Logger log) {
        this.log = log;
    }

    /** True once the player's client answered their last teleport; true for a RagoBot, and if unknown. */
    boolean taken(Player player) {
        if (RagoBots.isBot(player) || !ready()) {
            return true;
        }
        try {
            Object entity = handle.invoke(player);
            Object playerConnection = entity == null ? null : connection.get(entity);
            return playerConnection == null || checkMovement.getBoolean(playerConnection);
        } catch (ReflectiveOperationException | RuntimeException e) {
            give(e);
            return true;
        }
    }

    private boolean ready() {
        if (!looked) {
            looked = true;
            try {
                String craftRoot = Bukkit.getServer().getClass().getPackage().getName();
                String version = craftRoot.substring(craftRoot.lastIndexOf('.') + 1);
                Class<?> craftPlayer = Class.forName(craftRoot + ".entity.CraftPlayer");
                Class<?> entityPlayer = Class.forName("net.minecraft.server." + version + ".EntityPlayer");
                Class<?> playerConnection = Class.forName("net.minecraft.server." + version + ".PlayerConnection");
                Field confirmed = playerConnection.getDeclaredField("checkMovement");
                if (confirmed.getType() != boolean.class) {
                    throw new NoSuchFieldException("PlayerConnection.checkMovement is a " + confirmed.getType());
                }
                confirmed.setAccessible(true);
                handle = craftPlayer.getMethod("getHandle");
                connection = entityPlayer.getField("playerConnection");
                checkMovement = confirmed;
            } catch (ReflectiveOperationException | RuntimeException e) {
                give(e);
            }
        }
        return checkMovement != null;
    }

    /** Not readable here: every client counts as there from now on. */
    private void give(Exception e) {
        if (!warned) {
            warned = true;
            log.warning("Cannot tell when a client took its teleport (" + e
                    + "): games start without waiting for slow clients.");
        }
        handle = null;
        connection = null;
        checkMovement = null;
        looked = true;
    }
}
