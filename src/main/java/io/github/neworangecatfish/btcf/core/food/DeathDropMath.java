package io.github.neworangecatfish.btcf.core.food;

/** The decisions behind BTW's player death drops (mystery meat and the head). Pure Java; numbers come from {@link FoodTable.Death}. */
public final class DeathDropMath {
    private DeathDropMath() {
    }

    public enum Meat { RAW, ROTTEN_FLESH, COOKED, BURNED }

    /**
     * @param roll    a uniform integer in [0, headRoll)
     * @param looting looting level subtracted from the roll
     * @param forced  killer is a player with the battleaxe, or the damage source is the chopping block
     */
    public static boolean headDrops(FoodTable.Death d, int roll, int looting, boolean forced) {
        int chance = forced ? 0 : roll - looting;
        return chance < d.headBelow();
    }

    /** Meat drops unless the last hardcore spawn assignment lies inside the window. Time 0 or a time in the future counts as outside. */
    public static boolean meatWindowOpen(FoodTable.Death d, long lastAssignTime, long now) {
        return lastAssignTime == 0L || lastAssignTime > now || now - lastAssignTime >= d.meatWindowTicks();
    }

    /** A bound respawn beacon wins, then fire, else raw. */
    public static Meat meatKind(boolean beaconBound, boolean onFire, boolean cookedWhenBurning) {
        if (beaconBound) {
            return Meat.ROTTEN_FLESH;
        }
        if (onFire) {
            return cookedWhenBurning ? Meat.COOKED : Meat.BURNED;
        }
        return Meat.RAW;
    }

    /** Base count plus the fat ladder level divided by the divisor (integer division). */
    public static int meatCount(FoodTable.Death d, int fatLevel) {
        return d.meatBase() + fatLevel / d.meatFatDivisor();
    }
}
