package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

/**
 * /help (and /?): what a player can do here, in two pages of lines to click, instead of the server's
 * list of every command of every plugin. Page 1, the essentials: how to play, leave, come back, play
 * with friends, report; page 2, the commands by theme. A command that needs a name is put in the
 * chat bar to finish; /l too, which loses a duel. The server registers /help before the plugins: it
 * is caught before it runs.
 */
final class HelpMenu implements Listener {

    /** The labels caught, with the server's own prefix too. */
    private static final List<String> LABELS = Arrays.asList("help", "?", "bukkit:help", "bukkit:?", "aide");

    private final RagoLobby lobby;

    HelpMenu(RagoLobby lobby) {
        this.lobby = lobby;
    }

    /** True for /help, /?, with any words after. */
    static boolean isHelp(String message) {
        if (message.length() < 2 || message.charAt(0) != '/') {
            return false;
        }
        String label = message.substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        return LABELS.contains(label);
    }

    /** The page asked for: /help 2 is the second, anything else the first. */
    static int page(String message) {
        String[] words = message.trim().split(" +");
        return words.length > 1 && words[1].equals("2") ? 2 : 1;
    }

    // after the freeze of the staff (LOWEST), which lets a frozen player use no command
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!isHelp(event.getMessage())) {
            return;
        }
        event.setCancelled(true);
        show(event.getPlayer(), page(event.getMessage()));
    }

    void show(Player player, int page) {
        player.sendMessage(LobbyWelcome.RULE);
        if (page == 2) {
            player.sendMessage(Brand.ACCENT + "" + ChatColor.BOLD + "Help " + ChatColor.GRAY + "(2/2) "
                    + ChatColor.WHITE + "Every command " + ChatColor.DARK_GRAY + "- click one");
            for (ChatLine line : commands()) {
                line.send(player);
            }
            new ChatLine().button("« Back", "yellow", "/help", "The essentials").send(player);
        } else {
            player.sendMessage(Brand.ACCENT + "" + ChatColor.BOLD + "Help " + ChatColor.GRAY + "(1/2) "
                    + ChatColor.WHITE + "The essentials " + ChatColor.DARK_GRAY + "- click one");
            for (ChatLine line : essentials()) {
                line.send(player);
            }
            new ChatLine().button("Every command »", "yellow", "/help 2", "Page 2: the commands by theme").send(player);
        }
        player.sendMessage(LobbyWelcome.RULE);
    }

    /** Page 1: one line each, what it does in words. */
    static List<ChatLine> essentials() {
        List<ChatLine> lines = new ArrayList<>();
        lines.add(new ChatLine().button("[PLAY]", "green", "/play", "Pick a mode and join its queue")
                .text(" Right click the compass of your hotbar, or /play.", "gray"));
        lines.add(new ChatLine().suggest("/l", "white", "/l", "Back to the lobby")
                .text(" Back to the lobby. In a duel you lose it; in Bed Wars, ", "gray")
                .link("/rejoin", "white", "/rejoin", "Back into your game of Bed Wars").text(" takes you back.", "gray"));
        lines.add(new ChatLine().suggest("/party invite <player>", "white", "/party invite ", "Invite a friend to your party")
                .text(" Play together: the leader queues for the party.", "gray"));
        lines.add(new ChatLine().suggest("/duel <player>", "white", "/duel ", "Challenge a player of the lobby")
                .text(" Challenge a player of the lobby.", "gray"));
        lines.add(new ChatLine().suggest("/spectate <player>", "white", "/spectate ", "Watch a friend's game")
                .text(" Watch a friend's game.", "gray"));
        lines.add(new ChatLine().link("/report", "white", "/report", "Report a player of your game")
                .text(" Report a cheater of your game: click their name.", "gray"));
        lines.add(new ChatLine().link("/settings", "white", "/settings", "Your settings")
                .text(" Messages, invites, time of day, play again at once.", "gray"));
        lines.add(new ChatLine().text("Hotbar: ", "gray").text("compass", "white").text(" modes, ", "gray")
                .text("book", "white").text(" kit editor, ", "gray").text("emerald", "white").text(" shop, ", "gray")
                .text("head", "white").text(" profile.", "gray"));
        return lines;
    }

    /** Page 2: a theme per line, its commands to click (those that need a word, to finish in the chat bar). */
    List<ChatLine> commands() {
        List<ChatLine> lines = new ArrayList<>();
        lines.add(theme("Play", "/play", "/ranked", "/queue leave", "/playagain", "/rejoin", "/replay", "/hypixel import "));
        lines.add(theme("Social", "/friend add ", "/msg ", "/r ", "/party invite ", "/pc ", "/chat ", "/clan"));
        lines.add(theme("You", "/profile", "/stats", "/level", "/quests", "/achievements", "/titles", "/display ", "/season"));
        lines.add(theme("Boards", "/top elo", "/top wins", "/top streak", "/top level", "/halloffame"));
        lines.add(theme("Shop", "/shop", "/daily", "/booster", "/pack", "/gift "));
        lines.add(theme("Server", "/ping", "/rules", "/discord", "/site", "/store", "/report"));
        return lines;
    }

    /** A theme's line: its name, then its commands; one that ends with a space waits for a word. */
    private ChatLine theme(String name, String... commands) {
        ChatLine line = new ChatLine().text(name + ": ", "yellow");
        for (String command : commands) {
            String shown = command.trim();
            String hover = description(shown);
            if (command.endsWith(" ")) {
                line.suggest(shown, "white", command, hover);
            } else {
                line.link(shown, "white", command, hover);
            }
            line.text("  ", "gray");
        }
        return line;
    }

    /** What the command does, from plugin.yml. */
    private String description(String command) {
        String label = command.substring(1).split(" ", 2)[0];
        PluginCommand known = lobby.getCommand(label);
        String description = known == null ? "" : known.getDescription();
        return description == null || description.isEmpty() ? command : command + "\n" + description;
    }
}
