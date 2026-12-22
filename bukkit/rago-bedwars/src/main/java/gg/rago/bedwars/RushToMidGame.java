package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
 * Rush to Mid (Abel, 13/12: « 1 seule map : Aquarium », « chaque round ca doit se joeur au mid »,
 * « chaque manche +5 secondes »), 1v1 or 2v2 on Aquarium, with the kit of Bed Fight
 * (rush-to-mid.laine-en-plus wool more at each life), no bed and no forge. Every round is played at
 * the middle of the map ({@link RushGoal#mid}: on Aquarium, the hole between the two emerald
 * generators, as far from both bases), a disc of rush-to-mid.rayon blocks from the lowest floor
 * around it up: a team wins the round when one of its players holds it with no enemy alive in it,
 * rush-to-mid.secondes-tenir seconds in the first round and rush-to-mid.secondes-en-plus more at
 * each round after (5, 10, 15...). An enemy in it stops the clock, and the clock goes back to 0 once
 * nobody of the team is in it; both sides see it: the experience bar, the name over the mid, the
 * sidebar. A death is never the last, the player comes back {@value BedFightGame#RESPAWN_SECONDS}
 * seconds later at most. Before each round, everyone frozen on their island, the shop is open
 * rush-to-mid.secondes-achat seconds (rush-to-mid.boutique at the prices of Bed Wars), paid with
 * each player's bank: the start, each round, a round won or lost, each kill (as in Eco Rounds). The
 * armour bought lasts the round, the rest the life it is bought in. After each round the map is made
 * as it was; the first team to rush-to-mid.points-victoire rounds wins, else the team ahead at
 * rush-to-mid.minutes-max minutes of play, else it is a draw. Main thread only.
 */
final class RushToMidGame extends BedFightGame {

    /** Between a round won and the map made again for the next one. */
    static final long NEXT_POINT_TICKS = 40L;
    /** Before the end of the game, once its last round is won. */
    static final long END_TICKS = 20L;
    /** The countdown before each round, once the shop is closed, everyone frozen on their island. */
    static final int POINT_COUNTDOWN = 3;
    /** The floor of a column of the mid is looked for this far above the emerald generators, and this far under them. */
    static final int FLOOR_UP = 3;
    static final int FLOOR_DOWN = 10;
    /** The particles around the edge of the mid, each second. */
    static final int RING = 24;

    /** The mid: a disc around (x, z), from its lowest floor up to a little over its highest one. */
    static final class Zone {
        final double x;
        final double z;
        /** The heights of the feet of a player standing on its lowest and its highest floors. */
        final int low;
        final int high;
        final double radius;
        /** The height of each particle of its edge ({@value RushToMidGame#RING}): the floor there. */
        final double[] ring;

        Zone(double x, double z, int low, int high, double radius, double[] ring) {
            this.x = x;
            this.z = z;
            this.low = low;
            this.high = high;
            this.radius = radius;
            this.ring = ring;
        }

        boolean contains(Location at) {
            return RushGoal.inZone(at.getX(), at.getY(), at.getZ(), x, low, high, z, radius);
        }
    }

    private final BedwarsSettings.RushToMidRules rules;
    /** The rounds won by each team. */
    private final int[] points;
    /** The quarters of a second each team has held the mid in this round (see {@link RushGoal#held}). */
    private final int[] held;
    /** True once the other teams were told that this team holds the mid, until its clock goes back to 0. */
    private final boolean[] told;
    /** Players of two teams in the mid: nobody's clock runs. */
    private boolean contested;
    /** The mid, the same at every round. */
    private Zone zone;
    private int point = 1;
    private boolean pointOver;
    /** The names floating over the mid: its name, and the round or who holds it. */
    private final List<ArmorStand> labels = new ArrayList<>();
    private ArmorStand holdLabel;
    private BukkitTask pointCountdown;
    /** The bank of each player, {iron, gold, emeralds}: out of the inventory, but while the shop is open. */
    private final Map<UUID, int[]> banks = new HashMap<>();
    /** The armour each player bought in this round: theirs at each life until the round ends. */
    private final Map<UUID, Integer> armour = new HashMap<>();
    /** The shop is open, before a round. */
    private boolean buying;
    private int buyLeft;
    private BukkitTask buyClock;
    /** What comes once the shop closes: the countdown of the round (none before the first one: the game's). */
    private Runnable afterBuying;

    RushToMidGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides,
                plugin.catalog().only(plugin.settings().rushToMid().shop).withItems(GameItem.sold(offered(plugin, modeId))));
        this.rules = settings.rushToMid();
        this.points = new int[teams.size()];
        this.held = new int[teams.size()];
        this.told = new boolean[teams.size()];
        for (Gamer gamer : gamers.values()) {
            banks.put(gamer.id, rules.start.clone());
        }
    }

    // --- What Rush to Mid changes ---------------------------------------------------------------

    /** No bed at all: the mid is the goal. */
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

    /** No defense to free (the beds are gone): the mid, and its names over it. */
    @Override
    void setUp() {
        zone = midZone(instance.world(), instance.map());
        newRound();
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

    /** The kit of Bed Fight and rush-to-mid.laine-en-plus wool more, in the free slots: the bridges to the mid are long. */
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

    /** The kit, and the armour bought in this round if better than the kit's. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        super.giveKit(player, gamer);
        Integer bought = armour.get(gamer.id);
        if (bought != null && bought > gamer.armor) {
            gamer.armor = bought;
            wearArmor(player, gamer);
        }
    }

    /** No bed to lose: the game's own end, the team ahead at rush-to-mid.minutes-max minutes of play. */
    @Override
    void events() {
        int limit = rules.maxMinutes * 60;
        if (seconds == limit - 60) {
            broadcast(ChatColor.YELLOW + "One minute left.", Sound.NOTE_STICKS);
        } else if (seconds >= limit) {
            int index = RushGoal.ahead(points);
            Team ahead = index < 0 ? null : teams.get(index);
            broadcast(ChatColor.YELLOW + (ahead == null ? "Time is up: the game ends in a draw."
                    : "Time is up: " + ahead.color.coloured() + ChatColor.YELLOW + " is ahead and wins."), Sound.NOTE_BASS);
            end(ahead);
        }
    }

    /** The particles around the mid, on the floor under each of them. */
    @Override
    void everySecond() {
        if (zone == null || pointOver) {
            return;
        }
        World world = instance.world();
        for (int i = 0; i < RING; i++) {
            double angle = 2 * Math.PI * i / RING;
            world.playEffect(new Location(world, zone.x + Math.cos(angle) * zone.radius, zone.ring[i] + 0.2,
                    zone.z + Math.sin(angle) * zone.radius), Effect.HAPPY_VILLAGER, 0);
        }
    }

    /** Who holds the mid, four times a second; the round to the team that held it long enough. */
    @Override
    void quarter() {
        if (pointOver || zone == null || phase != Phase.PLAYING) {
            return;
        }
        boolean[] inside = new boolean[teams.size()];
        for (Gamer gamer : gamers.values()) {
            Player player = alive(gamer);
            int team = teams.indexOf(gamer.team);
            if (player != null && team >= 0 && zone.contains(player.getLocation())) {
                inside[team] = true;
            }
        }
        int need = holdQuarters();
        int teamsIn = 0;
        boolean changed = false;
        for (int i = 0; i < teams.size(); i++) {
            teamsIn += inside[i] ? 1 : 0;
        }
        if (contested != teamsIn > 1) {
            contested = teamsIn > 1;
            changed = true;
        }
        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);
            boolean enemy = teamsIn > (inside[i] ? 1 : 0);
            int before = held[i];
            held[i] = RushGoal.held(before, inside[i], enemy);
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
                tick(team, held[i] / (float) need);
            }
            if (held[i] >= 4 && !told[i]) {
                told[i] = true;
                warnOthers(team);
            }
        }
        if (changed) {
            bars();
            showHold();
            sidebars();
        }
    }

    /** The seconds the mid is held to win this round: 5, 10, 15... */
    private int holdSeconds() {
        return RushGoal.holdSeconds(rules.holdSeconds, rules.moreSeconds, point);
    }

    /** The quarters of a second the mid is held to win this round. */
    private int holdQuarters() {
        return holdSeconds() * 4;
    }

    /** The player of this gamer while they play in this game, alive: not dead, not gone, not watching. */
    private Player alive(Gamer gamer) {
        if (gamer.eliminated || gamer.respawning || !present(gamer)) {
            return null;
        }
        Player player = Bukkit.getPlayer(gamer.id);
        return player == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR ? null : player;
    }

    /** A second more of this team in the mid: a note higher and higher for it, a lower one for the others. */
    private void tick(Team team, float progress) {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || host.gameOf(gamer.id) != this) {
                continue;
            }
            float pitch = Math.min(2f, 0.6f + 1.4f * progress);
            player.playSound(player.getLocation(), gamer.team == team ? Sound.NOTE_PLING : Sound.NOTE_BASS, 1f, pitch);
        }
    }

    /** The other teams hear that this one holds the mid: time to stop it. */
    private void warnOthers(Team team) {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || gamer.team == team || host.gameOf(gamer.id) != this) {
                continue;
            }
            player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "! " + team.color.coloured() + ChatColor.RED
                    + " is holding the mid: stop them!");
            player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 0.6f);
        }
    }

    /** The experience bar of every player: how long the team in the mid has held it, for both sides. */
    private void bars() {
        int most = 0;
        for (int quarters : held) {
            most = Math.max(most, quarters);
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this && !buying) {
                player.setExp(Math.min(0.99f, most / (float) holdQuarters()));
            }
        }
    }

    // --- Rounds ---------------------------------------------------------------------------------

    /** The round to this team: everyone paid, then the next round, the map made as it was, or the end. */
    private void pointScored(Team winner) {
        pointOver = true;
        // nobody fights or builds any more, but everyone moves as they like
        phase = Phase.WAITING;
        int index = teams.indexOf(winner);
        points[index]++;
        broadcast(winner.color.coloured() + ChatColor.YELLOW + " held the mid " + holdSeconds() + " seconds and wins round "
                + point + "! " + score(), Sound.LEVEL_UP);
        ding(winner);
        Arrays.fill(held, 0);
        Arrays.fill(told, false);
        contested = false;
        bars();
        if (holdLabel != null) {
            holdLabel.setCustomName(winner.color.chat() + "" + ChatColor.BOLD + winner.color.displayName().toUpperCase(Locale.ROOT)
                    + ChatColor.YELLOW + " wins the round");
        }
        if (points[index] >= rules.pointsToWin) {
            later(END_TICKS, () -> {
                if (phase != Phase.ENDED) {
                    end(winner);
                }
            });
            sidebars();
            return;
        }
        pay(winner);
        later(NEXT_POINT_TICKS, () -> nextPoint(winner));
        sidebars();
    }

    /** What each player gets after a round: the round, and the win or the loss on top. */
    static int[] income(BedwarsSettings.RushToMidRules rules, boolean won) {
        int[] got = rules.perRound.clone();
        EcoRoundsGame.add(got, won ? rules.win : rules.loss, 1);
        return got;
    }

    /** Everyone still in the game paid for the round, into their bank. */
    private void pay(Team winner) {
        for (Gamer gamer : gamers.values()) {
            if (!present(gamer)) {
                continue;
            }
            boolean won = gamer.team == winner;
            int[] got = income(rules, won);
            EcoRoundsGame.add(bank(gamer), got, 1);
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && !EcoRoundsGame.empty(got)) {
                player.sendMessage(ChatColor.GREEN + "+" + EcoRoundsGame.describe(got) + ChatColor.GRAY
                        + (won ? " (round won)" : " (round lost)"));
            }
        }
    }

    /** A kill pays its author. */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        super.died(victim, author, finalKill);
        if (author != null && author != victim && phase == Phase.PLAYING && !EcoRoundsGame.empty(rules.kill)) {
            EcoRoundsGame.add(bank(author), rules.kill, 1);
            Player player = Bukkit.getPlayer(author.id);
            if (player != null) {
                player.sendMessage(ChatColor.GREEN + "+" + EcoRoundsGame.describe(rules.kill) + ChatColor.GRAY + " (kill)");
            }
            sidebars();
        }
    }

    /**
     * The map as it was, everyone on their island with their kit, the shop, then the round after a
     * countdown.
     */
    private void nextPoint(Team lastWinner) {
        if (phase == Phase.ENDED) {
            return;
        }
        point++;
        pointOver = false;
        instance.rollback();
        utilities.clear();
        items.clear();
        removeUnusedBeds();
        armour.clear();
        newRound();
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
                String last = gamer.team == lastWinner ? ChatColor.GOLD + "Round won" : ChatColor.RED + "Round lost";
                player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + point, last + ChatColor.GRAY + " · " + score());
                player.sendMessage(ChatColor.YELLOW + "Round " + point + ": hold the mid for " + ChatColor.GOLD + holdSeconds()
                        + " seconds" + ChatColor.YELLOW + (rules.moreSeconds > 0 ? " (" + rules.moreSeconds + " more than the last)." : "."));
            }
        }
        sidebars();
        openShop(this::countDownToRound);
    }

    /** The countdown of a round after the shop, then the round. */
    private void countDownToRound() {
        cancel(pointCountdown);
        final int[] left = {POINT_COUNTDOWN};
        pointCountdown = repeat(0L, 20L, () -> {
            if (phase == Phase.ENDED) {
                cancel(pointCountdown);
                return;
            }
            if (left[0] > 0) {
                title(ChatColor.RED + "" + ChatColor.BOLD + left[0], mapLine());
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

    /** The first round starts: the goal on everyone's screen. */
    @Override
    void started() {
        go();
    }

    /** "GO!", and how long to hold the mid under it. */
    private void go() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.YELLOW + "Hold the mid "
                        + holdSeconds() + " s");
            }
        }
    }

    /** A new round: the clocks at 0, the names over the mid again (the map made as it was took them). */
    private void newRound() {
        Arrays.fill(held, 0);
        Arrays.fill(told, false);
        contested = false;
        removeLabels();
        Location at = new Location(instance.world(), zone.x, zone.high + 2.6, zone.z);
        labels.add(label(at, ChatColor.GOLD + "" + ChatColor.BOLD + "MID"));
        holdLabel = label(at.clone().subtract(0, 0.3, 0), "");
        labels.add(holdLabel);
        showHold();
    }

    /** Under the name of the mid: who holds it and how long, contested, or the round and its time. */
    private void showHold() {
        if (holdLabel == null) {
            return;
        }
        int holder = -1;
        for (int i = 0; i < held.length; i++) {
            if (held[i] > 0 && (holder < 0 || held[i] > held[holder])) {
                holder = i;
            }
        }
        String text;
        if (holder >= 0) {
            Team team = teams.get(holder);
            text = team.color.chat() + "" + ChatColor.BOLD + team.color.displayName().toUpperCase(Locale.ROOT) + " "
                    + ChatColor.GOLD + String.format(Locale.ROOT, "%.1f", held[holder] / 4.0) + "/" + holdSeconds() + " s"
                    + (contested ? ChatColor.RED + " contested" : "");
        } else if (contested) {
            text = ChatColor.RED + "" + ChatColor.BOLD + "CONTESTED";
        } else {
            text = ChatColor.YELLOW + "Round " + point + ChatColor.GRAY + " · " + ChatColor.YELLOW + "hold " + holdSeconds() + " s";
        }
        holdLabel.setCustomName(text);
    }

    /**
     * The middle of the map ({@link RushGoal#mid}: the emerald generators between the two spawns, or
     * halfway), and the floors of the disc around it, looked for near the height of the emerald
     * generators (else of the spawns): on Aquarium a hole, whose edges are its floors.
     */
    private Zone midZone(World world, BedwarsMap map) {
        MapPoint one = teams.get(0).points.spawn;
        MapPoint other = teams.get(teams.size() > 1 ? 1 : 0).points.spawn;
        List<double[]> spots = new ArrayList<>();
        int anchor = (int) Math.floor((one.y() + other.y()) / 2);
        if (!map.emeralds().isEmpty()) {
            int sum = 0;
            for (MapPoint emerald : map.emeralds()) {
                spots.add(new double[] {emerald.x(), emerald.z()});
                sum += emerald.blockY();
            }
            anchor = Math.round(sum / (float) map.emeralds().size());
        }
        double[] mid = RushGoal.mid(new double[] {one.x(), one.z()}, new double[] {other.x(), other.z()}, spots);
        double x = mid[0];
        double z = mid[1];
        int radius = rules.radius;
        List<Integer> found = new ArrayList<>();
        for (int bx = (int) Math.floor(x - radius); bx <= (int) Math.floor(x + radius); bx++) {
            for (int bz = (int) Math.floor(z - radius); bz <= (int) Math.floor(z + radius); bz++) {
                double dx = bx + 0.5 - x;
                double dz = bz + 0.5 - z;
                if (dx * dx + dz * dz <= radius * radius) {
                    found.add(floorAt(world, bx, bz, anchor));
                }
            }
        }
        int[] floors = new int[found.size()];
        for (int i = 0; i < floors.length; i++) {
            floors[i] = found.get(i);
        }
        int[] span = RushGoal.span(floors);
        int low = span == null ? anchor : span[0];
        int high = span == null ? anchor : span[1];
        double[] ring = new double[RING];
        for (int i = 0; i < RING; i++) {
            double angle = 2 * Math.PI * i / RING;
            int floor = floorAt(world, (int) Math.floor(x + Math.cos(angle) * radius), (int) Math.floor(z + Math.sin(angle) * radius),
                    anchor);
            ring[i] = floor == Integer.MIN_VALUE ? low : Math.max(low, Math.min(high, floor));
        }
        return new Zone(x, z, low, high, radius, ring);
    }

    /** The floor of this column near this height ({@link RushGoal#floor}). */
    private static int floorAt(World world, int x, int z, int anchorY) {
        return RushGoal.floor(anchorY, FLOOR_UP, FLOOR_DOWN, y -> world.getBlockAt(x, y, z).getType().isSolid());
    }

    private void removeLabels() {
        for (ArmorStand label : labels) {
            label.remove();
        }
        labels.clear();
        holdLabel = null;
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        removeLabels();
    }

    // --- The shop -------------------------------------------------------------------------------

    /** The shop, then the usual countdown. */
    @Override
    int countdownSeconds() {
        return rules.buySeconds + POINT_COUNTDOWN;
    }

    /** The shop half a second after the players come in the map: a client coming from another world closes what is open. */
    @Override
    void begin() {
        super.begin();
        later(10L, () -> openShop(null));
    }

    /** The bank in the inventory, the shop open on each player, then the shop closed in a few seconds. */
    private void openShop(Runnable next) {
        if (phase == Phase.ENDED) {
            return;
        }
        afterBuying = next;
        buying = true;
        buyLeft = rules.buySeconds;
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            int[] bank = bank(gamer);
            int[] before = bank.clone();
            EcoRoundsGame.fill(player, bank);
            ShopMenu.open(player, this, null);
            player.setLevel(buyLeft);
            player.setExp(0f);
            player.sendMessage(ChatColor.YELLOW + "The shop is open for " + buyLeft + " seconds: " + ChatColor.WHITE
                    + EcoRoundsGame.describe(before) + ChatColor.YELLOW + " to spend, or to keep for the next rounds.");
            player.sendMessage(ChatColor.GRAY + "Closed it? Right click to open it again. The armour lasts the round, the rest"
                    + " your life.");
        }
        sidebars();
        cancel(buyClock);
        buyClock = repeat(20L, 20L, () -> {
            if (phase == Phase.ENDED) {
                cancel(buyClock);
                buying = false;
                return;
            }
            buyLeft--;
            for (Gamer gamer : gamers.values()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null && present(gamer)) {
                    player.setLevel(Math.max(buyLeft, 0));
                }
            }
            if (buyLeft <= 0) {
                closeShop();
                return;
            }
            sidebars();
        });
    }

    /** The shop closed: what is left of the coins back in the banks, then the round. */
    private void closeShop() {
        cancel(buyClock);
        buyClock = null;
        buying = false;
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof ShopMenu.Holder) {
                player.closeInventory();
            }
            int[] bank = bank(gamer);
            EcoRoundsGame.collect(player, bank);
            player.setLevel(0);
            player.sendMessage(ChatColor.GRAY + "Shop closed. In your bank: " + ChatColor.WHITE + EcoRoundsGame.describe(bank));
        }
        sidebars();
        Runnable next = afterBuying;
        afterBuying = null;
        if (next != null) {
            next.run();
        }
    }

    /** A right click while the shop is open: the shop again. */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (!buying || gamer == null || !present(gamer)) {
            return false;
        }
        ShopMenu.open(player, this, null);
        return true;
    }

    @Override
    String cannotBuy(Gamer gamer, ShopItem item) {
        if (!buying) {
            return "The shop opens before each round.";
        }
        return super.cannotBuy(gamer, item);
    }

    /** Bought: the armour is kept for the round (each life), as the kit's is. */
    @Override
    boolean buy(Player player, ShopItem item) {
        boolean bought = super.buy(player, item);
        Gamer gamer = gamers.get(player.getUniqueId());
        if (bought && gamer != null && item.kind() == ShopItem.Kind.ARMOR) {
            armour.put(gamer.id, gamer.armor);
        }
        return bought;
    }

    private int[] bank(Gamer gamer) {
        return banks.computeIfAbsent(gamer.id, id -> new int[EcoRoundsGame.COINS.length]);
    }

    // --- Texts ----------------------------------------------------------------------------------

    /** "Red 2 - 1 Green". */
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
                + " team. Every round is played at the mid: hold it with no enemy in it, " + rules.holdSeconds
                + " seconds in the first round, " + rules.moreSeconds + " more at each round. First to " + rules.pointsToWin
                + " rounds wins.");
        player.sendMessage(ChatColor.YELLOW + "Before each round, " + rules.buySeconds + " seconds in the shop with your bank:"
                + " rounds, rounds lost and kills fill it. The armour lasts the round, the rest your life.");
        player.sendMessage(ChatColor.GRAY + "No bed: fight on the way, you come back after a death. Your kit at each life (edit it"
                + " in the lobby), with more wool. /spawn takes you back to the lobby.");
    }

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(buying ? ChatColor.WHITE + "Shop closes in " + ChatColor.GREEN + clock(Math.max(buyLeft, 0))
                : ChatColor.WHITE + "Hold the mid: " + ChatColor.GOLD + holdSeconds() + " s");
        lines.add(ChatColor.WHITE + "Round " + ChatColor.GREEN + point + ChatColor.GRAY + " - first to " + rules.pointsToWin);
        lines.add("");
        for (int i = 0; i < teams.size(); i++) {
            Team team = teams.get(i);
            String hold = held[i] > 0 ? ChatColor.GOLD + " " + String.format(Locale.ROOT, "%.1f", held[i] / 4.0) + "/"
                    + holdSeconds() + "s" : "";
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + ChatColor.GREEN + points[i]
                    + hold + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        int[] coins = bank(viewer).clone();
        Player player = Bukkit.getPlayer(viewer.id);
        if (buying && player != null && present(viewer)) {
            for (int i = 0; i < EcoRoundsGame.COINS.length; i++) {
                coins[i] += BedwarsGame.count(player, EcoRoundsGame.COINS[i]);
            }
        }
        lines.add(ChatColor.WHITE + "Bank: " + EcoRoundsGame.shortCoins(coins));
        lines.add(ChatColor.WHITE + "Time left: " + ChatColor.GREEN + clock(Math.max(0, rules.maxMinutes * 60 - seconds)));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        return lines;
    }
}
