package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The rules of Protect Our Base that need no server: the fortification, the gates, the Architect, the sidebar. */
class ProtectOurBaseGameTest {

    @Test
    void nothingIsThrownBeforeTheAssault() {
        for (Material type : new Material[] {Material.ENDER_PEARL, Material.FIREBALL, Material.EGG, Material.SNOW_BALL,
            Material.MONSTER_EGG}) {
            assertTrue(ProtectOurBaseGame.heldBack(type), type + ": pearls, fireballs, Bridge Eggs, Bedbugs, Dream Defenders");
        }
        for (Material type : new Material[] {Material.WOOL, Material.BOW, Material.GOLDEN_APPLE, Material.POTION,
            Material.IRON_DOOR, Material.WATER_BUCKET}) {
            assertFalse(ProtectOurBaseGame.heldBack(type), type + ": blocks, bows, food and potions are fine");
        }
    }

    @Test
    void theNoMansLandIsBetweenTheVeils() {
        assertTrue(ProtectOurBaseGame.inNoMansLand(0));
        assertTrue(ProtectOurBaseGame.inNoMansLand(BastionMap.VEIL_U));
        assertTrue(ProtectOurBaseGame.inNoMansLand(-BastionMap.VEIL_U));
        assertFalse(ProtectOurBaseGame.inNoMansLand(BastionMap.VEIL_U + 1), "behind a Veil: a territory");
        assertFalse(ProtectOurBaseGame.inNoMansLand(-(BastionMap.MINE_U)), "the Mine of a team is in its territory");
        assertFalse(ProtectOurBaseGame.inNoMansLand(BastionMap.BASE_FRONT));
    }

    @Test
    void aTeamGateOpensAndShutsByItsLowerHalf() {
        assertFalse(ProtectOurBaseGame.upperHalf((byte) 1), "a lower half: its facing");
        assertTrue(ProtectOurBaseGame.upperHalf((byte) 8), "an upper half");
        assertTrue(ProtectOurBaseGame.upperHalf((byte) 9), "an upper half, hinge on the right");
        assertEquals(5, ProtectOurBaseGame.toggled((byte) 1), "shut: open");
        assertEquals(1, ProtectOurBaseGame.toggled((byte) 5), "open: shut");
        for (byte data = 0; data < 8; data++) {
            assertEquals(data, ProtectOurBaseGame.toggled(ProtectOurBaseGame.toggled(data)), "twice: as it was");
            assertEquals(data & 3, ProtectOurBaseGame.toggled(data) & 3, "its facing kept");
        }
    }

    @Test
    void theDestructionOfACoreIsToldWithTheBreakersCount() {
        String line = ProtectOurBaseGame.destructionLine("Red Core", "qAbel", 1250);
        assertTrue(ChatColor.stripColor(line).equals("CORE DESTRUCTION > Red Core was destroyed by qAbel's core #1,250!"),
                ChatColor.stripColor(line));
        assertEquals("CORE DESTRUCTION > Red Core was destroyed by qAbel!",
                ChatColor.stripColor(ProtectOurBaseGame.destructionLine("Red Core", "qAbel", 0)), "no count when the lobby has none");
    }

    @Test
    void theSidebarTellsTheNextEventTheAssaultFirst() {
        int[] times = ProtectOurBaseRules.DEFAULT.events();
        int decay = ProtectOurBaseRules.DEFAULT.decayAt;
        assertEquals("Assault in 1:30", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(0, 90, decay, times)));
        assertEquals("Assault in 0:01", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(89, 90, decay, times)));
        assertEquals("Diamond II in 5:30", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(90, 0, decay, times)));
        assertEquals("Emerald III in 0:10", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(1310, 0, decay, times)));
        assertEquals("Core Decay in 8:00", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(1320, 0, decay, times)),
                "the decay between the last tier and the collapse");
        assertEquals("Cores Collapse in 10:00", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(1800, 0, decay, times)));
        assertEquals("Game End in 10:00", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(2400, 0, decay, times)));
        assertEquals("Game End", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(3000, 0, decay, times)));
        int[] noEmeralds = times.clone();
        noEmeralds[1] = -1;
        noEmeralds[3] = -1;
        assertEquals("Diamond III in 1:00", ChatColor.stripColor(ProtectOurBaseGame.nextEvent(960, 0, decay, noEmeralds)),
                "an event that does not come is skipped");
    }

    @Test
    void theArchitectSellsHarderBlocksAndTheUpgradesOfTheCore() {
        Set<String> ids = new HashSet<>();
        int blocks = 0;
        for (Fortifications.Offer offer : Fortifications.offers()) {
            assertTrue(ids.add(offer.id), "one offer an id: " + offer.id);
            assertNotNull(offer.icon);
            assertTrue(offer.price(0) > 0, offer.id);
            assertTrue(!offer.lore.isEmpty(), offer.id + ": what it does");
            if (offer.kind == Fortifications.OfferKind.BLOCKS) {
                blocks++;
                assertNotNull(offer.item, offer.id);
                assertEquals(ShopItem.Category.BLOCKS, offer.item.category(), offer.id + ": in the blocks of the hotbar");
                assertEquals(offer.price(0), offer.item.price(), offer.id);
                assertEquals(offer.currency, offer.item.currency(), offer.id);
                assertTrue(offer.item.material().isBlock() || offer.item.material() == Material.IRON_DOOR,
                        offer.id + ": a block (an iron door placed as one)");
            } else {
                assertNull(offer.item, offer.id + ": an upgrade, no item");
                assertEquals(ShopItem.Currency.DIAMOND, offer.currency, offer.id + ": paid in diamonds, as the team upgrades");
            }
        }
        assertEquals(5, blocks, "Rampart Bricks, Iron Plating, Arrow Slits, Cobweb, Team Gate");
        assertTrue(Fortifications.offers().size() <= ChoiceMenu.ROW * 2, "two rows of the menu at most");
        Fortifications.Offer plating = Fortifications.byId(Fortifications.CORE_PLATING);
        assertTrue(plating.price(1) > plating.price(0), "the second tier dearer");
        assertEquals(plating.price(1), plating.price(5), "no third tier price beyond the last");
        assertNull(Fortifications.byId("nothing"));
        assertEquals(Material.IRON_BLOCK, Fortifications.byId(Fortifications.PLATING_BLOCKS).item.material());
        assertEquals(Material.NETHER_BRICK, Fortifications.byId(Fortifications.RAMPART).item.material(),
                "a block the map never uses: the players' own walls stand out");
    }

    @Test
    void theUpgradesOfACoreAreForSaleWhileTheyMakeSense() {
        Fortifications.Offer plating = Fortifications.byId(Fortifications.CORE_PLATING);
        Fortifications.Offer mending = Fortifications.byId(Fortifications.CORE_MENDING);
        Fortifications.Offer bricks = Fortifications.byId(Fortifications.RAMPART);
        BaseCore core = new BaseCore(4);
        assertNull(ProtectOurBaseGame.state(plating, core));
        assertNull(ProtectOurBaseGame.state(mending, core));
        assertNull(ProtectOurBaseGame.state(bricks, core), "blocks: always for sale");
        core.plate(2);
        core.plate(2);
        assertNotNull(ProtectOurBaseGame.state(plating, core), "every tier bought");
        core.startMending(0L);
        assertNotNull(ProtectOurBaseGame.state(mending, core), "bought already");
        BaseCore late = new BaseCore(4);
        late.startDecay();
        assertNotNull(ProtectOurBaseGame.state(mending, late), "too late in the Core Decay");
        assertNull(ProtectOurBaseGame.state(plating, late), "plating still");
        late.destroy();
        assertNotNull(ProtectOurBaseGame.state(plating, late), "the Core gone");
    }
}
