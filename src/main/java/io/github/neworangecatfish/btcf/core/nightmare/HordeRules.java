package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Numbers of the Nightmare Mode challenge Horde Mode: "all mobs have perfect awareness of your position, they track and chase you from
 * anywhere" (the add-on's tooltip; the 1.1.6 source has no code for it, so the numbers are ours). Pure Java.
 */
public final class HordeRules {
    private HordeRules() {
    }

    /** Follow range (blocks) the hostile mobs get: how far they path and how far they notice a player. */
    public static final double FOLLOW_RANGE = 128.0;
    /** Farthest player a mob looks for (blocks). */
    public static final double SEARCH_RANGE = 128.0;
    /** A mob re-picks its target this often (ticks); shorter than the 60 ticks a target goal waits for line of sight. */
    public static final int RETARGET_INTERVAL = 10;

    public static boolean retargetDue(int tickCount, int entityId) {
        return (tickCount + entityId) % RETARGET_INTERVAL == 0;
    }

    /** True when the mob should take the nearest player as its target: it has none, or its target is dead. */
    public static boolean needsTarget(boolean hasTarget, boolean targetAlive) {
        return !hasTarget || !targetAlive;
    }

    /** Follow range after Horde Mode: never lower than before. */
    public static double followRange(double current) {
        return Math.max(current, FOLLOW_RANGE);
    }
}
