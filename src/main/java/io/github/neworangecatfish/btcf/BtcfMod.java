package io.github.neworangecatfish.btcf;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfFlammability;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.registry.BtcfRegistries;
import io.github.neworangecatfish.btcf.registry.BtcfTiers;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Mod entry point. Registries: {@code registry.BtcfRegistries} (BTW blocks and items from the spec),
 * {@code power.PowerRegistry}, {@code heat.HeatRegistry}.
 */
@Mod(BtcfInfo.MOD_ID)
public class BtcfMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public BtcfMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BtcfConfig.register(ModLoadingContext.get());
        BtcfRegistries.register(bus);
        PowerRegistry.register(bus);
        io.github.neworangecatfish.btcf.heat.HeatRegistry.register(bus);
        bus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.addListener(this::fuel);
        LOGGER.info("{} loaded: {} blocks, {} items from the BTW spec", BtcfInfo.MOD_ID,
                RegistrySpec.blocks().blocks.size(), RegistrySpec.items().items.size());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BtcfTiers.registerSorting();
            LOGGER.info("{} blocks got BTW fire chances", BtcfFlammability.apply());
        });
    }

    private void fuel(FurnaceFuelBurnTimeEvent event) {
        int t = BtcfItems.burnTime(event.getItemStack().getItem());
        if (t >= 0) event.setBurnTime(t);
    }
}
