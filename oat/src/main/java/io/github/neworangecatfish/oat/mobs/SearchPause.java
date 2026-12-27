package io.github.neworangecatfish.oat.mobs;

/** A goal selector that can be told not to start searching goals this tick. See {@link FarThink}. */
public interface SearchPause {
    int NONE = 0;
    /** The target selector: every goal in it is a search for someone. */
    int ALL = 1;
    /** The other selector: only running away is a search. */
    int AVOID = 2;

    void oat$pause(int what);

    int oat$paused();
}
