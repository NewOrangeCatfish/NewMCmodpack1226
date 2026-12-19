package io.github.neworangecatfish.btcf.mob;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HeadDropTest {
    @Test
    void rollUnderFiveDrops() {
        assertTrue(HeadDrop.roll(b -> 4, 0, false));
        assertFalse(HeadDrop.roll(b -> 5, 0, false));
        assertEquals(200, capturedBound());
    }

    @Test
    void battleaxeShiftsTheRollByTwoBits() {
        assertTrue(HeadDrop.roll(b -> 19, 0, true));   // 19 >> 2 = 4
        assertFalse(HeadDrop.roll(b -> 19, 0, false));
    }

    @Test
    void lootingSubtractsItsLevel() {
        assertTrue(HeadDrop.roll(b -> 7, 3, false));   // 7 - 3 = 4
        assertFalse(HeadDrop.roll(b -> 7, 2, false));
    }

    @Test
    void headTableCoversTheFiveMobs() {
        assertEquals(5, HeadDrop.HEADS.size());
        assertEquals("minecraft:zombie_head", HeadDrop.HEADS.get("minecraft:zombie_villager"));
        assertNull(HeadDrop.HEADS.get("minecraft:zombified_piglin"));
    }

    private static int capturedBound() {
        int[] seen = new int[1];
        HeadDrop.roll(b -> { seen[0] = b; return 0; }, 0, false);
        return seen[0];
    }
}
