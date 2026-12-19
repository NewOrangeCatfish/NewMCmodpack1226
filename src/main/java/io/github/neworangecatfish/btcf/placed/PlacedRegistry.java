package io.github.neworangecatfish.btcf.placed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Behaviour of the vases and the placed tool block, the two arrow dispenser behaviours and the crafting sounds of three block
 * items (see docs/threads/gaps-m4.md). The blocks are registered from the spec; this class installs the override hooks and
 * the block entity types.
 */
public final class PlacedRegistry {
    private PlacedRegistry() {}

    /** The plain vase and the fifteen coloured ones. */
    public static final String[] VASES = {"vase", "orange_vase", "magenta_vase", "light_blue_vase", "yellow_vase", "lime_vase", "pink_vase",
            "gray_vase", "light_gray_vase", "cyan_vase", "purple_vase", "blue_vase", "brown_vase", "green_vase", "red_vase", "black_vase"};

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<BlockEntityType<VaseBlockEntity>> VASE_BE = BLOCK_ENTITIES.register("vase", () -> {
        Block[] blocks = new Block[VASES.length];
        for (int i = 0; i < blocks.length; i++) blocks[i] = BtcfBlocks.get(VASES[i]);
        return BlockEntityType.Builder.of(VaseBlockEntity::new, blocks).build(null);
    });

    public static final RegistryObject<BlockEntityType<PlacedToolBlockEntity>> PLACED_TOOL_BE = BLOCK_ENTITIES.register("placed_tool",
            () -> BlockEntityType.Builder.of(PlacedToolBlockEntity::new, BtcfBlocks.get("placed_tool")).build(null));

    public static void register(IEventBus bus) {
        // one literal call per block: tools/audit_features.py finds overridden blocks by the quoted name
        BtcfBlocks.overrideFactory("vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("orange_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("magenta_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("light_blue_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("yellow_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("lime_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("pink_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("gray_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("light_gray_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("cyan_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("purple_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("blue_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("brown_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("green_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("red_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("black_vase", VaseBlock::new);
        BtcfBlocks.overrideFactory("placed_tool", PlacedToolBlock::new);
        BLOCK_ENTITIES.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(ArrowDispensers::register));
        MinecraftForge.EVENT_BUS.register(CraftedSounds.class);
    }
}
