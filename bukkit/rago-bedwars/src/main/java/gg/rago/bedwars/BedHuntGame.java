package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.material.Attachable;
import org.bukkit.material.MaterialData;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Bed Hunt (Abel, 12/12: « Un mod dans une map type survie, on doit cache notre lit dans la map et
 * tuer l'adversaire et casserr son lit sauf qu'il n'y a pas de bridhe ou de bloc et peu cacher notre
 * lit dans tout la map »), on the Rago Wilds ({@link BedHuntMap}), a valley of a survival world made
 * for it. Two teams (1v1, 2v2). No block to place, no bridge, no shop: the wooden sword and the
 * leather armour of the team, a Tracker (a compass), and loot chests in the buildings (tier 1) and at
 * the tops and in the depths (tier 2); an armour found is worn at once and kept.
 *
 * <p>Survival (Abel, 13/12: « style survie on peut casser la map et se stuff ? »), on the Rago Wilds:
 * the players break the ground, the rock and the trees of the valley (not its buildings, its camps
 * nor its mountains, nothing that opens onto the void, nothing by the water), and mine the ores:
 * iron, gold and diamonds give the ingot or the diamond at once, no furnace ({@link #drop}). The game
 * puts, for that game only and drawn at random, ore outcrops on the open ground (iron all over, gold
 * nearer the middle, diamonds only in the exposed places: round the Great Oak, high on the Crag),
 * buried chests (the best ones in the exposed places) and workbenches by the landmarks, besides those
 * of the camps, the village and the cabin. A workbench crafts pickaxes, swords, armours and golden
 * apples ({@link Recipe}); a pickaxe crafted is kept through the deaths, the rest goes to the killer.
 *
 * <p>First, bed-hunt.cache-secondes to hide the team's bed anywhere in the valley: a right click on
 * the top of a block puts it down there, its head the way the player looks. Meanwhile the players
 * of a team do not see the others, nobody can hurt anybody and no death is final. A team that did
 * not put its bed in time gets it next to one of its players (else in its tent). Then the hunt: kill
 * the enemies, find their bed and break it. While a team's bed stands, its players come back after a
 * death where it was put from; without it, a death is the end. To help the hunters, each bed beats
 * every battement-secondes (a drum heard around it, hearts over it); a kill shows the victim's bed to
 * the killer's team on its Tracker for revele-kill-secondes; at lits-reveles-secondes every bed is
 * shown (a firework over it every {@value #FIREWORK_SECONDS} s, the Trackers on the nearest enemy
 * bed) and the chests get more loot; at mort-subite-secondes the beds go. The last team standing
 * wins; at duree-secondes, the team with the most players left, then the one with the most kills,
 * else it is a draw. A player waiting to come back is blind, held at the spectators' point: nobody
 * looks for the beds from the sky. The rules are choices of Claude, to set in game with Abel. Main
 * thread only.
 */
final class BedHuntGame extends BedwarsGame {

    /**
     * What the loot chests hold, by tier (those of the buildings, those of the tops and the depths):
     * ids of the items of the shop or of the resources of the workbenches ({@link #resourceOfLoot}),
     * each with its amount if more than one; a chest gets {@link #DRAWS} of them, drawn at random. The
     * armours (chainmail, iron_boots) are worn once taken. No block, no ender pearl, nothing that
     * blows up: nobody leaves the valley. Choices of Claude, to set in game with Abel.
     */
    static final String[][] LOOT = {
        {"stone_sword", "chainmail", "golden_apple", "bow", "arrow 8", "speed", "iron_ingot 3", "gold_ingot 2"},
        {"iron_sword", "iron_boots", "golden_apple 2", "bow", "arrow 16", "speed", "invisibility", "diamond 2", "iron_ingot 4"},
    };
    /** How many items a loot chest of each tier holds. */
    static final int[] DRAWS = {3, 4};
    /** The names of the loot chests, by tier; those of the buried chests. */
    private static final String[] CHEST_NAMES = {"Wild Chest", "Treasure Chest"};
    private static final String[] BURIED_NAMES = {"Buried Chest", "Buried Treasure"};
    /** Once the beds are shown, a firework rises over each one every this many seconds. */
    static final int FIREWORK_SECONDS = 10;
    /** The drum of a bed's beat is heard this far: 16 blocks a volume of 1. */
    static final float BEAT_VOLUME = 1.5f;
    /** A player waiting to come back stays this close to the spectators' point (blocks). */
    static final double HOLD = 2.0;
    /** A team that did not hide its bed gets it put down this far at most from one of its players (blocks). */
    static final int AUTO_RADIUS = 3;

    /** The ore outcrops the game puts on the open ground: of iron all over, of gold nearer the middle, of diamond in the exposed places. */
    static final int IRON_OUTCROPS = 12;
    static final int GOLD_OUTCROPS = 4;
    static final int DIAMOND_OUTCROPS = 2;
    /** The gold outcrops this far from the middle at most (blocks). */
    static final int GOLD_WITHIN = 34;
    /** The buried chests: of tier 2 in the exposed places, of tier 1 anywhere on the open ground. */
    static final int EXPOSED_CHESTS = 2;
    static final int BURIED_CHESTS = 3;
    /** The least distance between two things the game puts on the open ground, and from the chests of the map (blocks). */
    static final int APART = 6;
    /**
     * The blocks of the Rago Wilds a player breaks (where the map lets them, {@link #whyKept}): the
     * ground, the rock, the ores, the trees, the plants. Not the buildings, the chests, the workbenches.
     */
    static final Set<Material> NATURAL = EnumSet.of(Material.GRASS, Material.DIRT, Material.STONE, Material.COBBLESTONE,
            Material.MOSSY_COBBLESTONE, Material.SAND, Material.GRAVEL, Material.CLAY, Material.SANDSTONE, Material.LOG,
            Material.LOG_2, Material.LEAVES, Material.LEAVES_2, Material.COAL_ORE, Material.IRON_ORE, Material.GOLD_ORE,
            Material.DIAMOND_ORE, Material.LONG_GRASS, Material.YELLOW_FLOWER, Material.RED_ROSE, Material.DOUBLE_PLANT,
            Material.DEAD_BUSH, Material.BROWN_MUSHROOM, Material.RED_MUSHROOM);
    /** The resources of the workbenches, in the order of the costs of {@link Recipe}. */
    static final String[] RESOURCES = {"Wood", "Cobblestone", "Iron", "Gold", "Diamond"};
    /** The pickaxes, by tier (1 to 3). */
    static final String[] PICKAXE_NAMES = {"", "Wooden Pickaxe", "Stone Pickaxe", "Iron Pickaxe"};
    private static final Material[] PICKAXES = {Material.AIR, Material.WOOD_PICKAXE, Material.STONE_PICKAXE,
        Material.IRON_PICKAXE};
    /** The swords by tier (0 wooden to 3 diamond), and their ids in the shop. */
    private static final Material[] SWORDS = {Material.WOOD_SWORD, Material.STONE_SWORD, Material.IRON_SWORD,
        Material.DIAMOND_SWORD};
    private static final String[] SWORD_IDS = {"wooden_sword", "stone_sword", "iron_sword", "diamond_sword"};
    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};
    private static final BlockFace[] WET_SIDES = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST,
        BlockFace.UP};
    static final String BENCH_TITLE = "Workbench";

    /**
     * What a workbench crafts: its name, its icon, what it gives (a pickaxe, a sword, an armour of a
     * tier; a golden apple), and what it costs, in wood (the logs of the trees), cobblestone, iron,
     * gold and diamonds. Choices of Claude, to set in game with Abel.
     */
    enum Recipe {
        WOODEN_PICKAXE("Wooden Pickaxe", Material.WOOD_PICKAXE, Kind.PICKAXE, 1, 2, 0, 0, 0, 0),
        STONE_PICKAXE("Stone Pickaxe", Material.STONE_PICKAXE, Kind.PICKAXE, 2, 1, 3, 0, 0, 0),
        IRON_PICKAXE("Iron Pickaxe", Material.IRON_PICKAXE, Kind.PICKAXE, 3, 1, 0, 3, 0, 0),
        STONE_SWORD("Stone Sword", Material.STONE_SWORD, Kind.SWORD, 1, 1, 2, 0, 0, 0),
        IRON_SWORD("Iron Sword", Material.IRON_SWORD, Kind.SWORD, 2, 1, 0, 2, 0, 0),
        DIAMOND_SWORD("Diamond Sword", Material.DIAMOND_SWORD, Kind.SWORD, 3, 1, 0, 0, 0, 2),
        CHAINMAIL_ARMOR("Chainmail Armor", Material.CHAINMAIL_CHESTPLATE, Kind.ARMOUR, 1, 0, 0, 3, 0, 0),
        IRON_ARMOR("Iron Armor", Material.IRON_CHESTPLATE, Kind.ARMOUR, 2, 0, 0, 6, 0, 0),
        DIAMOND_ARMOR("Diamond Armor", Material.DIAMOND_CHESTPLATE, Kind.ARMOUR, 3, 0, 0, 0, 0, 4),
        GOLDEN_APPLE("Golden Apple", Material.GOLDEN_APPLE, Kind.APPLE, 0, 0, 0, 0, 3, 0);

        enum Kind { PICKAXE, SWORD, ARMOUR, APPLE }

        final String title;
        final Material icon;
        final Kind kind;
        final int tier;
        /** Wood, cobblestone, iron, gold, diamonds. */
        final int[] cost;

        Recipe(String title, Material icon, Kind kind, int tier, int... cost) {
            this.title = title;
            this.icon = icon;
            this.kind = kind;
            this.tier = tier;
            this.cost = cost;
        }
    }

    static final String BED_NAME = ChatColor.GREEN + "Hide your Bed" + ChatColor.GRAY + " (right click on a block)";
    static final String TRACKER_NAME = ChatColor.AQUA + "Tracker";
    private static final String CHECK = "✔";
    private static final String CROSS = "✘";

    private final BedwarsSettings.BedHuntRules hunt;
    /** The Rago Wilds as the game needs it; null on another map: nothing of it is broken, nothing crafted. */
    private final BedHuntMap.Survey survey;
    /** The pickaxe each player crafted (1 wooden, 2 stone, 3 iron): kept through the deaths. */
    private final Map<UUID, Integer> pickaxes = new HashMap<>();
    /** The loot chests, by the key of their block, and their tier. */
    private final Map<Long, Inventory> loot = new HashMap<>();
    private final Map<Long, Integer> tiers = new HashMap<>();
    /** Where the players of a team come back while its bed stands: where it was put from. */
    private final Map<Team, Location> comeBack = new HashMap<>();
    /** The players each player does not see while the beds are hidden (the enemies): only those this game hid. */
    private final Map<UUID, Set<UUID>> unseen = new HashMap<>();
    /** The bed a kill shows each team on its Tracker, and until when (in seconds of game). */
    private final Map<Team, Team> shown = new HashMap<>();
    private final Map<Team, Integer> shownUntil = new HashMap<>();
    /** False while the teams hide their beds; true once the hunt is on. */
    private boolean hunting;
    /** The second of game the hunt began at. */
    private int huntFrom;

    BedHuntGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        // team.bed stays true while the beds are hidden: nobody is out then, away or dead (a team's
        // bed is hidden once its hiddenBed is set)
        this.hunt = settings.bedHunt();
        this.survey = BedHuntMap.WORLD.equalsIgnoreCase(instance.map().world()) ? BedHuntMap.survey() : null;
    }

    // --- What Bed Hunt changes ------------------------------------------------------------------

    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** None of the timed events of Bed Wars: those of the hunt ({@link #events}). */
    @Override
    int[] times() {
        return new int[] {-1, -1, -1, -1, -1, hunt.duration};
    }

    /** The loot chests; on another map than the Rago Wilds, its beds go (each team hides its own). */
    @Override
    void setUp() {
        World world = instance.world();
        BedwarsMap map = instance.map();
        for (BedwarsMap.Team team : map.teams().values()) {
            if (team.bed != null) {
                for (Block half : Instance.bedOf(team.bed.blockIn(world))) {
                    half.setType(Material.AIR, false);
                }
            }
        }
        for (MapPoint point : chestPoints(map)) {
            lootChest(point, 1);
        }
        for (MapPoint point : map.diamonds()) {
            lootChest(point, 2);
        }
        if (survey != null) {
            dress(map);
        }
    }

    /** The points of the chests of tier 1: those of the Rago Wilds; on another map, the forges of its teams. */
    private static List<MapPoint> chestPoints(BedwarsMap map) {
        List<MapPoint> kept = map.spawnChoices().get(BedHuntMap.CHESTS);
        if (kept != null && !kept.isEmpty()) {
            return kept;
        }
        List<MapPoint> points = new ArrayList<>();
        for (TeamColor color : map.completeTeams()) {
            MapPoint generator = map.teams().get(color).generator;
            if (generator != null) {
                points.add(generator);
            }
        }
        return points;
    }

    /** No block goes anywhere: no bridge, no tower (Abel). */
    @Override
    String cannotBuildAt(Block block) {
        return "No blocks in Bed Hunt!";
    }

    /** Nobody hurts anybody while the beds are hidden. */
    @Override
    boolean pvp() {
        return phase == Phase.PLAYING && hunting;
    }

    /** The wooden sword, the armour, the pickaxe crafted, the Tracker, and the bed while the team hides it. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        bedwarsKit(player, gamer);
        Integer pickaxe = pickaxes.get(gamer.id);
        if (pickaxe != null) {
            give(player, gamer, pickaxeItem(pickaxe), Category.TOOLS);
        }
        give(player, gamer, trackerItem(), null);
        if (!hunting && gamer.team.hiddenBed == null) {
            give(player, gamer, bedItem(), null);
        }
        player.updateInventory();
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + ": you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team. Hide your bed anywhere in the valley, then find and"
                + " break the enemy bed. No blocks to place, no bridges: " + (survey != null ? "mine the ground, the rock, the trees and the"
                + " ores, craft at the workbenches, loot the chests (some are buried)." : "loot the chests."));
        player.sendMessage(ChatColor.GRAY + "You have " + hunt.hideSeconds + " s to hide it (right click on the top of a"
                + " block): nobody sees the enemies nor hurts anybody then. Your Tracker points to your bed; a kill points it to"
                + " the victim's bed for " + hunt.killRevealSeconds + " s. Every bed beats each " + hunt.heartbeatSeconds
                + " s: listen! At " + clock(hunt.revealSeconds) + " every bed is shown, at " + clock(hunt.suddenDeath)
                + " they all go.");
    }

    /** The hiding begins: each team's players no longer see the others. */
    @Override
    void started() {
        hideEnemies();
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this) {
                player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "HIDE YOUR BED!",
                        ChatColor.WHITE + "" + hunt.hideSeconds + " seconds, anywhere in the valley");
            }
        }
        aim();
    }

    // --- Hiding the beds --------------------------------------------------------------------------

    /** The bed to hide: its name tells what it is for. */
    static ItemStack bedItem() {
        ItemStack bed = new ItemStack(Material.BED);
        ItemMeta meta = bed.getItemMeta();
        meta.setDisplayName(BED_NAME);
        meta.setLore(Arrays.asList(ChatColor.GRAY + "Hide it anywhere in the valley:", ChatColor.GRAY
                + "while it stands, your team comes", ChatColor.GRAY + "back after a death."));
        bed.setItemMeta(meta);
        return bed;
    }

    /** The compass of the game: it points to the team's bed, or to the bed a kill or the reveal shows. */
    static ItemStack trackerItem() {
        ItemStack tracker = new ItemStack(Material.COMPASS);
        ItemMeta meta = tracker.getItemMeta();
        meta.setDisplayName(TRACKER_NAME);
        meta.setLore(Arrays.asList(ChatColor.GRAY + "It points to your bed; after a", ChatColor.GRAY
                + "kill, to the victim's; once the", ChatColor.GRAY + "beds are shown, to the nearest."));
        tracker.setItemMeta(meta);
        return tracker;
    }

    /** True if this item is a bed to hide of Bed Hunt (not the Leave bed of the end of a game). */
    static boolean isBedToHide(ItemStack item) {
        return named(item, Material.BED, BED_NAME);
    }

    static boolean isTracker(ItemStack item) {
        return named(item, Material.COMPASS, TRACKER_NAME);
    }

    /** True if a player keeps this item: nobody drops it, nobody takes it at a death (the bed, the Tracker). */
    static boolean keeps(ItemStack item) {
        return isBedToHide(item) || isTracker(item);
    }

    private static boolean named(ItemStack item, Material type, String name) {
        return item != null && item.getType() == type && item.hasItemMeta() && item.getItemMeta().hasDisplayName()
                && name.equals(item.getItemMeta().getDisplayName());
    }

    /** True if a bed may take the place of this block: air, or a plant of the ground (it goes). */
    static boolean replaceable(Material type) {
        return type == Material.AIR || type == Material.LONG_GRASS || type == Material.YELLOW_FLOWER || type == Material.RED_ROSE
                || type == Material.DEAD_BUSH;
    }

    /**
     * A player puts the team's bed on the top of this block: its foot on the block above, its head
     * the way the player looks ({@link Bedwars2012Game#hideBed}). Refused, with a message, out of
     * the valley, on what is not free, or where someone stands. Once every team hid its bed, the
     * hunt begins.
     */
    void putBed(Player player, Block clicked, BlockFace face) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || phase != Phase.PLAYING || gamer.eliminated || gamer.respawning) {
            return;
        }
        Team team = gamer.team;
        if (hunting || team.hiddenBed != null) {
            takeBeds(player);
            player.sendMessage(ChatColor.RED + (team.hiddenBed != null ? "Your team's bed is already hidden."
                    : "Too late: the hunt is on."));
            return;
        }
        if (clicked == null || face != BlockFace.UP) {
            player.sendMessage(ChatColor.RED + "Put your bed on the top of a block.");
            return;
        }
        byte direction = Bedwars2012Game.direction(player.getLocation().getYaw());
        Block foot = clicked.getRelative(BlockFace.UP);
        String refused = refusal(foot, direction);
        if (refused != null) {
            player.sendMessage(ChatColor.RED + refused);
            return;
        }
        put(team, foot, direction, player.getLocation());
        for (UUID member : team.members) {
            Player mate = Bukkit.getPlayer(member);
            if (mate == null || host.gameOf(member) != this) {
                continue;
            }
            takeBeds(mate);
            mate.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "BED HIDDEN! " + ChatColor.GRAY + gamer.name
                    + " hid your bed: your Tracker points to it. You come back here after a death while it stands.");
            mate.playSound(mate.getLocation(), Sound.ORB_PICKUP, 1f, 1f);
        }
        sidebars();
        for (Team other : teams) {
            if (other.hiddenBed == null) {
                return;
            }
        }
        endHiding();
    }

    /** Why a bed cannot go with its foot on this block, its head the way of this direction; null: it can. */
    private String refusal(Block foot, byte direction) {
        Block head = foot.getRelative(Bedwars2012Game.towardsHead(direction));
        for (Block half : new Block[] {foot, head}) {
            if (!BedHuntMap.inValley(half.getX() + 0.5, half.getZ() + 0.5)) {
                return "Not on the mountains: hide your bed in the valley.";
            }
            if (!replaceable(half.getType()) || !half.getRelative(BlockFace.DOWN).getType().isSolid()) {
                return "Not enough room for your bed here: two free blocks on solid ground.";
            }
            for (Player player : instance.world().getPlayers()) {
                if (player.getGameMode() != GameMode.SPECTATOR && player.getLocation().getBlock().equals(half)) {
                    return "Not where someone stands!";
                }
            }
        }
        return null;
    }

    /** The bed of a team goes down there; its players come back at this place while it stands. */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to put a bed
    private void put(Team team, Block foot, byte direction, Location from) {
        Block head = foot.getRelative(Bedwars2012Game.towardsHead(direction));
        instance.markPlaced(foot);
        instance.markPlaced(head);
        foot.setTypeIdAndData(Material.BED_BLOCK.getId(), direction, false);
        head.setTypeIdAndData(Material.BED_BLOCK.getId(), (byte) (direction | 8), false);
        team.hiddenBed = MapPoint.block(foot);
        team.bed = true;
        Location back = from.clone();
        back.setPitch(0f);
        comeBack.put(team, back);
    }

    /**
     * Each second of the hiding: the enemies hidden again from whoever came back (a reconnection shows
     * them), how long is left; then the hunt. Each second of the hunt: the beats and the fireworks.
     */
    @Override
    void everySecond() {
        if (!hunting) {
            hideEnemies();
            int left = hunt.hideSeconds - seconds;
            if (left == 30 || left == 10 || (left > 0 && left <= 3)) {
                for (Gamer gamer : gamers.values()) {
                    Player player = Bukkit.getPlayer(gamer.id);
                    if (player != null && host.gameOf(gamer.id) == this && gamer.team.hiddenBed == null) {
                        player.sendMessage(ChatColor.RED + "Hide your bed: " + ChatColor.WHITE + left + ChatColor.RED
                                + (left == 1 ? " second left!" : " seconds left!"));
                    }
                }
            }
            if (left <= 0) {
                endHiding();
            }
        } else {
            if (beats(seconds, huntFrom, hunt.heartbeatSeconds, hunt.suddenDeath)) {
                beat();
            }
            if (fireworkDue(seconds, hunt.revealSeconds, hunt.suddenDeath)) {
                fireworks();
            }
        }
        aim();
    }

    /** True if the beds beat this second: every few seconds of the hunt, until the sudden death. */
    static boolean beats(int seconds, int huntFrom, int every, int suddenDeath) {
        int since = seconds - huntFrom;
        return seconds < suddenDeath && since > 0 && since % every == 0;
    }

    /** True if a firework rises over the beds this second: every {@value #FIREWORK_SECONDS} s from the reveal to the sudden death. */
    static boolean fireworkDue(int seconds, int reveal, int suddenDeath) {
        return seconds >= reveal && seconds < suddenDeath && (seconds - reveal) % FIREWORK_SECONDS == 0;
    }

    /**
     * The time to hide is over (or every team hid its bed): the hunt. A team that did not hide its
     * bed gets it put down for it; everyone sees everyone again.
     */
    private void endHiding() {
        if (hunting) {
            return;
        }
        hunting = true;
        huntFrom = seconds;
        for (Team team : teams) {
            if (team.hiddenBed == null) {
                putForTeam(team);
            }
        }
        showAgain(null);
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || host.gameOf(gamer.id) != this) {
                continue;
            }
            takeBeds(player);
            player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "THE HUNT IS ON!", ChatColor.WHITE + "Find and break the enemy bed");
        }
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "THE HUNT IS ON! " + ChatColor.YELLOW + "You see the enemies again"
                + " and the beds can be broken. Listen for the beats of their bed!", Sound.ENDERDRAGON_GROWL);
        for (Item item : instance.world().getEntitiesByClass(Item.class)) {
            if (isBedToHide(item.getItemStack())) {
                item.remove();
            }
        }
        aim();
        sidebars();
    }

    /** The bed of a team that did not hide it in time: next to one of its players still in, else in its tent. */
    private void putForTeam(Team team) {
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            Player player = Bukkit.getPlayer(member);
            if (player == null || gamer.eliminated || gamer.respawning || !present(gamer)) {
                continue;
            }
            Location at = player.getLocation();
            Object[] spot = around(at.getBlock(), Bedwars2012Game.direction(at.getYaw()));
            if (spot != null) {
                put(team, (Block) spot[0], (Byte) spot[1], at);
                tell(team, ChatColor.YELLOW + "Time's up: your bed was put down next to " + gamer.coloured() + ChatColor.YELLOW + ".");
                return;
            }
        }
        MapPoint tent = team.points == null ? null : team.points.bed;
        if (tent != null) {
            Object[] spot = around(tent.blockIn(instance.world()), Bedwars2012Game.direction(tent.yaw()));
            if (spot != null) {
                put(team, (Block) spot[0], (Byte) spot[1], super.spawnOf(gamers.get(team.members.get(0))));
                tell(team, ChatColor.YELLOW + "Time's up: your bed went into your tent.");
                return;
            }
        }
        team.bed = false;
        tell(team, ChatColor.RED + "Time's up: no room for your bed. Every death of your team is final!");
    }

    /**
     * The nearest place around this block ({@value #AUTO_RADIUS} blocks at most, a block up or down)
     * where a bed fits, this way first: {foot, direction}; null where none does.
     */
    private Object[] around(Block start, byte first) {
        for (int r = 0; r <= AUTO_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    for (int dy : new int[] {0, -1, 1}) {
                        Block foot = start.getRelative(dx, dy, dz);
                        for (int turn = 0; turn < 4; turn++) {
                            byte direction = (byte) ((first + turn) & 3);
                            if (refusal(foot, direction) == null) {
                                return new Object[] {foot, direction};
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    /** A message to the players of a team still in the game. */
    private void tell(Team team, String message) {
        for (UUID member : team.members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null && host.gameOf(member) == this) {
                player.sendMessage(message);
            }
        }
    }

    /** The beds to hide go from this player's inventory and cursor. */
    private static void takeBeds(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isBedToHide(contents[i])) {
                player.getInventory().setItem(i, null);
            }
        }
        if (isBedToHide(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
        }
    }

    // --- Who sees whom ----------------------------------------------------------------------------

    /** While the beds are hidden, the players of a team do not see those of the others (only those they saw). */
    private void hideEnemies() {
        for (Gamer viewer : gamers.values()) {
            Player seer = Bukkit.getPlayer(viewer.id);
            if (seer == null || !present(viewer)) {
                continue;
            }
            for (Gamer target : gamers.values()) {
                Player seen = Bukkit.getPlayer(target.id);
                if (target.team == viewer.team || seen == null || !present(target) || !seer.canSee(seen)) {
                    continue;
                }
                seer.hidePlayer(seen);
                Set<UUID> hidden = unseen.get(viewer.id);
                if (hidden == null) {
                    hidden = new HashSet<>();
                    unseen.put(viewer.id, hidden);
                }
                hidden.add(target.id);
            }
        }
    }

    /** Those this game hid are seen again: all of them (null), or only those this player did not see and who did not see them. */
    private void showAgain(UUID only) {
        for (Iterator<Map.Entry<UUID, Set<UUID>>> it = unseen.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Set<UUID>> entry = it.next();
            boolean all = only == null || only.equals(entry.getKey());
            Player seer = Bukkit.getPlayer(entry.getKey());
            for (Iterator<UUID> targets = entry.getValue().iterator(); targets.hasNext();) {
                UUID target = targets.next();
                if (!all && !only.equals(target)) {
                    continue;
                }
                Player seen = Bukkit.getPlayer(target);
                if (seer != null && seen != null) {
                    seer.showPlayer(seen);
                }
                targets.remove();
            }
            if (entry.getValue().isEmpty()) {
                it.remove();
            }
        }
    }

    /** A player gone from the game: seen again by those who did not see them, and seeing them again. */
    @Override
    void left(Gamer gamer) {
        showAgain(gamer.id);
    }

    @Override
    void end(Team winner) {
        showAgain(null);
        super.end(winner);
    }

    @Override
    void close() {
        showAgain(null);
        super.close();
    }

    @Override
    void abort() {
        showAgain(null);
        super.abort();
    }

    // --- The beds ---------------------------------------------------------------------------------

    /** Only the beds the teams hid count as beds, while they stand. */
    @Override
    Team bedTeam(Block block) {
        for (Team team : teams) {
            if (!team.bed || team.hiddenBed == null) {
                continue;
            }
            for (Block half : Instance.bedOf(team.hiddenBed.blockIn(instance.world()))) {
                if (half.equals(block)) {
                    return team;
                }
            }
        }
        return null;
    }

    /** No bed is broken while they are hidden: only once the hunt is on. */
    @Override
    void breakBed(Player breaker, Team team) {
        if (!hunting) {
            breaker.sendMessage(ChatColor.RED + "Not yet: the beds can be broken once the hunt is on.");
            return;
        }
        super.breakBed(breaker, team);
    }

    @Override
    void destroyBed(Team team) {
        super.destroyBed(team);
        team.hiddenBed = null;
        comeBack.remove(team);
    }

    /** No death is final while the beds are hidden; then, without a bed. */
    @Override
    boolean finalDeath(Gamer gamer) {
        return hunting && !gamer.team.bed;
    }

    /** Back where the team's bed was put from while it stands; else at the team's camp. */
    @Override
    Location spawnOf(Gamer gamer) {
        Location back = gamer.team.bed ? comeBack.get(gamer.team) : null;
        return back != null ? back.clone() : super.spawnOf(gamer);
    }

    /**
     * A death: the player waits blind to come back (nobody looks for the beds from the sky). A kill
     * while the victim's bed stands shows that bed to the killer's team on its Tracker for a while.
     */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        Player player = Bukkit.getPlayer(victim.id);
        if (!finalKill && player != null) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, (respawnSeconds(victim) + 2) * 20, 0, false, false),
                    true);
        }
        if (author == null || finalKill || !hunting || hunt.killRevealSeconds <= 0 || !victim.team.bed
                || victim.team.hiddenBed == null) {
            return;
        }
        shown.put(author.team, victim.team);
        shownUntil.put(author.team, seconds + hunt.killRevealSeconds);
        for (UUID member : author.team.members) {
            Player mate = Bukkit.getPlayer(member);
            if (mate != null && host.gameOf(member) == this) {
                mate.sendMessage(ChatColor.GOLD + "Kill! " + ChatColor.YELLOW + "Your Tracker points to the "
                        + victim.team.color.coloured() + " Bed" + ChatColor.YELLOW + " for " + hunt.killRevealSeconds + " seconds.");
                mate.playSound(mate.getLocation(), Sound.NOTE_PLING, 1f, 1.5f);
            }
        }
        aim();
    }

    /** A player waiting to come back stays at the spectators' point. */
    @Override
    Location keepIn(Player player, Location from, Location to) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || !gamer.respawning || phase != Phase.PLAYING) {
            return null;
        }
        Location watch = watchPoint();
        if (to.getWorld() == watch.getWorld() && to.distanceSquared(watch) <= HOLD * HOLD) {
            return null;
        }
        watch.setYaw(to.getYaw());
        watch.setPitch(to.getPitch());
        return watch;
    }

    /** Each standing bed beats: a drum heard around it, twice, and hearts over it. */
    private void beat() {
        final World world = instance.world();
        final List<Location> beds = new ArrayList<>();
        for (Team team : teams) {
            if (team.bed && team.hiddenBed != null) {
                Location at = team.hiddenBed.blockIn(world).getLocation().add(0.5, 0.6, 0.5);
                beds.add(at);
                world.playSound(at, Sound.NOTE_BASS_DRUM, BEAT_VOLUME, 0.7f);
                world.spigot().playEffect(at.clone().add(0, 0.4, 0), Effect.HEART, 0, 0, 0.4f, 0.3f, 0.4f, 0f, 4, 32);
            }
        }
        if (!beds.isEmpty()) {
            later(5L, () -> {
                for (Location at : beds) {
                    if (at.getBlock().getType() == Material.BED_BLOCK) {
                        world.playSound(at, Sound.NOTE_BASS_DRUM, BEAT_VOLUME, 0.6f);
                    }
                }
            });
        }
    }

    /** A firework of the team's colour rises over each standing bed. */
    private void fireworks() {
        World world = instance.world();
        for (Team team : teams) {
            if (!team.bed || team.hiddenBed == null) {
                continue;
            }
            Location at = team.hiddenBed.blockIn(world).getLocation().add(0.5, 1, 0.5);
            Firework firework = world.spawn(at, Firework.class);
            FireworkMeta meta = firework.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.BALL_LARGE).withColor(team.color.leather())
                    .withTrail().build());
            meta.setPower(1);
            firework.setFireworkMeta(meta);
        }
    }

    // --- The Trackers -----------------------------------------------------------------------------

    /** Each player's Tracker points to the bed of {@link #tracked}, or to their camp. */
    private void aim() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || gamer.eliminated || !present(gamer)) {
                continue;
            }
            Team team = tracked(gamer, player.getLocation());
            player.setCompassTarget(team == null ? super.spawnOf(gamer)
                    : team.hiddenBed.blockIn(instance.world()).getLocation().add(0.5, 0, 0.5));
        }
    }

    /**
     * The team whose bed this player's Tracker points to: the one a kill shows their team, for a
     * while; once the beds are shown, the nearest enemy bed; else their own bed. Null: none of these
     * stands (it points to their camp).
     */
    private Team tracked(Gamer gamer, Location from) {
        Team own = gamer.team;
        Team kill = shown.get(own);
        Integer until = shownUntil.get(own);
        if (kill != null && until != null && seconds < until && kill.bed && kill.hiddenBed != null) {
            return kill;
        }
        if (seconds >= hunt.revealSeconds) {
            Team nearest = null;
            double best = Double.MAX_VALUE;
            for (Team team : teams) {
                if (team == own || !team.bed || team.hiddenBed == null) {
                    continue;
                }
                double dx = team.hiddenBed.x() + 0.5 - from.getX();
                double dz = team.hiddenBed.z() + 0.5 - from.getZ();
                if (dx * dx + dz * dz < best) {
                    best = dx * dx + dz * dz;
                    nearest = team;
                }
            }
            if (nearest != null) {
                return nearest;
            }
        }
        return own.bed && own.hiddenBed != null ? own : null;
    }

    private String trackerLine(Gamer viewer) {
        Player player = Bukkit.getPlayer(viewer.id);
        Team team = player == null ? null : tracked(viewer, player.getLocation());
        String what = team == null ? ChatColor.GRAY + "your camp" : team == viewer.team ? ChatColor.GREEN + "your bed"
                : team.color.coloured() + " Bed";
        Integer until = shownUntil.get(viewer.team);
        if (team != null && team != viewer.team && team == shown.get(viewer.team) && until != null && until > seconds) {
            what += ChatColor.GRAY + " (" + (until - seconds) + "s)";
        }
        return ChatColor.WHITE + "Tracker: " + what;
    }

    // --- The timed events and the end -------------------------------------------------------------

    @Override
    void events() {
        if (seconds == hunt.revealSeconds) {
            reveal();
        }
        if (seconds == hunt.suddenDeath) {
            suddenDeath();
        }
        if (seconds == hunt.duration - 60 && hunt.duration - 60 > hunt.suddenDeath) {
            broadcast(ChatColor.YELLOW + "One minute left: then the team with the most players left wins.", Sound.NOTE_STICKS);
        }
        if (seconds >= hunt.duration) {
            Map<Team, Integer> left = new LinkedHashMap<>();
            Map<Team, Integer> kills = new LinkedHashMap<>();
            for (Team team : teams) {
                left.put(team, alive(team));
                kills.put(team, kills(team));
            }
            Team ahead = ahead(left, kills);
            broadcast(ChatColor.YELLOW + (ahead == null ? "Time is up: the game ends in a draw."
                    : "Time is up: " + ahead.color.coloured() + ChatColor.YELLOW + " is ahead and wins."), Sound.NOTE_BASS);
            end(ahead);
        }
    }

    /** The team with the most players left; between those with as many, the one with the most kills; null: as many. */
    static <T> T ahead(Map<T, Integer> left, Map<T, Integer> kills) {
        if (left.isEmpty()) {
            return null;
        }
        T leader = RoundsBedFightGame.leader(left);
        if (leader != null) {
            return leader;
        }
        int most = Collections.max(left.values());
        Map<T, Integer> tied = new LinkedHashMap<>();
        for (Map.Entry<T, Integer> entry : left.entrySet()) {
            if (entry.getValue() == most) {
                Integer count = kills.get(entry.getKey());
                tied.put(entry.getKey(), count == null ? 0 : count);
            }
        }
        return RoundsBedFightGame.leader(tied);
    }

    /** The beds are shown: a firework over each one from now on, the Trackers on the nearest enemy bed; more loot in the chests. */
    private void reveal() {
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "BEDS REVEALED! " + ChatColor.YELLOW + "A firework rises over every bed"
                + " now, and your Tracker points to the nearest enemy bed. The chests have more loot!", Sound.LEVEL_UP);
        title(ChatColor.GOLD + "" + ChatColor.BOLD + "BEDS REVEALED", ChatColor.WHITE + "Follow your Tracker!");
        for (Map.Entry<Long, Inventory> chest : loot.entrySet()) {
            fill(chest.getValue(), tiers.get(chest.getKey()));
        }
    }

    private void suddenDeath() {
        for (Team team : teams) {
            if (team.bed) {
                destroyBed(team);
            }
        }
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "SUDDEN DEATH! " + ChatColor.RED + "All beds have been destroyed:"
                + " nobody comes back any more.", Sound.ENDERDRAGON_GROWL);
        title(ChatColor.RED + "" + ChatColor.BOLD + "SUDDEN DEATH", ChatColor.WHITE + "Nobody respawns any more!");
        sidebars();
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

    private int kills(Team team) {
        int kills = 0;
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            kills += gamer.kills + gamer.finalKills;
        }
        return kills;
    }

    // --- The loot ---------------------------------------------------------------------------------

    /** Four times a second: an armour taken from a chest is worn at once. */
    @Override
    void quarter() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && !gamer.eliminated && !gamer.respawning && present(gamer)) {
                FireballRoyaleGame.wearFound(this, player, gamer);
            }
        }
    }

    /** A kill: the killer takes what the victim found (not the wooden sword, the bed nor the Tracker), and an armour as good. */
    @Override
    void loot(Player victim, Player killer) {
        Gamer gamer = gamers.get(killer.getUniqueId());
        Gamer dead = gamers.get(victim.getUniqueId());
        if (gamer == null || dead == null || gamer.eliminated || gamer.respawning) {
            return;
        }
        int taken = 0;
        PlayerInventory from = victim.getInventory();
        ItemStack[] contents = from.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() == Material.AIR || keptOnDeath(item)) {
                continue;
            }
            from.setItem(slot, null);
            hand(killer, item);
            taken++;
        }
        if (dead.armor > 0) {
            hand(killer, FireballRoyaleGame.armourItem(dead.armor));
            taken++;
        }
        if (taken > 0) {
            killer.sendMessage(ChatColor.GOLD + "You took the loot of " + dead.coloured() + ChatColor.GOLD + ".");
            killer.updateInventory();
        }
    }

    /** Any other death: what the player found falls where they died. */
    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        Location at = victim.getLocation();
        if (at.getY() <= instance.map().voidY() + 1) {
            return;
        }
        PlayerInventory inventory = victim.getInventory();
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item != null && item.getType() != Material.AIR && !keptOnDeath(item)) {
                inventory.setItem(slot, null);
                victim.getWorld().dropItemNaturally(at, item);
            }
        }
    }

    /** What a death takes away rather than gives: the wooden sword of the kit, the pickaxe (given again), the bed, the Tracker. */
    static boolean keptOnDeath(ItemStack item) {
        return item.getType() == Material.WOOD_SWORD || pickaxeTier(item) > 0 || keeps(item);
    }

    /** Into the player's inventory, or at their feet without room. */
    private static void hand(Player player, ItemStack item) {
        for (ItemStack left : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }

    /** The beds and the Trackers lying on the ground are nobody's to take. */
    @Override
    boolean refusesPickup(Player player, Item item) {
        return keeps(item.getItemStack());
    }

    /** A loot chest of this tier at this point, on the first free block from it up (three at most). */
    private void lootChest(MapPoint point, int tier) {
        Block block = point.blockIn(instance.world());
        for (int up = 0; up < 3 && block.getType() != Material.AIR; up++) {
            block = block.getRelative(BlockFace.UP);
        }
        if (block.getType() != Material.AIR) {
            return;
        }
        lootChest(block, tier, CHEST_NAMES[tier - 1]);
    }

    /** A loot chest of this tier, of this name, there. */
    private void lootChest(Block block, int tier, String name) {
        instance.build(block, Material.CHEST, (byte) 0);
        Inventory chest = Bukkit.createInventory(null, 27, name);
        fill(chest, tier);
        long key = Instance.key(block.getX(), block.getY(), block.getZ());
        loot.put(key, chest);
        tiers.put(key, tier);
    }

    /** A draw of the loot of its tier goes into the chest, in free slots drawn at random (what is in it stays). */
    private void fill(Inventory chest, int tier) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<String> table = GameItem.loot(LOOT[tier - 1], tier, offeredItems());
        Collections.shuffle(table, random);
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < chest.getSize(); slot++) {
            ItemStack there = chest.getItem(slot);
            if (there == null || there.getType() == Material.AIR) {
                slots.add(slot);
            }
        }
        Collections.shuffle(slots, random);
        int count = Math.min(Math.min(DRAWS[tier - 1], table.size()), slots.size());
        for (int i = 0; i < count; i++) {
            ItemStack item = lootItem(table.get(i));
            if (item != null) {
                chest.setItem(slots.get(i), item);
            }
        }
    }

    /** The item of an entry of the loot ("arrow 8"): an armour to wear, a resource, or the item of the shop. */
    private ItemStack lootItem(String entry) {
        String id = FireballRoyaleGame.lootId(entry);
        int amount = FireballRoyaleGame.lootAmount(entry);
        GameItem special = GameItem.byId(id);
        if (special != null) {
            // one of the new items of this mode (objets-speciaux.<item>.jeux)
            return special.create(amount);
        }
        int armour = FireballRoyaleGame.armourOfLoot(id);
        if (armour > 0) {
            return FireballRoyaleGame.armourItem(armour);
        }
        Material resource = resourceOfLoot(id);
        if (resource != null) {
            return new ItemStack(resource, amount);
        }
        ShopItem item = catalog.byId(id);
        if (item == null || gamers.isEmpty()) {
            return null;
        }
        ItemStack stack = stack(item, gamers.values().iterator().next());
        stack.setAmount(amount);
        return stack;
    }

    /** The resource an entry of the loot gives ("iron_ingot", "gold_ingot", "diamond"), null for any other. */
    static Material resourceOfLoot(String id) {
        switch (id) {
            case "iron_ingot":
                return Material.IRON_INGOT;
            case "gold_ingot":
                return Material.GOLD_INGOT;
            case "diamond":
                return Material.DIAMOND;
            default:
                return null;
        }
    }

    /** A loot chest holds its loot, for whoever gets there first. */
    @Override
    Inventory chest(Block block, Gamer gamer) {
        Inventory chest = loot.get(Instance.key(block.getX(), block.getY(), block.getZ()));
        return chest != null ? chest : super.chest(block, gamer);
    }

    /** A chest hit with iron, gold or diamonds in hand: they stay in hand (the loot chests are nobody's to fill). */
    @Override
    void deposit(Player player, Block block) {
    }

    // --- Survival: what the game puts on the Rago Wilds ------------------------------------------

    /**
     * For this game only, drawn at random on the open ground ({@link BedHuntMap.Survey}): the
     * workbenches by the landmarks, the diamond outcrops (one high on the Crag, one round the Great
     * Oak), the gold ones, the buried chests of the exposed places, the iron outcrops, the other
     * buried chests; each {@value #APART} blocks at least from the others and from the chests of the
     * map.
     */
    private void dress(BedwarsMap map) {
        World world = instance.world();
        Random random = ThreadLocalRandom.current();
        List<int[]> used = new ArrayList<>();
        for (MapPoint point : chestPoints(map)) {
            used.add(new int[] {point.blockX(), point.blockY(), point.blockZ()});
        }
        for (MapPoint point : map.diamonds()) {
            used.add(new int[] {point.blockX(), point.blockY(), point.blockZ()});
        }
        for (int[] bench : survey.benches) {
            if (put(world.getBlockAt(bench[0], bench[1], bench[2]), Material.WORKBENCH, 0)) {
                used.add(bench);
            }
        }
        List<int[]> diamonds = draw(only(survey.outcrops, spot -> BedHuntMap.onHeights(spot[0], spot[1], spot[2])), 1, APART,
                used, random);
        diamonds.addAll(draw(only(survey.outcrops, spot -> BedHuntMap.inMiddle(spot[0], spot[2])),
                DIAMOND_OUTCROPS - diamonds.size(), APART, used, random));
        for (int[] at : diamonds) {
            outcrop(at, Material.DIAMOND_ORE, Material.GOLD_ORE, random);
        }
        for (int[] at : draw(only(survey.outcrops, spot -> spot[0] * spot[0] + spot[2] * spot[2] <= GOLD_WITHIN * GOLD_WITHIN),
                GOLD_OUTCROPS, APART, used, random)) {
            outcrop(at, Material.GOLD_ORE, Material.IRON_ORE, random);
        }
        for (int[] at : draw(only(survey.ground, spot -> BedHuntMap.exposed(spot[0], spot[1], spot[2])), EXPOSED_CHESTS, APART,
                used, random)) {
            buriedChest(at, 2);
        }
        for (int[] at : draw(survey.outcrops, IRON_OUTCROPS, APART, used, random)) {
            outcrop(at, Material.IRON_ORE, Material.IRON_ORE, random);
        }
        for (int[] at : draw(survey.ground, BURIED_CHESTS, APART, used, random)) {
            buriedChest(at, 1);
        }
    }

    /** The spots of these that pass this test. */
    static List<int[]> only(List<int[]> spots, Predicate<int[]> test) {
        List<int[]> kept = new ArrayList<>();
        for (int[] spot : spots) {
            if (test.test(spot)) {
                kept.add(spot);
            }
        }
        return kept;
    }

    /**
     * Up to this many spots ({x, y, z}) drawn at random among these, each this far at least (across)
     * from those used already, which they join.
     */
    static List<int[]> draw(List<int[]> spots, int count, int apart, List<int[]> used, Random random) {
        List<int[]> order = new ArrayList<>(spots);
        Collections.shuffle(order, random);
        List<int[]> drawn = new ArrayList<>();
        for (int[] spot : order) {
            if (drawn.size() >= count) {
                break;
            }
            if (farFrom(spot, used, apart)) {
                drawn.add(spot);
                used.add(spot);
            }
        }
        return drawn;
    }

    static boolean farFrom(int[] spot, List<int[]> others, int apart) {
        for (int[] other : others) {
            int dx = spot[0] - other[0];
            int dz = spot[2] - other[2];
            if (dx * dx + dz * dz < apart * apart) {
                return false;
            }
        }
        return true;
    }

    /**
     * An outcrop of stone on the open ground at {x, top, z}: its middle two blocks high, that ore on
     * top, seen from afar; its open sides a block high, one of them of the other ore.
     */
    private void outcrop(int[] at, Material top, Material side, Random random) {
        World world = instance.world();
        if (!put(world.getBlockAt(at[0], at[1] + 1, at[2]), Material.STONE, 0)) {
            return;
        }
        put(world.getBlockAt(at[0], at[1] + 2, at[2]), top, 0);
        List<int[]> sides = survey.sides(at[0], at[1], at[2]);
        int ore = sides.isEmpty() ? -1 : random.nextInt(sides.size());
        for (int i = 0; i < sides.size(); i++) {
            int[] spot = sides.get(i);
            // a little andesite in the stone, as in the rock of the map
            put(world.getBlockAt(spot[0], spot[1] + 1, spot[2]), i == ore ? side : Material.STONE,
                    i == ore || random.nextInt(3) > 0 ? 0 : 5);
        }
    }

    /** A chest of this tier in the ground at {x, top, z}: its lid level with the grass. */
    private void buriedChest(int[] at, int tier) {
        Block block = instance.world().getBlockAt(at[0], at[1], at[2]);
        if (!NATURAL.contains(block.getType())) {
            return;
        }
        Block above = block.getRelative(BlockFace.UP);
        if (BedHuntMap.Survey.PLANTS.contains(above.getType())) {
            instance.build(above, Material.AIR, (byte) 0);
        }
        lootChest(block, tier, BURIED_NAMES[tier - 1]);
    }

    /** A block of the game where the map has air or a plant (the plant over it goes too): false where something else is. */
    private boolean put(Block block, Material type, int data) {
        if (block.getType() != Material.AIR && !BedHuntMap.Survey.PLANTS.contains(block.getType())) {
            return false;
        }
        instance.build(block, type, (byte) data);
        Block above = block.getRelative(BlockFace.UP);
        if (BedHuntMap.Survey.PLANTS.contains(above.getType())) {
            instance.build(above, Material.AIR, (byte) 0);
        }
        return true;
    }

    // --- Survival: breaking the map ----------------------------------------------------------------

    /** On the Rago Wilds, the ground, the rock and the trees break (where {@link #whyKept} lets them). */
    @Override
    boolean breaksMap(Block block) {
        return survey != null && NATURAL.contains(block.getType());
    }

    /**
     * On the Rago Wilds: the blocks of the map nobody breaks, and why (nothing said for a plant hit
     * in a fight). The beds and what the players placed follow the usual rules.
     */
    @Override
    String cannotBreak(Block block) {
        if (survey == null || block.getType() == Material.BED_BLOCK || instance.isPlaced(block)) {
            return null;
        }
        String why = whyKept(block);
        return why != null && loose(block.getType()) ? "" : why;
    }

    /** Why a player may not break this block of the Rago Wilds; null: they may. */
    private String whyKept(Block block) {
        int x = block.getX();
        int z = block.getZ();
        if (!NATURAL.contains(block.getType())) {
            return "Only the ground, the rock and the trees break.";
        }
        if (!BedHuntMap.inValley(x + 0.5, z + 0.5)) {
            return "Not the mountains: they close the valley.";
        }
        if (survey.kept(x, z)) {
            return "Not here: the buildings and the camps stay as they are.";
        }
        if (!survey.holds(x, block.getY(), z)) {
            return "Not so deep: the void is under the ground.";
        }
        for (BlockFace face : WET_SIDES) {
            if (block.getRelative(face).isLiquid()) {
                return "Not next to the water.";
            }
        }
        return null;
    }

    /**
     * A block of the map broken: the game breaks it itself, without the server's drop and without
     * waking what stands round it (no sand falls, no water flows); it drops what {@link #drop} says,
     * what stood on it goes too. An ore the pickaxe in hand cannot mine stays, with a message.
     */
    @Override
    @SuppressWarnings("deprecation") // Block#getTypeId: the data of the effect of a broken block
    boolean takesMapBlock(Player player, Block block) {
        if (survey == null) {
            return false;
        }
        Material type = block.getType();
        int tier = pickaxeTier(player.getItemInHand());
        String weak = tooWeak(type, tier);
        if (weak != null) {
            player.sendMessage(ChatColor.RED + weak);
            player.playSound(player.getLocation(), Sound.VILLAGER_NO, 1f, 1f);
            return true;
        }
        ItemStack drop = drop(type, tier);
        takeAttached(block);
        int id = block.getTypeId();
        block.setType(Material.AIR, false);
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        block.getWorld().playEffect(at, Effect.STEP_SOUND, id);
        if (drop != null) {
            Item item = block.getWorld().dropItem(at, drop);
            item.setVelocity(new Vector(0, 0.1, 0));
        }
        return true;
    }

    /** What stands on this block or hangs on its sides goes with it (a flower, a torch, a rail): back after the game. */
    private void takeAttached(Block block) {
        Block above = block.getRelative(BlockFace.UP);
        while (loose(above.getType())) {
            instance.markBroken(above);
            above.setType(Material.AIR, false);
            above = above.getRelative(BlockFace.UP);
        }
        for (BlockFace face : SIDES) {
            Block side = block.getRelative(face);
            if (side.getType() == Material.AIR) {
                continue;
            }
            MaterialData data = side.getState().getData();
            if (data instanceof Attachable && side.getRelative(((Attachable) data).getAttachedFace()).equals(block)) {
                instance.markBroken(side);
                side.setType(Material.AIR, false);
            }
        }
    }

    /** True for what cannot stand without the block under it (a plant, a torch, a rail): not air, a liquid nor a bed. */
    static boolean loose(Material type) {
        return type != Material.AIR && !type.isSolid() && type != Material.BED_BLOCK && type != Material.WATER
                && type != Material.STATIONARY_WATER && type != Material.LAVA && type != Material.STATIONARY_LAVA;
    }

    /** The tier of a pickaxe (1 wooden or golden, 2 stone, 3 iron or diamond), 0 for anything else. */
    static int pickaxeTier(ItemStack item) {
        if (item == null) {
            return 0;
        }
        switch (item.getType()) {
            case WOOD_PICKAXE:
            case GOLD_PICKAXE:
                return 1;
            case STONE_PICKAXE:
                return 2;
            case IRON_PICKAXE:
            case DIAMOND_PICKAXE:
                return 3;
            default:
                return 0;
        }
    }

    /** The pickaxe an ore needs (as in survival: stone for iron, iron for gold and diamonds); 0 for any other block. */
    static int needs(Material type) {
        switch (type) {
            case IRON_ORE:
                return 2;
            case GOLD_ORE:
            case DIAMOND_ORE:
                return 3;
            default:
                return 0;
        }
    }

    /** Why a pickaxe of this tier does not mine this block (null: it does). */
    static String tooWeak(Material type, int tier) {
        int need = needs(type);
        return tier >= need ? null : "You need a " + PICKAXE_NAMES[need] + " to mine this ore!";
    }

    /**
     * What a block of the map drops, broken with a pickaxe of this tier (0: none): a log for a log;
     * cobblestone for the rock, with a pickaxe; the ingot or the diamond for an ore (no furnace);
     * nothing for the rest (the ground, the leaves, the plants).
     */
    static ItemStack drop(Material type, int tier) {
        switch (type) {
            case LOG:
            case LOG_2:
                return new ItemStack(Material.LOG);
            case STONE:
            case COBBLESTONE:
            case MOSSY_COBBLESTONE:
            case COAL_ORE:
                return tier >= 1 ? new ItemStack(Material.COBBLESTONE) : null;
            case IRON_ORE:
                return tier >= needs(type) ? new ItemStack(Material.IRON_INGOT) : null;
            case GOLD_ORE:
                return tier >= needs(type) ? new ItemStack(Material.GOLD_INGOT) : null;
            case DIAMOND_ORE:
                return tier >= needs(type) ? new ItemStack(Material.DIAMOND) : null;
            default:
                return null;
        }
    }

    // --- Survival: the workbenches -------------------------------------------------------------------

    /** A right click on a workbench of the Rago Wilds opens what it crafts. */
    @Override
    boolean clickedBlock(Player player, Block block) {
        if (survey == null || block.getType() != Material.WORKBENCH) {
            return false;
        }
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer != null && phase == Phase.PLAYING && !gamer.eliminated && !gamer.respawning && host.gameOf(gamer.id) == this) {
            openBench(player, gamer);
        }
        return true;
    }

    /** What the workbench crafts, each with its cost and what the player has. */
    private void openBench(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        int[] have = count(inventory.getContents());
        List<ItemStack> options = new ArrayList<>();
        for (Recipe recipe : Recipe.values()) {
            List<String> lore = new ArrayList<>();
            for (int i = 0; i < recipe.cost.length; i++) {
                if (recipe.cost[i] > 0) {
                    lore.add((have[i] >= recipe.cost[i] ? ChatColor.GREEN : ChatColor.RED) + "" + recipe.cost[i] + " "
                            + RESOURCES[i] + ChatColor.GRAY + " (you have " + have[i] + ")");
                }
            }
            String already = already(recipe, pickaxeOf(gamer), bestSword(inventory.getContents()), gamer.armor);
            boolean pays = pays(have, recipe.cost);
            lore.add("");
            lore.add(already != null ? ChatColor.GRAY + already : pays ? ChatColor.YELLOW + "Click to craft!"
                    : ChatColor.RED + "Not enough resources.");
            options.add(ChoiceMenu.option(recipe.icon, (short) 0, (already == null && pays ? ChatColor.GREEN : ChatColor.RED)
                    + recipe.title, lore));
        }
        ChoiceMenu.open(player, BENCH_TITLE, options, (who, index) -> craft(who, Recipe.values()[index]));
    }

    /** A click in the menu of a workbench: it crafts, if the player has what it costs and nothing as good. */
    private void craft(final Player player, Recipe recipe) {
        final Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || phase != Phase.PLAYING || gamer.eliminated || gamer.respawning || host.gameOf(gamer.id) != this) {
            player.closeInventory();
            return;
        }
        PlayerInventory inventory = player.getInventory();
        String already = already(recipe, pickaxeOf(gamer), bestSword(inventory.getContents()), gamer.armor);
        int[] have = count(inventory.getContents());
        if (already != null || !pays(have, recipe.cost)) {
            player.sendMessage(ChatColor.RED + (already != null ? already : "Not enough resources: you need "
                    + missing(have, recipe.cost) + "."));
            player.playSound(player.getLocation(), Sound.VILLAGER_NO, 1f, 1f);
            return;
        }
        pay(inventory, recipe.cost);
        switch (recipe.kind) {
            case PICKAXE:
                pickaxes.put(gamer.id, recipe.tier);
                give(player, gamer, pickaxeItem(recipe.tier), Category.TOOLS, takeAway(inventory, PICKAXES));
                break;
            case SWORD:
                give(player, gamer, shopStack(SWORD_IDS[recipe.tier], SWORDS[recipe.tier], gamer), Category.MELEE,
                        takeAway(inventory, new Material[] {Material.WOOD_SWORD}));
                break;
            case ARMOUR:
                gamer.armor = recipe.tier;
                wearArmor(player, gamer);
                break;
            default:
                give(player, gamer, shopStack("golden_apple", Material.GOLDEN_APPLE, gamer), null);
                break;
        }
        player.updateInventory();
        player.sendMessage(ChatColor.GREEN + "Crafted " + recipe.title + "!");
        player.playSound(player.getLocation(), Sound.ANVIL_USE, 0.6f, 1.2f);
        later(1L, () -> {
            if (player.isOnline() && ChoiceMenu.isOpen(player) && BENCH_TITLE.equals(player.getOpenInventory().getTitle())) {
                openBench(player, gamer);
            }
        });
    }

    /** The item of the shop of this id, as this player's team has it; else a plain one of this kind. */
    private ItemStack shopStack(String id, Material fallback, Gamer gamer) {
        ShopItem item = catalog.byId(id);
        return item != null ? stack(item, gamer) : new ItemStack(fallback);
    }

    /** The pickaxe of this tier: it never breaks. */
    static ItemStack pickaxeItem(int tier) {
        ItemStack pickaxe = new ItemStack(PICKAXES[tier]);
        ItemMeta meta = pickaxe.getItemMeta();
        meta.spigot().setUnbreakable(true);
        pickaxe.setItemMeta(meta);
        return pickaxe;
    }

    private int pickaxeOf(Gamer gamer) {
        Integer pickaxe = pickaxes.get(gamer.id);
        return pickaxe == null ? 0 : pickaxe;
    }

    /** The items of these kinds go from the inventory: the slot of the first, or -1. */
    private static int takeAway(PlayerInventory inventory, Material[] kinds) {
        int first = -1;
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] != null && Arrays.asList(kinds).contains(contents[slot].getType())) {
                inventory.setItem(slot, null);
                if (first < 0) {
                    first = slot;
                }
            }
        }
        return first;
    }

    /** Why a player with this pickaxe, this sword and this armour (their tiers) may not craft this (null: they may). */
    static String already(Recipe recipe, int pickaxe, int sword, int armour) {
        switch (recipe.kind) {
            case PICKAXE:
                return pickaxe >= recipe.tier ? "You already have as good a pickaxe." : null;
            case SWORD:
                return sword >= recipe.tier ? "You already have as good a sword." : null;
            case ARMOUR:
                return armour >= recipe.tier ? "You already wear as good an armour." : null;
            default:
                return null;
        }
    }

    /** The tier of the best sword among these items: 0 wooden (or none), 1 stone, 2 iron, 3 diamond. */
    static int bestSword(ItemStack[] contents) {
        int best = 0;
        for (ItemStack item : contents) {
            if (item == null) {
                continue;
            }
            for (int tier = 1; tier < SWORDS.length; tier++) {
                if (item.getType() == SWORDS[tier]) {
                    best = Math.max(best, tier);
                }
            }
        }
        return best;
    }

    /** Which resource of the workbenches an item is (its index in {@link #RESOURCES}), -1 for none. */
    static int resource(Material type) {
        switch (type) {
            case LOG:
            case LOG_2:
                return 0;
            case COBBLESTONE:
                return 1;
            case IRON_INGOT:
                return 2;
            case GOLD_INGOT:
                return 3;
            case DIAMOND:
                return 4;
            default:
                return -1;
        }
    }

    /** How much of each resource these items hold. */
    static int[] count(ItemStack[] contents) {
        int[] have = new int[RESOURCES.length];
        for (ItemStack item : contents) {
            int which = item == null ? -1 : resource(item.getType());
            if (which >= 0) {
                have[which] += item.getAmount();
            }
        }
        return have;
    }

    static boolean pays(int[] have, int[] cost) {
        for (int i = 0; i < cost.length; i++) {
            if (have[i] < cost[i]) {
                return false;
            }
        }
        return true;
    }

    /** What is missing to pay this cost: "2 Iron, 1 Wood". */
    static String missing(int[] have, int[] cost) {
        StringBuilder missing = new StringBuilder();
        for (int i = 0; i < cost.length; i++) {
            if (have[i] < cost[i]) {
                missing.append(missing.length() > 0 ? ", " : "").append(cost[i] - have[i]).append(' ').append(RESOURCES[i]);
            }
        }
        return missing.toString();
    }

    /** The cost goes from the inventory, the first stacks first. */
    private static void pay(PlayerInventory inventory, int[] cost) {
        int[] left = cost.clone();
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            int which = item == null ? -1 : resource(item.getType());
            if (which < 0 || left[which] <= 0) {
                continue;
            }
            int taken = Math.min(left[which], item.getAmount());
            left[which] -= taken;
            if (taken == item.getAmount()) {
                inventory.setItem(slot, null);
            } else {
                item.setAmount(item.getAmount() - taken);
                inventory.setItem(slot, item);
            }
        }
    }

    // --- The sidebar ------------------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(nextEvent());
        lines.add("");
        for (Team team : teams) {
            int alive = alive(team);
            // while the beds are hidden: hidden yet or not; then: the bed stands, else the players left
            String state = !hunting ? (team.hiddenBed != null ? ChatColor.GREEN + CHECK : ChatColor.YELLOW + "?")
                    : team.bed ? ChatColor.GREEN + CHECK : alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS;
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + state
                    + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        lines.add(trackerLine(viewer));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + (viewer.kills + viewer.finalKills));
        lines.add(ChatColor.WHITE + "Beds Broken: " + ChatColor.GREEN + viewer.beds);
        return lines;
    }

    /** What comes next, and when. */
    private String nextEvent() {
        if (phase == Phase.STARTING) {
            return ChatColor.WHITE + "Starting...";
        }
        if (!hunting) {
            return ChatColor.WHITE + "Hide your bed: " + ChatColor.GREEN + clock(Math.max(0, hunt.hideSeconds - seconds));
        }
        if (seconds < hunt.revealSeconds) {
            return ChatColor.WHITE + "Beds Revealed in " + ChatColor.GREEN + clock(hunt.revealSeconds - seconds);
        }
        if (seconds < hunt.suddenDeath) {
            return ChatColor.WHITE + "Sudden Death in " + ChatColor.GREEN + clock(hunt.suddenDeath - seconds);
        }
        return ChatColor.WHITE + "Game End in " + ChatColor.GREEN + clock(Math.max(0, hunt.duration - seconds));
    }

    @Override
    void cleanUp() {
        showAgain(null);
        super.cleanUp();
        loot.clear();
        tiers.clear();
        comeBack.clear();
        pickaxes.clear();
        shown.clear();
        shownUntil.clear();
    }
}
