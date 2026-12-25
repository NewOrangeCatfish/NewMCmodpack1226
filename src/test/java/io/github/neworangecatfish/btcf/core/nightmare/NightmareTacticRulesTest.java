package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NightmareTacticRulesTest {
    @Test
    void ghastFireRateByPlaceAndStage() {
        assertEquals(40, MobScaling.ghastFireThreshold(true, false, false, 0, false));
        assertEquals(20, MobScaling.ghastFireThreshold(true, false, true, 3, false));
        assertEquals(20, MobScaling.ghastFireThreshold(false, false, false, 3, false));
        assertEquals(24, MobScaling.ghastFireThreshold(false, true, false, 0, false));
        assertEquals(24, MobScaling.ghastFireThreshold(false, true, false, 1, false));
        assertEquals(18, MobScaling.ghastFireThreshold(false, true, false, 0, true));
        assertEquals(16, MobScaling.ghastFireThreshold(false, true, false, 1, true));
        assertEquals(15, MobScaling.ghastFireThreshold(false, true, false, 2, false));
        assertEquals(13, MobScaling.ghastFireThreshold(false, true, false, 3, false));
    }

    @Test
    void eclipsedPiglinsNoticeFromFarther() {
        assertEquals(8.0, NightmareRules.pigmanAggroRange(0, false, false));
        assertEquals(11.0, NightmareRules.pigmanAggroRange(0, false, true));
        assertEquals(5.5, NightmareRules.pigmanAggroRange(1, false, true));
        assertEquals(30.0, NightmareRules.pigmanAggroRange(4, true, true));
    }

    @Test
    void volleyNeedsTheFirstFlipForTheSecond() {
        assertEquals(0, SkeletonTacticRules.extraArrows(false, true));
        assertEquals(1, SkeletonTacticRules.extraArrows(true, false));
        assertEquals(2, SkeletonTacticRules.extraArrows(true, true));
    }

    @Test
    void skeletonFireRateAndRangeByStage() {
        assertEquals(60, SkeletonTacticRules.shotCycle(0, 4));
        assertEquals(50, SkeletonTacticRules.shotCycle(1, 4));
        assertEquals(49, SkeletonTacticRules.shotCycle(2, 4));
        assertEquals(40, SkeletonTacticRules.shotCycle(3, 0));
        assertEquals(18.0F, SkeletonTacticRules.shotRange(0));
        assertEquals(27.0F, SkeletonTacticRules.shotRange(3));
    }

    @Test
    void theBloodMoonWaitsForEveryOnlinePlayer() {
        Map<String, Long> drinkers = new HashMap<>();
        Set<String> online = Set.of("a", "b");
        assertFalse(NightmareRules.everyoneDrank(drinkers, online, "a", 0));
        assertFalse(NightmareRules.everyoneDrank(drinkers, online, "b", NightmareRules.BOTTLE_WINDOW_TICKS + 1), "a drank too long ago");
        assertTrue(NightmareRules.everyoneDrank(drinkers, online, "a", NightmareRules.BOTTLE_WINDOW_TICKS + 2));
        assertTrue(drinkers.isEmpty());
        assertTrue(NightmareRules.everyoneDrank(drinkers, Set.of("a"), "a", 1000));
    }
}
