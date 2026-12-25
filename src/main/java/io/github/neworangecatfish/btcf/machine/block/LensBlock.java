package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Lens: lit by a bright block (light above 12) or a lit lens behind it, and then lights a beam of detector logic blocks up
 * to 128 blocks in front, which detector blocks along the beam notice. A lens that directly faces a detector block works
 * as a light sensor instead: lit when the light behind it is at least 8.
 */
public class LensBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int MAX_RANGE = 128;
    public static final int MIN_LIGHT_EMISSION = 12; // source must be brighter than this
    public static final int SENSOR_LIGHT = 8;
    private static final int BEAM_REFRESH = 20;

    public LensBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    /** Turntables turn this block around the vertical axis (up and down facings stay). */
    @SuppressWarnings("deprecation")
    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        schedule(level, pos, 1);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        schedule(level, pos, 1);
    }

    private void schedule(Level level, BlockPos pos, int delay) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, delay);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            clearBeam(level, pos, state);
            super.onRemove(state, level, pos, newState, moved);
        }
    }

    public static boolean facesDetector(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockState front = level.getBlockState(pos.relative(facing));
        return front.getBlock() instanceof DetectorBlock && front.getValue(DetectorBlock.FACING) == facing.getOpposite();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Direction facing = state.getValue(FACING);
        BlockPos behind = pos.relative(facing.getOpposite());
        if (facesDetector(level, pos, state)) {
            boolean lit = level.getMaxLocalRawBrightness(behind) >= SENSOR_LIGHT;
            if (lit != state.getValue(LIT)) {
                level.setBlock(pos, state.setValue(LIT, lit), 3);
                level.updateNeighborsAt(pos, this);
            }
            level.scheduleTick(pos, this, 1);
            return;
        }
        boolean lit = hasInputLight(level, pos, state);
        if (lit != state.getValue(LIT)) {
            state = state.setValue(LIT, lit);
            level.setBlock(pos, state, 3);
            level.updateNeighborsAt(pos, this);
        }
        buildBeam(level, pos, state, lit);
        level.scheduleTick(pos, this, BEAM_REFRESH);
    }

    private static boolean hasInputLight(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockPos behind = pos.relative(facing.getOpposite());
        BlockState bs = level.getBlockState(behind);
        if (bs.getBlock() instanceof DetectorLogicBlock) {
            return false;
        }
        if (bs.getLightEmission(level, behind) > MIN_LIGHT_EMISSION) {
            return true;
        }
        return bs.getBlock() instanceof LensBlock && bs.getValue(LIT) && bs.getValue(FACING) == facing;
    }

    /** Lays the beam of logic blocks in the air in front and sets their lit flag. Public for tests. */
    public static void buildBeam(Level level, BlockPos pos, BlockState state, boolean lit) {
        Direction facing = state.getValue(FACING);
        BlockState logic = MachineRegistry.DETECTOR_LOGIC.get().defaultBlockState().setValue(DetectorLogicBlock.BEAM, true)
                .setValue(DetectorLogicBlock.LIT, lit);
        for (int i = 1; i <= MAX_RANGE; i++) {
            BlockPos p = pos.relative(facing, i);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) {
                level.setBlock(p, logic, 3);
            } else if (s.getBlock() instanceof DetectorLogicBlock) {
                if (s.getValue(DetectorLogicBlock.LIT) != lit) {
                    level.setBlock(p, s.setValue(DetectorLogicBlock.LIT, lit), 3);
                    level.updateNeighborsAt(p, s.getBlock());
                }
            } else {
                break;
            }
        }
    }

    /** Removes the beam blocks of this lens and unlights logic blocks that belong to detectors. */
    public static void clearBeam(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        for (int i = 1; i <= MAX_RANGE; i++) {
            BlockPos p = pos.relative(facing, i);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof DetectorLogicBlock) {
                if (s.getValue(DetectorLogicBlock.BEAM)) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                } else if (s.getValue(DetectorLogicBlock.LIT)) {
                    level.setBlock(p, s.setValue(DetectorLogicBlock.LIT, false), 3);
                    level.updateNeighborsAt(p, s.getBlock());
                }
            } else if (!s.isAir()) {
                break;
            }
        }
    }
}
