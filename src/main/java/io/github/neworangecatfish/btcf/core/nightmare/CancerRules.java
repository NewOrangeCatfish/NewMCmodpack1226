package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Numbers of the Nightmare Mode challenge Cancer Mode, the add-on's April Fools patch (read from Nightmare Mode 1.1.6 by elmi2305,
 * MIT; new code). Pure Java; the wiring is in {@code nightmare/CancerMode}.
 */
public final class CancerRules {
    private CancerRules() {
    }

    /** Blocks a mob reaches with a bare hand under Cancer Mode (2 otherwise): the melee goal gets this much extra. */
    public static final double MELEE_REACH = 7.0;
    public static final double VANILLA_MELEE_REACH = 2.0;
    /** Dung Creeper pieces of dung (4 otherwise). */
    public static final int DUNG_PIECES = 12;
    /** Odds 1 in this many that breaking a block explodes it. */
    public static final int BREAK_EXPLOSION_ODDS = 8;
    /** Odds 1 in this many that opening a wooden door makes a ghast scream. */
    public static final int DOOR_SCREAM_ODDS = 100;
    /** Odds 1 in this many that a jump is bent up or down. */
    public static final int JUMP_WOBBLE_ODDS = 6;
    public static final double JUMP_WOBBLE = 0.2;
    public static final int SOUND_INTERVAL_MIN = 10;
    public static final int SOUND_INTERVAL_MAX = 40;
    public static final int SOUND_INTERVAL_START = 30;
    /** A sleeper wakes up and is thrown up to this many blocks away to a height of {@link #SLEEP_TELEPORT_Y}. */
    public static final int SLEEP_TELEPORT_RANGE = 300;
    public static final int SLEEP_TELEPORT_Y = 250;
    public static final int SLEEP_RESISTANCE_TICKS = 300;
    public static final int SLEEP_RESISTANCE_AMPLIFIER = 100;
    /** Odds 1 in this many (per sound step) that the hotbar is shuffled. */
    public static final int HOTBAR_SHUFFLE_ODDS = 600;
    /** Odds 1 in this many (per sound step) that a Wither appears above the player. */
    public static final int WITHER_ODDS = 40000;
    /** A creeper that a player faces away from within this many blocks (squared) jumps onto the player. */
    public static final double CREEPER_TELEPORT_RANGE_SQ = 81.0;
    public static final double CREEPER_TELEPORT_DOT = -0.2;
    /** A stray Wither goes away at this height or lower, or after this many ticks, when it has no target. */
    public static final int WITHER_DESPAWN_Y = 63;
    public static final int WITHER_DESPAWN_TICKS = 5000;
    public static final int WITHER_PRIMED_TNT_FUSE = 80;
    /** A Wither only thinks while a player it could hurt is this close. */
    public static final double WITHER_AI_RANGE = 6.0;
    /** One ocean water block in this many is generated as lava. */
    public static final int LAVA_OCEAN_ODDS = 8;

    /** A Wither summoned before hardmode does not count as the world's first Wither in Cancer Mode. */
    public static boolean witherCountsAsSummoned(boolean cancer, boolean netherReached) {
        return !cancer || netherReached;
    }

    /** Damage a crafted tool starts with: the absolute value of half a normal random number times its durability, minus 1; never breaks it. */
    public static int craftDamage(double gaussian, int maxDamage) {
        if (maxDamage <= 1) {
            return 0;
        }
        int damage = (int) (Math.abs(gaussian * 0.5) * maxDamage - 1);
        return Math.max(0, Math.min(damage, maxDamage - 1));
    }

    /** Power of a block-break explosion: 1.5 to 2.5. */
    public static float breakExplosionPower(float random01) {
        return random01 + 1.5F;
    }

    /** Creeper explosion size multiplier: 1.05 to 1.20. */
    public static float creeperBlastFactor(float random01) {
        return 1.05F + 0.15F * random01;
    }

    /** A creeper looks like it is behind the player when the player's look direction and the direction to it point apart. */
    public static boolean isBehind(double dotLookToCreeper) {
        return dotLookToCreeper < CREEPER_TELEPORT_DOT;
    }

    /** Next sound interval: the old one, nudged by one on a 1 in 32 roll, kept between 10 and 40. */
    public static int nextSoundInterval(int interval, int roll32, boolean up) {
        if (roll32 != 0) {
            return interval;
        }
        return Math.max(SOUND_INTERVAL_MIN, Math.min(interval + (up ? 1 : -1), SOUND_INTERVAL_MAX));
    }

    /** Rainbow: the hue of the sky and fog follows the time of day. */
    public static float rainbowHue(long dayTime) {
        return (dayTime % 24000L) / 24000.0F;
    }

    /** How long (in ticks) one warped render effect stays before another may be picked (100 plus up to 200 once). */
    public static int warpThreshold(int roll200) {
        return 100 + roll200;
    }
}
