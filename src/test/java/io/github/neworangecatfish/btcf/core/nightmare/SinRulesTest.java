package io.github.neworangecatfish.btcf.core.nightmare;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SinRulesTest {

    @Test
    void greedPrideWrathAndLust() {
        assertFalse(SinRules.greed(999, -60), "not in the first 1000 ticks");
        assertTrue(SinRules.greed(1000, 0));
        assertFalse(SinRules.greed(24000L * 7, 0), "the second week asks for more depth");
        assertTrue(SinRules.greed(24000L * 7, -41));
        assertFalse(SinRules.greed(24000L * 14, -60));
        assertTrue(SinRules.pride(601, -54));
        assertFalse(SinRules.pride(600, -54));
        assertFalse(SinRules.pride(601, -53));
        assertTrue(SinRules.wrath(40, 29));
        assertFalse(SinRules.wrath(40, 30));
        assertTrue(SinRules.lust(false, false, 0), "bare hands");
        assertTrue(SinRules.lust(false, true, 2), "a wooden pickaxe");
        assertFalse(SinRules.lust(false, true, 4), "a stone pickaxe mines fast enough in the source's numbers");
        assertFalse(SinRules.lust(true, false, 0), "a chisel");
    }
}
