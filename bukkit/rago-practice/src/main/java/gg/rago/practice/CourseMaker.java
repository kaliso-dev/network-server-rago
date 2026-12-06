package gg.rago.practice;

import gg.rago.game.GameMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.Vector;

/**
 * Course Maker (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »; after the Technique
 * Maker of Voxyl): the players build bridge and clutch courses, the others play them and vote, and
 * the most liked go into the rotation of the week ({@link PlayerCourses}). A solo training in three
 * states. PLAY: a course of a list (the rotation of the week, the newest, the most liked, one's own),
 * from the emerald block to the gold blocks as fast as one can, the time running once off the start;
 * a best time for each player on each course. EDIT: one's draft, built in flight with the blocks of the
 * inventory (the emerald block the start, facing the way its maker looks; gold blocks the finish;
 * redstone blocks hits, the way their maker looks); a left click takes a block away. TEST: the draft
 * played; finished once, it can be published. The book of the hotbar opens the menus; /course name
 * names the draft. Nothing in records.yml: the times are the courses' own.
 */
final class CourseMaker extends Training {

    static final String MODE_ID = "course-maker";

    /** What the player does: play a course, build their draft, play their draft. */
    enum State {
        PLAY, EDIT, TEST
    }

    /** The lists of the courses menu, in its first row. */
    enum Tab {
        ROTATION, NEWEST, BEST, MINE
    }

    /** One variant for the training's frame; never scored (the courses keep their own times). */
    static final Variant VARIANT = new Variant("courses", "Player courses", true, "");
    static final String BOOK_ITEM = ChatColor.GOLD + "Courses" + ChatColor.GRAY + " (right click)";
    static final String EDITOR_ITEM = ChatColor.GOLD + "Course editor" + ChatColor.GRAY + " (right click)";
    /** The two menus, told apart by their size. */
    static final int COURSES_SIZE = 54;
    static final int EDITOR_SIZE = 27;
    /** The courses menu: the tabs (0 to 3), the help, create, close, the courses, the pages. */
    static final int INFO = 4;
    static final int CREATE = 7;
    static final int CLOSE = 8;
    static final int FIRST_COURSE = 9;
    static final int PAGE = 36;
    static final int EMPTY = 22;
    static final int PREVIOUS_PAGE = 45;
    static final int PAGE_INFO = 49;
    static final int NEXT_PAGE = 53;
    /** The editor menu. */
    static final int KIND = 10;
    static final int LESS = 11;
    static final int BLOCKS = 12;
    static final int MORE = 13;
    static final int NAME = 14;
    static final int TEST = 15;
    static final int PUBLISH = 16;
    static final int HELP = 18;
    static final int CLEAR = 22;
    static final int LEAVE = 26;
    /** The knockback of a hit block: the default of Clutch training ({@link ClutchTraining#throwOf}). */
    static final int HIT_KNOCKBACK = 3;
    /** A course takes this long at least: its maker's test must be longer. */
    static final long LEAST_RUN_MS = 2000L;
    /** After a finish, the next attempt in this many ticks. */
    static final long AFTER_FINISH = 40L;
    /** Farther than this out of the box, a maker in flight goes back to the start. */
    static final int BOX_MARGIN = 8;
    private static final ChatColor[] PODIUM = {ChatColor.GOLD, ChatColor.WHITE, ChatColor.RED};

    private final PlayerCourses store;
    private State state = State.PLAY;
    private Tab tab = Tab.ROTATION;
    private int page;
    /** The ids of the courses the menu shows now, in their order: a click plays the one clicked. */
    private final List<Integer> shownIds = new ArrayList<>();
    /** The courses the dyes go through (the list the course was chosen in), and the place of the one played. */
    private final List<Integer> list = new ArrayList<>();
    private int index;
    /** The course played (PLAY); null in the editor. */
    private PlayerCourses.Entry entry;
    /** What is on the arena: the course played, or the draft (EDIT, TEST). */
    private PlayerCourse course;
    /** True once the draft as it is now was finished in a test, in this time. */
    private boolean verified;
    private long testedIn;
    /** True after a first click on Clear: a second one clears. */
    private boolean confirmClear;
    private long started;
    private long finishedIn;
    private boolean done;
    private int placedBlocks;
    /** The hit blocks used in this attempt (each hits once). */
    private final Set<Long> hitsUsed = new HashSet<>();

    CourseMaker(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, PlayerCourses store) {
        super(host, mode, arena, teams, VARIANT);
        this.store = store;
        // a course asked for (/course play, a click in chat): that one first
        Integer wanted = store.takeWanted(me);
        if (wanted == null || !play(Collections.singletonList(wanted), 0)) {
            playRotation();
        }
    }

    // --- The weeks ------------------------------------------------------------------------------

    /** This week ("2026w49"), Paris time: the week of the votes given now. */
    static String thisWeek() {
        return RecordBook.week(LocalDate.now(DailyChallenge.PARIS));
    }

    /** The week before, whose votes made this week's rotation. */
    static String weekBefore() {
        return RecordBook.week(LocalDate.now(DailyChallenge.PARIS).minusWeeks(1));
    }

    List<PlayerCourses.Entry> rotation() {
        return store.rotation(thisWeek(), weekBefore());
    }

    // --- The course played ----------------------------------------------------------------------

    private static List<Integer> ids(List<PlayerCourses.Entry> entries) {
        List<Integer> ids = new ArrayList<>();
        for (PlayerCourses.Entry entry : entries) {
            ids.add(entry.id);
        }
        return ids;
    }

    private void playRotation() {
        tab = Tab.ROTATION;
        play(ids(rotation()), 0);
    }

    /** Plays the course at this place of these (those gone left out): false if none is left. */
    private boolean play(List<Integer> ids, int at) {
        List<Integer> kept = new ArrayList<>();
        int chosen = 0;
        for (int i = 0; i < ids.size(); i++) {
            if (store.get(ids.get(i)) != null) {
                if (i == at) {
                    chosen = kept.size();
                }
                kept.add(ids.get(i));
            }
        }
        if (kept.isEmpty()) {
            return false;
        }
        list.clear();
        list.addAll(kept);
        index = chosen;
        entry = store.get(list.get(index));
        course = entry.course;
        state = State.PLAY;
        verified = false;
        return true;
    }

    /** /course play: this course now (out of the editor, the draft kept); false if there is no such course. */
    boolean playCourse(Player player, int id) {
        if (store.get(id) == null) {
            return false;
        }
        player.closeInventory();
        play(Collections.singletonList(id), 0);
        announce(player);
        startRound();
        return true;
    }

    /** "a bridge course", "a clutch course with 4 blocks". */
    static String kindText(PlayerCourse course) {
        return course.kind == PlayerCourse.Kind.BRIDGE ? "a bridge course"
                : "a clutch course with " + course.blocks + (course.blocks == 1 ? " block" : " blocks");
    }

    @Override
    String describe() {
        switch (state) {
            case EDIT:
                return "build your course with the blocks of your inventory: the emerald block is the start (it faces the way "
                        + "you look), gold blocks the finish, redstone blocks hit the player the way you look. A left click takes "
                        + "a block away; double jump to fly. The book does the rest.";
            case TEST:
                return "finish your course once, from the emerald block to the gold: then you can publish it (the book).";
            default:
                return "by " + entry.authorName + ", " + kindText(course) + ": from the emerald block to the gold, as fast as "
                        + "you can. The time runs once you leave the start.";
        }
    }

    /** The name of what is played, for the messages: the course, "Editor", "Test". */
    private String label() {
        return state == State.EDIT ? "Editor" : state == State.TEST ? "Test" : entry.name();
    }

    private void announce(Player player) {
        player.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + ChatColor.stripColor(mode.name()) + ChatColor.GRAY + " - "
                + ChatColor.WHITE + label() + ChatColor.GRAY + ": " + describe());
    }

    @Override
    void intro(Player player) {
        announce(player);
        player.sendMessage(ChatColor.GRAY + "Hotbar: the " + ChatColor.GOLD + "book" + ChatColor.GRAY
                + " opens the courses (the rotation of the week, the newest, the most liked, yours) and the editor, to build "
                + "your own; the " + ChatColor.GREEN + "dyes" + ChatColor.GRAY + " go to the next course of the list, the "
                + ChatColor.YELLOW + "blaze rod" + ChatColor.GRAY + " restarts, the " + ChatColor.GREEN + "compass"
                + ChatColor.GRAY + " takes you to another training; " + ChatColor.WHITE + "/spawn" + ChatColor.GRAY
                + " takes you back to the lobby. " + ChatColor.WHITE + "/course" + ChatColor.GRAY + " opens the courses too.");
    }

    // --- The arena ------------------------------------------------------------------------------

    /** Nothing kept from game to game: every course is put at each round. */
    @Override
    void build() {
    }

    /** A run starts on the emerald block; the editor puts the maker over the centre, wherever the start is. */
    @Override
    Location spawnOf(UUID player) {
        double[] spawn = course == null ? null : state == State.EDIT ? course.editorSpawn() : course.spawn();
        if (spawn == null) {
            return arena.at(0.5, 1, 0.5, 180f);
        }
        return arena.at(spawn[0], spawn[1], spawn[2], (float) spawn[3]);
    }

    @Override
    double fallY() {
        if (state == State.EDIT || course == null) {
            return arena.floorY() - PlayerCourse.BELOW - 10;
        }
        return arena.floorY() + course.fallY();
    }

    @Override
    boolean ticks() {
        return true;
    }

    /** The course on the arena: the draft as if placed (it can be taken away), a course to play as the game's own. */
    @Override
    void roundReset() {
        started = 0;
        finishedIn = 0;
        done = false;
        placedBlocks = 0;
        hitsUsed.clear();
        if (course == null) {
            return;
        }
        for (PlayerCourse.Piece piece : course.pieces()) {
            if (state == State.EDIT) {
                arena.put(piece.x, piece.y, piece.z, piece.type, piece.worldData());
            } else {
                arena.mark(piece.x, piece.y, piece.z, piece.type, piece.worldData());
            }
        }
    }

    /** In the editor the maker may fly; with no block under the place of the editor they come back flying, not falling. */
    @Override
    void effects(Player player) {
        if (state == State.EDIT) {
            player.setAllowFlight(true);
            player.setFlying(!course.editorFloor());
        }
    }

    /**
     * Back at the place of the editor (a fall, out of the box), flying if there is no block to stand on;
     * after a run done, back on the start.
     */
    private void backToStart(Player player) {
        player.teleport(spawnOf(me));
        player.setFallDistance(0f);
        if (state == State.EDIT && !course.editorFloor()) {
            player.setFlying(true);
        }
    }

    // --- The kit and the controls ---------------------------------------------------------------

    @Override
    ItemStack[] kit() {
        ItemStack[] kit = new ItemStack[SLOTS];
        if (state == State.EDIT) {
            kit[0] = named(PlayerCourse.START, 64, 0, ChatColor.GREEN + "Start", ChatColor.GRAY + "Where the run starts (one only).",
                    ChatColor.GRAY + "It faces the way you look.", ChatColor.GRAY + "To move it, take it away first (left click).");
            kit[1] = named(PlayerCourse.FINISH, 64, 0, ChatColor.GOLD + "Finish", ChatColor.GRAY + "Standing on one ends the run.");
            kit[2] = named(PlayerCourse.HIT, 64, 0, ChatColor.RED + "Hit", ChatColor.GRAY + "Hits the player who steps on it",
                    ChatColor.GRAY + "the way you look, as a hit would.");
            kit[3] = stack(Material.WOOL);
            kit[4] = stack(Material.SANDSTONE);
            kit[5] = stack(Material.STAINED_CLAY, 14);
            kit[6] = stack(Material.WOOD_STEP);
            kit[7] = stack(Material.LADDER);
            kit[8] = named(Material.BOOK, 1, 0, EDITOR_ITEM, ChatColor.GRAY + "Test, name and publish your course.");
            kit[9] = stack(Material.WOOD);
            kit[10] = stack(Material.ENDER_STONE);
            kit[11] = stack(Material.GLASS);
            kit[12] = stack(Material.STAINED_GLASS, 3);
            kit[13] = stack(Material.SLIME_BLOCK);
            kit[14] = stack(Material.WOOL, 14);
            kit[15] = stack(Material.WOOL, 11);
            kit[16] = stack(Material.WOOL, 5);
            kit[17] = stack(Material.WOOL, 4);
            kit[18] = stack(Material.STAINED_CLAY, 0);
            kit[19] = stack(Material.STAINED_CLAY, 11);
            kit[20] = stack(Material.STAINED_GLASS, 14);
            return kit;
        }
        kit[0] = course.kind == PlayerCourse.Kind.BRIDGE ? stack(Material.WOOL) : new ItemStack(Material.WOOL, course.blocks);
        kit[4] = state == State.TEST ? named(Material.BOOK, 1, 0, EDITOR_ITEM, ChatColor.GRAY + "Back to the editor, publish.")
                : named(Material.BOOK, 1, 0, BOOK_ITEM, ChatColor.GRAY + "The courses of the players, the editor.");
        return kit;
    }

    /** The kit of the state, as it is (no kit of the lobby: it changes with the state and the course). */
    @Override
    void giveKit(Player player) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(null);
        inventory.setContents(kit());
        afterKit(player);
        player.updateInventory();
    }

    /** Blocks without end in the editor and on a bridge course; a clutch course gives its blocks once. */
    @Override
    boolean refills() {
        return state == State.EDIT || course.kind == PlayerCourse.Kind.BRIDGE;
    }

    /** Playing: the compass, the dyes (a list of several), the blaze rod; testing: the blaze rod; in the editor: the book only. */
    @Override
    Set<Control> present() {
        Set<Control> present = EnumSet.noneOf(Control.class);
        if (state == State.PLAY) {
            present.add(Control.TRAININGS);
            if (list.size() > 1) {
                present.add(Control.PREVIOUS);
                present.add(Control.NEXT);
            }
        }
        if (state != State.EDIT) {
            present.add(Control.RESTART);
        }
        return present;
    }

    /** The dyes name the course played and the next (or the one before). */
    @Override
    ItemStack item(Control control) {
        if ((control == Control.PREVIOUS || control == Control.NEXT) && !list.isEmpty() && entry != null) {
            boolean next = control == Control.NEXT;
            PlayerCourses.Entry other = store.get(list.get(Math.floorMod(index + (next ? 1 : -1), list.size())));
            String now = ChatColor.GRAY + "Now: " + ChatColor.WHITE + entry.name();
            String then = ChatColor.GRAY + (next ? "Next: " : "Before: ") + ChatColor.WHITE + (other == null ? "-" : other.name());
            return next ? named(Material.INK_SACK, Math.min(64, index + 1), GREEN_DYE, NEXT_ITEM, now, then)
                    : named(Material.INK_SACK, 1, RED_DYE, PREVIOUS_ITEM, now, then);
        }
        return super.item(control);
    }

    /** The green dye: the next course of the list; the red one: the one before. */
    @Override
    void nextLevel(Player player, int by) {
        if (state != State.PLAY || list.size() < 2) {
            return;
        }
        List<Integer> ids = new ArrayList<>(list);
        if (!play(ids, Math.floorMod(index + by, ids.size()))) {
            playRotation();
        }
        sound(player, Sound.CLICK, by > 0 ? 1.4f : 0.9f);
        announce(player);
        startRound();
    }

    /** No settings menu here: what would open it opens the menu of the state. */
    @Override
    void openSettings(Player player) {
        openMenu(player);
    }

    // --- Blocks ---------------------------------------------------------------------------------

    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        int x = block.getX() - arena.centreX();
        int y = block.getY() - arena.floorY();
        int z = block.getZ() - arena.centreZ();
        if (!block.getWorld().equals(arena.world()) || !PlayerCourse.inBox(x, y, z)) {
            if (state == State.EDIT) {
                player.sendMessage(ChatColor.RED + "Out of the box of the course: " + PlayerCourse.RADIUS + " blocks around, "
                        + PlayerCourse.BELOW + " down, " + PlayerCourse.ABOVE + " up.");
            }
            return false;
        }
        if (state != State.EDIT) {
            return !done;
        }
        String problem = course.check(new PlayerCourse.Piece(x, y, z, block.getType(), 0));
        if (problem != null) {
            player.sendMessage(ChatColor.RED + problem);
            return false;
        }
        return true;
    }

    @Override
    @SuppressWarnings("deprecation") // Block#getData: the data of the block placed (a slab, a ladder...)
    void placed(Player player, Block block) {
        if (state != State.EDIT) {
            placedBlocks++;
            if (started == 0) {
                started = now();
            }
            return;
        }
        int x = block.getX() - arena.centreX();
        int y = block.getY() - arena.floorY();
        int z = block.getZ() - arena.centreZ();
        Material type = block.getType();
        int data = type == PlayerCourse.START || type == PlayerCourse.HIT ? PlayerCourse.wayOf(player.getLocation().getYaw())
                : block.getData();
        // a second start is refused by canPlace (PlayerCourse#check): this one is the only one, or the same place again
        course.put(new PlayerCourse.Piece(x, y, z, type, data));
        edited();
    }

    /** In the editor a left click takes blocks away, not the pickaxe. */
    @Override
    boolean canBreak(Player player, Block block) {
        return state != State.EDIT && super.canBreak(player, block);
    }

    /** This block of the arena is air again (and comes back as it was at the restore), with no update around it. */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: no physics, a ladder beside stays
    private void clear(Block block) {
        block.setTypeIdAndData(0, (byte) 0, false);
        arena.removed(block);
    }

    /** The draft changed: tested no more, written with the next save. */
    private void edited() {
        verified = false;
        confirmClear = false;
        store.changed();
        sidebars();
    }

    @Override
    void use(Player player, PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        boolean right = event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK;
        if (right && isNamed(item, Material.BOOK, BOOK_ITEM)) {
            event.setCancelled(true);
            openCourses(player);
            return;
        }
        if (right && isNamed(item, Material.BOOK, EDITOR_ITEM)) {
            event.setCancelled(true);
            openEditor(player);
            return;
        }
        if (state == State.EDIT && event.getAction() == Action.LEFT_CLICK_BLOCK && event.getClickedBlock() != null) {
            event.setCancelled(true);
            Block block = event.getClickedBlock();
            if (course.remove(block.getX() - arena.centreX(), block.getY() - arena.floorY(), block.getZ() - arena.centreZ()) != null) {
                clear(block);
                sound(player, Sound.ITEM_PICKUP, 1.2f);
                edited();
            }
        }
    }

    // --- The run --------------------------------------------------------------------------------

    /** True once the player is off the column of the start block. */
    private boolean leftStart(Location at) {
        PlayerCourse.Piece start = course.start();
        return start == null || at.getBlockX() != arena.centreX() + start.x || at.getBlockZ() != arena.centreZ() + start.z;
    }

    @Override
    void moved(Player player, Location from, Location to) {
        if (state != State.EDIT) {
            return;
        }
        double[] at = arena.offset(to);
        int out = PlayerCourse.RADIUS + BOX_MARGIN;
        if (Math.abs(at[0]) > out || Math.abs(at[2]) > out || at[1] > PlayerCourse.ABOVE + BOX_MARGIN) {
            backToStart(player);
            player.sendMessage(ChatColor.RED + "Stay in the box of the course: " + PlayerCourse.RADIUS + " blocks around.");
        }
    }

    /**
     * Each tick of a run: the time starts once off the start; standing on a gold block of the course
     * ends the run, on a redstone one hits (once each).
     */
    @Override
    void tick() {
        Player player = player();
        if (player == null || state == State.EDIT || done || course == null) {
            return;
        }
        Location at = player.getLocation();
        if (started == 0 && leftStart(at)) {
            started = now();
        }
        if (onGround(player)) {
            PlayerCourse.Piece finish = null;
            PlayerCourse.Piece hit = null;
            for (double dx = -0.3; dx <= 0.31; dx += 0.3) {
                for (double dz = -0.3; dz <= 0.31; dz += 0.3) {
                    Block under = at.clone().add(dx, -0.05, dz).getBlock();
                    if (arena.isPlaced(under)) {
                        continue;
                    }
                    int x = under.getX() - arena.centreX();
                    int y = under.getY() - arena.floorY();
                    int z = under.getZ() - arena.centreZ();
                    PlayerCourse.Piece piece = course.at(x, y, z);
                    if (piece != null && piece.type == PlayerCourse.FINISH) {
                        finish = piece;
                    } else if (piece != null && piece.type == PlayerCourse.HIT && hitsUsed.add(PlayerCourse.key(x, y, z))
                            && hit == null) {
                        hit = piece;
                    }
                }
            }
            if (finish != null) {
                if (started == 0) {
                    started = now();
                }
                finished(player);
                return;
            }
            if (hit != null) {
                thrown(player, hit);
            }
        }
        refresh();
    }

    /** A hit block: the throw of a hit of Clutch training with its default knockback, the way the block's maker looked. */
    private static void thrown(Player player, PlayerCourse.Piece hit) {
        double[] way = PlayerCourse.direction(hit.data);
        double[] thrown = ClutchTraining.throwOf(HIT_KNOCKBACK, false);
        player.setVelocity(new Vector(way[0] * thrown[0], thrown[1], way[1] * thrown[0]));
        player.playEffect(EntityEffect.HURT);
        sound(player, Sound.HURT_FLESH, 1f);
    }

    private void finished(Player player) {
        done = true;
        finishedIn = Math.max(1L, now() - started);
        title(player, ChatColor.GREEN + "" + ChatColor.BOLD + "FINISH!", ChatColor.GRAY + time(finishedIn) + " s");
        sound(player, Sound.FIREWORK_LAUNCH, 1f);
        if (state == State.TEST) {
            tested(player, finishedIn);
        } else {
            played(player, finishedIn);
        }
        sidebars();
        again(AFTER_FINISH);
    }

    /** A course finished: the player's best kept, their place, a vote asked of those who have not voted yet. */
    private void played(Player player, long ms) {
        succeeded(me);
        last = time(ms) + " s";
        if (host.plugin().lobby().inOwnerToolGame(me)) {
            player.sendMessage(ChatColor.GRAY + "Finished in " + time(ms) + " s (not counted: an Owner tool is on)");
            return;
        }
        PlayerCourses.Finish finish = store.finished(entry.id, me, player.getName(), ms);
        if (finish == null) {
            player.sendMessage(ChatColor.GREEN + "Finished in " + ChatColor.WHITE + time(ms) + " s" + ChatColor.GRAY
                    + " (this course was taken away: no time kept)");
            return;
        }
        String place = ChatColor.GRAY + " (#" + finish.rank + " of " + entry.bests.size() + ")";
        if (finish.best && finish.rank == 1 && entry.bests.size() > 1) {
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Best time of the course! " + ChatColor.WHITE + time(ms) + " s");
            sound(player, Sound.LEVEL_UP, 1.2f);
        } else if (finish.first) {
            player.sendMessage(ChatColor.GREEN + "First finish: " + ChatColor.WHITE + time(ms) + " s" + place);
            sound(player, Sound.ORB_PICKUP, 1f);
        } else if (finish.best) {
            player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "New personal best! " + ChatColor.WHITE + time(ms) + " s"
                    + ChatColor.GRAY + " (before: " + time(finish.before) + " s)" + place);
            sound(player, Sound.LEVEL_UP, 1f);
        } else {
            player.sendMessage(ChatColor.GREEN + time(ms) + " s" + ChatColor.GRAY + " (your best: " + time(finish.before) + " s)" + place);
            sound(player, Sound.ORB_PICKUP, 1f);
        }
        host.plugin().lobby().trainingScored(player, mode.id(), finish.best && !finish.first);
        if (!entry.example() && !me.equals(entry.author) && !entry.votes.containsKey(me)) {
            tellraw(player, "[\"\",{\"text\":\"" + escape(ChatColor.GRAY + "Did you like " + ChatColor.WHITE + entry.name()
                    + ChatColor.GRAY + "? ") + "\"}," + button(ChatColor.GREEN + "" + ChatColor.BOLD + "[Like]",
                    "/course vote " + entry.id + " like", "Like this course") + ",{\"text\":\" \"},"
                    + button(ChatColor.RED + "" + ChatColor.BOLD + "[Dislike]", "/course vote " + entry.id + " dislike",
                    "Dislike this course") + "]");
        }
    }

    /** The draft finished in a test: it may be published (unless too short). */
    private void tested(Player player, long ms) {
        succeeded(me);
        if (host.plugin().lobby().inOwnerToolGame(me)) {
            player.sendMessage(ChatColor.GRAY + "Finished in " + time(ms) + " s (not counted: an Owner tool is on; test it without it)");
            return;
        }
        if (ms < LEAST_RUN_MS) {
            player.sendMessage(ChatColor.RED + "Finished in " + time(ms) + " s: too short. A course takes " + LEAST_RUN_MS / 1000
                    + " seconds at least.");
            return;
        }
        verified = true;
        testedIn = ms;
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "Your course works! " + ChatColor.WHITE + time(ms) + " s"
                + ChatColor.GRAY + ". " + (course.name == null ? "Name it (/course name <name>), then publish it from the book."
                : "Publish it from the book."));
        sound(player, Sound.LEVEL_UP, 1f);
    }

    @Override
    void fell(Player player) {
        if (state == State.EDIT || done) {
            backToStart(player);
            return;
        }
        failed("You fell.");
    }

    // --- The sidebar ----------------------------------------------------------------------------

    private static String mark(boolean ok) {
        return ok ? ChatColor.GREEN + "✔" : ChatColor.RED + "✖";
    }

    private boolean hasFinish() {
        for (PlayerCourse.Piece piece : course.pieces()) {
            if (piece.type == PlayerCourse.FINISH) {
                return true;
            }
        }
        return false;
    }

    @Override
    void trainingLines(List<String> lines) {
        if (state == State.EDIT) {
            lines.add(ChatColor.WHITE + "Kind: " + ChatColor.GREEN + (course.kind == PlayerCourse.Kind.BRIDGE ? "Bridge"
                    : "Clutch, " + course.blocks + " blocks"));
            lines.add(ChatColor.WHITE + "Blocks: " + ChatColor.GREEN + course.size() + ChatColor.GRAY + "/" + PlayerCourse.MOST_PIECES);
            lines.add(ChatColor.WHITE + "Start: " + mark(course.start() != null) + ChatColor.WHITE + "  Finish: " + mark(hasFinish()));
            lines.add(ChatColor.WHITE + "Tested: " + (verified ? mark(true) + " " + ChatColor.WHITE + time(testedIn) + " s" : mark(false)));
            return;
        }
        long elapsed = done ? finishedIn : started == 0 ? 0 : now() - started;
        lines.add(ChatColor.WHITE + "Time: " + ChatColor.GREEN + time(elapsed) + " s");
        if (course.kind == PlayerCourse.Kind.CLUTCH) {
            lines.add(ChatColor.WHITE + "Blocks: " + ChatColor.GREEN + Math.max(0, course.blocks - placedBlocks) + ChatColor.GRAY + "/"
                    + course.blocks);
        } else {
            lines.add(ChatColor.WHITE + "Placed: " + ChatColor.GREEN + placedBlocks);
        }
    }

    /**
     * Playing: the course and its maker, the run, the top 3 of the course, the player's best, the
     * likes and the ping. In the editor: the draft and the courses published. Testing: the run.
     */
    @Override
    List<String> sidebar(UUID viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(Duel.cut(mode.name()));
        String name = course == null || course.name == null ? ChatColor.GRAY + "No name yet" : ChatColor.GREEN + course.name;
        lines.add(Duel.cut(ChatColor.WHITE + (state == State.EDIT ? "Editing: " : state == State.TEST ? "Testing: " : "Course: ") + name));
        if (state == State.PLAY) {
            lines.add(Duel.cut(ChatColor.WHITE + "By: " + ChatColor.GRAY + entry.authorName));
        }
        lines.add("");
        trainingLines(lines);
        lines.add("");
        Player player = Bukkit.getPlayer(viewer);
        String ping = ChatColor.WHITE + "Ping: " + (player == null ? ChatColor.GRAY + "-" : Ping.text(player));
        if (state == State.PLAY) {
            List<Map.Entry<UUID, PlayerCourses.Best>> ranked = entry.ranked();
            for (int i = 0; i < 3 && i < ranked.size(); i++) {
                PlayerCourses.Best best = ranked.get(i).getValue();
                lines.add(Duel.cut(PODIUM[i] + "#" + (i + 1) + " " + (ranked.get(i).getKey().equals(me) ? ChatColor.GREEN : ChatColor.WHITE)
                        + best.name + " " + ChatColor.GRAY + time(best.ms)));
            }
            if (ranked.isEmpty()) {
                lines.add(ChatColor.GRAY + "No time yet: be the first!");
            }
            PlayerCourses.Best mine = entry.bests.get(me);
            lines.add(Duel.cut(ChatColor.WHITE + "You: " + (mine == null ? ChatColor.GRAY + "no time"
                    : ChatColor.GREEN + time(mine.ms) + " s" + ChatColor.GRAY + " (#" + entry.rankOf(me) + ")")));
            lines.add(Duel.cut((entry.example() ? "" : ChatColor.GREEN + "▲" + entry.likes() + " " + ChatColor.RED + "▼"
                    + entry.dislikes() + ChatColor.DARK_GRAY + " | ") + ping));
        } else if (state == State.EDIT) {
            lines.add(Duel.cut(ChatColor.WHITE + "Published: " + ChatColor.GREEN + store.countOf(me) + ChatColor.GRAY + "/"
                    + PlayerCourses.MOST_PER_PLAYER));
            lines.add(Duel.cut(ping));
        } else {
            lines.add(Duel.cut(ping));
        }
        return fitHead(lines);
    }

    // --- The menus ------------------------------------------------------------------------------

    /** The menu of the state: the courses while playing, the editor's otherwise (/course, the book). */
    void openMenu(Player player) {
        if (state == State.PLAY) {
            openCourses(player);
        } else {
            openEditor(player);
        }
    }

    void openCourses(Player player) {
        player.openInventory(new GameMenu(this, "Courses", coursesItems()).getInventory());
    }

    void openEditor(Player player) {
        confirmClear = false;
        player.openInventory(new GameMenu(this, "Course editor", editorItems()).getInventory());
    }

    /** The menu open, its items as they are now (a tab, a page, a setting changed). */
    private void refreshMenu(Player player, ItemStack[] items) {
        Inventory open = player.getOpenInventory().getTopInventory();
        if (open.getHolder() instanceof GameMenu && ((GameMenu) open.getHolder()).game == this && open.getSize() == items.length) {
            open.setContents(items);
        }
    }

    @Override
    void menuClick(Player player, int slot) {
        int size = player.getOpenInventory().getTopInventory().getSize();
        if (size == COURSES_SIZE) {
            coursesClick(player, slot);
        } else if (size == EDITOR_SIZE) {
            editorClick(player, slot);
        }
    }

    private List<PlayerCourses.Entry> shown(Tab which) {
        switch (which) {
            case NEWEST:
                return store.newest();
            case BEST:
                return store.best();
            case MINE:
                return store.of(me);
            default:
                return rotation();
        }
    }

    ItemStack[] coursesItems() {
        ItemStack[] items = new ItemStack[COURSES_SIZE];
        items[Tab.ROTATION.ordinal()] = tabItem(Tab.ROTATION, Material.NETHER_STAR, "Rotation of the week", "The "
                + PlayerCourses.ROTATION + " most liked courses, chosen", "on Monday from the votes of the week before.");
        items[Tab.NEWEST.ordinal()] = tabItem(Tab.NEWEST, Material.WATCH, "Newest", "The courses published last.");
        items[Tab.BEST.ordinal()] = tabItem(Tab.BEST, Material.DIAMOND, "Most liked", "The courses with the most likes",
                "(less their dislikes).");
        items[Tab.MINE.ordinal()] = tabItem(Tab.MINE, Material.BOOK_AND_QUILL, "My courses", "Your courses published: "
                + store.countOf(me) + "/" + PlayerCourses.MOST_PER_PLAYER + ".");
        items[INFO] = named(Material.PAPER, 1, 0, ChatColor.YELLOW + "How it works",
                ChatColor.GRAY + "Build a bridge or clutch course in the editor,",
                ChatColor.GRAY + "finish it once, then publish it.",
                ChatColor.GRAY + "After a finish, the players vote:",
                ChatColor.GRAY + "the most liked go into the rotation of the week.");
        PlayerCourse draft = store.draft(me);
        items[CREATE] = named(Material.WORKBENCH, 1, 0, ChatColor.GREEN + (draft == null ? "Create a course" : "Edit your course"),
                ChatColor.GRAY + (draft == null ? "A new course, from a start block."
                        : "Your draft: " + draft.size() + " blocks" + (draft.name == null ? "" : ", \"" + draft.name + "\"") + "."),
                "", ChatColor.YELLOW + "Click: open the editor");
        items[CLOSE] = named(Material.BARRIER, 1, 0, ChatColor.RED + "Close");
        List<PlayerCourses.Entry> shown = shown(tab);
        int pages = Math.max(1, (shown.size() + PAGE - 1) / PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        shownIds.clear();
        for (int i = 0; i < PAGE && page * PAGE + i < shown.size(); i++) {
            PlayerCourses.Entry course = shown.get(page * PAGE + i);
            items[FIRST_COURSE + i] = courseItem(course);
            shownIds.add(course.id);
        }
        if (shown.isEmpty()) {
            items[EMPTY] = named(Material.STAINED_GLASS_PANE, 1, 7, ChatColor.GRAY + "No course here yet",
                    ChatColor.GRAY + (tab == Tab.MINE ? "Create one: the workbench, above." : "Be the first: the workbench, above."));
        }
        if (page > 0) {
            items[PREVIOUS_PAGE] = named(Material.ARROW, 1, 0, ChatColor.YELLOW + "Previous page");
        }
        if (pages > 1) {
            items[PAGE_INFO] = named(Material.PAPER, Math.min(64, page + 1), 0, ChatColor.GRAY + "Page " + (page + 1) + "/" + pages);
        }
        if (page < pages - 1) {
            items[NEXT_PAGE] = named(Material.ARROW, 1, 0, ChatColor.YELLOW + "Next page");
        }
        return items;
    }

    private ItemStack tabItem(Tab which, Material icon, String name, String... about) {
        List<String> lore = new ArrayList<>();
        for (String line : about) {
            lore.add(ChatColor.GRAY + line);
        }
        lore.add("");
        lore.add(which == tab ? ChatColor.GREEN + "Shown below" : ChatColor.YELLOW + "Click: show them");
        return named(icon, 1, 0, (which == tab ? ChatColor.GREEN : ChatColor.WHITE) + name, lore.toArray(new String[0]));
    }

    private ItemStack courseItem(PlayerCourses.Entry shown) {
        boolean bridge = shown.course.kind == PlayerCourse.Kind.BRIDGE;
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "By " + ChatColor.WHITE + shown.authorName);
        lore.add(ChatColor.GRAY + (bridge ? "Bridge" : "Clutch: " + ChatColor.WHITE + shown.course.blocks + ChatColor.GRAY
                + (shown.course.blocks == 1 ? " block" : " blocks")));
        if (!shown.example()) {
            lore.add(ChatColor.GREEN + "▲ " + shown.likes() + "   " + ChatColor.RED + "▼ " + shown.dislikes());
        }
        int finishers = shown.bests.size();
        lore.add(ChatColor.GRAY + "Finished by " + ChatColor.WHITE + finishers + ChatColor.GRAY + (finishers == 1 ? " player" : " players"));
        List<Map.Entry<UUID, PlayerCourses.Best>> ranked = shown.ranked();
        if (!ranked.isEmpty()) {
            PlayerCourses.Best best = ranked.get(0).getValue();
            lore.add(ChatColor.GRAY + "Best: " + ChatColor.WHITE + time(best.ms) + " s " + ChatColor.GRAY + "(" + best.name + ")");
        }
        PlayerCourses.Best mine = shown.bests.get(me);
        lore.add(mine == null ? ChatColor.GRAY + "You: not finished yet" : ChatColor.GRAY + "You: " + ChatColor.GREEN + time(mine.ms)
                + " s" + ChatColor.GRAY + " (#" + shown.rankOf(me) + ")");
        lore.add("");
        if (state == State.PLAY && entry != null && entry.id == shown.id) {
            lore.add(ChatColor.GREEN + "Playing now");
        }
        lore.add(ChatColor.YELLOW + "Click: play it");
        if (tab == Tab.MINE) {
            lore.add(ChatColor.DARK_GRAY + "Remove it: /course remove " + shown.id);
        }
        String title = ChatColor.AQUA + shown.name() + (shown.example() ? ChatColor.GRAY + " (Rago)" : ChatColor.DARK_GRAY + " #" + shown.id);
        return named(bridge ? Material.WOOL : Material.FEATHER, 1, 0, title, lore.toArray(new String[0]));
    }

    private void coursesClick(Player player, int slot) {
        Tab[] tabs = Tab.values();
        if (slot >= 0 && slot < tabs.length) {
            tab = tabs[slot];
            page = 0;
            sound(player, Sound.CLICK, 1.2f);
            refreshMenu(player, coursesItems());
            return;
        }
        if (slot == CREATE) {
            edit(player);
            return;
        }
        if (slot == CLOSE) {
            player.closeInventory();
            return;
        }
        if (slot == PREVIOUS_PAGE || slot == NEXT_PAGE) {
            page += slot == NEXT_PAGE ? 1 : -1;
            sound(player, Sound.CLICK, 1.2f);
            refreshMenu(player, coursesItems());
            return;
        }
        int at = slot - FIRST_COURSE;
        if (at >= 0 && at < PAGE && at < shownIds.size()) {
            // the whole list of the tab: the dyes go through it
            List<Integer> all = ids(shown(tab));
            int place = all.indexOf(shownIds.get(at));
            if (place < 0 || !play(all, place)) {
                player.sendMessage(ChatColor.RED + "This course is not there anymore.");
                refreshMenu(player, coursesItems());
                return;
            }
            player.closeInventory();
            announce(player);
            startRound();
        }
    }

    /** The editor with the player's draft (a new one from a start block if they have none). */
    private void edit(Player player) {
        PlayerCourse draft = store.draft(me);
        course = draft == null ? store.newDraft(me) : draft;
        entry = null;
        verified = false;
        state = State.EDIT;
        player.closeInventory();
        announce(player);
        startRound();
    }

    ItemStack[] editorItems() {
        ItemStack[] items = new ItemStack[EDITOR_SIZE];
        boolean editing = state == State.EDIT;
        boolean clutch = course.kind == PlayerCourse.Kind.CLUTCH;
        if (editing) {
            items[KIND] = named(clutch ? Material.FEATHER : Material.WOOL, 1, 0, ChatColor.YELLOW + "Kind: " + ChatColor.WHITE
                    + (clutch ? "Clutch" : "Bridge"), ChatColor.GRAY + "Bridge: blocks without end, the fastest wins.",
                    ChatColor.GRAY + "Clutch: a few blocks, given once.", "", ChatColor.YELLOW + "Click: switch");
            if (clutch) {
                items[LESS] = named(Material.STAINED_GLASS_PANE, 1, RED_PANE, ChatColor.RED + "- 1 block");
                items[BLOCKS] = named(Material.WOOL, course.blocks, 0, ChatColor.YELLOW + "Blocks given: " + ChatColor.WHITE + course.blocks,
                        ChatColor.GRAY + "From " + PlayerCourse.LEAST_BLOCKS + " to " + PlayerCourse.MOST_BLOCKS + ".");
                items[MORE] = named(Material.STAINED_GLASS_PANE, 1, GREEN_PANE, ChatColor.GREEN + "+ 1 block");
            }
        }
        items[NAME] = named(Material.NAME_TAG, 1, 0, ChatColor.YELLOW + "Name: " + (course.name == null ? ChatColor.GRAY + "none yet"
                : ChatColor.WHITE + course.name), ChatColor.GRAY + "From " + PlayerCourse.NAME_LEAST + " to " + PlayerCourse.NAME_MOST
                + " letters.", "", ChatColor.YELLOW + "Click, then type " + ChatColor.WHITE + "/course name <name>");
        if (editing) {
            List<String> problems = course.problems();
            List<String> lore = new ArrayList<>();
            if (problems.isEmpty()) {
                lore.add(ChatColor.GRAY + "Finish it once from the start:");
                lore.add(ChatColor.GRAY + "then you can publish it.");
                lore.add("");
                lore.add(ChatColor.YELLOW + "Click: test it");
            } else {
                for (String problem : problems) {
                    lore.add(ChatColor.RED + problem);
                }
            }
            items[TEST] = named(Material.GOLD_BOOTS, 1, 0, (problems.isEmpty() ? ChatColor.GREEN : ChatColor.RED) + "Test your course",
                    lore.toArray(new String[0]));
        } else {
            items[TEST] = named(Material.WOOD_DOOR, 1, 0, ChatColor.YELLOW + "Back to the editor", ChatColor.GRAY + "Change your course again.");
        }
        int published = store.countOf(me);
        items[PUBLISH] = named(Material.EMERALD, 1, 0, ChatColor.GREEN + "Publish",
                mark(course.name != null) + ChatColor.GRAY + " A name",
                mark(verified) + ChatColor.GRAY + " Finished in a test" + (verified ? " (" + time(testedIn) + " s)" : ""),
                mark(published < PlayerCourses.MOST_PER_PLAYER) + ChatColor.GRAY + " " + published + "/"
                        + PlayerCourses.MOST_PER_PLAYER + " courses published",
                "", ChatColor.YELLOW + "Click: publish it");
        items[HELP] = named(Material.PAPER, 1, 0, ChatColor.YELLOW + "The blocks",
                ChatColor.GREEN + "Emerald" + ChatColor.GRAY + ": the start, facing the way you look",
                ChatColor.GOLD + "Gold" + ChatColor.GRAY + ": the finish (stand on it)",
                ChatColor.RED + "Redstone" + ChatColor.GRAY + ": a hit, the way you look",
                ChatColor.GRAY + "The others: the course itself.",
                ChatColor.GRAY + "Left click: take a block away.",
                ChatColor.GRAY + "Double jump: fly, " + PlayerCourse.RADIUS + " blocks around at most.");
        if (editing) {
            items[CLEAR] = confirmClear ? named(Material.TNT, 1, 0, ChatColor.RED + "" + ChatColor.BOLD + "Click again to clear it all",
                    ChatColor.GRAY + "Every block goes: back to a start.")
                    : named(Material.TNT, 1, 0, ChatColor.RED + "Clear the course", ChatColor.GRAY + "Start again from a start block.", "",
                    ChatColor.YELLOW + "Click twice: clear");
        }
        items[LEAVE] = named(Material.IRON_DOOR, 1, 0, ChatColor.RED + "Leave the editor", ChatColor.GRAY + "Your draft is kept: the",
                ChatColor.GRAY + "workbench of the courses brings it back.");
        return items;
    }

    private void editorClick(Player player, int slot) {
        boolean editing = state == State.EDIT;
        switch (slot) {
            case KIND:
                if (editing) {
                    course.kind = course.kind == PlayerCourse.Kind.BRIDGE ? PlayerCourse.Kind.CLUTCH : PlayerCourse.Kind.BRIDGE;
                    edited();
                    sound(player, Sound.CLICK, 1.2f);
                    refreshMenu(player, editorItems());
                }
                return;
            case LESS:
            case MORE:
                if (editing && course.kind == PlayerCourse.Kind.CLUTCH) {
                    int next = Math.max(PlayerCourse.LEAST_BLOCKS, Math.min(PlayerCourse.MOST_BLOCKS, course.blocks + (slot == MORE ? 1 : -1)));
                    if (next != course.blocks) {
                        course.blocks = next;
                        edited();
                        sound(player, Sound.CLICK, slot == MORE ? 1.4f : 0.9f);
                        refreshMenu(player, editorItems());
                    }
                }
                return;
            case NAME:
                player.closeInventory();
                tellraw(player, "{\"text\":\"" + escape(ChatColor.GRAY + "Name your course: " + ChatColor.YELLOW + "[click here]"
                        + ChatColor.GRAY + ", then type its name after /course name.") + "\",\"clickEvent\":{\"action\":"
                        + "\"suggest_command\",\"value\":\"/course name \"}}");
                return;
            case TEST:
                if (editing) {
                    test(player);
                } else {
                    backToEditor(player);
                }
                return;
            case PUBLISH:
                publish(player);
                return;
            case CLEAR:
                if (!editing) {
                    return;
                }
                if (!confirmClear) {
                    confirmClear = true;
                    sound(player, Sound.NOTE_PLING, 0.8f);
                    refreshMenu(player, editorItems());
                    return;
                }
                confirmClear = false;
                course = store.newDraft(me);
                verified = false;
                player.closeInventory();
                player.sendMessage(ChatColor.YELLOW + "Course cleared: back to a start block.");
                startRound();
                return;
            case LEAVE:
                player.closeInventory();
                playRotation();
                announce(player);
                startRound();
                return;
            default:
        }
    }

    private void test(Player player) {
        List<String> problems = course.problems();
        if (!problems.isEmpty()) {
            for (String problem : problems) {
                player.sendMessage(ChatColor.RED + problem);
            }
            sound(player, Sound.VILLAGER_NO, 1f);
            return;
        }
        player.closeInventory();
        state = State.TEST;
        announce(player);
        startRound();
    }

    private void backToEditor(Player player) {
        PlayerCourse draft = store.draft(me);
        if (draft != course) {
            // the draft is not this one anymore (published, cleared elsewhere): the one there is
            course = draft == null ? store.newDraft(me) : draft;
            verified = false;
        }
        player.closeInventory();
        state = State.EDIT;
        announce(player);
        startRound();
    }

    /** Publishes the draft: named, finished in a test as it is, under the most courses of a player. */
    private void publish(Player player) {
        String missing = course.name == null ? "Name it first: /course name <name>"
                : !verified ? "Test it first: finish it once from the start (the boots, in this menu)."
                : store.countOf(me) >= PlayerCourses.MOST_PER_PLAYER ? "You have " + PlayerCourses.MOST_PER_PLAYER
                        + " courses published: remove one first (/course remove <number>)."
                : null;
        if (missing != null) {
            player.sendMessage(ChatColor.RED + missing);
            sound(player, Sound.VILLAGER_NO, 1f);
            return;
        }
        PlayerCourses.Entry published = store.publish(me, player.getName(), course, testedIn, System.currentTimeMillis());
        player.closeInventory();
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + "Published! " + ChatColor.WHITE + published.name() + ChatColor.GRAY
                + " (#" + published.id + ") is open to everyone now. The players vote on it after a finish, and the most liked go "
                + "into the rotation of the week.");
        sound(player, Sound.LEVEL_UP, 1f);
        tab = Tab.MINE;
        List<Integer> mine = ids(store.of(me));
        play(mine, mine.indexOf(published.id));
        startRound();
    }

    /** /course name: names the draft (in the editor or its test). */
    void rename(Player player, String typed) {
        if (state == State.PLAY) {
            player.sendMessage(ChatColor.RED + "Name your course in the editor: the book, then the workbench.");
            return;
        }
        String name = PlayerCourse.cleanName(typed);
        String problem = PlayerCourse.nameProblem(name);
        if (problem != null) {
            player.sendMessage(ChatColor.RED + problem);
            return;
        }
        course.name = name;
        store.changed();
        sidebars();
        player.sendMessage(ChatColor.GREEN + "Your course is named " + ChatColor.WHITE + name + ChatColor.GREEN + ".");
    }

    // --- Chat with clicks -----------------------------------------------------------------------

    /** A line of JSON text to this player (tellraw: clicks in the chat). */
    static void tellraw(Player player, String json) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + player.getName() + " " + json);
    }

    /** A word of a JSON line that runs this command when clicked. */
    static String button(String text, String command, String hover) {
        return "{\"text\":\"" + escape(text) + "\",\"clickEvent\":{\"action\":\"run_command\",\"value\":\"" + escape(command)
                + "\"},\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"" + escape(hover) + "\"}}";
    }

    /** A text in a JSON string: its quotes and backslashes escaped, no character under the space. */
    static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c >= ' ') {
                out.append(c);
            }
        }
        return out.toString();
    }
}
