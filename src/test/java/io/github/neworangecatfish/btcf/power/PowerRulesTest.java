package io.github.neworangecatfish.btcf.power;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PowerRulesTest {
    private static boolean[] plain(int n) { return new boolean[n]; }

    @Test
    void sourceFeedsAtMostThreeAxles() {
        // [gear on] a a a a  -> 3,2,1 then the 4th breaks
        assertArrayEquals(new int[] {3, 2, 1, PowerRules.BREAK}, PowerRules.resolveLine(plain(4), true, false));
        assertArrayEquals(new int[] {3, 2, 1}, PowerRules.resolveLine(plain(3), true, false));
    }

    @Test
    void cellsBehindBreakingCellAreDead() {
        assertArrayEquals(new int[] {3, 2, 1, PowerRules.BREAK, 0, 0}, PowerRules.resolveLine(plain(6), true, false));
    }

    @Test
    void sourceAxleInTheMiddleFeedsBothWays() {
        boolean[] s = new boolean[7];
        s[3] = true;
        assertArrayEquals(new int[] {1, 2, 3, 4, 3, 2, 1}, PowerRules.resolveLine(s, false, false));
    }

    @Test
    void headOnFlowsBreakTheMeetingCell() {
        // gear on, a, a, a, gear on: the middle cell sees an equal offer from both sides and breaks
        int[] r = PowerRules.resolveLine(plain(3), true, true);
        assertEquals(3, r[0]);
        assertEquals(PowerRules.BREAK, r[1]);
        assertEquals(3, r[2]);
    }

    @Test
    void unequalFlowsDoNotBreak() {
        int[] r = PowerRules.resolveLine(plain(4), true, true);
        // 4 cells: distances 1,2 from left and 2,1 from right: cells 1 and 2 are equal distance? left=[1,2,3,4], right=[4,3,2,1]
        assertEquals(3, r[0]);
        assertEquals(2, r[1]); // dl=2 dr=3
        assertEquals(2, r[2]); // dl=3 dr=2
        assertEquals(3, r[3]);
    }

    @Test
    void lineWithoutSourceStaysDead() {
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, PowerRules.resolveLine(plain(5), false, false));
    }

    @Test
    void gearBoxRestartExtendsTheNetwork() {
        // run 1: source, 3 axles (the last one at level 1 still feeds the gear box input).
        // run 2: the gear box is on, so it offers 4 again to 3 more axles; a 4th would break again.
        assertTrue(PowerRules.isLive(PowerRules.resolveLine(plain(3), true, false)[2]));
        assertArrayEquals(new int[] {3, 2, 1, PowerRules.BREAK}, PowerRules.resolveLine(plain(4), true, false));
    }

    @Test
    void windSpeeds() {
        assertEquals(0.12f, PowerRules.windSpeed(false, 0, false));
        assertEquals(2.0f, PowerRules.windSpeed(false, 0, true));
        assertEquals(0f, PowerRules.windSpeed(false, 1, false));
        assertEquals(0.07f, PowerRules.windSpeed(true, 1, false));
        assertEquals(0f, PowerRules.windSpeed(true, 2, true));
    }

    @Test
    void waterWheelSpeedClamps() {
        assertEquals(0.25f, PowerRules.waterWheelSpeed(0.5, true, false));
        assertEquals(-0.25f, PowerRules.waterWheelSpeed(-0.5, false, true));
        assertEquals(0f, PowerRules.waterWheelSpeed(0.1, true, true));
        assertEquals(0f, PowerRules.waterWheelSpeed(0.0, false, false));
    }

    @Test
    void overpowerGraceAndCrankTime() {
        assertTrue(!PowerRules.overpowerActive(580));
        assertTrue(PowerRules.overpowerActive(600));
        assertEquals(PowerRules.CRANK_ON_TICKS, PowerRules.crankTotalTicks());
    }
}
