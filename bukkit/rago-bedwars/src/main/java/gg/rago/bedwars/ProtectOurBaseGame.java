package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Currency;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Protect Our Base (Abel, 21/12: « comme Bed Wars, mais le but est de protéger sa base, peut-être
 * avec de meilleurs matériaux, en gardant le système fer / or / diamant / émeraude »), 1v1 to 4v4 on
 * its own map, the Rago Bastion ({@link BastionMap}): a game of Bed Wars (the forges, the diamonds and
 * emeralds, the shop, the upgrades and the traps of the plugin) where each team defends its Core
 * instead of a bed.
 *
 * <p>The Core is a beacon at the back of the team's Bastion, with points ({@link BaseCore}: 2 and 1 a
 * player by default, 3 in 1v1, 6 in 4v4). Each time an enemy breaks it (a beacon breaks in 4.5 s
 * whatever the tool, faster with Haste, slower with Mining Fatigue), it loses a point and stays; its
 * team hears it ("CORE UNDER ATTACK!"). At 0 it is destroyed: its team no longer respawns, the
 * breaker gets it as a bed broken in their stats. Explosions never touch it (a block of the map).
 *
 * <p>The game starts with the fortification (protect-our-base.fortification-secondes, 90 s): a Veil
 * of glass stands between each territory and the no man's land, nobody builds past it, nobody fights,
 * no pearl, fireball, TNT, egg nor spawn egg is used, the forges go faster
 * (forge-fortification) and the Cores cannot be hit. The Architect, an NPC in each Bastion, sells the
 * fortifications ({@link Fortifications}): harder blocks, iron doors only the team opens, and the
 * upgrades of the Core (Core Plating, Core Mending). Then the Assault: the Veils fall, the rest is Bed
 * Wars. Against the stalemate, the Core Decay (usure-minutes, every Core a point less each
 * usure-secondes), then the collapse of every Core (fin-des-lits), then a draw (fin-de-partie).
 * Main thread only.
 */
final class ProtectOurBaseGame extends BedwarsGame {

    static final String ARCHITECT_NAME = ChatColor.GOLD + "" + ChatColor.BOLD + "ARCHITECT";
    static final String MENU_TITLE = "Architect";
    /** The glass of the Veils: light blue panes. */
    static final byte VEIL_COLOUR = 3;
    /** What nobody throws nor uses before the Assault: pearls, fireballs, Bridge Eggs, Bedbugs, Dream Defenders. */
    private static final Set<Material> HELD_BACK = EnumSet.of(Material.ENDER_PEARL, Material.FIREBALL, Material.EGG,
            Material.SNOW_BALL, Material.MONSTER_EGG);
    /** An NPC this near the spot of an Architect is that Architect (the spot NpcSpot fits it to). */
    private static final double ARCHITECT_REACH = 2.0;
    private static final String CROSS = "✘";

    private final ProtectOurBaseRules pob;
    /** The Core of each team. */
    private final Map<Team, BaseCore> cores = new HashMap<>();
    /** The Team Gates placed: the lower half of each, by its key, and the team that placed it. */
    private final Map<Long, Team> gates = new HashMap<>();
    /** How many times each player broke an enemy Core (each point taken). */
    private final Map<UUID, Integer> coreHits = new HashMap<>();
    /** Where the Architects stand. */
    private final List<Location> architects = new ArrayList<>();
    /** True on the Rago Bastion: its Veils, its Architects; on another map, the fortification without them. */
    private final boolean bastion;
    /** False during the fortification, true from the Assault. */
    private boolean assault;
    /** The last NPC clicked: the upgrades NPC or an Architect (see isUpgrades). */
    private Entity clicked;

    ProtectOurBaseGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.pob = ProtectOurBaseRules.read(plugin.getConfig());
        this.bastion = BastionMap.WORLD.equalsIgnoreCase(instance.map().world());
        for (Team team : teams) {
            cores.put(team, new BaseCore(pob.corePoints(team.members.size())));
        }
    }

    /** Its own events: those of protect-our-base.evenements. */
    @Override
    int[] times() {
        return pob.events();
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        BaseCore core = cores.get(gamer.team);
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured()
                + ChatColor.GREEN + " team.");
        player.sendMessage(ChatColor.YELLOW + "No bed: your base has a " + ChatColor.AQUA + "Core" + ChatColor.YELLOW
                + " (the beacon at its back), " + core.hearts() + ChatColor.YELLOW + ". Each time an enemy breaks it, it loses a"
                + " point; at 0 your team no longer respawns.");
        if (pob.fortifySeconds > 0) {
            player.sendMessage(ChatColor.GRAY + "First " + clock(pob.fortifySeconds) + " to fortify behind the Veils, no fight:"
                    + " the " + ChatColor.GOLD + "Architect" + ChatColor.GRAY + " sells harder blocks and the upgrades of your Core."
                    + " Then the Assault!");
        }
    }

    // --- The Architects and the Veils -----------------------------------------------------------

    @Override
    void setUp() {
        if (!bastion) {
            return;
        }
        World world = instance.world();
        if (economy()) {
            for (Team team : teams) {
                if (team.points == null || team.points.spawn == null) {
                    continue;
                }
                Location spot = BastionMap.architect(team.color).in(world);
                spawnNpc(spot, team.points.spawn.in(world), ARCHITECT_NAME, true);
                architects.add(spot);
            }
        }
        if (pob.fortifySeconds > 0) {
            veils(true);
        }
    }

    /** The Veils go up (in the copy of the map: the rollback takes them away) or fall. */
    private void veils(boolean up) {
        World world = instance.world();
        for (int side : new int[] {-1, 1}) {
            int x = side * BastionMap.VEIL_U;
            for (int z = -BastionMap.VEIL_HALF; z <= BastionMap.VEIL_HALF; z++) {
                for (int y = BastionMap.VEIL_BOTTOM; y <= BastionMap.VEIL_TOP; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (up && block.getType() == Material.AIR) {
                        instance.build(block, Material.STAINED_GLASS_PANE, VEIL_COLOUR);
                    } else if (!up && block.getType() == Material.STAINED_GLASS_PANE) {
                        instance.build(block, Material.AIR, (byte) 0);
                    }
                }
            }
        }
    }

    /** True if this column is in the no man's land of the Rago Bastion, between its Veils. */
    static boolean inNoMansLand(int x) {
        return Math.abs(x) <= BastionMap.VEIL_U;
    }

    /** True while the teams fortify, before the Assault. */
    boolean fortifying() {
        return !assault;
    }

    @Override
    void started() {
        if (pob.fortifySeconds <= 0) {
            assault();
            return;
        }
        title(ChatColor.GOLD + "" + ChatColor.BOLD + "FORTIFY!", ChatColor.WHITE + "The Assault in " + clock(pob.fortifySeconds));
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "FORTIFY! " + ChatColor.YELLOW + "Build your defences: the Veils fall in "
                + clock(pob.fortifySeconds) + ".", Sound.ANVIL_USE);
    }

    /** The Assault: the Veils fall, the fight is on. */
    private void assault() {
        assault = true;
        if (bastion && pob.fortifySeconds > 0) {
            veils(false);
        }
        title(ChatColor.RED + "" + ChatColor.BOLD + "ASSAULT!", ChatColor.WHITE + "Break the enemy Core!");
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "ASSAULT! " + ChatColor.YELLOW + "The Veils are down: break the enemy "
                + "Core, protect yours!", Sound.WITHER_SPAWN);
        sidebars();
    }

    @Override
    boolean pvp() {
        return assault;
    }

    @Override
    String cannotBuildAt(Block block) {
        String refused = super.cannotBuildAt(block);
        if (refused != null || assault) {
            return refused;
        }
        if (bastion && inNoMansLand(block.getX())) {
            return "The Veils hold until the Assault: build behind yours!";
        }
        return null;
    }

    @Override
    String refusedPlace(Player player, Block block) {
        if (assault) {
            return null;
        }
        if (block.getType() == Material.TNT) {
            return "TNT is for the Assault!";
        }
        Gamer gamer = gamers.get(player.getUniqueId());
        if (!bastion && gamer != null && nearerAnEnemy(gamer.team, block)) {
            // another map than the Bastion: no Veil, each team builds on its own half
            return "Build on your side until the Assault!";
        }
        return null;
    }

    /** True if this block is nearer the spawn of another team than this team's. */
    private boolean nearerAnEnemy(Team team, Block block) {
        if (team.points == null || team.points.spawn == null) {
            return false;
        }
        double own = team.points.spawn.flatDistanceSquared(block.getX(), block.getZ());
        for (Team other : teams) {
            if (other != team && other.points != null && other.points.spawn != null
                    && other.points.spawn.flatDistanceSquared(block.getX(), block.getZ()) < own) {
                return true;
            }
        }
        return false;
    }

    /** True if nobody uses this item before the Assault. */
    static boolean heldBack(Material type) {
        return HELD_BACK.contains(type);
    }

    @Override
    boolean use(Player player, ItemStack item) {
        if (assault || phase != Phase.PLAYING || item == null || !heldBack(item.getType())) {
            return false;
        }
        player.sendMessage(ChatColor.RED + "Not before the Assault!");
        return true;
    }

    @Override
    String cannotWindBoost(Player player, Gamer gamer) {
        return assault ? null : "Not before the Assault!";
    }

    /** During the fortification the forges go faster: the ticks they get more, four times a second. */
    @Override
    void quarter() {
        if (assault || pob.fortifyForge <= 1) {
            return;
        }
        int usual = seconds < settings.forge().fastStartSeconds ? 10 : 5;
        int more = 5 * pob.fortifyForge - usual;
        if (more <= 0) {
            return;
        }
        for (Generator forge : forges) {
            forge.tick(more);
        }
    }

    @Override
    void everySecond() {
        if (!assault) {
            int left = pob.fortifySeconds - seconds;
            if (left <= 0) {
                assault();
            } else if (left == 30 || left == 10 || left <= 5) {
                broadcast(ChatColor.YELLOW + "The Veils fall in " + ChatColor.RED + left + ChatColor.YELLOW
                        + (left == 1 ? " second!" : " seconds!"), left <= 5 ? Sound.NOTE_STICKS : null);
            }
        }
        long now = System.currentTimeMillis();
        for (Team team : teams) {
            BaseCore core = cores.get(team);
            if (team.bed && core.mend(now, pob.mendQuietSeconds * 1000L, pob.mendSeconds * 1000L)) {
                tell(team, ChatColor.GREEN + "Your Core mended a point: " + core.hearts(), Sound.ORB_PICKUP);
                sidebars();
            }
        }
        decay();
    }

    /** When the Core Decay starts: usure-minutes, at the pace of the events (Event Times of a private game). */
    private int decayAt() {
        return rules.times(new int[] {pob.decayAt})[0];
    }

    /** The Core Decay: from usure-minutes, every Core standing a point less each usure-secondes. */
    private void decay() {
        int since = seconds - decayAt();
        int collapse = rules.times(times())[4];
        if (since < 0 || collapse >= 0 && seconds >= collapse) {
            return;
        }
        if (since == 0) {
            for (BaseCore core : cores.values()) {
                core.startDecay();
            }
            broadcast(ChatColor.RED + "" + ChatColor.BOLD + "CORE DECAY! " + ChatColor.YELLOW + "Every Core loses a point every "
                    + clock(pob.decayEverySeconds) + " from now on: no more mending.", Sound.ENDERDRAGON_GROWL);
            title(ChatColor.RED + "" + ChatColor.BOLD + "CORE DECAY", ChatColor.WHITE + "The Cores are crumbling!");
            return;
        }
        if (since % pob.decayEverySeconds != 0) {
            return;
        }
        for (Team team : teams) {
            BaseCore core = cores.get(team);
            if (!team.bed) {
                continue;
            }
            if (core.decay() > 0) {
                tell(team, ChatColor.RED + "Your Core crumbles: " + core.hearts(), Sound.ZOMBIE_WOODBREAK);
                continue;
            }
            destroyBed(team);
            broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "CORE DESTRUCTION > " + team.color.coloured() + " Core"
                    + ChatColor.GRAY + " crumbled away!", Sound.ENDERDRAGON_GROWL);
            title(team, ChatColor.RED + "" + ChatColor.BOLD + "CORE DESTROYED!", ChatColor.WHITE + "You will no longer respawn!");
        }
        sidebars();
    }

    /** The timed events: the tiers of the generators as in Bed Wars, then the collapse of the Cores, then a draw. */
    @Override
    void events() {
        int[] times = rules.times(times());
        if (seconds == times[4]) {
            for (Team team : teams) {
                if (team.bed) {
                    destroyBed(team);
                }
            }
            broadcast(ChatColor.RED + "" + ChatColor.BOLD + "All Cores have collapsed!", Sound.ENDERDRAGON_GROWL);
            title(ChatColor.RED + "" + ChatColor.BOLD + "CORES COLLAPSED", ChatColor.WHITE + "Nobody respawns any more!");
            return;
        }
        if (times[5] >= 0 && seconds >= times[5]) {
            broadcast(ChatColor.YELLOW + "Time is up: the game ends in a draw.", Sound.NOTE_BASS);
            end(null);
            return;
        }
        super.events();
    }

    // --- The Cores --------------------------------------------------------------------------------

    @Override
    String objectiveName() {
        return "Core";
    }

    /** The block of the team's Core (where its beacon stands while it stands), or null. */
    private Block coreBlock(Team team) {
        MapPoint point = team.bedPoint();
        return point == null ? null : point.blockIn(instance.world());
    }

    @Override
    Block objective(Team team) {
        Block block = team.bed ? coreBlock(team) : null;
        return block != null && block.getType() == Material.BEACON ? block : null;
    }

    @Override
    Team bedTeam(Block block) {
        if (block.getType() != Material.BEACON) {
            return null;
        }
        for (Team team : teams) {
            MapPoint point = team.bedPoint();
            if (team.bed && point != null && point.blockX() == block.getX() && point.blockY() == block.getY()
                    && point.blockZ() == block.getZ()) {
                return team;
            }
        }
        return null;
    }

    /** A player broke an enemy Core (the host cancelled the break): a point less, destroyed at 0. */
    @Override
    void breakBed(Player breaker, Team team) {
        Gamer gamer = gamers.get(breaker.getUniqueId());
        BaseCore core = cores.get(team);
        if (gamer == null || core == null || !team.bed) {
            return;
        }
        if (!assault) {
            breaker.sendMessage(ChatColor.RED + "The Cores can't be hit before the Assault!");
            return;
        }
        long now = System.currentTimeMillis();
        int left = core.hit(now);
        coreHits.put(gamer.id, hits(gamer.id) + 1);
        Block block = coreBlock(team);
        if (block != null) {
            block.getWorld().playSound(block.getLocation(), Sound.ZOMBIE_METAL, 1f, 0.7f);
        }
        if (left > 0) {
            ActionBarLine.show(breaker, team.color.coloured() + " Core " + core.hearts(), plugin.getLogger());
            if (core.alert(now, pob.alertSeconds * 1000L)) {
                title(team, ChatColor.RED + "" + ChatColor.BOLD + "CORE UNDER ATTACK!", core.hearts());
                tell(team, ChatColor.RED + "Your Core is under attack by " + gamer.coloured() + ChatColor.RED + "! "
                        + core.hearts(), Sound.NOTE_PLING);
            }
            sidebars();
            return;
        }
        gamer.beds++;
        destroyBed(team);
        broadcast(destructionLine(team.color.coloured() + " Core", gamer.coloured(),
                plugin.lobby().recordBedBroken(modeId, gamer.id)), Sound.ENDERDRAGON_GROWL);
        title(team, ChatColor.RED + "" + ChatColor.BOLD + "CORE DESTROYED!", ChatColor.WHITE + "You will no longer respawn!");
        sidebars();
    }

    /** "CORE DESTRUCTION > Red Core was destroyed by qAbel's core #12!" (without the count when there is none). */
    static String destructionLine(String teamCore, String breaker, int total) {
        String line = ChatColor.WHITE + "" + ChatColor.BOLD + "CORE DESTRUCTION > " + teamCore + ChatColor.GRAY
                + " was destroyed by " + breaker;
        return total > 0 ? line + ChatColor.GRAY + "'s core " + ChatColor.YELLOW + "#" + KillLines.count(total)
                + ChatColor.GRAY + "!" : line + ChatColor.GRAY + "!";
    }

    /** The Core is gone: no beacon any more, a blast where it stood (no block broken). */
    @Override
    void destroyBed(Team team) {
        team.bed = false;
        BaseCore core = cores.get(team);
        if (core != null) {
            core.destroy();
        }
        Block block = coreBlock(team);
        if (block == null || block.getType() != Material.BEACON) {
            return;
        }
        instance.build(block, Material.AIR, (byte) 0);
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        block.getWorld().playEffect(at, Effect.EXPLOSION_HUGE, 0);
        block.getWorld().playSound(at, Sound.EXPLODE, 1f, 0.8f);
    }

    /** How many points of enemy Cores this player took. */
    int hits(UUID player) {
        Integer hits = coreHits.get(player);
        return hits == null ? 0 : hits;
    }

    // --- The Team Gates ---------------------------------------------------------------------------

    @Override
    void placed(Player player, Block block) {
        if (block.getType() != Material.IRON_DOOR_BLOCK) {
            return;
        }
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null) {
            return;
        }
        gates.put(key(block), gamer.team);
        // its upper half, placed with it: breakable, and gone at the rollback
        Block upper = block.getRelative(BlockFace.UP);
        if (!instance.isPlaced(upper)) {
            instance.markPlaced(upper, 0, (byte) 0);
        }
        player.sendMessage(ChatColor.GREEN + "Team Gate placed: only your team opens it, with a right click.");
    }

    @Override
    void broke(Player player, Block block) {
        forgetGate(block);
    }

    @Override
    void blasted(UUID author, List<Block> blocks) {
        for (Block block : blocks) {
            forgetGate(block);
        }
    }

    private void forgetGate(Block block) {
        gates.remove(key(block));
        // its upper half: the lower one under it
        gates.remove(key(block.getRelative(BlockFace.DOWN)));
    }

    private static long key(Block block) {
        return Instance.key(block.getX(), block.getY(), block.getZ());
    }

    /** True if the data of a half of a door is the upper half's. */
    static boolean upperHalf(byte data) {
        return (data & 8) != 0;
    }

    /** The data of the lower half of a door, opened if it was shut, shut if it was open. */
    static byte toggled(byte data) {
        return (byte) (data ^ 4);
    }

    /**
     * A right click on a block: a Core opens no menu (a block goes against it when sneaking); a Team
     * Gate opens or shuts for its team, not for the others.
     */
    @Override
    @SuppressWarnings("deprecation") // Block#getData, Block#setData: the 1.8 data value of a door
    boolean clickedBlock(Player player, Block block) {
        if (block.getType() == Material.BEACON) {
            return !player.isSneaking();
        }
        if (block.getType() != Material.IRON_DOOR_BLOCK) {
            return false;
        }
        Block lower = upperHalf(block.getData()) ? block.getRelative(BlockFace.DOWN) : block;
        Team owner = gates.get(key(lower));
        if (owner == null) {
            return false;
        }
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || gamer.team != owner) {
            player.sendMessage(ChatColor.RED + "This Team Gate belongs to the " + owner.color.coloured() + ChatColor.RED
                    + " team: break it!");
            return true;
        }
        byte data = lower.getData();
        lower.setData(toggled(data), false);
        boolean opened = (data & 4) == 0;
        lower.getWorld().playSound(lower.getLocation(), opened ? Sound.DOOR_OPEN : Sound.DOOR_CLOSE, 1f, 1f);
        return true;
    }

    // --- The Architect --------------------------------------------------------------------------

    /** The host asks first whether an NPC is an upgrades NPC: an Architect is one, told apart by where it stands. */
    @Override
    boolean isUpgrades(Entity entity) {
        clicked = entity;
        return super.isUpgrades(entity);
    }

    @Override
    void upgradesClicked(Player player) {
        Entity npc = clicked;
        clicked = null;
        if (npc != null && isArchitect(npc.getLocation())) {
            openArchitect(player);
            return;
        }
        super.upgradesClicked(player);
    }

    private boolean isArchitect(Location at) {
        for (Location spot : architects) {
            if (spot.getWorld().equals(at.getWorld()) && spot.distanceSquared(at) <= ARCHITECT_REACH * ARCHITECT_REACH) {
                return true;
            }
        }
        return false;
    }

    /** The menu of the Architect: the fortifications, then the upgrades of the team's Core. */
    void openArchitect(Player player) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || gamer.eliminated || gamer.respawning || phase == Phase.ENDED) {
            return;
        }
        BaseCore core = cores.get(gamer.team);
        final List<Fortifications.Offer> offers = Fortifications.offers();
        List<ItemStack> options = new ArrayList<>();
        for (Fortifications.Offer offer : offers) {
            int tier = offer.kind == Fortifications.OfferKind.CORE_PLATING ? core.plating() : 0;
            String state = state(offer, core);
            int price = offer.price(tier);
            boolean affords = count(player, offer.currency) >= price;
            List<String> lore = new ArrayList<>();
            for (String line : offer.lore) {
                lore.add(ChatColor.GRAY + line);
            }
            lore.add("");
            if (state != null) {
                lore.add(state);
            } else {
                lore.add(ChatColor.GRAY + "Cost: " + offer.currency.amount(price));
                lore.add(affords ? ChatColor.YELLOW + "Click to buy!" : ChatColor.RED + "You can't afford this!");
            }
            String name = offer.kind == Fortifications.OfferKind.CORE_PLATING && core.canPlate()
                    ? offer.name + " " + Fortifications.roman(tier + 1) : offer.name;
            options.add(ChoiceMenu.option(offer.icon, (short) 0,
                    (state == null && affords ? ChatColor.GREEN : ChatColor.RED) + name, lore));
        }
        ChoiceMenu.open(player, MENU_TITLE, options, (who, index) -> choose(who, offers.get(index)));
    }

    /** Why this offer is not for sale to this Core (maxed, bought, too late), or null. */
    static String state(Fortifications.Offer offer, BaseCore core) {
        switch (offer.kind) {
            case CORE_PLATING:
                if (!core.standing()) {
                    return ChatColor.RED + "Your Core is gone.";
                }
                return core.canPlate() ? null : ChatColor.GREEN + "Every tier bought: " + core.hearts();
            case CORE_MENDING:
                if (!core.standing()) {
                    return ChatColor.RED + "Your Core is gone.";
                }
                if (core.mending()) {
                    return ChatColor.GREEN + "Bought: your Core mends.";
                }
                return core.decaying() ? ChatColor.RED + "Too late: the Core Decay has started." : null;
            default:
                return null;
        }
    }

    private void choose(Player player, Fortifications.Offer offer) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || gamer.eliminated || gamer.respawning || phase == Phase.ENDED) {
            return;
        }
        BaseCore core = cores.get(gamer.team);
        if (offer.kind == Fortifications.OfferKind.BLOCKS) {
            buy(player, offer.item);
        } else {
            String refused = state(offer, core);
            int price = offer.price(offer.kind == Fortifications.OfferKind.CORE_PLATING ? core.plating() : 0);
            if (refused != null) {
                player.sendMessage(refused);
                player.playSound(player.getLocation(), Sound.VILLAGER_NO, 1f, 1f);
            } else if (payFor(player, price, offer.currency)) {
                String bought;
                if (offer.kind == Fortifications.OfferKind.CORE_PLATING) {
                    core.plate(pob.platingPoints);
                    bought = "Core Plating " + Fortifications.roman(core.plating());
                } else {
                    core.startMending(System.currentTimeMillis());
                    bought = "Core Mending";
                }
                tell(gamer.team, gamer.coloured() + ChatColor.GREEN + " bought " + ChatColor.GOLD + bought + ChatColor.GREEN
                        + ": " + core.hearts(), Sound.NOTE_PLING);
                sidebars();
            }
        }
        // the menu again, its prices and tiers up to date (not from inside the click)
        later(1L, () -> {
            if (ChoiceMenu.isOpen(player)) {
                openArchitect(player);
            }
        });
    }

    /** The player pays so much of this currency: true if they did, else they hear why not. */
    private static boolean payFor(Player player, int price, Currency currency) {
        int have = count(player, currency);
        if (have < price) {
            player.sendMessage(ChatColor.RED + "You don't have enough " + currency.displayName() + "! Need " + (price - have)
                    + " more!");
            player.playSound(player.getLocation(), Sound.VILLAGER_NO, 1f, 1f);
            return false;
        }
        player.getInventory().removeItem(new ItemStack(currency.material(), price));
        return true;
    }

    // --- Messages ---------------------------------------------------------------------------------

    /** A line, and a sound, for the players of this team still in the game. */
    private void tell(Team team, String line, Sound sound) {
        for (UUID id : team.members) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && host.gameOf(id) == this) {
                player.sendMessage(line);
                if (sound != null) {
                    player.playSound(player.getLocation(), sound, 1f, 1f);
                }
            }
        }
    }

    /** A title for the players of this team still in the game. */
    @SuppressWarnings("deprecation") // Player#sendTitle(String, String): the only one of 1.8
    private void title(Team team, String title, String subtitle) {
        for (UUID id : team.members) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && host.gameOf(id) == this) {
                player.sendTitle(title, subtitle);
            }
        }
    }

    /** The names of the timed events, in the order of protect-our-base.evenements. */
    private static final String[] EVENT_NAMES = {"Diamond II", "Emerald II", "Diamond III", "Emerald III", "Cores Collapse",
        "Game End"};

    /**
     * The next event and when, for the sidebar: the Assault during the fortification, then the
     * tiers, the Core Decay, the collapse, the end ("Diamond II in 3:00").
     */
    static String nextEvent(int seconds, int fortifySeconds, int decayAt, int[] times) {
        String name = null;
        int at = Integer.MAX_VALUE;
        if (fortifySeconds > seconds) {
            name = "Assault";
            at = fortifySeconds;
        }
        for (int i = 0; i < times.length; i++) {
            if (times[i] > seconds && times[i] < at) {
                name = EVENT_NAMES[i];
                at = times[i];
            }
        }
        if (decayAt > seconds && decayAt < at) {
            name = "Core Decay";
            at = decayAt;
        }
        if (name == null) {
            return ChatColor.WHITE + "Game End";
        }
        return (name.equals("Assault") ? ChatColor.GOLD : ChatColor.WHITE) + name + " in " + ChatColor.GREEN
                + clock(at - seconds);
    }

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..."
                : nextEvent(seconds, assault ? 0 : pob.fortifySeconds, decayAt(), rules.times(times())));
        lines.add("");
        for (Team team : teams) {
            int alive = 0;
            for (UUID member : team.members) {
                if (!gamers.get(member).eliminated) {
                    alive++;
                }
            }
            String state = team.bed ? cores.get(team).hearts() : alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS;
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + state
                    + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        lines.add(ChatColor.WHITE + "Final Kills: " + ChatColor.GREEN + viewer.finalKills);
        lines.add(ChatColor.WHITE + "Core Hits: " + ChatColor.GREEN + hits(viewer.id));
        return lines;
    }

    /** The end summary: the three first killers, then the player who took the most points of enemy Cores. */
    @Override
    List<String> endBoard() {
        List<String> lines = new ArrayList<>(super.endBoard());
        Gamer best = null;
        for (Gamer gamer : gamers.values()) {
            if (hits(gamer.id) > 0 && (best == null || hits(gamer.id) > hits(best.id))) {
                best = gamer;
            }
        }
        if (best != null) {
            lines.add("  " + ChatColor.AQUA + ChatColor.BOLD + "Top Sieger" + ChatColor.GRAY + " - " + best.coloured()
                    + ChatColor.GRAY + " - " + ChatColor.WHITE + hits(best.id) + " core hits");
        }
        return lines;
    }

    @Override
    String summaryLine(Gamer gamer) {
        return ChatColor.GRAY + "  You: " + gamer.kills + " kills, " + gamer.finalKills + " final kills, " + hits(gamer.id)
                + " core hits, " + gamer.beds + " cores destroyed";
    }

    /** The Core of a team, for the tests. */
    BaseCore core(Team team) {
        return cores.get(team);
    }
}
