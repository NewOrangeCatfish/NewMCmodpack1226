package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * The conditions of Nightmare Mode's "deadly sin" and behaviour achievements (NMAchievements, 1.1.6 by elmi2305, MIT). Heights
 * are the source's 1.6 heights moved onto this world the same way the strata are: 24 is y -40, 48 is y 0 (inferred).
 */
public final class SinRules {
    private SinRules() {}

    /** Greed: deeper than the source's 50 in the first week, or than its 24 in the second. */
    public static final int GREED_EARLY_Y = 8, GREED_MID_Y = -40;
    /** Pride: the source's y 16. */
    public static final int PRIDE_Y = -53;
    public static final int PRIDE_TICKS = 600;
    public static final int SLOTH_TICKS = 48000;
    public static final float GLUTTONY_SATURATION = 20.0F;

    public static boolean greed(long worldAge, double y) {
        if (worldAge < 1000) return false;
        if (worldAge < 24000L * 7 && y < GREED_EARLY_Y) return true;
        return worldAge < 24000L * 14 && y < GREED_MID_Y;
    }

    public static boolean pride(int ticksWithoutArmor, double y) {
        return ticksWithoutArmor > PRIDE_TICKS && y < PRIDE_Y;
    }

    public static boolean wrath(float damage, float targetHealth) {
        return damage >= 40.0F && targetHealth < 30.0F;
    }

    /** Lust: breaking diamond (or steel before the Wither) with something poorer than an iron pickaxe and not a chisel. */
    public static boolean lust(boolean chisel, boolean pickaxe, float pickaxeSpeed) {
        return !chisel && (!pickaxe || pickaxeSpeed < 3.9F);
    }
}
