package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bed Fight Handicap (Abel, 2/12: « vraiment bien, la thématique est bonne »), 1v1 or 2v2: Bed
 * Fight in rounds ({@link RoundsBedFightGame}) where each round won costs its winner a handicap
 * ({@link Handicap}: no pickaxe, half the wool, a thinner defense...), kept until the end; to win
 * the game, a team must win a round while it has handicap-bed-fight.handicaps-pour-gagner of them
 * (3: four rounds won at least). The winner of the round chooses which in a menu, or, in the Draft,
 * the loser chooses it for them (a game of minds); after handicap-bed-fight.secondes-choix seconds
 * one is drawn at random. A player much better than the other has to prove it with less and less.
 * Main thread only.
 */
final class HandicapBedFightGame extends RoundsBedFightGame {

    /** The wait before a new life with the handicap {@link Handicap#SLOW_RESPAWN}. */
    static final int SLOW_RESPAWN_SECONDS = 6;

    private final boolean draft;
    private final BedwarsSettings.HandicapRules handicapRules;
    /** The handicaps of each team, in the order taken. */
    final Map<Team, Set<Handicap>> handicaps = new LinkedHashMap<>();
    /** The team that won the last round and takes a handicap now; null when none is being chosen. */
    private Team pending;
    /** What comes once the handicap is chosen: the countdown of the round. */
    private Runnable afterChoice;
    private BukkitTask choiceClock;
    private int choiceLeft;

    HandicapBedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, boolean draft) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.draft = draft;
        this.handicapRules = plugin.settings().handicap();
        for (Team team : teams) {
            handicaps.put(team, EnumSet.noneOf(Handicap.class));
        }
    }

    @Override
    int bedsGoneSeconds() {
        return handicapRules.rounds.bedsGone;
    }

    @Override
    int roundEndSeconds() {
        return handicapRules.rounds.end;
    }

    @Override
    int maxRounds() {
        return handicapRules.rounds.max;
    }

    /** A round won with all the handicaps needed wins the game; any other costs its winner one. */
    @Override
    Team afterRound(Team winner) {
        if (winner == null) {
            return null;
        }
        Set<Handicap> taken = handicaps.get(winner);
        if (taken.size() >= handicapRules.toWin) {
            broadcast(winner.color.coloured() + ChatColor.GOLD + " won a round with " + taken.size()
                    + " handicaps: they win the game!", null);
            return winner;
        }
        if (!Handicap.left(taken).isEmpty()) {
            pending = winner;
        }
        return null;
    }

    /** The more rounds won, the more handicaps: the most handicaps lead (the same as the most rounds won). */
    @Override
    List<String> roundLines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        for (Team team : teams) {
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + ChatColor.YELLOW
                    + handicaps.get(team).size() + "/" + handicapRules.toWin + ChatColor.GRAY + " handicaps"
                    + (team == viewer.team ? " YOU" : ""));
        }
        return lines;
    }

    // --- The choice of the handicap ---------------------------------------------------------------

    /** The team that chooses: the winner, or in the Draft the other team. */
    private Team chooser() {
        if (!draft) {
            return pending;
        }
        for (Team team : teams) {
            if (team != pending) {
                return team;
            }
        }
        return pending;
    }

    @Override
    void betweenRounds(Runnable next) {
        if (pending == null) {
            next.run();
            return;
        }
        afterChoice = next;
        Team chooser = chooser();
        broadcast(draft ? chooser.color.coloured() + ChatColor.YELLOW + " chooses the handicap of "
                + pending.color.coloured() + ChatColor.YELLOW + "..."
                : pending.color.coloured() + ChatColor.YELLOW + " chooses its handicap...", Sound.NOTE_PLING);
        boolean anyone = false;
        for (UUID member : chooser.members) {
            Gamer gamer = gamers.get(member);
            Player player = Bukkit.getPlayer(member);
            if (player != null && present(gamer)) {
                anyone = true;
                openChoice(player);
                player.sendMessage(ChatColor.GRAY + "Closed it? Right click to open it again. In " + handicapRules.choiceSeconds
                        + " seconds, one is drawn at random.");
            }
        }
        if (!anyone) {
            choose(Handicap.draw(Handicap.left(handicaps.get(pending)), ThreadLocalRandom.current()), null);
            return;
        }
        choiceLeft = handicapRules.choiceSeconds;
        cancel(choiceClock);
        choiceClock = repeat(20L, 20L, () -> {
            if (pending == null || phase == Phase.ENDED || over) {
                cancel(choiceClock);
                return;
            }
            choiceLeft--;
            if (choiceLeft <= 0) {
                choose(Handicap.draw(Handicap.left(handicaps.get(pending)), ThreadLocalRandom.current()), null);
            } else if (choiceLeft <= 3) {
                broadcast(ChatColor.YELLOW + "A handicap is drawn at random in " + ChatColor.RED + choiceLeft
                        + ChatColor.YELLOW + "...", Sound.NOTE_STICKS);
            }
        });
    }

    /** The menu of the handicaps the winner may still take. */
    private void openChoice(Player player) {
        List<Handicap> left = Handicap.left(handicaps.get(pending));
        List<ItemStack> options = new ArrayList<>();
        for (Handicap handicap : left) {
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + handicap.description);
            lore.add("");
            lore.add(ChatColor.YELLOW + (draft ? "Click to give it to them" : "Click to take it"));
            options.add(ChoiceMenu.option(handicap.icon, (short) 0, ChatColor.RED + handicap.title, lore));
        }
        ChoiceMenu.open(player, draft ? "Their handicap" : "Your handicap", options, (who, index) -> {
            if (pending == null || index >= left.size() || !left.equals(Handicap.left(handicaps.get(pending)))) {
                who.closeInventory();
                return;
            }
            Gamer gamer = gamers.get(who.getUniqueId());
            if (gamer == null || gamer.team != chooser()) {
                who.closeInventory();
                return;
            }
            choose(left.get(index), gamer);
        });
    }

    /** A right click while the player's team chooses: the menu again. */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (pending == null || gamer == null || gamer.team != chooser()) {
            return false;
        }
        openChoice(player);
        return true;
    }

    /**
     * The handicap of the winner of the round, chosen by this player (null: drawn at random): taken
     * at once (their kit now, their defense), everyone told, then the countdown of the round.
     */
    private void choose(Handicap handicap, Gamer by) {
        Team team = pending;
        if (team == null) {
            return;
        }
        pending = null;
        cancel(choiceClock);
        choiceClock = null;
        if (handicap != null) {
            handicaps.get(team).add(handicap);
            broadcast(team.color.coloured() + ChatColor.YELLOW + " now plays with " + ChatColor.RED + handicap.title
                    + ChatColor.YELLOW + (by == null ? " (drawn at random)." : " (chosen by " + by.coloured()
                    + ChatColor.YELLOW + ")."), Sound.ANVIL_LAND);
            if (handicap == Handicap.THIN_DEFENSE) {
                thin(team);
            }
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            if (ChoiceMenu.isOpen(player)) {
                player.closeInventory();
            }
            if (gamer.team == team) {
                giveKit(player, gamer);
                player.sendMessage(ChatColor.RED + "Your handicaps: " + ChatColor.WHITE + names(handicaps.get(team)));
            }
        }
        sidebars();
        Runnable next = afterChoice;
        afterChoice = null;
        if (next != null) {
            next.run();
        }
    }

    /** "No pickaxe, Half the wool". */
    static String names(Set<Handicap> handicaps) {
        List<String> names = new ArrayList<>();
        for (Handicap handicap : handicaps) {
            names.add(handicap.title);
        }
        return names.isEmpty() ? "none" : String.join(", ", names);
    }

    // --- The handicaps in the game ----------------------------------------------------------------

    /** Each round, the defense of a team with a thin defense loses its outer layer again. */
    @Override
    void mapReady() {
        for (Team team : teams) {
            if (handicaps.get(team).contains(Handicap.THIN_DEFENSE)) {
                thin(team);
            }
        }
    }

    private void thin(Team team) {
        if (team.points != null && team.points.bed != null) {
            Defense.thin(instance, team.points.bed.blockIn(instance.world()));
        }
    }

    /** The kit of Bed Fight, then what the team's handicaps take from it. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        super.giveKit(player, gamer);
        Set<Handicap> taken = handicaps.get(gamer.team);
        if (taken == null || taken.isEmpty()) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.setContents(Handicap.kitWith(inventory.getContents(), taken));
        if (taken.contains(Handicap.NO_CHESTPLATE)) {
            inventory.setChestplate(null);
        }
        player.updateInventory();
    }

    @Override
    int respawnSeconds(Gamer gamer) {
        int usual = super.respawnSeconds(gamer);
        Set<Handicap> taken = handicaps.get(gamer.team);
        return taken != null && taken.contains(Handicap.SLOW_RESPAWN) ? Math.max(usual, SLOW_RESPAWN_SECONDS) : usual;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": Bed Fight in rounds, you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team.");
        player.sendMessage(ChatColor.YELLOW + "Each round you win gives you a handicap (no pickaxe, half the wool, a thin"
                + " defense...), " + (draft ? "chosen by the loser" : "your choice") + ". To win the game, win a round with "
                + handicapRules.toWin + " handicaps.");
        player.sendMessage(ChatColor.GRAY + "Sudden death at " + clock(bedsGoneSeconds()) + " in a round, no winner at "
                + clock(roundEndSeconds()) + "; " + maxRounds() + " rounds at most. /spawn takes you back to the lobby.");
    }
}
