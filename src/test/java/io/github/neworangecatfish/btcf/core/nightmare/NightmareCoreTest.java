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

    @Test
    void creeperRules() {
        assertEquals(3.375, MobScaling.creeperBlastRadius(0, false));
        assertEquals(3.6, MobScaling.creeperBlastRadius(1, false));
        assertEquals(4.2, MobScaling.creeperBlastRadius(2, false));
        assertEquals(4.2, MobScaling.creeperBlastRadius(3, false));
        assertEquals(4.45, MobScaling.creeperBlastRadius(3, true), 1e-9);
        assertEquals(36, MobScaling.creeperBreachRangeSq(0, false));
        assertEquals(81, MobScaling.creeperBreachRangeSq(1, false));
        assertEquals(363, MobScaling.creeperBreachRangeSq(2, true));
        assertEquals(0.0, MobScaling.creeperChargeChance(0));
        assertEquals(0.15, MobScaling.creeperChargeChance(1), 1e-9);
        assertEquals(0.21, MobScaling.creeperChargeChance(3), 1e-9);
        assertEquals(3.0, MobScaling.shearedCreeperPower(false, false));
        assertEquals(10.0, MobScaling.shearedCreeperPower(true, true), 1e-9);
        assertEquals(5, MobScaling.bloodMoonXp(3, false));
        assertEquals(20, MobScaling.bloodMoonXp(1, true));
        assertEquals(40, MobScaling.bloodMoonXp(2, true));
    }

    @Test
    void spawnOdds() {
        assertEquals(8, MobScaling.creeperSpeedOdds(0));
        assertEquals(6, MobScaling.creeperSpeedOdds(1));
        assertEquals(2, MobScaling.creeperSpeedOdds(3));
        assertEquals(20, MobScaling.spiderInvisibleOdds(0));
        assertEquals(17, MobScaling.spiderInvisibleOdds(3));
        assertEquals(0, MobScaling.witherSkeletonOdds(1, false));
        assertEquals(10, MobScaling.witherSkeletonOdds(2, false));
        assertEquals(16, MobScaling.witherSkeletonOdds(0, true));
        assertEquals(12, MobScaling.undergroundWitherOdds(0));
        assertEquals(9, MobScaling.undergroundWitherOdds(1));
        assertEquals(3, MobScaling.undergroundWitherOdds(3));
        assertEquals(30.0, MobScaling.UNDERGROUND_WITHER_MAX_Y);
        assertTrue(ToggleRules.mooshroomMilkable(false));
        assertFalse(ToggleRules.mooshroomMilkable(true));
        assertEquals(30.0, MobScaling.MOOSHROOM_HEALTH);
        assertEquals(20.0 - 0 - 2 + 0, SkeletonVariant.convertedHealth(20.0, 0, 0));
        assertEquals(20.0, SkeletonVariant.convertedHealth(20.0, 0, 3)); // capped at the maximum
        assertEquals(10.0, SkeletonVariant.convertedHealth(18.0, 6, 0)); // 18 - 6 - 2
        assertEquals(1, SkeletonVariant.meltedBurnSeconds(0, 1));
        assertEquals(8, SkeletonVariant.meltedBurnSeconds(3, 0));
        assertTrue(MobScaling.bloodMoonNetherSkeletonIsFire(0));
        assertFalse(MobScaling.bloodMoonNetherSkeletonIsFire(3));
    }

    @Test
    void gloomNightsAndPigmen() {
        assertTrue(NightmareRules.isGloomNight(NightmareStage.POST_WITHER, 18000, 0, false));
        assertFalse(NightmareRules.isGloomNight(NightmareStage.POST_WITHER, 6000, 0, false));
        assertFalse(NightmareRules.isGloomNight(NightmareStage.POST_WITHER, 18000, 0, true), "not on a Blood Moon");
        assertFalse(NightmareRules.isGloomNight(NightmareStage.HARDMODE, 18000, 0, false), "a full moon night is not gloomy");
        assertFalse(NightmareRules.isGloomNight(NightmareStage.POST_DRAGON, 18000, 0, false));
        // new moon nights (phase 4): the moon gives no light, from the hardmode on
        assertTrue(NightmareRules.isGloomNight(NightmareStage.HARDMODE, 18000, 4, false));
        assertTrue(NightmareRules.isGloomNight(NightmareStage.POST_DRAGON, 18000, 4, false));
        assertFalse(NightmareRules.isGloomNight(NightmareStage.PRE_HARDMODE, 18000, 4, false), "not before the portal is lit");
        assertFalse(NightmareRules.isGloomNight(NightmareStage.HARDMODE, 6000, 4, false), "not by day");
        assertFalse(NightmareRules.isGloomNight(NightmareStage.HARDMODE, 18000, 4, true), "not on a Blood Moon");
        assertFalse(NightmareRules.isGloomNight(NightmareStage.HARDMODE, 18000, 3, false));
        assertEquals(8.0, NightmareRules.pigmanAggroRange(0, false));
        assertEquals(4.0, NightmareRules.pigmanAggroRange(1, false));
        assertEquals(2.0, NightmareRules.pigmanAggroRange(2, false));
        assertEquals(0.5, NightmareRules.pigmanAggroRange(4, false));
        assertEquals(30.0, NightmareRules.pigmanAggroRange(4, true));
    }

    @Test
    void creeperJumpIsDueOnlyEightTicksBeforeTheBlast() {
        assertTrue(NightmareRules.creeperJumpDue(22, 30, 1), "vanilla fuse 30: hop at 22");
        assertFalse(NightmareRules.creeperJumpDue(21, 30, 1));
        assertFalse(NightmareRules.creeperJumpDue(23, 30, 1));
        assertFalse(NightmareRules.creeperJumpDue(22, 30, -1), "not while the fuse shrinks");
        assertTrue(NightmareRules.creeperJumpDue(12, 20, 1), "M.E.A. fuse 20");
        assertTrue(NightmareRules.creeperJumpDue(1, 5, 1), "a very short fuse still hops once");
        assertEquals(0.54, NightmareRules.CREEPER_JUMP_HORIZONTAL, 1e-9, "three times NM's 0.18");
        assertEquals(0.8, NightmareRules.LUNGE_HORIZONTAL, 1e-9, "four times NM's 0.2");
    }

    @Test
    void spiderWebDelayFollowsNm() {
        assertEquals(10, NightmareRules.spiderWebDelay(0, 0.05));
        assertEquals(16000, NightmareRules.spiderWebDelay(0, 0.5));
        assertEquals(13000, NightmareRules.spiderWebDelay(1, 0.5));
        assertEquals(10000, NightmareRules.spiderWebDelay(2, 0.99));
        assertEquals(7000, NightmareRules.spiderWebDelay(3, 0.99));
        assertEquals(7000, NightmareRules.spiderWebDelay(9, 0.99), "stage is capped at 3");
    }

    @Test
    void lungeWitchAndSunSkeleton() {
        assertTrue(NightmareRules.canLunge(25, true, false, true));
        assertFalse(NightmareRules.canLunge(31, true, false, true), "out of range");
        assertFalse(NightmareRules.canLunge(25, false, false, true), "in the air");
        assertFalse(NightmareRules.canLunge(25, true, true, true), "holding an item");
        assertFalse(NightmareRules.canLunge(25, true, false, false), "no path");
        assertEquals(20, NightmareRules.lungeCooldown(0));
        assertEquals(39, NightmareRules.lungeCooldown(19));
        assertEquals(20.0, MobScaling.witchHealth(0, false));
        assertEquals(32.0, MobScaling.witchHealth(3, false));
        assertEquals(48.0, MobScaling.witchHealth(3, true));
        assertEquals(18.0, MobScaling.sunSkeletonHealth(20, 0, 0));
        assertEquals(12.0, MobScaling.sunSkeletonHealth(20, 0, 6));
        assertEquals(20.0, MobScaling.sunSkeletonHealth(20, 3, 0), "capped at the maximum");
        assertEquals(1.0, MobScaling.sunSkeletonHealth(3, 0, 6), "never below 1");
    }

    @Test
    void endermanLadder() {
        assertEquals(7.0, MobScaling.endermanDamage(0, false));
        assertEquals(13.0, MobScaling.endermanDamage(3, false));
        assertEquals(40, MobScaling.endermanHealth(0));
        assertEquals(100, MobScaling.endermanHealth(3));
        assertEquals(0.35, MobScaling.endermanSpeed(0, false), 1e-9);
        assertEquals(0.42, MobScaling.endermanSpeed(2, true), 1e-9);
    }

    @Test
    void bloodZombieNumbers() {
        assertEquals(18, MobScaling.bloodZombieHealth(0));
        assertEquals(36, MobScaling.bloodZombieHealth(3));
        assertEquals(0.0, NightmareRules.bloodZombieSpawnChance(2, true, 0, 39.0), 1e-9);
        assertEquals(0.0, NightmareRules.bloodZombieSpawnChance(2, false, 0, 60.0), 1e-9);
        assertEquals(0.9, NightmareRules.bloodZombieSpawnChance(2, true, 0, 60.0), 1e-9);
        assertEquals(0.7, NightmareRules.bloodZombieSpawnChance(0, false, 4, 60.0), 1e-9);
        assertEquals(0.7 * 0.15, NightmareRules.bloodZombieSpawnChance(0, false, 4, 45.0), 1e-9);
        assertEquals(0.9 * 0.15, NightmareRules.bloodZombieSpawnChance(2, true, 0, 70.0), 1e-9);
    }

    @Test
    void fireCreeperNumbers() {
        assertEquals(25, NightmareRules.FIRE_CREEPER_FUSE);
        assertEquals(24.0, NightmareRules.fireCreeperFollowRange(0), 1e-9);
        assertEquals(36.0, NightmareRules.fireCreeperFollowRange(1), 1e-9);
        assertEquals(50, NightmareRules.fireballCooldown(0));
        assertEquals(79, NightmareRules.fireballCooldown(29));
    }

    @Test
    void skeletonSpeedAndSpread() {
        assertEquals(0.29, MobScaling.skeletonSpeed(0, false), 1e-9);
        assertEquals(0.305, MobScaling.skeletonSpeed(3, false), 1e-9);
        assertEquals(0.3, MobScaling.skeletonSpeed(2, true), 1e-9);
        assertEquals(8.0F, MobScaling.arrowSpread(0), 1e-6);
        assertEquals(2.0F, MobScaling.arrowSpread(3), 1e-6);
    }

    @Test
    void skeletonVariantChances() {
        assertEquals(0.0, SkeletonVariant.enderChance(1, 1.0), 1e-9);
        assertEquals(0.13, SkeletonVariant.enderChance(2, 1.0), 1e-9);
        assertEquals(0.20, SkeletonVariant.enderChance(3, 1.0), 1e-9);
        assertEquals(0.0, SkeletonVariant.fireChance(0, 1.0, false), 1e-9);
        assertEquals(0.0, SkeletonVariant.fireChance(2, 1.0, true), 1e-9);
        assertEquals(0.09, SkeletonVariant.fireChance(1, 1.0, false), 1e-9);
        assertEquals(0.07, SkeletonVariant.iceChance(0, 1.0), 1e-9);
        assertEquals(0.34, SkeletonVariant.jungleChance(0, 1.0, true), 1e-9);
        assertEquals(0.0, SkeletonVariant.lightningChance(3, 1.0, false, false), 1e-9);
        assertEquals(0.44, SkeletonVariant.lightningChance(3, 1.0, true, true), 1e-9);
        double[] none = {0.99, 0.99, 0.99, 0.99, 0.99, 0.99};
        assertEquals(SkeletonVariant.NONE, SkeletonVariant.pick(3, 1.0, false, false, false, true, true, none));
        double[] fire = {0.99, 0.0, 0.99, 0.99, 0.99, 0.99};
        assertEquals(SkeletonVariant.FIRE, SkeletonVariant.pick(1, 1.0, false, false, false, false, false, fire));
        double[] ender = {0.0, 0.0, 0.0, 0.0, 0.0, 0.0};
        assertEquals(SkeletonVariant.ENDER, SkeletonVariant.pick(2, 1.0, false, false, false, false, false, ender));
        assertEquals(SkeletonVariant.ICE, SkeletonVariant.pick(0, 1.0, false, false, false, false, false, ender));
        assertEquals(42.0, SkeletonVariant.enderHealth(3), 1e-9);
    }

    @Test
    void spiderVenomAndRange() {
        assertEquals(0.4, MobScaling.spiderVenomChance(0), 1e-9);
        assertEquals(1.0, MobScaling.spiderVenomChance(3), 1e-9);
        assertEquals(16.0, MobScaling.spiderFollowRange(0), 1e-9);
        assertEquals(28.0, MobScaling.spiderFollowRange(3), 1e-9);
    }

    @Test
    void creeperVariantNumbers() {
        assertEquals(90, NightmareRules.lightningCreeperFuse(0));
        assertEquals(60, NightmareRules.lightningCreeperFuse(3));
        assertEquals(24.0, NightmareRules.obsidianCreeperHealth(0, false), 1e-9);
        assertEquals(45.0, NightmareRules.obsidianCreeperHealth(2, true), 1e-9);
        assertEquals(12.0, NightmareRules.obsidianCreeperArmor(3), 1e-9);
    }

    @Test
    void stagedXp() {
        assertEquals(5, MobScaling.stagedXp(5, 0));
        assertEquals(10, MobScaling.stagedXp(5, 2));
        assertEquals(13, MobScaling.stagedXp(5, 3));
        assertEquals(13, MobScaling.stagedXp(12, 1));
        assertEquals(40, MobScaling.stagedXp(40, 0));
    }

    @Test
    void shadowZombieNumbers() {
        assertEquals(26.0, MobScaling.shadowZombieHealth(0, false), 1e-9);
        assertEquals(41.0, MobScaling.shadowZombieHealth(3, false), 1e-9);
        assertEquals(52.0, MobScaling.shadowZombieHealth(3, true), 1e-9);
        assertEquals(10.0, MobScaling.shadowZombieDamage(3), 1e-9);
        assertEquals(0.29, MobScaling.shadowZombieSpeed(true), 1e-9);
        assertEquals(1600.0, MobScaling.shadowTeleportRangeSq(true), 1e-9);
        assertEquals(21, MobScaling.shadowTeleportCooldown(false, 0));
        assertEquals(30, MobScaling.shadowTeleportCooldown(true, 19));
    }

    @Test
    void ghastNumbers() {
        assertEquals(20.0, MobScaling.ghastHealth(0), 1e-9);
        assertEquals(44.0, MobScaling.ghastHealth(3), 1e-9);
        assertEquals(1, MobScaling.ghastExplosionPower(false));
        assertEquals(3, MobScaling.ghastExplosionPower(true));
    }

    @Test
    void blackHoleNumbersFollowTheSource() {
        assertEquals(1.0, BlackHoleRules.radius(0), 1e-9);
        assertEquals(2.0, BlackHoleRules.radius(3), 1e-9);
        assertEquals(0.42 * 0.04, BlackHoleRules.pull(5.0, 1.0, true), 1e-9);
        assertEquals(0.42, BlackHoleRules.pull(0.0, 1.0, true), 1e-9);
        assertEquals(1.75, BlackHoleRules.pull(0.0, 2.0, false), 1e-9);
        assertEquals(0.0, BlackHoleRules.spin(1.0, 2.0), 1e-9);
        assertEquals(0.30, BlackHoleRules.spin(0.0, 2.0), 1e-9);
    }

    @Test
    void witherNumbersFollowTheSource() {
        assertEquals(20.0F, WitherRules.capDamage(35.0F, false));
        assertEquals(35.0F, WitherRules.capDamage(35.0F, true));
        assertEquals(400.0F, WitherRules.capDamage(250.0F, false));
        assertEquals(10.0F, WitherRules.capDamage(10.0F, false));
        assertTrue(WitherRules.shouldRevive(10.0F, 14.0F, false));
        assertFalse(WitherRules.shouldRevive(10.0F, 14.0F, true));
        assertFalse(WitherRules.shouldRevive(5.0F, 300.0F, false));
        assertEquals(205, WitherRules.tick(200, 5, false));
        assertEquals(208, WitherRules.tick(200, 5, true));
        assertEquals(1750, WitherRules.tick(1750, 5, true));
        assertEquals(1750, WitherRules.hurt(1700, 40.0F));
        assertEquals(280, WitherRules.hurt(200, 40.0F));
        assertEquals(WitherRules.Minion.WITHER_SKELETON, WitherRules.minion(false, 0.9F, 300.0F, true));
        assertEquals(WitherRules.Minion.FIRE_CREEPER, WitherRules.minion(true, 0.3F, 300.0F, true));
        assertEquals(WitherRules.Minion.BLAZE, WitherRules.minion(true, 0.9F, 50.0F, true));
        assertEquals(WitherRules.Minion.DIRE_WOLF, WitherRules.minion(true, 0.9F, 50.0F, false));
        assertEquals(WitherRules.Minion.DIRE_WOLF, WitherRules.minion(true, 0.9F, 200.0F, true));
        assertTrue(WitherRules.teleportsPlayer(170));
        assertTrue(WitherRules.burnsPlayer(270));
    }

    @Test
    void stoneZombieHealthFollowsTheSource() {
        assertEquals(28.0, MobScaling.stoneZombieHealth(0, false, false));
        assertEquals(46.0, MobScaling.stoneZombieHealth(3, false, false));
        assertEquals(56.0, MobScaling.stoneZombieHealth(3, true, false));
        assertEquals(66.0, MobScaling.stoneZombieHealth(3, false, true));
    }

    @Test
    void crimsonBottleTimeFollowsTheSource() {
        assertEquals(NightmareRules.nextBloodMoonTime(1000L), NightmareRules.crimsonBottleTime(1000L, false));
        assertEquals(48000L, NightmareRules.crimsonBottleTime(30000L, true));
        assertEquals(24000L, NightmareRules.crimsonBottleTime(0L, true));
        assertEquals(2, NightmareRules.BANDAGE_STACK);
    }

    @Test
    void startAndGraceFollowTheSource() {
        assertEquals(18000L, NightmareRules.startTime(false));
        assertEquals(24000L, NightmareRules.startTime(true));
        assertEquals(20100L, NightmareRules.graceEnd(false, false, true));
        assertEquals(22100L, NightmareRules.graceEnd(false, false, false));
        assertEquals(28400L, NightmareRules.graceEnd(true, true, false));
        assertTrue(NightmareRules.isTotalEclipse(6000L));
        assertFalse(NightmareRules.isTotalEclipse(18000L));
    }

    @Test
    void eclipseAndRegenFollowTheSource() {
        assertEquals(4, EclipseRules.zombieArmorBonus(2));
        assertEquals(120, EclipseRules.regenInterval(0));
        assertEquals(90, EclipseRules.regenInterval(3));
        assertTrue(EclipseRules.shouldRegen(100, 141, 2));
        assertFalse(EclipseRules.shouldRegen(100, 140, 2));
        assertFalse(EclipseRules.shouldRegen(101, 500, 2));
        assertEquals(0.38 / 0.28, EclipseRules.CREEPER_SPEED_FACTOR, 1e-9);
    }

    @Test
    void endGloomNeedsNightmareEndAndNoSpectacles() {
        assertEquals(true, NightmareRules.endGloom(true, true, false));
        assertEquals(false, NightmareRules.endGloom(true, true, true));
        assertEquals(false, NightmareRules.endGloom(false, true, false));
        assertEquals(false, NightmareRules.endGloom(true, false, false));
    }

    @Test
    void dragonDeathShadowHealthIsTwentyPlusThreePerRoll() {
        assertEquals(20.0, NightmareRules.dragonDeathShadowHealth(0), 1e-9);
        assertEquals(47.0, NightmareRules.dragonDeathShadowHealth(9), 1e-9);
        assertEquals(47.0, NightmareRules.dragonDeathShadowHealth(40), 1e-9);
        assertEquals(20.0, NightmareRules.dragonDeathShadowHealth(-3), 1e-9);
        assertEquals(200, NightmareRules.DRAGON_DEATH_BOX[0]);
        assertEquals(150, NightmareRules.DRAGON_DEATH_BOX[1]);
    }

    @Test
    void hellIsTheNightOfEveryHundredthDayFromHardmode() {
        long night100 = 99L * 24000L + 14000L; // night of day 100
        assertEquals(100, NightmareRules.dayCount(night100));
        assertEquals(true, NightmareRules.isHell(NightmareStage.HARDMODE, night100));
        assertEquals(false, NightmareRules.isHell(NightmareStage.PRE_HARDMODE, night100));
        assertEquals(false, NightmareRules.isHell(NightmareStage.HARDMODE, 99L * 24000L + 6000L), "daytime is never Hell");
        assertEquals(false, NightmareRules.isHell(NightmareStage.POST_DRAGON, 98L * 24000L + 14000L), "day 99 is not");
        assertEquals(false, NightmareRules.isHell(NightmareStage.HARDMODE, 14000L), "day 1 is not");
        assertEquals(0.22, NightmareRules.hellPiglinSpeed(0), 1e-9);
        assertEquals(0.319, NightmareRules.hellPiglinSpeed(99), 1e-9);
    }

    @Test
    void advancementEventsFireOnFlagFlips() {
        // night ends: morning event; hardmode fires while stage >= 1
        assertEquals(java.util.List.of("nm_morning_second_day"), AdvancementEvents.eventsFor(true, false, false, false, false, false, false, false, 0));
        assertEquals(java.util.List.of("nm_hardmode"), AdvancementEvents.eventsFor(false, false, false, false, false, false, false, false, 1));
        // a Blood Moon ends at stage 2: both Blood Moon events
        assertEquals(java.util.List.of("nm_hardmode", "nm_morning_second_day", "nm_first_bloodmoon", "nm_wither_bloodmoon"),
                AdvancementEvents.eventsFor(true, false, true, false, false, false, false, false, 2));
        assertEquals(java.util.List.of("nm_hardmode", "nm_first_eclipse"), AdvancementEvents.eventsFor(false, false, false, false, true, false, false, false, 3));
        // the end of Hell fires nothing by itself: Day of Reckoning needs a Hell Gem (HellRules.reckoningDue)
        assertEquals(java.util.List.of("nm_hardmode"), AdvancementEvents.eventsFor(false, false, false, false, false, false, true, false, 1));
        assertEquals(java.util.List.of(), AdvancementEvents.eventsFor(false, true, false, true, false, true, false, true, 0));
    }

    @Test
    void skyIsDryEarlyUnlessStormyOrCheats() {
        assertEquals(false, NightmareRules.rainAllowed(false, false, 100000L));
        assertEquals(true, NightmareRules.rainAllowed(true, false, 100000L));
        assertEquals(true, NightmareRules.rainAllowed(false, true, 100000L));
        assertEquals(true, NightmareRules.rainAllowed(false, false, 140000L));
        assertEquals(1.0, NightmareRules.NO_HIT_MAX_HEALTH, 1e-9);
    }

    @Test
    void everySkeletonVariantHasASkin() {
        for (SkeletonVariant v : SkeletonVariant.values()) {
            if (v == SkeletonVariant.NONE) {
                continue;
            }
            java.nio.file.Path skin = java.nio.file.Path.of("src/main/resources/assets/btcf/textures/entity/skeleton_variant/"
                    + v.name().toLowerCase(java.util.Locale.ROOT) + ".png");
            assertTrue(java.nio.file.Files.isRegularFile(skin), "skin file for " + v + " at " + skin);
        }
    }
}
