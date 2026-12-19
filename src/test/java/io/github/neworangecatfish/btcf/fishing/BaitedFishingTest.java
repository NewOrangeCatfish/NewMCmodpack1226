package io.github.neworangecatfish.btcf.fishing;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class BaitedFishingTest {
    @Test void dayBaseIs1500() { assertEquals(1500, BaitedFishing.biteDenominator(6000, 3, false)); }
    @Test void dawnAndDuskHalve() {
        assertEquals(750, BaitedFishing.biteDenominator(500, 3, false));
        assertEquals(750, BaitedFishing.biteDenominator(23000, 3, false));
        assertEquals(750, BaitedFishing.biteDenominator(12000, 3, false));
    }
    @Test void rainHalvesByDay() { assertEquals(750, BaitedFishing.biteDenominator(6000, 3, true)); }
    @Test void nightIsSlowExceptFullMoon() {
        assertEquals(6000, BaitedFishing.biteDenominator(18000, 3, false));
        assertEquals(187, BaitedFishing.biteDenominator(18000, 0, false));
        assertEquals(3000, BaitedFishing.biteDenominator(18000, 3, true));
    }
    @Test void timeWraps() { assertEquals(BaitedFishing.biteDenominator(6000, 3, false), BaitedFishing.biteDenominator(30000, 3, false)); }

    @Test void pondNeedsDiamondOfWater() {
        assertTrue(BaitedFishing.pondLargeEnough((x, y, z) -> true));
        assertFalse(BaitedFishing.pondLargeEnough((x, y, z) -> !(x == 2 && y == 0 && z == 0)));
        assertFalse(BaitedFishing.pondLargeEnough((x, y, z) -> y != -2));
        // a corner outside the diamond does not matter
        assertTrue(BaitedFishing.pondLargeEnough((x, y, z) -> !(x == 2 && z == 2)));
    }

    @Test void bootsAreRareAndWorn() {
        var r = RandomSource.create(1);
        int boots = 0;
        for (int i = 0; i < 20000; i++) if (BaitedFishing.bootsInsteadOfFish(r)) boots++;
        assertTrue(boots > 100 && boots < 300, "boots " + boots);
        for (int i = 0; i < 100; i++) {
            int d = BaitedFishing.bootsDamage(r, 65);
            assertTrue(d >= 55 && d <= 64);
        }
    }
}
