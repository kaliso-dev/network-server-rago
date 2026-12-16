package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.ChatColor;
import org.bukkit.Material;

/**
 * The items of the draft of Pick &amp; Ban Bed Fight (the vault's list of modes, item 7): the eight new
 * items ({@link GameItem}) and three of the shop of Bed Wars (the Ender Pearl, the Fireball, TNT). Each
 * says what it does and what answers it (the lore of the draft menu: the draft is a game of counters),
 * how many of it a life gives by default (pick-ban.quantites), and its family, a row of the menu.
 */
enum PickBanItem {
    ENDER_PEARL("ender_pearl", "Ender Pearl", "Pearl", Family.MOVEMENT, Material.ENDER_PEARL, null, 1,
            new String[] {"Throw it: you land where", "it lands. A rescue from the", "void or a jump onto a bed."},
            new String[] {"Hit them as they land, or", "block where it would land."}),
    WIND_CHARGE("wind_charge", "Wind Charge", "Wind", Family.MOVEMENT, GameItem.materialOf(GameItem.WIND_CHARGE),
            GameItem.WIND_CHARGE, 2,
            new String[] {"Its gust pushes everyone", "near, you too: a jump at", "your feet, a brake falling."},
            new String[] {"Stand back from the edge;", "it does no damage."}),
    LAUNCH_PAD("launch_pad", "Launch Pad", "Pad", Family.MOVEMENT, GameItem.materialOf(GameItem.LAUNCH_PAD),
            GameItem.LAUNCH_PAD, 1,
            new String[] {"Place it: the first one on", "it is launched straight up.", "Reach the high ground."},
            new String[] {"Break it, or use it", "yourself: anyone may."}),
    GRAPPLE_ROD("grapple_rod", "Grapple Rod", "Grapple", Family.MOVEMENT, GameItem.materialOf(GameItem.GRAPPLE_ROD),
            GameItem.GRAPPLE_ROD, 1,
            new String[] {"Hook a block, reel in: you", "fly to it. The posts over", "the void are its anchors."},
            new String[] {"Wait where it lands;", "a Wind Charge in its arc."}),
    FIREBALL("fireball", "Fireball", "Fireball", Family.SIEGE, Material.FIREBALL, null, 2,
            new String[] {"Blows up wool and planks,", "never end stone. Knocks", "players off a bridge."},
            new String[] {"End stone stops it; a", "Bed Lock holds the bed."}),
    TNT("tnt", "TNT", "TNT", Family.SIEGE, Material.TNT, null, 1,
            new String[] {"Lit when placed: breaks the", "defense, end stone too.", "The way through to a bed."},
            new String[] {"Bed Lock while it burns;", "step back from the blast."}),
    BED_LOCK("bed_lock", "Bed Lock", "Lock", Family.SIEGE, GameItem.materialOf(GameItem.BED_LOCK), GameItem.BED_LOCK, 1,
            new String[] {"Near your bed: nobody can", "break it for 4 s. Once a", "life, while your bed stands."},
            new String[] {"Wait it out, kill the one", "who used it: once a life."}),
    DECOY("decoy", "Decoy", "Decoy", Family.TRICKS, GameItem.materialOf(GameItem.DECOY), GameItem.DECOY, 1,
            new String[] {"A clone of you runs 3 s the", "way you look: a bait while", "you go the other way."},
            new String[] {"Hit it once and it is gone;", "it never hits back."}),
    SMOKE_BOMB("smoke_bomb", "Smoke Bomb", "Smoke", Family.TRICKS, GameItem.materialOf(GameItem.SMOKE_BOMB),
            GameItem.SMOKE_BOMB, 1,
            new String[] {"A cloud for 6 s: whoever is", "in it is blinded, you too.", "Cover to rush or to bridge."},
            new String[] {"Fight outside the cloud:", "it blinds its thrower too."}),
    RECALL("recall", "Recall", "Recall", Family.TRICKS, GameItem.materialOf(GameItem.RECALL), GameItem.RECALL, 1,
            new String[] {"A beacon, then back to it", "within 8 s: rush the bed", "and come home in time."},
            new String[] {"Hurt them: damage puts", "the beacon out."}),
    SONAR("sonar", "Sonar", "Sonar", Family.TRICKS, GameItem.materialOf(GameItem.SONAR), GameItem.SONAR, 1,
            new String[] {"Your team sees a column over", "each enemy within 24 blocks", "for 3 s, wherever they go."},
            new String[] {"They hear the ping:", "move when it rings."});

    /** The rows of the draft menu, one a family. */
    enum Family {
        MOVEMENT("Movement", ChatColor.AQUA, (short) 3, "Cross the void, take the", "high ground, come back."),
        SIEGE("Siege & Defense", ChatColor.RED, (short) 14, "Break a defense, or hold", "yours a moment more."),
        TRICKS("Tricks & Intel", ChatColor.LIGHT_PURPLE, (short) 2, "Fool, blind, find or flee", "the other side.");

        final String title;
        final ChatColor colour;
        /** The colour of the glass pane at the head of its row. */
        final short pane;
        final List<String> lore;

        Family(String title, ChatColor colour, short pane, String... lore) {
            this.title = title;
            this.colour = colour;
            this.pane = pane;
            this.lore = Collections.unmodifiableList(Arrays.asList(lore));
        }
    }

    /** Its id in pick-ban: of config.yml and in the stats (that of its {@link GameItem} or its shop item). */
    final String id;
    final String label;
    /** Its name on the sidebar, where room is short. */
    final String shortName;
    final Family family;
    /** Its icon in the menu, the material of the item given. */
    final Material icon;
    /** The new item it is, or null for an item of the shop. */
    final GameItem special;
    /** How many a life gives, without pick-ban.quantites (a choice of Claude, to set in game). */
    final int defaultAmount;
    final List<String> does;
    final List<String> counter;

    PickBanItem(String id, String label, String shortName, Family family, Material icon, GameItem special, int defaultAmount,
            String[] does, String[] counter) {
        this.id = id;
        this.label = label;
        this.shortName = shortName;
        this.family = family;
        this.icon = icon;
        this.special = special;
        this.defaultAmount = defaultAmount;
        this.does = Collections.unmodifiableList(Arrays.asList(does));
        this.counter = Collections.unmodifiableList(Arrays.asList(counter));
    }

    /** Its name in colour, as the menu and the chat show it. */
    String coloured() {
        return (special != null ? special.colour() : ChatColor.GOLD) + label;
    }

    /** The one of this id ("smoke_bomb", "Smoke-Bomb" too), or null. */
    static PickBanItem byId(String id) {
        if (id == null) {
            return null;
        }
        String key = id.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        for (PickBanItem item : values()) {
            if (item.id.equals(key)) {
                return item;
            }
        }
        return null;
    }

    /** Their ids, in their order: the default pool. */
    static List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (PickBanItem item : values()) {
            ids.add(item.id);
        }
        return ids;
    }

    /** These items' short names, joined by commas ("Pearl, Smoke, TNT"); "-" for none. */
    static String shortNames(List<PickBanItem> items) {
        if (items.isEmpty()) {
            return "-";
        }
        List<String> names = new ArrayList<>();
        for (PickBanItem item : items) {
            names.add(item.shortName);
        }
        return String.join(", ", names);
    }

    /** These items' names, joined by commas; "none" for none. */
    static String labels(List<PickBanItem> items) {
        if (items.isEmpty()) {
            return "none";
        }
        List<String> names = new ArrayList<>();
        for (PickBanItem item : items) {
            names.add(item.label);
        }
        return String.join(", ", names);
    }
}
