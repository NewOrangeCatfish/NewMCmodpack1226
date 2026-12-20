package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.hardmode.HardmodeRules;
import org.junit.jupiter.api.Test;

class HardmodeRulesTest {
    @Test
    void theHardmodeStartsThreeDaysAfterTheLitPortal() {
        long at = HardmodeRules.startAt(5000, 3);
        assertEquals(5000 + 72000, at);
        assertFalse(HardmodeRules.due(at, at - 1));
        assertTrue(HardmodeRules.due(at, at));
        assertFalse(HardmodeRules.due(-1, 10_000_000));
    }

    @Test
    void daysLeftRoundUp() {
        long at = 72000;
        assertEquals(3, HardmodeRules.daysLeft(at, 0));
        assertEquals(3, HardmodeRules.daysLeft(at, 1));
        assertEquals(3, HardmodeRules.daysLeft(at, 23999));
        assertEquals(2, HardmodeRules.daysLeft(at, 24001));
        assertEquals(1, HardmodeRules.daysLeft(at, 48001));
        assertEquals(1, HardmodeRules.daysLeft(at, 71999));
        assertEquals(0, HardmodeRules.daysLeft(at, 72000));
        assertEquals(0, HardmodeRules.daysLeft(-1, 0));
    }

    @Test
    void warningsAndHudLineSayTheDays() {
        assertEquals("The Nether is open. The hardmode begins in 3 days. Prepare.", HardmodeRules.warning(3));
        assertEquals("The Nether is open. The hardmode begins in 1 day. Prepare.", HardmodeRules.warning(1));
        assertNull(HardmodeRules.warning(0));
        assertEquals("Hardmode in 3 Days", HardmodeRules.hudLine(3));
        assertEquals("Hardmode in 1 Day", HardmodeRules.hudLine(1));
        assertNull(HardmodeRules.hudLine(0));
    }

    @Test
    void zeroDaysMeansAtOnce() {
        assertEquals(1234, HardmodeRules.startAt(1234, 0));
        assertEquals(1234, HardmodeRules.startAt(1234, -5));
        assertTrue(HardmodeRules.due(HardmodeRules.startAt(1234, 0), 1234));
    }
}
