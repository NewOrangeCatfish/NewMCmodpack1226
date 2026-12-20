package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Pure numbers of the Faux Villager and the Zombie Imposter it turns into (idea and numbers from Nightmare Mode 1.1.6 by
 * elmi2305, MIT; new code).
 */
public final class FauxRules {
    private FauxRules() {}

    /** Anger at which a Faux Villager turns into an Imposter. */
    public static final int MAX_ANGER = 1500;
    /** Anger at which it starts to follow the nearest player. */
    public static final int FOLLOW_ANGER = 500;
    /** Players closer than this make it angrier. */
    public static final double ANGER_RADIUS = 12.0;

    /**
     * Anger after one tick: a player inside 12 blocks adds 1.5 to 5.5 (more when closer), staring at it adds 3, a player farther
     * away or nobody near lets it cool by 1.
     */
    public static int angerStep(int anger, boolean playerNear, double distance, boolean staring) {
        if (!playerNear) {
            return Math.max(anger - 1, 0);
        }
        int next = anger;
        if (distance < ANGER_RADIUS) {
            double factor = 1.0 - distance / ANGER_RADIUS;
            next = Math.min(next + (int) Math.round(1.5 + 4.0 * factor), MAX_ANGER);
        } else {
            next = Math.max(next - 1, 0);
        }
        if (staring) {
            next = Math.min(next + 3, MAX_ANGER);
        }
        return next;
    }

    /** Hitting it makes it 400 angrier per point of damage. */
    public static int angerFromHit(int anger, float damage) {
        return anger + (int) (400.0F * damage);
    }

    /** Walking speed toward the player: 0.5 at the follow threshold up to 0.9 at full anger (a multiplier of its base speed). */
    public static double followSpeed(int anger) {
        double progress = Math.min((double) anger / MAX_ANGER, 1.0);
        return 0.5 + 0.4 * progress;
    }

    /**
     * Damage it takes from a hit: up to 7 as is; above 7 a roll (0 to 1.2) under (min(damage, 15) - 7) / 8 makes the hit a flat 20,
     * otherwise a third of the damage.
     */
    public static float damageTaken(float damage, float roll) {
        if (damage <= 7.0F) {
            return damage;
        }
        float chance = (Math.min(damage, 15.0F) - 7.0F) / 8.0F;
        return roll < chance ? 20.0F : damage / 3.0F;
    }

    public static double imposterHealth(int p) {
        return 20.0 + p * 5.0;
    }

    public static double imposterDamage(int p) {
        return 3.0 + p * 3.0;
    }

    /** Odds of the tanned leather (1 in this many) and cut tanned leather drops of the Imposter, looting shortening both. */
    public static int tannedLeatherOdds(int looting) {
        return Math.max(20 - looting * 4, 1);
    }

    public static int cutLeatherOdds(int looting) {
        return Math.max(12 - looting * 3, 1);
    }
}
