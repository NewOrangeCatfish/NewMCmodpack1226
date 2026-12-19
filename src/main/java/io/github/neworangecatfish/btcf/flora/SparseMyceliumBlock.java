package io.github.neworangecatfish.btcf.flora;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Mycelium that has not grown in yet (BTW mycelium metadata 1): spreads onto loose dirt and matures into mycelium ({@link GrassSpread}). */
public class SparseMyceliumBlock extends Block {
    public SparseMyceliumBlock(Properties props) {
        super(props);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        GrassSpread.tickSparseMycelium(level, pos, random);
    }
}
