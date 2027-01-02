package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ToggleRulesTest {
    @Test
    void realTimeClockStepsOnceIn36() {
        int steps = 0;
        for (int i = 1; i <= 72; i++) {
            if (ToggleRules.clockAdvances(i)) {
                steps++;
            }
        }
        assertEquals(2, steps);
        assertEquals(0, ToggleRules.realTimeMilestone(47600));
        assertEquals(1, ToggleRules.realTimeMilestone(47601));
        assertEquals(2, ToggleRules.realTimeMilestone(96001));
    }

    @Test
    void magicMonstersOnlyLetWitchesSpawn() {
        assertTrue(ToggleRules.magicDenies(true, false));
        assertFalse(ToggleRules.magicDenies(true, true));
        assertFalse(ToggleRules.magicDenies(false, false));
    }

    @Test
    void fastVillagersRestockFourTimesADay() {
        assertEquals(24000L, ToggleRules.restockPeriod(false));
        assertEquals(6000L, ToggleRules.restockPeriod(true));
    }

    @Test
    void netherSpawnersSurviveBlasts() {
        assertTrue(ToggleRules.spawnerSurvives(true, true));
        assertFalse(ToggleRules.spawnerSurvives(false, true));
        assertFalse(ToggleRules.spawnerSurvives(true, false));
    }

    @Test
    void anvilCostsAreCheaperInNightmare() {
        assertEquals(7, ToggleRules.anvilBaseCost(false, 7));
        assertEquals(3, ToggleRules.anvilBaseCost(true, 7));
        assertEquals(14, ToggleRules.anvilNextCost(7));
    }

    @Test
    void babyZombiesNeedMoreVariants() {
        assertTrue(ToggleRules.babyZombie(true, 0));
        assertFalse(ToggleRules.babyZombie(true, 5));
        assertFalse(ToggleRules.babyZombie(false, 0));
    }

    @Test
    void bloodmareMakesEveryNightABloodMoon() {
        long night = 24000L * 3 + 18000L; // day 4, not a full moon, not day 9
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, night, 3, false));
        assertTrue(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, night, 3, true));
        assertTrue(NightmareRules.isBloodMoon(NightmareStage.PRE_HARDMODE, true, night, 3, true), "the source gives it before hardmode too");
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, 24000L * 3 + 2000L, 3, true));
    }
}
