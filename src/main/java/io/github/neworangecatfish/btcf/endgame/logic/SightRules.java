package io.github.neworangecatfish.btcf.endgame.logic;

/**
 * True sight and ender spectacles (BTW): players with either see particles where monsters could spawn within 10 blocks;
 * with true sight (the potion) also the spawn chunks of the overworld. The block test is a close copy of the vanilla
 * monster spawn rule (free space, solid floor, no block light, little sky light) because BTW's own canMobsSpawnHere is
 * not read. Pure logic, no Minecraft types.
 */
public final class SightRules {
    private SightRules() {}

    public static final int SCAN_RADIUS = 10;
    /** Vanilla outer ring of the spawn chunks: 19 x 19 chunks, inner 11 x 11 chunks (inferred from vanilla, not read from BTW). */
    public static final int SPAWN_OUTER_CHUNKS = 9;
    public static final int SPAWN_INNER_CHUNKS = 5;
    public static final int MAX_SKY_LIGHT = 7;

    public static boolean canMobsSpawnHere(boolean spaceFree, boolean solidFloor, int blockLight, int skyLight) {
        return spaceFree && solidFloor && blockLight == 0 && skyLight <= MAX_SKY_LIGHT;
    }

    public enum Zone { NONE, OUTER, INNER, SPAWN_POINT }

    /** Chunk distance (Chebyshev) of a block position from the chunk of the world spawn, and the block itself. */
    public static Zone spawnZone(int blockX, int blockZ, int spawnX, int spawnZ, boolean atSpawnBlockColumn) {
        int dx = Math.abs((blockX >> 4) - (spawnX >> 4));
        int dz = Math.abs((blockZ >> 4) - (spawnZ >> 4));
        int d = Math.max(dx, dz);
        if (atSpawnBlockColumn && blockX == spawnX && blockZ == spawnZ) return Zone.SPAWN_POINT;
        if (d <= SPAWN_INNER_CHUNKS) return Zone.INNER;
        if (d <= SPAWN_OUTER_CHUNKS) return Zone.OUTER;
        return Zone.NONE;
    }
}
