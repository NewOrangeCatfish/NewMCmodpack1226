package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode rules for squids (read from Nightmare Mode 1.1.6, {@code BTWSquidEntityMixin}, elmi2305, MIT; new code). Pure Java.
 * {@code p} is the world stage 0 to 3. {@code bonus} is the Buffed Squids multiplier (1, or 2 with the challenge on).
 */
public final class SquidNightmareRules {
    private SquidNightmareRules() {}

    /** Health: 18 before hardmode, then 12 x (stage + 1), times the Buffed Squids bonus and NITE. */
    public static double health(int p, double bonus, double nite) {
        return (p > 0 ? 12.0 * (p + 1) : 18.0) * bonus * nite;
    }

    /** How far a squid looks for a target. During an eclipse 16; below y 40 only 5, below y 50 only 10; else 16, +4 after the Nether, x1.5 when buffed. */
    public static double aggroRange(boolean eclipseNow, double y, int p, boolean buffed, double base) {
        if (eclipseNow) {
            return 16.0;
        }
        if (y < 40) {
            return 5.0;
        }
        if (y < 50) {
            return 10.0;
        }
        return (base + (p > 0 ? 4.0 : 0.0)) * (buffed ? 1.5 : 1.0);
    }

    /** Length of the tentacle (BTW 6): 7 normally, 12 for an eclipsed squid, times the bonus. */
    public static double tentacleLength(boolean eclipsed, double bonus) {
        return (eclipsed ? 12.0 : 7.0) * bonus;
    }

    /** Squared distance up to which a squid starts a tentacle (BTW 36): 64 (8 blocks), 144 eclipsed, times bonus squared. */
    public static double tentacleStartRangeSq(boolean eclipsed, double bonus) {
        return (eclipsed ? 144.0 : 64.0) * bonus * bonus;
    }

    /** Ticks of tentacle cooldown the squid is given when it fires (BTW 100). */
    public static int tentacleCooldown(int p) {
        return 100 - p * 10;
    }

    /** Cooldown ticks taken off each tick: BTW's 1, one more under Nightmare, and from the Wither on 2 x bonus more. */
    public static int cooldownDrain(int p, double bonus) {
        return 2 + (p >= 2 ? (int) (2 * bonus) : 0);
    }

    /** Ticks between squid bites on a head (BTW 40): 11 / bonus. */
    public static int headBitePeriod(double bonus) {
        return (int) (11 / bonus);
    }

    /** Ticks before the first bite after crabbing a head (BTW 40): 15 / bonus. */
    public static int headBiteDelay(double bonus) {
        return (int) (15 / bonus);
    }

    /** A squid on a head blinds the player after this many ticks. */
    public static final int BLIND_AFTER = 100;
    public static final int BLIND_TICKS = 200;

    /** Length of the poison or wither a squid on the head gives (poison in hardmode, wither after). 0 means none. */
    public static int headEffectTicks(int p, double bonus) {
        return p == 0 ? 0 : (int) (120 * bonus);
    }

    /** True: the effect is Wither (stage 2 and 3), false: Poison (stage 1). */
    public static boolean headEffectIsWither(int p) {
        return p >= 2;
    }

    /** Damage a parried tentacle does to the blocking sword: 2 to 7 plus 2 for every recent parry. */
    public static int parryDamage(int roll6, int recentParries) {
        return roll6 + 2 + 2 * recentParries;
    }

    /** Dot product of the look direction with the direction to the squid above which a block parries (0.7). */
    public static final double PARRY_DOT = 0.7;

    /** The squid remembers parries; one is forgotten every 160 ticks. */
    public static final int PARRY_FORGET_TICKS = 160;

    /** Squids hunt from after the Nether regardless of light, and see the player as always in the dark. */
    public static boolean alwaysHostile(int p) {
        return p > 0;
    }

    /** An eclipsed or buffed (bonus 2 or more) squid has no gravity and jumps toward targets above it. */
    public static boolean flies(boolean eclipsed, double bonus) {
        return eclipsed || bonus >= 2;
    }
}
