package io.github.neworangecatfish.btcf;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/** Mod entry point. Heat and cooking machines are registered in {@code heat.HeatRegistry}. */
@Mod(BtcfInfo.MOD_ID)
public class BtcfMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public BtcfMod() {
        net.minecraftforge.eventbus.api.IEventBus bus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        io.github.neworangecatfish.btcf.heat.HeatRegistry.register(bus);
        LOGGER.info("{} skeleton loaded", BtcfInfo.MOD_ID);
    }
}
