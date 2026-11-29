package gg.rago.practice;

import gg.rago.game.LoneRotation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * The rounds of a Block Placement 1v2 in turn (Abel, 29/11: « des mods 2v2 a 3 »): each player
 * plays alone in turn against the two others ({@link LoneRotation}), a round being a block
 * placement game (a hit +1, the void +10) that the one alone wins at block-fight-1v2.objectif-seul
 * and the two others, who share one score, at points-pour-gagner.block-fight. A round won alone
 * gives block-fight-1v2.points-seul points, won together block-fight-1v2.points-duo to each; after
 * the last round the most points win. Main thread only.
 */
final class BlockFightTurns {

    /** block-fight-1v2 in config.yml: the target of the one alone, and the rounds. */
    static final class Settings {
        /** The points the one alone plays to (the two others: the target of the block placement). */
        final int target;
        final LoneRotation.Settings rounds;

        Settings(int target, LoneRotation.Settings rounds) {
            this.target = target;
            this.rounds = rounds;
        }
    }

    private static final String[] PLACES = {
        ChatColor.YELLOW + "" + ChatColor.BOLD + "1st",
        ChatColor.GOLD + "" + ChatColor.BOLD + "2nd",
        ChatColor.RED + "" + ChatColor.BOLD + "3rd",
    };

    private final BlockFight game;
    final LoneRotation<UUID> rotation;
    /** Once the last round is over, or a player left: nothing changes any more. */
    private boolean over;

    BlockFightTurns(BlockFight game, List<UUID> players, List<UUID> turns, LoneRotation.Settings settings) {
        this.game = game;
        this.rotation = new LoneRotation<>(players, turns, settings);
    }

    /** The sides of this round: the one alone first (red), the others together (blue). */
    List<List<UUID>> sides() {
        return Arrays.asList(Collections.singletonList(rotation.alone()), rotation.duo());
    }

    /** True once the game is decided: nothing to play any more. */
    boolean over() {
        return over;
    }

    /** A round won, by the one alone or by the two others: its points, then the next round or the end. */
    void roundWon(boolean byAlone) {
        if (over) {
            return;
        }
        int round = rotation.round();
        UUID alone = rotation.alone();
        List<UUID> duo = rotation.duo();
        String score = ChatColor.GRAY + " (" + game.points[0] + " - " + game.points[1] + ")";
        boolean last = rotation.won(byAlone);
        LoneRotation.Settings settings = rotation.settings();
        String head = ChatColor.YELLOW + "Round " + round + "/" + rotation.rounds() + ": ";
        if (byAlone) {
            game.broadcast(head + ChatColor.WHITE + game.nameOf(alone) + ChatColor.GOLD + " wins alone! +" + settings.pointsAlone
                    + score, null);
        } else {
            game.broadcast(head + ChatColor.WHITE + game.nameOf(duo.get(0)) + ChatColor.YELLOW + " and " + ChatColor.WHITE
                    + game.nameOf(duo.get(duo.size() - 1)) + ChatColor.YELLOW + " win against " + ChatColor.WHITE
                    + game.nameOf(alone) + ChatColor.YELLOW + ". +" + settings.pointsDuo + " each" + score, null);
        }
        game.broadcast(ChatColor.GRAY + "Points: " + pointsLine(), null);
        for (Player player : game.online()) {
            UUID id = player.getUniqueId();
            game.pointSound(player, byAlone ? id.equals(alone) : duo.contains(id));
        }
        if (last) {
            finish(null, null);
            return;
        }
        game.broadcast(ChatColor.YELLOW + "Next round: " + ChatColor.WHITE + game.nameOf(rotation.alone()) + ChatColor.YELLOW
                + " plays alone.", null);
        game.resetSides(sides());
        Arrays.fill(game.points, 0);
        game.startRound();
    }

    /**
     * The end: the top 3, then the most points win against the others; all level, a draw. A player
     * who left (leaver, or null) loses, and the others are compared among themselves.
     */
    void finish(UUID leaver, String why) {
        over = true;
        game.broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "Final points:", null);
        List<UUID> top = rotation.top();
        for (int place = 0; place < top.size() && place < PLACES.length; place++) {
            UUID id = top.get(place);
            game.broadcast(topLine(place, game.nameOf(id), rotation.points(id), rotation.winsAlone(id)), null);
        }
        List<UUID> among = new ArrayList<>(rotation.players());
        among.remove(leaver);
        if (leaver == null && rotation.draw(among)) {
            game.finish(-1, why);
            return;
        }
        List<UUID> winners = rotation.winners(among);
        List<UUID> losers = new ArrayList<>(rotation.players());
        losers.removeAll(winners);
        game.resetSides(Arrays.asList(winners, losers));
        game.finish(0, why);
    }

    /** A player left during the game: it ends at once on the points, and they lose it. */
    void left(Player player, boolean toLobby) {
        UUID id = player.getUniqueId();
        game.plugin.spectators().playerLeft(game, player);
        game.plugin.lobby().forfeited(game.mode.id(), id);
        game.host.release(id);
        if (!over) {
            finish(id, ChatColor.GRAY + game.nameOf(id) + " left: the game ends on the points.");
        }
        if (toLobby) {
            game.plugin.lobby().sendToLobby(player);
        }
    }

    /** "  1st - Alice - 4 points, 1 round won alone": a place of the top, from 0. */
    static String topLine(int place, String name, int points, int winsAlone) {
        return "  " + PLACES[place] + ChatColor.GRAY + " - " + ChatColor.WHITE + name + ChatColor.GRAY + " - " + ChatColor.WHITE
                + points + ChatColor.GRAY + " point" + (points == 1 ? "" : "s") + ", " + ChatColor.WHITE + winsAlone
                + ChatColor.GRAY + " round" + (winsAlone == 1 ? "" : "s") + " won alone";
    }

    /** "Alice 4, Bob 2, Carl 1": the points of each one, from the best. */
    String pointsLine() {
        StringBuilder line = new StringBuilder();
        for (UUID id : rotation.top()) {
            if (line.length() > 0) {
                line.append(ChatColor.GRAY).append(", ");
            }
            line.append(ChatColor.WHITE).append(game.nameOf(id)).append(' ').append(ChatColor.YELLOW).append(rotation.points(id));
        }
        return line.toString();
    }

    /** What the intro says of the rounds. */
    String rule() {
        LoneRotation.Settings settings = rotation.settings();
        return "Each of you plays alone in turn, " + rotation.rounds() + " rounds: a round won alone +" + settings.pointsAlone
                + ", won together +" + settings.pointsDuo + " each. The most points win.";
    }

    /** The title of a round for this player: alone, or with whom. */
    void roundTitle(Player player) {
        UUID alone = rotation.alone();
        game.title(player, ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + rotation.round(),
                player.getUniqueId().equals(alone) ? ChatColor.GOLD + "You play alone" : ChatColor.WHITE + game.nameOf(alone)
                + ChatColor.GRAY + " plays alone: you are together");
    }

    /** The lines of the sidebar: the round, the score of each side, the points of each player. */
    List<String> sidebar(UUID viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(Duel.cut(game.mode.name()));
        lines.add("");
        lines.add(ChatColor.WHITE + "Round " + ChatColor.GREEN + rotation.round() + "/" + rotation.rounds());
        lines.add(Duel.cut(Duel.CHAT[0] + "Alone: " + ChatColor.WHITE + game.points[0] + "/" + game.targetOf(0)
                + ChatColor.GRAY + " " + game.nameOf(rotation.alone())));
        lines.add(Duel.CHAT[1] + "Duo: " + ChatColor.WHITE + game.points[1] + "/" + game.targetOf(1));
        lines.add(" ");
        lines.add(ChatColor.WHITE + "Points:");
        for (UUID id : rotation.top()) {
            lines.add(Duel.cut(ChatColor.GRAY + " " + game.nameOf(id) + " " + ChatColor.YELLOW + rotation.points(id)
                    + (id.equals(viewer) ? ChatColor.GRAY + " (you)" : "")));
        }
        lines.add("  ");
        return lines;
    }

    /** The result at the end: the points of each one. */
    String result() {
        return "(" + ChatColor.stripColor(pointsLine()) + ")";
    }
}
