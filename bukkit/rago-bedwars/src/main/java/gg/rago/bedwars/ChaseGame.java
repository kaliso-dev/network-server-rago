package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;

/**
 * Chase (Abel's mode of 29/11 for three players): on a Bed Wars map of 8 teams, two players
 * together against one alone, all three with one life (final kill, no bed): the two win the round
 * by killing the one alone; the one alone, by killing both, or by staying alive until the end of
 * the round (chase.secondes, 3 minutes). The one alone has to run, with blocks, fireballs, a jump
 * potion, golden apples and an ender pearl. Everyone has the same items (chase.objets), with
 * Sharpness on the sword and Protection on the armour; the one alone in diamond armour, the two
 * others in iron. Each round the two start on the spawn of a base of the map, drawn, and the one
 * alone chase.avance blocks in front of them; in the first chase.objets-bloques-secondes of a
 * round nobody throws, eats nor drinks anything. Each player plays alone in turn ({@link
 * LoneTurns}, chase.manches rounds); a round won alone is worth more; the most points win the
 * game. The map is made as it was between two rounds. Main thread only.
 */
final class ChaseGame extends BedwarsGame {

    private final BedwarsSettings.Chase chase;
    private final LoneTurns turns;
    /** The spawn of the base the two start on this round. */
    private MapPoint base;
    /** When the fight of this round began (the items locked a moment after it). */
    private long fightAt;
    private boolean roundOver;
    /** Once the last round is over: nothing changes any more until the end. */
    private boolean over;
    private BukkitTask roundCountdown;

    ChaseGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        this(plugin, host, instance, modeId, modeName, LoneTurns.draw(sides,
                (one, other) -> plugin.lobby().sameParty(one.getUniqueId(), other.getUniqueId()), ThreadLocalRandom.current()));
    }

    private ChaseGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            LoneTurns.Draw<Player> draw) {
        super(plugin, host, instance, modeId, modeName, draw.sides);
        List<UUID> order = new ArrayList<>();
        for (Player player : draw.turns) {
            order.add(player.getUniqueId());
        }
        if (order.isEmpty() || teams.size() != 2) {
            throw new IllegalArgumentException("Chase: three players, as one team of the lobby");
        }
        chase = plugin.settings().chase();
        turns = new LoneTurns(this, order, chase.rounds);
        base = drawBase();
    }

    /** The spawn of a base of the map, drawn (null if the map has none). */
    private MapPoint drawBase() {
        List<MapPoint> spawns = new ArrayList<>();
        for (BedwarsMap.Team team : instance.map().teams().values()) {
            if (team.spawn != null) {
                spawns.add(team.spawn);
            }
        }
        return spawns.isEmpty() ? null : spawns.get(ThreadLocalRandom.current().nextInt(spawns.size()));
    }

    // --- The map --------------------------------------------------------------------------------

    /** No bed: one life for everyone. No forge, no shop, no upgrade. */
    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** Every bed of the map goes: nobody comes back after a death. */
    @Override
    void setUp() {
        World world = instance.world();
        for (BedwarsMap.Team points : instance.map().teams().values()) {
            if (points.bed != null) {
                for (Block half : Instance.bedOf(points.bed.blockIn(world))) {
                    half.setType(Material.AIR, false);
                }
            }
        }
        for (Team team : teams) {
            team.bed = false;
        }
    }

    /**
     * The two on the spawn of this round's base; the one alone {@code chase.avance} blocks in front
     * of them, the way the spawn looks (on the first block before it they can stand on).
     */
    @Override
    Location spawnOf(Gamer gamer) {
        if (base == null) {
            return super.spawnOf(gamer);
        }
        World world = instance.world();
        if (gamer.team != turns.aloneTeam()) {
            return base.in(world);
        }
        for (int blocks = chase.lead; blocks > 0; blocks--) {
            double[] spot = ahead(base.x(), base.z(), base.yaw(), blocks);
            for (int dy : new int[] {0, -1, 1}) {
                Location at = new Location(world, spot[0], base.y() + dy, spot[1], base.yaw(), 0f);
                if (standsOn(at)) {
                    return at;
                }
            }
        }
        return base.in(world);
    }

    /** The centre of the block this many blocks in front of (x, z), looking this way (yaw, as Minecraft's). */
    static double[] ahead(double x, double z, float yaw, int blocks) {
        double angle = Math.toRadians(yaw);
        double toX = x - Math.sin(angle) * blocks;
        double toZ = z + Math.cos(angle) * blocks;
        return new double[] {Math.floor(toX) + 0.5, Math.floor(toZ) + 0.5};
    }

    /** True if a player can stand there: a solid block under the feet, room for the feet and the head. */
    private static boolean standsOn(Location at) {
        Block feet = at.getBlock();
        return feet.getRelative(BlockFace.DOWN).getType().isSolid() && !feet.getType().isSolid()
                && !feet.getRelative(BlockFace.UP).getType().isSolid();
    }

    // --- The items ------------------------------------------------------------------------------

    /**
     * Everyone the items of chase.objets, the sword with chase.tranchant Sharpness; the armour of
     * their side this round (diamond alone, iron for the two by default), with chase.protection.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        gamer.armor = gamer.team == turns.aloneTeam() ? chase.armourAlone : chase.armourDuo;
        wearArmor(player, gamer);
        for (RoundKit.Entry entry : chase.kit(catalog())) {
            ItemStack stack = stack(entry.item, gamer);
            stack.setAmount(entry.amount);
            if (chase.sharpness > 0 && sharpened(stack.getType())) {
                stack.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, chase.sharpness);
            }
            give(player, gamer, stack, entry.item.category());
        }
        player.updateInventory();
    }

    @Override
    int armourProtection(Gamer gamer) {
        return chase.protection;
    }

    /** Before the fight and in its first moment, nothing is thrown, eaten nor drunk (the blocks and the sword do). */
    @Override
    boolean itemUsable(ItemStack item) {
        if (item == null || !lockedAtStart(item.getType())) {
            return true;
        }
        return phase == Phase.PLAYING && System.currentTimeMillis() - fightAt >= chase.lockSeconds * 1000L;
    }

    /** The items locked at the start of a round: all but the blocks, the swords and the shears. */
    static boolean lockedAtStart(Material type) {
        return !type.isBlock() && !type.name().endsWith("_SWORD") && type != Material.SHEARS;
    }

    // --- The rounds -----------------------------------------------------------------------------

    /** The fight of the first round begins. */
    @Override
    void started() {
        fightAt = System.currentTimeMillis();
    }

    /** Everyone in the game hears everyone: the teams change at each round. */
    @Override
    boolean chatTeams() {
        return false;
    }

    /** A death ends the player's round, not the game: no final kill counted. */
    @Override
    boolean finalKillsCounted() {
        return false;
    }

    @Override
    void outOfGame(Player victim, Gamer gamer) {
        victim.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "YOU DIED!", ChatColor.GRAY + "You play the next round.");
    }

    /** The clock of the round: one minute left, then the time is up and the one alone has won it. */
    @Override
    void events() {
        if (over || roundOver) {
            return;
        }
        if (seconds == chase.seconds - 60 && chase.seconds > 60) {
            broadcast(ChatColor.YELLOW + "One minute left: " + ChatColor.WHITE + turns.nameOf(turns.rotation.alone())
                    + ChatColor.YELLOW + " wins the round if still alive.", Sound.NOTE_STICKS);
        } else if (seconds >= chase.seconds) {
            broadcast(ChatColor.YELLOW + "Time is up: " + ChatColor.WHITE + turns.nameOf(turns.rotation.alone())
                    + ChatColor.YELLOW + " got away!", Sound.NOTE_PLING);
            roundOver(turns.aloneTeam());
        }
    }

    /**
     * A player gone ends the game at once (a 1v2 needs the three), on the points; the last team
     * standing wins the round.
     */
    @Override
    void checkEnd() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        if (present().size() < gamers.size()) {
            over = true;
            broadcast(ChatColor.GRAY + "A player left: the game ends on the points.", null);
            turns.finish();
            return;
        }
        if (phase != Phase.PLAYING || roundOver) {
            return;
        }
        List<Team> alive = new ArrayList<>();
        for (Team team : teams) {
            for (UUID member : team.members) {
                if (!gamers.get(member).eliminated) {
                    alive.add(team);
                    break;
                }
            }
        }
        if (alive.size() <= 1) {
            roundOver(alive.isEmpty() ? null : alive.get(0));
        }
    }

    /** The round is over: its points, then the next round a moment later, or the end of the game. */
    private void roundOver(Team winner) {
        roundOver = true;
        // nobody fights or builds any more, but everyone moves as they like
        phase = Phase.WAITING;
        boolean last = turns.roundWon(winner);
        sidebars();
        if (last) {
            over = true;
            later(BedFightGame.BETWEEN_ROUNDS_TICKS, turns::finish);
            return;
        }
        later(BedFightGame.BETWEEN_ROUNDS_TICKS, this::nextRound);
    }

    /**
     * The map as it was, another base drawn, the next player alone, everyone on their spawn with
     * the items, a countdown, and the round, its clock from 0.
     */
    private void nextRound() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        seconds = 0;
        instance.rollback();
        utilities.clear();
        setUp();
        teamsBackIn();
        turns.assignTeams();
        base = drawBase();
        roundOver = false;
        phase = Phase.STARTING;
        for (Gamer gamer : gamers.values()) {
            cancel(gamer.respawn);
            gamer.respawn = null;
            gamer.respawning = false;
            gamer.eliminated = false;
            gamer.lastDamager = null;
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            place(player, gamer);
            plugin.lobby().setGameNameTag(player, gamer.team.color.letter() + " " + gamer.team.color.chat());
            roundTitle(player, gamer);
        }
        sidebars();
        cancel(roundCountdown);
        final int[] left = {BedFightGame.ROUND_COUNTDOWN};
        roundCountdown = repeat(20L, 20L, () -> {
            if (phase == Phase.ENDED) {
                cancel(roundCountdown);
                return;
            }
            if (left[0] > 0) {
                broadcast(ChatColor.YELLOW + "Round " + turns.rotation.round() + " starts in " + ChatColor.RED + left[0]
                        + ChatColor.YELLOW + "...", Sound.NOTE_STICKS);
                title(ChatColor.RED + "" + ChatColor.BOLD + left[0], mapLine());
                left[0]--;
                return;
            }
            cancel(roundCountdown);
            roundCountdown = null;
            phase = Phase.PLAYING;
            fightAt = System.currentTimeMillis();
            title(ChatColor.GREEN + "" + ChatColor.BOLD + "RUN!", "");
            sidebars();
        });
    }

    /** The title of a round: who runs. */
    private void roundTitle(Player player, Gamer gamer) {
        player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + turns.rotation.round(), gamer.team == turns.aloneTeam()
                ? ChatColor.GOLD + "You run alone: get away or win" : ChatColor.WHITE + turns.nameOf(turns.rotation.alone())
                + ChatColor.GRAY + " runs alone: catch them");
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.YELLOW + "" + ChatColor.BOLD + modeName + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.YELLOW + ": one runs alone, the two others chase them. One life, no bed.");
        player.sendMessage(ChatColor.YELLOW + "The one alone wins the round by killing both, or by staying alive "
                + clock(chase.seconds) + "; the two others, by killing them.");
        player.sendMessage(ChatColor.YELLOW + turns.rule());
        player.sendMessage(ChatColor.GRAY + "The one alone starts " + chase.lead + " blocks ahead; nothing is thrown, eaten nor"
                + " drunk in the first " + chase.lockSeconds + "s. /spawn takes you back to the lobby.");
        if (gamer.team == turns.aloneTeam()) {
            roundTitle(player, gamer);
        }
    }

    /** The sidebar: the time left, the rounds and the points, the map. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..." : ChatColor.WHITE + "Time left: " + ChatColor.GREEN
                + clock(Math.max(0, chase.seconds - seconds)));
        lines.add("");
        lines.addAll(turns.lines(viewer));
        lines.add(" ");
        lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + mapName(instance.map().world()));
        return lines;
    }
}
