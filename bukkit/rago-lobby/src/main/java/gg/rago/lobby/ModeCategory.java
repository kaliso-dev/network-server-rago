package gg.rago.lobby;

import java.util.Collections;
import java.util.List;
import org.bukkit.Material;

/**
 * A category of the selector, matching a zone of the lobby; or a group of a category (groupes:
 * in config.yml), the sizes of one game shown as one item. A category may have a slogan: what a
 * player does there, in a few words ("Train alone"), shown under its name in the compass, under
 * its NPC and in the welcome of the lobby. A category may be the one of the parties (party: true
 * in config.yml, plan 3.7): no modes of its own, the compass shows there what the viewer's party
 * plays against itself at its size. Immutable.
 */
final class ModeCategory {

    private final String id;
    private final String name;
    private final Material icon;
    private short iconData;
    private final List<String> description;
    private final String slogan;
    /** The modes and groups of other categories it shows too (aussi: in config.yml), in that order. */
    private final List<String> also;
    /** True for the category of the parties: its modes follow the size of the viewer's party. */
    private final boolean party;
    /** False for a category out of the stats (stats: false in config.yml, FUN PRACTICE: Abel, 29/11). */
    private boolean stats = true;
    /** The items it shows first, in this order (ordre: in config.yml): modes and groups; empty for none. */
    private List<String> order = Collections.emptyList();

    ModeCategory(String id, String name, Material icon, List<String> description) {
        this(id, name, icon, description, null);
    }

    ModeCategory(String id, String name, Material icon, List<String> description, String slogan) {
        this(id, name, icon, description, slogan, Collections.<String>emptyList());
    }

    ModeCategory(String id, String name, Material icon, List<String> description, String slogan, List<String> also) {
        this(id, name, icon, description, slogan, also, false);
    }

    ModeCategory(String id, String name, Material icon, List<String> description, String slogan, List<String> also,
            boolean party) {
        this.party = party;
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.description = Collections.unmodifiableList(description);
        this.slogan = slogan;
        this.also = Collections.unmodifiableList(new java.util.ArrayList<>(also));
    }

    String id() {
        return id;
    }

    /** Coloured. */
    String name() {
        return name;
    }

    Material icon() {
        return icon;
    }

    /** The data of its icon (the colour of a wool, "WOOL:14" in icone:), 0 without. */
    short iconData() {
        return iconData;
    }

    /** Its icon of this data (icone: with a colon), for the menus; the same object. */
    ModeCategory withIconData(short data) {
        this.iconData = data;
        return this;
    }

    /** These items first, in this order (ordre: in config.yml); the same object. */
    ModeCategory withOrder(List<String> order) {
        this.order = Collections.unmodifiableList(new java.util.ArrayList<>(order));
        return this;
    }

    /**
     * The ids of the items (modes and groups) its menu shows first, in this order (Abel, 4/12: « en
     * premier tu mes les plus populaire les plus joueur et les mods type top bridhe top bedfght etc
     * »); the others after them as before. Empty for most.
     */
    List<String> order() {
        return order;
    }

    /** In the stats or not (stats: in config.yml); the same object. */
    ModeCategory withStats(boolean stats) {
        this.stats = stats;
        return this;
    }

    /**
     * False for a category out of the stats (FUN PRACTICE, Abel 29/11: « retire FUN PRACTICE du pnj
     * stats et leaderboard »): no button in the stats menu, and its modes count in no total (the
     * leaderboards, the head of the stats). Their games stay recorded.
     */
    boolean stats() {
        return stats;
    }

    /** Lines already coloured. */
    List<String> description() {
        return description;
    }

    /** What a player does there, coloured, or null. */
    String slogan() {
        return slogan;
    }

    /**
     * The ids of the modes and groups of other categories that this one shows too, as the
     * category of the games for three players shows Red Rover of the Duels: the same modes and
     * queues, one more way to them. Empty for most.
     */
    List<String> also() {
        return also;
    }

    /**
     * True for the category of the parties (plan 3.7): it has no modes of its own; the compass
     * shows there the games the viewer's party plays against itself, at its size.
     */
    boolean party() {
        return party;
    }
}
