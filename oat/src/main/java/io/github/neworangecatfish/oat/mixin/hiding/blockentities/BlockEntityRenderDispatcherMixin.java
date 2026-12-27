package io.github.neworangecatfish.oat.mixin.hiding.blockentities;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.oat.hiding.Hiding;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every chest, sign and machine picture goes through here. */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V",
            at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity> void oat$behindWalls(E blockEntity, float partialTick, PoseStack pose, MultiBufferSource buffers,
            CallbackInfo ci) {
        if (Hiding.hides(blockEntity)) {
            ci.cancel();
        }
    }
}
