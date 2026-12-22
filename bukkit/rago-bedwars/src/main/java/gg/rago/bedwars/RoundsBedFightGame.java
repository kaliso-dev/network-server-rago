package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bed Fight in rounds, in the same copy of the map (Bed Fight Handicap, Eco Rounds): each round is a
 * short Bed Fight, won by the last team standing; its beds go at {@link #bedsGoneSeconds()} (sudden
 * death), and nobody wins it at {@link #roundEndSeconds()}. Then the map is made as it was (no block
 * placed, the beds and their defense back), everyone is put back on their spawn, the mode does what
 * it does between two rounds ({@link #betweenRounds}), and the next round starts after a countdown.
 * The mode says when a team has won the game ({@link #afterRound}); after {@link #maxRounds()} rounds,
 * the team with the most rounds won wins it (a draw when two have as many). A team with nobody left
 * in the game loses it at once. Main thread only.
 */
abstract class RoundsBedFightGame extends BedFightGame {

    /** The rounds each team has won. */
    final Map<Team, Integer> wins = new LinkedHashMap<>();
    /** The round being played, from 1. */
    int round = 1;
    /** Between the end of a round and the start of the next one. */
    boolean roundOver;
    /** Once the game is won: nothing changes any more until the end. */
    boolean over;
    private BukkitTask roundCountdown;

    RoundsBedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        this(plugin, host, instance, modeId, modeName, sides, plugin.catalog());
    }

    /** Rounds whose shop sells this catalog. */
    RoundsBedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, ShopCatalog catalog) {
        super(plugin, host, instance, modeId, modeName, sides, catalog);
        for (Team team : teams) {
            wins.put(team, 0);
        }
    }

    /** When the beds go in a round (sudden death), in seconds from its start. */
    abstract int bedsGoneSeconds();

    /** When a round ends with no winner, in seconds from its start. */
    abstract int roundEndSeconds();

    /** The most rounds a game plays: then the most rounds won win it. */
    abstract int maxRounds();

    /**
     * A round is over, won by this team (null: nobody), already counted in {@link #wins}: what the
     * mode makes of it. The team that wins the game with it, or null to play the next round.
     */
    abstract Team afterRound(Team winner);

    /**
     * Between two rounds, the map made again and everyone on their spawn, still: what the mode does
     * then (a choice, a shop), then {@code next}, once, to start the countdown of the round.
     */
    void betweenRounds(Runnable next) {
        next.run();
    }

    /** The map made again for a round, before the players are put back on it: a mode may change it. */
    void mapReady() {
    }

    /** The lines of the sidebar under the round: by default each team and its rounds won. */
    List<String> roundLines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        for (Team team : teams) {
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + ChatColor.GREEN
                    + wins.get(team) + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        return lines;
    }

    // --- The rounds -------------------------------------------------------------------------------

    /** The last death of a player ends their round, not their game: no final kill. */
    @Override
    boolean finalKillsCounted() {
        return false;
    }

    @Override
    void outOfGame(Player victim, Gamer gamer) {
        victim.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "YOU DIED!", ChatColor.GRAY + "Out until the next round.");
    }

    @Override
    void events() {
        if (over || roundOver) {
            return;
        }
        if (seconds == bedsGoneSeconds()) {
            for (Team team : teams) {
                if (team.bed) {
                    destroyBed(team);
                }
            }
            broadcast(ChatColor.RED + "" + ChatColor.BOLD + "Sudden death: the beds are gone!", Sound.ENDERDRAGON_GROWL);
            title(ChatColor.RED + "" + ChatColor.BOLD + "SUDDEN DEATH", ChatColor.WHITE + "Nobody respawns any more!");
        } else if (seconds >= roundEndSeconds()) {
            broadcast(ChatColor.YELLOW + "Time is up: nobody wins the round.", Sound.NOTE_BASS);
            roundOver(null);
        }
    }

    /**
     * A team with nobody left in the game loses it at once; else the last team standing wins the
     * round, not the game.
     */
    @Override
    void checkEnd() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        List<Team> here = new ArrayList<>();
        for (Team team : teams) {
            for (UUID member : team.members) {
                if (present(gamers.get(member))) {
                    here.add(team);
                    break;
                }
            }
        }
        if (here.size() < teams.size()) {
            over = true;
            broadcast(ChatColor.GRAY + "A team left the game.", null);
            end(here.size() == 1 ? here.get(0) : null);
            return;
        }
        if (phase != Phase.PLAYING || roundOver) {
            return;
        }
        List<Team> alive = new ArrayList<>();
        for (Team team : teams) {
            for (UUID member : team.members) {
                if (!gamers.get(member).eliminated) {
                    alive.add(team);
                    break;
                }
            }
        }
        if (alive.size() <= 1) {
            roundOver(alive.isEmpty() ? null : alive.get(0));
        }
    }

    /** The round is over: its winner told, then the next round a moment later, or the end of the game. */
    void roundOver(Team winner) {
        roundOver = true;
        // nobody fights or builds any more, but everyone moves as they like
        phase = Phase.WAITING;
        if (winner != null) {
            wins.merge(winner, 1, Integer::sum);
            broadcast(winner.color.coloured() + ChatColor.YELLOW + " wins round " + round + " " + ChatColor.WHITE
                    + score(), Sound.LEVEL_UP);
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            player.sendTitle(winner == null ? ChatColor.YELLOW + "" + ChatColor.BOLD + "NO WINNER"
                    : gamer.team == winner ? ChatColor.GREEN + "" + ChatColor.BOLD + "ROUND WON"
                    : ChatColor.RED + "" + ChatColor.BOLD + "ROUND LOST", ChatColor.WHITE + score());
        }
        Team champion = afterRound(winner);
        if (champion == null && round >= maxRounds()) {
            champion = leader(wins);
            broadcast(ChatColor.YELLOW + "That was the last round: " + (champion == null ? "nobody won more of them."
                    : champion.color.coloured() + ChatColor.YELLOW + " won the most."), null);
            if (champion == null) {
                over = true;
                later(BETWEEN_ROUNDS_TICKS, () -> end(null));
                sidebars();
                return;
            }
        }
        sidebars();
        if (champion != null) {
            over = true;
            Team won = champion;
            later(BETWEEN_ROUNDS_TICKS, () -> end(won));
            return;
        }
        later(BETWEEN_ROUNDS_TICKS, this::nextRound);
    }

    /** The score of the rounds, team after team: "2 - 1". */
    String score() {
        List<String> parts = new ArrayList<>();
        for (Team team : teams) {
            parts.add(team.color.chat() + "" + wins.get(team));
        }
        return String.join(ChatColor.GRAY + " - ", parts);
    }

    /** The team with the most rounds won, or null when another one has as many. */
    static <T> T leader(Map<T, Integer> wins) {
        T best = null;
        int most = -1;
        boolean tied = false;
        for (Map.Entry<T, Integer> entry : wins.entrySet()) {
            if (entry.getValue() > most) {
                best = entry.getKey();
                most = entry.getValue();
                tied = false;
            } else if (entry.getValue() == most) {
                tied = true;
            }
        }
        return tied ? null : best;
    }

    /**
     * The map as it was, everyone back on their spawn with their kit (those who left the game stay
     * out), still while the mode does what it does between two rounds, then a countdown and the round.
     */
    private void nextRound() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        round++;
        seconds = 0;
        instance.rollback();
        utilities.clear();
        removeUnusedBeds();
        for (Team team : teams) {
            team.bed = true;
        }
        setUp();
        mapReady();
        teamsBackIn();
        roundOver = false;
        phase = Phase.STARTING;
        for (Gamer gamer : gamers.values()) {
            cancel(gamer.respawn);
            gamer.respawn = null;
            gamer.respawning = false;
            gamer.lastDamager = null;
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            gamer.eliminated = false;
            place(player, gamer);
            if (teamNameTags()) {
                plugin.lobby().setGameNameTag(player, gamer.team.color.letter() + " " + gamer.team.color.chat());
            }
            player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + round, ChatColor.WHITE + score());
        }
        sidebars();
        boolean[] started = {false};
        betweenRounds(() -> {
            if (!started[0]) {
                started[0] = true;
                countdown();
            }
        });
    }

    /** The countdown of a round, then the fight. */
    private void countdown() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        cancel(roundCountdown);
        final int[] left = {ROUND_COUNTDOWN};
        roundCountdown = repeat(20L, 20L, () -> {
            if (phase == Phase.ENDED || over) {
                cancel(roundCountdown);
                return;
            }
            if (left[0] > 0) {
                broadcast(ChatColor.YELLOW + "Round " + round + " starts in " + ChatColor.RED + left[0]
                        + ChatColor.YELLOW + "...", Sound.NOTE_STICKS);
                title(ChatColor.RED + "" + ChatColor.BOLD + left[0], mapLine());
                left[0]--;
                return;
            }
            cancel(roundCountdown);
            roundCountdown = null;
            phase = Phase.PLAYING;
            title(ChatColor.GREEN + "" + ChatColor.BOLD + "FIGHT!", "");
            sidebars();
        });
    }

    // --- The sidebar ------------------------------------------------------------------------------

    /** The clock of the round, the teams, then the round and what the mode shows of it. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> all = super.lines(viewer);
        List<String> lines = new ArrayList<>();
        lines.add(phase == Phase.STARTING || phase == Phase.WAITING ? ChatColor.WHITE + "Round " + round
                : roundClock(seconds, bedsGoneSeconds(), roundEndSeconds()));
        lines.add("");
        lines.addAll(all.subList(2, Math.min(all.size(), 2 + teams.size())));
        lines.add(" ");
        lines.add(ChatColor.WHITE + "Round " + ChatColor.GREEN + round + ChatColor.GRAY + " (max " + maxRounds() + ")");
        lines.addAll(roundLines(viewer));
        return lines;
    }

    /** "Sudden Death in 1:20", then "Round End in 0:40". */
    static String roundClock(int seconds, int bedsGone, int end) {
        if (seconds < bedsGone) {
            return ChatColor.WHITE + "Sudden Death in " + ChatColor.GREEN + clock(bedsGone - seconds);
        }
        if (seconds < end) {
            return ChatColor.WHITE + "Round End in " + ChatColor.GREEN + clock(end - seconds);
        }
        return ChatColor.WHITE + "Round End";
    }
}
