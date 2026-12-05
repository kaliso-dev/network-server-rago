package gg.rago.lobby.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;

/**
 * A challenge of Bed Wars Challenges (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »):
 * a handicap a player takes on for one game of the mode, chosen in a menu during the countdown.
 * Won with it kept to the end (and still standing), it is done for good and its title is the
 * player's, worn as the titles of the modes (/titles, /challenges); every one of them done, the
 * title of {@link #MASTER_TITLE} too. The game plugin enforces each one, the lobby keeps who did
 * which ({@link LobbyService#challengeCompleted}). Our own list (choix de Claude), on the rules of
 * Ranked Bedwars.
 */
public enum Challenge {

    NO_ARMOUR("no-armour", "No Armour", "Unarmoured", Material.LEATHER_CHESTPLATE,
            "No armour at all, not even", "leather: the shop sells you", "none."),
    WOOL_ONLY("wool-only", "Wool Only", "Wool Purist", Material.WOOL,
            "Wool is your only block: no", "clay, glass, end stone, wood,", "ladder or obsidian."),
    WOODEN_SWORD("wooden-sword", "Wooden Sword", "Woodsman", Material.WOOD_SWORD,
            "Your wooden sword to the end:", "no other sword."),
    NO_UTILITY("no-utility", "No Utility", "Old School", Material.FIREBALL,
            "No fireball, TNT, pearl, egg,", "tower, golden apple or any", "other utility."),
    NO_TOOLS("no-tools", "No Tools", "Bare Hands", Material.WOOD_PICKAXE,
            "No pickaxe, axe or shears:", "break in with your hands,", "TNT or fireballs."),
    OPEN_BED("open-bed", "Open Bed", "Bed Gambler", Material.BED,
            "Not one block of yours within", "4 blocks of your own bed."),
    IRON_AND_GOLD("iron-and-gold", "Iron and Gold", "Penny Pincher", Material.GOLD_INGOT,
            "Never take a diamond or an", "emerald: no upgrade, nothing", "paid with them."),
    NO_UPGRADES("no-upgrades", "No Upgrades", "Self-Made", Material.WORKBENCH,
            "You buy no team upgrade and", "no trap."),
    ONE_LIFE("one-life", "One Life", "Unkillable", Material.BONE,
            "Your first death is your last,", "bed or no bed."),
    SPEEDRUN("speedrun", "Speedrun", "Speedrunner", Material.WATCH,
            "Win within 10 minutes of the", "start.");

    /** The id of the title of every challenge done, after "challenge:" in /titles. */
    public static final String MASTER_ID = "master";
    public static final String MASTER_TITLE = "Challenge Master";
    /** The speedrun: won at most this many seconds after the start (as its description says). */
    public static final int SPEEDRUN_SECONDS = 600;
    /** The open bed: no block of the player within this many blocks of their bed, every way (as it says). */
    public static final int OPEN_BED_RADIUS = 4;

    /** The id kept in the stats of the lobby ("no-armour"). */
    public final String id;
    /** Its name in the menus ("No Armour"). */
    public final String displayName;
    /** The title it earns ("Unarmoured"). */
    public final String title;
    public final Material icon;
    /** What it asks, line by line (30 characters at most each). */
    public final List<String> description;

    Challenge(String id, String displayName, String title, Material icon, String... description) {
        this.id = id;
        this.displayName = displayName;
        this.title = title;
        this.icon = icon;
        this.description = Collections.unmodifiableList(new ArrayList<>(Arrays.asList(description)));
    }

    /** The challenge of this id, or null. */
    public static Challenge of(String id) {
        for (Challenge challenge : values()) {
            if (challenge.id.equals(id)) {
                return challenge;
            }
        }
        return null;
    }

    /** How many of these ids are those of challenges (the others not counted). */
    public static int countDone(Collection<String> ids) {
        int done = 0;
        for (Challenge challenge : values()) {
            if (ids != null && ids.contains(challenge.id)) {
                done++;
            }
        }
        return done;
    }

    /** True if these ids hold every challenge: the title of {@link #MASTER_TITLE}. */
    public static boolean allDone(Collection<String> ids) {
        return countDone(ids) == values().length;
    }
}
