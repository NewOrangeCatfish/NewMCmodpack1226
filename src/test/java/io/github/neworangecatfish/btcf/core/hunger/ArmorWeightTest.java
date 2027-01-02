package io.github.neworangecatfish.btcf.core.hunger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArmorWeightTest {
    @Test
    void aFullPlateSuitWeighs44AndDoublesTheHungerCost() {
        int total = ArmorWeight.WEIGHTS.entrySet().stream().filter(e -> !e.getKey().startsWith("nm_")).mapToInt(java.util.Map.Entry::getValue).sum();
        assertEquals(44, total);
        // per piece rounding to two decimals: 0.23 + 0.32 + 0.27 + 0.18
        assertEquals(1.0 + 0.23 + 0.32 + 0.27 + 0.18, ArmorWeight.multiplier(10, 14, 12, 8), 1e-9);
    }

    @Test
    void noWeightMeansNoExtraCost() {
        assertEquals(1.0, ArmorWeight.multiplier(), 0.0);
        assertEquals(1.0, ArmorWeight.multiplier(0, 0, 0, 0), 0.0);
        assertEquals(0, ArmorWeight.weightOf("iron_helmet"));
        assertEquals(0, ArmorWeight.vanillaWeightOf("leather_helmet"));
    }

    @Test
    void vanillaSetsHaveTheBtwWeights() {
        int chain = 0, iron = 0, diamond = 0, gold = 0;
        for (String piece : new String[] {"helmet", "chestplate", "leggings", "boots"}) {
            chain += ArmorWeight.vanillaWeightOf("chainmail_" + piece);
            iron += ArmorWeight.vanillaWeightOf("iron_" + piece);
            diamond += ArmorWeight.vanillaWeightOf("diamond_" + piece);
            gold += ArmorWeight.vanillaWeightOf("golden_" + piece);
        }
        assertEquals(10, chain);
        assertEquals(24, iron);
        assertEquals(25, diamond);
        assertEquals(24, gold);
        assertEquals(1.0 + 0.11 + 0.18 + 0.16 + 0.09, ArmorWeight.multiplier(5, 8, 7, 4), 1e-9);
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
