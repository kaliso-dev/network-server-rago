package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * A handicap of Bed Fight Handicap (Abel, 2/12): what a team that won a round plays without from
 * then on, at each life. Each team takes each at most once.
 */
enum Handicap {
    NO_CHESTPLATE("No chestplate", Material.LEATHER_CHESTPLATE, "Your leather chestplate is gone."),
    HALF_WOOL("Half the wool", Material.WOOL, "Each stack of wool of your kit is cut in half."),
    NO_PICKAXE("No pickaxe", Material.WOOD_PICKAXE, "No pickaxe in your kit: end stone by hand."),
    NO_AXE("No axe", Material.WOOD_AXE, "No axe in your kit: wood by hand."),
    NO_SHEARS("No shears", Material.SHEARS, "No shears in your kit: wool by hand."),
    SLOW_RESPAWN("Slow respawn", Material.WATCH, "You come back " + HandicapBedFightGame.SLOW_RESPAWN_SECONDS
            + " seconds after a death, not " + BedFightGame.RESPAWN_SECONDS + "."),
    THIN_DEFENSE("Thin defense", Material.ENDER_STONE, "The outer layer of your bed's defense is gone.");

    final String title;
    final Material icon;
    final String description;

    Handicap(String title, Material icon, String description) {
        this.title = title;
        this.icon = icon;
        this.description = description;
    }

    /** The handicaps a team may still take: those it has not, in their order. */
    static List<Handicap> left(Collection<Handicap> taken) {
        List<Handicap> left = new ArrayList<>();
        for (Handicap handicap : values()) {
            if (!taken.contains(handicap)) {
                left.add(handicap);
            }
        }
        return left;
    }

    /** One of these, at random; null if there are none. */
    static Handicap draw(List<Handicap> among, Random random) {
        return among.isEmpty() ? null : among.get(random.nextInt(among.size()));
    }

    /**
     * The kit of one life with these handicaps: the tools they take away gone from it, each stack
     * of wool cut in half (rounded up, one block at least). The armour is not in it.
     */
    static ItemStack[] kitWith(ItemStack[] kit, Collection<Handicap> handicaps) {
        ItemStack[] out = new ItemStack[kit.length];
        for (int slot = 0; slot < kit.length; slot++) {
            ItemStack item = kit[slot];
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            String name = item.getType().name();
            if (handicaps.contains(NO_PICKAXE) && name.endsWith("_PICKAXE")
                    || handicaps.contains(NO_AXE) && name.endsWith("_AXE")
                    || handicaps.contains(NO_SHEARS) && item.getType() == Material.SHEARS) {
                continue;
            }
            ItemStack copy = item.clone();
            if (handicaps.contains(HALF_WOOL) && item.getType() == Material.WOOL) {
                copy.setAmount(Math.max(1, (item.getAmount() + 1) / 2));
            }
            out[slot] = copy;
        }
        return out;
    }
}
