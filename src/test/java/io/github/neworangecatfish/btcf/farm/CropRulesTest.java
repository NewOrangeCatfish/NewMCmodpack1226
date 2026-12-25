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
    void foodCropsSetTheFlagTwoRollsInFive() {
        int hits = 0;
        for (int roll = 0; roll < CropRules.FOOD_FLAG_ROLLS; roll++) {
            if (CropRules.setsGrownFlagFood(false, 3, false, roll)) hits++;
        }
        assertEquals(2, hits);
        assertFalse(CropRules.setsGrownFlagFood(true, 1, false, 0), "odd stage on fertilized soil still never stops growth");
        assertTrue(CropRules.setsGrownFlagFood(true, 2, false, 1));
    }

    /** Model of a day: 16000 day ticks, 3 random ticks per 4096 per tick, growth chance 0.4 until the flag is set (inferred). */
    @Test
    void foodCropsGrowAboutTwiceAsFastAsBtw() {
        java.util.Random r = new java.util.Random(1218);
        int days = 20000;
        long stages = 0;
        for (int d = 0; d < days; d++) {
            boolean flag = false;
            for (int t = 0; t < 16000 && !flag; t++) {
                if (r.nextInt(4096) >= 3) continue;
                if (r.nextFloat() > CropRules.growthChance(false)) continue;
                stages++;
                flag = CropRules.setsGrownFlagFood(false, 1, false, r.nextInt(CropRules.FOOD_FLAG_ROLLS));
            }
        }
        double perDay = stages / (double) days;
        assertTrue(perDay > 1.8 && perDay < 2.4, "stages a day " + perDay);
    }

    @Test
    void hempTopNeedsFullRoots() {
        assertFalse(CropRules.hempRootsFullyGrown(6));
        assertTrue(CropRules.hempRootsFullyGrown(7));
    }
}
