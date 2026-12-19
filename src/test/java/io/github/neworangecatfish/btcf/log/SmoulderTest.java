package io.github.neworangecatfish.btcf.log;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SmoulderTest {
    @Test
    void spreadChanceFollowsBtwFormula() {
        assertEquals(0, Smoulder.spreadChance(0, false));
        assertEquals(2, Smoulder.spreadChance(5, false)); // (5 + 61) / 30 (logs, leaves: 5 to 60)
        assertEquals(1, Smoulder.spreadChance(5, true));
        assertEquals(4, Smoulder.spreadChance(60, false));
        assertEquals(2, Smoulder.spreadChance(60, true));
    }
}
