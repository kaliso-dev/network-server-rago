package gg.rago.lobby;

import gg.rago.game.GameMode;
import gg.rago.game.MatchProposal;
import gg.rago.game.QueueEntry;
import gg.rago.lobby.api.MatchHost;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The Rago Cup (/cup): an evening event of our own modes for 4 to 32 players, made for the content
 * creators (Abel's list of new modes, 14/12: « Rago Cup (16 à 32 joueurs, une soirée pour créateurs) :
 * 5 manches de nos modes (...), des points et des éliminations, une finale en Top BedFight 1v1 regardée
 * par tous ; les éliminés votent l'événement suivant. Réutilise /host et nos modes »).
 *
 * <p>A member of the staff or a MEDIA player ({@value #PERMISSION}) opens it with /cup host: the
 * server is told, players register with /cup join (a click in the chat) and keep playing until it
 * starts. Then rounds (coupe-rago.manches of config.yml), each in one of our modes, played in the
 * games of those modes as they are (their hidden copies cup-...: their own stats, out of the queues):
 * the players are split into games of the mode (the best spread over them), each game gives its
 * points by place and kills ({@link CupPoints}), the standings show in the sidebar between rounds. A
 * round with two modes is chosen by a vote; before the last round only the best (qualifies) stay in,
 * the others are eliminated and vote it. Then the final: the two best in Top BedFight 1v1, everyone
 * else sent to watch it. The podium, Network XP, and each player's record of the cups (coupe-rago.yml).
 * /cup stop ends it at any time, without podium. Main thread only.
 */
final class RagoCup implements CommandExecutor, TabCompleter {

    /** Hosting a cup: the staff, and the MEDIA rank (rangs.media.permissions of config.yml). */
    static final String PERMISSION = "rago.perk.cup";
    /** Running any cup (start, skip, kick, stop), as its host does. */
    static final String STAFF = "rago.staff";
    /**
     * A game not started this long after it was asked for is asked for again: a little more than
     * the lobby waits for the copy of its map (QueueController.DIRECT_WAIT_MILLIS).
     */
    static final long RETRY_MILLIS = 32_000L;
    /** The tries for a game (about two minutes); then its players get a bye. */
    static final int MAX_TRIES = 4;
    /** The registration is told to the server this often. */
    static final int ANNOUNCE_SECONDS = 30;
    /** Without enough players at the end of the registration, it waits this much longer, this many times. */
    static final int EXTENSION_SECONDS = 60;
    static final int EXTENSIONS = 5;
    /** A game every player of which has gone this long without a result is ranked as it stood. */
    static final int GONE_GRACE_SECONDS = 5;
    /** The players of the standings in the sidebar. */
    static final int SIDEBAR_TOP = 5;

    enum Phase { REGISTRATION, BREAK, ROUND }

    /** One game of a round: its players by side, and what is known of its result. */
    static final class Match {
        final GameMode mode;
        final List<List<UUID>> sides;
        final List<UUID> players = new ArrayList<>();
        final boolean forced;
        final boolean isFinal;
        int tries;
        long lastTry;
        long startedAt;
        /** When the game counts as it stands, its players taken out (its first try + manche-minutes-max). */
        long deadline;
        /** The places the game gave (LobbyService#recordPlacing), else its winners and losers. */
        List<List<UUID>> places;
        List<List<UUID>> coarse;
        final Map<UUID, Integer> kills = new HashMap<>();
        final Set<UUID> left = new HashSet<>();
        /** When the cup saw each player out of the game (eliminated and back in the lobby, or gone). */
        final Map<UUID, Long> goneAt = new HashMap<>();
        long allGoneSince;
        boolean done;

        Match(GameMode mode, List<List<UUID>> sides, boolean forced, boolean isFinal) {
            this.mode = mode;
            this.sides = sides;
            this.forced = forced;
            this.isFinal = isFinal;
            for (List<UUID> side : sides) {
                players.addAll(side);
            }
        }
    }

    private final RagoLobby lobby;
    private final CupSettings settings;
    private final CupHistory history;
    private final Random random = new Random();

    private Phase phase;
    private UUID host;
    private String hostName;
    private CupStandings standings;
    private final Set<UUID> kicked = new HashSet<>();
    /** The players who have the cup's item in their hotbar. */
    private final Set<UUID> given = new HashSet<>();
    private long phaseEnds;
    private int extensions;
    private long lastAnnounce;
    /** The round played, or the next one during a break (0: the first; the final: settings.rounds.size()). */
    private int round;
    private boolean cutDone;
    /** The choices of the round to come, and the votes (index in the choices). */
    private final List<GameMode> choices = new ArrayList<>();
    private final Map<UUID, Integer> votes = new HashMap<>();
    private GameMode roundMode;
    private int factor = 1;
    private final List<Match> matches = new ArrayList<>();
    private final Map<UUID, Integer> roundPoints = new LinkedHashMap<>();
    private long roundEnds;
    private boolean warned;
    private boolean watchersSent;
    private List<CupStandings.Entry> finalists = Collections.emptyList();
    private UUID stopAsker;
    /** True while the cup takes a player out of their game: not a game left (no ranked ban, no forfeit). */
    private boolean pulling;

    RagoCup(RagoLobby lobby, CupSettings settings, CupHistory history) {
        this.lobby = lobby;
        this.settings = settings;
        this.history = history;
    }

    // --- What the others ask -------------------------------------------------------------------

    /** True while a cup is announced or played. */
    boolean running() {
        return phase != null;
    }

    /** True if this player is registered in the cup (in the games or eliminated). */
    boolean contains(UUID id) {
        CupStandings.Entry entry = standings == null ? null : standings.get(id);
        return phase != null && entry != null && entry.status != CupStandings.Status.GONE;
    }

    /** True for a mode the cup plays (cup-...): hidden, out of the queues, its games closed. */
    boolean playsMode(String modeId) {
        return CupSettings.cupMode(modeId);
    }

    /**
     * True (the player told why) if the player may not join a queue now: they play a round of the
     * cup and wait for their game, which the cup is starting.
     */
    boolean holdsBack(Player player) {
        if (phase != Phase.ROUND || !contains(player.getUniqueId())) {
            return false;
        }
        Match match = matchOf(player.getUniqueId());
        if (match == null || match.done || match.startedAt > 0) {
            return false;
        }
        player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + (match.tries == 0
                ? "Your game of the round starts as soon as an arena is free: wait for it (/cup watch meanwhile)."
                : "Your game of the round is starting: wait for it."));
        return true;
    }

    /** True while the cup takes a player out of their game (LobbyService#forfeited is then no forfeit). */
    boolean pulling() {
        return pulling;
    }

    /** The player left the server: their item goes with them, and comes back when they do. */
    void forget(UUID id) {
        given.remove(id);
    }

    // --- The results, from the lobby's records --------------------------------------------------

    /** The places of a game (LobbyService#recordPlacing). */
    void placing(String modeId, List<List<UUID>> places) {
        Match match = find(modeId, places);
        if (match != null) {
            match.places = copy(places);
        }
    }

    /** A game won (LobbyService#recordMatch): its places when the game gave none. */
    void result(String modeId, List<UUID> winners, List<UUID> losers) {
        List<List<UUID>> places = new ArrayList<>();
        places.add(new ArrayList<>(winners));
        places.add(new ArrayList<>(losers));
        Match match = find(modeId, places);
        if (match != null && match.coarse == null) {
            match.coarse = places;
        }
    }

    /** A game drawn (LobbyService#recordDraw): everyone level. */
    void draw(String modeId, List<UUID> players) {
        List<List<UUID>> places = new ArrayList<>();
        places.add(new ArrayList<>(players));
        Match match = find(modeId, places);
        if (match != null && match.coarse == null) {
            match.coarse = places;
        }
    }

    /** A kill (final ones too) in a game of the cup. */
    void kill(String modeId, UUID killer, UUID victim) {
        if (killer == null || victim == null || killer.equals(victim)) {
            return;
        }
        Match match = find(modeId, Collections.singletonList(Collections.singletonList(killer)));
        if (match != null && match.players.contains(victim)) {
            Integer kills = match.kills.get(killer);
            match.kills.put(killer, kills == null ? 1 : kills + 1);
        }
    }

    /** The player left a game of the cup they still played: they score nothing in it. */
    void forfeited(String modeId, UUID player) {
        if (pulling) {
            return;
        }
        Match match = find(modeId, Collections.singletonList(Collections.singletonList(player)));
        if (match != null) {
            match.left.add(player);
        }
    }

    /** The game of the round of this mode one of these players plays, not over yet; null. */
    private Match find(String modeId, List<List<UUID>> players) {
        if (phase != Phase.ROUND) {
            return null;
        }
        for (Match match : matches) {
            if (match.done || !match.mode.id().equals(modeId)) {
                continue;
            }
            for (List<UUID> group : players) {
                for (UUID id : group) {
                    if (match.players.contains(id)) {
                        return match;
                    }
                }
            }
        }
        return null;
    }

    private Match matchOf(UUID id) {
        for (Match match : matches) {
            if (match.players.contains(id)) {
                return match;
            }
        }
        return null;
    }

    private static List<List<UUID>> copy(List<List<UUID>> places) {
        List<List<UUID>> copy = new ArrayList<>();
        for (List<UUID> place : places) {
            copy.add(new ArrayList<>(place));
        }
        return copy;
    }

    // --- /cup -----------------------------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
        Player player = sender instanceof Player ? (Player) sender : null;
        switch (sub) {
            case "host":
                if (player == null) {
                    sender.sendMessage("Only a player hosts the Rago Cup.");
                } else {
                    host(player);
                }
                return true;
            case "join":
                if (player != null) {
                    join(player);
                }
                return true;
            case "leave":
                if (player != null) {
                    leave(player);
                }
                return true;
            case "vote":
                if (player != null) {
                    vote(player, args.length > 1 ? args[1] : "");
                }
                return true;
            case "watch":
            case "spectate":
                if (player != null) {
                    watch(player, args.length > 1 ? args[1] : null);
                }
                return true;
            case "top":
            case "standings":
                top(sender);
                return true;
            case "stats":
                stats(sender, args.length > 1 ? args[1] : player != null ? player.getName() : "");
                return true;
            case "history":
                history(sender);
                return true;
            case "start":
                start(sender);
                return true;
            case "skip":
                skip(sender);
                return true;
            case "kick":
                kick(sender, args.length > 1 ? args[1] : "");
                return true;
            case "stop":
                stop(sender, args.length > 1 && "confirm".equalsIgnoreCase(args[1]));
                return true;
            case "info":
                if (player != null) {
                    info(player);
                } else {
                    top(sender);
                }
                return true;
            default:
                help(sender);
                return true;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> found = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : Arrays.asList("join", "leave", "vote", "watch", "top", "stats", "history", "host", "start", "skip",
                    "kick", "stop")) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    found.add(sub);
                }
            }
        } else if (args.length == 2 && Arrays.asList("watch", "stats", "kick").contains(args[0].toLowerCase(Locale.ROOT))
                && standings != null) {
            for (CupStandings.Entry entry : standings.ranked()) {
                if (entry.name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    found.add(entry.name);
                }
            }
        } else if (args.length == 2 && "stop".equalsIgnoreCase(args[0])) {
            found.add("confirm");
        }
        return found;
    }

    private void help(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Rago Cup" + ChatColor.GRAY + ": an evening of our modes, "
                + "points each round, a final watched by everyone.");
        sender.sendMessage(ChatColor.YELLOW + "/cup join" + ChatColor.GRAY + ", " + ChatColor.YELLOW + "/cup leave"
                + ChatColor.GRAY + ", " + ChatColor.YELLOW + "/cup vote <n>" + ChatColor.GRAY + ", " + ChatColor.YELLOW
                + "/cup watch [player]" + ChatColor.GRAY + ", " + ChatColor.YELLOW + "/cup top" + ChatColor.GRAY + ", "
                + ChatColor.YELLOW + "/cup stats [player]" + ChatColor.GRAY + ", " + ChatColor.YELLOW + "/cup history");
        if (sender.hasPermission(PERMISSION) || sender.hasPermission(STAFF)) {
            sender.sendMessage(ChatColor.YELLOW + "/cup host" + ChatColor.GRAY + ", " + ChatColor.YELLOW + "/cup start"
                    + ChatColor.GRAY + ", " + ChatColor.YELLOW + "/cup skip" + ChatColor.GRAY + ", " + ChatColor.YELLOW
                    + "/cup kick <player>" + ChatColor.GRAY + ", " + ChatColor.YELLOW + "/cup stop" + ChatColor.GRAY
                    + " (the host and the staff)");
        }
    }

    /** The host, or the staff, or the console. */
    private boolean manages(CommandSender sender) {
        if (!(sender instanceof Player) || sender.hasPermission(STAFF)) {
            return true;
        }
        return host != null && host.equals(((Player) sender).getUniqueId());
    }

    private boolean refuseUnlessManaging(CommandSender sender) {
        if (phase == null) {
            sender.sendMessage(ChatColor.GRAY + "No Rago Cup right now.");
            return true;
        }
        if (!manages(sender)) {
            sender.sendMessage(ChatColor.RED + "Only the host of the Rago Cup and the staff can do that.");
            return true;
        }
        return false;
    }

    // --- Hosting and registering ----------------------------------------------------------------

    /** Why the cup cannot be hosted now (null: it can). */
    String whyNot(Player player) {
        if (settings == null || !settings.enabled) {
            return "The Rago Cup is off on this server.";
        }
        if (!player.hasPermission(PERMISSION)) {
            return "Hosting the Rago Cup is for the staff and the MEDIA rank (content creators).";
        }
        if (phase != null) {
            return "A Rago Cup is already on: /cup";
        }
        if (lobby.eventsBusy()) {
            return "An event (/host) is on: host the Rago Cup once it is over.";
        }
        List<String> missing = new ArrayList<>();
        for (CupSettings.Round planned : settings.rounds) {
            if (playable(planned.choices).isEmpty()) {
                missing.add(String.join("/", planned.choices));
            }
        }
        GameMode last = lobby.settings().catalog().get(settings.finalMode);
        if (last == null || !lobby.queues().isPlayable(last.id()) || last.teams() != 2 || last.playersPerTeam() != 1) {
            missing.add(settings.finalMode);
        }
        if (!missing.isEmpty()) {
            return "The Rago Cup cannot be played here: no game for " + String.join(", ", missing) + ".";
        }
        return null;
    }

    private void host(Player player) {
        String why = whyNot(player);
        if (why != null) {
            player.sendMessage(ChatColor.RED + why);
            return;
        }
        phase = Phase.REGISTRATION;
        host = player.getUniqueId();
        hostName = player.getName();
        standings = new CupStandings();
        kicked.clear();
        given.clear();
        round = 0;
        cutDone = false;
        extensions = 0;
        matches.clear();
        roundPoints.clear();
        phaseEnds = System.currentTimeMillis() + settings.registrationSeconds * 1000L;
        lobby.getLogger().info(player.getName() + " hosts a Rago Cup");
        register(player);
        announce();
    }

    /** The server is told about the registration, with a button to join. */
    private void announce() {
        lastAnnounce = System.currentTimeMillis();
        String line = ChatColor.GOLD + "" + ChatColor.STRIKETHROUGH + "                                                ";
        int left = secondsLeft(phaseEnds);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (RagoBots.isBot(player)) {
                continue;
            }
            player.sendMessage(line);
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "  RAGO CUP " + ChatColor.GRAY + "hosted by "
                    + ChatColor.WHITE + hostName);
            player.sendMessage(ChatColor.GRAY + "  " + settings.totalRounds() + " rounds of our modes, points every round,"
                    + " a final in " + shortName(lobby.settings().catalog().get(settings.finalMode)) + " watched by everyone.");
            player.sendMessage(ChatColor.GRAY + "  Players: " + ChatColor.WHITE + registered() + ChatColor.GRAY + "/"
                    + settings.maxPlayers + ChatColor.GRAY + " - starts in " + ChatColor.WHITE + LobbyScoreboard.clock(left * 1000L)
                    + ChatColor.GRAY + " (" + settings.minPlayers + " players at least)");
            if (contains(player.getUniqueId())) {
                new ChatLine().text("  You are in. ", "green").link("[LEAVE]", "red", "/cup leave", "Leave the Rago Cup")
                        .send(player);
            } else {
                new ChatLine().text("  ", "gray").button("[CLICK TO JOIN]", "green", "/cup join",
                        "Join the Rago Cup: keep playing, you are called for each round").send(player);
            }
            player.sendMessage(line);
        }
    }

    private int registered() {
        return standings == null ? 0 : standings.ranked().size();
    }

    /** True if a player may still register: during the registration, then until lateRounds rounds have started. */
    private boolean registrationOpen() {
        if (phase == Phase.REGISTRATION) {
            return true;
        }
        int started = phase == Phase.ROUND ? round + 1 : round;
        return !cutDone && round < settings.rounds.size() && started <= settings.lateRounds;
    }

    private void join(Player player) {
        if (phase == null) {
            player.sendMessage(ChatColor.GRAY + "No Rago Cup right now.");
            return;
        }
        UUID id = player.getUniqueId();
        if (contains(id)) {
            player.sendMessage(ChatColor.GRAY + "You are in the Rago Cup already: /cup");
            return;
        }
        if (kicked.contains(id)) {
            player.sendMessage(ChatColor.RED + "You were removed from this Rago Cup.");
            return;
        }
        if (!registrationOpen()) {
            player.sendMessage(ChatColor.GRAY + "The Rago Cup has started: its registration is closed. /cup watch to watch it.");
            return;
        }
        if (registered() >= settings.maxPlayers) {
            player.sendMessage(ChatColor.RED + "The Rago Cup is full (" + settings.maxPlayers + " players).");
            return;
        }
        register(player);
    }

    private void register(Player player) {
        boolean late = phase != Phase.REGISTRATION;
        CupStandings.Entry before = standings.get(player.getUniqueId());
        int lateStart = late ? standings.lateStart() : 0;
        CupStandings.Entry entry = standings.add(player.getUniqueId(), shown(player));
        if (late && before == null) {
            // in level with the last of those still in, not ahead of anyone
            entry.points = lateStart;
        }
        giveItem(player);
        player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GREEN + (before != null ? "You are back in the Rago Cup"
                : "You joined the Rago Cup") + ChatColor.GRAY + " (" + registered() + "/" + settings.maxPlayers + "). "
                + (phase == Phase.REGISTRATION ? "Keep playing: you are called for each round." : "You play from the next round"
                        + (lateStart > 0 && before == null ? ", with " + lateStart + " points (the last's)" : "") + "."));
        toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.WHITE + entry.name + ChatColor.GRAY + " joined ("
                + registered() + "/" + settings.maxPlayers + ").", player.getUniqueId());
    }

    private void leave(Player player) {
        UUID id = player.getUniqueId();
        if (!contains(id)) {
            player.sendMessage(ChatColor.GRAY + "You are not in the Rago Cup.");
            return;
        }
        out(id);
        player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "You left the Rago Cup."
                + (registrationOpen() ? " /cup join to come back." : ""));
        toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.WHITE + standings.get(id).name + ChatColor.GRAY + " left.", id);
    }

    /** Out of the cup (left or kicked): out of the standings, and of the final. */
    private void out(UUID id) {
        CupStandings.Entry entry = standings.get(id);
        if (entry != null) {
            entry.status = CupStandings.Status.GONE;
        }
        votes.remove(id);
        takeItem(id);
    }

    private void kick(CommandSender sender, String name) {
        if (refuseUnlessManaging(sender)) {
            return;
        }
        CupStandings.Entry entry = named(name);
        if (entry == null || entry.status == CupStandings.Status.GONE) {
            sender.sendMessage(ChatColor.RED + "No player " + name + " in the Rago Cup.");
            return;
        }
        kicked.add(entry.id);
        out(entry.id);
        Player kickedPlayer = Bukkit.getPlayer(entry.id);
        if (kickedPlayer != null) {
            kickedPlayer.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.RED + "You were removed from the Rago Cup.");
        }
        toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.WHITE + entry.name + ChatColor.GRAY + " was removed from the cup.", null);
        if (!(sender instanceof Player) || !contains(((Player) sender).getUniqueId())) {
            sender.sendMessage(ChatColor.GRAY + entry.name + " was removed from the Rago Cup.");
        }
    }

    private CupStandings.Entry named(String name) {
        if (standings == null) {
            return null;
        }
        for (CupStandings.Entry entry : standings.all()) {
            Player online = Bukkit.getPlayer(entry.id);
            if (entry.name.equalsIgnoreCase(name) || online != null && online.getName().equalsIgnoreCase(name)) {
                return entry;
            }
        }
        return null;
    }

    // --- Each second ----------------------------------------------------------------------------

    void tick() {
        if (phase == null) {
            return;
        }
        long now = System.currentTimeMillis();
        giveItems();
        if (phase == Phase.REGISTRATION) {
            registrationTick(now);
        } else if (phase == Phase.BREAK) {
            breakTick(now);
        } else {
            roundTick(now);
        }
    }

    private void registrationTick(long now) {
        if (now < phaseEnds) {
            if (now - lastAnnounce >= ANNOUNCE_SECONDS * 1000L && secondsLeft(phaseEnds) > 5) {
                announce();
            }
            return;
        }
        if (standings.in().size() >= settings.minPlayers) {
            begin();
            return;
        }
        if (extensions >= EXTENSIONS) {
            toServer(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "The Rago Cup is cancelled: not enough players ("
                    + standings.in().size() + "/" + settings.minPlayers + ").");
            end();
            return;
        }
        extensions++;
        phaseEnds = now + EXTENSION_SECONDS * 1000L;
        announce();
    }

    /** The registration is over: the break before the first round. */
    private void begin() {
        toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GREEN + "The Rago Cup starts with " + standings.in().size()
                + " players!" + ChatColor.GRAY + " Round 1 in " + settings.breakSeconds + " seconds.", null);
        lobby.getLogger().info("The Rago Cup starts with " + standings.in().size() + " players");
        round = 0;
        breakBefore();
    }

    /** The break before the round {@link #round} (the final after the last one): its vote, its finalists. */
    private void breakBefore() {
        phase = Phase.BREAK;
        warned = false;
        phaseEnds = System.currentTimeMillis() + settings.breakSeconds * 1000L;
        choices.clear();
        votes.clear();
        roundMode = null;
        if (round >= settings.rounds.size()) {
            finalists = standings.finalists(id -> Bukkit.getPlayer(id) != null);
            if (finalists.size() < 2) {
                finish(null, null, "not two players left for a final");
                return;
            }
            roundMode = lobby.settings().catalog().get(settings.finalMode);
            CupStandings.Entry a = finalists.get(0);
            CupStandings.Entry b = finalists.get(1);
            toServer(ChatColor.GOLD + "[Rago Cup] " + ChatColor.YELLOW + "The final: " + ChatColor.WHITE + a.name
                    + ChatColor.GRAY + " (" + a.points + " pts) " + ChatColor.YELLOW + "against " + ChatColor.WHITE + b.name
                    + ChatColor.GRAY + " (" + b.points + " pts), in " + shortName(roundMode) + " in " + settings.breakSeconds
                    + " seconds. Everyone watches it.");
            warm(roundMode, 1);
            return;
        }
        CupSettings.Round planned = settings.rounds.get(round);
        factor = planned.factor;
        int in = presentIn();
        for (String id : playable(planned.choices)) {
            GameMode mode = lobby.settings().catalog().get(id);
            if (minPlayers(mode) <= Math.max(2, in)) {
                choices.add(mode);
            }
        }
        if (choices.isEmpty()) {
            toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "Round " + (round + 1) + " has no game for "
                    + in + " players: it is skipped.", null);
            round++;
            breakBefore();
            return;
        }
        if (choices.size() == 1) {
            roundMode = choices.get(0);
            toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.YELLOW + "Round " + (round + 1) + "/" + settings.totalRounds()
                    + ": " + ChatColor.WHITE + shortName(roundMode) + (factor > 1 ? ChatColor.GOLD + " (points x" + factor + ")" : "")
                    + ChatColor.GRAY + ", in " + settings.breakSeconds + " seconds.", null);
            warm(roundMode, groupsFor(roundMode, in));
        } else {
            askVotes();
            for (GameMode mode : choices) {
                warm(mode, 1);
            }
        }
    }

    private void breakTick(long now) {
        if (!warned && secondsLeft(phaseEnds) <= 10) {
            warned = true;
            String what = round >= settings.rounds.size() ? "The final" : "Round " + (round + 1);
            for (UUID id : alive()) {
                Player player = Bukkit.getPlayer(id);
                if (player != null && (round < settings.rounds.size() || isFinalist(id))) {
                    player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.YELLOW + what + " starts in 10 seconds."
                            + (lobby.state().isInGame(player) ? ChatColor.GRAY + " You will be taken out of your game." : ""));
                    player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1f);
                }
            }
        }
        if (now >= phaseEnds) {
            if (round >= settings.rounds.size()) {
                startFinal();
            } else {
                startRound();
            }
        }
    }

    // --- The votes ------------------------------------------------------------------------------

    /** Those who vote the round to come: the players eliminated by the cut, else those still in. */
    private List<Player> voters() {
        boolean eliminated = false;
        for (CupStandings.Entry entry : standings.ranked()) {
            eliminated |= entry.status == CupStandings.Status.ELIMINATED;
        }
        List<Player> voters = new ArrayList<>();
        for (CupStandings.Entry entry : standings.ranked()) {
            Player player = Bukkit.getPlayer(entry.id);
            if (player != null && entry.status == (eliminated ? CupStandings.Status.ELIMINATED : CupStandings.Status.IN)) {
                voters.add(player);
            }
        }
        return voters;
    }

    private boolean eliminatedVote() {
        for (CupStandings.Entry entry : standings.ranked()) {
            if (entry.status == CupStandings.Status.ELIMINATED) {
                return true;
            }
        }
        return false;
    }

    private void askVotes() {
        boolean eliminated = eliminatedVote();
        toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.YELLOW + "Round " + (round + 1) + "/" + settings.totalRounds()
                + (factor > 1 ? ChatColor.GOLD + " (points x" + factor + ")" : "") + ChatColor.YELLOW + ": "
                + (eliminated ? "the eliminated players choose its mode" : "vote for its mode") + ChatColor.GRAY + " ("
                + settings.breakSeconds + " seconds).", null);
        for (Player voter : voters()) {
            ChatLine line = new ChatLine().text("  Vote: ", "gray");
            for (int i = 0; i < choices.size(); i++) {
                line.button("[" + shortName(choices.get(i)) + "]", "yellow", "/cup vote " + (i + 1),
                        "Vote for " + shortName(choices.get(i))).text(" ", "gray");
            }
            line.send(voter);
        }
    }

    private void vote(Player player, String which) {
        if (phase != Phase.BREAK || choices.size() < 2) {
            player.sendMessage(ChatColor.GRAY + "No vote right now.");
            return;
        }
        if (!voters().contains(player)) {
            player.sendMessage(ChatColor.GRAY + (eliminatedVote() ? "This vote is for the eliminated players."
                    : "This vote is for the players of the cup."));
            return;
        }
        int index;
        try {
            index = Integer.parseInt(which.trim()) - 1;
        } catch (NumberFormatException e) {
            index = -1;
        }
        if (index < 0 || index >= choices.size()) {
            player.sendMessage(ChatColor.RED + "Usage: /cup vote <1-" + choices.size() + ">");
            return;
        }
        votes.put(player.getUniqueId(), index);
        player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GREEN + "You voted for " + shortName(choices.get(index))
                + "." + ChatColor.GRAY + " " + tally());
    }

    /** "Fireball Royale 3, Rising Void 1". */
    private String tally() {
        int[] count = new int[choices.size()];
        for (int vote : votes.values()) {
            if (vote >= 0 && vote < count.length) {
                count[vote]++;
            }
        }
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            parts.add(shortName(choices.get(i)) + " " + count[i]);
        }
        return String.join(", ", parts);
    }

    // --- A round --------------------------------------------------------------------------------

    private void startRound() {
        if (roundMode == null) {
            roundMode = choices.get(CupGroups.voted(choices.size(), votes.values()));
            toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.YELLOW + "The vote chose " + ChatColor.WHITE + shortName(roundMode)
                    + ChatColor.GRAY + " (" + tally() + ").", null);
        }
        phase = Phase.ROUND;
        matches.clear();
        roundPoints.clear();
        watchersSent = false;
        roundEnds = Long.MAX_VALUE;
        List<CupStandings.Entry> seeded = new ArrayList<>();
        for (CupStandings.Entry entry : standings.in()) {
            if (ready(entry)) {
                seeded.add(entry);
            }
        }
        if (round == 0) {
            // nobody has points yet: the first games are drawn
            Collections.shuffle(seeded, random);
        }
        GameMode mode = roundMode;
        boolean forcible = forcible(mode);
        List<Integer> sizes = CupGroups.sizes(seeded.size(), mode.playersPerMatch(), minPlayers(mode), !forcible);
        List<CupStandings.Entry> byes = CupGroups.byes(seeded, sizes, entry -> entry.byes, random);
        seeded.removeAll(byes);
        for (List<CupStandings.Entry> group : CupGroups.deal(seeded, sizes)) {
            List<List<UUID>> sides = new ArrayList<>();
            if (mode.playersPerTeam() > 1) {
                for (List<CupStandings.Entry> team : CupGroups.teams(group, mode.teams())) {
                    sides.add(ids(team));
                }
            } else {
                for (CupStandings.Entry entry : group) {
                    sides.add(new ArrayList<>(Collections.singletonList(entry.id)));
                }
                while (sides.size() < mode.teams()) {
                    sides.add(new ArrayList<UUID>());
                }
            }
            Match match = new Match(mode, sides, forcible, false);
            matches.add(match);
        }
        for (CupStandings.Entry entry : byes) {
            bye(entry, "no room for you in this round's games");
        }
        for (int i = 0; i < matches.size(); i++) {
            Match match = matches.get(i);
            for (UUID id : match.players) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) {
                    player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.YELLOW + "Round " + (round + 1) + "/"
                            + settings.totalRounds() + ": " + ChatColor.WHITE + shortName(mode) + ChatColor.GRAY + ", "
                            + match.players.size() + " players in your game. " + settings.points.first + " points for the first, "
                            + settings.points.last + " for the last" + (settings.points.perKill > 0 ? ", +" + settings.points.perKill
                            + " a kill (" + settings.points.maxKills + " at most)" : "") + (factor > 1 ? ", all x" + factor : "") + ".");
                    if (i >= settings.maxGames) {
                        player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "Your game starts as soon as one of the "
                                + settings.maxGames + " first games ends. /cup watch meanwhile.");
                    }
                }
            }
        }
        launchWave();
        lobby.getLogger().info("Rago Cup: round " + (round + 1) + " in " + mode.id() + ", " + matches.size() + " games, "
                + byes.size() + " byes");
        if (matches.isEmpty()) {
            endRound();
        }
    }

    /**
     * True if this player can play the round now: online, taken out of the game they play, not
     * frozen nor starting a ranked game. One who cannot scores nothing this round.
     */
    private boolean ready(CupStandings.Entry entry) {
        Player player = Bukkit.getPlayer(entry.id);
        if (player == null) {
            entry.scored(round, 0);
            return false;
        }
        free(player);
        LobbyState state = lobby.state();
        if (state.isInGame(player) || !state.isInLobby(player) || lobby.isFrozen(entry.id) || lobby.queues().isHeld(entry.id)) {
            entry.scored(round, 0);
            player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.RED + "You could not be taken to round " + (round + 1)
                    + ": no points this round.");
            return false;
        }
        return true;
    }

    /** The player leaves the game they play, as with /spawn, to play the cup. */
    private void free(Player player) {
        if (lobby.state().isInGame(player)) {
            player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "You are taken out of your game for the cup.");
            pull(player);
        }
    }

    private void pull(Player player) {
        pulling = true;
        try {
            lobby.leaveGame(player);
        } finally {
            pulling = false;
        }
    }

    private void bye(CupStandings.Entry entry, String why) {
        int points = settings.points.bye() * factor;
        entry.scored(round, points);
        entry.byes++;
        roundPoints.put(entry.id, points);
        Player player = Bukkit.getPlayer(entry.id);
        if (player != null) {
            player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "Round " + (round + 1) + ": " + why
                    + ", a bye: " + ChatColor.YELLOW + "+" + points + " points" + ChatColor.GRAY + ". /cup watch to watch a game.");
        }
    }

    /**
     * The games of the round not asked for yet are, while fewer than coupe-rago.parties-max are on
     * (asked for and not over): the others wait for their turn, their players held in the lobby.
     */
    private void launchWave() {
        int on = 0;
        for (Match match : matches) {
            if (!match.done && match.tries > 0) {
                on++;
            }
        }
        for (Match match : new ArrayList<>(matches)) {
            if (phase != Phase.ROUND || on >= settings.maxGames) {
                return;
            }
            if (!match.done && match.tries == 0) {
                launch(match);
                if (!match.done) {
                    on++;
                }
            }
        }
    }

    /** Asks the lobby to start this game; its players still free only. */
    private void launch(Match match) {
        match.tries++;
        long now = System.currentTimeMillis();
        match.lastTry = now;
        if (match.deadline == 0) {
            match.deadline = now + settings.roundMinutes * 60_000L;
        }
        List<List<QueueEntry>> teams = new ArrayList<>();
        int count = 0;
        for (List<UUID> side : match.sides) {
            List<QueueEntry> team = new ArrayList<>();
            for (UUID id : side) {
                Player player = Bukkit.getPlayer(id);
                if (player == null || match.left.contains(id)) {
                    continue;
                }
                free(player);
                if (lobby.state().isInLobby(player) && !lobby.state().isInGame(player)) {
                    team.add(new QueueEntry(id, 0, now));
                    count++;
                }
            }
            teams.add(team);
        }
        boolean full = count == match.mode.playersPerMatch();
        boolean everySide = true;
        for (List<QueueEntry> team : teams) {
            everySide &= !team.isEmpty() || match.mode.playersPerTeam() == 1;
        }
        if (count < 2 || !full && !match.forced || !everySide) {
            giveUp(match, "your game could not start (players missing)");
            return;
        }
        // a mode its host starts with fewer players (forced): the group as it is, its empty places left empty
        MatchProposal proposal = match.forced ? MatchProposal.forced(match.mode, teams) : new MatchProposal(match.mode, teams);
        if (!lobby.queues().startDirect(proposal, false) && match.tries >= MAX_TRIES) {
            giveUp(match, "no arena was free for your game");
        }
    }

    /** A game that could not be played: its players who were free get a bye, as those without a game. */
    private void giveUp(Match match, String why) {
        match.done = true;
        if (match.isFinal) {
            // the final cannot be played: the best of the standings wins
            UUID first = finalists.get(0).id;
            UUID second = finalists.get(1).id;
            toServer(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "The final could not be played (" + why + "): the first of"
                    + " the standings wins.");
            finish(first, second, null);
            return;
        }
        for (UUID id : match.players) {
            CupStandings.Entry entry = standings.get(id);
            if (entry == null || entry.status == CupStandings.Status.GONE) {
                continue;
            }
            if (Bukkit.getPlayer(id) == null) {
                entry.scored(round, 0);
            } else {
                bye(entry, why);
            }
        }
    }

    private void roundTick(long now) {
        for (Match match : new ArrayList<>(matches)) {
            if (match.done) {
                continue;
            }
            // the host ended the round (/cup skip), or this game's time is up
            boolean timeUp = now >= roundEnds || match.deadline > 0 && now >= match.deadline;
            if (match.tries == 0) {
                if (timeUp) {
                    giveUp(match, "the round was ended before your game");
                }
                continue;
            }
            if (match.startedAt == 0) {
                if (started(match)) {
                    match.startedAt = now;
                } else if (timeUp) {
                    giveUp(match, "the round's time is up");
                    continue;
                } else if (now - match.lastTry >= RETRY_MILLIS) {
                    if (match.tries >= MAX_TRIES) {
                        giveUp(match, "no arena was free for your game");
                    } else {
                        tell(match, ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "Your game is asked for again (" + (match.tries + 1)
                                + "/" + MAX_TRIES + ").");
                        launch(match);
                    }
                    continue;
                } else {
                    continue;
                }
            }
            if (phase != Phase.ROUND) {
                return;
            }
            if (match.isFinal && !watchersSent) {
                watchersSent = true;
                sendWatchers(match);
            }
            boolean anyIn = false;
            for (UUID id : match.players) {
                if (inGame(match, id)) {
                    anyIn = true;
                } else if (!match.goneAt.containsKey(id)) {
                    match.goneAt.put(id, now);
                }
            }
            if (match.places != null || match.coarse != null) {
                settle(match, match.places != null ? match.places : match.coarse);
            } else if (timeUp) {
                settle(match, asItStands(match));
                pullOut(match);
            } else if (!anyIn) {
                if (match.allGoneSince == 0) {
                    match.allGoneSince = now;
                } else if (now - match.allGoneSince >= GONE_GRACE_SECONDS * 1000L) {
                    settle(match, asItStands(match));
                }
            }
            if (phase != Phase.ROUND) {
                return;
            }
        }
        if (phase != Phase.ROUND) {
            return;
        }
        launchWave();
        if (phase != Phase.ROUND) {
            return;
        }
        boolean allDone = true;
        for (Match match : matches) {
            allDone &= match.done;
        }
        if (allDone) {
            endRound();
        }
    }

    private boolean started(Match match) {
        for (UUID id : match.players) {
            if (inGame(match, id)) {
                return true;
            }
        }
        return false;
    }

    /** True while this player is in this game (playing it, or watching it once out). */
    private boolean inGame(Match match, UUID id) {
        return Bukkit.getPlayer(id) != null && match.mode.id().equals(lobby.state().gameOf(id)) && !lobby.state().isWatching(id);
    }

    /**
     * The places of a game without a result (the round's time up, or everyone gone): the players
     * still in it level first, then the others, the last to go out first.
     */
    private List<List<UUID>> asItStands(Match match) {
        List<List<UUID>> places = new ArrayList<>();
        List<UUID> still = new ArrayList<>();
        Map<Long, List<UUID>> gone = new java.util.TreeMap<>(Collections.<Long>reverseOrder());
        for (UUID id : match.players) {
            if (inGame(match, id)) {
                still.add(id);
            } else {
                Long at = match.goneAt.get(id);
                long when = at == null ? 0L : at / 1000L;
                List<UUID> group = gone.get(when);
                if (group == null) {
                    group = new ArrayList<>();
                    gone.put(when, group);
                }
                group.add(id);
            }
        }
        if (!still.isEmpty()) {
            places.add(still);
        }
        places.addAll(gone.values());
        return places;
    }

    /** The players of a game still in it at its time's end go back to the lobby: their game counts as it stood. */
    private void pullOut(Match match) {
        for (UUID id : match.players) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && inGame(match, id)) {
                player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "Time is up: your game counts as it stood.");
                pull(player);
            }
        }
    }

    /** A game of the round is over: its points. */
    private void settle(Match match, List<List<UUID>> places) {
        match.done = true;
        if (match.isFinal) {
            settleFinal(match, places);
            return;
        }
        Map<UUID, Integer> points = settings.points.ofGame(match.players, places, match.left, match.kills, factor);
        Map<UUID, Integer> place = CupPoints.places(places);
        int n = match.players.size();
        for (UUID id : match.players) {
            CupStandings.Entry entry = standings.get(id);
            if (entry == null) {
                continue;
            }
            int gained = points.get(id) == null ? 0 : points.get(id);
            Integer at = place.get(id);
            Integer kills = match.kills.get(id);
            entry.scored(round, gained);
            entry.played++;
            entry.kills += kills == null ? 0 : kills;
            entry.lastPlace = at == null ? n : at;
            if (at != null && at == 1 && !match.left.contains(id)) {
                entry.roundWins++;
            }
            roundPoints.put(id, gained);
            Player player = Bukkit.getPlayer(id);
            if (player != null && entry.status != CupStandings.Status.GONE) {
                player.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "Round " + (round + 1) + ": "
                        + (match.left.contains(id) ? ChatColor.RED + "you left your game, no points."
                        : ChatColor.WHITE + ordinal(entry.lastPlace) + ChatColor.GRAY + " of " + n + (kills != null && kills > 0
                        ? ", " + kills + (kills == 1 ? " kill" : " kills") : "") + ": " + ChatColor.YELLOW + "+" + gained + " points")
                        + ChatColor.GRAY + ". Wait for the others: /cup watch");
            }
        }
    }

    private void endRound() {
        String modeName = shortName(roundMode);
        List<Map.Entry<UUID, Integer>> best = new ArrayList<>(roundPoints.entrySet());
        best.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        List<String> bestNames = new ArrayList<>();
        for (Map.Entry<UUID, Integer> entry : best.subList(0, Math.min(3, best.size()))) {
            CupStandings.Entry player = standings.get(entry.getKey());
            if (player != null) {
                bestNames.add(ChatColor.WHITE + player.name + ChatColor.YELLOW + " +" + entry.getValue());
            }
        }
        round++;
        List<CupStandings.Entry> eliminated = new ArrayList<>();
        if (!cutDone && round == settings.rounds.size() - 1 && settings.rounds.size() > 1
                && standings.in().size() > settings.qualifiers) {
            cutDone = true;
            eliminated = standings.cut(settings.qualifiers);
        }
        String line = ChatColor.GOLD + "" + ChatColor.STRIKETHROUGH + "                                                ";
        List<CupStandings.Entry> ranked = standings.ranked();
        for (UUID id : alive()) {
            Player player = Bukkit.getPlayer(id);
            if (player == null) {
                continue;
            }
            player.sendMessage(line);
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "  RAGO CUP " + ChatColor.GRAY + "- round " + round + "/"
                    + settings.totalRounds() + " over: " + ChatColor.WHITE + modeName);
            if (!bestNames.isEmpty()) {
                player.sendMessage(ChatColor.GRAY + "  Best of the round: " + String.join(ChatColor.GRAY + ", ", bestNames));
            }
            for (int i = 0; i < Math.min(SIDEBAR_TOP, ranked.size()); i++) {
                CupStandings.Entry entry = ranked.get(i);
                player.sendMessage("  " + placeColour(i + 1) + (i + 1) + ". " + ChatColor.WHITE + entry.name + ChatColor.GRAY + " - "
                        + ChatColor.YELLOW + entry.points + ChatColor.GRAY + " pts");
            }
            CupStandings.Entry own = standings.get(id);
            if (own != null && own.status != CupStandings.Status.GONE) {
                Integer gained = roundPoints.get(id);
                player.sendMessage(ChatColor.GRAY + "  You: " + ChatColor.YELLOW + "#" + standings.rankOf(id) + ChatColor.GRAY
                        + " with " + ChatColor.YELLOW + own.points + ChatColor.GRAY + " points" + (gained != null ? " (+" + gained
                        + " this round)" : "") + ".");
            }
            if (eliminated.contains(own)) {
                player.sendMessage(ChatColor.RED + "  Cut: only the " + settings.qualifiers + " best play the last round. You are"
                        + " eliminated: you vote for it, and watch the final.");
            } else if (!eliminated.isEmpty() && own != null && own.status == CupStandings.Status.IN) {
                player.sendMessage(ChatColor.GREEN + "  Cut: you are in the " + settings.qualifiers + " best, on to the last round!");
            }
            player.sendMessage(ChatColor.GRAY + "  Next: " + (round >= settings.rounds.size() ? "the final" : "round " + (round + 1))
                    + ", in " + settings.breakSeconds + " seconds.");
            player.sendMessage(line);
        }
        breakBefore();
    }

    // --- The final ------------------------------------------------------------------------------

    private boolean isFinalist(UUID id) {
        for (CupStandings.Entry entry : finalists) {
            if (entry.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void startFinal() {
        // a finalist gone since the break: the next best who can play takes their place
        List<CupStandings.Entry> two = standings.finalists(id -> Bukkit.getPlayer(id) != null);
        if (two.size() < 2) {
            finish(two.isEmpty() ? null : two.get(0).id, null, "not two players left for a final");
            return;
        }
        finalists = two;
        phase = Phase.ROUND;
        matches.clear();
        roundPoints.clear();
        watchersSent = false;
        roundEnds = Long.MAX_VALUE;
        List<List<UUID>> sides = new ArrayList<>();
        for (CupStandings.Entry entry : two) {
            Player player = Bukkit.getPlayer(entry.id);
            free(player);
            sides.add(new ArrayList<>(Collections.singletonList(entry.id)));
        }
        Match match = new Match(roundMode, sides, false, true);
        matches.add(match);
        for (CupStandings.Entry entry : two) {
            Player player = Bukkit.getPlayer(entry.id);
            if (player != null) {
                player.sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + "THE FINAL", ChatColor.WHITE + "Win it to win the Rago Cup");
            }
        }
        launch(match);
    }

    /** The final has started: everyone of the cup in the lobby watches it, the server is told. */
    private void sendWatchers(Match match) {
        Player first = Bukkit.getPlayer(match.players.get(0));
        if (first == null) {
            return;
        }
        Set<UUID> watchers = new LinkedHashSet<>(alive());
        if (host != null) {
            watchers.add(host);
        }
        for (UUID id : watchers) {
            Player watcher = Bukkit.getPlayer(id);
            if (watcher != null && !match.players.contains(id) && lobby.state().isInLobby(watcher)
                    && !lobby.state().isInGame(watcher)) {
                lobby.spectating().command(watcher, new String[] {first.getName()});
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (RagoBots.isBot(player) || watchers.contains(player.getUniqueId())) {
                continue;
            }
            new ChatLine().text("[Rago Cup] ", "gold").text("The final is on: " + finalists.get(0).name + " against "
                    + finalists.get(1).name + ". ", "yellow").button("[WATCH THE FINAL]", "green", "/cup watch",
                    "Watch the final of the Rago Cup").send(player);
        }
    }

    private void settleFinal(Match match, List<List<UUID>> places) {
        UUID first = finalists.get(0).id;
        UUID second = finalists.get(1).id;
        UUID winner;
        if (match.left.contains(first) != match.left.contains(second)) {
            winner = match.left.contains(first) ? second : first;
        } else if (!places.isEmpty() && places.get(0).size() == 1 && match.players.contains(places.get(0).get(0))) {
            winner = places.get(0).get(0);
        } else {
            // a draw: the better of the standings wins
            winner = first;
        }
        UUID loser = winner.equals(first) ? second : first;
        CupStandings.Entry won = standings.get(winner);
        if (won != null && won.status == CupStandings.Status.GONE) {
            // left the cup during the final: the other one wins it
            UUID swap = winner;
            winner = loser;
            loser = swap;
        }
        finish(winner, loser, null);
    }

    /** The end of the cup: its podium, the rewards and the records; null winner: by the standings alone. */
    private void finish(UUID winner, UUID runnerUp, String why) {
        List<CupStandings.Entry> podium = standings.podium(winner, runnerUp);
        String line = ChatColor.GOLD + "" + ChatColor.STRIKETHROUGH + "                                                ";
        String[] medals = {ChatColor.GOLD + "" + ChatColor.BOLD + "1st", ChatColor.WHITE + "" + ChatColor.BOLD + "2nd",
            ChatColor.RED + "" + ChatColor.BOLD + "3rd"};
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (RagoBots.isBot(player)) {
                continue;
            }
            player.sendMessage(line);
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "  RAGO CUP " + ChatColor.GRAY + "- the podium"
                    + (why != null ? " (" + why + ")" : ""));
            for (int i = 0; i < podium.size(); i++) {
                CupStandings.Entry entry = podium.get(i);
                player.sendMessage("  " + medals[i] + ChatColor.GRAY + " - " + ChatColor.WHITE + entry.name + ChatColor.GRAY + " ("
                        + entry.points + " pts)");
            }
            if (contains(player.getUniqueId())) {
                CupStandings.Entry own = standings.get(player.getUniqueId());
                player.sendMessage(ChatColor.GRAY + "  You: " + ChatColor.YELLOW + "#" + placeInCup(podium, own) + ChatColor.GRAY
                        + " with " + own.points + " points, " + own.roundWins + (own.roundWins == 1 ? " round" : " rounds") + " won.");
            }
            player.sendMessage(line);
        }
        if (!podium.isEmpty()) {
            Player champion = Bukkit.getPlayer(podium.get(0).id);
            for (UUID id : alive()) {
                Player player = Bukkit.getPlayer(id);
                if (player != null && player != champion) {
                    player.sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + "RAGO CUP", ChatColor.WHITE + podium.get(0).name
                            + ChatColor.GRAY + " wins!");
                }
            }
            if (champion != null) {
                champion.sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + "CHAMPION!", ChatColor.WHITE + "You won the Rago Cup");
                champion.playSound(champion.getLocation(), Sound.LEVEL_UP, 1f, 1f);
            }
        }
        // the Network XP: each player who played a round, the podium more
        int[] podiumXp = {settings.xpWinner, settings.xpSecond, settings.xpThird};
        for (CupStandings.Entry entry : standings.ranked()) {
            if (entry.played > 0 || entry.byes > 0) {
                lobby.giveXp(settings.finalMode, entry.id, settings.xpPlayed, "Rago Cup");
            }
        }
        for (int i = 0; i < podium.size(); i++) {
            lobby.giveXp(settings.finalMode, podium.get(i).id, podiumXp[i], "Rago Cup " + (i == 0 ? "winner" : ordinal(i + 1)));
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("Europe/Paris"));
        List<String> names = new ArrayList<>();
        for (CupStandings.Entry entry : podium) {
            names.add(entry.name);
        }
        history.finished(new CupHistory.Cup(format.format(new Date()), hostName, standings.ranked().size(), names),
                standings.ranked(), podium);
        lobby.getLogger().info("Rago Cup over: " + String.join(", ", names));
        end();
    }

    /** The place of this player at the end: their place on the podium, else in the standings after it. */
    private int placeInCup(List<CupStandings.Entry> podium, CupStandings.Entry own) {
        int index = podium.indexOf(own);
        if (index >= 0) {
            return index + 1;
        }
        int place = podium.size();
        for (CupStandings.Entry entry : standings.ranked()) {
            if (!podium.contains(entry)) {
                place++;
                if (entry == own) {
                    return place;
                }
            }
        }
        return place;
    }

    // --- Stopping -------------------------------------------------------------------------------

    private void stop(CommandSender sender, boolean confirmed) {
        if (refuseUnlessManaging(sender)) {
            return;
        }
        UUID asker = sender instanceof Player ? ((Player) sender).getUniqueId() : null;
        if (!confirmed) {
            stopAsker = asker;
            sender.sendMessage(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "Stop the Rago Cup? No podium, no rewards;"
                    + " the games on play on as ordinary games.");
            if (sender instanceof Player) {
                new ChatLine().text("  ", "gray").button("[STOP THE CUP]", "red", "/cup stop confirm", "Stop the Rago Cup now")
                        .send((Player) sender);
            } else {
                sender.sendMessage("/cup stop confirm");
            }
            return;
        }
        toServer(ChatColor.GOLD + "[Rago Cup] " + ChatColor.RED + "The Rago Cup was stopped by "
                + (sender instanceof Player ? sender.getName() : "the server") + ChatColor.GRAY + ": no podium this time.");
        lobby.getLogger().info("Rago Cup stopped by " + sender.getName());
        end();
    }

    /** Stopped with the plugin: nothing written, nobody told but the log. */
    void shutdown() {
        if (phase != null) {
            lobby.getLogger().info("Rago Cup stopped with the plugin");
            end();
        }
    }

    /** No cup any more: the items go, the sidebars come back to the lobby's. */
    private void end() {
        Set<UUID> holders = new LinkedHashSet<>(given);
        if (host != null) {
            holders.add(host);
        }
        for (UUID id : holders) {
            takeItem(id);
        }
        phase = null;
        host = null;
        hostName = null;
        matches.clear();
        choices.clear();
        votes.clear();
        roundPoints.clear();
        finalists = Collections.emptyList();
        roundMode = null;
        stopAsker = null;
    }

    private void start(CommandSender sender) {
        if (refuseUnlessManaging(sender)) {
            return;
        }
        if (phase != Phase.REGISTRATION) {
            skip(sender);
            return;
        }
        if (standings.in().size() < 2) {
            sender.sendMessage(ChatColor.RED + "The Rago Cup needs 2 players at least to start.");
            return;
        }
        begin();
    }

    private void skip(CommandSender sender) {
        if (refuseUnlessManaging(sender)) {
            return;
        }
        if (phase == Phase.REGISTRATION) {
            start(sender);
        } else if (phase == Phase.BREAK) {
            phaseEnds = System.currentTimeMillis();
            warned = true;
            sender.sendMessage(ChatColor.GRAY + "The break is over: the round starts now.");
        } else {
            toCup(ChatColor.GOLD + "[Rago Cup] " + ChatColor.GRAY + "The host ends the round: the games still on count as they stand.",
                    null);
            roundEnds = System.currentTimeMillis();
        }
    }

    // --- Watching, standings, records -----------------------------------------------------------

    private void watch(Player player, String name) {
        if (phase != Phase.ROUND) {
            player.sendMessage(ChatColor.GRAY + "No game of the Rago Cup to watch right now.");
            return;
        }
        UUID target = null;
        if (name != null) {
            CupStandings.Entry entry = named(name);
            target = entry == null ? null : entry.id;
        } else {
            // the final, else the best of the standings still in a game
            for (CupStandings.Entry entry : standings.ranked()) {
                Match match = matchOf(entry.id);
                if (match != null && !match.done && inGame(match, entry.id)) {
                    target = entry.id;
                    break;
                }
            }
        }
        Player watched = target == null ? null : Bukkit.getPlayer(target);
        if (watched == null || !lobby.state().isInGame(watched)) {
            player.sendMessage(ChatColor.GRAY + (name != null ? name + " is not in a game of the cup now." : "No game of the cup to watch now."));
            return;
        }
        lobby.spectating().command(player, new String[] {watched.getName()});
    }

    private void top(CommandSender sender) {
        if (phase == null || standings == null) {
            sender.sendMessage(ChatColor.GRAY + "No Rago Cup right now. /cup history: the last ones.");
            return;
        }
        List<CupStandings.Entry> ranked = standings.ranked();
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Rago Cup" + ChatColor.GRAY + " - " + status());
        for (int i = 0; i < Math.min(10, ranked.size()); i++) {
            CupStandings.Entry entry = ranked.get(i);
            sender.sendMessage("  " + placeColour(i + 1) + (i + 1) + ". " + ChatColor.WHITE + entry.name + ChatColor.GRAY + " - "
                    + ChatColor.YELLOW + entry.points + ChatColor.GRAY + " pts, " + entry.roundWins + " won"
                    + (entry.status == CupStandings.Status.ELIMINATED ? ChatColor.RED + " (out)" : ""));
        }
        if (sender instanceof Player && contains(((Player) sender).getUniqueId())) {
            UUID id = ((Player) sender).getUniqueId();
            sender.sendMessage(ChatColor.GRAY + "  You: " + ChatColor.YELLOW + "#" + standings.rankOf(id) + ChatColor.GRAY + " with "
                    + standings.get(id).points + " points.");
        }
    }

    private void stats(CommandSender sender, String name) {
        Map.Entry<UUID, CupHistory.Record> found = null;
        Player online = Bukkit.getPlayerExact(name);
        if (online != null && history.of(online.getUniqueId()) != null) {
            found = new java.util.AbstractMap.SimpleEntry<>(online.getUniqueId(), history.of(online.getUniqueId()));
        } else if (!name.isEmpty()) {
            found = history.named(name);
        }
        if (found == null) {
            sender.sendMessage(ChatColor.GRAY + (name.isEmpty() ? "Usage: /cup stats <player>" : name + " has played no Rago Cup yet."));
            return;
        }
        CupHistory.Record record = found.getValue();
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Rago Cup" + ChatColor.GRAY + " - " + ChatColor.WHITE + record.name);
        sender.sendMessage(ChatColor.GRAY + "  Cups played: " + ChatColor.WHITE + record.cups + ChatColor.GRAY + ", won: "
                + ChatColor.GOLD + record.wins + ChatColor.GRAY + ", podiums: " + ChatColor.WHITE + record.podiums);
        sender.sendMessage(ChatColor.GRAY + "  Rounds won: " + ChatColor.WHITE + record.roundWins + ChatColor.GRAY + ", best total: "
                + ChatColor.YELLOW + record.bestTotal + ChatColor.GRAY + " points");
    }

    private void history(CommandSender sender) {
        List<CupHistory.Cup> cups = history.cups();
        if (cups.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "No Rago Cup played yet.");
            return;
        }
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "The last Rago Cups");
        for (CupHistory.Cup cup : cups.subList(0, Math.min(5, cups.size()))) {
            sender.sendMessage(ChatColor.GRAY + "  " + cup.date + ": " + ChatColor.GOLD + (cup.podium.isEmpty() ? "?" : cup.podium.get(0))
                    + ChatColor.GRAY + (cup.podium.size() > 1 ? ", " + String.join(", ", cup.podium.subList(1, cup.podium.size())) : "")
                    + " (" + cup.players + " players, hosted by " + cup.host + ")");
        }
    }

    /** The cup's item: the state of the cup and its buttons. */
    void info(Player player) {
        if (phase == null) {
            player.sendMessage(ChatColor.GRAY + "No Rago Cup right now." + (player.hasPermission(PERMISSION) ? " Host one with /cup host."
                    : " /cup history: the last ones."));
            return;
        }
        UUID id = player.getUniqueId();
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Rago Cup" + ChatColor.GRAY + " - " + status() + ChatColor.GRAY
                + " (hosted by " + hostName + ")");
        if (contains(id)) {
            CupStandings.Entry own = standings.get(id);
            player.sendMessage(ChatColor.GRAY + "  You: " + ChatColor.YELLOW + "#" + standings.rankOf(id) + ChatColor.GRAY + " with "
                    + ChatColor.YELLOW + own.points + ChatColor.GRAY + " points, " + own.roundWins + " won"
                    + (own.status == CupStandings.Status.ELIMINATED ? ChatColor.RED + ", eliminated" : "") + ChatColor.GRAY + ".");
        }
        ChatLine buttons = new ChatLine().text("  ", "gray").link("[STANDINGS]", "yellow", "/cup top", "The standings of the cup")
                .text(" ", "gray");
        if (phase == Phase.ROUND) {
            buttons.link("[WATCH]", "aqua", "/cup watch", "Watch a game of the cup").text(" ", "gray");
        }
        if (phase == Phase.BREAK && choices.size() > 1 && voters().contains(player)) {
            for (int i = 0; i < choices.size(); i++) {
                buttons.button("[" + shortName(choices.get(i)) + "]", "yellow", "/cup vote " + (i + 1), "Vote for "
                        + shortName(choices.get(i))).text(" ", "gray");
            }
        }
        if (contains(id)) {
            buttons.link("[LEAVE THE CUP]", "red", "/cup leave", "Leave the Rago Cup");
        } else if (registrationOpen()) {
            buttons.button("[JOIN]", "green", "/cup join", "Join the Rago Cup");
        }
        buttons.send(player);
        if (manages(player)) {
            new ChatLine().text("  Host: ", "gray").link(phase == Phase.REGISTRATION ? "[START NOW]" : phase == Phase.BREAK
                    ? "[START THE ROUND]" : "[END THE ROUND]", "green", phase == Phase.REGISTRATION ? "/cup start" : "/cup skip",
                    "Go on now").text(" ", "gray").link("[STOP]", "red", "/cup stop", "Stop the Rago Cup").send(player);
        }
    }

    /** "Round 2/5: Fireball Royale, starts in 0:32". */
    private String status() {
        if (phase == Phase.REGISTRATION) {
            return ChatColor.WHITE + "registration, " + registered() + "/" + settings.maxPlayers + " players, starts in "
                    + LobbyScoreboard.clock(secondsLeft(phaseEnds) * 1000L);
        }
        String what = round >= settings.rounds.size() ? "The final" : "Round " + (round + 1) + "/" + settings.totalRounds();
        String mode = roundMode != null ? shortName(roundMode) : "vote";
        if (phase == Phase.BREAK) {
            return ChatColor.WHITE + what + ": " + mode + ", starts in " + LobbyScoreboard.clock(secondsLeft(phaseEnds) * 1000L);
        }
        int on = 0;
        for (Match match : matches) {
            on += match.done ? 0 : 1;
        }
        return ChatColor.WHITE + what + ": " + mode + ", " + on + (on == 1 ? " game" : " games") + " on";
    }

    // --- The sidebar and the item ---------------------------------------------------------------

    /** The sidebar of a player of the cup (or its host) in the lobby: the round, the time, the standings; null for the others. */
    List<String> sidebar(UUID id) {
        if (phase == null || standings == null || !(contains(id) || id.equals(host))) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.GOLD + "" + ChatColor.BOLD + "RAGO CUP");
        if (phase == Phase.REGISTRATION) {
            lines.add(ChatColor.WHITE + "Registration: " + ChatColor.GREEN + LobbyScoreboard.clock(secondsLeft(phaseEnds) * 1000L));
            lines.add(ChatColor.WHITE + "Players: " + ChatColor.GREEN + registered() + ChatColor.GRAY + "/" + settings.maxPlayers);
            lines.add("");
            lines.add(ChatColor.WHITE + "Rounds: " + ChatColor.YELLOW + settings.totalRounds());
            lines.add(ChatColor.WHITE + "Final: " + ChatColor.YELLOW + shortName(lobby.settings().catalog().get(settings.finalMode)));
            lines.add("");
            lines.add(ChatColor.GRAY + "/cup for the buttons");
            return lines;
        }
        String what = round >= settings.rounds.size() ? "Final" : "Round " + (round + 1) + "/" + settings.totalRounds();
        lines.add(ChatColor.WHITE + what + (factor > 1 && round < settings.rounds.size() ? ChatColor.GOLD + " x" + factor : ""));
        lines.add(ChatColor.YELLOW + (roundMode != null ? shortName(roundMode) : "Vote: /cup vote"));
        if (phase == Phase.BREAK) {
            lines.add(ChatColor.WHITE + "Starts in: " + ChatColor.GREEN + LobbyScoreboard.clock(secondsLeft(phaseEnds) * 1000L));
        } else {
            int on = 0;
            for (Match match : matches) {
                on += match.done ? 0 : 1;
            }
            lines.add(ChatColor.WHITE + "Games on: " + ChatColor.GREEN + on);
        }
        lines.add("");
        List<CupStandings.Entry> ranked = standings.ranked();
        for (int i = 0; i < Math.min(SIDEBAR_TOP, ranked.size()); i++) {
            CupStandings.Entry entry = ranked.get(i);
            String name = entry.name.length() > 16 ? entry.name.substring(0, 16) : entry.name;
            lines.add(placeColour(i + 1) + "" + (i + 1) + ". " + (entry.status == CupStandings.Status.IN ? ChatColor.WHITE : ChatColor.GRAY)
                    + name + " " + ChatColor.YELLOW + entry.points);
        }
        CupStandings.Entry own = standings.get(id);
        if (own != null && own.status != CupStandings.Status.GONE) {
            lines.add("");
            lines.add(ChatColor.WHITE + "You: " + ChatColor.YELLOW + "#" + standings.rankOf(id) + ChatColor.GRAY + " - "
                    + ChatColor.YELLOW + own.points + " pts" + (own.status == CupStandings.Status.ELIMINATED ? ChatColor.RED + " out" : ""));
        }
        return lines;
    }

    static ItemStack item() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "Rago Cup" + ChatColor.GRAY + " (Right Click)");
        meta.setLore(Arrays.asList(ChatColor.GRAY + "Your place, the round, and", ChatColor.GRAY + "the buttons of the cup."));
        item.setItemMeta(meta);
        return item;
    }

    /**
     * The cup's item in the hotbar of its players (and its host) on the server whose last slot is
     * free: an item of another plugin there (the dye of an event) stays, the cup's comes after it.
     */
    private void giveItems() {
        Set<UUID> wanted = new LinkedHashSet<>(alive());
        if (host != null) {
            wanted.add(host);
        }
        for (UUID id : wanted) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                giveItem(player);
            }
        }
    }

    private void giveItem(Player player) {
        if (lobby.hotbarExtra(player.getUniqueId()) == null) {
            given.add(player.getUniqueId());
            lobby.setHotbarExtra(player, item(), this::info);
        }
    }

    /** The cup's item out of this player's hotbar (another plugin's item stays). */
    private void takeItem(UUID id) {
        given.remove(id);
        Player player = Bukkit.getPlayer(id);
        ItemStack extra = lobby.hotbarExtra(id);
        if (player != null && extra != null && extra.isSimilar(item())) {
            lobby.setHotbarExtra(player, null, null);
        }
    }

    // --- Helpers --------------------------------------------------------------------------------

    /** The players of the cup, in the games or eliminated. */
    private List<UUID> alive() {
        List<UUID> ids = new ArrayList<>();
        if (standings != null) {
            for (CupStandings.Entry entry : standings.ranked()) {
                ids.add(entry.id);
            }
        }
        return ids;
    }

    /** The players still in the games who are on the server. */
    private int presentIn() {
        int count = 0;
        for (CupStandings.Entry entry : standings.in()) {
            count += Bukkit.getPlayer(entry.id) != null ? 1 : 0;
        }
        return count;
    }

    /** The modes of these ids the lobby knows and a game plugin plays. */
    private List<String> playable(List<String> ids) {
        List<String> playable = new ArrayList<>();
        for (String id : ids) {
            GameMode mode = lobby.settings().catalog().get(id);
            if (mode != null && lobby.queues().isPlayable(id)) {
                playable.add(id);
            }
        }
        return playable;
    }

    /** True if the host of this mode starts its games with fewer players than it holds. */
    private boolean forcible(GameMode mode) {
        MatchHost host = lobby.queues().hostOf(mode.id());
        if (host == null) {
            return false;
        }
        List<List<QueueEntry>> teams = new ArrayList<>();
        for (int i = 0; i < mode.teams(); i++) {
            teams.add(new ArrayList<QueueEntry>());
        }
        teams.get(0).add(new QueueEntry(new UUID(0L, 0L), 0, 0L));
        try {
            return host.forcible(MatchProposal.forced(mode, teams));
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** The fewest players a game of this mode is played with in the cup. */
    private int minPlayers(GameMode mode) {
        if (!forcible(mode)) {
            return mode.playersPerMatch();
        }
        return Math.max(2, mode.playersPerTeam() > 1 ? mode.teams() : 2);
    }

    private int groupsFor(GameMode mode, int players) {
        return Math.max(1, CupGroups.sizes(players, mode.playersPerMatch(), minPlayers(mode), !forcible(mode)).size());
    }

    /** Copies of the round's map made during the break, so that its games start at once (one at a time). */
    private void warm(GameMode mode, int games) {
        if (mode == null) {
            return;
        }
        List<List<QueueEntry>> teams = new ArrayList<>();
        for (int i = 0; i < mode.teams(); i++) {
            teams.add(new ArrayList<QueueEntry>());
        }
        teams.get(0).add(new QueueEntry(new UUID(0L, 0L), 0, 0L));
        try {
            lobby.queues().mapReady(MatchProposal.forced(mode, teams));
        } catch (RuntimeException e) {
            lobby.getLogger().warning("Rago Cup: the map of " + mode.id() + " could not be prepared: " + e.getMessage());
        }
    }

    private static List<UUID> ids(List<CupStandings.Entry> entries) {
        List<UUID> ids = new ArrayList<>();
        for (CupStandings.Entry entry : entries) {
            ids.add(entry.id);
        }
        return ids;
    }

    private void tell(Match match, String message) {
        for (UUID id : match.players) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                player.sendMessage(message);
            }
        }
    }

    /** To every player of the cup and its host, but one (null: all). */
    private void toCup(String message, UUID but) {
        Set<UUID> ids = new LinkedHashSet<>(alive());
        if (host != null) {
            ids.add(host);
        }
        for (UUID id : ids) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && !id.equals(but)) {
                player.sendMessage(message);
            }
        }
    }

    private static void toServer(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!RagoBots.isBot(player)) {
                player.sendMessage(message);
            }
        }
    }

    private String shown(Player player) {
        Profiles profiles = lobby.profiles();
        return profiles == null ? player.getName() : profiles.names().shownName(player.getUniqueId(), player.getName());
    }

    /** "Fireball Royale" for "&aRago Cup: Fireball Royale". */
    static String shortName(GameMode mode) {
        if (mode == null) {
            return "?";
        }
        String name = ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', mode.name()));
        return name.startsWith("Rago Cup: ") ? name.substring("Rago Cup: ".length()) : name;
    }

    private static int secondsLeft(long until) {
        return (int) Math.max(0L, (until - System.currentTimeMillis() + 999L) / 1000L);
    }

    static String ordinal(int n) {
        int tens = n % 100;
        String suffix = tens >= 11 && tens <= 13 ? "th" : n % 10 == 1 ? "st" : n % 10 == 2 ? "nd" : n % 10 == 3 ? "rd" : "th";
        return n + suffix;
    }

    private static ChatColor placeColour(int place) {
        return place == 1 ? ChatColor.GOLD : place == 2 ? ChatColor.WHITE : place == 3 ? ChatColor.RED : ChatColor.GRAY;
    }
}
