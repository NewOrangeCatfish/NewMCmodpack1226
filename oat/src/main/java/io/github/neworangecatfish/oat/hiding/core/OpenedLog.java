package io.github.neworangecatfish.oat.hiding.core;

/**
 * Where solid blocks went away lately. A "hidden" answer made before a hole was opened between the eye and the object is
 * worth nothing, so the object is drawn until it has been looked at again. Placing blocks never needs this.
 *
 * <p>Used by the game thread only, except {@link #now()}.
 */
public final class OpenedLog {
    private static final int SIZE = 256;

    private final long[] stamps = new long[SIZE];
    private final int[][] areas = new int[SIZE][6];
    private volatile long now;

    /** The stamp of the latest hole. An answer carries the value from before it was worked out. */
    public long now() {
        return now;
    }

    /** Notes that blocks in this range (both ends inside) may have become see-through. */
    public void add(int x0, int y0, int z0, int x1, int y1, int z1) {
        long next = now + 1;
        int i = (int) (next % SIZE);
        stamps[i] = next;
        int[] a = areas[i];
        a[0] = x0;
        a[1] = y0;
        a[2] = z0;
        a[3] = x1;
        a[4] = y1;
        a[5] = z1;
        now = next;
    }

    /** Whether anything inside the box was opened after {@code stamp}. */
    public boolean openedSince(long stamp, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        long latest = now;
        if (latest - stamp >= SIZE) {
            return true;
        }
        for (long s = latest; s > stamp; s--) {
            int[] a = areas[(int) (s % SIZE)];
            if (a[3] + 1 >= minX && a[0] <= maxX && a[4] + 1 >= minY && a[1] <= maxY && a[5] + 1 >= minZ && a[2] <= maxZ) {
                return true;
            }
        }
        return false;
    }
}
