package io.github.neworangecatfish.btcf.snow;

/** Pure numbers of the BTW snow rework (new code from the ideas of SnowCoverBlock; JUnit tested). */
public final class SnowRules {
    private SnowRules() {}

    /** Layers snow may pile up to when it snows (vanilla stops at the snowAccumulationHeight gamerule, 1 by default). */
    public static final int MAX_LAYERS = 7;

    /** Horizontal speed factor per tick while standing in snow: 2.5 percent slower for every layer above the first. */
    public static double slowdown(int layers) {
        int height = Math.max(0, Math.min(8, layers) - 1);
        return 1.0 - 0.025 * height;
    }

    /** Snowballs dropped when a snow layer block is dug: BTW metadata/2 + 1 with metadata = layers - 1. */
    public static int snowballs(int layers) {
        return (Math.max(1, Math.min(8, layers)) - 1) / 2 + 1;
    }
}
