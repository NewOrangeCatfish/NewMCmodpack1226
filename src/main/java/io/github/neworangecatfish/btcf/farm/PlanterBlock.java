package io.github.neworangecatfish.btcf.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;

/**
 * BTW planters without soil: the empty planter holds nothing, the soul sand planter lets nether wart grow (BTW
 * canNetherWartGrowOnBlock for planter type 8). Nothing else grows on either. (read) PlanterBlock.
 * Planters with soil are {@link SoilPlanterBlock}.
 */
public class PlanterBlock extends Block {
    private final boolean soulSand;

    public PlanterBlock(Properties properties, boolean soulSand) {
        super(properties);
        this.soulSand = soulSand;
    }

    public boolean soulSand() {
        return soulSand;
    }

    @Override
    public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        return soulSand && plantable.getPlantType(level, pos.relative(facing)) == PlantType.NETHER;
    }
}
