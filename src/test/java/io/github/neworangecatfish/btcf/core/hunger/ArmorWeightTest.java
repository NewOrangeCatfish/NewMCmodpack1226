package io.github.neworangecatfish.btcf.core.hunger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArmorWeightTest {
    @Test
    void aFullPlateSuitWeighs44AndDoublesTheHungerCost() {
        int total = ArmorWeight.WEIGHTS.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(44, total);
        // per piece rounding to two decimals: 0.23 + 0.32 + 0.27 + 0.18
        assertEquals(1.0 + 0.23 + 0.32 + 0.27 + 0.18, ArmorWeight.multiplier(10, 14, 12, 8), 1e-9);
    }

    @Test
    void noWeightMeansNoExtraCost() {
        assertEquals(1.0, ArmorWeight.multiplier(), 0.0);
        assertEquals(1.0, ArmorWeight.multiplier(0, 0, 0, 0), 0.0);
        assertEquals(0, ArmorWeight.weightOf("iron_helmet"));
    }

    @Test
    void sizeWordsUseTheBtwThresholds() {
        assertEquals("tiny", ArmorWeight.sizeWord(0.07));
        assertEquals("small", ArmorWeight.sizeWord(0.08));
        assertEquals("small", ArmorWeight.sizeWord(0.159));
        assertEquals("medium", ArmorWeight.sizeWord(0.16));
        assertEquals("medium", ArmorWeight.sizeWord(ArmorWeight.hungerCostModifier(8)));
        assertEquals("large", ArmorWeight.sizeWord(0.24));
        assertEquals("large", ArmorWeight.sizeWord(ArmorWeight.hungerCostModifier(14)));
    }

    @Test
    void weightedAboveTen() {
        assertFalse(ArmorWeight.isWeighted(10));
        assertTrue(ArmorWeight.isWeighted(11));
    }
}
