package io.github.neworangecatfish.btcf.farm;

/** Pure gourd numbers (JUnit tested). */
public final class GourdRules {
    private GourdRules() {}

    /** Chance out of 10 that a gourd bursts on landing: floor(fall - 5), at least 0 and at most 10 (BTW: nextInt(10) < fall - 5). */
    public static int burstChanceTenths(float fallDistance) {
        return Math.max(0, Math.min(10, (int) Math.floor(fallDistance - 5.0F)));
    }
}
