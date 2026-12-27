package io.github.neworangecatfish.oat.mobs;

/** A goal selector that can be told not to start searches for someone this tick. See {@link FarThink}. */
public interface SearchPause {
    void oat$pause(boolean searches);

    boolean oat$paused();
}
