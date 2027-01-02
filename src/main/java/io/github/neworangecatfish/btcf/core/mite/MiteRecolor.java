package io.github.neworangecatfish.btcf.core.mite;

/**
 * Pixel maths of the MITE mob looks. The client makes them at run time from the player's own game textures, so no Mojang art
 * is stored in the mod. Colours are plain 0xAARRGGBB.
 */
public final class MiteRecolor {
    private MiteRecolor() {}

    /** Brightness of a colour, 0 to 255. */
    public static int luminance(int argb) {
        int r = argb >> 16 & 0xFF;
        int g = argb >> 8 & 0xFF;
        int b = argb & 0xFF;
        return (r * 299 + g * 587 + b * 114) / 1000;
    }

    /**
     * Repaints a pixel by its brightness: black at 0, {@code mid} at 128, {@code high} at 255, with {@code alpha} as the new
     * opacity (0 to 255), or its own opacity when {@code alpha} is negative. A fully transparent pixel stays as it is.
     */
    public static int ramp(int argb, int mid, int high, int alpha) {
        int a = argb >>> 24;
        if (a == 0) {
            return argb;
        }
        int l = luminance(argb);
        int from = l < 128 ? 0 : mid;
        int to = l < 128 ? mid : high;
        int t = l < 128 ? l : l - 128;
        int span = l < 128 ? 128 : 127;
        int r = mix(from >> 16 & 0xFF, to >> 16 & 0xFF, t, span);
        int g = mix(from >> 8 & 0xFF, to >> 8 & 0xFF, t, span);
        int b = mix(from & 0xFF, to & 0xFF, t, span);
        return (alpha < 0 ? a : alpha) << 24 | r << 16 | g << 8 | b;
    }

    private static int mix(int from, int to, int t, int span) {
        return from + (to - from) * t / span;
    }
}
