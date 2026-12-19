package io.github.neworangecatfish.btcf.mob;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.mob.ai.SpiderWebGoal;
import io.github.neworangecatfish.btcf.mob.ai.WolfHowl;
import org.junit.jupiter.api.Test;

class WolfHowlTest {
    @Test
    void noHowlByDayOrAsABaby() {
        assertEquals(0, WolfHowl.odds(false, false, true, true, 50, false));
        assertEquals(0, WolfHowl.odds(true, true, true, true, 50, false));
    }

    @Test
    void wildWolfOddsAtNight() {
        assertEquals(4800, WolfHowl.odds(true, false, true, false, 0, false));
        assertEquals(240, WolfHowl.odds(true, false, true, true, 0, false), "full moon");
        assertEquals(240, WolfHowl.odds(true, false, true, false, 80, false), "heard a howl");
        assertEquals(4800, WolfHowl.odds(true, false, true, false, 95, false), "howl too fresh: the window is 80 ticks or less");
        assertEquals(0, WolfHowl.odds(true, false, false, false, 0, false), "a tame wolf starts no howl");
        assertEquals(240, WolfHowl.odds(true, false, false, false, 10, false), "a tame wolf answers one");
    }

    @Test
    void sittingWolfOnlyAnswers() {
        assertEquals(0, WolfHowl.odds(true, false, true, true, 0, true));
        assertEquals(240, WolfHowl.odds(true, false, false, false, 40, true));
    }

    @Test
    void onlyTheOneInFourThousandEightHundredNotifiesOthers() {
        assertTrue(WolfHowl.initiates(false, true, 0));
        assertFalse(WolfHowl.initiates(true, true, 0));
        assertFalse(WolfHowl.initiates(false, true, 30));
        assertFalse(WolfHowl.initiates(false, false, 0));
    }

    @Test
    void spiderSpitRangeIsSixUpToTen() {
        assertFalse(SpiderWebGoal.inSpitRange(5.9));
        assertTrue(SpiderWebGoal.inSpitRange(6.0));
        assertTrue(SpiderWebGoal.inSpitRange(9.9));
        assertFalse(SpiderWebGoal.inSpitRange(10.0));
    }
}
