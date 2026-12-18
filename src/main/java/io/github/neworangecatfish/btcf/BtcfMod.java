package io.github.neworangecatfish.btcf;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/** Mod entry point. Milestone M0: an empty skeleton. No BTW feature lives here yet. */
@Mod(BtcfInfo.MOD_ID)
public class BtcfMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public BtcfMod() {
        BtcfConfig.register(ModLoadingContext.get());
        LOGGER.info("{} skeleton loaded", BtcfInfo.MOD_ID);
    }
}
