package io.github.neworangecatfish.btcf.core.hunger;

/**
 * What actions cost in exhaustion where BTW differs from vanilla 1.20.1. Numbers read from BTW CE 3.1.1
 * (CC BY 4.0): {@code PlayerEntity} movement stats, {@code attack}, {@code DamageSource.getExhaustion} and
 * the Hunger status effect. Jump, block harvest, the 600-tick drain and item uses live with their own events.
 * Pure Java; all methods give the BTW total, or the amount to add on top of what vanilla already charged.
 */
public final class ExhaustionRules {
    /** Per block moved on foot (walking or sneaking). Vanilla charges nothing. */
    public static final float WALK_PER_BLOCK = 0.01f;
    /** Per block sprinted, before the mode's intensive-action multiplier. Vanilla charges the same 0.1. */
    public static final float SPRINT_PER_BLOCK = 0.1f;
    /** Per block swum or dived. */
    public static final float SWIM_PER_BLOCK = 0.015f;
    /** Per tick of moving upwards in water off the ground, before the multiplier. */
    public static final float SWIM_UP_PER_TICK = 0.025f;
    /** A landed melee hit. */
    public static final float ATTACK = 0.3f;
    /** BTW's armor-affected damage costs 0.3; vanilla 1.20.1 damage types cost 0.1. */
    public static final float DAMAGE_FACTOR = 3f;
    /** Food poisoning (the Hunger effect), per tick and level. */
    public static final float HUNGER_EFFECT_PER_TICK = 0.025f;
    public static final float VANILLA_HUNGER_EFFECT_PER_TICK = 0.005f;
    private static final float VANILLA_SWIM_PER_BLOCK = 0.01f;

    /** How a player moved, the same split vanilla and BTW use. */
    public enum Move {
        /** Swimming pose or head under water: distance counts in three dimensions. */
        SUBMERGED,
        /** In water, head out: horizontal distance. */
        SURFACE,
        SPRINT,
        /** On foot, standing or sneaking. */
        WALK
    }

    /** The exhaustion to add on top of vanilla's own charge for {@code blocks} moved. May be negative. */
    public static float movementExtra(Move move, float blocks, double intensiveMultiplier) {
        return switch (move) {
            case SUBMERGED, SURFACE -> (SWIM_PER_BLOCK - VANILLA_SWIM_PER_BLOCK) * blocks;
            case SPRINT -> (float) (SPRINT_PER_BLOCK * (intensiveMultiplier - 1.0)) * blocks;
            case WALK -> WALK_PER_BLOCK * blocks;
        };
    }

    public static float swimUp(double intensiveMultiplier) {
        return (float) (SWIM_UP_PER_TICK * intensiveMultiplier);
    }

    public static float damageExtra(float vanillaCost) {
        return vanillaCost * (DAMAGE_FACTOR - 1f);
    }

    public static float hungerEffectExtra(int amplifier) {
        return (HUNGER_EFFECT_PER_TICK - VANILLA_HUNGER_EFFECT_PER_TICK) * (amplifier + 1);
    }

    private ExhaustionRules() {}
}
