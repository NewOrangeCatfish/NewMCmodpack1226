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
}
