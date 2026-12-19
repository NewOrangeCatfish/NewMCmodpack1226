package io.github.neworangecatfish.btcf.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A block with its own rule for what a powered saw does to it (BTW onBlockSawed), instead of a saw recipe. */
public interface Sawable {
    /**
     * The saw at {@code sawPos} (blade pointing {@code sawFacing}) cuts this block. With {@code simulate} true nothing happens
     * and the result tells whether a cut would do anything; otherwise the cut is made and the result tells whether it did.
     */
    boolean sawedBy(Level level, BlockPos pos, BlockState state, BlockPos sawPos, Direction sawFacing, boolean simulate);
}
