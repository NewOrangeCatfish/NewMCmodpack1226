package io.github.neworangecatfish.oat.startup;

/**
 * The largest width and the largest height that is still free anywhere inside one space of the texture stitcher. The two may
 * come from different gaps, so they only say for certain that something bigger does not fit.
 */
public interface Room {
    int oat$roomWidth();

    int oat$roomHeight();
}
