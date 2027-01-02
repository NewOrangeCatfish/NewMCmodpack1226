package io.github.neworangecatfish.btcf.fishing;

import net.minecraft.util.RandomSource;

/** Pure rules of BTW's baited fishing rod: how likely a bite is and what the pond must look like. */
public final class BaitedFishing {
    private BaitedFishing() {}

    /** Bite chance is 1 in this number per tick (BTW starts at 1500). Moon phase 0 is the full moon. */
    public static int biteDenominator(long timeOfDay, int moonPhase, boolean raining) {
        int denom = 1500;
        long t = ((timeOfDay % 24000L) + 24000L) % 24000L;
        if (t > 14000 && t < 22000) {
            if (moonPhase == 0) denom /= 8; else denom *= 4;
            if (raining) denom /= 2;
        } else {
            if (t < 2000 || t > 22000 || (t > 10000 && t < 14000)) denom /= 2;
            if (raining) denom /= 2;
        }
        return denom;
    }

    /**
     * Nightmare Mode's odds (its EntityFishHookMixin, MIT): on a full moon night the range is cut by 10 (8 with the iron rod, 16
     * on a Blood Moon) where BTW cuts it by 8, and the iron rod loses only half as much on other nights.
     */
    public static int nightmareDenominator(long timeOfDay, int moonPhase, boolean raining, boolean bloodMoon, boolean ironRod) {
        long t = ((timeOfDay % 24000L) + 24000L) % 24000L;
        if (t <= 14000 || t >= 22000) {
            return biteDenominator(timeOfDay, moonPhase, raining);
        }
        int denom = 1500;
        if (moonPhase == 0) denom /= bloodMoon ? 16 : ironRod ? 8 : 10; else denom *= ironRod ? 2 : 4;
        if (raining) denom /= 2;
        return denom;
    }

    public interface Source { boolean isWaterSource(int dx, int dy, int dz); }

    /** Every block within Manhattan distance 2 of the bobber (down to 2 below it) must be a water source. */
    public static boolean pondLargeEnough(Source water) {
        return pondLargeEnough(water, 2);
    }

    /** The iron rod makes do with water 1 block around. */
    public static boolean pondLargeEnough(Source water, int reach) {
        for (int dx = -reach; dx <= reach; dx++)
            for (int dy = -reach; dy <= 0; dy++)
                for (int dz = -reach; dz <= reach; dz++)
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) <= reach && !water.isWaterSource(dx, dy, dz)) return false;
        return true;
    }

    /** One catch in 100 is a pair of old leather boots instead of a fish. */
    public static boolean bootsInsteadOfFish(RandomSource random) {
        return random.nextInt(100) == 0;
    }

    /** Boots come out worn: damage is max minus 1..10. */
    public static int bootsDamage(RandomSource random, int maxDamage) {
        return maxDamage - (1 + random.nextInt(10));
    }
}
