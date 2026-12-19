package io.github.neworangecatfish.btcf.groth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GrothRulesTest {
    @Test
    void boxIsLevelPlusOneSixteenths() {
        assertEquals(1, GrothRules.boxPixels(0));
        assertEquals(8, GrothRules.boxPixels(GrothRules.MAX_HEIGHT));
    }

    @Test
    void growsOnNetherrackOrWhenANeighbourIsMoreThanOneAhead() {
        assertTrue(GrothRules.grows(0, true, -1));
        assertFalse(GrothRules.grows(3, false, -1));
        assertFalse(GrothRules.grows(3, false, 4));
        assertTrue(GrothRules.grows(3, false, 5));
        assertFalse(GrothRules.grows(GrothRules.MAX_HEIGHT, true, 7));
    }
}
