package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The new items of the Bed Wars modes (Abel, 14/12: « Liste avancée de modes et d'objets innovants »),
 * one class each for what they do: {@link WindCharge}, {@link LaunchPad}, {@link GrappleRod},
 * {@link Decoy}, {@link Recall}, {@link SmokeBomb}, {@link BedLock}, {@link Sonar}. This is their
 * registry, the small API a mode uses:
 * <ul>
 * <li>{@link #create(int)} makes the item, {@link #of(ItemStack)} tells which one an item is,
 * {@link #byId(String)} reads an id of the config, a loot table or a shop ("wind_charge");</li>
 * <li>a mode hands out the items whose objets-speciaux.&lt;id&gt;.jeux lists its kind of game
 * ({@link BedwarsGame#offeredItems()}): in its loot ({@link #loot}), its shop
 * ({@link ShopCatalog#withItems}) or its kit ({@link BedwarsGame#giveItems});</li>
 * <li>using them is the game's {@link GameItems}, the same in every mode.</li>
 * </ul>
 * None kills at a blow; every push reuses a value measured elsewhere (the fireball's, the lobby's).
 */
enum GameItem {
    WIND_CHARGE("wind_charge", "Wind Charge", 1, 2, 24, ShopItem.Currency.IRON),
    LAUNCH_PAD("launch_pad", "Launch Pad", 1, 1, 4, ShopItem.Currency.GOLD),
    GRAPPLE_ROD("grapple_rod", "Grapple Rod", 1, 1, 6, ShopItem.Currency.GOLD),
    DECOY("decoy", "Decoy", 2, 1, 3, ShopItem.Currency.GOLD),
    RECALL("recall", "Recall", 2, 1, 4, ShopItem.Currency.GOLD),
    SMOKE_BOMB("smoke_bomb", "Smoke Bomb", 2, 1, 2, ShopItem.Currency.GOLD),
    BED_LOCK("bed_lock", "Bed Lock", 0, 1, 1, ShopItem.Currency.EMERALD),
    SONAR("sonar", "Sonar", 2, 1, 3, ShopItem.Currency.GOLD);

    /** Its id in the config, the loot tables, the shops and /items. */
    final String id;
    /** Its name, as the players read it (without its colour). */
    final String label;
    /** The lowest tier of loot it is found in (1: any chest); 0: never in loot, a kit's ({@link #BED_LOCK}). */
    final int firstLootTier;
    /** How many a loot chest holds of it. */
    final int lootAmount;
    /** Its price in a shop of Bed Wars resources (choix de Claude); Emerald Rush+ sells in lives. */
    final int price;
    final ShopItem.Currency currency;

    GameItem(String id, String label, int firstLootTier, int lootAmount, int price, ShopItem.Currency currency) {
        this.id = id;
        this.label = label;
        this.firstLootTier = firstLootTier;
        this.lootAmount = lootAmount;
        this.price = price;
        this.currency = currency;
    }

    /** This many of it (a Grapple Rod: one, with all its uses). */
    ItemStack create(int amount) {
        switch (this) {
            case WIND_CHARGE:
                return WindCharge.item(amount);
            case LAUNCH_PAD:
                return LaunchPad.item(amount);
            case GRAPPLE_ROD:
                return GrappleRod.item(GrappleRod.USES);
            case DECOY:
                return Decoy.item(amount);
            case RECALL:
                return Recall.item(amount);
            case SMOKE_BOMB:
                return SmokeBomb.item(amount);
            case BED_LOCK:
                return BedLock.item(amount);
            default:
                return Sonar.item(amount);
        }
    }

    /** True if it is given in a mode's kit, never in its loot or its shop: the Bed Lock, one a life. */
    boolean kitOnly() {
        return firstLootTier == 0;
    }

    /** True if it shows or hides players, so never in a mode where they are invisible (Abel's list). */
    boolean notWhenInvisible() {
        return this == SMOKE_BOMB || this == SONAR;
    }

    /** Its item of the shop: in the Utility tab, at {@link #price}. */
    ShopItem shopItem() {
        return ShopItem.of(id, label, ShopItem.Category.UTILITY, ShopItem.Kind.ITEM, materialOf(this), 1)
                .costs(price, currency).build();
    }

    /** The material of its item. */
    static Material materialOf(GameItem item) {
        switch (item) {
            case WIND_CHARGE:
                return WindCharge.MATERIAL;
            case LAUNCH_PAD:
                return LaunchPad.MATERIAL;
            case GRAPPLE_ROD:
                return GrappleRod.MATERIAL;
            case DECOY:
                return Decoy.MATERIAL;
            case RECALL:
                return Recall.MATERIAL;
            case SMOKE_BOMB:
                return SmokeBomb.MATERIAL;
            case BED_LOCK:
                return BedLock.MATERIAL;
            default:
                return Sonar.MATERIAL;
        }
    }

    /** The name its item starts with: its colour and its label (a Grapple Rod's tells its uses after). */
    String displayName() {
        return colour() + label;
    }

    ChatColor colour() {
        switch (this) {
            case WIND_CHARGE:
                return ChatColor.AQUA;
            case LAUNCH_PAD:
                return ChatColor.GREEN;
            case GRAPPLE_ROD:
                return ChatColor.GOLD;
            case DECOY:
                return ChatColor.LIGHT_PURPLE;
            case RECALL:
                return ChatColor.DARK_AQUA;
            case SMOKE_BOMB:
                return ChatColor.GRAY;
            case BED_LOCK:
                return ChatColor.RED;
            default:
                return ChatColor.YELLOW;
        }
    }

    /** Which of them this item is, or null. */
    static GameItem of(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (!meta.hasDisplayName()) {
            return null;
        }
        return named(item.getType(), meta.getDisplayName());
    }

    /** Which of them an item of this material and this name is, or null: without a server, for the tests. */
    static GameItem named(Material material, String displayName) {
        if (displayName == null) {
            return null;
        }
        for (GameItem value : values()) {
            if (materialOf(value) == material && displayName.startsWith(value.displayName())
                    && (displayName.length() == value.displayName().length()
                        || displayName.startsWith(value.displayName() + ChatColor.GRAY))) {
                return value;
            }
        }
        return null;
    }

    /** The one of this id ("wind_charge", "Wind-Charge" too), or null. */
    static GameItem byId(String id) {
        if (id == null) {
            return null;
        }
        String key = id.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        for (GameItem value : values()) {
            if (value.id.equals(key)) {
                return value;
            }
        }
        return null;
    }

    /** Their ids, for the messages and /items. */
    static List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (GameItem value : values()) {
            ids.add(value.id);
        }
        return ids;
    }

    /**
     * A loot table of a mode with these new items added: each from its {@link #firstLootTier} on, as
     * "id amount" (the entries of the loot tables of the Battle Royale, Fireball Royale and Bed Hunt).
     */
    static List<String> loot(String[] table, int tier, Collection<GameItem> offered) {
        List<String> entries = new ArrayList<>(Arrays.asList(table));
        for (GameItem item : offered) {
            if (!item.kitOnly() && tier >= item.firstLootTier) {
                entries.add(item.lootAmount > 1 ? item.id + " " + item.lootAmount : item.id);
            }
        }
        return entries;
    }

    /** The ones of these to sell in a shop: all but the kit's. */
    static List<GameItem> sold(Collection<GameItem> offered) {
        List<GameItem> sold = new ArrayList<>();
        for (GameItem item : offered) {
            if (!item.kitOnly()) {
                sold.add(item);
            }
        }
        return Collections.unmodifiableList(sold);
    }

    /** An item of this material with this name and this lore (grey lines). */
    static ItemStack named(Material material, int amount, short data, String name, String... lore) {
        ItemStack item = new ItemStack(material, Math.max(1, amount), data);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        List<String> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(ChatColor.GRAY + line);
        }
        meta.setLore(lines);
        item.setItemMeta(meta);
        return item;
    }

    /** A firework star of this colour, so named (the Wind Charge, the Smoke Bomb: a ball to throw). */
    static ItemStack star(int amount, Color colour, String name, String... lore) {
        ItemStack item = named(Material.FIREWORK_CHARGE, amount, (short) 0, name, lore);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof FireworkEffectMeta) {
            ((FireworkEffectMeta) meta).setEffect(FireworkEffect.builder().withColor(colour).build());
            // the star's own lines (Small Ball, its colour) are not what it does
            meta.addItemFlags(ItemFlag.HIDE_POTION_EFFECTS);
            item.setItemMeta(meta);
        }
        return item;
    }
}
