package gg.rago.bedwars;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * A line of text over a player's hotbar, the action bar (Breach shows there where the player is, and
 * the plant or the defuse going on). 1.8 has no API for it: the server's own chat packet of type 2,
 * found by reflection, as {@link ArmourHider} finds its packet (v1_8_R3). The lobby's bar is off for a
 * player in a game, so nothing writes over it. If the server has none of it, nothing shows, and it is
 * said once in the log. Main thread only.
 */
final class ActionBarLine {

    /** The type of a chat packet shown over the hotbar. */
    private static final byte OVER_THE_HOTBAR = 2;

    private static boolean failed;
    private static Constructor<?> packet;
    private static Constructor<?> text;
    private static Method handle;
    private static Field connection;
    private static Method send;

    private ActionBarLine() {
    }

    /** Shows this line over the player's hotbar (for about two seconds, as the client keeps it). */
    static void show(Player player, String line, Logger logger) {
        if (!ready(logger)) {
            return;
        }
        try {
            Object to = connection.get(handle.invoke(player));
            send.invoke(to, packet.newInstance(text.newInstance(line), OVER_THE_HOTBAR));
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            logger.log(Level.WARNING, "Cannot show lines over the hotbar any more", e);
        }
    }

    private static boolean ready(Logger logger) {
        if (failed) {
            return false;
        }
        if (packet != null) {
            return true;
        }
        try {
            // org.bukkit.craftbukkit.v1_8_R3: its version is that of the server's own classes
            String craft = Bukkit.getServer().getClass().getPackage().getName();
            String nms = "net.minecraft.server." + craft.substring(craft.lastIndexOf('.') + 1) + ".";
            handle = Class.forName(craft + ".entity.CraftPlayer").getMethod("getHandle");
            connection = Class.forName(nms + "EntityPlayer").getField("playerConnection");
            send = Class.forName(nms + "PlayerConnection").getMethod("sendPacket", Class.forName(nms + "Packet"));
            text = Class.forName(nms + "ChatComponentText").getConstructor(String.class);
            packet = Class.forName(nms + "PacketPlayOutChat").getConstructor(Class.forName(nms + "IChatBaseComponent"),
                    byte.class);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            logger.log(Level.WARNING, "Cannot show lines over the hotbar on this server: none shows", e);
            return false;
        }
    }
}
