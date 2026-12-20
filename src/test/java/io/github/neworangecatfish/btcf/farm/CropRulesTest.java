package io.github.neworangecatfish.btcf.farm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CropRulesTest {
    @Test
    void flagResetsOnlyAtNight() {
        assertFalse(CropRules.isFlagResetTime(6000));
        assertFalse(CropRules.isFlagResetTime(14000));
        assertTrue(CropRules.isFlagResetTime(14001));
        assertTrue(CropRules.isFlagResetTime(21999));
        assertFalse(CropRules.isFlagResetTime(22000));
        assertTrue(CropRules.isFlagResetTime(24000L * 5 + 18000), "later days repeat");
    }

    @Test
    void fertilizerDoublesTheChance() {
        assertEquals(0.4F, CropRules.growthChance(false), 1e-6);
        assertEquals(0.8F, CropRules.growthChance(true), 1e-6);
        assertEquals(0.4F, CropRules.HEMP_TOP_CHANCE, 1e-6); // BTW 0.1, x4 on purpose
    }

    @Test
    void fertilizedCropsGrowEverySecondStepPerDay() {
        assertTrue(CropRules.setsGrownFlag(false, 3, false), "plain soil: one step a day");
        assertFalse(CropRules.setsGrownFlag(true, 1, false), "odd stage on fertilized soil can grow again today");
        assertTrue(CropRules.setsGrownFlag(true, 2, false));
        assertTrue(CropRules.setsGrownFlag(true, 1, true), "wheat top is the other way round");
        assertFalse(CropRules.setsGrownFlag(true, 2, true));
    }

    @Test
    void hempTopNeedsFullRoots() {
        assertFalse(CropRules.hempRootsFullyGrown(6));
        assertTrue(CropRules.hempRootsFullyGrown(7));
    }
}
