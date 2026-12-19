package io.github.neworangecatfish.btcf.placedtool.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.placedtool.PlacedToolBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the stuck tool flat against its support. Not run in the headless tests, never looked at in a client. */
public class PlacedToolRenderer implements BlockEntityRenderer<PlacedToolBlockEntity> {
    @Override
    public void render(PlacedToolBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack tool = be.tool();
        if (tool.isEmpty()) return;
        Direction attached = be.attached();
        Direction face = attached.getOpposite();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // slide to the support side, then turn the item's front (+Z) to face away from the support
        pose.translate(attached.getStepX() * 0.43, attached.getStepY() * 0.43, attached.getStepZ() * 0.43);
        switch (face) {
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(-90));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(90));
            case NORTH -> pose.mulPose(Axis.YP.rotationDegrees(180));
            case EAST -> pose.mulPose(Axis.YP.rotationDegrees(90));
            case WEST -> pose.mulPose(Axis.YP.rotationDegrees(-90));
            default -> { }
        }
        // on a floor or ceiling the tool lies along the player's look; on a wall it hangs at 45 degrees like the item icon
        pose.mulPose(Axis.ZP.rotationDegrees(attached.getAxis().isVertical() ? be.turn() * 90.0F : 0.0F));
        pose.scale(0.95F, 0.95F, 0.95F);
        Minecraft.getInstance().getItemRenderer().renderStatic(tool, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        pose.popPose();
    }
}
