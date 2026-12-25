package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.SpiderWebProjectile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** BTW SpiderWebRenderer: the spit is a half block square facing the camera, textured with `spider_spit.png` (BTW CE, CC BY 4.0). */
public class SpiderWebRenderer extends EntityRenderer<SpiderWebProjectile> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/spider/spider_spit.png");

    public SpiderWebRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SpiderWebProjectile web, float yaw, float partial, PoseStack stack, MultiBufferSource buffer, int light) {
        stack.pushPose();
        stack.scale(0.5F, 0.5F, 0.5F);
        stack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        stack.mulPose(Axis.YP.rotationDegrees(180.0F));
        PoseStack.Pose pose = stack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        vertex(vc, m, n, light, -0.5F, -0.25F, 0, 1);
        vertex(vc, m, n, light, 0.5F, -0.25F, 1, 1);
        vertex(vc, m, n, light, 0.5F, 0.75F, 1, 0);
        vertex(vc, m, n, light, -0.5F, 0.75F, 0, 0);
        stack.popPose();
        super.render(web, yaw, partial, stack, buffer, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float x, float y, float u, float v) {
        vc.vertex(m, x, y, 0.0F).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(SpiderWebProjectile web) {
        return TEXTURE;
    }
}
