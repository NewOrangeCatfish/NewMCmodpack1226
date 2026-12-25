package io.github.neworangecatfish.btcf.core.hardmode;

/**
 * The hardmode warning period (owner, 2026-12-20): lighting the first Nether portal does not start the hardmode at once. The
 * world announces it, and the hardmode (stage 1, Blood Moons, new moon gloom, M.E.A. level 1) begins a few days later. Times
 * are overworld day time ticks (they jump when players sleep, so a slept day counts). Pure Java.
 */
public final class HardmodeRules {
    private HardmodeRules() {}

    public static final long DAY = 24000L;
    /** Default number of days between the first lit portal and the hardmode. */
    public static final int DEFAULT_GRACE_DAYS = 3;

    /** Day time at which the hardmode begins, for a portal lit at {@code dayTimeNow}. */
    public static long startAt(long dayTimeNow, int graceDays) {
        return dayTimeNow + Math.max(0, graceDays) * DAY;
    }

    /** Whether a countdown exists ({@code hardmodeAt} is -1 when no portal was lit yet) and has run out. */
    public static boolean due(long hardmodeAt, long dayTimeNow) {
        return hardmodeAt >= 0 && dayTimeNow >= hardmodeAt;
    }

    /** Whole days left, rounded up: 3 right after lighting, 1 for the last day, 0 when due or no countdown. */
    public static int daysLeft(long hardmodeAt, long dayTimeNow) {
        if (hardmodeAt < 0 || dayTimeNow >= hardmodeAt) {
            return 0;
        }
        return (int) ((hardmodeAt - dayTimeNow + DAY - 1) / DAY);
    }

    /** The chat warning for a number of days left, or null for none. */
    public static String warning(int daysLeft) {
        if (daysLeft <= 0) {
            return null;
        }
        return daysLeft == 1
                ? "The Nether is open. The hardmode begins in 1 day. Prepare."
                : "The Nether is open. The hardmode begins in " + daysLeft + " days. Prepare.";
    }

    /** What the HUD shows during the countdown, or null. */
    public static String hudLine(int daysLeft) {
        if (daysLeft <= 0) {
            return null;
        }
        return "Hardmode in " + daysLeft + (daysLeft == 1 ? " Day" : " Days");
    }
}
