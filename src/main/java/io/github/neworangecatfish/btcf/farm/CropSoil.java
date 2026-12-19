package io.github.neworangecatfish.btcf.farm;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What the crops ask of the block they stand on. Farmland of this mod and vanilla farmland both count. */
public final class CropSoil {
    private CropSoil() {}

    public static boolean canHoldCrops(BlockState soil) {
        Block b = soil.getBlock();
        return b instanceof BtcfFarmlandBlock || b instanceof FarmBlock;
    }

    /** BTW isBlockHydratedForPlantGrowthOn: a wet farmland. */
    public static boolean isHydrated(BlockState soil) {
        Block b = soil.getBlock();
        if (b instanceof BtcfFarmlandBlock) return soil.getValue(BtcfFarmlandBlock.HYDRATED);
        if (b instanceof FarmBlock) return soil.getValue(FarmBlock.MOISTURE) > 0;
        return false;
    }

    public static boolean isFertilized(BlockState soil) {
        return soil.getBlock() instanceof BtcfFarmlandBlock f && f.fertilized();
    }
}
