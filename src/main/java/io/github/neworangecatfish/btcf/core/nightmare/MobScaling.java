package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Stage-scaled base stats of vanilla hostile mobs in Nightmare Mode (hostile numbers). Formulas follow Nightmare Mode
 * (elmi2305, MIT). {@code bloodMoon} multiplies or adds as in the original. Eclipse and "nite" modifiers are not ported yet.
 * Speed values are relative to vanilla because 1.6.4 and 1.20.1 base speeds differ (inferred).
 */
public final class MobScaling {
    private MobScaling() {}

    public static double zombieHealth(int p, boolean bloodMoon) {
        return (bloodMoon ? 24 : 20) + p * (bloodMoon ? 8 : 6);
    }

    public static double zombieArmor(int p, boolean bloodMoon) {
        return 2.0 + p * (bloodMoon ? 1.5 : 1.0);
    }

    public static double zombieKnockbackResistance(int p, boolean bloodMoon) {
        return Math.min(1.0, p / (bloodMoon ? 5.0 : 10.0));
    }

    public static double zombieDamage(int p) {
        return 3.0 + (p > 0 ? 1 : 0);
    }

    public static double pigmanHealth(int p) {
        return 16 + 4 * p;
    }

    public static double pigmanDamage(int p) {
        return 3 + 2 * p;
    }

    public static double skeletonHealth(int p, boolean bloodMoon) {
        return Math.floor((16.0 + p * 7) * (bloodMoon ? 1.4 : 1.0));
    }

    public static double witherSkeletonHealth(int p) {
        return 24 + p * 4;
    }

    public static double skeletonFollowRange(int p, boolean bloodMoon) {
        return bloodMoon ? 24 : Math.floor(20.0 + p * 1.5);
    }

    public static double creeperHealth(int p, boolean bloodMoon) {
        return (20 + p * 6) * (bloodMoon ? 1.25 : 1.0);
    }

    /** Creeper speed 0.28 against the 1.6.4 vanilla 0.25. */
    public static final double CREEPER_SPEED_FACTOR = 0.28 / 0.25;

    public static double spiderHealth(int p, boolean bloodMoon) {
        if (p == 0) {
            return 16.0 * (bloodMoon ? 1.5 : 1.0);
        }
        return (13.0 + p * 7) * (bloodMoon ? 1.5 : 1.0);
    }

    /** Hardmode and later; before it the damage stays vanilla. */
    public static double spiderDamage(int p, boolean bloodMoon) {
        return Math.floor((4.0 + p * 2) * (bloodMoon ? 1.25 : 1.0));
    }

    /** Spider speed 0.85 against the 1.6.4 vanilla 0.8, hardmode and later. */
    public static final double SPIDER_SPEED_FACTOR = 0.85 / 0.8;

    public static double jungleSpiderHealth(int p, boolean bloodMoon) {
        return (12.0 + p * 6) * (bloodMoon ? 1.25 : 1.0);
    }

    public static double endermanDamage(int p, boolean bloodMoon) {
        return 6.0 + p * 2 + (bloodMoon ? 1.25 : 1.0);
    }
}
