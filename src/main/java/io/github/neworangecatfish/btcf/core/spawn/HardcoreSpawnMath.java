package io.github.neworangecatfish.btcf.core.spawn;

/**
 * Pure math of BTW's hardcore spawn: ring radii, progress scaling, soft respawn window.
 * Numbers from E7 data "hardcore_spawn" (read from BTW CE 3.1.1, CC BY 4.0). No Minecraft classes.
 */
public final class HardcoreSpawnMath {
    public static final double BASE_SPAWN_RADIUS = 2000.0;
    public static final double EXCLUSION_RADIUS = 1000.0;
    public static final double RAPID_RESPAWN_RADIUS = 100.0;
    public static final double LARGE_BIOMES_MULTIPLIER = 4.0;
    public static final long REASSIGNMENT_WINDOW_TICKS = 10800;
    public static final int ATTEMPTS = 20;
    public static final float SOFT_RESPAWN_HEALTH = 10f;
    public static final int SOFT_RESPAWN_FOOD_PENALTY = 6;
    public static final int SOFT_RESPAWN_FOOD_FLOOR = 24;
    public static final double FALLBACK_JITTER = 10.0;

    /** Progress multiplier: end 2.5, wither 2.0, nether 1.5, else 1.0; only if the mode allows. */
    public static double progressMultiplier(boolean netherReached, boolean witherSummoned, boolean endReached,
                                            boolean modeAllowsScaling) {
        if (!modeAllowsScaling) {
            return 1.0;
        }
        if (endReached) return 2.5;
        if (witherSummoned) return 2.0;
        if (netherReached) return 1.5;
        return 1.0;
    }

    public static double outerRadius(double progress, boolean largeBiomes, boolean largeBiomesConfig) {
        double r = BASE_SPAWN_RADIUS * progress;
        return largeBiomes && largeBiomesConfig ? r * LARGE_BIOMES_MULTIPLIER : r;
    }

    /** The ring's inner edge stays where it is: only the outer one moves out as the world progresses (BTW). */
    public static double innerRadius(boolean largeBiomes, boolean largeBiomesConfig) {
        double r = EXCLUSION_RADIUS;
        return largeBiomes && largeBiomesConfig ? r * LARGE_BIOMES_MULTIPLIER : r;
    }

    /** True when less than the window passed since a (positive) last assignment time. */
    public static boolean isSoftRespawn(long gameTime, long lastAssignment) {
        return lastAssignment > 0 && gameTime - lastAssignment < REASSIGNMENT_WINDOW_TICKS;
    }

    /** A uniform-by-area point in the ring; u and v are uniform in [0, 1). Returns {dx, dz}. */
    public static double[] pointInRing(double rMin, double rMax, double u, double v) {
        double r = Math.sqrt(rMin * rMin + u * (rMax * rMax - rMin * rMin));
        double a = v * Math.PI * 2.0;
        return new double[] {Math.cos(a) * r, Math.sin(a) * r};
    }

    /** Food after a soft respawn: penalty points off, but not below the floor (and never raised). */
    public static int softRespawnFood(int food) {
        return Math.min(food, Math.max(food - SOFT_RESPAWN_FOOD_PENALTY, SOFT_RESPAWN_FOOD_FLOOR));
    }

    private HardcoreSpawnMath() {}
}
