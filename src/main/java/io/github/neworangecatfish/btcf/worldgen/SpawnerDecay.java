package io.github.neworangecatfish.btcf.worldgen;

/**
 * BTW (CE 3.0.0, capacity 64 since 3.1.1): a mob spawner wears out. After 64 mobs it spawns nothing more, though it still
 * turns the cobblestone around it mossy. The count is kept on the spawner as {@value #TAG}.
 */
public final class SpawnerDecay {
    private SpawnerDecay() {}

    public static final int CAPACITY = 64;
    public static final String TAG = "MobSpawnCount";

    /** The part of {@code BaseSpawner} our mixin adds. */
    public interface Counted {
        int btcf$spawned();

        void btcf$setSpawned(int count);

        default boolean btcf$decayed() {
            return btcf$spawned() >= CAPACITY;
        }
    }
}
