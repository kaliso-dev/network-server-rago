package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Hall of Fame (/halloffame, and from the leaderboards): the ten best of each ranked ELO (each
 * ranked mode, those sharing an ELO once), season by season, kept for ever. A player's place is the
 * best ELO they reached in the season, the one that gives its reward, so the order stays the same
 * when the season ends. The season now is live; a season that ended reads the best ELO of each mode
 * that the players' files kept when it ended (profil.saisons.N.modes), so the seasons that ended
 * before the Hall of Fame are not in it (choices of Claude, 5/12). Main thread only.
 */
final class HallOfFame {

    static final String TITLE = "Hall of Fame";
    static final int ROWS = 6;
    /** What the Hall of Fame is, and the season shown. */
    static final int HEADER_SLOT = 4;
    /** The places of each ELO. */
    static final int PLACES = 10;
    /** The ELO side by side in each row, at most, from the second row (two rows at most). */
    static final int PER_ROW = 7;
    /** The row of the seasons to choose from: the one now, then those that ended, the last first. */
    static final int SEASONS_ROW = 3;
    /** Go back, in the bottom row, a free row above. */
    static final int BACK_SLOT = 49;

    private final StatsService stats;
    private final Supplier<LobbySettings> settings;
    private final Supplier<Season> season;

    HallOfFame(StatsService stats, Supplier<LobbySettings> settings, Supplier<Season> season) {
        this.stats = stats;
        this.settings = settings;
        this.season = season;
    }

    /** A ranked ELO: its name, the icon of its first mode, and the modes that share it. */
    static final class Ladder {
        final String name;
        final Material icon;
        final short data;
        final List<String> modes;

        Ladder(String name, Material icon, short data, List<String> modes) {
            this.name = name;
            this.icon = icon;
            this.data = data;
            this.modes = modes;
        }
    }

    /** The ranked ELO of the menus, in their order: each ranked mode, those that share an ELO once (as the first). */
    static List<Ladder> ladders(LobbySettings settings, EloLadder ladder) {
        List<GameMode> ranked = StatsMenu.rankedModes(settings);
        List<Ladder> ladders = new ArrayList<>();
        for (GameMode mode : StatsMenu.rankedRatings(ranked, ladder)) {
            ModeDisplay display = settings.display(mode.id());
            ladders.add(new Ladder(StatsMenu.ratingName(mode, ranked, ladder), display == null ? Material.DIAMOND_SWORD : display.icon(),
                    display == null ? 0 : display.iconData(), ladder.sharing(mode.id())));
        }
        return ladders;
    }

    /** The best ELO the player reached this season in these modes (those sharing an ELO); 0: none. */
    static int bestNow(PlayerStats player, List<String> modes) {
        int best = 0;
        for (String mode : modes) {
            ModeStats of = player.mode(mode);
            if (of != null) {
                best = Math.max(best, Math.max(of.elo, of.peakElo));
            }
        }
        return best;
    }

    /** The best ELO the player reached in a season that ended, in these modes; 0: none, or not kept. */
    static int bestIn(PlayerStats player, int season, List<String> modes) {
        PlayerStats.SeasonResult result = player.seasons().get(season);
        return result == null ? 0 : result.peak(modes);
    }

    /** The players with a best above 0, the best first; ties in the order of the names. */
    static List<StatsBook.Row> ranking(Collection<PlayerStats> players, ToIntFunction<PlayerStats> best) {
        List<StatsBook.Row> rows = new ArrayList<>();
        for (PlayerStats player : players) {
            int value = best.applyAsInt(player);
            if (value > 0) {
                rows.add(new StatsBook.Row(player.id(), player.name(), value));
            }
        }
        Collections.sort(rows, (a, b) -> a.value() != b.value() ? Integer.compare(b.value(), a.value())
                : a.name().compareToIgnoreCase(b.name()));
        return rows;
    }

    /** The seasons that ended before {@code now} with a Hall of Fame kept, the last first. */
    static List<Integer> ended(Collection<PlayerStats> players, int now) {
        TreeSet<Integer> seasons = new TreeSet<>(Collections.reverseOrder());
        for (PlayerStats player : players) {
            for (Map.Entry<Integer, PlayerStats.SeasonResult> entry : player.seasons().entrySet()) {
                if (entry.getKey() < now && !entry.getValue().peaks.isEmpty()) {
                    seasons.add(entry.getKey());
                }
            }
        }
        return new ArrayList<>(seasons);
    }

    /**
     * The column (0 to 8) of the n-th of {@code count} items of a row (8 at most): side by side and
     * centred, an even count on both sides of the middle, left free.
     */
    static int column(int index, int count) {
        if (count % 2 == 1) {
            return (9 - count) / 2 + index;
        }
        int half = count / 2;
        return index < half ? 4 - half + index : 5 + index - half;
    }

    /** The slot of the n-th of {@code count} items from a row: seven a row, each row centred. */
    static int slotOf(int index, int count, int firstRow) {
        int row = index / PER_ROW;
        int inRow = Math.min(PER_ROW, count - row * PER_ROW);
        return 9 * (firstRow + row) + column(index % PER_ROW, inRow);
    }

    void open(Player player) {
        open(player, season.get().number(), null);
    }

    /** The season now; {@code back} (null: none) for Go back. */
    void open(Player player, ClickMenu.Action back) {
        open(player, season.get().number(), back);
    }

    void open(Player player, int shown, ClickMenu.Action back) {
        Season now = season.get();
        boolean live = shown == now.number();
        Collection<PlayerStats> players = stats.book().all();
        EloLadder ladder = stats.book().ladder();
        List<Ladder> ladders = ladders(settings.get(), ladder);
        ClickMenu menu = new ClickMenu(ROWS, TITLE + " - Season " + shown);
        menu.set(HEADER_SLOT, header(now, shown, System.currentTimeMillis()), null);
        int count = Math.min(ladders.size(), PER_ROW * (SEASONS_ROW - 1));
        for (int i = 0; i < count; i++) {
            Ladder each = ladders.get(i);
            List<StatsBook.Row> rows = ranking(players, live ? p -> bestNow(p, each.modes) : p -> bestIn(p, shown, each.modes));
            menu.set(slotOf(i, count, 1), ladderIcon(each, rows, player.getUniqueId(), live ? 0 : shown, ladder), null);
        }
        List<Integer> seasons = new ArrayList<>();
        seasons.add(now.number());
        seasons.addAll(ended(players, now.number()));
        int choices = Math.min(PER_ROW, seasons.size());
        for (int i = 0; i < choices; i++) {
            int number = seasons.get(i);
            boolean isShown = number == shown;
            ItemStack item = number == now.number() ? nowIcon(now, seasons.size() > 1, System.currentTimeMillis(), isShown)
                    : endedIcon(number, champions(players, ladders, number), isShown);
            menu.set(slotOf(i, choices, SEASONS_ROW), isShown ? ClickMenu.glow(item) : item,
                    isShown ? null : (p, right) -> open(p, number, back));
        }
        if (back != null) {
            menu.set(BACK_SLOT, ClickMenu.back("Leaderboards"), back);
        }
        menu.open(player);
    }

    /** "RBW: Alice": the first of each ELO in a season that ended (nobody: left out). */
    static List<String> champions(Collection<PlayerStats> players, List<Ladder> ladders, int season) {
        List<String> champions = new ArrayList<>();
        for (Ladder each : ladders) {
            List<StatsBook.Row> rows = ranking(players, p -> bestIn(p, season, each.modes));
            if (!rows.isEmpty()) {
                champions.add(ChatColor.GRAY + each.name + ": " + ChatColor.WHITE + rows.get(0).name());
            }
        }
        return champions;
    }

    private static ItemStack header(Season now, int shown, long millis) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "The ten best of each ranked");
        lore.add(ChatColor.GRAY + "ELO, season by season, kept");
        lore.add(ChatColor.GRAY + "for ever. A player's place: the");
        lore.add(ChatColor.GRAY + "best ELO they reached in the");
        lore.add(ChatColor.GRAY + "season (it gives its reward).");
        lore.add("");
        if (shown == now.number()) {
            String end = now.endText(millis);
            lore.add(ChatColor.WHITE + ChatColor.stripColor(now.name()) + ChatColor.GRAY + " - live" + (end.isEmpty() ? "" : ","));
            if (!end.isEmpty()) {
                lore.add(ChatColor.GRAY + end);
            }
        } else {
            lore.add(ChatColor.WHITE + "Season " + shown + ChatColor.GRAY + " - ended");
        }
        return ClickMenu.item(Material.NETHER_STAR, 0, ChatColor.GOLD + "" + ChatColor.BOLD + TITLE, lore);
    }

    /** The ten best of an ELO, then the viewer's place; it shines when they are in the ten. ended: 0 for the season now. */
    static ItemStack ladderIcon(Ladder ladder, List<StatsBook.Row> rows, UUID viewer, int ended, EloLadder elo) {
        List<String> lore = ladderLore(rows, viewer, ended, elo);
        ItemStack item = ClickMenu.item(ladder.icon, ladder.data, ChatColor.GOLD + ladder.name, lore);
        int place = placeOf(rows, viewer);
        return place > 0 && place <= PLACES ? ClickMenu.glow(item) : item;
    }

    /** The lines of {@link #ladderIcon}. */
    static List<String> ladderLore(List<StatsBook.Row> rows, UUID viewer, int ended, EloLadder elo) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + (ended == 0 ? "Best ELO this season" : "Best ELO of Season " + ended));
        lore.add("");
        for (int i = 0; i < PLACES && i < rows.size(); i++) {
            StatsBook.Row row = rows.get(i);
            lore.add(Brand.ACCENT + "" + (i + 1) + ". " + (row.id().equals(viewer) ? ChatColor.GREEN : ChatColor.WHITE) + row.name()
                    + ChatColor.GRAY + " - " + elo.format(row.value()));
        }
        if (rows.isEmpty()) {
            lore.add(ChatColor.GRAY + (ended == 0 ? "Nobody yet" : "Nobody"));
        }
        lore.add("");
        int place = placeOf(rows, viewer);
        lore.add(place == 0 ? ChatColor.GRAY + "You: " + ChatColor.DARK_GRAY + (ended == 0 ? "not ranked yet" : "not ranked")
                : ChatColor.GRAY + "You: " + Brand.ACCENT + "#" + place + ChatColor.GRAY + " - " + elo.format(rows.get(place - 1).value()));
        return lore;
    }

    /** The place of the player in these rows (1: the first), 0 if not in them. */
    static int placeOf(List<StatsBook.Row> rows, UUID player) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).id().equals(player)) {
                return i + 1;
            }
        }
        return 0;
    }

    private static ItemStack nowIcon(Season now, boolean others, long millis, boolean shown) {
        List<String> lore = new ArrayList<>();
        String end = now.endText(millis);
        lore.add(ChatColor.GRAY + "Live: the best ELO so far.");
        if (!end.isEmpty()) {
            lore.add(ChatColor.GRAY + "The season " + end + ".");
        }
        if (!others) {
            lore.add("");
            lore.add(ChatColor.DARK_GRAY + "Each season that ends");
            lore.add(ChatColor.DARK_GRAY + "stays here.");
        }
        lore.add("");
        lore.add(shown ? ChatColor.GREEN + "Shown now" : Brand.ACCENT + "Click to see it");
        return ClickMenu.item(Material.WATCH, 0, ChatColor.GREEN + ChatColor.stripColor(now.name()) + ChatColor.GRAY + " (now)", lore);
    }

    private static ItemStack endedIcon(int number, List<String> champions, boolean shown) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Ended. The first of each ELO:");
        lore.addAll(champions);
        lore.add("");
        lore.add(shown ? ChatColor.GREEN + "Shown now" : Brand.ACCENT + "Click to see it");
        return ClickMenu.item(Material.BOOK, 0, ChatColor.GOLD + "Season " + number, lore);
    }

    /** "The best players of Season 2 stay in the Hall of Fame: /halloffame", told when a season ends. */
    static String endedLine(int season) {
        return ChatColor.GRAY + "The best players of Season " + season + " stay in the " + ChatColor.GOLD + TITLE + ChatColor.GRAY + ": "
                + Brand.ACCENT + "/halloffame";
    }
}
