package io.github.neworangecatfish.btcf.snow;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The world side of the snow rework, called from the SnowLayerBlock mixin: melting one layer at a time and piling up. */
public final class SnowRework {
    private SnowRework() {}

    /** @return true when the vanilla random tick (melt the whole block) must not run. Does nothing unless config {@code general.enable-snow-rework} is on. */
    public static boolean randomTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (!BtcfConfig.enableSnowRework()) return false;
        return reworkTick(level, pos, state);
    }

    /** The rework itself, without the config check (tests call it directly). */
    public static boolean reworkTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.is(Blocks.SNOW)) return false;
        int layers = state.getValue(SnowLayerBlock.LAYERS);
        if (level.getBrightness(LightLayer.BLOCK, pos) > 11) {
            if (layers <= 1) level.removeBlock(pos, false);
            else level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers - 1));
            return true;
        }
        if (isSnowingAt(level, pos) && layers < SnowRules.MAX_LAYERS) {
            int[] sides = new int[4];
            Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
            for (int i = 0; i < 4; i++) {
                BlockPos sp = pos.relative(dirs[i]);
                BlockState ss = level.getBlockState(sp);
                if (ss.is(Blocks.SNOW)) sides[i] = ss.getValue(SnowLayerBlock.LAYERS);
                else if (ss.isAir() || !ss.isCollisionShapeFullBlock(level, sp)) sides[i] = SnowRules.OPEN;
                else sides[i] = SnowRules.SOLID;
            }
            SnowRules.Growth g = SnowRules.accumulate(layers, sides);
            for (int i = 0; i < 4; i++) {
                if (g.growSide()[i]) {
                    BlockPos sp = pos.relative(dirs[i]);
                    BlockState ss = level.getBlockState(sp);
                    level.setBlockAndUpdate(sp, ss.setValue(SnowLayerBlock.LAYERS, ss.getValue(SnowLayerBlock.LAYERS) + 1));
                }
            }
            if (g.growSelf()) level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers + 1));
        }
        return false;
    }

    public static boolean isSnowingAt(ServerLevel level, BlockPos pos) {
        return level.isRaining() && level.canSeeSky(pos) && level.getBiome(pos).value().getPrecipitationAt(pos) == Biome.Precipitation.SNOW;
    }
}
