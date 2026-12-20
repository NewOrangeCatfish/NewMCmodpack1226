package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.endfight.EndFightPhase;
import org.junit.jupiter.api.Test;

class EndermenGoneTest {
    @Test
    void endermenStayUntilADragonHasDied() {
        assertFalse(NightmareRules.endermenGone(true, 0, EndFightPhase.NOT_STARTED, false));
        assertFalse(NightmareRules.endermenGone(true, 0, EndFightPhase.ELEMENTAL, false));
    }

    @Test
    void firstElementalKillOrLaterPhasesEndTheEndermen() {
        assertTrue(NightmareRules.endermenGone(true, 1, EndFightPhase.ELEMENTAL, false));
        assertTrue(NightmareRules.endermenGone(true, 7, EndFightPhase.INTERLUDE, false));
        assertTrue(NightmareRules.endermenGone(true, 7, EndFightPhase.EMPEROR, false));
        assertTrue(NightmareRules.endermenGone(true, 0, EndFightPhase.DONE, false));
        assertTrue(NightmareRules.endermenGone(true, 0, EndFightPhase.NOT_STARTED, true), "a world that already killed the dragon");
    }

    @Test
    void withoutNightmareModeNothingChanges() {
        assertFalse(NightmareRules.endermenGone(false, 7, EndFightPhase.DONE, true));
    }
}
