package io.github.neworangecatfish.btcf;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/** Mod entry point. Milestone M0: an empty skeleton. No BTW feature lives here yet. */
@Mod(BtcfInfo.MOD_ID)
public class BtcfMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public BtcfMod() {
        MachineRegistry.register(FMLJavaModLoadingContext.get().getModEventBus());
        LOGGER.info("{} loaded", BtcfInfo.MOD_ID);
    }
}
