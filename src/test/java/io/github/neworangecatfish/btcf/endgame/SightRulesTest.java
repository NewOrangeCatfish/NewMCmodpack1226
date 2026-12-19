package io.github.neworangecatfish.btcf.endgame;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.endgame.logic.SightRules;
import io.github.neworangecatfish.btcf.endgame.logic.SightRules.Zone;
import org.junit.jupiter.api.Test;

class SightRulesTest {
    @Test
    void spawnableNeedsSpaceFloorNoBlockLightAndLowSkyLight() {
        assertTrue(SightRules.canMobsSpawnHere(true, true, 0, 7));
        assertFalse(SightRules.canMobsSpawnHere(false, true, 0, 0));
        assertFalse(SightRules.canMobsSpawnHere(true, false, 0, 0));
        assertFalse(SightRules.canMobsSpawnHere(true, true, 1, 0), "a torch stops spawns");
        assertFalse(SightRules.canMobsSpawnHere(true, true, 0, 8), "daylight stops spawns");
    }

    @Test
    void spawnZonesAreRingsOfChunksAroundTheSpawnChunk() {
        assertEquals(Zone.SPAWN_POINT, SightRules.spawnZone(10, 10, 10, 10, true));
        assertEquals(Zone.INNER, SightRules.spawnZone(10, 10, 10, 10, false));
        assertEquals(Zone.INNER, SightRules.spawnZone(10 + 16 * 5, 10, 10, 10, true));
        assertEquals(Zone.OUTER, SightRules.spawnZone(10 + 16 * 6, 10, 10, 10, true));
        assertEquals(Zone.OUTER, SightRules.spawnZone(10, 10 - 16 * 9, 10, 10, true));
        assertEquals(Zone.NONE, SightRules.spawnZone(10, 10 + 16 * 10, 10, 10, true));
    }
}
