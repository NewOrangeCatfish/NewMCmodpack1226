package io.github.neworangecatfish.btcf.mite.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mite.AcidCube;
import io.github.neworangecatfish.btcf.mite.EarthElemental;
import io.github.neworangecatfish.btcf.mite.Hellhound;
import io.github.neworangecatfish.btcf.mite.MiteMobs;
import io.github.neworangecatfish.btcf.mite.VampireBat;
import java.util.function.Function;
import net.minecraft.client.model.AbstractZombieModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.EntityModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renderers of the mobs after MITE: vanilla shapes with skins repainted at run time ({@link MiteSkins}). Needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MiteClient {
    private MiteClient() {}

    private static final String ZOMBIE = "entity/zombie/zombie";
    private static final String SKELETON = "entity/skeleton/skeleton";
    private static final String SPIDER = "entity/spider/spider";
    private static final String BAT = "entity/bat";

    /** Where a humanoid face has its eyes, on a skin 64 wide. */
    private static final int[] FACE_EYES = {9, 12, 10, 12, 13, 12, 14, 12};

    /** Glowing pixels over the model. */
    private static final class Glow<T extends Entity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final java.util.function.Supplier<ResourceLocation> texture;

        Glow(RenderLayerParent<T, M> parent, java.util.function.Supplier<ResourceLocation> texture) {
            super(parent);
            this.texture = texture;
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, T e, float limb, float limbAmount, float partial,
                           float age, float yaw, float pitch) {
            if (e.isInvisible()) {
                return;
            }
            VertexConsumer buffer = buffers.getBuffer(RenderType.eyes(texture.get()));
            getParentModel().renderToBuffer(stack, buffer, 15728640, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** A man-shaped monster: zombie or skeleton limbs, armour and held items, its own skin and size. */
    private static class Humanoid<T extends Monster> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final Function<T, ResourceLocation> skin;
        private final float size;
        private final boolean seeThrough;

        Humanoid(EntityRendererProvider.Context ctx, boolean thin, float size, boolean seeThrough, Function<T, ResourceLocation> skin) {
            super(ctx, model(ctx, thin ? ModelLayers.SKELETON : ModelLayers.ZOMBIE), seeThrough ? 0.0F : 0.5F * size);
            this.skin = skin;
            this.size = size;
            this.seeThrough = seeThrough;
            addLayer(new HumanoidArmorLayer<>(this,
                    new HumanoidModel<>(ctx.bakeLayer(thin ? ModelLayers.SKELETON_INNER_ARMOR : ModelLayers.ZOMBIE_INNER_ARMOR)),
                    new HumanoidModel<>(ctx.bakeLayer(thin ? ModelLayers.SKELETON_OUTER_ARMOR : ModelLayers.ZOMBIE_OUTER_ARMOR)),
                    ctx.getModelManager()));
        }

        private static <T extends Monster> HumanoidModel<T> model(EntityRendererProvider.Context ctx, ModelLayerLocation layer) {
            return new AbstractZombieModel<T>(ctx.bakeLayer(layer)) {
                @Override
                public boolean isAggressive(T e) {
                    return e.isAggressive();
                }
            };
        }

        Humanoid<T> eyes(String key, int argb, int height) {
            addLayer(new Glow<>(this, () -> MiteSkins.eyes(key, 64, height, argb, FACE_EYES)));
            return this;
        }

        @Override
        public ResourceLocation getTextureLocation(T e) {
            return skin.apply(e);
        }

        @Override
        protected RenderType getRenderType(T e, boolean visible, boolean translucent, boolean glowing) {
            return seeThrough && visible ? RenderType.entityTranslucent(getTextureLocation(e))
                    : super.getRenderType(e, visible, translucent, glowing);
        }

        @Override
        protected void scale(T e, PoseStack stack, float partial) {
            stack.scale(size, size, size);
        }
    }

    private static <T extends Spider> SpiderRenderer<T> spider(EntityRendererProvider.Context ctx, float size, boolean seeThrough,
                                                               java.util.function.Supplier<ResourceLocation> skin) {
        return new SpiderRenderer<T>(ctx) {
            @Override
            public ResourceLocation getTextureLocation(T e) {
                return skin.get();
            }

            @Override
            protected RenderType getRenderType(T e, boolean visible, boolean translucent, boolean glowing) {
                return seeThrough && visible ? RenderType.entityTranslucent(getTextureLocation(e))
                        : super.getRenderType(e, visible, translucent, glowing);
            }

            @Override
            protected void scale(T e, PoseStack stack, float partial) {
                stack.scale(size, size, size);
            }
        };
    }

    private static final class HoundRenderer extends MobRenderer<Hellhound, MiteModels.HoundModel> {
        HoundRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new MiteModels.HoundModel(ctx.bakeLayer(ModelLayers.WOLF)), 0.5F);
            addLayer(new Glow<>(this, () -> MiteSkins.eyes("hellhound_eyes", 64, 32, 0xFFFFA020, 5, 6, 8, 6)));
        }

        @Override
        public ResourceLocation getTextureLocation(Hellhound e) {
            return MiteSkins.tinted("hellhound", "entity/wolf/wolf_angry", 0x3A1208, 0x9A3A14, -1);
        }

        @Override
        protected void scale(Hellhound e, PoseStack stack, float partial) {
            stack.scale(1.15F, 1.15F, 1.15F);
        }
    }

    private static final class VampireRenderer extends MobRenderer<VampireBat, MiteModels.VampireModel> {
        VampireRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new MiteModels.VampireModel(ctx.bakeLayer(ModelLayers.BAT)), 0.25F);
        }

        @Override
        public ResourceLocation getTextureLocation(VampireBat e) {
            return e.nightwing() ? MiteSkins.tinted("nightwing", BAT, 0x0A0A12, 0x383848, -1)
                    : MiteSkins.tinted("vampire_bat", BAT, 0x4A0C0C, 0xA83030, -1);
        }

        @Override
        protected void scale(VampireBat e, PoseStack stack, float partial) {
            float size = e.getType() == MiteMobs.GIANT_VAMPIRE_BAT.get() ? 0.8F : e.nightwing() ? 0.55F : 0.4F;
            stack.scale(size, size, size);
        }
    }

    private static final class CubeRenderer extends SlimeRenderer {
        CubeRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(Slime slime) {
            String source = "entity/slime/slime";
            return switch (((AcidCube) slime).kind()) {
                case JELLY -> MiteSkins.tinted("jelly", source, 0xA87818, 0xF4D878, -1);
                case BLOB -> MiteSkins.tinted("blob", source, 0x801010, 0xE86050, -1);
                case OOZE -> MiteSkins.tinted("ooze", source, 0x505854, 0xB0B8B4, -1);
                case PUDDING -> MiteSkins.tinted("pudding", source, 0x120E12, 0x484050, -1);
            };
        }
    }

    private static ResourceLocation rock(EarthElemental e) {
        return MiteSkins.tiled("earth_" + e.kind().block(), e.kind().block());
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MiteMobs.GHOUL.get(), ctx -> new Humanoid<>(ctx, false, 0.95F, false,
                e -> MiteSkins.tinted("ghoul", ZOMBIE, 0x6F7F68, 0xCCD4B4, -1)).eyes("ghoul_eyes", 0xFFE02020, 64));
        event.registerEntityRenderer(MiteMobs.WIGHT.get(), ctx -> new Humanoid<>(ctx, false, 1.05F, true,
                e -> MiteSkins.tinted("wight", ZOMBIE, 0x5A7490, 0xDCEBFA, 220)).eyes("wight_eyes", 0xFF60E8FF, 64));
        event.registerEntityRenderer(MiteMobs.REVENANT.get(), ctx -> new Humanoid<>(ctx, false, 1.05F, false,
                e -> MiteSkins.tinted("revenant", ZOMBIE, 0x3C4834, 0x8C9A78, -1)));
        event.registerEntityRenderer(MiteMobs.SHADOW.get(), ctx -> new Humanoid<>(ctx, false, 1.0F, true,
                e -> MiteSkins.tinted("shadow", ZOMBIE, 0x040408, 0x181820, 210)).eyes("shadow_eyes", 0xFF6A5A80, 64));
        event.registerEntityRenderer(MiteMobs.INVISIBLE_STALKER.get(), ctx -> new Humanoid<>(ctx, false, 1.0F, true,
                e -> MiteSkins.tinted("invisible_stalker", ZOMBIE, 0x90A4B8, 0xE8F4FF, 30)));
        event.registerEntityRenderer(MiteMobs.FIRE_ELEMENTAL.get(), ctx -> new Humanoid<io.github.neworangecatfish.btcf.mite.FireElemental>(ctx, false, 1.0F, false,
                e -> MiteSkins.tinted("fire_elemental", ZOMBIE, 0xD8500A, 0xFFE880, -1)) {
            @Override
            protected int getBlockLightLevel(io.github.neworangecatfish.btcf.mite.FireElemental e, BlockPos pos) {
                return 15;
            }
        }.eyes("fire_elemental_eyes", 0xFFFFFFE0, 64));
        event.registerEntityRenderer(MiteMobs.EARTH_ELEMENTAL.get(), ctx -> new Humanoid<>(ctx, false, 1.15F, false,
                MiteClient::rock).eyes("earth_elemental_eyes", 0xFFE08820, 64));
        event.registerEntityRenderer(MiteMobs.BONE_LORD.get(), ctx -> new Humanoid<>(ctx, true, 1.2F, false,
                e -> MiteSkins.tinted("bone_lord", SKELETON, 0x8A6C3C, 0xF4E4AC, -1)).eyes("bone_lord_eyes", 0xFFE01818, 32));

        event.registerEntityRenderer(MiteMobs.HELLHOUND.get(), HoundRenderer::new);
        event.registerEntityRenderer(MiteMobs.WOOD_SPIDER.get(), ctx -> spider(ctx, 0.65F, false,
                () -> MiteSkins.tinted("wood_spider", SPIDER, 0x4C3418, 0xA07844, -1)));
        event.registerEntityRenderer(MiteMobs.PHASE_SPIDER.get(), ctx -> spider(ctx, 1.0F, true,
                () -> MiteSkins.tinted("phase_spider", SPIDER, 0x3C1C60, 0xA070D8, 190)));
        for (EntityType<VampireBat> bat : java.util.List.of(MiteMobs.VAMPIRE_BAT.get(), MiteMobs.GIANT_VAMPIRE_BAT.get(),
                MiteMobs.NIGHTWING.get())) {
            event.registerEntityRenderer(bat, VampireRenderer::new);
        }
        for (EntityType<AcidCube> cube : java.util.List.of(MiteMobs.JELLY.get(), MiteMobs.BLOB.get(), MiteMobs.OOZE.get(),
                MiteMobs.PUDDING.get())) {
            event.registerEntityRenderer((EntityType) cube, (EntityRendererProvider) CubeRenderer::new);
        }
    }
}
