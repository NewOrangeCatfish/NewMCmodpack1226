package io.github.neworangecatfish.btcf.core.nightmare;

/** Numbers of the eclipse animals, silverfish bites, slime splitting and blaze variants (Nightmare Mode 1.1.6 by elmi2305, MIT). */
public final class EclipseBeastRules {
    private EclipseBeastRules() {}

    public static final double CHASE_RANGE = 16.0;
    public static final double PIG_CHASE_SPEED = 1.25;
    public static final double SHEEP_CHASE_SPEED = 1.35;
    public static final float PIG_BLAST = 5.0F;
    public static final float SHEEP_BUTT = 6.0F;
    /** Ticks of flight (counted twice a tick) before a ridden chicken tires, and how long it stays tired. */
    public static final int CHICKEN_TIRES_AT = 1600;
    public static final int CHICKEN_TIRED_TICKS = 1600;

    /** Most splits one slime makes: an eclipsed one only once. */
    public static int maxSplits(boolean eclipsed) {
        return eclipsed ? 1 : 3;
    }

    /** A jump splits when a roll below this bound is 0; the streak grows with every split, so the next one is rarer. */
    public static int splitBound(boolean eclipsed, float streak) {
        return (int) ((eclipsed ? 4 : 2) * streak);
    }

    /** An eclipsed slime's child is one size smaller, any other half the size. */
    public static int childSize(boolean eclipsed, int size) {
        return eclipsed ? size - 1 : size / 2;
    }

    public static int dashThreshold(boolean eclipsed) {
        return eclipsed ? 80 : 200;
    }
}
