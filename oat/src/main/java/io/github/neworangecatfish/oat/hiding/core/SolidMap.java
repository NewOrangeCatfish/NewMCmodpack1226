package io.github.neworangecatfish.oat.hiding.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Our own copy of "which blocks are solid", one bit per block, in 16 block cubes. The game thread writes it, the looking
 * thread reads it, so the looking thread never touches the live world. A cube that was not copied yet counts as see-through,
 * and its position is noted so that the game thread copies it next.
 */
public final class SolidMap {
    /** A cube with no solid block in it. */
    private static final long[] NONE = new long[0];

    private final ConcurrentHashMap<Long, long[]> cubes = new ConcurrentHashMap<>();
    private final Set<Long> wanted = ConcurrentHashMap.newKeySet();

    public static long key(int cx, int cy, int cz) {
        return ((long) (cx & 0x3FFFFF) << 42) | ((long) (cz & 0x3FFFFF) << 20) | (cy & 0xFFFFF);
    }

    public static int cubeX(long key) {
        return (int) (key >> 42);
    }

    public static int cubeY(long key) {
        return (int) (key << 44 >> 44);
    }

    public static int cubeZ(long key) {
        return (int) (key << 22 >> 42);
    }

    /** The bit of a block inside its cube. */
    public static int bit(int x, int y, int z) {
        return (y & 15) << 8 | (z & 15) << 4 | (x & 15);
    }

    /** A reader for one thread: it remembers the last cube, as tests look at many blocks next to each other. */
    public WallTest.Solid reader() {
        return new WallTest.Solid() {
            private long lastKey = Long.MIN_VALUE;
            private long[] last;
            private long seen = -1;

            @Override
            public boolean at(int x, int y, int z) {
                long key = key(x >> 4, y >> 4, z >> 4);
                if (key != lastKey || seen != changes) {
                    seen = changes;
                    lastKey = key;
                    last = cubes.get(key);
                    if (last == null) {
                        wanted.add(key);
                    }
                }
                if (last == null || last == NONE) {
                    return false;
                }
                int bit = bit(x, y, z);
                return (last[bit >> 6] >>> (bit & 63) & 1) != 0;
            }
        };
    }

    private volatile long changes;

    /** Stores a copied cube. {@code bits} is 64 longs indexed by {@link #bit}, or null when nothing in it is solid. */
    public void put(long key, long[] bits) {
        cubes.put(key, bits == null ? NONE : bits);
        changes++;
    }

    public long[] get(long key) {
        return cubes.get(key);
    }

    public boolean has(long key) {
        return cubes.containsKey(key);
    }

    public void remove(long key) {
        cubes.remove(key);
        changes++;
    }

    /** Sets one block, if its cube was copied. Returns whether it was solid before. */
    public boolean set(int x, int y, int z, boolean solid) {
        long key = key(x >> 4, y >> 4, z >> 4);
        long[] old = cubes.get(key);
        if (old == null) {
            return false;
        }
        int bit = bit(x, y, z);
        boolean was = old != NONE && (old[bit >> 6] >>> (bit & 63) & 1) != 0;
        if (was != solid) {
            long[] next = old == NONE ? new long[64] : old.clone();
            if (solid) {
                next[bit >> 6] |= 1L << (bit & 63);
            } else {
                next[bit >> 6] &= ~(1L << (bit & 63));
            }
            put(key, next);
        }
        return was;
    }

    /** Cubes the looking thread asked for and did not find. */
    public Set<Long> wanted() {
        return wanted;
    }

    public Set<Long> keys() {
        return cubes.keySet();
    }

    public int size() {
        return cubes.size();
    }

    public void clear() {
        cubes.clear();
        wanted.clear();
        changes++;
    }
}
