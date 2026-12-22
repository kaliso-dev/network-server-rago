package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.Arrays;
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
 * Pillar Race (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »; block placement), 1v1:
 * the two players pillar up side by side ({@link PillarRaceCourse}), each from their pad over the
 * void, to the height limit, then bridge at the limit to the island of gold in front of them: the
 * first on it scores. Under the limit a block goes only on one's own pillar, and nothing goes above
 * it. Hits do no damage, only their knockback: knocked off their pillar into the void, a player is
 * out and the other scores. Wool that never runs out, no block broken. The first to the target wins.
 * Its settings: pillar-race in config.yml.
 */
final class PillarRace extends Duel {

    /** The settings of the mode (pillar-race in config.yml). */
    static final class Settings {
        /** The points to win. */
        final int points;
        /** The height limit, in blocks above the pads: the top of each pillar and of the island. */
        final int height;

        Settings(int points, int height) {
            this.points = points;
            this.height = height;
        }

        /** What is wrong with these values, or null. */
        static String check(int points, int height) {
            if (points < 1 || points > 10) {
                return "points-pour-gagner must be from 1 to 10";
            }
            if (height < PillarRaceCourse.LEAST_HEIGHT || height > PillarRaceCourse.MOST_HEIGHT) {
                return "hauteur must be from " + PillarRaceCourse.LEAST_HEIGHT + " to " + PillarRaceCourse.MOST_HEIGHT;
            }
            return null;
        }
    }

    /** The defaults: first to 5, a height limit of 20 blocks. */
    static final Settings DEFAULTS = new Settings(5, 20);
    /** Under the pads by this much, a player has fallen: out of the round. */
    static final int FALL_DEPTH = 6;
    /** How far from the centre blocks may be placed (from the pads up to the height limit). */
    static final int REACH = 12;
    /** A player told why a block was refused is not told again before this. */
    private static final long REFUSED_MS = 2000L;

    private final Settings settings;
    /** The sides whose pillar reached the height limit in this round (told once). */
    private final boolean[] topped = new boolean[2];
    private final Map<UUID, Long> refusedAt = new HashMap<>();

    PillarRace(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Settings settings) {
        super(host, mode, arena, teams, settings.points);
        this.settings = settings;
    }

    @Override
    String title() {
        return "Pillar Race";
    }

    @Override
    void intro(Player player) {
        super.intro(player);
        player.sendMessage(ChatColor.GRAY + "Pillar up from your pad to the height limit (" + ChatColor.WHITE + settings.height
                + " blocks" + ChatColor.GRAY + "), then bridge to the gold island: the first on it scores.");
        player.sendMessage(ChatColor.GRAY + "Hits only push: knock the other off their pillar and you score.");
    }

    /** Nothing kept: the pads and the island are put at each round. */
    @Override
    void build() {
    }

    @Override
    void roundReset() {
        super.roundReset();
        Arrays.fill(topped, false);
        for (PillarRaceCourse.Piece piece : PillarRaceCourse.pieces(settings.height)) {
            arena.mark(piece.x, piece.y, piece.z, piece.type, piece.data);
        }
    }

    @Override
    Location spawnOf(UUID player) {
        double[] start = PillarRaceCourse.start(Math.max(0, sideOf(player)));
        return arena.at(start[0], 1, start[1], (float) start[2]);
    }

    @Override
    double fallY() {
        return arena.floorY() - FALL_DEPTH;
    }

    /** Behind the pads, both pillars up to the limit and the island in sight. */
    @Override
    Location viewPoint() {
        double[] at = PillarRaceCourse.view(settings.height);
        Location view = arena.at(at[0], at[1], at[2], 180f);
        view.setPitch(5f);
        return view;
    }

    @Override
    ItemStack[] defaultKit(Player player) {
        return new ItemStack[] {new ItemStack(Material.WOOD_SWORD), new ItemStack(Material.WOOL, 64)};
    }

    /** Leather of the side's colour, as the teams of Bed Wars: no hit hurts, it only shows the sides. */
    @Override
    void armour(Player player) {
        leather(player, COLOURS[Math.max(0, sideOf(player.getUniqueId()))]);
    }

    @Override
    boolean refills() {
        return true;
    }

    /** A hit of the other side: its knockback, no damage; nothing else hurts. */
    @Override
    boolean damage(Player victim, Player attacker, EntityDamageEvent event) {
        if (attacker == null) {
            return false;
        }
        noDamage(event);
        return true;
    }

    /** On the island first: the point. */
    @Override
    void moved(Player player, Location from, Location to) {
        if (phase != Phase.PLAYING) {
            return;
        }
        UUID id = player.getUniqueId();
        int side = sideOf(id);
        if (side < 0 || isOut(id)) {
            return;
        }
        double[] at = arena.offset(to);
        if (PillarRaceCourse.onIsland(at[0], at[1], at[2], settings.height)) {
            broadcast(CHAT[side] + player.getDisplayName() + ChatColor.GRAY + " reached the island first!", null);
            point(side);
        }
    }

    /** Under the limit only on one's own pillar, at the limit anywhere near but on the other's pillar, never above. */
    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        int side = sideOf(player.getUniqueId());
        if (side < 0) {
            return false;
        }
        PillarRaceCourse.Placing placing = PillarRaceCourse.placing(side, block.getX() - arena.centreX(),
                block.getY() - arena.floorY(), block.getZ() - arena.centreZ(), settings.height);
        if (placing != PillarRaceCourse.Placing.OK) {
            refused(player, placing.reason);
            return false;
        }
        if (!arena.contains(block, REACH, 0, settings.height)) {
            refused(player, "Too far: stay near the pillars and the island.");
            return false;
        }
        return true;
    }

    private void refused(Player player, String why) {
        long now = System.currentTimeMillis();
        Long before = refusedAt.get(player.getUniqueId());
        if (before == null || now - before >= REFUSED_MS) {
            refusedAt.put(player.getUniqueId(), now);
            player.sendMessage(ChatColor.RED + why);
        }
    }

    /** A block on one's own pillar: when it reaches the height limit, both hear it (once a round). */
    @Override
    void placed(Player player, Block block) {
        int side = sideOf(player.getUniqueId());
        if (side < 0 || topped[side] || block.getX() - arena.centreX() != PillarRaceCourse.PAD_X[side]
                || block.getZ() - arena.centreZ() != 0) {
            return;
        }
        if (height(side, block.getY() - arena.floorY()) >= settings.height) {
            topped[side] = true;
            broadcast(CHAT[side] + player.getDisplayName() + ChatColor.GRAY + " reached the height limit: now the bridge to the island!",
                    Sound.NOTE_PLING);
        }
    }

    /** No block is broken: the pillars only grow. */
    @Override
    boolean canBreak(Player player, Block block) {
        return false;
    }

    /** The height of a side's pillar now; justPlaced, the height of a block being placed on it (counted as there), or -1. */
    private int height(int side, int justPlaced) {
        int x = PillarRaceCourse.PAD_X[side];
        return PillarRaceCourse.height(settings.height, y -> y == justPlaced || arena.block(x, y, 0).getType() != Material.AIR);
    }

    /** The height limit and the height of both pillars, under the score. */
    @Override
    void extraLines(UUID viewer, List<String> lines) {
        lines.add(ChatColor.WHITE + "Height limit: " + ChatColor.GREEN + settings.height);
        lines.add(ChatColor.WHITE + "Pillars: " + CHAT[0] + height(0, -1) + ChatColor.GRAY + " - " + CHAT[1] + height(1, -1));
        lines.add("");
    }

    @Override
    void pointSound(Player player, boolean ours) {
        player.playSound(player.getLocation(), ours ? Sound.LEVEL_UP : Sound.NOTE_BASS, 1f, 1f);
    }
}
