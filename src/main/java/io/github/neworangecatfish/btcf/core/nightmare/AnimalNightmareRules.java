package io.github.neworangecatfish.btcf.core.nightmare;

/** Nightmare Mode's numbers for farm animals (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code). */
public final class AnimalNightmareRules {
    private AnimalNightmareRules() {
    }

    public static final double HORSE_HEALTH = 24.0;
    public static final double HORSE_KICK_RANGE = 2.0;
    public static final float HORSE_KICK_DAMAGE = 6.0F;
    public static final int ECLIPSE_HEAL_QUIET_TICKS = 400;
    public static final double SNOWBALL_PULL = 0.085;
    public static final int SNOWBALL_SLOW_TICKS = 40;

    public static double cowHealth(int p) {
        return 15 + p * 5;
    }

    public static double chickenHealth(int p) {
        return 4 + p * 2;
    }

    public static double sheepHealth(int p) {
        return 8 + p * 5;
    }

    public static double pigHealth(int p) {
        return 10 + p * 5;
    }

    /** A cow has milk again after 4000 to 6000 ticks of being fed, instead of 24000. */
    public static int milkPeriod(int roll2000) {
        return 4000 + roll2000;
    }

    public static int horseKickCooldown(int roll10) {
        return 25 + roll10 * 5;
    }

    /** Two wings, three one time in four. */
    public static int batWings(int roll4) {
        return roll4 == 0 ? 3 : 2;
    }

    public static double snowballLift(double heightDifference) {
        return Math.min(0.75, heightDifference * 0.06 + 0.3);
    }
}
