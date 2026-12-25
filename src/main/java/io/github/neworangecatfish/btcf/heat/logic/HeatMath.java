package io.github.neworangecatfish.btcf.heat.logic;

/**
 * Pure numbers of the BTW heat machines (no Minecraft classes, so plain JUnit can test them).
 * Every constant comes from data/machines.json (BTW CE 3.1.1, CC BY 4.0), written here as our own code.
 */
public final class HeatMath {
    private HeatMath() {}

    // ---- cooking vessels (cauldron, crucible) ----
    public static final int VESSEL_PROGRESS_NEEDED = 4350;
    public static final int FIRE_FACTOR_BASE = 5;
    public static final int FIRE_FACTOR_PER_RING_BLOCK = 3;
    public static final int STOKED_COOLDOWN_TICKS = 20;

    /** Fire factor 5 to 29: 5 plus 3 per heat block in the 8-block ring below the vessel. */
    public static int fireFactor(int ringBlocks) {
        if (ringBlocks < 0 || ringBlocks > 8) throw new IllegalArgumentException("ring 0..8: " + ringBlocks);
        return FIRE_FACTOR_BASE + FIRE_FACTOR_PER_RING_BLOCK * ringBlocks;
    }

    /** Ticks a vessel needs for one cook at a steady fire factor (ceil(4350 / factor)). */
    public static int vesselCookTicks(int fireFactor) {
        return (VESSEL_PROGRESS_NEEDED + fireFactor - 1) / fireFactor;
    }

    // explosion of a vessel that holds explosives when a stoked cook completes
    public static final float EXPLOSION_MIN = 2f;
    public static final float EXPLOSION_MAX = 10f;

    /**
     * Explosion power: 10 * count / 64 for each of hellfire dust, gunpowder and blasting oil; for TNT the power is
     * raised to at least 4 and then grows by 1 per TNT; the sum is clamped to 2..10. Counts are item totals.
     */
    public static float explosionPower(int hellfireDust, int gunpowder, int blastingOil, int tnt) {
        float p = 10f * hellfireDust / 64f + 10f * gunpowder / 64f + 10f * blastingOil / 64f;
        if (tnt > 0) {
            if (p < 4f) p = 4f;
            p += tnt;
        }
        return Math.max(EXPLOSION_MIN, Math.min(EXPLOSION_MAX, p));
    }

    // ---- kiln ----
    public static final int KILN_STEPS = 16;
    public static final int KILN_MULT_CLAY = 4;
    /** BTW has 8; halved on purpose (grind cut, owner 2026-12-20). */
    public static final int KILN_MULT_ORE = 4;

    /** Ticks between kiln steps: 120 * (8 - n) / 8 + 40, n = stoked fire blocks in the ring (0..8). 160 down to 40. */
    public static int kilnStepTicks(int stokedRing) {
        if (stokedRing < 0 || stokedRing > 8) throw new IllegalArgumentException("ring 0..8: " + stokedRing);
        return 120 * (8 - stokedRing) / 8 + 40;
    }

    /** Total kiln time: 16 steps, each base step ticks times the recipe multiplier. */
    public static int kilnTotalTicks(int stokedRing, int multiplier) {
        return KILN_STEPS * kilnStepTicks(stokedRing) * multiplier;
    }

    // ---- furnace changes and brick oven ----
    /** BTW has 2 (fuel burns twice as long); 1 here because cook times are halved too, so items per fuel stay as in BTW. */
    public static final int FURNACE_BURN_MULT = 1;
    public static final int OVEN_BURN_MULT = 4;
    public static final int OVEN_COOK_MULT = 4;
    public static final int OVEN_MAX_FUEL = 7100; // BTW 14200, halved with the burn times
    public static final int OVEN_FUEL_VISUAL_STEP = 800; // BTW 1600, halved with the burn times

    /** Furnace cook time: 200 (BTW 400, halved on purpose) shifted left by the recipe's shift (0 default, 2 bricks, 3 ore chunks). */
    public static int furnaceCookTime(int shift) {
        return 200 << shift;
    }

    public static int furnaceBurnTime(int vanillaBurn) {
        return vanillaBurn * FURNACE_BURN_MULT;
    }

    public static int ovenCookTime(int shift) {
        return furnaceCookTime(shift) * OVEN_COOK_MULT;
    }

    /** Burn time an oven stores for one fuel item: vanilla value times 2 (furnace) times 4 (oven). */
    public static int ovenBurnTime(int vanillaBurn) {
        return vanillaBurn * FURNACE_BURN_MULT * OVEN_BURN_MULT;
    }

    /** Visual fuel level: 0 empty, one more per 1600 ticks stored (rounded up). */
    public static int ovenFuelLevel(int storedFuel) {
        return (storedFuel + OVEN_FUEL_VISUAL_STEP - 1) / OVEN_FUEL_VISUAL_STEP;
    }

    /**
     * How many fuel items an oven takes from a stack: floor(room / burn per item), or one item when the room is
     * smaller than one item but the visual fuel level is 2 or less.
     */
    public static int ovenFuelItemsToTake(int storedFuel, int burnPerItem, int stackSize) {
        if (burnPerItem <= 0 || stackSize <= 0) return 0;
        int room = OVEN_MAX_FUEL - storedFuel;
        int n = room / burnPerItem;
        if (n == 0 && ovenFuelLevel(storedFuel) <= 2) n = 1;
        return Math.min(n, stackSize);
    }

    // ---- campfire ----
    public static final int CAMPFIRE_MAX_BURN = 6000;
    public static final int CAMPFIRE_START_BURN = 3200;
    public static final int CAMPFIRE_FUEL_MULT = 8 * 2;

    /** Burn ticks added by one fuel item: vanilla burn value times 8 times 2, the total capped by the caller. */
    public static int campfireFuelAdd(int vanillaBurn) {
        return vanillaBurn * CAMPFIRE_FUEL_MULT;
    }
}
