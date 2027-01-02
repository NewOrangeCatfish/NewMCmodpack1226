package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.gloom.GloomModel;
import org.junit.jupiter.api.Test;

class GloomModelTest {
    @Test
    void levelOneOnFirstDarkTick() {
        GloomModel g = new GloomModel();
        g.tick(true, 1.0);
        assertEquals(1, g.level());
    }

    @Test
    void levelsStepEvery1200Ticks() {
        GloomModel g = new GloomModel();
        g.tick(true, 1.0);              // level 1, counter 0
        for (int i = 0; i < 1200; i++) g.tick(true, 1.0);
        assertEquals(1, g.level());     // counter is 1200, not above
        g.tick(true, 1.0);
        assertEquals(2, g.level());
        for (int i = 0; i < 1201; i++) g.tick(true, 1.0);
        assertEquals(3, g.level());
        for (int i = 0; i < 5000; i++) g.tick(true, 1.0);
        assertEquals(3, g.level());
    }

    @Test
    void lightResetsAtOnce() {
        GloomModel g = new GloomModel();
        g.restore(3, 700);
        g.tick(false, 1.0);
        assertEquals(0, g.level());
        assertEquals(0, g.counter());
    }

    @Test
    void biteChanceRisesFromOnePercentToFive() {
        assertEquals(0.01, GloomModel.biteChance(0), 1e-9);
        assertEquals(0.03, GloomModel.biteChance(600), 1e-9);
        assertEquals(0.05, GloomModel.biteChance(1200), 1e-9);
        assertEquals(0.05, GloomModel.biteChance(99999), 1e-9);
    }

    @Test
    void biteOnlyAtLevelThree() {
        GloomModel g = new GloomModel();
        g.restore(2, 0);
        assertFalse(g.tick(true, 0.0).bite());
        g.restore(3, 0);
        assertTrue(g.tick(true, 0.0).bite());
        assertFalse(g.tick(true, 0.99).bite());
    }

    @Test
    void nauseaEvery80TicksAtLevelThree() {
        GloomModel g = new GloomModel();
        g.restore(3, 0);
        int count = 0;
        for (int i = 0; i < 800; i++) {
            if (g.tick(true, 1.0).nausea()) count++;
        }
        assertEquals(10, count);
    }

    // 18000 is midnight, where the celestial angle is 0.5; moon phase 0 is full, 4 is new
    private static int midnight(int moonDay, double rain) {
        return GloomModel.skyDarkening(0.5, moonDay * 24000L + 18000L, rain, 0.0);
    }

    @Test
    void onlyANewMoonTakesAllTheSkyLight() {
        assertEquals(15, midnight(4, 0.0));
        for (int day = 0; day < 8; day++) {
            if (day != 4) assertTrue(midnight(day, 0.0) < 15, "moon day " + day);
        }
    }

    @Test
    void aThunderstormAlsoBlacksOutACrescentNight() {
        assertTrue(midnight(3, 0.0) < 15);
        assertTrue(midnight(3, 1.0) < 15, "plain rain is not enough");
        assertEquals(15, GloomModel.skyDarkening(0.5, 3 * 24000L + 18000L, 1.0, 1.0));
        assertTrue(GloomModel.skyDarkening(0.5, 18000L, 1.0, 1.0) < 15, "a full moon still shines through a storm");
    }

    @Test
    void noonIsNeverGloom() {
        assertEquals(0, GloomModel.skyDarkening(0.0, 6000L, 0.0, 0.0));
        assertTrue(GloomModel.skyDarkening(0.0, 4 * 24000L + 6000L, 1.0, 1.0) < 15);
    }

    @org.junit.jupiter.api.Test
    void anEclipseDarkensTheNoonSkyBySeven() {
        org.junit.jupiter.api.Assertions.assertEquals(0, io.github.neworangecatfish.btcf.core.gloom.GloomModel.skyDarkening(0.0, 6000L, 0.0, 0.0, false));
        org.junit.jupiter.api.Assertions.assertEquals(7, io.github.neworangecatfish.btcf.core.gloom.GloomModel.skyDarkening(0.0, 6000L, 0.0, 0.0, true));
    }
}
