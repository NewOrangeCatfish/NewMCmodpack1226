package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AnvilFallTest {
    @Test
    void chanceGrowsPerBlockAndIsFiveTimesVanillas() {
        assertEquals(0.25F, AnvilFall.chance(1.0F));
        assertEquals(0.75F, AnvilFall.chance(2.9999998F));
        assertEquals(1.0F, AnvilFall.chance(4.0000005F));
        assertEquals(1.0F, AnvilFall.chance(30F));
        assertEquals(0F, AnvilFall.chance(0.2F));
    }
}
