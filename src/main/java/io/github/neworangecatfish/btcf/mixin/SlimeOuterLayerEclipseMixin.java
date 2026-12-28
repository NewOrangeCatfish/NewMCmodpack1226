package io.github.neworangecatfish.btcf.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.client.EclipseSkins;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A slime's see-through outer cube takes its eclipse colour too. */
@Mixin(SlimeOuterLayer.class)
public abstract class SlimeOuterLayerEclipseMixin {
    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;entityTranslucent(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType btcf$eclipseShell(ResourceLocation texture, PoseStack stack, MultiBufferSource buffer, int light, LivingEntity entity,
                                               float limb, float limbAmount, float partial, float age, float yaw, float pitch) {
        return RenderType.entityTranslucent(EclipseSkins.swap(texture, entity));
    }
}
