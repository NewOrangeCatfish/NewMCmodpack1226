package io.github.neworangecatfish.btcf;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/** Mod entry point. */
@Mod(BtcfInfo.MOD_ID)
public class BtcfMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public BtcfMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BtcfConfig.SPEC);
        BtcfNetwork.register();
        LOGGER.info("{} loaded", BtcfInfo.MOD_ID);
    }
}
