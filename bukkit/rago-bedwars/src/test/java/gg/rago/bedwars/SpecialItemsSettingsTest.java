package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.bedwars.BedwarsSettings.Kind;
import gg.rago.bedwars.BedwarsSettings.SpecialItems;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Where the new items go (objets-speciaux.<item>.jeux) and their values. */
class SpecialItemsSettingsTest {

    /** The modes Abel's list keeps them out of: Bridge Race, and the classic ones. */
    private static final Set<Kind> NEVER = EnumSet.of(Kind.BRIDGE_RACE, Kind.CLASSIC, Kind.BED_FIGHT, Kind.TOP_BRIDGE, Kind.INVIS);

    private static YamlConfiguration bundled() throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/resources/config.yml"),
                StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    @Test
    void theDefaultsPutEachItemInItsModes() {
        SpecialItems items = SpecialItems.DEFAULT;
        assertEquals(Arrays.asList(GameItem.WIND_CHARGE, GameItem.LAUNCH_PAD), items.offered(Kind.RISING_VOID));
        assertEquals(Arrays.asList(GameItem.WIND_CHARGE, GameItem.LAUNCH_PAD, GameItem.GRAPPLE_ROD, GameItem.DECOY,
                GameItem.SONAR), items.offered(Kind.BATTLE_ROYALE));
        assertEquals(Arrays.asList(GameItem.WIND_CHARGE, GameItem.RECALL, GameItem.BED_LOCK), items.offered(Kind.FIREBALL_ROYALE));
        assertEquals(Arrays.asList(GameItem.GRAPPLE_ROD, GameItem.DECOY, GameItem.SONAR), items.offered(Kind.BED_HUNT));
        assertEquals(Arrays.asList(GameItem.GRAPPLE_ROD, GameItem.RECALL), items.offered(Kind.RAIL_RUSH));
        assertEquals(Arrays.asList(GameItem.DECOY, GameItem.RECALL, GameItem.BED_LOCK), items.offered(Kind.EMERALD_RUSH));
        assertEquals(Collections.singletonList(GameItem.SMOKE_BOMB), items.offered(Kind.RUSH_TO_MID));
        assertEquals(Collections.singletonList(GameItem.SMOKE_BOMB), items.offered(Kind.TOWER_FAST));
        // Breach (16/12): in its shop, the items of a game of sites: hide a push, fake one, find who holds a site
        assertEquals(Arrays.asList(GameItem.DECOY, GameItem.SMOKE_BOMB, GameItem.SONAR), items.offered(Kind.BREACH));
        for (Kind kind : NEVER) {
            assertEquals(Collections.emptyList(), items.offered(kind), kind + ": none");
        }
    }

    @Test
    void theBundledConfigSaysTheSameAsTheDefaults() throws Exception {
        SpecialItems bundled = BedwarsSettings.read(bundled()).specialItems();
        SpecialItems none = BedwarsSettings.read(new YamlConfiguration()).specialItems();
        for (Kind kind : Kind.values()) {
            assertEquals(SpecialItems.DEFAULT.offered(kind), bundled.offered(kind), kind.toString());
            assertEquals(SpecialItems.DEFAULT.offered(kind), none.offered(kind), kind.toString());
        }
        for (GameItem item : GameItem.values()) {
            assertEquals(SpecialItems.DEFAULT.waitMs(item), bundled.waitMs(item), item.id);
        }
        assertEquals(3, bundled.decoySeconds);
        assertEquals(8, bundled.recallSeconds);
        assertEquals(6, bundled.smokeSeconds);
        assertEquals(3.0, bundled.smokeRadius, 0.0);
        assertEquals(4, bundled.lockSeconds);
        assertEquals(5.0, bundled.lockDistance, 0.0);
        assertEquals(3, bundled.sonarSeconds);
        assertEquals(24.0, bundled.sonarRadius, 0.0);
        assertEquals(WindBoost.FORWARD, bundled.grappleSpeed, 0.0, "the leap's 1.6");
        assertEquals(LaunchPad.UP, bundled.padUp, 0.0, "the lobby's slime pad");
    }

    @Test
    void aModeMayBeGivenOrTakenAnItem() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("objets-speciaux.sonar.jeux", Collections.emptyList());
        config.set("objets-speciaux.wind_charge.jeux", Arrays.asList("rising-void", "tower-fast"));
        SpecialItems items = BedwarsSettings.read(config).specialItems();
        assertFalse(items.offers(GameItem.SONAR, Kind.BATTLE_ROYALE), "[]: nowhere");
        assertTrue(items.offers(GameItem.WIND_CHARGE, Kind.TOWER_FAST));
        assertFalse(items.offers(GameItem.WIND_CHARGE, Kind.BATTLE_ROYALE));
        List<GameItem> tower = items.offered(Kind.TOWER_FAST);
        assertEquals(Arrays.asList(GameItem.WIND_CHARGE, GameItem.SMOKE_BOMB), tower);
    }

    @Test
    void neverInBridgeRaceNorASmokeBombOrASonarInInvis() {
        YamlConfiguration bridge = new YamlConfiguration();
        bridge.set("objets-speciaux.grapple_rod.jeux", Collections.singletonList("bridge-race"));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(bridge));
        assertTrue(error.getMessage().startsWith("objets-speciaux.grapple_rod.jeux"), error.getMessage());
        for (String item : new String[] {"smoke_bomb", "sonar"}) {
            YamlConfiguration invis = new YamlConfiguration();
            invis.set("objets-speciaux." + item + ".jeux", Collections.singletonList("invis"));
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(invis), item);
        }
        YamlConfiguration decoy = new YamlConfiguration();
        decoy.set("objets-speciaux.decoy.jeux", Collections.singletonList("invis"));
        assertTrue(BedwarsSettings.read(decoy).specialItems().offers(GameItem.DECOY, Kind.INVIS), "a decoy may go there");
        YamlConfiguration unknown = new YamlConfiguration();
        unknown.set("objets-speciaux.decoy.jeux", Collections.singletonList("nowhere"));
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(unknown));
    }

    @Test
    void theValuesStayInTheirBounds() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("objets-speciaux.grapple_rod.vitesse-max", 5.0);
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(config));
        YamlConfiguration wait = new YamlConfiguration();
        wait.set("objets-speciaux.wind_charge.attente-ms", -1);
        assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(wait));
        YamlConfiguration fine = new YamlConfiguration();
        fine.set("objets-speciaux.recall.secondes", 12);
        fine.set("objets-speciaux.wind_charge.attente-ms", 1500);
        SpecialItems items = BedwarsSettings.read(fine).specialItems();
        assertEquals(12, items.recallSeconds);
        assertEquals(1500, items.waitMs(GameItem.WIND_CHARGE));
    }

    @Test
    void risingVoidSupplyChestsMayHoldTheNewItems() {
        String[] loot = RisingVoidGame.loot(Arrays.asList(GameItem.WIND_CHARGE, GameItem.LAUNCH_PAD, GameItem.BED_LOCK));
        assertEquals(RisingVoidGame.LOOT.length + 2, loot.length, "but the Bed Lock, a kit's");
        assertTrue(Arrays.asList(loot).containsAll(Arrays.asList("wind_charge", "launch_pad")));
        for (int first = 0; first < loot.length; first++) {
            for (int second = 0; second < loot.length - 1; second++) {
                String[] two = RisingVoidGame.twoItems(loot, first, second);
                assertFalse(two[0].equals(two[1]), "two different items");
            }
        }
        assertEquals(Arrays.asList(RisingVoidGame.LOOT), Arrays.asList(RisingVoidGame.loot(Collections.emptyList())));
    }

    @Test
    void aShopGetsTheNewItemsOnce() {
        ShopCatalog fast = ShopCatalog.standard().only(Arrays.asList("wool", "tnt"));
        ShopCatalog with = fast.withItems(GameItem.sold(Arrays.asList(GameItem.DECOY, GameItem.RECALL, GameItem.BED_LOCK)));
        assertEquals("decoy", with.byId("decoy").id());
        assertEquals("recall", with.byId("recall").id());
        assertEquals(null, with.byId("bed_lock"), "never sold");
        assertEquals(with.all().size(), with.withItems(GameItem.sold(Collections.singletonList(GameItem.DECOY))).all().size(),
                "not twice");
        assertTrue(with.reduced());
    }
}
