package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.DireWolf;
import io.github.neworangecatfish.btcf.mob.JungleSpider;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client renderers of the BTW mobs. Dire wolf, jungle spider and villager skins are BTW CE 3.1.1 art (CC BY 4.0, see CREDITS.md);
 * the blacksmith has no BTW skin in the jar, so it uses the vanilla villager and armorer textures by name (nothing of Mojang's is
 * copied into the repo). Needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BtcfClientMobs {
    private BtcfClientMobs() {}

    static final ResourceLocation JUNGLE_SPIDER_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/jungle_spider/jungle_spider.png");
    static final ResourceLocation VOID_CREEPER_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/void_creeper/void_creeper.png");
    static final ResourceLocation CREEPER_GHAST_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/creeper_ghast/creeper_ghast.png");
    static final ResourceLocation FIRE_SPIDER_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/fire_spider/fire_spider.png");
    static final ResourceLocation BLACK_WIDOW_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/black_widow/black_widow.png");
    static final ResourceLocation RADIOACTIVE_ENDERMAN_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/radioactive_enderman/radioactive_enderman.png");
    static final ResourceLocation MUSH_WORM_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/mush_worm/mush_worm.png");
    static final ResourceLocation OBSIDIAN_FISH_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/obsidian_fish/obsidian_fish.png");
    static final ResourceLocation STONE_ZOMBIE_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/stone_zombie/stone_zombie.png");
    static final ResourceLocation INFERNO_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/skeleton_variant/melted.png");
    static final ResourceLocation DROWNED_SKELETON_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/skeleton_variant/drowned.png");
    static final ResourceLocation FIRE_CREEPER_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/fire_creeper/fire_creeper.png");
    static final ResourceLocation ZOMBIE_IMPOSTER_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/zombie_imposter/zombie_imposter.png");
    static final ResourceLocation FAUX_VILLAGER_TEXTURE = new ResourceLocation("minecraft", "textures/entity/wandering_trader.png");
    static final ResourceLocation SHADOW_ZOMBIE_TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/shadow_zombie/shadow_zombie.png");
    public static final ModelLayerLocation DIRE_WOLF_LAYER = new ModelLayerLocation(new ResourceLocation(BtcfInfo.MOD_ID, "dire_wolf"), "main");

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DIRE_WOLF_LAYER, DireWolfModel::createBodyLayer);
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BtcfMobs.DIRE_WOLF.get(), DireWolfRenderer::new);
        event.registerEntityRenderer(BtcfMobs.JUNGLE_SPIDER.get(), ctx -> new SpiderRenderer<JungleSpider>(ctx) {
            {
                // BTW JungleSpiderEntity.doEyesGlow is false: no glowing eyes
                this.layers.removeIf(l -> l instanceof net.minecraft.client.renderer.entity.layers.SpiderEyesLayer);
            }

            @Override
            protected void scale(JungleSpider spider, PoseStack stack, float partial) {
                stack.scale(0.5F, 0.5F, 0.5F);
            }

            @Override
            public ResourceLocation getTextureLocation(JungleSpider spider) {
                return JUNGLE_SPIDER_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.FIRE_CREEPER.get(), ctx -> new net.minecraft.client.renderer.entity.CreeperRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Creeper creeper) {
                return FIRE_CREEPER_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.BLOOD_ZOMBIE.get(), net.minecraft.client.renderer.entity.ZombieRenderer::new);
        event.registerEntityRenderer(BtcfMobs.SHADOW_ZOMBIE.get(), ctx -> new net.minecraft.client.renderer.entity.ZombieRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Zombie zombie) {
                return SHADOW_ZOMBIE_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.ZOMBIE_IMPOSTER.get(), ctx -> new net.minecraft.client.renderer.entity.ZombieRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Zombie zombie) {
                return ZOMBIE_IMPOSTER_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.FAUX_VILLAGER.get(), FauxVillagerRenderer::new);
        event.registerEntityRenderer(BtcfMobs.NITRO_CREEPER.get(), net.minecraft.client.renderer.entity.CreeperRenderer::new);
        event.registerEntityRenderer(BtcfMobs.OBSIDIAN_CREEPER.get(), net.minecraft.client.renderer.entity.CreeperRenderer::new);
        event.registerEntityRenderer(BtcfMobs.LIGHTNING_CREEPER.get(), net.minecraft.client.renderer.entity.CreeperRenderer::new);
        event.registerEntityRenderer(BtcfMobs.GEL_CREEPER.get(), net.minecraft.client.renderer.entity.CreeperRenderer::new);
        event.registerEntityRenderer(BtcfMobs.DUNG_CREEPER.get(), net.minecraft.client.renderer.entity.CreeperRenderer::new);
        event.registerEntityRenderer(BtcfMobs.VOID_CREEPER.get(), ctx -> new net.minecraft.client.renderer.entity.CreeperRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Creeper creeper) {
                return VOID_CREEPER_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.CREEPER_GHAST.get(), ctx -> new net.minecraft.client.renderer.entity.GhastRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Ghast ghast) {
                return CREEPER_GHAST_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.FIRE_SPIDER.get(), ctx -> new net.minecraft.client.renderer.entity.SpiderRenderer<io.github.neworangecatfish.btcf.mob.FireSpider>(ctx) {
            @Override
            public ResourceLocation getTextureLocation(io.github.neworangecatfish.btcf.mob.FireSpider e) {
                return FIRE_SPIDER_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.BLACK_WIDOW.get(), ctx -> new net.minecraft.client.renderer.entity.SpiderRenderer<io.github.neworangecatfish.btcf.mob.BlackWidow>(ctx) {
            @Override
            public ResourceLocation getTextureLocation(io.github.neworangecatfish.btcf.mob.BlackWidow e) {
                return BLACK_WIDOW_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.RADIOACTIVE_ENDERMAN.get(), ctx -> new net.minecraft.client.renderer.entity.EndermanRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.EnderMan e) {
                return RADIOACTIVE_ENDERMAN_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.INFERNO.get(), ctx -> new net.minecraft.client.renderer.entity.SkeletonRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.AbstractSkeleton e) {
                return INFERNO_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.DROWNED_SKELETON.get(), ctx -> new net.minecraft.client.renderer.entity.SkeletonRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.AbstractSkeleton e) {
                return DROWNED_SKELETON_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.STONE_ZOMBIE.get(), ctx -> new net.minecraft.client.renderer.entity.ZombieRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Zombie e) {
                return STONE_ZOMBIE_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.MUSH_WORM.get(), ctx -> new net.minecraft.client.renderer.entity.SilverfishRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Silverfish e) {
                return MUSH_WORM_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.OBSIDIAN_FISH.get(), ctx -> new net.minecraft.client.renderer.entity.SilverfishRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Silverfish e) {
                return OBSIDIAN_FISH_TEXTURE;
            }
        });
        event.registerEntityRenderer(BtcfMobs.BLACK_HOLE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(BtcfVillagers.VILLAGER.get(), BtcfVillagerRenderer::new);
        event.registerEntityRenderer(BtcfMobs.SPIDER_WEB.get(), SpiderWebRenderer::new);
    }

    static final class DireWolfRenderer extends MobRenderer<DireWolf, DireWolfModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/dire_wolf/beast.png");
        private static final ResourceLocation EYES = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/dire_wolf/beast_eyes.png");

        DireWolfRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DireWolfModel(ctx.bakeLayer(DIRE_WOLF_LAYER)), 0.7F);
            addLayer(new EyesLayer<DireWolf, DireWolfModel>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(EYES);
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(DireWolf wolf) {
            return TEXTURE;
        }

        @Override
        protected void scale(DireWolf wolf, PoseStack stack, float partial) {
            stack.scale(1.5F, 1.5F, 1.5F);
        }
    }

    /** BTW dire wolf model: the 1.6.4 wolf layout with a mane (the vanilla WolfModel only accepts Wolf entities). */
    static final class DireWolfModel extends EntityModel<DireWolf> {
        private final ModelPart root, head, body, mane, tail, leg0, leg1, leg2, leg3;

        DireWolfModel(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            body = root.getChild("body");
            mane = root.getChild("mane");
            tail = root.getChild("tail");
            leg0 = root.getChild("leg0");
            leg1 = root.getChild("leg1");
            leg2 = root.getChild("leg2");
            leg3 = root.getChild("leg3");
        }

        static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition p = mesh.getRoot();
            p.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3F, -3F, -2F, 6, 6, 4)
                    .texOffs(16, 14).addBox(-3F, -5F, 0F, 2, 2, 1).texOffs(16, 14).addBox(1F, -5F, 0F, 2, 2, 1)
                    .texOffs(0, 10).addBox(-1.5F, 0F, -5F, 3, 3, 4), PartPose.offset(-1F, 13.5F, -7F));
            p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(18, 14).addBox(-4F, -2F, -3F, 6, 9, 6),
                    PartPose.offsetAndRotation(0F, 14F, 2F, ((float) Math.PI / 2F), 0F, 0F));
            p.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(21, 0).addBox(-4F, -3F, -3F, 8, 6, 7),
                    PartPose.offsetAndRotation(-1F, 14F, -3F, ((float) Math.PI / 2F), 0F, 0F));
            CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 18).addBox(-1F, 0F, -1F, 2, 8, 2);
            p.addOrReplaceChild("leg0", leg, PartPose.offset(-2.5F, 16F, 7F));
            p.addOrReplaceChild("leg1", leg, PartPose.offset(0.5F, 16F, 7F));
            p.addOrReplaceChild("leg2", leg, PartPose.offset(-2.5F, 16F, -4F));
            p.addOrReplaceChild("leg3", leg, PartPose.offset(0.5F, 16F, -4F));
            p.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(9, 18).addBox(-1F, 0F, -1F, 2, 8, 2),
                    PartPose.offsetAndRotation(-1F, 12F, 8F, ((float) Math.PI / 5F), 0F, 0F));
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(DireWolf wolf, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            head.xRot = headPitch * ((float) Math.PI / 180F);
            head.yRot = netHeadYaw * ((float) Math.PI / 180F);
            leg0.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
            leg1.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
            leg2.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
            leg3.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        }

        @Override
        public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
            root.render(stack, buffer, light, overlay, r, g, b, a);
        }
    }

    /** Faux Villager: the villager model with the Nightmare Mode skin. */
    static final class FauxVillagerRenderer extends MobRenderer<io.github.neworangecatfish.btcf.mob.FauxVillager, VillagerModel<io.github.neworangecatfish.btcf.mob.FauxVillager>> {
        FauxVillagerRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new VillagerModel<>(ctx.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(io.github.neworangecatfish.btcf.mob.FauxVillager villager) {
            return FAUX_VILLAGER_TEXTURE;
        }
    }

    /** Villager renderer: BTW skins per profession, the vanilla villager plus armorer overlay for the blacksmith. */
    static final class BtcfVillagerRenderer extends MobRenderer<BtcfVillager, VillagerModel<BtcfVillager>> {
        private static final ResourceLocation BASE = new ResourceLocation("minecraft", "textures/entity/villager/villager.png");
        private static final ResourceLocation ARMORER = new ResourceLocation("minecraft", "textures/entity/villager/profession/armorer.png");
        private static final ResourceLocation CLOTHES_FARMER = new ResourceLocation("minecraft", "textures/entity/villager/profession/farmer.png");
        private static final ResourceLocation CLOTHES_LIBRARIAN = new ResourceLocation("minecraft", "textures/entity/villager/profession/librarian.png");
        private static final ResourceLocation CLOTHES_CLERIC = new ResourceLocation("minecraft", "textures/entity/villager/profession/cleric.png");
        private static final ResourceLocation CLOTHES_BUTCHER = new ResourceLocation("minecraft", "textures/entity/villager/profession/butcher.png");

        BtcfVillagerRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new VillagerModel<>(ctx.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
            addLayer(new CustomHeadLayer<>(this, ctx.getModelSet(), ctx.getItemInHandRenderer()));
            addLayer(new CrossedArmsItemLayer<>(this, ctx.getItemInHandRenderer()));
            addLayer(new OverlayLayer(this));
        }

        private static ResourceLocation btcf(String name) {
            return new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/villager/" + name + ".png");
        }

        /**
         * Skin by profession. BTW CE's farmer, librarian, priest and butcher skins are edits of Mojang skins, so none is stored: those
         * villagers use the vanilla villager skin and {@link OverlayLayer} draws the vanilla profession clothes over it.
         */
        static ResourceLocation skin(String profession, int level) {
            if (profession == null) {
                return BASE;
            }
            return switch (profession) {
                case "merchant" -> btcf("merchant");
                default -> BASE;
            };
        }

        @Override
        public ResourceLocation getTextureLocation(BtcfVillager villager) {
            return skin(villager.btcfProfessionName(), villager.getVillagerData().getLevel());
        }

        @Override
        protected void scale(BtcfVillager villager, PoseStack stack, float partial) {
            float s = 0.9375F;
            if (villager.isBaby()) {
                s *= 0.5F;
                shadowRadius = 0.25F;
            } else {
                shadowRadius = 0.5F;
            }
            stack.scale(s, s, s);
        }

        /** Glowing priest eyes (BTW art) and the vanilla armorer clothes for the blacksmith. */
        static final class OverlayLayer extends RenderLayer<BtcfVillager, VillagerModel<BtcfVillager>> {
            private final ResourceLocation eyes = btcf("priest_leveled_eyes");

            OverlayLayer(RenderLayerParent<BtcfVillager, VillagerModel<BtcfVillager>> parent) {
                super(parent);
            }

            @Override
            public void render(PoseStack stack, MultiBufferSource buffer, int light, BtcfVillager v, float limb, float limbAmount,
                               float partial, float age, float yaw, float pitch) {
                if (v.isInvisible()) {
                    return;
                }
                // vanilla's robe is a layer of its own (by biome type), under the profession's apron or hat
                String type = BuiltInRegistries.VILLAGER_TYPE.getKey(v.getVillagerData().getType()).getPath();
                renderColoredCutoutModel(getParentModel(), new ResourceLocation("minecraft", "textures/entity/villager/type/" + type + ".png"),
                        stack, buffer, light, v, 1.0F, 1.0F, 1.0F);
                String p = v.btcfProfessionName();
                ResourceLocation clothes = p == null ? null : switch (p) {
                    case "blacksmith" -> ARMORER;
                    case "farmer" -> CLOTHES_FARMER;
                    case "librarian" -> CLOTHES_LIBRARIAN;
                    case "priest" -> CLOTHES_CLERIC;
                    case "butcher" -> CLOTHES_BUTCHER;
                    default -> null;
                };
                if (clothes != null) {
                    renderColoredCutoutModel(getParentModel(), clothes, stack, buffer, light, v, 1.0F, 1.0F, 1.0F);
                }
                if ("priest".equals(p)) {
                    getParentModel().renderToBuffer(stack, buffer.getBuffer(RenderType.eyes(eyes)), 15728640,
                            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                }
            }
        }
    }
}
