package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SquidWitchRulesTest {
    @Test
    void squidHealthFollowsTheStage() {
        assertEquals(18.0, SquidNightmareRules.health(0, 1, 1));
        assertEquals(24.0, SquidNightmareRules.health(1, 1, 1));
        assertEquals(36.0, SquidNightmareRules.health(2, 1, 1));
        assertEquals(48.0, SquidNightmareRules.health(3, 1, 1));
        assertEquals(96.0, SquidNightmareRules.health(3, 2, 1));
    }

    @Test
    void squidSeesFurtherInTheLightAndDuringAnEclipse() {
        assertEquals(5.0, SquidNightmareRules.aggroRange(false, 30, 3, false, 16));
        assertEquals(10.0, SquidNightmareRules.aggroRange(false, 45, 3, false, 16));
        assertEquals(16.0, SquidNightmareRules.aggroRange(false, 62, 0, false, 16));
        assertEquals(20.0, SquidNightmareRules.aggroRange(false, 62, 1, false, 16));
        assertEquals(30.0, SquidNightmareRules.aggroRange(false, 62, 1, true, 16));
        assertEquals(16.0, SquidNightmareRules.aggroRange(true, 30, 1, false, 16));
    }

    @Test
    void tentacleIsLongerAndStartsFromEightBlocks() {
        assertEquals(7.0, SquidNightmareRules.tentacleLength(false, 1));
        assertEquals(24.0, SquidNightmareRules.tentacleLength(true, 2));
        assertEquals(64.0, SquidNightmareRules.tentacleStartRangeSq(false, 1));
        assertEquals(144.0, SquidNightmareRules.tentacleStartRangeSq(true, 1));
        assertEquals(256.0, SquidNightmareRules.tentacleStartRangeSq(false, 2));
    }

    @Test
    void tentacleCooldownAndHeadBite() {
        assertEquals(100, SquidNightmareRules.tentacleCooldown(0));
        assertEquals(70, SquidNightmareRules.tentacleCooldown(3));
        assertEquals(2, SquidNightmareRules.cooldownDrain(1, 1));
        assertEquals(4, SquidNightmareRules.cooldownDrain(2, 1));
        assertEquals(6, SquidNightmareRules.cooldownDrain(3, 2));
        assertEquals(11, SquidNightmareRules.headBitePeriod(1));
        assertEquals(5, SquidNightmareRules.headBitePeriod(2));
        assertEquals(15, SquidNightmareRules.headBiteDelay(1));
        assertEquals(0, SquidNightmareRules.headEffectTicks(0, 1));
        assertEquals(120, SquidNightmareRules.headEffectTicks(1, 1));
        assertFalse(SquidNightmareRules.headEffectIsWither(1));
        assertTrue(SquidNightmareRules.headEffectIsWither(2));
        assertEquals(2 + 2 + 2, SquidNightmareRules.parryDamage(2, 1));
        assertTrue(SquidNightmareRules.flies(false, 2));
        assertFalse(SquidNightmareRules.flies(false, 1));
        assertTrue(SquidNightmareRules.alwaysHostile(1));
        assertFalse(SquidNightmareRules.alwaysHostile(0));
    }

    @Test
    void witchSummonsFasterWhenEclipsed() {
        assertEquals(600, WitchNightmareRules.summonThreshold(false));
        assertEquals(300, WitchNightmareRules.summonThreshold(true));
        assertEquals(3, WitchNightmareRules.countdownBound(0));
        assertEquals(6, WitchNightmareRules.countdownBound(3));
        assertEquals(140, WitchNightmareRules.countdownReset(14));
    }

    @Test
    void witchMinionKinds() {
        assertEquals(WitchNightmareRules.Minion.SILVERFISH, WitchNightmareRules.plainMinion(false, 0, 0));
        assertEquals(3, WitchNightmareRules.plainCount(WitchNightmareRules.Minion.SILVERFISH));
        assertEquals(WitchNightmareRules.Minion.JUNGLE_SPIDER, WitchNightmareRules.plainMinion(true, 0, 5));
        assertEquals(WitchNightmareRules.Minion.SPIDER_AND_CREEPER, WitchNightmareRules.plainMinion(true, 1, 0));
        assertEquals(WitchNightmareRules.Minion.SPIDER, WitchNightmareRules.plainMinion(true, 1, 7));
        assertEquals(1, WitchNightmareRules.plainCount(WitchNightmareRules.Minion.SPIDER));
        assertEquals(WitchNightmareRules.Minion.WITHER_SKELETON, WitchNightmareRules.eclipseMinion(0));
        assertEquals(WitchNightmareRules.Minion.BLAZE, WitchNightmareRules.eclipseMinion(3));
        assertEquals(8, WitchNightmareRules.slimeSize(3));
    }

    @Test
    void witchDrops() {
        assertEquals(3, WitchNightmareRules.expBottleRolls(1));
        assertEquals(5, WitchNightmareRules.expBottleBound(1));
        assertEquals(2, WitchNightmareRules.expBottleBound(9));
        assertEquals(2, WitchNightmareRules.wartBound(true));
        assertEquals(6, WitchNightmareRules.wartBound(false));
        assertEquals(6, WitchNightmareRules.bloodOrbs(0, 0, 0));
        assertEquals(16, WitchNightmareRules.bloodOrbs(8, 2, 2));
        assertTrue(WitchNightmareRules.hopsWhenHit(0, true));
        assertFalse(WitchNightmareRules.hopsWhenHit(0, false));
    }
}
