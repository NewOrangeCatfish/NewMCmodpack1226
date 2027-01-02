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
    /** "setFire(80)" of 1.6.4 counts seconds. */
    public static final int BURN_SECONDS = 80;
    /** Health regained every 20 ticks; every 14 once revived. */
    public static final int REVIVED_HEAL_TICKS = 14;
    /** Chance of a blue skull on an aimed shot (vanilla: 0.001, middle head only). */
    public static final float BLUE_SKULL_CHANCE = 0.01F;
    public static final float BLUE_SKULL_CHANCE_REVIVED = 0.03F;
    /** A skull hits for 12 instead of 8, gives Wither III instead of II 15 in 100, and 100 ticks of blindness 6 in 100. */
    public static final float SKULL_DAMAGE_FACTOR = 12.0F / 8.0F;
    public static final float SKULL_STRONG_WITHER_CHANCE = 0.15F;
    public static final float SKULL_BLIND_CHANCE = 0.06F;
    public static final int SKULL_BLIND_TICKS = 100;
    /** The Wither can only be called from Y 60 to Y 200. */
    public static final int SUMMON_MIN_Y = 60;
    public static final int SUMMON_MAX_Y = 200;
    /** Every 40 ticks it turns to the nearest player within 20; with no player target, every 50 to one within 40. */
    public static final int RETARGET_TICKS = 40;
    public static final double RETARGET_RANGE = 20.0;
    public static final int SEARCH_TICKS = 50;
    public static final double SEARCH_RANGE = 40.0;
    public static final float MINION_SWORD_CHANCE = 0.3F;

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
