package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SmallRulesTest {
    @Test
    void animalNumbers() {
        assertEquals(15, AnimalNightmareRules.cowHealth(0));
        assertEquals(30, AnimalNightmareRules.cowHealth(3));
        assertEquals(23, AnimalNightmareRules.sheepHealth(3));
        assertEquals(10, AnimalNightmareRules.chickenHealth(3));
        assertEquals(4000, AnimalNightmareRules.milkPeriod(0));
        assertEquals(70, AnimalNightmareRules.horseKickCooldown(9));
        assertEquals(3, AnimalNightmareRules.batWings(0));
        assertEquals(0.75, AnimalNightmareRules.snowballLift(20));
    }

    @Test
    void playerNumbers() {
        assertEquals(600, PlayerNightmareRules.appleWait(false));
        assertEquals(1800, PlayerNightmareRules.appleWait(true));
        assertEquals(60, PlayerNightmareRules.portalWait(0));
        assertEquals(40, PlayerNightmareRules.portalWait(1));
        assertEquals(25, PlayerNightmareRules.portalWait(3));
    }

    @Test
    void monsterNumbers() {
        assertEquals(36, MonsterTrickRules.driftOdds(0, false, false, false));
        assertEquals(4, MonsterTrickRules.driftOdds(3, true, false, false));
        assertEquals(1, MonsterTrickRules.driftOdds(3, true, true, false));
        assertEquals(3, MonsterTrickRules.driftOdds(0, false, false, true));
        assertTrue(MonsterTrickRules.jumps(2.0, 1.74, 1.95, 1.8, 1.0));
        assertFalse(MonsterTrickRules.jumps(1.0, 1.74, 1.95, 1.8, 1.0));
        assertFalse(MonsterTrickRules.jumps(2.0, 1.74, 1.95, 1.8, 9.0));
        assertTrue(MonsterTrickRules.fermentedEye(0, 0));
        assertFalse(MonsterTrickRules.fermentedEye(0, 1));
        // one in eight from the normal drop plus the top-up gives one in four
        double top = MonsterTrickRules.spiderEyeTopUp(0);
        assertEquals(0.25, 0.125 + 0.875 * top, 1.0e-9);
        assertTrue(NightmareRules.bloodZombieHeightAllowed(64, 70));
        assertFalse(NightmareRules.bloodZombieHeightAllowed(20, 64));
        assertTrue(NightmareRules.bloodZombieHeightAllowed(61, 90));
        assertEquals(48, SkeletonVariant.enderHealth(3, true));
    }
}
