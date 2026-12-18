package io.github.neworangecatfish.btcf.power.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client only: registers the mill renderers. Loaded by Forge on the client through the annotation. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PowerClient {
    private PowerClient() {}

    @SubscribeEvent
    public static void onClientSetup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(PowerRegistry.PULLEY_MENU.get(), PulleyScreen::new));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(PowerRegistry.WINDMILL_ENTITY.get(), c -> new MillRenderer(c, MillRenderer.Style.WIND));
        e.registerEntityRenderer(PowerRegistry.VERTICAL_WINDMILL_ENTITY.get(), c -> new MillRenderer(c, MillRenderer.Style.VERTICAL_WIND));
        e.registerEntityRenderer(PowerRegistry.WATER_WHEEL_ENTITY.get(), c -> new MillRenderer(c, MillRenderer.Style.WATER));
        e.registerEntityRenderer(PowerRegistry.MOVING_PLATFORM_ENTITY.get(), MovingPlatformRenderer::new);
    }
}
