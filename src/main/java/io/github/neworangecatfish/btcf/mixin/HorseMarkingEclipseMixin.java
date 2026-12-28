package io.github.neworangecatfish.btcf.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.client.EclipseSkins;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An eclipsed horse is red all over, so its white markings are left out. */
@Mixin(HorseMarkingLayer.class)
public abstract class HorseMarkingEclipseMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Horse;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void btcf$eclipseCoat(PoseStack stack, MultiBufferSource buffer, int light, Horse horse, float limb, float limbAmount,
                                  float partial, float age, float yaw, float pitch, CallbackInfo info) {
        if (EclipseSkins.on(horse)) {
            info.cancel();
        }
    }
}
