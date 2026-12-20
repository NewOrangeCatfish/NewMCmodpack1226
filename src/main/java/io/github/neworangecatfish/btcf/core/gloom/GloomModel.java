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
