package gg.rago.practice;

import gg.rago.game.LoneRotation;
import gg.rago.game.PairRotation;
import gg.rago.game.TeamRounds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * The rounds of a block placement where the teams change (Abel, 29/11: « des mods 2v2 a 3 »),
 * each round a block placement game (a hit +1, the void +10) on the map rebuilt:
 * <ul>
 * <li>the 1v2 in turn ({@link LoneRotation}): each player alone in turn against the two others;
 * the one alone wins the round at block-fight-1v2.objectif-seul, the two others, who share one
 * score, at points-pour-gagner.block-fight; a round won alone gives block-fight-1v2.points-seul
 * points, won together block-fight-1v2.points-duo to each;</li>
 * <li>the Rotation 2v2 ({@link PairRotation}: a party of three with RagoBot): each plays with each
 * in turn, a round won is a point for each of its two winners.</li>
 * </ul>
 * After the last round the most points win. Main thread only.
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
    final TeamRounds<UUID> rounds;
    /** The 1v2 in turn, or null for the Rotation 2v2. */
    private final LoneRotation<UUID> lone;
    /** Once the last round is over, or a player left: nothing changes any more. */
    private boolean over;

    /** A 1v2 in turn. */
    BlockFightTurns(BlockFight game, LoneRotation<UUID> lone) {
        this.game = game;
        this.rounds = lone;
        this.lone = lone;
    }

    /** A Rotation 2v2. */
    BlockFightTurns(BlockFight game, PairRotation<UUID> pairs) {
        this.game = game;
        this.rounds = pairs;
        this.lone = null;
    }

    /** The sides of this round: in a 1v2 the one alone first (red), the others together (blue). */
    List<List<UUID>> sides() {
        return rounds.teams();
    }

    /** True once the game is decided: nothing to play any more. */
    boolean over() {
        return over;
    }

    /** A round won by this side: its points, then the next round or the end. */
    void roundWon(int side) {
        if (over) {
            return;
        }
        int round = rounds.round();
        List<List<UUID>> teams = rounds.teams();
        String score = ChatColor.GRAY + " (" + game.points[side] + " - " + game.points[1 - side] + ")";
        boolean last = rounds.wonBy(side);
        String head = ChatColor.YELLOW + "Round " + round + "/" + rounds.rounds() + ": ";
        if (lone == null) {
            game.broadcast(head + ChatColor.WHITE + names(teams.get(side)) + ChatColor.GOLD + " win! +1 each" + score, null);
        } else if (side == 0) {
            game.broadcast(head + ChatColor.WHITE + game.nameOf(teams.get(0).get(0)) + ChatColor.GOLD + " wins alone! +"
                    + lone.settings().pointsAlone + score, null);
        } else {
            game.broadcast(head + ChatColor.WHITE + names(teams.get(1)) + ChatColor.YELLOW + " win against " + ChatColor.WHITE
                    + game.nameOf(teams.get(0).get(0)) + ChatColor.YELLOW + ". +" + lone.settings().pointsDuo + " each" + score,
                    null);
        }
        game.broadcast(ChatColor.GRAY + (lone == null ? "Rounds won: " : "Points: ") + pointsLine(), null);
        for (Player player : game.online()) {
            game.pointSound(player, teams.get(side).contains(player.getUniqueId()));
        }
        if (last) {
            finish(null, null);
            return;
        }
        List<List<UUID>> next = rounds.teams();
        game.broadcast(ChatColor.YELLOW + "Next round: " + (lone != null ? ChatColor.WHITE + game.nameOf(next.get(0).get(0))
                + ChatColor.YELLOW + " plays alone." : ChatColor.WHITE + names(next.get(0)) + ChatColor.YELLOW + " against "
                + ChatColor.WHITE + names(next.get(1)) + ChatColor.YELLOW + "."), null);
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
        game.broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + (lone == null ? "Rounds won:" : "Final points:"), null);
        List<UUID> top = rounds.top();
        for (int place = 0; place < top.size() && place < PLACES.length; place++) {
            UUID id = top.get(place);
            game.broadcast(lone == null ? pairsLine(place, game.nameOf(id), rounds.points(id))
                    : topLine(place, game.nameOf(id), lone.points(id), lone.winsAlone(id)), null);
        }
        List<UUID> among = new ArrayList<>(rounds.players());
        among.remove(leaver);
        if (leaver == null && rounds.draw(among)) {
            game.finish(-1, why);
            return;
        }
        List<UUID> winners = rounds.winners(among);
        List<UUID> losers = new ArrayList<>(rounds.players());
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

    /** "  1st - Alice - 4 points, 1 round won alone": a place of the top of a 1v2, from 0. */
    static String topLine(int place, String name, int points, int winsAlone) {
        return "  " + PLACES[place] + ChatColor.GRAY + " - " + ChatColor.WHITE + name + ChatColor.GRAY + " - " + ChatColor.WHITE
                + points + ChatColor.GRAY + " point" + (points == 1 ? "" : "s") + ", " + ChatColor.WHITE + winsAlone
                + ChatColor.GRAY + " round" + (winsAlone == 1 ? "" : "s") + " won alone";
    }

    /** "  1st - Alice - 2 rounds won": a place of the top of a Rotation 2v2, from 0. */
    static String pairsLine(int place, String name, int wins) {
        return "  " + PLACES[place] + ChatColor.GRAY + " - " + ChatColor.WHITE + name + ChatColor.GRAY + " - " + ChatColor.WHITE
                + wins + ChatColor.GRAY + " round" + (wins == 1 ? "" : "s") + " won";
    }

    /** "Alice 4, Bob 2, Carl 1": the points of each one, from the best. */
    String pointsLine() {
        StringBuilder line = new StringBuilder();
        for (UUID id : rounds.top()) {
            if (line.length() > 0) {
                line.append(ChatColor.GRAY).append(", ");
            }
            line.append(ChatColor.WHITE).append(game.nameOf(id)).append(' ').append(ChatColor.YELLOW).append(rounds.points(id));
        }
        return line.toString();
    }

    /** "Alice and Bob". */
    private String names(List<UUID> team) {
        List<String> names = new ArrayList<>();
        for (UUID id : team) {
            names.add(game.nameOf(id));
        }
        return String.join(" and ", names);
    }

    /** What the intro says of the rounds. */
    String rule() {
        if (lone == null) {
            return "The teams change each round, each of you plays with each: " + rounds.rounds() + " rounds, a round won +1"
                    + " each. The most rounds won win.";
        }
        LoneRotation.Settings settings = lone.settings();
        return "Each of you plays alone in turn, " + rounds.rounds() + " rounds: a round won alone +" + settings.pointsAlone
                + ", won together +" + settings.pointsDuo + " each. The most points win.";
    }

    /** The title of a round for this player: alone, or with whom. */
    void roundTitle(Player player) {
        UUID id = player.getUniqueId();
        List<List<UUID>> teams = rounds.teams();
        String subtitle;
        if (lone != null) {
            UUID alone = teams.get(0).get(0);
            subtitle = id.equals(alone) ? ChatColor.GOLD + "You play alone" : ChatColor.WHITE + game.nameOf(alone)
                    + ChatColor.GRAY + " plays alone: you are together";
        } else {
            List<UUID> mine = teams.get(teams.get(0).contains(id) ? 0 : 1);
            UUID partner = mine.get(0).equals(id) ? mine.get(mine.size() - 1) : mine.get(0);
            subtitle = ChatColor.GRAY + "With " + ChatColor.WHITE + game.nameOf(partner);
        }
        game.title(player, ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + rounds.round(), subtitle);
    }

    /** The lines of the sidebar: the round, the score of each side, the points of each player. */
    List<String> sidebar(UUID viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(Duel.cut(game.mode.name()));
        lines.add("");
        lines.add(ChatColor.WHITE + "Round " + ChatColor.GREEN + rounds.round() + "/" + rounds.rounds());
        if (lone != null) {
            lines.add(Duel.cut(Duel.CHAT[0] + "Alone: " + ChatColor.WHITE + game.points[0] + "/" + game.targetOf(0)
                    + ChatColor.GRAY + " " + game.nameOf(lone.alone())));
            lines.add(Duel.CHAT[1] + "Duo: " + ChatColor.WHITE + game.points[1] + "/" + game.targetOf(1));
        } else {
            for (int side = 0; side < 2; side++) {
                lines.add(Duel.CHAT[side] + Duel.TEAMS[side] + ": " + ChatColor.WHITE + game.points[side] + "/"
                        + game.targetOf(side) + (game.sideOf(viewer) == side ? ChatColor.GRAY + " (you)" : ""));
            }
        }
        lines.add(" ");
        lines.add(ChatColor.WHITE + (lone == null ? "Rounds won:" : "Points:"));
        for (UUID id : rounds.top()) {
            lines.add(Duel.cut(ChatColor.GRAY + " " + game.nameOf(id) + " " + ChatColor.YELLOW + rounds.points(id)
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
