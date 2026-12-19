package io.github.neworangecatfish.btcf.mob.squid;

/** Numbers of BTW's squid (BTWSquidEntity, BTW CE 3.1.1) and the pure rules around them. */
public final class SquidRules {
    private SquidRules() {}

    public static final double AGGRESSION_RANGE = 16.0;
    public static final double TENTACLE_RANGE = 6.0;
    public static final int TENTACLE_COOLDOWN = 100;
    public static final int TENTACLE_DURATION = 20;
    public static final int TENTACLE_TURN = 10;
    public static final int HEAD_CRAB_DELAY = 40;
    public static final int HEAD_CRAB_PERIOD = 40;
    public static final int RE_CRAB_TICKS = 5;
    public static final float DARK_BRIGHTNESS = 0.1F;
    public static final float PASSIVE_DEPTH = 3.0F;
    public static final float ATTACK_DEPTH = 0.5F;
    public static final int LEAP_COOLDOWN = 200;
    public static final int LEAP_PROPULSION = 10;
    public static final float GHAST_CHANCE = 0.25F;
    public static final int POSSESSION_CAP = 50;
    public static final double FLING_UP = 0.75;
    public static final double FLING_HORIZONTAL = 1.0;

    /** Position of the tentacle tip: progress along the line to the attack point is sin(tick / 20 x pi). */
    public static double tipFraction(int tick) {
        return Math.sin(tick / (double) TENTACLE_DURATION * Math.PI);
    }

    /** A collision on the way out (tick before the turning point) sends the tentacle back: the tick mirrors around 10. */
    public static int retractTick(int tick) {
        return tick < TENTACLE_TURN ? TENTACLE_TURN + (TENTACLE_TURN - tick) : tick;
    }

    /** Fling velocity: 1.0 on the flat toward the squid, up 0.75, each axis capped. */
    public static double[] fling(double vx, double vy, double vz, double dx, double dz, double rand1, double rand2) {
        double flat2 = dx * dx + dz * dz;
        if (flat2 > 0.1) {
            double flat = Math.sqrt(flat2);
            vx += -dx / flat;
            vz += -dz / flat;
        }
        // the horizontal push points from the target to the squid: the tentacle pulls prey in (read from the source)
        vx *= rand1 * 0.2 + 0.9;
        vz *= rand2 * 0.2 + 0.9;
        vy += FLING_UP;
        return new double[] {cap(vx, FLING_HORIZONTAL), Math.min(vy, FLING_UP), cap(vz, FLING_HORIZONTAL)};
    }

    private static double cap(double v, double limit) {
        return Math.max(-limit, Math.min(limit, v));
    }

    /** Attack conditions for a player (BTW findClosestValidAttackTargetWithinRange). */
    public static boolean validPlayerTarget(boolean night, boolean dryAttack, boolean visible, boolean preyDark, boolean preyInWater) {
        boolean deep = preyDark && preyInWater;
        boolean wet = night && preyInWater;
        boolean dry = night && dryAttack && visible;
        return deep || wet || dry;
    }

    /** BTW ClosestEntitySelectionCriteriaSquidSecondaryTarget: animals and villagers, at night or in the dark, in water or in clear sight. */
    public static boolean validSecondaryTarget(boolean night, boolean preyDark, boolean preyInWater, boolean rayClear) {
        return (night || preyDark) && (preyInWater || rayClear);
    }

    /** Secondary targets are searched once every 32 ticks, offset by the squid id (BTW: (timeOfDay + id) and 31 equals 0). */
    public static boolean secondarySearchTick(long gameTime, int squidId) {
        return ((gameTime + squidId) & 31L) == 0L;
    }
}
