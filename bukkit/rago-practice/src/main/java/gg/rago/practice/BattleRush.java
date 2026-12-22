package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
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
 * Battle Rush+ (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »): the Battle Rush of
 * Minemen, Rago's way. Two islands across the void ({@link BattleRushCourse}), 1v1 or 2v2: a player
 * on the goal of the other side, the pad of glass at the back of its island, scores a point. Hits do
 * no damage, only their knockback; a fall into the void takes the player back to their island at
 * once. Wool of the side's colour that never runs out, and each block placed goes after a few
 * seconds, cracking more and more (as in the Fireball Fight). What is Rago's own: the seconds of the
 * blocks get shorter at each point, and the goals move at each point (straight across, diagonal,
 * uphill). The first to the target wins. Its settings: battle-rush in config.yml.
 */
final class BattleRush extends Duel {

    /** The settings of the mode (battle-rush in config.yml). */
    static final class Settings {
        /** The points to win. */
        final int points;
        /** Seconds a block placed stays in the first round, less at each point, never under the least. */
        final int firstSeconds;
        final int lessPerPoint;
        final int leastSeconds;

        Settings(int points, int firstSeconds, int lessPerPoint, int leastSeconds) {
            this.points = points;
            this.firstSeconds = firstSeconds;
            this.lessPerPoint = lessPerPoint;
            this.leastSeconds = leastSeconds;
        }

        /** What is wrong with these values, or null. */
        static String check(int points, int firstSeconds, int lessPerPoint, int leastSeconds) {
            if (points < 1 || points > 10) {
                return "points-pour-gagner must be from 1 to 10";
            }
            if (firstSeconds < 3 || firstSeconds > 30) {
                return "blocs-secondes must be from 3 to 30";
            }
            if (lessPerPoint < 0 || lessPerPoint > 5) {
                return "blocs-moins-par-point must be from 0 to 5";
            }
            if (leastSeconds < 1 || leastSeconds > firstSeconds) {
                return "blocs-minimum must be from 1 to blocs-secondes";
            }
            return null;
        }
    }

    /** The defaults: first to 5, blocks of 10 seconds, a second less at each point, 4 at least. */
    static final Settings DEFAULTS = new Settings(5, 10, 1, 4);
    /** Under the islands by this much, a player has fallen: back to their island. */
    static final int FALL_DEPTH = 8;
    /** How far from the centre, how far down and up, blocks may be placed. */
    static final int REACH = 26;
    static final int BELOW = 6;
    static final int ABOVE = 14;
    /** How often the cracks of the blocks placed are brought up to date. */
    private static final int CRACK_TICKS = 5;
    /** A player told why a block was refused is not told again before this. */
    private static final long REFUSED_MS = 2000L;

    /** A block placed: where, when (the tick of the round), the number of its cracks and their stage now. */
    private static final class Placed {
        final Block block;
        final int tick;
        final int id = BlockCracks.newId();
        int stage = -1;

        Placed(Block block, int tick) {
            this.block = block;
            this.tick = tick;
        }
    }

    private final Settings settings;
    private BattleRushCourse.Layout layout = BattleRushCourse.Layout.STRAIGHT;
    /** The seconds a block placed stays in this round. */
    private int blockSeconds;
    /** The blocks placed, oldest first, and the last placing of each block (an older one there no longer counts). */
    private final Deque<Placed> decaying = new ArrayDeque<>();
    private final Map<Block, Placed> latest = new HashMap<>();
    private final Map<UUID, Long> refusedAt = new HashMap<>();

    BattleRush(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, Settings settings) {
        super(host, mode, arena, teams, settings.points);
        this.settings = settings;
        this.blockSeconds = settings.firstSeconds;
    }

    @Override
    String title() {
        return "Battle Rush+";
    }

    @Override
    void intro(Player player) {
        super.intro(player);
        player.sendMessage(ChatColor.GRAY + "Bridge across and step on their goal, the glass of their colour, to score."
                + " Hits only push; the void sends you back to your island.");
        player.sendMessage(ChatColor.GRAY + "Your blocks go after " + ChatColor.WHITE + settings.firstSeconds + "s"
                + ChatColor.GRAY + ", sooner at each point, and the goals move at each point.");
    }

    /** Nothing kept: the islands are put at each round, where the goals of the round are. */
    @Override
    void build() {
    }

    @Override
    void roundReset() {
        super.roundReset();
        // the arena is as it was: the blocks placed went with it, their cracks too
        for (Placed placed : latest.values()) {
            BlockCracks.show(online(), placed.id, placed.block, -1, plugin.getLogger());
        }
        decaying.clear();
        latest.clear();
        layout = BattleRushCourse.layout(round);
        blockSeconds = BattleRushCourse.blockSeconds(settings.firstSeconds, settings.lessPerPoint, settings.leastSeconds,
                points[0] + points[1]);
        for (BattleRushCourse.Piece piece : BattleRushCourse.islands(layout)) {
            arena.put(piece.x, piece.y, piece.z, piece.type, piece.data);
        }
        if (round > 1) {
            broadcast(ChatColor.YELLOW + "Round " + round + ": " + ChatColor.WHITE + layout.title + ChatColor.YELLOW
                    + ". Blocks last " + ChatColor.WHITE + blockSeconds + "s" + ChatColor.YELLOW + ".", null);
        }
    }

    @Override
    Location spawnOf(UUID player) {
        int side = Math.max(0, sideOf(player));
        double[] start = BattleRushCourse.start(side, layout, across(player));
        return arena.at(start[0], 1, start[1], (float) start[2]);
    }

    @Override
    double fallY() {
        return arena.floorY() - FALL_DEPTH;
    }

    /** Above the void between the islands, from the side, both goals in sight. */
    @Override
    Location viewPoint() {
        Location view = arena.at(0.5, 14, -24.5, 0f);
        view.setPitch(30f);
        return view;
    }

    @Override
    ItemStack[] defaultKit(Player player) {
        return new ItemStack[] {new ItemStack(Material.WOOD_SWORD), new ItemStack(Material.SHEARS),
            new ItemStack(Material.WOOL, 64)};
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

    /** A fall is no point: the kill goes to the last one who hit them, and they are back on their island. */
    @Override
    void fell(Player player) {
        UUID id = player.getUniqueId();
        if (phase == Phase.PLAYING && sideOf(id) >= 0) {
            UUID by = killerOf(id);
            deathMessage(player, by, true);
            if (counts()) {
                plugin.lobby().recordKill(mode.id(), by, id);
            }
        }
        forgetHits(id);
        player.teleport(spawnOf(id));
        player.setFallDistance(0f);
    }

    @Override
    void lethal(Player victim, Player killer) {
        fell(victim);
    }

    /** On the goal of the other side: the point. */
    @Override
    void moved(Player player, Location from, Location to) {
        if (phase != Phase.PLAYING) {
            return;
        }
        int side = sideOf(player.getUniqueId());
        if (side < 0) {
            return;
        }
        double[] at = arena.offset(to);
        if (BattleRushCourse.onGoal(1 - side, layout, at[0], at[1], at[2])) {
            broadcast(CHAT[side] + player.getDisplayName() + ChatColor.GRAY + " scored!", null);
            point(side);
        }
    }

    /** Around the islands, not too far down nor up, never over a goal nor where a player starts. */
    @Override
    boolean canPlace(Player player, Block block, BlockPlaceEvent event) {
        if (!arena.contains(block, REACH, BELOW, ABOVE)) {
            return false;
        }
        int x = block.getX() - arena.centreX();
        int y = block.getY() - arena.floorY();
        int z = block.getZ() - arena.centreZ();
        if (BattleRushCourse.keptOpen(layout, x, y, z)) {
            long now = System.currentTimeMillis();
            Long before = refusedAt.get(player.getUniqueId());
            if (before == null || now - before >= REFUSED_MS) {
                refusedAt.put(player.getUniqueId(), now);
                player.sendMessage(ChatColor.RED + "The goals and the starts stay open: no block there.");
            }
            return false;
        }
        return true;
    }

    @Override
    void placed(Player player, Block block) {
        Placed placed = new Placed(block, tickCount);
        Placed before = latest.put(block, placed);
        if (before != null) {
            // its cracks go with it
            BlockCracks.show(online(), before.id, block, -1, plugin.getLogger());
        }
        decaying.addLast(placed);
    }

    /** Only the blocks the players placed: the islands and the goals stay. */
    @Override
    boolean canBreak(Player player, Block block) {
        return latest.containsKey(block) && arena.isPlaced(block);
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    void tick() {
        decay();
    }

    /** The blocks placed whose time is up go; the others crack more and more (as in the Fireball Fight). */
    private void decay() {
        int life = FireballKnockback.lifeTicks(blockSeconds);
        while (!decaying.isEmpty() && tickCount - decaying.peekFirst().tick >= life) {
            Placed placed = decaying.pollFirst();
            if (latest.get(placed.block) != placed) {
                continue;
            }
            latest.remove(placed.block);
            BlockCracks.show(online(), placed.id, placed.block, -1, plugin.getLogger());
            if (arena.isPlaced(placed.block)) {
                arena.restore(placed.block);
            }
        }
        if (tickCount % CRACK_TICKS != 0) {
            return;
        }
        List<Player> viewers = online();
        Iterator<Placed> all = decaying.iterator();
        while (all.hasNext()) {
            Placed placed = all.next();
            if (latest.get(placed.block) != placed) {
                continue;
            }
            if (!arena.isPlaced(placed.block) || placed.block.getType() == Material.AIR) {
                // broken before its time
                BlockCracks.show(viewers, placed.id, placed.block, -1, plugin.getLogger());
                latest.remove(placed.block);
                all.remove();
                continue;
            }
            int stage = BlockCracks.stage(tickCount - placed.tick, life);
            if (stage != placed.stage) {
                placed.stage = stage;
                BlockCracks.show(viewers, placed.id, placed.block, stage, plugin.getLogger());
            }
        }
    }

    /** The goal of this round and the seconds of the blocks, under the score. */
    @Override
    void extraLines(UUID viewer, List<String> lines) {
        lines.add(ChatColor.WHITE + "Goal: " + ChatColor.GREEN + layout.title);
        lines.add(ChatColor.WHITE + "Blocks last: " + ChatColor.GREEN + blockSeconds + "s");
        lines.add("");
    }

    @Override
    void pointSound(Player player, boolean ours) {
        player.playSound(player.getLocation(), ours ? Sound.LEVEL_UP : Sound.NOTE_BASS, 1f, 1f);
    }
}
