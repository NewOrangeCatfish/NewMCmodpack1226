package io.github.neworangecatfish.btcf.core.death;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DeathItemRulesTest {
    @Test
    void graceIsNineMinutesLessTheTimeAliveWhenDiedSoon() {
        assertEquals(100_000L + 10_800L, DeathItemRules.graceEnds(100_000L, 0L));
        assertEquals(100_000L + 9_800L, DeathItemRules.graceEnds(100_000L, 99_000L));
    }

    @Test
    void itemsSurviveTheDeathThatDroppedThem() {
        assertFalse(DeathItemRules.expired(50_000, 20_000, 3, 4, 1)); // that death only
        assertTrue(DeathItemRules.expired(50_000, 20_000, 3, 5, 1));  // died again
        assertFalse(DeathItemRules.expired(10_000, 20_000, 3, 5, 1)); // still in the grace period
        assertFalse(DeathItemRules.expired(50_000, 20_000, 3, 99, -1)); // relaxed: never
    }
}
