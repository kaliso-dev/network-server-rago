package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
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
import org.bukkit.scheduler.BukkitTask;

/**
 * Breach (Abel, 16/12: « Fais tout les mods et tout les nouveau item [...] Pousse les mods loins,
 * reflechit, pousse la reflexion il faut qu'il soit le plus complet possible »): a game of bomb
 * sites with the blocks of Bed Wars, 2v2 to 4v4, on its own map, the Rago Kasbah ({@link BreachMap}).
 * Attack and Defense has one bed to break; here the defenders hold two beds, Site A and Site B, and
 * the attackers choose where to strike.
 *
 * <ul>
 *   <li>One life a round. The attackers start in the Gatehouse, one of them with the charge (a
 *       Nether Star, in the last slot of the hotbar, at random; Q passes it to the next attacker
 *       before the round). Its carrier plants it on a site's bed by sneaking
 *       breach.secondes-pose seconds there, looking at the bed: the bed is in its defense, which the
 *       attackers break through first. A hit, a step away or letting go starts the plant again.</li>
 *   <li>Its carrier dead, gone, or dropping it with Q, the charge lies where they last stood, a star
 *       over a flame: an attacker who walks on it takes it, never a defender; the attackers are told
 *       where it is (the name of that part of the map), the defenders are not.</li>
 *   <li>Planted, it burns breach.secondes-charge seconds, beeping faster near the end: the
 *       defenders defuse it by sneaking breach.secondes-desamorcage seconds at the bed, looking at
 *       it (a hit, or letting go, takes the defuse back to its half once half of it is done, else to
 *       nothing). It goes off: the bed is gone, a huge explosion of effects only (no damage, no
 *       push), the round to the attackers.</li>
 *   <li>The attackers win a round by the charge going off, or by killing every defender; the
 *       defenders by defusing it, by killing every attacker before it is planted, or when
 *       breach.secondes-manche seconds pass without a plant. After the plant, killing the
 *       attackers is not enough: the charge is defused or goes off.</li>
 *   <li>Before each round, everyone still in their spawn, the shop is open breach.secondes-achat
 *       seconds (breach.boutique and the new items of objets-speciaux for breach: the Smoke Bomb,
 *       the Decoy, the Sonar), paid with each player's bank: the start, a round won, a round lost
 *       (more for each one lost in a row), a kill, the plant (each attacker), the defuse (the
 *       defender), never over breach.plafond. Who lives through a round keeps what they have (the
 *       charge aside) and their wool back to a stack; who died starts again from the kit of Bed
 *       Fight (the lobby's, edited there), in leather.</li>
 *   <li>The first to breach.manches-victoire rounds wins (5 by default: a half of 4 rounds); the
 *       sides swap at half time, the banks and the kits as at the start. Both one round from the
 *       win: overtime, the sides swapping each round, each bank at least breach.prolongation; a
 *       lead of two wins it, and after breach.prolongation-max rounds of it the next round won
 *       does.</li>
 * </ul>
 *
 * Over the hotbar, each player reads where they stand ("A Main", "Mid", "B Tunnel"), or the plant
 * and the defuse going on; the dead watch a teammate who still plays. The map is made as it was
 * after each round (the blocks placed go, the beds and their defense come back). A side gone loses
 * the game; a game forced with one side (/forcestart) plays its rounds, that side always in
 * attack, and counts in no stat. The kills count in the mode's kills, each charge gone off in its
 * beds broken (the stats of the lobby, by mode id). Ranked: a future mode breach-ranked-... marked
 * classe: true in the lobby, with its own entry in elo.partage, gives it an ELO of its own; nothing
 * here changes for it, the lobby counts the ELO of {@code recordMatch}. Main thread only.
 */
final class BreachGame extends BedFightGame {

    /** The name of the charge's item: what tells it from any other Nether Star. */
    static final String CHARGE_NAME = ChatColor.RED + "" + ChatColor.BOLD + "Breach Charge";
    /** The slot of the hotbar the charge goes in: the last one. */
    static final int CHARGE_SLOT = 8;
    /** How close an attacker comes to the dropped charge to take it: this far flat... */
    static final double PICKUP_RADIUS = 1.5;
    /** ...and this far up or down. */
    static final double PICKUP_HEIGHT = 2.0;
    /** Its dropper cannot take it back for this long: a Q pressed by mistake leaves it for a teammate. */
    static final long DROP_COOLDOWN_MS = 2_000L;
    /** How far a player plants or defuses from: the reach of a hand at a block. */
    static final int REACH = 4;
    /** The wool of the kit of Bed Fight: who lives through a round has their wool back to it. */
    static final int KIT_WOOL = 64;
    /** The marks of a progress bar. */
    static final int BAR = 10;
    /** The places a team's players start at, along x from its spawn: side by side. */
    private static final double[] SPREAD = {0, -2, 2, -4, 4};

    private final BedwarsSettings.BreachRules breach;
    /** The team of the defenders this round (the map's blue team: the Keep, its bed Site A)... */
    private final Team defenders;
    /** ...and of the attackers (the map's red team: the Gatehouse, its bed Site B). */
    private final Team attackers;
    /** The players of each side, the first side first: a side keeps its players, its role changes. */
    private final List<List<UUID>> sideMembers = new ArrayList<>();
    /** A game forced with one side: no defender, that side always in attack, no result counted. */
    private final boolean solo;
    private final int[] wins = new int[2];
    /** The rounds each side lost in a row. */
    private final int[] lossStreak = new int[2];
    /** The bank of each player, {iron, gold, emeralds}: out of the inventory, but while the shop is open. */
    private final Map<UUID, int[]> banks = new HashMap<>();
    /** What each survivor of the last round has, for the next one. */
    private final Map<UUID, ItemStack[]> kept = new HashMap<>();
    /** What happened in each round, for the summary at the end. */
    private final List<String> results = new ArrayList<>();
    private final Map<UUID, Integer> roundKills = new HashMap<>();
    private final Map<UUID, Integer> plants = new HashMap<>();
    private final Map<UUID, Integer> defuses = new HashMap<>();
    /** Where each player died last: the part of the map told to their team. */
    private final Map<UUID, Location> fellAt = new HashMap<>();
    private int round = 1;
    private boolean roundOver;
    private boolean over;
    private BukkitTask roundCountdown;

    // the shop
    private boolean buying;
    private int buyLeft;
    private BukkitTask buyClock;
    private Runnable afterBuying;

    // the charge
    /** The halves of the bed of each site this round (Site A, Site B), found once the map is made again. */
    private final List<List<Block>> siteBeds = new ArrayList<>();
    private UUID carrier;
    /** Where its carrier last stood on a block: where it falls if they die in the air or in the void. */
    private Location lastGround;
    /** Where it lies, dropped; null while carried or planted. */
    private Location dropped;
    private UUID droppedBy;
    private long droppedAt;
    private ArmorStand droppedMark;
    /** The quarters of a second the plant has gone on, at this site. */
    private int planting;
    private int plantingSite = -1;
    private boolean planted;
    private int plantedSite = -1;
    private UUID planter;
    /** The quarters of a second before it goes off. */
    private int fuse;
    private ArmorStand fuseLabel;
    private UUID defuser;
    /** The quarters of a second the defuse has gone on, and the part of it kept (its half, once done). */
    private int defusing;
    private int checkpoint;
    private int quarters;

    BreachGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides,
                plugin.catalog().only(plugin.settings().breach().shop).withItems(GameItem.sold(offered(plugin, modeId))));
        this.breach = settings.breach();
        this.defenders = teamOf(BreachMap.DEFENDERS);
        this.attackers = teamOf(BreachMap.ATTACKERS);
        sideMembers.add(new ArrayList<>(defenders.members));
        sideMembers.add(new ArrayList<>(attackers.members));
        solo = sideMembers.get(0).isEmpty() || sideMembers.get(1).isEmpty();
        for (Gamer gamer : gamers.values()) {
            banks.put(gamer.id, breach.start.clone());
        }
        // a forced game of one side: that side in attack from the first round
        assignRoles(false);
    }

    /** The first side in the defenders' team (the Keep), the second in the attackers' (the Gatehouse). */
    @Override
    List<TeamColor> teamColors(int count) {
        List<TeamColor> both = Arrays.asList(BreachMap.DEFENDERS, BreachMap.ATTACKERS);
        return count <= both.size() ? both.subList(0, count) : super.teamColors(count);
    }

    /** The team of this colour; made when its side came empty (a forced game), so that both sites stand. */
    private Team teamOf(TeamColor color) {
        for (Team team : teams) {
            if (team.color == color) {
                return team;
            }
        }
        Team team = new Team(color, instance.map().teams().get(color));
        teams.add(color == BreachMap.DEFENDERS ? 0 : teams.size(), team);
        return team;
    }

    // --- The rules, without a server --------------------------------------------------------------

    /**
     * The side attacking this round (0: the first side, 1: the second): the second side for the
     * first half ({@code half} rounds), the first one for the second half, then each in turn in
     * overtime, the second side first.
     */
    static int attackingSide(int round, int half) {
        if (round <= half) {
            return 1;
        }
        if (round <= 2 * half) {
            return 0;
        }
        return (round - 2 * half) % 2 == 1 ? 1 : 0;
    }

    /** True if this round is played in overtime: after the two halves. */
    static boolean overtime(int round, int half) {
        return round > 2 * half;
    }

    /**
     * The side that won the game with these rounds won (0, 1), or -1 to play on: the first to
     * {@code toWin}; both one round from it, a lead of two, or of one once {@code overtimeMax} rounds
     * of overtime are played.
     */
    static int decided(int first, int second, int toWin, int overtimeMax) {
        int base = toWin - 1;
        if (first >= base && second >= base) {
            int played = first - base + second - base;
            if (Math.abs(first - second) >= 2 || first != second && played > overtimeMax) {
                return first > second ? 0 : 1;
            }
            return -1;
        }
        if (first >= toWin) {
            return 0;
        }
        return second >= toWin ? 1 : -1;
    }

    /** What a player gets after a round: the win, or the loss and its bonus for each loss in a row after the first. */
    static int[] income(BedwarsSettings.BreachRules rules, boolean won, int lostInARow) {
        int[] got = (won ? rules.win : rules.loss).clone();
        if (!won) {
            EcoRoundsGame.add(got, rules.lossBonus, Math.max(0, Math.min(lostInARow - 1, rules.lossStreakMax)));
        }
        return got;
    }

    /** A bank brought down to its ceiling, coin by coin. */
    static void cap(int[] bank, int[] ceiling) {
        for (int i = 0; i < bank.length && i < ceiling.length; i++) {
            bank[i] = Math.min(bank[i], ceiling[i]);
        }
    }

    /** A bank raised to this floor, coin by coin (overtime). */
    static void atLeast(int[] bank, int[] floor) {
        for (int i = 0; i < bank.length && i < floor.length; i++) {
            bank[i] = Math.max(bank[i], floor[i]);
        }
    }

    /** "||||||....", green for what is done, of {@value #BAR} marks. */
    static String progressBar(int done, int need) {
        int full = need <= 0 ? BAR : Math.max(0, Math.min(BAR, done * BAR / need));
        StringBuilder bar = new StringBuilder().append(ChatColor.GREEN);
        for (int i = 0; i < BAR; i++) {
            if (i == full) {
                bar.append(ChatColor.DARK_GRAY);
            }
            bar.append('|');
        }
        return bar.toString();
    }

    /** True for the charge: a Nether Star of its name. */
    static boolean isCharge(Material material, String displayName) {
        return material == Material.NETHER_STAR && CHARGE_NAME.equals(displayName);
    }

    static boolean isCharge(ItemStack item) {
        return item != null && item.hasItemMeta() && isCharge(item.getType(), item.getItemMeta().getDisplayName());
    }

    /** How far along x from its team's spawn the player of this place in the team starts. */
    static double spread(int index) {
        return SPREAD[Math.max(0, index) % SPREAD.length];
    }

    private int half() {
        return breach.roundsToWin - 1;
    }

    /** The side attacking this round; the only side of a forced game. */
    int attackingSide() {
        return attackingSideOf(round);
    }

    private int attackingSideOf(int which) {
        if (solo) {
            return sideMembers.get(1).isEmpty() ? 0 : 1;
        }
        return attackingSide(which, half());
    }

    // --- What Breach changes of Bed Fight ---------------------------------------------------------

    /** No sudden death and no end at 15 minutes: the rounds' own clock ({@link #everySecond}). */
    @Override
    void events() {
    }

    /** One life a round. */
    @Override
    boolean finalDeath(Gamer gamer) {
        return true;
    }

    @Override
    boolean finalKillsCounted() {
        return false;
    }

    /** Both beds are the sites, whoever plays: none is taken away. */
    @Override
    void removeUnusedBeds() {
    }

    /** The defense of both sites freed (Bed Fight's), and their beds found for the round. */
    @Override
    void setUp() {
        super.setUp();
        siteBeds.clear();
        for (Team team : Arrays.asList(defenders, attackers)) {
            MapPoint bed = team.points == null ? null : team.points.bed;
            siteBeds.add(bed == null ? new ArrayList<Block>() : Instance.bedOf(bed.blockIn(instance.world())));
        }
    }

    /** No bed is broken by hand: the charge does it. */
    @Override
    Team bedTeam(Block block) {
        return null;
    }

    @Override
    String cannotBreak(Block block) {
        return siteOf(block) >= 0 ? "A site of Breach: the attackers plant the charge on it, the defenders defuse it"
                + " (sneak, looking at the bed)." : null;
    }

    /** The team's players side by side on its spawn. */
    @Override
    Location spawnOf(Gamer gamer) {
        return super.spawnOf(gamer).clone().add(spread(gamer.team.members.indexOf(gamer.id)), 0, 0);
    }

    @Override
    void outOfGame(Player victim, Gamer gamer) {
        victim.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "YOU DIED!", ChatColor.GRAY + "You watch your team until the next round.");
    }

    /** Placed for a round: what the player kept of the last one, their wool back to a stack; else the kit. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        ItemStack[] saved = phase == Phase.STARTING ? kept.remove(gamer.id) : null;
        if (saved == null) {
            super.giveKit(player, gamer);
            return;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        wearArmor(player, gamer);
        inventory.setContents(saved);
        int wool = 0;
        for (ItemStack item : inventory.getContents()) {
            wool += item != null && item.getType() == Material.WOOL ? item.getAmount() : 0;
        }
        if (wool < KIT_WOOL) {
            inventory.addItem(kitItem(new ItemStack(Material.WOOL, KIT_WOOL - wool), gamer));
        }
        player.updateInventory();
    }

    /** The charge never lies on the ground as an item; if it ever did, nobody takes it so. */
    @Override
    boolean refusesPickup(Player player, Item item) {
        return isCharge(item.getItemStack());
    }

    /** A hit stops a plant, and takes a defuse back to its half (or to nothing). */
    @Override
    void hit(Gamer victim, Gamer attacker) {
        super.hit(victim, attacker);
        if (victim.id.equals(carrier) && planting > 0) {
            planting = 0;
            plantingSite = -1;
            bar(victim.id, ChatColor.RED + "Plant interrupted!");
        }
        if (victim.id.equals(defuser)) {
            stopDefuse(ChatColor.RED + "Defuse interrupted!");
        }
    }

    // --- The start --------------------------------------------------------------------------------

    /** The shop, then the countdown of the round. */
    @Override
    int countdownSeconds() {
        return breach.buySeconds + ROUND_COUNTDOWN;
    }

    /** The charge to an attacker, then the shop half a second after the players come in the map. */
    @Override
    void begin() {
        super.begin();
        setUpRound();
        handCharge();
        later(10L, () -> openShop(null));
    }

    @Override
    void started() {
        go();
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + modeName + ChatColor.GOLD + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GOLD + ": one life a round. The attackers plant the charge on one of the"
                + " two beds, " + ChatColor.WHITE + "Site A" + ChatColor.GOLD + " or " + ChatColor.WHITE + "Site B"
                + ChatColor.GOLD + "; the defenders defuse it, or kill them all first.");
        player.sendMessage(ChatColor.YELLOW + "Plant: hold the charge, sneak " + breach.plantSeconds + " s looking at a bed"
                + " (break its defense first). Defuse: sneak " + breach.defuseSeconds + " s at the planted bed. It burns "
                + breach.fuseSeconds + " s; the round lasts " + breach.roundSeconds + " s without a plant.");
        player.sendMessage(ChatColor.GRAY + "Before each round, " + breach.buySeconds + " s in the shop with your bank (rounds,"
                + " kills, plants, defuses fill it). Survive to keep your stuff. First to " + breach.roundsToWin
                + " rounds; the sides swap after " + half() + ". /spawn takes you back to the lobby.");
        roleTitle(player, gamer);
    }

    /** The player's role this round, on their screen. */
    private void roleTitle(Player player, Gamer gamer) {
        if (gamer.team == attackers) {
            player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "ATTACK", ChatColor.WHITE + "Plant the charge on Site A or B");
        } else {
            player.sendTitle(ChatColor.AQUA + "" + ChatColor.BOLD + "DEFEND", ChatColor.WHITE + "Hold both sites");
        }
    }

    /** "GO!", and the role under it. */
    private void go() {
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", gamer.team == attackers
                        ? ChatColor.RED + "Plant the charge" : ChatColor.AQUA + "Hold Site A and Site B");
            }
        }
        broadcast(ChatColor.RED + "Round " + round + ": " + sideName(attackingSide()) + ChatColor.RED + " attacks!",
                Sound.NOTE_PLING);
        sidebars();
    }

    // --- The charge -------------------------------------------------------------------------------

    /** The item of the charge. */
    static ItemStack chargeItem() {
        return GameItem.named(Material.NETHER_STAR, 1, (short) 0, CHARGE_NAME, "Sneak at a site's bed, looking at it,",
                "to plant it. Q: drop it for a teammate.");
    }

    /** The charge to an attacker drawn at random, in the last slot of their hotbar. */
    private void handCharge() {
        List<Gamer> here = new ArrayList<>();
        for (UUID id : attackers.members) {
            Gamer gamer = gamers.get(id);
            if (gamer != null && present(gamer) && !gamer.eliminated) {
                here.add(gamer);
            }
        }
        if (here.isEmpty()) {
            return;
        }
        Gamer chosen = here.get(ThreadLocalRandom.current().nextInt(here.size()));
        Player player = Bukkit.getPlayer(chosen.id);
        if (player == null) {
            return;
        }
        giveCharge(player);
        lastGround = player.getLocation();
        tellAttackers(ChatColor.RED + chosen.name + ChatColor.YELLOW + " carries the charge." + ChatColor.GRAY
                + " (Q passes it on before the round.)");
    }

    /** The charge in this player's hands: theirs now. */
    private void giveCharge(Player player) {
        carrier = player.getUniqueId();
        PlayerInventory inventory = player.getInventory();
        ItemStack there = inventory.getItem(CHARGE_SLOT);
        inventory.setItem(CHARGE_SLOT, chargeItem());
        if (there != null && there.getType() != Material.AIR && !isCharge(there)) {
            inventory.addItem(there);
        }
        player.updateInventory();
        player.playSound(player.getLocation(), Sound.ORB_PICKUP, 1f, 0.7f);
    }

    /** The charge out of this player's inventory. */
    private static void removeCharge(Player player) {
        if (player == null) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (isCharge(inventory.getItem(slot))) {
                inventory.setItem(slot, null);
            }
        }
        if (isCharge(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
        }
        player.updateInventory();
    }

    /**
     * Q with the charge (BedwarsHost, the drop cancelled): before the round, to the next attacker;
     * in the round, on the ground where the carrier stands.
     */
    void dropCharge(Player player) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || !player.getUniqueId().equals(carrier) || roundOver || over) {
            return;
        }
        if (phase == Phase.STARTING) {
            passCharge(player, gamer);
            return;
        }
        if (phase != Phase.PLAYING) {
            return;
        }
        // the drop cancelled puts the item back once this is done: it goes a tick later
        later(1L, () -> removeCharge(player));
        putDown(player.isOnGround() ? player.getLocation() : lastGround, gamer);
    }

    /** Before the round: the charge to the next attacker of the list. */
    private void passCharge(Player player, Gamer gamer) {
        List<UUID> order = attackers.members;
        int at = order.indexOf(gamer.id);
        for (int step = 1; step < order.size(); step++) {
            Gamer next = gamers.get(order.get((at + step) % order.size()));
            Player other = next == null ? null : Bukkit.getPlayer(next.id);
            if (other == null || !present(next) || next.eliminated) {
                continue;
            }
            carrier = next.id;
            later(1L, () -> {
                removeCharge(player);
                if (next.id.equals(carrier) && other.isOnline()) {
                    giveCharge(other);
                }
            });
            tellAttackers(ChatColor.RED + gamer.name + ChatColor.YELLOW + " passed the charge to " + ChatColor.RED + next.name
                    + ChatColor.YELLOW + ".");
            return;
        }
        player.sendMessage(ChatColor.GRAY + "Nobody to pass the charge to.");
    }

    /** The charge on the ground, on the first block under this place (else at the attackers' spawn). */
    private void putDown(Location at, Gamer by) {
        carrier = null;
        planting = 0;
        plantingSite = -1;
        dropped = groundUnder(at);
        droppedBy = by.id;
        droppedAt = System.currentTimeMillis();
        removeMark();
        droppedMark = label(dropped.clone().add(0, 0.2, 0), "");
        droppedMark.setCustomNameVisible(false);
        droppedMark.setHelmet(new ItemStack(Material.NETHER_STAR));
        tellAttackers(ChatColor.YELLOW + "The charge was dropped at " + ChatColor.WHITE + where(dropped) + ChatColor.YELLOW
                + ": walk on it to take it.");
        sidebars();
    }

    /** The place on the first solid block under this one, within 8 blocks; else the attackers' spawn. */
    private Location groundUnder(Location at) {
        if (at != null && at.getWorld() == instance.world()) {
            Block block = at.getBlock();
            for (int down = 0; down < 8 && block.getY() > 0; down++) {
                if (block.getRelative(BlockFace.DOWN).getType().isSolid() && !block.getType().isSolid()) {
                    return block.getLocation().add(0.5, 0, 0.5);
                }
                block = block.getRelative(BlockFace.DOWN);
            }
        }
        return attackers.points.spawn.in(instance.world());
    }

    /** An attacker alive who walks on the dropped charge takes it (its dropper after a moment only). */
    private void carry() {
        Player holder = carrier == null ? null : alive(carrier);
        if (holder != null) {
            if (holder.isOnGround()) {
                lastGround = holder.getLocation();
            }
            return;
        }
        if (dropped == null) {
            return;
        }
        if (quarters % 4 == 0) {
            instance.world().playEffect(dropped.clone().add(0, 0.4, 0), Effect.FLAME, 0);
        }
        long now = System.currentTimeMillis();
        for (UUID id : attackers.members) {
            Player player = alive(id);
            if (player == null || id.equals(droppedBy) && now - droppedAt < DROP_COOLDOWN_MS) {
                continue;
            }
            Location feet = player.getLocation();
            double dx = feet.getX() - dropped.getX();
            double dz = feet.getZ() - dropped.getZ();
            if (dx * dx + dz * dz <= PICKUP_RADIUS * PICKUP_RADIUS && Math.abs(feet.getY() - dropped.getY()) <= PICKUP_HEIGHT) {
                dropped = null;
                removeMark();
                giveCharge(player);
                lastGround = feet;
                tellAttackers(ChatColor.RED + player.getName() + ChatColor.YELLOW + " picked up the charge.");
                sidebars();
                return;
            }
        }
    }

    /** The site whose bed this block is a half of (0: A, 1: B), or -1. */
    private int siteOf(Block block) {
        if (block == null || block.getType() != Material.BED_BLOCK) {
            return -1;
        }
        for (int site = 0; site < siteBeds.size(); site++) {
            if (siteBeds.get(site).contains(block)) {
                return site;
            }
        }
        return -1;
    }

    /** The site whose bed this player looks at, within reach, or -1. */
    @SuppressWarnings("deprecation")
    private int aimedSite(Player player) {
        return siteOf(player.getTargetBlock((Set<Material>) null, REACH));
    }

    /** Four times a second: the plant, the charge on the ground, or the fuse and the defuse. */
    private void plantTick() {
        Player player = carrier == null ? null : alive(carrier);
        int site = player == null || !player.isSneaking() || !isCharge(player.getItemInHand()) ? -1 : aimedSite(player);
        if (site < 0) {
            if (planting > 0) {
                planting = 0;
                plantingSite = -1;
                bar(carrier, ChatColor.RED + "Plant stopped.");
            }
            return;
        }
        if (site != plantingSite) {
            planting = 0;
            plantingSite = site;
        }
        planting++;
        int need = breach.plantSeconds * 4;
        bar(carrier, ChatColor.YELLOW + "Planting on " + BreachMap.SITES[site] + " " + progressBar(planting, need));
        if (planting % 4 == 1) {
            player.playSound(player.getLocation(), Sound.CLICK, 1f, 0.8f + 0.1f * (planting / 4));
        }
        if (planting >= need) {
            plant(player, site);
        }
    }

    /** Planted: each attacker paid, the fuse lit, everyone told. */
    private void plant(Player player, int site) {
        planted = true;
        plantedSite = site;
        planter = player.getUniqueId();
        carrier = null;
        planting = 0;
        plantingSite = -1;
        fuse = breach.fuseSeconds * 4;
        defuser = null;
        defusing = 0;
        checkpoint = 0;
        removeCharge(player);
        plants.merge(planter, 1, Integer::sum);
        for (UUID id : attackers.members) {
            Gamer gamer = gamers.get(id);
            if (gamer != null && present(gamer)) {
                earn(gamer, breach.plant, "charge planted");
            }
        }
        fuseLabel = label(bedCentre(site).add(0, 2.6, 0), fuseText());
        String name = BreachMap.SITES[site];
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "The charge is planted on " + name + "!" + ChatColor.GRAY + " ("
                + player.getName() + ")", Sound.ENDERDRAGON_GROWL);
        for (Gamer gamer : present()) {
            Player one = Bukkit.getPlayer(gamer.id);
            if (one == null) {
                continue;
            }
            if (gamer.team == attackers) {
                one.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "CHARGE PLANTED", ChatColor.WHITE + "Hold " + name + " for "
                        + breach.fuseSeconds + " s");
            } else {
                one.sendTitle(ChatColor.AQUA + "" + ChatColor.BOLD + "CHARGE ON " + name.toUpperCase(java.util.Locale.ROOT),
                        ChatColor.WHITE + "Sneak at the bed " + breach.defuseSeconds + " s to defuse it");
            }
        }
        bar(planter, ChatColor.GREEN + "Planted!");
        sidebars();
    }

    /** The middle of the floor of a site's bed (its foot), in the world. */
    private Location bedCentre(int site) {
        Team team = site == 0 ? defenders : attackers;
        return team.points.bed.blockIn(instance.world()).getLocation().add(0.5, 0, 0.5);
    }

    private String fuseText() {
        return ChatColor.RED + "" + ChatColor.BOLD + "CHARGE " + ChatColor.WHITE + clock((fuse + 3) / 4);
    }

    /** The fuse burns: a beep at the bed, quicker near the end; at 0, it goes off. */
    private void burn() {
        fuse--;
        if (fuse <= 0) {
            explode();
            return;
        }
        boolean beep = fuse > 80 ? fuse % 4 == 0 : fuse > 40 ? fuse % 2 == 0 : true;
        if (beep) {
            float pitch = 1f + (1f - Math.min(1f, fuse / (float) (breach.fuseSeconds * 4)));
            instance.world().playSound(bedCentre(plantedSite), Sound.NOTE_PLING, 1.5f, pitch);
        }
        if (fuse % 4 == 0 && fuseLabel != null && fuseLabel.isValid()) {
            fuseLabel.setCustomName(fuseText());
        }
    }

    /** It goes off: the bed gone in a huge explosion of effects only (no damage, no push), the round to the attackers. */
    private void explode() {
        Location at = bedCentre(plantedSite);
        World world = instance.world();
        world.playEffect(at, Effect.EXPLOSION_HUGE, 0);
        world.playSound(at, Sound.EXPLODE, 4f, 0.7f);
        for (Block half : siteBeds.get(plantedSite)) {
            half.setType(Material.AIR, false);
        }
        Gamer by = planter == null ? null : gamers.get(planter);
        if (by != null && present(by)) {
            by.beds++;
            plugin.lobby().recordBedBroken(modeId, by.id);
        }
        roundEnd(true, ChatColor.RED + "" + ChatColor.BOLD + "The charge went off: " + BreachMap.SITES[plantedSite]
                + " is breached!", "planted on " + BreachMap.SITES[plantedSite] + ", it went off");
    }

    /** A defender sneaking at the planted bed defuses it; the first one there, one at a time. */
    private void defuseTick() {
        Player player = defuser == null ? null : alive(defuser);
        if (player != null && (!player.isSneaking() || aimedSite(player) != plantedSite)) {
            stopDefuse(ChatColor.RED + "Defuse stopped" + (checkpoint > 0 ? ": half of it is kept." : "."));
            player = null;
        } else if (player == null && defuser != null) {
            stopDefuse(null);
        }
        if (player == null) {
            for (UUID id : defenders.members) {
                Player other = alive(id);
                if (other != null && other.isSneaking() && aimedSite(other) == plantedSite) {
                    defuser = id;
                    player = other;
                    break;
                }
            }
            if (player == null) {
                return;
            }
        }
        int need = breach.defuseSeconds * 4;
        defusing++;
        if (checkpoint == 0 && defusing >= need / 2) {
            checkpoint = need / 2;
        }
        bar(defuser, ChatColor.AQUA + "Defusing " + progressBar(defusing, need) + (checkpoint > 0 ? ChatColor.GRAY + " half kept" : ""));
        if (defusing % 4 == 1) {
            // both sides hear it at the bed
            instance.world().playSound(bedCentre(plantedSite), Sound.ANVIL_USE, 0.6f, 1.6f);
        }
        if (defusing >= need) {
            defused(player);
        }
    }

    /** The defuse stops: back to its half once half of it is done, else to nothing. */
    private void stopDefuse(String why) {
        if (defuser != null && why != null) {
            bar(defuser, why);
        }
        defuser = null;
        defusing = checkpoint;
    }

    private void defused(Player player) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer != null) {
            defuses.merge(gamer.id, 1, Integer::sum);
            earn(gamer, breach.defuse, "defuse");
        }
        roundEnd(false, ChatColor.AQUA + "" + ChatColor.BOLD + player.getName() + " defused the charge!", "planted on "
                + BreachMap.SITES[plantedSite] + ", defused by " + player.getName());
    }

    /** The charge out of the round: on nobody, nowhere, its marks gone. */
    private void clearCharge() {
        carrier = null;
        dropped = null;
        droppedBy = null;
        planting = 0;
        plantingSite = -1;
        planted = false;
        plantedSite = -1;
        planter = null;
        fuse = 0;
        defuser = null;
        defusing = 0;
        checkpoint = 0;
        removeMark();
        if (fuseLabel != null) {
            fuseLabel.remove();
            fuseLabel = null;
        }
    }

    private void removeMark() {
        if (droppedMark != null) {
            droppedMark.remove();
            droppedMark = null;
        }
    }

    /** The attackers hear this (the dead too: they watch). */
    private void tellAttackers(String line) {
        for (UUID id : attackers.members) {
            Player player = Bukkit.getPlayer(id);
            Gamer gamer = gamers.get(id);
            if (player != null && gamer != null && present(gamer)) {
                player.sendMessage(line);
            }
        }
    }

    // --- The round, four times a second and each second ------------------------------------------

    @Override
    void quarter() {
        if (roundOver || over || phase != Phase.PLAYING) {
            return;
        }
        quarters++;
        if (planted) {
            burn();
            if (!roundOver) {
                defuseTick();
            }
            return;
        }
        carry();
        plantTick();
    }

    /** The clock of the round, and where each player stands over their hotbar. */
    @Override
    void everySecond() {
        if (roundOver || over) {
            return;
        }
        if (!planted) {
            int left = breach.roundSeconds - seconds;
            if (left <= 0) {
                roundEnd(false, ChatColor.AQUA + "" + ChatColor.BOLD + "Time is up: the charge was never planted!", "time up");
                return;
            }
            if (left == 30 || left == 10) {
                broadcast(ChatColor.YELLOW + "" + left + " seconds left to plant the charge.", Sound.NOTE_STICKS);
            }
        }
        boolean ours = callout(instance.map().world(), 0, 0, 0) != null;
        for (Gamer gamer : present()) {
            Player player = alive(gamer.id);
            if (player == null || !ours || gamer.id.equals(defuser) || gamer.id.equals(carrier) && planting > 0) {
                continue;
            }
            Location feet = player.getLocation();
            String place = callout(instance.map().world(), feet.getX(), feet.getY(), feet.getZ());
            bar(gamer.id, (gamer.team == attackers ? ChatColor.RED : ChatColor.AQUA) + place
                    + (gamer.id.equals(carrier) ? ChatColor.YELLOW + "  (charge)" : ""));
        }
    }

    /** The name of the part of the map this place is in, on a map of Breach; else its coordinates. */
    private String where(Location at) {
        String place = callout(instance.map().world(), at.getX(), at.getY(), at.getZ());
        return place != null ? place : at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ();
    }

    /**
     * The name of the part of the map this place is in, on one of the maps of Breach (Rago Kasbah,
     * Rago Palazzo: the same plan, the same names but the tower of Site A); null on any other map.
     */
    static String callout(String world, double x, double y, double z) {
        if (BreachMap.WORLD.equalsIgnoreCase(world)) {
            return BreachMap.callout(x, y, z);
        }
        if (RagoPalazzoMap.WORLD.equalsIgnoreCase(world)) {
            return RagoPalazzoMap.callout(x, y, z);
        }
        return null;
    }

    private void bar(UUID id, String line) {
        Player player = id == null ? null : Bukkit.getPlayer(id);
        if (player != null) {
            ActionBarLine.show(player, line, plugin.getLogger());
        }
    }

    /** The player of this id while they play in this round: alive, here, not watching. */
    private Player alive(UUID id) {
        Gamer gamer = gamers.get(id);
        if (gamer == null || gamer.eliminated || gamer.respawning || !present(gamer)) {
            return null;
        }
        Player player = Bukkit.getPlayer(id);
        return player == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR ? null : player;
    }

    // --- Deaths -----------------------------------------------------------------------------------

    /** Its carrier dead: the charge where they last stood. Their place, for their team. */
    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        super.beforeDeath(victim, gamer);
        fellAt.put(gamer.id, victim.getLocation());
        if (gamer.id.equals(carrier) && phase == Phase.PLAYING && !roundOver) {
            putDown(victim.isOnGround() ? victim.getLocation() : lastGround, gamer);
        }
        if (gamer.id.equals(defuser)) {
            stopDefuse(null);
        }
    }

    /** A kill pays its author; the team hears where the player fell; the dead watch a teammate. */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        super.died(victim, author, finalKill);
        if (author != null && author != victim && phase == Phase.PLAYING && !roundOver) {
            roundKills.merge(author.id, 1, Integer::sum);
            earn(author, breach.kill, "kill");
        }
        Location at = fellAt.get(victim.id);
        int left = alive(victim.team);
        for (UUID id : victim.team.members) {
            Player mate = Bukkit.getPlayer(id);
            Gamer gamer = gamers.get(id);
            if (mate != null && gamer != null && gamer != victim && present(gamer)) {
                mate.sendMessage(victim.team.color.chat() + victim.name + ChatColor.GRAY + " died"
                        + (at == null ? "" : " at " + ChatColor.WHITE + where(at)) + ChatColor.GRAY + " (" + left + " left).");
            }
        }
        later(2L, () -> {
            watchTeammate(victim);
            // who watched the dead player now watches another one
            Player dead = Bukkit.getPlayer(victim.id);
            for (Gamer gamer : present()) {
                Player watcher = Bukkit.getPlayer(gamer.id);
                if (watcher != null && dead != null && watcher.getGameMode() == GameMode.SPECTATOR
                        && dead.equals(watcher.getSpectatorTarget())) {
                    watchTeammate(gamer);
                }
            }
        });
        sidebars();
    }

    /** A dead player watches a teammate still playing, through their eyes (sneak to look around). */
    private void watchTeammate(Gamer gamer) {
        Player player = Bukkit.getPlayer(gamer.id);
        if (player == null || roundOver || over || player.getGameMode() != GameMode.SPECTATOR || !present(gamer)) {
            return;
        }
        for (UUID id : gamer.team.members) {
            Player mate = alive(id);
            if (mate != null) {
                player.teleport(mate.getLocation());
                player.setSpectatorTarget(mate);
                player.sendMessage(ChatColor.GRAY + "You watch " + ChatColor.WHITE + mate.getName() + ChatColor.GRAY
                        + " (sneak to look around).");
                return;
            }
        }
    }

    /** Gone with the charge: it falls where they last stood. */
    @Override
    void left(Gamer gamer) {
        if (gamer.id.equals(carrier) && phase == Phase.PLAYING && !roundOver) {
            putDown(lastGround, gamer);
        } else if (gamer.id.equals(carrier)) {
            carrier = null;
            if (phase == Phase.STARTING && !roundOver) {
                handCharge();
            }
        }
        if (gamer.id.equals(defuser)) {
            stopDefuse(null);
        }
    }

    // --- The end of a round -----------------------------------------------------------------------

    /**
     * A side gone loses the game; in a round, the attackers win it when no defender is left, the
     * defenders when no attacker is left before the plant.
     */
    @Override
    void checkEnd() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        boolean first = sideHere(0);
        boolean second = sideHere(1);
        if (!first && !second) {
            over = true;
            clearCharge();
            close();
            return;
        }
        if (!solo && (!first || !second)) {
            over = true;
            int side = first ? 0 : 1;
            broadcast(ChatColor.YELLOW + "The other side left: " + sideName(side) + ChatColor.YELLOW + " wins.", null);
            finish(side);
            return;
        }
        if (roundOver || phase != Phase.PLAYING) {
            return;
        }
        if (!solo && alive(defenders) == 0) {
            roundEnd(true, ChatColor.RED + "" + ChatColor.BOLD + "Every defender is down!", "the defenders down");
        } else if (alive(attackers) == 0 && !planted) {
            roundEnd(false, ChatColor.AQUA + "" + ChatColor.BOLD + "Every attacker is down!", "the attackers down");
        }
    }

    /** The round is over: the point, the round's best player, the pay, then the next round or the end. */
    private void roundEnd(boolean attackersWon, String message, String how) {
        if (roundOver || over) {
            return;
        }
        roundOver = true;
        // nobody fights or builds any more, but everyone moves as they like
        phase = Phase.WAITING;
        String mvp = mvp(attackersWon);
        clearCharge();
        int attacking = attackingSide();
        int winner = attackersWon ? attacking : 1 - attacking;
        wins[winner]++;
        lossStreak[winner] = 0;
        lossStreak[1 - winner]++;
        results.add(ChatColor.YELLOW + "  Round " + round + ": " + sideName(attacking) + ChatColor.YELLOW + " attacked, " + how
                + (attackersWon ? ChatColor.RED + " (attack)" : ChatColor.AQUA + " (defense)"));
        broadcast(message + " " + score(), attackersWon ? Sound.EXPLODE : Sound.LEVEL_UP);
        if (mvp != null) {
            broadcast(ChatColor.GOLD + "Round MVP: " + mvp, null);
        }
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null) {
                boolean won = sideOf(gamer.id) == winner;
                player.sendTitle(won ? ChatColor.GOLD + "" + ChatColor.BOLD + "ROUND WON" : ChatColor.RED + "" + ChatColor.BOLD
                        + "ROUND LOST", score());
                if (won) {
                    ding(player);
                }
            }
        }
        int decided = decided(wins[0], wins[1], breach.roundsToWin, breach.overtimeMax);
        if (decided >= 0) {
            over = true;
            later(BETWEEN_ROUNDS_TICKS, () -> finish(decided));
            sidebars();
            return;
        }
        pay(winner);
        later(BETWEEN_ROUNDS_TICKS, this::nextRound);
        sidebars();
    }

    /** The best player of the round: who defused or whose charge went off, else the winners' best killer. */
    private String mvp(boolean attackersWon) {
        if (!attackersWon && planted && defuser != null && defusing >= breach.defuseSeconds * 4) {
            Gamer gamer = gamers.get(defuser);
            return gamer == null ? null : gamer.coloured() + ChatColor.GOLD + " (defuse)";
        }
        if (attackersWon && planted && fuse <= 0 && planter != null) {
            Gamer gamer = gamers.get(planter);
            return gamer == null ? null : gamer.coloured() + ChatColor.GOLD + " (plant)";
        }
        Team side = attackersWon ? attackers : defenders;
        Gamer best = null;
        int most = 0;
        for (UUID id : side.members) {
            int kills = roundKills.getOrDefault(id, 0);
            if (kills > most) {
                most = kills;
                best = gamers.get(id);
            }
        }
        return best == null ? null : best.coloured() + ChatColor.GOLD + " (" + most + (most > 1 ? " kills)" : " kill)");
    }

    /** Everyone still in the game paid for the round, into their bank. */
    private void pay(int winner) {
        for (Gamer gamer : present()) {
            int side = sideOf(gamer.id);
            if (side < 0) {
                continue;
            }
            boolean won = side == winner;
            earn(gamer, income(breach, won, lossStreak[side]), won ? "round won" : lossStreak[side] > 1 ? "round lost, "
                    + lossStreak[side] + " in a row" : "round lost");
        }
    }

    /** These coins into this player's bank (not over its ceiling), and they read it. */
    private void earn(Gamer gamer, int[] coins, String why) {
        if (EcoRoundsGame.empty(coins)) {
            return;
        }
        int[] bank = bank(gamer);
        EcoRoundsGame.add(bank, coins, 1);
        cap(bank, breach.cap);
        Player player = Bukkit.getPlayer(gamer.id);
        if (player != null && present(gamer)) {
            player.sendMessage(ChatColor.GREEN + "+" + EcoRoundsGame.describe(coins) + ChatColor.GRAY + " (" + why + ")");
        }
    }

    private int[] bank(Gamer gamer) {
        return banks.computeIfAbsent(gamer.id, id -> breach.start.clone());
    }

    /**
     * Who lives through the round keeps their things for the next one, unless the sides swap then;
     * who died, or swaps, starts again from the kit in leather.
     */
    private void keepWhatSurvived(boolean swap) {
        kept.clear();
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            if (swap || gamer.eliminated || player.getGameMode() == GameMode.SPECTATOR) {
                gamer.armor = 0;
                continue;
            }
            ItemStack[] contents = player.getInventory().getContents();
            ItemStack[] copy = new ItemStack[contents.length];
            for (int slot = 0; slot < contents.length; slot++) {
                copy[slot] = contents[slot] == null || isCharge(contents[slot]) ? null : contents[slot].clone();
            }
            kept.put(gamer.id, copy);
        }
    }

    /**
     * The map as it was, the roles of the round (swapped at half time and in overtime), everyone in
     * place with what they kept, the charge to an attacker, the shop, then the countdown.
     */
    private void nextRound() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        boolean swap = attackingSideOf(round + 1) != attackingSideOf(round);
        keepWhatSurvived(swap);
        round++;
        roundOver = false;
        seconds = 0;
        quarters = 0;
        roundKills.clear();
        fellAt.clear();
        instance.rollback();
        utilities.clear();
        items.clear();
        if (!solo && round == half() + 1) {
            // half time: the banks and the kits as at the start
            for (Gamer gamer : gamers.values()) {
                banks.put(gamer.id, breach.start.clone());
            }
            Arrays.fill(lossStreak, 0);
            broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "HALF TIME: " + ChatColor.YELLOW + "the sides swap. "
                    + ChatColor.GRAY + "Banks back to the start.", Sound.LEVEL_UP);
        }
        if (overtime(round, half())) {
            for (Gamer gamer : gamers.values()) {
                atLeast(bank(gamer), breach.overtimeBank);
            }
            if (round == 2 * half() + 1) {
                broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "OVERTIME: " + ChatColor.YELLOW + "win by two rounds; the"
                        + " sides swap each round.", Sound.ENDERDRAGON_GROWL);
            }
        }
        assignRoles(true);
        setUp();
        setUpRound();
        phase = Phase.STARTING;
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null) {
                continue;
            }
            place(player, gamer);
            if (teamNameTags()) {
                plugin.lobby().setGameNameTag(player, gamer.team.color.letter() + " " + gamer.team.color.chat());
            }
            roleTitle(player, gamer);
            player.sendMessage(ChatColor.YELLOW + "Round " + round + ": you " + (gamer.team == attackers ? ChatColor.RED
                    + "attack" : ChatColor.AQUA + "defend") + ChatColor.YELLOW + ". " + score());
        }
        handCharge();
        sidebars();
        openShop(this::countDownToRound);
    }

    /** A round's own state, from nothing. */
    private void setUpRound() {
        clearCharge();
        lastGround = null;
    }

    /** The roles of the round: each side in its team (fresh: who is here is alive). */
    private void assignRoles(boolean fresh) {
        int attacking = attackingSide();
        defenders.members.clear();
        attackers.members.clear();
        defenders.bed = true;
        attackers.bed = true;
        for (int side = 0; side < sideMembers.size(); side++) {
            Team team = side == attacking ? attackers : defenders;
            for (UUID id : sideMembers.get(side)) {
                Gamer gamer = gamers.get(id);
                if (gamer == null) {
                    continue;
                }
                team.members.add(id);
                gamer.team = team;
                if (!fresh) {
                    continue;
                }
                cancel(gamer.respawn);
                gamer.respawn = null;
                gamer.respawning = false;
                gamer.eliminated = !present(gamer);
                gamer.lastDamager = null;
                gamer.pickaxe = -1;
                gamer.axe = -1;
                gamer.shears = false;
                gamer.enderChest = null;
                gamer.milkUntil = 0L;
            }
        }
    }

    /** The countdown of a round after the shop, then the round. */
    private void countDownToRound() {
        cancel(roundCountdown);
        final int[] left = {ROUND_COUNTDOWN};
        roundCountdown = repeat(0L, 20L, () -> {
            if (phase == Phase.ENDED || over) {
                cancel(roundCountdown);
                return;
            }
            if (left[0] > 0) {
                title(ChatColor.RED + "" + ChatColor.BOLD + left[0], "");
                broadcast(ChatColor.YELLOW + "Round " + round + " starts in " + ChatColor.RED + left[0] + ChatColor.YELLOW + "...",
                        Sound.NOTE_STICKS);
                left[0]--;
                return;
            }
            cancel(roundCountdown);
            roundCountdown = null;
            phase = Phase.PLAYING;
            go();
        });
    }

    /** The last round is over, or a side left: the result, the summary. */
    private void finish(int winner) {
        if (phase == Phase.ENDED) {
            return;
        }
        phase = Phase.ENDED;
        stopTasks();
        clearCharge();
        List<UUID> winners = new ArrayList<>();
        if (!solo && winner >= 0) {
            winners.addAll(sideMembers.get(winner));
            plugin.lobby().recordMatch(modeId, winners, new ArrayList<>(sideMembers.get(1 - winner)));
        }
        List<String> summary = new ArrayList<>();
        summary.add(ChatColor.GREEN + "" + ChatColor.STRIKETHROUGH + "                                        ");
        summary.add(ChatColor.WHITE + "" + ChatColor.BOLD + "  " + modeName + ChatColor.GRAY + " - " + instance.map().world());
        summary.addAll(results);
        summary.add(ChatColor.YELLOW + "  Winner: " + (winner >= 0 ? sideName(winner) : ChatColor.GRAY + "nobody")
                + ChatColor.YELLOW + " (" + score() + ChatColor.YELLOW + ")");
        summary.add(ChatColor.GREEN + "" + ChatColor.STRIKETHROUGH + "                                        ");
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null) {
                continue;
            }
            for (String line : summary) {
                player.sendMessage(line);
            }
            player.sendMessage(ChatColor.GRAY + "  You: " + gamer.kills + " kills, " + plants.getOrDefault(gamer.id, 0)
                    + " charges planted, " + defuses.getOrDefault(gamer.id, 0) + " defused");
            if (winners.contains(gamer.id) || solo && winner >= 0 && sideOf(gamer.id) == winner) {
                player.sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + "VICTORY!", score());
                player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);
                ding(player);
            } else {
                player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "GAME OVER!", score());
            }
        }
        afterTheEnd(!winners.isEmpty());
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        clearCharge();
    }

    // --- The shop ---------------------------------------------------------------------------------

    /** The bank in the inventory, the shop open on each player, then the shop closed in a few seconds. */
    private void openShop(Runnable next) {
        if (phase == Phase.ENDED || over) {
            return;
        }
        afterBuying = next;
        buying = true;
        buyLeft = breach.buySeconds;
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null) {
                continue;
            }
            int[] bank = bank(gamer);
            int[] before = bank.clone();
            EcoRoundsGame.fill(player, bank);
            ShopMenu.open(player, this, null);
            player.setLevel(buyLeft);
            player.setExp(0f);
            player.sendMessage(ChatColor.YELLOW + "The shop is open for " + buyLeft + " seconds: " + ChatColor.WHITE
                    + EcoRoundsGame.describe(before) + ChatColor.YELLOW + " to spend, or to keep.");
            player.sendMessage(ChatColor.GRAY + "Closed it? Right click to open it again. What you buy is yours while you live.");
        }
        sidebars();
        cancel(buyClock);
        buyClock = repeat(20L, 20L, () -> {
            if (phase == Phase.ENDED || over) {
                cancel(buyClock);
                buying = false;
                return;
            }
            buyLeft--;
            for (Gamer gamer : present()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null) {
                    player.setLevel(Math.max(buyLeft, 0));
                }
            }
            if (buyLeft <= 0) {
                closeShop();
                return;
            }
            sidebars();
        });
    }

    /** The shop closed: what is left of the coins back in the banks, then the round. */
    private void closeShop() {
        cancel(buyClock);
        buyClock = null;
        buying = false;
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null) {
                continue;
            }
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof ShopMenu.Holder) {
                player.closeInventory();
            }
            int[] bank = bank(gamer);
            EcoRoundsGame.collect(player, bank);
            cap(bank, breach.cap);
            player.setLevel(0);
            player.sendMessage(ChatColor.GRAY + "Shop closed. In your bank: " + ChatColor.WHITE + EcoRoundsGame.describe(bank));
        }
        sidebars();
        Runnable next = afterBuying;
        afterBuying = null;
        if (next != null) {
            next.run();
        }
    }

    /** A right click while the shop is open: the shop again. */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (!buying || gamer == null || !present(gamer)) {
            return false;
        }
        ShopMenu.open(player, this, null);
        return true;
    }

    @Override
    String cannotBuy(Gamer gamer, ShopItem item) {
        if (!buying) {
            return "The shop opens before each round.";
        }
        return super.cannotBuy(gamer, item);
    }

    // --- The sides --------------------------------------------------------------------------------

    /** The side of this player (0, 1), or -1. */
    private int sideOf(UUID id) {
        for (int side = 0; side < sideMembers.size(); side++) {
            if (sideMembers.get(side).contains(id)) {
                return side;
            }
        }
        return -1;
    }

    /** True while a player of this side is still in the game. */
    private boolean sideHere(int side) {
        for (UUID id : sideMembers.get(side)) {
            Gamer gamer = gamers.get(id);
            if (gamer != null && present(gamer)) {
                return true;
            }
        }
        return false;
    }

    /** The players of this team still alive in the round. */
    private int alive(Team team) {
        int alive = 0;
        for (UUID id : team.members) {
            Gamer gamer = gamers.get(id);
            if (gamer != null && !gamer.eliminated && present(gamer)) {
                alive++;
            }
        }
        return alive;
    }

    /** A side by its players, in the colour of its role this round: "Abel & Steve". */
    private String sideName(int side) {
        List<String> names = new ArrayList<>();
        ChatColor color = ChatColor.WHITE;
        for (UUID id : sideMembers.get(side)) {
            Gamer gamer = gamers.get(id);
            if (gamer != null) {
                names.add(gamer.name);
                color = gamer.team.color.chat();
            }
        }
        return names.isEmpty() ? ChatColor.GRAY + "nobody" : color + String.join(" & ", names);
    }

    /** "3 - 2", the first side first, each in the colour of its role. */
    private String score() {
        int attacking = attackingSide();
        ChatColor first = attacking == 0 ? attackers.color.chat() : defenders.color.chat();
        ChatColor second = attacking == 1 ? attackers.color.chat() : defenders.color.chat();
        return first + "" + wins[0] + ChatColor.GRAY + " - " + second + wins[1];
    }

    // --- The sidebar ------------------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        if (buying) {
            lines.add(ChatColor.WHITE + "Shop closes in " + ChatColor.GREEN + clock(Math.max(buyLeft, 0)));
        } else if (phase == Phase.STARTING) {
            lines.add(ChatColor.WHITE + "Starting...");
        } else if (roundOver || phase != Phase.PLAYING) {
            lines.add(ChatColor.WHITE + "Round over");
        } else if (planted) {
            lines.add(ChatColor.RED + "Charge goes off in " + ChatColor.WHITE + clock((fuse + 3) / 4));
        } else {
            lines.add(ChatColor.WHITE + "Round ends in " + ChatColor.GREEN + clock(Math.max(0, breach.roundSeconds - seconds)));
        }
        lines.add(overtime(round, half()) && !solo ? ChatColor.GOLD + "Overtime" + ChatColor.GRAY + " - round " + round
                : ChatColor.WHITE + "Round " + ChatColor.GREEN + round + ChatColor.GRAY + " - first to " + breach.roundsToWin);
        lines.add("");
        int attacking = attackingSide();
        int mine = sideOf(viewer.id);
        lines.add(defenders.color.chat() + "Defense " + ChatColor.WHITE + wins[1 - attacking] + ChatColor.GRAY + " - "
                + alive(defenders) + " alive" + (mine == 1 - attacking ? ChatColor.GRAY + " YOU" : ""));
        lines.add(attackers.color.chat() + "Attack " + ChatColor.WHITE + wins[attacking] + ChatColor.GRAY + " - "
                + alive(attackers) + " alive" + (mine == attacking ? ChatColor.GRAY + " YOU" : ""));
        lines.add(" ");
        lines.add(chargeLine(viewer));
        int[] coins = bank(viewer).clone();
        Player player = Bukkit.getPlayer(viewer.id);
        if (buying && player != null && present(viewer)) {
            for (int i = 0; i < EcoRoundsGame.COINS.length; i++) {
                coins[i] += BedwarsGame.count(player, EcoRoundsGame.COINS[i]);
            }
        }
        lines.add(ChatColor.WHITE + "Bank: " + EcoRoundsGame.shortCoins(coins));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        return lines;
    }

    /** Where the charge is, as this player's side knows it: the attackers all of it, the defenders once planted. */
    private String chargeLine(Gamer viewer) {
        String head = ChatColor.WHITE + "Charge: ";
        if (planted) {
            return head + ChatColor.RED + BreachMap.SITES[plantedSite];
        }
        if (viewer.team != attackers) {
            return head + ChatColor.GRAY + "unknown";
        }
        if (carrier != null) {
            Gamer gamer = gamers.get(carrier);
            return head + ChatColor.RED + (gamer == null ? "?" : gamer.name);
        }
        return dropped != null ? head + ChatColor.YELLOW + "dropped " + ChatColor.GRAY + where(dropped) : head + ChatColor.GRAY + "-";
    }
}
