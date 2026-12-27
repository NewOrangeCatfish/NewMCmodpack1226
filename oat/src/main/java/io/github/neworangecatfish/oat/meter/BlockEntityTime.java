package io.github.neworangecatfish.oat.meter;

/** Server time spent ticking block entities, added up until someone takes it. Server thread only. */
public final class BlockEntityTime {
    private static long started;
    private static long nanos;

    private BlockEntityTime() {}

    public static void begin() {
        started = System.nanoTime();
    }

    public static void end() {
        if (started != 0) {
            nanos += System.nanoTime() - started;
            started = 0;
        }
    }

    /** The time since the last call, in nanoseconds. */
    public static long take() {
        long taken = nanos;
        nanos = 0;
        return taken;
    }
}
