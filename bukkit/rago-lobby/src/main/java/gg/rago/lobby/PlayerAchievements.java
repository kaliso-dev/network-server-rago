package gg.rago.lobby;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The achievements of the players ({@link Achievements}): the stats of the players online looked at
 * every few seconds, a tier reached told at once with its achievement points and its Rago Points,
 * and the menu of all of them (/achievements, and from the profile). Main thread only.
 */
final class PlayerAchievements {

    static final String TITLE = "Achievements";
    static final int ROWS = 6;
    /** The total of the player, above the achievements. */
    static final int SUMMARY_SLOT = 4;
    /** Go back to the profile, in the bottom row, a free row above. */
    static final int BACK_SLOT = 49;
    /** How often the stats of the players online are looked at, in seconds. */
    static final int CHECK_SECONDS = 5;
    /** The achievements side by side in each row, at most. */
    static final int PER_ROW = 7;

    private final StatsService stats;
    private final Predicate<String> ranked;
    private ClickMenu.Action back;

    PlayerAchievements(StatsService stats, Predicate<String> ranked) {
        this.stats = stats;
        this.ranked = ranked;
    }

    /** What Go back does (the profile); null: no button. */
    void setBack(ClickMenu.Action back) {
        this.back = back;
    }

    private Achievements.Context context(UUID player) {
        return new Achievements.Context(stats.book().level(player), ranked);
    }

    /**
     * The tiers the player's stats reach now: kept, told and rewarded. The first time, the tiers
     * already reached give their achievement points only, told in one line.
     */
    void check(Player player) {
        // before the files are read, a profile may be an empty one made in the meantime: never written then
        PlayerStats profile = stats.loaded() ? stats.book().get(player.getUniqueId()) : null;
        if (profile == null) {
            return;
        }
        boolean first = profile.achievementsSince().isEmpty();
        List<Achievements.Reached> reached = Achievements.reached(profile, context(player.getUniqueId()));
        if (reached.isEmpty() && !first) {
            return;
        }
        if (first) {
            profile.setAchievementsSince(StatsPeriod.dayKey(System.currentTimeMillis()));
        }
        int tiers = 0;
        int points = 0;
        for (Achievements.Reached each : reached) {
            profile.setAchievement(each.achievement.id(), each.to);
            tiers += each.to - each.from;
            points += each.points();
            if (!first) {
                int ragoPoints = each.points() * Achievements.RAGO_POINTS_PER_POINT;
                profile.addPoints(ragoPoints);
                player.sendMessage(unlocked(each, ragoPoints));
            }
        }
        if (first && tiers > 0) {
            player.sendMessage(Brand.ACCENT + "Achievements are here! " + ChatColor.GRAY + "You already reached " + ChatColor.WHITE
                    + tiers + ChatColor.GRAY + (tiers == 1 ? " tier" : " tiers") + " (" + ChatColor.YELLOW + points + " achievement points"
                    + ChatColor.GRAY + "): " + Brand.ACCENT + "/achievements");
        } else if (!first) {
            player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1.2f);
        }
        stats.save(profile);
    }

    /** "ACHIEVEMENT! Winner II: Win 50 games (+10 achievement points, +100 Rago Points)". */
    static String unlocked(Achievements.Reached reached, int ragoPoints) {
        return Brand.ACCENT + "" + ChatColor.BOLD + "ACHIEVEMENT! " + ChatColor.YELLOW + reached.achievement.title() + " "
                + Achievements.roman(reached.to) + ChatColor.GRAY + ": " + reached.achievement.goal(reached.to) + " (" + ChatColor.YELLOW
                + "+" + reached.points() + " achievement points" + ChatColor.GRAY + (ragoPoints > 0 ? ", " + ChatColor.GOLD + "+"
                + String.format(java.util.Locale.US, "%,d", ragoPoints) + " Rago Points" + ChatColor.GRAY : "") + ")";
    }

    /** The slot of the n-th of {@code count} achievements: seven a row from the second row, each row centred. */
    static int slotOf(int index, int count) {
        int row = index / PER_ROW;
        int inRow = Math.min(PER_ROW, count - row * PER_ROW);
        return 9 * (row + 1) + (9 - inRow) / 2 + index % PER_ROW;
    }

    void open(Player player) {
        check(player);
        PlayerStats profile = stats.book().profile(player.getUniqueId(), player.getName());
        Achievements.Context context = context(player.getUniqueId());
        ClickMenu menu = new ClickMenu(ROWS, TITLE);
        int points = Achievements.points(profile.achievements());
        menu.set(SUMMARY_SLOT, ClickMenu.item(Material.GOLD_INGOT, 0, ChatColor.YELLOW + "Your achievements", lines(
                ChatColor.GRAY + "Achievement points: " + ChatColor.YELLOW + points + ChatColor.GRAY + "/" + Achievements.maxPoints(),
                ChatColor.GRAY + "Tiers reached: " + ChatColor.WHITE + Achievements.tiers(profile.achievements()) + ChatColor.GRAY + "/"
                        + Achievements.Achievement.values().length * Achievements.TIERS,
                "",
                ChatColor.GRAY + "Each tier reached gives",
                ChatColor.GRAY + "achievement points and",
                ChatColor.GOLD + "Rago Points" + ChatColor.GRAY + " (10 a point).")), null);
        Achievements.Achievement[] all = Achievements.Achievement.values();
        for (int i = 0; i < all.length; i++) {
            menu.set(slotOf(i, all.length), icon(all[i], profile.achievement(all[i].id()), all[i].count(profile, context)), null);
        }
        if (back != null) {
            menu.set(BACK_SLOT, ClickMenu.back("My profile"), back);
        }
        menu.open(player);
    }

    /** An achievement: its tiers, the next one and how far the player is from it. */
    static ItemStack icon(Achievements.Achievement achievement, int tier, int count) {
        ChatColor colour = tier >= Achievements.TIERS ? ChatColor.GREEN : tier > 0 ? ChatColor.YELLOW : ChatColor.GRAY;
        ItemStack item = ClickMenu.item(achievement.icon(), 0, colour + achievement.title() + (tier > 0 ? " " + Achievements.roman(tier) : ""),
                lore(achievement, tier, count));
        return tier >= Achievements.TIERS ? ClickMenu.glow(item) : item;
    }

    /** The lines of {@link #icon}: every tier (reached or not), then the next one, how far, and what it gives. */
    static List<String> lore(Achievements.Achievement achievement, int tier, int count) {
        List<String> lore = new ArrayList<>();
        for (int t = 1; t <= Achievements.TIERS; t++) {
            boolean done = t <= tier;
            lore.add((done ? ChatColor.GREEN + "✔ " : ChatColor.DARK_GRAY + "✖ ") + (done ? ChatColor.GRAY : ChatColor.DARK_GRAY)
                    + Achievements.roman(t) + ": " + achievement.goal(t));
        }
        lore.add("");
        if (tier >= Achievements.TIERS) {
            lore.add(ChatColor.GREEN + "Every tier reached!");
        } else {
            int next = achievement.step(tier + 1);
            lore.add(ChatColor.GRAY + "Next: " + ChatColor.WHITE + achievement.goal(tier + 1));
            lore.add(ProfileMenu.bar(Math.min(1f, count / (float) next)) + ChatColor.GRAY + " "
                    + String.format(java.util.Locale.US, "%,d", Math.min(count, next)) + "/" + String.format(java.util.Locale.US, "%,d", next));
            int points = Achievements.pointsUpTo(tier + 1) - Achievements.pointsUpTo(tier);
            lore.add(ChatColor.GRAY + "Gives: " + ChatColor.YELLOW + "+" + points + " achievement points" + ChatColor.GRAY + ", "
                    + ChatColor.GOLD + "+" + points * Achievements.RAGO_POINTS_PER_POINT + " Rago Points");
        }
        return lore;
    }

    private static List<String> lines(String... lines) {
        List<String> list = new ArrayList<>();
        for (String line : lines) {
            list.add(line);
        }
        return list;
    }
}
