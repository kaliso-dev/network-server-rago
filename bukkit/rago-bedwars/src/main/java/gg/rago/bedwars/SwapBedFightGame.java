package gg.rago.bedwars;

import gg.rago.lobby.api.LobbyService;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

/**
 * Swap Bed Fight (Abel, 2/12: « Une partie de bedfight classique 1v1, sauf que ça swap de joueur
 * toutes les 20 secondes : comme ça tous les joueurs de la party jouent »): a Bed Fight where each
 * team has one player on the map at a time, the others watching through their eyes. Every
 * swap-bed-fight.secondes-tour seconds (rago-bedwars' config.yml, 20 by default), the next one of
 * each team takes over right where the one on the map stands, with the same items (in the places of
 * their own hotbar), armour, health and effects; the one who goes out watches the one who came in.
 * A team of one plays on alone (the one of a 1v3). A swap while the player on the map is dead comes
 * at the respawn: the next one comes back on the island. Each team is one player of a classic Bed
 * Fight: it comes back while its bed stands, and once it is gone, a death puts the whole team out.
 * One who leaves while on the map hands over at once. The 1v3 comes from the lobby as one side of
 * four: one plays alone against the three others in turn (one of a party with the others).
 * Main thread only.
 */
final class SwapBedFightGame extends BedFightGame {

    /** The relay of each team. */
    private final Map<Team, SwapRelay<UUID>> relays = new HashMap<>();
    /** The teams whose turn changes at the respawn of their player: the swap came while they were dead. */
    private final Set<Team> swapAtRespawn = new HashSet<>();
    /** The seconds of a turn on the map. */
    private final int turnSeconds;
    /** The seconds before the next swap. */
    private int swapLeft;

    SwapBedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sidesOf(sides, plugin.lobby()));
        turnSeconds = plugin.settings().swapSeconds();
        swapLeft = turnSeconds;
        for (Team team : teams) {
            List<UUID> order = new ArrayList<>(team.members);
            // who starts, drawn: not always the party leader
            Collections.shuffle(order, ThreadLocalRandom.current());
            relays.put(team, new SwapRelay<>(order));
        }
    }

    /** A 1v3 comes as one side of four: one alone (not one of a party with others there), the three others together. */
    static List<List<Player>> sidesOf(List<List<Player>> sides, LobbyService lobby) {
        if (sides.size() != 1 || sides.get(0).size() < 2) {
            return sides;
        }
        return ClutchScenarioGame.alone(sides, ClutchScenarioGame.drawAlone(sides.get(0),
                (one, other) -> lobby.sameParty(one.getUniqueId(), other.getUniqueId()), ThreadLocalRandom.current()));
    }

    /** True if this player is the one of their team on the map. */
    boolean onTheMap(Gamer gamer) {
        SwapRelay<UUID> relay = relays.get(gamer.team);
        return relay == null || relay.isActive(gamer.id);
    }

    /** True if this player can take over: in the game, not out of it. */
    private boolean mayPlay(UUID id) {
        Gamer gamer = gamers.get(id);
        return gamer != null && !gamer.eliminated && !gamer.away && present(gamer);
    }

    /** The one of each team on the map: on the island; the others watch them. */
    @Override
    void place(Player player, Gamer gamer) {
        if (onTheMap(gamer)) {
            super.place(player, gamer);
            player.setLevel(turnSeconds);
            return;
        }
        prepare(player);
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(spawnOf(gamer));
        player.setLevel(turnSeconds);
        follow(gamer.team);
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        super.welcome(player, gamer);
        if (relays.get(gamer.team).order().size() < 2) {
            player.sendMessage(ChatColor.GOLD + "Swap: you play alone, all the game. The others take turns on the map, one at a"
                    + " time, every " + turnSeconds + " seconds.");
            return;
        }
        player.sendMessage(ChatColor.GOLD + "Swap: one player of your team on the map at a time. Every " + turnSeconds
                + " seconds the next one takes over, right where they stand, with the same items and health. Once your bed"
                + " is gone, one death and your whole team is out.");
        if (!onTheMap(gamer)) {
            player.sendMessage(ChatColor.YELLOW + "You watch " + ChatColor.WHITE + nameOf(relays.get(gamer.team).active())
                    + ChatColor.YELLOW + " for now: be ready, your turn comes.");
        }
    }

    // --- The clock of the swaps -----------------------------------------------------------------

    @Override
    void everySecond() {
        super.everySecond();
        if (phase != Phase.PLAYING) {
            return;
        }
        swapLeft--;
        if (swapLeft <= 0) {
            swapLeft = turnSeconds;
            for (Team team : teams) {
                swap(team);
            }
        } else if (swapLeft <= 3) {
            warn();
        }
        clockBars();
    }

    /** 3, 2, 1: the player on the map and the one who comes next of each team hear it. */
    private void warn() {
        for (Team team : teams) {
            SwapRelay<UUID> relay = relays.get(team);
            UUID next = relay.next(this::mayPlay);
            if (next == null) {
                continue;
            }
            Player on = Bukkit.getPlayer(relay.active());
            Player in = Bukkit.getPlayer(next);
            if (on != null) {
                on.sendTitle("", ChatColor.YELLOW + "Swap in " + ChatColor.RED + swapLeft);
                on.playSound(on.getLocation(), Sound.NOTE_STICKS, 1f, 1f);
            }
            if (in != null) {
                in.sendTitle("", ChatColor.GREEN + "Your turn in " + ChatColor.RED + swapLeft);
                in.playSound(in.getLocation(), Sound.NOTE_STICKS, 1f, 1f);
            }
        }
    }

    /** The experience bar of everyone in the game counts the seconds to the next swap. */
    private void clockBars() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && present(gamer)) {
                player.setLevel(swapLeft);
                player.setExp(Math.max(0f, Math.min(0.99f, swapLeft / (float) turnSeconds)));
            }
        }
    }

    /** The turn of this team changes: the next one takes over (at the respawn if the one on the map is dead). */
    private void swap(Team team) {
        SwapRelay<UUID> relay = relays.get(team);
        Gamer out = gamers.get(relay.active());
        UUID next = relay.next(this::mayPlay);
        if (next == null || out.eliminated) {
            return;
        }
        if (out.respawning) {
            swapAtRespawn.add(team);
            return;
        }
        Player from = Bukkit.getPlayer(out.id);
        Player to = Bukkit.getPlayer(next);
        if (from == null || to == null || from.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        handOver(team, from, out, to, gamers.get(next));
    }

    /**
     * The one who comes in takes the place of the one on the map: where they stand, how they move,
     * their items (in the places of the newcomer's own hotbar), armour, health, food and effects;
     * the one who goes out watches them.
     */
    private void handOver(Team team, Player from, Gamer out, Player to, Gamer in) {
        from.closeInventory();
        Location at = from.getLocation();
        Vector velocity = from.getVelocity();
        float fall = from.getFallDistance();
        double health = from.getHealth();
        int food = from.getFoodLevel();
        float saturation = from.getSaturation();
        int fire = from.getFireTicks();
        Collection<PotionEffect> effects = new ArrayList<>(from.getActivePotionEffects());
        ItemStack[] contents = copies(from.getInventory().getContents());
        ItemStack[] armour = copies(from.getInventory().getArmorContents());
        ItemStack heldItem = contents[from.getInventory().getHeldItemSlot()];
        Material held = heldItem == null ? null : heldItem.getType();
        // the places of the items as the one going out had them: theirs at their next turn or life
        layouts.put(out.id, layoutOf(contents, layouts.get(out.id)));
        ItemStack[] mine = handedOver(contents, layoutFor(to, in));
        from.getInventory().clear();
        from.getInventory().setArmorContents(null);
        heal(from);
        from.setGameMode(GameMode.SPECTATOR);

        unfollow(to);
        to.closeInventory();
        to.setGameMode(GameMode.SURVIVAL);
        to.setAllowFlight(false);
        to.setFlying(false);
        to.teleport(at);
        to.getInventory().setContents(mine);
        to.getInventory().setArmorContents(armour);
        to.getInventory().setHeldItemSlot(slotOf(mine, held, from.getInventory().getHeldItemSlot()));
        to.setHealth(Math.max(0.5, Math.min(health, to.getMaxHealth())));
        to.setFoodLevel(food);
        to.setSaturation(saturation);
        to.setFireTicks(fire);
        to.setFallDistance(fall);
        for (PotionEffect effect : to.getActivePotionEffects()) {
            to.removePotionEffect(effect.getType());
        }
        for (PotionEffect effect : effects) {
            to.addPotionEffect(effect, true);
        }
        to.setVelocity(velocity);
        to.updateInventory();
        // the newcomer goes on with the body: its armour, and who hit it last (for a fall into the void)
        in.armor = out.armor;
        in.lastDamager = out.lastDamager;
        in.lastDamageAt = out.lastDamageAt;
        out.lastDamager = null;
        relays.get(team).handTo(in.id);
        swapped(team, out, in);
    }

    /** Everyone of the team is told: the newcomer goes, the others watch them. */
    private void swapped(Team team, Gamer out, Gamer in) {
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            Player player = Bukkit.getPlayer(member);
            if (player == null || !present(gamer)) {
                continue;
            }
            if (gamer == in) {
                player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "YOUR TURN!", ChatColor.GRAY + "You take over from "
                        + ChatColor.WHITE + out.name);
                player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1.5f);
            } else if (gamer == out) {
                player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "SWAP!", ChatColor.GRAY + "You watch "
                        + ChatColor.WHITE + in.name);
            }
            player.sendMessage(ChatColor.GRAY + "Swap: " + in.coloured() + ChatColor.GRAY + " takes over from "
                    + out.coloured() + ChatColor.GRAY + ".");
        }
        follow(team);
        sidebars();
    }

    /** In a moment (the newcomer placed), those of the team who wait watch through the eyes of the one on the map. */
    private void follow(final Team team) {
        later(5L, () -> {
            if (phase == Phase.ENDED) {
                return;
            }
            Player on = Bukkit.getPlayer(relays.get(team).active());
            if (on == null) {
                return;
            }
            for (UUID member : team.members) {
                Gamer gamer = gamers.get(member);
                Player player = Bukkit.getPlayer(member);
                if (player != null && player != on && !onTheMap(gamer) && present(gamer)
                        && player.getGameMode() == GameMode.SPECTATOR && player.getWorld().equals(on.getWorld())) {
                    try {
                        player.setSpectatorTarget(on);
                    } catch (IllegalArgumentException notSpectator) {
                        // no longer a spectator: nothing to watch
                    }
                }
            }
        });
    }

    /** A spectator who comes on the map: their own eyes again. */
    private static void unfollow(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR) {
            try {
                player.setSpectatorTarget(null);
            } catch (IllegalArgumentException notSpectator) {
                // not a spectator any more
            }
        }
    }

    // --- Deaths, respawns, departures -----------------------------------------------------------

    /** One who waits their turn never dies (a spectator under the map): back above it. */
    @Override
    void kill(Player victim, Player killer, boolean voidDeath) {
        Gamer gamer = gamers.get(victim.getUniqueId());
        if (gamer != null && !gamer.eliminated && !onTheMap(gamer)) {
            victim.setFallDistance(0f);
            if (voidDeath) {
                victim.teleport(watchPoint());
                follow(gamer.team);
            }
            return;
        }
        super.kill(victim, killer, voidDeath);
    }

    /** The bed gone, the death of the one on the map puts the whole team out: it is one player of a Bed Fight. */
    @Override
    void died(Gamer victim, Gamer author, boolean out) {
        super.died(victim, author, out);
        if (!out) {
            return;
        }
        swapAtRespawn.remove(victim.team);
        for (UUID member : victim.team.members) {
            Gamer mate = gamers.get(member);
            if (mate == victim || mate.eliminated) {
                continue;
            }
            mate.eliminated = true;
            Player player = Bukkit.getPlayer(member);
            if (player != null && present(mate)) {
                unfollow(player);
                outOfGame(player, mate);
            }
        }
    }

    /** A swap came while the one on the map was dead: the next one comes back on the island in their place. */
    @Override
    void respawn(Player player, Gamer gamer) {
        Team team = gamer.team;
        SwapRelay<UUID> relay = relays.get(team);
        if (swapAtRespawn.remove(team) && relay != null && relay.isActive(gamer.id)) {
            UUID next = relay.next(this::mayPlay);
            Player to = next == null ? null : Bukkit.getPlayer(next);
            if (to != null) {
                Gamer in = gamers.get(next);
                gamer.respawning = false;
                gamer.respawn = null;
                relay.handTo(next);
                unfollow(to);
                super.respawn(to, in);
                swapped(team, gamer, in);
                return;
            }
        }
        super.respawn(player, gamer);
        follow(team);
    }

    /** The one on the map left (out of the server, /spawn): the next one of the team takes over at once. */
    @Override
    void left(Gamer gamer) {
        super.left(gamer);
        Team team = gamer.team;
        SwapRelay<UUID> relay = relays.get(team);
        if (relay == null || !relay.isActive(gamer.id) || phase == Phase.ENDED) {
            return;
        }
        swapAtRespawn.remove(team);
        UUID next = relay.next(this::mayPlay);
        Player to = next == null ? null : Bukkit.getPlayer(next);
        if (to == null) {
            return;
        }
        Gamer in = gamers.get(next);
        Player from = Bukkit.getPlayer(gamer.id);
        if (phase == Phase.PLAYING && from != null && from.getGameMode() != GameMode.SPECTATOR) {
            handOver(team, from, gamer, to, in);
            return;
        }
        relay.handTo(next);
        unfollow(to);
        if (phase == Phase.STARTING) {
            super.place(to, in);
        } else {
            in.respawning = false;
            super.respawn(to, in);
        }
        swapped(team, gamer, in);
    }

    // --- The sidebar ----------------------------------------------------------------------------

    /**
     * The bed fight's sidebar, with the next swap under the clock and who of the team is on the map
     * in place of the final kills and beds broken: room is kept for the mode's name on top.
     */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> base = super.lines(viewer);
        int kills = 3 + teams.size();
        if (base.size() <= kills) {
            return base;
        }
        List<String> lines = new ArrayList<>();
        lines.add(base.get(0));
        lines.add(ChatColor.WHITE + "Swap in " + ChatColor.GREEN + swapLeft + "s");
        // the blank line, the teams, the blank line, the kills
        lines.addAll(base.subList(1, kills + 1));
        SwapRelay<UUID> relay = relays.get(viewer.team);
        if (relay != null && relay.order().size() > 1) {
            lines.add(cut(ChatColor.WHITE + "On the map: " + ChatColor.GREEN + nameOf(relay.active())));
        }
        return lines;
    }

    private String nameOf(UUID id) {
        Gamer gamer = gamers.get(id);
        return gamer == null ? "?" : ChatColor.stripColor(gamer.name);
    }

    // --- The items handed over ------------------------------------------------------------------

    /** The places the newcomer has the items in: those of their last turn or life, else of their kit. */
    private Material[] layoutFor(Player player, Gamer gamer) {
        Material[] saved = layouts.get(gamer.id);
        if (saved != null) {
            return saved;
        }
        ItemStack[] kit = lobbyKit(player, gamer);
        return layoutOf(kit != null ? kit : defaultKit(), null);
    }

    /** The items of the one going out in the newcomer's places; as they were if some would not fit. */
    static ItemStack[] handedOver(ItemStack[] contents, Material[] layout) {
        ItemStack[] placed = arranged(contents, layout);
        if (count(placed) != count(contents)) {
            return contents;
        }
        ItemStack[] out = new ItemStack[contents.length];
        System.arraycopy(placed, 0, out, 0, Math.min(placed.length, out.length));
        for (int slot = out.length; slot < placed.length; slot++) {
            if (placed[slot] != null) {
                return contents;
            }
        }
        return out;
    }

    /** The slot of the hotbar that holds this kind of item (the one the player had in hand), else this one. */
    static int slotOf(ItemStack[] items, Material held, int otherwise) {
        if (held != null) {
            for (int slot = 0; slot < 9 && slot < items.length; slot++) {
                if (items[slot] != null && items[slot].getType() == held) {
                    return slot;
                }
            }
        }
        return otherwise;
    }

    private static int count(ItemStack[] items) {
        int count = 0;
        for (ItemStack item : items) {
            if (item != null && item.getType() != Material.AIR) {
                count++;
            }
        }
        return count;
    }

    private static ItemStack[] copies(ItemStack[] items) {
        ItemStack[] copies = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copies[i] = items[i] == null || items[i].getType() == Material.AIR ? null : items[i].clone();
        }
        return copies;
    }

    /** A sidebar line is 40 characters at most. */
    private static String cut(String line) {
        return line.length() <= 40 ? line : line.substring(0, 40);
    }
}
