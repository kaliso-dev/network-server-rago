package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * Top Bridge Rotation 2v2 (Abel, 29/11: « des mods 2v2 a 3 »): a party of three with RagoBot (or
 * four players) on the top bridge of Top Bridge 2v2, the teams changing at each round so that each
 * plays with each of the three others in turn ({@link PairTurns}, rotation-2v2.manches-top-bridge
 * rounds of one life). A round won is a point for each of its two winners; the most rounds won win
 * the game. Main thread only.
 */
final class TopBridgeRotationGame extends TopBridgeGame {

    private final PairTurns turns;
    /** Once the last round is over: nothing changes any more until the end. */
    private boolean over;

    TopBridgeRotationGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, int rounds) {
        super(plugin, host, instance, modeId, modeName, firstRound(sides), false);
        List<UUID> order = new ArrayList<>();
        for (List<Player> side : firstRound(sides)) {
            for (Player player : side) {
                order.add(player.getUniqueId());
            }
        }
        turns = new PairTurns(this, order, rounds);
        plugin.lobby().teamsChanged(turns.rotation.teams());
    }

    /**
     * The teams of the first round: the four players in the lobby's order, the first two against
     * the last two ({@link gg.rago.game.PairRotation#teams()} in its first round).
     */
    static <T> List<List<T>> firstRound(List<List<T>> sides) {
        List<T> all = new ArrayList<>();
        for (List<T> side : sides) {
            all.addAll(side);
        }
        if (all.size() != gg.rago.game.PairRotation.PLAYERS) {
            throw new IllegalArgumentException("Top Bridge Rotation 2v2: four players");
        }
        return Arrays.asList(new ArrayList<>(all.subList(0, 2)), new ArrayList<>(all.subList(2, 4)));
    }

    /** Each round won is the round: the rounds and the points are the rotation's. */
    @Override
    int pointsToWin() {
        return 1;
    }

    /** Everyone in the game hears everyone: the teams change at each round. */
    @Override
    boolean chatTeams() {
        return false;
    }

    /** A short countdown before each round: the teams have changed. */
    @Override
    int roundCountdown() {
        return TopBedFightGame.ROUND_COUNTDOWN;
    }

    /** Each one with the colour of their team of this round on their name. */
    @Override
    void place(Player player, Gamer gamer) {
        super.place(player, gamer);
        plugin.lobby().setGameNameTag(player, gamer.team.color.letter() + " " + gamer.team.color.chat());
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.YELLOW + "" + ChatColor.BOLD + modeName + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.YELLOW + ": rounds of one life on the top bridge, with "
                + ChatColor.WHITE + turns.nameOf(turns.partnerOf(gamer.id)) + ChatColor.YELLOW + " first.");
        player.sendMessage(ChatColor.YELLOW + turns.rule());
        player.sendMessage(ChatColor.GRAY + "Your kit is the mode's kit of the lobby's kit editor. /spawn takes you back to "
                + "the lobby.");
    }

    /** The round's own result is the rotation's: only a round nobody won is told here. */
    @Override
    void announceRound(Team winner, int round) {
        if (winner == null) {
            broadcast(ChatColor.YELLOW + "Nobody is left: the round is played again.", Sound.NOTE_BASS);
        }
    }

    /** A round won: its points, then the next teams and the next round, or the end. */
    @Override
    void reachedTarget(Team winner) {
        if (over || phase == Phase.ENDED) {
            return;
        }
        boolean last = turns.roundWon(winner);
        if (last) {
            over = true;
            later(BETWEEN_TICKS, turns::finish);
            sidebars();
            return;
        }
        turns.assignTeams();
        resetPoints();
        later(NEXT_ROUND_TICKS, () -> nextRound(null));
    }

    /** The title of a round: with whom. */
    @Override
    void roundTitle(Player player, Gamer gamer, Team lastWinner, int countdown) {
        player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + turns.rotation.round(), ChatColor.GRAY + "With "
                + ChatColor.WHITE + turns.nameOf(turns.partnerOf(gamer.id)));
    }

    /** A player gone ends the game at once, on the rounds won (a 2v2 needs the four). */
    @Override
    void checkEnd() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        if (present().size() < gamers.size()) {
            over = true;
            broadcast(ChatColor.GRAY + "A player left: the game ends on the rounds won.", null);
            turns.finish();
            return;
        }
        super.checkEnd();
    }

    /** After {@value #ROUNDS_MINUTES} minutes the game ends on the rounds won. */
    @Override
    void everySecond() {
        if (over) {
            return;
        }
        int limit = ROUNDS_MINUTES * 60;
        if (seconds == limit - 60) {
            broadcast(ChatColor.YELLOW + "One minute left.", Sound.NOTE_STICKS);
        } else if (seconds >= limit) {
            broadcast(ChatColor.YELLOW + "Time is up: the game ends on the rounds won.", Sound.NOTE_BASS);
            over = true;
            turns.finish();
        }
    }

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>(turns.lines(viewer));
        lines.add("");
        lines.add(ChatColor.WHITE + "Map: " + ChatColor.GREEN + mapName(instance.map().world()));
        return lines;
    }
}
