package io.github.neworangecatfish.btcf.core.time;

import java.util.Locale;

/**
 * Pure rules of the world tick rate command (idea from the BTW add-on Master Of Time by Dravigen, CC BY 4.0; new code). The rate is a
 * multiplier of the normal 20 ticks a second: 1 is normal, 10 is ten times faster, 0.25 is four times slower. 0 is not a rate; a
 * frozen world is a separate flag.
 */
public final class TickRateRules {
    private TickRateRules() {}

    public static final float MIN_RATE = 0.01F;
    public static final float MAX_RATE = 250.0F;
    /** Rate of the max speed test (it is capped by what the machine can do, the test measures that). */
    public static final float MAX_TEST_RATE = 500.0F;
    public static final float DEFAULT_UP = 10.0F;
    public static final float DEFAULT_DOWN = 0.25F;
    public static final long NORMAL_TICK_MILLIS = 50L;
    public static final int SPEED_TEST_SECONDS = 10;
    public static final int MAX_SPEED_TEST_SECONDS = 25;
    /** The first seconds of a test are skipped, the world is still changing speed (as in the add-on). */
    public static final int TEST_WARMUP_SECONDS = 2;

    /** Keeps a rate in 0.01 to 250. Not a number gives 1. */
    public static float clamp(float rate) {
        if (Float.isNaN(rate)) {
            return 1.0F;
        }
        return Math.max(MIN_RATE, Math.min(MAX_RATE, rate));
    }

    /** The speed up key value: above 1, at most 250. Returns 0 when the value is not allowed. */
    public static float upKeyValue(float value) {
        return value > 1.0F && !Float.isNaN(value) ? Math.min(MAX_RATE, value) : 0.0F;
    }

    /** The slow down key value: below 1, at least 0.01. Returns 0 when the value is not allowed. */
    public static float downKeyValue(float value) {
        return value < 1.0F && !Float.isNaN(value) ? Math.max(MIN_RATE, value) : 0.0F;
    }

    /** "10.00x (200.0 t/s)". */
    public static String describe(float rate) {
        return String.format(Locale.ENGLISH, "%.2fx (%.1f t/s)", rate, rate * 20.0F);
    }

    /** Ticks a second as a rate multiplier, for the speed test result. */
    public static float rateOf(long ticks, long nanos) {
        if (nanos <= 0 || ticks <= 0) {
            return 0.0F;
        }
        return (float) (ticks * 50_000_000.0 / nanos);
    }

    /**
     * Hands out the milliseconds one server tick may take at a rate. A tick at 250x takes 0.2 ms, so the fraction is carried: most ticks get
     * 0 ms and every fifth gets 1.
     */
    public static final class Pacer {
        private double carry;

        public long nextMillis(float rate) {
            double wanted = NORMAL_TICK_MILLIS / (double) clamp(rate) + carry;
            long whole = (long) Math.floor(wanted);
            carry = wanted - whole;
            return whole;
        }

        public void reset() {
            carry = 0.0;
        }
    }
}
