package gg.rago.practice;

import gg.rago.game.ArenaGrid;
import gg.rago.game.LoneRotation;
import gg.rago.game.PairRotation;
import gg.rago.game.RedRoverRotation;
import gg.rago.lobby.api.LobbyService;
import gg.rago.lobby.api.MatchHost;
import gg.rago.lobby.api.VoidGenerator;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * RagoPractice: the practice modes played from the lobby. Duels (sumo, boxing, KB displace, block
 * fight, fireball fight, block edit, bow duel), the trainings (clutch, block
 * in, fast defense, extends, timed bridge, ladder clutch, pearls, fireballs, aim, block edit), the bots, and the
 * open arenas (block placement, bridge fight), each in zones of an empty world. See the README.
 */
public final class RagoPractice extends JavaPlugin {

    /** The owner's reset of every player's stats, 23/11/2026: its name, as in RagoLobby. */
    static final String STATS_RESET = "stats-2026-11";

    /** Height of the arena platforms. */
    static final int ARENA_Y = VoidGenerator.PLATFORM_Y;
    /** The z of the first row of zones of the practice modes (the sumo plays on z = 0). */
    static final int FIRST_ROW_Z = 1000;
    /** The rows of two modes are this far apart. */
    static final int ROW_SPACING = 400;
    /** The id of the gold block: a marker on the owner's maps. */
    static final int GOLD_ID = 41;
    /** The file that says the arena world is the plugin's own: it is made again at each start. */
    static final String MARKER = "rago-arenas.txt";

    private LobbyService lobby;
    private SumoHost sumo;
    /** The maps being copied into the zones of the modes that play on maps. */
    private final List<MapZones> mapZones = new ArrayList<>();
    private PracticeGames games;
    /** Those who watch a game with the lobby's /spectate. */
    private Spectators spectators;
    /** What the players of the duels had at their end, for the [View] of the recap. */
    private EndInventories endInventories;
    /** The events PREMIUM players host (/host). */
    private Events events;
    private Records records;
    /** /records and the wall of the records, once the modes are known; null before. */
    private RecordsMenu recordsMenu;
    private TrainingPrefs prefs;
    /** The courses of Course Maker (courses.yml), or null while the plugin starts. */
    private PlayerCourses courses;
    /** How often courses.yml is written, if something changed: ten seconds. */
    static final long COURSES_SAVE_TICKS = 200L;
    /** The ghosts of Ghost Ranked (ghosts.yml), or null while the plugin starts. */
    private GhostStore ghosts;
    /** The challenge of the day (/challenge). */
    private Challenges challenges;
    private final List<String> hosted = new ArrayList<>();
    /** The ranked twins of the duels (plan 3.7), played by the hosts of their modes of Solo. */
    private final List<String> rankedTwins = new ArrayList<>();
    /** The other sizes of a mode (the Fireball Fight of FUN PRACTICE), played by the host of the mode. */
    private final List<String> sizeTwins = new ArrayList<>();
    /** The Network XP of the trainings and the free arenas, given every two minutes. */
    private PracticeXp xp;
    /** How often the XP of the trainings goes to the lobby: two minutes. */
    static final long XP_PAY_TICKS = 2400L;
    /** How often the items of the players in a game are made unbreakable, the new ones (see Unbreakable). */
    static final long UNBREAKABLE_TICKS = 5L;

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
            getLogger().severe("RagoLobby is not running: RagoPractice is disabled.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        FileConfiguration config = getConfig();
        String worldName = config.getString("monde-arenes", "arenes");
        int spacing = config.getInt("espacement", 200);
        int slots = config.getInt("arenes-max", 16);
        int radius = config.getInt("sumo.rayon", 7);
        int points = config.getInt("sumo.points-pour-gagner", 1);
        String problem = check(worldName, spacing, slots, radius, points);
        if (problem == null) {
            problem = checkModes(config);
        }
        if (problem != null) {
            getLogger().severe("config.yml is invalid, RagoPractice is disabled: " + problem);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        World world = arenaWorld(worldName);
        xp = new PracticeXp(xpRules(config));
        getServer().getScheduler().runTaskTimer(this, this::payXp, XP_PAY_TICKS, XP_PAY_TICKS);
        records = new Records(this, new File(getDataFolder(), "records.yml"));
        records.load();
        // Block in: the enemy breaks the block-in for real now (see BlockInTraining); the times of
        // before, against the enemy of before, start again from nothing (a copy is kept)
        records.resetOnce("block-in-2026-11", "block-in.");
        // The owner's reset of every player's stats (23/11/2026, RagoLobby does the rest): every
        // record and top score starts again, and so does the challenge of the day (copies kept).
        // No other reset of the records until the release.
        File challengeFile = new File(getDataFolder(), "defi.yml");
        if (records.resetOnce(STATS_RESET, "") >= 0) {
            setAside(challengeFile, new File(getDataFolder(), "defi-sauvegarde-" + STATS_RESET + ".yml"));
        }
        RecordCatalog.define(records.book());
        prefs = new TrainingPrefs(this, new File(getDataFolder(), "reglages.yml"));
        prefs.load();
        courses = new PlayerCourses(this, new File(getDataFolder(), "courses.yml"));
        courses.load();
        getServer().getScheduler().runTaskTimer(this, courses::saveIfChanged, COURSES_SAVE_TICKS, COURSES_SAVE_TICKS);
        ghosts = new GhostStore(this, new File(getDataFolder(), "ghosts.yml"));
        ghosts.load();
        getServer().getScheduler().runTaskTimer(this, ghosts::saveIfChanged, COURSES_SAVE_TICKS, COURSES_SAVE_TICKS);
        challenges = new Challenges(this, challengeSettings(config), challengeFile);

        spectators = new Spectators(this);
        getServer().getPluginManager().registerEvents(spectators, this);
        endInventories = new EndInventories();
        getServer().getPluginManager().registerEvents(endInventories, this);
        getCommand("matchinv").setExecutor(endInventories);
        sumo = new SumoHost(this, world, new ArenaGrid(slots, spacing), radius, points, zoneMaps(config, "sumo.cartes", spacing,
                "the sumo"));
        getServer().getPluginManager().registerEvents(sumo, this);
        if (!lobby.registerHost(this, SumoHost.MODE_ID, sumo)) {
            getLogger().warning("The lobby has no mode \"" + SumoHost.MODE_ID + "\" in its config.yml: the sumo duel stays closed.");
        } else {
            alsoRanked(sumo, SumoHost.RANKED_MODE_ID);
        }

        games = new PracticeGames(this, world);
        getServer().getPluginManager().registerEvents(games, this);
        getServer().getScheduler().runTaskTimer(this, games::keepUnbreakable, UNBREAKABLE_TICKS, UNBREAKABLE_TICKS);
        events = new Events(this, eventSettings(config));
        getServer().getPluginManager().registerEvents(events, this);
        events.start();
        registerModes(config, world, slots, spacing);
        getCommand("host").setExecutor(events);
        getCommand("event").setExecutor(events);
        getCommand("join").setExecutor(events);
        getServer().getPluginManager().registerEvents(challenges, this);
        challenges.start(hosted);
        getCommand("challenge").setExecutor(challenges);
        getCommand("aimtop").setExecutor(new AimTop(this));
        getCommand("speed").setExecutor(new SpeedCommand(this));
        getCommand("center").setExecutor(new CenterCommand(this));
        startRecords(config);
        getLogger().info("Arenas in the world " + world.getName() + ": " + slots + " games of each mode at once at most. Modes: "
                + String.join(", ", hosted) + (rankedTwins.isEmpty() ? "" : "; ranked: " + String.join(", ", rankedTwins))
                + (sizeTwins.isEmpty() ? "" : "; other sizes: " + String.join(", ", sizeTwins)));
    }

    /**
     * /records, the wall of the records on its point of the lobby (mur-des-records, "" for none),
     * the record of each training under its mode in the menus of the lobby, and the boards of the
     * biggest clutches of the week, rewarded with the lobby's on Monday.
     */
    private void startRecords(FileConfiguration config) {
        recordsMenu = new RecordsMenu(this, RecordCatalog.played(hosted));
        getServer().getPluginManager().registerEvents(recordsMenu, this);
        getCommand("records").setExecutor(recordsMenu);
        String wall = config.getString("mur-des-records", "records");
        if (wall != null && !wall.trim().isEmpty()) {
            lobby.setLobbyBoard(this, wall.trim(), RecordsMenu.WALL_LINES, recordsMenu::wall, recordsMenu::wallClick);
        }
        // under each training in the menus of the lobby: its record, in the place of the Daily Streak
        lobby.setModeRecords(this, recordsMenu::modeRecord);
        if (hosted.contains("clutch")) {
            String board = "clutch." + ClutchTraining.ISLAND.id;
            lobby.addWeeklyBoard(this, "Biggest clutches", week -> ClutchTraining.weekRanking(records.book(), board, week));
        }
        if (hosted.contains("clutch-top-fight")) {
            String board = "clutch-top-fight." + ClutchTraining.TOP.id;
            lobby.addWeeklyBoard(this, "Biggest top fight clutches", week -> ClutchTraining.weekRanking(records.book(), board, week));
        }
    }

    /** The empty world of the arenas, made again at each start when it is the plugin's own. */
    private World arenaWorld(String worldName) {
        World world = getServer().getWorld(worldName);
        if (world == null) {
            File folder = new File(getServer().getWorldContainer(), worldName);
            if (new File(folder, MARKER).isFile()) {
                // Built again from nothing: what a crash left in a zone goes with it.
                deleteFolder(folder);
            }
            world = new WorldCreator(worldName).generator(new VoidGenerator()).generateStructures(false).createWorld();
            try {
                Files.write(new File(world.getWorldFolder(), MARKER).toPath(),
                        "This world is made again by RagoPractice at each start: build nothing in it.\n".getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                getLogger().log(Level.WARNING, "The arena world could not be marked as the plugin's own", e);
            }
        }
        world.setPVP(true);
        world.setStorm(false);
        world.setThundering(false);
        world.setGameRuleValue("doDaylightCycle", "false");
        world.setGameRuleValue("doMobSpawning", "false");
        world.setGameRuleValue("doFireTick", "false");
        world.setTime(6000L);
        return world;
    }

    private void deleteFolder(File folder) {
        File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteFolder(file);
                } else if (!file.delete()) {
                    getLogger().warning("Could not delete " + file);
                }
            }
        }
        if (!folder.delete()) {
            getLogger().warning("Could not delete " + folder);
        }
    }

    /** Every practice mode, on its own row of zones. */
    private void registerModes(FileConfiguration config, World world, int slots, int spacing) {
        int boxing = config.getInt("points-pour-gagner.boxing", 100);
        int blocks = config.getInt("points-pour-gagner.block-fight", 100);
        int edit = config.getInt("points-pour-gagner.block-edit", 5);
        int bridge = config.getInt("points-pour-gagner.bridge-fight", 5);
        int bridgeProtection = config.getInt("bridge-fight.protection-1v1", 2);
        int aimXp = config.getInt("aim-trainer.xp-par-seconde", 1);
        int aimHits = config.getInt("aim-trainer.touches-par-xp", 10);
        BlockInTraining.Island island = blockInIsland(config);

        List<MapZones.ZoneMap> arenas = zoneMaps(config, "boxing.cartes", spacing, "the boxing");
        PracticeHost boxingHost = register("boxing", (h, m, a, t) -> new Boxing(h, m, a, t, boxing), slots, spacing, false);
        onMaps(boxingHost, arenas);
        alsoRanked(boxingHost, "ranked-boxing");
        // KB displace 1v1 left the menus (the owner, 23/11): its row stays reserved, so that the other
        // modes keep their zones; its code stays, unplugged
        hosted.add("(kb-displace)");
        List<MapZones.ZoneMap> blockMaps = zoneMaps(config, "block-fight.cartes", spacing, "the block placement");
        PracticeHost blockFight = register("block-fight-1v1", (h, m, a, t) -> new BlockFight(h, m, a, t, blocks), slots, spacing,
                false);
        onMaps(blockFight, blockMaps);
        alsoRanked(blockFight, "ranked-block-fight-1v1");
        // the 2v2 host plays the 1v2 too (block-fight-1v2, alsoSize at the end): three players as one team
        BlockFightTurns.Settings blockLone = blockFightLone(config);
        int blockPairs = config.getInt("block-fight-rotation-2v2.manches", 3);
        // and Juggernaut (Abel, 29/11), on its maps too
        int juggernautTarget = config.getInt("juggernaut.objectif", 100);
        int juggernautMinutes = config.getInt("juggernaut.minutes", 10);
        PracticeHost blockFight2v2 = register("block-fight-2v2", (h, m, a, t) -> JuggernautFight.MODE.equals(m.id())
                ? JuggernautFight.create(h, m, a, t, juggernautTarget, juggernautMinutes)
                : BlockFight.create(h, m, a, t, blocks, blockLone, blockPairs), slots, spacing, false);
        onMaps(blockFight2v2, blockMaps);
        // the rows of the old Top Fight, and of Attack and Defense (on the owner's maps, in the Bed
        // Wars plugin), stay reserved, so that the other modes keep their zones
        hosted.add("(top-fight-1v1)");
        hosted.add("(top-fight-2v2)");
        hosted.add("(attack-defense-1v1)");
        hosted.add("(attack-defense-2v2)");
        onMaps(register("fireball", FireballFight::new, slots, spacing, false),
                zoneMaps(config, "fireball.cartes", spacing, "the fireball fight"));
        // the islands side by side, close enough to see the players of the next ones
        ClutchTraining.Island clutchIsland = clutchIsland(config);
        register("clutch", (h, m, a, t) -> new ClutchTraining(h, m, a, t, false, clutchIsland), slots, ClutchTraining.SPACING, false);
        register("block-in", (h, m, a, t) -> new BlockInTraining(h, m, a, t, island), slots, spacing, false);
        register("fast-defense", FastDefenseTraining::new, slots, spacing, false);
        register("extend-practice", ExtendTraining::new, slots, spacing, false);
        register("ladder-practice", LadderTraining::new, slots, spacing, false);
        // the pearl practice and the fireball practice left the menus (the owner, 23/11): their rows stay
        // reserved, their records stay (RecordCatalog), out of /records and the wall; the Bed Wars maps
        // they played on are no longer read
        hosted.add("(pearl-practice)");
        hosted.add("(fireball-practice)");
        register("aim-trainer", (h, m, a, t) -> new AimTrainer(h, m, a, t, aimXp, aimHits), slots, spacing, false);
        // the Combo bot left the menus (the owner, 22/11): its row stays reserved, so that the other
        // modes keep their zones; its records stay (RecordCatalog), out of /records and the wall
        hosted.add("(combo-bot)");
        // KB displace against a bot left the menus too (the owner, 23/11), its records kept
        hosted.add("(kb-displace-bot)");
        List<MapZones.ZoneMap> arenaMaps = withoutBlocks(zoneMaps(config, "block-fight-arena.cartes", spacing,
                "the block placement arena"), GOLD_ID);
        onMaps(register("block-fight-arena", (h, m, a, t) -> new BlockArena(h, m, a, t, false), slots, spacing, true), arenaMaps);
        // Arena Free: the same arena of the owner, with its slime, for a free for all fight
        onMaps(register("free-ffa", (h, m, a, t) -> new BlockArena(h, m, a, t, true), slots, spacing, true), arenaMaps);
        onMaps(register("bridge-fight", BridgeArena::new, slots, spacing, true), bridgeMaps(config, spacing));
        // the row of the old Ranked scenarios stays reserved, so that the other modes keep their zones
        hosted.add("(scenarios-ranked)");
        register("clutch-top-fight", (h, m, a, t) -> new ClutchTraining(h, m, a, t, true, null), slots, ClutchTraining.SPACING, false);
        register("block-edit", BlockEditTraining::new, slots, spacing, false);
        register("block-edit-duel", (h, m, a, t) -> new BlockEditDuel(h, m, a, t, edit), slots, spacing, false);
        // the Bridge fight left the Duels, and its ranked one too (the owner, 29/11): still registered
        // here, hidden in the lobby, so that the modes after it keep their zones
        register("bridge-fight-1v1", (h, m, a, t) -> new BridgeDuel(h, m, a, t, bridge, bridgeProtection), slots, spacing, false);
        BlockExtendTraining.Course course = blockExtendCourse(config, spacing);
        register("block-extend", (h, m, a, t) -> new BlockExtendTraining(h, m, a, t, course), slots, spacing, false);
        BowTraining.Course bow = bowCourse(config, spacing);
        int bowHits = config.getInt("points-pour-gagner.bow", 10);
        // Bow training left the menus (the owner, 28/11, evening: "Bow Training à enlever"): its row
        // stays reserved, so that the other modes keep their zones; its code stays, unplugged (its
        // course still serves the bow duel)
        hosted.add("(bow-training)");
        register("bow-duel", (h, m, a, t) -> new BowDuel(h, m, a, t, bowHits, bow), slots, spacing, false);
        // the events of /host: one game at a time each, on the sumo maps
        List<MapZones.ZoneMap> eventMaps = zoneMaps(config, "sumo.cartes", spacing, "the events");
        for (EventGame.Kind kind : EventGame.Kind.values()) {
            onMaps(register(kind.modeId(), (h, m, a, t) -> events.created(new EventGame(h, m, a, t, events)), slots, spacing, true),
                    eventMaps);
        }
        // the bridge fight in 2v2, as the 1v1 (each team side by side on its pad); last, so that
        // the other modes keep their zones
        register("bridge-fight-2v2", (h, m, a, t) -> new BridgeDuel(h, m, a, t, bridge, bridgeProtection), slots, spacing, false);
        // the timed bridge, its twelve courses side by side; last too. Its zones BridgeTraining.SPACING
        // apart, so that no player sees another one (Abel, 4/12: « Le timed birdhe ca ne doit pas etre
        // partager les lobby »); its row stays where it was
        register("bridge-chrono", BridgeTraining::new, slots, BridgeTraining.SPACING, false);
        // FUN PRACTICE (plan 6.1), after the others so that they keep their zones: the Fireball Fight
        // of the knockback, three players each for themselves (a player a side), on the plugin's
        // platform or on the maps of fireball-knockback.cartes (its other sizes too, alsoSize at the
        // end), and the Snowball Spleef
        int fireballPoints = Math.max(1, Math.min(10, config.getInt("fireball-knockback.points-pour-gagner", 1)));
        FireballKnockback.Settings fireball = fireballKnockback(config);
        PracticeHost fireballHost = register("fireball-knockback", (h, m, a, t) -> new FireballKnockback(h, m, a,
                FireballKnockback.sidesOf(m, t), fireballPoints, fireball), slots, spacing, false);
        onMaps(fireballHost, zoneMaps(config, "fireball-knockback.cartes", spacing, "the Fireball Fight of FUN PRACTICE"));
        int spleefPoints = Math.max(1, Math.min(10, config.getInt("snowball-spleef.points-pour-gagner", 1)));
        SnowballSpleef.Settings spleef = snowballSpleef(config);
        register("snowball-spleef", (h, m, a, t) -> new SnowballSpleef(h, m, a, t, spleefPoints, spleef), slots, spacing, false);
        // Red Rover (plan 6.5), after the others too: the sumo in 1v1 in turn, on the sumo maps
        RedRoverRotation.Settings rover = redRover(config);
        int sumoRadius = config.getInt("sumo.rayon", 7);
        onMaps(register("red-rover-sumo", (h, m, a, t) -> new RedRover(h, m, a, t, rover, sumoRadius), slots, spacing, false),
                zoneMaps(config, "sumo.cartes", spacing, "the Red Rover Sumo"));
        // the duels played as Red Rovers: the block edit (a clean edit wins the 1v1) and the block
        // placement on its maps (the first to red-rover.points-par-1v1-block-placement wins it)
        register("red-rover-block-edit", (h, m, a, t) -> new BlockEditDuel(h, m, a, RedRover.alone(t), edit)
                .asRedRover("Red Rover Block Edit", rover), slots, spacing, false);
        int roverBlocks = config.getInt("red-rover.points-par-1v1-block-placement", 10);
        onMaps(register("red-rover-block-placement", (h, m, a, t) -> new BlockFight(h, m, a, RedRover.alone(t), roverBlocks)
                .asRedRover("Red Rover Block Placement", rover), slots, spacing, false), blockMaps);
        // Find Your Sensitivity (plan, step 7) left the menus (the owner, 22/11, 19h51): its row stays
        // reserved, so that the other modes keep their zones; its code stays, unplugged
        hosted.add("(find-your-sensitivity)");
        // Block aim, the placement on a target (plan, step 6.4), left the menus (the owner, 28/11,
        // evening: Block Method 1v1 in its place in Practice): its row stays reserved, its code unplugged
        hosted.add("(block-aim)");
        // Parkour Duel (FUN PRACTICE, the owner's choice of 22/11), last, so that the others keep their zones
        int parkourPoints = Math.max(1, Math.min(10, config.getInt("parkour-duel.points-pour-gagner", 1)));
        register("parkour-duel", (h, m, a, t) -> new ParkourDuel(h, m, a, t, parkourPoints), slots, spacing, false);
        // the modes of 27/11 and after, each after the others, so that the others keep their zones
        // (a mode registered among them moves every zone after it): new modes go at the end
        // Hypixel Bow Practice (the owner's ask of 27/11): a zombie on a bridge, knocked off and hit in the air
        BowPractice.Course bowPractice = bowPracticeCourse(config, spacing);
        register("bow-practice", (h, m, a, t) -> new BowPractice(h, m, a, t, bowPractice), slots, spacing, false);
        // Block Pattern Practice (the owner's ask of 27/11): the techniques of his video Block Method
        register("block-pattern-practice", BlockPatternPractice::new, slots, spacing, false);
        // the timed bridge on a real map (Abel, 4/12): from a base of his Bed Fight map, then on his
        // Archway of the RBW queue, up to the build limit and over the middle, a copy for each player
        registerMapBridge(config, "bridge-chrono-bed-fight", slots);
        registerMapBridge(config, "bridge-chrono-rbw", slots);
        // the other sizes of the Fireball Fight of FUN PRACTICE (the owner, 28/11: "Oui 1v1 1v1v1 ou
        // meme 1v1v1v1 et meme par team quand les joueurs lance en party"): played by its host, in its
        // zones and on its maps, as the ranked twins; no row of their own, so no zone moves
        alsoSize(fireballHost, "fireball-knockback-1v1");
        alsoSize(fireballHost, "fireball-knockback-1v1v1v1");
        alsoSize(fireballHost, "fireball-knockback-2v2");
        alsoSize(fireballHost, "fireball-knockback-3v3");
        // Block Placement 1v2 (Abel, 29/11: « des mods 2v2 a 3 »): by the host of the 2v2, on its maps
        alsoSize(blockFight2v2, "block-fight-1v2");
        // the Rotation 2v2 (the same ask: a party of three with RagoBot), by the host of the 2v2 too
        alsoSize(blockFight2v2, "block-fight-rotation-2v2");
        // Juggernaut (Abel, 29/11: « Code Juggernaut a la toute fin »), by the host of the 2v2 too
        alsoSize(blockFight2v2, "juggernaut");
        // Battle Rush+ (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »), on the last row, so
        // that the others keep their zones; its 2v2 by the same host, in its zones
        BattleRush.Settings battleRush = battleRush(config);
        PracticeHost battleRushHost = register("battle-rush-1v1", (h, m, a, t) -> new BattleRush(h, m, a, t, battleRush),
                slots, spacing, false);
        alsoSize(battleRushHost, "battle-rush-2v2");
        // MLG Rush+ (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »), on the last row too;
        // its 2v2 by the same host, in its zones
        MlgRush.Settings mlgRush = mlgRush(config);
        PracticeHost mlgRushHost = register("mlg-rush-1v1", (h, m, a, t) -> new MlgRush(h, m, a, t, mlgRush),
                slots, spacing, false);
        alsoSize(mlgRushHost, "mlg-rush-2v2");
        // Fireball Lab (the analysis of 5/12) left the menus (Abel, 6/12: « Fireball lab : enleve le mod »):
        // its row stays reserved, so that the other modes keep their zones; its records stay
        // (RecordCatalog), out of /records and the wall; its code stays, unplugged; the Bed Wars maps of
        // fireball-lab.cartes are no longer read
        hosted.add("(fireball-lab)");
        // Pillar Race (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »), on the last row too
        PillarRace.Settings pillarRace = pillarRace(config);
        register("pillar-race-1v1", (h, m, a, t) -> new PillarRace(h, m, a, t, pillarRace), slots, spacing, false);
        // Course Maker (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »), on the last row too:
        // the courses of the players, their votes and the rotation of the week, in courses.yml
        register("course-maker", (h, m, a, t) -> new CourseMaker(h, m, a, t, courses), slots, spacing, false);
        getCommand("course").setExecutor(new CourseCommand(this, courses));
        // Bed Rush (Abel, 6/12: « Nouveau Mod dans bridge Training : Sur des maps bedwars 4s, cassé le lit
        // adverse le plus rapidement en bridgant »), on the last row too: a copy of each Bed Wars map of
        // four teams, the map chosen in the lobby
        registerBedRush(config);
        // Ghost Ranked (Abel's list of new modes, item 5: « les fantômes de Trackmania »), on the last
        // row: a ranked race alone against the ghost of a player of about one's ELO; the courses of the
        // plugin, swapped in a zone as the races need them; the ghosts in ghosts.yml
        ghosts.settings(ghostSettings(config));
        GhostRace.Zones ghostZones = new GhostRace.Zones();
        register(GhostRace.MODE_ID, (h, m, a, t) -> new GhostRace(h, m, a, t, ghosts, ghostZones), slots, GhostCourse.SPACING,
                false);
        // Ascent (the advanced list of modes, item 9: « roguelite, solo ou duo » ; Abel: « Finis tout ce
        // que tu as commencé »), on the last row too: the RagoSpire, built by the plugin in each zone; its
        // duo by the same host, in its zones
        Ascent.Settings ascent = ascent(config);
        PracticeHost ascentHost = register(AscentRun.SOLO, (h, m, a, t) -> new Ascent(h, m, a, t, ascent), slots, spacing, false);
        alsoSize(ascentHost, AscentRun.DUO);
        getCommand("ascent").setExecutor(new AscentCommand(this));
    }

    /** ghost-ranked: the search of a ghost, the rating of the ghosts, the server's ghost; the defaults when they are wrong. */
    private GhostStore.Settings ghostSettings(FileConfiguration config) {
        GhostStore.Settings defaults = GhostStore.DEFAULTS;
        String section = GhostRace.MODE_ID;
        List<Integer> widths = config.getIntegerList(section + ".ecarts-elo");
        int[] windows = new int[widths.size()];
        for (int i = 0; i < windows.length; i++) {
            windows[i] = widths.get(i);
        }
        if (!config.isList(section + ".ecarts-elo")) {
            windows = defaults.windows;
        }
        int recent = config.getInt(section + ".recents", defaults.recent);
        int perCourse = config.getInt(section + ".fantomes-par-parcours", defaults.perCourse);
        double k = config.getDouble(section + ".k-fantome", defaults.k);
        int grace = config.getInt(section + ".apres-le-fantome-secondes", defaults.graceSeconds);
        double slowest = config.getDouble(section + ".fantome-du-serveur.vitesse-min", defaults.slowest);
        double fastest = config.getDouble(section + ".fantome-du-serveur.vitesse-max", defaults.fastest);
        String problem = GhostStore.Settings.check(windows, recent, perCourse, k, grace, slowest, fastest);
        if (problem != null) {
            getLogger().warning(section + " in config.yml: " + problem + ". Ghost Ranked plays with its default settings.");
            return defaults;
        }
        return new GhostStore.Settings(windows, recent, perCourse, k, grace, slowest, fastest);
    }

    /** battle-rush: the points and the seconds of the blocks; the defaults when they are wrong. */
    private BattleRush.Settings battleRush(FileConfiguration config) {
        BattleRush.Settings defaults = BattleRush.DEFAULTS;
        int points = config.getInt("battle-rush.points-pour-gagner", defaults.points);
        int first = config.getInt("battle-rush.blocs-secondes", defaults.firstSeconds);
        int less = config.getInt("battle-rush.blocs-moins-par-point", defaults.lessPerPoint);
        int least = config.getInt("battle-rush.blocs-minimum", defaults.leastSeconds);
        String problem = BattleRush.Settings.check(points, first, less, least);
        if (problem != null) {
            getLogger().warning("battle-rush in config.yml: " + problem + ". Battle Rush+ plays with its default settings.");
            return defaults;
        }
        return new BattleRush.Settings(points, first, less, least);
    }

    /** mlg-rush: the points and the height limits; the defaults when they are wrong. */
    private MlgRush.Settings mlgRush(FileConfiguration config) {
        MlgRush.Settings defaults = MlgRush.DEFAULTS;
        int points = config.getInt("mlg-rush.points-pour-gagner", defaults.points);
        int first = config.getInt("mlg-rush.hauteur-depart", defaults.firstHeight);
        int least = config.getInt("mlg-rush.hauteur-minimum", defaults.leastHeight);
        String problem = MlgRush.Settings.check(points, first, least);
        if (problem != null) {
            getLogger().warning("mlg-rush in config.yml: " + problem + ". MLG Rush+ plays with its default settings.");
            return defaults;
        }
        return new MlgRush.Settings(points, first, least);
    }

    /** pillar-race: the points and the height limit; the defaults when they are wrong. */
    private PillarRace.Settings pillarRace(FileConfiguration config) {
        PillarRace.Settings defaults = PillarRace.DEFAULTS;
        int points = config.getInt("pillar-race.points-pour-gagner", defaults.points);
        int height = config.getInt("pillar-race.hauteur", defaults.height);
        String problem = PillarRace.Settings.check(points, height);
        if (problem != null) {
            getLogger().warning("pillar-race in config.yml: " + problem + ". Pillar Race plays with its default settings.");
            return defaults;
        }
        return new PillarRace.Settings(points, height);
    }

    /** ascent: the lives of a climb and the seconds to choose a boon; the defaults when they are wrong. */
    private Ascent.Settings ascent(FileConfiguration config) {
        Ascent.Settings defaults = Ascent.DEFAULTS;
        int lives = config.getInt("ascent.vies", defaults.lives);
        int choose = config.getInt("ascent.secondes-choix", defaults.chooseSeconds);
        String problem = Ascent.Settings.check(lives, choose);
        if (problem != null) {
            getLogger().warning("ascent in config.yml: " + problem + ". Ascent plays with its default settings.");
            return defaults;
        }
        return new Ascent.Settings(lives, choose);
    }

    /** block-fight-1v2: the target of the one alone and the rounds in turn (checked by {@link #checkModes}). */
    private static BlockFightTurns.Settings blockFightLone(FileConfiguration config) {
        return new BlockFightTurns.Settings(config.getInt("block-fight-1v2.objectif-seul", 50),
                new LoneRotation.Settings(config.getInt("block-fight-1v2.manches", 3), config.getInt("block-fight-1v2.points-seul", 2),
                        config.getInt("block-fight-1v2.points-duo", 1)));
    }

    /**
     * Another size of a mode, played by the host of the mode (in its zones, on its maps): its game
     * reads the size from the mode it is given (FireballKnockback#sidesOf).
     */
    private void alsoSize(MatchHost host, String sizeId) {
        if (host == null) {
            return;
        }
        if (lobby.registerHost(this, sizeId, host)) {
            sizeTwins.add(sizeId);
        } else {
            getLogger().warning("The lobby has no mode \"" + sizeId + "\" in its config.yml: it stays closed.");
        }
    }

    /** The settings of Red Rover (red-rover); the defaults when they are wrong. */
    private RedRoverRotation.Settings redRover(FileConfiguration config) {
        String variant = config.getString("red-rover.variante", "points");
        String stays = config.getString("red-rover.reste", "gagnant");
        int target = config.getInt("red-rover.points-pour-gagner", 3);
        int seconds = config.getInt("red-rover.secondes-par-1v1", 90);
        String problem = RedRoverRotation.Settings.check(variant, stays, target, seconds);
        if (problem != null) {
            getLogger().warning("red-rover in config.yml: " + problem + ". Red Rover plays with its default settings.");
            return RedRoverRotation.Settings.DEFAULTS;
        }
        return RedRoverRotation.Settings.of(variant, stays, target, seconds);
    }

    /** The settings of the Fireball Fight of FUN PRACTICE (fireball-knockback); the defaults when they are wrong. */
    private FireballKnockback.Settings fireballKnockback(FileConfiguration config) {
        int radius = config.getInt("fireball-knockback.rayon", 20);
        double across = config.getDouble("fireball-knockback.recul-horizontal", 1.5);
        double up = config.getDouble("fireball-knockback.recul-vertical", 1.2);
        int fireballs = config.getInt("fireball-knockback.fireballs", 0);
        int gust = config.getInt("fireball-knockback.souffle-secondes", 3);
        int blocks = config.getInt("fireball-knockback.blocs-secondes", 3);
        int points = config.getInt("fireball-knockback.points-pour-gagner", 1);
        String problem = FireballKnockback.Settings.check(radius, across, up, fireballs, gust, blocks);
        if (problem == null && (points < 1 || points > 10)) {
            problem = "points-pour-gagner must be from 1 to 10";
        }
        if (problem != null) {
            getLogger().warning("fireball-knockback in config.yml: " + problem + ". The Fireball Fight of FUN PRACTICE plays with"
                    + " its default settings.");
            return new FireballKnockback.Settings(20, 1.5, 1.2, 0, 3, 3);
        }
        return new FireballKnockback.Settings(radius, across, up, fireballs, gust, blocks);
    }

    /** The settings of the Snowball Spleef (snowball-spleef); the defaults when they are wrong. */
    private SnowballSpleef.Settings snowballSpleef(FileConfiguration config) {
        int radius = config.getInt("snowball-spleef.rayon", 18);
        int floors = config.getInt("snowball-spleef.etages", 2);
        int gap = config.getInt("snowball-spleef.ecart-etages", 9);
        int snowballs = config.getInt("snowball-spleef.boules-par-bloc", 1);
        int points = config.getInt("snowball-spleef.points-pour-gagner", 1);
        int narrowRadius = config.getInt("snowball-spleef.etage-etroit-rayon", 0);
        int narrowGap = config.getInt("snowball-spleef.etage-etroit-ecart", 5);
        String problem = SnowballSpleef.Settings.check(radius, floors, gap, snowballs, narrowRadius, narrowGap);
        if (problem == null && (points < 1 || points > 10)) {
            problem = "points-pour-gagner must be from 1 to 10";
        }
        if (problem != null) {
            getLogger().warning("snowball-spleef in config.yml: " + problem + ". The Snowball Spleef plays with its default settings.");
            return new SnowballSpleef.Settings(18, 2, 9, 1, 9, 5);
        }
        return new SnowballSpleef.Settings(radius, floors, gap, snowballs, narrowRadius, narrowGap);
    }

    /**
     * The place of the bow training and the bow duel (bow-training in config.yml): a part of a Bed
     * Wars map, the player's start and the bridges of the bots. With a mistake in the section, or
     * without the world, the plugin's own platforms at the same places.
     */
    private BowTraining.Course bowCourse(FileConfiguration config, int spacing) {
        ConfigurationSection section = config.getConfigurationSection("bow-training");
        String problem = section == null ? "the section is missing" : checkBow(section, spacing);
        if (problem != null) {
            getLogger().warning("bow-training in config.yml: " + problem + ". The bow training plays on the plugin's own platforms.");
            return BowTraining.plainCourse();
        }
        int[] origin = numbers(section.getList("centre"), 3);
        List<?> start = section.getList("joueur");
        double[] player = new double[4];
        for (int k = 0; k < 4; k++) {
            player[k] = number(start.get(k)) - (k < 3 ? origin[k] : 0);
        }
        List<?> bridges = section.getList("ponts");
        int[][] lines = new int[bridges.size()][];
        for (int i = 0; i < lines.length; i++) {
            int[] line = numbers(bridges.get(i), 4);
            lines[i] = new int[] {line[0] - origin[0], line[1] - origin[2], line[2] - origin[0], line[3] - origin[2]};
        }
        BowTraining.Course plain = new BowTraining.Course(null, player, section.getInt("pont-y") - origin[1], lines);
        MapCopy copy = MapCopy.read(section.getString("monde", ""), numbers(section.getList("zone"), 6), origin, getLogger(),
                "the bow training");
        return copy == null ? plain : new BowTraining.Course(copy, player, plain.bridgeY, lines);
    }

    /**
     * The place of Hypixel Bow Practice (bow-practice in config.yml): the owner's map BowPractice
     * copied once, and its levels, each the player's start and the bridge of the zombie. With a
     * mistake in the section, or without the world, the plugin's own levels on plain blocks.
     */
    private BowPractice.Course bowPracticeCourse(FileConfiguration config, int spacing) {
        ConfigurationSection section = config.getConfigurationSection("bow-practice");
        String problem = section == null ? "the section is missing" : checkBowPractice(section, spacing);
        if (problem != null) {
            getLogger().warning("bow-practice in config.yml: " + problem + ". Hypixel Bow Practice plays on the plugin's own levels.");
            return BowPractice.plainCourse();
        }
        int[] origin = numbers(section.getList("centre"), 3);
        List<double[]> players = new ArrayList<>();
        List<int[]> bridges = new ArrayList<>();
        for (Map<?, ?> level : section.getMapList("niveaux")) {
            List<?> start = (List<?>) level.get("joueur");
            double[] player = new double[5];
            for (int k = 0; k < 5; k++) {
                player[k] = number(start.get(k));
            }
            players.add(player);
            bridges.add(numbers(level.get("pont"), 5));
        }
        MapCopy copy = MapCopy.read(section.getString("monde", ""), numbers(section.getList("zone"), 6), origin, getLogger(),
                "Hypixel Bow Practice");
        double push = section.getDouble("recul", BowPractice.PUSH);
        return copy == null ? BowPractice.plainCourse() : new BowPractice.Course(copy, BowPractice.levels(players, bridges, origin), push);
    }

    /** What is wrong with the bow-practice section, or null. */
    static String checkBowPractice(ConfigurationSection section, int spacing) {
        String world = section.getString("monde", "");
        Map<String, Object> zoneMap = new HashMap<>();
        zoneMap.put("monde", world.trim().isEmpty() ? "-" : world);
        zoneMap.put("centre", section.getList("centre"));
        zoneMap.put("zone", section.getList("zone"));
        String zoneProblem = checkZoneMap(zoneMap, spacing);
        if (zoneProblem != null) {
            return zoneProblem;
        }
        List<Map<?, ?>> levels = section.getMapList("niveaux");
        if (levels.isEmpty() || levels.size() > 9) {
            return "niveaux: one to nine levels";
        }
        double push = section.getDouble("recul", BowPractice.PUSH);
        if (push < 0.5 || push > 4.0) {
            return "recul: from 0.5 to 4";
        }
        for (Map<?, ?> level : levels) {
            if (!numbersOf(level.get("joueur") instanceof List ? (List<?>) level.get("joueur") : null, 5)) {
                return "niveaux: joueur, x, y, z, yaw, pitch of the player's start";
            }
            int[] bridge = numbers(level.get("pont"), 5);
            if (bridge == null || bridge[0] == bridge[3] && bridge[2] == bridge[4]) {
                return "niveaux: pont, x, y, z of the first block of the bridge (the zombie's start) then x, z of its last";
            }
        }
        return null;
    }

    /**
     * The island of the block clutch (clutch in config.yml): the owner's island copied once, and
     * where the player stands. With a mistake in the section, or without the world, the plugin's
     * own island.
     */
    private ClutchTraining.Island clutchIsland(FileConfiguration config) {
        ConfigurationSection section = config.getConfigurationSection("clutch");
        String problem = section == null ? "the section is missing" : checkClutch(section);
        if (problem != null) {
            getLogger().warning("clutch in config.yml: " + problem + ". The block clutch plays on the plugin's own island.");
            return ClutchTraining.plainIsland();
        }
        int[] origin = numbers(section.getList("centre"), 3);
        List<?> start = section.getList("joueur");
        double[] player = new double[4];
        for (int k = 0; k < 4; k++) {
            player[k] = number(start.get(k)) - (k < 3 ? origin[k] : 0);
        }
        MapCopy copy = MapCopy.read(section.getString("monde", ""), numbers(section.getList("zone"), 6), origin, getLogger(),
                "the block clutch");
        return copy == null ? ClutchTraining.plainIsland() : new ClutchTraining.Island(copy, player);
    }

    /**
     * What is wrong with the clutch section, or null. The islands stand ClutchTraining.SPACING
     * apart, so the zone fits in that.
     */
    static String checkClutch(ConfigurationSection section) {
        String world = section.getString("monde", "");
        Map<String, Object> zoneMap = new HashMap<>();
        zoneMap.put("monde", world.trim().isEmpty() ? "-" : world);
        zoneMap.put("centre", section.getList("centre"));
        zoneMap.put("zone", section.getList("zone"));
        String zoneProblem = checkZoneMap(zoneMap, ClutchTraining.SPACING);
        if (zoneProblem != null) {
            return zoneProblem;
        }
        if (!numbersOf(section.getList("joueur"), 4)) {
            return "joueur: x, y, z, yaw of where the player stands";
        }
        int[] zone = numbers(section.getList("zone"), 6);
        List<?> start = section.getList("joueur");
        for (int i = 0; i < 3; i++) {
            double at = number(start.get(i));
            if (at < Math.min(zone[i], zone[i + 3]) || at > Math.max(zone[i], zone[i + 3]) + 1) {
                return "joueur: in the zone";
            }
        }
        return null;
    }

    /** What is wrong with the bow-training section, or null. */
    static String checkBow(ConfigurationSection section, int spacing) {
        String world = section.getString("monde", "");
        Map<String, Object> zoneMap = new HashMap<>();
        zoneMap.put("monde", world.trim().isEmpty() ? "-" : world);
        zoneMap.put("centre", section.getList("centre"));
        zoneMap.put("zone", section.getList("zone"));
        String zoneProblem = checkZoneMap(zoneMap, spacing);
        if (zoneProblem != null) {
            return zoneProblem;
        }
        if (!numbersOf(section.getList("joueur"), 4)) {
            return "joueur: x, y, z, yaw of the player's start";
        }
        if (!section.isInt("pont-y")) {
            return "pont-y: the height of the blocks of the bridges";
        }
        List<?> bridges = section.getList("ponts");
        if (bridges == null || bridges.isEmpty() || bridges.size() > 3) {
            return "ponts: one to three bridges";
        }
        for (Object bridge : bridges) {
            int[] line = numbers(bridge, 4);
            if (line == null || line[0] == line[2] && line[1] == line[3]) {
                return "ponts: x, z of the first block of a bridge then of its last one, whole numbers";
            }
        }
        return null;
    }

    /** The place of the KB displace: the owner's map of the section kb-displace, or the plugin's own bridge. */
    private KbDisplace.Place kbDisplacePlace(FileConfiguration config, int spacing) {
        ConfigurationSection section = config.getConfigurationSection("kb-displace");
        if (section == null) {
            return KbDisplace.Place.PLAIN;
        }
        String problem = checkKbDisplace(section, spacing);
        if (problem != null) {
            getLogger().warning("kb-displace in config.yml: " + problem + ". The KB displace plays on the plugin's own bridge.");
            return KbDisplace.Place.PLAIN;
        }
        int[] origin = numbers(section.getList("centre"), 3);
        MapCopy copy = MapCopy.read(section.getString("monde", ""), numbers(section.getList("zone"), 6), origin, getLogger(),
                "the KB displace");
        if (copy == null) {
            return KbDisplace.Place.PLAIN;
        }
        return new KbDisplace.Place(copy, offsets(section.getList("attaquant"), origin), offsets(section.getList("defenseur"), origin));
    }

    /** x, y, z, yaw of the config, x, y, z made offsets from the origin. */
    private static double[] offsets(List<?> place, int[] origin) {
        double[] at = new double[4];
        for (int k = 0; k < 4; k++) {
            at[k] = number(place.get(k)) - (k < 3 ? origin[k] : 0);
        }
        return at;
    }

    /** What is wrong with the kb-displace section, or null. */
    static String checkKbDisplace(ConfigurationSection section, int spacing) {
        Map<String, Object> zoneMap = new HashMap<>();
        String world = section.getString("monde", "");
        zoneMap.put("monde", world.trim().isEmpty() ? "-" : world);
        zoneMap.put("centre", section.getList("centre"));
        zoneMap.put("zone", section.getList("zone"));
        String zoneProblem = checkZoneMap(zoneMap, spacing);
        if (zoneProblem != null) {
            return zoneProblem;
        }
        int[] zone = numbers(section.getList("zone"), 6);
        for (String key : new String[] {"attaquant", "defenseur"}) {
            if (!numbersOf(section.getList(key), 4)) {
                return key + ": x, y, z, yaw, as F3 gives them";
            }
            List<?> place = section.getList(key);
            for (int i = 0; i < 3; i++) {
                double v = number(place.get(i));
                if (v < Math.min(zone[i], zone[i + 3]) || v > Math.max(zone[i], zone[i + 3]) + 1) {
                    return key + ": in the zone";
                }
            }
        }
        List<?> a = section.getList("attaquant");
        List<?> d = section.getList("defenseur");
        double run = Math.hypot(number(a.get(0)) - number(d.get(0)), number(a.get(2)) - number(d.get(2)));
        if (run < 3 || run > 30) {
            return "attaquant: from 3 to 30 blocks from the defender, for the run";
        }
        return null;
    }

    /**
     * The course of the block extend (block-extend): the owner's map Double Block Ladder copied once
     * (without its command blocks, its redstone, nor the white wool and the ladders its own reset
     * clears), the start of the player, RagoBot's place, the floor of the pit and the level of
     * Knockback of RagoBot's hit at each of the five levels (niveaux-knockback, optional). With a mistake in
     * the section, the plugin's own blocks; without the world, the places of the section on plain
     * blocks.
     */
    private BlockExtendTraining.Course blockExtendCourse(FileConfiguration config, int spacing) {
        ConfigurationSection section = config.getConfigurationSection("block-extend");
        String problem = section == null ? "the section is missing" : checkBlockExtend(section, spacing);
        if (problem != null) {
            getLogger().warning("block-extend in config.yml: " + problem + ". The block extend plays on the plugin's own blocks.");
            return BlockExtendTraining.plainCourse();
        }
        int[] origin = numbers(section.getList("centre"), 3);
        List<?> start = section.getList("joueur");
        double[] at = new double[5];
        for (int k = 0; k < 5; k++) {
            at[k] = number(start.get(k)) - (k < 3 ? origin[k] : 0);
        }
        double[] bot = offsets(section.getList("bot"), origin);
        int floor = section.getInt("sol") - origin[1];
        MapCopy copy = MapCopy.read(section.getString("monde", ""), numbers(section.getList("zone"), 6), origin, getLogger(),
                "the block extend");
        if (copy != null) {
            copy = copy.without(BlockExtendTraining.leftovers(copy));
        }
        int[] knockbacks = BlockExtendTraining.KNOCKBACKS.clone();
        List<?> levels = section.getList("niveaux-knockback");
        if (levels != null) {
            for (int k = 0; k < knockbacks.length; k++) {
                knockbacks[k] = (int) number(levels.get(k));
            }
        }
        return new BlockExtendTraining.Course(copy, at, bot, floor, knockbacks);
    }

    /** What is wrong with the block-extend section, or null. */
    static String checkBlockExtend(ConfigurationSection section, int spacing) {
        String world = section.getString("monde", "");
        Map<String, Object> zoneMap = new HashMap<>();
        zoneMap.put("monde", world.trim().isEmpty() ? "-" : world);
        zoneMap.put("centre", section.getList("centre"));
        zoneMap.put("zone", section.getList("zone"));
        String zoneProblem = checkZoneMap(zoneMap, spacing);
        if (zoneProblem != null) {
            return zoneProblem;
        }
        int[] zone = numbers(section.getList("zone"), 6);
        if (!numbersOf(section.getList("joueur"), 5)) {
            return "joueur: x, y, z, yaw, pitch, as F3 gives them";
        }
        if (!numbersOf(section.getList("bot"), 4)) {
            return "bot: x, y, z, yaw of RagoBot, as F3 gives them";
        }
        for (String key : new String[] {"joueur", "bot"}) {
            List<?> place = section.getList(key);
            for (int i = 0; i < 3; i++) {
                double v = number(place.get(i));
                if (v < Math.min(zone[i], zone[i + 3]) || v > Math.max(zone[i], zone[i + 3]) + 1) {
                    return key + ": in the zone";
                }
            }
        }
        List<?> a = section.getList("joueur");
        List<?> b = section.getList("bot");
        double apart = Math.hypot(number(a.get(0)) - number(b.get(0)), number(a.get(2)) - number(b.get(2)));
        if (apart < 1 || apart > 3) {
            return "bot: from 1 to 3 blocks from the player, at hand";
        }
        if (!(section.get("sol") instanceof Integer)) {
            return "sol: the height of the floor of the pit, a whole number";
        }
        int floor = section.getInt("sol");
        if (floor < Math.min(zone[1], zone[4]) || floor >= number(a.get(1)) - 2) {
            return "sol: in the zone, under the start";
        }
        if (section.contains("niveaux-knockback")) {
            List<?> levels = section.getList("niveaux-knockback");
            int count = BlockExtendTraining.variants().length;
            if (levels == null || levels.size() != count) {
                return "niveaux-knockback: " + count + " levels of Knockback, one a level";
            }
            for (Object level : levels) {
                if (!(level instanceof Integer) || (Integer) level < 0 || (Integer) level > 10) {
                    return "niveaux-knockback: whole levels of Knockback, from 0 to 10";
                }
            }
        }
        return null;
    }

    /** True if the value is a list of this many numbers. */
    private static boolean numbersOf(Object value, int size) {
        if (!(value instanceof List) || ((List<?>) value).size() != size) {
            return false;
        }
        for (Object each : (List<?>) value) {
            if (!(each instanceof Number)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The island of the block in training: the owner's map (block-in.monde) copied without its
     * command blocks, the bed and its defense left out (each attempt puts them back); without that
     * world, the plugin's plain island. The starts are the map's, from the foot of the bed.
     */
    private BlockInTraining.Island blockInIsland(FileConfiguration config) {
        List<Integer> bed = config.getIntegerList("block-in.lit");
        List<Integer> head = config.getIntegerList("block-in.tete");
        List<Integer> zone = config.getIntegerList("block-in.zone");
        List<?> starts = config.getList("block-in.departs");
        String problem = checkBlockIn(bed, head, zone, starts);
        if (problem != null) {
            getLogger().warning("block-in in config.yml: " + problem + ". The block in training plays on the plugin's own island.");
            return new BlockInTraining.Island(null, -1, 0, new double[][] {{4.5, 11, 4.5, 135, 60}, {4.5, 11, -3.5, 45, 60}});
        }
        int hx = head.get(0) - bed.get(0);
        int hz = head.get(2) - bed.get(2);
        int[] origin = {bed.get(0), bed.get(1) - BlockInTraining.BED_Y, bed.get(2)};
        double[][] places = new double[starts.size()][];
        for (int i = 0; i < places.length; i++) {
            List<?> start = (List<?>) starts.get(i);
            places[i] = new double[] {number(start.get(0)) - origin[0] + 0.5, number(start.get(1)) - origin[1],
                number(start.get(2)) - origin[2] + 0.5, number(start.get(3)), number(start.get(4))};
        }
        int[] box = new int[6];
        for (int i = 0; i < 6; i++) {
            box[i] = zone.get(i);
        }
        MapCopy copy = MapCopy.read(config.getString("block-in.monde", ""), box, origin, getLogger(),
                "the block in training");
        if (copy != null) {
            copy = copy.without(BlockInTraining.defensePlaces(hx, hz));
        }
        return new BlockInTraining.Island(copy, hx, hz, places, blockInRbw(config));
    }

    /**
     * The RBW level of the block in (block-in.rbw, the owner's ask of 27/11): his map Block In
     * Practice RBW, its bed and the defense around it read from the map, the rest copied once beside
     * the island. Without the section or its world: null, the RBW level plays on the island.
     */
    private BlockInTraining.Rbw blockInRbw(FileConfiguration config) {
        List<Integer> bed = config.getIntegerList("block-in.rbw.lit");
        List<Integer> head = config.getIntegerList("block-in.rbw.tete");
        List<Integer> zone = config.getIntegerList("block-in.rbw.zone");
        String problem = checkBlockIn(bed, head, zone, Collections.singletonList(java.util.Arrays.asList(0, 0, 0, 0, 0)));
        if (problem != null) {
            getLogger().warning("block-in.rbw in config.yml: " + problem + ". The RBW level plays on the island.");
            return null;
        }
        int hx = head.get(0) - bed.get(0);
        int hz = head.get(2) - bed.get(2);
        int[] origin = {bed.get(0), bed.get(1) - BlockInTraining.BED_Y, bed.get(2)};
        int[] box = new int[6];
        for (int i = 0; i < 6; i++) {
            box[i] = zone.get(i);
        }
        MapCopy copy = MapCopy.read(config.getString("block-in.rbw.monde", ""), box, origin, getLogger(),
                "the RBW level of the block in");
        if (copy == null) {
            return null;
        }
        List<int[]> defense = BlockInTraining.defenseOf(copy, hx, hz);
        List<int[]> out = new ArrayList<>(defense);
        out.add(new int[] {0, BlockInTraining.BED_Y, 0});
        out.add(new int[] {hx, BlockInTraining.BED_Y, hz});
        // one layer of glass over the bed, the ring of the training: the map's own, lower, left out
        out.addAll(BlockInTraining.lowerGlass(copy));
        List<int[]> moved = new ArrayList<>();
        for (int[] block : defense) {
            moved.add(new int[] {block[0] + BlockInTraining.RBW_X, block[1], block[2], block[3], block[4]});
        }
        return new BlockInTraining.Rbw(copy.without(out).shifted(BlockInTraining.RBW_X, 0, 0), hx, hz, moved);
    }

    /** Of the sides of a map, this many are read at most to find the one with the most kinds of situation. */
    private static final int SIDES_READ = 3;

    /**
     * The parts of the Bed Wars maps where a training of the loop plays (Fireball Lab; the pearl
     * practice and the fireball practice before they left the menus): of each of these maps the
     * server has (its world in the folder of the worlds, with the bedwars.yml of the Bed Wars
     * plugin), the side of a team (its base, its diamond islands and the middle), the one with the
     * most kinds of situation of a few drawn at random, read once. What: the training, in the log.
     */
    private List<MapParts.Part> mapParts(List<String> maps, String what) {
        List<MapParts.Part> parts = new ArrayList<>();
        List<String> absent = new ArrayList<>();
        Random random = new Random();
        for (String name : maps) {
            File folder = new File(getServer().getWorldContainer(), name);
            File points = new File(folder, "bedwars.yml");
            if (!new File(folder, "level.dat").isFile() || !points.isFile()) {
                absent.add(name);
                continue;
            }
            List<MapParts.Anchors> sides = pearlAnchors(YamlConfiguration.loadConfiguration(points));
            if (sides.isEmpty()) {
                getLogger().warning(what + ": the bedwars.yml of \"" + name + "\" has no team with a"
                        + " spawn, a bed and a generator, the map is left out.");
                continue;
            }
            Collections.shuffle(sides, random);
            List<MapParts.Anchors> drawn = sides.subList(0, Math.min(SIDES_READ, sides.size()));
            List<int[][]> boxes = new ArrayList<>();
            for (MapParts.Anchors side : drawn) {
                boxes.add(MapParts.box(side));
            }
            List<MapCopy> copies = MapCopy.read(name, boxes, getLogger(), what);
            if (copies == null) {
                continue;
            }
            MapParts.Part part = null;
            for (int i = 0; i < drawn.size(); i++) {
                MapParts.Part each = MapParts.analyse(name, drawn.get(i), copies.get(i), boxes.get(i)[0], boxes.get(i)[1]);
                if (each != null && (part == null || MapParts.kindsOf(each) > MapParts.kindsOf(part))) {
                    part = each;
                }
            }
            if (part == null) {
                getLogger().warning(what + ": no situation found on \"" + name + "\" (no diamond island"
                        + " near a base, or gaps too long), the map is left out.");
                continue;
            }
            StringBuilder found = new StringBuilder();
            for (MapParts.Kind kind : MapParts.Kind.values()) {
                found.append(found.length() == 0 ? "" : ", ").append(part.of(kind).size()).append(' ')
                        .append(kind.name().toLowerCase(java.util.Locale.ROOT));
            }
            getLogger().info(what + " on \"" + name + "\", the side of " + part.team + ": " + found
                    + " (" + part.copy.size() + " blocks).");
            parts.add(part);
        }
        if (!absent.isEmpty()) {
            getLogger().info(what + ": no world with its bedwars.yml in the folder of the worlds for "
                    + absent + ", these maps are left out.");
        }
        if (parts.isEmpty()) {
            getLogger().info(what + " plays on the plugin's own islands: none of its maps is here.");
        }
        return parts;
    }

    /** The colours of the teams of the Bed Wars plugin, and the data of their wool. */
    private static final String[] COLOURS = {"red", "blue", "green", "yellow", "aqua", "white", "pink", "gray"};
    private static final int[] WOOL = {14, 11, 5, 4, 9, 0, 6, 7};

    /** The teams of a map's bedwars.yml with a spawn, a bed and a generator, with the diamonds and the emeralds. */
    static List<MapParts.Anchors> pearlAnchors(ConfigurationSection yaml) {
        List<double[]> diamonds = points(yaml.getMapList("diamants"));
        List<double[]> emeralds = points(yaml.getMapList("emeraudes"));
        List<MapParts.Anchors> sides = new ArrayList<>();
        ConfigurationSection teams = yaml.getConfigurationSection("equipes");
        if (teams == null) {
            return sides;
        }
        for (String colour : teams.getKeys(false)) {
            double[] spawn = point(teams.getConfigurationSection(colour + ".spawn"));
            double[] bed = point(teams.getConfigurationSection(colour + ".lit"));
            double[] generator = point(teams.getConfigurationSection(colour + ".generateur"));
            if (spawn == null || bed == null || generator == null) {
                continue;
            }
            int wool = 0;
            for (int i = 0; i < COLOURS.length; i++) {
                if (COLOURS[i].equals(colour)) {
                    wool = WOOL[i];
                }
            }
            sides.add(new MapParts.Anchors(colour, wool, spawn, bed, generator, diamonds, emeralds));
        }
        return sides;
    }

    private static double[] point(ConfigurationSection section) {
        if (section == null || !section.isSet("x") || !section.isSet("y") || !section.isSet("z")) {
            return null;
        }
        return new double[] {section.getDouble("x"), section.getDouble("y"), section.getDouble("z")};
    }

    private static List<double[]> points(List<Map<?, ?>> list) {
        List<double[]> points = new ArrayList<>();
        for (Map<?, ?> entry : list) {
            Object x = entry.get("x");
            Object y = entry.get("y");
            Object z = entry.get("z");
            if (x instanceof Number && y instanceof Number && z instanceof Number) {
                points.add(new double[] {((Number) x).doubleValue(), ((Number) y).doubleValue(), ((Number) z).doubleValue()});
            }
        }
        return points;
    }

    /**
     * The maps of a list of config.yml (monde, centre, zone each) the server has, each read once:
     * the middle of the top of its platform lands on the centre of the zones.
     */
    private List<MapZones.ZoneMap> zoneMaps(FileConfiguration config, String path, int spacing, String what) {
        List<MapZones.ZoneMap> maps = new ArrayList<>();
        for (Map<?, ?> entry : config.getMapList(path)) {
            String problem = checkZoneMap(entry, spacing);
            if (problem != null) {
                getLogger().warning(path + " in config.yml: " + problem + ". The map is left out.");
                continue;
            }
            String name = String.valueOf(entry.get("monde"));
            List<?> centre = (List<?>) entry.get("centre");
            List<?> zone = (List<?>) entry.get("zone");
            int[] origin = new int[3];
            int[] box = new int[6];
            for (int i = 0; i < 3; i++) {
                origin[i] = (int) number(centre.get(i));
            }
            for (int i = 0; i < 6; i++) {
                box[i] = (int) number(zone.get(i));
            }
            List<?> departs = entry.get("departs") instanceof List ? (List<?>) entry.get("departs") : new ArrayList<>();
            double[][] starts = new double[departs.size()][];
            for (int i = 0; i < starts.length; i++) {
                List<?> start = (List<?>) departs.get(i);
                starts[i] = new double[] {number(start.get(0)) - origin[0] + 0.5, number(start.get(1)) - origin[1],
                    number(start.get(2)) - origin[2] + 0.5, number(start.get(3))};
            }
            MapCopy copy = MapCopy.read(name, box, origin, getLogger(), what);
            List<?> addedBeds = entry.get("lits") instanceof List ? (List<?>) entry.get("lits") : new ArrayList<>();
            if (copy != null && !addedBeds.isEmpty()) {
                List<int[]> beds = new ArrayList<>();
                for (Object bed : addedBeds) {
                    int[] at = numbers(bed, 5);
                    beds.add(new int[] {at[0] - origin[0], at[1] - origin[1], at[2] - origin[2], at[3] - origin[0], at[4] - origin[2]});
                }
                copy = copy.withBeds(beds);
            }
            if (copy != null) {
                maps.add(new MapZones.ZoneMap(name, copy, starts));
            }
        }
        return maps;
    }

    /**
     * What is wrong with a map of a list (monde, centre, zone), or null. The zone holds the centre
     * and stays in its zone of the arena world: less than half the spacing from the centre.
     */
    static String checkZoneMap(Map<?, ?> entry, int spacing) {
        Object world = entry.get("monde");
        if (world == null || String.valueOf(world).trim().isEmpty()) {
            return "monde: the name of the world";
        }
        int[] centre = numbers(entry.get("centre"), 3);
        if (centre == null) {
            return "centre: x, y, z of the block in the middle of the top of the platform";
        }
        int[] zone = numbers(entry.get("zone"), 6);
        if (zone == null) {
            return "zone: the two corners of the box copied, x, y, z each";
        }
        for (int i = 0; i < 3; i++) {
            if (centre[i] < Math.min(zone[i], zone[i + 3]) || centre[i] > Math.max(zone[i], zone[i + 3])) {
                return "zone: the box holds the centre";
            }
        }
        int half = spacing / 2 - 1;
        for (int i : new int[] {0, 2}) {
            if (Math.abs(zone[i] - centre[i]) > half || Math.abs(zone[i + 3] - centre[i]) > half) {
                return "zone: at most " + half + " blocks from the centre on x and z (espacement / 2)";
            }
        }
        Object departs = entry.get("departs");
        if (departs != null) {
            if (!(departs instanceof List)) {
                return "departs: a list of starts, x, y, z, yaw each";
            }
            for (Object start : (List<?>) departs) {
                int[] place = numbers(start, 4);
                if (place == null) {
                    return "departs: x, y, z, yaw for each start, whole numbers";
                }
                for (int i = 0; i < 3; i++) {
                    if (place[i] < Math.min(zone[i], zone[i + 3]) || place[i] > Math.max(zone[i], zone[i + 3])) {
                        return "departs: each start in the zone";
                    }
                }
            }
        }
        Object beds = entry.get("lits");
        if (beds != null) {
            if (!(beds instanceof List)) {
                return "lits: a list of beds, x, y, z of the foot and x, z of the head each";
            }
            for (Object bed : (List<?>) beds) {
                int[] at = numbers(bed, 5);
                if (at == null || Math.abs(at[3] - at[0]) + Math.abs(at[4] - at[2]) != 1) {
                    return "lits: x, y, z of the foot and x, z of the head (next to it) for each bed";
                }
                int[][] cells = {{at[0], at[1], at[2]}, {at[3], at[1], at[4]}};
                for (int[] cell : cells) {
                    for (int i = 0; i < 3; i++) {
                        if (cell[i] < Math.min(zone[i], zone[i + 3]) || cell[i] > Math.max(zone[i], zone[i + 3])) {
                            return "lits: each bed in the zone";
                        }
                    }
                }
            }
        }
        return null;
    }

    /** The whole numbers of a list of this size, or null. */
    static int[] numbers(Object value, int size) {
        if (!(value instanceof List) || ((List<?>) value).size() != size) {
            return null;
        }
        int[] numbers = new int[size];
        for (int i = 0; i < size; i++) {
            Object each = ((List<?>) value).get(i);
            if (!(each instanceof Number)) {
                return null;
            }
            numbers[i] = ((Number) each).intValue();
        }
        return numbers;
    }

    private static double number(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : Double.parseDouble(String.valueOf(value));
    }

    /** What is wrong with the block-in section, or null. */
    static String checkBlockIn(List<Integer> bed, List<Integer> head, List<Integer> zone, List<?> starts) {
        if (bed.size() != 3 || head.size() != 3) {
            return "lit and tete: x, y, z each";
        }
        if (!bed.get(1).equals(head.get(1)) || Math.abs(head.get(0) - bed.get(0)) + Math.abs(head.get(2) - bed.get(2)) != 1) {
            return "tete: the block next to lit, on the same level";
        }
        if (zone.size() != 6) {
            return "zone: the two corners of the island, x, y, z each";
        }
        if (starts == null || starts.isEmpty()) {
            return "departs: at least one start, x, y, z, yaw, pitch";
        }
        for (Object start : starts) {
            if (!(start instanceof List) || ((List<?>) start).size() != 5) {
                return "departs: x, y, z, yaw, pitch for each start";
            }
            for (Object value : (List<?>) start) {
                try {
                    number(value);
                } catch (NumberFormatException e) {
                    return "departs: \"" + value + "\" is not a number";
                }
            }
        }
        return null;
    }

    /**
     * The ranked twin of a duel (plan 3.7, the owner's choice of 22/11): the same game, maps and kit
     * as its mode of Solo, played by the same host on the same zones (its row is not shifted, nor
     * those of the modes after it), with its own queue, ELO and leaderboards in the lobby. Nothing
     * when the duel is closed or the lobby has no such mode.
     */
    private void alsoRanked(MatchHost host, String rankedId) {
        if (host == null) {
            return;
        }
        if (lobby.registerHost(this, rankedId, host)) {
            rankedTwins.add(rankedId);
        } else {
            getLogger().warning("The lobby has no mode \"" + rankedId + "\" in its config.yml: it stays closed.");
        }
    }

    /** The host of the mode, or null when the lobby does not have the mode. */
    /** A file set aside under this name (a reset), unless a copy is there already: kept as it was. */
    private void setAside(File file, File copy) {
        if (!file.isFile() || copy.exists()) {
            return;
        }
        try {
            java.nio.file.Files.move(file.toPath(), copy.toPath());
            getLogger().info(file.getName() + " starts again; the one before is " + copy.getName());
        } catch (java.io.IOException e) {
            getLogger().log(Level.WARNING, "Cannot set " + file + " aside: it stays", e);
        }
    }

    private PracticeHost register(String modeId, PracticeHost.Factory factory, int slots, int spacing, boolean open) {
        int row = FIRST_ROW_Z + ROW_SPACING * hosted.size();
        PracticeHost host = new PracticeHost(this, games, modeId, factory, new ArenaGrid(open ? 1 : slots, spacing), row, open);
        if (lobby.registerHost(this, modeId, host)) {
            hosted.add(modeId);
            return host;
        }
        // its row stays reserved, so that the other modes keep their zones
        hosted.add("(" + modeId + ")");
        getLogger().warning("The lobby has no mode \"" + modeId + "\" in its config.yml: it stays closed.");
        return null;
    }

    /**
     * The maps of the bridge fight (bridge-fight.cartes), without their barriers: a player knocked
     * off falls into the void, and no invisible wall stops the knockback. A map with no platform at
     * the height of its centre is left out.
     */
    private List<MapZones.ZoneMap> bridgeMaps(FileConfiguration config, int spacing) {
        List<MapZones.ZoneMap> kept = new ArrayList<>();
        for (MapZones.ZoneMap map : withoutBlocks(zoneMaps(config, "bridge-fight.cartes", spacing, "the bridge fight"),
                BridgeArena.BARRIER_ID)) {
            List<BridgeArena.Platform> platforms = BridgeArena.platformsOf(map.copy);
            if (platforms.isEmpty()) {
                getLogger().warning("bridge-fight.cartes in config.yml: \"" + map.name + "\" has no platform of wool or stained"
                        + " clay at the height of its centre. The map is left out.");
                continue;
            }
            getLogger().info("The bridge fight on \"" + map.name + "\": " + platforms.size() + " platforms, "
                    + BridgeArena.portalsOf(map.copy).size() + " portals.");
            kept.add(map);
        }
        return kept;
    }

    /** The maps without their blocks of this id (the gold that only marks the middle). */
    static List<MapZones.ZoneMap> withoutBlocks(List<MapZones.ZoneMap> maps, int id) {
        List<MapZones.ZoneMap> kept = new ArrayList<>();
        for (MapZones.ZoneMap map : maps) {
            kept.add(new MapZones.ZoneMap(map.name, map.copy.without(map.copy.find(id)), map.starts));
        }
        return kept;
    }

    /**
     * A timed bridge on real maps (section modeId of config.yml): a copy of a map for each player,
     * alone in a zone MapBridgeTraining.SPACING from the others. Without a map that works its row
     * stays reserved, so that the other modes keep their zones.
     */
    private void registerMapBridge(FileConfiguration config, String modeId, int slots) {
        int radius = Math.max(0, Math.min(10, config.getInt(modeId + ".rayon-arrivee", 2)));
        int below = Math.max(2, Math.min(40, config.getInt(modeId + ".chute", 6)));
        long limitMs = 1000L * Math.max(10, Math.min(600, config.getInt(modeId + ".limite-secondes", 60)));
        // fewer copies of a big map than games of the other modes (each copy built from the start)
        int copies = Math.max(1, Math.min(slots, config.getInt(modeId + ".arenes-max", slots)));
        Map<String, MapBridgeTraining.Course> courses = new HashMap<>();
        for (Map<?, ?> entry : config.getMapList(modeId + ".cartes")) {
            String problem = MapBridgeTraining.check(entry);
            if (problem != null) {
                getLogger().warning(modeId + ".cartes in config.yml: " + problem + ". The map is left out.");
                continue;
            }
            MapBridgeTraining.Course course = MapBridgeTraining.courseOf(entry, radius, below, limitMs);
            courses.put(course.map, course);
        }
        List<MapZones.ZoneMap> maps = new ArrayList<>();
        for (MapZones.ZoneMap map : zoneMaps(config, modeId + ".cartes", MapBridgeTraining.SPACING, "the timed bridge " + modeId)) {
            if (courses.containsKey(map.name)) {
                maps.add(map);
            }
        }
        if (maps.isEmpty()) {
            hosted.add("(" + modeId + ")");
            getLogger().warning(modeId + ": no map in config.yml (" + modeId + ".cartes), the mode stays closed.");
            return;
        }
        onMaps(register(modeId, (h, m, a, t) -> new MapBridgeTraining(h, m, a, t, courses), copies, MapBridgeTraining.SPACING,
                false), maps);
    }

    /**
     * Bed Rush (section bridge-chrono-bed-rush of config.yml): a copy of each map at least (more when
     * arenes-max says, up to four), each player alone in a zone BedRush.SPACING from the others, the
     * map chosen in the lobby. Without a map that works its row stays reserved, so that the other
     * modes keep their zones.
     */
    private void registerBedRush(FileConfiguration config) {
        // the row of the Bed Rush of 6/12 (a copy of each of its 18 maps, built in the world of the arenas on 7/12) stays
        // reserved: a copy holds no air, so a zone given another map would keep blocks of the old one. The Bed Rush of 8/12
        // (Abel: « Uniquement la map DreamGroove et aquarium ») takes the next row, new ground.
        hosted.add("(bed-rush-of-6-12)");
        String modeId = BedRush.MODE_ID;
        int below = Math.max(2, Math.min(40, config.getInt(modeId + ".chute", 6)));
        long limitMs = 1000L * Math.max(10, Math.min(600, config.getInt(modeId + ".limite-secondes", 120)));
        Map<String, BedRush.Course> courses = new HashMap<>();
        for (Map<?, ?> entry : config.getMapList(modeId + ".cartes")) {
            String problem = BedRush.check(entry);
            if (problem != null) {
                getLogger().warning(modeId + ".cartes in config.yml: " + problem + ". The map is left out.");
                continue;
            }
            BedRush.Course course = BedRush.courseOf(entry, below, limitMs);
            courses.put(course.area.map, course);
        }
        List<MapZones.ZoneMap> maps = new ArrayList<>();
        for (MapZones.ZoneMap map : zoneMaps(config, modeId + ".cartes", BedRush.SPACING, "Bed Rush")) {
            if (courses.containsKey(map.name)) {
                maps.add(map);
            }
        }
        if (maps.isEmpty()) {
            hosted.add("(" + modeId + ")");
            getLogger().warning(modeId + ": no map in config.yml (" + modeId + ".cartes), the mode stays closed.");
            return;
        }
        // zone n holds map n modulo their number: a copy of each map at least, each built from the start
        int copies = Math.max(maps.size(), Math.min(4 * maps.size(), config.getInt(modeId + ".arenes-max", maps.size())));
        PracticeHost host = register(modeId, (h, m, a, t) -> new BedRush(h, m, a, t, courses), copies, BedRush.SPACING, false);
        if (host != null) {
            host.offerMaps();
        }
        onMaps(host, maps);
    }

    /** The mode plays on these maps, if it is open and there are some. */
    private void onMaps(PracticeHost host, List<MapZones.ZoneMap> maps) {
        if (host != null) {
            MapZones zones = host.useMaps(maps);
            if (zones != null) {
                mapZones.add(zones);
            }
        }
    }

    /** The XP of the trainings, as the settings give it. */
    static PracticeXp.Rules xpRules(FileConfiguration config) {
        return new PracticeXp.Rules(config.getInt("xp-entrainement.par-minute", 1), config.getInt("xp-entrainement.essai", 1),
                config.getInt("xp-entrainement.reussite", 3), config.getInt("xp-entrainement.max-par-minute", 8));
    }

    PracticeXp xp() {
        return xp;
    }

    /** The settings of the events (section evenements); the defaults when they are wrong. */
    private Events.Settings eventSettings(FileConfiguration config) {
        ConfigurationSection section = config.getConfigurationSection("evenements");
        String problem = Events.Settings.check(section);
        if (problem != null) {
            getLogger().warning("config.yml: " + problem + ". The events use their default settings.");
            return Events.Settings.of(null);
        }
        return Events.Settings.of(section);
    }

    private DailyChallenge.Settings challengeSettings(FileConfiguration config) {
        ConfigurationSection section = config.getConfigurationSection("defi-du-jour");
        String problem = DailyChallenge.Settings.check(section);
        if (problem != null) {
            getLogger().warning("config.yml: " + problem + ". There is no challenge of the day.");
            return DailyChallenge.Settings.OFF;
        }
        return DailyChallenge.Settings.of(section);
    }

    /** The challenge of the day, or null while the plugin is off. */
    Challenges challenges() {
        return challenges;
    }

    /** The events of /host, or null while the plugin is off. */
    Events events() {
        return events;
    }

    /** True if the lobby opened this mode (it has the mode in its config.yml). */
    boolean hosts(String modeId) {
        return hosted.contains(modeId);
    }

    /** Gives the lobby the XP waiting for every player. */
    void payXp() {
        if (xp == null) {
            return;
        }
        for (UUID player : xp.waiting()) {
            payXp(player);
        }
        xp.prune(System.currentTimeMillis());
    }

    /** Gives the lobby the XP waiting for this player (when they leave a training, an arena). */
    void payXp(UUID player) {
        if (xp == null || lobby == null) {
            return;
        }
        String modeId = xp.modeOf(player);
        int earned = xp.take(player);
        if (earned > 0 && modeId != null) {
            lobby.giveXp(modeId, player, earned, "practice");
        }
    }

    @Override
    public void onDisable() {
        payXp();
        for (MapZones zones : mapZones) {
            zones.stop();
        }
        mapZones.clear();
        if (sumo != null) {
            sumo.abortAll();
            sumo = null;
        }
        if (games != null) {
            games.abortAll();
            games = null;
        }
        if (courses != null) {
            // the drafts and the times of the last seconds: at once
            courses.saveNow();
        }
        if (ghosts != null) {
            // the ghosts and the ratings of the last races: at once
            ghosts.saveNow();
        }
        events = null;
        if (lobby != null) {
            lobby.setDailyChallenge(null, null);
            lobby.unregisterHosts(this);
        }
    }

    /** What is wrong with these settings, or null. */
    static String check(String world, int spacing, int slots, int radius, int points) {
        if (world == null || !world.matches("[A-Za-z0-9_-]{1,32}")) {
            return "monde-arenes: \"" + world + "\" is not a valid world name";
        }
        if (spacing < 100) {
            return "espacement: 100 blocks at least, so that two games do not see each other";
        }
        if (slots < 1 || slots > 64) {
            return "arenes-max: from 1 to 64";
        }
        if (radius < 4 || radius > 15) {
            return "sumo.rayon: from 4 to 15";
        }
        if (spacing < 2 * radius + 100) {
            return "espacement: too small for this radius";
        }
        if (points < 1 || points > 10) {
            return "sumo.points-pour-gagner: from 1 to 10";
        }
        return null;
    }

    /** What is wrong with the settings of the other modes, or null. */
    static String checkModes(FileConfiguration config) {
        String[][] ranges = {
            {"points-pour-gagner.boxing", "100", "10", "500"},
            {"points-pour-gagner.kb-displace", "3", "1", "10"},
            {"points-pour-gagner.block-fight", "100", "10", "500"},
            {"points-pour-gagner.block-edit", "5", "1", "20"},
            {"aim-trainer.xp-par-seconde", "1", "0", "10"},
            {"aim-trainer.touches-par-xp", "10", "1", "100"},
            {"bridge-fight.protection-1v1", "2", "0", "4"},
            {"xp-entrainement.par-minute", "1", "0", "20"},
            {"xp-entrainement.essai", "1", "0", "20"},
            {"xp-entrainement.reussite", "3", "0", "50"},
            {"xp-entrainement.max-par-minute", "8", "0", "100"},
            {"points-pour-gagner.bow", "10", "1", "50"},
            {"red-rover.points-par-1v1-block-placement", "10", "1", "500"},
            // read by RagoBedwars (Red Rover Top Bridge), checked here with the other Red Rover settings
            {"red-rover.points-par-1v1-top-bridge", "1", "1", "5"},
            {"red-rover.points-par-1v1-top-bed-fight", "1", "1", "5"},
            // Block Placement 1v2 (Abel, 29/11)
            {"block-fight-1v2.objectif-seul", "50", "10", "500"},
            {"block-fight-1v2.manches", "3", "1", String.valueOf(LoneRotation.MAX_ROUNDS)},
            {"block-fight-1v2.points-seul", "2", "0", String.valueOf(LoneRotation.MAX_POINTS)},
            {"block-fight-1v2.points-duo", "1", "0", String.valueOf(LoneRotation.MAX_POINTS)},
            {"block-fight-rotation-2v2.manches", "3", "1", String.valueOf(PairRotation.MAX_ROUNDS)},
            // Juggernaut (Abel, 29/11)
            {"juggernaut.objectif", "100", "10", "500"},
            {"juggernaut.minutes", "10", "1", "60"},
        };
        for (String[] range : ranges) {
            int value = config.getInt(range[0], Integer.parseInt(range[1]));
            if (value < Integer.parseInt(range[2]) || value > Integer.parseInt(range[3])) {
                return range[0] + ": from " + range[2] + " to " + range[3];
            }
        }
        return null;
    }

    LobbyService lobby() {
        return lobby;
    }

    Records records() {
        return records;
    }

    /** /records and the wall of the records, or null while the plugin starts. */
    RecordsMenu recordsMenu() {
        return recordsMenu;
    }

    TrainingPrefs prefs() {
        return prefs;
    }

    /** The running practice games, or null while the plugin is off. */
    PracticeGames games() {
        return games;
    }

    /** Those who watch a game (/spectate). */
    Spectators spectators() {
        return spectators;
    }

    /** What the players of the duels had at their end, or null while the plugin starts. */
    EndInventories endInventories() {
        return endInventories;
    }
}
