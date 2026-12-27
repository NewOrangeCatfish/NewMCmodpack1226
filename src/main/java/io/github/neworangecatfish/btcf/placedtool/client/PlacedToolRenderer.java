package io.github.neworangecatfish.btcf.placedtool.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.placedtool.PlacedToolBlockEntity;
import io.github.neworangecatfish.btcf.placedtool.ToolPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** BTW PlacedToolRenderer: the tool stands edge-on out of its support with its working end sunk into it ({@link ToolPose}). */
public class PlacedToolRenderer implements BlockEntityRenderer<PlacedToolBlockEntity> {
    @Override
    public void render(PlacedToolBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack tool = be.tool();
        if (tool.isEmpty()) return;
        ToolPose p = ToolPose.of(ToolPose.kind(tool), be.attached(), be.turn());
        pose.pushPose();
        pose.translate(p.x(), p.y(), p.z());
        pose.mulPose(Axis.YP.rotationDegrees(p.yaw()));
        pose.mulPose(Axis.ZP.rotationDegrees(p.roll()));
        // the icon's centre sits this far "up" from the point BTW turns it around; FIXED shows the icon mirrored, as 1.6.4 did
        pose.translate(0.0, ToolPose.ICON_CENTRE, 0.0);
        Minecraft.getInstance().getItemRenderer().renderStatic(tool, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        pose.popPose();
    }
}
