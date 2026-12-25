package io.github.neworangecatfish.btcf.endgame;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules.RespawnResult;
import io.github.neworangecatfish.btcf.endgame.logic.InfernalRules;
import org.junit.jupiter.api.Test;

class EndgameRulesTest {
    @Test
    void pyramidLevelIsTheHighestConsecutiveValidLevel() {
        assertEquals(0, BeaconRules.pyramidLevel(n -> false));
        assertEquals(4, BeaconRules.pyramidLevel(n -> true));
        assertEquals(2, BeaconRules.pyramidLevel(n -> n <= 2));
        assertEquals(1, BeaconRules.pyramidLevel(n -> n == 1 || n == 3 || n == 4), "a gap at level 2 stops the count");
        assertEquals(0, BeaconRules.pyramidLevel(n -> n >= 2));
    }

    @Test
    void layerIsASquareOfSideTwoNPlusOne() {
        assertTrue(BeaconRules.insideLayer(2, 2, -2));
        assertFalse(BeaconRules.insideLayer(2, 3, 0));
    }

    @Test
    void effectRangeIsASquareByLevel() {
        assertTrue(BeaconRules.inRange(1, 20, -20));
        assertFalse(BeaconRules.inRange(1, 21, 0));
        assertTrue(BeaconRules.inRange(4, 160, 160));
        assertFalse(BeaconRules.inRange(4, 0, 161));
        assertFalse(BeaconRules.inRange(0, 0, 0));
    }

    @Test
    void respawnRangeByLevel() {
        assertEquals(RespawnResult.MISSING, BeaconRules.checkRespawn(0, true, 0, 0));
        assertEquals(RespawnResult.VALID, BeaconRules.checkRespawn(1, true, 160, -160));
        assertEquals(RespawnResult.OUT_OF_RANGE, BeaconRules.checkRespawn(1, true, 161, 0));
        assertEquals(RespawnResult.VALID, BeaconRules.checkRespawn(2, true, 2000, 2000));
        assertEquals(RespawnResult.OUT_OF_RANGE, BeaconRules.checkRespawn(2, true, 0, -2001));
        assertEquals(RespawnResult.VALID, BeaconRules.checkRespawn(3, true, 1_000_000, 1_000_000));
        assertEquals(RespawnResult.WRONG_DIMENSION, BeaconRules.checkRespawn(3, false, 0, 0));
        assertEquals(RespawnResult.WRONG_DIMENSION, BeaconRules.checkRespawn(1, false, 0, 0));
        assertEquals(RespawnResult.VALID, BeaconRules.checkRespawn(4, false, 9_999_999, 0));
    }

    @Test
    void magneticFieldDoublesForIronAndSteelAndCaps() {
        assertEquals(2, BeaconRules.magneticFieldLevel(1, true));
        assertEquals(8, BeaconRules.magneticFieldLevel(4, true));
        assertEquals(4, BeaconRules.magneticFieldLevel(4, false));
        assertEquals(-1.0, BeaconRules.magneticStrength(1, 101.0), "beyond range 10 blocks");
        assertEquals(1.0, BeaconRules.magneticStrength(1, 1.0));
        assertEquals(8.0 / 4.0, BeaconRules.magneticStrength(2, 4.0));
        assertTrue(BeaconRules.magneticStrength(8, 1e12) > 0, "level 8 has no range limit");
    }

    @Test
    void tablesHaveFiveEntries() {
        assertEquals(5, BeaconRules.RANGE_PER_LEVEL.length);
        assertEquals(5, BeaconRules.ENDER_SPAWN_CHANCE.length);
        assertEquals(64, BeaconRules.ENDER_SPAWN_CHANCE[4]);
        assertEquals(160, BeaconRules.RANGE_PER_LEVEL[4]);
    }

    @Test
    void infernalCostLadders() {
        assertArrayEquals(new int[]{0, 0, 0, 0, 0}, InfernalRules.costs(0, 0, 30));
        assertArrayEquals(new int[]{30, 0, 0, 0, 0}, InfernalRules.costs(1, 0, 30));
        assertArrayEquals(new int[]{15, 30, 0, 0, 0}, InfernalRules.costs(2, 0, 30));
        assertArrayEquals(new int[]{8, 15, 23, 30, 0}, InfernalRules.costs(4, 0, 30));
        assertArrayEquals(new int[]{6, 12, 18, 24, 30}, InfernalRules.costs(5, 0, 30));
    }

    @Test
    void infernalCostsRiseWithExistingEnchantsAndAreCappedByItem() {
        assertArrayEquals(new int[]{36, 42, 48, 54, 60}, InfernalRules.costs(5, 1, 30));
        assertArrayEquals(new int[]{96, 102, 108, 114, 120}, InfernalRules.costs(5, 3, 30));
        // a stone tool (max cost 10) only offers the rungs up to 10
        assertArrayEquals(new int[]{6, 0, 0, 0, 0}, InfernalRules.costs(5, 0, 10));
        assertArrayEquals(new int[]{0, 0, 0, 0, 0}, InfernalRules.costs(5, 0, 0));
    }

    @Test
    void infernalAffordAndMaxSpend() {
        assertTrue(InfernalRules.canAfford(18, 18, 18));
        assertFalse(InfernalRules.canAfford(18, 17, 30), "not enough player levels");
        assertFalse(InfernalRules.canAfford(18, 30, 17), "not enough bookshelves");
        assertFalse(InfernalRules.canAfford(0, 30, 30));
        assertTrue(InfernalRules.hasRoom(3, 4));
        assertFalse(InfernalRules.hasRoom(4, 4));
        assertTrue(InfernalRules.isMaxSpend(120, 4, 30));
        assertFalse(InfernalRules.isMaxSpend(90, 4, 30));
    }
}
