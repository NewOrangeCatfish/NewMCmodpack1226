package io.github.neworangecatfish.oat.drawing;

/**
 * The per-frame limit on chunk rebuilding. Two jobs run on the drawing thread: handing finished meshes to the graphics card
 * and copying the blocks of changed sections for the builder threads. Both share one time window per frame. Render thread.
 */
public final class ChunkRebuilds {
    private static final RebuildBudget UPLOADS = new RebuildBudget(8);
    private static final RebuildBudget COPIES = new RebuildBudget(4);
    private static boolean builtNow;
    private static int postponed;
    private static int waitingUploads;

    private ChunkRebuilds() {}

    /** A section was rebuilt at once on the drawing thread this frame: its mesh must reach the screen this frame too. */
    public static void builtNow() {
        builtNow = true;
    }

    public static void upload(UploadQueue queue) {
        long limit = DrawingConfig.rebuildNanos();
        long now = System.nanoTime();
        UPLOADS.start(now, builtNow ? 0 : limit);
        COPIES.start(now, limit);
        builtNow = false;
        postponed = 0;
        waitingUploads = queue.oat$upload(UPLOADS);
    }

    public static boolean mayCopy() {
        if (COPIES.take(System.nanoTime())) {
            return true;
        }
        postponed++;
        return false;
    }

    public static int postponed() {
        return postponed;
    }

    public static int waitingUploads() {
        return waitingUploads;
    }
}
