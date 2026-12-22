package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The menu of the draft of Pick &amp; Ban Bed Fight, a chest of six rows that the game keeps up to date
 * while it is open (the clock each second, each turn at once), the same for both sides but seen from
 * the viewer's:
 * <pre>
 *  row 0  your picks (left)          the clock           their picks (right)
 *  row 1  your bans (left)           the order of turns  their bans (right)
 *  row 2  Movement:        Ender Pearl, Wind Charge, Launch Pad, Grapple Rod
 *  row 3  Siege &amp; Defense: Fireball, TNT, Bed Lock
 *  row 4  Tricks &amp; Intel:  Decoy, Smoke Bomb, Recall, Sonar
 *  row 5  your team         how it works          their team
 * </pre>
 * Each item says what it does, what answers it, how many a life gives and what a click does now (ban,
 * pick, suggest it to the teammate who chooses, or wait); a banned one is a barrier, a picked one a
 * pane of its side's colour. Main thread only.
 */
final class PickBanMenu {

    static final int SIZE = 54;
    static final String TITLE = "Pick & Ban";
    static final int CLOCK = 4;
    static final int ORDER = 13;
    static final int OWN_TEAM = 45;
    static final int HELP = 49;
    static final int ENEMY_TEAM = 53;
    /** The picks and the bans of a side the header holds at most (pick-ban.choix and .bans are bounded to them). */
    static final int MOST_PICKS = 4;
    static final int MOST_BANS = 3;
    /** The data of the glass panes: black (the frame), grey (a turn still to come). */
    private static final short BLACK = 15;
    private static final short GREY = 7;

    private PickBanMenu() {
    }

    /** The menu of one game for one player: which item each slot of the pool shows. */
    static final class Holder implements InventoryHolder {
        final PickBanGame game;
        final Map<Integer, PickBanItem> slots;
        private Inventory inventory;

        Holder(PickBanGame game, Map<Integer, PickBanItem> slots) {
            this.game = game;
            this.slots = slots;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    /** What a viewer sees of the draft now: the game fills it for each one. */
    static final class View {
        PickBanDraft draft;
        BedwarsSettings.PickBanRules rules;
        /** The viewer's side in the draft, and the other one (-1 in a draft of one side). */
        int side;
        int enemy = -1;
        TeamColor own;
        TeamColor other;
        List<String> ownNames = Collections.emptyList();
        List<String> otherNames = Collections.emptyList();
        /** True if the viewer chooses for their side now; else who does (when it is their side's turn). */
        boolean chooses;
        String chooser = "";
        int secondsLeft;
        /** The items the viewer's teammates suggest for this turn, and by whom. */
        Map<PickBanItem, String> suggestions = Collections.emptyMap();
        /** The item the viewer suggests, or null. */
        PickBanItem mine;
    }

    /**
     * The slot of each item of the pool: the row of its family (2 to 4), one slot apart, centred on the
     * sixth column (the first is the family's label): four at columns 2, 4, 6, 8; three at 3, 5, 7.
     */
    static Map<Integer, PickBanItem> poolSlots(List<PickBanItem> pool) {
        Map<Integer, PickBanItem> slots = new LinkedHashMap<>();
        for (PickBanItem.Family family : PickBanItem.Family.values()) {
            List<PickBanItem> row = new ArrayList<>();
            for (PickBanItem item : pool) {
                if (item.family == family) {
                    row.add(item);
                }
            }
            int first = 5 - (row.size() - 1);
            for (int i = 0; i < row.size(); i++) {
                slots.put(familySlot(family) + first + 2 * i, row.get(i));
            }
        }
        return slots;
    }

    /** The slot of the label of a family: the first of its row. */
    static int familySlot(PickBanItem.Family family) {
        return 9 * (2 + family.ordinal());
    }

    /** The slot of a pick of the viewer's side (from the left) or of the other side (from the right). */
    static int pickSlot(boolean own, int index) {
        return own ? index : 8 - index;
    }

    /** The slot of a ban of the viewer's side (from the left of the second row) or of the other side (from its right). */
    static int banSlot(boolean own, int index) {
        return own ? 9 + index : 17 - index;
    }

    /** Opens the menu to the player, drawn as they see it now. */
    static void open(Player player, PickBanGame game, View view) {
        Holder holder = new Holder(game, poolSlots(view.draft.pool()));
        Inventory inventory = Bukkit.createInventory(holder, SIZE, TITLE);
        holder.inventory = inventory;
        draw(inventory, holder, view);
        player.openInventory(inventory);
    }

    /** The game's menu this player has open, or null. */
    static Holder openOf(Player player, PickBanGame game) {
        if (player.getOpenInventory() == null) {
            return null;
        }
        InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();
        return holder instanceof Holder && ((Holder) holder).game == game ? (Holder) holder : null;
    }

    /** A click in the menu: the item of the pool in that slot, if any, goes to the game. */
    static void click(Player player, Holder holder, int slot) {
        PickBanItem item = holder.slots.get(slot);
        if (item != null) {
            holder.game.clicked(player, item);
        }
    }

    /** Draws the menu again in place (no new window: the cursor stays where it is). */
    static void draw(Inventory inventory, Holder holder, View view) {
        ItemStack frame = pane(BLACK, " ", Collections.<String>emptyList());
        for (int slot = 0; slot < SIZE; slot++) {
            inventory.setItem(slot, frame);
        }
        PickBanDraft draft = view.draft;
        for (Map.Entry<Integer, PickBanItem> entry : holder.slots.entrySet()) {
            inventory.setItem(entry.getKey(), poolIcon(entry.getValue(), view));
        }
        for (PickBanItem.Family family : PickBanItem.Family.values()) {
            inventory.setItem(familySlot(family), pane(family.pane, family.colour + "" + ChatColor.BOLD + family.title,
                    grey(family.lore)));
        }
        header(inventory, view, view.side, true);
        if (view.enemy >= 0) {
            header(inventory, view, view.enemy, false);
        }
        inventory.setItem(CLOCK, clock(view));
        inventory.setItem(ORDER, order(view));
        inventory.setItem(OWN_TEAM, team(view.own, view.ownNames, true));
        if (view.other != null) {
            inventory.setItem(ENEMY_TEAM, team(view.other, view.otherNames, false));
        }
        inventory.setItem(HELP, icon(Material.BOOK, (short) 0, 1, ChatColor.YELLOW + "How the draft works", grey(help(view)), false));
    }

    /** The picks and the bans of a side in the two top rows: an icon each, a grey pane for each turn to come. */
    private static void header(Inventory inventory, View view, int side, boolean own) {
        PickBanDraft draft = view.draft;
        TeamColor colour = own ? view.own : view.other;
        String team = colour == null ? "" : colour.coloured();
        int picks = view.rules.picks;
        int bans = view.rules.bans;
        List<PickBanItem> picked = draft.picks(side);
        for (int i = 0; i < Math.min(picks, MOST_PICKS); i++) {
            int slot = pickSlot(own, i);
            if (i < picked.size()) {
                PickBanItem item = picked.get(i);
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Pick " + (i + 1) + " of " + team);
                lore.add(ChatColor.GRAY + "Each life: " + ChatColor.WHITE + "x" + view.rules.amount(item));
                lore.add("");
                lore.addAll(grey(item.does));
                inventory.setItem(slot, icon(item, view.rules.amount(item), item.coloured(), lore, true));
            } else {
                inventory.setItem(slot, pane(GREY, ChatColor.GRAY + "Pick " + (i + 1) + ChatColor.DARK_GRAY + " (to come)",
                        Collections.singletonList(ChatColor.GRAY + team + ChatColor.GRAY + "'s pick")));
            }
        }
        List<PickBanItem> banned = draft.bans(side);
        for (int i = 0; i < Math.min(bans, MOST_BANS); i++) {
            int slot = banSlot(own, i);
            if (i < banned.size()) {
                inventory.setItem(slot, icon(Material.BARRIER, (short) 0, 1, ChatColor.RED + "Banned: " + banned.get(i).label,
                        Collections.singletonList(ChatColor.GRAY + "Ban " + (i + 1) + " of " + team), false));
            } else {
                inventory.setItem(slot, pane(GREY, ChatColor.GRAY + "Ban " + (i + 1) + ChatColor.DARK_GRAY + " (to come)",
                        Collections.singletonList(ChatColor.GRAY + team + ChatColor.GRAY + "'s ban")));
            }
        }
    }

    /** An item of the pool as the viewer sees it now. */
    static ItemStack poolIcon(PickBanItem item, View view) {
        PickBanDraft draft = view.draft;
        Integer bannedBy = draft.bannedBy(item);
        if (bannedBy != null) {
            return icon(Material.BARRIER, (short) 0, 1, ChatColor.RED + item.label + ChatColor.DARK_GRAY + " - banned",
                    Collections.singletonList(ChatColor.GRAY + "Banned by " + sideName(view, bannedBy)), false);
        }
        Integer pickedBy = draft.pickedBy(item);
        if (pickedBy != null) {
            TeamColor colour = pickedBy == view.side ? view.own : view.other;
            short data = colour == null ? GREY : colour.woolData();
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Picked by " + sideName(view, pickedBy) + ChatColor.GRAY + ": theirs alone.");
            lore.add("");
            lore.add(ChatColor.YELLOW + "Answer it with:");
            lore.addAll(grey(item.counter));
            return pane(data, item.coloured() + ChatColor.DARK_GRAY + " - picked", lore);
        }
        List<String> lore = new ArrayList<>(grey(item.does));
        lore.add("");
        lore.add(ChatColor.YELLOW + "Answered by:");
        lore.addAll(grey(item.counter));
        lore.add(ChatColor.GRAY + "Each life: " + ChatColor.WHITE + "x" + view.rules.amount(item));
        String suggested = view.suggestions.get(item);
        if (suggested != null) {
            lore.add(ChatColor.LIGHT_PURPLE + "Suggested by " + suggested);
        }
        lore.add("");
        lore.add(action(item, view));
        boolean glow = suggested != null || item == view.mine;
        return icon(item, 1, item.coloured(), lore, glow);
    }

    /** What a click on an item left does now, for the viewer. */
    static String action(PickBanItem item, View view) {
        PickBanDraft.Step step = view.draft.current();
        if (step == null) {
            return ChatColor.GRAY + "The draft is over.";
        }
        String verb = step.ban ? "BAN" : "PICK";
        if (step.side != view.side) {
            return ChatColor.GRAY + "Wait: " + sideName(view, step.side) + ChatColor.GRAY + " is to " + verb.toLowerCase() + ".";
        }
        if (view.chooses) {
            return (step.ban ? ChatColor.RED : ChatColor.GREEN) + "" + ChatColor.BOLD + "Click to " + verb + " it";
        }
        return ChatColor.LIGHT_PURPLE + "Click to suggest it to " + view.chooser + " (" + verb.toLowerCase() + ")";
    }

    private static String sideName(View view, int side) {
        TeamColor colour = side == view.side ? view.own : view.other;
        return colour == null ? "?" : colour.coloured() + (side == view.side ? ChatColor.GRAY + " (you)" : "");
    }

    /** The clock: whose turn, what to do, as many items as seconds left. */
    static ItemStack clock(View view) {
        PickBanDraft.Step step = view.draft.current();
        if (step == null) {
            return icon(Material.WATCH, (short) 0, 1, ChatColor.GREEN + "" + ChatColor.BOLD + "Draft done!",
                    Collections.singletonList(ChatColor.GRAY + "Read their picks: the fight is next."), true);
        }
        String verb = step.ban ? "BAN" : "PICK";
        String name;
        if (step.side == view.side && view.chooses) {
            name = (step.ban ? ChatColor.RED : ChatColor.GREEN) + "" + ChatColor.BOLD + "YOUR TURN: " + verb;
        } else if (step.side == view.side) {
            name = ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + view.chooser + " chooses: " + verb;
        } else {
            name = sideName(view, step.side) + ChatColor.GRAY + " is to " + verb.toLowerCase();
        }
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.WHITE + "" + view.secondsLeft + " s " + ChatColor.GRAY + "left for this turn");
        lore.add(ChatColor.GRAY + "Turn " + (view.draft.stepsDone() + 1) + " of " + view.draft.order().size());
        lore.add(ChatColor.DARK_GRAY + "Out of time: a suggestion, or drawn");
        return icon(Material.WATCH, (short) 0, Math.max(1, Math.min(64, view.secondsLeft)), name, lore, step.side == view.side);
    }

    /** The order of the turns, those done ticked, the one now marked. */
    static ItemStack order(View view) {
        PickBanDraft draft = view.draft;
        List<String> lore = new ArrayList<>();
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < draft.order().size(); i++) {
            PickBanDraft.Step step = draft.order().get(i);
            String what = (step.ban ? "ban" : "pick");
            String who = sideName(view, step.side);
            if (i < draft.stepsDone()) {
                List<PickBanItem> made = step.ban ? draft.bans(step.side) : draft.picks(step.side);
                int nth = seen.merge(step.side * 2 + (step.ban ? 0 : 1), 1, Integer::sum) - 1;
                String item = nth < made.size() ? made.get(nth).label : "?";
                lore.add(ChatColor.DARK_GRAY + "✔ " + who + ChatColor.DARK_GRAY + " " + what + ": " + ChatColor.GRAY + item);
            } else if (i == draft.stepsDone()) {
                lore.add(ChatColor.YELLOW + "» " + who + ChatColor.YELLOW + " " + what + " (now)");
            } else {
                lore.add(ChatColor.GRAY + "  " + who + ChatColor.GRAY + " " + what);
            }
        }
        return icon(Material.PAPER, (short) 0, 1, ChatColor.YELLOW + "Order of the draft", lore, false);
    }

    private static ItemStack team(TeamColor colour, List<String> names, boolean own) {
        List<String> lore = new ArrayList<>();
        for (String name : names) {
            lore.add(ChatColor.GRAY + "- " + ChatColor.WHITE + name);
        }
        return icon(Material.WOOL, colour.woolData(), 1, (own ? ChatColor.GREEN + "Your team: " : ChatColor.RED + "Against: ")
                + colour.coloured(), lore, false);
    }

    /** The rules of the draft, as the book of the menu says them. */
    static List<String> help(View view) {
        List<String> lines = new ArrayList<>();
        lines.add("Bans first, one each in turn,");
        lines.add("then picks in a snake: A, B,");
        lines.add("B, A... The second side has");
        lines.add("the last pick, to counter.");
        lines.add("");
        lines.add("A ban or a pick is gone for");
        lines.add("both sides: your picks are");
        lines.add("yours alone, theirs theirs.");
        lines.add("");
        lines.add("Your picks come at each life,");
        lines.add("on top of the Bed Fight kit.");
        lines.add("Out of time: your teammates'");
        lines.add("suggestion, else drawn.");
        if (!view.ownNames.isEmpty() && view.ownNames.size() > 1) {
            lines.add("");
            lines.add("Your team chooses in turn;");
            lines.add("click to suggest, team chat");
            lines.add("to talk (! for everyone).");
        }
        return lines;
    }

    private static List<String> grey(List<String> lines) {
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            out.add(line.isEmpty() ? "" : ChatColor.GRAY + line);
        }
        return out;
    }

    /** The item a pick gives (its look: a Wind Charge's star, the Decoy's head), named for the menu. */
    private static ItemStack icon(PickBanItem item, int amount, String name, List<String> lore, boolean glow) {
        ItemStack stack = item.special != null ? item.special.create(1) : new ItemStack(item.icon);
        stack.setAmount(Math.max(1, Math.min(64, amount)));
        return named(stack, name, lore, glow);
    }

    static ItemStack icon(Material type, short data, int amount, String name, List<String> lore, boolean glow) {
        return named(new ItemStack(type, amount, data), name, lore, glow);
    }

    private static ItemStack pane(short data, String name, List<String> lore) {
        return icon(Material.STAINED_GLASS_PANE, data, 1, name, lore, false);
    }

    private static ItemStack named(ItemStack stack, String name, List<String> lore, boolean glow) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.setDisplayName(name);
        meta.setLore(new ArrayList<>(lore));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_POTION_EFFECTS);
        if (glow) {
            meta.addEnchant(Enchantment.DURABILITY, 1, true);
        }
        stack.setItemMeta(meta);
        return stack;
    }
}
