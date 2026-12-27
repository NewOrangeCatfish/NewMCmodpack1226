package io.github.neworangecatfish.oat.base;

import java.util.Arrays;

/** The last N durations, in nanoseconds. No Minecraft classes. */
public final class Samples {
    private final long[] values;
    private int next;
    private int size;

    public Samples(int capacity) {
        values = new long[capacity];
    }

    public synchronized void add(long value) {
        values[next] = value;
        next = (next + 1) % values.length;
        size = Math.min(size + 1, values.length);
    }

    public synchronized void clear() {
        next = 0;
        size = 0;
    }

    public synchronized Summary summary() {
        long[] v = Arrays.copyOf(values, size);
        Arrays.sort(v);
        if (v.length == 0) {
            return new Summary(0, 0, 0, 0, 0, 0);
        }
        double sum = 0;
        for (long x : v) {
            sum += x;
        }
        return new Summary(v.length, sum / v.length, at(v, 0.50), at(v, 0.95), at(v, 0.99), v[v.length - 1]);
    }

    private static long at(long[] sorted, double share) {
        return sorted[Math.min(sorted.length - 1, (int) (sorted.length * share))];
    }

    public record Summary(int count, double avg, long p50, long p95, long p99, long max) {
        /** For example "avg 26.1 p95 40.2 p99 52.0 max 80.5 ms". */
        public String millis() {
            return String.format(java.util.Locale.ROOT, "avg %.1f p95 %.1f p99 %.1f max %.1f ms",
                    avg / 1e6, p95 / 1e6, p99 / 1e6, max / 1e6);
        }
    }
}
