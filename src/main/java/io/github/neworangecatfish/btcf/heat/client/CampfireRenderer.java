package io.github.neworangecatfish.btcf.heat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** BTW CampfireRenderer.renderCookStack: the cooking item lies on the spit above the fire.  */
public class CampfireRenderer implements BlockEntityRenderer<CampfireBlockEntity> {
    @Override
    public void render(CampfireBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack stack = be.held();
        if (stack.isEmpty() || be.getLevel() == null) return;
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
        pose.pushPose();
        // upright on the spit (it runs along x, its middle 11.75 sixteenths up), as BTW draws the dropped item there
        pose.translate(0.5, 0.75, 0.5);
        pose.scale(0.55F, 0.55F, 0.55F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack.copyWithCount(1), ItemDisplayContext.FIXED, lit,
                OverlayTexture.NO_OVERLAY, pose, buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        pose.popPose();
    }
}
