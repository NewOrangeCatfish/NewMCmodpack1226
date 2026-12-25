package io.github.neworangecatfish.btcf.create.client;

import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.kinetics.crank.HandCrankRenderer;
import com.simibubi.create.content.kinetics.crank.HandCrankVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import io.github.neworangecatfish.btcf.create.kinetic.CreateRegistry;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client side of the Create blocks: Create's own hand crank and shaft renderers and Flywheel visuals for our crank and
 * dynamo block entities. Loaded only on a client with Create (see CreateBootstrap). The hopper, turntable and pulley
 * keep their BTW models and get a 4 pixel shaft stub out of every shaft side (HostShaftRenderer, HostShaftVisual).
 */
public final class CreateClient {
    private CreateClient() {}

    public static void register(IEventBus bus) {
        HostShaftRenderer.init();
        bus.addListener(CreateClient::registerRenderers);
        bus.addListener(CreateClient::clientSetup);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateRegistry.CRANK_BE.get(), HandCrankRenderer::new);
        event.registerBlockEntityRenderer(CreateRegistry.DYNAMO_BE.get(), ShaftRenderer::new);
        // the hosted BTW machines: a shaft stub out of each shaft side (the cast is safe, Create builds the host entities, see CreateMachines)
        for (BlockEntityType<?> type : hostedTypes()) {
            event.registerBlockEntityRenderer((BlockEntityType<KineticBlockEntity>) type, ctx -> new HostShaftRenderer<KineticBlockEntity>(ctx));
        }
    }

    private static BlockEntityType<?>[] hostedTypes() {
        return new BlockEntityType<?>[] {MachineRegistry.TURNTABLE_BE.get(), MachineRegistry.HOPPER_BE.get(), PowerRegistry.PULLEY_ENTITY_TYPE.get()};
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            SimpleBlockEntityVisualizer.builder(CreateRegistry.CRANK_BE.get()).factory(HandCrankVisual::new).neverSkipVanillaRender().apply();
            for (BlockEntityType<?> type : hostedTypes()) {
                SimpleBlockEntityVisualizer.<KineticBlockEntity>builder((BlockEntityType<KineticBlockEntity>) type).factory((ctx, be, pt) -> new HostShaftVisual<>(ctx, be, pt)).neverSkipVanillaRender().apply();
            }
            SimpleBlockEntityVisualizer.builder(CreateRegistry.DYNAMO_BE.get()).factory(SingleAxisRotatingVisual::shaft).skipVanillaRender(be -> true).apply();
        });
    }
}
