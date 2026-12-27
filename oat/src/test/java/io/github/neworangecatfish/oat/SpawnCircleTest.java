package io.github.neworangecatfish.oat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.oat.world.SpawnCircle;
import org.junit.jupiter.api.Test;

class SpawnCircleTest {
    private static int cap(int limit, int chunks, int distance) {
        return SpawnCircle.cap(limit, chunks, distance, false, 70);
    }

    @Test
    void circleIsVanillasAtEight() {
        assertTrue(SpawnCircle.covers(8, 127.9, 0, 0, 0));
        assertFalse(SpawnCircle.covers(8, 128, 0, 0, 0));
        assertEquals(70, cap(70, 8, 128));
        assertEquals(128, SpawnCircle.despawnDistance(128, 8));
    }

    @Test
    void sixChunksGetTheShareOfTheLimit() {
        assertTrue(SpawnCircle.covers(6, 67, 67, 0, 0));
        assertFalse(SpawnCircle.covers(6, 68, 68, 0, 0));
        assertEquals(63, cap(90, 6, 128));
        assertEquals(70, cap(100, 6, 128));
        assertEquals(91, cap(130, 6, 128));
        assertEquals(85, cap(100, 7, 128));
        assertEquals(40, cap(100, 4, 128));
        assertEquals(42, SpawnCircle.cap(100, 6, 128, false, 42));
        assertEquals(1, cap(1, 6, 128));
        assertEquals(96, SpawnCircle.despawnDistance(128, 6));
        assertEquals(64, SpawnCircle.despawnDistance(64, 6));
    }

    @Test
    void agonyModeKeepsTheWholeLimit() {
        assertEquals(130, SpawnCircle.cap(130, 6, 128, true, 70));
        assertEquals(100, SpawnCircle.cap(100, 4, 128, true, 70));
    }

    @Test
    void mobsThatVanishAtSixtyFourKeepTheirLimit() {
        assertEquals(20, cap(20, 6, 64));
        assertEquals(20, cap(20, 4, 64));
    }

    @Test
    void sizesOutsideTheRangeAreClamped() {
        assertEquals(4, SpawnCircle.parse("1"));
        assertEquals(8, SpawnCircle.parse(" 12 "));
        assertEquals(7, SpawnCircle.parse("7"));
        assertEquals(SpawnCircle.DEFAULT, SpawnCircle.parse("six"));
    }
}
