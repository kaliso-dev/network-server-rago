package gg.rago.bedwars;

import gg.rago.bedwars.ShopItem.Category;
import gg.rago.bedwars.ShopItem.Currency;
import gg.rago.lobby.api.Challenge;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import org.bukkit.Material;

/**
 * What each challenge of Bed Wars Challenges ({@link Challenge}) forbids, apart from the game: the
 * items of the shop it does not sell, the items it does not let the player hold or pick up, the
 * team upgrades, the blocks near the bed, and when a game won keeps it. The same items for the
 * shop, the ground and the inventory (a teammate's gift too). Immutable.
 */
final class ChallengeRules {

    /** The swords other than the wooden one. */
    static final Set<Material> SWORDS = Collections.unmodifiableSet(EnumSet.of(Material.STONE_SWORD, Material.IRON_SWORD,
            Material.GOLD_SWORD, Material.DIAMOND_SWORD));
    /** The tools: every pickaxe, every axe, the shears. */
    static final Set<Material> TOOLS = Collections.unmodifiableSet(EnumSet.copyOf(Arrays.asList(Material.WOOD_PICKAXE,
            Material.STONE_PICKAXE, Material.IRON_PICKAXE, Material.GOLD_PICKAXE, Material.DIAMOND_PICKAXE, Material.WOOD_AXE,
            Material.STONE_AXE, Material.IRON_AXE, Material.GOLD_AXE, Material.DIAMOND_AXE, Material.SHEARS)));
    /** What the iron and gold never takes. */
    static final Set<Material> GEMS = Collections.unmodifiableSet(EnumSet.of(Material.DIAMOND, Material.EMERALD));

    /** The blocks of the shop other than wool: what the wool only does not place. */
    private final Set<Material> blocks;
    /** The utilities of the shop. */
    private final Set<Material> utilities;

    ChallengeRules(ShopCatalog catalog) {
        Set<Material> notWool = EnumSet.noneOf(Material.class);
        for (ShopItem item : catalog.in(Category.BLOCKS)) {
            if (item.material() != Material.WOOL) {
                notWool.add(item.material());
            }
        }
        Set<Material> tools = EnumSet.noneOf(Material.class);
        for (ShopItem item : catalog.in(Category.UTILITY)) {
            tools.add(item.material());
        }
        this.blocks = Collections.unmodifiableSet(notWool);
        this.utilities = Collections.unmodifiableSet(tools);
    }

    Set<Material> blocks() {
        return blocks;
    }

    Set<Material> utilities() {
        return utilities;
    }

    /** Why the shop does not sell this item to a player of this challenge, or null if it does. */
    String shopRefusal(Challenge challenge, ShopItem item) {
        if (challenge == null) {
            return null;
        }
        boolean refused;
        switch (challenge) {
            case NO_ARMOUR:
                refused = item.kind() == ShopItem.Kind.ARMOR;
                break;
            case WOOL_ONLY:
                refused = item.category() == Category.BLOCKS && item.material() != Material.WOOL;
                break;
            case WOODEN_SWORD:
                refused = item.kind() == ShopItem.Kind.SWORD;
                break;
            case NO_UTILITY:
                refused = item.category() == Category.UTILITY;
                break;
            case NO_TOOLS:
                refused = item.kind() == ShopItem.Kind.PICKAXE || item.kind() == ShopItem.Kind.AXE
                        || item.kind() == ShopItem.Kind.SHEARS;
                break;
            case IRON_AND_GOLD:
                refused = item.currency() == Currency.DIAMOND || item.currency() == Currency.EMERALD;
                break;
            default:
                refused = false;
        }
        return refused ? refusal(challenge) : null;
    }

    /** True if a player of this challenge may not hold nor pick up an item of this kind. */
    boolean forbids(Challenge challenge, Material material) {
        if (challenge == null || material == null) {
            return false;
        }
        switch (challenge) {
            case WOOL_ONLY:
                return blocks.contains(material);
            case WOODEN_SWORD:
                return SWORDS.contains(material);
            case NO_UTILITY:
                return utilities.contains(material);
            case NO_TOOLS:
                return TOOLS.contains(material);
            case IRON_AND_GOLD:
                return GEMS.contains(material);
            default:
                return false;
        }
    }

    /** True if a player of this challenge buys no team upgrade and no trap (both are paid in diamonds). */
    static boolean refusesUpgrades(Challenge challenge) {
        return challenge == Challenge.NO_UPGRADES || challenge == Challenge.IRON_AND_GOLD;
    }

    /** True if this block is too near this bed for the open bed: within its radius every way. */
    static boolean nearBed(MapPoint bed, int x, int y, int z) {
        if (bed == null) {
            return false;
        }
        int r = Challenge.OPEN_BED_RADIUS;
        return Math.abs(x - (int) Math.floor(bed.x())) <= r && Math.abs(y - (int) Math.floor(bed.y())) <= r
                && Math.abs(z - (int) Math.floor(bed.z())) <= r;
    }

    /**
     * True if a game ended this way keeps the challenge: the player's team won against teams beaten
     * in play (each its bed broken or its players out by a death: a real win, not the others gone
     * before), the player still standing (not out of the game) and still in it; the speedrun within
     * its time.
     */
    static boolean kept(Challenge challenge, boolean won, boolean standing, boolean here, boolean beatenInPlay, int seconds) {
        if (challenge == null || !won || !standing || !here || !beatenInPlay) {
            return false;
        }
        return challenge != Challenge.SPEEDRUN || seconds <= Challenge.SPEEDRUN_SECONDS;
    }

    /** What a player of this challenge hears when it refuses them something: "Challenge No Armour: no armour for you!" */
    static String refusal(Challenge challenge) {
        String why;
        switch (challenge) {
            case NO_ARMOUR:
                why = "no armour for you!";
                break;
            case WOOL_ONLY:
                why = "wool is your only block!";
                break;
            case WOODEN_SWORD:
                why = "your wooden sword only!";
                break;
            case NO_UTILITY:
                why = "no utility for you!";
                break;
            case NO_TOOLS:
                why = "no tools for you!";
                break;
            case IRON_AND_GOLD:
                why = "no diamonds or emeralds for you!";
                break;
            case NO_UPGRADES:
                why = "no team upgrade or trap for you!";
                break;
            case OPEN_BED:
                why = "no blocks near your own bed!";
                break;
            default:
                why = "not for you!";
        }
        return "Challenge " + challenge.displayName + ": " + why;
    }
}
