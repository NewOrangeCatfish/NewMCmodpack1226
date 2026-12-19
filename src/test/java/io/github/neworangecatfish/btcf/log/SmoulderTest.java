package io.github.neworangecatfish.btcf.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void hardLandingsExplodeLikeBtw() {
        assertFalse(Smoulder.landingExplodes(5, 0, false)); // d = 0: never
        assertFalse(Smoulder.landingExplodes(3, 0, false));
        assertTrue(Smoulder.landingExplodes(6, 0, false)); // d = 1: only roll 0
        assertFalse(Smoulder.landingExplodes(6, 1, false));
        assertTrue(Smoulder.landingExplodes(10, 4, false)); // d = 5: always
        assertFalse(Smoulder.landingExplodes(20, 0, true)); // water cushions it
    }
}
