package io.github.neworangecatfish.btcf.placedtool;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** {@code btcf:placed_tool} is a spec block (BTW placedTool); this gives it its class and block entity. */
public final class PlacedToolRegistry {
    private PlacedToolRegistry() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<BlockEntityType<PlacedToolBlockEntity>> BE = BLOCK_ENTITIES.register("placed_tool",
            () -> BlockEntityType.Builder.of(PlacedToolBlockEntity::new, BtcfBlocks.get("placed_tool")).build(null));

    /** Call from the mod constructor before the registry event. */
    public static void register(IEventBus bus) {
        BtcfBlocks.overrideFactory("placed_tool", PlacedToolBlock::new);
        BLOCK_ENTITIES.register(bus);
    }
}
