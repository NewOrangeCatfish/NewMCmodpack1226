package io.github.neworangecatfish.btcf.log;

import static io.github.neworangecatfish.btcf.log.ChewedLogRules.Drop.SAW_DUST;
import static io.github.neworangecatfish.btcf.log.ChewedLogRules.Drop.STICK;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChewedLogRulesTest {
    @Test
    void stepsGiveStickSawDustStickThenSawDust() {
        assertArrayEquals(new ChewedLogRules.Drop[] {STICK}, ChewedLogRules.stepDrops(0, false));
        assertArrayEquals(new ChewedLogRules.Drop[] {SAW_DUST}, ChewedLogRules.stepDrops(1, false));
        assertArrayEquals(new ChewedLogRules.Drop[] {STICK}, ChewedLogRules.stepDrops(2, false));
        assertArrayEquals(new ChewedLogRules.Drop[] {SAW_DUST}, ChewedLogRules.stepDrops(3, false));
        assertArrayEquals(new ChewedLogRules.Drop[] {SAW_DUST, SAW_DUST}, ChewedLogRules.stepDrops(1, true));
        assertArrayEquals(new ChewedLogRules.Drop[] {SAW_DUST, SAW_DUST}, ChewedLogRules.stepDrops(3, true));
        assertTrue(ChewedLogRules.isFinished(3));
        assertFalse(ChewedLogRules.isFinished(2));
    }

    @Test
    void spikeNeedsOneOpenEnd() {
        assertTrue(ChewedLogRules.becomesSpike(3, false, true, false));
        assertTrue(ChewedLogRules.becomesSpike(3, false, false, true));
        assertFalse(ChewedLogRules.becomesSpike(3, false, true, true));
        assertFalse(ChewedLogRules.becomesSpike(3, false, false, false));
        assertFalse(ChewedLogRules.becomesSpike(2, false, true, false));
        assertFalse(ChewedLogRules.becomesSpike(3, true, true, false));
        assertEquals(3.0F, ChewedLogRules.hardnessFactor(true));
    }
}
