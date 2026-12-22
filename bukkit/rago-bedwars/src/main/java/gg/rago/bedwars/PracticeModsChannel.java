package gg.rago.bedwars;

import java.nio.charset.StandardCharsets;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Tells the Rago Practice mods (Abel's private test mods, injected into Rago Client by Rago NoDelay
 * Admin) what their player's client cannot see: an enemy bought obsidian (Abel, 29/11/2026:
 * "Obbydetector chaque fois qu'un ennemi achete de l'obby alerter le joueur"). A plugin message on
 * {@value #CHANNEL}, only to a player who has the permission {@value #PERMISSION} (operators by
 * default) and whose client registered the channel: nobody else gets anything, so a client made
 * from this public code learns nothing without the permission. Main thread only.
 */
final class PracticeModsChannel {

    static final String CHANNEL = "rago:practice";
    static final String PERMISSION = "rago.practice.mods";

    private PracticeModsChannel() {
    }

    /** Lets the plugin send on the channel (once, when it starts). */
    static void register(Plugin plugin) {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
    }

    /**
     * "buy", the shop item's id, the buyer's name in their team's colour and how many they got, in
     * UTF-8, each after a NUL but the first.
     */
    static byte[] bought(String item, String buyer, int amount) {
        return ("buy\0" + item + "\0" + buyer + "\0" + amount).getBytes(StandardCharsets.UTF_8);
    }

    /** True if this player may get the messages: the permission and the channel registered by their client. */
    static boolean listens(Player player) {
        return player != null && player.isOnline() && player.hasPermission(PERMISSION)
                && player.getListeningPluginChannels().contains(CHANNEL);
    }

    /** Sends {@code message} to {@code player} if they may get it; a failure never stops the game. */
    static void send(Plugin plugin, Player player, byte[] message) {
        if (!listens(player)) {
            return;
        }
        try {
            player.sendPluginMessage(plugin, CHANNEL, message);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Could not send " + CHANNEL + " to " + player.getName() + ": " + e);
        }
    }
}
