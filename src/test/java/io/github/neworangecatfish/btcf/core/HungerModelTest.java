package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.hunger.HungerModel;
import org.junit.jupiter.api.Test;

class HungerModelTest {
    private static HungerModel.Input in(float health, boolean peaceful) {
        return new HungerModel.Input(peaceful, true, health, 20f, 1.0, false);
    }

    @Test
    void startsFull() {
        HungerModel h = new HungerModel();
        assertEquals(60, h.food());
        assertEquals(20, h.vanillaFoodLevel());
        assertFalse(h.needsFood());
    }

    @Test
    void vanillaLevelRoundsUp() {
        HungerModel h = new HungerModel();
        h.setFood(1);
        assertEquals(1, h.vanillaFoodLevel());
        h.setFood(3);
        assertEquals(1, h.vanillaFoodLevel());
        h.setFood(4);
        assertEquals(2, h.vanillaFoodLevel());
        h.setFood(0);
        assertEquals(0, h.vanillaFoodLevel());
    }

    @Test
    void exhaustionCapsAtForty() {
        HungerModel h = new HungerModel();
        h.addExhaustion(100f);
        assertEquals(40f, h.exhaustion());
    }

    @Test
    void oneFoodPointPer133Exhaustion() {
        HungerModel h = new HungerModel();
        h.setFood(30);
        h.setExhaustion(1.34f);
        h.tick(in(20f, false));
        assertEquals(29, h.food());
        assertEquals(0.01f, h.exhaustion(), 1e-4);
        // not enough for another point
        h.tick(in(20f, false));
        assertEquals(29, h.food());
    }

    @Test
    void peacefulResetsExhaustionAndKeepsFood() {
        HungerModel h = new HungerModel();
        h.setFood(30);
        h.setExhaustion(10f);
        h.tick(in(20f, true));
        assertEquals(30, h.food());
        assertEquals(0f, h.exhaustion());
    }

    @Test
    void fatBurnsBeforeHunger() {
        HungerModel h = new HungerModel();
        h.setFood(12);          // 2 * ((12 + 5) / 6) = 4
        h.setSaturation(5f);    // 5 > 4: burn fat
        assertTrue(h.burnsFatFirst());
        h.setExhaustion(0.6f);
        h.tick(in(20f, false));
        assertEquals(12, h.food());
        assertEquals(4.875f, h.saturation(), 1e-5);
        assertEquals(0.1f, h.exhaustion(), 1e-5);
    }

    @Test
    void lowSaturationDoesNotProtectFood() {
        HungerModel h = new HungerModel();
        h.setFood(30);          // threshold 2 * (35/6) = 10
        h.setSaturation(3f);
        assertFalse(h.burnsFatFirst());
        h.setExhaustion(1.4f);
        h.tick(in(20f, false));
        assertEquals(29, h.food());
        assertEquals(3f, h.saturation());
    }

    @Test
    void eatingBelowTheCapAddsFoodButNoSaturation() {
        HungerModel h = new HungerModel();
        h.setFood(30);
        h.eat(15, 1.2f);        // everything fits: no excess, no saturation
        assertEquals(45, h.food());
        assertEquals(0f, h.saturation(), 1e-5);
    }

    @Test
    void excessFoodBecomesSaturation() {
        HungerModel h = new HungerModel();
        h.setFood(57);
        h.eat(15, 3f);          // 3 fit, excess 12 -> saturation 12 * 3 / 3 = 12
        assertEquals(60, h.food());
        assertEquals(12f, h.saturation(), 1e-5);
        h.eat(6, 0.5f);         // full: all 6 are excess -> + 6 * 0.5 / 3 = 1
        assertEquals(13f, h.saturation(), 1e-5);
    }

    @Test
    void zeroSaturationItemsNeverMakeFat() {
        HungerModel h = new HungerModel();
        h.eat(30, 0f);
        assertEquals(60, h.food());
        assertEquals(0f, h.saturation(), 1e-5);
    }

    @Test
    void saturationCapsAtTwenty() {
        HungerModel h = new HungerModel();
        h.setFood(60);
        h.setSaturation(19f);
        h.eat(60, 3f);
        assertEquals(20f, h.saturation());
    }

    @Test
    void regenNeedsFoodAboveTwentyFour() {
        HungerModel h = new HungerModel();
        h.setFood(24);
        for (int i = 0; i < 1000; i++) {
            assertEquals(0f, h.tick(in(10f, false)).heal());
        }
    }

    @Test
    void regenHealsHalfHeartEvery400Ticks() {
        HungerModel h = new HungerModel();
        h.setFood(60);
        float healed = 0;
        int firstHealTick = -1;
        for (int i = 1; i <= 800; i++) {
            float x = h.tick(in(10f, false)).heal();
            if (x > 0 && firstHealTick < 0) firstHealTick = i;
            healed += x;
        }
        assertEquals(400, firstHealTick);
        assertEquals(2f, healed);
    }

    @Test
    void regenDelayScalesWithDifficulty() {
        HungerModel h = new HungerModel();
        h.setFood(60);
        HungerModel.Input relaxed = new HungerModel.Input(false, true, 10f, 20f, 0.6, false);
        int first = -1;
        for (int i = 1; i <= 400 && first < 0; i++) {
            if (h.tick(relaxed).heal() > 0) first = i;
        }
        assertEquals(240, first);
    }

    @Test
    void noRegenWhenGameruleOffOrFullHealth() {
        HungerModel h = new HungerModel();
        for (int i = 0; i < 500; i++) {
            assertEquals(0f, h.tick(new HungerModel.Input(false, false, 10f, 20f, 1.0, false)).heal());
            assertEquals(0f, h.tick(in(20f, false)).heal());
        }
    }

    @Test
    void starvationEvery80TicksAtZeroFood() {
        HungerModel h = new HungerModel();
        h.setFood(0);
        h.setSaturation(0f);
        float dmg = 0;
        int first = -1;
        for (int i = 1; i <= 160; i++) {
            float d = h.tick(in(20f, false)).starveDamage();
            if (d > 0 && first < 0) first = i;
            dmg += d;
        }
        assertEquals(80, first);
        assertEquals(2f, dmg);
    }

    @Test
    void noStarvationWhileSaturationAboveThreshold() {
        HungerModel h = new HungerModel();
        h.setFood(0);
        h.setSaturation(0.5f);
        for (int i = 0; i < 400; i++) {
            assertEquals(0f, h.tick(in(20f, false)).starveDamage());
        }
    }

    @Test
    void noStarvationOnPeaceful() {
        HungerModel h = new HungerModel();
        h.setFood(0);
        for (int i = 0; i < 400; i++) {
            assertEquals(0f, h.tick(in(20f, true)).starveDamage());
        }
    }

    @Test
    void timeExhaustionEvery600Ticks() {
        HungerModel h = new HungerModel();
        HungerModel.Input t = new HungerModel.Input(false, false, 20f, 20f, 1.0, true);
        for (int i = 0; i < 599; i++) h.tick(t);
        assertEquals(0f, h.exhaustion());
        h.tick(t);
        assertEquals(0.5f, h.exhaustion(), 1e-6);
    }

    @Test
    void aBurstOfExhaustionIsSpentAtOnce() {
        HungerModel h = new HungerModel();
        h.setFood(30);
        h.setExhaustion(4.0f);  // three food points of 1.33
        h.tick(in(20f, false));
        assertEquals(27, h.food());
        assertEquals(0.01f, h.exhaustion(), 1e-4);
    }

    @Test
    void starvingPlayersRunUpNoExhaustionDebt() {
        HungerModel h = new HungerModel();
        h.setFood(0);
        h.addExhaustion(10f);
        h.tick(in(20f, false));
        assertEquals(0f, h.exhaustion());
    }
}
