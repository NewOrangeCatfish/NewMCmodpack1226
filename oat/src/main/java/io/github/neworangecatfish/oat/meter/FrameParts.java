package io.github.neworangecatfish.oat.meter;

/**
 * Time spent in parts of a frame, added up by the meter mixins and emptied once per frame by the client meter. All on the
 * render thread. Stays at zero when the fix "base.meter" is off.
 */
public final class FrameParts {
    public static final int VISIBILITY = 0;
    public static final int REBUILD = 1;
    public static final int TERRAIN = 2;
    public static final int ENTITIES = 3;
    private static final long[] total = new long[4];
    private static final long[] began = new long[4];

    private FrameParts() {}

    public static void begin(int part) {
        began[part] = System.nanoTime();
    }

    public static void end(int part) {
        total[part] += System.nanoTime() - began[part];
    }

    /** Returns the time of one part since the last call and empties it. */
    public static long take(int part) {
        long t = total[part];
        total[part] = 0;
        return t;
    }
}
