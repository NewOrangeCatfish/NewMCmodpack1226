package io.github.neworangecatfish.btcf.core.nightmare.bloodwither;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BloodWitherRulesTest {
    @Test
    void numbersMatchTheSource() {
        assertEquals(500.0, BloodWitherRules.MAX_HEALTH);
        assertEquals(12.0, BloodWitherRules.ARMOR);
        assertEquals(34678, BloodWitherRules.XP_REWARD);
        assertEquals(700, BloodWitherRules.BASE_ATTACK_INTERVAL);
        assertEquals(15.0F, BloodWitherRules.SKULL_DAMAGE);
        assertEquals(50.0F, BloodWitherRules.LASER_SKULL_DAMAGE);
    }

    @Test
    void attackDetailsFollowTheTable() {
        assertEquals(new BloodWitherRules.AttackDetails(8, false, 400), BloodWitherRules.details(0, 2, 0));
        assertEquals(new BloodWitherRules.AttackDetails(14, false, 340), BloodWitherRules.details(1, 1, 0));
        assertEquals(new BloodWitherRules.AttackDetails(17, false, 600), BloodWitherRules.details(2, 2, 0));
        assertEquals(new BloodWitherRules.AttackDetails(300, false, 850), BloodWitherRules.details(3, 2, 0));
        assertEquals(new BloodWitherRules.AttackDetails(-1, true, 1000), BloodWitherRules.details(4, 0, 0));
        for (int i = 5; i <= 7; i++) {
            assertEquals(new BloodWitherRules.AttackDetails(-1, true, -1), BloodWitherRules.details(i, 0, 0));
        }
        assertEquals(new BloodWitherRules.AttackDetails(2, false, 700), BloodWitherRules.details(8, 0, 0));
        assertEquals(new BloodWitherRules.AttackDetails(80, false, 600), BloodWitherRules.details(9, 1, 600));
    }

    @Test
    void damageIsCappedAndQuirkyLikeTheSource() {
        assertEquals(15.0F, BloodWitherRules.damage(100.0F, false), 1e-4); // far over the cap
        assertEquals(30.0F, BloodWitherRules.damage(100.0F, true), 1e-4);
        assertEquals(10.0F, BloodWitherRules.damage(10.0F, false), 1e-4); // under the cap: back to the same hit
        assertEquals(22.0F, BloodWitherRules.damage(22.0F, false), 1e-4); // 22 / 1.5 = 14.7 < 15
        assertEquals(15.0F, BloodWitherRules.damage(25.0F, false), 1e-4); // 25 / 1.5 = 16.7 > 15: a bigger hit does less
        assertEquals(30.0F, BloodWitherRules.damage(40.0F, true), 1e-4);
    }

    @Test
    void phasesAdvanceTwiceThenStop() {
        assertTrue(BloodWitherRules.advancesPhase(0, 10.0F, 15.0F));
        assertTrue(BloodWitherRules.advancesPhase(1, 16.0F, 15.0F));
        assertFalse(BloodWitherRules.advancesPhase(0, 17.0F, 15.0F));
        assertFalse(BloodWitherRules.advancesPhase(2, 1.0F, 15.0F));
        assertEquals(600, BloodWitherRules.intervalAfterPhase(700, 1));
        assertEquals(450, BloodWitherRules.intervalAfterPhase(600, 2));
        assertEquals(799, BloodWitherRules.attackCounterAfterPhase(600));
        assertTrue(BloodWitherRules.attackDue(799, 600));
        assertFalse(BloodWitherRules.attackDue(798, 600));
    }

    @Test
    void attackPickNeverRepeatsAndStaysInRange() {
        int[] draws = {3, 3, 3, 5};
        int[] at = {0};
        int pick = BloodWitherRules.pickAttack(3, n -> {
            assertEquals(9, n);
            return draws[at[0]++];
        });
        assertEquals(5, pick);
        assertTrue(BloodWitherRules.announcesAttack(699, 700));
        assertFalse(BloodWitherRules.announcesAttack(700, 700));
    }

    @Test
    void hordeTableCoversAll69RollsInTheSourceCounts() {
        int[] counts = new int[BloodWitherRules.Horde.values().length];
        for (int r = 0; r < 69; r++) {
            counts[BloodWitherRules.horde(r).ordinal()]++;
        }
        assertEquals(10, counts[BloodWitherRules.Horde.ZOMBIE.ordinal()]);
        assertEquals(8, counts[BloodWitherRules.Horde.SKELETON.ordinal()]);
        assertEquals(7, counts[BloodWitherRules.Horde.CREEPER.ordinal()]);
        assertEquals(6, counts[BloodWitherRules.Horde.SPIDER.ordinal()]);
        assertEquals(2, counts[BloodWitherRules.Horde.ENDERMAN.ordinal()]);
        assertEquals(1, counts[BloodWitherRules.Horde.WITCH.ordinal()]);
        assertEquals(2, counts[BloodWitherRules.Horde.BLAZE.ordinal()]);
        assertEquals(4, counts[BloodWitherRules.Horde.SLIME.ordinal()]);
        assertEquals(4, counts[BloodWitherRules.Horde.MAGMA_CUBE.ordinal()]);
        assertEquals(6, counts[BloodWitherRules.Horde.SHADOW_ZOMBIE.ordinal()]);
        assertEquals(7, counts[BloodWitherRules.Horde.FIRE_CREEPER.ordinal()]);
        assertEquals(5, counts[BloodWitherRules.Horde.SILVERFISH.ordinal()]);
        assertEquals(2, counts[BloodWitherRules.Horde.PIGLIN.ordinal()]);
        assertEquals(1, counts[BloodWitherRules.Horde.MINION.ordinal()]);
        assertEquals(4, counts[BloodWitherRules.Horde.BLOOD_ZOMBIE.ordinal()]);
        assertEquals(6, BloodWitherRules.hordeSize(0));
        assertEquals(12, BloodWitherRules.hordeSize(2));
    }

    @Test
    void scatterPoolsGrowWithWeight() {
        assertEquals(6, BloodWitherRules.pool(10).size());
        assertEquals(5, BloodWitherRules.pool(25).size());
        assertEquals(BloodWitherRules.Pooled.WITCH, BloodWitherRules.pool(50).get(0));
        assertEquals(11, BloodWitherRules.clampWeight(0));
        assertEquals(100, BloodWitherRules.clampWeight(500));
        assertEquals(3, BloodWitherRules.scatterBound(60));
    }

    @Test
    void lightningCyclesStrikeOnThreeAndCrossOnZero() {
        assertEquals(BloodWitherRules.LightningStep.TELEGRAPH, BloodWitherRules.lightningStep(1));
        assertEquals(BloodWitherRules.LightningStep.TELEGRAPH, BloodWitherRules.lightningStep(2));
        assertEquals(BloodWitherRules.LightningStep.STRIKE, BloodWitherRules.lightningStep(3));
        assertEquals(BloodWitherRules.LightningStep.CROSS, BloodWitherRules.lightningStep(4));
        assertEquals(-3, BloodWitherRules.lightningOffset(true, 0));
        assertEquals(27, BloodWitherRules.lightningOffset(false, 24));
    }

    @Test
    void stormAndTntAndLaserNumbers() {
        assertEquals(30, BloodWitherRules.stormMax(0));
        assertEquals(46, BloodWitherRules.stormMax(2));
        assertTrue(BloodWitherRules.stormSpawns(29, 0, 51));
        assertFalse(BloodWitherRules.stormSpawns(30, 0, 51));
        assertFalse(BloodWitherRules.stormSpawns(0, 0, 50));
        assertTrue(BloodWitherRules.stormClears(50));
        assertEquals(20, BloodWitherRules.tntFuseTicks(8));
        assertEquals(30, BloodWitherRules.tntFuse(8, 1.5));
        assertEquals(4, BloodWitherRules.golemCount(0));
        assertEquals(8, BloodWitherRules.golemCount(2));
        assertEquals(7, BloodWitherRules.laserStep(10, 1, -1));
        assertEquals(50, BloodWitherRules.laserTurnOdds(2));
        assertEquals(150, BloodWitherRules.laserTurnOdds(0));
        assertEquals(5, BloodWitherRules.anvilColumnsX(1));
    }

    @Test
    void reviveMessagesPunishPotionsInPhaseOneAndApplesInPhaseTwo() {
        assertEquals(BloodWitherRules.Revive.POTION_WARNING, BloodWitherRules.reviveEvent(1, 500, true, false));
        assertEquals(BloodWitherRules.Revive.LEARN_FIGHT, BloodWitherRules.reviveEvent(1, 420, true, false));
        assertEquals(BloodWitherRules.Revive.POTION_WIPE, BloodWitherRules.reviveEvent(1, 400, true, false));
        assertEquals(BloodWitherRules.Revive.NONE, BloodWitherRules.reviveEvent(1, 400, false, true));
        assertEquals(BloodWitherRules.Revive.GAPPLE_EJECT, BloodWitherRules.reviveEvent(2, 400, false, true));
        assertEquals(BloodWitherRules.Revive.NONE, BloodWitherRules.reviveEvent(2, 400, true, false));
    }

    @Test
    void arenaSpiralVisitsEveryCellOnceFromTheMiddle() {
        int[] order = BloodWitherRules.arenaOrder(60);
        assertEquals(3600, order.length);
        Set<Integer> seen = new HashSet<>();
        for (int c : order) {
            assertTrue(c >= 0 && c < 3600);
            seen.add(c);
        }
        assertEquals(3600, seen.size());
        assertEquals(30 + 30 * 60, order[0]);
        assertEquals(31 + 30 * 60, order[1]);
        // the floor is laid 20 cells a tick over the intro ticks 230 down to 51: 180 ticks, 3600 cells
        int total = 0;
        for (int left = 230; left >= 51; left--) {
            assertTrue(BloodWitherRules.laysFloor(left));
            int[] s = BloodWitherRules.floorSlice(left, 3600);
            total += s[1] - s[0];
        }
        assertEquals(3600, total);
        assertFalse(BloodWitherRules.laysFloor(50));
        assertFalse(BloodWitherRules.laysFloor(231));
    }

    @Test
    void nextEclipseIsAnEvenDayMorningInTheFuture() {
        for (long t = 0; t < 24000L * 9; t += 777) {
            long next = BloodWitherRules.nextEclipseTime(t);
            assertTrue(next > t, "after now at " + t);
            assertEquals(1000, next % 24000);
            assertEquals(0, io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.dayCount(next) % 2, "even day at " + t);
        }
    }
}
