package io.github.neworangecatfish.btcf.core.time;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TickRateRulesTest {
    @Test
    void rateIsKeptInRange() {
        assertEquals(0.01F, TickRateRules.clamp(0.0F), 1e-6);
        assertEquals(0.01F, TickRateRules.clamp(-5.0F), 1e-6);
        assertEquals(250.0F, TickRateRules.clamp(9000.0F), 1e-6);
        assertEquals(10.0F, TickRateRules.clamp(10.0F), 1e-6);
        assertEquals(1.0F, TickRateRules.clamp(Float.NaN), 1e-6);
    }

    @Test
    void keyValuesNeedTheRightSideOfOne() {
        assertEquals(0.0F, TickRateRules.upKeyValue(1.0F));
        assertEquals(0.0F, TickRateRules.upKeyValue(0.5F));
        assertEquals(10.0F, TickRateRules.upKeyValue(10.0F));
        assertEquals(250.0F, TickRateRules.upKeyValue(1000.0F));
        assertEquals(0.0F, TickRateRules.downKeyValue(1.0F));
        assertEquals(0.0F, TickRateRules.downKeyValue(3.0F));
        assertEquals(0.25F, TickRateRules.downKeyValue(0.25F));
        assertEquals(0.01F, TickRateRules.downKeyValue(0.0001F), 1e-6);
    }

    @Test
    void describeShowsMultiplierAndTicksPerSecond() {
        assertEquals("10.00x (200.0 t/s)", TickRateRules.describe(10.0F));
        assertEquals("0.25x (5.0 t/s)", TickRateRules.describe(0.25F));
    }

    @Test
    void speedTestResultIsTicksAgainstTime() {
        // 20 ticks in one second is normal speed
        assertEquals(1.0F, TickRateRules.rateOf(20, 1_000_000_000L), 1e-4);
        assertEquals(10.0F, TickRateRules.rateOf(200, 1_000_000_000L), 1e-3);
        assertEquals(0.0F, TickRateRules.rateOf(0, 1_000_000_000L));
        assertEquals(0.0F, TickRateRules.rateOf(20, 0));
    }

    @Test
    void pacerCarriesFractionsOfAMillisecond() {
        TickRateRules.Pacer p = new TickRateRules.Pacer();
        assertEquals(50, p.nextMillis(1.0F));
        assertEquals(200, p.nextMillis(0.25F));
        // 250x is 0.2 ms a tick: over 1000 ticks the total is 200 ms
        p.reset();
        long total = 0;
        for (int i = 0; i < 1000; i++) {
            total += p.nextMillis(250.0F);
        }
        assertEquals(200, total, 1);
        // 3x is 16.67 ms: 300 ticks make 5000 ms
        p.reset();
        total = 0;
        for (int i = 0; i < 300; i++) {
            total += p.nextMillis(3.0F);
        }
        assertEquals(5000, total, 1);
    }
}
