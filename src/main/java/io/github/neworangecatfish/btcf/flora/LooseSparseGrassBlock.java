package io.github.neworangecatfish.btcf.flora;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Sparse loose grass: falls like sand, grows and spreads over loose dirt, matures into a grass block ({@link GrassSpread}). */
public class LooseSparseGrassBlock extends FallingBlock {
    public LooseSparseGrassBlock(Properties props) {
        super(props);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        GrassSpread.tickSparseGrass(level, pos, random);
    }
}
