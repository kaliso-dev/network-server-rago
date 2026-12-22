package gg.rago.bedwars;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * The roles of RBW Roles ({@link RolesBedFightGame}): those of a team of Ranked Bed Wars, one per
 * player of a team, each with its job, the items it has on top of the kit of Bed Fight at each life,
 * and the number the end of the game shows for it. No value of knockback: only items, and the Speed
 * of the rusher (a vanilla effect).
 */
enum RbwRole {
    /** Builds the bridges of the team: a second stack of wool and a Bridge Egg at each life. */
    BRIDGER("Bridger", Material.WOOL, "Blocks Placed", new String[] {"WOOL 64", "EGG"},
            "build the bridges of your team", "a second stack of wool and a Bridge Egg at each life",
            "Build the bridges of your team.", "+ a second stack of wool", "+ a Bridge Egg at each life"),
    /**
     * Crosses first and breaks the bed: Efficiency II on the pickaxe and the axe (I for the others),
     * Efficiency I on the shears, and Speed I for {@value #RUSH_SPEED_SECONDS} seconds at each life.
     */
    RUSHER("Rusher", Material.IRON_PICKAXE, "Beds Broken", new String[0],
            "cross first and break their bed", "Efficiency II, and Speed for " + RbwRole.RUSH_SPEED_SECONDS
                    + " seconds at each life",
            "Cross first, break their bed.", "+ Efficiency II pickaxe and axe", "+ Efficiency I shears",
            "+ Speed for " + RbwRole.RUSH_SPEED_SECONDS + " s at each life"),
    /**
     * Stays home: end stone and planks to mend the defense at each life, and the alarm, which warns
     * them (and their team) when an enemy comes near their bed.
     */
    DEFENDER("Defender", Material.ENDER_STONE, "Bed Stops", new String[] {"ENDER_STONE 16", "WOOD 16"},
            "stay home and keep your bed", "end stone and planks at each life, and the alarm of your bed",
            "Stay home and keep your bed.", "+ 16 end stone and 16 planks", "+ the alarm: warned when an",
            "  enemy comes near your bed"),
    /** Helps where it is needed: a fireball and two golden apples at each life. */
    SUPPORT("Support", Material.GOLDEN_APPLE, "Assists", new String[] {"FIREBALL", "GOLDEN_APPLE 2"},
            "help where you are needed", "a fireball and 2 golden apples at each life",
            "Help where you are needed:", "the rusher over there, the", "defender at home.",
            "+ a fireball and 2 golden", "  apples at each life");

    /** The seconds of Speed I of the rusher at the start and after each respawn. */
    static final int RUSH_SPEED_SECONDS = 10;
    /**
     * The roles given to those who chose none when the game starts, in this order (the first free
     * one of the team): a 2v2 that chose nothing plays as a rusher and a defender, as in RBW.
     */
    static final List<RbwRole> FILL_ORDER = Collections.unmodifiableList(Arrays.asList(RUSHER, DEFENDER, BRIDGER, SUPPORT));

    final String title;
    final Material icon;
    /** The name of the number of the role, on the sidebar ("Beds Broken"). */
    final String statName;
    /** Its items at each life, written as the kit of Bed Fight ("WOOL 64"). */
    private final String[] extras;
    /** Its job, in a few words after "You are the Rusher: ". */
    final String job;
    /** What it has more than the others, in a few words. */
    final String summary;
    /** The lines of its option in the menu of the roles. */
    final List<String> lore;

    RbwRole(String title, Material icon, String statName, String[] extras, String job, String summary, String... lore) {
        this.title = title;
        this.icon = icon;
        this.statName = statName;
        this.extras = extras;
        this.job = job;
        this.summary = summary;
        this.lore = Collections.unmodifiableList(Arrays.asList(lore));
    }

    /** Its items at each life, not yet in the team's colour. */
    ItemStack[] extras() {
        return BedFightGame.items(extras);
    }

    /**
     * The role of each player of a team at the start: the one they chose (each role at most once
     * in a team), else the first free one in {@link #FILL_ORDER}; a player beyond the four roles has
     * none (plays the kit of Bed Fight alone). In the order of the players.
     */
    static <K> Map<K, RbwRole> fill(List<K> players, Map<K, RbwRole> chosen) {
        Map<K, RbwRole> roles = new LinkedHashMap<>();
        Set<RbwRole> taken = EnumSet.noneOf(RbwRole.class);
        for (K player : players) {
            RbwRole role = chosen.get(player);
            if (role != null && taken.add(role)) {
                roles.put(player, role);
            }
        }
        for (K player : players) {
            if (roles.containsKey(player)) {
                continue;
            }
            for (RbwRole role : FILL_ORDER) {
                if (taken.add(role)) {
                    roles.put(player, role);
                    break;
                }
            }
        }
        Map<K, RbwRole> ordered = new LinkedHashMap<>();
        for (K player : players) {
            if (roles.containsKey(player)) {
                ordered.put(player, roles.get(player));
            }
        }
        return ordered;
    }

    /**
     * The contents of an inventory with these items added, each in the first free slot of the
     * hotbar, else of the rest (none left: not given). The array given is not changed.
     */
    static ItemStack[] withExtras(ItemStack[] contents, List<ItemStack> extras) {
        ItemStack[] out = contents.clone();
        for (ItemStack extra : extras) {
            int slot = freeSlot(out);
            if (slot >= 0) {
                out[slot] = extra;
            }
        }
        return out;
    }

    private static int freeSlot(ItemStack[] items) {
        for (int slot = 0; slot < items.length; slot++) {
            if (items[slot] == null || items[slot].getType() == Material.AIR) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * The level of Efficiency this role puts on an item of this kind, 0 for none of its own: the
     * rusher's pickaxe and axe at II (the Bed Fight's are at I), their shears at I.
     */
    static int efficiency(RbwRole role, Material type) {
        if (role != RUSHER) {
            return 0;
        }
        if (type == Material.SHEARS) {
            return 1;
        }
        return BedFightGame.digs(type) ? 2 : 0;
    }

    /** The number of a role at the end of the game, in words: "1 bed broken", "154 blocks placed". */
    static String statText(RbwRole role, int value) {
        switch (role) {
            case RUSHER:
                return value + (value == 1 ? " bed broken" : " beds broken");
            case BRIDGER:
                return value + (value == 1 ? " block placed" : " blocks placed");
            case DEFENDER:
                return value + (value == 1 ? " enemy stopped at the bed" : " enemies stopped at the bed");
            default:
                return value + (value == 1 ? " assist" : " assists");
        }
    }

    /** True if a place this far from a point (each axis) is within this radius of it. */
    static boolean within(double dx, double dy, double dz, double radius) {
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }
}
