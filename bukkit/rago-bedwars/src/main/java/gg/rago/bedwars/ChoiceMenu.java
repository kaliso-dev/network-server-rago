package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * A menu of a few choices of a mode (the handicap of Bed Fight Handicap, the shop of Emerald Rush+):
 * the options in rows of up to {@value #ROW} under an empty top row, each row centred; a click on
 * one tells the mode which. Main thread only.
 */
final class ChoiceMenu {

    /** The options a row holds at most. */
    static final int ROW = 7;

    private ChoiceMenu() {
    }

    /** What the mode does with a click: the index of the option chosen, in the order given. */
    interface Choice {
        void chosen(org.bukkit.entity.Player player, int index);
    }

    static final class Holder implements InventoryHolder {
        final Choice choice;
        final int count;
        private Inventory inventory;

        Holder(Choice choice, int count) {
            this.choice = choice;
            this.count = count;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    /** The rows of options under the top row, then an empty row: 27 slots for one row of options. */
    static int sizeFor(int count) {
        int rows = Math.max(1, (count + ROW - 1) / ROW);
        return 9 * (rows + 2);
    }

    /**
     * The slot of the option of this index among {@code count}: row after row from the second row
     * of the menu, {@value #ROW} a row, each row centred (one slot apart from 5 options, two below).
     */
    static int slotOf(int index, int count) {
        int row = index / ROW;
        int inRow = Math.min(ROW, count - row * ROW);
        int column = index % ROW;
        int gap = inRow <= 4 ? 2 : 1;
        int first = 4 - (inRow - 1) * gap / 2;
        return 9 * (row + 1) + first + column * gap;
    }

    /** The index of the option in this slot, or -1. */
    static int indexAt(int slot, int count) {
        for (int i = 0; i < count; i++) {
            if (slotOf(i, count) == slot) {
                return i;
            }
        }
        return -1;
    }

    /** An option: an item of this kind with this name and these lines under it. */
    static ItemStack option(Material type, short data, String name, List<String> lore) {
        ItemStack item = new ItemStack(type, 1, data);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(new ArrayList<>(lore));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_POTION_EFFECTS);
        item.setItemMeta(meta);
        return item;
    }

    /** Opens the menu of these options to the player, under this title. */
    static void open(org.bukkit.entity.Player player, String title, List<ItemStack> options, Choice choice) {
        Holder holder = new Holder(choice, options.size());
        // a title of 32 characters at most, colours included (1.8)
        Inventory inventory = Bukkit.createInventory(holder, sizeFor(options.size()),
                title.length() > 32 ? title.substring(0, 32) : title);
        holder.inventory = inventory;
        for (int i = 0; i < options.size(); i++) {
            inventory.setItem(slotOf(i, options.size()), options.get(i));
        }
        player.openInventory(inventory);
    }

    static void click(org.bukkit.entity.Player player, Holder holder, int slot) {
        int index = indexAt(slot, holder.count);
        if (index >= 0) {
            holder.choice.chosen(player, index);
        }
    }

    /** True if the player has a menu of this kind open. */
    static boolean isOpen(org.bukkit.entity.Player player) {
        return player.getOpenInventory() != null
                && player.getOpenInventory().getTopInventory().getHolder() instanceof Holder;
    }
}
