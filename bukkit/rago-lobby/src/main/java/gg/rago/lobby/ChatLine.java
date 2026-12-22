package gg.rago.lobby;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * A chat line with parts to click, sent through the vanilla /tellraw as the duel buttons and
 * [PLAY AGAIN]: 1.8.8's API has no clickable text (bungeecord-chat is left out). Colours are the
 * JSON names (gray, green, red...). Player names are letters, digits and _, safe in the command.
 */
final class ChatLine {

    private final StringBuilder json = new StringBuilder("[\"\"");

    /** Plain text in this colour. */
    ChatLine text(String text, String colour) {
        json.append(",{\"text\":\"").append(NextGame.escape(text)).append("\",\"color\":\"").append(colour).append("\"}");
        return this;
    }

    /** A bold button that runs this command on a click, with this text on hover. */
    ChatLine button(String text, String colour, String command, String hover) {
        return part(text, colour, true, "run_command", command, hover);
    }

    /** Text that runs this command on a click, not bold (a line of a list). */
    ChatLine link(String text, String colour, String command, String hover) {
        return part(text, colour, false, "run_command", command, hover);
    }

    /** Text that puts this command in the chat bar on a click, for the player to finish it. */
    ChatLine suggest(String text, String colour, String command, String hover) {
        return part(text, colour, false, "suggest_command", command, hover);
    }

    private ChatLine part(String text, String colour, boolean bold, String action, String command, String hover) {
        json.append(",{\"text\":\"").append(NextGame.escape(text)).append("\",\"color\":\"").append(colour).append('"');
        if (bold) {
            json.append(",\"bold\":true");
        }
        json.append(",\"clickEvent\":{\"action\":\"").append(action).append("\",\"value\":\"")
                .append(NextGame.escape(command)).append("\"}")
                .append(",\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"").append(NextGame.escape(hover)).append("\"}}");
        return this;
    }

    String json() {
        return json + "]";
    }

    void send(Player player) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + player.getName() + " " + json());
    }
}
