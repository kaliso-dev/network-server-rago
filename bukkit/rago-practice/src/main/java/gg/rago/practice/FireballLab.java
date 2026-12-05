package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Fireball Lab (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »): fireball jumps and
 * TNT jumps at the real places of the Bed Wars maps, each scored on its distance and on where it
 * lands. Each jump on the next map of the loop ({@link MapLoopTraining}), one of the situations of
 * a real game found on its islands ({@link MapParts}): over the gap of a broken bridge, or from a
 * bridge up onto an island, a few blocks over it. A gold block marks where to land: on the far
 * side of the gap, one to three blocks past its edge, or on the island, one to three blocks in.
 *
 * <p>A jump that lands on the far side (or on top of the island) scores 50 points, and up to 50
 * more the nearer the gold block: 100 right on it, 50 three blocks away or more. A jump short of
 * it, a fall, a fireball or a TNT that did not push the player: none. A series is ten jumps, its
 * points the score of the level (two levels, Fireball jumps and TNT jumps, a record each). The
 * jumps use the fireballs and the TNT of the server as they are ({@link Fireballs}): no value of
 * their own.
 */
final class FireballLab extends MapLoopTraining {

    static final Variant FIREBALL = new Variant("fireball", "Fireball jumps", false, "points");
    static final Variant TNT = new Variant("tnt", "TNT jumps", false, "points");

    /** The kinds of the loop, in turn: over the gap of a broken bridge, then up onto an island. */
    static final MapParts.Kind[] KINDS = {MapParts.Kind.JUMP, MapParts.Kind.CLIMB};
    /** The jumps of a series. */
    static final int SERIES = 10;
    /** The points of a jump that lands on the far side (or on top), and the most its landing adds. */
    static final int MADE_IT = 50;
    static final int PRECISION = 50;
    /** This far from the middle of the gold block (across, in blocks) or more, the landing adds nothing. */
    static final double PRECISION_RANGE = 3.0;
    /** The gold block: this many blocks past the edge of the far side (or in from the side of the island), at least and at most. */
    static final int TARGET_NEAR = 1;
    static final int TARGET_FAR = 3;
    /** A block of the bridge this much short of the first block of the far side, along the way, is on the far side still (a bridge across). */
    static final double FAR_SIDE_SLACK = 0.75;
    /** Ticks on the ground after the push: landed. */
    private static final int STAND_TICKS = 6;
    /** A fireball thrown that did not push the player in this many ticks: missed. */
    private static final int NO_PUSH_TICKS = 40;
    /** The player this far under the start (and the island aimed at): fallen. */
    private static final int BELOW_START = 8;
    /** A fireball still flying after this long is gone. */
    private static final int FIREBALL_LIFE = 120;
    /** Points from which a jump is a great one: its own sound. */
    private static final int GREAT = 90;

    private final List<Fireball> thrown = new ArrayList<>();
    private final List<TNTPrimed> lit = new ArrayList<>();
    /** The gold block of this jump (x, y, z of the block, from the origin), or null where none fits. */
    private int[] target;
    private int thrownTick = -1;
    /** The tick the player's own fireball or TNT pushed them; -1 before. */
    private int blastTick = -1;
    private int standing;
    /** Where the player first touched the ground after the push (from the origin), or null. */
    private double[] landAt;
    private boolean tntUsed;
    private long lastThrow;
    /** The jump is counted: nothing more counts until the next one. */
    private boolean decided;
    /** The series: the jumps counted so far, their points, the points of the last one (-1: none yet). */
    private int jumps;
    private int points;
    private int lastPoints = -1;

    FireballLab(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Places places) {
        super(host, mode, arena, teams, places, variants());
    }

    static Variant[] variants() {
        return new Variant[] {FIREBALL, TNT};
    }

    /** The kind of the jump after so many (both levels alike). */
    static MapParts.Kind kind(int turn) {
        return KINDS[Math.floorMod(turn, KINDS.length)];
    }

    @Override
    MapParts.Kind kindOf(String variantId, int turn) {
        return kind(turn);
    }

    @Override
    int kindsOf(String variantId) {
        return KINDS.length;
    }

    private boolean tnt() {
        return TNT.id.equals(current().id);
    }

    @Override
    String describe() {
        return (tnt() ? "TNT jumps: place your TNT just behind you, stand next to it and jump as it blows up."
                : "fireball jumps: throw the fireball at your feet as you jump.")
                + " Over a broken bridge or up onto an island of a real Bed Wars map, a new map each time: land on the"
                + " gold block. " + SERIES + " jumps a series, up to " + (MADE_IT + PRECISION) + " points each.";
    }

    @Override
    String titleOf(MapParts.Situation situation) {
        return tnt() ? situation.title.replace("Fireball jump", "TNT jump") : situation.title;
    }

    @Override
    String whatOf(MapParts.Situation situation) {
        return (tnt() ? situation.what.replace("fireball jump", "TNT jump") : situation.what) + " Land on the gold block.";
    }

    // --- The jump -------------------------------------------------------------------------------

    @Override
    ItemStack[] kit() {
        return new ItemStack[] {new ItemStack(tnt() ? Material.TNT : Material.FIREBALL, 1)};
    }

    @Override
    void roundReset() {
        clear();
        decided = false;
        thrownTick = -1;
        blastTick = -1;
        standing = 0;
        landAt = null;
        target = null;
        tntUsed = false;
        if (situation == null || part == null) {
            return;
        }
        int[] bridge = situation.bridge;
        for (int i = 0; i + 2 < bridge.length; i += 3) {
            arena.put(bridge[i], bridge[i + 1], bridge[i + 2], Material.WOOL, part.wool);
        }
        target = pick(targets(situation, part));
        if (target != null) {
            arena.mark(target[0], target[1], target[2], Material.GOLD_BLOCK, 0);
        }
    }

    /** One of these places for the gold block where a player can land (a floor, room over it), at random; null for none. */
    private int[] pick(List<int[]> places) {
        List<int[]> fit = new ArrayList<>();
        for (int[] place : places) {
            if (landable(place)) {
                fit.add(place);
            }
        }
        return fit.isEmpty() ? null : fit.get(random.nextInt(fit.size()));
    }

    @SuppressWarnings("deprecation") // Block#getTypeId: the 1.8 block ids MapParts reads
    private boolean landable(int[] place) {
        return MapParts.floor(arena.block(place[0], place[1], place[2]).getTypeId())
                && MapParts.passable(arena.block(place[0], place[1] + 1, place[2]).getTypeId())
                && MapParts.passable(arena.block(place[0], place[1] + 2, place[2]).getTypeId());
    }

    /** The fireballs and the TNT of the jump go. */
    private void clear() {
        for (Fireball fireball : thrown) {
            fireball.remove();
        }
        thrown.clear();
        for (TNTPrimed tnt : lit) {
            tnt.remove();
        }
        lit.clear();
    }

    @Override
    void leaving() {
        clear();
    }

    @Override
    void ended() {
        clear();
    }

    /** A fireball thrown from the hand, half a second at least after the last one. */
    @Override
    void use(Player player, PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.FIREBALL
                || (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        event.setCancelled(true);
        long now = System.currentTimeMillis();
        if (now - lastThrow < Fireballs.COOLDOWN_MS || decided || loading || situation == null) {
            return;
        }
        lastThrow = now;
        thrown.add(Fireballs.launch(player));
        if (thrownTick < 0) {
            thrownTick = tickCount;
        }
    }

    /** No blocks but the TNT of a TNT jump, lit at once as in Bed Wars: one a jump. */
    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        if (block.getType() != Material.TNT || tntUsed || decided || loading || situation == null) {
            return false;
        }
        tntUsed = true;
        player.setItemInHand(null);
        TNTPrimed tnt = block.getWorld().spawn(block.getLocation().add(0.5, 0, 0.5), TNTPrimed.class);
        tnt.setFuseTicks(Fireballs.TNT_FUSE_TICKS);
        host.litBy(tnt, player);
        lit.add(tnt);
        // the place refused, the server may give the TNT back to the hand: gone, one a jump
        final int roundNow = round;
        later(1L, () -> {
            Player now = player();
            if (now != null && round == roundNow) {
                now.getInventory().remove(Material.TNT);
            }
        });
        return false;
    }

    /** Nothing to break: the bridges and the gold block stay. */
    @Override
    boolean canBreak(Player player, Block block) {
        return false;
    }

    @Override
    void tick() {
        Player player = player();
        expire();
        if (player == null || situation == null || loading || decided) {
            return;
        }
        double[] at = arena.offset(player.getLocation());
        if (at[1] < Math.min(situation.start[1], situation.targetFloor) - BELOW_START) {
            missed(fellWhy());
            return;
        }
        if (blastTick < 0) {
            if (thrownTick >= 0 && tickCount - thrownTick > NO_PUSH_TICKS) {
                missed("Your fireball did not push you: throw it at your feet as you jump.");
            }
            return;
        }
        if (tickCount - blastTick < 5) {
            return;
        }
        if (!onGround(player)) {
            standing = 0;
            return;
        }
        if (landAt == null) {
            // where the jump lands: the first touch of the ground, not where the player walks after
            landAt = at;
        }
        if (++standing >= STAND_TICKS) {
            judge(player);
        }
    }

    /** The fireballs gone or flying too long go. */
    private void expire() {
        for (Iterator<Fireball> it = thrown.iterator(); it.hasNext();) {
            Fireball fireball = it.next();
            if (!fireball.isValid() || fireball.getTicksLived() > FIREBALL_LIFE) {
                fireball.remove();
                it.remove();
            }
        }
    }

    /** Standing after the jump: where it first landed counts. */
    private void judge(Player player) {
        if (!FireballTraining.landed(situation, part, landAt)) {
            missed(shortWhy());
            return;
        }
        double off = target == null ? -1 : offTarget(target, landAt[0], landAt[2]);
        boolean climb = situation.kind == MapParts.Kind.CLIMB;
        String distance = climb ? (situation.targetFloor - (int) Math.floor(situation.start[1] + 0.01)) + " blocks up"
                : one(along(situation, landAt[0], landAt[2])) + " blocks";
        String landing = off < 0 ? "no gold block here" : one(off) + " from the gold block";
        counted(player, points(true, off), (climb ? "Up! " : "Over the gap! ") + ChatColor.WHITE + distance + ChatColor.GRAY
                + ", " + landing);
    }

    /** A jump landed: its points to the series, the next jump in a moment. */
    private void counted(Player player, int scored, String what) {
        decided = true;
        jumps++;
        points += scored;
        lastPoints = scored;
        player.sendMessage(ChatColor.GREEN + what + ChatColor.GRAY + ": " + ChatColor.GOLD + scored + " points" + ChatColor.GRAY
                + " (jump " + jumps + "/" + SERIES + ")");
        sound(player, scored >= GREAT ? Sound.LEVEL_UP : Sound.ORB_PICKUP, 1.2f);
        if (jumps < SERIES) {
            // a jump landed earns the XP of a success now; the last one of a series, with its score
            succeeded(me);
        }
        endOfSeries();
        again(20L);
    }

    /** A miss: no point for this jump, the next one at once (the series goes on). */
    @Override
    void missed(String why) {
        if (decided) {
            // fallen while the next jump comes: it comes now
            startRound();
            return;
        }
        decided = true;
        jumps++;
        lastPoints = 0;
        tried(me);
        Player player = player();
        if (player != null) {
            player.sendMessage(ChatColor.RED + why + ChatColor.GRAY + " Jump " + jumps + "/" + SERIES + ": 0 points.");
            sound(player, Sound.VILLAGER_NO, 1f);
        }
        endOfSeries();
        startRound();
    }

    /** After the last jump of a series: its points are the score, and a new series starts. */
    private void endOfSeries() {
        if (jumps < SERIES) {
            return;
        }
        int total = points;
        jumps = 0;
        points = 0;
        Player player = player();
        if (player != null) {
            player.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "Series done: " + ChatColor.GOLD + total + " points"
                    + ChatColor.GRAY + " out of " + SERIES * (MADE_IT + PRECISION) + ".");
        }
        score(total);
    }

    /** The level changed: a new series. */
    @Override
    void settingsChanged() {
        jumps = 0;
        points = 0;
        lastPoints = -1;
        super.settingsChanged();
    }

    // --- The pushes -----------------------------------------------------------------------------

    /** The player's own fireball pushed them: the jump is on. */
    @Override
    void blasted(Player player, Player thrower, double damage) {
        if (decided || situation == null || thrower == null || !thrower.equals(player) || blastTick >= 0) {
            return;
        }
        blastTick = tickCount;
        standing = 0;
    }

    /** The TNT only pushes, as the server's own would (as in the Fireball Fight): no damage. */
    @Override
    boolean tntHurts() {
        return false;
    }

    /** The TNT blew up: it pushed the player (the jump is on), or it was too far from them. */
    @Override
    void tntBlast(Location centre, Player owner) {
        tntPush(centre, owner);
        Player player = player();
        if (player == null || decided || situation == null || blastTick >= 0) {
            return;
        }
        Location at = player.getLocation();
        if (at.getWorld().equals(centre.getWorld())
                && Fireballs.tntPush(centre.getX(), centre.getY(), centre.getZ(), at.getX(), at.getY(), at.getZ()) != null) {
            blastTick = tickCount;
            standing = 0;
        } else {
            missed("Your TNT blew up too far from you: stand right next to it as it blows up.");
        }
    }

    @Override
    String fellWhy() {
        boolean climb = situation != null && situation.kind == MapParts.Kind.CLIMB;
        if (tnt()) {
            return climb ? "You fell: stand between your TNT and the wall, and jump as it blows up."
                    : "You fell: place the TNT just behind you, and jump forward as it blows up.";
        }
        return climb ? "You fell: the fireball right under your feet as you jump." : "You fell: throw the fireball just behind your feet as you jump.";
    }

    /** What a jump short of the far side (or of the top of the island) says. */
    private String shortWhy() {
        boolean climb = situation.kind == MapParts.Kind.CLIMB;
        if (tnt()) {
            return climb ? "Not on top: stand between your TNT and the wall, and jump as it blows up."
                    : "Short of the gap: place the TNT just behind you, and jump forward as it blows up.";
        }
        return climb ? "Not on top: the fireball right under your feet as you jump, then forward onto the island."
                : "Short of the gap: throw it just behind your feet as you jump, and keep going forward.";
    }

    @Override
    void trainingLines(List<String> lines) {
        lines.add(ChatColor.WHITE + "Map: " + ChatColor.AQUA + (part == null ? "-" : part.map));
        lines.add(ChatColor.WHITE + "Jump: " + ChatColor.GREEN + Math.min(jumps + 1, SERIES) + "/" + SERIES);
        lines.add(ChatColor.WHITE + "Points: " + ChatColor.GOLD + points + (lastPoints < 0 ? "" : ChatColor.GRAY + " (last " + lastPoints + ")"));
    }

    // --- The score, pure ------------------------------------------------------------------------

    /** How far along the way of the jump (its start's yaw) a point (x, z from the origin) is from its start. */
    static double along(MapParts.Situation situation, double x, double z) {
        double yaw = Math.toRadians(situation.start[3]);
        return (x - situation.start[0]) * -Math.sin(yaw) + (z - situation.start[2]) * Math.cos(yaw);
    }

    /** How far (across) a point is from the middle of the top of the gold block. */
    static double offTarget(int[] target, double x, double z) {
        return Math.hypot(x - (target[0] + 0.5), z - (target[2] + 0.5));
    }

    /**
     * The points of a jump: none short of the far side; landed, {@link #MADE_IT}, and up to
     * {@link #PRECISION} more the nearer the middle of the gold block (offTarget blocks away; less
     * than 0: no gold block, half of them).
     */
    static int points(boolean made, double offTarget) {
        if (!made) {
            return 0;
        }
        if (offTarget < 0) {
            return MADE_IT + PRECISION / 2;
        }
        return MADE_IT + (int) Math.round(PRECISION * Math.max(0, 1 - offTarget / PRECISION_RANGE));
    }

    /**
     * Where the gold block of a jump may go (x, y, z of the block each, from the origin): over a
     * gap, the blocks of the far side of the bridge {@link #TARGET_NEAR} to {@link #TARGET_FAR}
     * blocks past its first one (that one when the far side is shorter); up onto an island, its
     * columns as many blocks ahead of the start, under its floor. The game keeps those a player can
     * land on.
     */
    static List<int[]> targets(MapParts.Situation situation, MapParts.Part part) {
        List<int[]> found = new ArrayList<>();
        if (situation.kind == MapParts.Kind.CLIMB) {
            double yaw = Math.toRadians(situation.start[3]);
            double wx = -Math.sin(yaw);
            double wz = Math.cos(yaw);
            for (int k = TARGET_NEAR; k <= TARGET_FAR; k++) {
                int x = MapParts.floor(situation.start[0] + wx * k);
                int z = MapParts.floor(situation.start[2] + wz * k);
                if (part.island(x, z) == situation.target && !contains(found, x, z)) {
                    found.add(new int[] {x, situation.targetFloor - 1, z});
                }
            }
            return found;
        }
        int[] bridge = situation.bridge;
        double first = Double.MAX_VALUE;
        int[] firstBlock = null;
        for (int i = 0; i + 2 < bridge.length; i += 3) {
            double a = along(situation, bridge[i] + 0.5, bridge[i + 2] + 0.5);
            if (a >= situation.reach - FAR_SIDE_SLACK && a < first) {
                first = a;
                firstBlock = new int[] {bridge[i], bridge[i + 1], bridge[i + 2]};
            }
        }
        if (firstBlock == null) {
            return found;
        }
        for (int i = 0; i + 2 < bridge.length; i += 3) {
            double past = along(situation, bridge[i] + 0.5, bridge[i + 2] + 0.5) - first;
            if (past >= TARGET_NEAR - 0.5 && past <= TARGET_FAR + 0.5) {
                found.add(new int[] {bridge[i], bridge[i + 1], bridge[i + 2]});
            }
        }
        if (found.isEmpty()) {
            found.add(firstBlock);
        }
        return found;
    }

    private static boolean contains(List<int[]> places, int x, int z) {
        for (int[] place : places) {
            if (place[0] == x && place[2] == z) {
                return true;
            }
        }
        return false;
    }

    /** A distance with one decimal: "8.4". */
    static String one(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
