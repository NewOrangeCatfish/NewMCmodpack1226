package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * The action hunger costs Nightmare Mode changes. Numbers read from Nightmare Mode 1.1.6 (MIT):
 * {@code EntityPlayerMixin} (jump, sprint jump, punch) and {@code HandCrankBlockMixin}. They replace BTW's
 * base costs, so the difficulty's intensive-action multiplier still applies to the jumps and the crank.
 * Damage costs are in {@link DamageHunger}. Under NITE the whole cost is also scaled by the food pool, which
 * {@link NiteRules#exhaustionScale} does for every exhaustion. Pure Java.
 */
public final class NightmareHunger {
    private NightmareHunger() {}

    /** The hand crank costs three times BTW's 1.0. */
    public static final float HAND_CRANK_FACTOR = 3.0F;

    /** BTW 0.2. */
    public static float jump(boolean noHit, boolean nite, boolean bloodmare) {
        if (noHit) {
            return 0.09F;
        }
        if (nite) {
            return 0.2F;
        }
        return bloodmare ? 0.15F : 0.17F;
    }

    /** BTW 1.0. */
    public static float sprintJump(boolean noHit, boolean nite, boolean bloodmare) {
        if (noHit) {
            return 0.2F;
        }
        if (nite) {
            return 0.75F;
        }
        return bloodmare ? 0.5F : 0.75F;
    }

    /** A landed melee hit, BTW 0.3. */
    public static float attack(boolean noHit, boolean nite, boolean bloodmare) {
        if (noHit) {
            return 0.1F;
        }
        if (nite) {
            return 0.2F;
        }
        return bloodmare ? 0.15F : 0.2F;
    }
}
