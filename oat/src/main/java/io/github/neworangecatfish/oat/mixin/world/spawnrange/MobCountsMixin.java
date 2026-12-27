package io.github.neworangecatfish.oat.mixin.world.spawnrange;

import io.github.neworangecatfish.oat.world.SpawnCircle;
import io.github.neworangecatfish.oat.world.SpawnRange;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The limit per player, scaled the same way as the world-wide one. */
@Mixin(targets = "net.minecraft.world.level.LocalMobCapCalculator$MobCounts")
public abstract class MobCountsMixin {
    @Redirect(method = "canSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/MobCategory;getMaxInstancesPerChunk()I"))
    private int oat$scalePlayerCap(MobCategory category) {
        return category.isPersistent() ? category.getMaxInstancesPerChunk() : SpawnCircle.cap(category.getMaxInstancesPerChunk(), SpawnRange.chunks());
    }
}
