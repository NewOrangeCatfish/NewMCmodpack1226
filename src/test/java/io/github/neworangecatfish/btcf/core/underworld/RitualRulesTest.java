package io.github.neworangecatfish.btcf.core.underworld;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RitualRulesTest {
    @Test
    void theAltarNeedsSixteenBlocksOfSteel() {
        var offsets = RitualRules.steelOffsets();
        assertEquals(16, offsets.size());
        assertEquals(16, offsets.stream().map(o -> o[0] + "," + o[1] + "," + o[2]).distinct().count());
        assertTrue(offsets.stream().allMatch(o -> o[1] < 0 && o[1] >= -4));
    }

    @Test
    void threeGrowingWavesComeDuringTheRitual() {
        assertEquals(3, RitualRules.waves());
        assertFalse(RitualRules.waveDue(0, 19));
        assertTrue(RitualRules.waveDue(0, 20));
        assertFalse(RitualRules.waveDue(1, 419));
        assertTrue(RitualRules.waveDue(2, 820));
        assertFalse(RitualRules.waveDue(3, 100000));
        assertEquals(5 + 7 + 9, RitualRules.waveSize(0) + RitualRules.waveSize(1) + RitualRules.waveSize(2));
    }

    @Test
    void theRitualEndsOnlyWhenTheWavesAreDead() {
        assertFalse(RitualRules.complete(RitualRules.DURATION - 1, 0));
        assertFalse(RitualRules.complete(RitualRules.DURATION, 1));
        assertTrue(RitualRules.complete(RitualRules.DURATION, 0));
    }
}
