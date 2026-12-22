package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * The map of Tower Fast as players use it: the wall of cobwebs in front of each pool, the ways from
 * each spawn to the other pool (walked, climbed, dropped and jumped as a player does), the map in one
 * piece. The map is the same for both teams turned half a turn: what is checked for one is true of both.
 */
class TowerFastMapTest {

    private static final TeamColor[] TEAMS = {TeamColor.RED, TeamColor.BLUE};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** The blocks of the map: none falls (sand, gravel) or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.SANDSTONE, Material.HARD_CLAY, Material.STAINED_CLAY,
            Material.GOLD_BLOCK, Material.STEP, Material.SANDSTONE_STAIRS, Material.ACACIA_FENCE, Material.WEB,
            Material.GLOWSTONE, Material.SEA_LANTERN, Material.STAINED_GLASS, Material.WOOL);

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(TowerFastMap.WORLD);
        TowerFastMap.layout(map);
        return map;
    }

    private static CtfMaps.Plan copy(CtfMaps.Plan plan) {
        CtfMaps.Plan copy = new CtfMaps.Plan();
        copy.blocks.putAll(plan.blocks);
        return copy;
    }

    @Test
    void eachPoolHasItsWallOfCobwebsWithTwoDoors() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = TowerFastMap.plan();
        int webs = 0;
        for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
            long key = entry.getKey();
            boolean web = entry.getValue().material == Material.WEB;
            assertEquals(web, TowerFastMap.wallWeb(Instance.xOf(key), Instance.yOf(key), Instance.zOf(key)),
                    "the cobwebs of the map are those of the walls, and only them: " + Instance.xOf(key) + " "
                            + Instance.yOf(key) + " " + Instance.zOf(key));
            webs += web ? 1 : 0;
        }
        assertEquals(2 * 2 * 9, webs, "two walls, two blocks high, 9 columns of cobwebs");
        for (TeamColor color : TEAMS) {
            MapPoint pool = map.team(color).bed;
            MapPoint spawn = map.team(color).spawn;
            int side = TowerFastMap.side(color);
            int x = side * TowerFastMap.WEB_X;
            assertTrue(Math.abs(x) < Math.abs(pool.blockX()) - TowerFastMap.POOL_HALF - 1, color + ": in front of the pool");
            assertTrue(Math.abs(x) > TowerFastMap.GATE_X + 1, color + ": behind the gate");
            assertTrue(Math.abs(spawn.blockX()) > Math.abs(pool.blockX()), color + ": the spawn behind, the wall in front");
            for (int z = -TowerFastMap.BASE_HALF; z <= TowerFastMap.BASE_HALF; z++) {
                for (int y = TowerFastMap.Y; y <= TowerFastMap.Y + 1; y++) {
                    CtfMaps.Piece piece = plan.at(x, y, z);
                    if (Math.abs(z) == TowerFastMap.DOOR_Z) {
                        assertNull(piece, color + ": a door at z " + z);
                    } else {
                        assertNotNull(piece, color + ": the wall goes across the base at z " + z);
                    }
                }
            }
            for (int z : new int[] {-TowerFastMap.DOOR_Z, TowerFastMap.DOOR_Z}) {
                assertEquals(Material.SANDSTONE, plan.at(x, TowerFastMap.Y, z - 1).material, color + ": a post each side of a door");
                assertEquals(Material.SANDSTONE, plan.at(x, TowerFastMap.Y + 1, z + 1).material);
                assertNotNull(plan.at(x, TowerFastMap.Y + 2, z), color + ": a slab over the door");
            }
            assertTrue(plan.at(x, TowerFastMap.Y, -TowerFastMap.BASE_HALF - 1) == null
                    && plan.at(x, TowerFastMap.FLOOR, -TowerFastMap.BASE_HALF - 1) == null, color + ": nothing beyond the base");
        }
        assertTrue(TowerFastMap.wallWeb(TowerFastMap.WEB_X, TowerFastMap.Y, 0));
        assertTrue(TowerFastMap.wallWeb(-TowerFastMap.WEB_X, TowerFastMap.Y + 1, 3));
        assertTrue(TowerFastMap.wallWeb(-TowerFastMap.WEB_X, TowerFastMap.Y, -7));
        assertFalse(TowerFastMap.wallWeb(TowerFastMap.WEB_X, TowerFastMap.Y + 2, 0), "two blocks high");
        assertFalse(TowerFastMap.wallWeb(TowerFastMap.WEB_X, TowerFastMap.Y, TowerFastMap.DOOR_Z), "the door");
        assertFalse(TowerFastMap.wallWeb(TowerFastMap.WEB_X, TowerFastMap.Y, 4), "a post");
        assertFalse(TowerFastMap.wallWeb(TowerFastMap.WEB_X + 1, TowerFastMap.Y, 0));
        assertFalse(TowerFastMap.wallWeb(TowerFastMap.WEB_X, TowerFastMap.Y, 8), "under the walkway: not the wall");
    }

    @Test
    void nothingIsInAPoolOrOverItAndTheMapStaysUnderTheBuildLimit() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = TowerFastMap.plan();
        for (Long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            for (TeamColor color : TEAMS) {
                assertFalse(TowerFastMap.overPool(x, y, z, map.team(color).bed), "nothing over the pool of " + color + " at "
                        + x + " " + y + " " + z);
            }
            assertTrue(y < TowerFastMap.BUILD_LIMIT - 2, "room to build over every block: " + x + " " + y + " " + z);
            assertTrue(y > TowerFastMap.VOID_Y, "over the void");
            assertTrue(Math.abs(x) <= TowerFastMap.BACK_X && Math.abs(z) <= TowerFastMap.WALK_Z + 2, "in the map's bounds");
            assertTrue(BLOCKS.contains(plan.blocks.get(key).material), "nothing falls nor pops off: " + plan.blocks.get(key).material);
        }
    }

    /**
     * The rock in layers under the middle disc and the bases stays under their floors: whoever falls
     * off a bridge or a walkway finds nothing new to land on. Deep under the middle of each piece.
     */
    @Test
    void theRockUnderThePiecesStaysUnderTheirFloors() {
        CtfMaps.Plan plan = TowerFastMap.plan();
        int deepest = TowerFastMap.FLOOR;
        for (long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            if (y >= TowerFastMap.FLOOR - 4) {
                continue;
            }
            boolean middle = TowerFastMap.inDisc(x, z, TowerFastMap.MID_RADIUS);
            boolean base = Math.abs(x) >= TowerFastMap.GATE_X && Math.abs(x) <= TowerFastMap.BACK_X
                    && Math.abs(z) <= TowerFastMap.BASE_HALF;
            assertTrue(middle || base, "rock only under the middle and the bases: " + x + " " + y + " " + z);
            boolean covered = plan.at(x, TowerFastMap.FLOOR, z) != null
                    || plan.at(x, TowerFastMap.FLOOR - TowerFastMap.POOL_DEPTH - 1, z) != null;
            assertTrue(covered, "under a floor or the bottom of a pool: " + x + " " + z);
            deepest = Math.min(deepest, y);
        }
        assertTrue(deepest <= TowerFastMap.FLOOR - 9, "a deep cone: " + deepest);
        assertTrue(deepest > TowerFastMap.FLOOR - TowerFastMap.UNDER, "no deeper than UNDER: " + deepest);
    }

    @Test
    void theMapIsOnePiece() {
        CtfMaps.Plan plan = TowerFastMap.plan();
        long first = plan.blocks.keySet().iterator().next();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        seen.add(first);
        queue.add(first);
        int[][] around = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!queue.isEmpty()) {
            long key = queue.poll();
            for (int[] d : around) {
                long next = Instance.key(Instance.xOf(key) + d[0], Instance.yOf(key) + d[1], Instance.zOf(key) + d[2]);
                if (plan.blocks.containsKey(next) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (Long key : plan.blocks.keySet()) {
            assertTrue(seen.contains(key), "nothing floats apart: " + Instance.xOf(key) + " " + Instance.yOf(key) + " "
                    + Instance.zOf(key));
        }
    }

    @Test
    void fromEachSpawnSeveralWaysLeadToTheOtherPool() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = TowerFastMap.plan();
        for (TeamColor color : TEAMS) {
            TeamColor other = color == TeamColor.RED ? TeamColor.BLUE : TeamColor.RED;
            MapPoint spawn = map.team(color).spawn;
            MapPoint pool = map.team(other).bed;
            int enemy = TowerFastMap.side(other);
            assertTrue(new Walk(plan, true, 3).reaches(spawn, pool), color + ": through the cobwebs");
            assertTrue(new Walk(plan, false, 3).reaches(spawn, pool), color + ": through a door, without cutting a cobweb");

            CtfMaps.Plan doorsShut = copy(plan);
            for (int z : new int[] {-TowerFastMap.DOOR_Z, TowerFastMap.DOOR_Z}) {
                doorsShut.fill(enemy * TowerFastMap.WEB_X, TowerFastMap.Y, z, enemy * TowerFastMap.WEB_X, TowerFastMap.Y + 1, z,
                        Material.BRICK, 0);
            }
            assertTrue(new Walk(doorsShut, false, 3).reaches(spawn, pool),
                    color + ": the doors shut with bricks, down from a rampart behind the wall");

            CtfMaps.Plan noBridges = copy(plan);
            noBridges.clear(-TowerFastMap.GATE_X + 1, TowerFastMap.FLOOR, -TowerFastMap.BRIDGE_HALF, TowerFastMap.GATE_X - 1,
                    TowerFastMap.FLOOR, TowerFastMap.BRIDGE_HALF);
            noBridges.clear(-TowerFastMap.MID_RADIUS, TowerFastMap.FLOOR, -TowerFastMap.BRIDGE_HALF, TowerFastMap.MID_RADIUS,
                    TowerFastMap.FLOOR, TowerFastMap.BRIDGE_HALF);
            assertTrue(new Walk(noBridges, true, 3).reaches(spawn, pool), color + ": by the walkways alone, jumping their gaps");
            assertFalse(new Walk(noBridges, true, 2).reaches(spawn, pool),
                    color + ": a gap of " + TowerFastMap.GAP + " blocks: a real jump (or bricks)");

            CtfMaps.Plan noWalkways = copy(plan);
            for (int z : new int[] {-TowerFastMap.WALK_Z - 1, TowerFastMap.WALK_Z + 1}) {
                noWalkways.clear(-TowerFastMap.WALK_TO, TowerFastMap.FLOOR + TowerFastMap.HIGH, z, TowerFastMap.WALK_TO,
                        TowerFastMap.FLOOR + TowerFastMap.HIGH, z - Integer.signum(z));
            }
            assertTrue(new Walk(noWalkways, true, 3).reaches(spawn, pool), color + ": by the bridges alone");
        }
    }

    @Test
    void theWaysUpAndDownAreThoseOfAPlayer() {
        CtfMaps.Plan plan = TowerFastMap.plan();
        int high = TowerFastMap.FLOOR + TowerFastMap.HIGH;
        for (int side : new int[] {-1, 1}) {
            for (int z : new int[] {-TowerFastMap.WALK_Z, TowerFastMap.WALK_Z}) {
                // the gap of each walkway: air between two edges
                assertNotNull(plan.at(side * (TowerFastMap.GAP_X - 1), high, z), "the edge before the gap");
                for (int i = 0; i < TowerFastMap.GAP; i++) {
                    assertNull(plan.at(side * (TowerFastMap.GAP_X + i), high, z), "the gap");
                }
                assertNotNull(plan.at(side * (TowerFastMap.GAP_X + TowerFastMap.GAP), high, z), "the edge after the gap");
                // from a rampart, behind the wall of cobwebs, down onto the floor of the base: no fall damage
                int x = side * (TowerFastMap.WEB_X + 2);
                assertNotNull(plan.at(x, high, z), "the rampart beside the base");
                int floor = (int) Math.signum(z) * TowerFastMap.BASE_HALF;
                assertNotNull(plan.at(x, TowerFastMap.FLOOR, floor), "the floor of the base under it");
                assertEquals(3, high - TowerFastMap.FLOOR, "a drop of 3 blocks: no fall damage");
            }
            // the gate: three wide, two high under the rampart
            for (int z = -TowerFastMap.BRIDGE_HALF; z <= TowerFastMap.BRIDGE_HALF; z++) {
                for (int dx = 0; dx <= 1; dx++) {
                    int x = side * (TowerFastMap.GATE_X + dx);
                    assertNull(plan.at(x, TowerFastMap.Y, z), "the gate");
                    assertNull(plan.at(x, TowerFastMap.Y + 1, z));
                    assertNotNull(plan.at(x, high, z), "the rampart over it");
                }
            }
            assertNotNull(plan.at(side * TowerFastMap.GATE_X, TowerFastMap.Y, TowerFastMap.BRIDGE_HALF + 1), "the gate wall");
        }
        int[] stairs = {TowerFastMap.stairsData(1, 1, 0), TowerFastMap.stairsData(1, -1, 0), TowerFastMap.stairsData(1, 0, 1),
            TowerFastMap.stairsData(1, 0, -1)};
        assertEquals(0, stairs[0], "east");
        assertEquals(1, stairs[1], "west");
        assertEquals(2, stairs[2], "south");
        assertEquals(3, stairs[3], "north");
        assertEquals(1, TowerFastMap.stairsData(-1, 1, 0), "the red half turned: towards its back is west");
        assertEquals(3, TowerFastMap.stairsData(-1, 0, 1));
    }

    /**
     * Where a player goes from a place, as a player does: a step, a jump up one block, a drop of three
     * blocks at most (no fall damage), a jump over a gap of this many blocks at most (one when it goes
     * up a block); through cobwebs (slowly) or not.
     */
    static final class Walk {
        private final CtfMaps.Plan plan;
        private final boolean webs;
        private final int gap;

        Walk(CtfMaps.Plan plan, boolean webs, int gap) {
            this.plan = plan;
            this.webs = webs;
            this.gap = gap;
        }

        boolean reaches(MapPoint from, MapPoint pool) {
            long start = Instance.key(from.blockX(), from.blockY(), from.blockZ());
            Set<Long> seen = new HashSet<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            seen.add(start);
            queue.add(start);
            while (!queue.isEmpty()) {
                long key = queue.poll();
                int x = Instance.xOf(key);
                int y = Instance.yOf(key);
                int z = Instance.zOf(key);
                if (TowerFastMap.inPool(x + 0.5, y, z + 0.5, pool)) {
                    return true;
                }
                for (int[] d : SIDES) {
                    for (long next : moves(x, y, z, d[0], d[1])) {
                        if (seen.add(next)) {
                            queue.add(next);
                        }
                    }
                }
            }
            return false;
        }

        private Set<Long> moves(int x, int y, int z, int dx, int dz) {
            Set<Long> to = new HashSet<>();
            int nx = x + dx;
            int nz = z + dz;
            if (room(nx, y, nz) && stand(nx, y - 1, nz)) {
                to.add(Instance.key(nx, y, nz));
            }
            if (room(nx, y + 1, nz) && stand(nx, y, nz) && !tall(nx, y, nz) && open(x, y + 2, z)) {
                to.add(Instance.key(nx, y + 1, nz));
            }
            if (room(nx, y, nz) && !stand(nx, y - 1, nz)) {
                for (int down = 1; down <= 3; down++) {
                    if (!passable(nx, y - down, nz)) {
                        break;
                    }
                    if (stand(nx, y - down - 1, nz)) {
                        to.add(Instance.key(nx, y - down, nz));
                        break;
                    }
                }
            }
            // a jump over a gap: nothing to stand on under it, nothing in the way, a place to land after it
            if (!open(x, y + 2, z)) {
                return to;
            }
            for (int over = 1; over <= gap; over++) {
                int gx = x + over * dx;
                int gz = z + over * dz;
                if (stand(gx, y - 1, gz) || !open(gx, y, gz) || !open(gx, y + 1, gz) || !open(gx, y + 2, gz)) {
                    break;
                }
                int lx = gx + dx;
                int lz = gz + dz;
                for (int rise = -1; rise <= (over == 1 ? 1 : 0); rise++) {
                    if (room(lx, y + rise, lz) && stand(lx, y + rise - 1, lz) && !(rise == 1 && tall(lx, y, lz))) {
                        to.add(Instance.key(lx, y + rise, lz));
                    }
                }
            }
            return to;
        }

        private boolean open(int x, int y, int z) {
            return plan.at(x, y, z) == null;
        }

        private boolean passable(int x, int y, int z) {
            CtfMaps.Piece piece = plan.at(x, y, z);
            return piece == null || webs && piece.material == Material.WEB;
        }

        private boolean room(int x, int y, int z) {
            return passable(x, y, z) && passable(x, y + 1, z);
        }

        private boolean stand(int x, int y, int z) {
            CtfMaps.Piece piece = plan.at(x, y, z);
            return piece != null && piece.material != Material.WEB && piece.material.isSolid();
        }

        /** A fence: a block and a half high, out of reach of a jump from the block under its top. */
        private boolean tall(int x, int y, int z) {
            CtfMaps.Piece piece = plan.at(x, y, z);
            return piece != null && piece.material == Material.ACACIA_FENCE;
        }
    }
}
