package io.github.neworangecatfish.btcf.extras;

import io.github.neworangecatfish.btcf.fx.BtcfParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A lit candle: BTW's CandleBlock.spawnParticles puts three small flame particles over the wick each tick (read). The wick
 * sits 1/8 above the top of the candle's model; where the shape is a full block (placeholder model) it sits at half height.
 */
public class CandleBlock extends Block {
    public CandleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        double top = state.getShape(level, pos).isEmpty() ? 0.5 : state.getShape(level, pos).max(net.minecraft.core.Direction.Axis.Y);
        if (top >= 1.0) {
            top = 0.5;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + top + 0.125;
        double z = pos.getZ() + 0.5;
        for (int i = 0; i < 3; i++) {
            level.addParticle(BtcfParticles.SMALL_FLAME.get(), x, y, z, 0, 0, 0);
        }
    }
}
