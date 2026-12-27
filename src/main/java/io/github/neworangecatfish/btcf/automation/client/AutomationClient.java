package io.github.neworangecatfish.btcf.automation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.AutomationRegistry;
import io.github.neworangecatfish.btcf.automation.MiningChargeBlock;
import io.github.neworangecatfish.btcf.automation.MiningChargeEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client side of the Automation package: draws a lit mining charge as its block. Never run in the headless tests. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AutomationClient {
    private AutomationClient() {}

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(AutomationRegistry.MINING_CHARGE.get(), ChargeRenderer::new);
    }

    static final class ChargeRenderer extends EntityRenderer<MiningChargeEntity> {
        private final net.minecraft.client.renderer.block.BlockRenderDispatcher blocks;

        ChargeRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.blocks = ctx.getBlockRenderDispatcher();
            this.shadowRadius = 0.3F;
        }

        @Override
        public void render(MiningChargeEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            // BTW MiningChargeRenderer: white every other 5 ticks for the whole fuse, swelling over the last 10. The entity sits in the
            // middle of its block, so the model is scaled about that point.
            float left = e.fuse - partial + 1.0F;
            if (left < 10.0F) {
                float swell = net.minecraft.util.Mth.clamp(1.0F - left / 10.0F, 0.0F, 1.0F);
                swell *= swell;
                swell *= swell;
                float scale = 1.0F + swell * 0.3F;
                pose.scale(scale, scale, scale);
            }
            pose.translate(-0.5, -0.5, -0.5);
            BlockState state = BtcfBlocks.get("mining_charge").defaultBlockState().setValue(MiningChargeBlock.FACING, e.facing());
            boolean flash = e.fuse / 5 % 2 == 0;
            blocks.renderSingleBlock(state, pose, buffers, light, flash ? OverlayTexture.pack(OverlayTexture.u(1.0F), 10) : OverlayTexture.NO_OVERLAY);
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(MiningChargeEntity e) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }
}
