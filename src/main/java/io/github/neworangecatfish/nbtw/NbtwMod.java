package io.github.neworangecatfish.nbtw;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.nbtw.config.NbtwConfig;
import io.github.neworangecatfish.nbtw.net.NbtwNetwork;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/** Mod entry point. */
@Mod(NbtwInfo.MOD_ID)
public class NbtwMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public NbtwMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, NbtwConfig.SPEC);
        NbtwNetwork.register();
        LOGGER.info("{} loaded", NbtwInfo.MOD_ID);
    }
}
