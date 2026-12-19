package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Numbers of the Nightmare Mode black hole that a Void Creeper leaves behind (read from Nightmare Mode 1.1.6 by elmi2305, MIT;
 * new code): it lives 200 ticks, pulls living things in, then blows up for 14 magic damage.
 */
public final class BlackHoleRules {
    private BlackHoleRules() {
    }

    public static final int LIFE_TICKS = 200;
    public static final float EXPLOSION_POWER = 4.5F;
    public static final float EXPLOSION_DAMAGE = 14.0F;
    public static final double PLAYER_MAX_PULL = 0.42;
    public static final double MOB_MAX_PULL = 1.75;

    /** Radius of the hole by world stage 0 to 3: 1, 1.33, 1.67, 2. */
    public static double radius(int stage) {
        return 1.0 + stage / 3.0;
    }

    /** Pull strength at a distance: a weak 4 percent at the edge, growing with the square of the closeness. */
    public static double pull(double dist, double radius, boolean player) {
        double max = player ? PLAYER_MAX_PULL : MOB_MAX_PULL;
        double n = Math.min(1.0, Math.max(0.0, dist / radius));
        double falloff = (1.0 - n) * (1.0 - n);
        double min = max * 0.04;
        return min + (max - min) * falloff;
    }

    /** Spin added close to the middle (inside 35 percent of the radius): 0.08 at the edge up to 0.30 in the centre. */
    public static double spin(double dist, double radius) {
        double chaos = radius * 0.35;
        if (dist >= chaos) {
            return 0.0;
        }
        return 0.08 + (1.0 - dist / chaos) * 0.22;
    }
}
