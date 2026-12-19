package io.github.neworangecatfish.btcf.farm;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What the crops ask of the block they stand on. Farmland of this mod and vanilla farmland both count. */
public final class CropSoil {
    private CropSoil() {}

    public static boolean canHoldCrops(BlockState soil) {
        Block b = soil.getBlock();
        return b instanceof BtcfFarmlandBlock || b instanceof FarmBlock || b instanceof SoilPlanterBlock;
    }

    /** BTW isBlockHydratedForPlantGrowthOn: a wet farmland. */
    public static boolean isHydrated(BlockState soil) {
        Block b = soil.getBlock();
        if (b instanceof BtcfFarmlandBlock) return soil.getValue(BtcfFarmlandBlock.HYDRATED);
        if (b instanceof FarmBlock) return soil.getValue(FarmBlock.MOISTURE) > 0;
        if (b instanceof SoilPlanterBlock) return soil.getValue(SoilPlanterBlock.HYDRATED);
        return false;
    }

    public static boolean isFertilized(BlockState soil) {
        return soil.getBlock() instanceof BtcfFarmlandBlock f && f.fertilized()
                || soil.getBlock() instanceof SoilPlanterBlock p && p.fertilized();
    }

    /** A plant on this soil reached its last stage: fertilized planter soil is used up (BTW notifyOfFullStagePlantGrowthOn). */
    public static void onFullyGrown(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos soilPos) {
        BlockState soil = level.getBlockState(soilPos);
        if (soil.getBlock() instanceof SoilPlanterBlock p && p.fertilized()) {
            level.setBlockAndUpdate(soilPos, io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("planter_soil").defaultBlockState()
                    .setValue(SoilPlanterBlock.HYDRATED, soil.getValue(SoilPlanterBlock.HYDRATED)));
        }
    }
}
