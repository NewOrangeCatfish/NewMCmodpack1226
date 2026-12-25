package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.IPlantable;

/**
 * BTW sugar cane roots: the bottom block of every sugar cane plant. They stand on soil with water within the eight blocks
 * around that soil (or on a planter with soil) and grow cane above them; cane can only be planted on roots or on cane.
 */
public class SugarCaneRootsBlock extends BushBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public SugarCaneRootsBlock(BlockBehaviour.Properties properties) {
        super(properties.randomTicks().noCollission());
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (level.getFluidState(pos).is(FluidTags.WATER)) return false;
        BlockState below = level.getBlockState(pos.below());
        if (below.getBlock() instanceof SoilPlanterBlock) return true; // counts as water too
        boolean soil = below.is(BlockTags.DIRT) || below.is(BlockTags.SAND)
                || below.is(BtcfBlocks.get("loose_dirt")) || below.is(BtcfBlocks.get("loose_sparse_grass"));
        return soil && waterAround(level, pos.below());
    }

    private static boolean waterAround(LevelReader level, BlockPos soil) {
        for (BlockPos p : BlockPos.betweenClosed(soil.offset(-1, 0, -1), soil.offset(1, 0, 1))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    /** Cane stands on its roots without water of its own. */
    @Override
    public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        return facing == Direction.UP && plantable.getPlant(level, pos.above()).is(Blocks.SUGAR_CANE);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        if (!io.github.neworangecatfish.btcf.endgame.NetherMisc.caneMayGrow(level.dimension())
                || !level.isEmptyBlock(pos.above()) || !ForgeHooks.onCropsGrowPre(level, pos, state, true)) return;
        int age = state.getValue(AGE);
        if (age == 15) {
            level.setBlockAndUpdate(pos.above(), Blocks.SUGAR_CANE.defaultBlockState());
            level.setBlock(pos, state.setValue(AGE, 0), 4);
        } else {
            level.setBlock(pos, state.setValue(AGE, age + 1), 4);
        }
        ForgeHooks.onCropsGrowPost(level, pos, state);
    }
}
