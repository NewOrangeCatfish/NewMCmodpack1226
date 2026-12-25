package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Lets the holes in block textures show through. A block is drawn solid unless it says otherwise, so crops, saplings, torches,
 * candles, grates and ladders came out with black backgrounds (seen in a client). Every block of the mod gets a cutout layer:
 * opaque textures look the same, and a new block with holes cannot be forgotten. Blocks that hide their neighbours' faces
 * keep mipmaps (no shimmer at a distance); the thin and see-through ones are drawn like vanilla plants. A model with its own
 * {@code render_type} still wins over this.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RenderLayers {
    private RenderLayers() {}

    /** High priority: the few blocks that need something else (the translucent light block) set it afterwards. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Block block : ForgeRegistries.BLOCKS.getValues()) {
                var id = ForgeRegistries.BLOCKS.getKey(block);
                if (id != null && id.getNamespace().equals(BtcfInfo.MOD_ID) && block != MachineRegistry.LIGHT_BLOCK.get()) {
                    ItemBlockRenderTypes.setRenderLayer(block,
                            block.defaultBlockState().canOcclude() ? RenderType.cutoutMipped() : RenderType.cutout());
                }
            }
        });
    }
}
