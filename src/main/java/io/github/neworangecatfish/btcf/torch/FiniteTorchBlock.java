package io.github.neworangecatfish.btcf.torch;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Standing burning crude torch, rules in {@link FiniteTorch}. */
public class FiniteTorchBlock extends TorchBlock {
    public FiniteTorchBlock(Properties properties) {
        super(properties.randomTicks(), ParticleTypes.FLAME);
        registerDefaultState(stateDefinition.any().setValue(FiniteTorch.SPUTTERING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FiniteTorch.SPUTTERING);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        FiniteTorch.onPlace(level, pos, state, old);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        FiniteTorch.tick(state, level, pos);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        FiniteTorch.randomTick(state, level, pos, random);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        FiniteTorch.animate(state, level, pos, random);
    }
}
