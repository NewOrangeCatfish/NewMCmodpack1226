package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.DireWolf;
import io.github.neworangecatfish.btcf.mob.JungleSpider;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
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
import net.minecraft.client.renderer.entity.VillagerRenderer;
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

/** Client renderers of the BTW mobs. They reuse the vanilla wolf, spider and villager textures by name (nothing is copied into the repo). Needs a playtest. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BtcfClientMobs {
    private BtcfClientMobs() {}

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
            @Override
            protected void scale(JungleSpider spider, PoseStack stack, float partial) {
                stack.scale(0.5F, 0.5F, 0.5F);
            }
        });
        event.registerEntityRenderer(BtcfVillagers.VILLAGER.get(), (EntityRendererProvider) (EntityRendererProvider<net.minecraft.world.entity.npc.Villager>) VillagerRenderer::new);
    }

    static final class DireWolfRenderer extends MobRenderer<DireWolf, DireWolfModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/entity/wolf/wolf.png");

        DireWolfRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DireWolfModel(ctx.bakeLayer(DIRE_WOLF_LAYER)), 0.7F);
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

    /** Wolf-shaped model for the dire wolf (the vanilla WolfModel only accepts Wolf entities). Laid out on the vanilla wolf texture. */
    static final class DireWolfModel extends EntityModel<DireWolf> {
        private final ModelPart root, head, body, tail, leg0, leg1, leg2, leg3;

        DireWolfModel(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            body = root.getChild("body");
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
                    .texOffs(0, 10).addBox(-1.5F, 0F, -5F, 3, 3, 3), PartPose.offset(-1F, 13.5F, -7F));
            p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(18, 14).addBox(-4F, 2F, -3F, 6, 9, 6),
                    PartPose.offsetAndRotation(0F, 14F, 2F, ((float) Math.PI / 2F), 0F, 0F));
            CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 18).addBox(0F, 0F, -1F, 2, 8, 2);
            p.addOrReplaceChild("leg0", leg, PartPose.offset(-2.5F, 16F, 7F));
            p.addOrReplaceChild("leg1", leg, PartPose.offset(0.5F, 16F, 7F));
            p.addOrReplaceChild("leg2", leg, PartPose.offset(-2.5F, 16F, -4F));
            p.addOrReplaceChild("leg3", leg, PartPose.offset(0.5F, 16F, -4F));
            p.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(9, 18).addBox(0F, 0F, -1F, 2, 8, 2),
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
}
