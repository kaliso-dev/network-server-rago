package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * Rago Palazzo, the second map of Breach: every test of Rago Kasbah ({@link BreachMapTest}) holds on
 * it, since it keeps its plan block for block (the floor, the spawns, the sites and their defenses, the
 * ways, the gaps, the heights, the names of the parts); and it is made of brick, stone and quartz.
 */
class RagoPalazzoMapTest extends BreachMapTest {

    private static final Set<Material> BLOCKS = EnumSet.of(Material.BRICK, Material.QUARTZ_BLOCK, Material.SMOOTH_BRICK,
            Material.STONE, Material.STEP, Material.PRISMARINE, Material.SEA_LANTERN, Material.GLOWSTONE, Material.LOG_2,
            Material.WOOL, Material.WOOD, Material.ENDER_STONE, Material.BED_BLOCK, Material.LADDER);

    @Override
    CtfMaps.Plan plan() {
        return RagoPalazzoMap.plan();
    }

    @Override
    String world() {
        return RagoPalazzoMap.WORLD;
    }

    @Override
    Set<Material> blocks() {
        return BLOCKS;
    }

    @Override
    String tower() {
        return RagoPalazzoMap.TOWER;
    }

    @Override
    BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(world());
        RagoPalazzoMap.layout(map);
        return map;
    }

    /** The plan of Rago Kasbah block for block, and the same points: Breach plays the same on both maps. */
    @Test
    void itsPlanAndPointsAreThoseOfRagoKasbah() {
        CtfMaps.Plan kasbah = BreachMap.plan();
        CtfMaps.Plan palazzo = plan();
        assertEquals(kasbah.blocks.keySet(), palazzo.blocks.keySet(), "a block where Rago Kasbah has one, none elsewhere");
        for (Map.Entry<Long, CtfMaps.Piece> entry : kasbah.blocks.entrySet()) {
            Material material = entry.getValue().material;
            CtfMaps.Piece piece = palazzo.blocks.get(entry.getKey());
            boolean kept = material == Material.WOOL || material == Material.WOOD || material == Material.ENDER_STONE
                    || material == Material.BED_BLOCK || material == Material.LADDER || material == Material.SEA_LANTERN
                    || material == Material.GLOWSTONE || material == Material.PRISMARINE;
            if (kept) {
                assertEquals(material, piece.material, "the defenses, the spawns, the ladder, the lights, the fountain as they are");
                assertEquals(entry.getValue().data, piece.data);
            }
            boolean slab = material == Material.STEP;
            if (slab) {
                assertEquals(entry.getValue().data & 8, piece.data & 8, "a slab at the top of its block stays there");
            }
        }
        BedwarsMap kasbahMap = new BedwarsMap(BreachMap.WORLD);
        BreachMap.layout(kasbahMap);
        BedwarsMap map = map();
        for (TeamColor color : new TeamColor[] {BreachMap.DEFENDERS, BreachMap.ATTACKERS}) {
            assertEquals(kasbahMap.team(color).spawn, map.team(color).spawn, color + ": the spawn");
            assertEquals(kasbahMap.team(color).bed, map.team(color).bed, color + ": the bed, a site");
        }
        assertEquals(kasbahMap.spectators(), map.spectators());
    }

    /** Nothing of the desert: brick walls, quartz trims and columns, a paved floor; the Minaret is the Campanile. */
    @Test
    void itIsAPalaceOfBrickStoneAndQuartz() {
        CtfMaps.Plan plan = plan();
        int brick = 0;
        int quartz = 0;
        int paving = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
            Material material = entry.getValue().material;
            assertTrue(material != Material.SANDSTONE && material != Material.RED_SANDSTONE && material != Material.STAINED_CLAY
                    && material != Material.HARD_CLAY, "nothing of the Kasbah: " + material);
            if (material == Material.BRICK) {
                brick++;
            } else if (material == Material.QUARTZ_BLOCK) {
                quartz++;
            } else if (material == Material.STONE && Instance.yOf(entry.getKey()) == BreachMap.FLOOR) {
                paving++;
            }
        }
        assertTrue(brick > 1000, brick + " blocks of brick");
        assertTrue(quartz > 500, quartz + " blocks of quartz");
        assertTrue(paving > 500, paving + " blocks of paving");
        int[] ladder = BreachMap.MINARET_LADDER;
        assertEquals(Material.LADDER, plan.at(ladder[0], BreachMap.Y, ladder[1]).material, "the Campanile climbed as the Minaret");
        assertEquals(RagoPalazzoMap.TOWER, BreachGame.callout(world(), -34.5, BreachMap.MINARET_TOP + 1, -35.5));
        assertEquals("Site A", BreachGame.callout(world(), -27.5, BreachMap.Y, BreachMap.BED_Z + 3.5));
        assertNull(BreachGame.callout("Lighthouse", 0, BreachMap.Y, 0), "no names on a map that is not of Breach");
    }
}
