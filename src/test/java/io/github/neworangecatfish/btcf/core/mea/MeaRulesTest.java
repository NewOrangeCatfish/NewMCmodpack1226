package io.github.neworangecatfish.btcf.core.mea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MeaRulesTest {
    @Test
    void levelFollowsTheMilestones() {
        assertEquals(0, MeaRules.level(false, false, false));
        assertEquals(1, MeaRules.level(true, false, false));
        assertEquals(2, MeaRules.level(true, true, false));
        assertEquals(3, MeaRules.level(true, true, true));
        assertEquals(3, MeaRules.level(false, false, true));
    }

    @Test
    void healthSteps() {
        assertEquals(16, MeaRules.zombieHealth(0));
        assertEquals(20, MeaRules.zombieHealth(1));
        assertEquals(24, MeaRules.zombieHealth(2));
        assertEquals(12, MeaRules.skeletonHealth(0));
        assertEquals(16, MeaRules.skeletonHealth(1));
        assertEquals(20, MeaRules.skeletonHealth(3));
        assertEquals(24, MeaRules.witchHealth(0));
        assertEquals(28, MeaRules.witchHealth(1));
        assertEquals(16, MeaRules.spiderHealth(0));
        assertEquals(20, MeaRules.creeperHealth(1));
        assertEquals(24, MeaRules.blazeHealth(2));
        assertEquals(10, MeaRules.ghastHealth(1));
        assertEquals(16, MeaRules.ghastHealth(2));
        assertEquals(12, MeaRules.silverfishHealth(1));
        assertEquals(4, MeaRules.magmaCubeHealth(2, 0));
        assertEquals(9, MeaRules.magmaCubeHealth(2, 2));
    }

    @Test
    void creeperAndPigmanNumbers() {
        assertEquals(25, MeaRules.creeperFuse(0));
        assertEquals(20, MeaRules.creeperFuse(1));
        assertFalse(MeaRules.creeperCharged(0, 0));
        assertTrue(MeaRules.creeperCharged(1, 0));
        assertEquals(2, MeaRules.shearsOdds(true));
        assertEquals(8, MeaRules.shearsOdds(false));
        assertEquals(6.0F, MeaRules.shearsBlast(true));
        assertEquals(1.5, MeaRules.pigmanAngerRadius(1));
        assertEquals(6.0, MeaRules.pigmanAngerRadius(2));
    }

    @Test
    void toolReachAddsTwoBlocks() {
        // width 0.6 + 0.6 = 1.2; 1.3 blocks away is out of reach bare handed, in reach with a tool
        assertFalse(MeaRules.canReach(1.3 * 1.3, 0.6, 0.6, false));
        assertTrue(MeaRules.canReach(1.3 * 1.3, 0.6, 0.6, true));
        assertFalse(MeaRules.canReach(3.3 * 3.3, 0.6, 0.6, true));
    }

    @Test
    void skeletonAndSpiderRolls() {
        assertEquals(5, MeaRules.bowUsesBound(0));
        assertEquals(15, MeaRules.bowUsesBound(2));
        assertTrue(MeaRules.skeletonMelee(0));
        assertFalse(MeaRules.skeletonMelee(3));
        assertTrue(MeaRules.lowSkeletonIsWither(1, 20, 0));
        assertFalse(MeaRules.lowSkeletonIsWither(0, 20, 0));
        assertFalse(MeaRules.lowSkeletonIsWither(1, 40, 0));
        assertEquals(-1, MeaRules.spiderEffect(0, 0));
        assertEquals(2, MeaRules.spiderEffect(1, 2));
        assertEquals(-1, MeaRules.spiderEffect(1, 3));
        assertEquals(2, MeaRules.ghastExplosionPower(2));
    }

    @Test
    void silverfishSplitsOnASurvivedHit() {
        assertTrue(MeaRules.silverfishSplits(2, 8));
        assertTrue(MeaRules.silverfishSplits(5, 12), "5 is less than the 7 left");
        assertFalse(MeaRules.silverfishSplits(7, 12), "survived, but 7 is more than the 5 left");
        assertFalse(MeaRules.silverfishSplits(6, 12), "6 is not less than the 6 left");
        assertFalse(MeaRules.silverfishSplits(8, 8));
        assertFalse(MeaRules.silverfishSplits(0, 1), "a one health silverfish has nothing left to halve");
        assertEquals(4.0F, MeaRules.silverfishHalfHealth(7));
        assertEquals(3.0F, MeaRules.silverfishHalfHealth(5.5F));
    }

    @Test
    void sightConeAndCloseSense() {
        assertTrue(MeaRules.inSightCone(40, 100, false), "in front");
        assertFalse(MeaRules.inSightCone(120, 100, false), "behind and far");
        assertTrue(MeaRules.inSightCone(180, 9, false), "behind but inside 4 blocks");
        assertFalse(MeaRules.inSightCone(180, 9, true), "a sneaking target is only sensed inside 2 blocks");
        assertTrue(MeaRules.inSightCone(180, 3, true), "sneaking, 1.7 blocks");
        assertEquals(32.0, MeaRules.creeperTargetRange());
    }

    @Test
    void interceptTimeSolvesTheMovingTarget() {
        // still target 16 blocks away, arrow speed 1.6: 10 ticks
        assertEquals(10.0, MeaRules.interceptTime(16, 0, 0, 0, 0, 0, 1.6), 1e-9);
        // target running away at 0.8 along x: 16 / (1.6 - 0.8) = 20
        assertEquals(20.0, MeaRules.interceptTime(16, 0, 0, 0.8, 0, 0, 1.6), 1e-9);
        // target running towards: 16 / (1.6 + 0.8) = 6.67
        assertEquals(16.0 / 2.4, MeaRules.interceptTime(16, 0, 0, -0.8, 0, 0, 1.6), 1e-9);
        // faster than the arrow and running away: no hit
        assertEquals(-1.0, MeaRules.interceptTime(16, 0, 0, 2.0, 0, 0, 1.6), 1e-9);
        assertEquals(6.0F, MeaRules.arrowSpread(1));
    }

    @Test
    void endermanAndWitherCounters() {
        assertEquals(0, MeaRules.endermanCount(25.0, 60));
        assertEquals(2, MeaRules.endermanCount(25.0, 120));
        assertEquals(1, MeaRules.endermanCount(4.0, 100));
        assertEquals(1, MeaRules.endermanCount(100.0, 100));
        assertEquals(0, MeaRules.endermanCount(400.0, 100));
        assertTrue(MeaRules.witherMaySummon(200, 300, true, 0));
        assertFalse(MeaRules.witherMaySummon(100, 300, true, 0));
        assertFalse(MeaRules.witherMaySummon(200, 300, false, 0));
        assertFalse(MeaRules.witherMaySummon(200, 300, true, 50));
        assertEquals(160, MeaRules.witherSummonDelay(0));
    }

    @Test
    void blockBreakingTimes() {
        assertEquals(85, MeaRules.breakTicks(0.5F, true));
        assertEquals(1280, MeaRules.breakTicks(0.5F, false));
        assertTrue(MeaRules.softEnough(1.5F));
        assertFalse(MeaRules.softEnough(1.6F));
        assertFalse(MeaRules.softEnough(-1.0F));
        assertTrue(MeaRules.blazeFireballExplodes(2));
        assertFalse(MeaRules.blazeFireballExplodes(1));
    }

    @Test
    void animalsAndVillagers() {
        assertEquals(4, MeaRules.cowFightAbove(true));
        assertEquals(15, MeaRules.cowFightAbove(false));
        assertFalse(MeaRules.refusesToTrade(-5));
        assertTrue(MeaRules.refusesToTrade(-6));
    }

    @Test
    void keepDistanceNeedsThreatHealthSightAndCloseTarget() {
        assertTrue(MeaRules.shouldKeepDistance(10f, 6, true, 25.0, 6.0, 10));
        assertFalse(MeaRules.shouldKeepDistance(5f, 6, true, 25.0, 6.0, 10));
        assertFalse(MeaRules.shouldKeepDistance(10f, 6, false, 25.0, 6.0, 10));
        assertFalse(MeaRules.shouldKeepDistance(10f, 6, true, 49.0, 6.0, 10));
        assertFalse(MeaRules.shouldKeepDistance(10f, 6, true, 25.0, 6.0, 9));
    }

    @Test
    void witherDashesBelowHalfHealthWithATarget() {
        assertTrue(MeaRules.witherMayDash(150f, 300f, true, 0));
        assertFalse(MeaRules.witherMayDash(151f, 300f, true, 0));
        assertFalse(MeaRules.witherMayDash(100f, 300f, false, 0));
        assertFalse(MeaRules.witherMayDash(100f, 300f, true, 20));
        assertEquals(80, MeaRules.dashDelay(70.0, 0));
        assertEquals(40 + 39, MeaRules.dashDelay(300.0, 39));
    }

    @Test
    void staringConeNarrowsWithDistance() {
        assertTrue(MeaRules.staringAt(1.0, 40.0));
        assertTrue(MeaRules.staringAt(0.99, 2.0));
        assertFalse(MeaRules.staringAt(0.99, 20.0));
        assertFalse(MeaRules.staringAt(1.0, 0.0));
    }

    @Test
    void endCreaturesAddGloomCounter() {
        io.github.neworangecatfish.btcf.core.gloom.GloomModel g = new io.github.neworangecatfish.btcf.core.gloom.GloomModel();
        g.addCounter(3);
        assertEquals(0, g.counter(), "no gloom yet, no extra counter");
        g.tick(true, 0.99);
        g.addCounter(MeaRules.GLOOM_EXTRA_COUNTER);
        assertEquals(3, g.counter());
    }
}
