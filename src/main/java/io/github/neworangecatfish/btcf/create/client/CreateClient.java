package io.github.neworangecatfish.btcf.create.client;

import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.kinetics.crank.HandCrankRenderer;
import com.simibubi.create.content.kinetics.crank.HandCrankVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import io.github.neworangecatfish.btcf.create.kinetic.CreateRegistry;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client side of the Create blocks: Create's own hand crank and shaft renderers and Flywheel visuals for our crank and
 * dynamo block entities. Loaded only on a client with Create (see CreateBootstrap). The hopper, turntable and pulley
 * keep their BTW models: the rotation is not drawn on them (a shaft stub of the neighbouring block points into them).
 */
public final class CreateClient {
    private CreateClient() {}

    public static void register(IEventBus bus) {
        bus.addListener(CreateClient::registerRenderers);
        bus.addListener(CreateClient::clientSetup);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateRegistry.CRANK_BE.get(), HandCrankRenderer::new);
        event.registerBlockEntityRenderer(CreateRegistry.DYNAMO_BE.get(), ShaftRenderer::new);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            SimpleBlockEntityVisualizer.builder(CreateRegistry.CRANK_BE.get()).factory(HandCrankVisual::new).neverSkipVanillaRender().apply();
            SimpleBlockEntityVisualizer.builder(CreateRegistry.DYNAMO_BE.get()).factory(SingleAxisRotatingVisual::shaft).skipVanillaRender(be -> true).apply();
        });
    }
}
