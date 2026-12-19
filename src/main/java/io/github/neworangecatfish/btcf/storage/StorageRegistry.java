package io.github.neworangecatfish.btcf.storage;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Storage blocks of the Automation milestone: hamper, wicker basket and the four bark boxes. The blocks themselves are
 * registered by the blocks registry from the spec; this class gives them their behaviour (override hooks) and registers
 * their block entity types.
 */
public final class StorageRegistry {
    private StorageRegistry() {}

    public static final String[] BARK_BOXES = {"oak_bark_box", "spruce_bark_box", "birch_bark_box", "jungle_bark_box"};

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<BlockEntityType<HamperBlockEntity>> HAMPER_BE = BLOCK_ENTITIES.register("hamper",
            () -> BlockEntityType.Builder.of((pos, state) -> new HamperBlockEntity(StorageRegistry.HAMPER_BE.get(), pos, state),
                    BtcfBlocks.get("hamper")).build(null));
    public static final RegistryObject<BlockEntityType<StorageBlockEntity>> WICKER_BASKET_BE = BLOCK_ENTITIES.register("wicker_basket",
            () -> BlockEntityType.Builder.of((pos, state) -> new StorageBlockEntity(StorageRegistry.WICKER_BASKET_BE.get(), pos, state, 4),
                    BtcfBlocks.get("wicker_basket")).build(null));
    public static final RegistryObject<BlockEntityType<StorageBlockEntity>> BARK_BOX_BE = BLOCK_ENTITIES.register("bark_box",
            () -> {
                var blocks = new net.minecraft.world.level.block.Block[BARK_BOXES.length];
                for (int i = 0; i < blocks.length; i++) blocks[i] = BtcfBlocks.get(BARK_BOXES[i]);
                return BlockEntityType.Builder.of((pos, state) -> new StorageBlockEntity(StorageRegistry.BARK_BOX_BE.get(), pos, state, 1),
                        blocks).build(null);
            });

    public static void register(IEventBus bus) {
        BtcfBlocks.overrideFactory("hamper", HamperBlock::new);
        BtcfBlocks.overrideFactory("wicker_basket", WickerBasketBlock::new);
        // one literal call per block: tools/audit_features.py finds overridden blocks by the quoted name
        BtcfBlocks.overrideFactory("oak_bark_box", BarkBoxBlock::new);
        BtcfBlocks.overrideFactory("spruce_bark_box", BarkBoxBlock::new);
        BtcfBlocks.overrideFactory("birch_bark_box", BarkBoxBlock::new);
        BtcfBlocks.overrideFactory("jungle_bark_box", BarkBoxBlock::new);
        BLOCK_ENTITIES.register(bus);
    }
}
