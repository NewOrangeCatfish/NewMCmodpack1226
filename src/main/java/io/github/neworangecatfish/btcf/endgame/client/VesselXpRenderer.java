package io.github.neworangecatfish.btcf.endgame.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The glowing experience inside the Vessel of the Dragon (BTW ArcaneVesselBlock.renderBlock plus ArcaneVesselXPTexture): a box that
 * rises with the stored experience, drawn at full brightness. BTW animates the texture so that only its red channel pulses between a
 * quarter and full strength over 360 ticks (green and blue stay 0); here the same pulse is a vertex colour on the plain texture.
 */
public class VesselXpRenderer implements BlockEntityRenderer<ArcaneVesselBlockEntity> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/block/dragon_vessel_xp.png");
    private static final float BOTTOM = 0.1875F;
    private static final float MIN = 0.125F;
    private static final float MAX = 0.875F;

    public VesselXpRenderer(BlockEntityRendererProvider.Context ctx) {}

    /** Red channel multiplier of the pulse for a client tick count (BTW: (sin(frame deg) * 0.5 + 0.5) * 0.75 + 0.25, frame wraps at 360). */
    public static float pulse(float ticks) {
        float frame = ticks % 360.0F;
        return ((float) Math.sin(frame * Math.PI / 180.0) * 0.5F + 0.5F) * 0.75F + 0.25F;
    }

    /** Top of the fill in block units for a visual level 1 to 10 (BTW: bottom + 1/16 + (7/8 - (bottom + 1/16)) * level / 10). */
    public static float fillTop(int visualLevel) {
        float base = BOTTOM + 0.0625F;
        return base + (MAX - base) * (visualLevel / 10.0F);
    }

    @Override
    public void render(ArcaneVesselBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int level = ArcaneVesselBlockEntity.visualLevel(be.totalXp(), be.capacity());
        if (level <= 0 || be.getLevel() == null) {
            return;
        }
        float top = fillTop(level);
        float red = pulse(be.getLevel().getGameTime() + partial);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        PoseStack.Pose p = pose.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        int full = 0xF000F0;
        // top
        quad(vc, m, n, red, overlay, full, 0, 1, 0, MIN, top, MIN, MIN, top, MAX, MAX, top, MAX, MAX, top, MIN);
        // four sides
        quad(vc, m, n, red, overlay, full, 0, 0, -1, MAX, BOTTOM, MIN, MAX, top, MIN, MIN, top, MIN, MIN, BOTTOM, MIN);
        quad(vc, m, n, red, overlay, full, 0, 0, 1, MIN, BOTTOM, MAX, MIN, top, MAX, MAX, top, MAX, MAX, BOTTOM, MAX);
        quad(vc, m, n, red, overlay, full, -1, 0, 0, MIN, BOTTOM, MIN, MIN, top, MIN, MIN, top, MAX, MIN, BOTTOM, MAX);
        quad(vc, m, n, red, overlay, full, 1, 0, 0, MAX, BOTTOM, MAX, MAX, top, MAX, MAX, top, MIN, MAX, BOTTOM, MIN);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, float red, int overlay, int light, float nx, float ny, float nz,
            float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4) {
        vertex(vc, m, n, red, overlay, light, nx, ny, nz, x1, y1, z1, 0, 1);
        vertex(vc, m, n, red, overlay, light, nx, ny, nz, x2, y2, z2, 0, 0);
        vertex(vc, m, n, red, overlay, light, nx, ny, nz, x3, y3, z3, 1, 0);
        vertex(vc, m, n, red, overlay, light, nx, ny, nz, x4, y4, z4, 1, 1);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float red, int overlay, int light, float nx, float ny, float nz,
            float x, float y, float z, float u, float v) {
        vc.vertex(m, x, y, z).color(red, 0.0F, 0.0F, 1.0F).uv(u, v).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
