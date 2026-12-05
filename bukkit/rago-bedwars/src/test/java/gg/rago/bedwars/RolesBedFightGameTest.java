package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class RolesBedFightGameTest {

    @Test
    void theFourRolesOfATeamOfRankedBedwars() {
        assertEquals(Arrays.asList(RbwRole.BRIDGER, RbwRole.RUSHER, RbwRole.DEFENDER, RbwRole.SUPPORT),
                Arrays.asList(RbwRole.values()), "the menu in the order of the plan: bridger, rusher, defender, support");
        assertEquals(EnumSet.allOf(RbwRole.class), EnumSet.copyOf(RbwRole.FILL_ORDER), "every role can be given");
        for (RbwRole role : RbwRole.values()) {
            assertFalse(role.lore.isEmpty(), role + ": its lines in the menu");
            for (String line : role.lore) {
                assertTrue(line.length() <= 32, role + ": a short line in the menu: " + line);
            }
            assertFalse(role.job.isEmpty());
            assertFalse(role.summary.isEmpty());
        }
    }

    @Test
    void whoChoseNoneGetsTheFirstFreeRole() {
        // a 2v2 that chose nothing: a rusher and a defender, as in RBW
        assertEquals(map("a", RbwRole.RUSHER, "b", RbwRole.DEFENDER),
                RbwRole.fill(Arrays.asList("a", "b"), Collections.<String, RbwRole>emptyMap()));
        // the choices kept, the others in the order of the fill
        assertEquals(map("a", RbwRole.DEFENDER, "b", RbwRole.RUSHER),
                RbwRole.fill(Arrays.asList("a", "b"), map("a", RbwRole.DEFENDER)));
        assertEquals(map("a", RbwRole.RUSHER, "b", RbwRole.SUPPORT),
                RbwRole.fill(Arrays.asList("a", "b"), map("b", RbwRole.SUPPORT)));
        // a 4v4: the four roles, one each
        Map<String, RbwRole> four = RbwRole.fill(Arrays.asList("a", "b", "c", "d"), map("c", RbwRole.RUSHER));
        assertEquals(RbwRole.RUSHER, four.get("c"));
        assertEquals(EnumSet.allOf(RbwRole.class), EnumSet.copyOf(four.values()));
        assertEquals(Arrays.asList("a", "b", "c", "d"), new ArrayList<>(four.keySet()), "in the order of the players");
        // the same role twice: the first keeps it, the other gets a free one
        Map<String, RbwRole> twice = RbwRole.fill(Arrays.asList("a", "b"), map("a", RbwRole.BRIDGER, "b", RbwRole.BRIDGER));
        assertEquals(RbwRole.BRIDGER, twice.get("a"));
        assertEquals(RbwRole.RUSHER, twice.get("b"));
        // a fifth player: no role left, the kit of Bed Fight alone
        Map<String, RbwRole> five = RbwRole.fill(Arrays.asList("a", "b", "c", "d", "e"), Collections.<String, RbwRole>emptyMap());
        assertEquals(4, five.size());
        assertNull(five.get("e"));
    }

    @Test
    void eachRoleHasItsItemsAtEachLife() {
        assertEquals(Arrays.asList("WOOL 64", "EGG 1"), describe(RbwRole.BRIDGER.extras()), "a second stack of wool, a Bridge Egg");
        assertEquals(Collections.emptyList(), describe(RbwRole.RUSHER.extras()), "the rusher: their tools and Speed, no item");
        assertEquals(Arrays.asList("ENDER_STONE 16", "WOOD 16"), describe(RbwRole.DEFENDER.extras()), "to mend the defense");
        assertEquals(Arrays.asList("FIREBALL 1", "GOLDEN_APPLE 2"), describe(RbwRole.SUPPORT.extras()));
    }

    @Test
    void theItemsGoInTheFirstFreeSlots() {
        ItemStack[] kit = new ItemStack[36];
        kit[0] = new ItemStack(Material.WOOD_SWORD);
        kit[1] = new ItemStack(Material.WOOD_PICKAXE);
        kit[2] = new ItemStack(Material.WOOD_AXE);
        kit[3] = new ItemStack(Material.SHEARS);
        kit[4] = new ItemStack(Material.WOOL, 64);
        kit[6] = new ItemStack(Material.AIR);
        ItemStack[] with = RbwRole.withExtras(kit, Arrays.asList(RbwRole.SUPPORT.extras()));
        assertNotSame(kit, with);
        assertNull(kit[5], "the kit given is not changed");
        assertEquals(Material.FIREBALL, with[5].getType(), "the first free slot of the hotbar");
        assertEquals(Material.GOLDEN_APPLE, with[6].getType(), "air is free");
        assertEquals(Material.WOOL, with[4].getType());
        ItemStack[] full = new ItemStack[2];
        full[0] = new ItemStack(Material.STONE);
        full[1] = new ItemStack(Material.STONE);
        assertEquals(Arrays.asList("STONE 1", "STONE 1"), describe(RbwRole.withExtras(full, Arrays.asList(RbwRole.BRIDGER.extras()))),
                "no room: not given");
    }

    @Test
    void theRusherDigsFaster() {
        assertEquals(2, RbwRole.efficiency(RbwRole.RUSHER, Material.WOOD_PICKAXE));
        assertEquals(2, RbwRole.efficiency(RbwRole.RUSHER, Material.STONE_AXE));
        assertEquals(1, RbwRole.efficiency(RbwRole.RUSHER, Material.SHEARS));
        assertEquals(0, RbwRole.efficiency(RbwRole.RUSHER, Material.WOOD_SWORD));
        for (RbwRole role : Arrays.asList(RbwRole.BRIDGER, RbwRole.DEFENDER, RbwRole.SUPPORT)) {
            assertEquals(0, RbwRole.efficiency(role, Material.WOOD_PICKAXE), role + ": the Efficiency I of Bed Fight only");
            assertEquals(0, RbwRole.efficiency(role, Material.SHEARS), role.name());
        }
        assertEquals(10, RbwRole.RUSH_SPEED_SECONDS);
    }

    @Test
    void theNumberOfEachRoleInWords() {
        assertEquals("1 bed broken", RbwRole.statText(RbwRole.RUSHER, 1));
        assertEquals("2 beds broken", RbwRole.statText(RbwRole.RUSHER, 2));
        assertEquals("0 blocks placed", RbwRole.statText(RbwRole.BRIDGER, 0));
        assertEquals("154 blocks placed", RbwRole.statText(RbwRole.BRIDGER, 154));
        assertEquals("1 enemy stopped at the bed", RbwRole.statText(RbwRole.DEFENDER, 1));
        assertEquals("3 enemies stopped at the bed", RbwRole.statText(RbwRole.DEFENDER, 3));
        assertEquals("1 assist", RbwRole.statText(RbwRole.SUPPORT, 1));
        assertEquals("4 assists", RbwRole.statText(RbwRole.SUPPORT, 4));
        assertEquals("Beds Broken", RbwRole.RUSHER.statName);
        assertEquals("Assists", RbwRole.SUPPORT.statName);
    }

    @Test
    void theAlarmTheStopsAndTheAssists() {
        assertTrue(RbwRole.within(5, 3, 5, RolesBedFightGame.ALARM_RADIUS), "about 7.7 blocks away: the alarm");
        assertFalse(RbwRole.within(6, 0, 6, RolesBedFightGame.ALARM_RADIUS), "8.5 blocks away: not yet");
        assertTrue(RbwRole.within(8, 0, 6, RolesBedFightGame.STOP_RADIUS), "10 blocks across: a stop");
        assertFalse(RbwRole.within(8, 0, 6.1, RolesBedFightGame.STOP_RADIUS));
        assertTrue(RolesBedFightGame.assisted(1_000L, 11_000L), "a hit 10 seconds before the kill");
        assertFalse(RolesBedFightGame.assisted(1_000L, 11_001L));
        assertEquals(3, RolesBedFightGame.READY_COUNTDOWN);
    }

    @Test
    void fifteenSecondsToChooseByDefault() throws Exception {
        assertEquals(15, BedwarsSettings.read(new YamlConfiguration()).rolesChoiceSeconds());
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("rbw-roles:\n  secondes-choix: 30\n");
        assertEquals(30, BedwarsSettings.read(config).rolesChoiceSeconds());
        for (String wrong : Arrays.asList("4", "61")) {
            YamlConfiguration bad = new YamlConfiguration();
            bad.loadFromString("rbw-roles:\n  secondes-choix: " + wrong + "\n");
            assertThrows(IllegalArgumentException.class, () -> BedwarsSettings.read(bad), wrong);
        }
    }

    private static List<String> describe(ItemStack[] items) {
        List<String> out = new ArrayList<>();
        for (ItemStack item : items) {
            if (item != null) {
                out.add(item.getType() + " " + item.getAmount());
            }
        }
        return out;
    }

    private static Map<String, RbwRole> map(Object... pairs) {
        Map<String, RbwRole> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], (RbwRole) pairs[i + 1]);
        }
        return map;
    }
}
