package io.github.neworangecatfish.oat.mixin.world.spawnrange;

import io.github.neworangecatfish.oat.world.SpawnCircle;
import io.github.neworangecatfish.oat.world.SpawnRange;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No spawn attempts in chunks outside the circle. Animals that stay for good ("persistent" categories) are left alone. */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @Inject(method = "spawnCategoryForChunk", at = @At("HEAD"), cancellable = true)
    private static void oat$skipFarChunks(MobCategory category, ServerLevel level, LevelChunk chunk, NaturalSpawner.SpawnPredicate predicate,
            NaturalSpawner.AfterSpawnCallback callback, CallbackInfo ci) {
        if (!category.isPersistent() && SpawnRange.chunks() < SpawnCircle.VANILLA && !SpawnRange.inRange(level, chunk.getPos())) {
            SpawnRange.skipped++;
            ci.cancel();
        }
    }
}
