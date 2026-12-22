package gg.rago.bedwars;

import gg.rago.game.PairRotation;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * The rounds of a Rotation 2v2 (Abel, 29/11: « des mods 2v2 a 3 », a party of three with
 * RagoBot): four players, the teams change at each round so that each plays with each of the
 * three others in turn ({@link PairRotation}); a round won is a point for each of its two winners,
 * the most rounds won win the game. The game plays its rounds; this holds who is with whom, says
 * the results, and ends the game. Main thread only.
 */
final class PairTurns {

    private static final String[] PLACES = {
        ChatColor.YELLOW + "" + ChatColor.BOLD + "1st",
        ChatColor.GOLD + "" + ChatColor.BOLD + "2nd",
        ChatColor.RED + "" + ChatColor.BOLD + "3rd",
    };

    private final BedwarsGame game;
    final PairRotation<UUID> rotation;

    /** The players in their order: the first with the second, then the third, then the fourth. */
    PairTurns(BedwarsGame game, List<UUID> players, int rounds) {
        this.game = game;
        this.rotation = new PairRotation<>(players, rounds);
    }

    /** The two of each team of this round in the game's two teams; the lobby learns them (RagoBot fights the others). */
    void assignTeams() {
        List<List<UUID>> pairs = rotation.teams();
        for (int t = 0; t < 2; t++) {
            BedwarsGame.Team team = game.teams.get(t);
            team.members.clear();
            for (UUID id : pairs.get(t)) {
                BedwarsGame.Gamer gamer = game.gamers.get(id);
                gamer.team = team;
                team.members.add(id);
            }
        }
        game.plugin.lobby().teamsChanged(pairs);
    }

    /** This round is over, won by this team (null: nobody, no point). Returns true if it was the last round. */
    boolean roundWon(BedwarsGame.Team winner) {
        int round = rotation.round();
        int index = winner == null ? -1 : game.teams.indexOf(winner);
        List<UUID> won = index < 0 ? new ArrayList<>() : rotation.teams().get(index);
        boolean last = rotation.wonBy(index < 0 ? null : index);
        String head = ChatColor.YELLOW + "Round " + round + "/" + rotation.rounds() + ": ";
        game.broadcast(index < 0 ? head + "nobody wins it." : head + ChatColor.GREEN + names(won) + ChatColor.YELLOW + " win! "
                + ChatColor.GOLD + "+1 each", index < 0 ? Sound.NOTE_BASS : Sound.LEVEL_UP);
        game.broadcast(ChatColor.GRAY + "Rounds won: " + wins(), null);
        for (UUID id : won) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && game.host.gameOf(id) == game) {
                BedwarsGame.ding(player);
            }
        }
        if (!last) {
            List<List<UUID>> next = rotation.teams();
            game.broadcast(ChatColor.YELLOW + "Next round: " + ChatColor.WHITE + names(next.get(0)) + ChatColor.YELLOW
                    + " against " + ChatColor.WHITE + names(next.get(1)) + ChatColor.YELLOW + ".", null);
        }
        return last;
    }

    /** "Alice 2, Bob 1, RagoBot 1, Carl 0": the rounds won of each one, from the best. */
    String wins() {
        List<String> parts = new ArrayList<>();
        for (UUID id : rotation.top()) {
            parts.add(ChatColor.WHITE + nameOf(id) + " " + ChatColor.GOLD + rotation.points(id));
        }
        return String.join(ChatColor.GRAY + ", ", parts);
    }

    /**
     * The end of the game: the top 3, then the winners (the most rounds won among those still in
     * the game) in the first team and everyone else in the second, and the game's end; a draw when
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
        game.broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "Top " + PLACES.length, null);
        List<UUID> top = rotation.top();
        for (int i = 0; i < top.size() && i < PLACES.length; i++) {
            game.broadcast(topLine(i, nameOf(top.get(i)), rotation.points(top.get(i))), null);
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

    /** "  1st - Alice - 2 rounds won": a place of the top, from 0. */
    static String topLine(int place, String name, int wins) {
        return "  " + PLACES[place] + ChatColor.GRAY + " - " + ChatColor.WHITE + name + ChatColor.GRAY + " - " + ChatColor.WHITE
                + wins + ChatColor.GRAY + " round" + (wins == 1 ? "" : "s") + " won";
    }

    /** What the welcome says of the rounds. */
    String rule() {
        return rotation.rounds() + " round" + (rotation.rounds() == 1 ? "" : "s") + ", the teams change each round: each of you"
                + " plays with each. A round won +1 each; the most rounds won win.";
    }

    /** Who plays with this player this round. */
    UUID partnerOf(UUID player) {
        for (List<UUID> team : rotation.teams()) {
            if (team.contains(player)) {
                return team.get(0).equals(player) ? team.get(team.size() - 1) : team.get(0);
            }
        }
        return null;
    }

    /** The sidebar lines of the rounds: the round, then each player's rounds won. */
    List<String> lines(BedwarsGame.Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.WHITE + "Round " + ChatColor.GREEN + rotation.round() + "/" + rotation.rounds());
        UUID partner = partnerOf(viewer.id);
        if (partner != null) {
            lines.add(cut(ChatColor.WHITE + "With: " + ChatColor.GREEN + nameOf(partner)));
        }
        lines.add(" ");
        lines.add(ChatColor.WHITE + "Rounds won:");
        for (UUID id : rotation.top()) {
            ChatColor colour = id.equals(viewer.id) ? ChatColor.GREEN : ChatColor.WHITE;
            lines.add(cut(colour + nameOf(id) + ChatColor.GRAY + ": " + ChatColor.GOLD + rotation.points(id)));
        }
        return lines;
    }

    /** "Alice and Bob". */
    private String names(List<UUID> team) {
        List<String> names = new ArrayList<>();
        for (UUID id : team) {
            names.add(nameOf(id));
        }
        return String.join(" and ", names);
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
