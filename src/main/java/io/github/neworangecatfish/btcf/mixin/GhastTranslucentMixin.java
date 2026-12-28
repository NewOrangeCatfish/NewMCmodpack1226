package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.EclipseSkins;
import io.github.neworangecatfish.btcf.client.StatusHud;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** M.E.A.: ghasts look translucent. Same skin, drawn at the alpha of the add-on's texture. Client only. */
@Mixin(LivingEntityRenderer.class)
public abstract class GhastTranslucentMixin<T extends LivingEntity> {
    @Unique
    private boolean btcf$ghost;

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"))
    private void btcf$markGhast(T entity, float yaw, float partialTick, com.mojang.blaze3d.vertex.PoseStack pose, MultiBufferSource buffers,
            int light, CallbackInfo ci) {
        btcf$ghost = entity.getType() == EntityType.GHAST && StatusHud.meaOn();
    }

    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"),
            index = 7)
    private float btcf$fade(float alpha) {
        return btcf$ghost ? alpha * MeaRules.GHAST_ALPHA : alpha;
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void btcf$translucentGhast(T entity, boolean visible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        if (visible && entity.getType() == EntityType.GHAST && StatusHud.meaOn()) {
            cir.setReturnValue(RenderType.entityTranslucent(
                    EclipseSkins.swap(((LivingEntityRenderer<T, ?>) (Object) this).getTextureLocation(entity), entity)));
        }
    }
}
