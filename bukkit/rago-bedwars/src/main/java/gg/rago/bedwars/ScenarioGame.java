package gg.rago.bedwars;

import gg.rago.game.BedDefense;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

/**
 * RBW Scenarios (the analysis of 5/12, game sense; Abel: « Code tout ce que tu m'as dis »): alone
 * against RagoBot on an island of Ranked Bed Wars, a situation of a real game at each try, a record
 * for each ({@link ScenarioRecords}): the time it took. The situations ({@link Situation}): Stop the
 * Rush (RagoBot comes over its bridge from mid to the player's bed: kill it before it breaks the
 * bed), Beat the Respawn (RagoBot was just killed at its base: break its bed before it comes back
 * and stops the player), Save Your Bed (the player is out on their bridge when RagoBot rushes: back,
 * and kill it before it breaks the bed). The bed of the situation has the defense of Ranked Bed Wars
 * ({@link BedDefense#RANKED}); the bridges are placed as by players (they can be broken). A try is
 * failed by a death, the bed lost or the time up (rbw-scenarios.secondes-max); RagoBot falling by
 * itself gives no result (the bridge cut under it by the player is a rush stopped). The next try comes 3 seconds later, the map as at the start. The book
 * chooses the situation and shows the records, the blaze rod starts the try again. No stats; the
 * practice is over when one of the two leaves. Main thread only.
 */
final class ScenarioGame extends BedwarsGame {

    /** The situations, in the order of the menu: a game starts on the first. */
    enum Situation {
        STOP_RUSH("stop-rush", "Stop the Rush", Material.STONE_SWORD, true, false,
                "RagoBot rushes your bed over its bridge.", "Kill it before it breaks your bed."),
        BEAT_RESPAWN("beat-respawn", "Beat the Respawn", Material.BED, false, false,
                "You just killed RagoBot at its base.", "Break its bed before it comes back."),
        SAVE_BED("save-bed", "Save Your Bed", Material.FEATHER, true, true,
                "You are out on your bridge when RagoBot rushes.", "Get back, kill it before it breaks your bed.");

        /** Its key in rbw-scenarios.yml. */
        final String id;
        final String label;
        final Material icon;
        /** True if RagoBot rushes the player's bed; false: the player breaks RagoBot's. */
        final boolean rush;
        /** True if the player starts out on their bridge. */
        final boolean away;
        final List<String> lines;

        Situation(String id, String label, Material icon, boolean rush, boolean away, String... lines) {
            this.id = id;
            this.label = label;
            this.icon = icon;
            this.rush = rush;
            this.away = away;
            this.lines = Collections.unmodifiableList(Arrays.asList(lines));
        }
    }

    /** How a try ended. */
    enum Outcome { DONE, FAILED, NO_RESULT }

    static final Material RESTART_ITEM = Material.BLAZE_ROD;
    static final Material MENU_ITEM = Material.BOOK;
    /** The slots of the two items in the hotbar at first (else the first free ones). */
    static final int RESTART_SLOT = 8;
    static final int MENU_SLOT = 7;
    /** The blaze rod starts the try again at most this often. */
    static final long RESTART_COOLDOWN_MILLIS = 1_000L;
    /** The countdown of a try, in seconds (the first one is the game's). */
    static final int TRY_COUNTDOWN = 3;
    /** From the end of a try to the next one, in ticks. */
    static final long BETWEEN_TICKS = 60L;
    /** The defense of the bed of the situation: Ranked Bed Wars'. */
    static final List<String[]> DEFENSE = BedDefense.RANKED;
    /** The wool of the player and of RagoBot at each try. */
    static final int PLAYER_WOOL = 32;
    static final int BOT_WOOL = 64;
    static final String BOT = ChatColor.AQUA + "RagoBot";
    /**
     * A block broken this close to RagoBot (the bridge under it), in blocks: its fall in the void
     * in the next {@link #CUT_CREDIT_MILLIS} is the player's, as a rush stopped in a game.
     */
    static final double CUT_REACH = 4.0;
    static final long CUT_CREDIT_MILLIS = 5_000L;

    private final BedwarsSettings.ScenarioRules scenario;
    private final ScenarioRecords records;
    /** The player's team (the first side of the match) and RagoBot's. */
    private final Team you;
    private final Team rival;
    private Situation situation = Situation.values()[0];
    /** Where the player and RagoBot start this try, {x, y, z, yaw}; null: on their spawn. */
    private double[] playerStart;
    private double[] botStart;
    private long startedAt;
    /** When RagoBot comes back (Beat the Respawn), while it waits. */
    private long botBackAt;
    private int tries;
    private int done;
    private Block digging;
    private int digLeft;
    private BukkitTask countdownTask;
    private int countdownLeftTry;
    private BukkitTask nextTask;
    private long lastRestart;
    /** The player's last hit or block, for the quests of the minutes of training. */
    private long lastAction;
    private int playedSeconds;
    /** A bridge that does not fit is said once in the log, not at each try. */
    private boolean bridgeWarned;
    /** When the player last broke a block close to RagoBot. */
    private long cutAt;
    /** False during the countdown of the game, before its first try: the two items wait. */
    private boolean begun;

    ScenarioGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        scenario = plugin.settings().scenarios();
        records = plugin.scenarioRecords();
        you = teams.get(0);
        rival = teams.get(1);
    }

    // --- A practice --------------------------------------------------------------------------------

    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    @Override
    boolean recorded() {
        return false;
    }

    @Override
    boolean countsDeaths() {
        return false;
    }

    @Override
    boolean recordsResult() {
        return false;
    }

    /** No event of a game (generators, the end of the beds): the tries come one after the other. */
    @Override
    void events() {
    }

    /** Over when the player or RagoBot is gone: everyone back to the lobby. */
    @Override
    void checkEnd() {
        if (phase != Phase.ENDED && present().size() < 2) {
            close();
        }
    }

    @Override
    int countdownSeconds() {
        return TRY_COUNTDOWN;
    }

    // --- The map of a try --------------------------------------------------------------------------

    /**
     * The map of the try: the bridges of the situation, in wool of their team, then the defense of
     * Ranked Bed Wars on the bed of the situation (the player's, RagoBot's in Beat the Respawn); all
     * placed as by players, gone with the rollback after the try.
     */
    @Override
    void setUp() {
        playerStart = null;
        botStart = null;
        World world = instance.world();
        Bridges.Solid solid = (x, y, z) -> world.getBlockAt(x, y, z).getType().isSolid();
        Set<Long> built = new HashSet<>();
        Bridges.Taken taken = (x, z) -> built.contains(column(x, z));
        if (situation.rush) {
            // RagoBot's bridge from mid to the player's bed: it stands on it vide-blocs from the island
            List<int[]> bridge = buildBridge(rival, rushRoute(you, rival), solid, taken, built);
            botStart = startOn(bridge, bridge.size() - scenario.botVoid, false);
            if (situation.away && you.points != null && you.points.spawn != null) {
                // the player's bridge to their diamond island (else to mid): out on it, facing home
                List<double[][]> routes = Bridges.routes(point(you.points.spawn), points(instance.map().diamonds()),
                        points(instance.map().emeralds()));
                List<int[]> own = routes.isEmpty() ? Collections.<int[]>emptyList()
                        : buildBridge(you, routes.get(0), solid, taken, built);
                playerStart = startOn(own, scenario.back - 1, true);
            }
        } else {
            // the player's bridge from mid to RagoBot's bed: at its end, by the island
            List<int[]> bridge = buildBridge(you, rushRoute(rival, you), solid, taken, built);
            playerStart = startOn(bridge, bridge.size() - 1, false);
        }
        Team defended = situation.rush ? you : rival;
        MapPoint bed = defended.bedPoint();
        if (bed != null) {
            Defense.build(instance, bed.blockIn(world), DEFENSE, defended.color.woolData());
        }
    }

    /**
     * The way an attacker rushes this team's bed: from mid (the emerald generator nearest its spawn)
     * to the bed; without an emerald generator, from the attacker's island (their bed, else their
     * spawn). Null without the bed.
     */
    private double[][] rushRoute(Team defended, Team attacker) {
        MapPoint bed = defended.points == null ? null : defended.points.bed;
        if (bed == null) {
            return null;
        }
        double[] to = {bed.x() + 0.5, bed.y(), bed.z() + 0.5};
        if (defended.points.spawn != null) {
            double[][] rush = Bridges.rush(point(defended.points.spawn), to, points(instance.map().emeralds()));
            if (rush != null) {
                return rush;
            }
        }
        MapPoint own = attacker.points == null ? null : attacker.points.bed;
        if (own != null) {
            return new double[][] {{own.x() + 0.5, own.y(), own.z() + 0.5}, to};
        }
        MapPoint spawn = attacker.points == null ? null : attacker.points.spawn;
        return spawn == null ? null : new double[][] {point(spawn), to};
    }

    /** A bridge of a team along this way, in wool of its colour, its columns added to those built; empty if none fits. */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to set a block with its data
    private List<int[]> buildBridge(Team team, double[][] route, Bridges.Solid solid, Bridges.Taken taken, Set<Long> built) {
        if (route == null) {
            return Collections.emptyList();
        }
        List<int[]> blocks = Bridges.plan(solid, route[0], route[1], taken);
        if (blocks.isEmpty()) {
            if (!bridgeWarned) {
                bridgeWarned = true;
                plugin.getLogger().warning("RBW Scenarios: no room for a bridge of the " + team.color.displayName() + " team on "
                        + instance.map().world() + " from " + route[0][0] + " " + route[0][2] + " to " + route[1][0] + " "
                        + route[1][2] + ": the try starts on the spawns");
            }
            return blocks;
        }
        World world = instance.world();
        for (int[] place : blocks) {
            built.add(column(place[0], place[2]));
            Block block = world.getBlockAt(place[0], place[1], place[2]);
            if (instance.isPlaced(block)) {
                continue;
            }
            instance.markPlaced(block);
            block.setTypeIdAndData(Material.WOOL.getId(), (byte) team.color.woolData(), false);
        }
        return blocks;
    }

    /**
     * Where one stands on a bridge, {x, y, z, yaw}: on its block of this index (kept within the
     * bridge), facing the way the bridge goes (to its end), or the way back with back; null without
     * a bridge.
     */
    static double[] startOn(List<int[]> bridge, int index, boolean back) {
        if (bridge.isEmpty()) {
            return null;
        }
        int at = Math.max(0, Math.min(index, bridge.size() - 1));
        int[] here = bridge.get(at);
        double dx = 0;
        double dz = 1;
        if (at + 1 < bridge.size()) {
            dx = bridge.get(at + 1)[0] - here[0];
            dz = bridge.get(at + 1)[2] - here[2];
        } else if (at > 0) {
            dx = here[0] - bridge.get(at - 1)[0];
            dz = here[2] - bridge.get(at - 1)[2];
        }
        if (back) {
            dx = -dx;
            dz = -dz;
        }
        return new double[] {here[0] + 0.5, here[1] + 1, here[2] + 0.5, InvisGame.yawTowards(dx, dz)};
    }

    /** A column of the map, as one number. */
    private static long column(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static double[] point(MapPoint point) {
        return new double[] {point.x(), point.y(), point.z()};
    }

    private static List<double[]> points(List<MapPoint> points) {
        List<double[]> list = new ArrayList<>();
        for (MapPoint point : points) {
            list.add(point(point));
        }
        return list;
    }

    /** Only the bed of the situation is a bed: the player's while RagoBot rushes, RagoBot's else. */
    @Override
    Team bedTeam(Block block) {
        Team team = situation.rush ? you : rival;
        if (team.bedPoint() == null) {
            return null;
        }
        for (Block half : Instance.bedOf(team.bedPoint().blockIn(instance.world()))) {
            if (half.equals(block)) {
                return team;
            }
        }
        return null;
    }

    @Override
    Location spawnOf(Gamer gamer) {
        double[] start = gamer.team == you ? playerStart : botStart;
        return start != null ? at(start) : super.spawnOf(gamer);
    }

    /** In Beat the Respawn, RagoBot waits for its respawn, watching, from the start of the try. */
    @Override
    void place(Player player, Gamer gamer) {
        if (!situation.rush && gamer.team == rival) {
            prepare(player);
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(watchPoint());
            gamer.respawning = true;
            return;
        }
        super.place(player, gamer);
    }

    // --- The kits ----------------------------------------------------------------------------------

    /**
     * The player: chainmail armour, a stone sword, shears, the iron pickaxe and a wooden axe, wool;
     * the book and the blaze rod. RagoBot: leather armour, a stone sword, shears, the wooden pickaxe
     * and axe, a stack of wool.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        boolean bot = gamer.team == rival;
        gamer.shears = true;
        gamer.armor = bot ? 0 : 1;
        gamer.pickaxe = Math.min(bot ? 0 : 1, catalog.pickaxes().size() - 1);
        gamer.axe = Math.min(0, catalog.axes().size() - 1);
        bedwarsKit(player, gamer);
        ShopItem sword = catalog.byId("stone_sword");
        if (sword != null) {
            player.getInventory().remove(Material.WOOD_SWORD);
            give(player, gamer, stack(sword, gamer), ShopItem.Category.MELEE);
        }
        give(player, gamer, new ItemStack(Material.WOOL, bot ? BOT_WOOL : PLAYER_WOOL, gamer.team.color.woolData()),
                ShopItem.Category.BLOCKS);
        if (!bot) {
            PlayerInventory inventory = player.getInventory();
            put(inventory, tool(RESTART_ITEM, ChatColor.GOLD + "" + ChatColor.BOLD + "Restart" + ChatColor.GRAY + " (right click)",
                    "The try again, from the start."), RESTART_SLOT);
            put(inventory, tool(MENU_ITEM, ChatColor.AQUA + "" + ChatColor.BOLD + "Situations" + ChatColor.GRAY + " (right click)",
                    "Choose a situation, see the records."), MENU_SLOT);
        }
        player.updateInventory();
    }

    private static void put(PlayerInventory inventory, ItemStack item, int wanted) {
        int slot = BlockMethodGame.freeSlot(inventory.getContents(), wanted);
        if (slot >= 0) {
            inventory.setItem(slot, item);
        }
    }

    private static ItemStack tool(Material type, String name, String lore) {
        ItemStack item = new ItemStack(type);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Collections.singletonList(ChatColor.GRAY + lore));
        item.setItemMeta(meta);
        return item;
    }

    /** True for the blaze rod and the book of the practice: they stay in the hotbar. */
    static boolean isTool(Material type) {
        return type == RESTART_ITEM || type == MENU_ITEM;
    }

    /** A right click with this item: true if it was the blaze rod or the book (the click goes no further). */
    @Override
    boolean use(Player clicker, ItemStack item) {
        if (item == null || !isTool(item.getType())) {
            return false;
        }
        Gamer gamer = gamers.get(clicker.getUniqueId());
        if (gamer == null || gamer.team != you || phase == Phase.ENDED) {
            return true;
        }
        if (!begun) {
            clicker.sendMessage(ChatColor.GRAY + "The first try is about to start.");
            return true;
        }
        if (item.getType() == MENU_ITEM) {
            openMenu(clicker);
            return true;
        }
        long now = System.currentTimeMillis();
        if (now - lastRestart < RESTART_COOLDOWN_MILLIS) {
            return true;
        }
        lastRestart = now;
        clicker.playSound(clicker.getLocation(), Sound.NOTE_PLING, 1f, 1.5f);
        clicker.sendMessage(ChatColor.YELLOW + situation.label + ": again, from the start.");
        nextTry();
        return true;
    }

    /** The situations, with the player's best and the server's record in each. */
    private void openMenu(Player player) {
        List<ItemStack> options = new ArrayList<>();
        for (Situation one : Situation.values()) {
            List<String> lore = new ArrayList<>();
            for (String line : one.lines) {
                lore.add(ChatColor.GRAY + line);
            }
            lore.add("");
            Long best = records.best(one.id, player.getUniqueId());
            lore.add(ChatColor.WHITE + "Your best: " + (best == null ? ChatColor.GRAY + "none yet"
                    : ChatColor.GREEN + FastShopGame.seconds(best) + " s"));
            ScenarioRecords.Best top = records.top(one.id);
            lore.add(ChatColor.WHITE + "Server record: " + (top == null ? ChatColor.GRAY + "none yet"
                    : ChatColor.GOLD + FastShopGame.seconds(top.millis) + " s " + ChatColor.GRAY + "(" + top.name + ChatColor.GRAY + ")"));
            lore.add("");
            lore.add(one == situation ? ChatColor.GREEN + "You are playing it." : ChatColor.YELLOW + "Click to play it.");
            options.add(ChoiceMenu.option(one.icon, (short) 0,
                    (one == situation ? ChatColor.GREEN : ChatColor.YELLOW) + "" + ChatColor.BOLD + one.label, lore));
        }
        ChoiceMenu.open(player, "RBW Scenarios", options, (who, index) -> choose(who, Situation.values()[index]));
    }

    /** A situation chosen in the menu: its first try at once (out of the click of the menu). */
    private void choose(Player player, Situation chosen) {
        if (phase == Phase.ENDED || !begun) {
            return;
        }
        if (chosen == situation) {
            player.sendMessage(ChatColor.YELLOW + "You are playing " + chosen.label + " already: the blaze rod starts it again.");
            return;
        }
        situation = chosen;
        later(1L, () -> {
            if (phase == Phase.ENDED) {
                return;
            }
            player.closeInventory();
            player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + chosen.label + ChatColor.GRAY + ": "
                    + String.join(" ", chosen.lines));
            nextTry();
        });
    }

    // --- The tries ---------------------------------------------------------------------------------

    @Override
    void started() {
        begun = true;
        go();
    }

    /** The try starts: RagoBot rushes the player's bed, or waits for its respawn. */
    private void go() {
        startedAt = System.currentTimeMillis();
        Gamer bot = bot();
        if (situation.rush) {
            MapPoint bed = you.bedPoint();
            if (bot != null && bed != null) {
                plugin.lobby().botGoal(bot.id, bed.in(instance.world()));
            }
        } else {
            Player body = online(bot);
            if (body != null && bot.respawning) {
                botBackAt = startedAt + respawnSeconds(bot) * 1000L;
                respawnLater(body, bot);
            }
        }
        sidebars();
    }

    /**
     * The next try, now: the map as at the start (the blocks placed gone, the beds back), the
     * situation's map again, both on their start with their kit, a countdown, then the try.
     */
    private void nextTry() {
        if (phase == Phase.ENDED) {
            return;
        }
        cancel(nextTask);
        nextTask = null;
        cancel(countdownTask);
        countdownTask = null;
        phase = Phase.WAITING;
        digging = null;
        cutAt = 0L;
        Gamer bot = bot();
        if (bot != null) {
            plugin.lobby().botGoal(bot.id, null);
        }
        instance.rollback();
        utilities.clear();
        removeUnusedBeds();
        for (Team team : teams) {
            team.bed = true;
        }
        for (Gamer gamer : gamers.values()) {
            cancel(gamer.respawn);
            gamer.respawn = null;
            gamer.respawning = false;
            gamer.eliminated = false;
            gamer.lastDamager = null;
        }
        setUp();
        phase = Phase.STARTING;
        for (Gamer gamer : gamers.values()) {
            Player one = Bukkit.getPlayer(gamer.id);
            if (one != null && present(gamer)) {
                place(one, gamer);
                one.setFallDistance(0f);
            }
        }
        countdownLeftTry = TRY_COUNTDOWN;
        countdownTask = repeat(0L, 20L, () -> {
            if (phase != Phase.STARTING) {
                cancel(countdownTask);
                return;
            }
            Player player = online(player());
            if (countdownLeftTry > 0) {
                if (player != null) {
                    player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + countdownLeftTry, ChatColor.YELLOW + situation.label);
                    player.playSound(player.getLocation(), Sound.NOTE_STICKS, 1f, 1f);
                }
                countdownLeftTry--;
                return;
            }
            cancel(countdownTask);
            countdownTask = null;
            phase = Phase.PLAYING;
            if (player != null) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.GRAY + situation.lines.get(1));
                player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1f);
            }
            go();
        });
        sidebars();
    }

    /** The end of a try: its result, the record if it is the player's best, the next try in 3 seconds. */
    private void finish(Outcome outcome, String why) {
        if (phase != Phase.PLAYING) {
            return;
        }
        phase = Phase.WAITING;
        long millis = Math.max(1L, System.currentTimeMillis() - startedAt);
        digging = null;
        Gamer bot = bot();
        if (bot != null) {
            plugin.lobby().botGoal(bot.id, null);
        }
        Gamer gamer = player();
        Player player = online(gamer);
        if (outcome != Outcome.NO_RESULT) {
            tries++;
        }
        if (player != null) {
            if (outcome == Outcome.DONE) {
                done++;
                scored(player, gamer, millis, why);
            } else if (outcome == Outcome.FAILED) {
                player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "FAILED", ChatColor.GRAY + why);
                player.sendMessage(ChatColor.RED + situation.label + ": " + why + ChatColor.GRAY + " Again in 3 seconds.");
                player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 0.8f);
            } else {
                player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "NO RESULT", ChatColor.GRAY + why);
                player.sendMessage(ChatColor.YELLOW + situation.label + ": " + why + ChatColor.GRAY + " Again in 3 seconds.");
            }
        }
        sidebars();
        nextTask = later(BETWEEN_TICKS, this::nextTry);
    }

    /** A try done in this time: the player's best is kept (not with an Owner tool on), the quests told. */
    private void scored(Player player, Gamer gamer, long millis, String why) {
        String time = FastShopGame.seconds(millis) + " s";
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + situation.label + ChatColor.GREEN + ": " + why + " "
                + ChatColor.WHITE + time);
        if (plugin.lobby().inOwnerToolGame(gamer.id)) {
            player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + time, ChatColor.GRAY + why);
            player.sendMessage(ChatColor.GRAY + "An Owner tool is on: no record.");
            player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1.5f);
            return;
        }
        Long before = records.best(situation.id, gamer.id);
        boolean best = records.record(situation.id, gamer.id, gamer.name, millis);
        if (best) {
            player.sendMessage(ChatColor.GOLD + (before == null ? "Your first time in this situation!"
                    : "New personal best! " + ChatColor.GRAY + "(" + FastShopGame.seconds(before) + " s before)"));
            player.sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + time, ChatColor.YELLOW + "Personal best!");
            player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);
            ScenarioRecords.Best top = records.top(situation.id);
            if (top != null && top.player.equals(gamer.id)) {
                player.sendMessage(ChatColor.GOLD + "You hold the server record of " + situation.label + "!");
            }
        } else {
            player.sendMessage(ChatColor.GRAY + "Your best: " + (before == null ? "-" : FastShopGame.seconds(before) + " s") + ".");
            player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + time, ChatColor.GRAY + why);
            player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1.5f);
        }
        // the quests of a new player: a training played, a record beaten
        plugin.lobby().trainingScored(player, modeId, best && before != null);
    }

    /** Each second: the seconds left of the try in the level bar, the end of the time; each minute played, the quests. */
    @Override
    void everySecond() {
        long now = System.currentTimeMillis();
        long left = scenario.maxSeconds * 1000L - (now - startedAt);
        Player player = online(player());
        if (player != null) {
            player.setLevel((int) Math.max(0, (left + 999) / 1000));
            if (++playedSeconds % 60 == 0 && now - lastAction <= 60_000L) {
                plugin.lobby().trainedMinute(player, modeId);
            }
        }
        if (left <= 0) {
            finish(Outcome.FAILED, "The time is up (" + scenario.maxSeconds + " s).");
        }
    }

    @Override
    void hit(Gamer victim, Gamer attacker) {
        super.hit(victim, attacker);
        if (attacker.team == you) {
            lastAction = System.currentTimeMillis();
        }
    }

    @Override
    void placed(Player player, Block block) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer != null && gamer.team == you) {
            lastAction = System.currentTimeMillis();
        }
    }

    /** A block broken by the player: close to RagoBot, the bridge under it cut. */
    @Override
    void broke(Player player, Block block) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || gamer.team != you) {
            return;
        }
        lastAction = System.currentTimeMillis();
        Player bot = online(bot());
        if (bot != null && bot.getWorld().equals(block.getWorld())
                && bot.getLocation().distanceSquared(block.getLocation().add(0.5, 0.5, 0.5)) <= CUT_REACH * CUT_REACH) {
            cutAt = lastAction;
        }
    }

    // --- Deaths and beds ---------------------------------------------------------------------------

    /**
     * A death: the player's fails the try; RagoBot's, killed or knocked off by the player, ends a rush
     * done (a fall of its own: no result); in Beat the Respawn it comes back after its time, as in a
     * game. Nothing in the stats.
     */
    @Override
    void kill(Player victim, Player killer, boolean voidDeath) {
        Gamer gamer = gamers.get(victim.getUniqueId());
        if (gamer == null || phase != Phase.PLAYING || gamer.respawning || gamer.eliminated) {
            super.kill(victim, killer, voidDeath);
            return;
        }
        Gamer author = killer == null ? null : gamers.get(killer.getUniqueId());
        if (author == null && gamer.lastDamager != null && System.currentTimeMillis() - gamer.lastDamageAt < CREDIT_MS) {
            author = gamers.get(gamer.lastDamager);
        }
        if (author != null && (author.team == gamer.team || author == gamer)) {
            author = null;
        }
        // RagoBot in the void just after the player cut the bridge under it: the player's
        boolean cut = author == null && voidDeath && gamer.team == rival
                && System.currentTimeMillis() - cutAt < CUT_CREDIT_MILLIS && player() != null;
        if (cut) {
            author = player();
        }
        gamer.lastDamager = null;
        String how = voidDeath ? (author == null ? " fell into the void." : " was knocked into the void by ")
                : (author == null ? " died." : " was killed by ");
        broadcast(gamer.coloured() + ChatColor.GRAY + how + (author == null ? "" : author.coloured() + ChatColor.GRAY + "."),
                deathSound());
        // as a death in a game: watching until the next try (or RagoBot's respawn)
        out(victim, gamer);
        if (gamer.team == you) {
            finish(Outcome.FAILED, !voidDeath ? "RagoBot killed you." : author == null ? "You fell into the void."
                    : "RagoBot knocked you into the void.");
            return;
        }
        if (!situation.rush) {
            botBackAt = System.currentTimeMillis() + respawnSeconds(gamer) * 1000L;
            respawnLater(victim, gamer);
            sidebars();
            return;
        }
        if (author == null) {
            finish(Outcome.NO_RESULT, "RagoBot fell by itself.");
            return;
        }
        finish(Outcome.DONE, cut ? "The bridge cut under RagoBot." : voidDeath ? "RagoBot knocked into the void."
                : "RagoBot killed.");
    }

    /** Dead: nothing in the hands, healed, watching from over the map. */
    private void out(Player victim, Gamer gamer) {
        victim.closeInventory();
        victim.getInventory().clear();
        victim.getInventory().setArmorContents(null);
        heal(victim);
        victim.setFallDistance(0f);
        victim.setGameMode(GameMode.SPECTATOR);
        victim.teleport(watchPoint());
        gamer.respawning = true;
    }

    /** A bed broken: RagoBot broke the player's (the try failed), or the player RagoBot's (done). Nothing in the stats. */
    @Override
    void breakBed(Player breaker, Team team) {
        Gamer gamer = gamers.get(breaker.getUniqueId());
        if (gamer == null || !team.bed || phase != Phase.PLAYING) {
            return;
        }
        destroyBed(team);
        if (team == you) {
            broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "BED DESTRUCTION > " + ChatColor.RED + "Your bed was destroyed by "
                    + gamer.coloured() + ChatColor.RED + "!", Sound.ENDERDRAGON_GROWL);
            finish(Outcome.FAILED, "RagoBot broke your bed.");
            return;
        }
        gamer.beds++;
        broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "BED DESTRUCTION > " + team.color.coloured() + " Bed"
                + ChatColor.GRAY + " was destroyed by " + gamer.coloured() + ChatColor.GRAY + "!", Sound.ENDERDRAGON_GROWL);
        finish(Outcome.DONE, "Its bed broken.");
    }

    /**
     * RagoBot at the player's bed (as in Rush Defense): it digs what stands between it and the bed,
     * the blocks placed (the defense, the player's), then the bed, at the speed of its tools.
     */
    @Override
    void quarter() {
        Gamer gamer = bot();
        Player bot = online(gamer);
        if (!situation.rush || bot == null || gamer.respawning || bot.getGameMode() != GameMode.SURVIVAL || !you.bed
                || you.bedPoint() == null) {
            digging = null;
            return;
        }
        World world = instance.world();
        List<Block> halves = Instance.bedOf(you.bedPoint().blockIn(world));
        Location eye = bot.getEyeLocation();
        Block next = null;
        for (Block half : halves) {
            Location centre = half.getLocation().add(0.5, 0.3, 0.5);
            if (!centre.getWorld().equals(eye.getWorld()) || eye.distance(centre) > RushDefenseGame.REACH) {
                continue;
            }
            Block[] hit = RushDefenseGame.firstOnTheLine(eye, centre, halves);
            if (hit == null) {
                continue;
            }
            if (halves.contains(hit[0])) {
                next = hit[0];
                break;
            }
            if (next == null && instance.isPlaced(hit[0])) {
                next = hit[0];
            }
        }
        if (next == null) {
            digging = null;
            return;
        }
        if (!next.equals(digging)) {
            digging = next;
            digLeft = RushDefenseGame.bestDigTicks(next.getType(), bot.getInventory().getContents());
        }
        digLeft -= 5;
        world.playSound(next.getLocation(), RushDefenseGame.digSound(next.getType()), 0.6f, 0.8f);
        if (digLeft > 0) {
            return;
        }
        digging = null;
        if (halves.contains(next)) {
            breakBed(bot, you);
            return;
        }
        RushDefenseGame.playBreak(next);
        instance.restore(next);
    }

    // --- Who is who --------------------------------------------------------------------------------

    private Gamer player() {
        return you.members.isEmpty() ? null : gamers.get(you.members.get(0));
    }

    private Gamer bot() {
        return rival.members.isEmpty() ? null : gamers.get(rival.members.get(0));
    }

    private static Player online(Gamer gamer) {
        return gamer == null ? null : Bukkit.getPlayer(gamer.id);
    }

    // --- The sidebar -------------------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + mapName(instance.map().world()));
        lines.add("");
        lines.add(ChatColor.YELLOW + "" + ChatColor.BOLD + situation.label);
        lines.add(ChatColor.WHITE + "Time: " + (phase == Phase.PLAYING
                ? ChatColor.GREEN + clock((int) ((System.currentTimeMillis() - startedAt) / 1000)) : ChatColor.GRAY + "-"));
        if (!situation.rush) {
            Gamer bot = bot();
            long back = botBackAt - System.currentTimeMillis();
            lines.add(BOT + ChatColor.WHITE + ": " + (bot != null && bot.respawning && phase == Phase.PLAYING
                    ? ChatColor.RED + "back in " + Math.max(1, (back + 999) / 1000) + " s" : ChatColor.GREEN + "defending"));
        }
        Long best = records.best(situation.id, viewer.id);
        lines.add(ChatColor.WHITE + "Best: " + (best == null ? ChatColor.GRAY + "-" : ChatColor.GREEN + FastShopGame.seconds(best) + " s"));
        ScenarioRecords.Best top = records.top(situation.id);
        lines.add(ChatColor.WHITE + "Record: " + (top == null ? ChatColor.GRAY + "-"
                : ChatColor.GOLD + FastShopGame.seconds(top.millis) + " s"));
        lines.add(ChatColor.WHITE + "Done: " + ChatColor.GREEN + done + ChatColor.GRAY + "/" + tries);
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        if (gamer.team != you) {
            return;
        }
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": a situation of a real game against " + BOT + ChatColor.GREEN
                + " at each try, a record for each.");
        player.sendMessage(ChatColor.GRAY + "Book: the situations and the records. Blaze rod: the try again."
                + " /spawn takes you back to the lobby.");
        player.sendMessage(ChatColor.YELLOW + situation.label + ChatColor.GRAY + ": " + String.join(" ", situation.lines));
    }
}
