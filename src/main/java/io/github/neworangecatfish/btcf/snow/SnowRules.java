package io.github.neworangecatfish.btcf.snow;

/** Pure numbers of the BTW snow rework (new code from the ideas of SnowCoverBlock; JUnit tested). */
public final class SnowRules {
    private SnowRules() {}

    /** Layers snow may pile up to when it snows (BTW metadata 7 = 8 layers). Vanilla places the first layer itself. */
    public static final int MAX_LAYERS = 8;
    /** How much higher a column may stand over a snowy neighbour before the neighbour gets the next layer. */
    public static final int STEEPNESS = 2;
    /** Side codes for {@link #accumulate}: a solid block (no limit) and open air or a non-solid block (limits to 2 layers). */
    public static final int SOLID = -1, OPEN = -2;

    /** Result of one snowfall random tick on a snow layer block. */
    public record Growth(boolean growSelf, boolean[] growSide) {}

    /**
     * BTW snowfall (SnowCoverBlock.randomUpdateTick): a column with {@code layers} layers looks at its four sides (a side is
     * {@link #SOLID}, {@link #OPEN} or its own layer count). A side at least {@link #STEEPNESS} lower gets the layer instead;
     * otherwise this column grows if it stays below the limit set by its lowest snowy side (+2) and below 1 layer more at an open edge.
     */
    public static Growth accumulate(int layers, int[] sides) {
        boolean[] side = new boolean[4];
        if (layers >= MAX_LAYERS) return new Growth(false, side);
        int meta = layers - 1;
        int lowest = 7;
        boolean sideGrew = false;
        for (int i = 0; i < 4; i++) {
            int s = sides[i];
            if (s >= 1) {
                int sm = s - 1;
                if (sm <= meta - STEEPNESS) {
                    side[i] = true;
                    sideGrew = true;
                }
                lowest = Math.min(lowest, sm + STEEPNESS);
            } else if (s == OPEN) {
                lowest = 1;
                break;
            }
        }
        return new Growth(!sideGrew && meta < lowest, side);
    }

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
