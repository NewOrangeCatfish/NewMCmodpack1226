package io.github.neworangecatfish.btcf.core.endfight;

/**
 * Nightmare Mode's rules for the End dragon, as numbers (docs/NIGHTMARE_DATA.md "End fight", read from the NM 1.1.6
 * source and measured in the owner's recorder run). Pure functions so they are unit tested; the wiring is
 * {@code endfight/EmperorEvents}.
 */
public final class EmperorRules {
    private EmperorRules() {
    }

    /** Ticks between fireballs while the dragon has a player in reach (buffed difficulty). */
    public static final int FIREBALL_EVERY = 25;
    /** A hit above this counts as {@code CAP + excess / 6}. */
    public static final float HIT_CAP = 20f;

    public enum Rider { NONE, WITHER_SKELETON, CHARGED_CREEPER, DIRE_WOLF, TNT, WITCH }

    /** One hit: above 20 the excess counts a sixth. */
    public static float capHit(float damage) {
        return damage > HIT_CAP ? HIT_CAP + (damage - HIT_CAP) / 6f : damage;
    }

    /** What rides the fireball: 20% wither skeleton, 20% charged creeper, 10% dire wolf, 10% TNT, 3% witch, 37% nothing. {@code roll} is in [0, 1). */
    public static Rider rider(float roll) {
        if (roll < 0.20f) {
            return Rider.WITHER_SKELETON;
        }
        if (roll < 0.40f) {
            return Rider.CHARGED_CREEPER;
        }
        if (roll < 0.50f) {
            return Rider.DIRE_WOLF;
        }
        if (roll < 0.60f) {
            return Rider.TNT;
        }
        if (roll < 0.63f) {
            return Rider.WITCH;
        }
        return Rider.NONE;
    }

    /** Magic damage of the lightning that strikes a player who breaks a crystal: {@code 2 x stage + rand(0..3) + 3}. */
    public static float crystalLightningDamage(int stage, int rand0to3) {
        return 2f * stage + rand0to3 + 3f;
    }

    /** Steel armor points against it: boots 1, leggings 3, chestplate 5, plate helmet or Ender Spectacles 1. */
    public static int steelPoints(boolean boots, boolean leggings, boolean chestplate, boolean helmetOrSpectacles) {
        return (boots ? 1 : 0) + (leggings ? 3 : 0) + (chestplate ? 5 : 0) + (helmetOrSpectacles ? 1 : 0);
    }

    public static int slownessTicks(int s) {
        return Math.max(0, 110 - 10 * s);
    }

    /** Slowness level (0 = I). The NM number is {@code max(10 - s/2 - stage, 0)}. */
    public static int slownessLevel(int s, int stage) {
        return Math.max(10 - s / 2 - stage, 0);
    }

    public static int fatigueTicks(int s) {
        return Math.max(0, 800 - 79 * s);
    }

    /** Nausea and blindness. */
    public static int dazeTicks(int s) {
        return Math.max(0, 260 - 25 * s);
    }

    public static int weaknessTicks(int s) {
        return Math.max(0, 800 - 75 * s);
    }
}
