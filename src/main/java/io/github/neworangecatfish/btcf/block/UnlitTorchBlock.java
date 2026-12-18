package io.github.neworangecatfish.btcf.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A torch that is not burning: no flame particles. Lighting it is a later job (fire and torch rules). */
public class UnlitTorchBlock extends TorchBlock {
    public UnlitTorchBlock(Properties properties) {
        super(properties, ParticleTypes.SMOKE);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // no particles while unlit
    }
}
