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

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            MenuScreens.register(EndgameRegistry.INFERNAL_MENU.get(), InfernalEnchanterScreen::new);
            EntityRenderers.register(EndgameRegistry.URN.get(), ThrownItemRenderer::new);
            BlockEntityRenderers.register(EndgameRegistry.BEACON_BE.get(), BeaconBeamRenderer::new);
        });
    }
}
