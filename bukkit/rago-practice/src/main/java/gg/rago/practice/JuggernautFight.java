package gg.rago.practice;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Juggernaut (Abel, 29/11: proposed for the parties of three, then « Code Juggernaut a la toute
 * fin »): three players on the maps of the block placement, with its kit. One is the Juggernaut
 * (red, on the first start), the two others (blue, on the second) fight him together. Only the
 * Juggernaut scores: a hit on one of the two +1, one of them in the void +{@value #VOID_BONUS}.
 * The one who knocks the Juggernaut into the void (the last to hit him) takes his place; if nobody
 * hit him, one of the two is drawn. A hit does no damage, only its knockback, as in the block
 * placement. The first to juggernaut.objectif wins; else after juggernaut.minutes the most points
 * win, a draw when the best are level. The stuff proposed to Abel: the better stuff of the Bed Fight
 * 1v2 (stuff-ameliore of RagoBedwars: armour 2, iron, as the kit of the block placement already
 * has, and a stone sword) and his name in red. Played by the host of the block placement 2v2, on
 * its maps. Main thread only.
 */
final class JuggernautFight extends BlockFight {

    /** The id of the mode in the lobby. */
    static final String MODE = "juggernaut";

    private static final String[] PLACES = {
        ChatColor.YELLOW + "" + ChatColor.BOLD + "1st",
        ChatColor.GOLD + "" + ChatColor.BOLD + "2nd",
        ChatColor.RED + "" + ChatColor.BOLD + "3rd",
    };

    private final int minutes;
    private final Random random;
    /** The points of each player, in the order they came. */
    private final Map<UUID, Integer> scores = new LinkedHashMap<>();
    /** Once the game is decided: nothing changes any more. */
    private boolean over;

    private JuggernautFight(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> sides, int target, int minutes,
            Random random) {
        super(host, mode, arena, sides, target);
        this.minutes = minutes;
        this.random = random;
        for (List<Player> side : sides) {
            for (Player player : side) {
                scores.put(player.getUniqueId(), 0);
            }
        }
    }

    /** The lobby brings the players as one team: one of them drawn is the first Juggernaut. */
    static JuggernautFight create(PracticeHost host, GameMode mode, Arena arena, List<List<Player>> teams, int target,
            int minutes) {
        List<Player> all = new ArrayList<>();
        for (List<Player> team : teams) {
            all.addAll(team);
        }
        Random random = new Random();
        Player first = all.get(random.nextInt(all.size()));
        List<Player> others = new ArrayList<>(all);
        others.remove(first);
        return new JuggernautFight(host, mode, arena, Arrays.asList(Collections.singletonList(first), others), target, minutes,
                random);
    }

    /** The Juggernaut now, or null. */
    UUID juggernaut() {
        return sides.isEmpty() || sides.get(0).isEmpty() ? null : sides.get(0).get(0);
    }

    // --- The points -----------------------------------------------------------------------------

    /** A hit of the Juggernaut on one of the two: +1 for him. The two score nothing. */
    @Override
    void landed(Player victim, Player attacker, EntityDamageEvent event) {
        if (attacker == null || phase != Phase.PLAYING || over) {
            return;
        }
        UUID by = attacker.getUniqueId();
        if (!by.equals(juggernaut()) || sameSide(victim.getUniqueId(), by) || sideOf(victim.getUniqueId()) < 0) {
            return;
        }
        add(by, 1);
    }

    /**
     * A fall into the void. One of the two: +{@value #VOID_BONUS} for the Juggernaut. The
     * Juggernaut: the last to hit him takes his place (if nobody did, one of the two drawn). Who
     * fell goes back to their start at once, their kit whole again; the others fight on.
     */
    @Override
    void fell(Player player) {
        UUID id = player.getUniqueId();
        if (sideOf(id) < 0 || phase != Phase.PLAYING || over) {
            player.teleport(spawnOf(id));
            player.setFallDistance(0f);
            return;
        }
        UUID by = killerOf(id);
        deathMessage(player, by, true);
        if (counts()) {
            plugin.lobby().recordKill(mode.id(), by, id);
        }
        UUID juggernaut = juggernaut();
        if (id.equals(juggernaut)) {
            UUID next = nextJuggernaut(by);
            if (next != null) {
                becomes(next, id);
            }
        } else if (juggernaut != null) {
            for (Player each : online()) {
                boolean his = each.getUniqueId().equals(juggernaut);
                each.sendMessage((his ? ChatColor.GREEN + "+" + VOID_BONUS + " for you" : ChatColor.RED + "+" + VOID_BONUS + " for "
                        + nameOf(juggernaut)) + ChatColor.GRAY + " (" + score(juggernaut) + " + " + VOID_BONUS + ")");
            }
            add(juggernaut, VOID_BONUS);
            if (over) {
                return;
            }
        }
        backToStart(player);
    }

    /**
     * Who takes the place of the Juggernaut who fell: the one of the two who hit him last, or, if
     * nobody did, one of the two still here drawn; null if none is left.
     */
    private UUID nextJuggernaut(UUID by) {
        List<UUID> two = new ArrayList<>();
        for (Player player : online(1)) {
            two.add(player.getUniqueId());
        }
        if (by != null && two.contains(by)) {
            return by;
        }
        return two.isEmpty() ? null : two.get(random.nextInt(two.size()));
    }

    /** This player is the Juggernaut now, the one before with the two others: names, armour and sword change. */
    private void becomes(UUID next, UUID before) {
        List<UUID> two = new ArrayList<>(sides.get(1));
        two.remove(next);
        two.add(before);
        resetSides(Arrays.asList(Collections.singletonList(next), two));
        // the lobby learns who fights whom now
        plugin.lobby().teamsChanged(sides);
        for (Player each : online()) {
            plugin.lobby().setGameNameTag(each, CHAT[Math.max(0, sideOf(each.getUniqueId()))].toString());
            boolean him = each.getUniqueId().equals(next);
            title(each, ChatColor.RED + "" + ChatColor.BOLD + (him ? "JUGGERNAUT!" : nameOf(next)), him
                    ? ChatColor.GOLD + "Only you score now" : ChatColor.GRAY + "is the Juggernaut: knock him off");
            each.playSound(each.getLocation(), him ? Sound.LEVEL_UP : Sound.NOTE_PLING, 1f, 1f);
            if (him) {
                // where he stands, his blocks kept: the red of the Juggernaut, his stone sword
                armour(each);
                ItemStack[] items = each.getInventory().getContents();
                swords(items, Material.WOOD_SWORD, Material.STONE_SWORD);
                each.getInventory().setContents(items);
                each.updateInventory();
            }
        }
        broadcast(ChatColor.RED + nameOf(next) + ChatColor.YELLOW + " is the Juggernaut!", null);
        sidebars();
    }

    /** Back on their start at once, their kit whole again (in the colour of their side). */
    private void backToStart(Player player) {
        UUID id = player.getUniqueId();
        forgetHits(id);
        player.setFallDistance(0f);
        clearStart(id);
        player.teleport(spawnOf(id));
        player.setItemOnCursor(null);
        giveKit(player);
        plugin.lobby().setGameNameTag(player, CHAT[Math.max(0, sideOf(id))].toString());
    }

    private int score(UUID player) {
        Integer points = scores.get(player);
        return points == null ? 0 : points;
    }

    /** Points for this player; at the target, the game is theirs. */
    private void add(UUID player, int points) {
        scores.put(player, score(player) + points);
        sidebars();
        if (score(player) >= target) {
            end(nameOf(player) + " reached " + target + " points.", null);
        }
    }

    /** The order of the points, the best first (in the order they came when level). */
    List<UUID> top() {
        List<UUID> top = new ArrayList<>(scores.keySet());
        top.sort((one, other) -> Integer.compare(score(other), score(one)));
        return top;
    }

    /**
     * The winners among these players: the most points. Empty for a draw: all of them level, when
     * nobody left (one who left loses, the others level win together).
     */
    static List<UUID> winners(Map<UUID, Integer> scores, List<UUID> among, boolean someoneLeft) {
        int best = Integer.MIN_VALUE;
        for (UUID id : among) {
            best = Math.max(best, scores.getOrDefault(id, 0));
        }
        List<UUID> winners = new ArrayList<>();
        for (UUID id : among) {
            if (scores.getOrDefault(id, 0) == best) {
                winners.add(id);
            }
        }
        boolean draw = !someoneLeft && winners.size() == among.size() && among.size() > 1;
        return draw ? Collections.<UUID>emptyList() : winners;
    }

    /** The end: the top 3, then the most points win against the others (a leaver loses); all level, a draw. */
    private void end(String why, UUID leaver) {
        if (over) {
            return;
        }
        over = true;
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "Final points:", null);
        List<UUID> top = top();
        for (int place = 0; place < top.size() && place < PLACES.length; place++) {
            UUID id = top.get(place);
            int points = score(id);
            broadcast("  " + PLACES[place] + ChatColor.GRAY + " - " + ChatColor.WHITE + nameOf(id) + ChatColor.GRAY + " - "
                    + ChatColor.WHITE + points + ChatColor.GRAY + " point" + (points == 1 ? "" : "s"), null);
        }
        List<UUID> among = new ArrayList<>(scores.keySet());
        among.remove(leaver);
        List<UUID> winners = winners(scores, among, leaver != null);
        String reason = why == null ? null : ChatColor.GRAY + why;
        if (winners.isEmpty()) {
            finish(-1, reason);
            return;
        }
        List<UUID> losers = new ArrayList<>(scores.keySet());
        losers.removeAll(winners);
        resetSides(Arrays.asList(winners, losers));
        finish(0, reason);
    }

    @Override
    void wonBy(int side) {
        end(null, null);
    }

    /** The lobby learns the sides the game made of its one team (RagoBot, the opponents). */
    @Override
    void roundReset() {
        super.roundReset();
        plugin.lobby().teamsChanged(sides);
    }

    /** One minute left, then the time is up: the most points win. */
    @Override
    void onSecond() {
        super.onSecond();
        if (over || phase != Phase.PLAYING) {
            return;
        }
        int limit = minutes * 60;
        if (limit > 60 && seconds == limit - 60) {
            broadcast(ChatColor.YELLOW + "One minute left.", Sound.NOTE_STICKS);
        } else if (seconds >= limit) {
            broadcast(ChatColor.YELLOW + "Time is up: the most points win.", Sound.NOTE_BASS);
            end(null, null);
        }
    }

    /** A player gone: the game ends at once on the points, and they lose it. */
    @Override
    void leave(Player player, boolean toLobby) {
        if (phase == Phase.ENDED || over) {
            super.leave(player, toLobby);
            return;
        }
        UUID id = player.getUniqueId();
        plugin.spectators().playerLeft(this, player);
        plugin.lobby().forfeited(mode.id(), id);
        host.release(id);
        end(nameOf(id) + " left: the game ends on the points.", id);
        if (toLobby) {
            plugin.lobby().sendToLobby(player);
        }
    }

    // --- The stuff ------------------------------------------------------------------------------

    /** The kit of the block placement; the Juggernaut's sword in stone. */
    @Override
    void afterKit(Player player) {
        super.afterKit(player);
        if (player.getUniqueId().equals(juggernaut())) {
            ItemStack[] items = player.getInventory().getContents();
            swords(items, Material.WOOD_SWORD, Material.STONE_SWORD);
            player.getInventory().setContents(items);
        }
    }

    /** Each sword of this type becomes one of the other, its enchantments kept. */
    static void swords(ItemStack[] items, Material from, Material to) {
        for (ItemStack item : items) {
            if (item != null && item.getType() == from) {
                item.setType(to);
            }
        }
    }

    // --- What the players read ------------------------------------------------------------------

    @Override
    String title() {
        return "Juggernaut";
    }

    @Override
    String goal() {
        return target + " points";
    }

    @Override
    void intro(Player player) {
        UUID id = player.getUniqueId();
        plugin.lobby().setGameNameTag(player, CHAT[Math.max(0, sideOf(id))].toString());
        player.sendMessage(ChatColor.YELLOW + "" + ChatColor.BOLD + "Juggernaut" + ChatColor.YELLOW + ": the Juggernaut "
                + ChatColor.RED + "(red)" + ChatColor.YELLOW + " against the two others " + ChatColor.BLUE + "(blue)"
                + ChatColor.YELLOW + ". Only the Juggernaut scores: a hit +1, one of them in the void +" + VOID_BONUS + ".");
        player.sendMessage(ChatColor.YELLOW + "Knock the Juggernaut into the void and you are the Juggernaut. First to "
                + target + " points, or the most points after " + minutes + " minutes.");
        player.sendMessage(id.equals(juggernaut()) ? ChatColor.GOLD + "You are the Juggernaut!" : ChatColor.GRAY
                + "The Juggernaut: " + ChatColor.RED + nameOf(juggernaut()));
    }

    @Override
    void extraLines(UUID viewer, List<String> lines) {
        lines.add(ChatColor.GRAY + "Juggernaut: a hit +1, void +" + VOID_BONUS);
    }

    @Override
    List<String> sidebar(UUID viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(cut(mode.name()));
        lines.add("");
        UUID juggernaut = juggernaut();
        lines.add(cut(ChatColor.WHITE + "Juggernaut: " + ChatColor.RED + (juggernaut == null ? "-" : nameOf(juggernaut))));
        lines.add(ChatColor.GRAY + "First to " + target);
        lines.add(" ");
        for (UUID id : top()) {
            lines.add(cut((id.equals(juggernaut) ? ChatColor.RED : ChatColor.BLUE) + nameOf(id) + ChatColor.GRAY + ": "
                    + ChatColor.YELLOW + score(id) + (id.equals(viewer) ? ChatColor.GRAY + " (you)" : "")));
        }
        lines.add("  ");
        extraLines(viewer, lines);
        lines.add(ChatColor.WHITE + "Time left: " + ChatColor.GREEN + clock(Math.max(0, minutes * 60 - seconds)));
        return lines;
    }

    /** "(Alice 42, Bob 10, Carl 3)". */
    @Override
    String result(int winner) {
        List<String> parts = new ArrayList<>();
        for (UUID id : top()) {
            parts.add(nameOf(id) + " " + score(id));
        }
        return "(" + String.join(", ", parts) + ")";
    }
}
