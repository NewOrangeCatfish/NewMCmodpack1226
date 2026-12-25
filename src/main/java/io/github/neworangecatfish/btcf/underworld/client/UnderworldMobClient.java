package io.github.neworangecatfish.btcf.underworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.underworld.mob.UnderworldMobs;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** How the Underworld's creatures look: the flower mobs are vanilla ones with our own vines and blossoms over them. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class UnderworldMobClient {
    private static final ResourceLocation ARROW = new ResourceLocation("textures/entity/projectiles/arrow.png");

    private UnderworldMobClient() {
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/" + name + ".png");
    }

    /** A second, see-through skin drawn over the model. */
    private static final class BloomLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final ResourceLocation blooms;

        BloomLayer(RenderLayerParent<T, M> parent, ResourceLocation blooms) {
            super(parent);
            this.blooms = blooms;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                float partialTick, float age, float headYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(blooms));
            getParentModel().renderToBuffer(pose, out, light, LivingEntityRenderer.getOverlayCoords(entity, 0.0F), 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(UnderworldMobs.FLOWER_ZOMBIE.get(), ctx -> {
            ZombieRenderer renderer = new ZombieRenderer(ctx);
            renderer.addLayer(new BloomLayer<>(renderer, texture("nm_flower_zombie_blooms")));
            return renderer;
        });
        event.registerEntityRenderer(UnderworldMobs.FLOWER_SKELETON.get(), ctx -> {
            SkeletonRenderer renderer = new SkeletonRenderer(ctx);
            renderer.addLayer(new BloomLayer<>(renderer, texture("nm_flower_skeleton_blooms")));
            return renderer;
        });
        event.registerEntityRenderer(UnderworldMobs.FLOWER_CREEPER.get(), ctx -> {
            CreeperRenderer renderer = new CreeperRenderer(ctx);
            renderer.addLayer(new BloomLayer<>(renderer, texture("nm_flower_creeper_blooms")));
            return renderer;
        });
        event.registerEntityRenderer(UnderworldMobs.BLIGHT_GRUB.get(), GrubRenderer::new);
        event.registerEntityRenderer(UnderworldMobs.AWAKENED_WITHER.get(), ctx -> {
            var renderer = new net.minecraft.client.renderer.entity.WitherBossRenderer(ctx);
            var cracks = texture("nm_awakened_wither_cracks");
            renderer.addLayer(new RenderLayer<net.minecraft.world.entity.boss.wither.WitherBoss,
                    net.minecraft.client.model.WitherBossModel<net.minecraft.world.entity.boss.wither.WitherBoss>>(renderer) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light,
                        net.minecraft.world.entity.boss.wither.WitherBoss boss, float limbSwing, float limbSwingAmount,
                        float partialTick, float age, float headYaw, float headPitch) {
                    if (!boss.isInvisible()) {
                        // drawn at full brightness, so the cracks glow
                        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(cracks)), 0xF000F0,
                                LivingEntityRenderer.getOverlayCoords(boss, 0.0F), 1.0F, 1.0F, 1.0F, 1.0F);
                    }
                }
            });
            return renderer;
        });
        event.registerEntityRenderer(UnderworldMobs.VOID_SQUID.get(),
                ctx -> new net.minecraft.client.renderer.entity.SquidRenderer<io.github.neworangecatfish.btcf.underworld.mob.VoidSquid>(
                        ctx, new net.minecraft.client.model.SquidModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.SQUID))) {
                    @Override
                    public ResourceLocation getTextureLocation(io.github.neworangecatfish.btcf.underworld.mob.VoidSquid squid) {
                        return texture("nm_void_squid");
                    }
                });
        event.registerEntityRenderer(UnderworldMobs.POLLEN_CLOUD.get(), NoopRenderer::new);
        event.registerEntityRenderer(UnderworldMobs.SPORE_ARROW.get(), ctx -> new ArrowRenderer<>(ctx) {
            @Override
            public ResourceLocation getTextureLocation(io.github.neworangecatfish.btcf.underworld.mob.SporeArrow arrow) {
                return ARROW;
            }
        });
    }

    /** A silverfish blown up to the grub's size, with the grub's own skin. */
    private static final class GrubRenderer extends net.minecraft.client.renderer.entity.MobRenderer<
            io.github.neworangecatfish.btcf.underworld.mob.BlightGrub,
            net.minecraft.client.model.SilverfishModel<io.github.neworangecatfish.btcf.underworld.mob.BlightGrub>> {
        private static final ResourceLocation SKIN = texture("nm_blight_grub");

        GrubRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new net.minecraft.client.model.SilverfishModel<>(bareBody(ctx)), 0.3F);
        }

        /**
         * The silverfish without the three plates on its back: the grub's skin has no see-through parts, so they would stand
         * on it as solid slabs.
         */
        private static net.minecraft.client.model.geom.ModelPart bareBody(EntityRendererProvider.Context ctx) {
            var root = ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.SILVERFISH);
            for (int i = 0; i < 3; i++) {
                root.getChild("layer" + i).visible = false;
            }
            return root;
        }

        @Override
        protected void scale(io.github.neworangecatfish.btcf.underworld.mob.BlightGrub grub, PoseStack pose, float partialTick) {
            pose.scale(1.7F, 2.0F, 1.4F);
        }

        @Override
        protected float getFlipDegrees(io.github.neworangecatfish.btcf.underworld.mob.BlightGrub grub) {
            return 180.0F;
        }

        @Override
        public ResourceLocation getTextureLocation(io.github.neworangecatfish.btcf.underworld.mob.BlightGrub grub) {
            return SKIN;
        }
    }
}
