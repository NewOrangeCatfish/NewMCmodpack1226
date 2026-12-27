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

    /** The torch blocks, looked up by name once (these checks run beside every ticking lava block). */
    private static final class Known {
        static final Block[] FINITE_UNLIT = pair("finite_unlit_torch");
        static final Block[] INFINITE_UNLIT = pair("infinite_unlit_torch");
        static final Block[] INFINITE_BURNING = pair("infinite_burning_torch");

        /** Standing and wall block. */
        private static Block[] pair(String name) {
            return new Block[] {BtcfBlocks.get(name), BtcfBlocks.wallTorch(name)};
        }
    }

    public static boolean isUnlit(BlockState s) {
        return is(s, Known.FINITE_UNLIT) || is(s, Known.INFINITE_UNLIT);
    }

    public static boolean isInfiniteBurning(BlockState s) {
        return is(s, Known.INFINITE_BURNING);
    }

    private static boolean is(BlockState s, Block[] pair) {
        Block b = s.getBlock();
        return b == pair[0] || b == pair[1];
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
        if (is(st, Known.FINITE_UNLIT)) {
            level.setBlockAndUpdate(pos, as(st, "finite_burning_torch"));
            return true;
        }
        if (is(st, Known.INFINITE_UNLIT)) {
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
