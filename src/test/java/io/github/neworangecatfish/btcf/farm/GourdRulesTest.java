package io.github.neworangecatfish.btcf.farm;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GourdRulesTest {
    @Test
    void shortFallsNeverBurst() {
        assertEquals(0, GourdRules.burstChanceTenths(0f));
        assertEquals(0, GourdRules.burstChanceTenths(5.9f));
    }

    @Test
    void chanceGrowsOneTenthPerBlockPastFive() {
        assertEquals(1, GourdRules.burstChanceTenths(6f));
        assertEquals(4, GourdRules.burstChanceTenths(9.5f));
        assertEquals(10, GourdRules.burstChanceTenths(15f));
        assertEquals(10, GourdRules.burstChanceTenths(200f));
    }
}
