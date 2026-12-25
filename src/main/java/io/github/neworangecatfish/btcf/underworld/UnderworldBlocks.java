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
    public static final RegistryObject<Block> FLOWER_GRASS = block("nm_flower_grass",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.6F).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> FLOWER_DIRT = block("nm_flower_dirt",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.GRAVEL)));
    public static final RegistryObject<Block> VOID_STONE = block("nm_void_stone", () -> new Block(rock(25.0F, 15.0F)));
    public static final RegistryObject<Block> HELLSTONE = block("nm_hellstone", () -> new Block(rock(25.0F, 15.0F)));
    public static final RegistryObject<Block> PLANT_MATTER = block("nm_plant_matter",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> VOID_LOG = block("nm_void_log",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(
                    BlockBehaviour.Properties.of().strength(1000.0F, 600.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> GOLD_LEAVES = block("nm_gold_leaves",
            () -> new UnderworldPlants.UnderworldLeavesBlock(leaves()));
    public static final RegistryObject<Block> SHADOW_LEAVES = block("nm_shadow_leaves",
            () -> new UnderworldPlants.UnderworldLeavesBlock(leaves()));
    public static final RegistryObject<Block> VOID_SHRUB = block("nm_void_shrub",
            () -> new UnderworldPlants.VoidShrubBlock(plant()));
    public static final RegistryObject<Block> BERRY_SHRUB = block("nm_berry_shrub",
            () -> new UnderworldPlants.VoidShrubBlock(plant()) {
                @Override
                public void entityInside(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                        net.minecraft.world.entity.Entity entity) {
                }
            });
    public static final RegistryObject<Block> LUCID_BLOOM = block("nm_lucid_bloom",
            () -> new UnderworldPlants.LucidBloomBlock(plant()));
    public static final RegistryObject<Block> BLIGHT_FRUIT_BUSH = block("nm_blight_fruit_bush",
            () -> new UnderworldPlants.BlightFruitBushBlock(plant()));
    public static final RegistryObject<Item> BLIGHT_FRUIT = ITEMS.register("nm_blight_fruit",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(2).saturationMod(0.1F).build())));

    // the giant mushrooms of the flower fields: tungsten-hard like the deep stones, so they drop nothing yet
    public static final RegistryObject<Block> MUSH_STEM = mushroom("nm_mush_stem");
    public static final RegistryObject<Block> MUSH_CAP_YELLOW = mushroom("nm_mush_cap_yellow");
    public static final RegistryObject<Block> MUSH_CAP_WHITE = mushroom("nm_mush_cap_white");
    public static final RegistryObject<Block> MUSH_WALL_YELLOW = mushroom("nm_mush_wall_yellow");
    public static final RegistryObject<Block> MUSH_WALL_PURPLE = mushroom("nm_mush_wall_purple");
    public static final RegistryObject<Block> MUSH_FLOOR_YELLOW = mushroom("nm_mush_floor_yellow");
    public static final RegistryObject<Block> MUSH_FLOOR_PURPLE = mushroom("nm_mush_floor_purple");
    public static final RegistryObject<Block> MUSH_UPPER_FLOOR_YELLOW = mushroom("nm_mush_upper_floor_yellow");
    public static final RegistryObject<Block> MUSH_UPPER_FLOOR_PURPLE = mushroom("nm_mush_upper_floor_purple");
    public static final RegistryObject<Block> MUSH_INNARDS = block("nm_mush_innards",
            () -> new Block(rock(5.0F, 6.0F)));
    public static final RegistryObject<Block> MUSH_INNARDS_EXPLOSIVE = block("nm_mush_innards_explosive",
            () -> new MushroomInnardsBlock(rock(2.0F, 0.0F)));
    public static final RegistryObject<Block> MUSH_BOOKSHELF = block("nm_mush_bookshelf",
            () -> new Block(BlockBehaviour.Properties.of().strength(-1.0F, 6.0F).sound(SoundType.WOOD).noLootTable()));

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

    private static RegistryObject<Block> mushroom(String name) {
        return block(name, () -> new Block(rock(25.0F, 600.0F)));
    }

    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.of().noCollission().instabreak().noOcclusion().sound(SoundType.GRASS)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties leaves() {
        return BlockBehaviour.Properties.of().strength(0.2F).sound(SoundType.GRASS).noOcclusion()
                .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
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
