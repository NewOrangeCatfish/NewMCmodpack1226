package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * How mobs look in a solar eclipse, after Nightmare Mode 1.1.6 by elmi2305 (MIT). The source ships repainted copies of Mojang's mob
 * art, which this repo may not hold, so the looks are made again here: each one is a recolour of the picture the player's own game
 * has. Pixels are {@code 0xAARRGGBB}, row by row; see-through pixels stay as they are.
 */
public final class EclipseRecolor {
    private EclipseRecolor() {}

    /** A patch of a skin, in pixels of the usual 64 wide picture. */
    private record Box(int x, int y, int w, int h) {}

    /** The front of a head and the back of the same head: a face is rubbed out by painting the back over it. */
    private record Face(Box front, int backX) {}

    private static final Face BIPED = new Face(new Box(8, 8, 8, 8), 24);
    private static final Face SPIDER = new Face(new Box(40, 12, 8, 8), 56);
    private static final Face GHAST = new Face(new Box(16, 16, 16, 16), 48);
    private static final Face SHEEP = new Face(new Box(8, 8, 6, 6), 22);
    private static final Face SQUID = new Face(new Box(12, 12, 12, 16), 36);

    public enum Look {
        ZOMBIE, SHADOW_ZOMBIE, PIGLIN, SKELETON, FIRE_SKELETON, ICE_SKELETON, ENDER_SKELETON, CREEPER, FIRE_CREEPER, SPIDER_SKIN,
        ENDERMAN, ENDERMAN_EYES, SQUID_SKIN, COW, PIG, SHEEP_SKIN, CHICKEN, GHAST_SKIN, WITCH, BLAZE, HORSE, SLIME_SKIN
    }

    /** Eclipsed slimes by size (size modulo 8): orange, green, blue, purple, dark blue, red, white, black. */
    private static final int[] SLIME_COLOURS = {0xFF9100, 0x26FF00, 0x00A5FF, 0xC509FF, 0x002AFF, 0xFF0C52, 0xFFFFFF, 0x000000};

    /** Frames of the chicken's colour change, there and back. */
    public static final int CHICKEN_FRAMES = 12;

    /** The chicken's frame at an age in ticks: to the far colour and back every 90 ticks. */
    public static int chickenFrame(int age) {
        int t = Math.floorMod(age, 90);
        int half = t > 45 ? 90 - t : t;
        return Math.min(CHICKEN_FRAMES - 1, half * CHICKEN_FRAMES / 45);
    }

    /**
     * A new picture for {@code look} made from {@code source}.
     *
     * @param width  of the source; boxes scale with it, so finer resource packs work too
     * @param stamp  for the pig, the creeper's picture of the same width, whose face it wears; else {@code null}
     * @param frame  for the chicken, 0 to {@link #CHICKEN_FRAMES} - 1; for a slime, its size
     */
    public static int[] apply(Look look, int[] source, int width, int height, int[] stamp, int frame) {
        int[] px = source.clone();
        int s = Math.max(1, width / 64);
        switch (look) {
            case ZOMBIE, SKELETON, FIRE_SKELETON, ICE_SKELETON, ENDER_SKELETON, CREEPER, FIRE_CREEPER, SHADOW_ZOMBIE ->
                    blank(px, width, height, BIPED, s);
            case SPIDER_SKIN -> blank(px, width, height, SPIDER, s);
            case GHAST_SKIN -> blank(px, width, height, GHAST, s);
            case SHEEP_SKIN -> blank(px, width, height, SHEEP, s);
            case SQUID_SKIN -> blank(px, width, height, SQUID, s);
            default -> { }
        }
        for (int i = 0; i < px.length; i++) {
            if ((px[i] >>> 24) != 0) {
                px[i] = px[i] & 0xFF000000 | colour(look, px[i], frame);
            }
        }
        if (look == Look.PIG && stamp != null && stamp.length == px.length) {
            creeperFace(px, stamp, width, s);
        }
        if (look == Look.SPIDER_SKIN) {
            paint(px, width, s, 39, 14, 0xFF3C2A1E);
            paint(px, width, s, 47, 14, 0xFF3C2A1E);
            paint(px, width, s, 42, 15, 0xFF3C2A1E);
            paint(px, width, s, 44, 15, 0xFF3C2A1E);
        }
        if (look == Look.WITCH) {
            for (int x : new int[] {9, 10, 13, 14}) {
                paint(px, width, s, x, 13, 0xFF950000);
            }
        }
        if (look == Look.ENDERMAN) {
            shirtFront(px, width, height, s);
        }
        return px;
    }

    private static void blank(int[] px, int width, int height, Face f, int s) {
        Box b = f.front();
        for (int y = b.y() * s; y < (b.y() + b.h()) * s && y < height; y++) {
            for (int x = 0; x < b.w() * s; x++) {
                int to = y * width + b.x() * s + x;
                int from = y * width + f.backX() * s + x;
                if (b.x() * s + x < width && f.backX() * s + x < width && (px[to] >>> 24) != 0 && (px[from] >>> 24) != 0) {
                    px[to] = px[from];
                }
            }
        }
    }

    /** Fills one pixel of the 64 wide picture, if it is not see-through. */
    private static void paint(int[] px, int width, int s, int x, int y, int argb) {
        for (int dy = 0; dy < s; dy++) {
            for (int dx = 0; dx < s; dx++) {
                int i = (y * s + dy) * width + x * s + dx;
                if (i < px.length && (px[i] >>> 24) != 0) {
                    px[i] = argb;
                }
            }
        }
    }

    /** The dark pixels of the creeper's face, painted on the pig's head. */
    private static void creeperFace(int[] px, int[] creeper, int width, int s) {
        for (int y = 8 * s; y < 16 * s; y++) {
            for (int x = 8 * s; x < 16 * s; x++) {
                int i = y * width + x;
                if (i < creeper.length && (creeper[i] >>> 24) != 0 && light(creeper[i]) < 0.2f) {
                    px[i] = 0xFF001400;
                }
            }
        }
    }

    /** A white shirt and a dark tie on the enderman's chest. */
    private static void shirtFront(int[] px, int width, int height, int s) {
        for (int row = 0; row < 7; row++) {
            int half = 3 - row / 2;
            for (int dx = -half; dx < half; dx++) {
                boolean tie = dx >= -1 && dx < 1 && row > 0;
                for (int y = 0; y < s; y++) {
                    for (int x = 0; x < s; x++) {
                        int i = ((20 + row) * s + y) * width + (40 + dx) * s + x;
                        if (i >= 0 && i < px.length && (px[i] >>> 24) != 0) {
                            px[i] = tie ? 0xFF101010 : 0xFF484848;
                        }
                    }
                }
            }
        }
    }

    private static float light(int argb) {
        return (0.299f * (argb >> 16 & 255) + 0.587f * (argb >> 8 & 255) + 0.114f * (argb & 255)) / 255.0f;
    }

    /** The colour of one pixel under a look, as {@code 0xRRGGBB}. */
    private static int colour(Look look, int argb, int frame) {
        float phase = frame / (float) (CHICKEN_FRAMES - 1);
        int r = argb >> 16 & 255;
        int g = argb >> 8 & 255;
        int b = argb & 255;
        float max = Math.max(r, Math.max(g, b)) / 255.0f;
        float min = Math.min(r, Math.min(g, b)) / 255.0f;
        float sat = max == 0 ? 0 : (max - min) / max;
        float hue = hue(r, g, b);
        float lum = light(argb);
        return switch (look) {
            case ZOMBIE -> sat < 0.2f ? rgb(r, g, b)
                    : hsv(hue, 1.0f, max * (hue > 200 ? 1.1f : hue > 150 ? 1.3f : 0.8f));
            case SHADOW_ZOMBIE, ENDER_SKELETON -> grey(lum * 0.22f);
            case PIGLIN -> sat < 0.2f ? grey(Math.min(1, lum * 1.4f))
                    : hue > 60 && hue < 180 ? hsv(85, 1.0f, Math.min(1, max * 2.0f)) : hsv(2, 0.95f, Math.min(1, max * 1.15f));
            case SKELETON, SPIDER_SKIN, GHAST_SKIN -> look == Look.SPIDER_SKIN
                    ? rgb(Math.min(255, r * 3 / 2), g, b * 4 / 5) : rgb(r, g, b);
            case FIRE_SKELETON -> ramp(lum, 0x8C3C00, 0xFF8C1E, 0xFFC88C);
            case ICE_SKELETON -> ramp(lum, 0x0A1E8C, 0x2846FF, 0x96AAFF);
            case CREEPER -> ramp((lum - 0.3f) * 2.0f, 0x005000, 0x00DC14, 0xF0FFF0);
            case FIRE_CREEPER -> ramp((lum - 0.3f) * 2.0f, 0x963200, 0xFF8200, 0xFFF5C8);
            case ENDERMAN -> rgb(r / 3, g / 3, b / 3);
            case ENDERMAN_EYES -> ramp(lum, 0xFFD2EB, 0xFFF0FA, 0xFFFFFF);
            case SQUID_SKIN -> lum < 0.2f ? grey(0) : grey(lum * 0.75f);
            case COW -> sat < 0.15f ? rgb(r, g, b) : hue > 45 && hue < 330 ? rgb(r, g, b)
                    : lum > 0.55f ? rgb(r, g, b) : hsv(0, 1.0f, Math.min(1, max * 1.6f));
            case PIG -> hsv(128, 1.0f, Math.min(1, lum * 1.05f));
            case SHEEP_SKIN -> grey(0.72f + lum * 0.25f);
            // the source runs the whole chicken round the colour wheel from pink to light blue: pale feathers, strong beak and legs
            case CHICKEN -> sat < 0.25f ? hsv(190 * phase, 0.28f, max) : hsv((hue + 190 * phase) % 360, 1.0f, max);
            case WITCH -> isSkin(hue, sat, max) ? rgb(r, g, b) : grey(lum * 0.12f);
            case BLAZE -> max < 0.55f ? hsv(295, 0.85f, max * 0.7f) : hsv(Math.max(0, hue - 42), 1.0f, max);
            case HORSE -> rgb(Math.min(255, 190 + (int) (lum * 130)), (int) (lum * 110), (int) (lum * 110));
            case SLIME_SKIN -> slime(Math.floorMod(frame, SLIME_COLOURS.length), lum);
        };
    }

    /** The eyes and mouth are the dark pixels: black, but white on the black slime. */
    private static int slime(int which, float lum) {
        boolean black = which == SLIME_COLOURS.length - 1;
        if (lum < 0.2f) {
            return grey(black ? 1.0f : 0.0f);
        }
        if (black) {
            return grey(lum * 0.08f);
        }
        float shade = clamp(0.35f + lum);
        int c = SLIME_COLOURS[which];
        return rgb(Math.round((c >> 16 & 255) * shade), Math.round((c >> 8 & 255) * shade), Math.round((c & 255) * shade));
    }

    private static boolean isSkin(float hue, float sat, float max) {
        return hue >= 12 && hue <= 45 && sat >= 0.15f && sat <= 0.55f && max > 0.45f;
    }

    private static float hue(int r, int g, int b) {
        int max = Math.max(r, Math.max(g, b));
        int d = max - Math.min(r, Math.min(g, b));
        if (d == 0) {
            return 0;
        }
        float h = max == r ? (g - b) / (float) d : max == g ? 2 + (b - r) / (float) d : 4 + (r - g) / (float) d;
        return (h * 60 + 360) % 360;
    }

    private static int hsv(float h, float s, float v) {
        v = clamp(v);
        float c = v * s;
        float x = c * (1 - Math.abs(h / 60 % 2 - 1));
        float m = v - c;
        float[] out = h < 60 ? new float[] {c, x, 0} : h < 120 ? new float[] {x, c, 0} : h < 180 ? new float[] {0, c, x}
                : h < 240 ? new float[] {0, x, c} : h < 300 ? new float[] {x, 0, c} : new float[] {c, 0, x};
        return rgb(Math.round((out[0] + m) * 255), Math.round((out[1] + m) * 255), Math.round((out[2] + m) * 255));
    }

    private static int grey(float v) {
        int c = Math.round(clamp(v) * 255);
        return rgb(c, c, c);
    }

    /** Three colours from dark over middle to light. */
    private static int ramp(float t, int dark, int middle, int bright) {
        t = clamp(t);
        int from = t < 0.5f ? dark : middle;
        int to = t < 0.5f ? middle : bright;
        float f = t < 0.5f ? t * 2 : (t - 0.5f) * 2;
        return rgb(mix(from >> 16 & 255, to >> 16 & 255, f), mix(from >> 8 & 255, to >> 8 & 255, f), mix(from & 255, to & 255, f));
    }

    private static int mix(int a, int b, float f) {
        return Math.round(a + (b - a) * f);
    }

    private static int rgb(int r, int g, int b) {
        return r << 16 | g << 8 | b;
    }

    private static float clamp(float v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }
}
