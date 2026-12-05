package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.HashMap;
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
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * MLG Rush+ (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »): MLG Rush with the rules
 * of Ranked Bed Wars, 1v1 or 2v2. A narrow bridge across the void ({@link MlgRushCourse}), a bed at
 * each end: breaking the other side's bed scores a point, and the next round starts on the arena as
 * built. A death is no point: the player is back at their start at once. What is Rago's own: a
 * stone sword in the place of the knockback stick (RBW has none), 32 wool a point and no more, the
 * height limit a block lower at each point, and each point a side scores puts one more layer on its
 * bed (wool, then wood, then end stone). The first to the target wins. Its settings: mlg-rush in
 * config.yml.
 */
final class MlgRush extends Duel {

    /** The settings of the mode (mlg-rush in config.yml). */
    static final class Settings {
        /** The points to win. */
        final int points;
        /** The height limit of the first round, in blocks above the bridge, a block less at each point, never under the least. */
        final int firstHeight;
        final int leastHeight;

        Settings(int points, int firstHeight, int leastHeight) {
            this.points = points;
            this.firstHeight = firstHeight;
            this.leastHeight = leastHeight;
        }

        /** What is wrong with these values, or null. */
        static String check(int points, int firstHeight, int leastHeight) {
            if (points < 1 || points > 10) {
                return "points-pour-gagner must be from 1 to 10";
            }
            if (firstHeight < 3 || firstHeight > 20) {
                return "hauteur-depart must be from 3 to 20";
            }
            if (leastHeight < 2 || leastHeight > firstHeight) {
                return "hauteur-minimum must be from 2 to hauteur-depart";
            }
            return null;
        }
    }

    /** The defaults: first to 5, a height limit of 8 blocks, a block less at each point, 4 at least. */
    static final Settings DEFAULTS = new Settings(5, 8, 4);
    /** The wool of a point, in the kit: no more until the next point. */
    static final int WOOL = 32;
    /** Under the bridge by this much, a player has fallen: back to their start. */
    static final int FALL_DEPTH = 10;
    /** A player told why a block was refused is not told again before this. */
    private static final long REFUSED_MS = 2000L;

    private final Settings settings;
    /** The height limit of this round, in blocks above the bridge. */
    private int heightLimit;
    /** A bed was broken in this round: its point is on its way (the next tick, once the bed is gone). */
    private boolean scored;
    private final Map<UUID, Long> refusedAt = new HashMap<>();

    MlgRush(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Settings settings) {
        super(host, mode, arena, teams, settings.points);
        this.settings = settings;
        this.heightLimit = settings.firstHeight;
    }

    @Override
    String title() {
        return "MLG Rush+";
    }

    @Override
    void intro(Player player) {
        super.intro(player);
        player.sendMessage(ChatColor.GRAY + "Break their bed to score; a death is no point. A stone sword and " + ChatColor.WHITE
                + WOOL + " wool" + ChatColor.GRAY + " a point, no more.");
        player.sendMessage(ChatColor.GRAY + "The height limit drops at each point, and each point you score puts one more"
                + " layer on your bed.");
    }

    /** The bridge and the platforms, for good: nobody breaks them. */
    @Override
    void build() {
        for (int x = -MlgRushCourse.HALF_BRIDGE; x <= MlgRushCourse.HALF_BRIDGE; x++) {
            arena.build(x, 0, 0, Material.SANDSTONE, 0);
        }
        for (int side = 0; side < 2; side++) {
            Shapes.island(arena, MlgRushCourse.startX(side), -MlgRushCourse.HALF_WIDTH, MlgRushCourse.endX(side),
                    MlgRushCourse.HALF_WIDTH, Material.STAINED_CLAY, MlgRushCourse.SIDE_DATA[side], Material.HARD_CLAY, 0);
        }
    }

    /** The beds of this round, each under one layer per point its side scored, and the height limit. */
    @Override
    void roundReset() {
        super.roundReset();
        scored = false;
        heightLimit = MlgRushCourse.heightLimit(settings.firstHeight, settings.leastHeight, points[0] + points[1]);
        StringBuilder beds = new StringBuilder();
        for (int side = 0; side < 2; side++) {
            Shapes.putBed(arena, MlgRushCourse.bedX(side), 1, 0, MlgRushCourse.sign(side), 0);
            int layers = MlgRushCourse.layers(points[side]);
            if (layers == 0) {
                continue;
            }
            Material[] types = new Material[layers];
            int[] datas = new int[layers];
            for (int i = 0; i < layers; i++) {
                types[i] = MlgRushCourse.LAYERS[i];
                datas[i] = types[i] == Material.WOOL ? MlgRushCourse.SIDE_DATA[side] : 0;
            }
            Shapes.putDefense(arena, MlgRushCourse.defense(side, layers), types, datas);
            beds.append(' ').append(CHAT[side]).append(TEAMS[side]).append(" bed").append(ChatColor.YELLOW).append(": ")
                    .append(ChatColor.WHITE).append(layersOf(layers)).append(ChatColor.YELLOW).append('.');
        }
        if (round > 1) {
            broadcast(ChatColor.YELLOW + "Round " + round + ": height limit " + ChatColor.WHITE + heightLimit + ChatColor.YELLOW
                    + "." + beds, null);
        }
    }

    private static String layersOf(int layers) {
        return layers == 0 ? "no layer" : layers == 1 ? "1 layer" : layers + " layers";
    }

    @Override
    Location spawnOf(UUID player) {
        int side = Math.max(0, sideOf(player));
        double[] start = MlgRushCourse.start(side, across(player));
        return arena.at(start[0], 1, start[1], (float) start[2]);
    }

    @Override
    double fallY() {
        return arena.floorY() - FALL_DEPTH;
    }

    /** From the side of the bridge, both beds in sight. */
    @Override
    Location viewPoint() {
        Location view = arena.at(0.5, 12, -20.5, 0f);
        view.setPitch(30f);
        return view;
    }

    @Override
    ItemStack[] defaultKit(Player player) {
        return new ItemStack[] {new ItemStack(Material.STONE_SWORD), new ItemStack(Material.WOOD_PICKAXE),
            new ItemStack(Material.WOOD_AXE), new ItemStack(Material.SHEARS), new ItemStack(Material.WOOL, WOOL)};
    }

    /** Leather of the side's colour, as the teams of Bed Wars. */
    @Override
    void armour(Player player) {
        leather(player, COLOURS[Math.max(0, sideOf(player.getUniqueId()))]);
    }

    /** As in Bed Wars: the hits hurt; no fall damage. */
    @Override
    boolean damage(Player victim, Player attacker, EntityDamageEvent event) {
        return event.getCause() != EntityDamageEvent.DamageCause.FALL;
    }

    @Override
    void fell(Player player) {
        knockedOut(player, true);
    }

    @Override
    void lethal(Player victim, Player killer) {
        knockedOut(victim, false);
    }

    /** A death is no point: the kill goes to the last one who hit them, and they are back at their start with what they had. */
    private void knockedOut(Player player, boolean fell) {
        UUID id = player.getUniqueId();
        if (phase == Phase.PLAYING && sideOf(id) >= 0) {
            UUID by = killerOf(id);
            deathMessage(player, by, fell);
            if (counts()) {
                plugin.lobby().recordKill(mode.id(), by, id);
            }
        }
        forgetHits(id);
        heal(player);
        player.teleport(spawnOf(id));
        player.setFallDistance(0f);
    }

    /** Under the height limit, around the bridge, never where a player starts. */
    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        int x = block.getX() - arena.centreX();
        int y = block.getY() - arena.floorY();
        int z = block.getZ() - arena.centreZ();
        if (MlgRushCourse.placeable(x, y, z, heightLimit)) {
            return true;
        }
        if (y > heightLimit) {
            refused(player, "Height limit: " + heightLimit + " blocks above the bridge in this round.");
        } else if (MlgRushCourse.keptOpen(x, y, z)) {
            refused(player, "The starts stay open: no block there.");
        }
        return false;
    }

    private void refused(Player player, String why) {
        long now = System.currentTimeMillis();
        Long before = refusedAt.get(player.getUniqueId());
        if (before == null || now - before >= REFUSED_MS) {
            refusedAt.put(player.getUniqueId(), now);
            player.sendMessage(ChatColor.RED + why);
        }
    }

    /** The bed of the other side, and the blocks placed in this round (the layers of the beds too); never the bridge. */
    @Override
    boolean canBreak(Player player, Block block) {
        if (block.getType() == Material.BED_BLOCK) {
            if (MlgRushCourse.sideAt(block.getX() - arena.centreX()) == sideOf(player.getUniqueId())) {
                player.sendMessage(ChatColor.RED + "You can't break your own bed!");
                return false;
            }
            return !scored;
        }
        return arena.isPlaced(block);
    }

    /** Their bed broken: the point, once the bed is gone (the next tick), and the next round on the arena as built. */
    @Override
    void broke(Player player, Block block) {
        if (block.getType() != Material.BED_BLOCK || phase != Phase.PLAYING || scored) {
            return;
        }
        int side = MlgRushCourse.sideAt(block.getX() - arena.centreX());
        scored = true;
        recap.bed(player.getUniqueId());
        broadcast(ChatColor.BOLD + "BED DESTRUCTION > " + ChatColor.RESET + CHAT[side] + TEAMS[side] + " bed" + ChatColor.GRAY
                + " was destroyed by " + CHAT[1 - side] + player.getDisplayName() + ChatColor.GRAY + "!", Sound.ENDERDRAGON_GROWL);
        later(1L, () -> point(1 - side));
    }

    /** The height limit of this round and the layers on the viewer's bed, under the score. */
    @Override
    void extraLines(UUID viewer, List<String> lines) {
        lines.add(ChatColor.WHITE + "Height limit: " + ChatColor.GREEN + heightLimit);
        int side = sideOf(viewer);
        if (side >= 0) {
            lines.add(ChatColor.WHITE + "Your bed: " + ChatColor.GREEN + layersOf(MlgRushCourse.layers(points[side])));
        }
        lines.add("");
    }
}
