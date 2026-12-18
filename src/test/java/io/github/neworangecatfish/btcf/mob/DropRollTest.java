package io.github.neworangecatfish.btcf.mob;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DropRollTest {
    @Test
    void countAddsBaseAndDice() {
        // cow beef: 1 + rand(3) + rand(1 + looting)
        int[][] dice = {{3, 0}, {1, 1}};
        assertEquals(1, DropRoll.count(1, dice, 0, b -> 0));
        assertEquals(1 + 2 + 0, DropRoll.count(1, dice, 0, b -> b - 1)); // rand(3)=2, rand(1)=0
        assertEquals(1 + 2 + 3, DropRoll.count(1, dice, 3, b -> b - 1)); // rand(3)=2, rand(4)=3
    }

    @Test
    void dieWithZeroBoundAddsNothing() {
        assertEquals(0, DropRoll.count(0, new int[][] {{0, 1}}, 0, b -> { throw new AssertionError(); }));
    }

    @Test
    void chanceWithLooting() {
        // spider eye: rand(8) - 2 * looting <= 0
        assertTrue(DropRoll.chance(8, 2, 0, b -> 0));
        assertFalse(DropRoll.chance(8, 2, 0, b -> 1));
        assertTrue(DropRoll.chance(8, 2, 1, b -> 2));
        assertFalse(DropRoll.chance(8, 2, 1, b -> 3));
    }
}
