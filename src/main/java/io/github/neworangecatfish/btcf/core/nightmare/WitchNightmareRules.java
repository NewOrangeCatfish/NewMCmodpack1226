package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode rules for witches (read from Nightmare Mode 1.1.6, {@code EntityWitchMixin}, elmi2305, MIT; new code). Pure Java.
 */
public final class WitchNightmareRules {
    private WitchNightmareRules() {}

    /** A witch summons help at most this many times. */
    public static final int MAX_SUMMONS = 4;
    /** Ticks of countdown before a summon (1600 without Nightmare, 600 with, 300 less when eclipsed). */
    public static int summonThreshold(boolean eclipsed) {
        return 600 - (eclipsed ? 300 : 0);
    }

    /** What the summon counter gains each tick: a roll below {@code countdownBound}. */
    public static int countdownBound(int p) {
        return 3 + p;
    }

    /** After a summon the counter restarts at 0 to 14 times 10. */
    public static int countdownReset(int roll15) {
        return roll15 * 10;
    }

    /** Distance squared past which a witch throws an Ender pearl at the player after its potion (16 blocks). */
    public static final double PEARL_DISTANCE_SQ = 256.0;
    /** Pearl push toward the target on each flat axis. */
    public static final double PEARL_SPEED = 0.1;

    public enum Minion { SILVERFISH, SPIDER, JUNGLE_SPIDER, SPIDER_AND_CREEPER, WITHER_SKELETON, SLIME, STACK, BLAZE }

    /** Plain summon: 3 silverfish before the Nether and in the End; after the Nether one spider (1 in 4 a jungle spider, else 1 in 16 with a creeper). */
    public static Minion plainMinion(boolean netherReachedAndNotEnd, int roll4, int roll16) {
        if (!netherReachedAndNotEnd) {
            return Minion.SILVERFISH;
        }
        if (roll4 == 0) {
            return Minion.JUNGLE_SPIDER;
        }
        return roll16 == 0 ? Minion.SPIDER_AND_CREEPER : Minion.SPIDER;
    }

    /** How many minions one plain summon makes: 3 silverfish, otherwise 1 spider (the source loop breaks after the first). */
    public static int plainCount(Minion m) {
        return m == Minion.SILVERFISH ? 3 : 1;
    }

    /** Eclipsed summon: 3 times one of four kinds. */
    public static Minion eclipseMinion(int roll4) {
        return switch (roll4) {
            case 0 -> Minion.WITHER_SKELETON;
            case 1 -> Minion.SLIME;
            case 2 -> Minion.STACK;
            default -> Minion.BLAZE;
        };
    }

    /** Slime size of an eclipse minion: 2, 4, 6 or 8. */
    public static int slimeSize(int roll4) {
        return roll4 * 2 + 2;
    }

    /** Extra experience bottles: 1 + 2 x looting rolls, each 1 in max(6 - looting, 2). */
    public static int expBottleRolls(int looting) {
        return 1 + looting * 2;
    }

    public static int expBottleBound(int looting) {
        return Math.max(6 - looting, 2);
    }

    /** Witch wart: 1 in 2 on a Blood Moon, else 1 in 6, then 0 or 1 of them. */
    public static int wartBound(boolean bloodMoon) {
        return bloodMoon ? 2 : 6;
    }

    /** Blood orbs a witch drops on a Blood Moon: 6 to 14, plus 0 to looting. */
    public static int bloodOrbs(int roll9, int looting, int lootRoll) {
        return 6 + roll9 + (looting > 0 ? lootRoll : 0);
    }

    /** Eclipsed witches hop 3 to 5 blocks sideways when hit, one time in four. */
    public static boolean hopsWhenHit(int roll4, boolean eclipsed) {
        return eclipsed && roll4 == 0;
    }
}
