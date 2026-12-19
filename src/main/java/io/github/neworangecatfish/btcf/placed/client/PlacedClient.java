package io.github.neworangecatfish.btcf.placed.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.placed.PlacedRegistry;
import io.github.neworangecatfish.btcf.placed.PlacedToolBlock;
import io.github.neworangecatfish.btcf.placed.PlacedToolBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws the stuck tool as its item model. Never run in the headless tests; angles are a guess (needs a playtest). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlacedClient {
    private PlacedClient() {}

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(PlacedRegistry.PLACED_TOOL_BE.get(), ToolRenderer::new);
    }

    static final class ToolRenderer implements BlockEntityRenderer<PlacedToolBlockEntity> {
        private final BlockEntityRendererProvider.Context ctx;

        ToolRenderer(BlockEntityRendererProvider.Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public void render(PlacedToolBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (be.tool().isEmpty() || !be.getBlockState().hasProperty(PlacedToolBlock.FACING)) {
                return;
            }
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(PlacedToolBlock.FACING).toYRot()));
            switch (be.getBlockState().getValue(PlacedToolBlock.ORIENT)) {
                case FLOOR -> pose.translate(0.0, 0.1, 0.0);
                case CEILING -> {
                    pose.translate(0.0, -0.1, 0.0);
                    pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
                }
                case WALL -> {
                    pose.translate(0.0, 0.0, -0.1);
                    pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                }
            }
            pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
            pose.scale(1.2F, 1.2F, 1.2F);
            ctx.getItemRenderer().renderStatic(be.tool(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                    be.getLevel(), 0);
            pose.popPose();
        }
    }
}
