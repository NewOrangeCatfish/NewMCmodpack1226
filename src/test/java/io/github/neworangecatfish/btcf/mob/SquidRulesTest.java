package io.github.neworangecatfish.btcf.mob;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.mob.squid.SquidRules;
import org.junit.jupiter.api.Test;

class SquidRulesTest {
    @Test
    void tentacleTipReachesTheFullRangeAtTick10() {
        assertEquals(0.0, SquidRules.tipFraction(0), 1e-9);
        assertEquals(1.0, SquidRules.tipFraction(10), 1e-9);
        assertEquals(0.0, SquidRules.tipFraction(20), 1e-9);
        assertTrue(SquidRules.tipFraction(5) < SquidRules.tipFraction(8));
    }

    @Test
    void hitOnTheWayOutMirrorsTheTickAroundTheTurn() {
        assertEquals(17, SquidRules.retractTick(3));
        assertEquals(10, SquidRules.retractTick(10));
        assertEquals(14, SquidRules.retractTick(14)); // already on the way back
    }

    @Test
    void flingPullsTowardTheSquidAndCapsTheSpeed() {
        // target 3 blocks east of the squid: pushed west (toward the squid), up 0.75
        double[] f = SquidRules.fling(0, 0, 0, 3, 0, 0.5, 0.5);
        assertTrue(f[0] < 0);
        assertEquals(0.75, f[1], 1e-9);
        double[] fast = SquidRules.fling(5, 5, 5, 0, 0, 0.5, 0.5);
        assertEquals(1.0, fast[0], 1e-9);
        assertEquals(0.75, fast[1], 1e-9);
        assertEquals(1.0, fast[2], 1e-9);
    }

    @Test
    void playerTargetRules() {
        // deep: dark and in water, any time of day
        assertTrue(SquidRules.validPlayerTarget(false, false, false, true, true));
        // wet at night
        assertTrue(SquidRules.validPlayerTarget(true, false, false, false, true));
        assertFalse(SquidRules.validPlayerTarget(false, false, false, false, true));
        // dry at night only when the parameter is on and the squid sees the player
        assertTrue(SquidRules.validPlayerTarget(true, true, true, false, false));
        assertFalse(SquidRules.validPlayerTarget(true, false, true, false, false));
        assertFalse(SquidRules.validPlayerTarget(true, true, false, false, false));
    }

    @org.junit.jupiter.api.Test
    void secondaryTargetsNeedDarknessAndWaterOrSight() {
        org.junit.jupiter.api.Assertions.assertTrue(io.github.neworangecatfish.btcf.mob.squid.SquidRules.validSecondaryTarget(true, false, false, true));
        org.junit.jupiter.api.Assertions.assertTrue(io.github.neworangecatfish.btcf.mob.squid.SquidRules.validSecondaryTarget(false, true, true, false));
        org.junit.jupiter.api.Assertions.assertFalse(io.github.neworangecatfish.btcf.mob.squid.SquidRules.validSecondaryTarget(false, false, true, true));
        org.junit.jupiter.api.Assertions.assertFalse(io.github.neworangecatfish.btcf.mob.squid.SquidRules.validSecondaryTarget(true, true, false, false));
    }

    @org.junit.jupiter.api.Test
    void secondarySearchRunsOnceIn32Ticks() {
        int n = 0;
        for (long t = 0; t < 320; t++) {
            if (io.github.neworangecatfish.btcf.mob.squid.SquidRules.secondarySearchTick(t, 7)) {
                n++;
            }
        }
        org.junit.jupiter.api.Assertions.assertEquals(10, n);
        org.junit.jupiter.api.Assertions.assertTrue(io.github.neworangecatfish.btcf.mob.squid.SquidRules.secondarySearchTick(25, 7));
    }
}
