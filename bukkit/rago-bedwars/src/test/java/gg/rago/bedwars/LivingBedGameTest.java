package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The rules of Living Bed that need no server: the vote, the fights, the safe spot at a Captain's side. */
class LivingBedGameTest {

    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);
    private static final UUID D = new UUID(0, 4);
    private static final List<UUID> TEAM = Arrays.asList(A, B, C);

    @Test
    void theMostVotesMakeTheCaptainThenTheLineOfSuccession() {
        Map<UUID, UUID> votes = new HashMap<>();
        votes.put(A, B);
        votes.put(C, B);
        votes.put(B, A);
        assertEquals(Arrays.asList(B, A, C), LivingBedGame.rank(TEAM, votes, new Random(1)), "two votes, then one, then none");
    }

    @Test
    void aVolunteerWinsATie() {
        Map<UUID, UUID> votes = new HashMap<>();
        votes.put(A, A);
        votes.put(B, C);
        for (int seed = 0; seed < 20; seed++) {
            List<UUID> order = LivingBedGame.rank(TEAM, votes, new Random(seed));
            assertEquals(A, order.get(0), "one vote each: the one who voted for themself first (" + seed + ")");
            assertEquals(C, order.get(1));
            assertEquals(B, order.get(2));
        }
    }

    @Test
    void onlyTheVotesOfTheTeamForTheTeamCount() {
        Map<UUID, UUID> votes = new HashMap<>();
        votes.put(D, C);
        votes.put(A, D);
        votes.put(B, B);
        assertEquals(B, LivingBedGame.rank(TEAM, votes, new Random(3)).get(0),
                "the vote of a player out of the team (or gone), and a vote for one, count for nothing");
    }

    @Test
    void withoutAVoteChanceChoosesAndEveryoneIsInTheLine() {
        Map<UUID, UUID> none = new HashMap<>();
        Set<UUID> firsts = new HashSet<>();
        for (int seed = 0; seed < 40; seed++) {
            List<UUID> order = LivingBedGame.rank(TEAM, none, new Random(seed));
            assertEquals(new HashSet<>(TEAM), new HashSet<>(order), "everyone once");
            assertEquals(3, order.size());
            firsts.add(order.get(0));
        }
        assertEquals(3, firsts.size(), "any of them may be the Captain");
    }

    @Test
    void aCaptainHitAMomentAgoIsInAFight() {
        assertTrue(LivingBedGame.calm(0L, 10_000L, 3), "never hit");
        assertFalse(LivingBedGame.calm(8_000L, 10_000L, 3), "hit 2 seconds ago");
        assertTrue(LivingBedGame.calm(7_000L, 10_000L, 3), "3 seconds ago: out of the fight");
        assertTrue(LivingBedGame.calm(10_000L, 10_000L, 0), "combat-secondes 0: never in a fight");
    }

    @Test
    void theCaptainsTagFitsTheNameTag() {
        for (TeamColor color : TeamColor.values()) {
            String tag = LivingBedGame.captainTag(color);
            assertTrue(tag.length() <= 16, color + ": a prefix of 16 characters at most in 1.8: " + tag);
            assertTrue(tag.contains(LivingBedGame.CROWN), color + ": the crown");
            assertTrue(tag.endsWith(color.chat().toString()), color + ": the name in the colour of the team");
        }
        assertTrue(LivingBedGame.TRACKER_NAME.startsWith(ChatColor.GOLD.toString()));
    }

    @Test
    void whatOneStandsOnAndWhatOneStandsIn() {
        assertTrue(LivingBedGame.floor(Material.STONE));
        assertTrue(LivingBedGame.floor(Material.WOOL));
        assertFalse(LivingBedGame.floor(Material.AIR));
        assertFalse(LivingBedGame.floor(Material.CACTUS), "it hurts");
        assertFalse(LivingBedGame.floor(Material.FENCE), "too high to stand on at once");
        assertFalse(LivingBedGame.floor(Material.COBBLE_WALL));
        assertFalse(LivingBedGame.floor(Material.STATIONARY_LAVA));
        assertTrue(LivingBedGame.free(null));
        assertTrue(LivingBedGame.free(Material.AIR));
        assertTrue(LivingBedGame.free(Material.LONG_GRASS));
        assertTrue(LivingBedGame.free(Material.CARPET) == !Material.CARPET.isSolid());
        assertFalse(LivingBedGame.free(Material.WEB));
        assertFalse(LivingBedGame.free(Material.STATIONARY_WATER));
        assertFalse(LivingBedGame.free(Material.FIRE));
        assertFalse(LivingBedGame.free(Material.WOOL));
    }

    /** A world of blocks for the tests: stone where the test puts it, air elsewhere. */
    private static final class World implements LivingBedGame.Blocks {
        final Map<String, Material> blocks = new HashMap<>();

        World put(int x, int y, int z, Material material) {
            blocks.put(x + " " + y + " " + z, material);
            return this;
        }

        World floor(int x1, int x2, int z1, int z2, int y) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    put(x, y, z, Material.STONE);
                }
            }
            return this;
        }

        @Override
        public Material at(int x, int y, int z) {
            Material material = blocks.get(x + " " + y + " " + z);
            return material == null ? Material.AIR : material;
        }
    }

    private static double across(int[] spot) {
        return Math.hypot(spot[0], spot[2]);
    }

    @Test
    void oneRespawnsOnTheGroundAtTheCaptainsSideAwayFromTheEnemy() {
        World flat = new World().floor(-10, 10, -10, 10, 64);
        int[] spot = LivingBedGame.safeSpot(0, 65, 0, 4, flat, new int[] {3, 65, 0});
        assertNotNull(spot);
        assertEquals(65, spot[1], "the same height");
        assertTrue(across(spot) >= LivingBedGame.RALLY_MIN && across(spot) <= 4, "beside the Captain: " + across(spot));
        assertTrue(spot[0] < 0, "on the side away from the enemy: " + spot[0]);
        int[] calm = LivingBedGame.safeSpot(0, 65, 0, 4, flat, null);
        assertNotNull(calm);
        assertEquals(LivingBedGame.RALLY_MIN, across(calm), 0.001, "no enemy: as near as may be");
    }

    @Test
    void onABridgeOneRespawnsOnTheBridge() {
        World bridge = new World().floor(-20, 20, 0, 0, 64);
        int[] spot = LivingBedGame.safeSpot(0, 65, 0, 4, bridge, null);
        assertNotNull(spot);
        assertEquals(0, spot[2], "on the bridge, never over the void");
        assertEquals(65, spot[1]);
        assertEquals(LivingBedGame.RALLY_MIN, Math.abs(spot[0]));
    }

    @Test
    void theEdgeOfAnIslandIsAvoided() {
        // the Captain on the edge of an island: the void in the west
        World edge = new World().floor(-1, 12, -12, 12, 64);
        int[] spot = LivingBedGame.safeSpot(0, 65, 0, 4, edge, null);
        assertNotNull(spot);
        assertTrue(spot[0] >= 0, "not on the last column before the void, ground all round: " + spot[0]);
    }

    @Test
    void theSameHeightFirstThenAStepUpOrDown() {
        World steps = new World().floor(-10, 10, -10, 10, 64).floor(-10, 10, -10, 10, 65).floor(-1, 1, -1, 1, 64);
        // the Captain in a pit of a block: ground only a block up around them
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                steps.blocks.remove(x + " 65 " + z);
            }
        }
        int[] spot = LivingBedGame.safeSpot(0, 65, 0, 4, steps, null);
        assertNotNull(spot);
        assertEquals(66, spot[1], "a block up, on the ground round the pit");
        World flat = new World().floor(-10, 10, -10, 10, 64).floor(3, 10, -10, 10, 65);
        int[] level = LivingBedGame.safeSpot(0, 65, 0, 4, flat, null);
        assertEquals(65, level[1], "the same height before a block up");
    }

    @Test
    void neverInAWallNorInWebNorOnCactus() {
        World walls = new World().floor(-10, 10, -10, 10, 64);
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                if (x == 0 && z == 0) {
                    continue;
                }
                walls.put(x, 65, z, Material.WEB);
            }
        }
        assertNull(LivingBedGame.safeSpot(0, 65, 0, 4, walls, null), "web at every feet: nowhere");
        World cactus = new World();
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                cactus.put(x, 64, z, Material.CACTUS);
            }
        }
        assertNull(LivingBedGame.safeSpot(0, 65, 0, 4, cactus, null), "cactus is no floor");
        assertNull(LivingBedGame.safeSpot(0, 65, 0, 4, new World().put(0, 64, 0, Material.WOOL), null),
                "the Captain on a pillar over the void: nowhere, they respawn later or at their base");
    }
}
