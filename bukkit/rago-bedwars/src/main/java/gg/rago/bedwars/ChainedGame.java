package gg.rago.bedwars;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Chained (Abel's list of 14/12: « Bed Fight 2v2 et 3v3. Les coéquipiers sont reliés : 6 blocs max
 * entre joueurs liés. Celui qui tombe tire l'autre, sauf si l'autre est accroupi sur un bloc (ancre),
 * qui les retient tous les deux »): a Bed Fight, its kit, its beds, its knockback and its clock, on
 * Rago Moorings ({@link ChainedMap}), where each team is tied by a chain of chained.corde-blocs blocks.
 *
 * <p>The chain ({@link Tether}, no push value of its own: the players' own motion and the vanilla
 * leash): within its length it is slack and does nothing; at its length it stops the two from going
 * apart. The one who falls pulls the other, who slows their fall and is dragged after them (along the
 * ground towards the edge, as a chain over an edge), unless the other is an anchor: sneaking on a block,
 * with grip left; an anchor is not moved, and holds the one who hangs from them. The grip of an anchor
 * lasts chained.prise-secondes while it holds someone in the air (two partners held: twice as fast),
 * and comes back whole in chained.recharge-prise-secondes when it holds nobody; when it runs out, the
 * anchor's chain goes loose for chained.lacher-secondes (they fall, or clutch). A hold that ends with
 * the partner back on a block is a save, counted on the sidebar and at the end (Best Anchor). With
 * flying off, a hold ends before the server's kick of a player who floats too long.
 *
 * <p>The ping: what the server sees of a player is a round trip old when the speed it sends them
 * lands. So a player in the air is taken where they will be then (their own fall, a round trip on),
 * the chain sends each player a speed once per round trip, and its pull closes the gap over that
 * round trip: with a ping the one held hangs at the chain's length instead of bouncing.
 *
 * <p>In a 3v3 the three are tied in a line, A to B to C, in an order drawn at the start (the middle
 * holds two). A player respawning, gone, or out is not tied: the others of the team are tied to each
 * other (A to C while B respawns); one coming back is tied again where they are, and that link only
 * shortens as they come together, down to the chain's length (no yank across the map). The last
 * player of a team plays unchained. The chain is drawn in the team's colour, sagging while slack.
 *
 * <p>A void death of one dragged by the chain goes to the enemy who hit their partner (« was dragged
 * into the void by »). The rest is Bed Fight: kills, final kills, beds, the stats of the mode's own
 * id (chained-2v2, chained-3v3). Main thread only.
 */
final class ChainedGame extends BedFightGame {

    /** A move of more than this many blocks in a tick is a teleport (the fastest fall of 1.8 is 3.92 blocks a tick). */
    static final double TELEPORT = 5.0;
    /**
     * The client's own motion after a tick (EntityLiving#g(float, float), 1.8): times 0.91 in the air,
     * 0.6 x 0.91 on a block; gravity 0.08, then times 0.98. Used to tell the motion a player has from
     * how they moved, never as a push.
     */
    static final double AIR = 0.91;
    static final double GROUND = 0.6 * 0.91;
    static final double GRAVITY = 0.08;
    static final double DRAG = 0.98;
    /**
     * After an enemy's hit, the chain leaves the knockback alone until the server sees it: the round
     * trip, then this many ticks of places (how a player moved is measured over two ticks). The hit
     * lands in full, then the chain acts on the motion it gave.
     */
    static final int HIT_TICKS = 2;
    /** A server tick, in milliseconds. */
    static final int TICK_MS = 50;
    /** The most ticks a player is seen ahead: a ping over half a second is taken as half a second. */
    static final int MOST_AHEAD = 10;
    /**
     * The server kicks a player who stays in the air without falling more than 80 ticks when flying
     * is off (PlayerConnection, 1.8.8): then a hold lasts at most this many ticks.
     */
    static final int FLOAT_SAFE_TICKS = 70;
    /** A hold that ends with the partner on a block after this many ticks is a save. */
    static final int SAVE_TICKS = 10;
    /** The chain is drawn every this many ticks, a speck every this many blocks along it, seen this far. */
    static final int DRAW_TICKS = 2;
    static final double SPECK = 0.5;
    static final int MOST_SPECKS = 40;
    static final int SEEN = 48;
    /** The chain hangs from the waist, this high over the feet. */
    static final double WAIST = 0.9;
    /** Half the width of a player: an anchor stands on a block under one of the corners of their feet. */
    static final double FOOT = 0.3;
    /** The longest name on the sidebar's chain line. */
    static final int NAME = 10;

    private final BedwarsSettings.ChainedRules chain;
    /** Each team's chain, by the team's colour: its players in the order they are tied, drawn at the start. */
    private final Map<String, List<UUID>> orders = new HashMap<>();
    private final Map<UUID, Track> tracks = new HashMap<>();
    private final Map<String, Link> links = new HashMap<>();
    /** The ticks of the game, from its start. */
    private long tick;

    ChainedGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, twoSides(sides));
        this.chain = plugin.settings().chained();
    }

    /**
     * The sides of a game: a single side (a party alone, /forcestart) stays one team with an empty
     * one beside it, never the 1v2 of Bed Fight.
     */
    static <T> List<List<T>> twoSides(List<List<T>> sides) {
        if (sides.size() != 1) {
            return sides;
        }
        List<List<T>> two = new ArrayList<>(sides);
        two.add(new ArrayList<T>());
        return two;
    }

    /** What the game knows of a player: how they moved, their grip, their saves. */
    static final class Track {
        /** The last three places of the player (x, y, z), the newest last, and how many are known. */
        final double[][] places = new double[3][];
        int known;
        World world;
        /** How the player moved in a tick, lately (blocks). */
        double[] moved = {0, 0, 0};
        /** The grip left, in ticks; below 0 until the first tick. */
        double grip = -1;
        /** Until this tick, the player's chain is loose (their grip gave out). */
        long slipUntil;
        /** The tick and the time of the last enemy hit on them. */
        long struckTick = Long.MIN_VALUE / 2;
        /** Their round trip, in ticks, and the tick the chain last sent them a speed. */
        int ahead;
        long sentTick = Long.MIN_VALUE / 2;
        long struckMillis;
        /** The last time the chain pulled them after a partner in the air. */
        long draggedMillis;
        /** Ticks held in the air by a partner since they last stood on something. */
        int aloft;
        int saves;
        float shownExp = -1f;
        int shownLevel = -1;

        /** Forgets where they were: a death, a respawn, a teleport. */
        void forget() {
            known = 0;
            moved = new double[] {0, 0, 0};
            aloft = 0;
        }

        /** Where they are this tick: how they moved comes from it. */
        void measure(World in, double x, double y, double z) {
            if (in != world) {
                forget();
                world = in;
            }
            places[0] = places[1];
            places[1] = places[2];
            places[2] = new double[] {x, y, z};
            known = Math.min(3, known + 1);
            if (known >= 2 && step(places[1], places[2]) > TELEPORT) {
                places[0] = null;
                places[1] = null;
                known = 1;
            }
            moved = moved(places, known);
        }
    }

    /** How far apart two places are. */
    private static double step(double[] from, double[] to) {
        double x = to[0] - from[0];
        double y = to[1] - from[1];
        double z = to[2] - from[2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** How a player moved in a tick, from their last places (the newest last): over two ticks when known, to smooth the packets. */
    static double[] moved(double[][] places, int known) {
        if (known >= 3) {
            return new double[] {(places[2][0] - places[0][0]) / 2, (places[2][1] - places[0][1]) / 2,
                (places[2][2] - places[0][2]) / 2};
        }
        if (known == 2) {
            return new double[] {places[2][0] - places[1][0], places[2][1] - places[1][1], places[2][2] - places[1][2]};
        }
        return new double[] {0, 0, 0};
    }

    /** The motion a player has after moving so in a tick (the client's own friction and gravity, {@link #AIR}). */
    static double[] motion(double[] moved, boolean grounded) {
        if (grounded) {
            return new double[] {moved[0] * GROUND, 0, moved[2] * GROUND};
        }
        return new double[] {moved[0] * AIR, (moved[1] - GRAVITY) * DRAG, moved[2] * AIR};
    }

    /** A round trip of this many milliseconds, in ticks (0 when the server does not say), at most {@value #MOST_AHEAD}. */
    static int ahead(int pingMillis) {
        if (pingMillis <= 0) {
            return 0;
        }
        return (int) Math.min(MOST_AHEAD, Math.round(pingMillis / (double) TICK_MS));
    }

    /**
     * Where a player in the air will be, and their motion, this many ticks on, moving by themselves
     * (the client's own air, gravity and drag): what the server sees of them is a round trip old when
     * the speed it sends them lands. Changes the two arrays.
     */
    static void project(double[] at, double[] motion, int ticks) {
        for (int k = 0; k < ticks; k++) {
            for (int axis = 0; axis < 3; axis++) {
                at[axis] += motion[axis];
            }
            motion[0] *= AIR;
            motion[1] = (motion[1] - GRAVITY) * DRAG;
            motion[2] *= AIR;
        }
    }

    /** How long the chain leaves a player alone after an enemy's hit, in ticks: until the server sees the knockback. */
    static int quiet(int ahead) {
        return ahead + 1 + HIT_TICKS;
    }

    /** True if the chain may send a player a speed this tick: once per round trip, so that each one lands before the next is worked out. */
    static boolean mayCorrect(long tick, long sentTick, int ahead) {
        return tick - sentTick > ahead;
    }

    /** A link of a team's chain between two players, a before b in the chain. */
    static final class Link {
        final UUID a;
        final UUID b;
        double length;
        double distance;
        /** Loose while one of its ends slips. */
        boolean loose;
        /** The tick it was last part of a chain. */
        long seen;
        /** Since when an anchor holds the other end in the air (-1: no hold), who holds and who hangs. */
        long holdStart = -1;
        UUID holder;
        UUID held;

        Link(UUID a, UUID b) {
            this.a = a;
            this.b = b;
        }

        UUID other(UUID end) {
            return end.equals(a) ? b : a;
        }

        boolean has(UUID end) {
            return end.equals(a) || end.equals(b);
        }
    }

    /** The grip of an anchor, in ticks: the setting, less than the server's kick of one floating when flying is off. */
    static double mostGrip(int gripSeconds, boolean allowFlight) {
        int ticks = gripSeconds * 20;
        return allowFlight ? ticks : Math.min(ticks, FLOAT_SAFE_TICKS);
    }

    /** The grip that comes back each tick to one who holds nobody: whole in refillSeconds. */
    static double refill(double most, int refillSeconds) {
        return most / (refillSeconds * 20.0);
    }

    /** How deep a slack chain of this length sags between two ends this far apart (its middle, in blocks). */
    static double sag(double length, double distance) {
        if (distance >= length) {
            return 0;
        }
        return Math.min(3, Math.sqrt(length * length - distance * distance) / 2);
    }

    /** The two before and after a player in a chain (one at an end, none alone). */
    static List<UUID> neighbours(List<UUID> chain, UUID id) {
        List<UUID> around = new ArrayList<>();
        int at = chain.indexOf(id);
        if (at > 0) {
            around.add(chain.get(at - 1));
        }
        if (at >= 0 && at + 1 < chain.size()) {
            around.add(chain.get(at + 1));
        }
        return around;
    }

    /** A link on the sidebar: how far apart / how long, green while slack, yellow taut, red loose. */
    static String linkText(double distance, double length, boolean loose) {
        ChatColor colour = loose ? ChatColor.RED : distance >= length - Tether.TAUT ? ChatColor.YELLOW : ChatColor.GREEN;
        return colour + "" + Math.round(distance) + ChatColor.GRAY + "/" + Math.round(length);
    }

    /** True if a void death reads as dragged: the chain pulled them lately, after the last hit on them. */
    static boolean dragged(long draggedMillis, long struckMillis, long now) {
        return draggedMillis > 0 && now - draggedMillis < CREDIT_MS && draggedMillis >= struckMillis;
    }

    private Track track(UUID id) {
        Track track = tracks.get(id);
        if (track == null) {
            track = new Track();
            tracks.put(id, track);
        }
        return track;
    }

    private int saves(UUID id) {
        Track track = tracks.get(id);
        return track == null ? 0 : track.saves;
    }

    // --- The start ------------------------------------------------------------------------------

    /** Bed Fight's set up, then each team's chain in an order drawn now. */
    @Override
    void setUp() {
        super.setUp();
        for (Team team : teams) {
            List<UUID> order = new ArrayList<>(team.members);
            Collections.shuffle(order, ThreadLocalRandom.current());
            orders.put(team.color.id(), order);
        }
    }

    @Override
    void started() {
        super.started();
        repeat(1L, 1L, this::physics);
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        super.welcome(player, gamer);
        List<UUID> order = orders.get(gamer.team.color.id());
        if (order == null || order.size() < 2) {
            player.sendMessage(ChatColor.GOLD + "Chained: " + ChatColor.YELLOW + "alone in your team, you have no chain this game.");
            return;
        }
        List<String> names = new ArrayList<>();
        for (UUID id : order) {
            names.add(gamers.get(id).coloured());
        }
        player.sendMessage(ChatColor.GOLD + "Chained: " + ChatColor.YELLOW + "your team is tied by a chain of " + chain.rope
                + " blocks: " + String.join(ChatColor.GRAY + " - ", names) + ChatColor.YELLOW + ".");
        player.sendMessage(ChatColor.GRAY + "Fall and you pull them after you. Sneak on a block to anchor: you hold them ("
                + chain.gripSeconds + " s of grip, back in " + chain.refillSeconds + " s). Knock one off and the chain may take the other.");
    }

    // --- The chain, each tick -------------------------------------------------------------------

    /** The player if they are in play: in this game, alive, in survival, on its map. */
    private Player inPlay(Gamer gamer) {
        if (gamer.eliminated || gamer.respawning || gamer.away) {
            return null;
        }
        Player player = Bukkit.getPlayer(gamer.id);
        if (player == null || host.gameOf(gamer.id) != this || player.isDead() || player.getGameMode() != GameMode.SURVIVAL
                || player.getWorld() != instance.world()) {
            return null;
        }
        return player;
    }

    /** True if the player stands on a block: one under a corner of their feet. */
    private static boolean onBlock(Location at) {
        World world = at.getWorld();
        int y = (int) Math.floor(at.getY() - 0.05);
        for (double dx : new double[] {-FOOT, FOOT}) {
            for (double dz : new double[] {-FOOT, FOOT}) {
                if (world.getBlockAt((int) Math.floor(at.getX() + dx), y, (int) Math.floor(at.getZ() + dz)).getType().isSolid()) {
                    return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("deprecation") // Player#isOnGround: the client's own word, the one its friction and its fall follow
    private void physics() {
        if (phase != Phase.PLAYING) {
            return;
        }
        tick++;
        long now = System.currentTimeMillis();
        boolean flight = Bukkit.getAllowFlight();
        double most = mostGrip(chain.gripSeconds, flight);
        double refill = refill(most, chain.refillSeconds);
        Map<UUID, Player> players = new HashMap<>();
        Map<UUID, Tether.End> ends = new HashMap<>();
        for (Gamer gamer : gamers.values()) {
            Track track = track(gamer.id);
            Player player = inPlay(gamer);
            if (player == null) {
                track.forget();
                continue;
            }
            Location at = player.getLocation();
            track.measure(at.getWorld(), at.getX(), at.getY(), at.getZ());
            if (track.grip < 0) {
                track.grip = most;
            }
            track.grip = Math.min(track.grip, most);
            boolean grounded = player.isOnGround();
            boolean anchored = tick >= track.slipUntil && grounded && player.isSneaking() && track.grip > 0 && onBlock(at);
            double[] motion = motion(track.moved, grounded);
            double[] place = {at.getX(), at.getY(), at.getZ()};
            track.ahead = ahead(pingOf(player));
            if (!grounded) {
                // in the air: where they will be when what the server sends now lands
                project(place, motion, track.ahead);
            }
            ends.put(gamer.id, new Tether.End(place[0], place[1], place[2], motion[0], motion[1], motion[2], anchored, grounded));
            players.put(gamer.id, player);
            if (grounded) {
                track.aloft = 0;
            }
        }
        List<Link> live = tie(ends);
        // the chain: twice over its links (a chain of three), then the leash's pull once
        for (int pass = 0; pass < 2; pass++) {
            for (Link link : live) {
                if (!link.loose) {
                    Tether.stop(ends.get(link.a), ends.get(link.b), link.length);
                }
            }
        }
        for (Link link : live) {
            if (!link.loose) {
                int roundTrip = 1 + Math.max(track(link.a).ahead, track(link.b).ahead);
                Tether.pull(ends.get(link.a), ends.get(link.b), link.length, chain.pull, roundTrip);
            }
        }
        for (Link link : live) {
            if (!link.loose && link.distance > link.length) {
                credit(link.a, link.b, ends, now);
                credit(link.b, link.a, ends, now);
            }
        }
        for (Map.Entry<UUID, Tether.End> entry : ends.entrySet()) {
            Tether.End end = entry.getValue();
            Track track = track(entry.getKey());
            if (end.moved() && tick - track.struckTick > quiet(track.ahead) && mayCorrect(tick, track.sentTick, track.ahead)) {
                double[] v = end.velocity();
                players.get(entry.getKey()).setVelocity(new Vector(v[0], v[1], v[2]));
                track.sentTick = tick;
            }
        }
        grips(live, ends, most, refill, flight);
        if (tick % DRAW_TICKS == 0) {
            draw(live, ends, players, most);
        }
    }

    /** This tick's links: each team's players in play, in the order of its chain; a link new or back is tied where its ends are. */
    private List<Link> tie(Map<UUID, Tether.End> ends) {
        List<Link> live = new ArrayList<>();
        for (Team team : teams) {
            List<UUID> order = orders.get(team.color.id());
            List<UUID> tied = new ArrayList<>();
            for (UUID id : order == null ? team.members : order) {
                if (ends.containsKey(id)) {
                    tied.add(id);
                }
            }
            for (int i = 0; i + 1 < tied.size(); i++) {
                live.add(link(tied.get(i), tied.get(i + 1), ends));
            }
        }
        links.values().removeIf(link -> link.seen != tick);
        return live;
    }

    private Link link(UUID a, UUID b, Map<UUID, Tether.End> ends) {
        String key = a + ">" + b;
        double d = Tether.distance(ends.get(a), ends.get(b));
        boolean slipping = tick < track(a).slipUntil || tick < track(b).slipUntil;
        Link link = links.get(key);
        if (link == null) {
            link = new Link(a, b);
            link.length = Math.max(chain.rope, d);
            links.put(key, link);
            if (d > chain.rope + 1) {
                tellTied(a, b, d);
                tellTied(b, a, d);
            }
        } else if (slipping) {
            // loose while its end slips: its length waits
            link.loose = true;
        } else if (link.loose) {
            // the grip is back: tied again where they are, no yank
            link.loose = false;
            link.length = Math.max(chain.rope, d);
        } else {
            link.length = Tether.length(link.length, d, chain.rope);
        }
        link.loose = slipping;
        link.distance = d;
        link.seen = tick;
        return link;
    }

    private void tellTied(UUID to, UUID other, double d) {
        Player player = Bukkit.getPlayer(to);
        if (player != null) {
            player.sendMessage(ChatColor.GOLD + "Chained " + ChatColor.YELLOW + "to " + gamers.get(other).coloured() + ChatColor.YELLOW
                    + " again, " + Math.round(d) + " blocks away: the chain shortens as you come together.");
        }
    }

    /**
     * The chain pulled p after q, who is in the air: if an enemy hit q lately, and later than anyone
     * hit p, p's death in the void is theirs.
     */
    private void credit(UUID p, UUID q, Map<UUID, Tether.End> ends, long now) {
        if (!ends.get(p).moved() || !ends.get(q).aloft()) {
            return;
        }
        Gamer pulled = gamers.get(p);
        Gamer faller = gamers.get(q);
        track(p).draggedMillis = now;
        if (faller.lastDamager != null && now - faller.lastDamageAt < CREDIT_MS && faller.lastDamageAt > pulled.lastDamageAt) {
            Gamer by = gamers.get(faller.lastDamager);
            if (by != null && by.team != pulled.team) {
                pulled.lastDamager = faller.lastDamager;
                pulled.lastDamageAt = faller.lastDamageAt;
            }
        }
    }

    /** The grip of each anchor, the holds, the saves, the slips. */
    private void grips(List<Link> live, Map<UUID, Tether.End> ends, double most, double refill, boolean flight) {
        Map<UUID, Integer> loads = new HashMap<>();
        for (Link link : live) {
            UUID holder = null;
            if (!link.loose) {
                if (Tether.holds(ends.get(link.a), ends.get(link.b), link.length)) {
                    holder = link.a;
                } else if (Tether.holds(ends.get(link.b), ends.get(link.a), link.length)) {
                    holder = link.b;
                }
            }
            if (holder == null) {
                endHold(link, ends);
                continue;
            }
            UUID held = link.other(holder);
            Integer load = loads.get(holder);
            loads.put(holder, load == null ? 1 : load + 1);
            track(held).aloft++;
            if (link.holdStart < 0 || !holder.equals(link.holder)) {
                endHold(link, ends);
                startHold(link, holder, held);
            }
        }
        for (UUID id : ends.keySet()) {
            Track track = track(id);
            Integer load = loads.get(id);
            track.grip = Tether.grip(track.grip, load == null ? 0 : load, most, refill);
            if (load != null && track.grip <= 0) {
                slip(id, live);
            }
        }
        if (!flight) {
            // the server kicks one who floats too long: their holder lets go before
            for (Link link : live) {
                if (link.holdStart >= 0 && track(link.held).aloft >= FLOAT_SAFE_TICKS) {
                    slip(link.holder, live);
                }
            }
        }
    }

    private void startHold(Link link, UUID holder, UUID held) {
        link.holdStart = tick;
        link.holder = holder;
        link.held = held;
        for (UUID id : new UUID[] {holder, held}) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                player.playSound(player.getLocation(), Sound.ANVIL_LAND, 0.4f, 1.6f);
            }
        }
    }

    /** A hold is over: a save if the one held stands on something again. */
    private void endHold(Link link, Map<UUID, Tether.End> ends) {
        if (link.holdStart < 0) {
            return;
        }
        Tether.End held = ends.get(link.held);
        boolean saved = held != null && held.grounded && tick - link.holdStart >= SAVE_TICKS;
        link.holdStart = -1;
        if (!saved) {
            return;
        }
        Track track = track(link.holder);
        track.saves++;
        Player holder = Bukkit.getPlayer(link.holder);
        Player heldPlayer = Bukkit.getPlayer(link.held);
        if (holder != null) {
            holder.sendMessage(ChatColor.AQUA + "+1 Save! " + ChatColor.GRAY + "You held " + gamers.get(link.held).coloured()
                    + ChatColor.GRAY + ".");
            holder.playSound(holder.getLocation(), Sound.ORB_PICKUP, 1f, 1.5f);
        }
        if (heldPlayer != null) {
            heldPlayer.sendMessage(gamers.get(link.holder).coloured() + ChatColor.GRAY + " held you.");
        }
    }

    /** The grip of this anchor gave out: their chain goes loose for a while. */
    private void slip(UUID holder, List<Link> live) {
        Track track = track(holder);
        if (tick < track.slipUntil) {
            return;
        }
        track.slipUntil = tick + chain.slipSeconds * 20L;
        track.grip = 0;
        Player player = Bukkit.getPlayer(holder);
        if (player != null) {
            player.sendMessage(ChatColor.RED + "Your grip gave out!");
            player.playSound(player.getLocation(), Sound.ITEM_BREAK, 1f, 0.8f);
        }
        for (Link link : live) {
            if (!link.has(holder)) {
                continue;
            }
            link.holdStart = -1;
            link.loose = true;
            Player other = Bukkit.getPlayer(link.other(holder));
            if (other != null) {
                other.sendMessage(gamers.get(holder).coloured() + ChatColor.RED + "'s grip gave out!");
                other.playSound(other.getLocation(), Sound.ITEM_BREAK, 1f, 0.8f);
            }
        }
    }

    /** The chain in the team's colour between the waists, sagging while slack; sparks under an anchor who holds; the grip in the experience bar. */
    private void draw(List<Link> live, Map<UUID, Tether.End> ends, Map<UUID, Player> players, double most) {
        World world = instance.world();
        Map<UUID, Double> nearest = new HashMap<>();
        for (Link link : live) {
            Location a = players.get(link.a).getLocation();
            Location b = players.get(link.b).getLocation();
            for (UUID end : new UUID[] {link.a, link.b}) {
                Double was = nearest.get(end);
                nearest.put(end, was == null ? link.distance : Math.min(was, link.distance));
            }
            if (link.loose) {
                continue;
            }
            Color colour = gamers.get(link.a).team.color.leather();
            float red = dust(colour.getRed());
            float green = dust(colour.getGreen());
            float blue = dust(colour.getBlue());
            double sag = sag(link.length, link.distance);
            int specks = (int) Math.min(MOST_SPECKS, Math.max(2, Math.ceil(link.distance / SPECK)));
            for (int i = 0; i <= specks; i++) {
                double t = (double) i / specks;
                Location at = new Location(world, a.getX() + (b.getX() - a.getX()) * t,
                        a.getY() + WAIST + (b.getY() - a.getY()) * t - 4 * t * (1 - t) * sag, a.getZ() + (b.getZ() - a.getZ()) * t);
                world.spigot().playEffect(at, Effect.COLOURED_DUST, 0, 0, red, green, blue, 1f, 0, SEEN);
            }
            if (link.holdStart >= 0) {
                Location holder = players.get(link.holder).getLocation();
                world.spigot().playEffect(holder.add(0, 0.1, 0), Effect.MAGIC_CRIT, 0, 0, 0.3f, 0.05f, 0.3f, 0f, 3, SEEN);
            }
        }
        for (Map.Entry<UUID, Player> entry : players.entrySet()) {
            Track track = track(entry.getKey());
            float exp = (float) Math.max(0, Math.min(0.99, track.grip / most));
            Double distance = nearest.get(entry.getKey());
            int level = distance == null ? 0 : (int) Math.round(distance);
            if (Math.abs(exp - track.shownExp) > 0.01f || level != track.shownLevel) {
                entry.getValue().setExp(exp);
                entry.getValue().setLevel(level);
                track.shownExp = exp;
                track.shownLevel = level;
            }
        }
    }

    private static Method getHandle;
    private static Field pingField;
    private static boolean noPing;

    /**
     * The player's round trip in milliseconds as the server measures it (its keep-alives), -1 if this
     * server does not say: the 1.8.8 API has no method for it, the server's player has the field ping
     * (read the same way as the lobby's sidebar does).
     */
    static int pingOf(Player player) {
        if (noPing) {
            return -1;
        }
        try {
            if (getHandle == null) {
                getHandle = player.getClass().getMethod("getHandle");
            }
            Object handle = getHandle.invoke(player);
            if (pingField == null) {
                pingField = handle.getClass().getField("ping");
            }
            return pingField.getInt(handle);
        } catch (ReflectiveOperationException | RuntimeException e) {
            noPing = true;
            return -1;
        }
    }

    /** A colour for the dust of 1.8: 0 reads as full red there, so a hair over it. */
    private static float dust(int channel) {
        return channel == 0 ? 0.001f : channel / 255f;
    }

    // --- Hits, deaths, players gone -------------------------------------------------------------

    @Override
    void hit(Gamer victim, Gamer attacker) {
        super.hit(victim, attacker);
        Track track = track(victim.id);
        track.struckTick = tick;
        track.struckMillis = System.currentTimeMillis();
    }

    @Override
    String how(Gamer victim, Gamer author, boolean voidDeath) {
        Track track = tracks.get(victim.id);
        if (voidDeath && track != null && dragged(track.draggedMillis, track.struckMillis, System.currentTimeMillis())) {
            return author == null ? " was dragged into the void by the chain." : " was dragged into the void by ";
        }
        return super.how(victim, author, voidDeath);
    }

    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        super.died(victim, author, finalKill);
        Track track = tracks.get(victim.id);
        if (track != null) {
            track.forget();
            track.draggedMillis = 0;
            track.shownExp = -1f;
            track.shownLevel = -1;
        }
        if (finalKill) {
            retied(victim);
        }
    }

    @Override
    void left(Gamer gamer) {
        super.left(gamer);
        retied(gamer);
    }

    /** One of a team is out for good: the others are told how they are tied now. */
    private void retied(Gamer gone) {
        List<UUID> order = orders.get(gone.team.color.id());
        if (order == null || order.size() < 2) {
            return;
        }
        List<UUID> left = new ArrayList<>();
        for (UUID id : order) {
            if (!gamers.get(id).eliminated) {
                left.add(id);
            }
        }
        for (UUID id : left) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || host.gameOf(id) != this) {
                continue;
            }
            if (left.size() == 1) {
                player.sendMessage(ChatColor.GOLD + "Chained: " + ChatColor.YELLOW + "you are the last of your team, your chain is gone.");
                continue;
            }
            List<String> names = new ArrayList<>();
            for (UUID other : neighbours(left, id)) {
                names.add(gamers.get(other).coloured());
            }
            player.sendMessage(ChatColor.GOLD + "Chained: " + ChatColor.YELLOW + "you are tied to "
                    + String.join(ChatColor.YELLOW + " and ", names) + ChatColor.YELLOW + " now.");
        }
    }

    // --- Sidebar and end ------------------------------------------------------------------------

    /** Bed Fight's clock and teams, then the chain, the grip, the kills and the saves. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> base = super.lines(viewer);
        List<String> lines = new ArrayList<>(base.subList(0, Math.min(base.size(), 2 + teams.size())));
        lines.add(" ");
        lines.add(chainLine(viewer));
        lines.add(gripLine(viewer));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + (viewer.kills + viewer.finalKills) + ChatColor.WHITE + "  Saves: "
                + ChatColor.GREEN + saves(viewer.id));
        return lines;
    }

    private String chainLine(Gamer viewer) {
        String label = ChatColor.WHITE + "Chain: ";
        if (viewer.eliminated) {
            return label + ChatColor.GRAY + "out";
        }
        List<Link> mine = new ArrayList<>();
        for (Link link : links.values()) {
            if (link.seen == tick && link.has(viewer.id)) {
                mine.add(link);
            }
        }
        if (mine.isEmpty()) {
            List<UUID> order = orders.get(viewer.team.color.id());
            int others = 0;
            for (UUID id : order == null ? viewer.team.members : order) {
                others += !id.equals(viewer.id) && !gamers.get(id).eliminated ? 1 : 0;
            }
            return label + ChatColor.GRAY + (viewer.respawning ? "respawning" : others == 0 ? "none" : "loose");
        }
        if (mine.size() == 1) {
            Link link = mine.get(0);
            String name = ChatColor.stripColor(gamers.get(link.other(viewer.id)).name);
            return label + linkText(link.distance, link.length, link.loose) + " " + ChatColor.GRAY
                    + (name.length() > NAME ? name.substring(0, NAME) : name);
        }
        return label + linkText(mine.get(0).distance, mine.get(0).length, mine.get(0).loose) + ChatColor.GRAY + " & "
                + linkText(mine.get(1).distance, mine.get(1).length, mine.get(1).loose);
    }

    private String gripLine(Gamer viewer) {
        String label = ChatColor.WHITE + "Grip: ";
        Track track = tracks.get(viewer.id);
        if (track == null || track.grip < 0 || viewer.eliminated || viewer.respawning) {
            return label + ChatColor.GRAY + "-";
        }
        if (tick < track.slipUntil) {
            return label + ChatColor.RED + "slipping";
        }
        long percent = Math.round(100 * track.grip / mostGrip(chain.gripSeconds, Bukkit.getAllowFlight()));
        ChatColor colour = percent >= 60 ? ChatColor.GREEN : percent >= 25 ? ChatColor.YELLOW : ChatColor.RED;
        return label + colour + Math.min(100, percent) + "%";
    }

    @Override
    String summaryLine(Gamer gamer) {
        int saves = saves(gamer.id);
        return super.summaryLine(gamer) + ", " + saves + (saves == 1 ? " save" : " saves");
    }

    /** The three first killers, then the anchor with the most saves. */
    @Override
    List<String> endBoard() {
        List<String> lines = super.endBoard();
        Gamer best = null;
        int most = 0;
        for (Gamer gamer : gamers.values()) {
            int saves = saves(gamer.id);
            if (saves > most) {
                most = saves;
                best = gamer;
            }
        }
        if (best != null) {
            lines.add("  " + ChatColor.AQUA + ChatColor.BOLD + "Best Anchor" + ChatColor.GRAY + " - " + best.coloured()
                    + ChatColor.GRAY + " - " + ChatColor.WHITE + most + (most == 1 ? " save" : " saves"));
        }
        return lines;
    }

    @Override
    void cleanUp() {
        super.cleanUp();
        links.clear();
    }
}
