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

    /** Percent of the full mob limit that a circle of 6 chunks gets (docs/threads/oat-world.md has the measurements). */
    public static final int SHARE_AT_SIX = 70;

    /**
     * The mob limit for a smaller circle. Mobs packed into less room are denser near the player, so the limit goes down,
     * but by less than the room does: {@link #SHARE_AT_SIX} percent at 6 chunks, on a straight line up to all of it at 8.
     * The radius that counts is where the mobs vanish: a category that vanishes nearer than the circle anyway (fish, at
     * 64 blocks) keeps its limit.
     *
     * @param full  Agony Mode: keep the whole limit in the smaller circle
     * @param share percent of the limit to use at 6 chunks
     */
    public static int cap(int vanillaCap, int chunks, int vanillaDistance, boolean full, int share) {
        int before = Math.min(vanillaDistance, VANILLA * 16);
        int after = despawnDistance(vanillaDistance, chunks);
        if (full || after >= before || vanillaCap <= 0) {
            return vanillaCap;
        }
        // 6 chunks of 8 is a quarter less radius: take the share's loss for every quarter lost
        float part = 1.0F - (100 - share) / 100.0F * (1.0F - (float) after / before) * 4.0F;
        return Math.max(1, Math.round(vanillaCap * Math.max(0.0F, Math.min(1.0F, part))));
    }

    public static int despawnDistance(int vanillaDistance, int chunks) {
        return chunks >= VANILLA ? vanillaDistance : Math.min(vanillaDistance, chunks * 16);
    }
}
