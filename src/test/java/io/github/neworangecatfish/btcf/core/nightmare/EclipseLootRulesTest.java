package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EclipseLootRulesTest {
    @Test
    void materialsKeepTwoInThree() {
        assertEquals(2, EclipseLootRules.materials(n -> n - 1, 3, 0, 0, 3));
        assertEquals(0, EclipseLootRules.materials(n -> 0, 3, 0, 0, 3));
        // the Nether adds 4 rolls, looting adds up to its level
        assertEquals(8, EclipseLootRules.materials(n -> n - 1, 3, 4, 2, 3));
    }

    @Test
    void lootOpensAfterTheDragonOrWithTotalEclipse() {
        assertFalse(EclipseLootRules.lootOpen(false, 2));
        assertTrue(EclipseLootRules.lootOpen(false, 3));
        assertTrue(EclipseLootRules.lootOpen(true, 0));
    }
}
