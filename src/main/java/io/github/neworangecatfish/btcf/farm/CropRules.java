package io.github.neworangecatfish.btcf.farm;

/**
 * BTW crop growth rules as pure functions (no Minecraft types), so they can be unit tested.
 * Source: BTW CE DailyGrowthCropsBlock, CropsBlock, HempCropBlockRoots (read from the decompiled source, rules only).
 * (read) numbers; the 1.20 day clock starts at 0 = morning like BTW's, so the night window is used as is (inferred).
 */
public final class CropRules {
    /** Chance per random tick that a daily growth crop grows, when it may grow today. */
    public static final float DAILY_GROWTH_CHANCE = 0.4F;
    /** Light level needed to grow. */
    public static final int LIGHT_FOR_GROWTH = 9;
    /** Hemp top: a quarter of the daily chance per random tick, not limited to once a day. */
    public static final float HEMP_TOP_CHANCE = DAILY_GROWTH_CHANCE / 4.0F;

    private CropRules() {}

    /** The growth flag resets while it is night (day time 14000 to 22000, exclusive). */
    public static boolean isFlagResetTime(long dayTime) {
        long t = dayTime % 24000L;
        return t > 14000L && t < 22000L;
    }

    /** Fertilized soil doubles the chance. */
    public static float growthChance(boolean fertilized) {
        return fertilized ? DAILY_GROWTH_CHANCE * 2.0F : DAILY_GROWTH_CHANCE;
    }

    /**
     * Whether the crop is marked as "grown today" after growing to {@code ageAfter}. On fertilized soil it grows every
     * second step in the same day (even stages for most crops, odd stages for the wheat top block).
     */
    public static boolean setsGrownFlag(boolean fertilized, int ageAfter, boolean wheatTop) {
        if (!fertilized) return true;
        return wheatTop ? ageAfter % 2 == 1 : ageAfter % 2 == 0;
    }

    /** Whether the hemp base can grow its top: needs fully grown roots. */
    public static boolean hempRootsFullyGrown(int age) {
        return age >= 7;
    }
}
