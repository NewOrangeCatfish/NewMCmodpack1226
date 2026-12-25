package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FauxRulesTest {
    @Test
    void angerGrowsWithProximityAndStaring() {
        assertEquals(2, FauxRules.angerStep(0, true, 11.9, false)); // 1.5 + 4 * 0.008 rounds to 2
        assertEquals(6, FauxRules.angerStep(0, true, 0.0, false)); // 5.5 rounds to 6
        assertEquals(4, FauxRules.angerStep(0, true, 6.0, false)); // 3.5 rounds to 4
        assertEquals(9, FauxRules.angerStep(0, true, 0.0, true)); // staring adds 3
        assertEquals(FauxRules.MAX_ANGER, FauxRules.angerStep(1499, true, 0.0, true));
    }

    @Test
    void angerCoolsWhenFarAway() {
        assertEquals(9, FauxRules.angerStep(10, true, 20.0, false));
        assertEquals(9, FauxRules.angerStep(10, false, 0.0, false));
        assertEquals(0, FauxRules.angerStep(0, false, 0.0, false));
    }

    @Test
    void hitsAndFollowSpeed() {
        assertEquals(1600, FauxRules.angerFromHit(0, 4.0F));
        assertEquals(0.5, FauxRules.followSpeed(0), 1e-9);
        assertEquals(0.7, FauxRules.followSpeed(750), 1e-9);
        assertEquals(0.9, FauxRules.followSpeed(3000), 1e-9);
    }

    @Test
    void bigHitsAreCappedOrFinishedOff() {
        assertEquals(5.0F, FauxRules.damageTaken(5.0F, 1.0F));
        assertEquals(20.0F, FauxRules.damageTaken(10.0F, 0.1F)); // chance 3/8
        assertEquals(10.0F / 3.0F, FauxRules.damageTaken(10.0F, 0.5F), 1e-6);
        assertEquals(20.0F, FauxRules.damageTaken(30.0F, 0.99F)); // capped at 15, chance 1
        assertEquals(10.0F, FauxRules.damageTaken(30.0F, 1.1F));
    }

    @Test
    void imposterGrowsWithTheWorld() {
        assertEquals(20.0, FauxRules.imposterHealth(0));
        assertEquals(35.0, FauxRules.imposterHealth(3));
        assertEquals(3.0, FauxRules.imposterDamage(0));
        assertEquals(12.0, FauxRules.imposterDamage(3));
        assertEquals(20, FauxRules.tannedLeatherOdds(0));
        assertEquals(1, FauxRules.tannedLeatherOdds(9));
        assertEquals(3, FauxRules.cutLeatherOdds(3));
    }
}
