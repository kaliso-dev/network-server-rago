package gg.rago.lobby;

import gg.rago.lobby.api.Challenge;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * /challenges: the challenges of Bed Wars Challenges (the analysis of 5/12), each with what it asks,
 * its title and whether the player did it; a click on one done wears its title, on the title of all
 * of them once every one is done. Play opens the Bedwars Modes, where the mode is. Main thread only.
 */
final class ChallengesMenu {

    private static final int INFO_SLOT = 4;
    private static final int MASTER_SLOT = 40;
    private static final int BACK_SLOT = 49;
    private static final int PLAY_SLOT = 50;
    /** The challenges a row holds. */
    private static final int ROW = 7;
    /** A mode of Bed Wars Challenges: Play opens its category. */
    static final String MODE = "bedwars-challenges-1v1";

    private final Profiles profiles;
    private ClickMenu.Action back;
    private ClickMenu.Action play;

    ChallengesMenu(Profiles profiles) {
        this.profiles = profiles;
    }

    /** The "Go back" of the menu (to the titles), or null for none. */
    void setBack(ClickMenu.Action back) {
        this.back = back;
    }

    /** What Play does (the Bedwars Modes), or null for no Play. */
    void setPlay(ClickMenu.Action play) {
        this.play = play;
    }

    /**
     * The slot of the n-th of {@code count} challenges (from 0): rows of seven from the third row of
     * the menu, a row of space under the name tag as in /titles, each row centred.
     */
    static int slot(int index, int count) {
        int row = index / ROW;
        int inRow = Math.min(ROW, count - row * ROW);
        return 9 * (2 + row) + 1 + (ROW - inRow) / 2 + index % ROW;
    }

    void open(Player player) {
        Titles titles = profiles.server().titles();
        PlayerStats profile = profiles.of(player);
        String choice = profile.titleChoice();
        Titles.Title worn = titles.worn(profile);
        int done = Challenge.countDone(profile.challenges());
        int count = Challenge.values().length;
        ClickMenu menu = new ClickMenu(6, "Challenges");
        menu.set(INFO_SLOT, ClickMenu.item(Material.BED, 0, ChatColor.GOLD + "Bed Wars Challenges", info(done, worn)), null);
        for (int i = 0; i < count; i++) {
            final Challenge challenge = Challenge.values()[i];
            final String key = Titles.CHALLENGE + challenge.id;
            boolean has = profile.challenges().contains(challenge.id);
            boolean wearing = has && key.equals(choice) && titles.on();
            List<String> lore = lore(challenge, has, wearing, titles.on());
            ItemStack item = ClickMenu.item(challenge.icon, 0, (has ? ChatColor.GREEN : ChatColor.YELLOW) + challenge.displayName, lore);
            menu.set(slot(i, count), wearing ? ClickMenu.glow(item) : item, (p, right) -> wear(p, key, has));
        }
        final String masterKey = Titles.CHALLENGE + Challenge.MASTER_ID;
        boolean master = done == count;
        boolean wearingMaster = master && masterKey.equals(choice) && titles.on();
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Do every challenge: the title");
        lore.add(ChatColor.GRAY + "of all of them.");
        lore.add("");
        lore.add("Title: " + Titles.challengeText(Challenge.MASTER_ID));
        lore.add("Done: " + ChatColor.GREEN + done + ChatColor.GRAY + "/" + count + " " + ProfileMenu.bar(done / (float) count));
        lore.add("");
        lore.add(status(master, wearingMaster, titles.on()));
        ItemStack star = ClickMenu.item(Material.NETHER_STAR, 0, (master ? ChatColor.LIGHT_PURPLE : ChatColor.GRAY)
                + Challenge.MASTER_TITLE, lore);
        menu.set(MASTER_SLOT, wearingMaster ? ClickMenu.glow(star) : star, (p, right) -> wear(p, masterKey, master));
        if (back != null) {
            menu.set(BACK_SLOT, ClickMenu.back("Titles"), back);
        }
        if (play != null) {
            menu.set(PLAY_SLOT, ClickMenu.item(Material.IRON_SWORD, 0, ChatColor.GREEN + "Play", listOf(
                    "Bed Wars Challenges 1v1 or", "2v2, in the Bedwars Modes.", "", Brand.ACCENT + "Click to play")), play);
        }
        menu.open(player);
    }

    /** Wears the title of this choice if the player has it; else they hear how to earn it. */
    private void wear(Player player, String key, boolean has) {
        profiles.setTitle(player, key);
        if (has) {
            open(player);
        }
    }

    /** What the mode is, how far the player is, and the title they wear. */
    static List<String> info(int done, Titles.Title worn) {
        List<String> lore = new ArrayList<>();
        lore.add("Play Bed Wars Challenges (the");
        lore.add("Bedwars Modes): choose a");
        lore.add("challenge in the menu of the");
        lore.add("countdown, keep it and win,");
        lore.add("still standing at the end:");
        lore.add("its title is yours for good.");
        lore.add("");
        lore.add("Done: " + ChatColor.GREEN + done + ChatColor.GRAY + "/" + Challenge.values().length);
        lore.add("You wear: " + (worn == null ? ChatColor.DARK_GRAY + "no title" : worn.text()));
        return lore;
    }

    /** What a challenge asks, its title, and whether it is done (and worn). */
    static List<String> lore(Challenge challenge, boolean has, boolean wearing, boolean titlesOn) {
        List<String> lore = new ArrayList<>();
        for (String line : challenge.description) {
            lore.add(ChatColor.GRAY + line);
        }
        lore.add("");
        lore.add("Title: " + Titles.challengeText(challenge.id));
        lore.add(has ? ChatColor.GREEN + "Done" : ChatColor.RED + "Not done yet");
        lore.add("");
        lore.add(status(has, wearing, titlesOn));
        return lore;
    }

    private static String status(boolean has, boolean wearing, boolean titlesOn) {
        if (!has) {
            return ChatColor.DARK_GRAY + "Win a game with it to earn it";
        }
        if (!titlesOn) {
            return ChatColor.DARK_GRAY + "No titles on this server";
        }
        return wearing ? ChatColor.GREEN + "You wear its title" : Brand.ACCENT + "Click to wear its title";
    }

    private static List<String> listOf(String... lines) {
        List<String> list = new ArrayList<>();
        for (String line : lines) {
            list.add(line);
        }
        return list;
    }
}
