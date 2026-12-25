package io.github.neworangecatfish.btcf.snow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void flatGroundGrowsUpToEight() {
        int[] solid = {SnowRules.SOLID, SnowRules.SOLID, SnowRules.SOLID, SnowRules.SOLID};
        assertTrue(SnowRules.accumulate(1, solid).growSelf());
        assertTrue(SnowRules.accumulate(7, solid).growSelf());
        assertFalse(SnowRules.accumulate(8, solid).growSelf());
    }

    @Test
    void anOpenEdgeStopsAtTwoLayers() {
        int[] edge = {SnowRules.SOLID, SnowRules.OPEN, SnowRules.SOLID, SnowRules.SOLID};
        assertTrue(SnowRules.accumulate(1, edge).growSelf());
        assertFalse(SnowRules.accumulate(2, edge).growSelf());
    }

    @Test
    void aTallColumnGivesTheLayerToALowerNeighbour() {
        int[] sides = {3, 1, SnowRules.SOLID, SnowRules.SOLID};
        var g = SnowRules.accumulate(3, sides);
        assertTrue(g.growSide()[1]);
        assertFalse(g.growSide()[0]);
        assertFalse(g.growSelf());
    }

    @Test
    void aColumnCannotStandMoreThanTwoAboveAnySnowyNeighbour() {
        int[] sides = {2, SnowRules.SOLID, SnowRules.SOLID, SnowRules.SOLID};
        assertTrue(SnowRules.accumulate(3, sides).growSelf());
        assertFalse(SnowRules.accumulate(4, sides).growSelf());
    }
}
