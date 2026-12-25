package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Biome colour for the grass faces (tintindex 0) of the mod's grass blocks, in the world and on their items. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BlockTints {
    private BlockTints() {}

    private static Block[] grassBlocks() {
        return new Block[] {BtcfBlocks.get("grass_slab"), BtcfBlocks.get("loose_sparse_grass"), BtcfBlocks.get("loose_sparse_grass_slab")};
    }

    @SubscribeEvent
    public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> level == null || pos == null ? GrassColor.getDefaultColor()
                : BiomeColors.getAverageGrassColor(level, pos), grassBlocks());
    }

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> GrassColor.getDefaultColor(), grassBlocks());
    }
}
