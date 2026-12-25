package io.github.neworangecatfish.btcf.nightmare;

/**
 * What the two Cancer Mode buttons of the world list set (Nightmare Mode 1.1.6, MIT). As in the source they hold until the game
 * is closed and are not saved; a dedicated server keeps the defaults.
 */
public final class CancerSession {
    private CancerSession() {}

    /** How often "Buff Squids" was pressed. */
    private static volatile int squidBuffs;
    /** "Toggle Cancer Worldgen": every terrain sample is corrupted on its own, not one draw per chunk. */
    public static volatile boolean intenseCorruption;

    public static int squidBuffs() {
        return squidBuffs;
    }

    public static void setSquidBuffs(int times) {
        squidBuffs = Math.max(0, times);
    }

    public static void buffSquids() {
        squidBuffs++;
    }

    /** 1 and 0.013 for each press, to three places. */
    public static double squidStrength() {
        return Math.round((1 + squidBuffs * 0.013) * 1000) / 1000.0;
    }
}
