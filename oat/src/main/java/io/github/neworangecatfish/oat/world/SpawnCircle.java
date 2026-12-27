package io.github.neworangecatfish.oat.world;

/** The numbers behind {@link SpawnRange}. No Minecraft classes, for plain unit tests. */
public final class SpawnCircle {
    public static final int VANILLA = 8;
    public static final int MIN = 4;
    public static final int DEFAULT = 6;

    private SpawnCircle() {}

    public static int parse(String text) {
        try {
            return Math.max(MIN, Math.min(VANILLA, Integer.parseInt(text.trim())));
        } catch (NumberFormatException e) {
            return DEFAULT;
        }
    }

    /** Vanilla's own test (distance from the chunk's middle, strictly less than the radius), with our radius. */
    public static boolean covers(int chunks, double middleX, double middleZ, double x, double z) {
        double dx = middleX - x;
        double dz = middleZ - z;
        double radius = chunks * 16.0;
        return dx * dx + dz * dz < radius * radius;
    }

    /** A mob limit scaled with the area, so that the mobs near a player stay as crowded as before. */
    public static int cap(int vanillaCap, int chunks) {
        if (chunks >= VANILLA || vanillaCap <= 0) {
            return vanillaCap;
        }
        return Math.max(1, Math.round(vanillaCap * (float) (chunks * chunks) / (VANILLA * VANILLA)));
    }

    public static int despawnDistance(int vanillaDistance, int chunks) {
        return chunks >= VANILLA ? vanillaDistance : Math.min(vanillaDistance, chunks * 16);
    }
}
