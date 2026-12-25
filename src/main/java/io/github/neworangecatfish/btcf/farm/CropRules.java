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
    public static final float HEMP_TOP_CHANCE = DAILY_GROWTH_CHANCE;
    /**
     * Grind cut (owner 2026-12-20): hemp roots, hemp tops and saplings grow about four times as fast as in BTW. Hemp top is
     * 4 x BTW's chance (0.1 to 0.4). Roots and saplings are not held to one stage a day: after a stage the "grown today" flag
     * is set only one time in 16, so they take every growth roll the day gives them (about 4 stages a day at the default
     * random tick speed, simulated 4.2 against 1 in BTW). Food crops (wheat, carrot, potato) grow about twice as fast (owner
     * 2026-12-20): see {@link #FOOD_FLAG_ROLLS}.
     */
    public static final int FAST_FLAG_ODDS = 16;
    /**
     * Food crops: after a stage the grown-today flag is set only on 2 rolls out of 5 (40 percent), so a crop takes about
     * 2.1 stages a day instead of BTW's 1 (simulated: 16000 day ticks, 3 random ticks per 4096, growth chance 0.4).
     */
    public static final int FOOD_FLAG_ROLLS = 5;
    public static final int FOOD_FLAG_HITS = 2;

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

    /** The flag rule for the fast growers (hemp roots, saplings): {@link #setsGrownFlag} and a 1 in {@link #FAST_FLAG_ODDS} roll ({@code roll} is 0 to FAST_FLAG_ODDS - 1). */
    public static boolean setsGrownFlagFast(boolean fertilized, int ageAfter, int roll) {
        return roll == 0 && setsGrownFlag(fertilized, ageAfter, false);
    }

    /** The flag rule for wheat, carrots and potatoes: {@link #setsGrownFlag} and a {@link #FOOD_FLAG_HITS} in {@link #FOOD_FLAG_ROLLS} roll ({@code roll} is 0 to FOOD_FLAG_ROLLS - 1). */
    public static boolean setsGrownFlagFood(boolean fertilized, int ageAfter, boolean wheatTop, int roll) {
        return roll < FOOD_FLAG_HITS && setsGrownFlag(fertilized, ageAfter, wheatTop);
    }

    /** Whether the hemp base can grow its top: needs fully grown roots. */
    public static boolean hempRootsFullyGrown(int age) {
        return age >= 7;
    }
}
