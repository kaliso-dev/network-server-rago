package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
 * /party (/p), /pc and /chat, as on Hypixel: invites that last a minute and are clicked to accept,
 * accept, leave, list, kick, transfer, disband, warp, the party chat. The messages sit between two
 * blue lines. Only the leader queues, for the whole party ({@link QueueController}). Main thread
 * only, but for the chat channel, which the chat reads from its own thread.
 */
final class Parties implements Listener {

    static final String LINE = Brand.SOCIAL.toString() + ChatColor.STRIKETHROUGH
            + "-----------------------------------------------------";
    private static final List<String> SUBCOMMANDS = Arrays.asList("invite", "accept", "leave", "list", "disband",
            "kick", "remove", "transfer", "promote", "warp", "chat");

    private final RagoLobby lobby;
    private final PartyBook book;
    private final LobbyState state;
    private final NetworkRanks ranks;
    private QueueController queues;
    /** RagoBot, who comes into a party at once (/p invite RagoBot); null: none. */
    private RagoBots bots;
    /** Whether a player may invite another (their settings): yes to everyone by default. */
    private java.util.function.BiPredicate<Player, Player> gate = (from, to) -> true;
    /** The players whose chat goes to their party (/chat party). Read by the chat thread. */
    private final Set<UUID> partyChannel = ConcurrentHashMap.newKeySet();
    /** The names of the members off the server who are still in their party (/party kick)... */
    private final Map<UUID, String> offlineNames = new HashMap<>();
    /** ...and as the chat showed them, with their level and rank (the messages). */
    private final Map<UUID, String> offlineShown = new HashMap<>();

    Parties(RagoLobby lobby, PartyBook book, LobbyState state, NetworkRanks ranks) {
        this.lobby = lobby;
        this.book = book;
        this.state = state;
        this.ranks = ranks;
    }

    void setQueues(QueueController queues) {
        this.queues = queues;
    }

    void setBots(RagoBots bots) {
        this.bots = bots;
    }

    /** Who may invite whom: the gate tells the inviter why not. */
    void setGate(java.util.function.BiPredicate<Player, Player> gate) {
        this.gate = gate;
    }

    PartyBook book() {
        return book;
    }

    // --- Commands -------------------------------------------------------------------------------

    /** /party and /p. */
    boolean command(Player player, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "invite":
                if (args.length < 2) {
                    boxed(player, ChatColor.RED + "Usage: /party invite <player>");
                } else {
                    for (int i = 1; i < args.length; i++) {
                        invite(player, args[i]);
                    }
                }
                return true;
            case "accept":
                if (args.length != 2) {
                    boxed(player, ChatColor.RED + "Usage: /party accept <player>");
                } else {
                    accept(player, args[1]);
                }
                return true;
            case "leave":
                leave(player);
                return true;
            case "list":
                list(player);
                return true;
            case "disband":
                disband(player);
                return true;
            case "kick":
            case "remove":
                if (args.length != 2) {
                    boxed(player, ChatColor.RED + "Usage: /party kick <player>");
                } else {
                    kick(player, args[1]);
                }
                return true;
            case "transfer":
            case "promote":
                if (args.length != 2) {
                    boxed(player, ChatColor.RED + "Usage: /party transfer <player>");
                } else {
                    transfer(player, args[1]);
                }
                return true;
            case "warp":
                warp(player);
                return true;
            case "chat":
                chat(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
                return true;
            default:
                // /p <player> [player...]: the Hypixel shortcut for an invite.
                for (String name : args) {
                    invite(player, name);
                }
                return true;
        }
    }

    /** /chat party, /chat all: where the player's chat goes. */
    boolean channel(Player player, String[] args) {
        if (args.length != 1) {
            return false;
        }
        String channel = args[0].toLowerCase(Locale.ROOT);
        if (channel.equals("p") || channel.equals("party")) {
            if (book.together(player.getUniqueId()) == null) {
                boxed(player, ChatColor.RED + "You must be in a party to join the party channel!");
                return true;
            }
            partyChannel.add(player.getUniqueId());
            leaveClanChannel(player);
            player.sendMessage(ChatColor.GREEN + "You are now in the " + ChatColor.GOLD + "PARTY" + ChatColor.GREEN + " channel");
            return true;
        }
        if (channel.equals("a") || channel.equals("all")) {
            partyChannel.remove(player.getUniqueId());
            leaveClanChannel(player);
            player.sendMessage(ChatColor.GREEN + "You are now in the " + ChatColor.GOLD + "ALL" + ChatColor.GREEN + " channel");
            return true;
        }
        return false;
    }

    private void leaveClanChannel(Player player) {
        if (lobby.clans() != null) {
            lobby.clans().forget(player.getUniqueId());
        }
    }

    /** /chat clan: the player's chat goes to their clan, no longer to their party. */
    void leaveChannel(UUID player) {
        partyChannel.remove(player);
    }

    private void help(Player player) {
        player.sendMessage(LINE);
        player.sendMessage(ChatColor.GREEN + "Party Commands:");
        help(player, "/party invite <player>", "Invites the player to your party");
        help(player, "/party accept <player>", "Accepts a party invite");
        help(player, "/party leave", "Leaves the current party");
        help(player, "/party list", "Lists the members of your party");
        help(player, "/party kick <player>", "Removes the player from your party");
        help(player, "/party transfer <player>", "Transfers the party to another player");
        help(player, "/party warp", "Brings your party members to you");
        help(player, "/party disband", "Disbands the party");
        help(player, "/pc <message>", "Sends a chat message to the entire party");
        help(player, "/chat <party|all>", "Sends your chat to the party, or to everyone");
        player.sendMessage(LINE);
    }

    private static void help(Player player, String command, String what) {
        player.sendMessage(Brand.ACCENT + command + ChatColor.DARK_GRAY + " - " + ChatColor.AQUA + what);
    }

    private void invite(Player player, String name) {
        if (bots != null && bots.enabled() && name.equalsIgnoreCase(BotSettings.NAME)) {
            inviteBot(player);
            return;
        }
        Player target = Bukkit.getPlayerExact(name);
        if (target == null || !lobby.canSee(player, target)) {
            boxed(player, ChatColor.RED + "Couldn't find a player with that name!");
            return;
        }
        if (!target.equals(player) && !gate.test(player, target)) {
            return;
        }
        PartyBook.Invite result = book.invite(player.getUniqueId(), target.getUniqueId(), System.currentTimeMillis());
        switch (result) {
            case SELF:
                boxed(player, ChatColor.RED + "You cannot party yourself!");
                return;
            case NOT_LEADER:
                boxed(player, ChatColor.RED + "You are not the party leader!");
                return;
            case ALREADY_MEMBER:
                boxed(player, name(target) + ChatColor.RED + " is already in the party.");
                return;
            case ALREADY_INVITED:
                boxed(player, ChatColor.RED + name(target) + ChatColor.RED + " has already been invited to the party.");
                return;
            case FULL:
                boxed(player, ChatColor.RED + "The party is full (" + PartyBook.MAX_SIZE + " players).");
                return;
            default:
                break;
        }
        PartyBook.Party party = book.of(player.getUniqueId());
        tellParty(party, name(player) + ChatColor.YELLOW + " invited " + name(target) + ChatColor.YELLOW
                + " to the party! They have " + Brand.VALUE + "60" + ChatColor.YELLOW + " seconds to accept.");
        target.sendMessage(LINE);
        target.sendMessage(name(player) + ChatColor.YELLOW + " has invited you to join their party!");
        // Clickable through the vanilla /tellraw, as the duel buttons: names are letters, digits and _.
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + target.getName() + " " + joinButton(player.getName()));
        target.sendMessage(LINE);
    }

    /**
     * /p invite RagoBot: it joins the party at once, as a member (a RagoBot of its own for each
     * party), next to the leader. One per party.
     */
    private void inviteBot(Player player) {
        if (RagoBots.isBot(player)) {
            return;
        }
        PartyBook.Party party = book.of(player.getUniqueId());
        if (party != null && !party.isLeader(player.getUniqueId())) {
            boxed(player, ChatColor.RED + "You are not the party leader!");
            return;
        }
        if (RagoBots.botOf(party) != null) {
            boxed(player, ChatColor.GRAY + BotSettings.NAME + ChatColor.RED + " is already in the party.");
            return;
        }
        if (party != null && party.size() >= PartyBook.MAX_SIZE) {
            boxed(player, ChatColor.RED + "The party is full (" + PartyBook.MAX_SIZE + " players).");
            return;
        }
        Player bot = bots.join(player);
        if (bot == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (book.invite(player.getUniqueId(), bot.getUniqueId(), now) != PartyBook.Invite.SENT
                || book.accept(bot.getUniqueId(), player.getUniqueId(), now) != PartyBook.Accept.JOINED) {
            // the party changed while it joined: without a party, it leaves the server the next second
            boxed(player, ChatColor.RED + BotSettings.NAME + " could not join your party: try again.");
            return;
        }
        PartyBook.Party joined = book.of(player.getUniqueId());
        changed(joined.members());
        tellParty(joined, name(bot) + ChatColor.YELLOW + " joined the party.");
        BotSettings settings = bots.settings();
        boxed(player, ChatColor.YELLOW + BotSettings.NAME + " plays " + Brand.VALUE + settings.modeNames + ChatColor.YELLOW
                + " with your party, never ranked: your games with it count in your stats, never in the ELO.",
                ChatColor.YELLOW + "Pick a mode as the leader. " + Brand.VALUE + "/p kick " + BotSettings.NAME
                + ChatColor.YELLOW + " sends it away.");
    }

    /** The JSON of "You have 60 seconds to accept. Click here to join!" for an invite of this player. */
    static String joinButton(String inviter) {
        return "[\"\",{\"text\":\"You have \",\"color\":\"yellow\"},{\"text\":\"60\",\"color\":\"aqua\"},"
                + "{\"text\":\" seconds to accept. \",\"color\":\"yellow\"},"
                + "{\"text\":\"Click here to join!\",\"color\":\"gold\",\"bold\":true,"
                + "\"clickEvent\":{\"action\":\"run_command\",\"value\":\"/party accept " + inviter + "\"},"
                + "\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"Click to run /party accept " + inviter + "\"}}]";
    }

    private void accept(Player player, String name) {
        Player inviter = Bukkit.getPlayerExact(name);
        PartyBook.Accept result = inviter == null ? PartyBook.Accept.NO_INVITE
                : book.accept(player.getUniqueId(), inviter.getUniqueId(), System.currentTimeMillis());
        switch (result) {
            case NO_INVITE:
                boxed(player, ChatColor.RED + "That party invite has expired or does not exist.");
                return;
            case IN_A_PARTY:
                boxed(player, ChatColor.RED + "You are already in a party! Leave it to join another one.");
                return;
            case FULL:
                boxed(player, ChatColor.RED + "That party is full.");
                return;
            default:
                break;
        }
        PartyBook.Party party = book.of(player.getUniqueId());
        changed(party.members());
        Player leader = Bukkit.getPlayer(party.leader());
        boxed(player, ChatColor.YELLOW + "You have joined " + (leader == null ? "the" : name(leader) + ChatColor.YELLOW + "'s")
                + " party!");
        for (UUID member : party.members()) {
            Player other = Bukkit.getPlayer(member);
            if (other != null && !other.equals(player)) {
                boxed(other, name(player) + ChatColor.YELLOW + " joined the party.");
            }
        }
    }

    private void leave(Player player) {
        PartyBook.Party party = book.of(player.getUniqueId());
        if (party == null) {
            boxed(player, ChatColor.RED + "You are not currently in a party.");
            return;
        }
        List<UUID> before = party.members();
        changed(before);
        book.leave(player.getUniqueId());
        partyChannel.remove(player.getUniqueId());
        boxed(player, ChatColor.YELLOW + "You left the party.");
        told(party, before, name(player) + ChatColor.YELLOW + " has left the party.");
    }

    private void list(Player player) {
        PartyBook.Party party = book.of(player.getUniqueId());
        if (party == null) {
            boxed(player, ChatColor.RED + "You are not currently in a party.");
            return;
        }
        List<UUID> members = party.members();
        player.sendMessage(LINE);
        player.sendMessage(ChatColor.GOLD + "Party Members (" + members.size() + ")");
        player.sendMessage("");
        player.sendMessage(ChatColor.YELLOW + "Party Leader: " + nameOf(members.get(0)) + dot(members.get(0)));
        if (members.size() > 1) {
            StringBuilder others = new StringBuilder(ChatColor.YELLOW + "Party Members: ");
            for (UUID member : members.subList(1, members.size())) {
                others.append(nameOf(member)).append(dot(member)).append(' ');
            }
            player.sendMessage(others.toString().trim());
        }
        player.sendMessage(LINE);
    }

    /** The dot after a name in /party list: green on the server, red off it (back within a minute, or out). */
    private static String dot(UUID member) {
        return (Bukkit.getPlayer(member) != null ? ChatColor.GREEN : ChatColor.RED) + " ●";
    }

    private void disband(Player player) {
        PartyBook.Party party = book.of(player.getUniqueId());
        if (party == null) {
            boxed(player, ChatColor.RED + "You are not currently in a party.");
            return;
        }
        if (!party.isLeader(player.getUniqueId())) {
            boxed(player, ChatColor.RED + "You are not the party leader!");
            return;
        }
        List<UUID> members = party.members();
        changed(members);
        book.disband(party);
        for (UUID member : members) {
            partyChannel.remove(member);
            Player other = Bukkit.getPlayer(member);
            if (other != null) {
                boxed(other, name(player) + ChatColor.YELLOW + " has disbanded the party!");
            }
        }
    }

    private void kick(Player player, String name) {
        PartyBook.Party party = book.of(player.getUniqueId());
        if (party == null || !party.isLeader(player.getUniqueId())) {
            boxed(player, ChatColor.RED + (party == null ? "You are not currently in a party." : "You are not the party leader!"));
            return;
        }
        UUID target = member(party, name);
        if (target == null || target.equals(player.getUniqueId())) {
            boxed(player, ChatColor.RED + "That player is not in your party.");
            return;
        }
        List<UUID> before = new ArrayList<>(party.members());
        changed(before);
        book.kick(player.getUniqueId(), target);
        partyChannel.remove(target);
        Player kicked = Bukkit.getPlayer(target);
        if (kicked != null) {
            boxed(kicked, ChatColor.YELLOW + "You have been kicked from the party by " + name(player));
        }
        before.remove(target);
        told(party, before, nameOf(target) + ChatColor.YELLOW + " has been removed from the party.");
    }

    private void transfer(Player player, String name) {
        PartyBook.Party party = book.of(player.getUniqueId());
        if (party == null || !party.isLeader(player.getUniqueId())) {
            boxed(player, ChatColor.RED + (party == null ? "You are not currently in a party." : "You are not the party leader!"));
            return;
        }
        UUID target = member(party, name);
        if (target == null || target.equals(player.getUniqueId())) {
            boxed(player, ChatColor.RED + "That player is not in your party.");
            return;
        }
        if (RagoBots.isBot(target)) {
            boxed(player, ChatColor.GRAY + BotSettings.NAME + ChatColor.RED + " cannot lead a party.");
            return;
        }
        if (book.isOffline(target)) {
            boxed(player, nameOf(target) + ChatColor.RED + " is not on the server: they cannot lead the party now.");
            return;
        }
        changed(party.members());
        book.transfer(player.getUniqueId(), target);
        tellParty(party, ChatColor.YELLOW + "The party was transferred to " + nameOf(target) + ChatColor.YELLOW + " by "
                + name(player));
    }

    /**
     * As on Hypixel, every online member comes to the leader: a member in a game leaves it (as with
     * /spawn, a forfeit in a duel), a member elsewhere comes back to the lobby, then each one stands
     * where the leader stands. The leader warps from the lobby, or from a replay they watch: the
     * members then come into the replay ({@link ReplayService#warpParty}).
     */
    private void warp(Player player) {
        PartyBook.Party party = book.together(player.getUniqueId());
        if (party == null || !party.isLeader(player.getUniqueId())) {
            boxed(player, ChatColor.RED + (party == null ? "You are not currently in a party." : "You are not the party leader!"));
            return;
        }
        ReplayService replays = lobby.replayService();
        if (replays != null && replays.watching(player)) {
            int warped = replays.warpParty(player, party.members());
            boxed(player, ChatColor.YELLOW + "You summoned " + Brand.VALUE + warped + ChatColor.YELLOW
                    + (warped == 1 ? " player" : " players") + " to your replay.");
            return;
        }
        if (!state.isInLobby(player)) {
            boxed(player, ChatColor.RED + "Go back to the lobby (/l) to warp your party.");
            return;
        }
        int warped = 0;
        for (UUID member : party.members()) {
            Player other = Bukkit.getPlayer(member);
            if (other == null || other.equals(player)) {
                continue;
            }
            if (state.isInGame(other)) {
                lobby.goToSpawn(other);
            } else if (!state.isInLobby(other)) {
                lobby.sendToLobby(other);
            }
            if (!state.isInLobby(other)) {
                continue;
            }
            other.teleport(player.getLocation());
            boxed(other, name(player) + ChatColor.YELLOW + " summoned you to their lobby.");
            warped++;
        }
        boxed(player, ChatColor.YELLOW + "You summoned " + Brand.VALUE + warped + ChatColor.YELLOW
                + (warped == 1 ? " player" : " players") + " to your lobby.");
    }

    /** /pc and /party chat: a message to the whole party. */
    void chat(Player player, String message) {
        PartyBook.Party party = book.together(player.getUniqueId());
        if (party == null) {
            partyChannel.remove(player.getUniqueId());
            boxed(player, ChatColor.RED + "You are not in a party.");
            return;
        }
        if (message.trim().isEmpty()) {
            boxed(player, ChatColor.RED + "Usage: /pc <message>");
            return;
        }
        String muted = lobby.mutedFor(player);
        if (muted != null) {
            player.sendMessage(muted);
            return;
        }
        String line = Brand.SOCIAL + "Party " + ChatColor.DARK_GRAY + "> " + name(player) + ChatColor.WHITE + ": " + message;
        for (UUID member : party.members()) {
            Player other = Bukkit.getPlayer(member);
            if (other != null) {
                other.sendMessage(line);
            }
        }
        lobby.getLogger().info("[Party] " + player.getName() + ": " + message);
    }

    /** /chat party: what the player writes goes to the party, sent from the main thread. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!partyChannel.contains(player.getUniqueId())) {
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

    // --- Time and quits -------------------------------------------------------------------------

    /**
     * Once a second: the members off the server for more than a minute are out of their party, the
     * invites of more than a minute expire.
     */
    void tick() {
        long now = System.currentTimeMillis();
        for (UUID gone : book.offlineTooLong(now)) {
            removeOffline(gone);
        }
        offlineNames.keySet().removeIf(id -> !book.isOffline(id));
        offlineShown.keySet().removeIf(id -> !book.isOffline(id));
        Set<PartyBook.Party> disbanded = new HashSet<>();
        for (PartyBook.Expired expired : book.expire(now)) {
            Player invited = Bukkit.getPlayer(expired.invited);
            if (invited != null) {
                boxed(invited, ChatColor.YELLOW + "The party invite from " + nameOf(expired.leader) + ChatColor.YELLOW
                        + " has expired.");
            }
            String message = ChatColor.YELLOW + "The party invite to " + nameOf(expired.invited) + ChatColor.YELLOW
                    + " has expired.";
            if (!expired.party.isDisbanded()) {
                tellParty(expired.party, message);
                continue;
            }
            Player leader = Bukkit.getPlayer(expired.leader);
            if (leader == null) {
                continue;
            }
            if (expired.last && disbanded.add(expired.party)) {
                boxed(leader, message, ChatColor.RED + "The party was disbanded because all invites expired and the party was empty.");
            } else {
                boxed(leader, message);
            }
        }
    }

    /**
     * The player leaves the server, before the lobby forgets their rank: their name as the chat
     * shows it, for the messages of their party while they are off the server.
     */
    void leaving(Player player) {
        if (book.of(player.getUniqueId()) != null) {
            offlineShown.put(player.getUniqueId(), name(player));
        }
    }

    /**
     * The player left the server: still in their party for a minute (the owner's ask of 25/11), out
     * of it if they are not back by then ({@link #tick}); the party leaves the queue it waited in.
     * RagoBot is out of it at once.
     */
    void forget(UUID player) {
        PartyBook.Party party = book.of(player);
        if (party == null) {
            partyChannel.remove(player);
            return;
        }
        List<UUID> before = new ArrayList<>(party.members());
        changed(before);
        String shown = offlineShown.get(player);
        String name = shown != null ? shown : nameOf(player);
        before.remove(player);
        if (RagoBots.isBot(player)) {
            offlineShown.remove(player);
            partyChannel.remove(player);
            book.leave(player);
            told(party, before, name + ChatColor.YELLOW + " left the server and the party.");
            return;
        }
        Player online = Bukkit.getPlayer(player);
        if (online != null) {
            offlineNames.put(player, online.getName());
        }
        book.wentOffline(player, System.currentTimeMillis());
        told(party, before, name + ChatColor.YELLOW + " disconnected: they have " + Brand.VALUE + PartyBook.OFFLINE_MS / 1000
                + ChatColor.YELLOW + " seconds to rejoin before they are removed from the party.");
    }

    /** The player is back on the server: back in their party if they left it less than a minute ago. */
    void rejoined(Player player) {
        UUID id = player.getUniqueId();
        offlineNames.remove(id);
        offlineShown.remove(id);
        PartyBook.Party party = book.backOnline(id);
        if (party == null) {
            return;
        }
        Player leader = Bukkit.getPlayer(party.leader());
        boxed(player, ChatColor.YELLOW + "You are back in " + (leader == null ? "the" : leader.equals(player) ? "your"
                : name(leader) + ChatColor.YELLOW + "'s") + " party.");
        for (UUID member : party.members()) {
            Player other = Bukkit.getPlayer(member);
            if (other != null && !other.equals(player)) {
                boxed(other, name(player) + ChatColor.YELLOW + " rejoined the party.");
            }
        }
    }

    /** The member did not come back on the server within a minute: out of their party (the next player leads if they led it). */
    private void removeOffline(UUID player) {
        PartyBook.Party party = book.of(player);
        String name = nameOf(player);
        partyChannel.remove(player);
        if (party == null) {
            return;
        }
        List<UUID> before = new ArrayList<>(party.members());
        changed(before);
        book.leave(player);
        offlineNames.remove(player);
        offlineShown.remove(player);
        before.remove(player);
        told(party, before, name + ChatColor.YELLOW + " did not rejoin within " + PartyBook.OFFLINE_MS / 1000
                + " seconds and was removed from the party.");
    }

    // --- Helpers --------------------------------------------------------------------------------

    /** The party changes: it leaves the queue it waited in, and its players those they waited in. */
    private void changed(Collection<UUID> players) {
        if (queues != null) {
            queues.partyChanged(players);
        }
    }

    /** Tells these former members what happened, and whether the party is over. */
    private void told(PartyBook.Party party, List<UUID> others, String message) {
        for (UUID member : others) {
            Player other = Bukkit.getPlayer(member);
            if (other == null) {
                continue;
            }
            if (party.isDisbanded()) {
                partyChannel.remove(member);
                boxed(other, message, ChatColor.RED + "The party was disbanded because all members left.");
            } else {
                boxed(other, message);
            }
        }
    }

    private void tellParty(PartyBook.Party party, String message) {
        for (UUID member : party.members()) {
            Player other = Bukkit.getPlayer(member);
            if (other != null) {
                boxed(other, message);
            }
        }
    }

    /** The lines between two blue lines, as Hypixel writes its party messages. */
    static void boxed(Player player, String... lines) {
        player.sendMessage(LINE);
        for (String line : lines) {
            player.sendMessage(line);
        }
        player.sendMessage(LINE);
    }

    /** The member of the party with this name, on the server or off it for less than a minute, or null. */
    private UUID member(PartyBook.Party party, String name) {
        for (UUID member : party.members()) {
            Player online = Bukkit.getPlayer(member);
            String named = online != null ? online.getName() : offlineNames.get(member);
            if (named != null && named.equalsIgnoreCase(name)) {
                return member;
            }
        }
        return null;
    }

    /** The name with the level and rank, as in the chat. */
    private String name(Player player) {
        return ranks.chatName(player.getUniqueId(), player.getName());
    }

    private String nameOf(UUID id) {
        Player player = Bukkit.getPlayer(id);
        if (player != null) {
            return name(player);
        }
        String shown = offlineShown.get(id);
        if (shown != null) {
            return shown;
        }
        String offline = offlineNames.get(id);
        return offline == null ? ChatColor.GRAY + "someone" : ranks.chatName(id, offline);
    }

    /** The words after /party for tab completion. */
    static List<String> subcommands() {
        return SUBCOMMANDS;
    }
}
