package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode skeleton variants (numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code). Spawn chances are for one
 * new skeleton: stage {@code p} 0 to 3, {@code bm} the Blood Moon factor (1.5 on a Blood Moon, else 1).
 */
public enum SkeletonVariant {
    NONE, ICE, FIRE, ENDER, JUNGLE, SUPERCRITICAL, LIGHTNING, DROWNED, MELTED;

    /** Melted skeleton (a zombie that died in lava): 18 health, speed 0.2, follow range 20. */
    public static final double MELTED_HEALTH = 18.0;
    public static final double MELTED_SPEED = 0.2;
    public static final double MELTED_FOLLOW_RANGE = 20.0;
    /** A snowball does this much to a melted skeleton (an Inferno). */
    public static final float SNOWBALL_DAMAGE = 3.0F;
    /** Follow range of a skeleton a zombie turned into. */
    public static final double CONVERTED_FOLLOW_RANGE = 30.0;

    /**
     * Health of the skeleton a drowned or melted zombie turns into: the skeleton's maximum minus 2 to 8 plus 2 per stage, never above
     * the maximum (all times the NITE multiplier, 1 here).
     */
    public static double convertedHealth(double maxHealth, int roll7, int p) {
        return Math.min(maxHealth - roll7 - 2 + p * 2, maxHealth);
    }

    /** Seconds a melted skeleton sets its attacker on fire: 1 plus 2 per stage, one more 1 time in 3 (roll 0 to 2). */
    public static int meltedBurnSeconds(int p, int roll3) {
        return 1 + p * 2 + (roll3 == 0 ? 1 : 0);
    }

    /** Ender skeleton: from the Wither on, 0.13 plus 0.07 per stage away from 2. */
    public static double enderChance(int p, double bm) {
        return enderChance(p, bm, false);
    }

    public static double enderChance(int p, double bm, boolean evolved) {
        return p >= 2 || evolved ? (0.13 + Math.abs(p - 2) * 0.07) * bm : 0.0;
    }

    /** Fire skeleton: from the Nether on (never in the Nether), 0.09 plus 0.02 per stage away from 1. */
    public static double fireChance(int p, double bm, boolean nether) {
        return fireChance(p, bm, nether, false);
    }

    public static double fireChance(int p, double bm, boolean nether, boolean evolved) {
        return (p >= 1 || evolved) && !nether ? (0.09 + Math.abs(p - 1) * 0.02) * bm : 0.0;
    }

    public static double iceChance(int p, double bm) {
        return (0.07 + p * 0.02) * bm;
    }

    /** Jungle skeleton: 0.04 plus 0.06 per stage, 0.3 more in a jungle. */
    public static double jungleChance(int p, double bm, boolean jungle) {
        return (0.04 + p * 0.06 + (jungle ? 0.3 : 0.0)) * bm;
    }

    /** Supercritical skeleton: like the jungle one with the bonus in a desert. */
    public static double supercriticalChance(int p, double bm, boolean desert) {
        return (0.04 + p * 0.06 + (desert ? 0.3 : 0.0)) * bm;
    }

    /** Lightning skeleton: only in rain, 0.02 more (0.22 in thunder). */
    public static double lightningChance(int p, double bm, boolean raining, boolean thundering) {
        return raining ? (0.04 + p * 0.06 + 0.02 + (thundering ? 0.2 : 0.0)) * bm : 0.0;
    }

    /**
     * Picks the variant from one uniform draw per kind, in the order of the source: ender, fire, then ice, jungle,
     * supercritical, lightning.
     */
    public static SkeletonVariant pick(int p, double bm, boolean nether, boolean jungle, boolean desert, boolean raining,
                                       boolean thundering, double[] draws) {
        return pick(p, bm, nether, jungle, desert, raining, thundering, draws, false);
    }

    public static SkeletonVariant pick(int p, double bm, boolean nether, boolean jungle, boolean desert, boolean raining,
                                       boolean thundering, double[] draws, boolean evolved) {
        if (draws[0] < enderChance(p, bm, evolved)) {
            return ENDER;
        }
        if (draws[1] < fireChance(p, bm, nether, evolved)) {
            return FIRE;
        }
        if (draws[2] < iceChance(p, bm)) {
            return ICE;
        }
        if (draws[3] < jungleChance(p, bm, jungle)) {
            return JUNGLE;
        }
        if (draws[4] < supercriticalChance(p, bm, desert)) {
            return SUPERCRITICAL;
        }
        if (draws[5] < lightningChance(p, bm, raining, thundering)) {
            return LIGHTNING;
        }
        return NONE;
    }

    /** Ender skeleton health: 24 plus 6 per stage. */
    public static double enderHealth(int p) {
        return enderHealth(p, false);
    }

    public static double enderHealth(int p, boolean eclipsed) {
        return 24 + p * (eclipsed ? 8 : 6);
    }

    public static final double LIGHTNING_HEALTH = 6.0;
    public static final double LIGHTNING_FOLLOW_RANGE = 16.0;
    public static final double ENDER_ARMOR = 8.0;
    public static final double FIRE_ARMOR = 4.0;
}
