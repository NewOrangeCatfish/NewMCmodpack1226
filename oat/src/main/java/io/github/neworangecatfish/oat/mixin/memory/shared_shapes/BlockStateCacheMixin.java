package io.github.neworangecatfish.oat.mixin.memory.shared_shapes;

import io.github.neworangecatfish.oat.memory.SharedShapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase$Cache")
public abstract class BlockStateCacheMixin {
    @Shadow
    @Final
    @Mutable
    protected VoxelShape collisionShape;

    @Shadow
    @Final
    @Mutable
    VoxelShape[] occlusionShapes;

    @Shadow
    @Final
    @Mutable
    private boolean[] faceSturdy;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void oat$shareShapes(CallbackInfo ci) {
        collisionShape = SharedShapes.share(collisionShape);
        occlusionShapes = SharedShapes.shareSides(occlusionShapes);
        faceSturdy = SharedShapes.shareFlags(faceSturdy);
    }
}
