package io.github.neworangecatfish.oat.mixin.hiding.entities;

import io.github.neworangecatfish.oat.hiding.Hiding;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game asks here whether to draw a mob or item. A "yes" becomes "no" when it is behind walls. */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
    private <E extends Entity> void oat$behindWalls(E entity, Frustum frustum, double x, double y, double z,
            CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && Hiding.hides(entity)) {
            result.setReturnValue(false);
        }
    }
}
