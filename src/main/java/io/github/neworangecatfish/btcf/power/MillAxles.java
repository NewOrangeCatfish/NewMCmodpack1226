package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Swaps the axle under a mill between plain and source. */
final class MillAxles {
    private MillAxles() {}

    static void swap(ServerLevel level, BlockPos pos, Direction.Axis axis, boolean toSource) {
        swap(level, java.util.List.of(pos), axis, toSource);
    }

    /**
     * Swaps every axle first and only then lets the line settle. Settling after each one would, on a vertical mill,
     * see a long plain run fed by the sources not yet switched off and break its lower axles.
     */
    static void swap(ServerLevel level, java.util.List<BlockPos> cells, Direction.Axis axis, boolean toSource) {
        for (BlockPos pos : cells) {
            if (!(level.getBlockState(pos).getBlock() instanceof AxleBlock a) || a.isSource() == toSource) continue;
            level.setBlock(pos, (toSource ? PowerRegistry.POWERED_AXLE : PowerRegistry.AXLE).get().defaultBlockState()
                    .setValue(AxleBlock.AXIS, axis), 3);
        }
        if (!toSource) cells.forEach(pos -> AxleBlock.recompute(level, pos));
    }
}
