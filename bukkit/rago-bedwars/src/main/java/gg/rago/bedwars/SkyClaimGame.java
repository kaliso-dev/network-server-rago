package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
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
import org.bukkit.inventory.PlayerInventory;

/**
 * Sky Claim (Abel's list of new modes, item 2: « 2v2 et 4v4, ~4 min : chaque laine de sa couleur
 * posée au-dessus du vide rapporte 1 point ... le pont, c'est le score »), in 2v2 and 4v4 on its
 * own map, RagoClaim ({@link SkyClaimMap}). Each team covers the void of the Field with its wool;
 * every sky-claim.pulsation-secondes seconds (a pulse), each square of void a team's wool covers
 * pays it a point ({@link SkyClaimTerritory}): 3 in the Crown, 2 in the Eyrie and the Hollow, all
 * of it doubled in the final minute. Fireballs, TNT and shears erase the other team's wool. At
 * sky-claim.duree-secondes the most points wins.
 *
 * <p>Why pulses rather than a point a block placed (the choice of Claude, to confirm with Abel): a
 * point a block would make the game a race of placing, whatever is erased after; with pulses a
 * square pays for as long as it stands, so the bridge a team holds is its income, holding it is
 * defending it, erasing theirs cuts their income for the rest of the game (not the points they
 * already have), and the score of each team goes up before everyone's eyes, pulse after pulse. A
 * block placed a second before a pulse pays as much as one placed long before: only what stands
 * counts, never how long it stood.
 *
 * <p>No bed: a death is never the last, the player comes back {@value BedFightGame#RESPAWN_SECONDS}
 * seconds later at most, with the kit of Sky Claim (the lobby's kit editor; else {@link #CLAIM_KIT})
 * but only the wool, fireballs and TNT they had when they died (a death never fills them up). The
 * refills come to everyone on their own clocks (sky-claim: in config.yml); a kill gives wool and a
 * fireball; a team well behind, or with fewer players there, gets a fireball more between two
 * refills. The final minute fills everyone's wool. A team whose lead reaches
 * sky-claim.ecart-victoire-par-joueur points per player wins at once. Main thread only.
 */
final class SkyClaimGame extends BedFightGame {

    /** The kit of Sky Claim when the lobby has none for the mode: the materials, with their amount. */
    static final String[] CLAIM_KIT = {"WOOD_SWORD", "SHEARS", "WOOL 64", "FIREBALL 2", "TNT"};
    /** What a player comes back with as they had it at their death, no more. */
    static final Material[] CARRIED = {Material.WOOL, Material.FIREBALL, Material.TNT};
    static final String ON_SPAWN = "You can't place blocks on a spawn!";
    static final String OUT_OF_ARENA = "You can't build this far out!";
    /** A blast that erases at least this many squares of the other team is told to everyone. */
    static final int BIG_ERASE = 8;
    /** No lead taken is told in the first seconds, nor two titles of it closer than this. */
    static final int QUIET_START_SECONDS = 15;
    static final int LEAD_TITLE_SECONDS = 15;
    /** A team is the underdog by its points only once the leader has this many. */
    static final long UNDERDOG_FLOOR = 100;

    /** What a player did, for the sidebar and the end summary. */
    static final class Record {
        /** The points their blocks paid. */
        long points;
        /** The blocks of the other team they erased, over the void of the Field. */
        int erased;
    }

    private final BedwarsSettings.SkyClaimRules rules;
    private final SkyClaimTerritory territory = new SkyClaimTerritory();
    /** For each team (as in teams): its points, what the last pulse paid it, the squares it covered then. */
    private final long[] points;
    private final long[] income;
    private final int[] squares;
    /** The team holding the Crown, the Eyrie and the Hollow at the last pulse, -1 for none. */
    private final int[] holders = {-1, -1, -1};
    private int leader = -1;
    private int leadToldAt = -LEAD_TITLE_SECONDS;
    private final Map<UUID, Record> records = new HashMap<>();
    /** What each player had of wool, fireballs and TNT at their death, until they come back. */
    private final Map<UUID, Map<Material, Integer>> carried = new HashMap<>();
    /** The names floating over the zones. */
    private final List<ArmorStand> labels = new ArrayList<>();

    SkyClaimGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.rules = settings.skyClaim();
        points = new long[teams.size()];
        income = new long[teams.size()];
        squares = new int[teams.size()];
    }

    // --- What Sky Claim changes -----------------------------------------------------------------

    /** No bed at all: a bed on a bed point of the map goes. */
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

    /** No defense to free: the names over the zones, with what a square of each pays. */
    @Override
    void setUp() {
        World world = instance.world();
        label(world, 0.5, SkyClaimMap.FLOOR + 2.6, 0.5, "THE CROWN", rules.crownWeight);
        label(world, 0.5, SkyClaimMap.HIGH + 2.6, -SkyClaimMap.SPIRE_Z + 0.5, "THE EYRIE", rules.sideWeight);
        label(world, 0.5, SkyClaimMap.LOW + 2.6, SkyClaimMap.SPIRE_Z + 0.5, "THE HOLLOW", rules.sideWeight);
    }

    private void label(World world, double x, double y, double z, String name, int weight) {
        Location at = new Location(world, x, y, z);
        labels.add(label(at, ChatColor.GOLD + "" + ChatColor.BOLD + name));
        labels.add(label(at.clone().subtract(0, 0.3, 0), ChatColor.YELLOW + "Each square x" + weight));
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

    /**
     * Leather armour of the team's colour and the kit of Sky Claim, at each life, each item where the
     * player had put it; after a death, only the wool, fireballs and TNT they had then.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        gamer.armor = 0;
        wearArmor(player, gamer);
        ItemStack[] kit = lobbyKit(player, gamer);
        if (kit == null) {
            kit = items(CLAIM_KIT);
            for (int i = 0; i < kit.length; i++) {
                kit[i] = kitItem(kit[i], gamer);
            }
        }
        Map<Material, Integer> had = carried.remove(gamer.id);
        if (had != null) {
            kit = carried(kit, had);
        }
        inventory.setContents(arranged(kit, layouts.get(gamer.id)));
        player.updateInventory();
    }

    /** What the player has of wool, fireballs and TNT as they die: they come back with it. */
    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        super.beforeDeath(victim, gamer);
        ItemStack[] contents = victim.getInventory().getContents();
        Map<Material, Integer> had = new EnumMap<>(Material.class);
        for (Material type : CARRIED) {
            had.put(type, RailRushGame.count(contents, type));
        }
        carried.put(gamer.id, had);
    }

    /**
     * The kit with these amounts instead of its own for their materials: each stack of one of them
     * holds what is left of its amount (a stack at most), the stacks left empty go.
     */
    static ItemStack[] carried(ItemStack[] kit, Map<Material, Integer> amounts) {
        Map<Material, Integer> left = new EnumMap<>(Material.class);
        left.putAll(amounts);
        ItemStack[] given = new ItemStack[kit.length];
        for (int i = 0; i < kit.length; i++) {
            ItemStack item = kit[i];
            Integer amount = item == null ? null : left.get(item.getType());
            if (amount == null) {
                given[i] = item;
                continue;
            }
            int here = Math.min(amount, item.getMaxStackSize());
            left.put(item.getType(), amount - here);
            if (here > 0) {
                ItemStack stack = item.clone();
                stack.setAmount(here);
                given[i] = stack;
            }
        }
        return given;
    }

    /** The blocks of the map never break. */
    @Override
    boolean breaksMap(Block block) {
        return false;
    }

    /** Nothing on a spawn pad, nothing far out of the map. */
    @Override
    String refusedPlace(Player player, Block block) {
        if (SkyClaimMap.onSpawn(block.getX(), block.getY(), block.getZ())) {
            return ON_SPAWN;
        }
        return SkyClaimMap.outOfArena(block.getX(), block.getZ()) ? OUT_OF_ARENA : null;
    }

    /** A block of wool in the player's team's colour is a claim: it pays at the pulses while it stands where it counts. */
    @Override
    @SuppressWarnings("deprecation") // Block#getData: the colour of the wool in 1.8
    void placed(Player player, Block block) {
        Gamer gamer = gamer(player.getUniqueId());
        if (gamer == null || block.getType() != Material.WOOL || block.getData() != gamer.team.color.woolData()) {
            return;
        }
        territory.claim(block.getX(), block.getY(), block.getZ(), teams.indexOf(gamer.team), gamer.id);
    }

    /** A block broken (shears): no longer a claim; one of the other team's over the void is erased. */
    @Override
    void broke(Player player, Block block) {
        Gamer gamer = gamer(player.getUniqueId());
        if (erased(gamer, block) && gamer != null) {
            record(gamer.id).erased++;
        }
    }

    /**
     * A fireball or a TNT blew these blocks up: their claims go, those of the other team over the
     * void are erased by the author; a big one is told to everyone, its title to the team that lost them.
     */
    @Override
    void blasted(UUID author, List<Block> blocks) {
        Gamer gamer = author == null ? null : gamer(author);
        int erased = 0;
        int victim = -1;
        for (Block block : blocks) {
            SkyClaimTerritory.Claim claim = territory.at(block.getX(), block.getY(), block.getZ());
            if (erased(gamer, block)) {
                erased++;
                victim = claim.team;
            }
        }
        if (gamer == null || erased == 0) {
            return;
        }
        record(gamer.id).erased += erased;
        if (erased < BIG_ERASE || phase != Phase.PLAYING || victim < 0) {
            return;
        }
        Team lost = teams.get(victim);
        broadcast(gamer.coloured() + ChatColor.YELLOW + " blew up " + ChatColor.WHITE + erased + " "
                + lost.color.coloured() + ChatColor.YELLOW + " blocks!", null);
        for (UUID member : lost.members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null && host.gameOf(member) == this) {
                player.sendTitle("", ChatColor.RED + "-" + erased + " blocks " + ChatColor.GRAY + "by " + gamer.coloured());
            }
        }
    }

    /**
     * This block is no longer a claim; true if it was one of a team other than the gamer's (or
     * nobody's: null) over the void of the Field, so erased.
     */
    private boolean erased(Gamer gamer, Block block) {
        SkyClaimTerritory.Claim claim = territory.remove(block.getX(), block.getY(), block.getZ());
        return claim != null && (gamer == null || claim.team != teams.indexOf(gamer.team))
                && SkyClaimMap.counts(block.getX(), block.getY(), block.getZ());
    }

    private Record record(UUID player) {
        Record record = records.get(player);
        if (record == null) {
            record = new Record();
            records.put(player, record);
        }
        return record;
    }

    /** A kill gives its author wool and a fireball, never past the most. */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        Player killer = author == null ? null : alive(author);
        if (killer == null) {
            return;
        }
        int wool = refill(killer, author, Material.WOOL, rules.woolPerKill, rules.woolMax);
        int fireballs = refill(killer, author, Material.FIREBALL, rules.fireballsPerKill, rules.fireballsMax);
        if (wool > 0 || fireballs > 0) {
            killer.sendMessage(ChatColor.GRAY + "Kill: " + (wool > 0 ? "+" + wool + " wool" : "")
                    + (wool > 0 && fireballs > 0 ? ", " : "") + (fireballs > 0 ? "+" + fireballs + " fireball" : ""));
        }
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        for (ArmorStand label : labels) {
            label.remove();
        }
        labels.clear();
    }

    // --- The pulses and the clock ---------------------------------------------------------------

    /** True in the final minute (sky-claim.minute-finale-secondes), when the squares pay more. */
    private boolean inFinal() {
        return rules.finalSeconds > 0 && seconds > rules.duration - rules.finalSeconds;
    }

    /** The pulses; the final minute; the last seconds counted down; at sky-claim.duree-secondes, the most points wins. */
    @Override
    void events() {
        if (seconds > 0 && seconds % rules.pulseSeconds == 0) {
            pulse();
            if (phase != Phase.PLAYING) {
                return;
            }
        }
        int left = rules.duration - seconds;
        if (rules.finalSeconds > 0 && left == rules.finalSeconds) {
            finalMinute();
        }
        if (left <= 0) {
            timeUp();
        } else if (left <= 5) {
            title(ChatColor.RED + "" + ChatColor.BOLD + left, mapLine());
            sound(Sound.NOTE_STICKS);
        }
    }

    /**
     * A pulse: the claims whose wool went are forgotten, each square covered pays its team, the
     * zones and the lead change hands (told to everyone), and a lead too big ends the game.
     */
    @SuppressWarnings("deprecation") // Block#getData: the colour of the wool in 1.8
    private void pulse() {
        World world = instance.world();
        territory.check((x, y, z, team) -> {
            Block block = world.getBlockAt(x, y, z);
            return block.getType() == Material.WOOL && block.getData() == teams.get(team).color.woolData();
        });
        SkyClaimTerritory.Pulse pulse = territory.pulse(teams.size(), rules.crownWeight, rules.sideWeight,
                inFinal() ? rules.finalMultiplier : 1);
        for (int team = 0; team < teams.size(); team++) {
            points[team] += pulse.income[team];
            income[team] = pulse.income[team];
            squares[team] = pulse.squares[team];
        }
        for (Map.Entry<UUID, Long> earned : pulse.earned.entrySet()) {
            record(earned.getKey()).points += earned.getValue();
        }
        zones(pulse);
        lead();
        mercy();
    }

    /** Each zone held by another team than at the last pulse: told to everyone when a team takes it. */
    private void zones(SkyClaimTerritory.Pulse pulse) {
        for (int zone = 0; zone < holders.length; zone++) {
            int holder = SkyClaimTerritory.holder(pulse.zones[zone]);
            if (holder == holders[zone]) {
                continue;
            }
            holders[zone] = holder;
            if (holder >= 0) {
                int weight = zone + 1 == SkyClaimMap.CROWN ? rules.crownWeight : rules.sideWeight;
                broadcast(teams.get(holder).color.coloured() + ChatColor.YELLOW + " holds the " + ChatColor.WHITE
                        + SkyClaimMap.ZONE_NAMES[zone + 1] + ChatColor.YELLOW + " (each square x" + weight + ")",
                        Sound.NOTE_PLING);
            }
        }
    }

    /** The lead changed hands: told to everyone, with a title now and then (never in the first seconds). */
    private void lead() {
        int now = leaderOf(points);
        if (now < 0 || now == leader) {
            return;
        }
        int before = leader;
        leader = now;
        if (before < 0 || seconds < QUIET_START_SECONDS) {
            return;
        }
        String line = teams.get(now).color.coloured() + ChatColor.YELLOW + " takes the lead!";
        broadcast(line, Sound.NOTE_PLING);
        if (seconds - leadToldAt >= LEAD_TITLE_SECONDS) {
            leadToldAt = seconds;
            title("", line);
        }
    }

    /** The mercy rule: a lead of sky-claim.ecart-victoire-par-joueur points per player of a team wins at once. */
    private void mercy() {
        if (teams.size() < 2) {
            return;
        }
        int top = leaderOf(points);
        if (top < 0 || !mercy(lead(points, top), rules.mercyPerPlayer, teamSize())) {
            return;
        }
        broadcast(ChatColor.YELLOW + "Mercy rule: " + teams.get(top).color.coloured() + ChatColor.YELLOW + " lead by "
                + ChatColor.WHITE + number(lead(points, top)) + ChatColor.YELLOW + " points and win!", Sound.LEVEL_UP);
        end(teams.get(top));
    }

    /** The final minute: the squares pay sky-claim.multiplicateur-final times more, and everyone's wool is full. */
    private void finalMinute() {
        String name = rules.finalSeconds == 60 ? "FINAL MINUTE" : "LAST " + rules.finalSeconds + " SECONDS";
        String pays = rules.finalMultiplier > 1 ? "Every square pays x" + rules.finalMultiplier : "Hold your squares";
        title(ChatColor.GOLD + "" + ChatColor.BOLD + name, ChatColor.YELLOW + pays);
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + name + "! " + ChatColor.YELLOW + pays
                + " until the end; your wool is full again.", Sound.ENDERDRAGON_GROWL);
        for (Gamer gamer : gamers.values()) {
            Player player = alive(gamer);
            if (player != null) {
                refill(player, gamer, Material.WOOL, rules.woolMax, rules.woolMax);
            }
        }
    }

    /** Time is up: the most points wins; level, the team covering more squares; level again, a draw. */
    private void timeUp() {
        int winner = winner(points, squares);
        broadcast(ChatColor.YELLOW + (winner < 0 ? "Time is up: level on points and squares, the game ends in a draw."
                : "Time is up: " + teams.get(winner).color.coloured() + ChatColor.YELLOW + " win with " + ChatColor.WHITE
                        + number(points[winner]) + ChatColor.YELLOW + " points."), Sound.NOTE_BASS);
        end(winner < 0 ? null : teams.get(winner));
    }

    /** Wool, fireballs and TNT for each player on their clocks; the action bar; the outlines of the zones. */
    @Override
    void everySecond() {
        boolean[] underdogs = underdogs();
        for (Gamer gamer : gamers.values()) {
            Player player = alive(gamer);
            if (player == null) {
                continue;
            }
            if (every(rules.woolSeconds)) {
                refill(player, gamer, Material.WOOL, rules.woolRefill, rules.woolMax);
            }
            if (every(rules.fireballSeconds) || underdogs[teams.indexOf(gamer.team)] && halfway(rules.fireballSeconds)) {
                refill(player, gamer, Material.FIREBALL, 1, rules.fireballsMax);
            }
            if (every(rules.tntSeconds)) {
                refill(player, gamer, Material.TNT, 1, rules.tntMax);
            }
        }
        String bar = bar();
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this) {
                plugin.lobby().actionBar(player, bar);
            }
        }
        outlines();
    }

    private boolean every(int period) {
        return period > 0 && seconds > 0 && seconds % period == 0;
    }

    /** Half-way between two refills of this period. */
    private boolean halfway(int period) {
        return period >= 2 && seconds > period / 2 && seconds % period == period / 2;
    }

    /** For each team, true if it is the underdog now ({@link #underdog}). */
    private boolean[] underdogs() {
        int[] present = new int[teams.size()];
        for (Gamer gamer : gamers.values()) {
            if (!gamer.eliminated && present(gamer)) {
                present[teams.indexOf(gamer.team)]++;
            }
        }
        long best = 0;
        int most = 0;
        for (int team = 0; team < teams.size(); team++) {
            best = Math.max(best, points[team]);
            most = Math.max(most, present[team]);
        }
        boolean[] underdogs = new boolean[teams.size()];
        for (int team = 0; team < teams.size(); team++) {
            underdogs[team] = teams.size() > 1 && underdog(points[team], best, present[team], most, rules.underdogPercent);
        }
        return underdogs;
    }

    private static int refill(Player player, Gamer gamer, Material type, int more, int most) {
        int amount = RailRushGame.refillAmount(RailRushGame.count(player.getInventory().getContents(), type), more, most);
        if (amount > 0) {
            player.getInventory().addItem(kitItem(new ItemStack(type, amount), gamer));
        }
        return amount;
    }

    /** The player of this gamer while they play in this game, alive: not dead, not gone, not watching. */
    private Player alive(Gamer gamer) {
        if (gamer.eliminated || gamer.respawning || !present(gamer)) {
            return null;
        }
        Player player = Bukkit.getPlayer(gamer.id);
        return player == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR ? null : player;
    }

    private void sound(Sound sound) {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this) {
                player.playSound(player.getLocation(), sound, 1f, 1f);
            }
        }
    }

    // --- The rules, without a server ------------------------------------------------------------

    /** The team with the most points, or -1 when the first are level. */
    static int leaderOf(long[] points) {
        int best = -1;
        boolean level = false;
        for (int team = 0; team < points.length; team++) {
            if (best < 0 || points[team] > points[best]) {
                best = team;
                level = false;
            } else if (points[team] == points[best]) {
                level = true;
            }
        }
        return level ? -1 : best;
    }

    /** How far this team is ahead of the best of the others (or behind, negative). */
    static long lead(long[] points, int team) {
        long others = Long.MIN_VALUE;
        for (int other = 0; other < points.length; other++) {
            if (other != team) {
                others = Math.max(others, points[other]);
            }
        }
        return others == Long.MIN_VALUE ? 0 : points[team] - others;
    }

    /** The winner when time is up: the most points; level, the most squares covered; level again, -1 (a draw). */
    static int winner(long[] points, int[] squares) {
        int top = leaderOf(points);
        if (top >= 0 || points.length == 0) {
            return top;
        }
        long best = Long.MIN_VALUE;
        for (long value : points) {
            best = Math.max(best, value);
        }
        int winner = -1;
        boolean level = false;
        for (int team = 0; team < points.length; team++) {
            if (points[team] != best) {
                continue;
            }
            if (winner < 0 || squares[team] > squares[winner]) {
                winner = team;
                level = false;
            } else if (squares[team] == squares[winner]) {
                level = true;
            }
        }
        return level ? -1 : winner;
    }

    /** True if this lead ends the game: perPlayer points (0: never) for each player of the biggest team. */
    static boolean mercy(long lead, int perPlayer, int teamSize) {
        return perPlayer > 0 && lead >= (long) perPlayer * Math.max(1, teamSize);
    }

    /**
     * True if a team is the underdog, and gets a fireball more between two refills: fewer players
     * there than the team with the most, or behind the leader (who has at least
     * {@value #UNDERDOG_FLOOR} points) by percent of the leader's points or more. Never with percent 0.
     */
    static boolean underdog(long points, long best, int present, int mostPresent, int percent) {
        if (percent <= 0) {
            return false;
        }
        if (present < mostPresent) {
            return true;
        }
        return best >= UNDERDOG_FLOOR && (best - points) * 100 >= (long) percent * best;
    }

    /** A number of points as the players read it: 12,480. */
    static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    // --- What the players see -------------------------------------------------------------------

    /** The line over the hotbar: each team's points and last income, the next pulse, the final multiplier. */
    private String bar() {
        StringBuilder bar = new StringBuilder();
        for (int team = 0; team < teams.size(); team++) {
            if (team > 0) {
                bar.append(ChatColor.DARK_GRAY).append("  |  ");
            }
            bar.append(teams.get(team).color.chat()).append(number(points[team])).append(ChatColor.GRAY).append(" (+")
                    .append(income[team]).append(')');
        }
        int next = rules.pulseSeconds - seconds % rules.pulseSeconds;
        bar.append(ChatColor.DARK_GRAY).append("  |  ").append(ChatColor.WHITE).append("Pulse in ").append(next).append('s');
        if (inFinal() && rules.finalMultiplier > 1) {
            bar.append(' ').append(ChatColor.GOLD).append(ChatColor.BOLD).append('x').append(rules.finalMultiplier);
        }
        return bar.toString();
    }

    /** The outline of each zone in coloured dust, in the colour of the team holding it (white: nobody). */
    private void outlines() {
        World world = instance.world();
        int crown = SkyClaimMap.CROWN_HALF;
        int sideX = SkyClaimMap.SIDE_HALF_X;
        outline(world, holders[0], -crown, crown, -crown, crown, SkyClaimMap.FLOOR + 1);
        outline(world, holders[1], -sideX, sideX, -SkyClaimMap.FIELD_Z, -SkyClaimMap.SIDE_NEAR, SkyClaimMap.HIGH + 1);
        outline(world, holders[2], -sideX, sideX, SkyClaimMap.SIDE_NEAR, SkyClaimMap.FIELD_Z, SkyClaimMap.LOW + 1);
    }

    /** The border of the columns x1..x2, z1..z2 at height y, a speck of dust each block. */
    private void outline(World world, int holder, int x1, int x2, int z1, int z2, int y) {
        Color colour = holder < 0 ? Color.WHITE : teams.get(holder).color.leather();
        // the redstone dust takes its colour from the offsets, 0 to 1 (0 red: the client makes it 1)
        float red = Math.max(0.001f, colour.getRed() / 255f);
        float green = colour.getGreen() / 255f;
        float blue = colour.getBlue() / 255f;
        for (int x = x1; x <= x2 + 1; x++) {
            dust(world, x, y, z1, red, green, blue);
            dust(world, x, y, z2 + 1, red, green, blue);
        }
        for (int z = z1 + 1; z <= z2; z++) {
            dust(world, x1, y, z, red, green, blue);
            dust(world, x2 + 1, y, z, red, green, blue);
        }
    }

    private static void dust(World world, double x, double y, double z, float red, float green, float blue) {
        world.spigot().playEffect(new Location(world, x, y, z), Effect.COLOURED_DUST, 0, 0, red, green, blue, 1f, 0, 48);
    }

    /** "GO!", and what to do under it. */
    @Override
    void started() {
        title(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.YELLOW + "Cover the void with your wool");
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + ": you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team. Cover the void between the bases with your wool:"
                + " every " + rules.pulseSeconds + " s, each square of void your wool covers scores for your team.");
        player.sendMessage(ChatColor.GRAY + "The Crown (middle) pays x" + rules.crownWeight + ", the Eyrie (high, north)"
                + " and the Hollow (low, south) x" + rules.sideWeight + (rules.finalMultiplier > 1 ? ", the last minute"
                + " x" + rules.finalMultiplier : "") + ". A pillar is one square: bridges score. Fireballs, TNT and"
                + " shears erase their wool.");
        player.sendMessage(ChatColor.GRAY + "No bed: you come back after a death with the wool, fireballs and TNT you had."
                + " The most points at " + clock(rules.duration) + " wins. /spawn takes you back to the lobby.");
    }

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        String left = clock(Math.max(0, rules.duration - seconds));
        lines.add(inFinal() && rules.finalMultiplier > 1
                ? ChatColor.GOLD + "" + ChatColor.BOLD + "x" + rules.finalMultiplier + " " + ChatColor.WHITE + "Time left: "
                        + ChatColor.GOLD + left
                : ChatColor.WHITE + "Time left: " + ChatColor.GREEN + left);
        lines.add("");
        int own = teams.indexOf(viewer.team);
        for (int team = 0; team < teams.size(); team++) {
            lines.add(teams.get(team).color.letter() + " " + ChatColor.WHITE + number(points[team]) + ChatColor.GRAY + " +"
                    + income[team] + (team == own ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        StringBuilder zones = new StringBuilder();
        for (int zone = 0; zone < holders.length; zone++) {
            zones.append(zone == 0 ? "" : " ").append(ChatColor.WHITE).append(SkyClaimMap.ZONE_NAMES[zone + 1]).append(' ')
                    .append(holders[zone] < 0 ? ChatColor.GRAY + "-"
                            : teams.get(holders[zone]).color.chat() + teams.get(holders[zone]).color.displayName().substring(0, 1));
        }
        lines.add(zones.toString());
        lines.add(ChatColor.WHITE + "Squares: " + ChatColor.GREEN + (own < 0 ? 0 : squares[own]));
        Record record = records.get(viewer.id);
        lines.add(ChatColor.WHITE + "Erased: " + ChatColor.GREEN + (record == null ? 0 : record.erased) + ChatColor.WHITE
                + "  Kills: " + ChatColor.GREEN + viewer.kills);
        return lines;
    }

    /** The end summary: the final score, the top claimer, eraser and killer. */
    @Override
    List<String> endBoard() {
        List<String> lines = new ArrayList<>();
        StringBuilder score = new StringBuilder("  " + ChatColor.YELLOW + "Final score: ");
        for (int team = 0; team < teams.size(); team++) {
            score.append(team == 0 ? "" : ChatColor.GRAY + " - ").append(teams.get(team).color.chat()).append(number(points[team]));
        }
        lines.add(score.toString());
        Gamer claimer = null;
        Gamer eraser = null;
        Gamer killer = null;
        for (Gamer gamer : gamers.values()) {
            Record record = records.get(gamer.id);
            if (record != null && record.points > 0 && (claimer == null || record.points > records.get(claimer.id).points)) {
                claimer = gamer;
            }
            if (record != null && record.erased > 0 && (eraser == null || record.erased > records.get(eraser.id).erased)) {
                eraser = gamer;
            }
            if (gamer.kills > 0 && (killer == null || gamer.kills > killer.kills)) {
                killer = gamer;
            }
        }
        if (claimer != null) {
            lines.add("  " + ChatColor.YELLOW + ChatColor.BOLD + "Top Claimer" + ChatColor.GRAY + " - " + claimer.coloured()
                    + ChatColor.GRAY + " - " + ChatColor.WHITE + number(records.get(claimer.id).points) + " points");
        }
        if (eraser != null) {
            lines.add("  " + ChatColor.GOLD + ChatColor.BOLD + "Top Eraser" + ChatColor.GRAY + " - " + eraser.coloured()
                    + ChatColor.GRAY + " - " + ChatColor.WHITE + records.get(eraser.id).erased + " blocks");
        }
        if (killer != null) {
            lines.add("  " + ChatColor.RED + ChatColor.BOLD + "Top Killer" + ChatColor.GRAY + " - " + killer.coloured()
                    + ChatColor.GRAY + " - " + ChatColor.WHITE + killer.kills);
        }
        return lines;
    }

    @Override
    String summaryLine(Gamer gamer) {
        Record record = records.get(gamer.id);
        return ChatColor.GRAY + "  You: " + number(record == null ? 0 : record.points) + " points claimed, "
                + (record == null ? 0 : record.erased) + " blocks erased, " + gamer.kills + " kills";
    }
}
