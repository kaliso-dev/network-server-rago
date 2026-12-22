package gg.rago.lobby;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

/**
 * The Network level, the title of a mode and the rank in the chat:
 * "§6[12✫] §8[§eSumo Gold III§8] §c[ADMIN] Sofiene§f: hello",
 * the name in the main colour of the player (light blue for VIP, pink for PREMIUM, the middle of a
 * gradient: a gradient runs along the name in the tab list only) and their badge after it, the messages
 * of a player without a rank in grey. The chat runs on its own threads, so the look of each player
 * is computed on the main thread ({@link #refresh}) and only read from the chat.
 */
final class NetworkRanks implements Listener {

    /** What the chat shows of a player: the level and rank, the name and badge, the colour of the messages. */
    private static final class Look {
        final String prefix;
        final String name;
        final String chat;

        Look(String prefix, String name, String chat) {
            this.prefix = prefix;
            this.name = name;
            this.chat = chat;
        }
    }

    private static final String NEW_PREFIX = ChatColor.GRAY + "[1" + NetworkLevel.STAR + "] " + ChatColor.GRAY;

    private final StatsBook book;
    private final NameLooks names;
    private final Map<UUID, Look> looks = new ConcurrentHashMap<>();
    /** The tag of the title a player wears ("§8[§eSumo Gold III§8] "), "" for none. Main thread. */
    private java.util.function.Function<UUID, String> title = id -> "";
    /** " §7[RAGO]": the tag of the player's clan, "" for none (none under a nick). */
    private java.util.function.Function<UUID, String> clanTag = id -> "";

    NetworkRanks(StatsBook book, NameLooks names) {
        this.book = book;
        this.names = names;
    }

    /** Where the titles worn are (none under a nick: it would tell who plays). */
    void setTitles(java.util.function.Function<UUID, String> title) {
        this.title = title;
    }

    /** The tag of the player's clan after their name (none under a nick: it would tell who plays). */
    void setClanTags(java.util.function.Function<UUID, String> clanTag) {
        this.clanTag = clanTag;
    }

    /** Main thread: the player's level, rank, style or title may have changed. */
    void refresh(Player player) {
        UUID id = player.getUniqueId();
        RankDef rank = names.shownRank(id);
        boolean nicked = names.nick(id) != null;
        String name = nicked ? names.shown(id, player.getName()) : names.headColour(id) + player.getName();
        String worn = nicked ? "" : title.apply(id);
        looks.put(id, new Look(book.levels().tag(names.shownLevel(id)) + " " + (worn == null ? "" : worn) + names.shownPrefix(id),
                name + names.shownBadge(id) + (nicked ? "" : clanTagOf(id)), rank.chatColour()));
    }

    private String clanTagOf(UUID id) {
        String tag = clanTag.apply(id);
        return tag == null ? "" : tag;
    }

    void forget(UUID player) {
        looks.remove(player);
    }

    /** The player as the chat shows them: "§6[12✫] §d[PREMIUM§f+§d] §dSofiene §d§l✦". */
    String chatName(UUID player, String name) {
        Look look = looks.get(player);
        return look == null ? NEW_PREFIX + name : look.prefix + look.name;
    }

    /** The rank a player shows: the highest of the one the staff gave and those they bought. */
    static RankDef rankOf(StatsBook book, Ranks ranks, UUID player) {
        PlayerStats stats = book.get(player);
        return stats == null ? Ranks.DEFAULT : ranks.best(stats.rank(), stats.boughtRanks());
    }

    /** "§6[12✫] §c[ADMIN] §c": the level, the rank and the colour of the name. */
    static String prefix(StatsBook book, Ranks ranks, UUID player) {
        RankDef rank = rankOf(book, ranks, player);
        return book.levels().tag(book.level(player)) + " " + rank.prefix() + rank.nameColour();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Look look = looks.get(event.getPlayer().getUniqueId());
        // The format goes through String.format: a % in a rank must not be read as a placeholder.
        if (look == null) {
            event.setFormat(NEW_PREFIX + "%1$s" + ChatColor.GRAY + ": %2$s");
        } else {
            event.setFormat((look.prefix + look.name).replace("%", "%%") + look.chat + ": %2$s");
        }
    }
}
