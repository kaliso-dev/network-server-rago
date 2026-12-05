package gg.rago.lobby;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.chat.ChatTypes;
import com.github.retrooper.packetevents.protocol.player.User;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * The line just above the hotbar (the action bar), through packetevents: 1.8.8's API has none. The
 * client shows it for about three seconds; the text keeps its § colours.
 */
final class ActionBar {

    private ActionBar() {
    }

    // GAME_INFO is marked deprecated for the newest versions, where the action bar has its own
    // packet; packetevents still sends it to the 1.8 clients of this server as the chat's position 2
    @SuppressWarnings("deprecation")
    static void send(Player player, String text) {
        try {
            User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
            if (user != null) {
                user.sendMessage(Component.text(text), ChatTypes.GAME_INFO);
            }
        } catch (RuntimeException | LinkageError e) {
            // packetevents not ready, or this player's connection gone: no line this time
        }
    }
}
