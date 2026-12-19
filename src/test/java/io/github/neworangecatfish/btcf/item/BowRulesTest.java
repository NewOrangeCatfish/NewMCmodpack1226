package io.github.neworangecatfish.btcf.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BowRulesTest {
    @Test
    void noModifierKeepsTheCharge() {
        assertEquals(20, BowRules.chargeAfterModifier(20, 1.0F));
        assertEquals(7, BowRules.chargeAfterModifier(7, 1.5F));
    }

    @Test
    void modifierScalesThePullPower() {
        for (int c = 1; c <= 20; c++) {
            for (float m : new float[] {0.25F, 0.5F, 0.75F}) {
                int c2 = BowRules.chargeAfterModifier(c, m);
                assertTrue(c2 <= c, "weaker never charges more");
                assertEquals(BowRules.pull(c) * m, BowRules.pull(c2), 0.06F, "charge " + c + " modifier " + m);
            }
        }
        assertEquals(0, BowRules.chargeAfterModifier(20, 0.0F));
    }
}
