package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.power.BtwPlacement;
import io.github.neworangecatfish.btcf.power.PowerBreaks;
import io.github.neworangecatfish.btcf.power.MechanicalConsumerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Screw pump (BTW CE ScrewPumpBlock, read). An axle from below powers it. FACING is the side it drinks from: it needs
 * water in that neighbouring block, and the water must trace back to a real source ({@link WaterSource}); then it fills
 * the block above (which must be air) once per second. If the source is gone it jams until the intake changes.
 *
 * <p>Difference from BTW (inferred, needs a playtest): BTW puts a flowing water block of level 7 above and deepens it
 * every second, and the water only stays while the pump feeds it. Vanilla 1.20.1 water cannot be held up by a block,
 * so the pump places a water source block and sets FEEDING; when it stops (no power, jammed, intake gone, pump
 * removed) it removes that source again so the water runs away like BTW's does.
 */
public class ScrewPumpBlock extends MechanicalConsumerBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty JAMMED = BooleanProperty.create("jammed");
    /** The block above is a source block this pump placed. */
    public static final BooleanProperty FEEDING = BooleanProperty.create("feeding");
    public static final int TICK_RATE = 20;

    public ScrewPumpBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(JAMMED, false).setValue(FEEDING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(FACING, JAMMED, FEEDING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, BtwPlacement.towardPlayerFlat(ctx));
    }

    @Override
    public BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    /** BTW: only an axle under the pump drives it. */
    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side == Direction.DOWN;
    }

    @Override
    public int powerTickRate(BlockState state) {
        return TICK_RATE;
    }

    public static BlockPos intake(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING));
    }

    static boolean isWater(BlockState s) {
        return s.is(Blocks.WATER);
    }

    /** The pump grid view of a level. */
    public static WaterSource.Grid grid(Level level) {
        return new WaterSource.Grid() {
            @Override
            public int level(BlockPos pos) {
                BlockState s = level.getBlockState(pos);
                return isWater(s) ? s.getValue(LiquidBlock.LEVEL) : -1;
            }

            @Override
            public boolean loaded(BlockPos pos) {
                return level.hasChunkAt(pos);
            }

            @Override
            public BlockPos feedingPumpIntake(BlockPos waterPos) {
                BlockState below = level.getBlockState(waterPos.below());
                if (below.getBlock() instanceof ScrewPumpBlock && below.getValue(FEEDING)) return intake(waterPos.below(), below);
                return null;
            }
        };
    }

    private void setPumping(ServerLevel level, BlockPos pos, BlockState state, boolean feeding) {
        if (state.getValue(FEEDING) == feeding) return;
        level.setBlock(pos, state.setValue(FEEDING, feeding), 3);
    }

    /** Remove the source this pump placed, if it is still there. */
    private void stopFeeding(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getValue(FEEDING)) return;
        BlockPos above = pos.above();
        BlockState a = level.getBlockState(above);
        if (isWater(a) && a.getValue(LiquidBlock.LEVEL) == 0) level.setBlock(above, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(pos, state.setValue(FEEDING, false), 3);
    }

    @Override
    public void tick(BlockState state0, ServerLevel level, BlockPos pos, RandomSource rnd) {
        super.tick(state0, level, pos, rnd); // POWERED follows the axle
        BlockState state = level.getBlockState(pos);
        if (!state.is(this)) return;
        BlockPos in = intake(pos, state);
        boolean intakeWater = isWater(level.getBlockState(in));
        if (state.getValue(JAMMED) && !intakeWater) {
            state = state.setValue(JAMMED, false);
            level.setBlock(pos, state, 3);
        }
        if (!state.getValue(POWERED)) {
            if (state.getValue(JAMMED)) level.setBlock(pos, state = state.setValue(JAMMED, false), 3);
            stopFeeding(level, pos, state);
            return;
        }
        if (!intakeWater || state.getValue(JAMMED)) {
            stopFeeding(level, pos, state);
            return;
        }
        BlockPos above = pos.above();
        BlockState a = level.getBlockState(above);
        boolean feedsAbove = state.getValue(FEEDING) && isWater(a) && a.getValue(LiquidBlock.LEVEL) == 0;
        if (!feedsAbove) {
            if (!a.isAir() && !(isWater(a) && a.getValue(LiquidBlock.LEVEL) != 0)) {
                // blocked (or a source that is not ours): nothing to do, keep checking
                level.scheduleTick(pos, this, TICK_RATE);
                return;
            }
            if (WaterSource.hasValidSource(grid(level), in, 128)) {
                level.setBlock(above, Blocks.WATER.defaultBlockState(), 3);
                setPumping(level, pos, level.getBlockState(pos), true);
            } else {
                level.setBlock(pos, state.setValue(JAMMED, true), 3);
            }
        } else if (!WaterSource.hasValidSource(grid(level), in, 4)) {
            level.setBlock(pos, state.setValue(JAMMED, true), 3);
            stopFeeding(level, pos, level.getBlockState(pos));
            return;
        }
        level.scheduleTick(pos, this, TICK_RATE);
    }

    /** Random tick: re-check the source with a random reach (BTW randomUpdateTick), jam or unjam. */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        boolean powered = state.getValue(POWERED);
        if (!powered) {
            if (state.getValue(JAMMED)) level.setBlock(pos, state.setValue(JAMMED, false), 3);
            return;
        }
        BlockPos in = intake(pos, state);
        if (!isWater(level.getBlockState(in))) {
            if (state.getValue(JAMMED)) {
                level.setBlock(pos, state.setValue(JAMMED, false), 3);
                level.scheduleTick(pos, this, TICK_RATE);
            }
            return;
        }
        boolean valid = WaterSource.hasValidSource(grid(level), in, WaterSource.randomDistance(rnd.nextInt(32)));
        if (!valid && !state.getValue(JAMMED)) {
            level.setBlock(pos, state.setValue(JAMMED, true), 3);
            stopFeeding(level, pos, level.getBlockState(pos));
        } else if (valid && state.getValue(JAMMED)) {
            level.setBlock(pos, state.setValue(JAMMED, false), 3);
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @Override
    protected void onPoweredChanged(ServerLevel level, BlockPos pos, BlockState state, boolean powered) {
        if (powered) level.scheduleTick(pos, this, TICK_RATE);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && !state.is(newState.getBlock()) && state.getValue(FEEDING) && level instanceof ServerLevel sl) {
            BlockState a = level.getBlockState(pos.above());
            if (isWater(a) && a.getValue(LiquidBlock.LEVEL) == 0) sl.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 3);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        PowerBreaks.explodeDevice(level, pos);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("screw"), 1);
        PowerBreaks.drop(level, pos, net.minecraft.world.item.Items.STICK, 4);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("saw_dust"), 4);
    }
}
