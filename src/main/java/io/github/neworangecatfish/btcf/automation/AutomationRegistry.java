package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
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

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<EntityType<MiningChargeEntity>> MINING_CHARGE = ENTITIES.register("mining_charge",
            () -> EntityType.Builder.<MiningChargeEntity>of(MiningChargeEntity::new, MobCategory.MISC).sized(0.98F, 0.98F)
                    .fireImmune().clientTrackingRange(10).updateInterval(10).build(BtcfInfo.MOD_ID + ":mining_charge"));

    public static void register(IEventBus bus) {
        BtcfBlocks.overrideFactory("loom", LoomBlock::new);
        BtcfBlocks.overrideFactory("screw_pump", ScrewPumpBlock::new);
        BtcfBlocks.overrideFactory("mining_charge", MiningChargeBlock::new);
        BtcfBlocks.overrideFactory("piston_shovel", PistonShovelBlock::new);
        BtcfBlocks.overrideFactory("iron_spike", MetalSpikeBlock::new);
        BtcfBlocks.overrideFactory("lightning_rod", LightningRodBlock::new);
        BtcfBlocks.overrideFactory("upper_strata_rough_stone", RoughStoneBlock::new);
        BtcfBlocks.overrideFactory("deep_strata_rough_stone", RoughStoneBlock::new);
        MinecraftForge.EVENT_BUS.addListener(LightningRods::onJoin);
        MinecraftForge.EVENT_BUS.addListener(OreConversion::onBreak);
        NaturalStone.init();
        // last, so that protection and the other break listeners have had their say
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, NaturalStone::onBreak);
        BtcfBlocks.overrideFactory("stake_block", StakeBlock::new);
        BtcfBlocks.overrideFactory("stake_string", StakeStringBlock::new);
        BtcfBlocks.overrideFactory("placed_shaft", PlacedShaftBlock::new);
        MinecraftForge.EVENT_BUS.addListener(PlacedShaftBlock::onRightClick);
        BtcfBlocks.overrideFactory("companion_cube", CompanionCubeBlock::new);
        BtcfBlocks.overrideFactory("companion_slab", CompanionSlabBlock::new);
        MinecraftForge.EVENT_BUS.addListener(CompanionEvents::onLeftClick);
        MinecraftForge.EVENT_BUS.addListener(PistonShovel::onPistonPre);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
    }
}
