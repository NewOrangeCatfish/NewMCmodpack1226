package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NightmareCoreTest {
    @Test
    void stageFollowsFurthestMilestone() {
        assertEquals(NightmareStage.PRE_HARDMODE, NightmareStage.of(false, false, false));
        assertEquals(NightmareStage.HARDMODE, NightmareStage.of(true, false, false));
        assertEquals(NightmareStage.POST_WITHER, NightmareStage.of(true, true, false));
        assertEquals(NightmareStage.POST_WITHER, NightmareStage.of(false, true, false));
        assertEquals(NightmareStage.POST_DRAGON, NightmareStage.of(false, false, true));
    }

    @Test
    void mobCapPerStage() {
        assertEquals(100, NightmareRules.mobCap(NightmareStage.PRE_HARDMODE));
        assertEquals(110, NightmareRules.mobCap(NightmareStage.HARDMODE));
        assertEquals(120, NightmareRules.mobCap(NightmareStage.POST_WITHER));
        assertEquals(130, NightmareRules.mobCap(NightmareStage.POST_DRAGON));
    }

    @Test
    void nightWindowAndStart() {
        assertTrue(NightmareRules.isNight(NightmareRules.START_TIME));
        assertFalse(NightmareRules.isNight(6000));
        assertTrue(NightmareRules.isNight(24000 + 13000));
        assertFalse(NightmareRules.isNight(23460));
        assertTrue(NightmareRules.isNight(23459));
    }

    @Test
    void dayCount() {
        assertEquals(1, NightmareRules.dayCount(1));
        assertEquals(1, NightmareRules.dayCount(24000));
        assertEquals(2, NightmareRules.dayCount(24001));
        assertEquals(2, NightmareRules.dayCount(23459));
        assertEquals(1, NightmareRules.dayCount(23458));
    }

    @Test
    void bloodMoonNeedsHardmodeFullMoonAndTheRightDay() {
        long day9Night = 8 * 24000L + 18000L; // dayCount 9
        assertEquals(9, NightmareRules.dayCount(day9Night));
        assertTrue(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, day9Night, 0, false));
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.PRE_HARDMODE, true, day9Night, 0, false));
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, false, day9Night, 0, false));
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, day9Night, 3, false));
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, day9Night - 24000L, 0, false));
        assertTrue(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, day9Night + 16 * 24000L, 0, false));
        assertTrue(NightmareRules.isBloodMoon(NightmareStage.HARDMODE, true, 18000, 5, true), "bloodmare: every night");
        assertFalse(NightmareRules.isBloodMoon(NightmareStage.PRE_HARDMODE, true, 18000, 5, true));
    }

    @Test
    void nextBloodMoonIsOnDay9Mod16() {
        long next = NightmareRules.nextBloodMoonTime(0);
        assertEquals(18000L + 8 * 24000L, next);
        assertEquals(9, NightmareRules.dayCount(next));
        assertEquals(18000L + 24 * 24000L, NightmareRules.nextBloodMoonTime(next + 1000));
    }

    @Test
    void eclipseOnlyAfterTheDragonOnEvenDaytime() {
        assertFalse(NightmareRules.isEclipse(NightmareStage.POST_WITHER, 30000));
        assertTrue(NightmareRules.isEclipse(NightmareStage.POST_DRAGON, 24000 + 6000), "day 2 noon");
        assertFalse(NightmareRules.isEclipse(NightmareStage.POST_DRAGON, 6000), "day 1 noon is odd");
        assertFalse(NightmareRules.isEclipse(NightmareStage.POST_DRAGON, 24000 + 18000), "night");
    }

    @Test
    void mobHealthLaddersMatchTheOriginalComments() {
        double[] zombie = {20, 26, 32, 38};
        double[] zombieBm = {24, 32, 40, 48};
        double[] skeleton = {16, 23, 30, 37};
        double[] wither = {24, 28, 32, 36};
        double[] spider = {16, 20, 27, 34};
        double[] creeper = {20, 26, 32, 38};
        for (int p = 0; p < 4; p++) {
            assertEquals(zombie[p], MobScaling.zombieHealth(p, false));
            assertEquals(zombieBm[p], MobScaling.zombieHealth(p, true));
            assertEquals(skeleton[p], MobScaling.skeletonHealth(p, false));
            assertEquals(wither[p], MobScaling.witherSkeletonHealth(p));
            assertEquals(creeper[p], MobScaling.creeperHealth(p, false));
            if (p > 0) {
                assertEquals(spider[p], MobScaling.spiderHealth(p, false));
            }
        }
        assertEquals(16.0, MobScaling.spiderHealth(0, false));
        assertEquals(30, MobScaling.jungleSpiderHealth(3, false));
        assertEquals(20, MobScaling.skeletonFollowRange(0, false));
        assertEquals(24, MobScaling.skeletonFollowRange(3, true));
        assertEquals(23, MobScaling.skeletonFollowRange(2, false));
        assertEquals(24, MobScaling.skeletonFollowRange(3, false));
        assertEquals(0.3, MobScaling.zombieKnockbackResistance(3, false), 1e-9);
        assertEquals(1.0, MobScaling.zombieKnockbackResistance(5, true), 1e-9);
        assertEquals(4.0, MobScaling.zombieDamage(1));
        assertEquals(10.0, MobScaling.spiderDamage(3, false));
    }
}
