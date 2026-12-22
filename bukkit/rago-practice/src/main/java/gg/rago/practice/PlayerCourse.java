package gg.rago.practice;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.bukkit.Material;

/**
 * A course of Course Maker ({@link CourseMaker}) as its maker built it, without a server (for its
 * tests): its blocks, from the centre of a zone; among them one emerald block, the start (the player
 * stands on it, facing the way its maker faced when they placed it), gold blocks, the finish (on one,
 * the run is over), and redstone blocks, the hits (on one, the player is thrown the way its maker
 * faced, as by a hit of the block clutch). Its kind (a bridge course: wool that never runs out; a
 * clutch course: a few blocks only, set by its maker) and its name. In a box around the centre, a few
 * hundred blocks at most.
 */
final class PlayerCourse {

    /** What a course gives to bridge with. */
    enum Kind {
        /** Wool that never runs out. */
        BRIDGE("bridge", "Bridge"),
        /** A few blocks, set by the maker (from {@link #LEAST_BLOCKS} to {@link #MOST_BLOCKS}). */
        CLUTCH("clutch", "Clutch");

        /** Its name in courses.yml. */
        final String key;
        final String label;

        Kind(String key, String label) {
            this.key = key;
            this.label = label;
        }

        /** The kind of this name of courses.yml, or null. */
        static Kind of(String key) {
            for (Kind kind : values()) {
                if (kind.key.equalsIgnoreCase(key)) {
                    return kind;
                }
            }
            return null;
        }
    }

    /** A block of a course: where (from the centre of the zone), and what. */
    static final class Piece {
        final int x;
        final int y;
        final int z;
        final Material type;
        /**
         * The colour of a wool or a clay, the half of a slab, the side of a ladder; for the start and
         * the hits, their way, from 0 to 7 (by 45 degrees, as a yaw: 0 the south, 4 the north).
         */
        final int data;

        Piece(int x, int y, int z, Material type, int data) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            this.data = data;
        }

        /** The data of the block in the world: none for the start and the hits, whose data is their way. */
        int worldData() {
            return type == START || type == HIT ? 0 : data;
        }
    }

    /** The start, the finish and the hits. */
    static final Material START = Material.EMERALD_BLOCK;
    static final Material FINISH = Material.GOLD_BLOCK;
    static final Material HIT = Material.REDSTONE_BLOCK;
    /** The blocks a maker builds with, besides the start, the finish and the hits. */
    static final Set<Material> PALETTE = Collections.unmodifiableSet(EnumSet.of(Material.WOOL, Material.STAINED_CLAY,
            Material.SANDSTONE, Material.WOOD, Material.ENDER_STONE, Material.GLASS, Material.STAINED_GLASS, Material.WOOD_STEP,
            Material.LADDER, Material.SLIME_BLOCK));
    /** The box of a course: this far from the centre on x and on z, from BELOW under the centre to ABOVE over it. */
    static final int RADIUS = 40;
    static final int BELOW = 20;
    static final int ABOVE = 40;
    /** The blocks of a course, at most. */
    static final int MOST_PIECES = 600;
    /** The blocks a clutch course gives: at least, at most, at first. */
    static final int LEAST_BLOCKS = 1;
    static final int MOST_BLOCKS = 16;
    static final int DEFAULT_BLOCKS = 4;
    /** The letters of a name, at least and at most; the letters it may have. */
    static final int NAME_LEAST = 3;
    static final int NAME_MOST = 24;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9 '!?.,_-]+");
    /** Under the lowest block of a course by this much, a player has fallen. */
    static final int FALL_DEPTH = 6;
    /** The way of a start or a hit whose maker faced the north (-z): 4 times 45 degrees, a yaw of 180. */
    static final int NORTH = 4;

    private final Map<Long, Piece> pieces = new LinkedHashMap<>();
    /** Its name; null for a draft not named yet. */
    String name;
    Kind kind = Kind.BRIDGE;
    /** The blocks a clutch course gives. */
    int blocks = DEFAULT_BLOCKS;

    /** The key of a place of the box in {@link #pieces}. */
    static long key(int x, int y, int z) {
        return ((long) (x + 2048) << 24) | ((long) (y + 2048) << 12) | (z + 2048);
    }

    /** True if this place is in the box of a course. */
    static boolean inBox(int x, int y, int z) {
        return Math.abs(x) <= RADIUS && Math.abs(z) <= RADIUS && y >= -BELOW && y <= ABOVE;
    }

    /** True if a course is built with blocks of this type. */
    static boolean allowed(Material type) {
        return PALETTE.contains(type) || type == START || type == FINISH || type == HIT;
    }

    /** The way (0 to 7) of a player facing this yaw. */
    static int wayOf(float yaw) {
        return Math.floorMod(Math.round(yaw / 45f), 8);
    }

    /** The yaw of a way. */
    static float yawOf(int way) {
        return Math.floorMod(way, 8) * 45f;
    }

    /** The horizontal direction of a way, {x, z}, of length 1: the yaw of the game (0 the south, +z; 90 the west, -x). */
    static double[] direction(int way) {
        double angle = Math.toRadians(yawOf(way));
        return new double[] {-Math.sin(angle), Math.cos(angle)};
    }

    Piece at(int x, int y, int z) {
        return pieces.get(key(x, y, z));
    }

    Collection<Piece> pieces() {
        return Collections.unmodifiableCollection(pieces.values());
    }

    int size() {
        return pieces.size();
    }

    /**
     * Why this block can't go in the course, or null: in the box, a block of the courses, under the most,
     * and one start only: a second emerald block does not move the start (Abel, 6/12: the emerald blocks
     * moved the spawn); the old one is taken away first.
     */
    String check(Piece piece) {
        if (!allowed(piece.type)) {
            return "Not a block of the courses: build with the blocks of your inventory.";
        }
        if (!inBox(piece.x, piece.y, piece.z)) {
            return "Out of the box of the course: " + RADIUS + " blocks around its centre, " + BELOW + " under it, " + ABOVE
                    + " over it.";
        }
        if (at(piece.x, piece.y, piece.z) == null && pieces.size() >= MOST_PIECES) {
            return "A course has " + MOST_PIECES + " blocks at most.";
        }
        if (piece.type == START) {
            Piece start = start();
            if (start != null && (start.x != piece.x || start.y != piece.y || start.z != piece.z)) {
                return "One start only: to move it, take the emerald block of the course away first (left click).";
            }
        }
        return null;
    }

    /** Puts a block checked with {@link #check}; a new start takes the place of the old one: that one, or null. */
    Piece put(Piece piece) {
        Piece oldStart = null;
        if (piece.type == START) {
            oldStart = start();
            if (oldStart != null && oldStart.x == piece.x && oldStart.y == piece.y && oldStart.z == piece.z) {
                oldStart = null;
            } else if (oldStart != null) {
                pieces.remove(key(oldStart.x, oldStart.y, oldStart.z));
            }
        }
        pieces.put(key(piece.x, piece.y, piece.z), piece);
        return oldStart;
    }

    /** Takes the block at this place out of the course: it, or null. */
    Piece remove(int x, int y, int z) {
        return pieces.remove(key(x, y, z));
    }

    void clear() {
        pieces.clear();
    }

    /** The emerald block, or null. */
    Piece start() {
        for (Piece piece : pieces.values()) {
            if (piece.type == START) {
                return piece;
            }
        }
        return null;
    }

    /** True if a gold block of the finish is at this place. */
    boolean isFinish(int x, int y, int z) {
        Piece piece = at(x, y, z);
        return piece != null && piece.type == FINISH;
    }

    /** The redstone block of a hit at this place, or null. */
    Piece hitAt(int x, int y, int z) {
        Piece piece = at(x, y, z);
        return piece != null && piece.type == HIT ? piece : null;
    }

    /** The height of its lowest block (0 without one). */
    int lowest() {
        int lowest = Integer.MAX_VALUE;
        for (Piece piece : pieces.values()) {
            lowest = Math.min(lowest, piece.y);
        }
        return lowest == Integer.MAX_VALUE ? 0 : lowest;
    }

    /** What stops the course from being played (no start, no finish, a start covered...), in the words told to its maker; empty if nothing. */
    List<String> problems() {
        List<String> problems = new ArrayList<>();
        Piece start = start();
        if (start == null) {
            problems.add("No start: place the emerald block where the run starts.");
        } else if (at(start.x, start.y + 1, start.z) != null || at(start.x, start.y + 2, start.z) != null) {
            problems.add("The start is covered: leave two blocks of air over the emerald block.");
        }
        boolean finish = false;
        for (Piece piece : pieces.values()) {
            finish |= piece.type == FINISH;
        }
        if (!finish) {
            problems.add("No finish: place gold blocks where the run ends.");
        }
        if (kind == Kind.CLUTCH && (blocks < LEAST_BLOCKS || blocks > MOST_BLOCKS)) {
            problems.add("A clutch course gives from " + LEAST_BLOCKS + " to " + MOST_BLOCKS + " blocks.");
        }
        return problems;
    }

    /** The name as typed, its spaces cut: "  Sky   steps " is "Sky steps". */
    static String cleanName(String typed) {
        return typed == null ? "" : typed.trim().replaceAll("\\s+", " ");
    }

    /** What is wrong with this name (cleaned), or null. */
    static String nameProblem(String name) {
        if (name == null || name.length() < NAME_LEAST || name.length() > NAME_MOST) {
            return "A name has from " + NAME_LEAST + " to " + NAME_MOST + " letters.";
        }
        if (!NAME.matcher(name).matches()) {
            return "A name has only letters, numbers, spaces and ' ! ? . , _ -";
        }
        return null;
    }

    /** Where a run starts, {x, y, z, yaw} from the centre: on the emerald block, facing its way; null without a start. */
    double[] spawn() {
        Piece start = start();
        if (start == null) {
            return null;
        }
        return new double[] {start.x + 0.5, start.y + 1, start.z + 0.5, yawOf(start.data)};
    }

    /**
     * Where the maker is put in the editor (coming in, after a fall, out of the box, back from a test),
     * {x, y, z, yaw} from the centre: over the centre, at the first height with room for a player,
     * facing the north. The start does not move it: it is the start of a run only.
     */
    double[] editorSpawn() {
        return new double[] {0.5, editorY(), 0.5, yawOf(NORTH)};
    }

    /** True if a block of the course is under the place of the editor; else the maker comes back flying. */
    boolean editorFloor() {
        return at(0, editorY() - 1, 0) != null;
    }

    /** The height of the place of the editor: 1 (over the floor of a new draft), higher if blocks are there. */
    private int editorY() {
        int y = 1;
        while (y < ABOVE && (at(0, y, 0) != null || at(0, y + 1, 0) != null)) {
            y++;
        }
        return y;
    }

    /** Under this height (from the centre), a player has fallen. */
    int fallY() {
        return lowest() - FALL_DEPTH;
    }

    /** A copy, its own blocks: what is published of a draft. */
    PlayerCourse copy() {
        PlayerCourse copy = new PlayerCourse();
        copy.pieces.putAll(pieces);
        copy.name = name;
        copy.kind = kind;
        copy.blocks = blocks;
        return copy;
    }

    // --- courses.yml -----------------------------------------------------------------------------

    /** A block as a line of courses.yml: "x y z TYPE data". */
    static String encode(Piece piece) {
        return piece.x + " " + piece.y + " " + piece.z + " " + piece.type.name() + " " + piece.data;
    }

    /** The block of a line of courses.yml, or null if it is not one (a type not of the courses, out of the box...). */
    static Piece decode(String line) {
        String[] parts = line == null ? new String[0] : line.trim().split(" ");
        if (parts.length != 5) {
            return null;
        }
        try {
            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            int z = Integer.parseInt(parts[2]);
            Material type = Material.matchMaterial(parts[3].toUpperCase(Locale.ROOT));
            int data = Integer.parseInt(parts[4]);
            if (type == null || !allowed(type) || !inBox(x, y, z) || data < 0 || data > 15) {
                return null;
            }
            return new Piece(x, y, z, type, data);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    List<String> encoded() {
        List<String> lines = new ArrayList<>();
        for (Piece piece : pieces.values()) {
            lines.add(encode(piece));
        }
        return lines;
    }

    /** Puts the blocks of these lines; the number of lines that were not blocks of a course (or too many). */
    int decodeAll(List<String> lines) {
        int wrong = 0;
        for (String line : lines) {
            Piece piece = decode(line);
            if (piece == null || check(piece) != null) {
                wrong++;
                continue;
            }
            put(piece);
        }
        return wrong;
    }

    // --- Courses of the plugin ---------------------------------------------------------------------

    /** A floor of 3 by 3 at this height, its middle at x 0 and z, with the start in the middle if start is true. */
    private void floor(int y, int z, Material type, int data, boolean start) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean middle = start && dx == 0 && dz == 0;
                put(new Piece(dx, y, z + dz, middle ? START : type, middle ? NORTH : data));
            }
        }
    }

    /** What a new draft starts with: a floor of white wool, the start in its middle, facing the north. */
    static PlayerCourse starter() {
        PlayerCourse course = new PlayerCourse();
        course.floor(0, 0, Material.WOOL, 0, true);
        return course;
    }

    /** A course of the plugin, played while no course of the players is in the rotation: bridge 13 blocks to the gold. */
    static PlayerCourse firstBridge() {
        PlayerCourse course = new PlayerCourse();
        course.name = "First Bridge";
        course.floor(0, 0, Material.WOOL, 0, true);
        course.floor(0, -16, FINISH, 0, false);
        return course;
    }

    /** The other course of the plugin: two gaps of 5 blocks with 4 blocks only, so a jump or two on the way. */
    static PlayerCourse gapClutch() {
        PlayerCourse course = new PlayerCourse();
        course.name = "Gap Clutch";
        course.kind = Kind.CLUTCH;
        course.blocks = 4;
        course.floor(0, 0, Material.WOOL, 0, true);
        course.floor(0, -8, Material.WOOL, 0, false);
        course.floor(0, -16, FINISH, 0, false);
        return course;
    }
}
