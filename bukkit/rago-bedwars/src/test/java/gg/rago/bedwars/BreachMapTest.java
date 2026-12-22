package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/**
 * The map of Breach as players use it: the floor the same on both sides, the two sites as far from
 * each spawn, each bed in a defense the game frees and nothing else near it, the ways that are walked
 * and the gaps that are bridged, the Minaret's ladder, the names of the parts of the map.
 */
class BreachMapTest {

    /** The blocks of the map: none falls (sand, gravel), flows or pops off (a torch). */
    private static final Set<Material> BLOCKS = EnumSet.of(Material.SANDSTONE, Material.RED_SANDSTONE, Material.STEP,
            Material.PRISMARINE, Material.SEA_LANTERN, Material.GLOWSTONE, Material.LOG_2, Material.STAINED_CLAY,
            Material.HARD_CLAY, Material.WOOL, Material.WOOD, Material.ENDER_STONE, Material.BED_BLOCK, Material.LADDER);
    /** What {@link Defense#free} frees near a bed when joined to it: the blocks a defense of a map is made of. */
    private static final Set<Material> FREED = EnumSet.of(Material.WOOL, Material.ENDER_STONE, Material.WOOD,
            Material.STAINED_GLASS, Material.GLASS, Material.STAINED_CLAY, Material.HARD_CLAY, Material.OBSIDIAN, Material.LADDER);
    private static final int[][] AROUND = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** In front of each bed's defense, on the way in: where a planter stands, x as the bed's. */
    private static final int FRONT_Z = BreachMap.BED_Z + 3;

    /** The map under test: Rago Kasbah here, its other maps in the tests that extend this one. */
    CtfMaps.Plan plan() {
        return BreachMap.plan();
    }

    String world() {
        return BreachMap.WORLD;
    }

    /** The blocks the map may be made of. */
    Set<Material> blocks() {
        return BLOCKS;
    }

    /** The name of the part of the map at this place, as the game calls it on this map. */
    String callout(double x, double y, double z) {
        String name = BreachGame.callout(world(), x, y, z);
        assertNotNull(name, "a map of Breach");
        return name;
    }

    /** The name of the tower of Site A. */
    String tower() {
        return "A Minaret";
    }

    BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(world());
        BreachMap.layout(map);
        return map;
    }

    @Test
    void theFloorIsTheSameOnBothSides() {
        CtfMaps.Plan plan = plan();
        int floor = 0;
        for (Long key : plan.blocks.keySet()) {
            if (Instance.yOf(key) != BreachMap.FLOOR) {
                continue;
            }
            floor++;
            int x = Instance.xOf(key);
            int z = Instance.zOf(key);
            assertNotNull(plan.at(-x, BreachMap.FLOOR, z), "the floor at " + x + " " + z + " and at " + (-x) + " " + z);
        }
        assertTrue(floor > 1500, "a map for 4v4: " + floor + " blocks of floor");
        assertEquals(Arrays.asList(20, -38, 36, -20), toList(BreachMap.flip(BreachMap.SITE, 1)), "x to -x");
        assertEquals(toList(BreachMap.SITE), toList(BreachMap.flip(BreachMap.SITE, -1)), "the west half as it is");
    }

    private static List<Integer> toList(int[] box) {
        return Arrays.asList(box[0], box[1], box[2], box[3]);
    }

    @Test
    void theDefendersOnTheKeepTheAttackersOnTheGatehouseEachOnItsWool() {
        assertTrue(MapStore.ownModesOnly(world()), "only Breach plays it, never another Bed Wars");
        assertTrue(MapStore.ownModesOnly(world().toLowerCase(java.util.Locale.ROOT)), "whatever the case of its name");
        BedwarsMap map = map();
        CtfMaps.Plan plan = plan();
        assertEquals(Arrays.asList(TeamColor.RED, TeamColor.BLUE), sorted(map.completeTeams()), "two teams: the two sides");
        assertTrue(map.diamonds().isEmpty() && map.emeralds().isEmpty(), "no generator");
        for (TeamColor color : Arrays.asList(BreachMap.DEFENDERS, BreachMap.ATTACKERS)) {
            BedwarsMap.Team team = map.team(color);
            assertNull(team.upgrades, "no upgrade");
            assertTrue(team.shop == team.spawn && team.generator == team.spawn, color + ": no shop, no forge");
            MapPoint spawn = team.spawn;
            CtfMaps.Piece under = plan.at(spawn.blockX(), BreachMap.FLOOR, spawn.blockZ());
            assertEquals(Material.WOOL, under.material, color + ": the spawn on wool");
            assertEquals(color.woolData(), under.data, color + ": the team's wool");
            // each player of a team of four (and a fifth) side by side, on the floor, two blocks of room
            for (int index = 0; index < 5; index++) {
                int x = (int) Math.floor(spawn.x() + BreachGame.spread(index));
                assertTrue(plan.solid(x, BreachMap.FLOOR, spawn.blockZ()), color + ": a floor at place " + index);
                assertNull(plan.at(x, BreachMap.Y, spawn.blockZ()), color + ": room at place " + index);
                assertNull(plan.at(x, BreachMap.Y + 1, spawn.blockZ()), color + ": room at place " + index);
            }
            // facing the map: the Keep south, the Gatehouse north
            double ahead = Math.toRadians(spawn.yaw());
            double lookZ = Math.cos(ahead);
            assertTrue(lookZ * (-10 - spawn.z()) > 0, color + ": facing the middle of the map");
        }
        assertEquals(-BreachMap.BED_X, map.team(BreachMap.DEFENDERS).bed.blockX(), "Site A: the defenders' team's bed, west");
        assertEquals(BreachMap.BED_X, map.team(BreachMap.ATTACKERS).bed.blockX(), "Site B: the other one, east");
    }

    private static List<TeamColor> sorted(List<TeamColor> colors) {
        List<TeamColor> list = new ArrayList<>(colors);
        Collections.sort(list);
        return list;
    }

    @Test
    void eachBedIsWholeInADefenseOfBedFightThatTheGameFreesAndNothingElse() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = plan();
        Material[][] layers = {{Material.WOOD, Material.ENDER_STONE}, {Material.ENDER_STONE, Material.WOOL}};
        TeamColor[] sites = {BreachMap.DEFENDERS, BreachMap.ATTACKERS};
        for (int site = 0; site < 2; site++) {
            MapPoint foot = map.team(sites[site]).bed;
            CtfMaps.Piece footPiece = plan.at(foot.blockX(), foot.blockY(), foot.blockZ());
            CtfMaps.Piece headPiece = plan.at(foot.blockX(), foot.blockY(), foot.blockZ() - 1);
            assertEquals(Material.BED_BLOCK, footPiece.material, BreachMap.SITES[site] + ": the foot");
            assertEquals(2, footPiece.data, "its head to the north");
            assertEquals(Material.BED_BLOCK, headPiece.material, BreachMap.SITES[site] + ": the head");
            assertEquals(2 | 8, headPiece.data);
            int[][] halves = {{foot.blockX(), foot.blockZ()}, {foot.blockX(), foot.blockZ() - 1}};
            int y = foot.blockY();
            Set<Long> freed = new HashSet<>();
            ArrayDeque<Long> queue = new ArrayDeque<>();
            for (int[] half : halves) {
                queue.add(Instance.key(half[0], y, half[1]));
            }
            while (!queue.isEmpty()) {
                long key = queue.poll();
                for (int[] d : AROUND) {
                    int nx = Instance.xOf(key) + d[0];
                    int ny = Instance.yOf(key) + d[1];
                    int nz = Instance.zOf(key) + d[2];
                    CtfMaps.Piece piece = plan.at(nx, ny, nz);
                    if (piece != null && FREED.contains(piece.material) && near(halves, y, nx, ny, nz)
                            && freed.add(Instance.key(nx, ny, nz))) {
                        queue.add(Instance.key(nx, ny, nz));
                    }
                }
            }
            Map<Material, Integer> counts = new HashMap<>();
            for (long key : freed) {
                counts.merge(plan.blocks.get(key).material, 1, Integer::sum);
            }
            assertEquals(Integer.valueOf(22), counts.get(layers[site][1]), BreachMap.SITES[site] + ": the inner layer, freed");
            assertEquals(Integer.valueOf(66), counts.get(layers[site][0]), BreachMap.SITES[site] + ": the outer layer, freed");
            assertEquals(88, freed.size(), BreachMap.SITES[site] + ": the defense and nothing else");
            for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
                long key = entry.getKey();
                if (FREED.contains(entry.getValue().material)
                        && near(halves, y, Instance.xOf(key), Instance.yOf(key), Instance.zOf(key))) {
                    assertTrue(freed.contains(key), BreachMap.SITES[site] + ": only the defense near the bed, not "
                            + entry.getValue().material + " at " + Instance.xOf(key) + " " + Instance.yOf(key) + " "
                            + Instance.zOf(key));
                }
            }
            for (int[] half : halves) {
                assertEquals(layers[site][1], plan.at(half[0], y + 1, half[1]).material, BreachMap.SITES[site] + ": shut in over it");
            }
        }
    }

    /** Near a half of the bed as {@link Defense} counts it: from its height up, within its reach on each axis. */
    private static boolean near(int[][] halves, int y, int x, int by, int z) {
        for (int[] half : halves) {
            if (by >= y && by - y <= Defense.REACH && Math.abs(x - half[0]) <= Defense.REACH
                    && Math.abs(z - half[1]) <= Defense.REACH) {
                return true;
            }
        }
        return false;
    }

    @Test
    void bothSitesAreAsFarFromEachSpawnAndTheDefendersGetThereFirst() {
        BedwarsMap map = map();
        CtfMaps.Plan plan = plan();
        Map<Long, Integer> keep = walk(plan, map.team(BreachMap.DEFENDERS).spawn);
        Map<Long, Integer> gate = walk(plan, map.team(BreachMap.ATTACKERS).spawn);
        long frontA = Instance.key(-BreachMap.BED_X, BreachMap.Y, FRONT_Z);
        long frontB = Instance.key(BreachMap.BED_X, BreachMap.Y, FRONT_Z);
        for (long front : new long[] {frontA, frontB}) {
            assertTrue(keep.containsKey(front), "the defenders walk to each site");
            assertTrue(gate.containsKey(front), "the attackers walk to each site, the long way");
        }
        int keepA = keep.get(frontA);
        int keepB = keep.get(frontB);
        int gateA = gate.get(frontA);
        int gateB = gate.get(frontB);
        String steps = "Keep to A " + keepA + ", to B " + keepB + "; Gatehouse to A " + gateA + ", to B " + gateB;
        assertTrue(Math.abs(keepA - keepB) <= Math.max(keepA, keepB) / 10, "as far for the defenders: " + steps);
        assertTrue(Math.abs(gateA - gateB) <= Math.max(gateA, gateB) / 10, "as far for the attackers: " + steps);
        assertTrue(keepA < 40 && keepB < 40, "the defenders on a site in a few seconds: " + steps);
        assertTrue(gateA > 2 * keepA && gateB > 2 * keepB, "the defenders set up first: " + steps);
        assertTrue(gateA < 100 && gateB < 100, "the attackers there within half a minute: " + steps);
        // the Mid: the defenders walk there by the Shorts; the attackers by the sites, or bridge the Mid Lane
        long mid = Instance.key(0, BreachMap.Y, -8);
        assertTrue(keep.containsKey(mid), "the Mid, from the Keep by a Short");
        assertTrue(gate.containsKey(mid), "the Mid, from the Gatehouse the long way");
        assertTrue(gate.get(mid) > gate.get(frontA), "the Mid Lane is cut: the quick way is bridged");
        assertEquals(5, BreachMap.LANE_GAP, "the gap of the Mid Lane: a few seconds of bridging");
        assertEquals(11, BreachMap.KEEP_GAP, "the Keep is far from the Mid but by its Ramparts");
        for (int z = BreachMap.LANE_NORTH[3] + 1; z < BreachMap.LANE_SOUTH[1]; z++) {
            assertNull(plan.at(0, BreachMap.FLOOR, z), "the gap of the Mid Lane: void");
        }
    }

    /**
     * How many steps a player takes from a place to each place they walk to without placing a block:
     * a step, a jump up one block, a drop of three blocks at most.
     */
    private static Map<Long, Integer> walk(CtfMaps.Plan plan, MapPoint from) {
        long start = Instance.key(from.blockX(), from.blockY(), from.blockZ());
        Map<Long, Integer> steps = new HashMap<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        steps.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            long key = queue.poll();
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            for (int[] d : SIDES) {
                int nx = x + d[0];
                int nz = z + d[1];
                for (int ny = y + 1; ny >= y - 3; ny--) {
                    boolean room = plan.at(nx, ny, nz) == null && plan.at(nx, ny + 1, nz) == null
                            && (ny <= y || plan.at(x, y + 2, z) == null);
                    if (room && plan.solid(nx, ny - 1, nz)) {
                        long next = Instance.key(nx, ny, nz);
                        if (!steps.containsKey(next)) {
                            steps.put(next, steps.get(key) + 1);
                            queue.add(next);
                        }
                        break;
                    }
                    if (ny < y && !(plan.at(nx, ny, nz) == null && plan.at(nx, ny + 1, nz) == null)) {
                        break;
                    }
                }
            }
        }
        return steps;
    }

    @Test
    void theHighGroundIsClimbed() {
        CtfMaps.Plan plan = plan();
        int[] ladder = BreachMap.MINARET_LADDER;
        for (int y = BreachMap.Y; y <= BreachMap.MINARET_TOP; y++) {
            CtfMaps.Piece piece = plan.at(ladder[0], y, ladder[1]);
            assertEquals(Material.LADDER, piece.material, "the Minaret's ladder at " + y);
            assertEquals(5, piece.data, "facing east, on the block west of it");
            assertTrue(plan.solid(ladder[0] - 1, y, ladder[1]), "a block behind the ladder at " + y);
        }
        assertNull(plan.at(ladder[0], BreachMap.MINARET_TOP + 1, ladder[1]), "out through the hatch");
        assertNull(plan.at(ladder[0], BreachMap.MINARET_TOP + 2, ladder[1]));
        assertEquals(BreachMap.FLOOR + 9, BreachMap.MINARET_TOP, "the highest place of the map to stand on");
        // the B Terrace: five steps up from the floor of Site B, a block at a time
        Map<Long, Integer> walked = walk(plan, new MapPoint(BreachMap.BED_X + 0.5, BreachMap.Y, FRONT_Z + 0.5, 0f, 0f));
        assertTrue(walked.containsKey(Instance.key(35, BreachMap.TERRACE_TOP + 1, -36)), "up the steps to the B Terrace");
        // the Mid Fountain: two blocks up, a step at a time
        assertTrue(walked.containsKey(Instance.key(-2, BreachMap.Y + 2, -14)), "up on the Mid Fountain");
    }

    /** The rock under the wide floors stays under a floor (it catches no fall) and goes deep under their middles. */
    @Test
    void theRockUnderTheFloorsStaysUnderThem() {
        CtfMaps.Plan plan = plan();
        int under = 0;
        int lowest = BreachMap.FLOOR;
        for (Long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            if (y >= BreachMap.FLOOR) {
                continue;
            }
            assertNotNull(plan.at(x, BreachMap.FLOOR, z), "under a floor: " + x + " " + y + " " + z);
            lowest = Math.min(lowest, y);
            under++;
        }
        assertTrue(under > 4000, under + " blocks of rock");
        assertTrue(lowest > BreachMap.FLOOR - BreachMap.UNDER, "no deeper than UNDER: " + lowest);
        assertTrue(lowest <= BreachMap.FLOOR - 7, "deep under the middle of the wide floors: " + lowest);
    }

    @Test
    void nothingFallsNorFloatsAndAllIsBetweenTheVoidAndTheBuildLimit() {
        CtfMaps.Plan plan = plan();
        BedwarsMap map = map();
        assertEquals(BreachMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(BreachMap.VOID_Y, map.voidY());
        Set<Long> held = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        for (Long key : plan.blocks.keySet()) {
            int x = Instance.xOf(key);
            int y = Instance.yOf(key);
            int z = Instance.zOf(key);
            assertTrue(blocks().contains(plan.blocks.get(key).material), "nothing falls nor pops off: " + plan.blocks.get(key).material);
            assertTrue(y < BreachMap.BUILD_LIMIT - 4, "room to build over every block: " + x + " " + y + " " + z);
            assertTrue(y > BreachMap.VOID_Y + 10, "far over the void: " + x + " " + y + " " + z);
            if (y == BreachMap.FLOOR) {
                held.add(key);
                queue.add(key);
            }
        }
        while (!queue.isEmpty()) {
            long key = queue.poll();
            for (int[] d : AROUND) {
                long next = Instance.key(Instance.xOf(key) + d[0], Instance.yOf(key) + d[1], Instance.zOf(key) + d[2]);
                if (plan.blocks.containsKey(next) && held.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (Long key : plan.blocks.keySet()) {
            assertTrue(held.contains(key), "held by the floor: " + Instance.xOf(key) + " " + Instance.yOf(key) + " "
                    + Instance.zOf(key));
        }
        MapPoint spectators = map.spectators();
        assertTrue(spectators.y() < BreachMap.BUILD_LIMIT + 20 && spectators.y() > BreachMap.FLOOR, "the spectators over the map");
    }

    @Test
    void eachPartOfTheMapHasItsName() {
        assertEquals("Site A", callout(-27.5, BreachMap.Y, FRONT_Z + 0.5));
        assertEquals("Site B", callout(28.5, BreachMap.Y, FRONT_Z + 0.5));
        assertEquals("Keep", callout(0.5, BreachMap.Y, -39.5));
        assertEquals("Gatehouse", callout(0.5, BreachMap.Y, 30.5));
        assertEquals("Mid", callout(5.5, BreachMap.Y, -14.5));
        assertEquals("Mid Fountain", callout(0.5, BreachMap.Y + 2, -12.5), "the high ground of the Mid");
        assertEquals("A Arch", callout(-28.5, BreachMap.Y, -5.5));
        assertEquals("B Tunnel", callout(29.5, BreachMap.Y, -5.5));
        assertEquals("A Short", callout(-13.5, BreachMap.Y, -21.5));
        assertEquals("B Short", callout(13.5, BreachMap.Y, -21.5));
        assertEquals("A Rampart", callout(-13.5, BreachMap.Y, -35.5));
        assertEquals("B Rampart", callout(13.5, BreachMap.Y, -35.5));
        assertEquals("A Main", callout(-29.5, BreachMap.Y, 14.5));
        assertEquals("B Main", callout(29.5, BreachMap.Y, 14.5));
        assertEquals("A Long", callout(-14.5, BreachMap.Y, 27.5));
        assertEquals("B Long", callout(14.5, BreachMap.Y, 27.5));
        assertEquals("Mid Lane", callout(0.5, BreachMap.Y, 11.5), "over the gap of the Mid Lane too");
        assertEquals(tower(), callout(-34.5, BreachMap.MINARET_TOP + 1, -35.5));
        assertEquals("Site A", callout(-34.5, BreachMap.Y, -33.5), "at the foot of the Minaret: the site");
        assertEquals("B Terrace", callout(35.5, BreachMap.TERRACE_TOP + 1, -35.5));
        assertEquals("Mid", callout(0.5, BreachMap.Y, -26.5), "a bridge from the Keep to the Mid: by the Mid");
        assertEquals("Void", callout(0.5, BreachMap.Y, 100.5), "far from everything");
        // every block of the floor has a name
        CtfMaps.Plan plan = plan();
        for (Long key : plan.blocks.keySet()) {
            if (Instance.yOf(key) == BreachMap.FLOOR) {
                assertFalse("Void".equals(callout(Instance.xOf(key) + 0.5, BreachMap.Y, Instance.zOf(key) + 0.5)),
                        Instance.xOf(key) + " " + Instance.zOf(key));
            }
        }
    }
}
