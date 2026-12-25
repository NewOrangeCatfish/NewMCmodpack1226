package io.github.neworangecatfish.btcf.orechunk;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The placeable ore chunks: blocks {@code btcf:iron_ore_chunk_block} and {@code btcf:gold_ore_chunk_block} (BTW
 * ironOreChunk and goldOreChunk, in EXTERNAL_BLOCKS of tools/gen_registry.py; assets from tools/gen_orechunk_assets.py)
 * and the items {@code iron_ore_chunk} and {@code gold_ore_chunk}, overridden to place them (BTW PlaceAsBlockItem).
 */
public final class OreChunkRegistry {
    private OreChunkRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);

    private static BlockBehaviour.Properties props(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).instabreak().sound(SoundType.STONE).pushReaction(PushReaction.DESTROY);
    }

    public static final RegistryObject<Block> IRON = BLOCKS.register("iron_ore_chunk_block", () -> new OreChunkBlock(props(MapColor.COLOR_ORANGE)));
    public static final RegistryObject<Block> GOLD = BLOCKS.register("gold_ore_chunk_block", () -> new OreChunkBlock(props(MapColor.GOLD)));

    public static void register(IEventBus bus) {
        BtcfItems.overrideFactory("iron_ore_chunk", p -> new BlockItem(IRON.get(), p));
        BtcfItems.overrideFactory("gold_ore_chunk", p -> new BlockItem(GOLD.get(), p));
        BLOCKS.register(bus);
    }
}
