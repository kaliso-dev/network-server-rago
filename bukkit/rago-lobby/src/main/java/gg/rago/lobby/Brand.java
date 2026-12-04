package gg.rago.lobby;

import org.bukkit.ChatColor;

/**
 * The look of Rago Practice, the same everywhere (the README of the module, "Les couleurs du
 * serveur"). Abel, 4/12: "les couleur sont moche c'est du rouge et du blanc [...] toujours le rouge
 * pour la touche rago mais on garde une base clean comme hypixel". So a clean base as on Hypixel,
 * with red as the touch of Rago: light red for the word RAGO only (the name of the server, the RAGO
 * of its messages) and for an error; yellow for PRACTICE beside it, for what a player can do (a
 * click, a command, a link, the address) and for the party's lines (as on Hypixel); aqua for the
 * values in the messages (a number, a mode); blue for the party and the friends; grey for the text
 * of the server's messages and the labels, dark grey for the separators; white for the labels of
 * the sidebar and the chat of the players (as on Hypixel); green to play and succeed; the rewards
 * keep their colours (Network XP yellow, Rago Points gold); light blue and pink for the ranks only
 * (VIP, PREMIUM+). The defaults of config.yml follow it.
 */
final class Brand {

    /** The name: RAGO in bold red, the touch of Rago, PRACTICE in bold yellow, as the title of Hypixel. */
    static final String NAME = ChatColor.RED + "" + ChatColor.BOLD + "RAGO " + ChatColor.YELLOW + ChatColor.BOLD + "PRACTICE";
    /** The slogan: the three ways to play, train, win the duels, climb in Ranked. */
    static final String SLOGAN = ChatColor.GRAY + "Train. Clutch. Climb.";
    /** The address, at the bottom of the sidebar and of the tab list: yellow, as what one can do. */
    static final String ADDRESS = ChatColor.YELLOW + "rago.gg";
    /** What a player can do, what the server's messages point to (a click, a command, a link). */
    static final ChatColor ACCENT = ChatColor.YELLOW;
    /** A value in a message: a number, a mode, a name of a thing. */
    static final ChatColor VALUE = ChatColor.AQUA;
    /** The text of the server's own messages, after the prefix: grey, not white. */
    static final ChatColor TEXT = ChatColor.GRAY;
    /** The party and the friends: their lines, the party chat (the colour of the Party category). */
    static final ChatColor SOCIAL = ChatColor.BLUE;
    /** Before the server's own messages: RAGO in bold red, then » in dark grey, the text in grey. */
    static final String PREFIX = ChatColor.RED + "" + ChatColor.BOLD + "RAGO " + ChatColor.DARK_GRAY + "» " + TEXT;
    /** The colour of the Network XP won, a reward, as the Rago Points are gold. */
    static final ChatColor XP = ChatColor.YELLOW;

    private Brand() {
    }
}
