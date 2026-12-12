package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/**
 * /spawn, /queue (alias /file), /duel, /hypixel and /lobby. The French words of the first version
 * (quitter, accepter, refuser, retirer) still work.
 *
 * <ul>
 *   <li>{@code /party} (alias {@code /p}), {@code /pc <message>}, {@code /chat <party|all>}: the
 *       parties, as on Hypixel ({@link Parties}).
 *   <li>{@code /spawn}, {@code /lobby}, {@code /l}, {@code /hub}: back to the lobby spawn (from a game,
 *       through the game, which counts it as a forfeit).
 *   <li>{@code /queue <mode> [map]} joins a queue (on that map, for a mode that offers a choice:
 *       {@code random} or nothing for any map), {@code /queue leave} leaves it.
 *   <li>{@code /hypixel import [name]} copies the Bed Wars shop and hotbar manager of a Hypixel
 *       account (the player's own without a name), {@code /hypixel shop} shows it.
 *   <li>{@code /lobby setspawn|build|modes|points}, {@code /lobby point <name>|remove <name>|tp <name>}:
 *       for the staff ({@code rago.lobby.admin}).
 * </ul>
 */
final class LobbyCommands implements TabExecutor {

    private static final List<String> ADMIN = Arrays.asList("setspawn", "build", "modes", "point", "points");

    /** The category /ranked opens: Ranked in the compass (the owner's ask of 23/11). */
    static final String RANKED_CATEGORY = "classe";

    private final RagoLobby lobby;

    LobbyCommands(RagoLobby lobby) {
        this.lobby = lobby;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName();
        if (name.equals("hypixel") && args.length == 0) {
            return false;
        }
        if (name.equals("lobby") && args.length > 0 && args[0].equalsIgnoreCase("modes")) {
            listModes(sender);
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        Player player = (Player) sender;
        switch (name) {
            case "party":
                return lobby.parties().command(player, args);
            case "privategame":
                // /pg team: the team menu of a private game of Bedwars Normal, while the party chooses
                if (args.length == 1 && args[0].equalsIgnoreCase("team")) {
                    lobby.queues().rooms().openTeams(player);
                    return true;
                }
                // /pg settings: the party leader sets the game (Speed, Max Diamond...)
                if (args.length == 1 && args[0].equalsIgnoreCase("settings")) {
                    lobby.queues().rooms().openSettings(player);
                    return true;
                }
                return false;
            case "pc":
                if (args.length == 0) {
                    return false;
                }
                lobby.parties().chat(player, String.join(" ", args));
                return true;
            case "chat":
                return lobby.clans().channel(player, args) || lobby.parties().channel(player, args);
            case "clan":
                return lobby.clans().command(player, args);
            case "clanchat":
                if (args.length == 0) {
                    return false;
                }
                lobby.clans().chat(player, String.join(" ", args));
                return true;
            case "spawn":
                lobby.goToSpawn(player);
                return true;
            case "rejoin":
                rejoin(player);
                return true;
            case "playagain":
                lobby.playAgainNow(player);
                return true;
            case "forcestart":
                return forceStart(player, args);
            case "queue":
                return queue(player, args);
            case "play":
                return play(player, args);
            case "ranked":
                // /ranked: the Ranked menu of the compass, as /play does it (the owner's ask of 23/11)
                return play(player, new String[] {RANKED_CATEGORY});
            case "duel":
                return duel(player, args);
            case "hypixel":
                return hypixel(player, args);
            case "replay":
                if (lobby.replayService() == null) {
                    player.sendMessage(ChatColor.RED + "Replays are off on this server.");
                    return true;
                }
                return lobby.replayService().command(player, args);
            case "lobby":
                // /lobby and /l take everyone back, as on Hypixel; the staff words stay for the staff
                if (args.length == 0 || !player.hasPermission("rago.lobby.admin")
                        || !ADMIN.contains(args[0].toLowerCase(java.util.Locale.ROOT))) {
                    lobby.goToSpawn(player);
                    return true;
                }
                return admin(player, args);
            default:
                return false;
        }
    }

    /**
     * /rejoin: back into the game of Bed Wars the player left with /spawn, while it waits for them;
     * from the lobby, or from a game they only watch.
     */
    private void rejoin(Player player) {
        if (lobby.state().isWatching(player.getUniqueId()) && lobby.queues().rejoinable(player)) {
            lobby.goToSpawn(player);
        }
        if (lobby.state().isInGame(player)) {
            player.sendMessage(ChatColor.RED + "You are in a game: go back to the lobby first (/l).");
        } else if (!lobby.queues().rejoin(player)) {
            player.sendMessage(ChatColor.RED + "No game waits for you. " + ChatColor.GRAY
                    + "(/rejoin takes you back into a game of Bed Wars you left with /l, while it goes on.)");
        }
    }

    /** /play: the compass; /play category: its modes (the lines of the welcome run it). */
    private boolean play(Player player, String[] args) {
        if (!lobby.state().isInLobby(player)) {
            player.sendMessage(ChatColor.RED + "Go back to the lobby (/spawn) to pick a mode.");
            return true;
        }
        if (args.length == 0) {
            lobby.menu().open(player);
            return true;
        }
        List<ModeCategory> categories = lobby.settings().categories();
        ModeCategory category = LobbyWelcome.find(categories, String.join(" ", args));
        if (category == null) {
            player.sendMessage(ChatColor.RED + "Unknown category. The categories: " + String.join(", ", LobbyWelcome.ids(categories)));
            return true;
        }
        lobby.menu().openCategory(player, category.id());
        return true;
    }

    /** The word for "any map" in /queue (and its French form). */
    static final List<String> ANY_MAP = Arrays.asList("random", "aleatoire");

    private boolean queue(Player player, String[] args) {
        if (args.length != 1 && args.length != 2) {
            return false;
        }
        if (args[0].equalsIgnoreCase("leave") || args[0].equalsIgnoreCase("quitter")) {
            // /queue leave: every queue; /queue leave <mode>: that one
            GameMode left = args.length == 2 ? lobby.mode(args[1].toLowerCase(java.util.Locale.ROOT)) : null;
            if (args.length == 2 ? left == null || !lobby.queues().leave(player, left, true)
                    : lobby.queues().leave(player, true) == null) {
                player.sendMessage(ChatColor.GRAY + (args.length == 2 ? "You are not in this queue." : "You are not in a queue."));
            }
            return true;
        }
        GameMode mode = lobby.mode(args[0].toLowerCase(java.util.Locale.ROOT));
        if (mode == null) {
            player.sendMessage(ChatColor.RED + "Unknown mode. The modes: " + modeIds());
            return true;
        }
        if (!lobby.state().isInLobby(player) && !lobby.queues().canLetGo(player)) {
            // in a training, the queue is joined from it: the match found takes the player out of it
            player.sendMessage(ChatColor.RED + "Go back to the lobby (/spawn) to join a queue.");
            return true;
        }
        String map = null;
        if (args.length == 2 && !ANY_MAP.contains(args[1].toLowerCase(java.util.Locale.ROOT))) {
            List<String> maps = lobby.queues().mapsOf(mode);
            for (String name : maps) {
                if (name.equalsIgnoreCase(args[1])) {
                    map = name;
                }
            }
            if (map == null) {
                player.sendMessage(ChatColor.RED + (maps.size() < 2 ? "This mode has no choice of map."
                        : "Unknown map. The maps of this mode: " + String.join(", ", maps) + " (or random)."));
                return true;
            }
        }
        lobby.queues().join(player, mode, map);
        return true;
    }

    private boolean duel(Player player, String[] args) {
        if (args.length == 2 && (args[0].equalsIgnoreCase("accept") || args[0].equalsIgnoreCase("accepter"))) {
            // a party duel of that leader's party first, else a duel of that player
            if (!lobby.partyDuels().accept(player, args[1])) {
                lobby.duels().accept(player, args[1]);
            }
            return true;
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("deny") || args[0].equalsIgnoreCase("refuser"))) {
            if (!lobby.partyDuels().refuse(player, args[1])) {
                lobby.duels().refuse(player, args[1]);
            }
            return true;
        }
        if (args.length == 0 && lobby.parties().book().together(player.getUniqueId()) != null) {
            // in a party of two or more: the other parties of the server (the owner's ask of 25/11)
            lobby.partyDuels().open(player);
            return true;
        }
        if (args.length == 0 || args.length > 2) {
            return false;
        }
        Player target = org.bukkit.Bukkit.getPlayerExact(args[0]);
        if (!lobby.duels().canChallenge(player, target)) {
            return true;
        }
        if (args.length == 1) {
            lobby.menu().openDuel(player, target);
            return true;
        }
        GameMode mode = lobby.mode(args[1].toLowerCase(java.util.Locale.ROOT));
        if (mode == null) {
            player.sendMessage(ChatColor.RED + "Unknown mode.");
            return true;
        }
        lobby.duels().challenge(player, target, mode);
        return true;
    }

    /** /hypixel import [name]: copies a Bed Wars shop from Hypixel. /hypixel shop: shows it. */
    private boolean hypixel(Player player, String[] args) {
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        if (sub.equals("import") && args.length <= 2) {
            lobby.hypixel().importFor(player, args.length == 2 ? args[1] : null);
            return true;
        }
        if (sub.equals("shop") && args.length == 1) {
            HypixelProfile profile = lobby.hypixel().get(player.getUniqueId());
            if (profile == null) {
                player.sendMessage(ChatColor.GRAY + "You have not imported a Hypixel shop yet: /hypixel import, or"
                        + " /hypixel import <name> for another account.");
            } else {
                HypixelMenu.open(player, profile);
            }
            return true;
        }
        return false;
    }

    private boolean admin(Player player, String[] args) {
        if (!player.hasPermission("rago.lobby.admin")) {
            player.sendMessage(LobbyListener.noPermission());
            return true;
        }
        String sub = args.length == 0 ? "" : args[0].toLowerCase(java.util.Locale.ROOT);
        if (sub.equals("point")) {
            return point(player, args);
        }
        if (args.length != 1) {
            return false;
        }
        switch (sub) {
            case "points":
                listPoints(player);
                return true;
            case "setspawn":
                lobby.setSpawn(player);
                return true;
            case "build":
                lobby.toggleBuild(player);
                return true;
            default:
                return false;
        }
    }

    private boolean point(Player player, String[] args) {
        if (args.length == 2) {
            lobby.setPoint(player, args[1].toLowerCase(java.util.Locale.ROOT));
            return true;
        }
        if (args.length == 3 && (args[1].equalsIgnoreCase("remove") || args[1].equalsIgnoreCase("retirer"))) {
            lobby.removePoint(player, args[2].toLowerCase(java.util.Locale.ROOT));
            return true;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("tp")) {
            lobby.goToPoint(player, args[2].toLowerCase(java.util.Locale.ROOT));
            return true;
        }
        player.sendMessage(ChatColor.RED + "/lobby point <name>, /lobby point remove <name>, /lobby point tp <name>");
        return true;
    }

    private void listPoints(Player player) {
        java.util.Map<String, SpawnPoint> all = lobby.points().all();
        if (all.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "No point yet. /lobby point <name> places one where you stand.");
            return;
        }
        player.sendMessage(ChatColor.AQUA + "Lobby points:");
        for (java.util.Map.Entry<String, SpawnPoint> entry : all.entrySet()) {
            SpawnPoint p = entry.getValue();
            LobbyNpc npc = lobby.settings().npc(entry.getKey());
            LobbyText text = lobby.settings().text(entry.getKey());
            player.sendMessage(ChatColor.GRAY + " " + entry.getKey() + ": " + (int) Math.floor(p.x()) + " "
                    + (int) Math.floor(p.y()) + " " + (int) Math.floor(p.z())
                    + (npc != null ? ChatColor.GREEN + " → " + npc.name()
                            : text != null ? ChatColor.GREEN + " → a text of " + text.lines.size() + " lines"
                            : ChatColor.DARK_GRAY + " (no NPC)"));
        }
        List<String> missing = new ArrayList<>();
        for (LobbyNpc npc : lobby.settings().npcs()) {
            if (!all.containsKey(npc.point())) {
                missing.add(npc.point());
            }
        }
        for (LobbyText text : lobby.settings().texts()) {
            if (!all.containsKey(text.point)) {
                missing.add(text.point);
            }
        }
        if (!missing.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "NPCs and texts without a point (/lobby point <name>): " + String.join(", ", missing));
        }
    }

    private void listModes(CommandSender sender) {
        sender.sendMessage(ChatColor.AQUA + "Lobby modes:");
        for (GameMode mode : lobby.settings().catalog().all()) {
            boolean playable = lobby.queues().isPlayable(mode.id());
            sender.sendMessage(ChatColor.GRAY + " " + mode.id() + ": " + mode.name() + ChatColor.GRAY + " (" + mode.format()
                    + (mode.ranked() ? ", ranked" : "") + ") "
                    + (playable ? ChatColor.GREEN + "open, " + lobby.queues().waiting(mode.id()) + " in queue"
                            : ChatColor.DARK_GRAY + "coming soon"));
        }
    }

    /**
     * /forcestart [mode], for the admins (rago.admin, as plugin.yml asks): the queue they wait in, or
     * the game that waits for its players, starts now with the players there ({@link QueueController#forceStart}).
     */
    private boolean forceStart(Player player, String[] args) {
        if (args.length > 1) {
            return false;
        }
        GameMode mode = null;
        if (args.length == 1) {
            mode = lobby.mode(args[0].toLowerCase(java.util.Locale.ROOT));
            if (mode == null) {
                player.sendMessage(ChatColor.RED + "Unknown mode. The modes: " + modeIds());
                return true;
            }
        }
        lobby.queues().forceStart(player, mode);
        return true;
    }

    private String modeIds() {
        List<String> ids = new ArrayList<>();
        for (GameMode mode : lobby.settings().catalog().all()) {
            ids.add(mode.id());
        }
        return String.join(", ", ids);
    }

    private static boolean isAnswer(String word) {
        return Arrays.asList("accept", "deny", "accepter", "refuser").contains(word.toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (command.getName().equals("party")) {
            if (args.length == 1) {
                options.addAll(Parties.subcommands());
            }
            if (args.length == 1 || (args.length == 2 && !args[0].equalsIgnoreCase("leave") && !args[0].equalsIgnoreCase("list")
                    && !args[0].equalsIgnoreCase("disband") && !args[0].equalsIgnoreCase("warp") && !args[0].equalsIgnoreCase("chat"))) {
                for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
                    options.add(online.getName());
                }
            }
            return startingWith(options, args[args.length - 1]);
        }
        if (command.getName().equals("chat") && args.length == 1) {
            return startingWith(Arrays.asList("party", "clan", "all"), args[0]);
        }
        if (command.getName().equals("clan")) {
            if (args.length == 1) {
                return startingWith(Clans.subcommands(), args[0]);
            }
            if (args.length == 2 && Arrays.asList("invite", "kick", "promote", "demote", "transfer", "info")
                    .contains(args[0].toLowerCase(java.util.Locale.ROOT))) {
                for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
                    if (!(sender instanceof Player) || lobby.canSee((Player) sender, online)) {
                        options.add(online.getName());
                    }
                }
                return startingWith(options, args[1]);
            }
            return Collections.emptyList();
        }
        if (command.getName().equals("replay") && args.length == 1) {
            return startingWith(Collections.singletonList("leave"), args[0]);
        }
        if (command.getName().equals("duel")) {
            if (args.length == 1) {
                options.add("accept");
                options.add("deny");
                for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
                    options.add(online.getName());
                }
            } else if (args.length == 2 && !isAnswer(args[0])) {
                for (ModeDisplay display : lobby.duels().duelModes()) {
                    options.add(display.mode().id());
                }
            }
            List<String> matching = new ArrayList<>();
            String typed = args[args.length - 1].toLowerCase(java.util.Locale.ROOT);
            for (String option : options) {
                if (option.toLowerCase(java.util.Locale.ROOT).startsWith(typed)) {
                    matching.add(option);
                }
            }
            return matching;
        }
        if (command.getName().equals("queue") && args.length == 2) {
            GameMode mode = lobby.mode(args[0].toLowerCase(java.util.Locale.ROOT));
            List<String> maps = mode == null ? Collections.<String>emptyList() : lobby.queues().mapsOf(mode);
            List<String> matching = new ArrayList<>();
            if (args[0].equalsIgnoreCase("leave") && sender instanceof Player) {
                // /queue leave <mode>: the queues the player waits in
                for (GameMode waiting : lobby.queues().queuesOf((Player) sender)) {
                    options.add(waiting.id());
                }
            } else if (maps.size() >= 2) {
                options.add("random");
                options.addAll(maps);
            }
            for (String option : options) {
                if (option.toLowerCase(java.util.Locale.ROOT).startsWith(args[1].toLowerCase(java.util.Locale.ROOT))) {
                    matching.add(option);
                }
            }
            return matching;
        }
        if (args.length != 1) {
            return Collections.emptyList();
        }
        if (command.getName().equals("hypixel")) {
            options.add("import");
            options.add("shop");
        } else if (command.getName().equals("play")) {
            options.addAll(LobbyWelcome.ids(lobby.settings().categories()));
        } else if (command.getName().equals("queue") || command.getName().equals("forcestart")) {
            if (command.getName().equals("queue")) {
                options.add("leave");
            }
            for (GameMode mode : lobby.settings().catalog().all()) {
                options.add(mode.id());
            }
        } else if (command.getName().equals("lobby") && sender.hasPermission("rago.lobby.admin")) {
            options.addAll(ADMIN);
        }
        List<String> matching = new ArrayList<>();
        for (String option : options) {
            if (option.startsWith(args[0].toLowerCase(java.util.Locale.ROOT))) {
                matching.add(option);
            }
        }
        return matching;
    }

    private static List<String> startingWith(List<String> options, String typed) {
        List<String> matching = new ArrayList<>();
        String lower = typed.toLowerCase(java.util.Locale.ROOT);
        for (String option : options) {
            if (option.toLowerCase(java.util.Locale.ROOT).startsWith(lower)) {
                matching.add(option);
            }
        }
        return matching;
    }
}
