package io.github.neworangecatfish.btcf.endgame.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client side of the End Game package: enchanter screen, thrown urn, beacon beam. Never run in the headless tests. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EndgameClient {
    private EndgameClient() {}

    private static final net.minecraft.resources.ResourceLocation WOLF_EYES = new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/wolf/possessed_eyes.png");

    /** The glowing eyes of a possessed wolf while its head spin runs (BTW WolfRenderer.renderGlowingEyes). */
    @SubscribeEvent
    public static void addLayers(net.minecraftforge.client.event.EntityRenderersEvent.AddLayers e) {
        net.minecraft.client.renderer.entity.EntityRenderer<?> r = e.getRenderer(net.minecraft.world.entity.EntityType.WOLF);
        if (r instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>) {
            addWolfEyes(r);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addWolfEyes(net.minecraft.client.renderer.entity.EntityRenderer<?> r) {
        net.minecraft.client.renderer.entity.LivingEntityRenderer lr = (net.minecraft.client.renderer.entity.LivingEntityRenderer) r;
        lr.addLayer(new WolfEyes(lr));
    }

    private static final class WolfEyes extends net.minecraft.client.renderer.entity.layers.EyesLayer<net.minecraft.world.entity.animal.Wolf, net.minecraft.client.model.WolfModel<net.minecraft.world.entity.animal.Wolf>> {
        WolfEyes(net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.world.entity.animal.Wolf, net.minecraft.client.model.WolfModel<net.minecraft.world.entity.animal.Wolf>> parent) {
            super(parent);
        }

        @Override
        public net.minecraft.client.renderer.RenderType renderType() {
            return net.minecraft.client.renderer.RenderType.eyes(WOLF_EYES);
        }

        @Override
        public void render(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                net.minecraft.world.entity.animal.Wolf w, float a, float b, float c, float d, float f, float g) {
            if (ClientPossession.spinning(w)) {
                super.render(pose, buffers, light, w, a, b, c, d, f, g);
            }
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            MenuScreens.register(EndgameRegistry.INFERNAL_MENU.get(), InfernalEnchanterScreen::new);
            EntityRenderers.register(EndgameRegistry.URN.get(), ThrownItemRenderer::new);
            EntityRenderers.register(EndgameRegistry.DYNAMITE.get(), ThrownItemRenderer::new);
            BlockEntityRenderers.register(EndgameRegistry.BEACON_BE.get(), BeaconBeamRenderer::new);
            BlockEntityRenderers.register(EndgameRegistry.VESSEL_BE.get(), VesselXpRenderer::new);
            ClientCompass.register();
        });
    }
}
