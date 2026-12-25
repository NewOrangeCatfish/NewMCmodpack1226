package io.github.neworangecatfish.btcf.farm;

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

    /** Hoes make btcf farmland instead of vanilla farmland. */
    @SubscribeEvent
    public void onTill(BlockEvent.BlockToolModificationEvent event) {
        if (event.getToolAction() != ToolActions.HOE_TILL || event.isSimulated()) return;
        var b = event.getState().getBlock();
        if (b == Blocks.DIRT || b == Blocks.GRASS_BLOCK) {
            event.setFinalState(BtcfBlocks.get("farmland").defaultBlockState());
        }
    }
}
