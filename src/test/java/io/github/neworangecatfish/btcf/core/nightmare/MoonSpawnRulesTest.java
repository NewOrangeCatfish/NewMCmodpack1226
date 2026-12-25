package io.github.neworangecatfish.btcf.core.nightmare;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoonSpawnRulesTest {
    @Test
    void eclipseDarkensTheSkyEnoughForDaytimeSpawns() {
        assertEquals(6, MoonSpawnRules.eclipsedSkyDarken(0));
        assertEquals(11, MoonSpawnRules.eclipsedSkyDarken(11));
        assertTrue(MoonSpawnRules.eclipseLightAllows(15, 0, 0, 1), "noon sky reads 9");
        assertFalse(MoonSpawnRules.eclipseLightAllows(15, 0, 0, 0));
        assertFalse(MoonSpawnRules.eclipseLightAllows(15, 14, 0, 5), "torches still count");
    }

    @Test
    void monstersFarAboveOrBelowAreClearedAway() {
        assertTrue(MoonSpawnRules.despawnCheckDue(299));
        assertFalse(MoonSpawnRules.despawnCheckDue(300));
        assertTrue(MoonSpawnRules.despawns(false, 0, true, 1));
        assertTrue(MoonSpawnRules.despawns(true, 21, false, 0));
        assertFalse(MoonSpawnRules.despawns(true, 21, true, 0));
        assertFalse(MoonSpawnRules.despawns(true, 20, false, 0));
        assertFalse(MoonSpawnRules.despawns(true, 21, false, 1));
    }

    @Test
    void zombiesBreakFasterTheLongerTheyWork() {
        assertEquals(1, MoonSpawnRules.breakStep(false, 0, false, false));
        assertEquals(9, MoonSpawnRules.breakStep(true, 50, false, false));
        assertEquals(5, MoonSpawnRules.breakStep(false, 178, false, false));
        assertEquals(2, MoonSpawnRules.breakStep(false, 0, true, false));
        assertEquals(5, MoonSpawnRules.breakStep(false, 0, true, true));
    }

    @Test
    void reachWitchAndShadowNumbers() {
        assertEquals(10.0, MoonSpawnRules.heldReachSq(true, false, false));
        assertEquals(5.0, MoonSpawnRules.heldReachSq(true, true, false));
        assertEquals(5.0, MoonSpawnRules.heldReachSq(true, false, true));
        assertEquals(0.0, MoonSpawnRules.heldReachSq(false, false, false));
        assertEquals(0.6F, MoonSpawnRules.witchPotionSpeed(16));
        assertEquals(0.75F, MoonSpawnRules.witchPotionSpeed(36));
        assertEquals(0.6F + 10.0F / 30.0F, MoonSpawnRules.witchPotionSpeed(100), 1.0E-6F);
        assertEquals(0.6F + 20.0F / 27.0F, MoonSpawnRules.witchPotionSpeed(400), 1.0E-6F);
        assertEquals(12, MoonSpawnRules.shadowSeekOdds(0));
        assertEquals(2, MoonSpawnRules.shadowSeekOdds(4));
        assertEquals(30, MoonSpawnRules.shadowExploreOdds(0, false));
        assertEquals(6, MoonSpawnRules.shadowExploreOdds(20, false));
        assertEquals(2, MoonSpawnRules.shadowExploreOdds(20, true));
        assertTrue(MobScaling.creeperDropsOn(0.5, 2.0, 0.5));
        assertFalse(MobScaling.creeperDropsOn(0.5, 0.5, 0.5));
        assertEquals(1, WitchNightmareRules.weighted(new int[] {2, 3}, total -> 2));
    }

    @Test
    void blowsComeSoonerWithProgress() {
        assertEquals(13, MoonSpawnRules.meleeCooldown(0, false));
        assertEquals(7, MoonSpawnRules.meleeCooldown(3, false));
        assertEquals(10, MoonSpawnRules.meleeCooldown(0, true));
    }
}
