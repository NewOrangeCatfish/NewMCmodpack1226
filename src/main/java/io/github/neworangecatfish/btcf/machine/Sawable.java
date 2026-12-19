package io.github.neworangecatfish.btcf.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block that decides itself what a saw does to it (BTW's {@code onBlockSawed}). The saw asks this before it looks at
 * recipes and tags. Return true if the saw cut something.
 */
public interface Sawable {
    /**
     * @param pos      the block being sawn
     * @param sawPos   the saw block
     * @param sawFacing the direction the blade points (the saw's FACING)
     */
    boolean onSawed(ServerLevel level, BlockPos pos, BlockState state, BlockPos sawPos, Direction sawFacing);
}
