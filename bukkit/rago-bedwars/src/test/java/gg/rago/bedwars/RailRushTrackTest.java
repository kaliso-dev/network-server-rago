package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The rails of Rail Rush as the cart follows them, without a server: shapes as in vanilla 1.8. */
class RailRushTrackTest {

    private static final int NORTH_SOUTH = 0;
    private static final int EAST_WEST = 1;
    private static final int UP_EAST = 2;
    private static final int UP_WEST = 3;
    private static final int UP_NORTH = 4;
    private static final int UP_SOUTH = 5;
    private static final int SOUTH_WEST = 7;
    private static final int NORTH_EAST = 9;

    /** Rails laid by hand: the shape at each place. */
    private static final class Laid implements RailRushTrack.Rails {
        final Map<RailRushTrack.Spot, Integer> shapes = new HashMap<>();

        Laid put(int x, int y, int z, int shape) {
            shapes.put(spot(x, y, z), shape);
            return this;
        }

        @Override
        public int shape(int x, int y, int z) {
            Integer shape = shapes.get(spot(x, y, z));
            return shape == null ? -1 : shape;
        }
    }

    private static RailRushTrack.Spot spot(int x, int y, int z) {
        return new RailRushTrack.Spot(x, y, z);
    }

    @Test
    void eachShapeHasTwoEndsOneBlockAwayAndOnlyASlopeGoesUp() {
        for (int shape = 0; shape <= 9; shape++) {
            int[][] ends = RailRushTrack.ends(shape);
            assertNotNull(ends, "shape " + shape);
            assertEquals(2, ends.length, "shape " + shape);
            int up = 0;
            for (int[] end : ends) {
                assertEquals(1, Math.abs(end[0]) + Math.abs(end[2]), "shape " + shape + ": one block along x or z");
                assertTrue(end[1] == 0 || end[1] == 1, "shape " + shape);
                up += end[1];
            }
            assertEquals(shape >= UP_EAST && shape <= UP_SOUTH ? 1 : 0, up, "shape " + shape + ": a slope has one high end");
            assertFalse(ends[0][0] == ends[1][0] && ends[0][2] == ends[1][2], "shape " + shape + ": two ends apart");
        }
        assertNull(RailRushTrack.ends(-1), "no rail");
        assertNull(RailRushTrack.ends(10), "not a shape of a rail");
    }

    @Test
    void railsAreJoinedWhenTheirEndsMeetAtTheSameHeight() {
        Laid rails = new Laid().put(0, 65, 0, EAST_WEST).put(1, 65, 0, EAST_WEST).put(2, 65, 0, NORTH_SOUTH)
                .put(5, 65, 0, EAST_WEST).put(6, 66, 0, EAST_WEST);
        assertTrue(RailRushTrack.joined(rails, spot(0, 65, 0), spot(1, 65, 0)));
        assertTrue(RailRushTrack.joined(rails, spot(1, 65, 0), spot(0, 65, 0)), "both ways");
        assertFalse(RailRushTrack.joined(rails, spot(1, 65, 0), spot(2, 65, 0)), "a rail across the line: not joined");
        assertFalse(RailRushTrack.joined(rails, spot(0, 65, 0), spot(2, 65, 0)), "a block apart");
        assertFalse(RailRushTrack.joined(rails, spot(5, 65, 0), spot(6, 66, 0)), "a block higher without a slope");
        assertFalse(RailRushTrack.joined(rails, spot(1, 65, 0), spot(1, 65, 1)), "nothing there");
    }

    @Test
    void aSlopeGoesUpOneBlockToItsHighEndBothWays() {
        Laid rails = new Laid().put(0, 65, 0, EAST_WEST).put(1, 65, 0, UP_EAST).put(2, 66, 0, EAST_WEST)
                .put(3, 66, 0, UP_EAST).put(4, 67, 0, EAST_WEST);
        assertTrue(RailRushTrack.joined(rails, spot(0, 65, 0), spot(1, 65, 0)), "the foot of the slope");
        assertTrue(RailRushTrack.joined(rails, spot(1, 65, 0), spot(2, 66, 0)), "its top, a block up");
        assertTrue(RailRushTrack.joined(rails, spot(2, 66, 0), spot(3, 66, 0)), "on to the next slope");
        assertTrue(RailRushTrack.joined(rails, spot(3, 66, 0), spot(4, 67, 0)));
        assertEquals(spot(2, 66, 0), RailRushTrack.next(rails, spot(1, 65, 0), spot(0, 65, 0), 1), "up");
        assertEquals(spot(3, 66, 0), RailRushTrack.next(rails, spot(2, 66, 0), spot(1, 65, 0), 1));
        assertEquals(spot(1, 65, 0), RailRushTrack.next(rails, spot(2, 66, 0), spot(3, 66, 0), -1), "down, a block under");
        assertEquals(spot(0, 65, 0), RailRushTrack.next(rails, spot(1, 65, 0), spot(2, 66, 0), -1));
        Laid north = new Laid().put(0, 65, 0, NORTH_SOUTH).put(0, 65, -1, UP_NORTH).put(0, 66, -2, NORTH_SOUTH)
                .put(0, 65, -3, UP_SOUTH).put(0, 65, -4, NORTH_SOUTH);
        assertEquals(spot(0, 66, -2), RailRushTrack.next(north, spot(0, 65, -1), spot(0, 65, 0), 1), "up to the north");
        assertEquals(spot(0, 65, -3), RailRushTrack.next(north, spot(0, 66, -2), spot(0, 65, -1), 1),
                "down again: a slope going up to the south, a block under");
        assertEquals(spot(0, 65, -4), RailRushTrack.next(north, spot(0, 65, -3), spot(0, 66, -2), 1));
        assertFalse(RailRushTrack.joined(north, spot(0, 66, -2), spot(0, 66, -3)), "nothing at the top there");
        assertFalse(RailRushTrack.joined(new Laid().put(0, 65, 0, EAST_WEST).put(1, 65, 0, UP_WEST), spot(0, 65, 0),
                spot(1, 65, 0)), "the high end of a slope a block over a rail");
    }

    @Test
    void aCurveTurnsTheCartAndTheCartWaitsWhereTheTrackStops() {
        Laid rails = new Laid().put(0, 65, 0, EAST_WEST).put(1, 65, 0, SOUTH_WEST).put(1, 65, 1, NORTH_SOUTH)
                .put(1, 65, 2, NORTH_EAST).put(2, 65, 2, EAST_WEST);
        assertEquals(spot(1, 65, 0), RailRushTrack.next(rails, spot(0, 65, 0), spot(-1, 65, 0), 1));
        assertEquals(spot(1, 65, 1), RailRushTrack.next(rails, spot(1, 65, 0), spot(0, 65, 0), 1), "turned south");
        assertEquals(spot(1, 65, 2), RailRushTrack.next(rails, spot(1, 65, 1), spot(1, 65, 0), 1));
        assertEquals(spot(2, 65, 2), RailRushTrack.next(rails, spot(1, 65, 2), spot(1, 65, 1), 1), "and east again");
        assertNull(RailRushTrack.next(rails, spot(2, 65, 2), spot(1, 65, 2), 1), "the end of the track: it waits");
        assertEquals(spot(1, 65, 2), RailRushTrack.next(rails, spot(2, 65, 2), spot(3, 65, 2), -1), "back the other way");
        rails.put(3, 65, 2, NORTH_SOUTH);
        assertNull(RailRushTrack.next(rails, spot(2, 65, 2), spot(1, 65, 2), 1), "a rail across the line stops it too");
        assertNull(RailRushTrack.next(rails, spot(9, 65, 9), null, 1), "no rail under it");
    }

    @Test
    void aRailTurnedUnderTheCartSendsItOnTheWayItGoes() {
        // the cart came from the north, then the rail under it turned east-west: neither end points back
        Laid rails = new Laid().put(0, 65, 0, EAST_WEST).put(-1, 65, 0, EAST_WEST).put(1, 65, 0, EAST_WEST);
        assertEquals(spot(1, 65, 0), RailRushTrack.next(rails, spot(0, 65, 0), spot(0, 65, -1), 1), "on east");
        assertEquals(spot(-1, 65, 0), RailRushTrack.next(rails, spot(0, 65, 0), spot(0, 65, -1), -1), "on west");
        rails.shapes.remove(spot(1, 65, 0));
        assertEquals(spot(-1, 65, 0), RailRushTrack.next(rails, spot(0, 65, 0), spot(0, 65, -1), 1),
                "else by the end that goes on");
        assertEquals(spot(-1, 65, 0), RailRushTrack.next(rails, spot(0, 65, 0), null, 1), "the same at the start");
    }

    @Test
    void theCartRollsFromMiddleToMiddleOnTheTopOfItsRails() {
        Laid rails = new Laid().put(0, 65, 0, EAST_WEST).put(1, 65, 0, UP_EAST).put(2, 66, 0, EAST_WEST)
                .put(2, 66, 1, NORTH_SOUTH);
        assertPoint(0.5, 65, 0.5, RailRushTrack.position(rails, spot(0, 65, 0), null, 0), "in the middle of its rail");
        assertPoint(0.5, 65, 0.5, RailRushTrack.position(rails, spot(0, 65, 0), spot(1, 65, 0), 0), "not yet gone");
        assertPoint(0.75, 65, 0.5, RailRushTrack.position(rails, spot(0, 65, 0), spot(1, 65, 0), 0.25), "a quarter on");
        assertPoint(1.25, 65.25, 0.5, RailRushTrack.position(rails, spot(0, 65, 0), spot(1, 65, 0), 0.75), "up the slope");
        assertPoint(1.5, 65.5, 0.5, RailRushTrack.position(rails, spot(1, 65, 0), spot(2, 66, 0), 0), "its middle");
        assertPoint(1.75, 65.75, 0.5, RailRushTrack.position(rails, spot(1, 65, 0), spot(2, 66, 0), 0.25), "higher");
        assertPoint(2.0, 66, 0.5, RailRushTrack.position(rails, spot(1, 65, 0), spot(2, 66, 0), 0.5), "at its top");
        assertPoint(2.5, 66, 1.0, RailRushTrack.position(rails, spot(2, 66, 0), spot(2, 66, 1), 0.5), "along z");
        double last = 0;
        for (int step = 0; step <= 20; step++) {
            double y = RailRushTrack.position(rails, spot(0, 65, 0), spot(1, 65, 0), step / 20.0)[1];
            assertTrue(y >= last, "never down on the way up");
            last = y;
        }
    }

    @Test
    void theHeightOfASlopeRisesToItsHighEnd() {
        assertEquals(65, RailRushTrack.height(EAST_WEST, 65, 0.3, 0.5), 1e-9, "flat");
        assertEquals(65, RailRushTrack.height(UP_EAST, 65, 0, 0.5), 1e-9, "its low end in the west");
        assertEquals(66, RailRushTrack.height(UP_EAST, 65, 1, 0.5), 1e-9, "its high end in the east");
        assertEquals(66, RailRushTrack.height(UP_WEST, 65, 0, 0.5), 1e-9);
        assertEquals(65, RailRushTrack.height(UP_WEST, 65, 1, 0.5), 1e-9);
        assertEquals(66, RailRushTrack.height(UP_NORTH, 65, 0.5, 0), 1e-9, "north is towards -z");
        assertEquals(65, RailRushTrack.height(UP_NORTH, 65, 0.5, 1), 1e-9);
        assertEquals(65, RailRushTrack.height(UP_SOUTH, 65, 0.5, 0), 1e-9);
        assertEquals(66, RailRushTrack.height(UP_SOUTH, 65, 0.5, 1), 1e-9);
        assertEquals(66, RailRushTrack.height(UP_EAST, 65, 1.5, 0.5), 1e-9, "never past its ends");
        assertEquals(65, RailRushTrack.height(-1, 65, 0.5, 0.5), 1e-9, "no rail: the bottom of the block");
    }

    @Test
    void placesAreEqualByTheirBlock() {
        assertEquals(spot(1, 2, 3), spot(1, 2, 3));
        assertEquals(spot(1, 2, 3).hashCode(), spot(1, 2, 3).hashCode());
        assertFalse(spot(1, 2, 3).equals(spot(3, 2, 1)));
        assertFalse(spot(1, 2, 3).equals(null));
        assertEquals("1 2 3", spot(1, 2, 3).toString());
    }

    private static void assertPoint(double x, double y, double z, double[] point, String what) {
        assertEquals(x, point[0], 1e-9, what + ": x");
        assertEquals(y, point[1], 1e-9, what + ": y");
        assertEquals(z, point[2], 1e-9, what + ": z");
    }
}
