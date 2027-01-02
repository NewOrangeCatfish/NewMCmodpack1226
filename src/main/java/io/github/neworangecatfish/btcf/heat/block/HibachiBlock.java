package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Hibachi: a redstone-lit fire pit. A redstone signal (on it or on the block above) lights a fire on top that burns
 * forever (the block is in the infiniburn tags); no signal puts the fire out. A bellows over this fire stokes it.
 * Rule source: data/machines.json "hibachi" (update every 4 ticks).
 */
public class HibachiBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int TICK_RATE = 4;

    public HibachiBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LIT);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, TICK_RATE);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rand) {
        update(level, pos, state);
    }

    /** BTW: the fire takes the place of air, and of anything that burns or does not stand in the way (never a fluid). */
    private static boolean canBurnAway(Level level, BlockPos pos, BlockState s) {
        return s.isAir() || (s.getFluidState().isEmpty() && (s.isFlammable(level, pos, Direction.DOWN) || !s.blocksMotion()));
    }

    /** Re-reads the signal, sets LIT and the fire above. Public so tests can run it without waiting for the tick. */
    public static void update(ServerLevel level, BlockPos pos, BlockState state) {
        boolean powered = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
        if (powered != state.getValue(LIT)) {
            if (!powered) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                        2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
            }
            state = state.setValue(LIT, powered);
            level.setBlock(pos, state, 3);
        }
        BlockPos above = pos.above();
        BlockState up = level.getBlockState(above);
        if (state.getValue(LIT)) {
            if (!up.is(Blocks.FIRE) && !up.is(HeatRegistry.STOKED_FIRE.get()) && canBurnAway(level, above, up)) {
                level.playSound(null, pos, SoundEvents.GHAST_SHOOT, SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.4F + 0.8F);
                level.setBlock(above, Blocks.FIRE.defaultBlockState(), 3);
            }
        } else if (up.is(Blocks.FIRE) || up.is(HeatRegistry.STOKED_FIRE.get())) {
            level.removeBlock(above, false);
        }
    }
}
