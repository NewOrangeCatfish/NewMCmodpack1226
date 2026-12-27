package io.github.neworangecatfish.oat;

import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.bench.Bench;
import io.github.neworangecatfish.oat.meter.ClientMeter;
import io.github.neworangecatfish.oat.meter.OatCommand;
import io.github.neworangecatfish.oat.meter.ServerMeter;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;

/**
 * OAT, Optimizing All Things. This class holds only the base: the switches and the meter. Each part registers itself from
 * its own classes (see oat/README.md).
 */
@Mod(Oat.MOD_ID)
public class Oat {
    public static final String MOD_ID = "oat";

    public Oat(FMLJavaModLoadingContext context) {
        // tools/run_gametests.sh waits for this line, to know that a run with OAT really had OAT in it.
        LogManager.getLogger(MOD_ID).info("OAT loaded, {} fixes on of {}", OatSwitches.get().keys().stream().filter(OatSwitches::on).count(),
                OatSwitches.get().keys().size());
        MinecraftForge.EVENT_BUS.register(ServerMeter.INSTANCE);
        MinecraftForge.EVENT_BUS.register(OatCommand.class);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientMeter.register(context.getModEventBus());
            Bench.register();
        }
    }
}
