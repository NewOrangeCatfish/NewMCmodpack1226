package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Numbers of the Nightmare Mode challenge toggles Real Time, Magic Monsters and No Skybases (read from Nightmare Mode 1.1.6 by
 * elmi2305, MIT; new code).
 */
public final class ToggleRules {
    private ToggleRules() {
    }

    /** Real Time: the clock moves on only every 36th tick, so a day lasts 36 times longer (12 real hours). */
    public static final int REAL_TIME_DIVISOR = 36;
    /** World time after which Real Time starts hardmode and the endgame. */
    public static final long REAL_TIME_HARDMODE = 47600L;
    public static final long REAL_TIME_ENDGAME = 96000L;
    /** No Skybases: wood blocks check for a fall 4 ticks after a neighbour changed. */
    public static final int FALL_DELAY_TICKS = 4;
    /** Magic Monsters: spawn weights of the added witches (the overworld keeps the vanilla entry). */
    public static final int WITCH_NETHER_WEIGHT = 40;
    public static final int WITCH_END_WEIGHT = 4;

    /** True on the ticks where the clock keeps its step (1 in 36); on the others the extra tick is taken back. */
    public static boolean clockAdvances(int subTick) {
        return subTick % REAL_TIME_DIVISOR == 0;
    }

    /** Which progress milestone Real Time has reached at the given world time: 0 none, 1 hardmode, 2 endgame. */
    public static int realTimeMilestone(long worldTime) {
        return worldTime > REAL_TIME_ENDGAME ? 2 : worldTime > REAL_TIME_HARDMODE ? 1 : 0;
    }

    /** Magic Monsters lets only witches spawn naturally among the hostile mobs. */
    public static boolean magicDenies(boolean isMonster, boolean isWitch) {
        return isMonster && !isWitch;
    }

    /** More Variants: 1 zombie in 32 is a baby that keeps its abilities and tools. */
    /** Ticks between two villager restocks: a full day, or a quarter of it with Fast Villagers. */
    public static long restockPeriod(boolean fast) {
        return fast ? 6000L : 24000L;
    }

    /** A mob spawner in the Nether survives explosions. */
    public static boolean spawnerSurvives(boolean nether, boolean isSpawner) {
        return nether && isSpawner;
    }

    /** Anvil: the cost already on an item counts half. */
    public static int anvilBaseCost(boolean nightmare, int stored) {
        return nightmare ? stored / 2 : stored;
    }

    /** Anvil: the stored cost doubles with no +1 (vanilla doubles and adds 1). */
    public static int anvilNextCost(int cost) {
        return (int) Math.min((long) cost * 2L, Integer.MAX_VALUE);
    }

    public static boolean babyZombie(boolean moreVariants, int roll32) {
        return moreVariants && roll32 == 0;
    }

    /** Whether a bucket gets milk out of a mooshroom: only without Nightmare Mode (a cow gives milk either way). */
    public static boolean mooshroomMilkable(boolean nightmare) {
        return !nightmare;
    }
}
