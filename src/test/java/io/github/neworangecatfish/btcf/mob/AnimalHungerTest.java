package io.github.neworangecatfish.btcf.mob;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AnimalHungerTest {
    @Test
    void levelRisesEveryFullPeriod() {
        AnimalHunger h = new AnimalHunger();
        for (int i = 0; i < AnimalHunger.FULL_HUNGER_COUNT - 1; i++) {
            assertEquals(AnimalHunger.Event.NONE, h.tick(false));
        }
        assertEquals(AnimalHunger.Event.LEVEL_UP, h.tick(false));
        assertEquals(1, h.level());
        assertEquals(AnimalHunger.FULL_HUNGER_COUNT, h.countdown());
    }

    @Test
    void babiesGetHungryTwiceAsFast() {
        AnimalHunger h = new AnimalHunger();
        for (int i = 0; i < AnimalHunger.FULL_HUNGER_COUNT / 2 - 1; i++) {
            h.tick(true);
        }
        assertEquals(AnimalHunger.Event.LEVEL_UP, h.tick(true));
    }

    @Test
    void starvingAnimalTakesDamageWhenCountdownRunsOut() {
        AnimalHunger h = new AnimalHunger();
        h.load(2, 1, AnimalHunger.HEALING_PERIOD);
        assertEquals(AnimalHunger.Event.STARVE_DAMAGE, h.tick(false));
        assertEquals(2, h.level()); // stays starving
    }

    @Test
    void eatingLowersTheLevelAboveThreshold() {
        AnimalHunger h = new AnimalHunger();
        h.load(1, 20000, AnimalHunger.HEALING_PERIOD);
        assertFalse(h.addFood(2000));          // 22000: not above 25500 yet
        assertTrue(h.addFood(4000));           // 26000 -> level 0, countdown 2000
        assertEquals(0, h.level());
        assertEquals(2000, h.countdown());
    }

    @Test
    void fullyFedAnimalCannotStoreMoreThanThreshold() {
        AnimalHunger h = new AnimalHunger();
        h.addFood(100000);
        assertEquals(AnimalHunger.LEVEL_DOWN_HUNGER_COUNT, h.countdown());
        assertEquals(0, h.level());
    }

    @Test
    void healingOnlyWhenFedAndWounded() {
        AnimalHunger h = new AnimalHunger();
        for (int i = 0; i < AnimalHunger.HEALING_PERIOD - 1; i++) {
            assertFalse(h.tickHealing(true));
        }
        assertTrue(h.tickHealing(true));
        assertFalse(h.tickHealing(false));
        h.load(1, 100, 5);
        assertFalse(h.tickHealing(true));
        assertEquals(5, h.healing());
    }

    @Test
    void dropScalingByHunger() {
        assertEquals(4, AnimalHunger.scaleDrop("meat", 4, 0));
        assertEquals(2, AnimalHunger.scaleDrop("meat", 4, 1));
        assertEquals(0, AnimalHunger.scaleDrop("meat", 4, 2));
        assertEquals(2, AnimalHunger.scaleDrop("halve", 4, 2));
        assertEquals(0, AnimalHunger.scaleDrop("fed", 1, 1));
        assertEquals(3, AnimalHunger.scaleDrop(null, 3, 2));
        assertThrows(IllegalArgumentException.class, () -> AnimalHunger.scaleDrop("nope", 1, 0));
    }

    @Test
    void speedPenaltyGrowsWithHunger() {
        assertEquals(0.0, AnimalHunger.speedPenalty(0));
        assertTrue(AnimalHunger.speedPenalty(2) < AnimalHunger.speedPenalty(1));
    }
}
