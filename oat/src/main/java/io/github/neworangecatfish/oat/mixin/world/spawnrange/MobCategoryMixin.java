package io.github.neworangecatfish.oat.mixin.world.spawnrange;

import io.github.neworangecatfish.oat.world.SpawnCircle;
import io.github.neworangecatfish.oat.world.SpawnRange;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mobs vanish at the same distance they can appear at. */
@Mixin(MobCategory.class)
public abstract class MobCategoryMixin {
    @Inject(method = "getDespawnDistance", at = @At("RETURN"), cancellable = true)
    private void oat$despawnAtCircle(CallbackInfoReturnable<Integer> cir) {
        if (!((MobCategory) (Object) this).isPersistent()) {
            cir.setReturnValue(SpawnCircle.despawnDistance(cir.getReturnValueI(), SpawnRange.chunks()));
        }
    }
}
