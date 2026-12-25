package io.github.neworangecatfish.btcf.heat.logic;

/**
 * Cook progress of a cauldron or crucible. Progress adds the fire factor each tick. With no fire it resets to 0.
 * Stoked fire keeps a 20 tick cooldown; when the fire drops back to normal the vessel pauses for 20 ticks and
 * then resets. Stoked fire arriving after the cooldown ran out resets progress first. (data/machines.json)
 */
public final class VesselCookState {
    public enum FireUnder { NONE, NORMAL, STOKED }

    private int progress;
    private int cooldown;

    public int progress() { return progress; }
    public int cooldown() { return cooldown; }

    public void load(int progress, int cooldown) {
        this.progress = progress;
        this.cooldown = cooldown;
    }

    public void reset() { progress = 0; cooldown = 0; }

    /**
     * One tick.
     * @param canCook true when a recipe or cook action is possible in the current fire mode; false resets progress
     * @return true when progress reached the needed value this tick (the caller performs the cook; progress resets)
     */
    public boolean tick(FireUnder fire, int fireFactor, boolean canCook) {
        if (fire == FireUnder.NONE) {
            progress = 0;
            cooldown = 0;
            return false;
        }
        if (fire == FireUnder.STOKED) {
            if (cooldown == 0) progress = 0;
            cooldown = HeatMath.STOKED_COOLDOWN_TICKS;
        } else if (cooldown > 0) {
            cooldown--;
            if (cooldown == 0) progress = 0;
            return false; // paused while the stoked cooldown runs
        }
        if (!canCook) {
            progress = 0;
            return false;
        }
        progress += fireFactor;
        if (progress >= HeatMath.VESSEL_PROGRESS_NEEDED) {
            progress = 0;
            return true;
        }
        return false;
    }
}
