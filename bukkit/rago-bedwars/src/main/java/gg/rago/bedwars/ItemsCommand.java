package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * /items: the new items ({@link GameItem}) given to oneself, to try them in any Bed Wars game, the
 * modes that do not hand them out too. {@code /items} lists them, {@code /items <id> [amount]} gives
 * one (or that many), {@code /items all} one of each. Only in a game: they work nowhere else. For the
 * staff (rago.bedwars.admin).
 */
final class ItemsCommand implements CommandExecutor, TabCompleter {

    /** The most of one item /items gives at once. */
    static final int MAX_AMOUNT = 64;

    private final RagoBedwars plugin;

    ItemsCommand(RagoBedwars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(MapCommands.PERMISSION)) {
            sender.sendMessage(ChatColor.RED + "You can't do that.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(ChatColor.GOLD + "The new items: " + ChatColor.WHITE + String.join(", ", GameItem.ids()));
            sender.sendMessage(ChatColor.GRAY + "/" + label + " <item|all> [amount]: given to you, in a Bed Wars game.");
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only a player gets items.");
            return true;
        }
        Player player = (Player) sender;
        BedwarsGame game = plugin.host().gameOf(player.getUniqueId());
        BedwarsGame.Gamer gamer = game == null ? null : game.gamer(player.getUniqueId());
        if (gamer == null) {
            player.sendMessage(ChatColor.RED + "Only in a Bed Wars game: the new items work nowhere else.");
            return true;
        }
        Integer amount = amount(args.length > 1 ? args[1] : null);
        if (amount == null) {
            player.sendMessage(ChatColor.RED + "The amount is a number from 1 to " + MAX_AMOUNT + ".");
            return true;
        }
        List<GameItem> given = new ArrayList<>();
        if ("all".equalsIgnoreCase(args[0])) {
            Collections.addAll(given, GameItem.values());
        } else {
            GameItem item = GameItem.byId(args[0]);
            if (item == null) {
                player.sendMessage(ChatColor.RED + "No item \"" + args[0] + "\". The new items: " + String.join(", ", GameItem.ids()));
                return true;
            }
            given.add(item);
        }
        for (GameItem item : given) {
            ItemStack stack = item.create(amount);
            // a Grapple Rod does not stack: that many rods
            int copies = item == GameItem.GRAPPLE_ROD ? amount : 1;
            for (int i = 0; i < copies; i++) {
                BedwarsGame.give(player, gamer, stack.clone(), ShopItem.Category.UTILITY);
            }
        }
        player.updateInventory();
        player.sendMessage(ChatColor.GREEN + "Given: " + names(given) + ChatColor.GREEN + (amount > 1 ? " x" + amount : "") + ".");
        return true;
    }

    /** The amount asked: 1 by default; null if it is not a number from 1 to {@link #MAX_AMOUNT}. */
    static Integer amount(String arg) {
        if (arg == null) {
            return 1;
        }
        try {
            int amount = Integer.parseInt(arg.trim());
            return amount >= 1 && amount <= MAX_AMOUNT ? amount : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String names(List<GameItem> items) {
        StringBuilder names = new StringBuilder();
        for (GameItem item : items) {
            if (names.length() > 0) {
                names.append(ChatColor.GRAY).append(", ");
            }
            names.append(item.displayName());
        }
        return names.toString();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> found = new ArrayList<>();
        if (args.length != 1 || !sender.hasPermission(MapCommands.PERMISSION)) {
            return found;
        }
        String start = args[0].toLowerCase(Locale.ROOT);
        List<String> all = new ArrayList<>(GameItem.ids());
        all.add("all");
        for (String id : all) {
            if (id.startsWith(start)) {
                found.add(id);
            }
        }
        return found;
    }
}
