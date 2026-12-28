package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.squid.SquidRules;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Squid client side from BTW's SquidRenderer and SquidTentacleModel: the tentacle arm of an attack (a 2 x 16 x 2 pixel box, stretched
 * to the length of the arm and thinned as it goes out) and the head-crab pose (a squid riding a mob hangs upright over its head,
 * and the arm starts two thirds of the squid height lower). Uses the vanilla squid texture by name at run time. Needs a playtest.
 */
public final class SquidTentacleRender {
    private SquidTentacleRender() {}

    private static final ResourceLocation SQUID_TEXTURE = new ResourceLocation("textures/entity/squid/squid.png");
    private static final ResourceLocation VOID_SQUID_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/nm_void_squid.png");
    private static ModelPart arm;

    private static ModelPart arm() {
        if (arm == null) {
            arm = new ModelPart(List.of(new ModelPart.Cube(48, 0, -1.0F, 0.0F, -1.0F, 2.0F, 16.0F, 2.0F, 0.0F, 0.0F, 0.0F, false, 64.0F, 32.0F,
                    Set.of(Direction.values()))), Map.of());
        }
        return arm;
    }

    /** Width of the arm in the BTW renderer: 1 - 0.6 x sin(progress), never above 1. */
    public static float widthScale(double tick) {
        return (float) Math.min(1.0, 1.0 - 0.6 * SquidRules.tipFraction((int) Math.floor(tick)));
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void pre(RenderLivingEvent.Pre<?, ?> event) {
            if (event.getEntity() instanceof Squid squid && squid.isPassenger()) {
                // head crab pose: upright, tentacles hanging down over the carrier's head
                squid.xBodyRot = 0.0F;
                squid.xBodyRotO = 0.0F;
                squid.zBodyRot = 0.0F;
                squid.zBodyRotO = 0.0F;
            }
        }

        @SubscribeEvent
        public static void post(RenderLivingEvent.Post<?, ?> event) {
            if (!(event.getEntity() instanceof Squid squid)) {
                return;
            }
            ClientSquid.Attack a = ClientSquid.get(squid.getId());
            if (a == null) {
                return;
            }
            float partial = event.getPartialTick();
            double tick = a.startTick() + (squid.level().getGameTime() - a.startTime()) + partial;
            if (tick >= SquidRules.TENTACLE_DURATION) {
                ClientSquid.end(squid.getId());
                return;
            }
            Vec3 pos = new Vec3(Mth.lerp(partial, squid.xOld, squid.getX()), Mth.lerp(partial, squid.yOld, squid.getY()),
                    Mth.lerp(partial, squid.zOld, squid.getZ()));
            boolean crab = squid.isPassenger();
            double srcY = crab ? -squid.getBbHeight() * 2.0F / 3.0F : squid.getBbHeight() / 2.0F;
            Vec3 center = pos.add(0, squid.getBbHeight() / 2.0, 0);
            double fraction = Math.sin(tick / SquidRules.TENTACLE_DURATION * Math.PI);
            Vec3 tipWorld = center.add(a.tip().subtract(center).scale(fraction));
            Vec3 src = new Vec3(0, srcY, 0);
            Vec3 tipLocal = tipWorld.subtract(pos);
            Vec3 d = tipLocal.subtract(src);
            double length = d.length();
            if (length < 1.0e-3) {
                return;
            }
            PoseStack stack = event.getPoseStack();
            stack.pushPose();
            stack.translate(src.x, src.y, src.z);
            stack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f((float) d.x, (float) d.y, (float) d.z).normalize()));
            float w = widthScale(tick);
            stack.scale(w, (float) length, w);
            ResourceLocation skin = squid instanceof io.github.neworangecatfish.btcf.underworld.mob.VoidSquid ? VOID_SQUID_TEXTURE : SQUID_TEXTURE;
            // the arm wears the body's skin, also in an eclipse
            VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(EclipseSkins.swap(skin, squid)));
            arm().render(stack, vc, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            stack.popPose();
        }

        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientSquid.clear();
        }
    }
}
