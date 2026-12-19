package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Behaviour of the Automation blocks that no other thread owns (loom, screw pump, and the odd blocks listed in
 * docs/threads/gaps-m4.md). The blocks are registered by the blocks registry from the spec; this class installs the
 * override hooks and registers the block entity types.
 */
public final class AutomationRegistry {
    private AutomationRegistry() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<BlockEntityType<LoomBlockEntity>> LOOM_BE = BLOCK_ENTITIES.register("loom",
            () -> BlockEntityType.Builder.of((pos, state) -> new LoomBlockEntity(AutomationRegistry.LOOM_BE.get(), pos, state),
                    BtcfBlocks.get("loom")).build(null));

    public static void register(IEventBus bus) {
        BtcfBlocks.overrideFactory("loom", LoomBlock::new);
        BtcfBlocks.overrideFactory("screw_pump", ScrewPumpBlock::new);
        BLOCK_ENTITIES.register(bus);
    }
}
