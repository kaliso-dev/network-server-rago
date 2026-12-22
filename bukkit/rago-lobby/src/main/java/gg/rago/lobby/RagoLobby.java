package gg.rago.lobby;

import gg.rago.game.GameMode;
import gg.rago.lobby.api.Challenge;
import gg.rago.lobby.api.LobbyService;
import gg.rago.lobby.api.MatchHost;
import gg.rago.lobby.api.ModeRecord;
import gg.rago.lobby.api.Replays;
import gg.rago.lobby.api.VoidGenerator;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.logging.Level;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;

/**
 * RagoLobby: the main lobby of Rago Practice. The spawn and its protection, the hotbar, the mode
 * selector and its local queues, the sidebar, and hiding players; the network around them: the
 * Network level and the ranks, the Rago Points and the shop, the ranked divisions, friends and
 * private messages, the staff's tools and sanctions. The game plugins plug into it through
 * {@link LobbyService}. See the module README.
 */
public final class RagoLobby extends JavaPlugin implements LobbyService {

    private LobbySettings settings;
    private LobbyState state;
    private Visibility visibility;
    private QueueController queues;
    private ModeMenu menu;
    /** "What do you want to do?", at the first arrival. */
    private FirstJoinMenu firstJoin;
    private LobbyScoreboard scoreboard;
    /** Writes files (spawn.yml, points.yml) away from the main thread, one at a time. */
    private ExecutorService writer;
    /**
     * The reset of every player's stats asked by the owner on 23/11/2026 (the XP, the levels, the
     * wins, the kills, the ELO; not the Rago Points, the ranks, the cosmetics, the friends, the
     * settings). Done once: its name is kept in plugins/RagoLobby/stats-remises-a-zero.txt. No other
     * reset of the stats, the records or the leaderboards until the release.
     */
    static final String STATS_RESET = "stats-2026-11";
    private LobbyPoints points;
    private LobbyNpcs npcs;
    private DailyChest daily;
    private QuestsNpc questsNpc;
    private XpBoosters boosters;
    private LobbyGadgets gadgets;
    private FakeEntities fakes;
    private Billboards billboards;
    private DuelRequests duels;
    private PartyDuels partyDuels;
    private StatsService stats;
    private StatsDisplays statsDisplays;
    private NetworkRanks ranks;
    private NameLooks names;
    private final Spectating spectating = new Spectating(this);
    private KitLayouts kits;
    private KitEditor kitEditor;
    private HypixelProfiles hypixel;
    private Skins skins;
    private NpcSkins npcSkins;
    private AccountSkins accountSkins;
    private Parties parties;
    /** The clans (/clan), their chat and their tags. */
    private Clans clans;
    /** RagoBot, invited into the parties (/p invite RagoBot). */
    private RagoBots bots;
    /** outils-owner: of config.yml, read at the start. */
    private OwnerTools.Settings ownerSettings;
    private OwnerTools ownerTools;
    private ServerSettings server;
    private Profiles profiles;
    /** The Rago Cup (/cup, coupe-rago: of config.yml): an evening event of our modes. */
    private RagoCup cup;
    /** True while an event of /host (RagoPractice) is announced or played; never without it. */
    private volatile BooleanSupplier eventsBusy = () -> false;
    private ShopMenu shop;
    /** The store: everything sold, the starter pack first (/pack, the chest of the shop). */
    private StoreMenu store;
    private StyleMenu styleMenu;
    private LevelMenu levelMenu;
    private Nicks nicks;
    /** The clones only the clients see: the Decoy of the Bed Wars modes ({@link #spawnClone}). */
    private PlayerClones clones;
    private GhostFigures figures;
    private HeadLines headLines;
    private ProfileMenu profileMenu;
    private TitlesMenu titlesMenu;
    private ChallengesMenu challengesMenu;
    /** The achievements of the players (/achievements). */
    private PlayerAchievements achievements;
    /** The ten best of each ranked ELO, season by season (/halloffame). */
    private HallOfFame hallOfFame;
    private Social social;
    private CosmeticEffects cosmetics;
    private Punishments punishments;
    private StaffTools staff;
    private final StaffPanel staffPanel = new StaffPanel(this);
    private ServerInfo info;
    /** The games recorded and /replay. */
    private ReplayService replays;
    /** The kills of each player in their current game, for the MVP of a ranked game. */
    private final Map<UUID, Integer> gameKills = new HashMap<>();
    /** The players who turned /fly on in the lobby. */
    /** The players whose arrival the lobby was already told since they joined. */
    private final Set<UUID> arrivedOnce = new HashSet<>();
    /** The players leaving their game themselves (/spawn): not put back in a queue on their own. */
    private final Set<UUID> leaving = new HashSet<>();
    /** The opponents of each player's last game, for /report alone after it. */
    private final Map<UUID, List<UUID>> lastOpponents = new HashMap<>();
    /** The mode the Play again paper queues, for each player back from a game (see NextGame). */
    private final Map<UUID, String> playAgain = new HashMap<>();
    /** Until when the Play again paper stays in the hotbar (then [PLAY AGAIN] and /playagain only). */
    private final Map<UUID, Long> paperUntil = new HashMap<>();
    /** The items of other plugins in the last slot of the hotbar (setHotbarExtra), and their right click. */
    private final Map<UUID, ItemStack> extraItems = new HashMap<>();
    private final Map<UUID, java.util.function.Consumer<Player>> extraUses = new HashMap<>();
    /** How long the Play again paper stays in the hotbar after a game. */
    static final long PLAY_AGAIN_PAPER_MS = 10000L;
    private final NextGame nextGame = new NextGame(this);
    /** The line above the hotbar: where the player stands (watching, a game to rejoin, the queue). */
    private final StatusBar statusBar = new StatusBar(this);
    /** The players who wait in a queue without a move for 5 minutes leave it. */
    private final QueueIdle queueIdle = new QueueIdle(this);
    /** The seconds a won game lasts after its end (fin-de-partie-secondes). */
    private int endSeconds = 3;
    /** The ranked queues closed for a while after a forfeit (file.abandon-classe-minutes). */
    private RankedBans rankedBans = new RankedBans(5);
    private int seconds;
    /** The leaderboards of the week: the week counted, the last results (semaine.yml). */
    private WeeklyRewards.State weekly;
    /** The leaderboards of the week of the other plugins, by name, and whose they are. */
    private final Map<String, WeeklyRewards.Board> weeklyBoards = new LinkedHashMap<>();
    private final Map<String, Plugin> weeklyOwners = new HashMap<>();
    /** The players who read the last results of the week since the start. */
    private final Set<UUID> weeklyShown = new HashSet<>();
    /** The boards of the other plugins on the lobby points, by point. */
    private final Map<String, PluginBoard> pluginBoards = new LinkedHashMap<>();

    /** A board of another plugin on a point of the lobby ({@link #setLobbyBoard}). */
    private static final class PluginBoard {
        final Plugin plugin;
        final String point;
        final int lines;
        final Function<Player, List<String>> text;
        final BiConsumer<Player, Boolean> click;
        /** True once its plugin is gone: it shows nothing until the boards are placed again. */
        boolean gone;

        PluginBoard(Plugin plugin, String point, int lines, Function<Player, List<String>> text, BiConsumer<Player, Boolean> click) {
            this.plugin = plugin;
            this.point = point;
            this.lines = lines;
            this.text = text;
            this.click = click;
        }
    }

    /** config.yml, read as UTF-8 ({@link Utf8Config}): Bukkit 1.8 reads it in the system's charset. */
    private FileConfiguration utf8Config;

    @Override
    public FileConfiguration getConfig() {
        if (utf8Config == null) {
            reloadConfig();
        }
        return utf8Config;
    }

    @Override
    public void reloadConfig() {
        utf8Config = Utf8Config.read(new File(getDataFolder(), "config.yml"), getResource("config.yml"), getLogger());
    }

    @Override
    public void saveConfig() {
        File file = new File(getDataFolder(), "config.yml");
        try {
            Files.createDirectories(getDataFolder().toPath());
            Files.write(file.toPath(), getConfig().saveToString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "Could not save " + file, e);
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        LobbySettings.asWritten(getConfig());
        try {
            settings = LobbySettings.load(getConfig());
            server = ServerSettings.load(getConfig());
            LobbySettings.checkRanks(settings.npcs(), server.ranks());
            endSeconds = Math.max(0, Math.min(10, getConfig().getInt("fin-de-partie-secondes", 3)));
            rankedBans = new RankedBans(getConfig().getInt("file.abandon-classe-minutes", 5));
            ownerSettings = OwnerTools.Settings.read(getConfig().getConfigurationSection("outils-owner"));
        } catch (IllegalArgumentException e) {
            getLogger().severe("config.yml is invalid, RagoLobby is disabled: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        for (String line : ServerInfo.tooWide(server.motd())) {
            getLogger().warning("motd: \"" + ChatColor.stripColor(line) + "\" is " + LobbyWelcome.width(line) + " pixels wide, the server list"
                    + " shows " + ServerInfo.MOTD_WIDTH + ": it wraps and hides the line under it");
        }
        // before any player: an NPC's first packet and a Netty listener must not load them together
        PacketWarmup.preload(getFile(), getClassLoader(), getLogger());
        // rago.cosmetic.(id): a cosmetic a rank gives (VIP's), never an operator's by default
        for (Cosmetic cosmetic : server.cosmetics().values()) {
            String name = Cosmetic.PERMISSION + cosmetic.id();
            if (getServer().getPluginManager().getPermission(name) == null) {
                getServer().getPluginManager().addPermission(new org.bukkit.permissions.Permission(name,
                        "Owns the cosmetic " + cosmetic.id() + " (a rank gives it)", org.bukkit.permissions.PermissionDefault.FALSE));
            }
        }
        World world = loadWorld(settings.world());
        SpawnPoint spawn;
        try {
            spawn = SpawnPoint.read(new File(world.getWorldFolder(), SpawnPoint.FILE_NAME));
            if (spawn == null) {
                // Before the spawn moved into the map's folder, it was in the plugin folder.
                spawn = SpawnPoint.read(new File(getDataFolder(), SpawnPoint.FILE_NAME));
            }
        } catch (IOException e) {
            getLogger().warning(e.getMessage() + ": the spawn of the world is used");
            spawn = null;
        }
        if (spawn == null) {
            Location worldSpawn = world.getSpawnLocation();
            spawn = new SpawnPoint(worldSpawn.getBlockX() + 0.5, worldSpawn.getBlockY(), worldSpawn.getBlockZ() + 0.5, 0f, 0f);
        }
        quietWorld(world);
        try {
            points = LobbyPoints.read(new File(world.getWorldFolder(), LobbyPoints.FILE_NAME));
        } catch (IOException e) {
            getLogger().warning(e.getMessage() + ": the points of the lobby are ignored");
            points = new LobbyPoints();
        }

        writer = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "RagoLobby-writer");
            thread.setDaemon(true);
            return thread;
        });
        state = new LobbyState(world, spawn);
        visibility = new Visibility();
        PartyBook partyBook = new PartyBook();
        queues = new QueueController(this, settings, state, partyBook, this::queuesChanged);
        stats = new StatsService(this, settings.defaultRating(), settings.levels(), server, writer, this::write, this::xpChanged);
        weekly = readWeekly();
        queues.setBook(stats.book());
        queues.setPreGame(server.preGame());
        names = new NameLooks(stats.book(), server);
        ranks = new NetworkRanks(stats.book(), names);
        ranks.setTitles(id -> {
            Titles.Title worn = server.titles().worn(stats.book().get(id));
            return worn == null ? "" : worn.tag();
        });
        warnUnknownTitleModes();
        profiles = new Profiles(this, server, stats, ranks, names);
        boosters = new XpBoosters(this, profiles, stats.book(), state);
        // The rank's boost (PREMIUM: x1.5), times 2 while an XP booster runs.
        stats.book().setBoost(id -> names.xpBoost(id) * boosters.multiplier(id));
        // RagoBot has no stats of its own: its games count for the players against it
        stats.book().setCounted(id -> !RagoBots.isBot(id));
        // FUN PRACTICE out of the totals: the leaderboards, the head of the stats (Abel, 29/11)
        java.util.Set<String> outOfStats = settings.outOfStats();
        stats.book().setInTotals(mode -> !outOfStats.contains(mode));
        queues.setPriorities(names::queuePriority);
        queues.setAccepts(this::acceptsPing);
        stats.setCoinBoost(boosters::coinMultiplier);
        stats.setPrestiges(this::prestige);
        stats.setStreaks(this::streakHeard);
        social = new Social(this, stats, profiles);
        punishments = new Punishments(this, stats.book(), writer, this::write);
        punishments.setBanListener(stats::banned);
        punishments.load();
        staff = new StaffTools(this, server, punishments);
        visibility.setVanish(staff::vanished);
        info = new ServerInfo(this, server);
        cosmetics = new CosmeticEffects(this, profiles, state);
        parties = new Parties(this, partyBook, state, ranks);
        parties.setQueues(queues);
        parties.setGate(social::acceptsParty);
        clans = readClans();
        ranks.setClanTags(clans::shownTag);
        kits = new KitLayouts(this, writer, this::write);
        hypixel = new HypixelProfiles(this, settings.hypixelKey(), writer, this::write);
        hypixel.setOnImported(id -> gettingStarted(id, GettingStarted.Step.QUICK_BUY));
        kitEditor = new KitEditor(this, settings, kits, state, this::giveHotbar, hypixel);
        menu = new ModeMenu(settings, queues, stats.book());
        scoreboard = new LobbyScoreboard(settings, queues, stats.book(), state, names);
        scoreboard.setClanTags(clans::shownTag);
        duels = new DuelRequests(settings, state, queues);
        duels.setGate(social::acceptsDuel);
        duels.setFrozen(this::isFrozen);
        menu.setDuels(duels);
        partyDuels = new PartyDuels(settings, state, queues, partyBook, ranks);
        partyDuels.setGate(social::acceptsDuel);
        partyDuels.setFrozen(this::isFrozen);
        menu.setPartyDuels(partyDuels);
        firstJoin = new FirstJoinMenu(this, settings, queues, menu);
        // once every file is read: the week may have turned while the server was off
        stats.load(this::checkWeek);
        // then, once ever: every player's stats start again from nothing (the owner, 23/11/2026),
        // a copy of them kept
        stats.resetStatsOnce(STATS_RESET);
        fakes = new FakeEntities(this, world);
        fakes.start();
        getServer().getPluginManager().registerEvents(fakes, this);
        billboards = new Billboards(this, world, settings.billboards());
        getServer().getPluginManager().registerEvents(billboards, this);
        StatsMenu statsMenu = new StatsMenu(settings, stats.book());
        statsDisplays = new StatsDisplays(settings, stats.book(), statsMenu, fakes);
        statsDisplays.setWeekly(server.weekly(), weeklyBadgeText());
        skins = new Skins(this, stats);
        statsDisplays.setSkins(skins::of);
        statsDisplays.setNames(names::stillDisplay);
        shop = new ShopMenu(profiles, stats.book());
        profileMenu = new ProfileMenu(this, profiles, social, stats, statsMenu, shop);
        levelMenu = new LevelMenu(stats.book(), server);
        levelMenu.setStartSteps(this::gettingStartedSteps);
        profileMenu.setLevels(levelMenu);
        styleMenu = new StyleMenu(profiles, stats.book());
        styleMenu.setRewardLevel(server.levelRewards()::levelOf);
        styleMenu.setBack((p, right) -> profileMenu.open(p));
        shop.setStyles(styleMenu);
        shop.setBoosters(boosters);
        profileMenu.setStyles(styleMenu);
        titlesMenu = new TitlesMenu(settings, profiles);
        titlesMenu.setBack((p, right) -> profileMenu.open(p));
        profileMenu.setTitles(titlesMenu);
        challengesMenu = new ChallengesMenu(profiles);
        challengesMenu.setBack((p, right) -> titlesMenu.open(p));
        // Bed Wars Challenges out of the menus (Abel, 8/12: « Ranked Bedwars Challenge : Enlever »): its titles stay, no Play
        ModeDisplay challenges = settings.display(ChallengesMenu.MODE);
        if (challenges != null && !challenges.hidden()) {
            challengesMenu.setPlay((p, right) -> openModesOf(p, ChallengesMenu.MODE));
        }
        titlesMenu.setChallenges(challengesMenu);
        achievements = new PlayerAchievements(stats, id -> {
            GameMode mode = settings.catalog().get(id);
            return mode != null && mode.ranked();
        });
        achievements.setBack((p, right) -> profileMenu.open(p));
        profileMenu.setAchievements(achievements);
        hallOfFame = new HallOfFame(stats, this::settings, () -> server().season());
        statsDisplays.setHallOfFame(hallOfFame);
        statsMenu.setTitles(server.titles());
        store = new StoreMenu(profiles, stats.book(), shop, styleMenu, boosters);
        shop.setStore(store::open);
        npcs = new LobbyNpcs(settings, state, points, queues, menu, fakes, statsDisplays);
        // the Shop NPC opens the Rago Shop, as the emerald does (Abel, 29/11: « Le PNJ shop doit
        // afficher le Menu Shop comme dans L'emerald »); the starter pack is its chest, and /pack
        npcs.setShop(shop::open);
        // -Drago.mineskin.api=... points the signing elsewhere (a test server); MineSkin else.
        npcSkins = new NpcSkins(this, System.getProperty("rago.mineskin.api", MineSkin.API), settings.mineskinKey(), this::write);
        List<String> skinIds = new ArrayList<>();
        for (LobbyNpc npc : settings.npcs()) {
            if (npc.skin() != null) {
                skinIds.add(npc.skin());
            }
        }
        skinIds.add(QuestsNpc.SKIN);
        npcSkins.load(skinIds);
        npcs.setSkins(npcSkins::get);
        // skin-joueur: the skin of a Minecraft account, read from Mojang (skins-joueurs.yml keeps it)
        accountSkins = new AccountSkins(this, this::write);
        accountSkins.load();
        npcs.setAccountSkins(accountSkins::get);
        npcs.setRanks(id -> server.ranks().get(id));
        getServer().getPluginManager().registerEvents(npcs, this);
        // RagoBot wears the skin of its account (qRago), from the same file
        bots = new RagoBots(this, settings.bots(), state, partyBook, accountSkins::get);
        partyBook.setMayLead(id -> !RagoBots.isBot(id));
        parties.setBots(bots);
        getServer().getPluginManager().registerEvents(bots, this);
        // outils-owner: the Owner's test tools (/owner), for their account only
        ownerTools = new OwnerTools(this, state, ownerSettings);
        getServer().getPluginManager().registerEvents(ownerTools, this);
        getCommand("owner").setExecutor(ownerTools);
        getCommand("owner").setTabCompleter(ownerTools);
        // coupe-rago: the Rago Cup (/cup); bad values stop the cup alone, not the lobby
        CupSettings cupSettings;
        try {
            cupSettings = CupSettings.read(getConfig().getConfigurationSection("coupe-rago"));
        } catch (IllegalArgumentException e) {
            getLogger().severe("config.yml: " + e.getMessage() + ": the Rago Cup is off");
            cupSettings = null;
        }
        CupHistory cupHistory = new CupHistory(new File(getDataFolder(), CupHistory.FILE_NAME), this::write);
        try {
            cupHistory.load();
        } catch (Exception e) {
            getLogger().severe(CupHistory.FILE_NAME + " could not be read (" + e.getMessage() + "): it is kept as it is,"
                    + " the cups played now are not written in it");
        }
        cup = new RagoCup(this, cupSettings, cupHistory);
        getCommand("cup").setExecutor(cup);
        getCommand("cup").setTabCompleter(cup);
        scoreboard.setCupLines(cup::sidebar);

        getServer().getPluginManager().registerEvents(new LobbyListener(this, state, visibility), this);
        // every world of the server: the lobby's, the maps, the arenas (those loaded later too: the listener)
        for (World loaded : getServer().getWorlds()) {
            clearSky(loaded);
        }
        getServer().getPluginManager().registerEvents(new PlayerMenu(this, statsMenu), this);
        getServer().getPluginManager().registerEvents(new HostWatcher(queues), this);
        getServer().getPluginManager().registerEvents(punishments, this);
        // before the parties: a muted player does not talk in the party channel either
        getServer().getPluginManager().registerEvents(staff, this);
        getServer().getPluginManager().registerEvents(ranks, this);
        getServer().getPluginManager().registerEvents(parties, this);
        getServer().getPluginManager().registerEvents(clans, this);
        getServer().getPluginManager().registerEvents(cosmetics, this);
        getServer().getPluginManager().registerEvents(info, this);
        getServer().getPluginManager().registerEvents(new PearlGuard(), this);
        gadgets = new LobbyGadgets(this);
        getServer().getPluginManager().registerEvents(gadgets, this);
        nicks = new Nicks();
        nicks.start();
        clones = new PlayerClones(this);
        clones.start();
        figures = new GhostFigures(this);
        figures.start();
        profiles.names().setNicks(nicks::nick);
        headLines = new HeadLines(world, this::headLine);
        headLines.start();
        scoreboard.setLevelAbove(world, this::levelAbove);
        getServer().getPluginManager().registerEvents(headLines, this);
        cosmetics.start();
        getServer().getPluginManager().registerEvents(kitEditor, this);
        getServer().getPluginManager().registerEvents(queueIdle, this);
        getServer().getPluginManager().registerEvents(new HelpMenu(this), this);
        replays = new ReplayService(this, getConfig());
        if (replays.enabled()) {
            getServer().getPluginManager().registerEvents(replays, this);
            replays.start();
        }
        LobbyCommands commands = new LobbyCommands(this);
        for (String name : new String[] {"lobby", "spawn", "playagain", "queue", "play", "ranked", "duel", "hypixel", "party", "pc",
                "chat", "replay", "privategame", "rejoin", "clan", "clanchat", "forcestart"}) {
            getCommand(name).setExecutor(commands);
            getCommand(name).setTabCompleter(commands);
        }
        NetworkCommands network = new NetworkCommands(this);
        for (String name : NetworkCommands.NAMES) {
            getCommand(name).setExecutor(network);
            getCommand(name).setTabCompleter(network);
        }
        getServer().getServicesManager().register(LobbyService.class, this, this, ServicePriority.Normal);

        getServer().getScheduler().runTaskTimer(this, () -> {
            seconds++;
            queues.tick();
            parties.tick();
            clans.tick();
            social.expire();
            staff.tick(seconds);
            info.tick(seconds);
            boosters.tick();
            for (Player player : getServer().getOnlinePlayers()) {
                // The stats are read after the start: the ranks follow once they are there.
                ranks.refresh(player);
            }
            scoreboard.updateAll();
            queueIdle.tick();
            statusBar.tick();
            headLines.tick();
            bots.second();
            ownerTools.second();
            cup.tick();
            menu.refreshOpen();
            npcs.update();
            if (seconds % 20 == 0) {
                checkWeek();
            }
            if (seconds % PlayerAchievements.CHECK_SECONDS == 0) {
                for (Player player : getServer().getOnlinePlayers()) {
                    if (!RagoBots.isBot(player)) {
                        achievements.check(player);
                    }
                }
            }
        }, 20L, 20L);
        getServer().getScheduler().runTaskTimer(this, fakes::tick, 10L, 10L);
        // RagoBot plays each tick, as a client sends its moves each tick
        getServer().getScheduler().runTaskTimer(this, bots::tick, 1L, 1L);
        getServer().getScheduler().runTaskTimer(this, billboards::tick, 1L, 1L);
        // In a game, the health under the names: a hit shows at once.
        getServer().getScheduler().runTaskTimer(this, scoreboard::updateHealth, 20L, 1L);
        // The names above the heads, twice a second (their colour stays fixed there).
        getServer().getScheduler().runTaskTimer(this, scoreboard::updateNames, 15L, 10L);
        // The animated colours of name run along the names in the tab list only, about three times a
        // second (every 6 ticks): slow enough to read the name.
        getServer().getScheduler().runTaskTimer(this, () -> {
            names.advance();
            scoreboard.updateListNames();
        }, 16L, 6L);
        daily = new DailyChest(this, profiles);
        shop.setDaily(daily);
        questsNpc = new QuestsNpc(stats.book(), server, levelMenu::openQuests);
        questsNpc.setStartSteps(this::gettingStartedSteps);
        questsNpc.setSkins(npcSkins::get);
        // a skin of an account that changed since the last start: the NPCs are placed again
        accountSkins.onChange(this::placeDecor);
        int placed = placeDecor();
        List<String> missing = npcs.missingPoints();
        getLogger().info(placed + " NPCs and leaderboards placed" + (missing.isEmpty() ? ""
                : ", no point for: " + String.join(", ", missing) + " (/lobby point <name>)"));
        // The skins never signed: the NPCs wear Steve until MineSkin answers, then are placed again.
        npcSkins.sign(this::placeDecor);
        // The images of the billboards, drawn on maps off the main thread: placed once drawn.
        billboards.load(this::placeDecor);

        // After a /reload: everyone online is brought back to the lobby.
        for (Player player : getServer().getOnlinePlayers()) {
            kits.load(player.getUniqueId());
            hypixel.load(player.getUniqueId());
            profiles.apply(player);
            arrivedOnce.add(player.getUniqueId());
            sendToLobby(player, true);
        }
        getLogger().info("Lobby in the world " + world.getName() + ", " + settings.modes().size() + " modes: "
                + settings.catalog().all());
        getLogger().info(hypixel.enabled() ? "Hypixel import on: players can copy their Bed Wars shop (/hypixel import)"
                : "Hypixel import off: no API key in hypixel.cle-api of config.yml");
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
        if (cup != null) {
            // no podium nor record: the games on play on as ordinary games
            cup.shutdown();
        }
        if (daily != null) {
            // a Daily Chest that spins gives its reward, saved with the others below
            daily.stop();
        }
        if (bots != null) {
            // no RagoBot without its plugin: it would stand still
            bots.removeAll();
        }
        if (replays != null && replays.enabled()) {
            replays.stop();
        }
        if (npcs != null) {
            npcs.removeAll();
        }
        if (fakes != null) {
            fakes.stop();
        }
        if (clones != null) {
            clones.stop();
        }
        if (figures != null) {
            figures.stop();
        }
        if (kitEditor != null) {
            kitEditor.closeAll();
        }
        if (cosmetics != null) {
            cosmetics.stop();
        }
        if (gadgets != null) {
            gadgets.clear();
        }
        if (headLines != null) {
            headLines.stop();
        }
        if (nicks != null) {
            nicks.stop();
        }
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof ClickMenu) {
                player.closeInventory();
            }
        }
        if (hypixel != null) {
            hypixel.stop();
        }
        if (skins != null) {
            skins.stop();
        }
        if (npcSkins != null) {
            npcSkins.stop();
        }
        if (accountSkins != null) {
            accountSkins.stop();
        }
        if (writer != null) {
            writer.shutdown();
            try {
                writer.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            writer = null;
        }
    }

    // --- The lobby world ------------------------------------------------------------------------

    /** The lobby world: loaded by RagoBuildTools, or by us; created empty if it does not exist. */
    private World loadWorld(String name) {
        World world = getServer().getWorld(name);
        if (world != null) {
            return world;
        }
        boolean exists = new File(new File(getServer().getWorldContainer(), name), "level.dat").isFile();
        world = new WorldCreator(name).generator(new VoidGenerator()).generateStructures(false).createWorld();
        if (!exists) {
            int y = VoidGenerator.PLATFORM_Y;
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    world.getBlockAt(x, y, z).setType(Material.QUARTZ_BLOCK);
                }
            }
            world.setSpawnLocation(0, y + 1, 0);
            world.save();
            getLogger().info("World " + name + " created: an empty world with a platform. Put your map instead"
                    + " (monde: in config.yml), then /lobby setspawn.");
        }
        return world;
    }

    /** No night, no rain, no mobs, no PvP in the lobby world. */
    private static void quietWorld(World world) {
        clearSky(world);
        world.setGameRuleValue("doMobSpawning", "false");
        world.setGameRuleValue("doFireTick", "false");
        world.setGameRuleValue("mobGriefing", "false");
        world.setPVP(false);
    }

    /**
     * No rain, no thunder, and noon for good, in any world of the server (each player keeps the time
     * of day of their settings, their own sky).
     */
    static void clearSky(World world) {
        world.setStorm(false);
        world.setThundering(false);
        world.setGameRuleValue("doDaylightCycle", "false");
        world.setTime(NOON);
    }

    /** The time of every world: noon, the sun at its highest. */
    static final long NOON = 6000L;

    // --- Players --------------------------------------------------------------------------------

    /** Back from a game, /spawn or /l: to the point of point-retour: (the spawn without it). */
    @Override
    public void sendToLobby(Player player) {
        sendToLobby(player, false);
    }

    /**
     * Into the lobby: on joining the server, to the spawn; else (back from a game, /spawn, /l) to
     * the return point when it is placed (Abel, 1/12), the spawn without it.
     */
    void sendToLobby(Player player, boolean joining) {
        UUID id = player.getUniqueId();
        final String lastMode = state.gameOf(id);
        final List<UUID> lastOpponents = new ArrayList<>(state.opponentsOf(id));
        final boolean left = leaving.contains(id);
        // back from watching a game (/spectate): no Play again of a mode they did not play
        boolean fromGame = lastMode != null && !state.isWatching(id);
        if (fromGame) {
            // the paper of the game before goes: NextGame gives the one of this game
            playAgain.remove(id);
            if (!lastOpponents.isEmpty()) {
                this.lastOpponents.put(id, lastOpponents);
            }
            // the first of the modes played recently, in the bottom row of the compass
            PlayerStats profile = profiles == null ? null : profiles.of(player);
            if (profile != null && !lastMode.equals(profile.recentModes().isEmpty() ? null : profile.recentModes().get(0))) {
                profile.played(lastMode);
                stats.save(profile);
            }
        }
        state.leaveGame(player.getUniqueId());
        scoreboard.setGameLines(player.getUniqueId(), null);
        scoreboard.setGamePrefix(player.getUniqueId(), null);
        if (state.isBuilding(player)) {
            state.toggleBuilding(player.getUniqueId());
        }
        player.teleport(joining ? state.spawn() : returnSpot());
        resetForLobby(player);
        if (fromGame || !arrivedOnce.contains(player.getUniqueId())) {
            arrivedOnce.add(player.getUniqueId());
            info.arrived(player);
        }
        if (fromGame) {
            // after the game's last words (XP, points, ELO): [PLAY AGAIN], [REMATCH]
            getServer().getScheduler().runTaskLater(this, () -> nextGame.offer(player, lastMode, lastOpponents, left), 20L);
        } else if (joining) {
            // back on the server while the game they left with /l still waits for them: [REJOIN]
            getServer().getScheduler().runTaskLater(this, () -> {
                if (player.isOnline() && state.isInLobby(player) && queues.rejoinable(player)) {
                    nextGame.offerRejoin(player);
                }
            }, 40L);
        }
        if (replays != null && replays.enabled()) {
            // the [REPLAY] clicked at the end of the game
            replays.backInLobby(player);
        }
    }

    /** The players /report alone lists: the opponents of the player's game, else of their last one. */
    List<UUID> opponentsToReport(Player player) {
        UUID id = player.getUniqueId();
        if (state.isInGame(player) && !state.isWatching(id)) {
            List<UUID> now = new ArrayList<>(state.opponentsOf(id));
            if (!now.isEmpty()) {
                return now;
            }
        }
        List<UUID> last = lastOpponents.get(id);
        return last == null ? Collections.<UUID>emptyList() : last;
    }

    /** Where players come back to the lobby: the return point, else the spawn. */
    private Location returnSpot() {
        SpawnPoint back = points.get(settings.returnPoint());
        return back == null ? state.spawn() : back.in(state.world());
    }

    /** The player's own sky (/settings): the server's noon, a sunset or the night. */
    void applyTime(Player player) {
        PlayerStats profile = profiles.of(player);
        long ticks = profile == null ? -1L : profile.timeOfDay().ticks();
        if (ticks < 0) {
            player.resetPlayerTime();
        } else {
            player.setPlayerTime(ticks, false);
        }
    }

    /** Puts the player in the lobby state where they stand. */
    void resetForLobby(Player player) {
        player.setGameMode(org.bukkit.GameMode.ADVENTURE);
        // /fly is kept: back from a game, or on coming back to the server, the player flies at once
        boolean fly = flies(player);
        player.setAllowFlight(fly);
        player.setFlying(fly);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(5f);
        player.setExhaustion(0f);
        player.setFireTicks(0);
        player.setFallDistance(0f);
        showLevel(player);
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        applyLobbySpeed(player);
        applyTime(player);
        giveHotbar(player);
        scoreboard.show(player);
        visibility.showAll(player);
    }

    /** The XP bar shows the Network level, and how far the player is towards the next one. */
    private void showLevel(Player player) {
        PlayerStats mine = stats.book().get(player.getUniqueId());
        int xp = mine == null ? 0 : mine.xp();
        player.setLevel(settings.levels().level(xp));
        player.setExp(settings.levels().progress(xp));
    }

    /** The highest Speed of the lobby. */
    static final int MAX_LOBBY_SPEED = 3;

    /** The Speed the player chose for the lobby, if their rank has it (rago.perk.speed). */
    void applyLobbySpeed(Player player) {
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
        PlayerStats mine = stats.book().get(player.getUniqueId());
        int level = mine == null ? 0 : mine.lobbySpeed();
        if (level > 0 && player.hasPermission("rago.perk.speed") && state.isProtected(player)) {
            player.addPotionEffect(new PotionEffect(org.bukkit.potion.PotionEffectType.SPEED, Integer.MAX_VALUE, level - 1,
                    true, false), true);
        }
    }

    /** True if the player has /fly on and a rank that has it. */
    boolean flies(Player player) {
        PlayerStats profile = profiles.of(player);
        return profile != null && profile.lobbyFly() && player.hasPermission("rago.perk.fly");
    }

    /**
     * /fly: flying in the lobby, for the ranks that have it. Kept in the profile: back from a game,
     * or on coming back to the server, the player flies until /fly again.
     */
    void toggleFly(Player player) {
        if (!state.isInLobby(player) || state.isInGame(player)) {
            player.sendMessage(ChatColor.RED + "You can only fly in the lobby.");
            return;
        }
        PlayerStats profile = profiles.of(player);
        if (profile == null) {
            return;
        }
        if (profile.lobbyFly()) {
            profile.setLobbyFly(false);
            player.setAllowFlight(false);
            player.setFlying(false);
            player.sendMessage(ChatColor.RED + "Flight off.");
        } else {
            profile.setLobbyFly(true);
            player.setAllowFlight(true);
            player.sendMessage(ChatColor.GREEN + "Flight on, kept when you come back. /fly again to land.");
        }
        stats.save(profile);
    }

    /**
     * A player reached a prestige (100, 200... 1000): the whole server hears of it, unless they play
     * under a nick (a nicked player shows the level 1).
     */
    private void prestige(UUID id, int level) {
        Player player = getServer().getPlayer(id);
        if (player == null || names.nick(id) != null) {
            return;
        }
        getServer().broadcastMessage(Brand.ACCENT + "" + ChatColor.BOLD + "PRESTIGE! " + names.display(id, player.getName())
                + ChatColor.GRAY + " reached the level " + stats.book().levels().tag(level) + ChatColor.GRAY + "!");
        for (Player other : getServer().getOnlinePlayers()) {
            other.playSound(other.getLocation(), Sound.FIREWORK_LARGE_BLAST, 1f, 1f);
        }
    }

    /**
     * A win streak the whole server hears of (series:): a step reached, or one that a loss ended,
     * with who ended it in a 1v1. Not told of a nicked player's own streak; a nicked winner shows
     * under their nick, as a player without a rank.
     */
    /**
     * True if the player accepts to play with the other in a queue not ranked: the other's ping is
     * within what the player allows in /settings (any for a player offline or without a profile).
     */
    private boolean acceptsPing(UUID one, UUID other) {
        PlayerStats profile = stats.book().get(one);
        if (profile == null || profile.maxPing() == OpponentPing.ANY) {
            return true;
        }
        Player opponent = getServer().getPlayer(other);
        return opponent == null || OpponentPing.allows(profile.maxPing(), LobbyScoreboard.pingOf(opponent));
    }

    private void streakHeard(UUID id, GameMode mode, int streak, List<UUID> endedBy) {
        if (names.nick(id) != null) {
            return;
        }
        PlayerStats known = stats.book().get(id);
        Player online = getServer().getPlayer(id);
        String who = names.display(id, online != null ? online.getName() : known != null ? known.name() : "?");
        if (endedBy == null) {
            getServer().broadcastMessage(WinStreaks.reached(who, streak, mode.name()));
            return;
        }
        String by = null;
        if (endedBy.size() == 1) {
            UUID winner = endedBy.get(0);
            String nick = names.nick(winner);
            PlayerStats winnerStats = stats.book().get(winner);
            Player winnerOnline = getServer().getPlayer(winner);
            String real = winnerOnline != null ? winnerOnline.getName() : winnerStats != null ? winnerStats.name() : null;
            if (nick != null) {
                by = Ranks.DEFAULT.prefix() + Ranks.DEFAULT.nameColour() + nick;
            } else if (real != null) {
                by = names.display(winner, real);
            }
        }
        getServer().broadcastMessage(WinStreaks.endedBy(who, streak, mode.name(), by));
    }

    /** A player's Network XP changed: their rank in the chat, their XP bar in the lobby, the sidebars. */
    private void xpChanged(UUID id) {
        Player player = getServer().getPlayer(id);
        if (player == null) {
            return;
        }
        ranks.refresh(player);
        if (state.isProtected(player)) {
            showLevel(player);
        }
        scoreboard.updateAll();
    }

    /** Frozen by the staff (a check in progress): no game until they are let go. */
    boolean isFrozen(UUID player) {
        return staff != null && staff.frozen(player);
    }

    /** The player belongs to a game from now on: sees and is seen by everyone. */
    void enterGame(Player player, String modeId) {
        state.enterGame(player.getUniqueId(), modeId);
        // back in the game they left (or in a new one of its mode): none of it waits for them any more
        rankedBans.cameBack(player.getUniqueId(), modeId);
        gameKills.remove(player.getUniqueId());
        staff.unvanishForGame(player);
        player.closeInventory();
        player.setAllowFlight(false);
        player.setFlying(false);
        visibility.showAll(player);
        visibility.revealToAll(player);
    }

    /**
     * The player watches a game of this mode from now on (/spectate), for one of its players: they
     * see everyone in it; the game makes them a spectator, whom its players do not see (a vanished
     * member of the staff stays vanished).
     */
    void enterWatch(Player player, String modeId, Player target) {
        state.enterWatch(player.getUniqueId(), modeId, target.getUniqueId());
        player.closeInventory();
        visibility.showAll(player);
    }

    /** Back on the server, into the game of this mode that waited for them: in it again, out of the queues. */
    @Override
    public boolean backInGame(Player player, String modeId) {
        if (queues.hostOf(modeId) == null) {
            return false;
        }
        queues.leave(player, false);
        enterGame(player, modeId);
        return true;
    }

    /** The game did not start after all. */
    void cancelGame(Player player) {
        state.leaveGame(player.getUniqueId());
        scoreboard.setGameLines(player.getUniqueId(), null);
        scoreboard.setGamePrefix(player.getUniqueId(), null);
        if (player.getWorld().equals(state.world())) {
            giveHotbar(player);
            visibility.showAll(player);
        } else {
            sendToLobby(player);
        }
    }

    @Override
    public void leaveGame(Player player) {
        goToSpawn(player);
    }

    /** /spawn: back to the lobby, through the game's host when in a game. */
    void goToSpawn(Player player) {
        if (replays != null && replays.leave(player)) {
            return;
        }
        String modeId = state.gameOf(player.getUniqueId());
        MatchHost host = modeId == null ? null : queues.hostOf(modeId);
        if (host != null) {
            // a ranked game they play: if it goes on and waits for them (Bed Wars), a forfeit there later counts
            boolean rated = playsRated(player.getUniqueId(), modeId);
            leaving.add(player.getUniqueId());
            try {
                host.abandon(player);
                if (rated && host.rejoinable(player)) {
                    rankedBans.awayFrom(player.getUniqueId(), modeId, System.currentTimeMillis());
                }
                if (state.isInGame(player)) {
                    // The host did not give the player back: do it, the lobby must stay reachable.
                    sendToLobby(player);
                }
            } finally {
                leaving.remove(player.getUniqueId());
            }
        } else {
            sendToLobby(player);
        }
    }

    /**
     * /playagain: the next game of the same mode, from the game (its end, or out of it) as from the
     * lobby. In a game, the player leaves it as with /spawn (a forfeit while they still play), then
     * goes back in the queue of its mode at once; in a party, only its leader queues, as with
     * [PLAY AGAIN]. In the lobby, the mode of their Play again paper.
     */
    void playAgainNow(Player player) {
        UUID id = player.getUniqueId();
        if (state.isWatching(id)) {
            // watching a game (/spectate): back to the lobby, then the mode of their Play again paper
            goToSpawn(player);
        }
        String modeId = state.gameOf(id);
        if (modeId == null) {
            if (playAgain.containsKey(id)) {
                playAgain(player);
            } else {
                player.sendMessage(ChatColor.RED + "Play a game first: /play");
            }
            return;
        }
        goToSpawn(player);
        ModeDisplay display = settings.display(modeId);
        if (display == null || display.hidden() || !queues.isPlayable(modeId) || !state.isInLobby(player)) {
            return;
        }
        PartyBook.Party party = parties.book().together(id);
        if (party != null && !party.isLeader(id)) {
            player.sendMessage(ChatColor.GRAY + "Only your party leader can queue.");
            return;
        }
        if (!queues.isWaiting(player, display.mode())) {
            queues.join(player, display.mode());
        }
    }

    @Override
    public int endSeconds() {
        return endSeconds;
    }

    /**
     * The player left: every part forgets them. Each part on its own, so that an error in one (it
     * is logged) does not leave the others with the player of before: a player who comes back
     * would find their scoreboard without the name tags, or their old state.
     */
    void forget(Player player) {
        final UUID id = player.getUniqueId();
        Runnable[] steps = {
            () -> daily.forget(player),
            () -> arrivedOnce.remove(id),
            () -> info.forget(id),
            () -> social.announce(player, false),
            () -> clans.announce(player, false),
            () -> clans.forget(id),
            () -> staff.quit(player),
            () -> social.forget(id),
            () -> profiles.forget(id),
            () -> cosmetics.forget(id),
            () -> gameKills.remove(id),
            () -> playAgain.remove(id),
            () -> paperUntil.remove(id),
            () -> extraItems.remove(id),
            () -> extraUses.remove(id),
            () -> cup.forget(id),
            () -> kitEditor.forget(id),
            () -> kits.forget(id),
            () -> hypixel.forget(id),
            () -> statsDisplays.forget(id),
            () -> parties.leaving(player),
            () -> ranks.forget(id),
            () -> queues.forget(id),
            () -> parties.forget(id),
            () -> duels.forget(id),
            () -> profiles.forgetGifts(id),
            () -> gadgets.forget(id),
            () -> nicks.forget(id),
            () -> scoreboard.forget(id),
            () -> awayFromRanked(id),
            () -> state.forget(id),
        };
        for (Runnable step : steps) {
            try {
                step.run();
            } catch (RuntimeException e) {
                getLogger().log(java.util.logging.Level.SEVERE, "Forgetting " + player.getName() + " after the quit", e);
            }
        }
    }

    /** The gadget of the hotbar's fourth slot this player chose: the teleport stick at first. */
    HotbarItem gadgetOf(Player player) {
        PlayerStats mine = stats.book().get(player.getUniqueId());
        HotbarItem gadget = LobbyGadgets.gadget(mine == null ? null : mine.gadget());
        // A gadget of PREMIUM goes back to the teleport stick when the rank is gone.
        return LobbyGadgets.premiumOnly(gadget) && !player.hasPermission(LobbyGadgets.PREMIUM_PERMISSION)
                ? HotbarItem.TELEPORT : gadget;
    }

    /** The gadget menu: the gadget chosen goes in the hotbar, and stays from one visit to the next. */
    void openGadgets(Player player) {
        gadgets.openMenu(player, gadgetOf(player), (p, gadget) -> {
            PlayerStats mine = profiles.of(p);
            mine.setGadget(gadget == HotbarItem.TELEPORT ? null : gadget.name());
            stats.save(mine);
            if (state.isProtected(p)) {
                giveHotbar(p);
            }
        }, p -> {
            p.sendMessage(ChatColor.LIGHT_PURPLE + "✦ " + ChatColor.GRAY + "The bat blaster, the explosive sheep and the disco"
                    + " ball come with the " + ChatColor.LIGHT_PURPLE + "[PREMIUM+]" + ChatColor.GRAY + " rank.");
            List<String> store = server.link("boutique");
            if (store != null) {
                for (String line : store) {
                    p.sendMessage(line);
                }
            }
        });
    }

    /** A click of this player, if they aim at a leaderboard: true if it went to one. */
    boolean clickBoard(Player player, boolean left) {
        return statsDisplays != null && statsDisplays.clickAimed(player, left);
    }

    /** True if this player aims at a leaderboard: their left click goes to it. */
    boolean aimsAtBoard(Player player) {
        return statsDisplays != null && statsDisplays.aimed(player);
    }

    void use(Player player, HotbarItem item) {
        if (item.gadget()) {
            // every gadget of the fourth slot, those of PREMIUM included
            gadgets.use(player, item);
            return;
        }
        switch (item) {
            case SELECTOR:
                menu.open(player);
                break;
            case LEAVE_QUEUE:
                queues.leave(player, true);
                break;
            case PLAY_AGAIN:
                playAgain(player);
                break;
            case MAP_VOTE:
                queues.openPreGame(player);
                break;
            case KIT_EDITOR:
                kitEditor.openModes(player);
                break;
            case FIREBALL:
                gadgets.throwFireball(player);
                break;
            case SHOP:
                shop.open(player);
                break;
            case PROFILE:
                profileMenu.open(player);
                break;
            default:
                break;
        }
    }

    private void giveHotbar(Player player) {
        if (kitEditor.isEditing(player)) {
            // The inventory holds the kit being arranged: the hotbar comes back when the editor closes.
            return;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(null);
        inventory.setItem(HotbarItem.SELECTOR.slot(), HotbarItem.SELECTOR.create());
        inventory.setItem(HotbarItem.KIT_EDITOR.slot(), HotbarItem.KIT_EDITOR.create());
        inventory.setItem(HotbarItem.FIREBALL.slot(), HotbarItem.FIREBALL.create());
        HotbarItem gadget = gadgetOf(player);
        inventory.setItem(gadget.slot(), gadget.create());
        if (queues.inPreGame(player)) {
            inventory.setItem(HotbarItem.MAP_VOTE.slot(), HotbarItem.MAP_VOTE.create());
        } else if (queues.queueOf(player) != null) {
            inventory.setItem(HotbarItem.LEAVE_QUEUE.slot(), HotbarItem.LEAVE_QUEUE.create());
        } else {
            ItemStack paper = playAgainPaper(player);
            if (paper != null) {
                inventory.setItem(HotbarItem.PLAY_AGAIN.slot(), paper);
            }
        }
        inventory.setItem(HotbarItem.SHOP.slot(), HotbarItem.SHOP.create());
        ItemStack extra = extraItems.get(player.getUniqueId());
        inventory.setItem(HotbarItem.PROFILE.slot(), extra != null ? extra.clone() : ownHead(player));
        player.updateInventory();
    }

    @Override
    public void setHotbarExtra(Player player, ItemStack item, java.util.function.Consumer<Player> onUse) {
        UUID id = player.getUniqueId();
        if (item == null || onUse == null) {
            if (extraItems.remove(id) == null) {
                return;
            }
            extraUses.remove(id);
        } else {
            extraItems.put(id, item.clone());
            extraUses.put(id, onUse);
        }
        if (player.isOnline() && state.isProtected(player)) {
            giveHotbar(player);
        }
    }

    /**
     * A right click with this item in the lobby: true if it is this player's item of another plugin
     * (setHotbarExtra), whose use then runs.
     */
    boolean useExtra(Player player, ItemStack item) {
        ItemStack extra = extraItems.get(player.getUniqueId());
        if (item == null || extra == null || !extra.isSimilar(item)) {
            return false;
        }
        java.util.function.Consumer<Player> use = extraUses.get(player.getUniqueId());
        if (use != null) {
            use.accept(player);
        }
        return true;
    }

    /**
     * Back from a game of this mode, which they may queue again (NextGame): the Play again paper in
     * their hotbar, where the leave item goes, for ten seconds. The slot in their hand stays the
     * same: a quick click on the compass never queues the last mode by mistake.
     */
    void offerPlayAgain(Player player, String modeId) {
        UUID id = player.getUniqueId();
        playAgain.put(id, modeId);
        final long until = System.currentTimeMillis() + PLAY_AGAIN_PAPER_MS;
        paperUntil.put(id, until);
        ItemStack paper = playAgainPaper(player);
        if (paper != null && !kitEditor.isEditing(player) && state.isProtected(player) && queues.queueOf(player) == null) {
            player.getInventory().setItem(HotbarItem.PLAY_AGAIN.slot(), paper);
            player.updateInventory();
        }
        getServer().getScheduler().runTaskLater(this, () -> {
            Long now = paperUntil.get(id);
            if (now == null || now != until) {
                return;
            }
            paperUntil.remove(id);
            if (player.isOnline() && HotbarItem.of(player.getInventory().getItem(HotbarItem.PLAY_AGAIN.slot())) == HotbarItem.PLAY_AGAIN) {
                player.getInventory().setItem(HotbarItem.PLAY_AGAIN.slot(), null);
                player.updateInventory();
            }
        }, PLAY_AGAIN_PAPER_MS / 50L);
    }

    /**
     * The Play again paper of this player, naming the mode it queues; null without one, after its
     * ten seconds, or if the mode closed.
     */
    private ItemStack playAgainPaper(Player player) {
        String modeId = playAgain.get(player.getUniqueId());
        Long until = paperUntil.get(player.getUniqueId());
        if (until == null || System.currentTimeMillis() >= until) {
            return null;
        }
        ModeDisplay display = modeId == null ? null : settings.display(modeId);
        if (display == null || display.hidden() || !queues.isPlayable(modeId)) {
            return null;
        }
        ItemStack paper = HotbarItem.PLAY_AGAIN.create();
        ItemMeta meta = paper.getItemMeta();
        meta.setLore(Collections.singletonList(ChatColor.GRAY + "Queue " + ChatColor.WHITE
                + ChatColor.stripColor(display.mode().name()) + ChatColor.GRAY + " again."));
        paper.setItemMeta(meta);
        return paper;
    }

    /** A click on the Play again paper: the queue of the mode of the last game. */
    private void playAgain(Player player) {
        String modeId = playAgain.get(player.getUniqueId());
        ModeDisplay display = modeId == null ? null : settings.display(modeId);
        if (display == null || display.hidden() || !queues.isPlayable(modeId)) {
            playAgain.remove(player.getUniqueId());
            player.getInventory().setItem(HotbarItem.PLAY_AGAIN.slot(), null);
            player.sendMessage(ChatColor.RED + "This mode is closed for now.");
            return;
        }
        if (!queues.isWaiting(player, display.mode())) {
            queues.join(player, display.mode());
        }
    }

    /** The profile item with the player's own head. */
    @SuppressWarnings("deprecation") // SkullMeta#setOwner(String) is the 1.8.8 way to show a player's head
    private static ItemStack ownHead(Player player) {
        ItemStack head = HotbarItem.PROFILE.create();
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwner(player.getName());
        head.setItemMeta(meta);
        return head;
    }

    /** A queue changed: the hotbars (leave item), the sidebars and the open selectors follow. */
    private void queuesChanged() {
        if (scoreboard == null || menu == null) {
            return;
        }
        for (Player player : getServer().getOnlinePlayers()) {
            if (state.isProtected(player)) {
                giveHotbar(player);
            }
        }
        scoreboard.updateAll();
        menu.refreshOpen();
    }

    // --- Staff ----------------------------------------------------------------------------------

    /** /lobby setspawn. */
    void setSpawn(Player player) {
        if (!player.getWorld().equals(state.world())) {
            player.sendMessage(ChatColor.RED + "You are not in the lobby world (" + state.world().getName()
                    + "). To change the world: monde: in plugins/RagoLobby/config.yml.");
            return;
        }
        SpawnPoint spawn = SpawnPoint.of(player.getLocation());
        state.setSpawn(spawn);
        player.getWorld().setSpawnLocation(player.getLocation().getBlockX(), player.getLocation().getBlockY(),
                player.getLocation().getBlockZ());
        write(new File(state.world().getWorldFolder(), SpawnPoint.FILE_NAME), spawn.toYaml());
        player.sendMessage(ChatColor.GREEN + "Lobby spawn set here.");
    }

    /** Writes a file on the writer thread, through a .part file so that a crash leaves the old one. */
    private void write(final File file, final String text) {
        writer.execute(() -> {
            try {
                File folder = file.getParentFile();
                if (folder != null && !folder.isDirectory() && !folder.mkdirs()) {
                    throw new IOException("cannot create " + folder);
                }
                File part = new File(file.getPath() + ".part");
                Files.write(part.toPath(), text.getBytes(StandardCharsets.UTF_8));
                Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                getLogger().log(Level.WARNING, "Cannot write " + file, e);
            }
        });
    }

    /** /lobby point <name>: places a named spot where the player stands. */
    void setPoint(Player player, String name) {
        if (!player.getWorld().equals(state.world())) {
            player.sendMessage(ChatColor.RED + "You are not in the lobby.");
            return;
        }
        boolean moved = points.get(name) != null;
        if (!points.set(name, SpawnPoint.of(player.getLocation()))) {
            player.sendMessage(ChatColor.RED + (LobbyPoints.validName(name)
                    ? "At most " + LobbyPoints.MAX_POINTS + " points."
                    : "Invalid name: lowercase letters without accents, digits and dashes, 32 characters at most."));
            return;
        }
        write(new File(state.world().getWorldFolder(), LobbyPoints.FILE_NAME), points.toYaml());
        placeDecor();
        player.sendMessage(ChatColor.GREEN + "Point " + name + (moved ? " moved here." : " placed here."));
    }

    /** /lobby point remove <name>. */
    void removePoint(Player player, String name) {
        if (!points.remove(name)) {
            player.sendMessage(ChatColor.RED + "There is no point " + name + ". /lobby points for the list.");
            return;
        }
        write(new File(state.world().getWorldFolder(), LobbyPoints.FILE_NAME), points.toYaml());
        placeDecor();
        player.sendMessage(ChatColor.GREEN + "Point " + name + " removed.");
    }

    /** /lobby point tp <name>. */
    void goToPoint(Player player, String name) {
        SpawnPoint point = points.get(name);
        if (point == null) {
            player.sendMessage(ChatColor.RED + "There is no point " + name + ". /lobby points for the list.");
            return;
        }
        player.teleport(point.in(state.world()));
    }

    /**
     * The NPCs, the leaderboards, then the daily chest and the quests NPC beside it, on their
     * points, the billboards and the texts (textes:, the thank-you text). The number of NPCs placed.
     */
    private int placeDecor() {
        int placed = npcs.spawnAll();
        daily.place(points, settings.dailyPoint(), state.world(), fakes);
        questsNpc.place(points, settings.questsPoint(), settings.dailyPoint(), state.world(), state.spawn(), fakes);
        billboards.place(points, state.spawn(), fakes);
        for (LobbyText text : settings.texts()) {
            SpawnPoint point = points.get(text.point);
            if (point != null) {
                List<String> lines = text.lines;
                fakes.add(new FakeHologram(point.in(state.world()).add(0, LobbyText.BOTTOM, 0), lines.size(),
                        viewer -> lines, null));
            }
        }
        for (PluginBoard board : pluginBoards.values()) {
            SpawnPoint point = points.get(board.point);
            if (point != null) {
                Location bottom = point.in(state.world()).add(0, StatsDisplays.BOARD_BOTTOM, 0);
                fakes.add(new FakeHologram(bottom, board.lines, viewer -> boardLines(board, viewer), (player, left) -> {
                    if (!board.gone) {
                        board.click.accept(player, left);
                    }
                }));
                placed++;
            }
        }
        return placed;
    }

    /** The lines of another plugin's board for this player: none once it is gone, or if it fails. */
    private List<String> boardLines(PluginBoard board, Player viewer) {
        if (board.gone) {
            return Collections.emptyList();
        }
        try {
            List<String> lines = board.text.apply(viewer);
            return lines == null ? Collections.<String>emptyList() : lines;
        } catch (RuntimeException e) {
            board.gone = true;
            getLogger().log(Level.WARNING, "The board of " + board.plugin.getName() + " on " + board.point + " failed: hidden", e);
            return Collections.emptyList();
        }
    }

    DailyChest daily() {
        return daily;
    }

    XpBoosters boosters() {
        return boosters;
    }

    LobbyPoints points() {
        return points;
    }

    /** /lobby build: switches the build mode. */
    void toggleBuild(Player player) {
        if (!player.getWorld().equals(state.world())) {
            player.sendMessage(ChatColor.RED + "You are not in the lobby.");
            return;
        }
        if (state.toggleBuilding(player.getUniqueId())) {
            queues.leave(player, true);
            player.getInventory().clear();
            player.setGameMode(org.bukkit.GameMode.CREATIVE);
            player.sendMessage(ChatColor.GREEN + "Build mode: you can edit the lobby. /lobby build to leave it.");
        } else {
            resetForLobby(player);
            player.sendMessage(ChatColor.GREEN + "Build mode off.");
        }
    }

    // --- LobbyService ---------------------------------------------------------------------------

    @Override
    public boolean registerHost(Plugin plugin, String modeId, MatchHost host) {
        return queues.register(plugin, modeId, host);
    }

    @Override
    public void unregisterHosts(Plugin plugin) {
        queues.unregister(plugin);
        if (menu != null) {
            menu.dropRecords(plugin);
        }
        for (java.util.Iterator<PluginBoard> boards = pluginBoards.values().iterator(); boards.hasNext();) {
            PluginBoard board = boards.next();
            if (board.plugin.equals(plugin)) {
                // it shows nothing now, and is not placed again
                board.gone = true;
                boards.remove();
            }
        }
        for (java.util.Iterator<Map.Entry<String, Plugin>> owners = weeklyOwners.entrySet().iterator(); owners.hasNext();) {
            Map.Entry<String, Plugin> owner = owners.next();
            if (owner.getValue().equals(plugin)) {
                weeklyBoards.remove(owner.getKey());
                owners.remove();
            }
        }
    }

    @Override
    public void setLobbyBoard(Plugin plugin, String point, int lines, Function<Player, List<String>> text,
            BiConsumer<Player, Boolean> click) {
        if (!LobbyPoints.validName(point) || lines < 1 || lines > 30 || text == null) {
            getLogger().warning(plugin.getName() + ": no board on \"" + point + "\" (a point name, 1 to 30 lines)");
            return;
        }
        PluginBoard before = pluginBoards.put(point, new PluginBoard(plugin, point, lines, text,
                click == null ? (player, left) -> { } : click));
        if (before != null) {
            before.gone = true;
        }
        if (fakes != null) {
            placeDecor();
        }
        if (points.get(point) == null) {
            getLogger().info("The board of " + plugin.getName() + " waits for its point: /lobby point " + point);
        }
    }

    @Override
    public void addWeeklyBoard(Plugin plugin, String name, Function<String, List<Map.Entry<UUID, String>>> ranking) {
        if (name == null || name.trim().isEmpty() || ranking == null) {
            return;
        }
        weeklyBoards.put(name, ranking::apply);
        weeklyOwners.put(name, plugin);
    }

    @Override
    public Set<UUID> friends(UUID player) {
        PlayerStats profile = stats.book().get(player);
        return profile == null ? Collections.<UUID>emptySet() : Collections.unmodifiableSet(new HashSet<>(profile.friends()));
    }

    // --- The clans -----------------------------------------------------------------------------

    /**
     * The clans of clans.yml. If it cannot be read, or only part of it, it is kept aside first
     * (clans-unreadable-<time>.yml): nothing of it is lost when the clans are written again; if it
     * cannot even be kept aside, nothing is written over it until the next start.
     */
    private Clans readClans() {
        File file = new File(getDataFolder(), ClanBook.FILE_NAME);
        ClanBook book = new ClanBook();
        String problem = null;
        Exception cause = null;
        if (file.isFile()) {
            try {
                book = ClanBook.fromYaml(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
                if (!book.leftOut().isEmpty()) {
                    problem = "part of it could not be read (" + String.join("; ", book.leftOut()) + ")";
                }
            } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
                problem = "it could not be read, the clans start empty";
                cause = e;
            }
        }
        StatsService.Writer saver = this::write;
        if (problem != null) {
            File aside = new File(getDataFolder(), "clans-unreadable-" + System.currentTimeMillis() + ".yml");
            try {
                Files.copy(file.toPath(), aside.toPath());
                getLogger().log(Level.SEVERE, ClanBook.FILE_NAME + ": " + problem + "; the file is kept as " + aside.getName(), cause);
            } catch (IOException copy) {
                getLogger().log(Level.SEVERE, ClanBook.FILE_NAME + ": " + problem + "; it could not be kept aside, so nothing is"
                        + " written over it until the next start", cause);
                saver = (where, text) -> { };
            }
        }
        return new Clans(this, stats, book, file, saver);
    }

    // --- The leaderboards of the week -----------------------------------------------------------

    /** semaine.yml, if it can be read; else the week starts again from now. */
    private WeeklyRewards.State readWeekly() {
        File file = new File(getDataFolder(), WeeklyRewards.FILE_NAME);
        if (file.isFile()) {
            try {
                return WeeklyRewards.State.fromYaml(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
            } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
                getLogger().log(Level.WARNING, WeeklyRewards.FILE_NAME + " could not be read: the week is counted from now", e);
            }
        }
        return new WeeklyRewards.State();
    }

    private void writeWeekly() {
        write(new File(getDataFolder(), WeeklyRewards.FILE_NAME), weekly.toYaml());
    }

    /** The text of the badge of the week ("§6§l♛"), or null for none. */
    private String weeklyBadgeText() {
        NameStyle badge = server.weeklyBadge();
        return badge == null ? null : badge.text();
    }

    /**
     * The leaderboards of the week: when the week turned, the week before gets its results (the
     * Rago Points and the badge of the week, taken from the winners before), told to everyone
     * online, and to the winners away when they come back. Once the stats are read, every 20
     * seconds, and before each game and kill is counted, since one of the new week starts the
     * counters of the week again.
     */
    void checkWeek() {
        if (weekly == null || stats == null || !stats.loaded()) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean first = weekly.counting == null;
        String ended = WeeklyRewards.turn(weekly, StatsPeriod.weekKey(now));
        if (ended == null) {
            if (first) {
                writeWeekly();
            }
            return;
        }
        WeeklyRewards.Settings rewards = server.weekly();
        if (!rewards.on) {
            writeWeekly();
            return;
        }
        final StatsBook book = stats.book();
        Map<String, List<Map.Entry<UUID, String>>> others = WeeklyRewards.rankings(weeklyBoards, ended,
                (name, e) -> getLogger().log(Level.WARNING, "The leaderboard of the week " + name + " could not be read", e));
        WeeklyRewards.Results results = WeeklyRewards.results(ended, now, rewards, book.all(), others, id -> {
            PlayerStats profile = book.get(id);
            return profile == null ? null : profile.name();
        });
        for (PlayerStats changed : WeeklyRewards.give(results, rewards, book, weekly)) {
            stats.save(changed);
        }
        weekly.last = results;
        weekly.untold.clear();
        weeklyShown.clear();
        getLogger().info(WeeklyRewards.logLine(results));
        if (!results.podiums.isEmpty()) {
            String badge = weeklyBadgeText();
            List<String> lines = WeeklyRewards.announcement(results, rewards, badge);
            for (Player player : getServer().getOnlinePlayers()) {
                for (String line : lines) {
                    player.sendMessage(line);
                }
                weeklyShown.add(player.getUniqueId());
            }
            for (UUID winner : results.winners()) {
                Player player = getServer().getPlayer(winner);
                if (player == null) {
                    weekly.untold.add(winner);
                    continue;
                }
                for (String line : WeeklyRewards.won(results, rewards, winner, badge)) {
                    player.sendMessage(line);
                }
                player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);
            }
        }
        writeWeekly();
    }

    /**
     * The results of the week for a player who arrives: everyone reads them on the day they came
     * out, and a winner who was away reads them with what they won.
     */
    private void weeklyNews(Player player) {
        WeeklyRewards.Results last = weekly == null ? null : weekly.last;
        if (last == null || last.podiums.isEmpty()) {
            return;
        }
        UUID id = player.getUniqueId();
        boolean untold = weekly.untold.remove(id);
        boolean recent = System.currentTimeMillis() - last.at < WeeklyRewards.NEWS_MS;
        String badge = weeklyBadgeText();
        if ((recent || untold) && weeklyShown.add(id)) {
            for (String line : WeeklyRewards.announcement(last, server.weekly(), badge)) {
                player.sendMessage(line);
            }
        }
        if (untold) {
            for (String line : WeeklyRewards.won(last, server.weekly(), id, badge)) {
                player.sendMessage(line);
            }
            writeWeekly();
        }
    }

    @Override
    public boolean isInGame(Player player) {
        return state.isInGame(player);
    }

    /** Read on the player's connection (see TeleportCheck). */
    private TeleportCheck teleports;

    @Override
    public boolean teleportTaken(Player player) {
        if (teleports == null) {
            teleports = new TeleportCheck(getLogger());
        }
        return teleports.taken(player);
    }

    @Override
    public boolean queue(Player player, String modeId) {
        GameMode mode = settings.catalog().get(modeId);
        return mode != null && queues.enter(player, mode);
    }

    @Override
    public boolean openModesOf(Player player, String modeId) {
        ModeDisplay display = settings.display(modeId);
        if (display != null && display.category() != null && menu.openCategory(player, display.category())) {
            return true;
        }
        menu.open(player);
        return true;
    }

    @Override
    public boolean openMaps(Player player, String modeId) {
        GameMode mode = settings.catalog().get(modeId);
        if (mode == null || !queues.isPlayable(modeId) || queues.mapsOf(mode).size() < 2) {
            return false;
        }
        menu.openMaps(player, mode);
        return true;
    }

    /**
     * The player left their game for another one, without the lobby in between (a training to
     * another): they belong to no game for a moment, where they stand, until the next one starts.
     */
    void betweenGames(Player player) {
        UUID id = player.getUniqueId();
        playAgain.remove(id);
        state.leaveGame(id);
        scoreboard.setGameLines(id, null);
        scoreboard.setGamePrefix(id, null);
    }

    /** The ranked queues closed for a while to those who left a ranked game they played. */
    RankedBans rankedBans() {
        return rankedBans;
    }

    /**
     * True if the player plays (does not watch) a game of this ranked mode that moves the ELO: from
     * the queue, not a party's private game nor a /duel.
     */
    private boolean playsRated(UUID player, String modeId) {
        GameMode mode = settings.catalog().get(modeId);
        return mode != null && mode.ranked() && !state.isWatching(player) && !state.isInPrivateGame(player)
                && !state.isUnrated(player);
    }

    /**
     * Off the server in the middle of a ranked game, which may go on and wait for them (Bed Wars): the
     * lobby forgets the game, but their forfeit there, if they do not come back in time, counts.
     */
    private void awayFromRanked(UUID player) {
        String modeId = state.gameOf(player);
        if (modeId != null && playsRated(player, modeId)) {
            rankedBans.awayFrom(player, modeId, System.currentTimeMillis());
        }
    }

    /**
     * A forfeit in a game that moves the ELO (a ranked mode, from the queue, not a party's private
     * game nor a /duel): the ranked queues are closed to the player for a while. Also out of such a
     * game that waited for them (off the server, or back in the lobby with /spawn in Bed Wars) when
     * they do not come back in time, though the lobby forgot it.
     */
    @Override
    public void forfeited(String modeId, UUID player) {
        if (cup != null) {
            cup.forfeited(modeId, player);
            if (cup.pulling()) {
                // taken out of their game by the Rago Cup, not left: no ranked ban
                return;
            }
        }
        boolean away = rankedBans.forfeitedAway(player, modeId, System.currentTimeMillis());
        if (rankedBans.minutes() <= 0
                || !away && (!modeId.equals(state.gameOf(player)) || !playsRated(player, modeId))) {
            return;
        }
        rankedBans.forfeited(player, System.currentTimeMillis());
        Player online = getServer().getPlayer(player);
        if (online != null) {
            online.sendMessage(ChatColor.RED + "You left a ranked game: the ranked queues are closed to you for "
                    + rankedBans.minutes() + (rankedBans.minutes() == 1 ? " minute." : " minutes."));
        }
        getLogger().info((online != null ? online.getName() : player.toString()) + " left a ranked game of " + modeId
                + ": no ranked queue for " + rankedBans.minutes() + " min");
    }

    @Override
    public void recordMatch(String modeId, List<UUID> winners, List<UUID> losers) {
        if (cup != null) {
            cup.result(modeId, winners, losers);
        }
        GameMode mode = settings.catalog().get(modeId);
        if (mode == null) {
            getLogger().warning("Result of an unknown mode ignored: " + modeId);
            return;
        }
        if (isPrivate(winners) || isPrivate(losers)) {
            getLogger().info("Private game of a party in " + modeId + ": not counted in the stats");
            return;
        }
        if (isOwnerToolGame(winners) || isOwnerToolGame(losers)) {
            getLogger().info("Game with an Owner tool in " + modeId + ": not counted in the stats");
            return;
        }
        boolean rated = !isUnrated(winners) && !isUnrated(losers);
        // the week before gets its results before a game of the new week starts the counters again
        checkWeek();
        stats.record(mode, winners, losers, mvps(winners, losers), rated);
        if (mode.teams() == 2 && mode.playersPerTeam() == 1) {
            // a 1v1 to the end, from the queue or a /duel: "Play a duel" of Getting started
            for (UUID player : winners) {
                gettingStarted(player, GettingStarted.Step.DUEL);
            }
            for (UUID player : losers) {
                gettingStarted(player, GettingStarted.Step.DUEL);
            }
        }
        for (UUID winner : winners) {
            cosmetics.win(winner);
        }
        for (UUID player : winners) {
            gameKills.remove(player);
        }
        for (UUID player : losers) {
            gameKills.remove(player);
        }
    }

    @Override
    public void resetKillsOnce(String name, java.util.Collection<String> modeIds) {
        if (stats != null) {
            stats.resetKillsOnce(name, modeIds);
        }
    }

    @Override
    public void recordDraw(String modeId, List<UUID> players) {
        if (cup != null) {
            cup.draw(modeId, players);
        }
        GameMode mode = settings.catalog().get(modeId);
        if (mode == null) {
            getLogger().warning("Draw of an unknown mode ignored: " + modeId);
            return;
        }
        if (players.isEmpty() || isPrivate(players) || isOwnerToolGame(players)) {
            return;
        }
        checkWeek();
        stats.draw(mode, players);
        if (mode.teams() == 2 && mode.playersPerTeam() == 1) {
            // a 1v1 played to the end: "Play a duel" of Getting started
            for (UUID player : players) {
                gettingStarted(player, GettingStarted.Step.DUEL);
            }
        }
        for (UUID player : players) {
            gameKills.remove(player);
        }
    }

    /** The MVPs of a game: the most kills, at least one. */
    private List<UUID> mvps(List<UUID> winners, List<UUID> losers) {
        List<UUID> all = new ArrayList<>(winners);
        all.addAll(losers);
        int best = 0;
        for (UUID player : all) {
            Integer kills = gameKills.get(player);
            best = Math.max(best, kills == null ? 0 : kills);
        }
        List<UUID> mvps = new ArrayList<>();
        if (best > 0) {
            for (UUID player : all) {
                Integer kills = gameKills.get(player);
                if (kills != null && kills == best && !mvps.contains(player)) {
                    mvps.add(player);
                }
            }
        }
        return mvps;
    }

    @Override
    public int season() {
        return server == null ? 1 : server.season().number();
    }

    @Override
    public int elo(UUID player, String modeId) {
        GameMode mode = settings.catalog().get(modeId);
        if (player == null || mode == null || !mode.ranked() || stats == null) {
            return 0;
        }
        return stats.book().elo(player, modeId);
    }

    @Override
    public List<Map.Entry<String, Integer>> topKills(String modeId, int count) {
        List<Map.Entry<String, Integer>> top = new ArrayList<>();
        if (stats == null || names == null || settings.catalog().get(modeId) == null) {
            return top;
        }
        for (StatsBook.Row row : stats.book().top(BoardStat.KILLS, StatsPeriod.ALL, modeId, count, System.currentTimeMillis())) {
            top.add(new java.util.AbstractMap.SimpleImmutableEntry<>(names.tagName(row.id(), row.name()), row.value()));
        }
        return top;
    }

    @Override
    public int recordFinalKill(String modeId, UUID killer) {
        if (killer == null || settings.catalog().get(modeId) == null || state.countsNothing(killer)
                || RagoBots.isBot(killer)) {
            return 0;
        }
        return stats.finalKill(modeId, killer);
    }

    @Override
    public void recordFinalDeath(String modeId, UUID player) {
        if (player != null && settings.catalog().get(modeId) != null && !state.countsNothing(player)
                && !RagoBots.isBot(player)) {
            stats.finalDeath(modeId, player);
        }
    }

    @Override
    public int recordBedBroken(String modeId, UUID player) {
        if (player == null || settings.catalog().get(modeId) == null || state.countsNothing(player)
                || RagoBots.isBot(player)) {
            return 0;
        }
        return stats.bedBroken(modeId, player);
    }

    @Override
    public void challengeCompleted(String modeId, UUID player, Challenge challenge) {
        if (player == null || challenge == null || settings.catalog().get(modeId) == null || state.countsNothing(player)
                || RagoBots.isBot(player)) {
            return;
        }
        PlayerStats before = stats.book().get(player);
        boolean master = before != null && Challenge.allDone(before.challenges());
        boolean fresh = stats.challengeDone(player, challenge.id);
        Player online = getServer().getPlayer(player);
        if (online == null) {
            return;
        }
        if (!fresh) {
            online.sendMessage(ChatColor.YELLOW + "Challenge kept again: " + ChatColor.GOLD + challenge.displayName
                    + ChatColor.GRAY + " (its title is yours already: /challenges).");
            return;
        }
        online.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "CHALLENGE COMPLETE! " + ChatColor.YELLOW + challenge.displayName
                + ChatColor.GRAY + ": the title " + Titles.challengeText(challenge.id) + ChatColor.GRAY
                + " is yours. Wear it with /challenges.");
        online.playSound(online.getLocation(), Sound.LEVEL_UP, 1f, 1.2f);
        PlayerStats after = stats.book().get(player);
        if (!master && after != null && Challenge.allDone(after.challenges())) {
            online.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "EVERY CHALLENGE DONE! " + ChatColor.GRAY
                    + "The title " + Titles.challengeText(Challenge.MASTER_ID) + ChatColor.GRAY + " is yours too.");
        }
    }

    @Override
    public Set<Challenge> challengesDone(UUID player) {
        PlayerStats profile = player == null ? null : stats.book().get(player);
        Set<Challenge> done = EnumSet.noneOf(Challenge.class);
        if (profile != null) {
            for (String id : profile.challenges()) {
                Challenge challenge = Challenge.of(id);
                if (challenge != null) {
                    done.add(challenge);
                }
            }
        }
        return done;
    }

    @Override
    public void recordKill(String modeId, UUID killer, UUID victim) {
        recordKill(modeId, killer, victim, false);
    }

    @Override
    public void recordKill(String modeId, UUID killer, UUID victim, boolean finalKill) {
        if (cup != null) {
            cup.kill(modeId, killer, victim);
        }
        if (settings.catalog().get(modeId) == null) {
            getLogger().warning("Kill in an unknown mode ignored: " + modeId);
            return;
        }
        if ((killer != null && state.countsNothing(killer)) || (victim != null && state.countsNothing(victim))) {
            return;
        }
        if (RagoBots.isGameBot(victim)) {
            // a RagoBot of a game's own (Bot Lanes' waves) slain: no kill in anybody's stats
            return;
        }
        if (RagoBots.isGameBot(killer)) {
            // slain by a RagoBot of a game's own: a death all the same, nobody's kill
            killer = null;
        }
        checkWeek();
        stats.kill(modeId, killer, victim, finalKill);
        if (killer != null && !killer.equals(victim)) {
            Integer kills = gameKills.get(killer);
            gameKills.put(killer, kills == null ? 1 : kills + 1);
            cosmetics.kill(killer, victim);
        }
    }

    @Override
    public void giveXp(String modeId, UUID player, int xp, String reason) {
        if (settings.catalog().get(modeId) == null) {
            getLogger().warning("XP of an unknown mode ignored: " + modeId);
            return;
        }
        if (player == null || xp <= 0 || state.countsNothing(player) || RagoBots.isBot(player)) {
            return;
        }
        stats.giveXp(player, xp, reason);
    }

    @Override
    public void recordPlacing(String modeId, List<List<UUID>> places) {
        if (cup != null && places != null) {
            cup.placing(modeId, places);
        }
    }

    @Override
    public boolean cupRunning() {
        return cup != null && cup.running();
    }

    @Override
    public boolean inCup(UUID player) {
        return cup != null && player != null && cup.contains(player);
    }

    @Override
    public boolean cupMode(String modeId) {
        return cup != null && modeId != null && cup.playsMode(modeId);
    }

    @Override
    public void setEventsBusy(BooleanSupplier busy) {
        eventsBusy = busy == null ? () -> false : busy;
    }

    /** True while an event of /host (RagoPractice) is announced or played. */
    boolean eventsBusy() {
        try {
            return eventsBusy.getAsBoolean();
        } catch (RuntimeException e) {
            getLogger().log(Level.WARNING, "The events of /host could not say whether one is on", e);
            return false;
        }
    }

    /** The item of another plugin in the last slot of this player's hotbar (setHotbarExtra), or null. */
    ItemStack hotbarExtra(UUID player) {
        return extraItems.get(player);
    }

    RagoCup cup() {
        return cup;
    }

    @Override
    public boolean inPrivateGame(UUID player) {
        return state.isInPrivateGame(player);
    }

    @Override
    public Map<String, Integer> privateSettings(UUID player) {
        return state.privateSettings(player);
    }

    @Override
    public boolean inOwnerToolGame(UUID player) {
        return state.isOwnerToolGame(player);
    }

    @Override
    public boolean inPartyPractice(UUID player) {
        return state.isInPractice(player);
    }

    @Override
    public boolean sameParty(UUID one, UUID other) {
        PartyBook.Party party = parties.book().together(one);
        return party != null && !one.equals(other) && party == parties.book().together(other);
    }

    @Override
    public void botGoal(UUID bot, Location goal) {
        if (bots != null) {
            bots.goal(bot, goal);
        }
    }

    @Override
    public gg.rago.lobby.api.PlayerClone spawnClone(Player owner, Location at, ItemStack held,
            java.util.Collection<? extends Player> viewers, java.util.function.Consumer<Player> onHit) {
        return clones == null ? null : clones.spawn(owner, at, held, viewers, onHit);
    }

    @Override
    public gg.rago.lobby.api.GhostFigure spawnFigure(String name, String skinValue, String skinSignature, Location at,
            java.util.Collection<? extends Player> viewers) {
        return figures == null ? null : figures.spawn(name, skinValue, skinSignature, at, viewers);
    }

    @Override
    public String[] ghostLook(Player player) {
        String nick = nicks == null ? null : nicks.nick(player.getUniqueId());
        // a nicked player's ghost keeps the nick, and no skin of theirs (as in the replays)
        Skin skin = nick == null ? Skin.of(player) : null;
        return new String[] {nick == null ? player.getName() : nick, skin == null ? "" : skin.value(),
            skin == null ? "" : skin.signature()};
    }

    @Override
    public boolean banned(UUID player) {
        return punishments != null && punishments.ban(player) != null;
    }

    @Override
    public boolean ratedGame(UUID player) {
        String modeId = state.gameOf(player);
        return modeId != null && playsRated(player, modeId);
    }

    @Override
    public void recordRace(String modeId, UUID player, int outcome, UUID ghostOwner, boolean rated) {
        GameMode mode = settings.catalog().get(modeId);
        if (mode == null || stats == null) {
            getLogger().warning("Race of an unknown mode ignored: " + modeId);
            return;
        }
        List<UUID> racer = Collections.singletonList(player);
        if (isPrivate(racer) || isOwnerToolGame(racer)) {
            return;
        }
        // the lobby may have forgotten a player who left the race: the game says whether it was rated
        checkWeek();
        stats.raced(mode, player, outcome, ghostOwner, rated && !isUnrated(racer));
        if (outcome > 0) {
            cosmetics.win(player);
        }
        gameKills.remove(player);
    }

    @Override
    public Player summonBot(String mode, Location at, boolean strong) {
        return bots == null ? null : bots.summon(mode, at, strong);
    }

    @Override
    public void botTarget(UUID bot, Player target) {
        if (bots != null) {
            bots.target(bot, target);
        }
    }

    @Override
    public void dismissBot(UUID bot) {
        if (bots != null) {
            bots.dismiss(bot);
        }
    }

    @Override
    public void botSkill(UUID bot, boolean strong) {
        if (bots != null) {
            bots.skill(bot, strong);
        }
    }

    @Override
    public void teamsChanged(List<List<UUID>> teams) {
        for (Map.Entry<UUID, List<UUID>> opponents : opponentsOf(teams).entrySet()) {
            if (state.gameOf(opponents.getKey()) != null) {
                state.setOpponents(opponents.getKey(), opponents.getValue());
            }
        }
    }

    /** For each player of these teams, the players of the other teams. */
    static Map<UUID, List<UUID>> opponentsOf(List<List<UUID>> teams) {
        Map<UUID, List<UUID>> opponents = new LinkedHashMap<>();
        for (int t = 0; t < teams.size(); t++) {
            List<UUID> others = new ArrayList<>();
            for (int o = 0; o < teams.size(); o++) {
                if (o != t) {
                    others.addAll(teams.get(o));
                }
            }
            for (UUID player : teams.get(t)) {
                opponents.put(player, others);
            }
        }
        return opponents;
    }

    /** True if one of these players plays a game started without the queue (a /duel). */
    private boolean isUnrated(List<UUID> players) {
        for (UUID player : players) {
            if (state.isUnrated(player)) {
                return true;
            }
        }
        return false;
    }

    /** True if one of these players plays a game where the Owner had a test tool on (/owner). */
    private boolean isOwnerToolGame(List<UUID> players) {
        for (UUID player : players) {
            if (state.isOwnerToolGame(player)) {
                return true;
            }
        }
        return false;
    }

    /** True if one of these players plays a party's private game. */
    private boolean isPrivate(List<UUID> players) {
        for (UUID player : players) {
            if (state.isInPrivateGame(player)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack[] kit(Player player, String modeId) {
        // the sizes of one game play the kit of one mode (kit-de:), as the player arranged it
        modeId = settings.kitMode(modeId);
        ModeDisplay display = settings.display(modeId);
        if (display == null || display.kit() == null) {
            return null;
        }
        KitItem[] arranged = display.kit().arrange(kits.get(player.getUniqueId(), modeId));
        kitEditor.gave(player.getUniqueId(), modeId);
        ItemStack[] items = new ItemStack[Kit.SLOTS];
        for (int slot = 0; slot < Kit.SLOTS; slot++) {
            items[slot] = arranged[slot] == null ? null : arranged[slot].toItem();
        }
        return items;
    }

    @Override
    public ItemStack[] arrange(Player player, String modeId, ItemStack[] kit) {
        if (kit == null) {
            return null;
        }
        modeId = settings.kitMode(modeId);
        Kit known = Kit.of(kit);
        if (known.isEmpty()) {
            return kit;
        }
        kitEditor.learn(player.getUniqueId(), modeId, known);
        int[] to = known.placement(kits.get(player.getUniqueId(), modeId));
        ItemStack[] arranged = new ItemStack[Math.max(kit.length, Kit.SLOTS)];
        for (int slot = Kit.SLOTS; slot < kit.length; slot++) {
            arranged[slot] = kit[slot];
        }
        List<ItemStack> unread = new ArrayList<>();
        for (int slot = 0; slot < Kit.SLOTS && slot < kit.length; slot++) {
            if (kit[slot] != null && to[slot] >= 0) {
                arranged[to[slot]] = kit[slot];
            } else if (kit[slot] != null && kit[slot].getType() != Material.AIR) {
                unread.add(kit[slot]);
            }
        }
        // a stack the kit does not read (more than 64 items): the first free slot
        for (ItemStack stack : unread) {
            for (int slot = 0; slot < Kit.SLOTS; slot++) {
                if (arranged[slot] == null) {
                    arranged[slot] = stack;
                    break;
                }
            }
        }
        return arranged;
    }

    @Override
    public List<String> hypixelQuickBuy(Player player) {
        HypixelProfile profile = hypixel.get(player.getUniqueId());
        return profile == null ? null : profile.quickBuy();
    }

    @Override
    public void setGameSidebar(Player player, List<String> lines) {
        if (RagoBots.isGameBot(player)) {
            // a RagoBot of a game's own (Bot Lanes' waves) has no screen to show it on
            return;
        }
        scoreboard.setGameLines(player.getUniqueId(), lines);
        scoreboard.update(player);
    }

    /** The sidebar of the replay the player watches, out of any game; null gives back the lobby's. */
    void setReplaySidebar(Player player, List<String> lines) {
        scoreboard.setReplayLines(player.getUniqueId(), lines);
        if (lines != null) {
            scoreboard.update(player);
        }
    }

    @Override
    public Replays replays() {
        return replays != null && replays.enabled() ? replays : null;
    }

    /** The replays, also when they are off (/replay says so). */
    ReplayService replayService() {
        return replays;
    }

    @Override
    public void trainingScored(Player player, String modeId, boolean personalBest) {
        if (!countsForQuests(player, modeId)) {
            return;
        }
        gettingStarted(player.getUniqueId(), GettingStarted.Step.TRAINING);
        if (personalBest) {
            gettingStarted(player.getUniqueId(), GettingStarted.Step.RECORD);
        }
        stats.trainingQuest(player.getUniqueId(), Quests.Goal.SUCCESSES, modeId);
        if (personalBest) {
            stats.trainingQuest(player.getUniqueId(), Quests.Goal.RECORDS, modeId);
        }
    }

    @Override
    public void dailyChallengePlayed(Player player, String modeId) {
        if (countsForQuests(player, modeId)) {
            stats.trainingQuest(player.getUniqueId(), Quests.Goal.CHALLENGE, modeId);
        }
    }

    @Override
    public void trainedMinute(Player player, String modeId) {
        if (countsForQuests(player, modeId)) {
            stats.trainingQuest(player.getUniqueId(), Quests.Goal.MINUTES, modeId);
        }
    }

    /** A training of a mode of this lobby, not in a private game: the quests count it. */
    private boolean countsForQuests(Player player, String modeId) {
        return player != null && settings.catalog().get(modeId) != null && !state.countsNothing(player.getUniqueId());
    }

    /** The steps of Getting started on this server: the Hypixel import needs its key, the Discord its link. */
    List<GettingStarted.Step> gettingStartedSteps() {
        List<String> discord = server.link("discord");
        return server.gettingStarted().steps(hypixel.enabled(), discord != null && !discord.isEmpty());
    }

    /** The player did this step of Getting started: its points the first time, and the next one. */
    void gettingStarted(UUID player, GettingStarted.Step step) {
        if (RagoBots.isBot(player)) {
            return;
        }
        stats.gettingStarted(player, step, gettingStartedSteps());
    }

    @Override
    public void setDailyChallenge(String modeId, String label) {
        if (menu != null) {
            menu.setChallenge(modeId, label);
        }
    }

    @Override
    public void setModeRecords(Plugin plugin, BiFunction<String, UUID, ModeRecord> records) {
        if (menu != null && records != null) {
            menu.setRecords(plugin, records);
        }
    }

    @Override
    public void setGameNameTag(Player player, String prefix) {
        // every scoreboard takes it at its next update, within a second
        scoreboard.setGamePrefix(player.getUniqueId(), prefix);
    }

    @Override
    public void actionBar(Player player, String text) {
        // the status bar writes only in the lobby and for spectators: the game has this line to itself
        ActionBar.send(player, text);
    }

    @Override
    public List<String> hypixelHotbar(Player player) {
        HypixelProfile profile = hypixel.get(player.getUniqueId());
        return profile == null ? null : profile.hotbar();
    }

    /**
     * What shows above the name of a lobby player: what they chose, the Network level by default (plan
     * 3.5); null while nicked (nothing).
     */
    private HeadLines.Shown headChoice(Player player) {
        UUID id = player.getUniqueId();
        if (nicks.nick(id) != null) {
            return null;
        }
        PlayerStats profile = stats.book().get(id);
        HeadLines.Shown shown = HeadLines.Shown.chosen(profile == null ? null : profile.headLine());
        if (shown == HeadLines.Shown.MESSAGE && (profile.headMessage() == null || !player.hasPermission("rago.perk.message"))
                || shown == HeadLines.Shown.TITLE && !server.titles().on()) {
            shown = HeadLines.Shown.DEFAULT;
        }
        return shown;
    }

    /** In the lobby, the line above the name of this player shows their level (they are not nicked). */
    private boolean levelAbove(Player player) {
        return headChoice(player) == HeadLines.Shown.LEVEL;
    }

    /** The line above the name of a lobby player (none while nicked): what they chose, the Network level by default. */
    private String headLine(Player player) {
        UUID id = player.getUniqueId();
        HeadLines.Shown shown = headChoice(player);
        if (shown == null) {
            return "";
        }
        PlayerStats profile = stats.book().get(id);
        Titles.Title title = shown == HeadLines.Shown.TITLE ? server.titles().worn(profile) : null;
        int elo = -1;
        for (GameMode mode : settings.catalog().all()) {
            ModeStats played = profile == null ? null : profile.mode(mode.id());
            if (mode.ranked() && played != null && played.decided() > 0) {
                elo = Math.max(elo, played.elo);
            }
        }
        long now = System.currentTimeMillis();
        String day = StatsPeriod.dayKey(now);
        String week = StatsPeriod.weekKey(now);
        return HeadLines.line(shown, elo, elo < 0 ? "" : stats.book().ladder().format(elo),
                stats.book().levels().tag(stats.book().level(id)),
                profile == null ? 0 : profile.wins(StatsPeriod.ALL, null, day, week),
                profile == null ? 0 : profile.kills(StatsPeriod.ALL, null, day, week),
                profile == null ? 0 : profile.best(StatsPeriod.ALL, null, day, week),
                profile == null ? null : profile.headMessage(), title == null ? null : title.text());
    }

    /** A mode of a title (titres.familles) that this lobby does not know: its wins never count. */
    private void warnUnknownTitleModes() {
        for (Titles.Family family : server.titles().families()) {
            for (String mode : family.modes) {
                if (settings.catalog().get(mode) == null) {
                    getLogger().warning("titres.familles." + family.key + ": no mode " + mode + " in modes:, its wins never count");
                }
            }
        }
    }

    Nicks nicks() {
        return nicks;
    }

    /** The player joined: their name, for the leaderboards, their kit layouts and their Hypixel shop. */
    void joined(Player player) {
        kits.load(player.getUniqueId());
        hypixel.load(player.getUniqueId());
        stats.seen(player);
        profiles.apply(player);
        PlayerStats profile = stats.book().get(player.getUniqueId());
        if (profile != null && profile.nick() != null) {
            if (player.hasPermission("rago.perk.nick")) {
                nicks.restore(player, profile.nick());
                player.sendMessage(ChatColor.GRAY + "You play as " + ChatColor.WHITE + profile.nick() + ChatColor.GRAY
                        + " (/nick reset to stop).");
            } else {
                profile.setNick(null);
                stats.save(profile);
            }
        }
        visibility.applyVanish(player);
        social.announce(player, true);
        clans.announce(player, true);
        // back within a minute of leaving: still in their party (the owner's ask of 25/11)
        parties.rejoined(player);
        LobbyWelcome.clearTitle(player);
        LobbyWelcome.greet(player, settings);
        if (profiles.dailyReady(player.getUniqueId())) {
            player.sendMessage(ChatColor.AQUA + "Your daily reward is waiting: " + Brand.ACCENT + "/daily");
        }
        Season season = server.season();
        long now = System.currentTimeMillis();
        if (season.endsSoon(now)) {
            // the last days of the season: one line at each arrival
            player.sendMessage(ChatColor.GOLD + ChatColor.stripColor(season.name()) + " " + season.endText(now) + "! " + ChatColor.GRAY
                    + "Your best division gives its reward: " + Brand.ACCENT + "/season");
        }
        weeklyNews(player);
        List<GettingStarted.Step> steps = gettingStartedSteps();
        PlayerStats started = stats.book().get(player.getUniqueId());
        GettingStarted.Step next = GettingStarted.next(started, steps);
        if (next != null) {
            player.sendMessage(ChatColor.GOLD + "Getting started " + GettingStarted.done(started, steps) + "/" + steps.size()
                    + ChatColor.GRAY + ": next, " + ChatColor.WHITE + next.title() + ChatColor.GRAY + ". " + Brand.ACCENT
                    + "/quests");
        }
        if (!player.hasPlayedBefore() && !settings.firstChoices().isEmpty()) {
            // after the welcome, once the player sees the lobby
            getServer().getScheduler().runTaskLater(this, () -> firstJoin.openIfFree(player), 40L);
        }
    }

    // --- For the other classes of the plugin ----------------------------------------------------

    /** A line for every player in the lobby. */
    void announce(String line) {
        for (Player player : getServer().getOnlinePlayers()) {
            if (state.isInLobby(player)) {
                player.sendMessage(line);
            }
        }
    }

    /**
     * A rank gifted: the big message for every player in the lobby, one line for those in a game (not
     * to stop a fight), and fireworks around the one who got it, or the giver, if in the lobby.
     */
    void celebrateGift(Player giver, Player got, List<String> lines, String line) {
        for (Player player : getServer().getOnlinePlayers()) {
            if (inLobbyNow(player)) {
                for (String one : lines) {
                    player.sendMessage(one);
                }
                player.playSound(player.getLocation(), Sound.FIREWORK_LARGE_BLAST, 1f, 1f);
            } else {
                player.sendMessage(line);
            }
        }
        Player shown = got != null && inLobbyNow(got) ? got : inLobbyNow(giver) ? giver : null;
        if (shown != null && cosmetics != null) {
            cosmetics.giftFireworks(shown);
        }
    }

    private boolean inLobbyNow(Player player) {
        return player.isOnline() && state.isInLobby(player) && !state.isInGame(player);
    }

    CosmeticEffects cosmeticEffects() {
        return cosmetics;
    }

    /** The sidebars and name tags follow a change of rank or points, within a second anyway. */
    void refreshBoards() {
        scoreboard.updateAll();
    }

    boolean canSee(Player viewer, Player target) {
        return visibility.canSee(viewer, target);
    }

    @Override
    public boolean announcesSpectator(Player watcher) {
        return canBeSeen(watcher);
    }

    /** False for a vanished member of the staff. */
    boolean canBeSeen(Player player) {
        return !staff.vanished(player.getUniqueId());
    }

    /** The staff vanished or came back. */
    void applyVanish(Player player) {
        visibility.applyVanish(player);
    }

    /** What a muted player reads when they try to talk, or null. */
    String mutedFor(Player player) {
        return punishments.mutedMessage(player.getUniqueId());
    }

    /** True if this player's rank, given by the staff, is a staff rank. */
    boolean isStaffRank(PlayerStats profile) {
        RankDef rank = profile.rank() == null ? null : server.ranks().get(profile.rank());
        return rank != null && rank.staff();
    }

    ServerSettings server() {
        return server;
    }

    Spectating spectating() {
        return spectating;
    }

    Profiles profiles() {
        return profiles;
    }

    LevelMenu levelMenu() {
        return levelMenu;
    }

    StyleMenu styleMenu() {
        return styleMenu;
    }

    ShopMenu shop() {
        return shop;
    }

    StoreMenu store() {
        return store;
    }

    ProfileMenu profileMenu() {
        return profileMenu;
    }

    PlayerAchievements achievements() {
        return achievements;
    }

    HallOfFame hallOfFame() {
        return hallOfFame;
    }

    TitlesMenu titlesMenu() {
        return titlesMenu;
    }

    ChallengesMenu challengesMenu() {
        return challengesMenu;
    }

    Social social() {
        return social;
    }

    StaffPanel staffPanel() {
        return staffPanel;
    }

    StaffTools staff() {
        return staff;
    }

    Punishments punishments() {
        return punishments;
    }

    StatsService stats() {
        return stats;
    }

    LobbyGadgets gadgets() {
        return gadgets;
    }

    DuelRequests duels() {
        return duels;
    }

    PartyDuels partyDuels() {
        return partyDuels;
    }

    Parties parties() {
        return parties;
    }

    /** The clans, null before the start. */
    Clans clans() {
        return clans;
    }

    /** RagoBot, null before the start. */
    RagoBots bots() {
        return bots;
    }

    LobbySettings settings() {
        return settings;
    }

    QueueController queues() {
        return queues;
    }

    ModeMenu menu() {
        return menu;
    }

    KitEditor kitEditor() {
        return kitEditor;
    }

    HypixelProfiles hypixel() {
        return hypixel;
    }

    LobbyState state() {
        return state;
    }

    /** The mode with this id, or null. */
    GameMode mode(String id) {
        return settings.catalog().get(id);
    }
}
