package gg.rago.practice;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * /ascent, the towers of Ascent ({@link Ascent}): today's tower (its seed, its floors) and the
 * player's place on its board; the top of today's board; a practice seed for the next climbs (off
 * the boards); play.
 */
final class AscentCommand implements CommandExecutor {

    /** The lines of a top. */
    static final int TOP = 10;

    private final RagoPractice plugin;
    private final Random random = new Random();

    AscentCommand(RagoPractice plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        LocalDate today = LocalDate.now(DailyChallenge.PARIS);
        switch (sub) {
            case "":
            case "today":
            case "info":
                today(sender, today);
                return true;
            case "top":
                top(sender, today, args.length > 1 && args[1].toLowerCase(Locale.ROOT).startsWith("duo"));
                return true;
            case "seed":
                seed(sender, label, args);
                return true;
            case "play":
                if (sender instanceof Player) {
                    ((Player) sender).performCommand("queue " + AscentRun.SOLO);
                } else {
                    sender.sendMessage(ChatColor.RED + "Only a player can climb.");
                }
                return true;
            default:
                sender.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "Ascent" + ChatColor.GRAY + ": climb the "
                        + AscentTower.NAME + ", ten floors of Practice.");
                sender.sendMessage(ChatColor.WHITE + "/" + label + ChatColor.GRAY + ": today's tower and your place on its board.");
                sender.sendMessage(ChatColor.WHITE + "/" + label + " top [solo|duo]" + ChatColor.GRAY + ": today's board.");
                sender.sendMessage(ChatColor.WHITE + "/" + label + " seed <code|random|daily>" + ChatColor.GRAY
                        + ": climb another tower, off the boards.");
                sender.sendMessage(ChatColor.WHITE + "/" + label + " play" + ChatColor.GRAY + ": climb.");
                return true;
        }
    }

    /** Today's tower: its seed and floors, the player's best today and their rank. */
    private void today(CommandSender sender, LocalDate today) {
        AscentRun.Plan plan = AscentRun.daily(today);
        sender.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "Ascent" + ChatColor.GRAY + ": today's tower " + ChatColor.WHITE
                + AscentRun.code(plan.seed) + ChatColor.GRAY + " (" + today + ", the same for everyone)");
        for (AscentRun.Floor floor : plan.floors) {
            sender.sendMessage(ChatColor.GRAY + " " + floor.number + ". " + ChatColor.YELLOW + floor.kind.label + ChatColor.DARK_GRAY
                    + " (" + floor.detail() + ")");
        }
        if (!(sender instanceof Player)) {
            return;
        }
        UUID id = ((Player) sender).getUniqueId();
        RecordBook book = plugin.records().book();
        for (boolean duo : new boolean[] {false, true}) {
            String board = AscentRun.dailyBoard(today, duo);
            Long best = book.best(board, id);
            if (best != null) {
                sender.sendMessage(ChatColor.GRAY + (duo ? "Duo" : "Solo") + " today: " + ChatColor.GOLD + AscentRun.points(best)
                        + ChatColor.GRAY + ", #" + book.rank(board, id) + " of " + book.count(board));
            }
        }
        Integer practice = Ascent.PRACTICE_SEEDS.get(id);
        if (practice != null) {
            sender.sendMessage(ChatColor.YELLOW + "Your next climbs: practice seed " + AscentRun.code(practice)
                    + ChatColor.GRAY + " (off the boards; /ascent seed daily for today's tower).");
        } else {
            sender.sendMessage(ChatColor.GRAY + "/ascent play to climb it, /ascent top for today's board.");
        }
    }

    /** The top of today's board, and the best of all time. */
    private void top(CommandSender sender, LocalDate today, boolean duo) {
        RecordBook book = plugin.records().book();
        String board = AscentRun.dailyBoard(today, duo);
        List<RecordBook.Entry> ranked = book.ranked(board);
        sender.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "Ascent " + (duo ? "duo" : "solo") + ChatColor.GRAY + ", "
                + today + " (tower " + AscentRun.code(AscentRun.dailySeed(today)) + ")");
        if (ranked.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "Nobody on today's board yet: /ascent play.");
        }
        for (int i = 0; i < ranked.size() && i < TOP; i++) {
            RecordBook.Entry entry = ranked.get(i);
            sender.sendMessage(ChatColor.GRAY + "#" + (i + 1) + " " + ChatColor.WHITE + entry.name + ChatColor.GRAY + " - "
                    + ChatColor.GOLD + AscentRun.points(entry.value));
        }
        List<RecordBook.Entry> ever = book.ranked(AscentRun.board(duo));
        if (!ever.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "Best of all time: " + ChatColor.WHITE + ever.get(0).name + ChatColor.GRAY + " - "
                    + ChatColor.GOLD + AscentRun.points(ever.get(0).value));
        }
    }

    /** A practice seed for the next climbs of the player, off the boards; daily: today's tower again. */
    private void seed(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only a player climbs.");
            return;
        }
        UUID id = ((Player) sender).getUniqueId();
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "/" + label + " seed <code|random|daily>");
            return;
        }
        String what = args[1].toLowerCase(Locale.ROOT);
        if (what.equals("daily") || what.equals("today") || what.equals("off")) {
            Ascent.PRACTICE_SEEDS.remove(id);
            sender.sendMessage(ChatColor.GREEN + "Your next climbs: today's tower, on its board.");
            return;
        }
        int seed = what.equals("random") ? AscentRun.randomSeed(random) : AscentRun.parse(what);
        if (seed < 0) {
            sender.sendMessage(ChatColor.RED + "Not a seed: 5 letters or digits (K3J9Q).");
            return;
        }
        Ascent.PRACTICE_SEEDS.put(id, seed);
        sender.sendMessage(ChatColor.YELLOW + "Your next climbs: practice seed " + AscentRun.code(seed) + ChatColor.GRAY
                + " (off the boards). /" + label + " seed daily for today's tower.");
    }
}
