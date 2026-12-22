package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * Top BedFight 1v2, « en tenaille » (Abel, 29/11: « des mods 2v2 a 3 »): three players on the
 * bridge of Top Bed Fight, one alone in its middle, the two others at its two ends, one at each:
 * the one alone is caught between them, as in a 2v2 when the teammate has just died. Rounds of
 * one life, as in Top Bed Fight: the one alone wins the round by killing both (or knocking them
 * off), the two others by killing them. Each player plays alone in turn ({@link LoneTurns}, the
 * rounds of rotation-1v2.manches-top-bed-fight), with the better stuff of the Bed Fight 1v2
 * (stuff-ameliore); a round won alone is worth more; the most points win the game. A party of two
 * with a stranger: the stranger plays alone each round. Main thread only.
 */
final class TopBedFightLoneGame extends TopBedFightGame {

    private final LoneTurns turns;
    /** Once the last round is over: nothing changes any more until the end. */
    private boolean over;

    TopBedFightLoneGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        this(plugin, host, instance, modeId, modeName, LoneTurns.draw(sides,
                (one, other) -> plugin.lobby().sameParty(one.getUniqueId(), other.getUniqueId()), ThreadLocalRandom.current()));
    }

    private TopBedFightLoneGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            LoneTurns.Draw<Player> draw) {
        super(plugin, host, instance, modeId, modeName, draw.sides);
        List<UUID> order = new ArrayList<>();
        for (Player player : draw.turns) {
            order.add(player.getUniqueId());
        }
        if (order.isEmpty() || teams.size() != 2) {
            throw new IllegalArgumentException("Top BedFight 1v2: three players, as one team of the lobby");
        }
        turns = new LoneTurns(this, order, plugin.settings().rotation().topBedFight());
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

    /**
     * The one alone in the middle of the bridge, between its two ends, facing the second; the two
     * others at the ends, the first at the first team's spawn, the second at the second's.
     */
    @Override
    Location spawnOf(Gamer gamer) {
        if (teams.get(0).points == null || teams.get(1).points == null || teams.get(0).points.spawn == null
                || teams.get(1).points.spawn == null) {
            return super.spawnOf(gamer);
        }
        MapPoint a = teams.get(0).points.spawn;
        MapPoint b = teams.get(1).points.spawn;
        if (gamer.team == turns.aloneTeam()) {
            double[] middle = middle(a.x(), a.y(), a.z(), b.x(), b.y(), b.z());
            return new Location(instance.world(), middle[0], middle[1], middle[2], a.yaw(), 0f);
        }
        int index = Math.max(0, gamer.team.members.indexOf(gamer.id));
        return (index % 2 == 0 ? a : b).in(instance.world());
    }

    /** The middle of the bridge (x, y, z): the centre of the block halfway between its two ends, at the higher one. */
    static double[] middle(double ax, double ay, double az, double bx, double by, double bz) {
        return new double[] {Math.floor((ax + bx) / 2) + 0.5, Math.max(ay, by), Math.floor((az + bz) / 2) + 0.5};
    }

    /** The one alone with the better stuff of the Bed Fight 1v2; the two others with the mode's kit. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        giveKit(this, player, gamer, gamer.team == turns.aloneTeam() ? settings.strongStuff() : null);
    }

    @Override
    int armourProtection(Gamer gamer) {
        return gamer.team == turns.aloneTeam() ? settings.strongStuff().protection : super.armourProtection(gamer);
    }

    /** Each one with the colour of their side of this round on their name. */
    @Override
    void place(Player player, Gamer gamer) {
        super.place(player, gamer);
        plugin.lobby().setGameNameTag(player, gamer.team.color.letter() + " " + gamer.team.color.chat());
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.YELLOW + "" + ChatColor.BOLD + modeName + ChatColor.YELLOW + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.YELLOW + ": one plays alone in the middle of the bridge, the two others"
                + " come from both ends. Rounds of one life: kill them or knock them off.");
        player.sendMessage(ChatColor.YELLOW + turns.rule());
        player.sendMessage(ChatColor.GRAY + "Better stuff: " + BedFightGame.stuffOf(settings.strongStuff()) + ". Nobody goes"
                + " behind the block at either end. /spawn takes you back to the lobby.");
    }

    /** The round's own result: who won it alone or together, the points. */
    @Override
    void announceRound(Team winner, int round) {
        if (winner == null) {
            broadcast(ChatColor.YELLOW + "Nobody is left: the round is played again.", Sound.NOTE_BASS);
        }
    }

    /** A round won: its points, then the next one alone and the next round, or the end. */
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

    /** The title of a round: who plays alone. */
    @Override
    void roundTitle(Player player, Gamer gamer, Team lastWinner, int countdown) {
        String alone = turns.nameOf(turns.rotation.alone());
        player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + turns.rotation.round(), gamer.team == turns.aloneTeam()
                ? ChatColor.GOLD + "You play alone, in the middle" : ChatColor.WHITE + alone + ChatColor.GRAY
                + " plays alone: you are together");
    }

    @Override
    void outOfGame(Player victim, Gamer gamer) {
        victim.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "YOU DIED!", ChatColor.GRAY + "You play the next round.");
    }

    /** A player gone ends the game at once, on the points (a 1v2 needs the three). */
    @Override
    void checkEnd() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        if (present().size() < gamers.size()) {
            over = true;
            broadcast(ChatColor.GRAY + "A player left: the game ends on the points.", null);
            turns.finish();
            return;
        }
        super.checkEnd();
    }

    /** After {@value #ROUNDS_MINUTES} minutes the game ends on the points. */
    @Override
    void everySecond() {
        if (over) {
            return;
        }
        int limit = ROUNDS_MINUTES * 60;
        if (seconds == limit - 60) {
            broadcast(ChatColor.YELLOW + "One minute left.", Sound.NOTE_STICKS);
        } else if (seconds >= limit) {
            broadcast(ChatColor.YELLOW + "Time is up: the game ends on the points.", Sound.NOTE_BASS);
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
