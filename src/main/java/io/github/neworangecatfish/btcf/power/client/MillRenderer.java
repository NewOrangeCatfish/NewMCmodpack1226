package io.github.neworangecatfish.btcf.power.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.power.MillEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the three mills as boxes (hub, arms, sails or paddles) with the BTW CE wood and cloth textures (CC BY 4.0, see CREDITS.md).
 * The look is a first version; the box shapes are ours, not BTW's models.
 */
public class MillRenderer extends EntityRenderer<MillEntity> {
    public enum Style { WIND, VERTICAL_WIND, WATER }

    private static final ResourceLocation WOOD = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/windmill_wood_horizontal.png");
    private static final ResourceLocation WOOD_V = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/windmill_wood_vertical.png");
    private static final ResourceLocation CLOTH = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/windmill_cloth.png");

    private final Style style;

    public MillRenderer(EntityRendererProvider.Context ctx, Style style) {
        super(ctx);
        this.style = style;
    }

    @Override
    public ResourceLocation getTextureLocation(MillEntity e) {
        return WOOD;
    }

    @Override
    public void render(MillEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float angle = e.oldAngle + (e.angle - e.oldAngle) * partial;
        ps.pushPose();
        switch (style) {
            case WIND -> {
                if (e.getMillAxis() == Direction.Axis.X) ps.mulPose(Axis.YP.rotationDegrees(90f));
                ps.mulPose(Axis.ZP.rotationDegrees(angle));
                box(ps, buf.getBuffer(RenderType.entityCutout(WOOD)), -0.4f, -0.4f, -0.4f, 0.4f, 0.4f, 0.4f, light);
                for (int i = 0; i < 4; i++) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees(90f * i));
                    box(ps, buf.getBuffer(RenderType.entityCutout(WOOD)), -0.12f, 0.3f, -0.12f, 0.12f, 6.2f, 0.12f, light);
                    box(ps, buf.getBuffer(RenderType.entityCutout(CLOTH)), 0.12f, 1.0f, -0.04f, 2.6f, 6.0f, 0.04f, light);
                    ps.popPose();
                }
            }
            case VERTICAL_WIND -> {
                ps.mulPose(Axis.YP.rotationDegrees(angle));
                for (int i = 0; i < 4; i++) {
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(90f * i));
                    box(ps, buf.getBuffer(RenderType.entityCutout(WOOD_V)), 0.2f, 2.8f, -0.1f, 4.3f, 3.1f, 0.1f, light);
                    box(ps, buf.getBuffer(RenderType.entityCutout(WOOD_V)), 0.2f, -3.1f, -0.1f, 4.3f, -2.8f, 0.1f, light);
                    box(ps, buf.getBuffer(RenderType.entityCutout(CLOTH)), 0.4f, -2.8f, -0.04f, 4.3f, 2.8f, 0.04f, light);
                    ps.popPose();
                }
            }
            case WATER -> {
                if (e.getMillAxis() == Direction.Axis.X) ps.mulPose(Axis.YP.rotationDegrees(90f));
                ps.mulPose(Axis.ZP.rotationDegrees(angle));
                box(ps, buf.getBuffer(RenderType.entityCutout(WOOD)), -0.4f, -0.4f, -0.4f, 0.4f, 0.4f, 0.4f, light);
                for (int i = 0; i < 8; i++) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees(45f * i));
                    box(ps, buf.getBuffer(RenderType.entityCutout(WOOD)), -0.08f, 0.3f, -0.1f, 0.08f, 2.0f, 0.1f, light);
                    box(ps, buf.getBuffer(RenderType.entityCutout(WOOD)), -0.6f, 1.9f, -0.38f, 0.6f, 2.4f, 0.38f, light);
                    ps.popPose();
                }
            }
        }
        ps.popPose();
        super.render(e, yaw, partial, ps, buf, light);
    }

    private static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        quad(vc, m, n, light, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0); // up
        quad(vc, m, n, light, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0); // down
        quad(vc, m, n, light, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1); // north
        quad(vc, m, n, light, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1); // south
        quad(vc, m, n, light, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0); // west
        quad(vc, m, n, light, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0); // east
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz) {
        v(vc, m, n, light, ax, ay, az, 0, 1, nx, ny, nz);
        v(vc, m, n, light, bx, by, bz, 1, 1, nx, ny, nz);
        v(vc, m, n, light, cx, cy, cz, 1, 0, nx, ny, nz);
        v(vc, m, n, light, dx, dy, dz, 0, 0, nx, ny, nz);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
