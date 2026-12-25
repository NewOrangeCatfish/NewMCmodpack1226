package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Cancer Mode's corrupted terrain: what happens to the terrain noise (Nightmare Mode 1.1.6, MIT, NoiseGeneratorOctavesMixin;
 * new code). The source works on the raw 1.6 noise arrays, where terrain density is noise / 512; here the 1.20 terrain noise is
 * scaled into those units, changed the same way and scaled back. Pure logic.
 */
public final class CancerTerrain {
    private CancerTerrain() {}

    /** 1.6 raw noise units for one unit of the 1.20 blended terrain noise (which is raw / 512 / 128). */
    public static final double RAW_PER_UNIT = 512.0 * 128.0;
    /** Past this the terrain is all stone or all air anyway. */
    public static final double LIMIT = 4.0;

    /** The corrupted value: {@code roll} from 0 to 99 picks the kind, {@code chaos} from 0 to 1 is the chaos kind's own draw. */
    public static double warp(double value, int roll, boolean intense, double chaos) {
        int base = intense ? 79 : 90;
        int mult = intense ? 3 : 1;
        double raw = value * RAW_PER_UNIT;
        double out;
        if (roll < base) {
            out = raw * 3;
        } else if (roll < base + 2 * mult) {
            out = Math.pow(Math.abs(raw) * 1.1 * mult, 1.35) * (raw > 0 ? 1 : -1) * 6 * mult;
            if (out > 80) {
                out = 80 + (out - 80) * 0.5;
            }
        } else if (roll < base + 5 * mult) {
            out = raw * (1 + chaos * 1.15) * 3 * mult;
        } else if (roll < base + 7 * mult) {
            out = Math.tan(raw * 0.4) * 7 * mult;
        } else {
            out = Math.sin(raw * 10) * 10 * mult;
        }
        return Math.max(-LIMIT, Math.min(LIMIT, out / RAW_PER_UNIT));
    }

    /** A fixed pseudo random number for a spot, so that a chunk always comes out the same while the game runs. */
    public static long mix(long x, long y, long z) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }

    /**
     * The terrain noise at a block, corrupted. Normally one kind is drawn for a whole chunk (the source draws one per noise
     * array); with intense corruption every sample draws its own.
     */
    public static double at(double value, int x, int y, int z, boolean intense) {
        long h = intense ? mix(x, y, z) : mix(x >> 4, 0, z >> 4);
        int roll = (int) Math.floorMod(h, 100L);
        double chaos = (mix(x, y, z) >>> 40) / (double) (1L << 24);
        return warp(value, roll, intense, chaos);
    }
}
