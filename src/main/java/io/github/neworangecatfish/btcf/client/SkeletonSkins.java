package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nightmare Mode skeleton variant skins (NM 1.1.6 art by elmi2305, MIT; see docs/assets-register.tsv): the server tells the client
 * which variant a skeleton in range is, and a layer repaints the vanilla model with the variant texture. Needs a playtest.
 */
public final class SkeletonSkins {
    private SkeletonSkins() {}

    private static final Map<Integer, Integer> VARIANTS = new ConcurrentHashMap<>();

    public static void set(int entityId, int variant) {
        if (variant <= 0) {
            VARIANTS.remove(entityId);
        } else {
            if (VARIANTS.size() > 4096) {
                VARIANTS.clear();
            }
            VARIANTS.put(entityId, variant);
        }
    }

    public static int variant(int entityId) {
        return VARIANTS.getOrDefault(entityId, 0);
    }

    public static void clear() {
        VARIANTS.clear();
    }

    /** Texture of a variant (ordinal of {@link SkeletonVariant}), or null for a plain skeleton. */
    public static ResourceLocation texture(int ordinal) {
        SkeletonVariant[] all = SkeletonVariant.values();
        if (ordinal <= 0 || ordinal >= all.length) {
            return null;
        }
        return new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/skeleton_variant/" + all[ordinal].name().toLowerCase(Locale.ROOT) + ".png");
    }

    static final class Layer<T extends AbstractSkeleton, M extends EntityModel<T>> extends RenderLayer<T, M> {
        Layer(RenderLayerParent<T, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffer, int light, T e, float limb, float limbAmount, float partial,
                           float age, float yaw, float pitch) {
            if (e.isInvisible()) {
                return;
            }
            ResourceLocation tex = texture(variant(e.getId()));
            if (tex != null) {
                renderColoredCutoutModel(getParentModel(), EclipseSkins.swap(tex, e), stack, buffer, light, e, 1.0F, 1.0F, 1.0F);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class SkeletonRegister {
        @SubscribeEvent
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            LivingEntityRenderer r = event.getRenderer((EntityType) EntityType.SKELETON);
            if (r != null) {
                r.addLayer(new Layer(r));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class SkeletonCleanup {
        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            clear();
        }
    }
}
