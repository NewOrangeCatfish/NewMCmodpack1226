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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW WickerBasketRenderer and BarkBoxRenderer (renderStorageStack): while the lid is open the stored stacks show above the
 * basket, the bark box one in the middle, the wicker basket four around it. The lid itself is a block state model (OPEN),
 * not an animated part. Never seen in a client.
 */
public class StorageRenderer implements BlockEntityRenderer<StorageBlockEntity> {
    private static final double[][] SLOT_OFFSETS = {{0.0, 0.0}, {-0.2, -0.2}, {0.2, -0.2}, {-0.2, 0.2}, {0.2, 0.2}};

    @Override
    public void render(StorageBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null || !be.getBlockState().hasProperty(BasketBlock.OPEN) || !be.getBlockState().getValue(BasketBlock.OPEN)) return;
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
        for (int i = 0; i < be.size(); i++) {
            ItemStack stack = be.get(i);
            if (stack.isEmpty()) continue;
            double[] off = be.size() == 1 ? SLOT_OFFSETS[0] : SLOT_OFFSETS[i + 1];
            pose.pushPose();
            pose.translate(0.5 + off[0], 0.55, 0.5 + off[1]);
            pose.mulPose(Axis.YP.rotationDegrees(i * 45.0F));
            pose.scale(be.size() == 1 ? 0.7F : 0.4F, be.size() == 1 ? 0.7F : 0.4F, be.size() == 1 ? 0.7F : 0.4F);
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
