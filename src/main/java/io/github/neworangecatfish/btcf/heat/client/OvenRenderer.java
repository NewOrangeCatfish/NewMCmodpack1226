package io.github.neworangecatfish.btcf.heat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.heat.block.OvenBlock;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** BTW OvenRenderer.renderCookStack: the item being cooked shows in the oven opening, 0.40625 above the floor. Never seen in a client. */
public class OvenRenderer implements BlockEntityRenderer<OvenBlockEntity> {
    @Override
    public void render(OvenBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack stack = be.getItem(OvenBlockEntity.INPUT);
        if (stack.isEmpty() || be.getLevel() == null || !be.getBlockState().hasProperty(OvenBlock.FACING)) return;
        Direction facing = be.getBlockState().getValue(OvenBlock.FACING);
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(facing));
        pose.pushPose();
        pose.translate(0.5, 0.40625, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(0.0, 0.0, 0.3);
        pose.scale(0.5F, 0.5F, 0.5F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack.copyWithCount(1), ItemDisplayContext.FIXED, lit,
                OverlayTexture.NO_OVERLAY, pose, buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        pose.popPose();
    }
}
