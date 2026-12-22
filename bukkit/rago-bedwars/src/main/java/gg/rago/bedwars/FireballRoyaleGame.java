package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Fireball Royale (Abel, 12/12: « Créer un mod Fireball Fight x Bedwars, une fireball royale comme
 * minemen mais en mieux »; 14/12: « notre propre map fireball royale optimisée pour les fireball, un
 * bedwars mais avec des fireball et le kit bedfight »): Bed Wars with fireballs and no shop, on Rago
 * Blaze, its own map made by the plugin ({@link RagoBlazeMap}: 1v1, 2v2, four players each for
 * themselves, eight). No forge, no shop, no upgrade: each life starts with the kit of Bed Fight (as
 * the player arranged it in the lobby, kit-de: in the lobby's config.yml) and fireballs, and the
 * fireballs and the wool come back every fireball-royale.recharge-secondes seconds, up to a most.
 * Each bed stands in a defense of Bed Fight, end stone and planks, freed at the start
 * ({@link Defense#free}): a fireball blows the planks away, never the end stone. The stuff comes from
 * loot chests (a choice of Claude: on the way of the fights, no economy to learn), where the map has
 * its generators: one on each island (tier 1, end stone among it), one on each watchtower (the
 * diamond points, tier 2, blast-proof glass among it), and, from coffres-milieu-secondes, one in each
 * forge of the middle (the emerald points, tier 3, the best; the watchtower chests are full again
 * then). An armour found in a chest is worn at once and kept for
 * the game, as an armour bought in Bed Wars. A kill gives boules-par-kill fireballs, a bed broken a
 * better armour. At mort-subite-secondes the beds go and the zone closes: the world border of the
 * copy of the map shrinks from around the whole map to zone-taille-finale blocks around its middle
 * in zone-fermeture-secondes seconds, and out of it a player loses zone-degats health each second
 * (the game's own damage: the border of the server hurts nobody). The last team standing wins; at
 * duree-secondes, the team still in with the most kills, else it is a draw. Main thread only.
 */
final class FireballRoyaleGame extends BedwarsGame {

    /**
     * What the loot chests hold, by tier (the islands, the diamonds, the middle): ids of the items
     * of the shop, each with its amount if more than one; a chest gets {@link #DRAWS} of them, drawn
     * at random. The armours (chainmail, iron_boots, diamond_boots) are worn once taken. The shears
     * are in the kit of Bed Fight: end stone instead (a fireball never breaks it), and blast-proof
     * glass on the watchtowers (14/12, a choice of Claude).
     */
    static final String[][] LOOT = {
        {"stone_sword", "chainmail", "wool 16", "fireball 2", "golden_apple", "end_stone 8", "speed"},
        {"iron_sword", "iron_boots", "fireball 3", "golden_apple 2", "ender_pearl", "tnt", "jump", "bridge_egg", "glass 4"},
        {"diamond_sword", "diamond_boots", "fireball 5", "ender_pearl 2", "tnt 2", "invisibility", "golden_apple 3"},
    };
    /** How many items a loot chest of each tier holds. */
    static final int[] DRAWS = {3, 4, 5};
    /** The names of the loot chests, by tier. */
    private static final String[] CHEST_NAMES = {"Island Chest", "Watchtower Chest", "Middle Chest"};
    /** The armour items of the loot, by tier of armour (1 chainmail, 2 iron, 3 diamond). */
    private static final Material[] ARMOUR_ITEMS = {null, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS,
        Material.DIAMOND_BOOTS};
    static final String[] ARMOUR_NAMES = {"Leather Armor", "Chainmail Armor", "Iron Armor", "Diamond Armor"};
    /** The best armour: diamond. */
    static final int TOP_ARMOUR = 3;
    /** The zone at its start holds the whole map: its farthest points, and this many blocks around them. */
    static final double ZONE_MARGIN = 12;
    /** The damage buffer of the world border: so wide that the border itself hurts nobody. */
    private static final double NO_BORDER_DAMAGE = 1_000_000;
    private static final String CHECK = "✔";
    private static final String CROSS = "✘";

    private final BedwarsSettings.FireballRoyaleRules royale;
    /** The loot chests, by the key of their block. */
    private final Map<Long, Inventory> loot = new HashMap<>();
    /** The chests of the diamonds, full again when the middle ones come. */
    private final List<Inventory> diamondChests = new ArrayList<>();
    /** The players out of the zone at the last second: told once when they go out. */
    private final Set<UUID> outside = new HashSet<>();
    /** The middle of the zone (x, z) and its side at the start of the sudden death. */
    private double zoneX;
    private double zoneZ;
    private double zoneStart;
    /** True once the zone closes (the sudden death). */
    private boolean zoneOn;

    FireballRoyaleGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.royale = settings.fireballRoyale();
    }

    // --- What Fireball Royale changes -----------------------------------------------------------

    /** No forge, no generator, no shop: the loot chests and the fireballs given again. */
    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** The fireballs throw players around: a fall does not hurt, only the void and the hits kill (a choice of Claude). */
    @Override
    boolean fallDamage() {
        return false;
    }

    /**
     * The defenses of the beds of the map become as if placed (a fireball blows the planks away); the
     * loot chests of the islands and the diamonds; the zone is measured on the map.
     */
    @Override
    void setUp() {
        World world = instance.world();
        for (Team team : teams) {
            if (team.points != null && team.points.bed != null) {
                Defense.free(instance, team.points.bed.blockIn(world));
            }
        }
        world.getWorldBorder().reset();
        BedwarsMap map = instance.map();
        List<MapPoint> points = new ArrayList<>();
        for (TeamColor color : map.completeTeams()) {
            BedwarsMap.Team team = map.teams().get(color);
            for (MapPoint point : Arrays.asList(team.spawn, team.bed, team.generator, team.shop, team.upgrades)) {
                if (point != null) {
                    points.add(point);
                }
            }
            if (team.generator != null) {
                // the chests of the islands nobody plays too: loot to go and take
                lootChest(team.generator, 1);
            }
        }
        for (MapPoint point : map.diamonds()) {
            points.add(point);
            Inventory chest = lootChest(point, 2);
            if (chest != null) {
                diamondChests.add(chest);
            }
        }
        points.addAll(map.emeralds());
        double[] zone = zone(points, ZONE_MARGIN);
        zoneX = zone[0];
        zoneZ = zone[1];
        zoneStart = Math.max(zone[2], royale.zoneFinal);
        if (royale.middleChests == 0) {
            middleChests(false);
        }
    }

    /**
     * The kit of Bed Fight at each life, as the player arranged it in the lobby (else its default:
     * wooden sword, pickaxe and axe, shears, 64 wool), the tools with Efficiency I; the armour found
     * or won kept; the fireballs of the start, and the wool of laine-depart if any.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        wearArmor(player, gamer);
        ItemStack[] kit = lobbyKit(player, gamer);
        if (kit != null) {
            inventory.setContents(kit);
        } else {
            for (ItemStack item : BedFightGame.defaultKit()) {
                inventory.addItem(kitItem(item, gamer));
            }
        }
        ItemStack[] contents = inventory.getContents();
        BedFightGame.efficient(contents);
        inventory.setContents(contents);
        if (royale.fireballsStart > 0) {
            give(player, gamer, fireballs(gamer, royale.fireballsStart), Category.UTILITY);
        }
        if (royale.woolStart > 0) {
            give(player, gamer, wool(gamer, royale.woolStart), Category.BLOCKS);
        }
        // the Bed Lock of each life, while the bed stands (the Wind Charges, the Recalls: in the chests)
        giveItems(player, gamer, false);
        player.updateInventory();
    }

    private ItemStack fireballs(Gamer gamer, int amount) {
        ShopItem item = catalog.byId("fireball");
        ItemStack stack = item != null ? stack(item, gamer) : new ItemStack(Material.FIREBALL);
        stack.setAmount(amount);
        return stack;
    }

    private static ItemStack wool(Gamer gamer, int amount) {
        return new ItemStack(Material.WOOL, amount, gamer.team.color.woolData());
    }

    /** The killer's reward: fireball-royale.boules-par-kill fireballs. */
    @Override
    void loot(Player victim, Player killer) {
        Gamer gamer = gamers.get(killer.getUniqueId());
        if (gamer == null || gamer.respawning || gamer.eliminated || royale.fireballsPerKill <= 0) {
            return;
        }
        give(killer, gamer, fireballs(gamer, royale.fireballsPerKill), Category.UTILITY);
        killer.updateInventory();
        killer.sendMessage(ChatColor.GOLD + "+" + royale.fireballsPerKill + " Fireballs");
    }

    /** A bed broken: the breaker wears a better armour, up to diamond. */
    @Override
    void breakBed(Player breaker, Team team) {
        boolean stood = team.bed;
        super.breakBed(breaker, team);
        Gamer gamer = gamers.get(breaker.getUniqueId());
        if (!stood || team.bed || gamer == null || gamer.armor >= TOP_ARMOUR) {
            return;
        }
        gamer.armor = armourAfterBed(gamer.armor);
        wearArmor(breaker, gamer);
        breaker.sendMessage(ChatColor.GREEN + "Bed broken: you now wear " + ARMOUR_NAMES[gamer.armor] + "!");
    }

    /** The armour of a player who broke a bed: one tier better, diamond at most. */
    static int armourAfterBed(int armor) {
        return Math.min(TOP_ARMOUR, armor + 1);
    }

    // --- The loot chests ------------------------------------------------------------------------

    /**
     * A loot chest of this tier at this point of the map, on the first free block from it up (three
     * at most): its inventory, or null where there is no room. Nobody builds there: the points of
     * the forges and generators are kept free of blocks ({@link #cannotBuildAt}).
     */
    private Inventory lootChest(MapPoint point, int tier) {
        Block block = point.blockIn(instance.world());
        for (int up = 0; up < 3 && block.getType() != Material.AIR; up++) {
            block = block.getRelative(BlockFace.UP);
        }
        if (block.getType() != Material.AIR) {
            return null;
        }
        instance.build(block, Material.CHEST, (byte) 0);
        Inventory chest = Bukkit.createInventory(null, 27, CHEST_NAMES[tier - 1]);
        fill(chest, tier);
        loot.put(Instance.key(block.getX(), block.getY(), block.getZ()), chest);
        return chest;
    }

    /** The chest holds a new draw of the loot of its tier, in slots drawn at random. */
    private void fill(Inventory chest, int tier) {
        chest.clear();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<String> table = GameItem.loot(LOOT[tier - 1], tier, offeredItems());
        Collections.shuffle(table, random);
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < chest.getSize(); slot++) {
            slots.add(slot);
        }
        Collections.shuffle(slots, random);
        int count = Math.min(DRAWS[tier - 1], table.size());
        for (int i = 0; i < count; i++) {
            ItemStack item = lootItem(table.get(i));
            if (item != null) {
                chest.setItem(slots.get(i), item);
            }
        }
    }

    /** The item of an entry of the loot ("fireball 2"): an armour to wear, white wool, or the item of the shop. */
    private ItemStack lootItem(String entry) {
        String id = lootId(entry);
        int amount = lootAmount(entry);
        GameItem special = GameItem.byId(id);
        if (special != null) {
            // one of the new items of this mode (objets-speciaux.<item>.jeux)
            return special.create(amount);
        }
        int armour = armourOfLoot(id);
        if (armour > 0) {
            return armourItem(armour);
        }
        if ("wool".equals(id)) {
            return new ItemStack(Material.WOOL, amount);
        }
        if (gamers.isEmpty()) {
            return null;
        }
        if ("fireball".equals(id)) {
            return fireballs(gamers.values().iterator().next(), amount);
        }
        ShopItem item = catalog.byId(id);
        if (item == null) {
            return null;
        }
        ItemStack stack = stack(item, gamers.values().iterator().next());
        stack.setAmount(amount);
        return stack;
    }

    /** The id of an entry of the loot: "fireball" for "fireball 2". */
    static String lootId(String entry) {
        int space = entry.indexOf(' ');
        return space < 0 ? entry : entry.substring(0, space);
    }

    /** The amount of an entry of the loot: 2 for "fireball 2", 1 when none is written. */
    static int lootAmount(String entry) {
        int space = entry.indexOf(' ');
        return space < 0 ? 1 : Integer.parseInt(entry.substring(space + 1).trim());
    }

    /** The tier of armour an entry of the loot gives (the ids of the shop's armours), 0 for any other. */
    static int armourOfLoot(String id) {
        switch (id) {
            case "chainmail":
                return 1;
            case "iron_boots":
                return 2;
            case "diamond_boots":
                return 3;
            default:
                return 0;
        }
    }

    /** The tier of armour an item of the loot in a player's inventory gives, 0 for any other item. */
    static int armourTier(Material type) {
        for (int tier = 1; tier < ARMOUR_ITEMS.length; tier++) {
            if (ARMOUR_ITEMS[tier] == type) {
                return tier;
            }
        }
        return 0;
    }

    /** The item of the loot that gives this tier of armour, worn once taken ({@link #wearFound}). */
    static ItemStack armourItem(int tier) {
        ItemStack item = new ItemStack(ARMOUR_ITEMS[tier]);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + ARMOUR_NAMES[tier] + ChatColor.GRAY + " (worn once taken)");
            item.setItemMeta(meta);
        }
        return item;
    }

    /** A loot chest holds its loot, for whoever gets there first. */
    @Override
    Inventory chest(Block block, Gamer gamer) {
        Inventory chest = loot.get(Instance.key(block.getX(), block.getY(), block.getZ()));
        return chest != null ? chest : super.chest(block, gamer);
    }

    /** The chests of the middle come; those of the diamonds are full again. */
    private void middleChests(boolean announce) {
        for (MapPoint point : instance.map().emeralds()) {
            lootChest(point, 3);
        }
        for (Inventory chest : diamondChests) {
            fill(chest, 2);
        }
        if (announce) {
            broadcast(ChatColor.AQUA + "" + ChatColor.BOLD + "The middle chests are here! " + ChatColor.GRAY
                    + "The best loot is in the forges of the middle, and the watchtower chests are full again.",
                    Sound.CHEST_OPEN);
        }
    }

    /** Four times a second: an armour taken from a chest is worn at once (a worse one goes). */
    @Override
    void quarter() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || gamer.eliminated || gamer.respawning || !present(gamer)) {
                continue;
            }
            wearFound(this, player, gamer);
        }
    }

    /**
     * The armour items of the loot in this player's inventory go: the best is worn if better than
     * theirs (Fireball Royale, the Battle Royale).
     */
    static void wearFound(BedwarsGame game, Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        int best = 0;
        for (int slot = 0; slot < contents.length; slot++) {
            int tier = contents[slot] == null ? 0 : armourTier(contents[slot].getType());
            if (tier > 0) {
                best = Math.max(best, tier);
                inventory.setItem(slot, null);
            }
        }
        if (best == 0) {
            return;
        }
        if (best > gamer.armor) {
            gamer.armor = best;
            game.wearArmor(player, gamer);
            player.sendMessage(ChatColor.GREEN + "You now wear " + ARMOUR_NAMES[best] + "!");
            player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1.5f);
        } else {
            player.sendMessage(ChatColor.GRAY + "Your armour is as good already.");
        }
        player.updateInventory();
    }

    // --- The fireballs and the wool given again, the sudden death, the zone, the end ----------

    @Override
    void events() {
        int t = seconds;
        if (t > 0 && t % royale.rechargeSeconds == 0) {
            recharge();
        }
        if (royale.middleChests > 0 && t == royale.middleChests) {
            middleChests(true);
        }
        if (t == royale.suddenDeath) {
            suddenDeath();
        }
        if (zoneOn && t == royale.suddenDeath + royale.zoneClosing) {
            broadcast(ChatColor.YELLOW + "The zone is at its smallest.", Sound.NOTE_PLING);
        }
        if (t == royale.duration - 60) {
            broadcast(ChatColor.YELLOW + "One minute left: then the team still in with the most kills wins.",
                    Sound.NOTE_PLING);
        }
        if (t >= royale.duration) {
            Team leader = RoundsBedFightGame.leader(killsOfTeamsIn());
            broadcast(ChatColor.YELLOW + "Time is up: " + (leader == null ? "as many kills, nobody wins."
                    : leader.color.coloured() + ChatColor.YELLOW + " has the most kills!"), null);
            end(leader);
        }
    }

    /** Each player still in gets a fireball and wool, up to the most they may hold. */
    private void recharge() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || gamer.respawning
                    || player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            int fireballs = toGive(1, royale.fireballsMax, countOf(player, Material.FIREBALL));
            if (fireballs > 0) {
                give(player, gamer, fireballs(gamer, fireballs), Category.UTILITY);
            }
            int wool = toGive(royale.woolGiven, royale.woolMax, countOf(player, Material.WOOL));
            if (wool > 0) {
                give(player, gamer, wool(gamer, wool), Category.BLOCKS);
            }
            if (fireballs > 0 || wool > 0) {
                player.updateInventory();
            }
        }
    }

    /** What a player who holds this much gets now: the usual amount, up to the most. */
    static int toGive(int given, int most, int held) {
        return Math.max(0, Math.min(given, most - held));
    }

    private static int countOf(Player player, Material type) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == type) {
                count += stack.getAmount();
            }
        }
        return count;
    }

    /** The beds go, and the zone closes around the middle of the map. */
    private void suddenDeath() {
        for (Team team : teams) {
            if (team.bed) {
                destroyBed(team);
            }
        }
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "Sudden death! " + ChatColor.GRAY + "The beds are gone and the zone closes: "
                + "stay inside it.", Sound.ENDERDRAGON_GROWL);
        title(ChatColor.RED + "" + ChatColor.BOLD + "SUDDEN DEATH", ChatColor.WHITE + "The zone closes: stay inside!");
        WorldBorder border = instance.world().getWorldBorder();
        border.setCenter(zoneX, zoneZ);
        border.setDamageAmount(0);
        border.setDamageBuffer(NO_BORDER_DAMAGE);
        border.setSize(zoneStart);
        border.setSize(royale.zoneFinal, royale.zoneClosing);
        zoneOn = true;
        sidebars();
    }

    /** Each second: the players out of the zone lose health (a lethal loss is a death, by the host). */
    @Override
    void everySecond() {
        if (!zoneOn) {
            return;
        }
        double side = instance.world().getWorldBorder().getSize();
        for (Gamer gamer : gamers.values()) {
            if (phase != Phase.PLAYING) {
                return;
            }
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || gamer.respawning
                    || player.getGameMode() != GameMode.SURVIVAL) {
                outside.remove(gamer.id);
                continue;
            }
            Location at = player.getLocation();
            if (!outside(at.getX(), at.getZ(), zoneX, zoneZ, side)) {
                outside.remove(gamer.id);
                continue;
            }
            if (outside.add(gamer.id)) {
                player.sendMessage(ChatColor.RED + "You are out of the zone: get back in!");
            }
            player.damage(royale.zoneDamage);
        }
    }

    /** True if this place (x, z) is out of the square zone of this side around (centreX, centreZ). */
    static boolean outside(double x, double z, double centreX, double centreZ, double side) {
        double half = side / 2;
        return Math.abs(x - centreX) > half || Math.abs(z - centreZ) > half;
    }

    /**
     * The zone of a map at the start of the sudden death: the middle (x, z) of its farthest points,
     * and the side of the square that holds them all with this margin around them.
     */
    static double[] zone(List<MapPoint> points, double margin) {
        if (points.isEmpty()) {
            return new double[] {0, 0, 2 * margin};
        }
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (MapPoint point : points) {
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minZ = Math.min(minZ, point.z());
            maxZ = Math.max(maxZ, point.z());
        }
        return new double[] {(minX + maxX) / 2, (minZ + maxZ) / 2, Math.max(maxX - minX, maxZ - minZ) + 2 * margin};
    }

    /** The kills of each team still in the game. */
    private Map<Team, Integer> killsOfTeamsIn() {
        Map<Team, Integer> kills = new LinkedHashMap<>();
        for (Team team : teams) {
            if (alive(team) > 0) {
                kills.put(team, kills(team));
            }
        }
        return kills;
    }

    private int kills(Team team) {
        int kills = 0;
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            kills += gamer.kills + gamer.finalKills;
        }
        return kills;
    }

    private int alive(Team team) {
        int alive = 0;
        for (UUID member : team.members) {
            if (!gamers.get(member).eliminated) {
                alive++;
            }
        }
        return alive;
    }

    /** The world border back as it was: the copy of the map serves another game. */
    @Override
    void cleanUp() {
        super.cleanUp();
        loot.clear();
        diamondChests.clear();
        outside.clear();
        zoneOn = false;
        instance.world().getWorldBorder().reset();
    }

    // --- The sidebar ------------------------------------------------------------------------------

    /** The next step of the game at this second: the middle chests, the sudden death, the end. */
    static String next(BedwarsSettings.FireballRoyaleRules rules, int second) {
        if (rules.middleChests > second && rules.middleChests < rules.duration) {
            return ChatColor.WHITE + "Middle chests in " + ChatColor.GREEN + clock(rules.middleChests - second);
        }
        if (rules.suddenDeath > second && rules.suddenDeath < rules.duration) {
            return ChatColor.WHITE + "Sudden death in " + ChatColor.GREEN + clock(rules.suddenDeath - second);
        }
        return ChatColor.WHITE + "Ends in " + ChatColor.GREEN + clock(Math.max(0, rules.duration - second));
    }

    /** Up to four teams: a blank line, the player's kills and the zone or the next fireball; eight: the teams alone. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..." : next(royale, seconds));
        boolean room = teams.size() <= 4;
        if (room) {
            lines.add("");
        }
        for (Team team : teams) {
            int alive = alive(team);
            String state = team.bed ? ChatColor.GREEN + CHECK : alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS;
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + state
                    + ChatColor.GRAY + " " + kills(team) + " kills" + (team == viewer.team ? " YOU" : ""));
        }
        if (room) {
            lines.add(" ");
            lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + (viewer.kills + viewer.finalKills));
            if (zoneOn) {
                lines.add(ChatColor.WHITE + "Zone: " + ChatColor.RED + (int) Math.ceil(instance.world().getWorldBorder().getSize())
                        + " blocks");
            } else {
                int next = royale.rechargeSeconds - seconds % royale.rechargeSeconds;
                lines.add(ChatColor.WHITE + "Fireball in " + ChatColor.GREEN + next + "s");
            }
        }
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured()
                + ChatColor.GREEN + " team.");
        player.sendMessage(ChatColor.YELLOW + "The kit of Bed Fight and no shop: a fireball and " + royale.woolGiven
                + " wool come back every " + royale.rechargeSeconds + " seconds (" + royale.fireballsMax + " fireballs and "
                + royale.woolMax + " wool at most). Your bed is in end stone and planks: fireballs blow the planks away, "
                + "never the end stone. Loot chests stand on the islands and on the watchtowers; "
                + (royale.middleChests > 0 ? "those of the forges in the middle come at " + clock(royale.middleChests) + "."
                : "the best ones in the forges of the middle."));
        player.sendMessage(ChatColor.GRAY + "A kill gives " + royale.fireballsPerKill + " fireballs, a bed a better armour. At "
                + clock(royale.suddenDeath) + " the beds go and the zone closes: out of it you lose health. The last team "
                + "standing wins. /spawn takes you back to the lobby.");
    }
}
