package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.power.BtwPlacement;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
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
 * Detector block: gives redstone power (15) while it detects something in the block in front. In air it places a detector
 * logic block there to feel entities. It also sees any solid block, a lit lens, a lit beam, and (facing up) rain.
 */
public class DetectorBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ON = BooleanProperty.create("on");
    public static final int TICK_RATE = 4;

    public DetectorBlock(Properties properties) {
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

    @SuppressWarnings("deprecation")
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(ON) ? 15 : 0;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        schedule(level, pos);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        schedule(level, pos);
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        schedule(level, pos);
    }

    private void schedule(Level level, BlockPos pos) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            BlockPos front = pos.relative(state.getValue(FACING));
            BlockState fs = level.getBlockState(front);
            if (fs.is(MachineRegistry.DETECTOR_LOGIC.get()) && !fs.getValue(DetectorLogicBlock.BEAM) && !fs.getValue(DetectorLogicBlock.LIT)) {
                level.removeBlock(front, false);
            }
            if (state.getValue(ON)) {
                level.updateNeighborsAt(pos, this);
            }
            super.onRemove(state, level, pos, newState, moved);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean placedLogic = placeLogicIfNeeded(level, pos, state);
        boolean detected = detects(level, pos, state);
        Direction facing = state.getValue(FACING);
        if (facing == Direction.UP) {
            if (!detected && level.isRainingAt(pos.above())) {
                detected = true;
            }
            level.scheduleTick(pos, this, TICK_RATE); // rain is polled
        }
        boolean on = state.getValue(ON);
        if (detected) {
            if (!on) {
                setOn(level, pos, state, true);
            }
        } else if (on) {
            if (!placedLogic) {
                setOn(level, pos, state, false);
            } else {
                level.scheduleTick(pos, this, TICK_RATE);
            }
        }
    }

    private void setOn(Level level, BlockPos pos, BlockState state, boolean on) {
        if (on && !state.getValue(ON)) io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.REDSTONE_CLICK, pos, 0); // BTW effect 2234
        level.setBlock(pos, state.setValue(ON, on), 3);
        level.updateNeighborsAt(pos, this);
        for (Direction d : Direction.values()) {
            level.updateNeighborsAt(pos.relative(d), this);
        }
    }

    private boolean placeLogicIfNeeded(Level level, BlockPos pos, BlockState state) {
        BlockPos front = pos.relative(state.getValue(FACING));
        if (level.getBlockState(front).isAir()) {
            level.setBlock(front, MachineRegistry.DETECTOR_LOGIC.get().defaultBlockState(), 3);
            return true;
        }
        return false;
    }

    /** What the detector sees in the block in front. Public for tests. */
    public static boolean detects(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockPos front = pos.relative(facing);
        BlockState fs = level.getBlockState(front);
        if (fs.isAir()) {
            return false;
        }
        if (fs.getBlock() instanceof DetectorLogicBlock) {
            return fs.getValue(DetectorLogicBlock.ENTITY) || fs.getValue(DetectorLogicBlock.LIT);
        }
        if (fs.getBlock() instanceof LensBlock && fs.getValue(LensBlock.FACING) == facing.getOpposite()) {
            return fs.getValue(LensBlock.LIT);
        }
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparator: when a lens faces the detector, the light level behind the lens (0 to 15). */
    @SuppressWarnings("deprecation")
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos lensPos = pos.relative(facing);
        BlockState ls = level.getBlockState(lensPos);
        if (ls.getBlock() instanceof LensBlock && ls.getValue(LensBlock.FACING) == facing.getOpposite()) {
            return level.getMaxLocalRawBrightness(lensPos.relative(facing));
        }
        return 0;
    }
}
