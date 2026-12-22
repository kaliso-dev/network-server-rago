package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Frontier, the second map of Rail Rush: every test of Rago Railway ({@link RailRushMapTest})
 * holds on it, since it keeps its plan block for block (the lines, the halts, their pads and signals,
 * the depots, the gaps, the ways on foot); and it is made of sandstone, canyon rock and acacia.
 */
class RagoFrontierMapTest extends RailRushMapTest {

    @Override
    CtfMaps.Plan plan() {
        return RagoFrontierMap.plan();
    }

    @Override
    String world() {
        return RagoFrontierMap.WORLD;
    }

    @Override
    BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(world());
        RagoFrontierMap.layout(map);
        return map;
    }

    /** The plan of Rago Railway block for block, and its points: Rail Rush plays the same on both maps. */
    @Test
    void itsPlanAndPointsAreThoseOfRagoRailway() {
        CtfMaps.Plan railway = RailRushMap.plan();
        CtfMaps.Plan frontier = plan();
        assertEquals(railway.blocks.keySet(), frontier.blocks.keySet(), "a block where Rago Railway has one, none elsewhere");
        for (Map.Entry<Long, CtfMaps.Piece> entry : railway.blocks.entrySet()) {
            CtfMaps.Piece before = entry.getValue();
            CtfMaps.Piece after = frontier.blocks.get(entry.getKey());
            boolean kept = before.material == Material.RAILS || before.material == Material.WOOL
                    || before.material == Material.STAINED_CLAY || before.material == Material.GOLD_BLOCK
                    || before.material == Material.COAL_BLOCK || before.material == Material.GLOWSTONE
                    || before.material == Material.STONE && Instance.yOf(entry.getKey()) >= RailRushMap.FLOOR;
            if (kept) {
                assertEquals(before.material, after.material, "the rails, the track beds, the depots, the colours, the lights");
                assertEquals(before.data, after.data);
            }
            assertEquals(railway.solid(Instance.xOf(entry.getKey()), Instance.yOf(entry.getKey()),
                    Instance.zOf(entry.getKey())), frontier.solid(Instance.xOf(entry.getKey()), Instance.yOf(entry.getKey()),
                    Instance.zOf(entry.getKey())), "solid where it was solid");
        }
        BedwarsMap railwayMap = new BedwarsMap(RailRushMap.WORLD);
        RailRushMap.layout(railwayMap);
        BedwarsMap map = map();
        for (TeamColor color : new TeamColor[] {TeamColor.RED, TeamColor.BLUE}) {
            assertEquals(railwayMap.team(color).spawn, map.team(color).spawn, color + ": the spawn");
            assertEquals(railwayMap.team(color).bed, map.team(color).bed, color + ": the bed");
        }
    }

    /** Nothing of the grey railway: sandstone and canyon rock, acacia; no stone but the track beds. */
    @Test
    void itIsARailroadOfTheFarWest() {
        int sandstone = 0;
        int acacia = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : plan().blocks.entrySet()) {
            CtfMaps.Piece piece = entry.getValue();
            Material material = piece.material;
            assertTrue(material != Material.COBBLESTONE && material != Material.MOSSY_COBBLESTONE && material != Material.SMOOTH_BRICK,
                    "nothing of the Railway: " + material);
            if (material == Material.STONE) {
                assertTrue(Instance.yOf(entry.getKey()) == RailRushMap.FLOOR && piece.data != 0, "stone only for the track beds");
            }
            if (material == Material.SANDSTONE || material == Material.RED_SANDSTONE || material == Material.HARD_CLAY) {
                sandstone++;
            }
            if (material == Material.LOG_2 || material == Material.WOOD_STEP && (piece.data & 7) == 4) {
                acacia++;
            }
        }
        assertTrue(sandstone > 3000, sandstone + " blocks of sandstone and canyon rock");
        assertTrue(acacia > 50, acacia + " blocks of acacia");
    }
}
