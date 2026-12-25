package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HellRulesTest {
    @Test
    void oneSpawnInFourStaysNatural() {
        assertEquals(HellRules.Replacement.NONE, HellRules.replacement(0, 0, 0));
        assertEquals(HellRules.Replacement.PIGLIN, HellRules.replacement(1, 5, 5));
    }

    @Test
    void magmaCubeRollsBeforeTheGhast() {
        assertEquals(HellRules.Replacement.MAGMA_CUBE, HellRules.replacement(1, 0, 0));
        assertEquals(HellRules.Replacement.GHAST, HellRules.replacement(3, 1, 0));
    }

    @Test
    void replacementOddsAddUp() {
        int none = 0, piglin = 0, magma = 0, ghast = 0;
        for (int a = 0; a < 4; a++) {
            for (int b = 0; b < 64; b++) {
                for (int c = 0; c < 256; c++) {
                    switch (HellRules.replacement(a, b, c)) {
                        case NONE -> none++;
                        case PIGLIN -> piglin++;
                        case MAGMA_CUBE -> magma++;
                        case GHAST -> ghast++;
                    }
                }
            }
        }
        int total = 4 * 64 * 256;
        assertEquals(total / 4, none);
        assertEquals(3 * 256, magma);          // 3 draws of 4, 1 of 64
        assertEquals(3 * 63, ghast);           // 3 draws of 4, 63 of 64, 1 of 256
        assertEquals(total - none - magma - ghast, piglin);
    }

    @Test
    void gemDropsOnceInFifty() {
        int hits = 0;
        for (int i = 0; i < HellRules.GEM_ODDS; i++) {
            if (HellRules.gemDrops(i)) {
                hits++;
            }
        }
        assertEquals(1, hits);
    }

    @Test
    void reckoningNeedsTheGemAndHundredDays() {
        assertTrue(HellRules.reckoningDue(true, 2_400_001L));
        assertFalse(HellRules.reckoningDue(true, 2_400_000L));
        assertFalse(HellRules.reckoningDue(false, 5_000_000L));
    }

    @Test
    void hellSkeletonIsWitherOneInThree() {
        assertTrue(HellRules.skeletonIsWither(0));
        assertFalse(HellRules.skeletonIsWither(1));
        assertFalse(HellRules.skeletonIsWither(2));
    }
}
