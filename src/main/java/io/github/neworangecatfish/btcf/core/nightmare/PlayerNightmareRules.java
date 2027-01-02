package io.github.neworangecatfish.btcf.core.nightmare;

/** Nightmare Mode's numbers for the player (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code). */
public final class PlayerNightmareRules {
    private PlayerNightmareRules() {
    }

    /** Twelve minutes of absorption from a golden apple. */
    public static final int APPLE_ABSORPTION_TICKS = 14400;
    public static final int SEA_TICKS = 30;

    /** Ticks before the next golden apple: 30 seconds, 90 after an enchanted one. */
    public static int appleWait(boolean enchanted) {
        return enchanted ? 1800 : 600;
    }

    /** Ticks a player stands in a portal before it takes them, by world stage (the game's own is 80). */
    public static int portalWait(int progress) {
        return progress > 1 ? 25 : progress > 0 ? 40 : 60;
    }
}
