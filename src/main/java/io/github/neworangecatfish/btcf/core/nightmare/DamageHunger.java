package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode (1.1.6, MIT) changes how much a hit drains the hunger bar: the source sets {@code hungerDamage} on a few damage
 * sources (NMInitializer.miscInit). Numbers are food exhaustion added when the player takes the damage. Pure logic.
 */
public final class DamageHunger {
    private DamageHunger() {}

    public static final float GLOOM = 0.3F;
    public static final float SAW = 0.5F;
    public static final float FALL = 0.1F;
    public static final float GENERIC = 0.2F;
    public static final float ON_FIRE = 0.02F;
    /** A squid on the head biting (BTW: nothing). */
    public static final float HEAD_CRAB = 0.1F;

    /** Exhaustion Nightmare Mode wants for a damage type id ({@code minecraft:fall}, {@code btcf:gloom}...), 0 when it changes nothing. */
    public static float drain(String damageTypeId) {
        return switch (damageTypeId) {
            case "btcf:gloom" -> GLOOM;
            case "btcf:saw" -> SAW;
            case "minecraft:fall" -> FALL;
            case "minecraft:generic" -> GENERIC;
            case "minecraft:on_fire" -> ON_FIRE;
            case "btcf:head_crab" -> HEAD_CRAB;
            default -> 0.0F;
        };
    }

    /** What to add on top of what was already charged for the hit (the type's own exhaustion, tripled as in BTW). */
    public static float extra(String damageTypeId, float alreadyCharged) {
        return Math.max(0.0F, drain(damageTypeId) - alreadyCharged);
    }
}
