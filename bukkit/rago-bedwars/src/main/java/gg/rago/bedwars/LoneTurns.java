package gg.rago.bedwars;

import gg.rago.game.LoneRotation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.BiPredicate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * The 1v2 in turn of a Bed Wars game (Abel, 29/11: « des mods 2v2 a 3 »): Bed Fight 1v2 and Top
 * BedFight 1v2. The lobby sends the three players as one side; the one alone plays in the first
 * team, the two others in the second, and each round the next one plays alone
 * ({@link LoneRotation}): the points of the rounds, then the most points win the game. The game
 * plays its rounds; this holds who is where, says the results, and ends the game. Main thread only.
 */
final class LoneTurns {

    /** The sides of a 1v2 split for its first round, and who plays alone in turn. */
    static final class Draw<T> {
        /** The sides for the game: the player alone first, the others together; a 1v1 or 2v2 as it was. */
        final List<List<T>> sides;
        /** Who plays alone, in turn (the first in the first round); empty when the game is no 1v2. */
        final List<T> turns;

        Draw(List<List<T>> sides, List<T> turns) {
            this.sides = sides;
            this.turns = turns;
        }
    }

    /**
     * The sides of a game, a 1v2 coming as one side of three (the lobby's one team): who may play
     * alone, those without a friend of their party in the game, all of them when each has one (a
     * party of 3: friends play together, as in Clutch Scenario, the owner's choice of 22/11), in an
     * order drawn at random; the first one alone in the first side, the others together.
     */
    static <T> Draw<T> draw(List<List<T>> sides, BiPredicate<T, T> sameParty, Random random) {
        if (sides.size() != 1 || sides.get(0).size() < 2) {
            return new Draw<>(sides, Collections.<T>emptyList());
        }
        List<T> players = sides.get(0);
        List<T> free = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            boolean friend = false;
            for (int j = 0; j < players.size() && !friend; j++) {
                friend = i != j && sameParty.test(players.get(i), players.get(j));
            }
            if (!friend) {
                free.add(players.get(i));
            }
        }
        if (free.isEmpty()) {
            free.addAll(players);
        }
        Collections.shuffle(free, random);
        return new Draw<>(ClutchScenarioGame.alone(sides, players.indexOf(free.get(0))), free);
    }

    private final BedwarsGame game;
    final LoneRotation<UUID> rotation;

    LoneTurns(BedwarsGame game, List<UUID> turns, LoneRotation.Settings settings) {
        this.game = game;
        this.rotation = new LoneRotation<>(new ArrayList<>(game.gamers.keySet()), turns, settings);
    }

    /** The player alone of this round in the first team, the others in the second. */
    void assignTeams() {
        BedwarsGame.Team alone = game.teams.get(0);
        BedwarsGame.Team duo = game.teams.get(1);
        alone.members.clear();
        duo.members.clear();
        for (UUID id : rotation.players()) {
            BedwarsGame.Gamer gamer = game.gamers.get(id);
            gamer.team = id.equals(rotation.alone()) ? alone : duo;
            gamer.team.members.add(id);
        }
    }

    /** The team of the player alone this round. */
    BedwarsGame.Team aloneTeam() {
        return game.teams.get(0);
    }

    /**
     * This round is over, won by this team (null: nobody, no point): the result for everyone.
     * Returns true if it was the last round.
     */
    boolean roundWon(BedwarsGame.Team winner) {
        UUID alone = rotation.alone();
        int round = rotation.round();
        Boolean byAlone = winner == null ? null : winner == aloneTeam();
        boolean last = rotation.won(byAlone);
        LoneRotation.Settings settings = rotation.settings();
        String head = ChatColor.YELLOW + "Round " + round + "/" + rotation.rounds() + ": ";
        if (byAlone == null) {
            game.broadcast(head + "nobody wins it, no point.", Sound.NOTE_BASS);
        } else if (byAlone) {
            game.broadcast(head + ChatColor.GREEN + nameOf(alone) + ChatColor.YELLOW + " wins alone! "
                    + ChatColor.GOLD + "+" + settings.pointsAlone, Sound.LEVEL_UP);
        } else {
            List<String> duo = new ArrayList<>();
            for (UUID id : game.teams.get(1).members) {
                duo.add(nameOf(id));
            }
            game.broadcast(head + ChatColor.GREEN + String.join(" and ", duo) + ChatColor.YELLOW + " win against "
                    + ChatColor.WHITE + nameOf(alone) + ChatColor.YELLOW + ". " + ChatColor.GOLD + "+" + settings.pointsDuo
                    + " each", Sound.LEVEL_UP);
        }
        game.broadcast(ChatColor.GRAY + "Points: " + points(), null);
        if (winner != null) {
            for (UUID id : winner.members) {
                Player player = Bukkit.getPlayer(id);
                if (player != null && game.host.gameOf(id) == game) {
                    BedwarsGame.ding(player);
                }
            }
        }
        if (!last) {
            game.broadcast(ChatColor.YELLOW + "Next round: " + ChatColor.WHITE + nameOf(rotation.alone()) + ChatColor.YELLOW
                    + " plays alone.", null);
        }
        return last;
    }

    /** "Alice 4, Bob 1, Carl 1". */
    String points() {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<UUID, Integer> score : rotation.scores().entrySet()) {
            parts.add(ChatColor.WHITE + nameOf(score.getKey()) + " " + ChatColor.GOLD + score.getValue());
        }
        return String.join(ChatColor.GRAY + ", ", parts);
    }

    /**
     * The end of the game: the top 3, then the winners (the most points among those still in the
     * game) in the first team and everyone else in the second, and the game's end; a draw when
     * those still in it are level.
     */
    void finish() {
        if (game.phase == BedwarsGame.Phase.ENDED) {
            return;
        }
        List<UUID> here = new ArrayList<>();
        for (BedwarsGame.Gamer gamer : game.present()) {
            here.add(gamer.id);
        }
        game.broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "Top " + Math.min(RedRoverTopBridgeGame.TOP,
                rotation.players().size()), null);
        List<UUID> top = rotation.top();
        for (int i = 0; i < top.size() && i < RedRoverTopBridgeGame.TOP; i++) {
            game.broadcast(topLine(i, nameOf(top.get(i)), rotation.points(top.get(i)), rotation.winsAlone(top.get(i))), null);
        }
        if (here.isEmpty() || rotation.draw(here)) {
            game.end(null);
            return;
        }
        List<UUID> winners = rotation.winners(here);
        BedwarsGame.Team won = game.teams.get(0);
        BedwarsGame.Team lost = game.teams.get(1);
        won.members.clear();
        lost.members.clear();
        for (UUID id : rotation.players()) {
            BedwarsGame.Gamer gamer = game.gamers.get(id);
            gamer.team = winners.contains(id) ? won : lost;
            gamer.team.members.add(id);
        }
        game.end(won);
    }

    private static final String[] PLACES = {
        ChatColor.YELLOW + "" + ChatColor.BOLD + "1st",
        ChatColor.GOLD + "" + ChatColor.BOLD + "2nd",
        ChatColor.RED + "" + ChatColor.BOLD + "3rd",
    };

    /** "  1st - Alice - 4 points, 1 round won alone": a place of the top, from 0. */
    static String topLine(int place, String name, int points, int winsAlone) {
        return "  " + PLACES[place] + ChatColor.GRAY + " - " + ChatColor.WHITE + name + ChatColor.GRAY + " - " + ChatColor.WHITE
                + points + ChatColor.GRAY + " point" + (points == 1 ? "" : "s") + ", " + ChatColor.WHITE + winsAlone
                + ChatColor.GRAY + " round" + (winsAlone == 1 ? "" : "s") + " won alone";
    }

    /** What the welcome says of the rounds: who plays alone, how a round counts. */
    String rule() {
        LoneRotation.Settings settings = rotation.settings();
        String turns = rotation.rotates() ? "each of you plays alone in turn, with the better stuff"
                : nameOf(rotation.alone()) + " plays alone each round, with the better stuff";
        return rotation.rounds() + " round" + (rotation.rounds() == 1 ? "" : "s") + ": " + turns + ". A round won alone is worth "
                + settings.pointsAlone + " point" + (settings.pointsAlone == 1 ? "" : "s") + ", won together "
                + settings.pointsDuo + " each. The most points win.";
    }

    /** The sidebar lines of the rounds: the round and who is alone, then each player's points. */
    List<String> lines(BedwarsGame.Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(cut(ChatColor.WHITE + "Round " + ChatColor.GREEN + rotation.round() + "/" + rotation.rounds()
                + ChatColor.GRAY + " - alone: " + ChatColor.WHITE + nameOf(rotation.alone())));
        for (Map.Entry<UUID, Integer> score : rotation.scores().entrySet()) {
            UUID id = score.getKey();
            ChatColor colour = id.equals(viewer.id) ? ChatColor.GREEN : ChatColor.WHITE;
            lines.add(cut(colour + nameOf(id) + ChatColor.GRAY + ": " + ChatColor.GOLD + score.getValue()));
        }
        return lines;
    }

    String nameOf(UUID id) {
        BedwarsGame.Gamer gamer = game.gamers.get(id);
        return gamer == null ? "?" : gamer.name;
    }

    /** A sidebar line is 40 characters at most. */
    private static String cut(String line) {
        return line.length() <= 40 ? line : line.substring(0, 40);
    }
}
