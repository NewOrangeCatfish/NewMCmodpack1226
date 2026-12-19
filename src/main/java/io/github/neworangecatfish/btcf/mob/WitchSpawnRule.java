package io.github.neworangecatfish.btcf.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW WitchSpawnBehavior.canSpawnAtLocationDuringWorldGen (read): the spot is not solid, not fluid and not leaves; the block above
 * is not solid and not leaves; the block below is not bedrock and is solid, water or leaves. Witches are placed by world
 * generation (swamp huts), so this is the rule for that code to ask.
 */
public final class WitchSpawnRule {
    private WitchSpawnRule() {}

    public static boolean canSpawnAt(LevelReader level, BlockPos pos) {
        BlockState at = level.getBlockState(pos);
        if (isSolid(level, pos, at) || !at.getFluidState().isEmpty() || at.is(BlockTags.LEAVES)) {
            return false;
        }
        BlockState above = level.getBlockState(pos.above());
        if (isSolid(level, pos.above(), above) || above.is(BlockTags.LEAVES)) {
            return false;
        }
        BlockState below = level.getBlockState(pos.below());
        return !below.is(Blocks.BEDROCK)
                && (isSolid(level, pos.below(), below) || below.is(Blocks.WATER) || below.is(BlockTags.LEAVES));
    }

    private static boolean isSolid(LevelReader level, BlockPos pos, BlockState state) {
        return state.isSolidRender(level, pos);
    }
}
