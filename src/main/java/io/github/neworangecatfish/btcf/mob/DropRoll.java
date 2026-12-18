package io.github.neworangecatfish.btcf.mob;

import java.util.function.IntUnaryOperator;

/** Pure drop count and chance rolls. {@code rng} maps a bound to a value in [0, bound). Written from data/mobs.json drop_rules_in_words. */
public final class DropRoll {
    private DropRoll() {}

    /** count = base + sum of nextInt(n + l * looting) over the dice; a die with a bound of 0 or less adds nothing. */
    public static int count(int base, int[][] dice, int looting, IntUnaryOperator rng) {
        int total = base;
        for (int[] d : dice) {
            int bound = d[0] + d[1] * looting;
            if (bound > 0) {
                total += rng.applyAsInt(bound);
            }
        }
        return Math.max(0, total);
    }

    /** Chance rule "nextInt(bound) - mult * looting <= 0". */
    public static boolean chance(int bound, int lootingMult, int looting, IntUnaryOperator rng) {
        return rng.applyAsInt(bound) - lootingMult * looting <= 0;
    }
}
