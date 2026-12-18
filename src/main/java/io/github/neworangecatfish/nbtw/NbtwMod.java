package io.github.neworangecatfish.nbtw;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/** Mod entry point. Milestone M0: an empty skeleton. No BTW feature lives here yet. */
@Mod(NbtwInfo.MOD_ID)
public class NbtwMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public NbtwMod() {
        LOGGER.info("{} skeleton loaded", NbtwInfo.MOD_ID);
    }
}
