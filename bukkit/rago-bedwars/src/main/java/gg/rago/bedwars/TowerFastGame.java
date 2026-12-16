package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.Vector;

/**
 * Tower Fast (Abel, 12/12: « Intégrer un mod Tower Fast comme Seaven Games mais jouable en 1v1 et
 * double »): the TowerFast of Seaven Games, played there in 4v4 only, in 1v1 and 2v2, on its own map
 * made by the plugin ({@link TowerFastMap}). Two bases face to face, each with its pool (a dry pit
 * where the bed of the team would be) behind a wall of cobwebs, joined through the middle by a bridge,
 * two high walkways and ramps between them. A player who drops into the pool of the other team scores
 * a point for their team and goes back to their spawn, as they are; one who falls into their own pool
 * goes back to their spawn too, without a point. Nobody places a block in a pool or over it, and nobody
 * builds higher than the build limit of the map, a few blocks over the bases (the anti-tower). A
 * cobweb of the walls may be cut (a sword cuts one at once): it grows back
 * {@value #WEB_REGROW_SECONDS} seconds later, once its place is empty again.
 *
 * <p>No bed: a death is never the last, the player comes back {@value BedFightGame#RESPAWN_SECONDS}
 * seconds later at most with the kit of Tower Fast again (the lobby's kit editor; else
 * {@link #TOWER_KIT}: a stone sword, 4 golden apples, 64 bricks and an iron pickaxe), no enchantment, in
 * leather armour of the team's colour, each item where they had put it. A kill gives the killer
 * tower-fast.briques-par-kill bricks and the golden apples of the victim, one at least; a golden apple
 * appears on the gold of the middle every tower-fast.pomme-milieu-secondes seconds, while none lies
 * there. The first team to its points wins (tower-fast.points-victoire-1v1, -equipes in 2v2), else
 * the team ahead at tower-fast.minutes-max minutes, else it is a draw. Main thread only.
 */
final class TowerFastGame extends BedFightGame {

    /** The kit of TowerFast when the lobby has none for the mode: the materials, with their amount. */
    static final String[] TOWER_KIT = {"STONE_SWORD", "GOLDEN_APPLE 4", "BRICK 64", "IRON_PICKAXE"};
    /** The golden apples a kill gives at least, whatever the victim had. */
    static final int APPLES_PER_KILL = 1;
    /** A golden apple of the middle lies there while one is this close to its point. */
    static final double APPLE_THERE = 1.5;
    /** A cobweb of the walls grows back this many seconds after it was cut, once nobody and nothing is in its place. */
    static final int WEB_REGROW_SECONDS = 8;
    /** Half the width of a player and their height, to know if one stands in the place of a cobweb. */
    private static final double PLAYER_HALF = 0.3;
    private static final double PLAYER_HEIGHT = 1.8;

    private final BedwarsSettings.TowerFastRules rules;
    /** The points of each team. */
    private final int[] points;
    /** The points a team needs to win this game. */
    private final int toWin;
    /** The names floating over the pools and the middle. */
    private final List<ArmorStand> labels = new ArrayList<>();
    /** The cobwebs of the walls cut, by place ({@link Instance#key}), with the second of play they were cut at. */
    private final Map<Long, Integer> cutWebs = new HashMap<>();

    TowerFastGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.rules = settings.towerFast();
        this.points = new int[teams.size()];
        this.toWin = rules.pointsToWin(teamSize());
    }

    // --- What Tower Fast changes ----------------------------------------------------------------

    /** No bed at all, the pools are the goals: a bed on a bed point of the map goes. */
    @Override
    void removeUnusedBeds() {
        World world = instance.world();
        for (BedwarsMap.Team team : instance.map().teams().values()) {
            if (team.bed != null) {
                for (Block half : Instance.bedOf(team.bed.blockIn(world))) {
                    half.setType(Material.AIR, false);
                }
            }
        }
        for (Team team : teams) {
            team.bed = false;
        }
    }

    /** No defense to free: the names over the pools, and over the middle where the golden apples appear. */
    @Override
    void setUp() {
        World world = instance.world();
        for (Team team : teams) {
            MapPoint pool = team.bedPoint();
            if (pool == null) {
                continue;
            }
            Location over = new Location(world, pool.blockX() + 0.5, pool.blockY() + 1.6, pool.blockZ() + 0.5);
            labels.add(label(over, team.color.chat() + "" + ChatColor.BOLD + team.color.displayName().toUpperCase(Locale.ROOT)
                    + " POOL"));
            labels.add(label(over.clone().subtract(0, 0.3, 0), ChatColor.YELLOW + "Drop in to score"));
        }
        Location middle = middle();
        if (middle != null && rules.midAppleSeconds > 0) {
            labels.add(label(middle.clone().add(0, 1.6, 0), ChatColor.GOLD + "" + ChatColor.BOLD + "GOLDEN APPLE"));
            labels.add(label(middle.clone().add(0, 1.3, 0), ChatColor.YELLOW + "every " + rules.midAppleSeconds + " s"));
        }
    }

    @Override
    Team bedTeam(Block block) {
        return null;
    }

    /** A death is never the last: everyone comes back while the game is on. */
    @Override
    boolean finalDeath(Gamer gamer) {
        return false;
    }

    @Override
    boolean finalKillsCounted() {
        return false;
    }

    /**
     * Leather armour of the team's colour and the kit of Tower Fast, at each life, each item where
     * the player had put it: no Efficiency on the pickaxe (the kit of TowerFast).
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        gamer.armor = 0;
        wearArmor(player, gamer);
        ItemStack[] kit = lobbyKit(player, gamer);
        if (kit == null) {
            kit = items(TOWER_KIT);
            for (int i = 0; i < kit.length; i++) {
                kit[i] = kitItem(kit[i], gamer);
            }
        }
        inventory.setContents(arranged(kit, layouts.get(gamer.id)));
        // the new items of the mode (objets-speciaux.<item>.jeux), one of each at each life
        giveItems(player, gamer, true);
        player.updateInventory();
    }

    /** The killer's reward: tower-fast.briques-par-kill bricks and the golden apples of the victim, one at least. */
    @Override
    void loot(Player victim, Player killer) {
        int apples = applesOf(victim.getInventory().getContents());
        List<String> got = new ArrayList<>();
        if (rules.bricksPerKill > 0) {
            give(killer, new ItemStack(Material.BRICK, rules.bricksPerKill));
            got.add(rules.bricksPerKill + " bricks");
        }
        give(killer, new ItemStack(Material.GOLDEN_APPLE, apples));
        got.add(apples + (apples == 1 ? " golden apple" : " golden apples"));
        killer.sendMessage(ChatColor.GOLD + "+" + String.join(ChatColor.GOLD + ", +", got));
    }

    /** The golden apples a kill gives: those of the victim (not the enchanted ones), {@value #APPLES_PER_KILL} at least. */
    static int applesOf(ItemStack[] contents) {
        int apples = 0;
        for (ItemStack item : contents) {
            if (item != null && item.getType() == Material.GOLDEN_APPLE && item.getDurability() == 0) {
                apples += item.getAmount();
            }
        }
        return Math.max(APPLES_PER_KILL, apples);
    }

    /** Into the player's inventory, or at their feet when it is full. */
    private static void give(Player player, ItemStack item) {
        for (ItemStack left : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }

    /** The map's rules, and never a block in a pool or over it. */
    @Override
    String cannotBuildAt(Block block) {
        String refused = super.cannotBuildAt(block);
        if (refused != null) {
            return refused;
        }
        for (Team team : teams) {
            MapPoint pool = team.bedPoint();
            if (pool != null && TowerFastMap.overPool(block.getX(), block.getY(), block.getZ(), pool)) {
                return "You can't place blocks in or over a pool!";
            }
        }
        return null;
    }

    /**
     * The cobwebs of the walls in front of the pools may be cut (the rollback puts them back), and
     * grow back {@value #WEB_REGROW_SECONDS} seconds later ({@link #regrowWebs}); the rest of the map as in any game.
     */
    @Override
    boolean breaksMap(Block block) {
        if (block.getType() == Material.WEB && TowerFastMap.wallWeb(block.getX(), block.getY(), block.getZ())) {
            cutWebs.put(Instance.key(block.getX(), block.getY(), block.getZ()), seconds);
            return true;
        }
        return super.breaksMap(block);
    }

    /**
     * The cobwebs cut {@value #WEB_REGROW_SECONDS} seconds ago or more grow back, each where its place is
     * empty and no player stands in it (a brick put there keeps it away until it is broken).
     */
    private void regrowWebs() {
        if (cutWebs.isEmpty()) {
            return;
        }
        World world = instance.world();
        Iterator<Map.Entry<Long, Integer>> cuts = cutWebs.entrySet().iterator();
        while (cuts.hasNext()) {
            Map.Entry<Long, Integer> cut = cuts.next();
            if (!regrows(cut.getValue(), seconds)) {
                continue;
            }
            long key = cut.getKey();
            Block block = world.getBlockAt(Instance.xOf(key), Instance.yOf(key), Instance.zOf(key));
            if (block.getType() != Material.AIR || someoneIn(world, block)) {
                continue;
            }
            block.setType(Material.WEB, false);
            cuts.remove();
        }
    }

    /** True if a cobweb cut at this second of play grows back at this one. */
    static boolean regrows(int cutAt, int now) {
        return now - cutAt >= WEB_REGROW_SECONDS;
    }

    /** True if a player in this world, not watching, stands in this block. */
    private static boolean someoneIn(World world, Block block) {
        for (Player player : world.getPlayers()) {
            Location at = player.getLocation();
            if (player.getGameMode() != GameMode.SPECTATOR
                    && inBlock(at.getX(), at.getY(), at.getZ(), block.getX(), block.getY(), block.getZ())) {
                return true;
            }
        }
        return false;
    }

    /** True if a player whose feet are at (x, y, z) is partly in the block at (bx, by, bz). */
    static boolean inBlock(double x, double y, double z, int bx, int by, int bz) {
        return x + PLAYER_HALF > bx && x - PLAYER_HALF < bx + 1 && z + PLAYER_HALF > bz && z - PLAYER_HALF < bz + 1
                && y + PLAYER_HEIGHT > by && y < by + 1;
    }

    // --- The pools ------------------------------------------------------------------------------

    /** Who is down in a pool, four times a second: a point in the other team's, back home from one's own. */
    @Override
    void quarter() {
        for (Gamer gamer : new ArrayList<>(gamers.values())) {
            if (phase != Phase.PLAYING) {
                return;
            }
            Player player = alive(gamer);
            if (player == null) {
                continue;
            }
            Location at = player.getLocation();
            for (Team team : teams) {
                MapPoint pool = team.bedPoint();
                if (pool == null || !TowerFastMap.inPool(at.getX(), at.getY(), at.getZ(), pool)) {
                    continue;
                }
                if (team == gamer.team) {
                    home(player, gamer);
                    player.sendMessage(ChatColor.GRAY + "That is your own pool: back to your spawn.");
                } else {
                    scored(player, gamer, team);
                }
                break;
            }
        }
    }

    /** The player of this gamer while they play in this game, alive: not dead, not gone, not watching. */
    private Player alive(Gamer gamer) {
        if (gamer.eliminated || gamer.respawning || !present(gamer)) {
            return null;
        }
        Player player = Bukkit.getPlayer(gamer.id);
        return player == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR ? null : player;
    }

    /** A point to the scorer's team, the scorer back home; the end once the team has its points. */
    private void scored(Player player, Gamer gamer, Team pool) {
        int index = teams.indexOf(gamer.team);
        points[index]++;
        broadcast(gamer.coloured() + ChatColor.YELLOW + " dropped into the " + pool.color.coloured() + ChatColor.YELLOW
                + " pool and scores! " + score(), Sound.LEVEL_UP);
        home(player, gamer);
        sidebars();
        if (points[index] >= toWin) {
            end(gamer.team);
            return;
        }
        for (Gamer other : gamers.values()) {
            Player them = Bukkit.getPlayer(other.id);
            if (them != null && host.gameOf(other.id) == this) {
                them.sendTitle(other.team == gamer.team ? ChatColor.GOLD + "" + ChatColor.BOLD + "POINT!"
                        : ChatColor.RED + "" + ChatColor.BOLD + "POINT LOST", score());
            }
        }
    }

    /** Back on their spawn, as they are (items, health), the two blocks of the spawn cleared. */
    private void home(Player player, Gamer gamer) {
        Location spawn = spawnOf(gamer);
        Block feet = spawn.getBlock();
        for (Block block : new Block[] {feet, feet.getRelative(BlockFace.UP)}) {
            if (block.getType() != Material.AIR) {
                block.setType(Material.AIR);
            }
        }
        player.setFallDistance(0f);
        player.setVelocity(new Vector());
        player.teleport(spawn);
    }

    // --- The clock and the middle ---------------------------------------------------------------

    /** No bed to lose: the team ahead at tower-fast.minutes-max minutes of play wins, else a draw. */
    @Override
    void events() {
        int limit = rules.maxMinutes * 60;
        if (seconds == limit - 60) {
            broadcast(ChatColor.YELLOW + "One minute left.", Sound.NOTE_STICKS);
        } else if (seconds >= limit) {
            Team ahead = ahead();
            broadcast(ChatColor.YELLOW + (ahead == null ? "Time is up: the game ends in a draw."
                    : "Time is up: " + ahead.color.coloured() + ChatColor.YELLOW + " is ahead and wins."), Sound.NOTE_BASS);
            end(ahead);
        }
    }

    /**
     * The cobwebs cut long enough ago grow back; a golden apple on the gold of the middle every
     * tower-fast.pomme-milieu-secondes seconds, while none lies there.
     */
    @Override
    void everySecond() {
        regrowWebs();
        if (!applesDueAt(rules.midAppleSeconds, seconds)) {
            return;
        }
        Location middle = middle();
        if (middle == null) {
            return;
        }
        for (Item item : middle.getWorld().getEntitiesByClass(Item.class)) {
            if (item.getItemStack().getType() == Material.GOLDEN_APPLE
                    && item.getLocation().distanceSquared(middle) < APPLE_THERE * APPLE_THERE) {
                return;
            }
        }
        Item apple = middle.getWorld().dropItem(middle, new ItemStack(Material.GOLDEN_APPLE));
        apple.setVelocity(new Vector());
    }

    /** True if a golden apple appears in the middle at this second of play, one every this many seconds (0: never). */
    static boolean applesDueAt(int every, int seconds) {
        return every > 0 && seconds > 0 && seconds % every == 0;
    }

    /** Over the middle of the map, halfway between the two pools, at the height where the players stand. */
    private Location middle() {
        if (teams.size() < 2 || teams.get(0).bedPoint() == null || teams.get(1).bedPoint() == null) {
            return null;
        }
        MapPoint one = teams.get(0).bedPoint();
        MapPoint other = teams.get(1).bedPoint();
        return new Location(instance.world(), Math.floor((one.blockX() + other.blockX()) / 2.0) + 0.5, one.blockY() + 0.2,
                Math.floor((one.blockZ() + other.blockZ()) / 2.0) + 0.5);
    }

    private void removeLabels() {
        for (ArmorStand label : labels) {
            label.remove();
        }
        labels.clear();
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        removeLabels();
        cutWebs.clear();
    }

    // --- Points ---------------------------------------------------------------------------------

    /** The team ahead in points, or null when they are level. */
    private Team ahead() {
        int index = ahead(points);
        return index < 0 ? null : teams.get(index);
    }

    /** The index of the team ahead in these points, or -1 when the best are level. */
    static int ahead(int[] points) {
        int best = -1;
        boolean level = false;
        for (int i = 0; i < points.length; i++) {
            if (best < 0 || points[i] > points[best]) {
                best = i;
                level = false;
            } else if (points[i] == points[best]) {
                level = true;
            }
        }
        return level ? -1 : best;
    }

    /** "Red 2 - 1 Blue". */
    private String score() {
        if (teams.size() == 2) {
            return teams.get(0).color.coloured() + " " + teams.get(0).color.chat() + points[0] + ChatColor.GRAY + " - "
                    + teams.get(1).color.chat() + points[1] + " " + teams.get(1).color.coloured();
        }
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < teams.size(); i++) {
            parts.add(teams.get(i).color.chat() + "" + points[i]);
        }
        return String.join(ChatColor.GRAY + " - ", parts);
    }

    /** The other team: the one whose pool this one goes for. */
    private Team enemyOf(Team team) {
        return teams.get((teams.indexOf(team) + 1) % teams.size());
    }

    /** "GO!", and the pool to drop into under it. */
    @Override
    void started() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.YELLOW + "Drop into the "
                        + enemyOf(gamer.team).color.coloured() + ChatColor.YELLOW + " pool");
            }
        }
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + ": you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team. Drop into the " + enemyOf(gamer.team).color.coloured()
                + ChatColor.GREEN + " pool, the pit in the middle of their base, to score; first to " + toWin + " points.");
        player.sendMessage(ChatColor.GRAY + "A wall of cobwebs guards each pool: cut through it with your sword (it grows back),"
                + " take one of its two doors, or drop in behind it from the ramparts. The bridge is quick, the walkways go"
                + " high, the ramps join them.");
        player.sendMessage(ChatColor.GRAY + "No bed: you come back after a death with your kit (edit it in the lobby). A kill"
                + " gives you " + rules.bricksPerKill + " bricks and the golden apples of the victim. Nobody builds in or over"
                + " a pool, and the build limit is low: no tower to the sky. /spawn takes you back to the lobby.");
    }

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.WHITE + "Time left: " + ChatColor.GREEN + clock(Math.max(0, rules.maxMinutes * 60 - seconds)));
        lines.add(ChatColor.WHITE + "First to " + ChatColor.GREEN + toWin + ChatColor.WHITE + " points");
        lines.add("");
        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + ChatColor.GREEN + points[i]
                    + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        return lines;
    }
}
