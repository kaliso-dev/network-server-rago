package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The Rago Bastion, the map of Protect Our Base, without a server. */
class BastionMapTest {

    private static final CtfMaps.Plan PLAN = BastionMap.plan();
    private static final int FLOOR = BastionMap.FLOOR;
    private static final int Y = BastionMap.Y;
    private static final int[] SIDES = {-1, 1};
    /** The data of a ladder turned half a turn: north and south swapped, west and east. */
    private static final int[] TURNED = {0, 1, 3, 2, 5, 4};
    /** The block a ladder of each data hangs on, from it (x, z). */
    private static final int[][] LADDER_BACK = {null, null, {0, 1}, {0, -1}, {1, 0}, {-1, 0}};
    /** What a player walks through: nothing, a flower, tall grass, a ladder. */
    private static final List<Material> THROUGH = Arrays.asList(Material.RED_ROSE, Material.YELLOW_FLOWER,
            Material.LONG_GRASS, Material.LADDER);

    private static BedwarsMap map() {
        BedwarsMap map = new BedwarsMap(BastionMap.WORLD);
        BastionMap.layout(map);
        return map;
    }

    @Test
    void itsNameIsItsOwnAndOnlyProtectOurBasePlaysIt() {
        assertTrue(MapStore.ownModesOnly(BastionMap.WORLD), "never a game of Bed Wars on it");
        assertTrue(MapStore.ownModesOnly("ragobastion"), "whatever the case of its name");
        assertFalse(MapStore.ownModesOnly("Bastion"), "nor any other map");
        for (String other : Arrays.asList(RagoBlazeMap.WORLD, RailRushMap.WORLD, BridgeRaceMap.WORLD, EmeraldRushMap.WORLD,
                BedHuntMap.WORLD, BattleRoyaleMap.WORLD, TowerFastMap.WORLD, RisingVoidMap.WORLD, DemoMap.WORLD, BreachMap.WORLD,
                RagoArsenalMap.WORLD, RagoReefMap.WORLD, SkyClaimMap.WORLD, LivingBedMap.WORLD, ChainedMap.WORLD,
                SkyHeistMap.WORLD, BotLanesMap.WORLD)) {
            assertFalse(BastionMap.WORLD.equalsIgnoreCase(other), "a name of its own, not " + other);
        }
        assertFalse(CtfMaps.isCtfMap(BastionMap.WORLD));
    }

    @Test
    void theMapIsPlayableByTwoTeams() throws Exception {
        BedwarsMap map = map();
        assertTrue(map.playable());
        assertEquals(2, map.sides(), "1v1 to 4v4: two teams");
        assertEquals(2, map.completeTeams().size());
        assertEquals(2, map.emeralds().size(), "two in the Forum");
        assertEquals(2, map.diamonds().size(), "one in the Mine of each team");
        assertEquals(BastionMap.BUILD_LIMIT, map.buildLimit());
        assertEquals(BastionMap.VOID_Y, map.voidY());
        BedwarsMap back = BedwarsMap.fromYaml(BastionMap.WORLD, map.toYaml());
        assertEquals(2, back.completeTeams().size(), "kept in bedwars.yml");
        assertEquals(2, back.emeralds().size());
        assertEquals(2, back.diamonds().size());
    }

    @Test
    void eachTeamSpawnsOnItsWoolFacingTheMiddleBetweenItsShopAndItsUpgrades() {
        BedwarsMap map = map();
        assertEquals(-1, BastionMap.side(TeamColor.RED), "red in the west");
        assertEquals(1, BastionMap.side(TeamColor.BLUE), "blue in the east");
        for (TeamColor color : BastionMap.TEAMS) {
            int side = BastionMap.side(color);
            BedwarsMap.Team team = map.team(color);
            MapPoint spawn = team.spawn;
            CtfMaps.Piece under = PLAN.at(spawn.blockX(), spawn.blockY() - 1, spawn.blockZ());
            assertNotNull(under, color + ": ground under the spawn");
            assertEquals(Material.WOOL, under.material, color + ": on its wool");
            assertEquals((int) color.woolData(), under.data, color.name());
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY(), spawn.blockZ()), color + ": room to stand");
            assertNull(PLAN.at(spawn.blockX(), spawn.blockY() + 1, spawn.blockZ()), color + ": room for the head");
            double yaw = Math.toRadians(spawn.yaw());
            assertTrue(-Math.sin(yaw) * -side > 0.99, color + ": facing the middle");
            MapPoint forge = team.generator;
            assertEquals(Material.GOLD_BLOCK, PLAN.at(forge.blockX(), FLOOR, forge.blockZ()).material, color + ": the forge");
            assertTrue(side * forge.blockX() > side * spawn.blockX(), color + ": behind the spawn");
            for (int y = Y; y <= Y + 2; y++) {
                assertNull(PLAN.at(forge.blockX(), y, forge.blockZ()), color + ": nothing over the forge at " + y);
            }
            assertTrue(side * team.shop.blockZ() > 0, color + ": the shop on the left");
            assertTrue(side * team.upgrades.blockZ() < 0, color + ": the upgrades on the right");
            MapPoint architect = BastionMap.architect(color);
            assertTrue(side * architect.blockZ() > 0, color + ": the Architect on the left");
            assertTrue(side * architect.blockX() > side * forge.blockX(), color + ": behind the forge, near the Sanctum");
            for (MapPoint npc : new MapPoint[] {team.shop, team.upgrades, architect}) {
                CtfMaps.Piece stall = PLAN.at(npc.blockX(), FLOOR, npc.blockZ());
                assertNotNull(stall, color + ": a stall");
                assertEquals(Material.WOOD, stall.material, color.name());
                assertNull(PLAN.at(npc.blockX(), Y, npc.blockZ()), color + ": room for the NPC");
                assertNull(PLAN.at(npc.blockX(), Y + 1, npc.blockZ()), color.name());
                assertTrue(BastionMap.inCourtyard(side * npc.blockX(), side * npc.blockZ()), color + ": in the courtyard");
            }
        }
    }

    @Test
    void eachCoreIsABeaconOnItsIronWithItsBeamOpenThroughTheGlassOfItsColour() {
        BedwarsMap map = map();
        for (TeamColor color : BastionMap.TEAMS) {
            int side = BastionMap.side(color);
            MapPoint core = map.team(color).bed;
            assertEquals(side * BastionMap.CORE_U, core.blockX(), color + ": the bed point is the Core");
            assertEquals(BastionMap.CORE_Y, core.blockY());
            assertEquals(0, core.blockZ());
            assertEquals(Material.BEACON, PLAN.at(core.blockX(), core.blockY(), 0).material, color + ": a beacon");
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    assertEquals(Material.IRON_BLOCK, PLAN.at(core.blockX() + dx, core.blockY() - 1, dz).material,
                            color + ": the three by three of iron under it, for its beam");
                }
            }
            boolean glass = false;
            for (int y = core.blockY() + 1; y <= BastionMap.VEIL_TOP + 40; y++) {
                CtfMaps.Piece piece = PLAN.at(core.blockX(), y, 0);
                if (piece == null) {
                    continue;
                }
                assertEquals(Material.STAINED_GLASS, piece.material, color + ": nothing but glass over the Core at " + y);
                assertEquals((int) color.woolData(), piece.data, color + ": its beam in its colour");
                glass = true;
            }
            assertTrue(glass, color + ": the glass of the canopy");
            assertTrue(Math.abs(core.blockX() - map.team(color).spawn.blockX()) <= 15,
                    color + ": the Core in the base, for its traps and its Heal Pool");
        }
    }

    /** True if a player's feet or head may be in this place. */
    private static boolean through(int x, int y, int z) {
        CtfMaps.Piece piece = PLAN.at(x, y, z);
        return piece == null || THROUGH.contains(piece.material);
    }

    /** True if a player may stand with their feet in this block. */
    private static boolean stands(int x, int y, int z) {
        CtfMaps.Piece under = PLAN.at(x, y - 1, z);
        return under != null && under.material.isSolid() && !THROUGH.contains(under.material) && through(x, y, z)
                && through(x, y + 1, z);
    }

    /** Every place a player walks to from this one on the island of a Bastion, a block up or down at most each step, no building. */
    private static Set<Long> walk(int side, int x, int y, int z) {
        Set<Long> seen = new HashSet<>();
        Deque<int[]> next = new ArrayDeque<>();
        seen.add(Instance.key(x, y, z));
        next.add(new int[] {x, y, z});
        while (!next.isEmpty()) {
            int[] at = next.poll();
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = at[0] + step[0];
                    int ny = at[1] + dy;
                    int nz = at[2] + step[1];
                    if (!BastionMap.inBastion(side * nx, side * nz) || !stands(nx, ny, nz)
                            || dy > 0 && !through(at[0], at[1] + 2, at[2])
                            || dy < 0 && !through(nx, at[1] + 1, nz)) {
                        continue;
                    }
                    if (seen.add(Instance.key(nx, ny, nz))) {
                        next.add(new int[] {nx, ny, nz});
                    }
                }
            }
        }
        return seen;
    }

    @Test
    void theCoreIsReachedOnFootFromTheSpawnAndFromEachGate() {
        BedwarsMap map = map();
        for (TeamColor color : BastionMap.TEAMS) {
            int side = BastionMap.side(color);
            MapPoint spawn = map.team(color).spawn;
            Set<Long> fromSpawn = walk(side, spawn.blockX(), Y, spawn.blockZ());
            long besideCore = Instance.key(side * (BastionMap.CORE_U - 1), BastionMap.CORE_Y, 0);
            assertTrue(fromSpawn.contains(besideCore), color + ": from the spawn to the Core, on its dais");
            // from outside each gate, in through it: the front, the back, each side
            int[][] outside = {
                {BastionMap.FRONT_WALL - 1, 0}, {BastionMap.BACK_WALL + 2, 0},
                {BastionMap.SIDE_GATE_U, BastionMap.SIDE_WALL + 2}, {BastionMap.SIDE_GATE_U, -(BastionMap.SIDE_WALL + 2)},
            };
            for (int[] gate : outside) {
                Set<Long> walked = walk(side, side * gate[0], Y, side * gate[1]);
                assertTrue(walked.contains(besideCore), color + ": through the gate by " + gate[0] + " " + gate[1]);
            }
        }
    }

    @Test
    void theRampartsCloseTheCourtyardButForTheirGates() {
        for (int side : SIDES) {
            for (int u = BastionMap.FRONT_WALL; u <= BastionMap.BACK_WALL + 1; u++) {
                for (int v = -(BastionMap.SIDE_WALL + 1); v <= BastionMap.SIDE_WALL + 1; v++) {
                    if (!BastionMap.inRampart(u, v)) {
                        continue;
                    }
                    boolean slit = u == BastionMap.FRONT_WALL + 1 && Math.abs(v) == BastionMap.SLIT_V;
                    int x = side * u;
                    int z = side * v;
                    if (BastionMap.inGate(u, v)) {
                        assertNull(PLAN.at(x, Y, z), "the gate at " + u + " " + v);
                        assertNull(PLAN.at(x, Y + 1, z), "the gate at " + u + " " + v);
                        assertTrue(PLAN.solid(x, BastionMap.WALL_TOP, z), "the lintel over the gate at " + u + " " + v);
                    } else if (!slit) {
                        for (int y = Y; y <= BastionMap.WALL_TOP; y++) {
                            assertTrue(PLAN.solid(x, y, z), "the rampart at " + u + " " + y + " " + v);
                        }
                    }
                }
            }
            // an arrow slit: bars in the outer layer, a niche behind
            int slitV = side * BastionMap.SLIT_V;
            assertEquals(Material.IRON_FENCE, PLAN.at(side * BastionMap.FRONT_WALL, Y + 1, slitV).material);
            assertNull(PLAN.at(side * (BastionMap.FRONT_WALL + 1), Y, slitV), "the niche behind the slit");
        }
        assertEquals(3, BastionMap.GATE_HALF * 2 + 1, "gates three blocks wide");
    }

    /** The ladder from the floor of its place up to this top, out at its top. */
    private static void climbs(int x, int z, int from, int top, String what) {
        assertTrue(PLAN.solid(x, from - 1, z), what + ": a floor under the ladder");
        for (int y = from; y <= top; y++) {
            CtfMaps.Piece piece = PLAN.at(x, y, z);
            assertNotNull(piece, what + ": the ladder at " + y);
            assertEquals(Material.LADDER, piece.material, what + ": the ladder at " + y);
        }
        assertNull(PLAN.at(x, top + 1, z), what + ": out at its top");
        assertNull(PLAN.at(x, top + 2, z), what + ": room for the head");
    }

    @Test
    void theRampartsTheTowersAndTheRuinsAreClimbedByLadders() {
        for (int side : SIDES) {
            for (int sign : SIDES) {
                climbs(side * (BastionMap.FRONT_WALL + 2), side * sign * BastionMap.WALL_LADDER_V, Y, BastionMap.WALL_TOP,
                        "the front rampart");
                climbs(side * (BastionMap.BACK_WALL - 1), side * sign * BastionMap.WALL_LADDER_V, Y, BastionMap.WALL_TOP,
                        "the back rampart");
                int frontX = side * (BastionMap.TOWER_FRONT + BastionMap.TOWER_SIZE);
                int backX = side * (BastionMap.TOWER_BACK - 1);
                int z = side * sign * BastionMap.TOWER_LADDER_V;
                climbs(frontX, z, Y, BastionMap.TOWER_TOP, "a front tower");
                climbs(backX, z, Y, BastionMap.TOWER_TOP, "a back tower");
                // the top of the tower next to the ladder: room to step on
                int topX = side * (BastionMap.TOWER_FRONT + BastionMap.TOWER_SIZE - 1);
                assertTrue(PLAN.solid(topX, BastionMap.TOWER_TOP, z), "the top of the tower");
                assertNull(PLAN.at(topX, BastionMap.TOWER_TOP + 1, z), "room on the tower");
                assertNull(PLAN.at(topX, BastionMap.TOWER_TOP + 2, z), "room for the head on the tower");
            }
            climbs(side * BastionMap.RUIN_U, side * BastionMap.RUIN_V, Y, BastionMap.RUIN_TOP, "the Ruin");
            assertNull(PLAN.at(side * (BastionMap.RUIN_U - 1), Y, side * BastionMap.RUIN_V), "the door of the Ruin");
            assertNull(PLAN.at(side * (BastionMap.RUIN_U - 1), Y + 1, side * BastionMap.RUIN_V), "the door of the Ruin");
            assertTrue(BastionMap.TOWER_TOP + 2 <= BastionMap.BUILD_LIMIT, "room on the top of a tower");
        }
    }

    @Test
    void theForumIsHigherWithAnEmeraldGeneratorOnEachSideOfItsObelisk() {
        BedwarsMap map = map();
        assertEquals(FLOOR + 1, BastionMap.FORUM_FLOOR, "one block over the Bastions: the high ground of the middle");
        for (MapPoint emerald : map.emeralds()) {
            int x = emerald.blockX();
            int z = emerald.blockZ();
            assertEquals(0, x);
            assertEquals(BastionMap.EMERALD_Z, Math.abs(z));
            assertEquals(BastionMap.FORUM_Y, emerald.blockY());
            assertEquals(Material.EMERALD_BLOCK, PLAN.at(x, BastionMap.FORUM_FLOOR, z).material, "an emerald block under it");
            for (int y = BastionMap.FORUM_Y; y <= BastionMap.FORUM_Y + 2; y++) {
                assertNull(PLAN.at(x, y, z), "nothing over the generator at " + y);
            }
        }
        assertEquals(Material.SEA_LANTERN, PLAN.at(0, BastionMap.FORUM_Y + 6, 0).material, "the light of the obelisk");
    }

    private static double distance(MapPoint a, MapPoint b) {
        return Math.hypot(a.blockX() - b.blockX(), a.blockZ() - b.blockZ());
    }

    @Test
    void eachTeamHasItsMineOfDiamondsOnItsRightInItsTerritory() {
        BedwarsMap map = map();
        for (TeamColor color : BastionMap.TEAMS) {
            int side = BastionMap.side(color);
            MapPoint generator = null;
            for (MapPoint point : map.diamonds()) {
                if (point.blockX() * side > 0) {
                    assertNull(generator, color + ": a Mine a team");
                    generator = point;
                }
            }
            assertNotNull(generator, color + ": its Mine");
            assertTrue(side * generator.blockZ() < 0, color + ": on its right, as it faces the middle");
            assertTrue(Math.abs(generator.blockX()) - BastionMap.MINE_RADIUS > BastionMap.VEIL_U,
                    color + ": behind its Veil, to farm during the fortification");
            TeamColor enemy = color == TeamColor.RED ? TeamColor.BLUE : TeamColor.RED;
            assertTrue(distance(generator, map.team(color).spawn) * 2.5 < distance(generator, map.team(enemy).spawn),
                    color + ": far nearer its own spawn than the enemy's");
            assertEquals(Material.DIAMOND_BLOCK, PLAN.at(generator.blockX(), FLOOR, generator.blockZ()).material);
            for (int y = Y; y <= Y + 2; y++) {
                assertNull(PLAN.at(generator.blockX(), y, generator.blockZ()), color + ": nothing over the generator at " + y);
            }
        }
    }

    @Test
    void theVeilsStandInTheVoidBetweenEachTerritoryAndTheNoMansLand() {
        int territories = 0;
        int noMansLand = 0;
        for (Long key : PLAN.blocks.keySet()) {
            int u = Math.abs(Instance.xOf(key));
            assertTrue(Math.abs(u - BastionMap.VEIL_U) > 2, "two blocks of void at least on each side of a Veil: " + u);
            if (u > BastionMap.VEIL_U) {
                territories++;
            } else {
                noMansLand++;
                assertTrue(Math.abs(Instance.zOf(key)) < BastionMap.VEIL_HALF, "the Veils longer than the no man's land");
            }
        }
        assertTrue(territories > 0 && noMansLand > 0);
        assertTrue(BastionMap.VEIL_TOP > BastionMap.BUILD_LIMIT + 2, "nobody jumps over a Veil from the build limit");
        assertTrue(BastionMap.VEIL_BOTTOM > BastionMap.VOID_Y, "the Veils start over the void that kills");
        assertTrue(BastionMap.inForum(0, 0) && !BastionMap.inForum(BastionMap.VEIL_U, 0));
        assertTrue(BastionMap.RUIN_U + BastionMap.RUIN_RADIUS < BastionMap.VEIL_U, "the Ruins in the no man's land");
        assertTrue(BastionMap.MINE_U - BastionMap.MINE_RADIUS > BastionMap.VEIL_U, "the Mines in the territories");
        assertTrue(BastionMap.BASE_FRONT > BastionMap.VEIL_U + 10, "room before each Bastion to build out its defences");
    }

    @Test
    void theGapsBetweenTheIslandsAreVoidToBridge() {
        for (int side : SIDES) {
            for (int u = BastionMap.FORUM_RADIUS + 1; u < BastionMap.BASE_FRONT; u++) {
                for (int y = BastionMap.VOID_Y; y <= BastionMap.BUILD_LIMIT; y++) {
                    assertNull(PLAN.at(side * u, y, 0), "the void between a Bastion and the Forum at " + side * u + " " + y);
                }
            }
        }
        assertEquals(31, BastionMap.BASE_FRONT - BastionMap.FORUM_RADIUS - 1, "about thirty blocks from a Bastion to the Forum");
    }

    @Test
    void theIslandsStandApart() {
        Set<Long> seen = new HashSet<>();
        int islands = 0;
        for (Long start : PLAN.blocks.keySet()) {
            if (!seen.add(start)) {
                continue;
            }
            islands++;
            Deque<Long> next = new ArrayDeque<>();
            next.add(start);
            while (!next.isEmpty()) {
                long key = next.poll();
                int x = Instance.xOf(key);
                int y = Instance.yOf(key);
                int z = Instance.zOf(key);
                for (int[] face : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    long touching = Instance.key(x + face[0], y + face[1], z + face[2]);
                    if (PLAN.blocks.containsKey(touching) && seen.add(touching)) {
                        next.add(touching);
                    }
                }
            }
        }
        assertEquals(7, islands, "the Forum, two Bastions, two Mines, two Ruins");
    }

    @Test
    void everyBlockIsOverTheVoidAndUnderTheBuildLimitInAMapOfReasonableSize() {
        for (Long key : PLAN.blocks.keySet()) {
            int y = Instance.yOf(key);
            String at = Instance.xOf(key) + " " + y + " " + Instance.zOf(key);
            assertTrue(y > BastionMap.VOID_Y, "over the void that kills: " + at);
            assertTrue(y <= BastionMap.BUILD_LIMIT, "under the build limit: " + at);
        }
        assertTrue(PLAN.blocks.size() < 50_000, "built in a moment at the start of the server: " + PLAN.blocks.size());
    }

    @Test
    void theMapIsTheSameForBothTeams() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            String at = piece.material + ":" + piece.data + " at " + x + " " + y + " " + z;
            CtfMaps.Piece other = PLAN.at(-x, y, -z);
            assertNotNull(other, "the same on the other side: " + at);
            if (piece.material == Material.WOOL || piece.material == Material.STAINED_CLAY
                    || piece.material == Material.STAINED_GLASS) {
                assertEquals(piece.material, other.material, at);
                assertTrue(Math.abs(x) >= BastionMap.BASE_FRONT, "a colour only on a Bastion: " + at);
                TeamColor owner = x < 0 ? TeamColor.RED : TeamColor.BLUE;
                assertEquals((int) owner.woolData(), piece.data, "the colour of the Bastion: " + at);
            } else if (piece.material == Material.LADDER) {
                assertEquals(Material.LADDER, other.material, at);
                assertEquals(TURNED[piece.data], other.data, "the ladder turned half a turn: " + at);
            } else {
                assertEquals(piece.material + ":" + piece.data, other.material + ":" + other.data, at);
            }
        }
    }

    @Test
    void nothingFallsFlowsDecaysOrPops() {
        for (Map.Entry<Long, CtfMaps.Piece> entry : PLAN.blocks.entrySet()) {
            int x = Instance.xOf(entry.getKey());
            int y = Instance.yOf(entry.getKey());
            int z = Instance.zOf(entry.getKey());
            CtfMaps.Piece piece = entry.getValue();
            String at = piece.material + " at " + x + " " + y + " " + z;
            CtfMaps.Piece under = PLAN.at(x, y - 1, z);
            switch (piece.material) {
                case LADDER: {
                    assertTrue(piece.data >= 2 && piece.data <= 5, "a ladder turned to a side: " + at);
                    int[] back = LADDER_BACK[piece.data];
                    CtfMaps.Piece on = PLAN.at(x + back[0], y, z + back[1]);
                    assertTrue(on != null && on.material.isOccluding(), "a ladder on a whole block: " + at);
                    break;
                }
                case RED_ROSE:
                case YELLOW_FLOWER:
                case LONG_GRASS:
                    assertTrue(under != null && (under.material == Material.GRASS || under.material == Material.DIRT),
                            "a plant on grass or dirt: " + at);
                    break;
                case LEAVES:
                    assertEquals(4, piece.data & 4, "leaves that never decay: " + at);
                    break;
                case AIR:
                case SAND:
                case GRAVEL:
                case WATER:
                case STATIONARY_WATER:
                case LAVA:
                case STATIONARY_LAVA:
                case TORCH:
                case FIRE:
                case BED_BLOCK:
                    throw new AssertionError(at + ": nothing that falls, flows or pops, no air in the plan, no bed");
                default:
                    break;
            }
        }
        assertFalse(PLAN.blocks.isEmpty());
    }
}
