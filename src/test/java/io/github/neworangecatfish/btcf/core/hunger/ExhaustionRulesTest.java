package io.github.neworangecatfish.btcf.core.hunger;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ExhaustionRulesTest {
    @Test
    void walkingCostsWhatVanillaDoesNotCharge() {
        assertEquals(0.01f, ExhaustionRules.movementExtra(ExhaustionRules.Move.WALK, 1f, 1.0), 1e-6);
        assertEquals(0.01f, ExhaustionRules.movementExtra(ExhaustionRules.Move.WALK, 1f, 0.2), 1e-6); // not scaled
    }

    @Test
    void sprintingScalesWithTheMode() {
        assertEquals(0f, ExhaustionRules.movementExtra(ExhaustionRules.Move.SPRINT, 10f, 1.0), 1e-6);
        assertEquals(-0.5f, ExhaustionRules.movementExtra(ExhaustionRules.Move.SPRINT, 10f, 0.5), 1e-6);
    }

    @Test
    void swimmingDamageAndPoisonTopUpVanilla() {
        assertEquals(0.05f, ExhaustionRules.movementExtra(ExhaustionRules.Move.SURFACE, 10f, 1.0), 1e-6);
        assertEquals(0.005f, ExhaustionRules.swimUp(0.2), 1e-6);
        assertEquals(0.2f, ExhaustionRules.damageExtra(0.1f), 1e-6);
        assertEquals(0.04f, ExhaustionRules.hungerEffectExtra(1), 1e-6);
    }
}
