package io.github.neworangecatfish.oat.mixin.drawing.itemquads;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.neworangecatfish.oat.drawing.ItemQuads;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Items only, and only into a plain buffer: an enchantment glint, an outline or another mod's own kind of buffer gets the
 * game's writing. When another mod already replaced this call, this one stands aside.
 */
@Mixin(ItemRenderer.class)
public class ItemRendererMixin {
    @Redirect(method = "renderQuadList", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFFIIZ)V"),
            require = 0)
    private void oat$writeShort(VertexConsumer to, PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue,
            float alpha, int light, int overlay, boolean readColor) {
        if (ItemQuads.paused || to.getClass() != BufferBuilder.class
                || !((ItemQuads.Writer) to).oat$writeQuad(pose, quad, red, green, blue, alpha, light, overlay, readColor)) {
            to.putBulkData(pose, quad, red, green, blue, alpha, light, overlay, readColor);
        }
    }
}
