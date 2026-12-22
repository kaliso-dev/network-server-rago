package gg.rago.practice;

import gg.rago.game.BedDefense;
import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Fast defense: a bed on an island, and the player covers it as fast as they can, as in a game.
 * Two defenses, as the owner builds them: the Ranked Bedwars one, end stone (the top of the bed,
 * two rows on each side, one block at each end) under a layer of glass, its side rows left bare,
 * the bed pointing at the player as they come to it in a game (the owner, 28/11, evening: turned
 * 90 degrees);
 * and the duo one of the owner's map "Defense Claude" ({@link BedDefense#DUO}), the bed pointing
 * at the player: end stone around it and on it, one more past its head, then wool over all of it.
 * Each place takes its block; the time runs from the first block to the last place filled. Before each
 * attempt, the defense to build shows for three seconds, with a countdown, then goes.
 */
final class FastDefenseTraining extends Training {

    private static final int BED_Y = 1;
    /**
     * The side of the player, in front of the bed: z below 0. The foot of the bed is at (0, 1, 0),
     * and the bed lies along z (it points at the player), in Ranked as in duo.
     */
    private static final int FRONT = -1;
    /** Where the head of the bed is from its foot, {x, z}: Ranked, duo. */
    private static final int[][] HEADS = {{0, 1}, {0, 1}};
    /** The variants, in their order. */
    private static final int RANKED = 0;
    private static final int DUO = 1;

    /** Each place of the defense ("x,y,z" offsets) and its block, for each variant. */
    private final List<Map<String, Material>> places = new ArrayList<>();
    /** How long the defense to build shows before the first attempt of each variant. */
    static final int PREVIEW_SECONDS = 3;
    /** The variant whose defense the player has seen: the next attempts of the same one start at once. */
    private int previewed = -1;
    private long started;
    private int filled;
    private boolean done;
    /** The seconds left while the defense to build shows; 0 once the player builds. */
    private int previewLeft;
    private long refusedAt;

    /** The defenses to build, timed. */
    static final Variant[] DEFENSES = {
        new Variant("ranked", "Ranked (end stone, glass)", true, ""),
        new Variant("duo", "Duo (end stone, wool)", true, "")};

    FastDefenseTraining(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams) {
        super(host, mode, arena, teams, DEFENSES);
        places.add(rankedDefense());
        places.add(duoDefense());
    }

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    /** The places of the Ranked defense and their blocks: end stone and glass, the bed from (0, 1, 0) to (0, 1, 1). */
    static Map<String, Material> rankedDefense() {
        int[] head = HEADS[RANKED];
        List<List<int[]>> layers = Shapes.defense(0, BED_Y, 0, head[0], head[1], 2);
        Map<String, Material> defense = new LinkedHashMap<>();
        for (int[] place : layers.get(0)) {
            defense.put(key(place[0], place[1], place[2]), Material.ENDER_STONE);
        }
        // the second row of end stone on each side (left and right of the player)
        for (int z = 0; z <= 1; z++) {
            defense.put(key(-2, BED_Y, z), Material.ENDER_STONE);
            defense.put(key(2, BED_Y, z), Material.ENDER_STONE);
        }
        for (int[] place : layers.get(1)) {
            defense.putIfAbsent(key(place[0], place[1], place[2]), Material.STAINED_GLASS);
        }
        return defense;
    }

    /**
     * The places of the duo defense and their blocks (the bed from (0, 1, 0) to (0, 1, 1), its foot
     * towards the player): the owner's, {@link BedDefense#DUO}.
     */
    static Map<String, Material> duoDefense() {
        int[] head = HEADS[DUO];
        Map<String, Material> defense = new LinkedHashMap<>();
        for (int[] place : BedDefense.places(BedDefense.DUO, head[0], head[1])) {
            defense.put(key(place[0], BED_Y + place[1], place[2]),
                    place[3] == BedDefense.END_STONE ? Material.ENDER_STONE : Material.WOOL);
        }
        return defense;
    }

    private boolean ranked() {
        return variant == RANKED;
    }

    @Override
    String describe() {
        if (variant == DUO) {
            return "the bed points at you: end stone around it and on it, one more past its head, then wool over"
                    + " all of it (35 blocks).";
        }
        return "end stone around the bed (two rows on each side), then glass over it (26 blocks).";
    }

    @Override
    void build() {
        Shapes.island(arena, -7, -6, 8, 6, Material.WOOD, 0, Material.LOG, 0);
    }

    /** In front of the bed, facing it, as the owner stands to build the defense. */
    @Override
    Location spawnOf(UUID player) {
        // in line with the bed, its foot towards them
        return arena.at(0.5, 1, 5.5 * FRONT, 0f);
    }

    @Override
    ItemStack[] kit() {
        ItemStack outside = ranked() ? new ItemStack(Material.STAINED_GLASS, 64, (short) Shapes.BLUE)
                : new ItemStack(Material.WOOL, 64, (short) Shapes.BLUE);
        return new ItemStack[] {stack(Material.ENDER_STONE), outside};
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    void roundReset() {
        // the bed of the mode, each round
        int[] head = HEADS[variant];
        Shapes.putBed(arena, 0, BED_Y, 0, head[0], head[1]);
        started = 0;
        filled = 0;
        done = false;
        if (previewed == variant) {
            // the same defense as the attempt before: no preview again, the timer starts at the first block
            previewLeft = 0;
            showDefense(false);
            sidebars();
            return;
        }
        previewed = variant;
        previewLeft = PREVIEW_SECONDS;
        showDefense(true);
        final int roundNow = round;
        for (int second = 0; second <= PREVIEW_SECONDS; second++) {
            final int left = PREVIEW_SECONDS - second;
            later(1L + 20L * second, () -> {
                if (round == roundNow) {
                    preview(left);
                }
            });
        }
    }

    /** A second of the preview: the countdown, then the defense goes and the player builds it. */
    private void preview(int left) {
        Player player = player();
        previewLeft = left;
        if (left > 0) {
            if (player != null) {
                title(player, ChatColor.YELLOW + "" + ChatColor.BOLD + left, ChatColor.WHITE + "Look at the defense to build");
                sound(player, Sound.NOTE_STICKS, 1f);
            }
        } else {
            showDefense(false);
            if (player != null) {
                title(player, ChatColor.GREEN + "" + ChatColor.BOLD + "BUILD!", ChatColor.WHITE + describe());
                sound(player, Sound.NOTE_PLING, 1.5f);
            }
        }
        sidebars();
    }

    /** The defense to build, in place for the preview, or gone. */
    private void showDefense(boolean shown) {
        for (Map.Entry<String, Material> place : places.get(variant).entrySet()) {
            String[] xyz = place.getKey().split(",");
            int x = Integer.parseInt(xyz[0]);
            int y = Integer.parseInt(xyz[1]);
            int z = Integer.parseInt(xyz[2]);
            if (shown) {
                Material type = place.getValue();
                arena.put(x, y, z, type, type == Material.ENDER_STONE ? 0 : Shapes.BLUE);
            } else {
                arena.restore(arena.block(x, y, z));
            }
        }
    }

    /** The block a place of the defense takes, or null if the block is not on one. */
    private Material wantedAt(Block block) {
        return places.get(variant).get(key(block.getX() - arena.centreX(), block.getY() - arena.floorY(),
                block.getZ() - arena.centreZ()));
    }

    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        if (previewLeft > 0) {
            if (now() - refusedAt > 1000) {
                refusedAt = now();
                player.sendMessage(ChatColor.YELLOW + "Look at the defense first: you build it in " + previewLeft + " s.");
            }
            return false;
        }
        if (done) {
            return false;
        }
        Material wanted = wantedAt(block);
        if (wanted == null) {
            // a block to stand on is fine, near the bed
            return near(block, 0, 0, 7, 0, 6);
        }
        if (block.getType() != wanted) {
            player.sendMessage(ChatColor.RED + "This place takes " + nameOf(wanted) + ".");
            return false;
        }
        return true;
    }

    private static String nameOf(Material type) {
        return type == Material.ENDER_STONE ? "end stone" : type == Material.STAINED_GLASS ? "glass" : "wool";
    }

    @Override
    boolean canBreak(Player player, Block block) {
        return previewLeft == 0 && block.getType() != Material.BED_BLOCK && super.canBreak(player, block);
    }

    @Override
    void placed(Player player, Block block) {
        if (started == 0) {
            started = now();
        }
    }

    @Override
    void tick() {
        Player player = player();
        if (player == null || done || started == 0) {
            return;
        }
        long elapsed = now() - started;
        // read from the blocks themselves: a place filled any way counts, a place emptied does not
        filled = filledPlaces();
        if (filled >= places.get(variant).size()) {
            done = true;
            score(elapsed);
            sound(player, Sound.ANVIL_LAND, 1.6f);
            again(40L);
            return;
        }
        if (elapsed > limit()) {
            failed("Too slow: " + limit() / 1000 + " seconds and the defense is not finished (" + filled + "/"
                    + places.get(variant).size() + ").");
            return;
        }
        refresh();
    }

    /** Ten seconds, and half a second more for each place: then the attempt is over. */
    private long limit() {
        return 10000L + 500L * places.get(variant).size();
    }

    /** How many places hold their block. */
    private int filledPlaces() {
        int count = 0;
        for (Map.Entry<String, Material> place : places.get(variant).entrySet()) {
            String[] xyz = place.getKey().split(",");
            Block block = arena.block(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
            if (block.getType() == place.getValue()) {
                count++;
            }
        }
        return count;
    }

    @Override
    void trainingLines(List<String> lines) {
        long elapsed = started == 0 ? 0 : now() - started;
        lines.add(ChatColor.WHITE + "Time: " + ChatColor.GREEN + time(elapsed) + " s");
        lines.add(ChatColor.WHITE + "Blocks: " + ChatColor.GREEN + filled + ChatColor.GRAY + "/" + places.get(variant).size());
        lines.add(ChatColor.GRAY + (previewLeft > 0 ? "Look at the defense: " + ChatColor.YELLOW + previewLeft + " s"
                : started == 0 ? "Place a block to start" : done ? "Defense done!" : "Cover the bed!"));
    }
}
