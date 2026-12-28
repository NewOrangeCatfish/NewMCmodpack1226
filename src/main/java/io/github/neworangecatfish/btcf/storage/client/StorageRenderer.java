package io.github.neworangecatfish.btcf.storage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.storage.BasketBlock;
import io.github.neworangecatfish.btcf.storage.StorageBlockEntity;
import io.github.neworangecatfish.btcf.storage.StorageRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW WickerBasketRenderer and BarkBoxRenderer (renderStorageStack): while the lid is open the stored stacks stand upright
 * inside, facing the way the basket faces: one in the middle of a bark box, four around it in a wicker basket. The lid
 * itself is a block state model (OPEN), not an animated part. Sizes and heights follow the BTW CE renderers (CC BY 4.0).
 */
public class StorageRenderer implements BlockEntityRenderer<StorageBlockEntity> {
    private static final double[][] SLOT_OFFSETS = {{-0.15, -0.15}, {0.15, -0.15}, {-0.15, 0.15}, {0.15, 0.15}};

    @Override
    public void render(StorageBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null || !be.getBlockState().hasProperty(BasketBlock.OPEN) || !be.getBlockState().getValue(BasketBlock.OPEN)) return;
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
        boolean one = be.size() == 1;
        float yaw = be.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? -be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() : 0.0F;
        for (int i = 0; i < be.size(); i++) {
            ItemStack stack = be.get(i);
            if (stack.isEmpty()) continue;
            double[] off = one ? new double[] {0.0, 0.0} : SLOT_OFFSETS[i];
            float size = one ? 0.5F : 0.4F;
            pose.pushPose();
            pose.translate(0.5 + off[0], one ? 0.47 : 0.43, 0.5 + off[1]);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.scale(size, size, size);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack.copyWithCount(1), ItemDisplayContext.FIXED, lit,
                    OverlayTexture.NO_OVERLAY, pose, buffers, be.getLevel(), (int) be.getBlockPos().asLong() + i);
            pose.popPose();
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        private Register() {}

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(StorageRegistry.WICKER_BASKET_BE.get(), c -> new StorageRenderer());
            event.registerBlockEntityRenderer(StorageRegistry.BARK_BOX_BE.get(), c -> new StorageRenderer());
        }
    }
}
