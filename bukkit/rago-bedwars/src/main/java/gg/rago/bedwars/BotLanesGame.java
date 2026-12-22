package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bot Lanes (the eighth of Abel's advanced list of new modes in the vault: « Bed Wars façon MOBA »),
 * 2v2 and 3v3 on its own map, Rago Lanes ({@link BotLanesMap}): a game of Bed Wars (the generators,
 * the shop, the upgrades and the traps of the plugin) where each team has RagoBots that push its
 * three lanes. Only Rago has RagoBots that bridge.
 *
 * <p>Each team has its pool of RagoBots (bot-lanes.bots-par-voie on each of the three lanes, six by
 * default), summoned at the start from the lobby (its cap ragobot.bots-de-partie holds for the whole
 * server; both teams always get as many). A wave every bot-lanes.vague-secondes (the first at
 * premiere-vague-secondes) fills each lane of each team up to its count: they set out from the
 * team's Gate of that lane, bridge across the void, and march on the enemy Tower of the lane; they
 * fight any enemy, player or RagoBot, who comes near. Slain, a RagoBot goes back to its pool (a
 * spectator: it costs nothing) for the next wave; its slayer gets bot-lanes.or-par-bot gold. No
 * RagoBot counts in anybody's stats.
 *
 * <p>A Tower (an arch over the lane, its crystal on its deck) has bot-lanes.vie-tour health; it loses
 * siege-bot a second for each enemy RagoBot in its ring (rayon-tour blocks), and siege-joueur for each
 * enemy player there, but only while their RagoBots are there too: players alone cannot take a
 * Tower. Every tir-secondes it strikes the nearest enemy in its ring for tir-degats, RagoBots first, as
 * the towers of a MOBA (a bolt with no push: no knockback is given). A Tower down, its crystal goes
 * dark, the team that took it gets or-par-tour gold each, and its RagoBots of that lane go on, stronger
 * (the skill of the parties' RagoBot, a better kit), to the Gate, then the bed: they dig through its
 * defence (as the RagoBot of Rush Defense) and break it. A bed is shielded while all three Towers of its
 * team stand: nobody breaks it before one falls, or before fin-des-boucliers. The rest is Bed Wars:
 * the beds gone at fin-des-lits; at fin-de-partie, the team with more Towers standing wins, else a draw.
 * Main thread only.
 */
final class BotLanesGame extends BedwarsGame {

    /** A RagoBot fights an enemy this near (blocks, across): farther, the lobby sends it on to its goal (RagoBots.GOAL_FIGHT). */
    static final double FIGHT_RANGE = 6.0;
    /** ... and this near, up or down. */
    static final double FIGHT_HEIGHT = 3.0;
    /** A RagoBot this near a Gate on its way (blocks, across) goes on to its next point. */
    static final double ARRIVED = 2.5;
    /** A RagoBot this near its goal is at it: it sieges, it digs, it waits. */
    static final double AT_GOAL = 3.0;
    /** A RagoBot that got no nearer its goal for this long, out of any fight, goes back to its pool. */
    static final long STUCK_MILLIS = 25_000L;
    /** A RagoBot standing still this long digs the placed block in its way, as at the bed. */
    static final long STILL_MILLIS = 2_000L;
    /** Every this many seconds: the waiting RagoBots told to wait on (the lobby dismisses one left without orders), the wool topped up. */
    static final int REFRESH_SECONDS = 10;
    /** A Tower's ring: this high over and under its floor. */
    static final double RING_HEIGHT = 4.0;
    /** No block may be placed this near the middle of a Tower's arch (blocks, across), from its floor to over its crystal. */
    static final double TOWER_NO_BUILD = 2.5;
    /** At least this long between two "your Tower is under attack" for the same Tower. */
    static final long ALERT_COOLDOWN_MS = 10_000L;
    /** The wool a RagoBot has to bridge with: a stack. */
    static final int WOOL = 64;
    /** The wave from which the RagoBots wear chainmail and a stone sword, then iron. */
    static final int SECOND_TIER_WAVE = 6;
    static final int THIRD_TIER_WAVE = 12;
    /** Where the RagoBots of a lane stand at its Gate, across the lane: the first on its line. */
    private static final double[] SPREAD = {0, 1, -1};
    /** The lanes in the order they fill: the middle one first. */
    private static final int[] FILL_ORDER = {BotLanesMap.MID, 0, 2};
    static final String TOWER = "▲";
    private static final String CHECK = "✔";
    private static final String CROSS = "✘";
    private static final String HEART = "❤";

    /** One of the RagoBots of a team. */
    static final class LaneBot {
        final UUID id;
        final Team team;
        /** The lane it pushes, or -1: in its team's pool, a spectator waiting for a wave. */
        int lane = -1;
        /** Its point on its way: 0 the enemy Tower, 1 the enemy Gate, 2 the enemy middle Gate (a side lane), 3 the bed. */
        int step;
        /** The one it fights now, or null. */
        UUID target;
        /** Its nearest to its goal yet, and when it got there. */
        double best;
        long progressAt;
        /** Where it was a second ago, and since when it has not moved. */
        Location lastSpot;
        long stillSince;
        /** The block it digs, and its quarter-ticks left. */
        Block digging;
        int digLeft;

        LaneBot(UUID id, Team team) {
            this.id = id;
            this.team = team;
        }
    }

    /** A team's Tower on one of the lanes. */
    static final class Tower {
        final Team team;
        final int lane;
        /** The middle of its arch, at the height of the players. */
        final Location centre;
        int health;
        boolean fallen;
        int boltIn;
        long alertedAt;
        ArmorStand name;
        ArmorStand bar;
        int shown = -1;

        Tower(Team team, int lane, Location centre, int health) {
            this.team = team;
            this.lane = lane;
            this.centre = centre;
            this.health = health;
        }
    }

    private final BedwarsSettings.BotLanesRules lanes;
    final Map<UUID, LaneBot> bots = new LinkedHashMap<>();
    final List<Tower> towers = new ArrayList<>();
    /** The RagoBots each player slew, the Towers each took (in the ring when it fell). */
    final Map<UUID, Integer> botsSlain = new HashMap<>();
    final Map<UUID, Integer> towersTaken = new HashMap<>();
    /** The waves sent so far. */
    int waves;
    /** Set at bot-lanes.fin-des-boucliers: every bed may be broken. */
    boolean shieldsDown;
    /** While a Tower's bolt hurts: its team, for the line of a death it causes. */
    private TeamColor struckBy;
    /** The summoning of the pools at the start, one RagoBot at a time. */
    private BukkitTask summoning;
    /** The RagoBots each team should have: bots-par-voie on each lane, fewer if the server's cap holds them. */
    int poolSize;

    BotLanesGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.lanes = settings.botLanes();
        this.poolSize = lanes.botsPerTeam();
        World world = instance.world();
        for (Team team : teams) {
            for (int lane = 0; lane < BotLanesMap.LANES; lane++) {
                double[] at = BotLanesMap.tower(team.color, lane);
                towers.add(new Tower(team, lane, new Location(world, at[0], at[1], at[2]), lanes.towerHealth));
            }
        }
    }

    /** Its own events: those of bot-lanes.evenements. */
    @Override
    int[] times() {
        return lanes.events();
    }

    @Override
    void begin() {
        super.begin();
        for (Tower tower : towers) {
            Location over = crystal(tower).getLocation().add(0.5, 3.4, 0.5);
            tower.name = label(over, tower.team.color.chat() + "" + ChatColor.BOLD
                    + BotLanesMap.LANE_NAMES[tower.lane].toUpperCase(Locale.ROOT) + " TOWER");
            tower.bar = label(over.clone().subtract(0, 0.3, 0), healthText(tower.health, lanes.towerHealth));
            tower.shown = tower.health;
        }
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured()
                + ChatColor.GREEN + " team.");
        player.sendMessage(ChatColor.YELLOW + "Every " + lanes.waveSeconds + " s your " + ChatColor.AQUA + "RagoBots"
                + ChatColor.YELLOW + " march down the three lanes and bridge to the enemy " + ChatColor.GOLD + "Towers"
                + ChatColor.YELLOW + ". Escort them: a Tower only falls to RagoBots, faster with you beside them.");
        player.sendMessage(ChatColor.GRAY + "Your bed is shielded while your three Towers stand. Slay enemy RagoBots for gold;"
                + " a Tower down sends that lane's RagoBots on to the bed.");
    }

    // --- The pools of RagoBots ----------------------------------------------------------------------

    @Override
    void started() {
        super.started();
        broadcast(ChatColor.YELLOW + "The RagoBots march in " + ChatColor.RED + lanes.firstWaveSeconds + " s"
                + ChatColor.YELLOW + ": escort yours to the enemy Towers!", Sound.NOTE_PLING);
        // one RagoBot every two ticks: no hitch of the server for its logins
        summoning = repeat(1L, 2L, () -> {
            if (phase != Phase.PLAYING || !summonOne()) {
                cancel(summoning);
                summoning = null;
                poolsReady();
            }
        });
    }

    /** One more RagoBot for the team that has fewer (the first if both have as many); false when done or when none came. */
    private boolean summonOne() {
        if (teams.size() < 2) {
            return false;
        }
        Team first = teams.get(0);
        Team second = teams.get(1);
        int a = poolOf(first);
        int b = poolOf(second);
        if (a >= poolSize && b >= poolSize) {
            return false;
        }
        Team team = a <= b ? first : second;
        if (summon(team) == null) {
            equalize();
            return false;
        }
        return true;
    }

    /** The pools are full, or as full as the server lets them: both teams get as many, the players hear it if fewer. */
    private void poolsReady() {
        if (phase != Phase.PLAYING || teams.size() < 2) {
            return;
        }
        equalize();
        int each = poolOf(teams.get(0));
        if (each >= lanes.botsPerTeam()) {
            return;
        }
        poolSize = each;
        if (each == 0) {
            broadcast(ChatColor.RED + "No RagoBot could join this game (the server has as many as it allows): the Towers"
                    + " stand, and the beds are shielded until " + ChatColor.WHITE + clock(lanes.shieldsDown)
                    + ChatColor.RED + ".", Sound.NOTE_BASS);
        } else {
            broadcast(ChatColor.YELLOW + "Only " + each + " RagoBots per team could join (the server's cap): fewer in each wave.",
                    Sound.NOTE_BASS);
        }
    }

    /** A new RagoBot for this team, waiting in its pool; null if none could come. */
    private LaneBot summon(Team team) {
        Player body = plugin.lobby().summonBot(modeId, watchPoint(), false);
        if (body == null) {
            return null;
        }
        UUID id = body.getUniqueId();
        Gamer gamer = newGamer(body, team);
        // never sets off a trap: the traps are for the players who come into a base
        gamer.milkUntil = Long.MAX_VALUE;
        gamer.respawning = true;
        gamers.put(id, gamer);
        host.joined(id, this);
        LaneBot bot = new LaneBot(id, team);
        bots.put(id, bot);
        if (teamNameTags()) {
            plugin.lobby().setGameNameTag(body, team.color.letter() + " " + team.color.chat());
        }
        toPool(body);
        return bot;
    }

    /** A RagoBot waits for its next wave: a spectator over the map, with nothing. */
    private void toPool(Player body) {
        body.closeInventory();
        body.getInventory().clear();
        body.getInventory().setArmorContents(null);
        heal(body);
        body.setGameMode(GameMode.SPECTATOR);
        body.teleport(watchPoint());
    }

    /** This team's RagoBots, in its pool or on a lane. */
    int poolOf(Team team) {
        int count = 0;
        for (LaneBot bot : bots.values()) {
            if (bot.team == team) {
                count++;
            }
        }
        return count;
    }

    /** The team with more RagoBots sends its extra ones away (the waiting ones first): both have as many. */
    private void equalize() {
        if (teams.size() < 2) {
            return;
        }
        int least = Integer.MAX_VALUE;
        for (Team team : teams) {
            least = Math.min(least, poolOf(team));
        }
        for (Team team : teams) {
            int extra = poolOf(team) - least;
            for (int pass = 0; pass < 2 && extra > 0; pass++) {
                for (LaneBot bot : new ArrayList<>(bots.values())) {
                    if (extra > 0 && bot.team == team && (pass == 1 || bot.lane < 0)) {
                        dismiss(bot);
                        extra--;
                    }
                }
            }
        }
    }

    /** This RagoBot leaves the game, and the server. */
    private void dismiss(LaneBot bot) {
        bots.remove(bot.id);
        gamers.remove(bot.id);
        host.release(bot.id, this);
        final UUID id = bot.id;
        Player body = Bukkit.getPlayer(id);
        if (body != null) {
            body.setGameMode(GameMode.SPECTATOR);
        }
        if (plugin.isEnabled()) {
            // out of what the game does now (an event, a loop): it leaves at the next tick
            Bukkit.getScheduler().runTask(plugin, () -> plugin.lobby().dismissBot(id));
        } else {
            plugin.lobby().dismissBot(id);
        }
    }

    // --- The waves ----------------------------------------------------------------------------------

    /** The seconds before the next wave, from the start of the game (in seconds). */
    static int nextWaveIn(int seconds, int first, int every) {
        if (seconds < first) {
            return first - seconds;
        }
        int since = (seconds - first) % every;
        return since == 0 ? every : every - since;
    }

    /** True if a wave sets out at this second of the game. */
    static boolean waveAt(int seconds, int first, int every) {
        return seconds >= first && (seconds - first) % every == 0;
    }

    /** The tier of a RagoBot's kit: 0 leather and wood, 1 chainmail and stone, 2 iron; one more for an elite. */
    static int botTier(int wave, boolean elite) {
        int tier = wave >= THIRD_TIER_WAVE ? 2 : wave >= SECOND_TIER_WAVE ? 1 : 0;
        return Math.min(2, tier + (elite ? 1 : 0));
    }

    /** Each lane of each team filled up to bot-lanes.bots-par-voie RagoBots, from its pool. */
    private void wave() {
        waves++;
        topUp();
        int perLane = Math.max(1, Math.min(lanes.botsPerLane, (poolSize + BotLanesMap.LANES - 1) / BotLanesMap.LANES));
        int sent = 0;
        for (Team team : teams) {
            for (int i = 0; i < perLane; i++) {
                for (int lane : FILL_ORDER) {
                    if (onLane(team, lane) > i) {
                        continue;
                    }
                    LaneBot bot = waiting(team);
                    if (bot == null) {
                        break;
                    }
                    deploy(bot, lane, onLane(team, lane));
                    sent++;
                }
            }
        }
        if (sent == 0) {
            return;
        }
        if (waves == 1) {
            broadcast(ChatColor.AQUA + "" + ChatColor.BOLD + "The RagoBots march! " + ChatColor.YELLOW + "A wave every "
                    + lanes.waveSeconds + " s fills each lane: escort yours, slay theirs.", Sound.ENDERDRAGON_WINGS);
        } else {
            for (Gamer gamer : gamers.values()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null && !bots.containsKey(gamer.id) && host.gameOf(gamer.id) == this) {
                    player.playSound(player.getLocation(), Sound.NOTE_PLING, 0.6f, 1.6f);
                }
            }
        }
    }

    /** A RagoBot came back or left: the pools filled again up to their size, both teams as many. */
    private void topUp() {
        if (teams.size() < 2 || summoning != null) {
            return;
        }
        for (int guard = 0; guard < 2 * poolSize && phase == Phase.PLAYING; guard++) {
            int a = poolOf(teams.get(0));
            int b = poolOf(teams.get(1));
            if (a >= poolSize && b >= poolSize) {
                return;
            }
            Team team = a <= b ? teams.get(0) : teams.get(1);
            if (summon(team) == null) {
                equalize();
                return;
            }
        }
    }

    /** This team's RagoBots on this lane. */
    int onLane(Team team, int lane) {
        int count = 0;
        for (LaneBot bot : bots.values()) {
            if (bot.team == team && bot.lane == lane) {
                count++;
            }
        }
        return count;
    }

    /** One of this team's RagoBots waiting in its pool, or null. */
    private LaneBot waiting(Team team) {
        for (LaneBot bot : bots.values()) {
            if (bot.team == team && bot.lane < 0) {
                Player body = Bukkit.getPlayer(bot.id);
                if (body != null) {
                    return bot;
                }
            }
        }
        return null;
    }

    /** The RagoBot sets out on this lane from its team's Gate, the index-th there. */
    private void deploy(LaneBot bot, int lane, int index) {
        Player body = Bukkit.getPlayer(bot.id);
        Gamer gamer = gamers.get(bot.id);
        if (body == null || gamer == null) {
            return;
        }
        Team enemy = enemyOf(bot.team);
        boolean elite = enemy != null && fallen(enemy, lane);
        bot.lane = lane;
        bot.step = elite ? 1 : 0;
        bot.target = null;
        bot.digging = null;
        bot.best = Double.MAX_VALUE;
        long now = System.currentTimeMillis();
        bot.progressAt = now;
        bot.stillSince = now;
        double[] gate = BotLanesMap.gate(bot.team.color, lane);
        int side = BotLanesMap.side(bot.team.color);
        // facing the middle: east for the west team
        Location at = new Location(instance.world(), gate[0], gate[1], gate[2] + SPREAD[index % SPREAD.length],
                side < 0 ? -90f : 90f, 0f);
        bot.lastSpot = at.clone();
        gamer.respawning = false;
        gamer.lastDamager = null;
        heal(body);
        body.setGameMode(GameMode.SURVIVAL);
        body.teleport(at);
        botKit(body, gamer, botTier(waves, elite));
        plugin.lobby().botSkill(bot.id, elite);
        plugin.lobby().botTarget(bot.id, null);
        plugin.lobby().botGoal(bot.id, goalOf(bot));
    }

    /** A RagoBot's kit at this tier: its team's armour, a sword, a pickaxe, shears, a stack of its wool. */
    private void botKit(Player body, Gamer gamer, int tier) {
        gamer.armor = tier;
        gamer.pickaxe = Math.min(tier, catalog.pickaxes().size() - 1);
        gamer.axe = -1;
        gamer.shears = true;
        bedwarsKit(body, gamer);
        PlayerInventory inventory = body.getInventory();
        if (tier > 0) {
            ItemStack sword = sword(tier == 1 ? "stone_sword" : "iron_sword", tier == 1 ? Material.STONE_SWORD : Material.IRON_SWORD,
                    gamer);
            int slot = inventory.first(Material.WOOD_SWORD);
            if (slot >= 0) {
                inventory.setItem(slot, sword);
            } else {
                inventory.addItem(sword);
            }
        }
        inventory.addItem(new ItemStack(Material.WOOL, WOOL, gamer.team.color.woolData()));
        body.updateInventory();
    }

    /** The sword of the shop (its Sharpness with the team's), or a plain unbreakable one if the shop has none. */
    private ItemStack sword(String id, Material material, Gamer gamer) {
        ShopItem item = catalog.byId(id);
        if (item != null) {
            return stack(item, gamer);
        }
        ItemStack sword = new ItemStack(material);
        ItemMeta meta = sword.getItemMeta();
        meta.spigot().setUnbreakable(true);
        if (gamer.team.upgrades.sharpness()) {
            meta.addEnchant(Enchantment.DAMAGE_ALL, 1, true);
        }
        sword.setItemMeta(meta);
        return sword;
    }

    /** Its wool topped up to a stack. */
    private static void topUpWool(Player body, Gamer gamer) {
        PlayerInventory inventory = body.getInventory();
        int have = 0;
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == Material.WOOL) {
                have += item.getAmount();
            }
        }
        if (have < WOOL / 2) {
            inventory.addItem(new ItemStack(Material.WOOL, WOOL - have, gamer.team.color.woolData()));
        }
    }

    /** The RagoBot is slain (or fell): back to its pool, for a next wave. */
    private void recall(LaneBot bot) {
        bot.lane = -1;
        bot.step = 0;
        bot.target = null;
        bot.digging = null;
        Gamer gamer = gamers.get(bot.id);
        if (gamer != null) {
            gamer.respawning = true;
            gamer.lastDamager = null;
        }
        plugin.lobby().botGoal(bot.id, null);
        plugin.lobby().botTarget(bot.id, null);
        Player body = Bukkit.getPlayer(bot.id);
        if (body != null) {
            toPool(body);
        }
    }

    // --- Where the RagoBots go ----------------------------------------------------------------------

    /** The other team (a game of two). */
    Team enemyOf(Team team) {
        for (Team other : teams) {
            if (other != team) {
                return other;
            }
        }
        return null;
    }

    /** The point a RagoBot goes to now. */
    private Location goalOf(LaneBot bot) {
        Team enemy = enemyOf(bot.team);
        World world = instance.world();
        if (enemy == null) {
            return null;
        }
        double[] at;
        switch (bot.step) {
            case 0:
                at = BotLanesMap.tower(enemy.color, bot.lane);
                break;
            case 1:
                at = BotLanesMap.gate(enemy.color, bot.lane);
                break;
            case 2:
                at = BotLanesMap.gate(enemy.color, BotLanesMap.MID);
                break;
            default:
                MapPoint point = enemy.bed && enemy.bedPoint() != null ? enemy.bedPoint() : enemy.points.spawn;
                return new Location(world, point.x() + (enemy.bed ? 0.5 : 0), point.y(), point.z() + (enemy.bed ? 0.5 : 0));
        }
        return new Location(world, at[0], at[1], at[2]);
    }

    /** The next step of a RagoBot on its way: past the Tower once it fell, past the Gates once there. */
    static int nextStep(int step, int lane, boolean towerFallen, double toGoal) {
        if (step == 0) {
            return towerFallen ? 1 : 0;
        }
        if ((step == 1 || step == 2) && toGoal <= ARRIVED) {
            return step == 1 && lane != BotLanesMap.MID ? 2 : 3;
        }
        return step;
    }

    /** Each second: where each RagoBot goes; those stuck go back to their pool. */
    private void orders(long now) {
        for (LaneBot bot : new ArrayList<>(bots.values())) {
            if (bot.lane < 0) {
                continue;
            }
            Player body = Bukkit.getPlayer(bot.id);
            Gamer gamer = gamers.get(bot.id);
            if (body == null || gamer == null || gamer.respawning || body.getGameMode() != GameMode.SURVIVAL) {
                continue;
            }
            Team enemy = enemyOf(bot.team);
            Location goal = goalOf(bot);
            if (enemy == null || goal == null) {
                continue;
            }
            Location here = body.getLocation();
            int step = nextStep(bot.step, bot.lane, fallen(enemy, bot.lane), flat(here, goal));
            if (step != bot.step) {
                bot.step = step;
                bot.best = Double.MAX_VALUE;
                bot.progressAt = now;
                goal = goalOf(bot);
            }
            plugin.lobby().botGoal(bot.id, goal);
            double toGoal = flat(here, goal);
            if (toGoal < bot.best - 1 || toGoal <= AT_GOAL || bot.target != null) {
                bot.best = Math.min(bot.best, toGoal);
                bot.progressAt = now;
            }
            if (bot.lastSpot == null || !bot.lastSpot.getWorld().equals(here.getWorld())
                    || bot.lastSpot.distanceSquared(here) > 0.25) {
                bot.stillSince = now;
                bot.lastSpot = here.clone();
            }
            if (now - bot.progressAt > STUCK_MILLIS) {
                // walled off, or lost: home, for the next wave
                recall(bot);
            }
        }
    }

    /** The distance across (x and z) between two places. */
    static double flat(Location a, Location b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    @Override
    void quarter() {
        if (phase != Phase.PLAYING) {
            return;
        }
        long now = System.currentTimeMillis();
        for (LaneBot bot : new ArrayList<>(bots.values())) {
            if (bot.lane < 0) {
                continue;
            }
            Player body = Bukkit.getPlayer(bot.id);
            Gamer gamer = gamers.get(bot.id);
            if (body == null || gamer == null || gamer.respawning || body.getGameMode() != GameMode.SURVIVAL) {
                continue;
            }
            Player target = nearestEnemy(body, bot.team, FIGHT_RANGE, FIGHT_HEIGHT);
            UUID targetId = target == null ? null : target.getUniqueId();
            if (!Objects.equals(targetId, bot.target)) {
                bot.target = targetId;
                plugin.lobby().botTarget(bot.id, target);
            }
            if (target == null) {
                dig(bot, body, gamer, now);
            } else {
                bot.digging = null;
            }
        }
    }

    /** The nearest enemy of this team in reach of this place, player or RagoBot, playing; null if none. */
    private Player nearestEnemy(Player from, Team team, double range, double height) {
        Location here = from.getLocation();
        Player nearest = null;
        double best = range;
        for (Gamer gamer : gamers.values()) {
            if (gamer.team == team || gamer.eliminated || gamer.respawning) {
                continue;
            }
            Player other = Bukkit.getPlayer(gamer.id);
            if (other == null || other.getGameMode() != GameMode.SURVIVAL || host.gameOf(gamer.id) != this
                    || !other.getWorld().equals(here.getWorld())) {
                continue;
            }
            Location there = other.getLocation();
            double across = flat(here, there);
            if (across <= best && Math.abs(there.getY() - here.getY()) <= height) {
                best = across;
                nearest = other;
            }
        }
        return nearest;
    }

    /**
     * A RagoBot at the enemy bed digs its way to it as the RagoBot of Rush Defense (the first block on
     * the line from its eyes to the bed, the time a player takes with its tools), and breaks it once
     * the bed is no longer shielded; one standing still on its way digs the placed block in front of it.
     */
    private void dig(LaneBot bot, Player body, Gamer gamer, long now) {
        Team enemy = enemyOf(bot.team);
        Block next = null;
        boolean bed = false;
        if (enemy != null && bot.step == 3 && enemy.bed && enemy.bedPoint() != null && !shielded(enemy)) {
            List<Block> halves = Instance.bedOf(enemy.bedPoint().blockIn(instance.world()));
            Location eye = body.getEyeLocation();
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
                    bed = true;
                    break;
                }
                if (next == null && instance.isPlaced(hit[0])) {
                    next = hit[0];
                }
            }
        }
        if (next == null && now - bot.stillSince > STILL_MILLIS) {
            next = inTheWay(body, goalOf(bot));
        }
        if (next == null) {
            bot.digging = null;
            return;
        }
        if (bed && items.bedLockLeft(enemy) > 0) {
            // a Bed Lock holds it: it waits
            return;
        }
        World world = instance.world();
        if (!next.equals(bot.digging)) {
            bot.digging = next;
            bot.digLeft = RushDefenseGame.bestDigTicks(next.getType(), body.getInventory().getContents());
        }
        bot.digLeft -= 5;
        world.playSound(next.getLocation(), RushDefenseGame.digSound(next.getType()), 0.6f, 0.8f);
        if (bot.digLeft > 0) {
            return;
        }
        bot.digging = null;
        bot.stillSince = now;
        if (bed) {
            botBreaksBed(enemy, gamer);
            return;
        }
        RushDefenseGame.playBreak(next);
        instance.restore(next);
    }

    /** The block a player placed in front of this RagoBot on its way to its goal (its feet, then its head), or null. */
    private Block inTheWay(Player body, Location goal) {
        if (goal == null) {
            return null;
        }
        Location here = body.getLocation();
        double dx = goal.getX() - here.getX();
        double dz = goal.getZ() - here.getZ();
        int sx = Math.abs(dx) >= Math.abs(dz) ? (int) Math.signum(dx) : 0;
        int sz = sx == 0 ? (int) Math.signum(dz) : 0;
        Block feet = here.getBlock();
        for (int up = 0; up <= 1; up++) {
            Block block = feet.getRelative(sx, up, sz);
            if (block.getType() != Material.AIR && instance.isPlaced(block)) {
                return block;
            }
        }
        return null;
    }

    /** A RagoBot broke this team's bed: no stats, the same news as a player's. */
    private void botBreaksBed(Team team, Gamer bot) {
        if (!team.bed) {
            return;
        }
        destroyBed(team);
        broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "BED DESTRUCTION > " + team.color.coloured() + " Bed" + ChatColor.GRAY
                + " was destroyed by " + bot.coloured() + ChatColor.GRAY + ", a RagoBot of the " + bot.team.color.coloured()
                + ChatColor.GRAY + " team!", null);
        for (Gamer other : gamers.values()) {
            Player player = Bukkit.getPlayer(other.id);
            if (player == null || bots.containsKey(other.id) || host.gameOf(other.id) != this) {
                continue;
            }
            player.playSound(player.getLocation(), Sound.ENDERDRAGON_GROWL, 1f, 1f);
            if (other.team == team) {
                player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "BED DESTROYED!", ChatColor.WHITE + "You will no longer respawn!");
            }
        }
        sidebars();
    }

    // --- The Towers ---------------------------------------------------------------------------------

    /** True if this team's Tower of this lane fell. */
    boolean fallen(Team team, int lane) {
        for (Tower tower : towers) {
            if (tower.team == team && tower.lane == lane) {
                return tower.fallen;
            }
        }
        return false;
    }

    /** This team's Towers standing. */
    int towersStanding(Team team) {
        int count = 0;
        for (Tower tower : towers) {
            if (tower.team == team && !tower.fallen) {
                count++;
            }
        }
        return count;
    }

    /** True while nobody may break this team's bed: its three Towers stand, and the shields are up. */
    boolean shielded(Team team) {
        return !shieldsDown && towersStanding(team) == BotLanesMap.LANES;
    }

    /** The damage a Tower takes in a second: its RagoBot attackers', and their players' only with them. */
    static int siege(int bots, int players, int botSiege, int playerSiege) {
        return bots <= 0 ? 0 : bots * botSiege + players * playerSiege;
    }

    /** The crystal of a Tower: the beacon on its deck. */
    private Block crystal(Tower tower) {
        return instance.world().getBlockAt(tower.centre.getBlockX(), BotLanesMap.DECK + 1, tower.centre.getBlockZ());
    }

    /** True if this place is in the ring of this Tower. */
    private boolean inRing(Tower tower, Location at) {
        return at.getWorld().equals(tower.centre.getWorld()) && flat(at, tower.centre) <= lanes.towerRadius
                && Math.abs(at.getY() - tower.centre.getY()) <= RING_HEIGHT;
    }

    /** Each second: each Tower standing takes its siege, and strikes. */
    private void towers(long now) {
        for (Tower tower : towers) {
            if (tower.fallen) {
                continue;
            }
            List<Player> botsIn = new ArrayList<>();
            List<Player> playersIn = new ArrayList<>();
            for (Gamer gamer : gamers.values()) {
                if (gamer.team == tower.team || gamer.eliminated || gamer.respawning) {
                    continue;
                }
                Player player = Bukkit.getPlayer(gamer.id);
                if (player == null || player.getGameMode() != GameMode.SURVIVAL || host.gameOf(gamer.id) != this
                        || !inRing(tower, player.getLocation())) {
                    continue;
                }
                (bots.containsKey(gamer.id) ? botsIn : playersIn).add(player);
            }
            int damage = siege(botsIn.size(), playersIn.size(), lanes.botSiege, lanes.playerSiege);
            if (damage > 0) {
                tower.health -= damage;
                Block crystal = crystal(tower);
                crystal.getWorld().playSound(crystal.getLocation(), Sound.ANVIL_LAND, 0.4f, 1.6f);
                if (now - tower.alertedAt > ALERT_COOLDOWN_MS) {
                    tower.alertedAt = now;
                    tell(tower.team, ChatColor.RED + "Your " + BotLanesMap.LANE_NAMES[tower.lane] + " Tower is under attack!",
                            Sound.NOTE_BASS);
                }
                if (tower.health <= 0) {
                    fall(tower, playersIn);
                    continue;
                }
            }
            if (--tower.boltIn <= 0) {
                Player target = nearest(tower, botsIn.isEmpty() ? playersIn : botsIn);
                if (target != null) {
                    bolt(tower, target);
                    tower.boltIn = lanes.boltSeconds;
                }
            }
            showHealth(tower);
        }
    }

    /** The one of these nearest the middle of the Tower, or null. */
    private static Player nearest(Tower tower, List<Player> players) {
        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player player : players) {
            double distance = flat(player.getLocation(), tower.centre);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    /** The Tower's bolt: a line of its colour from its crystal to the target, and its damage, with no push. */
    private void bolt(Tower tower, Player target) {
        Location from = crystal(tower).getLocation().add(0.5, 0.5, 0.5);
        Location to = target.getEyeLocation().subtract(0, 0.4, 0);
        org.bukkit.Color colour = tower.team.color.leather();
        float red = Math.max(0.001f, colour.getRed() / 255f);
        float green = colour.getGreen() / 255f;
        float blue = colour.getBlue() / 255f;
        double length = from.distance(to);
        int steps = Math.max(1, (int) Math.ceil(length / 0.4));
        org.bukkit.util.Vector step = to.toVector().subtract(from.toVector()).multiply(1.0 / steps);
        Location at = from.clone();
        for (int i = 0; i <= steps; i++) {
            at.getWorld().spigot().playEffect(at, Effect.COLOURED_DUST, 0, 0, red, green, blue, 1f, 0, 64);
            at.add(step);
        }
        from.getWorld().playSound(from, Sound.FIREWORK_BLAST, 0.8f, 1.4f);
        if (lanes.boltDamage <= 0) {
            return;
        }
        struckBy = tower.team.color;
        try {
            // a hurt with no source: no knockback at all (none is given, none invented)
            target.damage(lanes.boltDamage);
        } finally {
            struckBy = null;
        }
    }

    /** The Tower falls: its crystal goes dark, the team that took it is paid, its RagoBots of that lane go on, stronger. */
    private void fall(Tower tower, List<Player> takers) {
        tower.fallen = true;
        tower.health = 0;
        Block crystal = crystal(tower);
        instance.build(crystal, Material.COAL_BLOCK, (byte) 0);
        for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, 2, 0}}) {
            instance.build(crystal.getRelative(d[0], d[1], d[2]), Material.AIR, (byte) 0);
        }
        World world = crystal.getWorld();
        world.playEffect(crystal.getLocation().add(0.5, 0.5, 0.5), Effect.EXPLOSION_HUGE, 0);
        world.playSound(crystal.getLocation(), Sound.EXPLODE, 1.2f, 0.9f);
        if (tower.name != null) {
            tower.name.setCustomName(ChatColor.DARK_GRAY + "" + ChatColor.BOLD + BotLanesMap.LANE_NAMES[tower.lane]
                    .toUpperCase(Locale.ROOT) + " TOWER");
        }
        if (tower.bar != null) {
            tower.bar.setCustomName(ChatColor.GRAY + CROSS + " Fallen");
        }
        Team winners = enemyOf(tower.team);
        boolean firstDown = towersStanding(tower.team) == BotLanesMap.LANES - 1;
        broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "TOWER DESTROYED > " + tower.team.color.coloured() + " "
                + BotLanesMap.LANE_NAMES[tower.lane] + " Tower" + ChatColor.GRAY + " fell to the "
                + (winners == null ? "enemy" : winners.color.coloured()) + ChatColor.GRAY + " team!", Sound.ENDERDRAGON_GROWL);
        if (firstDown && !shieldsDown) {
            for (Gamer gamer : gamers.values()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player == null || bots.containsKey(gamer.id) || host.gameOf(gamer.id) != this) {
                    continue;
                }
                if (gamer.team == tower.team) {
                    player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "SHIELD DOWN!", ChatColor.WHITE + "Your bed can be broken now");
                } else {
                    player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "TOWER DOWN!", ChatColor.WHITE
                            + "Their bed can be broken now");
                }
            }
        }
        for (Player taker : takers) {
            towersTaken.merge(taker.getUniqueId(), 1, Integer::sum);
        }
        if (winners != null && lanes.goldPerTower > 0) {
            for (UUID member : winners.members) {
                Gamer gamer = gamers.get(member);
                Player player = Bukkit.getPlayer(member);
                if (gamer == null || player == null || gamer.eliminated || host.gameOf(member) != this) {
                    continue;
                }
                pay(player, lanes.goldPerTower, "Tower");
            }
        }
        for (LaneBot bot : bots.values()) {
            if (bot.team != tower.team && bot.lane == tower.lane) {
                // the elite of the lane: the skill of the parties' RagoBot, on to the Gate
                plugin.lobby().botSkill(bot.id, true);
            }
        }
        sidebars();
    }

    /** The health over a Tower: green, then yellow, then red. */
    static String healthText(int health, int max) {
        ChatColor colour = health * 3 > max * 2 ? ChatColor.GREEN : health * 3 > max ? ChatColor.YELLOW : ChatColor.RED;
        return colour + HEART + " " + Math.max(0, health) + ChatColor.GRAY + "/" + max;
    }

    private void showHealth(Tower tower) {
        if (tower.bar != null && tower.shown != tower.health) {
            tower.shown = tower.health;
            tower.bar.setCustomName(healthText(tower.health, lanes.towerHealth));
        }
    }

    /** Gold for a player, in their inventory (at their feet if full), and the line that says why. */
    private static void pay(Player player, int gold, String why) {
        for (ItemStack left : player.getInventory().addItem(new ItemStack(Material.GOLD_INGOT, gold)).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
        player.sendMessage(ChatColor.GOLD + "+" + gold + " Gold" + ChatColor.GRAY + " (" + why + ")");
        ding(player);
    }

    /** A line for the players of this team still in the game. */
    private void tell(Team team, String line, Sound sound) {
        for (UUID member : team.members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null && host.gameOf(member) == this) {
                player.sendMessage(line);
                if (sound != null) {
                    player.playSound(player.getLocation(), sound, 0.8f, 1f);
                }
            }
        }
    }

    // --- Every second -------------------------------------------------------------------------------

    @Override
    void everySecond() {
        long now = System.currentTimeMillis();
        if (waveAt(seconds, lanes.firstWaveSeconds, lanes.waveSeconds)) {
            wave();
        }
        orders(now);
        towers(now);
        if (seconds % REFRESH_SECONDS == 0) {
            for (LaneBot bot : new ArrayList<>(bots.values())) {
                Player body = Bukkit.getPlayer(bot.id);
                Gamer gamer = gamers.get(bot.id);
                if (body == null || gamer == null) {
                    continue;
                }
                if (bot.lane < 0) {
                    // told to wait on: the lobby sends away a RagoBot of a game left without orders
                    plugin.lobby().botTarget(bot.id, null);
                } else if (!gamer.respawning) {
                    topUpWool(body, gamer);
                }
            }
        }
    }

    @Override
    void events() {
        int[] times = rules.times(times());
        if (seconds >= times[5]) {
            timeUp();
            return;
        }
        if (!shieldsDown && seconds >= lanes.shieldsDown) {
            shieldsDown = true;
            broadcast(ChatColor.RED + "" + ChatColor.BOLD + "Shields down! " + ChatColor.YELLOW
                    + "Every bed can be broken now, Towers or not.", Sound.ENDERDRAGON_GROWL);
            title(ChatColor.RED + "" + ChatColor.BOLD + "SHIELDS DOWN", ChatColor.WHITE + "Every bed can be broken now");
        }
        super.events();
    }

    /** The time is up: the team with more Towers standing wins, else a draw. */
    private void timeUp() {
        Team winner = timeUpWinner();
        if (winner == null) {
            broadcast(ChatColor.YELLOW + "Time is up, as many Towers standing on both sides: the game ends in a draw.",
                    Sound.NOTE_BASS);
        } else {
            broadcast(ChatColor.YELLOW + "Time is up: the " + winner.color.coloured() + ChatColor.YELLOW
                    + " team wins with more Towers standing.", Sound.LEVEL_UP);
        }
        end(winner);
    }

    /** The team with the most Towers standing, among those still in the game; null if tied. */
    Team timeUpWinner() {
        Team best = null;
        int most = -1;
        boolean tied = false;
        for (Team team : teams) {
            boolean in = false;
            for (UUID member : team.members) {
                Gamer gamer = gamers.get(member);
                if (gamer != null && !gamer.eliminated) {
                    in = true;
                    break;
                }
            }
            if (!in) {
                continue;
            }
            int count = towersStanding(team);
            if (count > most) {
                most = count;
                best = team;
                tied = false;
            } else if (count == most) {
                tied = true;
            }
        }
        return tied ? null : best;
    }

    // --- Deaths, beds, blocks -----------------------------------------------------------------------

    @Override
    void kill(Player victim, Player killer, boolean voidDeath) {
        LaneBot bot = bots.get(victim.getUniqueId());
        if (bot == null) {
            super.kill(victim, killer, voidDeath);
            return;
        }
        Gamer gamer = gamers.get(bot.id);
        if (gamer == null || phase != Phase.PLAYING || gamer.respawning || bot.lane < 0) {
            if (voidDeath) {
                victim.setFallDistance(0f);
                victim.teleport(watchPoint());
            }
            return;
        }
        Gamer author = killer == null ? null : gamers.get(killer.getUniqueId());
        if (author == null && gamer.lastDamager != null && System.currentTimeMillis() - gamer.lastDamageAt < CREDIT_MS) {
            author = gamers.get(gamer.lastDamager);
        }
        if (author != null && author.team == gamer.team) {
            author = null;
        }
        recall(bot);
        if (author == null || bots.containsKey(author.id)) {
            return;
        }
        botsSlain.merge(author.id, 1, Integer::sum);
        Player slayer = Bukkit.getPlayer(author.id);
        if (slayer != null && host.gameOf(author.id) == this) {
            if (lanes.goldPerBot > 0) {
                pay(slayer, lanes.goldPerBot, "RagoBot slain");
            } else {
                ding(slayer);
            }
        }
    }

    @Override
    String how(Gamer victim, Gamer author, boolean voidDeath) {
        if (author == null && struckBy != null && !voidDeath) {
            return " was struck down by the " + struckBy.coloured() + ChatColor.GRAY + " Tower.";
        }
        return super.how(victim, author, voidDeath);
    }

    /** A RagoBot's slayer gets the gold of the game, not the RagoBot's (it has none); a RagoBot takes nothing from a player. */
    @Override
    void loot(Player victim, Player killer) {
        if (bots.containsKey(killer.getUniqueId()) || bots.containsKey(victim.getUniqueId())) {
            return;
        }
        super.loot(victim, killer);
    }

    @Override
    void breakBed(Player breaker, Team team) {
        if (bots.containsKey(breaker.getUniqueId())) {
            Gamer gamer = gamers.get(breaker.getUniqueId());
            if (gamer != null && !shielded(team)) {
                botBreaksBed(team, gamer);
            }
            return;
        }
        if (shielded(team)) {
            breaker.sendMessage(ChatColor.RED + "This bed is shielded while its three Towers stand: take a Tower first!");
            breaker.playSound(breaker.getLocation(), Sound.VILLAGER_NO, 1f, 1f);
            return;
        }
        super.breakBed(breaker, team);
    }

    @Override
    String cannotBuildAt(Block block) {
        String why = super.cannotBuildAt(block);
        if (why != null) {
            return why;
        }
        for (Tower tower : towers) {
            if (onTower(tower.centre, block.getX(), block.getY(), block.getZ())) {
                return "You can't build on a Tower!";
            }
        }
        return null;
    }

    /** True if no block may go there: the middle of a Tower's arch, from its floor to over its crystal. */
    static boolean onTower(Location centre, int x, int y, int z) {
        double dx = x + 0.5 - centre.getX();
        double dz = z + 0.5 - centre.getZ();
        return dx * dx + dz * dz <= TOWER_NO_BUILD * TOWER_NO_BUILD && y >= BotLanesMap.FLOOR
                && y <= BotLanesMap.DECK + 4;
    }

    /** The RagoBots take nothing from the ground: the generators are the players'. */
    @Override
    boolean refusesPickup(Player player, Item item) {
        return bots.containsKey(player.getUniqueId()) || super.refusesPickup(player, item);
    }

    /** A RagoBot that left the server (dismissed, or sent away by the lobby): forgotten, nothing said. */
    @Override
    void leave(Player player, boolean toLobby) {
        LaneBot bot = bots.remove(player.getUniqueId());
        if (bot != null) {
            gamers.remove(bot.id);
            host.release(bot.id, this);
            return;
        }
        super.leave(player, toLobby);
    }

    @Override
    void stopTasks() {
        super.stopTasks();
        summoning = null;
        for (LaneBot bot : new ArrayList<>(bots.values())) {
            dismiss(bot);
        }
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        for (Tower tower : towers) {
            if (tower.name != null) {
                tower.name.remove();
                tower.name = null;
            }
            if (tower.bar != null) {
                tower.bar.remove();
                tower.bar = null;
            }
        }
    }

    // --- The sidebar and the end --------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        if (phase == Phase.STARTING) {
            lines.add(ChatColor.WHITE + "Starting...");
        } else {
            lines.add(nextEvent());
            lines.add(ChatColor.WHITE + "Next Wave: " + ChatColor.AQUA
                    + clock(nextWaveIn(seconds, lanes.firstWaveSeconds, lanes.waveSeconds)));
        }
        lines.add("");
        for (Team team : teams) {
            int alive = 0;
            for (UUID member : team.members) {
                Gamer gamer = gamers.get(member);
                if (gamer != null && !gamer.eliminated) {
                    alive++;
                }
            }
            String state = team.bed ? ChatColor.GREEN + CHECK : alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS;
            StringBuilder marks = new StringBuilder();
            for (int lane = 0; lane < BotLanesMap.LANES; lane++) {
                marks.append(fallen(team, lane) ? ChatColor.DARK_GRAY : ChatColor.GREEN).append(TOWER);
            }
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + state + " " + marks
                    + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        lines.add(ChatColor.WHITE + "RagoBots Slain: " + ChatColor.GREEN + botsSlain.getOrDefault(viewer.id, 0));
        lines.add(ChatColor.WHITE + "Final Kills: " + ChatColor.GREEN + viewer.finalKills);
        return lines;
    }

    /** The next timed event and when, the shields among them. */
    private String nextEvent() {
        int[] times = rules.times(times());
        String[] names = {"Diamond II", "Emerald II", "Diamond III", "Emerald III", "Bed Gone", "Game End"};
        String name = "Game End";
        int when = Integer.MAX_VALUE;
        for (int i = 0; i < times.length && i < names.length; i++) {
            if (times[i] > seconds && times[i] < when) {
                when = times[i];
                name = names[i];
            }
        }
        if (!shieldsDown && lanes.shieldsDown > seconds && lanes.shieldsDown < when) {
            when = lanes.shieldsDown;
            name = "Shields Down";
        }
        return when == Integer.MAX_VALUE ? ChatColor.WHITE + name : ChatColor.WHITE + name + " in " + ChatColor.GREEN + clock(when - seconds);
    }

    @Override
    List<String> endBoard() {
        List<String> lines = new ArrayList<>(super.endBoard());
        StringBuilder standing = new StringBuilder(ChatColor.GRAY + "  Towers standing:");
        for (Team team : teams) {
            standing.append(" ").append(team.color.coloured()).append(ChatColor.WHITE).append(" ").append(towersStanding(team));
        }
        lines.add(standing.toString());
        return lines;
    }

    @Override
    String summaryLine(Gamer gamer) {
        return ChatColor.GRAY + "  You: " + gamer.kills + " kills, " + gamer.finalKills + " final kills, " + gamer.beds
                + " beds, " + botsSlain.getOrDefault(gamer.id, 0) + " RagoBots slain, " + towersTaken.getOrDefault(gamer.id, 0)
                + " Towers taken";
    }
}
