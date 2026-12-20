package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.lamp.GloomLampRules;
import org.junit.jupiter.api.Test;

class GloomLampRulesTest {
    @Test
    void radiusGrowsEightPerSpeedUpgradeAndStopsAtFour() {
        assertEquals(16, GloomLampRules.radius(0));
        assertEquals(24, GloomLampRules.radius(1));
        assertEquals(48, GloomLampRules.radius(4));
        assertEquals(48, GloomLampRules.radius(9));
        assertEquals(16, GloomLampRules.radius(-3));
    }

    @Test
    void drawIsLowByDayHighAtNightAndShrinksWithEnergyUpgrades() {
        assertEquals(4, GloomLampRules.draw(false, 0));
        assertEquals(12, GloomLampRules.draw(true, 0));
        assertEquals(9, GloomLampRules.draw(true, 1));
        assertTrue(GloomLampRules.draw(true, 4) < GloomLampRules.draw(true, 3));
        assertEquals(GloomLampRules.draw(true, 4), GloomLampRules.draw(true, 40));
        assertTrue(GloomLampRules.draw(false, 4) >= 1);
    }

    @Test
    void aBufferHoldsHalfAMinuteOfNightAndOneSolarPanelCoversTheDay() {
        // 10000 FE buffer at 12 FE/t is 833 ticks of strained running, more than 40 seconds
        assertTrue(GloomLampRules.CAPACITY / GloomLampRules.DRAW_NIGHT > 20 * 40);
        assertTrue(GloomLampRules.MAX_RECEIVE >= GloomLampRules.DRAW_NIGHT);
    }

    @Test
    void spawnsAreBlockedOnlyInAThreeByThreeCubeWhateverTheUpgrades() {
        assertTrue(GloomLampRules.blocksSpawnAt(0, 0, 0));
        assertTrue(GloomLampRules.blocksSpawnAt(1, -1, 1));
        assertFalse(GloomLampRules.blocksSpawnAt(2, 0, 0));
        assertFalse(GloomLampRules.blocksSpawnAt(0, 2, 0));
        assertFalse(GloomLampRules.blocksSpawnAt(0, 0, -2));
        assertTrue(GloomLampRules.SPAWN_BLOCK_REACH < GloomLampRules.BASE_RADIUS);
    }

    @Test
    void insideIsASphere() {
        assertTrue(GloomLampRules.inside(16, 0, 0, 16));
        assertFalse(GloomLampRules.inside(16.1, 0, 0, 16));
        assertTrue(GloomLampRules.inside(9, 9, 9, 16));
        assertFalse(GloomLampRules.inside(10, 10, 10, 16));
    }
}
