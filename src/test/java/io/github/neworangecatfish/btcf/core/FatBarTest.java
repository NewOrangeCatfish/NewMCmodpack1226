package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.neworangecatfish.btcf.core.hud.FatBar;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FatBarTest {
    private static int[] columns(float saturation) {
        int steps = FatBar.steps(saturation);
        return IntStream.range(0, FatBar.DRUMSTICKS).map(i -> FatBar.columns(steps, i)).toArray();
    }

    @Test
    void quarterPointsAsBtwCountsThem() {
        assertEquals(0, FatBar.steps(0f));
        assertEquals(0, FatBar.steps(0.125f));
        assertEquals(1, FatBar.steps(0.126f));
        assertEquals(8, FatBar.steps(2f));
        assertEquals(80, FatBar.steps(20f));
    }

    @Test
    void outlineFillsFromTheRightmostDrumstick() {
        assertArrayEquals(new int[10], columns(0f));
        // 6 points: three whole drumsticks, as in the BTW screenshot
        assertArrayEquals(new int[] {9, 9, 9, 0, 0, 0, 0, 0, 0, 0}, columns(6f));
        // one quarter point more starts the fourth with its two rightmost columns
        assertArrayEquals(new int[] {9, 9, 9, 2, 0, 0, 0, 0, 0, 0}, columns(6.25f));
        assertArrayEquals(new int[] {9, 9, 9, 8, 0, 0, 0, 0, 0, 0}, columns(7.75f));
        assertArrayEquals(new int[] {9, 9, 9, 9, 9, 9, 9, 9, 9, 9}, columns(20f));
    }
}
