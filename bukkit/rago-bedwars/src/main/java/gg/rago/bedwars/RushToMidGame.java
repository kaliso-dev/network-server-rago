package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

/**
 * Rush to Mid (the analysis of 5/12), 1v1 or 2v2 on a map of Ranked Bed Wars, with the kit of Bed
 * Fight (rush-to-mid.laine-en-plus wool more at each life) and no bed, no forge, no shop. Each point
 * is a race to a goal ({@link RushGoal}), which changes at each point: the diamond generator of the
 * team's side, then the middle of the map, then the base of the other team (where its bed was), and
 * again. A team scores when one of its players holds its goal (rush-to-mid.rayon blocks around it)
 * rush-to-mid.secondes-tenir seconds with no enemy alive in it: an enemy in it stops the clock, and
 * the clock goes back to 0 once nobody of the team is in it. One fights on the way: a death is never
 * the last, the player comes back {@value BedFightGame#RESPAWN_SECONDS} seconds later at most. After
 * each point the map is made as it was and everyone starts again from their island, after a
 * countdown; the first team to rush-to-mid.points-victoire points wins, else the team ahead at
 * rush-to-mid.minutes-max minutes of play, else it is a draw. Main thread only.
 */
final class RushToMidGame extends BedFightGame {

    /** Between a point scored and the map made again for the next one. */
    static final long NEXT_POINT_TICKS = 40L;
    /** Before the end of the game, once its last point is scored. */
    static final long END_TICKS = 20L;
    /** The countdown before each point after the first, everyone frozen on their island. */
    static final int POINT_COUNTDOWN = 3;
    /** The floor of a goal is looked for this far above its point of the map, and this far under it. */
    static final int FLOOR_UP = 3;
    static final int FLOOR_DOWN = 10;
    /** The particles around the edge of a goal, each second. */
    static final int RING = 16;

    /** Where a team holds its goal: a disc around (x, z), from its floor up. */
    static final class Zone {
        final double x;
        final double z;
        /** The height of the feet of a player standing in it. */
        final int floor;
        final double radius;

        Zone(double x, double z, int floor, double radius) {
            this.x = x;
            this.z = z;
            this.floor = floor;
            this.radius = radius;
        }

        boolean contains(Location at) {
            return RushGoal.inZone(at.getX(), at.getY(), at.getZ(), x, floor, z, radius);
        }

        boolean sameAs(Zone other) {
            return Math.abs(x - other.x) < 0.01 && Math.abs(z - other.z) < 0.01 && floor == other.floor;
        }
    }

    private final BedwarsSettings.RushToMidRules rules;
    /** The points of each team. */
    private final int[] points;
    /** The quarters of a second each team has held its goal in this point (see {@link RushGoal#held}). */
    private final int[] held;
    /** True once the other teams were told that this team holds its goal, until its clock goes back to 0. */
    private final boolean[] told;
    /** The goal of this point, and the zone of each team (the mid: the same zone for both). */
    private RushGoal goal;
    private Zone[] zones;
    private int point = 1;
    private boolean pointOver;
    /** The names floating over the goals of this point. */
    private final List<ArmorStand> labels = new ArrayList<>();
    private BukkitTask pointCountdown;

    RushToMidGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.rules = settings.rushToMid();
        this.points = new int[teams.size()];
        this.held = new int[teams.size()];
        this.told = new boolean[teams.size()];
    }

    // --- What Rush to Mid changes ---------------------------------------------------------------

    /** No bed at all: the goals are the points. */
    @Override
    void removeUnusedBeds() {
        World world = instance.world();
        for (BedwarsMap.Team team : instance.map().teams().values()) {
            if (team.bed != null) {
                for (Block half : Instance.bedOf(team.bed.blockIn(world))) {
                    half.setType(Material.AIR, false);
                }
            }
        }
        for (Team team : teams) {
            team.bed = false;
        }
    }

    /** No defense to free (the beds are gone): the goals of the first point. */
    @Override
    void setUp() {
        newGoal();
    }

    @Override
    Team bedTeam(Block block) {
        return null;
    }

    /** A death is never the last: everyone comes back while the game is on. */
    @Override
    boolean finalDeath(Gamer gamer) {
        return false;
    }

    @Override
    boolean finalKillsCounted() {
        return false;
    }

    /** The kit of Bed Fight and rush-to-mid.laine-en-plus wool more, in the free slots: the bridges of the maps are long. */
    @Override
    ItemStack[] kitOfLife(ItemStack[] contents, Gamer gamer) {
        int left = rules.extraWool;
        if (left <= 0) {
            return contents;
        }
        ItemStack[] kit = Arrays.copyOf(contents, contents.length);
        for (int slot = 0; slot < kit.length && left > 0; slot++) {
            if (kit[slot] == null || kit[slot].getType() == Material.AIR) {
                int amount = Math.min(64, left);
                kit[slot] = kitItem(new ItemStack(Material.WOOL, amount), gamer);
                left -= amount;
            }
        }
        return kit;
    }

    /** No bed to lose: the game's own end, the team ahead at rush-to-mid.minutes-max minutes of play. */
    @Override
    void events() {
        int limit = rules.maxMinutes * 60;
        if (seconds == limit - 60) {
            broadcast(ChatColor.YELLOW + "One minute left.", Sound.NOTE_STICKS);
        } else if (seconds >= limit) {
            Team ahead = ahead();
            broadcast(ChatColor.YELLOW + (ahead == null ? "Time is up: the game ends in a draw."
                    : "Time is up: " + ahead.color.coloured() + ChatColor.YELLOW + " is ahead and wins."), Sound.NOTE_BASS);
            end(ahead);
        }
    }

    /** The particles around each goal. */
    @Override
    void everySecond() {
        if (zones == null || pointOver) {
            return;
        }
        World world = instance.world();
        for (Zone zone : distinctZones()) {
            for (int i = 0; i < RING; i++) {
                double angle = 2 * Math.PI * i / RING;
                world.playEffect(new Location(world, zone.x + Math.cos(angle) * zone.radius, zone.floor + 0.2,
                        zone.z + Math.sin(angle) * zone.radius), Effect.HAPPY_VILLAGER, 0);
            }
        }
    }

    /** Who holds their goal, four times a second; a point to the team that held it long enough. */
    @Override
    void quarter() {
        if (pointOver || zones == null) {
            return;
        }
        int need = holdQuarters();
        boolean changed = false;
        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);
            boolean in = false;
            boolean enemy = false;
            for (Gamer gamer : gamers.values()) {
                Player player = alive(gamer);
                if (player == null || !zones[i].contains(player.getLocation())) {
                    continue;
                }
                if (gamer.team == team) {
                    in = true;
                } else {
                    enemy = true;
                }
            }
            int before = held[i];
            held[i] = RushGoal.held(before, in, enemy);
            if (held[i] == before) {
                continue;
            }
            changed = true;
            if (held[i] == 0) {
                told[i] = false;
                continue;
            }
            if (held[i] >= need) {
                pointScored(team);
                return;
            }
            if (held[i] % 4 == 0) {
                // a note a second, higher and higher
                for (UUID member : team.members) {
                    Player player = Bukkit.getPlayer(member);
                    if (player != null && host.gameOf(member) == this) {
                        player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 0.8f + 0.3f * (held[i] / 4));
                    }
                }
            }
            if (held[i] >= 4 && !told[i]) {
                told[i] = true;
                warnOthers(team);
            }
        }
        if (changed) {
            bars();
            sidebars();
        }
    }

    /** The quarters of a second a goal is held to score. */
    private int holdQuarters() {
        return rules.holdSeconds * 4;
    }

    /** The player of this gamer while they play in this game, alive: not dead, not gone, not watching. */
    private Player alive(Gamer gamer) {
        if (gamer.eliminated || gamer.respawning || !present(gamer)) {
            return null;
        }
        Player player = Bukkit.getPlayer(gamer.id);
        return player == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR ? null : player;
    }

    /** The other teams hear that this one holds its goal: time to stop it. */
    private void warnOthers(Team team) {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || gamer.team == team || host.gameOf(gamer.id) != this) {
                continue;
            }
            String what = goal == RushGoal.MID ? "the mid" : goal == RushGoal.DIAMOND ? "their diamond" : "your base";
            player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "! " + team.color.coloured() + ChatColor.RED + " is holding "
                    + what + ": stop them!");
            player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 0.6f);
        }
    }

    /** The experience bar of each player: how long their team has held its goal. */
    private void bars() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            int team = teams.indexOf(gamer.team);
            if (player != null && team >= 0 && host.gameOf(gamer.id) == this) {
                player.setExp(Math.min(0.99f, held[team] / (float) holdQuarters()));
            }
        }
    }

    // --- Points ---------------------------------------------------------------------------------

    /** A point to this team: then the next point, the map made as it was, or the end. */
    private void pointScored(Team winner) {
        pointOver = true;
        // nobody fights or builds any more, but everyone moves as they like
        phase = Phase.WAITING;
        int index = teams.indexOf(winner);
        points[index]++;
        broadcast(winner.color.coloured() + ChatColor.YELLOW + " held " + targetOf(winner) + ChatColor.YELLOW + " and scores! "
                + score(), Sound.LEVEL_UP);
        ding(winner);
        Arrays.fill(held, 0);
        Arrays.fill(told, false);
        bars();
        if (points[index] >= rules.pointsToWin) {
            later(END_TICKS, () -> {
                if (phase != Phase.ENDED) {
                    end(winner);
                }
            });
            sidebars();
            return;
        }
        later(NEXT_POINT_TICKS, () -> nextPoint(winner));
        sidebars();
    }

    /** What this team held, in the chat: "their diamond", "the mid", "the Blue base". */
    private String targetOf(Team team) {
        switch (goal) {
            case DIAMOND:
                return "their diamond";
            case MID:
                return "the mid";
            default:
                return "the " + enemyOf(team).color.coloured() + ChatColor.YELLOW + " base";
        }
    }

    /** The team whose base this one rushes: the next one. */
    private Team enemyOf(Team team) {
        return teams.get((teams.indexOf(team) + 1) % teams.size());
    }

    /**
     * The map as it was, the goal of the next point, everyone on their island with their kit, and
     * the race, after a countdown.
     */
    private void nextPoint(Team lastWinner) {
        if (phase == Phase.ENDED) {
            return;
        }
        point++;
        pointOver = false;
        instance.rollback();
        utilities.clear();
        removeUnusedBeds();
        newGoal();
        phase = Phase.STARTING;
        for (Gamer gamer : gamers.values()) {
            cancel(gamer.respawn);
            gamer.respawn = null;
            gamer.respawning = false;
            gamer.lastDamager = null;
            if (!present(gamer)) {
                continue;
            }
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null) {
                place(player, gamer);
                String last = gamer.team == lastWinner ? ChatColor.GOLD + "Point won" : ChatColor.RED + "Point lost";
                player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + goalTitle(gamer.team).toUpperCase(Locale.ROOT),
                        last + ChatColor.GRAY + " · " + score());
                player.sendMessage(ChatColor.YELLOW + "Point " + point + ": hold " + goalText(gamer.team) + ChatColor.YELLOW
                        + " for " + rules.holdSeconds + " seconds.");
            }
        }
        sidebars();
        cancel(pointCountdown);
        final int[] left = {POINT_COUNTDOWN};
        pointCountdown = repeat(20L, 20L, () -> {
            if (phase == Phase.ENDED) {
                cancel(pointCountdown);
                return;
            }
            if (left[0] > 0) {
                title(ChatColor.RED + "" + ChatColor.BOLD + left[0], "");
                for (Gamer gamer : gamers.values()) {
                    Player player = Bukkit.getPlayer(gamer.id);
                    if (player != null && host.gameOf(gamer.id) == this) {
                        player.playSound(player.getLocation(), Sound.NOTE_STICKS, 1f, 1f);
                    }
                }
                left[0]--;
                return;
            }
            cancel(pointCountdown);
            pointCountdown = null;
            phase = Phase.PLAYING;
            go();
            sidebars();
        });
    }

    /** The first point starts: the goal on everyone's screen. */
    @Override
    void started() {
        go();
    }

    /** "GO!", and the goal of each team under it. */
    private void go() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.YELLOW + "Hold " + goalText(gamer.team));
            }
        }
    }

    /** The goal of the point after the points scored, its zones, and their names over them. */
    private void newGoal() {
        World world = instance.world();
        BedwarsMap map = instance.map();
        int scored = 0;
        for (int value : points) {
            scored += value;
        }
        goal = RushGoal.of(scored, !map.diamonds().isEmpty());
        zones = new Zone[teams.size()];
        for (int i = 0; i < teams.size(); i++) {
            zones[i] = zoneOf(i, world, map);
            for (int j = 0; j < i; j++) {
                if (zones[i].sameAs(zones[j])) {
                    // one zone for both teams (the mid): fought for
                    zones[i] = zones[j];
                }
            }
        }
        Arrays.fill(held, 0);
        Arrays.fill(told, false);
        removeLabels();
        for (int i = 0; i < zones.length; i++) {
            if (i > 0 && zones[i] == zones[0]) {
                continue;
            }
            Team team = teams.get(i);
            boolean shared = zones.length > 1 && zones[i] == zones[(i + 1) % zones.length];
            String top = shared ? ChatColor.GOLD + "" + ChatColor.BOLD + goal.title.toUpperCase(Locale.ROOT)
                    : team.color.chat() + "" + ChatColor.BOLD + team.color.displayName().toUpperCase(Locale.ROOT) + " GOAL";
            Location at = new Location(world, zones[i].x, zones[i].floor + 2.6, zones[i].z);
            labels.add(label(at, top));
            labels.add(label(at.clone().subtract(0, 0.3, 0), ChatColor.YELLOW + (shared ? "" : goal.title + ChatColor.GRAY + " · ")
                    + ChatColor.YELLOW + "hold " + rules.holdSeconds + " s"));
        }
    }

    /** The zone of this team for the goal of the point. */
    private Zone zoneOf(int index, World world, BedwarsMap map) {
        Team team = teams.get(index);
        switch (goal) {
            case DIAMOND: {
                List<double[]> spots = new ArrayList<>();
                for (MapPoint diamond : map.diamonds()) {
                    spots.add(new double[] {diamond.x(), diamond.z()});
                }
                MapPoint spawn = team.points.spawn;
                MapPoint diamond = map.diamonds().get(RushGoal.nearest(spots, spawn.x(), spawn.z()));
                return zoneAt(world, diamond.blockX() + 0.5, diamond.blockZ() + 0.5, diamond.blockY());
            }
            case MID:
                return midZone(world, map);
            default: {
                Team enemy = enemyOf(team);
                MapPoint bed = enemy.bedPoint() != null ? enemy.bedPoint() : enemy.points.spawn;
                return zoneAt(world, bed.blockX() + 0.5, bed.blockZ() + 0.5, bed.blockY());
            }
        }
    }

    /**
     * The middle of the map: halfway between the spawns of the two teams (the centre of the maps of
     * Ranked Bed Wars), at the height of the emerald generator nearest it (else of the spawns).
     */
    private Zone midZone(World world, BedwarsMap map) {
        MapPoint one = teams.get(0).points.spawn;
        MapPoint other = teams.get(teams.size() > 1 ? 1 : 0).points.spawn;
        double x = (one.x() + other.x()) / 2;
        double z = (one.z() + other.z()) / 2;
        int anchor = (int) Math.floor((one.y() + other.y()) / 2);
        List<double[]> spots = new ArrayList<>();
        for (MapPoint emerald : map.emeralds()) {
            spots.add(new double[] {emerald.x(), emerald.z()});
        }
        int nearest = RushGoal.nearest(spots, x, z);
        if (nearest >= 0) {
            anchor = map.emeralds().get(nearest).blockY();
        }
        return zoneAt(world, Math.floor(x) + 0.5, Math.floor(z) + 0.5, anchor);
    }

    /** A zone around (x, z), on the ground nearest under this height; at this height over the void or a hole. */
    private Zone zoneAt(World world, double x, double z, int anchorY) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        int floor = RushGoal.floor(anchorY, FLOOR_UP, FLOOR_DOWN, y -> world.getBlockAt(blockX, y, blockZ).getType().isSolid());
        return new Zone(x, z, floor == Integer.MIN_VALUE ? anchorY : floor, rules.radius);
    }

    /** Each zone of the point once (the mid is the zone of both teams). */
    private List<Zone> distinctZones() {
        List<Zone> distinct = new ArrayList<>();
        for (Zone zone : zones) {
            if (!distinct.contains(zone)) {
                distinct.add(zone);
            }
        }
        return distinct;
    }

    private void removeLabels() {
        for (ArmorStand label : labels) {
            label.remove();
        }
        labels.clear();
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        removeLabels();
    }

    /** The goal of this team on the sidebar and the titles: "Diamond", "Mid", "Blue base". */
    private String goalTitle(Team team) {
        return goal == RushGoal.BASE ? enemyOf(team).color.displayName() + " base" : goal.title;
    }

    /** The goal of this team in a sentence: "your diamond generator", "the Blue base". */
    private String goalText(Team team) {
        return goal == RushGoal.BASE ? "the " + enemyOf(team).color.coloured() + ChatColor.YELLOW + " base" : goal.what;
    }

    /** The team ahead in points, or null when they are level. */
    private Team ahead() {
        Team best = null;
        boolean level = false;
        for (int i = 0; i < teams.size(); i++) {
            if (best == null || points[i] > points[teams.indexOf(best)]) {
                best = teams.get(i);
                level = false;
            } else if (points[i] == points[teams.indexOf(best)]) {
                level = true;
            }
        }
        return level ? null : best;
    }

    /** "Red 2 - 1 Blue". */
    private String score() {
        if (teams.size() == 2) {
            return teams.get(0).color.coloured() + " " + teams.get(0).color.chat() + points[0] + ChatColor.GRAY + " - "
                    + teams.get(1).color.chat() + points[1] + " " + teams.get(1).color.coloured();
        }
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < teams.size(); i++) {
            parts.add(teams.get(i).color.chat() + "" + points[i]);
        }
        return String.join(ChatColor.GRAY + " - ", parts);
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured() + ChatColor.GREEN
                + " team. Race to the goal and hold it " + rules.holdSeconds + " seconds with no enemy in it to score: your"
                + " diamond, then the mid, then the other base, and again. First to " + rules.pointsToWin + " points.");
        player.sendMessage(ChatColor.GRAY + "No bed: fight on the way, you come back after a death. Your kit at each life (edit it"
                + " in the lobby), with more wool. /spawn takes you back to the lobby.");
    }

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.WHITE + "Goal: " + ChatColor.GOLD + (goal == null ? "-" : goalTitle(viewer.team)));
        lines.add(ChatColor.WHITE + "Point " + ChatColor.GREEN + point + ChatColor.GRAY + " - first to " + rules.pointsToWin);
        lines.add("");
        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);
            String hold = held[i] > 0 ? ChatColor.GOLD + " " + String.format(Locale.ROOT, "%.1f", held[i] / 4.0) + "/"
                    + rules.holdSeconds + "s" : "";
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + ChatColor.GREEN + points[i]
                    + hold + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        lines.add(ChatColor.WHITE + "Time left: " + ChatColor.GREEN + clock(Math.max(0, rules.maxMinutes * 60 - seconds)));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        return lines;
    }
}
