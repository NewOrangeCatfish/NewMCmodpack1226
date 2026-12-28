package io.github.neworangecatfish.btcf.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.neworangecatfish.btcf.client.EclipseSkins;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** During an eclipse a spider's eyes do not glow and an enderman's glow white (Nightmare Mode). */
@Mixin(EyesLayer.class)
public abstract class EyesLayerEclipseMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void btcf$eclipseEyes(PoseStack stack, MultiBufferSource buffer, int light, Entity entity, float limb, float limbAmount,
                                  float partial, float age, float yaw, float pitch, CallbackInfo info) {
        if (!EclipseSkins.on(entity)) {
            return;
        }
        if (entity.getType() == EntityType.SPIDER) {
            info.cancel();
        } else if (entity.getType() == EntityType.ENDERMAN) {
            ResourceLocation eyes = EclipseSkins.swap(new ResourceLocation("textures/entity/enderman/enderman_eyes.png"), entity);
            VertexConsumer out = buffer.getBuffer(RenderType.eyes(eyes));
            EntityModel<Entity> model = ((RenderLayer<Entity, EntityModel<Entity>>) (Object) this).getParentModel();
            model.renderToBuffer(stack, out, 15728640, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            info.cancel();
        }
    }
}
