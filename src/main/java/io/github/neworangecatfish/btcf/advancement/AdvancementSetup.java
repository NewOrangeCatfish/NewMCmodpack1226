package io.github.neworangecatfish.btcf.advancement;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Registers the custom triggers on the mod bus. Needs no change in BtcfMod. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AdvancementSetup {
    private AdvancementSetup() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent e) {
        e.enqueueWork(BtcfTriggers::register);
    }
}
