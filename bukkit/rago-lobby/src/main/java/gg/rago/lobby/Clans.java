package gg.rago.lobby;

import java.io.File;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

/**
 * The commands of the clans ({@link ClanBook}): /clan (also /guild and /g, as on Hypixel), the clan
 * chat (/gc, /clan chat, /chat clan), the tag after the names in the chat and the tab list (none
 * under a nick: it would tell who plays), the clanmates told when one joins or leaves the server,
 * and clans.yml written at each change. Main thread, but the chat channel, read by the chat.
 */
final class Clans implements Listener {

    static final ChatColor COLOUR = ChatColor.DARK_GREEN;
    static final String PREFIX = COLOUR + "Clan > ";
    static final String LINE = COLOUR.toString() + ChatColor.STRIKETHROUGH + "-----------------------------------------------------";
    private static final List<String> SUBCOMMANDS = Arrays.asList("create", "invite", "accept", "deny", "leave", "kick", "promote",
            "demote", "transfer", "rename", "tag", "disband", "info", "list", "chat", "help");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** The clans of /clan list. */
    static final int LISTED = 10;

    private final RagoLobby lobby;
    private final StatsService stats;
    private final ClanBook book;
    private final File file;
    private final StatsService.Writer writer;
    /** The players whose chat goes to their clan (/chat clan). */
    private final Set<UUID> channel = ConcurrentHashMap.newKeySet();

    Clans(RagoLobby lobby, StatsService stats, ClanBook book, File file, StatsService.Writer writer) {
        this.lobby = lobby;
        this.stats = stats;
        this.book = book;
        this.file = file;
        this.writer = writer;
    }

    ClanBook book() {
        return book;
    }

    static List<String> subcommands() {
        return SUBCOMMANDS;
    }

    private void save() {
        writer.write(file, book.toYaml());
    }

    /** " §7[RAGO]": the tag after the player's name, "" for none or under a nick. */
    String shownTag(UUID player) {
        ClanBook.Clan clan = book.of(player);
        return clan == null || lobby.profiles().names().nick(player) != null ? "" : " " + tag(clan);
    }

    /** "§7[RAGO]". */
    static String tag(ClanBook.Clan clan) {
        return ChatColor.GRAY + "[" + clan.tag() + "]";
    }

    /** "§7[RAGO] §2Rago Warriors". */
    static String title(ClanBook.Clan clan) {
        return tag(clan) + " " + COLOUR + clan.name();
    }

    // --- Commands -------------------------------------------------------------------------------

    /** /clan, /guild, /g. */
    boolean command(Player player, String[] args) {
        if (RagoBots.isBot(player)) {
            return true;
        }
        if (args.length == 0) {
            ClanBook.Clan mine = book.of(player.getUniqueId());
            if (mine == null) {
                help(player);
            } else {
                info(player, mine);
                player.sendMessage(ChatColor.GRAY + "Every clan command: " + Brand.ACCENT + "/clan help");
            }
            return true;
        }
        String rest = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "create":
                create(player, args);
                return true;
            case "invite":
                if (args.length != 2) {
                    boxed(player, ChatColor.RED + "Usage: /clan invite <player>");
                } else {
                    invite(player, args[1]);
                }
                return true;
            case "accept":
            case "join":
                answer(player, rest, true);
                return true;
            case "deny":
                answer(player, rest, false);
                return true;
            case "leave":
                leave(player);
                return true;
            case "kick":
            case "promote":
            case "demote":
            case "transfer":
                if (args.length != 2) {
                    boxed(player, ChatColor.RED + "Usage: /clan " + args[0].toLowerCase(Locale.ROOT) + " <player>");
                } else {
                    member(player, args[0].toLowerCase(Locale.ROOT), args[1]);
                }
                return true;
            case "rename":
                rename(player, rest);
                return true;
            case "tag":
                retag(player, rest);
                return true;
            case "disband":
                disband(player, rest.equalsIgnoreCase("confirm"));
                return true;
            case "forcedisband":
                if (player.hasPermission("rago.staff")) {
                    forceDisband(player, rest);
                    return true;
                }
                help(player);
                return true;
            case "info":
                info(player, rest);
                return true;
            case "list":
            case "top":
                list(player);
                return true;
            case "chat":
                chat(player, rest);
                return true;
            default:
                help(player);
                return true;
        }
    }

    private void help(Player player) {
        player.sendMessage(LINE);
        player.sendMessage(ChatColor.GREEN + "Clan Commands:");
        help(player, "/clan create <name> <tag>", "Creates a clan (tag: 2 to 4 letters)");
        help(player, "/clan invite <player>", "Invites a player (leader, officers)");
        help(player, "/clan accept <clan>", "Joins a clan that invited you");
        help(player, "/clan deny <clan>", "Turns an invite down");
        help(player, "/clan info [clan|player]", "Shows a clan and its members");
        help(player, "/clan list", "The clans with the most wins");
        help(player, "/clan leave", "Leaves your clan");
        help(player, "/clan kick <player>", "Kicks a member (leader, officers)");
        help(player, "/clan promote|demote <player>", "Makes a member an officer, or not (leader)");
        help(player, "/clan transfer <player>", "Gives the clan to a member (leader)");
        help(player, "/clan rename <name>, /clan tag <tag>", "Changes the name or the tag (leader)");
        help(player, "/clan disband", "Disbands the clan (leader)");
        help(player, "/gc <message>", "Sends a message to your clan");
        help(player, "/chat clan", "Sends your chat to your clan (/chat all to stop)");
        player.sendMessage(LINE);
    }

    private static void help(Player player, String command, String what) {
        player.sendMessage(Brand.ACCENT + command + ChatColor.DARK_GRAY + " - " + ChatColor.AQUA + what);
    }

    static void boxed(Player player, String... lines) {
        player.sendMessage(LINE);
        for (String line : lines) {
            player.sendMessage(line);
        }
        player.sendMessage(LINE);
    }

    /** /clan create <name...> <tag>: the last word is the tag, the words before it the name. */
    private void create(Player player, String[] args) {
        if (args.length < 3) {
            boxed(player, ChatColor.RED + "Usage: /clan create <name> <tag>", ChatColor.GRAY + "The name: " + ClanBook.NAME_MIN + " to "
                    + ClanBook.NAME_MAX + " letters and digits; the tag: " + ClanBook.TAG_MIN + " to " + ClanBook.TAG_MAX
                    + " letters and digits. Example: " + Brand.ACCENT + "/clan create Sky Kings SKY");
            return;
        }
        String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length - 1));
        String tag = args[args.length - 1];
        ClanBook.Result result = book.create(player.getUniqueId(), name, tag, System.currentTimeMillis());
        if (result != ClanBook.Result.DONE) {
            boxed(player, why(result, null));
            return;
        }
        save();
        ClanBook.Clan clan = book.of(player.getUniqueId());
        boxed(player, ChatColor.GREEN + "You created the clan " + title(clan) + ChatColor.GREEN + "!", ChatColor.GRAY
                + "Its tag shows after your name. Invite players: " + Brand.ACCENT + "/clan invite <player>");
    }

    private void invite(Player player, String name) {
        ClanBook.Clan mine = book.of(player.getUniqueId());
        if (mine == null || mine.role(player.getUniqueId()) == ClanBook.Role.MEMBER) {
            boxed(player, why(mine == null ? ClanBook.Result.NOT_IN_CLAN : ClanBook.Result.NOT_ALLOWED, null));
            return;
        }
        Player target = Bukkit.getPlayerExact(name);
        if (target == null || RagoBots.isBot(target) || !lobby.canSee(player, target)) {
            boxed(player, ChatColor.RED + "Couldn't find a player with that name!");
            return;
        }
        // their setting asked only when the invite would go
        if (!target.equals(player) && book.of(target.getUniqueId()) == null && !accepts(player, target)) {
            return;
        }
        ClanBook.Result result = book.invite(player.getUniqueId(), target.getUniqueId(), System.currentTimeMillis());
        if (result != ClanBook.Result.DONE) {
            boxed(player, why(result, name(target)));
            return;
        }
        ClanBook.Clan clan = book.of(player.getUniqueId());
        tell(clan, PREFIX + name(player) + ChatColor.YELLOW + " invited " + name(target) + ChatColor.YELLOW + " to the clan! They have "
                + Brand.VALUE + ClanBook.INVITE_MINUTES + ChatColor.YELLOW + " minutes to accept.");
        target.sendMessage(LINE);
        target.sendMessage(name(player) + ChatColor.YELLOW + " invited you to join the clan " + title(clan) + ChatColor.YELLOW + "!");
        new ChatLine().text("You have " + ClanBook.INVITE_MINUTES + " minutes to accept. ", "yellow")
                .button("[ACCEPT]", "green", "/clan accept " + clan.name(), "Join " + clan.name())
                .text(" ", "gray")
                .button("[DENY]", "red", "/clan deny " + clan.name(), "Turn the invite down")
                .send(target);
        target.sendMessage(LINE);
    }

    /** The target accepts clan invites from anyone, or the inviter is a friend or the staff (the party invites setting). */
    private boolean accepts(Player from, Player to) {
        PlayerStats profile = stats.book().get(to.getUniqueId());
        if (profile == null || profile.partyInvites() || lobby.social().friends(to.getUniqueId(), from.getUniqueId())
                || from.hasPermission("rago.staff")) {
            return true;
        }
        boxed(from, ChatColor.RED + "You cannot invite that player to your clan: they only accept invites from friends.");
        return false;
    }

    /** /clan accept and /clan deny [clan]: without a name, the only clan that invited the player. */
    private void answer(Player player, String name, boolean accept) {
        long now = System.currentTimeMillis();
        List<ClanBook.Clan> open = book.invitesOf(player.getUniqueId(), now);
        ClanBook.Clan clan = name.isEmpty() ? (open.size() == 1 ? open.get(0) : null) : book.find(name);
        if (clan == null && name.isEmpty()) {
            boxed(player, open.isEmpty() ? ChatColor.RED + "No clan invited you." : ChatColor.RED + "Usage: /clan "
                    + (accept ? "accept" : "deny") + " <clan>");
            return;
        }
        ClanBook.Result result = accept ? book.accept(player.getUniqueId(), clan, now) : book.deny(player.getUniqueId(), clan, now);
        if (result != ClanBook.Result.DONE) {
            boxed(player, why(result, null));
            return;
        }
        if (!accept) {
            boxed(player, ChatColor.YELLOW + "You turned down the invite of " + title(clan) + ChatColor.YELLOW + ".");
            return;
        }
        save();
        tell(clan, PREFIX + name(player) + ChatColor.YELLOW + " joined the clan!");
        player.sendMessage(ChatColor.GRAY + "Talk to your clan: " + Brand.ACCENT + "/gc <message>" + ChatColor.GRAY + ", or "
                + Brand.ACCENT + "/chat clan");
    }

    private void leave(Player player) {
        ClanBook.Clan clan = book.of(player.getUniqueId());
        ClanBook.Result result = book.leave(player.getUniqueId());
        if (result != ClanBook.Result.DONE && result != ClanBook.Result.DISBANDED) {
            boxed(player, why(result, null));
            return;
        }
        save();
        channel.remove(player.getUniqueId());
        boxed(player, ChatColor.YELLOW + "You left " + title(clan) + ChatColor.YELLOW + (result == ClanBook.Result.DISBANDED
                ? ": you were its last member, it is disbanded." : "."));
        tell(clan, PREFIX + name(player) + ChatColor.YELLOW + " left the clan.");
    }

    /** /clan kick, promote, demote or transfer <player>: a member of the player's clan, by name. */
    private void member(Player player, String action, String name) {
        ClanBook.Clan clan = book.of(player.getUniqueId());
        if (clan == null) {
            boxed(player, why(ClanBook.Result.NOT_IN_CLAN, null));
            return;
        }
        UUID target = memberNamed(clan, name);
        if (target == null) {
            boxed(player, ChatColor.RED + name + " is not in your clan.");
            return;
        }
        ClanBook.Result result;
        switch (action) {
            case "kick":
                result = book.kick(player.getUniqueId(), target);
                break;
            case "promote":
                result = book.promote(player.getUniqueId(), target);
                break;
            case "demote":
                result = book.demote(player.getUniqueId(), target);
                break;
            default:
                result = book.transfer(player.getUniqueId(), target);
                break;
        }
        String named = nameOf(target);
        if (result == ClanBook.Result.UNCHANGED) {
            boxed(player, ChatColor.RED + ChatColor.stripColor(named) + (action.equals("promote") ? " is already an officer."
                    : " is not an officer."));
            return;
        }
        if (result != ClanBook.Result.DONE) {
            boxed(player, why(result, named));
            return;
        }
        save();
        switch (action) {
            case "kick":
                channel.remove(target);
                tell(clan, PREFIX + named + ChatColor.YELLOW + " was kicked from the clan by " + name(player) + ChatColor.YELLOW + ".");
                Player kicked = Bukkit.getPlayer(target);
                if (kicked != null) {
                    boxed(kicked, ChatColor.RED + "You were kicked from " + title(clan) + ChatColor.RED + " by " + name(player)
                            + ChatColor.RED + ".");
                }
                break;
            case "promote":
                tell(clan, PREFIX + named + ChatColor.YELLOW + " is now an " + ChatColor.GOLD + "officer" + ChatColor.YELLOW
                        + ": they invite and kick members.");
                break;
            case "demote":
                tell(clan, PREFIX + named + ChatColor.YELLOW + " is now a member.");
                break;
            default:
                tell(clan, PREFIX + name(player) + ChatColor.YELLOW + " gave the clan to " + named + ChatColor.YELLOW + ", the new "
                        + ChatColor.GOLD + "leader" + ChatColor.YELLOW + ".");
                break;
        }
    }

    /** The member of the clan with this name (as they are online, or as the stats know them), or null. */
    private UUID memberNamed(ClanBook.Clan clan, String name) {
        for (UUID member : clan.members()) {
            Player online = Bukkit.getPlayer(member);
            PlayerStats profile = stats.book().get(member);
            String known = online != null ? online.getName() : profile != null ? profile.name() : null;
            if (known != null && known.equalsIgnoreCase(name)) {
                return member;
            }
        }
        return null;
    }

    private void rename(Player player, String name) {
        if (name.isEmpty()) {
            boxed(player, ChatColor.RED + "Usage: /clan rename <name>");
            return;
        }
        ClanBook.Result result = book.rename(player.getUniqueId(), name);
        if (result != ClanBook.Result.DONE) {
            boxed(player, why(result, null));
            return;
        }
        save();
        ClanBook.Clan clan = book.of(player.getUniqueId());
        tell(clan, PREFIX + ChatColor.YELLOW + "The clan is now " + title(clan) + ChatColor.YELLOW + ".");
    }

    private void retag(Player player, String tag) {
        if (tag.isEmpty() || tag.contains(" ")) {
            boxed(player, ChatColor.RED + "Usage: /clan tag <tag>");
            return;
        }
        ClanBook.Result result = book.retag(player.getUniqueId(), tag);
        if (result != ClanBook.Result.DONE) {
            boxed(player, why(result, null));
            return;
        }
        save();
        ClanBook.Clan clan = book.of(player.getUniqueId());
        tell(clan, PREFIX + ChatColor.YELLOW + "The clan is now " + title(clan) + ChatColor.YELLOW + ".");
    }

    private void disband(Player player, boolean confirmed) {
        ClanBook.Clan clan = book.of(player.getUniqueId());
        if (clan == null || clan.role(player.getUniqueId()) != ClanBook.Role.LEADER) {
            boxed(player, why(clan == null ? ClanBook.Result.NOT_IN_CLAN : ClanBook.Result.NOT_ALLOWED, null));
            return;
        }
        if (!confirmed) {
            player.sendMessage(LINE);
            player.sendMessage(ChatColor.RED + "Disband " + title(clan) + ChatColor.RED + " for good? Its " + clan.size()
                    + (clan.size() == 1 ? " member leaves it." : " members leave it."));
            new ChatLine().button("[DISBAND]", "red", "/clan disband confirm", "Disband the clan").send(player);
            player.sendMessage(LINE);
            return;
        }
        List<UUID> members = new ArrayList<>(clan.members());
        book.disband(player.getUniqueId());
        save();
        for (UUID member : members) {
            channel.remove(member);
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                online.sendMessage(PREFIX + ChatColor.RED + "The clan " + title(clan) + ChatColor.RED + " was disbanded by " + name(player)
                        + ChatColor.RED + ".");
            }
        }
    }

    /** /clan forcedisband <clan>: the staff disband a clan (a name that breaks the rules). */
    private void forceDisband(Player player, String name) {
        ClanBook.Clan clan = book.find(name);
        if (clan == null) {
            boxed(player, ChatColor.RED + "No clan has that name or tag.");
            return;
        }
        List<UUID> members = new ArrayList<>(clan.members());
        book.remove(clan);
        save();
        for (UUID member : members) {
            channel.remove(member);
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                online.sendMessage(PREFIX + ChatColor.RED + "The clan " + title(clan) + ChatColor.RED + " was disbanded by the staff.");
            }
        }
        player.sendMessage(ChatColor.GREEN + "Clan " + ChatColor.stripColor(title(clan)) + " disbanded.");
        lobby.getLogger().info(player.getName() + " disbanded the clan " + clan.name() + " [" + clan.tag() + "]");
    }

    /** /clan info [clan|player]: a clan by its name or tag, else the clan of a player. */
    private void info(Player player, String name) {
        if (name.isEmpty()) {
            ClanBook.Clan mine = book.of(player.getUniqueId());
            if (mine == null) {
                boxed(player, ChatColor.RED + "You are not in a clan. " + ChatColor.GRAY + "Every clan command: " + Brand.ACCENT
                        + "/clan help");
            } else {
                info(player, mine);
            }
            return;
        }
        ClanBook.Clan clan = book.find(name);
        if (clan == null) {
            Player online = Bukkit.getPlayerExact(name);
            PlayerStats profile = online != null && lobby.canSee(player, online) ? stats.book().get(online.getUniqueId())
                    : stats.book().byName(name);
            // a player under a nick is in no clan for the others
            boolean nicked = profile != null && lobby.profiles().names().nick(profile.id()) != null
                    && !profile.id().equals(player.getUniqueId());
            clan = profile == null || nicked ? null : book.of(profile.id());
            if (clan == null) {
                boxed(player, ChatColor.RED + (profile == null || nicked ? "No clan or player has that name." : name + " is in no clan."));
                return;
            }
        }
        info(player, clan);
    }

    private void info(Player player, ClanBook.Clan clan) {
        int online = 0;
        for (UUID member : clan.members()) {
            Player there = Bukkit.getPlayer(member);
            if (there != null && lobby.canSee(player, there)) {
                online++;
            }
        }
        player.sendMessage(LINE);
        player.sendMessage(tag(clan) + " " + COLOUR + ChatColor.BOLD + clan.name());
        player.sendMessage(ChatColor.GRAY + "Leader: " + names(player, Collections.singletonList(clan.leader())));
        List<UUID> officers = clan.members(ClanBook.Role.OFFICER);
        if (!officers.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "Officers: " + names(player, officers));
        }
        List<UUID> members = clan.members(ClanBook.Role.MEMBER);
        if (!members.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "Members: " + names(player, members));
        }
        player.sendMessage(ChatColor.WHITE.toString() + clan.size() + ChatColor.GRAY + "/" + ClanBook.MAX_MEMBERS + " members, "
                + ChatColor.GREEN + online + " online" + ChatColor.GRAY + ". Wins: " + Brand.ACCENT
                + String.format(Locale.US, "%,d", wins(clan)) + ChatColor.GRAY + (clan.created() > 0 ? ". Since "
                + DAY.format(Instant.ofEpochMilli(clan.created()).atZone(StatsPeriod.ZONE)) : "") + ".");
        player.sendMessage(LINE);
    }

    /** The names, those online in green, the others in grey. */
    private String names(Player viewer, List<UUID> players) {
        List<String> shown = new ArrayList<>();
        for (UUID id : players) {
            Player online = id == null ? null : Bukkit.getPlayer(id);
            boolean on = online != null && lobby.canSee(viewer, online);
            shown.add((on ? ChatColor.GREEN : ChatColor.GRAY) + ChatColor.stripColor(nameOf(id)));
        }
        return String.join(ChatColor.DARK_GRAY + ", ", shown);
    }

    /** The wins of the members, every mode, since they began. */
    int wins(ClanBook.Clan clan) {
        int total = 0;
        for (UUID member : clan.members()) {
            PlayerStats profile = stats.book().get(member);
            total += profile == null ? 0 : profile.wins(StatsPeriod.ALL, null, "", "");
        }
        return total;
    }

    /** The clans by the wins of their members, the most first; ties by name. */
    static List<ClanBook.Clan> ranked(java.util.Collection<ClanBook.Clan> clans, java.util.function.ToIntFunction<ClanBook.Clan> wins) {
        List<ClanBook.Clan> sorted = new ArrayList<>(clans);
        sorted.sort((a, b) -> wins.applyAsInt(a) != wins.applyAsInt(b) ? Integer.compare(wins.applyAsInt(b), wins.applyAsInt(a))
                : a.name().compareToIgnoreCase(b.name()));
        return sorted;
    }

    private void list(Player player) {
        java.util.Map<ClanBook.Clan, Integer> wins = new java.util.HashMap<>();
        for (ClanBook.Clan clan : book.all()) {
            wins.put(clan, wins(clan));
        }
        List<ClanBook.Clan> sorted = ranked(book.all(), wins::get);
        player.sendMessage(LINE);
        if (sorted.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "No clan yet. Create the first: " + Brand.ACCENT + "/clan create <name> <tag>");
        } else {
            player.sendMessage(ChatColor.GREEN + "Clans (" + sorted.size() + "), the most wins first:");
        }
        for (int i = 0; i < LISTED && i < sorted.size(); i++) {
            ClanBook.Clan clan = sorted.get(i);
            new ChatLine().text((i + 1) + ". ", "yellow")
                    .link("[" + clan.tag() + "] " + clan.name(), "dark_green", "/clan info " + clan.name(), "Click to see the clan")
                    .text(" - " + clan.size() + (clan.size() == 1 ? " member" : " members") + " - "
                            + String.format(Locale.US, "%,d", wins.get(clan)) + " wins", "gray")
                    .send(player);
        }
        player.sendMessage(LINE);
    }

    // --- Chat -----------------------------------------------------------------------------------

    /** /gc, /clan chat: a message to the whole clan. */
    void chat(Player player, String message) {
        ClanBook.Clan clan = book.of(player.getUniqueId());
        if (clan == null) {
            channel.remove(player.getUniqueId());
            boxed(player, ChatColor.RED + "You are not in a clan.");
            return;
        }
        if (message.trim().isEmpty()) {
            boxed(player, ChatColor.RED + "Usage: /gc <message>");
            return;
        }
        String muted = lobby.mutedFor(player);
        if (muted != null) {
            player.sendMessage(muted);
            return;
        }
        tell(clan, PREFIX + name(player) + ChatColor.WHITE + ": " + message);
        lobby.getLogger().info("[Clan " + clan.tag() + "] " + player.getName() + ": " + message);
    }

    /** /chat clan (c, guild, g): the player's chat goes to their clan, no longer to their party. */
    boolean channel(Player player, String[] args) {
        if (args.length != 1) {
            return false;
        }
        String wanted = args[0].toLowerCase(Locale.ROOT);
        if (wanted.equals("clan") || wanted.equals("c") || wanted.equals("guild") || wanted.equals("g")) {
            if (book.of(player.getUniqueId()) == null) {
                boxed(player, ChatColor.RED + "You must be in a clan to join the clan channel!");
                return true;
            }
            lobby.parties().leaveChannel(player.getUniqueId());
            channel.add(player.getUniqueId());
            player.sendMessage(ChatColor.GREEN + "You are now in the " + ChatColor.GOLD + "CLAN" + ChatColor.GREEN + " channel");
            return true;
        }
        // /chat party or all: the parties take the player out of the clan channel once it is done
        return false;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!channel.contains(player.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        String message = event.getMessage();
        Bukkit.getScheduler().runTask(lobby, () -> {
            if (player.isOnline()) {
                chat(player, message);
            }
        });
    }

    // --- Arrivals, leaves, time -----------------------------------------------------------------

    /** "Clan > Bob joined.": the clanmates online, when a player who can be seen joins or leaves. */
    void announce(Player player, boolean joined) {
        ClanBook.Clan clan = book.of(player.getUniqueId());
        if (clan == null || !lobby.canBeSeen(player)) {
            return;
        }
        String line = PREFIX + name(player) + ChatColor.YELLOW + (joined ? " joined." : " left.");
        for (UUID member : clan.members()) {
            Player other = Bukkit.getPlayer(member);
            if (other != null && !other.equals(player)) {
                other.sendMessage(line);
            }
        }
    }

    void forget(UUID player) {
        channel.remove(player);
    }

    /** Every second: the invites that ended are told. */
    void tick() {
        for (ClanBook.Invite ended : book.expire(System.currentTimeMillis())) {
            Player inviter = Bukkit.getPlayer(ended.from);
            if (inviter != null) {
                inviter.sendMessage(PREFIX + ChatColor.YELLOW + "The clan invite to " + nameOf(ended.to) + ChatColor.YELLOW + " has expired.");
            }
            Player invited = Bukkit.getPlayer(ended.to);
            if (invited != null) {
                invited.sendMessage(PREFIX + ChatColor.YELLOW + "The invite of " + title(ended.clan) + ChatColor.YELLOW + " has expired.");
            }
        }
    }

    // --- Words ----------------------------------------------------------------------------------

    /** Why a change could not be made; {@code named}: the other player, when there is one. */
    static String why(ClanBook.Result result, String named) {
        String other = named == null ? "That player" : ChatColor.stripColor(named);
        switch (result) {
            case NOT_IN_CLAN:
                return ChatColor.RED + "You are not in a clan. " + ChatColor.GRAY + "Create one: " + Brand.ACCENT + "/clan create <name> <tag>";
            case IN_A_CLAN:
                return named == null ? ChatColor.RED + "You are already in a clan: leave it first (/clan leave)."
                        : ChatColor.RED + other + " is already in a clan.";
            case NAME_INVALID:
                return ChatColor.RED + "A clan name has " + ClanBook.NAME_MIN + " to " + ClanBook.NAME_MAX
                        + " letters and digits, with single spaces between words.";
            case TAG_INVALID:
                return ChatColor.RED + "A clan tag has " + ClanBook.TAG_MIN + " to " + ClanBook.TAG_MAX + " letters and digits.";
            case NAME_TAKEN:
                return ChatColor.RED + "A clan already has that name.";
            case TAG_TAKEN:
                return ChatColor.RED + "A clan already has that tag.";
            case NOT_ALLOWED:
                return ChatColor.RED + "Your place in the clan does not allow it.";
            case NOT_MEMBER:
                return ChatColor.RED + other + " is not in your clan.";
            case ALREADY_MEMBER:
                return ChatColor.RED + other + " is already in your clan.";
            case SELF:
                return ChatColor.RED + "You cannot do that to yourself.";
            case FULL:
                return ChatColor.RED + "The clan is full (" + ClanBook.MAX_MEMBERS + " members).";
            case ALREADY_INVITED:
                return ChatColor.RED + other + " has already been invited to the clan.";
            case NO_INVITE:
                return ChatColor.RED + "That clan invite has expired or does not exist.";
            case LEADER_LEAVES:
                return ChatColor.RED + "You lead the clan: give it to a member first (/clan transfer <player>), or disband it (/clan disband).";
            default:
                return ChatColor.RED + "That did not work.";
        }
    }

    private void tell(ClanBook.Clan clan, String line) {
        for (UUID member : clan.members()) {
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                online.sendMessage(line);
            }
        }
    }

    private String name(Player player) {
        return lobby.profiles().displayName(player.getUniqueId(), player.getName());
    }

    /** A player by their UUID, online or as the stats know them. */
    private String nameOf(UUID player) {
        Player online = player == null ? null : Bukkit.getPlayer(player);
        if (online != null) {
            return name(online);
        }
        PlayerStats profile = player == null ? null : stats.book().get(player);
        return profile == null ? ChatColor.GRAY + "?" : lobby.profiles().displayName(player, profile.name());
    }
}
