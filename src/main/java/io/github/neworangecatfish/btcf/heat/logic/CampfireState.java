package io.github.neworangecatfish.btcf.heat.logic;

/**
 * Burn state of a BTW campfire. Levels: 0 unlit or smouldering, 1 small, 2 medium, 3 large (blaze).
 * Burn time falls by 1 per tick (2 at large). Large starts above 4800 and stays large until burn time is below 2400.
 * Small while less than 200 ticks since lit or less than 400 burn time is left. At 0 it smoulders for 6000 ticks.
 */
public final class CampfireState {
    public static final int WARMUP_TICKS = 200;
    public static final int SMALL_BELOW = 400;
    public static final int BLAZE_ABOVE = 4800;
    public static final int BLAZE_BELOW = 2400;
    public static final int SMOULDER_TICKS = 6000;
    public static final int COOK_TICKS = 2400; // BTW 4800, halved on purpose (grind cut, owner 2026-12-20)
    public static final int FOOD_BURN_TICKS = 1200;

    private boolean lit;
    private int burn;
    private int sinceLit;
    private int smoulder;
    private int level;

    public boolean lit() { return lit; }
    public int burn() { return burn; }
    public int sinceLit() { return sinceLit; }
    public int smoulder() { return smoulder; }
    public int level() { return level; }

    public void load(boolean lit, int burn, int sinceLit, int smoulder) {
        this.lit = lit;
        this.burn = burn;
        this.sinceLit = sinceLit;
        this.smoulder = smoulder;
        this.level = computeLevel();
    }

    /** Light the fire. BTW sets the burn time to 3200 whenever it is first lit. */
    public void ignite() {
        burn = HeatMath.CAMPFIRE_START_BURN;
        lit = true;
        sinceLit = 0;
        smoulder = 0;
        level = computeLevel();
    }

    /** Add fuel burn ticks (already multiplied); capped at 6000. A smouldering fire is relit by new fuel. */
    public void addFuel(int ticks) {
        burn = Math.min(HeatMath.CAMPFIRE_MAX_BURN, burn + ticks);
        if (!lit && smoulder > 0) {
            lit = true;
            sinceLit = 0;
            smoulder = 0;
        }
        level = computeLevel();
    }

    /** Put the fire out. Rain does it without smouldering, burning out smoulders (6000 ticks). */
    public void extinguish(boolean smoulders) {
        if (lit && smoulders) smoulder = SMOULDER_TICKS;
        lit = false;
        level = 0;
    }

    public void extinguish() { extinguish(true); }

    /** Rain: neither flames nor embers are left. */
    public void douse() {
        extinguish(false);
        smoulder = 0;
    }

    private int computeLevel() {
        if (!lit || burn <= 0) return 0;
        if (sinceLit < WARMUP_TICKS) return 1; // warming up (inferred: warm-up wins over blaze)
        if (burn > BLAZE_ABOVE) return 3;
        if (level == 3 && burn > BLAZE_BELOW) return 3;
        if (burn < SMALL_BELOW) return 1;
        return 2;
    }

    /** One tick. Returns the new level. */
    public int tick() {
        if (lit) {
            burn -= (level == 3) ? 2 : 1;
            sinceLit++;
            if (burn <= 0) {
                burn = 0;
                lit = false;
                smoulder = SMOULDER_TICKS;
            }
        } else if (smoulder > 0) {
            smoulder--;
        }
        level = computeLevel();
        return level;
    }

    public boolean canCook() { return level >= 2; }
}
