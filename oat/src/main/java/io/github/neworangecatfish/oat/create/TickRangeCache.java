package io.github.neworangecatfish.oat.create;

import java.util.function.LongPredicate;

/**
 * Remembers, during one pass over the ticking block entities, which chunks are within ticking range. The game looks that up
 * again for every single machine, though the answer is per chunk. Everything is forgotten when a pass begins and when the
 * game changes any chunk's ticking level.
 */
public final class TickRangeCache {
    private static final int SIZE = 256;
    private static int epoch = 1;

    private final long[] chunks = new long[SIZE];
    private final int[] epochs = new int[SIZE];
    private final boolean[] answers = new boolean[SIZE];

    /** Makes every remembered answer stale. */
    public static void forget() {
        epoch++;
    }

    public boolean test(long chunk, LongPredicate game) {
        int i = (int) (chunk & 15) | (int) (chunk >>> 32 & 15) << 4;
        if (epochs[i] == epoch && chunks[i] == chunk) {
            return answers[i];
        }
        boolean answer = game.test(chunk);
        chunks[i] = chunk;
        epochs[i] = epoch;
        answers[i] = answer;
        return answer;
    }
}
