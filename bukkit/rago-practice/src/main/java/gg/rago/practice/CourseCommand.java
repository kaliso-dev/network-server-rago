package gg.rago.practice;

import java.util.Arrays;
import java.util.Locale;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * /course, the courses of Course Maker ({@link CourseMaker}): the menu (in the training) or the
 * training itself; name the draft; play a course; vote on one (the [Like] and [Dislike] after a
 * finish); remove one (its maker, or the staff with rago.course.manage), after a confirmation.
 */
final class CourseCommand implements CommandExecutor {

    /** Removes any course (the staff). */
    static final String MANAGE = "rago.course.manage";

    private final RagoPractice plugin;
    private final PlayerCourses store;

    CourseCommand(RagoPractice plugin, PlayerCourses store) {
        this.plugin = plugin;
        this.store = store;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("remove")) {
            remove(sender, label, args);
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only a player can do that (the console: /" + label + " remove <number>).");
            return true;
        }
        Player player = (Player) sender;
        PracticeGames games = plugin.games();
        PracticeGame game = games == null ? null : games.gameOf(player.getUniqueId());
        CourseMaker maker = game instanceof CourseMaker ? (CourseMaker) game : null;
        switch (sub) {
            case "":
            case "menu":
                if (maker != null) {
                    maker.openMenu(player);
                } else {
                    player.performCommand("queue " + CourseMaker.MODE_ID);
                }
                return true;
            case "name":
                if (maker == null) {
                    player.sendMessage(ChatColor.RED + "Name your course in the editor of Course Maker: /" + label
                            + ", then the workbench.");
                } else if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "/" + label + " name <name>");
                } else {
                    maker.rename(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
                }
                return true;
            case "play":
                Integer id = id(args);
                if (id == null || store.get(id) == null) {
                    player.sendMessage(ChatColor.RED + "No such course: /" + label + " play <number> (the number after its name).");
                } else if (maker != null) {
                    maker.playCourse(player, id);
                } else {
                    store.want(player.getUniqueId(), id);
                    player.performCommand("queue " + CourseMaker.MODE_ID);
                }
                return true;
            case "vote":
                vote(player, maker, label, args);
                return true;
            default:
                player.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "Course Maker" + ChatColor.GRAY
                        + ": the courses of the players.");
                player.sendMessage(ChatColor.WHITE + "/" + label + ChatColor.GRAY + ": the courses (the menu, in the training).");
                player.sendMessage(ChatColor.WHITE + "/" + label + " name <name>" + ChatColor.GRAY + ": name your course, in the editor.");
                player.sendMessage(ChatColor.WHITE + "/" + label + " play <number>" + ChatColor.GRAY + ": play a course.");
                player.sendMessage(ChatColor.WHITE + "/" + label + " vote <number> like|dislike" + ChatColor.GRAY
                        + ": vote on a course you finished.");
                player.sendMessage(ChatColor.WHITE + "/" + label + " remove <number>" + ChatColor.GRAY + ": remove one of your courses.");
                return true;
        }
    }

    /** The number of a course, the second word; null if there is none. */
    private static Integer id(String[] args) {
        if (args.length < 2) {
            return null;
        }
        try {
            return Integer.parseInt(args[1].replace("#", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void vote(Player player, CourseMaker maker, String label, String[] args) {
        Integer id = id(args);
        String choice = args.length < 3 ? "" : args[2].toLowerCase(Locale.ROOT);
        if (id == null || !(choice.equals("like") || choice.equals("dislike"))) {
            player.sendMessage(ChatColor.RED + "/" + label + " vote <number> like|dislike");
            return;
        }
        boolean like = choice.equals("like");
        PlayerCourses.Entry entry = store.get(id);
        String name = entry == null ? "" : entry.name();
        switch (store.vote(id, player.getUniqueId(), like, CourseMaker.thisWeek())) {
            case DONE:
                player.sendMessage(ChatColor.GREEN + "Thanks! Your " + choice + " counts for " + ChatColor.WHITE + name + ChatColor.GREEN + ".");
                break;
            case CHANGED:
                player.sendMessage(ChatColor.GREEN + "Your vote on " + ChatColor.WHITE + name + ChatColor.GREEN + " is a " + choice + " now.");
                break;
            case SAME:
                player.sendMessage(ChatColor.GRAY + "You already gave " + name + " a " + choice + ".");
                break;
            case EXAMPLE:
                player.sendMessage(ChatColor.GRAY + "The courses of Rago take no votes: only the players' do.");
                break;
            case OWN:
                player.sendMessage(ChatColor.RED + "Not on your own course!");
                break;
            case NOT_FINISHED:
                player.sendMessage(ChatColor.RED + "Finish " + name + " first, then vote.");
                break;
            default:
                player.sendMessage(ChatColor.RED + "No such course.");
                return;
        }
        if (maker != null) {
            maker.sidebars();
        }
    }

    /** /course remove <number> [confirm]: its maker or the staff; the course is kept aside in courses.yml, not lost. */
    private void remove(CommandSender sender, String label, String[] args) {
        Integer id = id(args);
        PlayerCourses.Entry entry = id == null ? null : store.get(id);
        if (entry == null || entry.example()) {
            sender.sendMessage(ChatColor.RED + "No such course: /" + label + " remove <number> (the number after its name).");
            return;
        }
        boolean own = sender instanceof Player && ((Player) sender).getUniqueId().equals(entry.author);
        if (!own && !sender.hasPermission(MANAGE)) {
            sender.sendMessage(ChatColor.RED + "Only its maker (or the staff) can remove a course.");
            return;
        }
        if (args.length < 3 || !args[2].equalsIgnoreCase("confirm")) {
            String ask = ChatColor.YELLOW + "Remove " + ChatColor.WHITE + entry.name() + ChatColor.YELLOW + " (#" + entry.id
                    + "), its votes and its times? ";
            String confirm = "/" + label + " remove " + entry.id + " confirm";
            if (sender instanceof Player) {
                CourseMaker.tellraw((Player) sender, "[\"\",{\"text\":\"" + CourseMaker.escape(ask) + "\"},"
                        + CourseMaker.button(ChatColor.RED + "" + ChatColor.BOLD + "[Remove]", confirm, "Remove it for good") + "]");
            } else {
                sender.sendMessage(ask + "Type " + confirm);
            }
            return;
        }
        store.remove(id, sender.getName(), System.currentTimeMillis());
        sender.sendMessage(ChatColor.GREEN + "Course removed: " + ChatColor.WHITE + entry.name() + ChatColor.GREEN + ".");
    }
}
