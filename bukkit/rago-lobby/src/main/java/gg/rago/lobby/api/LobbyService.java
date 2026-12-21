package gg.rago.lobby.api;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * The lobby as the game plugins see it, from Bukkit's services manager:
 * {@code getServer().getServicesManager().load(LobbyService.class)}. Main thread only.
 *
 * <p>On the local test server the lobby and the games run on one server and talk through this
 * interface. On the network the queues move to the proxy (rago-proxy) and the games receive their
 * matches from it; the {@link MatchHost} side of a game plugin stays the same.
 */
public interface LobbyService {

    /**
     * Makes a mode of the lobby's catalogue playable: its queue opens in the selector. Returns
     * false if the catalogue has no such mode (see the lobby's config.yml). A mode has one host:
     * a second registration replaces the first.
     */
    boolean registerHost(Plugin plugin, String modeId, MatchHost host);

    /**
     * Closes the queues of every mode this plugin hosts, when it is disabled, and takes back what
     * else it gave the lobby: its boards ({@link #setLobbyBoard}) and its leaderboards of the week
     * ({@link #addWeeklyBoard}).
     */
    void unregisterHosts(Plugin plugin);

    /**
     * Brings the player back to the lobby spawn, as on joining the server: lobby items, adventure
     * mode, full health, the lobby scoreboard. The player no longer belongs to a game.
     */
    void sendToLobby(Player player);

    /** True while the player belongs to a game started by a {@link MatchHost}. */
    boolean isInGame(Player player);

    /**
     * True once the player's client has taken their last teleport (it answered it from the place
     * it was sent to); until then the server takes none of its moves. A client far behind on what
     * the server sends it (a slow connection) still shows the place before, the lobby, while the
     * server has the player at the start of a game: see {@link ClientsWait}. True for a RagoBot,
     * and where it cannot be known (another server).
     */
    default boolean teleportTaken(Player player) {
        return true;
    }

    /**
     * The player leaves their game as with /spawn: a forfeit while they still play (the game's
     * host ends their part), then the lobby spawn. Out of a game, the lobby spawn only. The event
     * of /host takes its players out of their games this way when it starts.
     */
    default void leaveGame(Player player) {
        sendToLobby(player);
    }

    /**
     * True if the players of a game are told that this player starts to watch it (/spectate):
     * everyone but a vanished member of the staff, who checks a game without being seen.
     */
    default boolean announcesSpectator(Player watcher) {
        return true;
    }

    /**
     * Puts the player alone in the queue of this mode, as the selector does but without a word: a
     * game plugin's own way into a mode (an event hosted with /host, in a mode hidden from the
     * selector). The match starts at the next tick of the queues, within a second. False when the
     * player is in a game, frozen by the staff, or nothing hosts the mode.
     */
    default boolean queue(Player player, String modeId) {
        return false;
    }

    /**
     * Opens the lobby's menu of the modes of this mode's category, in a game too (a training's
     * Trainings item): a click on a mode alone there takes the player straight into it when the host
     * of their game lets them go ({@link MatchHost#letGo}). False when the lobby has no such menu.
     */
    default boolean openModesOf(Player player, String modeId) {
        return false;
    }

    /**
     * Opens the lobby's menu of the maps of this mode (its host offers two or more, {@link
     * MatchHost#maps}), in a game too (Bed Rush: its map item): a click on a map takes the player
     * straight into a game of the mode on that map. False when the mode offers no choice of map.
     */
    default boolean openMaps(Player player, String modeId) {
        return false;
    }

    /**
     * The seconds a won game lasts after its end, before everyone goes back to the lobby: the
     * winners' victory effect, with Play again and Leave usable at once ({@link EndOfGame}). 0: back
     * to the lobby at once.
     */
    default int endSeconds() {
        return 0;
    }

    /**
     * A game of this mode is over: one side won, the other lost (a forfeit is a loss). The lobby
     * counts it in the stats, the leaderboards and, for a ranked mode, the ELO. Players may have
     * left the server already.
     */
    void recordMatch(String modeId, List<UUID> winners, List<UUID> losers);

    /**
     * Once ever for this name: the kills and the deaths of these modes go back to 0 for every
     * player (ever, of the day, of the week), after a copy of the stats files. For a change in how
     * they are counted: everyone starts again from the same rule. The rest of the stats stays.
     */
    default void resetKillsOnce(String name, java.util.Collection<String> modeIds) {
    }

    /**
     * A game of this mode is over without a winner (a draw: the time ran out, nobody left
     * standing): every player of it gets a game played and its XP, neither a win nor a loss; the
     * ELO and the streaks do not move. Players may have left the server already.
     */
    default void recordDraw(String modeId, List<UUID> players) {
    }

    /**
     * The player, back on the server, goes back into their game of this mode, which waited for them
     * (a disconnection in a game of Bed Wars): the lobby counts them in it again, as at its start.
     * The game puts them back in it. False, the default: the lobby cannot, the game lets them go.
     */
    default boolean backInGame(Player player, String modeId) {
        return false;
    }

    /**
     * The player leaves a game of this mode they still play (a forfeit: /spawn, Play again, leaving
     * the server), not one they are out of. Called before giving them back to the lobby. After a
     * ranked game that moves the ELO, the ranked queues stay closed to them for a while
     * (file.abandon-classe-minutes of the lobby's config.yml), as on the ranked servers.
     */
    default void forfeited(String modeId, UUID player) {
    }

    /**
     * A kill in a game of this mode (in a sumo: the victim fell off and the killer got the point).
     * The killer gets a kill and some Network XP, the victim a death (null when nobody died).
     * Counted in the stats and the kill leaderboards, of the day, the week and ever. A death
     * nobody gets the kill of (killer null: the void, a fall) is a death all the same.
     */
    void recordKill(String modeId, UUID killer, UUID victim);

    /**
     * As {@link #recordKill(String, UUID, UUID)}; for a Bed Wars final kill ({@code finalKill}),
     * the killer gets the Network XP, the points and the quests of a kill, but the kill is counted
     * in the final kills only ({@link #recordFinalKill}) and the death in the final deaths only
     * ({@link #recordFinalDeath}), not again in the kills and the deaths, as on Hypixel.
     */
    default void recordKill(String modeId, UUID killer, UUID victim, boolean finalKill) {
        if (!finalKill) {
            recordKill(modeId, killer, victim);
        }
    }

    /**
     * The player's ELO in this ranked mode (the starting ELO before their first game), shown in
     * the experience bar while they play it, as the RBW servers do; 0 for a mode that is not ranked.
     */
    default int elo(UUID player, String modeId) {
        return 0;
    }

    /**
     * The number of the ranked season now (saison.numero of the lobby), for what changes with the
     * season (the items a ranked game of Bed Wars does not sell); 1 for a lobby without seasons.
     */
    default int season() {
        return 1;
    }

    /**
     * The players with the most kills ever in this mode, best first, {@code count} at most: their
     * name as above the heads in the lobby, with their rank ("§d[PREMIUM§f+§d] §dSofiene"), and their
     * kills. For the boards of the free for all. Empty for a lobby without stats.
     */
    default List<Map.Entry<String, Integer>> topKills(String modeId, int count) {
        return Collections.emptyList();
    }

    /**
     * A Bed Wars final kill of this player in a game of this mode: counted in their stats. Returns
     * their final kills now, every mode together (the number Hypixel shows: "X was Y's final
     * #41,000"), or 0 when it is not counted (a party's private game, a lobby without stats).
     */
    default int recordFinalKill(String modeId, UUID killer) {
        return 0;
    }

    /**
     * A Bed Wars final death of this player in a game of this mode (out of the game, their bed
     * gone, killed or not): counted in their stats, for their FKDR. Not counted in a party's
     * private game or a lobby without stats.
     */
    default void recordFinalDeath(String modeId, UUID player) {
    }

    /**
     * A bed this player broke in a game of this mode: counted in their stats. Returns the beds they
     * broke now, every mode together, or 0 when it is not counted.
     */
    default int recordBedBroken(String modeId, UUID player) {
        return 0;
    }

    /**
     * True if this player plays a party's private game: the party against itself, counted in no
     * stats. The lobby knows it before the game starts.
     */
    default boolean inPrivateGame(UUID player) {
        return false;
    }

    /**
     * The settings the party leader chose for the private game this player plays (setting id: the
     * index of its choice in {@link PrivateSetting#choices}, or the bits of the items ticked for
     * {@link PrivateSetting#toggles}; 0 for that of a normal game), as the host of its mode offered
     * them ({@link MatchHost#privateSettings}); empty when none. The lobby knows them before the
     * game starts.
     */
    default Map<String, Integer> privateSettings(UUID player) {
        return Collections.emptyMap();
    }

    /**
     * True if this player's game is one where the Owner had a test tool on (/owner, Reach or
     * Scaffold): it counts for nobody, so a training keeps no record of it either.
     */
    default boolean inOwnerToolGame(UUID player) {
        return false;
    }

    /**
     * True if this player's private game came from the Private games (parties-privees, such as the
     * private top bridge): the practice of its mode, without rounds. A party that fills a mode of
     * the Duels plays it as everyone does, in no stats.
     */
    default boolean inPartyPractice(UUID player) {
        return false;
    }

    /**
     * True if these two players are in the same party of two or more, as the friends who queued a
     * Clutch Scenario 1v2 together: they play on one side. False without the lobby.
     */
    default boolean sameParty(UUID one, UUID other) {
        return false;
    }

    /**
     * The teams of a game changed while it plays (a game in turn: the 1v2 where each plays alone,
     * the Rotation 2v2 where each plays with each): for each player, their opponents are now the
     * players of the other teams (RagoBot fights them, the sidebar shows their ping). A lobby
     * without it ignores it.
     */
    default void teamsChanged(List<List<UUID>> teams) {
    }

    /**
     * A game sends this RagoBot towards a point (Rush Defense: the bed it rushes) while the player
     * it fights is not close: it bridges there as to a player, and fights the player once they come
     * near. Null: it goes back to the player. A lobby without RagoBot, or a player who is not one,
     * ignores it.
     */
    default void botGoal(UUID bot, Location goal) {
    }

    /**
     * A RagoBot of a game's own (Bot Lanes: the bots of each team that push its lanes), not a
     * player of the game: it joins the server, then stands at this place, and plays as the game
     * tells it ({@link #botGoal}, {@link #botTarget}) with the realistic skill of the RagoBot of a
     * player alone (strong: the one of the parties), bridging and digging the wool and end stone in
     * its way. The game gives it its kit, its team colour, and dismisses it ({@link #dismissBot})
     * when it is done; one left without orders for half a minute, or found in the lobby, leaves by
     * itself. The mode is the one of the game (the RagoBot is in that game for the lobby: its
     * scoreboard and its queues). Null when none can come: RagoBot off, the server's cap of game
     * RagoBots reached (ragobot.bots-de-partie), its body failed.
     */
    default Player summonBot(String mode, Location at, boolean strong) {
        return null;
    }

    /**
     * The player (or RagoBot) this game's own RagoBot fights now, chosen by the game; null: nobody,
     * it goes on to its goal. A RagoBot that is not a game's own ignores it.
     */
    default void botTarget(UUID bot, Player target) {
    }

    /** The game is done with this RagoBot of its own ({@link #summonBot}): it leaves the server. */
    default void dismissBot(UUID bot) {
    }

    /**
     * This game's own RagoBot plays from now on with the skill of the RagoBot of the parties
     * (strong) or of a player alone (Bot Lanes: the elite bots of a lane whose tower fell).
     */
    default void botSkill(UUID bot, boolean strong) {
    }

    /**
     * An item of another plugin in this player's lobby hotbar, in its last slot (that of the
     * profile) while it is set, as the red dye of an event the player waits for: a right click on
     * it runs {@code onUse}. It shows whenever they are in the lobby, and goes with a null item (or
     * when they leave the server). A lobby without it ignores it.
     */
    default void setHotbarExtra(Player player, ItemStack item, Consumer<Player> onUse) {
    }

    /**
     * Network XP earned in a training of this mode (the aim trainer gives it for the seconds on the
     * target and the score): the lobby adds it to the player's stats, tells them ("+12 Network XP
     * (aim trainer)") and shows a new level or rank. Nothing in a party's private game, nor for 0
     * or less. A lobby without Network XP ignores it.
     */
    default void giveXp(String modeId, UUID player, int xp, String reason) {
    }

    /**
     * The kit of this mode (kit: in the lobby's config.yml) as the player arranged it in the kit
     * editor, the book of the lobby hotbar: 36 stacks, the hotbar (0 to 8) then the inventory (9 to
     * 35), null for an empty slot. A game gives it with {@code player.getInventory().setContents(kit)}
     * when it starts. Null when the mode has no kit.
     */
    ItemStack[] kit(Player player, String modeId);

    /**
     * A kit that the game makes itself (a mode without kit: in config.yml), in the order the player
     * arranged it in an earlier game of this mode; as it is the first time. The lobby keeps the kit:
     * when the player arranges their inventory in a game, it remembers where each item went. A
     * second kit of a mode (another role: the defenders of the invis practice) is "mode/role".
     */
    default ItemStack[] arrange(Player player, String modeId, ItemStack[] kit) {
        return kit;
    }

    /**
     * The quick buy of the Bed Wars shop the player copied from Hypixel (the emerald of the kit
     * editor, or /hypixel import [name]): 21 Hypixel item ids, three rows of seven as in the
     * Hypixel shop, such as "wool", "stone_sword" or "speed_ii_potion_(45_seconds)"; null for an
     * empty slot. For the Bed Wars modes and Fast Shop, which lay out their shop with it. Null when
     * the player imported nothing.
     */
    List<String> hypixelQuickBuy(Player player);

    /**
     * The hotbar manager the player copied from Hypixel: for each of the 9 hotbar slots, the kind of
     * item that goes there ("Melee", "Blocks", "Tools", "Ranged", "Potions", "Utility", "Compass"),
     * null for a free slot. Null when the player imported nothing, or had no hotbar manager.
     */
    List<String> hypixelHotbar(Player player);

    /**
     * The lines a game shows in the player's sidebar while they play, top to bottom, between the
     * lobby's title and its address: 12 lines at most, 40 characters each, colour codes with §, ""
     * for a blank line. Null gives back the lobby's own game lines (the mode and the ping). The
     * lobby forgets them when the player comes back to it.
     */
    void setGameSidebar(Player player, List<String> lines);

    /**
     * What shows before the player's name, above their head and in the tab list, while they play:
     * their team as Hypixel shows it in Bed Wars ("§c§lR §c": the team's letter, then the name in
     * its colour). 16 characters at most, colour codes with §. Null gives back the player's rank.
     * The lobby forgets it when the player comes back to it. A lobby without name tags ignores it.
     */
    default void setGameNameTag(Player player, String prefix) {
    }

    /**
     * The line just above the player's hotbar (the action bar) while they play: the client shows it
     * for about three seconds, so a game sends it again each second to keep it. Colour codes with §,
     * "" to clear it. The lobby writes nothing there during a game. A lobby without one ignores it.
     */
    default void actionBar(Player player, String text) {
    }

    /**
     * The replays of the lobby: a game plugin records its games with them (/replay shows them to
     * the players afterwards). Null when the lobby keeps no replays (replays.actif: false).
     */
    default Replays replays() {
        return null;
    }

    /**
     * The challenge of the day of the trainings: its mode and what it asks ("Block clutch: 20
     * blocks"). The lobby shows it at the end of "Popular now", the top row of the compass, while
     * that mode is played; a click runs /challenge play for the player. Null: no challenge.
     */
    default void setDailyChallenge(String modeId, String label) {
    }

    /**
     * The player scored in a training of this mode (a clutch, a time, a run of the Fast Shop):
     * "Play a training" of the quests of a new player, and "Beat one of your records" when it is a
     * new personal best (better than one they had); the quests that count the successes and the
     * records move on. Nothing in a private game. Main thread.
     */
    default void trainingScored(Player player, String modeId, boolean personalBest) {
    }

    /**
     * The player scored on the challenge of the day of the trainings, in this mode: the quests of
     * the daily challenge move on. Main thread.
     */
    default void dailyChallengePlayed(Player player, String modeId) {
    }

    /**
     * A minute in a training of this mode, the player active in it (a click, a block): the quests
     * that count the minutes of training move on. Main thread.
     */
    default void trainedMinute(Player player, String modeId) {
    }

    /**
     * A board of this plugin on a point of the lobby (/lobby point): {@code lines} lines of text
     * floating above the point, each player reading their own ({@code text}, asked twice a second:
     * as many lines or fewer, the first on top), and what a click on it does ({@code click}: the
     * player, and true for a left click). A second board on the same point replaces the first.
     * Nothing shows while the point is not placed. Main thread.
     */
    default void setLobbyBoard(Plugin plugin, String point, int lines, Function<Player, List<String>> text,
            BiConsumer<Player, Boolean> click) {
    }

    /**
     * A leaderboard of the week of this plugin, rewarded with the lobby's when the week turns
     * (semaine: in the lobby's config.yml): its name ("Biggest clutches") and its players for a week
     * ("2026-W46", the ISO week in the time of Paris), best first, each with the score it shows
     * ("5.2 blocks"). The lobby asks for it once that week is over, on the main thread: the plugin
     * keeps the week before until then.
     */
    default void addWeeklyBoard(Plugin plugin, String name, Function<String, List<Map.Entry<UUID, String>>> ranking) {
    }

    /**
     * The records of the modes of this plugin (its trainings), shown under a mode in the menus of
     * the lobby in the place of its Daily Streak, which a training has no use for: for a mode and
     * the player who looks ({@code records}: the mode's id and the viewer), its record with its top
     * 3, or null for a mode without one (it keeps its Daily Streak). Asked each time a menu opens,
     * on the main thread. A second call of the same plugin replaces its first.
     */
    default void setModeRecords(Plugin plugin, BiFunction<String, UUID, ModeRecord> records) {
    }

    /** The friends of this player (/friend), for their place among their friends; none by default. */
    default Set<UUID> friends(UUID player) {
        return Collections.emptySet();
    }

    /**
     * A player won a game of Bed Wars Challenges with this challenge kept to the end: the lobby
     * keeps it done for good, unlocks its title (and that of all of them once all are done) and
     * tells them; a challenge done before is only told again. Nothing by default.
     */
    default void challengeCompleted(String modeId, UUID player, Challenge challenge) {
    }

    /** The challenges of Bed Wars Challenges this player has done; none by default. */
    default Set<Challenge> challengesDone(UUID player) {
        return Collections.emptySet();
    }

    /**
     * A clone of this player, at this place, that these viewers see (those who see the player): their
     * name, skin and armour, held in its hand (null: nothing), sprinting; no entity on the server (the
     * Decoy of the Bed Wars modes). A viewer's hit on it calls onHit with them, on the main thread. Null
     * when the lobby cannot make one (by default).
     */
    default PlayerClone spawnClone(Player owner, Location at, ItemStack held, Collection<? extends Player> viewers,
            Consumer<Player> onHit) {
        return null;
    }

    /**
     * True if this player plays a game that moves the ELO now: a ranked mode, from its queue (not a
     * party's game nor a /duel), not watched. Asked when a game starts: once the player is gone, the
     * lobby forgets it. False by default.
     */
    default boolean ratedGame(UUID player) {
        return false;
    }

    /**
     * A race against the recorded run of another player is over (an asynchronous mode, Ghost
     * Ranked): a game for the player who raced only. outcome: 1 won, -1 lost, 0 a draw. rated: what
     * {@link #ratedGame} said when the race started. ghostOwner: whose run it was (kept as the
     * opponent of the ranked game: their ban for cheating gives back the ELO lost to their run), null
     * for a run of the server. Nothing by default.
     */
    default void recordRace(String modeId, UUID player, int outcome, UUID ghostOwner, boolean rated) {
    }

    /** True if this player is banned from the server now; false by default. */
    default boolean banned(UUID player) {
        return false;
    }

    /**
     * How a ghost of this player looks: {name, skin value, skin signature}, Mojang's signed skin ("" for
     * none); the nick and no skin for a nicked player. Null by default.
     */
    default String[] ghostLook(Player player) {
        return null;
    }

    /**
     * A figure of a player with this name (16 characters at most, colour codes included) and this
     * signed skin ("" for Steve), at this place, that these viewers see: no entity on the server (the
     * ghost of Ghost Ranked). Null when the lobby cannot make one (by default).
     */
    default GhostFigure spawnFigure(String name, String skinValue, String skinSignature, Location at,
            Collection<? extends Player> viewers) {
        return null;
    }

    /**
     * The places of a game of this mode at its end, first to last: each list holds the players of
     * one place, the sides level with each other in the same list (a draw: everyone in the first).
     * The players who left the game are in it too, where the game put them. Called before {@link
     * #recordMatch} or {@link #recordDraw}, which count the game as before. For the Rago Cup, which
     * gives its points from the places; a lobby without it ignores them.
     */
    default void recordPlacing(String modeId, List<List<UUID>> places) {
    }

    /** True while a Rago Cup is announced or played on this server (/cup): no other event then. */
    default boolean cupRunning() {
        return false;
    }

    /** True if this player is registered in the Rago Cup announced or played. */
    default boolean inCup(UUID player) {
        return false;
    }

    /**
     * True for a mode the Rago Cup alone plays (hidden, out of the queues): a game of it is one
     * group of a round of the cup, closed to everyone else, never joined to another.
     */
    default boolean cupMode(String modeId) {
        return false;
    }

    /**
     * The events hosted with /host (RagoPractice) tell here whether one is announced or played: the
     * Rago Cup is not hosted then, as they are not while it is on ({@link #cupRunning}). Nothing by
     * default.
     */
    default void setEventsBusy(BooleanSupplier busy) {
    }
}
