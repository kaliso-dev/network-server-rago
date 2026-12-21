package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** protect-our-base in config.yml: its values, their bounds, the order of its events. */
class ProtectOurBaseRulesTest {

    @Test
    void withoutTheSectionTheDefaultsApply() {
        ProtectOurBaseRules rules = ProtectOurBaseRules.read(new YamlConfiguration());
        ProtectOurBaseRules base = ProtectOurBaseRules.DEFAULT;
        assertEquals(90, rules.fortifySeconds, "a minute and a half to fortify");
        assertEquals(2, rules.fortifyForge, "the forges twice as fast meanwhile");
        assertEquals(base.coreBase, rules.coreBase);
        assertEquals(base.corePerPlayer, rules.corePerPlayer);
        assertEquals(base.platingPoints, rules.platingPoints);
        assertEquals(base.mendSeconds, rules.mendSeconds);
        assertEquals(base.mendQuietSeconds, rules.mendQuietSeconds);
        assertEquals(base.alertSeconds, rules.alertSeconds);
        assertEquals(30 * 60, rules.decayAt, "the Core Decay at 30 minutes");
        assertEquals(60, rules.decayEverySeconds, "a point a minute");
        assertArrayEquals(new int[] {420, 720, 1020, 1320, 2400, 3000}, rules.events(),
                "Diamond II 7, Emerald II 12, Diamond III 17, Emerald III 22, the collapse 40, the end 50 (minutes)");
        assertTrue(rules.decayAt > rules.events()[3] && rules.decayAt < rules.events()[4],
                "the decay after the last tier, before the collapse");
    }

    @Test
    void theCoreHasMorePointsInABiggerTeam() {
        ProtectOurBaseRules rules = ProtectOurBaseRules.DEFAULT;
        assertEquals(3, rules.corePoints(1), "1v1");
        assertEquals(4, rules.corePoints(2), "2v2");
        assertEquals(5, rules.corePoints(3), "3v3");
        assertEquals(6, rules.corePoints(4), "4v4");
        assertEquals(3, rules.corePoints(0), "a team counts one player at least");
    }

    @Test
    void theValuesOfTheSectionAreRead() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("protect-our-base.fortification-secondes", 0);
        config.set("protect-our-base.forge-fortification", 3);
        config.set("protect-our-base.coeur-pv-base", 5);
        config.set("protect-our-base.coeur-pv-par-joueur", 0);
        config.set("protect-our-base.blindage-pv", 3);
        config.set("protect-our-base.reparation-secondes", 30);
        config.set("protect-our-base.reparation-calme-secondes", 10);
        config.set("protect-our-base.alerte-secondes", 2);
        config.set("protect-our-base.usure-minutes", 20.5);
        config.set("protect-our-base.usure-secondes", 30);
        config.set("protect-our-base.evenements.fin-des-lits", 25);
        ProtectOurBaseRules rules = ProtectOurBaseRules.read(config);
        assertEquals(0, rules.fortifySeconds, "no fortification");
        assertEquals(3, rules.fortifyForge);
        assertEquals(5, rules.corePoints(4), "the same Core for every team size");
        assertEquals(3, rules.platingPoints);
        assertEquals(30, rules.mendSeconds);
        assertEquals(10, rules.mendQuietSeconds);
        assertEquals(2, rules.alertSeconds);
        assertEquals(1230, rules.decayAt);
        assertEquals(30, rules.decayEverySeconds);
        assertEquals(1500, rules.events()[4]);
    }

    private static void refused(String path, Object value) {
        YamlConfiguration config = new YamlConfiguration();
        config.set("protect-our-base." + path, value);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> ProtectOurBaseRules.read(config),
                path + " " + value);
        assertTrue(error.getMessage().startsWith("protect-our-base." + path), error.getMessage());
    }

    @Test
    void aValueOutOfItsBoundsMakesTheConfigInvalid() {
        refused("fortification-secondes", 301);
        refused("fortification-secondes", -1);
        refused("forge-fortification", 0);
        refused("coeur-pv-base", 0);
        refused("coeur-pv-par-joueur", 6);
        refused("blindage-pv", 0);
        refused("reparation-secondes", 5);
        refused("usure-secondes", 5);
        refused("usure-minutes", 0);
        refused("usure-minutes", 45);
        refused("evenements.emeraude-2", 6);
        refused("evenements.fin-de-partie", 200);
    }

    @Test
    void theFortificationIsOverBeforeTheFirstEvent() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("protect-our-base.fortification-secondes", 240);
        config.set("protect-our-base.evenements.diamant-2", 4);
        assertThrows(IllegalArgumentException.class, () -> ProtectOurBaseRules.read(config));
        config.set("protect-our-base.evenements.diamant-2", 5);
        assertEquals(240, ProtectOurBaseRules.read(config).fortifySeconds);
    }
}
