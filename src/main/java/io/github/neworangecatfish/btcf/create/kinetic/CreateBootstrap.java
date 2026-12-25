package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.api.stress.BlockStressValues;
import io.github.neworangecatfish.btcf.create.CreateConfig;
import io.github.neworangecatfish.btcf.create.CreateNumbers;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Entry point of everything that touches Create. {@code BtcfMod} calls {@link #register} only when Create is installed, so
 * this class (and every class it names) is never loaded without Create. The hopper, turntable and pulley are made
 * Create powered by the BTW registries asking {@link CreateMachines}.
 */
public final class CreateBootstrap {
    private CreateBootstrap() {}

    public static void register(IEventBus bus) {
        CreateConfig.register();
        CreateRegistry.register(bus);
        bus.addListener(CreateBootstrap::commonSetup);
        io.github.neworangecatfish.btcf.power.MechPower.shaftSource = CreateShafts::powers;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(CreateShafts::onLevelTick);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.server.ServerStoppedEvent e) -> {
                    io.github.neworangecatfish.btcf.create.DynamoWorldCap.clear();
                    WaterWheelLimit.clear();
                    CreateShafts.clear();
                });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(WaterWheelLimit::onLevelUnload);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(WaterWheelLimit::onPlace);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(WaterWheelLimit::onLevelTick);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            io.github.neworangecatfish.btcf.create.client.CreateClient.register(bus);
        }
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(CreateBootstrap::registerStress);
    }

    /** Stress numbers through Create's public registry (impact and capacity are per 1 RPM). */
    private static void registerStress() {
        impact(MachineRegistry.TURNTABLE.get(), CreateNumbers.TURNTABLE_IMPACT);
        impact(MachineRegistry.HOPPER.get(), CreateNumbers.HOPPER_IMPACT);
        impact(PowerRegistry.PULLEY.get(), CreateNumbers.PULLEY_IMPACT);
        impact(CreateRegistry.KINETIC_DYNAMO.get(), CreateNumbers.DYNAMO_IMPACT);
        capacity(CreateRegistry.STONE_HAND_CRANK.get(), CreateNumbers.STONE_CRANK_CAPACITY, CreateNumbers.STONE_CRANK_RPM);
        capacity(CreateRegistry.ANDESITE_HAND_CRANK.get(), CreateNumbers.ANDESITE_CRANK_CAPACITY, CreateNumbers.ANDESITE_CRANK_RPM);
    }

    private static void impact(Block block, double value) {
        BlockStressValues.IMPACTS.register(block, () -> value);
    }

    private static void capacity(Block block, double value, int rpm) {
        BlockStressValues.CAPACITIES.register(block, () -> value);
        BlockStressValues.RPM.register(block, new BlockStressValues.GeneratedRpm(rpm, false));
    }
}
