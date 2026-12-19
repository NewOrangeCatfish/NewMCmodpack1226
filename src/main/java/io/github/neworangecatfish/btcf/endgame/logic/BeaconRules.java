package io.github.neworangecatfish.btcf.endgame.logic;

import java.util.function.IntPredicate;

/**
 * Pure rules of the BTW beacons (numbers from data/player-systems.json, evidence tag (read) unless noted):
 * pyramid levels, effect ranges, respawn beacon range, ender antenna and blight chances, magnetic field strength.
 * No Minecraft types, so JUnit can test it.
 */
public final class BeaconRules {
    private BeaconRules() {}

    public static final int MAX_LEVEL = 4;
    /** The beacon re-checks its pyramid every 80 ticks (plus a per-block offset). */
    public static final int UPDATE_INTERVAL = 80;
    /** Half side of the square (x and z) an ambient effect covers, indexed by pyramid level. */
    public static final int[] RANGE_PER_LEVEL = {0, 20, 40, 80, 160};
    public static final int DEFAULT_COOLDOWN_TICKS = 80;
    public static final int DEFAULT_EFFECT_DURATION = 180;
    public static final int[] BLIGHT_RANGE = {0, 8, 16, 32, 64};
    public static final int BLIGHT_ROLL = 10000;
    public static final int[] ENDER_SPAWN_RANGE = {0, 8, 16, 32, 64};
    public static final int[] ENDER_SPAWN_CHANCE = {0, 1, 8, 27, 64};
    public static final int ENDER_SPAWN_ROLL = 1200;
    public static final int COMPANION_ROLL = 5000;
    public static final int COMPANION_MIN_LEVEL = 4;
    public static final double[] MAGNETIC_FIELD_STRENGTH = {0.0, 1.0, 8.0, 27.0, 64.0, 125.0, 216.0, 343.0, 4096.0};
    public static final double[] MAGNETIC_MAX_RANGE_SQ = {0.0, 100.0, 400.0, 1600.0, 6400.0, 25600.0, 102400.0, 409600.0, Double.POSITIVE_INFINITY};

    /** Highest consecutive valid level 0 to 4: level n counts only when levels 1..n are all valid (BTW stops at the first gap). */
    public static int pyramidLevel(IntPredicate levelValid) {
        int level = 0;
        for (int i = 1; i <= MAX_LEVEL && levelValid.test(i); i++) level = i;
        return level;
    }

    /** Layer for pyramid level n is a (2n+1) square n blocks below the beacon. True when (dx,dz) is inside it. */
    public static boolean insideLayer(int level, int dx, int dz) {
        return Math.abs(dx) <= level && Math.abs(dz) <= level;
    }

    public static boolean inRange(int pyramidLevel, int dx, int dz) {
        if (pyramidLevel < 1) return false;
        int r = RANGE_PER_LEVEL[Math.min(pyramidLevel, MAX_LEVEL)];
        return Math.abs(dx) <= r && Math.abs(dz) <= r;
    }

    /** Magnetic field level a beacon contributes: the power level, or twice that for the iron and steel beacons. */
    public static int magneticFieldLevel(int pyramidLevel, boolean doubled) {
        return Math.min(pyramidLevel * (doubled ? 2 : 1), MAGNETIC_FIELD_STRENGTH.length - 1);
    }

    /** Field strength a point of the given field level has at squared distance d2, or -1 beyond its range (with noise). */
    public static double magneticStrength(int fieldLevel, double distanceSq) {
        if (fieldLevel < 1 || distanceSq > MAGNETIC_MAX_RANGE_SQ[fieldLevel]) return -1.0;
        return MAGNETIC_FIELD_STRENGTH[fieldLevel] / distanceSq;
    }

    // ---- respawn beacon ----

    public enum RespawnResult { VALID, MISSING, OUT_OF_RANGE, OBSTRUCTED, WRONG_DIMENSION }

    /**
     * Range check of the respawn beacon. {@code levels} is the pyramid level of the bound beacon (0 = it is gone or
     * not a working spawn-anchor beacon); dx, dz are the distances from the death position on each axis.
     * Level 1: 160 blocks on each axis, level 2: 2000, level 3: any distance in the same dimension, level 4: anywhere.
     */
    public static RespawnResult checkRespawn(int levels, boolean sameDimension, long dx, long dz) {
        if (levels < 1) return RespawnResult.MISSING;
        if (levels >= 4) return RespawnResult.VALID;
        if (!sameDimension) return RespawnResult.WRONG_DIMENSION;
        if (levels == 3) return RespawnResult.VALID;
        long limit = levels == 1 ? 160 : 2000;
        return Math.abs(dx) <= limit && Math.abs(dz) <= limit ? RespawnResult.VALID : RespawnResult.OUT_OF_RANGE;
    }
}
