package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gg.rago.game.GameMode;
import org.junit.jupiter.api.Test;

class PartyDuelsTest {

    @Test
    void twoPartiesOfTwoDuelInA2v2ButNeverInARotation() {
        assertTrue(PartyDuels.fits(new GameMode("top-bridge-2v2", "&aTop Bridge 2v2", 2, 2, false), 2, 2));
        assertFalse(PartyDuels.fits(new GameMode("top-bridge-2v2", "&aTop Bridge 2v2", 2, 2, false), 2, 3), "the same size");
        for (String id : BotSettings.ROTATION_MODES) {
            assertFalse(PartyDuels.fits(new GameMode(id, "&aRotation 2v2", 2, 2, false), 2, 2),
                    id + ": the teams change at each round, the two parties would be mixed");
        }
    }
}
