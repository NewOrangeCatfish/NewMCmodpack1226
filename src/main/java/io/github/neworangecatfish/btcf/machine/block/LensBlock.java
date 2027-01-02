package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.power.BtwPlacement;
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
    private static final int BEAM_REFRESH = 2; // BTW ticks a lens every tick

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
        return defaultBlockState().setValue(FACING, BtwPlacement.towardPlayer(context));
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
            // another lens's beam running into the back of this one lights it
            return !bs.getValue(DetectorLogicBlock.ENTITY) && litLensAlong(level, behind, facing.getOpposite());
        }
        if (bs.getLightEmission(level, behind) > MIN_LIGHT_EMISSION) {
            return true;
        }
        return bs.getBlock() instanceof LensBlock && bs.getValue(LIT) && bs.getValue(FACING) == facing;
    }

    /**
     * Lays the beam of logic blocks in the air in front and sets their flags. Something standing in the beam is lit itself
     * and shades everything behind it. Public for tests.
     */
    public static void buildBeam(Level level, BlockPos pos, BlockState state, boolean lit) {
        Direction facing = state.getValue(FACING);
        BlockState logic = MachineRegistry.DETECTOR_LOGIC.get().defaultBlockState().setValue(DetectorLogicBlock.BEAM, true);
        boolean reaching = lit;
        for (int i = 1; i <= MAX_RANGE; i++) {
            BlockPos p = pos.relative(facing, i);
            BlockState s = level.getBlockState(p);
            boolean placing = s.isAir();
            if (placing) {
                s = logic;
            } else if (!(s.getBlock() instanceof DetectorLogicBlock)) {
                break;
            }
            boolean cellLit = reaching || (s.getValue(DetectorLogicBlock.LIT) && litByAnyLens(level, p));
            boolean glow = cellLit && (s.getValue(DetectorLogicBlock.ENTITY) || beamRunsIntoABlock(level, p, facing, reaching));
            boolean changed = cellLit != s.getValue(DetectorLogicBlock.LIT);
            BlockState next = s.setValue(DetectorLogicBlock.LIT, cellLit).setValue(DetectorLogicBlock.GLOW, glow);
            if (placing || next != s) {
                level.setBlock(p, next, 3);
                if (changed) {
                    level.updateNeighborsAt(p, next.getBlock());
                }
            }
            if (s.getValue(DetectorLogicBlock.ENTITY)) {
                reaching = false;
            }
        }
    }

    private static boolean beamRunsIntoABlock(Level level, BlockPos cell, Direction own, boolean ownReaches) {
        for (Direction d : Direction.values()) {
            BlockState next = level.getBlockState(cell.relative(d));
            if (next.isAir() || next.getBlock() instanceof DetectorLogicBlock) {
                continue;
            }
            if ((d == own && ownReaches) || litLensAlong(level, cell, d.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    /**
     * The lens that sends its beam to this cell from the side {@code toLens}, or null. Only logic blocks may lie between,
     * and with {@code unshaded} none of them may have something standing in it.
     */
    private static BlockPos lensAlong(Level level, BlockPos cell, Direction toLens, boolean unshaded) {
        BlockPos.MutableBlockPos p = cell.mutable();
        for (int i = 1; i <= MAX_RANGE; i++) {
            BlockState s = level.getBlockState(p.move(toLens));
            if (s.getBlock() instanceof LensBlock) {
                return s.getValue(FACING) == toLens.getOpposite() ? p.immutable() : null;
            }
            if (!(s.getBlock() instanceof DetectorLogicBlock) || (unshaded && s.getValue(DetectorLogicBlock.ENTITY))) {
                return null;
            }
        }
        return null;
    }

    static BlockPos lensAlong(Level level, BlockPos cell, Direction toLens) {
        return lensAlong(level, cell, toLens, false);
    }

    private static boolean litLensAlong(Level level, BlockPos cell, Direction toLens) {
        BlockPos lens = lensAlong(level, cell, toLens, true);
        return lens != null && level.getBlockState(lens).getValue(LIT);
    }

    private static boolean litByAnyLens(Level level, BlockPos cell) {
        for (Direction d : Direction.values()) {
            if (litLensAlong(level, cell, d)) {
                return true;
            }
        }
        return false;
    }

    /** Removes the beam cells past {@code from} and unlights logic blocks that belong to detectors. */
    static void clearBeyond(Level level, BlockPos from, Direction direction) {
        for (int i = 1; i <= MAX_RANGE; i++) {
            BlockPos p = from.relative(direction, i);
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof DetectorLogicBlock)) {
                if (s.isAir()) {
                    continue;
                }
                break;
            }
            boolean held = false;
            for (Direction d : Direction.values()) {
                held |= lensAlong(level, p, d) != null;
            }
            if (held) {
                continue;
            }
            if (s.getValue(DetectorLogicBlock.BEAM)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            } else if (s.getValue(DetectorLogicBlock.LIT)) {
                level.setBlock(p, s.setValue(DetectorLogicBlock.LIT, false).setValue(DetectorLogicBlock.GLOW, false), 3);
                level.updateNeighborsAt(p, s.getBlock());
            }
        }
    }

    /** Removes the beam of this lens. */
    public static void clearBeam(Level level, BlockPos pos, BlockState state) {
        clearBeyond(level, pos, state.getValue(FACING));
    }
}
