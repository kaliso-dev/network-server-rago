package gg.rago.practice;

import gg.rago.game.ArenaGrid;
import gg.rago.game.GameMode;
import gg.rago.game.MatchProposal;
import gg.rago.game.QueueEntry;
import gg.rago.lobby.api.MatchHost;
import gg.rago.lobby.api.ReplaySetup;
import gg.rago.lobby.api.Replays;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * Plays one practice mode of the lobby: each match takes a free zone of the mode's row in the
 * arena world, built the first time it is used, and a new game of the mode in it. An open mode
 * (a free for all) has one game everyone joins and leaves when they like. Main thread only.
 */
final class PracticeHost implements MatchHost {

    /** Makes a game of the mode. */
    interface Factory {
        PracticeGame create(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams);
    }

    private final RagoPractice plugin;
    private final PracticeGames games;
    private final String modeId;
    private final Factory factory;
    private final ArenaGrid grid;
    private final int rowZ;
    private final boolean open;
    private final Set<Integer> built = new HashSet<>();
    private PracticeGame openGame;
    /** The maps copied into the zones of the mode, or null when the mode builds its own arena. */
    private MapZones zones;
    /** True when the player chooses the map of the zones in the lobby ({@link #offerMaps}). */
    private boolean mapChoice;
    /** The blocks of each zone as the mode built them, for the replays (zones built alike share one array). */
    private final Map<Integer, int[]> designs = new HashMap<>();
    private int[] lastDesign;

    /**
     * @param rowZ the z of the mode's row of zones in the arena world
     * @param open true for one game everyone joins
     */
    PracticeHost(RagoPractice plugin, PracticeGames games, String modeId, Factory factory, ArenaGrid grid, int rowZ,
            boolean open) {
        this.plugin = plugin;
        this.games = games;
        this.modeId = modeId;
        this.factory = factory;
        this.grid = grid;
        this.rowZ = rowZ;
        this.open = open;
    }

    RagoPractice plugin() {
        return plugin;
    }

    String modeId() {
        return modeId;
    }

    /** Every game running, of every mode. */
    List<PracticeGame> allGames() {
        return games.games();
    }

    /**
     * The games of this mode play on these maps, copied into its zones from now on, a few blocks
     * each tick; nothing happens without maps. Returns the zones, to stop at the end.
     */
    MapZones useMaps(List<MapZones.ZoneMap> maps) {
        if (maps.isEmpty()) {
            return null;
        }
        zones = new MapZones(games.world(), grid, RagoPractice.ARENA_Y, rowZ, maps);
        zones.start(plugin);
        return zones;
    }

    /**
     * The player chooses the map of their game among those of the zones, in the lobby's menu of the
     * maps of the mode (Bed Rush): a game takes a zone of that map when one is free.
     */
    void offerMaps() {
        mapChoice = true;
    }

    // --- MatchHost ------------------------------------------------------------------------------

    @Override
    public List<String> maps(GameMode mode) {
        return mapChoice && zones != null ? zones.names() : Collections.<String>emptyList();
    }

    @Override
    public boolean start(MatchProposal match) {
        List<List<Player>> teams = new ArrayList<>();
        for (List<QueueEntry> team : match.teams()) {
            List<Player> players = new ArrayList<>();
            for (QueueEntry entry : team) {
                Player player = Bukkit.getPlayer(entry.player());
                if (player == null) {
                    return false;
                }
                players.add(player);
            }
            teams.add(players);
        }
        if (open && openGame != null && openGame.phase != PracticeGame.Phase.ENDED) {
            for (List<Player> team : teams) {
                for (Player player : team) {
                    openGame.join(player);
                }
            }
            return true;
        }
        String wanted = mapChoice ? match.map() : null;
        int slot = zones != null ? zones.take(wanted) : grid.acquire();
        if (slot < 0) {
            return false;
        }
        // a zone of a map holds the map already: the mode builds nothing there
        Arena arena = new Arena(games.world(), slot, grid.centreX(slot), RagoPractice.ARENA_Y, rowZ, zones == null && built.add(slot));
        if (zones != null) {
            arena.onMap(zones.mapOf(slot));
        }
        PracticeGame game;
        try {
            game = factory.create(this, match.mode(), arena, teams);
        } catch (RuntimeException e) {
            grid.release(slot);
            built.remove(slot);
            throw e;
        }
        // a duel is recorded for /replay: the blocks of its arena are kept when the mode builds it
        Replays replays = !open && game instanceof Duel ? plugin.lobby().replays() : null;
        if (replays != null && arena.fresh()) {
            arena.keepDesign();
        }
        games.add(game);
        try {
            game.begin();
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "A game of " + modeId + " could not start", e);
            game.cancelStart();
            finished(game);
            // built again next time, in case the build itself failed half way
            built.remove(slot);
            designs.remove(slot);
            throw e;
        }
        if (open) {
            openGame = game;
        }
        if (replays != null) {
            record(replays, game, arena, slot);
        }
        if (wanted != null && zones != null && !wanted.equalsIgnoreCase(zones.mapOf(slot).name)) {
            // every copy of the map chosen is in use: another one, said
            for (List<Player> team : teams) {
                for (Player player : team) {
                    player.sendMessage(ChatColor.GRAY + wanted + " is taken right now: you play " + ChatColor.WHITE
                            + zones.mapOf(slot).name + ChatColor.GRAY + ".");
                }
            }
        }
        return true;
    }

    /** Starts the replay of this game, on its arena as it is now (its first round about to start). */
    private void record(Replays replays, PracticeGame game, Arena arena, int slot) {
        int[] design;
        if (zones != null) {
            design = zones.mapOf(slot).copy.blocks();
        } else if (arena.fresh()) {
            design = arena.design();
            if (Arrays.equals(design, lastDesign)) {
                design = lastDesign;
            }
            lastDesign = design;
            designs.put(slot, design);
        } else {
            design = designs.get(slot);
        }
        if (design == null) {
            return;
        }
        int half = grid.spacing() / 2;
        int halfRow = RagoPractice.ROW_SPACING / 2;
        ReplaySetup setup = ReplaySetup.ofBlocks(game.mode.id(), ChatColor.stripColor(game.mode.name()),
                arena.map() == null ? "" : arena.map().name, arena.world(), arena.centreX(), arena.floorY(), arena.centreZ(),
                arena.centreX() - half, arena.centreX() + half - 1, arena.centreZ() - halfRow, arena.centreZ() + halfRow - 1,
                arena.now(design));
        game.record(replays.record(setup));
    }

    /**
     * A training lets its player go at once: for another training (its Trainings menu), or for the
     * match found in a queue they wait in while they train.
     */
    @Override
    public boolean letGo(Player player) {
        if (plugin.spectators().letGo(player)) {
            return true;
        }
        if (!canLetGo(player)) {
            return false;
        }
        player.closeInventory();
        games.gameOf(player.getUniqueId()).leave(player, false);
        return true;
    }

    /** A training, or a game they only watch. */
    @Override
    public boolean canLetGo(Player player) {
        if (plugin.spectators().isWatching(player.getUniqueId())) {
            return true;
        }
        PracticeGame game = games.gameOf(player.getUniqueId());
        return game instanceof Training && game.phase != PracticeGame.Phase.ENDED;
    }

    /** /spectate: any game of the mode, a training too. */
    @Override
    public boolean spectate(Player watcher, Player target) {
        PracticeGame game = games.gameOf(target.getUniqueId());
        if (game == null || game.host != this || game.phase == PracticeGame.Phase.ENDED) {
            return false;
        }
        plugin.spectators().watch(watcher, game, target);
        game.sidebars();
        return true;
    }

    @Override
    public void abandon(Player player) {
        if (plugin.spectators().leave(player)) {
            return;
        }
        PracticeGame game = games.gameOf(player.getUniqueId());
        if (game == null) {
            plugin.lobby().sendToLobby(player);
        } else {
            game.leaveOrCallOff(player, true);
        }
    }

    // --- Games ----------------------------------------------------------------------------------

    PracticeGame gameOf(UUID player) {
        return games.gameOf(player);
    }

    /** The player no longer belongs to their game: the XP they earned there goes to the lobby. */
    void release(UUID player) {
        games.release(player);
        plugin.payXp(player);
    }

    /** The player joined this running game. */
    void joined(UUID player, PracticeGame game) {
        games.join(player, game);
    }

    /** The game is over and its players are gone: its zone is free again. */
    void finished(PracticeGame game) {
        if (games.finished(game) && grid.inUse(game.arena.slot())) {
            grid.release(game.arena.slot());
        }
        if (openGame == game) {
            openGame = null;
        }
    }

    /** This entity belongs to this game (a bot, a target): its events go to the game. */
    void own(org.bukkit.entity.Entity entity, PracticeGame game) {
        games.own(entity, game);
    }

    void disown(org.bukkit.entity.Entity entity) {
        games.disown(entity);
    }

    /** The TNT this player lit: its blast is theirs. */
    void litBy(org.bukkit.entity.Entity tnt, Player player) {
        games.litBy(tnt, player);
    }

    /** The challenge of the day, or null while the plugin starts. */
    Challenges challenges() {
        return plugin.challenges();
    }

    /** The records of the trainings. */
    Records records() {
        return plugin.records();
    }

    /** What each player last chose in each training (variant, settings), or null while the plugin starts. */
    TrainingPrefs prefs() {
        return plugin.prefs();
    }
}
