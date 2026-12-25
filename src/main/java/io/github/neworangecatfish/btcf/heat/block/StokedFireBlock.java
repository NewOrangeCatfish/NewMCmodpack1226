package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Stoked fire: made by a bellows blowing on a fire above a lit hibachi. A counter in the block state goes up on every
 * update (about 42 to 51 ticks) and at 3 the block turns back into plain fire. It needs a lit hibachi below, else it
 * vanishes. It turns a loose brick block above it into a kiln. (data/machines.json "stoked_fire")
 */
public class StokedFireBlock extends BaseFireBlock {
    public static final int MAX_COUNTER = 3;
    public static final IntegerProperty COUNTER = IntegerProperty.create("counter", 0, MAX_COUNTER - 1);
    public static final int TICK_RATE = 42;
    public static final int RANDOM_EXTRA = 10;

    public StokedFireBlock(Properties props) {
        super(props, 2.0F);
        registerDefaultState(stateDefinition.any().setValue(COUNTER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(COUNTER);
    }

    @Override
    protected boolean canBurn(BlockState state) {
        return false;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(HeatRegistry.HIBACHI.get()) && below.getValue(HibachiBlock.LIT);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState from, LevelAccessor level, BlockPos pos, BlockPos fromPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, TICK_RATE + level.random.nextInt(RANDOM_EXTRA));
            convertBrickAbove(level, pos);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rand) {
        if (!canSurvive(state, level, pos)) {
            level.removeBlock(pos, false);
            return;
        }
        convertBrickAbove(level, pos);
        int next = state.getValue(COUNTER) + 1;
        if (next >= MAX_COUNTER) {
            level.setBlock(pos, Blocks.FIRE.defaultBlockState(), 3);
        } else {
            level.setBlock(pos, state.setValue(COUNTER, next), 3);
            level.scheduleTick(pos, this, TICK_RATE + rand.nextInt(RANDOM_EXTRA));
        }
    }

    /** Loose brick block above becomes a kiln block. */
    public static void convertBrickAbove(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        if (level.getBlockState(above).is(HeatRegistry.LOOSE_BRICK.get())) {
            level.setBlock(above, HeatRegistry.KILN.get().defaultBlockState(), 3);
        }
    }

    @Override
    public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction side) {
        return false;
    }

    public static boolean isStokedFire(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(HeatRegistry.STOKED_FIRE.get());
    }
}
