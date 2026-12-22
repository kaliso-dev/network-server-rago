package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Galleons, the second map of Chained: every test of Rago Moorings ({@link ChainedMapTest}) holds
 * on it, since it keeps all its measures (the deck, the gap, the gun deck under each bow, the rafts and
 * the rowboat, the build limit, the points); and it has its hull, its masts and their sails.
 */
class RagoGalleonsMapTest extends ChainedMapTest {

    private static final Set<Material> BLOCKS = EnumSet.of(Material.WOOD, Material.LOG, Material.STAINED_CLAY,
            Material.WOOL, Material.GLOWSTONE, Material.SEA_LANTERN, Material.FENCE, Material.LADDER,
            Material.SPRUCE_WOOD_STAIRS, Material.COAL_BLOCK, Material.IRON_FENCE, Material.ENDER_STONE, Material.BED_BLOCK);

    @Override
    CtfMaps.Plan plan() {
        return RagoGalleonsMap.plan();
    }

    @Override
    String world() {
        return RagoGalleonsMap.WORLD;
    }

    @Override
    Set<Material> blocks() {
        return BLOCKS;
    }

    @Override
    BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(world());
        RagoGalleonsMap.layout(map);
        return map;
    }

    /** The points are those of Rago Moorings: Chained plays the same on both maps. */
    @Test
    void itsPointsAreThoseOfRagoMoorings() {
        BedwarsMap moorings = new BedwarsMap(ChainedMap.WORLD);
        ChainedMap.layout(moorings);
        BedwarsMap galleons = map();
        for (TeamColor color : new TeamColor[] {TeamColor.RED, TeamColor.BLUE}) {
            assertEquals(moorings.team(color).spawn, galleons.team(color).spawn, color + ": the spawn");
            assertEquals(moorings.team(color).bed, galleons.team(color).bed, color + ": the bed");
        }
        assertEquals(moorings.buildLimit(), galleons.buildLimit());
        assertEquals(moorings.voidY(), galleons.voidY());
    }

    /** The deck and the gap are those of Rago Moorings, block for block: the same outline at the floor's height. */
    @Test
    void itsDeckHasTheOutlineOfTheDocks() {
        CtfMaps.Plan moorings = ChainedMap.plan();
        CtfMaps.Plan galleons = plan();
        for (int x = -ChainedMap.BACK; x <= ChainedMap.BACK; x++) {
            for (int z = -ChainedMap.HALF; z <= ChainedMap.HALF; z++) {
                assertEquals(moorings.solid(x, ChainedMap.FLOOR, z), galleons.solid(x, ChainedMap.FLOOR, z), "the floor at " + x + " " + z);
            }
        }
    }

    /** Under each deck its hull, the team's wool at the waterline; behind each bed the masts, the team's colours on the main sail. */
    @Test
    void eachShipHasItsHullAndItsMasts() {
        CtfMaps.Plan plan = plan();
        int hull = 0;
        for (long key : plan.blocks.keySet()) {
            int y = Instance.yOf(key);
            int x = Instance.xOf(key);
            if (y < ChainedMap.FLOOR && Math.abs(x) >= ChainedMap.FRONT) {
                hull++;
            }
        }
        assertTrue(hull > 2000, hull + " blocks of hull");
        for (int side : new int[] {-1, 1}) {
            TeamColor team = side < 0 ? TeamColor.RED : TeamColor.BLUE;
            CtfMaps.Piece stripe = plan.at(side * ChainedMap.FRONT, ChainedMap.FLOOR - 2, 0);
            assertNotNull(stripe);
            assertEquals(Material.WOOL, stripe.material, team + ": the stripe on the bow");
            assertEquals(team.woolData(), stripe.data, team + ": in the team's colour");
            int mast = side * -RagoGalleonsMap.MAIN_MAST[0];
            assertEquals(Material.LOG, plan.at(mast, RagoGalleonsMap.MAIN_TOP, 0).material, team + ": the main mast up to its top");
            CtfMaps.Piece sail = plan.at(mast - side, ChainedMap.Y + 10, 0);
            assertEquals(Material.WOOL, sail.material, team + ": the main sail");
            assertEquals(team.woolData(), sail.data, team + ": the team's colours across it");
            assertTrue(Math.abs(mast) >= ChainedMap.HIGH_BEHIND, "the masts behind the bed");
        }
    }
}
