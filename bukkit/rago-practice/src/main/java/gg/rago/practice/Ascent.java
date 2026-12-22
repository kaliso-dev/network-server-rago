package gg.rago.practice;

import gg.rago.game.GameMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Effect;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Ascent (the advanced list of modes, item 9: « roguelite, solo ou duo : 10 étages tirés de nos
 * Practice »): a climb of the RagoSpire ({@link AscentTower}), alone (ascent) or two by two
 * (ascent-duo). Ten floors, each a short drill of the Practice on its own stage east of the spire,
 * harder floor after floor ({@link AscentRun}): a sky bridge, a clutch drop, an extend run, a bed
 * breach, a Block Method technique against RagoBot, a sumo against RagoBot, a fireball leap, a
 * bed defense against rushing RagoBots. A floor is cleared before its clock runs out (the bed
 * defense: held until it does); a fall, a hit of RagoBot first, a bed lost or the clock costs a
 * life of the climb, and the floor starts again. Between two floors, on the balcony of the next
 * one, the climbers pick one of three offers: a blessing, or a curse that raises the score's
 * multiplier. No life left: the climb ends there. The summit: its points, those of each life left.
 *
 * <p>The tower of the day (Paris) has the seed of the day, the same for everyone: its score goes on
 * the board of the day and on the records (ascent.score, ascent.summit and their duo twins). A
 * practice seed (/ascent seed) climbs any other tower, off the boards. No damage anywhere: falls,
 * hits and fireballs only push. Main thread only.
 */
final class Ascent extends PracticeGame {

    /** The settings of config.yml (ascent:): the lives of a climb, the seconds to choose between two floors. */
    static final class Settings {
        final int lives;
        final int chooseSeconds;

        Settings(int lives, int chooseSeconds) {
            this.lives = lives;
            this.chooseSeconds = chooseSeconds;
        }

        /** What is wrong with these values, or null. */
        static String check(int lives, int chooseSeconds) {
            if (lives < 1 || lives > 5) {
                return "vies must be from 1 to 5";
            }
            if (chooseSeconds < 5 || chooseSeconds > 60) {
                return "secondes-choix must be from 5 to 60";
            }
            return null;
        }
    }

    /** The defaults: the three lives of the list, twenty seconds to choose. */
    static final Settings DEFAULTS = new Settings(3, 20);

    /** The name of the mode in /records. */
    static final String TITLE = "Ascent";
    /** The records: the best score and the fastest summit, alone and two by two. */
    static final Training.Variant SCORE = new Training.Variant("score", "Solo: best score", false, "points");
    static final Training.Variant SUMMIT = new Training.Variant("summit", "Solo: fastest summit", true, "");
    static final Training.Variant DUO_SCORE = new Training.Variant("duo-score", "Duo: best score", false, "points");
    static final Training.Variant DUO_SUMMIT = new Training.Variant("duo-summit", "Duo: fastest summit", true, "");

    /** The practice seed of a player (/ascent seed): their next climbs take that tower, off the boards. */
    static final Map<UUID, Integer> PRACTICE_SEEDS = new HashMap<>();

    /** The countdown before each floor. */
    static final int FLOOR_COUNTDOWN = 3;
    /** Ticks on the crown at the summit, and after the last life, before the lobby. */
    static final int SUMMIT_TICKS = 160;
    static final int OVER_TICKS = 60;
    /** The clutch training's rhythm: a hit every 10 ticks, a landing counts 8 ticks after the last one. */
    static final int HIT_EVERY_TICKS = 10;
    static final int LANDED_TICKS = 8;
    /** Bed defense: the first rusher after this, then one every this and up to this more, while fewer than the floor's are on it. */
    static final int FIRST_RUSH_TICKS = 60;
    static final int RUSH_EVERY_TICKS = 80;
    static final int RUSH_RANDOM_TICKS = 40;
    /** The level of the rushers that hit back (ComboAi.LEVELS: normal). */
    static final int RUSHER_LEVEL = 1;
    /** A rusher this close to a half of the bed (across, in blocks) breaks it, or what covers it. */
    static final double BED_REACH = 1.5;
    /** A rusher that moved less than this in a second, this long, gives up. */
    static final double STILL_DISTANCE = 0.5;
    static final int STUCK_TICKS = 100;
    /** Under the floor of its stage by this much, a RagoBot is off it (knocked off, or fallen). */
    static final int BOT_FALL = 4;
    /** The menu of the offers: the three offers in these slots, the climb and the next floor at the ends. */
    static final int[] OFFER_SLOTS = {2, 4, 6};
    static final int CLIMB_SLOT = 0;
    static final int NEXT_SLOT = 8;
    /** The items of the balcony: the one who chooses, the one who waits. */
    static final String CHOOSE = ChatColor.GOLD + "Choose a boon" + ChatColor.GRAY + " (right click)";
    static final String OFFERS = ChatColor.YELLOW + "The offers" + ChatColor.GRAY + " (right click)";
    private static final BlockFace[] COVER = {BlockFace.UP, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};
    /** The dust of a block of the technique still to place, as in Block Pattern Practice. */
    private static final double[][] CORNERS = {
        {0.5, 0.5, 0.5}, {0.1, 0.1, 0.1}, {0.9, 0.1, 0.1}, {0.1, 0.1, 0.9}, {0.9, 0.1, 0.9},
        {0.1, 0.9, 0.1}, {0.9, 0.9, 0.1}, {0.1, 0.9, 0.9}, {0.9, 0.9, 0.9},
    };

    /** Where the climb is: a floor being played, the choice on the next balcony, or over. */
    enum State { FLOOR, CHOOSING, OVER }

    /** The cracks a RagoBot puts on the block it breaks. */
    private static final class Cracks {
        Block block;
        int ticks;
        int id = BlockCracks.newId();
    }

    /** A RagoBot rushing a bed: its way along a bridge, its clicks when it hits back. */
    private static final class Rusher {
        final Zombie bot;
        final PatternBot brain;
        final ComboAi ai;
        final Cracks cracks = new Cracks();
        double lastX;
        double lastZ;
        int still;

        Rusher(Zombie bot, PatternBot brain, ComboAi ai) {
            this.bot = bot;
            this.brain = brain;
            this.ai = ai;
        }
    }

    /** A climber: their lane of the floor, the blocks they placed, where their drill is. */
    private static final class Climber {
        final UUID id;
        AscentTower.Lane lane;
        final List<Block> placed = new ArrayList<>();
        /** Ticks of this try. */
        int ticks;
        // clutch drop
        int saves;
        int hitsLeft;
        int nextHit;
        int lastHit;
        int groundTicks;
        int placedSinceHit;
        double[] way;
        // extend run: the blocks placed in each gap
        int[] used = new int[0];
        // sumo, Block Method: RagoBot
        Zombie bot;
        ComboAi ai;
        PatternBot brain;
        boolean built;
        boolean told;
        int inReach;
        double clicks;
        final Cracks cracks = new Cracks();
        // bed defense
        final List<Rusher> rushers = new ArrayList<>();
        int nextRush;
        int knocked;
        /** Pearls thrown in the climb (Ender Pearl: one each, kept until thrown). */
        int pearlsThrown;

        Climber(UUID id) {
            this.id = id;
        }
    }

    private final Settings settings;
    private final boolean duo;
    private final AscentRun.Plan plan;
    private final Random random = new Random();
    private final Map<UUID, Climber> climbers = new LinkedHashMap<>();
    private final List<AscentRun.Boon> picks = new ArrayList<>();
    private final Set<UUID> cleared = new HashSet<>();
    private final Map<UUID, Long> lastFireball = new HashMap<>();
    private State state = State.FLOOR;
    /** The floor being played (1 to 10); while choosing, the one just cleared. */
    private int floor = 1;
    private AscentTower.Stage stage;
    private int lives;
    private int safetyNets;
    private int secondsLeft;
    private int chooseLeft;
    private UUID chooser;
    private long floorPoints;
    private int floorsCleared;
    private long climbStart;
    private long summitMs = -1;
    private boolean submitted;
    /** The RagoBot whose click goes through now, and whether it landed (see damage). */
    private Entity hitting;
    private boolean botLanded;

    Ascent(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Settings settings) {
        super(host, mode, arena, teams);
        this.settings = settings;
        this.duo = AscentRun.DUO.equals(mode.id());
        Integer practice = null;
        for (UUID id : sides.get(0)) {
            climbers.put(id, new Climber(id));
            if (practice == null) {
                practice = PRACTICE_SEEDS.get(id);
            }
        }
        LocalDate today = LocalDate.now(DailyChallenge.PARIS);
        this.plan = practice == null ? AscentRun.daily(today) : AscentRun.plan(practice, null);
        this.lives = settings.lives;
    }

    private AscentRun.Floor current() {
        return plan.floor(Math.max(1, Math.min(floor, AscentRun.FLOORS)));
    }

    // --- The tower ------------------------------------------------------------------------------

    @Override
    void build() {
        for (AscentTower.Piece piece : AscentTower.spire()) {
            arena.build(piece.x, piece.y + 1, piece.z, piece.type, piece.data);
        }
    }

    /** A block of the tower (y: the height of AscentTower, the zone's floor under its 0). */
    private Block blockAt(int x, int y, int z) {
        return arena.block(x, y + 1, z);
    }

    /** A place of AscentTower (x, y, z, yaw, pitch) in the world. */
    private Location at(double[] place) {
        Location location = arena.at(place[0], place[1] + 1, place[2], (float) place[3]);
        location.setPitch((float) place[4]);
        return location;
    }

    /** Where a block is in the tower: x, y, z. */
    private int[] towerOf(Block block) {
        return new int[] {block.getX() - arena.centreX(), block.getY() - arena.floorY() - 1, block.getZ() - arena.centreZ()};
    }

    /** Where a point is in the tower: x, y, z. */
    private double[] towerOf(Location location) {
        double[] offset = arena.offset(location);
        offset[1] -= 1;
        return offset;
    }

    /** True inside this box (x1, y1, z1, x2, y2, z2). */
    static boolean inBox(int[] box, int x, int y, int z) {
        return box != null && x >= box[0] && x <= box[3] && y >= box[1] && y <= box[4] && z >= box[2] && z <= box[5];
    }

    /** The gap of an extend run at this x (its index in the lane's limits), or -1. */
    static int gapOf(AscentTower.Lane lane, int x) {
        for (int i = 0; i < lane.limits.size(); i++) {
            int[] limit = lane.limits.get(i);
            if (x >= limit[0] && x <= limit[1]) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The way of a rusher as a technique of Block Method, for {@link PatternBot}: its path in the
     * player's frame of the techniques, so that its way in the tower is the route itself (PatternBot
     * turns x into -x and adds half a block).
     */
    static BlockPatterns.Technique rushWay(double[][] route) {
        double[][] path = new double[route.length][];
        for (int i = 0; i < route.length; i++) {
            path[i] = new double[] {0.5 - route[i][0], route[i][1] - 0.5};
        }
        return new BlockPatterns.Technique("rush", "Rush", "", new int[0][], new int[0][], path, 0, true, 1);
    }

    // --- What the mode says ---------------------------------------------------------------------

    @Override
    void intro(Player player) {
        player.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "Ascent" + ChatColor.GRAY + ": climb the " + AscentTower.NAME
                + ", " + AscentRun.FLOORS + " floors of Practice, " + ChatColor.RED + lives + " lives" + ChatColor.GRAY
                + (duo ? " for the two of you." : "."));
        player.sendMessage(ChatColor.GRAY + "Between two floors, pick a blessing, or a curse for a bigger score.");
        if (plan.ranked()) {
            player.sendMessage(ChatColor.GRAY + "Today's tower " + ChatColor.WHITE + AscentRun.code(plan.seed) + ChatColor.GRAY
                    + ": the same for everyone, on today's board (/ascent top).");
        } else {
            player.sendMessage(ChatColor.YELLOW + "Practice seed " + AscentRun.code(plan.seed) + ChatColor.GRAY
                    + ": off the boards. /ascent seed daily for today's tower.");
        }
    }

    @Override
    Location spawnOf(UUID player) {
        Climber c = climbers.get(player);
        List<Player> online = online();
        int n = Math.max(1, online.size());
        int index = 0;
        for (int i = 0; i < online.size(); i++) {
            if (online.get(i).getUniqueId().equals(player)) {
                index = i;
            }
        }
        if (state == State.FLOOR && c != null && c.lane != null) {
            return at(c.lane.start);
        }
        if (state == State.CHOOSING) {
            return at(AscentTower.landing(floor + 1, index, n));
        }
        if (state == State.OVER && summitMs >= 0) {
            return at(AscentTower.summit(index));
        }
        return at(AscentTower.landing(Math.min(floor, AscentRun.FLOORS), index, n));
    }

    @Override
    int countdownSeconds() {
        // no "Fight!": each floor has its own title
        return 0;
    }

    @Override
    int roundCountdown() {
        return FLOOR_COUNTDOWN;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    double fallY() {
        if (state == State.FLOOR && stage != null) {
            return arena.floorY() + 1 + stage.fall;
        }
        int h = state == State.OVER && summitMs >= 0 ? AscentTower.crownY()
                : AscentTower.height(Math.min(state == State.CHOOSING ? floor + 1 : floor, AscentRun.FLOORS));
        return arena.floorY() + 1 + h - 10;
    }

    /** Those who watch stay around the tower, from under its island to over its crown. */
    @Override
    public boolean holds(Location location) {
        return arena.near(location, PracticeGames.SPECTATOR_RANGE) && location.getY() >= arena.floorY() - 20
                && location.getY() <= arena.floorY() + AscentTower.crownY() + 40;
    }

    /** North of the floor being played and above it, looking south over its stages (both lanes of a duo). */
    @Override
    Location viewPoint() {
        int h = AscentTower.height(Math.min(state == State.CHOOSING ? floor + 1 : floor, AscentRun.FLOORS));
        double[] view = AscentTower.view(h);
        Location at = arena.at(view[0], view[1] + 1, view[2], (float) view[3]);
        at.setPitch((float) view[4]);
        return at;
    }

    @Override
    List<String> sidebar(UUID viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.AQUA + "" + ChatColor.BOLD + "Ascent" + (duo ? ChatColor.GRAY + " (duo)" : ""));
        lines.add("");
        AscentRun.Floor f = current();
        if (state == State.CHOOSING) {
            AscentRun.Floor next = plan.floor(floor + 1);
            lines.add(ChatColor.WHITE + "Next: " + ChatColor.GOLD + next.number + ChatColor.GRAY + "/" + AscentRun.FLOORS + " "
                    + ChatColor.YELLOW + next.kind.label);
            lines.add(ChatColor.WHITE + "Choose: " + ChatColor.GREEN + clock(chooseLeft));
        } else {
            lines.add(ChatColor.WHITE + "Floor: " + ChatColor.GOLD + f.number + ChatColor.GRAY + "/" + AscentRun.FLOORS + " "
                    + ChatColor.YELLOW + f.kind.label);
            if (state == State.FLOOR) {
                lines.add(ChatColor.WHITE + (f.survival() ? "Hold: " : "Time: ") + ChatColor.GREEN + clock(secondsLeft));
            }
        }
        lines.add(ChatColor.WHITE + "Lives: " + ChatColor.RED + lives + " ❤"
                + (safetyNets > 0 ? ChatColor.AQUA + " +" + safetyNets + " net" : ""));
        lines.add("");
        lines.add(ChatColor.WHITE + "Points: " + ChatColor.GOLD + AscentRun.points(floorPoints) + ChatColor.GRAY + " "
                + AscentRun.multiplierText(AscentRun.multiplier(picks)));
        lines.add(ChatColor.WHITE + "Seed: " + (plan.ranked() ? ChatColor.GREEN : ChatColor.YELLOW) + AscentRun.code(plan.seed)
                + ChatColor.GRAY + (plan.ranked() ? " (today)" : " (practice)"));
        return lines;
    }

    // --- A floor --------------------------------------------------------------------------------

    /** The stage of the floor is set, a lane for each climber, the clock full. */
    @Override
    void roundReset() {
        state = State.FLOOR;
        removeAllBots();
        cleared.clear();
        List<Player> online = online();
        AscentRun.Floor f = current();
        stage = AscentTower.stage(f, Math.max(1, online.size()));
        for (AscentTower.Piece piece : stage.marks) {
            arena.mark(piece.x, piece.y + 1, piece.z, piece.type, piece.data);
        }
        for (AscentTower.Piece piece : stage.puts) {
            arena.put(piece.x, piece.y + 1, piece.z, piece.type, piece.data);
        }
        for (Climber c : climbers.values()) {
            c.lane = null;
            c.knocked = 0;
        }
        for (int i = 0; i < online.size() && i < stage.lanes.size(); i++) {
            Climber c = climbers.get(online.get(i).getUniqueId());
            if (c != null) {
                c.lane = stage.lanes.get(i);
                reset(c);
            }
        }
        secondsLeft = AscentRun.seconds(f, picks);
    }

    /** The climber's try from the start: their blocks forgotten, their drill as new. */
    private void reset(Climber c) {
        c.placed.clear();
        c.ticks = 0;
        c.saves = 0;
        c.hitsLeft = 0;
        c.nextHit = 0;
        c.lastHit = 0;
        c.groundTicks = 0;
        c.placedSinceHit = 0;
        c.way = null;
        c.used = new int[c.lane == null ? 0 : c.lane.limits.size()];
        c.built = false;
        c.told = false;
        c.inReach = 0;
        c.clicks = 0;
        c.nextRush = FIRST_RUSH_TICKS;
    }

    @Override
    void onFight() {
        if (climbStart == 0) {
            climbStart = System.currentTimeMillis();
        }
        AscentRun.Floor f = current();
        title(ChatColor.GOLD + "" + ChatColor.BOLD + "Floor " + f.number, ChatColor.YELLOW + f.kind.label + ChatColor.GRAY + " - "
                + f.detail());
        broadcast(ChatColor.GOLD + f.title() + ChatColor.GRAY + " (" + f.detail() + "): " + f.kind.help, Sound.NOTE_PLING);
        for (Climber c : climbers.values()) {
            if (c.lane != null) {
                startTry(c, f);
            }
        }
    }

    /** The drill of the floor starts for this climber: the hits, RagoBot, the rushers. */
    private void startTry(Climber c, AscentRun.Floor f) {
        Player player = Bukkit.getPlayer(c.id);
        if (player == null || c.lane == null) {
            return;
        }
        int h = stage.height;
        switch (f.kind) {
            case CLUTCH:
                startClutch(c, f);
                break;
            case DUEL: {
                ComboAi.Level level = ComboAi.LEVELS[AscentRun.level(f, picks)];
                c.ai = new ComboAi(level, random);
                c.bot = spawnBot(arena.at(c.lane.botStart[0], h + 1, c.lane.botStart[1], 90f), "RagoBot " + level.label,
                        Color.RED, player);
                break;
            }
            case BLOCK_METHOD: {
                c.brain = new PatternBot(technique(f));
                double[] start = c.brain.start();
                int[] o = c.lane.frame;
                c.bot = spawnBot(arena.at(o[0] + start[0], o[1] + 1, o[2] + start[1], 180f), "RagoBot", Color.AQUA, player);
                player.sendMessage(ChatColor.AQUA + technique(f).name + ChatColor.GRAY + ": " + technique(f).help);
                break;
            }
            case BED_DEFENSE:
                c.nextRush = c.ticks + FIRST_RUSH_TICKS;
                break;
            default:
                break;
        }
    }

    private static BlockPatterns.Technique technique(AscentRun.Floor f) {
        return BlockPatterns.TECHNIQUES[Math.min(f.technique, BlockPatterns.TECHNIQUES.length - 1)];
    }

    /**
     * A RagoBot of the climb, as those of the trainings: the game moves it (SLOW 255 stops its own
     * walk), RagoBot's head (Block Pattern Practice's skin), looking at its climber.
     */
    private Zombie spawnBot(Location at, String name, Color colour, Player target) {
        Zombie bot = Bots.spawn(this, at, name, colour, 0);
        bot.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, Integer.MAX_VALUE, 255, false, false), true);
        ItemStack head = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwner(BlockPatternPractice.SKIN);
        head.setItemMeta(meta);
        bot.getEquipment().setHelmet(head);
        Bots.chase(bot, target);
        return bot;
    }

    @Override
    void tick() {
        if (state != State.FLOOR || stage == null) {
            return;
        }
        AscentRun.Floor f = current();
        for (Climber c : new ArrayList<>(climbers.values())) {
            if (c.lane == null || cleared.contains(c.id)) {
                continue;
            }
            Player player = Bukkit.getPlayer(c.id);
            if (player == null || host.gameOf(c.id) != this) {
                continue;
            }
            c.ticks++;
            switch (f.kind) {
                case CLUTCH:
                    clutchTick(c, player, f);
                    break;
                case DUEL:
                    duelTick(c, player);
                    break;
                case BLOCK_METHOD:
                    methodTick(c, player, f);
                    break;
                case BED_DEFENSE:
                    defenseTick(c, player, f);
                    break;
                default:
                    break;
            }
            if (state != State.FLOOR) {
                return;
            }
        }
    }

    @Override
    void onSecond() {
        if (state == State.FLOOR) {
            secondsLeft--;
            if (secondsLeft > 0 && secondsLeft <= 5) {
                for (Player player : online()) {
                    sound(player, Sound.NOTE_STICKS, 1f);
                }
            }
            if (secondsLeft <= 0) {
                if (current().survival()) {
                    for (Climber c : climbers.values()) {
                        if (c.lane != null) {
                            cleared.add(c.id);
                        }
                    }
                    removeAllBots();
                    floorDone();
                } else {
                    timeOut();
                }
            }
        } else if (state == State.CHOOSING) {
            chooseLeft--;
            Player chooserNow = chooser == null ? null : Bukkit.getPlayer(chooser);
            if (chooseLeft > 0 && chooseLeft <= 5 && chooserNow != null) {
                sound(chooserNow, Sound.NOTE_STICKS, 1f);
            }
            if (chooseLeft <= 0) {
                choose(null, plan.offersAfter(floor).get(0));
            }
        }
    }

    /** A climber on the gold pad of their stage, on their feet: cleared. */
    @Override
    void moved(Player player, Location from, Location to) {
        if (state != State.FLOOR) {
            return;
        }
        Climber c = climbers.get(player.getUniqueId());
        if (c == null || c.lane == null || c.lane.goal == null || cleared.contains(c.id)) {
            return;
        }
        double[] t = towerOf(to);
        if (inBox(c.lane.goal, (int) Math.floor(t[0]), (int) Math.floor(t[1] + 0.001), (int) Math.floor(t[2])) && onGround(player)) {
            clear(c, player, "On the gold pad!");
        }
    }

    @Override
    void fell(Player player) {
        Climber c = climbers.get(player.getUniqueId());
        if (state == State.FLOOR && c != null && c.lane != null && !cleared.contains(c.id)) {
            fail(c, "You fell.");
            return;
        }
        super.fell(player);
    }

    /** The climber did their floor. */
    private void clear(Climber c, Player player, String why) {
        if (state != State.FLOOR || cleared.contains(c.id)) {
            return;
        }
        cleared.add(c.id);
        removeBots(c);
        succeeded(c.id);
        title(player, ChatColor.GREEN + "" + ChatColor.BOLD + "Cleared!", ChatColor.GRAY + why);
        sound(player, Sound.LEVEL_UP, 1.2f);
        if (!allCleared()) {
            player.sendMessage(ChatColor.GREEN + "Cleared! " + ChatColor.GRAY + "Waiting for your partner...");
        }
        checkFloorDone();
    }

    private boolean allCleared() {
        boolean any = false;
        for (Player player : online()) {
            Climber c = climbers.get(player.getUniqueId());
            if (c != null && c.lane != null) {
                any = true;
                if (!cleared.contains(c.id)) {
                    return false;
                }
            }
        }
        return any;
    }

    /** Once every climber did the floor, a tick later (out of the event that did it): the floor is done. */
    private void checkFloorDone() {
        if (state == State.FLOOR && allCleared()) {
            later(1L, () -> {
                if (state == State.FLOOR && allCleared()) {
                    floorDone();
                }
            });
        }
    }

    /** A try of a climber failed: a life of the climb, then the floor again for them. */
    private void fail(Climber c, String why) {
        if (state != State.FLOOR) {
            return;
        }
        tried(c.id);
        Player player = Bukkit.getPlayer(c.id);
        broadcast(ChatColor.RED + why + (duo ? ChatColor.GRAY + " (" + nameOf(c.id) + ")" : ""), null);
        if (player != null) {
            sound(player, Sound.HURT_FLESH, 0.8f);
        }
        if (!loseLife()) {
            return;
        }
        if (player != null && host.gameOf(c.id) == this) {
            retry(c, player);
        }
        if (!current().survival()) {
            secondsLeft = AscentRun.seconds(current(), picks);
        }
    }

    /** The clock of a timed floor ran out: a life, then the floor again for those who did not do it. */
    private void timeOut() {
        broadcast(ChatColor.RED + "Time's up!", null);
        for (Climber c : climbers.values()) {
            if (c.lane != null && !cleared.contains(c.id)) {
                tried(c.id);
            }
        }
        if (!loseLife()) {
            return;
        }
        for (Climber c : new ArrayList<>(climbers.values())) {
            Player player = Bukkit.getPlayer(c.id);
            if (c.lane != null && !cleared.contains(c.id) && player != null && host.gameOf(c.id) == this) {
                retry(c, player);
            }
        }
        secondsLeft = AscentRun.seconds(current(), picks);
    }

    /** A life of the climb goes (a Safety Net first): false when none is left, the climb over. */
    private boolean loseLife() {
        if (safetyNets > 0) {
            safetyNets--;
            broadcast(ChatColor.AQUA + "Safety Net! " + ChatColor.GRAY + "No life lost.", Sound.ANVIL_LAND);
            return true;
        }
        lives--;
        if (lives <= 0) {
            endClimb();
            return false;
        }
        broadcast(ChatColor.RED + "-1 life. " + ChatColor.GRAY + lives + (lives == 1 ? " life" : " lives") + " left.", Sound.ITEM_BREAK);
        title(ChatColor.RED + "" + ChatColor.BOLD + "-1 life", ChatColor.GRAY + "" + lives + " left");
        return true;
    }

    /** The floor again for this climber, from its start. */
    private void retry(Climber c, Player player) {
        removeBots(c);
        undo(c);
        for (AscentTower.Piece piece : c.lane.puts) {
            arena.put(piece.x, piece.y + 1, piece.z, piece.type, piece.data);
        }
        reset(c);
        player.teleport(at(c.lane.start));
        player.setFallDistance(0f);
        heal(player);
        giveKit(player);
        effects(player);
        startTry(c, current());
    }

    /** The same try again, no life lost (RagoBot fell on its own). */
    private void freeRetry(Climber c, Player player, String why) {
        player.sendMessage(ChatColor.YELLOW + why);
        retry(c, player);
    }

    /** The blocks the climber placed go. */
    private void undo(Climber c) {
        for (Block block : c.placed) {
            if (arena.isPlaced(block)) {
                arena.restore(block);
            }
        }
        c.placed.clear();
    }

    // --- Clutch drop ----------------------------------------------------------------------------

    private void startClutch(Climber c, AscentRun.Floor f) {
        c.hitsLeft = f.hits;
        c.nextHit = ClutchTraining.FIRST_HIT_TICKS + random.nextInt(ClutchTraining.FIRST_HIT_RANDOM);
        c.groundTicks = 0;
        c.placedSinceHit = 0;
        c.lastHit = c.ticks;
        double turn = f.turns.length == 0 ? 0 : f.turns[c.saves % f.turns.length];
        // straight off the edge, backwards from where the climber looks at the start (the clutch training's way)
        c.way = ClutchTraining.thrownWay(c.lane.start[3], turn);
    }

    private void clutchTick(Climber c, Player player, AscentRun.Floor f) {
        if (c.hitsLeft > 0) {
            if (--c.nextHit <= 0) {
                clutchHit(c, player, f);
                c.hitsLeft--;
                c.lastHit = c.ticks;
                c.nextHit = HIT_EVERY_TICKS;
            }
            return;
        }
        if (c.ticks - c.lastHit < LANDED_TICKS) {
            return;
        }
        c.groundTicks = onGround(player) ? c.groundTicks + 1 : 0;
        if (c.groundTicks < ClutchTraining.SAVED_TICKS) {
            return;
        }
        if (c.placedSinceHit == 0) {
            player.sendMessage(ChatColor.GRAY + "No clutch needed: next hit.");
            nextClutch(c, player, f);
            return;
        }
        c.saves++;
        if (c.saves >= f.clutches) {
            clear(c, player, c.saves + " clutches");
            return;
        }
        player.sendMessage(ChatColor.GREEN + "Clutch! " + ChatColor.GRAY + c.saves + "/" + f.clutches);
        sound(player, Sound.ORB_PICKUP, 1.2f);
        nextClutch(c, player, f);
    }

    /** The next clutch: back on the ledge, the blocks gone, the wool full again. */
    private void nextClutch(Climber c, Player player, AscentRun.Floor f) {
        undo(c);
        player.teleport(at(c.lane.start));
        player.setFallDistance(0f);
        player.setVelocity(new Vector(0, 0, 0));
        giveKit(player);
        startClutch(c, f);
    }

    /** A hit of the clutch training: its throw (ClutchTraining.throwOf), at the knockback of the floor. */
    private void clutchHit(Climber c, Player player, AscentRun.Floor f) {
        double[] thrown = ClutchTraining.throwOf(AscentRun.knockback(f, picks), f.stick);
        player.setVelocity(new Vector(c.way[0] * thrown[0], thrown[1], c.way[1] * thrown[0]));
        player.playEffect(EntityEffect.HURT);
        sound(player, Sound.HURT_FLESH, 1f);
        c.placedSinceHit = 0;
    }

    // --- RagoBot sumo ---------------------------------------------------------------------------

    private void duelTick(Climber c, Player player) {
        Zombie bot = c.bot;
        if (bot == null || c.ai == null) {
            return;
        }
        if (c.ticks % 20 == 0) {
            Bots.chase(bot, player);
        }
        Location at = bot.getLocation();
        if (!bot.isValid() || towerOf(at)[1] < stage.height - BOT_FALL) {
            clear(c, player, "RagoBot is off the platform!");
            return;
        }
        Location target = player.getLocation();
        c.ai.see(target.getX(), target.getY(), target.getZ());
        Vector speed = bot.getVelocity();
        double[] next = c.ai.steer(at.getX(), at.getZ(), speed.getX(), speed.getY(), speed.getZ(), bot.isOnGround());
        bot.setVelocity(new Vector(next[0], next[1], next[2]));
        for (int click = c.ai.clicks(); click > 0; click--) {
            if (click(bot, c.ai, c.ai.sprinting(), player, at, target)) {
                break;
            }
        }
    }

    /**
     * One click of a RagoBot, as the combo bot's: no damage, the knockback of a 1.8 hit
     * (ComboAi.knockback, measured), set after it. True if it landed.
     */
    private boolean click(Zombie bot, ComboAi ai, boolean sprint, Player player, Location at, Location target) {
        double reach = ComboAi.reach(at.getX(), at.getY() + ComboAi.EYES, at.getZ(), target.getX(), target.getY(), target.getZ());
        if (player.getNoDamageTicks() > player.getMaximumNoDamageTicks() / 2 || !ai.lands(reach)) {
            return false;
        }
        Vector before = player.getVelocity();
        botLanded = false;
        hitting = bot;
        try {
            player.damage(0.0, bot);
        } finally {
            hitting = null;
        }
        if (!botLanded) {
            return false;
        }
        double wx = target.getX() - at.getX();
        double wz = target.getZ() - at.getZ();
        double[] push = ComboAi.knockback(before.getX(), before.getY(), before.getZ(), at.getX(), at.getZ(), target.getX(),
                target.getZ(), sprint, wx, wz);
        player.setVelocity(new Vector(push[0], push[1], push[2]));
        if (sprint) {
            Vector own = bot.getVelocity();
            bot.setVelocity(new Vector(own.getX() * ComboAi.HIT_SLOWDOWN, own.getY(), own.getZ() * ComboAi.HIT_SLOWDOWN));
        }
        ai.hitLanded();
        return true;
    }

    // --- Block Method ---------------------------------------------------------------------------

    private void methodTick(Climber c, Player player, AscentRun.Floor f) {
        BlockPatterns.Technique technique = technique(f);
        final int[] o = c.lane.frame;
        if (c.ticks % 4 == 0) {
            dust(technique, o);
        }
        if (!c.built && complete(technique, o)) {
            c.built = true;
            player.sendMessage(ChatColor.GREEN + "Pattern built! " + ChatColor.GRAY + "Now hit RagoBot first.");
            sound(player, Sound.ORB_PICKUP, 1.4f);
        }
        if (c.bot == null || c.brain == null) {
            return;
        }
        if (c.ticks % 20 == 0) {
            Bots.chase(c.bot, player);
        }
        Location at = c.bot.getLocation();
        double[] b = towerOf(at);
        if (!c.bot.isValid() || b[1] < stage.height - BOT_FALL) {
            if (c.built) {
                clear(c, player, "RagoBot fell: " + technique.name + " done.");
            } else {
                freeRetry(c, player, "RagoBot fell before your pattern was built: again, no life lost.");
            }
            return;
        }
        if (c.ticks < technique.wait) {
            return;
        }
        double[] me = towerOf(player.getLocation());
        Vector speed = c.bot.getVelocity();
        double[] next = c.brain.steer(b[0] - o[0], b[1] - o[1], b[2] - o[2], speed.getX(), speed.getY(), speed.getZ(),
                c.bot.isOnGround(), me[0] - o[0], me[2] - o[2], (x, y, z) -> blockAt(o[0] + x, o[1] + y, o[2] + z).getType().isSolid());
        c.bot.setVelocity(new Vector(next[0], next[1], next[2]));
        int[] wanted = c.brain.breaking();
        Block block = wanted == null ? null : blockAt(o[0] + wanted[0], o[1] + wanted[1], o[2] + wanted[2]);
        if (block == null || !arena.isPlaced(block)) {
            stopCracks(c.cracks);
        } else if (crack(c.cracks, block)) {
            breakBlock(c.cracks, block);
            c.brain.broke();
        }
        if (methodHit(c, player, at)) {
            fail(c, "RagoBot hit you first.");
        }
    }

    /** RagoBot's clicks in Block Pattern Practice: after its reaction, once it sees the climber in its reach; a hit ends the try. */
    private boolean methodHit(Climber c, Player player, Location at) {
        Location target = player.getLocation();
        double reach = ComboAi.reach(at.getX(), at.getY() + ComboAi.EYES, at.getZ(), target.getX(), target.getY(), target.getZ());
        if (reach > BlockPatternPractice.REACH || !c.bot.hasLineOfSight(player)) {
            c.inReach = 0;
            return false;
        }
        if (++c.inReach <= BlockPatternPractice.REACTION_TICKS) {
            return false;
        }
        c.clicks += BlockPatternPractice.CPS / 20.0;
        while (c.clicks >= 1) {
            c.clicks--;
            if (random.nextDouble() < BlockPatternPractice.ACCURACY) {
                player.playEffect(EntityEffect.HURT);
                sound(player, Sound.HURT_FLESH, 1f);
                return true;
            }
        }
        return false;
    }

    /** True if every block of the technique is there, in this frame. */
    private boolean complete(BlockPatterns.Technique technique, int[] o) {
        for (int[] b : technique.blocks) {
            if (!blockAt(o[0] + PatternBot.arenaX(b[0]), o[1] + b[1], o[2] + b[2]).getType().isSolid()) {
                return false;
            }
        }
        return true;
    }

    /** Blue dust in each place of the technique still empty, as in Block Pattern Practice. */
    private void dust(BlockPatterns.Technique technique, int[] o) {
        World world = arena.world();
        for (int[] b : technique.blocks) {
            int x = o[0] + PatternBot.arenaX(b[0]);
            int y = o[1] + b[1];
            int z = o[2] + b[2];
            if (blockAt(x, y, z).getType().isSolid()) {
                continue;
            }
            for (double[] corner : CORNERS) {
                Location at = arena.at(x + corner[0], y + 1 + corner[1], z + corner[2]);
                // a count of 0: one dust exactly there, the offsets give its colour (light blue)
                world.spigot().playEffect(at, Effect.COLOURED_DUST, 0, 0, 0.001f, 0.8f, 1f, 1f, 0, 48);
            }
        }
    }

    // --- Bed defense ----------------------------------------------------------------------------

    private void defenseTick(Climber c, Player player, AscentRun.Floor f) {
        if (c.rushers.size() < f.rushers && c.ticks >= c.nextRush && !c.lane.rushes.isEmpty()) {
            spawnRusher(c, player);
            c.nextRush = c.ticks + RUSH_EVERY_TICKS + random.nextInt(RUSH_RANDOM_TICKS);
        }
        boolean hitsBack = AscentRun.hitsBack(f, picks);
        for (Rusher rusher : new ArrayList<>(c.rushers)) {
            if (rusherTick(c, player, rusher, hitsBack)) {
                return;
            }
        }
    }

    private void spawnRusher(Climber c, Player player) {
        double[][] route = c.lane.rushes.get(random.nextInt(c.lane.rushes.size()));
        PatternBot brain = new PatternBot(rushWay(route));
        double[] start = brain.start();
        Zombie bot = spawnBot(arena.at(start[0], stage.height + 1, start[1], 90f), "RagoBot", Color.RED, player);
        Rusher rusher = new Rusher(bot, brain, new ComboAi(ComboAi.LEVELS[RUSHER_LEVEL], random));
        rusher.lastX = start[0];
        rusher.lastZ = start[1];
        c.rushers.add(rusher);
        sound(player, Sound.NOTE_BASS, 0.6f);
    }

    /** A tick of a rusher: its way to the bed, what it breaks, its hits. True if it broke the bed (the try failed). */
    @SuppressWarnings("deprecation") // Material#getId: the id of the bed for its sound
    private boolean rusherTick(Climber c, Player player, Rusher rusher, boolean hitsBack) {
        final int h = stage.height;
        Zombie bot = rusher.bot;
        Location at = bot.getLocation();
        double[] b = towerOf(at);
        if (!bot.isValid() || b[1] < h - BOT_FALL) {
            boolean knocked = b[1] < h - BOT_FALL;
            removeRusher(c, rusher);
            if (knocked) {
                c.knocked++;
                player.sendMessage(ChatColor.GREEN + "RagoBot knocked off! " + ChatColor.GRAY + "+" + AscentRun.KNOCK_POINTS);
                sound(player, Sound.ORB_PICKUP, 1.3f);
                c.nextRush = Math.max(c.nextRush, c.ticks + RUSH_EVERY_TICKS);
            }
            return false;
        }
        if (c.ticks % 20 == 0) {
            Bots.chase(bot, player);
            double moved = Math.hypot(b[0] - rusher.lastX, b[2] - rusher.lastZ);
            rusher.still = moved < STILL_DISTANCE && rusher.cracks.block == null ? rusher.still + 20 : 0;
            rusher.lastX = b[0];
            rusher.lastZ = b[2];
            if (rusher.still >= STUCK_TICKS) {
                removeRusher(c, rusher);
                return false;
            }
        }
        int[] bed = c.lane.bed;
        Vector speed = bot.getVelocity();
        double[] next = rusher.brain.steer(b[0], b[1] - h, b[2], speed.getX(), speed.getY(), speed.getZ(), bot.isOnGround(),
                bed[0] + 0.5, bed[2] + 0.5, (x, y, z) -> blockAt(x, h + y, z).getType().isSolid());
        bot.setVelocity(new Vector(next[0], next[1], next[2]));
        Block breaking = bedTarget(c, b);
        if (breaking == null) {
            int[] wanted = rusher.brain.breaking();
            breaking = wanted == null ? null : blockAt(wanted[0], h + wanted[1], wanted[2]);
            if (breaking != null && breaking.getType() == Material.BED_BLOCK) {
                // the bed only once it is at it
                breaking = null;
            }
        }
        if (breaking == null || !arena.isPlaced(breaking)) {
            stopCracks(rusher.cracks);
        } else if (crack(rusher.cracks, breaking)) {
            if (breaking.getType() == Material.BED_BLOCK) {
                stopCracks(rusher.cracks);
                breaking.getWorld().playEffect(breaking.getLocation(), Effect.STEP_SOUND, Material.BED_BLOCK.getId());
                sound(player, Sound.ENDERDRAGON_GROWL, 1f);
                fail(c, "RagoBot broke your bed!");
                return true;
            }
            breakBlock(rusher.cracks, breaking);
            rusher.brain.broke();
        }
        if (hitsBack && bot.hasLineOfSight(player)) {
            Location target = player.getLocation();
            for (int click = rusher.ai.clicks(); click > 0; click--) {
                if (click(bot, rusher.ai, rusher.brain.sprinting(), player, at, target)) {
                    break;
                }
            }
        }
        return false;
    }

    /**
     * What a rusher at this place breaks of the bed: a half of the bed it is at, open to the air;
     * covered, the block that covers it nearest to the rusher. Null when it is not at the bed.
     */
    private Block bedTarget(Climber c, double[] b) {
        int[] bed = c.lane.bed;
        Block foot = blockAt(bed[0], bed[1], bed[2]);
        Block head = blockAt(bed[0] + bed[3], bed[1], bed[2] + bed[4]);
        if (foot.getType() != Material.BED_BLOCK && head.getType() != Material.BED_BLOCK) {
            return null;
        }
        double toFoot = Math.hypot(b[0] - (bed[0] + 0.5), b[2] - (bed[2] + 0.5));
        double toHead = Math.hypot(b[0] - (bed[0] + bed[3] + 0.5), b[2] - (bed[2] + bed[4] + 0.5));
        if (Math.min(toFoot, toHead) > BED_REACH || Math.abs(b[1] - bed[1]) > 2) {
            return null;
        }
        Block near = toFoot <= toHead ? foot : head;
        Block far = near == foot ? head : foot;
        if (near.getType() == Material.BED_BLOCK && open(near)) {
            return near;
        }
        if (far.getType() == Material.BED_BLOCK && open(far)) {
            return far;
        }
        Block best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Block half : new Block[] {foot, head}) {
            for (BlockFace face : COVER) {
                Block cover = half.getRelative(face);
                if (cover.getType() == Material.BED_BLOCK || !arena.isPlaced(cover)) {
                    continue;
                }
                int[] t = towerOf(cover);
                double distance = Math.hypot(b[0] - (t[0] + 0.5), b[2] - (t[2] + 0.5)) + Math.abs(b[1] - t[1]);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = cover;
                }
            }
        }
        return best;
    }

    /** True if a half of the bed is open to the air, above or on a side. */
    private static boolean open(Block half) {
        for (BlockFace face : COVER) {
            Block next = half.getRelative(face);
            if (next.getType() != Material.BED_BLOCK && !next.getType().isSolid()) {
                return true;
            }
        }
        return false;
    }

    private void removeRusher(Climber c, Rusher rusher) {
        stopCracks(rusher.cracks);
        Bots.remove(this, rusher.bot);
        c.rushers.remove(rusher);
    }

    // --- RagoBot's breaking ---------------------------------------------------------------------

    /** One more tick of RagoBot's shears on this block (as a player's, BlockPatternPractice.BREAK_TICKS): true when it goes. */
    private boolean crack(Cracks cracks, Block block) {
        if (!block.equals(cracks.block)) {
            stopCracks(cracks);
            cracks.block = block;
        }
        cracks.ticks++;
        BlockCracks.show(online(), cracks.id, block, BlockCracks.stage(cracks.ticks, BlockPatternPractice.BREAK_TICKS),
                plugin.getLogger());
        return cracks.ticks >= BlockPatternPractice.BREAK_TICKS;
    }

    @SuppressWarnings("deprecation") // Block#getTypeId: the id of the block for its sound
    private void breakBlock(Cracks cracks, Block block) {
        stopCracks(cracks);
        block.getWorld().playEffect(block.getLocation(), Effect.STEP_SOUND, block.getTypeId());
        arena.restore(block);
    }

    private void stopCracks(Cracks cracks) {
        if (cracks.block != null) {
            BlockCracks.show(online(), cracks.id, cracks.block, -1, plugin.getLogger());
            cracks.id = BlockCracks.newId();
        }
        cracks.block = null;
        cracks.ticks = 0;
    }

    private void removeBots(Climber c) {
        stopCracks(c.cracks);
        if (c.bot != null) {
            Bots.remove(this, c.bot);
            c.bot = null;
        }
        c.ai = null;
        c.brain = null;
        for (Rusher rusher : new ArrayList<>(c.rushers)) {
            removeRusher(c, rusher);
        }
    }

    private void removeAllBots() {
        for (Climber c : climbers.values()) {
            removeBots(c);
        }
    }

    // --- Between two floors ---------------------------------------------------------------------

    /** Every climber did the floor: its points, then the choice on the next balcony, or the summit. */
    private void floorDone() {
        if (state != State.FLOOR) {
            return;
        }
        AscentRun.Floor f = current();
        int knocked = 0;
        for (Climber c : climbers.values()) {
            knocked += c.knocked;
        }
        int points = f.survival() ? AscentRun.defensePoints(knocked) : AscentRun.floorPoints(secondsLeft);
        floorPoints += points;
        floorsCleared = floor;
        broadcast(ChatColor.GREEN + "" + ChatColor.BOLD + "Floor " + floor + " cleared! " + ChatColor.GOLD + "+" + AscentRun.points(points)
                + ChatColor.GRAY + (f.survival() ? " (" + knocked + " knocked off)" : " (" + secondsLeft + " s left)"), Sound.LEVEL_UP);
        removeAllBots();
        if (floor >= AscentRun.FLOORS) {
            summit();
            return;
        }
        state = State.CHOOSING;
        chooseLeft = settings.chooseSeconds;
        arena.restore();
        stage = null;
        // the next floor's stage, to look at while choosing
        AscentTower.Stage next = AscentTower.stage(plan.floor(floor + 1), Math.max(1, online().size()));
        for (AscentTower.Piece piece : next.marks) {
            arena.mark(piece.x, piece.y + 1, piece.z, piece.type, piece.data);
        }
        for (AscentTower.Piece piece : next.puts) {
            arena.mark(piece.x, piece.y + 1, piece.z, piece.type, piece.data);
        }
        List<Player> online = online();
        chooser = online.isEmpty() ? null : online.get((floor - 1) % online.size()).getUniqueId();
        for (int i = 0; i < online.size(); i++) {
            Player player = online.get(i);
            player.teleport(at(AscentTower.landing(floor + 1, i, online.size())));
            player.setFallDistance(0f);
            heal(player);
            effects(player);
            giveChoiceItem(player);
        }
        tellOffers(null);
        later(5L, () -> {
            Player now = chooser == null ? null : Bukkit.getPlayer(chooser);
            if (state == State.CHOOSING && now != null) {
                openMenu(now);
            }
        });
    }

    /** The star of the one who chooses, the paper of the one who waits. */
    private void giveChoiceItem(Player player) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(null);
        boolean chooses = player.getUniqueId().equals(chooser);
        inventory.setItem(4, chooses ? named(Material.NETHER_STAR, 1, 0, CHOOSE, ChatColor.GRAY + "A blessing, or a curse for more points.")
                : named(Material.PAPER, 1, 0, OFFERS, ChatColor.GRAY + nameOf(chooser) + " chooses this time."));
        inventory.setHeldItemSlot(4);
        player.updateInventory();
    }

    /** The offers in the chat: to everyone (null), or to one. */
    private void tellOffers(Player to) {
        List<AscentRun.Boon> offers = plan.offersAfter(floor);
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.GOLD + "Before floor " + (floor + 1) + " (" + plan.floor(floor + 1).kind.label + ")" + ChatColor.GRAY
                + ", " + (chooser == null ? "" : nameOf(chooser) + " ") + "picks one:");
        for (AscentRun.Boon boon : offers) {
            lines.add(ChatColor.GRAY + " - " + (boon.curse ? ChatColor.RED : ChatColor.GREEN) + boon.label + ChatColor.GRAY + ": "
                    + boon.help + " " + ChatColor.DARK_GRAY + "(score " + (boon.multiplier > 0 ? "+" : "") + boon.multiplier + "%)");
        }
        for (Player player : to == null ? online() : java.util.Collections.singletonList(to)) {
            for (String line : lines) {
                player.sendMessage(line);
            }
        }
    }

    private void openMenu(Player player) {
        if (state != State.CHOOSING || !player.getUniqueId().equals(chooser)) {
            return;
        }
        ItemStack[] items = new ItemStack[9];
        List<AscentRun.Boon> offers = plan.offersAfter(floor);
        int multiplier = AscentRun.multiplier(picks);
        for (int i = 0; i < offers.size() && i < OFFER_SLOTS.length; i++) {
            AscentRun.Boon boon = offers.get(i);
            List<AscentRun.Boon> after = new ArrayList<>(picks);
            after.add(boon);
            items[OFFER_SLOTS[i]] = named(icon(boon), 1, 0, (boon.curse ? ChatColor.RED + "Curse: " : ChatColor.GREEN + "Blessing: ")
                    + boon.label, ChatColor.GRAY + boon.help, "", ChatColor.GRAY + "Score: " + ChatColor.WHITE
                    + AscentRun.multiplierText(multiplier) + ChatColor.GRAY + " -> " + (boon.curse ? ChatColor.GOLD : ChatColor.WHITE)
                    + AscentRun.multiplierText(AscentRun.multiplier(after)), "", ChatColor.YELLOW + "Click to pick it");
        }
        List<String> picked = new ArrayList<>();
        for (AscentRun.Boon boon : picks) {
            picked.add((boon.curse ? ChatColor.RED : ChatColor.GREEN) + boon.label);
        }
        items[CLIMB_SLOT] = named(Material.BEACON, 1, 0, ChatColor.AQUA + "Your climb",
                ChatColor.GRAY + "Lives: " + ChatColor.RED + lives + (safetyNets > 0 ? ChatColor.AQUA + " +" + safetyNets + " net" : ""),
                ChatColor.GRAY + "Points: " + ChatColor.GOLD + AscentRun.points(floorPoints) + ChatColor.GRAY + " "
                + AscentRun.multiplierText(multiplier),
                ChatColor.GRAY + "Picks: " + (picked.isEmpty() ? ChatColor.DARK_GRAY + "none" : String.join(ChatColor.GRAY + ", ", picked)));
        AscentRun.Floor next = plan.floor(floor + 1);
        items[NEXT_SLOT] = named(icon(next.kind), 1, 0, ChatColor.GOLD + next.title(), ChatColor.GRAY + next.detail(),
                ChatColor.GRAY + next.kind.help);
        player.openInventory(new GameMenu(this, ChatColor.DARK_AQUA + "Before floor " + next.number, items).getInventory());
    }

    @Override
    void menuClick(Player player, int slot) {
        if (state != State.CHOOSING || !player.getUniqueId().equals(chooser)) {
            return;
        }
        List<AscentRun.Boon> offers = plan.offersAfter(floor);
        for (int i = 0; i < OFFER_SLOTS.length && i < offers.size(); i++) {
            if (OFFER_SLOTS[i] == slot) {
                player.closeInventory();
                choose(player, offers.get(i));
                return;
            }
        }
    }

    /** The pick of the climb: its effect from now on, then the next floor. By: who picked it (null: the clock). */
    private void choose(Player by, AscentRun.Boon boon) {
        if (state != State.CHOOSING) {
            return;
        }
        picks.add(boon);
        lives = AscentRun.livesAfter(lives, boon);
        if (boon == AscentRun.Boon.SAFETY_NET) {
            safetyNets++;
        }
        broadcast((by == null ? ChatColor.GRAY + "Time's up: " : ChatColor.WHITE + by.getDisplayName() + ChatColor.GRAY + " picked ")
                + (boon.curse ? ChatColor.RED : ChatColor.GREEN) + boon.label + ChatColor.GRAY + " (" + boon.help + ") Score "
                + AscentRun.multiplierText(AscentRun.multiplier(picks)) + ".", boon.curse ? Sound.WITHER_SPAWN : Sound.ORB_PICKUP);
        for (Player player : online()) {
            player.closeInventory();
        }
        floor++;
        startRound();
    }

    @Override
    void interact(Player player, PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        if (item.getType() == Material.FIREBALL) {
            event.setCancelled(true);
            Climber c = climbers.get(player.getUniqueId());
            long now = System.currentTimeMillis();
            Long last = lastFireball.get(player.getUniqueId());
            if (state != State.FLOOR || c == null || cleared.contains(c.id) || (last != null && now - last < Fireballs.COOLDOWN_MS)) {
                return;
            }
            lastFireball.put(player.getUniqueId(), now);
            Fireballs.launch(player);
            return;
        }
        if (state == State.CHOOSING && isNamed(item, Material.NETHER_STAR, CHOOSE)) {
            event.setCancelled(true);
            openMenu(player);
        } else if (state == State.CHOOSING && isNamed(item, Material.PAPER, OFFERS)) {
            event.setCancelled(true);
            tellOffers(player);
        }
    }

    // --- The end --------------------------------------------------------------------------------

    /** The tenth floor done: the crown, the summit's points, the records. */
    private void summit() {
        state = State.OVER;
        summitMs = Math.max(1, System.currentTimeMillis() - climbStart);
        stage = null;
        arena.restore();
        List<Player> online = online();
        for (int i = 0; i < online.size(); i++) {
            Player player = online.get(i);
            player.teleport(at(AscentTower.summit(i)));
            player.setFallDistance(0f);
            heal(player);
            player.getInventory().clear();
            player.updateInventory();
            sound(player, Sound.FIREWORK_LAUNCH, 1f);
            sound(player, Sound.FIREWORK_TWINKLE, 1f);
        }
        title(ChatColor.GOLD + "" + ChatColor.BOLD + "SUMMIT!", ChatColor.YELLOW + "The " + AscentTower.NAME + " in " + time(summitMs) + " s");
        submit(true);
        later(SUMMIT_TICKS, () -> finish(-1, null));
    }

    /** No life left: the climb ends on this floor. */
    private void endClimb() {
        state = State.OVER;
        removeAllBots();
        title(ChatColor.RED + "" + ChatColor.BOLD + "Out of lives", ChatColor.GRAY + "Floor " + floor + " of " + AscentRun.FLOORS);
        // on the balcony of the floor, out of the way of the stage, while the score is told
        List<Player> online = online();
        for (int i = 0; i < online.size(); i++) {
            Player player = online.get(i);
            player.teleport(at(AscentTower.landing(Math.min(floor, AscentRun.FLOORS), i, online.size())));
            player.setFallDistance(0f);
            player.setVelocity(new Vector(0, 0, 0));
            player.getInventory().clear();
            player.updateInventory();
            sound(player, Sound.WITHER_DEATH, 1f);
        }
        submit(false);
        later(OVER_TICKS, () -> finish(-1, null));
    }

    /** The score of the climb, told, and on the boards for the tower of the day. */
    private void submit(boolean summit) {
        if (submitted) {
            return;
        }
        submitted = true;
        int multiplier = AscentRun.multiplier(picks);
        long score = AscentRun.score(floorPoints, summit, lives, multiplier);
        List<String> picked = new ArrayList<>();
        for (AscentRun.Boon boon : picks) {
            picked.add((boon.curse ? ChatColor.RED : ChatColor.GREEN) + boon.label);
        }
        List<Player> online = online();
        for (Player player : online) {
            player.sendMessage(ChatColor.DARK_GRAY + "------------------------------");
            player.sendMessage(summit ? ChatColor.GOLD + "" + ChatColor.BOLD + "Summit! " + ChatColor.GRAY + "in " + ChatColor.WHITE
                    + time(summitMs) + " s" + ChatColor.GRAY + ", " + lives + (lives == 1 ? " life" : " lives") + " left"
                    : ChatColor.RED + "" + ChatColor.BOLD + "The climb ends. " + ChatColor.GRAY + floorsCleared + "/" + AscentRun.FLOORS
                    + " floors cleared");
            player.sendMessage(ChatColor.GRAY + "Score: " + ChatColor.WHITE + AscentRun.points(floorPoints)
                    + (summit ? ChatColor.GRAY + " + summit " + ChatColor.WHITE + AscentRun.points(AscentRun.SUMMIT_POINTS
                    + (long) AscentRun.LIFE_POINTS * lives) : "") + ChatColor.GRAY + " " + AscentRun.multiplierText(multiplier)
                    + " = " + ChatColor.GOLD + ChatColor.BOLD + AscentRun.points(score));
            if (!picked.isEmpty()) {
                player.sendMessage(ChatColor.GRAY + "Picks: " + String.join(ChatColor.GRAY + ", ", picked));
            }
        }
        if (!plan.ranked()) {
            for (Player player : online) {
                player.sendMessage(ChatColor.YELLOW + "Practice seed " + AscentRun.code(plan.seed) + ChatColor.GRAY + ": off the boards.");
            }
            return;
        }
        if (score <= 0) {
            return;
        }
        Records records = host.records();
        RecordBook book = records.book();
        String daily = AscentRun.dailyBoard(plan.day, duo);
        for (Player player : online) {
            UUID id = player.getUniqueId();
            if (plugin.lobby().inOwnerToolGame(id)) {
                // the Owner had a test tool on (/owner): no record
                player.sendMessage(ChatColor.GRAY + "Not counted: an Owner tool is on.");
                continue;
            }
            RecordBook.Result best = records.submit(AscentRun.board(duo), id, player.getName(), score);
            RecordBook.Result today = records.submit(daily, id, player.getName(), score);
            if (summit) {
                RecordBook.Result fastest = records.submit(AscentRun.summitBoard(duo), id, player.getName(), summitMs);
                if (fastest.personalBest) {
                    player.sendMessage(ChatColor.GREEN + "Your fastest summit: " + ChatColor.WHITE + time(summitMs) + " s");
                }
            }
            int rank = book.rank(daily, id);
            player.sendMessage(ChatColor.GRAY + "Today's board: " + ChatColor.YELLOW + "#" + rank + ChatColor.GRAY + " of "
                    + book.count(daily) + (today.personalBest ? ChatColor.GREEN + " (your best today)" : ""));
            if (best.boardBest && best.previous != null) {
                player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Best score of all time!");
            } else if (best.personalBest) {
                player.sendMessage(ChatColor.GREEN + "Your best score of all time.");
            }
        }
    }

    /**
     * A climber leaves: in a duo whose partner stays, the partner climbs on alone (the choice is
     * theirs); the last one out ends the climb there, its score as when the lives run out.
     */
    @Override
    void leave(Player player, boolean toLobby) {
        UUID id = player.getUniqueId();
        boolean partnerStays = false;
        for (Player other : online()) {
            partnerStays |= !other.getUniqueId().equals(id);
        }
        if (phase != Phase.ENDED && partnerStays) {
            plugin.spectators().playerLeft(this, player);
            host.release(id);
            Climber c = climbers.get(id);
            if (c != null) {
                removeBots(c);
                c.lane = null;
            }
            cleared.remove(id);
            broadcast(ChatColor.GRAY + nameOf(id) + " left the climb: the tower is yours alone.", null);
            if (state == State.CHOOSING && id.equals(chooser)) {
                List<Player> online = online();
                chooser = online.isEmpty() ? null : online.get(0).getUniqueId();
                for (Player other : online) {
                    giveChoiceItem(other);
                    openMenu(other);
                }
            }
            if (state == State.FLOOR) {
                checkFloorDone();
            }
            if (toLobby) {
                plugin.lobby().sendToLobby(player);
            }
            return;
        }
        if (phase != Phase.ENDED && state != State.OVER) {
            state = State.OVER;
            removeAllBots();
            submit(false);
        }
        super.leave(player, toLobby);
    }

    @Override
    void ended() {
        removeAllBots();
    }

    // --- The rules of the floors ----------------------------------------------------------------

    @Override
    void giveKit(Player player) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(null);
        Climber c = climbers.get(player.getUniqueId());
        if (state == State.FLOOR && c != null && c.lane != null) {
            AscentRun.Floor f = current();
            List<ItemStack> items = new ArrayList<>();
            if (f.kind == AscentRun.Kind.BLOCK_METHOD || f.kind == AscentRun.Kind.BED_DEFENSE) {
                // Block Pattern Practice's sword: the hits only push
                items.add(new ItemStack(Material.STONE_SWORD));
            }
            if (picks.contains(AscentRun.Boon.KB_STICK) && (f.kind == AscentRun.Kind.DUEL || f.kind == AscentRun.Kind.BLOCK_METHOD
                    || f.kind == AscentRun.Kind.BED_DEFENSE)) {
                ItemStack stick = named(Material.STICK, 1, 0, ChatColor.YELLOW + "Knockback Stick");
                stick.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
                items.add(stick);
            }
            int wool = AscentRun.wool(f, picks);
            int colour = f.kind == AscentRun.Kind.BLOCK_METHOD ? Shapes.LIGHT_BLUE : Shapes.WHITE;
            while (wool > 0) {
                int stack = Math.min(64, wool);
                items.add(new ItemStack(Material.WOOL, stack, (short) colour));
                wool -= stack;
            }
            if (f.kind == AscentRun.Kind.BLOCK_IN) {
                // the kit of Block in practice
                ItemStack pickaxe = new ItemStack(Material.GOLD_PICKAXE);
                pickaxe.addUnsafeEnchantment(Enchantment.DIG_SPEED, 3);
                ItemStack axe = new ItemStack(Material.IRON_AXE);
                axe.addUnsafeEnchantment(Enchantment.DIG_SPEED, 2);
                items.add(pickaxe);
                items.add(axe);
                items.add(new ItemStack(Material.SHEARS));
            }
            if (f.kind == AscentRun.Kind.BLOCK_METHOD) {
                items.add(new ItemStack(Material.SHEARS));
            }
            if (f.kind == AscentRun.Kind.FIREBALL) {
                items.add(new ItemStack(Material.FIREBALL, fireballs(f)));
            }
            int pearls = AscentRun.count(picks, AscentRun.Boon.PEARL) - c.pearlsThrown;
            if (pearls > 0) {
                items.add(new ItemStack(Material.ENDER_PEARL, pearls));
            }
            for (int i = 0; i < items.size() && i < 9; i++) {
                inventory.setItem(i, items.get(i));
            }
            inventory.setHeldItemSlot(0);
        }
        player.updateInventory();
    }

    /** The fireballs of a fireball leap: three for each jump, two more. */
    static int fireballs(AscentRun.Floor f) {
        return 3 * f.gaps.length + 2;
    }

    @Override
    void effects(Player player) {
        if (picks.contains(AscentRun.Boon.SWIFT)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0, false, false), true);
        }
    }

    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        Climber c = climbers.get(player.getUniqueId());
        if (state != State.FLOOR || c == null || c.lane == null || c.lane.place == null || cleared.contains(c.id)) {
            return false;
        }
        AscentRun.Kind kind = current().kind;
        if (kind == AscentRun.Kind.DUEL || kind == AscentRun.Kind.FIREBALL) {
            return false;
        }
        int[] t = towerOf(block);
        if (!inBox(c.lane.place, t[0], t[1], t[2])) {
            return false;
        }
        if (kind == AscentRun.Kind.EXTEND) {
            int gap = gapOf(c.lane, t[0]);
            if (gap < 0) {
                player.sendMessage(ChatColor.RED + "Blocks go in the gaps only.");
                return false;
            }
            int most = c.lane.limits.get(gap)[2];
            if (c.used[gap] >= most) {
                player.sendMessage(ChatColor.RED + "" + most + " blocks at most on this jump.");
                return false;
            }
        }
        return true;
    }

    @Override
    void placed(Player player, Block block) {
        Climber c = climbers.get(player.getUniqueId());
        if (c == null || c.lane == null) {
            return;
        }
        c.placed.add(block);
        c.placedSinceHit++;
        if (current().kind == AscentRun.Kind.EXTEND) {
            int gap = gapOf(c.lane, towerOf(block)[0]);
            if (gap >= 0) {
                c.used[gap]++;
            }
        }
    }

    /** What was placed in the round, on the climber's own stage; never the bed they defend. */
    @Override
    boolean canBreak(Player player, Block block) {
        Climber c = climbers.get(player.getUniqueId());
        if (state != State.FLOOR || c == null || c.lane == null || cleared.contains(c.id) || !arena.isPlaced(block)) {
            return false;
        }
        int[] t = towerOf(block);
        if (c.lane.place != null && !inBox(c.lane.place, t[0], t[1], t[2])) {
            return false;
        }
        return !(current().kind == AscentRun.Kind.BED_DEFENSE && block.getType() == Material.BED_BLOCK);
    }

    @Override
    void broke(Player player, Block block) {
        Climber c = climbers.get(player.getUniqueId());
        if (state != State.FLOOR || c == null || c.lane == null) {
            return;
        }
        AscentRun.Kind kind = current().kind;
        if (kind == AscentRun.Kind.BLOCK_IN && block.getType() == Material.BED_BLOCK) {
            clear(c, player, "Bed broken!");
            return;
        }
        if (kind == AscentRun.Kind.EXTEND && c.placed.remove(block)) {
            int gap = gapOf(c.lane, towerOf(block)[0]);
            if (gap >= 0 && c.used[gap] > 0) {
                c.used[gap]--;
            }
        }
    }

    @Override
    void launched(Player player, Projectile projectile, ProjectileLaunchEvent event) {
        Climber c = climbers.get(player.getUniqueId());
        if (c != null && projectile instanceof EnderPearl) {
            c.pearlsThrown++;
        }
    }

    /** A pearl lands on the climber's own floor only. */
    @Override
    void pearled(Player player, PlayerTeleportEvent event) {
        Climber c = climbers.get(player.getUniqueId());
        if (state != State.FLOOR || c == null || c.lane == null || stage == null || cleared.contains(c.id)) {
            event.setCancelled(true);
            return;
        }
        double[] t = towerOf(event.getTo());
        if (t[0] < AscentTower.STAGE_X - 2 || Math.abs(t[2] - c.lane.z) > 10 || t[1] < stage.lowest - 2) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "A pearl lands on your own floor only.");
        }
    }

    /** The climber hits their own RagoBot: no damage, its knockback; the sumo's dodges, Block Method's win. */
    @Override
    void hitEntity(Player attacker, Entity target, EntityDamageEvent event) {
        Climber c = climbers.get(attacker.getUniqueId());
        if (state != State.FLOOR || c == null || c.lane == null || cleared.contains(c.id)) {
            event.setCancelled(true);
            return;
        }
        if (c.bot != null && c.bot.equals(target)) {
            event.setDamage(0.0);
            if (current().kind == AscentRun.Kind.DUEL && c.ai != null) {
                c.ai.wasHit(c.bot.isOnGround());
            } else if (current().kind == AscentRun.Kind.BLOCK_METHOD) {
                if (!c.built) {
                    if (!c.told) {
                        c.told = true;
                        attacker.sendMessage(ChatColor.YELLOW + "Build the pattern first, then hit RagoBot.");
                    }
                    return;
                }
                clear(c, attacker, technique(current()).name + " done!");
            }
            return;
        }
        for (Rusher rusher : c.rushers) {
            if (rusher.bot.equals(target)) {
                event.setDamage(0.0);
                rusher.ai.wasHit(rusher.bot.isOnGround());
                return;
            }
        }
        event.setCancelled(true);
    }

    /** Only the click of a RagoBot of the game goes through (no damage, its knockback set after it). */
    @Override
    boolean damage(Player victim, Player attacker, EntityDamageEvent event) {
        if (hitting == null || damager(event) != hitting) {
            return false;
        }
        noDamage(event);
        botLanded = true;
        return true;
    }

    @Override
    void entityHurt(Entity entity, EntityDamageEvent event) {
        event.setCancelled(true);
    }

    /** A RagoBot looks only at its own climber. */
    @Override
    boolean mayTarget(Entity bot, Entity target) {
        for (Climber c : climbers.values()) {
            boolean mine = bot.equals(c.bot);
            for (Rusher rusher : c.rushers) {
                mine |= bot.equals(rusher.bot);
            }
            if (mine) {
                return target.getUniqueId().equals(c.id);
            }
        }
        return false;
    }

    /** A fireball only pushes. */
    @Override
    void blasted(Player player, Player thrower, double damage) {
    }

    // --- Icons ----------------------------------------------------------------------------------

    static Material icon(AscentRun.Boon boon) {
        switch (boon) {
            case EXTRA_LIFE:
                return Material.GOLDEN_APPLE;
            case WOOL_CACHE:
                return Material.WOOL;
            case PEARL:
                return Material.ENDER_PEARL;
            case OVERTIME:
                return Material.WATCH;
            case SAFETY_NET:
                return Material.WEB;
            case SWIFT:
                return Material.SUGAR;
            case KB_STICK:
                return Material.STICK;
            case GLASS_CANNON:
                return Material.GLASS;
            case TIGHT_CLOCK:
                return Material.REDSTONE;
            case SCARCE_WOOL:
                return Material.SHEARS;
            case HEAVY_HITS:
                return Material.ANVIL;
            default:
                return Material.PAPER;
        }
    }

    static Material icon(AscentRun.Kind kind) {
        switch (kind) {
            case BRIDGE:
                return Material.SANDSTONE;
            case CLUTCH:
                return Material.LADDER;
            case EXTEND:
                return Material.QUARTZ_BLOCK;
            case BLOCK_IN:
                return Material.BED;
            case BLOCK_METHOD:
                return Material.SHEARS;
            case DUEL:
                return Material.SKULL_ITEM;
            case FIREBALL:
                return Material.FIREBALL;
            case BED_DEFENSE:
                return Material.ENDER_STONE;
            default:
                return Material.PAPER;
        }
    }
}
