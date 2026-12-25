package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.neworangecatfish.btcf.core.hud.HungerBar;
import io.github.neworangecatfish.btcf.core.hunger.HungerModel;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class HungerBarTest {
    private static int[] fat(float saturation) {
        int steps = HungerBar.fatSteps(saturation);
        return IntStream.range(0, HungerBar.DRUMSTICKS).map(i -> HungerBar.fatColumns(steps, i)).toArray();
    }

    private static int[] food(int points) {
        return IntStream.range(0, HungerBar.DRUMSTICKS).map(i -> HungerBar.foodColumns(points, i)).toArray();
    }

    @Test
    void quarterPointsOfFatAsBtwCountsThem() {
        assertEquals(0, HungerBar.fatSteps(0f));
        assertEquals(0, HungerBar.fatSteps(0.125f));
        assertEquals(1, HungerBar.fatSteps(0.126f));
        assertEquals(8, HungerBar.fatSteps(2f));
        assertEquals(80, HungerBar.fatSteps(20f));
    }

    @Test
    void outlineFillsFromTheRightmostDrumstick() {
        assertArrayEquals(new int[10], fat(0f));
        // 6 points: three whole drumsticks, as in the BTW screenshot
        assertArrayEquals(new int[] {9, 9, 9, 0, 0, 0, 0, 0, 0, 0}, fat(6f));
        // one quarter point more starts the fourth with its two rightmost columns
        assertArrayEquals(new int[] {9, 9, 9, 2, 0, 0, 0, 0, 0, 0}, fat(6.25f));
        assertArrayEquals(new int[] {9, 9, 9, 8, 0, 0, 0, 0, 0, 0}, fat(7.75f));
        assertArrayEquals(new int[] {9, 9, 9, 9, 9, 9, 9, 9, 9, 9}, fat(20f));
    }

    @Test
    void eachFoodPointShows() {
        assertArrayEquals(new int[10], food(0));
        assertArrayEquals(new int[] {3, 0, 0, 0, 0, 0, 0, 0, 0, 0}, food(1));
        assertArrayEquals(new int[] {7, 0, 0, 0, 0, 0, 0, 0, 0, 0}, food(5));
        assertArrayEquals(new int[] {9, 0, 0, 0, 0, 0, 0, 0, 0, 0}, food(6));
        assertArrayEquals(new int[] {9, 9, 9, 9, 9, 9, 9, 9, 9, 7}, food(59));
        assertArrayEquals(new int[] {9, 9, 9, 9, 9, 9, 9, 9, 9, 9}, food(60));
    }

    @Test
    void aSmallerPoolStillFillsTheWholeBar() {
        HungerModel m = new HungerModel();
        assertEquals(60, m.barPoints());
        m.setCap(30);
        assertEquals(60, m.barPoints());
        m.setFood(1);
        assertEquals(2, m.barPoints());
    }
}
