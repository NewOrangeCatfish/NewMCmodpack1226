package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.FluidTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Hooks the farming classes into the registry spec: farmland, crops and seeds get their classes through the
 * override hooks, and hoes turn dirt and grass into btcf farmland. Call {@link #init()} once from the mod constructor.
 */
public final class FarmSetup {
    private FarmSetup() {}

    public static void init() {
        BtcfBlocks.overrideFactory("farmland", p -> new BtcfFarmlandBlock(p, false));
        BtcfBlocks.overrideFactory("fertilized_farmland", p -> new BtcfFarmlandBlock(p, true));
        BtcfBlocks.overrideFactory("legacy_fertilized_farmland", p -> new BtcfFarmlandBlock(p, true));
        BtcfBlocks.overrideFactory("wheat_crop", p -> new BtcfCropBlock(p, BtcfCropBlock.Kind.WHEAT));
        BtcfBlocks.overrideFactory("wheat_crop_top", p -> new BtcfCropBlock(p, BtcfCropBlock.Kind.WHEAT_TOP));
        BtcfBlocks.overrideFactory("carrot_crop", p -> new BtcfCropBlock(p, BtcfCropBlock.Kind.CARROT));
        BtcfBlocks.overrideFactory("flowering_carrot_crop", p -> new BtcfCropBlock(p, BtcfCropBlock.Kind.CARROT));
        BtcfBlocks.overrideFactory("potato_crop", p -> new BtcfCropBlock(p, BtcfCropBlock.Kind.POTATO));
        BtcfBlocks.overrideFactory("hemp_roots", p -> new BtcfCropBlock(p, BtcfCropBlock.Kind.HEMP_ROOTS));
        BtcfBlocks.overrideFactory("hemp_crop", HempTopBlock::new);
        BtcfBlocks.overrideFactory("weeds", BtcfWeedsBlock::new);
        BtcfBlocks.overrideFactory("sugar_cane_roots_block", SugarCaneRootsBlock::new);
        BtcfBlocks.overrideFactory("planter", p -> new PlanterBlock(p, false));
        BtcfBlocks.overrideFactory("planter_soul_sand", p -> new PlanterBlock(p, true));
        BtcfBlocks.overrideFactory("planter_soil", p -> new SoilPlanterBlock(p, false));
        BtcfBlocks.overrideFactory("planter_with_soil", p -> new SoilPlanterBlock(p, false));
        BtcfBlocks.overrideFactory("planter_soil_fertilized", p -> new SoilPlanterBlock(p, true));
        // seeds plant their crop (carrot seeds plant the carrot crop: inferred, BTW's item class was not checked)
        BtcfItems.overrideFactory("hemp_seeds", p -> new ItemNameBlockItem(BtcfBlocks.get("hemp_roots"), p));
        BtcfItems.overrideFactory("wheat_seeds", p -> new ItemNameBlockItem(BtcfBlocks.get("wheat_crop"), p));
        // BTW SeedFoodItem: the carrot is food and also plants the carrot crop when used on the top of a block
        BtcfItems.overrideFactory("carrot", p -> new ItemNameBlockItem(BtcfBlocks.get("carrot_crop"), p));
        BtcfItems.overrideFactory("carrot_seeds", p -> new ItemNameBlockItem(BtcfBlocks.get("carrot_crop"), p));
        BtcfBlocks.overrideFactory("fresh_pumpkin", p -> new FreshPumpkinBlock(p, () -> net.minecraft.world.item.Items.PUMPKIN_SEEDS, 4));
        // BTW CarvedPumpkinBlock.itemToDropOnExplode is null: a carved pumpkin bursts into nothing; the jack o'lantern bursts into one candle
        BtcfBlocks.overrideFactory("carved_pumpkin", p -> new CarvedPumpkinBlock(p, () -> net.minecraft.world.item.Items.PUMPKIN_SEEDS, 0));
        BtcfBlocks.overrideFactory("jack_o_lantern", p -> new JackOLanternBlock(p, () -> BtcfItems.get("candle"), 1));
        MinecraftForge.EVENT_BUS.register(new GourdEvents());
        MinecraftForge.EVENT_BUS.register(new MelonFall());
        MinecraftForge.EVENT_BUS.register(new io.github.neworangecatfish.btcf.snow.SnowEvents());
        MinecraftForge.EVENT_BUS.register(new FarmSetup());
        MinecraftForge.EVENT_BUS.register(new Fertilizer());
        MinecraftForge.EVENT_BUS.register(new PotatoPlanting());
    }

    /** BTW: a hoe on grass knocks hemp seeds loose 1 time in 10. */
    public static final int HEMP_SEED_ODDS = 10;

    /**
     * BTW tills in two steps: dirt, dirt paths, grass and mycelium break up into loose dirt first (grass may give hemp seeds), and
     * loose dirt becomes farmland, wet at once for an iron or better hoe next to water or wet farmland.
     */
    @SubscribeEvent
    public void onTill(BlockEvent.BlockToolModificationEvent event) {
        if (event.getToolAction() != ToolActions.HOE_TILL || event.isSimulated()) return;
        BlockState state = event.getState();
        LevelAccessor level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!level.isEmptyBlock(pos.above()) && !level.getBlockState(pos.above()).canBeReplaced()) return;
        Block looseDirt = BtcfBlocks.get("loose_dirt");
        boolean grass = state.is(Blocks.GRASS_BLOCK) || state.is(BtcfBlocks.get("loose_sparse_grass"));
        // a dirt path is dirt too: left out, vanilla tilled it straight into vanilla farmland
        if (grass || state.is(Blocks.DIRT) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.MYCELIUM)
                || state.is(BtcfBlocks.get("sparse_mycelium"))) {
            event.setFinalState(looseDirt.defaultBlockState());
            if (grass && level instanceof ServerLevel server && server.random.nextInt(HEMP_SEED_ODDS) == 0) {
                Block.popResource(server, pos.above(), new ItemStack(BtcfItems.get("hemp_seeds")));
            }
        } else if (state.is(looseDirt)) {
            BlockState farmland = BtcfBlocks.get("farmland").defaultBlockState();
            // with the pickaxe ladder a bronze hoe counts as an iron one (owner)
            boolean good = ToolKinds.level(event.getHeldItemStack()) >= 2
                    || LadderRules.active() && LadderRules.bronzeOrBetter(event.getHeldItemStack());
            if (good && wetNeighbour(level, pos)) {
                farmland = farmland.setValue(BtcfFarmlandBlock.HYDRATED, true);
            }
            event.setFinalState(farmland);
        }
    }

    private static boolean wetNeighbour(LevelAccessor level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos n = pos.relative(d);
            if (level.getFluidState(n).is(FluidTags.WATER)) return true;
            BlockState s = level.getBlockState(n);
            if (s.getBlock() instanceof BtcfFarmlandBlock && s.getValue(BtcfFarmlandBlock.HYDRATED)) return true;
        }
        return false;
    }
}
