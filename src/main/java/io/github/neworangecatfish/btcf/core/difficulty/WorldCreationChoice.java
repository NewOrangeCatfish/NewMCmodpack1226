package io.github.neworangecatfish.btcf.core.difficulty;

import java.util.ArrayList;
import java.util.List;

/**
 * The difficulty mode picked on the create-world screen, kept until the new world's data is made (the integrated
 * server runs in the same JVM, so a static hand-over works). Pure Java: the screen button is in the client package,
 * {@code DifficultyData} reads the choice. A choice expires after {@link #EXPIRY_NANOS} so a cancelled screen can not
 * leak into a world made much later.
 */
public final class WorldCreationChoice {
    public static final long EXPIRY_NANOS = 5L * 60L * 1_000_000_000L;

    private static String pending;
    private static long pendingAt;

    private WorldCreationChoice() {}

    /** Modes a player can pick for a new world: all but the restricted (locked) one. */
    public static List<DifficultyMode> selectable(DifficultyModes modes) {
        List<DifficultyMode> out = new ArrayList<>();
        for (DifficultyMode m : modes.all()) {
            if (!m.getBool(DifficultyMode.IS_RESTRICTED)) {
                out.add(m);
            }
        }
        return out;
    }

    /** The mode after {@code current} in {@code list}, wrapping; the first one when {@code current} is not in the list. */
    public static DifficultyMode next(List<DifficultyMode> list, DifficultyMode current) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(current.id())) {
                return list.get((i + 1) % list.size());
            }
        }
        return list.get(0);
    }

    public static synchronized void set(DifficultyMode mode, long nowNanos) {
        pending = mode.id();
        pendingAt = nowNanos;
    }

    /** The picked mode id, or null when none was picked or it expired. Does not clear it. */
    public static synchronized String peek(long nowNanos) {
        return pending != null && nowNanos - pendingAt <= EXPIRY_NANOS ? pending : null;
    }

    /** The picked mode id (cleared by this call), or null. */
    public static synchronized String consume(long nowNanos) {
        String p = peek(nowNanos);
        pending = null;
        return p;
    }

    /** Drop any choice (tests). */
    public static synchronized void clear() {
        pending = null;
    }
}
