package io.github.neworangecatfish.btcf.core.nightmare;

/** Numbers of Nightmare Mode's smaller monster rules (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code). */
public final class MonsterTrickRules {
    private MonsterTrickRules() {
    }

    /** One check in this many lets an idle monster think about wandering (the original: 1 in 80, checked a little less often). */
    public static final int DRIFT_CHECKS = 120;
    public static final double DRIFT_RANGE = 72.0;
    public static final double DRIFT_MIN_Y = 40.0;
    public static final double SPIDER_SENSE = 3.0;
    public static final double ZOMBIE_RETARGET_RANGE = 20.0;
    public static final float PIGMAN_SWORD_DROP = 0.125F;
    public static final float BLAZE_BLAST = 1.0F;

    /** How rarely a wandering monster heads for a player: one time in this many. */
    public static int driftOdds(int progress, boolean bloodMoon, boolean eclipse, boolean hell) {
        if (hell) {
            return 3;
        }
        int odds = 36 / (Math.max(0, progress) + 1);
        if (bloodMoon) {
            odds /= 2;
        }
        if (eclipse) {
            odds /= 4;
        }
        return Math.max(1, odds);
    }

    /** A melee monster jumps when the target is above its eyes, not too high, and close enough on the flat. */
    public static boolean jumps(double dy, double eyeHeight, double height, double reachSq, double flatSq) {
        return dy > eyeHeight && dy < height + Math.sqrt(reachSq) && flatSq <= reachSq;
    }

    public static boolean fermentedEye(int progress, int roll10) {
        return roll10 <= progress * 2;
    }

    /** The chance of a spider eye: one in four, and better with looting. */
    public static double spiderEyeChance(int looting) {
        return 1.0 / Math.max(1, 4 - 2 * looting);
    }

    /** The extra chance to add on top of the normal drop (one in eight, better with looting) so the total is right. */
    public static double spiderEyeTopUp(int looting) {
        double normal = 1.0 / Math.max(1, 8 - 2 * looting);
        double want = spiderEyeChance(looting);
        return normal >= 1.0 ? 0.0 : (want - normal) / (1.0 - normal);
    }

    /** How far above or below itself a monster looks for a target: skeletons 12, shadow zombies 10, others 6. */
    public static double sightHeight(boolean skeleton, boolean shadowZombie) {
        return skeleton ? 12.0 : shadowZombie ? 10.0 : 6.0;
    }
}
