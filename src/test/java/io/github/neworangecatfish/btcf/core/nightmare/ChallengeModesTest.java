package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.hunger.HungerModel;
import org.junit.jupiter.api.Test;

/** NITE, Cancer Mode and Horde Mode numbers (Nightmare Mode 1.1.6 for NITE and Cancer; Horde from the tooltip). */
class ChallengeModesTest {
    @Test
    void niteFoodAndHealthGrowEveryThreeLevels() {
        assertEquals(18, NiteRules.foodCap(0));
        assertEquals(18, NiteRules.foodCap(2));
        assertEquals(24, NiteRules.foodCap(3));
        assertEquals(60, NiteRules.foodCap(21));
        assertEquals(60, NiteRules.foodCap(300));
        assertEquals(6, NiteRules.maxHealth(0));
        assertEquals(8, NiteRules.maxHealth(3));
        assertEquals(20, NiteRules.maxHealth(21));
        assertEquals(20, NiteRules.maxHealth(300));
        assertEquals(18, NiteRules.foodCap(-5));
    }

    @Test
    void niteExhaustionIsPaidInProportion() {
        assertEquals(0.3F, NiteRules.exhaustionScale(18), 1e-6F);
        assertEquals(1.0F, NiteRules.exhaustionScale(60), 1e-6F);
    }

    @Test
    void niteMobMultiplierGrowsWithTimeAndFasterLater() {
        assertEquals(1.0, NiteRules.mobMultiplier(0, 0), 1e-9);
        // 20000 ticks before hardmode, 14000 after the dragon: 1 percent per interval
        assertEquals(1.01, NiteRules.mobMultiplier(20000, 0), 1e-6);
        assertEquals(1.01, NiteRules.mobMultiplier(14000, 3), 1e-6);
        assertTrue(NiteRules.mobMultiplier(240000, 3) > NiteRules.mobMultiplier(240000, 0));
        assertTrue(NiteRules.mobMultiplier(240000, 1) > NiteRules.mobMultiplier(240000, 0));
    }

    @Test
    void niteOnlyTakesHungerAndPoisonOffFood() {
        assertTrue(NiteRules.isFoodPoison("minecraft:hunger"));
        assertTrue(NiteRules.isFoodPoison("minecraft:poison"));
        assertFalse(NiteRules.isFoodPoison("minecraft:regeneration"));
    }

    @Test
    void hungerModelCapStopsFoodAndStretchesTheBar() {
        HungerModel h = new HungerModel();
        h.setCap(18);
        assertEquals(18, h.food(), "food above the cap is cut off");
        assertEquals(20, h.vanillaFoodLevel(), "a full small pool fills the bar");
        h.setFood(9);
        assertEquals(10, h.vanillaFoodLevel());
        assertTrue(h.needsFood());
        h.eat(30, 1.0F);
        assertEquals(18, h.food(), "eating cannot pass the cap");
        assertFalse(h.needsFood());
        h.setCap(60);
        assertEquals(18, h.food());
        h.setFood(60);
        assertEquals(60, h.food());
        assertEquals(20, h.vanillaFoodLevel());
    }

    @Test
    void hungerModelRegeneratesOnTheSameShareOfASmallPool() {
        HungerModel h = new HungerModel();
        h.setCap(18);
        h.setFood(18);
        HungerModel.Input in = new HungerModel.Input(false, true, 3f, 6f, 0.0, false);
        HungerModel.Result r = h.tick(in);
        assertEquals(1f, r.heal(), "with a multiplier 0 delay a hurt player at full small pool heals at once");
        h.setFood(7); // 24 * 18 / 60 = 7 is not enough
        assertEquals(0f, h.tick(in).heal());
    }

    @Test
    void cancerCraftDamageNeverBreaksTheItem() {
        assertEquals(0, CancerRules.craftDamage(0.0, 250));
        assertEquals(49, CancerRules.craftDamage(0.4, 250)); // |0.4 * 0.5| * 250 - 1 = 49
        assertEquals(249, CancerRules.craftDamage(50.0, 250));
        assertEquals(249, CancerRules.craftDamage(-50.0, 250));
        assertEquals(0, CancerRules.craftDamage(3.0, 1));
    }

    @Test
    void cancerNumbersFollowTheSource() {
        assertEquals(1.5F, CancerRules.breakExplosionPower(0.0F), 1e-6F);
        assertEquals(2.5F, CancerRules.breakExplosionPower(1.0F), 1e-6F);
        assertEquals(1.05F, CancerRules.creeperBlastFactor(0.0F), 1e-6F);
        assertEquals(1.2F, CancerRules.creeperBlastFactor(1.0F), 1e-6F);
        assertTrue(CancerRules.isBehind(-0.5));
        assertFalse(CancerRules.isBehind(-0.1));
        assertEquals(5.0, CancerRules.MELEE_REACH - CancerRules.VANILLA_MELEE_REACH, 1e-9);
        assertEquals(30, CancerRules.SOUND_INTERVAL_START);
    }

    @Test
    void cancerSoundIntervalStaysBetween10And40() {
        assertEquals(30, CancerRules.nextSoundInterval(30, 5, true), "no change unless the 1 in 32 roll hits");
        assertEquals(31, CancerRules.nextSoundInterval(30, 0, true));
        assertEquals(29, CancerRules.nextSoundInterval(30, 0, false));
        assertEquals(40, CancerRules.nextSoundInterval(40, 0, true));
        assertEquals(10, CancerRules.nextSoundInterval(10, 0, false));
    }

    @Test
    void cancerRainbowHueFollowsTheDay() {
        assertEquals(0.0F, CancerRules.rainbowHue(0), 1e-6F);
        assertEquals(0.5F, CancerRules.rainbowHue(12000), 1e-6F);
        assertEquals(0.5F, CancerRules.rainbowHue(36000), 1e-6F);
        assertEquals(100, CancerRules.warpThreshold(0));
        assertEquals(299, CancerRules.warpThreshold(199));
    }

    @Test
    void hordeMobsLookEveryTenTicksAndNeverLoseRange() {
        assertTrue(HordeRules.retargetDue(20, 0));
        assertFalse(HordeRules.retargetDue(21, 0));
        assertTrue(HordeRules.retargetDue(25, 5));
        assertTrue(HordeRules.needsTarget(false, false));
        assertTrue(HordeRules.needsTarget(true, false));
        assertFalse(HordeRules.needsTarget(true, true));
        assertEquals(128.0, HordeRules.followRange(16.0));
        assertEquals(200.0, HordeRules.followRange(200.0));
    }
}
