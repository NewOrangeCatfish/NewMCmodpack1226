package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The blocks of Nightmare Mode (1.1.6 by elmi2305, MIT; art credited in docs/assets-register.tsv): Road and Asphalt (faster to walk on,
 * they fall like sand), the Asphalt layer, the Blood Ingot block (beacon Strength) and the Refined Diamond block (beacon Speed).
 * Ids are {@code btcf:nm_<name>}; they exist with or without Nightmare Mode, like the other Nightmare items.
 */
public final class NightmareBlocks {
    private NightmareBlocks() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    /** Walking speed factors of the source (BlockRoad 1.5, asphalt 1.85). */
    public static final float ROAD_SPEED = 1.5F;
    public static final float ASPHALT_SPEED = 1.85F;
    /** Height of the asphalt layer in blocks (1 pixel, the source's (1 + 0) / 16). */
    public static final double LAYER_HEIGHT = 1.0 / 16.0;

    public static final RegistryObject<Block> ROAD = BLOCKS.register("nm_road",
            () -> new RoadBlock(BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.STONE).speedFactor(ROAD_SPEED)));
    public static final RegistryObject<Block> ASPHALT = BLOCKS.register("nm_asphalt",
            () -> new RoadBlock(BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.STONE).speedFactor(ASPHALT_SPEED)));
    public static final RegistryObject<Block> ASPHALT_LAYER = BLOCKS.register("nm_asphalt_layer",
            () -> new AsphaltLayerBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.STONE).speedFactor(ASPHALT_SPEED)
                    .noOcclusion()));
    /** Hardness 20, blast 10, harvest level 2 (iron tool) in the source. */
    public static final RegistryObject<Block> BLOOD_INGOT_BLOCK = BLOCKS.register("nm_blood_ingot_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(20.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** Hardness 5, blast 10, harvest level 2 (iron tool) in the source. */
    public static final RegistryObject<Block> REFINED_DIAMOND_BLOCK = BLOCKS.register("nm_refined_diamond_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> ROAD_ITEM = ITEMS.register("nm_road", () -> new BlockItem(ROAD.get(), new Item.Properties()));
    public static final RegistryObject<Item> ASPHALT_ITEM = ITEMS.register("nm_asphalt", () -> new BlockItem(ASPHALT.get(), new Item.Properties()));
    public static final RegistryObject<Item> ASPHALT_LAYER_ITEM = ITEMS.register("nm_asphalt_layer", () -> new BlockItem(ASPHALT_LAYER.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_INGOT_BLOCK_ITEM = ITEMS.register("nm_blood_ingot_block", () -> new BlockItem(BLOOD_INGOT_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> REFINED_DIAMOND_BLOCK_ITEM = ITEMS.register("nm_refined_diamond_block", () -> new BlockItem(REFINED_DIAMOND_BLOCK.get(), new Item.Properties()));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(NightmareBlocks::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ROAD_ITEM);
            event.accept(ASPHALT_ITEM);
            event.accept(ASPHALT_LAYER_ITEM);
            event.accept(BLOOD_INGOT_BLOCK_ITEM);
            event.accept(REFINED_DIAMOND_BLOCK_ITEM);
        }
    }

    /** Road and Asphalt: a gravel-like block that falls when nothing holds it (the source's isFallingBlock + scheduleCheckForFall). */
    public static class RoadBlock extends FallingBlock {
        public RoadBlock(BlockBehaviour.Properties props) {
            super(props);
        }

        @Override
        public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
            return 0x55555A;
        }
    }

    /** A one pixel high layer of asphalt: it breaks when the block under it goes (the source: it needs a non-air block below). */
    public static class AsphaltLayerBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

        public AsphaltLayerBlock(BlockBehaviour.Properties props) {
            super(props);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return !level.isEmptyBlock(pos.below());
        }

        @Override
        public BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
            return dir == Direction.DOWN && !state.canSurvive(level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                    : super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
        }

        @Override
        public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
            return true; // the source: canPathThroughBlock true
        }
    }
}
