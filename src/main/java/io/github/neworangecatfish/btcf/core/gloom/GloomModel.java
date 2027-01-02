package io.github.neworangecatfish.btcf.core.gloom;

/**
 * Gloom: the darkness ladder (levels 0 to 3). Pure Java. Numbers from E7 data "gloom"
 * (read from BTW CE 3.1.1, CC BY 4.0).
 */
public final class GloomModel {
    public static final int MAX_LEVEL = 3;
    public static final int TICKS_PER_LEVEL = 1200;
    public static final int NAUSEA_EVERY = 80;
    public static final int NAUSEA_DURATION = 180;
    public static final double BITE_MIN = 0.01;
    public static final double BITE_SCALE = 0.04;

    private int level;
    private int counter;
    private int nauseaTimer;

    public record Result(boolean nausea, boolean bite) {
        public static final Result NONE = new Result(false, false);
    }

    public int level() {
        return level;
    }

    public int counter() {
        return counter;
    }

    public void restore(int level, int counter) {
        this.level = Math.max(0, Math.min(MAX_LEVEL, level));
        this.counter = Math.max(0, counter);
    }

    /** Extra counter ticks while the player is in gloom (Mobs Enhancement Addon: End creatures make gloom build faster). */
    public void addCounter(int extra) {
        if (level > 0) {
            counter += extra;
        }
    }

    /** Moon brightness by phase, 0 full to 4 new (BTW World.moonBrightnessByPhase, read). */
    private static final double[] MOON = {1.25, 0.875, 0.75, 0.5, 0.0, 0.5, 0.75, 1.25};

    /**
     * BTW's sun brightness with moon phases (World.computeOverworldSunBrightnessWithMoonPhases, read): 1 by day, at night a floor
     * of 0.2 times the moon's brightness, so a clear new moon night is 0. Rain and thunder dim both. The moon phase changes at
     * sunset.
     *
     * @param celestialAngle the sun's angle, 0 at noon, 0.5 at midnight
     */
    public static double sunBrightness(double celestialAngle, long dayTime, double rain, double thunder) {
        int phase = (int) (Math.max(0L, dayTime - 12000L) / 24000L % 8L);
        double night = Math.max(0.0, Math.min(1.0, 1.0 - (Math.cos(celestialAngle * Math.PI * 2.0) * 2.0 + 0.25)));
        double weather = (1.0 - rain * 5.0 / 16.0) * (1.0 - thunder * 5.0 / 16.0);
        double sun = (1.0 - night) * weather;
        double floor = 0.2 * MOON[phase] * weather;
        if (floor < 0.05) {
            floor = 0.0;
        }
        return sun * (1.0 - floor) + floor;
    }

    /** How much BTW takes off the sky light for the dark test: all of it (15) when the sun is as good as gone. */
    public static int skyDarkening(double sunBrightness) {
        return sunBrightness < 0.02 ? 15 : (int) ((1.0 - sunBrightness) * 11.9);
    }

    /** {@link #skyDarkening} of {@link #sunBrightness}. */
    public static int skyDarkening(double celestialAngle, long dayTime, double rain, double thunder) {
        return skyDarkening(sunBrightness(celestialAngle, dayTime, rain, thunder));
    }

    /** Nightmare Mode lets 0.4 of the sun through in a solar eclipse, before the dark test. */
    public static final double ECLIPSE_SUN = 0.4;

    public static int skyDarkening(double celestialAngle, long dayTime, double rain, double thunder, boolean eclipse) {
        return skyDarkening(sunBrightness(celestialAngle, dayTime, rain, thunder) * (eclipse ? ECLIPSE_SUN : 1.0));
    }

    public static double biteChance(int counter) {
        return BITE_MIN + BITE_SCALE * Math.min(counter / (double) TICKS_PER_LEVEL, 1.0);
    }

    /**
     * One tick. {@code inGloom} is the dark test result (false for creative players), {@code biteRoll}
     * a uniform random number in [0, 1).
     */
    public Result tick(boolean inGloom, double biteRoll) {
        if (!inGloom) {
            level = 0;
            counter = 0;
            nauseaTimer = 0;
            return Result.NONE;
        }
        counter++;
        if (level == 0 || (counter > TICKS_PER_LEVEL && level < MAX_LEVEL)) {
            level++;
            counter = 0;
        }
        if (level < MAX_LEVEL) {
            nauseaTimer = 0;
            return Result.NONE;
        }
        boolean nausea = false;
        if (++nauseaTimer >= NAUSEA_EVERY) {
            nauseaTimer = 0;
            nausea = true;
        }
        boolean bite = biteRoll < biteChance(counter);
        return new Result(nausea, bite);
    }
}
