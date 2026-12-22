package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The clans (/clan, as the guilds of Hypixel): a name, a tag shown after the names of its members
 * in the chat and the tab list, a leader, officers and members ({@value #MAX_MEMBERS} at most), and
 * the invites still open ({@value #INVITE_MINUTES} minutes, not kept over a restart). The leader does
 * everything; an officer invites and kicks the members; a member chats and leaves (choices of
 * Claude, 5/12). Kept in clans.yml. No Bukkit here but the YAML; main thread only.
 */
final class ClanBook {

    static final String FILE_NAME = "clans.yml";
    static final int MAX_MEMBERS = 20;
    static final int NAME_MIN = 3;
    static final int NAME_MAX = 16;
    static final int TAG_MIN = 2;
    static final int TAG_MAX = 4;
    static final int INVITE_MINUTES = 5;
    static final long INVITE_MILLIS = INVITE_MINUTES * 60_000L;

    /** The place of a member: what they may do. Their key is in clans.yml. */
    enum Role {
        LEADER("chef", "Leader"),
        OFFICER("officier", "Officer"),
        MEMBER("membre", "Member");

        final String key;
        final String title;

        Role(String key, String title) {
            this.key = key;
            this.title = title;
        }

        static Role of(String key) {
            for (Role role : values()) {
                if (role.key.equals(key)) {
                    return role;
                }
            }
            return null;
        }
    }

    /** What a change gave. */
    enum Result {
        DONE,
        /** The last member left: the clan is gone. */
        DISBANDED,
        NOT_IN_CLAN,
        /** The player (or the one invited) is in a clan already. */
        IN_A_CLAN,
        NAME_INVALID,
        TAG_INVALID,
        NAME_TAKEN,
        TAG_TAKEN,
        /** Their place in the clan does not allow it. */
        NOT_ALLOWED,
        NOT_MEMBER,
        ALREADY_MEMBER,
        SELF,
        FULL,
        ALREADY_INVITED,
        NO_INVITE,
        /** The leader of a clan with other members: give it first (/clan transfer) or disband it. */
        LEADER_LEAVES,
        /** Promoted or demoted already. */
        UNCHANGED
    }

    /** A clan. Its members in the order they joined. */
    static final class Clan {
        private String name;
        private String tag;
        private final long created;
        private final Map<UUID, Role> members = new LinkedHashMap<>();

        Clan(String name, String tag, long created) {
            this.name = name;
            this.tag = tag;
            this.created = created;
        }

        String name() {
            return name;
        }

        String tag() {
            return tag;
        }

        long created() {
            return created;
        }

        /** The place of the player, or null if not a member. */
        Role role(UUID player) {
            return members.get(player);
        }

        boolean has(UUID player) {
            return members.containsKey(player);
        }

        int size() {
            return members.size();
        }

        Set<UUID> members() {
            return Collections.unmodifiableSet(members.keySet());
        }

        /** The members with this place, in the order they joined. */
        List<UUID> members(Role role) {
            List<UUID> with = new ArrayList<>();
            for (Map.Entry<UUID, Role> member : members.entrySet()) {
                if (member.getValue() == role) {
                    with.add(member.getKey());
                }
            }
            return with;
        }

        UUID leader() {
            List<UUID> leaders = members(Role.LEADER);
            return leaders.isEmpty() ? null : leaders.get(0);
        }
    }

    /** An invite open: the clan, who invited, who is invited, and when it ends. */
    static final class Invite {
        final Clan clan;
        final UUID from;
        final UUID to;
        final long until;

        Invite(Clan clan, UUID from, UUID to, long until) {
            this.clan = clan;
            this.from = from;
            this.to = to;
            this.until = until;
        }
    }

    /** By the name of the clan, in lower case. */
    private final Map<String, Clan> clans = new LinkedHashMap<>();
    private final Map<UUID, Clan> byPlayer = new HashMap<>();
    /** The invites open, by the player invited. */
    private final Map<UUID, List<Invite>> invites = new HashMap<>();
    /** What clans.yml had that could not be read (a clan, a member): the file is kept aside. */
    private final List<String> leftOut = new ArrayList<>();

    /** 3 to 16 letters and digits, words parted by single spaces. */
    static boolean validName(String name) {
        return name != null && name.length() >= NAME_MIN && name.length() <= NAME_MAX && name.matches("[A-Za-z0-9]+( [A-Za-z0-9]+)*");
    }

    /** 2 to 4 letters and digits. */
    static boolean validTag(String tag) {
        return tag != null && tag.matches("[A-Za-z0-9]{" + TAG_MIN + "," + TAG_MAX + "}");
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    /** The clan of the player, or null. */
    Clan of(UUID player) {
        return byPlayer.get(player);
    }

    /** The clan with this name or, else, this tag (case aside), or null. */
    Clan find(String nameOrTag) {
        if (nameOrTag == null) {
            return null;
        }
        Clan named = clans.get(key(nameOrTag.trim()));
        return named != null ? named : tagged(nameOrTag.trim());
    }

    private Clan tagged(String tag) {
        for (Clan clan : clans.values()) {
            if (clan.tag.equalsIgnoreCase(tag)) {
                return clan;
            }
        }
        return null;
    }

    Collection<Clan> all() {
        return Collections.unmodifiableCollection(clans.values());
    }

    /** What clans.yml had that could not be read ("clan sky", "member ... of sky"), empty if all of it was. */
    List<String> leftOut() {
        return Collections.unmodifiableList(leftOut);
    }

    Result create(UUID leader, String name, String tag, long now) {
        if (byPlayer.containsKey(leader)) {
            return Result.IN_A_CLAN;
        }
        Result invalid = checkName(name, null);
        if (invalid == null) {
            invalid = checkTag(tag, null);
        }
        if (invalid != null) {
            return invalid;
        }
        Clan clan = new Clan(name, tag, now);
        clan.members.put(leader, Role.LEADER);
        clans.put(key(name), clan);
        byPlayer.put(leader, clan);
        invites.remove(leader);
        return Result.DONE;
    }

    private Result checkName(String name, Clan own) {
        if (!validName(name)) {
            return Result.NAME_INVALID;
        }
        Clan named = clans.get(key(name));
        return named != null && named != own ? Result.NAME_TAKEN : null;
    }

    private Result checkTag(String tag, Clan own) {
        if (!validTag(tag)) {
            return Result.TAG_INVALID;
        }
        Clan tagged = tagged(tag);
        return tagged != null && tagged != own ? Result.TAG_TAKEN : null;
    }

    /** The leader or an officer invites a player who is in no clan. */
    Result invite(UUID from, UUID to, long now) {
        Clan clan = byPlayer.get(from);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (clan.role(from) == Role.MEMBER) {
            return Result.NOT_ALLOWED;
        }
        if (from.equals(to)) {
            return Result.SELF;
        }
        if (clan.has(to)) {
            return Result.ALREADY_MEMBER;
        }
        if (byPlayer.containsKey(to)) {
            return Result.IN_A_CLAN;
        }
        if (clan.size() >= MAX_MEMBERS) {
            return Result.FULL;
        }
        List<Invite> mine = invites.get(to);
        if (mine == null) {
            mine = new ArrayList<>();
            invites.put(to, mine);
        }
        for (Iterator<Invite> it = mine.iterator(); it.hasNext();) {
            Invite open = it.next();
            if (open.clan == clan) {
                if (open.until > now) {
                    return Result.ALREADY_INVITED;
                }
                it.remove();
            }
        }
        mine.add(new Invite(clan, from, to, now + INVITE_MILLIS));
        return Result.DONE;
    }

    /** The clans that invited the player and wait for an answer, the first invite first. */
    List<Clan> invitesOf(UUID player, long now) {
        List<Clan> open = new ArrayList<>();
        List<Invite> mine = invites.get(player);
        if (mine != null) {
            for (Invite invite : mine) {
                if (invite.until > now) {
                    open.add(invite.clan);
                }
            }
        }
        return open;
    }

    /** The player joins a clan that invited them; their other invites go. */
    Result accept(UUID player, Clan clan, long now) {
        if (byPlayer.containsKey(player)) {
            return Result.IN_A_CLAN;
        }
        if (clan == null || !invitesOf(player, now).contains(clan)) {
            return Result.NO_INVITE;
        }
        if (clan.size() >= MAX_MEMBERS) {
            return Result.FULL;
        }
        clan.members.put(player, Role.MEMBER);
        byPlayer.put(player, clan);
        invites.remove(player);
        return Result.DONE;
    }

    Result deny(UUID player, Clan clan, long now) {
        List<Invite> mine = invites.get(player);
        if (clan == null || mine == null || !invitesOf(player, now).contains(clan)) {
            return Result.NO_INVITE;
        }
        for (Iterator<Invite> it = mine.iterator(); it.hasNext();) {
            if (it.next().clan == clan) {
                it.remove();
            }
        }
        if (mine.isEmpty()) {
            invites.remove(player);
        }
        return Result.DONE;
    }

    /** The player leaves; the leader only once alone (the clan goes with them). */
    Result leave(UUID player) {
        Clan clan = byPlayer.get(player);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (clan.role(player) == Role.LEADER && clan.size() > 1) {
            return Result.LEADER_LEAVES;
        }
        clan.members.remove(player);
        byPlayer.remove(player);
        if (clan.size() == 0) {
            remove(clan);
            return Result.DISBANDED;
        }
        return Result.DONE;
    }

    /** The leader kicks an officer or a member; an officer, a member. */
    Result kick(UUID by, UUID target) {
        Clan clan = byPlayer.get(by);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (by.equals(target)) {
            return Result.SELF;
        }
        if (!clan.has(target)) {
            return Result.NOT_MEMBER;
        }
        if (!above(clan.role(by), clan.role(target)) || clan.role(by) == Role.MEMBER) {
            return Result.NOT_ALLOWED;
        }
        clan.members.remove(target);
        byPlayer.remove(target);
        return Result.DONE;
    }

    private static boolean above(Role one, Role other) {
        return one.ordinal() < other.ordinal();
    }

    /** The leader makes a member an officer. */
    Result promote(UUID by, UUID target) {
        return setRole(by, target, Role.MEMBER, Role.OFFICER);
    }

    /** The leader makes an officer a member again. */
    Result demote(UUID by, UUID target) {
        return setRole(by, target, Role.OFFICER, Role.MEMBER);
    }

    private Result setRole(UUID by, UUID target, Role from, Role to) {
        Clan clan = byPlayer.get(by);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (clan.role(by) != Role.LEADER) {
            return Result.NOT_ALLOWED;
        }
        if (by.equals(target)) {
            return Result.SELF;
        }
        if (!clan.has(target)) {
            return Result.NOT_MEMBER;
        }
        if (clan.role(target) != from) {
            return Result.UNCHANGED;
        }
        clan.members.put(target, to);
        return Result.DONE;
    }

    /** The leader gives the clan to a member, and becomes an officer. */
    Result transfer(UUID by, UUID target) {
        Clan clan = byPlayer.get(by);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (clan.role(by) != Role.LEADER) {
            return Result.NOT_ALLOWED;
        }
        if (by.equals(target)) {
            return Result.SELF;
        }
        if (!clan.has(target)) {
            return Result.NOT_MEMBER;
        }
        clan.members.put(target, Role.LEADER);
        clan.members.put(by, Role.OFFICER);
        return Result.DONE;
    }

    /** The leader renames the clan. */
    Result rename(UUID by, String name) {
        Clan clan = byPlayer.get(by);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (clan.role(by) != Role.LEADER) {
            return Result.NOT_ALLOWED;
        }
        Result invalid = checkName(name, clan);
        if (invalid != null) {
            return invalid;
        }
        clans.remove(key(clan.name));
        clan.name = name;
        clans.put(key(name), clan);
        return Result.DONE;
    }

    /** The leader changes the tag. */
    Result retag(UUID by, String tag) {
        Clan clan = byPlayer.get(by);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (clan.role(by) != Role.LEADER) {
            return Result.NOT_ALLOWED;
        }
        Result invalid = checkTag(tag, clan);
        if (invalid != null) {
            return invalid;
        }
        clan.tag = tag;
        return Result.DONE;
    }

    /** The leader disbands the clan. */
    Result disband(UUID by) {
        Clan clan = byPlayer.get(by);
        if (clan == null) {
            return Result.NOT_IN_CLAN;
        }
        if (clan.role(by) != Role.LEADER) {
            return Result.NOT_ALLOWED;
        }
        remove(clan);
        return Result.DISBANDED;
    }

    /** The clan goes, with its invites (the staff's /clan forcedisband, a disband). */
    void remove(Clan clan) {
        clans.remove(key(clan.name));
        for (UUID member : clan.members.keySet()) {
            byPlayer.remove(member);
        }
        for (Iterator<List<Invite>> lists = invites.values().iterator(); lists.hasNext();) {
            List<Invite> list = lists.next();
            for (Iterator<Invite> it = list.iterator(); it.hasNext();) {
                if (it.next().clan == clan) {
                    it.remove();
                }
            }
            if (list.isEmpty()) {
                lists.remove();
            }
        }
    }

    /** The invites that ended: removed, to be told. */
    List<Invite> expire(long now) {
        List<Invite> ended = new ArrayList<>();
        for (Iterator<List<Invite>> lists = invites.values().iterator(); lists.hasNext();) {
            List<Invite> list = lists.next();
            for (Iterator<Invite> it = list.iterator(); it.hasNext();) {
                Invite invite = it.next();
                if (invite.until <= now) {
                    ended.add(invite);
                    it.remove();
                }
            }
            if (list.isEmpty()) {
                lists.remove();
            }
        }
        return ended;
    }

    // --- clans.yml ------------------------------------------------------------------------------

    String toYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        ConfigurationSection all = yaml.createSection("clans");
        for (Map.Entry<String, Clan> entry : clans.entrySet()) {
            Clan clan = entry.getValue();
            ConfigurationSection section = all.createSection(entry.getKey());
            section.set("nom", clan.name);
            section.set("tag", clan.tag);
            section.set("cree", clan.created);
            ConfigurationSection members = section.createSection("membres");
            for (Map.Entry<UUID, Role> member : clan.members.entrySet()) {
                members.set(member.getKey().toString(), member.getValue().key);
            }
        }
        return yaml.saveToString();
    }

    /**
     * The clans of clans.yml. A clan with a name or a tag not valid (or taken) is left out, and so
     * is a member already in another clan; a clan without a leader gets its first officer, else its
     * first member, as leader.
     */
    static ClanBook fromYaml(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        ClanBook book = new ClanBook();
        ConfigurationSection all = yaml.getConfigurationSection("clans");
        if (all == null) {
            return book;
        }
        for (String key : all.getKeys(false)) {
            ConfigurationSection section = all.getConfigurationSection(key);
            if (section == null) {
                book.leftOut.add("clan " + key);
                continue;
            }
            String name = section.getString("nom", "");
            String tag = section.getString("tag", "");
            if (book.checkName(name, null) != null || book.checkTag(tag, null) != null) {
                book.leftOut.add("clan " + key);
                continue;
            }
            Clan clan = new Clan(name, tag, section.getLong("cree", 0L));
            ConfigurationSection members = section.getConfigurationSection("membres");
            if (members != null) {
                for (String id : members.getKeys(false)) {
                    UUID player;
                    try {
                        player = UUID.fromString(id);
                    } catch (IllegalArgumentException e) {
                        book.leftOut.add("member " + id + " of " + key);
                        continue;
                    }
                    Role role = Role.of(members.getString(id, ""));
                    if (book.byPlayer.containsKey(player)) {
                        book.leftOut.add("member " + id + " of " + key + ", already in another clan");
                    } else {
                        // a second leader is an officer
                        clan.members.put(player, role == null ? Role.MEMBER : role == Role.LEADER && clan.leader() != null ? Role.OFFICER : role);
                    }
                }
            }
            if (clan.size() == 0) {
                continue;
            }
            if (clan.leader() == null) {
                List<UUID> officers = clan.members(Role.OFFICER);
                clan.members.put(officers.isEmpty() ? clan.members.keySet().iterator().next() : officers.get(0), Role.LEADER);
            }
            book.clans.put(key(name), clan);
            for (UUID member : clan.members.keySet()) {
                book.byPlayer.put(member, clan);
            }
        }
        return book;
    }
}
