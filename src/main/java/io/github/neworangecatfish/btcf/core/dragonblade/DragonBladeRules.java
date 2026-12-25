package io.github.neworangecatfish.btcf.core.dragonblade;

/**
 * Numbers of the element dragon bone blades and the Storm Capacitor (owner, 2026-12-25: a new bone blade per element,
 * optional for the End fight). All numbers are first picks for the owner's playtest, none come from BTW. (inferred)
 */
public final class DragonBladeRules {
    private DragonBladeRules() {}

    /** Damage multiplier against the dragons a blade's element counters. */
    public static final float WEAK_BONUS = 1.5F;
    /** Attack damage shown on the item: the same as BTW's soulforged steel sword. */
    public static final int ATTACK_DAMAGE = 8;
    public static final float ATTACK_SPEED = -2.4F;
    /** Durability: the same as a diamond sword. */
    public static final int USES = 1561;
    /** Spark charges a Storm Capacitor holds. */
    public static final int CAPACITOR_MAX = 16;

    public static float damage(float amount, boolean weak) {
        return weak ? amount * WEAK_BONUS : amount;
    }

    /** Charges after one lightning strike. */
    public static int afterStrike(int stored) {
        return Math.min(CAPACITOR_MAX, stored + 1);
    }
}
