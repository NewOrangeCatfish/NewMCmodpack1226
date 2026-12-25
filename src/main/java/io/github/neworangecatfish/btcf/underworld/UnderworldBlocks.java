package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The Underworld of Nightmare Mode (elmi2305, MIT; art credited in docs/assets-register.tsv): its ground, the Portal Core
 * that opens the way, and the rift. Hardness, blast resistance and tool tiers are the source's (1.6.4 resistance x 0.6).
 * Underrock and Understone need a titanium tool, which is not made yet, so nothing harvests them.
 */
public final class UnderworldBlocks {
    private UnderworldBlocks() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<Block> UNDERROCK = block("nm_underrock",
            () -> new UnderrockBlock(rock(50.0F, 180.0F)));
    public static final RegistryObject<Block> UNDERSTONE = block("nm_understone", () -> new Block(rock(20.0F, 6.0F)));
    public static final RegistryObject<Block> UNDERCOBBLE = block("nm_undercobble", () -> new Block(rock(10.0F, 3.0F)));
    public static final RegistryObject<Block> UNDER_GRASS = block("nm_under_grass",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.6F).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> UNDER_DIRT = block("nm_under_dirt",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.GRAVEL)));
    public static final RegistryObject<Block> PORTAL_CORE = block("nm_portal_core",
            () -> new PortalCoreBlock(BlockBehaviour.Properties.of().strength(4.0F, 120.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion()));

    public static final RegistryObject<BlockEntityType<PortalCoreBlockEntity>> PORTAL_CORE_ENTITY = BLOCK_ENTITIES.register(
            "nm_portal_core", () -> BlockEntityType.Builder.of(PortalCoreBlockEntity::new, PORTAL_CORE.get()).build(null));

    public static final RegistryObject<EntityType<RiftEntity>> RIFT = ENTITIES.register("nm_rift",
            () -> EntityType.Builder.<RiftEntity>of(RiftEntity::new, MobCategory.MISC).sized(1.0F, 5.0F).fireImmune()
                    .clientTrackingRange(5).updateInterval(20).build(BtcfInfo.MOD_ID + ":nm_rift"));

    private static BlockBehaviour.Properties rock(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> block(String name, java.util.function.Supplier<Block> make) {
        RegistryObject<Block> block = BLOCKS.register(name, make);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
        bus.addListener(UnderworldBlocks::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            ITEMS.getEntries().forEach(event::accept);
        }
    }

    /** Underrock has the source's three looks, one for each depth. */
    public static class UnderrockBlock extends Block {
        public static final IntegerProperty STRATA = IntegerProperty.create("strata", 0, 2);

        public UnderrockBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(STRATA, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(STRATA);
        }
    }
}
