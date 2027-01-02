package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.power.BtwPlacement;
import io.github.neworangecatfish.btcf.machine.MachineTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Buddy block (block update detector): when a neighbour block changes it gives a short redstone pulse (5 ticks, power 15)
 * to the block it faces.
 */
public class BuddyBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ON = BooleanProperty.create("on");
    public static final int PULSE_TICKS = 5;

    public BuddyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ON);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, BtwPlacement.towardPlayer(context));
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    /** Power only leaves through the face it points at. */
    @SuppressWarnings("deprecation")
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(ON) && direction.getOpposite() == state.getValue(FACING) ? 15 : 0;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (level.isClientSide || state.getValue(ON) || block == this) {
            return;
        }
        if (block.defaultBlockState().is(MachineTags.BUDDY_IGNORES)) {
            return;
        }
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(ON)) {
            setOn(level, pos, state, false);
        } else {
            setOn(level, pos, state, true);
            level.scheduleTick(pos, this, PULSE_TICKS);
        }
    }

    private void setOn(Level level, BlockPos pos, BlockState state, boolean on) {
        if (on && !state.getValue(ON)) io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.REDSTONE_CLICK, pos, 0); // BTW effect 2234
        level.setBlock(pos, state.setValue(ON, on), 3);
        Direction facing = state.getValue(FACING);
        level.updateNeighborsAt(pos.relative(facing), this);
    }
}
