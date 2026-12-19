package io.github.neworangecatfish.btcf.torch;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.tags.FluidTags;

/** The four BTW torches: finite and infinite, burning and unlit, each as a standing and a wall block. */
public final class TorchPairs {
    private TorchPairs() {}

    public static boolean isUnlit(BlockState s) {
        return is(s, "finite_unlit_torch") || is(s, "infinite_unlit_torch");
    }

    public static boolean isInfiniteBurning(BlockState s) {
        return is(s, "infinite_burning_torch");
    }

    private static boolean is(BlockState s, String name) {
        Block b = s.getBlock();
        return b == BtcfBlocks.get(name) || b == BtcfBlocks.wallTorch(name);
    }

    /** The same torch (standing or on a wall, same direction) as another BTW torch block. */
    public static BlockState as(BlockState from, String toName) {
        if (from.hasProperty(WallTorchBlock.FACING)) {
            return BtcfBlocks.wallTorch(toName).defaultBlockState().setValue(WallTorchBlock.FACING, from.getValue(WallTorchBlock.FACING));
        }
        return BtcfBlocks.get(toName).defaultBlockState();
    }

    /** Lights an unlit torch (finite or infinite). Returns whether it changed. */
    public static boolean ignite(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (is(st, "finite_unlit_torch")) {
            level.setBlockAndUpdate(pos, as(st, "finite_burning_torch"));
            return true;
        }
        if (is(st, "infinite_unlit_torch")) {
            level.setBlockAndUpdate(pos, as(st, "infinite_burning_torch"));
            return true;
        }
        return false;
    }

    /** True when water touches the block on any side: the case that puts an infinite torch out (BTW onFluidFlowIntoBlock). */
    public static boolean waterNear(BlockGetter level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) return true;
        }
        return level.getFluidState(pos).getType() != Fluids.EMPTY && level.getFluidState(pos).is(FluidTags.WATER);
    }
}
