package io.github.neworangecatfish.btcf.snow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SnowRulesTest {
    @Test
    void oneLayerDoesNotSlowYou() {
        assertEquals(1.0, SnowRules.slowdown(1), 1e-9);
    }

    @Test
    void eachExtraLayerSlowsByTwoAndAHalfPercent() {
        assertEquals(0.95, SnowRules.slowdown(3), 1e-9);
        assertEquals(0.825, SnowRules.slowdown(8), 1e-9);
    }

    @Test
    void snowballsFollowBtwFormula() {
        int[] expect = {1, 1, 2, 2, 3, 3, 4, 4};
        for (int l = 1; l <= 8; l++) assertEquals(expect[l - 1], SnowRules.snowballs(l), "layers " + l);
    }
}
