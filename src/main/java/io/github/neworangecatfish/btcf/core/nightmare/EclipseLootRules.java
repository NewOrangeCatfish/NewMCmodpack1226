package io.github.neworangecatfish.btcf.core.nightmare;

import java.util.function.IntUnaryOperator;

/**
 * How much of its eclipse material an eclipsed mob drops (Nightmare Mode 1.1.6 by elmi2305, MIT, the {@code manageEclipseShardDrops}
 * methods of its mob mixins; new code). Pure Java; {@code rng.applyAsInt(n)} returns 0 to n-1.
 */
public final class EclipseLootRules {
    private EclipseLootRules() {}

    /**
     * Rolls 0 to {@code bound - 1}, plus {@code extra} (4 for a blaze or ghast in the Nether), plus 0 to looting; each of those
     * is then kept unless a roll below {@code dropOdds} is 0 (3: two in three; 2: one in two).
     */
    public static int materials(IntUnaryOperator rng, int bound, int extra, int looting, int dropOdds) {
        int rolls = rng.applyAsInt(bound) + extra;
        if (looting > 0) {
            rolls += rng.applyAsInt(looting + 1);
        }
        int n = 0;
        for (int i = 0; i < rolls; i++) {
            if (rng.applyAsInt(dropOdds) != 0) {
                n++;
            }
        }
        return n;
    }

    /** Eclipse loot needs Total Eclipse or a world past the Wither stage (that is, after the Dragon). */
    public static boolean lootOpen(boolean totalEclipse, int stage) {
        return totalEclipse || stage > 2;
    }
}
