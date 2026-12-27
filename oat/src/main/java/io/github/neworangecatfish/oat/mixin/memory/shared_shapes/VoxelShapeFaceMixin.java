package io.github.neworangecatfish.oat.mixin.memory.shared_shapes;

import io.github.neworangecatfish.oat.memory.SharedShapes;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The side shapes a shape works out on demand, once per side. */
@Mixin(VoxelShape.class)
public abstract class VoxelShapeFaceMixin {
    @Inject(method = "calculateFace", at = @At("RETURN"), cancellable = true)
    private void oat$shareFace(Direction side, CallbackInfoReturnable<VoxelShape> cir) {
        if (SharedShapes.isShared((VoxelShape) (Object) this)) {
            cir.setReturnValue(SharedShapes.share(cir.getReturnValue()));
        }
    }
}
