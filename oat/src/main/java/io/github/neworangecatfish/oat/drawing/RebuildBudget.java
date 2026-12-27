package io.github.neworangecatfish.oat.drawing;

/**
 * How much chunk rebuilding one frame may still do. No Minecraft classes. A frame always gets a few pieces done, however
 * slow the computer is, so the world can never stop filling in.
 */
public final class RebuildBudget {
    private final int atLeast;
    private long deadline;
    private int taken;
    private boolean unlimited = true;

    public RebuildBudget(int atLeast) {
        this.atLeast = atLeast;
    }

    /** Starts a frame. {@code nanos} of 0 or less means no limit. */
    public void start(long now, long nanos) {
        unlimited = nanos <= 0;
        deadline = now + nanos;
        taken = 0;
    }

    /** True when one more piece may be done now. */
    public boolean take(long now) {
        if (!unlimited && taken >= atLeast && now - deadline >= 0) {
            return false;
        }
        taken++;
        return true;
    }
}
