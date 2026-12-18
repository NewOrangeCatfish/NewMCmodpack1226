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
            assertEquals(AnimalHunger.Event.NONE, h.tick(true));
        }
        assertEquals(AnimalHunger.Event.STARVE_DAMAGE_BABY, h.tick(true)); // countdown hit 0 after 12000 ticks
        assertEquals(0, h.level()); // babies take damage instead of going down a level
    }

    @Test
    void starvingAnimalTakesDamageWhenCountdownRunsOut() {
        AnimalHunger h = new AnimalHunger();
        h.load(2, 1, AnimalHunger.HEALING_PERIOD);
        assertEquals(AnimalHunger.Event.STARVE_DAMAGE_ADULT, h.tick(false));
        assertEquals(2, h.level()); // stays starving
        assertEquals(AnimalHunger.FULL_HUNGER_COUNT, h.countdown());
    }

    @Test
    void babyWithEmptyCountdownTakesDamageEveryTick() {
        AnimalHunger h = new AnimalHunger();
        h.load(0, 1, AnimalHunger.HEALING_PERIOD);
        assertEquals(AnimalHunger.Event.STARVE_DAMAGE_BABY, h.tick(true));
        assertEquals(AnimalHunger.Event.STARVE_DAMAGE_BABY, h.tick(true));
        assertEquals(0, h.level());
    }

    @Test
    void startCountdownVariesBelowGrazeGain() {
        AnimalHunger h = new AnimalHunger();
        h.initWithVariance(400, b -> b - 1);
        assertEquals(AnimalHunger.FULL_HUNGER_COUNT - 399, h.countdown());
    }

    @Test
    void wolfEatingDropsOneLevelAndResetsCountdown() {
        AnimalHunger h = new AnimalHunger();
        h.load(2, 5, AnimalHunger.HEALING_PERIOD);
        h.wolfEat();
        assertEquals(1, h.level());
        assertEquals(AnimalHunger.FULL_HUNGER_COUNT, h.countdown());
    }

    @Test
    void hungryEnoughRules() {
        AnimalHunger h = new AnimalHunger();
        assertTrue(h.isHungryEnoughToEat());          // 24000 <= 24000
        h.addFood(1);
        assertFalse(h.isHungryEnoughToEat());
        assertFalse(h.isWolfHungryEnoughToEat(false));
        h.load(0, 7000, 1);
        assertTrue(h.isWolfHungryEnoughToEat(true));  // baby under 8000
        assertFalse(h.isWolfHungryEnoughToEat(false));
        assertTrue(h.isHungryEnoughToMoveToGraze(false));
        h.load(0, 13000, 1);
        assertFalse(h.isHungryEnoughToMoveToGraze(false));
        assertTrue(h.isHungryEnoughToMoveToGraze(true));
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
    void healingOnlyWhenFedWithEnoughCountdown() {
        AnimalHunger h = new AnimalHunger();
        for (int i = 0; i < AnimalHunger.HEALING_PERIOD - 1; i++) {
            assertFalse(h.tickHealing());
        }
        assertTrue(h.tickHealing());
        h.load(1, 24000, 5);
        assertFalse(h.tickHealing());
        assertEquals(AnimalHunger.HEALING_PERIOD, h.healing());
        h.load(0, 17999, 5);
        assertTrue(h.isTooHungryToHeal());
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
    void speedModifiersAreTheBtwValues() {
        assertEquals(0.0, AnimalHunger.speedModifier(0));
        assertEquals(-0.25, AnimalHunger.speedModifier(1));
        assertEquals(-0.5, AnimalHunger.speedModifier(2));
    }
}
