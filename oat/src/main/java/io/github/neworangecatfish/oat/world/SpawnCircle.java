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

    /**
     * A mob limit for a smaller circle that keeps the mobs near a player as crowded as before. Scaling with the area alone
     * (the radius squared) does not: mobs vanish by their straight-line distance, so a small circle also loses the deep and
     * high ones and packs the rest around the player. Mobs live in a ball more than in a disc, so the limit follows the
     * radius cubed (measured: docs/threads/oat-world.md). The radius that counts is where the mobs vanish: a category that
     * vanishes nearer than the circle anyway (fish, at 64 blocks) keeps its limit.
     */
    public static int cap(int vanillaCap, int chunks, int vanillaDistance) {
        int before = Math.min(vanillaDistance, VANILLA * 16);
        int after = despawnDistance(vanillaDistance, chunks);
        if (after >= before || vanillaCap <= 0) {
            return vanillaCap;
        }
        float part = (float) after / before;
        return Math.max(1, Math.round(vanillaCap * part * part * part));
    }

    public static int despawnDistance(int vanillaDistance, int chunks) {
        return chunks >= VANILLA ? vanillaDistance : Math.min(vanillaDistance, chunks * 16);
    }
}
