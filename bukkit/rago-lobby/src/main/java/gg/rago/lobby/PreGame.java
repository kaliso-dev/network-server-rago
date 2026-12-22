package gg.rago.lobby;

import gg.rago.game.MatchProposal;
import gg.rago.game.QueueEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * A ranked match found, before its game starts ({@link PreGameSettings}, classe: of config.yml), as
 * on the Ranked Bedwars servers. Its players vote for the map among a few of the mode's, drawn at
 * random: the most voted one wins, a draw between the tied ones. In a game of two teams of players
 * alone, the two best rated are the captains and pick their team mates in turn: the captain with
 * the lower ELO first, then two by two (1-2-2-1-1...), so that the teams stay even. A captain who
 * does not pick in time gets the best rated player left; the last one completes their team by
 * themselves. The vote ends with the draft, once its seconds are over or every player voted. Main
 * thread; no Bukkit, for its tests.
 */
final class PreGame {

    private final MatchProposal match;
    private final List<String> maps;
    private final Map<UUID, String> votes = new HashMap<>();
    private final long voteEnd;
    private final long pickMillis;
    /** The two teams of the draft, each from its captain; null without a draft. */
    private final List<List<QueueEntry>> drafted;
    /** The players the captains have yet to pick, the best rated first. */
    private final List<QueueEntry> left = new ArrayList<>();
    private int picks;
    private long pickEnd;
    private boolean decided;
    private String chosen;

    /**
     * maps: those of the vote, fewer than two for none; draft: the captains pick the teams, when
     * the match allows it ({@link #canDraft}).
     */
    PreGame(MatchProposal match, List<String> maps, boolean draft, long now, long voteMillis, long pickMillis) {
        this.match = match;
        this.maps = maps.size() < 2 ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<>(maps));
        this.voteEnd = now + voteMillis;
        this.pickMillis = pickMillis;
        this.pickEnd = now + pickMillis;
        if (draft && canDraft(match)) {
            List<QueueEntry> best = byRating(match.entries());
            drafted = new ArrayList<>();
            // the captain with the lower ELO picks first: their team is the first one
            drafted.add(new ArrayList<>(Collections.singletonList(best.get(1))));
            drafted.add(new ArrayList<>(Collections.singletonList(best.get(0))));
            left.addAll(best.subList(2, best.size()));
            lastOne();
        } else {
            drafted = null;
        }
    }

    /** A draft needs two teams of two players or more, each player alone in the queue (no party). */
    static boolean canDraft(MatchProposal match) {
        if (match.mode().teams() != 2 || match.mode().playersPerTeam() < 2) {
            return false;
        }
        for (QueueEntry entry : match.entries()) {
            if (entry.party() != null) {
                return false;
            }
        }
        return true;
    }

    /** The best rated first; between equals, the first in the queue. */
    private static List<QueueEntry> byRating(List<QueueEntry> entries) {
        List<QueueEntry> sorted = new ArrayList<>(entries);
        Collections.sort(sorted, (a, b) -> a.rating() != b.rating() ? Integer.compare(b.rating(), a.rating())
                : Long.compare(a.joinedAtMillis(), b.joinedAtMillis()));
        return sorted;
    }

    /** The team (0 or 1) whose captain makes the pick after these many: 1-2-2-1-1-2-2... */
    static int turn(int picks) {
        return ((picks + 1) / 2) % 2;
    }

    MatchProposal match() {
        return match;
    }

    /** The maps of the vote, empty without one. */
    List<String> maps() {
        return maps;
    }

    boolean voting() {
        return !maps.isEmpty();
    }

    boolean drafting() {
        return drafted != null;
    }

    // --- The vote -------------------------------------------------------------------------------

    /** The player votes for one of the maps (any case): false if it is not one, or the vote is over. */
    boolean vote(UUID player, String map) {
        if (decided || maps.isEmpty() || !match.players().contains(player)) {
            return false;
        }
        for (String one : maps) {
            if (one.equalsIgnoreCase(map)) {
                votes.put(player, one);
                return true;
            }
        }
        return false;
    }

    int votesFor(String map) {
        int count = 0;
        for (String vote : votes.values()) {
            if (vote.equals(map)) {
                count++;
            }
        }
        return count;
    }

    /** The map this player voted for, or null. */
    String voteOf(UUID player) {
        return votes.get(player);
    }

    int voteSecondsLeft(long now) {
        return seconds(voteEnd - now);
    }

    // --- The draft ------------------------------------------------------------------------------

    /** The two teams: those of the draft so far, each from its captain, or those of the match. */
    List<List<QueueEntry>> teams() {
        return drafted != null ? Collections.unmodifiableList(drafted) : match.teams();
    }

    /** The players left to pick, the best rated first. */
    List<QueueEntry> left() {
        return Collections.unmodifiableList(left);
    }

    /** The captain who picks now, or null: the draft is over, or there is none. */
    QueueEntry picker() {
        if (drafted == null || left.isEmpty()) {
            return null;
        }
        return drafted.get(turn(picks)).get(0);
    }

    /** The captain of this player's team in the draft (the player themselves for a captain), or null. */
    QueueEntry captainOf(UUID player) {
        if (drafted == null) {
            return null;
        }
        for (List<QueueEntry> team : drafted) {
            for (QueueEntry entry : team) {
                if (entry.player().equals(player)) {
                    return team.get(0);
                }
            }
        }
        return null;
    }

    int pickSecondsLeft(long now) {
        return seconds(pickEnd - now);
    }

    /** The captain picks this player: false if it is not their turn, or the player is not left to pick. */
    boolean pick(UUID captain, UUID player, long now) {
        QueueEntry picker = picker();
        if (decided || picker == null || !picker.player().equals(captain)) {
            return false;
        }
        for (QueueEntry entry : left) {
            if (entry.player().equals(player)) {
                take(entry, now);
                return true;
            }
        }
        return false;
    }

    /** A captain out of time gets the best rated player left: that player, or null. */
    QueueEntry tick(long now) {
        if (decided || picker() == null || now < pickEnd) {
            return null;
        }
        QueueEntry best = left.get(0);
        take(best, now);
        return best;
    }

    private void take(QueueEntry entry, long now) {
        left.remove(entry);
        drafted.get(turn(picks)).add(entry);
        picks++;
        pickEnd = now + pickMillis;
        lastOne();
    }

    /** The last player left completes the team short of one. */
    private void lastOne() {
        if (left.size() == 1) {
            List<QueueEntry> shorter = drafted.get(0).size() <= drafted.get(1).size() ? drafted.get(0) : drafted.get(1);
            shorter.add(left.remove(0));
            picks++;
        }
    }

    // --- The end --------------------------------------------------------------------------------

    /** Over: the draft done, and the seconds of the vote over or every player voted. */
    boolean over(long now) {
        if (drafted != null && !left.isEmpty()) {
            return false;
        }
        return maps.isEmpty() || now >= voteEnd || votes.size() >= match.players().size();
    }

    /** Ends the vote: the most voted map, a draw between the tied ones; null without a vote. */
    String decide(Random random) {
        if (!decided) {
            decided = true;
            if (!maps.isEmpty()) {
                int most = -1;
                List<String> best = new ArrayList<>();
                for (String map : maps) {
                    int count = votesFor(map);
                    if (count > most) {
                        most = count;
                        best.clear();
                    }
                    if (count == most) {
                        best.add(map);
                    }
                }
                chosen = best.get(random.nextInt(best.size()));
            }
        }
        return chosen;
    }

    /** The map chosen by the vote, or null (no vote, or not decided yet). */
    String chosen() {
        return chosen;
    }

    /** The match to start, once {@link #decide decided}: the teams of the draft, every player on the map chosen. */
    MatchProposal result() {
        if (!decided || drafted != null && !left.isEmpty()) {
            throw new IllegalStateException("the vote or the draft is not over");
        }
        List<List<QueueEntry>> teams = new ArrayList<>();
        for (List<QueueEntry> team : teams()) {
            List<QueueEntry> on = new ArrayList<>();
            for (QueueEntry entry : team) {
                on.add(chosen == null ? entry
                        : new QueueEntry(entry.player(), entry.rating(), entry.joinedAtMillis(), chosen, entry.party()));
            }
            teams.add(on);
        }
        return new MatchProposal(match.mode(), teams);
    }

    private static int seconds(long millis) {
        return millis <= 0 ? 0 : (int) ((millis + 999) / 1000);
    }
}
