package io.github.neworangecatfish.btcf.core.nightmare;

import io.github.neworangecatfish.btcf.endgame.logic.InfernalRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NightmareFishingRulesTest {

    @Test
    void tableSizesFollowTheSource() {
        int[] sizes = {64, 87, 55, 75};
        for (int p = 0; p < 4; p++) {
            assertEquals(sizes[p], NightmareFishingRules.table(p).stream().mapToInt(NightmareFishingRules.Entry::count).sum(), "stage " + p);
        }
    }

    @Test
    void catchesAreFoundByTheirSlot() {
        assertEquals("minecraft:sugar_cane", NightmareFishingRules.catchAt(0, 0));
        assertEquals("minecraft:bone", NightmareFishingRules.catchAt(0, 16));
        assertNull(NightmareFishingRules.catchAt(0, 26), "calamari is not ported: a fish");
        assertEquals("btcf:mysterious_gland", NightmareFishingRules.catchAt(0, 63));
        assertNull(NightmareFishingRules.catchAt(0, 64), "past the table: a fish");
        assertEquals("btcf:nm_elemental_rod", NightmareFishingRules.catchAt(3, 74));
    }

    @Test
    void rangeShrinksWithTheStageAndAFullMoon() {
        assertEquals(4000, NightmareFishingRules.range(0, 1));
        assertEquals(2000, NightmareFishingRules.range(0, 0));
        assertEquals(1480, NightmareFishingRules.range(3, 4));
    }

    @Test
    void rarityNamesAndNumbers() {
        assertEquals(1.25, NightmareFishingRules.rarityPercent("minecraft:bone", 0, 1), 1e-9);
        assertEquals("Common", NightmareFishingRules.rarityName(1.25));
        assertEquals("Mythical", NightmareFishingRules.rarityName(NightmareFishingRules.rarityPercent("minecraft:golden_carrot", 0, 1)));
        assertEquals("0.125", NightmareFishingRules.format(NightmareFishingRules.rarityPercent("minecraft:golden_carrot", 0, 1)));
    }

    @Test
    void infernalEnchantingIsCheaper() {
        assertArrayEquals(new int[] {6, 8, 10, 15, 20}, InfernalRules.nightmareCosts(5, 0, 30, false));
        assertArrayEquals(new int[] {30, 40, 0, 0, 0}, InfernalRules.nightmareCosts(2, 1, 30, false));
        assertArrayEquals(new int[] {20, 30, 0, 0, 0}, InfernalRules.nightmareCosts(2, 1, 30, true));
        assertArrayEquals(new int[] {6, 8, 10, 0, 0}, InfernalRules.nightmareCosts(5, 0, 10, false));
    }
}
