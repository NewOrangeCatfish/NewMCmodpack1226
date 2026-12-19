package io.github.neworangecatfish.btcf.automation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The BTW lightning rod: a metal spike that also draws lightning to itself (see {@link LightningRods}). */
public class LightningRodBlock extends MetalSpikeBlock {
    public LightningRodBlock(Properties p) {
        super(p);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel sl && !old.is(this)) LightningRods.get(sl).add(pos);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState s, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (level instanceof ServerLevel sl && !now.is(this)) LightningRods.get(sl).remove(pos);
        super.onRemove(s, level, pos, now, moving);
    }
}
