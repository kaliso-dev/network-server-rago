package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Rising Void (Abel, 2/12; 13/12: « enlève les dégâts, infini de vie, rajoute infini de blocks ...
 * des structures pour aider au block placement et créer de la stratégie ... rajouter des items »),
 * 1v1, 2v2 or 1v1v1v1, on the island of {@link RisingVoidMap}. Nobody is hurt ({@link #hurts()}):
 * the hits, the TNT and the fireballs only push, with the server's own knockback, and only the void
 * takes a player out, once. After a calm (rising-void.calme-secondes), the void rises by one block
 * every montee-secondes: the layer it eats next turns to red glass alerte-secondes before, then
 * goes, the players' blocks with it; who is under it is out. The wool never runs out (laine, topped
 * up after each block), but nobody places a block more than hauteur-max blocks above the void: no
 * endless tower, the fight stays near the void. Every bord-secondes the edge of the arena (the
 * world border, {@link #BORDER_GAP} blocks beyond) comes in by 2 blocks, down to bord-min, the
 * blocks outside it going too. Every
 * coffre-secondes a supply chest comes for each team still in, at the same place from each start,
 * with two items: a fireball, TNT, an ender pearl, a Jump or a Speed potion, a Wind Boost. Each
 * player starts with rising-void.perles ender pearls and rising-void.vents Wind Boosts (Abel, 13/12:
 * « rajoute une perle et des boosts de vent »; {@link WindBoost}): to get back from a blow that
 * sends them over the void, or to jump on an enemy. A player knocked into
 * the void is a point for the team of who hit them last. The last team above the void wins; at
 * duree-secondes, the team with the most players still in, then the most points. Main thread only.
 */
final class RisingVoidGame extends BedwarsGame {

    /** The id of the Wind Boost in {@link #LOOT}: not an item of the shop. */
    static final String WIND_BOOST = "wind_boost";
    /**
     * The items of the supply chests, two different ones in each: only knockback the server already
     * gives ("wind_boost": a {@link WindBoost}, which throws its holder only).
     */
    static final String[] LOOT = {"fireball", "tnt", "ender_pearl", "jump", "speed", WIND_BOOST};
    private static final String CROSS = "✘";
    /** The world border shows the edge and never hurts: nothing hurts in this game anyway. */
    private static final double NO_BORDER_DAMAGE = 1_000_000;
    /**
     * The world border stands this many blocks of void beyond the edge: in 1.8 it is a wall, and a
     * player on the last block of the edge must still be pushed off into the void, not against it.
     */
    static final int BORDER_GAP = 2;

    private final BedwarsSettings.RisingVoidRules voidRules;
    /** The highest layer the void has eaten: under it, everything is gone. */
    int voidTop = RisingVoidMap.BOTTOM - 1;
    /** The edge of the arena: blocks stand from -edge to edge in x and z. */
    int edge = RisingVoidMap.ARENA;
    /** The edge to come, once warned (the border closes on it): nobody builds beyond it. */
    int closing = RisingVoidMap.ARENA;
    /** The points of each team: one for each enemy it knocked into the void. */
    final Map<Team, Integer> points = new LinkedHashMap<>();
    /** The supply chests, by the key of their block. */
    private final Map<Long, Inventory> supplies = new HashMap<>();
    /** The players whose wool is topped up at the next tick. */
    private final Set<UUID> toTopUp = new HashSet<>();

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

    /** A fall on the island does not hurt: only the void takes a player out. */
    @Override
    boolean fallDamage() {
        return false;
    }

    /** Nothing hurts (Abel, 13/12): the blows only push, and nobody ever loses health. */
    @Override
    boolean hurts() {
        return false;
    }

    /** No bed: one life. The world border shows the edge of the arena, a little beyond it. */
    @Override
    void setUp() {
        for (Team team : teams) {
            team.bed = false;
        }
        WorldBorder border = instance.world().getWorldBorder();
        border.reset();
        border.setCenter(0.5, 0.5);
        border.setDamageAmount(0);
        border.setDamageBuffer(NO_BORDER_DAMAGE);
        border.setSize(side(RisingVoidMap.ARENA));
    }

    /** The world border back as it was: the copy of the map serves another game. */
    @Override
    void cleanUp() {
        super.cleanUp();
        supplies.clear();
        toTopUp.clear();
        instance.world().getWorldBorder().reset();
    }

    @Override
    boolean finalDeath(Gamer gamer) {
        return true;
    }

    /**
     * Nobody builds out of the edge (the void would not eat it, or it is closing), nor more than
     * rising-void.hauteur-max blocks above the void.
     */
    @Override
    String cannotBuildAt(Block block) {
        if (!RisingVoidMap.inArena(block.getX(), block.getZ())) {
            return "You can't build out of the arena!";
        }
        if (!inEdge(closing, block.getX(), block.getZ())) {
            return "The edge is closing in: build inside it!";
        }
        if (tooHigh(voidRules, voidTop, block.getY())) {
            return "Too high: at most " + voidRules.height + " blocks above the void!";
        }
        return super.cannotBuildAt(block);
    }

    /** Under the void, a player is out. */
    @Override
    double fallLine() {
        return Math.max(voidTop + 1, instance.map().voidY());
    }

    /** The players who are out watch from above the void, wherever it is. */
    @Override
    Location watchPoint() {
        Location point = super.watchPoint();
        point.setY(Math.max(point.getY(), voidTop + 20));
        return point;
    }

    /** A wooden sword, shears, leather armour, the wool, which never runs out, the pearls and the Wind Boosts. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        gamer.shears = true;
        bedwarsKit(player, gamer);
        give(player, gamer, wool(gamer, voidRules.wool), ShopItem.Category.BLOCKS);
        if (voidRules.pearls > 0) {
            give(player, gamer, new ItemStack(Material.ENDER_PEARL, voidRules.pearls), ShopItem.Category.UTILITY);
        }
        if (voidRules.windBoosts > 0) {
            give(player, gamer, WindBoost.item(voidRules.windBoosts), null);
        }
        player.updateInventory();
    }

    private static ItemStack wool(Gamer gamer, int amount) {
        return new ItemStack(Material.WOOL, amount, gamer.team.color.woolData());
    }

    /** A block of wool placed: the player's wool is full again at the next tick. */
    @Override
    void placed(Player player, Block block) {
        if (block.getType() != Material.WOOL) {
            return;
        }
        UUID id = player.getUniqueId();
        if (toTopUp.add(id)) {
            later(1L, () -> {
                toTopUp.remove(id);
                topUp(id);
            });
        }
    }

    /** A player knocked into the void: a point for the team of who hit them last. */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        if (author != null && author.team != victim.team) {
            points.merge(author.team, 1, Integer::sum);
        }
    }

    // --- The void, the edge, the wool, the chests --------------------------------------------------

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
        int next = edgeAt(voidRules, t + voidRules.warning);
        if (next < closing) {
            closeIn(next);
        }
        int now = edgeAt(voidRules, t);
        if (now < edge) {
            cut(now);
        }
        if (t > 0 && t % voidRules.chest == 0) {
            supplyChests();
        }
        if (t == voidRules.duration - 60) {
            broadcast(ChatColor.YELLOW + "One minute left: then the team with the most players above the void wins.",
                    Sound.NOTE_PLING);
        }
        if (t >= voidRules.duration) {
            timeUp();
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
            topUp(gamer.id);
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

    /**
     * The edge of the arena at this second: the whole arena until a first bord-secondes after the
     * calm, then 2 blocks in at each step, never under bord-min (or the whole arena if bord-secondes is 0).
     */
    static int edgeAt(BedwarsSettings.RisingVoidRules rules, int second) {
        if (rules.edgeEvery <= 0 || second < rules.calm) {
            return RisingVoidMap.ARENA;
        }
        int steps = (second - rules.calm) / rules.edgeEvery;
        int lowest = Math.min(rules.edgeMin, RisingVoidMap.ARENA);
        return Math.max(lowest, RisingVoidMap.ARENA - 2 * steps);
    }

    /** True if the block (x, z) is inside this edge. */
    static boolean inEdge(int edge, int x, int z) {
        return Math.abs(x) <= edge && Math.abs(z) <= edge;
    }

    /** True if a block at this height is more than hauteur-max blocks above the void. */
    static boolean tooHigh(BedwarsSettings.RisingVoidRules rules, int voidTop, int y) {
        return y > voidTop + rules.height;
    }

    /** The wool a player who holds this much gets now: up to rising-void.laine, always. */
    static int woolToGive(BedwarsSettings.RisingVoidRules rules, int held) {
        return Math.max(0, rules.wool - held);
    }

    /** The side of the world border for this edge: the blocks from -edge to edge, and the gap of void beyond. */
    static double side(int edge) {
        return 2 * (edge + BORDER_GAP) + 1;
    }

    /** The layer the void eats next, in red glass: who stands on it must climb. */
    private void warn(int y) {
        World world = instance.world();
        for (int x = -edge; x <= edge; x++) {
            for (int z = -edge; z <= edge; z++) {
                redden(world.getBlockAt(x, y, z));
            }
        }
    }

    /** A block about to go turns to red glass (not a supply chest). */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to set a block with its data
    private void redden(Block block) {
        if (block.getType() == Material.AIR || block.getType() == Material.CHEST) {
            return;
        }
        if (instance.isPlaced(block)) {
            block.setTypeIdAndData(Material.STAINED_GLASS.getId(), (byte) 14, false);
        } else {
            instance.build(block, Material.STAINED_GLASS, (byte) 14);
        }
    }

    /** A block goes (the void or the edge takes it), a supply chest with it. */
    private void clear(Block block) {
        if (block.getType() == Material.AIR) {
            return;
        }
        supplies.remove(Instance.key(block.getX(), block.getY(), block.getZ()));
        if (instance.isPlaced(block)) {
            instance.restore(block);
        }
        if (block.getType() != Material.AIR) {
            instance.build(block, Material.AIR, (byte) 0);
        }
    }

    /** The void eats one more layer: its blocks go, the players' with them; who is under it falls. */
    private void rise() {
        voidTop++;
        World world = instance.world();
        for (int x = -edge; x <= edge; x++) {
            for (int z = -edge; z <= edge; z++) {
                clear(world.getBlockAt(x, voidTop, z));
            }
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && present(gamer) && !gamer.eliminated) {
                player.playSound(player.getLocation(), Sound.FIZZ, 0.6f, 0.8f);
            }
        }
    }

    /** The edge will come in to this: the border closes on it, the strip it leaves turns red. */
    private void closeIn(int next) {
        int from = closing;
        closing = next;
        instance.world().getWorldBorder().setSize(side(next), Math.max(1, voidRules.warning));
        World world = instance.world();
        for (int x = -from; x <= from; x++) {
            for (int z = -from; z <= from; z++) {
                if (inEdge(next, x, z)) {
                    continue;
                }
                for (int y = voidTop + 1; y < RisingVoidMap.BUILD_LIMIT; y++) {
                    redden(world.getBlockAt(x, y, z));
                }
            }
        }
        broadcast(ChatColor.RED + "The edge closes in: " + ChatColor.WHITE + next + ChatColor.RED
                + " blocks from the middle now. Get inside!", Sound.NOTE_BASS);
    }

    /** The edge comes in to this: every block outside it goes. */
    private void cut(int now) {
        int from = edge;
        edge = now;
        World world = instance.world();
        for (int x = -from; x <= from; x++) {
            for (int z = -from; z <= from; z++) {
                if (inEdge(now, x, z)) {
                    continue;
                }
                for (int y = voidTop + 1; y < RisingVoidMap.BUILD_LIMIT; y++) {
                    clear(world.getBlockAt(x, y, z));
                }
            }
        }
    }

    /** The wool of this player up to rising-void.laine again, if they are still in. */
    private void topUp(UUID id) {
        Gamer gamer = gamers.get(id);
        Player player = Bukkit.getPlayer(id);
        if (gamer == null || player == null || phase != Phase.PLAYING || !present(gamer) || gamer.eliminated
                || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        int given = woolToGive(voidRules, countWool(player));
        if (given > 0) {
            give(player, gamer, wool(gamer, given), ShopItem.Category.BLOCKS);
            player.updateInventory();
        }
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

    /**
     * A supply chest for each team still in, on a small glass floor, at the same place seen from
     * each start (the same spot turned around the middle), within reach above the void and inside the
     * edge; in each, the same two items.
     */
    private void supplyChests() {
        List<Team> in = new ArrayList<>();
        for (Team team : teams) {
            if (alive(team) > 0) {
                in.add(team);
            }
        }
        if (in.isEmpty()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int reach = Math.max(1, Math.min(RisingVoidMap.RADIUS, closing - 2));
        int low = voidTop + 3;
        int high = Math.min(voidTop + voidRules.height, RisingVoidMap.BUILD_LIMIT - 1);
        World world = instance.world();
        int x = 0;
        int y = low;
        int z = 0;
        for (int attempt = 0; attempt < 12; attempt++) {
            x = random.nextInt(-reach, reach + 1);
            z = random.nextInt(-reach, reach + 1);
            y = low + random.nextInt(Math.max(1, high - low + 1));
            boolean free = true;
            for (Team team : in) {
                int[] at = RisingVoidMap.turned(x, z, RisingVoidMap.quarters(team.color));
                if (world.getBlockAt(at[0], y, at[1]).getType() != Material.AIR) {
                    free = false;
                }
            }
            if (free) {
                break;
            }
        }
        String[] loot = loot(offeredItems());
        String[] items = twoItems(loot, random.nextInt(loot.length), random.nextInt(loot.length - 1));
        Gamer anyone = gamers.values().iterator().next();
        for (Team team : in) {
            int[] at = RisingVoidMap.turned(x, z, RisingVoidMap.quarters(team.color));
            supplyChest(world, at[0], y, at[1], items, anyone);
        }
        broadcast(ChatColor.AQUA + "Supply chests: " + ChatColor.WHITE + lootName(items[0]) + " + " + lootName(items[1])
                + ChatColor.AQUA + ", one for each team, " + (y - voidTop) + " blocks above the void!", Sound.CHEST_OPEN);
    }

    /** The name of an item of {@link #LOOT}, as the players read it. */
    private String lootName(String id) {
        if (WIND_BOOST.equals(id)) {
            return "Wind Boost";
        }
        GameItem special = GameItem.byId(id);
        if (special != null) {
            return special.label;
        }
        ShopItem item = catalog.byId(id);
        return item == null ? id : item.name();
    }

    /** Two different items of {@link #LOOT}: the first at this index, the second at this one among the others. */
    static String[] twoItems(int first, int second) {
        return twoItems(LOOT, first, second);
    }

    /** The same among the items of this loot. */
    static String[] twoItems(String[] loot, int first, int second) {
        int a = Math.floorMod(first, loot.length);
        int b = Math.floorMod(second, loot.length - 1);
        if (b >= a) {
            b++;
        }
        return new String[] {loot[a], loot[b]};
    }

    /** The items of the supply chests: {@link #LOOT} and the new items of the mode (objets-speciaux), but a kit's. */
    static String[] loot(List<GameItem> offered) {
        List<String> loot = new ArrayList<>(Arrays.asList(LOOT));
        for (GameItem item : offered) {
            if (!item.kitOnly() && !loot.contains(item.id)) {
                loot.add(item.id);
            }
        }
        return loot.toArray(new String[0]);
    }

    private void supplyChest(World world, int x, int y, int z, String[] items, Gamer anyone) {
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
        int slot = 3;
        for (String id : items) {
            ShopItem item = catalog.byId(id);
            GameItem special = GameItem.byId(id);
            if (WIND_BOOST.equals(id)) {
                supply.setItem(slot, WindBoost.item(1));
            } else if (special != null) {
                supply.setItem(slot, special.create(special.lootAmount));
            } else if (item != null) {
                supply.setItem(slot, stack(item, anyone));
            }
            slot += 2;
        }
        supplies.put(Instance.key(x, y, z), supply);
    }

    /** A supply chest holds its loot, for whoever gets there first. */
    @Override
    Inventory chest(Block block, Gamer gamer) {
        Inventory supply = supplies.get(Instance.key(block.getX(), block.getY(), block.getZ()));
        return supply != null ? supply : super.chest(block, gamer);
    }

    /** The players of this team still in the game. */
    private int alive(Team team) {
        int alive = 0;
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            if (gamer != null && !gamer.eliminated) {
                alive++;
            }
        }
        return alive;
    }

    /** The teams still in at the end: the most players above the void, then the most points (the Rago Cup's places). */
    @Override
    Comparator<Team> standingOrder() {
        return (a, b) -> {
            int players = Integer.compare(alive(b), alive(a));
            return players != 0 ? players : Integer.compare(points.getOrDefault(b, 0), points.getOrDefault(a, 0));
        };
    }

    /** The time is up: the team with the most players above the void wins, then the most points. */
    private void timeUp() {
        Map<Team, Integer> alive = new LinkedHashMap<>();
        for (Team team : teams) {
            alive.put(team, alive(team));
        }
        Team winner = winnerAtTheEnd(alive, points);
        broadcast(ChatColor.YELLOW + "Time is up: " + (winner == null ? "level, nobody wins."
                : winner.color.coloured() + ChatColor.YELLOW + " has the most players above the void, then the most points!"),
                null);
        end(winner);
    }

    /**
     * The winner when the time is up: of the teams with someone still in, the one with the most
     * players still in, then the most points; null if none, or if two are level on both.
     */
    static <T> T winnerAtTheEnd(Map<T, Integer> alive, Map<T, Integer> points) {
        T best = null;
        int bestAlive = 0;
        int bestPoints = 0;
        boolean level = false;
        for (Map.Entry<T, Integer> entry : alive.entrySet()) {
            int players = entry.getValue();
            if (players <= 0) {
                continue;
            }
            Integer scored = points.get(entry.getKey());
            int got = scored == null ? 0 : scored;
            if (best == null || players > bestAlive || (players == bestAlive && got > bestPoints)) {
                best = entry.getKey();
                bestAlive = players;
                bestPoints = got;
                level = false;
            } else if (players == bestAlive && got == bestPoints) {
                level = true;
            }
        }
        return level ? null : best;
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
            int alive = alive(team);
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": "
                    + (alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS) + ChatColor.YELLOW + " "
                    + points.get(team) + " pts" + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add(" ");
        Player player = Bukkit.getPlayer(viewer.id);
        if (player != null && !viewer.eliminated) {
            lines.add(ChatColor.WHITE + "Above the void: " + ChatColor.GREEN
                    + Math.max(0, player.getLocation().getBlockY() - voidTop - 1) + ChatColor.GRAY + " (build up to "
                    + voidRules.height + ")");
        } else {
            lines.add(ChatColor.WHITE + "Void at: " + ChatColor.RED + (voidTop - RisingVoidMap.FLOOR));
        }
        lines.add(ChatColor.WHITE + "Edge: " + ChatColor.GREEN + closing + ChatColor.GRAY + " from the middle");
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + ": you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team. Nothing hurts: only the void takes you out, once.");
        player.sendMessage(ChatColor.YELLOW + "In " + voidRules.calm + " seconds the void rises, one block every "
                + voidRules.rise + " seconds (the next layer turns red first). Your wool never runs out, but you build "
                + "at most " + voidRules.height + " blocks above the void."
                + (voidRules.edgeEvery > 0 ? " Every " + voidRules.edgeEvery + " seconds the edge closes in." : ""));
        if (voidRules.pearls > 0 || voidRules.windBoosts > 0) {
            player.sendMessage(ChatColor.AQUA + "Knocked over the void? Your " + (voidRules.pearls > 0 ? "ender pearl" : "")
                    + (voidRules.pearls > 0 && voidRules.windBoosts > 0 ? " and " : "")
                    + (voidRules.windBoosts > 0 ? "Wind Boosts (right click: thrown where you look)" : "")
                    + " can bring you back.");
        }
        player.sendMessage(ChatColor.GRAY + "Supply chests bring fireballs, TNT, pearls, potions and Wind Boosts; each enemy "
                + "you knock into the void is a point. Last team above the void wins, or at " + clock(voidRules.duration)
                + " the most players still in, then the most points. /spawn takes you back to the lobby.");
    }
}
