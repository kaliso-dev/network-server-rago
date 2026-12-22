package gg.rago.lobby;

import gg.rago.game.QueueEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The menu of a ranked match before its game ({@link PreGame}), one per player, drawn again at each
 * vote, each pick and each second. The maps to vote for fill a row at the bottom; in a draft, the
 * two teams stand on the sides, each under its captain, and the players left to pick in the middle,
 * where the captain whose turn it is clicks them. The clock at the top counts the seconds. Main
 * thread.
 */
final class PreGameMenu {

    static final String VOTE_TITLE = "Vote for the map";
    static final String DRAFT_TITLE = "Draft and map vote";
    /** The clock: whose turn it is, the seconds left. */
    static final int CLOCK = 4;
    /** The slots of the two teams, their captain first, under their label. */
    static final int[][] TEAMS = {{10, 19, 28, 37}, {16, 25, 34, 43}};
    static final int[] TEAM_LABELS = {1, 7};
    /** The slots of the players left to pick: six at most (a 4v4 less its captains). */
    static final int[] LEFT = {12, 13, 14, 21, 22, 23};

    /** What the clicks do. */
    interface Choices {
        void vote(Player player, String map);

        void pick(Player player, UUID picked);
    }

    private PreGameMenu() {
    }

    /** A new menu for this match: a draft takes six rows, a vote alone three. */
    static ClickMenu create(PreGame game) {
        return game.drafting() ? new ClickMenu(6, DRAFT_TITLE) : new ClickMenu(3, VOTE_TITLE);
    }

    /** The slots of n items centred in this row. */
    static int[] row(int row, int n) {
        int[] slots = new int[n];
        int first = row * 9 + (9 - n) / 2;
        for (int i = 0; i < n; i++) {
            slots[i] = first + i;
        }
        return slots;
    }

    /** Draws the menu as {@code viewer} sees it now; names: the name each player shows. */
    static void draw(ClickMenu menu, PreGame game, UUID viewer, long now, Function<UUID, String> names, Choices choices) {
        menu.clear();
        menu.set(CLOCK, clock(game, now, names), null);
        if (game.drafting()) {
            drawDraft(menu, game, viewer, names, choices);
        }
        List<String> maps = game.maps();
        int[] slots = row(game.drafting() ? 5 : 1, maps.size());
        String mine = game.voteOf(viewer);
        for (int i = 0; i < maps.size(); i++) {
            final String map = maps.get(i);
            int votes = game.votesFor(map);
            boolean chosen = map.equals(mine);
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "" + votes + (votes == 1 ? " vote" : " votes"));
            lore.add("");
            lore.add(chosen ? ChatColor.GREEN + "Your vote" : ChatColor.YELLOW + "Click to vote");
            ItemStack item = ClickMenu.item(Material.EMPTY_MAP, 0, (chosen ? ChatColor.GREEN : ChatColor.WHITE) + map, lore);
            item.setAmount(Math.max(1, Math.min(64, votes)));
            menu.set(slots[i], chosen ? ClickMenu.glow(item) : item, (player, right) -> choices.vote(player, map));
        }
    }

    private static void drawDraft(ClickMenu menu, PreGame game, UUID viewer, Function<UUID, String> names, Choices choices) {
        QueueEntry picker = game.picker();
        for (int t = 0; t < 2; t++) {
            List<QueueEntry> team = game.teams().get(t);
            String captain = names.apply(team.get(0).player());
            boolean turn = picker != null && picker.player().equals(team.get(0).player());
            List<String> lore = new ArrayList<>();
            lore.add("Captain: " + ChatColor.WHITE + captain);
            lore.add(turn ? ChatColor.YELLOW + "Picks now" : "");
            menu.set(TEAM_LABELS[t], ClickMenu.item(Material.NAME_TAG, 0, (turn ? ChatColor.YELLOW : ChatColor.WHITE)
                    + "Team " + (t + 1), lore), null);
            for (int i = 0; i < team.size() && i < TEAMS[t].length; i++) {
                QueueEntry entry = team.get(i);
                List<String> about = new ArrayList<>();
                about.add("ELO " + ChatColor.WHITE + entry.rating());
                if (i == 0) {
                    about.add(ChatColor.GOLD + "Captain");
                }
                menu.set(TEAMS[t][i], ClickMenu.head(names.apply(entry.player()), (entry.player().equals(viewer)
                        ? ChatColor.GREEN : ChatColor.WHITE) + names.apply(entry.player()), about), null);
            }
        }
        boolean picks = picker != null && picker.player().equals(viewer);
        List<QueueEntry> left = game.left();
        for (int i = 0; i < left.size() && i < LEFT.length; i++) {
            final QueueEntry entry = left.get(i);
            List<String> about = new ArrayList<>();
            about.add("ELO " + ChatColor.WHITE + entry.rating());
            about.add("");
            about.add(picks ? ChatColor.YELLOW + "Click to pick" : "Picked by the captains");
            menu.set(LEFT[i], ClickMenu.head(names.apply(entry.player()), (entry.player().equals(viewer)
                    ? ChatColor.GREEN : ChatColor.WHITE) + names.apply(entry.player()), about),
                    (player, right) -> choices.pick(player, entry.player()));
        }
    }

    /** The clock: the pick of the draft, else the vote, with its seconds as the number of the item. */
    private static ItemStack clock(PreGame game, long now, Function<UUID, String> names) {
        QueueEntry picker = game.picker();
        List<String> lore = new ArrayList<>();
        String name;
        int seconds;
        if (picker != null) {
            seconds = game.pickSecondsLeft(now);
            name = ChatColor.YELLOW + names.apply(picker.player()) + " picks: " + seconds + " s";
            lore.add("Out of time: the best rated");
            lore.add("player left joins their team.");
            if (game.voting()) {
                lore.add("");
                lore.add("The map vote ends with the draft.");
            }
        } else {
            seconds = game.voteSecondsLeft(now);
            name = ChatColor.YELLOW + "Map vote: " + seconds + " s";
            lore.add("The most voted map is played;");
            lore.add("a draw between the tied ones.");
        }
        ItemStack clock = ClickMenu.item(Material.WATCH, 0, name, lore);
        clock.setAmount(Math.max(1, Math.min(64, seconds)));
        return clock;
    }
}
