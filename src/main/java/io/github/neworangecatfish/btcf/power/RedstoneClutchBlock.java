package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A gear box that is forced off while redstone power reaches the block or the block above it. */
public class RedstoneClutchBlock extends GearBoxBlock {
    public RedstoneClutchBlock(Properties props) {
        super(props);
    }

    @Override
    protected boolean forcedOff(Level level, BlockPos pos, BlockState state) {
        return level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
    }
}
