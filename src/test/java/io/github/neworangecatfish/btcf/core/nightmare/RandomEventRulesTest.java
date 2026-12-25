package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event;
import org.junit.jupiter.api.Test;

class RandomEventRulesTest {
    /** Noon of the given day number. */
    private static long noon(int day) {
        return (day - 1) * 24000L + 6000L;
    }

    /** Midnight of the given day number. */
    private static long midnight(int day) {
        return (day - 1) * 24000L + 18000L;
    }

    @Test
    void eventsFollowTheDayNumber() {
        NightmareStage hard = NightmareStage.HARDMODE;
        assertEquals(Event.SLIME_RAIN, RandomEventRules.at(hard, noon(33)));
        assertEquals(Event.SLIME_RAIN, RandomEventRules.at(hard, noon(133)));
        assertEquals(Event.JELLY_SLIMES, RandomEventRules.at(hard, noon(76)));
        assertEquals(Event.GREAT_HARVEST, RandomEventRules.at(hard, noon(74)));
        assertEquals(Event.HELL, RandomEventRules.at(hard, midnight(100)));
        assertEquals(Event.TREE_HARVEST, RandomEventRules.at(hard, noon(50)));
        assertEquals(Event.SPIDER_RAIN, RandomEventRules.at(hard, midnight(42)));
        assertEquals(Event.NONE, RandomEventRules.at(hard, noon(42)));
        assertEquals(Event.NONE, RandomEventRules.at(hard, midnight(33)));
        assertEquals(Event.NONE, RandomEventRules.at(hard, 0L));
    }

    @Test
    void mostEventsWaitForTheNether() {
        NightmareStage early = NightmareStage.PRE_HARDMODE;
        assertEquals(Event.NONE, RandomEventRules.at(early, noon(33)));
        assertEquals(Event.NONE, RandomEventRules.at(early, midnight(42)));
        assertEquals(Event.JELLY_SLIMES, RandomEventRules.at(early, noon(76)));
        assertEquals(Event.TREE_HARVEST, RandomEventRules.at(early, noon(50)));
    }

    @Test
    void twoInThreeBecomeSpiders() {
        assertFalse(RandomEventRules.becomesSpider(0));
        assertTrue(RandomEventRules.becomesSpider(1));
        assertTrue(RandomEventRules.becomesSpider(2));
    }
}
