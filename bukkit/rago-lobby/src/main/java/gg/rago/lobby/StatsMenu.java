package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * The menu of a stats NPC: the player's head with their totals, then the categories of the
 * selector (Practice, RBW Modes, Duels, Arenas), each with the player's totals in it; a click on
 * one shows its modes with the player's stats in each (hover a mode to read them), the modes they
 * played first, and Back returns to the categories. Without categories in config.yml, every mode
 * at once, as before. More modes than a chest holds go on pages, the arrows at the top turn them.
 * Nothing in it can be taken. Main thread only.
 */
final class StatsMenu {

    private static final int HEAD_SLOT = 4;
    private static final int BACK_SLOT = 0;
    private static final int PREVIOUS_SLOT = 7;
    private static final int NEXT_SLOT = 8;
    private static final int FIRST_MODE_SLOT = 9;
    /** The categories on the first page: in the third row. */
    static final int CATEGORY_ROW = 18;
    /** The modes of no category the selector has, as one more category. */
    static final String OTHER = "";
    /** The modes of one page: the five rows under the head. */
    static final int PAGE_SIZE = 45;

    private final LobbySettings settings;
    private final StatsBook book;
    private Titles titles = Titles.off();

    StatsMenu(LobbySettings settings, StatsBook book) {
        this.settings = settings;
        this.book = book;
    }

    /** The titles of the modes: each mode tells the title of its wins. */
    void setTitles(Titles titles) {
        this.titles = titles;
    }

    void open(Player player) {
        open(player, player.getUniqueId(), player.getName());
    }

    /**
     * The stats of another player (a player clicked in the lobby), or the viewer's own: the
     * categories, or every mode at once without categories.
     */
    void open(Player viewer, UUID player, String name) {
        if (settings.categories().isEmpty()) {
            openModes(viewer, player, name, null, 0);
        } else {
            openCategories(viewer, player, name);
        }
    }

    private static String titleOf(Player viewer, UUID player, String name) {
        return player.equals(viewer.getUniqueId()) ? "Your stats" : "Stats of " + name;
    }

    /** The first page: the head, then a button for each category with the player's totals in it. */
    private void openCategories(Player viewer, UUID player, String name) {
        PlayerStats stats = book.get(player);
        List<String> ids = new ArrayList<>();
        for (ModeCategory category : settings.categories()) {
            ids.add(category.id());
        }
        List<ModeDisplay> others = modesOf(settings.modes(), OTHER, ids);
        boolean other = !ordered(others, id -> played(stats, id)).isEmpty();
        List<ModeCategory> shown = withModes(settings.categories(), settings.modes());
        int count = shown.size() + (other ? 1 : 0);
        int[] slots = categorySlots(count);
        // the head, a row of space, the categories, a row of space
        ClickMenu menu = new ClickMenu(categoryRows(slots), titleOf(viewer, player, name));
        long now = System.currentTimeMillis();
        String day = StatsPeriod.dayKey(now);
        String week = StatsPeriod.weekKey(now);
        menu.set(HEAD_SLOT, head(player, name, stats, day, week), null);
        int at = 0;
        for (ModeCategory category : shown) {
            final String id = category.id();
            menu.set(slots[at++], categoryItem(category.icon(), category.name(), category.slogan(),
                    modesOf(settings.modes(), id, ids), stats, day, week),
                    (clicker, right) -> openModes(clicker, player, name, id, 0));
        }
        if (other) {
            menu.set(slots[at], categoryItem(Material.CHEST, ChatColor.WHITE + "" + ChatColor.BOLD + "Other modes", null, others,
                    stats, day, week), (clicker, right) -> openModes(clicker, player, name, OTHER, 0));
        }
        menu.open(viewer);
    }

    /**
     * The slots of so many categories in the third row of the first page, centred: one slot apart
     * up to five (four: 19, 21, 23, 25), as the selector does; above five side by side in the
     * middle, the middle column free when their number is even so that the row stays centred (six:
     * 19, 20, 21, 23, 24, 25; Abel, 3/12, « les item dans une ligne au milieu »). More than a row
     * holds go on the rows under it, each centred.
     */
    static int[] categorySlots(int count) {
        int[] slots = new int[Math.max(1, count)];
        for (int i = 0; i < slots.length; i++) {
            int row = i / 9;
            slots[i] = CATEGORY_ROW + 9 * row + rowColumn(i % 9, Math.min(9, slots.length - 9 * row));
        }
        return slots;
    }

    /** The column (0 to 8) of the n-th of {@code count} items of a row of categories, centred. */
    static int rowColumn(int index, int count) {
        if (count <= 5) {
            return (9 - (2 * count - 1)) / 2 + 2 * index;
        }
        if (count % 2 == 0) {
            int half = count / 2;
            return index < half ? 4 - half + index : 5 + index - half;
        }
        return (9 - count) / 2 + index;
    }

    /**
     * The rows of the first page: the head, a row of space, the categories, and a row of space at
     * the end (Abel, 3/12).
     */
    static int categoryRows(int[] slots) {
        return Math.min(6, slots[slots.length - 1] / 9 + 2);
    }

    /**
     * The categories with a button: those with modes of their own. One of the modes of others only
     * (aussi:, as 3 Players) has none, their stats are in their own categories. One out of the
     * stats (stats: false, FUN PRACTICE) has none either, and its modes are not in "Other modes".
     */
    static List<ModeCategory> withModes(List<ModeCategory> categories, List<ModeDisplay> modes) {
        List<String> ids = new ArrayList<>();
        for (ModeCategory category : categories) {
            ids.add(category.id());
        }
        List<ModeCategory> shown = new ArrayList<>();
        for (ModeCategory category : categories) {
            if (category.stats() && !modesOf(modes, category.id(), ids).isEmpty()) {
                shown.add(category);
            }
        }
        return shown;
    }

    /** The modes of this category (OTHER: of none of these categories), in the order of config.yml. */
    static List<ModeDisplay> modesOf(List<ModeDisplay> modes, String category, List<String> categories) {
        List<ModeDisplay> of = new ArrayList<>();
        for (ModeDisplay display : modes) {
            String id = display.category();
            if (OTHER.equals(category) ? id == null || !categories.contains(id) : category.equals(id)) {
                of.add(display);
            }
        }
        return of;
    }

    /**
     * One page of the modes of a category (null: every mode), from 0: the head, Back to the
     * categories, and the modes, those played first.
     */
    private void openModes(Player viewer, UUID player, String name, String category, int page) {
        PlayerStats stats = book.get(player);
        List<String> ids = new ArrayList<>();
        String label = null;
        for (ModeCategory each : settings.categories()) {
            ids.add(each.id());
            if (each.id().equals(category)) {
                label = ChatColor.stripColor(each.name());
            }
        }
        if (OTHER.equals(category)) {
            label = "Other modes";
        }
        List<ModeDisplay> all = category == null ? settings.modes() : modesOf(settings.modes(), category, ids);
        List<ModeDisplay> modes = ordered(all, id -> played(stats, id));
        int pages = pages(modes.size());
        int shownPage = Math.max(0, Math.min(page, pages - 1));
        List<ModeDisplay> shown = page(modes, shownPage);
        String title = titleOf(viewer, player, name) + (label == null ? "" : ": " + label);
        if (pages > 1) {
            title = title + " (" + (shownPage + 1) + "/" + pages + ")";
        }
        ClickMenu menu = new ClickMenu(1 + (shown.size() + 8) / 9, title);
        long now = System.currentTimeMillis();
        String day = StatsPeriod.dayKey(now);
        String week = StatsPeriod.weekKey(now);
        menu.set(HEAD_SLOT, head(player, name, stats, day, week), null);
        for (int i = 0; i < shown.size(); i++) {
            menu.set(FIRST_MODE_SLOT + i, mode(player, shown.get(i), stats, day, week), null);
        }
        if (category != null) {
            // the "Go back" of the other menus, at the top: the last row can hold modes
            menu.set(BACK_SLOT, ClickMenu.back("every category"), (clicker, right) -> openCategories(clicker, player, name));
        }
        if (shownPage > 0) {
            menu.set(PREVIOUS_SLOT, ClickMenu.item(Material.ARROW, ChatColor.YELLOW + "Previous page",
                    ChatColor.GRAY + "Page " + shownPage + "/" + pages),
                    (clicker, right) -> openModes(clicker, player, name, category, shownPage - 1));
        }
        if (shownPage < pages - 1) {
            menu.set(NEXT_SLOT, ClickMenu.item(Material.ARROW, ChatColor.YELLOW + "Next page",
                    ChatColor.GRAY + "Page " + (shownPage + 2) + "/" + pages),
                    (clicker, right) -> openModes(clicker, player, name, category, shownPage + 1));
        }
        menu.open(viewer);
    }

    /** The totals of the player in some modes: summed, the best win streak the best of them. */
    static final class Totals {
        int wins;
        int losses;
        int draws;
        int kills;
        int deaths;
        int finalKills;
        int finalDeaths;
        int beds;
        int bestStreak;
        int winsToday;
        int winsThisWeek;
        int winsThisMonth;
        /** The modes with a game, a kill or a death. */
        int played;

        int games() {
            return wins + losses + draws;
        }
    }

    static Totals totals(List<ModeStats> modes, String day, String week) {
        Totals totals = new Totals();
        for (ModeStats m : modes) {
            if (m == null) {
                continue;
            }
            totals.wins += m.wins;
            totals.losses += m.losses;
            totals.draws += m.draws;
            totals.kills += m.kills;
            totals.deaths += m.deaths;
            totals.finalKills += m.finalKills;
            totals.finalDeaths += m.finalDeaths;
            totals.beds += m.beds;
            totals.bestStreak = Math.max(totals.bestStreak, m.bestStreak);
            totals.winsToday += m.wins(StatsPeriod.DAY, day, week);
            totals.winsThisWeek += m.wins(StatsPeriod.WEEK, day, week);
            totals.winsThisMonth += m.wins(StatsPeriod.MONTH, day, week);
            if (m.games() > 0 || m.kills > 0 || m.deaths > 0) {
                totals.played++;
            }
        }
        return totals;
    }

    /** A category of the first page: its name, its slogan, the player's totals in its modes. */
    private ItemStack categoryItem(Material icon, String name, String slogan, List<ModeDisplay> modes, PlayerStats stats,
            String day, String week) {
        List<ModeStats> of = new ArrayList<>();
        int shown = 0;
        for (ModeDisplay display : modes) {
            of.add(stats == null ? null : stats.mode(display.mode().id()));
            if (!display.hidden()) {
                shown++;
            }
        }
        Totals t = totals(of, day, week);
        List<String> lore = new ArrayList<>();
        if (slogan != null) {
            lore.add(slogan);
            lore.add("");
        }
        if (t.played == 0) {
            lore.add(ChatColor.DARK_GRAY + "No game yet");
        } else {
            lore.add(line("Games played", ChatColor.WHITE, t.games()));
            lore.add(line("Wins", ChatColor.GREEN, t.wins));
            lore.add(line("Losses", ChatColor.RED, t.losses));
            lore.add(ChatColor.GRAY + "WLR: " + ChatColor.GOLD + ratio(t.wins, t.losses));
            lore.add(line("Best win streak", Brand.ACCENT, t.bestStreak));
            lore.add(line("Kills", ChatColor.GREEN, t.kills));
            lore.add(line("Deaths", ChatColor.RED, t.deaths));
            lore.add(ChatColor.GRAY + "K/D ratio: " + Brand.ACCENT + ratio(t.kills, t.deaths));
            if (t.finalKills > 0 || t.finalDeaths > 0 || t.beds > 0) {
                lore.add(line("Final kills", ChatColor.GREEN, t.finalKills));
                lore.add(line("Final deaths", ChatColor.RED, t.finalDeaths));
                lore.add(ChatColor.GRAY + "FKDR: " + ChatColor.GOLD + fkdr(t.finalKills, t.finalDeaths));
                lore.add(line("Beds broken", Brand.ACCENT, t.beds));
            }
            lore.add("");
            lore.add(line("Wins today", ChatColor.GREEN, t.winsToday));
            lore.add(line("Wins this week", ChatColor.GREEN, t.winsThisWeek));
            lore.add(line("Wins this month", ChatColor.GREEN, t.winsThisMonth));
        }
        lore.add("");
        lore.add(ChatColor.GRAY + "Modes played: " + ChatColor.WHITE + t.played + ChatColor.GRAY + "/" + Math.max(shown, t.played));
        lore.add(Brand.ACCENT + "Click to see each mode");
        return ClickMenu.item(icon, name, lore.toArray(new String[0]));
    }

    /** True if the player has a game, a kill or a death in the mode. */
    private static boolean played(PlayerStats stats, String modeId) {
        ModeStats m = stats == null ? null : stats.mode(modeId);
        return m != null && (m.games() > 0 || m.kills > 0 || m.deaths > 0);
    }

    /**
     * The modes of the menu: those played first, then the others, each in the order of config.yml;
     * a hidden mode (an event, the kit of other modes) only once played.
     */
    static List<ModeDisplay> ordered(List<ModeDisplay> modes, Predicate<String> played) {
        List<ModeDisplay> first = new ArrayList<>();
        List<ModeDisplay> then = new ArrayList<>();
        for (ModeDisplay display : modes) {
            if (played.test(display.mode().id())) {
                first.add(display);
            } else if (!display.hidden()) {
                then.add(display);
            }
        }
        first.addAll(then);
        return first;
    }

    /** How many pages so many modes take, 1 at least. */
    static int pages(int modes) {
        return Math.max(1, (modes + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    /** The modes of one page, from 0. */
    static <T> List<T> page(List<T> modes, int page) {
        int from = Math.min(modes.size(), page * PAGE_SIZE);
        return new ArrayList<>(modes.subList(from, Math.min(modes.size(), from + PAGE_SIZE)));
    }

    @SuppressWarnings("deprecation") // SkullMeta#setOwner(String) is the 1.8.8 way to show a player's head
    private ItemStack head(UUID player, String name, PlayerStats stats, String day, String week) {
        ItemStack head = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwner(name);
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + name);
        List<String> lore = new ArrayList<>();
        NetworkLevel levels = book.levels();
        int xp = stats == null ? 0 : stats.xp();
        int level = levels.level(xp);
        lore.add(ChatColor.GRAY + "Network level: " + levels.tag(level));
        if (level < NetworkLevel.MAX_LEVEL) {
            lore.add(ChatColor.GRAY + "XP: " + ChatColor.AQUA + levels.xpIntoLevel(xp) + ChatColor.GRAY + "/"
                    + levels.xpToNext(level) + " to level " + (level + 1));
        }
        int tier = levels.nextTier(level);
        if (tier > 0) {
            lore.add(ChatColor.GRAY + "Next colour: " + levels.tag(tier));
        }
        lore.add(ChatColor.GRAY + "Total XP: " + ChatColor.AQUA + xp);
        lore.add(ChatColor.GRAY + "Rago Points: " + ChatColor.GOLD + String.format(java.util.Locale.US, "%,d", stats == null ? 0 : stats.points()));
        lore.add("");
        lore.add(ChatColor.GRAY + "All modes");
        lore.add("");
        int wins = stats == null ? 0 : stats.wins(StatsPeriod.ALL, null, day, week);
        int losses = stats == null ? 0 : stats.losses();
        lore.add(line("Wins", ChatColor.GREEN, wins));
        lore.add(line("Losses", ChatColor.RED, losses));
        lore.add(line("Games played", ChatColor.WHITE, stats == null ? 0 : stats.games()));
        lore.add(ChatColor.GRAY + "WLR (wins / losses): " + ChatColor.GOLD + ratio(wins, losses));
        lore.add(line("Best win streak", Brand.ACCENT, stats == null ? 0 : stats.best(StatsPeriod.ALL, null, day, week)));
        int kills = stats == null ? 0 : stats.kills(StatsPeriod.ALL, null, day, week);
        int deaths = stats == null ? 0 : stats.deaths();
        lore.add(line("Kills", ChatColor.GREEN, kills));
        lore.add(line("Deaths", ChatColor.RED, deaths));
        lore.add(ChatColor.GRAY + "K/D ratio: " + Brand.ACCENT + ratio(kills, deaths));
        int finals = stats == null ? 0 : stats.finalKills();
        int finalDeaths = stats == null ? 0 : stats.finalDeaths();
        lore.add(line("Final kills", ChatColor.GREEN, finals));
        lore.add(line("Final deaths", ChatColor.RED, finalDeaths));
        lore.add(ChatColor.GRAY + "FKDR (final kills / final deaths): " + ChatColor.GOLD + fkdr(finals, finalDeaths));
        lore.add("");
        lore.add(line("Wins today", ChatColor.GREEN, stats == null ? 0 : stats.wins(StatsPeriod.DAY, null, day, week)));
        lore.add(line("Wins this week", ChatColor.GREEN, stats == null ? 0 : stats.wins(StatsPeriod.WEEK, null, day, week)));
        lore.add(line("Kills today", ChatColor.GREEN, stats == null ? 0 : stats.kills(StatsPeriod.DAY, null, day, week)));
        lore.add(line("Kills this week", ChatColor.GREEN, stats == null ? 0 : stats.kills(StatsPeriod.WEEK, null, day, week)));
        lore.add(line("Wins this month", ChatColor.GREEN, stats == null ? 0 : stats.wins(StatsPeriod.MONTH, null, day, week)));
        List<GameMode> ranked = rankedModes(settings);
        if (!ranked.isEmpty()) {
            lore.add("");
            // the modes sharing an ELO once: "1v1/2v2/3v3/4v4 Elo: Coal 0" (Abel, 3/12)
            for (GameMode mode : rankedRatings(ranked, book.ladder())) {
                lore.add(eloLine(player, mode, ranked));
            }
        }
        meta.setLore(lore);
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack mode(UUID player, ModeDisplay display, PlayerStats stats, String day, String week) {
        GameMode mode = display.mode();
        ItemStack icon = new ItemStack(display.icon());
        ItemMeta meta = icon.getItemMeta();
        meta.setDisplayName(ChatColor.RESET + mode.name());
        List<String> lore = new ArrayList<>();
        ModeStats m = stats == null ? null : stats.mode(mode.id());
        if (m == null || m.games() == 0 && m.kills == 0 && m.deaths == 0) {
            lore.add(ChatColor.DARK_GRAY + "No game yet");
        } else {
            lore.add(line("Games played", ChatColor.WHITE, m.games()));
            lore.add(line("Wins", ChatColor.GREEN, m.wins));
            lore.add(line("Losses", ChatColor.RED, m.losses));
            lore.add(ChatColor.GRAY + "WLR: " + ChatColor.GOLD + ratio(m.wins, m.losses));
            lore.add(line("Current win streak", Brand.ACCENT, m.streak));
            lore.add(line("Best win streak", Brand.ACCENT, m.bestStreak));
            lore.add(line("Kills", ChatColor.GREEN, m.kills));
            lore.add(line("Deaths", ChatColor.RED, m.deaths));
            lore.add(ChatColor.GRAY + "K/D ratio: " + Brand.ACCENT + ratio(m.kills, m.deaths));
            if (m.finalKills > 0 || m.finalDeaths > 0 || m.beds > 0) {
                lore.add(line("Final kills", ChatColor.GREEN, m.finalKills));
                lore.add(line("Final deaths", ChatColor.RED, m.finalDeaths));
                lore.add(ChatColor.GRAY + "FKDR: " + ChatColor.GOLD + fkdr(m.finalKills, m.finalDeaths));
                lore.add(line("Beds broken", Brand.ACCENT, m.beds));
            }
            lore.add("");
            lore.add(line("Wins today", ChatColor.GREEN, m.wins(StatsPeriod.DAY, day, week)));
            lore.add(line("Wins this week", ChatColor.GREEN, m.wins(StatsPeriod.WEEK, day, week)));
            lore.add(line("Wins this month", ChatColor.GREEN, m.wins(StatsPeriod.MONTH, day, week)));
        }
        if (mode.ranked()) {
            List<GameMode> ranked = rankedModes(settings);
            lore.add(sharesElo(mode, ranked, book.ladder()) ? eloLine(player, mode, ranked)
                    : ChatColor.GRAY + "Elo: " + book.ladder().format(book.elo(player, mode.id())));
        }
        for (Titles.Family family : titles.familiesOf(mode.id())) {
            Titles.Title title = titles.title(stats, family);
            lore.add(ChatColor.GRAY + "Title: " + (title == null ? ChatColor.DARK_GRAY + "none yet" : title.text()));
        }
        meta.setLore(lore);
        icon.setItemMeta(meta);
        return icon;
    }

    private static String line(String what, ChatColor colour, int value) {
        return ChatColor.GRAY + what + ": " + colour + value;
    }

    /** The FKDR with two decimals ("6.42", "3.00"); the final kills alone without a final death. */
    static String fkdr(int finalKills, int finalDeaths) {
        return BoardStat.hundredths(BoardStat.fkdr(finalKills, finalDeaths));
    }

    /** 2.5, or the wins alone when there is no loss. */
    static String ratio(int wins, int losses) {
        if (losses == 0) {
            return String.valueOf(wins);
        }
        double ratio = Math.round(100.0 * wins / losses) / 100.0;
        return ratio == Math.floor(ratio) ? String.valueOf((long) ratio) : String.valueOf(ratio);
    }

    static List<GameMode> rankedModes(LobbySettings settings) {
        List<GameMode> ranked = new ArrayList<>();
        for (ModeDisplay display : settings.modes()) {
            if (display.mode().ranked()) {
                ranked.add(display.mode());
            }
        }
        return ranked;
    }

    /**
     * The ranked mode in a few letters, after "Elo": "1v1" for Ranked Bedwars 1v1, its game for
     * the other ranked duels (plan 3.7: "Sumo", "Bed Fight 1v1"), else the mode's name without
     * colours.
     */
    static String shortName(GameMode mode) {
        String name = ChatColor.stripColor(mode.name());
        if (name.startsWith(RANKED + "Bedwars ")) {
            // "1v1", "2v2"
            return name.substring((RANKED + "Bedwars ").length());
        }
        if (name.startsWith(RANKED)) {
            return name.substring(RANKED.length());
        }
        if (mode.teams() == 2) {
            return mode.playersPerTeam() + "v" + mode.playersPerTeam();
        }
        return name;
    }

    private static final String RANKED = "Ranked ";

    /**
     * The ranked modes with an ELO to show: each ranked mode, but the modes that share their ELO
     * (elo.partage: the Ranked Bedwars 1v1, 2v2, 3v3 and 4v4, Abel 3/12) once, as the first of them.
     */
    static List<GameMode> rankedRatings(List<GameMode> ranked, EloLadder ladder) {
        List<GameMode> shown = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (GameMode mode : ranked) {
            if (seen.add(ladder.sharing(mode.id()).get(0))) {
                shown.add(mode);
            }
        }
        return shown;
    }

    static List<GameMode> rankedRatings(LobbySettings settings, EloLadder ladder) {
        return rankedRatings(rankedModes(settings), ladder);
    }

    /** The ranked modes of the menus that share this mode's ELO, in their order; the mode alone if none. */
    private static List<GameMode> sharingElo(GameMode mode, List<GameMode> ranked, EloLadder ladder) {
        List<String> ids = ladder.sharing(mode.id());
        List<GameMode> modes = new ArrayList<>();
        for (GameMode other : ranked) {
            if (ids.contains(other.id())) {
                modes.add(other);
            }
        }
        if (modes.isEmpty()) {
            modes.add(mode);
        }
        return modes;
    }

    /** Whether this mode shares its ELO with another ranked mode of the menus. */
    static boolean sharesElo(GameMode mode, List<GameMode> ranked, EloLadder ladder) {
        return sharingElo(mode, ranked, ladder).size() > 1;
    }

    /**
     * "RBW": the name of the ELO this mode shares (elo.noms-partage, Abel 3/12: "Renomme
     * 1v1/2v2/3v3/4v4 RBW ELO en just RBW ELO"); without one, "1v1/2v2/3v3/4v4", the short names of
     * the modes that share it ("Sumo" for a mode alone).
     */
    static String ratingShortName(GameMode mode, List<GameMode> ranked, EloLadder ladder) {
        String named = ladder.sharedName(mode.id());
        if (named != null) {
            return named;
        }
        StringBuilder name = new StringBuilder();
        for (GameMode shared : sharingElo(mode, ranked, ladder)) {
            name.append(name.length() == 0 ? "" : "/").append(shortName(shared));
        }
        return name.toString();
    }

    /**
     * "RBW", the name of this shared ELO (elo.noms-partage); without one, "Ranked Bedwars
     * 1v1/2v2/3v3/4v4": the name of the first of the modes that share it, with all their sizes.
     */
    static String ratingName(GameMode mode, List<GameMode> ranked, EloLadder ladder) {
        String named = ladder.sharedName(mode.id());
        if (named != null) {
            return named;
        }
        List<GameMode> modes = sharingElo(mode, ranked, ladder);
        String name = ChatColor.stripColor(modes.get(0).name());
        if (modes.size() < 2) {
            return name;
        }
        String first = shortName(modes.get(0));
        String all = ratingShortName(mode, ranked, ladder);
        return name.endsWith(first) ? name.substring(0, name.length() - first.length()) + all : name + " " + all;
    }

    /** "RBW Elo: §8Coal 35": the ELO of the player in a mode and in those sharing it. */
    String eloLine(UUID player, GameMode mode, List<GameMode> ranked) {
        return ChatColor.GRAY + ratingShortName(mode, ranked, book.ladder()) + " Elo: "
                + book.ladder().format(book.elo(player, mode.id()));
    }
}
