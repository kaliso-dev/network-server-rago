package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.RideableMinecart;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.material.MaterialData;
import org.bukkit.util.Vector;

/**
 * Rail Rush (Abel, 12/12: « Rail Rush pas mal : a condition de créé une map unique »; 13/12: « il
 * faut des checkpoint et a chaque checkpoint du train le chemin du train devient incassable »), in
 * 2v2 and 4v4 on its own map, the Rago Railway ({@link RailRushMap}). Each team has a cart of TNT at
 * the back of its station and lays rails over the gaps of the map, from its station across the three
 * islands between (their rails are there) to the depot of gold at the end of its line in the other
 * base. The cart follows the rails on its own, rail-rush.chariot-ticks-par-bloc ticks a block (a block
 * a second), and the first in the depot of the other team blows it up and wins.
 *
 * <p>What keeps it playable: a team lays rails on its own line only, at the height of the track, so
 * a track is always straight and nobody turns the rails of another ({@link RailRushMap#refusedRail});
 * a laid rail is put straight a tick later, whatever vanilla made of it. The rails a cart has reached
 * and the block under each are locked: nobody breaks them, no blast takes them (BedwarsHost asks
 * {@link #cannotBreak} for both), and the wool under them turns to andesite, so the locked track shows.
 * The blocks of the map never break. The three islands on the way are the checkpoints of a team: when
 * its cart gets onto the rails of one, everything behind is locked, its signal there takes the team's
 * colour, the team respawns on its pad there from then on and gets its rails and wool back to the
 * most. The map's catwalks, girders and stepping stones cross every gap, whatever the others break.
 * The rest is broken as any block placed by a player (a rail over the void falls with the wool under
 * it). Nobody rides, pushes or breaks a cart (BedwarsHost); nothing goes on a spawn pad.
 *
 * <p>No bed: a death is never the last, the player comes back {@value BedFightGame#RESPAWN_SECONDS}
 * seconds later at most with the kit of Rail Rush again (the lobby's kit editor; else
 * {@link #RAIL_KIT}), no enchantment, each item where they had put it. Every
 * rail-rush.recharge-secondes seconds each player gets rail-rush.rails-recharge rails and
 * rail-rush.laine-recharge wool, up to rail-rush.rails-max and rail-rush.laine-max. At
 * rail-rush.duree-secondes, the cart closer to its depot wins, else it is a draw. Main thread only.
 */
final class RailRushGame extends BedFightGame {

    /** The kit of Rail Rush when the lobby has none for the mode: the materials, with their amount. */
    static final String[] RAIL_KIT = {"WOOD_SWORD", "WOOD_PICKAXE", "SHEARS", "RAILS 32", "WOOL 64"};
    static final String LOCKED = "The cart went over this track: it stays.";
    static final String ON_SPAWN = "You can't place blocks on a spawn!";

    /** The blocks nobody breaks any more: each rail a cart reached and the block under it. */
    static final class Locks {
        private final Set<Long> keys = new HashSet<>();

        /** The rail there and the block under it are locked. */
        void rail(int x, int y, int z) {
            keys.add(Instance.key(x, y, z));
            keys.add(Instance.key(x, y - 1, z));
        }

        boolean locked(int x, int y, int z) {
            return keys.contains(Instance.key(x, y, z));
        }
    }

    /** The cart of a team on its track. */
    private static final class Cart {
        final Team team;
        /** -1 for red, its cart going east; 1 for blue, going west. */
        final int side;
        /** The rail it is on, and the one it came from. */
        RailRushTrack.Spot at;
        RailRushTrack.Spot from;
        /** The rail it rolls to, null while its track stops; how far it went from at to there, 0 to 1. */
        RailRushTrack.Spot to;
        double progress;
        Minecart entity;
        /** How many of its checkpoints it reached (0 to 3): its team respawns on its pad at the last. */
        int checkpoints;

        Cart(Team team, int side) {
            this.team = team;
            this.side = side;
        }

        /** How many blocks along x it still has to go to the depot. */
        int toGo() {
            return RailRushMap.toGo(side, at.x);
        }
    }

    private final BedwarsSettings.RailRushRules rules;
    private final List<Cart> carts = new ArrayList<>();
    private final Locks locks = new Locks();
    /** The names floating over the depots. */
    private final List<ArmorStand> labels = new ArrayList<>();

    RailRushGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.rules = settings.railRush();
    }

    // --- What Rail Rush changes -----------------------------------------------------------------

    /** No bed at all, the depots are the goals: a bed on a bed point of the map goes. */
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

    /** No defense to free: the carts on their stations, rolling once the game is on, and the names over the depots. */
    @Override
    void setUp() {
        World world = instance.world();
        for (Minecart stray : world.getEntitiesByClass(Minecart.class)) {
            stray.remove();
        }
        for (Team team : teams) {
            int side = RailRushMap.side(team.color);
            int lane = RailRushMap.lane(side);
            Cart cart = new Cart(team, side);
            cart.at = new RailRushTrack.Spot(side * RailRushMap.START_X, RailRushMap.Y, lane);
            cart.from = new RailRushTrack.Spot(side * RailRushMap.BUFFER_X, RailRushMap.Y, lane);
            lock(cart.at);
            carts.add(cart);
            place(cart);
            Location goal = new Location(world, -side * RailRushMap.DEPOT_X + 0.5, RailRushMap.Y + 1.6, lane + 0.5);
            labels.add(label(goal, team.color.chat() + "" + ChatColor.BOLD + team.color.displayName().toUpperCase(Locale.ROOT)
                    + " CART'S GOAL"));
            labels.add(label(goal.clone().subtract(0, 0.3, 0), ChatColor.YELLOW + "Its TNT blows up here"));
        }
        repeat(1L, 1L, this::tick);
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

    /** Leather armour of the team's colour and the kit of Rail Rush, at each life, each item where the player had put it. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        gamer.armor = 0;
        wearArmor(player, gamer);
        ItemStack[] kit = lobbyKit(player, gamer);
        if (kit == null) {
            kit = items(RAIL_KIT);
            for (int i = 0; i < kit.length; i++) {
                kit[i] = kitItem(kit[i], gamer);
            }
        }
        inventory.setContents(arranged(kit, layouts.get(gamer.id)));
        // the new items of the mode (objets-speciaux.<item>.jeux), one of each at each life
        giveItems(player, gamer, true);
        player.updateInventory();
    }

    /** A rail a cart has reached, and the block under it, stay: no player and no blast breaks them. */
    @Override
    String cannotBreak(Block block) {
        return locks.locked(block.getX(), block.getY(), block.getZ()) ? LOCKED : null;
    }

    /** The blocks of the railway never break, whatever the rules of the game. */
    @Override
    boolean breaksMap(Block block) {
        return false;
    }

    /** Rails on the team's own line only, at the height of the track; nothing on a spawn pad. */
    @Override
    String refusedPlace(Player player, Block block) {
        if (RailRushMap.onSpawn(block.getX(), block.getY(), block.getZ())) {
            return ON_SPAWN;
        }
        if (block.getType() != Material.RAILS) {
            return null;
        }
        Gamer gamer = gamer(player.getUniqueId());
        return gamer == null ? "" : RailRushMap.refusedRail(RailRushMap.side(gamer.team.color), block.getY(), block.getZ());
    }

    /**
     * A rail laid on a line goes along it, a tick later (vanilla shapes it after the event, a lone
     * rail across the line): a track is always straight.
     */
    @Override
    @SuppressWarnings("deprecation") // Block#getData and setData: the shape of a rail in 1.8
    void placed(Player player, Block block) {
        if (block.getType() != Material.RAILS) {
            return;
        }
        final int x = block.getX();
        final int y = block.getY();
        final int z = block.getZ();
        later(1L, () -> {
            Block rail = instance.world().getBlockAt(x, y, z);
            if (rail.getType() == Material.RAILS && rail.getData() != 1) {
                rail.setData((byte) 1, false);
            }
        });
    }

    /** At the start, at the back of the base; once its cart reached a checkpoint, on the team's pad there. */
    @Override
    Location spawnOf(Gamer gamer) {
        Cart cart = cartOf(gamer.team);
        if (cart == null || cart.checkpoints == 0) {
            return super.spawnOf(gamer);
        }
        int[] pad = RailRushMap.pad(cart.side, cart.checkpoints - 1);
        return new Location(instance.world(), pad[0] + 0.5, RailRushMap.Y, pad[1] + 0.5, cart.side < 0 ? -90f : 90f, 0f);
    }

    private Cart cartOf(Team team) {
        for (Cart cart : carts) {
            if (cart.team == team) {
                return cart;
            }
        }
        return null;
    }

    // --- The carts ------------------------------------------------------------------------------

    /** Each tick: the carts roll on while the game is on, and stay on their rails. */
    private void tick() {
        for (Cart cart : carts) {
            if (phase == Phase.PLAYING) {
                roll(cart);
                if (phase != Phase.PLAYING) {
                    return;
                }
            }
            place(cart);
        }
    }

    /** The shape of the rail at this place in the game's world (0 to 9), or -1 when there is none. */
    @SuppressWarnings("deprecation") // Block#getData: the shape of a rail in 1.8
    private int shape(int x, int y, int z) {
        if (y < 0 || y > 255) {
            return -1;
        }
        Block block = instance.world().getBlockAt(x, y, z);
        return block.getType() == Material.RAILS ? block.getData() & 0xF : -1;
    }

    /**
     * A tick of a cart: on towards the next rail while its track goes on (back to the middle of its
     * rail when the one ahead was broken or turned), the rail reached locked, the depot reached won.
     */
    private void roll(Cart cart) {
        RailRushTrack.Rails rails = this::shape;
        if (cart.to != null && !RailRushTrack.joined(rails, cart.at, cart.to)) {
            cart.to = null;
        }
        if (cart.to == null) {
            cart.progress = 0;
            cart.to = RailRushTrack.next(rails, cart.at, cart.from, -cart.side);
            if (cart.to == null) {
                return;
            }
        }
        cart.progress += 1.0 / rules.ticksPerBlock;
        if (cart.progress < 1) {
            return;
        }
        int before = cart.toGo();
        cart.from = cart.at;
        cart.at = cart.to;
        cart.to = null;
        cart.progress = 0;
        lock(cart.at);
        if (RailRushMap.inDepot(-cart.side, cart.at.x, cart.at.z)) {
            arrived(cart);
            return;
        }
        int passed = RailRushMap.checkpointsPassed(cart.side, cart.at.x);
        while (cart.checkpoints < passed) {
            checkpoint(cart, cart.checkpoints);
        }
        if (cart.toGo() != before) {
            sidebars();
        }
    }

    /**
     * The rail a cart reached and the block under it are locked; that block, wool laid by a player,
     * turns to andesite, as the track beds of the map: the locked track shows.
     */
    @SuppressWarnings("deprecation") // Block#setTypeIdAndData: the 1.8 way to set a block with its data
    private void lock(RailRushTrack.Spot rail) {
        locks.rail(rail.x, rail.y, rail.z);
        Block under = instance.world().getBlockAt(rail.x, rail.y - 1, rail.z);
        if (instance.isPlaced(under) && under.getType() != Material.STONE) {
            // still marked as placed: the rollback takes it away
            under.setTypeIdAndData(Material.STONE.getId(), (byte) 5, false);
        }
    }

    /**
     * The cart got onto the rails of this checkpoint: the track behind it stays (it is locked rail by
     * rail), its signal takes the team's colour, its team respawns on its pad there and gets its
     * rails and wool back to the most; everyone hears it.
     */
    private void checkpoint(Cart cart, int index) {
        cart.checkpoints = index + 1;
        int[] signal = RailRushMap.signal(cart.side, index);
        Block lamp = instance.world().getBlockAt(signal[0], signal[1], signal[2]);
        instance.build(lamp, Material.WOOL, (byte) cart.team.color.woolData());
        instance.world().playEffect(lamp.getLocation().add(0.5, 0.5, 0.5), Effect.MOBSPAWNER_FLAMES, 0);
        String name = RailRushMap.checkpointName(cart.side, index);
        broadcast(ChatColor.YELLOW + "The " + cart.team.color.coloured() + ChatColor.YELLOW + " cart reached the "
                + ChatColor.WHITE + name + ChatColor.YELLOW + " (checkpoint " + cart.checkpoints + "/"
                + RailRushMap.CHECKPOINTS.length + "): its track behind is locked.", Sound.LEVEL_UP);
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || host.gameOf(gamer.id) != this) {
                continue;
            }
            if (gamer.team == cart.team) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "CHECKPOINT", ChatColor.YELLOW + name
                        + ": track locked, you respawn here");
                if (alive(gamer) != null) {
                    refill(player, gamer, Material.RAILS, rules.railsMax, rules.railsMax);
                    refill(player, gamer, Material.WOOL, rules.woolMax, rules.woolMax);
                }
            } else {
                player.sendTitle("", cart.team.color.coloured() + ChatColor.YELLOW + " cart at the " + name);
            }
        }
    }

    /** The cart where it is on its rails, its entity made again if it went (its chunk loaded). */
    private void place(Cart cart) {
        World world = instance.world();
        double[] point = RailRushTrack.position(this::shape, cart.at, cart.to, cart.progress);
        RailRushTrack.Spot other = cart.to != null ? cart.to : cart.from;
        // a minecart lies along x at yaw 0, along z at 90
        float yaw = other != null && other.x == cart.at.x ? 90f : 0f;
        Location where = new Location(world, point[0], point[1], point[2], yaw, 0f);
        if (cart.entity == null || !cart.entity.isValid()) {
            if (world.isChunkLoaded(where.getBlockX() >> 4, where.getBlockZ() >> 4)) {
                cart.entity = spawnCart(world, where, cart.team);
            }
            return;
        }
        cart.entity.teleport(where);
        cart.entity.setVelocity(new Vector());
    }

    /** A minecart full of TNT, its team's name over it, that stays where it is put. */
    private static Minecart spawnCart(World world, Location where, Team team) {
        RideableMinecart cart = world.spawn(where, RideableMinecart.class);
        cart.setDisplayBlock(new MaterialData(Material.TNT));
        cart.setMaxSpeed(0);
        cart.setSlowWhenEmpty(true);
        cart.setCustomName(team.color.chat() + "" + ChatColor.BOLD + team.color.displayName().toUpperCase(Locale.ROOT) + " CART");
        cart.setCustomNameVisible(true);
        return cart;
    }

    /** The cart is in the other team's depot: it blows up, and its team wins. */
    private void arrived(Cart cart) {
        World world = instance.world();
        double[] point = RailRushTrack.position(this::shape, cart.at, null, 0);
        Location boom = new Location(world, point[0], point[1] + 0.5, point[2]);
        world.spigot().playEffect(boom, Effect.EXPLOSION_HUGE, 0, 0, 0f, 0f, 0f, 0f, 1, 64);
        broadcast(ChatColor.YELLOW + "The " + cart.team.color.coloured() + ChatColor.YELLOW + " cart reached the "
                + enemyOf(cart.team).color.coloured() + ChatColor.YELLOW + " depot and blew it up!", Sound.EXPLODE);
        end(cart.team);
    }

    /** The other team: the one whose depot this one's cart goes to. */
    private Team enemyOf(Team team) {
        return teams.get((teams.indexOf(team) + 1) % teams.size());
    }

    /** The index of the cart closest to its depot in these blocks to go, or -1 when the closest are level. */
    static int closest(int[] toGo) {
        int best = -1;
        boolean level = false;
        for (int i = 0; i < toGo.length; i++) {
            if (best < 0 || toGo[i] < toGo[best]) {
                best = i;
                level = false;
            } else if (toGo[i] == toGo[best]) {
                level = true;
            }
        }
        return level ? -1 : best;
    }

    /** The cart closest to its depot, or null when they are level. */
    private Cart ahead() {
        int[] toGo = new int[carts.size()];
        for (int i = 0; i < toGo.length; i++) {
            toGo[i] = carts.get(i).toGo();
        }
        int index = closest(toGo);
        return index < 0 ? null : carts.get(index);
    }

    // --- The clock and the rails ----------------------------------------------------------------

    /** No bed to lose: at rail-rush.duree-secondes of play the cart closer to its depot wins, else a draw. */
    @Override
    void events() {
        if (seconds == rules.duration - 60) {
            broadcast(ChatColor.YELLOW + "One minute left: then the cart closer to its depot wins.", Sound.NOTE_STICKS);
        } else if (seconds >= rules.duration) {
            Cart ahead = ahead();
            broadcast(ChatColor.YELLOW + (ahead == null ? "Time is up: the carts are level, the game ends in a draw."
                    : "Time is up: the " + ahead.team.color.coloured() + ChatColor.YELLOW + " cart is closer to its depot and wins."),
                    Sound.NOTE_BASS);
            end(ahead == null ? null : ahead.team);
        }
    }

    /** Rails and wool for each player every rail-rush.recharge-secondes seconds, up to the most of each. */
    @Override
    void everySecond() {
        if (rules.rechargeSeconds <= 0 || seconds <= 0 || seconds % rules.rechargeSeconds != 0) {
            return;
        }
        for (Gamer gamer : gamers.values()) {
            Player player = alive(gamer);
            if (player == null) {
                continue;
            }
            refill(player, gamer, Material.RAILS, rules.railsRecharge, rules.railsMax);
            refill(player, gamer, Material.WOOL, rules.woolRecharge, rules.woolMax);
        }
    }

    private static void refill(Player player, Gamer gamer, Material type, int more, int most) {
        int amount = refillAmount(count(player.getInventory().getContents(), type), more, most);
        if (amount > 0) {
            player.getInventory().addItem(kitItem(new ItemStack(type, amount), gamer));
        }
    }

    /** How many a refill gives to one who has this many: up to more, never past most. */
    static int refillAmount(int has, int more, int most) {
        return Math.max(0, Math.min(more, most - has));
    }

    static int count(ItemStack[] contents, Material type) {
        int count = 0;
        for (ItemStack item : contents) {
            if (item != null && item.getType() == type) {
                count += item.getAmount();
            }
        }
        return count;
    }

    /** The player of this gamer while they play in this game, alive: not dead, not gone, not watching. */
    private Player alive(Gamer gamer) {
        if (gamer.eliminated || gamer.respawning || !present(gamer)) {
            return null;
        }
        Player player = Bukkit.getPlayer(gamer.id);
        return player == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR ? null : player;
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        for (Cart cart : carts) {
            if (cart.entity != null) {
                cart.entity.remove();
            }
        }
        for (ArmorStand label : labels) {
            label.remove();
        }
        labels.clear();
    }

    // --- What the players see -------------------------------------------------------------------

    /** "GO!", and the depot to go to under it. */
    @Override
    void started() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && host.gameOf(gamer.id) == this) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "GO!", ChatColor.YELLOW + "Lay rails to the "
                        + enemyOf(gamer.team).color.coloured() + ChatColor.YELLOW + " depot");
            }
        }
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + ": you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team. Lay rails from your station to the gold depot of the "
                + enemyOf(gamer.team).color.coloured() + ChatColor.GREEN + " base: your cart of TNT follows them on its own and"
                + " wins when it gets there.");
        player.sendMessage(ChatColor.GRAY + "Rails go on your line only, on a block (wool over the void). Break their rails"
                + " before their cart gets to them: the track a cart went over is locked, it turns to stone. Each halt your"
                + " cart reaches (" + RailRushMap.CHECKPOINTS.length + " checkpoints) is where you respawn, with your rails"
                + " and wool back. The catwalks, girders and stepping stones of the map always cross the gaps.");
        player.sendMessage(ChatColor.GRAY + "No bed: you come back after a death"
                + (rules.rechargeSeconds > 0 ? ", and rails and wool come back every " + rules.rechargeSeconds + " s" : "")
                + ". At " + clock(rules.duration) + ", the cart closer to its depot wins. /spawn takes you back to the lobby.");
    }

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.WHITE + "Time left: " + ChatColor.GREEN + clock(Math.max(0, rules.duration - seconds)));
        lines.add("");
        int checkpoints = RailRushMap.CHECKPOINTS.length;
        for (Cart cart : carts) {
            lines.add(cart.team.color.letter() + " " + ChatColor.WHITE + cart.team.color.displayName() + " cart: "
                    + ChatColor.GREEN + cart.toGo() + " to go" + (cart.team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
            lines.add(ChatColor.GRAY + "  Halts " + ChatColor.WHITE + cart.checkpoints + "/" + checkpoints
                    + (cart.checkpoints < checkpoints ? ChatColor.GRAY + " next " + ChatColor.WHITE
                            + RailRushMap.checkpointName(cart.side, cart.checkpoints) : ""));
        }
        lines.add("");
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        return lines;
    }
}
