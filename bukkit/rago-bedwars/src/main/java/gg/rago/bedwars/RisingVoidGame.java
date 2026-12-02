package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Rising Void (Abel, 2/12: « bien, à peaufiner »), 1v1, 2v2 or 1v1v1v1, on the island of
 * {@link RisingVoidMap}: one life each. After a calm (rising-void.calme-secondes), the void rises
 * by one block every rising-void.montee-secondes seconds: the layer it eats next turns to red glass
 * a few seconds before, then goes, the players' blocks with it; who is under it falls. The players
 * climb on their own wool, given a little at a time (rising-void.laine-donnee every
 * laine-secondes, up to laine-max): no endless stack, each block counts. Every coffre-secondes a
 * supply chest comes on a platform above the highest player (an ender pearl, a fireball or a Jump
 * potion, and wool). Every point-secondes, the highest player wins a point for their team. The last
 * team standing wins; at duree-secondes, the most points. Main thread only.
 */
final class RisingVoidGame extends BedwarsGame {

    private static final String[] LOOT = {"ender_pearl", "fireball", "jump"};
    private static final String CROSS = "✘";

    private final BedwarsSettings.RisingVoidRules voidRules;
    /** The highest layer the void has eaten: under it, everything is gone. */
    int voidTop = RisingVoidMap.BOTTOM - 1;
    /** The points of each team: one each time a player of it was the highest. */
    final Map<Team, Integer> points = new LinkedHashMap<>();
    /** The supply chests, by the key of their block. */
    private final Map<Long, Inventory> supplies = new HashMap<>();

    RisingVoidGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.voidRules = plugin.settings().risingVoid();
        for (Team team : teams) {
            points.put(team, 0);
        }
    }

    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** Blocks go everywhere in the arena, on the spawns too: everyone climbs from where they stand. */
    @Override
    boolean protectsSpawns() {
        return false;
    }

    /** A fall on the island does not hurt: only the void kills. */
    @Override
    boolean fallDamage() {
        return false;
    }

    /** No bed: one life. */
    @Override
    void setUp() {
        for (Team team : teams) {
            team.bed = false;
        }
    }

    @Override
    boolean finalDeath(Gamer gamer) {
        return true;
    }

    /** Nobody builds out of the arena: the void would not eat it. */
    @Override
    String cannotBuildAt(Block block) {
        if (!RisingVoidMap.inArena(block.getX(), block.getZ())) {
            return "You can't build out of the arena!";
        }
        return super.cannotBuildAt(block);
    }

    /** Under the void, a player is dead. */
    @Override
    double fallLine() {
        return Math.max(voidTop + 1, instance.map().voidY());
    }

    /** The dead watch from above the void, wherever it is. */
    @Override
    Location watchPoint() {
        Location point = super.watchPoint();
        point.setY(Math.max(point.getY(), voidTop + 20));
        return point;
    }

    /** A wooden sword, shears, leather armour, and the wool of the start. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        gamer.shears = true;
        bedwarsKit(player, gamer);
        if (voidRules.woolStart > 0) {
            give(player, gamer, wool(gamer, voidRules.woolStart), ShopItem.Category.BLOCKS);
        }
        player.updateInventory();
    }

    private static ItemStack wool(Gamer gamer, int amount) {
        return new ItemStack(Material.WOOL, amount, gamer.team.color.woolData());
    }

    // --- The void, the wool, the chests, the points ------------------------------------------------

    @Override
    void events() {
        int t = seconds;
        if (warnsAt(voidRules, t)) {
            warn(voidTop + 1);
        }
        if (risesAt(voidRules, t)) {
            if (t == voidRules.calm) {
                broadcast(ChatColor.RED + "" + ChatColor.BOLD + "The void rises! " + ChatColor.GRAY + "One block every "
                        + voidRules.rise + " seconds: climb!", Sound.ENDERDRAGON_GROWL);
            }
            rise();
        }
        if (t > 0 && t % voidRules.woolEvery == 0) {
            giveWool();
        }
        if (t > 0 && t % voidRules.chest == 0) {
            supplyChest();
        }
        if (t > 0 && t % voidRules.point == 0) {
            scorePoint();
        }
        if (t == voidRules.duration - 60) {
            broadcast(ChatColor.YELLOW + "One minute left: then the most points win.", Sound.NOTE_PLING);
        }
        if (t >= voidRules.duration) {
            Team leader = RoundsBedFightGame.leader(points);
            broadcast(ChatColor.YELLOW + "Time is up: " + (leader == null ? "as many points, nobody wins."
                    : leader.color.coloured() + ChatColor.YELLOW + " has the most points!"), null);
            end(leader);
        }
    }

    @Override
    void everySecond() {
        int next = secondsToRise(voidRules, seconds);
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && present(gamer)) {
                player.setLevel(next);
            }
        }
    }

    /** True if the void rises at this second of the game: at the end of the calm, then every rise. */
    static boolean risesAt(BedwarsSettings.RisingVoidRules rules, int second) {
        return second >= rules.calm && (second - rules.calm) % rules.rise == 0;
    }

    /** True if the next layer turns red at this second: warning seconds before it goes. */
    static boolean warnsAt(BedwarsSettings.RisingVoidRules rules, int second) {
        return rules.warning > 0 && risesAt(rules, second + rules.warning);
    }

    /** The seconds before the void rises next (0: now). */
    static int secondsToRise(BedwarsSettings.RisingVoidRules rules, int second) {
        if (second <= rules.calm) {
            return rules.calm - second;
        }
        int since = (second - rules.calm) % rules.rise;
        return since == 0 ? 0 : rules.rise - since;
    }

    /** The layer the void eats next, in red glass: who stands on it must climb. */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to set a block with its data
    private void warn(int y) {
        World world = instance.world();
        for (int x = -RisingVoidMap.ARENA; x <= RisingVoidMap.ARENA; x++) {
            for (int z = -RisingVoidMap.ARENA; z <= RisingVoidMap.ARENA; z++) {
                Block block = world.getBlockAt(x, y, z);
                if (block.getType() == Material.AIR || block.getType() == Material.CHEST) {
                    continue;
                }
                if (instance.isPlaced(block)) {
                    block.setTypeIdAndData(Material.STAINED_GLASS.getId(), (byte) 14, false);
                } else {
                    instance.build(block, Material.STAINED_GLASS, (byte) 14);
                }
            }
        }
    }

    /** The void eats one more layer: its blocks go, the players' with them; who is under it falls. */
    private void rise() {
        voidTop++;
        World world = instance.world();
        for (int x = -RisingVoidMap.ARENA; x <= RisingVoidMap.ARENA; x++) {
            for (int z = -RisingVoidMap.ARENA; z <= RisingVoidMap.ARENA; z++) {
                Block block = world.getBlockAt(x, voidTop, z);
                if (block.getType() == Material.AIR) {
                    continue;
                }
                supplies.remove(Instance.key(x, voidTop, z));
                if (instance.isPlaced(block)) {
                    instance.restore(block);
                }
                if (block.getType() != Material.AIR) {
                    instance.build(block, Material.AIR, (byte) 0);
                }
            }
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && present(gamer) && !gamer.eliminated) {
                player.playSound(player.getLocation(), Sound.FIZZ, 0.6f, 0.8f);
            }
        }
    }

    /** Some wool to each player still in the game, up to the most they may hold. */
    private void giveWool() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            int given = woolToGive(voidRules, countWool(player));
            if (given > 0) {
                give(player, gamer, wool(gamer, given), ShopItem.Category.BLOCKS);
                player.updateInventory();
            }
        }
    }

    /** The wool a player who holds this much gets now: the usual amount, up to the most. */
    static int woolToGive(BedwarsSettings.RisingVoidRules rules, int held) {
        return Math.max(0, Math.min(rules.woolGiven, rules.woolMax - held));
    }

    private static int countWool(Player player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == Material.WOOL) {
                count += stack.getAmount();
            }
        }
        return count;
    }

    /** The player still in the game who stands highest, alone at that height; null if none or two. */
    private Gamer highest() {
        Gamer best = null;
        int bestY = Integer.MIN_VALUE;
        boolean tied = false;
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            int y = player.getLocation().getBlockY();
            if (y > bestY) {
                best = gamer;
                bestY = y;
                tied = false;
            } else if (y == bestY) {
                tied = true;
            }
        }
        return tied ? null : best;
    }

    /** A point to the team of the highest player. */
    private void scorePoint() {
        Gamer top = highest();
        if (top == null) {
            return;
        }
        points.merge(top.team, 1, Integer::sum);
        broadcast(top.coloured() + ChatColor.YELLOW + " is the highest: +1 point for " + top.team.color.coloured()
                + ChatColor.YELLOW + ".", Sound.ORB_PICKUP);
    }

    /**
     * A supply chest on a small platform a few blocks above the highest player (in the arena, under
     * the build limit), with an ender pearl, a fireball or a Jump potion, and wool.
     */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to set a block with its data
    private void supplyChest() {
        Gamer top = highest();
        int base = voidTop + 6;
        if (top != null) {
            Player player = Bukkit.getPlayer(top.id);
            if (player != null) {
                base = Math.max(base, player.getLocation().getBlockY() + 3);
            }
        } else {
            for (Gamer gamer : gamers.values()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null && present(gamer) && !gamer.eliminated) {
                    base = Math.max(base, player.getLocation().getBlockY() + 3);
                }
            }
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int y = Math.min(base + random.nextInt(3), RisingVoidMap.BUILD_LIMIT - 1);
        int reach = RisingVoidMap.RADIUS;
        int x = random.nextInt(-reach, reach + 1);
        int z = random.nextInt(-reach, reach + 1);
        World world = instance.world();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block floor = world.getBlockAt(x + dx, y - 1, z + dz);
                if (floor.getType() == Material.AIR) {
                    instance.build(floor, Material.STAINED_GLASS, (byte) 3);
                }
            }
        }
        Block chest = world.getBlockAt(x, y, z);
        if (instance.isPlaced(chest)) {
            instance.restore(chest);
        }
        instance.build(chest, Material.CHEST, (byte) 0);
        Inventory supply = Bukkit.createInventory(null, 9, "Supply Chest");
        Gamer anyone = gamers.values().iterator().next();
        ShopItem item = catalog.byId(LOOT[random.nextInt(LOOT.length)]);
        if (item != null) {
            supply.setItem(3, stack(item, anyone));
        }
        supply.setItem(5, new ItemStack(Material.WOOL, 16));
        supplies.put(Instance.key(x, y, z), supply);
        broadcast(ChatColor.AQUA + "A supply chest came at height " + (y - RisingVoidMap.FLOOR) + ", above "
                + ChatColor.WHITE + x + " " + z + ChatColor.AQUA + "!", Sound.CHEST_OPEN);
    }

    /** A supply chest holds its loot, for whoever gets there first. */
    @Override
    Inventory chest(Block block, Gamer gamer) {
        Inventory supply = supplies.get(Instance.key(block.getX(), block.getY(), block.getZ()));
        return supply != null ? supply : super.chest(block, gamer);
    }

    // --- The sidebar ------------------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..."
                : seconds < voidRules.calm ? ChatColor.WHITE + "Void rises in " + ChatColor.GREEN + clock(voidRules.calm - seconds)
                : ChatColor.WHITE + "Ends in " + ChatColor.GREEN + clock(Math.max(0, voidRules.duration - seconds)));
        lines.add("");
        for (Team team : teams) {
            int alive = 0;
            for (UUID member : team.members) {
                if (!gamers.get(member).eliminated) {
                    alive++;
                }
            }
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": "
                    + (alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS) + ChatColor.YELLOW + " "
                    + points.get(team) + " pts" + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add(" ");
        Player player = Bukkit.getPlayer(viewer.id);
        if (player != null && !viewer.eliminated) {
            lines.add(ChatColor.WHITE + "Above the void: " + ChatColor.GREEN
                    + Math.max(0, player.getLocation().getBlockY() - voidTop - 1));
        } else {
            lines.add(ChatColor.WHITE + "Void at: " + ChatColor.RED + (voidTop - RisingVoidMap.FLOOR));
        }
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + ": you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team. One life.");
        player.sendMessage(ChatColor.YELLOW + "In " + voidRules.calm + " seconds the void rises, one block every "
                + voidRules.rise + " seconds (the next layer turns red first). Climb with your wool: "
                + voidRules.woolGiven + " more every " + voidRules.woolEvery + " seconds, " + voidRules.woolMax + " at most.");
        player.sendMessage(ChatColor.GRAY + "Supply chests come higher and higher; the highest player wins a point every "
                + voidRules.point + " seconds. Last team standing wins, or the most points at " + clock(voidRules.duration)
                + ". /spawn takes you back to the lobby.");
    }
}
