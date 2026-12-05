package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * "My profile" (the head of the hotbar, /profile): the player's level, rank, title, points and
 * ranked divisions, and the way to their stats, friends, settings, titles, the shop and the daily
 * reward. Main thread only.
 */
final class ProfileMenu {

    private final RagoLobby lobby;
    private final Profiles profiles;
    private final Social social;
    private final StatsService stats;
    private final StatsMenu statsMenu;
    private final ShopMenu shop;
    private StyleMenu styles;
    private LevelMenu levels;
    private TitlesMenu titles;

    ProfileMenu(RagoLobby lobby, Profiles profiles, Social social, StatsService stats, StatsMenu statsMenu, ShopMenu shop) {
        this.lobby = lobby;
        this.profiles = profiles;
        this.social = social;
        this.stats = stats;
        this.statsMenu = statsMenu;
        this.shop = shop;
    }

    /** The lines of a player's profile: level, rank, title, XP, points, the division of each ranked mode. */
    List<String> summary(PlayerStats profile, java.util.UUID id) {
        StatsBook book = stats.book();
        NetworkLevel levels = book.levels();
        int xp = profile == null ? 0 : profile.xp();
        int level = levels.level(xp);
        RankDef rank = profiles.rank(id);
        List<String> lore = new ArrayList<>();
        lore.add("Rank: " + (rank == Ranks.DEFAULT ? ChatColor.GRAY + "Default"
                : rank.prefix(profiles.names().plusColour(id)).trim()));
        Titles.Title title = profiles.server().titles().worn(profile);
        if (title != null) {
            lore.add("Title: " + title.text());
        }
        lore.add("Network level: " + levels.tag(level));
        if (level < NetworkLevel.MAX_LEVEL) {
            lore.add("Progress: " + ChatColor.AQUA + levels.xpIntoLevel(xp) + ChatColor.GRAY + "/" + levels.xpToNext(level)
                    + " XP " + bar(levels.progress(xp)));
            int tier = levels.nextTier(level);
            if (tier > 0) {
                lore.add("Next colour: " + levels.tag(tier));
            }
        }
        lore.add("Rago Points: " + ChatColor.GOLD + String.format(java.util.Locale.US, "%,d", profile == null ? 0 : profile.points()));
        List<GameMode> ranked = StatsMenu.rankedModes(lobby.settings());
        if (!ranked.isEmpty()) {
            lore.add("");
            lore.add(ChatColor.WHITE + "Ranked divisions " + ChatColor.GRAY + "(" + ChatColor.stripColor(lobby.server().season().name())
                    + ")");
            // the modes sharing an ELO once: "1v1/2v2/3v3/4v4 Elo: Coal 0" (Abel, 3/12)
            for (GameMode mode : StatsMenu.rankedRatings(ranked, book.ladder())) {
                lore.add(ChatColor.GRAY + StatsMenu.ratingShortName(mode, ranked, book.ladder()) + " Elo: "
                        + book.ladder().format(book.elo(id, mode.id())));
            }
            if (profile != null) {
                for (java.util.Map.Entry<Integer, PlayerStats.SeasonResult> past : profile.seasons().entrySet()) {
                    lore.add(ChatColor.DARK_GRAY + "Season " + past.getKey() + ": " + book.ladder().format(past.getValue().elo));
                }
            }
        }
        return lore;
    }

    void setStyles(StyleMenu styles) {
        this.styles = styles;
    }

    void setLevels(LevelMenu levels) {
        this.levels = levels;
    }

    /** The achievements, between the titles and the daily reward; null: not there. */
    private PlayerAchievements achievements;

    void setAchievements(PlayerAchievements achievements) {
        this.achievements = achievements;
    }

    void setTitles(TitlesMenu titles) {
        this.titles = titles;
    }

    /** What shows above the name: each choice, with the line it gives. */
    void openDisplay(Player player) {
        PlayerStats profile = profiles.of(player);
        HeadLines.Shown now = HeadLines.Shown.chosen(profile.headLine());
        ClickMenu menu = new ClickMenu(4, "Above your name");
        int slot = 10;
        for (HeadLines.Shown shown : HeadLines.Shown.values()) {
            if (shown == HeadLines.Shown.TITLE && !profiles.server().titles().on()) {
                continue;
            }
            List<String> lore = new ArrayList<>();
            for (String line : shown.description()) {
                lore.add(line);
            }
            lore.add("");
            if (shown == HeadLines.Shown.TITLE) {
                Titles.Title worn = profiles.server().titles().worn(profile);
                lore.add(worn == null ? ChatColor.DARK_GRAY + "No title worn yet" : "Yours: " + worn.text());
                lore.add("");
            }
            if (shown == HeadLines.Shown.MESSAGE) {
                lore.add(profile.headMessage() == null ? ChatColor.DARK_GRAY + "No message yet" : "Yours: " + ChatColor.RESET
                        + profile.headMessage());
                lore.add("");
                if (!player.hasPermission("rago.perk.message")) {
                    lore.add(ChatColor.LIGHT_PURPLE + "With the [PREMIUM+] rank");
                }
            }
            lore.add(shown == now ? ChatColor.GREEN + "Shown" : Brand.ACCENT + "Click to show it");
            // the choices in a row, "Nothing" alone under them
            menu.set(shown == HeadLines.Shown.NONE ? 22 : slot++, ClickMenu.item(shown.icon(), 0,
                    (shown == now ? ChatColor.GREEN : Brand.ACCENT) + shown.title(),
                    lore), (p, right) -> {
                        profiles.setHeadLine(p, shown);
                        openDisplay(p);
                    });
        }
        menu.set(31, ClickMenu.back("My profile"), (p, right) -> open(p));
        menu.open(player);
    }

    /** "▮▮▮▮▮▯▯▯▯▯". */
    static String bar(float progress) {
        int full = Math.max(0, Math.min(10, Math.round(progress * 10)));
        StringBuilder bar = new StringBuilder(ChatColor.AQUA.toString());
        for (int i = 0; i < 10; i++) {
            if (i == full) {
                bar.append(ChatColor.DARK_GRAY);
            }
            bar.append('▌');
        }
        return bar.toString();
    }

    /**
     * "My profile": the head on top, two rows of four, then an empty row (Abel, 29/11: « rajouter une
     * ligne de vide entre la deuxieme ligne d'item et la derniere », to set the titles and the daily
     * reward apart) and the titles and the daily reward in the bottom row.
     */
    static final int ROWS = 6;
    static final int TITLES_SLOT = 48;
    static final int DAILY_SLOT = 50;
    /** Between the titles and the daily reward. */
    static final int ACHIEVEMENTS_SLOT = 49;

    void open(Player player) {
        PlayerStats profile = profiles.of(player);
        ClickMenu menu = new ClickMenu(ROWS, "My profile");
        menu.set(4, ClickMenu.head(player.getName(), profiles.styledName(player.getUniqueId(), player.getName()),
                summary(profile, player.getUniqueId())), null);
        menu.set(19, ClickMenu.item(Material.PAPER, ChatColor.GREEN + "Stats", "Wins, kills, streaks and ELO", "of every mode.",
                "", Brand.ACCENT + "Click to open"), (p, right) -> statsMenu.open(p));
        menu.set(21, ClickMenu.head(player.getName(), ChatColor.GREEN + "Friends", listOf(
                "Friends: " + ChatColor.WHITE + profile.friends().size() + ChatColor.GRAY + "/" + Social.MAX_FRIENDS,
                "", "Add one: /friend add <name>", "", Brand.ACCENT + "Click to see them")), (p, right) -> openFriends(p));
        menu.set(23, ClickMenu.item(Material.EMERALD, ChatColor.GREEN + "Rago Shop", "Ranks and cosmetics.", "",
                Brand.ACCENT + "Click to open"), (p, right) -> shop.open(p));
        menu.set(25, ClickMenu.item(Material.REDSTONE_COMPARATOR, ChatColor.GREEN + "Settings", "Messages, invites,",
                "requests, time of day,", "play again. Also /settings.", "", Brand.ACCENT + "Click to change"),
                (p, right) -> openSettings(p));
        if (styles != null) {
            NameStyle badge = profiles.names().badge(player.getUniqueId());
            menu.set(30, ClickMenu.item(Material.NAME_TAG, 0, ChatColor.LIGHT_PURPLE + "Name colour & badge", listOf(
                    "Your name: " + profiles.names().name(player.getUniqueId(), player.getName()),
                    "Your badge: " + (badge == null ? ChatColor.DARK_GRAY + "none" : badge.text()),
                    "", "Gradients and badges such as", "§c§lRAGO§7, §6§lBETTER§7, §4§lPVP§7 or §c§lYT§7.",
                    "", Brand.ACCENT + "Click to change")), (p, right) -> styles.open(p));
        }
        PlayerStats mine = profiles.of(player);
        HeadLines.Shown above = HeadLines.Shown.chosen(mine.headLine());
        menu.set(28, ClickMenu.item(Material.SIGN, 0, ChatColor.GREEN + "Above your name", listOf(
                "What the others read above", "your name: your level, ELO,", "wins, kills, best streak,",
                "title, or a message of yours", "(PREMIUM).", "", "Now: " + Brand.ACCENT + above.title(), "",
                Brand.ACCENT + "Click to change")), (p, right) -> openDisplay(p));
        if (levels != null) {
            menu.set(32, ClickMenu.item(Material.BREWING_STAND_ITEM, 0, ChatColor.AQUA + "Network Level & quests", listOf(
                    "Your level, the rewards of every", "5 levels, the daily and weekly", "quests.", "",
                    Brand.ACCENT + "Click to open")), (p, right) -> levels.open(p));
        }
        menu.set(34, ClickMenu.item(Material.FISHING_ROD, 0, Brand.ACCENT + "Gadgets", listOf(
                "The gadget of your hotbar: the", "teleport stick, the grappling", "hook, the paintball gun, the",
                "firework launcher, the party", "popper or the leap feather.", "", "Now: " + Brand.ACCENT
                        + ChatColor.stripColor(lobby.gadgetOf(player).create().getItemMeta().getDisplayName()).replace(" (right click)", ""),
                "", Brand.ACCENT + "Click to change")), (p, right) -> lobby.openGadgets(p));
        Titles all = profiles.server().titles();
        if (titles != null && all.on()) {
            Titles.Title worn = all.worn(mine);
            menu.set(TITLES_SLOT, ClickMenu.item(Material.GOLD_INGOT, 0, ChatColor.GOLD + "Titles", listOf(
                    "A title for each mode, earned", "with wins: Sumo Gold III...", "", "Yours: " + (worn == null
                            ? ChatColor.DARK_GRAY + "none yet" : worn.text()), "",
                    Brand.ACCENT + "Click to see them")), (p, right) -> titles.open(p));
        }
        if (achievements != null) {
            menu.set(ACHIEVEMENTS_SLOT, ClickMenu.item(Material.DIAMOND, 0, ChatColor.YELLOW + "Achievements", listOf(
                    "Wins, kills, streaks, levels...", "five tiers each, worth", "achievement points and Rago", "Points.", "",
                    "Yours: " + ChatColor.YELLOW + Achievements.points(profile.achievements()) + ChatColor.GRAY + "/"
                            + Achievements.maxPoints() + " points", "",
                    Brand.ACCENT + "Click to see them")), (p, right) -> achievements.open(p));
        }
        boolean ready = profiles.dailyReady(player.getUniqueId());
        menu.set(DAILY_SLOT, ClickMenu.item(ready ? Material.CHEST : Material.ENDER_CHEST, ChatColor.AQUA + "Daily reward",
                ready ? Brand.ACCENT + "Click to claim" : ChatColor.GRAY + "Claimed today, come back tomorrow"),
                (p, right) -> {
                    // ready: the spin of the Daily Chest opens in place of the profile
                    if (!lobby.daily().claim(p)) {
                        open(p);
                    }
                });
        menu.open(player);
    }

    private static List<String> listOf(String... lines) {
        List<String> list = new ArrayList<>();
        for (String line : lines) {
            list.add(line);
        }
        return list;
    }

    // --- Friends --------------------------------------------------------------------------------

    void openFriends(Player player) {
        List<PlayerStats> friends = social.friendsOf(player);
        ClickMenu menu = new ClickMenu(6, "Friends (" + friends.size() + ")");
        for (int i = 0; i < friends.size() && i < 45; i++) {
            final PlayerStats friend = friends.get(i);
            List<String> lore = new ArrayList<>();
            lore.add(social.where(player, friend.id()));
            lore.add("Network level: " + stats.book().levels().tag(stats.book().levels().level(friend.xp())));
            lore.add("");
            lore.add(Brand.ACCENT + "Right click to remove");
            menu.set(i, ClickMenu.head(friend.name(), profiles.styledName(friend.id(), friend.name()), lore), (p, right) -> {
                if (right) {
                    social.command(p, new String[] {"remove", friend.name()});
                    openFriends(p);
                }
            });
        }
        if (friends.isEmpty()) {
            menu.set(22, ClickMenu.item(Material.BARRIER, ChatColor.RED + "No friends yet", "/friend add <name>"), null);
        }
        menu.set(49, ClickMenu.back("My profile"), (p, right) -> open(p));
        menu.open(player);
    }

    // --- Settings -------------------------------------------------------------------------------

    /**
     * The rows of the settings: a row of space on top, two rows of settings, a row of space, then
     * Go back (Abel, 3/12: « rajouter une ligne de vide entre les items et la fleche de retour »).
     */
    static final int SETTINGS_ROWS = 6;
    static final int SETTINGS_BACK_SLOT = 49;
    /** The settings of the games not ranked, in the row under the others. */
    static final int AUTO_REMATCH_SLOT = 30;
    static final int OPPONENT_PING_SLOT = 32;

    void openSettings(Player player) {
        final PlayerStats profile = profiles.of(player);
        ClickMenu menu = new ClickMenu(SETTINGS_ROWS, "Settings");
        menu.set(10, toggle(Material.PAPER, "Private messages", profile.messages().label(),
                profile.messages() != PlayerStats.MessageSetting.NONE, "Who can /msg you."), (p, right) -> {
                    profile.setMessages(profile.messages().next());
                    saved(p, profile);
                });
        menu.set(12, toggle(Material.CAKE, "Party invites", profile.partyInvites() ? "Everyone" : "Friends only",
                profile.partyInvites(), "Who can invite you to a party."), (p, right) -> {
                    profile.setPartyInvites(!profile.partyInvites());
                    saved(p, profile);
                });
        menu.set(14, toggle(Material.SKULL_ITEM, "Friend requests", profile.friendRequests() ? "On" : "Off",
                profile.friendRequests(), "Whether players can send", "you friend requests."), (p, right) -> {
                    profile.setFriendRequests(!profile.friendRequests());
                    saved(p, profile);
                });
        menu.set(16, toggle(Material.IRON_SWORD, "Duel requests", profile.duelRequests() ? "Everyone" : "Friends only",
                profile.duelRequests(), "Who can challenge you to a duel."), (p, right) -> {
                    profile.setDuelRequests(!profile.duelRequests());
                    saved(p, profile);
                });
        boolean speedPerk = player.hasPermission("rago.perk.speed");
        int speed = profile.lobbySpeed();
        org.bukkit.inventory.ItemStack speedItem = toggle(Material.FEATHER, "Lobby speed",
                speed == 0 ? "Off" : "Speed " + roman(speed), speed > 0, "Walk faster in the lobby:", "Speed I, II or III, or off.",
                "Left click: faster, right", "click: slower.");
        if (!speedPerk) {
            speedItem = ClickMenu.item(Material.FEATHER, 0, ChatColor.RED + "Lobby speed", listOf("Walk faster in the lobby:",
                    "Speed I, II or III.", "", ChatColor.LIGHT_PURPLE + "With the [PREMIUM+] rank"));
        }
        menu.set(22, speedItem, (p, right) -> {
            if (!p.hasPermission("rago.perk.speed")) {
                p.sendMessage(ChatColor.LIGHT_PURPLE + "The lobby speed comes with the [PREMIUM+] rank: /store");
                return;
            }
            int now = profile.lobbySpeed();
            profile.setLobbySpeed(right ? (now + RagoLobby.MAX_LOBBY_SPEED) % (RagoLobby.MAX_LOBBY_SPEED + 1)
                    : (now + 1) % (RagoLobby.MAX_LOBBY_SPEED + 1));
            lobby.applyLobbySpeed(p);
            saved(p, profile);
        });
        PlayerStats.TimeOfDay time = profile.timeOfDay();
        menu.set(20, toggle(time == PlayerStats.TimeOfDay.NIGHT ? Material.COAL_BLOCK : Material.DOUBLE_PLANT, "Time of day",
                time.label(), true, "Your own sky, in the lobby", "and in your games: day,", "sunset or night."), (p, right) -> {
                    profile.setTimeOfDay(profile.timeOfDay().next());
                    lobby.applyTime(p);
                    saved(p, profile);
                });
        menu.set(24, toggle(Material.PAPER, "Play again", profile.autoRequeue() ? "Automatic" : "With a click",
                profile.autoRequeue(), "After a game, back in the", "same queue on your own, or", "with the [PLAY AGAIN] button."),
                (p, right) -> {
                    profile.setAutoRequeue(!profile.autoRequeue());
                    saved(p, profile);
                });
        menu.set(AUTO_REMATCH_SLOT, toggle(Material.GOLD_SWORD, "Auto rematch", profile.autoRematch() ? "On" : "Off",
                profile.autoRematch(), "After a 1v1 not ranked, the", "rematch starts on its own", "when your opponent has it", "on too."),
                (p, right) -> {
                    profile.setAutoRematch(!profile.autoRematch());
                    saved(p, profile);
                });
        menu.set(OPPONENT_PING_SLOT, toggle(Material.DIODE, "Opponent ping", OpponentPing.label(profile.maxPing()),
                profile.maxPing() != OpponentPing.ANY, "The highest ping of the", "players you meet in the", "queues not ranked (never",
                "in ranked).", "Left click: next, right", "click: back."),
                (p, right) -> {
                    profile.setMaxPing(right ? OpponentPing.previous(profile.maxPing()) : OpponentPing.next(profile.maxPing()));
                    saved(p, profile);
                });
        menu.set(SETTINGS_BACK_SLOT, ClickMenu.back("My profile"), (p, right) -> open(p));
        menu.open(player);
    }

    static String roman(int n) {
        return n == 1 ? "I" : n == 2 ? "II" : n == 3 ? "III" : String.valueOf(n);
    }

    private void saved(Player player, PlayerStats profile) {
        stats.save(profile);
        player.playSound(player.getLocation(), org.bukkit.Sound.CLICK, 1f, 1f);
        openSettings(player);
    }

    private static org.bukkit.inventory.ItemStack toggle(Material icon, String name, String value, boolean on, String... what) {
        List<String> lore = new ArrayList<>();
        for (String line : what) {
            lore.add(line);
        }
        lore.add("");
        lore.add("Now: " + (on ? ChatColor.GREEN : ChatColor.RED) + value);
        lore.add("");
        lore.add(Brand.ACCENT + "Click to change");
        return ClickMenu.item(icon, icon == Material.SKULL_ITEM ? 3 : 0, (on ? ChatColor.GREEN : ChatColor.RED) + name, lore);
    }
}
