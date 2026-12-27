package io.github.neworangecatfish.oat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.oat.world.SpawnCircle;
import org.junit.jupiter.api.Test;

class SpawnCircleTest {
    @Test
    void circleIsVanillasAtEight() {
        assertTrue(SpawnCircle.covers(8, 127.9, 0, 0, 0));
        assertFalse(SpawnCircle.covers(8, 128, 0, 0, 0));
        assertEquals(128, SpawnCircle.despawnDistance(128, 8));
    }

    @Test
    void sixChunksAreASmallerCircle() {
        assertTrue(SpawnCircle.covers(6, 67, 67, 0, 0));
        assertFalse(SpawnCircle.covers(6, 68, 68, 0, 0));
        assertEquals(96, SpawnCircle.despawnDistance(128, 6));
        assertEquals(64, SpawnCircle.despawnDistance(64, 6));
    }

    @Test
    void sizesOutsideTheRangeAreClamped() {
        assertEquals(4, SpawnCircle.parse("1"));
        assertEquals(8, SpawnCircle.parse(" 12 "));
        assertEquals(7, SpawnCircle.parse("7"));
        assertEquals(SpawnCircle.DEFAULT, SpawnCircle.parse("six"));
    }
}
