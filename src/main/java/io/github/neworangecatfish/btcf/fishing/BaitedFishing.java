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

    public interface Source { boolean isWaterSource(int dx, int dy, int dz); }

    /** Every block within Manhattan distance 2 of the bobber (down to 2 below it) must be a water source. */
    public static boolean pondLargeEnough(Source water) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -2; dy <= 0; dy++)
                for (int dz = -2; dz <= 2; dz++)
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) <= 2 && !water.isWaterSource(dx, dy, dz)) return false;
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
