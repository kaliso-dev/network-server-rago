package gg.rago.bedwars;

import gg.rago.bedwars.BedwarsGame.Gamer;
import gg.rago.bedwars.BedwarsGame.Phase;
import gg.rago.bedwars.BedwarsGame.Team;
import gg.rago.lobby.api.PlayerClone;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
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
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * The new items ({@link GameItem}) in one game: their use, the same in every mode, and what they
 * leave behind (balls in the air, pads, decoys, beacons, clouds, locks, pings) taken away at a
 * death, when a player leaves, and at the end ({@link #clear}). A mode only decides who gets them
 * ({@link BedwarsGame#offeredItems}). Its ticker runs only while something of theirs goes on.
 * One per game; main thread only.
 */
final class GameItems {

    /** Every this many ticks: the smoke's blindness (each second), the clouds' smoke, the glows. */
    private static final int SECOND = 20;

    private final BedwarsGame game;
    final WindCharge windCharge = new WindCharge();
    final LaunchPad launchPad = new LaunchPad();
    final Decoy decoy = new Decoy();
    final Recall recall = new Recall();
    final SmokeBomb smokeBomb = new SmokeBomb();
    final BedLock bedLock = new BedLock();
    final Sonar sonar = new Sonar();
    /** When each player last used each item. */
    private final Map<UUID, Map<GameItem, Long>> lastUse = new HashMap<>();
    /** The players whose next fall does not hurt (launched by a pad), and since when. */
    private final Map<UUID, Long> cushioned = new HashMap<>();
    private BukkitTask ticker;
    private long ticks;

    GameItems(BedwarsGame game) {
        this.game = game;
    }

    private BedwarsSettings.SpecialItems rules() {
        return game.settings.specialItems();
    }

    // --- Using them -------------------------------------------------------------------------------

    /**
     * A right click with one of them (not the Launch Pad, placed as a block, nor the Grapple Rod, a
     * rod): a player in the game, not out nor waiting to come back, uses it, unless its rules say no
     * (said to them); one is used up, but by the first click of a Recall.
     */
    void use(Player player, GameItem item) {
        Gamer gamer = game.gamer(player.getUniqueId());
        if (gamer == null || game.phase != Phase.PLAYING || gamer.eliminated || gamer.respawning || !game.present(gamer)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (item != GameItem.RECALL && !ready(player.getUniqueId(), item, now)) {
            return;
        }
        String refused;
        switch (item) {
            case WIND_CHARGE:
                refused = throwWindCharge(player);
                break;
            case DECOY:
                refused = startDecoy(player);
                break;
            case RECALL:
                refused = recall(player, now);
                break;
            case SMOKE_BOMB:
                refused = throwSmokeBomb(player);
                break;
            case BED_LOCK:
                refused = lockBed(player, gamer, now);
                break;
            case SONAR:
                refused = ping(player, gamer, now);
                break;
            default:
                refused = "";
                break;
        }
        if (refused != null) {
            if (!refused.isEmpty()) {
                player.sendMessage(ChatColor.RED + refused);
                player.playSound(player.getLocation(), Sound.VILLAGER_NO, 0.6f, 1f);
            }
            return;
        }
        used(player.getUniqueId(), item, now);
        start();
    }

    /** True if this player's wait since their last use of this item (attente-ms) is over. */
    boolean ready(UUID player, GameItem item, long now) {
        Map<GameItem, Long> theirs = lastUse.get(player);
        Long last = theirs == null ? null : theirs.get(item);
        return last == null || now - last >= rules().waitMs(item);
    }

    private void used(UUID player, GameItem item, long now) {
        Map<GameItem, Long> theirs = lastUse.get(player);
        if (theirs == null) {
            theirs = new EnumMap<>(GameItem.class);
            lastUse.put(player, theirs);
        }
        theirs.put(item, now);
    }

    /** One of the item in hand is used up. */
    private static void useOne(Player player) {
        ItemStack hand = player.getItemInHand();
        if (hand != null && hand.getAmount() > 1) {
            hand.setAmount(hand.getAmount() - 1);
        } else {
            player.setItemInHand(null);
        }
    }

    // --- Wind Charge ------------------------------------------------------------------------------

    private String throwWindCharge(Player player) {
        // the vanilla throw of a snowball: no speed of its own
        Snowball ball = player.launchProjectile(Snowball.class);
        windCharge.thrown(ball, player.getUniqueId());
        useOne(player);
        player.getWorld().playSound(player.getLocation(), Sound.BAT_TAKEOFF, 0.8f, 1.6f);
        return null;
    }

    /**
     * A gust where a Wind Charge landed: each player around (within the fireball's reach) pushed as by
     * a fireball, without its damage; the fall so far forgotten (falling, it is a brake). An enemy of
     * the thrower is not pushed while the teams cannot fight, nor under their spawn protection; pushed,
     * they count as hit by the thrower.
     */
    void gust(Location at, UUID thrower) {
        WindCharge.burst(at);
        if (game.phase != Phase.PLAYING) {
            return;
        }
        Gamer author = game.gamer(thrower);
        BedwarsSettings.Fireball fireball = game.settings.fireball();
        long now = System.currentTimeMillis();
        for (Gamer gamer : new ArrayList<>(game.gamers.values())) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (!inPlay(player, gamer) || !player.getWorld().equals(at.getWorld())) {
                continue;
            }
            boolean enemy = author != null && author != gamer && author.team != gamer.team;
            if (enemy && (!game.pvp() || gamer.protection.on(now))) {
                continue;
            }
            Location feet = player.getLocation();
            double[] push = WindCharge.gust(fireball, at.getX(), at.getY(), at.getZ(), feet.getX(), feet.getY(), feet.getZ());
            if (push == null) {
                continue;
            }
            player.setVelocity(new Vector(push[0], push[1], push[2]));
            player.setFallDistance(0f);
            if (enemy) {
                game.hit(gamer, author);
            }
        }
    }

    // --- Projectiles ------------------------------------------------------------------------------

    /** True if this entity is a Wind Charge or a Smoke Bomb in the air (it hurts and pushes nobody itself). */
    boolean thrown(Entity entity) {
        return windCharge.is(entity) || smokeBomb.is(entity);
    }

    /** A projectile landed: true if it was one of theirs (its gust, its cloud). */
    boolean landed(Projectile projectile) {
        UUID thrower = windCharge.landed(projectile);
        if (thrower != null) {
            gust(projectile.getLocation(), thrower);
            return true;
        }
        thrower = smokeBomb.landed(projectile);
        if (thrower != null) {
            if (game.phase == Phase.PLAYING) {
                smokeBomb.cloud(projectile.getLocation(), System.currentTimeMillis() + rules().smokeSeconds * 1000L);
                start();
            }
            return true;
        }
        return false;
    }

    // --- Launch Pad -------------------------------------------------------------------------------

    /** Why no Launch Pad can be placed there (null when it can): a ceiling within the jump. */
    String cannotPlacePad(final Block block) {
        final double up = rules().padUp;
        if (LaunchPad.underCeiling(above -> block.getRelative(0, above, 0).getType().isSolid(), up)) {
            return "No room above: a Launch Pad needs " + LaunchPad.headroom(up) + " free blocks over it.";
        }
        return null;
    }

    /** A Launch Pad placed there (marked as placed already). */
    void padPlaced(Player player, Block block) {
        launchPad.placed(block, player.getUniqueId());
    }

    /** A player moved there: on a pad, they are launched up and the pad goes. */
    void stepped(Player player, Location to) {
        if (!launchPad.active() || game.phase != Phase.PLAYING) {
            return;
        }
        Block pad = launchPad.pad(to.clone().subtract(0, LaunchPad.STEP, 0).getBlock());
        if (pad == null || !LaunchPad.steppedOn(to.getY(), pad.getY())) {
            return;
        }
        Gamer gamer = game.gamer(player.getUniqueId());
        if (!inPlay(player, gamer)) {
            return;
        }
        launchPad.gone(pad);
        removePad(pad);
        // the lobby's slime pad, straight up (LobbyGadgets.launch with nothing forward)
        player.setVelocity(new Vector(0, rules().padUp, 0));
        player.setFallDistance(0f);
        cushioned.put(player.getUniqueId(), System.currentTimeMillis());
        World world = pad.getWorld();
        Location at = pad.getLocation().add(0.5, 1, 0.5);
        world.spigot().playEffect(at, Effect.SLIME, 0, 0, 0.4f, 0.2f, 0.4f, 0.1f, 20, 64);
        world.spigot().playEffect(at, Effect.CLOUD, 0, 0, 0.3f, 0.1f, 0.3f, 0.02f, 10, 64);
        world.playSound(at, Sound.SLIME_WALK2, 1f, 1.4f);
        world.playSound(at, Sound.FIREWORK_LAUNCH, 1f, 1.2f);
    }

    /** A placed block broke (a player, a blast): if it was a pad, no longer. */
    void blockGone(Block block) {
        if (launchPad.active()) {
            launchPad.gone(block);
        }
    }

    private void removePad(Block pad) {
        if (pad.getType() != LaunchPad.MATERIAL) {
            return;
        }
        if (game.instance.isPlaced(pad)) {
            game.instance.restore(pad);
        } else {
            pad.setType(Material.AIR, false);
        }
    }

    /** True if this fall of the player does not hurt: the first one after a pad launched them. Asked once per fall. */
    boolean cushions(UUID player, long now) {
        Long launched = cushioned.remove(player);
        return launched != null && now - launched <= WindBoost.CUSHION_MS;
    }

    // --- Grapple Rod ------------------------------------------------------------------------------

    /**
     * A Grapple Rod reeled in with its hook stuck in a block: the player is pulled to it and the rod
     * loses a pull (breaks at the last). Nothing while the player cannot play, or from too far.
     */
    void grapple(Player player, Location hook) {
        Gamer gamer = game.gamer(player.getUniqueId());
        if (game.phase != Phase.PLAYING || !inPlay(player, gamer) || !hook.getWorld().equals(player.getWorld())) {
            return;
        }
        Location feet = player.getLocation();
        if (!GrappleRod.reaches(feet.distance(hook))) {
            return;
        }
        double[] pull = GrappleRod.pull(feet.getX(), feet.getY(), feet.getZ(), hook.getX(), hook.getY(), hook.getZ(),
                rules().grappleSpeed);
        player.setVelocity(new Vector(pull[0], pull[1], pull[2]));
        player.setFallDistance(0f);
        ItemStack after = GrappleRod.used(player.getItemInHand());
        player.setItemInHand(after);
        World world = player.getWorld();
        world.playSound(feet, Sound.SHOOT_ARROW, 1f, 0.6f);
        if (after == null) {
            world.playSound(feet, Sound.ITEM_BREAK, 1f, 1f);
        }
    }

    // --- Decoy ------------------------------------------------------------------------------------

    private String startDecoy(final Player player) {
        final UUID owner = player.getUniqueId();
        if (decoy.runs(owner)) {
            return "Your decoy is still running.";
        }
        Location from = player.getLocation();
        from.setPitch(0f);
        // it holds its user's sword, as a player running at you would; not the Decoy that made it
        PlayerClone clone = game.plugin.lobby().spawnClone(player, from, sword(player), player.getWorld().getPlayers(),
                hitter -> decoyHit(owner, hitter));
        if (clone == null) {
            return "No decoy can be made now.";
        }
        decoy.start(owner, clone, from, rules().decoySeconds * 20);
        useOne(player);
        // only its user hears it: the others must not know
        player.playSound(from, Sound.CHICKEN_EGG_POP, 0.6f, 1.6f);
        return null;
    }

    /** The first sword of the player's hotbar, else of their inventory; null when they have none. */
    private static ItemStack sword(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (ItemStack item : contents) {
            if (item != null && Decoy.isSword(item.getType())) {
                return item.clone();
            }
        }
        return null;
    }

    /** A player hit a decoy: it vanishes; both are told (a teammate's hit does nothing). */
    private void decoyHit(UUID owner, Player hitter) {
        Gamer by = game.gamer(hitter.getUniqueId());
        Gamer of = game.gamer(owner);
        if (by != null && of != null && by.team == of.team) {
            return;
        }
        popped(owner, hitter);
    }

    private void popped(UUID owner, Player by) {
        if (!decoy.pop(owner)) {
            return;
        }
        if (by != null) {
            by.sendMessage(ChatColor.LIGHT_PURPLE + "That was a decoy!");
            by.playSound(by.getLocation(), Sound.CHICKEN_EGG_POP, 1f, 0.8f);
        }
        Player player = Bukkit.getPlayer(owner);
        if (player != null && by != null) {
            Gamer gamer = game.gamer(by.getUniqueId());
            player.sendMessage(ChatColor.LIGHT_PURPLE + "Your decoy fooled " + (gamer != null ? gamer.coloured() : by.getName())
                    + ChatColor.LIGHT_PURPLE + ".");
        }
    }

    /** A projectile through a decoy (not its owner's, nor a teammate's) makes it vanish. */
    private void decoysHitByProjectiles() {
        for (UUID owner : decoy.owners()) {
            Location at = decoy.at(owner);
            if (at == null) {
                continue;
            }
            for (Entity entity : at.getWorld().getNearbyEntities(at.clone().add(0, 0.9, 0), Decoy.HIT_RADIUS, 1.0,
                    Decoy.HIT_RADIUS)) {
                if (!(entity instanceof Projectile)) {
                    continue;
                }
                Object shooter = ((Projectile) entity).getShooter();
                Player by = shooter instanceof Player ? (Player) shooter : null;
                if (by != null && by.getUniqueId().equals(owner)) {
                    continue;
                }
                Gamer of = game.gamer(owner);
                Gamer gamer = by == null ? null : game.gamer(by.getUniqueId());
                if (gamer != null && of != null && gamer.team == of.team) {
                    continue;
                }
                popped(owner, by);
                break;
            }
        }
    }

    // --- Recall -----------------------------------------------------------------------------------

    private String recall(Player player, long now) {
        UUID id = player.getUniqueId();
        long window = rules().recallSeconds * 1000L;
        Recall.Click click = recall.click(id, now, window);
        if (click == null) {
            return "";
        }
        if (click == Recall.Click.SET) {
            if (!recall.maySet(id, now, rules().waitMs(GameItem.RECALL))) {
                return "Your beacon was just put out: wait a moment.";
            }
            Location here = player.getLocation();
            recall.set(id, here, now);
            player.sendMessage(ChatColor.DARK_AQUA + "Beacon set! " + ChatColor.GRAY + "Right click again within "
                    + rules().recallSeconds + " s to come back to it. Taking damage puts it out.");
            here.getWorld().playSound(here, Sound.NOTE_PLING, 0.8f, 1.2f);
            // not used up yet: only when the player goes back
            return null;
        }
        Location back = recall.beacon(id);
        recall.used(id);
        if (back == null || !back.getWorld().equals(player.getWorld())) {
            return "";
        }
        if (back.getBlock().getType().isSolid() || back.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
            return "Your beacon is blocked: you can't go back to it.";
        }
        Location from = player.getLocation();
        back.setYaw(from.getYaw());
        back.setPitch(from.getPitch());
        useOne(player);
        player.setFallDistance(0f);
        player.teleport(back);
        World world = back.getWorld();
        world.spigot().playEffect(from.clone().add(0, 1, 0), Effect.PORTAL, 0, 0, 0.3f, 0.6f, 0.3f, 0.5f, 40, 64);
        world.spigot().playEffect(back.clone().add(0, 1, 0), Effect.PORTAL, 0, 0, 0.3f, 0.6f, 0.3f, 0.5f, 40, 64);
        world.playSound(from, Sound.ENDERMAN_TELEPORT, 1f, 1.2f);
        world.playSound(back, Sound.ENDERMAN_TELEPORT, 1f, 1.2f);
        return null;
    }

    /** A player of the game took damage: their beacon, if any, goes out. */
    void hurt(Player player) {
        if (!recall.active()) {
            return;
        }
        if (recall.hurt(player.getUniqueId(), System.currentTimeMillis())) {
            player.sendMessage(ChatColor.RED + "You took damage: your Recall beacon went out.");
            player.playSound(player.getLocation(), Sound.FIZZ, 0.8f, 1f);
        }
    }

    // --- Smoke Bomb -------------------------------------------------------------------------------

    private String throwSmokeBomb(Player player) {
        if (game.hidesPlayers()) {
            return "No Smoke Bombs in this mode.";
        }
        Snowball bomb = player.launchProjectile(Snowball.class);
        smokeBomb.thrown(bomb, player.getUniqueId());
        useOne(player);
        player.getWorld().playSound(player.getLocation(), Sound.SHOOT_ARROW, 0.8f, 0.6f);
        return null;
    }

    /** Each second: whoever is in a cloud is blinded a second more. */
    private void blind(List<Location> clouds) {
        double radius = rules().smokeRadius;
        for (Gamer gamer : game.gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (!inPlay(player, gamer)) {
                continue;
            }
            Location at = player.getLocation();
            for (Location cloud : clouds) {
                if (cloud.getWorld().equals(at.getWorld())
                        && SmokeBomb.inside(cloud.getX(), cloud.getY(), cloud.getZ(), at.getX(), at.getY(), at.getZ(), radius)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, SmokeBomb.BLIND_TICKS, 0, false, false), true);
                    break;
                }
            }
        }
    }

    // --- Bed Lock ---------------------------------------------------------------------------------

    private String lockBed(Player player, Gamer gamer, long now) {
        Team team = gamer.team;
        Block objective = game.objective(team);
        if (objective == null) {
            return "Your " + game.objectiveName() + " is gone: nothing to lock.";
        }
        if (bedLock.usedThisLife(player.getUniqueId())) {
            return "You already locked your " + game.objectiveName() + " in this life.";
        }
        if (bedLock.left(team, now) > 0) {
            // a teammate's lock holds it: never two at once
            return "Your " + game.objectiveName() + " is already locked.";
        }
        Location bed = objective.getLocation().add(0.5, 0.5, 0.5);
        Location at = player.getLocation();
        double distance = rules().lockDistance;
        if (!bed.getWorld().equals(at.getWorld())
                || !BedLock.near(at.getX() - bed.getX(), at.getY() - bed.getY(), at.getZ() - bed.getZ(), distance)) {
            return "Get within " + number(distance) + " blocks of your " + game.objectiveName() + " to lock it.";
        }
        int seconds = rules().lockSeconds;
        bedLock.lock(team, player.getUniqueId(), now + seconds * 1000L);
        useOne(player);
        String what = team.color.coloured() + " " + capitalised(game.objectiveName());
        for (Gamer other : game.gamers.values()) {
            Player them = Bukkit.getPlayer(other.id);
            if (them == null || !game.present(other)) {
                continue;
            }
            if (other.team == team) {
                them.sendMessage(ChatColor.GREEN + "Your " + game.objectiveName() + " is locked for " + seconds + " s!");
            } else {
                them.sendMessage(what + ChatColor.RED + " is locked for " + seconds + " s: it can't be broken!");
            }
        }
        bed.getWorld().playSound(bed, Sound.ANVIL_LAND, 1f, 0.8f);
        return null;
    }

    /** The milliseconds this team's bed still holds; 0 when it may be broken. */
    long bedLockLeft(Team team) {
        return bedLock.active() ? bedLock.left(team, System.currentTimeMillis()) : 0L;
    }

    /** A number as said in a message: 5 for 5.0, 2.5 for 2.5. */
    static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String capitalised(String word) {
        return word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    /** The sparks around the locked beds: everyone around sees them. */
    private void sparks(long now) {
        for (Object locked : bedLock.locked(now)) {
            Block objective = game.objective((Team) locked);
            if (objective == null) {
                continue;
            }
            List<Block> halves = Instance.bedOf(objective);
            if (halves.isEmpty()) {
                halves.add(objective);
            }
            World world = objective.getWorld();
            for (Block half : halves) {
                world.spigot().playEffect(half.getLocation().add(0.5, 0.8, 0.5), Effect.FIREWORKS_SPARK, 0, 0, 0.4f, 0.3f, 0.4f,
                        0.01f, 4, 64);
            }
        }
    }

    // --- Sonar ------------------------------------------------------------------------------------

    private String ping(Player player, Gamer gamer, long now) {
        if (game.hidesPlayers()) {
            return "No Sonar in this mode.";
        }
        if (!game.pvp()) {
            return "No Sonar while nobody can fight.";
        }
        Location here = player.getLocation();
        double radius = rules().sonarRadius;
        List<UUID> found = new ArrayList<>();
        for (Gamer other : game.gamers.values()) {
            Player them = Bukkit.getPlayer(other.id);
            if (other.team == gamer.team || !inPlay(them, other) || !them.getWorld().equals(here.getWorld())) {
                continue;
            }
            Location at = them.getLocation();
            if (Sonar.finds(at.getX() - here.getX(), at.getY() - here.getY(), at.getZ() - here.getZ(), radius)) {
                found.add(other.id);
            }
        }
        useOne(player);
        int seconds = rules().sonarSeconds;
        sonar.ping(gamer.team, found, now + seconds * 1000L);
        String line = ChatColor.YELLOW + "Sonar: " + (found.isEmpty() ? "no enemy"
                : found.size() + (found.size() == 1 ? " enemy" : " enemies")) + " within " + number(radius)
                + " blocks of " + gamer.coloured() + ChatColor.YELLOW + ".";
        for (Gamer mate : game.gamers.values()) {
            Player them = Bukkit.getPlayer(mate.id);
            if (mate.team == gamer.team && them != null && game.present(mate)) {
                them.sendMessage(line);
            }
        }
        player.playSound(here, Sound.NOTE_PLING, 1f, 2f);
        for (UUID id : found) {
            Player them = Bukkit.getPlayer(id);
            if (them != null) {
                them.sendTitle("", ChatColor.YELLOW + "A Sonar found you!");
                them.sendMessage(ChatColor.YELLOW + "A Sonar found you: the enemy sees you for " + seconds + " s!");
                them.playSound(them.getLocation(), Sound.NOTE_PLING, 1f, 0.5f);
            }
        }
        return null;
    }

    /** The columns above the enemies found: only the team that pinged sees them. */
    private void columns(long now) {
        for (Object[] ping : sonar.going(now)) {
            Team team = (Team) ping[0];
            @SuppressWarnings("unchecked")
            List<UUID> found = (List<UUID>) ping[1];
            List<Player> viewers = new ArrayList<>();
            for (Gamer gamer : game.gamers.values()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (gamer.team == team && player != null && game.present(gamer)) {
                    viewers.add(player);
                }
            }
            for (UUID id : found) {
                Gamer enemy = game.gamer(id);
                Player them = Bukkit.getPlayer(id);
                if (!inPlay(them, enemy)) {
                    continue;
                }
                Location head = them.getLocation().add(0, 2.2, 0);
                for (Player viewer : viewers) {
                    if (!viewer.getWorld().equals(head.getWorld())) {
                        continue;
                    }
                    for (int step = 0; step < 4; step++) {
                        viewer.spigot().playEffect(head.clone().add(0, step * 0.4, 0), Effect.COLOURED_DUST, 0, 0, 0f, 0f, 0f, 0f,
                                1, 128);
                    }
                }
            }
        }
    }

    // --- The ticker, the deaths, the end ----------------------------------------------------------

    /** The ticker starts if it is not going: something of theirs goes on. */
    private void start() {
        if (ticker == null) {
            ticker = Bukkit.getScheduler().runTaskTimer(game.plugin, this::tick, 1L, 1L);
        }
    }

    private void tick() {
        ticks++;
        long now = System.currentTimeMillis();
        windCharge.trail();
        smokeBomb.trail();
        if (decoy.active()) {
            final World world = game.instance.world();
            decoy.tick((x, y, z) -> world.getBlockAt(x, y, z).getType().isSolid(), game.instance.map().voidY());
            decoysHitByProjectiles();
        }
        if (recall.active()) {
            for (UUID faded : recall.faded(now, rules().recallSeconds * 1000L)) {
                Player player = Bukkit.getPlayer(faded);
                if (player != null) {
                    player.sendMessage(ChatColor.GRAY + "Your Recall beacon faded.");
                }
            }
            if (ticks % 2 == 0) {
                recall.glow(ticks / 2);
            }
        }
        List<Location> clouds = smokeBomb.clouds(now);
        if (!clouds.isEmpty()) {
            if (ticks % 5 == 0) {
                for (Location cloud : clouds) {
                    SmokeBomb.smoke(cloud, rules().smokeRadius);
                }
            }
            if (ticks % SECOND == 0) {
                blind(clouds);
            }
        }
        if (bedLock.active() && ticks % 4 == 0) {
            sparks(now);
        }
        if (sonar.active() && ticks % 4 == 0) {
            columns(now);
        }
        if (!windCharge.active() && !smokeBomb.active() && !decoy.active() && !recall.active() && !bedLock.active()
                && !sonar.active()) {
            stop();
        }
    }

    private void stop() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
    }

    /** True if this player plays now: in the game, not out, not waiting to come back, not watching. */
    private boolean inPlay(Player player, Gamer gamer) {
        return player != null && gamer != null && !gamer.eliminated && !gamer.respawning && game.present(gamer)
                && player.getGameMode() != GameMode.SPECTATOR;
    }

    /** This player died: their decoy and beacon go; a new life may lock the bed again. */
    void died(UUID player) {
        decoy.forget(player);
        recall.forget(player);
        bedLock.forget(player);
        sonar.forget(player);
        cushioned.remove(player);
    }

    /** This player left the game: everything of theirs goes, their pads too. */
    void left(UUID player) {
        died(player);
        windCharge.forget(player);
        smokeBomb.forget(player);
        for (Block pad : launchPad.of(player)) {
            launchPad.gone(pad);
            removePad(pad);
        }
        lastUse.remove(player);
    }

    /** The end of the game: everything of theirs goes, and the ticker stops. */
    void clear() {
        stop();
        for (Block pad : launchPad.all()) {
            removePad(pad);
        }
        launchPad.clear();
        windCharge.clear();
        smokeBomb.clear();
        decoy.clear();
        recall.clear();
        bedLock.clear();
        sonar.clear();
        lastUse.clear();
        cushioned.clear();
    }
}
