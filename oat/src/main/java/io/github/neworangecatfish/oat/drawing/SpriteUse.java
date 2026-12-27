package io.github.neworangecatfish.oat.drawing;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Who uses one animated block texture. No Minecraft classes.
 *
 * <p>The rule is careful on purpose: a texture may stop moving only while nothing but the terrain has ever used it. The
 * moment anything else reads it (an item, a particle, a tank or pipe renderer, a screen, a model that a mod builds once
 * and keeps) it animates from then on, because we cannot tell whether that other user is still showing it. A texture that
 * only the terrain uses animates while a chunk section that holds it is in view.
 */
public final class SpriteUse {
    /** A texture keeps moving this many ticks after it was last in view, so that turning around does not stop and start it. */
    public static final int GRACE_TICKS = 20;

    /** Non-null on a thread while it builds the mesh of one chunk section. */
    private static final ThreadLocal<Set<SpriteUse>> BUILDING = new ThreadLocal<>();
    private static final SpriteUse[] NONE = new SpriteUse[0];

    private volatile boolean usedElsewhere;
    private int lastInView = -GRACE_TICKS - 1;

    /** Call when a chunk section's mesh starts being built on this thread. */
    public static void beginSection() {
        BUILDING.set(new HashSet<>(4));
    }

    /** Ends it and returns the textures that were read while it was built. */
    public static SpriteUse[] endSection() {
        Set<SpriteUse> used = BUILDING.get();
        BUILDING.remove();
        return used == null || used.isEmpty() ? NONE : used.toArray(NONE);
    }

    /**
     * For OAT's own looking at models: what is read while this runs is nobody showing it, so it does not count as a use.
     */
    public static <T> T quietly(Supplier<T> look) {
        Set<SpriteUse> before = BUILDING.get();
        BUILDING.set(new HashSet<>(4));
        try {
            return look.get();
        } finally {
            if (before == null) {
                BUILDING.remove();
            } else {
                BUILDING.set(before);
            }
        }
    }

    /** The texture's place or picture was just read. */
    public void touch() {
        if (usedElsewhere) {
            return;
        }
        Set<SpriteUse> section = BUILDING.get();
        if (section != null) {
            section.add(this);
        } else {
            usedElsewhere = true;
        }
    }

    /** A section that holds this texture is in view in this tick. */
    public void inView(int tick) {
        lastInView = tick;
    }

    public boolean animates(int tick) {
        return usedElsewhere || tick - lastInView <= GRACE_TICKS;
    }
}
