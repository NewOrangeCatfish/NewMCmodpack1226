package io.github.neworangecatfish.oat.mixin.world.spawnrange;

import io.github.neworangecatfish.oat.world.SpawnCircle;
import io.github.neworangecatfish.oat.world.SpawnRange;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The world-wide mob limit, scaled with the area. The limit is scaled where it is used, not changed in {@link MobCategory}:
 * other mods (btcf and its Nightmare stages among them) set their own limits there, and those stay in charge.
 */
@Mixin(NaturalSpawner.SpawnState.class)
public abstract class SpawnStateMixin {
    @Redirect(method = "canSpawnForCategory", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/MobCategory;getMaxInstancesPerChunk()I"))
    private int oat$scaleWorldCap(MobCategory category) {
        return category.isPersistent() ? category.getMaxInstancesPerChunk() : SpawnCircle.cap(category.getMaxInstancesPerChunk(), SpawnRange.chunks());
    }
}
