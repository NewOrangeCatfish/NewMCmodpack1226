package io.github.neworangecatfish.oat.drawing;

import org.joml.Vector3f;

/**
 * The order of see-through faces, farthest first, as the game works it out every frame for the flat items in view. The
 * game compares pairs of faces; this counts them into place by their distance. Same order, including which of two equally
 * far faces comes first.
 */
public final class QuadOrder {
    /** Set by the client check to compare against the game's own order. */
    public static boolean paused;
    /** Sorts done by counting since the start. */
    public static long used;
    /** Below this many faces the game's own sort is as quick. */
    public static final int SMALLEST = 64;
    private static final Vector3f ORIGIN = new Vector3f();

    private QuadOrder() {}

    /** Face numbers, farthest from the eye first. */
    public static int[] farthestFirst(Vector3f[] centres) {
        used++;
        float[] distance = new float[centres.length];
        for (int i = 0; i < centres.length; i++) {
            // the game's own measure, so that the numbers are the same to the last bit
            distance[i] = ORIGIN.distanceSquared(centres[i]);
        }
        return descending(distance);
    }

    /** Indexes of {@code values}, largest first in the order of {@link Float#compare}; equal values keep their order. */
    public static int[] descending(float[] values) {
        int n = values.length;
        int[] keys = new int[n];
        int[] order = new int[n];
        int[][] counts = new int[4][256];
        for (int i = 0; i < n; i++) {
            int bits = Float.floatToIntBits(values[i]);
            // as a number without sign: smaller exactly when the value is larger
            int key = ~(bits ^ ((bits >> 31) & 0x7fffffff)) ^ 0x80000000;
            keys[i] = key;
            order[i] = i;
            counts[0][key & 255]++;
            counts[1][(key >>> 8) & 255]++;
            counts[2][(key >>> 16) & 255]++;
            counts[3][key >>> 24]++;
        }
        int[] spareKeys = new int[n];
        int[] spareOrder = new int[n];
        for (int pass = 0; pass < 4; pass++) {
            int shift = pass * 8;
            int[] count = counts[pass];
            if (n == 0 || count[(keys[0] >>> shift) & 255] == n) {
                continue; // all alike in this byte: nothing would move
            }
            int at = 0;
            for (int b = 0; b < 256; b++) {
                int here = count[b];
                count[b] = at;
                at += here;
            }
            for (int i = 0; i < n; i++) {
                int to = count[(keys[i] >>> shift) & 255]++;
                spareKeys[to] = keys[i];
                spareOrder[to] = order[i];
            }
            int[] swap = keys;
            keys = spareKeys;
            spareKeys = swap;
            swap = order;
            order = spareOrder;
            spareOrder = swap;
        }
        return order;
    }
}
