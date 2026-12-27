package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FearRulesTest {
    /** Noon in the open, full health: nothing to be afraid of. */
    private static float day(float fear) {
        return FearRules.update(fear, false, true, 1.0F, 70, false, false, 20.0F, 20.0F);
    }

    @Test
    void noonLeavesFearAlone() {
        assertEquals(0.0F, day(0.0F));
        assertEquals(0.4F, day(0.4F));
    }

    @Test
    void gloomAndNightOnlyRaise() {
        float night = FearRules.update(0.0F, false, true, 0.0F, 70, true, true, 20.0F, 20.0F);
        assertTrue(night > 0.0F, "a dark night with gloom is frightening");
        assertTrue(FearRules.update(1.0F, false, true, 0.0F, 70, true, true, 20.0F, 20.0F) >= 1.0F, "they never lower it");
    }

    @Test
    void addStacksAndStaysInRange() {
        assertEquals(FearRules.SKULL, FearRules.add(0.0F, FearRules.SKULL, FearRules.SKULL_CAP), 1e-6F);
        float f = 0.0F;
        for (int i = 0; i < 20; i++) {
            f = FearRules.add(f, FearRules.SKULL, FearRules.SKULL_CAP);
        }
        assertEquals(FearRules.SKULL_CAP, f, 1e-6F);
    }

    @Test
    void fearFadesSlowerWhenHigh() {
        float high = 0.9F - FearRules.fade(0.9F);
        float low = 0.4F - FearRules.fade(0.4F);
        assertEquals(0.9F * 0.0015F, high, 1e-6F);
        assertEquals(0.4F * 0.005F, low, 1e-6F);
        assertEquals(0.0F, FearRules.fade(0.001F));
    }
}
