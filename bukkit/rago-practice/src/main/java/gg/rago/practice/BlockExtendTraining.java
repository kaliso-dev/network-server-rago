package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Block extend on the owner's map Double Block Ladder (the owner's ask of 28/11, evening, in the
 * place of the three levels of BlockClutchExtend): the player starts at the edge of a pit, a block
 * back from the edge of the map's platform (the owner, 28/11, night: "il faut que le joueur spawn 1
 * block derriere"), in front of RagoBot, a zombie that never moves; a second later it hits them,
 * always the same hit, straight back over the pit: a plain hit of 1.8, as a player's without sprint
 * ("il faut qu'on prenne un kb normal", not the Knockback II of the map's zombie). They save
 * themselves with a double extend, wool and ladders: once they stand on their own blocks (or hold on
 * to their ladder) for half a second in the band of the level, "SAVED!", a sound, and back to the
 * start. The five levels (the green dye) are the coloured bands of the map's walls, as its signs name
 * them: lime Very Easy at the top, then yellow, orange, red, and gray Impossible, lowest. Down on the
 * floor of the pit (or past it, in the void), back to the start at once, and the next hit a second
 * later. Each save adds one to the streak of the level; a miss ends it.
 */
final class BlockExtendTraining extends Training {

    /** The course: the copy of the map (or null: plain blocks), the start, RagoBot's place, the floor, the bands. */
    static final class Course {
        final MapCopy copy;
        /** x, y, z of the feet, yaw, pitch: the player's start, offsets from the origin of the map. */
        final double[] start;
        /** x, y, z, yaw: where RagoBot stands, facing the player. */
        final double[] bot;
        /** The height of the blocks of the floor of the pit: down on them, the attempt fails. */
        final int floor;
        /** For each level, the lowest and the highest block a save may stand on (or hold on to). */
        final int[][] bands;

        Course(MapCopy copy, double[] start, double[] bot, int floor, int[][] bands) {
            this.copy = copy;
            this.start = start;
            this.bot = bot;
            this.floor = floor;
            this.bands = bands;
        }
    }

    /**
     * The level of the Knockback of RagoBot's hit: none, a plain hit (the owner, 28/11, night: "on
     * prend trop de recul, il faut qu'on prenne un kb normal"; the zombie of his map has Knockback II).
     */
    static final int KNOCKBACK = 0;
    /**
     * The bands of the levels on the owner's map, from the top of its platform (the block under the
     * start, 0): the colours of its walls, lime 98-99, yellow 96-97, orange 94-95, red 91-93, gray 90
     * (the platform at 99, the floor of the pit at 87).
     */
    static final int[][] MAP_BANDS = {{-1, 0}, {-3, -2}, {-5, -4}, {-8, -6}, {-9, -9}};
    /** The colour of the walls of each level, in the chat. */
    private static final ChatColor[] BAND_CHAT = {ChatColor.GREEN, ChatColor.YELLOW, ChatColor.GOLD, ChatColor.RED, ChatColor.GRAY};
    /** The colour of the walls of each level, in words. */
    static final String[] BAND_NAMES = {"lime", "yellow", "orange", "red", "gray"};
    /** The colour of the wool of each band: the walls of the plain course. */
    private static final int[] BAND_WOOL = {5, 4, 1, 14, 7};
    /** The levels, the green dye: the names of the map's signs, easiest first. */
    private static final Variant[] LEVELS = {
        new Variant("very-easy", "Very Easy: save at the lime wall", false, "saves"),
        new Variant("easy", "Easy: save at the yellow wall", false, "saves"),
        new Variant("medium", "Medium: save at the orange wall", false, "saves"),
        new Variant("hard", "Hard: save at the red wall", false, "saves"),
        new Variant("impossible", "Impossible: save at the gray wall", false, "saves"),
    };
    /** From the start to the hit: a second (the owner: "attend 1 seconde avant de le frapper"). */
    static final int WAIT_TICKS = 20;
    /** Ticks still on one's own blocks that make a save: half a second. */
    static final int SAVED_TICKS = 10;
    /** Ticks from a save back to the start. */
    static final long AFTER_SAVE = 8L;
    /** An attempt that ends neither way in this many ticks after the hit starts again. */
    static final int GIVE_UP_TICKS = 200;
    /** Ids of the map's own leftovers: the white wool and the ladders the map's reset clears too. */
    private static final int WOOL_ID = 35;
    private static final int LADDER_ID = 65;

    private final Course course;
    private Zombie bot;
    private int hitIn;
    private boolean hit;
    private int hitTick;
    private int stillTicks;
    private double lastY;
    private boolean over;
    private int streak;
    private int best;
    private int placedSinceHit;
    /** The blocks the player placed in this attempt. */
    private final Set<Block> placedBlocks = new HashSet<>();
    /** True while RagoBot's own hit goes through (the damage hook lets only it through). */
    private boolean botHitting;

    BlockExtendTraining(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Course course) {
        super(host, mode, arena, teams, variants());
        this.course = course;
    }

    /** The five levels: the bands of the map's walls. */
    static Variant[] variants() {
        return LEVELS.clone();
    }

    /** Without the section of config.yml: the start, RagoBot, the floor and the bands as on the owner's map. */
    static Course plainCourse() {
        return new Course(null, new double[] {0.5, 1, 1.5, 180, 0}, new double[] {0.5, 1, -1.5, 0}, -12, MAP_BANDS);
    }

    /** The number of the level played, within the bands. */
    private int level() {
        return Math.max(0, Math.min(Math.min(course.bands.length, BAND_NAMES.length) - 1, variant));
    }

    /** The colour of the walls of the level played, coloured, for the chat. */
    private String wall() {
        return BAND_CHAT[level()] + BAND_NAMES[level()];
    }

    /**
     * Where a save holding on to a block at this height (from the top of the platform) stands for a
     * level of this band: 0 in it, 1 over it (too high), -1 under it (too low).
     */
    static int judge(int[] band, int blockY) {
        return blockY > band[1] ? 1 : blockY < band[0] ? -1 : 0;
    }

    /**
     * The places of the map's leftovers in a copy: its white wool and its ladders, the blocks of a
     * player that the map's own reset clears (fill ... air replace wool 0, then ladder).
     */
    static List<int[]> leftovers(MapCopy copy) {
        List<int[]> out = new ArrayList<>();
        int[] blocks = copy.blocks();
        for (int i = 0; i < blocks.length; i += 5) {
            if (blocks[i + 3] == WOOL_ID && blocks[i + 4] == 0 || blocks[i + 3] == LADDER_ID) {
                out.add(new int[] {blocks[i], blocks[i + 1], blocks[i + 2]});
            }
        }
        return out;
    }

    /**
     * The speed of a player hit by a mob holding a sword of this Knockback level, as a 1.8 server
     * gives it: the push of any hit (their speed halved, 0.4 away from the mob and 0.4 up, at most
     * 0.4 up), then level x 0.5 more the way the mob faces (its yaw) and 0.1 up. (ax, az): the mob;
     * (px, pz): the player; (vx, vy, vz): the player's speed before.
     */
    static double[] hitBy(double vx, double vy, double vz, double ax, double az, double px, double pz, float yaw, int level) {
        double[] push = ComboAi.knockback(vx, vy, vz, ax, az, px, pz, false, 0, 0);
        if (level > 0) {
            double r = Math.toRadians(yaw);
            push[0] += -Math.sin(r) * level * 0.5;
            push[1] += 0.1;
            push[2] += Math.cos(r) * level * 0.5;
        }
        return push;
    }

    /** A fall or a miss gives the next attempt by itself: no blaze rod. */
    @Override
    boolean restartUsed() {
        return false;
    }

    @Override
    String describe() {
        return "a second after the start, RagoBot hits you over the pit: double extend with your wool and ladders,"
                + " and stand on your own blocks at the wall of your level (green dye: the next level).";
    }

    @Override
    void build() {
        if (course.copy != null) {
            course.copy.build(arena);
            return;
        }
        // without the map: the edge where the player and RagoBot stand, the floor of the pit, and a
        // column of wool of the colour of each band on both sides, as the walls of the map
        int top = (int) Math.floor(course.start[1]) - 1;
        int edge = (int) Math.floor(course.start[2]);
        for (int x = -1; x <= 1; x++) {
            for (int z = -3; z <= edge; z++) {
                arena.build(x, top, z, Material.QUARTZ_BLOCK, 0);
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = edge + 1; z <= edge + 12; z++) {
                arena.build(x, course.floor, z, Material.STAINED_CLAY, (x + z) % 2 == 0 ? 13 : 5);
            }
        }
        for (int b = 0; b < course.bands.length && b < BAND_WOOL.length; b++) {
            for (int y = course.bands[b][0]; y <= course.bands[b][1]; y++) {
                arena.build(-5, top + y, edge + 4, Material.WOOL, BAND_WOOL[b]);
                arena.build(5, top + y, edge + 4, Material.WOOL, BAND_WOOL[b]);
            }
        }
    }

    @Override
    Location spawnOf(UUID player) {
        double[] start = course.start;
        Location at = arena.at(start[0], start[1], start[2], (float) start[3]);
        at.setPitch((float) start[4]);
        return at;
    }

    private Location botStart() {
        double[] at = course.bot;
        return arena.at(at[0], at[1], at[2], (float) at[3]);
    }

    @Override
    double fallY() {
        return arena.floorY() + course.floor - 3;
    }

    @Override
    ItemStack[] kit() {
        return new ItemStack[] {stack(Material.WOOL), stack(Material.LADDER)};
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    void onFight() {
        hitIn = WAIT_TICKS;
        hit = false;
        over = false;
        stillTicks = 0;
        placedSinceHit = 0;
        placedBlocks.clear();
        Player player = player();
        if (bot == null || !bot.isValid()) {
            bot = Bots.spawn(this, botStart(), "RagoBot", Color.fromRGB(0x55FF55), 0);
            // it never walks: the game holds it in place
            bot.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, Integer.MAX_VALUE, 255, false, false), true);
            ItemStack sword = new ItemStack(Material.WOOD_SWORD);
            if (KNOCKBACK > 0) {
                sword.addUnsafeEnchantment(Enchantment.KNOCKBACK, KNOCKBACK);
            }
            bot.getEquipment().setItemInHand(sword);
        } else {
            bot.teleport(botStart());
        }
        bot.setVelocity(new Vector());
        Bots.chase(bot, player);
        if (player != null) {
            title(player, ChatColor.YELLOW + "Get ready...", ChatColor.GRAY + "Save at the " + wall() + ChatColor.GRAY + " wall");
        }
    }

    @Override
    void ended() {
        Bots.remove(this, bot);
        bot = null;
    }

    @Override
    void tick() {
        Player player = player();
        if (player == null || over) {
            return;
        }
        holdBot();
        if (!hit) {
            hold(player);
            if (--hitIn <= 0) {
                hit(player);
            }
            refresh();
            return;
        }
        if (tickCount - hitTick < 5) {
            return;
        }
        double feet = player.getLocation().getY() - arena.floorY();
        if (feet < course.floor + 1.5) {
            // down on the floor of the pit: at once again, and the next hit a second later
            lost("You touched the ground.");
            return;
        }
        if (tickCount - hitTick > GIVE_UP_TICKS) {
            lost("Too long: again.");
            return;
        }
        boolean still = Math.abs(feet - lastY) < 0.05;
        lastY = feet;
        Block holder = still ? holder(player) : null;
        if (holder == null) {
            if (still && onGround(player) && placedSinceHit == 0) {
                lost("You landed without a block.");
            }
            stillTicks = 0;
            return;
        }
        if (++stillTicks < SAVED_TICKS) {
            return;
        }
        int where = judge(course.bands[level()], holder.getY() - arena.floorY());
        if (where != 0) {
            lost((where > 0 ? "Too high" : "Too low") + ": save at the " + wall() + ChatColor.RED + " wall.");
            return;
        }
        over = true;
        streak++;
        best = Math.max(best, streak);
        player.sendMessage(ChatColor.GREEN + "Well done, saved! " + ChatColor.GRAY + placedSinceHit
                + (placedSinceHit == 1 ? " block" : " blocks") + ", streak: " + ChatColor.WHITE + streak);
        title(player, ChatColor.GREEN + "" + ChatColor.BOLD + "SAVED!", ChatColor.GRAY + "Streak " + streak);
        sound(player, Sound.LEVEL_UP, 1.2f);
        sound(player, Sound.ORB_PICKUP, 1.5f);
        score(streak, true);
        again(AFTER_SAVE);
    }

    /** RagoBot stays where it stands, facing the player. */
    private void holdBot() {
        if (bot == null || !bot.isValid()) {
            return;
        }
        Location at = bot.getLocation();
        Location home = botStart();
        if (at.distanceSquared(home) > 0.01) {
            bot.teleport(home);
            bot.setVelocity(new Vector());
        }
    }

    /** Until the hit, the player stays at the start (they may look around). */
    private void hold(Player player) {
        Location at = player.getLocation();
        Location start = spawnOf(me);
        double dx = at.getX() - start.getX();
        double dy = at.getY() - start.getY();
        double dz = at.getZ() - start.getZ();
        if (dx * dx + dy * dy + dz * dz > 0.0025) {
            start.setYaw(at.getYaw());
            start.setPitch(at.getPitch());
            player.teleport(start);
            player.setFallDistance(0f);
        }
    }

    /** True if this place and look are the start's (to a hair). */
    static boolean still(Location at, Location start) {
        double dx = at.getX() - start.getX();
        double dy = at.getY() - start.getY();
        double dz = at.getZ() - start.getZ();
        return dx * dx + dy * dy + dz * dz < 0.0025 && Math.abs(angle(at.getYaw() - start.getYaw())) < 0.5
                && Math.abs(at.getPitch() - start.getPitch()) < 0.5;
    }

    /** An angle between -180 and 180 degrees. */
    private static float angle(float degrees) {
        float a = degrees % 360f;
        return a > 180f ? a - 360f : a < -180f ? a + 360f : a;
    }

    /** RagoBot's hit: a plain hit of 1.8 (KNOCKBACK 0), always the same, straight back over the pit. */
    private void hit(Player player) {
        Vector before = player.getVelocity();
        Location from = bot != null && bot.isValid() ? bot.getLocation() : botStart();
        Location at = player.getLocation();
        if (bot != null && bot.isValid()) {
            botHitting = true;
            try {
                player.damage(0.0, bot);
            } finally {
                botHitting = false;
            }
        }
        double[] push = hitBy(before.getX(), before.getY(), before.getZ(), from.getX(), from.getZ(), at.getX(), at.getZ(),
                (float) course.bot[3], KNOCKBACK);
        player.setVelocity(new Vector(push[0], push[1], push[2]));
        player.setFallDistance(0f);
        hit = true;
        hitTick = tickCount;
        lastY = at.getY() - arena.floorY();
        placedSinceHit = 0;
    }

    /** The block of theirs the player stands on, or the ladder of theirs they hold on to; null if none. */
    private Block holder(Player player) {
        Location at = player.getLocation();
        Block feet = at.getBlock();
        if (feet.getType() == Material.LADDER && placedBlocks.contains(feet)) {
            return feet;
        }
        for (double dx = -0.3; dx <= 0.31; dx += 0.3) {
            for (double dz = -0.3; dz <= 0.31; dz += 0.3) {
                Block under = at.clone().add(dx, -0.05, dz).getBlock();
                if (placedBlocks.contains(under) && under.getType().isSolid()) {
                    return under;
                }
                Block beside = at.clone().add(dx, 0.0, dz).getBlock();
                if (beside.getType() == Material.LADDER && placedBlocks.contains(beside)) {
                    return beside;
                }
            }
        }
        return null;
    }

    private void lost(String why) {
        over = true;
        String text = streak > 0 ? why + " The streak of " + streak + " starts again." : why;
        streak = 0;
        failed(text);
    }

    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        return hit && !over && near(block, 0, 0, 40, 30, 40);
    }

    @Override
    void placed(Player player, Block block) {
        placedSinceHit++;
        placedBlocks.add(block);
    }

    @Override
    void fell(Player player) {
        lost("You fell.");
    }

    @Override
    boolean mayTarget(Entity entity, Entity target) {
        return target instanceof Player && target.getUniqueId().equals(me);
    }

    /** RagoBot is never hurt. */
    @Override
    void entityHurt(Entity entity, EntityDamageEvent event) {
        event.setCancelled(true);
    }

    /** The player hits RagoBot: nothing. */
    @Override
    void hitEntity(Player attacker, Entity target, EntityDamageEvent event) {
        event.setCancelled(true);
    }

    /** Only the hit of the game goes through, without damage; RagoBot's own attacks do not. */
    @Override
    boolean damage(Player victim, Player attacker, EntityDamageEvent event) {
        if (bot == null || damager(event) != bot || !botHitting) {
            return false;
        }
        noDamage(event);
        return true;
    }

    /** The sidebar keeps to the jump: no ranking. */
    @Override
    boolean showsRanking() {
        return false;
    }

    @Override
    void trainingLines(List<String> lines) {
        lines.add(ChatColor.WHITE + "Save at: " + wall());
        lines.add(ChatColor.WHITE + "Streak: " + ChatColor.GREEN + streak);
        lines.add(ChatColor.WHITE + "Best: " + ChatColor.GREEN + best);
        lines.add(ChatColor.WHITE + "Blocks: " + ChatColor.GREEN + (hit ? placedSinceHit : 0));
        lines.add(ChatColor.GRAY + (hit ? "Save yourself!" : "Get ready..."));
    }
}
