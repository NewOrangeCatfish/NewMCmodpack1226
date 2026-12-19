package io.github.neworangecatfish.btcf.canvas.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.canvas.CanvasRegistry;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws a canvas with the vanilla painting renderer (its pictures come from the painting variants). Never run in the headless tests. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CanvasClient {
    private CanvasClient() {}

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(CanvasRegistry.CANVAS.get(), PaintingRenderer::new);
    }
}
