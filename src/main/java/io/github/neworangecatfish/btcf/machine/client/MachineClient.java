package io.github.neworangecatfish.btcf.machine.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client only: screens for the three machine menus and the see-through render type of the hopper. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineClient {
    private MachineClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (MachineMenuKind kind : MachineMenuKind.values()) {
                MenuScreens.register(MachineRegistry.menuType(kind), MachineScreen::new);
            }
            ItemBlockRenderTypes.setRenderLayer(MachineRegistry.HOPPER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(MachineRegistry.LENS.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(MachineRegistry.LIGHT_BLOCK.get(), RenderType.translucent());
        });
    }
}
