package io.github.neworangecatfish.btcf.heat.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client side: binds the menu types to their screens. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HeatClient {
    private HeatClient() {}

    @SubscribeEvent
    public static void onRenderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HeatRegistry.CAMPFIRE_BE.get(), c -> new CampfireRenderer());
        event.registerBlockEntityRenderer(HeatRegistry.OVEN_BE.get(), c -> new OvenRenderer());
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(HeatRegistry.VESSEL_MENU.get(), VesselScreen::new);
            MenuScreens.register(HeatRegistry.OVEN_MENU.get(), OvenScreen::new);
            MenuScreens.register(HeatRegistry.SOULFORGE_MENU.get(), SoulforgeScreen::new);
        });
    }
}
