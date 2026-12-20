package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.hud.HudText;
import java.util.List;
import org.junit.jupiter.api.Test;

class HudTextTest {
    @Test
    void clockStartsAtSixAndFollowsTheTicks() {
        assertEquals("06:00", HudText.clock(0));
        assertEquals("07:25", HudText.clock(1417)); // the owner's BTW screenshot, Day 1 07:25
        assertEquals("00:00", HudText.clock(18000));
        assertEquals("04:25", HudText.clock(22417)); // Night 3 04:25
        assertEquals("04:25", HudText.clock(2 * 24000L + 22417));
    }

    @Test
    void dayAndNightLabelsMatchTheScreenshots() {
        assertEquals("Day 1", HudText.dayLabel(1417));
        assertEquals("Night 3", HudText.dayLabel(2 * 24000L + 22417));
    }

    @Test
    void bloodMoonCountdownIsEightDaysOnDayOne() {
        assertEquals(8, HudText.daysUntilBloodMoon(1417));
        assertEquals("Blood Moon in 8 Days", HudText.bloodMoonLine(1417, false));
        assertEquals("Blood Moon in 1 Day", HudText.bloodMoonLine(7 * 24000L + 1000, false)); // day count 8
        assertEquals("Blood Moon Tonight", HudText.bloodMoonLine(8 * 24000L + 1000, false)); // day count 9, daytime
        assertNull(HudText.bloodMoonLine(8 * 24000L + 19000, false));
        assertEquals("Blood Moon", HudText.bloodMoonLine(8 * 24000L + 19000, true));
        assertEquals(15, HudText.daysUntilBloodMoon(8 * 24000L + 23900), "the dawn belongs to day 10, so 15 days to go");
    }

    @Test
    void dateLinesStackTopToBottom() {
        assertEquals(List.of("Blood Moon in 8 Days", "Day 1", "07:25"), HudText.dateLines(1417, true, false, false, 0));
        assertEquals(List.of("Day 1", "07:25", "00:01:02:03"), HudText.dateLines(1417, false, false, true, (3600L + 120 + 3) * 20));
    }

    @Test
    void bloodMoonLineWaitsForTheHardmode() {
        assertFalse(HudText.showBloodMoon(true, 0), "no Blood Moon line before the portal is lit");
        assertTrue(HudText.showBloodMoon(true, 1));
        assertTrue(HudText.showBloodMoon(true, 3));
        assertFalse(HudText.showBloodMoon(false, 3), "not without Nightmare Mode");
    }

    @Test
    void playTimeFormat() {
        assertEquals("06:02:39:32", HudText.playTime(((6 * 86400L) + 2 * 3600 + 39 * 60 + 32) * 20));
    }
}
