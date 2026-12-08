package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Bed Rush, the timed bridge on the Bed Wars maps of four teams (Abel, 6/12: « Nouveau Mod dans
 * bridge Training : Sur des maps bedwars 4s, cassé le lit adverse le plus rapidement en
 * bridgant »): from the spawn of the red base, bridge to the base across the map (Abel, 8/12:
 * « Doit casser le lit de la team opposé en face »), through the middle, and break its bed, as fast
 * as possible, as in a real game. Each player plays alone on a copy of the map of his own, copied
 * into the zones of the mode from the start of the server. With several maps, he chooses the map in
 * the menu of the maps of the mode (in the lobby, or with the map of his hotbar), and each map has
 * its own board of records: the variant of a game is its map. No block goes above the build limit of the
 * map (its bedwars.yml). The time runs from the first step (or the first block) to the bed broken.
 */
final class BedRush extends Training {

    static final String MODE_ID = "bridge-chrono-bed-rush";
    static final String TITLE = "Timed bridge: Bed Rush";
    /**
     * The maps of the mode, a board of records each, in the order of /records (Abel, 8/12: « Uniquement
     * la map DreamGroove et aquarium »; DreamGroove once the server has it). The records of the 17
     * other maps of 6/12 stay in the records file, out of /records.
     */
    static final String[] MAPS = {"Aquarium"};
    /** Ticks from the bed broken back to the spawn. */
    static final long AFTER_FINISH = 40L;
    /** The zones of the players are this far apart, as those of the timed bridge on a map: no one sees another copy. */
    static final int SPACING = MapBridgeTraining.SPACING;
    /** How far from the spawn (horizontally, in blocks) the first step starts the time. */
    static final double FIRST_STEP = 0.3;
    static final String MAP_ITEM = ChatColor.AQUA + "" + ChatColor.BOLD + "Change map";
    /** The slot of the map in the kit: next to the controls (the compass, the blaze rod). */
    static final int MAP_SLOT = 6;

    /** The variant of a game on this map: its board of records, a time. */
    static Variant variantOf(String map) {
        return new Variant(map.toLowerCase(Locale.ROOT), map, true, "");
    }

    /** The map of a board of records of the mode, or null for a board of another mode. */
    static String mapOf(RecordCatalog.Board board) {
        return MODE_ID.equals(board.modeId) ? board.variant.label : null;
    }

    /**
     * What is wrong with a map of the mode (as a map of the timed bridge on a map, and the bed to
     * break), or null.
     */
    static String check(Map<?, ?> entry) {
        String problem = MapBridgeTraining.check(entry);
        if (problem != null) {
            return problem;
        }
        int[] bed = RagoPractice.numbers(entry.get("lit-cible"), 3);
        if (bed == null) {
            return "lit-cible: x, y, z of a block of the bed to break (the bed of the team across in the bedwars.yml)";
        }
        int[] zone = RagoPractice.numbers(entry.get("zone"), 6);
        for (int i = 0; i < 3; i++) {
            if (bed[i] < Math.min(zone[i], zone[i + 3]) || bed[i] > Math.max(zone[i], zone[i + 3])) {
                return "lit-cible: the bed in the zone";
            }
        }
        return null;
    }

    /** The course on a map of the mode, checked by {@link #check}. */
    static Course courseOf(Map<?, ?> entry, int below, long limitMs) {
        int[] centre = RagoPractice.numbers(entry.get("centre"), 3);
        int[] bed = RagoPractice.numbers(entry.get("lit-cible"), 3);
        return new Course(MapBridgeTraining.courseOf(entry, 0, below, limitMs), bed[0] - centre[0], bed[1] - centre[1],
                bed[2] - centre[2]);
    }

    /** A course on one map: its box, heights and time as the timed bridge on a map, and the bed to break, from the centre. */
    static final class Course {
        final MapBridgeTraining.Course area;
        final int bedX;
        final int bedY;
        final int bedZ;

        Course(MapBridgeTraining.Course area, int bedX, int bedY, int bedZ) {
            this.area = area;
            this.bedX = bedX;
            this.bedY = bedY;
            this.bedZ = bedZ;
        }
    }

    /** The courses of the mode, by the name of their map. */
    private final Map<String, Course> courses;
    private long started;
    /** The time of the attempt, once the bed is broken. */
    private long finishedIn;
    private int blocks;
    private boolean done;
    /** The two blocks of the bed to break, as the arena holds them at the start of the round. */
    private Block bedFoot;
    private Block bedHead;

    BedRush(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Map<String, Course> courses) {
        super(host, mode, arena, teams, variantOf(arena.map() == null ? "-" : arena.map().name));
        this.courses = courses;
    }

    /** The course of the map of this zone; null without one. */
    private Course course() {
        MapZones.ZoneMap map = arena.map();
        return map == null ? null : courses.get(map.name);
    }

    @Override
    String describe() {
        return "from the red base, bridge to the base across the map and break its bed, as fast as you can, as in a real"
                + " game. The time runs from your first step.";
    }

    @Override
    void intro(Player player) {
        super.intro(player);
        if (severalMaps()) {
            player.sendMessage(ChatColor.GRAY + "The " + ChatColor.AQUA + "map" + ChatColor.GRAY + " of your hotbar takes you to"
                    + " another map: each one has its own record.");
        }
    }

    /** More than one map to choose from: the map of the hotbar, and its line in the intro. */
    private boolean severalMaps() {
        return courses != null && courses.size() > 1;
    }

    /** The zone holds the map already: nothing to build. */
    @Override
    void build() {
    }

    @Override
    Location spawnOf(UUID player) {
        Location start = arena.mapStart(0);
        return start != null ? start : arena.at(0.5, 1, 0.5, 0f);
    }

    @Override
    double fallY() {
        Course course = course();
        return arena.floorY() + (course == null ? -8 : course.area.fall);
    }

    /** Red wool, the wool of the red base, as in a game; with several maps, the map to choose another one. */
    @Override
    ItemStack[] kit() {
        ItemStack[] kit = new ItemStack[MAP_SLOT + 1];
        kit[0] = stack(Material.WOOL, 14);
        if (severalMaps()) {
            kit[MAP_SLOT] = named(Material.EMPTY_MAP, 1, 0, MAP_ITEM, ChatColor.GRAY + "Another map: each one has its own record.");
        }
        return kit;
    }

    @Override
    boolean ticks() {
        return true;
    }

    /** A new attempt, the arena restored: the bed to break is whole again. */
    @Override
    void roundReset() {
        started = 0;
        finishedIn = 0;
        blocks = 0;
        done = false;
        Course course = course();
        bedFoot = course == null ? null : arena.block(course.bedX, course.bedY, course.bedZ);
        bedHead = bedFoot == null ? null : Arena.otherHalf(bedFoot);
    }

    /** In the box of the map, never above its build limit, as in a game. */
    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        Course course = course();
        if (done || course == null) {
            return false;
        }
        int y = block.getY() - arena.floorY();
        if (y > course.area.limit) {
            player.sendMessage(ChatColor.RED + "Build limit: no block above y " + (course.area.limit + course.area.originY) + ".");
            return false;
        }
        return course.area.canPlace(block.getX() - arena.centreX(), y, block.getZ() - arena.centreZ());
    }

    /** The first block starts the time, if the first step has not. */
    @Override
    void placed(Player player, Block block) {
        if (started == 0) {
            started = now();
        }
        blocks++;
    }

    /** The first step out of the spawn starts the time. */
    @Override
    void moved(Player player, Location from, Location to) {
        if (started != 0 || done || !player.getUniqueId().equals(me)) {
            return;
        }
        Location spawn = spawnOf(me);
        double dx = to.getX() - spawn.getX();
        double dz = to.getZ() - spawn.getZ();
        if (dx * dx + dz * dz > FIRST_STEP * FIRST_STEP) {
            started = now();
        }
    }

    /** The blocks placed in the attempt, and the bed to break once the time runs. */
    @Override
    boolean canBreak(Player player, Block block) {
        if (done) {
            return false;
        }
        return isBed(block) ? started != 0 : super.canBreak(player, block);
    }

    @Override
    void broke(Player player, Block block) {
        if (!done && isBed(block)) {
            finished(player, now() - started);
        }
    }

    /** True for a block of the bed to break. */
    private boolean isBed(Block block) {
        return block.equals(bedFoot) || block.equals(bedHead);
    }

    @Override
    void tick() {
        Player player = player();
        Course course = course();
        if (player == null || course == null || done) {
            return;
        }
        if (tickCount % 10 == 0) {
            showBed(player, course);
        }
        if (started == 0) {
            return;
        }
        long elapsed = now() - started;
        if (elapsed > course.area.limitMs) {
            failed("More than " + course.area.limitMs / 1000 + " s: start again.");
            return;
        }
        refresh();
    }

    /** Sparks over the bed to break, for this player alone. */
    private void showBed(Player player, Course course) {
        player.playEffect(arena.at(course.bedX + 0.5, course.bedY + 1.2, course.bedZ + 0.5, 0f), Effect.HAPPY_VILLAGER, 0);
        if (bedHead != null) {
            Location head = bedHead.getLocation().add(0.5, 1.2, 0.5);
            player.playEffect(head, Effect.HAPPY_VILLAGER, 0);
        }
    }

    private void finished(Player player, long elapsed) {
        done = true;
        finishedIn = elapsed;
        player.sendMessage(ChatColor.YELLOW + "Bed broken in " + ChatColor.AQUA + time(elapsed) + " s" + ChatColor.YELLOW + ": "
                + ChatColor.AQUA + blocks + ChatColor.YELLOW + (blocks == 1 ? " block, " : " blocks, ") + ChatColor.AQUA
                + BridgeTraining.perSecond(blocks, elapsed) + ChatColor.YELLOW + " a second.");
        title(player, ChatColor.RED + "" + ChatColor.BOLD + "BED DESTROYED!", ChatColor.GRAY + time(elapsed) + " s");
        sound(player, Sound.ENDERDRAGON_GROWL, 1f);
        score(elapsed);
        again(AFTER_FINISH);
    }

    /** The map item: the menu of the maps of the mode, in the lobby's own. */
    @Override
    void use(Player player, PlayerInteractEvent event) {
        if ((event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)
                || !isNamed(event.getItem(), Material.EMPTY_MAP, MAP_ITEM)) {
            return;
        }
        event.setCancelled(true);
        if (!plugin.lobby().openMaps(player, mode.id())) {
            player.sendMessage(ChatColor.GRAY + "Another map: " + ChatColor.WHITE + "/queue " + mode.id() + " <map>");
        }
    }

    /**
     * A board of /records clicked in this training: on this map, a new attempt; on another one,
     * another copy, so another game, which the lobby starts at once.
     */
    @Override
    void playBoard(Player player, RecordCatalog.Board board) {
        String map = mapOf(board);
        if (map == null || board.id.equals(board())) {
            super.playBoard(player, board);
            return;
        }
        player.performCommand("queue " + mode.id() + " " + map);
    }

    @Override
    void trainingLines(List<String> lines) {
        long elapsed = done ? finishedIn : started == 0 ? 0 : now() - started;
        lines.add(ChatColor.WHITE + "Time: " + ChatColor.GREEN + time(elapsed) + " s");
        lines.add(ChatColor.WHITE + "Blocks: " + ChatColor.GREEN + blocks);
        Course course = course();
        Player player = player();
        if (course != null && player != null) {
            Location at = player.getLocation();
            double dx = at.getX() - (arena.centreX() + course.bedX + 0.5);
            double dz = at.getZ() - (arena.centreZ() + course.bedZ + 0.5);
            lines.add(ChatColor.WHITE + "Bed: " + ChatColor.GREEN + (int) Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks");
        }
    }
}
