package gg.rago.practice;

import gg.rago.game.GameMode;
import gg.rago.lobby.api.GhostFigure;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * Ghost Ranked (Abel's list of new modes, item 5: « les fantômes de Trackmania »): a ranked race
 * played alone, against the ghost of another player, the recorded run of a player of about the
 * racer's ELO on the same course, played back tick by tick in the lane beside (a figure only the
 * racer and those who watch see, with the blocks it placed in white glass). A ranked mode that works
 * with three players online: nobody waits for an opponent; with no ghost near enough, the server's
 * own runs, at a pace of the racer's ELO.
 *
 * <p>The race: a countdown of {@value #COUNTDOWN} seconds (whose ghost, its rating, its time), then
 * both go at once. Every island of the course is a checkpoint, in order; the finish counts with
 * every one reached. A fall: back on the last island reached, the clock running. The red block of
 * a clutch plank knocks the racer off, outward, as a hit would (Course Maker's hit block); the
 * blocks beside it only go once it has. First to the finish wins: the racer, at once; the ghost,
 * then the racer may still finish for a time ({@link GhostStore.Settings#graceSeconds}). The same
 * tick: a draw. Leaving before the end is a loss (and a forfeit); seeing the ghost in the countdown
 * and leaving is one too.
 *
 * <p>Fair: the racer's run is checked ({@link GhostRun#problem}); a win or a draw with a run that is
 * no legit run counts for nothing. A legit run of a rated race becomes the racer's ghost on the
 * course when it is their best there. Main thread.
 */
final class GhostRace extends PracticeGame {

    static final String MODE_ID = "ghost-ranked";
    static final String TITLE = "Ghost Ranked";
    /** The seconds of the countdown: time to read whose ghost it is. */
    static final int COUNTDOWN = 5;
    /** The name of the server's own ghost (the RagoBot of the other modes). */
    static final String HOUSE = "RagoBot";
    /** The colour of the ghost's blocks: white stained glass. */
    static final Material GHOST_BLOCK = Material.STAINED_GLASS;
    /** Those who watch from this far, along the course. */
    static final double WATCH_RANGE = 110;
    /** The board of records of a course: its time, a legit run only. */
    static final Training.Variant[] COURSES;

    static {
        COURSES = new Training.Variant[GhostCourse.ALL.size()];
        for (int i = 0; i < COURSES.length; i++) {
            GhostCourse course = GhostCourse.ALL.get(i);
            COURSES[i] = new Training.Variant(course.id, course.name, true, "");
        }
    }

    /** The result for the racer, once decided. */
    private static final int UNDECIDED = 2;

    /** The course each zone of the mode holds now (slot: course id), shared by its games. */
    static final class Zones {
        final Map<Integer, String> held = new HashMap<>();
    }

    private final GhostStore store;
    private final Zones zones;
    private final UUID me;
    private final String myName;
    private final GhostCourse course;
    /** The player's ghost raced, or null for the server's own. */
    private final GhostStore.Ghost ghost;
    private final GhostRun ghostRun;
    private final String ghostName;
    private final int ghostRating;
    private final boolean rated;
    private final int eloBefore;
    private final Random random = new Random();

    private GhostFigure figure;
    private GhostRun.Recorder recorder;
    /** The last island the racer reached (0: the start). */
    private int island;
    /** The tick the racer reached each island, -1 before. */
    private final int[] reachedAt;
    /** The islands the racer was told they skipped. */
    private final Set<Integer> toldSkipped = new HashSet<>();
    /** The gates that knocked the racer since their last fall: the blocks of their clutch zones go. */
    private final Set<GhostCourse.Gate> knockedBy = new HashSet<>();
    private double lastX;
    private int falls;
    private int placed;
    /** The tick the racer finished, or -1. */
    private int finishTick = -1;
    private int result = UNDECIDED;
    private boolean concluded;
    private int nextGhostEvent;
    /** The ghost's blocks shown so far (world block positions), and to whom (those who came to watch later get them too). */
    private final List<int[]> ghostBlocks = new ArrayList<>();
    private final Set<UUID> shownTo = new HashSet<>();

    GhostRace(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, GhostStore store, Zones zones) {
        super(host, mode, arena, teams);
        this.store = store;
        this.zones = zones;
        Player player = teams.get(0).get(0);
        this.me = player.getUniqueId();
        this.myName = player.getName();
        this.rated = plugin.lobby().ratedGame(me);
        this.eloBefore = plugin.lobby().elo(me, mode.id());
        final Set<UUID> friends = new HashSet<>(plugin.lobby().friends(me));
        GhostStore.Choice choice = store.pick(GhostCourse.ALL, me, eloBefore,
                owner -> friends.contains(owner) || plugin.lobby().sameParty(me, owner) || plugin.lobby().banned(owner), random);
        this.course = choice.course;
        this.ghost = choice.ghost;
        if (ghost != null) {
            GhostStore.Look look = store.lookOf(ghost.owner);
            this.ghostRun = ghost.run();
            this.ghostName = look == null ? "?" : look.name;
            this.ghostRating = ghost.rating();
        } else {
            this.ghostRun = GhostRun.house(course, store.settings().houseSpeed(eloBefore));
            this.ghostName = HOUSE;
            this.ghostRating = eloBefore;
        }
        store.met(me, course.id, ghost);
        this.reachedAt = new int[course.islands.size()];
        java.util.Arrays.fill(reachedAt, -1);
        reachedAt[0] = 0;
    }

    // --- The course -----------------------------------------------------------------------------

    @Override
    void build() {
        ensureCourse();
    }

    @Override
    void roundReset() {
        ensureCourse();
        island = 0;
        knockedBy.clear();
    }

    /**
     * The zone holds the course of this race: built in both lanes, the racer's and its mirror, the
     * ghost's; another course held there before goes first (any, the first time the zone is used).
     */
    private void ensureCourse() {
        String held = zones.held.get(arena.slot());
        if (course.id.equals(held)) {
            return;
        }
        for (GhostCourse other : GhostCourse.ALL) {
            if (other != course && (held == null || other.id.equals(held))) {
                lay(other, true);
            }
        }
        lay(course, false);
        zones.held.put(arena.slot(), course.id);
    }

    /** The blocks of a course in both lanes, or air in their place. */
    private void lay(GhostCourse laid, boolean clear) {
        for (int lane = 0; lane <= 1; lane++) {
            for (GhostCourse.Piece piece : laid.pieces) {
                int z = GhostCourse.blockZ(lane, piece.z);
                if (clear) {
                    arena.build(piece.x, piece.y, z, Material.AIR, 0);
                } else {
                    arena.build(piece.x, piece.y, z, piece.type, GhostCourse.data(lane, piece.type, piece.data));
                }
            }
        }
    }

    /** The place in the world of a point of a lane. */
    private Location point(int lane, double x, double y, double z, float yaw, float pitch) {
        Location at = arena.at(x, y, GhostCourse.pointZ(lane, z));
        at.setYaw(GhostCourse.yaw(lane, yaw));
        at.setPitch(pitch);
        return at;
    }

    /** The racer's place in the coordinates of their lane: {x, y, z}. */
    private double[] lane(Location at) {
        double[] offset = arena.offset(at);
        return new double[] {offset[0], offset[1], GhostCourse.laneZ(offset[2])};
    }

    @Override
    Location spawnOf(UUID player) {
        double[] spawn = course.spawnOf(island);
        return point(0, spawn[0], spawn[1], spawn[2], (float) spawn[3], 0f);
    }

    @Override
    double fallY() {
        return arena.floorY() + course.fallY(island);
    }

    @Override
    Location viewPoint() {
        Location view = arena.at(course.start().minX - 4, course.highTop + 14, 0, -90f);
        view.setPitch(35f);
        return view;
    }

    @Override
    public boolean holds(Location location) {
        return arena.near(location, WATCH_RANGE) && location.getY() >= arena.floorY() + course.lowTop - 40
                && location.getY() <= arena.floorY() + course.highTop + 60;
    }

    // --- The rules ------------------------------------------------------------------------------

    @Override
    int countdownSeconds() {
        return COUNTDOWN;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean refills() {
        return true;
    }

    /** A ranked race: its result goes to the lobby's stats (not the XP of the trainings). */
    @Override
    boolean counts() {
        return true;
    }

    @Override
    boolean staysAtEnd(int winner) {
        return true;
    }

    @Override
    ItemStack[] defaultKit(Player player) {
        return new ItemStack[] {new ItemStack(Material.WOOL, 64), new ItemStack(Material.SANDSTONE, 64),
            new ItemStack(Material.SHEARS)};
    }

    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        if (!player.getUniqueId().equals(me) || finishTick >= 0) {
            return false;
        }
        int x = block.getX() - arena.centreX();
        int y = block.getY() - arena.floorY();
        int z = block.getZ() - arena.centreZ() + GhostCourse.LANE;
        if (!course.mayBuild(x, y, z)) {
            return false;
        }
        GhostCourse.Gate gate = course.clutchZoneOf(x, y, z);
        if (gate != null && !knockedBy.contains(gate)) {
            plugin.lobby().actionBar(player, ChatColor.RED + "Clutch zone: blocks go here once the red block knocked you.");
            return false;
        }
        return true;
    }

    @Override
    @SuppressWarnings("deprecation") // Block#getData: the 1.8 data of the block
    void placed(Player player, Block block) {
        if (recorder == null || finishTick >= 0 || !player.getUniqueId().equals(me)) {
            return;
        }
        placed++;
        recorder.placed(block.getX() - arena.centreX(), block.getY() - arena.floorY(),
                block.getZ() - arena.centreZ() + GhostCourse.LANE, block.getType(), block.getData());
    }

    @Override
    void swung(Player player) {
        if (recorder != null && phase == Phase.PLAYING && finishTick < 0 && player.getUniqueId().equals(me)) {
            recorder.flag(GhostRun.SWING);
        }
    }

    /** Fallen: back on the last island reached, the clock running. */
    @Override
    void fell(Player player) {
        super.fell(player);
        if (phase == Phase.PLAYING && finishTick < 0) {
            falls++;
            knockedBy.clear();
            if (recorder != null) {
                recorder.flag(GhostRun.RESPAWN);
            }
            lastX = course.spawnOf(island)[0];
            sound(player, Sound.ENDERMAN_TELEPORT, 1.4f);
        }
    }

    // --- The race -------------------------------------------------------------------------------

    @Override
    void intro(Player player) {
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + TITLE + ChatColor.GRAY + " on " + ChatColor.WHITE + course.name);
        player.sendMessage(ChatColor.GRAY + "Race the ghost of " + ChatColor.AQUA + ghostName + ChatColor.GRAY + " (rating "
                + ghostRating + ", " + ChatColor.WHITE + seconds(ghostRun.ticks()) + " s" + ChatColor.GRAY + ") in the lane beside.");
        player.sendMessage(ChatColor.GRAY + "Every island is a checkpoint, in order. A fall: back on the last one, the clock runs.");
        player.sendMessage(ChatColor.GRAY + "The " + ChatColor.RED + "red block" + ChatColor.GRAY + " of a plank knocks you off: clutch!"
                + (rated ? "" : ChatColor.DARK_GRAY + " (not rated)"));
        // the ghost a moment later, once the client of the racer is in the world of the arenas
        later(20L, this::showGhost);
    }

    /** The ghost on its start, for the racer and those who watch. */
    private void showGhost() {
        if (figure != null) {
            return;
        }
        Player player = Bukkit.getPlayer(me);
        if (player == null) {
            return;
        }
        GhostRun.Frame start = ghostRun.frame(0);
        List<Player> viewers = new ArrayList<>();
        viewers.add(player);
        viewers.addAll(plugin.spectators().of(this));
        GhostStore.Look look = ghost == null ? null : store.lookOf(ghost.owner);
        figure = plugin.lobby().spawnFigure(ghostName, look == null ? "" : look.skin, look == null ? "" : look.signature,
                point(1, start.x(), start.y(), start.z(), start.yaw(), start.pitch()), viewers);
        if (figure != null) {
            figure.hold(new ItemStack(Material.WOOL));
        }
    }

    @Override
    void onFight() {
        Player player = Bukkit.getPlayer(me);
        recorder = new GhostRun.Recorder(course.islands.size());
        if (player != null) {
            Location at = player.getLocation();
            double[] lane = lane(at);
            recorder.tick(lane[0], lane[1], lane[2], at.getYaw(), at.getPitch(), player.isSneaking(), player.isSprinting());
            lastX = lane[0];
        }
        showGhost();
    }

    @Override
    void tick() {
        int t = tickCount;
        Player player = Bukkit.getPlayer(me);
        if (player != null && finishTick < 0 && host.gameOf(me) == this) {
            racerTick(player, t);
        }
        if (phase != Phase.PLAYING) {
            return;
        }
        ghostTick(t);
        int ghostTicks = ghostRun.ticks();
        if (t == ghostTicks && result == UNDECIDED) {
            // the ghost first: lost; the racer may still finish, for a time
            result = -1;
            if (player != null) {
                title(player, ChatColor.RED + "" + ChatColor.BOLD + "Ghost wins", ChatColor.GRAY + ghostName + " in "
                        + seconds(ghostTicks) + " s" + ChatColor.DARK_GRAY + " | finish for your time");
                sound(player, Sound.VILLAGER_NO, 1f);
            }
        }
        if (t >= ghostTicks + store.settings().graceSeconds * 20 || t >= GhostRun.MAX_TICKS) {
            conclude();
            return;
        }
        if (t % 5 == 0 && player != null) {
            plugin.lobby().actionBar(player, actionBar(t));
        }
    }

    /** The racer's tick: recorded, their island, the gates, the finish. */
    private void racerTick(Player player, int t) {
        Location at = player.getLocation();
        double[] lane = lane(at);
        ItemStack hand = player.getItemInHand();
        recorder.hold(hand == null ? Material.AIR : hand.getType(), hand == null ? 0 : hand.getDurability());
        recorder.tick(lane[0], lane[1], lane[2], at.getYaw(), at.getPitch(), player.isSneaking(), player.isSprinting());
        int on = course.islandAt(lane[0], lane[1], lane[2]);
        if (on == island + 1) {
            reached(player, on, t);
        } else if (on > island + 1 && toldSkipped.add(on)) {
            plugin.lobby().actionBar(player, ChatColor.RED + "Island " + (island + 1) + " missed: every island counts, in order.");
            sound(player, Sound.NOTE_BASS, 0.6f);
        }
        if (finishTick >= 0) {
            return;
        }
        for (GhostCourse.Gate gate : course.gates) {
            if (gate.crossed(lastX, lane[0])) {
                knocked(player, gate);
            }
        }
        lastX = lane[0];
    }

    /** The racer reached the next island: a checkpoint, its split against the ghost's. */
    private void reached(Player player, int on, int t) {
        island = on;
        reachedAt[on] = t;
        recorder.reached(on);
        knockedBy.clear();
        int ghostAt = ghostRun.checkpoint(on);
        String split = ghostAt < 0 ? "" : split(t - ghostAt);
        if (on == course.islands.size() - 1) {
            finishTick = t;
            finished(player, t);
            return;
        }
        title(player, "", ChatColor.GRAY + "Island " + on + "/" + (course.islands.size() - 1) + "  " + split);
        ding(player);
    }

    /** The red block of a plank: the throw of Course Maker's hit block, outward (-z in both lanes). */
    private void knocked(Player player, GhostCourse.Gate gate) {
        // the throw of a hit of Clutch training with its default knockback, as Course Maker's hit
        // block gives it (CourseMaker.thrown, ClutchTraining.throwOf(CourseMaker.HIT_KNOCKBACK, false))
        double[] thrown = ClutchTraining.throwOf(CourseMaker.HIT_KNOCKBACK, false);
        player.setVelocity(new Vector(0, thrown[1], -thrown[0]));
        player.playEffect(EntityEffect.HURT);
        sound(player, Sound.HURT_FLESH, 1f);
        knockedBy.add(gate);
        recorder.flag(GhostRun.KNOCKED);
    }

    /** The racer is on the finish island. */
    private void finished(Player player, int t) {
        int ghostTicks = ghostRun.ticks();
        if (result == UNDECIDED) {
            result = t < ghostTicks ? 1 : t == ghostTicks ? 0 : -1;
        }
        String line = result > 0 ? ChatColor.GREEN + "" + ChatColor.BOLD + "You beat the ghost!"
                : result == 0 ? ChatColor.YELLOW + "" + ChatColor.BOLD + "Dead heat!" : ChatColor.GRAY + "" + ChatColor.BOLD + "Finished";
        title(player, line, ChatColor.WHITE + seconds(t) + " s " + split(t - ghostTicks));
        sound(player, result > 0 ? Sound.LEVEL_UP : Sound.FIREWORK_LAUNCH, 1f);
        // the end at once: no reason to wait for the ghost
        later(1L, this::conclude);
    }

    /** The ghost's tick: its figure where it was then, its swings, its items, its blocks. */
    @SuppressWarnings("deprecation") // the 1.8 data of the ghost's items and blocks
    private void ghostTick(int t) {
        if (figure == null || figure.removed()) {
            return;
        }
        GhostRun.Frame frame = ghostRun.frame(t);
        figure.moveTo(point(1, frame.x(), frame.y(), frame.z(), frame.yaw(), frame.pitch()), frame.has(GhostRun.SNEAKING),
                frame.has(GhostRun.SPRINTING));
        if (t <= ghostRun.ticks() && frame.has(GhostRun.SWING)) {
            figure.swing();
        }
        while (nextGhostEvent < ghostRun.events.size() && ghostRun.events.get(nextGhostEvent).tick <= t) {
            GhostRun.Event event = ghostRun.events.get(nextGhostEvent++);
            if (!event.place) {
                figure.hold(event.type == Material.AIR ? null : new ItemStack(event.type, 1, (short) event.data));
                continue;
            }
            int[] block = {arena.centreX() + event.x, arena.floorY() + event.y, arena.centreZ() + GhostCourse.blockZ(1, event.z)};
            ghostBlocks.add(block);
            for (Player viewer : viewers()) {
                showBlock(viewer, block);
            }
        }
    }

    /** The racer and those who watch, in the world of the arena. */
    private List<Player> viewers() {
        List<Player> viewers = new ArrayList<>();
        Player player = Bukkit.getPlayer(me);
        if (player != null && host.gameOf(me) == this) {
            viewers.add(player);
        }
        viewers.addAll(plugin.spectators().of(this));
        viewers.removeIf(viewer -> !viewer.getWorld().equals(arena.world()));
        return viewers;
    }

    @SuppressWarnings("deprecation") // Player#sendBlockChange with a type and its data: the 1.8 way
    private void showBlock(Player viewer, int[] block) {
        viewer.sendBlockChange(new Location(arena.world(), block[0], block[1], block[2]), GHOST_BLOCK, (byte) 0);
    }

    @Override
    void onSecond() {
        // those who came to watch: the ghost, and its blocks so far
        for (Player watcher : plugin.spectators().of(this)) {
            if (figure != null && !figure.removed()) {
                figure.show(watcher);
            }
            if (watcher.getWorld().equals(arena.world()) && shownTo.add(watcher.getUniqueId())) {
                for (int[] block : ghostBlocks) {
                    showBlock(watcher, block);
                }
            }
        }
    }

    /** The race is over: told, counted once, and the end. */
    private void conclude() {
        if (concluded || phase == Phase.ENDED) {
            return;
        }
        concluded = true;
        if (result == UNDECIDED) {
            result = -1;
        }
        account(false);
        finish(-1, null);
    }

    /**
     * The result goes to the stats (once): a loss always; a win or a draw only with a legit run. A
     * legit run of a rated race: a record of the course, and the racer's ghost there if their best.
     * Forfeit: the racer left before the end.
     */
    private void account(boolean forfeit) {
        Player player = Bukkit.getPlayer(me);
        GhostRun run = recorder == null ? null : recorder.run();
        String problem = finishTick < 0 || run == null ? null : run.problem(course);
        boolean ownerTool = plugin.lobby().inOwnerToolGame(me);
        int outcome = result == UNDECIDED ? -1 : result;
        boolean counted = outcome < 0 || problem == null;
        if (problem != null) {
            plugin.getLogger().info(MODE_ID + ": the run of " + myName + " on " + course.id + " is no legit run (" + problem + ")"
                    + (outcome >= 0 ? ": the race counts for nothing" : ""));
        }
        if (counted) {
            plugin.lobby().recordRace(mode.id(), me, outcome, ghost == null ? null : ghost.owner, rated);
            if (ghost != null && rated && !ownerTool) {
                store.raced(ghost, eloBefore, outcome);
                tellOwner(outcome);
            }
        }
        RecordBook.Result record = null;
        boolean newGhost = false;
        if (finishTick >= 0 && problem == null && !ownerTool) {
            record = host.records().submit(board(course), me, myName, finishTick * 50L);
            if (rated && player != null) {
                String[] look = plugin.lobby().ghostLook(player);
                GhostStore.Look kept = look == null ? new GhostStore.Look(myName, "", "") : new GhostStore.Look(look[0], look[1], look[2]);
                newGhost = store.offer(course, me, kept, run, eloBefore, System.currentTimeMillis());
            }
        }
        if (player != null) {
            summary(player, outcome, counted, problem, record, newGhost, forfeit);
        }
    }

    /** The board of records of a course: "ghost-ranked.sakura". */
    static String board(GhostCourse course) {
        return MODE_ID + "." + course.id;
    }

    /** The end, in the chat: the result, the times, the splits, what it changed. */
    private void summary(Player player, int outcome, boolean counted, String problem, RecordBook.Result record, boolean newGhost,
            boolean forfeit) {
        String bar = ChatColor.DARK_GRAY + "" + ChatColor.STRIKETHROUGH + "                                        ";
        player.sendMessage(bar);
        String head = outcome > 0 ? ChatColor.GOLD + "" + ChatColor.BOLD + "Victory!" : outcome == 0
                ? ChatColor.YELLOW + "" + ChatColor.BOLD + "Draw." : ChatColor.RED + "" + ChatColor.BOLD + "Defeat.";
        player.sendMessage(head + ChatColor.GRAY + " " + TITLE + " on " + ChatColor.WHITE + course.name + ChatColor.GRAY + " against "
                + ChatColor.AQUA + ghostName + ChatColor.GRAY + " (" + ghostRating + ")" + (forfeit ? ChatColor.RED + ", left the race" : ""));
        int ghostTicks = ghostRun.ticks();
        player.sendMessage(ChatColor.GRAY + "You: " + ChatColor.WHITE + (finishTick >= 0 ? seconds(finishTick) + " s " + split(finishTick - ghostTicks)
                : "did not finish") + ChatColor.GRAY + "  Ghost: " + ChatColor.WHITE + seconds(ghostTicks) + " s");
        StringBuilder splits = new StringBuilder();
        for (int i = 1; i < reachedAt.length; i++) {
            if (reachedAt[i] < 0) {
                break;
            }
            int ghostAt = ghostRun.checkpoint(i);
            splits.append(splits.length() == 0 ? "" : ChatColor.DARK_GRAY + " | ").append(ChatColor.GRAY).append(i == reachedAt.length - 1 ? "F" : "I" + i)
                    .append(" ").append(ghostAt < 0 ? "" : split(reachedAt[i] - ghostAt));
        }
        if (splits.length() > 0) {
            player.sendMessage(ChatColor.GRAY + "Splits: " + splits);
        }
        player.sendMessage(ChatColor.GRAY + "Falls: " + ChatColor.WHITE + falls + ChatColor.GRAY + "  Blocks: " + ChatColor.WHITE + placed);
        if (!counted) {
            player.sendMessage(ChatColor.RED + "Your run could not be checked (" + problem + "): this race counts for nothing.");
        } else if (!rated) {
            player.sendMessage(ChatColor.DARK_GRAY + "Not rated: no ELO, no ghost kept.");
        }
        if (record != null && record.boardBest && record.previous != null) {
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "New server record! " + ChatColor.WHITE + seconds(finishTick) + " s");
        } else if (record != null && record.personalBest && record.previous != null) {
            player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "New personal best! " + ChatColor.WHITE + seconds(finishTick) + " s"
                    + ChatColor.GRAY + " (before: " + Training.format(COURSES[0], record.previous) + ")");
        }
        if (newGhost) {
            player.sendMessage(ChatColor.AQUA + "Your ghost now runs " + course.name + ": other players race it.");
        }
        int[] tally = store.tally(me);
        if (tally[0] > 0) {
            player.sendMessage(ChatColor.GRAY + "Your ghosts: " + ChatColor.WHITE + tally[0] + ChatColor.GRAY + " races, "
                    + ChatColor.WHITE + tally[1] + ChatColor.GRAY + " defended.");
        }
        player.sendMessage(bar);
    }

    /** The owner of the ghost, if online, hears how it did. */
    private void tellOwner(int outcome) {
        Player owner = Bukkit.getPlayer(ghost.owner);
        if (owner == null) {
            return;
        }
        if (outcome < 0) {
            owner.sendMessage(ChatColor.AQUA + "Your ghost on " + course.name + ChatColor.AQUA + " beat " + ChatColor.WHITE + myName
                    + ChatColor.AQUA + ".");
        } else if (outcome > 0) {
            owner.sendMessage(ChatColor.GRAY + "Your ghost on " + course.name + " was beaten by " + ChatColor.WHITE + myName
                    + ChatColor.GRAY + " (" + seconds(finishTick) + " s against your " + seconds(ghost.ticks) + " s).");
        }
    }

    @Override
    void leave(Player player, boolean toLobby) {
        if (phase != Phase.ENDED && !concluded && player.getUniqueId().equals(me)) {
            concluded = true;
            boolean forfeit = result == UNDECIDED;
            if (forfeit) {
                // gone before the end (the countdown too: no leaving a ghost one does not like): a loss
                result = -1;
                plugin.lobby().forfeited(mode.id(), me);
            }
            account(forfeit);
        }
        super.leave(player, toLobby);
    }

    @Override
    void ended() {
        if (figure != null) {
            figure.remove();
            figure = null;
        }
        // the ghost's glass goes from the clients still in the world of the arena
        for (Player viewer : viewers()) {
            for (int[] block : ghostBlocks) {
                Block real = arena.world().getBlockAt(block[0], block[1], block[2]);
                sendReal(viewer, real);
            }
        }
    }

    @SuppressWarnings("deprecation") // Player#sendBlockChange with a type and its data
    private static void sendReal(Player viewer, Block real) {
        viewer.sendBlockChange(real.getLocation(), real.getType(), real.getData());
    }

    // --- What the racer reads -------------------------------------------------------------------

    @Override
    List<String> sidebar(UUID viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(Duel.cut(mode.name()));
        lines.add(Duel.cut(ChatColor.WHITE + "Course: " + ChatColor.GREEN + course.name));
        lines.add("");
        lines.add(Duel.cut(ChatColor.WHITE + "Ghost: " + ChatColor.AQUA + ghostName));
        lines.add(Duel.cut(ChatColor.WHITE + "Rating: " + ChatColor.YELLOW + ghostRating + ChatColor.GRAY + "  Time: "
                + ChatColor.WHITE + seconds(ghostRun.ticks())));
        lines.add(" ");
        int t = phase == Phase.COUNTDOWN ? 0 : finishTick >= 0 ? finishTick : tickCount;
        lines.add(Duel.cut(ChatColor.WHITE + "Time: " + ChatColor.GREEN + seconds(t) + ChatColor.GRAY + "  Falls: " + ChatColor.WHITE + falls));
        lines.add(Duel.cut(ChatColor.WHITE + "Island: " + ChatColor.GREEN + island + "/" + (course.islands.size() - 1)
                + ChatColor.GRAY + "  " + gapText(t)));
        lines.add("  ");
        lines.add(Duel.cut(ChatColor.WHITE + "Your ELO: " + ChatColor.YELLOW + eloBefore + (rated ? "" : ChatColor.DARK_GRAY + " (not rated)")));
        Player player = Bukkit.getPlayer(viewer);
        lines.add(Duel.cut(ChatColor.WHITE + "Ping: " + (player == null ? ChatColor.GRAY + "-" : Ping.text(player))));
        return lines;
    }

    /** Ahead of the ghost or behind, along the course, now: "+3 blocks". */
    private String gapText(int t) {
        Player player = Bukkit.getPlayer(me);
        if (player == null || phase != Phase.PLAYING || finishTick >= 0) {
            return "";
        }
        double mine = lane(player.getLocation())[0];
        double its = ghostRun.frame(t).x();
        double gap = mine - its;
        return (gap >= 0 ? ChatColor.GREEN + "+" : ChatColor.RED + "") + String.format(Locale.ROOT, "%.0f", gap) + " blocks";
    }

    private String actionBar(int t) {
        return ChatColor.WHITE + seconds(t) + " s" + ChatColor.DARK_GRAY + " | " + ChatColor.GRAY + "Island " + island + "/"
                + (course.islands.size() - 1) + ChatColor.DARK_GRAY + " | " + gapText(t)
                + (result == -1 ? ChatColor.DARK_GRAY + " | " + ChatColor.RED + "Ghost finished" : "");
    }

    /** "12.35" for 247 ticks. */
    static String seconds(int ticks) {
        return time(ticks * 50L).substring(0, time(ticks * 50L).length() - 1);
    }

    /** "-0.35" in green (ahead) or "+1.20" in red (behind), for a difference of ticks against the ghost. */
    static String split(int ticks) {
        String text = seconds(Math.abs(ticks));
        return ticks < 0 ? ChatColor.GREEN + "-" + text : ticks == 0 ? ChatColor.YELLOW + "±" + text : ChatColor.RED + "+" + text;
    }

    /** The boards of records of every course, for the catalog. */
    static List<RecordCatalog.Board> boards() {
        List<RecordCatalog.Board> boards = new ArrayList<>();
        for (Training.Variant variant : COURSES) {
            boards.add(new RecordCatalog.Board(MODE_ID, TITLE, variant, "", variant.label, false));
        }
        return Collections.unmodifiableList(boards);
    }
}
