package gg.rago.lobby;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One player's stats, mode by mode, and their profile: Rago Points, ranks, cosmetics, friends,
 * settings and daily reward. Main thread only.
 */
final class PlayerStats {

    private final UUID id;
    private String name;
    private final Map<String, ModeStats> modes = new LinkedHashMap<>();
    /**
     * The modes in the totals (every mode together: the leaderboards, the stats NPC, the head of
     * the stats): all but those of a category out of the stats (stats: false, FUN PRACTICE: Abel,
     * 29/11). Their games stay recorded, mode by mode.
     */
    private java.util.function.Predicate<String> inTotals = mode -> true;
    /** Network XP, every mode together (see {@link NetworkLevel}). */
    private int xp;
    /**
     * The XP earned on a day ("2026-11-22") and in a week ("2026-W47"), for the leaderboards of the
     * day and of the week of the selector: 0 on another day or week. The month follows.
     */
    private String xpDay = "";
    private int dayXp;
    private String xpWeek = "";
    private int weekXp;
    /** The same in a month ("2026-12"), counted since the update that brought it. */
    private String xpMonth = "";
    private int monthXp;
    /** Rago Points, the money of the shop. */
    private int points;
    /** The rank the staff gave (/rank set), or null. */
    private String rank;
    private final Set<String> boughtRanks = new LinkedHashSet<>();
    private final Set<String> cosmetics = new LinkedHashSet<>();
    /** The cosmetic equipped of each type, by the id of the type. */
    private final Map<String, String> equipped = new HashMap<>();
    private final Set<UUID> friends = new LinkedHashSet<>();
    private MessageSetting messages = MessageSetting.ALL;
    private boolean partyInvites = true;
    private boolean friendRequests = true;
    private boolean duelRequests = true;
    /** The Speed of the lobby (PREMIUM): 0 for none, else the level of the effect, 1 to 3. */
    private int lobbySpeed;
    /** Back in the queue of the same mode after each game, without a click (/settings). */
    private boolean autoRequeue;
    /** The highest ping of an opponent in the queues not ranked (/settings): {@link OpponentPing#ANY} for any. */
    private int maxPing = OpponentPing.ANY;
    /** After a 1v1 not ranked, the rematch starts on its own when the opponent has it on too (/settings). */
    private boolean autoRematch;
    /** The modes the player came back from last, the last first, each once: {@link #MAX_RECENT} at most. */
    private final List<String> recentModes = new ArrayList<>();
    /** The tier reached of each achievement (by its id), from 1 to 5: kept by a reset of the stats. */
    private final Map<String, Integer> achievements = new LinkedHashMap<>();
    /** The day the achievements first looked at the player's stats ("" never): the tiers of before gave no Rago Points. */
    private String achievementsSince = "";
    /**
     * The ids of the challenges of Bed Wars Challenges the player has done
     * ({@link gg.rago.lobby.api.Challenge}), in the order done: kept by a reset of the stats.
     */
    private final Set<String> challenges = new LinkedHashSet<>();
    /** The time of day the player sees, in the lobby and in games (/settings). */
    private TimeOfDay timeOfDay = TimeOfDay.DAY;
    /** /fly on: the player flies in the lobby, back from a game or the next time they come. */
    private boolean lobbyFly;
    /** The gadget of the hotbar (the name of its HotbarItem), null for the teleport stick. */
    private String gadget;
    /** The day the daily reward was last claimed ("" never), and the days in a row. */
    private String dailyDay = "";
    private int dailyStreak;
    /** The colour of name and the badge chosen (/style): null for the rank's, "" for none. */
    private String colourChoice;
    private String badgeChoice;
    private String plusChoice;
    /** The title worn (/titles): null for the best, the key of a title, or {@link Titles#NONE}. */
    private String titleChoice;
    /**
     * The XP boosters waiting (bought, x3), the free ones of PREMIUM waiting (x2), the time left of
     * the one running and what it multiplies by, the day of the last free one; the coin boosters
     * waiting and the time left of the one running.
     */
    private int boosters;
    private int dailyBoosters;
    private long boosterLeftMs;
    private double boosterRate;
    private String boosterDay;
    private int coinBoosters;
    private long coinBoosterLeftMs;
    /** What shows above the name (an id of {@link HeadLines.Shown}, null for the default: the Network level), and the custom message. */
    private String headLine;
    private String headMessage;
    /** The name the player plays under (/nick), or null. */
    private String nick;
    /** Their skin at their last join, for the podiums, or null. */
    private Skin skin;
    /** The highest Network level whose rewards the player got. */
    private int rewardsLevel;
    /** The day and the week of the quests' progress, and the progress of each quest by its key. */
    private String questDay = "";
    private String questWeek = "";
    private final Map<String, Integer> quests = new LinkedHashMap<>();
    /** The ranked seasons that ended, by number: the best ELO reached, its division, rewarded or not. */
    private final Map<Integer, SeasonResult> seasons = new java.util.TreeMap<>();
    /** The ranked games of the last days, the oldest first ({@link #MAX_RANKED_GAMES} at most), for {@link EloRefunds}. */
    private final List<RankedGame> rankedGames = new ArrayList<>();
    /** The ELO given back while the player was away, and in how many games: told at their next arrival. */
    private int refundToTell;
    private int refundGamesToTell;

    /** The ranked games a profile keeps at most. */
    static final int MAX_RANKED_GAMES = 100;

    /**
     * A ranked game that moved the player's ELO: when, the mode, the season, the ELO it moved
     * (below 0: a loss) and the players of the other team; refunded once {@link EloRefunds} gave
     * back the ELO it took (an opponent banned for cheating).
     */
    static final class RankedGame {
        final long when;
        final String mode;
        final int season;
        final int change;
        final List<UUID> opponents;
        boolean refunded;

        RankedGame(long when, String mode, int season, int change, java.util.Collection<UUID> opponents, boolean refunded) {
            this.when = when;
            this.mode = mode;
            this.season = season;
            this.change = change;
            this.opponents = Collections.unmodifiableList(new ArrayList<>(new LinkedHashSet<>(opponents)));
            this.refunded = refunded;
        }
    }

    /** A ranked season that ended: the best ELO of the player in any ranked mode, and its division. */
    static final class SeasonResult {
        final int elo;
        final String division;
        /** True once its Rago Points were given (at the next arrival). */
        boolean rewarded;
        /**
         * The best ELO of the season in each mode (by mode id) above 0, for the Hall of Fame; empty
         * for a season that ended before it was kept.
         */
        final Map<String, Integer> peaks;

        SeasonResult(int elo, String division, boolean rewarded) {
            this(elo, division, rewarded, Collections.<String, Integer>emptyMap());
        }

        SeasonResult(int elo, String division, boolean rewarded, Map<String, Integer> peaks) {
            this.elo = elo;
            this.division = division;
            this.rewarded = rewarded;
            Map<String, Integer> kept = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> peak : peaks.entrySet()) {
                if (peak.getKey() != null && !peak.getKey().isEmpty() && peak.getValue() != null && peak.getValue() > 0) {
                    kept.put(peak.getKey(), peak.getValue());
                }
            }
            this.peaks = Collections.unmodifiableMap(kept);
        }

        /** The best ELO of the season in these modes (those sharing an ELO), 0 if none was kept. */
        int peak(List<String> modes) {
            int best = 0;
            for (String mode : modes) {
                Integer peak = peaks.get(mode);
                best = peak == null ? best : Math.max(best, peak);
            }
            return best;
        }
    }

    /** Who may send this player private messages. */
    /** The time of day a player sees: the server's noon, a sunset or the night (their own sky only). */
    enum TimeOfDay {
        DAY("jour", "Day", -1L),
        SUNSET("coucher", "Sunset", 12500L),
        NIGHT("nuit", "Night", 18000L);

        private final String id;
        private final String label;
        private final long ticks;

        TimeOfDay(String id, String label, long ticks) {
            this.id = id;
            this.label = label;
            this.ticks = ticks;
        }

        String id() {
            return id;
        }

        String label() {
            return label;
        }

        /** The time of the player's sky in ticks, or -1 for the server's own. */
        long ticks() {
            return ticks;
        }

        TimeOfDay next() {
            return values()[(ordinal() + 1) % values().length];
        }

        static TimeOfDay of(String id) {
            for (TimeOfDay time : values()) {
                if (time.id.equals(id)) {
                    return time;
                }
            }
            return DAY;
        }
    }

    enum MessageSetting {
        ALL("all", "Everyone"), FRIENDS("friends", "Friends only"), NONE("none", "Nobody");

        private final String id;
        private final String label;

        MessageSetting(String id, String label) {
            this.id = id;
            this.label = label;
        }

        String id() {
            return id;
        }

        String label() {
            return label;
        }

        MessageSetting next() {
            return values()[(ordinal() + 1) % values().length];
        }

        static MessageSetting of(String id) {
            for (MessageSetting setting : values()) {
                if (setting.id.equals(id)) {
                    return setting;
                }
            }
            return ALL;
        }
    }

    PlayerStats(UUID id, String name) {
        this.id = id;
        this.name = name == null ? "?" : name;
    }

    UUID id() {
        return id;
    }

    /** The last name seen. */
    String name() {
        return name;
    }

    /** True if the name changed. */
    boolean rename(String newName) {
        if (newName == null || newName.equals(name)) {
            return false;
        }
        name = newName;
        return true;
    }

    int xp() {
        return xp;
    }

    void addXp(int gained) {
        xp = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, (long) xp + gained));
    }

    /** XP earned (a game, a kill, a training) on this day of this week: counted in its day and its week too. */
    void earnXp(int gained, String day, String week) {
        addXp(gained);
        if (gained <= 0) {
            return;
        }
        if (!day.equals(xpDay)) {
            xpDay = day;
            dayXp = 0;
        }
        if (!week.equals(xpWeek)) {
            xpWeek = week;
            weekXp = 0;
        }
        String month = StatsPeriod.monthOf(day);
        if (!month.equals(xpMonth)) {
            xpMonth = month;
            monthXp = 0;
        }
        dayXp = (int) Math.min(Integer.MAX_VALUE, (long) dayXp + gained);
        weekXp = (int) Math.min(Integer.MAX_VALUE, (long) weekXp + gained);
        monthXp = (int) Math.min(Integer.MAX_VALUE, (long) monthXp + gained);
    }

    /** The XP earned over the day, the week or the month; for {@link StatsPeriod#ALL}, all the XP. */
    int xp(StatsPeriod period, String day, String week) {
        switch (period) {
            case DAY:
                return day.equals(xpDay) ? dayXp : 0;
            case WEEK:
                return week.equals(xpWeek) ? weekXp : 0;
            case MONTH:
                return !xpMonth.isEmpty() && xpMonth.equals(StatsPeriod.monthOf(day)) ? monthXp : 0;
            default:
                return xp;
        }
    }

    /** The day and the week of the XP earned, and how much in each, as in the file. */
    String xpDay() {
        return xpDay;
    }

    int dayXp() {
        return dayXp;
    }

    String xpWeek() {
        return xpWeek;
    }

    int weekXp() {
        return weekXp;
    }

    String xpMonth() {
        return xpMonth;
    }

    int monthXp() {
        return monthXp;
    }

    /**
     * The stats back to nothing: the Network XP (so the level), of all time, of the day, of the week
     * and of the month, and every mode (wins, kills, ELO, streaks, records of each period). The rest
     * of the profile stays: the Rago Points, the ranks, the cosmetics, the friends, the settings,
     * the quests, the seasons that ended. True if there was something to reset.
     */
    boolean resetStats() {
        boolean any = xp != 0 || dayXp != 0 || weekXp != 0 || monthXp != 0 || !modes.isEmpty();
        xp = 0;
        xpDay = "";
        dayXp = 0;
        xpWeek = "";
        weekXp = 0;
        xpMonth = "";
        monthXp = 0;
        modes.clear();
        return any;
    }

    /** From the file: the XP earned on this day and in this week. */
    void setPeriodXp(String day, int onDay, String week, int inWeek) {
        xpDay = day == null ? "" : day;
        dayXp = Math.max(0, onDay);
        xpWeek = week == null ? "" : week;
        weekXp = Math.max(0, inWeek);
    }

    /** From the file: the XP earned in this month. */
    void setMonthXp(String month, int inMonth) {
        xpMonth = month == null ? "" : month;
        monthXp = Math.max(0, inMonth);
    }

    int points() {
        return points;
    }

    /** Adds (or with a negative amount, takes) Rago Points; never below 0. */
    void addPoints(int amount) {
        points = (int) Math.min(ServerSettings.MAX_POINTS, Math.max(0L, (long) points + amount));
    }

    String rank() {
        return rank;
    }

    void setRank(String rank) {
        this.rank = rank;
    }

    Set<String> boughtRanks() {
        return boughtRanks;
    }

    Set<String> cosmetics() {
        return cosmetics;
    }

    /** The id of the cosmetic of this type the player equipped, or null. */
    String equipped(Cosmetic.Type type) {
        return equipped.get(type.id());
    }

    /** Equips this cosmetic of the type, or takes it off with null. */
    void equip(Cosmetic.Type type, String cosmeticId) {
        if (cosmeticId == null) {
            equipped.remove(type.id());
        } else {
            equipped.put(type.id(), cosmeticId);
        }
    }

    Set<UUID> friends() {
        return friends;
    }

    MessageSetting messages() {
        return messages;
    }

    void setMessages(MessageSetting messages) {
        this.messages = messages;
    }

    boolean partyInvites() {
        return partyInvites;
    }

    void setPartyInvites(boolean partyInvites) {
        this.partyInvites = partyInvites;
    }

    boolean friendRequests() {
        return friendRequests;
    }

    void setFriendRequests(boolean friendRequests) {
        this.friendRequests = friendRequests;
    }

    boolean duelRequests() {
        return duelRequests;
    }

    void setDuelRequests(boolean duelRequests) {
        this.duelRequests = duelRequests;
    }

    int lobbySpeed() {
        return lobbySpeed;
    }

    boolean autoRequeue() {
        return autoRequeue;
    }

    void setAutoRequeue(boolean autoRequeue) {
        this.autoRequeue = autoRequeue;
    }

    int maxPing() {
        return maxPing;
    }

    /** A value not on {@link OpponentPing#STEPS} (a file edited by hand): any ping. */
    void setMaxPing(int maxPing) {
        this.maxPing = OpponentPing.of(maxPing);
    }

    boolean autoRematch() {
        return autoRematch;
    }

    /** The tier reached of this achievement: 0 for none. */
    int achievement(String id) {
        Integer tier = achievements.get(id);
        return tier == null ? 0 : tier;
    }

    /** The tier reached of each achievement, by its id. */
    Map<String, Integer> achievements() {
        return Collections.unmodifiableMap(achievements);
    }

    /** The tier reached of an achievement: from 1 to 5 (0 forgets it). */
    void setAchievement(String id, int tier) {
        if (id == null || id.isEmpty()) {
            return;
        }
        if (tier <= 0) {
            achievements.remove(id);
        } else {
            achievements.put(id, Math.min(Achievements.TIERS, tier));
        }
    }

    String achievementsSince() {
        return achievementsSince;
    }

    void setAchievementsSince(String day) {
        this.achievementsSince = day == null ? "" : day;
    }

    /** The ids of the challenges of Bed Wars Challenges done, in the order done. */
    Set<String> challenges() {
        return Collections.unmodifiableSet(challenges);
    }

    /** The player did this challenge (its id): true if it is new to them. */
    boolean completeChallenge(String id) {
        return id != null && !id.isEmpty() && challenges.add(id);
    }

    /** The recent modes kept, at most: more than the compass shows, for the modes closed since. */
    static final int MAX_RECENT = 5;

    /** The modes the player came back from last (their ids), the last first. */
    List<String> recentModes() {
        return Collections.unmodifiableList(recentModes);
    }

    /** The player is back from a game of this mode: the first of their recent modes. */
    void played(String modeId) {
        if (modeId == null || modeId.isEmpty()) {
            return;
        }
        recentModes.remove(modeId);
        recentModes.add(0, modeId);
        while (recentModes.size() > MAX_RECENT) {
            recentModes.remove(recentModes.size() - 1);
        }
    }

    /** The recent modes read from the file: each once, {@link #MAX_RECENT} at most. */
    void setRecentModes(List<String> modeIds) {
        recentModes.clear();
        for (String id : modeIds) {
            if (recentModes.size() < MAX_RECENT && id != null && !id.isEmpty() && !recentModes.contains(id)) {
                recentModes.add(id);
            }
        }
    }

    void setAutoRematch(boolean autoRematch) {
        this.autoRematch = autoRematch;
    }

    TimeOfDay timeOfDay() {
        return timeOfDay;
    }

    boolean lobbyFly() {
        return lobbyFly;
    }

    void setLobbyFly(boolean lobbyFly) {
        this.lobbyFly = lobbyFly;
    }

    void setTimeOfDay(TimeOfDay timeOfDay) {
        this.timeOfDay = timeOfDay == null ? TimeOfDay.DAY : timeOfDay;
    }

    String gadget() {
        return gadget;
    }

    void setGadget(String gadget) {
        this.gadget = gadget;
    }

    void setLobbySpeed(int lobbySpeed) {
        this.lobbySpeed = Math.max(0, Math.min(RagoLobby.MAX_LOBBY_SPEED, lobbySpeed));
    }

    String dailyDay() {
        return dailyDay;
    }

    int dailyStreak() {
        return dailyStreak;
    }

    void setDaily(String day, int streak) {
        this.dailyDay = day == null ? "" : day;
        this.dailyStreak = Math.max(0, streak);
    }

    /** The id of the colour of name chosen: null for the one of the rank, "" for the plain colour of the rank. */
    String colourChoice() {
        return colourChoice;
    }

    /** The id of the badge chosen: null for the one of the rank, "" for none. */
    String badgeChoice() {
        return badgeChoice;
    }

    int boosters() {
        return boosters;
    }

    void setBoosters(int boosters) {
        this.boosters = Math.max(0, boosters);
    }

    /** The free XP boosters of PREMIUM waiting (x2). */
    int dailyBoosters() {
        return dailyBoosters;
    }

    void setDailyBoosters(int dailyBoosters) {
        this.dailyBoosters = Math.max(0, dailyBoosters);
    }

    /** What the XP booster running multiplies the XP by (0 when unknown: an old one, x2). */
    double boosterRate() {
        return boosterRate;
    }

    void setBoosterRate(double boosterRate) {
        this.boosterRate = Math.max(0, boosterRate);
    }

    /** The coin boosters waiting. */
    int coinBoosters() {
        return coinBoosters;
    }

    void setCoinBoosters(int coinBoosters) {
        this.coinBoosters = Math.max(0, coinBoosters);
    }

    /** The play time left of the coin booster running, 0 without one. */
    long coinBoosterLeftMs() {
        return coinBoosterLeftMs;
    }

    void setCoinBoosterLeftMs(long coinBoosterLeftMs) {
        this.coinBoosterLeftMs = Math.max(0, coinBoosterLeftMs);
    }

    /** The play time left of the XP booster running, 0 without one. */
    long boosterLeftMs() {
        return boosterLeftMs;
    }

    void setBoosterLeftMs(long boosterLeftMs) {
        this.boosterLeftMs = Math.max(0, boosterLeftMs);
    }

    /** The day ("2026-11-10") of the last free booster of PREMIUM, or null. */
    String boosterDay() {
        return boosterDay;
    }

    void setBoosterDay(String boosterDay) {
        this.boosterDay = boosterDay;
    }

    /** The id of the colour of + chosen: null or "" for the white +. */
    String plusChoice() {
        return plusChoice;
    }

    /** The id chosen of this kind of style (see the getters). */
    String choice(NameStyle.Kind kind) {
        return kind == NameStyle.Kind.COLOUR ? colourChoice : kind == NameStyle.Kind.BADGE ? badgeChoice : plusChoice;
    }

    void choose(NameStyle.Kind kind, String id) {
        if (kind == NameStyle.Kind.COLOUR) {
            colourChoice = id;
        } else if (kind == NameStyle.Kind.BADGE) {
            badgeChoice = id;
        } else {
            plusChoice = id;
        }
    }

    /** The title worn: null for the best, the key of a title, or {@link Titles#NONE}. */
    String titleChoice() {
        return titleChoice;
    }

    void setTitleChoice(String titleChoice) {
        this.titleChoice = titleChoice == null || titleChoice.isEmpty() ? null : titleChoice;
    }

    String headLine() {
        return headLine;
    }

    void setHeadLine(String headLine) {
        this.headLine = headLine;
    }

    String headMessage() {
        return headMessage;
    }

    void setHeadMessage(String headMessage) {
        this.headMessage = headMessage == null || headMessage.isEmpty() ? null : headMessage;
    }

    /** The name the player plays under, or null. */
    String nick() {
        return nick;
    }

    void setNick(String nick) {
        this.nick = nick == null || nick.isEmpty() ? null : nick;
    }

    /** Their skin at their last join (or as Mojang gave it), or null. */
    Skin skin() {
        return skin;
    }

    void setSkin(Skin skin) {
        this.skin = skin;
    }

    int rewardsLevel() {
        return rewardsLevel;
    }

    void setRewardsLevel(int level) {
        rewardsLevel = Math.max(0, level);
    }

    String questDay() {
        return questDay;
    }

    String questWeek() {
        return questWeek;
    }

    /** A new day forgets the progress of the daily quests, a new week that of the weekly ones. */
    void newQuestPeriod(String day, String week) {
        if (!day.equals(questDay)) {
            quests.keySet().removeIf(key -> key.startsWith("d:"));
            questDay = day;
        }
        if (!week.equals(questWeek)) {
            quests.keySet().removeIf(key -> key.startsWith("w:"));
            questWeek = week;
        }
    }

    /** As read from a file: the day and the week the progress is of. */
    void setQuestPeriod(String day, String week) {
        questDay = day == null ? "" : day;
        questWeek = week == null ? "" : week;
    }

    int questProgress(String key) {
        Integer progress = quests.get(key);
        return progress == null ? 0 : progress;
    }

    void setQuestProgress(String key, int progress) {
        if (progress <= 0) {
            quests.remove(key);
        } else {
            quests.put(key, progress);
        }
    }

    Map<String, Integer> quests() {
        return Collections.unmodifiableMap(quests);
    }

    /** The modes in the totals from now on (see {@link #inTotals}). */
    void setInTotals(java.util.function.Predicate<String> inTotals) {
        this.inTotals = inTotals;
    }

    /** The stats of the modes in the totals. */
    private List<ModeStats> totalled() {
        List<ModeStats> totalled = new ArrayList<>();
        for (Map.Entry<String, ModeStats> entry : modes.entrySet()) {
            if (inTotals.test(entry.getKey())) {
                totalled.add(entry.getValue());
            }
        }
        return totalled;
    }

    /** The stats of this mode, or null if the player never played it. */
    ModeStats mode(String modeId) {
        return modes.get(modeId);
    }

    /** The final kills of the player, every mode together. */
    int finalKills() {
        int total = 0;
        for (ModeStats mode : totalled()) {
            total += mode.finalKills;
        }
        return total;
    }

    /** The final deaths of the player (out of a Bed Wars game, the bed gone), every mode together. */
    int finalDeaths() {
        int total = 0;
        for (ModeStats mode : totalled()) {
            total += mode.finalDeaths;
        }
        return total;
    }

    /** The games played (won or lost), every mode together. */
    int games() {
        int total = 0;
        for (ModeStats mode : totalled()) {
            total += mode.games();
        }
        return total;
    }

    /** The beds the player broke, every mode together. */
    int beds() {
        int total = 0;
        for (ModeStats mode : totalled()) {
            total += mode.beds;
        }
        return total;
    }

    ModeStats modeOrNew(String modeId) {
        ModeStats stats = modes.get(modeId);
        if (stats == null) {
            stats = new ModeStats();
            modes.put(modeId, stats);
        }
        return stats;
    }

    Map<String, ModeStats> modes() {
        return Collections.unmodifiableMap(modes);
    }

    /** The seasons that ended, the oldest first. */
    Map<Integer, SeasonResult> seasons() {
        return seasons;
    }

    /** The ranked games kept, the oldest first. */
    List<RankedGame> rankedGames() {
        return Collections.unmodifiableList(rankedGames);
    }

    /**
     * Keeps a ranked game (in the order played), then forgets the games played before oldest, and the
     * oldest beyond {@link #MAX_RANKED_GAMES}.
     */
    void addRankedGame(RankedGame game, long oldest) {
        if (game != null && game.mode != null && !game.mode.isEmpty()) {
            rankedGames.add(game);
        }
        forgetRankedGames(oldest);
    }

    /** Forgets the ranked games played before oldest, and the oldest beyond {@link #MAX_RANKED_GAMES}. */
    void forgetRankedGames(long oldest) {
        rankedGames.removeIf(game -> game.when < oldest);
        while (rankedGames.size() > MAX_RANKED_GAMES) {
            rankedGames.remove(0);
        }
    }

    /** The ELO given back while the player was away, still to tell them (0: none). */
    int refundToTell() {
        return refundToTell;
    }

    int refundGamesToTell() {
        return refundGamesToTell;
    }

    /** More ELO given back while the player was away, in this many games. */
    void addRefundToTell(int elo, int games) {
        refundToTell = Math.max(0, refundToTell + Math.max(0, elo));
        refundGamesToTell = Math.max(0, refundGamesToTell + Math.max(0, games));
    }

    /** The ELO given back was told: forgets it. */
    void clearRefundToTell() {
        refundToTell = 0;
        refundGamesToTell = 0;
    }

    /** Wins of one mode, or of every mode when modeId is null. */
    int wins(StatsPeriod period, String modeId, String day, String week) {
        int total = 0;
        for (Map.Entry<String, ModeStats> entry : modes.entrySet()) {
            if (modeId == null ? inTotals.test(entry.getKey()) : modeId.equals(entry.getKey())) {
                total += entry.getValue().wins(period, day, week);
            }
        }
        return total;
    }

    int games(StatsPeriod period, String modeId, String day, String week) {
        int total = 0;
        for (Map.Entry<String, ModeStats> entry : modes.entrySet()) {
            if (modeId == null ? inTotals.test(entry.getKey()) : modeId.equals(entry.getKey())) {
                total += entry.getValue().games(period, day, week);
            }
        }
        return total;
    }

    /** The longest run of wins, in one mode or in any. */
    int best(StatsPeriod period, String modeId, String day, String week) {
        int best = 0;
        for (Map.Entry<String, ModeStats> entry : modes.entrySet()) {
            if (modeId == null ? inTotals.test(entry.getKey()) : modeId.equals(entry.getKey())) {
                best = Math.max(best, entry.getValue().best(period, day, week));
            }
        }
        return best;
    }

    /** Kills of one mode, or of every mode when modeId is null. */
    int kills(StatsPeriod period, String modeId, String day, String week) {
        int total = 0;
        for (Map.Entry<String, ModeStats> entry : modes.entrySet()) {
            if (modeId == null ? inTotals.test(entry.getKey()) : modeId.equals(entry.getKey())) {
                total += entry.getValue().kills(period, day, week);
            }
        }
        return total;
    }

    int deaths() {
        int total = 0;
        for (ModeStats stats : totalled()) {
            total += stats.deaths;
        }
        return total;
    }

    int losses() {
        int total = 0;
        for (ModeStats stats : totalled()) {
            total += stats.losses;
        }
        return total;
    }

    /** The losses over a period, every mode together. */
    int losses(StatsPeriod period, String day, String week) {
        int total = 0;
        for (ModeStats stats : totalled()) {
            total += stats.losses(period, day, week);
        }
        return total;
    }

    /** The final kills over a period, every mode together. */
    int finalKills(StatsPeriod period, String day, String week) {
        int total = 0;
        for (ModeStats stats : totalled()) {
            total += stats.finalKills(period, day, week);
        }
        return total;
    }

    /** The final deaths over a period, every mode together. */
    int finalDeaths(StatsPeriod period, String day, String week) {
        int total = 0;
        for (ModeStats stats : totalled()) {
            total += stats.finalDeaths(period, day, week);
        }
        return total;
    }
}
