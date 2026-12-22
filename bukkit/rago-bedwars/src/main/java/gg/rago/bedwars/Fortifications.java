package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import gg.rago.bedwars.ShopItem.Currency;
import gg.rago.bedwars.ShopItem.Kind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;

/**
 * What the Architect of Protect Our Base sells ({@link ProtectOurBaseGame}), next to the item shop
 * and the upgrades, which stay those of Bed Wars: the blocks of the fortifications, harder than the
 * shop's (blocks of Minecraft 1.8 only, their hardness the game's own), and the upgrades of the
 * team's Core. The prices are choices of Claude, to set in game with Abel.
 */
final class Fortifications {

    /** What an offer is: blocks to place, or an upgrade of the team's Core. */
    enum OfferKind { BLOCKS, CORE_PLATING, CORE_MENDING }

    /** One offer of the Architect. */
    static final class Offer {
        final String id;
        final String name;
        final OfferKind kind;
        /** What the player gets, for blocks (bought as an item of the shop); null for an upgrade. */
        final ShopItem item;
        final Material icon;
        final List<String> lore;
        /** The price of each tier: one for blocks and Core Mending, one a tier for Core Plating. */
        final int[] prices;
        final Currency currency;

        Offer(String id, String name, OfferKind kind, ShopItem item, Material icon, List<String> lore, int[] prices,
                Currency currency) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.item = item;
            this.icon = icon;
            this.lore = Collections.unmodifiableList(new ArrayList<>(lore));
            this.prices = prices.clone();
            this.currency = currency;
        }

        /** The price of the tier after the tiers bought (0 for the first). */
        int price(int bought) {
            return prices[Math.min(bought, prices.length - 1)];
        }
    }

    /** The Rampart Bricks: nether brick, a pickaxe needed (hardness 2). */
    static final String RAMPART = "rampart_bricks";
    /** Iron Plating: blocks of iron, a pickaxe of stone at least to break them in time (hardness 5). */
    static final String PLATING_BLOCKS = "iron_plating";
    /** Arrow Slits: iron bars to see and shoot through. */
    static final String SLITS = "arrow_slits";
    /** Cobwebs to slow down the attackers. */
    static final String COBWEB = "cobweb";
    /** The Team Gate: an iron door only its team opens (a right click). */
    static final String GATE = "team_gate";
    static final String CORE_PLATING = "core_plating";
    static final String CORE_MENDING = "core_mending";

    private static final List<Offer> OFFERS = Collections.unmodifiableList(Arrays.asList(
            blocks(RAMPART, "Rampart Bricks", Material.NETHER_BRICK, 16, 16, Currency.IRON,
                    "Harder than clay: a pickaxe is needed."),
            blocks(PLATING_BLOCKS, "Iron Plating", Material.IRON_BLOCK, 4, 6, Currency.GOLD,
                    "Very hard, and TNT can't break it:", "bring a stone pickaxe or better."),
            blocks(SLITS, "Arrow Slits", Material.IRON_FENCE, 8, 12, Currency.IRON,
                    "Iron bars: see and shoot through them."),
            blocks(COBWEB, "Cobweb", Material.WEB, 4, 12, Currency.IRON,
                    "Slows down whoever walks into it."),
            blocks(GATE, "Team Gate", Material.IRON_DOOR, 1, 6, Currency.GOLD,
                    "An iron door: only your team", "opens it, with a right click."),
            new Offer(CORE_PLATING, "Core Plating", OfferKind.CORE_PLATING, null, Material.IRON_CHESTPLATE,
                    Arrays.asList("Your Core gets more points,", "now and at most. Two tiers."), new int[] {2, 4},
                    Currency.DIAMOND),
            new Offer(CORE_MENDING, "Core Mending", OfferKind.CORE_MENDING, null, Material.NETHER_STAR,
                    Arrays.asList("Your Core gets its points back,", "one at a time, while nobody hits it.",
                            "Stops at the Core Decay."), new int[] {4}, Currency.DIAMOND)));

    private Fortifications() {
    }

    private static Offer blocks(String id, String name, Material material, int amount, int price, Currency currency,
            String... lore) {
        ShopItem item = ShopItem.of(id, name, Category.BLOCKS, Kind.ITEM, material, amount).costs(price, currency).build();
        return new Offer(id, amount + " " + name, OfferKind.BLOCKS, item, material, Arrays.asList(lore), new int[] {price},
                currency);
    }

    /** Every offer, in the order of the menu. */
    static List<Offer> offers() {
        return OFFERS;
    }

    /** The offer of this id, or null. */
    static Offer byId(String id) {
        for (Offer offer : OFFERS) {
            if (offer.id.equals(id)) {
                return offer;
            }
        }
        return null;
    }

    /** The roman number of a tier: "I", "II". */
    static String roman(int tier) {
        return tier == 1 ? "I" : tier == 2 ? "II" : tier == 3 ? "III" : String.valueOf(tier);
    }
}
