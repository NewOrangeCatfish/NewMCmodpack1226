package io.github.neworangecatfish.btcf.core.mining;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MiningSpeedTest {
    @Test
    void theBareHandDigsAtOneTwoHundredth() {
        // vanilla gives /30 for a block the hand may harvest and /100 otherwise; both end at /200
        assertEquals(30f / 200f, MiningSpeed.factor(false, true, 1f), 1e-6);
        assertEquals(100f / 200f, MiningSpeed.factor(false, false, 1f), 1e-6);
        assertEquals(30f / 100f, MiningSpeed.factor(false, true, 0.5f), 1e-6); // classic
    }

    @Test
    void theRightToolDigsAtOneThirtieth() {
        assertEquals(1f, MiningSpeed.factor(true, true, 1f), 1e-6);
        assertEquals(100f / 30f, MiningSpeed.factor(true, false, 1f), 1e-6); // stone pickaxe on stone
    }
}
