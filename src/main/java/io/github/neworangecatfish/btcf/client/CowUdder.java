package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BTW CowUdderModel and CowRenderer: a cow holding milk draws a larger udder (a 4 x 6 x 3 box under the belly, texture offset 50,0,
 * the BTW CE texture `cow_udder.png`). The server says which cows hold milk. Not seen in a client yet: needs a playtest.
 */
public final class CowUdder {
    private CowUdder() {}

    private static final Map<Integer, Boolean> FULL = new ConcurrentHashMap<>();
    private static final ResourceLocation TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/cow/cow_udder.png");
    private static ModelPart udder;

    public static void set(int entityId, boolean got) {
        if (got) {
            FULL.put(entityId, true);
        } else {
            FULL.remove(entityId);
        }
    }

    public static boolean has(int entityId) {
        return FULL.containsKey(entityId);
    }

    private static ModelPart udder() {
        if (udder == null) {
            udder = new ModelPart(List.of(new ModelPart.Cube(50, 0, -2.0F, 2.0F, -11.0F, 4.0F, 6.0F, 3.0F, 0.0F, 0.0F, 0.0F, false, 64.0F, 32.0F,
                    Set.of(Direction.values()))), Map.of());
            // the cow body is at (0, 5, 2) turned a quarter round forward; the udder box is cut in that body's space
            udder.loadPose(PartPose.offsetAndRotation(0.0F, 5.0F, 2.0F, (float) Math.PI / 2.0F, 0.0F, 0.0F));
        }
        return udder;
    }

    static final class Layer<M extends EntityModel<Cow>> extends RenderLayer<Cow, M> {
        Layer(RenderLayerParent<Cow, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffer, int light, Cow cow, float limb, float limbAmount, float partial,
                           float age, float yaw, float pitch) {
            if (cow.isBaby() || cow.isInvisible() || !has(cow.getId())) {
                return;
            }
            udder().render(stack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, LivingEntityRenderer.getOverlayCoords(cow, 0.0F));
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class UdderRegister {
        @SubscribeEvent
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            LivingEntityRenderer r = event.getRenderer((EntityType) EntityType.COW);
            if (r != null) {
                r.addLayer(new Layer(r));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class UdderCleanup {
        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            FULL.clear();
        }
    }
}
