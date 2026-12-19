package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Numbers of the Nightmare Mode Wither (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): hits are capped at 20 until the
 * End has been reached, it comes back once at 300 health, and an anger timer that fills to 1750 summons three minions.
 */
public final class WitherRules {
    private WitherRules() {
    }

    public static final int MINION_INTERVAL = 1750;
    public static final int START_TIMER = 200;
    public static final int SUMMON_TICKS = 40;
    public static final float REVIVE_HEALTH = 300.0F;
    public static final int XP_BEFORE_WITHER_KILLED = 15000;
    public static final double ARMOR = 8.0;

    /** One hit: 400 for a creative-sized hit (over 200), else 20 at most until the End has been reached. */
    public static float capDamage(float damage, boolean endReached) {
        if (damage > 200.0F) {
            return 400.0F;
        }
        if (damage > 20.0F && !endReached) {
            return 20.0F;
        }
        return damage;
    }

    /** The one revival: a hit that would leave under 5 health, first time only. */
    public static boolean shouldRevive(float cappedDamage, float health, boolean revived) {
        return !revived && cappedDamage > health - 5.0F;
    }

    /** Timer per tick: a roll of 1 to 5 (and 3 more once revived) until it reaches the interval. */
    public static int tick(int timer, int roll1to5, boolean revived) {
        if (timer >= MINION_INTERVAL) {
            return timer;
        }
        return timer + roll1to5 + (revived ? 3 : 0);
    }

    /** Being hurt adds twice the damage, up to the interval. */
    public static int hurt(int timer, float damage) {
        return (int) Math.min(timer + damage * 2.0F, MINION_INTERVAL);
    }

    public enum Minion { WITHER_SKELETON, FIRE_CREEPER, BLAZE, DIRE_WOLF }

    /** Which minion: wither skeletons before the revival; after it 70 percent fire creepers, else blazes when under 100 health (half the time), else dire wolves. */
    public static Minion minion(boolean revived, float roll, float health, boolean coin) {
        if (!revived) {
            return Minion.WITHER_SKELETON;
        }
        if (roll < 0.7F) {
            return Minion.FIRE_CREEPER;
        }
        if (health < 100.0F && coin) {
            return Minion.BLAZE;
        }
        return Minion.DIRE_WOLF;
    }

    /** After the revival the player is pulled next to the Wither when the timer is 10 mod 160, and set on fire at 20 mod 250. */
    public static boolean teleportsPlayer(int timer) {
        return timer % 160 == 10;
    }

    public static boolean burnsPlayer(int timer) {
        return timer % 250 == 20;
    }
}
