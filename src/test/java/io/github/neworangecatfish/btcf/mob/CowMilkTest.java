package io.github.neworangecatfish.btcf.mob;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CowMilkTest {
    @Test
    void newCowStartsWithARandomCountOrMilkAtOnce() {
        assertArrayEquals(new int[] {1234, 0}, CowMilk.spawnState(b -> 1234));
        assertArrayEquals(new int[] {23999, 0}, CowMilk.spawnState(b -> 23999));
        assertArrayEquals(new int[] {0, 1}, CowMilk.spawnState(b -> 24000));
        assertArrayEquals(new int[] {0, 1}, CowMilk.spawnState(b -> 30000));
    }

    @Test
    void spawnRollBoundIs30001() {
        int[] seen = {0};
        CowMilk.spawnState(b -> {
            seen[0] = b;
            return 0;
        });
        assertEquals(30001, seen[0]);
    }

    @Test
    void drainOneNeverChangesTheLevel() {
        AnimalHunger h = new AnimalHunger();
        h.load(0, 1, AnimalHunger.HEALING_PERIOD);
        h.drainOne();
        assertEquals(1, h.countdown());
        assertEquals(0, h.level());
        h.load(0, 100, AnimalHunger.HEALING_PERIOD);
        h.drainOne();
        assertEquals(99, h.countdown());
    }

    @Test
    void batSecondWing() {
        assertTrue(BatRules.secondWing(b -> 0, 0));
        assertFalse(BatRules.secondWing(b -> 3, 2));
        assertTrue(BatRules.secondWing(b -> 3, 3));
    }
}
