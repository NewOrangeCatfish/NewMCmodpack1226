package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.ClientStage;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.Level;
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

    /** Steel Ore (hardness 13, blast 200 in 1.6 units = 120 here), one block for each strata look. */
    public static final RegistryObject<Block> STEEL_ORE = BLOCKS.register("nm_steel_ore", () -> new SteelOreBlock(steelOre(SoundType.STONE)));
    public static final RegistryObject<Block> DEEPSLATE_STEEL_ORE = BLOCKS.register("nm_deepslate_steel_ore",
            () -> new SteelOreBlock(steelOre(SoundType.DEEPSLATE)));
    public static final RegistryObject<Block> DEEP_STRATA_STEEL_ORE = BLOCKS.register("nm_deep_strata_steel_ore",
            () -> new SteelOreBlock(steelOre(SoundType.DEEPSLATE)));
    public static final RegistryObject<Item> STEEL_ORE_ITEM = ITEMS.register("nm_steel_ore", () -> new BlockItem(STEEL_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DEEPSLATE_STEEL_ORE_ITEM = ITEMS.register("nm_deepslate_steel_ore",
            () -> new BlockItem(DEEPSLATE_STEEL_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DEEP_STRATA_STEEL_ORE_ITEM = ITEMS.register("nm_deep_strata_steel_ore",
            () -> new BlockItem(DEEP_STRATA_STEEL_ORE.get(), new Item.Properties()));

    /** Upgraded ladders: climbed 1.5 and 2.2 times as fast as a plain one (BlockCustomLadder). */
    public static final RegistryObject<Block> STONE_LADDER = BLOCKS.register("nm_stone_ladder",
            () -> new NmLadderBlock(1.5, ladder(SoundType.STONE)));
    public static final RegistryObject<Block> IRON_LADDER = BLOCKS.register("nm_iron_ladder",
            () -> new NmLadderBlock(2.2, ladder(SoundType.METAL)));
    public static final RegistryObject<Item> STONE_LADDER_ITEM = ITEMS.register("nm_stone_ladder", () -> new BlockItem(STONE_LADDER.get(), new Item.Properties()));
    public static final RegistryObject<Item> IRON_LADDER_ITEM = ITEMS.register("nm_iron_ladder", () -> new BlockItem(IRON_LADDER.get(), new Item.Properties()));

    /** Blood Chest: hardness 10, blast 25 in 1.6 units (15 here), an iron axe or better (else it falls apart). */
    public static final RegistryObject<Block> BLOOD_CHEST = BLOCKS.register("nm_blood_chest",
            () -> new NightmareChestBlock(false, BlockBehaviour.Properties.of().strength(10.0F, 15.0F).sound(SoundType.METAL).noOcclusion()));
    /** Steel Locker: hardness 50, blast 2000 in 1.6 units (1200 here). */
    public static final RegistryObject<Block> STEEL_LOCKER = BLOCKS.register("nm_steel_locker",
            () -> new NightmareChestBlock(true, BlockBehaviour.Properties.of().strength(50.0F, 1200.0F).sound(SoundType.METAL).noOcclusion()));
    /** Hellforge: hardness 2, blast 3.33 in 1.6 units (2 here); it always drops itself. */
    public static final RegistryObject<Block> HELLFORGE = BLOCKS.register("nm_hellforge",
            () -> new HellforgeBlock(BlockBehaviour.Properties.of().strength(2.0F, 2.0F).sound(SoundType.NETHER_BRICKS)
                    .lightLevel(state -> state.getValue(HellforgeBlock.LIT) ? 13 : 0)));
    public static final RegistryObject<Item> BLOOD_CHEST_ITEM = ITEMS.register("nm_blood_chest", () -> new BlockItem(BLOOD_CHEST.get(), new Item.Properties()));
    public static final RegistryObject<Item> STEEL_LOCKER_ITEM = ITEMS.register("nm_steel_locker", () -> new BlockItem(STEEL_LOCKER.get(), new Item.Properties()));
    public static final RegistryObject<Item> HELLFORGE_ITEM = ITEMS.register("nm_hellforge", () -> new BlockItem(HELLFORGE.get(), new Item.Properties()));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BtcfInfo.MOD_ID);
    public static final RegistryObject<BlockEntityType<NightmareChestBlockEntity>> CHEST_BE = BLOCK_ENTITIES.register("nm_chest",
            () -> BlockEntityType.Builder.of(NightmareChestBlockEntity::new, BLOOD_CHEST.get(), STEEL_LOCKER.get()).build(null));
    public static final RegistryObject<BlockEntityType<HellforgeBlockEntity>> HELLFORGE_BE = BLOCK_ENTITIES.register("nm_hellforge",
            () -> BlockEntityType.Builder.of(HellforgeBlockEntity::new, HELLFORGE.get()).build(null));
    public static final RegistryObject<MenuType<SteelLockerMenu>> STEEL_LOCKER_MENU = MENUS.register("nm_steel_locker",
            () -> new MenuType<>(SteelLockerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static BlockBehaviour.Properties ladder(SoundType sound) {
        return BlockBehaviour.Properties.of().strength(0.4F).sound(sound).noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties steelOre(SoundType sound) {
        return BlockBehaviour.Properties.of().strength(13.0F, 120.0F).sound(sound).requiresCorrectToolForDrops();
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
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
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(STONE_LADDER_ITEM);
            event.accept(IRON_LADDER_ITEM);
            event.accept(BLOOD_CHEST_ITEM);
            event.accept(STEEL_LOCKER_ITEM);
            event.accept(HELLFORGE_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(STEEL_ORE_ITEM);
            event.accept(DEEPSLATE_STEEL_ORE_ITEM);
            event.accept(DEEP_STRATA_STEEL_ORE_ITEM);
        }
    }

    /**
     * Steel Ore: a diamond pickaxe mines it once the Wither has fallen. Before that only a tool of level 4 (soulforged steel or
     * netherite) does (the source's getRequiredToolLevelForOre: 4, then 3).
     */
    public static class SteelOreBlock extends Block {
        public SteelOreBlock(BlockBehaviour.Properties props) {
            super(props);
        }

        @Override
        public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
            if (!super.canHarvestBlock(state, level, pos, player)) {
                return false;
            }
            // with the pickaxe ladder on, the block's own tag already asks for an adamantium pick (and Tinkers picks are not TieredItems)
            if (LadderRules.active()) return true;
            boolean client = level instanceof Level l && l.isClientSide;
            int stage = client ? ClientStage.stage : NightmareState.stage().progress();
            return stage >= NightmareStage.POST_WITHER.progress()
                    || player.getMainHandItem().getItem() instanceof TieredItem t && t.getTier().getLevel() >= 4;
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
