package gg.rago.bedwars;

import gg.rago.game.RedRoverRotation;
import gg.rago.lobby.api.LobbyService;
import gg.rago.lobby.api.ModeRecord;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * RagoBedwars: the Bed Wars modes played from the lobby (Ranked Bedwars 1v1 to 4v4, RBW on Sky
 * Rise, First Rush), each on its own maps, set up with /bw or the map tool, each game in a copy of
 * its map. See the module README.
 */
public final class RagoBedwars extends JavaPlugin {

    /** The owner's reset of every player's stats, 23/11/2026: its name, as in RagoLobby. */
    static final String STATS_RESET = "stats-2026-11";

    /** How often the items of the players in a game are made unbreakable, the new ones (see Unbreakable). */
    static final long UNBREAKABLE_TICKS = 5L;

    /** After the start, the time before the first copy of a map is made, so that the first match does not wait. */
    private static final long PREWARM_TICKS = 100L;

    private LobbyService lobby;
    private BedwarsSettings settings;
    private ShopCatalog catalog;
    /** The items the ranked games do not sell, season by season (objets-interdits-classe:). */
    private SeasonBans seasonBans = SeasonBans.defaults();
    private ShopCatalog arenaCatalog;
    private FastShopRecords fastShopRecords;
    private ScenarioRecords scenarioRecords;
    private SkyHeistRecords skyHeistRecords;
    private PickBanStats pickBanStats;
    private ExecutorService io;
    private MapStore maps;
    private Instances instances;
    private BedwarsHost host;
    /** Those who watch a game with the lobby's /spectate. */
    private Watchers watchers;
    /** The last problem told about the Red Rover settings, not told again. */
    private String redRoverWarned;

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
        lobby = getServer().getServicesManager().load(LobbyService.class);
        if (lobby == null) {
            getLogger().severe("RagoLobby is not running: RagoBedwars is disabled.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        try {
            settings = BedwarsSettings.read(getConfig());
            seasonBans = SeasonBans.read(getConfig().getConfigurationSection(SeasonBans.SECTION), ShopCatalog.standard());
        } catch (IllegalArgumentException e) {
            getLogger().severe("config.yml is invalid, RagoBedwars is disabled: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        catalog = ShopCatalog.standard();
        arenaCatalog = ShopCatalog.arena();
        PracticeModsChannel.register(this);
        io = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "RagoBedwars-io");
            thread.setDaemon(true);
            return thread;
        });
        File container = getServer().getWorldContainer();
        maps = new MapStore(container, io, getLogger());
        fastShopRecords = new FastShopRecords(new File(getDataFolder(), "fastshop.yml"), io, getLogger());
        // the owner's reset of every player's stats (23/11/2026, RagoLobby does the rest), once
        fastShopRecords.resetOnce(STATS_RESET);
        fastShopRecords.load();
        scenarioRecords = new ScenarioRecords(new File(getDataFolder(), "rbw-scenarios.yml"), io, getLogger());
        scenarioRecords.load();
        skyHeistRecords = new SkyHeistRecords(new File(getDataFolder(), "sky-heist.yml"), io, getLogger());
        skyHeistRecords.load();
        pickBanStats = new PickBanStats(new File(getDataFolder(), "pick-ban.yml"), io, getLogger());
        pickBanStats.load();
        instances = new Instances(this, container, io, settings.maxGames());
        instances.deleteLeftovers();
        maps.loadAll();
        if (settings.demo() && DemoMap.buildIfMissing()) {
            BedwarsMap demo = maps.getOrCreate(DemoMap.WORLD);
            DemoMap.layout(demo);
            maps.save(demo);
            getLogger().info("Demo map " + DemoMap.WORLD + " created (carte-demo: false in config.yml turns it off)");
        }
        // the maps of Capture the Flag, made the first time a mode of config.yml plays them
        ctfMap(CtfMaps.BRIDGE, CtfMaps::bridgePlan, CtfMaps::bridgeLayout);
        ctfMap(CtfMaps.CASTLE, CtfMaps::castlePlan, CtfMaps::castleLayout);
        // the map of Rising Void, the same way
        ctfMap(RisingVoidMap.WORLD, RisingVoidMap::plan, RisingVoidMap::layout);
        // the map of Tower Fast, the same way
        ctfMap(TowerFastMap.WORLD, TowerFastMap::plan, TowerFastMap::layout);
        // the map of the Battle Royale, the same way
        ctfMap(BattleRoyaleMap.WORLD, BattleRoyaleMap::plan, BattleRoyaleMap::layout);
        // the map of Bed Hunt, the same way
        ctfMap(BedHuntMap.WORLD, BedHuntMap::plan, BedHuntMap::layout);
        if (settings.playsMap(BedHuntMap.WORLD)) {
            // what a game of Bed Hunt needs of its map (where it digs, its open ground), worked out away
            // from the server's thread before the first game: nothing of Bukkit, only the plan
            getServer().getScheduler().runTaskAsynchronously(this, BedHuntMap::survey);
        }
        // the map of Bridge Race, the same way
        ctfMap(BridgeRaceMap.WORLD, BridgeRaceMap::plan, BridgeRaceMap::layout);
        ctfMap(RailRushMap.WORLD, RailRushMap::plan, RailRushMap::layout);
        ctfMap(RagoFrontierMap.WORLD, RagoFrontierMap::plan, RagoFrontierMap::layout);
        // the map of Sky Claim, the same way; where the map is in each column (what is over the void), once
        ctfMap(SkyClaimMap.WORLD, SkyClaimMap::plan, SkyClaimMap::layout);
        if (settings.playsMap(SkyClaimMap.WORLD)) {
            getServer().getScheduler().runTaskAsynchronously(this, SkyClaimMap::survey);
        }
        ctfMap(LivingBedMap.WORLD, LivingBedMap::plan, LivingBedMap::layout);
        // the map of Emerald Rush+, the same way
        ctfMap(EmeraldRushMap.WORLD, EmeraldRushMap::plan, EmeraldRushMap::layout);
        // the map of Fireball Royale, the same way
        ctfMap(RagoBlazeMap.WORLD, RagoBlazeMap::plan, RagoBlazeMap::layout);
        // the map of Breach, the same way
        ctfMap(BreachMap.WORLD, BreachMap::plan, BreachMap::layout);
        // the maps of Pick & Ban Bed Fight, the same way
        ctfMap(RagoArsenalMap.WORLD, RagoArsenalMap::plan, RagoArsenalMap::layout);
        ctfMap(RagoReefMap.WORLD, RagoReefMap::plan, RagoReefMap::layout);
        // the map of Chained, Rago Moorings, the same way
        ctfMap(ChainedMap.WORLD, ChainedMap::plan, ChainedMap::layout);
        // the map of Sky Heist, Rago Bullion, the same way
        ctfMap(SkyHeistMap.WORLD, SkyHeistMap::plan, SkyHeistMap::layout);
        // the map of Bot Lanes, Rago Lanes, the same way
        ctfMap(BotLanesMap.WORLD, BotLanesMap::plan, BotLanesMap::layout);
        // the map of Protect Our Base, the Rago Bastion, the same way
        ctfMap(BastionMap.WORLD, BastionMap::plan, BastionMap::layout);
        // the maps of the redo of 21/12 in the style of Hypixel and Minemen, the same way: five maps of Bed
        // Fight, and a second map for Fireball Royale, Rising Void, Emerald Rush+, Living Bed, Tower Fast
        // and Capture the Flag on the bridge
        ctfMap(RagoSakuraMap.WORLD, RagoSakuraMap::plan, RagoSakuraMap::layout);
        ctfMap(RagoMesaMap.WORLD, RagoMesaMap::plan, RagoMesaMap::layout);
        ctfMap(RagoTundraMap.WORLD, RagoTundraMap::plan, RagoTundraMap::layout);
        ctfMap(RagoJungleMap.WORLD, RagoJungleMap::plan, RagoJungleMap::layout);
        ctfMap(RagoInfernoMap.WORLD, RagoInfernoMap::plan, RagoInfernoMap::layout);
        ctfMap(RagoOlympusMap.WORLD, RagoOlympusMap::plan, RagoOlympusMap::layout);
        ctfMap(RagoGroveMap.WORLD, RagoGroveMap::plan, RagoGroveMap::layout);
        ctfMap(RagoSkyportMap.WORLD, RagoSkyportMap::plan, RagoSkyportMap::layout);
        ctfMap(RagoFoundryMap.WORLD, RagoFoundryMap::plan, RagoFoundryMap::layout);
        ctfMap(RagoAtlantisMap.WORLD, RagoAtlantisMap::plan, RagoAtlantisMap::layout);
        ctfMap(RagoMoonbaseMap.WORLD, RagoMoonbaseMap::plan, RagoMoonbaseMap::layout);

        watchers = new Watchers(this);
        getServer().getPluginManager().registerEvents(watchers, this);
        host = new BedwarsHost(this);
        getServer().getPluginManager().registerEvents(host, this);
        if (lobby.replays() != null) {
            // the replays of the games (/replay) are shown in a free copy of their map
            lobby.replays().registerStages(this, ReplayWorlds.KIND, new ReplayWorlds(this));
        }
        getServer().getScheduler().runTaskTimer(this, host::keepUnbreakable, UNBREAKABLE_TICKS, UNBREAKABLE_TICKS);
        MapCommands commands = new MapCommands(this);
        PluginCommand bw = getCommand("bw");
        bw.setExecutor(commands);
        bw.setTabCompleter(commands);
        // the new items given to oneself in a game, to try them (the staff)
        ItemsCommand items = new ItemsCommand(this);
        PluginCommand itemsCommand = getCommand("items");
        itemsCommand.setExecutor(items);
        itemsCommand.setTabCompleter(items);
        // the FFA: where one spawns (FFA Ranked Bedwars: Top bridge, Low, Mid, Diamond, Base or Random)
        getCommand("ffaspawn").setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof org.bukkit.entity.Player)) {
                return true;
            }
            org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
            BedwarsGame game = host.gameOf(player.getUniqueId());
            if (!(game instanceof FfaGame) || !((FfaGame) game).openSpawnMenu(player)) {
                player.sendMessage(org.bukkit.ChatColor.RED + "Only in the FFA, on a map with spawns to choose (Archway FFA).");
            }
            return true;
        });

        // Pick & Ban Bed Fight: the numbers of the items in the drafts (the staff, for the balance)
        getCommand("pickban").setExecutor((sender, command, label, args) -> {
            if (!sender.hasPermission(MapCommands.PERMISSION)) {
                sender.sendMessage(org.bukkit.ChatColor.RED + "You can't do that.");
                return true;
            }
            List<String> modes = new ArrayList<>();
            for (String mode : settings.modes()) {
                if (settings.kind(mode) == BedwarsSettings.Kind.PICK_BAN) {
                    modes.add(mode);
                }
            }
            String mode = args.length > 0 ? PickBanStats.modeNamed(modes, args[0]) : modes.isEmpty() ? null : modes.get(0);
            if (mode == null) {
                sender.sendMessage(org.bukkit.ChatColor.RED + "/" + label + " <mode>: one of " + (modes.isEmpty() ? "none"
                        : String.join(", ", modes)) + ".");
                return true;
            }
            for (String line : pickBanStats.report(mode)) {
                sender.sendMessage(line);
            }
            return true;
        });

        // Attack and Defense, the Bed Break Simulator: the kit of the round (the menu opens by itself before each round)
        getCommand("kit").setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof org.bukkit.entity.Player)) {
                return true;
            }
            org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
            BedwarsGame game = host.gameOf(player.getUniqueId());
            if (!(game instanceof KitMenu.Chooser) || !((KitMenu.Chooser) game).openKitMenu(player)) {
                player.sendMessage(org.bukkit.ChatColor.RED + "Only in Attack and Defense and the Bed Break Simulator: the kits"
                        + " of the round.");
            }
            return true;
        });

        List<String> hosted = new ArrayList<>();
        for (String mode : settings.modes()) {
            if (lobby.registerHost(this, mode, host)) {
                hosted.add(mode);
            } else {
                getLogger().warning("The lobby has no mode \"" + mode + "\" in its config.yml: it stays closed.");
            }
        }
        // under Fast Shop in the menus of the lobby: the record of its first list, in the place of the Daily Streak
        lobby.setModeRecords(this, this::modeRecord);
        // Once: the kills and deaths of the Bed Wars modes start again from 0, since a final kill
        // no longer counts as a kill too and a death in the void without a killer counts (21/11/2026)
        lobby.resetKillsOnce("kills-bedwars-2026-11", settings.modes());
        List<BedwarsMap> playable = playableMaps();
        List<String> names = new ArrayList<>();
        for (BedwarsMap map : playable) {
            names.add(map.world());
        }
        getLogger().info("Bed Wars maps ready: " + (names.isEmpty() ? "none (set one up with /bw)" : String.join(", ", names))
                + "; modes " + hosted + "; " + settings.maxGames() + " games at once at most");
        for (String mode : hosted) {
            List<String> missing = new ArrayList<>();
            for (String map : settings.mapsOf(mode)) {
                if (maps.get(map) == null || !maps.get(map).playable()) {
                    missing.add(map);
                }
            }
            if (!missing.isEmpty()) {
                getLogger().warning("Mode " + mode + ": " + String.join(", ", missing) + " not ready (no folder with a "
                        + BedwarsMap.FILE_NAME + " in the worlds folder, or not complete): skipped");
            }
        }
        // the first copy is of a real map when there is one: the demo map only serves without them
        getServer().getScheduler().runTaskLater(this,
                () -> instances.prepare(MapStore.inAdvance(playableMaps()), false), PREWARM_TICKS);
    }

    /**
     * A map of Capture the Flag ({@link CtfMaps}), built and set up the first time a mode of
     * config.yml lists it; left as it is once its world exists (its points can be changed with /bw).
     */
    private void ctfMap(String name, Supplier<CtfMaps.Plan> plan, Consumer<BedwarsMap> layout) {
        if (!settings.playsMap(name) || !CtfMaps.buildIfMissing(name, plan)) {
            return;
        }
        BedwarsMap map = maps.getOrCreate(name);
        layout.accept(map);
        maps.save(map);
        // the line of the CI for the maps of Capture the Flag, kept as it was
        getLogger().info((CtfMaps.isCtfMap(name) ? "Capture the Flag map " + name + " created"
                : "Map " + name + " created by the plugin"));
    }

    @Override
    public void onDisable() {
        if (lobby != null && lobby.replays() != null) {
            // the replays watched in the game worlds end first, before the worlds go
            lobby.replays().unregisterStages(this);
        }
        if (host != null) {
            host.abortAll();
            host = null;
        }
        // On the server's own thread (the stop command), the game worlds are unloaded and deleted.
        // Stopped by a signal, the server disables its plugins from another thread while its worlds
        // still tick: they are left as they are, and deleted at the next start.
        if (instances != null && getServer().isPrimaryThread()) {
            instances.unloadAll();
        }
        if (lobby != null) {
            lobby.unregisterHosts(this);
        }
        if (io != null) {
            // The map files being written are finished; the copies being made are deleted at the next start.
            io.shutdown();
            try {
                io.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Every map that can be played now, whatever its number of teams. */
    List<BedwarsMap> playableMaps() {
        List<BedwarsMap> playable = new ArrayList<>();
        for (BedwarsMap map : maps.all()) {
            if (map.playable()) {
                playable.add(map);
            }
        }
        return playable;
    }

    LobbyService lobby() {
        return lobby;
    }

    BedwarsSettings settings() {
        return settings;
    }

    SeasonBans seasonBans() {
        return seasonBans;
    }

    /**
     * The settings of every Red Rover, for Red Rover Top Bridge: red-rover in the config.yml of
     * RagoPractice, where the owner sets those of all the Red Rovers; the defaults without it, or
     * when they are wrong (told once in the log).
     */
    RedRoverRotation.Settings redRover() {
        ConfigurationSection section = redRoverSection();
        RedRoverRotation.Settings rover = section == null ? null : RedRoverTopBridgeGame.settingsOf(section);
        if (rover == null) {
            warnRedRover(section == null ? "no red-rover in the config.yml of RagoPractice (is it installed?)"
                    : RedRoverTopBridgeGame.problemOf(section));
            return RedRoverRotation.Settings.DEFAULTS;
        }
        return rover;
    }

    /** The rounds that win a 1v1 of Red Rover Top Bridge (red-rover.points-par-1v1-top-bridge of RagoPractice). */
    int redRoverRounds() {
        return redRoverRounds(RedRoverTopBridgeGame.TOP_BRIDGE_ROUNDS);
    }

    /**
     * The rounds that win a 1v1 of a Red Rover of Bed Wars under this key of red-rover in RagoPractice
     * (points-par-1v1-top-bridge, points-par-1v1-top-bed-fight); one when missing or wrong.
     */
    int redRoverRounds(String key) {
        ConfigurationSection section = redRoverSection();
        int rounds = section == null ? RedRoverTopBridgeGame.ROUNDS_PER_1V1 : RedRoverTopBridgeGame.roundsOf(section, key);
        if (rounds < 0) {
            warnRedRover(key + " must be from 1 to " + RedRoverTopBridgeGame.MAX_ROUNDS_PER_1V1);
            return RedRoverTopBridgeGame.ROUNDS_PER_1V1;
        }
        return rounds;
    }

    /** red-rover in the config.yml of RagoPractice, or null. */
    private ConfigurationSection redRoverSection() {
        Plugin practice = getServer().getPluginManager().getPlugin("RagoPractice");
        return practice == null ? null : practice.getConfig().getConfigurationSection("red-rover");
    }

    private void warnRedRover(String problem) {
        if (!problem.equals(redRoverWarned)) {
            redRoverWarned = problem;
            getLogger().warning("Red Rover Top Bridge: " + problem + ". It plays with the default settings of Red Rover.");
        }
    }

    ShopCatalog catalog() {
        return catalog;
    }

    /** The best times of Fast Shop. */
    FastShopRecords fastShopRecords() {
        return fastShopRecords;
    }

    /** The best times of RBW Scenarios. */
    ScenarioRecords scenarioRecords() {
        return scenarioRecords;
    }

    /** The hauls of Sky Heist, season by season. */
    SkyHeistRecords skyHeistRecords() {
        return skyHeistRecords;
    }

    /** The numbers of the items in the drafts of Pick & Ban Bed Fight. */
    PickBanStats pickBanStats() {
        return pickBanStats;
    }

    /** Rows of the top under Fast Shop in the menus of the lobby (plan 3.4: a top 3). */
    static final int MODE_TOP = 3;

    /**
     * The record the menus of the lobby show under a Fast Shop mode, in the place of its Daily
     * Streak (plan 3.4), lifetime: its first list, the one each game starts on, as a training
     * shows the variant it starts on; under RBW Scenarios, its first situation, the same way; under
     * Sky Heist, the hauls of the season. Null for the other modes: they keep their Daily Streak.
     */
    ModeRecord modeRecord(String modeId, UUID viewer) {
        BedwarsSettings.Kind kind = settings.kind(modeId);
        if (kind == BedwarsSettings.Kind.SKY_HEIST) {
            return skyHeistRecords.modeRecord(lobby().season(), viewer, MODE_TOP);
        }
        if (kind == BedwarsSettings.Kind.RBW_SCENARIOS) {
            ScenarioGame.Situation situation = ScenarioGame.Situation.values()[0];
            return scenarioRecords.modeRecord(situation.id, situation.label, viewer, MODE_TOP);
        }
        if (kind != BedwarsSettings.Kind.FAST_SHOP) {
            return null;
        }
        FastShopGame.Order first = FastShopGame.ORDERS.get(0);
        return fastShopRecords.modeRecord(first.id, first.name, viewer, MODE_TOP);
    }

    /** The shop of the arena (Free FFA). */
    ShopCatalog arenaCatalog() {
        return arenaCatalog;
    }

    MapStore maps() {
        return maps;
    }

    Instances instances() {
        return instances;
    }

    BedwarsHost host() {
        return host;
    }

    /** Those who watch a game (/spectate). */
    Watchers watchers() {
        return watchers;
    }
}
