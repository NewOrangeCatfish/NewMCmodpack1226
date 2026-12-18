package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Swaps the axle under a mill between plain and source. */
final class MillAxles {
    private MillAxles() {}

    static void swap(ServerLevel level, BlockPos pos, Direction.Axis axis, boolean toSource) {
        BlockState cur = level.getBlockState(pos);
        if (!(cur.getBlock() instanceof AxleBlock a)) return;
        if (a.isSource() == toSource) return;
        BlockState ns = (toSource ? PowerRegistry.POWERED_AXLE : PowerRegistry.AXLE).get().defaultBlockState()
                .setValue(AxleBlock.AXIS, axis);
        level.setBlock(pos, ns, 3);
        if (!toSource) AxleBlock.recompute(level, pos);
    }
}
