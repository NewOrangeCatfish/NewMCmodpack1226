package io.github.neworangecatfish.btcf.mob;

import java.util.function.IntUnaryOperator;

/**
 * BTW bat (BatEntity patch, read). Drops: 1 bat wing, 2 when rand(4) - looting is 0 or less. The other changes in the patch (max
 * health 6, sound volume 0.1, quiet idle while hanging, spawn only below sea level with the light and coin flip rule, no push,
 * no fall damage, hurt wakes it) are what vanilla 1.20.1 already does, so only the drops are code here.
 */
public final class BatRules {
    private BatRules() {}

    public static boolean secondWing(IntUnaryOperator rng, int looting) {
        return rng.applyAsInt(4) - looting <= 0;
    }
}
