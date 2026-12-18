package io.github.neworangecatfish.btcf.power.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.power.MovingPlatformEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** Draws the carried blocks (anchor, platforms, rail or wire on top) at their offsets from the anchor cell. */
public class MovingPlatformRenderer extends EntityRenderer<MovingPlatformEntity> {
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
        super.render(e, yaw, partial, ps, buf, light);
    }
}
