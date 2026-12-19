package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

/**
 * Famished and starving skins from BTW CE 3.1.1 (CC BY 4.0, see CREDITS.md): a layer drawn over the vanilla skin that repaints the model
 * with the BTW texture when the server says the animal is hungry (wolves only when starving). Needs a playtest.
 */
public final class HungerSkins {
    private HungerSkins() {}

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/hunger/" + name + ".png");
    }

    private static String suffix(int level) {
        return level >= 2 ? "starving" : "famished";
    }

    /** Texture name (without folder and extension) for an animal at a hunger level, or null for the normal skin. */
    public static String skinName(LivingEntity e, int level) {
        if (level <= 0) {
            return null;
        }
        if (e instanceof MushroomCow) return "mooshroom_" + suffix(level);
        if (e instanceof Cow) return "cow_" + suffix(level);
        if (e instanceof Pig) return "pig_" + suffix(level);
        if (e instanceof Sheep) return "sheep_" + suffix(level);
        if (e instanceof Chicken) return "chicken_" + suffix(level);
        if (e instanceof Donkey) return "donkey_" + suffix(level);
        if (e instanceof Mule) return "mule_" + suffix(level);
        if (e instanceof Horse h) return "horse_" + h.getVariant().name().replace("_", "").toLowerCase(Locale.ROOT) + "_" + suffix(level);
        if (e instanceof Wolf w) return level >= 2 ? (w.isTame() ? "wolf_tame_starving" : "wolf_wild_starving") : null;
        return null;
    }

    static final class Layer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        Layer(RenderLayerParent<T, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffer, int light, T e, float limb, float limbAmount, float partial,
                           float age, float yaw, float pitch) {
            if (e.isInvisible()) {
                return;
            }
            String name = skinName(e, ClientHunger.level(e.getId()));
            if (name != null) {
                renderColoredCutoutModel(getParentModel(), tex(name), stack, buffer, light, e, 1.0F, 1.0F, 1.0F);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        @SubscribeEvent
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (EntityType<?> type : new EntityType<?>[] {EntityType.COW, EntityType.MOOSHROOM, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN,
                    EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.WOLF}) {
                LivingEntityRenderer r = event.getRenderer((EntityType) type);
                if (r != null) {
                    r.addLayer(new Layer(r));
                }
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Cleanup {
        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientHunger.clear();
            ClientFat.clear();
        }
    }
}
