package io.github.neworangecatfish.btcf.brick;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** BTW doesBlockHaveLargeCenterHardpointToFacing(below, up) and not leaves: a brick needs a sturdy floor. */
public final class BrickSupport {
    private BrickSupport() {}

    public static boolean canRestOn(LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState state = level.getBlockState(below);
        return !state.is(BlockTags.LEAVES) && state.isFaceSturdy(level, below, Direction.UP);
    }
}
