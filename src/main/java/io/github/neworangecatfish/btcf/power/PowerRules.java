package io.github.neworangecatfish.btcf.power;

/**
 * Pure rules of the mechanical power network (no Minecraft classes, so plain JUnit can test them).
 *
 * <p>Numbers come from {@code data/power.json} (BTW CE 3.1.1 reading, see {@code docs/power-rules.md}).
 * The model: a network is a straight line of axles. A source (source axle, or a gear box that is on) offers 4 to
 * the axle next to it. Every axle passes on one level less. An axle that would end up at level 0 next to a live
 * neighbour breaks. A line that two sources feed from both sides breaks where the flows meet.
 */
public final class PowerRules {
    /** Highest level a plain axle holds. */
    public static final int MAX_AXLE_LEVEL = 3;
    /** What a source axle or an "on" gear box offers to the axle next to it. */
    public static final int SOURCE_OFFER = 4;
    /** Level of a source axle (fixed). */
    public static final int SOURCE_AXLE_LEVEL = 4;
    /** Returned by {@link #resolveLine} for a cell that must break. */
    public static final int BREAK = -1;

    /** Ticks until a gear box turns on after its input got power. */
    public static final int GEAR_BOX_ON_DELAY = 10;
    /** Ticks until a gear box turns off after its input lost power. */
    public static final int GEAR_BOX_OFF_DELAY = 9;

    /** Turn-off delay: 9 ticks, or the turn-on delay (10) when config {@code general.disable-gear-box-power-drain} is set. */
    public static int gearBoxOffDelay(boolean drainDisabled) {
        return drainDisabled ? GEAR_BOX_ON_DELAY : GEAR_BOX_OFF_DELAY;
    }
    /** Hand crank: first update after a click, in ticks. */
    public static final int CRANK_FIRST_DELAY = 3;
    /** Hand crank: total on time in ticks (3 + 4+5+6+7+8 + 15 = 48 over 7 stages, see power.json). */
    public static final int CRANK_ON_TICKS = 48;
    /** Mills check themselves every this many ticks. */
    public static final int MILL_UPDATE_TICKS = 20;
    /** Storm grace: 30 full updates = 600 ticks before overpower starts. */
    public static final int OVERPOWER_GRACE_TICKS = 600;
    /** Mill hit points and the damage multiplier per hit. */
    public static final int MILL_MAX_DAMAGE = 160;
    public static final float MILL_HIT_MULTIPLIER = 5.0f;
    /** A mill gives power when |speed| is above this. */
    public static final float MILL_MIN_SPEED = 0.01f;
    /** Rotation speeds in degrees per tick. */
    public static final float WIND_SPEED_NORMAL = 0.12f;
    public static final float WIND_SPEED_STORM = 2.0f;
    public static final float VERTICAL_WIND_SPEED_NETHER = 0.07f;
    public static final float WATER_WHEEL_SPEED = 0.25f;
    /** Water wheel: flow along the disk must beat this to push the wheel. */
    public static final double WATER_FLOW_THRESHOLD = 0.33;
    /** Hand crank needs a food level above this (BTW food scale 0 to 60). */
    public static final int CRANK_MIN_FOOD_BTW_SCALE = 18;
    public static final float CRANK_EXHAUSTION = 1.0f;

    private static final int INF = Integer.MAX_VALUE / 2;

    private PowerRules() {}

    /**
     * Resolves the levels of a line of axles in one go.
     *
     * @param sourceAxle {@code sourceAxle[i]} is true when cell i is a source axle (always level 4)
     * @param leftEnd    true when the block beyond cell 0 is a live source (an "on" gear box) offering 4
     * @param rightEnd   same beyond the last cell
     * @return per cell: 4 for a source axle, 0..3 for a plain axle, {@link #BREAK} for a cell that must break
     */
    public static int[] resolveLine(boolean[] sourceAxle, boolean leftEnd, boolean rightEnd) {
        int n = sourceAxle.length;
        int[] dl = new int[n];
        int[] dr = new int[n];
        for (int i = 0; i < n; i++) {
            if (sourceAxle[i]) dl[i] = 0;
            else if (i == 0) dl[i] = leftEnd ? 1 : INF;
            else dl[i] = dl[i - 1] >= INF ? INF : dl[i - 1] + 1;
        }
        for (int i = n - 1; i >= 0; i--) {
            if (sourceAxle[i]) dr[i] = 0;
            else if (i == n - 1) dr[i] = rightEnd ? 1 : INF;
            else dr[i] = dr[i + 1] >= INF ? INF : dr[i + 1] + 1;
        }
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            if (sourceAxle[i]) {
                out[i] = SOURCE_AXLE_LEVEL;
                continue;
            }
            int m = Math.min(dl[i], dr[i]);
            if (m >= INF) out[i] = 0;
            else if (dl[i] == dr[i]) out[i] = BREAK; // two flows meet head on
            else if (m == SOURCE_OFFER) out[i] = BREAK; // the 4th axle: neighbour offers exactly 1
            else if (m > SOURCE_OFFER) out[i] = 0; // cut off behind a breaking cell
            else out[i] = SOURCE_OFFER - m;
        }
        breakWhereFlowsCross(dl, dr, out);
        return out;
    }

    /**
     * BTW (AxleBlock.validatePowerLevel, CC BY 4.0): an axle whose two neighbours both offer more than it holds breaks. A
     * second source on a line that already carries power always finds such an axle, also when the flows meet between two
     * cells and not in the middle of one. One cell breaks per crossing, the rest is worked out again once it is gone.
     */
    private static void breakWhereFlowsCross(int[] dl, int[] dr, int[] out) {
        int n = out.length;
        for (int from = 0; from < n; from++) {
            if (!fedBothWays(dl, dr, from)) continue;
            int best = from;
            boolean breaks = false;
            int to = from;
            for (; to < n && fedBothWays(dl, dr, to); to++) {
                breaks |= out[to] == BREAK;
                if (Math.abs(dl[to] - dr[to]) < Math.abs(dl[best] - dr[best])) best = to;
            }
            if (!breaks) out[best] = BREAK;
            from = to;
        }
    }

    private static boolean fedBothWays(int[] dl, int[] dr, int i) {
        return dl[i] > 0 && dr[i] > 0 && dl[i] < SOURCE_OFFER && dr[i] < SOURCE_OFFER;
    }

    /** Level used for "is powered" checks. Source axle is 4, plain axle is its level. */
    public static boolean isLive(int level) {
        return level > 0;
    }

    /** Wind speed magnitude in degrees per tick. {@code dimension}: 0 overworld, 1 nether, 2 end. */
    public static float windSpeed(boolean vertical, int dimension, boolean stormWithRain) {
        if (dimension == 2) return 0f;
        if (dimension == 1) return vertical ? VERTICAL_WIND_SPEED_NETHER : 0f;
        return stormWithRain ? WIND_SPEED_STORM : WIND_SPEED_NORMAL;
    }

    /**
     * Water wheel speed. {@code below} is the flow component along the disk of the water 2 below the centre
     * (positive = toward +h), {@code sideNegative}/{@code sidePositive} tell whether there is water 2 to the
     * -h / +h side. Result is clamped to +/- 0.25.
     */
    public static float waterWheelSpeed(double below, boolean sideNegative, boolean sidePositive) {
        float s = 0f;
        if (below > WATER_FLOW_THRESHOLD) s += WATER_WHEEL_SPEED;
        else if (below < -WATER_FLOW_THRESHOLD) s -= WATER_WHEEL_SPEED;
        if (sideNegative) s += WATER_WHEEL_SPEED;
        if (sidePositive) s -= WATER_WHEEL_SPEED;
        return Math.max(-WATER_WHEEL_SPEED, Math.min(WATER_WHEEL_SPEED, s));
    }

    /** True once a storm mill has waited long enough to overpower. */
    public static boolean overpowerActive(int stormTicks) {
        return stormTicks >= OVERPOWER_GRACE_TICKS;
    }

    /** Sum of the hand crank stage delays: 3 + (4+5+6+7+8) + 15 = 48 (stages 1..5 add 3+s, stage 6 adds 15). */
    public static int crankTotalTicks() {
        int t = CRANK_FIRST_DELAY;
        for (int s = 1; s <= 5; s++) t += 3 + s;
        t += 15;
        return t;
    }
}
