package gg.rago.bedwars;

import gg.rago.lobby.api.FireballAim;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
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
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Rush Defense (Abel, 2/12: « si c'est bien fait c'est excellent »): a practice alone on an island
 * of Ranked Bed Wars. The player has some time and a budget of blocks (rush-defense: in config.yml)
 * to defend their bed; then a RagoBot rushes it in waves, from a platform past the edge of the
 * island, a technique more each wave, as a real player: a bridge, invisible (footprints, its armour
 * hidden), Jump Boost, blocked in on the bed, fireballs, TNT on the defense; from wave 7, two of them
 * at random and Speed. It bridges to the bed (the lobby's botGoal), fights the player who comes near,
 * and digs through the defense at the speed of its tools. Its death, or the time of the wave run
 * out, holds the wave: a pause, the blocks refilled, the next wave. The bed broken ends the game:
 * the score is the waves held. No stats, no replay. Main thread only.
 */
final class RushDefenseGame extends BedwarsGame {

    /** What the RagoBot does in a wave. */
    enum Technique {
        BRIDGE("Bridge rush"),
        INVISIBLE("Invisible"),
        JUMP("Jump Boost"),
        BLOCK_IN("Block-in"),
        FIREBALL("Fireballs"),
        TNT("TNT"),
        SPEED("Speed");

        final String label;

        Technique(String label) {
            this.label = label;
        }
    }

    /** The techniques added one a wave, from wave 2 (the order of the vault, 2/12). */
    static final Technique[] ONE_A_WAVE = {Technique.INVISIBLE, Technique.JUMP, Technique.BLOCK_IN, Technique.FIREBALL,
        Technique.TNT};
    /** The RagoBot reaches a block this far from its eyes, as a player. */
    static final double REACH = 4.5;
    /** The edge of the island is looked for this far from the bed, towards the middle. */
    static final int SEARCH = 80;
    /** The platform this far from the bed when no edge is found. */
    static final int NO_EDGE = 24;
    /** A column empty this deep under the floor of the bed is the void. */
    static final int VOID_DEPTH = 12;
    /** It throws a fireball at the player between these distances, in blocks. */
    static final double FIREBALL_MIN = 6;
    static final double FIREBALL_MAX = 32;
    /** Its name in the messages. */
    static final String BOT = ChatColor.AQUA + "RagoBot";

    private final BedwarsSettings.RushDefenseRules rush;
    private final Team defenders;
    private final Team attackers;
    private final Random random = new Random();
    /** Where the RagoBot starts each wave, in its glass cage until the wave. */
    private Location platform;
    /** The blocks of the cage, and what was there before it. */
    private final Map<Block, int[]> cage = new LinkedHashMap<>();
    private int wave;
    private int held;
    private boolean waveOn;
    private int waveStart;
    private int nextWaveAt;
    private Set<Technique> techniques = EnumSet.noneOf(Technique.class);
    /** The block the RagoBot digs, and the ticks left. */
    private Block digging;
    private int digLeft;
    private boolean blockedIn;
    private boolean tntLit;
    private int lastFireball = -1000;

    RushDefenseGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        rush = plugin.settings().rushDefense();
        defenders = teams.get(0);
        attackers = teams.get(1);
        nextWaveAt = rush.build;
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

    /** The invisible RagoBot leaves footprints: the defender can spot it. */
    @Override
    boolean invisibleTraces() {
        return true;
    }

    /** Over when the player or the RagoBot is gone: everyone back to the lobby. */
    @Override
    void checkEnd() {
        if (phase != Phase.ENDED && present().size() < 2) {
            close();
        }
    }

    // --- The map: the RagoBot's platform -----------------------------------------------------------

    @Override
    void setUp() {
        destroyBed(attackers);
        for (Gamer gamer : gamers.values()) {
            if (gamer.team == defenders) {
                gamer.shears = true;
                gamer.pickaxe = 0;
                gamer.axe = 0;
            }
        }
        World world = instance.world();
        MapPoint bedPoint = defenders.bedPoint() != null ? defenders.bedPoint() : defenders.points.spawn;
        Block bed = bedPoint.blockIn(world);
        double[] middle = middle();
        double bx = bed.getX() + 0.5;
        double bz = bed.getZ() + 0.5;
        double dx = middle[0] - bx;
        double dz = middle[1] - bz;
        double length = Math.hypot(dx, dz);
        if (length < 1e-6) {
            dx = 1;
            dz = 0;
            length = 1;
        }
        dx /= length;
        dz /= length;
        int y = bed.getY();
        boolean[] empty = new boolean[SEARCH + 1];
        for (int d = 1; d <= SEARCH; d++) {
            empty[d] = emptyColumn(world, (int) Math.floor(bx + dx * d), y, (int) Math.floor(bz + dz * d));
        }
        int distance = platformDistance(empty, rush.gap);
        int px = (int) Math.floor(bx + dx * distance);
        int pz = (int) Math.floor(bz + dz * distance);
        byte colour = (byte) attackers.color.woolData();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                instance.build(world.getBlockAt(px + x, y - 1, pz + z), Material.STAINED_CLAY, colour);
                for (int up = 0; up <= 2; up++) {
                    Block room = world.getBlockAt(px + x, y + up, pz + z);
                    if (room.getType() != Material.AIR) {
                        instance.build(room, Material.AIR, (byte) 0);
                    }
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean ring = Math.abs(x) == 2 || Math.abs(z) == 2;
                for (int up = 0; up <= 2; up++) {
                    if (ring && up < 2 || !ring && up == 2) {
                        Block glass = world.getBlockAt(px + x, y + up, pz + z);
                        cage.put(glass, new int[] {typeId(glass), glass.getData()});
                    }
                }
            }
        }
        closeCage();
        float yaw = (float) Math.toDegrees(Math.atan2(-(bx - (px + 0.5)), bz - (pz + 0.5)));
        platform = new Location(world, px + 0.5, y, pz + 0.5, yaw, 0f);
    }

    /** The middle of the map: its emerald generators, else the spawns of the other teams. */
    private double[] middle() {
        BedwarsMap map = instance.map();
        List<MapPoint> points = new ArrayList<>(map.emeralds());
        if (points.isEmpty()) {
            for (BedwarsMap.Team team : map.teams().values()) {
                if (team != defenders.points && team.spawn != null) {
                    points.add(team.spawn);
                }
            }
        }
        if (points.isEmpty()) {
            MapPoint watch = map.spectatorPoint();
            return new double[] {watch.x(), watch.z()};
        }
        double x = 0;
        double z = 0;
        for (MapPoint point : points) {
            x += point.x();
            z += point.z();
        }
        return new double[] {x / points.size(), z / points.size()};
    }

    /** True if nothing is there from above the head down to deep under the floor: the void. */
    private static boolean emptyColumn(World world, int x, int y, int z) {
        for (int at = y + 2; at >= y - 1 - VOID_DEPTH; at--) {
            if (world.getBlockAt(x, at, z).getType() != Material.AIR) {
                return false;
            }
        }
        return true;
    }

    /**
     * How far from the bed the middle of the platform goes: past the edge of the island (the last
     * block before three empty columns in a row, empty[d] for d blocks from the bed), gap blocks of
     * void, then the platform of three blocks; NO_EDGE without an edge.
     */
    static int platformDistance(boolean[] empty, int gap) {
        int run = 0;
        for (int d = 1; d < empty.length; d++) {
            run = empty[d] ? run + 1 : 0;
            if (run == 3) {
                return d - 3 + gap + 2;
            }
        }
        return NO_EDGE;
    }

    @SuppressWarnings("deprecation") // Block#getTypeId: the 1.8 block id
    private static int typeId(Block block) {
        return block.getTypeId();
    }

    private void closeCage() {
        for (Block glass : cage.keySet()) {
            instance.build(glass, Material.GLASS, (byte) 0);
        }
    }

    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to set a block with its data
    private void openCage() {
        for (Map.Entry<Block, int[]> glass : cage.entrySet()) {
            glass.getKey().setTypeIdAndData(glass.getValue()[0], (byte) glass.getValue()[1], false);
        }
    }

    @Override
    Location spawnOf(Gamer gamer) {
        return gamer.team == attackers && platform != null ? platform.clone() : super.spawnOf(gamer);
    }

    // --- The kits ----------------------------------------------------------------------------------

    @Override
    void giveKit(Player player, Gamer gamer) {
        if (gamer.team == attackers) {
            botKit(player, gamer, Math.max(1, waveOn ? wave : wave + 1));
            return;
        }
        bedwarsKit(player, gamer);
        refill(player, gamer);
    }

    /** The defender's blocks back up to the budget. */
    private void refill(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        for (Map.Entry<String, Integer> block : rush.blocks.entrySet()) {
            ShopItem item = catalog.byId(block.getKey());
            if (item == null) {
                continue;
            }
            ItemStack wanted = stack(item, gamer);
            int have = 0;
            for (ItemStack one : inventory.getContents()) {
                if (one != null && one.getType() == wanted.getType()) {
                    have += one.getAmount();
                }
            }
            if (have < block.getValue()) {
                wanted.setAmount(block.getValue() - have);
                give(player, gamer, wanted, ShopItem.Category.BLOCKS);
            }
        }
        player.updateInventory();
    }

    /**
     * The RagoBot's kit for this wave, as a player who bought more each time: its sword, armour,
     * pickaxe and axe a tier up at waves 3 and 5 (iron armour from 6), shears, a stack of wool.
     */
    private void botKit(Player player, Gamer gamer, int number) {
        gamer.shears = true;
        gamer.armor = number >= 6 ? 2 : number >= 3 ? 1 : 0;
        int tier = number >= 5 ? 2 : number >= 3 ? 1 : 0;
        gamer.pickaxe = Math.min(tier, catalog.pickaxes().size() - 1);
        gamer.axe = Math.min(tier, catalog.axes().size() - 1);
        bedwarsKit(player, gamer);
        ShopItem sword = number >= 5 ? catalog.byId("iron_sword") : number >= 3 ? catalog.byId("stone_sword") : null;
        if (sword != null) {
            player.getInventory().remove(Material.WOOD_SWORD);
            give(player, gamer, stack(sword, gamer), ShopItem.Category.MELEE);
        }
        give(player, gamer, new ItemStack(Material.WOOL, 64, attackers.color.woolData()), ShopItem.Category.BLOCKS);
        player.updateInventory();
    }

    // --- The waves ---------------------------------------------------------------------------------

    /** The techniques of this wave: the bridge always, one more a wave from 2 to 6, then two at random and Speed. */
    static Set<Technique> techniques(int number, Random random) {
        Set<Technique> set = EnumSet.of(Technique.BRIDGE);
        if (number >= 2 && number < 2 + ONE_A_WAVE.length) {
            set.add(ONE_A_WAVE[number - 2]);
        } else if (number >= 2 + ONE_A_WAVE.length) {
            List<Technique> pool = new ArrayList<>(Arrays.asList(ONE_A_WAVE));
            Collections.shuffle(pool, random);
            set.add(pool.get(0));
            set.add(pool.get(1));
            set.add(Technique.SPEED);
        }
        return set;
    }

    private Gamer bot() {
        return attackers.members.isEmpty() ? null : gamers.get(attackers.members.get(0));
    }

    private Gamer defender() {
        return defenders.members.isEmpty() ? null : gamers.get(defenders.members.get(0));
    }

    private static Player online(Gamer gamer) {
        return gamer == null ? null : Bukkit.getPlayer(gamer.id);
    }

    @Override
    void started() {
        Player player = online(defender());
        if (player != null) {
            player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "DEFEND YOUR BED",
                    ChatColor.GRAY + "The first wave in " + rush.build + " seconds");
        }
    }

    @Override
    void events() {
        if (!waveOn && seconds >= nextWaveAt) {
            startWave();
        } else if (waveOn && seconds - waveStart >= rush.wave) {
            broadcast(ChatColor.GREEN + "Wave " + wave + " held: " + BOT + ChatColor.GREEN + " ran out of time.", null);
            endWave();
        }
        if (waveOn && techniques.contains(Technique.FIREBALL) && seconds - lastFireball >= rush.fireball) {
            throwFireball();
        }
    }

    private void startWave() {
        wave++;
        techniques = techniques(wave, random);
        waveOn = true;
        waveStart = seconds;
        blockedIn = false;
        tntLit = false;
        digging = null;
        Gamer gamer = bot();
        Player bot = online(gamer);
        if (bot != null) {
            botKit(bot, gamer, wave);
            int ticks = rush.wave * 20 + 40;
            if (techniques.contains(Technique.INVISIBLE)) {
                bot.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, ticks, 0, true, false), true);
            }
            if (techniques.contains(Technique.JUMP)) {
                bot.addPotionEffect(new PotionEffect(PotionEffectType.JUMP, ticks, 1, true, false), true);
            }
            if (techniques.contains(Technique.SPEED)) {
                bot.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, ticks, 0, true, false), true);
            }
            MapPoint bed = defenders.bedPoint();
            plugin.lobby().botGoal(gamer.id, (bed != null ? bed : defenders.points.spawn).in(instance.world()));
        }
        openCage();
        Player player = online(defender());
        if (player != null) {
            player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "WAVE " + wave, ChatColor.GRAY + labels(techniques));
            player.playSound(player.getLocation(), Sound.WITHER_SPAWN, 0.6f, 1.2f);
        }
        broadcast(ChatColor.RED + "Wave " + wave + ChatColor.GRAY + ": " + ChatColor.WHITE + labels(techniques), null);
        sidebars();
    }

    static String labels(Set<Technique> techniques) {
        StringBuilder line = new StringBuilder();
        for (Technique technique : techniques) {
            line.append(line.length() == 0 ? "" : ", ").append(technique.label);
        }
        return line.toString();
    }

    /** The wave held: the RagoBot back in its cage with the next kit, the blocks refilled, a pause. */
    private void endWave() {
        waveOn = false;
        held++;
        digging = null;
        nextWaveAt = seconds + rush.pause;
        Gamer gamer = bot();
        Player bot = online(gamer);
        if (bot != null) {
            for (PotionEffect effect : bot.getActivePotionEffects()) {
                bot.removePotionEffect(effect.getType());
            }
            heal(bot);
            bot.setFallDistance(0f);
            bot.teleport(platform);
            botKit(bot, gamer, wave + 1);
        }
        closeCage();
        Gamer defending = defender();
        Player player = online(defending);
        if (player != null && !defending.respawning) {
            refill(player, defending);
            player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "WAVE " + wave + " HELD",
                    ChatColor.GRAY + "Blocks refilled. Wave " + (wave + 1) + " in " + rush.pause + " seconds");
            player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);
        }
        sidebars();
    }

    @Override
    void everySecond() {
        Player player = online(defender());
        if (player == null) {
            return;
        }
        int left = waveOn ? rush.wave - (seconds - waveStart) : nextWaveAt - seconds;
        player.setLevel(Math.max(0, left));
        if (!waveOn && left > 0 && left <= 3) {
            player.playSound(player.getLocation(), Sound.NOTE_STICKS, 1f, 1f);
        }
    }

    // --- Deaths ------------------------------------------------------------------------------------

    /** The RagoBot never is out; the defender is, without their bed (the end of the game). */
    @Override
    boolean finalDeath(Gamer gamer) {
        return gamer.team != attackers && super.finalDeath(gamer);
    }

    /**
     * A death of the RagoBot holds the wave; one of the player, they come back as in Bed Wars while
     * their bed stands. Nothing in the stats.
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
        gamer.lastDamager = null;
        if (author != null) {
            author.kills++;
        }
        String how = voidDeath ? (author == null ? " fell into the void." : " was knocked into the void by ")
                : (author == null ? " died." : " was killed by ");
        broadcast(gamer.coloured() + ChatColor.GRAY + how + (author == null ? "" : author.coloured() + ChatColor.GRAY + "."),
                deathSound());
        if (gamer.team == attackers) {
            if (waveOn) {
                endWave();
            } else {
                heal(victim);
                victim.setFallDistance(0f);
                victim.teleport(platform);
            }
            return;
        }
        if (!defenders.bed) {
            end(attackers);
            return;
        }
        beforeDeath(victim, gamer);
        victim.closeInventory();
        victim.getInventory().clear();
        victim.getInventory().setArmorContents(null);
        heal(victim);
        victim.setGameMode(GameMode.SPECTATOR);
        victim.teleport(watchPoint());
        gamer.respawning = true;
        respawnLater(victim, gamer);
        sidebars();
    }

    /** The bed broken: the end, the score is the waves held. */
    @Override
    void breakBed(Player breaker, Team team) {
        Gamer gamer = gamers.get(breaker.getUniqueId());
        if (gamer == null || team != defenders || !team.bed || phase != Phase.PLAYING) {
            return;
        }
        gamer.beds++;
        destroyBed(team);
        waveOn = false;
        plugin.lobby().botGoal(gamer.id, null);
        broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "BED DESTRUCTION > " + ChatColor.RED + "Your bed was destroyed by "
                + gamer.coloured() + ChatColor.RED + " in wave " + wave + "!", Sound.ENDERDRAGON_GROWL);
        end(attackers);
    }

    @Override
    List<String> endBoard() {
        List<String> lines = new ArrayList<>();
        lines.add("  " + ChatColor.YELLOW + ChatColor.BOLD + "Waves held: " + ChatColor.WHITE + held);
        lines.add("  " + ChatColor.GRAY + "The bed fell in wave " + wave + ".");
        return lines;
    }

    @Override
    String summaryLine(Gamer gamer) {
        return ChatColor.GRAY + "  You: " + held + " waves held, " + gamer.kills + " kills";
    }

    // --- The RagoBot at the bed: it digs, blocks itself in, lights TNT, throws fireballs ----------

    @Override
    void quarter() {
        Gamer gamer = bot();
        Player bot = online(gamer);
        if (!waveOn || bot == null || gamer.respawning || bot.getGameMode() != GameMode.SURVIVAL || !defenders.bed
                || defenders.bedPoint() == null) {
            digging = null;
            return;
        }
        World world = instance.world();
        List<Block> halves = Instance.bedOf(defenders.bedPoint().blockIn(world));
        Location eye = bot.getEyeLocation();
        Block next = null;
        Block front = null;
        for (Block half : halves) {
            Location centre = half.getLocation().add(0.5, 0.3, 0.5);
            if (!centre.getWorld().equals(eye.getWorld()) || eye.distance(centre) > REACH) {
                continue;
            }
            Block[] hit = firstOnTheLine(eye, centre, halves);
            if (hit == null) {
                continue;
            }
            if (halves.contains(hit[0])) {
                next = hit[0];
                front = hit[1];
                break;
            }
            if (next == null && instance.isPlaced(hit[0])) {
                next = hit[0];
                front = hit[1];
            }
        }
        if (next == null) {
            digging = null;
            return;
        }
        boolean bed = halves.contains(next);
        if (techniques.contains(Technique.BLOCK_IN) && !blockedIn) {
            blockedIn = true;
            blockIn(bot, next);
        }
        if (techniques.contains(Technique.TNT) && !tntLit && !bed && front != null) {
            tntLit = true;
            host.primeTnt(front.getLocation().add(0.5, 0, 0.5), gamer.id);
            world.playSound(front.getLocation(), Sound.FUSE, 1f, 1f);
        }
        if (!next.equals(digging)) {
            digging = next;
            digLeft = bestDigTicks(next.getType(), bot.getInventory().getContents());
        }
        digLeft -= 5;
        world.playSound(next.getLocation(), digSound(next.getType()), 0.6f, 0.8f);
        if (digLeft > 0) {
            return;
        }
        digging = null;
        if (bed) {
            breakBed(bot, defenders);
            return;
        }
        playBreak(next);
        instance.restore(next);
    }

    @SuppressWarnings("deprecation") // Block#getTypeId: the 1.8 block id, for the particles
    private static void playBreak(Block block) {
        block.getWorld().playEffect(block.getLocation(), Effect.STEP_SOUND, block.getTypeId());
    }

    /**
     * The first block on the line from the eyes to this point that stops it (a bed half, a block
     * that is not air nor a plant), and the air block before it (or null); null if none.
     */
    private static Block[] firstOnTheLine(Location from, Location to, List<Block> halves) {
        Vector step = to.toVector().subtract(from.toVector());
        double length = step.length();
        int steps = (int) Math.ceil(length / 0.1);
        step.multiply(1.0 / Math.max(1, steps));
        Location at = from.clone();
        Block start = from.getBlock();
        Block before = null;
        Block last = start;
        for (int i = 0; i <= steps; i++) {
            Block block = at.getBlock();
            if (!block.equals(last)) {
                if (halves.contains(block) || stops(block.getType())) {
                    return new Block[] {block, before};
                }
                before = block;
                last = block;
            }
            at.add(step);
        }
        return null;
    }

    /** True if this block stops the RagoBot's reach: solid, or a ladder. */
    static boolean stops(Material type) {
        return type != Material.AIR && (type.isSolid() || type == Material.LADDER);
    }

    /** Wool around the RagoBot on the bed, but on the side of the bed: it digs in shelter. */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to set a block with its data
    private void blockIn(Player bot, Block towards) {
        Block feet = bot.getLocation().getBlock();
        int sx = Integer.signum(towards.getX() - feet.getX());
        int sz = Integer.signum(towards.getZ() - feet.getZ());
        boolean alongX = Math.abs(towards.getX() - feet.getX()) >= Math.abs(towards.getZ() - feet.getZ());
        Player player = online(defender());
        Block[] taken = player == null ? new Block[0]
                : new Block[] {player.getLocation().getBlock(), player.getLocation().getBlock().getRelative(0, 1, 0)};
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        List<Block> wool = new ArrayList<>();
        for (int[] side : sides) {
            boolean bedSide = alongX ? side[0] != 0 && side[0] == sx : side[1] != 0 && side[1] == sz;
            if (bedSide) {
                continue;
            }
            wool.add(feet.getRelative(side[0], 0, side[1]));
            wool.add(feet.getRelative(side[0], 1, side[1]));
        }
        wool.add(feet.getRelative(0, 2, 0));
        byte colour = (byte) attackers.color.woolData();
        for (Block block : wool) {
            if (block.getType() != Material.AIR || Arrays.asList(taken).contains(block) || cannotBuildAt(block) != null) {
                continue;
            }
            instance.markPlaced(block);
            block.setTypeIdAndData(Material.WOOL.getId(), colour, false);
        }
        bot.getWorld().playSound(feet.getLocation(), Sound.DIG_WOOL, 1f, 1f);
    }

    /** A fireball at the player, if the RagoBot sees them, not too near nor too far. */
    private void throwFireball() {
        Gamer gamer = bot();
        Player bot = online(gamer);
        Gamer defending = defender();
        Player player = online(defending);
        if (bot == null || player == null || defending.respawning || bot.getGameMode() != GameMode.SURVIVAL
                || !bot.getWorld().equals(player.getWorld())) {
            return;
        }
        double distance = bot.getLocation().distance(player.getLocation());
        if (distance < FIREBALL_MIN || distance > FIREBALL_MAX || !bot.hasLineOfSight(player)) {
            return;
        }
        lastFireball = seconds;
        Vector direction = player.getLocation().add(0, 1, 0).toVector().subtract(bot.getEyeLocation().toVector()).normalize();
        Fireball fireball = bot.launchProjectile(Fireball.class);
        fireball.setIsIncendiary(false);
        fireball.setYield(FIREBALL_YIELD);
        FireballAim.aim(fireball, direction);
        fireball.setVelocity(direction.clone().multiply(settings.fireball().speed));
    }

    // --- Digging times -----------------------------------------------------------------------------

    /** The fewest ticks to dig this block with one of these items (or the hand), as Minecraft 1.8. */
    static int bestDigTicks(Material block, ItemStack[] items) {
        int best = digTicks(block, null, 0);
        for (ItemStack item : items) {
            if (item != null) {
                best = Math.min(best, digTicks(block, item.getType(), item.getEnchantmentLevel(Enchantment.DIG_SPEED)));
            }
        }
        return best;
    }

    /**
     * The ticks to dig this block with this tool (null: the hand) and Efficiency level, by the rule
     * of Minecraft 1.8: each tick does speed / hardness / 30 of the block (100 if the tool cannot
     * harvest it), 0 at once.
     */
    static int digTicks(Material block, Material tool, int efficiency) {
        double hardness;
        String kind;
        boolean needsTool;
        switch (block) {
            case BED_BLOCK:
                hardness = 0.2;
                kind = "";
                needsTool = false;
                break;
            case WOOL:
                hardness = 0.8;
                kind = "shears";
                needsTool = false;
                break;
            case WOOD:
                hardness = 2;
                kind = "axe";
                needsTool = false;
                break;
            case LADDER:
                hardness = 0.4;
                kind = "axe";
                needsTool = false;
                break;
            case GLASS:
            case STAINED_GLASS:
            case THIN_GLASS:
            case STAINED_GLASS_PANE:
                hardness = 0.3;
                kind = "";
                needsTool = false;
                break;
            case ENDER_STONE:
                hardness = 3;
                kind = "pickaxe";
                needsTool = true;
                break;
            case HARD_CLAY:
            case STAINED_CLAY:
                hardness = 1.25;
                kind = "pickaxe";
                needsTool = true;
                break;
            case OBSIDIAN:
                hardness = 50;
                kind = "pickaxe";
                needsTool = true;
                break;
            default:
                hardness = 1.5;
                kind = "pickaxe";
                needsTool = true;
        }
        double speed = 1;
        boolean right = false;
        if (tool != null) {
            String name = tool.name();
            if (kind.equals("shears") && tool == Material.SHEARS) {
                speed = 5;
                right = true;
            } else if (kind.equals("pickaxe") && name.endsWith("_PICKAXE") || kind.equals("axe") && name.endsWith("_AXE")) {
                speed = tierSpeed(name);
                right = true;
            }
        }
        if (right && efficiency > 0) {
            speed += efficiency * efficiency + 1;
        }
        boolean harvests = !needsTool || right && (block != Material.OBSIDIAN || tool == Material.DIAMOND_PICKAXE);
        double perTick = speed / hardness / (harvests ? 30.0 : 100.0);
        return perTick >= 1 ? 0 : (int) Math.ceil(1 / perTick - 1e-9);
    }

    /** The speed of a tool by its material, as Minecraft 1.8. */
    static double tierSpeed(String name) {
        if (name.startsWith("WOOD_")) {
            return 2;
        }
        if (name.startsWith("STONE_")) {
            return 4;
        }
        if (name.startsWith("IRON_")) {
            return 6;
        }
        if (name.startsWith("DIAMOND_")) {
            return 8;
        }
        if (name.startsWith("GOLD_")) {
            return 12;
        }
        return 1;
    }

    private static Sound digSound(Material type) {
        switch (type) {
            case WOOL:
                return Sound.DIG_WOOL;
            case WOOD:
            case LADDER:
            case BED_BLOCK:
                return Sound.DIG_WOOD;
            default:
                return Sound.DIG_STONE;
        }
    }

    // --- The sidebar -------------------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + instance.map().world());
        lines.add("");
        if (waveOn) {
            lines.add(ChatColor.WHITE + "Wave: " + ChatColor.RED + wave);
            lines.add(ChatColor.WHITE + "Ends in: " + ChatColor.GREEN + clock(Math.max(0, rush.wave - (seconds - waveStart))));
        } else {
            lines.add(ChatColor.WHITE + (wave == 0 ? "Defend your bed" : "Pause"));
            lines.add(ChatColor.WHITE + "Wave " + (wave + 1) + " in: " + ChatColor.GREEN + clock(Math.max(0, nextWaveAt - seconds)));
        }
        lines.add(ChatColor.WHITE + "Waves held: " + ChatColor.GREEN + held);
        lines.add("");
        lines.add(ChatColor.WHITE + "Bed: " + (defenders.bed ? ChatColor.GREEN + "✔" : ChatColor.RED + "✘"));
        if (waveOn) {
            lines.add(ChatColor.AQUA + BOT + ChatColor.GRAY + ":");
            for (Technique technique : techniques) {
                lines.add(ChatColor.GRAY + " " + technique.label);
            }
        }
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        if (gamer.team == attackers) {
            return;
        }
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": defend your bed with your blocks; " + BOT
                + ChatColor.GREEN + " rushes it in waves, a technique more each wave.");
        player.sendMessage(ChatColor.GRAY + "Kill it or hold out " + rush.wave + " seconds to hold a wave; your blocks"
                + " come back between the waves. Your score: the waves held.");
    }
}
