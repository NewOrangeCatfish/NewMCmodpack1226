package io.github.neworangecatfish.btcf.core.diag;

/**
 * The bookkeeping behind the freeze report: the server thread says when a tick starts and ends, another thread asks
 * now and then whether the running tick has taken too long. Times are {@link System#nanoTime()} values.
 */
public final class StallWatch {
    private final long limitNanos;
    private volatile boolean running;
    private volatile long began;
    private volatile boolean reported;

    public StallWatch(long limitNanos) {
        this.limitNanos = limitNanos;
    }

    public void tickStarted(long now) {
        began = now;
        reported = false;
        running = true;
    }

    /** How long the tick took if it had been reported as a freeze, else 0. */
    public long tickEnded(long now) {
        running = false;
        return reported ? now - began : 0;
    }

    /** True once for each tick that is still running past the limit. */
    public boolean shouldReport(long now) {
        if (!running || reported || now - began < limitNanos) {
            return false;
        }
        reported = true;
        return true;
    }
}
