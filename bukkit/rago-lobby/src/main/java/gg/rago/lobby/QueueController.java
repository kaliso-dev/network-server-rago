package gg.rago.lobby;

import gg.rago.game.GameMode;
import gg.rago.game.MatchProposal;
import gg.rago.game.Matchmaker;
import gg.rago.game.QueueEntry;
import gg.rago.lobby.api.MatchHost;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The local queues: the lobby's matchmaker and the game plugins that play each mode. Once a
 * second, the matches found are handed to their {@link MatchHost}. Main thread only.
 *
 * <p>A party queues as on Hypixel: only its leader joins, for everyone. A party that fills a whole
 * match (two in a 1v1, four in a 2v2) plays a private game against itself at once, which counts in
 * no stats; a party that fits in a team waits for the others, and plays in one team.
 *
 * <p>A player alone may wait in several queues ({@link Matchmaker#MAX_QUEUES} at most): the first
 * match found takes them out of all of them. They keep their place while they play a training
 * (a game whose host lets them go, {@link MatchHost#canLetGo}), from the lobby or joined from the
 * training itself: the match found takes them straight out of it.
 *
 * <p>This is the queue of the local test server, where the lobby and the games share one server.
 * On the network the same {@link Matchmaker} runs in the proxy (rago-proxy, jalon Ranked).
 */
final class QueueController {

    private final LobbySettings settings;
    private final LobbyState state;
    private final RagoLobby lobby;
    private final Logger logger;
    private final Matchmaker matchmaker;
    /** The category of FUN PRACTICE (categories: of config.yml). */
    static final String FUN_CATEGORY = "fun";
    private final Map<String, MatchHost> hosts = new HashMap<>();
    private final Map<String, Plugin> hostPlugins = new HashMap<>();
    /** Players already told that no arena is free, so that they are told once, not every second. */
    private final Set<UUID> toldNoArena = new HashSet<>();
    /** How long a duel or a party's private game waits for its map to be ready. */
    static final long DIRECT_WAIT_MILLIS = 30_000L;
    /** Duels and private games of parties waiting for their map: started as soon as it is ready. */
    private final List<DirectWait> waitingDirect = new ArrayList<>();
    private final Runnable onChange;
    private final PartyBook parties;
    /** The ELO of the players, for the ranked queues; null until the stats exist. */
    private StatsBook book;
    /** A player's 2v2 queue is told to the lobby once in this long at most. */
    static final long ANNOUNCE_PAUSE_MS = 60_000L;
    /** When each player's 2v2 queue was last told to the lobby. */
    /** The place of each player in the queues, from their ranks (PREMIUM+ before VIP before the others). */
    private java.util.function.ToIntFunction<UUID> priorities = id -> 0;
    /** Whether a player accepts to play with another in a queue not ranked (/settings: the opponent's ping). */
    private java.util.function.BiPredicate<UUID, UUID> accepts = (one, other) -> true;
    private final Map<UUID, Long> announcedAt = new HashMap<>();
    /** The parties choosing their teams before a private game of Bedwars Normal. */
    private final TeamRooms rooms;
    /** The ranked matches found held before their game: the vote for the map, the captains' draft. */
    private final List<Held> held = new ArrayList<>();
    /** classe: of config.yml: which ranked games start with a vote for the map, or a draft. */
    private PreGameSettings preGame = PreGameSettings.defaults();
    private final java.util.Random random = new java.util.Random();

    /** How the messages show the size of a mode: its own format: of config.yml ("1v3"), else the mode's. */
    private String format(GameMode mode) {
        ModeDisplay display = settings.display(mode.id());
        return display != null ? display.format() : mode.format();
    }

    QueueController(RagoLobby lobby, LobbySettings settings, LobbyState state, PartyBook parties, Runnable onChange) {
        this.lobby = lobby;
        this.settings = settings;
        this.state = state;
        this.parties = parties;
        this.logger = lobby.getLogger();
        this.matchmaker = new Matchmaker(settings.catalog().all(), settings.window());
        this.matchmaker.setPriorities(id -> priorities.applyAsInt(id));
        this.matchmaker.setAccepts((one, other) -> accepts.test(one, other));
        this.onChange = onChange;
        this.rooms = new TeamRooms(this, settings, state, parties, lobby);
    }

    /** The private games whose players choose their teams (Bedwars Normal). */
    TeamRooms rooms() {
        return rooms;
    }

    void setBook(StatsBook book) {
        this.book = book;
    }

    /** The player's ELO in this mode: what a ranked queue matches on. */
    int rating(UUID player, GameMode mode) {
        return book == null ? settings.defaultRating() : book.elo(player, mode.id());
    }

    // --- Hosts ----------------------------------------------------------------------------------

    boolean register(Plugin plugin, String modeId, MatchHost host) {
        if (settings.catalog().get(modeId) == null) {
            return false;
        }
        hosts.put(modeId, host);
        hostPlugins.put(modeId, plugin);
        logger.info("Mode " + modeId + " hosted by " + plugin.getName());
        onChange.run();
        return true;
    }

    void unregister(Plugin plugin) {
        List<String> closed = new ArrayList<>();
        for (Map.Entry<String, Plugin> entry : hostPlugins.entrySet()) {
            if (entry.getValue().equals(plugin)) {
                closed.add(entry.getKey());
            }
        }
        for (String modeId : closed) {
            hosts.remove(modeId);
            hostPlugins.remove(modeId);
            closeQueue(modeId);
        }
        if (!closed.isEmpty()) {
            onChange.run();
        }
    }

    /** The players of this player's party, 0 out of a party (for the Party category of the compass). */
    int partySize(Player player) {
        PartyBook.Party party = parties.together(player.getUniqueId());
        return party == null ? 0 : party.size();
    }

    /**
     * True if a game plugin plays this mode: its queue is open. A private game whose size follows
     * the party is open when one of the modes it plays is.
     */
    boolean isPlayable(String modeId) {
        if (hosts.containsKey(modeId)) {
            return true;
        }
        List<GameMode> targets = settings.privateRoutes().get(modeId);
        if (targets != null) {
            for (GameMode target : targets) {
                if (hosts.containsKey(target.id())) {
                    return true;
                }
            }
        }
        return false;
    }

    MatchHost hostOf(String modeId) {
        return hosts.get(modeId);
    }

    // --- Players --------------------------------------------------------------------------------

    /** True while the player belongs to a game. */
    boolean inGame(Player player) {
        return state.isInGame(player);
    }

    /** The player clicked a mode in the selector, or typed /queue: any map. */
    void join(Player player, GameMode mode) {
        join(player, mode, null);
    }

    /** Joins the mode's queue for this map (null: any map, the host chooses). */
    void join(Player player, GameMode mode, String map) {
        if (heldOf(player.getUniqueId()) != null) {
            player.sendMessage(ChatColor.GRAY + "Your ranked game starts in a moment.");
            return;
        }
        if (CupSettings.cupMode(mode.id())) {
            // a group of a round of the Rago Cup, which starts its games itself
            player.sendMessage(ChatColor.GRAY + mode.name() + ChatColor.GRAY + " is played only in the Rago Cup: /cup");
            return;
        }
        if (lobby.cup() != null && lobby.cup().holdsBack(player)) {
            return;
        }
        if (state.isInGame(player)) {
            if (!switchGame(player, mode, map) && !joinFromGame(player, mode, map)) {
                player.sendMessage(ChatColor.RED + "You are already in a game.");
            }
            return;
        }
        if (lobby.isFrozen(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You are frozen by the staff: you cannot join a game.");
            return;
        }
        if (rooms.handles(mode.id())) {
            // Bedwars Normal: the leader chooses the map, then everyone their team
            rooms.open(player, mode);
            return;
        }
        GameMode room = rooms.roomOfTarget(mode.id());
        if (room != null) {
            // its 4s or 2s (/queue bedwars-normal-4s): only from Bedwars Normal, with a party
            player.sendMessage(ChatColor.RED + mode.name() + ChatColor.RED + " " + format(mode) + " is played with your party: "
                    + "its leader clicks " + room.name() + ChatColor.RED + " in the Private games.");
            return;
        }
        if (settings.privateRoutes().containsKey(mode.id())) {
            joinPrivate(player, mode, map);
            return;
        }
        GameMode route = privateRouteOf(mode.id());
        if (route != null) {
            // FFA Archway's game (/queue ffa-archway-partie): only from FFA Archway, with a party
            player.sendMessage(ChatColor.RED + mode.name() + ChatColor.RED + " is played with your party: its leader clicks "
                    + route.name() + ChatColor.RED + " in the Private games.");
            return;
        }
        if (!isPlayable(mode.id())) {
            player.sendMessage(ChatColor.GRAY + mode.name() + ChatColor.GRAY + " is coming soon.");
            return;
        }
        if (lobby.bots() != null && lobby.bots().settings().solo(mode.id())) {
            joinAgainstBot(player, mode, map);
            return;
        }
        PartyBook.Party party = parties.together(player.getUniqueId());
        if (party != null) {
            joinTogether(player, party, mode, map);
            return;
        }
        if (bannedFromRanked(player, mode, null)) {
            return;
        }
        Matchmaker.JoinResult result = matchmaker.join(player.getUniqueId(), mode.id(), rating(player.getUniqueId(), mode),
                System.currentTimeMillis(), map);
        joined(player, mode, map, result, false);
    }

    /**
     * A mode a player alone plays against a RagoBot that comes by itself (Block Method 1v1, the
     * owner's ask of 28/11; ragobot.seul of config.yml): not with a party; the game starts at once
     * on the map chosen (as soon as its copy is ready), a practice counted in no stats.
     */
    private void joinAgainstBot(Player player, GameMode mode, String map) {
        if (parties.together(player.getUniqueId()) != null) {
            player.sendMessage(ChatColor.RED + ChatColor.stripColor(mode.name()) + " is played alone against "
                    + BotSettings.NAME + ": leave your party first (/p leave).");
            return;
        }
        Player bot = lobby.bots().joinFor(player);
        if (bot == null) {
            return;
        }
        long now = System.currentTimeMillis();
        List<List<QueueEntry>> teams = new ArrayList<>();
        teams.add(new ArrayList<>(Collections.singletonList(new QueueEntry(player.getUniqueId(), settings.defaultRating(), now, map))));
        teams.add(new ArrayList<>(Collections.singletonList(new QueueEntry(bot.getUniqueId(), settings.defaultRating(), now, map))));
        player.sendMessage(ChatColor.AQUA + BotSettings.NAME + ChatColor.GRAY + " comes for your " + mode.name()
                + ChatColor.GRAY + (map == null ? "" : " on " + ChatColor.WHITE + map + ChatColor.GRAY) + ".");
        if (!startDirect(new MatchProposal(mode, teams), true, true) && bot.isOnline()) {
            // no game (no map for it): its RagoBot goes at once
            bot.kickPlayer(BotSettings.NAME + " left");
        }
    }

    /** Tells a player alone what joining this queue did; inGame: from their training, or from a game they watch. */
    private void joined(Player player, GameMode mode, String map, Matchmaker.JoinResult result, boolean inGame) {
        UUID id = player.getUniqueId();
        switch (result) {
            case JOINED:
            case SWITCHED:
            case ALSO:
                toldNoArena.remove(id);
                boolean also = result == Matchmaker.JoinResult.ALSO && !Matchmaker.alone(mode);
                player.sendMessage(ChatColor.GREEN + (also ? "You also joined" : "You joined") + " the queue for " + mode.name()
                        + ChatColor.GREEN + (map == null ? "" : " on " + ChatColor.WHITE + map + ChatColor.GREEN) + " ("
                        + format(mode) + ", " + matchmaker.waiting(mode.id()) + " waiting)."
                        + (!mode.ranked() && priorities.applyAsInt(id) > 0 ? ChatColor.AQUA + " Priority queue." : ""));
                PlayerStats profile = lobby.profiles() == null ? null : lobby.profiles().of(player);
                if (!mode.ranked() && !Matchmaker.alone(mode) && profile != null && profile.maxPing() != OpponentPing.ANY) {
                    player.sendMessage(ChatColor.GRAY + "Only players with a ping up to " + profile.maxPing() + " ms (/settings).");
                }
                int queues = matchmaker.queuesOf(id).size();
                if (inGame && state.isWatching(id)) {
                    player.sendMessage(ChatColor.GRAY + "Keep spectating: the game found takes you out of the game you watch"
                            + (queues > 1 ? ", the first of your " + queues + " queues." : "."));
                } else if (inGame) {
                    player.sendMessage(ChatColor.GRAY + "Keep training: the game found takes you out of the training"
                            + (queues > 1 ? ", the first of your " + queues + " queues." : "."));
                } else if (also) {
                    player.sendMessage(ChatColor.GRAY + "You wait in " + queues + " queues: the first game found takes you.");
                }
                announceTeam(player, Collections.singletonList(id), mode);
                onChange.run();
                break;
            case ALREADY_WAITING:
                player.sendMessage(ChatColor.GRAY + "You are already in this queue.");
                break;
            case TOO_MANY_QUEUES:
                player.sendMessage(ChatColor.RED + "You already wait in " + Matchmaker.MAX_QUEUES
                        + " queues: leave one first (click it again in the menu).");
                break;
            default:
                player.sendMessage(ChatColor.RED + "This mode does not exist.");
                break;
        }
    }

    /**
     * A player in a training asks for a mode played against others: they wait in its queue while
     * they train on, the match found takes them out of the training ({@link MatchHost#canLetGo}).
     * False when this does not apply (a mode played alone, a game that keeps its players): the
     * player stays in their game, and out of the queue.
     */
    private boolean joinFromGame(Player player, GameMode mode, String map) {
        UUID id = player.getUniqueId();
        // a ranked mode played alone (Ghost Ranked) goes through its queue, so that it is rated
        if (Matchmaker.alone(mode) && !mode.ranked() || settings.privateRoutes().containsKey(mode.id()) || !canLetGo(player)) {
            return false;
        }
        if (lobby.isFrozen(id)) {
            player.sendMessage(ChatColor.RED + "You are frozen by the staff: you cannot join a game.");
        } else if (!isPlayable(mode.id())) {
            player.sendMessage(ChatColor.GRAY + mode.name() + ChatColor.GRAY + " is coming soon.");
        } else if (parties.together(id) != null) {
            Parties.boxed(player, ChatColor.RED + "Your party joins a queue from the lobby: /spawn first.");
        } else if (!bannedFromRanked(player, mode, null)) {
            joined(player, mode, map, matchmaker.join(id, mode.id(), rating(id, mode), System.currentTimeMillis(), map), true);
        }
        return true;
    }

    /**
     * A player in a game asks for a mode played alone (a training's Trainings menu): they go straight
     * from their game into a game of that mode, without the lobby in between, when the host of their
     * game lets them go ({@link MatchHost#letGo}). False when this does not apply (a mode of several
     * players, a game that keeps its players): the player stays in their game. Map: the one chosen
     * (null: any); in a mode that offers a choice of maps (Bed Rush), a map, or any, from a game of
     * that mode starts a new game of it, on that map.
     */
    private boolean switchGame(Player player, GameMode mode, String map) {
        UUID id = player.getUniqueId();
        String from = state.gameOf(id);
        MatchHost host = hosts.get(mode.id());
        // a ranked mode played alone (Ghost Ranked) is not switched to: started so, it would not be rated
        if (from == null || !hosts.containsKey(from) || host == null || !Matchmaker.alone(mode) || mode.ranked()
                || settings.privateRoutes().containsKey(mode.id()) || lobby.isFrozen(id) || !isPlayable(mode.id())) {
            return false;
        }
        if (mode.id().equals(from) && mapsOf(mode).size() < 2) {
            player.closeInventory();
            player.sendMessage(ChatColor.GRAY + "You are already playing " + mode.name() + ChatColor.GRAY + ".");
            return true;
        }
        MatchProposal match = new MatchProposal(mode, Collections.singletonList(Collections.singletonList(
                new QueueEntry(id, settings.defaultRating(), System.currentTimeMillis(), map))));
        if (!ready(host, match)) {
            player.sendMessage(ChatColor.GRAY + "This mode is being prepared: try again in a moment.");
            return true;
        }
        if (!release(player)) {
            return false;
        }
        // the queues the player waits in stay: they keep their place from a training to another
        forgetWaiting(Collections.singleton(id));
        lobby.enterGame(player, mode.id());
        state.markUnrated(id);
        state.setOpponents(id, Collections.<UUID>emptyList());
        boolean started;
        try {
            started = host.start(match);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The mode " + mode.id() + " could not start a game", e);
            started = false;
        }
        if (started) {
            queuesDuring(player, false);
        } else {
            // back to the lobby: the game the player left is over for them
            lobby.cancelGame(player);
            player.sendMessage(ChatColor.GRAY + "No free arena right now: try again in a moment.");
        }
        onChange.run();
        return true;
    }

    /**
     * True if this player left a ranked game lately and this mode is ranked: its queue is closed to
     * them for a while (told to them, or to the leader of their party who asked).
     */
    private boolean bannedFromRanked(Player player, GameMode mode, Player leader) {
        if (!mode.ranked()) {
            return false;
        }
        long left = lobby.rankedBans().left(player.getUniqueId(), System.currentTimeMillis());
        if (left <= 0) {
            return false;
        }
        if (leader == null) {
            player.sendMessage(ChatColor.RED + "You left a ranked game: you can join a ranked queue again in "
                    + RankedBans.clock(left) + ".");
        } else {
            Parties.boxed(leader, ChatColor.RED + player.getName() + " left a ranked game: your party can join a ranked queue"
                    + " again in " + RankedBans.clock(left) + ".");
        }
        return true;
    }

    /** True if the player plays a game that would let them go at once for another one (a training). */
    boolean canLetGo(Player player) {
        String from = state.gameOf(player.getUniqueId());
        MatchHost host = from == null ? null : hosts.get(from);
        if (host == null) {
            return false;
        }
        try {
            return host.canLetGo(player);
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "The mode " + from + " could not tell if it lets a player go", e);
            return false;
        }
    }

    /**
     * The player's game lets them go for another one (a training, {@link MatchHost#letGo}): they
     * belong to no game, where they stand, until the next one starts. False if it keeps them.
     */
    private boolean release(Player player) {
        String from = state.gameOf(player.getUniqueId());
        MatchHost host = from == null ? null : hosts.get(from);
        boolean free;
        try {
            free = host != null && host.letGo(player);
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "The mode " + from + " could not let a player go", e);
            free = false;
        }
        if (free) {
            lobby.betweenGames(player);
        }
        return free;
    }

    /**
     * The player started a game of a mode played alone while waiting in other queues: they keep
     * their place while the game lets them go for the match found (a training), else they leave
     * the queues. tellKept: say so when they keep it.
     */
    private void queuesDuring(Player player, boolean tellKept) {
        UUID id = player.getUniqueId();
        List<GameMode> waiting = matchmaker.queuesOf(id);
        if (waiting.isEmpty()) {
            return;
        }
        if (canLetGo(player)) {
            if (tellKept) {
                player.sendMessage(ChatColor.GRAY + "You keep your place in the " + queuesFor(waiting, ChatColor.GRAY)
                        + ": the game found takes you out of the training.");
            }
            return;
        }
        matchmaker.leave(id);
        toldNoArena.remove(id);
        player.sendMessage(ChatColor.GRAY + "You left the " + queuesFor(waiting, ChatColor.GRAY)
                + ": you keep your place in a queue during a training only.");
        onChange.run();
    }

    /** "queue for Sumo", "queues for Sumo and Bridge": each name followed by this colour. */
    static String queuesFor(List<GameMode> modes, ChatColor colour) {
        StringBuilder text = new StringBuilder(modes.size() == 1 ? "queue for " : "queues for ");
        for (int i = 0; i < modes.size(); i++) {
            if (i > 0) {
                text.append(i == modes.size() - 1 ? " and " : ", ");
            }
            text.append(modes.get(i).name()).append(colour);
        }
        return text.toString();
    }

    /**
     * Puts the player alone in the queue of this mode without a word (a game plugin's own way in:
     * an event hosted with /host, a mode hidden from the selector). False when the player is in a
     * game, frozen, or the mode is not played.
     */
    boolean enter(Player player, GameMode mode) {
        if (state.isInGame(player) || lobby.isFrozen(player.getUniqueId()) || !isPlayable(mode.id())) {
            return false;
        }
        Matchmaker.JoinResult result = matchmaker.join(player.getUniqueId(), mode.id(), rating(player.getUniqueId(), mode),
                System.currentTimeMillis(), null);
        if (result == Matchmaker.JoinResult.JOINED || result == Matchmaker.JoinResult.SWITCHED
                || result == Matchmaker.JoinResult.ALSO) {
            toldNoArena.remove(player.getUniqueId());
            onChange.run();
            return true;
        }
        return result == Matchmaker.JoinResult.ALREADY_WAITING;
    }

    /**
     * A private game whose size follows the party: the party plays the mode of the list made for
     * its size (two players: a 1v1, four: a 2v2...), against itself, in no stats.
     */
    private void joinPrivate(Player player, GameMode mode, String map) {
        PartyBook.Party party = parties.together(player.getUniqueId());
        if (party == null) {
            Parties.boxed(player, ChatColor.LIGHT_PURPLE + mode.name() + ChatColor.LIGHT_PURPLE
                    + " is played with your party: invite your friends with " + ChatColor.WHITE + "/party invite <name>"
                    + ChatColor.LIGHT_PURPLE + ", then click again. The size of the game follows the party.");
            return;
        }
        if (!party.isLeader(player.getUniqueId())) {
            Parties.boxed(player, ChatColor.RED + "Only the party leader can start a private game.");
            return;
        }
        List<Player> players = new ArrayList<>();
        for (UUID id : party.members()) {
            Player member = Bukkit.getPlayer(id);
            if (member == null || !state.isInLobby(member) || state.isInGame(member)) {
                Parties.boxed(player, ChatColor.RED + (member == null ? "A player of your party" : member.getName())
                        + " is not in the lobby: your party cannot start a game.");
                return;
            }
            players.add(member);
        }
        GameMode chosen = null;
        List<String> sizes = new ArrayList<>();
        boolean free = false;
        for (GameMode target : settings.privateRoutes().get(mode.id())) {
            if (hosts.containsKey(target.id())) {
                free |= eachForThemselves(target);
                sizes.add(eachForThemselves(target) ? "2 to " + target.playersPerMatch() : String.valueOf(target.playersPerMatch()));
                if (chosen == null && takesParty(target, players.size())) {
                    chosen = target;
                }
            }
        }
        if (chosen == null) {
            Parties.boxed(player, ChatColor.RED + (sizes.isEmpty() ? mode.name() + ChatColor.RED + " is coming soon."
                    : "Your party has " + players.size() + " players: " + mode.name() + ChatColor.RED + " is played with "
                    + String.join(", ", sizes) + (free ? " players." : " players, two teams of the same size.")));
            return;
        }
        if (botRefuses(player, party, chosen)) {
            return;
        }
        // from the Private games: the practice of the mode (the top bridge without rounds)
        startPrivate(party, players, chosen, map, true);
    }

    /**
     * The private game (parties-privees) whose hidden mode this is, played only from it (FFA
     * Archway, for its game ffa-archway-partie); null for another mode.
     */
    private GameMode privateRouteOf(String modeId) {
        ModeDisplay display = settings.display(modeId);
        if (display == null || !display.hidden()) {
            return null;
        }
        for (Map.Entry<String, List<GameMode>> route : settings.privateRoutes().entrySet()) {
            for (GameMode target : route.getValue()) {
                ModeDisplay from = settings.display(route.getKey());
                if (target.id().equals(modeId) && from != null) {
                    return from.mode();
                }
            }
        }
        return null;
    }

    /**
     * True for a mode of more than two teams of one player each: a free for all (FFA Archway in
     * the Private games, the owner's choice of 23/11), which a party plays each for themselves.
     */
    static boolean eachForThemselves(GameMode mode) {
        return mode.teams() > 2 && mode.playersPerTeam() == 1;
    }

    /**
     * True if a party of this size plays this mode of a private game (parties-privees): a free for
     * all from 2 players to as many as its teams, one in each; another mode at its exact size.
     */
    static boolean takesParty(GameMode target, int size) {
        if (eachForThemselves(target)) {
            return size >= 2 && size <= target.playersPerMatch();
        }
        return target.playersPerMatch() == size;
    }

    /** The leader queues the party: a private game if it fills the match, else the queue, in one team. */
    private void joinTogether(Player leader, PartyBook.Party party, GameMode mode, String map) {
        if (!party.isLeader(leader.getUniqueId())) {
            Parties.boxed(leader, ChatColor.RED + "Only the party leader can join a queue.");
            return;
        }
        if (botRefuses(leader, party, mode)) {
            return;
        }
        List<Player> players = new ArrayList<>();
        for (UUID id : party.members()) {
            Player member = Bukkit.getPlayer(id);
            if (member == null || !state.isInLobby(member) || state.isInGame(member)) {
                Parties.boxed(leader, ChatColor.RED + (member == null ? "A player of your party" : member.getName())
                        + " is not in the lobby: your party cannot join a queue.");
                return;
            }
            if (lobby.isFrozen(id)) {
                Parties.boxed(leader, ChatColor.RED + member.getName() + " is frozen by the staff: your party cannot join a queue.");
                return;
            }
            players.add(member);
        }
        if (mode.teams() >= 2 && players.size() == mode.playersPerMatch()) {
            startPrivate(party, players, mode, map, false);
            return;
        }
        GameMode fun = funTogether(mode, players.size());
        if (fun != null) {
            // FUN PRACTICE: the party plays it alone, at once
            startPrivate(party, players, fun, fun == mode ? map : null, false);
            return;
        }
        if (mode.teams() == 1 && mode.playersPerTeam() == 1 && players.size() > 1) {
            // a free for all, the invis practice, a training: the party goes in together, one after
            // the other, so that an open game or a practice waiting for its players takes them all
            long now = System.currentTimeMillis();
            for (Player member : players) {
                startDirect(new MatchProposal(mode, Collections.singletonList(Collections.singletonList(
                        new QueueEntry(member.getUniqueId(), settings.defaultRating(), now, map, party.id())))), false);
            }
            return;
        }
        if (BotSettings.ROTATION_MODES.contains(mode.id()) && players.size() == mode.playersPerMatch() - 1
                && RagoBots.botOf(party) == null) {
            // the Rotation 2v2 of a party of three (Abel, 29/11): RagoBot is the fourth player
            Parties.boxed(leader, ChatColor.YELLOW + mode.name() + ChatColor.YELLOW + " is for a party of three with "
                    + ChatColor.GRAY + BotSettings.NAME + ChatColor.YELLOW + ": " + ChatColor.WHITE + "/p invite "
                    + BotSettings.NAME + ChatColor.YELLOW + " first, then pick the mode again.");
            return;
        }
        if (players.size() > mode.playersPerTeam()) {
            Parties.boxed(leader, ChatColor.RED + "Your party has " + players.size() + " players: too many for "
                    + mode.name() + ChatColor.RED + " (" + format(mode) + ").");
            return;
        }
        for (Player member : players) {
            if (bannedFromRanked(member, mode, leader)) {
                return;
            }
        }
        Map<UUID, Integer> ratings = new LinkedHashMap<>();
        for (Player member : players) {
            ratings.put(member.getUniqueId(), rating(member.getUniqueId(), mode));
        }
        Matchmaker.JoinResult result = matchmaker.joinParty(party.id(), ratings, mode.id(), System.currentTimeMillis(), map);
        switch (result) {
            case JOINED:
            case SWITCHED:
                for (Player member : players) {
                    toldNoArena.remove(member.getUniqueId());
                    member.sendMessage(ChatColor.GREEN + "Your party joined the queue for " + mode.name() + ChatColor.GREEN
                            + (map == null ? "" : " on " + ChatColor.WHITE + map + ChatColor.GREEN) + " ("
                            + format(mode) + ", " + matchmaker.waiting(mode.id()) + " waiting)."
                            + (mode.teams() > 1 ? " You will play in the same team." : ""));
                }
                announceTeam(leader, party.members(), mode);
                onChange.run();
                break;
            case ALREADY_WAITING:
                leader.sendMessage(ChatColor.GRAY + "Your party is already in this queue.");
                break;
            case PARTY_TOO_BIG:
                leader.sendMessage(ChatColor.RED + "Your party is too big for this mode.");
                break;
            default:
                leader.sendMessage(ChatColor.RED + "This mode does not exist.");
                break;
        }
    }

    /**
     * FUN PRACTICE is played with the party (the owner, 28/11, evening: "Tout les mods fun practice
     * peuvent et doivent se jouer en party"): a party that does not fill a mode of it plays it
     * alone, at once, in teams as even as can be (a party of 3 in a 2v2: 2 against 1); one too big
     * for it, the smallest mode of its item that takes it (a party of 4 in CTF The Bridge 1v1: the
     * 2v2). Null: not a mode of FUN PRACTICE (or a hidden one, for the bots of the CI), or none of
     * its item for this many: the party goes on as in the other modes.
     */
    private GameMode funTogether(GameMode mode, int size) {
        ModeDisplay display = settings.display(mode.id());
        if (display == null || display.hidden() || !FUN_CATEGORY.equals(display.category())) {
            return null;
        }
        List<GameMode> choices = new ArrayList<>();
        choices.add(mode);
        if (display.group() != null) {
            for (ModeDisplay sibling : settings.modesOfGroup(display.group())) {
                if (!sibling.hidden() && !sibling.mode().id().equals(mode.id()) && hosts.containsKey(sibling.mode().id())) {
                    choices.add(sibling.mode());
                }
            }
        }
        return funTogether(choices, size);
    }

    /**
     * The mode of FUN PRACTICE a party of this size plays alone: the first of these (the one
     * clicked) if it takes it, else the smallest of the others that does; null if none. Where the
     * one clicked would play in uneven teams, a mode of its item the party fills, if there is one
     * (the owner, 28/11, night: a party of 3 in the Fireball Fight 2v2 plays the 1v1v1, not two
     * against one).
     */
    static GameMode funTogether(List<GameMode> choices, int size) {
        if (choices.isEmpty() || size < 2) {
            return null;
        }
        GameMode clicked = choices.get(0);
        if (takesFunParty(clicked, size)) {
            if (clicked.teams() >= 2 && size % clicked.teams() != 0) {
                for (GameMode choice : choices) {
                    if (choice != clicked && choice.playersPerMatch() == size && takesFunParty(choice, size)) {
                        return choice;
                    }
                }
            }
            return clicked;
        }
        GameMode best = null;
        for (GameMode choice : choices) {
            if (takesFunParty(choice, size) && (best == null || choice.playersPerMatch() < best.playersPerMatch())) {
                best = choice;
            }
        }
        return best;
    }

    /**
     * True if a party of this size plays this mode alone: two teams or more, one player in two of
     * them at least. A mode of one team of several players, which its game plays each for
     * themselves (the Fireball Fight 1v1v1 and 1v1v1v1, the owner, 28/11: "Oui 1v1 1v1v1 ou meme
     * 1v1v1v1 et meme par team quand les joueurs lance en party"), a party of its size only: its
     * team is full or the game cannot start, and a smaller party plays a smaller size of its item.
     */
    static boolean takesFunParty(GameMode mode, int size) {
        if (mode.teams() == 1) {
            return mode.playersPerTeam() >= 2 && size == mode.playersPerTeam();
        }
        return mode.teams() >= 2 && size >= 2 && size <= mode.playersPerMatch();
    }

    /**
     * RagoBot plays only its modes (ragobot.modes), never ranked: a party with it is told so, and
     * stays out of the queue. False when the party may go.
     */
    private boolean botRefuses(Player leader, PartyBook.Party party, GameMode mode) {
        if (RagoBots.botOf(party) == null) {
            return false;
        }
        BotSettings bot = lobby.bots() == null ? null : lobby.bots().settings();
        if (mode.ranked()) {
            Parties.boxed(leader, ChatColor.GRAY + BotSettings.NAME + ChatColor.RED + " never plays ranked: "
                    + ChatColor.WHITE + "/p kick " + BotSettings.NAME + ChatColor.RED + " first.");
            return true;
        }
        if (bot == null || !bot.plays(mode.id())) {
            Parties.boxed(leader, ChatColor.GRAY + BotSettings.NAME + ChatColor.RED + " plays "
                    + (bot == null ? "no mode" : bot.modeNames) + " only: " + ChatColor.WHITE + "/p kick "
                    + BotSettings.NAME + ChatColor.RED + " to play " + mode.name() + ChatColor.RED + ".");
            return true;
        }
        return false;
    }

    /**
     * A team of a 2v2 joined its queue (a player alone, or a party): the rest of the lobby (not in a
     * queue nor a game) is told,
     * "Sofiene's team is queuing Bed fight 2v2 [JOIN NOW]", and the button joins the same queue,
     * so that the match is found sooner (a player alone gets a teammate there). Once a minute at
     * most for each player.
     */
    private void announceTeam(Player leader, Collection<UUID> team, GameMode mode) {
        if (mode.teams() != 2 || mode.playersPerTeam() != 2) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = announcedAt.get(leader.getUniqueId());
        if (last != null && now - last < ANNOUNCE_PAUSE_MS) {
            return;
        }
        announcedAt.put(leader.getUniqueId(), now);
        String json = teamQueueLine(leader.getName(), ChatColor.stripColor(mode.name()), mode.id());
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (!team.contains(other.getUniqueId()) && state.isInLobby(other) && !state.isInGame(other)
                    && queueOf(other) == null) {
                // clickable through the vanilla /tellraw, as the duel buttons: names are letters, digits and _
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + other.getName() + " " + json);
            }
        }
    }

    /** The JSON of "Sofiene's team is queuing Bed fight 2v2 [JOIN NOW]", the button running /queue of the mode. */
    static String teamQueueLine(String leader, String modeName, String modeId) {
        String mode = modeName.replace("\\", "").replace("\"", "");
        return "[\"\",{\"text\":\"" + leader + "'s team\",\"color\":\"green\"},"
                + "{\"text\":\" is queuing \",\"color\":\"gray\"},{\"text\":\"" + mode + "\",\"color\":\"white\"},"
                + "{\"text\":\" \"},{\"text\":\"[JOIN NOW]\",\"color\":\"green\",\"bold\":true,"
                + "\"clickEvent\":{\"action\":\"run_command\",\"value\":\"/queue " + modeId + "\"},"
                + "\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"Join the queue of " + mode + "\"}}]";
    }

    /**
     * The party fills the match: a private game between its players, teams dealt in turn, counted
     * nowhere; from the Private games (parties-privees), the practice of the mode.
     */
    private void startPrivate(PartyBook.Party party, List<Player> players, GameMode mode, String map, boolean practice) {
        // with RagoBot, the game counts as one against a player (stats, XP), never in the ELO; its
        // practice, as every practice, in nothing
        boolean counted = !practice && RagoBots.botOf(party) != null;
        long now = System.currentTimeMillis();
        List<List<QueueEntry>> teams = new ArrayList<>();
        List<List<String>> names = new ArrayList<>();
        for (int t = 0; t < mode.teams(); t++) {
            teams.add(new ArrayList<>());
        }
        // one team that its game plays each for themselves (the Fireball Fight 1v1v1): "A vs B vs C"
        int shown = mode.teams() == 1 ? players.size() : mode.teams();
        for (int s = 0; s < shown; s++) {
            names.add(new ArrayList<>());
        }
        for (int i = 0; i < players.size(); i++) {
            Player member = players.get(i);
            teams.get(i % mode.teams()).add(new QueueEntry(member.getUniqueId(), settings.defaultRating(), now, map, party.id()));
            names.get(i % shown).add(member.getName());
        }
        List<String> sides = new ArrayList<>();
        for (List<String> side : names) {
            if (!side.isEmpty()) {
                sides.add(String.join(" and ", side));
            }
        }
        for (Player member : players) {
            member.sendMessage(ChatColor.LIGHT_PURPLE + (counted ? "Game of your party in " : "Private game of your party in ")
                    + mode.name() + ChatColor.LIGHT_PURPLE + ": " + ChatColor.WHITE
                    + String.join(ChatColor.LIGHT_PURPLE + " vs " + ChatColor.WHITE, sides) + ChatColor.LIGHT_PURPLE
                    + (counted ? ". It counts in your stats, never in the ELO." : ". It counts in no stats."));
        }
        // a free for all: one player in each team, the others empty; a party of FUN PRACTICE smaller
        // than its mode: its teams as even as can be
        boolean full = players.size() == mode.playersPerMatch();
        startDirect(eachForThemselves(mode) || !full ? MatchProposal.withChosenTeams(mode, teams) : new MatchProposal(mode, teams),
                !counted, practice);
    }

    /**
     * The players of a party changed (one joined, left, was kicked, the party was disbanded or
     * transferred): those who waited, with their party or alone, leave the queue.
     */
    void partyChanged(Collection<UUID> players) {
        rooms.partyChanged(players);
        for (UUID id : players) {
            List<GameMode> waiting = matchmaker.queuesOf(id);
            if (waiting.isEmpty()) {
                continue;
            }
            List<UUID> together = matchmaker.partyOf(id);
            matchmaker.leave(id);
            for (UUID member : together) {
                toldNoArena.remove(member);
                Player online = Bukkit.getPlayer(member);
                if (online != null) {
                    online.sendMessage(ChatColor.GRAY + "The party changed: "
                            + (together.size() > 1 ? "your party left" : "you left") + " the "
                            + queuesFor(waiting, ChatColor.GRAY) + ".");
                }
            }
            onChange.run();
        }
    }

    /**
     * The maps a player may choose from for this mode, as its host offers them: empty when the mode
     * has no host, or offers no choice.
     */
    List<String> mapsOf(GameMode mode) {
        MatchHost host = hosts.get(mode.id());
        if (host == null) {
            return new ArrayList<>();
        }
        try {
            List<String> maps = host.maps(mode);
            return maps == null ? new ArrayList<>() : new ArrayList<>(maps);
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "The mode " + mode.id() + " could not list its maps", e);
            return new ArrayList<>();
        }
    }

    /** Where each player stands in the queues: the ranks of the web store first. */
    void setPriorities(java.util.function.ToIntFunction<UUID> priorities) {
        this.priorities = priorities;
    }

    /** Whether a player accepts to play with another, asked both ways in the queues not ranked. */
    void setAccepts(java.util.function.BiPredicate<UUID, UUID> accepts) {
        this.accepts = accepts;
    }

    /** The map the player waits for in this mode's queue (null: any map, or not waiting there). */
    String mapOf(Player player, GameMode mode) {
        QueueEntry entry = matchmaker.entryOf(player.getUniqueId(), mode.id());
        return entry == null ? null : entry.map();
    }

    /** How many players wait in this mode's queue for this very map. */
    int waitingFor(String modeId, String map) {
        return matchmaker.waitingFor(modeId, map);
    }

    /**
     * Leaves every queue; returns the first mode left, or null if the player was not waiting. With a
     * party, the whole party leaves.
     */
    GameMode leave(Player player, boolean tell) {
        List<UUID> together = matchmaker.partyOf(player.getUniqueId());
        List<GameMode> waiting = matchmaker.queuesOf(player.getUniqueId());
        GameMode left = matchmaker.leave(player.getUniqueId());
        toldNoArena.remove(player.getUniqueId());
        if (left != null) {
            if (tell && together.size() < 2) {
                player.sendMessage(ChatColor.GRAY + "You left the " + queuesFor(waiting, ChatColor.GRAY) + ".");
            }
            if (together.size() >= 2) {
                for (UUID member : together) {
                    toldNoArena.remove(member);
                    Player online = Bukkit.getPlayer(member);
                    if (online != null && (tell || !online.equals(player))) {
                        online.sendMessage(ChatColor.GRAY + (online.equals(player) ? "You" : player.getName())
                                + " left the queue: your party left the queue for " + left.name() + ChatColor.GRAY + ".");
                    }
                }
            }
            onChange.run();
        }
        return left;
    }

    /**
     * Leaves this mode's queue only, the others kept; with a party (which waits in one queue), the
     * whole party leaves. False if the player was not waiting there.
     */
    boolean leave(Player player, GameMode mode, boolean tell) {
        UUID id = player.getUniqueId();
        if (!matchmaker.isWaiting(id, mode.id())) {
            return false;
        }
        if (matchmaker.queuesOf(id).size() == 1) {
            return leave(player, tell) != null;
        }
        matchmaker.leave(id, mode.id());
        if (tell) {
            player.sendMessage(ChatColor.GRAY + "You left the queue for " + mode.name() + ChatColor.GRAY + ".");
        }
        onChange.run();
        return true;
    }

    /** The player left the server: their party leaves the queue with them. */
    void forget(UUID player) {
        rooms.forget(player);
        List<UUID> together = matchmaker.partyOf(player);
        GameMode left = matchmaker.leave(player);
        if (left != null) {
            for (UUID member : together) {
                Player online = Bukkit.getPlayer(member);
                if (online != null && !member.equals(player)) {
                    online.sendMessage(ChatColor.GRAY + "A player of your party left the server: your party left the queue for "
                            + left.name() + ChatColor.GRAY + ".");
                }
            }
            onChange.run();
        }
        toldNoArena.remove(player);
    }

    /** The first queue the player joined among those they wait in, or null. */
    GameMode queueOf(Player player) {
        return matchmaker.queueOf(player.getUniqueId());
    }

    /** Every queue the player waits in, in the order they joined them; empty if none. */
    List<GameMode> queuesOf(Player player) {
        return matchmaker.queuesOf(player.getUniqueId());
    }

    boolean isWaiting(Player player, GameMode mode) {
        return matchmaker.isWaiting(player.getUniqueId(), mode.id());
    }

    /** How long the player has waited in their first queue, in milliseconds, or -1 if not waiting. */
    long waited(Player player, long nowMillis) {
        QueueEntry entry = matchmaker.entryOf(player.getUniqueId());
        return entry == null ? -1L : entry.waitedMillis(nowMillis);
    }

    /**
     * The ELO of the opponents the player may meet now in their first queue, a ranked one: their own
     * ELO, give or take the gap the queue accepts after this long ({@link gg.rago.game.RatingWindow},
     * wider as they wait); null out of a ranked queue.
     */
    int[] range(Player player, long nowMillis) {
        GameMode mode = matchmaker.queueOf(player.getUniqueId());
        QueueEntry entry = mode == null || !mode.ranked() ? null : matchmaker.entryOf(player.getUniqueId(), mode.id());
        if (entry == null) {
            return null;
        }
        return range(entry.rating(), settings.window().width(entry.waitedMillis(nowMillis)));
    }

    /** The ELO from {@code rating - width} to {@code rating + width}, never below 0. */
    static int[] range(double rating, int width) {
        long middle = Math.round(rating);
        return new int[] {(int) Math.max(0L, middle - width), (int) (middle + width)};
    }

    /** True if a game the player left with /spawn waits for them: /rejoin ({@link MatchHost#rejoinable}). */
    boolean rejoinable(Player player) {
        for (MatchHost host : hosts.values()) {
            if (host.rejoinable(player)) {
                return true;
            }
        }
        return false;
    }

    /** /rejoin: back into the game the player left with /spawn; false if none waits for them. */
    boolean rejoin(Player player) {
        for (MatchHost host : hosts.values()) {
            if (host.rejoinable(player)) {
                return host.rejoin(player);
            }
        }
        return false;
    }

    /**
     * /forcestart [mode], for an admin (Abel, 12/12: « créé une commande admin /forcestart qui permet
     * de lancer de force le mod de jeu meme si il n'y a pas tout les jouers, ca me permet de tester les
     * mod de jeu de 2+ avec mon pote ou de tester les maps tout seuls »). In a game that waits for its
     * players (the platform of the Battle Royale): it starts now. In the lobby: the queue the admin
     * waits in (that of the mode named, joined first if need be; else the first one) starts now with
     * the players in it, the admin's party and those in the lobby, each alone in a team of their own
     * as long as there are teams ({@link gg.rago.game.Matchmaker#force}). A private game: no stats, no
     * ELO. Only for the modes whose host plays with fewer players ({@link MatchHost#forcible}).
     */
    void forceStart(Player admin, GameMode mode) {
        UUID id = admin.getUniqueId();
        if (heldOf(id) != null) {
            admin.sendMessage(ChatColor.GRAY + "Your ranked game starts in a moment.");
            return;
        }
        if (state.isInGame(admin)) {
            String from = state.gameOf(id);
            MatchHost host = from == null ? null : hosts.get(from);
            boolean started;
            try {
                started = host != null && host.forceStart(admin);
            } catch (RuntimeException e) {
                logger.log(Level.WARNING, "The mode " + from + " could not force the start of its game", e);
                started = false;
            }
            if (!started) {
                admin.sendMessage(ChatColor.RED + "Your game waits for nobody: nothing to start. " + ChatColor.GRAY
                        + "From the lobby (/l), join a queue, then /forcestart.");
            }
            return;
        }
        if (mode != null && !matchmaker.isWaiting(id, mode.id())) {
            join(admin, mode);
            if (!matchmaker.isWaiting(id, mode.id())) {
                // joining told why not (a mode played with a party, a private game...)
                return;
            }
        }
        GameMode target = mode != null ? mode : matchmaker.queueOf(id);
        if (target == null) {
            admin.sendMessage(ChatColor.RED + "You wait in no queue. " + ChatColor.GRAY
                    + "Join a mode first (compass or /queue <mode>), then /forcestart; or /forcestart <mode>.");
            return;
        }
        MatchHost host = hosts.get(target.id());
        MatchProposal match = host == null ? null : matchmaker.force(id, target.id(), other -> {
            Player player = Bukkit.getPlayer(other);
            return player != null && state.isInLobby(player) && heldOf(other) == null;
        });
        if (match == null) {
            admin.sendMessage(ChatColor.RED + ChatColor.stripColor(target.name()) + " cannot start now.");
            return;
        }
        boolean forcible;
        try {
            forcible = host.forcible(match);
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "The mode " + target.id() + " could not tell if it starts with fewer players", e);
            forcible = false;
        }
        if (!forcible) {
            admin.sendMessage(ChatColor.RED + ChatColor.stripColor(target.name()) + " needs all its players: "
                    + "/forcestart does not start it.");
            return;
        }
        int players = match.players().size();
        tell(match, ChatColor.GOLD + admin.getName() + ChatColor.YELLOW + " force-started " + target.name() + ChatColor.YELLOW
                + " with " + players + " player" + (players > 1 ? "s" : "") + ChatColor.GRAY + " (counts in no stats).");
        logger.info(admin.getName() + " force-started " + target.id() + " with " + match.players());
        startDirect(match, true, false);
    }

    int waiting(String modeId) {
        return matchmaker.waiting(modeId);
    }

    /**
     * The players in a game of each mode, by mode id, for "Popular now": the private games of the
     * parties left out, nobody can join them.
     */
    Map<String, Integer> playing() {
        Map<String, Integer> counts = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            String mode = state.gameOf(id);
            // the RagoBots of a game's own (Bot Lanes' waves) are no players
            if (mode != null && !state.isInPrivateGame(id) && !RagoBots.isGameBot(id)) {
                counts.merge(mode, 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * The players in a game of each mode, by mode id, the private games of the parties included: the
     * number under each item of the selector (the owner's ask of 27/11, as on Minemen).
     */
    Map<String, Integer> playingAll() {
        Map<String, Integer> counts = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            String mode = state.gameOf(player.getUniqueId());
            if (mode != null && !RagoBots.isGameBot(player)) {
                counts.merge(mode, 1, Integer::sum);
            }
        }
        return counts;
    }

    /** The players in a private game of a party: the number under the Party category. */
    int playingPrivate() {
        int count = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            if (state.gameOf(id) != null && state.isInPrivateGame(id) && !RagoBots.isGameBot(id)) {
                count++;
            }
        }
        return count;
    }

    // --- Matches --------------------------------------------------------------------------------

    /** Once a second: starts the matches that were found, and the direct ones whose map is ready. */
    void tick() {
        rooms.tick();
        startWaiting();
        tickHeld();
        List<MatchProposal> matches = matchmaker.poll(System.currentTimeMillis());
        for (MatchProposal match : matches) {
            if (!hold(match)) {
                start(match);
            }
        }
        if (!matches.isEmpty()) {
            onChange.run();
        }
    }

    private void start(MatchProposal match) {
        start(match, true);
    }

    /**
     * Starts a match without the queue (a /duel between two players in the lobby, or the private
     * game of a party, which counts in no stats). The players leave any queue first. False, with the
     * players told why, if the game could not start.
     */
    boolean startDirect(MatchProposal match, boolean privateGame) {
        return startDirect(match, privateGame, false);
    }

    /**
     * A private game whose party leader set the game (Bedwars Normal): as
     * {@link #startDirect(MatchProposal, boolean)}, the game getting the settings
     * ({@link gg.rago.lobby.api.LobbyService#privateSettings}).
     */
    boolean startDirect(MatchProposal match, Map<String, Integer> leaderSettings) {
        return startDirect(match, true, false, leaderSettings);
    }

    private boolean startDirect(MatchProposal match, boolean privateGame, boolean practice) {
        return startDirect(match, privateGame, practice, null);
    }

    /**
     * As {@link #startDirect(MatchProposal, boolean)}; practice: a private game played as a practice;
     * leaderSettings: those of its party leader, or null.
     */
    private boolean startDirect(MatchProposal match, boolean privateGame, boolean practice,
            Map<String, Integer> leaderSettings) {
        for (UUID id : match.players()) {
            if (heldOf(id) != null) {
                tell(match, ChatColor.GRAY + shownName(id) + " starts a ranked game: try again after it.");
                return false;
            }
        }
        for (UUID id : match.players()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                matchmaker.leave(id);
            }
        }
        forgetWaiting(match.players());
        MatchHost host = hosts.get(match.mode().id());
        if (host != null && !ready(host, match)) {
            // a copy of the map is being made: the game starts as soon as it is there
            waitingDirect.add(new DirectWait(match, privateGame, practice, leaderSettings,
                    System.currentTimeMillis() + DIRECT_WAIT_MILLIS));
            tell(match, ChatColor.GRAY + "The map is being prepared: the game starts in a moment.");
            onChange.run();
            return true;
        }
        boolean started = start(match, false, privateGame, practice, leaderSettings);
        onChange.run();
        return started;
    }

    /** A duel or a private game waiting for its map. */
    private static final class DirectWait {
        final MatchProposal match;
        final boolean privateGame;
        final boolean practice;
        /** The settings of the party leader (Bedwars Normal), or null. */
        final Map<String, Integer> leaderSettings;
        final long until;

        DirectWait(MatchProposal match, boolean privateGame, boolean practice, Map<String, Integer> leaderSettings, long until) {
            this.match = match;
            this.privateGame = privateGame;
            this.practice = practice;
            this.leaderSettings = leaderSettings;
            this.until = until;
        }
    }

    private void startWaiting() {
        if (waitingDirect.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (DirectWait wait : new ArrayList<>(waitingDirect)) {
            MatchHost host = hosts.get(wait.match.mode().id());
            if (host == null || !stillFree(wait.match)) {
                waitingDirect.remove(wait);
                tell(wait.match, ChatColor.GRAY + "The game was cancelled: a player is no longer in the lobby.");
            } else if (ready(host, wait.match)) {
                waitingDirect.remove(wait);
                start(wait.match, false, wait.privateGame, wait.practice, wait.leaderSettings);
                onChange.run();
            } else if (now > wait.until) {
                waitingDirect.remove(wait);
                tell(wait.match, ChatColor.GRAY + "No free arena right now: try again in a moment.");
            }
        }
    }

    // --- Ranked: the vote for the map and the captains' draft (classe: of config.yml) -----------

    /** A ranked match held before its game: its vote and its draft, then the wait for its map. */
    private static final class Held {
        final PreGame game;
        /** The menu of each player. */
        final Map<UUID, ClickMenu> menus = new HashMap<>();
        /** Once the vote and the draft are over: the match to start, and until when it waits for its map. */
        MatchProposal result;
        long until;
        boolean toldPreparing;

        Held(PreGame game) {
            this.game = game;
        }
    }

    /** classe: of config.yml: which ranked games start with a vote for the map, or the captains' draft. */
    void setPreGame(PreGameSettings preGame) {
        this.preGame = preGame;
    }

    /** True while this player votes for the map of their ranked match, or its captains pick the teams. */
    boolean inPreGame(Player player) {
        Held one = heldOf(player.getUniqueId());
        return one != null && one.result == null;
    }

    /** True if this player's ranked match is held before its game (its vote, its draft, its map). */
    boolean isHeld(UUID player) {
        return heldOf(player) != null;
    }

    private Held heldOf(UUID player) {
        for (Held one : held) {
            if (one.game.match().players().contains(player)) {
                return one;
            }
        }
        return null;
    }

    /** The map of the hotbar: the menu of the vote and the draft, again. */
    void openPreGame(Player player) {
        Held one = heldOf(player.getUniqueId());
        if (one != null && one.result == null) {
            draw(one, player.getUniqueId(), System.currentTimeMillis());
            menuOf(one, player.getUniqueId()).open(player);
        }
    }

    /**
     * A ranked match found whose players vote for its map, or whose captains pick the teams
     * (classe: of config.yml, {@link PreGame}): held, its players out of their training and in the
     * lobby, the menu open; the game starts once the vote and the draft are over and its map is
     * ready. False if it starts at once: no vote nor draft for it, or a RagoBot in it.
     */
    private boolean hold(MatchProposal match) {
        String modeId = match.mode().id();
        if (hosts.get(modeId) == null || RagoBots.anyBot(match.players())) {
            return false;
        }
        boolean draft = preGame.drafts(modeId) && PreGame.canDraft(match);
        List<String> maps = new ArrayList<>();
        if (preGame.votes(modeId) && match.map() == null) {
            // the players who chose a map in the queue play it: no vote
            maps = mapsOf(match.mode());
            Collections.shuffle(maps, random);
            if (maps.size() > preGame.maps()) {
                maps = new ArrayList<>(maps.subList(0, preGame.maps()));
            }
        }
        if (maps.size() < 2 && !draft) {
            return false;
        }
        List<Player> players = new ArrayList<>();
        List<Player> training = new ArrayList<>();
        for (UUID id : match.players()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && available(player)) {
                players.add(player);
                if (state.isInGame(player)) {
                    training.add(player);
                }
            }
        }
        if (players.size() != match.players().size()) {
            requeueOnline(match);
            return true;
        }
        if (!releaseAll(match, players)) {
            return true;
        }
        for (Player player : training) {
            // out of the training, into the lobby: the vote and the draft are played there
            lobby.sendToLobby(player);
        }
        long now = System.currentTimeMillis();
        Held one = new Held(new PreGame(match, maps, draft, now, preGame.voteSeconds() * 1000L,
                preGame.pickSeconds() * 1000L));
        held.add(one);
        String what;
        if (one.game.drafting()) {
            what = "The captains " + ChatColor.WHITE + shownName(one.game.teams().get(0).get(0).player()) + ChatColor.GRAY
                    + " and " + ChatColor.WHITE + shownName(one.game.teams().get(1).get(0).player()) + ChatColor.GRAY
                    + " pick their teams" + (one.game.voting() ? ", and everyone votes for the map." : ".");
        } else {
            what = "Vote for the map: " + preGame.voteSeconds() + " seconds.";
        }
        for (Player player : players) {
            toldNoArena.remove(player.getUniqueId());
            // those taken out of a training were told the game was found
            player.sendMessage((training.contains(player) ? "" : ChatColor.GREEN + "Game found in " + match.mode().name()
                    + ChatColor.GREEN + "! ") + ChatColor.GRAY + what);
            draw(one, player.getUniqueId(), now);
            menuOf(one, player.getUniqueId()).open(player);
        }
        return true;
    }

    /**
     * Each second: a player gone from a held match cancels it, the captain out of time gets the
     * best player left, the vote and the draft over choose the map and the teams; then the game
     * starts as soon as its map is ready.
     */
    private void tickHeld() {
        if (held.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Held one : new ArrayList<>(held)) {
            MatchProposal match = one.game.match();
            UUID gone = goneFrom(match);
            if (gone != null) {
                cancel(one, gone, now);
                changed = true;
                continue;
            }
            if (one.result == null) {
                QueueEntry captain = one.game.picker();
                QueueEntry auto = one.game.tick(now);
                if (auto != null) {
                    tell(match, ChatColor.YELLOW + shownName(captain.player()) + ChatColor.GRAY + " is out of time: "
                            + ChatColor.WHITE + shownName(auto.player()) + ChatColor.GRAY + " joins their team.");
                }
                if (!one.game.over(now)) {
                    drawAll(one, now);
                    continue;
                }
                decided(one, now);
                changed = true;
            }
            MatchHost host = hosts.get(match.mode().id());
            if (host == null) {
                held.remove(one);
                tell(match, ChatColor.GRAY + "The game was cancelled: its mode closed.");
                changed = true;
            } else if (ready(host, one.result)) {
                held.remove(one);
                start(one.result, true);
                changed = true;
            } else if (now > one.until) {
                held.remove(one);
                requeueOnline(match);
                tell(match, ChatColor.GRAY + "No free arena right now: you keep your place in the queue.");
                changed = true;
            } else if (!one.toldPreparing) {
                one.toldPreparing = true;
                tell(match, ChatColor.GRAY + "The map is being prepared: the game starts in a moment.");
            }
        }
        if (changed) {
            onChange.run();
        }
    }

    /** A player of the held match no longer in the lobby (gone, in a game), or null. */
    private UUID goneFrom(MatchProposal match) {
        for (UUID id : match.players()) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || !state.isInLobby(player)) {
                return id;
            }
        }
        return null;
    }

    /**
     * A player left the held match: the others go back to the queue, at their place. Leaving a
     * ranked match found is a forfeit, as leaving its game: the ranked queues close to them for a while.
     */
    private void cancel(Held one, UUID gone, long now) {
        held.remove(one);
        closeMenus(one);
        MatchProposal match = one.game.match();
        requeueOnline(match, gone);
        if (match.mode().ranked()) {
            lobby.rankedBans().forfeited(gone, now);
        }
        String name = shownName(gone);
        for (UUID id : match.players()) {
            Player player = Bukkit.getPlayer(id);
            if (player == null) {
                continue;
            }
            if (id.equals(gone)) {
                long left = lobby.rankedBans().left(id, now);
                player.sendMessage(ChatColor.RED + "You left the ranked game found for you"
                        + (left > 0 ? ": you can join a ranked queue again in " + RankedBans.clock(left) + "." : "."));
            } else {
                player.sendMessage(ChatColor.GRAY + name + " left before the game: you keep your place in the queue.");
            }
        }
    }

    /** The vote and the draft over: the teams and the map told, the menus closed. */
    private void decided(Held one, long now) {
        String map = one.game.decide(random);
        one.result = one.game.result();
        one.until = now + DIRECT_WAIT_MILLIS;
        closeMenus(one);
        MatchProposal match = one.game.match();
        if (one.game.drafting()) {
            for (int t = 0; t < 2; t++) {
                StringBuilder names = new StringBuilder();
                for (QueueEntry entry : one.game.teams().get(t)) {
                    if (names.length() > 0) {
                        names.append(ChatColor.GRAY).append(", ");
                    }
                    names.append(ChatColor.WHITE).append(shownName(entry.player()));
                }
                tell(match, ChatColor.GRAY + "Team " + (t + 1) + ": " + names);
            }
        }
        if (map != null) {
            int votes = one.game.votesFor(map);
            tell(match, ChatColor.GREEN + "Map: " + ChatColor.WHITE + map + ChatColor.GRAY + " (" + votes
                    + (votes == 1 ? " vote" : " votes") + ").");
        }
    }

    private void voted(Held one, Player player, String map) {
        if (one.result == null && held.contains(one) && one.game.vote(player.getUniqueId(), map)) {
            drawAll(one, System.currentTimeMillis());
        }
    }

    private void picked(Held one, Player captain, UUID picked) {
        if (one.result != null || !held.contains(one)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (one.game.pick(captain.getUniqueId(), picked, now)) {
            tell(one.game.match(), ChatColor.YELLOW + shownName(captain.getUniqueId()) + ChatColor.GRAY + " picked "
                    + ChatColor.WHITE + shownName(picked) + ChatColor.GRAY + ".");
            drawAll(one, now);
            return;
        }
        QueueEntry picker = one.game.picker();
        if (picker != null && !picker.player().equals(captain.getUniqueId())) {
            captain.sendMessage(ChatColor.GRAY + "It is " + shownName(picker.player()) + "'s turn to pick.");
        }
    }

    private ClickMenu menuOf(Held one, UUID player) {
        ClickMenu menu = one.menus.get(player);
        if (menu == null) {
            menu = PreGameMenu.create(one.game);
            one.menus.put(player, menu);
        }
        return menu;
    }

    private void draw(Held one, UUID player, long now) {
        PreGameMenu.draw(menuOf(one, player), one.game, player, now, this::shownName, new PreGameMenu.Choices() {
            @Override
            public void vote(Player voter, String map) {
                voted(one, voter, map);
            }

            @Override
            public void pick(Player captain, UUID picked) {
                picked(one, captain, picked);
            }
        });
    }

    private void drawAll(Held one, long now) {
        for (UUID id : one.game.match().players()) {
            draw(one, id, now);
        }
    }

    private void closeMenus(Held one) {
        for (Map.Entry<UUID, ClickMenu> entry : one.menus.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null && player.getOpenInventory().getTopInventory().getHolder() == entry.getValue()) {
                player.closeInventory();
            }
        }
        one.menus.clear();
    }

    /** The name the others see: the nick of a nicked player. */
    private String shownName(UUID id) {
        Player player = Bukkit.getPlayer(id);
        String real = player != null ? player.getName() : Bukkit.getOfflinePlayer(id).getName();
        if (real == null) {
            real = "A player";
        }
        Profiles profiles = lobby.profiles();
        return profiles == null ? real : profiles.names().shownName(id, real);
    }

    /** Every player of the match is online, in the lobby, in no game and in no queue. */
    private boolean stillFree(MatchProposal match) {
        for (UUID id : match.players()) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || !state.isInLobby(player) || state.isInGame(player) || matchmaker.queueOf(id) != null) {
                return false;
            }
        }
        return true;
    }

    /** These players start something else: a game they waited for is dropped. */
    private void forgetWaiting(Collection<UUID> players) {
        for (java.util.Iterator<DirectWait> it = waitingDirect.iterator(); it.hasNext();) {
            if (!Collections.disjoint(it.next().match.players(), players)) {
                it.remove();
            }
        }
    }

    /** The host's answer; a host that fails to answer is asked to start, which tells the players. */
    private boolean ready(MatchHost host, MatchProposal match) {
        try {
            return host.ready(match);
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "The mode " + match.mode().id() + " could not tell if a game can start", e);
            return true;
        }
    }

    private static void tell(MatchProposal match, String message) {
        for (UUID id : match.players()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                player.sendMessage(message);
            }
        }
    }

    private boolean start(MatchProposal match, boolean requeue) {
        return start(match, requeue, false, false, null);
    }

    private boolean start(MatchProposal match, boolean requeue, boolean privateGame, boolean practice,
            Map<String, Integer> leaderSettings) {
        return start(match, requeue, privateGame, practice, leaderSettings, false);
    }

    /**
     * A private game whose party chose its map, its settings and its teams in the waiting lobby of
     * its host ({@link TeamRooms}, the owner's ask of 23/11), once {@link #mapReady}: the host takes
     * the players from the waiting lobby to the map. False if it did not start.
     */
    boolean startFromWaitingLobby(MatchProposal match, Map<String, Integer> leaderSettings) {
        forgetWaiting(match.players());
        boolean started = start(match, false, true, false, leaderSettings, true);
        onChange.run();
        return started;
    }

    /** True if the host of this match can start it now (a copy of its map is free); asking may start the copy. */
    boolean mapReady(MatchProposal match) {
        MatchHost host = hosts.get(match.mode().id());
        return host == null || ready(host, match);
    }

    /** As above; fromWaitingLobby: the players wait in the waiting lobby of their private game, not in the lobby. */
    private boolean start(MatchProposal match, boolean requeue, boolean privateGame, boolean practice,
            Map<String, Integer> leaderSettings, boolean fromWaitingLobby) {
        String modeId = match.mode().id();
        MatchHost host = hosts.get(modeId);
        List<Player> players = new ArrayList<>();
        for (UUID id : match.players()) {
            Player player = Bukkit.getPlayer(id);
            // A player who left the lobby without leaving the queue (sent elsewhere by a command)
            // is not started: the others go back to the queue. From the queue, a player in a
            // training is: the training lets them go. From the waiting lobby of a private game: in it.
            if (player != null && (requeue ? available(player) : fromWaitingLobby ? state.isInGame(player)
                    : state.isInLobby(player))) {
                players.add(player);
            }
        }
        if (host == null || players.size() != match.players().size()) {
            if (requeue) {
                requeueOnline(match);
            }
            return false;
        }
        if (requeue && !ready(host, match)) {
            // the map is being copied: the players wait in the queue, where they are
            requeueOnline(match);
            for (Player player : players) {
                if (toldNoArena.add(player.getUniqueId())) {
                    player.sendMessage(ChatColor.GRAY + "The map is being prepared: you keep your place in the queue.");
                }
            }
            return false;
        }
        if (requeue && !releaseAll(match, players)) {
            return false;
        }
        boolean withBot = RagoBots.anyBot(match.players());
        // The players belong to the game before it starts: the host teleports them during start().
        for (Player player : players) {
            lobby.enterGame(player, modeId);
            if (privateGame) {
                state.markPrivate(player.getUniqueId());
                if (practice) {
                    state.markPractice(player.getUniqueId());
                }
                state.setPrivateSettings(player.getUniqueId(), leaderSettings);
            }
            if (!requeue || withBot) {
                // not from the queue (a /duel), or with RagoBot: no ELO, no win streak
                state.markUnrated(player.getUniqueId());
            }
        }
        for (List<QueueEntry> team : match.teams()) {
            List<UUID> others = new ArrayList<>(match.players());
            for (QueueEntry entry : team) {
                others.remove(entry.player());
            }
            for (QueueEntry entry : team) {
                state.setOpponents(entry.player(), others);
                state.setTogether(entry.player(), new ArrayList<>(match.players()));
            }
        }
        boolean started;
        try {
            started = host.start(match);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The mode " + modeId + " could not start a game", e);
            started = false;
        }
        if (started) {
            for (Player player : players) {
                toldNoArena.remove(player.getUniqueId());
                if (requeue) {
                    queuesDuring(player, true);
                }
            }
            return true;
        }
        // Not started: still in the lobby, unless the host had already teleported someone.
        for (Player player : players) {
            lobby.cancelGame(player);
        }
        if (!requeue) {
            for (Player player : players) {
                player.sendMessage(ChatColor.GRAY + "No free arena right now: try again in a moment.");
            }
            return false;
        }
        requeueOnline(match);
        for (Player player : players) {
            if (toldNoArena.add(player.getUniqueId())) {
                player.sendMessage(ChatColor.GRAY + "No free arena right now: you keep your place in the queue.");
            }
        }
        return false;
    }

    /**
     * True if a match found in a queue may start for this player: in the lobby, or in a training
     * that lets them go.
     */
    private boolean available(Player player) {
        return state.isInLobby(player) || state.isInGame(player) && canLetGo(player);
    }

    /**
     * The players of this match still in a training leave it: the match found takes them out of it.
     * False if a game did not let its player go after all: the match does not start, the others
     * are back in the queue (from the lobby for those already out of their training), and that
     * player out of the queues.
     */
    private boolean releaseAll(MatchProposal match, List<Player> players) {
        List<Player> freed = new ArrayList<>();
        Set<UUID> watched = new HashSet<>();
        for (Player player : players) {
            if (!state.isInGame(player)) {
                continue;
            }
            if (state.isWatching(player.getUniqueId())) {
                watched.add(player.getUniqueId());
            }
            if (release(player)) {
                freed.add(player);
                continue;
            }
            for (Player other : freed) {
                lobby.cancelGame(other);
            }
            requeueOnline(match, player.getUniqueId());
            matchmaker.leave(player.getUniqueId());
            player.sendMessage(ChatColor.GRAY + "Your game could not let you go: you left the queue for " + match.mode().name()
                    + ChatColor.GRAY + ".");
            return false;
        }
        for (Player player : freed) {
            player.sendMessage(ChatColor.GREEN + "Game found in " + match.mode().name() + ChatColor.GREEN
                    + (watched.contains(player.getUniqueId()) ? ": you stop spectating." : ": you leave the training."));
        }
        return true;
    }

    /**
     * Puts back in the queue, at their original place, the players of this match who are still
     * online and in the lobby (or a training that lets them go); a party only when all of its
     * players are.
     */
    private void requeueOnline(MatchProposal match) {
        requeueOnline(match, null);
    }

    /** As {@link #requeueOnline(MatchProposal)}, without this player (null: none). */
    private void requeueOnline(MatchProposal match, UUID without) {
        Set<UUID> brokenParties = new HashSet<>();
        for (QueueEntry entry : match.entries()) {
            Player player = Bukkit.getPlayer(entry.player());
            if (entry.party() != null && (player == null || !state.isInLobby(player))) {
                brokenParties.add(entry.party());
            }
        }
        List<QueueEntry> back = new ArrayList<>();
        for (QueueEntry entry : match.entries()) {
            Player player = Bukkit.getPlayer(entry.player());
            if (player != null && !entry.player().equals(without) && available(player)
                    && !brokenParties.contains(entry.party())) {
                back.add(entry);
            } else if (player != null && entry.party() != null && brokenParties.contains(entry.party())) {
                player.sendMessage(ChatColor.GRAY + "A player of your party is not in the lobby any more: your party left the queue.");
            }
        }
        matchmaker.requeue(match.mode().id(), back);
    }

    /** A mode closed (its plugin was disabled): its players leave the queue. */
    private void closeQueue(String modeId) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            GameMode mode = matchmaker.leave(player.getUniqueId(), modeId);
            if (mode != null) {
                player.sendMessage(ChatColor.RED + "The queue for " + mode.name() + ChatColor.RED + " is closed.");
            }
        }
    }
}
