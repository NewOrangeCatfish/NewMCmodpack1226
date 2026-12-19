package io.github.neworangecatfish.btcf.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FireStarterChanceTest {
    private final FireStarterChance plough = new FireStarterChance(-0.1F, 0.1F, 0.001F);
    private final FireStarterChance drill = new FireStarterChance(-0.1F, 0.1F, 0.004F);

    @Test
    void firstUsesNeverWork() {
        var a = plough.attempt(plough.baseChance, 0, 100, () -> 0.0);
        assertFalse(a.success(), "chance -0.1 never beats a roll of 0.0");
        assertEquals(-0.099F, a.accumulated(), 1e-6);
        assertEquals(100, a.lastUse());
    }

    @Test
    void chanceRisesToTheMaximum() {
        float acc = drill.baseChance;
        long t = 100;
        for (int i = 0; i < 200; i++) {
            var a = drill.attempt(acc, t, t + 1, () -> 1.0);
            acc = a.accumulated();
            t++;
        }
        assertEquals(0.1F, acc, 1e-6, "capped at the max chance");
    }

    @Test
    void drillBecomesPossibleAfter25UsesPloughAfter100() {
        assertEquals(26, usesUntilPossible(drill));
        assertEquals(101, usesUntilPossible(plough));
    }

    private int usesUntilPossible(FireStarterChance c) {
        float acc = c.baseChance;
        long t = 100;
        for (int i = 1; i < 1000; i++) {
            var a = c.attempt(acc, t, t + 1, () -> 0.0);
            if (a.success()) return i;
            acc = a.accumulated();
            t++;
        }
        return -1;
    }

    @Test
    void idleTimeDecaysTheChanceButNotBelowBase() {
        // 0.1 chance, 40 + 400 idle ticks: 400 * 2.5E-4 = 0.1 lost
        var a = drill.attempt(0.1F, 1000, 1440, () -> 0.5);
        assertFalse(a.success());
        assertEquals(-0.0F + drill.increasePerUse, a.accumulated(), 1e-5);
        var b = drill.attempt(0.1F, 1000, 100000, () -> 0.5);
        assertEquals(drill.baseChance + drill.increasePerUse, b.accumulated(), 1e-6, "floor is the base chance");
    }

    @Test
    void noDecayInsideTheDelayAndTimeGoingBackResets() {
        var a = drill.attempt(0.1F, 1000, 1040, () -> 0.5);
        assertEquals(0.1F, a.accumulated(), 1e-6);
        var b = drill.attempt(0.1F, 1000, 900, () -> 0.5);
        assertEquals(drill.baseChance + drill.increasePerUse, b.accumulated(), 1e-6);
    }

    @Test
    void rollEqualToChanceSucceeds() {
        assertTrue(drill.attempt(0.1F, 0, 5, () -> 0.1F).success());
    }
}
