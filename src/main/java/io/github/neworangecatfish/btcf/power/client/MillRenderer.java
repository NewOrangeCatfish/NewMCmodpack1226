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
import io.github.neworangecatfish.btcf.power.WindMillEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the three mills as boxes with the BTW CE wood, cloth and water wheel textures (CC BY 4.0, see CREDITS.md).
 * Box sizes and positions follow the BTW CE models (read from the BTW CE source); the code is ours.
 */
public class MillRenderer extends EntityRenderer<MillEntity> {
    public enum Style { WIND, VERTICAL_WIND, WATER }

    private static final ResourceLocation WOOD = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/windmill_wood_horizontal.png");
    private static final ResourceLocation WOOD_V = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/windmill_wood_vertical.png");
    private static final ResourceLocation CLOTH = new ResourceLocation("minecraft", "textures/block/white_wool.png");

    private static final ResourceLocation WATER_WHEEL = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/water_wheel.png");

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
                box(ps, buf.getBuffer(RenderType.entityCutout(WOOD)), -0.2f, -0.2f, -0.2f, 0.2f, 0.2f, 0.2f, light, 1f, 1f, 1f);
                for (int i = 0; i < 4; i++) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees(90f * i));
                    // shaft: 4 px square, from 2.5 px to 99.5 px (BTW CE model)
                    box(ps, buf.getBuffer(RenderType.entityCutout(WOOD)), -0.125f, 0.156f, -0.125f, 0.125f, 6.22f, 0.125f, light, 1f, 1f, 1f);
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(-15f));
                    float[] c = e instanceof WindMillEntity w ? DyeColor.byId(w.getBladeColor(i)).getTextureDiffuseColors() : new float[] {1f, 1f, 1f};
                    // blade: 16 px wide, 84 px long, 1 px thick, starts 15 px out, tilted 15 degrees
                    box(ps, buf.getBuffer(RenderType.entityCutout(CLOTH)), 0.11f, 0.94f, -0.03f, 1.11f, 6.19f, 0.03f, light, c[0], c[1], c[2]);
                    ps.popPose();
                    ps.popPose();
                }
            }
            case VERTICAL_WIND -> {
                // BTW CE geometry (pixels, 16 per block, 16 x 16 textures): 8 shafts at radius 70.4, spokes and rim
                // segments at the top and bottom (y +-52.9), 8 sails 100 x 20 x 1 at radius 70.4.
                ps.mulPose(Axis.YP.rotationDegrees(angle));
                // one pass per texture: asking the buffer source for another render type ends the one before it, so a
                // consumer kept from an earlier getBuffer call would draw with the last texture asked for
                var woodV = buf.getBuffer(RenderType.entityCutout(WOOD_V));
                for (int i = 0; i < 8; i++) { // columns
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(45f * i));
                    cuboid(ps, woodV, 68.4f, -54f, -2f, 4, 108, 4, 16, 16, light, 1f, 1f, 1f);
                    ps.popPose();
                }
                var wood = buf.getBuffer(RenderType.entityCutout(WOOD));
                for (int i = 0; i < 8; i++) { // spokes and rims
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(45f * i));
                    cuboid(ps, wood, 2f, -52.9f, -1f, 67, 2, 2, 16, 16, light, 1f, 1f, 1f);
                    cuboid(ps, wood, 2f, 50.9f, -1f, 67, 2, 2, 16, 16, light, 1f, 1f, 1f);
                    ps.popPose();
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(45f * i + 22.5f));
                    cuboid(ps, wood, 64.9f, -52.9f, -26f, 2, 2, 52, 16, 16, light, 1f, 1f, 1f);
                    cuboid(ps, wood, 64.9f, 50.9f, -26f, 2, 2, 52, 16, 16, light, 1f, 1f, 1f);
                    ps.popPose();
                }
                var cloth = buf.getBuffer(RenderType.entityCutout(CLOTH));
                for (int i = 0; i < 8; i++) { // sails
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(45f * i));
                    cuboid(ps, cloth, 70.4f, -50f, -20f, 1, 100, 20, 16, 16, light, 1f, 1f, 1f);
                    ps.popPose();
                }
            }
            case WATER -> {
                // BTW CE geometry (pixels, texture 64 x 32): 8 spokes 36 x 2 x 14 from radius 2.5, and a rim of 8
                // paddles 23 x 2 x 12 on an octagon of radius 30.
                if (e.getMillAxis() == Direction.Axis.X) ps.mulPose(Axis.YP.rotationDegrees(90f));
                ps.mulPose(Axis.ZP.rotationDegrees(angle));
                var vc = buf.getBuffer(RenderType.entityCutout(WATER_WHEEL));
                for (int i = 0; i < 8; i++) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees(45f * i));
                    cuboid(ps, vc, 2.5f, -1f, -7f, 36, 2, 14, 64, 32, light, 1f, 1f, 1f);
                    ps.popPose();
                    double a = Math.toRadians(45.0 * i);
                    ps.pushPose();
                    ps.translate(30.0 * Math.cos(a) / 16.0, 30.0 * Math.sin(a) / 16.0, 0.0);
                    ps.mulPose(Axis.ZP.rotationDegrees(112.5f + 45f * i));
                    cuboid(ps, vc, 0f, -1f, -6f, 23, 2, 12, 64, 32, light, 1f, 1f, 1f);
                    ps.popPose();
                }
            }
        }
        ps.popPose();
        super.render(e, yaw, partial, ps, buf, light);
    }

    /**
     * A box given in pixels (16 per block) with Minecraft's usual box texture layout starting at (0, 0) of a
     * texW x texH texture, like BTW CE's models.
     */
    private static void cuboid(PoseStack ps, VertexConsumer vc, float px, float py, float pz, float w, float h, float d,
                               float texW, float texH, int light, float r, float g, float b) {
        float x0 = px / 16f, y0 = py / 16f, z0 = pz / 16f, x1 = (px + w) / 16f, y1 = (py + h) / 16f, z1 = (pz + d) / 16f;
        float u1 = 0, u2 = d, u3 = d + w, u4 = d + w + w, u5 = d + w + d, u6 = d + w + d + w;
        float v1 = 0, v2 = d, v3 = d + h;
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        uvQuad(vc, m, n, light, r, g, b, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, u2 / texW, v1 / texH, u3 / texW, v2 / texH); // up
        uvQuad(vc, m, n, light, r, g, b, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, u3 / texW, v1 / texH, u4 / texW, v2 / texH); // down
        uvQuad(vc, m, n, light, r, g, b, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1, u2 / texW, v2 / texH, u3 / texW, v3 / texH); // north
        uvQuad(vc, m, n, light, r, g, b, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1, u5 / texW, v2 / texH, u6 / texW, v3 / texH); // south
        uvQuad(vc, m, n, light, r, g, b, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0, u1 / texW, v2 / texH, u2 / texW, v3 / texH); // west
        uvQuad(vc, m, n, light, r, g, b, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0, u3 / texW, v2 / texH, u5 / texW, v3 / texH); // east
    }

    private static void uvQuad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float r, float g, float b,
                               float ax, float ay, float az, float bx, float by, float bz,
                               float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz,
                               float ua, float va, float ub, float vb) {
        v(vc, m, n, light, r, g, b, ax, ay, az, ua, vb, nx, ny, nz);
        v(vc, m, n, light, r, g, b, bx, by, bz, ub, vb, nx, ny, nz);
        v(vc, m, n, light, r, g, b, cx, cy, cz, ub, va, nx, ny, nz);
        v(vc, m, n, light, r, g, b, dx, dy, dz, ua, va, nx, ny, nz);
    }

    private static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int light, float r, float g, float b) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        quad(vc, m, n, light, r, g, b, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0); // up
        quad(vc, m, n, light, r, g, b, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0); // down
        quad(vc, m, n, light, r, g, b, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1); // north
        quad(vc, m, n, light, r, g, b, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1); // south
        quad(vc, m, n, light, r, g, b, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0); // west
        quad(vc, m, n, light, r, g, b, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0); // east
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float r, float g, float b,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz) {
        v(vc, m, n, light, r, g, b, ax, ay, az, 0, 1, nx, ny, nz);
        v(vc, m, n, light, r, g, b, bx, by, bz, 1, 1, nx, ny, nz);
        v(vc, m, n, light, r, g, b, cx, cy, cz, 1, 0, nx, ny, nz);
        v(vc, m, n, light, r, g, b, dx, dy, dz, 0, 0, nx, ny, nz);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float r, float g, float b, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(r, g, b, 1f).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
