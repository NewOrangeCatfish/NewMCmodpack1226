package io.github.neworangecatfish.btcf.item;

import java.util.function.DoubleSupplier;

/**
 * Chance logic of BTW's primitive fire starters (fire plough, bow drill). Pure, so it is unit tested.
 * <p>Every use rolls against the accumulated chance, then raises it by {@code increasePerUse} up to {@code maxChance}.
 * The chance starts at {@code baseChance} (negative, so the first uses never work). It decays by 2.5E-4 per tick
 * after 40 idle ticks, never below the base; a world time that went backwards resets it to the base.
 * A successful light resets the chance to the base. (read: BTW CE FireStarterItemPrimitive)
 */
public final class FireStarterChance {
    public static final float DECAY_PER_TICK = 2.5E-4F;
    public static final long DELAY_BEFORE_DECAY = 40L;

    public final float baseChance;
    public final float maxChance;
    public final float increasePerUse;

    public FireStarterChance(float baseChance, float maxChance, float increasePerUse) {
        this.baseChance = baseChance;
        this.maxChance = maxChance;
        this.increasePerUse = increasePerUse;
    }

    /** Result of one attempt: whether it works, and the state to store on the stack. */
    public record Attempt(boolean success, float accumulated, long lastUse) {}

    /**
     * @param accumulated stored chance, or {@code baseChance} when the stack has none
     * @param lastUse     time of the last use, or 0 when never used
     * @param now         current overworld time in ticks
     */
    public Attempt attempt(float accumulated, long lastUse, long now, DoubleSupplier roll) {
        float chance = accumulated;
        if (lastUse > 0L) {
            if (now > lastUse) {
                long decay = now - lastUse - DELAY_BEFORE_DECAY;
                if (decay > 0L) {
                    chance -= decay * DECAY_PER_TICK;
                    if (chance < baseChance) chance = baseChance;
                }
            } else if (now < lastUse) {
                chance = baseChance;
            }
        }
        boolean success = roll.getAsDouble() <= chance;
        chance += increasePerUse;
        if (chance > maxChance) chance = maxChance;
        return new Attempt(success, chance, now);
    }
}
