package io.github.neworangecatfish.btcf.power.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.power.MovingPlatformEntity;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the carried blocks (anchor, platforms, rail or wire on top) at their offsets from the anchor cell. */
public class MovingPlatformRenderer extends EntityRenderer<MovingPlatformEntity> {
    /** Where the rope starts on the anchor (BTW anchorBaseHeight, 6 pixels). */
    private static final float ANCHOR_TOP = 0.375F;

    public MovingPlatformRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(MovingPlatformEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(MovingPlatformEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        for (MovingPlatformEntity.Member m : e.getMembers()) {
            ps.pushPose();
            ps.translate(m.rel().getX() - 0.5, m.rel().getY(), m.rel().getZ() - 0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(m.state(), ps, buf, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        // BTW MovingAnchorRenderer: the rope reaches down to the moving anchor, over the gap to the last rope block above it
        double y = Mth.lerp(partial, e.yOld, e.getY());
        double top = Mth.floor(y) + 2 - y;
        ps.pushPose();
        ps.translate(-0.5, ANCHOR_TOP, -0.5);
        ps.scale(1.0F, (float) (top - ANCHOR_TOP), 1.0F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(PowerRegistry.ROPE.get().defaultBlockState(), ps, buf, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
        super.render(e, yaw, partial, ps, buf, light);
    }
}
