package io.github.neworangecatfish.btcf.core.lamp;

/**
 * Gloom Lamp numbers. Pure Java, no Minecraft types. Our own design (owner ask 2026-12-20), not from BTW:
 * a powered lamp that gives light 15, never burns out and holds a ward (no gloom, no hostile spawns) in a radius.
 */
public final class GloomLampRules {
    private GloomLampRules() {}

    public static final int LIGHT_LEVEL = 15;
    public static final int BASE_RADIUS = 16;
    public static final int RADIUS_PER_SPEED_UPGRADE = 8;
    public static final int MAX_UPGRADES = 4;
    /**
     * Hostile spawns are blocked only this many blocks out from the lamp's block in every direction (1 = a 3x3x3 cube), whatever the
     * speed upgrades. The wide ward (gloom) still lets mobs spawn nearby, so the area stays dangerous. Owner call 2026-12-20.
     */
    public static final int SPAWN_BLOCK_REACH = 1;
    /** Forge Energy a tick by day (light and ward on), and at night or in the Nether and End (the ward works harder). */
    public static final int DRAW_DAY = 4;
    public static final int DRAW_NIGHT = 12;
    /** Each energy upgrade multiplies the draw by this. */
    public static final double ENERGY_UPGRADE_FACTOR = 0.75;
    public static final int CAPACITY = 10_000;
    public static final int MAX_RECEIVE = 200;

    public static int clampUpgrades(int n) {
        return Math.max(0, Math.min(MAX_UPGRADES, n));
    }

    /** Ward radius in blocks with the given number of speed upgrades. */
    public static int radius(int speedUpgrades) {
        return BASE_RADIUS + RADIUS_PER_SPEED_UPGRADE * clampUpgrades(speedUpgrades);
    }

    /** FE a tick. {@code strained} is true at night and outside the Overworld. Never below 1. */
    public static int draw(boolean strained, int energyUpgrades) {
        double base = strained ? DRAW_NIGHT : DRAW_DAY;
        return Math.max(1, (int) Math.ceil(base * Math.pow(ENERGY_UPGRADE_FACTOR, clampUpgrades(energyUpgrades))));
    }

    /** True when a spawn at block offset (dx, dy, dz) from the lamp is inside the small spawn-block cube. */
    public static boolean blocksSpawnAt(int dx, int dy, int dz) {
        return Math.abs(dx) <= SPAWN_BLOCK_REACH && Math.abs(dy) <= SPAWN_BLOCK_REACH && Math.abs(dz) <= SPAWN_BLOCK_REACH;
    }

    /** True when (x, y, z) lies inside the sphere of the given radius around the lamp. */
    public static boolean inside(double dx, double dy, double dz, int radius) {
        return dx * dx + dy * dy + dz * dz <= (double) radius * radius;
    }
}
