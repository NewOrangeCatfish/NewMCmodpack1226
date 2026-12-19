package io.github.neworangecatfish.btcf.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW weeds (WeedsBlock): the plant that stands on empty farmland while the farmland has a weed level. The level lives in
 * the farmland ({@link BtcfFarmlandBlock#WEEDS}); this block mirrors it. Weeds drop nothing, using or breaking them
 * clears the weeds of the farmland.
 */
public class BtcfWeedsBlock extends BushBlock {
    public static final IntegerProperty WEEDS = IntegerProperty.create("weeds", 0, 7);

    public BtcfWeedsBlock(Properties properties) {
        super(properties.noCollission());
        registerDefaultState(stateDefinition.any().setValue(WEEDS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WEEDS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        double h = (((state.getValue(WEEDS) >> 1) + 1) / 8.0) * 16.0;
        return Block.box(2.0, 0.0, 2.0, 14.0, h, 14.0);
    }

    @Override
    protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
        return below.getBlock() instanceof BtcfFarmlandBlock;
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) BtcfFarmlandBlock.setWeeds(level, pos.below(), 0);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Breaking the weeds clears the farmland's weed level too. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && !state.is(newState.getBlock())
                && level.getBlockState(pos.below()).getBlock() instanceof BtcfFarmlandBlock f
                && level.getBlockState(pos.below()).getValue(BtcfFarmlandBlock.WEEDS) > 0) {
            level.setBlock(pos.below(), level.getBlockState(pos.below()).setValue(BtcfFarmlandBlock.WEEDS, 0), 2);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
